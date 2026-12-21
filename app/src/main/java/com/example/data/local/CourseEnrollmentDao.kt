package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.model.EnrollmentRequestStatus
import com.example.model.EnrollmentStatus
import com.example.model.NotificationSection
import com.example.model.UserRole
import kotlinx.coroutines.flow.Flow

@Dao
interface CourseEnrollmentDao {
  @Query("SELECT * FROM course_enrollment_requests WHERE centerId = :centerId ORDER BY submittedAtEpochMs DESC")
  fun observeRequestsByCenter(centerId: String): Flow<List<CourseEnrollmentRequestEntity>>

  @Query(
    "SELECT * FROM course_enrollment_requests WHERE centerId = :centerId AND studentId = :studentId ORDER BY submittedAtEpochMs DESC",
  )
  fun observeRequestsByStudent(centerId: String, studentId: String): Flow<List<CourseEnrollmentRequestEntity>>

  @Query(
    "SELECT * FROM course_enrollment_requests WHERE centerId = :centerId AND requestId = :requestId LIMIT 1",
  )
  suspend fun getRequestById(centerId: String, requestId: String): CourseEnrollmentRequestEntity?

  @Query(
    "SELECT * FROM course_enrollment_requests WHERE centerId = :centerId AND studentId = :studentId AND courseId = :courseId ORDER BY submittedAtEpochMs DESC",
  )
  suspend fun getRequestsForStudentAndCourse(
    centerId: String,
    studentId: String,
    courseId: String,
  ): List<CourseEnrollmentRequestEntity>

  @Query(
    "SELECT COUNT(*) FROM enrollments WHERE centerId = :centerId AND groupId = :groupId AND status = :activeStatus",
  )
  suspend fun countActiveEnrollmentsInGroup(
    centerId: String,
    groupId: String,
    activeStatus: EnrollmentStatus = EnrollmentStatus.ACTIVE,
  ): Int

  @Query(
    "SELECT COUNT(*) FROM enrollments WHERE centerId = :centerId AND courseId = :courseId AND status = :activeStatus",
  )
  suspend fun countActiveEnrollmentsInCourse(
    centerId: String,
    courseId: String,
    activeStatus: EnrollmentStatus = EnrollmentStatus.ACTIVE,
  ): Int

  @Query(
    "SELECT COUNT(*) FROM course_enrollment_requests WHERE centerId = :centerId AND status = :status",
  )
  suspend fun countRequestsByStatus(centerId: String, status: EnrollmentRequestStatus): Int

  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun insertRequest(item: CourseEnrollmentRequestEntity)

  @Update suspend fun updateRequest(item: CourseEnrollmentRequestEntity)

  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun insertAuditLog(item: EnrollmentRequestAuditEntity)

  @Query(
    "SELECT * FROM enrollment_request_audit_logs WHERE centerId = :centerId ORDER BY createdAtEpochMs DESC",
  )
  fun observeRequestAudits(centerId: String): Flow<List<EnrollmentRequestAuditEntity>>

  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun insertNotification(item: SectionNotificationEntity)

  @Query(
    "SELECT * FROM section_notifications WHERE centerId = :centerId AND section = :section ORDER BY createdAtEpochMs DESC",
  )
  fun observeSectionNotifications(
    centerId: String,
    section: NotificationSection = NotificationSection.ENROLLMENT_REQUESTS,
  ): Flow<List<SectionNotificationEntity>>

  @Query(
    "UPDATE section_notifications SET isRead = 1 WHERE centerId = :centerId AND notificationId = :notificationId",
  )
  suspend fun markNotificationRead(centerId: String, notificationId: String)

  @Query(
    "UPDATE section_notifications SET isRead = 1 WHERE centerId = :centerId AND section = :section AND recipientRole = :role AND (:recipientEntityId IS NULL OR recipientEntityId = :recipientEntityId)",
  )
  suspend fun markAllSectionNotificationsRead(
    centerId: String,
    section: NotificationSection = NotificationSection.ENROLLMENT_REQUESTS,
    role: UserRole,
    recipientEntityId: String?,
  )

  @Query("DELETE FROM section_notifications WHERE centerId = :centerId")
  suspend fun deleteNotificationsByCenter(centerId: String)

  @Query("DELETE FROM enrollment_request_audit_logs WHERE centerId = :centerId")
  suspend fun deleteRequestAuditsByCenter(centerId: String)

  @Query("DELETE FROM course_enrollment_requests WHERE centerId = :centerId")
  suspend fun deleteRequestsByCenter(centerId: String)
}
