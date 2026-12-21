package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.example.localization.localizedStrings
import com.example.model.AppLanguage
import com.example.model.BilingualText
import com.example.model.Course
import com.example.model.CourseDiscipline
import com.example.model.CourseListItem
import com.example.model.TrainingGroup
import com.example.model.UserRole
import com.example.ui.screens.manager.AttendanceDateFilterMode
import com.example.ui.screens.manager.AttendanceFilterState
import com.example.ui.screens.manager.AttendanceScreen
import com.example.ui.screens.manager.validateAttendanceDateRange
import com.example.ui.theme.RingFlowTheme
import com.example.ui.viewmodel.AcademyUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AttendanceFiltersSheetRobolectricTest {

  @get:Rule
  val composeRule = createComposeRule()

  private fun sampleCourses(): List<CourseListItem> {
    val c1 =
      Course(
        courseId = "crs-1",
        centerId = "center-a",
        title = BilingualText("كيك بوكسينج", "Kick Boks"),
        discipline = CourseDiscipline.KICKBOXING,
        coachId = "coach-1",
        level = BilingualText("مبتدئ", "Başlangıç"),
        scheduleSummary = BilingualText("18:00 - 19:30", "18:00 - 19:30"),
        capacity = 20,
        monthlyPrice = 500,
      )
    val c2 =
      Course(
        courseId = "crs-2",
        centerId = "center-a",
        title = BilingualText("ملاكمة", "Boks"),
        discipline = CourseDiscipline.BOXING,
        coachId = "coach-1",
        level = BilingualText("متقدم", "İleri"),
        scheduleSummary = BilingualText("20:00 - 21:30", "20:00 - 21:30"),
        capacity = 15,
        monthlyPrice = 600,
      )
    return listOf(
      CourseListItem(course = c1, coach = null, activeEnrolledCount = 0),
      CourseListItem(course = c2, coach = null, activeEnrolledCount = 0),
    )
  }

  private fun sampleGroups(): List<TrainingGroup> =
    listOf(
      TrainingGroup(
        groupId = "grp-1",
        centerId = "center-a",
        courseId = "crs-1",
        coachId = "coach-1",
        name = BilingualText("أشبال كيك", "Kick Yıldız"),
        scheduleSummary = BilingualText("18:00", "18:00"),
        capacity = 12,
      ),
      TrainingGroup(
        groupId = "grp-2",
        centerId = "center-a",
        courseId = "crs-2",
        coachId = "coach-1",
        name = BilingualText("شباب ملاكمة", "Boks Genç"),
        scheduleSummary = BilingualText("20:00", "20:00"),
        capacity = 10,
      ),
    )

  @Test
  fun dateRangeValidationAndActiveCountRules() {
    val defaultState = AttendanceFilterState()
    assertEquals(0, defaultState.activeCount)
    assertTrue(defaultState.matchesDate("2026-12-01", "2026-12-16"))

    val todayState = AttendanceFilterState(dateMode = AttendanceDateFilterMode.TODAY_ONLY)
    assertEquals(1, todayState.activeCount)
    assertTrue(todayState.matchesDate("2026-12-16", "2026-12-16"))
    assertFalse(todayState.matchesDate("2026-12-15", "2026-12-16"))

    val fullState =
      AttendanceFilterState(
        dateMode = AttendanceDateFilterMode.DATE_RANGE,
        startDateIso = "2026-12-01",
        endDateIso = "2026-12-16",
        courseId = "crs-1",
        groupId = "grp-1",
      )
    assertEquals(3, fullState.activeCount)
    assertTrue(fullState.matchesDate("2026-12-10", "2026-12-16"))
    assertFalse(fullState.matchesDate("2026-11-30", "2026-12-16"))
    assertFalse(fullState.matchesDate("2026-12-17", "2026-12-16"))

    // End date older than start date rejected in AR and TR
    assertNotNull(
      validateAttendanceDateRange(
        AttendanceDateFilterMode.DATE_RANGE,
        "2026-12-16",
        "2026-12-01",
        AppLanguage.AR,
      ),
    )
    assertNotNull(
      validateAttendanceDateRange(
        AttendanceDateFilterMode.DATE_RANGE,
        "2026-12-16",
        "2026-12-01",
        AppLanguage.TR,
      ),
    )
    // Valid range passes
    assertNull(
      validateAttendanceDateRange(
        AttendanceDateFilterMode.DATE_RANGE,
        "2026-12-01",
        "2026-12-16",
        AppLanguage.AR,
      ),
    )
  }

  @Test
  fun bottomSheetDraftApplyResetDateValidationAndCourseGroupLink() {
    val state =
      AcademyUiState(
        isLoggedIn = true,
        currentRole = UserRole.MANAGER,
        activeCenterId = "center-a",
        language = AppLanguage.AR,
        courses = sampleCourses(),
        groups = sampleGroups(),
      )

    composeRule.setContent {
      RingFlowTheme {
        AttendanceScreen(
          state = state,
          strings = localizedStrings(AppLanguage.AR),
          onUpdateStatus = { _, _ -> },
          onMarkAllPresent = {},
        )
      }
    }

    // Main screen shows compact filter bar without badge and without scattered chips
    composeRule.onNodeWithTag("att_filters_bar").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("att_filters_active_badge").assertDoesNotExist()
    composeRule.onNodeWithTag("att_filter_course_ALL").assertDoesNotExist()

    // Enter search text and ensure it stays preserved across sheet open/apply
    composeRule.onNodeWithTag("att_search_input").performScrollTo().performTextInput("أحمد")

    // Open sheet -> draft change + close discards draft
    composeRule.onNodeWithTag("att_filters_bar").performScrollTo().performClick()
    composeRule.onNodeWithTag("att_filters_sheet").assertIsDisplayed()
    composeRule.onNodeWithTag("att_filter_date_today").performClick()
    composeRule.onNodeWithTag("att_filters_close_btn").performClick()
    composeRule.onNodeWithTag("att_filters_active_badge").assertDoesNotExist()

    // Re-open -> select course crs-1 -> only grp-1 is shown (grp-2 hidden)
    composeRule.onNodeWithTag("att_filters_bar").performScrollTo().performClick()
    composeRule.onNodeWithTag("att_filter_course_crs-1").performScrollTo().performClick()
    composeRule.onNodeWithTag("att_filter_group_grp-1").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("att_filter_group_grp-2").assertDoesNotExist()

    // Select invalid date range -> error blocks apply
    composeRule.onNodeWithTag("att_filter_date_range").performScrollTo().performClick()
    composeRule.onNodeWithTag("att_filter_start_date").performScrollTo().performTextInput("2026-12-20")
    composeRule.onNodeWithTag("att_filter_end_date").performScrollTo().performTextInput("2026-12-10")
    composeRule.onNodeWithTag("att_filters_apply_btn").performClick()
    composeRule.onNodeWithTag("att_filter_date_error").performScrollTo().assertIsDisplayed()

    // Fix by switching to TODAY_ONLY + select grp-1 -> Apply -> badge shows count 3
    composeRule.onNodeWithTag("att_filter_date_today").performScrollTo().performClick()
    composeRule.onNodeWithTag("att_filter_group_grp-1").performScrollTo().performClick()
    composeRule.onNodeWithTag("att_filters_apply_btn").performClick()

    composeRule.onNodeWithTag("att_filters_bar").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("att_filters_active_badge", useUnmergedTree = true).assertIsDisplayed()
    composeRule.onNodeWithText("أحمد").assertIsDisplayed()

    // Re-open -> Reset clears draft -> Apply removes badge
    composeRule.onNodeWithTag("att_filters_bar").performScrollTo().performClick()
    composeRule.onNodeWithTag("att_filters_reset_btn").performClick()
    composeRule.onNodeWithTag("att_filters_apply_btn").performClick()
    composeRule.onNodeWithTag("att_filters_active_badge").assertDoesNotExist()
  }
}
