package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.ProfileDocumentStorage
import com.example.localization.localizedStrings
import com.example.model.ActualClassSession
import com.example.model.ActualClassSessionStatus
import com.example.model.AppLanguage
import com.example.model.AttendanceRecord
import com.example.model.AttendanceStatus
import com.example.model.BilingualText
import com.example.model.Coach
import com.example.model.CoachAccountStatus
import com.example.model.CoachAccrual
import com.example.model.CoachAccrualSourceType
import com.example.model.CoachAccrualStatus
import com.example.model.CoachDocument
import com.example.model.CoachDocumentType
import com.example.model.CoachFinancialAgreement
import com.example.model.CoachPaymentType
import com.example.model.CoachPdfReportType
import com.example.model.CoachProfileDetails
import com.example.model.Course
import com.example.model.CourseDiscipline
import com.example.model.CourseListItem
import com.example.model.Student
import com.example.model.StudentGender
import com.example.model.StudentListItem
import com.example.model.Subscription
import com.example.model.SubscriptionStatus
import com.example.model.TrainingGroup
import com.example.model.UserRole
import com.example.ui.components.AttendancePdfReportGenerator
import com.example.ui.components.CoachPdfReportGenerator
import com.example.ui.components.CvExportOptions
import com.example.ui.components.CvExportOptionsPanel
import com.example.ui.theme.RingFlowTheme
import java.io.File
import java.io.FileOutputStream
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
class AthleticCvPdfRobolectricTest {

  @get:Rule val composeTestRule = createComposeRule()

  private val centerA = "ctr_yavuz27_001"
  private val centerB = "ctr_other_999"

  private fun sampleCoach(photoUri: String? = null): Coach =
    Coach(
      coachId = "coach_cv_1",
      centerId = centerA,
      name = BilingualText("كابتن أحمد يافوز", "Antrenör Ahmet Yavuz"),
      specialty = CourseDiscipline.KICKBOXING,
      phone = "+905551112233",
      email = "coach.secret@yavuz27.test",
      nationalId = "99887766554",
      photoUri = photoUri,
      status = CoachAccountStatus.ACTIVE,
      createdAtEpochMs = 1_760_000_000_000L,
    )

  private fun sampleCoachDetails(): CoachProfileDetails =
    CoachProfileDetails(
      coachId = "coach_cv_1",
      centerId = centerA,
      joinDateIso = "2024-03-15",
      bio = "مدرب كيك بوكسينغ محترف",
      qualifications = "رخصة تدريب دولية",
      certifications = "WAKO Level 2",
      experience = "10 سنوات",
      achievements = "بطولة إقليمية 2025",
      skills = "تكتيك النزال والإعداد البدني",
      adminNotes = "ملاحظة إدارية سرية جداً",
      allowCoachViewFinance = true,
    )

