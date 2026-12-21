package com.example

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.os.Looper
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.LayoutDirection
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.SampleAcademyData
import com.example.data.local.AcademyDatabase
import com.example.data.local.AcademyEntity
import com.example.data.preferences.AppPreferencesRepository
import com.example.data.repository.AuthException
import com.example.data.repository.AuthFailureReason
import com.example.data.repository.LocalCoachRepository
import com.example.data.repository.LocalSessionAuthRepository
import com.example.data.repository.OfflineFirstAcademyRepository
import com.example.data.repository.UnconfiguredCloudSyncGateway
import com.example.domain.CoachDeleteOutcome
import com.example.domain.CoachErrorCode
import com.example.domain.CoachOperationException
import com.example.domain.CourseErrorCode
import com.example.domain.CourseOperationException
import com.example.domain.PasswordSecurity
import com.example.localization.localizedStrings
import com.example.model.AppLanguage
import com.example.model.BilingualText
import com.example.model.CoachAccountStatus
import com.example.model.CoachAssignmentTargetType
import com.example.model.CourseDiscipline
import com.example.model.CourseStatus
import com.example.model.LogoPreset
import com.example.model.UserRole
import com.example.ui.components.CourseDetailsModal
import com.example.ui.screens.manager.CoachesScreen
import com.example.ui.theme.RingFlowTheme
import com.example.ui.viewmodel.AcademyUiState
import com.example.ui.viewmodel.CoachViewModel
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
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
class CoachAndCourseManagementRobolectricTest {

  @get:Rule val composeRule = createComposeRule()

  private lateinit var context: Context
  private lateinit var tempDir: File
  private lateinit var dbFile: File
  private lateinit var prefsFile: File
  private lateinit var db: AcademyDatabase
  private lateinit var academyRepo: OfflineFirstAcademyRepository
  private lateinit var coachRepo: LocalCoachRepository
  private lateinit var prefsRepo: AppPreferencesRepository
  private lateinit var authRepo: LocalSessionAuthRepository
  private lateinit var prefsScope: CoroutineScope

  private val centerId = SampleAcademyData.DEFAULT_CENTER_ID

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    tempDir = File(context.cacheDir, "coach_course_test_${System.nanoTime()}").apply { mkdirs() }
    dbFile = File(tempDir, "coach_course.db")
    prefsFile = File(tempDir, "coach_prefs.preferences_pb")
    db = openDatabase()
    academyRepo = OfflineFirstAcademyRepository(db)
    coachRepo = LocalCoachRepository(db)
    prefsScope = CoroutineScope(Dispatchers.IO + Job())
    prefsRepo =
      AppPreferencesRepository(
        PreferenceDataStoreFactory.create(scope = prefsScope, produceFile = { prefsFile }),
      )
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
    prefsScope.cancel()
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

  private fun coachErrorOf(res: Result<*>): CoachErrorCode? =
    (res.exceptionOrNull() as? CoachOperationException)?.code

  private fun courseErrorOf(res: Result<*>): CourseErrorCode? =
    (res.exceptionOrNull() as? CourseOperationException)?.code

  private fun authErrorOf(res: Result<*>): AuthFailureReason? =
    (res.exceptionOrNull() as? AuthException)?.reason

