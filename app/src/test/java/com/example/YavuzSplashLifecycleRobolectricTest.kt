package com.example

import android.content.ComponentName
import android.content.Context
import android.os.Looper
import android.util.TypedValue
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.LayoutDirection
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.SampleAcademyData
import com.example.data.local.AcademyDatabase
import com.example.data.preferences.AppPreferencesRepository
import com.example.data.repository.LocalSessionAuthRepository
import com.example.data.repository.OfflineFirstAcademyRepository
import com.example.data.repository.UnconfiguredCloudSyncGateway
import com.example.localization.localizedStrings
import com.example.model.AppLanguage
import com.example.ui.screens.splash.SplashGateInput
import com.example.ui.screens.splash.SplashPhase
import com.example.ui.screens.splash.SplashVideoHandle
import com.example.ui.screens.splash.YavuzSplashGate
import com.example.ui.screens.splash.YavuzSplashPolicy
import com.example.ui.screens.splash.resolveSplashPhase
import com.example.ui.theme.RingFlowTheme
import com.example.ui.viewmodel.AcademyViewModel
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class YavuzSplashLifecycleRobolectricTest {

  @get:Rule
  val composeRule = createComposeRule()

  private class FakeSplashVideoHandle : SplashVideoHandle {
    var pauseCount = 0
    var resumeCount = 0
    var releaseCount = 0

    override fun pause() {
      pauseCount += 1
    }

    override fun resume() {
      resumeCount += 1
    }

    override fun release() {
      releaseCount += 1
    }
  }

  @Test
  fun centerAndFlavorIsolation_allowsOnlyYavuz27CenterAndFlavor() {
    assertTrue(
      YavuzSplashPolicy.isYavuz27Center(
        centerId = SampleAcademyData.YAVUZ27_CENTER_ID,
        flavorEnabled = true,
      ),
    )
    assertTrue(
      YavuzSplashPolicy.isYavuz27Center(
        centerId = "yavuz27",
        flavorEnabled = true,
      ),
    )
    assertTrue(
      YavuzSplashPolicy.isYavuz27Center(
        centerId = SampleAcademyData.LEGACY_PRIMARY_CENTER_ID,
        flavorEnabled = true,
      ),
    )
    assertFalse(
      YavuzSplashPolicy.isYavuz27Center(
        centerId = "ctr_other_academy_002",
        academyNameAr = "أكاديمية أخرى",
        academyNameTr = "Diğer Akademi",
        flavorEnabled = true,
      ),
    )
    assertFalse(
      YavuzSplashPolicy.isYavuz27Center(
        centerId = SampleAcademyData.YAVUZ27_CENTER_ID,
        flavorEnabled = false,
      ),
    )
    assertFalse(
      YavuzSplashPolicy.isYavuz27Center(
        centerId = SampleAcademyData.LEGACY_PRIMARY_CENTER_ID,
        flavorEnabled = false,
      ),
    )
  }

  @Test
  fun resolveSplashPhase_gatesOnSessionInit_videoCompletion_andSafetyTimeout() {
    assertEquals(
      SplashPhase.INITIALIZING,
      resolveSplashPhase(
        SplashGateInput(
          isSessionInitialized = false,
          isYavuz27Center = true,
          videoCompleted = false,
          videoError = false,
          safetyTimeoutReached = false,
          alreadyDismissed = false,
        ),
      ),
    )

    assertEquals(
      SplashPhase.DISMISSED,
      resolveSplashPhase(
        SplashGateInput(
          isSessionInitialized = true,
          isYavuz27Center = false,
          videoCompleted = false,
          videoError = false,
          safetyTimeoutReached = false,
          alreadyDismissed = false,
        ),
      ),
    )

    assertEquals(
      SplashPhase.PLAYING_VIDEO,
      resolveSplashPhase(
        SplashGateInput(
          isSessionInitialized = true,
          isYavuz27Center = true,
          videoCompleted = false,
          videoError = false,
          safetyTimeoutReached = false,
          alreadyDismissed = false,
        ),
      ),
    )

    assertEquals(
      SplashPhase.DISMISSED,
      resolveSplashPhase(
        SplashGateInput(
          isSessionInitialized = true,
          isYavuz27Center = true,
          videoCompleted = true,
          videoError = false,
          safetyTimeoutReached = false,
          alreadyDismissed = false,
        ),
      ),
    )

    assertEquals(
      SplashPhase.DISMISSED,
      resolveSplashPhase(
        SplashGateInput(
          isSessionInitialized = false,
          isYavuz27Center = true,
          videoCompleted = false,
          videoError = false,
          safetyTimeoutReached = true,
          alreadyDismissed = false,
        ),
      ),
    )
  }

  @Test
  fun yavuzCenter_syncsWithInit_hasNoSkipButton_handlesLifecyclePauseResume_andReleasesOnFinish() {
    lateinit var lifecycleRegistry: LifecycleRegistry
    val lifecycleOwner =
      object : LifecycleOwner {
        override val lifecycle: Lifecycle
          get() = lifecycleRegistry
      }
    lifecycleRegistry = LifecycleRegistry(lifecycleOwner).apply {
      currentState = Lifecycle.State.RESUMED
    }
    val fakeHandle = FakeSplashVideoHandle()
    var onFinishedCallback: (() -> Unit)? = null
    var initialized by mutableStateOf(false)
    var language by mutableStateOf(AppLanguage.AR)
    var dismissedCalls = 0

    composeRule.setContent {
      val strings = localizedStrings(language)
      val dir = if (language == AppLanguage.AR) LayoutDirection.Rtl else LayoutDirection.Ltr
      CompositionLocalProvider(
        LocalLifecycleOwner provides lifecycleOwner,
        LocalLayoutDirection provides dir,
      ) {
        RingFlowTheme(darkTheme = true, blackGoldTheme = true) {
          YavuzSplashGate(
            isSessionInitialized = initialized,
            activeCenterId = SampleAcademyData.YAVUZ27_CENTER_ID,
            academyNameAr = "نادي يافوز 27",
            academyNameTr = "YAVUZ27 Kickboxing",
            strings = strings,
            flavorEnabled = true,
            safetyTimeoutMs = 15_000L,
            postInitVideoSafetyMs = 15_000L,
            playerHandleFactory = { onFinished, _ ->
              onFinishedCallback = onFinished
              fakeHandle
            },
            onSplashDismissed = { dismissedCalls += 1 },
          ) { _ ->
            Text("MainContent", modifier = Modifier.testTag("destination_content"))
          }
        }
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("yavuz_splash_overlay").assertIsDisplayed()
    composeRule.onNodeWithTag("yavuz_splash_poster_image").assertIsDisplayed()
    composeRule.mainClock.advanceTimeBy(500L)
    composeRule.waitForIdle()
    // Initializing before session completes: overlay shown, destination NOT yet mounted, no Skip button
    composeRule.onNodeWithTag("yavuz_splash_init_indicator").assertIsDisplayed()
    composeRule.onNodeWithText("جارٍ تهيئة النظام والهوية...").assertIsDisplayed()
    composeRule.onNodeWithTag("splash_skip_button").assertDoesNotExist()
    assertTrue(composeRule.onAllNodesWithTag("destination_content").fetchSemanticsNodes().isEmpty())

    // Switching language during init updates RTL/LTR copy cleanly
    language = AppLanguage.TR
    composeRule.waitForIdle()
    composeRule.onNodeWithText("Sistem ve oturum hazırlanıyor...").assertIsDisplayed()
    composeRule.onNodeWithTag("splash_skip_button").assertDoesNotExist()

    // Session initialization completes -> video phase activates & destination mounts underneath
    initialized = true
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("yavuz_splash_video_view").assertIsDisplayed()
    composeRule.onNodeWithTag("splash_skip_button").assertDoesNotExist()
    composeRule.onNodeWithTag("destination_content").assertExists()

    // Lifecycle pause/resume dispatches pause/resume on active player handle
    composeRule.runOnUiThread { lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE) }
    composeRule.waitForIdle()
    assertEquals(1, fakeHandle.pauseCount)

    composeRule.runOnUiThread { lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME) }
    composeRule.waitForIdle()
    assertEquals(1, fakeHandle.resumeCount)

    // Natural video completion releases player immediately and dismisses splash
    composeRule.runOnUiThread { onFinishedCallback?.invoke() }
    composeRule.waitForIdle()
    composeRule.waitUntil(timeoutMillis = 3_000L) {
      composeRule.onAllNodesWithTag("yavuz_splash_overlay").fetchSemanticsNodes().isEmpty()
    }
    assertTrue(fakeHandle.releaseCount >= 1)
    assertEquals(1, dismissedCalls)
    composeRule.onNodeWithTag("destination_content").assertIsDisplayed()
  }

  @Test
  fun nonYavuzCenter_bypassesVideoSplashCompletelyAfterInitialization() {
    val fakeHandle = FakeSplashVideoHandle()
    var initialized by mutableStateOf(false)
    var dismissedCalls = 0

    composeRule.setContent {
      YavuzSplashGate(
        isSessionInitialized = initialized,
        activeCenterId = "ctr_other_club_002",
        academyNameAr = "أكاديمية السلام",
        academyNameTr = "Barış Spor Akademisi",
        strings = localizedStrings(AppLanguage.TR),
        flavorEnabled = true,
        safetyTimeoutMs = 15_000L,
        postInitVideoSafetyMs = 15_000L,
        playerHandleFactory = { _, _ -> fakeHandle },
        onSplashDismissed = { dismissedCalls += 1 },
      ) { _ ->
        Text("OtherCenterHome", modifier = Modifier.testTag("other_center_home"))
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("yavuz_splash_overlay").assertIsDisplayed()
    assertTrue(composeRule.onAllNodesWithTag("yavuz_splash_video_view").fetchSemanticsNodes().isEmpty())

    // Once session initializes for another center, splash exits immediately without playing video
    initialized = true
    composeRule.waitUntil(timeoutMillis = 3_000L) {
      composeRule.onAllNodesWithTag("yavuz_splash_overlay").fetchSemanticsNodes().isEmpty()
    }
    assertTrue(composeRule.onAllNodesWithTag("yavuz_splash_video_view").fetchSemanticsNodes().isEmpty())
    assertEquals(1, dismissedCalls)
    composeRule.onNodeWithTag("other_center_home").assertIsDisplayed()
  }

  @Test
  fun safetyTimeout_dismissesSplashAndReleasesPlayerEvenIfVideoNeverCompletes() {
    val fakeHandle = FakeSplashVideoHandle()
    var dismissedCalls = 0

    composeRule.setContent {
      YavuzSplashGate(
        isSessionInitialized = true,
        activeCenterId = SampleAcademyData.YAVUZ27_CENTER_ID,
        academyNameAr = "YAVUZ27",
        academyNameTr = "YAVUZ27",
        strings = localizedStrings(AppLanguage.AR),
        flavorEnabled = true,
        safetyTimeoutMs = 250L,
        postInitVideoSafetyMs = 250L,
        playerHandleFactory = { _, _ -> fakeHandle },
        onSplashDismissed = { dismissedCalls += 1 },
      ) { _ ->
        Text("RecoveredDestination", modifier = Modifier.testTag("recovered_destination"))
      }
    }

    composeRule.waitUntil(timeoutMillis = 5_000L) {
      composeRule.onAllNodesWithTag("yavuz_splash_overlay").fetchSemanticsNodes().isEmpty()
    }
    assertTrue(fakeHandle.releaseCount >= 1)
    assertEquals(1, dismissedCalls)
    composeRule.onNodeWithTag("recovered_destination").assertIsDisplayed()
  }

  @Test
  fun academyViewModel_marksSessionInitializedAfterRealBootstrap_andPreservesAcrossLogout() =
    runBlocking {
      val context = ApplicationProvider.getApplicationContext<Context>()
      val tempDir = File(context.cacheDir, "splash_vm_test_${System.nanoTime()}").apply { mkdirs() }
      val db =
        Room.databaseBuilder(context, AcademyDatabase::class.java, File(tempDir, "academy.db").absolutePath)
          .allowMainThreadQueries()
          .build()
      val prefsScope = CoroutineScope(Dispatchers.IO + Job())
      try {
        val prefsRepo =
          AppPreferencesRepository(
            PreferenceDataStoreFactory.create(
              scope = prefsScope,
              produceFile = { File(tempDir, "prefs.preferences_pb") },
            ),
          )
        val academyRepo = OfflineFirstAcademyRepository(db, prefsRepo)
        val authRepo =
          LocalSessionAuthRepository(
            coreDao = db.coreDao(),
            academyRepository = academyRepo,
            preferencesRepository = prefsRepo,
            cloudSyncGateway = UnconfiguredCloudSyncGateway(),
          )
        val vm = AcademyViewModel(academyRepo, authRepo)
        assertFalse(vm.uiState.value.isSessionInitialized)

        val collectorJob = launch(Dispatchers.Default) { vm.uiState.collect {} }
        try {
          val deadline = System.currentTimeMillis() + 10_000L
          while (System.currentTimeMillis() < deadline && !vm.uiState.value.isSessionInitialized) {
            shadowOf(Looper.getMainLooper()).idle()
            delay(20L)
          }
          assertTrue(vm.uiState.value.isSessionInitialized)
          assertEquals(SampleAcademyData.YAVUZ27_CENTER_ID, vm.uiState.value.activeCenterId)

          vm.logout()
          shadowOf(Looper.getMainLooper()).idle()
          delay(100L)
          shadowOf(Looper.getMainLooper()).idle()
          assertTrue(vm.uiState.value.isSessionInitialized)
        } finally {
          collectorJob.cancelAndJoin()
        }
      } finally {
        prefsScope.coroutineContext[Job]?.cancelAndJoin()
        prefsScope.cancel()
        if (db.isOpen) db.close()
        tempDir.deleteRecursively()
      }
    }

  @Test
  fun systemSplashTheme_matchesVideoBackground_preservesIcon_andSetsPostSplashTheme() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val activityInfo =
      context.packageManager.getActivityInfo(ComponentName(context, MainActivity::class.java), 0)
    assertEquals(R.style.Theme_Yavuz27_Starting, activityInfo.themeResource)

    val splashTheme = context.resources.newTheme().apply {
      applyStyle(R.style.Theme_Yavuz27_Starting, true)
    }

    val bgValue = TypedValue()
    assertTrue(
      splashTheme.resolveAttribute(androidx.core.splashscreen.R.attr.windowSplashScreenBackground, bgValue, true),
    )
    assertEquals(0xFF090E11.toInt(), bgValue.data)

    val iconValue = TypedValue()
    assertTrue(
      splashTheme.resolveAttribute(androidx.core.splashscreen.R.attr.windowSplashScreenAnimatedIcon, iconValue, true),
    )
    assertEquals(R.drawable.yavuz_splash_launch_poster, iconValue.resourceId)

    val postThemeValue = TypedValue()
    assertTrue(
      splashTheme.resolveAttribute(androidx.core.splashscreen.R.attr.postSplashScreenTheme, postThemeValue, true),
    )
    assertEquals(R.style.Theme_MyApplication, postThemeValue.resourceId)

    val postTheme = context.resources.newTheme().apply {
      applyStyle(R.style.Theme_MyApplication, true)
    }
    val postBgValue = TypedValue()
    assertTrue(postTheme.resolveAttribute(android.R.attr.windowBackground, postBgValue, true))
    assertEquals(0xFF090E11.toInt(), postBgValue.data)
  }
}
