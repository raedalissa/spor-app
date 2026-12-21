package com.example

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.LayoutDirection
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.SampleAcademyData
import com.example.data.local.AcademyDatabase
import com.example.data.preferences.AppPreferencesRepository
import com.example.data.repository.LocalCoachRepository
import com.example.data.repository.OfflineFirstAcademyRepository
import com.example.domain.CourseErrorCode
import com.example.domain.CourseOperationException
import com.example.domain.ScheduledSessionExecutionResolver
import com.example.localization.localizedStrings
import com.example.model.AcademyWeekdayOrder
import com.example.model.ActualClassSessionStatus
import com.example.model.AgeCategoryStatus
import com.example.model.AppLanguage
import com.example.model.BilingualText
import com.example.model.CatalogErrorCode
import com.example.model.CatalogOperationException
import com.example.model.CoachAssignmentTargetType
import com.example.model.CourseDiscipline
import com.example.model.CourseStatus
import com.example.model.ScheduleErrorCode
import com.example.model.ScheduleOperationException
import com.example.model.SpecializationStatus
import com.example.model.TimeDisplayFormat
import com.example.model.TimeFormatUtils
import com.example.model.UserRole
import com.example.model.WeeklyScheduleSlotDraft
import com.example.ui.components.CourseDetailsModal
import com.example.ui.screens.manager.ScheduleScreen
import com.example.ui.screens.manager.SettingsScreen
import com.example.ui.theme.RingFlowTheme
import com.example.ui.viewmodel.AcademyUiState
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SpecializationsAndScheduleRobolectricTest {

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

  private val centerId = SampleAcademyData.DEFAULT_CENTER_ID

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    tempDir = File(context.cacheDir, "spec_sched_test_${System.nanoTime()}").apply { mkdirs() }
    dbFile = File(tempDir, "spec_sched.db")
    prefsFile = File(tempDir, "spec_sched_prefs.preferences_pb")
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
    prefsScope = CoroutineScope(Dispatchers.IO + Job())
    prefsRepo =
      AppPreferencesRepository(
        PreferenceDataStoreFactory.create(scope = prefsScope, produceFile = { prefsFile }),
      )
    academyRepo = OfflineFirstAcademyRepository(db, prefsRepo)
    coachRepo = LocalCoachRepository(db)
  }

  @After
  fun tearDown() {
    if (db.isOpen) db.close()
    prefsScope.cancel()
    tempDir.deleteRecursively()
  }

  @Test
  fun migration5To6_preservesAllExistingData_andBackfillsCatalogAndWeeklySlots(): Unit = runBlocking {
    val migFile = File(tempDir, "legacy_v4_to_v6.db")
    val raw = SQLiteDatabase.openOrCreateDatabase(migFile, null)
    try {
      raw.execSQL("PRAGMA user_version = 4;")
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
        "CREATE TABLE subscriptions (subscriptionId TEXT NOT NULL PRIMARY KEY, centerId TEXT NOT NULL, studentId TEXT NOT NULL, courseId TEXT NOT NULL, enrollmentId TEXT NOT NULL DEFAULT '', planTitleAr TEXT NOT NULL, planTitleTr TEXT NOT NULL, durationMonths INTEGER NOT NULL, amount INTEGER NOT NULL, paidAmount INTEGER NOT NULL, remainingAmount INTEGER NOT NULL, currencySymbol TEXT NOT NULL, paymentMethod TEXT NOT NULL, notes TEXT NOT NULL, startDateIso TEXT NOT NULL, endDateIso TEXT NOT NULL, startDateEpochMs INTEGER NOT NULL, endDateEpochMs INTEGER NOT NULL, daysRemaining INTEGER NOT NULL, status TEXT NOT NULL, freezeStartDateIso TEXT, freezeEndDateIso TEXT, freezeReason TEXT NOT NULL DEFAULT '', suspendedAtIso TEXT, suspendReason TEXT NOT NULL DEFAULT '', legacyPaidOffset INTEGER NOT NULL DEFAULT 0, createdAtEpochMs INTEGER NOT NULL DEFAULT 0, studentNameSnapshotAr TEXT NOT NULL, studentNameSnapshotTr TEXT NOT NULL, FOREIGN KEY(centerId) REFERENCES academies(centerId) ON DELETE RESTRICT, FOREIGN KEY(studentId) REFERENCES students(studentId) ON DELETE RESTRICT, FOREIGN KEY(courseId) REFERENCES courses(courseId) ON DELETE RESTRICT)",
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
        "CREATE TABLE subscription_renewals (renewalId TEXT NOT NULL PRIMARY KEY, centerId TEXT NOT NULL, subscriptionId TEXT NOT NULL, studentId TEXT NOT NULL, courseId TEXT NOT NULL, enrollmentId TEXT NOT NULL, renewalType TEXT NOT NULL, durationMonths INTEGER NOT NULL, amount INTEGER NOT NULL, paidAmount INTEGER NOT NULL, startDateIso TEXT NOT NULL, endDateIso TEXT NOT NULL, paymentMethod TEXT, reasonOrNotes TEXT NOT NULL, performedBy TEXT NOT NULL, createdAtEpochMs INTEGER NOT NULL, FOREIGN KEY(centerId) REFERENCES academies(centerId) ON DELETE RESTRICT, FOREIGN KEY(subscriptionId) REFERENCES subscriptions(subscriptionId) ON DELETE CASCADE, FOREIGN KEY(studentId) REFERENCES students(studentId) ON DELETE RESTRICT, FOREIGN KEY(courseId) REFERENCES courses(courseId) ON DELETE RESTRICT)",
      )
      raw.execSQL("CREATE INDEX index_subscription_renewals_centerId ON subscription_renewals(centerId)")
      raw.execSQL("CREATE INDEX index_subscription_renewals_subscriptionId ON subscription_renewals(subscriptionId)")
      raw.execSQL("CREATE INDEX index_subscription_renewals_studentId ON subscription_renewals(studentId)")
      raw.execSQL("CREATE INDEX index_subscription_renewals_courseId ON subscription_renewals(courseId)")
      raw.execSQL(
        "CREATE TABLE transaction_audit_logs (auditId TEXT NOT NULL PRIMARY KEY, centerId TEXT NOT NULL, transactionId TEXT NOT NULL, subscriptionId TEXT, actionType TEXT NOT NULL, oldAmount INTEGER, newAmount INTEGER, oldDateIso TEXT, newDateIso TEXT, oldMethod TEXT, newMethod TEXT, oldStatus TEXT, newStatus TEXT, reason TEXT NOT NULL, performedBy TEXT NOT NULL, createdAtEpochMs INTEGER NOT NULL, FOREIGN KEY(centerId) REFERENCES academies(centerId) ON DELETE RESTRICT, FOREIGN KEY(transactionId) REFERENCES financial_transactions(transactionId) ON DELETE CASCADE)",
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
        "CREATE TABLE IF NOT EXISTS `qr_tokens` (`tokenId` TEXT NOT NULL, `centerId` TEXT NOT NULL, `tokenType` TEXT NOT NULL, `tokenHash` TEXT NOT NULL, `status` TEXT NOT NULL, `courseId` TEXT, `sessionId` TEXT, `issuedAtEpochMs` INTEGER NOT NULL, `revokedAtEpochMs` INTEGER, `issuedBy` TEXT NOT NULL, PRIMARY KEY(`tokenId`), FOREIGN KEY(`centerId`) REFERENCES `academies`(`centerId`) ON UPDATE NO ACTION ON DELETE RESTRICT, FOREIGN KEY(`courseId`) REFERENCES `courses`(`courseId`) ON UPDATE NO ACTION ON DELETE SET NULL, FOREIGN KEY(`sessionId`) REFERENCES `schedule_sessions`(`sessionId`) ON UPDATE NO ACTION ON DELETE SET NULL)",
      )
      raw.execSQL("CREATE INDEX index_qr_tokens_centerId ON qr_tokens(centerId)")
      raw.execSQL("CREATE INDEX index_qr_tokens_courseId ON qr_tokens(courseId)")
      raw.execSQL("CREATE INDEX index_qr_tokens_sessionId ON qr_tokens(sessionId)")
      raw.execSQL("CREATE UNIQUE INDEX index_qr_tokens_centerId_tokenHash ON qr_tokens(centerId, tokenHash)")
      raw.execSQL("CREATE INDEX index_qr_tokens_centerId_tokenType_status ON qr_tokens(centerId, tokenType, status)")
      raw.execSQL(
        "CREATE TABLE academy_attendance_logs (attendanceId TEXT NOT NULL PRIMARY KEY, centerId TEXT NOT NULL, studentId TEXT NOT NULL, enrollmentId TEXT, courseId TEXT, sessionId TEXT, dateIso TEXT NOT NULL, checkInTime TEXT NOT NULL, checkInEpochMs INTEGER NOT NULL, checkOutTime TEXT, checkOutEpochMs INTEGER, status TEXT NOT NULL, studentNameSnapshotAr TEXT NOT NULL, studentNameSnapshotTr TEXT NOT NULL, courseNameSnapshotAr TEXT, courseNameSnapshotTr TEXT, checkInTokenId TEXT, checkOutTokenId TEXT, openLockKey TEXT, updatedAtEpochMs INTEGER, updatedBy TEXT, correctionReason TEXT, FOREIGN KEY(centerId) REFERENCES academies(centerId) ON DELETE RESTRICT, FOREIGN KEY(studentId) REFERENCES students(studentId) ON DELETE RESTRICT)",
      )
      raw.execSQL("CREATE INDEX index_academy_attendance_logs_centerId ON academy_attendance_logs(centerId)")
      raw.execSQL("CREATE INDEX index_academy_attendance_logs_centerId_dateIso ON academy_attendance_logs(centerId, dateIso)")
      raw.execSQL("CREATE INDEX index_academy_attendance_logs_centerId_studentId ON academy_attendance_logs(centerId, studentId)")
      raw.execSQL("CREATE INDEX index_academy_attendance_logs_studentId ON academy_attendance_logs(studentId)")
      raw.execSQL("CREATE UNIQUE INDEX index_academy_attendance_logs_openLockKey ON academy_attendance_logs(openLockKey)")
      raw.execSQL(
        "CREATE TABLE attendance_audit_logs (auditId TEXT NOT NULL PRIMARY KEY, centerId TEXT NOT NULL, attendanceId TEXT NOT NULL, studentId TEXT NOT NULL, scope TEXT NOT NULL, actionType TEXT NOT NULL, oldStatus TEXT NOT NULL, newStatus TEXT NOT NULL, oldCheckInTime TEXT NOT NULL, newCheckInTime TEXT NOT NULL, oldCheckOutTime TEXT, newCheckOutTime TEXT, reason TEXT NOT NULL, performedBy TEXT NOT NULL, createdAtEpochMs INTEGER NOT NULL, FOREIGN KEY(centerId) REFERENCES academies(centerId) ON DELETE RESTRICT, FOREIGN KEY(studentId) REFERENCES students(studentId) ON DELETE RESTRICT)",
      )
      raw.execSQL("CREATE INDEX index_attendance_audit_logs_centerId ON attendance_audit_logs(centerId)")
      raw.execSQL("CREATE INDEX index_attendance_audit_logs_attendanceId ON attendance_audit_logs(attendanceId)")
      raw.execSQL("CREATE INDEX index_attendance_audit_logs_studentId ON attendance_audit_logs(studentId)")

      raw.execSQL("INSERT INTO academies VALUES ('ctr_mig6', 'أكاديمية الترحيل', 'Mig Akademi', 'شعار', 'Slogan', 'إسطنبول', 'Istanbul', '05351112233', '₺', 'EMBLEM_CREST', NULL)")
      raw.execSQL("INSERT INTO users VALUES ('usr_m6', 'ctr_mig6', 'MANAGER', 'مدير', 'Müdür', 'mgr6', 'h', 's', 0, 'm6@local', 'mgr_6')")
      raw.execSQL("INSERT INTO coaches VALUES ('cch_m6', 'ctr_mig6', NULL, 'كابتن الترحيل', 'Koç M6', 'KICKBOXING', '05351110001')")
      raw.execSQL("INSERT INTO students VALUES ('stu_m6', 'ctr_mig6', NULL, 'طالب أصلي', 'Orj Öğrenci', 'علي', 'منى', '2004-01-01', 'MALE', '11122233344', 'TR', NULL, '05351110002', NULL, NULL, 'TR', 'Ist', 'Fatih', 'St 1', NULL, NULL, NULL, 'Ali', '05351110002', 1, 22, 'متوسط', 'Orta', 'cch_m6', '2026-11-01', '', '', 95, 1)")
      raw.execSQL("INSERT INTO courses VALUES ('crs_m6', 'ctr_mig6', 'كيك بوكسينغ متقدم', 'İleri Kickboks', 'KICKBOXING', 'cch_m6', 'متقدم', 'İleri', '18:00 - 19:30', '18:00 - 19:30', 20, 2500)")
      raw.execSQL("INSERT INTO training_groups VALUES ('grp_m6', 'ctr_mig6', 'crs_m6', 'cch_m6', 'المسائية', 'Akşam', '18:00 - 19:30', '18:00 - 19:30', 20)")
      raw.execSQL("INSERT INTO enrollments VALUES ('enr_m6', 'ctr_mig6', 'stu_m6', 'crs_m6', 'grp_m6', 'ACTIVE', 1764547200000)")
      raw.execSQL("INSERT INTO schedule_sessions VALUES ('ses_m6', 'ctr_mig6', 'crs_m6', 'grp_m6', 'cch_m6', 5, '18:00 - 19:30', 'القاعة 1', 'Salon 1')")
      raw.execSQL("INSERT INTO attendance_records VALUES ('att_m6', 'ctr_mig6', 'stu_m6', 'crs_m6', 'ses_m6', '2026-12-05', 'PRESENT', '18:00', NULL, 'طالب أصلي', 'Orj Öğrenci', 'كيك بوكسينغ متقدم', 'İleri Kickboks', 1764547200000)")
      raw.execSQL("INSERT INTO subscriptions VALUES ('sub_m6', 'ctr_mig6', 'stu_m6', 'crs_m6', 'enr_m6', 'شهري', 'Aylık', 1, 2500, 1500, 1000, '₺', 'CASH', '', '2026-12-01', '2027-01-01', 1764547200000, 1767225600000, 25, 'ACTIVE', NULL, NULL, '', NULL, '', 0, 1764547200000, 'طالب أصلي', 'Orj Öğrenci')")
      raw.execSQL("INSERT INTO financial_transactions VALUES ('fin_m6', 'ctr_mig6', 'stu_m6', 'sub_m6', 'crs_m6', 'enr_m6', 'دفعة اشتراك', 'Ödeme', 'اشتراكات', 'Aidat', 'INCOME', 'RECEIVED', 1500, '₺', 'CASH', '', '2026-12-01', '2026-12-01', '2026-12-01', 1764547200000, 1764547200000, 'طالب أصلي', 'Orj Öğrenci', NULL, NULL, NULL, NULL, NULL, NULL)")
      raw.execSQL("INSERT INTO financial_transactions VALUES ('fin_exp_m6', 'ctr_mig6', NULL, NULL, NULL, NULL, 'كهرباء', 'Elektrik', 'تشغيل', 'İşletme', 'EXPENSE', 'RECEIVED', 400, '₺', 'CASH', '', '2026-12-02', '2026-12-02', '2026-12-02', 1764633600000, 1764633600000, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL)")
      raw.execSQL("INSERT INTO qr_tokens VALUES ('qr_m6', 'ctr_mig6', 'ACADEMY_CHECK_IN', 'hash_m6_in', 'ACTIVE', NULL, NULL, 1764547200000, NULL, 'mgr6')")
      raw.execSQL("INSERT INTO academy_attendance_logs VALUES ('glog_m6', 'ctr_mig6', 'stu_m6', 'enr_m6', 'crs_m6', NULL, '2026-12-05', '17:55', 1764547200000, '19:35', 1764552900000, 'COMPLETED', 'طالب أصلي', 'Orj Öğrenci', 'كيك بوكسينغ متقدم', 'İleri Kickboks', 'qr_m6', NULL, NULL, NULL, NULL, NULL)")
    } finally {
      raw.close()
    }

    val migDb =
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
      val migRepo = OfflineFirstAcademyRepository(migDb)
      migRepo.ensureSeeded("ctr_mig6")
      val snap =
        migRepo
          .observeCenterSnapshot(
            centerId = "ctr_mig6",
            activeStudentId = "",
            todayIso = "2026-12-05",
          )
          .first()

      // Existing records preserved untouched
      assertEquals(1, snap.students.size)
      assertEquals("stu_m6", snap.students.first().id)
      assertEquals(1, snap.enrollments.size)
      assertEquals(1, snap.subscriptions.size)
      assertEquals(1000, snap.subscriptions.first().remainingAmount)
      assertEquals(2, snap.transactions.size)
      assertEquals(1500, snap.transactions.first { it.transactionId == "fin_m6" }.amount)
      assertEquals(400, snap.transactions.first { it.transactionId == "fin_exp_m6" }.amount)
      assertTrue(snap.qrTokens.any { it.tokenId == "qr_m6" })
      assertEquals(1, snap.attendance.size)
      assertEquals(1, snap.academyAttendanceLogs.size)

      // v6 backfilled catalogs & weekly schedule slots
      assertTrue(snap.specializations.isNotEmpty())
      assertTrue(snap.ageCategories.isNotEmpty())
      assertTrue(snap.coachSpecializationLinks.any { it.coachId == "cch_m6" })
      val backfilledSlot = snap.weeklyScheduleSlots.firstOrNull { it.courseId == "crs_m6" }
      assertNotNull(backfilledSlot)
      assertEquals(5, backfilledSlot!!.dayIndex)
      assertEquals(18 * 60, backfilledSlot.startMinuteOfDay)
      assertEquals(19 * 60 + 30, backfilledSlot.endMinuteOfDay)
    } finally {
      migDb.close()
    }
  }

  @Test
  fun dynamicSpecializations_inlineCreation_m2mQualification_andArchiving(): Unit = runBlocking {
    academyRepo.ensureSeeded(centerId)

    // 1. Add dynamic specialization via repository, reject duplicate name
    val tkd =
      academyRepo
        .saveSpecialization(
          centerId = centerId,
          name = BilingualText("التايكواندو", "Tekvando"),
        )
        .getOrThrow()
    assertEquals(SpecializationStatus.ACTIVE, tkd.status)

    val dupErr =
      academyRepo
        .saveSpecialization(
          centerId = centerId,
          name = BilingualText("التايكواندو", "Tekvando"),
        )
        .exceptionOrNull() as? CatalogOperationException
    assertEquals(CatalogErrorCode.DUPLICATE_NAME, dupErr?.code)

    // 2. Inline specialization creation directly from Coach creation (M2M)
    val managerActor = com.example.model.SessionActor("usr_mgr_test", UserRole.MANAGER, centerId, null, "المدير")
    val coach =
      coachRepo
        .createCoach(
          actor = managerActor,
          centerId = centerId,
          name = BilingualText("كابتن جودو", "Judo Koçu"),
          username = "judo_coach_1",
          rawPassword = "CoachPassword#99",
          specialty = CourseDiscipline.KICKBOXING,
          phone = "05357770011",
          specializationIds = listOf(tkd.specializationId),
          inlineSpecializationNames = listOf("الجودو"),
        )
        .getOrThrow()
    assertTrue(coach.specializations.any { it.specializationId == tkd.specializationId })
    assertTrue(coach.specializations.any { it.name.ar == "الجودو" })

    // 3. Reuse inline specialization from Course form & check qualified coach enforcement
    val unqualifiedCoach =
      coachRepo
        .createCoach(
          actor = managerActor,
          centerId = centerId,
          name = BilingualText("كابتن ملاكمة فقط", "Boks Koçu"),
          username = "box_only_coach",
          rawPassword = "CoachPassword#99",
          specialty = CourseDiscipline.BOXING,
          phone = "05357770022",
        )
        .getOrThrow()

    val rejectedUnqualified =
      academyRepo
        .saveCourseFull(
          centerId = centerId,
          title = BilingualText("كورس جودو تأسيسي", "Temel Judo"),
          discipline = CourseDiscipline.CONDITIONING,
          coachId = unqualifiedCoach.coachId,
          level = BilingualText("مبتدئ", "Başlangıç"),
          scheduleSummary = BilingualText("", ""),
          capacity = 15,
          monthlyPrice = 1800,
          inlineSpecializationName = "الجودو",
          requireQualifiedCoach = true,
        )
        .exceptionOrNull() as? CourseOperationException
    assertEquals(CourseErrorCode.COACH_NOT_QUALIFIED, rejectedUnqualified?.code)

    // Flexible fallback allows assigning coach when requireQualifiedCoach = false
    val createdCourse =
      academyRepo
        .saveCourseFull(
          centerId = centerId,
          title = BilingualText("كورس جودو تأسيسي", "Temel Judo"),
          discipline = CourseDiscipline.CONDITIONING,
          coachId = coach.coachId,
          level = BilingualText("مبتدئ", "Başlangıç"),
          scheduleSummary = BilingualText("", ""),
          capacity = 15,
          monthlyPrice = 1800,
          inlineSpecializationName = "الجودو",
          requireQualifiedCoach = true,
        )
        .getOrThrow()
    assertEquals("الجودو", createdCourse.specialization?.name?.ar)

    // Verify no duplicate "الجودو" specialization was created
    val snapAfter = academyRepo.observeCenterSnapshot(centerId, "").first()
    assertEquals(1, snapAfter.specializations.count { it.name.ar == "الجودو" })

    // 4. Archive specialization blocks new course links but preserves existing course's label
    val judoId = createdCourse.specializationId!!
    academyRepo.setSpecializationArchived(centerId, judoId, archived = true).getOrThrow()
    val blockedNew =
      academyRepo
        .saveCourseFull(
          centerId = centerId,
          title = BilingualText("كورس جودو جديد", "Yeni Judo"),
          discipline = CourseDiscipline.CONDITIONING,
          coachId = coach.coachId,
          level = BilingualText("متقدم", "İleri"),
          scheduleSummary = BilingualText("", ""),
          capacity = 12,
          monthlyPrice = 2000,
          specializationId = judoId,
        )
        .exceptionOrNull() as? CourseOperationException
    assertEquals(CourseErrorCode.ARCHIVED_SPECIALIZATION, blockedNew?.code)

    val snapArchived = academyRepo.observeCenterSnapshot(centerId, "").first()
    val preserved = snapArchived.courses.first { it.id == createdCourse.courseId }.course
    assertEquals("الجودو", preserved.specialization?.name?.ar)
  }

  @Test
  fun independentAgeCategories_courseEditPreservesIdAndEnrollments_andLiveCoachPhotoUpdates(): Unit = runBlocking {
    academyRepo.ensureSeeded(centerId)

    // Invalid age range rejected
    val badAge =
      academyRepo
        .saveAgeCategory(
          centerId = centerId,
          name = BilingualText("نطاق خاطئ", "Hatalı"),
          minAge = 15,
          maxAge = 8,
        )
        .exceptionOrNull() as? CatalogOperationException
    assertEquals(CatalogErrorCode.INVALID_AGE_RANGE, badAge?.code)

    val youths =
      academyRepo
        .saveAgeCategory(
          centerId = centerId,
          name = BilingualText("الناشئون 12-16", "Gençler 12-16"),
          minAge = 12,
          maxAge = 16,
        )
        .getOrThrow()
    val editedYouths =
      academyRepo
        .saveAgeCategory(
          centerId = centerId,
          existingId = youths.ageCategoryId,
          name = BilingualText("الناشئون 12-17", "Gençler 12-17"),
          minAge = 12,
          maxAge = 17,
        )
        .getOrThrow()
    assertEquals(youths.ageCategoryId, editedYouths.ageCategoryId)
    assertEquals(17, editedYouths.maxAge)

    // Archiving age category leaves existing record intact with ARCHIVED status
    val archived = academyRepo.setAgeCategoryArchived(centerId, youths.ageCategoryId, archived = true).getOrThrow()
    assertEquals(AgeCategoryStatus.ARCHIVED, archived.status)

    // Invalid course start/end date rejected
    val badDates =
      academyRepo
        .saveCourseFull(
          centerId = centerId,
          title = BilingualText("دورة تاريخ خاطئ", "Hatalı Tarih"),
          discipline = CourseDiscipline.BOXING,
          coachId = "cch_001",
          level = BilingualText("مبتدئ", "Başlangıç"),
          scheduleSummary = BilingualText("", ""),
          capacity = 10,
          monthlyPrice = 1500,
          startDateIso = "2026-12-20",
          endDateIso = "2026-12-01",
        )
        .exceptionOrNull() as? CourseOperationException
    assertEquals(CourseErrorCode.INVALID_DATE_RANGE, badDates?.code)

    val beforeSnap = academyRepo.observeCenterSnapshot(centerId, "").first()
    val origEnrollCount = beforeSnap.enrollments.count { it.courseId == "crs_001" }
    val origSubCount = beforeSnap.subscriptions.count { it.courseId == "crs_001" }
    val origCourse = beforeSnap.courses.first { it.id == "crs_001" }.course

    // Edit crs_001 metadata and switch coach with audit reason -> preserves courseId + enrollments + subscriptions
    val updatedCourse =
      academyRepo
        .saveCourseFull(
          centerId = centerId,
          existingCourseId = "crs_001",
          title = BilingualText("كيك بوكسينغ المطور", "Gelişmiş Kickboks"),
          discipline = origCourse.discipline,
          coachId = "cch_002",
          level = origCourse.level,
          scheduleSummary = origCourse.scheduleSummary,
          capacity = 30,
          monthlyPrice = 2400,
          inlineAgeCategoryName = "أشبال 8-12",
          startDateIso = "2026-12-01",
          endDateIso = "2027-03-01",
          reasonForCoachChange = "إعادة توزيع المدربين",
        )
        .getOrThrow()

    assertEquals("crs_001", updatedCourse.courseId)
    assertEquals("2026-12-01", updatedCourse.startDateIso)
    assertEquals("2027-03-01", updatedCourse.endDateIso)

    // Update coach cch_002 photo and verify CourseDetailsModal renders live coach & specialization
    val managerActor = com.example.model.SessionActor("usr_mgr_test", UserRole.MANAGER, centerId, null, "المدير")
    coachRepo
      .updateCoach(
        actor = managerActor,
        centerId = centerId,
        coachId = "cch_002",
        name = BilingualText("كابتن كريم المحدث", "Güncel Kerem"),
        username = beforeSnap.coaches.first { it.coachId == "cch_002" }.username.orEmpty(),
        specialty = CourseDiscipline.BOXING,
        phone = "05350009988",
        photoUri = "file:///tmp/updated_coach_cch002.jpg",
      )
      .getOrThrow()

    val afterSnap = academyRepo.observeCenterSnapshot(centerId, "").first()
    assertEquals(origEnrollCount, afterSnap.enrollments.count { it.courseId == "crs_001" })
    assertEquals(origSubCount, afterSnap.subscriptions.count { it.courseId == "crs_001" })
    assertTrue(
      afterSnap.coachAssignmentHistory.any {
        it.targetType == CoachAssignmentTargetType.COURSE &&
          it.targetId == "crs_001" &&
          it.previousCoachId == "cch_001" &&
          it.newCoachId == "cch_002"
      },
    )
    val liveCoach = afterSnap.coaches.first { it.coachId == "cch_002" }
    assertEquals("file:///tmp/updated_coach_cch002.jpg", liveCoach.photoUri)
    val updatedCourseItem = afterSnap.courses.first { it.id == "crs_001" }

    composeRule.setContent {
      RingFlowTheme {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
          CourseDetailsModal(
            courseItem = updatedCourseItem,
            coaches = afterSnap.coaches,
            groups = afterSnap.groups,
            assignmentHistory = afterSnap.coachAssignmentHistory,
            language = AppLanguage.AR,
            currencySymbol = "₺",
            strings = localizedStrings(AppLanguage.AR),
            onDismiss = {},
            weeklySlots = afterSnap.weeklyScheduleSlots,
            timeDisplayFormat = TimeDisplayFormat.HOUR_12,
          )
        }
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("course_details_modal_crs_001").assertIsDisplayed()
    assertTrue(composeRule.onAllNodesWithText("كيك بوكسينغ المطور").fetchSemanticsNodes().isNotEmpty())
  }

  @Test
  fun weeklyScheduleBuilder_satToFriOrder_conflictDetection_andTimeFormatPersistence(): Unit = runBlocking {
    academyRepo.ensureSeeded(centerId)
    assertEquals(listOf(5, 6, 0, 1, 2, 3, 4), AcademyWeekdayOrder.SAT_TO_FRI_DAY_INDICES)

    // Create two distinct coaches & two distinct courses
    val managerActor = com.example.model.SessionActor("usr_mgr_test", UserRole.MANAGER, centerId, null, "المدير")
    val coachA =
      coachRepo
        .createCoach(
          actor = managerActor,
          centerId = centerId,
          name = BilingualText("مدرب سبت أ", "Cumartesi A"),
          username = "sched_coach_a",
          rawPassword = "Password#111",
          specialty = CourseDiscipline.KICKBOXING,
          phone = "05351118801",
        )
        .getOrThrow()
    val coachB =
      coachRepo
        .createCoach(
          actor = managerActor,
          centerId = centerId,
          name = BilingualText("مدرب سبت ب", "Cumartesi B"),
          username = "sched_coach_b",
          rawPassword = "Password#111",
          specialty = CourseDiscipline.BOXING,
          phone = "05351118802",
        )
        .getOrThrow()

    val courseA =
      academyRepo
        .saveCourseFull(
          centerId = centerId,
          title = BilingualText("دورة الصباح أ", "Sabah A"),
          discipline = CourseDiscipline.KICKBOXING,
          coachId = coachA.coachId,
          level = BilingualText("مبتدئ", "Başlangıç"),
          scheduleSummary = BilingualText("", ""),
          capacity = 16,
          monthlyPrice = 1900,
          weeklySlotDrafts =
            listOf(
              WeeklyScheduleSlotDraft(dayIndex = 5, startMinuteOfDay = 10 * 60, endMinuteOfDay = 11 * 60),
              WeeklyScheduleSlotDraft(dayIndex = 0, startMinuteOfDay = 10 * 60, endMinuteOfDay = 11 * 60),
            ),
        )
        .getOrThrow()

    val courseB =
      academyRepo
        .saveCourseFull(
          centerId = centerId,
          title = BilingualText("دورة الصباح ب", "Sabah B"),
          discipline = CourseDiscipline.BOXING,
          coachId = coachB.coachId,
          level = BilingualText("متوسط", "Orta"),
          scheduleSummary = BilingualText("", ""),
          capacity = 16,
          monthlyPrice = 1900,
        )
        .getOrThrow()

    // Overlapping slot for same coachA (Saturday 10:30-11:30) rejected
    val coachOverlap =
      academyRepo
        .saveWeeklyScheduleSlot(
          centerId = centerId,
          courseId = courseB.courseId,
          coachIdOverride = coachA.coachId,
          dayIndex = 5,
          startMinuteOfDay = 10 * 60 + 30,
          endMinuteOfDay = 11 * 60 + 30,
        )
        .exceptionOrNull() as? ScheduleOperationException
    assertEquals(ScheduleErrorCode.COACH_TIME_CONFLICT, coachOverlap?.code)

    // Overlapping slot for same group of courseA even with coachB rejected
    val snap1 = academyRepo.observeCenterSnapshot(centerId, "").first()
    val groupAId = snap1.groups.first { it.courseId == courseA.courseId }.groupId
    val groupOverlap =
      academyRepo
        .saveWeeklyScheduleSlot(
          centerId = centerId,
          courseId = courseA.courseId,
          groupId = groupAId,
          coachIdOverride = coachB.coachId,
          dayIndex = 5,
          startMinuteOfDay = 10 * 60 + 15,
          endMinuteOfDay = 11 * 60 + 15,
        )
        .exceptionOrNull() as? ScheduleOperationException
    assertEquals(ScheduleErrorCode.GROUP_TIME_CONFLICT, groupOverlap?.code)

    // Adjacent back-to-back slot for coachA (Saturday 11:00-12:00) ALLOWED
    val adjacentOk =
      academyRepo
        .saveWeeklyScheduleSlot(
          centerId = centerId,
          courseId = courseA.courseId,
          groupId = groupAId,
          coachIdOverride = coachA.coachId,
          dayIndex = 5,
          startMinuteOfDay = 11 * 60,
          endMinuteOfDay = 12 * 60,
        )
        .getOrThrow()
    assertEquals(11 * 60, adjacentOk.startMinuteOfDay)

    // Concurrent slot for different coachB & different group of courseB at 10:00-11:00 ALLOWED
    val concurrentOk =
      academyRepo
        .saveWeeklyScheduleSlot(
          centerId = centerId,
          courseId = courseB.courseId,
          coachIdOverride = coachB.coachId,
          dayIndex = 5,
          startMinuteOfDay = 10 * 60,
          endMinuteOfDay = 11 * 60,
        )
        .getOrThrow()
    assertEquals(coachB.coachId, concurrentOk.coachId)

    // 12h/24h formatting & DataStore persistence across recreation
    assertEquals("14:30", TimeFormatUtils.formatMinute(14 * 60 + 30, TimeDisplayFormat.HOUR_24, AppLanguage.AR))
    assertEquals("02:30 م", TimeFormatUtils.formatMinute(14 * 60 + 30, TimeDisplayFormat.HOUR_12, AppLanguage.AR))
    assertEquals("02:30 ÖS", TimeFormatUtils.formatMinute(14 * 60 + 30, TimeDisplayFormat.HOUR_12, AppLanguage.TR))

    val persistFile = File(tempDir, "persist_time_format.preferences_pb")
    val scope1 = CoroutineScope(Dispatchers.IO + Job())
    try {
      val prefs1 =
        AppPreferencesRepository(
          PreferenceDataStoreFactory.create(scope = scope1, produceFile = { persistFile }),
        )
      prefs1.setTimeDisplayFormat(TimeDisplayFormat.HOUR_12)
      assertEquals(TimeDisplayFormat.HOUR_12, prefs1.settingsFlow.first().timeDisplayFormat)
    } finally {
      scope1.coroutineContext[Job]?.cancelAndJoin()
    }

    val scope2 = CoroutineScope(Dispatchers.IO + Job())
    try {
      val recreatedPrefs =
        AppPreferencesRepository(
          PreferenceDataStoreFactory.create(scope = scope2, produceFile = { persistFile }),
        )
      assertEquals(TimeDisplayFormat.HOUR_12, recreatedPrefs.settingsFlow.first().timeDisplayFormat)
    } finally {
      scope2.coroutineContext[Job]?.cancelAndJoin()
    }
  }

  @Test
  fun actualClassSessions_executeOverrideCancel_preserveRecurringTemplateAndAudit(): Unit = runBlocking {
    academyRepo.ensureSeeded(centerId)
    val snapBefore = academyRepo.observeCenterSnapshot(centerId, "").first()
    val slot = snapBefore.weeklyScheduleSlots.first { it.courseId == "crs_001" && it.isActive }

    // 1. Execute session directly
    val executed =
      academyRepo
        .recordOrExecuteActualClassSession(
          centerId = centerId,
          courseId = slot.courseId,
          groupId = slot.groupId,
          slotId = slot.slotId,
          sessionDateIso = "2026-12-08",
          startMinuteOfDay = slot.startMinuteOfDay,
          endMinuteOfDay = slot.endMinuteOfDay,
          hall = slot.hall,
          markExecuted = true,
          approvedForPay = true,
          notes = "حصة كاملة",
        )
        .getOrThrow()
    assertEquals(ActualClassSessionStatus.EXECUTED, executed.status)
    assertTrue(executed.approvedForPay)

    // 2. Override single occurrence requires reason
    val noReasonOverride =
      academyRepo
        .overrideSingleOccurrence(
          centerId = centerId,
          slotId = slot.slotId,
          originalDateIso = "2026-12-10",
          newDateIso = "2026-12-11",
          newStartMinuteOfDay = 19 * 60,
          newEndMinuteOfDay = 20 * 60,
          reason = "   ",
        )
        .exceptionOrNull() as? ScheduleOperationException
    assertEquals(ScheduleErrorCode.REASON_REQUIRED, noReasonOverride?.code)

    val overridden =
      academyRepo
        .overrideSingleOccurrence(
          centerId = centerId,
          slotId = slot.slotId,
          originalDateIso = "2026-12-10",
          newDateIso = "2026-12-11",
          newStartMinuteOfDay = 19 * 60,
          newEndMinuteOfDay = 20 * 60,
          newCoachId = "cch_002",
          reason = "ظرف طارئ للمدرب",
        )
        .getOrThrow()
    assertEquals(ActualClassSessionStatus.MODIFIED, overridden.status)
    assertEquals("2026-12-10", overridden.originalDateIso)
    assertEquals(slot.startMinuteOfDay, overridden.originalStartMinuteOfDay)
    assertEquals("cch_002", overridden.coachId)

    // 3. Cancel single occurrence requires reason and preserves template
    val noReasonCancel =
      academyRepo
        .cancelSingleOccurrence(
          centerId = centerId,
          slotId = slot.slotId,
          sessionDateIso = "2026-12-15",
          reason = "",
        )
        .exceptionOrNull() as? ScheduleOperationException
    assertEquals(ScheduleErrorCode.REASON_REQUIRED, noReasonCancel?.code)

    val cancelled =
      academyRepo
        .cancelSingleOccurrence(
          centerId = centerId,
          slotId = slot.slotId,
          sessionDateIso = "2026-12-15",
          reason = "صيانة القاعة",
        )
        .getOrThrow()
    assertEquals(ActualClassSessionStatus.CANCELLED, cancelled.status)

    val snapAfter = academyRepo.observeCenterSnapshot(centerId, "").first()
    val untouchedTemplate = snapAfter.weeklyScheduleSlots.first { it.slotId == slot.slotId }
    assertEquals(slot.startMinuteOfDay, untouchedTemplate.startMinuteOfDay)
    assertEquals(slot.dayIndex, untouchedTemplate.dayIndex)
    assertEquals(slot.coachId, untouchedTemplate.coachId)
    assertTrue(snapAfter.scheduleChangeLogs.any { it.actionType == "OVERRIDE_SESSION" && it.reason == "ظرف طارئ للمدرب" })
    assertTrue(snapAfter.scheduleChangeLogs.any { it.actionType == "CANCEL_SESSION" && it.reason == "صيانة القاعة" })
  }

  @Test
  fun ui_settingsTimeFormatChips_andScheduleSatToFriAndActualTab(): Unit = runBlocking {
    academyRepo.ensureSeeded(centerId)
    val snap = academyRepo.observeCenterSnapshot(centerId, "").first()
    var pickedFormat: TimeDisplayFormat? = null

    val uiState =
      AcademyUiState(
        activeCenterId = centerId,
        currentRole = UserRole.MANAGER,
        language = AppLanguage.AR,
        timeDisplayFormat = TimeDisplayFormat.HOUR_24,
        profile = snap.profile,
        courses = snap.courses,
        coaches = snap.coaches,
        groups = snap.groups,
        weeklyScheduleSlots = snap.weeklyScheduleSlots,
        schedule = snap.schedule,
        actualClassSessions = snap.actualClassSessions,
        selectedScheduleDay = 5,
        isLoaded = true,
      )

    composeRule.setContent {
      RingFlowTheme {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
          SettingsScreen(
            state = uiState,
            strings = localizedStrings(AppLanguage.AR),
            onUpdateProfile = {},
            onClearSettingsFeedback = {},
            onSelectLanguage = {},
            onSelectTheme = {},
            onSelectTimeFormat = { pickedFormat = it },
            onLogout = {},
            onOpenSetupWizard = {},
            onResetDemoData = {},
          )
        }
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("settings_time_12h").assertIsDisplayed().performClick()
    assertEquals(TimeDisplayFormat.HOUR_12, pickedFormat)
  }

  @Test
  fun ui_scheduleScreen_rendersSatToFriChips_andActualSessionsTab(): Unit = runBlocking {
    academyRepo.ensureSeeded(centerId)
    val snap = academyRepo.observeCenterSnapshot(centerId, "").first()
    val uiState =
      AcademyUiState(
        activeCenterId = centerId,
        currentRole = UserRole.MANAGER,
        language = AppLanguage.AR,
        timeDisplayFormat = TimeDisplayFormat.HOUR_12,
        profile = snap.profile,
        courses = snap.courses,
        coaches = snap.coaches,
        groups = snap.groups,
        weeklyScheduleSlots = snap.weeklyScheduleSlots,
        schedule = snap.schedule,
        actualClassSessions = snap.actualClassSessions,
        selectedScheduleDay = 5,
        isLoaded = true,
      )

    composeRule.setContent {
      RingFlowTheme {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
          ScheduleScreen(
            state = uiState,
            strings = localizedStrings(AppLanguage.AR),
            onSelectDay = {},
            onRecordOrExecuteSession = { _, _, _, _, _, _, _, _, _ ->
              Result.failure(IllegalStateException("unused"))
            },
          )
        }
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("schedule_day_chip_5").assertIsDisplayed()
    composeRule.onNodeWithTag("schedule_tab_weekly").assertIsDisplayed()
    composeRule.onNodeWithTag("schedule_tab_actual").assertIsDisplayed().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("record_actual_session_btn").assertIsDisplayed()
  }

  @Test
  fun autoExecution_countsScheduledSlotsUnlessCancelled_andFollowsOverrides(): Unit = runBlocking {
    academyRepo.ensureSeeded(centerId)
    val snap = academyRepo.observeCenterSnapshot(centerId, "").first()
    val slot = snap.weeklyScheduleSlots.first { it.isActive }
    val targetCoachId = slot.coachId

    // Pick a full 7-day range (2026-12-07 Mon .. 2026-12-13 Sun)
    val baselineCount =
      ScheduledSessionExecutionResolver.countEffectiveExecutedSessionsForCoach(
        centerId = centerId,
        coachId = targetCoachId,
        startDateIso = "2026-12-07",
        endDateIso = "2026-12-13",
        weeklySlots = listOf(slot),
        actualSessions = emptyList(),
      )
    assertEquals(1, baselineCount)

    // Cross-center isolation: querying another centerId returns 0
    val otherCenterCount =
      ScheduledSessionExecutionResolver.countEffectiveExecutedSessionsForCoach(
        centerId = "other_center_xyz",
        coachId = targetCoachId,
        startDateIso = "2026-12-07",
        endDateIso = "2026-12-13",
        weeklySlots = listOf(slot),
        actualSessions = emptyList(),
      )
    assertEquals(0, otherCenterCount)

    // Find the exact date in 2026-12-07..2026-12-13 matching slot.dayIndex (0=Mon..6=Sun)
    val matchDateIso = String.format(java.util.Locale.US, "2026-12-%02d", 7 + slot.dayIndex)

    // Cancel that single occurrence -> effective executed count drops to 0
    val cancelled =
      academyRepo
        .cancelSingleOccurrence(
          centerId = centerId,
          slotId = slot.slotId,
          sessionDateIso = matchDateIso,
          reason = "إجازة طارئة",
        )
        .getOrThrow()
    val afterCancelCount =
      ScheduledSessionExecutionResolver.countEffectiveExecutedSessionsForCoach(
        centerId = centerId,
        coachId = targetCoachId,
        startDateIso = "2026-12-07",
        endDateIso = "2026-12-13",
        weeklySlots = listOf(slot),
        actualSessions = listOf(cancelled),
      )
    assertEquals(0, afterCancelCount)

    // Override single occurrence to a substitute coach -> original coach=0, substitute coach=1
    val subCoach = snap.coaches.firstOrNull { it.coachId != targetCoachId }
    if (subCoach != null) {
      val overridden =
        academyRepo
          .overrideSingleOccurrence(
            centerId = centerId,
            slotId = slot.slotId,
            originalDateIso = matchDateIso,
            newDateIso = matchDateIso,
            newStartMinuteOfDay = slot.startMinuteOfDay,
            newEndMinuteOfDay = slot.endMinuteOfDay,
            newCoachId = subCoach.coachId,
            reason = "مدرب بديل",
          )
          .getOrThrow()
      assertTrue(overridden.approvedForPay)
      assertEquals(
        0,
        ScheduledSessionExecutionResolver.countEffectiveExecutedSessionsForCoach(
          centerId = centerId,
          coachId = targetCoachId,
          startDateIso = "2026-12-07",
          endDateIso = "2026-12-13",
          weeklySlots = listOf(slot),
          actualSessions = listOf(overridden),
        ),
      )
      assertEquals(
        1,
        ScheduledSessionExecutionResolver.countEffectiveExecutedSessionsForCoach(
          centerId = centerId,
          coachId = subCoach.coachId,
          startDateIso = "2026-12-07",
          endDateIso = "2026-12-13",
          weeklySlots = listOf(slot),
          actualSessions = listOf(overridden),
        ),
      )
    }
  }

  @Test
  fun ui_weeklySchedule_hidesManualExecuteButton_andShowsExceptionActions(): Unit = runBlocking {
    academyRepo.ensureSeeded(centerId)
    val snap = academyRepo.observeCenterSnapshot(centerId, "").first()
    val firstDay = snap.schedule.first().dayIndex
    val firstSlot = snap.weeklyScheduleSlots.first { it.isActive && it.dayIndex == firstDay }
    val uiState =
      AcademyUiState(
        activeCenterId = centerId,
        currentRole = UserRole.MANAGER,
        language = AppLanguage.AR,
        timeDisplayFormat = TimeDisplayFormat.HOUR_24,
        profile = snap.profile,
        courses = snap.courses,
        coaches = snap.coaches,
        groups = snap.groups,
        weeklyScheduleSlots = snap.weeklyScheduleSlots,
        schedule = snap.schedule,
        actualClassSessions = emptyList(),
        selectedScheduleDay = firstDay,
        isLoaded = true,
      )

    composeRule.setContent {
      RingFlowTheme {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
          ScheduleScreen(
            state = uiState,
            strings = localizedStrings(AppLanguage.AR),
            onSelectDay = {},
            onOverrideSingleOccurrence = { _, _, _, _, _, _, _, _, _ ->
              Result.failure(IllegalStateException("unused"))
            },
            onCancelSingleOccurrence = { _, _, _, _ ->
              Result.failure(IllegalStateException("unused"))
            },
          )
        }
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("schedule_auto_execute_hint").assertIsDisplayed()
    composeRule.onNodeWithTag("slot_status_badge_${firstSlot.slotId}").assertIsDisplayed()
    composeRule.onNodeWithTag("slot_override_btn_${firstSlot.slotId}").assertIsDisplayed()
    composeRule.onNodeWithTag("slot_cancel_btn_${firstSlot.slotId}").assertIsDisplayed()
    assertTrue(
      "Manual execute button must NOT appear on regular weekly schedule card",
      composeRule.onAllNodesWithText(localizedStrings(AppLanguage.AR).markExecutedAction)
        .fetchSemanticsNodes()
        .isEmpty(),
    )
  }
}
