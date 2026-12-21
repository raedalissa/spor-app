package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import com.example.model.QrTokenStatus
import com.example.model.QrTokenType
import kotlinx.coroutines.flow.Flow

@Dao
interface AttendanceDao {
  @Query("SELECT * FROM qr_tokens WHERE centerId = :centerId ORDER BY issuedAtEpochMs DESC")
  fun observeQrTokens(centerId: String): Flow<List<QrTokenEntity>>

  @Query(
    "SELECT * FROM qr_tokens WHERE centerId = :centerId AND tokenType = :tokenType AND status = 'ACTIVE' ORDER BY issuedAtEpochMs DESC LIMIT 1",
  )
  suspend fun getActiveTokenByType(centerId: String, tokenType: QrTokenType): QrTokenEntity?

  @Query(
    "SELECT * FROM qr_tokens WHERE tokenHash = :tokenHash LIMIT 1",
  )
  suspend fun findTokenByHash(tokenHash: String): QrTokenEntity?

  @Query(
    "UPDATE qr_tokens SET status = :revokedStatus, revokedAtEpochMs = :revokedAtEpochMs WHERE centerId = :centerId AND tokenType = :tokenType AND status = 'ACTIVE'",
  )
  suspend fun revokeActiveTokensByType(
    centerId: String,
    tokenType: QrTokenType,
    revokedAtEpochMs: Long,
    revokedStatus: QrTokenStatus = QrTokenStatus.REVOKED,
  )

  @Query(
    "UPDATE qr_tokens SET status = :revokedStatus, revokedAtEpochMs = :revokedAtEpochMs WHERE centerId = :centerId AND tokenType = :tokenType AND courseId = :courseId AND ((:sessionId IS NULL AND sessionId IS NULL) OR sessionId = :sessionId) AND status = 'ACTIVE'",
  )
  suspend fun revokeActiveCourseTokens(
    centerId: String,
    tokenType: QrTokenType,
    courseId: String,
    sessionId: String?,
    revokedAtEpochMs: Long,
    revokedStatus: QrTokenStatus = QrTokenStatus.REVOKED,
  )

  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun insertQrToken(token: QrTokenEntity)

  @Query("SELECT * FROM academy_attendance_logs WHERE centerId = :centerId ORDER BY checkInEpochMs DESC")
  fun observeAcademyAttendanceLogs(centerId: String): Flow<List<AcademyAttendanceEntity>>

  @Query("SELECT * FROM academy_attendance_logs WHERE centerId = :centerId ORDER BY checkInEpochMs DESC")
  suspend fun getAllAcademyAttendanceLogs(centerId: String): List<AcademyAttendanceEntity>

  @Query(
    "SELECT * FROM academy_attendance_logs WHERE centerId = :centerId AND studentId = :studentId AND status = 'OPEN' LIMIT 1",
  )
  suspend fun getOpenAttendanceForStudent(centerId: String, studentId: String): AcademyAttendanceEntity?

  @Query(
    "SELECT * FROM academy_attendance_logs WHERE centerId = :centerId AND studentId = :studentId AND dateIso = :dateIso ORDER BY checkInEpochMs DESC",
  )
  suspend fun getAttendanceForStudentOnDate(
    centerId: String,
    studentId: String,
    dateIso: String,
  ): List<AcademyAttendanceEntity>

  @Query(
    "SELECT * FROM academy_attendance_logs WHERE centerId = :centerId AND attendanceId = :attendanceId LIMIT 1",
  )
  suspend fun getAttendanceById(centerId: String, attendanceId: String): AcademyAttendanceEntity?

  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun insertAttendanceLog(entity: AcademyAttendanceEntity)

  @Query(
    "UPDATE academy_attendance_logs SET checkOutTime = :checkOutTime, checkOutEpochMs = :checkOutEpochMs, status = 'COMPLETED', openLockKey = NULL, checkOutTokenId = :checkOutTokenId WHERE attendanceId = :attendanceId AND centerId = :centerId AND status = 'OPEN'",
  )
  suspend fun closeOpenAttendanceLog(
    attendanceId: String,
    centerId: String,
    checkOutTime: String,
    checkOutEpochMs: Long,
    checkOutTokenId: String?,
  ): Int

  @Upsert
  suspend fun upsertAttendanceLog(entity: AcademyAttendanceEntity)

  @Query("SELECT * FROM attendance_audit_logs WHERE centerId = :centerId ORDER BY createdAtEpochMs DESC")
  fun observeAttendanceAuditLogs(centerId: String): Flow<List<AttendanceAuditLogEntity>>

