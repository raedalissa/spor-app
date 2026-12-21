package com.example

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.LayoutDirection
import com.example.data.SampleAcademyData
import com.example.localization.localizedStrings
import com.example.model.AppLanguage
import com.example.model.BilingualText
import com.example.model.ManagerDestination
import com.example.model.NotificationSection
import com.example.model.SectionNotification
import com.example.model.UserRole
import com.example.ui.screens.manager.ManagerDashboardScreen
import com.example.ui.theme.RingFlowTheme
import com.example.ui.viewmodel.AcademyUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DashboardNotificationBellRobolectricTest {

  @get:Rule val composeRule = createComposeRule()

  @Test
  fun t01_bellOpensEmptyNotificationsDialogInsteadOfJumpingToMessages() {
    var lastDestination: ManagerDestination? = null
    val state = AcademyUiState(language = AppLanguage.AR, activeCenterId = SampleAcademyData.DEFAULT_CENTER_ID)
    val strings = localizedStrings(AppLanguage.AR)

    composeRule.setContent {
      RingFlowTheme {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
          ManagerDashboardScreen(
            state = state,
            strings = strings,
            onNavigate = { lastDestination = it },
            onRenewSubscription = {},
          )
        }
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("dashboard_notifications_button").performClick()
    composeRule.waitForIdle()

    assertEquals(null, lastDestination)
    composeRule.onNodeWithTag("dashboard_notifications_dialog").assertIsDisplayed()
    composeRule.onNodeWithTag("dashboard_notifications_empty").assertIsDisplayed()
    composeRule.onNodeWithText(strings.noNotificationsYet).assertIsDisplayed()
  }

  @Test
  fun t02_bellShowsCenterScopedNotificationsAndMarksAllReadWithoutForcedMessagesJump() {
    var lastDestination: ManagerDestination? = null
    var markAllCount = 0
    val centerA = SampleAcademyData.DEFAULT_CENTER_ID
    val nCenterA =
      SectionNotification(
        notificationId = "n_a",
        centerId = centerA,
        section = NotificationSection.ENROLLMENT_REQUESTS,
        recipientRole = UserRole.MANAGER,
        title = BilingualText("طلب التحاق جديد", "Yeni Kayıt Talebi"),
        body = BilingualText("الطالب أحمد", "Öğrenci Ahmet"),
        isRead = false,
      )
    val nCenterB =
      SectionNotification(
        notificationId = "n_b",
        centerId = "other_center",
        section = NotificationSection.ENROLLMENT_REQUESTS,
        recipientRole = UserRole.MANAGER,
        title = BilingualText("إشعار مركز آخر", "Başka Merkez"),
        body = BilingualText("يجب ألا يظهر", "Görünmemeli"),
        isRead = false,
      )
    val state =
      AcademyUiState(
        language = AppLanguage.TR,
        activeCenterId = centerA,
        sectionNotifications = listOf(nCenterA, nCenterB),
      )
    val strings = localizedStrings(AppLanguage.TR)

    composeRule.setContent {
      RingFlowTheme {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
          ManagerDashboardScreen(
            state = state,
            strings = strings,
            onNavigate = { lastDestination = it },
            onRenewSubscription = {},
            onMarkAllNotificationsRead = { markAllCount++ },
          )
        }
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("dashboard_notifications_button").performClick()
    composeRule.waitForIdle()

    assertEquals(null, lastDestination)
    composeRule.onNodeWithTag("dashboard_notifications_dialog").assertIsDisplayed()
    composeRule.onNodeWithTag("dashboard_notification_item_n_a").assertIsDisplayed()
    assertTrue(composeRule.onAllNodesWithTag("dashboard_notification_item_n_b").fetchSemanticsNodes().isEmpty())

    composeRule.onNodeWithTag("dashboard_notifications_mark_all_btn").performClick()
    assertEquals(1, markAllCount)
  }
}
