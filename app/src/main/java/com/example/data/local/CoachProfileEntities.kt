package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.model.CoachDocumentType
import com.example.model.ProfileEditRequestStatus

@Entity(
  tableName = "coach_profiles",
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
    ],
  indices = [Index(value = ["centerId"])],
)
data class CoachProfileEntity(
  @PrimaryKey val coachId: String,
  val centerId: String,
  val joinDateIso: String = "",
  val bio: String = "",
  val qualifications: String = "",
  val certifications: String = "",
  val completedCourses: String = "",
  val experience: String = "",
  val achievements: String = "",
  val skills: String = "",
  val adminNotes: String = "",
  @ColumnInfo(defaultValue = "1") val allowCoachViewFinance: Boolean = true,
  val updatedBy: String = "",
  val updatedAtEpochMs: Long = 0L,
)

@Entity(
  tableName = "coach_documents",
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
    ],
  indices =
    [
      Index(value = ["centerId"]),
      Index(value = ["coachId"]),
      Index(value = ["centerId", "coachId"]),
    ],
)
data class CoachDocumentEntity(
  @PrimaryKey val documentId: String,
  val centerId: String,
  val coachId: String,
  val title: String,
  val docType: CoachDocumentType = CoachDocumentType.CERTIFICATE,
  val relativePath: String,
  val mimeType: String = "image/jpeg",
  val issueDateIso: String = "",
  val notes: String = "",
  val uploadedByUserId: String = "",
  val createdAtEpochMs: Long,
)

@Entity(
  tableName = "coach_evaluations",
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
    ],
  indices =
    [
      Index(value = ["centerId"]),
      Index(value = ["coachId"]),
      Index(value = ["centerId", "coachId"]),
    ],
)
data class CoachEvaluationEntity(
  @PrimaryKey val evaluationId: String,
  val centerId: String,
  val coachId: String,
  val evaluatorUserId: String,
  val evaluatorName: String,
  val rating: Int,
  val summary: String,
  val strengths: String = "",
  val improvements: String = "",
  val evaluationDateIso: String,
  val createdAtEpochMs: Long,
)

@Entity(
  tableName = "coach_profile_audit_logs",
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
    ],
  indices =
    [
      Index(value = ["centerId"]),
      Index(value = ["coachId"]),
      Index(value = ["centerId", "coachId"]),
    ],
)
data class CoachProfileAuditLogEntity(
  @PrimaryKey val auditId: String,
  val centerId: String,
  val coachId: String,
  val actionType: String,
  val sectionName: String,
  val oldValue: String,
  val newValue: String,
  val reason: String,
  val performedByUserId: String,
  val performedByName: String,
  val performedByRole: String,
  val createdAtEpochMs: Long,
)

@Entity(
  tableName = "student_edit_requests",
  foreignKeys =
    [
      ForeignKey(
        entity = AcademyEntity::class,
        parentColumns = ["centerId"],
        childColumns = ["centerId"],
        onDelete = ForeignKey.CASCADE,
      ),
      ForeignKey(
        entity = StudentEntity::class,
        parentColumns = ["studentId"],
        childColumns = ["studentId"],
        onDelete = ForeignKey.CASCADE,
      ),
    ],
  indices =
    [
      Index(value = ["centerId"]),
      Index(value = ["studentId"]),
      Index(value = ["centerId", "studentId"]),
      Index(value = ["centerId", "status"]),
    ],
)
data class StudentEditRequestEntity(
  @PrimaryKey val requestId: String,
  val centerId: String,
  val studentId: String,
  val submittedByUserId: String,
  val requestedPhone: String,
  val requestedSecondaryPhone: String = "",
  val requestedEmail: String = "",
  val requestedCountry: String = "",
  val requestedCity: String = "",
  val requestedDistrict: String = "",
  val requestedStreetAddress: String = "",
  val requestedEmergencyName: String = "",
  val requestedEmergencyPhone: String = "",
  val requestedNotes: String = "",
  val status: ProfileEditRequestStatus = ProfileEditRequestStatus.PENDING,
  val reviewNote: String = "",
  val reviewedByUserId: String? = null,
  val reviewedByName: String? = null,
  val submittedAtEpochMs: Long,
  val reviewedAtEpochMs: Long? = null,
)