  @Query(
    "SELECT * FROM attendance_audit_logs WHERE centerId = :centerId AND attendanceId = :attendanceId ORDER BY createdAtEpochMs DESC",
  )
  suspend fun getAuditLogsForAttendance(
    centerId: String,
    attendanceId: String,
  ): List<AttendanceAuditLogEntity>

  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun insertAttendanceAuditLog(entity: AttendanceAuditLogEntity)

  @Query("SELECT * FROM schedule_sessions WHERE centerId = :centerId AND sessionId = :sessionId LIMIT 1")
  suspend fun getScheduleSessionById(centerId: String, sessionId: String): ScheduleSessionEntity?

  @Query("SELECT * FROM attendance_records WHERE centerId = :centerId AND recordId = :recordId LIMIT 1")
  suspend fun getCourseAttendanceById(centerId: String, recordId: String): AttendanceRecordEntity?

  @Query("SELECT * FROM attendance_records WHERE centerId = :centerId AND dedupeKey = :dedupeKey LIMIT 1")
  suspend fun getCourseAttendanceByDedupeKey(
    centerId: String,
    dedupeKey: String,
  ): AttendanceRecordEntity?

  @Query(
    "SELECT * FROM attendance_records WHERE centerId = :centerId AND studentId = :studentId AND courseId = :courseId AND dateIso = :dateIso LIMIT 1",
  )
  suspend fun getCourseAttendanceForStudentDate(
    centerId: String,
    studentId: String,
    courseId: String,
    dateIso: String,
  ): AttendanceRecordEntity?

  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun insertCourseAttendanceRecord(entity: AttendanceRecordEntity)

  @Query("SELECT * FROM attendance_settings WHERE centerId = :centerId LIMIT 1")
  fun observeAttendanceSettings(centerId: String): Flow<AttendanceSettingsEntity?>

  @Query("SELECT * FROM attendance_settings WHERE centerId = :centerId LIMIT 1")
  suspend fun getAttendanceSettings(centerId: String): AttendanceSettingsEntity?

  @Upsert
  suspend fun upsertAttendanceSettings(entity: AttendanceSettingsEntity)

  @Query(
    "SELECT * FROM student_notes WHERE centerId = :centerId ORDER BY createdAtEpochMs DESC",
  )
  fun observeAllStudentNotes(centerId: String): Flow<List<StudentNoteEntity>>

  @Query(
    "SELECT * FROM student_notes WHERE centerId = :centerId AND studentId = :studentId ORDER BY createdAtEpochMs DESC",
  )
  fun observeStudentNotes(centerId: String, studentId: String): Flow<List<StudentNoteEntity>>

  @Query(
    "SELECT * FROM student_notes WHERE centerId = :centerId AND studentId = :studentId ORDER BY createdAtEpochMs DESC",
  )
  suspend fun getStudentNotes(centerId: String, studentId: String): List<StudentNoteEntity>

  @Query("SELECT * FROM student_notes WHERE centerId = :centerId AND noteId = :noteId LIMIT 1")
  suspend fun getStudentNoteById(centerId: String, noteId: String): StudentNoteEntity?

  @Upsert
  suspend fun upsertStudentNote(entity: StudentNoteEntity)

  @Query(
    "SELECT * FROM student_note_audit_logs WHERE centerId = :centerId ORDER BY editedAtEpochMs DESC",
  )
  fun observeAllStudentNoteAuditLogs(centerId: String): Flow<List<StudentNoteAuditLogEntity>>

  @Query(
    "SELECT * FROM student_note_audit_logs WHERE centerId = :centerId AND noteId = :noteId ORDER BY editedAtEpochMs DESC",
  )
  suspend fun getStudentNoteAuditLogs(
    centerId: String,
    noteId: String,
  ): List<StudentNoteAuditLogEntity>

  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun insertStudentNoteAuditLog(entity: StudentNoteAuditLogEntity)

  @Query("DELETE FROM student_note_audit_logs WHERE centerId = :centerId")
  suspend fun deleteStudentNoteAuditLogsByCenter(centerId: String)

  @Query("DELETE FROM student_notes WHERE centerId = :centerId")
  suspend fun deleteStudentNotesByCenter(centerId: String)

  @Query("DELETE FROM attendance_settings WHERE centerId = :centerId")
  suspend fun deleteAttendanceSettingsByCenter(centerId: String)

  @Query("DELETE FROM attendance_audit_logs WHERE centerId = :centerId")
  suspend fun deleteAttendanceAuditLogsByCenter(centerId: String)

  @Query("DELETE FROM academy_attendance_logs WHERE centerId = :centerId")
  suspend fun deleteAcademyAttendanceByCenter(centerId: String)

  @Query("DELETE FROM qr_tokens WHERE centerId = :centerId")
  suspend fun deleteQrTokensByCenter(centerId: String)
}