  // Scenarios 1, 2, 3, 4: Coach CRUD, per-center username uniqueness, cross-center repeatability, PBKDF2 hashing
  @Test
  fun coachAccount_creation_perAcademyUsernameUniqueness_andPbkdf2Hashing(): Unit = runBlocking {
    academyRepo.ensureSeeded()

    // Scenario 1 & 4: Create coach with PBKDF2 password hashing and mustChangePassword = true
    val managerActor = com.example.model.SessionActor("usr_mgr_test", UserRole.MANAGER, centerId, null, "المدير")
    val createdRes =
      coachRepo.createCoach(
        actor = managerActor,
        centerId = centerId,
        name = BilingualText("كابتن طارق", "Antrenör Tarık"),
        username = "coach_tarik",
        rawPassword = "CoachPass#2026",
        specialty = CourseDiscipline.BOXING,
        phone = "05351112299",
        mustChangePassword = true,
      )
    assertTrue(createdRes.isSuccess)
    val created = createdRes.getOrThrow()
    assertEquals(CoachAccountStatus.ACTIVE, created.status)
    assertTrue(created.mustChangePassword)
    assertNotNull(created.userId)

    val userEntity = db.coreDao().getUser(centerId, created.userId!!)!!
    assertEquals(UserRole.COACH, userEntity.role)
    assertNotEquals("CoachPass#2026", userEntity.passwordHash)
    assertTrue(userEntity.passwordSalt.isNotBlank())
    assertTrue(
      PasswordSecurity.verifyPassword(
        "CoachPass#2026",
        userEntity.passwordSalt,
        userEntity.passwordHash,
      ),
    )

    // Scenario 2: Duplicate username in same academy rejected
    val dupRes =
      coachRepo.createCoach(
        actor = managerActor,
        centerId = centerId,
        name = BilingualText("كابتن آخر", "Diğer Koç"),
        username = "coach_tarik",
        rawPassword = "AnotherPass#2026",
        specialty = CourseDiscipline.KICKBOXING,
      )
    assertEquals(CoachErrorCode.USERNAME_TAKEN, coachErrorOf(dupRes))

    // Whitespace / short username rejected
    val badUsername =
      coachRepo.createCoach(
        actor = managerActor,
        centerId = centerId,
        name = BilingualText("اسم", "İsim"),
        username = "bad user",
        rawPassword = "AnotherPass#2026",
        specialty = CourseDiscipline.KICKBOXING,
      )
    assertEquals(CoachErrorCode.EMPTY_USERNAME, coachErrorOf(badUsername))

    // Scenario 3: Same username allowed in a second academy (ctr_second)
    db.coreDao().upsertAcademy(
      AcademyEntity(
        centerId = "ctr_second",
        nameAr = "أكاديمية ثانية",
        nameTr = "İkinci Akademi",
        taglineAr = "شعار",
        taglineTr = "Slogan",
        cityAr = "أنقرة",
        cityTr = "Ankara",
        phone = "05359998877",
        currencySymbol = "₺",
        logoPreset = LogoPreset.BOXING_SHIELD,
        customLogoUri = null,
      ),
    )
    val secondManagerActor = com.example.model.SessionActor("usr_mgr_second", UserRole.MANAGER, "ctr_second", null, "المدير 2")
    val secondAcademyCoach =
      coachRepo.createCoach(
        actor = secondManagerActor,
        centerId = "ctr_second",
        name = BilingualText("مدرب فرع 2", "Şube 2 Antrenör"),
        username = "coach_tarik",
        rawPassword = "BranchPass#2026",
        specialty = CourseDiscipline.KICKBOXING,
      )
    assertTrue(secondAcademyCoach.isSuccess)
    assertEquals("ctr_second", secondAcademyCoach.getOrThrow().centerId)
  }

