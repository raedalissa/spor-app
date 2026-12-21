package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.AcademyDatabase
import com.example.data.local.AcademyMessageEntity
import com.example.data.local.CommunityDao
import com.example.data.local.CoreAcademyDao
import com.example.data.local.MessageAuditLogEntity
import com.example.data.local.MessageRecipientEntity
import com.example.data.local.MessagingDao
import com.example.data.local.OperationsDao
import com.example.data.local.toDomain
import com.example.domain.RegistrationDateCalculator
import com.example.model.AcademyMessage
import com.example.model.CoachAccountStatus
import com.example.model.EnrollmentStatus
import com.example.model.MessageAuditAction
import com.example.model.MessageErrorCode
import com.example.model.MessageException
import com.example.model.MessageRecipientType
import com.example.model.MessageStatus
import com.example.model.MessageTargetType
import com.example.model.SendMessageRequest
import com.example.data.local.DirectConversationEntity
import com.example.data.local.DirectMessageAuditLogEntity
import com.example.data.local.DirectMessageEntity
import com.example.data.local.SectionNotificationEntity
import com.example.data.local.UserActivityEntity
import com.example.model.BilingualText
import com.example.model.ConversationStatus
import com.example.model.DeleteDirectMessageRequest
import com.example.model.DirectConversation
import com.example.model.DirectMessage
import com.example.model.DirectMessageAuditAction
import com.example.model.DirectMessageAuditLog
import com.example.model.EditDirectMessageRequest
import com.example.model.NotificationSection
import com.example.model.SendConversationReplyRequest
import com.example.model.StartConversationRequest
import com.example.model.UserActivityRecord
import com.example.model.UserRole
import com.example.model.generateOpaqueId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal class MessagingOperations(
  private val database: AcademyDatabase,
  private val coreDao: CoreAcademyDao,
  private val opsDao: OperationsDao,
  private val commDao: CommunityDao,
  private val messagingDao: MessagingDao,
) {
  private data class ResolvedRecipient(
    val type: MessageRecipientType,
    val id: String,
    val nameAr: String,
    val nameTr: String,
  )

  suspend fun sendStructuredMessage(
    request: SendMessageRequest,
    actorDisplayNameAr: String = "إدارة الأكاديمية",
    actorDisplayNameTr: String = "Akademi Yönetimi",
    canSendMessages: Boolean = true,
  ): Result<AcademyMessage> =
    runCatching {
      if (!canSendMessages) {
        throw MessageException(MessageErrorCode.PERMISSION_DENIED)
      }
      val trimmedBody = request.body.trim()
      if (trimmedBody.isEmpty()) {
        throw MessageException(MessageErrorCode.EMPTY_BODY)
      }
      val trimmedTitle = request.title.trim()
      val centerId = request.centerId
      val now = System.currentTimeMillis()
      val timeIso = RegistrationDateCalculator.epochMsToIso(now)

      database.withTransaction {
        val messageId = generateOpaqueId("msg")
        val allCoaches = coreDao.getCoaches(centerId)
        val activeCoaches = allCoaches.filter { it.status == CoachAccountStatus.ACTIVE }
        val allGroups = coreDao.getCourses(centerId)
        val targetedGroup =
          request.groupId?.takeIf { it.isNotBlank() }?.let { gid ->
            coreDao.getTrainingGroup(centerId, gid)
              ?: throw MessageException(MessageErrorCode.GROUP_NOT_FOUND)
          }

        // Resolve students inside DB using exact IDs & active status
        val resolved = LinkedHashMap<Pair<MessageRecipientType, String>, ResolvedRecipient>()

        suspend fun addStudentIfValid(studentId: String) {
          val s = coreDao.getStudent(centerId, studentId) ?: return
          if (!s.isActive) return
          resolved.putIfAbsent(
            MessageRecipientType.STUDENT to s.studentId,
            ResolvedRecipient(
              type = MessageRecipientType.STUDENT,
              id = s.studentId,
              nameAr = s.nameAr,
              nameTr = s.nameTr,
            ),
          )
        }

        fun addCoachIfValid(coachId: String) {
          val c = activeCoaches.firstOrNull { it.coachId == coachId } ?: return
          resolved.putIfAbsent(
            MessageRecipientType.COACH to c.coachId,
            ResolvedRecipient(
              type = MessageRecipientType.COACH,
              id = c.coachId,
              nameAr = c.nameAr,
              nameTr = c.nameTr,
            ),
          )
        }

        val resolvedRoleLabelAr: String
        val resolvedRoleLabelTr: String
        var resolvedCourseId: String? = null

        when (request.targetType) {
          MessageTargetType.ALL_USERS -> {
            // Active students + active coaches in this centerId only; Manager excluded.
            resolvedRoleLabelAr = "جميع المستخدمين (الطلاب والمدربين)"
            resolvedRoleLabelTr = "Tüm Kullanıcılar (Öğrenciler ve Antrenörler)"
            coreDao.getActiveStudents(centerId).forEach { s ->
              resolved.putIfAbsent(
                MessageRecipientType.STUDENT to s.studentId,
                ResolvedRecipient(MessageRecipientType.STUDENT, s.studentId, s.nameAr, s.nameTr),
              )
            }
            activeCoaches.forEach { addCoachIfValid(it.coachId) }
          }

          MessageTargetType.ALL_STUDENTS -> {
            resolvedRoleLabelAr = "جميع الطلاب النشطين"
            resolvedRoleLabelTr = "Tüm Aktif Öğrenciler"
            coreDao.getActiveStudents(centerId).forEach { s ->
              resolved.putIfAbsent(
                MessageRecipientType.STUDENT to s.studentId,
                ResolvedRecipient(MessageRecipientType.STUDENT, s.studentId, s.nameAr, s.nameTr),
              )
            }
          }

          MessageTargetType.ALL_COACHES -> {
            resolvedRoleLabelAr = "جميع المدربين"
            resolvedRoleLabelTr = "Tüm Antrenörler"
            activeCoaches.forEach { addCoachIfValid(it.coachId) }
          }

          MessageTargetType.STUDENTS -> {
            request.selectedStudentIds.distinct().forEach { addStudentIfValid(it) }
            val namesAr = resolved.values.take(3).joinToString("، ") { it.nameAr }
            val namesTr = resolved.values.take(3).joinToString(", ") { it.nameTr }
            val suffix = if (resolved.size > 3) " (+${resolved.size - 3})" else ""
            resolvedRoleLabelAr = "طلاب محددون: $namesAr$suffix"
            resolvedRoleLabelTr = "Seçili Öğrenciler: $namesTr$suffix"
          }

          MessageTargetType.COACHES -> {
            request.selectedCoachIds.distinct().forEach { addCoachIfValid(it) }
            val namesAr = resolved.values.take(3).joinToString("، ") { it.nameAr }
            val namesTr = resolved.values.take(3).joinToString(", ") { it.nameTr }
            val suffix = if (resolved.size > 3) " (+${resolved.size - 3})" else ""
            resolvedRoleLabelAr = "مدربون محددون: $namesAr$suffix"
            resolvedRoleLabelTr = "Seçili Antrenörler: $namesTr$suffix"
          }

          MessageTargetType.GROUP -> {
            val grp = targetedGroup ?: throw MessageException(MessageErrorCode.GROUP_NOT_FOUND)
            resolvedCourseId = grp.courseId
            val course = allGroups.firstOrNull { it.courseId == grp.courseId }
            val enrollmentsInGroup =
              opsDao
                .getEnrollmentsForGroup(centerId, grp.groupId)
                .filter { it.status == EnrollmentStatus.ACTIVE }
            enrollmentsInGroup.forEach { enr -> addStudentIfValid(enr.studentId) }
            if (request.includeGroupCoach) {
              val coachId = grp.coachId.ifBlank { course?.coachId.orEmpty() }
              if (coachId.isNotBlank()) addCoachIfValid(coachId)
            }
            // Optional any additionally checked students deduplicated cleanly
            request.selectedStudentIds.distinct().forEach { addStudentIfValid(it) }
            resolvedRoleLabelAr =
              listOfNotNull(course?.titleAr, grp.nameAr).filter { it.isNotBlank() }.joinToString(" • ")
            resolvedRoleLabelTr =
              listOfNotNull(course?.titleTr, grp.nameTr).filter { it.isNotBlank() }.joinToString(" • ")
          }
        }

        if (resolved.isEmpty()) {
          throw MessageException(MessageErrorCode.NO_RECIPIENTS)
        }

        val defaultSubjectAr =
          trimmedTitle.ifBlank {
            when (request.targetType) {
              MessageTargetType.ALL_USERS,
              MessageTargetType.ALL_STUDENTS,
              MessageTargetType.ALL_COACHES -> "إعلان عام"
              MessageTargetType.GROUP -> resolvedRoleLabelAr
              else -> "رسالة من الإدارة"
            }
          }
        val defaultSubjectTr =
          trimmedTitle.ifBlank {
            when (request.targetType) {
              MessageTargetType.ALL_USERS,
              MessageTargetType.ALL_STUDENTS,
              MessageTargetType.ALL_COACHES -> "Genel Duyuru"
              MessageTargetType.GROUP -> resolvedRoleLabelTr
              else -> "Yönetim Mesajı"
            }
          }

        val entity =
          AcademyMessageEntity(
            id = messageId,
            centerId = centerId,
            senderAr = actorDisplayNameAr,
            senderTr = actorDisplayNameTr,
            roleLabelAr = resolvedRoleLabelAr,
            roleLabelTr = resolvedRoleLabelTr,
            subjectAr = defaultSubjectAr,
            subjectTr = defaultSubjectTr,
            previewAr = trimmedBody,
            previewTr = trimmedBody,
            timeLabelAr = timeIso,
            timeLabelTr = timeIso,
            isAnnouncement =
              request.targetType == MessageTargetType.ALL_USERS ||
                request.targetType == MessageTargetType.ALL_STUDENTS ||
                request.targetType == MessageTargetType.ALL_COACHES,
            unread = false,
            createdAtEpochMs = now,
            senderUserId = request.senderUserId,
            senderRole = request.senderRole,
            targetType = request.targetType,
            groupId = targetedGroup?.groupId,
            courseId = resolvedCourseId,
            recipientCount = resolved.size,
            status = MessageStatus.ACTIVE,
            updatedAtEpochMs = null,
            deletedAtEpochMs = null,
          )
        val recipientEntities =
          resolved.values.map { r ->
            MessageRecipientEntity(
              recipientRecordId = generateOpaqueId("mrec"),
              centerId = centerId,
              messageId = messageId,
              recipientType = r.type,
              recipientId = r.id,
              recipientNameSnapshotAr = r.nameAr,
              recipientNameSnapshotTr = r.nameTr,
              isRead = false,
              readAtEpochMs = null,
            )
          }
        val audit =
          MessageAuditLogEntity(
            auditId = generateOpaqueId("maud"),
            centerId = centerId,
            messageId = messageId,
            actionType = MessageAuditAction.CREATE,
            oldTitle = null,
            newTitle = defaultSubjectAr,
            oldBody = null,
            newBody = trimmedBody,
            reason = "",
            performedBy = request.senderUserId.ifBlank { "manager" },
            createdAtEpochMs = now,
          )
        commDao.insertMessage(entity)
        messagingDao.upsertRecipients(recipientEntities)
        messagingDao.insertAuditLog(audit)

        entity.toDomain().copy(
          recipients = recipientEntities.map { it.toDomain() },
          auditLogs = listOf(audit.toDomain()),
          readCount = 0,
        )
      }
    }

  suspend fun editMessage(
    centerId: String,
    messageId: String,
    newTitle: String,
    newBody: String,
    reason: String = "",
    performedBy: String = "manager",
    canSendMessages: Boolean = true,
  ): Result<AcademyMessage> =
    runCatching {
      if (!canSendMessages) throw MessageException(MessageErrorCode.PERMISSION_DENIED)
      val trimmedBody = newBody.trim()
      if (trimmedBody.isEmpty()) throw MessageException(MessageErrorCode.EMPTY_BODY)
      val trimmedTitle = newTitle.trim()

      database.withTransaction {
        val existing =
          messagingDao.getMessageById(centerId, messageId)
            ?: throw MessageException(MessageErrorCode.MESSAGE_NOT_FOUND)
        if (existing.status == MessageStatus.DELETED) {
          throw MessageException(MessageErrorCode.MESSAGE_DELETED)
        }
        val now = System.currentTimeMillis()
        val finalSubjectAr = trimmedTitle.ifBlank { existing.subjectAr }
        val finalSubjectTr = trimmedTitle.ifBlank { existing.subjectTr }

        messagingDao.updateMessageEdit(
          centerId = centerId,
          messageId = messageId,
          subjectAr = finalSubjectAr,
          subjectTr = finalSubjectTr,
          previewAr = trimmedBody,
          previewTr = trimmedBody,
          status = MessageStatus.EDITED,
          updatedAtEpochMs = now,
        )
        val audit =
          MessageAuditLogEntity(
            auditId = generateOpaqueId("maud"),
            centerId = centerId,
            messageId = messageId,
            actionType = MessageAuditAction.EDIT,
            oldTitle = existing.subjectAr,
            newTitle = finalSubjectAr,
            oldBody = existing.previewAr,
            newBody = trimmedBody,
            reason = reason.trim(),
            performedBy = performedBy,
            createdAtEpochMs = now,
          )
        messagingDao.insertAuditLog(audit)

        val updated =
          messagingDao.getMessageById(centerId, messageId)
            ?: throw MessageException(MessageErrorCode.MESSAGE_NOT_FOUND)
        val recs = messagingDao.getRecipientsForMessage(centerId, messageId).map { it.toDomain() }
        val logs = messagingDao.getAuditLogsForMessage(centerId, messageId).map { it.toDomain() }
        updated.toDomain().copy(
          recipients = recs,
          auditLogs = logs,
          readCount = recs.count { it.isRead },
        )
      }
    }

  suspend fun deleteMessage(
    centerId: String,
    messageId: String,
    reason: String = "",
    performedBy: String = "manager",
    canSendMessages: Boolean = true,
  ): Result<Unit> =
    runCatching {
      if (!canSendMessages) throw MessageException(MessageErrorCode.PERMISSION_DENIED)
      database.withTransaction {
        val existing =
          messagingDao.getMessageById(centerId, messageId)
            ?: throw MessageException(MessageErrorCode.MESSAGE_NOT_FOUND)
        if (existing.status == MessageStatus.DELETED) {
          throw MessageException(MessageErrorCode.MESSAGE_DELETED)
        }
        val now = System.currentTimeMillis()
        messagingDao.softDeleteMessage(
          centerId = centerId,
          messageId = messageId,
          status = MessageStatus.DELETED,
          deletedAtEpochMs = now,
          updatedAtEpochMs = now,
        )
        messagingDao.insertAuditLog(
          MessageAuditLogEntity(
            auditId = generateOpaqueId("maud"),
            centerId = centerId,
            messageId = messageId,
            actionType = MessageAuditAction.DELETE,
            oldTitle = existing.subjectAr,
            newTitle = null,
            oldBody = existing.previewAr,
            newBody = null,
            reason = reason.trim(),
            performedBy = performedBy,
            createdAtEpochMs = now,
          ),
        )
      }
    }

  suspend fun markMessageAsRead(
    centerId: String,
    messageId: String,
    recipientType: MessageRecipientType,
    recipientId: String,
    nowEpochMs: Long = System.currentTimeMillis(),
  ): Result<Boolean> =
    runCatching {
      if (recipientId.isBlank()) return@runCatching false
      database.withTransaction {
        val msg =
          messagingDao.getMessageById(centerId, messageId)
            ?: throw MessageException(MessageErrorCode.MESSAGE_NOT_FOUND)
        if (msg.status == MessageStatus.DELETED) {
          return@withTransaction false
        }
        val existingRow =
          messagingDao.getRecipientRow(centerId, messageId, recipientType, recipientId)
        if (existingRow != null) {
          if (!existingRow.isRead) {
            messagingDao.markRecipientRead(
              centerId = centerId,
              messageId = messageId,
              recipientType = recipientType,
              recipientId = recipientId,
              readAtEpochMs = nowEpochMs,
            )
            return@withTransaction true
          }
          return@withTransaction false
        }
        // Support idempotent per-user read tracking for legacy/global announcements with recipientCount == 0
        if (msg.isAnnouncement && msg.recipientCount == 0) {
          val (nameAr, nameTr) =
            when (recipientType) {
              MessageRecipientType.STUDENT -> {
                val s = coreDao.getStudent(centerId, recipientId)
                (s?.nameAr ?: recipientId) to (s?.nameTr ?: recipientId)
              }
              MessageRecipientType.COACH -> {
                val c = coreDao.getCoach(centerId, recipientId)
                (c?.nameAr ?: recipientId) to (c?.nameTr ?: recipientId)
              }
            }
          messagingDao.upsertRecipient(
            MessageRecipientEntity(
              recipientRecordId = generateOpaqueId("mrec"),
              centerId = centerId,
              messageId = messageId,
              recipientType = recipientType,
              recipientId = recipientId,
              recipientNameSnapshotAr = nameAr,
              recipientNameSnapshotTr = nameTr,
              isRead = true,
              readAtEpochMs = nowEpochMs,
            ),
          )
          return@withTransaction true
        }
        false
      }
    }

  // ==========================================
  // Direct Two-Way Messaging Operations
  // ==========================================

  private data class ReplyTargetInfo(
    val senderNameAr: String,
    val senderNameTr: String,
    val recipientEntityId: String,
    val recipientRole: UserRole,
    val newStatus: ConversationStatus,
  )

  fun observeDirectConversations(
    centerId: String,
    role: UserRole,
    entityId: String,
  ): Flow<List<DirectConversation>> {
    val flow =
      when (role) {
        UserRole.MANAGER -> messagingDao.observeDirectConversations(centerId)
        UserRole.STUDENT, UserRole.COACH ->
          messagingDao.observeDirectConversationsForCreator(centerId, role, entityId)
      }
    return flow.map { list -> list.map { it.toDomain() } }
  }

  fun observeDirectMessages(
    centerId: String,
    conversationId: String,
  ): Flow<List<DirectMessage>> =
    messagingDao.observeDirectMessages(centerId, conversationId).map { list ->
      list.map { it.toDomain() }
    }

  suspend fun getConversationWithMessages(
    centerId: String,
    conversationId: String,
    role: UserRole,
    entityId: String,
  ): Result<DirectConversation> =
    runCatching {
      val entity =
        messagingDao.getConversationById(centerId, conversationId)
          ?: throw MessageException(MessageErrorCode.CONVERSATION_NOT_FOUND)
      if (role != UserRole.MANAGER) {
        if (entity.creatorRole != role || entity.creatorEntityId != entityId) {
          throw MessageException(MessageErrorCode.UNAUTHORIZED_PARTICIPANT)
        }
      }
      val messages = messagingDao.getDirectMessagesForConversation(centerId, conversationId)
      entity.toDomain(messages = messages.map { it.toDomain() })
    }

  suspend fun startConversation(
    request: StartConversationRequest,
  ): Result<DirectConversation> =
    runCatching {
      val trimmedBody = request.body.trim()
      if (trimmedBody.isEmpty()) {
        throw MessageException(MessageErrorCode.EMPTY_BODY)
      }
      val centerId = request.centerId
      val senderRole = request.senderRole
      val senderEntityId = request.senderEntityId

      if (senderRole != UserRole.STUDENT && senderRole != UserRole.COACH) {
        throw MessageException(MessageErrorCode.PERMISSION_DENIED)
      }

      database.withTransaction {
        val (creatorNameAr, creatorNameTr) =
          when (senderRole) {
            UserRole.STUDENT -> {
              val s = coreDao.getStudent(centerId, senderEntityId)
                ?: throw MessageException(MessageErrorCode.UNAUTHORIZED_PARTICIPANT)
              if (!s.isActive) throw MessageException(MessageErrorCode.UNAUTHORIZED_PARTICIPANT)
              s.nameAr to s.nameTr
            }
            UserRole.COACH -> {
              val c = coreDao.getCoach(centerId, senderEntityId)
                ?: throw MessageException(MessageErrorCode.UNAUTHORIZED_PARTICIPANT)
              if (c.status != CoachAccountStatus.ACTIVE) {
                throw MessageException(MessageErrorCode.UNAUTHORIZED_PARTICIPANT)
              }
              c.nameAr to c.nameTr
            }
            else -> throw MessageException(MessageErrorCode.PERMISSION_DENIED)
          }

        val subject =
          request.title?.trim()?.takeIf { it.isNotEmpty() }
            ?: if (senderRole == UserRole.STUDENT) "استفسار طالب" else "طلب مدرب"

        val now = System.currentTimeMillis()
        val existingOpen =
          messagingDao
            .findConversationForParticipant(
              centerId = centerId,
              creatorRole = senderRole,
              creatorEntityId = senderEntityId,
            )
            ?.takeIf { it.status != ConversationStatus.CLOSED }

        val messageId = generateOpaqueId("msg")
        val conversationEntity: DirectConversationEntity
        if (existingOpen != null) {
          conversationEntity =
            existingOpen.copy(
              subject = existingOpen.subject.ifBlank { subject },
              status = ConversationStatus.NEW,
              unreadCountForManager = existingOpen.unreadCountForManager + 1,
              lastMessageSnippet = trimmedBody.take(120),
              lastMessageEpochMs = now,
              updatedAtEpochMs = now,
              closedAtEpochMs = null,
              closedBy = null,
            )
        } else {
          val conversationId = generateOpaqueId("cnv")
          conversationEntity =
            DirectConversationEntity(
              conversationId = conversationId,
              centerId = centerId,
              creatorEntityId = senderEntityId,
              creatorRole = senderRole,
              creatorNameAr = creatorNameAr,
              creatorNameTr = creatorNameTr,
              subject = subject,
              status = ConversationStatus.NEW,
              unreadCountForManager = 1,
              unreadCountForParticipant = 0,
              lastMessageSnippet = trimmedBody.take(120),
              lastMessageEpochMs = now,
              createdAtEpochMs = now,
              updatedAtEpochMs = now,
            )
        }

        val messageEntity =
          DirectMessageEntity(
            messageId = messageId,
            conversationId = conversationEntity.conversationId,
            centerId = centerId,
            senderEntityId = senderEntityId,
            senderRole = senderRole,
            senderNameAr = creatorNameAr,
            senderNameTr = creatorNameTr,
            recipientEntityId = "MANAGER",
            recipientRole = UserRole.MANAGER,
            body = trimmedBody,
            createdAtEpochMs = now,
            isRead = false,
            readAtEpochMs = null,
          )

        messagingDao.upsertConversation(conversationEntity)
        messagingDao.upsertDirectMessage(messageEntity)

        // Internal in-app notification for Manager
        database.courseEnrollmentDao().insertNotification(
          SectionNotificationEntity(
            notificationId = generateOpaqueId("notif"),
            centerId = centerId,
            section = NotificationSection.DIRECT_MESSAGES,
            recipientRole = UserRole.MANAGER,
            recipientEntityId = null,
            relatedRequestId = conversationEntity.conversationId,
            titleAr = "رسالة جديدة من $creatorNameAr",
            titleTr = "$creatorNameTr tarafından yeni mesaj",
            bodyAr = trimmedBody.take(100),
            bodyTr = trimmedBody.take(100),
            isRead = false,
            createdAtEpochMs = now,
          ),
        )

        val allMessages =
          messagingDao.getDirectMessagesForConversation(centerId, conversationEntity.conversationId)
        conversationEntity.toDomain(allMessages.map { it.toDomain() })
      }
    }

  suspend fun openOrCreateParticipantConversation(
    centerId: String,
    participantRole: UserRole,
    participantEntityId: String,
    actorRole: UserRole,
    actorUserId: String,
    canSendMessages: Boolean = true,
  ): Result<DirectConversation> =
    runCatching {
      if (actorRole != UserRole.MANAGER || !canSendMessages || actorUserId.isBlank()) {
        throw MessageException(MessageErrorCode.PERMISSION_DENIED)
      }
      val normalizedParticipantId = participantEntityId.trim()
      if (
        normalizedParticipantId.isBlank() ||
        (participantRole != UserRole.STUDENT && participantRole != UserRole.COACH)
      ) {
        throw MessageException(MessageErrorCode.UNAUTHORIZED_PARTICIPANT)
      }

      database.withTransaction {
        val (nameAr, nameTr) =
          when (participantRole) {
            UserRole.STUDENT -> {
              val student =
                coreDao.getStudent(centerId, normalizedParticipantId)
                  ?: throw MessageException(MessageErrorCode.UNAUTHORIZED_PARTICIPANT)
              student.nameAr to student.nameTr
            }
            UserRole.COACH -> {
              val coach =
                coreDao.getCoach(centerId, normalizedParticipantId)
                  ?: throw MessageException(MessageErrorCode.UNAUTHORIZED_PARTICIPANT)
              coach.nameAr to coach.nameTr
            }
            UserRole.MANAGER -> throw MessageException(MessageErrorCode.UNAUTHORIZED_PARTICIPANT)
          }

        val existing =
          messagingDao.findConversationForParticipant(
            centerId = centerId,
            creatorRole = participantRole,
            creatorEntityId = normalizedParticipantId,
          )

        if (existing != null) {
          val now = System.currentTimeMillis()
          if (existing.unreadCountForManager > 0) {
            messagingDao.clearManagerUnreadCount(centerId, existing.conversationId)
            messagingDao.markDirectMessagesRead(
              centerId = centerId,
              conversationId = existing.conversationId,
              recipientRole = UserRole.MANAGER,
              recipientEntityId = null,
              readAtEpochMs = now,
            )
          }
          val refreshed =
            messagingDao.getConversationById(centerId, existing.conversationId) ?: existing
          val messages =
            messagingDao.getDirectMessagesForConversation(centerId, existing.conversationId)
          refreshed.toDomain(messages = messages.map { it.toDomain() })
        } else {
          val now = System.currentTimeMillis()
          val conversationId = generateOpaqueId("cnv")
          val conversationEntity =
            DirectConversationEntity(
              conversationId = conversationId,
              centerId = centerId,
              creatorEntityId = normalizedParticipantId,
              creatorRole = participantRole,
              creatorNameAr = nameAr,
              creatorNameTr = nameTr,
              subject = "",
              status = ConversationStatus.NEW,
              unreadCountForManager = 0,
              unreadCountForParticipant = 0,
              lastMessageSnippet = "",
              lastMessageEpochMs = now,
              createdAtEpochMs = now,
              updatedAtEpochMs = now,
            )
          messagingDao.upsertConversation(conversationEntity)
          conversationEntity.toDomain(messages = emptyList())
        }
      }
    }

  suspend fun sendConversationReply(
    request: SendConversationReplyRequest,
  ): Result<DirectMessage> =
    runCatching {
      val trimmedBody = request.body.trim()
      if (trimmedBody.isEmpty()) {
        throw MessageException(MessageErrorCode.EMPTY_BODY)
      }
      val centerId = request.centerId
      val senderRole = request.senderRole
      val senderEntityId = request.senderEntityId

      database.withTransaction {
        val conv =
          messagingDao.getConversationById(centerId, request.conversationId)
            ?: throw MessageException(MessageErrorCode.CONVERSATION_NOT_FOUND)

        if (conv.status == ConversationStatus.CLOSED) {
          throw MessageException(MessageErrorCode.CONVERSATION_CLOSED)
        }

        val info =
          when (senderRole) {
            UserRole.MANAGER -> {
              ReplyTargetInfo(
                senderNameAr = "إدارة الأكاديمية",
                senderNameTr = "Akademi Yönetimi",
                recipientEntityId = conv.creatorEntityId,
                recipientRole = conv.creatorRole,
                newStatus = ConversationStatus.REPLIED,
              )
            }
            UserRole.STUDENT, UserRole.COACH -> {
              if (conv.creatorRole != senderRole || conv.creatorEntityId != senderEntityId) {
                throw MessageException(MessageErrorCode.UNAUTHORIZED_PARTICIPANT)
              }
              ReplyTargetInfo(
                senderNameAr = conv.creatorNameAr,
                senderNameTr = conv.creatorNameTr,
                recipientEntityId = "MANAGER",
                recipientRole = UserRole.MANAGER,
                newStatus = ConversationStatus.NEW,
              )
            }
          }

        val now = System.currentTimeMillis()
        val messageId = generateOpaqueId("msg")

        val messageEntity =
          DirectMessageEntity(
            messageId = messageId,
            conversationId = conv.conversationId,
            centerId = centerId,
            senderEntityId = senderEntityId,
            senderRole = senderRole,
            senderNameAr = info.senderNameAr,
            senderNameTr = info.senderNameTr,
            recipientEntityId = info.recipientEntityId,
            recipientRole = info.recipientRole,
            body = trimmedBody,
            createdAtEpochMs = now,
            isRead = false,
            readAtEpochMs = null,
          )

        messagingDao.upsertDirectMessage(messageEntity)

        if (senderRole == UserRole.MANAGER) {
          messagingDao.markDirectMessagesRead(
            centerId = centerId,
            conversationId = conv.conversationId,
            recipientRole = UserRole.MANAGER,
            recipientEntityId = null,
            readAtEpochMs = now,
          )
        } else {
          messagingDao.markDirectMessagesRead(
            centerId = centerId,
            conversationId = conv.conversationId,
            recipientRole = senderRole,
            recipientEntityId = senderEntityId,
            readAtEpochMs = now,
          )
        }

        val updatedConv =
          conv.copy(
            status = info.newStatus,
            unreadCountForManager =
              if (senderRole == UserRole.MANAGER) 0
              else conv.unreadCountForManager + 1,
            unreadCountForParticipant =
              if (senderRole == UserRole.MANAGER) conv.unreadCountForParticipant + 1
              else 0,
            lastMessageSnippet = trimmedBody.take(120),
            lastMessageEpochMs = now,
            updatedAtEpochMs = now,
          )

        messagingDao.upsertConversation(updatedConv)

        // Internal in-app notification
        val notifTitleAr =
          if (senderRole == UserRole.MANAGER) "رد جديد من إدارة الأكاديمية"
          else "رد جديد من ${info.senderNameAr}"
        val notifTitleTr =
          if (senderRole == UserRole.MANAGER) "Akademi yönetiminden yeni yanıt"
          else "${info.senderNameTr} tarafından yeni yanıt"

        database.courseEnrollmentDao().insertNotification(
          SectionNotificationEntity(
            notificationId = generateOpaqueId("notif"),
            centerId = centerId,
            section = NotificationSection.DIRECT_MESSAGES,
            recipientRole = info.recipientRole,
            recipientEntityId =
              if (info.recipientRole == UserRole.MANAGER) null else info.recipientEntityId,
            relatedRequestId = conv.conversationId,
            titleAr = notifTitleAr,
            titleTr = notifTitleTr,
            bodyAr = trimmedBody.take(100),
            bodyTr = trimmedBody.take(100),
            isRead = false,
            createdAtEpochMs = now,
          ),
        )

        messageEntity.toDomain()
      }
    }

  suspend fun updateConversationStatus(
    centerId: String,
    conversationId: String,
    newStatus: ConversationStatus,
    actorRole: UserRole,
    actorId: String,
  ): Result<DirectConversation> =
    runCatching {
      if (actorRole != UserRole.MANAGER) {
        throw MessageException(MessageErrorCode.PERMISSION_DENIED)
      }
      database.withTransaction {
        messagingDao.getConversationById(centerId, conversationId)
          ?: throw MessageException(MessageErrorCode.CONVERSATION_NOT_FOUND)

        val now = System.currentTimeMillis()
        val closedAt = if (newStatus == ConversationStatus.CLOSED) now else null
        val closedBy = if (newStatus == ConversationStatus.CLOSED) actorId else null

        messagingDao.updateConversationStatus(
          centerId = centerId,
          conversationId = conversationId,
          status = newStatus,
          now = now,
          closedAt = closedAt,
          closedBy = closedBy,
        )

        val updated =
          messagingDao.getConversationById(centerId, conversationId)
            ?: throw MessageException(MessageErrorCode.CONVERSATION_NOT_FOUND)
        val messages = messagingDao.getDirectMessagesForConversation(centerId, conversationId)
        updated.toDomain(messages = messages.map { it.toDomain() })
      }
    }

  suspend fun markConversationAsRead(
    centerId: String,
    conversationId: String,
    readerRole: UserRole,
    readerEntityId: String,
  ): Result<Unit> =
    runCatching {
      database.withTransaction {
        val conv =
          messagingDao.getConversationById(centerId, conversationId)
            ?: throw MessageException(MessageErrorCode.CONVERSATION_NOT_FOUND)

        val now = System.currentTimeMillis()
        if (readerRole == UserRole.MANAGER) {
          messagingDao.clearManagerUnreadCount(centerId, conversationId)
          messagingDao.markDirectMessagesRead(
            centerId = centerId,
            conversationId = conversationId,
            recipientRole = UserRole.MANAGER,
            recipientEntityId = null,
            readAtEpochMs = now,
          )
        } else {
          if (conv.creatorRole != readerRole || conv.creatorEntityId != readerEntityId) {
            throw MessageException(MessageErrorCode.UNAUTHORIZED_PARTICIPANT)
          }
          messagingDao.clearParticipantUnreadCount(centerId, conversationId)
          messagingDao.markDirectMessagesRead(
            centerId = centerId,
            conversationId = conversationId,
            recipientRole = readerRole,
            recipientEntityId = readerEntityId,
            readAtEpochMs = now,
          )
        }
        messagingDao.upsertUserActivity(
          UserActivityEntity(
            centerId = centerId,
            userId = readerEntityId,
            userRole = readerRole,
            lastActivityEpochMs = now,
          ),
        )
      }
    }

  suspend fun editDirectMessage(
    request: EditDirectMessageRequest,
  ): Result<DirectMessage> =
    runCatching {
      val trimmedBody = request.newBody.trim()
      if (trimmedBody.isEmpty()) {
        throw MessageException(MessageErrorCode.EMPTY_BODY)
      }
      database.withTransaction {
        val conv =
          messagingDao.getConversationById(request.centerId, request.conversationId)
            ?: throw MessageException(MessageErrorCode.CONVERSATION_NOT_FOUND)
        if (conv.status == ConversationStatus.CLOSED) {
          throw MessageException(MessageErrorCode.CONVERSATION_CLOSED)
        }
        val existing =
          messagingDao.getDirectMessageById(request.centerId, request.messageId)
            ?: throw MessageException(MessageErrorCode.MESSAGE_NOT_FOUND)
        if (existing.conversationId != request.conversationId) {
          throw MessageException(MessageErrorCode.MESSAGE_NOT_FOUND)
        }
        if (existing.isDeleted) {
          throw MessageException(MessageErrorCode.MESSAGE_ALREADY_DELETED)
        }
        // Only the original sender may edit their own message
        if (existing.senderRole != request.actorRole || existing.senderEntityId != request.actorEntityId) {
          throw MessageException(MessageErrorCode.PERMISSION_DENIED)
        }

        val now = System.currentTimeMillis()
        messagingDao.editDirectMessage(
          centerId = request.centerId,
          conversationId = request.conversationId,
          messageId = request.messageId,
          newBody = trimmedBody,
          editedAtEpochMs = now,
          editedBy = request.actorEntityId,
        )
        messagingDao.insertDirectMessageAuditLog(
          DirectMessageAuditLogEntity(
            auditId = generateOpaqueId("dmaud"),
            centerId = request.centerId,
            conversationId = request.conversationId,
            messageId = request.messageId,
            actionType = DirectMessageAuditAction.EDIT,
            oldBody = existing.body,
            newBody = trimmedBody,
            reason = "",
            performedBy = request.actorEntityId,
            performerRole = request.actorRole,
            createdAtEpochMs = now,
          ),
        )

        // Refresh snippet only if edited message is the latest message
        val latest =
          messagingDao.getDirectMessagesForConversation(request.centerId, request.conversationId).lastOrNull()
        if (latest?.messageId == request.messageId) {
          messagingDao.upsertConversation(
            conv.copy(
              lastMessageSnippet = trimmedBody.take(120),
              updatedAtEpochMs = now,
            ),
          )
        }

        messagingDao.upsertUserActivity(
          UserActivityEntity(
            centerId = request.centerId,
            userId = request.actorEntityId,
            userRole = request.actorRole,
            lastActivityEpochMs = now,
          ),
        )

        val updated =
          messagingDao.getDirectMessageById(request.centerId, request.messageId)
            ?: throw MessageException(MessageErrorCode.MESSAGE_NOT_FOUND)
        updated.toDomain()
      }
    }

  suspend fun softDeleteDirectMessage(
    request: DeleteDirectMessageRequest,
  ): Result<DirectMessage> =
    runCatching {
      database.withTransaction {
        val conv =
          messagingDao.getConversationById(request.centerId, request.conversationId)
            ?: throw MessageException(MessageErrorCode.CONVERSATION_NOT_FOUND)
        val existing =
          messagingDao.getDirectMessageById(request.centerId, request.messageId)
            ?: throw MessageException(MessageErrorCode.MESSAGE_NOT_FOUND)
        if (existing.conversationId != request.conversationId) {
          throw MessageException(MessageErrorCode.MESSAGE_NOT_FOUND)
        }
        if (existing.isDeleted) {
          throw MessageException(MessageErrorCode.MESSAGE_ALREADY_DELETED)
        }

        val isManager = request.actorRole == UserRole.MANAGER
        val isOwner =
          existing.senderRole == request.actorRole && existing.senderEntityId == request.actorEntityId

        if (!isManager) {
          if (!isOwner) {
            throw MessageException(MessageErrorCode.PERMISSION_DENIED)
          }
          if (conv.status == ConversationStatus.CLOSED) {
            throw MessageException(MessageErrorCode.CONVERSATION_CLOSED)
          }
        }

        val now = System.currentTimeMillis()
        val reason = request.reason.trim()
        messagingDao.softDeleteDirectMessage(
          centerId = request.centerId,
          conversationId = request.conversationId,
          messageId = request.messageId,
          deletedAtEpochMs = now,
          deletedBy = request.actorEntityId,
          deletionReason = reason,
        )
        messagingDao.insertDirectMessageAuditLog(
          DirectMessageAuditLogEntity(
            auditId = generateOpaqueId("dmaud"),
            centerId = request.centerId,
            conversationId = request.conversationId,
            messageId = request.messageId,
            actionType = DirectMessageAuditAction.SOFT_DELETE,
            oldBody = existing.body,
            newBody = null,
            reason = reason,
            performedBy = request.actorEntityId,
            performerRole = request.actorRole,
            createdAtEpochMs = now,
          ),
        )

        val latestActive =
          messagingDao.getDirectMessagesForConversation(request.centerId, request.conversationId)
            .lastOrNull { !it.isDeleted }
        messagingDao.upsertConversation(
          conv.copy(
            lastMessageSnippet = latestActive?.body?.trim()?.take(120).orEmpty(),
            lastMessageEpochMs = latestActive?.createdAtEpochMs ?: conv.createdAtEpochMs,
            updatedAtEpochMs = now,
          ),
        )

        val updated =
          messagingDao.getDirectMessageById(request.centerId, request.messageId)
            ?: throw MessageException(MessageErrorCode.MESSAGE_NOT_FOUND)
        updated.toDomain()
      }
    }

  suspend fun getDirectMessageAuditLogs(
    centerId: String,
    messageId: String,
    actorRole: UserRole,
  ): Result<List<DirectMessageAuditLog>> =
    runCatching {
      if (actorRole != UserRole.MANAGER) {
        throw MessageException(MessageErrorCode.PERMISSION_DENIED)
      }
      messagingDao.getDirectMessageAuditLogs(centerId, messageId).map { it.toDomain() }
    }

  suspend fun recordUserActivity(
    centerId: String,
    userId: String,
    userRole: UserRole,
    timestampEpochMs: Long = System.currentTimeMillis(),
  ) {
    if (centerId.isBlank() || userId.isBlank()) return
    messagingDao.upsertUserActivity(
      UserActivityEntity(
        centerId = centerId,
        userId = userId,
        userRole = userRole,
        lastActivityEpochMs = timestampEpochMs,
      ),
    )
  }

  fun observeUserActivityByCenter(centerId: String): Flow<List<UserActivityRecord>> =
    messagingDao.observeUserActivityByCenter(centerId).map { list -> list.map { it.toDomain() } }
}
