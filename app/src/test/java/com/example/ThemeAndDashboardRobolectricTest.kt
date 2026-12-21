package com.example

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onChild
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.LayoutDirection
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.example.data.preferences.AppPreferencesRepository
import com.example.localization.localizedStrings
import com.example.model.AppLanguage
import com.example.model.BilingualText
import com.example.model.ConversationStatus
import com.example.model.DirectConversation
import com.example.model.ManagerDestination
import com.example.model.Student
import com.example.model.StudentListItem
import com.example.model.Subscription
import com.example.model.SubscriptionStatus
import com.example.model.ThemePreference
import com.example.model.User
import com.example.model.UserRole
import com.example.ui.screens.manager.ManagerDashboardScreen
import com.example.ui.screens.manager.ManagerShell
import com.example.ui.screens.manager.SettingsScreen
import com.example.ui.theme.RingFlowTheme
import com.example.ui.viewmodel.AcademyUiState
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w320dp-h640dp-mdpi")
class ThemeAndDashboardRobolectricTest {

  @get:Rule val composeRule = createComposeRule()

  @Test
  fun defaultThemeIsBlackGold_andSwitchingPersistsAllOptions() = runBlocking {
    val scope = CoroutineScope(Dispatchers.IO + Job())
    val file = File.createTempFile("theme_prefs_test_", ".preferences_pb")
    file.deleteOnExit()
    try {
      val dataStore =
        PreferenceDataStoreFactory.create(
          scope = scope,
          produceFile = { file },
        )
      val repo = AppPreferencesRepository(dataStore)

      // Default must be BLACK_GOLD
      assertEquals(ThemePreference.BLACK_GOLD, repo.settingsFlow.first().themePreference)
      assertEquals(ThemePreference.BLACK_GOLD, AcademyUiState().themePreference)

      // Classic Light persists
      repo.setThemePreference(ThemePreference.LIGHT)
      assertEquals(ThemePreference.LIGHT, repo.settingsFlow.first().themePreference)

      // Classic Dark persists
      repo.setThemePreference(ThemePreference.DARK)
      assertEquals(ThemePreference.DARK, repo.settingsFlow.first().themePreference)

      // System persists
      repo.setThemePreference(ThemePreference.SYSTEM)
      assertEquals(ThemePreference.SYSTEM, repo.settingsFlow.first().themePreference)

      // Switching back to Black & Gold persists
      repo.setThemePreference(ThemePreference.BLACK_GOLD)
      assertEquals(ThemePreference.BLACK_GOLD, repo.settingsFlow.first().themePreference)
    } finally {
      scope.cancel()
      file.delete()
    }
  }

  @Test
  fun managerDashboardRendersIdentityWelcomeAndHubInArabicRtl() {
    var navigated: ManagerDestination? = null
    val state =
      AcademyUiState(
        language = AppLanguage.AR,
        themePreference = ThemePreference.BLACK_GOLD,
        activeUser =
          User(
            userId = "u_mgr_1",
            centerId = "center_1",
            role = UserRole.MANAGER,
            displayName = BilingualText(ar = "أحمد المدير", tr = "Ahmet Yönetici"),
          ),
      )

    composeRule.setContent {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        RingFlowTheme(darkTheme = true, blackGoldTheme = true) {
          ManagerDashboardScreen(
            state = state,
            strings = localizedStrings(AppLanguage.AR),
            onNavigate = { navigated = it },
            onRenewSubscription = {},
            onToggleLanguage = {},
          )
        }
      }
    }

