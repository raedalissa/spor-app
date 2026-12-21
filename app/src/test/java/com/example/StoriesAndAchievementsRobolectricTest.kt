package com.example

import android.content.Context
import android.os.Looper
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.LayoutDirection
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.SampleAcademyData
import com.example.data.local.AcademyDatabase
import com.example.data.local.AcademyEntity
import com.example.data.preferences.AppPreferencesRepository
import com.example.data.repository.LocalCoachRepository
import com.example.data.repository.LocalSessionAuthRepository
import com.example.data.repository.OfflineFirstAcademyRepository
import com.example.data.repository.UnconfiguredCloudSyncGateway
import com.example.domain.RegistrationDateCalculator
import com.example.localization.localizedStrings
import com.example.model.Academy
import com.example.model.AcademyStory
import com.example.model.Achievement
import com.example.model.AchievementPublishStatus
import com.example.model.AppLanguage
import com.example.model.BilingualText
import com.example.model.CoachDestination
import com.example.model.ContentErrorCode
import com.example.model.ContentOperationException
import com.example.model.CourseDiscipline
import com.example.model.LogoPreset
import com.example.model.PaymentMethod
import com.example.model.STORY_TTL_24H_MS
import com.example.model.SaveAchievementRequest
import com.example.model.SaveStoryRequest
import com.example.model.StoryPublishMode
import com.example.model.StoryPublishStatus
import com.example.model.StoryPublishingSettings
import com.example.model.StudentGender
import com.example.model.StudentListItem
import com.example.model.StudentRegistrationRequest
import com.example.model.StudentTab
import com.example.model.SubscriptionDuration
import com.example.model.User
import com.example.model.UserRole
import com.example.ui.screens.coach.CoachShell
import com.example.ui.screens.manager.AchievementsScreen
import com.example.ui.screens.manager.StoriesScreen
import com.example.ui.screens.manager.StoryPreviewDialog
import com.example.ui.screens.student.StudentShell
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
class StoriesAndAchievementsRobolectricTest {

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
    tempDir = File(context.cacheDir, "stories_ach_test_${System.nanoTime()}").apply { mkdirs() }
    dbFile = File(tempDir, "stories_ach.db")
    prefsFile = File(tempDir, "stories_ach_prefs.preferences_pb")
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
          AcademyDatabase.MIGRATION_10_11,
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

  private fun errorCodeOf(res: Result<*>): ContentErrorCode? =
    (res.exceptionOrNull() as? ContentOperationException)?.code

  private suspend fun registerStudent(
    fullName: String,
    nationalId: String,
    password: String = "StudentPass#1",
  ): String {
    val req =
      StudentRegistrationRequest(
        centerId = centerId,
        fullName = fullName,
        fatherName = "أحمد",
        motherName = "فاطمة",
        birthDateIso = "2008-04-12",
        gender = StudentGender.MALE,
        nationalId = nationalId,
        nationality = "TR",
        primaryPhone = "05351112233",
        country = "Turkey",
        city = "Istanbul",
        district = "Fatih",
        streetAddress = "St 1",
        emergencyContactName = "أحمد",
        emergencyContactPhone = "05351112233",
        courseId = "crs_001",
        groupId = "grp_001",
        beltOrLevel = "مبتدئ",
        coachId = "cch_001",
        trainingStartDateIso = "2026-12-01",
        temporaryPassword = password,
        subscriptionDuration = SubscriptionDuration.ONE_MONTH,
        subscriptionStartDateIso = "2026-12-01",
        subscriptionPrice = 2200,
        paidAmount = 2200,
        currencySymbol = "₺",
        paymentMethod = PaymentMethod.CASH,
      )
    return academyRepo.registerStudent(req, "2026-12-05").getOrThrow().studentId
  }

  @Test
  fun migration7To8_preservesLegacyStoriesAndAchievementsWithDefaultPublishedStatuses() = runBlocking {
    val migFile = File(tempDir, "mig7to8.db")
    val helper =
      FrameworkSQLiteOpenHelperFactory()
        .create(
          SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(migFile.absolutePath)
            .callback(
              object : SupportSQLiteOpenHelper.Callback(7) {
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
                  AcademyDatabase.MIGRATION_6_7.migrate(db)

                  db.execSQL("INSERT INTO academies VALUES ('ctr_mig8', 'أكاديمية الترحيل 8', 'Mig 8 Akademi', 'شعار', 'Slogan', 'إسطنبول', 'Istanbul', '05351112233', '₺', 'EMBLEM_CREST', NULL)")
                  db.execSQL("INSERT INTO academy_stories VALUES ('str_legacy_v7', 'ctr_mig8', 'قصة من الإصدار السابع', 'v7 Hikayesi', 'عنوان فرعي', 'Alt Başlık', 'تفاصيل محفوظة', 'Korunan içerik', 'أخبار', 'Haber', '2026-12-01', '2026-12-01', 1)")
                  db.execSQL("INSERT INTO achievements VALUES ('ach_legacy_v7', 'ctr_mig8', NULL, 'إنجاز قديم', 'Eski Başarı', 'الفريق', 'Takım', 'تفاصيل الإنجاز القديم', 'Eski başarı detayı', '2026-12-01', '2026-12-01', 'BOXING', 0)")
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
              },
            )
            .build(),
        )
    helper.writableDatabase.close()
    helper.close()

    val migDb =
      Room.databaseBuilder(context, AcademyDatabase::class.java, migFile.absolutePath)
        .addMigrations(
          AcademyDatabase.MIGRATION_7_8,
          AcademyDatabase.MIGRATION_8_9,
          AcademyDatabase.MIGRATION_9_10,
          AcademyDatabase.MIGRATION_10_11,
        )
        .allowMainThreadQueries()
        .build()
    try {
      val repo = OfflineFirstAcademyRepository(migDb)
      repo.ensureSeeded("ctr_mig8")

      val snap = repo.observeCenterSnapshot(centerId = "ctr_mig8", activeStudentId = "").first()
      val preservedStory = snap.stories.firstOrNull { it.id == "str_legacy_v7" }
      assertNotNull(preservedStory)
      assertEquals(StoryPublishStatus.ACTIVE, preservedStory!!.status)
      assertEquals("قصة من الإصدار السابع", preservedStory.title.ar)

      val preservedAch = snap.achievements.firstOrNull { it.id == "ach_legacy_v7" }
      assertNotNull(preservedAch)
      assertEquals(AchievementPublishStatus.PUBLISHED, preservedAch!!.publishStatus)
      assertEquals("إنجاز قديم", preservedAch.title.ar)

      val createdStory =
        repo.saveStory(
          SaveStoryRequest(
            centerId = "ctr_mig8",
            titleAr = "قصة بعد الترقية",
            titleTr = "Sonrası Hikaye",
            bodyAr = "محتوى جديد",
            bodyTr = "Yeni içerik",
            publishedDateIso = "2026-12-10",
            expiresAtDateIso = "2027-01-10",
          ),
        ).getOrThrow()
      assertEquals(StoryPublishStatus.ACTIVE, createdStory.status)
    } finally {
      migDb.close()
    }
  }

