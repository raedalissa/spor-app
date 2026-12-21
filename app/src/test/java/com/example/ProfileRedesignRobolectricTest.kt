package com.example

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.LayoutDirection
import com.example.localization.localizedStrings
import com.example.model.AppLanguage
import com.example.model.BilingualText
import com.example.model.Coach
import com.example.model.CoachAccountStatus
import com.example.model.CoachProfileDetails
import com.example.model.Course
import com.example.model.CourseDiscipline
import com.example.model.CourseListItem
import com.example.model.Enrollment
import com.example.model.Student
import com.example.model.StudentGender
import com.example.model.StudentListItem
import com.example.model.StudentProfileEditRequest
import com.example.model.Subscription
import com.example.model.SubscriptionStatus
import com.example.model.TrainingGroup
import com.example.model.UserRole
import com.example.ui.screens.coach.CoachProfileScreen
import com.example.ui.screens.manager.CoachDetailModal
import com.example.ui.screens.manager.StudentProfileModal
import com.example.ui.screens.student.StudentProfileMessagesScreen
import com.example.ui.theme.RingFlowTheme
import com.example.ui.viewmodel.AcademyUiState
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ProfileRedesignRobolectricTest {

  @get:Rule val composeRule = createComposeRule()

  private val centerId = "ctr_yavuz27"
  private val sampleCoach =
    Coach(
      coachId = "coach_1",
      centerId = centerId,
      userId = "usr_coach_1",
      name = BilingualText("أحمد العلي", "Ahmet Ali"),
      specialty = CourseDiscipline.KICKBOXING,
      phone = "05551234567",
      username = "ahmet_coach",
      status = CoachAccountStatus.ACTIVE,
    )
  private val sampleCourse =
    Course(
      courseId = "crs_1",
      centerId = centerId,
      title = BilingualText("كيك بوكسينغ متقدم", "İleri Kickboks"),
      discipline = CourseDiscipline.KICKBOXING,
      coachId = sampleCoach.coachId,
      level = BilingualText("متقدم", "İleri"),
      scheduleSummary = BilingualText("الإثنين/الأربعاء 18:00", "Pzt/Çar 18:00"),
      capacity = 20,
      monthlyPrice = 1500,
    )
  private val sampleGroup =
    TrainingGroup(
      groupId = "grp_1",
      centerId = centerId,
      courseId = sampleCourse.courseId,
      coachId = sampleCoach.coachId,
      name = BilingualText("المجموعة الذهبية", "Altın Grup"),
      scheduleSummary = BilingualText("18:00-19:30", "18:00-19:30"),
      capacity = 15,
    )
  private val sampleStudent =
    Student(
      studentId = "stu_101",
      centerId = centerId,
      userId = "usr_stu_101",
      name = BilingualText("عمر حسن", "Ömer Hasan"),
      gender = StudentGender.MALE,
      beltOrLevel = BilingualText("حزام أزرق", "Mavi Kuşak"),
      phone = "05559876543",
      age = 18,
      attendanceRate = 92,
      athleticGoalsNotes = "التحضير للبطولة الإقليمية",
    )
  private val sampleSub =
    Subscription(
      subscriptionId = "sub_1",
      centerId = centerId,
      studentId = sampleStudent.studentId,
      courseId = sampleCourse.courseId,
      planTitle = BilingualText("اشتراك شهري", "Aylık Abonelik"),
      amount = 1500,
      paidAmount = 1000,
      remainingAmount = 500,
      currencySymbol = "TRY",
      startDateIso = "2026-12-01",
      endDateIso = "2026-12-31",
      startDateEpochMs = 1_764_547_200_000L,
      endDateEpochMs = 1_767_139_200_000L,
      status = SubscriptionStatus.ACTIVE,
      daysRemaining = 12,
      studentNameSnapshot = sampleStudent.name,
    )
  private val sampleEnrollment =
    Enrollment(
      enrollmentId = "enr_1",
      centerId = centerId,
      studentId = sampleStudent.studentId,
      courseId = sampleCourse.courseId,
      groupId = sampleGroup.groupId,
    )
  private val sampleStudentItem =
    StudentListItem(
      student = sampleStudent,
      primaryCourse = sampleCourse,
      primaryGroup = sampleGroup,
      primaryCoach = sampleCoach,
      primaryEnrollment = sampleEnrollment,
      latestSubscription = sampleSub,
      subscriptions = listOf(sampleSub),
      enrollments = listOf(sampleEnrollment),
      courses = listOf(sampleCourse),
      groups = listOf(sampleGroup),
    )

  @Test
  fun coachOwnProfile_isReadOnly_hidesAdminNotes_andShowsBottomPdfBar() {
    val details =
      CoachProfileDetails(
        coachId = sampleCoach.coachId,
        centerId = centerId,
        bio = "مدرب معتمد في الكيك بوكسينغ",
        adminNotes = "SECRET_MANAGER_ONLY_NOTE",
      )
    val state =
      AcademyUiState(
        isLoggedIn = true,
        currentRole = UserRole.COACH,
        activeCenterId = centerId,
        activeUserId = "usr_coach_1",
        language = AppLanguage.AR,
        coaches = listOf(sampleCoach),
        coachProfiles = listOf(details),
        courses = listOf(CourseListItem(course = sampleCourse, coach = sampleCoach, activeEnrolledCount = 1)),
        groups = listOf(sampleGroup),
        students = listOf(sampleStudentItem),
      )

    composeRule.setContent {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        RingFlowTheme {
          CoachProfileScreen(
            state = state,
            strings = localizedStrings(AppLanguage.AR),
            onSelectLanguage = {},
            onSelectTheme = {},
            onLogout = {},
          )
        }
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("coach_profile_readonly_badge").assertIsDisplayed()
    composeRule.onNodeWithTag("coach_profile_bottom_pdf_bar").assertIsDisplayed()
    composeRule.onAllNodesWithTag("coach_detail_edit_btn").assertCountEquals(0)
    assertTrue(composeRule.onAllNodesWithText("SECRET_MANAGER_ONLY_NOTE").fetchSemanticsNodes().isEmpty())
    assertTrue(composeRule.onAllNodesWithText("8").fetchSemanticsNodes().isEmpty())
  }

  @Test
  fun managerCoachDetail_showsEditButton_avatar_andPdfBar() {
    var editClicked = false
    val state =
      AcademyUiState(
        isLoggedIn = true,
        currentRole = UserRole.MANAGER,
        activeCenterId = centerId,
        activeUserId = "usr_mgr",
        language = AppLanguage.AR,
        coaches = listOf(sampleCoach),
        courses = listOf(CourseListItem(course = sampleCourse, coach = sampleCoach, activeEnrolledCount = 1)),
        groups = listOf(sampleGroup),
        students = listOf(sampleStudentItem),
      )

    composeRule.setContent {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        RingFlowTheme {
          CoachDetailModal(
            coach = sampleCoach,
            state = state,
            strings = localizedStrings(AppLanguage.AR),
            onEdit = { editClicked = true },
            onSetStatus = {},
            onResetPassword = { _, _ -> },
            onDeleteSafe = {},
            onDismiss = {},
          )
        }
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("coach_detail_avatar").assertIsDisplayed()
    composeRule.onNodeWithTag("coach_detail_edit_btn").assertIsDisplayed().performClick()
    assertTrue(editClicked)
    composeRule.onNodeWithTag("coach_detail_bottom_pdf_bar").assertIsDisplayed()
  }

  @Test
  fun studentOwnProfile_isReadOnly_keepsEditRequestAndPdfBar() {
    val state =
      AcademyUiState(
        isLoggedIn = true,
        currentRole = UserRole.STUDENT,
        activeCenterId = centerId,
        activeUserId = "usr_stu_101",
        language = AppLanguage.AR,
        students = listOf(sampleStudentItem),
        coaches = listOf(sampleCoach),
        courses = listOf(CourseListItem(course = sampleCourse, coach = sampleCoach, activeEnrolledCount = 1)),
        groups = listOf(sampleGroup),
      )

    composeRule.setContent {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        RingFlowTheme {
          StudentProfileMessagesScreen(
            state = state,
            strings = localizedStrings(AppLanguage.AR),
            onSelectLanguage = {},
            onSelectTheme = {},
            onLogout = {},
            onSubmitProfileEditRequest = { req: StudentProfileEditRequest -> Result.success(req) },
          )
        }
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("student_account_readonly_badge").assertIsDisplayed()
    composeRule.onNodeWithTag("student_profile_bottom_pdf_bar").assertIsDisplayed()
    composeRule.onAllNodesWithTag("edit_student_button").assertCountEquals(0)
  }

  @Test
  fun studentProfileModal_hidesEditAndFinanceFromCoach() {
    val coachState =
      AcademyUiState(
        isLoggedIn = true,
        currentRole = UserRole.COACH,
        activeCenterId = centerId,
        activeUserId = "usr_coach_1",
        language = AppLanguage.AR,
        coaches = listOf(sampleCoach),
      )

    composeRule.setContent {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        RingFlowTheme {
          StudentProfileModal(
            item = sampleStudentItem,
            state = coachState,
            strings = localizedStrings(AppLanguage.AR),
            onRenewSubscription = {},
            onCheckNationalId = { _, _ -> false },
            onSaveEditedStudent = { Result.success(Unit) },
            onDismiss = {},
          )
        }
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("profile_student_id").assertIsDisplayed()
    composeRule.onAllNodesWithTag("edit_student_button").assertCountEquals(0)
    composeRule.onAllNodesWithTag("toggle_subscription_details_button").assertCountEquals(0)
  }
}
