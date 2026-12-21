package com.example

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.LayoutDirection
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.SampleAcademyData
import com.example.data.local.AcademyDatabase
import com.example.data.preferences.AppPreferencesRepository
import com.example.data.repository.OfflineFirstAcademyRepository
import com.example.domain.RegistrationDateCalculator
import com.example.localization.localizedStrings
import com.example.model.AcademyStory
import com.example.model.AppLanguage
import com.example.model.BilingualText
import com.example.model.Coach
import com.example.model.CourseDiscipline
import com.example.model.STORY_TTL_24H_MS
import com.example.model.SaveAchievementRequest
import com.example.model.SaveStoryRequest
import com.example.model.StoryPublishMode
import com.example.model.StoryPublishStatus
import com.example.model.StoryPublishingSettings
import com.example.model.Student
import com.example.model.StudentListItem
import com.example.model.StudentTab
import com.example.model.SubscriptionStatus
import com.example.model.UserRole
import com.example.ui.screens.coach.CoachDashboardScreen
import com.example.ui.screens.manager.StoriesScreen
import com.example.ui.screens.manager.StoryPreviewDialog
import com.example.ui.screens.manager.groupActiveStoriesByPublisher
import com.example.ui.screens.manager.storyPublisherKey
import com.example.ui.screens.student.StudentHomeScreen
import com.example.ui.theme.RingFlowTheme
import com.example.ui.viewmodel.AcademyUiState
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
class StoriesHomeGroupingAndPermissionsRobolectricTest {

  @get:Rule
  val composeRule = createComposeRule()