  private fun sampleStudentItem(photoUri: String? = null): StudentListItem {
    val student =
      Student(
        studentId = "stu_cv_1",
        centerId = centerA,
        name = BilingualText("سليم كمال", "Selim Kemal"),
        gender = StudentGender.MALE,
        phone = "+905559998877",
        email = "student.private@yavuz27.test",
        nationalId = "11223344556",
        guardianPhone = "+905554443322",
        city = "Gaziantep",
        district = "Şahinbey",
        streetAddress = "Secret Street 42",
        photoUri = photoUri,
        age = 18,
        beltOrLevel = BilingualText("حزام أزرق", "Mavi Kuşak"),
        trainingStartDateIso = "2025-01-10",
        attendanceRate = 94,
        isActive = true,
      )
    val course =
      Course(
        courseId = "crs_cv_1",
        centerId = centerA,
        title = BilingualText("كيك بوكسينغ متقدم", "İleri Kickboks"),
        discipline = CourseDiscipline.KICKBOXING,
        coachId = "coach_cv_1",
        level = BilingualText("متقدم", "İleri"),
        scheduleSummary = BilingualText("الإثنين/الأربعاء 18:00", "Pzt/Çar 18:00"),
        capacity = 20,
        monthlyPrice = 3000,
      )
    val group =
      TrainingGroup(
        groupId = "grp_cv_1",
        centerId = centerA,
        courseId = "crs_cv_1",
        coachId = "coach_cv_1",
        name = BilingualText("مجموعة المساء", "Akşam Grubu"),
        scheduleSummary = BilingualText("18:00-19:30", "18:00-19:30"),
        capacity = 20,
      )
    val sub =
      Subscription(
        subscriptionId = "sub_cv_1",
        centerId = centerA,
        studentId = "stu_cv_1",
        courseId = "crs_cv_1",
        planTitle = BilingualText("اشتراك شهري", "Aylık Abonelik"),
        amount = 3000,
        paidAmount = 1500,
        remainingAmount = 1500,
        currencySymbol = "TRY",
        startDateIso = "2026-12-01",
        endDateIso = "2026-12-31",
        startDateEpochMs = 1_764_547_200_000L,
        endDateEpochMs = 1_767_139_200_000L,
        status = SubscriptionStatus.ACTIVE,
        daysRemaining = 12,
        studentNameSnapshot = student.name,
      )
    return StudentListItem(
      student = student,
      primaryCourse = course,
      primaryGroup = group,
      primaryCoach = sampleCoach(),
      primaryEnrollment = null,
      latestSubscription = sub,
      subscriptions = listOf(sub),
      courses = listOf(course),
      groups = listOf(group),
    )
  }

  @Test
  fun cvExportOptions_safeDefaults_andReadOnlyFinancialLock() {
    val defaults = CvExportOptions()
    assertTrue(defaults.includePhoto)
    assertTrue(defaults.hidePrivateData)
    assertTrue(defaults.includeAttendance)
    assertFalse(defaults.includeFinancials)

    val forcedForCoach = defaults.copy(includeFinancials = true).normalizedForRole(UserRole.COACH)
    assertFalse(forcedForCoach.includeFinancials)

    val allowedForManager = defaults.copy(includeFinancials = true).normalizedForRole(UserRole.MANAGER)
    assertTrue(allowedForManager.includeFinancials)
  }

