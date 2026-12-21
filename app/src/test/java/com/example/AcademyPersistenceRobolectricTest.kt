package com.example

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.SampleAcademyData
import com.example.data.local.AcademyDatabase
import com.example.data.local.AcademyEntity
import com.example.data.local.CoachEntity
import com.example.data.local.CourseEntity
import com.example.data.local.toEntity
import com.example.data.preferences.AppPreferencesRepository
import com.example.data.repository.CloudSyncStatus
import com.example.data.repository.OfflineFirstAcademyRepository
import com.example.data.repository.UnconfiguredCloudSyncGateway
import com.example.model.AppLanguage
import com.example.model.BilingualText
import com.example.model.CourseDiscipline
import com.example.model.LogoPreset
import com.example.model.Student
import com.example.model.SubscriptionStatus
import com.example.model.ThemePreference
import com.example.model.TransactionType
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
class AcademyPersistenceRobolectricTest {

  private lateinit var context: Context
  private lateinit var tempDir: File
  private lateinit var dbFile: File
  private lateinit var db: AcademyDatabase
  private lateinit var repository: OfflineFirstAcademyRepository

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    tempDir = File(context.cacheDir, "phase1_test_${System.nanoTime()}").apply { mkdirs() }
    dbFile = File(tempDir, "test_academy.db")
    db = openFileDatabase()
    repository = OfflineFirstAcademyRepository(db)
  }

  @After
  fun tearDown() {
    if (db.isOpen) {
      db.close()
    }
    tempDir.deleteRecursively()
  }

  private fun openFileDatabase(): AcademyDatabase =
    Room.databaseBuilder(context, AcademyDatabase::class.java, dbFile.absolutePath)
      .allowMainThreadQueries()
      .build()

  @Test
  fun seedData_andRelationalProjections_workCorrectly() = runBlocking {
    repository.ensureSeeded()

    val snapshot =
      repository.observeCenterSnapshot(
        centerId = SampleAcademyData.DEFAULT_CENTER_ID,
        activeStudentId = SampleAcademyData.DEFAULT_STUDENT_ID,
      ).first()

    assertEquals(SampleAcademyData.DEFAULT_CENTER_ID, snapshot.profile.centerId)
    assertEquals(8, snapshot.students.size)
    assertEquals(5, snapshot.courses.size)
    assertEquals(9, snapshot.schedule.size)

    val tarik = snapshot.students.first { it.id == "stu_001" }
    assertEquals("crs_001", tarik.primaryCourse?.courseId)
    assertEquals("كيك بوكسينغ متقدم", tarik.enrolledCourseTitle.ar)
    assertEquals(SubscriptionStatus.ACTIVE, tarik.subscriptionStatus)

    val kickboxingCourse = snapshot.courses.first { it.id == "crs_001" }
    assertEquals(2, kickboxingCourse.activeEnrolledCount)
    assertTrue(snapshot.schedule.any { it.isActiveStudentEnrolled && it.course?.courseId == "crs_001" })
  }

  @Test
  fun multiTenantIsolation_preventsCrossCenterLeakage() = runBlocking {
    repository.ensureSeeded()

    val secondCenterId = "ctr_isolated_999"
    db.coreDao().upsertAcademy(
      AcademyEntity(
        centerId = secondCenterId,
        nameAr = "نادي الأفق",
        nameTr = "Ufuk Kulübü",
        taglineAr = "شعار",
        taglineTr = "Slogan",
        cityAr = "أنقرة",
        cityTr = "Ankara",
        phone = "05550000000",
        currencySymbol = "₺",
        logoPreset = LogoPreset.BOXING_SHIELD,
        customLogoUri = null,
      ),
    )
    db.coreDao().upsertCoach(
      CoachEntity(
        coachId = "cch_iso_1",
        centerId = secondCenterId,
        userId = null,
        nameAr = "مدرب معزول",
        nameTr = "İzole Antrenör",
        specialty = CourseDiscipline.BOXING,
        phone = "05551112233",
      ),
    )
    db.coreDao().upsertCourse(
      CourseEntity(
        courseId = "crs_iso_1",
        centerId = secondCenterId,
        titleAr = "ملاكمة معزولة",
        titleTr = "İzole Boks",
        discipline = CourseDiscipline.BOXING,
        coachId = "cch_iso_1",
        levelAr = "عام",
        levelTr = "Genel",
        scheduleSummaryAr = "السبت",
        scheduleSummaryTr = "Cumartesi",
        capacity = 15,
        monthlyPrice = 1500,
      ),
    )
    db.coreDao().upsertStudent(
      Student(
        studentId = "stu_iso_1",
        centerId = secondCenterId,
        userId = null,
        name = BilingualText("طالب معزول", "İzole Öğrenci"),
        phone = "05554445566",
        age = 20,
        beltOrLevel = BilingualText("مبتدئ", "Başlangıç"),
        attendanceRate = 100,
        isActive = true,
      ).toEntity(),
    )

    val defaultSnapshot =
      repository.observeCenterSnapshot(
        centerId = SampleAcademyData.DEFAULT_CENTER_ID,
        activeStudentId = SampleAcademyData.DEFAULT_STUDENT_ID,
      ).first()

    val secondSnapshot =
      repository.observeCenterSnapshot(
        centerId = secondCenterId,
        activeStudentId = "stu_iso_1",
      ).first()

    assertFalse(defaultSnapshot.students.any { it.id == "stu_iso_1" })
    assertFalse(defaultSnapshot.courses.any { it.id == "crs_iso_1" })
    assertEquals(1, secondSnapshot.students.size)
    assertEquals("طالب معزول", secondSnapshot.students.single().name.ar)
    assertEquals(1, secondSnapshot.courses.size)
    assertTrue(secondSnapshot.transactions.isEmpty())
    assertTrue(secondSnapshot.attendance.isEmpty())
  }

  @Test
  fun editingStudentProfile_preservesHistoricalSnapshots() = runBlocking {
    repository.ensureSeeded()

    val managerActor = com.example.model.SessionActor("usr_mgr_test", com.example.model.UserRole.MANAGER, SampleAcademyData.DEFAULT_CENTER_ID, null, "المدير")
    repository.updateStudentProfile(
      actor = managerActor,
      centerId = SampleAcademyData.DEFAULT_CENTER_ID,
      studentId = "stu_001",
      name = BilingualText("طارق المنصور المعدل", "Tarık Mansur Güncel"),
      phone = "05359998877",
      age = 23,
      beltOrLevel = BilingualText("الحزام البني", "Kahverengi Kuşak"),
    ).getOrThrow()

    val snapshot =
      repository.observeCenterSnapshot(
        centerId = SampleAcademyData.DEFAULT_CENTER_ID,
        activeStudentId = "stu_001",
      ).first()

    val updatedStudent = snapshot.students.first { it.id == "stu_001" }
    assertEquals("طارق المنصور المعدل", updatedStudent.name.ar)
    assertEquals("05359998877", updatedStudent.phone)
    assertEquals(23, updatedStudent.age)

    val historicalAttendance = snapshot.attendance.first { it.recordId == "att_001" }
    assertEquals("طارق المنصور", historicalAttendance.studentNameSnapshot.ar)

    val historicalSub = snapshot.subscriptions.first { it.subscriptionId == "sub_001" }
    assertEquals("طارق المنصور", historicalSub.studentNameSnapshot.ar)

    val historicalTx = snapshot.transactions.first { it.transactionId == "fin_001" }
    assertEquals("طارق المنصور", historicalTx.studentNameSnapshot?.ar)
  }

  @Test
  fun addStudent_andRenewSubscription_persistAtomicallyAcrossRestarts() = runBlocking {
    repository.ensureSeeded()

    val managerActor = com.example.model.SessionActor("usr_mgr_test", com.example.model.UserRole.MANAGER, SampleAcademyData.DEFAULT_CENTER_ID, null, "المدير")
    repository.addStudent(
      actor = managerActor,
      centerId = SampleAcademyData.DEFAULT_CENTER_ID,
      nameText = "أنس الصالح",
      age = 20,
      phone = "05312223344",
      courseId = "crs_002",
      discipline = CourseDiscipline.BOXING,
    )

    repository.renewStudentSubscription(
      centerId = SampleAcademyData.DEFAULT_CENTER_ID,
      studentId = "stu_008",
    )

    // Close DB and reopen from the same SQLite file to verify durable persistence
    db.close()
    db = openFileDatabase()
    repository = OfflineFirstAcademyRepository(db)

    val reopenedSnapshot =
      repository.observeCenterSnapshot(
        centerId = SampleAcademyData.DEFAULT_CENTER_ID,
        activeStudentId = SampleAcademyData.DEFAULT_STUDENT_ID,
      ).first()

    assertEquals(9, reopenedSnapshot.students.size)
    val newStudent = reopenedSnapshot.students.firstOrNull { it.name.ar == "أنس الصالح" }
    assertNotNull(newStudent)
    assertEquals("crs_002", newStudent!!.primaryCourse?.courseId)
    assertEquals(30, newStudent.daysRemaining)
    assertTrue(reopenedSnapshot.attendance.any { it.studentId == newStudent.id })
    assertTrue(
      reopenedSnapshot.transactions.any {
        it.studentId == newStudent.id && it.type == TransactionType.INCOME && it.amount == 2000
      },
    )

    val renewedHamza = reopenedSnapshot.students.first { it.id == "stu_008" }
    assertEquals(SubscriptionStatus.ACTIVE, renewedHamza.subscriptionStatus)
    assertEquals(30, renewedHamza.daysRemaining)
    assertTrue(
      reopenedSnapshot.transactions.any {
        it.studentId == "stu_008" && it.type == TransactionType.INCOME && it.amount == 1650
      },
    )
  }

  @Test
  fun dataStorePreferences_persistSettingsAcrossInstances_andCloudIsExplicitlyUnconfigured() =
    runBlocking {
      val prefsFile = File(tempDir, "test_academy.preferences_pb")
      val scope1 = CoroutineScope(Dispatchers.IO + Job())
      val ds1 =
        PreferenceDataStoreFactory.create(
          scope = scope1,
          produceFile = { prefsFile },
        )
      val prefsRepo1 = AppPreferencesRepository(ds1)
      prefsRepo1.setSetupComplete(true)
      prefsRepo1.setLanguage(AppLanguage.TR)
      prefsRepo1.setThemePreference(ThemePreference.DARK)
      prefsRepo1.setSelectedScheduleDay(4)
      prefsRepo1.setActiveSession(
        centerId = SampleAcademyData.DEFAULT_CENTER_ID,
        userId = SampleAcademyData.DEFAULT_STUDENT_USER_ID,
        role = UserRole.STUDENT,
      )
      scope1.cancel()

      val scope2 = CoroutineScope(Dispatchers.IO + Job())
      val ds2 =
        PreferenceDataStoreFactory.create(
          scope = scope2,
          produceFile = { prefsFile },
        )
      val prefsRepo2 = AppPreferencesRepository(ds2)
      val restored = prefsRepo2.settingsFlow.first()
      assertTrue(restored.isSetupComplete)
      assertTrue(restored.isLoggedIn)
      assertEquals(AppLanguage.TR, restored.language)
      assertEquals(ThemePreference.DARK, restored.themePreference)
      assertEquals(4, restored.selectedScheduleDay)
      assertEquals(SampleAcademyData.DEFAULT_CENTER_ID, restored.activeCenterId)
      assertEquals(SampleAcademyData.DEFAULT_STUDENT_USER_ID, restored.activeUserId)
      assertEquals(UserRole.STUDENT, restored.activeRole)
      prefsRepo2.logout()
      val loggedOut = prefsRepo2.settingsFlow.first()
      assertFalse(loggedOut.isLoggedIn)
      assertEquals("", loggedOut.activeUserId)
      scope2.cancel()

      val cloudGateway = UnconfiguredCloudSyncGateway()
      val syncResult = cloudGateway.syncCenter(SampleAcademyData.DEFAULT_CENTER_ID)
      assertFalse(syncResult.success)
      assertEquals(CloudSyncStatus.UNCONFIGURED_USER_DECLINED, syncResult.status)
    }
}
