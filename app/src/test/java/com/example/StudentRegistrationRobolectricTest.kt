package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.SampleAcademyData
import com.example.data.local.AcademyDatabase
import com.example.data.local.AcademyEntity
import com.example.data.local.CoachEntity
import com.example.data.local.CourseEntity
import com.example.data.local.TrainingGroupEntity
import com.example.data.repository.OfflineFirstAcademyRepository
import com.example.data.repository.StudentRegistrationValidationException
import com.example.domain.PasswordSecurity
import com.example.domain.RegistrationDateCalculator
import com.example.domain.RegistrationValidationError
import com.example.model.CourseDiscipline
import com.example.model.GuardianRelation
import com.example.model.LogoPreset
import com.example.model.PaymentMethod
import com.example.model.StudentGender
import com.example.model.StudentRegistrationRequest
import com.example.model.SubscriptionDuration
import com.example.model.TransactionType
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class StudentRegistrationRobolectricTest {

  private lateinit var context: Context
  private lateinit var tempDir: File
  private lateinit var dbFile: File
  private lateinit var db: AcademyDatabase
  private lateinit var repository: OfflineFirstAcademyRepository

  private val refTodayIso = "2026-12-04"

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    tempDir = File(context.cacheDir, "reg_test_${System.nanoTime()}").apply { mkdirs() }
    dbFile = File(tempDir, "test_reg.db")
    db = openFileDatabase()
    repository = OfflineFirstAcademyRepository(db)
  }

  @After
  fun tearDown() {
    if (db.isOpen) db.close()
    tempDir.deleteRecursively()
  }

  private fun openFileDatabase(): AcademyDatabase =
    Room.databaseBuilder(context, AcademyDatabase::class.java, dbFile.absolutePath)
      .allowMainThreadQueries()
      .build()

  private fun buildFullRequest(
    nationalId: String = "99887766551",
    birthDateIso: String = "2009-05-10",
    courseId: String = "crs_001",
    groupId: String = "grp_001",
    coachId: String = "cch_001",
    duration: SubscriptionDuration = SubscriptionDuration.THREE_MONTHS,
    price: Int = 6000,
    paid: Int = 2500,
    guardianConsent: Boolean = true,
  ): StudentRegistrationRequest =
    StudentRegistrationRequest(
      centerId = SampleAcademyData.DEFAULT_CENTER_ID,
      fullName = "خالد وليد الحسن",
      fatherName = "وليد الحسن",
      motherName = "فاطمة علي",
      birthDateIso = birthDateIso,
      gender = StudentGender.MALE,
      nationalId = nationalId,
      nationality = "سوري",
      photoUri = "file:///mock/photo.jpg",
      primaryPhone = "05341112233",
      secondaryPhone = "05349998877",
      email = "khaled@example.com",
      country = "تركيا",
      city = "إسطنبول",
      district = "باشاك شهير",
      streetAddress = "شارع النصر مبنى 12",
      guardianName = "وليد الحسن",
      guardianRelation = GuardianRelation.FATHER,
      guardianPhone = "05325554411",
      emergencyContactName = "أحمد الحسن",
      emergencyContactPhone = "05332221100",
      guardianConsentConfirmed = guardianConsent,
      courseId = courseId,
      groupId = groupId,
      beltOrLevel = "الحزام الأصفر",
      coachId = coachId,
      trainingStartDateIso = refTodayIso,
      priorSportsExperience = "سنة واحدة في اللياقة",
      athleticGoalsNotes = "الاستعداد لبطولة إسطنبول",
      temporaryPassword = PasswordSecurity.generateTemporaryPassword(),
      mustChangePassword = true,
      subscriptionDuration = duration,
      subscriptionStartDateIso = refTodayIso,
      subscriptionPrice = price,
      paidAmount = paid,
      currencySymbol = "₺",
      paymentMethod = PaymentMethod.CARD,
      subscriptionNotes = "دفعة أولى بالبطاقة",
    )

  @Test
  fun calculateAge_computesAccurateYearsAndValidatesBounds() {
    assertEquals(17, RegistrationDateCalculator.calculateAge("2008-12-05", refTodayIso))
    assertEquals(18, RegistrationDateCalculator.calculateAge("2008-12-04", refTodayIso))
    assertEquals(22, RegistrationDateCalculator.calculateAge("2004-03-10", refTodayIso))
    assertNull(RegistrationDateCalculator.calculateAge("2025-02-30", refTodayIso))
    assertNull(RegistrationDateCalculator.calculateAge("2028-01-01", refTodayIso))
    assertNull(RegistrationDateCalculator.calculateAge("not-a-date", refTodayIso))
  }

  @Test
  fun subscriptionEndDate_andRemainingBalance_calculateAccurately() {
    assertEquals(
      "2027-01-04",
      RegistrationDateCalculator.calculateSubscriptionEndDate("2026-12-04", SubscriptionDuration.ONE_MONTH),
    )
    assertEquals(
      "2027-03-04",
      RegistrationDateCalculator.calculateSubscriptionEndDate("2026-12-04", SubscriptionDuration.THREE_MONTHS),
    )
    assertEquals(
      "2027-06-04",
      RegistrationDateCalculator.calculateSubscriptionEndDate("2026-12-04", SubscriptionDuration.SIX_MONTHS),
    )
    assertEquals(
      "2027-12-04",
      RegistrationDateCalculator.calculateSubscriptionEndDate("2026-12-04", SubscriptionDuration.TWELVE_MONTHS),
    )
  }

  @Test
  fun registerStudent_fullData_persistsHashedCredentialsLinksAndSinglePayment() = runBlocking {
    repository.ensureSeeded()
    val request = buildFullRequest()

    val result = repository.registerStudent(request, referenceDateIso = refTodayIso).getOrThrow()

    assertEquals(17, result.computedAge)
    assertEquals("99887766551", result.username)
    assertEquals(6000, result.subscriptionPrice)
    assertEquals(2500, result.paidAmount)
    assertEquals(3500, result.remainingAmount)
    assertEquals("2027-03-04", result.subscriptionEndDateIso)
    assertNotNull(result.transactionId)

    val snapshot =
      repository.observeCenterSnapshot(
        centerId = SampleAcademyData.DEFAULT_CENTER_ID,
        activeStudentId = SampleAcademyData.DEFAULT_STUDENT_ID,
      ).first()

    val item = snapshot.students.first { it.id == result.studentId }
    assertEquals("خالد وليد الحسن", item.name.ar)
    assertEquals("وليد الحسن", item.student.fatherName)
    assertEquals("فاطمة علي", item.student.motherName)
    assertEquals("99887766551", item.student.nationalId)
    assertEquals("crs_001", item.primaryCourse?.courseId)
    assertEquals("grp_001", item.primaryGroup?.groupId)
    assertEquals("cch_001", item.primaryCoach?.coachId)
    assertEquals(6000, item.latestSubscription?.amount)
    assertEquals(2500, item.paidAmount)
    assertEquals(3500, item.remainingAmount)
    assertEquals("2027-03-04", item.latestSubscription?.endDateIso)
    assertEquals(PaymentMethod.CARD, item.latestSubscription?.paymentMethod)

    // Verify password is NEVER stored in plaintext and verifies properly via PBKDF2 hash + salt
    val user = item.accountUser
    assertNotNull(user)
    assertTrue(user!!.mustChangePassword)
    assertEquals("99887766551", user.username)
    val userEntity = db.coreDao().getUser(SampleAcademyData.DEFAULT_CENTER_ID, user.userId)
    assertNotNull(userEntity)
    assertNotEquals(request.temporaryPassword, userEntity!!.passwordHash)
    assertFalse(userEntity.passwordHash.contains(request.temporaryPassword))
    assertTrue(
      PasswordSecurity.verifyPassword(
        rawPassword = request.temporaryPassword,
        saltBase64 = userEntity.passwordSalt,
        expectedHashBase64 = userEntity.passwordHash,
      ),
    )

    // Verify exactly ONE FinancialTransaction exists for this student & equals paidAmount (not total price)
    val studentTxs = snapshot.transactions.filter { it.studentId == result.studentId }
    assertEquals(1, studentTxs.size)
    assertEquals(result.transactionId, studentTxs.single().transactionId)
    assertEquals(TransactionType.INCOME, studentTxs.single().type)
    assertEquals(2500, studentTxs.single().amount)
  }

  @Test
  fun registerStudent_withoutOptionalFields_andZeroPaid_succeedsWithoutIncomeTransaction() =
    runBlocking {
      repository.ensureSeeded()
      val adultZeroPaid =
        StudentRegistrationRequest(
          centerId = SampleAcademyData.DEFAULT_CENTER_ID,
          fullName = "سامي ناصر الدوسري",
          fatherName = "ناصر",
          motherName = "مريم",
          birthDateIso = "2000-01-15",
          gender = StudentGender.MALE,
          nationalId = "88776655443",
          nationality = "سعودي",
          photoUri = null,
          primaryPhone = "05328887766",
          secondaryPhone = "",
          email = "",
          country = "تركيا",
          city = "إسطنبول",
          district = "الفاتح",
          streetAddress = "شارع فوزي باشا 8",
          guardianName = "",
          guardianRelation = null,
          guardianPhone = "",
          emergencyContactName = "فهد الدوسري",
          emergencyContactPhone = "05337776655",
          guardianConsentConfirmed = false,
          courseId = "crs_002",
          groupId = "grp_002",
          beltOrLevel = "مبتدئ",
          coachId = "cch_002",
          trainingStartDateIso = refTodayIso,
          priorSportsExperience = "",
          athleticGoalsNotes = "",
          temporaryPassword = PasswordSecurity.generateTemporaryPassword(),
          mustChangePassword = true,
          subscriptionDuration = SubscriptionDuration.ONE_MONTH,
          subscriptionStartDateIso = refTodayIso,
          subscriptionPrice = 2000,
          paidAmount = 0,
          currencySymbol = "₺",
          paymentMethod = PaymentMethod.CASH,
          subscriptionNotes = "",
        )

      val result = repository.registerStudent(adultZeroPaid, referenceDateIso = refTodayIso).getOrThrow()
      assertEquals(26, result.computedAge)
      assertEquals(0, result.paidAmount)
      assertEquals(2000, result.remainingAmount)
      assertNull(result.transactionId)

      val snapshot =
        repository.observeCenterSnapshot(
          centerId = SampleAcademyData.DEFAULT_CENTER_ID,
          activeStudentId = SampleAcademyData.DEFAULT_STUDENT_ID,
        ).first()
      assertTrue(snapshot.transactions.none { it.studentId == result.studentId })
      val saved = snapshot.students.first { it.id == result.studentId }
      assertEquals(2000, saved.remainingAmount)
      assertEquals(0, saved.paidAmount)
    }

  @Test
  fun registerStudent_duplicateNationalIdInSameCenter_failsAtomicallyWithoutPartialData() =
    runBlocking {
      repository.ensureSeeded()
      repository.registerStudent(buildFullRequest(nationalId = "11223344556"), refTodayIso).getOrThrow()

      val beforeSnapshot =
        repository.observeCenterSnapshot(
          centerId = SampleAcademyData.DEFAULT_CENTER_ID,
          activeStudentId = SampleAcademyData.DEFAULT_STUDENT_ID,
        ).first()
      val studentCountBefore = beforeSnapshot.students.size
      val txCountBefore = beforeSnapshot.transactions.size
      val subCountBefore = beforeSnapshot.subscriptions.size
      val userCountBefore = beforeSnapshot.users.size

      val dupAttempt =
        repository.registerStudent(
          buildFullRequest(nationalId = "11223344556").copy(fullName = "اسم مختلف"),
          refTodayIso,
        )
      assertTrue(dupAttempt.isFailure)
      val ex = dupAttempt.exceptionOrNull() as StudentRegistrationValidationException
      assertTrue(RegistrationValidationError.DuplicateNationalId in ex.errors)

      val afterSnapshot =
        repository.observeCenterSnapshot(
          centerId = SampleAcademyData.DEFAULT_CENTER_ID,
          activeStudentId = SampleAcademyData.DEFAULT_STUDENT_ID,
        ).first()
      assertEquals(studentCountBefore, afterSnapshot.students.size)
      assertEquals(txCountBefore, afterSnapshot.transactions.size)
      assertEquals(subCountBefore, afterSnapshot.subscriptions.size)
      assertEquals(userCountBefore, afterSnapshot.users.size)

      // Verify same national ID IS allowed in a separate isolated centerId
      val secondCenter = "ctr_second_center_2"
      db.coreDao().upsertAcademy(
        AcademyEntity(
          centerId = secondCenter,
          nameAr = "مركز ثان",
          nameTr = "İkinci Merkez",
          taglineAr = "ت",
          taglineTr = "t",
          cityAr = "أنقرة",
          cityTr = "Ankara",
          phone = "05550000000",
          currencySymbol = "₺",
          logoPreset = LogoPreset.EMBLEM_CREST,
          customLogoUri = null,
        ),
      )
      db.coreDao().upsertCoach(
        CoachEntity("cch_2_1", secondCenter, null, "كابتن", "Antrenör", CourseDiscipline.BOXING, "05551112233"),
      )
      db.coreDao().upsertCourse(
        CourseEntity("crs_2_1", secondCenter, "ملاكمة", "Boks", CourseDiscipline.BOXING, "cch_2_1", "عام", "Genel", "السبت", "Cmt", 20, 1500),
      )
      db.coreDao().upsertTrainingGroup(
        TrainingGroupEntity("grp_2_1", secondCenter, "crs_2_1", "cch_2_1", "مجموعة 1", "Grup 1", "السبت", "Cmt", 20),
      )
      val otherCenterAttempt =
        repository.registerStudent(
          buildFullRequest(
            nationalId = "11223344556",
            courseId = "crs_2_1",
            groupId = "grp_2_1",
            coachId = "cch_2_1",
          ).copy(centerId = secondCenter),
          refTodayIso,
        )
      assertTrue(otherCenterAttempt.isSuccess)
    }

  @Test
  fun registerStudent_rejectsGroupNotBelongingToSelectedCourse() = runBlocking {
    repository.ensureSeeded()
    // crs_001 paired intentionally with grp_002 (which belongs to crs_002!)
    val badGroupReq = buildFullRequest(courseId = "crs_001", groupId = "grp_002")
    val result = repository.registerStudent(badGroupReq, refTodayIso)
    assertTrue(result.isFailure)
    val ex = result.exceptionOrNull() as StudentRegistrationValidationException
    assertTrue(RegistrationValidationError.InvalidGroupForCourse in ex.errors)
  }

  @Test
  fun registeredStudent_persistsAcrossAppRestart_andEditableWithoutMutatingHistory() =
    runBlocking {
      repository.ensureSeeded()
      val reg =
        repository.registerStudent(
          buildFullRequest(nationalId = "55443322119", price = 3000, paid = 1500),
          refTodayIso,
        ).getOrThrow()

      // Simulate full app restart by closing & reopening Room database on same file
      db.close()
      db = openFileDatabase()
      repository = OfflineFirstAcademyRepository(db)

      val reopenedSnapshot =
        repository.observeCenterSnapshot(
          centerId = SampleAcademyData.DEFAULT_CENTER_ID,
          activeStudentId = SampleAcademyData.DEFAULT_STUDENT_ID,
        ).first()

      val reloaded = reopenedSnapshot.students.first { it.id == reg.studentId }
      assertEquals("خالد وليد الحسن", reloaded.name.ar)
      assertEquals("crs_001", reloaded.primaryCourse?.courseId)
      assertEquals("grp_001", reloaded.primaryGroup?.groupId)
      assertEquals(1500, reloaded.paidAmount)
      assertEquals(1500, reloaded.remainingAmount)

      // Edit student profile and verify historical financial snapshot stays unchanged
      val managerActor = com.example.model.SessionActor("usr_mgr_test", com.example.model.UserRole.MANAGER, SampleAcademyData.DEFAULT_CENTER_ID, null, "المدير")
      repository.updateFullStudent(
        managerActor,
        reloaded.student.copy(
          name = com.example.model.BilingualText("خالد الحسن المعدل", "Halid Güncel"),
          city = "بورصة",
        ),
      ).getOrThrow()

      val afterEdit =
        repository.observeCenterSnapshot(
          centerId = SampleAcademyData.DEFAULT_CENTER_ID,
          activeStudentId = SampleAcademyData.DEFAULT_STUDENT_ID,
        ).first()
      val updatedStudent = afterEdit.students.first { it.id == reg.studentId }
      assertEquals("خالد الحسن المعدل", updatedStudent.name.ar)
      assertEquals("بورصة", updatedStudent.student.city)

      val historicalTx = afterEdit.transactions.first { it.transactionId == reg.transactionId }
      assertEquals("خالد وليد الحسن", historicalTx.studentNameSnapshot?.ar)
    }

  @Test
  fun editPersonalData_recomputesAge_syncsUserAndPreservesAttendanceSubscriptionAndFinanceHistory() =
    runBlocking {
      repository.ensureSeeded()
      val reg =
        repository.registerStudent(
          buildFullRequest(
            nationalId = "33445566778",
            birthDateIso = "2007-05-10",
            price = 4000,
            paid = 1500,
          ),
          refTodayIso,
        ).getOrThrow()

      // Record an attendance record with original student name snapshot
      db.operationsDao().upsertAttendanceRecord(
        com.example.data.local.AttendanceRecordEntity(
          recordId = "att_hist_01",
          centerId = SampleAcademyData.DEFAULT_CENTER_ID,
          studentId = reg.studentId,
          courseId = "crs_001",
          sessionId = "ses_001",
          dateIso = refTodayIso,
          status = com.example.model.AttendanceStatus.PRESENT,
          checkInTime = "18:45",
          checkOutTime = null,
          studentNameSnapshotAr = "خالد وليد الحسن",
          studentNameSnapshotTr = "خالد وليد الحسن",
          courseTitleSnapshotAr = "كيك بوكسينغ متقدم",
          courseTitleSnapshotTr = "İleri Kickboks",
          recordedAtEpochMs = 1_796_370_000_000L,
        ),
      )

      val beforeSnapshot =
        repository.observeCenterSnapshot(
          centerId = SampleAcademyData.DEFAULT_CENTER_ID,
          activeStudentId = reg.studentId,
        ).first()
      val original = beforeSnapshot.students.first { it.id == reg.studentId }
      val originalUser = original.accountUser!!
      val originalSub = original.latestSubscription!!

      // Update ALL 8 personal info fields (name, father, mother, birthDate, gender, nationalId, nationality, photo)
      val editedStudent =
        original.student.copy(
          name = com.example.model.BilingualText("رائد علي الحسن", "Raed Ali Hasan"),
          fatherName = "علي الحسن",
          motherName = "ريم السالم",
          birthDateIso = "2002-04-10",
          gender = StudentGender.FEMALE,
          nationalId = "66778899001",
          nationality = "SYR",
          photoUri = "file:///internal/students/${reg.studentId}.jpg",
        )
      val originalUserEntity = db.coreDao().getUser(SampleAcademyData.DEFAULT_CENTER_ID, originalUser.userId)!!
      val managerActor = com.example.model.SessionActor("usr_mgr_test", com.example.model.UserRole.MANAGER, SampleAcademyData.DEFAULT_CENTER_ID, null, "المدير")
      repository.updateFullStudent(managerActor, editedStudent).getOrThrow()

      // Reopen DB to prove full Room persistence
      db.close()
      db = openFileDatabase()
      repository = OfflineFirstAcademyRepository(db)

      val afterSnapshot =
        repository.observeCenterSnapshot(
          centerId = SampleAcademyData.DEFAULT_CENTER_ID,
          activeStudentId = reg.studentId,
        ).first()
      val updated = afterSnapshot.students.first { it.id == reg.studentId }

      // Immutable studentId & updated personal fields
      assertEquals(reg.studentId, updated.student.studentId)
      assertEquals("رائد علي الحسن", updated.student.name.ar)
      assertEquals("Raed Ali Hasan", updated.student.name.tr)
      assertEquals("علي الحسن", updated.student.fatherName)
      assertEquals("ريم السالم", updated.student.motherName)
      assertEquals("2002-04-10", updated.student.birthDateIso)
      assertEquals(
        RegistrationDateCalculator.calculateAge("2002-04-10")!!,
        updated.student.age,
      )
      assertEquals(StudentGender.FEMALE, updated.student.gender)
      assertEquals("66778899001", updated.student.nationalId)
      assertEquals("SYR", updated.student.nationality)
      assertEquals("file:///internal/students/${reg.studentId}.jpg", updated.student.photoUri)

      // Linked User username & displayName synced, credentials intact
      val syncedUser = updated.accountUser!!
      assertEquals(originalUser.userId, syncedUser.userId)
      assertEquals("66778899001", syncedUser.username)
      val syncedUserEntity = db.coreDao().getUser(SampleAcademyData.DEFAULT_CENTER_ID, syncedUser.userId)!!
      assertEquals(originalUserEntity.passwordHash, syncedUserEntity.passwordHash)
      assertEquals(originalUserEntity.passwordSalt, syncedUserEntity.passwordSalt)
      assertEquals(originalUser.mustChangePassword, syncedUser.mustChangePassword)

      // Historical attendance, subscription, transaction & enrollment preserved untouched
      val attAfter =
        afterSnapshot.attendance.first { it.studentId == reg.studentId }
      assertEquals("خالد وليد الحسن", attAfter.studentNameSnapshot.ar)
      assertEquals(com.example.model.AttendanceStatus.PRESENT, attAfter.status)

      val subAfter = afterSnapshot.subscriptions.first { it.subscriptionId == originalSub.subscriptionId }
      assertEquals("خالد وليد الحسن", subAfter.studentNameSnapshot.ar)
      assertEquals(4000, subAfter.amount)
      assertEquals(1500, subAfter.paidAmount)
      assertEquals(originalSub.endDateIso, subAfter.endDateIso)

      val txAfter = afterSnapshot.transactions.first { it.transactionId == reg.transactionId }
      assertEquals("خالد وليد الحسن", txAfter.studentNameSnapshot?.ar)
      assertEquals(1500, txAfter.amount)

      val enrollmentAfter = afterSnapshot.enrollments.first { it.studentId == reg.studentId }
      assertEquals("crs_001", enrollmentAfter.courseId)
      assertEquals("grp_001", enrollmentAfter.groupId)
    }

  @Test
  fun editPersonalData_rejectsMalformedDuplicateNationalId_andInvalidBirthDate() = runBlocking {
    repository.ensureSeeded()
    val first = repository.registerStudent(buildFullRequest(nationalId = "77112233445"), refTodayIso).getOrThrow()
    val second = repository.registerStudent(buildFullRequest(nationalId = "77112233446"), refTodayIso).getOrThrow()

    val snap =
      repository.observeCenterSnapshot(
        centerId = SampleAcademyData.DEFAULT_CENTER_ID,
        activeStudentId = first.studentId,
      ).first()
    val firstStudent = snap.students.first { it.id == first.studentId }.student
    val secondStudent = snap.students.first { it.id == second.studentId }.student

    val managerActor = com.example.model.SessionActor("usr_mgr_test", com.example.model.UserRole.MANAGER, SampleAcademyData.DEFAULT_CENTER_ID, null, "المدير")
    // Reject <11, >11, letters, spaces
    for (badNatId in listOf("7711223344", "771122334455", "7711223344a", "77112 33445")) {
      val badRes = repository.updateFullStudent(managerActor, firstStudent.copy(nationalId = badNatId))
      assertTrue("Expected failure for $badNatId", badRes.isFailure)
      val err = badRes.exceptionOrNull() as StudentRegistrationValidationException
      assertTrue(RegistrationValidationError.InvalidNationalId in err.errors)
    }

    // Reject duplicate National ID belonging to another student in same centerId
    val dupRes = repository.updateFullStudent(managerActor, firstStudent.copy(nationalId = "77112233446"))
    assertTrue(dupRes.isFailure)
    val dupErr = dupRes.exceptionOrNull() as StudentRegistrationValidationException
    assertTrue(RegistrationValidationError.DuplicateNationalId in dupErr.errors)

    // Reject invalid birth date
    val badDateRes = repository.updateFullStudent(managerActor, firstStudent.copy(birthDateIso = "2025-02-30"))
    assertTrue(badDateRes.isFailure)
    val dateErr = badDateRes.exceptionOrNull() as StudentRegistrationValidationException
    assertTrue(RegistrationValidationError.InvalidBirthDate in dateErr.errors)

    // Verify keeping own National ID succeeds when editing fatherName
    assertTrue(
      repository.updateFullStudent(managerActor, secondStudent.copy(fatherName = "أب محدث")).isSuccess,
    )
  }
}
