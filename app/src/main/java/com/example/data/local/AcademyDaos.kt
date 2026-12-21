package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import androidx.room.Upsert
import com.example.model.AttendanceStatus
import com.example.model.SubscriptionStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface CoreAcademyDao {
  @Query("SELECT COUNT(*) FROM academies") suspend fun countAcademies(): Int

  @Query("SELECT * FROM academies WHERE centerId = :centerId LIMIT 1")
  fun observeAcademy(centerId: String): Flow<AcademyEntity?>

  @Query("SELECT * FROM academies WHERE centerId = :centerId LIMIT 1")
  suspend fun getAcademy(centerId: String): AcademyEntity?

  @Query("SELECT * FROM academies")
  suspend fun getAllAcademies(): List<AcademyEntity>

  @Upsert suspend fun upsertAcademy(entity: AcademyEntity)

  @Query("SELECT * FROM users WHERE centerId = :centerId")
  fun observeUsers(centerId: String): Flow<List<UserEntity>>

  @Query("SELECT * FROM users WHERE centerId = :centerId AND userId = :userId LIMIT 1")
  fun observeUser(centerId: String, userId: String): Flow<UserEntity?>

  @Query("SELECT * FROM users WHERE userId = :userId AND centerId = :centerId LIMIT 1")
  suspend fun getUser(centerId: String, userId: String): UserEntity?

  @Query("SELECT * FROM users WHERE centerId = :centerId AND role = :role LIMIT 1")
  suspend fun getFirstUserByRole(centerId: String, role: String): UserEntity?

  @Query("SELECT * FROM users WHERE centerId = :centerId AND role = :role")
  suspend fun getUsersByRole(centerId: String, role: String): List<UserEntity>

  @Query(
    "SELECT * FROM users WHERE centerId = :centerId AND role = :role AND username = :username LIMIT 1",
  )
  suspend fun getUserByUsernameAndRole(
    centerId: String,
    role: String,
    username: String,
  ): UserEntity?

  @Query(
    "SELECT * FROM users WHERE role = :role AND username = :username",
  )
  suspend fun findUsersByRoleAndUsernameAcrossCenters(
    role: String,
    username: String,
  ): List<UserEntity>

  @Query("SELECT * FROM users WHERE centerId = :centerId AND (username = :username OR LOWER(username) = LOWER(:username)) LIMIT 1")
  suspend fun getUserByUsername(centerId: String, username: String): UserEntity?

  @Query(
    "SELECT * FROM users WHERE centerId = :centerId AND role IN ('COACH', 'MANAGER') AND (username = :username OR LOWER(username) = LOWER(:username)) LIMIT 1",
  )
  suspend fun getStaffUserByUsername(centerId: String, username: String): UserEntity?

  @Query("SELECT * FROM users WHERE username = :username OR LOWER(username) = LOWER(:username)")
  suspend fun findUsersByUsernameAcrossCenters(username: String): List<UserEntity>

  @Query("SELECT * FROM users WHERE centerId = :centerId AND linkedEntityId = :linkedEntityId LIMIT 1")
  suspend fun getUserByLinkedEntityId(centerId: String, linkedEntityId: String): UserEntity?

  @Query("SELECT * FROM coaches WHERE centerId = :centerId AND (userId = :userId OR coachId = :userId) LIMIT 1")
  suspend fun getCoachByUserId(centerId: String, userId: String): CoachEntity?

  @Query("SELECT * FROM students WHERE centerId = :centerId AND nationalId = :nationalId LIMIT 1")
  suspend fun getStudentByNationalId(centerId: String, nationalId: String): StudentEntity?

  @Query("SELECT * FROM students WHERE centerId = :centerId AND (studentId = :idOrUserId OR userId = :idOrUserId OR nationalId = :idOrUserId) LIMIT 1")
  suspend fun getStudentByUserIdOrNationalId(centerId: String, idOrUserId: String): StudentEntity?

  @Query("SELECT * FROM managers WHERE centerId = :centerId AND (managerId = :idOrUserId OR userId = :idOrUserId) LIMIT 1")
  suspend fun getManagerByIdOrUserId(centerId: String, idOrUserId: String): ManagerEntity?

  @Query("SELECT * FROM managers WHERE centerId = :centerId LIMIT 1")
  suspend fun getFirstManager(centerId: String): ManagerEntity?

  @Query(
    "SELECT EXISTS(SELECT 1 FROM users WHERE centerId = :centerId AND username = :username AND (:excludeLinkedEntityId = '' OR linkedEntityId != :excludeLinkedEntityId))",
  )
  suspend fun existsUsername(
    centerId: String,
    username: String,
    excludeLinkedEntityId: String = "",
  ): Boolean

  @Query(
    "UPDATE users SET username = :username, passwordHash = :passwordHash, passwordSalt = :passwordSalt, mustChangePassword = :mustChangePassword WHERE centerId = :centerId AND userId = :userId",
  )
  suspend fun updateUserCredentials(
    centerId: String,
    userId: String,
    username: String,
    passwordHash: String,
    passwordSalt: String,
    mustChangePassword: Boolean,
  )

  @Query(
    "UPDATE users SET username = :username, displayNameAr = :displayNameAr, displayNameTr = :displayNameTr, email = :email WHERE centerId = :centerId AND userId = :userId",
  )
  suspend fun syncStudentUserProfile(
    centerId: String,
    userId: String,
    username: String?,
    displayNameAr: String,
    displayNameTr: String,
    email: String,
  )

  @Query(
    "UPDATE users SET mustChangePassword = :mustChangePassword WHERE centerId = :centerId AND userId = :userId",
  )
  suspend fun updateUserMustChangePassword(
    centerId: String,
    userId: String,
    mustChangePassword: Boolean,
  )

  @Query("DELETE FROM users WHERE centerId = :centerId AND userId = :userId")
  suspend fun deleteUserById(centerId: String, userId: String)

  @Query(
    "UPDATE users SET username = :username, displayNameAr = :displayNameAr, displayNameTr = :displayNameTr, email = :email WHERE centerId = :centerId AND userId = :userId",
  )
  suspend fun syncUserProfile(
    centerId: String,
    userId: String,
    username: String,
    displayNameAr: String,
    displayNameTr: String,
    email: String,
  )

  @Upsert suspend fun upsertUser(item: UserEntity)

  @Upsert suspend fun upsertUsers(items: List<UserEntity>)

  @Upsert suspend fun upsertManagers(items: List<ManagerEntity>)

  @Query("SELECT * FROM coaches WHERE centerId = :centerId")
  fun observeCoaches(centerId: String): Flow<List<CoachEntity>>

  @Query("SELECT * FROM coaches WHERE centerId = :centerId")
  suspend fun getCoaches(centerId: String): List<CoachEntity>

  @Query("SELECT * FROM coaches WHERE centerId = :centerId AND coachId = :coachId LIMIT 1")
  suspend fun getCoach(centerId: String, coachId: String): CoachEntity?

  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun insertCoach(item: CoachEntity)

  @Update suspend fun updateCoach(item: CoachEntity)

  @Upsert suspend fun upsertCoach(item: CoachEntity)

  @Upsert suspend fun upsertCoaches(items: List<CoachEntity>)

  @Query("SELECT * FROM students WHERE centerId = :centerId AND isActive = 1")
  fun observeStudents(centerId: String): Flow<List<StudentEntity>>

  @Query("SELECT * FROM students WHERE centerId = :centerId AND isActive = 1")
  suspend fun getActiveStudents(centerId: String): List<StudentEntity>

  @Query("SELECT * FROM students WHERE centerId = :centerId AND studentId = :studentId LIMIT 1")
  suspend fun getStudent(centerId: String, studentId: String): StudentEntity?

  @Query(
    "SELECT EXISTS(SELECT 1 FROM students WHERE centerId = :centerId AND nationalId = :nationalId AND (:excludeStudentId = '' OR studentId != :excludeStudentId))",
  )
  suspend fun existsStudentWithNationalId(
    centerId: String,
    nationalId: String,
    excludeStudentId: String = "",
  ): Boolean

  @Upsert suspend fun upsertStudent(item: StudentEntity)

  @Update suspend fun updateStudent(item: StudentEntity)

  @Upsert suspend fun upsertStudents(items: List<StudentEntity>)

  @Query(
    "UPDATE students SET nameAr = :nameAr, nameTr = :nameTr, phone = :phone, age = :age, beltOrLevelAr = :beltAr, beltOrLevelTr = :beltTr WHERE centerId = :centerId AND studentId = :studentId",
  )
  suspend fun updateStudentProfile(
    centerId: String,
    studentId: String,
    nameAr: String,
    nameTr: String,
    phone: String,
    age: Int,
    beltAr: String,
    beltTr: String,
  )

  @Query("SELECT * FROM courses WHERE centerId = :centerId")
  fun observeCourses(centerId: String): Flow<List<CourseEntity>>

  @Query("SELECT * FROM courses WHERE centerId = :centerId AND courseId = :courseId LIMIT 1")
  suspend fun getCourse(centerId: String, courseId: String): CourseEntity?

  @Query("SELECT * FROM courses WHERE centerId = :centerId")
  suspend fun getCourses(centerId: String): List<CourseEntity>

  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun insertCourse(item: CourseEntity)

  @Update suspend fun updateCourse(item: CourseEntity)

  @Upsert suspend fun upsertCourse(item: CourseEntity)

  @Upsert suspend fun upsertCourses(items: List<CourseEntity>)

  @Query("SELECT * FROM training_groups WHERE centerId = :centerId")
  fun observeTrainingGroups(centerId: String): Flow<List<TrainingGroupEntity>>

  @Query("SELECT * FROM training_groups WHERE centerId = :centerId AND groupId = :groupId LIMIT 1")
  suspend fun getTrainingGroup(centerId: String, groupId: String): TrainingGroupEntity?

  @Query("SELECT * FROM training_groups WHERE centerId = :centerId AND courseId = :courseId LIMIT 1")
  suspend fun getPrimaryGroupForCourse(centerId: String, courseId: String): TrainingGroupEntity?

  @Query("SELECT * FROM training_groups WHERE centerId = :centerId AND courseId = :courseId")
  suspend fun getGroupsForCourse(centerId: String, courseId: String): List<TrainingGroupEntity>

  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun insertTrainingGroup(item: TrainingGroupEntity)

  @Update suspend fun updateTrainingGroup(item: TrainingGroupEntity)

  @Upsert suspend fun upsertTrainingGroup(item: TrainingGroupEntity)

  @Upsert suspend fun upsertTrainingGroups(items: List<TrainingGroupEntity>)
}

