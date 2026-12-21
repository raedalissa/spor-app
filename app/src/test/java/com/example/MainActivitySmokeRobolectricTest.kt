package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.example.data.SampleAcademyData
import com.example.data.local.AcademyDatabase
import com.example.data.repository.OfflineFirstAcademyRepository
import com.example.model.GuardianRelation
import com.example.model.PaymentMethod
import com.example.model.StudentGender
import com.example.model.StudentRegistrationRequest
import com.example.model.SubscriptionDuration
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLog

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MainActivitySmokeRobolectricTest {

  @get:Rule
  val composeRule = createAndroidComposeRule<MainActivity>()

  private fun waitForTag(tag: String) {
    composeRule.waitUntil(timeoutMillis = 15_000L) {
      composeRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
    }
  }

  private fun waitForText(text: String) {
    composeRule.waitUntil(timeoutMillis = 15_000L) {
      composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
    }
  }

  @Test
  fun launchMainActivity_allPrimaryFlows_renderAndNavigateWithoutCrashing() {
    composeRule.waitForIdle()

    // 1. Fresh launch -> AcademySetupScreen
    waitForTag("setup_academy_name_input")
    composeRule.onNodeWithTag("setup_academy_name_input").assertIsDisplayed()
    composeRule.onNodeWithTag("setup_manager_username_input").performScrollTo().performTextInput("manager_admin")
    composeRule.onNodeWithTag("setup_manager_password_input").performScrollTo().performTextInput("Manager@123")
    composeRule.onNodeWithTag("setup_manager_confirm_input").performScrollTo().performTextInput("Manager@123")
    composeRule.onNodeWithTag("setup_launch_button").performScrollTo().performClick()

    // 2. Onboarding completes -> Unified LoginScreen (no manual role selector tabs)
    waitForTag("login_username_input")
    composeRule.onNodeWithTag("login_username_input").assertIsDisplayed()
    composeRule.onNodeWithTag("login_password_input").assertIsDisplayed()
    composeRule.onNodeWithTag("login_tab_manager").assertDoesNotExist()
    composeRule.onNodeWithTag("login_tab_coach").assertDoesNotExist()
    composeRule.onNodeWithTag("login_tab_student").assertDoesNotExist()

    // Switch language via dropdown to Turkish and back to Arabic on LoginScreen
    composeRule.onNodeWithTag("login_language_dropdown").performClick()
    waitForTag("login_lang_tr")
    composeRule.onNodeWithTag("login_lang_tr").performClick()
    waitForText("Türkçe (LTR)")
    composeRule.onNodeWithTag("login_language_dropdown").performClick()
    waitForTag("login_lang_ar")
    composeRule.onNodeWithTag("login_lang_ar").performClick()
    waitForText("العربية (RTL)")

    // 3. Manager login via unified credentials -> ManagerShell
    composeRule.onNodeWithTag("login_username_input").performScrollTo().performTextInput("manager_admin")
    composeRule.onNodeWithTag("login_password_input").performScrollTo().performTextInput("Manager@123")
    composeRule.onNodeWithTag("login_submit_button").performScrollTo().performClick()

    waitForTag("bottom_nav_MESSAGES")
    composeRule.onNodeWithTag("bottom_nav_STUDENTS").assertDoesNotExist()
    composeRule.onNodeWithTag("bottom_nav_FINANCE").assertDoesNotExist()
    // Navigate manager tabs & settings
    composeRule.onNodeWithTag("bottom_nav_MESSAGES").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("bottom_nav_ATTENDANCE").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("bottom_nav_REPORTS").performClick()
    composeRule.waitForIdle()

    // Open Settings via gear button -> verify temporary test header is removed and QR cards render
    ShadowLog.clear()
    composeRule.onNodeWithTag("manager_settings_button").performClick()
    waitForTag("settings_list")
    composeRule.onNodeWithTag("settings_list").performScrollToIndex(1)
    waitForTag("settings_qr_section")
    waitForTag("print_checkin_qr_btn")

    val diagLogs = ShadowLog.getLogsForTag("SettingsQrDiag").map { it.msg }
    assertTrue(diagLogs.any { it.contains("ManagerShell routing to SettingsScreen") })
    assertTrue(diagLogs.any { it.contains("SettingsScreen_COMPOSE") && it.contains("currentRole=MANAGER") && it.contains("canManageAcademySettings=true") })

    composeRule.onNodeWithTag("qr_section_test_header").assertDoesNotExist()
    composeRule.onNodeWithTag("attendance_settings_card").assertDoesNotExist()

    composeRule.onNodeWithTag("settings_list").performScrollToIndex(1)
    val qrBounds = composeRule.onNodeWithTag("settings_qr_section").assertIsDisplayed().getUnclippedBoundsInRoot()
    println("SETTINGS_QR_BOUNDS: settingsQrSection=$qrBounds")
    assertTrue(qrBounds.width.value > 0f && qrBounds.height.value > 0f)
    composeRule.onNodeWithTag("print_checkin_qr_btn").performScrollTo().assertIsDisplayed()

    // Open About App from inside Settings -> verify version & build info
    composeRule.onNodeWithTag("settings_list").performScrollToNode(androidx.compose.ui.test.hasTestTag("settings_about_button"))
    composeRule.onNodeWithTag("settings_about_button").performClick()
    waitForTag("about_screen_list")
    composeRule.onNodeWithTag("about_screen_list").performScrollToIndex(1)
    waitForTag("about_version_name")
    composeRule.onNodeWithTag("about_version_name").performScrollTo().assertIsDisplayed().assertTextEquals(BuildConfig.VERSION_NAME)
    composeRule.onNodeWithTag("about_version_code").performScrollTo().assertIsDisplayed().assertTextEquals(BuildConfig.VERSION_CODE.toString())
    composeRule.onNodeWithTag("about_package_id").performScrollTo().assertIsDisplayed().assertTextEquals(BuildConfig.APPLICATION_ID)
    composeRule.onNodeWithTag("about_center_id").performScrollTo().assertIsDisplayed()

    // Return to Settings via gear button -> Logout with confirmation
    composeRule.onNodeWithTag("manager_settings_button").performClick()
    waitForTag("settings_list")
    composeRule.onNodeWithTag("settings_list").performScrollToNode(androidx.compose.ui.test.hasTestTag("logout_button"))
    composeRule.onNodeWithTag("logout_button").performClick()
    waitForTag("confirm_logout_dialog")
    composeRule.onNodeWithTag("confirm_logout_btn").performClick()
    waitForTag("login_username_input")

    // 4. Register a student with mustChangePassword=true and log in as student
    val context = composeRule.activity.applicationContext
    val studentNationalId = "98765432109"
    val tempPass = "Temp#4321"
    runBlocking {
      val repo = OfflineFirstAcademyRepository(AcademyDatabase.getInstance(context))
      repo.ensureSeeded()
      repo.registerStudent(
        StudentRegistrationRequest(
          studentId = "stu_smoke_01",
          centerId = SampleAcademyData.DEFAULT_CENTER_ID,
          fullName = "Zaid Smoke Test",
          fatherName = "Ali",
          motherName = "Mona",
          birthDateIso = "2004-05-10",
          gender = StudentGender.MALE,
          nationalId = studentNationalId,
          nationality = "TR",
          photoUri = null,
          primaryPhone = "05398765432",
          secondaryPhone = "",
          email = "",
          country = "Turkey",
          city = "Istanbul",
          district = "Basaksehir",
          streetAddress = "Sport St 5",
          guardianName = "Ali",
          guardianRelation = GuardianRelation.FATHER,
          guardianPhone = "05398765432",
          emergencyContactName = "Ali",
          emergencyContactPhone = "05398765432",
          guardianConsentConfirmed = true,
          courseId = "crs_001",
          groupId = "grp_001",
          beltOrLevel = "مبتدئ",
          coachId = "cch_001",
          trainingStartDateIso = SampleAcademyData.DEFAULT_TODAY_ISO,
          priorSportsExperience = "",
          athleticGoalsNotes = "",
          temporaryPassword = tempPass,
          mustChangePassword = true,
          subscriptionDuration = SubscriptionDuration.ONE_MONTH,
          subscriptionStartDateIso = SampleAcademyData.DEFAULT_TODAY_ISO,
          subscriptionPrice = 2200,
          paidAmount = 2200,
          currencySymbol = "₺",
          paymentMethod = PaymentMethod.CASH,
          subscriptionNotes = "",
        ),
      ).getOrThrow()
    }

    waitForTag("login_username_input")
    composeRule.onNodeWithTag("login_username_input").performScrollTo().performTextInput(studentNationalId)
    composeRule.onNodeWithTag("login_password_input").performScrollTo().performTextInput(tempPass)
    composeRule.onNodeWithTag("login_submit_button").performScrollTo().performClick()

    // 5. ForceChangePasswordScreen appears -> update password
    waitForTag("force_new_password_input")
    composeRule.onNodeWithTag("force_new_password_input").performScrollTo().performTextInput("Student@999")
    composeRule.onNodeWithTag("force_confirm_password_input").performScrollTo().performTextInput("Student@999")
    composeRule.onNodeWithTag("force_change_submit_button").performScrollTo().performClick()

    // 6. StudentShell -> navigate all 4 student tabs and logout
    waitForTag("student_tab_SCHEDULE")
    composeRule.onNodeWithTag("student_tab_SCHEDULE").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("student_tab_ACHIEVEMENTS").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("student_tab_PROFILE").performClick()
    waitForTag("student_profile_list")
    composeRule.onNodeWithTag("student_profile_list").performScrollToNode(hasTestTag("logout_button"))
    waitForTag("logout_button")
    composeRule.onNodeWithTag("logout_button").performClick()
    waitForTag("login_username_input")

    composeRule.onNodeWithTag("login_username_input").assertIsDisplayed()
  }
}
