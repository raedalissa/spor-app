package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.model.ActualClassSessionStatus
import com.example.model.AgeCategoryStatus
import com.example.model.CourseDiscipline
import com.example.model.SpecializationStatus

@Entity(
  tableName = "specializations",
  foreignKeys =
    [
      ForeignKey(
        entity = AcademyEntity::class,
        parentColumns = ["centerId"],
        childColumns = ["centerId"],
        onDelete = ForeignKey.CASCADE,
      ),
    ],
  indices = [Index(value = ["centerId"]), Index(value = ["centerId", "status"])],
)
data class SpecializationEntity(
  @PrimaryKey val specializationId: String,
  val centerId: String,
  val nameAr: String,
  val nameTr: String,
  val legacyDiscipline: CourseDiscipline?,
  val status: SpecializationStatus,
  val createdAtEpochMs: Long,
  val updatedAtEpochMs: Long,
)

@Entity(
  tableName = "coach_specializations",
  primaryKeys = ["coachId", "specializationId"],
  foreignKeys =
    [
      ForeignKey(
        entity = AcademyEntity::class,
        parentColumns = ["centerId"],
        childColumns = ["centerId"],
        onDelete = ForeignKey.CASCADE,
      ),
      ForeignKey(
        entity = CoachEntity::class,
        parentColumns = ["coachId"],
        childColumns = ["coachId"],
        onDelete = ForeignKey.CASCADE,
      ),
      ForeignKey(
        entity = SpecializationEntity::class,
        parentColumns = ["specializationId"],
        childColumns = ["specializationId"],
        onDelete = ForeignKey.RESTRICT,
      ),
    ],
  indices =
    [
      Index(value = ["centerId"]),
      Index(value = ["coachId"]),
      Index(value = ["specializationId"]),
    ],
)
data class CoachSpecializationEntity(
  val centerId: String,
  val coachId: String,
  val specializationId: String,
  val createdAtEpochMs: Long,
)

@Entity(
  tableName = "age_categories",
  foreignKeys =
    [
      ForeignKey(
        entity = AcademyEntity::class,
        parentColumns = ["centerId"],
        childColumns = ["centerId"],
        onDelete = ForeignKey.CASCADE,
      ),
    ],
  indices = [Index(value = ["centerId"]), Index(value = ["centerId", "status"])],
)
data class AgeCategoryEntity(
  @PrimaryKey val ageCategoryId: String,
  val centerId: String,
  val nameAr: String,
  val nameTr: String,
  val minAge: Int?,
  val maxAge: Int?,
  val status: AgeCategoryStatus,
  val createdAtEpochMs: Long,
  val updatedAtEpochMs: Long,
)

@Entity(
  tableName = "weekly_schedule_slots",
  foreignKeys =
    [
      ForeignKey(
        entity = AcademyEntity::class,
        parentColumns = ["centerId"],
        childColumns = ["centerId"],
        onDelete = ForeignKey.CASCADE,
      ),
      ForeignKey(
        entity = CourseEntity::class,
        parentColumns = ["courseId"],
        childColumns = ["courseId"],
        onDelete = ForeignKey.CASCADE,
      ),
      ForeignKey(
        entity = TrainingGroupEntity::class,
        parentColumns = ["groupId"],
        childColumns = ["groupId"],
        onDelete = ForeignKey.CASCADE,
      ),
      ForeignKey(
        entity = CoachEntity::class,
        parentColumns = ["coachId"],
        childColumns = ["coachId"],
        onDelete = ForeignKey.RESTRICT,
      ),
    ],
  indices =
    [
      Index(value = ["centerId"]),
      Index(value = ["courseId"]),
      Index(value = ["groupId"]),
      Index(value = ["coachId", "dayIndex"]),
    ],
)
data class WeeklyScheduleSlotEntity(
  @PrimaryKey val slotId: String,
  val centerId: String,
  val courseId: String,
  val groupId: String,
  val coachId: String,
  val dayIndex: Int,
  val startMinuteOfDay: Int,
  val endMinuteOfDay: Int,
  val hallAr: String,
  val hallTr: String,
  val effectiveStartDateIso: String,
  val effectiveEndDateIso: String,
  val isActive: Boolean,
  val createdAtEpochMs: Long,
  val updatedAtEpochMs: Long,
)

@Entity(
  tableName = "schedule_change_logs",
  foreignKeys =
    [
      ForeignKey(
        entity = AcademyEntity::class,
        parentColumns = ["centerId"],
        childColumns = ["centerId"],
        onDelete = ForeignKey.CASCADE,
      ),
      ForeignKey(
        entity = CourseEntity::class,
        parentColumns = ["courseId"],
        childColumns = ["courseId"],
        onDelete = ForeignKey.CASCADE,
      ),
    ],
  indices = [Index(value = ["centerId"]), Index(value = ["courseId"])],
)
data class ScheduleChangeLogEntity(
  @PrimaryKey val logId: String,
  val centerId: String,
  val courseId: String,
  val slotId: String?,
  val actualSessionId: String?,
  val actionType: String,
  val summary: String,
  val reason: String,
  val performedBy: String,
  val createdAtEpochMs: Long,
)

@Entity(
  tableName = "actual_class_sessions",
  foreignKeys =
    [
      ForeignKey(
        entity = AcademyEntity::class,
        parentColumns = ["centerId"],
        childColumns = ["centerId"],
        onDelete = ForeignKey.CASCADE,
      ),
      ForeignKey(
        entity = CourseEntity::class,
        parentColumns = ["courseId"],
        childColumns = ["courseId"],
        onDelete = ForeignKey.RESTRICT,
      ),
      ForeignKey(
        entity = TrainingGroupEntity::class,
        parentColumns = ["groupId"],
        childColumns = ["groupId"],
        onDelete = ForeignKey.RESTRICT,
      ),
      ForeignKey(
        entity = CoachEntity::class,
        parentColumns = ["coachId"],
        childColumns = ["coachId"],
        onDelete = ForeignKey.RESTRICT,
      ),
    ],
  indices =
    [
      Index(value = ["centerId"]),
      Index(value = ["centerId", "sessionDateIso"]),
      Index(value = ["courseId"]),
      Index(value = ["coachId"]),
      Index(value = ["groupId"]),
    ],
)
data class ActualClassSessionEntity(
  @PrimaryKey val actualSessionId: String,
  val centerId: String,
  val courseId: String,
  val groupId: String,
  val slotId: String?,
  val coachId: String,
  val sessionDateIso: String,
  val startMinuteOfDay: Int,
  val endMinuteOfDay: Int,
  val hallAr: String,
  val hallTr: String,
  val status: ActualClassSessionStatus,
  val approvedForPay: Boolean,
  val originalDateIso: String?,
  val originalStartMinuteOfDay: Int?,
  val originalEndMinuteOfDay: Int?,
  val originalCoachId: String?,
  val changeReason: String,
  val notes: String,
  val modifiedBy: String?,
  val modifiedAtEpochMs: Long?,
  val executedAtEpochMs: Long?,
  val createdAtEpochMs: Long,
  val updatedAtEpochMs: Long,
)
