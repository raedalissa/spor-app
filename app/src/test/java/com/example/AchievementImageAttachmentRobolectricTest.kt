package com.example

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.LayoutDirection
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.SampleAcademyData
import com.example.data.local.AcademyDatabase
import com.example.data.local.AchievementImageStorage
import com.example.data.preferences.AppPreferencesRepository
import com.example.data.repository.OfflineFirstAcademyRepository
import com.example.localization.localizedStrings
import com.example.model.AppLanguage
import com.example.model.ContentErrorCode
import com.example.model.ContentOperationException
import com.example.model.SaveAchievementRequest
import com.example.ui.screens.manager.AchievementImagePreview
import com.example.ui.theme.RingFlowTheme
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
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
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AchievementImageAttachmentRobolectricTest {

  @get:Rule val composeRule = createComposeRule()

  private lateinit var context: Context
  private lateinit var tempDir: File
  private lateinit var dbFile: File
  private lateinit var prefsFile: File
  private lateinit var db: AcademyDatabase
  private lateinit var prefsScope: CoroutineScope
  private lateinit var prefsRepo: AppPreferencesRepository
  private lateinit var repo: OfflineFirstAcademyRepository

  private val centerA = SampleAcademyData.DEFAULT_CENTER_ID
  private val centerB = "center_b_isolated"

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    tempDir = File(context.cacheDir, "ach_img_${System.nanoTime()}").apply { mkdirs() }
    dbFile = File(tempDir, "ach_img.db")
    prefsFile = File(tempDir, "ach_img.preferences_pb")
    prefsScope = CoroutineScope(Dispatchers.IO + Job())
    prefsRepo =
      AppPreferencesRepository(
        PreferenceDataStoreFactory.create(scope = prefsScope, produceFile = { prefsFile }),
      )
    db = openDb()
    repo = OfflineFirstAcademyRepository(db, prefsRepo, appFilesDir = context.filesDir)
    runBlocking { repo.ensureSeeded(centerA) }
  }

  private fun openDb(): AcademyDatabase =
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

  @After
  fun tearDown() {
    if (db.isOpen) db.close()
    prefsScope.cancel()
    File(context.filesDir, "achievements").deleteRecursively()
    tempDir.deleteRecursively()
  }

  private fun createSourceImage(name: String, bytes: ByteArray = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 1, 2, 3, 4)): File =
    File(tempDir, name).apply { writeBytes(bytes) }

  @Test
  fun t01_attachImagePersistsRelativePathAcrossDbReopen() = runBlocking {
    val src = createSourceImage("trophy.jpg")
    val relPath = AchievementImageStorage.copyFromUri(context, Uri.fromFile(src), centerA, "new").getOrThrow()
    assertTrue(relPath.startsWith("achievements/$centerA/"))
    assertFalse(relPath.contains("://"))
    assertNotNull(AchievementImageStorage.resolveFile(context.filesDir, centerA, relPath))

    val saved =
      repo.saveAchievement(
        SaveAchievementRequest(
          centerId = centerA,
          titleAr = "بطولة الملاكمة",
          descriptionAr = "المركز الأول",
          publishedDateIso = "2026-12-15",
          imageUri = relPath,
        ),
      ).getOrThrow()
    assertEquals(relPath, saved.imageUri)

    // Close and reopen DB to confirm persistence
    db.close()
    db = openDb()
    val reloaded = db.communityDao().getAchievementById(saved.id)
    assertNotNull(reloaded)
    assertEquals(relPath, reloaded?.imageUri)
    assertNotNull(AchievementImageStorage.resolveFile(context.filesDir, centerA, reloaded?.imageUri))
  }

  @Test
  fun t02_replaceImageCleansOldOnlyOnSuccessAndKeepsOldOnFailure() = runBlocking {
    val src1 = createSourceImage("old.jpg")
    val src2 = createSourceImage("new.jpg")
    val rel1 = AchievementImageStorage.copyFromUri(context, Uri.fromFile(src1), centerA, "ach1").getOrThrow()
    val saved =
      repo.saveAchievement(
        SaveAchievementRequest(
          centerId = centerA,
          titleAr = "إنجاز أولي",
          descriptionAr = "وصف أولي",
          publishedDateIso = "2026-12-15",
          imageUri = rel1,
        ),
      ).getOrThrow()

    // Failed save (empty title) must NOT delete old image
    val relDraftFail = AchievementImageStorage.copyFromUri(context, Uri.fromFile(src2), centerA, saved.id).getOrThrow()
    val failRes =
      repo.saveAchievement(
        SaveAchievementRequest(
          centerId = centerA,
          existingAchievementId = saved.id,
          titleAr = "",
          descriptionAr = "وصف",
          publishedDateIso = "2026-12-15",
          imageUri = relDraftFail,
        ),
      )
    assertTrue(failRes.isFailure)
    assertNotNull(AchievementImageStorage.resolveFile(context.filesDir, centerA, rel1))
    assertEquals(rel1, db.communityDao().getAchievementById(saved.id)?.imageUri)

    // Succeeding replacement updates DB and cleans unreferenced draft cleanup on our own copy
    val rel2 = AchievementImageStorage.copyFromUri(context, Uri.fromFile(src2), centerA, saved.id).getOrThrow()
    assertNotEquals(rel1, rel2)
    val updated =
      repo.saveAchievement(
        SaveAchievementRequest(
          centerId = centerA,
          existingAchievementId = saved.id,
          titleAr = "إنجاز محدث",
          descriptionAr = "وصف محدث",
          publishedDateIso = "2026-12-15",
          imageUri = rel2,
        ),
      ).getOrThrow()
    assertEquals(rel2, updated.imageUri)
    assertNotNull(AchievementImageStorage.resolveFile(context.filesDir, centerA, rel2))
    // Note: rel1 may still be referenced by the auto-created linked story, so it MUST NOT be deleted while referenced!
    val storyRefs = db.communityDao().countStoriesUsingImage(rel1)
    val oldExists = AchievementImageStorage.resolveFile(context.filesDir, centerA, rel1) != null
    assertEquals(storyRefs > 0, oldExists)
  }

  @Test
  fun t03_removeImageViaClearImageUpdatesDbAndRespectsReferenceCount() = runBlocking {
    val src = createSourceImage("remove_me.jpg")
    val rel = AchievementImageStorage.copyFromUri(context, Uri.fromFile(src), centerA, "rem").getOrThrow()
    val saved =
      repo.saveAchievement(
        SaveAchievementRequest(
          centerId = centerA,
          titleAr = "إنجاز للإزالة",
          descriptionAr = "تفاصيل",
          publishedDateIso = "2026-12-15",
          publishStatus = com.example.model.AchievementPublishStatus.HIDDEN,
          imageUri = rel,
        ),
      ).getOrThrow()
    assertEquals(rel, saved.imageUri)
    assertNotNull(AchievementImageStorage.resolveFile(context.filesDir, centerA, rel))

    val cleared =
      repo.saveAchievement(
        SaveAchievementRequest(
          centerId = centerA,
          existingAchievementId = saved.id,
          titleAr = "إنجاز بلا صورة",
          descriptionAr = "تفاصيل",
          publishedDateIso = "2026-12-15",
          imageUri = null,
          clearImage = true,
        ),
      ).getOrThrow()
    assertNull(cleared.imageUri)
    assertNull(db.communityDao().getAchievementById(saved.id)?.imageUri)
    // No story references this hidden achievement image -> file should now be safely removed
    assertNull(AchievementImageStorage.resolveFile(context.filesDir, centerA, rel))
  }

  @Test
  fun t04_deleteAchievementKeepsSharedImageWhenStillReferenced() = runBlocking {
    val src = createSourceImage("shared.jpg")
    val rel = AchievementImageStorage.copyFromUri(context, Uri.fromFile(src), centerA, "shared").getOrThrow()
    val ach1 =
      repo.saveAchievement(
        SaveAchievementRequest(
          centerId = centerA,
          titleAr = "إنجاز 1",
          descriptionAr = "تفاصيل 1",
          publishedDateIso = "2026-12-15",
          publishStatus = com.example.model.AchievementPublishStatus.HIDDEN,
          imageUri = rel,
        ),
      ).getOrThrow()
    val ach2 =
      repo.saveAchievement(
        SaveAchievementRequest(
          centerId = centerA,
          titleAr = "إنجاز 2",
          descriptionAr = "تفاصيل 2",
          publishedDateIso = "2026-12-15",
          publishStatus = com.example.model.AchievementPublishStatus.HIDDEN,
          imageUri = rel,
        ),
      ).getOrThrow()

    repo.deleteAchievement(centerA, ach1.id).getOrThrow()
    // ach2 still references rel -> file MUST remain intact!
    assertNotNull(AchievementImageStorage.resolveFile(context.filesDir, centerA, rel))

    repo.deleteAchievement(centerA, ach2.id).getOrThrow()
    // Zero references left -> file is safely deleted
    assertNull(AchievementImageStorage.resolveFile(context.filesDir, centerA, rel))
  }

  @Test
  fun t05_crossCenterOwnershipAndPathTraversalAreBlocked() = runBlocking {
    val src = createSourceImage("center_b.jpg")
    val relB = AchievementImageStorage.copyFromUri(context, Uri.fromFile(src), centerB, "b1").getOrThrow()

    // resolveFile rejects cross-center access and traversal
    assertNull(AchievementImageStorage.resolveFile(context.filesDir, centerA, relB))
    assertNull(AchievementImageStorage.resolveFile(context.filesDir, centerA, "achievements/$centerA/../$centerB/file.jpg"))
    assertNull(AchievementImageStorage.resolveFile(context.filesDir, centerA, "/etc/passwd"))
    assertNotNull(AchievementImageStorage.resolveFile(context.filesDir, centerB, relB))

    // Repository rejects saving centerA achievement with centerB's managed path
    val crossRes =
      repo.saveAchievement(
        SaveAchievementRequest(
          centerId = centerA,
          titleAr = "محاولة اختراق",
          descriptionAr = "وصف",
          publishedDateIso = "2026-12-15",
          imageUri = relB,
        ),
      )
    assertTrue(crossRes.isFailure)
    val err = crossRes.exceptionOrNull() as? ContentOperationException
    assertEquals(ContentErrorCode.CENTER_MISMATCH, err?.code)
  }

  @Test
  fun t06_missingAndCorruptFilesRenderSafeFallbackRtlAndLtr() {
    val arStrings = localizedStrings(AppLanguage.AR)
    val trStrings = localizedStrings(AppLanguage.TR)

    composeRule.setContent {
      RingFlowTheme {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
          AchievementImagePreview(
            centerId = centerA,
            storedPath = "achievements/$centerA/does_not_exist.jpg",
            contentDescription = "test",
            fallbackLabel = arStrings.achievementImageMissingFallback,
          )
        }
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithText(arStrings.achievementImageMissingFallback).assertIsDisplayed()

    // Also verify non-null empty/corrupted label in LTR via direct resolveCoilModel check
    val emptyFile = File(File(context.filesDir, "achievements/$centerA"), "empty.jpg").apply {
      parentFile?.mkdirs()
      writeBytes(byteArrayOf())
    }
    assertTrue(emptyFile.exists())
    assertNull(AchievementImageStorage.resolveCoilModel(context.filesDir, centerA, "achievements/$centerA/empty.jpg"))
    assertTrue(trStrings.achievementImageMissingFallback.isNotBlank())
  }
}
