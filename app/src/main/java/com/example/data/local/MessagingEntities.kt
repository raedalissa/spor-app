package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.model.MessageAuditAction
import com.example.model.MessageRecipientType

@Entity(
  tableName = "message_recipients",
  foreignKeys =
    [
      ForeignKey(
        entity = AcademyEntity::class,
        parentColumns = ["centerId"],
        childColumns = ["centerId"],
        onDelete = ForeignKey.CASCADE,
      ),
      ForeignKey(
        entity = AcademyMessageEntity::class,
        parentColumns = ["id"],
        childColumns = ["messageId"],
        onDelete = ForeignKey.CASCADE,
      ),
    ],
  indices =
    [
      Index(value = ["centerId"]),
      Index(value = ["messageId"]),
      Index(value = ["centerId", "recipientType", "recipientId"]),
      Index(
        value = ["centerId", "messageId", "recipientType", "recipientId"],
        unique = true,
      ),
    ],
)
data class MessageRecipientEntity(
  @PrimaryKey val recipientRecordId: String,
  val centerId: String,
  val messageId: String,
  val recipientType: MessageRecipientType,
  val recipientId: String,
  val recipientNameSnapshotAr: String,
  val recipientNameSnapshotTr: String,
  val isRead: Boolean = false,
  val readAtEpochMs: Long? = null,
)

@Entity(
  tableName = "message_audit_logs",
  foreignKeys =
    [
      ForeignKey(
        entity = AcademyEntity::class,
        parentColumns = ["centerId"],
        childColumns = ["centerId"],
        onDelete = ForeignKey.CASCADE,
      ),
      ForeignKey(
        entity = AcademyMessageEntity::class,
        parentColumns = ["id"],
        childColumns = ["messageId"],
        onDelete = ForeignKey.CASCADE,
      ),
    ],
  indices =
    [
      Index(value = ["centerId"]),
      Index(value = ["messageId"]),
    ],
)
data class MessageAuditLogEntity(
  @PrimaryKey val auditId: String,
  val centerId: String,
  val messageId: String,
  val actionType: MessageAuditAction,
  val oldTitle: String? = null,
  val newTitle: String? = null,
  val oldBody: String? = null,
  val newBody: String? = null,
  val reason: String = "",
  val performedBy: String,
  val createdAtEpochMs: Long,
)

@Entity(
  tableName = "direct_conversations",
  foreignKeys =
    [
      ForeignKey(
        entity = AcademyEntity::class,
        parentColumns = ["centerId"],
        childColumns = ["centerId"],
        onDelete = ForeignKey.CASCADE,
      ),
    ],
  indices =
    [
      Index(value = ["centerId"]),
      Index(value = ["centerId", "creatorRole", "creatorEntityId"]),
      Index(value = ["centerId", "status"]),
    ],
)
data class DirectConversationEntity(
  @PrimaryKey val conversationId: String,
  val centerId: String,
  val creatorEntityId: String,
  val creatorRole: com.example.model.UserRole,
  val creatorNameAr: String,
  val creatorNameTr: String,
  val subject: String,
  val status: com.example.model.ConversationStatus = com.example.model.ConversationStatus.NEW,
  val unreadCountForManager: Int = 0,
  val unreadCountForParticipant: Int = 0,
  val lastMessageSnippet: String = "",
  val lastMessageEpochMs: Long,
  val createdAtEpochMs: Long,
  val updatedAtEpochMs: Long,
  val closedAtEpochMs: Long? = null,
  val closedBy: String? = null,
)

@Entity(
  tableName = "direct_messages",
  foreignKeys =
    [
      ForeignKey(
        entity = AcademyEntity::class,
        parentColumns = ["centerId"],
        childColumns = ["centerId"],
        onDelete = ForeignKey.CASCADE,
      ),
      ForeignKey(
        entity = DirectConversationEntity::class,
        parentColumns = ["conversationId"],
        childColumns = ["conversationId"],
        onDelete = ForeignKey.CASCADE,
      ),
    ],
  indices =
    [
      Index(value = ["centerId"]),
      Index(value = ["conversationId"]),
      Index(value = ["centerId", "senderEntityId"]),
    ],
)
data class DirectMessageEntity(
  @PrimaryKey val messageId: String,
  val conversationId: String,
  val centerId: String,
  val senderEntityId: String,
  val senderRole: com.example.model.UserRole,
  val senderNameAr: String,
  val senderNameTr: String,
  val recipientEntityId: String,
  val recipientRole: com.example.model.UserRole,
  val body: String,
  val createdAtEpochMs: Long,
  val isRead: Boolean = false,
  val readAtEpochMs: Long? = null,
  val isEdited: Boolean = false,
  val editedAtEpochMs: Long? = null,
  val editedBy: String? = null,
  val isDeleted: Boolean = false,
  val deletedAtEpochMs: Long? = null,
  val deletedBy: String? = null,
  val deletionReason: String = "",
)

@Entity(
  tableName = "direct_message_audit_logs",
  foreignKeys =
    [
      ForeignKey(
        entity = AcademyEntity::class,
        parentColumns = ["centerId"],
        childColumns = ["centerId"],
        onDelete = ForeignKey.CASCADE,
      ),
      ForeignKey(
        entity = DirectConversationEntity::class,
        parentColumns = ["conversationId"],
        childColumns = ["conversationId"],
        onDelete = ForeignKey.CASCADE,
      ),
      ForeignKey(
        entity = DirectMessageEntity::class,
        parentColumns = ["messageId"],
        childColumns = ["messageId"],
        onDelete = ForeignKey.CASCADE,
      ),
    ],
  indices =
    [
      Index(value = ["centerId"]),
      Index(value = ["conversationId"]),
      Index(value = ["messageId"]),
    ],
)
data class DirectMessageAuditLogEntity(
  @PrimaryKey val auditId: String,
  val centerId: String,
  val conversationId: String,
  val messageId: String,
  val actionType: com.example.model.DirectMessageAuditAction,
  val oldBody: String? = null,
  val newBody: String? = null,
  val reason: String = "",
  val performedBy: String,
  val performerRole: com.example.model.UserRole,
  val createdAtEpochMs: Long,
)

@Entity(
  tableName = "user_activity",
  primaryKeys = ["centerId", "userId", "userRole"],
  foreignKeys =
    [
      ForeignKey(
        entity = AcademyEntity::class,
        parentColumns = ["centerId"],
        childColumns = ["centerId"],
        onDelete = ForeignKey.CASCADE,
      ),
    ],
  indices =
    [
      Index(value = ["centerId"]),
    ],
)
data class UserActivityEntity(
  val centerId: String,
  val userId: String,
  val userRole: com.example.model.UserRole,
  val lastActivityEpochMs: Long,
)