  @Test
  fun singleSourceOfTruth_sharedAcrossManagerCoachAndMultipleStudentsWithNoDuplicates() = runBlocking {
    academyRepo.ensureSeeded()
    val managerActor = com.example.model.SessionActor("usr_mgr_test", UserRole.MANAGER, centerId, null, "المدير")
    val coachId =
      coachRepo.createCoach(
        actor = managerActor,
        centerId = centerId,
        name = BilingualText("مدرب مشارك", "Paylaşılan Koç"),
        specialty = CourseDiscipline.KICKBOXING,
        username = "coach_shared",
        rawPassword = "CoachPass#1",
        mustChangePassword = false,
      ).getOrThrow().coachId
    val stuNew = registerStudent("ياسر جديد", "20000000088")

    val beforeStoriesCount = db.communityDao().observeStories(centerId).first().size
    val beforeAchCount = db.communityDao().observeAchievements(centerId).first().size

    val savedStory =
      academyRepo.saveStory(
        SaveStoryRequest(
          centerId = centerId,
          titleAr = "بطولة الشتاء المشتركة",
          titleTr = "Ortak Kış Turnuvası",
          bodyAr = "مشاركة جميع فرق الأكاديمية",
          bodyTr = "Tüm akademi takımları katılıyor",
          publishedDateIso = "2026-12-08",
          expiresAtDateIso = "2099-12-31",
          actorUserId = "mgr",
        ),
      ).getOrThrow()
    val savedAch =
      academyRepo.saveAchievement(
        SaveAchievementRequest(
          centerId = centerId,
          studentId = stuNew,
          titleAr = "ميدالية التميز الجماعي",
          titleTr = "Toplu Mükemmeliyet Madalyası",
          descriptionAr = "إنجاز منشور للجميع",
          descriptionTr = "Herkes için yayınlanan başarı",
          publishedDateIso = "2026-12-08",
          isStudentEarned = true,
          actorUserId = "mgr",
        ),
      ).getOrThrow()

    // Single shared row in Room — never copied per student/coach.
    // +2 stories: 1 manual story + 1 auto-linked 24h story created for the published achievement.
    assertEquals(beforeStoriesCount + 2, db.communityDao().observeStories(centerId).first().size)
    assertNotNull(db.communityDao().getStoryByAchievementId(centerId, savedAch.id))
    assertEquals(beforeAchCount + 1, db.communityDao().observeAchievements(centerId).first().size)

    val mgrSnap =
      academyRepo.observeCenterSnapshot(centerId, activeStudentId = "", todayIso = "2026-12-10").first()
    val coachSnap =
      academyRepo.observeCenterSnapshot(
        centerId = centerId,
        activeStudentId = "",
        restrictToCoachId = coachId,
        todayIso = "2026-12-10",
      ).first()
    val stu1Snap =
      academyRepo.observeCenterSnapshot(
        centerId = centerId,
        activeStudentId = "stu_001",
        restrictToStudentId = "stu_001",
        todayIso = "2026-12-10",
      ).first()
    val stuNewSnap =
      academyRepo.observeCenterSnapshot(
        centerId = centerId,
        activeStudentId = stuNew,
        restrictToStudentId = stuNew,
        todayIso = "2026-12-10",
      ).first()

    listOf(mgrSnap, coachSnap, stu1Snap, stuNewSnap).forEach { snap ->
      assertTrue(snap.stories.any { it.id == savedStory.id })
      assertTrue(snap.achievements.any { it.id == savedAch.id })
    }
  }

  @Test
  fun storyAndAchievementLifecycles_visibilityValidationArchiveRestoreAndDelete() = runBlocking {
    academyRepo.ensureSeeded()

    // Validation guards
    assertEquals(
      ContentErrorCode.EMPTY_TITLE,
      errorCodeOf(academyRepo.saveStory(SaveStoryRequest(centerId = centerId, titleAr = "", bodyAr = "نص"))),
    )
    assertEquals(
      ContentErrorCode.EMPTY_BODY,
      errorCodeOf(academyRepo.saveStory(SaveStoryRequest(centerId = centerId, titleAr = "عنوان", bodyAr = ""))),
    )
    assertEquals(
      ContentErrorCode.INVALID_DATE_RANGE,
      errorCodeOf(
        academyRepo.saveStory(
          SaveStoryRequest(
            centerId = centerId,
            titleAr = "عنوان",
            bodyAr = "محتوى",
            publishedDateIso = "2026-12-10",
            expiresAtDateIso = "2026-12-01",
          ),
        ),
      ),
    )

    // Expired story hides from Coach & Student while staying visible in Manager Archive
    val expiredStory =
      academyRepo.saveStory(
        SaveStoryRequest(
          centerId = centerId,
          titleAr = "قصة منتهية",
          titleTr = "Süresi Dolmuş Hikaye",
          bodyAr = "انتهت الصلاحية",
          bodyTr = "Süresi bitti",
          publishedDateIso = "2026-11-01",
          expiresAtDateIso = "2026-11-15",
        ),
      ).getOrThrow()
    // Active story
    val activeStory =
      academyRepo.saveStory(
        SaveStoryRequest(
          centerId = centerId,
          titleAr = "قصة نشطة",
          titleTr = "Aktif Hikaye",
          bodyAr = "سارية",
          bodyTr = "Geçerli",
          publishedDateIso = "2026-12-01",
          expiresAtDateIso = "2026-12-31",
        ),
      ).getOrThrow()

    val mgrToday = academyRepo.observeCenterSnapshot(centerId, "", todayIso = "2026-12-10").first()
    val stuToday =
      academyRepo.observeCenterSnapshot(
        centerId = centerId,
        activeStudentId = "stu_001",
        restrictToStudentId = "stu_001",
        todayIso = "2026-12-10",
      ).first()
    val coachToday =
      academyRepo.observeCenterSnapshot(
        centerId = centerId,
        activeStudentId = "",
        restrictToCoachId = "cch_001",
        todayIso = "2026-12-10",
      ).first()

    assertTrue(mgrToday.stories.any { it.id == expiredStory.id })
    assertTrue(mgrToday.stories.any { it.id == activeStory.id })
    assertFalse(stuToday.stories.any { it.id == expiredStory.id })
    assertFalse(coachToday.stories.any { it.id == expiredStory.id })
    assertTrue(stuToday.stories.any { it.id == activeStory.id })
    assertTrue(coachToday.stories.any { it.id == activeStory.id })

    // Archiving active story removes it from Student/Coach, restoring brings it back
    academyRepo.archiveStory(centerId, activeStory.id).getOrThrow()
    val stuAfterArchive =
      academyRepo.observeCenterSnapshot(centerId, "stu_001", restrictToStudentId = "stu_001", todayIso = "2026-12-10").first()
    assertFalse(stuAfterArchive.stories.any { it.id == activeStory.id })

    academyRepo.restoreStory(centerId, activeStory.id).getOrThrow()
    val stuAfterRestore =
      academyRepo.observeCenterSnapshot(centerId, "stu_001", restrictToStudentId = "stu_001", todayIso = "2026-12-10").first()
    assertTrue(stuAfterRestore.stories.any { it.id == activeStory.id })

    // Permanent deletion removes story for Manager too
    academyRepo.deleteStory(centerId, activeStory.id).getOrThrow()
    val mgrAfterDelete = academyRepo.observeCenterSnapshot(centerId, "", todayIso = "2026-12-10").first()
    assertFalse(mgrAfterDelete.stories.any { it.id == activeStory.id })

    // Achievement lifecycle: Published -> Hidden -> Archived -> Restored -> Deleted
    val ach =
      academyRepo.saveAchievement(
        SaveAchievementRequest(
          centerId = centerId,
          studentId = null,
          titleAr = "كأس التميز",
          titleTr = "Mükemmeliyet Kupası",
          descriptionAr = "وصف الإنجاز",
          descriptionTr = "Başarı açıklaması",
          publishedDateIso = "2026-12-08",
        ),
      ).getOrThrow()

    academyRepo.setAchievementPublishStatus(centerId, ach.id, AchievementPublishStatus.HIDDEN).getOrThrow()
    val coachAfterHide =
      academyRepo.observeCenterSnapshot(centerId, "", restrictToCoachId = "cch_001").first()
    val mgrAfterHide = academyRepo.observeCenterSnapshot(centerId, "").first()
    assertFalse(coachAfterHide.achievements.any { it.id == ach.id })
    assertEquals(AchievementPublishStatus.HIDDEN, mgrAfterHide.achievements.first { it.id == ach.id }.publishStatus)

    academyRepo.setAchievementPublishStatus(centerId, ach.id, AchievementPublishStatus.ARCHIVED).getOrThrow()
    val stuAfterAchArchive =
      academyRepo.observeCenterSnapshot(centerId, "stu_001", restrictToStudentId = "stu_001").first()
    assertFalse(stuAfterAchArchive.achievements.any { it.id == ach.id })

    academyRepo.setAchievementPublishStatus(centerId, ach.id, AchievementPublishStatus.PUBLISHED).getOrThrow()
    val stuAfterAchRestore =
      academyRepo.observeCenterSnapshot(centerId, "stu_001", restrictToStudentId = "stu_001").first()
    assertTrue(stuAfterAchRestore.achievements.any { it.id == ach.id })

    academyRepo.deleteAchievement(centerId, ach.id).getOrThrow()
    val mgrAfterAchDelete = academyRepo.observeCenterSnapshot(centerId, "").first()
    assertFalse(mgrAfterAchDelete.achievements.any { it.id == ach.id })
  }

