package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.room.withTransaction
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.SampleAcademyData
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@Database(
  entities =
    [
      AcademyEntity::class,
      UserEntity::class,
      ManagerEntity::class,
      CoachEntity::class,
      StudentEntity::class,
      CourseEntity::class,
      TrainingGroupEntity::class,
      EnrollmentEntity::class,
      ScheduleSessionEntity::class,
      AttendanceRecordEntity::class,
      SubscriptionEntity::class,
      FinancialTransactionEntity::class,
      SubscriptionRenewalEntity::class,
      TransactionAuditLogEntity::class,
      AcademyMessageEntity::class,
      AchievementEntity::class,
      AcademyStoryEntity::class,
      QrTokenEntity::class,
      AcademyAttendanceEntity::class,
      AttendanceAuditLogEntity::class,
      CoachAssignmentHistoryEntity::class,
      CourseEnrollmentRequestEntity::class,
      EnrollmentRequestAuditEntity::class,
      SectionNotificationEntity::class,
      SpecializationEntity::class,
      CoachSpecializationEntity::class,
      AgeCategoryEntity::class,
      WeeklyScheduleSlotEntity::class,
      ScheduleChangeLogEntity::class,
      ActualClassSessionEntity::class,
      CoachFinancialAgreementEntity::class,
      CoachAccrualEntity::class,
      CoachFinancialAdjustmentEntity::class,
      CoachPayoutEntity::class,
      CoachRewardOrGiftEntity::class,
      MessageRecipientEntity::class,
      MessageAuditLogEntity::class,
      DirectConversationEntity::class,
      DirectMessageEntity::class,
      DirectMessageAuditLogEntity::class,
      UserActivityEntity::class,
      StoryPublishingSettingsEntity::class,
      StoryViewEntity::class,
      AttendanceSettingsEntity::class,
      StudentNoteEntity::class,
      StudentNoteAuditLogEntity::class,
      CoachProfileEntity::class,
      CoachDocumentEntity::class,
      CoachEvaluationEntity::class,
      CoachProfileAuditLogEntity::class,
      StudentEditRequestEntity::class,
    ],
  version = 13,
  exportSchema = false,
)
@TypeConverters(RoomConverters::class)
abstract class AcademyDatabase : RoomDatabase() {
  abstract fun coreDao(): CoreAcademyDao

  abstract fun operationsDao(): OperationsDao

  abstract fun communityDao(): CommunityDao

  abstract fun attendanceDao(): AttendanceDao

  abstract fun coachDao(): CoachDao

  abstract fun courseEnrollmentDao(): CourseEnrollmentDao

  abstract fun catalogAndScheduleDao(): CatalogAndScheduleDao

  abstract fun coachFinanceDao(): CoachFinanceDao

  abstract fun messagingDao(): MessagingDao

  abstract fun coachProfileDao(): CoachProfileDao

  private val seedMutex = Mutex()

  suspend fun ensureSeededIfEmpty() {
    seedMutex.withLock {
      if (coreDao().countAcademies() == 0) {
        seedDefaultCenter()
      }
    }
  }

  suspend fun resetDefaultCenterToSeed() {
    seedMutex.withLock {
      withTransaction {
        val cid = SampleAcademyData.DEFAULT_CENTER_ID
        val preservedManagers =
          coreDao()
            .getUsersByRole(cid, com.example.model.UserRole.MANAGER.name)
            .filter { it.passwordHash.isNotBlank() && it.passwordSalt.isNotBlank() }
        val comm = communityDao()
        val att = attendanceDao()
        val ceDao = courseEnrollmentDao()
        val cDao = coachDao()
        val catDao = catalogAndScheduleDao()
        val cfDao = coachFinanceDao()
        val cpDao = coachProfileDao()
        cpDao.deleteStudentEditRequestsByCenter(cid)
        cpDao.deleteAuditLogsByCenter(cid)
        cpDao.deleteEvaluationsByCenter(cid)
        cpDao.deleteDocumentsByCenter(cid)
        cpDao.deleteProfilesByCenter(cid)
        cfDao.deleteRewardsByCenter(cid)
        cfDao.deletePayoutsByCenter(cid)
        cfDao.deleteAdjustmentsByCenter(cid)
        cfDao.deleteAccrualsByCenter(cid)
        cfDao.deleteAgreementsByCenter(cid)
        catDao.deleteActualClassSessionsByCenter(cid)
        catDao.deleteScheduleChangeLogsByCenter(cid)
        catDao.deleteWeeklyScheduleSlotsByCenter(cid)
        catDao.deleteCoachSpecializationsByCenter(cid)
        catDao.deleteSpecializationsByCenter(cid)
        catDao.deleteAgeCategoriesByCenter(cid)
        ceDao.deleteNotificationsByCenter(cid)
        ceDao.deleteRequestAuditsByCenter(cid)
        ceDao.deleteRequestsByCenter(cid)
        cDao.deleteAssignmentHistoryByCenter(cid)
        att.deleteAttendanceAuditLogsByCenter(cid)
        att.deleteAcademyAttendanceByCenter(cid)
        att.deleteQrTokensByCenter(cid)
        comm.deleteAttendanceByCenter(cid)
        comm.deleteAuditLogsByCenter(cid)
        comm.deleteRenewalsByCenter(cid)
        comm.deleteTransactionsByCenter(cid)
        comm.deleteSubscriptionsByCenter(cid)
        comm.deleteEnrollmentsByCenter(cid)
        comm.deleteSessionsByCenter(cid)
        comm.deleteGroupsByCenter(cid)
        comm.deleteCoursesByCenter(cid)
        comm.deleteStudentsByCenter(cid)
        comm.deleteCoachesByCenter(cid)
        comm.deleteManagersByCenter(cid)
        comm.deleteUsersByCenter(cid)
        messagingDao().deleteDirectMessagesByCenter(cid)
        messagingDao().deleteConversationsByCenter(cid)
        messagingDao().deleteAuditLogsByCenter(cid)
        messagingDao().deleteRecipientsByCenter(cid)
        comm.deleteMessagesByCenter(cid)
        comm.deleteAchievementsByCenter(cid)
        comm.deleteStoryViewsByCenter(cid)
        comm.deleteStoryPublishingSettingsByCenter(cid)
        comm.deleteStoriesByCenter(cid)
        comm.deleteAcademyByCenter(cid)
        seedDefaultCenterInternal()
        if (preservedManagers.isNotEmpty()) {
          coreDao().upsertUsers(preservedManagers)
        }
      }
    }
  }

  private suspend fun seedDefaultCenter() {
    withTransaction { seedDefaultCenterInternal() }
  }

  private suspend fun seedDefaultCenterInternal() {
    val core = coreDao()
    val ops = operationsDao()
    val comm = communityDao()
    val cat = catalogAndScheduleDao()
    val cid = SampleAcademyData.DEFAULT_CENTER_ID

    core.upsertAcademy(SampleAcademyData.defaultProfile.toEntity())
    core.upsertUsers(SampleAcademyData.users.map { it.toEntity() })
    core.upsertManagers(SampleAcademyData.managers.map { it.toEntity() })
    core.upsertCoaches(SampleAcademyData.coaches.map { it.toEntity() })
    core.upsertStudents(SampleAcademyData.students.map { it.toEntity() })
    core.upsertCourses(SampleAcademyData.courses.map { it.toEntity() })
    core.upsertTrainingGroups(SampleAcademyData.groups.map { it.toEntity() })

    cat.upsertSpecializations(SampleAcademyData.defaultSpecializations(cid).map { it.toEntity() })
    cat.upsertCoachSpecializations(
      SampleAcademyData.defaultCoachSpecializationLinks(cid).map {
        CoachSpecializationEntity(
          centerId = it.centerId,
          coachId = it.coachId,
          specializationId = it.specializationId,
          createdAtEpochMs = it.createdAtEpochMs,
        )
      },
    )
    cat.upsertAgeCategories(SampleAcademyData.defaultAgeCategories(cid).map { it.toEntity() })

    ops.upsertEnrollments(SampleAcademyData.enrollments.map { it.toEntity() })
    ops.upsertScheduleSessions(SampleAcademyData.scheduleSessions.map { it.toEntity() })
    cat.upsertWeeklyScheduleSlots(SampleAcademyData.defaultWeeklySlots(cid).map { it.toEntity() })
    ops.upsertAttendanceRecords(SampleAcademyData.todayAttendance.map { it.toEntity() })
    ops.upsertSubscriptions(SampleAcademyData.subscriptions.map { it.toEntity() })
    ops.upsertTransactions(SampleAcademyData.transactions.map { it.toEntity() })

    val now = 1_796_370_000_000L
    comm.upsertMessages(
      SampleAcademyData.messages.mapIndexed { idx, msg ->
        val createdAt = now - idx * 3_600_000L
        when (msg.id) {
          "msg_001" ->
            msg.copy(
              targetType = com.example.model.MessageTargetType.ALL_USERS,
              recipientCount = 0,
              senderUserId = "usr_mgr",
              senderRole = com.example.model.UserRole.MANAGER,
            ).toEntity(createdAtEpochMs = createdAt)
          "msg_002" ->
            msg.copy(
              targetType = com.example.model.MessageTargetType.GROUP,
              groupId = "grp_001",
              courseId = "crs_001",
              recipientCount = 2,
              senderUserId = "usr_cch_001",
              senderRole = com.example.model.UserRole.COACH,
            ).toEntity(createdAtEpochMs = createdAt)
          else ->
            msg.copy(
              recipientCount = 0,
              senderRole = com.example.model.UserRole.STUDENT,
            ).toEntity(createdAtEpochMs = createdAt)
        }
      },
    )
    messagingDao().upsertRecipients(
      listOf(
        MessageRecipientEntity(
          recipientRecordId = "mrec_seed_002_stu1",
          centerId = cid,
          messageId = "msg_002",
          recipientType = com.example.model.MessageRecipientType.STUDENT,
          recipientId = "stu_001",
          recipientNameSnapshotAr = "طارق المنصور",
          recipientNameSnapshotTr = "Tarık Mansur",
          isRead = false,
        ),
        MessageRecipientEntity(
          recipientRecordId = "mrec_seed_002_stu7",
          centerId = cid,
          messageId = "msg_002",
          recipientType = com.example.model.MessageRecipientType.STUDENT,
          recipientId = "stu_007",
          recipientNameSnapshotAr = "زينب أرسلان",
          recipientNameSnapshotTr = "Zeynep Arslan",
          isRead = false,
        ),
      ),
    )
    comm.upsertAchievements(SampleAcademyData.achievements.map { it.toEntity() })
    comm.upsertStories(SampleAcademyData.stories.map { it.toEntity() })
  }

  companion object {
    val MIGRATION_1_2 =
      object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL("ALTER TABLE users ADD COLUMN username TEXT")
          db.execSQL("ALTER TABLE users ADD COLUMN passwordHash TEXT NOT NULL DEFAULT ''")
          db.execSQL("ALTER TABLE users ADD COLUMN passwordSalt TEXT NOT NULL DEFAULT ''")
          db.execSQL("ALTER TABLE users ADD COLUMN mustChangePassword INTEGER NOT NULL DEFAULT 0")
          db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS index_users_centerId_username ON users(centerId, username)",
          )

