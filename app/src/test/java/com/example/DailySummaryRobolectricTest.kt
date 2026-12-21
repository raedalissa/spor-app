package com.example

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.LayoutDirection
import com.example.domain.DailyAcademySummaryCalculator
import com.example.domain.RegistrationDateCalculator
import com.example.localization.localizedStrings
import com.example.model.AcademyAttendanceLog
import com.example.model.ActualClassSession
import com.example.model.ActualClassSessionStatus
import com.example.model.AppLanguage
import com.example.model.AttendanceRecord
import com.example.model.AttendanceStatus
import com.example.model.BilingualText
import com.example.model.Coach
import com.example.model.CoachAccountStatus
import com.example.model.CoachProfileDetails
import com.example.model.Course
import com.example.model.CourseDiscipline
import com.example.model.CourseEnrollmentRequest
import com.example.model.CourseEnrollmentRequestItem
import com.example.model.CourseListItem
import com.example.model.Enrollment
import com.example.model.EnrollmentRequestStatus
import com.example.model.FinancialTransaction
import com.example.model.GeneralAttendanceStatus
import com.example.model.ManagerDestination
import com.example.model.Student
import com.example.model.StudentGender
import com.example.model.StudentListItem
import com.example.model.StudentNote
import com.example.model.ThemePreference
import com.example.model.TransactionStatus
import com.example.model.TransactionType
import com.example.model.User
import com.example.model.UserRole
import com.example.ui.screens.manager.DailySummaryScreen
import com.example.ui.screens.manager.ManagerDashboardScreen
import com.example.ui.screens.manager.ManagerShell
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
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DailySummaryRobolectricTest {

  @get:Rule val composeRule = createComposeRule()

  private val centerA = "ctr_alpha"
  private val centerB = "ctr_beta"
  private val todayIso = RegistrationDateCalculator.todayIso()
  private val yesterdayIso = RegistrationDateCalculator.addDaysToIso(todayIso, -1) ?: "2026-12-18"
  private val twoDaysAgoIso = RegistrationDateCalculator.addDaysToIso(todayIso, -2) ?: "2026-12-17"
  private val tomorrowIso = RegistrationDateCalculator.addDaysToIso(todayIso, 1) ?: "2026-12-20"

  private fun buildRichState(
    role: UserRole = UserRole.MANAGER,
    activeCenterId: String = centerA,
    selectedDateIso: String = yesterdayIso,
    language: AppLanguage = AppLanguage.AR,
  ): AcademyUiState {
    val coachA =
      Coach(
        coachId = "coach_a",
        centerId = centerA,
        userId = "usr_coach_a",
        name = BilingualText("المدرب طارق", "Antrenör Tarık"),
        specialty = CourseDiscipline.KICKBOXING,
        phone = "05551112233",
        username = "tarik_coach",
        status = CoachAccountStatus.ACTIVE,
      )
    val courseA =
      Course(
        courseId = "crs_a",
        centerId = centerA,
        title = BilingualText("كيك بوكسينغ", "Kickboks"),
        discipline = CourseDiscipline.KICKBOXING,
        coachId = coachA.coachId,
        level = BilingualText("متوسط", "Orta"),
        scheduleSummary = BilingualText("18:00-19:00", "18:00-19:00"),
        capacity = 20,
        monthlyPrice = 1200,
      )
    val stuA =
      Student(
        studentId = "stu_a",
        centerId = centerA,
        userId = "usr_stu_a",
        name = BilingualText("زيد عمر", "Zeyd Ömer"),
        gender = StudentGender.MALE,
        beltOrLevel = BilingualText("حزام أصفر", "Sarı Kuşak"),
        phone = "05554445566",
        age = 16,
        attendanceRate = 95,
        primaryCoachId = coachA.coachId,
      )
    val stuOther =
      Student(
        studentId = "stu_other",
        centerId = centerA,
        userId = "usr_stu_other",
        name = BilingualText("كريم سامي", "Kerim Sami"),
        gender = StudentGender.MALE,
        beltOrLevel = BilingualText("مبتدئ", "Başlangıç"),
        phone = "05557778899",
        age = 17,
        attendanceRate = 80,
      )
    val courseOther =
      Course(
        courseId = "crs_other",
        centerId = centerA,
        title = BilingualText("ملاكمة", "Boks"),
        discipline = CourseDiscipline.BOXING,
        coachId = "coach_other",
        level = BilingualText("مبتدئ", "Başlangıç"),
        scheduleSummary = BilingualText("19:00-20:00", "19:00-20:00"),
        capacity = 20,
        monthlyPrice = 1000,
      )

    val activeUser =
      when (role) {
        UserRole.MANAGER ->
          User(
            userId = "usr_mgr",
            centerId = activeCenterId,
            role = UserRole.MANAGER,
            displayName = BilingualText("إدارة المركز", "Merkez Yönetimi"),
          )
        UserRole.COACH ->
          User(
            userId = coachA.userId ?: "usr_coach_a",
            centerId = activeCenterId,
            role = UserRole.COACH,
            linkedEntityId = coachA.coachId,
            displayName = coachA.name,
          )
        UserRole.STUDENT ->
          User(
            userId = stuA.userId ?: "usr_stu_a",
            centerId = activeCenterId,
            role = UserRole.STUDENT,
            linkedEntityId = stuA.studentId,
            displayName = stuA.name,
          )
      }

    val yesterdayEpochMs = RegistrationDateCalculator.isoToEpochMs(yesterdayIso) + 3_600_000L
    val enrA =
      Enrollment(
        enrollmentId = "enr_a",
        centerId = centerA,
        studentId = stuA.studentId,
        courseId = courseA.courseId,
        groupId = "grp_a",
      )
    val enrOther =
      Enrollment(
        enrollmentId = "enr_other",
        centerId = centerA,
        studentId = stuOther.studentId,
        courseId = courseOther.courseId,
        groupId = "grp_other",
      )

    return AcademyUiState(
      activeCenterId = activeCenterId,
      activeUserId = activeUser.userId,
      language = language,
      themePreference = ThemePreference.BLACK_GOLD,
      isLoggedIn = true,
      currentRole = role,
      activeUser = activeUser,
      selectedDailySummaryDateIso = selectedDateIso,
      coaches = listOf(coachA),
      courses =
        listOf(
          CourseListItem(course = courseA, coach = coachA, activeEnrolledCount = 1),
          CourseListItem(course = courseOther, coach = null, activeEnrolledCount = 1),
        ),
      students =
        listOf(
          StudentListItem(
            student = stuA,
            primaryCourse = courseA,
            primaryCoach = coachA,
            primaryEnrollment = enrA,
            latestSubscription = null,
            courses = listOf(courseA),
          ),
          StudentListItem(
            student = stuOther,
            primaryCourse = courseOther,
            primaryEnrollment = enrOther,
            latestSubscription = null,
            courses = listOf(courseOther),
          ),
        ),
      enrollments = listOf(enrA, enrOther),
      academyAttendanceLogs =
        listOf(
          AcademyAttendanceLog(
            attendanceId = "gate_a",
            centerId = centerA,
            studentId = stuA.studentId,
            courseId = courseA.courseId,
            dateIso = yesterdayIso,
            checkInTime = "17:45",
            checkInEpochMs = yesterdayEpochMs,
            status = GeneralAttendanceStatus.OPEN,
            studentNameSnapshot = stuA.name,
            courseNameSnapshot = courseA.title,
          ),
          // Cross-center leak candidate — must be blocked
          AcademyAttendanceLog(
            attendanceId = "gate_beta_leak",
            centerId = centerB,
            studentId = "stu_beta",
            dateIso = yesterdayIso,
            checkInTime = "18:00",
            checkInEpochMs = yesterdayEpochMs,
            status = GeneralAttendanceStatus.OPEN,
            studentNameSnapshot = BilingualText("طالب مركز آخر", "Diğer Merkez Öğrencisi"),
          ),
        ),
      attendance =
        listOf(
          AttendanceRecord(
            recordId = "att_a",
            centerId = centerA,
            studentId = stuA.studentId,
            courseId = courseA.courseId,
            sessionId = "ses_a",
            dateIso = yesterdayIso,
            status = AttendanceStatus.PRESENT,
            checkInTime = "18:00",
            studentNameSnapshot = stuA.name,
            courseTitleSnapshot = courseA.title,
          ),
          AttendanceRecord(
            recordId = "att_other",
            centerId = centerA,
            studentId = stuOther.studentId,
            courseId = courseOther.courseId,
            sessionId = "ses_other",
            dateIso = yesterdayIso,
            status = AttendanceStatus.ABSENT,
            checkInTime = "19:00",
            studentNameSnapshot = stuOther.name,
            courseTitleSnapshot = courseOther.title,
          ),
        ),
      actualClassSessions =
        listOf(
          ActualClassSession(
            actualSessionId = "ses_a",
            centerId = centerA,
            courseId = courseA.courseId,
            groupId = "grp_a",
            coachId = coachA.coachId,
            sessionDateIso = yesterdayIso,
            startMinuteOfDay = 18 * 60,
            endMinuteOfDay = 19 * 60,
            hall = BilingualText("الصالة A", "Salon A"),
            status = ActualClassSessionStatus.EXECUTED,
          ),
          ActualClassSession(
            actualSessionId = "ses_beta",
            centerId = centerB,
            courseId = "crs_beta",
            groupId = "grp_beta",
            coachId = "coach_beta",
            sessionDateIso = yesterdayIso,
            startMinuteOfDay = 20 * 60,
            endMinuteOfDay = 21 * 60,
            hall = BilingualText("صالة أخرى", "Diğer Salon"),
            status = ActualClassSessionStatus.EXECUTED,
          ),
        ),
      transactions =
        listOf(
          FinancialTransaction(
            transactionId = "tx_a",
            centerId = centerA,
            studentId = stuA.studentId,
            title = BilingualText("دفعة اشتراك زيد", "Zeyd Ödemesi"),
            category = BilingualText("اشتراكات", "Üyelikler"),
            type = TransactionType.INCOME,
            status = TransactionStatus.RECEIVED,
            amount = 1500,
            dateLabel = BilingualText(yesterdayIso, yesterdayIso),
            receivedDateIso = yesterdayIso,
            occurredAtEpochMs = yesterdayEpochMs,
          ),
          FinancialTransaction(
            transactionId = "tx_beta_leak",
            centerId = centerB,
            title = BilingualText("دفعة مركز آخر", "Diğer Merkez Ödemesi"),
            category = BilingualText("اشتراكات", "Üyelikler"),
            type = TransactionType.INCOME,
            status = TransactionStatus.RECEIVED,
            amount = 9999,
            dateLabel = BilingualText(yesterdayIso, yesterdayIso),
            receivedDateIso = yesterdayIso,
            occurredAtEpochMs = yesterdayEpochMs,
          ),
        ),
      coachProfiles =
        listOf(
          CoachProfileDetails(
            coachId = coachA.coachId,
            centerId = centerA,
            adminNotes = "SECRET_COACH_ADMIN_NOTE_DO_NOT_EXPOSE",
          ),
        ),
      enrollmentRequests =
        listOf(
          CourseEnrollmentRequestItem(
            request =
              CourseEnrollmentRequest(
                requestId = "req_1",
                centerId = centerA,
                studentId = stuA.studentId,
                courseId = courseA.courseId,
                groupId = "grp_a",
                status = EnrollmentRequestStatus.PENDING,
                submittedAtEpochMs = yesterdayEpochMs,
                adminNote = "SECRET_REQ_ADMIN_NOTE",
              ),
            student = stuA,
            course = courseA,
            group = null,
            coach = coachA,
          ),
        ),
      studentNotes =
        listOf(
          StudentNote(
            noteId = "note_visible",
            centerId = centerA,
            studentId = stuA.studentId,
            title = "ملاحظة إيجابية ظاهرة",
            details = "تقدم ممتاز في التوازن",
            authorUserId = "usr_mgr",
            authorName = "Manager",
            authorRole = "MANAGER",
            createdAtEpochMs = yesterdayEpochMs,
            visibleToStudent = true,
          ),
          StudentNote(
            noteId = "note_hidden",
            centerId = centerA,
            studentId = stuA.studentId,
            title = "PRIVATE_STUDENT_NOTE_HIDDEN_FROM_STUDENT",
            details = "Hidden from student profile view",
            authorUserId = "usr_mgr",
            authorName = "Manager",
            authorRole = "MANAGER",
            createdAtEpochMs = yesterdayEpochMs,
            visibleToStudent = false,
          ),
        ),
    )
  }

  @Test
  fun calculator_enforcesCenterIsolation_futureBlocking_rbacAndAdminNoteHiding() {
    // 1. Future date is clamped to today
    assertEquals(todayIso, DailyAcademySummaryCalculator.clampToTodayIso(tomorrowIso, todayIso))
    assertEquals(todayIso, DailyAcademySummaryCalculator.shiftDateIso(todayIso, 1, todayIso))
    assertEquals(yesterdayIso, DailyAcademySummaryCalculator.shiftDateIso(todayIso, -1, todayIso))

    // 2. Manager sees centerA data only (no centerB leaks) and financialSummary, never adminNotes
    val mgrState = buildRichState(role = UserRole.MANAGER, selectedDateIso = yesterdayIso)
    val mgrSummary = DailyAcademySummaryCalculator.build(mgrState, yesterdayIso, todayIso)
    assertFalse(mgrSummary.isReadOnly)
    assertTrue(mgrSummary.canViewFinance)
    assertNotNull(mgrSummary.financialSummary)
    assertEquals(1500, mgrSummary.financialSummary!!.totalIncome)
    assertEquals(1, mgrSummary.gateLogs.size)
    assertEquals("gate_a", mgrSummary.gateLogs.first().attendanceId)
    assertEquals(1, mgrSummary.sessions.size)
    assertTrue(mgrSummary.updates.none { it.title.ar.contains("SECRET_") || it.subtitle.ar.contains("SECRET_") })

    // 3. Coach (Read Only): financialSummary must be null, scoped to coach's course/student only
    val coachState = buildRichState(role = UserRole.COACH, selectedDateIso = yesterdayIso)
    val coachSummary = DailyAcademySummaryCalculator.build(coachState, yesterdayIso, todayIso)
    assertTrue(coachSummary.isReadOnly)
    assertFalse(coachSummary.canViewFinance)
    assertNull(coachSummary.financialSummary)
    assertEquals(1, coachSummary.courseAttendance.size)
    assertEquals("att_a", coachSummary.courseAttendance.first().recordId)

    // 4. Student (Read Only): financialSummary null, only own logs, and ONLY visibleToStudent == true notes
    val studentState = buildRichState(role = UserRole.STUDENT, selectedDateIso = yesterdayIso)
    val studentSummary = DailyAcademySummaryCalculator.build(studentState, yesterdayIso, todayIso)
    assertTrue(studentSummary.isReadOnly)
    assertNull(studentSummary.financialSummary)
    assertEquals(1, studentSummary.courseAttendance.size)
    assertTrue(studentSummary.updates.any { it.id == "note_note_visible" })
    assertTrue(studentSummary.updates.none { it.id == "note_note_hidden" })

    // 5. Empty date has no data and no fabricated defaults
    val emptySummary = DailyAcademySummaryCalculator.build(mgrState, twoDaysAgoIso, todayIso)
    assertFalse(emptySummary.hasAnyData)
    assertEquals(0, emptySummary.gateCheckInsTotal)
    assertNull(emptySummary.financialSummary)

    // 6. Blank centerId returns empty summary (fail-closed)
    val blankCenterSummary =
      DailyAcademySummaryCalculator.build(
        buildRichState(role = UserRole.MANAGER, activeCenterId = "", selectedDateIso = yesterdayIso),
        yesterdayIso,
        todayIso,
      )
    assertFalse(blankCenterSummary.hasAnyData)
  }

  @Test
  fun dashboardDateBadge_opensPickerWithSearchConfirmButtonAndNavigatesToDailySummary_arRtl() {
    val stringsAr = localizedStrings(AppLanguage.AR)
    val baseState = buildRichState(role = UserRole.MANAGER, selectedDateIso = todayIso, language = AppLanguage.AR)

    composeRule.setContent {
      var uiState by remember { mutableStateOf(baseState) }
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        RingFlowTheme(darkTheme = true, blackGoldTheme = true) {
          ManagerShell(
            state = uiState,
            strings = stringsAr,
            onSelectDestination = { dest -> uiState = uiState.copy(managerDestination = dest) },
            onToggleLanguage = {},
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
            onOpenDailySummary = { pickedIso ->
              uiState =
                uiState.copy(
                  selectedDailySummaryDateIso = pickedIso,
                  managerDestination = ManagerDestination.DAILY_SUMMARY,
                )
            },
            onShiftDailySummaryDate = { delta ->
              uiState =
                uiState.copy(
                  selectedDailySummaryDateIso =
                    DailyAcademySummaryCalculator.shiftDateIso(uiState.selectedDailySummaryDateIso, delta, todayIso),
                )
            },
          )
        }
      }
    }
    composeRule.waitForIdle()

    // Gold date pill is directly clickable on Dashboard
    composeRule.onNodeWithTag("dashboard_date_badge").assertIsDisplayed().performClick()
    composeRule.waitForIdle()

    // Opens DatePickerDialog with "بحث / عرض الملخص" and NO quick shortcuts
    composeRule.onNodeWithTag("unified_date_picker_dialog").assertIsDisplayed()
    composeRule.onNodeWithText(stringsAr.searchShowSummaryAction).assertIsDisplayed()
    assertTrue(composeRule.onAllNodesWithText(stringsAr.todayShortcutLabel).fetchSemanticsNodes().isEmpty())

    // Confirming navigates via current ManagerDestination navigation to DailySummaryScreen
    composeRule.onNodeWithTag("unified_date_picker_confirm_btn").performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("daily_summary_screen").assertIsDisplayed()
    composeRule.onNodeWithTag("daily_summary_date_badge").assertIsDisplayed()
    composeRule.onNodeWithTag("daily_summary_date_iso_text", useUnmergedTree = true).assertIsDisplayed()
    // On todayIso, Next Day must be disabled (future dates blocked), Prev Day enabled
    composeRule.onNodeWithTag("daily_summary_next_day_btn").assertIsNotEnabled()
    composeRule.onNodeWithTag("daily_summary_prev_day_btn").assertIsEnabled().performClick()
    composeRule.waitForIdle()

    // Now on yesterdayIso -> data from yesterday is visible + Next Day becomes enabled
    composeRule.onNodeWithTag("daily_summary_next_day_btn").assertIsEnabled()
    composeRule
      .onNodeWithTag("daily_summary_screen")
      .performScrollToNode(androidx.compose.ui.test.hasTestTag("daily_summary_finance_section"))
    composeRule.onNodeWithTag("daily_summary_finance_section").assertIsDisplayed()

    // Step back one more day (twoDaysAgoIso) -> empty state shown cleanly with zero fake data
    composeRule
      .onNodeWithTag("daily_summary_screen")
      .performScrollToNode(androidx.compose.ui.test.hasTestTag("daily_summary_prev_day_btn"))
    composeRule.onNodeWithTag("daily_summary_prev_day_btn").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("daily_summary_screen").performScrollToNode(hasTestTag("daily_summary_empty_state"))
    composeRule.onNodeWithTag("daily_summary_empty_state").assertIsDisplayed()
    composeRule.onNodeWithText(stringsAr.dailySummaryNoDataTitle).assertIsDisplayed()
  }

  @Test
  fun dashboardDateBadge_rendersSearchButtonInTurkishLtr_andDailySummaryHidesFinanceInReadOnly() {
    val stringsTr = localizedStrings(AppLanguage.TR)
    var openedDate = ""

    composeRule.setContent {
      var showCoachSummary by remember { mutableStateOf(false) }
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        RingFlowTheme(darkTheme = true, blackGoldTheme = true) {
          if (!showCoachSummary) {
            ManagerDashboardScreen(
              state = buildRichState(role = UserRole.MANAGER, language = AppLanguage.TR),
              strings = stringsTr,
              onNavigate = {},
              onRenewSubscription = {},
              onOpenDailySummary = {
                openedDate = it
                showCoachSummary = true
              },
            )
          } else {
            DailySummaryScreen(
              state = buildRichState(role = UserRole.COACH, selectedDateIso = yesterdayIso, language = AppLanguage.TR),
              strings = stringsTr,
              onShiftDay = {},
              onSelectDate = {},
            )
          }
        }
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("dashboard_date_badge").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithText(stringsTr.searchShowSummaryAction).assertIsDisplayed()
    composeRule.onNodeWithTag("unified_date_picker_confirm_btn").performClick()
    composeRule.waitForIdle()

    assertEquals(todayIso, openedDate)
    composeRule.onNodeWithTag("daily_summary_screen").assertIsDisplayed()
    composeRule.onNodeWithTag("daily_summary_readonly_badge").assertIsDisplayed()
    composeRule.onNodeWithTag("daily_summary_finance_restricted_notice").assertIsDisplayed()
    assertTrue(composeRule.onAllNodesWithTag("daily_summary_finance_section").fetchSemanticsNodes().isEmpty())
  }
}