  // Scenarios 5, 6, 7, 8, 9: Coach photo update, suspend/reactivate, archive, safe delete, force password change
  @Test
  fun coachLifecycle_photoUpdate_suspendArchiveLoginRejection_safeDelete_andForcePasswordChange(): Unit = runBlocking {
    academyRepo.ensureSeeded()

    // Create two coaches: one unlinked, one linked to a course
    val managerActor = com.example.model.SessionActor("usr_mgr_test", UserRole.MANAGER, centerId, null, "المدير")
    val unlinkedCoach =
      coachRepo.createCoach(
        actor = managerActor,
        centerId = centerId,
        name = BilingualText("مدرب مستقل", "Bağımsız Koç"),
        username = "coach_unlinked",
        rawPassword = "TempPass#11",
        specialty = CourseDiscipline.CONDITIONING,
        phone = "05352223344",
      ).getOrThrow()

    val linkedCoach =
      coachRepo.createCoach(
        actor = managerActor,
        centerId = centerId,
        name = BilingualText("مدرب مرتبط", "Bağlı Koç"),
        username = "coach_linked",
        rawPassword = "TempPass#22",
        specialty = CourseDiscipline.KICKBOXING,
        phone = "05352223355",
        mustChangePassword = true,
      ).getOrThrow()

    // Scenario 9: Coach login succeeds with mustChangePassword = true, then changePassword clears it
    val firstLogin = authRepo.login(centerId, UserRole.COACH, "coach_linked", "TempPass#22")
    assertTrue(firstLogin.isSuccess)
    val loggedUser = firstLogin.getOrThrow()
    assertTrue(loggedUser.mustChangePassword)

    // Same password rejected
    val samePwdErr = authRepo.changePasswordForUser(centerId, loggedUser.userId, "TempPass#22", "TempPass#22")
    assertEquals(AuthFailureReason.SAME_AS_OLD_PASSWORD, authErrorOf(samePwdErr))

    val changedRes = authRepo.changePasswordForUser(centerId, loggedUser.userId, "CoachNew#2026", "CoachNew#2026")
    assertTrue(changedRes.isSuccess)
    assertFalse(changedRes.getOrThrow().mustChangePassword)

    // Scenario 6: Suspend coach -> login blocked with ACCOUNT_SUSPENDED -> reactivate -> login succeeds
    assertTrue(coachRepo.setCoachStatus(managerActor, centerId, linkedCoach.coachId, CoachAccountStatus.SUSPENDED).isSuccess)
    val suspendedLogin = authRepo.login(centerId, UserRole.COACH, "coach_linked", "CoachNew#2026")
    assertEquals(AuthFailureReason.ACCOUNT_SUSPENDED, authErrorOf(suspendedLogin))

    assertTrue(coachRepo.setCoachStatus(managerActor, centerId, linkedCoach.coachId, CoachAccountStatus.ACTIVE).isSuccess)
    assertTrue(authRepo.login(centerId, UserRole.COACH, "coach_linked", "CoachNew#2026").isSuccess)

    // Scenario 5: Update coach photo -> reflected automatically on linked course snapshot
    val tempPhoto = File(tempDir, "coach_linked.jpg").apply { writeBytes(byteArrayOf(1, 2, 3)) }
    val course =
      academyRepo.saveCourseFull(
        centerId = centerId,
        title = BilingualText("كورس الملاكمة المتقدم", "İleri Boks Kursu"),
        discipline = CourseDiscipline.BOXING,
        coachId = linkedCoach.coachId,
        level = BilingualText("متقدم", "İleri"),
        scheduleSummary = BilingualText("أحد • ثلاثاء | 19:00", "Paz • Sal | 19:00"),
        capacity = 20,
        monthlyPrice = 2500,
      ).getOrThrow()

    assertTrue(coachRepo.updateCoachPhoto(managerActor, centerId, linkedCoach.coachId, tempPhoto.absolutePath).isSuccess)
    val snapAfterPhoto = academyRepo.observeCenterSnapshot(centerId, "").first()
    val updatedCourseItem = snapAfterPhoto.courses.first { it.id == course.courseId }
    assertEquals(tempPhoto.absolutePath, updatedCourseItem.coach?.photoUri)

    // Scenario 8a: Safe delete unlinked coach -> permanently DELETED
    val deleteUnlinked = coachRepo.deleteCoachSafe(managerActor, centerId, unlinkedCoach.coachId)
    assertEquals(CoachDeleteOutcome.DELETED, deleteUnlinked.getOrThrow())
    assertNull(db.coachDao().getCoachById(centerId, unlinkedCoach.coachId))

    // Scenario 8b & 7: Safe delete linked coach -> automatically ARCHIVED & login rejected with ACCOUNT_ARCHIVED
    val deleteLinked = coachRepo.deleteCoachSafe(managerActor, centerId, linkedCoach.coachId)
    assertEquals(CoachDeleteOutcome.ARCHIVED_DUE_TO_LINKS, deleteLinked.getOrThrow())
    val archivedCoach = db.coachDao().getCoachById(centerId, linkedCoach.coachId)
    assertEquals(CoachAccountStatus.ARCHIVED, archivedCoach?.status)
    assertNotNull(db.coreDao().getCourse(centerId, course.courseId))

    val archivedLogin = authRepo.login(centerId, UserRole.COACH, "coach_linked", "CoachNew#2026")
    assertEquals(AuthFailureReason.ACCOUNT_ARCHIVED, authErrorOf(archivedLogin))
  }