  @Test
  fun studentCvReport_respectsPrivacyAttendanceFinancials_andReadOnlyCoachLock() {
    val arStrings = localizedStrings(AppLanguage.AR)
    val stuItem = sampleStudentItem()
    val attendanceRecords =
      listOf(
        AttendanceRecord(
          recordId = "att_cv_1",
          centerId = centerA,
          studentId = stuItem.id,
          courseId = "crs_cv_1",
          sessionId = "ses_1",
          dateIso = "2026-12-10",
          status = AttendanceStatus.PRESENT,
          checkInTime = "18:05",
          studentNameSnapshot = stuItem.name,
          courseTitleSnapshot = stuItem.courses.first().title,
          recordedAtEpochMs = 1_765_382_400_000L,
        ),
      )

    // Safe defaults: private data hidden, attendance included, financials omitted
    val safeReport =
      AttendancePdfReportGenerator.buildStudentComprehensiveReport(
        academyName = "YAVUZ27",
        centerId = centerA,
        student = stuItem,
        generalLogs = emptyList(),
        courseRecords = attendanceRecords,
        attendanceAudits = emptyList(),
        notes = emptyList(),
        noteAudits = emptyList(),
        language = AppLanguage.AR,
        currencySymbol = "TRY",
        strings = arStrings,
        includeFinancials = false,
        options = CvExportOptions(),
        viewerRole = UserRole.MANAGER,
      )
    val safeText = safeReport.sections.flatMap { it.lines }.joinToString("\n")
    assertNotNull(safeReport.cvHeader)
    assertEquals("YAVUZ27", safeReport.cvHeader?.brandTitle)
    assertTrue(safeReport.cvHeader?.initials?.isNotBlank() == true)
    assertFalse(safeText.contains("+905559998877"))
    assertFalse(safeText.contains("student.private@yavuz27.test"))
    assertFalse(safeText.contains("11223344556"))
    assertFalse(safeText.contains("Secret Street 42"))
    val expectedFormattedTime =
      com.example.domain.QrTokenCodec.formatTimeWithSecondsDisplay("18:05", 1_765_382_400_000L)
    assertFalse(safeText.contains("1500/3000"))
    assertTrue(safeText.contains(expectedFormattedTime))
    assertTrue(safeText.contains("\u2066") && safeText.contains("\u2069"))

    // Read Only Coach cannot force financials even if options.includeFinancials = true
    val coachForcedReport =
      AttendancePdfReportGenerator.buildStudentComprehensiveReport(
        academyName = "YAVUZ27",
        centerId = centerA,
        student = stuItem,
        generalLogs = emptyList(),
        courseRecords = attendanceRecords,
        attendanceAudits = emptyList(),
        notes = emptyList(),
        noteAudits = emptyList(),
        language = AppLanguage.AR,
        currencySymbol = "TRY",
        strings = arStrings,
        includeFinancials = true,
        options = CvExportOptions(includePhoto = false, hidePrivateData = true, includeAttendance = false, includeFinancials = true),
        viewerRole = UserRole.COACH,
      )
    val coachForcedText = coachForcedReport.sections.flatMap { it.lines }.joinToString("\n")
    assertFalse(coachForcedText.contains("1500/3000"))
    assertFalse(coachForcedText.contains(expectedFormattedTime))
    assertEquals(2, coachForcedReport.sections.size) // Profile + Notes only

    // Manager opting in to financials and showing private data
    val managerFullReport =
      AttendancePdfReportGenerator.buildStudentComprehensiveReport(
        academyName = "YAVUZ27",
        centerId = centerA,
        student = stuItem,
        generalLogs = emptyList(),
        courseRecords = attendanceRecords,
        attendanceAudits = emptyList(),
        notes = emptyList(),
        noteAudits = emptyList(),
        language = AppLanguage.AR,
        currencySymbol = "TRY",
        strings = arStrings,
        includeFinancials = true,
        options = CvExportOptions(includePhoto = true, hidePrivateData = false, includeAttendance = true, includeFinancials = true),
        viewerRole = UserRole.MANAGER,
      )
    val managerFullText = managerFullReport.sections.flatMap { it.lines }.joinToString("\n")
    assertTrue(managerFullText.contains("1500/3000"))
    assertTrue(managerFullText.contains("+905559998877"))
    assertTrue(managerFullText.contains("student.private@yavuz27.test"))
  }