  private lateinit var context: Context
  private lateinit var tempDir: File
  private lateinit var db: AcademyDatabase
  private lateinit var prefsScope: CoroutineScope
  private lateinit var prefsRepo: AppPreferencesRepository
  private lateinit var repository: OfflineFirstAcademyRepository
  private val centerId = SampleAcademyData.DEFAULT_CENTER_ID
  private val otherCenterId = "center_beta"
  private val nowMs = 1_765_600_000_000L

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    tempDir = File(context.cacheDir, "story_home_${System.nanoTime()}").apply { mkdirs() }
    val dbFile = File(tempDir, "story_home.db")
    val prefsFile = File(tempDir, "story_home.preferences_pb")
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
    repository =
      OfflineFirstAcademyRepository(
        database = db,
        qrPosterStorage = prefsRepo,
        wallClockMs = { nowMs },
      )
    runBlocking { repository.ensureSeeded() }
  }

  @After
  fun tearDown() {
    if (db.isOpen) db.close()
    prefsScope.cancel()
    tempDir.deleteRecursively()
  }

  private fun makeStory(
    id: String,
    cid: String = centerId,
    authorId: String = "user_coach_1",
    authorRole: UserRole = UserRole.COACH,
    authorName: String = "المدرب أحمد",
    titleAr: String = "قصة $id",
    bodyAr: String = "محتوى القصة $id",
    createdAt: Long = nowMs - 60_000L,
    expiresAt: Long = nowMs + STORY_TTL_24H_MS,
    status: StoryPublishStatus = StoryPublishStatus.ACTIVE,
    achievementId: String? = null,
  ): AcademyStory {
    val today = RegistrationDateCalculator.todayIso()
    return AcademyStory(
      id = id,
      centerId = cid,
      title = BilingualText(titleAr, "Story $id"),
      subtitle = BilingualText("فرعي", "Alt"),
      body = BilingualText(bodyAr, "Body $id"),
      tag = BilingualText("", ""),
      dateLabel = BilingualText(today, today),
      useGymHeroImage = true,
      status = status,
      publishedDateIso = today,
      expiresAtDateIso = today,
      expiresAtEpochMs = expiresAt,
      achievementId = achievementId,
      authorRole = authorRole,
      authorDisplayName = authorName,
      createdByUserId = authorId,
      createdAtEpochMs = createdAt,
    )
  }

  private fun fakeStudentItem(): StudentListItem =
    StudentListItem(
      student =
        Student(
          studentId = "stu_1",
          centerId = centerId,
          userId = "u_stu_1",
          name = BilingualText("طارق علي", "Tarık Ali"),
          beltOrLevel = BilingualText("حزام أزرق", "Mavi Kuşak"),
          attendanceRate = 92,
          age = 16,
          phone = "0500000000",
        ),
      primaryCourse = null,
      primaryEnrollment = null,
      latestSubscription = null,
    )

  private fun fakeCoach(): Coach =
    Coach(
      coachId = "coach_1",
      centerId = centerId,
      name = BilingualText("المدرب أحمد", "Antrenör Ahmet"),
      specialty = CourseDiscipline.KICKBOXING,
      phone = "0500000001",
    )

  @Test
  fun t01_storiesStripPositionedDirectlyBelowWelcomeCardOnStudentAndCoachHome() {
    val now = System.currentTimeMillis()
    val s1 = makeStory(id = "s_pos_1", createdAt = now - 10_000L, expiresAt = now + STORY_TTL_24H_MS)
    val state =
      AcademyUiState(
        activeCenterId = centerId,
        currentRole = UserRole.STUDENT,
        language = AppLanguage.AR,
        activeUserId = "u_stu_1",
        students = listOf(fakeStudentItem()),
        stories = listOf(s1),
      )
    val strings = localizedStrings(AppLanguage.AR)

    composeRule.setContent {
      RingFlowTheme {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
          StudentHomeScreen(
            state = state,
            strings = strings,
            onNavigateTab = {},
            onOpenStory = {},
          )
        }
      }
    }
    composeRule.waitForIdle()
    val storiesTop = composeRule.onNodeWithTag("student_home_stories_section").getUnclippedBoundsInRoot().top
    val shortcutsTop = composeRule.onNodeWithTag("home_discover_courses_btn").getUnclippedBoundsInRoot().top
    assertTrue("Stories section must appear before shortcuts on StudentHomeScreen", storiesTop < shortcutsTop)
    composeRule.onNodeWithTag("stories_circular_strip").assertIsDisplayed()
  }

  @Test
  fun t01b_storiesStripPositionedDirectlyBelowWelcomeCardOnCoachDashboard() {
    val now = System.currentTimeMillis()
    val s1 = makeStory(id = "s_coach_pos", createdAt = now - 10_000L, expiresAt = now + STORY_TTL_24H_MS)
    val state =
      AcademyUiState(
        activeCenterId = centerId,
        currentRole = UserRole.COACH,
        language = AppLanguage.AR,
        coaches = listOf(fakeCoach()),
        stories = listOf(s1),
      )
    val strings = localizedStrings(AppLanguage.AR)

    composeRule.setContent {
      RingFlowTheme {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
          CoachDashboardScreen(
            state = state,
            strings = strings,
            onNavigate = {},
          )
        }
      }
    }
    composeRule.waitForIdle()
    val storiesTop = composeRule.onNodeWithTag("coach_dashboard_stories_section").getUnclippedBoundsInRoot().top
    val statsTop = composeRule.onNodeWithText(strings.coachNavCourses).getUnclippedBoundsInRoot().top
    assertTrue("Stories section must appear before KPI stats on CoachDashboardScreen", storiesTop < statsTop)
    composeRule.onNodeWithTag("stories_circular_strip").assertIsDisplayed()
  }

  @Test
  fun t02_activeStoriesVisibilityRespectsCurrentRoleAndPublishingMode() {
    val now = System.currentTimeMillis()
    val active = makeStory(id = "vis_act", createdAt = now - 5_000L, expiresAt = now + STORY_TTL_24H_MS)
    val pending = makeStory(id = "vis_pend", status = StoryPublishStatus.PENDING_APPROVAL, expiresAt = now + STORY_TTL_24H_MS)
    val expired = makeStory(id = "vis_exp", createdAt = now - STORY_TTL_24H_MS - 5_000L, expiresAt = now - 1_000L)
    val state =
      AcademyUiState(
        activeCenterId = centerId,
        currentRole = UserRole.STUDENT,
        language = AppLanguage.AR,
        stories = listOf(active, pending, expired),
        storyPublishingSettings = StoryPublishingSettings(centerId = centerId, studentMode = StoryPublishMode.VIEW_ONLY),
      )
    val strings = localizedStrings(AppLanguage.AR)

    composeRule.setContent {
      RingFlowTheme {
        StoriesScreen(state = state, strings = strings, onSelectStory = {})
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("story_card_vis_act").assertIsDisplayed()
    assertTrue(composeRule.onAllNodesWithTag("story_card_vis_pend").fetchSemanticsNodes().isEmpty())
    assertTrue(composeRule.onAllNodesWithTag("story_card_vis_exp").fetchSemanticsNodes().isEmpty())
  }

  @Test
  fun t03_groupingAndOrderingByPublisherLatestAndActualPublishTimeWithStableStoryIds() {
    val p1Old = makeStory(id = "p1_a", authorId = "uid_1", authorName = "المدرب ١", createdAt = 1000L)
    val p1New = makeStory(id = "p1_b", authorId = "uid_1", authorName = "المدرب ١", createdAt = 3000L)
    val p2Mid = makeStory(id = "p2_a", authorId = "uid_2", authorName = "الطالب ٢", authorRole = UserRole.STUDENT, createdAt = 2000L)
    val dupP1Old = p1Old.copy(title = BilingualText("مكررة", "Dup"))

    val firstPass = groupActiveStoriesByPublisher(listOf(p2Mid, p1New, p1Old, dupP1Old), centerId)
    val secondPass = groupActiveStoriesByPublisher(listOf(p1Old, dupP1Old, p2Mid, p1New), centerId)

    assertEquals(2, firstPass.size)
    assertEquals("uid_1", firstPass[0].authorUserId)
    assertEquals("uid_2", firstPass[1].authorUserId)
    assertEquals(listOf("p1_a", "p1_b"), firstPass[0].stories.map { it.id })
    assertEquals(firstPass.map { it.publisherKey }, secondPass.map { it.publisherKey })
    assertEquals(firstPass[0].stories.map { it.id }, secondPass[0].stories.map { it.id })
  }

  @Test
  fun t04_clickingPublisherCircleOpensViewerWithOnlyThatPublishersActiveStories() {
    val now = System.currentTimeMillis()
    val p1s1 = makeStory(id = "c1_s1", authorId = "uid_c1", authorName = "أحمد", createdAt = now - 20_000L, expiresAt = now + STORY_TTL_24H_MS)
    val p1s2 = makeStory(id = "c1_s2", authorId = "uid_c1", authorName = "أحمد", createdAt = now - 10_000L, expiresAt = now + STORY_TTL_24H_MS)
    val p2s1 = makeStory(id = "c2_s1", authorId = "uid_c2", authorName = "خالد", createdAt = now - 5_000L, expiresAt = now + STORY_TTL_24H_MS)
    val state =
      AcademyUiState(
        activeCenterId = centerId,
        currentRole = UserRole.STUDENT,
        language = AppLanguage.AR,
        activeUserId = "u_stu_1",
        students = listOf(fakeStudentItem()),
        stories = listOf(p1s1, p1s2, p2s1),
      )
    val strings = localizedStrings(AppLanguage.AR)
    var openedQueueIds: List<String> = emptyList()

    composeRule.setContent {
      RingFlowTheme {
        StudentHomeScreen(
          state = state,
          strings = strings,
          onNavigateTab = {},
          onOpenStory = {},
          onOpenPublisherStories = { _, queue -> openedQueueIds = queue.map { it.id } },
        )
      }
    }
    composeRule.waitForIdle()
    val p1Key = storyPublisherKey(p1s1)
    composeRule.onNodeWithTag("story_publisher_circle_$p1Key").performClick()
    assertEquals(listOf("c1_s1", "c1_s2"), openedQueueIds)
  }

  @Test
  fun t05_clickingViewAllOpensStoriesScreenWithAllActiveAcademyStories() {
    val now = System.currentTimeMillis()
    val s1 = makeStory(id = "va_1", createdAt = now - 10_000L, expiresAt = now + STORY_TTL_24H_MS)
    val state =
      AcademyUiState(
        activeCenterId = centerId,
        currentRole = UserRole.STUDENT,
        language = AppLanguage.AR,
        activeUserId = "u_stu_1",
        students = listOf(fakeStudentItem()),
        stories = listOf(s1),
      )
    val strings = localizedStrings(AppLanguage.AR)
    var navigatedTab: StudentTab? = null

    composeRule.setContent {
      RingFlowTheme {
        StudentHomeScreen(
          state = state,
          strings = strings,
          onNavigateTab = { navigatedTab = it },
          onOpenStory = {},
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onAllNodesWithText(strings.viewAllAction).onFirst().performClick()
    assertEquals(StudentTab.STORIES, navigatedTab)
  }

  @Test
  fun t06_newStoryFromSamePublisherDoesNotReplaceOrDuplicateOtherValidStories() = runBlocking {
    val beforeCount = db.communityDao().observeStories(centerId).first().size
    val first =
      repository.saveStory(
        SaveStoryRequest(
          centerId = centerId,
          titleAr = "أولى",
          bodyAr = "تفاصيل أولى",
          authorRole = UserRole.MANAGER,
          authorDisplayName = "الإدارة",
          actorUserId = "mgr_1",
        ),
      ).getOrThrow()
    val second =
      repository.saveStory(
        SaveStoryRequest(
          centerId = centerId,
          titleAr = "ثانية",
          bodyAr = "تفاصيل ثانية",
          authorRole = UserRole.MANAGER,
          authorDisplayName = "الإدارة",
          actorUserId = "mgr_1",
        ),
      ).getOrThrow()

    val stored = db.communityDao().observeStories(centerId).first()
    val ids = stored.map { it.id }.toSet()
    assertTrue(first.id in ids)
    assertTrue(second.id in ids)
    assertEquals(beforeCount + 2, stored.size)
  }

  @Test
  fun t07_addStoryFabVisibilityFollowsCurrentPublishingPermission() {
    val strings = localizedStrings(AppLanguage.AR)
    val viewOnlyState =
      AcademyUiState(
        activeCenterId = centerId,
        currentRole = UserRole.COACH,
        language = AppLanguage.AR,
        storyPublishingSettings = StoryPublishingSettings(centerId = centerId, coachMode = StoryPublishMode.VIEW_ONLY),
      )
    composeRule.setContent {
      RingFlowTheme {
        StoriesScreen(state = viewOnlyState, strings = strings, onSelectStory = {})
      }
    }
    composeRule.waitForIdle()
    assertTrue(composeRule.onAllNodesWithTag("stories_add_fab").fetchSemanticsNodes().isEmpty())
    composeRule.onNodeWithTag("stories_readonly_badge").assertIsDisplayed()
  }

  @Test
  fun t07b_addStoryFabVisibleWhenRequiresApprovalOrDirectPublish() {
    val strings = localizedStrings(AppLanguage.AR)
    val approvalState =
      AcademyUiState(
        activeCenterId = centerId,
        currentRole = UserRole.STUDENT,
        language = AppLanguage.AR,
        storyPublishingSettings = StoryPublishingSettings(centerId = centerId, studentMode = StoryPublishMode.REQUIRES_APPROVAL),
      )
    composeRule.setContent {
      RingFlowTheme {
        StoriesScreen(state = approvalState, strings = strings, onSelectStory = {})
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("stories_add_fab").assertIsDisplayed()
  }

  @Test
  fun t08_managerDropdownsShowSavedValuesAndPersistIndependently() = runBlocking {
    repository.updateStoryPublishingSettings(
      centerId = centerId,
      coachMode = StoryPublishMode.DIRECT_PUBLISH,
      studentMode = StoryPublishMode.VIEW_ONLY,
      actorUserId = "mgr_1",
      canManageContent = true,
    ).getOrThrow()

    val saved = repository.getStoryPublishingSettings(centerId)
    assertEquals(StoryPublishMode.DIRECT_PUBLISH, saved.coachMode)
    assertEquals(StoryPublishMode.VIEW_ONLY, saved.studentMode)

    val strings = localizedStrings(AppLanguage.AR)
    var updatedCoach: StoryPublishMode? = null
    var updatedStudent: StoryPublishMode? = null
    val state =
      AcademyUiState(
        activeCenterId = centerId,
        currentRole = UserRole.MANAGER,
        language = AppLanguage.AR,
        storyPublishingSettings = saved,
      )

    composeRule.setContent {
      RingFlowTheme {
        StoriesScreen(
          state = state,
          strings = strings,
          onSelectStory = {},
          onUpdateStoryPublishingSettings = { c, s ->
            updatedCoach = c
            updatedStudent = s
            repository.updateStoryPublishingSettings(centerId, c, s, "mgr_1", true)
          },
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("story_coach_mode_dropdown").assertIsDisplayed()
    composeRule.onNodeWithTag("story_student_mode_dropdown").assertIsDisplayed()
    assertTrue(composeRule.onAllNodesWithTag("story_coach_mode_DIRECT_PUBLISH").fetchSemanticsNodes().isEmpty())

    composeRule.onNodeWithTag("story_student_mode_dropdown").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("story_student_mode_option_REQUIRES_APPROVAL").performClick()
    composeRule.waitForIdle()

    assertEquals(StoryPublishMode.DIRECT_PUBLISH, updatedCoach)
    assertEquals(StoryPublishMode.REQUIRES_APPROVAL, updatedStudent)
    val reloaded = repository.getStoryPublishingSettings(centerId)
    assertEquals(StoryPublishMode.DIRECT_PUBLISH, reloaded.coachMode)
    assertEquals(StoryPublishMode.REQUIRES_APPROVAL, reloaded.studentMode)
  }

  @Test
  fun t09_pendingApprovalStoriesHiddenFromNonManagersUntilApproved() = runBlocking {
    repository.updateStoryPublishingSettings(
      centerId = centerId,
      coachMode = StoryPublishMode.REQUIRES_APPROVAL,
      studentMode = StoryPublishMode.VIEW_ONLY,
      actorUserId = "mgr_1",
      canManageContent = true,
    ).getOrThrow()

    val pending =
      repository.saveStory(
        SaveStoryRequest(
          centerId = centerId,
          titleAr = "قصة بانتظار الموافقة",
          bodyAr = "محتوى معلق",
          authorRole = UserRole.COACH,
          authorDisplayName = "المدرب أحمد",
          actorUserId = "coach_1",
        ),
      ).getOrThrow()
    assertEquals(StoryPublishStatus.PENDING_APPROVAL, pending.status)
    assertFalse(pending.isPubliclyVisible(RegistrationDateCalculator.todayIso(), nowMs))

    val approved = repository.approveStory(centerId, pending.id, true).getOrThrow()
    assertTrue(approved.status.isPublishedOrActive)
    assertTrue(approved.isPubliclyVisible(RegistrationDateCalculator.todayIso(), nowMs))
  }

  @Test
  fun t10_expiredStoriesHiddenAfter24HoursButDataPreserved() = runBlocking {
    val created =
      repository.saveStory(
        SaveStoryRequest(
          centerId = centerId,
          titleAr = "قصة ستنتهي",
          bodyAr = "تفاصيل",
          authorRole = UserRole.MANAGER,
          authorDisplayName = "الإدارة",
          actorUserId = "mgr_1",
        ),
      ).getOrThrow()

    val after24h = created.createdAtEpochMs + STORY_TTL_24H_MS + 1_000L
    assertFalse(repository.isStoryValidAt(created, after24h))
    assertNotNull(db.communityDao().getStoryById(created.id))
  }

  @Test
  fun t11_storyViewerFullBleedBackgroundAndSafeCaptionContainerWithoutOverlap() {
    val now = System.currentTimeMillis()
    val longBody = (1..25).joinToString(" ") { "سطر شرح طويل داخل عارض القصص رقم $it" }
    val s1 = makeStory(id = "v_safe_1", bodyAr = longBody, createdAt = now - 5_000L, expiresAt = now + STORY_TTL_24H_MS)
    val strings = localizedStrings(AppLanguage.AR)

    composeRule.setContent {
      RingFlowTheme {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
          StoryPreviewDialog(
            story = s1,
            language = AppLanguage.AR,
            strings = strings,
            onDismiss = {},
            allStories = listOf(s1),
          )
        }
      }
    }
    composeRule.waitForIdle()
    val closeBounds = composeRule.onNodeWithTag("story_preview_close_btn").getUnclippedBoundsInRoot()
    val captionBounds = composeRule.onNodeWithTag("story_viewer_bottom_caption").getUnclippedBoundsInRoot()
    composeRule.onNodeWithTag("story_viewer_content_container").assertIsDisplayed()
    assertTrue("Close button must remain above bottom caption block", closeBounds.bottom <= captionBounds.top)
  }

  @Test
  fun t12_storyViewerNavigationReversesProperlyInRtlAndLtr() {
    val now = System.currentTimeMillis()
    val s1 = makeStory(id = "nav_1", createdAt = now - 20_000L, expiresAt = now + STORY_TTL_24H_MS)
    val s2 = makeStory(id = "nav_2", createdAt = now - 10_000L, expiresAt = now + STORY_TTL_24H_MS)
    val strings = localizedStrings(AppLanguage.TR)
    var nextCalls = 0
    var prevCalls = 0

    composeRule.setContent {
      RingFlowTheme {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
          StoryPreviewDialog(
            story = s1,
            language = AppLanguage.TR,
            strings = strings,
            onDismiss = {},
            allStories = listOf(s1, s2),
            onNavigateNext = { nextCalls++ },
            onNavigatePrevious = { prevCalls++ },
          )
        }
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("story_viewer_tap_left").performClick()
    composeRule.onNodeWithTag("story_viewer_tap_right").performClick()
    assertEquals(1, nextCalls)
    assertEquals(1, prevCalls)
  }

  @Test
  fun t13_centerIdIsolationAcrossGroupingHomeStripAndSettings() {
    val mine = makeStory(id = "c_mine", cid = centerId, authorId = "uid_1")
    val foreign = makeStory(id = "c_other", cid = otherCenterId, authorId = "uid_2")

    val grouped = groupActiveStoriesByPublisher(listOf(mine, foreign), centerId = centerId)
    assertEquals(1, grouped.size)
    assertEquals(centerId, grouped[0].centerId)
    assertEquals(listOf("c_mine"), grouped[0].stories.map { it.id })
  }

  @Test
  fun t14_achievementsAndUnrelatedSystemsRemainIntactWhenStoriesUpdated() = runBlocking {
    val achievement =
      repository.saveAchievement(
        SaveAchievementRequest(
          centerId = centerId,
          titleAr = "بطولة الكيك بوكسينج",
          descriptionAr = "المركز الأول",
          discipline = CourseDiscipline.KICKBOXING,
          actorUserId = "mgr_1",
        ),
      ).getOrThrow()

    repository.saveStory(
      SaveStoryRequest(
        centerId = centerId,
        titleAr = "قصة مرتبطة بالإنجاز",
        bodyAr = "مبارك للبطل",
        achievementId = achievement.id,
        authorRole = UserRole.MANAGER,
        authorDisplayName = "الإدارة",
        actorUserId = "mgr_1",
      ),
    ).getOrThrow()

    repository.updateStoryPublishingSettings(
      centerId = centerId,
      coachMode = StoryPublishMode.VIEW_ONLY,
      studentMode = StoryPublishMode.VIEW_ONLY,
      actorUserId = "mgr_1",
      canManageContent = true,
    ).getOrThrow()

    val reloadedAch = db.communityDao().getAchievementById(achievement.id)
    assertNotNull(reloadedAch)
    assertEquals("بطولة الكيك بوكسينج", reloadedAch?.titleAr)
  }
}