  // Scenarios 10, 11, 12: Full Course CRUD, inactive coach rejection, immutable courseId & assignment history
  @Test
  fun courseManagement_immutableId_activeCoachValidation_andAssignmentHistory(): Unit = runBlocking {
    academyRepo.ensureSeeded()

    val managerActor = com.example.model.SessionActor("usr_mgr_test", UserRole.MANAGER, centerId, null, "المدير")
    val coach1 =
      coachRepo.createCoach(
        actor = managerActor,
        centerId = centerId,
        name = BilingualText("مدرب 1", "Koç 1"),
        username = "c_one",
        rawPassword = "Pass#1001",
        specialty = CourseDiscipline.KICKBOXING,
      ).getOrThrow()
    val coach2 =
      coachRepo.createCoach(
        actor = managerActor,
        centerId = centerId,
        name = BilingualText("مدرب 2", "Koç 2"),
        username = "c_two",
        rawPassword = "Pass#1002",
        specialty = CourseDiscipline.KICKBOXING,
      ).getOrThrow()
    val suspendedCoach =
      coachRepo.createCoach(
        actor = managerActor,
        centerId = centerId,
        name = BilingualText("مدرب موقوف", "Askıda Koç"),
        username = "c_susp",
        rawPassword = "Pass#1003",
        specialty = CourseDiscipline.KICKBOXING,
        status = CoachAccountStatus.SUSPENDED,
      ).getOrThrow()

    // Cannot assign SUSPENDED coach when creating a course (Scenario 11)
    val badAssign =
      academyRepo.saveCourseFull(
        centerId = centerId,
        title = BilingualText("دورة اختبار", "Test Kursu"),
        discipline = CourseDiscipline.KICKBOXING,
        coachId = suspendedCoach.coachId,
        level = BilingualText("مبتدئ", "Başlangıç"),
        scheduleSummary = BilingualText("18:00", "18:00"),
        capacity = 15,
        monthlyPrice = 1800,
      )
    assertEquals(CourseErrorCode.COACH_NOT_ACTIVE, courseErrorOf(badAssign))

    // Create valid course (Scenario 10)
    val created =
      academyRepo.saveCourseFull(
        centerId = centerId,
        title = BilingualText("كيك بوكسينغ النخبة", "Elit Kickboks"),
        discipline = CourseDiscipline.KICKBOXING,
        coachId = coach1.coachId,
        level = BilingualText("متوسط", "Orta"),
        scheduleSummary = BilingualText("سبت • إثنين | 19:00", "Cmt • Pzt | 19:00"),
        capacity = 18,
        monthlyPrice = 2400,
        description = BilingualText("تدريب احترافي", "Profesyonel eğitim"),
        durationMonths = 2,
        ageGroup = BilingualText("16+", "16+"),
        isPublishedForEnrollment = true,
        allowWaitlist = false,
      ).getOrThrow()

    // Edit course & reassign coach -> immutable courseId preserved & CoachAssignmentHistory recorded (Scenario 12)
    val edited =
      academyRepo.saveCourseFull(
        centerId = centerId,
        existingCourseId = created.courseId,
        title = BilingualText("كيك بوكسينغ النخبة المعدّل", "Güncel Elit Kickboks"),
        discipline = CourseDiscipline.KICKBOXING,
        coachId = coach2.coachId,
        level = BilingualText("متقدم", "İleri"),
        scheduleSummary = BilingualText("سبت • إثنين | 20:00", "Cmt • Pzt | 20:00"),
        capacity = 24,
        monthlyPrice = 2600,
        reasonForCoachChange = "تغطية الفترة المسائية",
        performedBy = "mgr_001",
      ).getOrThrow()
    assertEquals(created.courseId, edited.courseId)
    assertEquals(coach2.coachId, edited.coachId)

    // Assign suspended coach via assignCoachToTarget fails too
    val directAssignSuspended =
      academyRepo.assignCoachToTarget(
        centerId = centerId,
        targetType = CoachAssignmentTargetType.COURSE,
        targetId = created.courseId,
        newCoachId = suspendedCoach.coachId,
      )
    assertEquals(CourseErrorCode.COACH_NOT_ACTIVE, courseErrorOf(directAssignSuspended))

    val history = coachRepo.observeAssignmentHistory(centerId).first()
    val record = history.firstOrNull { it.targetId == created.courseId }
    assertNotNull(record)
    assertEquals(coach1.coachId, record?.previousCoachId)
    assertEquals(coach2.coachId, record?.newCoachId)
    assertEquals("تغطية الفترة المسائية", record?.reason)

    // Pause and Archive status toggles
    val paused =
      academyRepo.setCourseStatus(centerId, created.courseId, CourseStatus.PAUSED, false).getOrThrow()
    assertEquals(CourseStatus.PAUSED, paused.status)
    assertFalse(paused.isPublishedForEnrollment)
  }