  @Test
  fun multiCenterIsolation_preventsCrossAcademyReadingAndMutations() = runBlocking {
    academyRepo.ensureSeeded()
    val centerB = "ctr_b_isolated"
    db.coreDao().upsertAcademy(
      AcademyEntity(
        centerId = centerB,
        nameAr = "أكاديمية ب",
        nameTr = "B Akademi",
        taglineAr = "شعار ب",
        taglineTr = "B Slogan",
        cityAr = "أنقرة",
        cityTr = "Ankara",
        phone = "05359990011",
        currencySymbol = "₺",
        logoPreset = LogoPreset.EMBLEM_CREST,
        customLogoUri = null,
      ),
    )

    val storyB =
      academyRepo.saveStory(
        SaveStoryRequest(
          centerId = centerB,
          titleAr = "قصة سرية لمركز ب",
          titleTr = "B Merkezi Hikayesi",
          bodyAr = "محتوى مركز ب",
          bodyTr = "B içeriği",
          publishedDateIso = "2026-12-08",
        ),
      ).getOrThrow()
    val achB =
      academyRepo.saveAchievement(
        SaveAchievementRequest(
          centerId = centerB,
          titleAr = "إنجاز مركز ب",
          titleTr = "B Başarısı",
          descriptionAr = "وصف مركز ب",
          descriptionTr = "B açıklama",
          publishedDateIso = "2026-12-08",
        ),
      ).getOrThrow()

    // Center A users NEVER observe Center B content
    val mgrA = academyRepo.observeCenterSnapshot(centerId, "", todayIso = "2026-12-10").first()
    val stuA =
      academyRepo.observeCenterSnapshot(centerId, "stu_001", restrictToStudentId = "stu_001", todayIso = "2026-12-10").first()
    val coachA =
      academyRepo.observeCenterSnapshot(centerId, "", restrictToCoachId = "cch_001", todayIso = "2026-12-10").first()

    listOf(mgrA, stuA, coachA).forEach { snap ->
      assertFalse(snap.stories.any { it.id == storyB.id })
      assertFalse(snap.achievements.any { it.id == achB.id })
    }

    // Center A manager CANNOT mutate or delete Center B content
    assertEquals(ContentErrorCode.CENTER_MISMATCH, errorCodeOf(academyRepo.archiveStory(centerId, storyB.id)))
    assertEquals(ContentErrorCode.CENTER_MISMATCH, errorCodeOf(academyRepo.restoreStory(centerId, storyB.id)))
    assertEquals(ContentErrorCode.CENTER_MISMATCH, errorCodeOf(academyRepo.deleteStory(centerId, storyB.id)))
    assertEquals(
      ContentErrorCode.CENTER_MISMATCH,
      errorCodeOf(
        academyRepo.setAchievementPublishStatus(centerId, achB.id, AchievementPublishStatus.ARCHIVED),
      ),
    )
    assertEquals(ContentErrorCode.CENTER_MISMATCH, errorCodeOf(academyRepo.deleteAchievement(centerId, achB.id)))
  }

