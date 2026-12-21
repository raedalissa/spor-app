package com.example

import android.content.Context
import android.os.Looper
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.LayoutDirection
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.SampleAcademyData
import com.example.data.local.AcademyDatabase
import com.example.data.local.AcademyEntity
import com.example.data.preferences.AppPreferencesRepository
import com.example.data.repository.LocalCoachRepository
import com.example.data.repository.LocalSessionAuthRepository
import com.example.data.repository.OfflineFirstAcademyRepository
import com.example.data.repository.UnconfiguredCloudSyncGateway
import com.example.domain.EnrollmentRequestErrorCode
import com.example.domain.EnrollmentRequestException
import com.example.localization.localizedStrings
import com.example.model.AppLanguage
import com.example.model.AttendanceErrorCode
import com.example.model.AttendanceOperationException
import com.example.model.AttendanceStatus
import com.example.model.BilingualText
import com.example.model.CoachDestination
import com.example.model.CourseDiscipline
import com.example.model.CourseStatus
import com.example.model.EnrollmentRequestStatus
import com.example.model.EnrollmentStatus
import com.example.model.LogoPreset
import com.example.model.NotificationSection
import com.example.model.TransactionType
import com.example.model.UserRole
import com.example.ui.screens.coach.CoachShell
import com.example.ui.screens.manager.ManagerEnrollmentRequestsScreen
import com.example.ui.screens.student.StudentDiscoverCoursesScreen
import com.example.ui.screens.student.StudentMyRequestsScreen
import com.example.ui.theme.RingFlowTheme
import com.example.ui.viewmodel.AcademyUiState
import com.example.ui.viewmodel.AcademyViewModel
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class EnrollmentRequestsAndRolesRobolectricTest {

  @get:Rule val composeRule = createComposeRule()

  private lateinit var context: Context
  private lateinit var tempDir: File
  private lateinit var dbFile: File
  private lateinit var prefsFile: File
  private lateinit var db: AcademyDatabase
  private lateinit var academyRepo: OfflineFirstAcademyRepository
  private lateinit var coachRepo: LocalCoachRepository
  private lateinit var prefsRepo: AppPreferencesRepository
  private lateinit var authRepo: LocalSessionAuthRepository
  private lateinit var prefsScope: CoroutineScope

  private val centerId = SampleAcademyData.DEFAULT_CENTER_ID

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    tempDir = File(context.cacheDir, "enroll_roles_test_${System.nanoTime()}").apply { mkdirs() }
    dbFile = File(tempDir, "enroll_roles.db")
    prefsFile = File(tempDir, "enroll_prefs.preferences_pb")
    db =
      Room.databaseBuilder(context, AcademyDatabase::class.java, dbFile.absolutePath)
        .addMigrations(
          AcademyDatabase.MIGRATION_1_2,
          AcademyDatabase.MIGRATION_2_3,
          AcademyDatabase.MIGRATION_3_4,
          AcademyDatabase.MIGRATION_4_5,
          AcademyDatabase.MIGRATION_5_6,
          AcademyDatabase.MIGRATION_6_7,
          AcademyDatabase.MIGRATION_7_8,
          AcademyDatabase.MIGRATION_8_9,
        )
        .allowMainThreadQueries()
        .build()
    academyRepo = OfflineFirstAcademyRepository(db)
    coachRepo = LocalCoachRepository(db)
    prefsScope = CoroutineScope(Dispatchers.IO + Job())
    prefsRepo =
      AppPreferencesRepository(
        PreferenceDataStoreFactory.create(scope = prefsScope, produceFile = { prefsFile }),
      )
    authRepo =
      LocalSessionAuthRepository(
        coreDao = db.coreDao(),
        academyRepository = academyRepo,
        preferencesRepository = prefsRepo,
        cloudSyncGateway = UnconfiguredCloudSyncGateway(),
        coachDao = db.coachDao(),
      )
  }

  @After
  fun tearDown() {
    prefsScope.cancel()
    if (db.isOpen) db.close()
    tempDir.deleteRecursively()
  }

  private fun enrollmentErrOf(res: Result<*>): EnrollmentRequestErrorCode? =
    (res.exceptionOrNull() as? EnrollmentRequestException)?.code

  // Scenarios 17, 18, 19, 20: Student discoverableCourses isolation, submit request without financial creation, duplicate & full-group checks
  @Test
  fun studentDiscoverableCourses_andEnrollmentSubmissionGuards(): Unit = runBlocking {
    academyRepo.ensureSeeded()

    // Add a published ACTIVE course, a PAUSED course, an unpublished course, and another center's course
    val publishedCourse =
      academyRepo.saveCourseFull(
        centerId = centerId,
        title = BilingualText("كورس متاح للطلاب", "Öğrencilere Açık Kurs"),
        discipline = CourseDiscipline.BOXING,
        coachId = "cch_001",
        level = BilingualText("مبتدئ", "Başlangıç"),
        scheduleSummary = BilingualText("17:00", "17:00"),
        capacity = 10,
        monthlyPrice = 1900,
        isPublishedForEnrollment = true,
        allowWaitlist = false,
      ).getOrThrow()

    val pausedCourse =
      academyRepo.saveCourseFull(
        centerId = centerId,
        title = BilingualText("كورس متوقف", "Duraklatılmış Kurs"),
        discipline = CourseDiscipline.BOXING,
        coachId = "cch_001",
        level = BilingualText("مبتدئ", "Başlangıç"),
        scheduleSummary = BilingualText("16:00", "16:00"),
        capacity = 10,
        monthlyPrice = 1500,
        status = CourseStatus.PAUSED,
        isPublishedForEnrollment = true,
      ).getOrThrow()

    val unpublishedCourse =
      academyRepo.saveCourseFull(
        centerId = centerId,
        title = BilingualText("كورس مخفي", "Gizli Kurs"),
        discipline = CourseDiscipline.KIDS,
        coachId = "cch_001",
        level = BilingualText("خاص", "Özel"),
        scheduleSummary = BilingualText("15:00", "15:00"),
        capacity = 8,
        monthlyPrice = 1400,
        status = CourseStatus.ACTIVE,
        isPublishedForEnrollment = false,
      ).getOrThrow()

    db.coreDao().upsertAcademy(
      AcademyEntity(
        centerId = "ctr_other",
        nameAr = "أكاديمية أخرى",
        nameTr = "Diğer Akademi",
        taglineAr = "شعار",
        taglineTr = "Slogan",
        cityAr = "إزمير",
        cityTr = "İzmir",
        phone = "05351110000",
        currencySymbol = "₺",
        logoPreset = LogoPreset.BOXING_SHIELD,
        customLogoUri = null,
      ),
    )
    academyRepo.saveCourseFull(
      centerId = "ctr_other",
      title = BilingualText("كورس مركز آخر", "Diğer Merkez Kursu"),
      discipline = CourseDiscipline.BOXING,
      coachId = null,
      level = BilingualText("عام", "Genel"),
      scheduleSummary = BilingualText("18:00", "18:00"),
      capacity = 15,
      monthlyPrice = 2000,
      isPublishedForEnrollment = true,
    ).getOrThrow()

    val studentSnap =
      academyRepo.observeCenterSnapshot(
        centerId = centerId,
        activeStudentId = "stu_001",
        restrictToStudentId = "stu_001",
      ).first()

    val discoverIds = studentSnap.discoverableCourses.map { it.id }.toSet()
    assertTrue(publishedCourse.courseId in discoverIds)
    assertFalse(pausedCourse.courseId in discoverIds)
    assertFalse(unpublishedCourse.courseId in discoverIds)
    assertTrue(studentSnap.discoverableCourses.all { it.course.centerId == centerId })
    assertTrue(studentSnap.transactions.all { it.studentId == "stu_001" }) // Other students' & academy expenses isolated from students
    assertEquals(1, studentSnap.students.size)

    // Scenario 19a: Student already enrolled in crs_001 -> ALREADY_ENROLLED
    val alreadyEnrolledRes =
      academyRepo.submitEnrollmentRequest(centerId, "stu_001", "crs_001")
    assertEquals(EnrollmentRequestErrorCode.ALREADY_ENROLLED, enrollmentErrOf(alreadyEnrolledRes))

    // Scenario 18: Submit request creates PENDING request + notification, ZERO enrollments/subscriptions/income tx
    val enrCountBefore = db.operationsDao().observeEnrollments(centerId).first().size
    val subCountBefore = db.operationsDao().getAllSubscriptionsForCenter(centerId).size
    val txCountBefore = db.operationsDao().getAllTransactionsForCenter(centerId).size

    val submitRes =
      academyRepo.submitEnrollmentRequest(
        centerId = centerId,
        studentId = "stu_001",
        courseId = publishedCourse.courseId,
        studentNote = "أرغب بالالتحاق هذا الأسبوع",
      )
    assertTrue(submitRes.isSuccess)
    val req = submitRes.getOrThrow()
    assertEquals(EnrollmentRequestStatus.PENDING, req.status)
    assertEquals(enrCountBefore, db.operationsDao().observeEnrollments(centerId).first().size)
    assertEquals(subCountBefore, db.operationsDao().getAllSubscriptionsForCenter(centerId).size)
    assertEquals(txCountBefore, db.operationsDao().getAllTransactionsForCenter(centerId).size)

    // Scenario 19b: Duplicate open request for same course blocked
    val dupReqRes =
      academyRepo.submitEnrollmentRequest(centerId, "stu_001", publishedCourse.courseId)
    assertEquals(EnrollmentRequestErrorCode.DUPLICATE_PENDING_REQUEST, enrollmentErrOf(dupReqRes))

    // Scenario 20: Full course without allowWaitlist -> GROUP_FULL
    val fullCourseNoWaitlist =
      academyRepo.saveCourseFull(
        centerId = centerId,
        title = BilingualText("كورس ممتلئ", "Dolu Kurs"),
        discipline = CourseDiscipline.CONDITIONING,
        coachId = "cch_001",
        level = BilingualText("عام", "Genel"),
        scheduleSummary = BilingualText("12:00", "12:00"),
        capacity = 1,
        monthlyPrice = 1700,
        isPublishedForEnrollment = true,
        allowWaitlist = false,
      ).getOrThrow()
    val fullGroup = db.coreDao().getGroupsForCourse(centerId, fullCourseNoWaitlist.courseId).first()
    // Fill capacity with stu_002
    assertTrue(
      academyRepo.enrollStudentInAdditionalCourse(
        centerId = centerId,
        studentId = "stu_002",
        courseId = fullCourseNoWaitlist.courseId,
        groupId = fullGroup.groupId,
        durationMonths = 1,
        customPrice = 1700,
        paidNow = 0,
        paymentMethod = com.example.model.PaymentMethod.CASH,
      ).isSuccess,
    )
    val fullSubmit =
      academyRepo.submitEnrollmentRequest(
        centerId = centerId,
        studentId = "stu_001",
        courseId = fullCourseNoWaitlist.courseId,
        groupId = fullGroup.groupId,
      )
    assertEquals(EnrollmentRequestErrorCode.GROUP_FULL, enrollmentErrOf(fullSubmit))
  }

  // Scenarios 21, 22, 23, 24, 25, 26: Approve (atomic & idempotent, paid=0, remaining=amount, 0 income tx), Reject, Waitlist, Cancel, Notifications
  @Test
  fun managerEnrollmentApprovalLifecycle_rejectWaitlistCancel_andSectionNotifications(): Unit = runBlocking {
    academyRepo.ensureSeeded()

    val course =
      academyRepo.saveCourseFull(
        centerId = centerId,
        title = BilingualText("الملاكمة الأولمبية", "Olimpik Boks"),
        discipline = CourseDiscipline.BOXING,
        coachId = "cch_001",
        level = BilingualText("متوسط", "Orta"),
        scheduleSummary = BilingualText("20:00", "20:00"),
        capacity = 12,
        monthlyPrice = 2750,
        durationMonths = 2,
        isPublishedForEnrollment = true,
        allowWaitlist = true,
      ).getOrThrow()

    // Student submits request for course -> Manager gets 1 unread notification in ENROLLMENT_REQUESTS
    val req1 =
      academyRepo.submitEnrollmentRequest(centerId, "stu_001", course.courseId, studentNote = "طلب أول").getOrThrow()
    val mgrSnapBefore = academyRepo.observeCenterSnapshot(centerId, "").first()
    assertEquals(1, mgrSnapBefore.sectionNotifications.count { it.recipientRole == UserRole.MANAGER && !it.isRead })

    val txCountBefore = db.operationsDao().getAllTransactionsForCenter(centerId).size
    // Scenario 21: Approve atomically creates 1 ACTIVE Enrollment + 1 ACTIVE Subscription (paid=0, remaining=2750) + ZERO income tx
    val approved =
      academyRepo.approveEnrollmentRequest(
        centerId = centerId,
        requestId = req1.requestId,
        adminNote = "مقبول",
        performedBy = "mgr_001",
        canManage = true,
      ).getOrThrow()
    assertEquals(EnrollmentRequestStatus.APPROVED, approved.status)
    assertNotNull(approved.resultingEnrollmentId)
    assertNotNull(approved.resultingSubscriptionId)
    assertEquals(txCountBefore, db.operationsDao().getAllTransactionsForCenter(centerId).size)

    val createdEnrollment = db.operationsDao().getEnrollmentForStudentAndCourse(centerId, "stu_001", course.courseId)!!
    assertEquals(approved.resultingEnrollmentId, createdEnrollment.enrollmentId)
    assertEquals(EnrollmentStatus.ACTIVE, createdEnrollment.status)

    val createdSub = db.operationsDao().getSubscriptionById(centerId, approved.resultingSubscriptionId!!)!!
    assertEquals(2750, createdSub.amount)
    assertEquals(0, createdSub.paidAmount)
    assertEquals(2750, createdSub.remainingAmount)
    assertEquals(createdEnrollment.enrollmentId, createdSub.enrollmentId)

    // Scenario 22: Idempotency - second approval fails cleanly
    val secondApprove =
      academyRepo.approveEnrollmentRequest(centerId, req1.requestId, performedBy = "mgr_001", canManage = true)
    assertEquals(EnrollmentRequestErrorCode.INVALID_STATUS_TRANSITION, enrollmentErrOf(secondApprove))

    // Scenario 23: Reject requires non-blank reason, creates 0 enrollment/subscription
    val reqForReject = academyRepo.submitEnrollmentRequest(centerId, "stu_002", course.courseId).getOrThrow()
    val blankReject = academyRepo.rejectEnrollmentRequest(centerId, reqForReject.requestId, "   ", canManage = true)
    assertEquals(EnrollmentRequestErrorCode.REASON_REQUIRED, enrollmentErrOf(blankReject))

    val rejected =
      academyRepo.rejectEnrollmentRequest(
        centerId = centerId,
        requestId = reqForReject.requestId,
        rejectionReason = "عدم استيفاء الفئة العمرية",
        canManage = true,
      ).getOrThrow()
    assertEquals(EnrollmentRequestStatus.REJECTED, rejected.status)
    assertNull(db.operationsDao().getEnrollmentForStudentAndCourse(centerId, "stu_002", course.courseId))

    // Scenario 24: Waitlist -> Cancel + cross-student cancel guard (Scenario 25)
    val reqForWaitlist = academyRepo.submitEnrollmentRequest(centerId, "stu_003", course.courseId).getOrThrow()
    val waitlisted = academyRepo.waitlistEnrollmentRequest(centerId, reqForWaitlist.requestId, canManage = true).getOrThrow()
    assertEquals(EnrollmentRequestStatus.WAITLISTED, waitlisted.status)

    val unauthorizedCancel =
      academyRepo.cancelEnrollmentRequest(
        centerId = centerId,
        requestId = reqForWaitlist.requestId,
        actingStudentId = "stu_001",
        canManage = false,
      )
    assertEquals(EnrollmentRequestErrorCode.PERMISSION_DENIED, enrollmentErrOf(unauthorizedCancel))

    val studentCancelled =
      academyRepo.cancelEnrollmentRequest(
        centerId = centerId,
        requestId = reqForWaitlist.requestId,
        actingStudentId = "stu_003",
        canManage = false,
      ).getOrThrow()
    assertEquals(EnrollmentRequestStatus.CANCELLED, studentCancelled.status)

    // Scenario 26: Section-scoped unread notifications for stu_001 (approval) and manager
    val stu1Snap =
      academyRepo.observeCenterSnapshot(centerId, "stu_001", restrictToStudentId = "stu_001").first()
    assertTrue(
      stu1Snap.sectionNotifications.all {
        it.section == NotificationSection.ENROLLMENT_REQUESTS &&
          it.recipientRole == UserRole.STUDENT &&
          it.recipientEntityId == "stu_001"
      },
    )
    assertEquals(1, stu1Snap.sectionNotifications.count { !it.isRead })
    academyRepo.markAllSectionNotificationsRead(centerId, UserRole.STUDENT, "stu_001")
    val stu1AfterRead =
      academyRepo.observeCenterSnapshot(centerId, "stu_001", restrictToStudentId = "stu_001").first()
    assertEquals(0, stu1AfterRead.sectionNotifications.count { !it.isRead })
  }

  // Scenarios 27, 28, 29: Strict Coach role isolation (Repository + ViewModel + CoachShell UI) and Coach course attendance scoping
  @Test
  fun coachRole_strictIsolationAtRepositoryViewModelAndUi_andScopedAttendance(): Unit = runBlocking {
    academyRepo.ensureSeeded()

    // Create a second coach with his own course so we can verify cross-coach isolation inside same academy
    val managerActor = com.example.model.SessionActor("usr_mgr_test", UserRole.MANAGER, centerId, null, "المدير")
    val coachA =
      coachRepo.createCoach(
        actor = managerActor,
        centerId = centerId,
        name = BilingualText("مدرب أ", "Koç A"),
        username = "coach_a",
        rawPassword = "CoachPass#A1",
        specialty = CourseDiscipline.KICKBOXING,
        mustChangePassword = false,
      ).getOrThrow()
    val coachB =
      coachRepo.createCoach(
        actor = managerActor,
        centerId = centerId,
        name = BilingualText("مدرب ب", "Koç B"),
        username = "coach_b",
        rawPassword = "CoachPass#B1",
        specialty = CourseDiscipline.BOXING,
        mustChangePassword = false,
      ).getOrThrow()

    val courseA =
      academyRepo.saveCourseFull(
        centerId = centerId,
        title = BilingualText("كورس المدرب أ", "A Kurs"),
        discipline = CourseDiscipline.KICKBOXING,
        coachId = coachA.coachId,
        level = BilingualText("عام", "Genel"),
        scheduleSummary = BilingualText("18:00", "18:00"),
        capacity = 15,
        monthlyPrice = 2000,
      ).getOrThrow()
    val courseB =
      academyRepo.saveCourseFull(
        centerId = centerId,
        title = BilingualText("كورس المدرب ب", "B Kurs"),
        discipline = CourseDiscipline.BOXING,
        coachId = coachB.coachId,
        level = BilingualText("عام", "Genel"),
        scheduleSummary = BilingualText("19:00", "19:00"),
        capacity = 15,
        monthlyPrice = 2100,
      ).getOrThrow()

    val groupA = db.coreDao().getGroupsForCourse(centerId, courseA.courseId).first()
    val groupB = db.coreDao().getGroupsForCourse(centerId, courseB.courseId).first()
    val sesA = db.operationsDao().getSessionsForCourse(centerId, courseA.courseId).first()
    val sesB = db.operationsDao().getSessionsForCourse(centerId, courseB.courseId).first()

    // Enroll stu_001 into courseA and stu_002 into courseB
    academyRepo.enrollStudentInAdditionalCourse(
      centerId, "stu_001", courseA.courseId, groupA.groupId, 1, 2000, 0, com.example.model.PaymentMethod.CASH,
    ).getOrThrow()
    academyRepo.enrollStudentInAdditionalCourse(
      centerId, "stu_002", courseB.courseId, groupB.groupId, 1, 2100, 0, com.example.model.PaymentMethod.CASH,
    ).getOrThrow()

    // Insert course attendance rows for both courses using DEFAULT_TODAY_ISO matching observeCenterSnapshot default
    val todayIso = SampleAcademyData.DEFAULT_TODAY_ISO
    db.operationsDao().upsertAttendanceRecords(
      listOf(
        com.example.data.local.AttendanceRecordEntity(
          recordId = "rec_coach_a",
          centerId = centerId,
          studentId = "stu_001",
          courseId = courseA.courseId,
          sessionId = sesA.sessionId,
          dateIso = todayIso,
          status = AttendanceStatus.PRESENT,
          checkInTime = "18:00",
          checkOutTime = null,
          studentNameSnapshotAr = "طارق",
          studentNameSnapshotTr = "Tarık",
          courseTitleSnapshotAr = courseA.title.ar,
          courseTitleSnapshotTr = courseA.title.tr,
          recordedAtEpochMs = System.currentTimeMillis(),
        ),
        com.example.data.local.AttendanceRecordEntity(
          recordId = "rec_coach_b",
          centerId = centerId,
          studentId = "stu_002",
          courseId = courseB.courseId,
          sessionId = sesB.sessionId,
          dateIso = todayIso,
          status = AttendanceStatus.PRESENT,
          checkInTime = "19:00",
          checkOutTime = null,
          studentNameSnapshotAr = "سليم",
          studentNameSnapshotTr = "Selim",
          courseTitleSnapshotAr = courseB.title.ar,
          courseTitleSnapshotTr = courseB.title.tr,
          recordedAtEpochMs = System.currentTimeMillis(),
        ),
      ),
    )
    val allAtt = db.operationsDao().getAllAttendanceForCenter(centerId)
    val recA = allAtt.first { it.recordId == "rec_coach_a" }
    val recB = allAtt.first { it.recordId == "rec_coach_b" }

    // Repository isolation check for coachA
    val coachASnap =
      academyRepo.observeCenterSnapshot(
        centerId = centerId,
        activeStudentId = "",
        restrictToCoachId = coachA.coachId,
      ).first()
    assertEquals(listOf(courseA.courseId), coachASnap.courses.map { it.id })
    assertTrue(coachASnap.students.all { it.id == "stu_001" })
    assertTrue(coachASnap.attendance.all { it.courseId == courseA.courseId })
    // Sensitive PII & all Finance / Requests / Gate QR stripped at repository level
    val scopedStudent = coachASnap.students.single().student
    assertNull(scopedStudent.nationalId)
    assertEquals("", scopedStudent.motherName)
    assertEquals("", scopedStudent.streetAddress)
    assertTrue(coachASnap.subscriptions.isEmpty())
    assertTrue(coachASnap.transactions.isEmpty())
    assertTrue(coachASnap.renewals.isEmpty())
    assertTrue(coachASnap.auditLogs.isEmpty())
    assertTrue(coachASnap.enrollmentRequests.isEmpty())
    assertTrue(coachASnap.academyAttendanceLogs.isEmpty())
    assertNull(coachASnap.academyQrPair)
    assertTrue(coachASnap.qrTokens.isEmpty())

    // Login as coachA into real AcademyViewModel without deadlocking Main Looper
    assertTrue(authRepo.login(centerId, UserRole.COACH, "coach_a", "CoachPass#A1").isSuccess)
    val vm = AcademyViewModel(academyRepo, authRepo)
    val collectJob = launch(Dispatchers.Default) { vm.uiState.collect {} }
    val vmState =
      try {
        val dl = System.currentTimeMillis() + 5_000L
        while (System.currentTimeMillis() < dl) {
          shadowOf(Looper.getMainLooper()).idle()
          val cur = vm.uiState.value
          if (cur.isLoggedIn && cur.currentRole == UserRole.COACH && cur.attendance.isNotEmpty()) break
          delay(25L)
        }
        val stateNow = vm.uiState.value
        assertTrue(stateNow.isLoggedIn)
        assertEquals(UserRole.COACH, stateNow.currentRole)
        assertFalse(stateNow.permissions.canManageFinance)
        assertFalse(stateNow.permissions.canManageAcademySettings)
        assertFalse(stateNow.permissions.canManageCoaches)
        assertFalse(stateNow.permissions.canManageEnrollmentRequests)
        assertTrue(stateNow.permissions.canRecordAttendance)

        // ViewModel blocks coach from manager actions
        val saveCourseAttempt =
          vm.saveCourseFull(
            title = BilingualText("محاولة", "Deneme"),
            discipline = CourseDiscipline.BOXING,
            coachId = coachA.coachId,
            level = BilingualText("عام", "Genel"),
            scheduleSummary = BilingualText("10:00", "10:00"),
            capacity = 10,
            monthlyPrice = 1000,
          )
        assertTrue(saveCourseAttempt.isFailure)

        // Scenario 29: Coach can correct attendance on OWN course record, blocked on coach B's record
        val ownAttRes = vm.correctCourseAttendance(recA.recordId, AttendanceStatus.LATE, "18:10", "تأخير")
        assertTrue(ownAttRes.isSuccess)
        val otherAttRes = vm.correctCourseAttendance(recB.recordId, AttendanceStatus.ABSENT, "19:00", "محاولة")
        assertEquals(
          AttendanceErrorCode.PERMISSION_DENIED,
          (otherAttRes.exceptionOrNull() as? AttendanceOperationException)?.code,
        )
        vm.uiState.value
      } finally {
        collectJob.cancel()
      }

    // Scenario 28: CoachShell Compose UI renders only coach tabs & never Finance/Settings/Requests
    val stringsAr = localizedStrings(AppLanguage.AR)
    var currentDest by mutableStateOf(CoachDestination.DASHBOARD)
    composeRule.setContent {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        RingFlowTheme {
          CoachShell(
            state = vmState.copy(coachDestination = currentDest),
            strings = stringsAr,
            onSelectDestination = { currentDest = it },
            onToggleLanguage = {},
            onSelectLanguage = {},
            onSelectTheme = {},
            onLogout = {},
            onSelectScheduleDay = {},
            onUpdateAttendanceStatus = { _, _ -> },
            onMarkAllPresent = {},
          )
        }
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("coach_shell_root").assertIsDisplayed()
    composeRule.onNodeWithTag("coach_tab_COURSES").assertIsDisplayed()
    composeRule.onNodeWithTag("coach_tab_STUDENTS").assertIsDisplayed()
    composeRule.onNodeWithTag("coach_tab_ATTENDANCE").assertIsDisplayed()
    // Ensure restricted manager destinations do not exist
    assertTrue(composeRule.onAllNodesWithText(stringsAr.navFinance).fetchSemanticsNodes().isEmpty())
    assertTrue(composeRule.onAllNodesWithText(stringsAr.navSettings).fetchSemanticsNodes().isEmpty())
    assertTrue(composeRule.onAllNodesWithText(stringsAr.navEnrollmentRequests).fetchSemanticsNodes().isEmpty())
  }

  // Scenario 30: Compose UI end-to-end flow for StudentDiscoverCoursesScreen -> ManagerEnrollmentRequestsScreen -> StudentMyRequestsScreen "عرض الاشتراك"
  @Test
  fun composeUi_studentDiscover_managerRequests_andApprovedSubscriptionDialog_arAndTr(): Unit = runBlocking {
    academyRepo.ensureSeeded()
    val publishedCourse =
      academyRepo.saveCourseFull(
        centerId = centerId,
        title = BilingualText("كيك بوكسينغ المسائي", "Akşam Kickboks"),
        discipline = CourseDiscipline.KICKBOXING,
        coachId = "cch_001",
        level = BilingualText("مبتدئ", "Başlangıç"),
        scheduleSummary = BilingualText("19:00", "19:00"),
        capacity = 20,
        monthlyPrice = 2300,
        isPublishedForEnrollment = true,
      ).getOrThrow()

    var screenMode by mutableStateOf("DISCOVER")
    var lang by mutableStateOf(AppLanguage.AR)
    val stuSnap0 = academyRepo.observeCenterSnapshot(centerId, "stu_001", restrictToStudentId = "stu_001").first()
    var studentState by mutableStateOf(
      AcademyUiState(
        activeCenterId = centerId,
        activeUserId = SampleAcademyData.DEFAULT_STUDENT_USER_ID,
        currentRole = UserRole.STUDENT,
        language = AppLanguage.AR,
        profile = stuSnap0.profile,
        students = stuSnap0.students,
        courses = stuSnap0.courses,
        discoverableCourses = stuSnap0.discoverableCourses,
        discoverableGroups = stuSnap0.discoverableGroups,
        discoverableCoaches = stuSnap0.discoverableCoaches,
        enrollments = stuSnap0.enrollments,
        subscriptions = stuSnap0.subscriptions,
        enrollmentRequests = stuSnap0.enrollmentRequests,
        sectionNotifications = stuSnap0.sectionNotifications,
      ),
    )
    var managerState by mutableStateOf(
      AcademyUiState(
        activeCenterId = centerId,
        currentRole = UserRole.MANAGER,
        language = AppLanguage.AR,
        profile = stuSnap0.profile,
      ),
    )

    composeRule.setContent {
      val strings = localizedStrings(lang)
      val dir = if (lang == AppLanguage.AR) LayoutDirection.Rtl else LayoutDirection.Ltr
      CompositionLocalProvider(LocalLayoutDirection provides dir) {
        RingFlowTheme {
          when (screenMode) {
            "DISCOVER" ->
              StudentDiscoverCoursesScreen(
                state = studentState.copy(language = lang),
                strings = strings,
                onSubmitEnrollmentRequest = { cid, gid, note ->
                  academyRepo.submitEnrollmentRequest(centerId, "stu_001", cid, gid, note)
                },
                onNavigateMyRequests = { screenMode = "MY_REQUESTS" },
              )
            "MANAGER" ->
              ManagerEnrollmentRequestsScreen(
                state = managerState.copy(language = lang),
                strings = strings,
                onApproveRequest = { rid, gid, note ->
                  academyRepo.approveEnrollmentRequest(centerId, rid, gid, note, "mgr_001", true)
                },
                onRejectRequest = { rid, rsn, note ->
                  academyRepo.rejectEnrollmentRequest(centerId, rid, rsn, note, "mgr_001", true)
                },
                onWaitlistRequest = { rid, note ->
                  academyRepo.waitlistEnrollmentRequest(centerId, rid, note, "mgr_001", true)
                },
                onCancelRequest = { rid, rsn ->
                  academyRepo.cancelEnrollmentRequest(centerId, rid, null, true, rsn, "mgr_001")
                },
                onMarkNotificationRead = {},
                onMarkAllNotificationsRead = {},
              )
            else ->
              StudentMyRequestsScreen(
                state = studentState.copy(language = lang),
                strings = strings,
                onCancelRequest = { rid, rsn ->
                  academyRepo.cancelEnrollmentRequest(centerId, rid, "stu_001", false, rsn, "stu_001")
                },
                onMarkNotificationRead = {},
                onMarkAllNotificationsRead = {},
              )
          }
        }
      }
    }

    composeRule.waitForIdle()
    composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("discover_course_card_${publishedCourse.courseId}"))
    composeRule.onNodeWithTag("apply_course_btn_${publishedCourse.courseId}").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("student_request_note_input").performTextInput("سأسجل الشهر القادم")
    composeRule.onNodeWithTag("confirm_submit_request_btn").performClick()

    val dlSubmit = System.currentTimeMillis() + 5_000L
    while (System.currentTimeMillis() < dlSubmit) {
      shadowOf(Looper.getMainLooper()).idle()
      composeRule.waitForIdle()
      if (db.courseEnrollmentDao().observeRequestsByCenter(centerId).first().any { it.courseId == publishedCourse.courseId }) break
      delay(25L)
    }

    // Reload manager snapshot & approve request via ManagerEnrollmentRequestsScreen
    val mgrSnap = academyRepo.observeCenterSnapshot(centerId, "").first()
    val submittedReq = mgrSnap.enrollmentRequests.first { it.request.courseId == publishedCourse.courseId }
    managerState =
      managerState.copy(
        enrollmentRequests = mgrSnap.enrollmentRequests,
        sectionNotifications = mgrSnap.sectionNotifications.filter { it.recipientRole == UserRole.MANAGER },
      )
    screenMode = "MANAGER"
    composeRule.waitForIdle()
    composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("manager_request_card_${submittedReq.request.requestId}"))
    composeRule.onNodeWithTag("approve_request_${submittedReq.request.requestId}").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("confirm_approve_request_btn").performClick()

    val dlApprove = System.currentTimeMillis() + 5_000L
    while (System.currentTimeMillis() < dlApprove) {
      shadowOf(Looper.getMainLooper()).idle()
      composeRule.waitForIdle()
      val updated = db.courseEnrollmentDao().getRequestById(centerId, submittedReq.request.requestId)
      if (updated?.status == EnrollmentRequestStatus.APPROVED) break
      delay(25L)
    }

    // Reload student snapshot & open "عرض الاشتراك" in StudentMyRequestsScreen
    val stuSnapAfter = academyRepo.observeCenterSnapshot(centerId, "stu_001", restrictToStudentId = "stu_001").first()
    studentState =
      studentState.copy(
        courses = stuSnapAfter.courses,
        discoverableCourses = stuSnapAfter.discoverableCourses,
        discoverableGroups = stuSnapAfter.discoverableGroups,
        enrollments = stuSnapAfter.enrollments,
        subscriptions = stuSnapAfter.subscriptions,
        enrollmentRequests = stuSnapAfter.enrollmentRequests,
        sectionNotifications = stuSnapAfter.sectionNotifications,
      )
    screenMode = "MY_REQUESTS"
    composeRule.waitForIdle()
    composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("student_request_card_${submittedReq.request.requestId}"))
    composeRule.onNodeWithTag("view_subscription_btn_${submittedReq.request.requestId}").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("close_approved_sub_dialog_btn").assertIsDisplayed()

    // Verify Turkish LTR localization switches cleanly
    lang = AppLanguage.TR
    composeRule.waitForIdle()
    composeRule.onNodeWithText(localizedStrings(AppLanguage.TR).subscriptionDetailTitle).assertIsDisplayed()
  }
}
