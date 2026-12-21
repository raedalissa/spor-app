package com.example

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.LayoutDirection
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.SampleAcademyData
import com.example.data.local.AcademyDatabase
import com.example.data.preferences.AppPreferencesRepository
import com.example.data.repository.LocalSessionAuthRepository
import com.example.data.repository.OfflineFirstAcademyRepository
import com.example.data.repository.UnconfiguredCloudSyncGateway
import com.example.domain.RegistrationDateCalculator
import com.example.localization.localizedStrings
import com.example.model.AcademyStory
import com.example.model.AppLanguage
import com.example.model.BilingualText
import com.example.model.ContentErrorCode
import com.example.model.ContentOperationException
import com.example.model.STORY_DISPLAY_DURATION_MS
import com.example.model.STORY_HOLD_PAUSE_THRESHOLD_MS
import com.example.model.STORY_TTL_24H_MS
import com.example.model.SaveAchievementRequest
import com.example.model.SaveStoryRequest
import com.example.model.StoryPublishMode
import com.example.model.StoryPublishStatus
import com.example.model.StoryViewerTimerState
import com.example.model.UserRole
import com.example.ui.screens.manager.StoriesScreen
import com.example.ui.screens.manager.StoryPreviewDialog
import com.example.ui.theme.RingFlowTheme
import com.example.ui.viewmodel.AcademyUiState
import com.example.ui.viewmodel.AcademyViewModel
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
class StoryViewerCompleteRobolectricTest {

  @get:Rule val composeRule = createComposeRule()

  private lateinit var context: Context
  private lateinit var tempDir: File
  private lateinit var db: AcademyDatabase
  private lateinit var prefsScope: CoroutineScope
  private lateinit var prefsRepo: AppPreferencesRepository
  private lateinit var academyRepo: OfflineFirstAcademyRepository
  private lateinit var authRepo: LocalSessionAuthRepository

  private var fakeWallMs: Long = 1_765_000_000_000L
  private var fakeMonoMs: Long = 10_000L
  private val centerId = SampleAcademyData.DEFAULT_CENTER_ID

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    tempDir = File(context.cacheDir, "story_v28_${System.nanoTime()}").apply { mkdirs() }
    val dbFile = File(tempDir, "story_v28.db")
    val prefsFile = File(tempDir, "story_v28.preferences_pb")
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
    academyRepo =
      OfflineFirstAcademyRepository(
        database = db,
        qrPosterStorage = prefsRepo,
        wallClockMs = { fakeWallMs },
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
    if (db.isOpen) db.close()
    prefsScope.cancel()
    tempDir.deleteRecursively()
  }

  private fun makeVm(handle: SavedStateHandle = SavedStateHandle()): AcademyViewModel =
    AcademyViewModel(
      academyRepository = academyRepo,
      authSessionRepository = authRepo,
      savedStateHandle = handle,
      monotonicClockMs = { fakeMonoMs },
      wallClockMs = { fakeWallMs },
    )

  private fun makeStory(
    id: String,
    titleAr: String = "قصة $id",
    titleTr: String = "Hikaye $id",
    status: StoryPublishStatus = StoryPublishStatus.PUBLISHED,
    createdAt: Long = fakeWallMs,
    expiresAt: Long = fakeWallMs + STORY_TTL_24H_MS,
    tagAr: String = "أخبار",
    useGymHero: Boolean = true,
    imageUri: String? = null,
  ) =
    AcademyStory(
      id = id,
      centerId = centerId,
      title = BilingualText(titleAr, titleTr),
      subtitle = BilingualText("فرعي $id", "Alt $id"),
      body = BilingualText("تفاصيل $id", "Detay $id"),
      tag = BilingualText(tagAr, tagAr),
      dateLabel = BilingualText("2026-12-13", "2026-12-13"),
      useGymHeroImage = useGymHero,
      imageUri = imageUri,
      status = status,
      publishedDateIso = "2026-12-13",
      expiresAtDateIso = "",
      createdAtEpochMs = createdAt,
      expiresAtEpochMs = expiresAt,
    )