  // Scenarios 13, 14, 15: CourseDetailsModal circular coach photo, live coach update, unassigned fallback, RTL & LTR
  @Test
  fun composeUi_courseDetailsModal_showsResponsibleCoachCircularPhoto_andUnassignedFallback(): Unit = runBlocking {
    academyRepo.ensureSeeded()
    val snap = academyRepo.observeCenterSnapshot(centerId, "").first()
    val firstCourse = snap.courses.first()
    val unassignedCourse =
      firstCourse.copy(
        course = firstCourse.course.copy(coachId = ""),
        coach = null,
      )

    var currentItem by mutableStateOf(firstCourse)
    var currentLang by mutableStateOf(AppLanguage.AR)
    var clickedCoachId by mutableStateOf<String?>(null)

    composeRule.setContent {
      val strings = localizedStrings(currentLang)
      val dir = if (currentLang == AppLanguage.AR) LayoutDirection.Rtl else LayoutDirection.Ltr
      CompositionLocalProvider(LocalLayoutDirection provides dir) {
        RingFlowTheme {
          CourseDetailsModal(
            courseItem = currentItem,
            coaches = snap.coaches,
            groups = snap.groups,
            assignmentHistory = snap.coachAssignmentHistory,
            language = currentLang,
            currencySymbol = snap.profile.currencySymbol,
            strings = strings,
            canEditCourse = true,
            canViewCoachProfile = true,
            onOpenCoachProfile = { coach -> clickedCoachId = coach.coachId },
            onDismiss = {},
          )
        }
      }
    }

    composeRule.waitForIdle()
    val arStrings = localizedStrings(AppLanguage.AR)
    composeRule.onNode(hasScrollToNodeAction()).performScrollToIndex(2)
    composeRule.waitForIdle()
    composeRule.onNodeWithText(arStrings.responsibleCoachTitle).assertIsDisplayed()
    val expectedCoachId = firstCourse.course.coachId
    composeRule
      .onNodeWithTag("course_detail_coach_photo_$expectedCoachId", useUnmergedTree = true)
      .assertIsDisplayed()

    // Tap coach details button -> opens coach profile callback
    composeRule.onNodeWithTag("course_detail_view_coach_btn").performClick()
    composeRule.waitForIdle()
    assertEquals(expectedCoachId, clickedCoachId)

    // Switch to unassigned course -> displays "لم يُحدد مدرب بعد" cleanly
    currentItem = unassignedCourse
    composeRule.waitForIdle()
    composeRule.onNode(hasScrollToNodeAction()).performScrollToIndex(2)
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("course_detail_no_coach_label").assertIsDisplayed()
    composeRule.onNodeWithText(arStrings.noCoachAssignedLabel).assertIsDisplayed()

    // Switch to Turkish LTR -> displays "Sorumlu Antrenör" and fallback
    currentItem = firstCourse
    currentLang = AppLanguage.TR
    composeRule.waitForIdle()
    val trStrings = localizedStrings(AppLanguage.TR)
    composeRule.onNode(hasScrollToNodeAction()).performScrollToIndex(2)
    composeRule.waitForIdle()
    composeRule.onNodeWithText(trStrings.responsibleCoachTitle).assertIsDisplayed()
  }

