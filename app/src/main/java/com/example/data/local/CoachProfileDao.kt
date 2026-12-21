package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface CoachProfileDao {
  @Query("SELECT * FROM coach_profiles WHERE centerId = :centerId")
  fun observeCoachProfiles(centerId: String): Flow<List<CoachProfileEntity>>

  @Query("SELECT * FROM coach_profiles WHERE centerId = :centerId AND coachId = :coachId LIMIT 1")
  suspend fun getCoachProfile(centerId: String, coachId: String): CoachProfileEntity?

  @Upsert
  suspend fun upsertCoachProfile(entity: CoachProfileEntity)

  @Query("SELECT * FROM coach_documents WHERE centerId = :centerId ORDER BY createdAtEpochMs DESC")
  fun observeCoachDocuments(centerId: String): Flow<List<CoachDocumentEntity>>

  @Query("SELECT * FROM coach_documents WHERE centerId = :centerId AND coachId = :coachId ORDER BY createdAtEpochMs DESC")
  suspend fun getDocumentsForCoach(centerId: String, coachId: String): List<CoachDocumentEntity>

  @Query("SELECT * FROM coach_documents WHERE centerId = :centerId AND documentId = :documentId LIMIT 1")
  suspend fun getDocumentById(centerId: String, documentId: String): CoachDocumentEntity?

  @Upsert
  suspend fun upsertCoachDocument(entity: CoachDocumentEntity)

  @Query("DELETE FROM coach_documents WHERE centerId = :centerId AND documentId = :documentId")
  suspend fun deleteCoachDocument(centerId: String, documentId: String)

  @Query("SELECT * FROM coach_evaluations WHERE centerId = :centerId ORDER BY evaluationDateIso DESC, createdAtEpochMs DESC")
  fun observeCoachEvaluations(centerId: String): Flow<List<CoachEvaluationEntity>>

  @Query("SELECT * FROM coach_evaluations WHERE centerId = :centerId AND coachId = :coachId ORDER BY evaluationDateIso DESC, createdAtEpochMs DESC")
  suspend fun getEvaluationsForCoach(centerId: String, coachId: String): List<CoachEvaluationEntity>

  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun insertCoachEvaluation(entity: CoachEvaluationEntity)

  @Query("SELECT * FROM coach_profile_audit_logs WHERE centerId = :centerId ORDER BY createdAtEpochMs DESC")
  fun observeCoachAuditLogs(centerId: String): Flow<List<CoachProfileAuditLogEntity>>

  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun insertCoachAuditLog(entity: CoachProfileAuditLogEntity)

  @Query("SELECT * FROM student_edit_requests WHERE centerId = :centerId ORDER BY submittedAtEpochMs DESC")
  fun observeStudentEditRequests(centerId: String): Flow<List<StudentEditRequestEntity>>

  @Query("SELECT * FROM student_edit_requests WHERE centerId = :centerId AND studentId = :studentId ORDER BY submittedAtEpochMs DESC")
  suspend fun getEditRequestsForStudent(centerId: String, studentId: String): List<StudentEditRequestEntity>

  @Query("SELECT * FROM student_edit_requests WHERE centerId = :centerId AND requestId = :requestId LIMIT 1")
  suspend fun getEditRequestById(centerId: String, requestId: String): StudentEditRequestEntity?

  @Query("SELECT * FROM student_edit_requests WHERE requestId = :requestId LIMIT 1")
  suspend fun findEditRequestByIdGlobal(requestId: String): StudentEditRequestEntity?

  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun insertStudentEditRequest(entity: StudentEditRequestEntity)

  @Upsert
  suspend fun upsertStudentEditRequest(entity: StudentEditRequestEntity)

  @Query("DELETE FROM coach_profile_audit_logs WHERE centerId = :centerId")
  suspend fun deleteAuditLogsByCenter(centerId: String)

  @Query("DELETE FROM coach_evaluations WHERE centerId = :centerId")
  suspend fun deleteEvaluationsByCenter(centerId: String)

  @Query("DELETE FROM coach_documents WHERE centerId = :centerId")
  suspend fun deleteDocumentsByCenter(centerId: String)

  @Query("DELETE FROM coach_profiles WHERE centerId = :centerId")
  suspend fun deleteProfilesByCenter(centerId: String)

  @Query("DELETE FROM student_edit_requests WHERE centerId = :centerId")
  suspend fun deleteStudentEditRequestsByCenter(centerId: String)
}
