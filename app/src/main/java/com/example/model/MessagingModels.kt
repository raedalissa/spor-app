package com.example.model

enum class MessageTargetType {
  ALL_USERS,
  ALL_STUDENTS,
  ALL_COACHES,
  STUDENTS,
  COACHES,
  GROUP,
}

enum class MessageRecipientType {
  STUDENT,
  COACH,
}

enum class MessageStatus {
  ACTIVE,
  EDITED,
  DELETED,
}

enum class MessageAuditAction {
  CREATE,
  EDIT,
  DELETE,
}

enum class ConversationStatus {
  NEW,
  UNDER_REVIEW,
  REPLIED,
  CLOSED,
}

enum class MessageErrorCode {
  PERMISSION_DENIED,
  EMPTY_BODY,
  NO_RECIPIENTS,
  GROUP_NOT_FOUND,
  MESSAGE_NOT_FOUND,
  MESSAGE_DELETED,
  CONVERSATION_NOT_FOUND,
  CONVERSATION_CLOSED,
  UNAUTHORIZED_PARTICIPANT,
  INVALID_CONVERSATION_STATE,
  MESSAGE_ALREADY_DELETED,
}

class MessageException(
  val code: MessageErrorCode,
  message: String = code.name,
) : IllegalStateException(message)

data class MessageRecipientRecord(
  val recipientRecordId: String,
  val centerId: String,
  val messageId: String,
  val recipientType: MessageRecipientType,
  val recipientId: String,
  val recipientNameSnapshot: BilingualText,
  val isRead: Boolean = false,
  val readAtEpochMs: Long? = null,
)

data class MessageAuditLog(
  val auditId: String,
  val centerId: String,
  val messageId: String,
  val actionType: MessageAuditAction,
  val oldTitle: String? = null,
  val newTitle: String? = null,
  val oldBody: String? = null,
  val newBody: String? = null,
  val reason: String = "",
  val performedBy: String,
  val createdAtEpochMs: Long = System.currentTimeMillis(),
)

data class SendMessageRequest(
  val centerId: String,
  val senderUserId: String,
  val senderRole: UserRole = UserRole.MANAGER,
  val targetType: MessageTargetType,
  val selectedStudentIds: List<String> = emptyList(),
  val selectedCoachIds: List<String> = emptyList(),
  val groupId: String? = null,
  val includeGroupCoach: Boolean = true,
  val title: String = "",
  val body: String,
)

data class DirectMessage(
  val messageId: String,
  val conversationId: String,
  val centerId: String,
  val senderEntityId: String,
  val senderRole: UserRole,
  val senderName: BilingualText,
  val recipientEntityId: String,
  val recipientRole: UserRole,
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

enum class DirectMessageAuditAction {
  EDIT,
  SOFT_DELETE,
}

data class DirectMessageAuditLog(
  val auditId: String,
  val centerId: String,
  val conversationId: String,
  val messageId: String,
  val actionType: DirectMessageAuditAction,
  val oldBody: String? = null,
  val newBody: String? = null,
  val reason: String = "",
  val performedBy: String,
  val performerRole: UserRole,
  val createdAtEpochMs: Long = System.currentTimeMillis(),
)

data class UserActivityRecord(
  val centerId: String,
  val userId: String,
  val userRole: UserRole,
  val lastActivityEpochMs: Long,
) {
  fun isActiveRecently(nowEpochMs: Long = System.currentTimeMillis(), windowMs: Long = 5 * 60 * 1000L): Boolean =
    nowEpochMs - lastActivityEpochMs in 0..windowMs
}

data class DirectConversation(
  val conversationId: String,
  val centerId: String,
  val creatorEntityId: String,
  val creatorRole: UserRole,
  val creatorName: BilingualText,
  val subject: String,
  val status: ConversationStatus = ConversationStatus.NEW,
  val unreadCountForManager: Int = 0,
  val unreadCountForParticipant: Int = 0,
  val lastMessageSnippet: String = "",
  val lastMessageEpochMs: Long = 0L,
  val createdAtEpochMs: Long = 0L,
  val updatedAtEpochMs: Long = 0L,
  val closedAtEpochMs: Long? = null,
  val closedBy: String? = null,
  val messages: List<DirectMessage> = emptyList(),
) {
  val isClosed: Boolean get() = status == ConversationStatus.CLOSED
}

data class StartConversationRequest(
  val centerId: String,
  val senderEntityId: String,
  val senderRole: UserRole,
  val title: String? = null,
  val body: String,
)

data class SendConversationReplyRequest(
  val centerId: String,
  val conversationId: String,
  val senderEntityId: String,
  val senderRole: UserRole,
  val body: String,
)

data class EditDirectMessageRequest(
  val centerId: String,
  val conversationId: String,
  val messageId: String,
  val actorEntityId: String,
  val actorRole: UserRole,
  val newBody: String,
)

data class DeleteDirectMessageRequest(
  val centerId: String,
  val conversationId: String,
  val messageId: String,
  val actorEntityId: String,
  val actorRole: UserRole,
  val reason: String = "",
)
