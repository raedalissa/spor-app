package com.example

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.LayoutDirection
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.SampleAcademyData
import com.example.data.local.AcademyDatabase
import com.example.data.local.SubscriptionEntity
import com.example.data.repository.OfflineFirstAcademyRepository
import com.example.data.repository.StudentRegistrationValidationException
import com.example.domain.PasswordSecurity
import com.example.domain.RegistrationDateCalculator
import com.example.domain.RegistrationValidationError
import com.example.localization.localizedStrings
import com.example.model.AppLanguage
import com.example.model.BilingualText
import com.example.model.GuardianRelation
import com.example.model.PaymentMethod
import com.example.model.Student
import com.example.model.StudentGender
import com.example.model.StudentListItem
import com.example.model.StudentRegistrationRequest
import com.example.model.SubscriptionDuration
import com.example.model.SubscriptionStatus
import com.example.model.UserRole
import com.example.ui.screens.manager.ManagerShell
import com.example.ui.screens.manager.StudentsScreen
import com.example.ui.theme.RingFlowTheme
import com.example.ui.viewmodel.AcademyUiState
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class StudentsRedesignRobolectricTest {

  @get:Rule
  val composeRule = createComposeRule()

  private lateinit var context: Context
  private lateinit var tempDir: File
  private lateinit var db: AcademyDatabase
  private lateinit var repository: OfflineFirstAcademyRepository

  private val refTodayIso = "2026-12-04"

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    tempDir = File(context.cacheDir, "redesign_test_${System.nanoTime()}").apply { mkdirs() }
    val dbFile = File(tempDir, "redesign.db")
    db = Room.databaseBuilder(context, AcademyDatabase::class.java, dbFile.absolutePath)
      .allowMainThreadQueries()
      .build()
    repository = OfflineFirstAcademyRepository(db)
  }

  @After
  fun tearDown() {
    if (db.isOpen) db.close()
    tempDir.deleteRecursively()
  }

  private fun sampleItem(
    index: Int,
    nameAr: String = "طالب تجريبي $index",
    nameTr: String = "Deneme Ogrenci $index",
    phone: String = "0530000${index.toString().padStart(4, '0')}",
    nationalId: String = "1000000${index.toString().padStart(4, '0')}",
    status: SubscriptionStatus = SubscriptionStatus.ACTIVE,
    daysRemaining: Int = 25,
    courseIndex: Int = 0,
  ): StudentListItem {
    val studentId = "stu_item_${index.toString().padStart(3, '0')}"
    val course = SampleAcademyData.courses[courseIndex % SampleAcademyData.courses.size]
    val group = SampleAcademyData.groups.first { it.courseId == course.courseId }
    val coach = SampleAcademyData.coaches.first { it.coachId == course.coachId }
    val student =
      Student(
        studentId = studentId,
        centerId = SampleAcademyData.DEFAULT_CENTER_ID,
        userId = "usr_item_$index",
        name = BilingualText(nameAr, nameTr),
        fatherName = "والد $index",
        motherName = "والدة $index",
        birthDateIso = "2005-06-15",
        gender = if (index % 2 == 0) StudentGender.MALE else StudentGender.FEMALE,
        nationalId = nationalId,
        nationality = "SYR",
        phone = phone,
        country = "تركيا",
        city = "إسطنبول",
        district = "الفاتح",
        streetAddress = "شارع $index",
        emergencyContactName = "طوارئ $index",
        emergencyContactPhone = "05399990001",
        age = 21,
        beltOrLevel = BilingualText("الحزام الأصفر", "Sarı Kuşak"),
        primaryCoachId = coach.coachId,
        trainingStartDateIso = "2026-01-10",
        attendanceRate = 92,
      )
    val sub =
      SampleAcademyData.subscriptions.first().copy(
        subscriptionId = "sub_item_$index",
        studentId = studentId,
        courseId = course.courseId,
        daysRemaining = daysRemaining,
        status = status,
        amount = 2000,
        paidAmount = 2000,
        remainingAmount = 0,
      )
    return StudentListItem(
      student = student,
      primaryCourse = course,
      primaryGroup = group,
      primaryCoach = coach,
      primaryEnrollment =
        SampleAcademyData.enrollments.first().copy(
          enrollmentId = "enr_item_$index",
          studentId = studentId,
          courseId = course.courseId,
          groupId = group.groupId,
        ),
      latestSubscription = sub,
      accountUser = null,
    )
  }

  @Test
  fun repository_evaluatesLiveSubscriptionStatusFromEndDate_andUpdatesMemberCourseAndPassword() =
    runBlocking {
      repository.ensureSeeded()
      val reg =
        repository.registerStudent(
          StudentRegistrationRequest(
            centerId = SampleAcademyData.DEFAULT_CENTER_ID,
            fullName = "عمر الفاروق",
            fatherName = "خالد",
            motherName = "سعاد",
            birthDateIso = "2003-04-20",
            gender = StudentGender.MALE,
            nationalId = "44556677881",
            nationality = "SYR",
            photoUri = null,
            primaryPhone = "05312345678",
            secondaryPhone = "",
            email = "omar@example.com",
            country = "تركيا",
            city = "إسطنبول",
            district = "باشاك شهير",
            streetAddress = "شارع الرياضة 3",
            guardianName = "",
            guardianRelation = null,
            guardianPhone = "",
            emergencyContactName = "خالد",
            emergencyContactPhone = "05312345678",
            guardianConsentConfirmed = false,
            courseId = "crs_001",
            groupId = "grp_001",
            beltOrLevel = "مبتدئ",
            coachId = "cch_001",
            trainingStartDateIso = refTodayIso,
            priorSportsExperience = "سنتان",
            athleticGoalsNotes = "لياقة",
            temporaryPassword = "Temp@1234",
            mustChangePassword = true,
            subscriptionDuration = SubscriptionDuration.ONE_MONTH,
            subscriptionStartDateIso = refTodayIso,
            subscriptionPrice = 2000,
            paidAmount = 1000,
            currencySymbol = "₺",
            paymentMethod = PaymentMethod.CASH,
            subscriptionNotes = "",
          ),
          referenceDateIso = refTodayIso,
        ).getOrThrow()

      val liveTodayIso = RegistrationDateCalculator.todayIso()
      val cal = RegistrationDateCalculator.parseIsoCalendar(liveTodayIso)!!
      cal.add(java.util.Calendar.DAY_OF_YEAR, 3)
      val threeDaysLaterIso =
        RegistrationDateCalculator.formatIso(
          cal.get(java.util.Calendar.YEAR),
          cal.get(java.util.Calendar.MONTH) + 1,
          cal.get(java.util.Calendar.DAY_OF_MONTH),
        )

      // Seed custom endDateIso = today + 3 days -> should evaluate as EXPIRING_SOON with 3 daysRemaining
      val existingSub =
        db.operationsDao().observeSubscriptions(SampleAcademyData.DEFAULT_CENTER_ID).first()
          .first { it.studentId == reg.studentId }
      db.operationsDao().upsertSubscription(
        existingSub.copy(
          startDateIso = "2026-11-01",
          endDateIso = threeDaysLaterIso,
          daysRemaining = 30,
          status = SubscriptionStatus.ACTIVE,
        ),
      )

      val snapExpiring =
        repository.observeCenterSnapshot(
          centerId = SampleAcademyData.DEFAULT_CENTER_ID,
          todayIso = liveTodayIso,
          activeStudentId = reg.studentId,
        ).first()
      val expiringItem = snapExpiring.students.first { it.id == reg.studentId }
      assertEquals(3, expiringItem.daysRemaining)
      assertEquals(SubscriptionStatus.EXPIRING_SOON, expiringItem.subscriptionStatus)

      // Update course+group (crs_002 + grp_002) and optional password, verify rejected mismatched group
      val managerActor = com.example.model.SessionActor("usr_mgr_test", com.example.model.UserRole.MANAGER, SampleAcademyData.DEFAULT_CENTER_ID, null, "المدير")
      val mismatched =
        repository.updateMemberComplete(
          actor = managerActor,
          student = expiringItem.student,
          courseId = "crs_002",
          groupId = "grp_001", // belongs to crs_001!
          newPassword = null,
          mustChangePassword = null,
        )
      assertTrue(mismatched.isFailure)
      val err = mismatched.exceptionOrNull() as StudentRegistrationValidationException
      assertTrue(RegistrationValidationError.InvalidGroupForCourse in err.errors)

      repository.updateMemberComplete(
        actor = managerActor,
        student = expiringItem.student.copy(name = BilingualText("عمر المعدل", "Omer Updated")),
        courseId = "crs_002",
        groupId = "grp_002",
        newPassword = "NewPass@2026",
        mustChangePassword = false,
      ).getOrThrow()

      val afterSnap =
        repository.observeCenterSnapshot(
          centerId = SampleAcademyData.DEFAULT_CENTER_ID,
          todayIso = refTodayIso,
          activeStudentId = reg.studentId,
        ).first()
      val updated = afterSnap.students.first { it.id == reg.studentId }
      assertEquals("عمر المعدل", updated.name.ar)
      assertEquals("crs_002", updated.primaryCourse?.courseId)
      assertEquals("grp_002", updated.primaryGroup?.groupId)
      val account = updated.accountUser!!
      assertFalse(account.mustChangePassword)
      val accountEntity = db.coreDao().getUser(SampleAcademyData.DEFAULT_CENTER_ID, account.userId)!!
      assertTrue(
        PasswordSecurity.verifyPassword(
          rawPassword = "NewPass@2026",
          saltBase64 = accountEntity.passwordSalt,
          expectedHashBase64 = accountEntity.passwordHash,
        ),
      )
      // Historical transaction snapshot untouched
      val tx = afterSnap.transactions.first { it.studentId == reg.studentId }
      assertEquals("عمر الفاروق", tx.studentNameSnapshot?.ar)
    }

  @Test
  fun studentsScreen_supportsMultiFieldSearch_functionalFilters_pagination_emptyStates_andDirectCardEdit() {
    val strings = localizedStrings(AppLanguage.AR)
    val items =
      (1..14).map { idx ->
        val status =
          when {
            idx <= 9 -> SubscriptionStatus.ACTIVE
            idx <= 12 -> SubscriptionStatus.EXPIRING_SOON
            else -> SubscriptionStatus.EXPIRED
          }
        val days =
          when (status) {
            SubscriptionStatus.ACTIVE -> 25
            SubscriptionStatus.EXPIRING_SOON -> 3
            SubscriptionStatus.EXPIRED,
            SubscriptionStatus.FROZEN,
            SubscriptionStatus.SUSPENDED -> 0
          }
        sampleItem(
          index = idx,
          nameAr = if (idx == 1) "طارق المنصور" else "طالب أكاديمية رقم $idx",
          phone = if (idx == 1) "05551234567" else "053100000${idx.toString().padStart(2, '0')}",
          nationalId = if (idx == 1) "91827364555" else "200000000${idx.toString().padStart(2, '0')}",
          status = status,
          daysRemaining = days,
          courseIndex = if (idx == 2) 1 else 0,
        )
      }

    var studentsState by mutableStateOf(items)
    val initialState =
      AcademyUiState(
        language = AppLanguage.AR,
        currentRole = UserRole.MANAGER,
        students = items,
        courses =
          SampleAcademyData.courses.map { c ->
            com.example.model.CourseListItem(
              course = c,
              coach = SampleAcademyData.coaches.first { it.coachId == c.coachId },
              activeEnrolledCount = 5,
            )
          },
        groups = SampleAcademyData.groups,
        coaches = SampleAcademyData.coaches,
      )

    composeRule.setContent {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        RingFlowTheme {
          StudentsScreen(
            state = initialState.copy(students = studentsState),
            strings = strings,
            onRegisterStudent = {},
            onCheckNationalId = { _, _ -> false },
            onClearRegistrationFeedback = {},
            onUpdateFullStudent = { Result.success(Unit) },
            onSaveEditedMember = { updated, _, _, _, _ ->
              studentsState =
                studentsState.map {
                  if (it.id == updated.studentId) it.copy(student = updated) else it
                }
              Result.success(Unit)
            },
            onRenewSubscription = {},
          )
        }
      }
    }

    composeRule.waitForIdle()
    // 1. Pagination: initially shows 10 / 14 and "عرض المزيد" button
    composeRule.onNodeWithTag("students_pagination_count", useUnmergedTree = true).assertTextContains("10 / 14")
    composeRule.onAllNodesWithTag("student_card_stu_item_001").assertCountEquals(1)
    composeRule.onAllNodesWithTag("student_card_stu_item_014").assertCountEquals(0)

    composeRule.onNodeWithTag("students_lazy_list")
      .performScrollToNode(hasTestTag("load_more_students_button"))
    composeRule.onNodeWithTag("load_more_students_button").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("students_pagination_count", useUnmergedTree = true).assertTextContains("14 / 14")

    // 2. Functional filter chips show live counts & filter cards accurately
    composeRule.onNodeWithTag("filter_chip_ALL").assertTextContains("(14)", substring = true)
    composeRule.onNodeWithTag("filter_chip_EXPIRED").performScrollTo().assertTextContains("(2)", substring = true)
    composeRule.onNodeWithTag("filter_chip_EXPIRED").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("students_pagination_count", useUnmergedTree = true).assertTextContains("2 / 2")
    composeRule.onAllNodesWithTag("student_card_stu_item_013").assertCountEquals(1)
    composeRule.onAllNodesWithTag("student_card_stu_item_001").assertCountEquals(0)

    composeRule.onNodeWithTag("filter_chip_ALL").performScrollTo().performClick()
    composeRule.waitForIdle()

    // 3. Multi-field search by phone & national ID & clear button
    composeRule.onNodeWithTag("students_search_input").performTextInput("05551234567")
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("students_pagination_count", useUnmergedTree = true).assertTextContains("1 / 1")
    composeRule.onNodeWithTag("student_card_stu_item_001").assertIsDisplayed()

    composeRule.onNodeWithTag("students_search_clear").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("students_search_input").performTextInput("91827364555")
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("student_card_stu_item_001").assertIsDisplayed()

    // 4. Non-matching query displays empty-search state with Reset Filters button
    composeRule.onNodeWithTag("students_search_input").performTextClearance()
    composeRule.onNodeWithTag("students_search_input").performTextInput("ZZZ_NONEXISTENT_999")
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("students_empty_search").assertIsDisplayed()
    composeRule.onNodeWithTag("reset_students_filters_button").performClick()
    composeRule.waitForIdle()

    // 5. Direct card edit opens unified 5-section form modal & saves changes
    composeRule.onNodeWithTag("student_card_edit_stu_item_001").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("member_form_progress_badge").assertIsDisplayed()
    composeRule.onNodeWithTag("edit_student_name_input").performScrollTo().performTextClearance()
    composeRule.onNodeWithTag("edit_student_name_input").performTextInput("طارق المنصور المحدث")
    composeRule.onNodeWithTag("edit_student_save_button").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithText("طارق المنصور المحدث").assertIsDisplayed()

    // 6. When academy has 0 students, shows distinct empty-academy state
    studentsState = emptyList()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("students_empty_academy").assertIsDisplayed()
  }

  @Test
  fun coachRole_hidesFinanceReportsAndStudentAddEditActions() {
    val strings = localizedStrings(AppLanguage.AR)
    val coachState =
      AcademyUiState(
        language = AppLanguage.AR,
        currentRole = UserRole.COACH,
        managerDestination = com.example.model.ManagerDestination.STUDENTS,
        students = listOf(sampleItem(1)),
      )

    composeRule.setContent {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        RingFlowTheme {
          ManagerShell(
            state = coachState,
            strings = strings,
            onSelectDestination = {},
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
          )
        }
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("shell_role_badge").assertTextContains(strings.coachRoleBadge)
    composeRule.onAllNodesWithTag("bottom_nav_FINANCE").assertCountEquals(0)
    composeRule.onAllNodesWithTag("add_student_fab").assertCountEquals(0)
    composeRule.onAllNodesWithTag("student_card_edit_stu_item_001").assertCountEquals(0)
  }
}