@Dao
interface OperationsDao {
  @Query("SELECT * FROM enrollments WHERE centerId = :centerId")
  fun observeEnrollments(centerId: String): Flow<List<EnrollmentEntity>>

  @Query(
    "SELECT * FROM enrollments WHERE centerId = :centerId AND studentId = :studentId ORDER BY enrolledAtEpochMs DESC LIMIT 1",
  )
  suspend fun getLatestEnrollmentForStudent(centerId: String, studentId: String): EnrollmentEntity?

  @Query(
    "SELECT * FROM enrollments WHERE centerId = :centerId AND studentId = :studentId AND courseId = :courseId LIMIT 1",
  )
  suspend fun getEnrollmentForStudentAndCourse(
    centerId: String,
    studentId: String,
    courseId: String,
  ): EnrollmentEntity?

  @Query("SELECT * FROM enrollments WHERE centerId = :centerId AND enrollmentId = :enrollmentId LIMIT 1")
  suspend fun getEnrollmentById(centerId: String, enrollmentId: String): EnrollmentEntity?

  @Query("SELECT * FROM enrollments WHERE centerId = :centerId AND groupId = :groupId")
  suspend fun getEnrollmentsForGroup(centerId: String, groupId: String): List<EnrollmentEntity>

  @Upsert suspend fun upsertEnrollment(item: EnrollmentEntity)

