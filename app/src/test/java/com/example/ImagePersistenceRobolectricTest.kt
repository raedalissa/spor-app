package com.example

import android.content.Context
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.SampleAcademyData
import com.example.data.local.AcademyDatabase
import com.example.data.preferences.AppPreferencesRepository
import com.example.data.repository.LocalCoachRepository
import com.example.data.repository.OfflineFirstAcademyRepository
import com.example.data.local.toDomain
import com.example.model.BilingualText
import com.example.model.CourseDiscipline
import com.example.model.CourseStatus
import com.example.model.SessionActor
import com.example.model.UserRole
import com.example.ui.viewmodel.CoachViewModel
import java.io.File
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
class ImagePersistenceRobolectricTest {

  private lateinit var context: Context
  private lateinit var dbFile: File
  private lateinit var db: AcademyDatabase
  private lateinit var academyRepo: OfflineFirstAcademyRepository
  private lateinit var coachRepo: LocalCoachRepository
  private val centerId = SampleAcademyData.DEFAULT_CENTER_ID
  private val managerActor =
    SessionActor(
      userId = "usr_manager_test",
      centerId = centerId,
      role = UserRole.MANAGER,
      linkedEntityId = null,
    )

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    dbFile = File(context.cacheDir, "image_persist_test_${System.nanoTime()}.db")
    openDbAndRepos()
    runBlocking { academyRepo.ensureSeeded(centerId) }
  }

  @After
  fun tearDown() {
    if (::db.isInitialized && db.isOpen) db.close()
    if (::dbFile.isInitialized) {
      dbFile.delete()
      File("${dbFile.path}-wal").delete()
      File("${dbFile.path}-shm").delete()
    }
    File(context.filesDir, "student_photos").deleteRecursively()
    File(context.filesDir, "coach_photos").deleteRecursively()
    File(context.filesDir, "course_images").deleteRecursively()
  }

  private fun openDbAndRepos() {
    db =
      Room.databaseBuilder(context, AcademyDatabase::class.java, dbFile.absolutePath)
        .allowMainThreadQueries()
        .build()
    academyRepo = OfflineFirstAcademyRepository(database = db, appFilesDir = context.filesDir)
    coachRepo = LocalCoachRepository(database = db)
  }

  private fun reopenDb() {
    db.close()
    openDbAndRepos()
  }

  private fun createInternalImage(folder: String, fileName: String): File {
    val dir = File(context.filesDir, "$folder/$centerId")
    dir.mkdirs()
    val f = File(dir, fileName)
    f.writeBytes(byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte(), 1, 2, 3))
    return f
  }

  @Test
  fun student_editWithoutChangingPhoto_preservesPhotoAttendanceAndActiveAcrossRestart() = runBlocking {
    val existingEntity = db.coreDao().getActiveStudents(centerId).first()
    val photoFile = createInternalImage("student_photos", "${existingEntity.studentId}_100.jpg")
    val legacySingleSlashUri = photoFile.toURI().toString()
    assertTrue("Expected legacy single-slash file:/ URI", legacySingleSlashUri.startsWith("file:/"))
    val normalizedUri = Uri.fromFile(photoFile).toString()

    // Seed photo & non-default attendanceRate directly
    db.coreDao().updateStudent(
      existingEntity.copy(
        photoUri = legacySingleSlashUri,
        attendanceRate = 87,
        isActive = true,
      ),
    )

    // Verify AppPreferencesRepository normalizes legacy single-slash file:/ URI instead of returning null
    val resolvedFromLegacy =
      AppPreferencesRepository.persistStudentPhotoToInternalStorage(
        context = context,
        uriString = legacySingleSlashUri,
        studentIdHint = existingEntity.studentId,
        centerId = centerId,
      )
    assertEquals(normalizedUri, resolvedFromLegacy)

    val loadedDomain = db.coreDao().getStudent(centerId, existingEntity.studentId)!!.toDomain()

    // Simulate edit saving null photoUri (no new photo picked) and stale attendanceRate/isActive
    val resNull =
      academyRepo.updateMemberComplete(
        actor = managerActor,
        student = loadedDomain.copy(phone = "05551112233", photoUri = null, attendanceRate = 0, isActive = false),
        clearPhoto = false,
      )
    assertTrue("Expected student update (null photo) success: ${resNull.exceptionOrNull()}", resNull.isSuccess)

    reopenDb()
    val afterNullSave = db.coreDao().getStudent(centerId, existingEntity.studentId)!!
    assertEquals(legacySingleSlashUri, afterNullSave.photoUri)
    assertEquals("05551112233", afterNullSave.phone)
    assertEquals(87, afterNullSave.attendanceRate)
    assertTrue(afterNullSave.isActive)

    // Simulate edit saving blank photoUri ("")
    val resBlank =
      academyRepo.updateMemberComplete(
        actor = managerActor,
        student = afterNullSave.toDomain().copy(phone = "05554445566", photoUri = ""),
        clearPhoto = false,
      )
    assertTrue(resBlank.isSuccess)

    reopenDb()
    val afterBlankSave = db.coreDao().getStudent(centerId, existingEntity.studentId)!!
    assertEquals(legacySingleSlashUri, afterBlankSave.photoUri)
    assertTrue(photoFile.exists())

    // Explicit clearPhoto = true clears photoUri
    val resClear =
      academyRepo.updateMemberComplete(
        actor = managerActor,
        student = afterBlankSave.toDomain().copy(photoUri = null),
        clearPhoto = true,
      )
    assertTrue(resClear.isSuccess)
    assertNull(db.coreDao().getStudent(centerId, existingEntity.studentId)!!.photoUri)
  }

  @Test
  fun coach_editWithoutChangingPhoto_preservesPhotoAndCreatedAtAcrossRestart() = runBlocking {
    val existing = db.coachDao().getCoaches(centerId).first()
    val photoFile = createInternalImage("coach_photos", "${existing.coachId}_100.jpg")
    val savedUri = Uri.fromFile(photoFile).toString()
    val originalCreatedAt = existing.createdAtEpochMs
    val linkedUser = existing.userId?.let { db.coreDao().getUser(centerId, it) }
    val username = linkedUser?.username.orEmpty()

    db.coreDao().updateCoach(existing.copy(photoUri = savedUri))

    val resNull =
      coachRepo.updateCoach(
        actor = managerActor,
        centerId = centerId,
        coachId = existing.coachId,
        name = BilingualText(existing.nameAr, existing.nameTr),
        username = username,
        specialty = existing.specialty,
        phone = "05559998877",
        photoUri = null,
        notes = "Updated notes only",
        clearPhoto = false,
      )
    assertTrue("Expected coach update success: ${resNull.exceptionOrNull()}", resNull.isSuccess)

    reopenDb()
    val afterNull = db.coachDao().getCoachById(centerId, existing.coachId)!!
    assertEquals(savedUri, afterNull.photoUri)
    assertEquals(originalCreatedAt, afterNull.createdAtEpochMs)
    assertEquals("Updated notes only", afterNull.notes)
    assertTrue(photoFile.exists())

    // Blank photoUri also preserves existing photo when clearPhoto = false
    val resBlank =
      coachRepo.updateCoach(
        actor = managerActor,
        centerId = centerId,
        coachId = existing.coachId,
        name = BilingualText(existing.nameAr, existing.nameTr),
        username = username,
        specialty = existing.specialty,
        phone = "05559998877",
        photoUri = "",
        notes = "Updated notes 2",
        clearPhoto = false,
      )
    assertTrue(resBlank.isSuccess)
    reopenDb()
    assertEquals(savedUri, db.coachDao().getCoachById(centerId, existing.coachId)!!.photoUri)

    // Explicit clearPhoto = true clears column
    val resClear =
      coachRepo.updateCoach(
        actor = managerActor,
        centerId = centerId,
        coachId = existing.coachId,
        name = BilingualText(existing.nameAr, existing.nameTr),
        username = username,
        specialty = existing.specialty,
        phone = "05559998877",
        photoUri = null,
        notes = "Cleared photo",
        clearPhoto = true,
      )
    assertTrue(resClear.isSuccess)
    assertNull(db.coachDao().getCoachById(centerId, existing.coachId)!!.photoUri)
  }

  @Test
  fun course_editWithoutChangingImage_preservesImageAcrossRestart() = runBlocking {
    val existing = db.coreDao().getCourses(centerId).first()
    val imageFile = createInternalImage("course_images", "${existing.courseId}_100.jpg")
    val savedUri = Uri.fromFile(imageFile).toString()

    db.coreDao().updateCourse(existing.copy(imageUri = savedUri))

    // Save course with imageUri = null and clearImage = false
    val resNull =
      academyRepo.saveCourseFull(
        centerId = centerId,
        existingCourseId = existing.courseId,
        title = BilingualText(existing.titleAr, existing.titleTr),
        discipline = CourseDiscipline.KICKBOXING,
        coachId = existing.coachId,
        level = BilingualText(existing.levelAr, existing.levelTr),
        scheduleSummary = BilingualText(existing.scheduleSummaryAr, existing.scheduleSummaryTr),
        capacity = existing.capacity + 5,
        monthlyPrice = existing.monthlyPrice,
        description = BilingualText("Updated description", "Updated description"),
        imageUri = null,
        durationMonths = existing.durationMonths,
        ageGroup = BilingualText(existing.ageGroupAr, existing.ageGroupTr),
        status = CourseStatus.ACTIVE,
        isPublishedForEnrollment = true,
        allowWaitlist = true,
        performedBy = "manager",
        canManageCourses = true,
        clearImage = false,
      )
    assertTrue("Expected course update success: ${resNull.exceptionOrNull()}", resNull.isSuccess)

    reopenDb()
    val afterNull = db.coreDao().getCourse(centerId, existing.courseId)!!
    assertEquals(savedUri, afterNull.imageUri)
    assertEquals(existing.capacity + 5, afterNull.capacity)
    assertTrue(imageFile.exists())

    // Save course with imageUri = "" and clearImage = false
    val resBlank =
      academyRepo.saveCourseFull(
        centerId = centerId,
        existingCourseId = existing.courseId,
        title = BilingualText(existing.titleAr, existing.titleTr),
        discipline = CourseDiscipline.KICKBOXING,
        coachId = existing.coachId,
        level = BilingualText(existing.levelAr, existing.levelTr),
        scheduleSummary = BilingualText(existing.scheduleSummaryAr, existing.scheduleSummaryTr),
        capacity = existing.capacity + 6,
        monthlyPrice = existing.monthlyPrice,
        description = BilingualText("Updated description 2", "Updated description 2"),
        imageUri = "",
        durationMonths = existing.durationMonths,
        ageGroup = BilingualText(existing.ageGroupAr, existing.ageGroupTr),
        status = CourseStatus.ACTIVE,
        isPublishedForEnrollment = true,
        allowWaitlist = true,
        performedBy = "manager",
        canManageCourses = true,
        clearImage = false,
      )
    assertTrue(resBlank.isSuccess)

    reopenDb()
    assertEquals(savedUri, db.coreDao().getCourse(centerId, existing.courseId)!!.imageUri)

    // Explicit clearImage = true clears column
    val resClear =
      academyRepo.saveCourseFull(
        centerId = centerId,
        existingCourseId = existing.courseId,
        title = BilingualText(existing.titleAr, existing.titleTr),
        discipline = CourseDiscipline.KICKBOXING,
        coachId = existing.coachId,
        level = BilingualText(existing.levelAr, existing.levelTr),
        scheduleSummary = BilingualText(existing.scheduleSummaryAr, existing.scheduleSummaryTr),
        capacity = existing.capacity + 6,
        monthlyPrice = existing.monthlyPrice,
        imageUri = null,
        durationMonths = existing.durationMonths,
        ageGroup = BilingualText(existing.ageGroupAr, existing.ageGroupTr),
        status = CourseStatus.ACTIVE,
        isPublishedForEnrollment = true,
        allowWaitlist = true,
        performedBy = "manager",
        canManageCourses = true,
        clearImage = true,
      )
    assertTrue(resClear.isSuccess)
    assertNull(db.coreDao().getCourse(centerId, existing.courseId)!!.imageUri)
  }

  @Test
  fun deleteOldImage_onlyAfterSuccessfulReplacementAndInsideCenterFolder() = runBlocking {
    val existing = db.coachDao().getCoaches(centerId).first()
    val oldFile = createInternalImage("coach_photos", "${existing.coachId}_old.jpg")
    val newFile = createInternalImage("coach_photos", "${existing.coachId}_new.jpg")
    val oldUri = Uri.fromFile(oldFile).toString()
    val newUri = Uri.fromFile(newFile).toString()
    val linkedUser = existing.userId?.let { db.coreDao().getUser(centerId, it) }
    val username = linkedUser?.username.orEmpty()
    db.coreDao().updateCoach(existing.copy(photoUri = oldUri))

    val vm =
      CoachViewModel(
        coachRepository = coachRepo,
        persistCoachPhotoUri = { uri, _, _ -> uri },
        deleteCoachPhotoIfReplaced = { old, new, cid ->
          AppPreferencesRepository.deleteManagedEntityImageIfReplaced(
            filesDir = context.filesDir,
            oldUri = old,
            newUri = new,
            folderName = "coach_photos",
            centerId = cid,
          )
        },
        getExistingCoachPhotoUri = { cid, coachId ->
          db.coachDao().getCoachById(cid, coachId)?.photoUri
        },
      )

    // Failed save (invalid phone) must NOT delete old photo file!
    val failedRes =
      vm.updateCoach(
        actor = managerActor,
        centerId = centerId,
        coachId = existing.coachId,
        name = BilingualText(existing.nameAr, existing.nameTr),
        username = username,
        specialty = existing.specialty,
        phone = "abc",
        photoUri = newUri,
      )
    assertTrue(failedRes.isFailure)
    assertTrue("Old file must remain when save fails", oldFile.exists())
    assertEquals(oldUri, db.coachDao().getCoachById(centerId, existing.coachId)!!.photoUri)

    // Same file (legacy single-slash vs triple-slash) must NOT delete!
    assertFalse(
      AppPreferencesRepository.deleteManagedEntityImageIfReplaced(
        filesDir = context.filesDir,
        oldUri = oldFile.toURI().toString(),
        newUri = oldUri,
        folderName = "coach_photos",
        centerId = centerId,
      ),
    )
    assertTrue(oldFile.exists())

    // Outside center folder must NOT delete!
    val outsideFile = File(context.cacheDir, "outside_${System.nanoTime()}.jpg").apply { writeBytes(byteArrayOf(1, 2)) }
    assertFalse(
      AppPreferencesRepository.deleteManagedEntityImageIfReplaced(
        filesDir = context.filesDir,
        oldUri = Uri.fromFile(outsideFile).toString(),
        newUri = newUri,
        folderName = "coach_photos",
        centerId = centerId,
      ),
    )
    assertTrue(outsideFile.exists())
    outsideFile.delete()

    // Successful replacement save deletes old managed file and persists newUri!
    val successRes =
      vm.updateCoach(
        actor = managerActor,
        centerId = centerId,
        coachId = existing.coachId,
        name = BilingualText(existing.nameAr, existing.nameTr),
        username = username,
        specialty = existing.specialty,
        phone = "05553334455",
        photoUri = newUri,
      )
    assertTrue("Expected success: ${successRes.exceptionOrNull()}", successRes.isSuccess)
    assertNotEquals(oldUri, successRes.getOrNull()?.photoUri)
    assertEquals(newUri, db.coachDao().getCoachById(centerId, existing.coachId)!!.photoUri)
    assertFalse("Old replaced file should be cleaned up after DB commit", oldFile.exists())
    assertTrue("New file must remain on disk", newFile.exists())
    assertNotNull(AppPreferencesRepository.resolveManagedInternalFile(context.filesDir, newUri, "coach_photos/$centerId"))
  }
}
