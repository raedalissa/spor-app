package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.MarkEmailUnread
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.localization.AppStrings
import com.example.model.AcademyMessage
import com.example.model.AppLanguage
import com.example.model.MessageStatus
import com.example.model.MessageTargetType
import com.example.ui.viewmodel.AcademyUiState
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

fun messageTargetLabel(
  targetType: MessageTargetType,
  strings: AppStrings,
  isLegacyAnnouncement: Boolean = false,
): String {
  if (isLegacyAnnouncement) return strings.legacyAnnouncementBadge
  return when (targetType) {
    MessageTargetType.ALL_USERS -> strings.targetAllUsers
    MessageTargetType.ALL_STUDENTS -> strings.targetAllStudents
    MessageTargetType.ALL_COACHES -> strings.targetAllCoaches
    MessageTargetType.STUDENTS -> strings.targetSpecificStudents
    MessageTargetType.COACHES -> strings.targetSpecificCoaches
    MessageTargetType.GROUP -> strings.targetGroup
  }
}

fun formatMessageDateTime(epochMs: Long, language: AppLanguage): String {
  if (epochMs <= 0L) return ""
  val locale = if (language == AppLanguage.AR) Locale("ar") else Locale("tr")
  val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", locale)
  return Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault()).format(formatter)
}

fun isoDateFromEpochMs(epochMs: Long): String {
  if (epochMs <= 0L) return ""
  return Instant.ofEpochMilli(epochMs)
    .atZone(ZoneId.systemDefault())
    .toLocalDate()
    .format(DateTimeFormatter.ISO_LOCAL_DATE)
}

@Composable
fun RecipientInboxScreen(
  state: AcademyUiState,
  strings: AppStrings,
  onMarkMessageRead: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val visibleMessages =
    remember(state.messages) {
      state.messages.filter { it.status != MessageStatus.DELETED }
    }
  val unreadCount =
    remember(visibleMessages) { visibleMessages.count { !it.currentUserIsRead } }
  var selectedMessageId by remember { mutableStateOf<String?>(null) }

  LazyColumn(
    modifier = modifier.fillMaxSize().testTag("recipient_inbox_list"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        modifier = Modifier.fillMaxWidth().testTag("inbox_summary_card"),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Rounded.MarkEmailUnread,
              contentDescription = strings.inboxTitle,
              tint = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Column {
              Text(
                text = strings.inboxTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
              )
              Text(
                text = "${visibleMessages.size}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
              )
            }
          }
          StatusBadge(
            text = "$unreadCount ${strings.unreadMessagesBadge}",
            textColor =
              if (unreadCount > 0) MaterialTheme.colorScheme.onErrorContainer
              else MaterialTheme.colorScheme.onPrimaryContainer,
            backgroundColor =
              if (unreadCount > 0) MaterialTheme.colorScheme.errorContainer
              else MaterialTheme.colorScheme.surface,
            modifier = Modifier.testTag("inbox_unread_summary"),
          )
        }
      }
    }

    if (visibleMessages.isEmpty()) {
      item {
        Surface(
          shape = MaterialTheme.shapes.large,
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
          modifier = Modifier.fillMaxWidth().testTag("inbox_empty_state"),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.MarkEmailRead,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(32.dp),
            )
            Text(
              text = strings.noMessagesForRecipient,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    } else {
      items(visibleMessages, key = { it.id }) { msg ->
        val isUnread = !msg.currentUserIsRead
        Card(
          shape = MaterialTheme.shapes.medium,
          colors =
            CardDefaults.cardColors(
              containerColor =
                if (isUnread) MaterialTheme.colorScheme.surface
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
            ),
          border =
            BorderStroke(
              width = if (isUnread) 1.5.dp else 1.dp,
              color =
                if (isUnread) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
            ),
          modifier =
            Modifier.fillMaxWidth()
              .clickable {
                onMarkMessageRead(msg.id)
                selectedMessageId = msg.id
              }
              .testTag("inbox_message_card_${msg.id}"),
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
                    if (isUnread) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceVariant,
                  ),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector =
                  if (msg.isAnnouncement) Icons.Rounded.Campaign
                  else if (isUnread) Icons.Rounded.MarkEmailUnread
                  else Icons.Rounded.MarkEmailRead,
                contentDescription = null,
                tint =
                  if (isUnread) MaterialTheme.colorScheme.onPrimaryContainer
                  else MaterialTheme.colorScheme.onSurfaceVariant,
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
                  fontWeight = if (isUnread) FontWeight.Bold else FontWeight.SemiBold,
                  modifier = Modifier.weight(1f),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = msg.timeLabel.get(state.language),
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Text(
                text = msg.subject.get(state.language),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isUnread) FontWeight.Bold else FontWeight.Medium,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = msg.preview.get(state.language),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
              Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                StatusBadge(
                  text =
                    if (isUnread) strings.unreadStatusBadge else strings.readBadge,
                  textColor =
                    if (isUnread) MaterialTheme.colorScheme.onPrimaryContainer
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                  backgroundColor =
                    if (isUnread) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceVariant,
                  modifier = Modifier.testTag("inbox_read_badge_${msg.id}"),
                )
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
                if (msg.status == MessageStatus.EDITED) {
                  StatusBadge(
                    text = strings.editedBadge,
                    textColor = MaterialTheme.colorScheme.tertiary,
                    backgroundColor = MaterialTheme.colorScheme.tertiaryContainer,
                  )
                }
              }
            }
          }
        }
      }
    }
  }

  val selectedMessage = visibleMessages.firstOrNull { it.id == selectedMessageId }
  if (selectedMessage != null) {
    RecipientMessageDetailDialog(
      message = selectedMessage,
      language = state.language,
      strings = strings,
      onDismiss = { selectedMessageId = null },
    )
  }
}

@Composable
fun RecipientMessageDetailDialog(
  message: AcademyMessage,
  language: AppLanguage,
  strings: AppStrings,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    modifier = Modifier.testTag("recipient_message_detail_dialog"),
    title = {
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = message.subject.get(language),
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = "${message.sender.get(language)} • ${message.timeLabel.get(language)}",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
          StatusBadge(
            text = if (message.currentUserIsRead) strings.readBadge else strings.unreadStatusBadge,
            textColor = MaterialTheme.colorScheme.primary,
            backgroundColor = MaterialTheme.colorScheme.primaryContainer,
          )
        }
        HorizontalDivider()
        Text(
          text = message.preview.get(language),
          style = MaterialTheme.typography.bodyMedium,
        )
        message.currentUserReadAtEpochMs?.let { readAt ->
          Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Rounded.DoneAll,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
              tint = MaterialTheme.colorScheme.primary,
            )
            Text(
              text = "${strings.readBadge}: ${formatMessageDateTime(readAt, language)}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    },
    confirmButton = {
      TextButton(
        onClick = onDismiss,
        modifier = Modifier.minimumInteractiveComponentSize().testTag("recipient_detail_close_btn"),
      ) {
        Text(strings.closeLabel)
      }
    },
  )
}
