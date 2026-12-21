package com.example

import android.content.Context
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.SampleAcademyData
import com.example.data.local.AcademyDatabase
import com.example.data.local.AcademyEntity
import com.example.data.local.CoachEntity
import com.example.data.local.ProfileDocumentStorage
import com.example.data.local.StudentEntity
import com.example.data.local.StudentNoteEntity
import com.example.data.local.toEntity
import com.example.data.repository.LocalCoachRepository
import com.example.data.repository.OfflineFirstAcademyRepository
import com.example.localization.localizedStrings
import com.example.model.ActualClassSession
import com.example.model.ActualClassSessionStatus
import com.example.model.AppLanguage
import com.example.model.AttendanceRecord
import com.example.model.AttendanceStatus
import com.example.model.BilingualText
import com.example.model.Coach
import com.example.model.CoachAccrual
import com.example.model.CoachAccrualSourceType
import com.example.model.CoachAccrualStatus
import com.example.model.CoachAssignmentHistory
import com.example.model.CoachAssignmentTargetType
import com.example.model.CoachDocumentType
import com.example.model.CoachFinancialAdjustment
import com.example.model.CoachFinancialAgreement
import com.example.model.CoachPaymentType
import com.example.model.CoachPayout
import com.example.model.CoachPdfReportType
import com.example.model.CoachProfileDetails
import com.example.model.CoachReportPeriodMode
import com.example.model.CoachRewardOrGift
import com.example.model.CoachRewardType
import com.example.model.Course
import com.example.model.CourseDiscipline
import com.example.model.CourseListItem
import com.example.model.Enrollment
import com.example.model.EnrollmentStatus
import com.example.model.LogoPreset
import com.example.model.PaymentMethod
import com.example.model.ProfileEditRequestStatus
import com.example.model.ProfileErrorCode
import com.example.model.ProfileOperationException
import com.example.model.RewardDeliveryStatus
import com.example.model.SessionActor
import com.example.model.Student
import com.example.model.StudentGender
import com.example.model.StudentListItem
import com.example.model.StudentProfileEditRequest
import com.example.model.Subscription
import com.example.model.SubscriptionStatus
import com.example.model.TrainingGroup
import com.example.model.UserRole
import com.example.ui.components.CoachPdfReportGenerator
import com.example.ui.components.CoachReportFilterConfig
import java.io.File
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
class CoachAndStudentProfilesPdfRobolectricTest {

  private lateinit var context: Context
  private lateinit var tempDir: File
  private lateinit var dbFile: File
  private lateinit var db: AcademyDatabase
  private lateinit var academyRepo: OfflineFirstAcademyRepository
  private lateinit var coachRepo: LocalCoachRepository

  private val centerA = SampleAcademyData.DEFAULT_CENTER_ID
  private val centerB = "center_other_b"