  @Upsert suspend fun upsertEnrollments(items: List<EnrollmentEntity>)

  @Query("SELECT * FROM schedule_sessions WHERE centerId = :centerId ORDER BY dayIndex ASC, timeRange ASC")
  fun observeScheduleSessions(centerId: String): Flow<List<ScheduleSessionEntity>>

  @Query("SELECT * FROM schedule_sessions WHERE centerId = :centerId AND courseId = :courseId LIMIT 1")
  suspend fun getFirstSessionForCourse(centerId: String, courseId: String): ScheduleSessionEntity?

  @Query("SELECT * FROM schedule_sessions WHERE centerId = :centerId AND courseId = :courseId")
  suspend fun getSessionsForCourse(centerId: String, courseId: String): List<ScheduleSessionEntity>

  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun insertScheduleSession(item: ScheduleSessionEntity)

  @Update suspend fun updateScheduleSession(item: ScheduleSessionEntity)

  @Upsert suspend fun upsertScheduleSession(item: ScheduleSessionEntity)

  @Upsert suspend fun upsertScheduleSessions(items: List<ScheduleSessionEntity>)

  @Query("DELETE FROM schedule_sessions WHERE centerId = :centerId AND sessionId = :sessionId")
  suspend fun deleteScheduleSession(centerId: String, sessionId: String)