  private fun managerState(stories: List<AcademyStory>): AcademyUiState =
    AcademyUiState(
      isSetupComplete = true,
      isLoggedIn = true,
      currentRole = UserRole.MANAGER,
      language = AppLanguage.AR,
      stories = stories,
    )

  @Test
  fun t01_storyForm_keepsSubtitleDetailsCoverPreviewAndSave() {
    val strings = localizedStrings(AppLanguage.AR)
    composeRule.setContent {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        RingFlowTheme {
          StoriesScreen(state = managerState(emptyList()), strings = strings, onSelectStory = {})
        }
      }
    }
    composeRule.onNodeWithTag("stories_add_fab").performClick()
    composeRule.onNodeWithTag("story_form_dialog").assertIsDisplayed()
    composeRule.onNodeWithTag("story_title_input").assertExists()
    composeRule.onNodeWithTag("story_subtitle_input").assertExists()
    composeRule.onNodeWithTag("story_body_input").assertExists()
    composeRule.onNodeWithTag("story_cover_preview").assertExists()
    composeRule.onNodeWithTag("story_cover_gym_chip").assertExists()
    composeRule.onNodeWithTag("story_cover_sparring_chip").assertExists()
    composeRule.onNodeWithTag("story_pick_image_btn").assertExists()
    composeRule.onNodeWithTag("story_form_submit_btn").assertIsDisplayed()
  }

  @Test
  fun t02_storyForm_hidesTagAndDateAndDurationInputsFromUi() {
    val strings = localizedStrings(AppLanguage.AR)
    composeRule.setContent {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        RingFlowTheme {
          StoriesScreen(state = managerState(emptyList()), strings = strings, onSelectStory = {})
        }
      }
    }
    composeRule.onNodeWithTag("stories_add_fab").performClick()
    composeRule.onNodeWithTag("story_form_dialog").assertIsDisplayed()
    composeRule.onAllNodesWithTag("story_tag_input").assertCountEquals(0)
    composeRule.onAllNodesWithTag("story_published_date_input").assertCountEquals(0)
    composeRule.onAllNodesWithTag("story_expires_date_input").assertCountEquals(0)
  }

  @Test
  fun t03_storyForm_preservesExistingTagAndMetadataOnEdit() = runBlocking {
    academyRepo.ensureSeeded()
    val original =
      academyRepo.saveStory(
        SaveStoryRequest(
          centerId = centerId,
          titleAr = "عنوان أصلي",
          bodyAr = "تفاصيل أصلية",
          tagAr = "وسم محفوظ",
          tagTr = "Korunan",
          authorRole = UserRole.MANAGER,
        ),
      ).getOrThrow()
    val edited =
      academyRepo.saveStory(
        SaveStoryRequest(
          centerId = centerId,
          existingStoryId = original.id,
          titleAr = "عنوان محدث",
          bodyAr = "تفاصيل محدثة",
          tagAr = original.tag.ar,
          tagTr = original.tag.tr,
          publishedDateIso = original.publishedDateIso,
          expiresAtDateIso = original.expiresAtDateIso,
          authorRole = UserRole.MANAGER,
        ),
      ).getOrThrow()
    assertEquals("وسم محفوظ", edited.tag.ar)
    assertEquals(original.expiresAtEpochMs, edited.expiresAtEpochMs)
  }

  @Test
  fun t04_storyForm_validatesEmptyTitleAndEmptyBody() = runBlocking {
    academyRepo.ensureSeeded()
    val noTitle = academyRepo.saveStory(SaveStoryRequest(centerId = centerId, titleAr = " ", bodyAr = "نص"))
    val noBody = academyRepo.saveStory(SaveStoryRequest(centerId = centerId, titleAr = "عنوان", bodyAr = " "))
    assertEquals(ContentErrorCode.EMPTY_TITLE, (noTitle.exceptionOrNull() as? ContentOperationException)?.code)
    assertEquals(ContentErrorCode.EMPTY_BODY, (noBody.exceptionOrNull() as? ContentOperationException)?.code)
  }

  @Test
  fun t05_pendingApprovalStory_hiddenFromPublicBeforeApproval() = runBlocking {
    academyRepo.ensureSeeded()
    academyRepo.updateStoryPublishingSettings(
      centerId, StoryPublishMode.REQUIRES_APPROVAL, StoryPublishMode.REQUIRES_APPROVAL, "mgr", true,
    ).getOrThrow()
    val pending =
      academyRepo.saveStory(
        SaveStoryRequest(centerId = centerId, titleAr = "بانتظار الموافقة", bodyAr = "نص", authorRole = UserRole.STUDENT),
      ).getOrThrow()
    assertEquals(StoryPublishStatus.PENDING_APPROVAL, pending.status)
    assertEquals(0L, pending.expiresAtEpochMs)
    assertFalse(academyRepo.isStoryValidAt(pending, nowEpochMs = fakeWallMs + 1_000L))
    val publicStories = academyRepo.observeActiveStoriesAt(centerId, fakeWallMs + 1_000L).first()
    assertFalse(publicStories.any { it.id == pending.id })
  }

  @Test
  fun t06_pendingApprovalStory_24hStartsAtActualApprovalTimeNotRequestTime() = runBlocking {
    academyRepo.ensureSeeded()
    academyRepo.updateStoryPublishingSettings(
      centerId, StoryPublishMode.REQUIRES_APPROVAL, StoryPublishMode.REQUIRES_APPROVAL, "mgr", true,
    ).getOrThrow()
    val requestTime = fakeWallMs
    val pending =
      academyRepo.saveStory(
        SaveStoryRequest(centerId = centerId, titleAr = "طلب موافقة", bodyAr = "نص", authorRole = UserRole.COACH),
      ).getOrThrow()
    // 5 hours pass before manager approves
    val approvalTime = requestTime + 5L * 3_600_000L
    fakeWallMs = approvalTime
    val approved = academyRepo.approveStory(centerId, pending.id, canManageContent = true).getOrThrow()
    assertEquals(approvalTime, approved.createdAtEpochMs)
    assertEquals(approvalTime + STORY_TTL_24H_MS, approved.expiresAtEpochMs)
    assertTrue(academyRepo.isStoryValidAt(approved, nowEpochMs = approvalTime + STORY_TTL_24H_MS - 1L))
    assertFalse(academyRepo.isStoryValidAt(approved, nowEpochMs = approvalTime + STORY_TTL_24H_MS))
  }

  @Test
  fun t07_directPublishStory_recordsActualPublishTimeAnd24hExpiry() = runBlocking {
    academyRepo.ensureSeeded()
    val publishTime = fakeWallMs
    val story =
      academyRepo.saveStory(
        SaveStoryRequest(centerId = centerId, titleAr = "نشر مباشر", bodyAr = "نص", authorRole = UserRole.MANAGER),
      ).getOrThrow()
    assertEquals(publishTime, story.createdAtEpochMs)
    assertEquals(publishTime + STORY_TTL_24H_MS, story.expiresAtEpochMs)
  }

  @Test
  fun t08_unified24hValidityCheck_exactBoundaryBeforeAndAtExpiry() {
    val s = makeStory("s8", createdAt = fakeWallMs, expiresAt = fakeWallMs + STORY_TTL_24H_MS)
    assertTrue(academyRepo.isStoryValidAt(s, nowEpochMs = fakeWallMs + STORY_TTL_24H_MS - 1L))
    assertFalse(academyRepo.isStoryValidAt(s, nowEpochMs = fakeWallMs + STORY_TTL_24H_MS))
    assertFalse(academyRepo.isStoryValidAt(s, nowEpochMs = fakeWallMs + STORY_TTL_24H_MS + 1L))
  }

  @Test
  fun t09_expiredStory_preservesStoryRowImageUriAndLinkedAchievement() = runBlocking {
    academyRepo.ensureSeeded()
    val ach =
      academyRepo.saveAchievement(
        SaveAchievementRequest(
          centerId = centerId,
          studentId = "stu_001",
          titleAr = "إنجاز محفوظ",
          descriptionAr = "تفاصيل",
          imageUri = "file:///tmp/medal.jpg",
          publishedDateIso = "2026-12-13",
          isStudentEarned = true,
        ),
      ).getOrThrow()
    val linked = db.communityDao().getStoryByAchievementId(centerId, ach.id)!!
    val afterExpiry = linked.expiresAtEpochMs + 60_000L
    assertFalse(academyRepo.isStoryValidAt(makeStory(linked.id, status = linked.status, expiresAt = linked.expiresAtEpochMs), nowEpochMs = afterExpiry))
    assertNotNull(db.communityDao().getStoryById(linked.id))
    assertEquals("file:///tmp/medal.jpg", db.communityDao().getStoryById(linked.id)?.imageUri)
    assertEquals("file:///tmp/medal.jpg", db.communityDao().getAchievementById(ach.id)?.imageUri)
  }

  @Test
  fun t10_storyCardUi_hidesTagAndDatesWhileKeepingRemainingTimeAndStatus() {
    val strings = localizedStrings(AppLanguage.AR)
    val story = makeStory("s10", tagAr = "تصنيف مخفي", expiresAt = System.currentTimeMillis() + 3_600_000L)
    composeRule.setContent {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        RingFlowTheme {
          StoriesScreen(state = managerState(listOf(story)), strings = strings, onSelectStory = {})
        }
      }
    }
    composeRule.onNodeWithTag("stories_screen_list").performScrollToNode(hasTestTag("story_card_s10"))
    composeRule.onNodeWithTag("story_card_s10").assertIsDisplayed()
    composeRule.onAllNodesWithText("تصنيف مخفي").assertCountEquals(0)
    composeRule.onAllNodesWithText("2026-12-13").assertCountEquals(0)
  }

  @Test
  fun t11_timer_startsAt15SecondsAndTracksProgressViaMonotonicClock() {
    val vm = makeVm()
    val s1 = makeStory("s11")
    vm.openStoryPreview(s1, listOf(s1))
    assertEquals(STORY_DISPLAY_DURATION_MS, vm.storyViewerStateSnapshot.remainingMs)
    assertEquals(0f, vm.storyViewerStateSnapshot.progress, 0.001f)
    fakeMonoMs += 5_000L
    vm.tickStoryTimer()
    assertEquals(10_000L, vm.storyViewerStateSnapshot.remainingMs)
    assertEquals(5f / 15f, vm.storyViewerStateSnapshot.progress, 0.01f)
  }

  @Test
  fun t12_timer_advancesToNextStoryWhen15SecondsElapsed() {
    val vm = makeVm()
    val s1 = makeStory("s12_1")
    val s2 = makeStory("s12_2")
    vm.openStoryPreview(s1, listOf(s1, s2))
    fakeMonoMs += 15_000L
    vm.tickStoryTimer()
    assertEquals("s12_2", vm.storyViewerStateSnapshot.activeStoryId)
    assertEquals(STORY_DISPLAY_DURATION_MS, vm.storyViewerStateSnapshot.remainingMs)
  }

  @Test
  fun t13_timer_autoClosesViewerWhenLastStoryExpires() {
    val vm = makeVm()
    val s1 = makeStory("s13")
    vm.openStoryPreview(s1, listOf(s1))
    fakeMonoMs += 15_000L
    vm.tickStoryTimer()
    assertNull(vm.selectedStoryForPreviewSnapshot)
    assertNull(vm.storyViewerStateSnapshot.activeStoryId)
  }

  @Test
  fun t14_timer_pauseByHoldFreezesRemainingAndProgress() {
    val vm = makeVm()
    val s1 = makeStory("s14")
    vm.openStoryPreview(s1, listOf(s1))
    fakeMonoMs += 4_000L
    vm.pauseStoryByHold()
    assertEquals(11_000L, vm.storyViewerStateSnapshot.remainingMs)
    assertTrue(vm.storyViewerStateSnapshot.isPausedByHold)
    assertFalse(vm.storyViewerStateSnapshot.isRunning)
    fakeMonoMs += 10_000L
    vm.tickStoryTimer()
    assertEquals(11_000L, vm.storyViewerStateSnapshot.remainingMs)
  }

  @Test
  fun t15_timer_resumeFromHoldContinuesWithExactRemainingUsingFreshMonotonicAnchor() {
    val vm = makeVm()
    val s1 = makeStory("s15")
    vm.openStoryPreview(s1, listOf(s1))
    fakeMonoMs += 6_000L
    vm.pauseStoryByHold()
    assertEquals(9_000L, vm.storyViewerStateSnapshot.remainingMs)
    // Simulate time passing while held
    fakeMonoMs += 20_000L
    vm.resumeStoryFromHold()
    assertTrue(vm.storyViewerStateSnapshot.isRunning)
    assertEquals(9_000L, vm.storyViewerStateSnapshot.remainingMs)
    fakeMonoMs += 3_000L
    vm.tickStoryTimer()
    assertEquals(6_000L, vm.storyViewerStateSnapshot.remainingMs)
  }

  @Test
  fun t16_timer_lifecyclePauseFreezesAndDoesNotDeductBackgroundTime() {
    val vm = makeVm()
    val s1 = makeStory("s16")
    vm.openStoryPreview(s1, listOf(s1))
    fakeMonoMs += 5_000L
    vm.pauseStoryByLifecycle()
    assertEquals(10_000L, vm.storyViewerStateSnapshot.remainingMs)
    assertTrue(vm.storyViewerStateSnapshot.isPausedByLifecycle)
    // 2 minutes pass in background
    fakeMonoMs += 120_000L
    fakeWallMs += 120_000L
    vm.resumeStoryFromLifecycle()
    assertTrue(vm.storyViewerStateSnapshot.isRunning)
    assertEquals(10_000L, vm.storyViewerStateSnapshot.remainingMs)
  }

  @Test
  fun t17_timer_savedStateHandleDoesNotPersistElapsedRealtimeTimestamp() {
    val handle = SavedStateHandle()
    val vm = makeVm(handle)
    val s1 = makeStory("s17")
    vm.openStoryPreview(s1, listOf(s1))
    fakeMonoMs += 4_000L
    vm.tickStoryTimer()
    assertEquals("s17", handle.get<String>(AcademyViewModel.KEY_STORY_ACTIVE_ID))
    assertEquals(11_000L, handle.get<Long>(AcademyViewModel.KEY_STORY_REMAINING_MS))
    // Ensure monotonic clock value is NOT stored under any key
    assertFalse(handle.keys().any { k -> handle.get<Any?>(k) == fakeMonoMs })
  }

  @Test
  fun t18_timer_activityRecreationRestoresRemainingWithoutResetOrDuplicateTimer() {
    val handle = SavedStateHandle()
    val vm1 = makeVm(handle)
    val s1 = makeStory("s18")
    vm1.openStoryPreview(s1, listOf(s1))
    fakeMonoMs += 7_000L
    vm1.pauseStoryByLifecycle()
    assertEquals(8_000L, handle.get<Long>(AcademyViewModel.KEY_STORY_REMAINING_MS))

    // Simulate Activity/ViewModel recreation with same SavedStateHandle and new monotonic base (reboot)
    fakeMonoMs = 500L
    val vm2 = makeVm(handle)
    vm2.restoreStoryViewerFromSavedState(listOf(s1))
    assertEquals("s18", vm2.storyViewerStateSnapshot.activeStoryId)
    assertEquals(8_000L, vm2.storyViewerStateSnapshot.remainingMs)
    assertTrue(vm2.storyViewerStateSnapshot.isPausedByLifecycle)
    vm2.resumeStoryFromLifecycle()
    fakeMonoMs += 2_000L
    vm2.tickStoryTimer()
    assertEquals(6_000L, vm2.storyViewerStateSnapshot.remainingMs)
  }

  @Test
  fun t19_timer_rebindingSameStoryDoesNotReset15sOrSpawnParallelTimer() {
    val vm = makeVm()
    val s1 = makeStory("s19")
    vm.openStoryPreview(s1, listOf(s1))
    fakeMonoMs += 6_000L
    vm.tickStoryTimer()
    assertEquals(9_000L, vm.storyViewerStateSnapshot.remainingMs)
    // Rebind same story
    vm.openStoryPreview(s1, listOf(s1))
    assertEquals(9_000L, vm.storyViewerStateSnapshot.remainingMs)
    fakeMonoMs += 1_000L
    vm.tickStoryTimer()
    assertEquals(8_000L, vm.storyViewerStateSnapshot.remainingMs)
  }

  @Test
  fun t20_timer_switchingStoryCancelsOldCallbacksAndPreventsDoubleTransition() {
    val vm = makeVm()
    val s1 = makeStory("s20_1")
    val s2 = makeStory("s20_2")
    val s3 = makeStory("s20_3")
    vm.openStoryPreview(s1, listOf(s1, s2, s3))
    fakeMonoMs += 10_000L
    vm.tickStoryTimer()
    // Manual next right before s1 timer expires
    vm.navigateStoryNext()
    assertEquals("s20_2", vm.storyViewerStateSnapshot.activeStoryId)
    assertEquals(STORY_DISPLAY_DURATION_MS, vm.storyViewerStateSnapshot.remainingMs)
    // Advance 6s (would have expired old s1 timer, but must NOT skip s2)
    fakeMonoMs += 6_000L
    vm.tickStoryTimer()
    assertEquals("s20_2", vm.storyViewerStateSnapshot.activeStoryId)
    assertEquals(9_000L, vm.storyViewerStateSnapshot.remainingMs)
  }

  @Test
  fun t21_lifecycleResume_skipsToNextValidStoryIfCurrentExpiredInBackground() {
    val vm = makeVm()
    val s1 = makeStory("s21_1", expiresAt = fakeWallMs + 10_000L)
    val s2 = makeStory("s21_2", expiresAt = fakeWallMs + STORY_TTL_24H_MS)
    vm.openStoryPreview(s1, listOf(s1, s2))
    vm.pauseStoryByLifecycle()
    // s1 expires in background while s2 remains valid
    fakeWallMs += 20_000L
    vm.resumeStoryFromLifecycle()
    assertEquals("s21_2", vm.storyViewerStateSnapshot.activeStoryId)
    assertEquals(STORY_DISPLAY_DURATION_MS, vm.storyViewerStateSnapshot.remainingMs)
  }

  @Test
  fun t22_lifecycleResume_closesViewerIfNoValidStoriesRemainAfterBackground() {
    val vm = makeVm()
    val s1 = makeStory("s22", expiresAt = fakeWallMs + 5_000L)
    vm.openStoryPreview(s1, listOf(s1))
    vm.pauseStoryByLifecycle()
    fakeWallMs += 10_000L
    vm.resumeStoryFromLifecycle()
    assertNull(vm.selectedStoryForPreviewSnapshot)
    assertNull(vm.storyViewerStateSnapshot.activeStoryId)
  }

  @Test
  fun t23_touchZones_threeNonOverlappingZonesAndNoPrevNextTextOrButtons() {
    val strings = localizedStrings(AppLanguage.AR)
    val s1 = makeStory("s23_1")
    val s2 = makeStory("s23_2")
    composeRule.setContent {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        RingFlowTheme {
          StoryPreviewDialog(
            story = s1,
            language = AppLanguage.AR,
            strings = strings,
            onDismiss = {},
            allStories = listOf(s1, s2),
          )
        }
      }
    }
    composeRule.onNodeWithTag("story_viewer_tap_left").assertExists()
    composeRule.onNodeWithTag("story_viewer_tap_center").assertExists()
    composeRule.onNodeWithTag("story_viewer_tap_right").assertExists()
    composeRule.onAllNodesWithTag("story_viewer_next_btn").assertCountEquals(0)
    composeRule.onAllNodesWithTag("story_viewer_prev_btn").assertCountEquals(0)
    composeRule.onAllNodesWithText(strings.storyNextAction).assertCountEquals(0)
    composeRule.onAllNodesWithText(strings.storyPreviousAction).assertCountEquals(0)
  }

  @Test
  fun t24_touchZones_centerShortTapDoesNothing_holdAfter300msPausesAndResumes() {
    val strings = localizedStrings(AppLanguage.AR)
    val s1 = makeStory("s24")
    var pauseCount = 0
    var resumeCount = 0
    composeRule.mainClock.autoAdvance = false
    composeRule.setContent {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        RingFlowTheme {
          StoryPreviewDialog(
            story = s1,
            language = AppLanguage.AR,
            strings = strings,
            onDismiss = {},
            allStories = listOf(s1),
            onPauseByHold = { pauseCount++ },
            onResumeFromHold = { resumeCount++ },
            holdPauseThresholdMs = STORY_HOLD_PAUSE_THRESHOLD_MS,
          )
        }
      }
    }
    // Short tap (100ms < 300ms) -> NO pause, NO resume
    composeRule.onNodeWithTag("story_viewer_tap_center").performTouchInput {
      down(center)
    }
    composeRule.mainClock.advanceTimeBy(100L)
    composeRule.onNodeWithTag("story_viewer_tap_center").performTouchInput { up() }
    composeRule.mainClock.advanceTimeBy(500L)
    assertEquals(0, pauseCount)
    assertEquals(0, resumeCount)

    // Continuous hold (>= 300ms) -> pauses then resumes on release
    composeRule.onNodeWithTag("story_viewer_tap_center").performTouchInput { down(center) }
    composeRule.mainClock.advanceTimeBy(350L)
    assertEquals(1, pauseCount)
    assertEquals(0, resumeCount)
    composeRule.onNodeWithTag("story_viewer_tap_center").performTouchInput { up() }
    composeRule.mainClock.advanceTimeBy(50L)
    assertEquals(1, resumeCount)
  }

  @Test
  fun t25_touchZones_secondFingerIgnoredDuringActiveCenterHold() {
    val strings = localizedStrings(AppLanguage.AR)
    val s1 = makeStory("s25")
    var pauseCount = 0
    var resumeCount = 0
    var nextCount = 0
    composeRule.mainClock.autoAdvance = false
    composeRule.setContent {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        RingFlowTheme {
          StoryPreviewDialog(
            story = s1,
            language = AppLanguage.AR,
            strings = strings,
            onDismiss = {},
            allStories = listOf(s1),
            onNavigateNext = { nextCount++ },
            onPauseByHold = { pauseCount++ },
            onResumeFromHold = { resumeCount++ },
            holdPauseThresholdMs = STORY_HOLD_PAUSE_THRESHOLD_MS,
          )
        }
      }
    }
    composeRule.onNodeWithTag("story_viewer_tap_center").performTouchInput {
      down(pointerId = 1, position = center)
      down(pointerId = 2, position = center + Offset(10f, 0f))
    }
    composeRule.mainClock.advanceTimeBy(350L)
    assertEquals(1, pauseCount)
    assertEquals(0, nextCount)
    // Lift second finger first — must NOT resume!
    composeRule.onNodeWithTag("story_viewer_tap_center").performTouchInput { up(pointerId = 2) }
    composeRule.mainClock.advanceTimeBy(50L)
    assertEquals(0, resumeCount)
    // Lift primary finger — now resumes
    composeRule.onNodeWithTag("story_viewer_tap_center").performTouchInput { up(pointerId = 1) }
    composeRule.mainClock.advanceTimeBy(50L)
    assertEquals(1, resumeCount)
  }

  @Test
  fun t26_touchZones_arabicRtl_rightIsNextLeftIsPrevious_closeDoesNotConflict() {
    val strings = localizedStrings(AppLanguage.AR)
    val s1 = makeStory("s26_1")
    val s2 = makeStory("s26_2")
    var nextClicks = 0
    var prevClicks = 0
    var dismissed = false
    composeRule.setContent {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        RingFlowTheme {
          StoryPreviewDialog(
            story = s1,
            language = AppLanguage.AR,
            strings = strings,
            onDismiss = { dismissed = true },
            allStories = listOf(s1, s2),
            timerState = StoryViewerTimerState(activeStoryId = s1.id, orderedStoryIds = listOf(s1.id, s2.id)),
            onNavigateNext = { nextClicks++ },
            onNavigatePrevious = { prevClicks++ },
          )
        }
      }
    }
    composeRule.onNodeWithTag("story_viewer_tap_right").performClick()
    assertEquals(1, nextClicks)
    assertEquals(0, prevClicks)
    composeRule.onNodeWithTag("story_viewer_tap_left").performClick()
    assertEquals(1, prevClicks)
    assertFalse(dismissed)
    composeRule.onNodeWithTag("story_preview_close_btn").performClick()
    assertTrue(dismissed)
    assertEquals(1, nextClicks)
  }

  @Test
  fun t27_touchZones_turkishLtr_leftIsNextRightIsPrevious_closeDoesNotConflict() {
    val trStrings = localizedStrings(AppLanguage.TR)
    val s1 = makeStory("s27_1")
    val s2 = makeStory("s27_2")
    var nextClicks = 0
    var prevClicks = 0
    var dismissed = false
    composeRule.setContent {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        RingFlowTheme {
          StoryPreviewDialog(
            story = s1,
            language = AppLanguage.TR,
            strings = trStrings,
            onDismiss = { dismissed = true },
            allStories = listOf(s1, s2),
            timerState = StoryViewerTimerState(activeStoryId = s1.id, orderedStoryIds = listOf(s1.id, s2.id)),
            onNavigateNext = { nextClicks++ },
            onNavigatePrevious = { prevClicks++ },
          )
        }
      }
    }
    composeRule.onNodeWithTag("story_viewer_tap_left").performClick()
    assertEquals(1, nextClicks)
    assertEquals(0, prevClicks)
    composeRule.onNodeWithTag("story_viewer_tap_right").performClick()
    assertEquals(1, prevClicks)
    assertFalse(dismissed)
    composeRule.onNodeWithTag("story_preview_close_btn").performClick()
    assertTrue(dismissed)
    assertEquals(1, nextClicks)
  }

  @Test
  fun t28_navigationBounds_previousOnFirstStays_nextOnLastCloses_skipsInvalidStories() {
    val vm = makeVm()
    val s1 = makeStory("s28_1")
    val sExpired = makeStory("s28_exp", expiresAt = fakeWallMs - 1_000L)
    val sPending = makeStory("s28_pend", status = StoryPublishStatus.PENDING_APPROVAL, expiresAt = 0L)
    val sLast = makeStory("s28_last")

    vm.openStoryPreview(s1, listOf(s1, sExpired, sPending, sLast))
    assertEquals("s28_1", vm.storyViewerStateSnapshot.activeStoryId)
    // Previous on first stays on first
    vm.navigateStoryPrevious()
    assertEquals("s28_1", vm.storyViewerStateSnapshot.activeStoryId)
    // Next skips expired & pending directly to sLast
    vm.navigateStoryNext()
    assertEquals("s28_last", vm.storyViewerStateSnapshot.activeStoryId)
    // Next on last auto-closes viewer
    vm.navigateStoryNext()
    assertNull(vm.selectedStoryForPreviewSnapshot)
    assertNull(vm.storyViewerStateSnapshot.activeStoryId)
  }
}
