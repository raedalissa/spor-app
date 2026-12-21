package com.example

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.unit.LayoutDirection
import com.example.localization.localizedStrings
import com.example.model.AppLanguage
import com.example.model.BilingualText
import com.example.model.Course
import com.example.model.CourseDiscipline
import com.example.model.CourseListItem
import com.example.model.CourseStatus
import com.example.model.Enrollment
import com.example.model.EnrollmentStatus
import com.example.model.Student
import com.example.model.StudentListItem
import com.example.model.Subscription
import com.example.model.SubscriptionStatus
import com.example.ui.components.CourseDetailsModal
import com.example.ui.components.enrolledStudentsForCourse
import com.example.ui.theme.RingFlowTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CourseDetailsEnrolledStudentsRobolectricTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  private fun sampleCourse(courseId: String = "crs-1", centerId: String = "center-a"): Course =
    Course(
      courseId = courseId,
      centerId = centerId,
      coachId = "coach-1",
      title = BilingualText("كيك بوكسينغ متقدم", "İleri Kickboks"),
      discipline = CourseDiscipline.KICKBOXING,
      level = BilingualText("متقدم", "İleri"),
      scheduleSummary = BilingualText("الإثنين - الأربعاء 18:00", "Pazartesi - Çarşamba 18:00"),
      capacity = 20,
      monthlyPrice = 1500,
      status = CourseStatus.ACTIVE,
      isPublishedForEnrollment = true,
    )

  private fun sampleStudentItem(
    studentId: String,
    centerId: String,
    nameAr: String,
    nameTr: String,
    courseId: String,
    enrollmentStatus: EnrollmentStatus = EnrollmentStatus.ACTIVE,
    enrollmentCenterId: String = centerId,
  ): StudentListItem {
    val student =
      Student(
        studentId = studentId,
        centerId = centerId,
        name = BilingualText(nameAr, nameTr),
        phone = "0500000000",
        age = 16,
        beltOrLevel = BilingualText("حزام أزرق", "Mavi Kuşak"),
        attendanceRate = 95,
      )
    val enrollment =
      Enrollment(
        enrollmentId = "enr-$studentId-$courseId",
        centerId = enrollmentCenterId,
        studentId = studentId,
        courseId = courseId,
        groupId = "grp-1",
        status = enrollmentStatus,
      )
    val subscription =
      Subscription(
        subscriptionId = "sub-$studentId",
        centerId = centerId,
        studentId = studentId,
        courseId = courseId,
        planTitle = BilingualText("اشتراك شهري", "Aylık Üyelik"),
        amount = 1500,
        paidAmount = 1500,
        startDateEpochMs = 1_700_000_000_000L,
        endDateEpochMs = 1_900_000_000_000L,
        daysRemaining = 25,
        status = SubscriptionStatus.ACTIVE,
        studentNameSnapshot = BilingualText(nameAr, nameTr),
      )
    return StudentListItem(
      student = student,
      primaryCourse = sampleCourse(courseId = courseId, centerId = centerId),
      primaryEnrollment = enrollment,
      latestSubscription = subscription,
      enrollments = listOf(enrollment),
      subscriptions = listOf(subscription),
    )
  }

  @Test
  fun enrolledStudentsForCourse_filtersByCourseActiveStatusAndCenterId() {
    val course = sampleCourse(courseId = "crs-1", centerId = "center-a")
    val activeInCenter = sampleStudentItem("stu-1", "center-a", "أحمد علي", "Ahmet Ali", "crs-1", EnrollmentStatus.ACTIVE)
    val pausedInCenter = sampleStudentItem("stu-2", "center-a", "عمر حسن", "Ömer Hasan", "crs-1", EnrollmentStatus.PAUSED)
    val otherCourse = sampleStudentItem("stu-3", "center-a", "خالد يوسف", "Halit Yusuf", "crs-2", EnrollmentStatus.ACTIVE)
    val otherCenter = sampleStudentItem("stu-4", "center-b", "سالم فهد", "Salim Fahad", "crs-1", EnrollmentStatus.ACTIVE)
    val mismatchedEnrollmentCenter =
      sampleStudentItem(
        studentId = "stu-5",
        centerId = "center-a",
        nameAr = "طارق نور",
        nameTr = "Tarık Nur",
        courseId = "crs-1",
        enrollmentStatus = EnrollmentStatus.ACTIVE,
        enrollmentCenterId = "center-b",
      )

    val result =
      enrolledStudentsForCourse(
        course = course,
        students = listOf(activeInCenter, pausedInCenter, otherCourse, otherCenter, mismatchedEnrollmentCenter, activeInCenter),
        activeCenterId = "center-a",
      )

    assertEquals(listOf("stu-1"), result.map { it.id })
  }

  @Test
  fun courseDetailsModal_arabicRtl_showsEnrolledStudentsAndOpensProfile() {
    val course = sampleCourse(courseId = "crs-1", centerId = "center-a")
    val item = CourseListItem(course = course, coach = null, activeEnrolledCount = 1)
    val stuA = sampleStudentItem("stu-1", "center-a", "أحمد علي", "Ahmet Ali", "crs-1")
    val stuOtherCenter = sampleStudentItem("stu-99", "center-b", "طالب مركز آخر", "Başka Merkez", "crs-1")
    var openedStudentId: String? = null
    val strings = localizedStrings(AppLanguage.AR)

    composeTestRule.setContent {
      RingFlowTheme {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
          CourseDetailsModal(
            courseItem = item,
            coaches = emptyList(),
            groups = emptyList(),
            assignmentHistory = emptyList(),
            language = AppLanguage.AR,
            currencySymbol = "₺",
            strings = strings,
            enrolledStudents = listOf(stuA, stuOtherCenter),
            showEnrolledStudents = true,
            onOpenStudentProfile = { openedStudentId = it.id },
            onDismiss = {},
          )
        }
      }
    }

    composeTestRule.onNodeWithTag("course_details_lazy_list").performScrollToKey("enrolled_students")
    composeTestRule.onNodeWithTag("course_detail_enrolled_students_section").assertIsDisplayed()
    composeTestRule.onNodeWithText(strings.enrolledStudentsTitle).assertIsDisplayed()
    composeTestRule.onNodeWithTag("course_detail_student_item_stu-1").assertIsDisplayed()
    composeTestRule.onNodeWithText("أحمد علي").assertIsDisplayed()
    // Student from another center must not appear
    composeTestRule.onNodeWithTag("course_detail_student_item_stu-99").assertDoesNotExist()

    composeTestRule.onNodeWithTag("course_detail_student_item_stu-1").performClick()
    assertEquals("stu-1", openedStudentId)
  }

  @Test
  fun courseDetailsModal_turkishLtr_showsEnrolledStudentsAndOpensProfile() {
    val course = sampleCourse(courseId = "crs-1", centerId = "center-a")
    val item = CourseListItem(course = course, coach = null, activeEnrolledCount = 1)
    val stu = sampleStudentItem("stu-tr-1", "center-a", "كريم زيد", "Kerem Zeyd", "crs-1")
    var openedStudentId: String? = null
    val strings = localizedStrings(AppLanguage.TR)

    composeTestRule.setContent {
      RingFlowTheme {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
          CourseDetailsModal(
            courseItem = item,
            coaches = emptyList(),
            groups = emptyList(),
            assignmentHistory = emptyList(),
            language = AppLanguage.TR,
            currencySymbol = "₺",
            strings = strings,
            enrolledStudents = listOf(stu),
            showEnrolledStudents = true,
            onOpenStudentProfile = { openedStudentId = it.id },
            onDismiss = {},
          )
        }
      }
    }

    composeTestRule.onNodeWithTag("course_details_lazy_list").performScrollToKey("enrolled_students")
    composeTestRule.onNodeWithTag("course_detail_enrolled_students_section").assertIsDisplayed()
    composeTestRule.onNodeWithText(strings.enrolledStudentsTitle).assertIsDisplayed()
    composeTestRule.onNodeWithText("Kerem Zeyd").assertIsDisplayed()
    composeTestRule.onNodeWithTag("course_detail_student_item_stu-tr-1").performClick()
    assertEquals("stu-tr-1", openedStudentId)
  }

  @Test
  fun courseDetailsModal_emptyStudents_showsEmptyStateSafely() {
    val course = sampleCourse(courseId = "crs-empty", centerId = "center-a")
    val item = CourseListItem(course = course, coach = null, activeEnrolledCount = 0)
    val strings = localizedStrings(AppLanguage.AR)
    var clicked = false

    composeTestRule.setContent {
      RingFlowTheme {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
          CourseDetailsModal(
            courseItem = item,
            coaches = emptyList(),
            groups = emptyList(),
            assignmentHistory = emptyList(),
            language = AppLanguage.AR,
            currencySymbol = "₺",
            strings = strings,
            enrolledStudents = emptyList(),
            showEnrolledStudents = true,
            onOpenStudentProfile = { clicked = true },
            onDismiss = {},
          )
        }
      }
    }

    composeTestRule.onNodeWithTag("course_details_lazy_list").performScrollToKey("enrolled_students")
    composeTestRule.onNodeWithTag("course_detail_enrolled_students_section").assertIsDisplayed()
    composeTestRule.onNodeWithTag("course_detail_no_students_label").assertIsDisplayed()
    composeTestRule.onNodeWithText(strings.noEnrolledStudentsInCourse).assertIsDisplayed()
    assertTrue(!clicked)
  }
}
