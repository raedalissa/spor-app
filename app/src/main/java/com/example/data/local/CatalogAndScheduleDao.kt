package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.model.ActualClassSessionStatus
import com.example.model.AgeCategoryStatus
import com.example.model.SpecializationStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface CatalogAndScheduleDao {
  // Specializations
  @Query("SELECT * FROM specializations WHERE centerId = :centerId ORDER BY nameAr ASC")
  fun observeSpecializations(centerId: String): Flow<List<SpecializationEntity>>

  @Query("SELECT * FROM specializations WHERE centerId = :centerId ORDER BY nameAr ASC")
  suspend fun getSpecializations(centerId: String): List<SpecializationEntity>

  @Query("SELECT * FROM specializations WHERE centerId = :centerId AND specializationId = :specializationId LIMIT 1")
  suspend fun getSpecialization(centerId: String, specializationId: String): SpecializationEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertSpecializations(items: List<SpecializationEntity>)

  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun insertSpecialization(item: SpecializationEntity)

  @Update
  suspend fun updateSpecialization(item: SpecializationEntity)

  @Query("UPDATE specializations SET status = :status, updatedAtEpochMs = :updatedAt WHERE centerId = :centerId AND specializationId = :specializationId")
  suspend fun updateSpecializationStatus(
    centerId: String,
    specializationId: String,
    status: SpecializationStatus,
    updatedAt: Long,
  )

  @Query("DELETE FROM specializations WHERE centerId = :centerId")
  suspend fun deleteSpecializationsByCenter(centerId: String)

  // Coach Specializations M2M
  @Query("SELECT * FROM coach_specializations WHERE centerId = :centerId")
  fun observeCoachSpecializations(centerId: String): Flow<List<CoachSpecializationEntity>>

  @Query("SELECT * FROM coach_specializations WHERE centerId = :centerId AND coachId = :coachId")
  suspend fun getLinksForCoach(centerId: String, coachId: String): List<CoachSpecializationEntity>

  @Query("SELECT * FROM coach_specializations WHERE centerId = :centerId AND specializationId = :specializationId")
  suspend fun getLinksForSpecialization(centerId: String, specializationId: String): List<CoachSpecializationEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertCoachSpecializations(items: List<CoachSpecializationEntity>)

  @Query("DELETE FROM coach_specializations WHERE centerId = :centerId AND coachId = :coachId")
  suspend fun deleteLinksForCoach(centerId: String, coachId: String)

  @Query("DELETE FROM coach_specializations WHERE centerId = :centerId")
  suspend fun deleteCoachSpecializationsByCenter(centerId: String)

  // Age Categories
  @Query("SELECT * FROM age_categories WHERE centerId = :centerId ORDER BY COALESCE(minAge, 999) ASC, nameAr ASC")
  fun observeAgeCategories(centerId: String): Flow<List<AgeCategoryEntity>>

  @Query("SELECT * FROM age_categories WHERE centerId = :centerId ORDER BY COALESCE(minAge, 999) ASC, nameAr ASC")
  suspend fun getAgeCategories(centerId: String): List<AgeCategoryEntity>

  @Query("SELECT * FROM age_categories WHERE centerId = :centerId AND ageCategoryId = :ageCategoryId LIMIT 1")
  suspend fun getAgeCategory(centerId: String, ageCategoryId: String): AgeCategoryEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertAgeCategories(items: List<AgeCategoryEntity>)

  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun insertAgeCategory(item: AgeCategoryEntity)

  @Update
  suspend fun updateAgeCategory(item: AgeCategoryEntity)

  @Query("UPDATE age_categories SET status = :status, updatedAtEpochMs = :updatedAt WHERE centerId = :centerId AND ageCategoryId = :ageCategoryId")
  suspend fun updateAgeCategoryStatus(
    centerId: String,
    ageCategoryId: String,
    status: AgeCategoryStatus,
    updatedAt: Long,
  )

  @Query("DELETE FROM age_categories WHERE centerId = :centerId")
  suspend fun deleteAgeCategoriesByCenter(centerId: String)

  // Weekly Schedule Slots
  @Query("SELECT * FROM weekly_schedule_slots WHERE centerId = :centerId ORDER BY dayIndex ASC, startMinuteOfDay ASC")
  fun observeWeeklyScheduleSlots(centerId: String): Flow<List<WeeklyScheduleSlotEntity>>

  @Query("SELECT * FROM weekly_schedule_slots WHERE centerId = :centerId AND courseId = :courseId ORDER BY dayIndex ASC, startMinuteOfDay ASC")
  suspend fun getWeeklySlotsForCourse(centerId: String, courseId: String): List<WeeklyScheduleSlotEntity>

  @Query("SELECT * FROM weekly_schedule_slots WHERE centerId = :centerId AND dayIndex = :dayIndex AND isActive = 1")
  suspend fun getActiveWeeklySlotsForDay(centerId: String, dayIndex: Int): List<WeeklyScheduleSlotEntity>

  @Query("SELECT * FROM weekly_schedule_slots WHERE centerId = :centerId AND slotId = :slotId LIMIT 1")
  suspend fun getWeeklySlot(centerId: String, slotId: String): WeeklyScheduleSlotEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertWeeklyScheduleSlots(items: List<WeeklyScheduleSlotEntity>)

  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun insertWeeklyScheduleSlot(item: WeeklyScheduleSlotEntity)

  @Update
  suspend fun updateWeeklyScheduleSlot(item: WeeklyScheduleSlotEntity)

  @Query("DELETE FROM weekly_schedule_slots WHERE centerId = :centerId AND slotId = :slotId")
  suspend fun deleteWeeklyScheduleSlot(centerId: String, slotId: String)

  @Query("DELETE FROM weekly_schedule_slots WHERE centerId = :centerId")
  suspend fun deleteWeeklyScheduleSlotsByCenter(centerId: String)

  // Schedule Change Logs
  @Query("SELECT * FROM schedule_change_logs WHERE centerId = :centerId ORDER BY createdAtEpochMs DESC")
  fun observeScheduleChangeLogs(centerId: String): Flow<List<ScheduleChangeLogEntity>>

  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun insertScheduleChangeLog(item: ScheduleChangeLogEntity)

  @Query("DELETE FROM schedule_change_logs WHERE centerId = :centerId")
  suspend fun deleteScheduleChangeLogsByCenter(centerId: String)

  // Actual Class Sessions
  @Query("SELECT * FROM actual_class_sessions WHERE centerId = :centerId ORDER BY sessionDateIso DESC, startMinuteOfDay ASC")
  fun observeActualClassSessions(centerId: String): Flow<List<ActualClassSessionEntity>>

  @Query("SELECT * FROM actual_class_sessions WHERE centerId = :centerId AND actualSessionId = :actualSessionId LIMIT 1")
  suspend fun getActualClassSession(centerId: String, actualSessionId: String): ActualClassSessionEntity?

  @Query(
    "SELECT * FROM actual_class_sessions WHERE centerId = :centerId AND coachId = :coachId AND status = :status AND approvedForPay = 1 AND sessionDateIso >= :startDateIso AND sessionDateIso <= :endDateIso",
  )
  suspend fun getApprovedExecutedSessionsInPeriod(
    centerId: String,
    coachId: String,
    status: ActualClassSessionStatus,
    startDateIso: String,
    endDateIso: String,
  ): List<ActualClassSessionEntity>

  @Query(
    """
    SELECT * FROM actual_class_sessions
    WHERE centerId = :centerId
      AND (
        (sessionDateIso >= :startDateIso AND sessionDateIso <= :endDateIso)
        OR (originalDateIso IS NOT NULL AND originalDateIso >= :startDateIso AND originalDateIso <= :endDateIso)
      )
    """,
  )
  suspend fun getActualSessionsTouchingPeriod(
    centerId: String,
    startDateIso: String,
    endDateIso: String,
  ): List<ActualClassSessionEntity>

  @Query("SELECT * FROM actual_class_sessions WHERE centerId = :centerId AND sessionDateIso = :dateIso AND coachId = :coachId")
  suspend fun getActualSessionsForCoachOnDate(
    centerId: String,
    dateIso: String,
    coachId: String,
  ): List<ActualClassSessionEntity>

  @Query("SELECT * FROM actual_class_sessions WHERE centerId = :centerId AND sessionDateIso = :dateIso AND groupId = :groupId")
  suspend fun getActualSessionsForGroupOnDate(
    centerId: String,
    dateIso: String,
    groupId: String,
  ): List<ActualClassSessionEntity>

  @Query("SELECT * FROM actual_class_sessions WHERE centerId = :centerId AND slotId = :slotId AND sessionDateIso = :dateIso LIMIT 1")
  suspend fun findActualSessionBySlotAndDate(
    centerId: String,
    slotId: String,
    dateIso: String,
  ): ActualClassSessionEntity?

  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun insertActualClassSession(item: ActualClassSessionEntity)

  @Update
  suspend fun updateActualClassSession(item: ActualClassSessionEntity)

  @Query("DELETE FROM actual_class_sessions WHERE centerId = :centerId")
  suspend fun deleteActualClassSessionsByCenter(centerId: String)
}
