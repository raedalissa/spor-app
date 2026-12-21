package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import com.example.model.MessageRecipientType
import com.example.model.MessageStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface MessagingDao {
  @Query("SELECT * FROM message_recipients WHERE centerId = :centerId")
  fun observeRecipientsByCenter(centerId: String): Flow<List<MessageRecipientEntity>>

  @Query("SELECT * FROM message_audit_logs WHERE centerId = :centerId ORDER BY createdAtEpochMs DESC")
  fun observeAuditLogsByCenter(centerId: String): Flow<List<MessageAuditLogEntity>>

  @Query("SELECT * FROM academy_messages WHERE centerId = :centerId AND id = :messageId LIMIT 1")
  suspend fun getMessageById(centerId: String, messageId: String): AcademyMessageEntity?

  @Query(
    "SELECT * FROM message_recipients WHERE centerId = :centerId AND messageId = :messageId AND recipientType = :recipientType AND recipientId = :recipientId LIMIT 1",
  )
  suspend fun getRecipientRow(
    centerId: String,
    messageId: String,
    recipientType: MessageRecipientType,
    recipientId: String,
  ): MessageRecipientEntity?

  @Query("SELECT * FROM message_recipients WHERE centerId = :centerId AND messageId = :messageId")
  suspend fun getRecipientsForMessage(centerId: String, messageId: String): List<MessageRecipientEntity>

  @Query(
    "SELECT * FROM message_audit_logs WHERE centerId = :centerId AND messageId = :messageId ORDER BY createdAtEpochMs DESC",
  )
  suspend fun getAuditLogsForMessage(centerId: String, messageId: String): List<MessageAuditLogEntity>

  @Upsert suspend fun upsertRecipient(item: MessageRecipientEntity)

  @Upsert suspend fun upsertRecipients(items: List<MessageRecipientEntity>)

  @Query(
    "UPDATE message_recipients SET isRead = 1, readAtEpochMs = COALESCE(readAtEpochMs, :readAtEpochMs) " +
      "WHERE centerId = :centerId AND messageId = :messageId AND recipientType = :recipientType AND recipientId = :recipientId",
  )
  suspend fun markRecipientRead(
    centerId: String,
    messageId: String,
    recipientType: MessageRecipientType,
    recipientId: String,
    readAtEpochMs: Long,
  )

  @Query(
    "UPDATE academy_messages SET subjectAr = :subjectAr, subjectTr = :subjectTr, previewAr = :previewAr, previewTr = :previewTr, " +
      "status = :status, updatedAtEpochMs = :updatedAtEpochMs WHERE centerId = :centerId AND id = :messageId",
  )
  suspend fun updateMessageEdit(
    centerId: String,
    messageId: String,
    subjectAr: String,
    subjectTr: String,
    previewAr: String,
    previewTr: String,
    status: MessageStatus = MessageStatus.EDITED,
    updatedAtEpochMs: Long,
  )

  @Query(
    "UPDATE academy_messages SET status = :status, deletedAtEpochMs = :deletedAtEpochMs, updatedAtEpochMs = :updatedAtEpochMs " +
      "WHERE centerId = :centerId AND id = :messageId",
  )
  suspend fun softDeleteMessage(
    centerId: String,
    messageId: String,
    status: MessageStatus = MessageStatus.DELETED,
    deletedAtEpochMs: Long,
    updatedAtEpochMs: Long,
  )

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAuditLog(item: MessageAuditLogEntity)

  @Query("DELETE FROM message_recipients WHERE centerId = :centerId")
  suspend fun deleteRecipientsByCenter(centerId: String)

  @Query("DELETE FROM message_audit_logs WHERE centerId = :centerId")
  suspend fun deleteAuditLogsByCenter(centerId: String)

  // --- Direct Conversations & Messages ---

  @Query(
    "SELECT * FROM direct_conversations WHERE centerId = :centerId ORDER BY lastMessageEpochMs DESC, conversationId DESC",
  )
  fun observeDirectConversations(centerId: String): Flow<List<DirectConversationEntity>>

  @Query(
    "SELECT * FROM direct_conversations WHERE centerId = :centerId AND creatorRole = :creatorRole AND creatorEntityId = :creatorEntityId ORDER BY lastMessageEpochMs DESC, conversationId DESC",
  )
  fun observeDirectConversationsForCreator(
    centerId: String,
    creatorRole: com.example.model.UserRole,
    creatorEntityId: String,
  ): Flow<List<DirectConversationEntity>>

  @Query(
    "SELECT * FROM direct_conversations WHERE centerId = :centerId AND conversationId = :conversationId LIMIT 1",
  )
  suspend fun getConversationById(centerId: String, conversationId: String): DirectConversationEntity?

  @Query(
    "SELECT * FROM direct_conversations WHERE centerId = :centerId AND creatorRole = :creatorRole AND creatorEntityId = :creatorEntityId ORDER BY lastMessageEpochMs DESC, conversationId DESC LIMIT 1",
  )
  suspend fun findConversationForParticipant(
    centerId: String,
    creatorRole: com.example.model.UserRole,
    creatorEntityId: String,
  ): DirectConversationEntity?

  @Query(
    "SELECT * FROM direct_messages WHERE centerId = :centerId AND conversationId = :conversationId ORDER BY createdAtEpochMs ASC, messageId ASC",
  )
  fun observeDirectMessages(centerId: String, conversationId: String): Flow<List<DirectMessageEntity>>

  @Query(
    "SELECT * FROM direct_messages WHERE centerId = :centerId AND conversationId = :conversationId ORDER BY createdAtEpochMs ASC, messageId ASC",
  )
  suspend fun getDirectMessagesForConversation(centerId: String, conversationId: String): List<DirectMessageEntity>

  @Upsert
  suspend fun upsertConversation(item: DirectConversationEntity)

  @Upsert
  suspend fun upsertDirectMessage(item: DirectMessageEntity)

  @Query(
    "UPDATE direct_conversations SET status = :status, updatedAtEpochMs = :now, closedAtEpochMs = :closedAt, closedBy = :closedBy " +
      "WHERE centerId = :centerId AND conversationId = :conversationId",
  )
  suspend fun updateConversationStatus(
    centerId: String,
    conversationId: String,
    status: com.example.model.ConversationStatus,
    now: Long,
    closedAt: Long?,
    closedBy: String?,
  )

  @Query(
    "UPDATE direct_messages SET isRead = 1, readAtEpochMs = COALESCE(readAtEpochMs, :readAtEpochMs) " +
      "WHERE centerId = :centerId AND conversationId = :conversationId AND recipientRole = :recipientRole AND (:recipientEntityId IS NULL OR recipientEntityId = :recipientEntityId)",
  )
  suspend fun markDirectMessagesRead(
    centerId: String,
    conversationId: String,
    recipientRole: com.example.model.UserRole,
    recipientEntityId: String?,
    readAtEpochMs: Long,
  )

  @Query(
    "UPDATE direct_conversations SET unreadCountForManager = 0 WHERE centerId = :centerId AND conversationId = :conversationId",
  )
  suspend fun clearManagerUnreadCount(centerId: String, conversationId: String)

  @Query(
    "UPDATE direct_conversations SET unreadCountForParticipant = 0 WHERE centerId = :centerId AND conversationId = :conversationId",
  )
  suspend fun clearParticipantUnreadCount(centerId: String, conversationId: String)

  @Query(
    "SELECT * FROM direct_messages WHERE centerId = :centerId AND messageId = :messageId LIMIT 1",
  )
  suspend fun getDirectMessageById(centerId: String, messageId: String): DirectMessageEntity?

  @Query(
    "UPDATE direct_messages SET body = :newBody, isEdited = 1, editedAtEpochMs = :editedAtEpochMs, editedBy = :editedBy " +
      "WHERE centerId = :centerId AND conversationId = :conversationId AND messageId = :messageId",
  )
  suspend fun editDirectMessage(
    centerId: String,
    conversationId: String,
    messageId: String,
    newBody: String,
    editedAtEpochMs: Long,
    editedBy: String,
  )

  @Query(
    "UPDATE direct_messages SET body = '', isDeleted = 1, deletedAtEpochMs = :deletedAtEpochMs, deletedBy = :deletedBy, deletionReason = :deletionReason " +
      "WHERE centerId = :centerId AND conversationId = :conversationId AND messageId = :messageId",
  )
  suspend fun softDeleteDirectMessage(
    centerId: String,
    conversationId: String,
    messageId: String,
    deletedAtEpochMs: Long,
    deletedBy: String,
    deletionReason: String,
  )

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertDirectMessageAuditLog(item: DirectMessageAuditLogEntity)

  @Query(
    "SELECT * FROM direct_message_audit_logs WHERE centerId = :centerId AND messageId = :messageId ORDER BY createdAtEpochMs DESC",
  )
  suspend fun getDirectMessageAuditLogs(
    centerId: String,
    messageId: String,
  ): List<DirectMessageAuditLogEntity>

  @Upsert
  suspend fun upsertUserActivity(item: UserActivityEntity)

  @Query(
    "SELECT * FROM user_activity WHERE centerId = :centerId AND userRole = :userRole AND userId = :userId LIMIT 1",
  )
  suspend fun getUserActivity(
    centerId: String,
    userRole: com.example.model.UserRole,
    userId: String,
  ): UserActivityEntity?

  @Query("SELECT * FROM user_activity WHERE centerId = :centerId")
  fun observeUserActivityByCenter(centerId: String): Flow<List<UserActivityEntity>>

  @Query("DELETE FROM direct_conversations WHERE centerId = :centerId")
  suspend fun deleteConversationsByCenter(centerId: String)

  @Query("DELETE FROM direct_messages WHERE centerId = :centerId")
  suspend fun deleteDirectMessagesByCenter(centerId: String)

  @Query("DELETE FROM direct_message_audit_logs WHERE centerId = :centerId")
  suspend fun deleteDirectMessageAuditLogsByCenter(centerId: String)

  @Query("DELETE FROM user_activity WHERE centerId = :centerId")
  suspend fun deleteUserActivityByCenter(centerId: String)
}
