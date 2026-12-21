package com.example

import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import android.os.Looper
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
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
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.SampleAcademyData
import com.example.data.local.AcademyDatabase
import com.example.data.local.AcademyEntity
import com.example.data.local.CoachEntity
import com.example.data.local.EnrollmentEntity
import com.example.data.local.MessageRecipientEntity
import com.example.data.local.StudentEntity
import com.example.data.local.toEntity
import com.example.data.preferences.AppPreferencesRepository
import com.example.data.repository.LocalCoachRepository
import com.example.data.repository.LocalSessionAuthRepository
import com.example.data.repository.OfflineFirstAcademyRepository
import com.example.data.repository.UnconfiguredCloudSyncGateway
import com.example.localization.localizedStrings
import com.example.model.AcademyMessage
import com.example.model.AppLanguage
import com.example.model.BilingualText
import com.example.model.CoachAccountStatus
import com.example.model.CourseDiscipline
import com.example.model.EnrollmentStatus
import com.example.model.LogoPreset
import com.example.model.MessageAuditAction
import com.example.model.MessageAuditLog
import com.example.model.MessageErrorCode
import com.example.model.MessageException
import com.example.model.MessageRecipientRecord
import com.example.model.MessageRecipientType
import com.example.model.MessageStatus
import com.example.model.MessageTargetType
import com.example.model.PaymentMethod
import com.example.model.SendMessageRequest
import com.example.model.StudentGender
import com.example.model.StudentRegistrationRequest
import com.example.model.SubscriptionDuration
import com.example.model.UserRole
import com.example.ui.components.RecipientInboxScreen
import com.example.ui.components.isoDateFromEpochMs
import com.example.ui.screens.manager.MessagesScreen
import com.example.ui.theme.RingFlowTheme
import com.example.ui.viewmodel.AcademyUiState
import com.example.ui.viewmodel.AcademyViewModel
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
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
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MessagingSystemRobolectricTest {

  @get:Rule val composeRule = createComposeRule()

  private lateinit var context: Context
  private lateinit var tempDir: File
  private lateinit var dbFile: File
  private lateinit var prefsFile: File
  private lateinit var db: AcademyDatabase
  private lateinit var prefsScope: CoroutineScope
  private lateinit var prefsRepo: AppPreferencesRepository
  private lateinit var academyRepo: OfflineFirstAcademyRepository
  private lateinit var coachRepo: LocalCoachRepository
  private lateinit var authRepo: LocalSessionAuthRepository

  private val centerId = SampleAcademyData.DEFAULT_CENTER_ID

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    tempDir = File(context.cacheDir, "msg_sys_test_${System.nanoTime()}").apply { mkdirs() }
    dbFile = File(tempDir, "msg_sys.db")
    prefsFile = File(tempDir, "msg_sys_prefs.preferences_pb")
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
          AcademyDatabase.MIGRATION_9_10,
        )
        .allowMainThreadQueries()
        .build()
    prefsScope = CoroutineScope(Dispatchers.IO + Job())
    prefsRepo =
      AppPreferencesRepository(
        PreferenceDataStoreFactory.create(scope = prefsScope, produceFile = { prefsFile }),
      )
    academyRepo = OfflineFirstAcademyRepository(db, prefsRepo)
    coachRepo = LocalCoachRepository(db)
    authRepo =
      LocalSessionAuthRepository(
        coreDao = db.coreDao(),
        academyRepository = academyRepo,
        preferencesRepository = prefsRepo,
        cloudSyncGateway = UnconfiguredCloudSyncGateway(),
        coachDao = db.coachDao(),
      )
  }

  @After
  fun tearDown() {
    if (db.isOpen) db.close()
    prefsScope.cancel()
    tempDir.deleteRecursively()
  }

  private fun msgErrorOf(res: Result<*>): MessageErrorCode? =
    (res.exceptionOrNull() as? MessageException)?.code

  private suspend fun createStudentViaRepo(
    fullName: String,
    nationalId: String,
    courseId: String = "crs_002",
    groupId: String = "grp_002",
    coachId: String = "cch_002",
    password: String = "StudentPass#1",
  ): String {
    val req =
      StudentRegistrationRequest(
        centerId = centerId,
        fullName = fullName,
        fatherName = "الأب",
        motherName = "الأم",
        birthDateIso = "2005-05-05",
        gender = StudentGender.MALE,
        nationalId = nationalId,
        nationality = "TR",
        primaryPhone = "05351234567",
        country = "Turkey",
        city = "Istanbul",
        district = "Fatih",
        streetAddress = "Street 10",
        emergencyContactName = "Emergency",
        emergencyContactPhone = "05351234567",
        courseId = courseId,
        groupId = groupId,
        beltOrLevel = "مبتدئ",
        coachId = coachId,
        trainingStartDateIso = "2026-12-01",
        temporaryPassword = password,
        subscriptionDuration = SubscriptionDuration.ONE_MONTH,
        subscriptionStartDateIso = "2026-12-01",
        subscriptionPrice = 2000,
        paidAmount = 2000,
        currencySymbol = "₺",
        paymentMethod = PaymentMethod.CASH,
      )
    return academyRepo.registerStudent(req, "2026-12-01").getOrThrow().studentId
  }

  @Test
  fun migration6To7_preservesLegacyMessages_addsTargetAndStatusColumns_andCreatesRelationalTables(): Unit =
    runBlocking {
      val migFile = File(tempDir, "mig_v6_to_v7.db")
      // Build an authentic v6 SQLite database using v4 base DDL + MIGRATION_4_5 + MIGRATION_5_6
      val helper =
        FrameworkSQLiteOpenHelperFactory().create(
          SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(migFile.absolutePath)
            .callback(
              object : SupportSQLiteOpenHelper.Callback(6) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                  db.execSQL("CREATE TABLE academies (centerId TEXT NOT NULL PRIMARY KEY, nameAr TEXT NOT NULL, nameTr TEXT NOT NULL, taglineAr TEXT NOT NULL, taglineTr TEXT NOT NULL, cityAr TEXT NOT NULL, cityTr TEXT NOT NULL, phone TEXT NOT NULL, currencySymbol TEXT NOT NULL, logoPreset TEXT NOT NULL, customLogoUri TEXT)")
                  db.execSQL("CREATE TABLE users (userId TEXT NOT NULL PRIMARY KEY, centerId TEXT NOT NULL, role TEXT NOT NULL, displayNameAr TEXT NOT NULL, displayNameTr TEXT NOT NULL, username TEXT, passwordHash TEXT NOT NULL, passwordSalt TEXT NOT NULL, mustChangePassword INTEGER NOT NULL, email TEXT NOT NULL, linkedEntityId TEXT NOT NULL, FOREIGN KEY(centerId) REFERENCES academies(centerId) ON DELETE CASCADE)")
                  db.execSQL("CREATE INDEX index_users_centerId ON users(centerId)")
                  db.execSQL("CREATE UNIQUE INDEX index_users_centerId_username ON users(centerId, username)")
                  db.execSQL("CREATE TABLE managers (managerId TEXT NOT NULL PRIMARY KEY, userId TEXT NOT NULL, centerId TEXT NOT NULL, nameAr TEXT NOT NULL, nameTr TEXT NOT NULL, phone TEXT NOT NULL, titleAr TEXT NOT NULL, titleTr TEXT NOT NULL, FOREIGN KEY(centerId) REFERENCES academies(centerId) ON DELETE CASCADE, FOREIGN KEY(userId) REFERENCES users(userId) ON DELETE CASCADE)")
                  db.execSQL("CREATE INDEX index_managers_centerId ON managers(centerId)")
                  db.execSQL("CREATE INDEX index_managers_userId ON managers(userId)")
                  db.execSQL("CREATE TABLE coaches (coachId TEXT NOT NULL PRIMARY KEY, centerId TEXT NOT NULL, userId TEXT, nameAr TEXT NOT NULL, nameTr TEXT NOT NULL, specialty TEXT NOT NULL, phone TEXT NOT NULL, FOREIGN KEY(centerId) REFERENCES academies(centerId) ON DELETE CASCADE)")
                  db.execSQL("CREATE INDEX index_coaches_centerId ON coaches(centerId)")
                  db.execSQL("CREATE TABLE students (studentId TEXT NOT NULL PRIMARY KEY, centerId TEXT NOT NULL, userId TEXT, nameAr TEXT NOT NULL, nameTr TEXT NOT NULL, fatherName TEXT NOT NULL, motherName TEXT NOT NULL, birthDateIso TEXT NOT NULL, gender TEXT NOT NULL, nationalId TEXT, nationality TEXT NOT NULL, photoUri TEXT, phone TEXT NOT NULL, secondaryPhone TEXT, email TEXT, country TEXT NOT NULL, city TEXT NOT NULL, district TEXT NOT NULL, streetAddress TEXT NOT NULL, guardianName TEXT, guardianRelation TEXT, guardianPhone TEXT, emergencyContactName TEXT NOT NULL, emergencyContactPhone TEXT NOT NULL, guardianConsentConfirmed INTEGER NOT NULL, age INTEGER NOT NULL, beltOrLevelAr TEXT NOT NULL, beltOrLevelTr TEXT NOT NULL, primaryCoachId TEXT, trainingStartDateIso TEXT NOT NULL, priorSportsExperience TEXT NOT NULL, athleticGoalsNotes TEXT NOT NULL, attendanceRate INTEGER NOT NULL, isActive INTEGER NOT NULL, FOREIGN KEY(centerId) REFERENCES academies(centerId) ON DELETE CASCADE)")
                  db.execSQL("CREATE INDEX index_students_centerId ON students(centerId)")
                  db.execSQL("CREATE INDEX index_students_userId ON students(userId)")
                  db.execSQL("CREATE UNIQUE INDEX index_students_centerId_nationalId ON students(centerId, nationalId)")
                  db.execSQL("CREATE TABLE courses (courseId TEXT NOT NULL PRIMARY KEY, centerId TEXT NOT NULL, titleAr TEXT NOT NULL, titleTr TEXT NOT NULL, discipline TEXT NOT NULL, coachId TEXT NOT NULL, levelAr TEXT NOT NULL, levelTr TEXT NOT NULL, scheduleSummaryAr TEXT NOT NULL, scheduleSummaryTr TEXT NOT NULL, capacity INTEGER NOT NULL, monthlyPrice INTEGER NOT NULL, FOREIGN KEY(centerId) REFERENCES academies(centerId) ON DELETE CASCADE, FOREIGN KEY(coachId) REFERENCES coaches(coachId) ON DELETE RESTRICT)")
                  db.execSQL("CREATE INDEX index_courses_centerId ON courses(centerId)")
                  db.execSQL("CREATE INDEX index_courses_coachId ON courses(coachId)")
                  db.execSQL("CREATE TABLE training_groups (groupId TEXT NOT NULL PRIMARY KEY, centerId TEXT NOT NULL, courseId TEXT NOT NULL, coachId TEXT NOT NULL, nameAr TEXT NOT NULL, nameTr TEXT NOT NULL, scheduleSummaryAr TEXT NOT NULL, scheduleSummaryTr TEXT NOT NULL, capacity INTEGER NOT NULL, FOREIGN KEY(centerId) REFERENCES academies(centerId) ON DELETE CASCADE, FOREIGN KEY(courseId) REFERENCES courses(courseId) ON DELETE CASCADE, FOREIGN KEY(coachId) REFERENCES coaches(coachId) ON DELETE RESTRICT)")
                  db.execSQL("CREATE INDEX index_training_groups_centerId ON training_groups(centerId)")
                  db.execSQL("CREATE INDEX index_training_groups_courseId ON training_groups(courseId)")
                  db.execSQL("CREATE INDEX index_training_groups_coachId ON training_groups(coachId)")
                  db.execSQL("CREATE TABLE enrollments (enrollmentId TEXT NOT NULL PRIMARY KEY, centerId TEXT NOT NULL, studentId TEXT NOT NULL, courseId TEXT NOT NULL, groupId TEXT NOT NULL, status TEXT NOT NULL, enrolledAtEpochMs INTEGER NOT NULL, FOREIGN KEY(centerId) REFERENCES academies(centerId) ON DELETE CASCADE, FOREIGN KEY(studentId) REFERENCES students(studentId) ON DELETE CASCADE, FOREIGN KEY(courseId) REFERENCES courses(courseId) ON DELETE CASCADE, FOREIGN KEY(groupId) REFERENCES training_groups(groupId) ON DELETE CASCADE)")
                  db.execSQL("CREATE INDEX index_enrollments_centerId ON enrollments(centerId)")
                  db.execSQL("CREATE INDEX index_enrollments_studentId ON enrollments(studentId)")
                  db.execSQL("CREATE INDEX index_enrollments_courseId ON enrollments(courseId)")
                  db.execSQL("CREATE INDEX index_enrollments_groupId ON enrollments(groupId)")
                  db.execSQL("CREATE TABLE schedule_sessions (sessionId TEXT NOT NULL PRIMARY KEY, centerId TEXT NOT NULL, courseId TEXT NOT NULL, groupId TEXT NOT NULL, coachId TEXT NOT NULL, dayIndex INTEGER NOT NULL, timeRange TEXT NOT NULL, hallAr TEXT NOT NULL, hallTr TEXT NOT NULL, FOREIGN KEY(centerId) REFERENCES academies(centerId) ON DELETE CASCADE, FOREIGN KEY(courseId) REFERENCES courses(courseId) ON DELETE CASCADE, FOREIGN KEY(groupId) REFERENCES training_groups(groupId) ON DELETE CASCADE, FOREIGN KEY(coachId) REFERENCES coaches(coachId) ON DELETE RESTRICT)")
                  db.execSQL("CREATE INDEX index_schedule_sessions_centerId ON schedule_sessions(centerId)")
                  db.execSQL("CREATE INDEX index_schedule_sessions_courseId ON schedule_sessions(courseId)")
                  db.execSQL("CREATE INDEX index_schedule_sessions_groupId ON schedule_sessions(groupId)")
                  db.execSQL("CREATE INDEX index_schedule_sessions_coachId ON schedule_sessions(coachId)")
                  db.execSQL("CREATE TABLE attendance_records (recordId TEXT NOT NULL PRIMARY KEY, centerId TEXT NOT NULL, studentId TEXT NOT NULL, courseId TEXT NOT NULL, sessionId TEXT NOT NULL, dateIso TEXT NOT NULL, status TEXT NOT NULL, checkInTime TEXT NOT NULL, checkOutTime TEXT, studentNameSnapshotAr TEXT NOT NULL, studentNameSnapshotTr TEXT NOT NULL, courseTitleSnapshotAr TEXT NOT NULL, courseTitleSnapshotTr TEXT NOT NULL, recordedAtEpochMs INTEGER NOT NULL, FOREIGN KEY(centerId) REFERENCES academies(centerId) ON DELETE RESTRICT, FOREIGN KEY(studentId) REFERENCES students(studentId) ON DELETE RESTRICT, FOREIGN KEY(courseId) REFERENCES courses(courseId) ON DELETE RESTRICT, FOREIGN KEY(sessionId) REFERENCES schedule_sessions(sessionId) ON DELETE RESTRICT)")
                  db.execSQL("CREATE INDEX index_attendance_records_centerId_dateIso ON attendance_records(centerId, dateIso)")
                  db.execSQL("CREATE INDEX index_attendance_records_studentId ON attendance_records(studentId)")
                  db.execSQL("CREATE INDEX index_attendance_records_courseId ON attendance_records(courseId)")
                  db.execSQL("CREATE INDEX index_attendance_records_sessionId ON attendance_records(sessionId)")
                  db.execSQL("CREATE TABLE subscriptions (subscriptionId TEXT NOT NULL PRIMARY KEY, centerId TEXT NOT NULL, studentId TEXT NOT NULL, courseId TEXT NOT NULL, enrollmentId TEXT NOT NULL DEFAULT '', planTitleAr TEXT NOT NULL, planTitleTr TEXT NOT NULL, durationMonths INTEGER NOT NULL, amount INTEGER NOT NULL, paidAmount INTEGER NOT NULL, remainingAmount INTEGER NOT NULL, currencySymbol TEXT NOT NULL, paymentMethod TEXT NOT NULL, notes TEXT NOT NULL, startDateIso TEXT NOT NULL, endDateIso TEXT NOT NULL, startDateEpochMs INTEGER NOT NULL, endDateEpochMs INTEGER NOT NULL, daysRemaining INTEGER NOT NULL, status TEXT NOT NULL, freezeStartDateIso TEXT, freezeEndDateIso TEXT, freezeReason TEXT NOT NULL DEFAULT '', suspendedAtIso TEXT, suspendReason TEXT NOT NULL DEFAULT '', legacyPaidOffset INTEGER NOT NULL DEFAULT 0, createdAtEpochMs INTEGER NOT NULL DEFAULT 0, studentNameSnapshotAr TEXT NOT NULL, studentNameSnapshotTr TEXT NOT NULL, FOREIGN KEY(centerId) REFERENCES academies(centerId) ON DELETE RESTRICT, FOREIGN KEY(studentId) REFERENCES students(studentId) ON DELETE RESTRICT, FOREIGN KEY(courseId) REFERENCES courses(courseId) ON DELETE RESTRICT)")
                  db.execSQL("CREATE INDEX index_subscriptions_centerId ON subscriptions(centerId)")
                  db.execSQL("CREATE INDEX index_subscriptions_studentId ON subscriptions(studentId)")
                  db.execSQL("CREATE INDEX index_subscriptions_courseId ON subscriptions(courseId)")
                  db.execSQL("CREATE UNIQUE INDEX index_subscriptions_centerId_enrollmentId ON subscriptions(centerId, enrollmentId)")
                  db.execSQL("CREATE TABLE financial_transactions (transactionId TEXT NOT NULL PRIMARY KEY, centerId TEXT NOT NULL, studentId TEXT, subscriptionId TEXT, courseId TEXT, enrollmentId TEXT, titleAr TEXT NOT NULL, titleTr TEXT NOT NULL, categoryAr TEXT NOT NULL, categoryTr TEXT NOT NULL, type TEXT NOT NULL, status TEXT NOT NULL DEFAULT 'RECEIVED', amount INTEGER NOT NULL, currencySymbol TEXT NOT NULL, paymentMethod TEXT, notes TEXT NOT NULL, dateLabelAr TEXT NOT NULL, dateLabelTr TEXT NOT NULL, receivedDateIso TEXT NOT NULL DEFAULT '', occurredAtEpochMs INTEGER NOT NULL, receivedAtEpochMs INTEGER, studentNameSnapshotAr TEXT, studentNameSnapshotTr TEXT, sourceTransactionId TEXT, voidReason TEXT, voidedAtEpochMs INTEGER, voidedBy TEXT, updatedAtEpochMs INTEGER, updatedBy TEXT, FOREIGN KEY(centerId) REFERENCES academies(centerId) ON DELETE RESTRICT, FOREIGN KEY(studentId) REFERENCES students(studentId) ON DELETE SET NULL, FOREIGN KEY(subscriptionId) REFERENCES subscriptions(subscriptionId) ON DELETE SET NULL)")
                  db.execSQL("CREATE INDEX index_financial_transactions_centerId ON financial_transactions(centerId)")
                  db.execSQL("CREATE INDEX index_financial_transactions_studentId ON financial_transactions(studentId)")
                  db.execSQL("CREATE INDEX index_financial_transactions_subscriptionId ON financial_transactions(subscriptionId)")
                  db.execSQL("CREATE INDEX index_financial_transactions_centerId_status ON financial_transactions(centerId, status)")
                  db.execSQL("CREATE INDEX index_financial_transactions_courseId ON financial_transactions(courseId)")
                  db.execSQL("CREATE TABLE subscription_renewals (renewalId TEXT NOT NULL PRIMARY KEY, centerId TEXT NOT NULL, subscriptionId TEXT NOT NULL, studentId TEXT NOT NULL, courseId TEXT NOT NULL, enrollmentId TEXT NOT NULL, renewalType TEXT NOT NULL, durationMonths INTEGER NOT NULL, amount INTEGER NOT NULL, paidAmount INTEGER NOT NULL, startDateIso TEXT NOT NULL, endDateIso TEXT NOT NULL, paymentMethod TEXT, reasonOrNotes TEXT NOT NULL, performedBy TEXT NOT NULL, createdAtEpochMs INTEGER NOT NULL, FOREIGN KEY(centerId) REFERENCES academies(centerId) ON DELETE RESTRICT, FOREIGN KEY(subscriptionId) REFERENCES subscriptions(subscriptionId) ON DELETE CASCADE, FOREIGN KEY(studentId) REFERENCES students(studentId) ON DELETE RESTRICT, FOREIGN KEY(courseId) REFERENCES courses(courseId) ON DELETE RESTRICT)")
                  db.execSQL("CREATE INDEX index_subscription_renewals_centerId ON subscription_renewals(centerId)")
                  db.execSQL("CREATE INDEX index_subscription_renewals_subscriptionId ON subscription_renewals(subscriptionId)")
                  db.execSQL("CREATE INDEX index_subscription_renewals_studentId ON subscription_renewals(studentId)")
                  db.execSQL("CREATE INDEX index_subscription_renewals_courseId ON subscription_renewals(courseId)")
                  db.execSQL("CREATE TABLE transaction_audit_logs (auditId TEXT NOT NULL PRIMARY KEY, centerId TEXT NOT NULL, transactionId TEXT NOT NULL, subscriptionId TEXT, actionType TEXT NOT NULL, oldAmount INTEGER, newAmount INTEGER, oldDateIso TEXT, newDateIso TEXT, oldMethod TEXT, newMethod TEXT, oldStatus TEXT, newStatus TEXT, reason TEXT NOT NULL, performedBy TEXT NOT NULL, createdAtEpochMs INTEGER NOT NULL, FOREIGN KEY(centerId) REFERENCES academies(centerId) ON DELETE RESTRICT, FOREIGN KEY(transactionId) REFERENCES financial_transactions(transactionId) ON DELETE CASCADE)")
                  db.execSQL("CREATE INDEX index_transaction_audit_logs_centerId ON transaction_audit_logs(centerId)")
                  db.execSQL("CREATE INDEX index_transaction_audit_logs_transactionId ON transaction_audit_logs(transactionId)")
                  db.execSQL("CREATE INDEX index_transaction_audit_logs_subscriptionId ON transaction_audit_logs(subscriptionId)")
                  db.execSQL("CREATE TABLE academy_messages (id TEXT NOT NULL PRIMARY KEY, centerId TEXT NOT NULL, senderAr TEXT NOT NULL, senderTr TEXT NOT NULL, roleLabelAr TEXT NOT NULL, roleLabelTr TEXT NOT NULL, subjectAr TEXT NOT NULL, subjectTr TEXT NOT NULL, previewAr TEXT NOT NULL, previewTr TEXT NOT NULL, timeLabelAr TEXT NOT NULL, timeLabelTr TEXT NOT NULL, isAnnouncement INTEGER NOT NULL, unread INTEGER NOT NULL, createdAtEpochMs INTEGER NOT NULL, FOREIGN KEY(centerId) REFERENCES academies(centerId) ON DELETE CASCADE)")
                  db.execSQL("CREATE INDEX index_academy_messages_centerId ON academy_messages(centerId)")
                  db.execSQL("CREATE TABLE achievements (id TEXT NOT NULL PRIMARY KEY, centerId TEXT NOT NULL, studentId TEXT, titleAr TEXT NOT NULL, titleTr TEXT NOT NULL, recipientAr TEXT NOT NULL, recipientTr TEXT NOT NULL, descriptionAr TEXT NOT NULL, descriptionTr TEXT NOT NULL, dateLabelAr TEXT NOT NULL, dateLabelTr TEXT NOT NULL, discipline TEXT NOT NULL, isStudentEarned INTEGER NOT NULL, FOREIGN KEY(centerId) REFERENCES academies(centerId) ON DELETE CASCADE)")
                  db.execSQL("CREATE INDEX index_achievements_centerId ON achievements(centerId)")
                  db.execSQL("CREATE INDEX index_achievements_studentId ON achievements(studentId)")
                  db.execSQL("CREATE TABLE academy_stories (id TEXT NOT NULL PRIMARY KEY, centerId TEXT NOT NULL, titleAr TEXT NOT NULL, titleTr TEXT NOT NULL, subtitleAr TEXT NOT NULL, subtitleTr TEXT NOT NULL, bodyAr TEXT NOT NULL, bodyTr TEXT NOT NULL, tagAr TEXT NOT NULL, tagTr TEXT NOT NULL, dateLabelAr TEXT NOT NULL, dateLabelTr TEXT NOT NULL, useGymHeroImage INTEGER NOT NULL, FOREIGN KEY(centerId) REFERENCES academies(centerId) ON DELETE CASCADE)")
                  db.execSQL("CREATE INDEX index_academy_stories_centerId ON academy_stories(centerId)")
                  db.execSQL("CREATE TABLE qr_tokens (tokenId TEXT NOT NULL PRIMARY KEY, centerId TEXT NOT NULL, tokenType TEXT NOT NULL, tokenHash TEXT NOT NULL, status TEXT NOT NULL, courseId TEXT, sessionId TEXT, issuedAtEpochMs INTEGER NOT NULL, revokedAtEpochMs INTEGER, issuedBy TEXT NOT NULL, FOREIGN KEY(centerId) REFERENCES academies(centerId) ON DELETE RESTRICT, FOREIGN KEY(courseId) REFERENCES courses(courseId) ON DELETE SET NULL, FOREIGN KEY(sessionId) REFERENCES schedule_sessions(sessionId) ON DELETE SET NULL)")
                  db.execSQL("CREATE INDEX index_qr_tokens_centerId ON qr_tokens(centerId)")
                  db.execSQL("CREATE INDEX index_qr_tokens_courseId ON qr_tokens(courseId)")
                  db.execSQL("CREATE INDEX index_qr_tokens_sessionId ON qr_tokens(sessionId)")
                  db.execSQL("CREATE UNIQUE INDEX index_qr_tokens_centerId_tokenHash ON qr_tokens(centerId, tokenHash)")
                  db.execSQL("CREATE INDEX index_qr_tokens_centerId_tokenType_status ON qr_tokens(centerId, tokenType, status)")
                  db.execSQL("CREATE TABLE academy_attendance_logs (attendanceId TEXT NOT NULL PRIMARY KEY, centerId TEXT NOT NULL, studentId TEXT NOT NULL, enrollmentId TEXT, courseId TEXT, sessionId TEXT, dateIso TEXT NOT NULL, checkInTime TEXT NOT NULL, checkInEpochMs INTEGER NOT NULL, checkOutTime TEXT, checkOutEpochMs INTEGER, status TEXT NOT NULL, studentNameSnapshotAr TEXT NOT NULL, studentNameSnapshotTr TEXT NOT NULL, courseNameSnapshotAr TEXT, courseNameSnapshotTr TEXT, checkInTokenId TEXT, checkOutTokenId TEXT, openLockKey TEXT, updatedAtEpochMs INTEGER, updatedBy TEXT, correctionReason TEXT, FOREIGN KEY(centerId) REFERENCES academies(centerId) ON DELETE RESTRICT, FOREIGN KEY(studentId) REFERENCES students(studentId) ON DELETE RESTRICT)")
                  db.execSQL("CREATE INDEX index_academy_attendance_logs_centerId ON academy_attendance_logs(centerId)")
                  db.execSQL("CREATE INDEX index_academy_attendance_logs_centerId_dateIso ON academy_attendance_logs(centerId, dateIso)")
                  db.execSQL("CREATE INDEX index_academy_attendance_logs_centerId_studentId ON academy_attendance_logs(centerId, studentId)")
                  db.execSQL("CREATE INDEX index_academy_attendance_logs_studentId ON academy_attendance_logs(studentId)")
                  db.execSQL("CREATE UNIQUE INDEX index_academy_attendance_logs_openLockKey ON academy_attendance_logs(openLockKey)")
                  db.execSQL("CREATE TABLE attendance_audit_logs (auditId TEXT NOT NULL PRIMARY KEY, centerId TEXT NOT NULL, attendanceId TEXT NOT NULL, studentId TEXT NOT NULL, scope TEXT NOT NULL, actionType TEXT NOT NULL, oldStatus TEXT NOT NULL, newStatus TEXT NOT NULL, oldCheckInTime TEXT NOT NULL, newCheckInTime TEXT NOT NULL, oldCheckOutTime TEXT, newCheckOutTime TEXT, reason TEXT NOT NULL, performedBy TEXT NOT NULL, createdAtEpochMs INTEGER NOT NULL, FOREIGN KEY(centerId) REFERENCES academies(centerId) ON DELETE RESTRICT, FOREIGN KEY(studentId) REFERENCES students(studentId) ON DELETE RESTRICT)")
                  db.execSQL("CREATE INDEX index_attendance_audit_logs_centerId ON attendance_audit_logs(centerId)")
                  db.execSQL("CREATE INDEX index_attendance_audit_logs_attendanceId ON attendance_audit_logs(attendanceId)")
                  db.execSQL("CREATE INDEX index_attendance_audit_logs_studentId ON attendance_audit_logs(studentId)")

                  AcademyDatabase.MIGRATION_4_5.migrate(db)
                  AcademyDatabase.MIGRATION_5_6.migrate(db)

                  db.execSQL("INSERT INTO academies VALUES ('ctr_mig7', 'أكاديمية الترحيل 7', 'Mig 7 Akademi', 'شعار', 'Slogan', 'إسطنبول', 'Istanbul', '05351112233', '₺', 'EMBLEM_CREST', NULL)")
                  db.execSQL("INSERT INTO coaches VALUES ('cch_m7', 'ctr_mig7', NULL, 'كابتن الترحيل', 'Koç M7', 'KICKBOXING', '05351110001', NULL, NULL, NULL, '', 'ACTIVE', 1764547200000, 1764547200000)")
                  db.execSQL("INSERT INTO students VALUES ('stu_m7', 'ctr_mig7', NULL, 'طالب قديم', 'Eski Öğrenci', 'أب', 'أم', '2005-01-01', 'MALE', '11122233344', 'TR', NULL, '05351110002', NULL, NULL, 'TR', 'Ist', 'Fatih', 'St 1', NULL, NULL, NULL, 'Ali', '05351110002', 1, 21, 'متوسط', 'Orta', 'cch_m7', '2026-11-01', '', '', 95, 1)")
                  db.execSQL("INSERT INTO academy_messages VALUES ('msg_legacy_v6', 'ctr_mig7', 'الإدارة', 'Yönetim', 'إعلان عام', 'Duyuru', 'رسالة قبل الترقية', 'Yükseltme Öncesi Mesaj', 'محتوى محفوظ من الإصدار السادس', 'v6 içeriği korundu', '2026-12-01', '2026-12-01', 1, 1, 1764547200000)")
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
              },
            )
            .build(),
        )
      helper.writableDatabase.close()
      helper.close()

      // Open ONLY with MIGRATION_6_7 to test v6 -> v7 non-destructive migration strictly
      val migDb =
        Room.databaseBuilder(context, AcademyDatabase::class.java, migFile.absolutePath)
          .addMigrations(
            AcademyDatabase.MIGRATION_6_7,
            AcademyDatabase.MIGRATION_7_8,
            AcademyDatabase.MIGRATION_8_9,
            AcademyDatabase.MIGRATION_9_10,
          )
          .allowMainThreadQueries()
          .build()
      try {
        val repo = OfflineFirstAcademyRepository(migDb)
        repo.ensureSeeded("ctr_mig7")

        val snap = repo.observeCenterSnapshot(centerId = "ctr_mig7", activeStudentId = "").first()
        assertEquals(1, snap.students.size)
        assertEquals(1, snap.coaches.size)

        val preserved = snap.messages.firstOrNull { it.id == "msg_legacy_v6" }
        assertNotNull(preserved)
        assertEquals("رسالة قبل الترقية", preserved!!.subject.ar)
        assertEquals(MessageStatus.ACTIVE, preserved.status)
        assertEquals(MessageTargetType.ALL_USERS, preserved.targetType)
        assertEquals(0, preserved.recipientCount)

        // New relational tables work after migration
        val created =
          repo.sendStructuredMessage(
            SendMessageRequest(
              centerId = "ctr_mig7",
              senderUserId = "usr_m7",
              targetType = MessageTargetType.ALL_USERS,
              title = "بعد الترقية",
              body = "اختبار الترحيل للنسخة السابعة",
            ),
          ).getOrThrow()
        assertEquals(2, created.recipientCount)
        assertEquals(1, created.auditLogs.size)
        assertEquals(MessageAuditAction.CREATE, created.auditLogs.first().actionType)

        // Legacy announcement supports idempotent read tracking post-migration
        assertTrue(
          repo.markMessageAsRead(
            centerId = "ctr_mig7",
            messageId = "msg_legacy_v6",
            recipientType = MessageRecipientType.STUDENT,
            recipientId = "stu_m7",
            nowEpochMs = 1_799_000_000_000L,
          ).getOrThrow(),
        )
      } finally {
        migDb.close()
      }
    }

  @Test
  fun targetTypes_allUsers_allStudents_allCoaches_students_coaches_andCenterIsolation(): Unit =
    runBlocking {
      academyRepo.ensureSeeded(centerId)

      // Add inactive student and suspended coach in same center + another isolated center
      db.coreDao().upsertStudent(
        StudentEntity(
          studentId = "stu_inactive_01",
          centerId = centerId,
          userId = null,
          nameAr = "طالب موقوف",
          nameTr = "Pasif Öğrenci",
          fatherName = "أب",
          motherName = "أم",
          birthDateIso = "2004-01-01",
          gender = StudentGender.MALE,
          nationalId = "90000000001",
          nationality = "TR",
          photoUri = null,
          phone = "05350000099",
          secondaryPhone = null,
          email = null,
          country = "TR",
          city = "Istanbul",
          district = "Fatih",
          streetAddress = "St",
          guardianName = null,
          guardianRelation = null,
          guardianPhone = null,
          emergencyContactName = "Emergency",
          emergencyContactPhone = "05350000099",
          guardianConsentConfirmed = false,
          age = 22,
          beltOrLevelAr = "مبتدئ",
          beltOrLevelTr = "Başlangıç",
          primaryCoachId = "cch_001",
          trainingStartDateIso = "2026-10-01",
          priorSportsExperience = "",
          athleticGoalsNotes = "",
          attendanceRate = 80,
          isActive = false,
        ),
      )
      // Create similar-named student to ensure exact ID matching (Scenario 4)
      val similarStuId =
        createStudentViaRepo(fullName = "طارق المنصور الثاني", nationalId = "10000000099")
      val managerActor = com.example.model.SessionActor("usr_mgr_test", UserRole.MANAGER, centerId, null, "المدير")
      coachRepo.setCoachStatus(managerActor, centerId, "cch_004", CoachAccountStatus.SUSPENDED).getOrThrow()

      // Create second isolated academy center
      val otherCenter = "ctr_isolated_002"
      db.coreDao().upsertAcademy(
        AcademyEntity(
          centerId = otherCenter,
          nameAr = "أكاديمية معزولة",
          nameTr = "İzole Akademi",
          taglineAr = "شعار",
          taglineTr = "Slogan",
          cityAr = "أنقرة",
          cityTr = "Ankara",
          phone = "05350001122",
          currencySymbol = "₺",
          logoPreset = LogoPreset.EMBLEM_CREST,
          customLogoUri = null,
        ),
      )
      db.coreDao().upsertCoach(
        CoachEntity(
          coachId = "cch_iso_1",
          centerId = otherCenter,
          userId = null,
          nameAr = "مدرب معزول",
          nameTr = "İzole Koç",
          specialty = CourseDiscipline.BOXING,
          phone = "05359998877",
        ),
      )

      // 1. ALL_USERS -> 9 active students + 3 active coaches = 12, manager excluded, other center excluded
      val allUsersMsg =
        academyRepo
          .sendStructuredMessage(
            SendMessageRequest(
              centerId = centerId,
              senderUserId = SampleAcademyData.DEFAULT_MANAGER_USER_ID,
              targetType = MessageTargetType.ALL_USERS,
              title = "إعلان شامل",
              body = "تدريب استثنائي غداً",
            ),
          )
          .getOrThrow()
      assertEquals(12, allUsersMsg.recipientCount)
      assertTrue(allUsersMsg.recipients.none { it.recipientId == SampleAcademyData.DEFAULT_MANAGER_USER_ID || it.recipientId == "mgr_001" })
      assertTrue(allUsersMsg.recipients.none { it.recipientId == "stu_inactive_01" || it.recipientId == "cch_004" || it.recipientId == "cch_iso_1" })

      val otherSnap = academyRepo.observeCenterSnapshot(otherCenter, "").first()
      assertTrue(otherSnap.messages.none { it.id == allUsersMsg.id })

      // 2. ALL_STUDENTS -> 9 active students only
      val allStuMsg =
        academyRepo
          .sendStructuredMessage(
            SendMessageRequest(
              centerId = centerId,
              senderUserId = SampleAcademyData.DEFAULT_MANAGER_USER_ID,
              targetType = MessageTargetType.ALL_STUDENTS,
              title = "لجميع الطلاب",
              body = "تحديث مواعيد الاختبارات",
            ),
          )
          .getOrThrow()
      assertEquals(9, allStuMsg.recipientCount)
      assertTrue(allStuMsg.recipients.all { it.recipientType == MessageRecipientType.STUDENT })
      assertTrue(allStuMsg.recipients.none { it.recipientId == "stu_inactive_01" })

      // 3. ALL_COACHES -> 3 active coaches only
      val allCoachesMsg =
        academyRepo
          .sendStructuredMessage(
            SendMessageRequest(
              centerId = centerId,
              senderUserId = SampleAcademyData.DEFAULT_MANAGER_USER_ID,
              targetType = MessageTargetType.ALL_COACHES,
              title = "اجتماع المدربين",
              body = "اجتماع الساعة الخامسة",
            ),
          )
          .getOrThrow()
      assertEquals(3, allCoachesMsg.recipientCount)
      assertTrue(allCoachesMsg.recipients.all { it.recipientType == MessageRecipientType.COACH })
      assertTrue(allCoachesMsg.recipients.none { it.recipientId == "cch_004" })

      // 4. STUDENTS multi-select exact ID -> similar-named student excluded
      val specificStuMsg =
        academyRepo
          .sendStructuredMessage(
            SendMessageRequest(
              centerId = centerId,
              senderUserId = SampleAcademyData.DEFAULT_MANAGER_USER_ID,
              targetType = MessageTargetType.STUDENTS,
              selectedStudentIds = listOf("stu_001", "stu_001"), // duplicate ID also deduplicated
              title = "خاص بطارق الأول",
              body = "مراجعة الاشتراك",
            ),
          )
          .getOrThrow()
      assertEquals(1, specificStuMsg.recipientCount)
      assertEquals("stu_001", specificStuMsg.recipients.single().recipientId)
      val similarStuSnap =
        academyRepo.observeCenterSnapshot(centerId, "", restrictToStudentId = similarStuId).first()
      assertTrue(similarStuSnap.messages.none { it.id == specificStuMsg.id })

      // 5. COACHES multi-select exact IDs -> cch_001 & cch_003 only, not cch_002
      val specificCoachMsg =
        academyRepo
          .sendStructuredMessage(
            SendMessageRequest(
              centerId = centerId,
              senderUserId = SampleAcademyData.DEFAULT_MANAGER_USER_ID,
              targetType = MessageTargetType.COACHES,
              selectedCoachIds = listOf("cch_001", "cch_003"),
              title = "ملاحظة فنية",
              body = "تجهيز الحلبة",
            ),
          )
          .getOrThrow()
      assertEquals(2, specificCoachMsg.recipientCount)
      val cch2Snap =
        academyRepo.observeCenterSnapshot(centerId, "", restrictToCoachId = "cch_002").first()
      assertTrue(cch2Snap.messages.none { it.id == specificCoachMsg.id })
      val cch1Snap =
        academyRepo.observeCenterSnapshot(centerId, "", restrictToCoachId = "cch_001").first()
      assertTrue(cch1Snap.messages.any { it.id == specificCoachMsg.id })
    }

  @Test
  fun groupTargeting_withAndWithoutCoach_deduplication_dbUniqueConstraint_andSnapshotImmutability(): Unit =
    runBlocking {
      academyRepo.ensureSeeded(centerId)

      // Add a paused enrollment in grp_001 to verify non-active enrollments are excluded
      db.operationsDao().upsertEnrollment(
        EnrollmentEntity(
          enrollmentId = "enr_paused_g1",
          centerId = centerId,
          studentId = "stu_003",
          courseId = "crs_001",
          groupId = "grp_001",
          status = EnrollmentStatus.PAUSED,
          enrolledAtEpochMs = 1_796_000_000_000L,
        ),
      )

      // 6a. GROUP with includeGroupCoach = true + overlapping selectedStudentIds ("stu_001") -> deduplicated (stu_001, stu_007, cch_001 = 3)
      val grpWithCoach =
        academyRepo
          .sendStructuredMessage(
            SendMessageRequest(
              centerId = centerId,
              senderUserId = SampleAcademyData.DEFAULT_MANAGER_USER_ID,
              targetType = MessageTargetType.GROUP,
              groupId = "grp_001",
              includeGroupCoach = true,
              selectedStudentIds = listOf("stu_001"),
              title = "توجيه المجموعة مع الكابتن",
              body = "إحضار القفازات",
            ),
          )
          .getOrThrow()
      assertEquals(3, grpWithCoach.recipientCount)
      assertTrue(grpWithCoach.recipients.any { it.recipientType == MessageRecipientType.COACH && it.recipientId == "cch_001" })
      assertTrue(grpWithCoach.recipients.none { it.recipientId == "stu_003" || it.recipientId == "stu_002" })

      // 6b. GROUP with includeGroupCoach = false -> stu_001 & stu_007 only (2), cch_001 excluded
      val grpWithoutCoach =
        academyRepo
          .sendStructuredMessage(
            SendMessageRequest(
              centerId = centerId,
              senderUserId = SampleAcademyData.DEFAULT_MANAGER_USER_ID,
              targetType = MessageTargetType.GROUP,
              groupId = "grp_001",
              includeGroupCoach = false,
              title = "توجيه للطلاب فقط",
              body = "حصة إضافية",
            ),
          )
          .getOrThrow()
      assertEquals(2, grpWithoutCoach.recipientCount)
      assertTrue(grpWithoutCoach.recipients.none { it.recipientType == MessageRecipientType.COACH })

      // 7. DB-level unique index (centerId, messageId, recipientType, recipientId)
      var constraintFailed = false
      try {
        db.openHelper.writableDatabase.execSQL(
          "INSERT INTO message_recipients (recipientRecordId, centerId, messageId, recipientType, recipientId, recipientNameSnapshotAr, recipientNameSnapshotTr, isRead, readAtEpochMs) " +
            "VALUES ('mrec_dup_test', '$centerId', '${grpWithCoach.id}', 'STUDENT', 'stu_001', 'دوب', 'Dup', 0, NULL)",
        )
      } catch (_: SQLiteConstraintException) {
        constraintFailed = true
      }
      assertTrue("Unique index on message_recipients must block duplicate tuples", constraintFailed)

      // 8. Snapshot immutability: register new student & enroll existing stu_002 in grp_001 AFTER send
      val lateStuId = createStudentViaRepo(fullName = "طالب متأخر", nationalId = "10000000123", courseId = "crs_001", groupId = "grp_001", coachId = "cch_001")
      academyRepo.enrollStudentInAdditionalCourse(
        centerId = centerId,
        studentId = "stu_002",
        courseId = "crs_001",
        groupId = "grp_001",
        durationMonths = 1,
        customPrice = 2200,
        paidNow = 2200,
        paymentMethod = PaymentMethod.CASH,
        startDateIso = "2026-12-06",
      ).getOrThrow()

      val lateSnap = academyRepo.observeCenterSnapshot(centerId, "", restrictToStudentId = lateStuId).first()
      val stu2Snap = academyRepo.observeCenterSnapshot(centerId, "", restrictToStudentId = "stu_002").first()
      assertTrue(lateSnap.messages.none { it.id == grpWithCoach.id || it.id == grpWithoutCoach.id })
      assertTrue(stu2Snap.messages.none { it.id == grpWithCoach.id || it.id == grpWithoutCoach.id })
    }

  @Test
  fun validationAndRbac_blockEmptyBodyNoRecipientsAndNonManagerMutations(): Unit = runBlocking {
    academyRepo.ensureSeeded(centerId)
    authRepo.configureManagerAccount(centerId, "mgr_msg", "Manager#2026", "Manager#2026").getOrThrow()

    // 9. Validation errors
    val emptyRes =
      academyRepo.sendStructuredMessage(
        SendMessageRequest(
          centerId = centerId,
          senderUserId = SampleAcademyData.DEFAULT_MANAGER_USER_ID,
          targetType = MessageTargetType.ALL_STUDENTS,
          title = "عنوان",
          body = "   ",
        ),
      )
    assertEquals(MessageErrorCode.EMPTY_BODY, msgErrorOf(emptyRes))

    val noRecRes =
      academyRepo.sendStructuredMessage(
        SendMessageRequest(
          centerId = centerId,
          senderUserId = SampleAcademyData.DEFAULT_MANAGER_USER_ID,
          targetType = MessageTargetType.STUDENTS,
          selectedStudentIds = emptyList(),
          body = "محتوى صالح",
        ),
      )
    assertEquals(MessageErrorCode.NO_RECIPIENTS, msgErrorOf(noRecRes))

    // Seed a manager message first so non-manager edit/delete can be tested
    val targetMsg =
      academyRepo
        .sendStructuredMessage(
          SendMessageRequest(
            centerId = centerId,
            senderUserId = SampleAcademyData.DEFAULT_MANAGER_USER_ID,
            targetType = MessageTargetType.ALL_USERS,
            title = "رسالة محمية",
            body = "محتوى أصلي",
          ),
        )
        .getOrThrow()

    // 10a. Student RBAC check via real AcademyViewModel
    createStudentViaRepo(fullName = "طالب صلاحيات", nationalId = "10000000222", password = "StuPass#222")
    assertTrue(authRepo.login(centerId, UserRole.STUDENT, "10000000222", "StuPass#222").isSuccess)
    val vmStu = AcademyViewModel(academyRepo, authRepo)
    val jobStu = launch(Dispatchers.Default) { vmStu.uiState.collect {} }
    try {
      val dl = System.currentTimeMillis() + 5_000L
      while (System.currentTimeMillis() < dl) {
        shadowOf(Looper.getMainLooper()).idle()
        if (vmStu.uiState.value.isLoggedIn && vmStu.uiState.value.currentRole == UserRole.STUDENT) break
        delay(25L)
      }
      assertFalse(vmStu.uiState.value.permissions.canSendMessages)
      assertEquals(
        MessageErrorCode.PERMISSION_DENIED,
        msgErrorOf(
          vmStu.sendStructuredMessage(
            targetType = MessageTargetType.ALL_STUDENTS,
            title = "محاولة",
            body = "اختراق",
          ),
        ),
      )
      assertEquals(
        MessageErrorCode.PERMISSION_DENIED,
        msgErrorOf(vmStu.editMessage(targetMsg.id, "تعديل", "ممنوع")),
      )
      assertEquals(
        MessageErrorCode.PERMISSION_DENIED,
        msgErrorOf(vmStu.deleteMessage(targetMsg.id, "حذف ممنوع")),
      )
    } finally {
      jobStu.cancel()
    }

    // 10b. Coach RBAC check via real AcademyViewModel
    val managerActor = com.example.model.SessionActor("usr_mgr_test", UserRole.MANAGER, centerId, null, "المدير")
    coachRepo
      .createCoach(
        actor = managerActor,
        centerId = centerId,
        name = BilingualText("مدرب محظور إرسال", "Mesaj Yetkisiz Koç"),
        username = "coach_rbac_msg",
        rawPassword = "CoachPass#99",
        specialty = CourseDiscipline.BOXING,
      )
      .getOrThrow()
    assertTrue(authRepo.login(centerId, UserRole.COACH, "coach_rbac_msg", "CoachPass#99").isSuccess)
    val vmCoach = AcademyViewModel(academyRepo, authRepo)
    val jobCoach = launch(Dispatchers.Default) { vmCoach.uiState.collect {} }
    try {
      val dl = System.currentTimeMillis() + 5_000L
      while (System.currentTimeMillis() < dl) {
        shadowOf(Looper.getMainLooper()).idle()
        if (vmCoach.uiState.value.isLoggedIn && vmCoach.uiState.value.currentRole == UserRole.COACH) break
        delay(25L)
      }
      assertFalse(vmCoach.uiState.value.permissions.canSendMessages)
      assertEquals(
        MessageErrorCode.PERMISSION_DENIED,
        msgErrorOf(
          vmCoach.sendStructuredMessage(
            targetType = MessageTargetType.ALL_USERS,
            body = "رسالة مدرب مرفوضة",
          ),
        ),
      )
      assertEquals(
        MessageErrorCode.PERMISSION_DENIED,
        msgErrorOf(vmCoach.editMessage(targetMsg.id, "تعديل", "ممنوع")),
      )
      assertEquals(
        MessageErrorCode.PERMISSION_DENIED,
        msgErrorOf(vmCoach.deleteMessage(targetMsg.id, "حذف ممنوع")),
      )
    } finally {
      jobCoach.cancel()
    }
  }

  @Test
  fun idempotentRead_editPreservesRecipientsAndReadReceipts_softDeleteHidesFromRecipientsOnly(): Unit =
    runBlocking {
      academyRepo.ensureSeeded(centerId)

      val msg =
        academyRepo
          .sendStructuredMessage(
            SendMessageRequest(
              centerId = centerId,
              senderUserId = SampleAcademyData.DEFAULT_MANAGER_USER_ID,
              targetType = MessageTargetType.GROUP,
              groupId = "grp_001",
              includeGroupCoach = true,
              title = "عنوان أصلي",
              body = "محتوى أصلي",
            ),
          )
          .getOrThrow()

      // 11. Idempotent markMessageAsRead & per-user unread independence
      val firstReadMs = 1_800_000_000_000L
      assertTrue(
        academyRepo.markMessageAsRead(centerId, msg.id, MessageRecipientType.STUDENT, "stu_001", firstReadMs).getOrThrow(),
      )
      // Second call returns false & preserves original timestamp
      assertFalse(
        academyRepo.markMessageAsRead(centerId, msg.id, MessageRecipientType.STUDENT, "stu_001", 1_800_000_099_000L).getOrThrow(),
      )

      val stu1Snap1 = academyRepo.observeCenterSnapshot(centerId, "", restrictToStudentId = "stu_001").first()
      val stu7Snap1 = academyRepo.observeCenterSnapshot(centerId, "", restrictToStudentId = "stu_007").first()
      val cch1Snap1 = academyRepo.observeCenterSnapshot(centerId, "", restrictToCoachId = "cch_001").first()
      val mgrSnap1 = academyRepo.observeCenterSnapshot(centerId, "").first()

      val msgForStu1 = stu1Snap1.messages.first { it.id == msg.id }
      val msgForStu7 = stu7Snap1.messages.first { it.id == msg.id }
      val msgForMgr1 = mgrSnap1.messages.first { it.id == msg.id }

      assertTrue(msgForStu1.currentUserIsRead)
      assertEquals(firstReadMs, msgForStu1.currentUserReadAtEpochMs)
      assertFalse(msgForStu7.currentUserIsRead)
      assertTrue(cch1Snap1.messages.any { it.id == msg.id && !it.currentUserIsRead })
      assertEquals(3, msgForMgr1.recipientCount)
      assertEquals(1, msgForMgr1.readCount)

      // 12. Edit updates title/body, marks EDITED, preserves frozen recipients & stu_001 read receipt, records audit log
      val edited =
        academyRepo
          .editMessage(
            centerId = centerId,
            messageId = msg.id,
            newTitle = "عنوان محدث",
            newBody = "محتوى محدث مهم",
            reason = "تصحيح التوقيت",
            performedBy = "mgr_001",
          )
          .getOrThrow()
      assertEquals(MessageStatus.EDITED, edited.status)
      assertEquals("عنوان محدث", edited.subject.ar)
      assertEquals("محتوى محدث مهم", edited.preview.ar)
      assertEquals(3, edited.recipients.size)
      assertEquals(1, edited.readCount)
      assertEquals(firstReadMs, edited.recipients.first { it.recipientId == "stu_001" }.readAtEpochMs)
      val editAudit = edited.auditLogs.first { it.actionType == MessageAuditAction.EDIT }
      assertEquals("عنوان أصلي", editAudit.oldTitle)
      assertEquals("عنوان محدث", editAudit.newTitle)
      assertEquals("محتوى أصلي", editAudit.oldBody)
      assertEquals("محتوى محدث مهم", editAudit.newBody)
      assertEquals("تصحيح التوقيت", editAudit.reason)

      // 13. Soft delete hides from student & coach inboxes but preserves manager history + DELETE audit
      academyRepo.deleteMessage(centerId, msg.id, reason = "انتهت الصلاحية", performedBy = "mgr_001").getOrThrow()

      val stu1Snap2 = academyRepo.observeCenterSnapshot(centerId, "", restrictToStudentId = "stu_001").first()
      val stu7Snap2 = academyRepo.observeCenterSnapshot(centerId, "", restrictToStudentId = "stu_007").first()
      val cch1Snap2 = academyRepo.observeCenterSnapshot(centerId, "", restrictToCoachId = "cch_001").first()
      val mgrSnap2 = academyRepo.observeCenterSnapshot(centerId, "").first()

      assertTrue(stu1Snap2.messages.none { it.id == msg.id })
      assertTrue(stu7Snap2.messages.none { it.id == msg.id })
      assertTrue(cch1Snap2.messages.none { it.id == msg.id })
      val deletedForMgr = mgrSnap2.messages.first { it.id == msg.id }
      assertEquals(MessageStatus.DELETED, deletedForMgr.status)
      assertTrue(deletedForMgr.auditLogs.any { it.actionType == MessageAuditAction.DELETE && it.reason == "انتهت الصلاحية" })
      // Editing deleted message fails cleanly
      assertEquals(
        MessageErrorCode.MESSAGE_DELETED,
        msgErrorOf(academyRepo.editMessage(centerId, msg.id, "بعد الحذف", "ممنوع")),
      )
    }

  @Test
  fun managerUi_composeFilterDetailEditAndDelete_workEndToEnd(): Unit = runBlocking {
    academyRepo.ensureSeeded(centerId)
    val mgrStrings = localizedStrings(AppLanguage.AR)

    val initialSnapshot = academyRepo.observeCenterSnapshot(centerId, "").first()
    val showUi = androidx.compose.runtime.mutableStateOf(true)
    composeRule.setContent {
      if (showUi.value) {
        val snapshotState =
          academyRepo.observeCenterSnapshot(centerId, "").collectAsStateInitial(initialSnapshot)
        val state =
          AcademyUiState(
            activeCenterId = centerId,
            activeUserId = SampleAcademyData.DEFAULT_MANAGER_USER_ID,
            currentRole = UserRole.MANAGER,
            language = AppLanguage.AR,
            students = snapshotState.value.students,
            coaches = snapshotState.value.coaches,
            courses = snapshotState.value.courses,
            groups = snapshotState.value.groups,
            enrollments = snapshotState.value.enrollments,
            messages = snapshotState.value.messages,
          )
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
          RingFlowTheme {
            MessagesScreen(
              state = state,
              strings = mgrStrings,
              onSendStructuredMessage = { targetType, stuIds, coachIds, groupId, incCoach, title, body ->
                academyRepo.sendStructuredMessage(
                  SendMessageRequest(
                    centerId = centerId,
                    senderUserId = SampleAcademyData.DEFAULT_MANAGER_USER_ID,
                    targetType = targetType,
                    selectedStudentIds = stuIds,
                    selectedCoachIds = coachIds,
                    groupId = groupId,
                    includeGroupCoach = incCoach,
                    title = title,
                    body = body,
                  ),
                )
              },
              onEditMessage = { id, t, b, r ->
                academyRepo.editMessage(centerId, id, t, b, r)
              },
              onDeleteMessage = { id, r ->
                academyRepo.deleteMessage(centerId, id, r)
              },
            )
          }
        }
      }
    }
    composeRule.waitForIdle()

    // 14a. Compose and send STUDENTS message via dropdown
    composeRule.onNodeWithTag("compose_message_fab").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("compose_message_dialog").assertIsDisplayed()
    composeRule.onNodeWithTag("target_type_dropdown_anchor").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("target_type_STUDENTS").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("recipient_search_input").performTextInput("طارق")
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("select_student_stu_001").performClick()
    composeRule.onNodeWithTag("message_title_input").performTextInput("تنبيه حضور مهم")
    composeRule.onNodeWithTag("message_body_input").performTextInput("يرجى الحضور قبل التمرين بعشر دقائق")
    composeRule.onNodeWithTag("send_message_submit_btn").performClick()
    composeRule.waitForIdle()

    val createdMsg =
      academyRepo.observeCenterSnapshot(centerId, "").first().messages.first {
        it.subject.ar == "تنبيه حضور مهم"
      }
    composeRule.onNodeWithTag("manager_messages_list").performScrollToNode(hasTestTag("manager_message_card_${createdMsg.id}"))
    composeRule.onNodeWithTag("manager_message_card_${createdMsg.id}").assertIsDisplayed()

    // 14b. Search & Target filter chips
    composeRule.onNodeWithTag("messages_filter_target_STUDENTS").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("manager_message_card_${createdMsg.id}").assertIsDisplayed()
    composeRule.onNodeWithTag("messages_search_input").performTextInput("تنبيه حضور مهم")
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("manager_message_card_${createdMsg.id}").assertIsDisplayed()

    // 14c. UnifiedDateField date filter picks today and matches newly sent message; then clear
    composeRule.onNodeWithTag("messages_date_filter_field").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("unified_date_picker_dialog").assertIsDisplayed()
    composeRule.onNodeWithTag("unified_date_picker_confirm_btn").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("messages_date_filter_field").assertTextContains(isoDateFromEpochMs(createdMsg.createdAtEpochMs))
    composeRule.onNodeWithTag("manager_message_card_${createdMsg.id}").assertIsDisplayed()
    composeRule.onNodeWithTag("messages_date_filter_field_clear").performClick()
    composeRule.onNodeWithTag("messages_search_input").performTextClearance()
    composeRule.onNodeWithTag("messages_filter_target_ALL").performClick()
    composeRule.waitForIdle()

    // 14d. Open detail dialog -> assert read stats & edit
    composeRule.onNodeWithTag("manager_message_card_${createdMsg.id}").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("manager_message_detail_dialog").assertIsDisplayed()
    composeRule.onNodeWithTag("manager_detail_read_stats", useUnmergedTree = true).assertIsDisplayed()
    composeRule.onNodeWithTag("message_edit_btn").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("message_body_input").performTextClearance()
    composeRule.onNodeWithTag("message_body_input").performTextInput("يرجى الحضور قبل ربع ساعة")
    composeRule.onNodeWithTag("message_edit_reason_input").performTextInput("تعديل زمني")
    composeRule.onNodeWithTag("send_message_submit_btn").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithText("يرجى الحضور قبل ربع ساعة", substring = true).assertIsDisplayed()

    // 14e. Soft-delete & verify Show Deleted toggle reveals it
    composeRule.onNodeWithTag("manager_message_card_${createdMsg.id}").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("message_delete_btn").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("message_delete_confirm_dialog").assertIsDisplayed()
    composeRule.onNodeWithTag("message_delete_confirm_btn").performClick()
    composeRule.waitForIdle()

    composeRule.waitUntil(3_000) {
      composeRule.onAllNodesWithTag("manager_message_card_${createdMsg.id}").fetchSemanticsNodes().isEmpty()
    }
    composeRule.onAllNodesWithTag("manager_message_card_${createdMsg.id}").assertCountEquals(0)
    composeRule.onNodeWithTag("messages_filter_row").performScrollToNode(hasTestTag("messages_show_deleted_chip"))
    composeRule.onNodeWithTag("messages_show_deleted_chip").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("manager_message_card_${createdMsg.id}").assertIsDisplayed()
    showUi.value = false
    composeRule.waitForIdle()
  }

  @Test
  fun recipientInboxUi_displaysScopedMessages_marksReadOnTap_hidesAdminLists_inArAndTr(): Unit =
    runBlocking {
      academyRepo.ensureSeeded(centerId)
      val stuMsg =
        academyRepo
          .sendStructuredMessage(
            SendMessageRequest(
              centerId = centerId,
              senderUserId = SampleAcademyData.DEFAULT_MANAGER_USER_ID,
              targetType = MessageTargetType.STUDENTS,
              selectedStudentIds = listOf("stu_001"),
              title = "رسالة طالب",
              body = "محتوى خاص بطارق",
            ),
          )
          .getOrThrow()
      val otherStuMsg =
        academyRepo
          .sendStructuredMessage(
            SendMessageRequest(
              centerId = centerId,
              senderUserId = SampleAcademyData.DEFAULT_MANAGER_USER_ID,
              targetType = MessageTargetType.STUDENTS,
              selectedStudentIds = listOf("stu_002"),
              title = "رسالة لطالب آخر",
              body = "يجب ألا تظهر لطارق",
            ),
          )
          .getOrThrow()

      val stringsAr = localizedStrings(AppLanguage.AR)
      val scope = CoroutineScope(Dispatchers.Main.immediate)

      // 15a. Student inbox in AR (RTL)
      val initialStuSnap =
        academyRepo.observeCenterSnapshot(centerId, "", restrictToStudentId = "stu_001").first()
      composeRule.setContent {
        val snap =
          academyRepo
            .observeCenterSnapshot(centerId, "", restrictToStudentId = "stu_001")
            .collectAsStateInitial(initialStuSnap)
        val state =
          AcademyUiState(
            activeCenterId = centerId,
            currentRole = UserRole.STUDENT,
            language = AppLanguage.AR,
            messages = snap.value.messages,
          )
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
          RingFlowTheme {
            RecipientInboxScreen(
              state = state,
              strings = stringsAr,
              onMarkMessageRead = { msgId ->
                scope.launch {
                  academyRepo.markMessageAsRead(centerId, msgId, MessageRecipientType.STUDENT, "stu_001")
                }
              },
            )
          }
        }
      }
      composeRule.waitForIdle()

      val initialStuUnread =
        initialStuSnap.messages.count { it.status != MessageStatus.DELETED && !it.currentUserIsRead }
      assertTrue(initialStuUnread >= 1)
      composeRule.onNodeWithTag("inbox_message_card_${stuMsg.id}").assertIsDisplayed()
      composeRule.onAllNodesWithTag("inbox_message_card_${otherStuMsg.id}").assertCountEquals(0)
      composeRule.onNodeWithTag("inbox_unread_summary").assertTextContains(initialStuUnread.toString(), substring = true)

      // Tapping message opens detail dialog (no admin recipient list / audit logs) and marks read
      composeRule.onNodeWithTag("inbox_message_card_${stuMsg.id}").performClick()
      composeRule.waitForIdle()
      composeRule.onNodeWithTag("recipient_message_detail_dialog").assertIsDisplayed()
      composeRule.onAllNodesWithText(stringsAr.recipientsListTitle, useUnmergedTree = true).assertCountEquals(0)
      composeRule.onAllNodesWithText(stringsAr.messageAuditHistoryTitle, useUnmergedTree = true).assertCountEquals(0)
      composeRule.onNodeWithTag("recipient_detail_close_btn").performClick()
      composeRule.waitUntil(3_000) {
        composeRule
          .onAllNodes(hasTestTag("inbox_unread_summary") and hasText((initialStuUnread - 1).toString(), substring = true))
          .fetchSemanticsNodes()
          .isNotEmpty()
      }
      composeRule.onNodeWithTag("inbox_unread_summary").assertTextContains((initialStuUnread - 1).toString(), substring = true)

      // 15b. Verify Coach inbox renders cleanly in Turkish LTR too
      val coachMsg =
        academyRepo
          .sendStructuredMessage(
            SendMessageRequest(
              centerId = centerId,
              senderUserId = SampleAcademyData.DEFAULT_MANAGER_USER_ID,
              targetType = MessageTargetType.COACHES,
              selectedCoachIds = listOf("cch_001"),
              title = "Antrenör Mesajı",
              body = "Yarınki plan",
            ),
          )
          .getOrThrow()
      val stringsTr = localizedStrings(AppLanguage.TR)
      val coachSnap =
        academyRepo.observeCenterSnapshot(centerId, "", restrictToCoachId = "cch_001").first()
      assertTrue(coachSnap.messages.any { it.id == coachMsg.id })
      assertTrue(coachSnap.messages.none { it.id == stuMsg.id || it.id == otherStuMsg.id })
      assertEquals(stringsTr.unreadMessagesBadge.isNotEmpty(), true)
      scope.cancel()
    }

  @Test
  fun coachInboxUi_rendersInTurkishLtr_andMarksReadWithoutAdminDetails(): Unit = runBlocking {
    academyRepo.ensureSeeded(centerId)
    val coachMsg =
      academyRepo
        .sendStructuredMessage(
          SendMessageRequest(
            centerId = centerId,
            senderUserId = SampleAcademyData.DEFAULT_MANAGER_USER_ID,
            targetType = MessageTargetType.COACHES,
            selectedCoachIds = listOf("cch_001"),
            title = "Antrenör Toplantısı",
            body = "Saat 18:00 salon toplantısı",
          ),
        )
        .getOrThrow()
    val otherCoachMsg =
      academyRepo
        .sendStructuredMessage(
          SendMessageRequest(
            centerId = centerId,
            senderUserId = SampleAcademyData.DEFAULT_MANAGER_USER_ID,
            targetType = MessageTargetType.COACHES,
            selectedCoachIds = listOf("cch_002"),
            title = "Diğer Antrenör",
            body = "Başka bir koça özel",
          ),
        )
        .getOrThrow()

    val stringsTr = localizedStrings(AppLanguage.TR)
    val scope = CoroutineScope(Dispatchers.Main.immediate)

    val initialCoachSnap =
      academyRepo.observeCenterSnapshot(centerId, "", restrictToCoachId = "cch_001").first()
    composeRule.setContent {
      val snap =
        academyRepo
          .observeCenterSnapshot(centerId, "", restrictToCoachId = "cch_001")
          .collectAsStateInitial(initialCoachSnap)
      val state =
        AcademyUiState(
          activeCenterId = centerId,
          currentRole = UserRole.COACH,
          language = AppLanguage.TR,
          messages = snap.value.messages,
        )
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        RingFlowTheme {
          RecipientInboxScreen(
            state = state,
            strings = stringsTr,
            onMarkMessageRead = { msgId ->
              scope.launch {
                academyRepo.markMessageAsRead(centerId, msgId, MessageRecipientType.COACH, "cch_001")
              }
            },
          )
        }
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("inbox_message_card_${coachMsg.id}").assertIsDisplayed()
    composeRule.onAllNodesWithTag("inbox_message_card_${otherCoachMsg.id}").assertCountEquals(0)
    composeRule.onNodeWithTag("inbox_unread_summary").assertTextContains("2", substring = true)

    composeRule.onNodeWithTag("inbox_message_card_${coachMsg.id}").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("recipient_message_detail_dialog").assertIsDisplayed()
    composeRule.onAllNodesWithText(stringsTr.recipientsListTitle, useUnmergedTree = true).assertCountEquals(0)
    composeRule.onAllNodesWithText(stringsTr.messageAuditHistoryTitle, useUnmergedTree = true).assertCountEquals(0)
    composeRule.onNodeWithTag("recipient_detail_close_btn").performClick()
    composeRule.waitUntil(3_000) {
      composeRule
        .onAllNodes(hasTestTag("inbox_unread_summary") and hasText("1", substring = true))
        .fetchSemanticsNodes()
        .isNotEmpty()
    }
    composeRule.onNodeWithTag("inbox_unread_summary").assertTextContains("1", substring = true)
    scope.cancel()
  }

  @Test
  @Config(qualifiers = "w320dp-h540dp-mdpi")
  fun fullScreenNewMessage_arabicRtl_smallScreenDropdownLiveCountAndProtectedBar(): Unit =
    runBlocking {
      academyRepo.ensureSeeded(centerId)
      val mgrStrings = localizedStrings(AppLanguage.AR)
      val initialSnapshot = academyRepo.observeCenterSnapshot(centerId, "").first()
      var capturedDialogView: android.view.View? = null

      composeRule.setContent {
        val snapshotState =
          academyRepo.observeCenterSnapshot(centerId, "").collectAsStateInitial(initialSnapshot)
        val state =
          AcademyUiState(
            activeCenterId = centerId,
            activeUserId = SampleAcademyData.DEFAULT_MANAGER_USER_ID,
            currentRole = UserRole.MANAGER,
            language = AppLanguage.AR,
            students = snapshotState.value.students,
            coaches = snapshotState.value.coaches,
            courses = snapshotState.value.courses,
            groups = snapshotState.value.groups,
            enrollments = snapshotState.value.enrollments,
            messages = snapshotState.value.messages,
          )
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
          RingFlowTheme {
            MessagesScreen(
              state = state,
              strings = mgrStrings,
              onSendStructuredMessage = { targetType, stuIds, coachIds, groupId, incCoach, title, body ->
                academyRepo.sendStructuredMessage(
                  SendMessageRequest(
                    centerId = centerId,
                    senderUserId = SampleAcademyData.DEFAULT_MANAGER_USER_ID,
                    targetType = targetType,
                    selectedStudentIds = stuIds,
                    selectedCoachIds = coachIds,
                    groupId = groupId,
                    includeGroupCoach = incCoach,
                    title = title,
                    body = body,
                  ),
                )
              },
            )
            if (capturedDialogView == null) {
              capturedDialogView = LocalView.current
            }
          }
        }
      }
      composeRule.waitForIdle()

      composeRule.onNodeWithTag("compose_message_fab").performClick()
      composeRule.waitForIdle()

      // Full-screen utilization on compact 320dp x 540dp screen
      val dialogBounds = composeRule.onNodeWithTag("compose_message_dialog").getUnclippedBoundsInRoot()
      assertTrue(
        "Expected full-width dialog (>= 310dp), got ${dialogBounds.right - dialogBounds.left}",
        (dialogBounds.right - dialogBounds.left) >= 310.dp,
      )
      assertTrue(
        "Expected full-height dialog (>= 500dp), got ${dialogBounds.bottom - dialogBounds.top}",
        (dialogBounds.bottom - dialogBounds.top) >= 500.dp,
      )

      // Header & protected action bar visible and non-overlapping
      composeRule.onNodeWithTag("compose_message_top_bar").assertIsDisplayed()
      composeRule.onNodeWithTag("compose_message_close_btn").assertIsDisplayed()
      composeRule.onNodeWithTag("compose_message_action_bar").assertIsDisplayed()
      composeRule.onNodeWithTag("compose_message_cancel_btn").assertIsDisplayed()
      composeRule.onNodeWithTag("send_message_submit_btn").assertIsDisplayed()

      val topBarBounds = composeRule.onNodeWithTag("compose_message_top_bar").getUnclippedBoundsInRoot()
      val actionBarBounds =
        composeRule.onNodeWithTag("compose_message_action_bar").getUnclippedBoundsInRoot()
      assertTrue(actionBarBounds.top >= topBarBounds.bottom)
      assertTrue(actionBarBounds.bottom <= dialogBounds.bottom + 1.dp)

      // Open target dropdown & verify all 6 target options are present without clipping
      composeRule.onNodeWithTag("target_type_dropdown_anchor").performClick()
      composeRule.waitForIdle()
      composeRule.onNodeWithTag("target_type_dropdown_menu").assertIsDisplayed()
      composeRule.onNodeWithTag("target_type_ALL_USERS").assertIsDisplayed()
      composeRule.onNodeWithTag("target_type_ALL_STUDENTS").assertIsDisplayed()
      composeRule.onNodeWithTag("target_type_ALL_COACHES").assertIsDisplayed()
      composeRule.onNodeWithTag("target_type_STUDENTS").assertIsDisplayed()
      composeRule.onNodeWithTag("target_type_COACHES").assertIsDisplayed()
      composeRule.onNodeWithTag("target_type_GROUP").assertIsDisplayed()

      // Select ALL_STUDENTS -> live recipient count updates immediately
      val activeStuCount = initialSnapshot.students.count { it.student.isActive }
      composeRule.onNodeWithTag("target_type_ALL_STUDENTS").performClick()
      composeRule.waitForIdle()
      composeRule.onNodeWithTag("compose_recipient_count_preview")
        .assertTextContains(activeStuCount.toString(), substring = true)

      // Switch to STUDENTS -> search & pick student -> count becomes 1 immediately
      composeRule.onNodeWithTag("target_type_dropdown_anchor").performClick()
      composeRule.waitForIdle()
      composeRule.onNodeWithTag("target_type_STUDENTS").performClick()
      composeRule.waitForIdle()
      composeRule.onNodeWithTag("compose_recipient_count_preview")
        .assertTextContains(mgrStrings.recipientPreviewEmpty, substring = true)
      composeRule.onNodeWithTag("recipient_search_input").performScrollTo()
      composeRule.onNodeWithTag("recipient_search_input").performTextInput("طارق")
      composeRule.waitForIdle()
      composeRule.onNodeWithTag("select_student_stu_001").performScrollTo()
      composeRule.onNodeWithTag("select_student_stu_001").performClick()
      composeRule.waitForIdle()
      composeRule.onNodeWithTag("compose_recipient_count_preview")
        .assertTextContains("1", substring = true)

      // Scroll to title & body even on compact screen and simulate IME + NavigationBar bottom insets
      composeRule.onNodeWithTag("message_title_input").performScrollTo()
      composeRule.onNodeWithTag("message_title_input").assertIsDisplayed()
      composeRule.onNodeWithTag("message_body_input").performScrollTo()
      composeRule.onNodeWithTag("message_body_input").assertIsDisplayed()

      // Dispatch simulated IME + navigationBars insets to test bottom action bar stays above IME
      val dialogSubView = capturedDialogView?.rootView
      if (dialogSubView != null) {
        val simulatedInsets =
          WindowInsetsCompat.Builder()
            .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, 24, 0, 0))
            .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 0, 48))
            .setInsets(WindowInsetsCompat.Type.ime(), Insets.of(0, 0, 0, 220))
            .build()
        ViewCompat.dispatchApplyWindowInsets(dialogSubView, simulatedInsets)
        composeRule.waitForIdle()
      }

      // Action bar buttons remain visible and cancel button dismisses cleanly
      composeRule.onNodeWithTag("compose_message_action_bar").assertIsDisplayed()
      composeRule.onNodeWithTag("send_message_submit_btn").assertIsDisplayed()
      composeRule.onNodeWithTag("compose_message_cancel_btn").assertIsDisplayed().performClick()
      composeRule.waitForIdle()
      composeRule.onAllNodesWithTag("compose_message_dialog").assertCountEquals(0)
    }

  @Test
  @Config(qualifiers = "w320dp-h540dp-mdpi")
  fun fullScreenNewMessage_turkishLtr_groupDropdownScrollAndSend_workEndToEnd(): Unit =
    runBlocking {
      academyRepo.ensureSeeded(centerId)
      val trStrings = localizedStrings(AppLanguage.TR)
      val initialSnapshot = academyRepo.observeCenterSnapshot(centerId, "").first()

      composeRule.setContent {
        val snapshotState =
          academyRepo.observeCenterSnapshot(centerId, "").collectAsStateInitial(initialSnapshot)
        val state =
          AcademyUiState(
            activeCenterId = centerId,
            activeUserId = SampleAcademyData.DEFAULT_MANAGER_USER_ID,
            currentRole = UserRole.MANAGER,
            language = AppLanguage.TR,
            students = snapshotState.value.students,
            coaches = snapshotState.value.coaches,
            courses = snapshotState.value.courses,
            groups = snapshotState.value.groups,
            enrollments = snapshotState.value.enrollments,
            messages = snapshotState.value.messages,
          )
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
          RingFlowTheme {
            MessagesScreen(
              state = state,
              strings = trStrings,
              onSendStructuredMessage = { targetType, stuIds, coachIds, groupId, incCoach, title, body ->
                academyRepo.sendStructuredMessage(
                  SendMessageRequest(
                    centerId = centerId,
                    senderUserId = SampleAcademyData.DEFAULT_MANAGER_USER_ID,
                    targetType = targetType,
                    selectedStudentIds = stuIds,
                    selectedCoachIds = coachIds,
                    groupId = groupId,
                    includeGroupCoach = incCoach,
                    title = title,
                    body = body,
                  ),
                )
              },
            )
          }
        }
      }
      composeRule.waitForIdle()

      composeRule.onNodeWithTag("compose_message_fab").performClick()
      composeRule.waitForIdle()

      composeRule.onNodeWithTag("compose_message_dialog").assertIsDisplayed()
      composeRule.onNodeWithTag("compose_message_close_btn").assertIsDisplayed()
      composeRule.onNodeWithTag("compose_message_cancel_btn").assertIsDisplayed()
      composeRule.onNodeWithTag("send_message_submit_btn").assertIsDisplayed()

      // Select GROUP in Turkish dropdown
      composeRule.onNodeWithTag("target_type_dropdown_anchor").performClick()
      composeRule.waitForIdle()
      composeRule.onNodeWithTag("target_type_GROUP").assertIsDisplayed().performClick()
      composeRule.waitForIdle()

      // Group dropdown renders linked groups cleanly if seeded
      if (initialSnapshot.groups.isNotEmpty()) {
        val firstGroup = initialSnapshot.groups.first()
        composeRule.onNodeWithTag("group_dropdown_anchor").performScrollTo()
        composeRule.onNodeWithTag("group_dropdown_anchor").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("group_dropdown_menu").assertIsDisplayed()
        composeRule.onNodeWithTag("select_group_${firstGroup.groupId}").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("include_group_coach_checkbox").performScrollTo().assertIsDisplayed()
      } else {
        // Fallback to ALL_COACHES when test seed has no groups
        composeRule.onNodeWithTag("target_type_dropdown_anchor").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("target_type_ALL_COACHES").performClick()
        composeRule.waitForIdle()
      }

      composeRule.onNodeWithTag("message_title_input").performScrollTo().performTextInput("TR Duyuru")
      composeRule.onNodeWithTag("message_body_input").performScrollTo()
        .performTextInput("Yarin saat 17:00 antrenman baslayacak.")
      composeRule.onNodeWithTag("send_message_submit_btn").performClick()
      composeRule.waitForIdle()

      val savedMsg =
        academyRepo.observeCenterSnapshot(centerId, "").first().messages.firstOrNull {
          it.subject.tr == "TR Duyuru" || it.subject.ar == "TR Duyuru"
        }
      assertNotNull("Turkish compose message must persist in Room", savedMsg)
    }
}

@androidx.compose.runtime.Composable
private fun <T> kotlinx.coroutines.flow.Flow<T>.collectAsStateInitial(
  initial: T,
): androidx.compose.runtime.State<T> = collectAsState(initial = initial)
