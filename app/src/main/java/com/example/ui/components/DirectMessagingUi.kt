package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MarkChatRead
import androidx.compose.material.icons.rounded.MarkChatUnread
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sports
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.localization.AppStrings
import com.example.model.AppLanguage
import com.example.model.ContentOperationException
import com.example.model.ConversationStatus
import com.example.model.DirectConversation
import com.example.model.DirectMessage
import com.example.model.MessageException
import com.example.model.UserRole
import com.example.ui.viewmodel.AcademyUiState
import kotlinx.coroutines.launch

@Composable
fun ConversationStatusBadge(
  status: ConversationStatus,
  strings: AppStrings,
  modifier: Modifier = Modifier,
) {
  val (label, bg, fg) =
    when (status) {
      ConversationStatus.NEW ->
        Triple(
          strings.conversationStatusNew,
          MaterialTheme.colorScheme.primaryContainer,
          MaterialTheme.colorScheme.primary,
        )
      ConversationStatus.UNDER_REVIEW ->
        Triple(
          strings.conversationStatusUnderReview,
          MaterialTheme.colorScheme.tertiaryContainer,
          MaterialTheme.colorScheme.tertiary,
        )
      ConversationStatus.REPLIED ->
        Triple(
          strings.conversationStatusReplied,
          MaterialTheme.colorScheme.secondaryContainer,
          MaterialTheme.colorScheme.secondary,
        )
      ConversationStatus.CLOSED ->
        Triple(
          strings.conversationStatusClosed,
          MaterialTheme.colorScheme.surfaceVariant,
          MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

  Surface(
    shape = RoundedCornerShape(12.dp),
    color = bg,
    modifier = modifier.testTag("conversation_status_${status.name}"),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = fg,
      fontWeight = FontWeight.SemiBold,
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
    )
  }
}

@Composable
fun ConversationCard(
  conversation: DirectConversation,
  currentRole: UserRole,
  strings: AppStrings,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  language: AppLanguage = AppLanguage.AR,
  avatarUri: String? = null,
) {
  val unreadCount =
    if (currentRole == UserRole.MANAGER) conversation.unreadCountForManager
    else conversation.unreadCountForParticipant

  val isUnread = unreadCount > 0
  val isStudent = conversation.creatorRole == UserRole.STUDENT
  val roleIcon =
    when {
      currentRole != UserRole.MANAGER -> Icons.Rounded.AdminPanelSettings
      isStudent -> Icons.Rounded.Person
      else -> Icons.Rounded.Sports
    }

  Card(
    shape = MaterialTheme.shapes.medium,
    colors =
      CardDefaults.cardColors(
        containerColor =
          if (isUnread) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
          else MaterialTheme.colorScheme.surface,
      ),
    border =
      BorderStroke(
        width = if (isUnread) 1.5.dp else 1.dp,
        color =
          if (isUnread) MaterialTheme.colorScheme.primary
          else MaterialTheme.colorScheme.outlineVariant,
      ),
    modifier =
      modifier
        .fillMaxWidth()
        .clickable(onClick = onClick)
        .testTag("conversation_card_${conversation.conversationId}"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      verticalAlignment = Alignment.Top,
    ) {
      // User avatar (photo if available, default role avatar otherwise)
      Box(
        modifier =
          Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(
              if (isUnread) MaterialTheme.colorScheme.primaryContainer
              else MaterialTheme.colorScheme.surfaceVariant,
            ),
        contentAlignment = Alignment.Center,
      ) {
        if (!avatarUri.isNullOrBlank()) {
          AsyncImage(
            model = avatarUri,
            contentDescription = conversation.creatorName.get(language),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().clip(CircleShape),
          )
        } else {
          Icon(
            imageVector = roleIcon,
            contentDescription = null,
            tint =
              if (isUnread) MaterialTheme.colorScheme.primary
              else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp),
          )
        }
      }

      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text =
                if (currentRole == UserRole.MANAGER) conversation.creatorName.get(language)
                else conversation.subject.ifBlank { strings.contactManagementTitle },
              style = MaterialTheme.typography.titleMedium,
              fontWeight = if (isUnread) FontWeight.Bold else FontWeight.SemiBold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f, fill = false).testTag("conversation_title_${conversation.conversationId}"),
            )

            if (currentRole == UserRole.MANAGER) {
              val roleBadge =
                if (isStudent) strings.senderStudentBadge
                else strings.senderCoachBadge
              Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.testTag("creator_role_badge_${conversation.conversationId}"),
              ) {
                Text(
                  text = roleBadge,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
              }
            }
          }

          if (conversation.status == ConversationStatus.UNDER_REVIEW) {
            Spacer(modifier = Modifier.width(6.dp))
            ConversationStatusBadge(status = conversation.status, strings = strings)
          }
        }

        if (currentRole == UserRole.MANAGER && conversation.subject.isNotBlank()) {
          Text(
            text = conversation.subject,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        Text(
          text = conversation.lastMessageSnippet.ifBlank { "..." },
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.testTag("conversation_snippet_${conversation.conversationId}"),
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = formatMessageDateTime(conversation.lastMessageEpochMs, language),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
          )

          if (isUnread) {
            Surface(
              shape = CircleShape,
              color = MaterialTheme.colorScheme.error,
              modifier = Modifier.testTag("conversation_unread_badge_${conversation.conversationId}"),
            ) {
              Text(
                text = unreadCount.toString(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onError,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun DirectMessageBubble(
  message: DirectMessage,
  currentRole: UserRole,
  strings: AppStrings,
  modifier: Modifier = Modifier,
  language: AppLanguage = AppLanguage.AR,
  isConversationClosed: Boolean = false,
  onEditClick: (() -> Unit)? = null,
  onDeleteClick: (() -> Unit)? = null,
) {
  val isFromManager = message.senderRole == UserRole.MANAGER
  val isMe =
    when (currentRole) {
      UserRole.MANAGER -> isFromManager
      UserRole.STUDENT, UserRole.COACH -> !isFromManager
    }

  val alignment = if (isMe) Alignment.End else Alignment.Start
  val bubbleColor =
    if (message.isDeleted) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    else if (isMe) MaterialTheme.colorScheme.primaryContainer
    else MaterialTheme.colorScheme.surfaceVariant
  val textColor =
    if (message.isDeleted) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
    else if (isMe) MaterialTheme.colorScheme.onPrimaryContainer
    else MaterialTheme.colorScheme.onSurfaceVariant

  val canEdit = !message.isDeleted && !isConversationClosed && isMe && onEditClick != null
  val canDelete =
    !message.isDeleted &&
      onDeleteClick != null &&
      ((currentRole == UserRole.MANAGER) || (isMe && !isConversationClosed))

  Column(
    modifier = modifier.fillMaxWidth(),
    horizontalAlignment = alignment,
  ) {
    Surface(
      shape =
        RoundedCornerShape(
          topStart = 16.dp,
          topEnd = 16.dp,
          bottomStart = if (isMe) 16.dp else 4.dp,
          bottomEnd = if (isMe) 4.dp else 16.dp,
        ),
      color = bubbleColor,
      modifier = Modifier.fillMaxWidth(0.85f).testTag("direct_message_bubble_${message.messageId}"),
    ) {
      Column(
        modifier = Modifier.padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text =
              if (isFromManager) strings.senderManagerBadge
              else message.senderName.get(language),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = if (isMe) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
            modifier = Modifier.testTag("message_sender_${message.messageId}"),
          )

          Text(
            text = formatMessageDateTime(message.createdAtEpochMs, language),
            style = MaterialTheme.typography.labelSmall,
            color = textColor.copy(alpha = 0.7f),
          )
        }

        Text(
          text = if (message.isDeleted) strings.messageDeletedPlaceholder else message.body,
          style = MaterialTheme.typography.bodyMedium,
          fontStyle = if (message.isDeleted) FontStyle.Italic else FontStyle.Normal,
          color = textColor,
          modifier = Modifier.testTag("message_body_${message.messageId}"),
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
          ) {
            if (!message.isDeleted && message.isEdited) {
              Text(
                text = strings.messageEditedLabel,
                style = MaterialTheme.typography.labelSmall,
                color = textColor.copy(alpha = 0.7f),
                modifier = Modifier.padding(end = 6.dp).testTag("message_edited_badge_${message.messageId}"),
              )
            }
            if (canEdit) {
              IconButton(
                onClick = onEditClick!!,
                modifier = Modifier.size(32.dp).testTag("message_edit_btn_${message.messageId}"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Edit,
                  contentDescription = strings.editMessageAction,
                  tint = textColor.copy(alpha = 0.8f),
                  modifier = Modifier.size(16.dp),
                )
              }
            }
            if (canDelete) {
              IconButton(
                onClick = onDeleteClick!!,
                modifier = Modifier.size(32.dp).testTag("message_delete_btn_${message.messageId}"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.DeleteOutline,
                  contentDescription = strings.deleteMessageAction,
                  tint = MaterialTheme.colorScheme.error.copy(alpha = 0.85f),
                  modifier = Modifier.size(16.dp),
                )
              }
            }
          }

          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = if (message.isRead) Icons.Rounded.DoneAll else Icons.Rounded.Check,
              contentDescription = if (message.isRead) strings.readBadge else strings.unreadStatusBadge,
              tint = if (message.isRead) MaterialTheme.colorScheme.primary else textColor.copy(alpha = 0.65f),
              modifier = Modifier.size(14.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = if (message.isRead) strings.readBadge else strings.unreadStatusBadge,
              style = MaterialTheme.typography.labelSmall,
              color = if (message.isRead) MaterialTheme.colorScheme.primary else textColor.copy(alpha = 0.7f),
              modifier = Modifier.testTag("message_read_status_${message.messageId}"),
            )
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ConversationThreadDialog(
  conversation: DirectConversation,
  messages: List<DirectMessage>,
  state: AcademyUiState,
  strings: AppStrings,
  onDismiss: () -> Unit,
  onSendReply: suspend (String) -> Result<DirectMessage>,
  onUpdateStatus: (suspend (ConversationStatus) -> Result<DirectConversation>)? = null,
  onEditMessage: (suspend (messageId: String, newBody: String) -> Result<DirectMessage>)? = null,
  onDeleteMessage: (suspend (messageId: String, reason: String) -> Result<DirectMessage>)? = null,
  modifier: Modifier = Modifier,
  returnLabel: String? = null,
) {
  var replyText by remember { mutableStateOf("") }
  var isSubmitting by remember { mutableStateOf(false) }
  var isUpdatingStatus by remember { mutableStateOf(false) }
  var showCloseConfirm by remember { mutableStateOf(false) }
  var editingMessage by remember { mutableStateOf<DirectMessage?>(null) }
  var editDraftText by remember { mutableStateOf("") }
  var deletingMessage by remember { mutableStateOf<DirectMessage?>(null) }
  var errorMessage by remember { mutableStateOf<String?>(null) }
  val scope = rememberCoroutineScope()
  val listState = rememberLazyListState()

  val counterpartActivity =
    remember(state.userActivities, state.currentRole, state.activeCenterId, conversation.creatorEntityId, conversation.creatorRole) {
      val targetId = if (state.currentRole == UserRole.MANAGER) conversation.creatorEntityId else "MANAGER"
      val targetRole = if (state.currentRole == UserRole.MANAGER) conversation.creatorRole else UserRole.MANAGER
      state.userActivities.firstOrNull {
        it.centerId == state.activeCenterId && it.userId == targetId && it.userRole == targetRole
      }
    }

  BackHandler(onBack = onDismiss)

  LaunchedEffect(messages.size) {
    if (messages.isNotEmpty()) {
      listState.animateScrollToItem(messages.size - 1)
    }
  }

  SafeFullScreenModal(
    onDismissRequest = onDismiss,
    fillHeight = true,
    containerColor = MaterialTheme.colorScheme.background,
  ) {
    val safeInsets = rememberSafeScreenInsets()
    val bottomInsets =
      WindowInsets.navigationBars.union(WindowInsets.ime).union(
        safeInsets.only(WindowInsetsSides.Bottom),
      )

    Column(
      modifier =
        modifier
          .fillMaxSize()
          .background(MaterialTheme.colorScheme.background)
          .windowInsetsPadding(bottomInsets)
          .testTag("conversation_thread_dialog"),
    ) {
      // Header (fixed at top)
      Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier =
          Modifier.fillMaxWidth()
            .windowInsetsPadding(
              safeInsets.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
            ),
      ) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp)) {
              if (!returnLabel.isNullOrBlank()) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                  horizontalArrangement = Arrangement.Start,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  TextButton(
                    onClick = onDismiss,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("thread_close_btn"),
                  ) {
                    Icon(
                      imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                      contentDescription = returnLabel,
                      modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                      text = returnLabel,
                      style = MaterialTheme.typography.labelLarge,
                      fontWeight = FontWeight.SemiBold,
                    )
                  }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Spacer(modifier = Modifier.height(6.dp))
              }
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(
                  modifier = Modifier.weight(1f),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  if (returnLabel.isNullOrBlank()) {
                    IconButton(
                      onClick = onDismiss,
                      modifier = Modifier.minimumInteractiveComponentSize().testTag("thread_close_btn"),
                    ) {
                      Icon(imageVector = Icons.Rounded.Close, contentDescription = strings.closeLabel)
                    }
                  }
                  Column {
                    Text(
                      text =
                        if (state.currentRole == UserRole.MANAGER) conversation.creatorName.get(state.language)
                        else conversation.subject.ifBlank { strings.contactManagementTitle },
                      style = MaterialTheme.typography.titleMedium,
                      fontWeight = FontWeight.Bold,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                      modifier = Modifier.testTag("thread_title"),
                    )
                    if (state.currentRole == UserRole.MANAGER && conversation.subject.isNotBlank()) {
                      Text(
                        text = conversation.subject,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                      )
                    }
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                      val roleLabel =
                        if (state.currentRole == UserRole.MANAGER) {
                          if (conversation.creatorRole == UserRole.STUDENT) strings.senderStudentBadge
                          else strings.senderCoachBadge
                        } else {
                          strings.senderManagerBadge
                        }
                      Text(
                        text = roleLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                      if (counterpartActivity != null) {
                        val isActiveNow = counterpartActivity.isActiveRecently()
                        Text(
                          text = "•",
                          style = MaterialTheme.typography.labelSmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                          text =
                            if (isActiveNow) strings.activeOnThisDeviceLabel
                            else "${strings.lastActivityPrefix} ${formatMessageDateTime(counterpartActivity.lastActivityEpochMs, state.language)}",
                          style = MaterialTheme.typography.labelSmall,
                          color =
                            if (isActiveNow) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                          modifier = Modifier.testTag("thread_activity_status"),
                        )
                      }
                    }
                  }
                }

                ConversationStatusBadge(status = conversation.status, strings = strings)
              }

              if (state.currentRole == UserRole.MANAGER && onUpdateStatus != null) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                FlowRow(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  if (conversation.status != ConversationStatus.UNDER_REVIEW && !conversation.isClosed) {
                    OutlinedButton(
                      onClick = {
                        if (isUpdatingStatus) return@OutlinedButton
                        isUpdatingStatus = true
                        errorMessage = null
                        scope.launch {
                          onUpdateStatus(ConversationStatus.UNDER_REVIEW)
                            .onFailure { err ->
                              errorMessage =
                                (err as? MessageException)?.let { strings.messageErrorMessage(it.code) }
                                  ?: err.message
                            }
                          isUpdatingStatus = false
                        }
                      },
                      enabled = !isUpdatingStatus,
                      modifier = Modifier.testTag("status_under_review_btn"),
                    ) {
                      Text(strings.markUnderReviewAction)
                    }
                  }

                  if (!conversation.isClosed) {
                    Button(
                      onClick = { showCloseConfirm = true },
                      enabled = !isUpdatingStatus,
                      colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                      modifier = Modifier.testTag("close_conversation_btn"),
                    ) {
                      Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(modifier = Modifier.width(4.dp))
                      Text(strings.closeConversationAction)
                    }
                  } else {
                    Button(
                      onClick = {
                        if (isUpdatingStatus) return@Button
                        isUpdatingStatus = true
                        errorMessage = null
                        scope.launch {
                          onUpdateStatus(ConversationStatus.UNDER_REVIEW)
                            .onFailure { err ->
                              errorMessage =
                                (err as? MessageException)?.let { strings.messageErrorMessage(it.code) }
                                  ?: err.message
                            }
                          isUpdatingStatus = false
                        }
                      },
                      enabled = !isUpdatingStatus,
                      modifier = Modifier.testTag("reopen_conversation_btn"),
                    ) {
                      Icon(Icons.Rounded.LockOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(modifier = Modifier.width(4.dp))
                      Text(strings.reopenConversationAction)
                    }
                  }
                }
              }
        }
      }

      // Scrollable message thread / empty state (fills only remaining space)
      LazyColumn(
        state = listState,
        modifier =
          Modifier
            .weight(1f)
            .fillMaxWidth()
            .windowInsetsPadding(safeInsets.only(WindowInsetsSides.Horizontal))
            .padding(horizontal = 14.dp)
            .testTag("messages_thread_list"),
        contentPadding = PaddingValues(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (messages.isEmpty()) {
          item {
            Surface(
              shape = MaterialTheme.shapes.medium,
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
              modifier = Modifier.fillMaxWidth().testTag("empty_direct_thread_hint"),
            ) {
              Text(
                text = strings.emptyDirectThreadHint,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(16.dp),
              )
            }
          }
        } else {
          items(messages, key = { it.messageId }) { msg ->
            DirectMessageBubble(
              message = msg,
              currentRole = state.currentRole,
              strings = strings,
              language = state.language,
              isConversationClosed = conversation.isClosed,
              onEditClick =
                if (onEditMessage != null) {
                  {
                    editingMessage = msg
                    editDraftText = msg.body
                    errorMessage = null
                  }
                } else null,
              onDeleteClick =
                if (onDeleteMessage != null) {
                  {
                    deletingMessage = msg
                    errorMessage = null
                  }
                } else null,
            )
          }
        }
      }

      // Composer bar (fixed at bottom, always visible above navigation bar & keyboard)
      Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp,
        shadowElevation = 6.dp,
        modifier =
          Modifier.fillMaxWidth()
            .windowInsetsPadding(safeInsets.only(WindowInsetsSides.Horizontal)),
      ) {
        Column(modifier = Modifier.fillMaxWidth()) {
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
          Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp)) {
            if (errorMessage != null) {
              Text(
                text = errorMessage.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(bottom = 6.dp).testTag("thread_error_text"),
              )
            }

            if (conversation.isClosed) {
              Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth().testTag("conversation_closed_banner"),
              ) {
                Row(
                  modifier = Modifier.padding(12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                  )
                  Text(
                    text = strings.conversationClosedNotice,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                  )
                }
              }
            } else {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                OutlinedTextField(
                  value = replyText,
                  onValueChange = {
                    replyText = it
                    errorMessage = null
                  },
                  placeholder = { Text(strings.replyFieldPlaceholder) },
                  modifier = Modifier.weight(1f).testTag("reply_input_field"),
                  minLines = 1,
                  maxLines = 4,
                )

                val canSend = replyText.trim().isNotBlank() && !isSubmitting
                FilledIconButton(
                  onClick = {
                    val trimmed = replyText.trim()
                    if (trimmed.isBlank() || isSubmitting) return@FilledIconButton
                    isSubmitting = true
                    errorMessage = null
                    scope.launch {
                      onSendReply(trimmed)
                        .onSuccess {
                          replyText = ""
                          isSubmitting = false
                        }
                        .onFailure { err ->
                          isSubmitting = false
                          errorMessage =
                            (err as? MessageException)?.let { strings.messageErrorMessage(it.code) }
                              ?: err.message
                        }
                    }
                  },
                  enabled = canSend,
                  colors =
                    IconButtonDefaults.filledIconButtonColors(
                      containerColor = MaterialTheme.colorScheme.primary,
                      contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                  modifier = Modifier.size(48.dp).testTag("reply_send_btn"),
                ) {
                  if (isSubmitting) {
                    CircularProgressIndicator(
                      modifier = Modifier.size(20.dp),
                      strokeWidth = 2.dp,
                      color = MaterialTheme.colorScheme.onPrimary,
                    )
                  } else {
                    Icon(
                      imageVector = Icons.AutoMirrored.Rounded.Send,
                      contentDescription = strings.replyAction,
                    )
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  if (showCloseConfirm && onUpdateStatus != null) {
    AlertDialog(
      onDismissRequest = { showCloseConfirm = false },
      modifier = Modifier.testTag("close_conversation_confirm_dialog"),
      title = { Text(strings.closeConversationConfirmTitle) },
      text = { Text(strings.closeConversationConfirmMessage) },
      confirmButton = {
        Button(
          onClick = {
            showCloseConfirm = false
            isUpdatingStatus = true
            errorMessage = null
            scope.launch {
              onUpdateStatus(ConversationStatus.CLOSED)
                .onFailure { err ->
                  errorMessage =
                    (err as? MessageException)?.let { strings.messageErrorMessage(it.code) }
                      ?: err.message
                }
              isUpdatingStatus = false
            }
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
          modifier = Modifier.testTag("confirm_close_conversation_btn"),
        ) {
          Text(strings.closeConversationAction)
        }
      },
      dismissButton = {
        TextButton(
          onClick = { showCloseConfirm = false },
          modifier = Modifier.testTag("cancel_close_conversation_btn"),
        ) {
          Text(strings.cancelLabel)
        }
      },
    )
  }

  val targetEdit = editingMessage
  if (targetEdit != null && onEditMessage != null) {
    AlertDialog(
      onDismissRequest = { editingMessage = null },
      modifier = Modifier.testTag("edit_direct_message_dialog"),
      title = { Text(strings.editMessageAction) },
      text = {
        OutlinedTextField(
          value = editDraftText,
          onValueChange = { editDraftText = it },
          minLines = 2,
          maxLines = 6,
          modifier = Modifier.fillMaxWidth().testTag("edit_direct_message_input"),
        )
      },
      confirmButton = {
        Button(
          onClick = {
            if (editDraftText.isBlank()) return@Button
            val msgId = targetEdit.messageId
            val updated = editDraftText
            editingMessage = null
            scope.launch {
              onEditMessage(msgId, updated)
                .onFailure { err ->
                  errorMessage =
                    (err as? MessageException)?.let { strings.messageErrorMessage(it.code) }
                      ?: err.message
                }
            }
          },
          enabled = editDraftText.isNotBlank(),
          modifier = Modifier.testTag("confirm_edit_direct_message_btn"),
        ) {
          Text(strings.saveEditAction)
        }
      },
      dismissButton = {
        TextButton(onClick = { editingMessage = null }) {
          Text(strings.cancelLabel)
        }
      },
    )
  }

  val targetDelete = deletingMessage
  if (targetDelete != null && onDeleteMessage != null) {
    AlertDialog(
      onDismissRequest = { deletingMessage = null },
      modifier = Modifier.testTag("delete_direct_message_confirm_dialog"),
      title = { Text(strings.deleteMessageConfirmTitle) },
      text = { Text(strings.deleteDirectMessageConfirmMessage) },
      confirmButton = {
        Button(
          onClick = {
            val msgId = targetDelete.messageId
            deletingMessage = null
            scope.launch {
              onDeleteMessage(msgId, "")
                .onFailure { err ->
                  errorMessage =
                    (err as? MessageException)?.let { strings.messageErrorMessage(it.code) }
                      ?: err.message
                }
            }
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
          modifier = Modifier.testTag("confirm_delete_direct_message_btn"),
        ) {
          Text(strings.deleteMessageAction)
        }
      },
      dismissButton = {
        TextButton(onClick = { deletingMessage = null }) {
          Text(strings.cancelLabel)
        }
      },
    )
  }
}

@Composable
fun NewConversationDialog(
  strings: AppStrings,
  onDismiss: () -> Unit,
  onSubmit: suspend (title: String?, body: String) -> Result<DirectConversation>,
  modifier: Modifier = Modifier,
) {
  var title by remember { mutableStateOf("") }
  var body by remember { mutableStateOf("") }
  var isSubmitting by remember { mutableStateOf(false) }
  var errorMessage by remember { mutableStateOf<String?>(null) }
  val scope = rememberCoroutineScope()

  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = MaterialTheme.shapes.large,
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 6.dp,
      modifier = modifier.fillMaxWidth().testTag("new_conversation_dialog"),
    ) {
      Column(
        modifier = Modifier.padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text(
          text = strings.startConversationTitle,
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
        )

        if (errorMessage != null) {
          Surface(
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.errorContainer,
            modifier = Modifier.fillMaxWidth().testTag("new_conversation_error_banner"),
          ) {
            Text(
              text = errorMessage.orEmpty(),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onErrorContainer,
              modifier = Modifier.padding(8.dp),
            )
          }
        }

        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text(strings.conversationSubjectOptionalLabel) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("new_conversation_title_input"),
        )

        OutlinedTextField(
          value = body,
          onValueChange = {
            body = it
            errorMessage = null
          },
          label = { Text(strings.conversationBodyRequiredLabel) },
          minLines = 4,
          maxLines = 8,
          modifier = Modifier.fillMaxWidth().testTag("new_conversation_body_input"),
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          TextButton(
            onClick = onDismiss,
            modifier = Modifier.testTag("new_conversation_cancel_btn"),
          ) {
            Text(strings.cancelLabel)
          }

          Button(
            onClick = {
              if (body.isBlank()) {
                errorMessage = strings.messageErrorMessage(com.example.model.MessageErrorCode.EMPTY_BODY)
                return@Button
              }
              isSubmitting = true
              errorMessage = null
              scope.launch {
                onSubmit(title.takeIf { it.isNotBlank() }, body)
                  .onSuccess {
                    isSubmitting = false
                    onDismiss()
                  }
                  .onFailure { err ->
                    isSubmitting = false
                    errorMessage =
                      (err as? MessageException)?.let { strings.messageErrorMessage(it.code) }
                        ?: err.message
                  }
              }
            },
            enabled = body.isNotBlank() && !isSubmitting,
            modifier = Modifier.testTag("new_conversation_submit_btn"),
          ) {
            if (isSubmitting) {
              CircularProgressIndicator(modifier = Modifier.size(18.dp))
            } else {
              Text(strings.sendConversationAction)
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentOrCoachDirectMessagingScreen(
  state: AcademyUiState,
  strings: AppStrings,
  onStartConversation: suspend (String?, String) -> Result<DirectConversation>,
  onSendReply: suspend (String, String) -> Result<DirectMessage>,
  onSelectConversation: (String?) -> Unit,
  onMarkAnnouncementRead: (String) -> Unit,
  modifier: Modifier = Modifier,
  onEditDirectMessage: (suspend (String, String, String) -> Result<DirectMessage>)? = null,
  onDeleteDirectMessage: (suspend (String, String, String) -> Result<DirectMessage>)? = null,
) {
  var selectedTab by remember { mutableStateOf(0) }
  var showNewDialog by remember { mutableStateOf(false) }

  val activeConv =
    state.directConversations.firstOrNull { it.conversationId == state.activeConversationId }

  Scaffold(
    modifier = modifier.fillMaxSize().testTag("direct_messaging_screen"),
    contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
    topBar = {
      PrimaryTabRow(
        selectedTabIndex = selectedTab,
        modifier = Modifier.fillMaxWidth().testTag("direct_messaging_tab_row"),
      ) {
        Tab(
          selected = selectedTab == 0,
          onClick = { selectedTab = 0 },
          text = {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Text(
                text = strings.contactManagementTitle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
              )
              val unreadCount = state.unreadIncomingConversationsCount
              if (unreadCount > 0) {
                Badge(modifier = Modifier.testTag("participant_direct_unread_badge")) {
                  Text(unreadCount.toString())
                }
              }
            }
          },
          modifier = Modifier.testTag("tab_direct_conversations"),
        )
        Tab(
          selected = selectedTab == 1,
          onClick = { selectedTab = 1 },
          text = {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Text(
                text = strings.announcementsTabLabel,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
              )
              val unreadAnnouncements = state.unreadMessagesCount
              if (unreadAnnouncements > 0) {
                Badge(modifier = Modifier.testTag("participant_announcements_unread_badge")) {
                  Text(unreadAnnouncements.toString())
                }
              }
            }
          },
          modifier = Modifier.testTag("tab_announcements"),
        )
      }
    },
    floatingActionButton = {
      if (selectedTab == 0) {
        FloatingActionButton(
          onClick = { showNewDialog = true },
          containerColor = MaterialTheme.colorScheme.secondary,
          contentColor = MaterialTheme.colorScheme.onSecondary,
          modifier = Modifier.testTag("new_conversation_fab"),
        ) {
          Icon(Icons.Rounded.Add, contentDescription = strings.newConversationAction)
        }
      }
    },
  ) { innerPadding ->
    Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
      if (selectedTab == 0) {
        if (state.directConversations.isEmpty()) {
          Box(
            modifier = Modifier.fillMaxSize().padding(24.dp).testTag("direct_conversations_empty_state"),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text =
                if (state.currentRole == UserRole.STUDENT) strings.noConversationsYetStudent
                else strings.noConversationsYetCoach,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        } else {
          LazyColumn(
            modifier = Modifier.fillMaxSize().testTag("direct_conversations_list"),
            contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 80.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            items(state.directConversations, key = { it.conversationId }) { conv ->
              ConversationCard(
                conversation = conv,
                currentRole = state.currentRole,
                strings = strings,
                onClick = { onSelectConversation(conv.conversationId) },
                language = state.language,
              )
            }
          }
        }
      } else {
        RecipientInboxScreen(
          state = state,
          strings = strings,
          onMarkMessageRead = onMarkAnnouncementRead,
        )
      }
    }
  }

  if (showNewDialog) {
    NewConversationDialog(
      strings = strings,
      onDismiss = { showNewDialog = false },
      onSubmit = onStartConversation,
    )
  }

  if (activeConv != null) {
    ConversationThreadDialog(
      conversation = activeConv,
      messages = state.activeConversationMessages,
      state = state,
      strings = strings,
      onDismiss = { onSelectConversation(null) },
      onSendReply = { body -> onSendReply(activeConv.conversationId, body) },
      onUpdateStatus = null,
      onEditMessage =
        onEditDirectMessage?.let { cb ->
          { msgId, newBody -> cb(activeConv.conversationId, msgId, newBody) }
        },
      onDeleteMessage =
        onDeleteDirectMessage?.let { cb ->
          { msgId, reason -> cb(activeConv.conversationId, msgId, reason) }
        },
    )
  }
}

@Composable
fun ManagerDirectMessagingScreen(
  state: AcademyUiState,
  strings: AppStrings,
  onSelectConversation: (String?) -> Unit,
  onSendReply: suspend (String, String) -> Result<DirectMessage>,
  onUpdateStatus: suspend (String, ConversationStatus) -> Result<DirectConversation>,
  modifier: Modifier = Modifier,
  onEditDirectMessage: (suspend (String, String, String) -> Result<DirectMessage>)? = null,
  onDeleteDirectMessage: (suspend (String, String, String) -> Result<DirectMessage>)? = null,
) {
  var searchQuery by remember { mutableStateOf("") }
  var filterRole by remember { mutableStateOf<UserRole?>(null) }
  var filterStatus by remember { mutableStateOf<ConversationStatus?>(null) }
  var unreadOnly by remember { mutableStateOf(false) }

  val activeConv =
    state.directConversations.firstOrNull { it.conversationId == state.activeConversationId }

  val studentAvatarById =
    remember(state.students) {
      state.students.associate { it.id to it.student.photoUri }
    }

  val filteredConversations =
    remember(
      state.directConversations,
      searchQuery,
      filterRole,
      filterStatus,
      unreadOnly,
      state.language,
    ) {
      val q = searchQuery.trim().lowercase()
      state.directConversations
        .filter { conv ->
          if (filterRole != null && conv.creatorRole != filterRole) return@filter false
          if (filterStatus == ConversationStatus.UNDER_REVIEW && conv.status != ConversationStatus.UNDER_REVIEW) {
            return@filter false
          }
          if (unreadOnly && conv.unreadCountForManager <= 0) return@filter false
          if (q.isNotBlank()) {
            val nameAr = conv.creatorName.ar.lowercase()
            val nameTr = conv.creatorName.tr.lowercase()
            val subject = conv.subject.lowercase()
            val snippet = conv.lastMessageSnippet.lowercase()
            if (!nameAr.contains(q) && !nameTr.contains(q) && !subject.contains(q) && !snippet.contains(q)) {
              return@filter false
            }
          }
          true
        }
        .sortedWith(
          compareByDescending<DirectConversation> { it.lastMessageEpochMs }
            .thenByDescending { it.conversationId },
        )
    }

  Column(
    modifier = modifier.fillMaxSize().padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    OutlinedTextField(
      value = searchQuery,
      onValueChange = { searchQuery = it },
      placeholder = { Text(strings.searchConversationsHint) },
      leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
      singleLine = true,
      modifier = Modifier.fillMaxWidth().testTag("manager_messages_search_input"),
    )

    LazyRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      modifier = Modifier.fillMaxWidth().testTag("manager_messages_filter_chips"),
    ) {
      item {
        FilterChip(
          selected = filterRole == null && !unreadOnly && filterStatus == null,
          onClick = {
            filterRole = null
            unreadOnly = false
            filterStatus = null
          },
          label = { Text(strings.filterAllConversations, maxLines = 1) },
          modifier = Modifier.testTag("filter_all_chip"),
        )
      }
      item {
        FilterChip(
          selected = filterRole == UserRole.STUDENT,
          onClick = { filterRole = if (filterRole == UserRole.STUDENT) null else UserRole.STUDENT },
          label = { Text(strings.filterStudentsConversations, maxLines = 1) },
          modifier = Modifier.testTag("filter_students_chip"),
        )
      }
      item {
        FilterChip(
          selected = filterRole == UserRole.COACH,
          onClick = { filterRole = if (filterRole == UserRole.COACH) null else UserRole.COACH },
          label = { Text(strings.filterCoachesConversations, maxLines = 1) },
          modifier = Modifier.testTag("filter_coaches_chip"),
        )
      }
      item {
        FilterChip(
          selected = unreadOnly,
          onClick = { unreadOnly = !unreadOnly },
          label = { Text(strings.filterUnreadConversations, maxLines = 1) },
          modifier = Modifier.testTag("filter_unread_chip"),
        )
      }
      item {
        FilterChip(
          selected = filterStatus == ConversationStatus.UNDER_REVIEW,
          onClick = {
            filterStatus =
              if (filterStatus == ConversationStatus.UNDER_REVIEW) null
              else ConversationStatus.UNDER_REVIEW
          },
          label = { Text(strings.conversationStatusUnderReview, maxLines = 1) },
          modifier = Modifier.testTag("filter_status_UNDER_REVIEW_chip"),
        )
      }
    }

    if (filteredConversations.isEmpty()) {
      Box(
        modifier = Modifier.fillMaxSize().testTag("manager_conversations_empty_state"),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = strings.noIncomingConversationsYetManager,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    } else {
      LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("manager_conversations_list"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 80.dp),
      ) {
        items(filteredConversations, key = { it.conversationId }) { conv ->
          val avatarUri =
            if (conv.creatorRole == UserRole.STUDENT) studentAvatarById[conv.creatorEntityId]
            else null
          ConversationCard(
            conversation = conv,
            currentRole = state.currentRole,
            strings = strings,
            onClick = { onSelectConversation(conv.conversationId) },
            language = state.language,
            avatarUri = avatarUri,
          )
        }
      }
    }
  }

  if (activeConv != null) {
    ConversationThreadDialog(
      conversation = activeConv,
      messages = state.activeConversationMessages,
      state = state,
      strings = strings,
      onDismiss = { onSelectConversation(null) },
      onSendReply = { body -> onSendReply(activeConv.conversationId, body) },
      onUpdateStatus = { newStatus -> onUpdateStatus(activeConv.conversationId, newStatus) },
      onEditMessage =
        onEditDirectMessage?.let { cb ->
          { msgId, newBody -> cb(activeConv.conversationId, msgId, newBody) }
        },
      onDeleteMessage =
        onDeleteDirectMessage?.let { cb ->
          { msgId, reason -> cb(activeConv.conversationId, msgId, reason) }
        },
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManagerMessagingHubScreen(
  state: AcademyUiState,
  strings: AppStrings,
  onSendMessage: (String, String) -> Unit,
  onSendStructuredMessage:
    suspend (
      targetType: com.example.model.MessageTargetType,
      selectedStudentIds: List<String>,
      selectedCoachIds: List<String>,
      groupId: String?,
      includeGroupCoach: Boolean,
      title: String,
      body: String,
    ) -> Result<com.example.model.AcademyMessage>,
  onEditMessage:
    suspend (
      messageId: String,
      newTitle: String,
      newBody: String,
      reason: String,
    ) -> Result<com.example.model.AcademyMessage>,
  onDeleteMessage: suspend (messageId: String, reason: String) -> Result<Unit>,
  onSelectConversation: (String?) -> Unit,
  onSendReply: suspend (String, String) -> Result<DirectMessage>,
  onUpdateStatus: suspend (String, ConversationStatus) -> Result<DirectConversation>,
  modifier: Modifier = Modifier,
  onEditDirectMessage: (suspend (String, String, String) -> Result<DirectMessage>)? = null,
  onDeleteDirectMessage: (suspend (String, String, String) -> Result<DirectMessage>)? = null,
) {
  // Unified direct conversations view (Incoming/Outgoing tabs removed from UI; underlying announcement/group functions remain intact)
  ManagerDirectMessagingScreen(
    state = state,
    strings = strings,
    onSelectConversation = onSelectConversation,
    onSendReply = onSendReply,
    onUpdateStatus = onUpdateStatus,
    onEditDirectMessage = onEditDirectMessage,
    onDeleteDirectMessage = onDeleteDirectMessage,
    modifier = modifier.fillMaxSize().testTag("unified_messages_screen"),
  )
}