  @Query(
    "SELECT * FROM attendance_records WHERE centerId = :centerId AND dateIso = :dateIso ORDER BY recordedAtEpochMs DESC",
  )
  fun observeAttendanceForDate(centerId: String, dateIso: String): Flow<List<AttendanceRecordEntity>>

  @Query("SELECT * FROM attendance_records WHERE centerId = :centerId")
  suspend fun getAllAttendanceForCenter(centerId: String): List<AttendanceRecordEntity>

  @Query(
    "SELECT * FROM attendance_records WHERE centerId = :centerId AND studentId = :studentId AND dateIso = :dateIso LIMIT 1",
  )
  suspend fun getAttendanceForStudentOnDate(
    centerId: String,
    studentId: String,
    dateIso: String,
  ): AttendanceRecordEntity?

  @Query(
    "UPDATE attendance_records SET status = :status, checkInTime = :checkInTime WHERE centerId = :centerId AND studentId = :studentId AND dateIso = :dateIso",
  )
  suspend fun updateAttendanceStatusForDate(
    centerId: String,
    studentId: String,
    dateIso: String,
    status: AttendanceStatus,
    checkInTime: String,
  )

  @Query(
    "UPDATE attendance_records SET status = :presentStatus, checkInTime = CASE WHEN checkInTime = '--:--' THEN :defaultTime ELSE checkInTime END WHERE centerId = :centerId AND dateIso = :dateIso",
  )
  suspend fun markAllPresentForDate(
    centerId: String,
    dateIso: String,
    presentStatus: AttendanceStatus = AttendanceStatus.PRESENT,
    defaultTime: String = "18:55",
  )

  @Upsert suspend fun upsertAttendanceRecord(item: AttendanceRecordEntity)

  @Upsert suspend fun upsertAttendanceRecords(items: List<AttendanceRecordEntity>)

  @Query("SELECT * FROM subscriptions WHERE centerId = :centerId ORDER BY endDateEpochMs DESC")
  fun observeSubscriptions(centerId: String): Flow<List<SubscriptionEntity>>

  @Query(
    "SELECT * FROM subscriptions WHERE centerId = :centerId AND subscriptionId = :subscriptionId LIMIT 1",
  )
  suspend fun getSubscriptionById(centerId: String, subscriptionId: String): SubscriptionEntity?

  @Query(
    "SELECT * FROM subscriptions WHERE centerId = :centerId AND enrollmentId = :enrollmentId LIMIT 1",
  )
  suspend fun getSubscriptionByEnrollment(centerId: String, enrollmentId: String): SubscriptionEntity?

  @Query(
    "SELECT EXISTS(SELECT 1 FROM subscriptions WHERE centerId = :centerId AND enrollmentId = :enrollmentId)",
  )
  suspend fun existsSubscriptionForEnrollment(centerId: String, enrollmentId: String): Boolean

  @Query(
    "SELECT * FROM subscriptions WHERE centerId = :centerId AND studentId = :studentId ORDER BY endDateEpochMs DESC LIMIT 1",
  )
  suspend fun getLatestSubscriptionForStudent(centerId: String, studentId: String): SubscriptionEntity?

  @Query("SELECT * FROM subscriptions WHERE centerId = :centerId")
  suspend fun getAllSubscriptionsForCenter(centerId: String): List<SubscriptionEntity>

  @Upsert suspend fun upsertSubscription(item: SubscriptionEntity)

  @Upsert suspend fun upsertSubscriptions(items: List<SubscriptionEntity>)

  @Query(
    "UPDATE subscriptions SET status = :status, daysRemaining = :daysRemaining, endDateEpochMs = :endDateEpochMs, endDateIso = :endDateIso WHERE centerId = :centerId AND subscriptionId = :subscriptionId",
  )
  suspend fun updateSubscriptionRenewal(
    centerId: String,
    subscriptionId: String,
    status: SubscriptionStatus,
    daysRemaining: Int,
    endDateEpochMs: Long,
    endDateIso: String = "",
  )

