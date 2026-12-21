package com.example

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.LayoutDirection
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.SampleAcademyData
import com.example.data.local.AcademyDatabase
import com.example.data.local.CoachEntity
import com.example.data.local.StudentEntity
import com.example.data.local.StoryViewEntity
import com.example.data.local.UserEntity
import com.example.data.local.toEntity
import com.example.data.preferences.AppPreferencesRepository
import com.example.data.repository.OfflineFirstAcademyRepository
import com.example.domain.RegistrationDateCalculator
import com.example.localization.localizedStrings
import com.example.model.AcademyStory
import com.example.model.AppLanguage
import com.example.model.BilingualText
import com.example.model.ContentErrorCode
import com.example.model.ContentOperationException
import com.example.model.CourseDiscipline
import com.example.model.STORY_DISPLAY_DURATION_MS
import com.example.model.STORY_TTL_24H_MS
import com.example.model.SaveAchievementRequest
import com.example.model.SaveStoryRequest
import com.example.model.StoryPublishMode
import com.example.model.StoryPublishStatus
import com.example.model.StoryViewerInfo
import com.example.model.UserRole
import com.example.model.canViewStoryInsights
import com.example.ui.screens.manager.InstagramStoriesStrip
import com.example.ui.screens.manager.StoriesScreen
import com.example.ui.screens.manager.StoryPreviewDialog
import com.example.ui.screens.manager.StoryViewersDialog
import com.example.ui.screens.manager.storyPublisherKey
import com.example.ui.theme.RingFlowTheme
import com.example.ui.viewmodel.AcademyUiState
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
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
class StoryViewsAndInsights28RobolectricTest {

  @get:Rule val composeRule = createComposeRule()

  private lateinit var context: Context
  private lateinit var tempDir: File
  private lateinit var db: AcademyDatabase
  private lateinit var prefsScope: CoroutineScope
  private lateinit var prefsRepo: AppPreferencesRepository
  private lateinit var repo: OfflineFirstAcademyRepository