  // Scenarios 1, 5, 6, 8 via CoachesScreen Compose UI
  @Test
  fun composeUi_coachesScreen_createSearchFilterAndInspectCoach(): Unit = runBlocking {
    academyRepo.ensureSeeded()
    val snap = academyRepo.observeCenterSnapshot(centerId, "").first()
    val coachViewModel = CoachViewModel(coachRepo)
    var uiState by mutableStateOf(
      AcademyUiState(
        activeCenterId = centerId,
        activeUserId = "usr_mgr_test",
        isLoggedIn = true,
        currentRole = UserRole.MANAGER,
        language = AppLanguage.AR,
        profile = snap.profile,
        coaches = snap.coaches,
        courses = snap.courses,
        groups = snap.groups,
        schedule = snap.schedule,
        students = snap.students,
      ),
    )

    composeRule.setContent {
      val strings = localizedStrings(AppLanguage.AR)
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        RingFlowTheme {
          CoachesScreen(
            state = uiState,
            strings = strings,
            coachViewModel = coachViewModel,
          )
        }
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("add_coach_fab").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("coach_name_ar_input").performScrollTo().performTextInput("كابتن فهد")
    composeRule.onNodeWithTag("coach_username_input").performScrollTo().performTextInput("fahad_coach")
    composeRule.onNodeWithTag("coach_password_input").performScrollTo().performTextInput("Fahad#2026")
    composeRule.onNodeWithTag("coach_form_submit_btn").performClick()

    val dl = System.currentTimeMillis() + 5_000L
    while (System.currentTimeMillis() < dl) {
      shadowOf(Looper.getMainLooper()).idle()
      composeRule.waitForIdle()
      if (db.coachDao().observeCoaches(centerId).first().any { it.nameAr == "كابتن فهد" }) break
      kotlinx.coroutines.delay(25L)
    }

    // Sync updated coaches list from Room
    val refreshed = academyRepo.observeCenterSnapshot(centerId, "").first()
    uiState = uiState.copy(coaches = refreshed.coaches)
    composeRule.waitForIdle()

    assertTrue(refreshed.coaches.any { it.username == "fahad_coach" })
    composeRule.onNodeWithTag("coaches_search_input").performTextInput("fahad_coach")
    composeRule.waitForIdle()
    val newCoach = refreshed.coaches.first { it.username == "fahad_coach" }
    composeRule.onNodeWithTag("coaches_list").performScrollToNode(hasTestTag("coach_card_${newCoach.coachId}"))
    composeRule.waitForIdle()
    assertTrue(composeRule.onAllNodesWithText("كابتن فهد").fetchSemanticsNodes().isNotEmpty())
  }

  // Scenario 16: Non-destructive v4 -> v5 Room SQLite migration test
  @Test
  fun migration4To5_preservesAllExistingV4Data_andCreatesV5CoachAndEnrollmentTables(): Unit = runBlocking {
    val migFile = File(tempDir, "legacy_v4.db")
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
        "CREATE TABLE IF NOT EXISTS `qr_tokens` (`tokenId` TEXT NOT NULL, `centerId` TEXT NOT NULL, `tokenType` TEXT NOT NULL, `tokenHash` TEXT NOT NULL, `status` TEXT NOT NULL, `courseId` TEXT, `sessionId` TEXT, `issuedAtEpochMs` INTEGER NOT NULL, `revokedAtEpochMs` INTEGER, `issuedBy` TEXT NOT NULL, PRIMARY KEY(`tokenId`), FOREIGN KEY(`centerId`) REFERENCES `academies`(`centerId`) ON UPDATE NO ACTION ON DELETE RESTRICT, FOREIGN KEY(`courseId`) REFERENCES `courses`(`courseId`) ON UPDATE NO ACTION ON DELETE SET NULL, FOREIGN KEY(`sessionId`) REFERENCES `schedule_sessions`(`sessionId`) ON UPDATE NO ACTION ON DELETE SET NULL)",
      )
      raw.execSQL("CREATE INDEX IF NOT EXISTS `index_qr_tokens_centerId` ON `qr_tokens` (`centerId`)")
      raw.execSQL("CREATE INDEX IF NOT EXISTS `index_qr_tokens_courseId` ON `qr_tokens` (`courseId`)")
      raw.execSQL("CREATE INDEX IF NOT EXISTS `index_qr_tokens_sessionId` ON `qr_tokens` (`sessionId`)")
      raw.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_qr_tokens_centerId_tokenHash` ON `qr_tokens` (`centerId`, `tokenHash`)")
      raw.execSQL("CREATE INDEX IF NOT EXISTS `index_qr_tokens_centerId_tokenType_status` ON `qr_tokens` (`centerId`, `tokenType`, `status`)")

      raw.execSQL(
        "CREATE TABLE IF NOT EXISTS `academy_attendance_logs` (`attendanceId` TEXT NOT NULL, `centerId` TEXT NOT NULL, `studentId` TEXT NOT NULL, `enrollmentId` TEXT, `courseId` TEXT, `sessionId` TEXT, `dateIso` TEXT NOT NULL, `checkInTime` TEXT NOT NULL, `checkInEpochMs` INTEGER NOT NULL, `checkOutTime` TEXT, `checkOutEpochMs` INTEGER, `status` TEXT NOT NULL, `studentNameSnapshotAr` TEXT NOT NULL, `studentNameSnapshotTr` TEXT NOT NULL, `courseNameSnapshotAr` TEXT, `courseNameSnapshotTr` TEXT, `checkInTokenId` TEXT, `checkOutTokenId` TEXT, `openLockKey` TEXT, `updatedAtEpochMs` INTEGER, `updatedBy` TEXT, `correctionReason` TEXT, PRIMARY KEY(`attendanceId`), FOREIGN KEY(`centerId`) REFERENCES `academies`(`centerId`) ON UPDATE NO ACTION ON DELETE RESTRICT, FOREIGN KEY(`studentId`) REFERENCES `students`(`studentId`) ON UPDATE NO ACTION ON DELETE RESTRICT)",
      )
      raw.execSQL("CREATE INDEX IF NOT EXISTS `index_academy_attendance_logs_centerId` ON `academy_attendance_logs` (`centerId`)")
      raw.execSQL("CREATE INDEX IF NOT EXISTS `index_academy_attendance_logs_centerId_dateIso` ON `academy_attendance_logs` (`centerId`, `dateIso`)")
      raw.execSQL("CREATE INDEX IF NOT EXISTS `index_academy_attendance_logs_centerId_studentId` ON `academy_attendance_logs` (`centerId`, `studentId`)")
      raw.execSQL("CREATE INDEX IF NOT EXISTS `index_academy_attendance_logs_studentId` ON `academy_attendance_logs` (`studentId`)")
      raw.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_academy_attendance_logs_openLockKey` ON `academy_attendance_logs` (`openLockKey`)")

      raw.execSQL(
        "CREATE TABLE IF NOT EXISTS `attendance_audit_logs` (`auditId` TEXT NOT NULL, `centerId` TEXT NOT NULL, `attendanceId` TEXT NOT NULL, `studentId` TEXT NOT NULL, `scope` TEXT NOT NULL, `actionType` TEXT NOT NULL, `oldStatus` TEXT NOT NULL, `newStatus` TEXT NOT NULL, `oldCheckInTime` TEXT NOT NULL, `newCheckInTime` TEXT NOT NULL, `oldCheckOutTime` TEXT, `newCheckOutTime` TEXT, `reason` TEXT NOT NULL, `performedBy` TEXT NOT NULL, `createdAtEpochMs` INTEGER NOT NULL, PRIMARY KEY(`auditId`), FOREIGN KEY(`centerId`) REFERENCES `academies`(`centerId`) ON UPDATE NO ACTION ON DELETE RESTRICT, FOREIGN KEY(`studentId`) REFERENCES `students`(`studentId`) ON UPDATE NO ACTION ON DELETE RESTRICT)",
      )
      raw.execSQL("CREATE INDEX IF NOT EXISTS `index_attendance_audit_logs_centerId` ON `attendance_audit_logs` (`centerId`)")
      raw.execSQL("CREATE INDEX IF NOT EXISTS `index_attendance_audit_logs_attendanceId` ON `attendance_audit_logs` (`attendanceId`)")
      raw.execSQL("CREATE INDEX IF NOT EXISTS `index_attendance_audit_logs_studentId` ON `attendance_audit_logs` (`studentId`)")

      raw.execSQL(
        "INSERT INTO academies VALUES ('ctr_v4', 'أكاديمية ج4', 'V4 Akademi', 'شعار', 'Slogan', 'إسطنبول', 'İstanbul', '05351234567', '₺', 'EMBLEM_CREST', NULL)",
      )
      raw.execSQL(
        "INSERT INTO users VALUES ('usr_v4_mgr', 'ctr_v4', 'MANAGER', 'المدير', 'Yönetici', 'admin_v4', 'h', 's', 0, 'm@v4.local', 'mgr_v4')",
      )
      raw.execSQL(
        "INSERT INTO coaches VALUES ('cch_v4', 'ctr_v4', NULL, 'مدرب ج4', 'V4 Koç', 'KICKBOXING', '05350000011')",
      )
      raw.execSQL(
        "INSERT INTO students VALUES ('stu_v4', 'ctr_v4', NULL, 'يوسف ج4', 'Yusuf V4', 'أحمد', 'سلمى', '2003-04-12', 'MALE', '22334455667', 'SYR', NULL, '05350000022', NULL, NULL, 'TR', 'Ist', 'Fatih', 'St 2', NULL, NULL, NULL, 'Ahmed', '05350000023', 1, 23, 'متقدم', 'Ileri', 'cch_v4', '2026-10-01', '', '', 94, 1)",
      )
      raw.execSQL(
        "INSERT INTO courses VALUES ('crs_v4', 'ctr_v4', 'كيك بوكسينغ ج4', 'Kickboks V4', 'KICKBOXING', 'cch_v4', 'عام', 'Genel', '18:00', '18:00', 20, 2200)",
      )
      raw.execSQL(
        "INSERT INTO training_groups VALUES ('grp_v4', 'ctr_v4', 'crs_v4', 'cch_v4', 'المسائية', 'Aksam', '18:00', '18:00', 20)",
      )
      raw.execSQL(
        "INSERT INTO enrollments VALUES ('enr_v4', 'ctr_v4', 'stu_v4', 'crs_v4', 'grp_v4', 'ACTIVE', 1764547200000)",
      )
      raw.execSQL(
        "INSERT INTO subscriptions VALUES ('sub_v4', 'ctr_v4', 'stu_v4', 'crs_v4', 'enr_v4', 'خطة شهرية', 'Aylik Plan', 1, 2200, 1200, 1000, '₺', 'CASH', '', '2026-12-01', '2027-01-01', 1764547200000, 1767225600000, 20, 'ACTIVE', NULL, NULL, '', NULL, '', 0, 1764547200000, 'يوسف ج4', 'Yusuf V4')",
      )
      raw.execSQL(
        "INSERT INTO financial_transactions VALUES ('fin_v4', 'ctr_v4', 'stu_v4', 'sub_v4', 'crs_v4', 'enr_v4', 'دفعة', 'Odeme', 'اشتراك', 'Uyelik', 'INCOME', 'RECEIVED', 1200, '₺', 'CASH', '', '2026-12-01', '2026-12-01', '2026-12-01', 1764547200000, 1764547200000, 'يوسف ج4', 'Yusuf V4', NULL, NULL, NULL, NULL, NULL, NULL)",
      )
      raw.execSQL(
        "INSERT INTO qr_tokens VALUES ('qr_v4', 'ctr_v4', 'ACADEMY_CHECK_IN', 'hash_v4', 'ACTIVE', NULL, NULL, 1764547200000, NULL, 'usr_v4_mgr')",
      )
      raw.execSQL(
        "INSERT INTO academy_attendance_logs VALUES ('att_v4', 'ctr_v4', 'stu_v4', NULL, NULL, NULL, '2026-12-07', '18:00', 1765044000000, NULL, NULL, 'OPEN', 'يوسف ج4', 'Yusuf V4', NULL, NULL, 'qr_v4', NULL, 'ctr_v4:stu_v4', NULL, NULL, NULL)",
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
      val migratedCoaches = migratedDb.coreDao().getCoaches("ctr_v4")
      assertEquals(1, migratedCoaches.size)
      assertEquals(CoachAccountStatus.ACTIVE, migratedCoaches.single().status)

      val migratedCourses = migratedDb.coreDao().getCourses("ctr_v4")
      assertEquals(1, migratedCourses.size)
      assertEquals(CourseStatus.ACTIVE, migratedCourses.single().status)
      assertTrue(migratedCourses.single().isPublishedForEnrollment)
      assertEquals("cch_v4", migratedCourses.single().coachId)

      val subs = migratedDb.operationsDao().getAllSubscriptionsForCenter("ctr_v4")
      assertEquals(1, subs.size)
      assertEquals(1200, subs.single().paidAmount)
      assertEquals(1000, subs.single().remainingAmount)

      val attLogs = migratedDb.attendanceDao().getAttendanceById("ctr_v4", "att_v4")
      assertNotNull(attLogs)

      val qrCount = migratedDb.attendanceDao().observeQrTokens("ctr_v4").first().size
      assertEquals(1, qrCount)

      // Verify new v5 tables work cleanly right after migration
      val migratedReqs = migratedDb.courseEnrollmentDao().observeRequestsByCenter("ctr_v4").first()
      assertTrue(migratedReqs.isEmpty())
    } finally {
      migratedDb.close()
    }
  }
}