    composeRule.onNodeWithTag("dashboard_identity_header").assertIsDisplayed()
    composeRule.onNodeWithTag("dashboard_welcome_card").assertIsDisplayed()
    composeRule.onNodeWithTag("dashboard_list").performScrollToNode(hasTestTag("dashboard_kpi_STUDENTS"))
    composeRule.onNodeWithTag("dashboard_kpi_STUDENTS").assertIsDisplayed()
    composeRule.onNodeWithTag("dashboard_list").performScrollToNode(hasTestTag("dashboard_kpi_COACHES"))
    composeRule.onNodeWithTag("dashboard_kpi_COACHES").assertIsDisplayed()
    composeRule.onNodeWithTag("dashboard_list").performScrollToNode(hasTestTag("dashboard_kpi_COURSES"))
    composeRule.onNodeWithTag("dashboard_kpi_COURSES").assertIsDisplayed()
    composeRule.onNodeWithTag("dashboard_list").performScrollToNode(hasTestTag("dashboard_kpi_ENROLLMENT_REQUESTS"))
    composeRule.onNodeWithTag("dashboard_kpi_ENROLLMENT_REQUESTS").performClick()
    assertEquals(ManagerDestination.ENROLLMENT_REQUESTS, navigated)

    composeRule.onNodeWithTag("manager_settings_button").assertIsDisplayed().performClick()
    assertEquals(ManagerDestination.SETTINGS, navigated)

    // Quick Management: ONLY 6 items in pairs:
    // (Stories | Achievements), (Courses | Schedule), (Finance | Coach Finance)
    composeRule.onNodeWithTag("dashboard_list").performScrollToNode(hasTestTag("dashboard_hub_STORIES"))
    composeRule.onNodeWithTag("dashboard_hub_STORIES").assertIsDisplayed().performClick()
    assertEquals(ManagerDestination.STORIES, navigated)

    listOf(
      "dashboard_hub_ACHIEVEMENTS",
      "dashboard_hub_COURSES",
      "dashboard_hub_SCHEDULE",
      "dashboard_hub_FINANCE",
      "dashboard_hub_COACH_FINANCE",
    ).forEach { tag ->
      composeRule.onNodeWithTag("dashboard_list").performScrollToNode(hasTestTag(tag))
      composeRule.onNodeWithTag(tag).assertIsDisplayed()
    }

    // Removed duplicates must NOT exist in Quick Management
    listOf(
      "dashboard_hub_COACHES",
      "dashboard_hub_ENROLLMENT_REQUESTS",
      "dashboard_hub_MESSAGES",
      "dashboard_hub_REPORTS",
    ).forEach { removedTag ->
      composeRule.onNodeWithTag(removedTag).assertDoesNotExist()
    }

    // Notifications section renamed to "إشعارات" and placed directly above Finance Summary
    composeRule.onNodeWithTag("dashboard_list").performScrollToNode(hasTestTag("dashboard_notifications_section"))
    composeRule.onNodeWithText("إشعارات").assertIsDisplayed()
    composeRule.onNodeWithText("ما يحتاج انتباهك").assertDoesNotExist()
    val notifBounds = composeRule.onNodeWithTag("dashboard_notifications_section").getUnclippedBoundsInRoot()

