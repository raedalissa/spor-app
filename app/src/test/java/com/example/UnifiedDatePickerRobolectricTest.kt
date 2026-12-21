package com.example

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.LayoutDirection
import com.example.data.SampleAcademyData
import com.example.domain.RegistrationDateCalculator
import com.example.localization.localizedStrings
import com.example.model.AppLanguage
import com.example.model.BilingualText
import com.example.model.CoachAccrual
import com.example.model.CoachAccrualSourceType
import com.example.model.CoachAccrualStatus
import com.example.model.CoachFinancialAgreement
import com.example.model.CoachPaymentType
import com.example.model.CourseListItem
import com.example.model.FinancialTransaction
import com.example.model.PaymentMethod
import com.example.model.StudentListItem
import com.example.model.Subscription
import com.example.model.SubscriptionStatus
import com.example.model.TransactionStatus
import com.example.model.TransactionType
import com.example.model.UserRole
import com.example.ui.components.UnifiedDateField
import com.example.ui.components.UnifiedDatePickerDialog
import com.example.ui.components.isValidIsoDateRange
import com.example.ui.screens.manager.CoachAgreementDialog
import com.example.ui.screens.manager.CoachPayoutDialog
import com.example.ui.screens.manager.EditTransactionDialog
import com.example.ui.screens.manager.EnrollAdditionalCourseDialog
import com.example.ui.screens.manager.FreezeSubscriptionDialog
import com.example.ui.screens.manager.FullCourseEditorDialog
import com.example.ui.screens.manager.GrantRewardDialog
import com.example.ui.screens.manager.ScheduleScreen
import com.example.ui.screens.manager.SubscriptionDetailModal
import com.example.ui.screens.manager.StudentRegistrationWizard
import com.example.ui.theme.RingFlowTheme
import com.example.ui.viewmodel.AcademyUiState
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class UnifiedDatePickerRobolectricTest {

  @get:Rule val composeRule = createComposeRule()

  @Test
  fun isValidIsoDateRange_validatesEmptyBoundsOrderAndInvalidFormat() {
    assertTrue(isValidIsoDateRange("", ""))
    assertTrue(isValidIsoDateRange("2026-12-10", ""))
    assertTrue(isValidIsoDateRange("", "2026-12-10"))
    assertTrue(isValidIsoDateRange("2026-12-10", "2026-12-10"))
    assertTrue(isValidIsoDateRange("2026-12-10", "2026-12-25"))
    assertFalse(isValidIsoDateRange("2026-12-15", "2026-12-10"))
    assertFalse(isValidIsoDateRange("2026-12-10", "bad-date"))
    assertFalse(isValidIsoDateRange("bad-date", "2026-12-10"))
  }

  @Test
  fun unifiedDateField_clickAndIconOpenPicker_confirmCancelClear_andBlocksManualInvalidText() {
    val stringsAr = localizedStrings(AppLanguage.AR)
    var currentValue = "2026-12-01"
    var pickedCallbacks = 0

    composeRule.setContent {
      var dateIso by remember { mutableStateOf("2026-12-01") }
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        RingFlowTheme {
          Column {
            UnifiedDateField(
              valueIso = dateIso,
              onDateSelected = {
                pickedCallbacks++
                dateIso = it
                currentValue = it
              },
              label = stringsAr.courseStartDateLabel,
              language = AppLanguage.AR,
              strings = stringsAr,
              clearable = true,
              testTag = "test_date_field",
            )
          }
        }
      }
    }
    composeRule.waitForIdle()

    // Manual free typing on readOnly field must be blocked and leave value intact
    runCatching {
      composeRule.onNodeWithTag("test_date_field").performTextInput("invalid-text-999")
    }
    composeRule.waitForIdle()
    assertEquals("2026-12-01", currentValue)
    assertEquals(0, pickedCallbacks)
    composeRule.onNodeWithTag("test_date_field").assertTextContains("2026-12-01")

    // Clicking the field opens UnifiedDatePickerDialog; Cancel keeps old value
    composeRule.onNodeWithTag("test_date_field").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("unified_date_picker_dialog").assertIsDisplayed()
    composeRule.onNodeWithTag("unified_date_picker_cancel_btn").performClick()
    composeRule.waitForIdle()
    assertEquals("2026-12-01", currentValue)
    assertEquals(0, pickedCallbacks)

    // Clicking calendar trailing icon opens UnifiedDatePickerDialog; Confirm updates YYYY-MM-DD
    composeRule.onNodeWithTag("test_date_field_icon").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("unified_date_picker_dialog").assertIsDisplayed()
    composeRule.onNodeWithTag("unified_date_picker_confirm_btn").performClick()
    composeRule.waitForIdle()
    assertEquals("2026-12-01", currentValue)
    assertEquals(1, pickedCallbacks)

    // Clicking clear icon clears optional date cleanly
    composeRule.onNodeWithTag("test_date_field_clear").performClick()
    composeRule.waitForIdle()
    assertEquals("", currentValue)
  }

  @Test
  fun unifiedDatePickerDialog_arabicRtlAndTurkishLtrRendering_andMinMaxClamping() {
    val stringsAr = localizedStrings(AppLanguage.AR)
    val stringsTr = localizedStrings(AppLanguage.TR)
    var pickedAr = ""
    var pickedTr = ""
    var showAr by mutableStateOf(true)

    composeRule.setContent {
      RingFlowTheme {
        if (showAr) {
          CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            UnifiedDatePickerDialog(
              initialDateIso = "2020-01-01", // Before minDateIso -> clamped to minDateIso
              minDateIso = "2026-11-10",
              maxDateIso = "2026-12-20",
              language = AppLanguage.AR,
              strings = stringsAr,
              onDismiss = {},
              onConfirm = { pickedAr = it },
            )
          }
        } else {
          CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            UnifiedDatePickerDialog(
              initialDateIso = "2030-05-05", // After maxDateIso -> clamped to maxDateIso
              minDateIso = "2026-11-10",
              maxDateIso = "2026-12-20",
              language = AppLanguage.TR,
              strings = stringsTr,
              onDismiss = {},
              onConfirm = { pickedTr = it },
            )
          }
        }
      }
    }
    composeRule.waitForIdle()

    // Arabic RTL dialog labels + minDateIso clamp
    composeRule.onNodeWithTag("unified_date_picker_dialog").assertIsDisplayed()
    composeRule.onNodeWithText(stringsAr.pickDateTitle).assertIsDisplayed()
    composeRule.onNodeWithText(stringsAr.confirmDateAction).assertIsDisplayed()
    composeRule.onNodeWithText(stringsAr.cancelLabel).assertIsDisplayed()
    composeRule.onNodeWithTag("unified_date_picker_confirm_btn").performClick()
    composeRule.waitForIdle()
    assertEquals("2026-11-10", pickedAr)

    // Switch to Turkish LTR dialog labels + maxDateIso clamp
    showAr = false
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("unified_date_picker_dialog").assertIsDisplayed()
    composeRule.onNodeWithText(stringsTr.pickDateTitle).assertIsDisplayed()
    composeRule.onNodeWithText(stringsTr.confirmDateAction).assertIsDisplayed()
    composeRule.onNodeWithText(stringsTr.cancelLabel).assertIsDisplayed()
    composeRule.onNodeWithTag("unified_date_picker_confirm_btn").performClick()
    composeRule.waitForIdle()
    assertEquals("2026-12-20", pickedTr)
  }

  @Test
  fun coachAgreementDialog_blocksInvalidDateRange_showsInlineError_andPreventsSaveMutation() {
    val strings = localizedStrings(AppLanguage.AR)
    var saveCallCount = 0
    val futureAgreement =
      CoachFinancialAgreement(
        agreementId = "agr_test",
        centerId = SampleAcademyData.DEFAULT_CENTER_ID,
        coachId = "cch_001",
        paymentType = CoachPaymentType.MONTHLY_FIXED,
        monthlyFixedAmount = 5000,
        startDateIso = "2099-12-20",
        endDateIso = "",
        isActive = true,
      )
    val state =
      AcademyUiState(
        language = AppLanguage.AR,
        coaches = SampleAcademyData.coaches,
        courses =
          SampleAcademyData.courses.map { c ->
            CourseListItem(
              course = c,
              coach = SampleAcademyData.coaches.firstOrNull { it.coachId == c.coachId },
              activeEnrolledCount = 0,
            )
          },
        coachAgreements = listOf(futureAgreement),
      )

    composeRule.setContent {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        RingFlowTheme {
          CoachAgreementDialog(
            state = state,
            strings = strings,
            initialCoachId = "cch_001",
            onDismiss = {},
            onSave = { _, _, _, _, _, _, _, _, _, _, _, _ -> saveCallCount++ },
          )
        }
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("agreement_save_btn").assertIsEnabled()

    // Select end date via UnifiedDatePickerDialog (defaults to today < 2099-12-20)
    composeRule.onNodeWithTag("agreement_end_date_field").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("unified_date_picker_dialog").assertIsDisplayed()
    composeRule.onNodeWithTag("unified_date_picker_confirm_btn").performClick()
    composeRule.waitForIdle()

    // Inline error displayed & save button blocked without mutating state
    composeRule.onNodeWithText(strings.dateRangeInvalidError, useUnmergedTree = true).performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("agreement_save_btn").assertIsNotEnabled()
    assertEquals(0, saveCallCount)

    // Clear end date -> range becomes valid again & save button re-enables
    composeRule.onNodeWithTag("agreement_end_date_field_clear").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("agreement_save_btn").assertIsEnabled()
  }

  @Test
  fun fullCourseEditorDialog_blocksInvalidDateRange_showsInlineError_andPreventsSave() {
    val strings = localizedStrings(AppLanguage.TR)
    var submitCount = 0
    val courseWithFutureStart =
      SampleAcademyData.courses.first().copy(
        startDateIso = "2099-12-20",
        endDateIso = "",
      )
    val existingItem =
      CourseListItem(
        course = courseWithFutureStart,
        coach = SampleAcademyData.coaches.first(),
        activeEnrolledCount = 2,
      )
    val state =
      AcademyUiState(
        language = AppLanguage.TR,
        coaches = SampleAcademyData.coaches,
        courses = listOf(existingItem),
      )

    composeRule.setContent {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        RingFlowTheme {
          FullCourseEditorDialog(
            existingCourse = existingItem,
            state = state,
            strings = strings,
            externalError = null,
            onDismiss = {},
            onSubmit = { submitCount++ },
          )
        }
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("course_form_submit_btn").assertIsEnabled()

    // Pick end date = today (< 2099-12-20) via UnifiedDatePickerDialog
    composeRule.onNodeWithTag("course_end_date_input").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("unified_date_picker_dialog").assertIsDisplayed()
    composeRule.onNodeWithTag("unified_date_picker_confirm_btn").performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithText(strings.dateRangeInvalidError, useUnmergedTree = true).performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("course_form_submit_btn").assertIsNotEnabled()
    assertEquals(0, submitCount)
  }

  @Test
  fun freezeSubscriptionDialog_blocksInvalidDateRange_showsInlineError_andPreventsConfirm() {
    val strings = localizedStrings(AppLanguage.AR)
    var confirmCalls = 0

    composeRule.setContent {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        RingFlowTheme {
          FreezeSubscriptionDialog(
            strings = strings,
            onDismiss = {},
            initialStartDateIso = "2099-12-20",
            initialEndDateIso = "",
            onConfirm = { _, _, _ ->
              confirmCalls++
              Result.success(SampleAcademyData.subscriptions.first())
            },
          )
        }
      }
    }
    composeRule.waitForIdle()

    // Pick freeze end date = today (< 2099-12-20)
    composeRule.onNodeWithTag("freeze_end_input").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("unified_date_picker_dialog").assertIsDisplayed()
    composeRule.onNodeWithTag("unified_date_picker_confirm_btn").performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithText(strings.dateRangeInvalidError, useUnmergedTree = true).assertIsDisplayed()
    composeRule.onNodeWithTag("freeze_confirm_button").assertIsNotEnabled()
    assertEquals(0, confirmCalls)
  }

  @Test
  fun coachPayoutAndRewardDialogs_useUnifiedDatePickerDialog() {
    val strings = localizedStrings(AppLanguage.AR)
    val state =
      AcademyUiState(
        language = AppLanguage.AR,
        coaches = SampleAcademyData.coaches,
      )
    val accrual =
      CoachAccrual(
        accrualId = "acc_smoke",
        centerId = SampleAcademyData.DEFAULT_CENTER_ID,
        coachId = "cch_001",
        agreementId = "agr_001",
        periodKey = "2026-12",
        sourceType = CoachAccrualSourceType.FIXED,
        sourceRefId = "fixed",
        description = BilingualText("راتب", "Maaş"),
        grossAmount = 5000,
        adjustedNetAmount = 5000,
        paidAmount = 0,
        status = CoachAccrualStatus.APPROVED,
      )
    var showReward by mutableStateOf(false)

    composeRule.setContent {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        RingFlowTheme {
          if (!showReward) {
            CoachPayoutDialog(
              accrual = accrual,
              currencySymbol = "₺",
              strings = strings,
              onDismiss = {},
              onConfirm = { _, _, _, _ -> },
            )
          } else {
            GrantRewardDialog(
              state = state,
              strings = strings,
              initialCoachId = "cch_001",
              onDismiss = {},
              onConfirm = { _, _, _, _, _, _, _, _, _ -> },
            )
          }
        }
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("payout_date_field").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("unified_date_picker_dialog").assertIsDisplayed()
    composeRule.onNodeWithTag("unified_date_picker_confirm_btn").performClick()
    composeRule.waitForIdle()

    showReward = true
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("reward_date_field").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("unified_date_picker_dialog").assertIsDisplayed()
    composeRule.onNodeWithTag("unified_date_picker_confirm_btn").performClick()
  }

  @Test
  fun subscriptionModalsAndScheduleScreen_useUnifiedDatePickerDialog() {
    val strings = localizedStrings(AppLanguage.AR)
    val todayIso = RegistrationDateCalculator.todayIso()
    val tx =
      FinancialTransaction(
        transactionId = "tx_smoke",
        centerId = SampleAcademyData.DEFAULT_CENTER_ID,
        studentId = "stu_001",
        subscriptionId = "sub_001",
        courseId = "crs_001",
        title = BilingualText("دفعة", "Ödeme"),
        category = BilingualText("اشتراكات", "Aidat"),
        type = TransactionType.INCOME,
        status = TransactionStatus.RECEIVED,
        amount = 1000,
        currencySymbol = "₺",
        paymentMethod = PaymentMethod.CASH,
        dateLabel = BilingualText(todayIso, todayIso),
        receivedDateIso = todayIso,
      )
    val courses =
      SampleAcademyData.courses.map { c ->
        CourseListItem(
          course = c,
          coach = SampleAcademyData.coaches.firstOrNull { it.coachId == c.coachId },
          activeEnrolledCount = 2,
        )
      }
    val sub = SampleAcademyData.subscriptions.first().copy(remainingAmount = 500, status = SubscriptionStatus.ACTIVE)
    val stuItem =
      StudentListItem(
        student = SampleAcademyData.students.first(),
        primaryCourse = SampleAcademyData.courses.first(),
        primaryGroup = SampleAcademyData.groups.first(),
        primaryCoach = SampleAcademyData.coaches.first(),
        primaryEnrollment = SampleAcademyData.enrollments.first(),
        latestSubscription = sub,
        courses = listOf(SampleAcademyData.courses.first()),
        groups = listOf(SampleAcademyData.groups.first()),
        enrollments = SampleAcademyData.enrollments.filter { it.studentId == "stu_001" },
        subscriptions = listOf(sub),
      )
    val state =
      AcademyUiState(
        language = AppLanguage.AR,
        currentRole = UserRole.MANAGER,
        coaches = SampleAcademyData.coaches,
        courses = courses,
        groups = SampleAcademyData.groups,
        subscriptions = listOf(sub),
      )
    var mode by mutableStateOf(0)

    composeRule.setContent {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        RingFlowTheme {
          when (mode) {
            0 ->
              EditTransactionDialog(
                tx = tx,
                currency = "₺",
                strings = strings,
                onDismiss = {},
                onConfirm = { _, _, _, _, _ -> Result.success(tx) },
              )
            1 ->
              EnrollAdditionalCourseDialog(
                studentItem = stuItem,
                state = state,
                strings = strings,
                onDismiss = {},
                onConfirm = { _, _, _, _, _, _, _, _ -> Result.success(sub) },
              )
            2 ->
              SubscriptionDetailModal(
                subscription = sub,
                studentItem = stuItem,
                state = state,
                strings = strings,
                onCollectPayment = { _, _, _, _, _, _ -> Result.success(tx) },
                onRenewSubscription = { _, _, _, _, _, _, _ -> Result.success(sub) },
                onFreezeSubscription = { _, _, _, _ -> Result.success(sub) },
                onReactivateSubscription = { Result.success(sub) },
                onSuspendSubscription = { _, _ -> Result.success(sub) },
                onEditTransaction = { _, _, _, _, _, _ -> Result.success(tx) },
                onVoidTransaction = { _, _ -> Result.success(tx) },
                onDismiss = {},
              )
            3 ->
              ScheduleScreen(
                state = state,
                strings = strings,
                onSelectDay = {},
                onRecordOrExecuteSession = { _, _, _, _, _, _, _, _, _ ->
                  Result.failure(IllegalStateException("noop"))
                },
              )
            else ->
              StudentRegistrationWizard(
                state = state,
                strings = strings,
                onCheckNationalId = { _, _ -> false },
                onSubmitRegistration = {},
                onCancel = {},
              )
          }
        }
      }
    }
    composeRule.waitForIdle()

    // 0: EditTransactionDialog
    composeRule.onNodeWithTag("edit_tx_date_input").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("unified_date_picker_dialog").assertIsDisplayed()
    composeRule.onNodeWithTag("unified_date_picker_confirm_btn").performClick()

    // 1: EnrollAdditionalCourseDialog
    mode = 1
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("enroll_start_date_input").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("unified_date_picker_dialog").assertIsDisplayed()
    composeRule.onNodeWithTag("unified_date_picker_confirm_btn").performClick()

    // 2: SubscriptionDetailModal -> Collect & Renew dialogs
    mode = 2
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("sub_detail_collect_button").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("collect_date_input").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("unified_date_picker_dialog").assertIsDisplayed()
    composeRule.onNodeWithTag("unified_date_picker_confirm_btn").performClick()
    composeRule.onNodeWithText(strings.cancelLabel).performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("sub_detail_renew_button").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("renew_start_input").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("unified_date_picker_dialog").assertIsDisplayed()
    composeRule.onNodeWithTag("unified_date_picker_confirm_btn").performClick()

    // 3: ScheduleScreen -> RecordActualSessionDialog
    mode = 3
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("schedule_tab_actual").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("record_actual_session_btn").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("record_actual_date_input").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("unified_date_picker_dialog").assertIsDisplayed()
    composeRule.onNodeWithTag("unified_date_picker_confirm_btn").performClick()

    // 4: StudentRegistrationWizard step 1 birth date
    mode = 4
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("step1_birth_date_input").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("unified_date_picker_dialog").assertIsDisplayed()
    composeRule.onAllNodesWithTag("unified_date_picker_confirm_btn")[0].performClick()
  }
}