          db.execSQL("ALTER TABLE students ADD COLUMN fatherName TEXT NOT NULL DEFAULT ''")
          db.execSQL("ALTER TABLE students ADD COLUMN motherName TEXT NOT NULL DEFAULT ''")
          db.execSQL("ALTER TABLE students ADD COLUMN birthDateIso TEXT NOT NULL DEFAULT ''")
          db.execSQL("ALTER TABLE students ADD COLUMN gender TEXT NOT NULL DEFAULT 'MALE'")
          db.execSQL("ALTER TABLE students ADD COLUMN nationalId TEXT")
          db.execSQL("ALTER TABLE students ADD COLUMN nationality TEXT NOT NULL DEFAULT ''")
          db.execSQL("ALTER TABLE students ADD COLUMN photoUri TEXT")
          db.execSQL("ALTER TABLE students ADD COLUMN secondaryPhone TEXT")
          db.execSQL("ALTER TABLE students ADD COLUMN email TEXT")
          db.execSQL("ALTER TABLE students ADD COLUMN country TEXT NOT NULL DEFAULT ''")
          db.execSQL("ALTER TABLE students ADD COLUMN city TEXT NOT NULL DEFAULT ''")
          db.execSQL("ALTER TABLE students ADD COLUMN district TEXT NOT NULL DEFAULT ''")
          db.execSQL("ALTER TABLE students ADD COLUMN streetAddress TEXT NOT NULL DEFAULT ''")
          db.execSQL("ALTER TABLE students ADD COLUMN guardianName TEXT")
          db.execSQL("ALTER TABLE students ADD COLUMN guardianRelation TEXT")
          db.execSQL("ALTER TABLE students ADD COLUMN guardianPhone TEXT")
          db.execSQL(
            "ALTER TABLE students ADD COLUMN emergencyContactName TEXT NOT NULL DEFAULT ''",
          )
          db.execSQL(
            "ALTER TABLE students ADD COLUMN emergencyContactPhone TEXT NOT NULL DEFAULT ''",
          )
          db.execSQL(
            "ALTER TABLE students ADD COLUMN guardianConsentConfirmed INTEGER NOT NULL DEFAULT 0",
          )
          db.execSQL("ALTER TABLE students ADD COLUMN primaryCoachId TEXT")
          db.execSQL(
            "ALTER TABLE students ADD COLUMN trainingStartDateIso TEXT NOT NULL DEFAULT ''",
          )
          db.execSQL(
            "ALTER TABLE students ADD COLUMN priorSportsExperience TEXT NOT NULL DEFAULT ''",
          )
          db.execSQL("ALTER TABLE students ADD COLUMN athleticGoalsNotes TEXT NOT NULL DEFAULT ''")
          db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS index_students_centerId_nationalId ON students(centerId, nationalId)",
          )

          db.execSQL("ALTER TABLE subscriptions ADD COLUMN durationMonths INTEGER NOT NULL DEFAULT 1")
          db.execSQL("ALTER TABLE subscriptions ADD COLUMN paidAmount INTEGER NOT NULL DEFAULT 0")
          db.execSQL(
            "ALTER TABLE subscriptions ADD COLUMN remainingAmount INTEGER NOT NULL DEFAULT 0",
          )
          db.execSQL(
            "ALTER TABLE subscriptions ADD COLUMN currencySymbol TEXT NOT NULL DEFAULT '₺'",
          )
          db.execSQL(
            "ALTER TABLE subscriptions ADD COLUMN paymentMethod TEXT NOT NULL DEFAULT 'CASH'",
          )
          db.execSQL("ALTER TABLE subscriptions ADD COLUMN notes TEXT NOT NULL DEFAULT ''")
          db.execSQL("ALTER TABLE subscriptions ADD COLUMN startDateIso TEXT NOT NULL DEFAULT ''")
          db.execSQL("ALTER TABLE subscriptions ADD COLUMN endDateIso TEXT NOT NULL DEFAULT ''")

          db.execSQL(
            "ALTER TABLE financial_transactions ADD COLUMN currencySymbol TEXT NOT NULL DEFAULT '₺'",
          )
          db.execSQL("ALTER TABLE financial_transactions ADD COLUMN paymentMethod TEXT")
          db.execSQL("ALTER TABLE financial_transactions ADD COLUMN notes TEXT NOT NULL DEFAULT ''")
        }
      }

    val MIGRATION_2_3 =
      object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
          // 1. Expand subscriptions table non-destructively
          db.execSQL("ALTER TABLE subscriptions ADD COLUMN enrollmentId TEXT NOT NULL DEFAULT ''")
          db.execSQL("ALTER TABLE subscriptions ADD COLUMN freezeStartDateIso TEXT")
          db.execSQL("ALTER TABLE subscriptions ADD COLUMN freezeEndDateIso TEXT")
          db.execSQL("ALTER TABLE subscriptions ADD COLUMN freezeReason TEXT NOT NULL DEFAULT ''")
          db.execSQL("ALTER TABLE subscriptions ADD COLUMN suspendedAtIso TEXT")
          db.execSQL("ALTER TABLE subscriptions ADD COLUMN suspendReason TEXT NOT NULL DEFAULT ''")
          db.execSQL("ALTER TABLE subscriptions ADD COLUMN legacyPaidOffset INTEGER NOT NULL DEFAULT 0")
          db.execSQL("ALTER TABLE subscriptions ADD COLUMN createdAtEpochMs INTEGER NOT NULL DEFAULT 0")

          db.execSQL("UPDATE subscriptions SET createdAtEpochMs = startDateEpochMs")

          // Backfill unique (centerId, enrollmentId) pairs cleanly before creating the unique index
          val usedEnrollmentKeys = HashSet<String>()
          val subRows = ArrayList<Triple<String, String, Pair<String, String>>>() // subId, centerId, studentId to courseId
          db.query(
            "SELECT subscriptionId, centerId, studentId, courseId, paidAmount FROM subscriptions ORDER BY startDateEpochMs DESC",
          ).use { cursor ->
            while (cursor.moveToNext()) {
              val subId = cursor.getString(0)
              val cId = cursor.getString(1)
              val stuId = cursor.getString(2)
              val crsId = cursor.getString(3)
              val paidAmt = cursor.getInt(4)
              subRows += Triple(subId, cId, stuId to crsId)

              var resolvedEnrollmentId: String? = null
              db.query(
                "SELECT enrollmentId FROM enrollments WHERE centerId = ? AND studentId = ? AND courseId = ? ORDER BY enrolledAtEpochMs DESC",
                arrayOf(cId, stuId, crsId),
              ).use { enrCursor ->
                while (enrCursor.moveToNext()) {
                  val candidate = enrCursor.getString(0)
                  val key = "$cId|$candidate"
                  if (key !in usedEnrollmentKeys) {
                    usedEnrollmentKeys += key
                    resolvedEnrollmentId = candidate
                    break
                  }
                }
              }
              val finalEnrId = resolvedEnrollmentId ?: "enr_mig_$subId"
              usedEnrollmentKeys += "$cId|$finalEnrId"

              var linkedTxSum = 0
              db.query(
                "SELECT COALESCE(SUM(amount), 0) FROM financial_transactions WHERE centerId = ? AND subscriptionId = ? AND type = 'INCOME'",
                arrayOf(cId, subId),
              ).use { sumCursor ->
                if (sumCursor.moveToFirst()) {
                  linkedTxSum = sumCursor.getInt(0)
                }
              }
              val legacyOffset = (paidAmt - linkedTxSum).coerceAtLeast(0)
              db.execSQL(
                "UPDATE subscriptions SET enrollmentId = ?, legacyPaidOffset = ? WHERE subscriptionId = ?",
                arrayOf<Any>(finalEnrId, legacyOffset, subId),
              )
            }
          }

          // Backfill missing subscriptions for active v2 enrollments that did not have a subscription row
          db.query(
            "SELECT e.enrollmentId, e.centerId, e.studentId, e.courseId, e.enrolledAtEpochMs, " +
              "COALESCE(c.titleAr, ''), COALESCE(c.titleTr, ''), COALESCE(c.monthlyPrice, 0), " +
              "COALESCE(s.nameAr, ''), COALESCE(s.nameTr, ''), COALESCE(a.currencySymbol, '₺') " +
              "FROM enrollments e " +
              "LEFT JOIN courses c ON c.courseId = e.courseId AND c.centerId = e.centerId " +
              "LEFT JOIN students s ON s.studentId = e.studentId AND s.centerId = e.centerId " +
              "LEFT JOIN academies a ON a.centerId = e.centerId",
          ).use { enrCursor ->
            while (enrCursor.moveToNext()) {
              val enrId = enrCursor.getString(0)
              val cId = enrCursor.getString(1)
              val key = "$cId|$enrId"
              if (key !in usedEnrollmentKeys) {
                usedEnrollmentKeys += key
                val stuId = enrCursor.getString(2)
                val crsId = enrCursor.getString(3)
                val enrolledAt = enrCursor.getLong(4)
                val titleAr = enrCursor.getString(5)
                val titleTr = enrCursor.getString(6)
                val price = enrCursor.getInt(7)
                val stuAr = enrCursor.getString(8)
                val stuTr = enrCursor.getString(9)
                val currency = enrCursor.getString(10)
                val subId = "sub_mig_$enrId"
                val endEpoch = enrolledAt + 30L * 86_400_000L
                val startIso = com.example.domain.RegistrationDateCalculator.epochMsToIso(enrolledAt)
                val endIso = com.example.domain.RegistrationDateCalculator.epochMsToIso(endEpoch)
                db.execSQL(
                  "INSERT INTO subscriptions(" +
                    "subscriptionId, centerId, studentId, courseId, enrollmentId, " +
                    "planTitleAr, planTitleTr, durationMonths, amount, paidAmount, remainingAmount, " +
                    "currencySymbol, paymentMethod, notes, startDateIso, endDateIso, " +
                    "startDateEpochMs, endDateEpochMs, daysRemaining, status, " +
                    "studentNameSnapshotAr, studentNameSnapshotTr, freezeStartDateIso, freezeEndDateIso, " +
                    "freezeReason, suspendedAtIso, suspendReason, legacyPaidOffset, createdAtEpochMs" +
                    ") VALUES (?, ?, ?, ?, ?, ?, ?, 1, ?, 0, ?, ?, 'CASH', '', ?, ?, ?, ?, 0, 'EXPIRED', ?, ?, NULL, NULL, '', NULL, '', 0, ?)",
                  arrayOf<Any>(
                    subId,
                    cId,
                    stuId,
                    crsId,
                    enrId,
                    "اشتراك شهري - $titleAr",
                    "Aylık Üyelik - $titleTr",
                    price,
                    price,
                    currency,
                    startIso,
                    endIso,
                    enrolledAt,
                    endEpoch,
                    stuAr,
                    stuTr,
                    enrolledAt,
                  ),
                )
              }
            }
          }

          db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS index_subscriptions_centerId_enrollmentId ON subscriptions(centerId, enrollmentId)",
          )

          // 2. Expand financial_transactions non-destructively
          db.execSQL("ALTER TABLE financial_transactions ADD COLUMN courseId TEXT")
          db.execSQL("ALTER TABLE financial_transactions ADD COLUMN enrollmentId TEXT")
          db.execSQL(
            "ALTER TABLE financial_transactions ADD COLUMN status TEXT NOT NULL DEFAULT 'RECEIVED'",
          )
          db.execSQL(
            "ALTER TABLE financial_transactions ADD COLUMN receivedDateIso TEXT NOT NULL DEFAULT ''",
          )
          db.execSQL("ALTER TABLE financial_transactions ADD COLUMN receivedAtEpochMs INTEGER")
          db.execSQL("ALTER TABLE financial_transactions ADD COLUMN sourceTransactionId TEXT")
          db.execSQL("ALTER TABLE financial_transactions ADD COLUMN voidReason TEXT")
          db.execSQL("ALTER TABLE financial_transactions ADD COLUMN voidedAtEpochMs INTEGER")
          db.execSQL("ALTER TABLE financial_transactions ADD COLUMN voidedBy TEXT")
          db.execSQL("ALTER TABLE financial_transactions ADD COLUMN updatedAtEpochMs INTEGER")
          db.execSQL("ALTER TABLE financial_transactions ADD COLUMN updatedBy TEXT")

          db.execSQL(
            "UPDATE financial_transactions SET " +
              "receivedAtEpochMs = occurredAtEpochMs, " +
              "receivedDateIso = COALESCE(NULLIF(receivedDateIso, ''), strftime('%Y-%m-%d', occurredAtEpochMs / 1000, 'unixepoch', 'localtime'))",
          )
          db.execSQL(
            "UPDATE financial_transactions SET " +
              "courseId = (SELECT s.courseId FROM subscriptions s WHERE s.subscriptionId = financial_transactions.subscriptionId), " +
              "enrollmentId = (SELECT s.enrollmentId FROM subscriptions s WHERE s.subscriptionId = financial_transactions.subscriptionId) " +
              "WHERE subscriptionId IS NOT NULL",
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS index_financial_transactions_centerId_status ON financial_transactions(centerId, status)",
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS index_financial_transactions_courseId ON financial_transactions(courseId)",
          )

          // 3. Create subscription_renewals table
          db.execSQL(
            "CREATE TABLE IF NOT EXISTS `subscription_renewals` (" +
              "`renewalId` TEXT NOT NULL, " +
              "`centerId` TEXT NOT NULL, " +
              "`subscriptionId` TEXT NOT NULL, " +
              "`studentId` TEXT NOT NULL, " +
              "`courseId` TEXT NOT NULL, " +
              "`enrollmentId` TEXT NOT NULL, " +
              "`renewalType` TEXT NOT NULL, " +
              "`durationMonths` INTEGER NOT NULL, " +
              "`amount` INTEGER NOT NULL, " +
              "`paidAmount` INTEGER NOT NULL, " +
              "`startDateIso` TEXT NOT NULL, " +
              "`endDateIso` TEXT NOT NULL, " +
              "`paymentMethod` TEXT, " +
              "`reasonOrNotes` TEXT NOT NULL, " +
              "`performedBy` TEXT NOT NULL, " +
              "`createdAtEpochMs` INTEGER NOT NULL, " +
              "PRIMARY KEY(`renewalId`), " +
              "FOREIGN KEY(`centerId`) REFERENCES `academies`(`centerId`) ON UPDATE NO ACTION ON DELETE RESTRICT, " +
              "FOREIGN KEY(`subscriptionId`) REFERENCES `subscriptions`(`subscriptionId`) ON UPDATE NO ACTION ON DELETE CASCADE, " +
              "FOREIGN KEY(`studentId`) REFERENCES `students`(`studentId`) ON UPDATE NO ACTION ON DELETE RESTRICT, " +
              "FOREIGN KEY(`courseId`) REFERENCES `courses`(`courseId`) ON UPDATE NO ACTION ON DELETE RESTRICT" +
              ")",
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_subscription_renewals_centerId` ON `subscription_renewals` (`centerId`)",
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_subscription_renewals_subscriptionId` ON `subscription_renewals` (`subscriptionId`)",
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_subscription_renewals_studentId` ON `subscription_renewals` (`studentId`)",
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_subscription_renewals_courseId` ON `subscription_renewals` (`courseId`)",
          )

          // 4. Create transaction_audit_logs table
          db.execSQL(
            "CREATE TABLE IF NOT EXISTS `transaction_audit_logs` (" +
              "`auditId` TEXT NOT NULL, " +
              "`centerId` TEXT NOT NULL, " +
              "`transactionId` TEXT NOT NULL, " +
              "`subscriptionId` TEXT, " +
              "`actionType` TEXT NOT NULL, " +
              "`oldAmount` INTEGER, " +
              "`newAmount` INTEGER, " +
              "`oldDateIso` TEXT, " +
              "`newDateIso` TEXT, " +
              "`oldMethod` TEXT, " +
              "`newMethod` TEXT, " +
              "`oldStatus` TEXT, " +
              "`newStatus` TEXT, " +
              "`reason` TEXT NOT NULL, " +
              "`performedBy` TEXT NOT NULL, " +
              "`createdAtEpochMs` INTEGER NOT NULL, " +
              "PRIMARY KEY(`auditId`), " +
              "FOREIGN KEY(`centerId`) REFERENCES `academies`(`centerId`) ON UPDATE NO ACTION ON DELETE RESTRICT, " +
              "FOREIGN KEY(`transactionId`) REFERENCES `financial_transactions`(`transactionId`) ON UPDATE NO ACTION ON DELETE CASCADE" +
              ")",
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_transaction_audit_logs_centerId` ON `transaction_audit_logs` (`centerId`)",
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_transaction_audit_logs_transactionId` ON `transaction_audit_logs` (`transactionId`)",
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_transaction_audit_logs_subscriptionId` ON `transaction_audit_logs` (`subscriptionId`)",
          )
        }
      }

    val MIGRATION_3_4 =
      object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            "CREATE TABLE IF NOT EXISTS `qr_tokens` (" +
              "`tokenId` TEXT NOT NULL, " +
              "`centerId` TEXT NOT NULL, " +
              "`tokenType` TEXT NOT NULL, " +
              "`tokenHash` TEXT NOT NULL, " +
              "`status` TEXT NOT NULL, " +
              "`courseId` TEXT, " +
              "`sessionId` TEXT, " +
              "`issuedAtEpochMs` INTEGER NOT NULL, " +
              "`revokedAtEpochMs` INTEGER, " +
              "`issuedBy` TEXT NOT NULL, " +
              "PRIMARY KEY(`tokenId`), " +
              "FOREIGN KEY(`centerId`) REFERENCES `academies`(`centerId`) ON UPDATE NO ACTION ON DELETE RESTRICT, " +
              "FOREIGN KEY(`courseId`) REFERENCES `courses`(`courseId`) ON UPDATE NO ACTION ON DELETE SET NULL, " +
              "FOREIGN KEY(`sessionId`) REFERENCES `schedule_sessions`(`sessionId`) ON UPDATE NO ACTION ON DELETE SET NULL" +
              ")",
          )
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_qr_tokens_centerId` ON `qr_tokens` (`centerId`)")
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_qr_tokens_courseId` ON `qr_tokens` (`courseId`)")
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_qr_tokens_sessionId` ON `qr_tokens` (`sessionId`)")
          db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_qr_tokens_centerId_tokenHash` ON `qr_tokens` (`centerId`, `tokenHash`)",
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_qr_tokens_centerId_tokenType_status` ON `qr_tokens` (`centerId`, `tokenType`, `status`)",
          )

          db.execSQL(
            "CREATE TABLE IF NOT EXISTS `academy_attendance_logs` (" +
              "`attendanceId` TEXT NOT NULL, " +
              "`centerId` TEXT NOT NULL, " +
              "`studentId` TEXT NOT NULL, " +
              "`enrollmentId` TEXT, " +
              "`courseId` TEXT, " +
              "`sessionId` TEXT, " +
              "`dateIso` TEXT NOT NULL, " +
              "`checkInTime` TEXT NOT NULL, " +
              "`checkInEpochMs` INTEGER NOT NULL, " +
              "`checkOutTime` TEXT, " +
              "`checkOutEpochMs` INTEGER, " +
              "`status` TEXT NOT NULL, " +
              "`studentNameSnapshotAr` TEXT NOT NULL, " +
              "`studentNameSnapshotTr` TEXT NOT NULL, " +
              "`courseNameSnapshotAr` TEXT, " +
              "`courseNameSnapshotTr` TEXT, " +
              "`checkInTokenId` TEXT, " +
              "`checkOutTokenId` TEXT, " +
              "`openLockKey` TEXT, " +
              "`updatedAtEpochMs` INTEGER, " +
              "`updatedBy` TEXT, " +
              "`correctionReason` TEXT, " +
              "PRIMARY KEY(`attendanceId`), " +
              "FOREIGN KEY(`centerId`) REFERENCES `academies`(`centerId`) ON UPDATE NO ACTION ON DELETE RESTRICT, " +
              "FOREIGN KEY(`studentId`) REFERENCES `students`(`studentId`) ON UPDATE NO ACTION ON DELETE RESTRICT" +
              ")",
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_academy_attendance_logs_centerId` ON `academy_attendance_logs` (`centerId`)",
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_academy_attendance_logs_centerId_dateIso` ON `academy_attendance_logs` (`centerId`, `dateIso`)",
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_academy_attendance_logs_centerId_studentId` ON `academy_attendance_logs` (`centerId`, `studentId`)",
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_academy_attendance_logs_studentId` ON `academy_attendance_logs` (`studentId`)",
          )
          db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_academy_attendance_logs_openLockKey` ON `academy_attendance_logs` (`openLockKey`)",
          )

          db.execSQL(
            "CREATE TABLE IF NOT EXISTS `attendance_audit_logs` (" +
              "`auditId` TEXT NOT NULL, " +
              "`centerId` TEXT NOT NULL, " +
              "`attendanceId` TEXT NOT NULL, " +
              "`studentId` TEXT NOT NULL, " +
              "`scope` TEXT NOT NULL, " +
              "`actionType` TEXT NOT NULL, " +
              "`oldStatus` TEXT NOT NULL, " +
              "`newStatus` TEXT NOT NULL, " +
              "`oldCheckInTime` TEXT NOT NULL, " +
              "`newCheckInTime` TEXT NOT NULL, " +
              "`oldCheckOutTime` TEXT, " +
              "`newCheckOutTime` TEXT, " +
              "`reason` TEXT NOT NULL, " +
              "`performedBy` TEXT NOT NULL, " +
              "`createdAtEpochMs` INTEGER NOT NULL, " +
              "PRIMARY KEY(`auditId`), " +
              "FOREIGN KEY(`centerId`) REFERENCES `academies`(`centerId`) ON UPDATE NO ACTION ON DELETE RESTRICT, " +
              "FOREIGN KEY(`studentId`) REFERENCES `students`(`studentId`) ON UPDATE NO ACTION ON DELETE RESTRICT" +
              ")",
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_attendance_audit_logs_centerId` ON `attendance_audit_logs` (`centerId`)",
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_attendance_audit_logs_attendanceId` ON `attendance_audit_logs` (`attendanceId`)",
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_attendance_audit_logs_studentId` ON `attendance_audit_logs` (`studentId`)",
          )
        }
      }

    val MIGRATION_4_5 =
      object : Migration(4, 5) {
        override fun migrate(db: SupportSQLiteDatabase) {
          // 1. Expand coaches table non-destructively
          db.execSQL("ALTER TABLE coaches ADD COLUMN photoUri TEXT")
          db.execSQL("ALTER TABLE coaches ADD COLUMN email TEXT")
          db.execSQL("ALTER TABLE coaches ADD COLUMN nationalId TEXT")
          db.execSQL("ALTER TABLE coaches ADD COLUMN notes TEXT NOT NULL DEFAULT ''")
          db.execSQL("ALTER TABLE coaches ADD COLUMN status TEXT NOT NULL DEFAULT 'ACTIVE'")
          db.execSQL("ALTER TABLE coaches ADD COLUMN createdAtEpochMs INTEGER NOT NULL DEFAULT 0")
          db.execSQL("ALTER TABLE coaches ADD COLUMN updatedAtEpochMs INTEGER NOT NULL DEFAULT 0")

          // 2. Rebuild courses table non-destructively to support nullable coachId and new course fields
          db.execSQL(
            "CREATE TABLE IF NOT EXISTS `courses_new` (" +
              "`courseId` TEXT NOT NULL, " +
              "`centerId` TEXT NOT NULL, " +
              "`titleAr` TEXT NOT NULL, " +
              "`titleTr` TEXT NOT NULL, " +
              "`discipline` TEXT NOT NULL, " +
              "`coachId` TEXT, " +
              "`levelAr` TEXT NOT NULL, " +
              "`levelTr` TEXT NOT NULL, " +
              "`scheduleSummaryAr` TEXT NOT NULL, " +
              "`scheduleSummaryTr` TEXT NOT NULL, " +
              "`capacity` INTEGER NOT NULL, " +
              "`monthlyPrice` INTEGER NOT NULL, " +
              "`descriptionAr` TEXT NOT NULL DEFAULT '', " +
              "`descriptionTr` TEXT NOT NULL DEFAULT '', " +
              "`imageUri` TEXT, " +
              "`durationMonths` INTEGER NOT NULL DEFAULT 1, " +
              "`ageGroupAr` TEXT NOT NULL DEFAULT '', " +
              "`ageGroupTr` TEXT NOT NULL DEFAULT '', " +
              "`status` TEXT NOT NULL DEFAULT 'ACTIVE', " +
              "`isPublishedForEnrollment` INTEGER NOT NULL DEFAULT 1, " +
              "`allowWaitlist` INTEGER NOT NULL DEFAULT 1, " +
              "`updatedAtEpochMs` INTEGER NOT NULL DEFAULT 0, " +
              "PRIMARY KEY(`courseId`), " +
              "FOREIGN KEY(`centerId`) REFERENCES `academies`(`centerId`) ON UPDATE NO ACTION ON DELETE CASCADE, " +
              "FOREIGN KEY(`coachId`) REFERENCES `coaches`(`coachId`) ON UPDATE NO ACTION ON DELETE RESTRICT" +
              ")",
          )
          db.execSQL(
            "INSERT INTO `courses_new` (" +
              "courseId, centerId, titleAr, titleTr, discipline, coachId, levelAr, levelTr, " +
              "scheduleSummaryAr, scheduleSummaryTr, capacity, monthlyPrice, " +
              "descriptionAr, descriptionTr, imageUri, durationMonths, ageGroupAr, ageGroupTr, " +
              "status, isPublishedForEnrollment, allowWaitlist, updatedAtEpochMs" +
              ") SELECT courseId, centerId, titleAr, titleTr, discipline, NULLIF(coachId, ''), levelAr, levelTr, " +
              "scheduleSummaryAr, scheduleSummaryTr, capacity, monthlyPrice, " +
              "'', '', NULL, 1, 'جميع الأعمار', 'Tüm Yaşlar', 'ACTIVE', 1, 1, 0 FROM `courses`",
          )
          db.execSQL("DROP TABLE `courses`")
          db.execSQL("ALTER TABLE `courses_new` RENAME TO `courses`")
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_courses_centerId` ON `courses` (`centerId`)")
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_courses_coachId` ON `courses` (`coachId`)")

          // 3. coach_assignment_history
          db.execSQL(
            "CREATE TABLE IF NOT EXISTS `coach_assignment_history` (" +
              "`historyId` TEXT NOT NULL, " +
              "`centerId` TEXT NOT NULL, " +
              "`targetType` TEXT NOT NULL, " +
              "`targetId` TEXT NOT NULL, " +
              "`previousCoachId` TEXT, " +
              "`newCoachId` TEXT, " +
              "`reason` TEXT NOT NULL, " +
              "`performedBy` TEXT NOT NULL, " +
              "`createdAtEpochMs` INTEGER NOT NULL, " +
              "PRIMARY KEY(`historyId`), " +
              "FOREIGN KEY(`centerId`) REFERENCES `academies`(`centerId`) ON UPDATE NO ACTION ON DELETE RESTRICT" +
              ")",
          )
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_coach_assignment_history_centerId` ON `coach_assignment_history` (`centerId`)")
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_coach_assignment_history_centerId_targetType_targetId` ON `coach_assignment_history` (`centerId`, `targetType`, `targetId`)")
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_coach_assignment_history_previousCoachId` ON `coach_assignment_history` (`previousCoachId`)")
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_coach_assignment_history_newCoachId` ON `coach_assignment_history` (`newCoachId`)")

          // 4. course_enrollment_requests
          db.execSQL(
            "CREATE TABLE IF NOT EXISTS `course_enrollment_requests` (" +
              "`requestId` TEXT NOT NULL, " +
              "`centerId` TEXT NOT NULL, " +
              "`studentId` TEXT NOT NULL, " +
              "`courseId` TEXT NOT NULL, " +
              "`groupId` TEXT, " +
              "`status` TEXT NOT NULL, " +
              "`studentNote` TEXT NOT NULL, " +
              "`adminNote` TEXT NOT NULL, " +
              "`rejectionReason` TEXT, " +
              "`submittedAtEpochMs` INTEGER NOT NULL, " +
              "`reviewedAtEpochMs` INTEGER, " +
              "`reviewedBy` TEXT, " +
              "`resultingEnrollmentId` TEXT, " +
              "`resultingSubscriptionId` TEXT, " +
              "`updatedAtEpochMs` INTEGER NOT NULL, " +
              "PRIMARY KEY(`requestId`), " +
              "FOREIGN KEY(`centerId`) REFERENCES `academies`(`centerId`) ON UPDATE NO ACTION ON DELETE RESTRICT, " +
              "FOREIGN KEY(`studentId`) REFERENCES `students`(`studentId`) ON UPDATE NO ACTION ON DELETE RESTRICT, " +
              "FOREIGN KEY(`courseId`) REFERENCES `courses`(`courseId`) ON UPDATE NO ACTION ON DELETE RESTRICT, " +
              "FOREIGN KEY(`groupId`) REFERENCES `training_groups`(`groupId`) ON UPDATE NO ACTION ON DELETE SET NULL" +
              ")",
          )
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_course_enrollment_requests_centerId` ON `course_enrollment_requests` (`centerId`)")
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_course_enrollment_requests_centerId_status` ON `course_enrollment_requests` (`centerId`, `status`)")
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_course_enrollment_requests_centerId_studentId` ON `course_enrollment_requests` (`centerId`, `studentId`)")
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_course_enrollment_requests_centerId_courseId` ON `course_enrollment_requests` (`centerId`, `courseId`)")
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_course_enrollment_requests_groupId` ON `course_enrollment_requests` (`groupId`)")

          // 5. enrollment_request_audit_logs
          db.execSQL(
            "CREATE TABLE IF NOT EXISTS `enrollment_request_audit_logs` (" +
              "`auditId` TEXT NOT NULL, " +
              "`centerId` TEXT NOT NULL, " +
              "`requestId` TEXT NOT NULL, " +
              "`studentId` TEXT NOT NULL, " +
              "`courseId` TEXT NOT NULL, " +
              "`oldStatus` TEXT, " +
              "`newStatus` TEXT NOT NULL, " +
              "`note` TEXT NOT NULL, " +
              "`performedBy` TEXT NOT NULL, " +
              "`createdAtEpochMs` INTEGER NOT NULL, " +
              "PRIMARY KEY(`auditId`), " +
              "FOREIGN KEY(`centerId`) REFERENCES `academies`(`centerId`) ON UPDATE NO ACTION ON DELETE RESTRICT, " +
              "FOREIGN KEY(`requestId`) REFERENCES `course_enrollment_requests`(`requestId`) ON UPDATE NO ACTION ON DELETE CASCADE" +
              ")",
          )
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_enrollment_request_audit_logs_centerId` ON `enrollment_request_audit_logs` (`centerId`)")
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_enrollment_request_audit_logs_requestId` ON `enrollment_request_audit_logs` (`requestId`)")
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_enrollment_request_audit_logs_centerId_studentId` ON `enrollment_request_audit_logs` (`centerId`, `studentId`)")

          // 6. section_notifications
          db.execSQL(
            "CREATE TABLE IF NOT EXISTS `section_notifications` (" +
              "`notificationId` TEXT NOT NULL, " +
              "`centerId` TEXT NOT NULL, " +
              "`section` TEXT NOT NULL, " +
              "`recipientRole` TEXT NOT NULL, " +
              "`recipientEntityId` TEXT, " +
              "`relatedRequestId` TEXT, " +
              "`titleAr` TEXT NOT NULL, " +
              "`titleTr` TEXT NOT NULL, " +
              "`bodyAr` TEXT NOT NULL, " +
              "`bodyTr` TEXT NOT NULL, " +
              "`isRead` INTEGER NOT NULL, " +
              "`createdAtEpochMs` INTEGER NOT NULL, " +
              "PRIMARY KEY(`notificationId`), " +
              "FOREIGN KEY(`centerId`) REFERENCES `academies`(`centerId`) ON UPDATE NO ACTION ON DELETE CASCADE" +
              ")",
          )
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_section_notifications_centerId` ON `section_notifications` (`centerId`)")
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_section_notifications_centerId_section_recipientRole` ON `section_notifications` (`centerId`, `section`, `recipientRole`)")
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_section_notifications_recipientEntityId` ON `section_notifications` (`recipientEntityId`)")
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_section_notifications_relatedRequestId` ON `section_notifications` (`relatedRequestId`)")
        }
      }

    val MIGRATION_5_6 =
      object : Migration(5, 6) {
        override fun migrate(db: SupportSQLiteDatabase) {
          // 1. Expand courses non-destructively
          db.execSQL("ALTER TABLE `courses` ADD COLUMN `specializationId` TEXT")
          db.execSQL("ALTER TABLE `courses` ADD COLUMN `ageCategoryId` TEXT")
          db.execSQL("ALTER TABLE `courses` ADD COLUMN `startDateIso` TEXT NOT NULL DEFAULT ''")
          db.execSQL("ALTER TABLE `courses` ADD COLUMN `endDateIso` TEXT NOT NULL DEFAULT ''")
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_courses_specializationId` ON `courses` (`specializationId`)")
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_courses_ageCategoryId` ON `courses` (`ageCategoryId`)")

          // 2. specializations
          db.execSQL(
            "CREATE TABLE IF NOT EXISTS `specializations` (" +
              "`specializationId` TEXT NOT NULL, " +
              "`centerId` TEXT NOT NULL, " +
              "`nameAr` TEXT NOT NULL, " +
              "`nameTr` TEXT NOT NULL, " +
              "`legacyDiscipline` TEXT, " +
              "`status` TEXT NOT NULL, " +
              "`createdAtEpochMs` INTEGER NOT NULL, " +
              "`updatedAtEpochMs` INTEGER NOT NULL, " +
              "PRIMARY KEY(`specializationId`), " +
              "FOREIGN KEY(`centerId`) REFERENCES `academies`(`centerId`) ON UPDATE NO ACTION ON DELETE CASCADE" +
              ")",
          )
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_specializations_centerId` ON `specializations` (`centerId`)")
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_specializations_centerId_status` ON `specializations` (`centerId`, `status`)")

          // 3. coach_specializations (M2M)
          db.execSQL(
            "CREATE TABLE IF NOT EXISTS `coach_specializations` (" +
              "`centerId` TEXT NOT NULL, " +
              "`coachId` TEXT NOT NULL, " +
              "`specializationId` TEXT NOT NULL, " +
              "`createdAtEpochMs` INTEGER NOT NULL, " +
              "PRIMARY KEY(`coachId`, `specializationId`), " +
              "FOREIGN KEY(`centerId`) REFERENCES `academies`(`centerId`) ON UPDATE NO ACTION ON DELETE CASCADE, " +
              "FOREIGN KEY(`coachId`) REFERENCES `coaches`(`coachId`) ON UPDATE NO ACTION ON DELETE CASCADE, " +
              "FOREIGN KEY(`specializationId`) REFERENCES `specializations`(`specializationId`) ON UPDATE NO ACTION ON DELETE RESTRICT" +
              ")",
          )
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_coach_specializations_centerId` ON `coach_specializations` (`centerId`)")
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_coach_specializations_coachId` ON `coach_specializations` (`coachId`)")
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_coach_specializations_specializationId` ON `coach_specializations` (`specializationId`)")

          // 4. age_categories
          db.execSQL(
            "CREATE TABLE IF NOT EXISTS `age_categories` (" +
              "`ageCategoryId` TEXT NOT NULL, " +
              "`centerId` TEXT NOT NULL, " +
              "`nameAr` TEXT NOT NULL, " +
              "`nameTr` TEXT NOT NULL, " +
              "`minAge` INTEGER, " +
              "`maxAge` INTEGER, " +
              "`status` TEXT NOT NULL, " +
              "`createdAtEpochMs` INTEGER NOT NULL, " +
              "`updatedAtEpochMs` INTEGER NOT NULL, " +
              "PRIMARY KEY(`ageCategoryId`), " +
              "FOREIGN KEY(`centerId`) REFERENCES `academies`(`centerId`) ON UPDATE NO ACTION ON DELETE CASCADE" +
              ")",
          )
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_age_categories_centerId` ON `age_categories` (`centerId`)")
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_age_categories_centerId_status` ON `age_categories` (`centerId`, `status`)")

          // 5. weekly_schedule_slots
          db.execSQL(
            "CREATE TABLE IF NOT EXISTS `weekly_schedule_slots` (" +
              "`slotId` TEXT NOT NULL, " +
              "`centerId` TEXT NOT NULL, " +
              "`courseId` TEXT NOT NULL, " +
              "`groupId` TEXT NOT NULL, " +
              "`coachId` TEXT NOT NULL, " +
              "`dayIndex` INTEGER NOT NULL, " +
              "`startMinuteOfDay` INTEGER NOT NULL, " +
              "`endMinuteOfDay` INTEGER NOT NULL, " +
              "`hallAr` TEXT NOT NULL, " +
              "`hallTr` TEXT NOT NULL, " +
              "`effectiveStartDateIso` TEXT NOT NULL, " +
              "`effectiveEndDateIso` TEXT NOT NULL, " +
              "`isActive` INTEGER NOT NULL, " +
              "`createdAtEpochMs` INTEGER NOT NULL, " +
              "`updatedAtEpochMs` INTEGER NOT NULL, " +
              "PRIMARY KEY(`slotId`), " +
              "FOREIGN KEY(`centerId`) REFERENCES `academies`(`centerId`) ON UPDATE NO ACTION ON DELETE CASCADE, " +
              "FOREIGN KEY(`courseId`) REFERENCES `courses`(`courseId`) ON UPDATE NO ACTION ON DELETE CASCADE, " +
              "FOREIGN KEY(`groupId`) REFERENCES `training_groups`(`groupId`) ON UPDATE NO ACTION ON DELETE CASCADE, " +
              "FOREIGN KEY(`coachId`) REFERENCES `coaches`(`coachId`) ON UPDATE NO ACTION ON DELETE RESTRICT" +
              ")",
          )
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_weekly_schedule_slots_centerId` ON `weekly_schedule_slots` (`centerId`)")
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_weekly_schedule_slots_courseId` ON `weekly_schedule_slots` (`courseId`)")
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_weekly_schedule_slots_groupId` ON `weekly_schedule_slots` (`groupId`)")
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_weekly_schedule_slots_coachId_dayIndex` ON `weekly_schedule_slots` (`coachId`, `dayIndex`)")

          // 6. schedule_change_logs
          db.execSQL(
            "CREATE TABLE IF NOT EXISTS `schedule_change_logs` (" +
              "`logId` TEXT NOT NULL, " +
              "`centerId` TEXT NOT NULL, " +
              "`courseId` TEXT NOT NULL, " +
              "`slotId` TEXT, " +
              "`actualSessionId` TEXT, " +
              "`actionType` TEXT NOT NULL, " +
              "`summary` TEXT NOT NULL, " +
              "`reason` TEXT NOT NULL, " +
              "`performedBy` TEXT NOT NULL, " +
              "`createdAtEpochMs` INTEGER NOT NULL, " +
              "PRIMARY KEY(`logId`), " +
              "FOREIGN KEY(`centerId`) REFERENCES `academies`(`centerId`) ON UPDATE NO ACTION ON DELETE CASCADE, " +
              "FOREIGN KEY(`courseId`) REFERENCES `courses`(`courseId`) ON UPDATE NO ACTION ON DELETE CASCADE" +
              ")",
          )
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_schedule_change_logs_centerId` ON `schedule_change_logs` (`centerId`)")
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_schedule_change_logs_courseId` ON `schedule_change_logs` (`courseId`)")

          // 7. actual_class_sessions
          db.execSQL(
            "CREATE TABLE IF NOT EXISTS `actual_class_sessions` (" +
              "`actualSessionId` TEXT NOT NULL, " +
              "`centerId` TEXT NOT NULL, " +
              "`courseId` TEXT NOT NULL, " +
              "`groupId` TEXT NOT NULL, " +
              "`slotId` TEXT, " +
              "`coachId` TEXT NOT NULL, " +
              "`sessionDateIso` TEXT NOT NULL, " +
              "`startMinuteOfDay` INTEGER NOT NULL, " +
              "`endMinuteOfDay` INTEGER NOT NULL, " +
              "`hallAr` TEXT NOT NULL, " +
              "`hallTr` TEXT NOT NULL, " +
              "`status` TEXT NOT NULL, " +
              "`approvedForPay` INTEGER NOT NULL, " +
              "`originalDateIso` TEXT, " +
              "`originalStartMinuteOfDay` INTEGER, " +
              "`originalEndMinuteOfDay` INTEGER, " +
              "`originalCoachId` TEXT, " +
              "`changeReason` TEXT NOT NULL, " +
              "`notes` TEXT NOT NULL, " +
              "`modifiedBy` TEXT, " +
              "`modifiedAtEpochMs` INTEGER, " +
              "`executedAtEpochMs` INTEGER, " +
              "`createdAtEpochMs` INTEGER NOT NULL, " +
              "`updatedAtEpochMs` INTEGER NOT NULL, " +
              "PRIMARY KEY(`actualSessionId`), " +
              "FOREIGN KEY(`centerId`) REFERENCES `academies`(`centerId`) ON UPDATE NO ACTION ON DELETE CASCADE, " +
              "FOREIGN KEY(`courseId`) REFERENCES `courses`(`courseId`) ON UPDATE NO ACTION ON DELETE RESTRICT, " +
              "FOREIGN KEY(`groupId`) REFERENCES `training_groups`(`groupId`) ON UPDATE NO ACTION ON DELETE RESTRICT, " +
              "FOREIGN KEY(`coachId`) REFERENCES `coaches`(`coachId`) ON UPDATE NO ACTION ON DELETE RESTRICT" +
              ")",
          )
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_actual_class_sessions_centerId` ON `actual_class_sessions` (`centerId`)")
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_actual_class_sessions_centerId_sessionDateIso` ON `actual_class_sessions` (`centerId`, `sessionDateIso`)")
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_actual_class_sessions_courseId` ON `actual_class_sessions` (`courseId`)")
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_actual_class_sessions_coachId` ON `actual_class_sessions` (`coachId`)")
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_actual_class_sessions_groupId` ON `actual_class_sessions` (`groupId`)")

          // 8. coach_financial_agreements
          db.execSQL(
            "CREATE TABLE IF NOT EXISTS `coach_financial_agreements` (" +
              "`agreementId` TEXT NOT NULL, " +
              "`centerId` TEXT NOT NULL, " +
              "`coachId` TEXT NOT NULL, " +
              "`paymentType` TEXT NOT NULL, " +
              "`monthlyFixedAmount` INTEGER NOT NULL, " +
              "`percentageBps` INTEGER NOT NULL, " +
              "`perSessionAmount` INTEGER NOT NULL, " +
              "`eligibleCourseIdsCsv` TEXT NOT NULL, " +
              "`startDateIso` TEXT NOT NULL, " +
              "`endDateIso` TEXT NOT NULL, " +
              "`notes` TEXT NOT NULL, " +
              "`isActive` INTEGER NOT NULL, " +
              "`createdAtEpochMs` INTEGER NOT NULL, " +
              "`updatedAtEpochMs` INTEGER NOT NULL, " +
              "PRIMARY KEY(`agreementId`), " +
              "FOREIGN KEY(`centerId`) REFERENCES `academies`(`centerId`) ON UPDATE NO ACTION ON DELETE CASCADE, " +
              "FOREIGN KEY(`coachId`) REFERENCES `coaches`(`coachId`) ON UPDATE NO ACTION ON DELETE RESTRICT" +
              ")",
          )
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_coach_financial_agreements_centerId` ON `coach_financial_agreements` (`centerId`)")
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_coach_financial_agreements_coachId` ON `coach_financial_agreements` (`coachId`)")
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_coach_financial_agreements_centerId_coachId_isActive` ON `coach_financial_agreements` (`centerId`, `coachId`, `isActive`)")

          // 9. coach_accruals
          db.execSQL(
            "CREATE TABLE IF NOT EXISTS `coach_accruals` (" +
              "`accrualId` TEXT NOT NULL, " +
              "`centerId` TEXT NOT NULL, " +
              "`coachId` TEXT NOT NULL, " +
              "`agreementId` TEXT NOT NULL, " +
              "`periodKey` TEXT NOT NULL, " +
              "`sourceType` TEXT NOT NULL, " +
              "`sourceRefId` TEXT NOT NULL, " +
              "`courseId` TEXT, " +
              "`descriptionAr` TEXT NOT NULL, " +
              "`descriptionTr` TEXT NOT NULL, " +
              "`grossAmount` INTEGER NOT NULL, " +
              "`adjustedNetAmount` INTEGER NOT NULL, " +
              "`paidAmount` INTEGER NOT NULL, " +
              "`status` TEXT NOT NULL, " +
              "`notes` TEXT NOT NULL, " +
              "`lockedAtEpochMs` INTEGER, " +
              "`lockedBy` TEXT, " +
              "`createdAtEpochMs` INTEGER NOT NULL, " +
              "`updatedAtEpochMs` INTEGER NOT NULL, " +
              "PRIMARY KEY(`accrualId`), " +
              "FOREIGN KEY(`centerId`) REFERENCES `academies`(`centerId`) ON UPDATE NO ACTION ON DELETE CASCADE, " +
              "FOREIGN KEY(`coachId`) REFERENCES `coaches`(`coachId`) ON UPDATE NO ACTION ON DELETE RESTRICT, " +
              "FOREIGN KEY(`agreementId`) REFERENCES `coach_financial_agreements`(`agreementId`) ON UPDATE NO ACTION ON DELETE RESTRICT" +
              ")",
          )
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_coach_accruals_centerId` ON `coach_accruals` (`centerId`)")
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_coach_accruals_coachId` ON `coach_accruals` (`coachId`)")
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_coach_accruals_agreementId` ON `coach_accruals` (`agreementId`)")
          db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_coach_accruals_centerId_coachId_periodKey_sourceType_sourceRefId` ON `coach_accruals` (`centerId`, `coachId`, `periodKey`, `sourceType`, `sourceRefId`)")

          // 10. coach_financial_adjustments
          db.execSQL(
            "CREATE TABLE IF NOT EXISTS `coach_financial_adjustments` (" +
              "`adjustmentId` TEXT NOT NULL, " +
              "`centerId` TEXT NOT NULL, " +
              "`coachId` TEXT NOT NULL, " +
              "`accrualId` TEXT NOT NULL, " +
              "`periodKey` TEXT NOT NULL, " +
              "`deltaAmount` INTEGER NOT NULL, " +
              "`reason` TEXT NOT NULL, " +
              "`performedBy` TEXT NOT NULL, " +
              "`createdAtEpochMs` INTEGER NOT NULL, " +
              "PRIMARY KEY(`adjustmentId`), " +
              "FOREIGN KEY(`centerId`) REFERENCES `academies`(`centerId`) ON UPDATE NO ACTION ON DELETE CASCADE, " +
              "FOREIGN KEY(`coachId`) REFERENCES `coaches`(`coachId`) ON UPDATE NO ACTION ON DELETE RESTRICT, " +
              "FOREIGN KEY(`accrualId`) REFERENCES `coach_accruals`(`accrualId`) ON UPDATE NO ACTION ON DELETE RESTRICT" +
              ")",
          )
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_coach_financial_adjustments_centerId` ON `coach_financial_adjustments` (`centerId`)")
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_coach_financial_adjustments_coachId` ON `coach_financial_adjustments` (`coachId`)")
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_coach_financial_adjustments_accrualId` ON `coach_financial_adjustments` (`accrualId`)")

          // 11. coach_payouts
          db.execSQL(
            "CREATE TABLE IF NOT EXISTS `coach_payouts` (" +
              "`payoutId` TEXT NOT NULL, " +
              "`centerId` TEXT NOT NULL, " +
              "`coachId` TEXT NOT NULL, " +
              "`accrualId` TEXT, " +
              "`periodKey` TEXT NOT NULL, " +
              "`amount` INTEGER NOT NULL, " +
              "`paymentMethod` TEXT NOT NULL, " +
              "`payoutDateIso` TEXT NOT NULL, " +
              "`idempotencyKey` TEXT NOT NULL, " +
              "`transactionId` TEXT NOT NULL, " +
              "`notes` TEXT NOT NULL, " +
              "`performedBy` TEXT NOT NULL, " +
              "`createdAtEpochMs` INTEGER NOT NULL, " +
              "PRIMARY KEY(`payoutId`), " +
              "FOREIGN KEY(`centerId`) REFERENCES `academies`(`centerId`) ON UPDATE NO ACTION ON DELETE CASCADE, " +
              "FOREIGN KEY(`coachId`) REFERENCES `coaches`(`coachId`) ON UPDATE NO ACTION ON DELETE RESTRICT, " +
              "FOREIGN KEY(`accrualId`) REFERENCES `coach_accruals`(`accrualId`) ON UPDATE NO ACTION ON DELETE SET NULL, " +
              "FOREIGN KEY(`transactionId`) REFERENCES `financial_transactions`(`transactionId`) ON UPDATE NO ACTION ON DELETE RESTRICT" +
              ")",
          )
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_coach_payouts_centerId` ON `coach_payouts` (`centerId`)")
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_coach_payouts_coachId` ON `coach_payouts` (`coachId`)")
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_coach_payouts_accrualId` ON `coach_payouts` (`accrualId`)")
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_coach_payouts_transactionId` ON `coach_payouts` (`transactionId`)")
          db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_coach_payouts_centerId_idempotencyKey` ON `coach_payouts` (`centerId`, `idempotencyKey`)")

          // 12. coach_rewards_gifts
          db.execSQL(
            "CREATE TABLE IF NOT EXISTS `coach_rewards_gifts` (" +
              "`rewardId` TEXT NOT NULL, " +
              "`centerId` TEXT NOT NULL, " +
              "`coachId` TEXT NOT NULL, " +
              "`rewardType` TEXT NOT NULL, " +
              "`title` TEXT NOT NULL, " +
              "`description` TEXT NOT NULL, " +
              "`estimatedValue` INTEGER, " +
              "`awardDateIso` TEXT NOT NULL, " +
              "`reason` TEXT NOT NULL, " +
              "`notes` TEXT NOT NULL, " +
              "`deliveryStatus` TEXT NOT NULL, " +
              "`deliveredDateIso` TEXT, " +
              "`linkedAccrualId` TEXT, " +
              "`recordedBy` TEXT NOT NULL, " +
              "`createdAtEpochMs` INTEGER NOT NULL, " +
              "`updatedAtEpochMs` INTEGER NOT NULL, " +
              "PRIMARY KEY(`rewardId`), " +
              "FOREIGN KEY(`centerId`) REFERENCES `academies`(`centerId`) ON UPDATE NO ACTION ON DELETE CASCADE, " +
              "FOREIGN KEY(`coachId`) REFERENCES `coaches`(`coachId`) ON UPDATE NO ACTION ON DELETE RESTRICT, " +
              "FOREIGN KEY(`linkedAccrualId`) REFERENCES `coach_accruals`(`accrualId`) ON UPDATE NO ACTION ON DELETE SET NULL" +
              ")",
          )
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_coach_rewards_gifts_centerId` ON `coach_rewards_gifts` (`centerId`)")
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_coach_rewards_gifts_coachId` ON `coach_rewards_gifts` (`coachId`)")
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_coach_rewards_gifts_linkedAccrualId` ON `coach_rewards_gifts` (`linkedAccrualId`)")

          // 13. Non-destructive backfill for every existing academy
          val centerIds = ArrayList<String>()
          db.query("SELECT centerId FROM academies").use { cursor ->
            while (cursor.moveToNext()) {
              centerIds += cursor.getString(0)
            }
          }
          val nowMs = System.currentTimeMillis()
          centerIds.forEach { cid ->
            SampleAcademyData.defaultSpecializations(cid).forEach { spec ->
              db.execSQL(
                "INSERT OR IGNORE INTO `specializations` (specializationId, centerId, nameAr, nameTr, legacyDiscipline, status, createdAtEpochMs, updatedAtEpochMs) VALUES (?, ?, ?, ?, ?, 'ACTIVE', ?, ?)",
                arrayOf<Any?>(
                  spec.specializationId,
                  cid,
                  spec.name.ar,
                  spec.name.tr,
                  spec.legacyDiscipline?.name,
                  nowMs,
                  nowMs,
                ),
              )
            }
            SampleAcademyData.defaultAgeCategories(cid).forEach { ageCat ->
              db.execSQL(
                "INSERT OR IGNORE INTO `age_categories` (ageCategoryId, centerId, nameAr, nameTr, minAge, maxAge, status, createdAtEpochMs, updatedAtEpochMs) VALUES (?, ?, ?, ?, ?, ?, 'ACTIVE', ?, ?)",
                arrayOf<Any?>(
                  ageCat.ageCategoryId,
                  cid,
                  ageCat.name.ar,
                  ageCat.name.tr,
                  ageCat.minAge,
                  ageCat.maxAge,
                  nowMs,
                  nowMs,
                ),
              )
            }

            // Link existing coaches to matching specialization
            db.query("SELECT coachId, specialty FROM coaches WHERE centerId = ?", arrayOf(cid)).use { cCur ->
              while (cCur.moveToNext()) {
                val coachId = cCur.getString(0)
                val disc =
                  runCatching { com.example.model.CourseDiscipline.valueOf(cCur.getString(1)) }
                    .getOrDefault(com.example.model.CourseDiscipline.KICKBOXING)
                val specId = SampleAcademyData.specializationIdFor(cid, disc)
                db.execSQL(
                  "INSERT OR IGNORE INTO `coach_specializations` (centerId, coachId, specializationId, createdAtEpochMs) VALUES (?, ?, ?, ?)",
                  arrayOf<Any>(cid, coachId, specId, nowMs),
                )
              }
            }

            // Link existing courses to matching specialization + age category
            db.query(
              "SELECT courseId, discipline, ageGroupAr FROM courses WHERE centerId = ?",
              arrayOf(cid),
            ).use { crsCur ->
              while (crsCur.moveToNext()) {
                val courseId = crsCur.getString(0)
                val disc =
                  runCatching { com.example.model.CourseDiscipline.valueOf(crsCur.getString(1)) }
                    .getOrDefault(com.example.model.CourseDiscipline.KICKBOXING)
                val ageText = crsCur.getString(2).orEmpty()
                val specId = SampleAcademyData.specializationIdFor(cid, disc)
                val ageId =
                  when {
                    ageText.contains("أطفال") -> "age_${cid}_kids"
                    ageText.contains("ناشئين") -> "age_${cid}_juniors"
                    ageText.contains("شباب") -> "age_${cid}_youth"
                    ageText.contains("كبار") -> "age_${cid}_adults"
                    else -> "age_${cid}_all"
                  }
                db.execSQL(
                  "UPDATE `courses` SET specializationId = COALESCE(specializationId, ?), ageCategoryId = COALESCE(ageCategoryId, ?) WHERE courseId = ?",
                  arrayOf<Any>(specId, ageId, courseId),
                )
              }
            }

            // Backfill weekly_schedule_slots from existing schedule_sessions
            db.query(
              "SELECT sessionId, courseId, groupId, coachId, dayIndex, timeRange, hallAr, hallTr FROM schedule_sessions WHERE centerId = ?",
              arrayOf(cid),
            ).use { sesCur ->
              while (sesCur.moveToNext()) {
                val sesId = sesCur.getString(0)
                val crsId = sesCur.getString(1)
                val grpId = sesCur.getString(2)
                val coachId = sesCur.getString(3)
                val dayIdx = sesCur.getInt(4)
                val range = sesCur.getString(5)
                val hallAr = sesCur.getString(6)
                val hallTr = sesCur.getString(7)
                val (startMin, endMin) =
                  com.example.model.TimeFormatUtils.parseTimeRangeToMinutes(range)
                db.execSQL(
                  "INSERT OR IGNORE INTO `weekly_schedule_slots` (slotId, centerId, courseId, groupId, coachId, dayIndex, startMinuteOfDay, endMinuteOfDay, hallAr, hallTr, effectiveStartDateIso, effectiveEndDateIso, isActive, createdAtEpochMs, updatedAtEpochMs) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, '', '', 1, ?, ?)",
                  arrayOf<Any>(
                    "slot_$sesId",
                    cid,
                    crsId,
                    grpId,
                    coachId,
                    dayIdx,
                    startMin,
                    endMin,
                    hallAr,
                    hallTr,
                    nowMs,
                    nowMs,
                  ),
                )
              }
            }
          }
        }
      }

    val MIGRATION_6_7 =
      object : Migration(6, 7) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL("ALTER TABLE `academy_messages` ADD COLUMN `senderUserId` TEXT NOT NULL DEFAULT ''")
          db.execSQL("ALTER TABLE `academy_messages` ADD COLUMN `senderRole` TEXT NOT NULL DEFAULT 'MANAGER'")
          db.execSQL("ALTER TABLE `academy_messages` ADD COLUMN `targetType` TEXT NOT NULL DEFAULT 'ALL_USERS'")
          db.execSQL("ALTER TABLE `academy_messages` ADD COLUMN `groupId` TEXT")
          db.execSQL("ALTER TABLE `academy_messages` ADD COLUMN `courseId` TEXT")
          db.execSQL("ALTER TABLE `academy_messages` ADD COLUMN `recipientCount` INTEGER NOT NULL DEFAULT 0")
          db.execSQL("ALTER TABLE `academy_messages` ADD COLUMN `status` TEXT NOT NULL DEFAULT 'ACTIVE'")
          db.execSQL("ALTER TABLE `academy_messages` ADD COLUMN `updatedAtEpochMs` INTEGER")
          db.execSQL("ALTER TABLE `academy_messages` ADD COLUMN `deletedAtEpochMs` INTEGER")
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_academy_messages_centerId_status` ON `academy_messages` (`centerId`, `status`)",
          )

          db.execSQL(
            "CREATE TABLE IF NOT EXISTS `message_recipients` (" +
              "`recipientRecordId` TEXT NOT NULL, " +
              "`centerId` TEXT NOT NULL, " +
              "`messageId` TEXT NOT NULL, " +
              "`recipientType` TEXT NOT NULL, " +
              "`recipientId` TEXT NOT NULL, " +
              "`recipientNameSnapshotAr` TEXT NOT NULL, " +
              "`recipientNameSnapshotTr` TEXT NOT NULL, " +
              "`isRead` INTEGER NOT NULL, " +
              "`readAtEpochMs` INTEGER, " +
              "PRIMARY KEY(`recipientRecordId`), " +
              "FOREIGN KEY(`centerId`) REFERENCES `academies`(`centerId`) ON UPDATE NO ACTION ON DELETE CASCADE, " +
              "FOREIGN KEY(`messageId`) REFERENCES `academy_messages`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE" +
              ")",
          )
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_message_recipients_centerId` ON `message_recipients` (`centerId`)")
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_message_recipients_messageId` ON `message_recipients` (`messageId`)")
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_message_recipients_centerId_recipientType_recipientId` ON `message_recipients` (`centerId`, `recipientType`, `recipientId`)",
          )
          db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_message_recipients_centerId_messageId_recipientType_recipientId` ON `message_recipients` (`centerId`, `messageId`, `recipientType`, `recipientId`)",
          )

          db.execSQL(
            "CREATE TABLE IF NOT EXISTS `message_audit_logs` (" +
              "`auditId` TEXT NOT NULL, " +
              "`centerId` TEXT NOT NULL, " +
              "`messageId` TEXT NOT NULL, " +
              "`actionType` TEXT NOT NULL, " +
              "`oldTitle` TEXT, " +
              "`newTitle` TEXT, " +
              "`oldBody` TEXT, " +
              "`newBody` TEXT, " +
              "`reason` TEXT NOT NULL, " +
              "`performedBy` TEXT NOT NULL, " +
              "`createdAtEpochMs` INTEGER NOT NULL, " +
              "PRIMARY KEY(`auditId`), " +
              "FOREIGN KEY(`centerId`) REFERENCES `academies`(`centerId`) ON UPDATE NO ACTION ON DELETE CASCADE, " +
              "FOREIGN KEY(`messageId`) REFERENCES `academy_messages`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE" +
              ")",
          )
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_message_audit_logs_centerId` ON `message_audit_logs` (`centerId`)")
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_message_audit_logs_messageId` ON `message_audit_logs` (`messageId`)")
        }
      }

    val MIGRATION_7_8 =
      object : Migration(7, 8) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL("ALTER TABLE `achievements` ADD COLUMN `publishStatus` TEXT NOT NULL DEFAULT 'PUBLISHED'")
          db.execSQL("ALTER TABLE `achievements` ADD COLUMN `publishedDateIso` TEXT NOT NULL DEFAULT ''")
          db.execSQL("ALTER TABLE `achievements` ADD COLUMN `createdByUserId` TEXT NOT NULL DEFAULT ''")
          db.execSQL("ALTER TABLE `achievements` ADD COLUMN `createdAtEpochMs` INTEGER NOT NULL DEFAULT 0")
          db.execSQL("ALTER TABLE `achievements` ADD COLUMN `updatedAtEpochMs` INTEGER")
          db.execSQL("ALTER TABLE `achievements` ADD COLUMN `archivedAtEpochMs` INTEGER")
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_achievements_centerId_publishStatus` ON `achievements` (`centerId`, `publishStatus`)",
          )

          db.execSQL("ALTER TABLE `academy_stories` ADD COLUMN `imageUri` TEXT")
          db.execSQL("ALTER TABLE `academy_stories` ADD COLUMN `status` TEXT NOT NULL DEFAULT 'ACTIVE'")
          db.execSQL("ALTER TABLE `academy_stories` ADD COLUMN `publishedDateIso` TEXT NOT NULL DEFAULT ''")
          db.execSQL("ALTER TABLE `academy_stories` ADD COLUMN `expiresAtDateIso` TEXT NOT NULL DEFAULT ''")
          db.execSQL("ALTER TABLE `academy_stories` ADD COLUMN `createdByUserId` TEXT NOT NULL DEFAULT ''")
          db.execSQL("ALTER TABLE `academy_stories` ADD COLUMN `createdAtEpochMs` INTEGER NOT NULL DEFAULT 0")
          db.execSQL("ALTER TABLE `academy_stories` ADD COLUMN `updatedAtEpochMs` INTEGER")
          db.execSQL("ALTER TABLE `academy_stories` ADD COLUMN `archivedAtEpochMs` INTEGER")
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_academy_stories_centerId_status` ON `academy_stories` (`centerId`, `status`)",
          )
        }
      }

    val MIGRATION_8_9 =
      object : Migration(8, 9) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            "CREATE TABLE IF NOT EXISTS `direct_conversations` (" +
              "`conversationId` TEXT NOT NULL, " +
              "`centerId` TEXT NOT NULL, " +
              "`creatorEntityId` TEXT NOT NULL, " +
              "`creatorRole` TEXT NOT NULL, " +
              "`creatorNameAr` TEXT NOT NULL, " +
              "`creatorNameTr` TEXT NOT NULL, " +
              "`subject` TEXT NOT NULL, " +
              "`status` TEXT NOT NULL, " +
              "`unreadCountForManager` INTEGER NOT NULL, " +
              "`unreadCountForParticipant` INTEGER NOT NULL, " +
              "`lastMessageSnippet` TEXT NOT NULL, " +
              "`lastMessageEpochMs` INTEGER NOT NULL, " +
              "`createdAtEpochMs` INTEGER NOT NULL, " +
              "`updatedAtEpochMs` INTEGER NOT NULL, " +
              "`closedAtEpochMs` INTEGER, " +
              "`closedBy` TEXT, " +
              "PRIMARY KEY(`conversationId`), " +
              "FOREIGN KEY(`centerId`) REFERENCES `academies`(`centerId`) ON UPDATE NO ACTION ON DELETE CASCADE" +
              ")",
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_direct_conversations_centerId` ON `direct_conversations` (`centerId`)",
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_direct_conversations_centerId_creatorRole_creatorEntityId` ON `direct_conversations` (`centerId`, `creatorRole`, `creatorEntityId`)",
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_direct_conversations_centerId_status` ON `direct_conversations` (`centerId`, `status`)",
          )

          db.execSQL(
            "CREATE TABLE IF NOT EXISTS `direct_messages` (" +
              "`messageId` TEXT NOT NULL, " +
              "`conversationId` TEXT NOT NULL, " +
              "`centerId` TEXT NOT NULL, " +
              "`senderEntityId` TEXT NOT NULL, " +
              "`senderRole` TEXT NOT NULL, " +
              "`senderNameAr` TEXT NOT NULL, " +
              "`senderNameTr` TEXT NOT NULL, " +
              "`recipientEntityId` TEXT NOT NULL, " +
              "`recipientRole` TEXT NOT NULL, " +
              "`body` TEXT NOT NULL, " +
              "`createdAtEpochMs` INTEGER NOT NULL, " +
              "`isRead` INTEGER NOT NULL, " +
              "`readAtEpochMs` INTEGER, " +
              "PRIMARY KEY(`messageId`), " +
              "FOREIGN KEY(`centerId`) REFERENCES `academies`(`centerId`) ON UPDATE NO ACTION ON DELETE CASCADE, " +
              "FOREIGN KEY(`conversationId`) REFERENCES `direct_conversations`(`conversationId`) ON UPDATE NO ACTION ON DELETE CASCADE" +
              ")",
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_direct_messages_centerId` ON `direct_messages` (`centerId`)",
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_direct_messages_conversationId` ON `direct_messages` (`conversationId`)",
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_direct_messages_centerId_senderEntityId` ON `direct_messages` (`centerId`, `senderEntityId`)",
          )
        }
      }

    val MIGRATION_9_10 =
      object : Migration(9, 10) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            "ALTER TABLE `direct_messages` ADD COLUMN `isEdited` INTEGER NOT NULL DEFAULT 0",
          )
          db.execSQL(
            "ALTER TABLE `direct_messages` ADD COLUMN `editedAtEpochMs` INTEGER",
          )
          db.execSQL(
            "ALTER TABLE `direct_messages` ADD COLUMN `editedBy` TEXT",
          )
          db.execSQL(
            "ALTER TABLE `direct_messages` ADD COLUMN `isDeleted` INTEGER NOT NULL DEFAULT 0",
          )
          db.execSQL(
            "ALTER TABLE `direct_messages` ADD COLUMN `deletedAtEpochMs` INTEGER",
          )
          db.execSQL(
            "ALTER TABLE `direct_messages` ADD COLUMN `deletedBy` TEXT",
          )
          db.execSQL(
            "ALTER TABLE `direct_messages` ADD COLUMN `deletionReason` TEXT NOT NULL DEFAULT ''",
          )

          db.execSQL(
            "CREATE TABLE IF NOT EXISTS `direct_message_audit_logs` (" +
              "`auditId` TEXT NOT NULL, " +
              "`centerId` TEXT NOT NULL, " +
              "`conversationId` TEXT NOT NULL, " +
              "`messageId` TEXT NOT NULL, " +
              "`actionType` TEXT NOT NULL, " +
              "`oldBody` TEXT, " +
              "`newBody` TEXT, " +
              "`reason` TEXT NOT NULL, " +
              "`performedBy` TEXT NOT NULL, " +
              "`performerRole` TEXT NOT NULL, " +
              "`createdAtEpochMs` INTEGER NOT NULL, " +
              "PRIMARY KEY(`auditId`), " +
              "FOREIGN KEY(`centerId`) REFERENCES `academies`(`centerId`) ON UPDATE NO ACTION ON DELETE CASCADE, " +
              "FOREIGN KEY(`conversationId`) REFERENCES `direct_conversations`(`conversationId`) ON UPDATE NO ACTION ON DELETE CASCADE, " +
              "FOREIGN KEY(`messageId`) REFERENCES `direct_messages`(`messageId`) ON UPDATE NO ACTION ON DELETE CASCADE" +
              ")",
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_direct_message_audit_logs_centerId` ON `direct_message_audit_logs` (`centerId`)",
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_direct_message_audit_logs_conversationId` ON `direct_message_audit_logs` (`conversationId`)",
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_direct_message_audit_logs_messageId` ON `direct_message_audit_logs` (`messageId`)",
          )

          db.execSQL(
            "CREATE TABLE IF NOT EXISTS `user_activity` (" +
              "`centerId` TEXT NOT NULL, " +
              "`userId` TEXT NOT NULL, " +
              "`userRole` TEXT NOT NULL, " +
              "`lastActivityEpochMs` INTEGER NOT NULL, " +
              "PRIMARY KEY(`centerId`, `userId`, `userRole`), " +
              "FOREIGN KEY(`centerId`) REFERENCES `academies`(`centerId`) ON UPDATE NO ACTION ON DELETE CASCADE" +
              ")",
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_user_activity_centerId` ON `user_activity` (`centerId`)",
          )
        }
      }

    val MIGRATION_10_11 =
      object : Migration(10, 11) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL("ALTER TABLE `achievements` ADD COLUMN `imageUri` TEXT")
          db.execSQL(
            "ALTER TABLE `academy_stories` ADD COLUMN `expiresAtEpochMs` INTEGER NOT NULL DEFAULT 0",
          )
          db.execSQL("ALTER TABLE `academy_stories` ADD COLUMN `achievementId` TEXT")
          db.execSQL(
            "ALTER TABLE `academy_stories` ADD COLUMN `authorRole` TEXT NOT NULL DEFAULT 'MANAGER'",
          )
          db.execSQL(
            "ALTER TABLE `academy_stories` ADD COLUMN `authorDisplayName` TEXT NOT NULL DEFAULT ''",
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_academy_stories_centerId_achievementId` ON `academy_stories` (`centerId`, `achievementId`)",
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_academy_stories_centerId_expiresAtEpochMs` ON `academy_stories` (`centerId`, `expiresAtEpochMs`)",
          )
          db.execSQL(
            "CREATE TABLE IF NOT EXISTS `story_publishing_settings` (" +
              "`centerId` TEXT NOT NULL, " +
              "`coachMode` TEXT NOT NULL DEFAULT 'VIEW_ONLY', " +
              "`studentMode` TEXT NOT NULL DEFAULT 'VIEW_ONLY', " +
              "`updatedByUserId` TEXT NOT NULL DEFAULT '', " +
              "`updatedAtEpochMs` INTEGER NOT NULL DEFAULT 0, " +
              "PRIMARY KEY(`centerId`), " +
              "FOREIGN KEY(`centerId`) REFERENCES `academies`(`centerId`) ON UPDATE NO ACTION ON DELETE CASCADE" +
              ")",
          )
          db.execSQL(
            "CREATE TABLE IF NOT EXISTS `story_views` (" +
              "`centerId` TEXT NOT NULL, " +
              "`storyId` TEXT NOT NULL, " +
              "`viewerUserId` TEXT NOT NULL, " +
              "`viewedAtEpochMs` INTEGER NOT NULL, " +
              "PRIMARY KEY(`centerId`, `storyId`, `viewerUserId`), " +
              "FOREIGN KEY(`centerId`) REFERENCES `academies`(`centerId`) ON UPDATE NO ACTION ON DELETE CASCADE, " +
              "FOREIGN KEY(`storyId`) REFERENCES `academy_stories`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE" +
              ")",
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_story_views_centerId` ON `story_views` (`centerId`)",
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_story_views_storyId` ON `story_views` (`storyId`)",
          )
        }
      }

    val MIGRATION_11_12 =
      object : Migration(11, 12) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL("ALTER TABLE `attendance_records` ADD COLUMN `groupId` TEXT")
          db.execSQL("ALTER TABLE `attendance_records` ADD COLUMN `enrollmentId` TEXT")
          db.execSQL("ALTER TABLE `attendance_records` ADD COLUMN `qrTokenId` TEXT")
          db.execSQL("ALTER TABLE `attendance_records` ADD COLUMN `recordedByUserId` TEXT")
          db.execSQL("ALTER TABLE `attendance_records` ADD COLUMN `recordedByRole` TEXT")
          db.execSQL("ALTER TABLE `attendance_records` ADD COLUMN `originalRecordedAtEpochMs` INTEGER")
          db.execSQL("ALTER TABLE `attendance_records` ADD COLUMN `updatedAtEpochMs` INTEGER")
          db.execSQL("ALTER TABLE `attendance_records` ADD COLUMN `updatedBy` TEXT")
          db.execSQL("ALTER TABLE `attendance_records` ADD COLUMN `correctionReason` TEXT")
          db.execSQL("ALTER TABLE `attendance_records` ADD COLUMN `dedupeKey` TEXT")
          db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_attendance_records_dedupeKey` ON `attendance_records` (`dedupeKey`)",
          )

          db.execSQL(
            "ALTER TABLE `attendance_audit_logs` ADD COLUMN `performedByRole` TEXT NOT NULL DEFAULT 'MANAGER'",
          )
          db.execSQL(
            "ALTER TABLE `attendance_audit_logs` ADD COLUMN `originalTime` TEXT NOT NULL DEFAULT ''",
          )

          db.execSQL(
            "CREATE TABLE IF NOT EXISTS `attendance_settings` (" +
              "`centerId` TEXT NOT NULL, " +
              "`courseAttendanceEnabled` INTEGER NOT NULL DEFAULT 1, " +
              "`courseQrEnabled` INTEGER NOT NULL DEFAULT 1, " +
              "`coachCanRecordCourseAttendance` INTEGER NOT NULL DEFAULT 1, " +
              "`coachCanEditCourseAttendance` INTEGER NOT NULL DEFAULT 0, " +
              "`lateGraceMinutes` INTEGER NOT NULL DEFAULT 10, " +
              "`updatedBy` TEXT NOT NULL DEFAULT '', " +
              "`updatedAtEpochMs` INTEGER NOT NULL DEFAULT 0, " +
              "PRIMARY KEY(`centerId`), " +
              "FOREIGN KEY(`centerId`) REFERENCES `academies`(`centerId`) ON UPDATE NO ACTION ON DELETE CASCADE" +
              ")",
          )

          db.execSQL(
            "CREATE TABLE IF NOT EXISTS `student_notes` (" +
              "`noteId` TEXT NOT NULL, " +
              "`centerId` TEXT NOT NULL, " +
              "`studentId` TEXT NOT NULL, " +
              "`title` TEXT NOT NULL, " +
              "`details` TEXT NOT NULL, " +
              "`authorUserId` TEXT NOT NULL, " +
              "`authorName` TEXT NOT NULL, " +
              "`authorRole` TEXT NOT NULL, " +
              "`createdAtEpochMs` INTEGER NOT NULL, " +
              "`updatedAtEpochMs` INTEGER, " +
              "`updatedByName` TEXT, " +
              "`updatedByRole` TEXT, " +
              "PRIMARY KEY(`noteId`), " +
              "FOREIGN KEY(`centerId`) REFERENCES `academies`(`centerId`) ON UPDATE NO ACTION ON DELETE RESTRICT, " +
              "FOREIGN KEY(`studentId`) REFERENCES `students`(`studentId`) ON UPDATE NO ACTION ON DELETE RESTRICT" +
              ")",
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_student_notes_centerId` ON `student_notes` (`centerId`)",
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_student_notes_centerId_studentId` ON `student_notes` (`centerId`, `studentId`)",
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_student_notes_studentId` ON `student_notes` (`studentId`)",
          )

          db.execSQL(
            "CREATE TABLE IF NOT EXISTS `student_note_audit_logs` (" +
              "`auditId` TEXT NOT NULL, " +
              "`centerId` TEXT NOT NULL, " +
              "`noteId` TEXT NOT NULL, " +
              "`studentId` TEXT NOT NULL, " +
              "`oldTitle` TEXT NOT NULL, " +
              "`newTitle` TEXT NOT NULL, " +
              "`oldDetails` TEXT NOT NULL, " +
              "`newDetails` TEXT NOT NULL, " +
              "`reason` TEXT NOT NULL, " +
              "`editedByUserId` TEXT NOT NULL, " +
              "`editedByName` TEXT NOT NULL, " +
              "`editedByRole` TEXT NOT NULL, " +
              "`editedAtEpochMs` INTEGER NOT NULL, " +
              "PRIMARY KEY(`auditId`), " +
              "FOREIGN KEY(`centerId`) REFERENCES `academies`(`centerId`) ON UPDATE NO ACTION ON DELETE RESTRICT, " +
              "FOREIGN KEY(`noteId`) REFERENCES `student_notes`(`noteId`) ON UPDATE NO ACTION ON DELETE CASCADE" +
              ")",
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_student_note_audit_logs_centerId` ON `student_note_audit_logs` (`centerId`)",
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_student_note_audit_logs_noteId` ON `student_note_audit_logs` (`noteId`)",
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_student_note_audit_logs_centerId_studentId` ON `student_note_audit_logs` (`centerId`, `studentId`)",
          )
        }
      }

    val MIGRATION_12_13 =
      object : Migration(12, 13) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            "ALTER TABLE `student_notes` ADD COLUMN `visibleToStudent` INTEGER NOT NULL DEFAULT 0",
          )

          db.execSQL(
            "CREATE TABLE IF NOT EXISTS `coach_profiles` (" +
              "`coachId` TEXT NOT NULL, " +
              "`centerId` TEXT NOT NULL, " +
              "`joinDateIso` TEXT NOT NULL, " +
              "`bio` TEXT NOT NULL, " +
              "`qualifications` TEXT NOT NULL, " +
              "`certifications` TEXT NOT NULL, " +
              "`completedCourses` TEXT NOT NULL, " +
              "`experience` TEXT NOT NULL, " +
              "`achievements` TEXT NOT NULL, " +
              "`skills` TEXT NOT NULL, " +
              "`adminNotes` TEXT NOT NULL, " +
              "`allowCoachViewFinance` INTEGER NOT NULL DEFAULT 1, " +
              "`updatedBy` TEXT NOT NULL, " +
              "`updatedAtEpochMs` INTEGER NOT NULL, " +
              "PRIMARY KEY(`coachId`), " +
              "FOREIGN KEY(`centerId`) REFERENCES `academies`(`centerId`) ON UPDATE NO ACTION ON DELETE CASCADE, " +
              "FOREIGN KEY(`coachId`) REFERENCES `coaches`(`coachId`) ON UPDATE NO ACTION ON DELETE CASCADE" +
              ")",
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_coach_profiles_centerId` ON `coach_profiles` (`centerId`)",
          )

          db.execSQL(
            "CREATE TABLE IF NOT EXISTS `coach_documents` (" +
              "`documentId` TEXT NOT NULL, " +
              "`centerId` TEXT NOT NULL, " +
              "`coachId` TEXT NOT NULL, " +
              "`title` TEXT NOT NULL, " +
              "`docType` TEXT NOT NULL, " +
              "`relativePath` TEXT NOT NULL, " +
              "`mimeType` TEXT NOT NULL, " +
              "`issueDateIso` TEXT NOT NULL, " +
              "`notes` TEXT NOT NULL, " +
              "`uploadedByUserId` TEXT NOT NULL, " +
              "`createdAtEpochMs` INTEGER NOT NULL, " +
              "PRIMARY KEY(`documentId`), " +
              "FOREIGN KEY(`centerId`) REFERENCES `academies`(`centerId`) ON UPDATE NO ACTION ON DELETE CASCADE, " +
              "FOREIGN KEY(`coachId`) REFERENCES `coaches`(`coachId`) ON UPDATE NO ACTION ON DELETE CASCADE" +
              ")",
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_coach_documents_centerId` ON `coach_documents` (`centerId`)",
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_coach_documents_coachId` ON `coach_documents` (`coachId`)",
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_coach_documents_centerId_coachId` ON `coach_documents` (`centerId`, `coachId`)",
          )

          db.execSQL(
            "CREATE TABLE IF NOT EXISTS `coach_evaluations` (" +
              "`evaluationId` TEXT NOT NULL, " +
              "`centerId` TEXT NOT NULL, " +
              "`coachId` TEXT NOT NULL, " +
              "`evaluatorUserId` TEXT NOT NULL, " +
              "`evaluatorName` TEXT NOT NULL, " +
              "`rating` INTEGER NOT NULL, " +
              "`summary` TEXT NOT NULL, " +
              "`strengths` TEXT NOT NULL, " +
              "`improvements` TEXT NOT NULL, " +
              "`evaluationDateIso` TEXT NOT NULL, " +
              "`createdAtEpochMs` INTEGER NOT NULL, " +
              "PRIMARY KEY(`evaluationId`), " +
              "FOREIGN KEY(`centerId`) REFERENCES `academies`(`centerId`) ON UPDATE NO ACTION ON DELETE CASCADE, " +
              "FOREIGN KEY(`coachId`) REFERENCES `coaches`(`coachId`) ON UPDATE NO ACTION ON DELETE CASCADE" +
              ")",
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_coach_evaluations_centerId` ON `coach_evaluations` (`centerId`)",
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_coach_evaluations_coachId` ON `coach_evaluations` (`coachId`)",
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_coach_evaluations_centerId_coachId` ON `coach_evaluations` (`centerId`, `coachId`)",
          )

          db.execSQL(
            "CREATE TABLE IF NOT EXISTS `coach_profile_audit_logs` (" +
              "`auditId` TEXT NOT NULL, " +
              "`centerId` TEXT NOT NULL, " +
              "`coachId` TEXT NOT NULL, " +
              "`actionType` TEXT NOT NULL, " +
              "`sectionName` TEXT NOT NULL, " +
              "`oldValue` TEXT NOT NULL, " +
              "`newValue` TEXT NOT NULL, " +
              "`reason` TEXT NOT NULL, " +
              "`performedByUserId` TEXT NOT NULL, " +
              "`performedByName` TEXT NOT NULL, " +
              "`performedByRole` TEXT NOT NULL, " +
              "`createdAtEpochMs` INTEGER NOT NULL, " +
              "PRIMARY KEY(`auditId`), " +
              "FOREIGN KEY(`centerId`) REFERENCES `academies`(`centerId`) ON UPDATE NO ACTION ON DELETE CASCADE, " +
              "FOREIGN KEY(`coachId`) REFERENCES `coaches`(`coachId`) ON UPDATE NO ACTION ON DELETE CASCADE" +
              ")",
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_coach_profile_audit_logs_centerId` ON `coach_profile_audit_logs` (`centerId`)",
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_coach_profile_audit_logs_coachId` ON `coach_profile_audit_logs` (`coachId`)",
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_coach_profile_audit_logs_centerId_coachId` ON `coach_profile_audit_logs` (`centerId`, `coachId`)",
          )

          db.execSQL(
            "CREATE TABLE IF NOT EXISTS `student_edit_requests` (" +
              "`requestId` TEXT NOT NULL, " +
              "`centerId` TEXT NOT NULL, " +
              "`studentId` TEXT NOT NULL, " +
              "`submittedByUserId` TEXT NOT NULL, " +
              "`requestedPhone` TEXT NOT NULL, " +
              "`requestedSecondaryPhone` TEXT NOT NULL, " +
              "`requestedEmail` TEXT NOT NULL, " +
              "`requestedCountry` TEXT NOT NULL, " +
              "`requestedCity` TEXT NOT NULL, " +
              "`requestedDistrict` TEXT NOT NULL, " +
              "`requestedStreetAddress` TEXT NOT NULL, " +
              "`requestedEmergencyName` TEXT NOT NULL, " +
              "`requestedEmergencyPhone` TEXT NOT NULL, " +
              "`requestedNotes` TEXT NOT NULL, " +
              "`status` TEXT NOT NULL, " +
              "`reviewNote` TEXT NOT NULL, " +
              "`reviewedByUserId` TEXT, " +
              "`reviewedByName` TEXT, " +
              "`submittedAtEpochMs` INTEGER NOT NULL, " +
              "`reviewedAtEpochMs` INTEGER, " +
              "PRIMARY KEY(`requestId`), " +
              "FOREIGN KEY(`centerId`) REFERENCES `academies`(`centerId`) ON UPDATE NO ACTION ON DELETE CASCADE, " +
              "FOREIGN KEY(`studentId`) REFERENCES `students`(`studentId`) ON UPDATE NO ACTION ON DELETE CASCADE" +
              ")",
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_student_edit_requests_centerId` ON `student_edit_requests` (`centerId`)",
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_student_edit_requests_studentId` ON `student_edit_requests` (`studentId`)",
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_student_edit_requests_centerId_studentId` ON `student_edit_requests` (`centerId`, `studentId`)",
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_student_edit_requests_centerId_status` ON `student_edit_requests` (`centerId`, `status`)",
          )
        }
      }

    @Volatile private var INSTANCE: AcademyDatabase? = null

    fun getInstance(context: Context): AcademyDatabase =
      INSTANCE
        ?: synchronized(this) {
          INSTANCE
            ?: Room.databaseBuilder(
                context.applicationContext,
                AcademyDatabase::class.java,
                "akademim_academy.db",
              )
              .addMigrations(
                MIGRATION_1_2,
                MIGRATION_2_3,
                MIGRATION_3_4,
                MIGRATION_4_5,
                MIGRATION_5_6,
                MIGRATION_6_7,
                MIGRATION_7_8,
                MIGRATION_8_9,
                MIGRATION_9_10,
                MIGRATION_10_11,
                MIGRATION_11_12,
                MIGRATION_12_13,
              )
              .build()
              .also { INSTANCE = it }
        }
  }
}