  @Test
  fun coachCvReport_neverLeaksAdminNotes_andLocksFinancialsForCoach() {
    val arStrings = localizedStrings(AppLanguage.AR)
    val coach = sampleCoach()
    val details = sampleCoachDetails()
    val course =
      Course(
        courseId = "crs_c1",
        centerId = centerA,
        title = BilingualText("ملاكمة", "Boks"),
        discipline = CourseDiscipline.BOXING,
        coachId = coach.coachId,
        level = BilingualText("عام", "Genel"),
        scheduleSummary = BilingualText("18:00", "18:00"),
        capacity = 15,
        monthlyPrice = 2000,
      )
    val courses = listOf(CourseListItem(course = course, coach = coach, activeEnrolledCount = 8))
    val groups = emptyList<TrainingGroup>()
    val docs =
      listOf(
        CoachDocument(
          documentId = "doc_1",
          centerId = centerA,
          coachId = coach.coachId,
          title = "شهادة تدريب WAKO",
          docType = CoachDocumentType.CERTIFICATE,
          relativePath = "coach_documents/$centerA/${coach.coachId}/cert.pdf",
          issueDateIso = "2024-05-01",
          notes = "ملاحظة مستند خاصة",
        ),
      )
    val sessions =
      listOf(
        ActualClassSession(
          actualSessionId = "ses_cv_1",
          centerId = centerA,
          courseId = "crs_c1",
          groupId = "grp_c1",
          coachId = coach.coachId,
          sessionDateIso = "2026-12-12",
          startMinuteOfDay = 1080,
          endMinuteOfDay = 1140,
          hall = BilingualText("الصالة 1", "Salon 1"),
          status = ActualClassSessionStatus.EXECUTED,
          approvedForPay = true,
        ),
      )
    val agreements =
      listOf(
        CoachFinancialAgreement(
          agreementId = "agr_cv_1",
          centerId = centerA,
          coachId = coach.coachId,
          paymentType = CoachPaymentType.MONTHLY_FIXED,
          monthlyFixedAmount = 25000,
          startDateIso = "2026-01-01",
          isActive = true,
        ),
      )
    val accruals =
      listOf(
        CoachAccrual(
          accrualId = "acc_cv_1",
          centerId = centerA,
          coachId = coach.coachId,
          agreementId = "agr_cv_1",
          sourceType = CoachAccrualSourceType.FIXED,
          sourceRefId = "fixed_2026_12",
          periodKey = "2026-12",
          description = BilingualText("راتب ديسمبر", "Aralık Maaşı"),
          grossAmount = 25000,
          adjustedNetAmount = 0,
          paidAmount = 10000,
          status = CoachAccrualStatus.PARTIALLY_PAID,
        ),
      )

    // Coach cannot leak financials or adminNotes
    val coachCv =
      CoachPdfReportGenerator.buildCoachCvReport(
        academyName = "YAVUZ27",
        coach = coach,
        details = details,
        documents = docs,
        courses = courses,
        groups = groups,
        language = AppLanguage.AR,
        strings = arStrings,
        options = CvExportOptions(includePhoto = true, hidePrivateData = true, includeAttendance = true, includeFinancials = true),
        viewerRole = UserRole.COACH,
        actualSessions = sessions,
        coachAgreements = agreements,
        coachAccruals = accruals,
        currencySymbol = "TRY",
      )
    val coachText = coachCv.sections.flatMap { it.lines }.joinToString("\n")
    assertNotNull(coachCv.cvHeader)
    assertFalse(coachText.contains("ملاحظة إدارية سرية جداً"))
    assertFalse(coachText.contains("+905551112233"))
    assertFalse(coachText.contains("coach.secret@yavuz27.test"))
    assertFalse(coachText.contains("99887766554"))
    assertFalse(coachText.contains("25000"))
    assertTrue(coachText.contains("2026-12-12"))
    assertEquals(5, coachCv.sections.size) // 4 base + 1 attendance

    // Manager CV with hidePrivateData=false & includeFinancials=true still NEVER emits adminNotes
    val managerCv =
      CoachPdfReportGenerator.buildCoachCvReport(
        academyName = "YAVUZ27",
        coach = coach,
        details = details,
        documents = docs,
        courses = courses,
        groups = groups,
        language = AppLanguage.AR,
        strings = arStrings,
        options = CvExportOptions(includePhoto = false, hidePrivateData = false, includeAttendance = false, includeFinancials = true),
        viewerRole = UserRole.MANAGER,
        actualSessions = sessions,
        coachAgreements = agreements,
        coachAccruals = accruals,
        currencySymbol = "TRY",
      )
    val managerText = managerCv.sections.flatMap { it.lines }.joinToString("\n")
    assertFalse(managerText.contains("ملاحظة إدارية سرية جداً"))
    assertTrue(managerText.contains("+905551112233"))
    assertTrue(managerText.contains("25000"))
    assertFalse(managerText.contains("2026-12-12")) // attendance toggle OFF
  }

  @Test
  fun decodeOptionalBitmap_enforcesCenterIsolation_rejectsTraversal_andDownsamplesLargeImages() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val filesDir = context.filesDir
    val centerAPhotoDir = File(filesDir, "student_photos/$centerA").apply { mkdirs() }
    val centerBPhotoDir = File(filesDir, "student_photos/$centerB").apply { mkdirs() }

    val largePhoto = File(centerAPhotoDir, "large_avatar.png")
    val srcBmp = Bitmap.createBitmap(1024, 1024, Bitmap.Config.ARGB_8888).apply {
      eraseColor(Color.rgb(212, 175, 55))
    }
    FileOutputStream(largePhoto).use { out ->
      srcBmp.compress(Bitmap.CompressFormat.PNG, 90, out)
    }
    srcBmp.recycle()

