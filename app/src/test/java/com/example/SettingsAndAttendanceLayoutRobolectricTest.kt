package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.localization.localizedStrings
import com.example.model.AppLanguage
import com.example.model.AttendanceSettings
import com.example.model.ThemePreference
import com.example.model.UserRole
import com.example.ui.screens.manager.AttendanceScreen
import com.example.ui.screens.manager.SettingsScreen
import com.example.ui.theme.RingFlowTheme
import com.example.ui.viewmodel.AcademyUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SettingsAndAttendanceLayoutRobolectricTest {

  @get:Rule
  val composeRule = createComposeRule()

  private fun managerState(
    language: AppLanguage = AppLanguage.AR,
    theme: ThemePreference = ThemePreference.BLACK_GOLD,
  ) =
    AcademyUiState(
      isLoggedIn = true,
      currentRole = UserRole.MANAGER,
      activeCenterId = "center-a",
      language = language,
      themePreference = theme,
      attendanceSettings = AttendanceSettings(centerId = "center-a", lateGraceMinutes = 12),
    )

  @Test
  fun settingsUsesDropdownsAndRemovesDiagnosticBannerAndAttendanceSettings() {
    var selectedLang = AppLanguage.AR
    var selectedTheme = ThemePreference.BLACK_GOLD
    composeRule.setContent {
      RingFlowTheme {
        SettingsScreen(
          state = managerState(selectedLang, selectedTheme),
          strings = localizedStrings(selectedLang),
          onUpdateProfile = {},
          onClearSettingsFeedback = {},
          onSelectLanguage = { selectedLang = it },
          onSelectTheme = { selectedTheme = it },
          onLogout = {},
          onOpenSetupWizard = {},
          onResetDemoData = {},
        )
      }
    }

    // Diagnostic header & attendance settings must NOT appear in SettingsScreen
    composeRule.onNodeWithTag("qr_section_test_header").assertDoesNotExist()
    composeRule.onNodeWithTag("attendance_settings_card").assertDoesNotExist()

    // Language dropdown opens and switches to TR
    composeRule.onNodeWithTag("settings_language_dropdown").assertIsDisplayed().performClick()
    composeRule.onNodeWithTag("settings_lang_tr").assertIsDisplayed().performClick()
    assertEquals(AppLanguage.TR, selectedLang)

    // Theme dropdown opens and switches to LIGHT
    composeRule.onNodeWithTag("settings_theme_dropdown").assertIsDisplayed().performClick()
    composeRule.onNodeWithTag("settings_theme_light").assertIsDisplayed().performClick()
    assertEquals(ThemePreference.LIGHT, selectedTheme)
  }

  @Test
  fun attendanceScreenHostsCollapsibleAttendanceSettingsForManager() {
    composeRule.setContent {
      RingFlowTheme {
        AttendanceScreen(
          state = managerState(),
          strings = localizedStrings(AppLanguage.AR),
          onUpdateStatus = { _, _ -> },
          onMarkAllPresent = {},
          onSaveAttendanceSettings = { Result.success(it) },
          onPrepareCourseQr = { _, _ -> Result.failure(IllegalStateException("unused")) },
        )
      }
    }

    // Card header is present and initially collapsed
    composeRule.onNodeWithTag("attendance_settings_card").assertIsDisplayed()
    composeRule.onNodeWithTag("att_settings_save_btn").assertDoesNotExist()

    // Expanding reveals toggles, grace stepper, and save button
    composeRule.onNodeWithTag("attendance_settings_toggle").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("att_setting_course_enabled").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("att_setting_course_qr_enabled").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("att_setting_coach_record").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("att_setting_coach_edit").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("att_settings_save_btn").performScrollTo().assertIsDisplayed()
  }
}