  @Query("SELECT * FROM financial_transactions WHERE centerId = :centerId ORDER BY occurredAtEpochMs DESC")
  fun observeTransactions(centerId: String): Flow<List<FinancialTransactionEntity>>

  @Query(
    "SELECT * FROM financial_transactions WHERE centerId = :centerId AND transactionId = :transactionId LIMIT 1",
  )
  suspend fun getTransactionById(centerId: String, transactionId: String): FinancialTransactionEntity?

  @Query(
    "SELECT * FROM financial_transactions WHERE centerId = :centerId AND subscriptionId = :subscriptionId ORDER BY occurredAtEpochMs DESC",
  )
  suspend fun getTransactionsForSubscription(
    centerId: String,
    subscriptionId: String,
  ): List<FinancialTransactionEntity>

  @Query("SELECT * FROM financial_transactions WHERE centerId = :centerId ORDER BY occurredAtEpochMs DESC")
  suspend fun getAllTransactionsForCenter(centerId: String): List<FinancialTransactionEntity>

  @Upsert suspend fun upsertTransaction(item: FinancialTransactionEntity)

  @Upsert suspend fun upsertTransactions(items: List<FinancialTransactionEntity>)

  @Query("DELETE FROM financial_transactions WHERE centerId = :centerId AND transactionId = :transactionId")
  suspend fun deleteTransactionById(centerId: String, transactionId: String)

  @Query("SELECT * FROM subscription_renewals WHERE centerId = :centerId ORDER BY createdAtEpochMs DESC")
  fun observeRenewals(centerId: String): Flow<List<SubscriptionRenewalEntity>>

  @Query(
    "SELECT * FROM subscription_renewals WHERE centerId = :centerId AND subscriptionId = :subscriptionId ORDER BY createdAtEpochMs DESC",
  )
  suspend fun getRenewalsForSubscription(
    centerId: String,
    subscriptionId: String,
  ): List<SubscriptionRenewalEntity>

  @Upsert suspend fun upsertRenewal(item: SubscriptionRenewalEntity)

  @Query("SELECT * FROM transaction_audit_logs WHERE centerId = :centerId ORDER BY createdAtEpochMs DESC")
  fun observeAuditLogs(centerId: String): Flow<List<TransactionAuditLogEntity>>

  @Query(
    "SELECT * FROM transaction_audit_logs WHERE centerId = :centerId AND transactionId = :transactionId ORDER BY createdAtEpochMs DESC",
  )
  suspend fun getAuditLogsForTransaction(
    centerId: String,
    transactionId: String,
  ): List<TransactionAuditLogEntity>

  @Upsert suspend fun upsertAuditLog(item: TransactionAuditLogEntity)

  @Transaction
  suspend fun enrollNewStudentTransaction(
    coreDao: CoreAcademyDao,
    student: StudentEntity,
    enrollment: EnrollmentEntity,
    subscription: SubscriptionEntity,
    incomeTransaction: FinancialTransactionEntity,
    initialAttendance: AttendanceRecordEntity?,
  ) {
    coreDao.upsertStudent(student)
    upsertEnrollment(enrollment)
    upsertSubscription(subscription)
    upsertTransaction(incomeTransaction)
    if (initialAttendance != null) {
      upsertAttendanceRecord(initialAttendance)
    }
  }

  @Transaction
  suspend fun registerStudentCompleteTransaction(
    coreDao: CoreAcademyDao,
    user: UserEntity,
    student: StudentEntity,
    enrollment: EnrollmentEntity,
    subscription: SubscriptionEntity,
    incomeTransaction: FinancialTransactionEntity?,
    initialAttendance: AttendanceRecordEntity?,
  ) {
    val natId = student.nationalId
    if (!natId.isNullOrBlank() && coreDao.existsStudentWithNationalId(student.centerId, natId)) {
      throw IllegalStateException("DUPLICATE_NATIONAL_ID")
    }
    val uname = user.username
    if (!uname.isNullOrBlank() && coreDao.existsUsername(user.centerId, uname)) {
      throw IllegalStateException("DUPLICATE_NATIONAL_ID")
    }
    coreDao.upsertUser(user)
    coreDao.upsertStudent(student)
    upsertEnrollment(enrollment)
    upsertSubscription(subscription)
    if (incomeTransaction != null) {
      upsertTransaction(incomeTransaction)
    }
    if (initialAttendance != null) {
      upsertAttendanceRecord(initialAttendance)
    }
  }