  @Test
  fun viewModelRbac_rejectsCoachAndStudentMutationsWithPermissionDenied() = runBlocking {
    academyRepo.ensureSeeded()
    val seededStoryId = SampleAcademyData.stories.first().id
    val seededAchId = SampleAcademyData.achievements.first().id

    val managerActor = com.example.model.SessionActor("usr_mgr_test", UserRole.MANAGER, centerId, null, "المدير")
    coachRepo.createCoach(
      actor = managerActor,
      centerId = centerId,
      name = BilingualText("مدرب الحماية", "Güvenlik Koçu"),
      specialty = CourseDiscipline.KICKBOXING,
      username = "coach_rbac",
      rawPassword = "CoachPass#Rbac1",
      mustChangePassword = false,
    ).getOrThrow()
    registerStudent("طالب الحماية", "30000000011", password = "StudentPass#Rbac1")

    // 1. Login as Coach -> all content mutations return PERMISSION_DENIED
    assertTrue(authRepo.login(centerId, UserRole.COACH, "coach_rbac", "CoachPass#Rbac1").isSuccess)
    val coachVm = AcademyViewModel(academyRepo, authRepo)
    val coachJob = launch(Dispatchers.Default) { coachVm.uiState.collect {} }
    try {
      val dl = System.currentTimeMillis() + 5_000L
      while (System.currentTimeMillis() < dl) {
        shadowOf(Looper.getMainLooper()).idle()
        if (coachVm.uiState.value.isLoggedIn && coachVm.uiState.value.currentRole == UserRole.COACH) break
        delay(25L)
      }
      assertFalse(coachVm.uiState.value.permissions.canManageCommunityContent)
      assertEquals(
        ContentErrorCode.PERMISSION_DENIED,
        errorCodeOf(coachVm.saveStory(SaveStoryRequest(centerId, titleAr = "تطفل", bodyAr = "نص"))),
      )
      assertEquals(ContentErrorCode.PERMISSION_DENIED, errorCodeOf(coachVm.archiveStory(seededStoryId)))
      assertEquals(ContentErrorCode.PERMISSION_DENIED, errorCodeOf(coachVm.restoreStory(seededStoryId)))
      assertEquals(ContentErrorCode.PERMISSION_DENIED, errorCodeOf(coachVm.deleteStory(seededStoryId)))
      assertEquals(
        ContentErrorCode.PERMISSION_DENIED,
        errorCodeOf(coachVm.saveAchievement(SaveAchievementRequest(centerId, titleAr = "تطفل", descriptionAr = "نص"))),
      )
      assertEquals(ContentErrorCode.PERMISSION_DENIED, errorCodeOf(coachVm.hideAchievement(seededAchId)))
      assertEquals(ContentErrorCode.PERMISSION_DENIED, errorCodeOf(coachVm.archiveAchievement(seededAchId)))
      assertEquals(ContentErrorCode.PERMISSION_DENIED, errorCodeOf(coachVm.restoreAchievement(seededAchId)))
      assertEquals(ContentErrorCode.PERMISSION_DENIED, errorCodeOf(coachVm.deleteAchievement(seededAchId)))
    } finally {
      coachJob.cancel()
    }

    // 2. Login as Student -> all content mutations return PERMISSION_DENIED
    assertTrue(authRepo.login(centerId, UserRole.STUDENT, "30000000011", "StudentPass#Rbac1").isSuccess)
    val stuVm = AcademyViewModel(academyRepo, authRepo)
    val stuJob = launch(Dispatchers.Default) { stuVm.uiState.collect {} }
    try {
      val dl = System.currentTimeMillis() + 5_000L
      while (System.currentTimeMillis() < dl) {
        shadowOf(Looper.getMainLooper()).idle()
        if (stuVm.uiState.value.isLoggedIn && stuVm.uiState.value.currentRole == UserRole.STUDENT) break
        delay(25L)
      }
      assertFalse(stuVm.uiState.value.permissions.canManageCommunityContent)
      assertEquals(
        ContentErrorCode.PERMISSION_DENIED,
        errorCodeOf(stuVm.saveStory(SaveStoryRequest(centerId, titleAr = "تطفل طالب", bodyAr = "نص"))),
      )
      assertEquals(ContentErrorCode.PERMISSION_DENIED, errorCodeOf(stuVm.archiveStory(seededStoryId)))
      assertEquals(ContentErrorCode.PERMISSION_DENIED, errorCodeOf(stuVm.deleteAchievement(seededAchId)))
    } finally {
      stuJob.cancel()
    }

    // 3. Claim & login as Manager -> permissions granted and mutation succeeds
    assertTrue(
      authRepo.configureManagerAccount(centerId, "mgr_rbac", "MgrPass#Rbac1", "MgrPass#Rbac1").isSuccess,
    )
    assertTrue(authRepo.login(centerId, UserRole.MANAGER, "mgr_rbac", "MgrPass#Rbac1").isSuccess)
    val mgrVm = AcademyViewModel(academyRepo, authRepo)
    val mgrJob = launch(Dispatchers.Default) { mgrVm.uiState.collect {} }
    try {
      val dl = System.currentTimeMillis() + 5_000L
      while (System.currentTimeMillis() < dl) {
        shadowOf(Looper.getMainLooper()).idle()
        if (mgrVm.uiState.value.isLoggedIn && mgrVm.uiState.value.currentRole == UserRole.MANAGER) break
        delay(25L)
      }
      assertTrue(mgrVm.uiState.value.permissions.canManageCommunityContent)
      val created =
        mgrVm.saveStory(
          SaveStoryRequest(
            centerId = centerId,
            titleAr = "قصة بصلاحية المدير",
            titleTr = "Yönetici Hikayesi",
            bodyAr = "تفاصيل القصة",
            bodyTr = "Detay",
            publishedDateIso = "2026-12-08",
          ),
        ).getOrThrow()
      assertEquals("قصة بصلاحية المدير", created.title.ar)
      assertTrue(mgrVm.archiveStory(created.id).isSuccess)
    } finally {
      mgrJob.cancel()
    }
  }

  private fun sampleActiveStory(todayIso: String) =
    AcademyStory(
      id = "str_ui_act",
      centerId = centerId,
      title = BilingualText("معسكر البطولة", "Şampiyona Kampı"),
      subtitle = BilingualText("استعداد كامل", "Tam Hazırlık"),
      body = BilingualText("تفاصيل المعسكر للجميع", "Herkes için kamp detayları"),
      tag = BilingualText("بطولة", "Turnuva"),
      dateLabel = BilingualText(todayIso, todayIso),
      useGymHeroImage = true,
      status = StoryPublishStatus.ACTIVE,
      publishedDateIso = todayIso,
      expiresAtDateIso = "",
    )

  private fun sampleExpiredStory() =
    AcademyStory(
      id = "str_ui_exp",
      centerId = centerId,
      title = BilingualText("قصة منتهية UI", "Süresi Biten UI"),
      subtitle = BilingualText("فرعي", "Alt"),
      body = BilingualText("محتوى منتهي", "Bitti"),
      tag = BilingualText("أرشيف", "Arşiv"),
      dateLabel = BilingualText("2025-01-01", "2025-01-01"),
      useGymHeroImage = true,
      status = StoryPublishStatus.ACTIVE,
      publishedDateIso = "2025-01-01",
      expiresAtDateIso = "2025-01-10",
    )

  private fun samplePublicAchievement(todayIso: String) =
    Achievement(
      id = "ach_ui_pub",
      centerId = centerId,
      studentId = "stu_001",
      title = BilingualText("ذهبية الأبطال للجميع", "Herkes İçin Altın"),
      recipient = BilingualText("طارق المنصور", "Tarık Mansur"),
      description = BilingualText("منشور للجميع داخل الأكاديمية", "Akademi geneli yayınlandı"),
      dateLabel = BilingualText(todayIso, todayIso),
      discipline = CourseDiscipline.KICKBOXING,
      isStudentEarned = true,
      publishStatus = AchievementPublishStatus.PUBLISHED,
    )

  private fun sampleHiddenAchievement(todayIso: String) =
    Achievement(
      id = "ach_ui_hid",
      centerId = centerId,
      studentId = null,
      title = BilingualText("إنجاز مخفي UI", "Gizli Başarı UI"),
      recipient = BilingualText("الفريق", "Takım"),
      description = BilingualText("مخفي عن الطلاب", "Gizli"),
      dateLabel = BilingualText(todayIso, todayIso),
      discipline = CourseDiscipline.BOXING,
      isStudentEarned = false,
      publishStatus = AchievementPublishStatus.HIDDEN,
    )

