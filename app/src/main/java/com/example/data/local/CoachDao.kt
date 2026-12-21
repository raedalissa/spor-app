package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.model.CoachAccountStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface CoachDao {
  @Query("SELECT * FROM coaches WHERE centerId = :centerId ORDER BY nameAr ASC")
  fun observeCoaches(centerId: String): Flow<List<CoachEntity>>

  @Query("SELECT * FROM coaches WHERE centerId = :centerId ORDER BY nameAr ASC")
  suspend fun getCoaches(centerId: String): List<CoachEntity>

  @Query("SELECT * FROM coaches WHERE centerId = :centerId AND status = :status ORDER BY nameAr ASC")
  fun observeCoachesByStatus(centerId: String, status: CoachAccountStatus): Flow<List<CoachEntity>>

  @Query("SELECT * FROM coaches WHERE centerId = :centerId AND coachId = :coachId LIMIT 1")
  suspend fun getCoachById(centerId: String, coachId: String): CoachEntity?

  @Query("SELECT * FROM coaches WHERE centerId = :centerId AND userId = :userId LIMIT 1")
  suspend fun getCoachByUserId(centerId: String, userId: String): CoachEntity?

  @Query("SELECT * FROM coaches WHERE centerId = :centerId AND nationalId = :nationalId LIMIT 1")
  suspend fun getCoachByNationalId(centerId: String, nationalId: String): CoachEntity?

  @Query("UPDATE coaches SET status = :status, updatedAtEpochMs = :updatedAt WHERE centerId = :centerId AND coachId = :coachId")
  suspend fun updateCoachStatus(
    centerId: String,
    coachId: String,
    status: CoachAccountStatus,
    updatedAt: Long,
  )

  @Query("UPDATE coaches SET photoUri = :photoUri, updatedAtEpochMs = :updatedAt WHERE centerId = :centerId AND coachId = :coachId")
  suspend fun updateCoachPhoto(
    centerId: String,
    coachId: String,
    photoUri: String?,
    updatedAt: Long,
  )

  @Query("DELETE FROM coaches WHERE centerId = :centerId AND coachId = :coachId")
  suspend fun deleteCoachById(centerId: String, coachId: String)

  @Query("SELECT COUNT(*) FROM courses WHERE centerId = :centerId AND coachId = :coachId")
  suspend fun countCoursesForCoach(centerId: String, coachId: String): Int

  @Query("SELECT COUNT(*) FROM training_groups WHERE centerId = :centerId AND coachId = :coachId")
  suspend fun countGroupsForCoach(centerId: String, coachId: String): Int

  @Query("SELECT COUNT(*) FROM schedule_sessions WHERE centerId = :centerId AND coachId = :coachId")
  suspend fun countSessionsForCoach(centerId: String, coachId: String): Int

  @Query("SELECT COUNT(*) FROM students WHERE centerId = :centerId AND primaryCoachId = :coachId")
  suspend fun countStudentsForCoach(centerId: String, coachId: String): Int

  @Query(
    "SELECT COUNT(*) FROM coach_assignment_history WHERE centerId = :centerId AND (previousCoachId = :coachId OR newCoachId = :coachId)",
  )
  suspend fun countAssignmentHistoryForCoach(centerId: String, coachId: String): Int

  @Query("SELECT * FROM coach_assignment_history WHERE centerId = :centerId ORDER BY createdAtEpochMs DESC")
  fun observeAssignmentHistory(centerId: String): Flow<List<CoachAssignmentHistoryEntity>>

  @Query(
    "SELECT * FROM coach_assignment_history WHERE centerId = :centerId AND targetType = 'COURSE' AND targetId = :courseId ORDER BY createdAtEpochMs ASC",
  )
  suspend fun getCourseAssignmentHistory(
    centerId: String,
    courseId: String,
  ): List<CoachAssignmentHistoryEntity>

  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun insertAssignmentHistory(item: CoachAssignmentHistoryEntity)

  @Query("DELETE FROM coach_assignment_history WHERE centerId = :centerId")
  suspend fun deleteAssignmentHistoryByCenter(centerId: String)
}
