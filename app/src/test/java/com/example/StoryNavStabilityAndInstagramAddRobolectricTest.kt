package com.example

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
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
import com.example.localization.localizedStrings
import com.example.model.AcademyStory
import com.example.model.AppLanguage
import com.example.model.BilingualText
import com.example.model.STORY_DISPLAY_DURATION_MS
import com.example.model.STORY_TTL_24H_MS
import com.example.model.StoryPublishStatus
import com.example.model.UserRole
import com.example.ui.screens.manager.InstagramStoriesStrip
import com.example.ui.screens.manager.StoryPreviewDialog
import com.example.ui.screens.manager.storyPublisherKey
import com.example.ui.theme.RingFlowTheme
import com.example.ui.viewmodel.AcademyViewModel
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import org.junit.After
import org.junit.Assert.assertEquals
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
class StoryNavStabilityAndInstagramAddRobolectricTest {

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
    tempDir = File(context.cacheDir, "story_stability_${System.nanoTime()}").apply { mkdirs() }
    val dbFile = File(tempDir, "story_stability.db")
    val prefsFile = File(tempDir, "story_stability.preferences_pb")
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
    authorId: String,
    authorName: String,
    authorRole: UserRole = UserRole.COACH,
    createdAtOffsetMs: Long = 0L,
  ) =
    AcademyStory(
      id = id,
      centerId = centerId,
      title = BilingualText("عنوان $id", "Başlık $id"),
      subtitle = BilingualText("فرعي $id", "Alt $id"),
      body = BilingualText("نص القصة $id", "Hikaye metni $id"),
      tag = BilingualText("عام", "Genel"),
      dateLabel = BilingualText("2026-12-15", "2026-12-15"),
      useGymHeroImage = true,
      status = StoryPublishStatus.ACTIVE,
      publishedDateIso = "2026-12-15",
      expiresAtEpochMs = fakeWallMs + STORY_TTL_24H_MS,
      createdAtEpochMs = fakeWallMs + createdAtOffsetMs,
      createdByUserId = authorId,
      authorRole = authorRole,
      authorDisplayName = authorName,
    )

  @Test
  fun t01_navigationPreservesScopedPublisherQueueAnd15sDuration() {
    val c1 = makeStory("c1", "coach_a", "أحمد المدرب", createdAtOffsetMs = 1_000L)
    val c2 = makeStory("c2", "coach_a", "أحمد المدرب", createdAtOffsetMs = 2_000L)
    val other = makeStory("other_1", "coach_b", "سليم المدرب", createdAtOffsetMs = 3_000L)

    val handle = SavedStateHandle()
    val vm = makeVm(handle)
    // Open scoped queue for coach_a only (excluding coach_b)
    vm.openStoryPreview(c1, listOf(c1, c2))
    assertEquals(listOf("c1", "c2"), vm.storyViewerStateSnapshot.orderedStoryIds)

    // Going previous on first stays on c1 and keeps scoped queue [c1, c2]
    vm.navigateStoryPrevious()
    assertEquals("c1", vm.storyViewerStateSnapshot.activeStoryId)
    assertEquals(listOf("c1", "c2"), vm.storyViewerStateSnapshot.orderedStoryIds)
    assertEquals(STORY_DISPLAY_DURATION_MS, vm.storyViewerStateSnapshot.durationMs)

    // Going next advances to c2 while keeping scoped queue [c1, c2]
    vm.navigateStoryNext()
    assertEquals("c2", vm.storyViewerStateSnapshot.activeStoryId)
    assertEquals(listOf("c1", "c2"), vm.storyViewerStateSnapshot.orderedStoryIds)
    assertEquals(STORY_DISPLAY_DURATION_MS, vm.storyViewerStateSnapshot.durationMs)

    // Recreate ViewModel with SavedStateHandle containing all 3 stories in pool
    val recreatedVm = makeVm(handle)
    recreatedVm.restoreStoryViewerFromSavedState(availableStories = listOf(c1, c2, other))
    assertEquals("c2", recreatedVm.storyViewerStateSnapshot.activeStoryId)
    assertEquals(listOf("c1", "c2"), recreatedVm.storyViewerStateSnapshot.orderedStoryIds)

    // Going next past last story in coach_a's queue closes viewer instead of jumping to coach_b
    recreatedVm.navigateStoryNext()
    assertEquals(null, recreatedVm.storyViewerStateSnapshot.activeStoryId)
  }

  @Test
  fun t02_storyCountBadgesAndViewerCounterAreRemovedWhileInsightsRemain() {
    val s1 = makeStory("s1", "coach_a", "أحمد المدرب", createdAtOffsetMs = 1_000L)
    val s2 = makeStory("s2", "coach_a", "أحمد المدرب", createdAtOffsetMs = 2_000L)
    val key = storyPublisherKey(s1)

    composeRule.setContent {
      RingFlowTheme {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
          InstagramStoriesStrip(
            stories = listOf(s1, s2),
            viewedStoryIds = emptySet(),
            language = AppLanguage.AR,
            strings = localizedStrings(AppLanguage.AR),
            centerId = centerId,
            onStoryClick = {},
          )
        }
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("story_publisher_circle_$key").assertIsDisplayed()
    assertTrue(composeRule.onAllNodesWithTag("story_publisher_count_$key").fetchSemanticsNodes().isEmpty())
  }

  @Test
  fun t03_storyViewerHidesStoryCounterButKeepsViewCountPill() {
    val s1 = makeStory("v1", "coach_a", "أحمد المدرب", createdAtOffsetMs = 1_000L)
    val s2 = makeStory("v2", "coach_a", "أحمد المدرب", createdAtOffsetMs = 2_000L)

    composeRule.setContent {
      RingFlowTheme {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
          StoryPreviewDialog(
            story = s1,
            allStories = listOf(s1, s2),
            language = AppLanguage.AR,
            strings = localizedStrings(AppLanguage.AR),
            canViewInsights = true,
            viewCount = 7,
            onDismiss = {},
          )
        }
      }
    }
    composeRule.waitForIdle()
    assertTrue(composeRule.onAllNodesWithTag("story_viewer_counter").fetchSemanticsNodes().isEmpty())
    composeRule.onNodeWithTag("story_viewer_stats_btn").assertIsDisplayed()
  }

  @Test
  fun t04_instagramAddStoryCircleSeparatesPlusTapFromOpenOwnStory() {
    val ownStory = makeStory("own1", "coach_me", "علي البطل", createdAtOffsetMs = 1_000L)
    val otherStory = makeStory("oth1", "coach_b", "عمر المدرب", createdAtOffsetMs = 2_000L)
    var addClicks = 0
    var openOwnClicks = 0

    composeRule.setContent {
      RingFlowTheme {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
          InstagramStoriesStrip(
            stories = listOf(ownStory, otherStory),
            viewedStoryIds = emptySet(),
            language = AppLanguage.AR,
            strings = localizedStrings(AppLanguage.AR),
            centerId = centerId,
            showAddStoryCircle = true,
            currentUserId = "coach_me",
            currentUserDisplayName = "علي البطل",
            currentUserPhotoUri = null,
            onAddStoryClick = { addClicks++ },
            onStoryClick = { if (it.id == "own1") openOwnClicks++ },
            onPublisherClick = { if (it.authorUserId == "coach_me") openOwnClicks++ },
          )
        }
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("story_add_self_circle").assertIsDisplayed()
    composeRule.onNodeWithTag("story_add_plus_btn").assertIsDisplayed()
    composeRule.onNodeWithText(localizedStrings(AppLanguage.AR).yourStoryLabel).assertIsDisplayed()
    // Initials fallback when no photoUri
    composeRule.onNodeWithText("عا").assertIsDisplayed()
    // Own group should not be duplicated as a second publisher circle
    assertTrue(
      composeRule.onAllNodesWithTag("story_publisher_circle_${storyPublisherKey(ownStory)}")
        .fetchSemanticsNodes()
        .isEmpty(),
    )

    // Tapping (+) ONLY triggers add story
    composeRule.onNodeWithTag("story_add_plus_btn").performClick()
    assertEquals(1, addClicks)
    assertEquals(0, openOwnClicks)

    // Tapping avatar circle opens own story
    composeRule.onNodeWithTag("story_add_self_circle").performClick()
    assertEquals(1, addClicks)
    assertEquals(1, openOwnClicks)
  }

  @Test
  fun t05_instagramAddStoryCircleHiddenWithoutPermissionAndWorksInLtr() {
    val s1 = makeStory("t1", "coach_b", "Omar Koc", createdAtOffsetMs = 1_000L)
    composeRule.setContent {
      RingFlowTheme {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
          InstagramStoriesStrip(
            stories = listOf(s1),
            viewedStoryIds = emptySet(),
            language = AppLanguage.TR,
            strings = localizedStrings(AppLanguage.TR),
            centerId = centerId,
            showAddStoryCircle = false,
            onStoryClick = {},
          )
        }
      }
    }
    composeRule.waitForIdle()
    assertTrue(composeRule.onAllNodesWithTag("story_add_self_circle").fetchSemanticsNodes().isEmpty())
    assertTrue(composeRule.onAllNodesWithTag("story_add_plus_btn").fetchSemanticsNodes().isEmpty())
    composeRule.onNodeWithTag("story_publisher_circle_${storyPublisherKey(s1)}").assertIsDisplayed()
  }
}