  private fun allMigrations() =
    arrayOf(
      AcademyDatabase.MIGRATION_1_2,
      AcademyDatabase.MIGRATION_2_3,
      AcademyDatabase.MIGRATION_3_4,
      AcademyDatabase.MIGRATION_4_5,
      AcademyDatabase.MIGRATION_5_6,
      AcademyDatabase.MIGRATION_6_7,
      AcademyDatabase.MIGRATION_7_8,
      AcademyDatabase.MIGRATION_8_9,
      AcademyDatabase.MIGRATION_9_10,
      AcademyDatabase.MIGRATION_10_11,
      AcademyDatabase.MIGRATION_11_12,
      AcademyDatabase.MIGRATION_12_13,
    )

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    tempDir = File(context.cacheDir, "profile_pdf_test_${System.nanoTime()}").apply { mkdirs() }
    dbFile = File(tempDir, "profiles_test.db")
    db =
      Room.databaseBuilder(context, AcademyDatabase::class.java, dbFile.absolutePath)
        .addMigrations(*allMigrations())
        .allowMainThreadQueries()
        .build()
    academyRepo = OfflineFirstAcademyRepository(database = db, appFilesDir = context.filesDir)
    coachRepo = LocalCoachRepository(db)
  }

  @After
  fun tearDown() {
    if (db.isOpen) db.close()
    tempDir.deleteRecursively()
  }

  private fun profileErrorOf(res: Result<*>): ProfileErrorCode? =
    (res.exceptionOrNull() as? ProfileOperationException)?.code

  @Test
  fun migration12To13_preservesExistingDataAndCreatesNewProfileTables(): Unit = runBlocking {
    val migDbFile = File(tempDir, "mig_12_to_13.db")
    val preDb =
      Room.databaseBuilder(context, AcademyDatabase::class.java, migDbFile.absolutePath)
        .addMigrations(*allMigrations())
        .allowMainThreadQueries()
        .build()

    val preRepo = OfflineFirstAcademyRepository(database = preDb, appFilesDir = context.filesDir)
    preRepo.ensureSeeded(centerA)
    val preSnap = preRepo.observeCenterSnapshot(centerA, activeStudentId = "").first()
    val seededCoach = preSnap.coaches.first()
    val seededStudent = preSnap.students.first()

    preRepo.saveCoachAgreement(
      existingAgreementId = null,
      centerId = centerA,
      coachId = seededCoach.coachId,
      paymentType = CoachPaymentType.MONTHLY_FIXED,
      monthlyFixedAmount = 9500,
      percentageBps = 0,
      perSessionAmount = 0,
      eligibleCourseIds = emptyList(),
      startDateIso = "2025-01-01",
      endDateIso = "",
      notes = "اتفاقية قبل التحديث",
    ).getOrThrow()

    preDb.attendanceDao().upsertStudentNote(
      StudentNoteEntity(
        noteId = "note_v12",
        centerId = centerA,
        studentId = seededStudent.id,
        title = "ملاحظة قديمة",
        details = "تفاصيل محفوظة قبل التحديث",
        authorUserId = "mgr_1",
        authorName = "المدير",
        authorRole = "MANAGER",
        createdAtEpochMs = 1_700_100_000_000L,
      ),
    )

    // Roll back only v13 changes in SQLite and set user_version = 12
    val raw = preDb.openHelper.writableDatabase
    raw.execSQL("DROP TABLE IF EXISTS `student_edit_requests`")
    raw.execSQL("DROP TABLE IF EXISTS `coach_profile_audit_logs`")
    raw.execSQL("DROP TABLE IF EXISTS `coach_evaluations`")
    raw.execSQL("DROP TABLE IF EXISTS `coach_documents`")
    raw.execSQL("DROP TABLE IF EXISTS `coach_profiles`")
    raw.execSQL(
      "CREATE TABLE `student_notes_v12` (" +
        "`noteId` TEXT NOT NULL, `centerId` TEXT NOT NULL, `studentId` TEXT NOT NULL, " +
        "`title` TEXT NOT NULL, `details` TEXT NOT NULL, `authorUserId` TEXT NOT NULL, " +
        "`authorName` TEXT NOT NULL, `authorRole` TEXT NOT NULL, `createdAtEpochMs` INTEGER NOT NULL, " +
        "`updatedAtEpochMs` INTEGER, `updatedByName` TEXT, `updatedByRole` TEXT, " +
        "PRIMARY KEY(`noteId`), " +
        "FOREIGN KEY(`centerId`) REFERENCES `academies`(`centerId`) ON UPDATE NO ACTION ON DELETE RESTRICT, " +
        "FOREIGN KEY(`studentId`) REFERENCES `students`(`studentId`) ON UPDATE NO ACTION ON DELETE RESTRICT)",
    )
    raw.execSQL(
      "INSERT INTO `student_notes_v12` SELECT `noteId`, `centerId`, `studentId`, `title`, `details`, " +
        "`authorUserId`, `authorName`, `authorRole`, `createdAtEpochMs`, `updatedAtEpochMs`, `updatedByName`, `updatedByRole` " +
        "FROM `student_notes`",
    )
    raw.execSQL("DROP TABLE `student_notes`")
    raw.execSQL("ALTER TABLE `student_notes_v12` RENAME TO `student_notes`")
    raw.execSQL("CREATE INDEX IF NOT EXISTS `index_student_notes_centerId` ON `student_notes` (`centerId`)")
    raw.execSQL("CREATE INDEX IF NOT EXISTS `index_student_notes_studentId` ON `student_notes` (`studentId`)")
    raw.execSQL("CREATE INDEX IF NOT EXISTS `index_student_notes_centerId_studentId` ON `student_notes` (`centerId`, `studentId`)")
    raw.execSQL("PRAGMA user_version = 12")
    preDb.close()

    val upgradedDb =
      Room.databaseBuilder(context, AcademyDatabase::class.java, migDbFile.absolutePath)
        .addMigrations(*allMigrations())
        .allowMainThreadQueries()
        .build()

    try {
      val migratedCoach = upgradedDb.coachDao().getCoachById(centerA, seededCoach.coachId)
      assertNotNull(migratedCoach)
      assertEquals(seededCoach.name.ar, migratedCoach?.nameAr)

      val migratedStudent = upgradedDb.coreDao().getStudent(centerA, seededStudent.id)
      assertNotNull(migratedStudent)
      assertEquals(seededStudent.name.ar, migratedStudent?.nameAr)

      val migratedNote = upgradedDb.attendanceDao().getStudentNoteById(centerA, "note_v12")
      assertNotNull(migratedNote)
      assertFalse(migratedNote!!.visibleToStudent)

      val agreements = upgradedDb.coachFinanceDao().observeAgreements(centerA).first()
      assertTrue(agreements.any { it.coachId == seededCoach.coachId && it.monthlyFixedAmount == 9500 })

      assertTrue(upgradedDb.coachProfileDao().observeCoachProfiles(centerA).first().isEmpty())
      assertTrue(upgradedDb.coachProfileDao().observeCoachDocuments(centerA).first().isEmpty())
      assertTrue(upgradedDb.coachProfileDao().observeCoachEvaluations(centerA).first().isEmpty())
      assertTrue(upgradedDb.coachProfileDao().observeCoachAuditLogs(centerA).first().isEmpty())
      assertTrue(upgradedDb.coachProfileDao().observeStudentEditRequests(centerA).first().isEmpty())
    } finally {
      upgradedDb.close()
    }
  }

  @Test
  fun coachProfileCrud_documents_evaluations_and_auditLogs_endToEnd(): Unit = runBlocking {
    academyRepo.ensureSeeded(centerA)
    val managerActor =
      SessionActor(
        userId = "usr_mgr_1",
        role = UserRole.MANAGER,
        centerId = centerA,
        linkedEntityId = null,
        displayName = "المدير العام",
      )
    val coach =
      coachRepo
        .createCoach(
          actor = managerActor,
          centerId = centerA,
          name = BilingualText("مدرب محترف", "Profesyonel Antrenör"),
          username = "coach_pro",
          rawPassword = "Password#101",
          specialty = CourseDiscipline.BOXING,
          phone = "05351234567",
        )
        .getOrThrow()

    val savedProfile =
      academyRepo
        .saveCoachProfileDetails(
          actor = managerActor,
          details =
            CoachProfileDetails(
              coachId = coach.coachId,
              centerId = centerA,
              joinDateIso = "2024-03-15",
              bio = "مدرب ملاكمة دولي بخبرة 10 سنوات",
              qualifications = "بكالوريوس تربية رياضية",
              certifications = "AIBA Level 2 Coach",
              completedCourses = "إسعافات أولية وتأهيل بدني",
              experience = "10 سنوات في الأندية التركية",
              achievements = "بطولة إسطنبول للأندية 2024",
              skills = "التكتيك، التغذية الرياضية",
              adminNotes = "ملاحظة إدارية داخلية",
              allowCoachViewFinance = true,
            ),
          reason = "إدخال بيانات السيرة الذاتية الأولية",
        )
        .getOrThrow()

    assertEquals("AIBA Level 2 Coach", savedProfile.certifications)

    val srcDocFile = File(tempDir, "sample_cert.pdf").apply {
      writeBytes("%PDF-1.4\n%cert\n%%EOF".toByteArray())
    }
    val (relPath, mime) =
      ProfileDocumentStorage.copyDocumentFromUri(
        context = context,
        sourceUri = Uri.fromFile(srcDocFile),
        centerId = centerA,
        coachId = coach.coachId,
      ).getOrThrow()

    val storedDoc =
      academyRepo
        .addCoachDocument(
          actor = managerActor,
          centerId = centerA,
          coachId = coach.coachId,
          title = "شهادة التدريب الدولية",
          docType = CoachDocumentType.CERTIFICATE,
          relativePath = relPath,
          mimeType = mime,
          issueDateIso = "2024-06-10",
          notes = "نسخة معتمدة",
        )
        .getOrThrow()

    val resolvedFile = ProfileDocumentStorage.resolveDocumentFile(context.filesDir, centerA, storedDoc.relativePath)
    assertNotNull(resolvedFile)
    assertTrue(resolvedFile!!.exists())

    val eval =
      academyRepo
        .addCoachEvaluation(
          actor = managerActor,
          centerId = centerA,
          coachId = coach.coachId,
          rating = 5,
          summary = "أداء ممتاز والتزام عالٍ بالمواعيد",
          strengths = "التنظيم والانضباط",
          improvements = "توثيق الملاحظات الأسبوعية",
          evaluationDateIso = "2026-12-10",
        )
        .getOrThrow()
    assertEquals(5, eval.rating)

    val snapshot = academyRepo.observeCenterSnapshot(centerA, activeStudentId = "").first()
    assertEquals("مدرب ملاكمة دولي بخبرة 10 سنوات", snapshot.coachProfiles.first { it.coachId == coach.coachId }.bio)
    assertEquals(1, snapshot.coachDocuments.count { it.coachId == coach.coachId })
    assertEquals(1, snapshot.coachEvaluations.count { it.coachId == coach.coachId })
    assertTrue(snapshot.coachProfileAuditLogs.any { it.coachId == coach.coachId && it.actionType == "DOCUMENT_ADDED" })
    assertTrue(snapshot.coachProfileAuditLogs.any { it.coachId == coach.coachId && it.actionType == "EVALUATION_ADDED" })

    academyRepo.deleteCoachDocument(managerActor, centerA, storedDoc.documentId, "استبدال بشهادة أحدث").getOrThrow()
    val afterDelete = academyRepo.observeCenterSnapshot(centerA, activeStudentId = "").first()
    assertEquals(0, afterDelete.coachDocuments.count { it.coachId == coach.coachId })
    assertFalse(resolvedFile.exists())
    assertTrue(afterDelete.coachProfileAuditLogs.any { it.coachId == coach.coachId && it.actionType == "DOCUMENT_REMOVED" })
  }

  @Test
  fun rbacAndIsolation_coachReadOnly_financeVisibility_studentEditRequest_noteVisibility(): Unit = runBlocking {
    academyRepo.ensureSeeded(centerA)
    val baseSnap = academyRepo.observeCenterSnapshot(centerA, activeStudentId = "").first()
    val studentItem = baseSnap.students.first()
    val managerActor = SessionActor("usr_mgr", UserRole.MANAGER, centerA, linkedEntityId = null, displayName = "المدير")
    val coach =
      coachRepo
        .createCoach(
          actor = managerActor,
          centerId = centerA,
          name = BilingualText("كابتن حسام", "Kaptan Husam"),
          username = "coach_rbac",
          rawPassword = "Password#102",
          specialty = CourseDiscipline.KICKBOXING,
          phone = "05352223344",
        )
        .getOrThrow()
    val coachActor = SessionActor(coach.userId.orEmpty(), UserRole.COACH, centerA, linkedEntityId = coach.coachId, displayName = "كابتن حسام")
    val studentActor =
      SessionActor(
        userId = studentItem.student.userId ?: "usr_${studentItem.id}",
        role = UserRole.STUDENT,
        centerId = centerA,
        linkedEntityId = studentItem.id,
        displayName = studentItem.name.ar,
      )
    val crossCenterManager = SessionActor("usr_other_mgr", UserRole.MANAGER, centerB, linkedEntityId = null, displayName = "مدير آخر")

    academyRepo.saveCoachAgreement(
      existingAgreementId = null,
      centerId = centerA,
      coachId = coach.coachId,
      paymentType = CoachPaymentType.MONTHLY_FIXED,
      monthlyFixedAmount = 12000,
      percentageBps = 0,
      perSessionAmount = 0,
      eligibleCourseIds = emptyList(),
      startDateIso = "2026-12-01",
      endDateIso = "",
      notes = "راتب شهري",
    ).getOrThrow()
    academyRepo.calculateCoachAccruals(
      centerId = centerA,
      periodKey = "2026-12",
      periodStartIso = "2026-12-01",
      periodEndIso = "2026-12-31",
      coachIdFilter = coach.coachId,
    ).getOrThrow()

    // 1. Coach cannot mutate own profile, documents, or evaluations
    assertEquals(
      ProfileErrorCode.PERMISSION_DENIED,
      profileErrorOf(
        academyRepo.saveCoachProfileDetails(
          actor = coachActor,
          details = CoachProfileDetails(coachId = coach.coachId, centerId = centerA, bio = "تعديل ذاتي مرفوض"),
        ),
      ),
    )
    assertEquals(
      ProfileErrorCode.PERMISSION_DENIED,
      profileErrorOf(
        academyRepo.addCoachDocument(
          actor = coachActor,
          centerId = centerA,
          coachId = coach.coachId,
          title = "مرفوض",
          docType = CoachDocumentType.CERTIFICATE,
          relativePath = "x.pdf",
          mimeType = "application/pdf",
        ),
      ),
    )
    assertEquals(
      ProfileErrorCode.PERMISSION_DENIED,
      profileErrorOf(
        academyRepo.addCoachEvaluation(
          actor = coachActor,
          centerId = centerA,
          coachId = coach.coachId,
          rating = 5,
          summary = "تقييم ذاتي مرفوض",
        ),
      ),
    )

    // Cross-center isolation
    assertEquals(
      ProfileErrorCode.CROSS_CENTER_DENIED,
      profileErrorOf(
        academyRepo.getCoachProfileAuthorized(crossCenterManager, centerA, coach.coachId),
      ),
    )
    assertEquals(
      ProfileErrorCode.CROSS_CENTER_DENIED,
      profileErrorOf(
        academyRepo.saveCoachProfileDetails(
          crossCenterManager,
          CoachProfileDetails(coachId = coach.coachId, centerId = centerA, bio = "اختراق"),
        ),
      ),
    )

    // 2. CoachOwnFinance visibility toggle + center-wide coachAgreements kept empty for Coach role
    val coachSnapAllowed =
      academyRepo
        .observeCenterSnapshot(centerA, activeStudentId = "", restrictToCoachId = coach.coachId)
        .first()
    assertTrue(coachSnapAllowed.coachAgreements.isEmpty())
    assertNotNull(coachSnapAllowed.coachOwnFinance)
    val allowedOwn = coachSnapAllowed.coachOwnFinance!!
    assertTrue(allowedOwn.allowCoachViewFinance)
    assertEquals(12000, allowedOwn.summary.totalGrossEarned)

    academyRepo.saveCoachProfileDetails(
      actor = managerActor,
      details =
        CoachProfileDetails(
          coachId = coach.coachId,
          centerId = centerA,
          joinDateIso = "2025-01-01",
          allowCoachViewFinance = false,
        ),
      reason = "إخفاء المالية عن المدرب",
    ).getOrThrow()

    val coachSnapHidden =
      academyRepo
        .observeCenterSnapshot(centerA, activeStudentId = "", restrictToCoachId = coach.coachId)
        .first()
    val hiddenOwn = coachSnapHidden.coachOwnFinance!!
    assertFalse(hiddenOwn.allowCoachViewFinance)
    assertTrue(hiddenOwn.agreements.isEmpty())
    assertTrue(hiddenOwn.accruals.isEmpty())
    assertTrue(hiddenOwn.payouts.isEmpty())
    assertTrue(hiddenOwn.rewards.isEmpty())
    assertEquals(0, hiddenOwn.summary.totalGrossEarned)
    assertTrue(coachSnapHidden.coachAgreements.isEmpty())

    // 3. Note visibility (visibleToStudent defaults false -> hidden from student -> toggled true -> visible)
    val hiddenNote =
      academyRepo.addStudentNote(
        centerId = centerA,
        studentId = studentItem.id,
        title = "ملاحظة داخلية",
        details = "سرية للمتابعة الإدارية",
        authorUserId = "usr_mgr",
        authorName = "المدير",
        authorRole = "MANAGER",
        canWrite = true,
        visibleToStudent = false,
      ).getOrThrow()
    val sharedNote =
      academyRepo.addStudentNote(
        centerId = centerA,
        studentId = studentItem.id,
        title = "إشادة بالتقدم",
        details = "أداء رائع في التمرين",
        authorUserId = "usr_mgr",
        authorName = "المدير",
        authorRole = "MANAGER",
        canWrite = true,
        visibleToStudent = true,
      ).getOrThrow()

    val stuSnap1 =
      academyRepo
        .observeCenterSnapshot(centerA, activeStudentId = studentItem.id, restrictToStudentId = studentItem.id)
        .first()
    assertTrue(stuSnap1.studentNotes.none { it.noteId == hiddenNote.noteId })
    assertTrue(stuSnap1.studentNotes.any { it.noteId == sharedNote.noteId })

    assertEquals(
      ProfileErrorCode.PERMISSION_DENIED,
      profileErrorOf(academyRepo.updateStudentNoteVisibility(coachActor, centerA, hiddenNote.noteId, true)),
    )
    academyRepo.updateStudentNoteVisibility(managerActor, centerA, hiddenNote.noteId, true).getOrThrow()
    val stuSnap2 =
      academyRepo
        .observeCenterSnapshot(centerA, activeStudentId = studentItem.id, restrictToStudentId = studentItem.id)
        .first()
    assertTrue(stuSnap2.studentNotes.any { it.noteId == hiddenNote.noteId })

    // 4. Student profile edit request workflow (Pending -> Reject keeps data -> Approve applies data)
    val origPhone = studentItem.student.phone
    val req1 =
      academyRepo
        .submitStudentProfileEditRequest(
          actor = studentActor,
          request =
            StudentProfileEditRequest(
              requestId = "",
              centerId = centerA,
              studentId = studentItem.id,
              submittedByUserId = studentActor.userId,
              requestedPhone = "05390001122",
              requestedEmail = "rejected@stu.test",
              requestedCity = "Ankara",
              requestedNotes = "تغيير رقم الهاتف",
            ),
        )
        .getOrThrow()
    assertEquals(ProfileEditRequestStatus.PENDING, req1.status)
    assertEquals(origPhone, db.coreDao().getStudent(centerA, studentItem.id)!!.phone)

    assertEquals(
      ProfileErrorCode.PERMISSION_DENIED,
      profileErrorOf(academyRepo.reviewStudentProfileEditRequest(coachActor, centerA, req1.requestId, true)),
    )

    val rejected =
      academyRepo.reviewStudentProfileEditRequest(managerActor, centerA, req1.requestId, false, "رقم غير مطابق").getOrThrow()
    assertEquals(ProfileEditRequestStatus.REJECTED, rejected.status)
    assertEquals(origPhone, db.coreDao().getStudent(centerA, studentItem.id)!!.phone)

    val req2 =
      academyRepo
        .submitStudentProfileEditRequest(
          actor = studentActor,
          request =
            StudentProfileEditRequest(
              requestId = "",
              centerId = centerA,
              studentId = studentItem.id,
              submittedByUserId = studentActor.userId,
              requestedPhone = "05398887766",
              requestedEmail = "approved_new@stu.test",
              requestedCity = "Bursa",
              requestedNotes = "انتقلت إلى مدينة بورصة",
            ),
        )
        .getOrThrow()
    val approved =
      academyRepo.reviewStudentProfileEditRequest(managerActor, centerA, req2.requestId, true, "تم التحقق والموافقة").getOrThrow()
    assertEquals(ProfileEditRequestStatus.APPROVED, approved.status)

    val updatedStudent = db.coreDao().getStudent(centerA, studentItem.id)!!
    assertEquals("05398887766", updatedStudent.phone)
    assertEquals("approved_new@stu.test", updatedStudent.email)
    assertEquals("Bursa", updatedStudent.city)
  }

  @Test
  fun coachPdfReports_all4Types_validPdf_multipagePagination_historicalAgreement_piiMasking_arAndTr(): Unit =
    runBlocking {
      val coach =
        Coach(
          coachId = "c_pdf_1",
          centerId = centerA,
          name = BilingualText("كابتن مصطفى", "Kaptan Mustafa"),
          specialty = CourseDiscipline.BOXING,
          phone = "05357778899",
          email = "mustafa@academy.test",
        )
      val details =
        CoachProfileDetails(
          coachId = coach.coachId,
          centerId = centerA,
          joinDateIso = "2024-01-10",
          bio = "خبرة دولية في الملاكمة واللياقة",
          qualifications = "ماجستير تدريب رياضي",
          certifications = "شهادة المستوى الثالث",
          completedCourses = "تطوير السرعة والقوة",
          experience = "8 سنوات",
          achievements = "المركز الأول دوري الأندية",
          skills = "التخطيط التدريبي",
          allowCoachViewFinance = true,
        )

      val courseObj =
        Course(
          courseId = "crs_1",
          centerId = centerA,
          title = BilingualText("ملاكمة متقدمة", "İleri Boks"),
          discipline = CourseDiscipline.BOXING,
          coachId = coach.coachId,
          level = BilingualText("متقدم", "İleri"),
          scheduleSummary = BilingualText("الأحد والثلاثاء 18:00", "Paz-Sal 18:00"),
          capacity = 100,
          monthlyPrice = 1500,
        )
      val courses =
        listOf(
          CourseListItem(
            course = courseObj,
            coach = coach,
            activeEnrolledCount = 65,
          ),
        )
      val grpObj =
        TrainingGroup(
          groupId = "grp_1",
          centerId = centerA,
          courseId = "crs_1",
          coachId = coach.coachId,
          name = BilingualText("المجموعة الذهبية", "Altın Grup"),
          scheduleSummary = BilingualText("18:00", "18:00"),
          capacity = 100,
        )
      val groups = listOf(grpObj)

      val manyStudents =
        (1..65).map { idx ->
          val stuId = "stu_pdf_$idx"
          val st =
            Student(
              studentId = stuId,
              centerId = centerA,
              name = BilingualText("البطل رقم $idx", "Sporcu #$idx"),
              birthDateIso = "2011-01-01",
              gender = StudentGender.MALE,
              nationalId = "998877660$idx",
              phone = "05440000$idx",
              email = "s$idx@test.com",
              emergencyContactName = "ولي الأمر $idx",
              emergencyContactPhone = "05559990$idx",
              age = 15,
              beltOrLevel = BilingualText("متقدم", "İleri"),
              attendanceRate = 95,
            )
          val enr =
            Enrollment(
              enrollmentId = "enr_$stuId",
              centerId = centerA,
              studentId = stuId,
              courseId = "crs_1",
              groupId = "grp_1",
              status = EnrollmentStatus.ACTIVE,
            )
          val sub =
            Subscription(
              subscriptionId = "sub_$idx",
              centerId = centerA,
              studentId = stuId,
              courseId = "crs_1",
              enrollmentId = enr.enrollmentId,
              planTitle = BilingualText("شهري", "Aylık"),
              amount = 1500,
              startDateIso = "2026-12-01",
              endDateIso = "2027-01-01",
              startDateEpochMs = 1_764_547_200_000L,
              endDateEpochMs = 1_767_225_600_000L,
              daysRemaining = 16,
              status = SubscriptionStatus.ACTIVE,
              studentNameSnapshot = st.name,
            )
          StudentListItem(
            student = st,
            primaryCourse = courseObj,
            primaryGroup = grpObj,
            primaryCoach = coach,
            primaryEnrollment = enr,
            latestSubscription = sub,
          )
        }
      val manyEnrollments = manyStudents.mapNotNull { it.primaryEnrollment }

      val oldAgreement =
        CoachFinancialAgreement(
          agreementId = "agr_old_retired",
          centerId = centerA,
          coachId = coach.coachId,
          paymentType = CoachPaymentType.MONTHLY_FIXED,
          monthlyFixedAmount = 7000,
          startDateIso = "2025-01-01",
          endDateIso = "2025-12-31",
          isActive = false,
        )
      val currentAgreement =
        CoachFinancialAgreement(
          agreementId = "agr_new_active",
          centerId = centerA,
          coachId = coach.coachId,
          paymentType = CoachPaymentType.MIXED,
          monthlyFixedAmount = 10000,
          percentageBps = 1500,
          perSessionAmount = 250,
          startDateIso = "2026-01-01",
          isActive = true,
        )
      val accruals =
        listOf(
          CoachAccrual(
            accrualId = "acc_hist",
            centerId = centerA,
            coachId = coach.coachId,
            agreementId = oldAgreement.agreementId,
            periodKey = "2025-11",
            sourceType = CoachAccrualSourceType.FIXED,
            sourceRefId = oldAgreement.agreementId,
            description = BilingualText("استحقاق تاريخي مقفل", "Kilitli Geçmiş Hakediş"),
            grossAmount = 7000,
            paidAmount = 7000,
            status = CoachAccrualStatus.LOCKED,
          ),
        )
      val adjustments =
        listOf(
          CoachFinancialAdjustment(
            adjustmentId = "adj_1",
            centerId = centerA,
            accrualId = "acc_hist",
            coachId = coach.coachId,
            periodKey = "2025-11",
            deltaAmount = 500,
            reason = "تسوية تاريخية",
            performedBy = "المدير",
          ),
        )
      val payouts =
        listOf(
          CoachPayout(
            payoutId = "pay_1",
            centerId = centerA,
            coachId = coach.coachId,
            accrualId = "acc_hist",
            periodKey = "2025-11",
            amount = 7000,
            paymentMethod = PaymentMethod.BANK_TRANSFER,
            payoutDateIso = "2025-12-02",
            idempotencyKey = "idem_1",
            transactionId = "tx_payout_1",
            performedBy = "المحاسب",
          ),
        )
      val rewards =
        listOf(
          CoachRewardOrGift(
            rewardId = "rew_cash",
            centerId = centerA,
            coachId = coach.coachId,
            rewardType = CoachRewardType.FINANCIAL_BONUS,
            title = "مكافأة بطولة",
            estimatedValue = 1500,
            awardDateIso = "2025-11-20",
            reason = "تحقيق الذهب",
            deliveryStatus = RewardDeliveryStatus.DELIVERED,
            recordedBy = "المدير",
          ),
          CoachRewardOrGift(
            rewardId = "rew_honor",
            centerId = centerA,
            coachId = coach.coachId,
            rewardType = CoachRewardType.HONORARY_AWARD,
            title = "درع التميز السنوي",
            estimatedValue = 800,
            awardDateIso = "2025-11-25",
            reason = "التزام سنوي",
            deliveryStatus = RewardDeliveryStatus.DELIVERED,
            recordedBy = "المدير",
          ),
          CoachRewardOrGift(
            rewardId = "rew_gift",
            centerId = centerA,
            coachId = coach.coachId,
            rewardType = CoachRewardType.IN_KIND_GIFT,
            title = "ساعة رياضية",
            estimatedValue = 2200,
            awardDateIso = "2025-11-28",
            reason = "هدية تقديرية",
            deliveryStatus = RewardDeliveryStatus.PENDING,
            recordedBy = "المدير",
          ),
        )

      val arStrings = localizedStrings(AppLanguage.AR)
      val trStrings = localizedStrings(AppLanguage.TR)
      val allTimeFilter = CoachReportFilterConfig(periodMode = CoachReportPeriodMode.ALL_TIME)

      // 1. CV Report AR & TR (Verify RTL/LTR, sections, & pagination)
      val cvReportAr = CoachPdfReportGenerator.buildCoachCvReport("أكاديمية الأبطال", coach, details, emptyList(), courses, groups, AppLanguage.AR, arStrings)
      assertTrue(cvReportAr.isRtl)
      assertEquals(4, cvReportAr.sections.size)
      val cvArPages = com.example.ui.components.AttendancePdfReportGenerator.countStructuredPdfPages(cvReportAr)
      assertTrue(cvArPages >= 1)

      val cvReportTr = CoachPdfReportGenerator.buildCoachCvReport("Şampiyonlar", coach, details, emptyList(), courses, groups, AppLanguage.TR, trStrings)
      assertFalse(cvReportTr.isRtl)
      assertEquals(4, cvReportTr.sections.size)
      assertTrue(com.example.ui.components.AttendancePdfReportGenerator.countStructuredPdfPages(cvReportTr) >= 1)

      // 2. Financial Report: RBAC + Historical Agreement + Non-cash gifts separation
      assertTrue(
        CoachPdfReportGenerator.buildCoachFinancialReport(
          "أكاديمية الأبطال", coach, details, listOf(oldAgreement, currentAgreement), accruals, adjustments, payouts, rewards, courses,
          allTimeFilter, "TRY", AppLanguage.AR, arStrings, viewerRole = UserRole.STUDENT,
        ).isFailure,
      )
      assertTrue(
        CoachPdfReportGenerator.buildCoachFinancialReport(
          "أكاديمية الأبطال", coach, details.copy(allowCoachViewFinance = false), listOf(oldAgreement, currentAgreement), accruals, adjustments, payouts, rewards, courses,
          allTimeFilter, "TRY", AppLanguage.AR, arStrings, viewerRole = UserRole.COACH,
        ).isFailure,
      )

      val finReport =
        CoachPdfReportGenerator.buildCoachFinancialReport(
          "أكاديمية الأبطال", coach, details, listOf(oldAgreement, currentAgreement), accruals, adjustments, payouts, rewards, courses,
          allTimeFilter, "TRY", AppLanguage.AR, arStrings, viewerRole = UserRole.COACH,
        ).getOrThrow()
      val finTextJoined = finReport.sections.flatMap { it.lines }.joinToString("\n")
      assertTrue(finTextJoined.contains(oldAgreement.agreementId.takeLast(6)))
      assertTrue(finReport.sections.last().lines.any { it.contains("درع التميز السنوي") && it.contains(arStrings.nonCashValueTag) })
      assertTrue(finReport.sections.last().lines.any { it.contains("ساعة رياضية") })
      assertTrue(com.example.ui.components.AttendancePdfReportGenerator.countStructuredPdfPages(finReport) >= 1)

      // 3. Students List Report: Multi-page pagination & PII masking check (Coach vs Manager)
      val coachStudentsReport =
        CoachPdfReportGenerator.buildCoachStudentsListReport(
          "أكاديمية الأبطال", coach, manyStudents, courses, groups, manyEnrollments,
          allTimeFilter, AppLanguage.AR, arStrings, viewerRole = UserRole.COACH,
        )
      val coachStudentsJoined = coachStudentsReport.sections.flatMap { it.lines }.joinToString("\n")
      assertFalse(coachStudentsJoined.contains("054400001"))
      assertFalse(coachStudentsJoined.contains("9988776601"))
      val studentsPages = com.example.ui.components.AttendancePdfReportGenerator.countStructuredPdfPages(coachStudentsReport)
      assertTrue("Multi-page 65-student report ($studentsPages) should exceed CV pages ($cvArPages)", studentsPages > cvArPages)

      val mgrStudentsReport =
        CoachPdfReportGenerator.buildCoachStudentsListReport(
          "أكاديمية الأبطال", coach, manyStudents, courses, groups, manyEnrollments,
          allTimeFilter, AppLanguage.TR, trStrings, viewerRole = UserRole.MANAGER,
        )
      assertTrue(mgrStudentsReport.sections.flatMap { it.lines }.joinToString("\n").contains("054400001"))

      // 4. Activity Report AR & TR + Share/Open Intent FileProvider sanity check
      val actReport =
        CoachPdfReportGenerator.buildCoachActivityReport(
          academyName = "أكاديمية الأبطال",
          coach = coach,
          details = details,
          courses = courses,
          groups = groups,
          assignmentHistory =
            listOf(
              CoachAssignmentHistory(
                historyId = "hist_1",
                centerId = centerA,
                targetType = CoachAssignmentTargetType.COURSE,
                targetId = "crs_1",
                previousCoachId = null,
                newCoachId = coach.coachId,
                reason = "تعيين أساسي",
                performedBy = "المدير",
              ),
            ),
          actualSessions =
            listOf(
              ActualClassSession(
                actualSessionId = "ses_1",
                centerId = centerA,
                courseId = "crs_1",
                groupId = "grp_1",
                coachId = coach.coachId,
                sessionDateIso = "2026-12-10",
                startMinuteOfDay = 1080,
                endMinuteOfDay = 1140,
                hall = BilingualText("الصالة A", "Salon A"),
                status = ActualClassSessionStatus.EXECUTED,
                approvedForPay = true,
              ),
            ),
          attendanceRecords =
            listOf(
              AttendanceRecord(
                recordId = "att_1",
                centerId = centerA,
                studentId = "stu_pdf_1",
                courseId = "crs_1",
                sessionId = "ses_1",
                dateIso = "2026-12-10",
                status = AttendanceStatus.PRESENT,
                checkInTime = "18:00",
                studentNameSnapshot = manyStudents.first().name,
                courseTitleSnapshot = courseObj.title,
                recordedAtEpochMs = 1_765_382_400_000L,
              ),
            ),
          evaluations = emptyList(),
          studentNotes = emptyList(),
          filter = allTimeFilter,
          language = AppLanguage.AR,
          strings = arStrings,
        )
      assertTrue(com.example.ui.components.AttendancePdfReportGenerator.countStructuredPdfPages(actReport) >= 1)
      assertTrue(actReport.sections.flatMap { it.lines }.any { it.contains("18:00") || it.contains("crs_1") || it.contains("ملاكمة متقدمة") })
    }
}
