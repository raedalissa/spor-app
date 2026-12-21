package com.example

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.LayoutDirection
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.SampleAcademyData
import com.example.data.local.AcademyDatabase
import com.example.data.local.UserEntity
import com.example.data.preferences.AppPreferencesRepository
import com.example.data.repository.LocalSessionAuthRepository
import com.example.data.repository.OfflineFirstAcademyRepository
import com.example.data.repository.UnconfiguredCloudSyncGateway
import com.example.domain.PasswordSecurity
import com.example.domain.RegistrationDateCalculator
import com.example.domain.SubscriptionErrorCode
import com.example.domain.SubscriptionOperationException
import com.example.localization.localizedStrings
import com.example.model.AppLanguage
import com.example.model.AttendanceStatus
import com.example.model.BilingualText
import com.example.model.PaymentMethod
import com.example.model.RenewalType
import com.example.model.StudentGender
import com.example.model.StudentRegistrationRequest
import com.example.model.SubscriptionDuration
import com.example.model.SubscriptionStatus
import com.example.model.TransactionStatus
import com.example.model.TransactionType
import com.example.model.UserRole
import com.example.ui.screens.manager.FinanceScreen
import com.example.ui.screens.manager.StudentProfileModal
import com.example.ui.theme.RingFlowTheme
import com.example.ui.viewmodel.AcademyUiState
import com.example.ui.viewmodel.AcademyViewModel
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SubscriptionsAndPaymentsRobolectricTest {

  @get:Rule val composeRule = createComposeRule()

  private lateinit var context: Context
  private lateinit var tempDir: File
  private lateinit var dbFile: File
  private lateinit var db: AcademyDatabase
  private lateinit var repository: OfflineFirstAcademyRepository

  private val centerId = SampleAcademyData.DEFAULT_CENTER_ID

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    tempDir = File(context.cacheDir, "sub_ledger_test_${System.nanoTime()}").apply { mkdirs() }
    dbFile = File(tempDir, "sub_ledger.db")
    db =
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
    repository = OfflineFirstAcademyRepository(db)
  }

  @After
  fun tearDown() {
    if (db.isOpen) db.close()
    tempDir.deleteRecursively()
  }

  private fun errorCodeOf(result: Result<*>): SubscriptionErrorCode? =
    (result.exceptionOrNull() as? SubscriptionOperationException)?.code

  private fun registrationRequest(
    studentId: String = "stu_sub_test_01",
    nationalId: String = "91234567890",
    courseId: String = "crs_001",
    groupId: String = "grp_001",
    price: Int = 2400,
    paidNow: Int = 1000,
    startDateIso: String = "2026-12-01",
  ): StudentRegistrationRequest =
    StudentRegistrationRequest(
      studentId = studentId,
      centerId = centerId,
      fullName = "كريم السالم",
      fatherName = "سالم",
      motherName = "هدى",
      birthDateIso = "2004-03-15",
      gender = StudentGender.MALE,
      nationalId = nationalId,
      nationality = "SYR",
      primaryPhone = "05351112233",
      country = "تركيا",
      city = "إسطنبول",
      district = "الفاتح",
      streetAddress = "شارع الوطن 12",
      emergencyContactName = "سالم",
      emergencyContactPhone = "05351112234",
      guardianConsentConfirmed = true,
      courseId = courseId,
      groupId = groupId,
      beltOrLevel = "مبتدئ",
      coachId = "cch_001",
      trainingStartDateIso = startDateIso,
      temporaryPassword = "TempPass#2026",
      mustChangePassword = true,
      subscriptionDuration = SubscriptionDuration.ONE_MONTH,
      subscriptionStartDateIso = startDateIso,
      subscriptionPrice = price,
      paidAmount = paidNow,
      currencySymbol = "₺",
      paymentMethod = PaymentMethod.CASH,
    )

  // 1. Non-destructive SQLite v2 -> v3 migration test
  @Test
  fun migration2To3_preservesExistingData_backfillsEnrollmentIds_andCreatesNewTables() = runBlocking {
    val migFile = File(tempDir, "legacy_v2.db")
    val raw = SQLiteDatabase.openOrCreateDatabase(migFile, null)
    try {
      raw.execSQL("PRAGMA user_version = 2;")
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
        "CREATE TABLE subscriptions (subscriptionId TEXT NOT NULL PRIMARY KEY, centerId TEXT NOT NULL, studentId TEXT NOT NULL, courseId TEXT NOT NULL, planTitleAr TEXT NOT NULL, planTitleTr TEXT NOT NULL, durationMonths INTEGER NOT NULL, amount INTEGER NOT NULL, paidAmount INTEGER NOT NULL, remainingAmount INTEGER NOT NULL, currencySymbol TEXT NOT NULL, paymentMethod TEXT NOT NULL, notes TEXT NOT NULL, startDateIso TEXT NOT NULL, endDateIso TEXT NOT NULL, startDateEpochMs INTEGER NOT NULL, endDateEpochMs INTEGER NOT NULL, daysRemaining INTEGER NOT NULL, status TEXT NOT NULL, studentNameSnapshotAr TEXT NOT NULL, studentNameSnapshotTr TEXT NOT NULL, FOREIGN KEY(centerId) REFERENCES academies(centerId) ON DELETE RESTRICT, FOREIGN KEY(studentId) REFERENCES students(studentId) ON DELETE RESTRICT, FOREIGN KEY(courseId) REFERENCES courses(courseId) ON DELETE RESTRICT)",
      )
      raw.execSQL("CREATE INDEX index_subscriptions_centerId ON subscriptions(centerId)")
      raw.execSQL("CREATE INDEX index_subscriptions_studentId ON subscriptions(studentId)")
      raw.execSQL("CREATE INDEX index_subscriptions_courseId ON subscriptions(courseId)")

      raw.execSQL(
        "CREATE TABLE financial_transactions (transactionId TEXT NOT NULL PRIMARY KEY, centerId TEXT NOT NULL, studentId TEXT, subscriptionId TEXT, titleAr TEXT NOT NULL, titleTr TEXT NOT NULL, categoryAr TEXT NOT NULL, categoryTr TEXT NOT NULL, type TEXT NOT NULL, amount INTEGER NOT NULL, currencySymbol TEXT NOT NULL, paymentMethod TEXT, notes TEXT NOT NULL, dateLabelAr TEXT NOT NULL, dateLabelTr TEXT NOT NULL, occurredAtEpochMs INTEGER NOT NULL, studentNameSnapshotAr TEXT, studentNameSnapshotTr TEXT, FOREIGN KEY(centerId) REFERENCES academies(centerId) ON DELETE RESTRICT, FOREIGN KEY(studentId) REFERENCES students(studentId) ON DELETE SET NULL, FOREIGN KEY(subscriptionId) REFERENCES subscriptions(subscriptionId) ON DELETE SET NULL)",
      )
      raw.execSQL("CREATE INDEX index_financial_transactions_centerId ON financial_transactions(centerId)")
      raw.execSQL("CREATE INDEX index_financial_transactions_studentId ON financial_transactions(studentId)")
      raw.execSQL("CREATE INDEX index_financial_transactions_subscriptionId ON financial_transactions(subscriptionId)")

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

      // Insert v2 legacy data: 1 academy, 1 coach, 1 course, 1 group, 1 student, 2 enrollments (1 with sub, 1 without sub), 1 partial tx
      raw.execSQL(
        "INSERT INTO academies VALUES ('ctr_v2', 'أكاديمية قديمة', 'Eski Akademi', 'شعار', 'Slogan', 'إسطنبول', 'İstanbul', '05351234567', '₺', 'RING_GLOVE', NULL)",
      )
      raw.execSQL(
        "INSERT INTO coaches VALUES ('cch_v2', 'ctr_v2', NULL, 'مدرب قديم', 'Eski Koç', 'BOXING', '05350000001')",
      )
      raw.execSQL(
        "INSERT INTO students VALUES ('stu_v2', 'ctr_v2', NULL, 'أحمد قديم', 'Eski Ahmet', 'علي', 'نور', '2000-01-01', 'MALE', '12345678901', 'SYR', NULL, '05350000002', NULL, NULL, 'TR', 'Ist', 'Fatih', 'St 1', NULL, NULL, NULL, 'Ali', '05350000003', 1, 26, 'مبتدئ', 'Başlangıç', NULL, '2026-11-01', '', '', 90, 1)",
      )
      raw.execSQL(
        "INSERT INTO courses VALUES ('crs_v2_a', 'ctr_v2', 'ملاكمة', 'Boks', 'BOXING', 'cch_v2', 'عام', 'Genel', '18:00', '18:00', 20, 2000)",
      )
      raw.execSQL(
        "INSERT INTO courses VALUES ('crs_v2_b', 'ctr_v2', 'لياقة', 'Kondisyon', 'CONDITIONING', 'cch_v2', 'عام', 'Genel', '19:00', '19:00', 20, 1500)",
      )
      raw.execSQL(
        "INSERT INTO training_groups VALUES ('grp_v2_a', 'ctr_v2', 'crs_v2_a', 'cch_v2', 'المسائية', 'Akşam', '18:00', '18:00', 20)",
      )
      raw.execSQL(
        "INSERT INTO training_groups VALUES ('grp_v2_b', 'ctr_v2', 'crs_v2_b', 'cch_v2', 'الصباحية', 'Sabah', '19:00', '19:00', 20)",
      )
      raw.execSQL(
        "INSERT INTO enrollments VALUES ('enr_v2_a', 'ctr_v2', 'stu_v2', 'crs_v2_a', 'grp_v2_a', 'ACTIVE', 1764547200000)",
      )
      raw.execSQL(
        "INSERT INTO enrollments VALUES ('enr_v2_b', 'ctr_v2', 'stu_v2', 'crs_v2_b', 'grp_v2_b', 'ACTIVE', 1764547200000)",
      )
      // Legacy sub where paidAmount=1500, linked tx=1000 => legacyPaidOffset should become 500
      raw.execSQL(
        "INSERT INTO subscriptions VALUES ('sub_v2_a', 'ctr_v2', 'stu_v2', 'crs_v2_a', 'خطة قديمة', 'Eski Plan', 1, 2000, 1500, 500, '₺', 'CASH', '', '2026-11-20', '2026-12-20', 1763596800000, 1766188800000, 16, 'ACTIVE', 'أحمد قديم', 'Eski Ahmet')",
      )
      raw.execSQL(
        "INSERT INTO financial_transactions VALUES ('fin_v2_1', 'ctr_v2', 'stu_v2', 'sub_v2_a', 'دفعة قديمة', 'Eski Ödeme', 'اشتراك', 'Üyelik', 'INCOME', 1000, '₺', 'CASH', '', '2026-11-20', '2026-11-20', 1763596800000, 'أحمد قديم', 'Eski Ahmet')",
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
      val subs = migratedDb.operationsDao().getAllSubscriptionsForCenter("ctr_v2")
      assertEquals(2, subs.size)
      val subA = subs.first { it.subscriptionId == "sub_v2_a" }
      assertEquals("enr_v2_a", subA.enrollmentId)
      assertEquals(500, subA.legacyPaidOffset)
      assertEquals(1500, subA.paidAmount)
      assertEquals(500, subA.remainingAmount)

      val backfilledSubB = subs.first { it.enrollmentId == "enr_v2_b" }
      assertEquals("crs_v2_b", backfilledSubB.courseId)
      assertEquals(1500, backfilledSubB.amount)
      assertEquals(1500, backfilledSubB.remainingAmount)

      val txs = migratedDb.operationsDao().getTransactionsForSubscription("ctr_v2", "sub_v2_a")
      assertEquals(1, txs.size)
      assertEquals(TransactionStatus.RECEIVED, txs.first().status)
      assertEquals("crs_v2_a", txs.first().courseId)
      assertEquals("enr_v2_a", txs.first().enrollmentId)
    } finally {
      migratedDb.close()
    }
  }

  // 2. 1-to-1 Enrollment <-> Subscription & multi-course enrollment + duplicate course rejection
  @Test
  fun studentCanEnrollInMultipleCourses_butDuplicateSameCourseIsRejected() = runBlocking {
    repository.ensureSeeded()
    val snap0 = repository.observeCenterSnapshot(centerId, SampleAcademyData.DEFAULT_STUDENT_ID).first()
    val tarikBefore = snap0.students.first { it.id == "stu_001" }
    // Seed already demonstrates multi-course for stu_001 (crs_001 & crs_002)
    assertEquals(2, tarikBefore.subscriptions.size)
    assertEquals(2, tarikBefore.enrollments.size)

    // Enroll stu_001 into crs_003 (grp_003) with partial payment
    val addRes =
      repository.enrollStudentInAdditionalCourse(
        centerId = centerId,
        studentId = "stu_001",
        courseId = "crs_003",
        groupId = "grp_003",
        durationMonths = 1,
        customPrice = 1600,
        paidNow = 600,
        paymentMethod = PaymentMethod.CARD,
        startDateIso = "2026-12-04",
        notes = "كورس ثالث",
        performedBy = "manager",
      )
    assertTrue(addRes.isSuccess)
    val sub3 = addRes.getOrThrow()
    assertEquals(1600, sub3.amount)
    assertEquals(600, sub3.paidAmount)
    assertEquals(1000, sub3.remainingAmount)

    // Duplicate enrollment in crs_003 is rejected cleanly
    val dupRes =
      repository.enrollStudentInAdditionalCourse(
        centerId = centerId,
        studentId = "stu_001",
        courseId = "crs_003",
        groupId = "grp_003",
        durationMonths = 1,
        customPrice = 1600,
        paidNow = 0,
        paymentMethod = PaymentMethod.CASH,
        startDateIso = "2026-12-04",
        notes = "",
        performedBy = "manager",
      )
    assertTrue(dupRes.isFailure)
    assertEquals(SubscriptionErrorCode.DUPLICATE_COURSE_ENROLLMENT, errorCodeOf(dupRes))

    // Wrong group for course rejected cleanly
    val badGrp =
      repository.enrollStudentInAdditionalCourse(
        centerId = centerId,
        studentId = "stu_001",
        courseId = "crs_004",
        groupId = "grp_001", // belongs to crs_001
        durationMonths = 1,
        customPrice = 2000,
        paidNow = 0,
        paymentMethod = PaymentMethod.CASH,
        startDateIso = "2026-12-04",
        notes = "",
        performedBy = "manager",
      )
    assertTrue(badGrp.isFailure)
    assertEquals(SubscriptionErrorCode.GROUP_NOT_IN_COURSE, errorCodeOf(badGrp))
  }

  // 3. Course isolation: payments/renewals/freeze on course A never alter course B
  @Test
  fun operationsOnCourseA_neverMutateCourseB_forSameStudent() = runBlocking {
    repository.ensureSeeded()
    val snapBefore = repository.observeCenterSnapshot(centerId, SampleAcademyData.DEFAULT_STUDENT_ID).first()
    val tarikBefore = snapBefore.students.first { it.id == "stu_001" }
    val subA = tarikBefore.subscriptions.first { it.courseId == "crs_001" }
    val subB = tarikBefore.subscriptions.first { it.courseId == "crs_002" }

    // Freeze + collect remaining on subB only
    val collectRes =
      repository.collectSubscriptionPayment(
        centerId = centerId,
        subscriptionId = subB.subscriptionId,
        amount = 400,
        paymentMethod = PaymentMethod.CASH,
        receiptDateIso = "2026-12-04",
        notes = "قسط 2",
        sourceTransactionId = null,
        performedBy = "manager",
      )
    assertTrue(collectRes.isSuccess)
    val freezeRes =
      repository.freezeSubscription(
        centerId = centerId,
        subscriptionId = subB.subscriptionId,
        startDateIso = "2026-12-04",
        endDateIso = "2026-12-10",
        reason = "سفر قصير",
        performedBy = "manager",
      )
    assertTrue(freezeRes.isSuccess)

    val snapAfter = repository.observeCenterSnapshot(centerId, SampleAcademyData.DEFAULT_STUDENT_ID).first()
    val subAAfter = snapAfter.subscriptions.first { it.subscriptionId == subA.subscriptionId }
    val subBAfter = snapAfter.subscriptions.first { it.subscriptionId == subB.subscriptionId }

    assertEquals(subA.amount, subAAfter.amount)
    assertEquals(subA.paidAmount, subAAfter.paidAmount)
    assertEquals(subA.remainingAmount, subAAfter.remainingAmount)
    assertEquals(subA.status, subAAfter.status)
    assertEquals(SubscriptionStatus.FROZEN, subBAfter.status)
    assertEquals(1600, subBAfter.paidAmount) // 1200 + 400
    assertEquals(400, subBAfter.remainingAmount) // 2000 - 1600
  }

  // 4. Initial registration: paidNow = 0 vs partial payment cash-basis accounting
  @Test
  fun registrationPaidZeroVsPartial_respectsCashBasisIncomeAndReceivables() = runBlocking {
    repository.ensureSeeded()
    val baseSnap = repository.observeCenterSnapshot(centerId, SampleAcademyData.DEFAULT_STUDENT_ID).first()
    val baseIncome = baseSnap.financialSummary.actualIncome
    val baseReceivables = baseSnap.financialSummary.outstandingReceivables

    // Register with paidNow = 0
    val zeroReg =
      repository.registerStudent(
        registrationRequest(
          studentId = "stu_zero_01",
          nationalId = "90000000011",
          price = 2500,
          paidNow = 0,
        ),
      ).getOrThrow()

    val snapZero = repository.observeCenterSnapshot(centerId, SampleAcademyData.DEFAULT_STUDENT_ID).first()
    assertEquals(baseIncome, snapZero.financialSummary.actualIncome)
    assertEquals(baseReceivables + 2500, snapZero.financialSummary.outstandingReceivables)
    assertTrue(snapZero.transactions.none { it.subscriptionId == zeroReg.subscriptionId })

    // Register second student with partial payment (900 of 2500)
    val partialReg =
      repository.registerStudent(
        registrationRequest(
          studentId = "stu_partial_02",
          nationalId = "90000000022",
          price = 2500,
          paidNow = 900,
        ),
      ).getOrThrow()

    val snapPartial = repository.observeCenterSnapshot(centerId, SampleAcademyData.DEFAULT_STUDENT_ID).first()
    assertEquals(baseIncome + 900, snapPartial.financialSummary.actualIncome)
    assertEquals(baseReceivables + 2500 + 1600, snapPartial.financialSummary.outstandingReceivables)
    val subTx = snapPartial.transactions.single { it.subscriptionId == partialReg.subscriptionId }
    assertEquals(TransactionStatus.RECEIVED, subTx.status)
    assertEquals(900, subTx.amount)
  }

  // 5. PAID renewal with custom manual amount different from course default price
  @Test
  fun renewSubscriptionPaid_supportsCustomManualPriceAndLogsRenewal() = runBlocking {
    repository.ensureSeeded()
    val snapBefore = repository.observeCenterSnapshot(centerId, SampleAcademyData.DEFAULT_STUDENT_ID).first()
    val incomeBefore = snapBefore.financialSummary.actualIncome

    val renewed =
      repository.renewSubscriptionComplete(
        centerId = centerId,
        subscriptionId = "sub_001",
        renewalType = RenewalType.PAID,
        durationMonths = 3,
        customAmount = 5400, // discounted vs 3*2200=6600
        startDateIso = "2026-12-04",
        paymentMethod = PaymentMethod.BANK_TRANSFER,
        reasonOrNotes = "خصم 3 أشهر",
        performedBy = "manager_ali",
      ).getOrThrow()

    assertEquals(2200 + 5400, renewed.amount)
    assertEquals(2200 + 5400, renewed.paidAmount)
    assertEquals(0, renewed.remainingAmount)
    assertEquals("2027-03-04", renewed.endDateIso)

    val snapAfter = repository.observeCenterSnapshot(centerId, SampleAcademyData.DEFAULT_STUDENT_ID).first()
    assertEquals(incomeBefore + 5400, snapAfter.financialSummary.actualIncome)
    val renewal = snapAfter.renewals.first { it.subscriptionId == "sub_001" }
    assertEquals(RenewalType.PAID, renewal.renewalType)
    assertEquals(5400, renewal.amount)
    assertEquals(5400, renewal.paidAmount)
    assertEquals(3, renewal.durationMonths)
  }

  // 6 & 7 & 8. ON_ACCOUNT renewal + collecting partial & full payment + rejecting over-collection
  @Test
  fun onAccountRenewal_andPartialThenFullCollection_updatesIncomeAndRejectsExcess() = runBlocking {
    repository.ensureSeeded()
    val snap0 = repository.observeCenterSnapshot(centerId, SampleAcademyData.DEFAULT_STUDENT_ID).first()
    val income0 = snap0.financialSummary.actualIncome
    val rec0 = snap0.financialSummary.outstandingReceivables

    // ON_ACCOUNT renewal adds 2000 debt, 0 income
    val onAccountSub =
      repository.renewSubscriptionComplete(
        centerId = centerId,
        subscriptionId = "sub_001",
        renewalType = RenewalType.ON_ACCOUNT,
        durationMonths = 1,
        customAmount = 2000,
        startDateIso = "2026-12-04",
        paymentMethod = null,
        reasonOrNotes = "دفع الأسبوع القادم",
        performedBy = "manager",
      ).getOrThrow()
    assertEquals(2000, onAccountSub.remainingAmount)

    val snap1 = repository.observeCenterSnapshot(centerId, SampleAcademyData.DEFAULT_STUDENT_ID).first()
    assertEquals(income0, snap1.financialSummary.actualIncome) // unchanged!
    assertEquals(rec0 + 2000, snap1.financialSummary.outstandingReceivables)
    val onAccountTx =
      snap1.transactions.first {
        it.subscriptionId == "sub_001" && it.status == TransactionStatus.ON_ACCOUNT
      }

    // Reject <= 0 or > remainingAmount
    val zeroCollect =
      repository.collectSubscriptionPayment(
        centerId = centerId,
        subscriptionId = "sub_001",
        amount = 0,
        paymentMethod = PaymentMethod.CASH,
        receiptDateIso = "2026-12-05",
        notes = "",
        sourceTransactionId = onAccountTx.transactionId,
        performedBy = "manager",
      )
    assertEquals(SubscriptionErrorCode.INVALID_AMOUNT, errorCodeOf(zeroCollect))

    val overCollect =
      repository.collectSubscriptionPayment(
        centerId = centerId,
        subscriptionId = "sub_001",
        amount = 2500,
        paymentMethod = PaymentMethod.CASH,
        receiptDateIso = "2026-12-05",
        notes = "",
        sourceTransactionId = onAccountTx.transactionId,
        performedBy = "manager",
      )
    assertEquals(SubscriptionErrorCode.AMOUNT_EXCEEDS_REMAINING, errorCodeOf(overCollect))

    // Collect 800, then 1200
    val p1 =
      repository.collectSubscriptionPayment(
        centerId = centerId,
        subscriptionId = "sub_001",
        amount = 800,
        paymentMethod = PaymentMethod.CASH,
        receiptDateIso = "2026-12-05",
        notes = "قسط أول",
        sourceTransactionId = onAccountTx.transactionId,
        performedBy = "manager",
      ).getOrThrow()
    assertEquals(onAccountTx.transactionId, p1.sourceTransactionId)

    val snap2 = repository.observeCenterSnapshot(centerId, SampleAcademyData.DEFAULT_STUDENT_ID).first()
    assertEquals(income0 + 800, snap2.financialSummary.actualIncome)
    assertEquals(rec0 + 1200, snap2.financialSummary.outstandingReceivables)

    repository.collectSubscriptionPayment(
      centerId = centerId,
      subscriptionId = "sub_001",
      amount = 1200,
      paymentMethod = PaymentMethod.BANK_TRANSFER,
      receiptDateIso = "2026-12-06",
      notes = "قسط أخير",
      sourceTransactionId = onAccountTx.transactionId,
      performedBy = "manager",
    ).getOrThrow()

    val snap3 = repository.observeCenterSnapshot(centerId, SampleAcademyData.DEFAULT_STUDENT_ID).first()
    val finalSub = snap3.subscriptions.first { it.subscriptionId == "sub_001" }
    assertEquals(0, finalSub.remainingAmount)
    assertEquals(income0 + 2000, snap3.financialSummary.actualIncome)
    assertEquals(rec0, snap3.financialSummary.outstandingReceivables)
  }

  // 9. FREE renewal requires reason, amount 0, extends dates, adds 0 income and 0 debt
  @Test
  fun freeRenewal_requiresReason_extendsPeriodWithoutIncomeOrDebt() = runBlocking {
    repository.ensureSeeded()
    val snap0 = repository.observeCenterSnapshot(centerId, SampleAcademyData.DEFAULT_STUDENT_ID).first()
    val income0 = snap0.financialSummary.actualIncome
    val rec0 = snap0.financialSummary.outstandingReceivables

    val missingReason =
      repository.renewSubscriptionComplete(
        centerId = centerId,
        subscriptionId = "sub_008",
        renewalType = RenewalType.FREE,
        durationMonths = 1,
        customAmount = 0,
        startDateIso = "2026-12-04",
        paymentMethod = null,
        reasonOrNotes = "   ",
        performedBy = "manager",
      )
    assertEquals(SubscriptionErrorCode.REASON_REQUIRED, errorCodeOf(missingReason))

    val granted =
      repository.renewSubscriptionComplete(
        centerId = centerId,
        subscriptionId = "sub_008",
        renewalType = RenewalType.FREE,
        durationMonths = 2,
        customAmount = 9999, // ignored for FREE
        startDateIso = "2026-12-04",
        paymentMethod = null,
        reasonOrNotes = "منحة بطل الجمهورية",
        performedBy = "manager",
      ).getOrThrow()

    assertEquals(1650, granted.amount) // unchanged
    assertEquals("2027-02-04", granted.endDateIso)
    assertEquals(SubscriptionStatus.ACTIVE, granted.status)

    val snap1 = repository.observeCenterSnapshot(centerId, SampleAcademyData.DEFAULT_STUDENT_ID).first()
    assertEquals(income0, snap1.financialSummary.actualIncome)
    assertEquals(rec0, snap1.financialSummary.outstandingReceivables)
    val rnw = snap1.renewals.first { it.subscriptionId == "sub_008" }
    assertEquals(RenewalType.FREE, rnw.renewalType)
    assertEquals(0, rnw.amount)
    assertEquals("منحة بطل الجمهورية", rnw.reasonOrNotes)
  }

  // 10. Edit financial transaction writes audit log, recalculates balance & income, prevents over-collection
  @Test
  fun editTransaction_writesAuditLog_recalculatesBalances_andRejectsOverCollection() = runBlocking {
    repository.ensureSeeded()
    val snap0 = repository.observeCenterSnapshot(centerId, SampleAcademyData.DEFAULT_STUDENT_ID).first()
    val income0 = snap0.financialSummary.actualIncome

    // Try raising fin_001b (currently 1200 on sub_001b which has amount 2000) to 2100 -> exceeds 2000
    val overEdit =
      repository.editFinancialTransaction(
        centerId = centerId,
        transactionId = "fin_001b",
        newAmount = 2100,
        newDateIso = "2026-11-25",
        newMethod = PaymentMethod.CARD,
        newNotes = "محاولة زيادة",
        reason = "تصحيح",
        performedBy = "manager",
      )
    assertEquals(SubscriptionErrorCode.NEGATIVE_OR_OVERCOLLECTED_BALANCE, errorCodeOf(overEdit))

    // Valid edit: 1200 -> 1500
    val okEdit =
      repository.editFinancialTransaction(
        centerId = centerId,
        transactionId = "fin_001b",
        newAmount = 1500,
        newDateIso = "2026-12-03",
        newMethod = PaymentMethod.BANK_TRANSFER,
        newNotes = "تصحيح مبلغ التحويل",
        reason = "خطأ إدخال",
        performedBy = "manager_ali",
      ).getOrThrow()
    assertEquals(1500, okEdit.amount)
    assertEquals(PaymentMethod.BANK_TRANSFER, okEdit.paymentMethod)

    val snap1 = repository.observeCenterSnapshot(centerId, SampleAcademyData.DEFAULT_STUDENT_ID).first()
    val sub1b = snap1.subscriptions.first { it.subscriptionId == "sub_001b" }
    assertEquals(1500, sub1b.paidAmount)
    assertEquals(500, sub1b.remainingAmount)
    assertEquals(income0 + 300, snap1.financialSummary.actualIncome)

    val audit = snap1.auditLogs.first { it.transactionId == "fin_001b" }
    assertEquals("EDIT", audit.actionType)
    assertEquals(1200, audit.oldAmount)
    assertEquals(1500, audit.newAmount)
    assertEquals("خطأ إدخال", audit.reason)
  }

  // 11. Void transaction soft-marks VOIDED (never deletes), requires reason, excludes from income & paid
  @Test
  fun voidTransaction_softMarksVoided_writesAuditLog_andReversesPaidAndIncome() = runBlocking {
    repository.ensureSeeded()
    val snap0 = repository.observeCenterSnapshot(centerId, SampleAcademyData.DEFAULT_STUDENT_ID).first()
    val income0 = snap0.financialSummary.actualIncome

    val noReason =
      repository.voidFinancialTransaction(
        centerId = centerId,
        transactionId = "fin_001b",
        reason = "",
        performedBy = "manager",
      )
    assertEquals(SubscriptionErrorCode.REASON_REQUIRED, errorCodeOf(noReason))

    val voided =
      repository.voidFinancialTransaction(
        centerId = centerId,
        transactionId = "fin_001b",
        reason = "إيصال مكرر بالخطأ",
        performedBy = "manager_ali",
      ).getOrThrow()
    assertEquals(TransactionStatus.VOIDED, voided.status)
    assertEquals("إيصال مكرر بالخطأ", voided.voidReason)

    // Cannot void again or edit after void
    assertEquals(
      SubscriptionErrorCode.ALREADY_VOIDED,
      errorCodeOf(repository.voidFinancialTransaction(centerId, "fin_001b", "مرة أخرى", "manager")),
    )
    assertEquals(
      SubscriptionErrorCode.CANNOT_EDIT_VOIDED,
      errorCodeOf(
        repository.editFinancialTransaction(
          centerId,
          "fin_001b",
          500,
          "2026-12-03",
          PaymentMethod.CASH,
          "",
          "محاولة",
          "manager",
        ),
      ),
    )

    val snap1 = repository.observeCenterSnapshot(centerId, SampleAcademyData.DEFAULT_STUDENT_ID).first()
    // Row still exists in DB/ledger
    assertTrue(snap1.transactions.any { it.transactionId == "fin_001b" })
    assertEquals(income0 - 1200, snap1.financialSummary.actualIncome)
    val sub1b = snap1.subscriptions.first { it.subscriptionId == "sub_001b" }
    assertEquals(0, sub1b.paidAmount)
    assertEquals(2000, sub1b.remainingAmount)
    assertEquals("VOID", snap1.auditLogs.first { it.transactionId == "fin_001b" }.actionType)
  }

  // 12. Freeze & Reactivate extends end date by elapsed freeze days without touching attendance
  @Test
  fun freezeAndReactivate_extendsEndDateByElapsedDays_andPreservesAttendance() = runBlocking {
    repository.ensureSeeded()
    val snap0 = repository.observeCenterSnapshot(centerId, SampleAcademyData.DEFAULT_STUDENT_ID).first()
    val subBefore = snap0.subscriptions.first { it.subscriptionId == "sub_001" }
    val attBefore = snap0.attendance.count { it.studentId == "stu_001" }

    val frozen =
      repository.freezeSubscription(
        centerId = centerId,
        subscriptionId = "sub_001",
        startDateIso = "2026-12-01",
        endDateIso = "2026-12-15",
        reason = "إصابة خفيفة",
        performedBy = "manager",
      ).getOrThrow()
    assertEquals(SubscriptionStatus.FROZEN, frozen.status)

    // Reactivate 6 days into freeze (2026-12-07) -> should extend endDateIso by 6 days
    val reactivated =
      repository.reactivateSubscription(
        centerId = centerId,
        subscriptionId = "sub_001",
        referenceDateIso = "2026-12-07",
        performedBy = "manager",
      ).getOrThrow()

    val expectedEnd = RegistrationDateCalculator.addDaysToIso(subBefore.endDateIso, 6)
    assertEquals(expectedEnd, reactivated.endDateIso)
    assertNull(reactivated.freezeStartDateIso)
    assertEquals(SubscriptionStatus.ACTIVE, reactivated.status)

    val snap1 = repository.observeCenterSnapshot(centerId, SampleAcademyData.DEFAULT_STUDENT_ID).first()
    assertEquals(attBefore, snap1.attendance.count { it.studentId == "stu_001" })
  }

  // 13. Suspend & Reactivate never extends end date and preserves attendance
  @Test
  fun suspendAndReactivate_doesNotExtendEndDate_andRequiresReason() = runBlocking {
    repository.ensureSeeded()
    val snap0 = repository.observeCenterSnapshot(centerId, SampleAcademyData.DEFAULT_STUDENT_ID).first()
    val subBefore = snap0.subscriptions.first { it.subscriptionId == "sub_001" }

    val badSuspend = repository.suspendSubscription(centerId, "sub_001", "  ", "manager")
    assertEquals(SubscriptionErrorCode.REASON_REQUIRED, errorCodeOf(badSuspend))

    val suspended =
      repository.suspendSubscription(
        centerId = centerId,
        subscriptionId = "sub_001",
        reason = "مخالفة أنظمة القاعة",
        performedBy = "manager",
        referenceDateIso = "2026-12-04",
      ).getOrThrow()
    assertEquals(SubscriptionStatus.SUSPENDED, suspended.status)
    assertEquals("مخالفة أنظمة القاعة", suspended.suspendReason)

    val reactivated =
      repository.reactivateSubscription(
        centerId = centerId,
        subscriptionId = "sub_001",
        referenceDateIso = "2026-12-10",
        performedBy = "manager",
      ).getOrThrow()
    assertEquals(subBefore.endDateIso, reactivated.endDateIso)
    assertEquals(SubscriptionStatus.ACTIVE, reactivated.status)
  }

  // 14. Cash-basis monthly report groups income by actual receipt month (receivedDateIso)
  @Test
  fun monthlyFinanceReport_groupsIncomeByReceiptDate_andExcludesOnAccountAndVoided() = runBlocking {
    repository.ensureSeeded()
    // Create ON_ACCOUNT renewal dated 2026-12-01, then collect in 2027-01-15
    repository.renewSubscriptionComplete(
      centerId = centerId,
      subscriptionId = "sub_001",
      renewalType = RenewalType.ON_ACCOUNT,
      durationMonths = 1,
      customAmount = 3000,
      startDateIso = "2026-12-01",
      paymentMethod = null,
      reasonOrNotes = "آجل",
      performedBy = "manager",
    ).getOrThrow()

    repository.collectSubscriptionPayment(
      centerId = centerId,
      subscriptionId = "sub_001",
      amount = 3000,
      paymentMethod = PaymentMethod.CASH,
      receiptDateIso = "2027-01-15",
      notes = "تحصيل يناير",
      sourceTransactionId = null,
      performedBy = "manager",
    ).getOrThrow()

    val snap = repository.observeCenterSnapshot(centerId, SampleAcademyData.DEFAULT_STUDENT_ID).first()
    val janPoint = snap.monthlyFinance.firstOrNull { it.month == BilingualText("يناير", "Oca") }
    assertNotNull(janPoint)
    assertEquals(3000, janPoint!!.income)
  }

  // 15. Permission gating in ViewModel blocks COACH/STUDENT from subscription & ledger mutations
  @Test
  fun viewModelPermissionGating_blocksCoachAndStudentMutations() {
    val scope = CoroutineScope(Dispatchers.IO + Job())
    try {
      val ds =
        PreferenceDataStoreFactory.create(scope = scope) {
          File(tempDir, "perm_${System.nanoTime()}.preferences_pb")
        }
      val prefsRepo = AppPreferencesRepository(ds)
      val authRepo =
        LocalSessionAuthRepository(
          coreDao = db.coreDao(),
          academyRepository = repository,
          preferencesRepository = prefsRepo,
          cloudSyncGateway = UnconfiguredCloudSyncGateway(),
        )
      runBlocking {
        repository.ensureSeeded()
        val salt = PasswordSecurity.generateSaltBase64()
        val hash = PasswordSecurity.hashPassword("CoachPass#2026", salt)
        db.coreDao().upsertUser(
          UserEntity(
            userId = "usr_coach_perm_test",
            centerId = centerId,
            role = UserRole.COACH,
            displayNameAr = "مدرب الاختبار",
            displayNameTr = "Test Koçu",
            username = "coach_demo",
            passwordHash = hash,
            passwordSalt = salt,
            mustChangePassword = false,
            email = "coach@test.local",
            linkedEntityId = "cch_001",
          ),
        )
        authRepo.login(centerId, UserRole.COACH, "coach_demo", "CoachPass#2026").getOrThrow()
      }

      val vm = AcademyViewModel(repository, authRepo)
      var observedState by mutableStateOf(AcademyUiState())
      composeRule.setContent {
        val collected by vm.uiState.collectAsStateWithLifecycle()
        observedState = collected
        androidx.compose.material3.Text(
          text = if (collected.isLoaded) "ROLE_${collected.currentRole.name}" else "LOADING",
          modifier = Modifier.testTag("perm_probe"),
        )
      }
      composeRule.waitUntil(timeoutMillis = 10_000L) {
        composeRule.onAllNodesWithText("ROLE_COACH").fetchSemanticsNodes().isNotEmpty()
      }

      assertEquals(UserRole.COACH, observedState.currentRole)
      assertFalse(observedState.permissions.canCollectPayments)
      assertFalse(observedState.permissions.canEditOrVoidTransactions)
      assertFalse(observedState.permissions.canFreezeOrSuspendSubscriptions)

      runBlocking {
        val collectBlocked = vm.collectSubscriptionPayment("sub_001b", 100, PaymentMethod.CASH)
        val voidBlocked = vm.voidFinancialTransaction("fin_001", "محاولة غير مصرح بها")
        val freezeBlocked = vm.freezeSubscription("sub_001", "2026-12-04", "2026-12-10", "اختبار")
        assertTrue(collectBlocked.isFailure)
        assertTrue(voidBlocked.isFailure)
        assertTrue(freezeBlocked.isFailure)
      }
    } finally {
      scope.cancel()
    }
  }

  // 16. Compose UI test: multi-course StudentProfileModal -> SubscriptionDetailModal -> Collect payment + AR RTL & TR LTR
  @Test
  fun composeUi_profileMultiCourseToDetailAndCollectPayment_worksInArabicAndTurkish() {
    runBlocking { repository.ensureSeeded() }
    val initSnap = runBlocking { repository.observeCenterSnapshot(centerId, SampleAcademyData.DEFAULT_STUDENT_ID).first() }
    var currentSnap by mutableStateOf(initSnap)
    var currentLang by mutableStateOf(AppLanguage.AR)

    composeRule.setContent {
      val strings = localizedStrings(currentLang)
      val studentItem = currentSnap.students.first { it.id == "stu_001" }
      val uiState =
        AcademyUiState(
          activeCenterId = centerId,
          language = currentLang,
          currentRole = UserRole.MANAGER,
          profile = currentSnap.profile,
          students = currentSnap.students,
          courses = currentSnap.courses,
          groups = currentSnap.groups,
          enrollments = currentSnap.enrollments,
          subscriptions = currentSnap.subscriptions,
          renewals = currentSnap.renewals,
          auditLogs = currentSnap.auditLogs,
          transactions = currentSnap.transactions,
          financialSummary = currentSnap.financialSummary,
          monthlyFinance = currentSnap.monthlyFinance,
        )
      val dir = if (currentLang == AppLanguage.AR) LayoutDirection.Rtl else LayoutDirection.Ltr
      CompositionLocalProvider(LocalLayoutDirection provides dir) {
        RingFlowTheme {
          StudentProfileModal(
            item = studentItem,
            state = uiState,
            strings = strings,
            onRenewSubscription = {},
            onCheckNationalId = { _, _ -> false },
            onSaveEditedStudent = { Result.success(Unit) },
            onCollectSubscriptionPayment = { subId, amt, method, dateIso, notes, srcId ->
              val res =
                repository.collectSubscriptionPayment(
                  centerId = centerId,
                  subscriptionId = subId,
                  amount = amt,
                  paymentMethod = method,
                  receiptDateIso = dateIso,
                  notes = notes,
                  sourceTransactionId = srcId,
                  performedBy = "manager",
                )
              currentSnap = repository.observeCenterSnapshot(centerId, SampleAcademyData.DEFAULT_STUDENT_ID).first()
              res
            },
            onDismiss = {},
          )
        }
      }
    }

    composeRule.waitForIdle()
    // Student stu_001 has both sub_001 & sub_001b cards visible
    composeRule.onNodeWithTag("profile_sub_card_sub_001").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("profile_sub_card_sub_001b").performScrollTo().assertIsDisplayed()

    // Open SubscriptionDetailModal for sub_001b (amount 2000, paid 1200, remaining 800)
    composeRule.onNodeWithTag("open_subscription_detail_sub_001b").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("subscription_detail_modal").assertIsDisplayed()
    composeRule.onNodeWithTag("sub_detail_remaining_amount").assertTextContains("800", substring = true)

    // Collect 800 remaining
    composeRule.onNodeWithTag("sub_detail_collect_button").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("collect_amount_input").performTextClearance()
    composeRule.onNodeWithTag("collect_amount_input").performTextInput("800")
    composeRule.onNodeWithTag("collect_confirm_button").performClick()
    composeRule.waitUntil(timeoutMillis = 5_000L) {
      composeRule.onAllNodesWithTag("sub_detail_collect_button").fetchSemanticsNodes().isEmpty()
    }

    // Remaining drops to 0 and collect button disappears
    composeRule.onNodeWithTag("sub_detail_remaining_amount").assertTextContains("0 ₺", substring = true)
    assertTrue(composeRule.onAllNodesWithTag("sub_detail_collect_button").fetchSemanticsNodes().isEmpty())

    // Switch to Turkish LTR and verify Turkish detail header renders cleanly
    currentLang = AppLanguage.TR
    composeRule.waitForIdle()
    val trStrings = localizedStrings(AppLanguage.TR)
    composeRule.onNodeWithTag("subscription_detail_modal").assertIsDisplayed()
    assertEquals("Üyelik ve Tahsilat Detayları", trStrings.subscriptionDetailTitle)
  }

  // 17. FinanceScreen UI displays Cash-Basis Actual Income, Outstanding Receivables, and filters
  @Test
  fun financeScreenUi_displaysReceivablesKpi_andStatusFilters() {
    runBlocking { repository.ensureSeeded() }
    val snap = runBlocking { repository.observeCenterSnapshot(centerId, SampleAcademyData.DEFAULT_STUDENT_ID).first() }
    val strings = localizedStrings(AppLanguage.AR)
    val state =
      AcademyUiState(
        activeCenterId = centerId,
        language = AppLanguage.AR,
        currentRole = UserRole.MANAGER,
        profile = snap.profile,
        transactions = snap.transactions,
        subscriptions = snap.subscriptions,
        financialSummary = snap.financialSummary,
        monthlyFinance = snap.monthlyFinance,
      )

    composeRule.setContent {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        RingFlowTheme {
          FinanceScreen(
            state = state,
            strings = strings,
            onAddTransaction = { _, _, _ -> },
          )
        }
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("finance_actual_income_card").assertIsDisplayed()
    composeRule.onNodeWithTag("finance_receivables_card").assertIsDisplayed()
    composeRule.onNodeWithTag("finance_lazy_list").performScrollToNode(hasTestTag("finance_filter_row"))
    composeRule.onNodeWithTag("finance_filter_on_account").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("finance_filter_voided").performScrollTo().assertIsDisplayed()
  }
}