  @Test
  fun composeUi_managerHasFullControlsAndArchiveFilter() {
    val todayIso = RegistrationDateCalculator.todayIso()
    val mgrStrings = localizedStrings(AppLanguage.AR)
    val mgrState =
      AcademyUiState(
        isSetupComplete = true,
        isLoggedIn = true,
        currentRole = UserRole.MANAGER,
        language = AppLanguage.AR,
        stories = listOf(sampleActiveStory(todayIso), sampleExpiredStory()),
        achievements = listOf(samplePublicAchievement(todayIso), sampleHiddenAchievement(todayIso)),
      )
    composeRule.setContent {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        RingFlowTheme {
          StoriesScreen(state = mgrState, strings = mgrStrings, onSelectStory = {})
        }
      }
    }
    composeRule.onNodeWithTag("stories_add_fab").assertIsDisplayed()
    composeRule.onNodeWithTag("stories_screen_list").performScrollToNode(hasTestTag("stories_filter_active"))
    composeRule.onNodeWithTag("stories_filter_active").assertIsDisplayed()
    composeRule.onNodeWithTag("stories_filter_archive").assertIsDisplayed()
    composeRule.onNodeWithTag("stories_screen_list").performScrollToNode(hasTestTag("story_card_str_ui_act"))
    composeRule.onNodeWithTag("story_card_str_ui_act").assertIsDisplayed()
    composeRule.onAllNodesWithTag("story_card_str_ui_exp").assertCountEquals(0)
    composeRule.onNodeWithTag("stories_screen_list").performScrollToNode(hasTestTag("stories_filter_archive"))
    composeRule.onNodeWithTag("stories_filter_archive").performClick()
    composeRule.onNodeWithTag("stories_screen_list").performScrollToNode(hasTestTag("story_card_str_ui_exp"))
    composeRule.onNodeWithTag("stories_screen_list").performTouchInput { swipeUp() }
    composeRule.onNodeWithTag("story_restore_btn_str_ui_exp").assertIsDisplayed()