  @Transaction
  suspend fun renewSubscriptionAndRecordIncome(
    centerId: String,
    subscriptionId: String,
    newDaysRemaining: Int,
    newEndDateEpochMs: Long,
    newEndDateIso: String = "",
    incomeTransaction: FinancialTransactionEntity,
  ) {
    updateSubscriptionRenewal(
      centerId = centerId,
      subscriptionId = subscriptionId,
      status = SubscriptionStatus.ACTIVE,
      daysRemaining = newDaysRemaining,
      endDateEpochMs = newEndDateEpochMs,
      endDateIso = newEndDateIso,
    )
    upsertTransaction(incomeTransaction)
  }
}

@Dao
interface CommunityDao {
  @Query("SELECT * FROM academy_messages WHERE centerId = :centerId ORDER BY createdAtEpochMs DESC")
  fun observeMessages(centerId: String): Flow<List<AcademyMessageEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertMessage(item: AcademyMessageEntity)

  @Upsert suspend fun upsertMessages(items: List<AcademyMessageEntity>)

  @Query("SELECT * FROM achievements WHERE centerId = :centerId ORDER BY createdAtEpochMs DESC, id DESC")
  fun observeAchievements(centerId: String): Flow<List<AchievementEntity>>

  @Query("SELECT * FROM achievements WHERE id = :id LIMIT 1")
  suspend fun getAchievementById(id: String): AchievementEntity?

  @Upsert suspend fun upsertAchievement(item: AchievementEntity)

  @Upsert suspend fun upsertAchievements(items: List<AchievementEntity>)

  @Query("DELETE FROM achievements WHERE centerId = :centerId AND id = :id")
  suspend fun deleteAchievementById(centerId: String, id: String)

  @Query("SELECT COUNT(*) FROM achievements WHERE imageUri = :imageUri")
  suspend fun countAchievementsUsingImage(imageUri: String): Int

  @Query("SELECT COUNT(*) FROM academy_stories WHERE imageUri = :imageUri")
  suspend fun countStoriesUsingImage(imageUri: String): Int

  @Query("SELECT * FROM academy_stories WHERE centerId = :centerId ORDER BY createdAtEpochMs DESC, id DESC")
  fun observeStories(centerId: String): Flow<List<AcademyStoryEntity>>

  @Query(
    "SELECT * FROM academy_stories WHERE centerId = :centerId AND status IN ('ACTIVE', 'PUBLISHED') AND (expiresAtEpochMs = 0 OR expiresAtEpochMs > :nowEpochMs) ORDER BY createdAtEpochMs DESC, id DESC",
  )
  fun observeActiveStoriesAt(centerId: String, nowEpochMs: Long): Flow<List<AcademyStoryEntity>>

  @Query("SELECT * FROM academy_stories WHERE centerId = :centerId AND achievementId = :achievementId LIMIT 1")
  suspend fun getStoryByAchievementId(centerId: String, achievementId: String): AcademyStoryEntity?

  @Query("SELECT * FROM academy_stories WHERE id = :id LIMIT 1")
  suspend fun getStoryById(id: String): AcademyStoryEntity?

  @Upsert suspend fun upsertStory(item: AcademyStoryEntity)

  @Upsert suspend fun upsertStories(items: List<AcademyStoryEntity>)

  @Query("DELETE FROM academy_stories WHERE centerId = :centerId AND id = :id")
  suspend fun deleteStoryById(centerId: String, id: String)

  @Query("DELETE FROM academy_stories WHERE centerId = :centerId AND id = :id AND createdByUserId = :ownerUserId")
  suspend fun deleteOwnedStoryById(centerId: String, id: String, ownerUserId: String): Int

  @Query("SELECT * FROM story_publishing_settings WHERE centerId = :centerId LIMIT 1")
  fun observeStoryPublishingSettings(centerId: String): Flow<StoryPublishingSettingsEntity?>

  @Query("SELECT * FROM story_publishing_settings WHERE centerId = :centerId LIMIT 1")
  suspend fun getStoryPublishingSettings(centerId: String): StoryPublishingSettingsEntity?

  @Upsert suspend fun upsertStoryPublishingSettings(item: StoryPublishingSettingsEntity)