    val otherCenterPhoto = File(centerBPhotoDir, "other_avatar.png")
    largePhoto.copyTo(otherCenterPhoto, overwrite = true)

    val outsideFile = File(context.cacheDir, "outside.png")
    largePhoto.copyTo(outsideFile, overwrite = true)

    // Allowed own-center photo is downsampled to <= 320px
    val decoded = AttendancePdfReportGenerator.decodeOptionalBitmap(filesDir, centerA, largePhoto.absolutePath, maxDimPx = 320)
    assertNotNull(decoded)
    assertTrue(decoded!!.width <= 320 && decoded.height <= 320)
    decoded.recycle()

    // Rejected: wrong center, traversal, outside filesDir, relative/content URI
    assertNull(AttendancePdfReportGenerator.decodeOptionalBitmap(filesDir, centerA, otherCenterPhoto.absolutePath))
    assertNull(AttendancePdfReportGenerator.decodeOptionalBitmap(filesDir, centerA, "${centerAPhotoDir.absolutePath}/../$centerB/other_avatar.png"))
    assertNull(AttendancePdfReportGenerator.decodeOptionalBitmap(filesDir, centerA, outsideFile.absolutePath))
    assertNull(AttendancePdfReportGenerator.decodeOptionalBitmap(filesDir, centerA, "content://com.example/photo/1"))
  }

  @Test
  fun multiPageCvExport_generatesPdfAndPrunesTo20FilesPerCenter() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val arStrings = localizedStrings(AppLanguage.AR)
    val longRecords =
      (1..65).map { idx ->
        AttendanceRecord(
          recordId = "att_mp_$idx",
          centerId = centerA,
          studentId = "stu_cv_1",
          courseId = "crs_cv_1",
          sessionId = "ses_$idx",
          dateIso = "2026-11-${(idx % 28 + 1).toString().padStart(2, '0')}",
          status = AttendanceStatus.PRESENT,
          checkInTime = "18:${(idx % 60).toString().padStart(2, '0')}",
          studentNameSnapshot = BilingualText("سليم كمال", "Selim Kemal"),
          courseTitleSnapshot = BilingualText("كيك بوكسينغ متقدم", "İleri Kickboks"),
          recordedAtEpochMs = 1_765_000_000_000L + idx * 1000L,
        )
      }

    val report =
      AttendancePdfReportGenerator.buildStudentComprehensiveReport(
        academyName = "YAVUZ27",
        centerId = centerA,
        student = sampleStudentItem(),
        generalLogs = emptyList(),
        courseRecords = longRecords,
        attendanceAudits = emptyList(),
        notes = emptyList(),
        noteAudits = emptyList(),
        language = AppLanguage.AR,
        currencySymbol = "TRY",
        strings = arStrings,
        includeFinancials = false,
      )
    val pageCount = AttendancePdfReportGenerator.countStructuredPdfPages(report)
    assertTrue("Expected multi-page Athletic CV (>=2 pages), got $pageCount", pageCount >= 2)

    val reportsDir = ProfileDocumentStorage.centerReportsDir(context.filesDir, centerA)
    reportsDir.listFiles()?.forEach { it.delete() }
    repeat(24) { idx ->
      val f = File(reportsDir, "seed_old_$idx.pdf")
      f.writeText("%PDF-1.4")
      f.setLastModified(1_700_000_000_000L + idx * 1000L)
    }
    assertEquals(24, reportsDir.listFiles { file -> file.isFile && file.extension.equals("pdf", ignoreCase = true) }!!.size)

    // Verify real pruning cap (<= 20 retained PDFs per center, keeping newest).
    AttendancePdfReportGenerator.pruneOldReportFiles(reportsDir, maxRetained = AttendancePdfReportGenerator.MAX_RETAINED_PDF_FILES)
    val remaining = reportsDir.listFiles { file -> file.isFile && file.extension.equals("pdf", ignoreCase = true) }.orEmpty()
    assertEquals("Expected exactly 20 retained PDFs, got ${remaining.size}", 20, remaining.size)
    assertTrue(remaining.any { it.name == "seed_old_23.pdf" })
    assertFalse(remaining.any { it.name == "seed_old_0.pdf" })

    // Verify safe non-crash PDF export call (Robolectric's native PdfDocument stub may report closed document on JVM).
    val exportResult =
      CoachPdfReportGenerator.generateCoachPdfFile(
        context = context,
        centerId = centerA,
        reportType = CoachPdfReportType.CV,
        coach = sampleCoach(),
        report = report,
        includePhoto = false,
      )
    if (exportResult.isSuccess) {
      val exported = exportResult.getOrThrow()
      assertTrue(exported.exists() && exported.length() > 0L)
    } else {
      assertTrue(exportResult.exceptionOrNull() is IllegalStateException)
    }
  }

  @Test
  fun composeUi_cvExportOptionsPanel_showsSafeDefaults_andLocksFinancialSwitchInReadOnly() {
    val arStrings = localizedStrings(AppLanguage.AR)
    composeTestRule.setContent {
      RingFlowTheme(darkTheme = false) {
        CvExportOptionsPanel(
          options = CvExportOptions(),
          onOptionsChange = {},
          isReadOnlyFinance = true,
          strings = arStrings,
        )
      }
    }
    composeTestRule.onNodeWithTag("cv_opt_include_photo").assertIsOn().assertIsEnabled()
    composeTestRule.onNodeWithTag("cv_opt_hide_private").assertIsOn().assertIsEnabled()
    composeTestRule.onNodeWithTag("cv_opt_include_attendance").assertIsOn().assertIsEnabled()
    composeTestRule.onNodeWithTag("cv_opt_include_financials").assertIsOff().assertIsNotEnabled()
  }

  @Test
  fun resolveVerifiedBitmap_supportsSingleSlashFileUri_enforcesOwnerMatch_andPreservesOwnedMemoryBitmap() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val filesDir = context.filesDir
    val stuDir = File(filesDir, "student_photos/$centerA").apply { mkdirs() }
    val coachDir = File(filesDir, "coach_photos/$centerA").apply { mkdirs() }
    val otherCenterDir = File(filesDir, "student_photos/$centerB").apply { mkdirs() }

    val stuFile = File(stuDir, "stu_cv_1.png")
    val otherStuFile = File(stuDir, "stu_other_2.png")
    val wrongCenterFile = File(otherCenterDir, "stu_cv_1.png")
    val legacyCoachFile = File(coachDir, "ahmetyavuz.png")
    val srcBmp = Bitmap.createBitmap(800, 600, Bitmap.Config.ARGB_8888).apply {
      eraseColor(Color.rgb(212, 175, 55))
    }
    listOf(stuFile, otherStuFile, wrongCenterFile, legacyCoachFile).forEach { f ->
      FileOutputStream(f).use { out -> srcBmp.compress(Bitmap.CompressFormat.PNG, 90, out) }
    }
    srcBmp.recycle()

    val stuOwner = com.example.ui.components.PdfImageOwner(centerA, com.example.ui.components.PdfImageOwnerType.STUDENT, "stu_cv_1")
    // 1. Java File.toURI().toString() emits single-slash `file:/...` — MUST succeed now!
    val singleSlashUri = stuFile.toURI().toString()
    assertTrue(singleSlashUri.startsWith("file:/"))
    val res1 = com.example.ui.components.AthleticCvPdfSupport.resolveVerifiedBitmap(filesDir, stuOwner, singleSlashUri, maxDimPx = 320)
    assertNotNull(res1.bitmap)
    assertEquals(com.example.ui.components.PdfAvatarSource.APPROVED_PATH, res1.diagnostic.source)
    assertTrue(res1.shouldRecycle)
    assertTrue(res1.bitmap!!.width <= 320 && res1.bitmap!!.height <= 320)
    res1.bitmap!!.recycle()

    // 2. Same center but WRONG student owner file -> rejected (must NOT fall back to other student's file)
    val res2 = com.example.ui.components.AthleticCvPdfSupport.resolveVerifiedBitmap(filesDir, stuOwner.copy(ownerId = "stu_missing_9"), otherStuFile.toURI().toString())
    assertNull(res2.bitmap)
    assertEquals(com.example.ui.components.PdfAvatarSource.INITIALS_FALLBACK, res2.diagnostic.source)
    assertTrue(res2.diagnostic.attemptedSteps.any { it.contains("owner_mismatch") })

    // 3. Wrong center file -> rejected
    val res3 = com.example.ui.components.AthleticCvPdfSupport.resolveVerifiedBitmap(filesDir, stuOwner.copy(ownerId = "stu_missing_9"), wrongCenterFile.toURI().toString())
    assertNull(res3.bitmap)
    assertTrue(res3.diagnostic.attemptedSteps.any { it.contains("wrong_center_or_directory") })

    // 4. Legacy Coach photo matched via usernameHint in SAME center
    val coachOwner = com.example.ui.components.PdfImageOwner(centerA, com.example.ui.components.PdfImageOwnerType.COACH, "coach_cv_1", usernameHint = "ahmetyavuz")
    val res4 = com.example.ui.components.AthleticCvPdfSupport.resolveVerifiedBitmap(filesDir, coachOwner, approvedPathOrUri = null)
    assertNotNull(res4.bitmap)
    assertEquals(com.example.ui.components.PdfAvatarSource.ALTERNATE_CENTER_PATH, res4.diagnostic.source)
    res4.bitmap!!.recycle()

    // 5. Explicitly owned in-memory bitmap -> accepted when owner matches & NEVER marked shouldRecycle
    val memBmp = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
    val ownedMem = com.example.ui.components.OwnedPdfBitmap(memBmp, centerA, com.example.ui.components.PdfImageOwnerType.STUDENT, "stu_missing_9")
    val res5 = com.example.ui.components.AthleticCvPdfSupport.resolveVerifiedBitmap(filesDir, stuOwner.copy(ownerId = "stu_missing_9"), null, ownedMemoryBitmap = ownedMem)
    assertNotNull(res5.bitmap)
    assertFalse(res5.shouldRecycle)
    assertEquals(com.example.ui.components.PdfAvatarSource.OWNED_MEMORY_BITMAP, res5.diagnostic.source)
    assertFalse(memBmp.isRecycled)

    // 6. Mismatched in-memory bitmap -> rejected
    val wrongMem = com.example.ui.components.OwnedPdfBitmap(memBmp, centerB, com.example.ui.components.PdfImageOwnerType.STUDENT, "stu_missing_9")
    val res6 = com.example.ui.components.AthleticCvPdfSupport.resolveVerifiedBitmap(filesDir, stuOwner.copy(ownerId = "stu_missing_9"), null, ownedMemoryBitmap = wrongMem)
    assertNull(res6.bitmap)
    assertEquals(com.example.ui.components.PdfAvatarSource.INITIALS_FALLBACK, res6.diagnostic.source)
    assertFalse(memBmp.isRecycled)
    memBmp.recycle()
  }

  @Test
  fun validatePdfExportAccess_andActivePdfPruning_enforceStrictIsolation() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val support = com.example.ui.components.AthleticCvPdfSupport
    val stuType = com.example.ui.components.PdfImageOwnerType.STUDENT
    val coachType = com.example.ui.components.PdfImageOwnerType.COACH

    // Unauthenticated rejected
    assertTrue(support.validatePdfExportAccess(com.example.ui.components.PdfExportAccessContext(false, UserRole.MANAGER, centerA), centerA, stuType, "stu_1").isFailure)
    // Cross-center rejected
    assertTrue(support.validatePdfExportAccess(com.example.ui.components.PdfExportAccessContext(true, UserRole.MANAGER, centerA), centerB, stuType, "stu_1").isFailure)
    // Student cannot export another student or coach report
    assertTrue(support.validatePdfExportAccess(com.example.ui.components.PdfExportAccessContext(true, UserRole.STUDENT, centerA, "stu_1"), centerA, stuType, "stu_2").isFailure)
    assertTrue(support.validatePdfExportAccess(com.example.ui.components.PdfExportAccessContext(true, UserRole.STUDENT, centerA, "stu_1"), centerA, coachType, "coach_1").isFailure)
    assertTrue(support.validatePdfExportAccess(com.example.ui.components.PdfExportAccessContext(true, UserRole.STUDENT, centerA, "stu_1"), centerA, stuType, "stu_1").isSuccess)
    // Coach cannot export another coach or finance when allowCoachViewFinance=false
    assertTrue(support.validatePdfExportAccess(com.example.ui.components.PdfExportAccessContext(true, UserRole.COACH, centerA, "coach_1", false), centerA, coachType, "coach_2").isFailure)
    assertTrue(support.validatePdfExportAccess(com.example.ui.components.PdfExportAccessContext(true, UserRole.COACH, centerA, "coach_1", false), centerA, coachType, "coach_1", isFinancialReport = true).isFailure)

    // Active PDF file is protected from pruning, and coach_documents/ is NEVER touched
    com.example.ui.components.ActivePdfRegistry.clearForTest()
    val reportsDir = ProfileDocumentStorage.centerReportsDir(context.filesDir, centerA)
    val docsDir = File(context.filesDir, "coach_documents/$centerA").apply { mkdirs() }
    val userDoc = File(docsDir, "important_cert.pdf").apply { writeText("%PDF-1.4") }
    reportsDir.listFiles()?.forEach { it.delete() }
    val created = (0 until 23).map { idx ->
      File(reportsDir, "report_old_$idx.pdf").apply {
        writeText("%PDF-1.4")
        setLastModified(1_700_000_000_000L + idx * 1000L)
      }
    }
    val pinnedOld = created.first()
    com.example.ui.components.ActivePdfRegistry.markActive(pinnedOld)
    support.pruneCenterReports(reportsDir, maxRetained = 20)
    assertTrue("Active open PDF must never be deleted during pruning", pinnedOld.exists())
    assertTrue("User documents must never be touched during pruning", userDoc.exists())
    val remaining = reportsDir.listFiles { f -> f.isFile && f.extension.equals("pdf", ignoreCase = true) }.orEmpty()
    assertEquals(21, remaining.size) // 20 newest + 1 pinned older active file
    com.example.ui.components.ActivePdfRegistry.clearForTest()
  }

  @Test
  fun structuredCvTemplate_has4Kpis_nonEmpty2ColFields_tables_andOptionalFinancialSummary() {
    val arStrings = localizedStrings(AppLanguage.AR)
    val stuItem = sampleStudentItem()
    val studentReport =
      AttendancePdfReportGenerator.buildStudentComprehensiveReport(
        academyName = "YAVUZ27",
        centerId = centerA,
        student = stuItem,
        generalLogs = emptyList(),
        courseRecords = emptyList(),
        attendanceAudits = emptyList(),
        notes = emptyList(),
        noteAudits = emptyList(),
        language = AppLanguage.AR,
        currencySymbol = "TRY",
        strings = arStrings,
        includeFinancials = false,
        options = CvExportOptions(),
        viewerRole = UserRole.MANAGER,
      )
    assertEquals(4, studentReport.cvHeader!!.kpis.size)
    assertTrue(studentReport.infoFields.all { it.value.isNotBlank() })
    assertTrue(studentReport.tables.isNotEmpty())
    assertNull(studentReport.financialSummary)

    val managerFinReport =
      AttendancePdfReportGenerator.buildStudentComprehensiveReport(
        academyName = "YAVUZ27",
        centerId = centerA,
        student = stuItem,
        generalLogs = emptyList(),
        courseRecords = emptyList(),
        attendanceAudits = emptyList(),
        notes = emptyList(),
        noteAudits = emptyList(),
        language = AppLanguage.AR,
        currencySymbol = "TRY",
        strings = arStrings,
        includeFinancials = true,
        options = CvExportOptions(includeFinancials = true),
        viewerRole = UserRole.MANAGER,
      )
    assertNotNull(managerFinReport.financialSummary)
    assertTrue(AttendancePdfReportGenerator.countStructuredPdfPages(managerFinReport) >= 1)
  }
}