    composeRule.onNodeWithTag("stories_add_fab").performClick()
    composeRule.onNodeWithTag("story_form_dialog").assertIsDisplayed()
    composeRule.onNodeWithTag("story_title_input").performTextInput("قصة اختبار")
  }

  @Test
  fun composeUi_coachDashboardAndScreensDisplayContentReadOnly() {
    val todayIso = RegistrationDateCalculator.todayIso()
    val coachStrings = localizedStrings(AppLanguage.AR)
    val coachBaseState =
      AcademyUiState(
        isSetupComplete = true,
        isLoggedIn = true,
        currentRole = UserRole.COACH,
        language = AppLanguage.AR,
        stories = listOf(sampleActiveStory(todayIso)),
        achievements = listOf(samplePublicAchievement(todayIso)),
        coachDestination = CoachDestination.DASHBOARD,
      )
    composeRule.setContent {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        RingFlowTheme {
          CoachShell(
            state = coachBaseState,
            strings = coachStrings,
            onSelectDestination = {},
            onToggleLanguage = {},
            onSelectLanguage = {},
            onSelectTheme = {},
            onLogout = {},
            onSelectScheduleDay = {},
            onUpdateAttendanceStatus = { _, _ -> },
            onMarkAllPresent = {},
          )
        }
      }
    }
    composeRule.onNodeWithTag("coach_dashboard_list")
      .performScrollToNode(hasTestTag("coach_dashboard_stories_section"))
    composeRule.onNodeWithTag("stories_circular_strip").assertIsDisplayed()
    composeRule.onNodeWithTag("coach_dashboard_list")
      .performScrollToNode(hasTestTag("coach_dashboard_achievements_section"))
    composeRule.onNodeWithTag("coach_dashboard_achievement_card_ach_ui_pub").assertIsDisplayed()
    composeRule.onAllNodesWithTag("stories_add_fab").assertCountEquals(0)
    composeRule.onAllNodesWithTag("achievements_add_fab").assertCountEquals(0)
    composeRule.onAllNodesWithTag("story_edit_btn_str_ui_act").assertCountEquals(0)
    composeRule.onAllNodesWithTag("achievement_hide_btn_ach_ui_pub").assertCountEquals(0)
  }

  @Test
  fun composeUi_coachStoriesAndAchievementsScreensAreStrictlyReadOnly() {
    val todayIso = RegistrationDateCalculator.todayIso()
    val coachStrings = localizedStrings(AppLanguage.AR)
    val coachState =
      AcademyUiState(
        isSetupComplete = true,
        isLoggedIn = true,
        currentRole = UserRole.COACH,
        language = AppLanguage.AR,
        stories = listOf(sampleActiveStory(todayIso)),
        achievements = listOf(samplePublicAchievement(todayIso)),
      )
    composeRule.setContent {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        RingFlowTheme {
          androidx.compose.foundation.layout.Column {
            androidx.compose.foundation.layout.Box(
              modifier = androidx.compose.ui.Modifier.weight(1f),
            ) {
              StoriesScreen(state = coachState, strings = coachStrings, onSelectStory = {})
            }
            androidx.compose.foundation.layout.Box(
              modifier = androidx.compose.ui.Modifier.weight(1f),
            ) {
              AchievementsScreen(state = coachState, strings = coachStrings)
            }
          }
        }
      }
    }
    composeRule.onNodeWithTag("stories_readonly_badge").assertIsDisplayed()
    composeRule.onNodeWithTag("achievements_readonly_badge").assertIsDisplayed()
    composeRule.onNodeWithTag("story_card_str_ui_act").assertIsDisplayed()
    composeRule.onNodeWithTag("achievement_card_ach_ui_pub").assertIsDisplayed()
    composeRule.onAllNodesWithTag("stories_add_fab").assertCountEquals(0)
    composeRule.onAllNodesWithTag("achievements_add_fab").assertCountEquals(0)
    composeRule.onAllNodesWithTag("story_edit_btn_str_ui_act").assertCountEquals(0)
    composeRule.onAllNodesWithTag("story_archive_btn_str_ui_act").assertCountEquals(0)
    composeRule.onAllNodesWithTag("story_delete_btn_str_ui_act").assertCountEquals(0)
    composeRule.onAllNodesWithTag("achievement_edit_btn_ach_ui_pub").assertCountEquals(0)
    composeRule.onAllNodesWithTag("achievement_hide_btn_ach_ui_pub").assertCountEquals(0)
    composeRule.onAllNodesWithTag("achievement_delete_btn_ach_ui_pub").assertCountEquals(0)
  }

  @Test
  fun composeUi_studentSeesAcademyAchievementsAndStoriesReadOnlyInTurkishLtr() {
    val todayIso = RegistrationDateCalculator.todayIso()
    val trStrings = localizedStrings(AppLanguage.TR)
    val stuThree = SampleAcademyData.students.first { it.studentId == "stu_003" }
    val otherStudent =
      StudentListItem(
        student = stuThree,
        primaryCourse = SampleAcademyData.courses.first(),
        primaryEnrollment = null,
        latestSubscription = null,
      )
    val studentUser =
      User(
        userId = "usr_stu_003",
        centerId = centerId,
        role = UserRole.STUDENT,
        displayName = stuThree.name,
        username = "stu_003",
        linkedEntityId = "stu_003",
      )
    val studentState =
      AcademyUiState(
        isSetupComplete = true,
        isLoggedIn = true,
        activeUserId = studentUser.userId,
        currentRole = UserRole.STUDENT,
        activeUser = studentUser,
        language = AppLanguage.TR,
        profile = SampleAcademyData.defaultProfile,
        students = listOf(otherStudent),
        stories = listOf(sampleActiveStory(todayIso)),
        achievements = listOf(samplePublicAchievement(todayIso)),
        studentTab = StudentTab.ACHIEVEMENTS,
      )
    composeRule.setContent {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        RingFlowTheme {
          StudentShell(
            state = studentState,
            strings = trStrings,
            onSelectTab = {},
            onToggleLanguage = {},
            onSelectLanguage = {},
            onSelectTheme = {},
            onLogout = {},
            onSelectScheduleDay = {},
            onSelectStory = {},
          )
        }
      }
    }
    composeRule.onNodeWithTag("student_achievements_readonly_badge").assertIsDisplayed()
    composeRule.onNodeWithText(trStrings.academyAchievementsTitle).assertIsDisplayed()
    composeRule.onNodeWithTag("student_achievement_card_ach_ui_pub").assertIsDisplayed()
    composeRule.onAllNodesWithTag("achievements_add_fab").assertCountEquals(0)
    composeRule.onAllNodesWithTag("achievement_edit_btn_ach_ui_pub").assertCountEquals(0)
    composeRule.onAllNodesWithTag("achievement_delete_btn_ach_ui_pub").assertCountEquals(0)
  }

  @Test
  fun migration10To11_preservesExistingStoriesAndAchievements_andAddsPermissionsTable() = runBlocking {
    val migFile = File(tempDir, "mig10to11.db")
    val helper =
      FrameworkSQLiteOpenHelperFactory()
        .create(
          SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(migFile.absolutePath)
            .callback(
              object : SupportSQLiteOpenHelper.Callback(10) {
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
                  AcademyDatabase.MIGRATION_6_7.migrate(db)
                  AcademyDatabase.MIGRATION_7_8.migrate(db)
                  AcademyDatabase.MIGRATION_8_9.migrate(db)
                  AcademyDatabase.MIGRATION_9_10.migrate(db)
                  db.execSQL("INSERT INTO academies VALUES ('ctr_mig11', 'أكاديمية 11', 'Mig 11 Akademi', 'شعار', 'Slogan', 'إسطنبول', 'Istanbul', '05351112233', '₺', 'EMBLEM_CREST', NULL)")
                  db.execSQL("INSERT INTO academy_stories (id, centerId, titleAr, titleTr, subtitleAr, subtitleTr, bodyAr, bodyTr, tagAr, tagTr, dateLabelAr, dateLabelTr, useGymHeroImage, status, publishedDateIso, expiresAtDateIso) VALUES ('str_v10', 'ctr_mig11', 'قصة من 10', 'v10 Hikaye', '', '', 'محتوى 10', 'İçerik', 'أخبار', 'Haber', '2026-12-10', '2026-12-10', 1, 'ACTIVE', '2026-12-10', '')")
                  db.execSQL("INSERT INTO achievements (id, centerId, studentId, titleAr, titleTr, recipientAr, recipientTr, descriptionAr, descriptionTr, dateLabelAr, dateLabelTr, discipline, isStudentEarned, publishStatus, publishedDateIso) VALUES ('ach_v10', 'ctr_mig11', NULL, 'إنجاز من 10', 'v10 Başarı', 'الفريق', 'Takım', 'تفاصيل', 'Detay', '2026-12-10', '2026-12-10', 'BOXING', 0, 'PUBLISHED', '2026-12-10')")
                }
                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
              },
            )
            .build(),
        )
    helper.writableDatabase.close()
    helper.close()

    val migDb =
      Room.databaseBuilder(context, AcademyDatabase::class.java, migFile.absolutePath)
        .addMigrations(AcademyDatabase.MIGRATION_10_11)
        .allowMainThreadQueries()
        .build()
    try {
      val repo = OfflineFirstAcademyRepository(migDb)
      val snap = repo.observeCenterSnapshot(centerId = "ctr_mig11", activeStudentId = "").first()
      assertTrue(snap.stories.any { it.id == "str_v10" && it.title.ar == "قصة من 10" })
      assertTrue(snap.achievements.any { it.id == "ach_v10" && it.title.ar == "إنجاز من 10" })
      assertEquals(StoryPublishMode.VIEW_ONLY, repo.getStoryPublishingSettings("ctr_mig11").coachMode)
      assertEquals(StoryPublishMode.VIEW_ONLY, repo.getStoryPublishingSettings("ctr_mig11").studentMode)
    } finally {
      migDb.close()
    }
  }

  @Test
  fun story24hExpiry_survivesDatabaseReopen() = runBlocking {
    academyRepo.ensureSeeded()
    val created =
      academyRepo.saveStory(
        SaveStoryRequest(
          centerId = centerId,
          titleAr = "قصة 24 ساعة",
          titleTr = "24 Saat Hikaye",
          bodyAr = "تنتهي بعد 24 ساعة تماماً",
          bodyTr = "Tam 24 saat sonra biter",
          authorRole = UserRole.MANAGER,
          actorUserId = "mgr",
        ),
      ).getOrThrow()

    assertTrue(created.expiresAtEpochMs > created.createdAtEpochMs)
    assertEquals(STORY_TTL_24H_MS, created.expiresAtEpochMs - created.createdAtEpochMs)

    // Visible 1 second before expiry
    val beforeExpiry = academyRepo.observeActiveStoriesAt(centerId, created.expiresAtEpochMs - 1_000L).first()
    assertTrue(beforeExpiry.any { it.id == created.id })

    // Reopen DB to simulate app restart
    db.close()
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
          AcademyDatabase.MIGRATION_10_11,
        )
        .allowMainThreadQueries()
        .build()
    academyRepo = OfflineFirstAcademyRepository(db, prefsRepo)

    // Hidden after 24h across restart
    val afterExpiry = academyRepo.observeActiveStoriesAt(centerId, created.expiresAtEpochMs + 1_000L).first()
    assertFalse(afterExpiry.any { it.id == created.id })
    // Still present in manager/archive query
    val all = db.communityDao().observeStories(centerId).first()
    assertTrue(all.any { it.id == created.id })
  }

  @Test
  fun achievementAutoLink_createsSingleLinkedStory_preservesAchievementOnExpiry_andRejectsCrossCenterLink() = runBlocking {
    academyRepo.ensureSeeded()
    val centerB = "ctr_b_link"
    db.coreDao().upsertAcademy(
      AcademyEntity(
        centerId = centerB,
        nameAr = "مركز ب",
        nameTr = "B Merkezi",
        taglineAr = "شعار",
        taglineTr = "Slogan",
        cityAr = "أنقرة",
        cityTr = "Ankara",
        phone = "05359990022",
        currencySymbol = "₺",
        logoPreset = LogoPreset.EMBLEM_CREST,
        customLogoUri = null,
      ),
    )

    val ach =
      academyRepo.saveAchievement(
        SaveAchievementRequest(
          centerId = centerId,
          studentId = "stu_001",
          titleAr = "بطولة الملاكمة",
          titleTr = "Boks Şampiyonası",
          descriptionAr = "المركز الأول",
          descriptionTr = "Birincilik",
          imageUri = "file:///tmp/ach_boxing.jpg",
          publishedDateIso = "2026-12-10",
          isStudentEarned = true,
        ),
      ).getOrThrow()

    // Auto-linked story created exactly once
    val linkedStory = db.communityDao().getStoryByAchievementId(centerId, ach.id)
    assertNotNull(linkedStory)
    assertEquals(StoryPublishStatus.PUBLISHED, linkedStory!!.status)
    assertEquals(ach.id, linkedStory.achievementId)
    assertEquals("file:///tmp/ach_boxing.jpg", linkedStory.imageUri)

    // Saving a duplicate story for the same achievementId does not create a second row
    val duplicateAttempt =
      academyRepo.saveStory(
        SaveStoryRequest(
          centerId = centerId,
          titleAr = "نسخة مكررة",
          bodyAr = "محتوى مكرر",
          achievementId = ach.id,
          authorRole = UserRole.MANAGER,
        ),
      ).getOrThrow()
    assertEquals(linkedStory.id, duplicateAttempt.id)
    val countLinked = db.communityDao().observeStories(centerId).first().count { it.achievementId == ach.id }
    assertEquals(1, countLinked)

    // Expiring / deleting the story keeps the achievement and its imageUri intact
    academyRepo.archiveStory(centerId, linkedStory.id).getOrThrow()
    academyRepo.deleteStory(centerId, linkedStory.id).getOrThrow()
    val preservedAch = db.communityDao().getAchievementById(ach.id)
    assertNotNull(preservedAch)
    assertEquals("file:///tmp/ach_boxing.jpg", preservedAch!!.imageUri)

    // Cross-center achievement link is rejected
    val crossResult =
      academyRepo.saveStory(
        SaveStoryRequest(
          centerId = centerB,
          titleAr = "ربط مخالف",
          bodyAr = "محاولة ربط من مركز آخر",
          achievementId = ach.id,
          authorRole = UserRole.MANAGER,
        ),
      )
    assertEquals(ContentErrorCode.CENTER_MISMATCH, errorCodeOf(crossResult))
  }

  @Test
  fun storyPublishingPermissions_threeModesIndependentForCoachAndStudent_enforcedInRepoAndViewModel() = runBlocking {
    academyRepo.ensureSeeded()
    val centerB = "ctr_b_perm"
    db.coreDao().upsertAcademy(
      AcademyEntity(
        centerId = centerB,
        nameAr = "مركز ب",
        nameTr = "B Merkezi",
        taglineAr = "شعار",
        taglineTr = "Slogan",
        cityAr = "أنقرة",
        cityTr = "Ankara",
        phone = "05359990033",
        currencySymbol = "₺",
        logoPreset = LogoPreset.EMBLEM_CREST,
        customLogoUri = null,
      ),
    )

    // Non-manager cannot update settings
    assertEquals(
      ContentErrorCode.PERMISSION_DENIED,
      errorCodeOf(
        academyRepo.updateStoryPublishingSettings(
          centerId = centerId,
          coachMode = StoryPublishMode.DIRECT_PUBLISH,
          studentMode = StoryPublishMode.DIRECT_PUBLISH,
          actorUserId = "cch_001",
          canManageContent = false,
        ),
      ),
    )

    // Manager sets Coach = DIRECT_PUBLISH, Student = REQUIRES_APPROVAL independently
    val savedSettings =
      academyRepo.updateStoryPublishingSettings(
        centerId = centerId,
        coachMode = StoryPublishMode.DIRECT_PUBLISH,
        studentMode = StoryPublishMode.REQUIRES_APPROVAL,
        actorUserId = "mgr",
        canManageContent = true,
      ).getOrThrow()
    assertEquals(StoryPublishMode.DIRECT_PUBLISH, savedSettings.coachMode)
    assertEquals(StoryPublishMode.REQUIRES_APPROVAL, savedSettings.studentMode)

    // Center B remains isolated at VIEW_ONLY
    val centerBSettings = academyRepo.getStoryPublishingSettings(centerB)
    assertEquals(StoryPublishMode.VIEW_ONLY, centerBSettings.coachMode)
    assertEquals(StoryPublishMode.VIEW_ONLY, centerBSettings.studentMode)

    // Coach publishes directly (PUBLISHED with 24h TTL)
    val coachStory =
      academyRepo.saveStory(
        SaveStoryRequest(
          centerId = centerId,
          titleAr = "قصة مدرب مباشرة",
          bodyAr = "محتوى مباشر",
          authorRole = UserRole.COACH,
          actorUserId = "cch_001",
        ),
      ).getOrThrow()
    assertTrue(coachStory.status.isPublishedOrActive)
    assertTrue(coachStory.expiresAtEpochMs > coachStory.createdAtEpochMs)

    // Student submits for approval (PENDING_APPROVAL, expiresAt = 0, hidden until approved)
    val studentStory =
      academyRepo.saveStory(
        SaveStoryRequest(
          centerId = centerId,
          titleAr = "قصة طالب بانتظار الموافقة",
          bodyAr = "محتوى للمراجعة",
          authorRole = UserRole.STUDENT,
          actorUserId = "stu_001",
        ),
      ).getOrThrow()
    assertEquals(StoryPublishStatus.PENDING_APPROVAL, studentStory.status)
    assertEquals(0L, studentStory.expiresAtEpochMs)
    val activeBeforeApprove = academyRepo.observeActiveStoriesAt(centerId, studentStory.createdAtEpochMs + 1000L).first()
    assertFalse(activeBeforeApprove.any { it.id == studentStory.id })

    // Manager approves -> becomes PUBLISHED and 24h TTL starts on approval
    val approved = academyRepo.approveStory(centerId, studentStory.id, canManageContent = true).getOrThrow()
    assertTrue(approved.status.isPublishedOrActive)
    assertTrue(approved.expiresAtEpochMs > 0L)
    val activeAfterApprove = academyRepo.observeActiveStoriesAt(centerId, approved.expiresAtEpochMs - 1000L).first()
    assertTrue(activeAfterApprove.any { it.id == approved.id })

    // Changing Coach to VIEW_ONLY blocks Coach without affecting Student
    academyRepo.updateStoryPublishingSettings(
      centerId = centerId,
      coachMode = StoryPublishMode.VIEW_ONLY,
      studentMode = StoryPublishMode.REQUIRES_APPROVAL,
      actorUserId = "mgr",
      canManageContent = true,
    ).getOrThrow()
    assertEquals(
      ContentErrorCode.PERMISSION_DENIED,
      errorCodeOf(
        academyRepo.saveStory(
          SaveStoryRequest(
            centerId = centerId,
            titleAr = "محاولة مدرب مرفوضة",
            bodyAr = "نص",
            authorRole = UserRole.COACH,
          ),
        ),
      ),
    )
    assertTrue(
      academyRepo.saveStory(
        SaveStoryRequest(
          centerId = centerId,
          titleAr = "طالب ما زال مسموحاً",
          bodyAr = "نص",
          authorRole = UserRole.STUDENT,
        ),
      ).isSuccess,
    )
  }

  @Test
  fun composeUi_instagramStoriesStrip_viewerNavigation_andMissingImageFallback() {
    val now = System.currentTimeMillis()
    val todayIso = RegistrationDateCalculator.todayIso()
    val strings = localizedStrings(AppLanguage.AR)
    val story1 =
      sampleActiveStory(todayIso).copy(
        id = "str_nav_1",
        title = BilingualText("القصة الأولى", "İlk Hikaye"),
        imageUri = "file:///nonexistent/missing_image.jpg",
        createdAtEpochMs = now - 60_000L,
        expiresAtEpochMs = now + STORY_TTL_24H_MS,
      )
    val story2 =
      sampleActiveStory(todayIso).copy(
        id = "str_nav_2",
        title = BilingualText("القصة الثانية", "İkinci Hikaye"),
        imageUri = null,
        useGymHeroImage = false,
        createdAtEpochMs = now - 30_000L,
        expiresAtEpochMs = now + STORY_TTL_24H_MS,
      )
    val viewed = mutableListOf<String>()
    var dismissed = false

    composeRule.setContent {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        RingFlowTheme {
          StoryPreviewDialog(
            story = story1,
            language = AppLanguage.AR,
            strings = strings,
            onDismiss = { dismissed = true },
            allStories = listOf(story1, story2),
            onStoryViewed = { viewed.add(it) },
          )
        }
      }
    }

    composeRule.onNodeWithTag("story_preview_dialog").assertIsDisplayed()
    composeRule.waitUntil(timeoutMillis = 3_000L) {
      composeRule.onAllNodesWithTag("story_missing_image_fallback").fetchSemanticsNodes().isNotEmpty()
    }
    composeRule.onNodeWithTag("story_missing_image_fallback").assertIsDisplayed()
    // Prev/Next buttons and labels must be completely removed
    composeRule.onAllNodesWithTag("story_viewer_next_btn").assertCountEquals(0)
    composeRule.onAllNodesWithTag("story_viewer_prev_btn").assertCountEquals(0)
    composeRule.onAllNodesWithText(strings.storyNextAction).assertCountEquals(0)
    composeRule.onAllNodesWithText(strings.storyPreviousAction).assertCountEquals(0)

    // Arabic RTL: Right = Next, Left = Previous
    composeRule.onNodeWithTag("story_viewer_tap_right").performClick()
    composeRule.onAllNodesWithText("القصة الثانية").assertCountEquals(2)
    composeRule.onNodeWithTag("story_viewer_counter").assertIsDisplayed()
    // Boundary: tapping Right at last story stays safely on last story
    composeRule.onNodeWithTag("story_viewer_tap_right").performClick()
    composeRule.onAllNodesWithText("القصة الثانية").assertCountEquals(2)
    // Tapping Left returns to first story
    composeRule.onNodeWithTag("story_viewer_tap_left").performClick()
    composeRule.onAllNodesWithText("القصة الأولى").assertCountEquals(2)
    // Boundary: tapping Left at first story stays safely on first story
    composeRule.onNodeWithTag("story_viewer_tap_left").performClick()
    composeRule.onAllNodesWithText("القصة الأولى").assertCountEquals(2)

    // Close button does not conflict with side tap zones
    composeRule.onNodeWithTag("story_preview_close_btn").performClick()
    assertTrue(dismissed)
    assertTrue(viewed.contains("str_nav_1"))
    assertTrue(viewed.contains("str_nav_2"))
  }

  @Test
  fun composeUi_storyViewerTurkishLtr_reversesSideTapNavigationAndCloseDoesNotConflict() {
    val now = System.currentTimeMillis()
    val todayIso = RegistrationDateCalculator.todayIso()
    val trStrings = localizedStrings(AppLanguage.TR)
    val story1 =
      sampleActiveStory(todayIso).copy(
        id = "str_tr_1",
        title = BilingualText("الأولى", "Birinci Hikaye"),
        authorDisplayName = "Koç Ali",
        imageUri = null,
        useGymHeroImage = false,
        createdAtEpochMs = now - 60_000L,
        expiresAtEpochMs = now + STORY_TTL_24H_MS,
      )
    val story2 =
      sampleActiveStory(todayIso).copy(
        id = "str_tr_2",
        title = BilingualText("الثانية", "İkinci Hikaye"),
        authorDisplayName = "Öğrenci Ayşe",
        imageUri = null,
        useGymHeroImage = false,
        createdAtEpochMs = now - 30_000L,
        expiresAtEpochMs = now + STORY_TTL_24H_MS,
      )
    val viewed = mutableListOf<String>()
    var dismissed = false

    composeRule.setContent {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        RingFlowTheme {
          StoryPreviewDialog(
            story = story1,
            language = AppLanguage.TR,
            strings = trStrings,
            onDismiss = { dismissed = true },
            allStories = listOf(story1, story2),
            onStoryViewed = { viewed.add(it) },
          )
        }
      }
    }

    composeRule.onNodeWithTag("story_preview_dialog").assertIsDisplayed()
    composeRule.onAllNodesWithText(trStrings.storyNextAction).assertCountEquals(0)
    composeRule.onAllNodesWithText(trStrings.storyPreviousAction).assertCountEquals(0)

    // Turkish LTR: Left = Next, Right = Previous
    composeRule.onNodeWithTag("story_viewer_tap_left").performClick()
    composeRule.onNodeWithText("İkinci Hikaye").assertIsDisplayed()
    assertFalse(dismissed)

    // Boundary: tapping Left at last story stays safely on last story
    composeRule.onNodeWithTag("story_viewer_tap_left").performClick()
    composeRule.onNodeWithText("İkinci Hikaye").assertIsDisplayed()

    // Tapping Right returns to first story
    composeRule.onNodeWithTag("story_viewer_tap_right").performClick()
    composeRule.onNodeWithText("Birinci Hikaye").assertIsDisplayed()

    // Close button dismisses cleanly without advancing stories
    composeRule.onNodeWithTag("story_preview_close_btn").performClick()
    assertTrue(dismissed)
    assertTrue(viewed.contains("str_tr_1"))
    assertTrue(viewed.contains("str_tr_2"))
  }

  @Test
  fun composeUi_managerPublishingSettingsCard_andPendingApprovalFilter() {
    val todayIso = RegistrationDateCalculator.todayIso()
    val strings = localizedStrings(AppLanguage.AR)
    val pending =
      sampleActiveStory(todayIso).copy(
        id = "str_pend_1",
        title = BilingualText("قصة بانتظار المراجعة", "Onay Bekleyen Hikaye"),
        status = StoryPublishStatus.PENDING_APPROVAL,
        expiresAtEpochMs = 0L,
      )
    val mgrState =
      AcademyUiState(
        isSetupComplete = true,
        isLoggedIn = true,
        currentRole = UserRole.MANAGER,
        language = AppLanguage.AR,
        stories = listOf(sampleActiveStory(todayIso), pending),
        storyPublishingSettings =
          StoryPublishingSettings(
            centerId = centerId,
            coachMode = StoryPublishMode.DIRECT_PUBLISH,
            studentMode = StoryPublishMode.REQUIRES_APPROVAL,
          ),
      )

    composeRule.setContent {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        RingFlowTheme {
          StoriesScreen(state = mgrState, strings = strings, onSelectStory = {})
        }
      }
    }

    composeRule.onNodeWithTag("stories_circular_strip").assertIsDisplayed()
    composeRule.onNodeWithTag("story_publishing_settings_card").assertIsDisplayed()
    composeRule.onNodeWithTag("stories_screen_list").performScrollToNode(hasTestTag("stories_filter_pending"))
    composeRule.onNodeWithTag("stories_filter_pending").performClick()
    composeRule.onNodeWithTag("stories_screen_list").performScrollToNode(hasTestTag("story_card_str_pend_1"))
    composeRule.onNodeWithTag("story_card_str_pend_1").assertIsDisplayed()
    composeRule.onNodeWithTag("stories_screen_list").performTouchInput { swipeUp() }
    composeRule.onNodeWithTag("story_approve_btn_str_pend_1").assertIsDisplayed()
  }
}