  @Query("SELECT storyId FROM story_views WHERE centerId = :centerId AND viewerUserId = :viewerUserId")
  fun observeViewedStoryIds(centerId: String, viewerUserId: String): Flow<List<String>>

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertStoryViewIfAbsent(item: StoryViewEntity): Long

  @Query("SELECT storyId, COUNT(*) AS viewCount FROM story_views WHERE centerId = :centerId GROUP BY storyId")
  fun observeStoryViewCounts(centerId: String): Flow<List<StoryViewCountRow>>

  @Query("SELECT COUNT(*) FROM story_views WHERE centerId = :centerId AND storyId = :storyId")
  suspend fun getStoryViewCount(centerId: String, storyId: String): Int

  @Query("SELECT * FROM story_views WHERE centerId = :centerId AND storyId = :storyId ORDER BY viewedAtEpochMs DESC, viewerUserId ASC")
  suspend fun getStoryViews(centerId: String, storyId: String): List<StoryViewEntity>

  @Query("SELECT * FROM story_views WHERE centerId = :centerId AND storyId = :storyId ORDER BY viewedAtEpochMs DESC, viewerUserId ASC")
  fun observeStoryViews(centerId: String, storyId: String): Flow<List<StoryViewEntity>>

  @Query("SELECT * FROM story_views WHERE centerId = :centerId AND storyId = :storyId AND viewerUserId = :viewerUserId LIMIT 1")
  suspend fun getStoryView(centerId: String, storyId: String, viewerUserId: String): StoryViewEntity?

  @Query("DELETE FROM story_views WHERE centerId = :centerId")
  suspend fun deleteStoryViewsByCenter(centerId: String)

  @Query("DELETE FROM story_publishing_settings WHERE centerId = :centerId")
  suspend fun deleteStoryPublishingSettingsByCenter(centerId: String)

  @Query("DELETE FROM attendance_records WHERE centerId = :centerId")
  suspend fun deleteAttendanceByCenter(centerId: String)

  @Query("DELETE FROM transaction_audit_logs WHERE centerId = :centerId")
  suspend fun deleteAuditLogsByCenter(centerId: String)

  @Query("DELETE FROM subscription_renewals WHERE centerId = :centerId")
  suspend fun deleteRenewalsByCenter(centerId: String)

  @Query("DELETE FROM financial_transactions WHERE centerId = :centerId")
  suspend fun deleteTransactionsByCenter(centerId: String)

  @Query("DELETE FROM subscriptions WHERE centerId = :centerId")
  suspend fun deleteSubscriptionsByCenter(centerId: String)

  @Query("DELETE FROM enrollments WHERE centerId = :centerId")
  suspend fun deleteEnrollmentsByCenter(centerId: String)

  @Query("DELETE FROM schedule_sessions WHERE centerId = :centerId")
  suspend fun deleteSessionsByCenter(centerId: String)

  @Query("DELETE FROM training_groups WHERE centerId = :centerId")
  suspend fun deleteGroupsByCenter(centerId: String)

  @Query("DELETE FROM courses WHERE centerId = :centerId")
  suspend fun deleteCoursesByCenter(centerId: String)

  @Query("DELETE FROM students WHERE centerId = :centerId")
  suspend fun deleteStudentsByCenter(centerId: String)

  @Query("DELETE FROM coaches WHERE centerId = :centerId")
  suspend fun deleteCoachesByCenter(centerId: String)

  @Query("DELETE FROM managers WHERE centerId = :centerId")
  suspend fun deleteManagersByCenter(centerId: String)

  @Query("DELETE FROM users WHERE centerId = :centerId")
  suspend fun deleteUsersByCenter(centerId: String)

  @Query("DELETE FROM academy_messages WHERE centerId = :centerId")
  suspend fun deleteMessagesByCenter(centerId: String)

  @Query("DELETE FROM achievements WHERE centerId = :centerId")
  suspend fun deleteAchievementsByCenter(centerId: String)

  @Query("DELETE FROM academy_stories WHERE centerId = :centerId")
  suspend fun deleteStoriesByCenter(centerId: String)

  @Query("DELETE FROM academies WHERE centerId = :centerId")
  suspend fun deleteAcademyByCenter(centerId: String)
}

data class StoryViewCountRow(
  val storyId: String,
  val viewCount: Int,
)
