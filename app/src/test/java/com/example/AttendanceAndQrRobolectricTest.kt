package com.example

import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import android.database.sqlite.SQLiteDatabase
import android.os.Looper
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.SampleAcademyData
import com.example.data.local.AcademyAttendanceEntity
import com.example.data.local.AcademyDatabase
import com.example.data.local.EnrollmentEntity
import com.example.data.local.toEntity
import com.example.data.preferences.AppPreferencesRepository
import com.example.data.repository.InMemoryQrPosterStorage
import com.example.data.repository.LocalSessionAuthRepository
import com.example.data.repository.OfflineFirstAcademyRepository
import com.example.data.repository.UnconfiguredCloudSyncGateway
import com.example.domain.QrTokenCodec
import com.example.domain.RegistrationDateCalculator
import com.example.localization.localizedStrings
import com.example.model.Academy
import com.example.model.AcademyAttendanceLog
import com.example.model.AcademyQrPair
import com.example.model.AppLanguage
import com.example.model.AttendanceAuditLog
import com.example.model.AttendanceErrorCode
import com.example.model.AttendanceOperationException
import com.example.model.AttendanceStatus
import com.example.model.BilingualText
import com.example.model.CourseDiscipline
import com.example.model.EnrollmentStatus
import com.example.model.GeneralAttendanceStatus
import com.example.model.LogoPreset
import com.example.model.PaymentMethod
import com.example.model.QrTokenStatus
import com.example.model.QrTokenType
import com.example.model.Student
import com.example.model.StudentGender
import com.example.model.Subscription
import com.example.model.SubscriptionStatus
import com.example.model.UserRole
import com.example.ui.screens.manager.AttendanceScreen
import com.example.ui.screens.manager.RenewSubscriptionDialog
import com.example.ui.screens.manager.SettingsScreen
import com.example.ui.screens.manager.StudentProfileModal
import com.example.ui.screens.student.StudentAttendanceScreen
import com.example.ui.theme.RingFlowTheme
import com.example.ui.viewmodel.AcademyUiState
import com.example.ui.viewmodel.AcademyViewModel
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AttendanceAndQrRobolectricTest {

  @get:Rule val composeRule = createComposeRule()

  private lateinit var context: Context
  private lateinit var tempDir: File
  private lateinit var dbFile: File
  private lateinit var posterStorage: InMemoryQrPosterStorage
  private lateinit var db: AcademyDatabase
  private lateinit var repository: OfflineFirstAcademyRepository

  private val centerId = SampleAcademyData.DEFAULT_CENTER_ID

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    tempDir = File(context.cacheDir, "att_qr_test_${System.nanoTime()}").apply { mkdirs() }
    dbFile = File(tempDir, "att_qr.db")
    posterStorage = InMemoryQrPosterStorage()
    db = openDatabase()
    repository = OfflineFirstAcademyRepository(db, posterStorage)
  }

  @After
  fun tearDown() {
    if (db.isOpen) db.close()
    tempDir.deleteRecursively()
  }

  private fun openDatabase(): AcademyDatabase =
    Room.databaseBuilder(context, AcademyDatabase::class.java, dbFile.absolutePath)
      .addMigrations(
        AcademyDatabase.MIGRATION_1_2,
        AcademyDatabase.MIGRATION_2_3,
        AcademyDatabase.MIGRATION_3_4,
        AcademyDatabase.MIGRATION_4_5,
        AcademyDatabase.MIGRATION_5_6,
        AcademyDatabase.MIGRATION_6_7,
        AcademyDatabase.MIGRATION_7_8,
        AcademyDatabase.MIGRATION_8_9,
      )
      .allowMainThreadQueries()
      .build()

  private fun errorCodeOf(result: Result<*>): AttendanceErrorCode? =
    (result.exceptionOrNull() as? AttendanceOperationException)?.code

  // 1. Entry QR success, persistence across DB restart, Exit QR success with real time
  @Test
  fun academyQr_checkInAndCheckOut_persistAcrossDatabaseRestart() = runBlocking {
    repository.ensureSeeded()
    val qrPair = repository.getOrEnsureAcademyQrPair(centerId)
    val today = RegistrationDateCalculator.todayIso()
    val checkInEpoch = 1_796_391_000_000L // deterministic epoch
    val checkOutEpoch = checkInEpoch + 5_400_000L // +90 minutes

    val checkInRes =
      repository.checkInStudentWithQr(
        centerId = centerId,
        studentId = "stu_001",
        rawQrInput = qrPair.checkInPayload,
        nowEpochMs = checkInEpoch,
        referenceDateIso = today,
      )
    assertTrue(checkInRes.isSuccess)
    val openLog = checkInRes.getOrThrow()
    assertEquals(GeneralAttendanceStatus.OPEN, openLog.status)
    assertEquals(QrTokenCodec.formatEpochToTimeHhMm(checkInEpoch), openLog.checkInTime)
    assertNull(openLog.checkOutTime)
    assertEquals(qrPair.checkInTokenId, openLog.checkInTokenId)

    // Simulate app restart (close DB and reopen)
    db.close()
    db = openDatabase()
    repository = OfflineFirstAcademyRepository(db, posterStorage)

    val snapshotAfterRestart =
      repository.observeCenterSnapshot(
        centerId = centerId,
        activeStudentId = "stu_001",
        restrictToStudentId = "stu_001",
      ).first()
    val reloadedOpen = snapshotAfterRestart.academyAttendanceLogs.first { it.attendanceId == openLog.attendanceId }
    assertEquals(GeneralAttendanceStatus.OPEN, reloadedOpen.status)
    assertNull(snapshotAfterRestart.academyQrPair) // Students must NOT receive static QR secrets in state!
    assertTrue(snapshotAfterRestart.qrTokens.isEmpty())

    // Now scan Exit QR
    val checkOutRes =
      repository.checkOutStudentWithQr(
        centerId = centerId,
        studentId = "stu_001",
        rawQrInput = qrPair.checkOutPayload,
        nowEpochMs = checkOutEpoch,
        referenceDateIso = today,
      )
    assertTrue(checkOutRes.isSuccess)
    val completedLog = checkOutRes.getOrThrow()
    assertEquals(openLog.attendanceId, completedLog.attendanceId)
    assertEquals(GeneralAttendanceStatus.COMPLETED, completedLog.status)
    assertEquals(QrTokenCodec.formatEpochToTimeHhMm(checkOutEpoch), completedLog.checkOutTime)
    assertEquals(qrPair.checkOutTokenId, completedLog.checkOutTokenId)

    // Reopen DB once more and assert COMPLETED persisted
    db.close()
    db = openDatabase()
    val persisted = db.attendanceDao().getAttendanceById(centerId, openLog.attendanceId)
    assertNotNull(persisted)
    assertEquals(GeneralAttendanceStatus.COMPLETED, persisted?.status)
    assertNull(persisted?.openLockKey)
  }

  // 2. Independence of Check-In vs Check-Out QR + wrong operation / format / course QR isolation
  @Test
  fun academyQr_independentTokens_wrongOperationAndInvalidFormatRejected() = runBlocking {
    repository.ensureSeeded()
    val qrPair = repository.getOrEnsureAcademyQrPair(centerId)
    assertNotEquals(qrPair.checkInPayload, qrPair.checkOutPayload)
    assertNotEquals(qrPair.checkInTokenId, qrPair.checkOutTokenId)

    // Wrong operation: Check-Out QR used for Check-In
    val wrongCheckIn =
      repository.checkInStudentWithQr(centerId, "stu_001", qrPair.checkOutPayload)
    assertEquals(AttendanceErrorCode.WRONG_OPERATION, errorCodeOf(wrongCheckIn))

    // Wrong operation: Check-In QR used for Check-Out
    val wrongCheckOut =
      repository.checkOutStudentWithQr(centerId, "stu_001", qrPair.checkInPayload)
    assertEquals(AttendanceErrorCode.WRONG_OPERATION, errorCodeOf(wrongCheckOut))

    // Course/Session QR structural separation: prepared course QR rejected by academy gate
    val courseQr =
      repository.prepareCourseQrToken(
        centerId = centerId,
        courseId = "crs_001",
        sessionId = "ses_002",
        performedBy = "manager_1",
      ).getOrThrow()
    assertEquals(QrTokenType.SESSION_ATTENDANCE, courseQr.tokenType)

    val courseQrOnGate =
      repository.checkInStudentWithQr(centerId, "stu_001", courseQr.payload)
    assertEquals(AttendanceErrorCode.WRONG_OPERATION, errorCodeOf(courseQrOnGate))

    // Invalid format rejected
    val garbageQr = repository.checkInStudentWithQr(centerId, "stu_001", "NOT_A_VALID_QR")
    assertEquals(AttendanceErrorCode.INVALID_QR_FORMAT, errorCodeOf(garbageQr))

    // Forged/unknown token with valid structure rejected
    val forgedPayload =
      QrTokenCodec.formatPayload(centerId, QrTokenType.ACADEMY_CHECK_IN, "forged_secret_token_xyz")
    val forgedRes = repository.checkInStudentWithQr(centerId, "stu_001", forgedPayload)
    assertEquals(AttendanceErrorCode.TOKEN_NOT_FOUND, errorCodeOf(forgedRes))
  }

  // 3. Cross-center rejection & Regenerating revokes old immediately without breaking Check-Out
  @Test
  fun academyQr_crossCenterRejected_andRegenerateRevokesOldTokenOnly() = runBlocking {
    repository.ensureSeeded()
    val centerAQr = repository.getOrEnsureAcademyQrPair(centerId)

    // Create isolated Center B
    val centerB = "ctr_b_isolated"
    db.coreDao().upsertAcademy(
      Academy(
        centerId = centerB,
        nameAr = "مركز ب",
        nameTr = "Merkez B",
        taglineAr = "ب",
        taglineTr = "B",
        cityAr = "أنقرة",
        cityTr = "Ankara",
        phone = "05559998877",
        currencySymbol = "₺",
        logoPreset = LogoPreset.BOXING_SHIELD,
      ).toEntity(),
    )
    val centerBQr = repository.getOrEnsureAcademyQrPair(centerB)

    // Center A student scanning Center B QR -> WRONG_CENTER
    val crossCenterRes =
      repository.checkInStudentWithQr(centerId, "stu_001", centerBQr.checkInPayload)
    assertEquals(AttendanceErrorCode.WRONG_CENTER, errorCodeOf(crossCenterRes))

    // Regenerate Check-In QR for Center A
    val rotated =
      repository.regenerateAcademyQrToken(
        centerId = centerId,
        type = QrTokenType.ACADEMY_CHECK_IN,
        performedBy = "manager_admin",
      ).getOrThrow()
    assertNotEquals(centerAQr.checkInPayload, rotated.checkInPayload)
    assertEquals(centerAQr.checkOutPayload, rotated.checkOutPayload)

    // Old Check-In QR is immediately revoked
    val oldCheckInAttempt =
      repository.checkInStudentWithQr(centerId, "stu_001", centerAQr.checkInPayload)
    assertEquals(AttendanceErrorCode.TOKEN_REVOKED, errorCodeOf(oldCheckInAttempt))

    // New Check-In QR succeeds & existing Check-Out QR still closes the session
    assertTrue(
      repository.checkInStudentWithQr(centerId, "stu_001", rotated.checkInPayload).isSuccess,
    )
    assertTrue(
      repository.checkOutStudentWithQr(centerId, "stu_001", rotated.checkOutPayload).isSuccess,
    )
  }

  // 4. Duplicate open check-in & check-out rules
  @Test
  fun academyQr_duplicateOpenRejected_andNoOpenCheckOutRejected() = runBlocking {
    repository.ensureSeeded()
    val qrPair = repository.getOrEnsureAcademyQrPair(centerId)
    val today = RegistrationDateCalculator.todayIso()

    // Check-Out with zero open logs -> NO_OPEN_CHECK_IN
    val noOpenRes =
      repository.checkOutStudentWithQr(
        centerId = centerId,
        studentId = "stu_001",
        rawQrInput = qrPair.checkOutPayload,
        referenceDateIso = today,
      )
    assertEquals(AttendanceErrorCode.NO_OPEN_CHECK_IN, errorCodeOf(noOpenRes))

    // Valid Check-In
    assertTrue(
      repository.checkInStudentWithQr(
        centerId = centerId,
        studentId = "stu_001",
        rawQrInput = qrPair.checkInPayload,
        referenceDateIso = today,
      ).isSuccess,
    )

    // Duplicate Check-In while OPEN -> ALREADY_CHECKED_IN_OPEN
    val dupRes =
      repository.checkInStudentWithQr(
        centerId = centerId,
        studentId = "stu_001",
        rawQrInput = qrPair.checkInPayload,
        referenceDateIso = today,
      )
    assertEquals(AttendanceErrorCode.ALREADY_CHECKED_IN_OPEN, errorCodeOf(dupRes))

    // Check-Out completes
    assertTrue(
      repository.checkOutStudentWithQr(
        centerId = centerId,
        studentId = "stu_001",
        rawQrInput = qrPair.checkOutPayload,
        referenceDateIso = today,
      ).isSuccess,
    )

    // Second Check-Out after already closed today -> ALREADY_CHECKED_OUT
    val doubleOutRes =
      repository.checkOutStudentWithQr(
        centerId = centerId,
        studentId = "stu_001",
        rawQrInput = qrPair.checkOutPayload,
        referenceDateIso = today,
      )
    assertEquals(AttendanceErrorCode.ALREADY_CHECKED_OUT, errorCodeOf(doubleOutRes))

    // Next valid Check-In is now allowed again
    assertTrue(
      repository.checkInStudentWithQr(
        centerId = centerId,
        studentId = "stu_001",
        rawQrInput = qrPair.checkInPayload,
        referenceDateIso = today,
      ).isSuccess,
    )
  }

  // 5. Subscription & student account eligibility rules (including multi-course edge case)
  @Test
  fun academyQr_eligibilityChecks_inactiveExpiredFrozenSuspendedAndMultiCourse() = runBlocking {
    repository.ensureSeeded()
    val qrPair = repository.getOrEnsureAcademyQrPair(centerId)
    val today = "2026-12-10"

    fun seedStudentWithSubs(studentId: String, isActive: Boolean, subs: List<Pair<String, SubscriptionStatus>>) {
      runBlocking {
        db.coreDao().upsertStudent(
          Student(
            studentId = studentId,
            centerId = centerId,
            userId = null,
            name = BilingualText("طالب $studentId", "Ogrenci $studentId"),
            phone = "05351234567",
            age = 20,
            beltOrLevel = BilingualText("مبتدئ", "Baslangic"),
            attendanceRate = 90,
            isActive = isActive,
          ).toEntity(),
        )
        subs.forEachIndexed { idx, (crsId, status) ->
          val endDate = if (status == SubscriptionStatus.EXPIRED) "2026-11-30" else "2027-01-10"
          val days =
            when (status) {
              SubscriptionStatus.EXPIRED -> 0
              SubscriptionStatus.EXPIRING_SOON -> 3
              else -> 30
            }
          val enrId = "enr_${studentId}_$idx"
          db.operationsDao().upsertEnrollment(
            EnrollmentEntity(
              enrollmentId = enrId,
              centerId = centerId,
              studentId = studentId,
              courseId = crsId,
              groupId = "grp_001",
              status = EnrollmentStatus.ACTIVE,
              enrolledAtEpochMs = 1_760_000_000_000L,
            ),
          )
          db.operationsDao().upsertSubscription(
            Subscription(
              subscriptionId = "sub_${studentId}_$idx",
              centerId = centerId,
              studentId = studentId,
              courseId = crsId,
              enrollmentId = enrId,
              planTitle = BilingualText("خطة", "Plan"),
              amount = 2000,
              paidAmount = 2000,
              remainingAmount = 0,
              startDateIso = "2026-12-01",
              endDateIso = endDate,
              startDateEpochMs = 1_760_000_000_000L,
              endDateEpochMs = 1_770_000_000_000L,
              daysRemaining = days,
              status = status,
              studentNameSnapshot = BilingualText("طالب $studentId", "Ogrenci $studentId"),
            ).toEntity(),
          )
        }
      }
    }

    seedStudentWithSubs("stu_inactive", isActive = false, listOf("crs_001" to SubscriptionStatus.ACTIVE))
    assertEquals(
      AttendanceErrorCode.STUDENT_INACTIVE,
      errorCodeOf(repository.checkInStudentWithQr(centerId, "stu_inactive", qrPair.checkInPayload, referenceDateIso = today)),
    )

    seedStudentWithSubs("stu_expired", isActive = true, listOf("crs_001" to SubscriptionStatus.EXPIRED))
    assertEquals(
      AttendanceErrorCode.NO_ELIGIBLE_SUBSCRIPTION,
      errorCodeOf(repository.checkInStudentWithQr(centerId, "stu_expired", qrPair.checkInPayload, referenceDateIso = today)),
    )

    seedStudentWithSubs("stu_frozen", isActive = true, listOf("crs_001" to SubscriptionStatus.FROZEN))
    assertEquals(
      AttendanceErrorCode.SUBSCRIPTION_FROZEN,
      errorCodeOf(repository.checkInStudentWithQr(centerId, "stu_frozen", qrPair.checkInPayload, referenceDateIso = today)),
    )

    seedStudentWithSubs("stu_suspended", isActive = true, listOf("crs_001" to SubscriptionStatus.SUSPENDED))
    assertEquals(
      AttendanceErrorCode.SUBSCRIPTION_SUSPENDED,
      errorCodeOf(repository.checkInStudentWithQr(centerId, "stu_suspended", qrPair.checkInPayload, referenceDateIso = today)),
    )

    // Multi-course student: 1 frozen + 1 active -> eligible!
    seedStudentWithSubs(
      "stu_multi_ok",
      isActive = true,
      listOf("crs_001" to SubscriptionStatus.FROZEN, "crs_002" to SubscriptionStatus.ACTIVE),
    )
    assertTrue(
      repository.checkInStudentWithQr(centerId, "stu_multi_ok", qrPair.checkInPayload, referenceDateIso = today).isSuccess,
    )
  }

  // 6. Concurrency: parallel Check-In & parallel Check-Out allow strictly 1 winner
  @Test
  fun academyQr_parallelCheckInAndCheckOut_allowStrictlyOneWinner() = runBlocking {
    repository.ensureSeeded()
    val qrPair = repository.getOrEnsureAcademyQrPair(centerId)
    val today = RegistrationDateCalculator.todayIso()

    val checkInResults =
      (1..8).map {
        async {
          repository.checkInStudentWithQr(
            centerId = centerId,
            studentId = "stu_001",
            rawQrInput = qrPair.checkInPayload,
            referenceDateIso = today,
          )
        }
      }.awaitAll()

    assertEquals(1, checkInResults.count { it.isSuccess })
    assertEquals(7, checkInResults.count { it.isFailure })
    assertEquals(1, db.attendanceDao().getAllAcademyAttendanceLogs(centerId).size)

    val checkOutResults =
      (1..8).map {
        async {
          repository.checkOutStudentWithQr(
            centerId = centerId,
            studentId = "stu_001",
            rawQrInput = qrPair.checkOutPayload,
            referenceDateIso = today,
          )
        }
      }.awaitAll()

    assertEquals(1, checkOutResults.count { it.isSuccess })
    assertEquals(7, checkOutResults.count { it.isFailure })
    val saved = db.attendanceDao().getAllAcademyAttendanceLogs(centerId).single()
    assertEquals(GeneralAttendanceStatus.COMPLETED, saved.status)
    assertNotNull(saved.checkOutTime)
  }

  // 7. Manual correction validation & immutable audit trail
  @Test
  fun manualCorrection_enforcesReasonAndRules_andWritesImmutableAuditLog() = runBlocking {
    repository.ensureSeeded()
    val qrPair = repository.getOrEnsureAcademyQrPair(centerId)
    val openLog =
      repository.checkInStudentWithQr(centerId, "stu_001", qrPair.checkInPayload).getOrThrow()

    // Blank reason rejected
    val blankReasonRes =
      repository.correctGeneralAttendance(
        centerId = centerId,
        attendanceId = openLog.attendanceId,
        newStatus = GeneralAttendanceStatus.COMPLETED,
        newCheckInTime = openLog.checkInTime,
        newCheckOutTime = "20:15",
        reason = "   ",
        performedBy = "manager_1",
        canCorrect = true,
      )
    assertEquals(AttendanceErrorCode.REASON_REQUIRED, errorCodeOf(blankReasonRes))

    // Invalid time format rejected
    val badTimeRes =
      repository.correctGeneralAttendance(
        centerId = centerId,
        attendanceId = openLog.attendanceId,
        newStatus = GeneralAttendanceStatus.COMPLETED,
        newCheckInTime = openLog.checkInTime,
        newCheckOutTime = "25:99",
        reason = "نسي تسجيل الخروج",
        performedBy = "manager_1",
        canCorrect = true,
      )
    assertEquals(AttendanceErrorCode.INVALID_TIME_FORMAT, errorCodeOf(badTimeRes))

    // Permission denied rejected
    val deniedRes =
      repository.correctGeneralAttendance(
        centerId = centerId,
        attendanceId = openLog.attendanceId,
        newStatus = GeneralAttendanceStatus.COMPLETED,
        newCheckInTime = openLog.checkInTime,
        newCheckOutTime = "20:15",
        reason = "سبب نظامي",
        performedBy = "student",
        canCorrect = false,
      )
    assertEquals(AttendanceErrorCode.PERMISSION_DENIED, errorCodeOf(deniedRes))

    // Valid correction succeeds and creates audit row
    val corrected =
      repository.correctGeneralAttendance(
        centerId = centerId,
        attendanceId = openLog.attendanceId,
        newStatus = GeneralAttendanceStatus.COMPLETED,
        newCheckInTime = openLog.checkInTime,
        newCheckOutTime = "20:15",
        reason = "نسي الطالب مسح رمز الخروج",
        performedBy = "manager_1",
        canCorrect = true,
      ).getOrThrow()
    assertEquals(GeneralAttendanceStatus.COMPLETED, corrected.status)
    assertEquals("20:15", corrected.checkOutTime)
    assertEquals("نسي الطالب مسح رمز الخروج", corrected.correctionReason)

    // Course correction rules: ABSENT before grace period rejected; valid LATE/ABSENT audited
    val sampleCourseRecord = db.operationsDao().getAllAttendanceForCenter(centerId).first()
    val earlyAbsent =
      repository.correctCourseAttendance(
        centerId = centerId,
        recordId = sampleCourseRecord.recordId,
        newStatus = AttendanceStatus.ABSENT,
        newCheckInTime = "--:--",
        reason = "تثبيت غياب",
        performedBy = "manager_1",
        canConfirm = true,
        gracePeriodElapsed = false,
      )
    assertEquals(AttendanceErrorCode.GRACE_PERIOD_NOT_ELAPSED, errorCodeOf(earlyAbsent))

    val confirmedAbsent =
      repository.correctCourseAttendance(
        centerId = centerId,
        recordId = sampleCourseRecord.recordId,
        newStatus = AttendanceStatus.ABSENT,
        newCheckInTime = "--:--",
        reason = "غياب مؤكد بعد انتهاء المهلة",
        performedBy = "manager_1",
        canConfirm = true,
        gracePeriodElapsed = true,
      )
    assertTrue(confirmedAbsent.isSuccess)

    val auditLogs = db.attendanceDao().observeAttendanceAuditLogs(centerId).first()
    assertEquals(2, auditLogs.size)
    assertTrue(auditLogs.any { it.scope == "GENERAL" && it.newStatus == "COMPLETED" })
    assertTrue(auditLogs.any { it.scope == "COURSE" && it.newStatus == "ABSENT" })
  }

  // 8. Non-destructive SQLite v3 -> v4 migration test
  @Test
  fun migration3To4_preservesV3Data_andEnforcesV4SchemaAndOpenLockIndex() = runBlocking {
    val migFile = File(tempDir, "legacy_v3.db")
    val raw = SQLiteDatabase.openOrCreateDatabase(migFile, null)
    try {
      raw.execSQL("PRAGMA user_version = 3;")
      raw.execSQL(
        "CREATE TABLE academies (centerId TEXT NOT NULL PRIMARY KEY, nameAr TEXT NOT NULL, nameTr TEXT NOT NULL, taglineAr TEXT NOT NULL, taglineTr TEXT NOT NULL, cityAr TEXT NOT NULL, cityTr TEXT NOT NULL, phone TEXT NOT NULL, currencySymbol TEXT NOT NULL, logoPreset TEXT NOT NULL, customLogoUri TEXT)",
      )
      raw.execSQL(
        "CREATE TABLE users (userId TEXT NOT NULL PRIMARY KEY, centerId TEXT NOT NULL, role TEXT NOT NULL, displayNameAr TEXT NOT NULL, displayNameTr TEXT NOT NULL, username TEXT, passwordHash TEXT NOT NULL, passwordSalt TEXT NOT NULL, mustChangePassword INTEGER NOT NULL, email TEXT NOT NULL, linkedEntityId TEXT NOT NULL, FOREIGN KEY(centerId) REFERENCES academies(centerId) ON DELETE CASCADE)",
      )
      raw.execSQL("CREATE INDEX index_users_centerId ON users(centerId)")
      raw.execSQL("CREATE UNIQUE INDEX index_users_centerId_username ON users(centerId, username)")

      raw.execSQL(
        "CREATE TABLE managers (managerId TEXT NOT NULL PRIMARY KEY, userId TEXT NOT NULL, centerId TEXT NOT NULL, nameAr TEXT NOT NULL, nameTr TEXT NOT NULL, phone TEXT NOT NULL, titleAr TEXT NOT NULL, titleTr TEXT NOT NULL, FOREIGN KEY(centerId) REFERENCES academies(centerId) ON DELETE CASCADE, FOREIGN KEY(userId) REFERENCES users(userId) ON DELETE CASCADE)",
      )
      raw.execSQL("CREATE INDEX index_managers_centerId ON managers(centerId)")
      raw.execSQL("CREATE INDEX index_managers_userId ON managers(userId)")

      raw.execSQL(
        "CREATE TABLE coaches (coachId TEXT NOT NULL PRIMARY KEY, centerId TEXT NOT NULL, userId TEXT, nameAr TEXT NOT NULL, nameTr TEXT NOT NULL, specialty TEXT NOT NULL, phone TEXT NOT NULL, FOREIGN KEY(centerId) REFERENCES academies(centerId) ON DELETE CASCADE)",
      )
      raw.execSQL("CREATE INDEX index_coaches_centerId ON coaches(centerId)")

      raw.execSQL(
        "CREATE TABLE students (studentId TEXT NOT NULL PRIMARY KEY, centerId TEXT NOT NULL, userId TEXT, nameAr TEXT NOT NULL, nameTr TEXT NOT NULL, fatherName TEXT NOT NULL, motherName TEXT NOT NULL, birthDateIso TEXT NOT NULL, gender TEXT NOT NULL, nationalId TEXT, nationality TEXT NOT NULL, photoUri TEXT, phone TEXT NOT NULL, secondaryPhone TEXT, email TEXT, country TEXT NOT NULL, city TEXT NOT NULL, district TEXT NOT NULL, streetAddress TEXT NOT NULL, guardianName TEXT, guardianRelation TEXT, guardianPhone TEXT, emergencyContactName TEXT NOT NULL, emergencyContactPhone TEXT NOT NULL, guardianConsentConfirmed INTEGER NOT NULL, age INTEGER NOT NULL, beltOrLevelAr TEXT NOT NULL, beltOrLevelTr TEXT NOT NULL, primaryCoachId TEXT, trainingStartDateIso TEXT NOT NULL, priorSportsExperience TEXT NOT NULL, athleticGoalsNotes TEXT NOT NULL, attendanceRate INTEGER NOT NULL, isActive INTEGER NOT NULL, FOREIGN KEY(centerId) REFERENCES academies(centerId) ON DELETE CASCADE)",
      )
      raw.execSQL("CREATE INDEX index_students_centerId ON students(centerId)")
      raw.execSQL("CREATE INDEX index_students_userId ON students(userId)")
      raw.execSQL("CREATE UNIQUE INDEX index_students_centerId_nationalId ON students(centerId, nationalId)")

      raw.execSQL(
        "CREATE TABLE courses (courseId TEXT NOT NULL PRIMARY KEY, centerId TEXT NOT NULL, titleAr TEXT NOT NULL, titleTr TEXT NOT NULL, discipline TEXT NOT NULL, coachId TEXT NOT NULL, levelAr TEXT NOT NULL, levelTr TEXT NOT NULL, scheduleSummaryAr TEXT NOT NULL, scheduleSummaryTr TEXT NOT NULL, capacity INTEGER NOT NULL, monthlyPrice INTEGER NOT NULL, FOREIGN KEY(centerId) REFERENCES academies(centerId) ON DELETE CASCADE, FOREIGN KEY(coachId) REFERENCES coaches(coachId) ON DELETE RESTRICT)",
      )
      raw.execSQL("CREATE INDEX index_courses_centerId ON courses(centerId)")
      raw.execSQL("CREATE INDEX index_courses_coachId ON courses(coachId)")

      raw.execSQL(
        "CREATE TABLE training_groups (groupId TEXT NOT NULL PRIMARY KEY, centerId TEXT NOT NULL, courseId TEXT NOT NULL, coachId TEXT NOT NULL, nameAr TEXT NOT NULL, nameTr TEXT NOT NULL, scheduleSummaryAr TEXT NOT NULL, scheduleSummaryTr TEXT NOT NULL, capacity INTEGER NOT NULL, FOREIGN KEY(centerId) REFERENCES academies(centerId) ON DELETE CASCADE, FOREIGN KEY(courseId) REFERENCES courses(courseId) ON DELETE CASCADE, FOREIGN KEY(coachId) REFERENCES coaches(coachId) ON DELETE RESTRICT)",
      )
      raw.execSQL("CREATE INDEX index_training_groups_centerId ON training_groups(centerId)")
      raw.execSQL("CREATE INDEX index_training_groups_courseId ON training_groups(courseId)")
      raw.execSQL("CREATE INDEX index_training_groups_coachId ON training_groups(coachId)")

      raw.execSQL(
        "CREATE TABLE enrollments (enrollmentId TEXT NOT NULL PRIMARY KEY, centerId TEXT NOT NULL, studentId TEXT NOT NULL, courseId TEXT NOT NULL, groupId TEXT NOT NULL, status TEXT NOT NULL, enrolledAtEpochMs INTEGER NOT NULL, FOREIGN KEY(centerId) REFERENCES academies(centerId) ON DELETE CASCADE, FOREIGN KEY(studentId) REFERENCES students(studentId) ON DELETE CASCADE, FOREIGN KEY(courseId) REFERENCES courses(courseId) ON DELETE CASCADE, FOREIGN KEY(groupId) REFERENCES training_groups(groupId) ON DELETE CASCADE)",
      )
      raw.execSQL("CREATE INDEX index_enrollments_centerId ON enrollments(centerId)")
      raw.execSQL("CREATE INDEX index_enrollments_studentId ON enrollments(studentId)")
      raw.execSQL("CREATE INDEX index_enrollments_courseId ON enrollments(courseId)")
      raw.execSQL("CREATE INDEX index_enrollments_groupId ON enrollments(groupId)")

      raw.execSQL(
        "CREATE TABLE schedule_sessions (sessionId TEXT NOT NULL PRIMARY KEY, centerId TEXT NOT NULL, courseId TEXT NOT NULL, groupId TEXT NOT NULL, coachId TEXT NOT NULL, dayIndex INTEGER NOT NULL, timeRange TEXT NOT NULL, hallAr TEXT NOT NULL, hallTr TEXT NOT NULL, FOREIGN KEY(centerId) REFERENCES academies(centerId) ON DELETE CASCADE, FOREIGN KEY(courseId) REFERENCES courses(courseId) ON DELETE CASCADE, FOREIGN KEY(groupId) REFERENCES training_groups(groupId) ON DELETE CASCADE, FOREIGN KEY(coachId) REFERENCES coaches(coachId) ON DELETE RESTRICT)",
      )
      raw.execSQL("CREATE INDEX index_schedule_sessions_centerId ON schedule_sessions(centerId)")
      raw.execSQL("CREATE INDEX index_schedule_sessions_courseId ON schedule_sessions(courseId)")
      raw.execSQL("CREATE INDEX index_schedule_sessions_groupId ON schedule_sessions(groupId)")
      raw.execSQL("CREATE INDEX index_schedule_sessions_coachId ON schedule_sessions(coachId)")

      raw.execSQL(
        "CREATE TABLE attendance_records (recordId TEXT NOT NULL PRIMARY KEY, centerId TEXT NOT NULL, studentId TEXT NOT NULL, courseId TEXT NOT NULL, sessionId TEXT NOT NULL, dateIso TEXT NOT NULL, status TEXT NOT NULL, checkInTime TEXT NOT NULL, checkOutTime TEXT, studentNameSnapshotAr TEXT NOT NULL, studentNameSnapshotTr TEXT NOT NULL, courseTitleSnapshotAr TEXT NOT NULL, courseTitleSnapshotTr TEXT NOT NULL, recordedAtEpochMs INTEGER NOT NULL, FOREIGN KEY(centerId) REFERENCES academies(centerId) ON DELETE RESTRICT, FOREIGN KEY(studentId) REFERENCES students(studentId) ON DELETE RESTRICT, FOREIGN KEY(courseId) REFERENCES courses(courseId) ON DELETE RESTRICT, FOREIGN KEY(sessionId) REFERENCES schedule_sessions(sessionId) ON DELETE RESTRICT)",
      )
      raw.execSQL("CREATE INDEX index_attendance_records_centerId_dateIso ON attendance_records(centerId, dateIso)")
      raw.execSQL("CREATE INDEX index_attendance_records_studentId ON attendance_records(studentId)")
      raw.execSQL("CREATE INDEX index_attendance_records_courseId ON attendance_records(courseId)")
      raw.execSQL("CREATE INDEX index_attendance_records_sessionId ON attendance_records(sessionId)")

      raw.execSQL(
        "CREATE TABLE subscriptions (subscriptionId TEXT NOT NULL PRIMARY KEY, centerId TEXT NOT NULL, studentId TEXT NOT NULL, courseId TEXT NOT NULL, enrollmentId TEXT NOT NULL, planTitleAr TEXT NOT NULL, planTitleTr TEXT NOT NULL, durationMonths INTEGER NOT NULL, amount INTEGER NOT NULL, paidAmount INTEGER NOT NULL, remainingAmount INTEGER NOT NULL, currencySymbol TEXT NOT NULL, paymentMethod TEXT NOT NULL, notes TEXT NOT NULL, startDateIso TEXT NOT NULL, endDateIso TEXT NOT NULL, startDateEpochMs INTEGER NOT NULL, endDateEpochMs INTEGER NOT NULL, daysRemaining INTEGER NOT NULL, status TEXT NOT NULL, freezeStartDateIso TEXT, freezeEndDateIso TEXT, freezeReason TEXT NOT NULL, suspendedAtIso TEXT, suspendReason TEXT NOT NULL, legacyPaidOffset INTEGER NOT NULL, createdAtEpochMs INTEGER NOT NULL, studentNameSnapshotAr TEXT NOT NULL, studentNameSnapshotTr TEXT NOT NULL, FOREIGN KEY(centerId) REFERENCES academies(centerId) ON DELETE RESTRICT, FOREIGN KEY(studentId) REFERENCES students(studentId) ON DELETE RESTRICT, FOREIGN KEY(courseId) REFERENCES courses(courseId) ON DELETE RESTRICT)",
      )
      raw.execSQL("CREATE INDEX index_subscriptions_centerId ON subscriptions(centerId)")
      raw.execSQL("CREATE INDEX index_subscriptions_studentId ON subscriptions(studentId)")
      raw.execSQL("CREATE INDEX index_subscriptions_courseId ON subscriptions(courseId)")
      raw.execSQL("CREATE UNIQUE INDEX index_subscriptions_centerId_enrollmentId ON subscriptions(centerId, enrollmentId)")

      raw.execSQL(
        "CREATE TABLE financial_transactions (transactionId TEXT NOT NULL PRIMARY KEY, centerId TEXT NOT NULL, studentId TEXT, subscriptionId TEXT, courseId TEXT, enrollmentId TEXT, titleAr TEXT NOT NULL, titleTr TEXT NOT NULL, categoryAr TEXT NOT NULL, categoryTr TEXT NOT NULL, type TEXT NOT NULL, status TEXT NOT NULL DEFAULT 'RECEIVED', amount INTEGER NOT NULL, currencySymbol TEXT NOT NULL, paymentMethod TEXT, notes TEXT NOT NULL, dateLabelAr TEXT NOT NULL, dateLabelTr TEXT NOT NULL, receivedDateIso TEXT NOT NULL DEFAULT '', occurredAtEpochMs INTEGER NOT NULL, receivedAtEpochMs INTEGER, studentNameSnapshotAr TEXT, studentNameSnapshotTr TEXT, sourceTransactionId TEXT, voidReason TEXT, voidedAtEpochMs INTEGER, voidedBy TEXT, updatedAtEpochMs INTEGER, updatedBy TEXT, FOREIGN KEY(centerId) REFERENCES academies(centerId) ON DELETE RESTRICT, FOREIGN KEY(studentId) REFERENCES students(studentId) ON DELETE SET NULL, FOREIGN KEY(subscriptionId) REFERENCES subscriptions(subscriptionId) ON DELETE SET NULL)",
      )
      raw.execSQL("CREATE INDEX index_financial_transactions_centerId ON financial_transactions(centerId)")
      raw.execSQL("CREATE INDEX index_financial_transactions_studentId ON financial_transactions(studentId)")
      raw.execSQL("CREATE INDEX index_financial_transactions_subscriptionId ON financial_transactions(subscriptionId)")
      raw.execSQL("CREATE INDEX index_financial_transactions_centerId_status ON financial_transactions(centerId, status)")
      raw.execSQL("CREATE INDEX index_financial_transactions_courseId ON financial_transactions(courseId)")

      raw.execSQL(
        "CREATE TABLE subscription_renewals (`renewalId` TEXT NOT NULL, `centerId` TEXT NOT NULL, `subscriptionId` TEXT NOT NULL, `studentId` TEXT NOT NULL, `courseId` TEXT NOT NULL, `enrollmentId` TEXT NOT NULL, `renewalType` TEXT NOT NULL, `durationMonths` INTEGER NOT NULL, `amount` INTEGER NOT NULL, `paidAmount` INTEGER NOT NULL, `startDateIso` TEXT NOT NULL, `endDateIso` TEXT NOT NULL, `paymentMethod` TEXT, `reasonOrNotes` TEXT NOT NULL, `performedBy` TEXT NOT NULL, `createdAtEpochMs` INTEGER NOT NULL, PRIMARY KEY(`renewalId`), FOREIGN KEY(`centerId`) REFERENCES `academies`(`centerId`) ON UPDATE NO ACTION ON DELETE RESTRICT, FOREIGN KEY(`subscriptionId`) REFERENCES `subscriptions`(`subscriptionId`) ON UPDATE NO ACTION ON DELETE CASCADE, FOREIGN KEY(`studentId`) REFERENCES `students`(`studentId`) ON UPDATE NO ACTION ON DELETE RESTRICT, FOREIGN KEY(`courseId`) REFERENCES `courses`(`courseId`) ON UPDATE NO ACTION ON DELETE RESTRICT)",
      )
      raw.execSQL("CREATE INDEX index_subscription_renewals_centerId ON subscription_renewals(centerId)")
      raw.execSQL("CREATE INDEX index_subscription_renewals_subscriptionId ON subscription_renewals(subscriptionId)")
      raw.execSQL("CREATE INDEX index_subscription_renewals_studentId ON subscription_renewals(studentId)")
      raw.execSQL("CREATE INDEX index_subscription_renewals_courseId ON subscription_renewals(courseId)")

      raw.execSQL(
        "CREATE TABLE transaction_audit_logs (`auditId` TEXT NOT NULL, `centerId` TEXT NOT NULL, `transactionId` TEXT NOT NULL, `subscriptionId` TEXT, `actionType` TEXT NOT NULL, `oldAmount` INTEGER, `newAmount` INTEGER, `oldDateIso` TEXT, `newDateIso` TEXT, `oldMethod` TEXT, `newMethod` TEXT, `oldStatus` TEXT, `newStatus` TEXT, `reason` TEXT NOT NULL, `performedBy` TEXT NOT NULL, `createdAtEpochMs` INTEGER NOT NULL, PRIMARY KEY(`auditId`), FOREIGN KEY(`centerId`) REFERENCES `academies`(`centerId`) ON UPDATE NO ACTION ON DELETE RESTRICT, FOREIGN KEY(`transactionId`) REFERENCES `financial_transactions`(`transactionId`) ON UPDATE NO ACTION ON DELETE CASCADE)",
      )
      raw.execSQL("CREATE INDEX index_transaction_audit_logs_centerId ON transaction_audit_logs(centerId)")
      raw.execSQL("CREATE INDEX index_transaction_audit_logs_transactionId ON transaction_audit_logs(transactionId)")
      raw.execSQL("CREATE INDEX index_transaction_audit_logs_subscriptionId ON transaction_audit_logs(subscriptionId)")

      raw.execSQL(
        "CREATE TABLE academy_messages (id TEXT NOT NULL PRIMARY KEY, centerId TEXT NOT NULL, senderAr TEXT NOT NULL, senderTr TEXT NOT NULL, roleLabelAr TEXT NOT NULL, roleLabelTr TEXT NOT NULL, subjectAr TEXT NOT NULL, subjectTr TEXT NOT NULL, previewAr TEXT NOT NULL, previewTr TEXT NOT NULL, timeLabelAr TEXT NOT NULL, timeLabelTr TEXT NOT NULL, isAnnouncement INTEGER NOT NULL, unread INTEGER NOT NULL, createdAtEpochMs INTEGER NOT NULL, FOREIGN KEY(centerId) REFERENCES academies(centerId) ON DELETE CASCADE)",
      )
      raw.execSQL("CREATE INDEX index_academy_messages_centerId ON academy_messages(centerId)")

      raw.execSQL(
        "CREATE TABLE achievements (id TEXT NOT NULL PRIMARY KEY, centerId TEXT NOT NULL, studentId TEXT, titleAr TEXT NOT NULL, titleTr TEXT NOT NULL, recipientAr TEXT NOT NULL, recipientTr TEXT NOT NULL, descriptionAr TEXT NOT NULL, descriptionTr TEXT NOT NULL, dateLabelAr TEXT NOT NULL, dateLabelTr TEXT NOT NULL, discipline TEXT NOT NULL, isStudentEarned INTEGER NOT NULL, FOREIGN KEY(centerId) REFERENCES academies(centerId) ON DELETE CASCADE)",
      )
      raw.execSQL("CREATE INDEX index_achievements_centerId ON achievements(centerId)")
      raw.execSQL("CREATE INDEX index_achievements_studentId ON achievements(studentId)")

      raw.execSQL(
        "CREATE TABLE academy_stories (id TEXT NOT NULL PRIMARY KEY, centerId TEXT NOT NULL, titleAr TEXT NOT NULL, titleTr TEXT NOT NULL, subtitleAr TEXT NOT NULL, subtitleTr TEXT NOT NULL, bodyAr TEXT NOT NULL, bodyTr TEXT NOT NULL, tagAr TEXT NOT NULL, tagTr TEXT NOT NULL, dateLabelAr TEXT NOT NULL, dateLabelTr TEXT NOT NULL, useGymHeroImage INTEGER NOT NULL, FOREIGN KEY(centerId) REFERENCES academies(centerId) ON DELETE CASCADE)",
      )
      raw.execSQL("CREATE INDEX index_academy_stories_centerId ON academy_stories(centerId)")

      raw.execSQL(
        "INSERT INTO academies VALUES ('ctr_v3', 'أكاديمية ج3', 'V3 Akademi', 'شعار', 'Slogan', 'إسطنبول', 'İstanbul', '05351234567', '₺', 'EMBLEM_CREST', NULL)",
      )
      raw.execSQL(
        "INSERT INTO coaches VALUES ('cch_v3', 'ctr_v3', NULL, 'مدرب ج3', 'V3 Koç', 'KICKBOXING', '05350000011')",
      )
      raw.execSQL(
        "INSERT INTO students VALUES ('stu_v3', 'ctr_v3', NULL, 'يوسف ج3', 'Yusuf V3', 'أحمد', 'سلمى', '2003-04-12', 'MALE', '22334455667', 'SYR', NULL, '05350000022', NULL, NULL, 'TR', 'Ist', 'Fatih', 'St 2', NULL, NULL, NULL, 'Ahmed', '05350000023', 1, 23, 'متقدم', 'Ileri', NULL, '2026-10-01', '', '', 94, 1)",
      )
      raw.execSQL(
        "INSERT INTO courses VALUES ('crs_v3', 'ctr_v3', 'كيك بوكسينغ', 'Kickboks', 'KICKBOXING', 'cch_v3', 'عام', 'Genel', '18:00', '18:00', 20, 2200)",
      )
      raw.execSQL(
        "INSERT INTO training_groups VALUES ('grp_v3', 'ctr_v3', 'crs_v3', 'cch_v3', 'المسائية', 'Aksam', '18:00', '18:00', 20)",
      )
      raw.execSQL(
        "INSERT INTO enrollments VALUES ('enr_v3', 'ctr_v3', 'stu_v3', 'crs_v3', 'grp_v3', 'ACTIVE', 1764547200000)",
      )
      raw.execSQL(
        "INSERT INTO subscriptions VALUES ('sub_v3', 'ctr_v3', 'stu_v3', 'crs_v3', 'enr_v3', 'خطة شهرية', 'Aylik Plan', 1, 2200, 2200, 0, '₺', 'CASH', '', '2026-12-01', '2027-01-01', 1764547200000, 1767225600000, 20, 'ACTIVE', NULL, NULL, '', NULL, '', 0, 1764547200000, 'يوسف ج3', 'Yusuf V3')",
      )
    } finally {
      raw.close()
    }

    val migratedDb =
      Room.databaseBuilder(context, AcademyDatabase::class.java, migFile.absolutePath)
        .addMigrations(
          AcademyDatabase.MIGRATION_1_2,
          AcademyDatabase.MIGRATION_2_3,
          AcademyDatabase.MIGRATION_3_4,
          AcademyDatabase.MIGRATION_4_5,
          AcademyDatabase.MIGRATION_5_6,
          AcademyDatabase.MIGRATION_6_7,
          AcademyDatabase.MIGRATION_7_8,
          AcademyDatabase.MIGRATION_8_9,
        )
        .allowMainThreadQueries()
        .build()
    try {
      assertEquals(1, migratedDb.coreDao().countAcademies())
      val subs = migratedDb.operationsDao().getAllSubscriptionsForCenter("ctr_v3")
      assertEquals(1, subs.size)
      assertEquals(2200, subs.single().paidAmount)

      // Verify unique openLockKey constraint on v4 table
      migratedDb.attendanceDao().insertAttendanceLog(
        AcademyAttendanceEntity(
          attendanceId = "att_mig_1",
          centerId = "ctr_v3",
          studentId = "stu_v3",
          dateIso = "2026-12-06",
          checkInTime = "18:00",
          checkInEpochMs = 1765044000000L,
          status = GeneralAttendanceStatus.OPEN,
          studentNameSnapshotAr = "يوسف ج3",
          studentNameSnapshotTr = "Yusuf V3",
          openLockKey = "ctr_v3:stu_v3",
        ),
      )
      var threwUniqueViolation = false
      try {
        migratedDb.attendanceDao().insertAttendanceLog(
          AcademyAttendanceEntity(
            attendanceId = "att_mig_2",
            centerId = "ctr_v3",
            studentId = "stu_v3",
            dateIso = "2026-12-06",
            checkInTime = "18:05",
            checkInEpochMs = 1765044300000L,
            status = GeneralAttendanceStatus.OPEN,
            studentNameSnapshotAr = "يوسف ج3",
            studentNameSnapshotTr = "Yusuf V3",
            openLockKey = "ctr_v3:stu_v3",
          ),
        )
      } catch (_: SQLiteConstraintException) {
        threwUniqueViolation = true
      }
      assertTrue(threwUniqueViolation)
    } finally {
      migratedDb.close()
    }
  }

  // 9. Compose UI flow: Student Check-In / Check-Out (AR RTL), Manager Settings QR & Attendance KPIs/Correction (TR LTR & AR RTL)
  @Test
  fun composeUi_studentAttendance_managerQrSettings_andManagerAttendance_workInArAndTr() = runBlocking {
    repository.ensureSeeded()
    val qrPair = repository.getOrEnsureAcademyQrPair(centerId)
    val initialSnap = repository.observeCenterSnapshot(centerId, activeStudentId = "stu_001").first()
    val tarik = initialSnap.students.first { it.id == "stu_001" }

    var logsState by mutableStateOf(initialSnap.academyAttendanceLogs)
    var auditState by mutableStateOf(emptyList<AttendanceAuditLog>())
    var currentLanguage by mutableStateOf(AppLanguage.AR)
    var qrState by mutableStateOf<AcademyQrPair?>(qrPair)

    var showStudentScreen by mutableStateOf(true)
    var showManagerSettings by mutableStateOf(false)
    var showManagerAttendance by mutableStateOf(false)

    composeRule.setContent {
      val strings = localizedStrings(currentLanguage)
      val dir = if (currentLanguage == AppLanguage.AR) LayoutDirection.Rtl else LayoutDirection.Ltr
      val uiState =
        AcademyUiState(
          activeCenterId = centerId,
          activeUserId = tarik.student.userId ?: SampleAcademyData.DEFAULT_STUDENT_USER_ID,
          language = currentLanguage,
          currentRole = if (showStudentScreen) UserRole.STUDENT else UserRole.MANAGER,
          profile = initialSnap.profile,
          students = initialSnap.students,
          courses = initialSnap.courses,
          groups = initialSnap.groups,
          enrollments = initialSnap.enrollments,
          attendance = initialSnap.attendance,
          academyAttendanceLogs = logsState,
          attendanceAuditLogs = auditState,
          academyQrPair = if (showStudentScreen) null else qrState,
        )
      CompositionLocalProvider(LocalLayoutDirection provides dir) {
        RingFlowTheme {
          when {
            showStudentScreen ->
              StudentAttendanceScreen(
                state = uiState,
                strings = strings,
                onCheckInQr = { code ->
                  repository.checkInStudentWithQr(centerId, tarik.id, code).onSuccess { log ->
                    logsState = listOf(log) + logsState
                  }
                },
                onCheckOutQr = { code ->
                  repository.checkOutStudentWithQr(centerId, tarik.id, code).onSuccess { log ->
                    logsState = logsState.map { if (it.attendanceId == log.attendanceId) log else it }
                  }
                },
              )
            showManagerSettings ->
              SettingsScreen(
                state = uiState,
                strings = strings,
                onUpdateProfile = {},
                onClearSettingsFeedback = {},
                onSelectLanguage = {},
                onSelectTheme = {},
                onLogout = {},
                onOpenSetupWizard = {},
                onResetDemoData = {},
                onEnsureQrReady = {},
                onRegenerateQrToken = { type ->
                  repository.regenerateAcademyQrToken(centerId, type, "manager_1").onSuccess { pair ->
                    qrState = pair
                  }
                },
              )
            showManagerAttendance ->
              AttendanceScreen(
                state = uiState,
                strings = strings,
                onUpdateStatus = { _, _ -> },
                onMarkAllPresent = {},
                onCorrectGeneralAttendance = { attId, status, inTime, outTime, reason ->
                  repository.correctGeneralAttendance(
                    centerId = centerId,
                    attendanceId = attId,
                    newStatus = status,
                    newCheckInTime = inTime,
                    newCheckOutTime = outTime,
                    reason = reason,
                    performedBy = "manager_1",
                    canCorrect = true,
                  ).onSuccess { updated ->
                    logsState = logsState.map { if (it.attendanceId == updated.attendanceId) updated else it }
                    auditState = db.attendanceDao().observeAttendanceAuditLogs(centerId).first().map { entity ->
                      AttendanceAuditLog(
                        auditId = entity.auditId,
                        centerId = entity.centerId,
                        attendanceId = entity.attendanceId,
                        studentId = entity.studentId,
                        scope = entity.scope,
                        actionType = entity.actionType,
                        oldStatus = entity.oldStatus,
                        newStatus = entity.newStatus,
                        oldCheckInTime = entity.oldCheckInTime,
                        newCheckInTime = entity.newCheckInTime,
                        oldCheckOutTime = entity.oldCheckOutTime,
                        newCheckOutTime = entity.newCheckOutTime,
                        reason = entity.reason,
                        performedBy = entity.performedBy,
                        createdAtEpochMs = entity.createdAtEpochMs,
                      )
                    }
                  }
                },
              )
          }
        }
      }
    }

    composeRule.waitForIdle()
    // Student Check-In in AR
    composeRule.onNodeWithTag("student_no_open_attendance_card").assertIsDisplayed()
    composeRule.onNodeWithTag("student_checkin_button").assertDoesNotExist()
    composeRule.onNodeWithTag("student_checkout_button").assertDoesNotExist()
    composeRule.onNodeWithTag("student_course_qr_button").assertDoesNotExist()
    composeRule.onNodeWithTag("student_smart_qr_scan_button").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("qr_manual_input").performScrollTo().performTextInput(qrPair.checkInPayload)
    composeRule.onNodeWithTag("qr_manual_submit_button").performClick()
    composeRule.waitUntil(5_000L) {
      composeRule.onAllNodesWithText("تم تسجيل الدخول بنجاح", substring = true).fetchSemanticsNodes().isNotEmpty()
    }
    composeRule.onNodeWithTag("student_open_attendance_card").assertIsDisplayed()

    // Switch to Manager Attendance (AR RTL) -> verify KPIs & test manual correction
    showStudentScreen = false
    showManagerAttendance = true
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("kpi_total_present_today").assertIsDisplayed()
    composeRule.onNodeWithTag("kpi_currently_inside").assertIsDisplayed()
    composeRule.onNodeWithTag("kpi_open_records").assertIsDisplayed()

    val createdLogId = logsState.first().attendanceId
    composeRule.onNodeWithTag("manager_attendance_list")
      .performScrollToNode(hasTestTag("att_correct_$createdLogId"))
    composeRule.onNodeWithTag("att_correct_$createdLogId").performClick()
    composeRule.waitForIdle()

    // Blank reason -> displays localized error
    composeRule.onNodeWithTag("corr_status_completed").performClick()
    composeRule.onNodeWithTag("corr_checkout_input").performScrollTo().performTextInput("20:30")
    composeRule.onNodeWithTag("corr_save_button").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("corr_error_text").performScrollTo().assertIsDisplayed()

    // Fill mandatory reason -> saves & appears in Audit tab
    composeRule.onNodeWithTag("corr_reason_input").performScrollTo().performTextInput("خروج مصحح يدوياً")
    composeRule.onNodeWithTag("corr_save_button").performClick()
    composeRule.waitUntil(5_000L) { logsState.first().status == GeneralAttendanceStatus.COMPLETED }

    composeRule.onNodeWithTag("att_mode_audit").performClick()
    composeRule.waitForIdle()
    assertTrue(auditState.isNotEmpty())
    composeRule.onNodeWithTag("manager_attendance_list")
      .performScrollToNode(hasTestTag("att_audit_${auditState.first().auditId}"))

    // Switch to Manager Settings (Turkish LTR) -> verify QR section & regenerate
    showManagerAttendance = false
    showManagerSettings = true
    currentLanguage = AppLanguage.TR
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("settings_list").performScrollToNode(hasTestTag("regen_checkin_qr_btn"))
    composeRule.onNodeWithTag("regen_checkin_qr_btn").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("confirm_regenerate_qr_btn").performClick()
    composeRule.waitUntil(5_000L) { qrState?.checkInPayload != qrPair.checkInPayload }
  }

  // 10. Phase 1 visual fixes on narrow 320.dp screen (AR & TR) + "من .. إلى .." date format without "<-"
  @Test
  fun phase1VisualFixes_renewDialog320dpAndDateRangeFormat_renderCompletelyWithoutClipping() = runBlocking {
    repository.ensureSeeded()
    val snap =
      repository.observeCenterSnapshot(centerId, activeStudentId = SampleAcademyData.DEFAULT_STUDENT_ID).first()
    val student = snap.students.first()
    val sampleSub =
      Subscription(
        subscriptionId = "sub_vis_01",
        centerId = centerId,
        studentId = student.id,
        courseId = "crs_001",
        enrollmentId = "enr_vis_01",
        planTitle = BilingualText("كيك بوكسينغ", "Kickboks"),
        amount = 2400,
        paidAmount = 2400,
        remainingAmount = 0,
        startDateIso = "2026-12-04",
        endDateIso = "2027-01-04",
        startDateEpochMs = 1764806400000L,
        endDateEpochMs = 1767484800000L,
        daysRemaining = 25,
        status = SubscriptionStatus.ACTIVE,
        studentNameSnapshot = student.name,
      )

    var lang by mutableStateOf(AppLanguage.AR)
    var showProfileModal by mutableStateOf(false)

    composeRule.setContent {
      val strings = localizedStrings(lang)
      val dir = if (lang == AppLanguage.AR) LayoutDirection.Rtl else LayoutDirection.Ltr
      val itemWithSub = student.copy(subscriptions = listOf(sampleSub), latestSubscription = sampleSub)
      val testState =
        AcademyUiState(
          activeCenterId = centerId,
          language = lang,
          currentRole = UserRole.MANAGER,
          profile = snap.profile,
          students = listOf(itemWithSub),
          courses = snap.courses,
          groups = snap.groups,
          subscriptions = listOf(sampleSub),
        )
      CompositionLocalProvider(LocalLayoutDirection provides dir) {
        RingFlowTheme {
          Box(modifier = Modifier.width(320.dp)) {
            if (!showProfileModal) {
              RenewSubscriptionDialog(
                subscription = sampleSub,
                studentItem = itemWithSub,
                state = testState,
                enrolledCourses = snap.courses.filter { it.id == sampleSub.courseId },
                existingOldDebt = 0,
                defaultPrice = 2400,
                currency = "₺",
                strings = strings,
                canRecordStandaloneCharge = true,
                onDismiss = {},
                onConfirm = { Result.success(sampleSub) },
              )
            } else {
              StudentProfileModal(
                item = itemWithSub,
                state = testState,
                strings = strings,
                onRenewSubscription = {},
                onCheckNationalId = { _, _ -> false },
                onSaveEditedStudent = { Result.success(Unit) },
                onDismiss = {},
              )
            }
          }
        }
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("debt_equation_summary").assertIsDisplayed()
    composeRule.onNodeWithTag("renew_type_dropdown").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithText("مجاني").assertExists()
    composeRule.onNodeWithText("دفعة جزئية").assertExists()
    composeRule.onNodeWithTag("renew_type_option_3")
      .fetchSemanticsNode()
      .config[androidx.compose.ui.semantics.SemanticsActions.OnClick]
      .action
      ?.invoke()

    lang = AppLanguage.TR
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("renew_type_dropdown").performScrollTo().assertIsDisplayed()
    val trTypeValue =
      composeRule.onNodeWithTag("renew_type_dropdown")
        .fetchSemanticsNode()
        .config[androidx.compose.ui.semantics.SemanticsProperties.EditableText]
        .text
    assertEquals("Ücretsiz", trTypeValue)

    lang = AppLanguage.AR
    showProfileModal = true
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("toggle_subscription_details_button").performScrollTo().performClick()
    composeRule.waitForIdle()
    val rangeNodes = composeRule.onAllNodesWithText("من 2026-12-04 إلى 2027-01-04", substring = true)
    assertEquals(2, rangeNodes.fetchSemanticsNodes().size)
    rangeNodes[0].performScrollTo().assertIsDisplayed()
    rangeNodes[1].performScrollTo().assertIsDisplayed()
    assertTrue(composeRule.onAllNodesWithText("<-", substring = true).fetchSemanticsNodes().isEmpty())
  }

  // 11. Non-default centerId: ensureSeeded + manager login resolve actual centerId & expose QR pair
  @Test
  fun nonDefaultCenterId_ensureSeededAndManagerLogin_resolveActualCenterAndDisplayQr(): Unit = runBlocking {
    val customCenterId = "ctr_custom_99"
    db.coreDao().upsertAcademy(
      Academy(
        centerId = customCenterId,
        nameAr = "أكاديمية النخبة الخاصة",
        nameTr = "Özel Elit Akademi",
        taglineAr = "شعار خاص",
        taglineTr = "Özel Slogan",
        cityAr = "إسطنبول",
        cityTr = "İstanbul",
        phone = "05351112233",
        currencySymbol = "₺",
        logoPreset = LogoPreset.GOLD_GLOVE,
      ).toEntity(),
    )

    val prefsFile = File(tempDir, "custom_center_prefs.preferences_pb")
    val prefsScope = CoroutineScope(Dispatchers.IO + Job())
    try {
      val prefsRepo =
        AppPreferencesRepository(
          PreferenceDataStoreFactory.create(scope = prefsScope, produceFile = { prefsFile }),
        )
      val customRepo = OfflineFirstAcademyRepository(db, prefsRepo)
      val authRepo =
        LocalSessionAuthRepository(
          coreDao = db.coreDao(),
          academyRepository = customRepo,
          preferencesRepository = prefsRepo,
          cloudSyncGateway = UnconfiguredCloudSyncGateway(),
        )
      // Configure manager in custom center BEFORE calling ensureSeeded()
      authRepo.configureManagerAccount(
        centerId = customCenterId,
        username = "custom_mgr",
        rawPassword = "Manager@99",
        confirmPassword = "Manager@99",
      ).getOrThrow()

      // Call ensureSeeded() with NO args (even though activeCenterId in prefs defaults to DEFAULT_CENTER_ID)
      customRepo.ensureSeeded()

      val defaultCenterTokens = db.attendanceDao().observeQrTokens(SampleAcademyData.DEFAULT_CENTER_ID).first()
      val customCenterTokens = db.attendanceDao().observeQrTokens(customCenterId).first()
      assertTrue(defaultCenterTokens.isEmpty())
      assertEquals(2, customCenterTokens.size)

      // Create ViewModel & log in while prefs still starts on DEFAULT_CENTER_ID
      prefsRepo.setSetupComplete(true)
      val vm = AcademyViewModel(customRepo, authRepo)
      val collectorJob = launch(Dispatchers.Default) { vm.uiState.collect {} }
      try {
        kotlinx.coroutines.yield()
        vm.login(UserRole.MANAGER, "custom_mgr", "Manager@99")

        val deadline = System.currentTimeMillis() + 10_000L
        while (System.currentTimeMillis() < deadline) {
          shadowOf(Looper.getMainLooper()).idle()
          val st = vm.uiState.value
          if (st.isLoggedIn && st.academyQrPair != null) break
          kotlinx.coroutines.delay(25L)
        }

        val loggedInState = vm.uiState.value
        assertTrue(loggedInState.isLoggedIn)
        assertEquals(UserRole.MANAGER, loggedInState.currentRole)
        assertTrue(loggedInState.permissions.canManageAcademySettings)
        assertEquals(customCenterId, loggedInState.activeCenterId)
        assertEquals(customCenterId, loggedInState.profile.centerId)
        assertNotNull(loggedInState.academyQrPair)
        assertEquals(customCenterId, loggedInState.academyQrPair?.centerId)

        composeRule.setContent {
          val strings = localizedStrings(AppLanguage.AR)
          CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            RingFlowTheme {
              SettingsScreen(
                state = loggedInState,
                strings = strings,
                onUpdateProfile = {},
                onClearSettingsFeedback = {},
                onSelectLanguage = {},
                onSelectTheme = {},
                onLogout = {},
                onOpenSetupWizard = {},
                onResetDemoData = {},
                onEnsureQrReady = {},
                onRegenerateQrToken = { Result.failure(IllegalStateException()) },
              )
            }
          }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_qr_section").assertIsDisplayed()
        composeRule.onNodeWithTag("print_checkin_qr_btn").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("print_checkout_qr_btn").performScrollTo().assertIsDisplayed()
      } finally {
        collectorJob.cancel()
        prefsScope.coroutineContext[Job]?.cancelAndJoin()
      }
    } finally {
      prefsScope.cancel()
    }
  }

  // 12. SettingsScreen never hides QR section when qrPair == null; shows loading, error & Retry
  @Test
  fun settingsQrSection_neverHiddenWhenUnavailable_showsLoadingErrorAndRetry() = runBlocking {
    repository.ensureSeeded()
    val snap = repository.observeCenterSnapshot(centerId, activeStudentId = "stu_001").first()

    var qrLoading by mutableStateOf(true)
    var qrLoadError by mutableStateOf(false)
    var retryCount = 0

    composeRule.setContent {
      val strings = localizedStrings(AppLanguage.AR)
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        RingFlowTheme {
          SettingsScreen(
            state =
              AcademyUiState(
                activeCenterId = centerId,
                language = AppLanguage.AR,
                currentRole = UserRole.MANAGER,
                profile = snap.profile,
                academyQrPair = null,
                qrLoading = qrLoading,
                qrLoadError = qrLoadError,
              ),
            strings = strings,
            onUpdateProfile = {},
            onClearSettingsFeedback = {},
            onSelectLanguage = {},
            onSelectTheme = {},
            onLogout = {},
            onOpenSetupWizard = {},
            onResetDemoData = {},
            onEnsureQrReady = { retryCount++ },
            onRegenerateQrToken = { Result.failure(IllegalStateException()) },
          )
        }
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("settings_qr_section").assertIsDisplayed()
    composeRule.onNodeWithTag("qr_loading_state").performScrollTo().assertIsDisplayed()

    // Switch to error state -> shows error card and interactive Retry button
    qrLoading = false
    qrLoadError = true
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("settings_qr_section").assertIsDisplayed()
    composeRule.onNodeWithTag("qr_error_state").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("qr_retry_button").performScrollTo().performClick()
    assertTrue(retryCount >= 1)
  }

  // 13. Full App Close & Reopen Persistence: QR codes remain valid & visible after ViewModel/DB/DataStore restart
  @Test
  fun managerQrSettings_persistAcrossFullAppCloseAndReopen(): Unit = runBlocking {
    val prefsFile = File(tempDir, "restart_prefs.preferences_pb")
    val customCenterId = "ctr_restart_77"
    db.coreDao().upsertAcademy(
      Academy(
        centerId = customCenterId,
        nameAr = "أكاديمية الثبات",
        nameTr = "Kalıcı Akademi",
        taglineAr = "انضباط",
        taglineTr = "Disiplin",
        cityAr = "أنقرة",
        cityTr = "Ankara",
        phone = "05359991122",
        currencySymbol = "₺",
        logoPreset = LogoPreset.BOXING_SHIELD,
      ).toEntity(),
    )

    // --- Session 1: Configure manager, login, ensure QR, regenerate check-in QR ---
    val scope1 = CoroutineScope(Dispatchers.IO + Job())
    val originalCheckInPayload: String
    val rotatedPair: AcademyQrPair
    try {
      val prefs1 =
        AppPreferencesRepository(
          PreferenceDataStoreFactory.create(scope = scope1, produceFile = { prefsFile }),
        )
      val repo1 = OfflineFirstAcademyRepository(db, prefs1)
      val auth1 =
        LocalSessionAuthRepository(
          coreDao = db.coreDao(),
          academyRepository = repo1,
          preferencesRepository = prefs1,
          cloudSyncGateway = UnconfiguredCloudSyncGateway(),
        )
      auth1.configureManagerAccount(customCenterId, "boss_mgr", "Boss@2026", "Boss@2026").getOrThrow()
      prefs1.setSetupComplete(true)
      val vm1 = AcademyViewModel(repo1, auth1)
      val collect1 = launch(Dispatchers.Default) { vm1.uiState.collect {} }
      try {
        kotlinx.coroutines.yield()
        vm1.login(UserRole.MANAGER, "boss_mgr", "Boss@2026")

        val dl1 = System.currentTimeMillis() + 10_000L
        while (System.currentTimeMillis() < dl1) {
          shadowOf(Looper.getMainLooper()).idle()
          val st = vm1.uiState.value
          if (st.isLoggedIn && !st.authSubmitting && !st.qrLoading && st.academyQrPair != null) break
          kotlinx.coroutines.delay(25L)
        }
        val initialPair = vm1.uiState.value.academyQrPair!!
        originalCheckInPayload = initialPair.checkInPayload
        val regenDeferred = async(Dispatchers.Default) { vm1.regenerateAcademyQrToken(QrTokenType.ACADEMY_CHECK_IN) }
        val regenDl = System.currentTimeMillis() + 10_000L
        while (!regenDeferred.isCompleted && System.currentTimeMillis() < regenDl) {
          shadowOf(Looper.getMainLooper()).idle()
          kotlinx.coroutines.delay(25L)
        }
        rotatedPair = regenDeferred.await().getOrThrow()
        assertNotEquals(originalCheckInPayload, rotatedPair.checkInPayload)
        assertEquals(initialPair.checkOutPayload, rotatedPair.checkOutPayload)
      } finally {
        collect1.cancel()
      }
    } finally {
      scope1.coroutineContext[Job]?.cancelAndJoin()
    }
    db.close()

    // --- Session 2: Simulate full process restart (reopen Room DB + DataStore + ViewModel) ---
    db = openDatabase()
    val scope2 = CoroutineScope(Dispatchers.IO + Job())
    try {
      val prefs2 =
        AppPreferencesRepository(
          PreferenceDataStoreFactory.create(scope = scope2, produceFile = { prefsFile }),
        )
      val repo2 = OfflineFirstAcademyRepository(db, prefs2)
      val auth2 =
        LocalSessionAuthRepository(
          coreDao = db.coreDao(),
          academyRepository = repo2,
          preferencesRepository = prefs2,
          cloudSyncGateway = UnconfiguredCloudSyncGateway(),
        )
      val vm2 = AcademyViewModel(repo2, auth2)
      val collect2 = launch(Dispatchers.Default) { vm2.uiState.collect {} }
      try {
        kotlinx.coroutines.yield()

        val dl2 = System.currentTimeMillis() + 10_000L
        while (System.currentTimeMillis() < dl2) {
          shadowOf(Looper.getMainLooper()).idle()
          val st = vm2.uiState.value
          if (st.isLoaded && st.isLoggedIn && !st.qrLoading && st.academyQrPair != null) break
          kotlinx.coroutines.delay(25L)
        }

        val restored = vm2.uiState.value
        assertTrue(restored.isLoggedIn)
        assertEquals(UserRole.MANAGER, restored.currentRole)
        assertTrue(restored.permissions.canManageAcademySettings)
        assertEquals(customCenterId, restored.activeCenterId)
        assertNotNull(restored.academyQrPair)
        assertEquals(rotatedPair.checkInPayload, restored.academyQrPair?.checkInPayload)
        assertEquals(rotatedPair.checkOutPayload, restored.academyQrPair?.checkOutPayload)

        // Old Check-In token must remain REVOKED in Room after restart
        val tokensAfterRestart = db.attendanceDao().observeQrTokens(customCenterId).first()
        assertEquals(
          1,
          tokensAfterRestart.count {
            it.tokenType == QrTokenType.ACADEMY_CHECK_IN && it.status == QrTokenStatus.REVOKED
          },
        )
        assertEquals(
          1,
          tokensAfterRestart.count {
            it.tokenType == QrTokenType.ACADEMY_CHECK_IN && it.status == QrTokenStatus.ACTIVE
          },
        )

        composeRule.setContent {
          val strings = localizedStrings(restored.language)
          CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            RingFlowTheme {
              SettingsScreen(
                state = restored,
                strings = strings,
                onUpdateProfile = {},
                onClearSettingsFeedback = {},
                onSelectLanguage = {},
                onSelectTheme = {},
                onLogout = {},
                onOpenSetupWizard = {},
                onResetDemoData = {},
                onEnsureQrReady = vm2::ensureAcademyQrTokensReady,
                onRegenerateQrToken = vm2::regenerateAcademyQrToken,
              )
            }
          }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_qr_section").assertIsDisplayed()
        composeRule.onNodeWithTag("print_checkin_qr_btn").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("save_checkout_qr_btn").performScrollTo().assertIsDisplayed()
      } finally {
        collect2.cancel()
      }
    } finally {
      scope2.coroutineContext[Job]?.cancelAndJoin()
    }
  }
}