    composeRule.onNodeWithTag("dashboard_list").performScrollToNode(hasTestTag("dashboard_finance_summary_card"))
    composeRule.onNodeWithTag("dashboard_finance_summary_card").assertIsDisplayed()
    val notifTopAfterScroll =
      composeRule.onNodeWithTag("dashboard_notifications_section").getUnclippedBoundsInRoot().top
    val financeTopAfterScroll =
      composeRule.onNodeWithTag("dashboard_finance_summary_section").getUnclippedBoundsInRoot().top
    assertTrue("Notifications section should have positive height", notifBounds.bottom > notifBounds.top)
    assertTrue(
      "Notifications section must appear directly above Finance Summary",
      notifTopAfterScroll < financeTopAfterScroll,
    )
  }

  @Test
  fun managerDashboardRendersCleanlyInTurkishLtr() {
    var navigated: ManagerDestination? = null
    val state =
      AcademyUiState(
        language = AppLanguage.TR,
        themePreference = ThemePreference.BLACK_GOLD,
        activeUser =
          User(
            userId = "u_mgr_1",
            centerId = "center_1",
            role = UserRole.MANAGER,
            displayName = BilingualText(ar = "أحمد المدير", tr = "Ahmet Yönetici"),
          ),
      )

    composeRule.setContent {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        RingFlowTheme(darkTheme = true, blackGoldTheme = true) {
          ManagerDashboardScreen(
            state = state,
            strings = localizedStrings(AppLanguage.TR),
            onNavigate = { navigated = it },
            onRenewSubscription = {},
            onToggleLanguage = {},
          )
        }
      }
    }

    composeRule.onNodeWithTag("dashboard_identity_header").assertIsDisplayed()
    composeRule.onNodeWithTag("dashboard_welcome_card").assertIsDisplayed()
    composeRule.onNodeWithTag("dashboard_list").performScrollToNode(hasTestTag("dashboard_hub_SCHEDULE"))
    composeRule.onNodeWithTag("dashboard_hub_SCHEDULE").performClick()
    assertEquals(ManagerDestination.SCHEDULE, navigated)
  }

  @Test
  fun expiringSubscriptions_requiresListSelectionAndExplicitConfirmation() {
    val renewedIds = mutableListOf<String>()
    val student1 =
      Student(
        studentId = "stu_exp_1",
        centerId = "center_1",
        name = BilingualText(ar = "يوسف علي", tr = "Yusuf Ali"),
        phone = "05351112233",
        age = 18,
        beltOrLevel = BilingualText(ar = "مبتدئ", tr = "Başlangıç"),
        attendanceRate = 90,
      )
    val sub1 =
      Subscription(
        subscriptionId = "sub_exp_1",
        centerId = "center_1",
        studentId = "stu_exp_1",
        courseId = "crs_1",
        planTitle = BilingualText(ar = "ملاكمة", tr = "Boks"),
        amount = 1500,
        startDateIso = "2026-11-15",
        endDateIso = "2026-12-15",
        startDateEpochMs = 1L,
        endDateEpochMs = 2L,
        daysRemaining = 3,
        status = SubscriptionStatus.EXPIRING_SOON,
        studentNameSnapshot = student1.name,
      )
    val item1 =
      StudentListItem(
        student = student1,
        primaryCourse = null,
        primaryEnrollment = null,
        latestSubscription = sub1,
      )

    val state =
      AcademyUiState(
        activeCenterId = "center_1",
        currentRole = UserRole.MANAGER,
        language = AppLanguage.AR,
        students = listOf(item1),
        activeUser =
          User(
            userId = "mgr_1",
            centerId = "center_1",
            role = UserRole.MANAGER,
            displayName = BilingualText(ar = "أحمد المدير", tr = "Ahmet Yönetici"),
          ),
      )

    composeRule.setContent {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        RingFlowTheme(darkTheme = true, blackGoldTheme = true) {
          ManagerDashboardScreen(
            state = state,
            strings = localizedStrings(AppLanguage.AR),
            onNavigate = {},
            onRenewSubscription = { renewedIds.add(it) },
            onToggleLanguage = {},
          )
        }
      }
    }

    // 1. Tap the expiring subscriptions row in "ما يحتاج انتباهك" -> opens list, MUST NOT renew automatically
    composeRule
      .onNodeWithTag("dashboard_list")
      .performScrollToNode(hasTestTag("attention_expiring_subscriptions_row"))
    composeRule.onNodeWithTag("attention_expiring_subscriptions_row").performClick()
    composeRule.onNodeWithTag("expiring_subscriptions_dialog").assertIsDisplayed()
    composeRule.onNodeWithText("يوسف علي").assertIsDisplayed()
    assertTrue("Clicking attention row must NOT renew automatically", renewedIds.isEmpty())

    // 2. Tap Renew on student -> opens confirmation dialog, still MUST NOT renew yet
    composeRule.onNodeWithTag("renew_stu_exp_1_button").performClick()
    composeRule.onNodeWithTag("confirm_renew_subscription_dialog").assertIsDisplayed()
    assertTrue("Must NOT renew before explicit confirmation", renewedIds.isEmpty())

    // 3. Cancel -> zero renewals executed
    composeRule.onNodeWithTag("cancel_renew_subscription_btn").performClick()
    assertTrue("Cancel must NOT renew", renewedIds.isEmpty())

    // 4. Open confirmation again and confirm -> renews ONLY the selected studentId
    composeRule.onNodeWithTag("renew_stu_exp_1_button").performClick()
    composeRule.onNodeWithTag("confirm_renew_subscription_btn").performClick()
    assertEquals(listOf("stu_exp_1"), renewedIds)
  }

  @Test
  fun settingsScreen_aboutButtonAndLogoutConfirmationFlow() {
    var aboutOpened = false
    var loggedOut = false
    val state =
      AcademyUiState(
        language = AppLanguage.AR,
        themePreference = ThemePreference.BLACK_GOLD,
        activeUser =
          User(
            userId = "u_mgr_1",
            centerId = "center_1",
            role = UserRole.MANAGER,
            displayName = BilingualText(ar = "أحمد المدير", tr = "Ahmet Yönetici"),
          ),
      )

    composeRule.setContent {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        RingFlowTheme(darkTheme = true, blackGoldTheme = true) {
          SettingsScreen(
            state = state,
            strings = localizedStrings(AppLanguage.AR),
            onUpdateProfile = {},
            onClearSettingsFeedback = {},
            onSelectLanguage = {},
            onSelectTheme = {},
            onLogout = { loggedOut = true },
            onOpenAbout = { aboutOpened = true },
            onOpenSetupWizard = {},
            onResetDemoData = {},
          )
        }
      }
    }

    // 1. About button inside Settings works
    composeRule.onNodeWithTag("settings_list").performScrollToNode(hasTestTag("settings_about_button"))
    composeRule.onNodeWithTag("settings_about_button").assertIsDisplayed().performClick()
    assertTrue("About button should invoke onOpenAbout", aboutOpened)

    // 2. Logout opens confirmation dialog; cancel does NOT log out
    composeRule.onNodeWithTag("settings_list").performScrollToNode(hasTestTag("logout_button"))
    composeRule.onNodeWithTag("logout_button").assertIsDisplayed().performClick()
    composeRule.onNodeWithTag("confirm_logout_dialog").assertIsDisplayed()
    assertFalse("Must NOT log out before confirming", loggedOut)
    composeRule.onNodeWithTag("cancel_logout_btn").performClick()
    assertFalse("Cancel must NOT log out", loggedOut)

    // 3. Confirming logs out
    composeRule.onNodeWithTag("logout_button").performClick()
    composeRule.onNodeWithTag("confirm_logout_btn").performClick()
    assertTrue("Confirm must invoke onLogout", loggedOut)
  }

  @Test
  fun managerBottomBar_rtlOrderAndLiveUnreadMessagesBadgeScopedToCenter() {
    val conv1 =
      DirectConversation(
        conversationId = "cnv_1",
        centerId = "center_1",
        creatorEntityId = "stu_1",
        creatorRole = UserRole.STUDENT,
        creatorName = BilingualText("طالب 1", "Öğrenci 1"),
        subject = "استفسار 1",
        status = ConversationStatus.NEW,
        unreadCountForManager = 1,
      )
    val conv2 =
      DirectConversation(
        conversationId = "cnv_2",
        centerId = "center_1",
        creatorEntityId = "stu_2",
        creatorRole = UserRole.STUDENT,
        creatorName = BilingualText("طالب 2", "Öğrenci 2"),
        subject = "استفسار 2",
        status = ConversationStatus.NEW,
        unreadCountForManager = 9,
      )
    val otherCenterConv =
      DirectConversation(
        conversationId = "cnv_other",
        centerId = "center_other",
        creatorEntityId = "stu_other",
        creatorRole = UserRole.STUDENT,
        creatorName = BilingualText("طالب آخر", "Diğer Öğrenci"),
        subject = "استفسار آخر",
        status = ConversationStatus.NEW,
        unreadCountForManager = 7,
      )

    var shellState by
      mutableStateOf(
        AcademyUiState(
          activeCenterId = "center_1",
          currentRole = UserRole.MANAGER,
          language = AppLanguage.AR,
          themePreference = ThemePreference.BLACK_GOLD,
          activeUser =
            User(
              userId = "u_mgr_1",
              centerId = "center_1",
              role = UserRole.MANAGER,
              displayName = BilingualText(ar = "أحمد المدير", tr = "Ahmet Yönetici"),
            ),
          directConversations = listOf(conv1, conv2, otherCenterConv),
        ),
      )

    composeRule.setContent {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        RingFlowTheme(darkTheme = true, blackGoldTheme = true) {
          ManagerShell(
            state = shellState,
            strings = localizedStrings(AppLanguage.AR),
            onToggleLanguage = {},
            onSelectDestination = { dest -> shellState = shellState.copy(managerDestination = dest) },
            onSelectLanguage = {},
            onSelectTheme = {},
            onLogout = {},
            onOpenSetupWizard = {},
            onResetDemoData = {},
            onUpdateProfile = {},
            onClearSettingsFeedback = {},
            onRenewSubscription = {},
            onRegisterStudent = {},
            onCheckNationalId = { _, _ -> false },
            onClearRegistrationFeedback = {},
            onUpdateFullStudent = { Result.success(Unit) },
            onAddCourse = { _, _, _, _ -> },
            onSelectScheduleDay = {},
            onUpdateAttendanceStatus = { _, _ -> },
            onMarkAllPresent = {},
            onAddTransaction = { _, _, _ -> },
            onSendMessage = { _, _ -> },
            onSelectStory = {},
          )
        }
      }
    }

    composeRule.waitForIdle()
    // Removed Students & Finance from BottomBar
    composeRule.onNodeWithTag("bottom_nav_STUDENTS").assertDoesNotExist()
    composeRule.onNodeWithTag("bottom_nav_FINANCE").assertDoesNotExist()

    // Exact RTL order: Dashboard | Messages | Attendance | Reports
    val dashboardBounds = composeRule.onNodeWithTag("bottom_nav_DASHBOARD").assertIsDisplayed().getUnclippedBoundsInRoot()
    val messagesBounds = composeRule.onNodeWithTag("bottom_nav_MESSAGES").assertIsDisplayed().getUnclippedBoundsInRoot()
    val attendanceBounds = composeRule.onNodeWithTag("bottom_nav_ATTENDANCE").assertIsDisplayed().getUnclippedBoundsInRoot()
    val reportsBounds = composeRule.onNodeWithTag("bottom_nav_REPORTS").assertIsDisplayed().getUnclippedBoundsInRoot()
    assertTrue(
      "RTL BottomBar order must be Dashboard -> Messages -> Attendance -> Reports from right to left",
      dashboardBounds.left.value >= messagesBounds.right.value - 1f &&
        messagesBounds.left.value >= attendanceBounds.right.value - 1f &&
        attendanceBounds.left.value >= reportsBounds.right.value - 1f,
    )

    // Badge shows 10 (center_1 only: 1 + 9 = 10, ignoring otherCenterConv = 7)
    composeRule.onNodeWithTag("bottom_nav_messages_badge", useUnmergedTree = true).assertIsDisplayed()
    composeRule.onNodeWithTag("bottom_nav_messages_badge", useUnmergedTree = true).onChild().assertTextEquals("10")

    // Read 1 conversation -> live badge updates to 9
    composeRule.runOnUiThread {
      shellState =
        shellState.copy(
          directConversations = listOf(conv1.copy(unreadCountForManager = 0), conv2, otherCenterConv),
        )
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("bottom_nav_messages_badge", useUnmergedTree = true).assertIsDisplayed()
    composeRule.onNodeWithTag("bottom_nav_messages_badge", useUnmergedTree = true).onChild().assertTextEquals("9")

    // Read all conversations in center_1 -> badge disappears completely
    composeRule.runOnUiThread {
      shellState =
        shellState.copy(
          directConversations =
            listOf(
              conv1.copy(unreadCountForManager = 0),
              conv2.copy(unreadCountForManager = 0),
              otherCenterConv,
            ),
        )
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("bottom_nav_messages_badge", useUnmergedTree = true).assertDoesNotExist()
  }
}
