package com.example.ui.screens.manager

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.MarkEmailUnread
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.localization.AppStrings
import com.example.model.AcademyMessage
import com.example.model.AcademyStory
import com.example.model.CoachAccountStatus
import com.example.model.EnrollmentStatus
import com.example.model.MessageAuditAction
import com.example.model.MessageErrorCode
import com.example.model.MessageException
import com.example.model.MessageRecipientType
import com.example.model.MessageStatus
import com.example.model.MessageTargetType
import com.example.ui.components.SafeFormDialog
import com.example.ui.components.SafeFullScreenModal
import com.example.ui.components.StatusBadge
import com.example.ui.components.UnifiedDateField
import com.example.ui.components.formatMessageDateTime
import com.example.ui.components.isoDateFromEpochMs
import com.example.ui.components.messageTargetLabel
import com.example.ui.components.rememberSafeScreenInsets
import com.example.ui.viewmodel.AcademyUiState
import kotlinx.coroutines.launch

@Composable
fun MessagesScreen(
  state: AcademyUiState,
  strings: AppStrings,
  onSendMessage: (String, String) -> Unit = { _, _ -> },
  onSendStructuredMessage:
    suspend (
      targetType: MessageTargetType,
      selectedStudentIds: List<String>,
      selectedCoachIds: List<String>,
      groupId: String?,
      includeGroupCoach: Boolean,
      title: String,
      body: String,
    ) -> Result<AcademyMessage> = { _, _, _, _, _, _, _ ->
    Result.failure(MessageException(MessageErrorCode.PERMISSION_DENIED))
  },
  onEditMessage:
    suspend (
      messageId: String,
      newTitle: String,
      newBody: String,
      reason: String,
    ) -> Result<AcademyMessage> = { _, _, _, _ ->
    Result.failure(MessageException(MessageErrorCode.PERMISSION_DENIED))
  },
  onDeleteMessage: suspend (messageId: String, reason: String) -> Result<Unit> = { _, _ ->
    Result.failure(MessageException(MessageErrorCode.PERMISSION_DENIED))
  },
  modifier: Modifier = Modifier,
) {
  var showCompose by remember { mutableStateOf(false) }
  var editingMessage by remember { mutableStateOf<AcademyMessage?>(null) }
  var detailMessageId by remember { mutableStateOf<String?>(null) }
  var deletingMessage by remember { mutableStateOf<AcademyMessage?>(null) }

  var searchQuery by remember { mutableStateOf("") }
  var dateFilterIso by remember { mutableStateOf("") }
  var targetFilter by remember { mutableStateOf<MessageTargetType?>(null) }
  var recipientFilterKey by remember { mutableStateOf<String?>(null) }
  var showDeleted by remember { mutableStateOf(false) }

  val scope = rememberCoroutineScope()

  val distinctRecipientFilterOptions =
    remember(state.messages, state.language) {
      state.messages
        .flatMap { it.recipients }
        .distinctBy { "${it.recipientType.name}:${it.recipientId}" }
        .map { rec ->
          "${rec.recipientType.name}:${rec.recipientId}" to rec.recipientNameSnapshot.get(state.language)
        }
    }

  val filteredMessages =
    remember(
      state.messages,
      searchQuery,
      dateFilterIso,
      targetFilter,
      recipientFilterKey,
      showDeleted,
      state.language,
    ) {
      val q = searchQuery.trim().lowercase()
      state.messages.filter { msg ->
        if (!showDeleted && msg.status == MessageStatus.DELETED) return@filter false
        if (targetFilter != null && msg.targetType != targetFilter) return@filter false
        if (dateFilterIso.isNotBlank()) {
          val msgDate = isoDateFromEpochMs(msg.createdAtEpochMs)
          if (msgDate != dateFilterIso) return@filter false
        }
        if (recipientFilterKey != null) {
          val matchesRecipient =
            msg.recipients.any {
              "${it.recipientType.name}:${it.recipientId}" == recipientFilterKey
            }
          if (!matchesRecipient) return@filter false
        }
        if (q.isNotBlank()) {
          val haystack =
            buildString {
              append(msg.sender.ar).append(' ').append(msg.sender.tr).append(' ')
              append(msg.subject.ar).append(' ').append(msg.subject.tr).append(' ')
              append(msg.preview.ar).append(' ').append(msg.preview.tr).append(' ')
              msg.recipients.forEach {
                append(it.recipientNameSnapshot.ar)
                  .append(' ')
                  .append(it.recipientNameSnapshot.tr)
                  .append(' ')
              }
            }.lowercase()
          if (!haystack.contains(q)) return@filter false
        }
        true
      }
    }

  Scaffold(
    modifier = modifier.fillMaxSize().testTag("manager_messages_screen"),
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    floatingActionButton = {
      if (state.permissions.canSendMessages) {
        FloatingActionButton(
          onClick = { showCompose = true },
          containerColor = MaterialTheme.colorScheme.secondary,
          contentColor = MaterialTheme.colorScheme.onSecondary,
          modifier = Modifier.testTag("compose_message_fab"),
        ) {
          Icon(imageVector = Icons.Rounded.Edit, contentDescription = strings.newMessageAction)
        }
      }
    },
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(innerPadding).testTag("manager_messages_list"),
      contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 88.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      item {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            placeholder = { Text(strings.searchMessagesHint) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("messages_search_input"),
          )

          UnifiedDateField(
            valueIso = dateFilterIso,
            onDateSelected = { dateFilterIso = it },
            label = strings.filterByDateLabel,
            language = state.language,
            strings = strings,
            clearable = true,
            onClear = { dateFilterIso = "" },
            testTag = "messages_date_filter_field",
            modifier = Modifier.fillMaxWidth(),
          )

          LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.testTag("messages_filter_row"),
          ) {
            item {
              FilterChip(
                selected = targetFilter == null,
                onClick = { targetFilter = null },
                label = { Text(strings.allLabel) },
                modifier = Modifier.testTag("messages_filter_target_ALL"),
              )
            }
            items(MessageTargetType.entries) { type ->
              FilterChip(
                selected = targetFilter == type,
                onClick = { targetFilter = if (targetFilter == type) null else type },
                label = { Text(messageTargetLabel(type, strings)) },
                modifier = Modifier.testTag("messages_filter_target_${type.name}"),
              )
            }
            item {
              FilterChip(
                selected = showDeleted,
                onClick = { showDeleted = !showDeleted },
                leadingIcon = {
                  Icon(
                    imageVector = Icons.Rounded.FilterList,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                },
                label = { Text(strings.showDeletedToggleLabel) },
                modifier = Modifier.testTag("messages_show_deleted_chip"),
              )
            }
          }

          if (distinctRecipientFilterOptions.isNotEmpty()) {
            LazyRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              item {
                FilterChip(
                  selected = recipientFilterKey == null,
                  onClick = { recipientFilterKey = null },
                  label = { Text("${strings.selectRecipientsLabel}: ${strings.allLabel}") },
                  modifier = Modifier.testTag("messages_filter_recipient_ALL"),
                )
              }
              items(distinctRecipientFilterOptions, key = { it.first }) { (key, label) ->
                FilterChip(
                  selected = recipientFilterKey == key,
                  onClick = { recipientFilterKey = if (recipientFilterKey == key) null else key },
                  label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                  modifier = Modifier.testTag("messages_filter_recipient_$key"),
                )
              }
            }
          }
        }
      }

      if (filteredMessages.isEmpty()) {
        item {
          Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.fillMaxWidth().testTag("manager_messages_empty"),
          ) {
            Text(
              text = strings.noMessagesForRecipient,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(20.dp),
            )
          }
        }
      } else {
        items(filteredMessages, key = { it.id }) { msg ->
          val isDeleted = msg.status == MessageStatus.DELETED
          Card(
            shape = MaterialTheme.shapes.medium,
            colors =
              CardDefaults.cardColors(
                containerColor =
                  if (isDeleted) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f)
                  else MaterialTheme.colorScheme.surface,
              ),
            border =
              BorderStroke(
                width = if (msg.unread && !isDeleted) 1.5.dp else 1.dp,
                color =
                  when {
                    isDeleted -> MaterialTheme.colorScheme.error.copy(alpha = 0.6f)
                    msg.unread -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
                  },
              ),
            modifier =
              Modifier.fillMaxWidth()
                .clickable { detailMessageId = msg.id }
                .testTag("manager_message_card_${msg.id}"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(14.dp),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
              verticalAlignment = Alignment.Top,
            ) {
              Box(
                modifier =
                  Modifier.size(42.dp)
                    .clip(CircleShape)
                    .background(
                      if (msg.isAnnouncement) MaterialTheme.colorScheme.secondaryContainer
                      else MaterialTheme.colorScheme.primaryContainer,
                    ),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector =
                    if (msg.isAnnouncement) Icons.Rounded.Campaign
                    else Icons.Rounded.MarkEmailUnread,
                  contentDescription = null,
                  tint =
                    if (msg.isAnnouncement) MaterialTheme.colorScheme.onSecondaryContainer
                    else MaterialTheme.colorScheme.onPrimaryContainer,
                )
              }
              Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = msg.sender.get(state.language),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = msg.timeLabel.get(state.language),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Text(
                  text = msg.subject.get(state.language),
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.primary,
                )
                Text(
                  text = msg.preview.get(state.language),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis,
                )
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  StatusBadge(
                    text =
                      messageTargetLabel(
                        targetType = msg.targetType,
                        strings = strings,
                        isLegacyAnnouncement = msg.isAnnouncement && msg.recipientCount == 0,
                      ),
                    textColor = MaterialTheme.colorScheme.secondary,
                    backgroundColor = MaterialTheme.colorScheme.secondaryContainer,
                  )
                  if (msg.recipientCount > 0) {
                    StatusBadge(
                      text = "${strings.readCountSummaryLabel}: ${msg.readCount}/${msg.recipientCount}",
                      textColor = MaterialTheme.colorScheme.onPrimaryContainer,
                      backgroundColor = MaterialTheme.colorScheme.primaryContainer,
                      modifier = Modifier.testTag("message_read_summary_${msg.id}"),
                    )
                  }
                  if (msg.status == MessageStatus.EDITED) {
                    StatusBadge(
                      text = strings.editedBadge,
                      textColor = MaterialTheme.colorScheme.tertiary,
                      backgroundColor = MaterialTheme.colorScheme.tertiaryContainer,
                    )
                  }
                  if (isDeleted) {
                    StatusBadge(
                      text = strings.deletedBadge,
                      textColor = MaterialTheme.colorScheme.onErrorContainer,
                      backgroundColor = MaterialTheme.colorScheme.errorContainer,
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

  val detailMessage = state.messages.firstOrNull { it.id == detailMessageId }
  if (detailMessage != null) {
    ManagerMessageDetailDialog(
      message = detailMessage,
      state = state,
      strings = strings,
      onDismiss = { detailMessageId = null },
      onRequestEdit = {
        editingMessage = detailMessage
        detailMessageId = null
      },
      onRequestDelete = {
        deletingMessage = detailMessage
        detailMessageId = null
      },
    )
  }

  if (showCompose) {
    ComposeOrEditMessageDialog(
      state = state,
      strings = strings,
      existingMessage = null,
      onDismiss = { showCompose = false },
      onSubmitCreate = { targetType, studentIds, coachIds, groupId, includeCoach, title, body ->
        onSendStructuredMessage(targetType, studentIds, coachIds, groupId, includeCoach, title, body)
      },
      onSubmitEdit = { _, _, _, _ -> Result.failure(MessageException(MessageErrorCode.MESSAGE_NOT_FOUND)) },
      onLegacyFallback = { body -> onSendMessage("", body) },
    )
  }

  editingMessage?.let { targetMsg ->
    ComposeOrEditMessageDialog(
      state = state,
      strings = strings,
      existingMessage = targetMsg,
      onDismiss = { editingMessage = null },
      onSubmitCreate = { _, _, _, _, _, _, _ ->
        Result.failure(MessageException(MessageErrorCode.MESSAGE_NOT_FOUND))
      },
      onSubmitEdit = { msgId, newTitle, newBody, reason ->
        onEditMessage(msgId, newTitle, newBody, reason)
      },
      onLegacyFallback = {},
    )
  }

  deletingMessage?.let { msgToDelete ->
    var deleteReason by remember(msgToDelete.id) { mutableStateOf("") }
    var deleteError by remember(msgToDelete.id) { mutableStateOf<String?>(null) }
    var submittingDelete by remember(msgToDelete.id) { mutableStateOf(false) }

    AlertDialog(
      onDismissRequest = { if (!submittingDelete) deletingMessage = null },
      modifier = Modifier.testTag("message_delete_confirm_dialog"),
      title = { Text(strings.deleteMessageConfirmTitle, fontWeight = FontWeight.Bold) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(strings.deleteMessageConfirmBody, style = MaterialTheme.typography.bodyMedium)
          OutlinedTextField(
            value = deleteReason,
            onValueChange = { deleteReason = it },
            label = { Text(strings.editReasonOptionalLabel) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("message_delete_reason_input"),
          )
          deleteError?.let { err ->
            Text(err, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            submittingDelete = true
            deleteError = null
            scope.launch {
              val res = onDeleteMessage(msgToDelete.id, deleteReason)
              submittingDelete = false
              res.fold(
                onSuccess = { deletingMessage = null },
                onFailure = { err ->
                  deleteError =
                    (err as? MessageException)?.let { strings.messageErrorMessage(it.code) }
                      ?: strings.errorGenericOperation
                },
              )
            }
          },
          enabled = !submittingDelete,
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
          modifier = Modifier.minimumInteractiveComponentSize().testTag("message_delete_confirm_btn"),
        ) {
          Text(strings.deleteMessageAction)
        }
      },
      dismissButton = {
        TextButton(
          onClick = { deletingMessage = null },
          enabled = !submittingDelete,
          modifier = Modifier.minimumInteractiveComponentSize(),
        ) {
          Text(strings.cancelLabel)
        }
      },
    )
  }
}

@Composable
private fun ManagerMessageDetailDialog(
  message: AcademyMessage,
  state: AcademyUiState,
  strings: AppStrings,
  onDismiss: () -> Unit,
  onRequestEdit: () -> Unit,
  onRequestDelete: () -> Unit,
) {
  SafeFormDialog(
    onDismissRequest = onDismiss,
    title = strings.messageDetailsTitle,
    dialogTestTag = "manager_message_detail_dialog",
    footer = {
      if (state.permissions.canSendMessages && message.status != MessageStatus.DELETED) {
        OutlinedButton(
          onClick = onRequestEdit,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("message_edit_btn"),
        ) {
          Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text(strings.editMessageAction)
        }
        Button(
          onClick = onRequestDelete,
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
          modifier = Modifier.minimumInteractiveComponentSize().testTag("message_delete_btn"),
        ) {
          Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text(strings.deleteMessageAction)
        }
      }
      TextButton(
        onClick = onDismiss,
        modifier = Modifier.minimumInteractiveComponentSize().testTag("manager_detail_close_btn"),
      ) {
        Text(strings.closeLabel)
      }
    },
  ) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      StatusBadge(
        text =
          messageTargetLabel(
            targetType = message.targetType,
            strings = strings,
            isLegacyAnnouncement = message.isAnnouncement && message.recipientCount == 0,
          ),
        textColor = MaterialTheme.colorScheme.secondary,
        backgroundColor = MaterialTheme.colorScheme.secondaryContainer,
      )
      if (message.status == MessageStatus.EDITED) {
        StatusBadge(
          text = strings.editedBadge,
          textColor = MaterialTheme.colorScheme.tertiary,
          backgroundColor = MaterialTheme.colorScheme.tertiaryContainer,
        )
      }
      if (message.status == MessageStatus.DELETED) {
        StatusBadge(
          text = strings.deletedBadge,
          textColor = MaterialTheme.colorScheme.onErrorContainer,
          backgroundColor = MaterialTheme.colorScheme.errorContainer,
        )
      }
    }

    Text(
      text = message.subject.get(state.language),
      style = MaterialTheme.typography.titleMedium,
      fontWeight = FontWeight.Bold,
      color = MaterialTheme.colorScheme.primary,
    )
    Text(
      text = "${message.sender.get(state.language)} • ${message.timeLabel.get(state.language)}",
      style = MaterialTheme.typography.labelMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
      text = message.preview.get(state.language),
      style = MaterialTheme.typography.bodyMedium,
    )

    Surface(
      shape = MaterialTheme.shapes.medium,
      color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
      modifier = Modifier.fillMaxWidth().testTag("manager_detail_read_stats"),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = "${strings.selectedRecipientsCountLabel}: ${message.recipientCount}",
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.SemiBold,
        )
        Text(
          text = "${strings.readCountSummaryLabel}: ${message.readCount} / ${message.unreadCount}",
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.primary,
        )
      }
    }

    HorizontalDivider()
    Text(
      text = strings.recipientsListTitle,
      style = MaterialTheme.typography.titleSmall,
      fontWeight = FontWeight.Bold,
    )
    if (message.recipients.isEmpty()) {
      Text(
        text = strings.legacyAnnouncementBadge,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    } else {
      message.recipients.forEach { rec ->
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .padding(vertical = 4.dp)
              .testTag("recipient_row_${rec.recipientType.name}_${rec.recipientId}"),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = rec.recipientNameSnapshot.get(state.language),
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = FontWeight.Medium,
            )
            Text(
              text =
                if (rec.recipientType == MessageRecipientType.COACH) strings.coachRoleBadge
                else strings.studentRoleBadge,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Column(horizontalAlignment = Alignment.End) {
            StatusBadge(
              text = if (rec.isRead) strings.readBadge else strings.unreadStatusBadge,
              textColor =
                if (rec.isRead) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
              backgroundColor =
                if (rec.isRead) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceVariant,
              modifier = Modifier.testTag("recipient_status_${rec.recipientId}"),
            )
            rec.readAtEpochMs?.let { readAt ->
              Text(
                text = formatMessageDateTime(readAt, state.language),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    }

    if (message.auditLogs.isNotEmpty()) {
      HorizontalDivider()
      Text(
        text = strings.messageAuditHistoryTitle,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
      )
      message.auditLogs.forEach { audit ->
        Surface(
          shape = MaterialTheme.shapes.small,
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
          modifier = Modifier.fillMaxWidth().testTag("message_audit_${audit.auditId}"),
        ) {
          Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text =
                "${audit.actionType.name} • ${audit.performedBy} • ${formatMessageDateTime(audit.createdAtEpochMs, state.language)}",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
            )
            if (audit.actionType == MessageAuditAction.EDIT) {
              Text(
                text = "${audit.oldBody.orEmpty()} -> ${audit.newBody.orEmpty()}",
                style = MaterialTheme.typography.bodySmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
            }
            if (audit.reason.isNotBlank()) {
              Text(
                text = audit.reason,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ComposeOrEditMessageDialog(
  state: AcademyUiState,
  strings: AppStrings,
  existingMessage: AcademyMessage?,
  onDismiss: () -> Unit,
  onSubmitCreate:
    suspend (
      targetType: MessageTargetType,
      selectedStudentIds: List<String>,
      selectedCoachIds: List<String>,
      groupId: String?,
      includeGroupCoach: Boolean,
      title: String,
      body: String,
    ) -> Result<AcademyMessage>,
  onSubmitEdit:
    suspend (
      messageId: String,
      newTitle: String,
      newBody: String,
      reason: String,
    ) -> Result<AcademyMessage>,
  onLegacyFallback: (String) -> Unit,
) {
  val isEdit = existingMessage != null
  val scope = rememberCoroutineScope()

  var targetType by remember(existingMessage?.id) {
    mutableStateOf(existingMessage?.targetType ?: MessageTargetType.ALL_USERS)
  }
  var targetDropdownExpanded by remember { mutableStateOf(false) }
  var groupDropdownExpanded by remember { mutableStateOf(false) }
  var selectedStudentIds by remember { mutableStateOf(setOf<String>()) }
  var selectedCoachIds by remember { mutableStateOf(setOf<String>()) }
  var selectedGroupId by remember(state.groups) {
    mutableStateOf(state.groups.firstOrNull()?.groupId)
  }
  var includeGroupCoach by remember { mutableStateOf(true) }
  var recipientSearch by remember { mutableStateOf("") }
  var titleText by remember(existingMessage?.id) {
    mutableStateOf(existingMessage?.subject?.get(state.language).orEmpty())
  }
  var bodyText by remember(existingMessage?.id) {
    mutableStateOf(existingMessage?.preview?.get(state.language).orEmpty())
  }
  var editReason by remember { mutableStateOf("") }
  var errorMsg by remember { mutableStateOf<String?>(null) }
  var submitting by remember { mutableStateOf(false) }

  val activeStudents = remember(state.students) { state.students.filter { it.student.isActive } }
  val activeCoaches =
    remember(state.coaches) { state.coaches.filter { it.status == CoachAccountStatus.ACTIVE } }

  val resolvedCount =
    remember(
      targetType,
      selectedStudentIds,
      selectedCoachIds,
      selectedGroupId,
      includeGroupCoach,
      activeStudents,
      activeCoaches,
      state.enrollments,
      state.groups,
      state.courses,
    ) {
      when (targetType) {
        MessageTargetType.ALL_USERS -> activeStudents.size + activeCoaches.size
        MessageTargetType.ALL_STUDENTS -> activeStudents.size
        MessageTargetType.ALL_COACHES -> activeCoaches.size
        MessageTargetType.STUDENTS -> selectedStudentIds.size
        MessageTargetType.COACHES -> selectedCoachIds.size
        MessageTargetType.GROUP -> {
          val gid = selectedGroupId
          if (gid.isNullOrBlank()) 0
          else {
            val activeStuIds = activeStudents.map { it.id }.toSet()
            val stuCount =
              state.enrollments
                .filter {
                  it.groupId == gid &&
                    it.status == EnrollmentStatus.ACTIVE &&
                    it.studentId in activeStuIds
                }
                .map { it.studentId }
                .distinct()
                .size
            val grp = state.groups.firstOrNull { it.groupId == gid }
            val courseCoachId =
              grp?.let { g ->
                state.courses.firstOrNull { it.course.courseId == g.courseId }?.coach?.coachId
              }
            val coachIncluded =
              includeGroupCoach &&
                grp != null &&
                listOfNotNull(grp.coachId.takeIf { it.isNotBlank() }, courseCoachId).any { cid ->
                  activeCoaches.any { it.coachId == cid }
                }
            stuCount + if (coachIncluded) 1 else 0
          }
        }
      }
    }

  val submitAction: () -> Unit = {
    if (bodyText.isBlank()) {
      errorMsg = strings.messageErrorMessage(MessageErrorCode.EMPTY_BODY)
    } else if (!isEdit && resolvedCount == 0) {
      errorMsg = strings.recipientPreviewEmpty
    } else {
      submitting = true
      errorMsg = null
      scope.launch {
        val result =
          if (existingMessage != null) {
            onSubmitEdit(existingMessage.id, titleText.trim(), bodyText.trim(), editReason.trim())
          } else {
            onSubmitCreate(
              targetType,
              selectedStudentIds.toList(),
              selectedCoachIds.toList(),
              if (targetType == MessageTargetType.GROUP) selectedGroupId else null,
              includeGroupCoach,
              titleText.trim(),
              bodyText.trim(),
            )
          }
        submitting = false
        result.fold(
          onSuccess = { onDismiss() },
          onFailure = { err ->
            if (!isEdit && err is MessageException && err.code == MessageErrorCode.PERMISSION_DENIED) {
              errorMsg = strings.messageErrorMessage(err.code)
            } else if (err is MessageException) {
              errorMsg = strings.messageErrorMessage(err.code)
            } else {
              onLegacyFallback(bodyText.trim())
              onDismiss()
            }
          },
        )
      }
    }
  }

  SafeFullScreenModal(
    onDismissRequest = { if (!submitting) onDismiss() },
    fillHeight = true,
  ) {
    BackHandler(enabled = !submitting) { onDismiss() }

    val safeInsets = rememberSafeScreenInsets()
    val topSafeInsets = safeInsets.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
    val horizontalSafeInsets = safeInsets.only(WindowInsetsSides.Horizontal)
    val bottomSafeInsets =
      safeInsets
        .only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)
        .union(
          WindowInsets.navigationBars
            .union(WindowInsets.ime)
            .only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal),
        )

    Column(
      modifier =
        Modifier.fillMaxSize()
          .background(MaterialTheme.colorScheme.background)
          .testTag("compose_message_dialog"),
    ) {
      // Top header protected once against statusBar + horizontal cutout insets
      Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth().testTag("compose_message_top_bar"),
      ) {
        Column(modifier = Modifier.fillMaxWidth().windowInsetsPadding(topSafeInsets)) {
          Row(
            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 56.dp).padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            IconButton(
              onClick = onDismiss,
              enabled = !submitting,
              modifier = Modifier.minimumInteractiveComponentSize().testTag("compose_message_close_btn"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = strings.closeLabel,
              )
            }
            Text(
              text = if (isEdit) strings.editMessageAction else strings.newMessageAction,
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f),
            )
          }
          HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
        }
      }

      // Scrollable body
      Column(
        modifier =
          Modifier.weight(1f)
            .fillMaxWidth()
            .windowInsetsPadding(horizontalSafeInsets)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag("compose_message_scroll_body"),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        if (!isEdit) {
          ExposedDropdownMenuBox(
            expanded = targetDropdownExpanded,
            onExpandedChange = {
              if (!submitting) targetDropdownExpanded = !targetDropdownExpanded
            },
            modifier = Modifier.fillMaxWidth(),
          ) {
            OutlinedTextField(
              value = messageTargetLabel(targetType, strings),
              onValueChange = {},
              readOnly = true,
              maxLines = 2,
              label = { Text(strings.messageTargetLabel) },
              trailingIcon = {
                ExposedDropdownMenuDefaults.TrailingIcon(expanded = targetDropdownExpanded)
              },
              colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
              modifier =
                Modifier.fillMaxWidth()
                  .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = !submitting)
                  .testTag("target_type_dropdown_anchor"),
            )

            ExposedDropdownMenu(
              expanded = targetDropdownExpanded,
              onDismissRequest = { targetDropdownExpanded = false },
              modifier = Modifier.testTag("target_type_dropdown_menu"),
            ) {
              MessageTargetType.entries.forEach { type ->
                val selected = targetType == type
                DropdownMenuItem(
                  text = {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                      Text(
                        text = messageTargetLabel(type, strings),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        color =
                          if (selected) MaterialTheme.colorScheme.primary
                          else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                      )
                      if (selected) {
                        Icon(
                          imageVector = Icons.Rounded.Check,
                          contentDescription = null,
                          tint = MaterialTheme.colorScheme.primary,
                          modifier = Modifier.size(18.dp),
                        )
                      }
                    }
                  },
                  onClick = {
                    targetType = type
                    errorMsg = null
                    targetDropdownExpanded = false
                  },
                  modifier = Modifier.testTag("target_type_${type.name}"),
                )
              }
            }
          }

          Surface(
            shape = MaterialTheme.shapes.medium,
            color =
              if (resolvedCount > 0) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
              else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f),
            modifier =
              Modifier.fillMaxWidth()
                .semantics(mergeDescendants = true) {}
                .testTag("compose_recipient_count_preview"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Groups,
                contentDescription = null,
                tint =
                  if (resolvedCount > 0) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.error,
              )
              Text(
                text =
                  if (resolvedCount > 0) "${strings.selectedRecipientsCountLabel}: $resolvedCount"
                  else strings.recipientPreviewEmpty,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color =
                  if (resolvedCount > 0) MaterialTheme.colorScheme.onPrimaryContainer
                  else MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.weight(1f),
              )
            }
          }

          if (targetType == MessageTargetType.STUDENTS || targetType == MessageTargetType.COACHES) {
            OutlinedTextField(
              value = recipientSearch,
              onValueChange = { recipientSearch = it },
              leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
              label = { Text(strings.selectRecipientsLabel) },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("recipient_search_input"),
            )
            val rq = recipientSearch.trim().lowercase()
            if (targetType == MessageTargetType.STUDENTS) {
              val matched =
                activeStudents.filter {
                  rq.isBlank() ||
                    it.name.ar.lowercase().contains(rq) ||
                    it.name.tr.lowercase().contains(rq) ||
                    it.phone.contains(rq)
                }
              Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(),
              ) {
                if (matched.isEmpty()) {
                  Text(
                    text = strings.noMatchingStudents,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(14.dp),
                  )
                } else {
                  Column(
                    modifier =
                      Modifier.fillMaxWidth()
                        .heightIn(max = 220.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 4.dp)
                        .testTag("recipient_selection_list"),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                  ) {
                    matched.forEach { stu ->
                      val checked = stu.id in selectedStudentIds
                      Row(
                        modifier =
                          Modifier.fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .clickable {
                              selectedStudentIds =
                                if (checked) selectedStudentIds - stu.id
                                else selectedStudentIds + stu.id
                              errorMsg = null
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .testTag("select_student_${stu.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                      ) {
                        Checkbox(
                          checked = checked,
                          onCheckedChange = { isChecked ->
                            selectedStudentIds =
                              if (isChecked) selectedStudentIds + stu.id
                              else selectedStudentIds - stu.id
                            errorMsg = null
                          },
                        )
                        Column(modifier = Modifier.weight(1f)) {
                          Text(
                            text = stu.name.get(state.language),
                            style = MaterialTheme.typography.bodyMedium,
                          )
                          Text(
                            text = stu.enrolledCourseTitle.get(state.language),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                          )
                        }
                      }
                    }
                  }
                }
              }
            } else {
              val matched =
                activeCoaches.filter {
                  rq.isBlank() ||
                    it.name.ar.lowercase().contains(rq) ||
                    it.name.tr.lowercase().contains(rq)
                }
              Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(),
              ) {
                if (matched.isEmpty()) {
                  Text(
                    text = strings.noActiveCoachesAvailable,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(14.dp),
                  )
                } else {
                  Column(
                    modifier =
                      Modifier.fillMaxWidth()
                        .heightIn(max = 220.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 4.dp)
                        .testTag("recipient_selection_list"),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                  ) {
                    matched.forEach { coach ->
                      val checked = coach.coachId in selectedCoachIds
                      Row(
                        modifier =
                          Modifier.fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .clickable {
                              selectedCoachIds =
                                if (checked) selectedCoachIds - coach.coachId
                                else selectedCoachIds + coach.coachId
                              errorMsg = null
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .testTag("select_coach_${coach.coachId}"),
                        verticalAlignment = Alignment.CenterVertically,
                      ) {
                        Checkbox(
                          checked = checked,
                          onCheckedChange = { isChecked ->
                            selectedCoachIds =
                              if (isChecked) selectedCoachIds + coach.coachId
                              else selectedCoachIds - coach.coachId
                            errorMsg = null
                          },
                        )
                        Text(
                          text = coach.name.get(state.language),
                          style = MaterialTheme.typography.bodyMedium,
                          modifier = Modifier.weight(1f),
                        )
                      }
                    }
                  }
                }
              }
            }
          } else if (targetType == MessageTargetType.GROUP) {
            if (state.groups.isEmpty()) {
              Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text(
                  text = strings.noGroupsForCourseWarning,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onErrorContainer,
                  modifier = Modifier.padding(12.dp),
                )
              }
            } else {
              val selectedGrp = state.groups.firstOrNull { it.groupId == selectedGroupId }
              val selectedCourseTitle =
                selectedGrp?.let { g ->
                  state.courses.firstOrNull { it.course.courseId == g.courseId }?.title?.get(state.language)
                }
              val selectedGroupDisplay =
                selectedGrp?.let { g ->
                  if (selectedCourseTitle.isNullOrBlank()) g.name.get(state.language)
                  else "${g.name.get(state.language)} • $selectedCourseTitle"
                }.orEmpty()

              ExposedDropdownMenuBox(
                expanded = groupDropdownExpanded,
                onExpandedChange = {
                  if (!submitting) groupDropdownExpanded = !groupDropdownExpanded
                },
                modifier = Modifier.fillMaxWidth(),
              ) {
                OutlinedTextField(
                  value = selectedGroupDisplay,
                  onValueChange = {},
                  readOnly = true,
                  maxLines = 2,
                  label = { Text(strings.selectGroupRequiredLabel) },
                  trailingIcon = {
                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = groupDropdownExpanded)
                  },
                  colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                  modifier =
                    Modifier.fillMaxWidth()
                      .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = !submitting)
                      .testTag("group_dropdown_anchor"),
                )

                ExposedDropdownMenu(
                  expanded = groupDropdownExpanded,
                  onDismissRequest = { groupDropdownExpanded = false },
                  modifier = Modifier.testTag("group_dropdown_menu"),
                ) {
                  state.groups.forEach { grp ->
                    val courseTitle =
                      state.courses.firstOrNull { it.course.courseId == grp.courseId }?.title?.get(
                        state.language,
                      )
                    val label =
                      if (courseTitle.isNullOrBlank()) grp.name.get(state.language)
                      else "${grp.name.get(state.language)} • $courseTitle"
                    val isGrpSelected = selectedGroupId == grp.groupId
                    DropdownMenuItem(
                      text = {
                        Row(
                          modifier = Modifier.fillMaxWidth(),
                          verticalAlignment = Alignment.CenterVertically,
                          horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                          Text(
                            text = label,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (isGrpSelected) FontWeight.Bold else FontWeight.Normal,
                            color =
                              if (isGrpSelected) MaterialTheme.colorScheme.primary
                              else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                          )
                          if (isGrpSelected) {
                            Icon(
                              imageVector = Icons.Rounded.Check,
                              contentDescription = null,
                              tint = MaterialTheme.colorScheme.primary,
                              modifier = Modifier.size(18.dp),
                            )
                          }
                        }
                      },
                      onClick = {
                        selectedGroupId = grp.groupId
                        errorMsg = null
                        groupDropdownExpanded = false
                      },
                      modifier = Modifier.testTag("select_group_${grp.groupId}"),
                    )
                  }
                }
              }

              Row(
                modifier =
                  Modifier.fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .clickable {
                      includeGroupCoach = !includeGroupCoach
                      errorMsg = null
                    }
                    .testTag("include_group_coach_checkbox"),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Checkbox(
                  checked = includeGroupCoach,
                  onCheckedChange = {
                    includeGroupCoach = it
                    errorMsg = null
                  },
                )
                Text(
                  text = strings.includeGroupCoachOption,
                  style = MaterialTheme.typography.bodyMedium,
                  modifier = Modifier.weight(1f),
                )
              }
            }
          }
        }

        OutlinedTextField(
          value = titleText,
          onValueChange = { titleText = it },
          label = { Text(strings.messageTitleOptionalLabel) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("message_title_input"),
        )

        OutlinedTextField(
          value = bodyText,
          onValueChange = {
            bodyText = it
            errorMsg = null
          },
          label = { Text(strings.messageBodyRequiredLabel) },
          minLines = 5,
          maxLines = 12,
          modifier = Modifier.fillMaxWidth().testTag("message_body_input"),
        )

        if (isEdit) {
          OutlinedTextField(
            value = editReason,
            onValueChange = { editReason = it },
            label = { Text(strings.editReasonOptionalLabel) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("message_edit_reason_input"),
          )
        }

        errorMsg?.let { err ->
          Surface(
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.errorContainer,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = err,
              color = MaterialTheme.colorScheme.onErrorContainer,
              style = MaterialTheme.typography.bodySmall,
              modifier = Modifier.padding(10.dp).testTag("message_form_error"),
            )
          }
        }
      }

      // Pinned action bar protected once against navigationBars + ime + horizontal cutout insets
      Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 3.dp,
        shadowElevation = 6.dp,
        modifier = Modifier.fillMaxWidth().testTag("compose_message_action_bar"),
      ) {
        Column(modifier = Modifier.fillMaxWidth()) {
          HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .windowInsetsPadding(bottomSafeInsets)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            OutlinedButton(
              onClick = onDismiss,
              enabled = !submitting,
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
              modifier =
                Modifier.weight(1f)
                  .minimumInteractiveComponentSize()
                  .testTag("compose_message_cancel_btn"),
            ) {
              Text(
                text = strings.cancelLabel,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            Button(
              onClick = submitAction,
              enabled = !submitting,
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
              modifier =
                Modifier.weight(1.4f)
                  .minimumInteractiveComponentSize()
                  .testTag("send_message_submit_btn"),
            ) {
              Text(
                text = if (isEdit) strings.saveLabel else strings.sendMessageAction,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }
  }
}



