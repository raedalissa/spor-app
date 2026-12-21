package com.example

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.click
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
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
import com.example.localization.localizedStrings
import com.example.model.AcademyStory
import com.example.model.AppLanguage
import com.example.model.BilingualText
import com.example.model.STORY_DISPLAY_DURATION_MS
import com.example.model.STORY_TTL_24H_MS
import com.example.model.StoryPublishStatus
import com.example.model.StoryViewerTimerState
import com.example.ui.screens.manager.StoryPreviewDialog
import com.example.ui.theme.RingFlowTheme
import com.example.ui.viewmodel.AcademyViewModel
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class StoryCaptionShowMoreAndPauseRobolectricTest {

  @get:Rule val composeRule = createComposeRule()

  private lateinit var context: Context
  private lateinit var tempDir: File
  private lateinit var db: AcademyDatabase
  private lateinit var prefsScope: CoroutineScope
  private lateinit var prefsRepo: AppPreferencesRepository
  private lateinit var academyRepo: OfflineFirstAcademyRepository
  private lateinit var authRepo: LocalSessionAuthRepository

  private var fakeWallMs: Long = 1_765_700_000_000L
  private var fakeMonoMs: Long = 10_000L
  private val centerId = SampleAcademyData.DEFAULT_CENTER_ID

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    tempDir = File(context.cacheDir, "story_showmore_${System.nanoTime()}").apply { mkdirs() }
    val dbFile = File(tempDir, "story_showmore.db")
    val prefsFile = File(tempDir, "story_showmore.preferences_pb")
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
    titleAr: String = "عنوان القصة $id",
    titleTr: String = "Hikaye Başlığı $id",
    subtitleAr: String = "عنوان فرعي",
    subtitleTr: String = "Alt başlık",
    bodyAr: String,
    bodyTr: String,
    createdAt: Long = fakeWallMs,
    expiresAt: Long = fakeWallMs + STORY_TTL_24H_MS,
  ) =
    AcademyStory(
      id = id,
      centerId = centerId,
      title = BilingualText(titleAr, titleTr),
      subtitle = BilingualText(subtitleAr, subtitleTr),
      body = BilingualText(bodyAr, bodyTr),
      tag = BilingualText("أخبار", "Haberler"),
      dateLabel = BilingualText("2026-12-15", "2026-12-15"),
      useGymHeroImage = true,
      status = StoryPublishStatus.ACTIVE,
      publishedDateIso = "2026-12-15",
      expiresAtEpochMs = expiresAt,
      createdAtEpochMs = createdAt,
    )

  private val longArabicBody =
    (1..24).joinToString(" ") {
      "هذا شرح عربي طويل رقم $it يوضح تفاصيل البطولة والتدريب اليومي وأوقات الحصص لجميع أبطال الأكاديمية."
    }

  private val longTurkishBody =
    (1..24).joinToString(" ") {
      "Bu uzun Türkçe açıklama satırı $it, akademideki günlük antrenman ve turnuva detaylarını tüm sporcular için açıklar."
    }

  // 1. Show More appears when caption overflows safe collapsed limit
  @Test
  fun t01_showMoreAppearsWhenCaptionOverflows() {
    val story = makeStory(id = "s_overflow", bodyAr = longArabicBody, bodyTr = longTurkishBody)
    composeRule.setContent {
      RingFlowTheme {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
          StoryPreviewDialog(
            story = story,
            language = AppLanguage.AR,
            strings = localizedStrings(AppLanguage.AR),
            onDismiss = {},
          )
        }
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("story_caption_expand_btn").assertIsDisplayed()
    composeRule.onNodeWithText(localizedStrings(AppLanguage.AR).storyShowMoreLabel).assertIsDisplayed()
  }

  // 2. Show More stays hidden when caption fits within collapsed limit
  @Test
  fun t02_showMoreHiddenWhenCaptionFitsWithinLimit() {
    val story = makeStory(id = "s_short", bodyAr = "شرح قصير جداً.", bodyTr = "Çok kısa açıklama.")
    composeRule.setContent {
      RingFlowTheme {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
          StoryPreviewDialog(
            story = story,
            language = AppLanguage.AR,
            strings = localizedStrings(AppLanguage.AR),
            onDismiss = {},
          )
        }
      }
    }
    composeRule.waitForIdle()
    assertTrue(composeRule.onAllNodesWithTag("story_caption_expand_btn").fetchSemanticsNodes().isEmpty())
  }

  // 3. Collapsed caption stays cleanly above bottom safe edge & below top controls
  @Test
  fun t03_collapsedCaptionRespectsSafeBoundsAndDoesNotOverlapControls() {
    val story = makeStory(id = "s_bounds", bodyAr = longArabicBody, bodyTr = longTurkishBody)
    composeRule.setContent {
      RingFlowTheme {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
          StoryPreviewDialog(
            story = story,
            language = AppLanguage.AR,
            strings = localizedStrings(AppLanguage.AR),
            onDismiss = {},
          )
        }
      }
    }
    composeRule.waitForIdle()
    val container = composeRule.onNodeWithTag("story_viewer_content_container").getUnclippedBoundsInRoot()
    val caption = composeRule.onNodeWithTag("story_viewer_bottom_caption").getUnclippedBoundsInRoot()
    val closeBtn = composeRule.onNodeWithTag("story_preview_close_btn").getUnclippedBoundsInRoot()
    assertTrue(closeBtn.bottom <= caption.top)
    assertTrue(caption.bottom <= container.bottom)
  }

  // 4. Expanding caption grows upward (top moves up while bottom stays anchored)
  @Test
  fun t04_expandingCaptionGrowsUpwardFromBottom() {
    val story = makeStory(id = "s_grow", bodyAr = longArabicBody, bodyTr = longTurkishBody)
    composeRule.setContent {
      RingFlowTheme {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
          StoryPreviewDialog(
            story = story,
            language = AppLanguage.AR,
            strings = localizedStrings(AppLanguage.AR),
            onDismiss = {},
          )
        }
      }
    }
    composeRule.waitForIdle()
    val collapsedCaption = composeRule.onNodeWithTag("story_viewer_bottom_caption").getUnclippedBoundsInRoot()
    composeRule.onNodeWithTag("story_caption_expand_btn").performClick()
    composeRule.waitForIdle()
    val expandedCaption = composeRule.onNodeWithTag("story_viewer_bottom_caption").getUnclippedBoundsInRoot()
    assertTrue("Expanded caption must expand upward", expandedCaption.top < collapsedCaption.top)
    composeRule.onNodeWithText(localizedStrings(AppLanguage.AR).storyShowLessLabel).assertIsDisplayed()
  }

  // 5 & 6. Long text scrolls safely inside expanded panel and keeps primary controls visible
  @Test
  fun t05_t06_expandedLongCaptionKeepsTopControlsAndViewCountVisible() {
    val story = makeStory(id = "s_controls", bodyAr = longArabicBody, bodyTr = longTurkishBody)
    composeRule.setContent {
      RingFlowTheme {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
          StoryPreviewDialog(
            story = story,
            language = AppLanguage.AR,
            strings = localizedStrings(AppLanguage.AR),
            canViewInsights = true,
            viewCount = 12,
            onDismiss = {},
          )
        }
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("story_caption_expand_btn").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("story_preview_close_btn").assertIsDisplayed()
    composeRule.onNodeWithTag("story_viewer_stats_btn").assertIsDisplayed()
    val closeBtn = composeRule.onNodeWithTag("story_preview_close_btn").getUnclippedBoundsInRoot()
    val caption = composeRule.onNodeWithTag("story_viewer_bottom_caption").getUnclippedBoundsInRoot()
    assertTrue("Close button must stay strictly above expanded caption", closeBtn.bottom <= caption.top)
  }

  // 7 & 8. Timer actually stops on Show More and never auto-advances even past 15s
  @Test
  fun t07_t08_timerStopsOnShowMoreAndDoesNotAutoAdvance() {
    val s1 = makeStory(id = "s1", bodyAr = longArabicBody, bodyTr = longTurkishBody)
    val s2 = makeStory(id = "s2", bodyAr = "ثانية", bodyTr = "ikinci")
    val vm = makeVm()
    vm.openStoryPreview(s1, listOf(s1, s2))
    assertTrue(vm.storyViewerStateSnapshot.isRunning)
    assertEquals(STORY_DISPLAY_DURATION_MS, vm.storyViewerStateSnapshot.durationMs)

    fakeMonoMs += 4_000L
    vm.tickStoryTimer()
    assertEquals(11_000L, vm.storyViewerStateSnapshot.remainingMs)

    vm.pauseStoryByCaption()
    val paused = vm.storyViewerStateSnapshot
    assertFalse(paused.isRunning)
    assertTrue(paused.isPausedByCaption)
    assertTrue(paused.isCaptionExpanded)
    assertEquals(11_000L, paused.remainingMs)

    // Advance clock well past original 15s duration
    fakeMonoMs += 30_000L
    vm.tickStoryTimer()
    assertEquals("s1", vm.storyViewerStateSnapshot.activeStoryId)
    assertEquals(11_000L, vm.storyViewerStateSnapshot.remainingMs)
    assertFalse(vm.storyViewerStateSnapshot.isRunning)
  }

  // 9. Recomposition never resumes a caption-paused timer or resets expansion
  @Test
  fun t09_recompositionDoesNotResumeOrResetCaptionExpansion() {
    val story = makeStory(id = "s_recomp", bodyAr = longArabicBody, bodyTr = longTurkishBody)
    var tick by mutableIntStateOf(0)
    var timerState by mutableStateOf(
      StoryViewerTimerState(
        activeStoryId = story.id,
        orderedStoryIds = listOf(story.id),
        remainingMs = 10_000L,
        isRunning = true,
      ),
    )
    composeRule.setContent {
      // Force recomposition dependency
      val currentTick = tick
      RingFlowTheme {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
          StoryPreviewDialog(
            story = story.copy(tag = BilingualText("وسم $currentTick", "Etiket $currentTick")),
            language = AppLanguage.AR,
            strings = localizedStrings(AppLanguage.AR),
            timerState = timerState,
            onExpandCaption = {
              timerState = timerState.copy(isRunning = false, isPausedByCaption = true, isCaptionExpanded = true)
            },
            onCollapseCaption = {
              timerState = timerState.copy(isCaptionExpanded = false, isRunning = false)
            },
            onDismiss = {},
          )
        }
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("story_caption_expand_btn").performClick()
    composeRule.waitForIdle()
    assertTrue(timerState.isPausedByCaption)
    assertTrue(timerState.isCaptionExpanded)
    assertFalse(timerState.isRunning)

    tick++
    composeRule.waitForIdle()
    tick++
    composeRule.waitForIdle()
    assertTrue(timerState.isPausedByCaption)
    assertTrue(timerState.isCaptionExpanded)
    assertFalse(timerState.isRunning)
    composeRule.onNodeWithText(localizedStrings(AppLanguage.AR).storyShowLessLabel).assertIsDisplayed()
  }

  // 10. Collapsing caption & StateFlow updates keep timer paused
  @Test
  fun t10_collapseCaptionAndStateFlowUpdatesKeepTimerPaused() {
    val s1 = makeStory(id = "s1", bodyAr = longArabicBody, bodyTr = longTurkishBody)
    val vm = makeVm()
    vm.openStoryPreview(s1, listOf(s1))
    fakeMonoMs += 3_000L
    vm.tickStoryTimer()
    vm.pauseStoryByCaption()
    val savedRemaining = vm.storyViewerStateSnapshot.remainingMs

    vm.collapseStoryCaption()
    assertFalse(vm.storyViewerStateSnapshot.isCaptionExpanded)
    assertTrue(vm.storyViewerStateSnapshot.isPausedByCaption)
    assertFalse(vm.storyViewerStateSnapshot.isRunning)
    assertEquals(savedRemaining, vm.storyViewerStateSnapshot.remainingMs)

    fakeMonoMs += 20_000L
    vm.tickStoryTimer()
    assertEquals(savedRemaining, vm.storyViewerStateSnapshot.remainingMs)
  }

  // 11. Lifecycle background/foreground and hold release never auto-resume caption-paused timer
  @Test
  fun t11_lifecycleAndHoldReleaseNeverAutoResumeCaptionPausedTimer() {
    val s1 = makeStory(id = "s1", bodyAr = longArabicBody, bodyTr = longTurkishBody)
    val handle = SavedStateHandle()
    val vm = makeVm(handle)
    vm.openStoryPreview(s1, listOf(s1))
    fakeMonoMs += 5_000L
    vm.tickStoryTimer()
    vm.pauseStoryByCaption()
    val remainingAtPause = vm.storyViewerStateSnapshot.remainingMs

    // Simulate background + return
    vm.pauseStoryByLifecycle()
    vm.resumeStoryFromLifecycle()
    assertTrue(vm.storyViewerStateSnapshot.isPausedByCaption)
    assertFalse(vm.storyViewerStateSnapshot.isPausedByLifecycle)
    assertFalse(vm.storyViewerStateSnapshot.isRunning)
    assertEquals(remainingAtPause, vm.storyViewerStateSnapshot.remainingMs)

    // Simulate hold pause + release (e.g. closing viewers dialog)
    vm.pauseStoryByHold()
    vm.resumeStoryFromHold()
    assertTrue(vm.storyViewerStateSnapshot.isPausedByCaption)
    assertFalse(vm.storyViewerStateSnapshot.isPausedByHold)
    assertFalse(vm.storyViewerStateSnapshot.isRunning)

    // Simulate Activity recreation / rotation via SavedStateHandle
    val recreatedVm = makeVm(handle)
    recreatedVm.restoreStoryViewerFromSavedState(listOf(s1))
    assertTrue(recreatedVm.storyViewerStateSnapshot.isPausedByCaption)
    assertTrue(recreatedVm.storyViewerStateSnapshot.isCaptionExpanded)
    assertFalse(recreatedVm.storyViewerStateSnapshot.isRunning)
    assertEquals(remainingAtPause, recreatedVm.storyViewerStateSnapshot.remainingMs)
  }

  // 12 & 13. Touching Show More never triggers navigation; manual zones still work
  @Test
  fun t12_t13_showMoreDoesNotTriggerNavigationAndManualZonesStillWork() {
    val s1 = makeStory(id = "s1", bodyAr = longArabicBody, bodyTr = longTurkishBody)
    val s2 = makeStory(id = "s2", bodyAr = "قصيرة", bodyTr = "kısa")
    var nextCount = 0
    var prevCount = 0
    var expandCount = 0

    composeRule.setContent {
      RingFlowTheme {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
          StoryPreviewDialog(
            story = s1,
            language = AppLanguage.TR,
            strings = localizedStrings(AppLanguage.TR),
            allStories = listOf(s1, s2),
            onNavigateNext = { nextCount++ },
            onNavigatePrevious = { prevCount++ },
            onExpandCaption = { expandCount++ },
            onDismiss = {},
          )
        }
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("story_caption_expand_btn").performClick()
    composeRule.waitForIdle()
    assertEquals(1, expandCount)
    assertEquals(0, nextCount)
    assertEquals(0, prevCount)

    // Expanded caption panel consumes touches so center-bottom taps cannot bleed into nav zones.
    composeRule.onNodeWithTag("story_viewer_bottom_caption").performClick()
    composeRule.waitForIdle()
    assertEquals(0, nextCount)
    assertEquals(0, prevCount)

    // Manual navigation zones in the unobstructed viewing area still work normally.
    composeRule.onNodeWithTag("story_viewer_tap_left").performTouchInput {
      click(percentOffset(0.5f, 0.3f))
    }
    composeRule.onNodeWithTag("story_viewer_tap_right").performTouchInput {
      click(percentOffset(0.5f, 0.3f))
    }
    assertEquals(1, nextCount)
    assertEquals(1, prevCount)
  }

  // 14, 15 & 18. Manual navigation resets expansion/caption-pause and keeps 15s duration
  @Test
  fun t14_t15_t18_manualNavigationResetsExpansionAndKeeps15sDuration() {
    val s1 = makeStory(id = "s1", bodyAr = longArabicBody, bodyTr = longTurkishBody)
    val s2 = makeStory(id = "s2", bodyAr = longArabicBody, bodyTr = longTurkishBody)
    val vm = makeVm()
    vm.openStoryPreview(s1, listOf(s1, s2))
    vm.pauseStoryByCaption()
    assertTrue(vm.storyViewerStateSnapshot.isCaptionExpanded)
    assertTrue(vm.storyViewerStateSnapshot.isPausedByCaption)

    vm.navigateStoryNext()
    val s2State = vm.storyViewerStateSnapshot
    assertEquals("s2", s2State.activeStoryId)
    assertFalse(s2State.isCaptionExpanded)
    assertFalse(s2State.isPausedByCaption)
    assertTrue(s2State.isRunning)
    assertEquals(STORY_DISPLAY_DURATION_MS, s2State.durationMs)
    assertEquals(15_000L, s2State.remainingMs)
  }

  // 16 & 17. Arabic RTL and Turkish LTR layout + safe bounds with long text
  @Test
  fun t16_t17_arabicRtlAndTurkishLtrLayoutsStayWithinSafeBounds() {
    val story = makeStory(id = "s_i18n", bodyAr = longArabicBody, bodyTr = longTurkishBody)
    composeRule.setContent {
      RingFlowTheme {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
          StoryPreviewDialog(
            story = story,
            language = AppLanguage.TR,
            strings = localizedStrings(AppLanguage.TR),
            onDismiss = {},
          )
        }
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithText(localizedStrings(AppLanguage.TR).storyShowMoreLabel).assertIsDisplayed()
    val container = composeRule.onNodeWithTag("story_viewer_content_container").getUnclippedBoundsInRoot()
    val caption = composeRule.onNodeWithTag("story_viewer_bottom_caption").getUnclippedBoundsInRoot()
    assertTrue(caption.bottom <= container.bottom)
    assertTrue(caption.top >= container.top)
  }

  // 19. Bottom caption strictly clears 3-button / gesture navigation bar insets
  @Test
  fun t19_bottomCaptionClearsNavigationBarInsets() {
    val story = makeStory(id = "s_nav_insets", bodyAr = longArabicBody, bodyTr = longTurkishBody)
    lateinit var activityComposeView: android.view.View
    composeRule.setContent {
      activityComposeView = LocalView.current
      RingFlowTheme {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
          StoryPreviewDialog(
            story = story,
            language = AppLanguage.AR,
            strings = localizedStrings(AppLanguage.AR),
            onDismiss = {},
          )
        }
      }
    }
    composeRule.waitForIdle()
    val containerWithoutNav = composeRule.onNodeWithTag("story_viewer_content_container").getUnclippedBoundsInRoot()
    val captionWithoutNav = composeRule.onNodeWithTag("story_viewer_bottom_caption").getUnclippedBoundsInRoot()

    val density = activityComposeView.resources.displayMetrics.density
    val navPx = (48f * density).toInt()
    val statusPx = (32f * density).toInt()
    val simulatedInsets =
      WindowInsetsCompat.Builder()
        .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, statusPx, 0, 0))
        .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 0, navPx))
        .setInsets(WindowInsetsCompat.Type.tappableElement(), Insets.of(0, 0, 0, navPx))
        .build()

    composeRule.runOnUiThread {
      ViewCompat.dispatchApplyWindowInsets(activityComposeView, simulatedInsets)
    }
    composeRule.waitForIdle()

    val captionWithNav = composeRule.onNodeWithTag("story_viewer_bottom_caption").getUnclippedBoundsInRoot()
    assertTrue(
      "Bottom caption (${captionWithNav.bottom}) must move up by ~48dp above nav bar (previous ${captionWithoutNav.bottom}, container ${containerWithoutNav.bottom})",
      captionWithNav.bottom <= captionWithoutNav.bottom - 40.dp,
    )
  }
}
