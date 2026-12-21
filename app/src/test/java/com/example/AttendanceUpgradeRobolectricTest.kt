package com.example

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AcademyDatabase
import com.example.data.local.AcademyEntity
import com.example.data.local.CoachEntity
import com.example.data.local.CourseEntity
import com.example.data.local.EnrollmentEntity
import com.example.data.local.ScheduleSessionEntity
import com.example.data.local.StudentEntity
import com.example.data.local.SubscriptionEntity
import com.example.data.local.TrainingGroupEntity
import com.example.data.repository.AttendanceOperations
import com.example.data.repository.InMemoryQrPosterStorage
import com.example.domain.AttendanceTimeRules
import com.example.domain.QrTokenCodec
import com.example.localization.localizedStrings
import com.example.model.AcademyAttendanceLog
import com.example.model.AppLanguage
import com.example.model.AttendanceAuditLog
import com.example.model.AttendanceErrorCode
import com.example.model.AttendanceOperationException
import com.example.model.AttendanceRecord
import com.example.model.AttendanceSettings
import com.example.model.AttendanceStatus
import com.example.model.BilingualText
import com.example.model.CourseDiscipline
import com.example.model.EnrollmentStatus
import com.example.model.GeneralAttendanceStatus
import com.example.model.LogoPreset
import com.example.model.PaymentMethod
import com.example.model.Student
import com.example.model.StudentGender
import com.example.model.StudentListItem
import com.example.model.StudentNote
import com.example.model.StudentNoteAuditLog
import com.example.model.Subscription
import com.example.model.SubscriptionStatus
import com.example.ui.components.AttendancePdfReportGenerator
import com.example.ui.components.AttendanceReportPeriod
import java.util.Calendar
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AttendanceUpgradeRobolectricTest {

  private lateinit var db: AcademyDatabase
  private lateinit var ops: AttendanceOperations

  @Before
  fun setUp() {
    val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    db =
      Room.inMemoryDatabaseBuilder(context, AcademyDatabase::class.java)
        .allowMainThreadQueries()
        .build()
    ops =
      AttendanceOperations(
        database = db,
        coreDao = db.coreDao(),
        opsDao = db.operationsDao(),
        attendanceDao = db.attendanceDao(),
        posterStorage = InMemoryQrPosterStorage(),
      )
  }

  @After
  fun tearDown() {
    db.close()
  }

  private fun epochAt(hour: Int, minute: Int, second: Int): Long =
    Calendar.getInstance()
      .apply {
        set(Calendar.YEAR, 2026)
        set(Calendar.MONTH, Calendar.DECEMBER)
        set(Calendar.DAY_OF_MONTH, 16)
        set(Calendar.HOUR_OF_DAY, hour)
        set(Calendar.MINUTE, minute)
        set(Calendar.SECOND, second)
        set(Calendar.MILLISECOND, 0)
      }
      .timeInMillis

  private suspend fun seedCenterStudentCourse(
    centerId: String = "center-a",
    studentId: String = "stu-1",
    courseId: String = "crs-1",
    enroll: Boolean = true,
  ) {
    db.coreDao()
      .upsertAcademy(
        AcademyEntity(
          centerId = centerId,
          nameAr = "أكاديمية الأبطال",
          nameTr = "Şampiyonlar Akademisi",
          taglineAr = "",
          taglineTr = "",
          cityAr = "اسطنبول",
          cityTr = "İstanbul",
          phone = "0500000000",
          currencySymbol = "₺",
          logoPreset = LogoPreset.BOXING_SHIELD,
          customLogoUri = null,
        ),
      )
    val coachId = "coach-$centerId"
    db.coreDao()
      .upsertCoach(
        CoachEntity(
          coachId = coachId,
          centerId = centerId,
          userId = null,
          nameAr = "كابتن",
          nameTr = "Kaptan",
          specialty = CourseDiscipline.KICKBOXING,
          phone = "0500000099",
        ),
      )
    db.coreDao()
      .upsertStudent(
        StudentEntity(
          studentId = studentId,
          centerId = centerId,
          userId = null,
          nameAr = "أحمد علي",
          nameTr = "Ahmet Ali",
          fatherName = "علي",
          motherName = "فاطمة",
          birthDateIso = "2010-05-01",
          gender = StudentGender.MALE,
          nationalId = null,
          nationality = "TR",
          photoUri = null,
          phone = "0500000001",
          secondaryPhone = null,
          email = null,
          country = "TR",
          city = "Istanbul",
          district = "Fatih",
          streetAddress = "Main St",
          guardianName = null,
          guardianRelation = null,
          guardianPhone = null,
          emergencyContactName = "Ali",
          emergencyContactPhone = "0500000002",
          guardianConsentConfirmed = true,
          age = 16,
          beltOrLevelAr = "أزرق",
          beltOrLevelTr = "Mavi",
          primaryCoachId = coachId,
          trainingStartDateIso = "2026-01-01",
          priorSportsExperience = "",
          athleticGoalsNotes = "",
          attendanceRate = 95,
          isActive = true,
        ),
      )
    db.coreDao()
      .upsertCourse(
        CourseEntity(
          courseId = courseId,
          centerId = centerId,
          titleAr = "تايكوندو",
          titleTr = "Tekvando",
          discipline = CourseDiscipline.KICKBOXING,
          coachId = coachId,
          levelAr = "أزرق",
          levelTr = "Mavi",
          scheduleSummaryAr = "18:00 - 19:30",
          scheduleSummaryTr = "18:00 - 19:30",
          capacity = 20,
          monthlyPrice = 500,
        ),
      )
    val groupId = "grp-$courseId"
    db.coreDao()
      .upsertTrainingGroup(
        TrainingGroupEntity(
          groupId = groupId,
          centerId = centerId,
          courseId = courseId,
          coachId = coachId,
          nameAr = "المجموعة أ",
          nameTr = "Grup A",
          scheduleSummaryAr = "18:00 - 19:30",
          scheduleSummaryTr = "18:00 - 19:30",
          capacity = 20,
        ),
      )
    db.operationsDao()
      .upsertScheduleSession(
        ScheduleSessionEntity(
          sessionId = "ses-$courseId",
          centerId = centerId,
          courseId = courseId,
          groupId = groupId,
          coachId = coachId,
          dayIndex = 2,
          timeRange = "18:00 - 19:30",
          hallAr = "الصالة 1",
          hallTr = "Salon 1",
        ),
      )
    val enrId = "enr-$studentId-$courseId"
    if (enroll) {
      db.operationsDao()
        .upsertEnrollment(
          EnrollmentEntity(
            enrollmentId = enrId,
            centerId = centerId,
            studentId = studentId,
            courseId = courseId,
            groupId = groupId,
            status = EnrollmentStatus.ACTIVE,
            enrolledAtEpochMs = epochAt(9, 0, 0),
          ),
        )
    } else {
      // Create a dummy enrollment for FK on subscription using a different dummy course?
      // Subscription doesn't require active enrollment in crs-1 if enrollmentId is stored as another id;
      // let's check by creating a suspended enrollment in crs-1 so FK holds while NOT ACTIVE.
      db.operationsDao()
        .upsertEnrollment(
          EnrollmentEntity(
            enrollmentId = enrId,
            centerId = centerId,
            studentId = studentId,
            courseId = courseId,
            groupId = groupId,
            status = EnrollmentStatus.PAUSED,
            enrolledAtEpochMs = epochAt(9, 0, 0),
          ),
        )
    }
    db.operationsDao()
      .upsertSubscription(
        SubscriptionEntity(
          subscriptionId = "sub-$studentId",
          centerId = centerId,
          studentId = studentId,
          courseId = courseId,
          enrollmentId = enrId,
          planTitleAr = "شهري",
          planTitleTr = "Aylık",
          durationMonths = 1,
          amount = 500,
          paidAmount = 500,
          remainingAmount = 0,
          currencySymbol = "₺",
          paymentMethod = PaymentMethod.CASH,
          notes = "",
          startDateIso = "2026-12-01",
          endDateIso = "2027-01-05",
          startDateEpochMs = epochAt(9, 0, 0),
          endDateEpochMs = epochAt(9, 0, 0) + 30L * 86_400_000L,
          daysRemaining = 20,
          status = SubscriptionStatus.ACTIVE,
          studentNameSnapshotAr = "أحمد علي",
          studentNameSnapshotTr = "Ahmet Ali",
        ),
      )
  }

  @Test
  fun secondsPrecisionAndLegacyTimeDisplay() {
    val epoch = epochAt(18, 5, 42)
    assertEquals("18:05:42", QrTokenCodec.formatEpochToTimeHhMmSs(epoch))
    assertTrue(QrTokenCodec.isValidTimeHhMmOrHhMmSs("18:05"))
    assertTrue(QrTokenCodec.isValidTimeHhMmOrHhMmSs("18:05:42"))
    assertFalse(QrTokenCodec.isValidTimeHhMmOrHhMmSs("25:00:00"))
    // Legacy HH:mm row displayed with :00 without mutating stored value
    assertEquals("09:30:00", QrTokenCodec.formatTimeWithSecondsDisplay("09:30", null))
    assertEquals("01:02:03", QrTokenCodec.formatDurationHhMmSs(epochAt(10, 0, 0), epochAt(11, 2, 3)))
    assertNull(QrTokenCodec.formatDurationHhMmSs(epochAt(10, 0, 0), null))
  }

  @Test
  fun timeRulesRespectGraceAndNeverMarkAbsentEarly() {
    val range = AttendanceTimeRules.parseTimeRangeMinutes("18:00 - 19:30")
    assertNotNull(range)
    val (startMin, endMin) = range!!
    assertEquals(18 * 60, startMin)
    assertEquals(19 * 60 + 30, endMin)

    // Within 10-minute grace -> PRESENT; 1 second after -> LATE
    assertEquals(AttendanceStatus.PRESENT, AttendanceTimeRules.evaluateScanStatus(epochAt(18, 10, 0), startMin, 10))
    assertEquals(AttendanceStatus.LATE, AttendanceTimeRules.evaluateScanStatus(epochAt(18, 10, 1), startMin, 10))

    // Before session end -> PENDING, never ABSENT
    assertFalse(AttendanceTimeRules.canMarkAbsent(epochAt(19, 29, 59), endMin))
    assertEquals(
      AttendanceStatus.PENDING,
      AttendanceTimeRules.resolveEffectiveStatus(null, epochAt(19, 0, 0), endMin),
    )

    // After session end -> ABSENT
    assertTrue(AttendanceTimeRules.canMarkAbsent(epochAt(19, 30, 1), endMin))
    assertEquals(
      AttendanceStatus.ABSENT,
      AttendanceTimeRules.resolveEffectiveStatus(AttendanceStatus.PENDING, epochAt(19, 31, 0), endMin),
    )
  }

  @Test
  fun courseQrRequiresOpenGateEnrollmentSettingsAndDeduplicates() = runBlocking {
    seedCenterStudentCourse(centerId = "center-a", studentId = "stu-1", courseId = "crs-1", enroll = true)
    seedCenterStudentCourse(centerId = "center-a", studentId = "stu-2", courseId = "crs-1", enroll = false)

    // Manager permission enforced on settings
    val denied = ops.saveAttendanceSettings(AttendanceSettings("center-a"), canManage = false, performedBy = "coach1")
    assertTrue(denied.isFailure)
    assertEquals(
      AttendanceErrorCode.PERMISSION_DENIED,
      (denied.exceptionOrNull() as AttendanceOperationException).code,
    )

    // Prepare Academy Gate & Course QR
    val gatePair = ops.ensureAcademyQrTokens("center-a")
    val courseQr = ops.prepareCourseQrToken("center-a", "crs-1", performedBy = "mgr1").getOrThrow()

    // Course QR disabled check
    ops.saveAttendanceSettings(
      AttendanceSettings("center-a", courseAttendanceEnabled = true, courseQrEnabled = false),
      canManage = true,
      performedBy = "mgr1",
    ).getOrThrow()
    val disabledRes = ops.recordCourseAttendanceWithQr("center-a", "stu-1", courseQr.payload, epochAt(18, 2, 0), "2026-12-16")
    assertEquals(
      AttendanceErrorCode.COURSE_QR_DISABLED,
      (disabledRes.exceptionOrNull() as AttendanceOperationException).code,
    )

    // Re-enable Course QR
    ops.saveAttendanceSettings(
      AttendanceSettings("center-a", courseAttendanceEnabled = true, courseQrEnabled = true, lateGraceMinutes = 10),
      canManage = true,
      performedBy = "mgr1",
    ).getOrThrow()

    // Without active academy check-in -> rejected
    val noGate = ops.recordCourseAttendanceWithQr("center-a", "stu-1", courseQr.payload, epochAt(18, 2, 0), "2026-12-16")
    assertEquals(
      AttendanceErrorCode.NO_ACTIVE_ACADEMY_CHECK_IN,
      (noGate.exceptionOrNull() as AttendanceOperationException).code,
    )

    // Academy gate check-in for stu-1 and stu-2
    ops.checkInWithQr("center-a", "stu-1", gatePair.checkInPayload, epochAt(17, 50, 15), "2026-12-16").getOrThrow()
    ops.checkInWithQr("center-a", "stu-2", gatePair.checkInPayload, epochAt(17, 51, 0), "2026-12-16").getOrThrow()

    // Wrong center rejected
    val wrongCenter = ops.recordCourseAttendanceWithQr("center-b", "stu-1", courseQr.payload, epochAt(18, 2, 0), "2026-12-16")
    assertEquals(
      AttendanceErrorCode.WRONG_CENTER,
      (wrongCenter.exceptionOrNull() as AttendanceOperationException).code,
    )

    // Unenrolled (paused enrollment) student rejected
    val notEnrolled = ops.recordCourseAttendanceWithQr("center-a", "stu-2", courseQr.payload, epochAt(18, 2, 0), "2026-12-16")
    assertEquals(
      AttendanceErrorCode.NOT_ENROLLED_IN_COURSE,
      (notEnrolled.exceptionOrNull() as AttendanceOperationException).code,
    )

    // Valid course QR scan -> succeeds with HH:mm:ss and NO course check-out
    val recorded = ops.recordCourseAttendanceWithQr("center-a", "stu-1", courseQr.payload, epochAt(18, 2, 37), "2026-12-16").getOrThrow()
    assertEquals("18:02:37", recorded.checkInTime)
    assertNull(recorded.checkOutTime)
    assertEquals("center-a:stu-1:crs-1:2026-12-16", recorded.dedupeKey)

    // Duplicate scan blocked by DB dedupe
    val duplicate = ops.recordCourseAttendanceWithQr("center-a", "stu-1", courseQr.payload, epochAt(18, 3, 0), "2026-12-16")
    assertEquals(
      AttendanceErrorCode.DUPLICATE_COURSE_ATTENDANCE,
      (duplicate.exceptionOrNull() as AttendanceOperationException).code,
    )

    // Correction requires reason and stores role + original time in audit log
    val noReason =
      ops.correctCourseAttendance(
        centerId = "center-a",
        recordId = recorded.recordId,
        newStatus = AttendanceStatus.PRESENT,
        newCheckInTime = "18:01:00",
        reason = "  ",
        performedBy = "mgr1",
        canConfirm = true,
        performedByRole = "MANAGER",
      )
    assertEquals(
      AttendanceErrorCode.REASON_REQUIRED,
      (noReason.exceptionOrNull() as AttendanceOperationException).code,
    )

    ops.correctCourseAttendance(
      centerId = "center-a",
      recordId = recorded.recordId,
      newStatus = AttendanceStatus.PRESENT,
      newCheckInTime = "18:01:12",
      reason = "تحديث وقت الدخول الفعلي",
      performedBy = "mgr1",
      canConfirm = true,
      performedByRole = "MANAGER",
    ).getOrThrow()

    val audits = db.attendanceDao().observeAttendanceAuditLogs("center-a").first()
    assertEquals(1, audits.size)
    assertEquals("MANAGER", audits[0].performedByRole)
    assertEquals("18:02:37", audits[0].originalTime)
    assertEquals("تحديث وقت الدخول الفعلي", audits[0].reason)
  }

  @Test
  fun studentNotesPreserveAuditTrailAndCenterIsolation() = runBlocking {
    seedCenterStudentCourse(centerId = "center-a", studentId = "stu-1")
    val note =
      ops.addStudentNote(
        centerId = "center-a",
        studentId = "stu-1",
        title = "ملاحظة سلوكية",
        details = "ملتزم بالتمارين",
        authorUserId = "coach-1",
        authorName = "كابتن سامي",
        authorRole = "COACH",
        canWrite = true,
      ).getOrThrow()

    // Another coach cannot edit coach-1's note
    val otherCoachEdit =
      ops.editStudentNote(
        centerId = "center-a",
        noteId = note.noteId,
        newTitle = "معدلة",
        newDetails = "تفاصيل جديدة",
        reason = "تعديل",
        editedByUserId = "coach-2",
        editedByName = "كابتن آخر",
        editedByRole = "COACH",
        canEdit = true,
      )
    assertEquals(
      AttendanceErrorCode.PERMISSION_DENIED,
      (otherCoachEdit.exceptionOrNull() as AttendanceOperationException).code,
    )

    // Wrong center cannot edit
    val wrongCenterEdit =
      ops.editStudentNote(
        centerId = "center-b",
        noteId = note.noteId,
        newTitle = "معدلة",
        newDetails = "تفاصيل",
        reason = "تعديل",
        editedByUserId = "mgr-1",
        editedByName = "المدير",
        editedByRole = "MANAGER",
        canEdit = true,
      )
    assertEquals(
      AttendanceErrorCode.RECORD_NOT_FOUND,
      (wrongCenterEdit.exceptionOrNull() as AttendanceOperationException).code,
    )

    // Manager edit succeeds and preserves original title/details in audit log
    ops.editStudentNote(
      centerId = "center-a",
      noteId = note.noteId,
      newTitle = "ملاحظة محدثة",
      newDetails = "تفاصيل محدثة بالكامل",
      reason = "تصحيح الصياغة",
      editedByUserId = "mgr-1",
      editedByName = "المدير",
      editedByRole = "MANAGER",
      canEdit = true,
    ).getOrThrow()

    val noteAudits = db.attendanceDao().observeAllStudentNoteAuditLogs("center-a").first()
    assertEquals(1, noteAudits.size)
    assertEquals("ملاحظة سلوكية", noteAudits[0].oldTitle)
    assertEquals("ملتزم بالتمارين", noteAudits[0].oldDetails)
    assertEquals("ملاحظة محدثة", noteAudits[0].newTitle)
    assertEquals("تصحيح الصياغة", noteAudits[0].reason)
  }

  @Test
  fun pdfReportBuildersSeparateSectionsAndHideFinancialsForCoach() {
    val arStrings = localizedStrings(AppLanguage.AR)
    val trStrings = localizedStrings(AppLanguage.TR)

    val generalLogs =
      listOf(
        AcademyAttendanceLog(
          attendanceId = "gen-1",
          centerId = "center-a",
          studentId = "stu-1",
          studentNameSnapshot = BilingualText("أحمد", "Ahmet"),
          dateIso = "2026-12-16",
          checkInTime = "17:55:10",
          checkOutTime = null,
          checkInEpochMs = epochAt(17, 55, 10),
          checkOutEpochMs = null,
          status = GeneralAttendanceStatus.OPEN,
        ),
        AcademyAttendanceLog(
          attendanceId = "gen-other",
          centerId = "center-b",
          studentId = "stu-1",
          studentNameSnapshot = BilingualText("مختبئ", "Gizli"),
          dateIso = "2026-12-16",
          checkInTime = "17:00:00",
          checkOutTime = null,
          checkInEpochMs = epochAt(17, 0, 0),
          checkOutEpochMs = null,
          status = GeneralAttendanceStatus.OPEN,
        ),
      )
    val courseRecords =
      listOf(
        AttendanceRecord(
          recordId = "rec-1",
          centerId = "center-a",
          studentId = "stu-1",
          studentNameSnapshot = BilingualText("أحمد", "Ahmet"),
          courseId = "crs-1",
          courseTitleSnapshot = BilingualText("تايكوندو", "Tekvando"),
          sessionId = "ses-1",
          dateIso = "2026-12-16",
          status = AttendanceStatus.LATE,
          checkInTime = "18:12:05",
        ),
      )
    val audits =
      listOf(
        AttendanceAuditLog(
          auditId = "aud-1",
          centerId = "center-a",
          attendanceId = "rec-1",
          studentId = "stu-1",
          scope = "COURSE",
          actionType = "MANUAL_CORRECTION",
          oldStatus = "PENDING",
          newStatus = "LATE",
          oldCheckInTime = "--:--:--",
          newCheckInTime = "18:12:05",
          reason = "تأخير مرور",
          performedBy = "mgr",
          performedByRole = "MANAGER",
          originalTime = "--:--:--",
          createdAtEpochMs = epochAt(18, 15, 0),
        ),
      )

    val reportAr =
      AttendancePdfReportGenerator.buildAttendanceReport(
        academyName = "أكاديمية الأبطال",
        centerId = "center-a",
        period = AttendanceReportPeriod.DAILY,
        singleStudentId = null,
        generalLogs = generalLogs,
        courseRecords = courseRecords,
        auditLogs = audits,
        language = AppLanguage.AR,
        strings = arStrings,
        referenceDateIso = "2026-12-16",
      )
    assertTrue(reportAr.isRtl)
    assertEquals(2, reportAr.sections.size)
    // Missing check-out shows didNotCheckOutLabel and other center is excluded
    assertTrue(reportAr.sections[0].lines.any { it.contains(arStrings.didNotCheckOutLabel) })
    assertTrue(reportAr.sections[0].lines.none { it.contains("مختبئ") })
    assertTrue(reportAr.sections[1].lines.any { it.contains("18:12:05") })

    val sub =
      Subscription(
        subscriptionId = "sub-1",
        centerId = "center-a",
        studentId = "stu-1",
        courseId = "crs-1",
        planTitle = BilingualText("باقة سنوية", "Yıllık"),
        amount = 3000,
        paidAmount = 1500,
        status = SubscriptionStatus.ACTIVE,
        daysRemaining = 90,
        startDateIso = "2026-12-01",
        endDateIso = "2027-03-01",
        startDateEpochMs = epochAt(9, 0, 0),
        endDateEpochMs = epochAt(9, 0, 0) + 90L * 86_400_000L,
        studentNameSnapshot = BilingualText("أحمد", "Ahmet"),
      )
    val studentItem =
      StudentListItem(
        student =
          Student(
            studentId = "stu-1",
            centerId = "center-a",
            name = BilingualText("أحمد", "Ahmet"),
            age = 16,
            beltOrLevel = BilingualText("أزرق", "Mavi"),
            phone = "05551234567",
            attendanceRate = 95,
          ),
        accountUser = null,
        primaryCourse = null,
        primaryEnrollment = null,
        latestSubscription = sub,
        subscriptions = listOf(sub),
        courses = emptyList(),
        groups = emptyList(),
      )
    val note =
      StudentNote(
        noteId = "n-1",
        centerId = "center-a",
        studentId = "stu-1",
        title = "ملاحظة فنية",
        details = "تحسن في الركلات",
        authorUserId = "coach-1",
        authorName = "كابتن",
        authorRole = "COACH",
        createdAtEpochMs = epochAt(18, 30, 0),
      )

    val coachReport =
      AttendancePdfReportGenerator.buildStudentComprehensiveReport(
        academyName = "Şampiyonlar",
        centerId = "center-a",
        student = studentItem,
        generalLogs = generalLogs,
        courseRecords = courseRecords,
        attendanceAudits = audits,
        notes = listOf(note),
        noteAudits = emptyList<StudentNoteAuditLog>(),
        language = AppLanguage.TR,
        currencySymbol = "₺",
        strings = trStrings,
        includeFinancials = false,
      )
    assertFalse(coachReport.isRtl)
    assertTrue(coachReport.sections.none { it.lines.any { line -> line.contains("3000") || line.contains("1500") } })
    assertTrue(coachReport.sections.any { it.lines.any { line -> line.contains("ملاحظة فنية") } })

    val managerReport =
      AttendancePdfReportGenerator.buildStudentComprehensiveReport(
        academyName = "أكاديمية الأبطال",
        centerId = "center-a",
        student = studentItem,
        generalLogs = generalLogs,
        courseRecords = courseRecords,
        attendanceAudits = audits,
        notes = listOf(note),
        noteAudits = emptyList(),
        language = AppLanguage.AR,
        currencySymbol = "₺",
        strings = arStrings,
        includeFinancials = true,
      )
    assertTrue(managerReport.sections.any { it.lines.any { line -> line.contains("1500/3000") } })
  }
}