  private var fakeWallMs: Long = 1_765_700_000_000L
  private val centerId = SampleAcademyData.DEFAULT_CENTER_ID
  private val otherCenterId = "center_other_28"

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    tempDir = File(context.cacheDir, "story_views28_${System.nanoTime()}").apply { mkdirs() }
    val dbFile = File(tempDir, "story_views28.db")
    val prefsFile = File(tempDir, "story_views28.preferences_pb")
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
    repo =
      OfflineFirstAcademyRepository(
        database = db,
        qrPosterStorage = prefsRepo,
        wallClockMs = { fakeWallMs },
      )
    runBlocking { repo.ensureSeeded() }
  }

  @After
  fun tearDown() {
    if (db.isOpen) db.close()
    prefsScope.cancel()
    tempDir.deleteRecursively()
  }

  private suspend fun seedUser(
    userId: String,
    cid: String = centerId,
    role: UserRole = UserRole.STUDENT,
    nameAr: String = "مستخدم $userId",
    nameTr: String = "Kullanıcı $userId",
  ) {
    db.coreDao().upsertUser(
      UserEntity(
        userId = userId,
        centerId = cid,
        username = userId,
        passwordHash = "hash",
        passwordSalt = "salt",
        role = role,
        displayNameAr = nameAr,
        displayNameTr = nameTr,
        mustChangePassword = false,
        email = "",
        linkedEntityId = "",
      ),
    )
  }

  private suspend fun createPublishedStory(
    cid: String = centerId,
    authorId: String = "mgr_author",
    authorRole: UserRole = UserRole.MANAGER,
    titleAr: String = "قصة اختبار",
    imageUri: String? = null,
    achievementId: String? = null,
  ): AcademyStory =
    repo.saveStory(
      SaveStoryRequest(
        centerId = cid,
        titleAr = titleAr,
        bodyAr = "محتوى القصة",
        imageUri = imageUri,
        achievementId = achievementId,
        authorRole = authorRole,
        authorDisplayName = authorId,
        actorUserId = authorId,
      ),
      canManageContent = (authorRole == UserRole.MANAGER),
    ).getOrThrow()

  @Test
  fun t01_recordsSingleViewForActivePublishedStory() = runBlocking {
    val story = createPublishedStory(authorId = "mgr_1")
    seedUser("stu_viewer_1")
    repo.markStoryViewed(centerId, story.id, "stu_viewer_1").getOrThrow()
    assertEquals(1, db.communityDao().getStoryViewCount(centerId, story.id))
    assertEquals(setOf(story.id), repo.observeViewedStoryIds(centerId, "stu_viewer_1").first())
  }

  @Test
  fun t02_doesNotCountPublisherViewingOwnStory() = runBlocking {
    val story = createPublishedStory(authorId = "coach_owner", authorRole = UserRole.MANAGER)
    repo.markStoryViewed(centerId, story.id, "coach_owner").getOrThrow()
    assertEquals(0, db.communityDao().getStoryViewCount(centerId, story.id))
    assertTrue(repo.observeViewedStoryIds(centerId, "coach_owner").first().isEmpty())
  }

  @Test
  fun t03_doesNotRecordViewForPendingApprovalStory() = runBlocking {
    repo.updateStoryPublishingSettings(centerId, StoryPublishMode.REQUIRES_APPROVAL, StoryPublishMode.VIEW_ONLY, "mgr_1", true)
    val pending = createPublishedStory(authorId = "coach_1", authorRole = UserRole.COACH)
    assertEquals(StoryPublishStatus.PENDING_APPROVAL, pending.status)
    repo.markStoryViewed(centerId, pending.id, "stu_1").getOrThrow()
    assertEquals(0, db.communityDao().getStoryViewCount(centerId, pending.id))
  }

  @Test
  fun t04_doesNotRecordViewForArchivedStory() = runBlocking {
    val story = createPublishedStory(authorId = "mgr_1")
    repo.archiveStory(centerId, story.id, true).getOrThrow()
    repo.markStoryViewed(centerId, story.id, "stu_1").getOrThrow()
    assertEquals(0, db.communityDao().getStoryViewCount(centerId, story.id))
  }

  @Test
  fun t05_doesNotRecordViewForExpiredStoryAfter24Hours() = runBlocking {
    val story = createPublishedStory(authorId = "mgr_1")
    fakeWallMs += STORY_TTL_24H_MS + 1_000L
    repo.markStoryViewed(centerId, story.id, "stu_1").getOrThrow()
    assertEquals(0, db.communityDao().getStoryViewCount(centerId, story.id))
  }

  @Test
  fun t06_doesNotRecordViewForMissingOrBlankIds() = runBlocking {
    repo.markStoryViewed(centerId, "nonexistent_story", "stu_1").getOrThrow()
    repo.markStoryViewed("", "s", "stu_1").getOrThrow()
    repo.markStoryViewed(centerId, "", "stu_1").getOrThrow()
    repo.markStoryViewed(centerId, "s", "").getOrThrow()
    assertEquals(0, db.communityDao().getStoryViewCount(centerId, "nonexistent_story"))
  }

  @Test
  fun t07_duplicateViewBySameUserDoesNotDuplicateOrOverwriteOriginalTimestamp() = runBlocking {
    val story = createPublishedStory(authorId = "mgr_1")
    val originalTime = fakeWallMs
    repo.markStoryViewed(centerId, story.id, "stu_dup").getOrThrow()
    fakeWallMs += 60_000L
    repo.markStoryViewed(centerId, story.id, "stu_dup").getOrThrow()
    val rows = db.communityDao().getStoryViews(centerId, story.id)
    assertEquals(1, rows.size)
    assertEquals(originalTime, rows.first().viewedAtEpochMs)
  }

  @Test
  fun t08_databaseCompositePkEnforcesUniquenessIgnoringDuplicates() = runBlocking {
    val story = createPublishedStory(authorId = "mgr_1")
    val firstInsert = db.communityDao().insertStoryViewIfAbsent(StoryViewEntity(centerId, story.id, "u_pk", 1000L))
    val secondInsert = db.communityDao().insertStoryViewIfAbsent(StoryViewEntity(centerId, story.id, "u_pk", 9999L))
    assertTrue(firstInsert > 0L)
    assertEquals(-1L, secondInsert)
    assertEquals(1000L, db.communityDao().getStoryView(centerId, story.id, "u_pk")?.viewedAtEpochMs)
  }

  @Test
  fun t09_concurrentViewCallsProduceSingleRecord() = runBlocking {
    val story = createPublishedStory(authorId = "mgr_1")
    (1..10).map {
      async(Dispatchers.IO) { repo.markStoryViewed(centerId, story.id, "u_conc") }
    }.awaitAll()
    assertEquals(1, db.communityDao().getStoryViewCount(centerId, story.id))
  }

  @Test
  fun t10_multipleDistinctUsersIncrementCountAccurately() = runBlocking {
    val story = createPublishedStory(authorId = "mgr_1")
    repo.markStoryViewed(centerId, story.id, "u_a").getOrThrow()
    fakeWallMs += 5_000L
    repo.markStoryViewed(centerId, story.id, "u_b").getOrThrow()
    fakeWallMs += 5_000L
    repo.markStoryViewed(centerId, story.id, "u_c").getOrThrow()
    assertEquals(3, db.communityDao().getStoryViewCount(centerId, story.id))
  }

  @Test
  fun t11_singleUserViewingMultipleStoriesTrackedIndependently() = runBlocking {
    val s1 = createPublishedStory(authorId = "mgr_1", titleAr = "أولى")
    val s2 = createPublishedStory(authorId = "mgr_1", titleAr = "ثانية")
    repo.markStoryViewed(centerId, s1.id, "u_multi").getOrThrow()
    val viewed = repo.observeViewedStoryIds(centerId, "u_multi").first()
    assertTrue(s1.id in viewed)
    assertFalse(s2.id in viewed)
  }

  @Test
  fun t12_centerIdIsolationBlocksCrossCenterViewRecording() = runBlocking {
    val story = createPublishedStory(cid = centerId, authorId = "mgr_1")
    repo.markStoryViewed(otherCenterId, story.id, "foreign_user").getOrThrow()
    assertEquals(0, db.communityDao().getStoryViewCount(centerId, story.id))
    assertEquals(0, db.communityDao().getStoryViewCount(otherCenterId, story.id))
  }

  @Test
  fun t13_centerIdIsolationBlocksCrossCenterViewersListAndCount() = runBlocking {
    val story = createPublishedStory(cid = centerId, authorId = "mgr_1")
    val err = repo.getStoryViewers(otherCenterId, story.id, "mgr_1", canManageContent = true).exceptionOrNull()
    assertTrue(err is ContentOperationException && err.code == ContentErrorCode.CENTER_MISMATCH)
    val countErr = repo.getStoryViewCount(otherCenterId, story.id, "mgr_1", canManageContent = true).exceptionOrNull()
    assertTrue(countErr is ContentOperationException && countErr.code == ContentErrorCode.CENTER_MISMATCH)
  }

  @Test
  fun t14_viewersListIsOrderedNewestFirstAndDeduplicated() = runBlocking {
    val story = createPublishedStory(authorId = "mgr_1")
    seedUser("u_first", role = UserRole.STUDENT, nameAr = "الأول")
    seedUser("u_second", role = UserRole.COACH, nameAr = "الثاني")
    repo.markStoryViewed(centerId, story.id, "u_first").getOrThrow()
    fakeWallMs += 10_000L
    repo.markStoryViewed(centerId, story.id, "u_second").getOrThrow()
    val viewers = repo.getStoryViewers(centerId, story.id, "mgr_1", true).getOrThrow()
    assertEquals(listOf("u_second", "u_first"), viewers.map { it.viewerUserId })
  }

  @Test
  fun t15_viewerInfoResolvesNameRoleAndViewedTimestampFromUsersTable() = runBlocking {
    val story = createPublishedStory(authorId = "mgr_1")
    seedUser("u_info", role = UserRole.COACH, nameAr = "المدرب سامي", nameTr = "Antrenör Sami")
    val tView = fakeWallMs
    repo.markStoryViewed(centerId, story.id, "u_info").getOrThrow()
    val info = repo.getStoryViewers(centerId, story.id, "mgr_1", true).getOrThrow().single()
    assertEquals("المدرب سامي", info.displayName.ar)
    assertEquals("Antrenör Sami", info.displayName.tr)
    assertEquals(UserRole.COACH, info.role)
    assertEquals(tView, info.viewedAtEpochMs)
    assertFalse(info.isDeletedUser)
  }

  @Test
  fun t16_deletedOrMissingViewerUserHandledSafelyWithoutCrash() = runBlocking {
    val story = createPublishedStory(authorId = "mgr_1")
    repo.markStoryViewed(centerId, story.id, "u_ghost_deleted").getOrThrow()
    val info = repo.getStoryViewers(centerId, story.id, "mgr_1", true).getOrThrow().single()
    assertTrue(info.isDeletedUser)
    assertNull(info.role)
    assertEquals("مستخدم محذوف", info.displayName.ar)
    assertEquals("Silinmiş Kullanıcı", info.displayName.tr)
  }

  @Test
  fun t17_coachAuthorCanViewInsightsForOwnStoryOnly() = runBlocking {
    repo.updateStoryPublishingSettings(centerId, StoryPublishMode.DIRECT_PUBLISH, StoryPublishMode.VIEW_ONLY, "mgr_1", true)
    val own = createPublishedStory(authorId = "coach_a", authorRole = UserRole.COACH)
    val other = createPublishedStory(authorId = "coach_b", authorRole = UserRole.COACH)
    repo.markStoryViewed(centerId, own.id, "stu_1").getOrThrow()
    repo.markStoryViewed(centerId, other.id, "stu_1").getOrThrow()
    assertEquals(1, repo.getStoryViewCount(centerId, own.id, "coach_a", canManageContent = false).getOrThrow())
    val denied = repo.getStoryViewers(centerId, other.id, "coach_a", canManageContent = false).exceptionOrNull()
    assertTrue(denied is ContentOperationException && denied.code == ContentErrorCode.PERMISSION_DENIED)
  }

  @Test
  fun t18_studentAuthorCanViewInsightsForOwnStoryOnly() = runBlocking {
    repo.updateStoryPublishingSettings(centerId, StoryPublishMode.VIEW_ONLY, StoryPublishMode.DIRECT_PUBLISH, "mgr_1", true)
    val own = createPublishedStory(authorId = "stu_owner", authorRole = UserRole.STUDENT)
    val other = createPublishedStory(authorId = "mgr_owner", authorRole = UserRole.MANAGER)
    repo.markStoryViewed(centerId, own.id, "stu_other").getOrThrow()
    assertEquals(1, repo.getStoryViewers(centerId, own.id, "stu_owner", canManageContent = false).getOrThrow().size)
    val denied = repo.getStoryViewCount(centerId, other.id, "stu_owner", canManageContent = false).exceptionOrNull()
    assertTrue(denied is ContentOperationException && denied.code == ContentErrorCode.PERMISSION_DENIED)
  }

  @Test
  fun t19_managerWithManagePermissionCanViewInsightsForAllStoriesInCenter() = runBlocking {
    repo.updateStoryPublishingSettings(centerId, StoryPublishMode.DIRECT_PUBLISH, StoryPublishMode.VIEW_ONLY, "mgr_1", true)
    val coachStory = createPublishedStory(authorId = "coach_1", authorRole = UserRole.COACH)
    repo.markStoryViewed(centerId, coachStory.id, "stu_1").getOrThrow()
    assertEquals(1, repo.getStoryViewCount(centerId, coachStory.id, "mgr_admin", canManageContent = true).getOrThrow())
    assertEquals(1, repo.getStoryViewers(centerId, coachStory.id, "mgr_admin", canManageContent = true).getOrThrow().size)
  }

  @Test
  fun t20_viewOnlyUserCannotSeeViewCountPillOrAccessOtherViewers() {
    val story =
      AcademyStory(
        id = "str_priv",
        centerId = centerId,
        title = BilingualText("قصة", "Hikaye"),
        subtitle = BilingualText("", ""),
        body = BilingualText("تفاصيل", "Detay"),
        tag = BilingualText("", ""),
        dateLabel = BilingualText("", ""),
        status = StoryPublishStatus.ACTIVE,
        expiresAtEpochMs = System.currentTimeMillis() + STORY_TTL_24H_MS,
        createdByUserId = "other_author",
        createdAtEpochMs = System.currentTimeMillis() - 5_000L,
      )
    assertFalse(canViewStoryInsights(story, requesterUserId = "viewer_stu", canManageContent = false))
    val state =
      AcademyUiState(
        activeCenterId = centerId,
        activeUserId = "viewer_stu",
        currentRole = UserRole.STUDENT,
        language = AppLanguage.AR,
        stories = listOf(story),
        storyViewCounts = mapOf(story.id to 5),
      )
    composeRule.setContent {
      RingFlowTheme { StoriesScreen(state = state, strings = localizedStrings(AppLanguage.AR), onSelectStory = {}) }
    }
    composeRule.waitForIdle()
    assertTrue(composeRule.onAllNodesWithTag("story_view_count_str_priv").fetchSemanticsNodes().isEmpty())
  }

  @Test
  fun t21_authorSeesViewCountPillAndOpensViewersDialog() {
    val story =
      AcademyStory(
        id = "str_owner_ui",
        centerId = centerId,
        title = BilingualText("قصتي", "Hikayem"),
        subtitle = BilingualText("", ""),
        body = BilingualText("محتوى", "İçerik"),
        tag = BilingualText("", ""),
        dateLabel = BilingualText("", ""),
        status = StoryPublishStatus.ACTIVE,
        expiresAtEpochMs = System.currentTimeMillis() + STORY_TTL_24H_MS,
        createdByUserId = "coach_me",
        createdAtEpochMs = System.currentTimeMillis() - 5_000L,
      )
    val state =
      AcademyUiState(
        activeCenterId = centerId,
        activeUserId = "coach_me",
        currentRole = UserRole.COACH,
        language = AppLanguage.AR,
        stories = listOf(story),
        storyViewCounts = mapOf(story.id to 2),
      )
    composeRule.setContent {
      RingFlowTheme {
        StoriesScreen(
          state = state,
          strings = localizedStrings(AppLanguage.AR),
          onSelectStory = {},
          onLoadStoryViewers = {
            Result.success(
              listOf(
                StoryViewerInfo("u1", BilingualText("أحمد", "Ahmet"), UserRole.STUDENT, null, System.currentTimeMillis()),
              ),
            )
          },
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("story_view_count_str_owner_ui").performScrollTo().assertIsDisplayed().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("story_viewers_dialog").assertIsDisplayed()
    composeRule.onNodeWithText("أحمد").assertIsDisplayed()
  }

  @Test
  fun t22_viewersDialogShowsClearEmptyStateWhenZeroViews() {
    val story =
      AcademyStory(
        id = "str_empty_v",
        centerId = centerId,
        title = BilingualText("قصة", "Hikaye"),
        subtitle = BilingualText("", ""),
        body = BilingualText("محتوى", "İçerik"),
        tag = BilingualText("", ""),
        dateLabel = BilingualText("", ""),
      )
    composeRule.setContent {
      RingFlowTheme {
        StoryViewersDialog(
          story = story,
          viewCount = 0,
          language = AppLanguage.AR,
          strings = localizedStrings(AppLanguage.AR),
          onLoadViewers = { Result.success(emptyList()) },
          onDismiss = {},
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("story_viewers_empty_state").assertIsDisplayed()
  }

  @Test
  fun t23_viewedStoryIdsPersistAcrossDatabaseQueriesAndRingUpdatesWhenNewStoryAdded() = runBlocking {
    val s1 = createPublishedStory(authorId = "mgr_1", titleAr = "أولى")
    repo.markStoryViewed(centerId, s1.id, "stu_ring").getOrThrow()
    val afterFirst = repo.observeViewedStoryIds(centerId, "stu_ring").first()
    assertTrue(s1.id in afterFirst)
    val s2 = createPublishedStory(authorId = "mgr_1", titleAr = "ثانية")
    val afterSecond = repo.observeViewedStoryIds(centerId, "stu_ring").first()
    assertTrue(s1.id in afterSecond)
    assertFalse(s2.id in afterSecond) // New story must show as unviewed (golden ring)
  }

  @Test
  fun t24_storyViewerBottomCaptionStaysInsideSafeAreaWithLongScrollableTextRtlAndLtr() {
    val now = System.currentTimeMillis()
    val longBody = (1..20).joinToString(" ") { "نص شرح طويل رقم $it" }
    val story =
      AcademyStory(
        id = "str_caption_insets",
        centerId = centerId,
        title = BilingualText("عنوان طويل", "Uzun Başlık"),
        subtitle = BilingualText("فرعي", "Alt"),
        body = BilingualText(longBody, longBody),
        tag = BilingualText("", ""),
        dateLabel = BilingualText("", ""),
        status = StoryPublishStatus.ACTIVE,
        expiresAtEpochMs = now + STORY_TTL_24H_MS,
        createdByUserId = "mgr_1",
        createdAtEpochMs = now - 5_000L,
      )
    composeRule.setContent {
      RingFlowTheme {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
          StoryPreviewDialog(
            story = story,
            language = AppLanguage.AR,
            strings = localizedStrings(AppLanguage.AR),
            onDismiss = {},
            canViewInsights = true,
            viewCount = 3,
          )
        }
      }
    }
    composeRule.waitForIdle()
    val closeBottom = composeRule.onNodeWithTag("story_preview_close_btn").getUnclippedBoundsInRoot().bottom
    val captionTop = composeRule.onNodeWithTag("story_viewer_bottom_caption").getUnclippedBoundsInRoot().top
    composeRule.onNodeWithTag("story_viewer_stats_btn").assertIsDisplayed()
    assertTrue(closeBottom <= captionTop)
  }

  @Test
  fun t25_storyViewerStatsButtonVisibleOnlyForAuthorizedUsersAndLtrWorks() {
    val now = System.currentTimeMillis()
    val story =
      AcademyStory(
        id = "str_ltr_stats",
        centerId = centerId,
        title = BilingualText("قصة", "Hikaye"),
        subtitle = BilingualText("", ""),
        body = BilingualText("نص", "Metin"),
        tag = BilingualText("", ""),
        dateLabel = BilingualText("", ""),
        status = StoryPublishStatus.ACTIVE,
        expiresAtEpochMs = now + STORY_TTL_24H_MS,
        createdByUserId = "mgr_1",
        createdAtEpochMs = now - 5_000L,
      )
    composeRule.setContent {
      RingFlowTheme {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
          StoryPreviewDialog(
            story = story,
            language = AppLanguage.TR,
            strings = localizedStrings(AppLanguage.TR),
            onDismiss = {},
            canViewInsights = false,
            viewCount = 7,
          )
        }
      }
    }
    composeRule.waitForIdle()
    assertTrue(composeRule.onAllNodesWithTag("story_viewer_stats_btn").fetchSemanticsNodes().isEmpty())
  }

  @Test
  fun t26_actualPublishTimeStarts24hOnApprovalNotOnRequestTime() = runBlocking {
    repo.updateStoryPublishingSettings(centerId, StoryPublishMode.REQUIRES_APPROVAL, StoryPublishMode.VIEW_ONLY, "mgr_1", true)
    val reqTime = fakeWallMs
    val pending = createPublishedStory(authorId = "coach_1", authorRole = UserRole.COACH)
    fakeWallMs += 2 * 60 * 60 * 1000L // +2 hours later
    val approveTime = fakeWallMs
    val approved = repo.approveStory(centerId, pending.id, true).getOrThrow()
    assertEquals(approveTime, approved.createdAtEpochMs)
    assertEquals(approveTime + STORY_TTL_24H_MS, approved.expiresAtEpochMs)
    assertTrue(approved.expiresAtEpochMs > reqTime + STORY_TTL_24H_MS)
  }

  @Test
  fun t27_viewingStoryNeverExtendsExpiryOrChangesPublishTimeOrTimerDuration() = runBlocking {
    val story = createPublishedStory(authorId = "mgr_1")
    val originalCreated = story.createdAtEpochMs
    val originalExpires = story.expiresAtEpochMs
    fakeWallMs += 5 * 60 * 60 * 1000L
    repo.markStoryViewed(centerId, story.id, "stu_1").getOrThrow()
    val reloaded = db.communityDao().getStoryById(story.id)!!
    assertEquals(originalCreated, reloaded.createdAtEpochMs)
    assertEquals(originalExpires, reloaded.expiresAtEpochMs)
    assertEquals(15_000L, STORY_DISPLAY_DURATION_MS)
  }

  @Test
  fun t28_expiredStoryRetainsDataImageUriViewHistoryAndLinkedAchievement() = runBlocking {
    val ach =
      repo.saveAchievement(
        SaveAchievementRequest(
          centerId = centerId,
          titleAr = "إنجاز محفوظ",
          descriptionAr = "وصف",
          discipline = CourseDiscipline.KICKBOXING,
          actorUserId = "mgr_1",
        ),
      ).getOrThrow()
    val story =
      createPublishedStory(
        authorId = "mgr_1",
        imageUri = "content://media/external/images/42",
        achievementId = ach.id,
      )
    repo.markStoryViewed(centerId, story.id, "stu_1").getOrThrow()
    fakeWallMs += STORY_TTL_24H_MS + 10_000L
    assertFalse(repo.isStoryValidAt(story, fakeWallMs))
    val storedStory = db.communityDao().getStoryById(story.id)
    assertNotNull(storedStory)
    assertEquals("content://media/external/images/42", storedStory?.imageUri)
    assertEquals(1, db.communityDao().getStoryViewCount(centerId, story.id))
    assertNotNull(db.communityDao().getAchievementById(ach.id))
  }

  @Test
  fun t29_resolvesViewerFromStudentAndCoachTablesDirectlyWithoutUsersRecord() = runBlocking {
    val story = createPublishedStory(authorId = "mgr_1")
    db.coreDao().upsertStudent(
      SampleAcademyData.students.first().copy(
        studentId = "stu_direct_1",
        centerId = centerId,
        userId = null,
        nationalId = "99999999901",
        name = BilingualText("طالب مباشر", "Doğrudan Öğrenci"),
      ).toEntity(),
    )
    db.coreDao().upsertCoach(
      SampleAcademyData.coaches.first().copy(
        coachId = "cch_direct_1",
        centerId = centerId,
        userId = null,
        name = BilingualText("كابتن مباشر", "Doğrudan Antrenör"),
      ).toEntity(),
    )
    repo.markStoryViewed(centerId, story.id, "stu_direct_1").getOrThrow()
    repo.markStoryViewed(centerId, story.id, "cch_direct_1").getOrThrow()
    val viewers = repo.getStoryViewers(centerId, story.id, "mgr_1", true).getOrThrow()
    val stuViewer = viewers.first { it.viewerUserId == "stu_direct_1" }
    val coachViewer = viewers.first { it.viewerUserId == "cch_direct_1" }
    assertEquals("طالب مباشر", stuViewer.displayName.ar)
    assertEquals("Doğrudan Öğrenci", stuViewer.displayName.tr)
    assertEquals(UserRole.STUDENT, stuViewer.role)
    assertFalse(stuViewer.isDeletedUser)
    assertEquals("كابتن مباشر", coachViewer.displayName.ar)
    assertEquals("Doğrudan Antrenör", coachViewer.displayName.tr)
    assertEquals(UserRole.COACH, coachViewer.role)
    assertFalse(coachViewer.isDeletedUser)
  }

  @Test
  fun t30_resolvesViewerByUsernameAndRoleFallbackTokens() = runBlocking {
    val story = createPublishedStory(authorId = "mgr_1")
    db.coreDao().upsertUser(
      UserEntity(
        userId = "u_with_uname",
        centerId = centerId,
        username = "unique_student_handle",
        passwordHash = "h",
        passwordSalt = "s",
        role = UserRole.STUDENT,
        displayNameAr = "اسم المستخدم الحقيقي",
        displayNameTr = "Gerçek Kullanıcı Adı",
        mustChangePassword = false,
        email = "",
        linkedEntityId = "",
      ),
    )
    repo.markStoryViewed(centerId, story.id, "unique_student_handle").getOrThrow()
    val viewers = repo.getStoryViewers(centerId, story.id, "mgr_1", true).getOrThrow()
    val handleViewer = viewers.first { it.viewerUserId == "unique_student_handle" }
    assertEquals("اسم المستخدم الحقيقي", handleViewer.displayName.ar)
    assertEquals(UserRole.STUDENT, handleViewer.role)
    assertFalse(handleViewer.isDeletedUser)
  }

  @Test
  fun t31_resolvesRoleTokensAndLegacyIdentifiersGracefully() = runBlocking {
    val story = createPublishedStory(authorId = "mgr_author_31")
    repo.markStoryViewed(centerId, story.id, "coach").getOrThrow()
    repo.markStoryViewed(centerId, story.id, "student").getOrThrow()
    val viewers = repo.getStoryViewers(centerId, story.id, "mgr_author_31", true).getOrThrow()
    val coachViewer = viewers.first { it.viewerUserId == "coach" }
    val studentViewer = viewers.first { it.viewerUserId == "student" }
    assertEquals(UserRole.COACH, coachViewer.role)
    assertFalse(coachViewer.isDeletedUser)
    assertEquals(UserRole.STUDENT, studentViewer.role)
    assertFalse(studentViewer.isDeletedUser)
  }
}

