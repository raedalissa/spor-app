package com.example

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.SampleAcademyData
import com.example.data.local.AcademyDatabase
import com.example.data.preferences.AppPreferencesRepository
import com.example.data.repository.AuthException
import com.example.data.repository.AuthFailureReason
import com.example.data.repository.LocalSessionAuthRepository
import com.example.data.repository.OfflineFirstAcademyRepository
import com.example.data.repository.StudentRegistrationValidationException
import com.example.data.repository.UnconfiguredCloudSyncGateway
import com.example.domain.PasswordSecurity
import com.example.domain.RegistrationValidationError
import com.example.domain.RegistrationValidator
import com.example.model.GuardianRelation
import com.example.model.PaymentMethod
import com.example.model.StudentGender
import com.example.model.StudentRegistrationRequest
import com.example.model.SubscriptionDuration
import com.example.model.UserRole
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AuthAndIsolationRobolectricTest {

  private lateinit var context: Context
  private lateinit var tempDir: File
  private lateinit var dbFile: File
  private lateinit var prefsFile: File
  private lateinit var db: AcademyDatabase
  private lateinit var academyRepo: OfflineFirstAcademyRepository
  private lateinit var prefsRepo: AppPreferencesRepository
  private lateinit var authRepo: LocalSessionAuthRepository
  private lateinit var prefsScope: CoroutineScope

  private val refTodayIso = "2026-12-04"

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    tempDir = File(context.cacheDir, "auth_iso_test_${System.nanoTime()}").apply { mkdirs() }
    dbFile = File(tempDir, "auth_academy.db")
    prefsFile = File(tempDir, "auth_prefs.preferences_pb")
    db = openFileDatabase()
    academyRepo = OfflineFirstAcademyRepository(db)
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
      )
  }

  @After
  fun tearDown() {
    prefsScope.cancel()
    if (db.isOpen) db.close()
    tempDir.deleteRecursively()
  }

  private fun openFileDatabase(): AcademyDatabase =
    Room.databaseBuilder(context, AcademyDatabase::class.java, dbFile.absolutePath)
      .allowMainThreadQueries()
      .build()

  private fun sampleRegistration(
    nationalId: String = "12345678901",
    primaryPhone: String = "05341112233",
    secondaryPhone: String = "",
    guardianPhone: String = "05325554411",
    emergencyPhone: String = "05332221100",
    birthDateIso: String = "2009-05-10",
    guardianConsent: Boolean = true,
  ): StudentRegistrationRequest =
    StudentRegistrationRequest(
      centerId = SampleAcademyData.DEFAULT_CENTER_ID,
      fullName = "ياسر محمود العلي",
      fatherName = "محمود العلي",
      motherName = "سعاد حسن",
      birthDateIso = birthDateIso,
      gender = StudentGender.MALE,
      nationalId = nationalId,
      nationality = "تركي",
      photoUri = null,
      primaryPhone = primaryPhone,
      secondaryPhone = secondaryPhone,
      email = "",
      country = "تركيا",
      city = "إسطنبول",
      district = "باشاك شهير",
      streetAddress = "شارع السلام 4",
      guardianName = if (birthDateIso > "2008-12-04") "محمود العلي" else "",
      guardianRelation = if (birthDateIso > "2008-12-04") GuardianRelation.FATHER else null,
      guardianPhone = guardianPhone,
      emergencyContactName = "كريم العلي",
      emergencyContactPhone = emergencyPhone,
      guardianConsentConfirmed = guardianConsent,
      courseId = "crs_003",
      groupId = "grp_003",
      beltOrLevel = "مبتدئ",
      coachId = "cch_001",
      trainingStartDateIso = refTodayIso,
      priorSportsExperience = "",
      athleticGoalsNotes = "",
      temporaryPassword = PasswordSecurity.generateTemporaryPassword(),
      mustChangePassword = true,
      subscriptionDuration = SubscriptionDuration.ONE_MONTH,
      subscriptionStartDateIso = refTodayIso,
      subscriptionPrice = 1800,
      paidAmount = 1800,
      currencySymbol = "₺",
      paymentMethod = PaymentMethod.CASH,
      subscriptionNotes = "",
    )

  @Test
  fun strictValidation_enforcesExact11DigitNationalId_and10To11DigitPhones() = runBlocking {
    academyRepo.ensureSeeded()

    // National ID validator unit checks
    assertFalse(RegistrationValidator.isValidNationalId("1234567890")) // 10 digits
    assertFalse(RegistrationValidator.isValidNationalId("123456789012")) // 12 digits
    assertFalse(RegistrationValidator.isValidNationalId("1234567890a")) // letter
    assertFalse(RegistrationValidator.isValidNationalId(" 12345678901")) // leading space
    assertFalse(RegistrationValidator.isValidNationalId("123 456 78901")) // embedded spaces
    assertTrue(RegistrationValidator.isValidNationalId("12345678901"))

    // Phone validator unit checks
    assertFalse(RegistrationValidator.isValidPhone("123456789")) // 9 digits
    assertFalse(RegistrationValidator.isValidPhone("053411122334")) // 12 digits
    assertFalse(RegistrationValidator.isValidPhone("+90534111223")) // '+' symbol
    assertFalse(RegistrationValidator.isValidPhone("0534 111 22")) // spaces
    assertFalse(RegistrationValidator.isValidPhone("053411122a")) // letter
    assertTrue(RegistrationValidator.isValidPhone("5341112233")) // 10 digits
    assertTrue(RegistrationValidator.isValidPhone("05341112233")) // 11 digits

    // Repository rejects invalid National ID (10 digits, 12 digits, letters)
    for (badNatId in listOf("1234567890", "123456789012", "1234567890A")) {
      val res = academyRepo.registerStudent(sampleRegistration(nationalId = badNatId), refTodayIso)
      assertTrue("Expected failure for nationalId=$badNatId", res.isFailure)
      val ex = res.exceptionOrNull() as StudentRegistrationValidationException
      assertTrue(RegistrationValidationError.InvalidNationalId in ex.errors)
    }

    // Repository rejects invalid phones (primary, non-empty secondary, guardian, emergency)
    val badPhonesRes =
      academyRepo.registerStudent(
        sampleRegistration(
          primaryPhone = "053411122", // 9 digits
          secondaryPhone = "053411122334", // 12 digits
          guardianPhone = "+9053255544", // symbol
          emergencyPhone = "0533222110a", // letter
        ),
        refTodayIso,
      )
    assertTrue(badPhonesRes.isFailure)
    val phoneErrors = (badPhonesRes.exceptionOrNull() as StudentRegistrationValidationException).errors
    assertTrue(RegistrationValidationError.MissingPrimaryPhone in phoneErrors)
    assertTrue(RegistrationValidationError.InvalidSecondaryPhone in phoneErrors)
    assertTrue(RegistrationValidationError.InvalidGuardianPhone in phoneErrors)
    assertTrue(RegistrationValidationError.InvalidEmergencyPhone in phoneErrors)

    // Academy profile update also rejects invalid phone
    val badAcademyRes =
      academyRepo.updateAcademyProfile(SampleAcademyData.defaultProfile.copy(phone = "12345"))
    assertTrue(badAcademyRes.isFailure)

    // Valid adult registration with empty secondaryPhone and empty guardianPhone succeeds (10-digit primary)
    val adultRes =
      academyRepo.registerStudent(
        sampleRegistration(
          nationalId = "22334455667",
          primaryPhone = "5341112233",
          secondaryPhone = "",
          guardianPhone = "",
          emergencyPhone = "05332221100",
          birthDateIso = "1998-04-12",
          guardianConsent = false,
        ),
        refTodayIso,
      )
    assertTrue(adultRes.isSuccess)

    // Updating existing student with bad national ID fails
    val savedStudent =
      academyRepo.observeCenterSnapshot(SampleAcademyData.DEFAULT_CENTER_ID, "stu_001").first()
        .students.first { it.id == adultRes.getOrThrow().studentId }.student
    val managerActor = com.example.model.SessionActor("usr_mgr_test", UserRole.MANAGER, SampleAcademyData.DEFAULT_CENTER_ID, null, "المدير")
    val badEdit = academyRepo.updateFullStudent(managerActor, savedStudent.copy(nationalId = "12345"))
    assertTrue(badEdit.isFailure)
  }

  @Test
  fun managerSetup_login_logout_andResetPreservation_workCorrectly() = runBlocking {
    academyRepo.ensureSeeded()
    assertFalse(authRepo.hasManagerPasswordConfigured(SampleAcademyData.DEFAULT_CENTER_ID))

    // Reject weak password / mismatch / bad academy phone in onboarding
    val badPhoneOnboarding =
      authRepo.completeOnboarding(
        academy = SampleAcademyData.defaultProfile.copy(phone = "123"),
        managerUsername = "admin",
        managerPassword = "Password@1",
        confirmManagerPassword = "Password@1",
      )
    assertEquals(
      AuthFailureReason.INVALID_PHONE,
      (badPhoneOnboarding.exceptionOrNull() as AuthException).reason,
    )

    // Successful onboarding configures manager hash and sets setupComplete = true, isLoggedIn = false
    val onboardedManager =
      authRepo.completeOnboarding(
        academy = SampleAcademyData.defaultProfile,
        managerUsername = "coach_admin",
        managerPassword = "AdminPass@99",
        confirmManagerPassword = "AdminPass@99",
      ).getOrThrow()

    assertEquals(UserRole.MANAGER, onboardedManager.role)
    assertTrue(authRepo.hasManagerPasswordConfigured(SampleAcademyData.DEFAULT_CENTER_ID))
    val afterSetupSettings = authRepo.settingsFlow.first()
    assertTrue(afterSetupSettings.isSetupComplete)
    assertFalse(afterSetupSettings.isLoggedIn)

    // Wrong password rejected
    val wrongLogin =
      authRepo.login(
        centerId = SampleAcademyData.DEFAULT_CENTER_ID,
        role = UserRole.MANAGER,
        identifier = "coach_admin",
        rawPassword = "WrongPassword1",
      )
    assertEquals(
      AuthFailureReason.INVALID_CREDENTIALS,
      (wrongLogin.exceptionOrNull() as AuthException).reason,
    )

    // Correct credentials log manager in
    val loggedInManager =
      authRepo.login(
        centerId = SampleAcademyData.DEFAULT_CENTER_ID,
        role = UserRole.MANAGER,
        identifier = "coach_admin",
        rawPassword = "AdminPass@99",
      ).getOrThrow()
    assertEquals(onboardedManager.userId, loggedInManager.userId)
    assertTrue(authRepo.settingsFlow.first().isLoggedIn)

    // Resetting demo data preserves configured manager password so manager isn't locked out
    val managerActor =
      com.example.model.SessionActor(
        userId = loggedInManager.userId,
        role = UserRole.MANAGER,
        centerId = SampleAcademyData.DEFAULT_CENTER_ID,
        linkedEntityId = null,
        displayName = "المدير",
      )
    academyRepo.resetDefaultCenter(managerActor)
    assertTrue(authRepo.hasManagerPasswordConfigured(SampleAcademyData.DEFAULT_CENTER_ID))
    val postResetLogin =
      authRepo.login(
        centerId = SampleAcademyData.DEFAULT_CENTER_ID,
        role = UserRole.MANAGER,
        identifier = "coach_admin",
        rawPassword = "AdminPass@99",
      )
    assertTrue(postResetLogin.isSuccess)

    // Logout clears isLoggedIn and activeUserId
    authRepo.logout()
    val postLogout = authRepo.settingsFlow.first()
    assertFalse(postLogout.isLoggedIn)
    assertEquals("", postLogout.activeUserId)
  }

  @Test
  fun studentLogin_forcedPasswordChange_persistsAcrossRestart_andInvalidatesTempPassword() =
    runBlocking {
      academyRepo.ensureSeeded()
      val regReq = sampleRegistration(nationalId = "44556677889")
      val reg = academyRepo.registerStudent(regReq, refTodayIso).getOrThrow()

      // Non-11-digit National ID rejected on student login
      val shortLogin =
        authRepo.login(
          centerId = SampleAcademyData.DEFAULT_CENTER_ID,
          role = UserRole.STUDENT,
          identifier = "4455667788",
          rawPassword = regReq.temporaryPassword,
        )
      assertEquals(
        AuthFailureReason.INVALID_NATIONAL_ID,
        (shortLogin.exceptionOrNull() as AuthException).reason,
      )

      // Valid student login returns mustChangePassword = true
      val studentUser =
        authRepo.login(
          centerId = SampleAcademyData.DEFAULT_CENTER_ID,
          role = UserRole.STUDENT,
          identifier = "44556677889",
          rawPassword = regReq.temporaryPassword,
        ).getOrThrow()
      assertEquals(UserRole.STUDENT, studentUser.role)
      assertEquals(reg.studentId, studentUser.linkedEntityId)
      assertTrue(studentUser.mustChangePassword)

      // Reject same temporary password, short password, and mismatch
      assertEquals(
        AuthFailureReason.SAME_AS_OLD_PASSWORD,
        (authRepo.changePasswordForUser(
          centerId = SampleAcademyData.DEFAULT_CENTER_ID,
          userId = studentUser.userId,
          newPassword = regReq.temporaryPassword,
          confirmPassword = regReq.temporaryPassword,
        ).exceptionOrNull() as AuthException).reason,
      )
      assertEquals(
        AuthFailureReason.INVALID_PASSWORD_FORMAT,
        (authRepo.changePasswordForUser(
          centerId = SampleAcademyData.DEFAULT_CENTER_ID,
          userId = studentUser.userId,
          newPassword = "short",
          confirmPassword = "short",
        ).exceptionOrNull() as AuthException).reason,
      )
      assertEquals(
        AuthFailureReason.PASSWORD_MISMATCH,
        (authRepo.changePasswordForUser(
          centerId = SampleAcademyData.DEFAULT_CENTER_ID,
          userId = studentUser.userId,
          newPassword = "NewStrongPass!9",
          confirmPassword = "DifferentPass!9",
        ).exceptionOrNull() as AuthException).reason,
      )

      // Successful forced password update clears mustChangePassword
      val updatedUser =
        authRepo.changePasswordForUser(
          centerId = SampleAcademyData.DEFAULT_CENTER_ID,
          userId = studentUser.userId,
          newPassword = "NewStrongPass!9",
          confirmPassword = "NewStrongPass!9",
        ).getOrThrow()
      assertFalse(updatedUser.mustChangePassword)

      // Simulate DB reopen across app restart
      db.close()
      db = openFileDatabase()
      academyRepo = OfflineFirstAcademyRepository(db)
      authRepo =
        LocalSessionAuthRepository(
          coreDao = db.coreDao(),
          academyRepository = academyRepo,
          preferencesRepository = prefsRepo,
          cloudSyncGateway = UnconfiguredCloudSyncGateway(),
        )

      // Temporary password no longer works
      val oldPassAttempt =
        authRepo.login(
          centerId = SampleAcademyData.DEFAULT_CENTER_ID,
          role = UserRole.STUDENT,
          identifier = "44556677889",
          rawPassword = regReq.temporaryPassword,
        )
      assertTrue(oldPassAttempt.isFailure)

      // New password logs in with mustChangePassword = false
      val newPassAttempt =
        authRepo.login(
          centerId = SampleAcademyData.DEFAULT_CENTER_ID,
          role = UserRole.STUDENT,
          identifier = "44556677889",
          rawPassword = "NewStrongPass!9",
        ).getOrThrow()
      assertFalse(newPassAttempt.mustChangePassword)
    }

  @Test
  fun strictStudentIsolation_showsOnlyActiveStudentsOwnRecords() = runBlocking {
    academyRepo.ensureSeeded()
    val regReq = sampleRegistration(nationalId = "77889900112")
    val reg = academyRepo.registerStudent(regReq, refTodayIso).getOrThrow()

    val studentSnapshot =
      academyRepo.observeCenterSnapshot(
        centerId = SampleAcademyData.DEFAULT_CENTER_ID,
        activeStudentId = reg.studentId,
        restrictToStudentId = reg.studentId,
      ).first()

    // Only this student & their user record are exposed
    assertEquals(1, studentSnapshot.students.size)
    assertEquals(reg.studentId, studentSnapshot.students.single().id)
    assertEquals(1, studentSnapshot.users.size)
    assertEquals(reg.studentId, studentSnapshot.users.single().linkedEntityId)

    // Only their enrollment, subscription, and payment transaction
    assertEquals(1, studentSnapshot.enrollments.size)
    assertEquals(reg.studentId, studentSnapshot.enrollments.single().studentId)
    assertEquals(1, studentSnapshot.subscriptions.size)
    assertEquals(reg.studentId, studentSnapshot.subscriptions.single().studentId)
    assertEquals(1, studentSnapshot.transactions.size)
    assertEquals(reg.studentId, studentSnapshot.transactions.single().studentId)

    // Only their enrolled course ("crs_003") & group ("grp_003") & matching schedule
    assertEquals(listOf("crs_003"), studentSnapshot.courses.map { it.id })
    assertEquals(listOf("grp_003"), studentSnapshot.groups.map { it.groupId })
    assertTrue(studentSnapshot.schedule.all { it.course?.courseId == "crs_003" })

    // Zero attendance leaked from stu_001..stu_008
    assertTrue(studentSnapshot.attendance.isEmpty())

    // Published academy achievements & active stories in the same centerId ARE publicly visible
    assertTrue(studentSnapshot.achievements.isNotEmpty())
    assertTrue(studentSnapshot.achievements.all { it.isPubliclyVisible && it.centerId == SampleAcademyData.DEFAULT_CENTER_ID })
    assertTrue(studentSnapshot.stories.isNotEmpty())

    // Private/other-student messages (msg_003) must NOT leak; announcements (msg_001) ARE allowed
    assertTrue(studentSnapshot.messages.any { it.id == "msg_001" && it.isAnnouncement })
    assertFalse(studentSnapshot.messages.any { it.id == "msg_003" })

    // Verify seeded stu_001 also sees all published academy achievements in addition to their own
    val tarikSnapshot =
      academyRepo.observeCenterSnapshot(
        centerId = SampleAcademyData.DEFAULT_CENTER_ID,
        activeStudentId = "stu_001",
        restrictToStudentId = "stu_001",
      ).first()
    assertEquals(1, tarikSnapshot.students.size)
    assertTrue(tarikSnapshot.achievements.any { it.studentId == "stu_001" })
    assertTrue(tarikSnapshot.achievements.any { it.studentId == null || it.studentId != "stu_001" })
    assertFalse(tarikSnapshot.messages.any { it.id == "msg_003" })
  }

  @Test
  fun securityHardening_defaultDeny_rbac_redaction_pathValidation_andCrossCenterIsolation(): Unit = runBlocking {
    academyRepo.ensureSeeded()
    val centerA = SampleAcademyData.DEFAULT_CENTER_ID
    val centerB = "ctr_sec_other"
    db.coreDao().upsertAcademy(
      com.example.data.local.AcademyEntity(
        centerId = centerB,
        nameAr = "مركز آخر",
        nameTr = "Diğer Merkez",
        taglineAr = "شعار",
        taglineTr = "Slogan",
        cityAr = "أنقرة",
        cityTr = "Ankara",
        phone = "05351110000",
        currencySymbol = "₺",
        logoPreset = com.example.model.LogoPreset.BOXING_SHIELD,
        customLogoUri = null,
      ),
    )

    val managerA = com.example.model.SessionActor("usr_mgr_a", UserRole.MANAGER, centerA, null, "المدير")
    val managerB = com.example.model.SessionActor("usr_mgr_b", UserRole.MANAGER, centerB, null, "مدير ب")
    val blankUserManager = com.example.model.SessionActor("", UserRole.MANAGER, centerA, null, "مجهول")
    val coachRepo = com.example.data.repository.LocalCoachRepository(db)

    // 1. Default-deny unauthenticated snapshot exposes zero operational records
    val unauthSnap =
      academyRepo.observeCenterSnapshot(
        centerId = centerA,
        activeStudentId = "",
        unauthenticated = true,
      ).first()
    assertTrue(unauthSnap.users.isEmpty())
    assertTrue(unauthSnap.students.isEmpty())
    assertTrue(unauthSnap.coaches.isEmpty())
    assertTrue(unauthSnap.courses.isEmpty())
    assertTrue(unauthSnap.transactions.isEmpty())
    assertTrue(unauthSnap.subscriptions.isEmpty())
    assertTrue(unauthSnap.auditLogs.isEmpty())
    assertTrue(unauthSnap.messages.isEmpty())
    assertTrue(unauthSnap.coachProfiles.isEmpty())
    assertTrue(unauthSnap.studentEditRequests.isEmpty())

    // 2. CoachRepository rejects non-MANAGER, blank userId, and cross-center MANAGER
    val coachCreated =
      coachRepo.createCoach(
        actor = managerA,
        centerId = centerA,
        name = com.example.model.BilingualText("كابتن أمن", "Güvenlik Koçu"),
        username = "sec_coach",
        rawPassword = "CoachPass#2026",
        specialty = com.example.model.CourseDiscipline.BOXING,
        phone = "05359991122",
        email = "coach.private@example.com",
        nationalId = "12345678901",
        notes = "ملاحظة سرية للمدرب",
      ).getOrThrow()
    val coachActor = com.example.model.SessionActor(coachCreated.userId!!, UserRole.COACH, centerA, coachCreated.coachId, "كابتن أمن")
    val studentActor = com.example.model.SessionActor("usr_stu_001", UserRole.STUDENT, centerA, "stu_001", "طالب")

    assertTrue(coachRepo.setCoachStatus(coachActor, centerA, coachCreated.coachId, com.example.model.CoachAccountStatus.SUSPENDED).isFailure)
    assertTrue(coachRepo.setCoachStatus(studentActor, centerA, coachCreated.coachId, com.example.model.CoachAccountStatus.SUSPENDED).isFailure)
    assertTrue(coachRepo.setCoachStatus(blankUserManager, centerA, coachCreated.coachId, com.example.model.CoachAccountStatus.SUSPENDED).isFailure)
    assertTrue(coachRepo.setCoachStatus(managerB, centerA, coachCreated.coachId, com.example.model.CoachAccountStatus.SUSPENDED).isFailure)
    assertTrue(coachRepo.deleteCoachSafe(managerB, centerA, coachCreated.coachId).isFailure)

    // 3. AcademyRepository student mutations & resetDefaultCenter reject non-MANAGER and cross-center MANAGER
    val stu1 = academyRepo.observeCenterSnapshot(centerA, "stu_001").first().students.first { it.id == "stu_001" }.student
    assertTrue(academyRepo.updateFullStudent(studentActor, stu1.copy(phone = "05351112233")).isFailure)
    assertTrue(academyRepo.updateFullStudent(coachActor, stu1.copy(phone = "05351112233")).isFailure)
    assertTrue(academyRepo.updateFullStudent(managerB, stu1.copy(phone = "05351112233")).isFailure)
    assertTrue(
      academyRepo.updateStudentProfile(
        coachActor,
        centerA,
        stu1.studentId,
        stu1.name,
        "05351112233",
        stu1.age,
        stu1.beltOrLevel,
      ).isFailure,
    )
    var resetBlocked = false
    try {
      academyRepo.resetDefaultCenter(coachActor)
    } catch (_: Exception) {
      resetBlocked = true
    }
    assertTrue(resetBlocked)

    // 4. Coach adminNotes redacted in Read Only snapshot and authorized profile lookup
    academyRepo.saveCoachProfileDetails(
      actor = managerA,
      details =
        com.example.model.CoachProfileDetails(
          coachId = coachCreated.coachId,
          centerId = centerA,
          bio = "سيرة عامة",
          adminNotes = "ملاحظة إدارية سرية جداً",
        ),
      reason = "إعداد الاختبار",
    ).getOrThrow()
    val coachSnap =
      academyRepo.observeCenterSnapshot(centerA, "", restrictToCoachId = coachCreated.coachId).first()
    assertEquals("", coachSnap.coachProfiles.first { it.coachId == coachCreated.coachId }.adminNotes)
    val coachProfileRead = academyRepo.getCoachProfileAuthorized(coachActor, centerA, coachCreated.coachId).getOrThrow()
    assertEquals("", coachProfileRead.adminNotes)

    // 5. Student snapshot strips Coach private fields (phone, email, nationalId, notes)
    val stu1Snap =
      academyRepo.observeCenterSnapshot(centerA, "stu_001", restrictToStudentId = "stu_001").first()
    assertTrue(stu1Snap.coaches.all { it.phone.isEmpty() && it.email == null && it.nationalId == null && it.notes.isEmpty() })
    assertTrue(stu1Snap.courses.mapNotNull { it.coach }.all { it.phone.isEmpty() && it.email == null && it.nationalId == null && it.notes.isEmpty() })
    assertTrue(stu1Snap.schedule.mapNotNull { it.coach }.all { it.phone.isEmpty() && it.email == null && it.nationalId == null && it.notes.isEmpty() })

    // 6. submitStudentProfileEditRequest blocks overwriting another student's requestId
    val stu2Actor = com.example.model.SessionActor("usr_stu_002", UserRole.STUDENT, centerA, "stu_002", "طالب 2")
    val originalReq =
      academyRepo.submitStudentProfileEditRequest(
        actor = studentActor,
        request =
          com.example.model.StudentProfileEditRequest(
            requestId = "",
            centerId = centerA,
            studentId = "stu_001",
            submittedByUserId = studentActor.userId,
            requestedPhone = "05354445566",
            requestedNotes = "تغيير رقمي",
          ),
      ).getOrThrow()
    val overwriteAttempt =
      academyRepo.submitStudentProfileEditRequest(
        actor = stu2Actor,
        request =
          com.example.model.StudentProfileEditRequest(
            requestId = originalReq.requestId,
            centerId = centerA,
            studentId = "stu_002",
            submittedByUserId = stu2Actor.userId,
            requestedPhone = "05357778899",
            requestedNotes = "محاولة استبدال",
          ),
      )
    assertTrue(overwriteAttempt.isFailure)

    // 7. addCoachDocument rejects traversal and wrong-center paths
    val badTraversal =
      academyRepo.addCoachDocument(
        actor = managerA,
        centerId = centerA,
        coachId = coachCreated.coachId,
        title = "خبيث",
        docType = com.example.model.CoachDocumentType.CERTIFICATE,
        relativePath = "coach_documents/$centerA/../$centerB/secret.pdf",
        mimeType = "application/pdf",
      )
    assertEquals(
      com.example.model.ProfileErrorCode.INVALID_DOCUMENT_PATH,
      (badTraversal.exceptionOrNull() as? com.example.model.ProfileOperationException)?.code,
    )
    val badOtherCenter =
      academyRepo.addCoachDocument(
        actor = managerA,
        centerId = centerA,
        coachId = coachCreated.coachId,
        title = "مركز آخر",
        docType = com.example.model.CoachDocumentType.CERTIFICATE,
        relativePath = "coach_documents/$centerB/cch_x/secret.pdf",
        mimeType = "application/pdf",
      )
    assertEquals(
      com.example.model.ProfileErrorCode.INVALID_DOCUMENT_PATH,
      (badOtherCenter.exceptionOrNull() as? com.example.model.ProfileOperationException)?.code,
    )

    // 8. Cross-center login & loginAuto are strictly rejected
    val crossLogin = authRepo.login(centerB, UserRole.COACH, "sec_coach", "CoachPass#2026")
    assertTrue(crossLogin.isFailure)
    val crossAuto = authRepo.loginAuto(centerB, "sec_coach", "CoachPass#2026")
    assertTrue(crossAuto.isFailure)
    assertFalse(authRepo.hasManagerPasswordConfigured(centerB))

    // 9. Coach activity report excludes notes from other coaches or partial name matches
    val ownNote =
      com.example.model.StudentNote(
        noteId = "nt_own",
        centerId = centerA,
        studentId = "stu_001",
        title = "ملاحظة فنية",
        details = "ملاحظة المدرب نفسه",
        authorUserId = coachCreated.userId!!,
        authorName = "كابتن أمن",
        authorRole = UserRole.COACH.name,
        createdAtEpochMs = System.currentTimeMillis(),
      )
    val otherCoachNote =
      com.example.model.StudentNote(
        noteId = "nt_other",
        centerId = centerA,
        studentId = "stu_001",
        title = "ملاحظة أخرى",
        details = "ملاحظة مدرب آخر",
        authorUserId = "usr_other_coach",
        authorName = "كابتن أمن الثاني",
        authorRole = UserRole.COACH.name,
        createdAtEpochMs = System.currentTimeMillis(),
      )
    val report =
      com.example.ui.components.CoachPdfReportGenerator.buildCoachActivityReport(
        academyName = "YAVUZ27",
        coach = coachCreated,
        details = null,
        courses = emptyList(),
        groups = emptyList(),
        assignmentHistory = emptyList(),
        actualSessions = emptyList(),
        attendanceRecords = emptyList(),
        evaluations = emptyList(),
        studentNotes = listOf(ownNote, otherCoachNote),
        filter = com.example.ui.components.CoachReportFilterConfig(periodMode = com.example.model.CoachReportPeriodMode.ALL_TIME),
        language = com.example.model.AppLanguage.AR,
        strings = com.example.localization.localizedStrings(com.example.model.AppLanguage.AR),
      )
    assertTrue(report.sections.any { section -> section.lines.any { it.contains("ملاحظة المدرب نفسه") } })
    assertFalse(report.sections.any { section -> section.lines.any { it.contains("ملاحظة مدرب آخر") } })
  }
}
