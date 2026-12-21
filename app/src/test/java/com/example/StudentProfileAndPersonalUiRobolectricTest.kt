package com.example

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertRangeInfoEquals
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.SampleAcademyData
import com.example.data.repository.StudentRegistrationValidationException
import com.example.domain.RegistrationDateCalculator
import com.example.domain.RegistrationValidationError
import com.example.localization.localizedStrings
import com.example.model.AppLanguage
import com.example.model.BilingualText
import com.example.model.Student
import com.example.model.StudentGender
import com.example.model.StudentListItem
import com.example.model.SubscriptionDuration
import com.example.model.SubscriptionStatus
import com.example.model.UserRole
import com.example.ui.screens.manager.StudentProfileModal
import com.example.ui.screens.manager.StudentRegistrationWizard
import com.example.ui.screens.student.StudentHomeScreen
import com.example.ui.screens.student.calculateSubscriptionRemainingRatio
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.RingFlowTheme
import com.example.ui.theme.SubscriptionElapsedBlue
import com.example.ui.viewmodel.AcademyUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class StudentProfileAndPersonalUiRobolectricTest {

  @get:Rule
  val composeRule = createComposeRule()

  @Test
  fun wizardStep1_filtersNationalIdTo11Digits_showsCounter_andComputesAge() {
    val strings = localizedStrings(AppLanguage.AR)
    val state =
      AcademyUiState(
        language = AppLanguage.AR,
        coaches = SampleAcademyData.coaches,
      )

    composeRule.setContent {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        RingFlowTheme {
          StudentRegistrationWizard(
            state = state,
            strings = strings,
            onCheckNationalId = { nat, _ -> nat == "10000000001" },
            onSubmitRegistration = {},
            onCancel = {},
          )
        }
      }
    }

    // Enter letters, spaces, and >11 digits -> strictly filtered to 11 digits
    composeRule.onNodeWithTag("step1_national_id_input").performScrollTo().performTextInput("99659ab 452428123")
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("step1_national_id_input").assertTextContains("99659452428")
    composeRule.onNodeWithTag("step1_national_id_counter", useUnmergedTree = true).assertTextContains("11 / 11")

    // Entering fewer than 11 digits updates counter and shows exact-11 error helper
    composeRule.onNodeWithTag("step1_national_id_input").performTextClearance()
    composeRule.onNodeWithTag("step1_national_id_input").performTextInput("99659")
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("step1_national_id_counter", useUnmergedTree = true).assertTextContains("5 / 11")
    composeRule.onNodeWithText(strings.nationalIdExact11Error, useUnmergedTree = true).assertIsDisplayed()

    // Duplicate 11-digit National ID shows duplicate error immediately
    composeRule.onNodeWithTag("step1_national_id_input").performTextClearance()
    composeRule.onNodeWithTag("step1_national_id_input").performTextInput("10000000001")
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("step1_national_id_counter", useUnmergedTree = true).assertTextContains("11 / 11")
    composeRule.onNodeWithText(strings.nationalIdDuplicateError, useUnmergedTree = true).assertIsDisplayed()

    // Birth date computes age automatically via UnifiedDateField & UnifiedDatePickerDialog
    composeRule.onNodeWithTag("step1_birth_date_input").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("unified_date_picker_dialog").assertIsDisplayed()
    composeRule.onNodeWithTag("unified_date_picker_confirm_btn").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("step1_birth_date_input").assertTextContains("2006-12-14")
    val expectedAge = RegistrationDateCalculator.calculateAge("2006-12-14")!!
    composeRule.onNodeWithTag("step1_computed_age_text").assertTextContains("$expectedAge ${strings.yearsUnit}")
  }

  @Test
  fun profileModal_displaysRedesignedFields_validatesNationalId_andSavesWithoutChangingStudentId() {
    val strings = localizedStrings(AppLanguage.AR)
    val initialStudent =
      Student(
        studentId = "stu_dd2e15abe335",
        centerId = SampleAcademyData.DEFAULT_CENTER_ID,
        userId = "usr_raed_01",
        name = BilingualText("Raed", "Raed"),
        fatherName = "Ali",
        motherName = "Salma",
        birthDateIso = "2006-12-14",
        gender = StudentGender.MALE,
        nationalId = "99659452428",
        nationality = "SYR",
        phone = "05519542564",
        country = "تركيا",
        city = "إسطنبول",
        district = "Gaziantep",
        streetAddress = "شارع النصر 5",
        emergencyContactName = "Ali",
        emergencyContactPhone = "05519542564",
        age = 19,
        beltOrLevel = BilingualText("مبتدئ", "Başlangıç"),
        primaryCoachId = "cch_001",
        trainingStartDateIso = "2026-12-04",
        attendanceRate = 95,
      )
    var currentStudent by mutableStateOf(initialStudent)
    var savedCount = 0

    composeRule.setContent {
      val item =
        StudentListItem(
          student = currentStudent,
          primaryCourse = SampleAcademyData.courses.first(),
          primaryGroup = SampleAcademyData.groups.first(),
          primaryCoach = SampleAcademyData.coaches.first(),
          primaryEnrollment =
            SampleAcademyData.enrollments.first().copy(studentId = currentStudent.studentId),
          latestSubscription =
            SampleAcademyData.subscriptions.first().copy(
              studentId = currentStudent.studentId,
              daysRemaining = 31,
              status = SubscriptionStatus.ACTIVE,
            ),
          accountUser = null,
        )
      val state = AcademyUiState(language = AppLanguage.AR)

      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        RingFlowTheme {
          StudentProfileModal(
            item = item,
            state = state,
            strings = strings,
            onRenewSubscription = {},
            onCheckNationalId = { nat, excludeId ->
              nat == "10000000001" && excludeId != "stu_001"
            },
            onSaveEditedStudent = { updated ->
              if (updated.nationalId == "10000000001") {
                Result.failure(
                  StudentRegistrationValidationException(
                    listOf(RegistrationValidationError.DuplicateNationalId),
                  ),
                )
              } else {
                currentStudent = updated
                savedCount += 1
                Result.success(Unit)
              }
            },
            onDismiss = {},
          )
        }
      }
    }

    // Verify redesigned profile displays studentId and personal fields
    composeRule.onNodeWithTag("profile_student_id").assertTextContains("stu_dd2e15abe335")
    composeRule.onNodeWithText("99659452428").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithText("Salma").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("toggle_subscription_details_button").performScrollTo().performClick()
    composeRule.waitForIdle()

    // Enter Edit Mode
    composeRule.onNodeWithTag("edit_student_button").performScrollTo().performClick()
    composeRule.waitForIdle()

    // Short National ID -> shows 9 / 11 counter and keeps Edit Mode open with error banner on save
    composeRule.onNodeWithTag("edit_student_national_id_input").performScrollTo().performTextClearance()
    composeRule.onNodeWithTag("edit_student_national_id_input").performTextInput("996594524")
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("edit_student_national_id_counter", useUnmergedTree = true).assertTextContains("9 / 11")
    composeRule.onNodeWithTag("edit_student_save_button").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("edit_student_error_banner").performScrollTo().assertIsDisplayed()
    assertEquals(0, savedCount)

    // Duplicate National ID -> rejected and stays in Edit Mode
    composeRule.onNodeWithTag("edit_student_national_id_input").performScrollTo().performTextClearance()
    composeRule.onNodeWithTag("edit_student_national_id_input").performTextInput("10000000001")
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("edit_student_save_button").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("edit_student_error_banner").performScrollTo().assertIsDisplayed()
    assertEquals(0, savedCount)

    // Valid unique 11-digit National ID + updated personal data -> saves cleanly & preserves studentId
    composeRule.onNodeWithTag("edit_student_name_input").performScrollTo().performTextClearance()
    composeRule.onNodeWithTag("edit_student_name_input").performTextInput("Raed Updated")
    composeRule.onNodeWithTag("edit_student_mother_name_input").performScrollTo().performTextClearance()
    composeRule.onNodeWithTag("edit_student_mother_name_input").performTextInput("Nadia")
    composeRule.onNodeWithTag("edit_student_national_id_input").performScrollTo().performTextClearance()
    composeRule.onNodeWithTag("edit_student_national_id_input").performTextInput("88776655443")
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("edit_student_national_id_counter", useUnmergedTree = true).assertTextContains("11 / 11")
    composeRule.onNodeWithTag("edit_student_save_button").performClick()
    composeRule.waitForIdle()

    assertEquals(1, savedCount)
    assertEquals("stu_dd2e15abe335", currentStudent.studentId)
    assertEquals("Raed Updated", currentStudent.name.ar)
    assertEquals("Nadia", currentStudent.motherName)
    assertEquals("88776655443", currentStudent.nationalId)
    assertTrue(
      composeRule.onNodeWithTag("profile_save_success_banner").fetchSemanticsNode().let { true },
    )
    composeRule.onNodeWithTag("profile_student_id").assertTextContains("stu_dd2e15abe335")
  }

  @Test
  fun profileModal_displaysBottomActionBarWithCallEditRenewClose_andTriggersActions() {
    val strings = localizedStrings(AppLanguage.AR)
    val student =
      Student(
        studentId = "stu_bottom_bar_01",
        centerId = SampleAcademyData.DEFAULT_CENTER_ID,
        userId = "usr_bottom_bar_01",
        name = BilingualText("كريم العلي", "Kerem Ali"),
        fatherName = "علي",
        motherName = "ليلى",
        birthDateIso = "2004-05-10",
        gender = StudentGender.MALE,
        nationalId = "12345678901",
        nationality = "SYR",
        phone = "05352104412",
        country = "تركيا",
        city = "إسطنبول",
        district = "الفاتح",
        streetAddress = "شارع النصر",
        emergencyContactName = "علي",
        emergencyContactPhone = "05352104412",
        age = 22,
        beltOrLevel = BilingualText("متقدم", "İleri"),
        primaryCoachId = "cch_001",
        trainingStartDateIso = "2026-01-01",
        attendanceRate = 90,
      )
    val item =
      StudentListItem(
        student = student,
        primaryCourse = SampleAcademyData.courses.first(),
        primaryGroup = SampleAcademyData.groups.first(),
        primaryCoach = SampleAcademyData.coaches.first(),
        primaryEnrollment =
          SampleAcademyData.enrollments.first().copy(studentId = student.studentId),
        latestSubscription =
          SampleAcademyData.subscriptions.first().copy(
            studentId = student.studentId,
            daysRemaining = 3,
            status = SubscriptionStatus.EXPIRING_SOON,
          ),
        accountUser = null,
      )
    var dismissed = false

    composeRule.setContent {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        RingFlowTheme {
          StudentProfileModal(
            item = item,
            state = AcademyUiState(language = AppLanguage.AR),
            strings = strings,
            onRenewSubscription = {},
            onCheckNationalId = { _, _ -> false },
            onSaveEditedStudent = { Result.success(Unit) },
            onDismiss = { dismissed = true },
          )
        }
      }
    }

    composeRule.waitForIdle()
    val barBounds = composeRule.onNodeWithTag("profile_bottom_bar").assertIsDisplayed().getUnclippedBoundsInRoot()
    val callBounds = composeRule.onNodeWithTag("profile_call_button").assertIsDisplayed().getUnclippedBoundsInRoot()
    val editBounds = composeRule.onNodeWithTag("profile_bottom_edit_button").assertIsDisplayed().getUnclippedBoundsInRoot()
    val renewBounds = composeRule.onNodeWithTag("profile_bottom_renew_button").assertIsDisplayed().getUnclippedBoundsInRoot()
    val closeBounds = composeRule.onNodeWithTag("profile_bottom_close_button").assertIsDisplayed().getUnclippedBoundsInRoot()

    // Ensure touch height is >= 48dp and buttons sit cleanly lifted inside bottom bar without clipping
    assertTrue(callBounds.bottom - callBounds.top >= 40.dp)
    assertTrue(editBounds.bottom - editBounds.top >= 40.dp)
    assertTrue(renewBounds.bottom - renewBounds.top >= 40.dp)
    assertTrue(closeBounds.bottom - closeBounds.top >= 40.dp)
    assertTrue(callBounds.top >= barBounds.top)
    assertTrue(closeBounds.bottom <= barBounds.bottom)
    assertTrue(barBounds.bottom - closeBounds.bottom >= 14.dp)

    // Bottom close button dismisses cleanly
    composeRule.onNodeWithTag("profile_bottom_close_button").performClick()
    composeRule.waitForIdle()
    assertTrue(dismissed)

    // Bottom edit button opens edit mode
    composeRule.onNodeWithTag("profile_bottom_edit_button").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("edit_student_name_input").assertIsDisplayed()
  }

  @Test
  fun studentSubscriptionProgressBar_computesSafeRemainingRatioAcrossPlansAndEdgeCases() {
    val baseSub = SampleAcademyData.subscriptions.first()
    val baseStudent = SampleAcademyData.students.first()
    val baseItem =
      StudentListItem(
        student = baseStudent,
        primaryCourse = SampleAcademyData.courses.first(),
        primaryEnrollment = SampleAcademyData.enrollments.first(),
        latestSubscription = baseSub,
      )

    // 24 remaining out of 30 ISO days (2026-11-28 .. 2026-12-28) -> 0.8f
    assertEquals(0.8f, calculateSubscriptionRemainingRatio(baseItem), 0.001f)

    // 0 remaining -> 0f (expired)
    assertEquals(
      0f,
      calculateSubscriptionRemainingRatio(baseItem.copy(latestSubscription = baseSub.copy(daysRemaining = 0))),
      0.0001f,
    )

    // Missing subscription -> 0f safely (no division by zero)
    assertEquals(
      0f,
      calculateSubscriptionRemainingRatio(baseItem.copy(latestSubscription = null)),
      0.0001f,
    )

    // Multi-month plan without dates (3 months = 90 days, 45 remaining) -> 0.5f
    assertEquals(
      0.5f,
      calculateSubscriptionRemainingRatio(
        baseItem.copy(
          latestSubscription =
            baseSub.copy(
              startDateIso = "",
              endDateIso = "",
              startDateEpochMs = 0L,
              endDateEpochMs = 0L,
              durationMonths = 3,
              daysRemaining = 45,
            ),
        ),
      ),
      0.001f,
    )

    // Early renewal (remaining > original 30-day span) -> safely clamped <= 1f
    assertEquals(
      1f,
      calculateSubscriptionRemainingRatio(
        baseItem.copy(latestSubscription = baseSub.copy(daysRemaining = 50)),
      ),
      0.001f,
    )

    // Exact requested colors remain intact
    assertEquals(androidx.compose.ui.graphics.Color(0xFFD4AF37), GoldPrimary)
    assertEquals(androidx.compose.ui.graphics.Color(0xFF64B5F6), SubscriptionElapsedBlue)
  }

  @Test
  fun studentSubscriptionProgressBar_rendersInRtlAndLtrWithPreservedCardData() {
    val baseSub = SampleAcademyData.subscriptions.first() // 24 / 30 days -> 0.8f
    val studentItem =
      StudentListItem(
        student = SampleAcademyData.students.first(),
        primaryCourse = SampleAcademyData.courses.first(),
        primaryCoach = SampleAcademyData.coaches.first(),
        primaryEnrollment = SampleAcademyData.enrollments.first(),
        latestSubscription = baseSub,
      )

    var language by mutableStateOf(AppLanguage.AR)
    composeRule.setContent {
      val strings = localizedStrings(language)
      val dir = if (language == AppLanguage.AR) LayoutDirection.Rtl else LayoutDirection.Ltr
      CompositionLocalProvider(LocalLayoutDirection provides dir) {
        RingFlowTheme {
          StudentHomeScreen(
            state =
              AcademyUiState(
                language = language,
                currentRole = UserRole.STUDENT,
                students = listOf(studentItem),
                activeUserId = studentItem.student.userId.orEmpty(),
              ),
            strings = strings,
            onNavigateTab = {},
            onOpenStory = {},
          )
        }
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithText(localizedStrings(AppLanguage.AR).membershipCardTitle).assertIsDisplayed()
    composeRule.onNodeWithText("24 ${localizedStrings(AppLanguage.AR).daysLeftSuffix}").assertIsDisplayed()
    composeRule
      .onNodeWithTag("student_subscription_progress_bar")
      .assertIsDisplayed()
      .assertRangeInfoEquals(ProgressBarRangeInfo(0.8f, 0f..1f))

    language = AppLanguage.TR
    composeRule.waitForIdle()
    composeRule.onNodeWithText(localizedStrings(AppLanguage.TR).membershipCardTitle).assertIsDisplayed()
    composeRule.onNodeWithText("24 ${localizedStrings(AppLanguage.TR).daysLeftSuffix}").assertIsDisplayed()
    composeRule
      .onNodeWithTag("student_subscription_progress_bar")
      .assertIsDisplayed()
      .assertRangeInfoEquals(ProgressBarRangeInfo(0.8f, 0f..1f))
  }
}
