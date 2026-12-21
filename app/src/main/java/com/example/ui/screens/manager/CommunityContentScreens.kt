package com.example.ui.screens.manager

import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.BrokenImage
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import coil.compose.SubcomposeAsyncImage
import com.example.model.StoryPublishMode
import com.example.model.StoryPublishingSettings
import com.example.model.StoryViewerInfo
import com.example.model.canDeleteStory
import com.example.model.canViewStoryInsights
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import com.example.data.local.AchievementImageStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.model.BilingualText
import com.example.model.STORY_HOLD_PAUSE_THRESHOLD_MS
import com.example.model.StoryViewerTimerState
import coil.compose.AsyncImage
import com.example.R
import com.example.domain.RegistrationDateCalculator
import com.example.localization.AppStrings
import com.example.model.AcademyStory
import com.example.model.Achievement
import com.example.model.AchievementPublishStatus
import com.example.model.AppLanguage
import com.example.model.ContentErrorCode
import com.example.model.ContentOperationException
import com.example.model.CourseDiscipline
import com.example.model.SaveAchievementRequest
import com.example.model.SaveStoryRequest
import com.example.model.StoryPublishStatus
import com.example.ui.components.SafeFormDialog
import com.example.ui.components.SafeFullScreenModal
import com.example.ui.components.StatusBadge
import com.example.ui.components.UnifiedDateField
import com.example.ui.components.isValidIsoDateRange
import com.example.ui.components.rememberSafeScreenInsets
import com.example.ui.viewmodel.AcademyUiState
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AchievementsScreen(
  state: AcademyUiState,
  strings: AppStrings,
  modifier: Modifier = Modifier,
  onSaveAchievement: suspend (SaveAchievementRequest) -> Result<Achievement> = {
    Result.failure(ContentOperationException(ContentErrorCode.PERMISSION_DENIED))
  },
  onArchiveAchievement: suspend (String) -> Result<Achievement> = {
    Result.failure(ContentOperationException(ContentErrorCode.PERMISSION_DENIED))
  },
  onHideAchievement: suspend (String) -> Result<Achievement> = {
    Result.failure(ContentOperationException(ContentErrorCode.PERMISSION_DENIED))
  },
  onRestoreAchievement: suspend (String) -> Result<Achievement> = {
    Result.failure(ContentOperationException(ContentErrorCode.PERMISSION_DENIED))
  },
  onDeleteAchievement: suspend (String) -> Result<Unit> = {
    Result.failure(ContentOperationException(ContentErrorCode.PERMISSION_DENIED))
  },
) {
  val canManage = state.permissions.canManageCommunityContent
  val scope = rememberCoroutineScope()
  var searchQuery by remember { mutableStateOf("") }
  var showArchiveTab by remember { mutableStateOf(false) }
  var editingAchievement by remember { mutableStateOf<Achievement?>(null) }
  var showEditor by remember { mutableStateOf(false) }
  var deleteTarget by remember { mutableStateOf<Achievement?>(null) }
  var actionFeedback by remember { mutableStateOf<String?>(null) }

  val filteredAchievements =
    remember(state.achievements, canManage, showArchiveTab, searchQuery) {
      val roleScoped =
        if (canManage) {
          if (showArchiveTab) {
            state.achievements.filter { it.publishStatus != AchievementPublishStatus.PUBLISHED }
          } else {
            state.achievements.filter { it.publishStatus == AchievementPublishStatus.PUBLISHED }
          }
        } else {
          state.achievements.filter { it.isPubliclyVisible }
        }
      val q = searchQuery.trim().lowercase()
      if (q.isEmpty()) roleScoped
      else {
        roleScoped.filter { ach ->
          ach.title.ar.lowercase().contains(q) ||
            ach.title.tr.lowercase().contains(q) ||
            ach.recipient.ar.lowercase().contains(q) ||
            ach.recipient.tr.lowercase().contains(q) ||
            ach.description.ar.lowercase().contains(q) ||
            ach.description.tr.lowercase().contains(q)
        }
      }
    }

  val publishedCount =
    remember(state.achievements) {
      state.achievements.count { it.publishStatus == AchievementPublishStatus.PUBLISHED }
    }
  val archiveCount =
    remember(state.achievements) {
      state.achievements.count { it.publishStatus != AchievementPublishStatus.PUBLISHED }
    }

  Scaffold(
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    floatingActionButton = {
      if (canManage) {
        FloatingActionButton(
          onClick = {
            editingAchievement = null
            showEditor = true
          },
          modifier = Modifier.testTag("achievements_add_fab"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Add,
            contentDescription = strings.addAchievementAction,
          )
        }
      }
    },
  ) { innerPadding ->
    LazyColumn(
      modifier =
        modifier.fillMaxSize().padding(innerPadding).testTag("achievements_screen_list"),
      contentPadding =
        PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      if (!canManage) {
        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = strings.achievementsTitle,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            StatusBadge(
              text = strings.readOnlyViewBadge,
              textColor = MaterialTheme.colorScheme.secondary,
              backgroundColor = MaterialTheme.colorScheme.secondaryContainer,
              modifier = Modifier.testTag("achievements_readonly_badge"),
            )
          }
        }
      } else {
        item {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
              value = searchQuery,
              onValueChange = { searchQuery = it },
              leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
              placeholder = { Text(strings.searchHint) },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("achievements_search_input"),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              FilterChip(
                selected = !showArchiveTab,
                onClick = { showArchiveTab = false },
                label = { Text("${strings.publishedAchievementsTabLabel} ($publishedCount)") },
                modifier = Modifier.testTag("achievements_filter_published"),
              )
              FilterChip(
                selected = showArchiveTab,
                onClick = { showArchiveTab = true },
                label = { Text("${strings.archivedAndHiddenTabLabel} ($archiveCount)") },
                modifier = Modifier.testTag("achievements_filter_archive"),
              )
            }
          }
        }
      }

      if (actionFeedback != null) {
        item {
          Surface(
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.errorContainer,
            modifier = Modifier.fillMaxWidth().testTag("achievements_feedback_banner"),
          ) {
            Text(
              text = actionFeedback.orEmpty(),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onErrorContainer,
              modifier = Modifier.padding(10.dp),
            )
          }
        }
      }

      if (filteredAchievements.isEmpty()) {
        item {
          Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.fillMaxWidth().testTag("achievements_empty_state"),
          ) {
            Text(
              text =
                if (canManage && showArchiveTab) strings.noArchivedAchievementsMessage
                else strings.noPublishedAchievementsMessage,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(18.dp),
            )
          }
        }
      } else {
        items(filteredAchievements, key = { it.id }) { ach ->
          Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth().testTag("achievement_card_${ach.id}"),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              if (!ach.imageUri.isNullOrBlank()) {
                AchievementImagePreview(
                  centerId = ach.centerId,
                  storedPath = ach.imageUri,
                  contentDescription = ach.title.get(state.language),
                  fallbackLabel = strings.achievementImageMissingFallback,
                  modifier =
                    Modifier.fillMaxWidth()
                      .height(170.dp)
                      .clip(MaterialTheme.shapes.medium)
                      .testTag("achievement_image_${ach.id}"),
                )
              }
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Box(
                  modifier =
                    Modifier.size(48.dp)
                      .clip(CircleShape)
                      .background(MaterialTheme.colorScheme.secondaryContainer),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    imageVector =
                      if (ach.isStudentEarned) Icons.Rounded.EmojiEvents
                      else Icons.Rounded.MilitaryTech,
                    contentDescription = ach.title.get(state.language),
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(26.dp),
                  )
                }
                Column(
                  modifier = Modifier.weight(1f),
                  verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Text(
                    text = ach.title.get(state.language),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text = ach.recipient.get(state.language),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                  )
                  Text(
                    text = ach.description.get(state.language),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Column(
                  horizontalAlignment = Alignment.End,
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  StatusBadge(
                    text = ach.dateLabel.get(state.language),
                    textColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    backgroundColor = MaterialTheme.colorScheme.surfaceVariant,
                  )
                  if (canManage) {
                    val (badgeTxt, badgeFg, badgeBg) =
                      when (ach.publishStatus) {
                        AchievementPublishStatus.PUBLISHED ->
                          Triple(
                            strings.publishedBadge,
                            MaterialTheme.colorScheme.primary,
                            MaterialTheme.colorScheme.primaryContainer,
                          )
                        AchievementPublishStatus.HIDDEN ->
                          Triple(
                            strings.hiddenBadge,
                            MaterialTheme.colorScheme.tertiary,
                            MaterialTheme.colorScheme.tertiaryContainer,
                          )
                        AchievementPublishStatus.ARCHIVED ->
                          Triple(
                            strings.archiveStoryBadge,
                            MaterialTheme.colorScheme.error,
                            MaterialTheme.colorScheme.errorContainer,
                          )
                      }
                    StatusBadge(text = badgeTxt, textColor = badgeFg, backgroundColor = badgeBg)
                  }
                }
              }

              if (canManage) {
                val actionButtonPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                FlowRow(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End),
                  verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                  TextButton(
                    onClick = {
                      editingAchievement = ach
                      showEditor = true
                    },
                    contentPadding = actionButtonPadding,
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("achievement_edit_btn_${ach.id}"),
                  ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                      text = strings.editActionShort,
                      maxLines = 1,
                      softWrap = false,
                    )
                  }
                  if (ach.publishStatus == AchievementPublishStatus.PUBLISHED) {
                    TextButton(
                      onClick = {
                        scope.launch {
                          onHideAchievement(ach.id).onFailure { err ->
                            actionFeedback =
                              (err as? ContentOperationException)?.let { strings.contentErrorMessage(it.code) }
                                ?: err.message
                          }
                        }
                      },
                      contentPadding = actionButtonPadding,
                      modifier = Modifier.minimumInteractiveComponentSize().testTag("achievement_hide_btn_${ach.id}"),
                    ) {
                      Icon(Icons.Rounded.VisibilityOff, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(modifier = Modifier.width(4.dp))
                      Text(
                        text = strings.hideAction,
                        maxLines = 1,
                        softWrap = false,
                      )
                    }
                    TextButton(
                      onClick = {
                        scope.launch {
                          onArchiveAchievement(ach.id).onFailure { err ->
                            actionFeedback =
                              (err as? ContentOperationException)?.let { strings.contentErrorMessage(it.code) }
                                ?: err.message
                          }
                        }
                      },
                      contentPadding = actionButtonPadding,
                      modifier = Modifier.minimumInteractiveComponentSize().testTag("achievement_archive_btn_${ach.id}"),
                    ) {
                      Icon(Icons.Rounded.Archive, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(modifier = Modifier.width(4.dp))
                      Text(
                        text = strings.archiveCoachAction,
                        maxLines = 1,
                        softWrap = false,
                      )
                    }
                  } else {
                    TextButton(
                      onClick = {
                        scope.launch {
                          onRestoreAchievement(ach.id).onFailure { err ->
                            actionFeedback =
                              (err as? ContentOperationException)?.let { strings.contentErrorMessage(it.code) }
                                ?: err.message
                          }
                        }
                      },
                      contentPadding = actionButtonPadding,
                      modifier = Modifier.minimumInteractiveComponentSize().testTag("achievement_restore_btn_${ach.id}"),
                    ) {
                      Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(modifier = Modifier.width(4.dp))
                      Text(
                        text = strings.restoreAction,
                        maxLines = 1,
                        softWrap = false,
                      )
                    }
                  }
                  TextButton(
                    onClick = { deleteTarget = ach },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    contentPadding = actionButtonPadding,
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("achievement_delete_btn_${ach.id}"),
                  ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                      text = strings.deleteCoachAction,
                      maxLines = 1,
                      softWrap = false,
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

  if (showEditor && canManage) {
    AchievementEditorDialog(
      existing = editingAchievement,
      state = state,
      strings = strings,
      onDismiss = { showEditor = false },
      onSubmit = { req ->
        val res = onSaveAchievement(req)
        if (res.isSuccess) showEditor = false
        res
      },
    )
  }

  val targetToDelete = deleteTarget
  if (targetToDelete != null && canManage) {
    AlertDialog(
      onDismissRequest = { deleteTarget = null },
      title = { Text(strings.confirmDeleteContentTitle) },
      text = { Text(strings.confirmDeleteContentBody) },
      modifier = Modifier.testTag("achievement_delete_confirm_dialog"),
      dismissButton = {
        TextButton(onClick = { deleteTarget = null }) { Text(strings.cancelLabel) }
      },
      confirmButton = {
        Button(
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
          onClick = {
            scope.launch {
              onDeleteAchievement(targetToDelete.id)
              deleteTarget = null
            }
          },
          modifier = Modifier.testTag("achievement_delete_confirm_btn"),
        ) {
          Text(strings.deleteCoachAction)
        }
      },
    )
  }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun StoriesScreen(
  state: AcademyUiState,
  strings: AppStrings,
  onSelectStory: (AcademyStory?) -> Unit,
  modifier: Modifier = Modifier,
  onSelectStoryWithQueue: ((AcademyStory, List<AcademyStory>) -> Unit)? = null,
  onSaveStory: suspend (SaveStoryRequest) -> Result<AcademyStory> = {
    Result.failure(ContentOperationException(ContentErrorCode.PERMISSION_DENIED))
  },
  onApproveStory: suspend (String) -> Result<AcademyStory> = {
    Result.failure(ContentOperationException(ContentErrorCode.PERMISSION_DENIED))
  },
  onUpdateStoryPublishingSettings:
    suspend (coachMode: StoryPublishMode, studentMode: StoryPublishMode) -> Result<StoryPublishingSettings> = { _, _ ->
    Result.failure(ContentOperationException(ContentErrorCode.PERMISSION_DENIED))
  },
  onArchiveStory: suspend (String) -> Result<AcademyStory> = {
    Result.failure(ContentOperationException(ContentErrorCode.PERMISSION_DENIED))
  },
  onRestoreStory: suspend (String, String?) -> Result<AcademyStory> = { _, _ ->
    Result.failure(ContentOperationException(ContentErrorCode.PERMISSION_DENIED))
  },
  onDeleteStory: suspend (String) -> Result<Unit> = {
    Result.failure(ContentOperationException(ContentErrorCode.PERMISSION_DENIED))
  },
  onLoadStoryViewers: suspend (String) -> Result<List<StoryViewerInfo>> = {
    Result.failure(ContentOperationException(ContentErrorCode.PERMISSION_DENIED))
  },
) {
  val canManage = state.permissions.canManageCommunityContent
  val canCreate = state.canCreateStory
  val todayIso = remember { RegistrationDateCalculator.todayIso() }
  val nowEpochMs = remember(state.stories) { System.currentTimeMillis() }
  val scope = rememberCoroutineScope()
  var searchQuery by remember { mutableStateOf("") }
  var selectedTab by remember { mutableIntStateOf(0) } // 0=active, 1=pending, 2=archive
  var editingStory by remember { mutableStateOf<AcademyStory?>(null) }
  var showEditor by remember { mutableStateOf(false) }
  var deleteTarget by remember { mutableStateOf<AcademyStory?>(null) }
  var viewersTarget by remember { mutableStateOf<AcademyStory?>(null) }
  var actionFeedback by remember { mutableStateOf<String?>(null) }
  var settingsSavedBanner by remember { mutableStateOf(false) }

  val activeStories =
    remember(state.stories, state.activeCenterId, todayIso, nowEpochMs) {
      state.stories
        .asSequence()
        .filter { state.activeCenterId.isBlank() || it.centerId == state.activeCenterId }
        .filter { it.isPubliclyVisible(todayIso, nowEpochMs) }
        .distinctBy { it.id }
        .sortedWith(
          compareByDescending<AcademyStory> { it.createdAtEpochMs }
            .thenBy { it.id },
        )
        .toList()
    }
  val pendingStories =
    remember(state.stories, state.activeCenterId) {
      state.stories
        .filter { state.activeCenterId.isBlank() || it.centerId == state.activeCenterId }
        .filter { it.status == StoryPublishStatus.PENDING_APPROVAL }
        .distinctBy { it.id }
    }
  val archivedStories =
    remember(state.stories, todayIso, nowEpochMs) {
      state.stories.filter {
        it.status != StoryPublishStatus.PENDING_APPROVAL &&
          !it.isPubliclyVisible(todayIso, nowEpochMs)
      }
    }

  val currentUserPhotoUri =
    remember(state.currentRole, state.activeCoachProfile, state.activeStudentProfile, state.profile) {
      when (state.currentRole) {
        com.example.model.UserRole.COACH -> state.activeCoachProfile?.photoUri
        com.example.model.UserRole.STUDENT -> state.activeStudentProfile?.student?.photoUri
        com.example.model.UserRole.MANAGER -> state.profile.customLogoUri
      }?.takeIf { it.isNotBlank() }
    }
  val currentUserDisplayName =
    remember(state.currentRole, state.activeCoachProfile, state.activeStudentProfile, state.activeUser, state.profile, state.language) {
      when (state.currentRole) {
        com.example.model.UserRole.COACH -> state.activeCoachProfile?.name?.get(state.language)
        com.example.model.UserRole.STUDENT -> state.activeStudentProfile?.name?.get(state.language)
        com.example.model.UserRole.MANAGER ->
          state.activeUser?.displayName?.get(state.language)?.takeIf { it.isNotBlank() }
            ?: state.profile.displayName(state.language)
      }.orEmpty()
    }
  val currentUserAuthorKey =
    remember(state.activeUser, state.activeUserId, state.activeCoachProfile, state.activeStudentProfile) {
      state.activeUser?.userId?.takeIf { it.isNotBlank() }
        ?: state.activeUserId.takeIf { it.isNotBlank() }
        ?: state.activeCoachProfile?.coachId?.takeIf { it.isNotBlank() }
        ?: state.activeStudentProfile?.id?.takeIf { it.isNotBlank() }
        ?: ""
    }

  val filteredStories =
    remember(activeStories, pendingStories, archivedStories, canManage, selectedTab, searchQuery) {
      val roleScoped =
        if (canManage) {
          when (selectedTab) {
            1 -> pendingStories
            2 -> archivedStories
            else -> activeStories
          }
        } else {
          activeStories
        }
      val q = searchQuery.trim().lowercase()
      if (q.isEmpty()) roleScoped
      else {
        roleScoped.filter { s ->
          s.title.ar.lowercase().contains(q) ||
            s.title.tr.lowercase().contains(q) ||
            s.subtitle.ar.lowercase().contains(q) ||
            s.subtitle.tr.lowercase().contains(q) ||
            s.body.ar.lowercase().contains(q) ||
            s.body.tr.lowercase().contains(q)
        }
      }
    }

  Scaffold(
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    floatingActionButton = {
      if (canCreate) {
        FloatingActionButton(
          onClick = {
            editingStory = null
            showEditor = true
          },
          modifier = Modifier.testTag("stories_add_fab"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Add,
            contentDescription = strings.addStoryAction,
          )
        }
      }
    },
  ) { innerPadding ->
    LazyColumn(
      modifier = modifier.fillMaxSize().padding(innerPadding).testTag("stories_screen_list"),
      contentPadding =
        PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Instagram-style circular Stories strip (grouped by publisher, only non-expired active stories)
      if (activeStories.isNotEmpty() || canCreate) {
        item {
          InstagramStoriesStrip(
            stories = activeStories,
            viewedStoryIds = state.viewedStoryIds,
            language = state.language,
            strings = strings,
            centerId = state.activeCenterId,
            showAddStoryCircle = canCreate,
            currentUserId = currentUserAuthorKey,
            currentUserDisplayName = currentUserDisplayName,
            currentUserPhotoUri = currentUserPhotoUri,
            onAddStoryClick = {
              editingStory = null
              showEditor = true
            },
            onStoryClick = { story ->
              if (onSelectStoryWithQueue != null) {
                onSelectStoryWithQueue(story, activeStories)
              } else {
                onSelectStory(story)
              }
            },
            onPublisherClick = { group ->
              val firstStory = group.stories.firstOrNull() ?: return@InstagramStoriesStrip
              if (onSelectStoryWithQueue != null) {
                onSelectStoryWithQueue(firstStory, group.stories)
              } else {
                onSelectStory(firstStory)
              }
            },
          )
        }
      }

      if (!canManage) {
        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = strings.storiesTitle,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            if (!canCreate) {
              StatusBadge(
                text = strings.readOnlyViewBadge,
                textColor = MaterialTheme.colorScheme.secondary,
                backgroundColor = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.testTag("stories_readonly_badge"),
              )
            }
          }
        }
      } else {
        // Manager-only Story Publishing Permissions card
        item {
          StoryPublishingSettingsCard(
            settings = state.storyPublishingSettings,
            strings = strings,
            showSavedNotice = settingsSavedBanner,
            onUpdateModes = { coachMode, studentMode ->
              scope.launch {
                settingsSavedBanner = false
                onUpdateStoryPublishingSettings(coachMode, studentMode)
                  .onSuccess { settingsSavedBanner = true }
                  .onFailure { err ->
                    actionFeedback =
                      (err as? ContentOperationException)?.let { strings.contentErrorMessage(it.code) }
                        ?: err.message
                  }
              }
            },
          )
        }

        item {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
              value = searchQuery,
              onValueChange = { searchQuery = it },
              leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
              placeholder = { Text(strings.searchHint) },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("stories_search_input"),
            )
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              FilterChip(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                label = { Text(strings.activeStoriesTabLabel) },
                modifier = Modifier.testTag("stories_filter_active"),
              )
              FilterChip(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                label = { Text(strings.storyPendingTabLabel) },
                modifier = Modifier.testTag("stories_filter_pending"),
              )
              FilterChip(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                label = { Text(strings.archiveTabLabel) },
                modifier = Modifier.testTag("stories_filter_archive"),
              )
            }
          }
        }
      }

      if (actionFeedback != null) {
        item {
          Surface(
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.errorContainer,
            modifier = Modifier.fillMaxWidth().testTag("stories_feedback_banner"),
          ) {
            Text(
              text = actionFeedback.orEmpty(),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onErrorContainer,
              modifier = Modifier.padding(10.dp),
            )
          }
        }
      }

      if (filteredStories.isEmpty()) {
        item {
          Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.fillMaxWidth().testTag("stories_empty_state"),
          ) {
            Text(
              text =
                when {
                  canManage && selectedTab == 1 -> strings.storyNoPendingMessage
                  canManage && selectedTab == 2 -> strings.noArchivedStoriesMessage
                  else -> strings.noActiveStoriesMessage
                },
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(18.dp),
            )
          }
        }
      } else {
        items(filteredStories, key = { it.id }) { story ->
          val isExpired = story.isExpiredOn(todayIso)
          Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
            modifier =
              Modifier.fillMaxWidth()
                .clickable {
                  if (onSelectStoryWithQueue != null) {
                    val queue =
                      if (story.isPubliclyVisible(todayIso, nowEpochMs)) activeStories
                      else listOf(story)
                    onSelectStoryWithQueue(story, queue)
                  } else {
                    onSelectStory(story)
                  }
                }
                .testTag("story_card_${story.id}"),
          ) {
            Column {
              StoryCoverImage(
                story = story,
                contentDescription = story.title.get(state.language),
                modifier = Modifier.fillMaxWidth().height(170.dp),
              )
              Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (canManage) {
                      when {
                        story.status == StoryPublishStatus.PENDING_APPROVAL ->
                          StatusBadge(
                            text = strings.storyPendingApprovalBadge,
                            textColor = MaterialTheme.colorScheme.tertiary,
                            backgroundColor = MaterialTheme.colorScheme.tertiaryContainer,
                          )
                        story.status == StoryPublishStatus.ARCHIVED ->
                          StatusBadge(
                            text = strings.archiveStoryBadge,
                            textColor = MaterialTheme.colorScheme.error,
                            backgroundColor = MaterialTheme.colorScheme.errorContainer,
                          )
                        isExpired ->
                          StatusBadge(
                            text = strings.expiredStoryBadge,
                            textColor = MaterialTheme.colorScheme.tertiary,
                            backgroundColor = MaterialTheme.colorScheme.tertiaryContainer,
                          )
                        else ->
                          StatusBadge(
                            text = strings.publishedBadge,
                            textColor = MaterialTheme.colorScheme.secondary,
                            backgroundColor = MaterialTheme.colorScheme.secondaryContainer,
                          )
                      }
                    }
                  }
                  if (story.status.isPublishedOrActive && !isExpired) {
                    Text(
                      text = formatStoryRemainingTime(story, strings),
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
                Text(
                  text = story.title.get(state.language),
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                )
                if (story.subtitle.get(state.language).isNotBlank()) {
                  Text(
                    text = story.subtitle.get(state.language),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.AutoStories,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.secondary,
                      modifier = Modifier.size(16.dp),
                    )
                    Text(
                      text = strings.readStoryLabel,
                      style = MaterialTheme.typography.labelLarge,
                      color = MaterialTheme.colorScheme.secondary,
                    )
                  }
                  if (canViewStoryInsights(story, state.activeUserId, canManage)) {
                    val count = state.storyViewCounts[story.id] ?: 0
                    Surface(
                      shape = RoundedCornerShape(999.dp),
                      color = MaterialTheme.colorScheme.surfaceVariant,
                      modifier =
                        Modifier.minimumInteractiveComponentSize()
                          .clip(RoundedCornerShape(999.dp))
                          .clickable { viewersTarget = story }
                          .testTag("story_view_count_${story.id}"),
                    ) {
                      Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                      ) {
                        Icon(
                          imageVector = Icons.Rounded.Visibility,
                          contentDescription = strings.storyViewersTitle,
                          tint = MaterialTheme.colorScheme.onSurfaceVariant,
                          modifier = Modifier.size(15.dp),
                        )
                        Text(
                          text = count.toString(),
                          style = MaterialTheme.typography.labelMedium,
                          fontWeight = FontWeight.SemiBold,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                          maxLines = 1,
                          softWrap = false,
                        )
                      }
                    }
                  }
                }

                val requesterUserId =
                  state.activeUser?.userId?.takeIf { it.isNotBlank() } ?: state.activeUserId
                val canDeleteThisStory =
                  canDeleteStory(story, requesterUserId, canManage)
                if (canManage || canDeleteThisStory) {
                  Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    if (canManage) {
                      TextButton(
                        onClick = {
                          editingStory = story
                          showEditor = true
                        },
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("story_edit_btn_${story.id}"),
                      ) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.editActionShort)
                      }
                      if (story.status == StoryPublishStatus.PENDING_APPROVAL) {
                        Button(
                          onClick = {
                            scope.launch {
                              onApproveStory(story.id).onFailure { err ->
                                actionFeedback =
                                  (err as? ContentOperationException)?.let { strings.contentErrorMessage(it.code) }
                                    ?: err.message
                              }
                            }
                          },
                          modifier = Modifier.minimumInteractiveComponentSize().testTag("story_approve_btn_${story.id}"),
                        ) {
                          Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                          Spacer(modifier = Modifier.width(4.dp))
                          Text(strings.storyApprovePublishAction)
                        }
                      } else if (story.isPubliclyVisible(todayIso, nowEpochMs)) {
                        TextButton(
                          onClick = {
                            scope.launch {
                              onArchiveStory(story.id).onFailure { err ->
                                actionFeedback =
                                  (err as? ContentOperationException)?.let { strings.contentErrorMessage(it.code) }
                                    ?: err.message
                              }
                            }
                          },
                          modifier = Modifier.minimumInteractiveComponentSize().testTag("story_archive_btn_${story.id}"),
                        ) {
                          Icon(Icons.Rounded.Archive, contentDescription = null, modifier = Modifier.size(16.dp))
                          Spacer(modifier = Modifier.width(4.dp))
                          Text(strings.archiveCoachAction)
                        }
                      } else {
                        TextButton(
                          onClick = {
                            scope.launch {
                              onRestoreStory(story.id, null).onFailure { err ->
                                actionFeedback =
                                  (err as? ContentOperationException)?.let { strings.contentErrorMessage(it.code) }
                                    ?: err.message
                              }
                            }
                          },
                          modifier = Modifier.minimumInteractiveComponentSize().testTag("story_restore_btn_${story.id}"),
                        ) {
                          Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                          Spacer(modifier = Modifier.width(4.dp))
                          Text(strings.restoreAction)
                        }
                      }
                    }
                    if (canDeleteThisStory) {
                      TextButton(
                        onClick = { deleteTarget = story },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("story_delete_btn_${story.id}"),
                      ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.deleteCoachAction)
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  if (showEditor && canCreate) {
    StoryEditorDialog(
      existing = editingStory,
      state = state,
      strings = strings,
      onDismiss = { showEditor = false },
      onSubmit = { req ->
        val res = onSaveStory(req)
        if (res.isSuccess) showEditor = false
        res
      },
    )
  }

  val targetToDelete = deleteTarget
  val requesterForDelete =
    state.activeUser?.userId?.takeIf { it.isNotBlank() } ?: state.activeUserId
  if (targetToDelete != null && canDeleteStory(targetToDelete, requesterForDelete, canManage)) {
    AlertDialog(
      onDismissRequest = { deleteTarget = null },
      title = { Text(strings.confirmDeleteContentTitle) },
      text = { Text(strings.confirmDeleteContentBody) },
      modifier = Modifier.testTag("story_delete_confirm_dialog"),
      dismissButton = {
        TextButton(onClick = { deleteTarget = null }) { Text(strings.cancelLabel) }
      },
      confirmButton = {
        Button(
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
          onClick = {
            scope.launch {
              onDeleteStory(targetToDelete.id).onFailure { err ->
                actionFeedback =
                  (err as? ContentOperationException)?.let { strings.contentErrorMessage(it.code) }
                    ?: err.message
              }
              deleteTarget = null
            }
          },
          modifier = Modifier.testTag("story_delete_confirm_btn"),
        ) {
          Text(strings.deleteCoachAction)
        }
      },
    )
  }

  val targetForViewers = viewersTarget
  if (targetForViewers != null && canViewStoryInsights(targetForViewers, state.activeUserId, canManage)) {
    StoryViewersDialog(
      story = targetForViewers,
      viewCount = state.storyViewCounts[targetForViewers.id] ?: 0,
      language = state.language,
      strings = strings,
      onLoadViewers = { onLoadStoryViewers(targetForViewers.id) },
      onDismiss = { viewersTarget = null },
    )
  }
}

data class StoryPublisherGroup(
  val publisherKey: String,
  val centerId: String,
  val authorUserId: String,
  val authorRole: com.example.model.UserRole,
  val authorDisplayName: String,
  val stories: List<AcademyStory>,
  val latestCreatedAtEpochMs: Long,
) {
  val latestStory: AcademyStory get() = stories.last()
  val firstStory: AcademyStory get() = stories.first()
}

fun storyPublisherKey(story: AcademyStory): String =
  if (story.createdByUserId.isNotBlank()) {
    "${story.centerId}::uid::${story.createdByUserId}"
  } else {
    "${story.centerId}::${story.authorRole.name}::${story.authorDisplayName.trim().lowercase()}"
  }

/**
 * Groups active stories by immutable publisher identity & centerId without dropping older valid
 * stories from the same publisher.
 * - Deduplicates by immutable storyId.
 * - Orders stories inside each publisher group by actual publish time (createdAtEpochMs ASC, id ASC).
 * - Orders publisher circles by most recent active published story (DESC, tie-break latest story id).
 */
fun groupActiveStoriesByPublisher(
  stories: List<AcademyStory>,
  centerId: String = "",
): List<StoryPublisherGroup> {
  return stories
    .asSequence()
    .filter { centerId.isBlank() || it.centerId == centerId }
    .distinctBy { it.id }
    .groupBy { storyPublisherKey(it) }
    .map { (key, groupStories) ->
      val orderedStories =
        groupStories.sortedWith(
          compareBy<AcademyStory> { it.createdAtEpochMs }
            .thenBy { it.id },
        )
      val newest = orderedStories.last()
      StoryPublisherGroup(
        publisherKey = key,
        centerId = newest.centerId,
        authorUserId = newest.createdByUserId,
        authorRole = newest.authorRole,
        authorDisplayName = newest.authorDisplayName,
        stories = orderedStories,
        latestCreatedAtEpochMs = orderedStories.maxOf { it.createdAtEpochMs },
      )
    }
    .sortedWith(
      compareByDescending<StoryPublisherGroup> { it.latestCreatedAtEpochMs }
        .thenByDescending { it.latestStory.id }
        .thenBy { it.publisherKey },
    )
}

@Composable
fun InstagramStoriesStrip(
  stories: List<AcademyStory>,
  viewedStoryIds: Set<String>,
  language: AppLanguage,
  strings: AppStrings,
  onStoryClick: (AcademyStory) -> Unit,
  modifier: Modifier = Modifier,
  centerId: String = "",
  onPublisherClick: ((StoryPublisherGroup) -> Unit)? = null,
  showAddStoryCircle: Boolean = false,
  currentUserId: String = "",
  currentUserDisplayName: String = "",
  currentUserPhotoUri: String? = null,
  onAddStoryClick: (() -> Unit)? = null,
) {
  val publisherGroups =
    remember(stories, centerId) {
      groupActiveStoriesByPublisher(stories = stories, centerId = centerId)
    }
  val normalizedSelfId = currentUserId.trim().lowercase()
  val selfGroup =
    if (showAddStoryCircle && normalizedSelfId.isNotEmpty()) {
      publisherGroups.firstOrNull { group ->
        group.authorUserId.trim().lowercase() == normalizedSelfId ||
          group.stories.any { it.createdByUserId.trim().lowercase() == normalizedSelfId }
      }
    } else {
      null
    }
  val otherGroups =
    if (selfGroup != null) {
      publisherGroups.filterNot { it.publisherKey == selfGroup.publisherKey }
    } else {
      publisherGroups
    }

  LazyRow(
    modifier = modifier.fillMaxWidth().testTag("stories_circular_strip"),
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    contentPadding = PaddingValues(vertical = 4.dp),
  ) {
    if (showAddStoryCircle && onAddStoryClick != null) {
      item(key = "__self_add_story__") {
        val selfAllViewed = selfGroup != null && selfGroup.stories.all { it.id in viewedStoryIds }
        val selfRingBrush =
          when {
            selfGroup == null ->
              Brush.linearGradient(
                listOf(
                  MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                  MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                ),
              )
            selfAllViewed ->
              Brush.linearGradient(
                listOf(
                  MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
                  MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                ),
              )
            else ->
              Brush.linearGradient(
                listOf(
                  Color(0xFFF5B700),
                  Color(0xFFD97706),
                  Color(0xFFFCD34D),
                ),
              )
          }
        val initials =
          currentUserDisplayName
            .trim()
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercase() }

        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          modifier = Modifier.width(76.dp),
        ) {
          Box(modifier = Modifier.size(66.dp)) {
            // Avatar circle: opens own stories if present, otherwise triggers add-story.
            Box(
              contentAlignment = Alignment.Center,
              modifier =
                Modifier.fillMaxSize()
                  .border(
                    width = if (selfGroup != null && !selfAllViewed) 3.dp else 1.5.dp,
                    brush = selfRingBrush,
                    shape = CircleShape,
                  )
                  .padding(4.dp)
                  .clip(CircleShape)
                  .background(MaterialTheme.colorScheme.primaryContainer)
                  .clickable {
                    if (selfGroup != null) {
                      if (onPublisherClick != null) {
                        onPublisherClick(selfGroup)
                      } else {
                        onStoryClick(selfGroup.firstStory)
                      }
                    } else {
                      onAddStoryClick()
                    }
                  }
                  .testTag("story_add_self_circle"),
            ) {
              if (!currentUserPhotoUri.isNullOrBlank()) {
                AsyncImage(
                  model = currentUserPhotoUri,
                  contentDescription = strings.yourStoryLabel,
                  contentScale = ContentScale.Crop,
                  modifier = Modifier.fillMaxSize(),
                )
              } else if (initials.isNotBlank()) {
                Text(
                  text = initials,
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onPrimaryContainer,
                  maxLines = 1,
                )
              } else {
                Icon(
                  imageVector = Icons.Rounded.Person,
                  contentDescription = strings.yourStoryLabel,
                  tint = MaterialTheme.colorScheme.onPrimaryContainer,
                  modifier = Modifier.size(28.dp),
                )
              }
            }

            // Independent (+) badge: consumes its own click and ALWAYS opens Add Story.
            Box(
              contentAlignment = Alignment.Center,
              modifier =
                Modifier.align(Alignment.BottomEnd)
                  .size(24.dp)
                  .clip(CircleShape)
                  .background(MaterialTheme.colorScheme.primary)
                  .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape)
                  .clickable(onClick = onAddStoryClick)
                  .testTag("story_add_plus_btn"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = strings.addStoryAction,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(16.dp),
              )
            }
          }
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = strings.yourStoryLabel,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }

    items(otherGroups, key = { it.publisherKey }) { group ->
      val latest = group.latestStory
      val allViewed = group.stories.all { it.id in viewedStoryIds }
      val ringBrush =
        if (allViewed) {
          Brush.linearGradient(
            listOf(
              MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
              MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
            ),
          )
        } else {
          Brush.linearGradient(
            listOf(
              Color(0xFFF5B700),
              Color(0xFFD97706),
              Color(0xFFFCD34D),
            ),
          )
        }
      val label =
        group.authorDisplayName.takeIf { it.isNotBlank() }
          ?: latest.title.get(language)
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier =
          Modifier.width(76.dp)
            .clickable {
              if (onPublisherClick != null) {
                onPublisherClick(group)
              } else {
                onStoryClick(group.firstStory)
              }
            }
            .testTag("story_publisher_circle_${group.publisherKey}"),
      ) {
        Box(
          contentAlignment = Alignment.Center,
          modifier =
            Modifier.size(66.dp)
              .border(width = if (allViewed) 2.dp else 3.dp, brush = ringBrush, shape = CircleShape)
              .padding(4.dp),
        ) {
          StoryCoverImage(
            story = latest,
            contentDescription = label,
            fallbackLabel = strings.storyMissingImageFallback,
            modifier = Modifier.fillMaxSize().clip(CircleShape),
          )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = label,
          style = MaterialTheme.typography.labelSmall,
          fontWeight = if (allViewed) FontWeight.Normal else FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSurface,
          textAlign = TextAlign.Center,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StoryModeDropdownField(
  label: String,
  selectedMode: StoryPublishMode,
  modeOptions: List<Pair<StoryPublishMode, String>>,
  dropdownTestTag: String,
  optionTagPrefix: String,
  onSelectMode: (StoryPublishMode) -> Unit,
) {
  var expanded by remember { mutableStateOf(false) }
  val selectedLabel = modeOptions.firstOrNull { it.first == selectedMode }?.second.orEmpty()

  ExposedDropdownMenuBox(
    expanded = expanded,
    onExpandedChange = { expanded = !expanded },
    modifier = Modifier.fillMaxWidth(),
  ) {
    OutlinedTextField(
      value = selectedLabel,
      onValueChange = {},
      readOnly = true,
      singleLine = true,
      label = { Text(label) },
      trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
      colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
      modifier =
        Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
          .fillMaxWidth()
          .testTag(dropdownTestTag),
    )
    ExposedDropdownMenu(
      expanded = expanded,
      onDismissRequest = { expanded = false },
    ) {
      modeOptions.forEach { (mode, optionLabel) ->
        DropdownMenuItem(
          text = {
            Text(
              text = optionLabel,
              fontWeight = if (mode == selectedMode) FontWeight.Bold else FontWeight.Normal,
            )
          },
          onClick = {
            expanded = false
            onSelectMode(mode)
          },
          modifier = Modifier.testTag("${optionTagPrefix}_${mode.name}"),
        )
      }
    }
  }
}

@Composable
private fun StoryPublishingSettingsCard(
  settings: StoryPublishingSettings,
  strings: AppStrings,
  showSavedNotice: Boolean,
  onUpdateModes: (coachMode: StoryPublishMode, studentMode: StoryPublishMode) -> Unit,
) {
  Card(
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
    modifier = Modifier.fillMaxWidth().testTag("story_publishing_settings_card"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.AdminPanelSettings,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(20.dp),
        )
        Text(
          text = strings.storyPublishingSettingsTitle,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
        )
      }

      if (showSavedNotice) {
        Text(
          text = strings.storySettingsSavedNotice,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.primary,
          fontWeight = FontWeight.SemiBold,
          modifier = Modifier.testTag("story_settings_saved_notice"),
        )
      }

      val modeOptions =
        listOf(
          StoryPublishMode.DIRECT_PUBLISH to strings.storyModeDirectPublish,
          StoryPublishMode.REQUIRES_APPROVAL to strings.storyModeRequiresApproval,
          StoryPublishMode.VIEW_ONLY to strings.storyModeViewOnly,
        )

      StoryModeDropdownField(
        label = strings.storyCoachModeLabel,
        selectedMode = settings.coachMode,
        modeOptions = modeOptions,
        dropdownTestTag = "story_coach_mode_dropdown",
        optionTagPrefix = "story_coach_mode_option",
        onSelectMode = { mode -> onUpdateModes(mode, settings.studentMode) },
      )

      StoryModeDropdownField(
        label = strings.storyStudentModeLabel,
        selectedMode = settings.studentMode,
        modeOptions = modeOptions,
        dropdownTestTag = "story_student_mode_dropdown",
        optionTagPrefix = "story_student_mode_option",
        onSelectMode = { mode -> onUpdateModes(settings.coachMode, mode) },
      )
    }
  }
}

fun formatStoryRemainingTime(
  story: AcademyStory,
  strings: AppStrings,
  nowEpochMs: Long = System.currentTimeMillis(),
): String {
  if (story.expiresAtEpochMs <= 0L) return story.publishedDateIso
  val remaining = story.remainingMillis(nowEpochMs)
  if (remaining <= 0L) return strings.expiredStoryBadge
  val hours = (remaining / (60L * 60L * 1000L)).toInt()
  val minutes = ((remaining % (60L * 60L * 1000L)) / (60L * 1000L)).toInt()
  return if (hours > 0) {
    "$hours ${strings.storyRemainingHoursLabel} $minutes ${strings.storyRemainingMinutesLabel}"
  } else {
    "$minutes ${strings.storyRemainingMinutesLabel}"
  }
}

@Composable
fun StoryCoverImage(
  story: AcademyStory,
  contentDescription: String,
  modifier: Modifier = Modifier,
  fallbackLabel: String = "",
  contentScale: ContentScale = ContentScale.Crop,
) {
  val customUri = story.imageUri?.takeIf { it.isNotBlank() }
  if (customUri != null) {
    SubcomposeAsyncImage(
      model = customUri,
      contentDescription = contentDescription,
      contentScale = contentScale,
      modifier = modifier,
      error = {
        MissingStoryImageFallback(
          label = fallbackLabel,
          modifier = Modifier.fillMaxSize(),
        )
      },
      loading = {
        Box(
          modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant),
        )
      },
    )
  } else {
    Image(
      painter =
        painterResource(
          id =
            if (story.useGymHeroImage) R.drawable.img_hero_gym_1796346403162
            else R.drawable.img_story_sparring_1796346404239,
        ),
      contentDescription = contentDescription,
      contentScale = contentScale,
      modifier = modifier,
    )
  }
}

@Composable
private fun MissingStoryImageFallback(
  label: String,
  modifier: Modifier = Modifier,
) {
  Box(
    contentAlignment = Alignment.Center,
    modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant).testTag("story_missing_image_fallback"),
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(4.dp),
      modifier = Modifier.padding(8.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.BrokenImage,
        contentDescription = label.ifBlank { null },
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(24.dp),
      )
      if (label.isNotBlank()) {
        Text(
          text = label,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
fun StoryPreviewDialog(
  story: AcademyStory,
  language: AppLanguage,
  strings: AppStrings,
  onDismiss: () -> Unit,
  allStories: List<AcademyStory> = listOf(story),
  onStoryViewed: (String) -> Unit = {},
  timerState: StoryViewerTimerState? = null,
  onNavigateNext: (() -> Unit)? = null,
  onNavigatePrevious: (() -> Unit)? = null,
  onPauseByHold: () -> Unit = {},
  onResumeFromHold: () -> Unit = {},
  onPauseByLifecycle: () -> Unit = {},
  onResumeFromLifecycle: () -> Unit = {},
  onExpandCaption: () -> Unit = {},
  onCollapseCaption: () -> Unit = {},
  holdPauseThresholdMs: Long = STORY_HOLD_PAUSE_THRESHOLD_MS,
  viewCount: Int = 0,
  canViewInsights: Boolean = false,
  onLoadViewers: (suspend (String) -> Result<List<StoryViewerInfo>>)? = null,
) {
  var showViewersSheet by remember(story.id) { mutableStateOf(false) }
  val ordered =
    remember(allStories, story, timerState?.orderedStoryIds) {
      val byId = (allStories + story).associateBy { it.id }
      val timerIds = timerState?.orderedStoryIds.orEmpty()
      val fromTimer = timerIds.mapNotNull { byId[it] }
      when {
        fromTimer.isNotEmpty() -> fromTimer
        allStories.any { it.id == story.id } -> allStories
        else -> listOf(story)
      }
    }
  val orderedIdsKey = remember(ordered) { ordered.map { it.id } }
  var localIndex by remember(orderedIdsKey) {
    mutableIntStateOf(ordered.indexOfFirst { it.id == story.id }.coerceAtLeast(0))
  }
  val currentIndex =
    if (timerState != null && timerState.activeStoryId != null) {
      ordered.indexOfFirst { it.id == timerState.activeStoryId }.takeIf { it >= 0 }
        ?: localIndex.coerceIn(0, ordered.lastIndex.coerceAtLeast(0))
    } else {
      localIndex.coerceIn(0, ordered.lastIndex.coerceAtLeast(0))
    }
  val activeStory = ordered.getOrNull(currentIndex) ?: story

  // When ViewModel timerState is present, caption expansion is strictly owned by it (surviving
  // recomposition, StateFlow updates, rotation, and resetting on manual story navigation).
  // Standalone preview calls without timerState use per-story local state.
  var localCaptionExpanded by remember(activeStory.id) { mutableStateOf(false) }
  val isCaptionExpanded =
    if (timerState != null && timerState.activeStoryId == activeStory.id) {
      timerState.isCaptionExpanded
    } else {
      localCaptionExpanded
    }

  val titleText = activeStory.title.get(language)
  val subtitleText = activeStory.subtitle.get(language)
  val bodyText = activeStory.body.get(language)
  val textMeasurer = rememberTextMeasurer()

  LaunchedEffect(activeStory.id) {
    onStoryViewed(activeStory.id)
  }

  val lifecycleOwner = LocalLifecycleOwner.current
  DisposableEffect(lifecycleOwner) {
    val observer =
      LifecycleEventObserver { _, event ->
        when (event) {
          Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> onPauseByLifecycle()
          Lifecycle.Event.ON_RESUME -> onResumeFromLifecycle()
          else -> Unit
        }
      }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl || language == AppLanguage.AR

  val goNext: () -> Unit = {
    if (onNavigateNext != null) {
      onNavigateNext()
    } else {
      if (localIndex < ordered.lastIndex) {
        localIndex++
      } else {
        onDismiss()
      }
    }
  }
  val goPrevious: () -> Unit = {
    if (onNavigatePrevious != null) {
      onNavigatePrevious()
    } else {
      if (localIndex > 0) {
        localIndex--
      }
    }
  }

  val scope = rememberCoroutineScope()
  val density = LocalDensity.current
  val layoutDirection = LocalLayoutDirection.current

  SafeFullScreenModal(
    onDismissRequest = onDismiss,
    containerColor = Color(0xFF0A0A0D),
    darkStatusBarIcons = false,
    darkNavigationBarIcons = false,
  ) {
    val safeInsets = rememberSafeScreenInsets()

    // Full-bleed dark container extends edge-to-edge behind system bars (no text/controls here).
    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(Color(0xFF0A0A0D))
          .testTag("story_preview_dialog"),
    ) {
      // Full uncropped image centered inside the story viewer
      StoryCoverImage(
        story = activeStory,
        contentDescription = activeStory.title.get(language),
        fallbackLabel = strings.storyMissingImageFallback,
        contentScale = ContentScale.Fit,
        modifier = Modifier.fillMaxSize().align(Alignment.Center),
      )

      // Dark gradient overlays for legibility of top header & bottom caption
      Box(
        modifier =
          Modifier.fillMaxSize()
            .background(
              Brush.verticalGradient(
                0.0f to Color(0xCC000000),
                0.22f to Color(0x22000000),
                0.68f to Color(0x33000000),
                1.0f to Color(0xE6000000),
              ),
            ),
      )

      // 3 non-overlapping transparent touch zones (Left / Center / Right)
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(modifier = Modifier.fillMaxSize()) {
          val leftInteraction = remember { MutableInteractionSource() }
          val rightInteraction = remember { MutableInteractionSource() }
          Box(
            modifier =
              Modifier.weight(1f)
                .fillMaxHeight()
                .testTag("story_viewer_tap_left")
                .clickable(
                  interactionSource = leftInteraction,
                  indication = null,
                  onClick = { if (isRtl) goPrevious() else goNext() },
                ),
          )
          // Center zone: single-finger continuous press >= 300ms pauses & resumes on release.
          // Short tap does nothing. Extra fingers are ignored.
          Box(
            modifier =
              Modifier.weight(1f)
                .fillMaxHeight()
                .testTag("story_viewer_tap_center")
                .pointerInput(activeStory.id, holdPauseThresholdMs) {
                  awaitPointerEventScope {
                    var activePointerId: Long? = null
                    var holdJob: kotlinx.coroutines.Job? = null
                    var pausedByThisGesture = false
                    while (true) {
                      val event = awaitPointerEvent()
                      val activeId = activePointerId
                      if (activeId == null) {
                        val firstDown = event.changes.firstOrNull { it.pressed && !it.previousPressed }
                        if (firstDown != null) {
                          activePointerId = firstDown.id.value
                          pausedByThisGesture = false
                          holdJob?.cancel()
                          holdJob =
                            scope.launch {
                              kotlinx.coroutines.delay(holdPauseThresholdMs)
                              if (activePointerId == firstDown.id.value) {
                                pausedByThisGesture = true
                                onPauseByHold()
                              }
                            }
                        }
                      } else {
                        // Ignore any additional fingers — track only activePointerId
                        val primary = event.changes.firstOrNull { it.id.value == activeId }
                        val exited =
                          event.type == PointerEventType.Exit ||
                            primary == null ||
                            primary.position.x < 0f ||
                            primary.position.x > size.width ||
                            primary.position.y < 0f ||
                            primary.position.y > size.height
                        if (primary == null || !primary.pressed || primary.isConsumed || exited) {
                          holdJob?.cancel()
                          holdJob = null
                          if (pausedByThisGesture) {
                            pausedByThisGesture = false
                            onResumeFromHold()
                          }
                          activePointerId = null
                        }
                      }
                    }
                  }
                },
          )
          Box(
            modifier =
              Modifier.weight(1f)
                .fillMaxHeight()
                .testTag("story_viewer_tap_right")
                .clickable(
                  interactionSource = rightInteraction,
                  indication = null,
                  onClick = { if (isRtl) goNext() else goPrevious() },
                ),
          )
        }
      }

      // Foreground interactive controls & text bounded strictly by SafeFullScreenModal insets
      // so the bottom caption always clears Android navigation buttons/gestures without double padding.
      BoxWithConstraints(
        modifier =
          Modifier.fillMaxSize()
            .windowInsetsPadding(safeInsets)
            .padding(horizontal = 16.dp, vertical = 16.dp)
            .testTag("story_viewer_content_container"),
      ) {
        val isShortScreen = maxHeight < 600.dp
        val collapsedBodyMaxLines = if (isShortScreen) 2 else 3
        val collapsedMaxCaptionHeight = (maxHeight * 0.34f).coerceAtLeast(110.dp)
        val expandedMaxCaptionHeight = (maxHeight * 0.58f).coerceAtLeast(160.dp)
        val titleStyle = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
        val subtitleStyle = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
        val bodyStyle = MaterialTheme.typography.bodyMedium
        val measureMaxWidthPx =
          constraints.maxWidth.takeIf { it > 0 && it != Constraints.Infinity }
            ?: with(density) { 320.dp.roundToPx() }
        val measureConstraints = Constraints(maxWidth = measureMaxWidthPx)
        val titleOverflows =
          remember(activeStory.id, titleText, measureMaxWidthPx, titleStyle, layoutDirection) {
            val res =
              textMeasurer.measure(
                text = titleText,
                style = titleStyle,
                softWrap = true,
                maxLines = Int.MAX_VALUE,
                constraints = measureConstraints,
              )
            res.lineCount > 2 || res.hasVisualOverflow || res.didOverflowHeight
          }
        val subtitleOverflows =
          remember(activeStory.id, subtitleText, measureMaxWidthPx, subtitleStyle, layoutDirection) {
            if (subtitleText.isBlank()) {
              false
            } else {
              val res =
                textMeasurer.measure(
                  text = subtitleText,
                  style = subtitleStyle,
                  softWrap = true,
                  maxLines = Int.MAX_VALUE,
                  constraints = measureConstraints,
                )
              res.lineCount > 1 || res.hasVisualOverflow || res.didOverflowHeight
            }
          }
        val bodyOverflows =
          remember(activeStory.id, bodyText, measureMaxWidthPx, collapsedBodyMaxLines, bodyStyle, layoutDirection) {
            val res =
              textMeasurer.measure(
                text = bodyText,
                style = bodyStyle,
                softWrap = true,
                maxLines = Int.MAX_VALUE,
                constraints = measureConstraints,
              )
            res.lineCount > collapsedBodyMaxLines || res.hasVisualOverflow || res.didOverflowHeight
          }
        val canExpandCaption =
          titleOverflows || subtitleOverflows || bodyOverflows || isCaptionExpanded
        Column(
          modifier = Modifier.fillMaxSize(),
          verticalArrangement = Arrangement.SpaceBetween,
        ) {
        // Top progress bars + author + close button (above touch zones so taps never conflict)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            ordered.forEachIndexed { idx, _ ->
              val barProgress =
                when {
                  idx < currentIndex -> 1f
                  idx == currentIndex -> timerState?.progress ?: 1f
                  else -> 0f
                }
              LinearProgressIndicator(
                progress = { barProgress },
                color = Color(0xFFF5B700),
                trackColor = Color.White.copy(alpha = 0.3f),
                modifier =
                  Modifier.weight(1f)
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .testTag("story_viewer_progress_$idx"),
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text =
                  activeStory.authorDisplayName.takeIf { it.isNotBlank() }
                    ?: activeStory.title.get(language),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Schedule,
                  contentDescription = null,
                  tint = Color(0xFFFCD34D),
                  modifier = Modifier.size(13.dp),
                )
                Text(
                  text = formatStoryRemainingTime(activeStory, strings),
                  style = MaterialTheme.typography.labelSmall,
                  color = Color.White.copy(alpha = 0.85f),
                )
              }
            }
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              if (canViewInsights) {
                Surface(
                  shape = RoundedCornerShape(999.dp),
                  color = Color.Black.copy(alpha = 0.45f),
                  modifier =
                    Modifier.minimumInteractiveComponentSize()
                      .clip(RoundedCornerShape(999.dp))
                      .clickable {
                        onPauseByHold()
                        showViewersSheet = true
                      }
                      .testTag("story_viewer_stats_btn"),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Visibility,
                      contentDescription = strings.storyViewersTitle,
                      tint = Color.White,
                      modifier = Modifier.size(16.dp),
                    )
                    Text(
                      text = viewCount.toString(),
                      style = MaterialTheme.typography.labelMedium,
                      fontWeight = FontWeight.Bold,
                      color = Color.White,
                      maxLines = 1,
                      softWrap = false,
                    )
                  }
                }
              }
              IconButton(
                onClick = onDismiss,
                modifier = Modifier.minimumInteractiveComponentSize().testTag("story_preview_close_btn"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Close,
                  contentDescription = strings.closeLabel,
                  tint = Color.White,
                )
              }
            }
          }
        }

        // Bottom caption expanding bottom-up within safe bounds.
        // Touch events on the caption panel (when expanded) and on the Show More/Less button
        // are completely isolated from the 3 background navigation/long-press zones.
        Column(
          modifier =
            Modifier.fillMaxWidth()
              .weight(1f, fill = false)
              .padding(top = 12.dp)
              .testTag("story_viewer_bottom_caption"),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          val captionBackgroundModifier =
            if (isCaptionExpanded) {
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xD90A0A0D))
                .clickable(
                  interactionSource = remember { MutableInteractionSource() },
                  indication = null,
                  onClick = {},
                )
                .padding(12.dp)
            } else {
              Modifier.fillMaxWidth()
            }

          Column(
            modifier = captionBackgroundModifier,
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Column(
              modifier =
                Modifier.fillMaxWidth()
                  .heightIn(
                    max =
                      if (isCaptionExpanded) expandedMaxCaptionHeight
                      else collapsedMaxCaptionHeight,
                  )
                  .then(
                    if (isCaptionExpanded) Modifier.verticalScroll(rememberScrollState())
                    else Modifier,
                  ),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Text(
                text = titleText,
                style = titleStyle,
                color = Color.White,
                maxLines = if (isCaptionExpanded) Int.MAX_VALUE else 2,
                overflow = TextOverflow.Ellipsis,
              )
              if (subtitleText.isNotBlank()) {
                Text(
                  text = subtitleText,
                  style = subtitleStyle,
                  color = Color(0xFFFCD34D),
                  maxLines = if (isCaptionExpanded) Int.MAX_VALUE else 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              Text(
                text = bodyText,
                style = bodyStyle,
                color = Color.White.copy(alpha = 0.92f),
                maxLines = if (isCaptionExpanded) Int.MAX_VALUE else collapsedBodyMaxLines,
                overflow = TextOverflow.Ellipsis,
              )
            }

            if (canExpandCaption) {
              val btnInteraction = remember { MutableInteractionSource() }
              Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color.White.copy(alpha = 0.16f),
                modifier =
                  Modifier.minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(999.dp))
                    .clickable(
                      interactionSource = btnInteraction,
                      indication = null,
                      onClick = {
                        if (!isCaptionExpanded) {
                          localCaptionExpanded = true
                          onExpandCaption()
                        } else {
                          localCaptionExpanded = false
                          // Intentionally do NOT resume timer on collapse.
                          onCollapseCaption()
                        }
                      },
                    )
                    .testTag("story_caption_expand_btn"),
              ) {
                Text(
                  text =
                    if (isCaptionExpanded) strings.storyShowLessLabel
                    else strings.storyShowMoreLabel,
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.Bold,
                  color = Color(0xFFFCD34D),
                  maxLines = 1,
                  softWrap = false,
                  modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                )
              }
            }
          }
        }
        }
      }
    }
  }

  if (showViewersSheet && canViewInsights) {
    StoryViewersDialog(
      story = activeStory,
      viewCount = viewCount,
      language = language,
      strings = strings,
      onLoadViewers = {
        onLoadViewers?.invoke(activeStory.id)
          ?: Result.failure(ContentOperationException(ContentErrorCode.PERMISSION_DENIED))
      },
      onDismiss = {
        showViewersSheet = false
        onResumeFromHold()
      },
    )
  }
}

@Composable
fun StoryViewersDialog(
  story: AcademyStory,
  viewCount: Int,
  language: AppLanguage,
  strings: AppStrings,
  onLoadViewers: suspend () -> Result<List<StoryViewerInfo>>,
  onDismiss: () -> Unit,
) {
  var isLoading by remember(story.id) { mutableStateOf(true) }
  var viewers by remember(story.id) { mutableStateOf<List<StoryViewerInfo>>(emptyList()) }
  var errorMessage by remember(story.id) { mutableStateOf<String?>(null) }

  LaunchedEffect(story.id) {
    isLoading = true
    errorMessage = null
    onLoadViewers()
      .onSuccess { viewers = it }
      .onFailure { err ->
        errorMessage =
          (err as? ContentOperationException)?.let { strings.contentErrorMessage(it.code) }
            ?: strings.storyViewersLoadError
      }
    isLoading = false
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    modifier = Modifier.testTag("story_viewers_dialog"),
    title = {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = strings.storyViewersTitle,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = "${viewers.size.coerceAtLeast(viewCount)} ${strings.storyViewsLabel}",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          softWrap = false,
        )
      }
    },
    text = {
      when {
        isLoading -> {
          Box(
            modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
            contentAlignment = Alignment.Center,
          ) {
            androidx.compose.material3.CircularProgressIndicator(modifier = Modifier.size(28.dp))
          }
        }
        errorMessage != null -> {
          Text(
            text = errorMessage.orEmpty(),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.testTag("story_viewers_error_state"),
          )
        }
        viewers.isEmpty() -> {
          Box(
            modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp).testTag("story_viewers_empty_state"),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = strings.storyNoViewsYet,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              textAlign = TextAlign.Center,
            )
          }
        }
        else -> {
          LazyColumn(
            modifier = Modifier.fillMaxWidth().height(260.dp).testTag("story_viewers_list"),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            items(viewers, key = { it.viewerUserId }) { viewer ->
              Row(
                modifier = Modifier.fillMaxWidth().testTag("story_viewer_row_${viewer.viewerUserId}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Box(
                  contentAlignment = Alignment.Center,
                  modifier =
                    Modifier.size(40.dp)
                      .clip(CircleShape)
                      .background(
                        if (viewer.isDeletedUser) MaterialTheme.colorScheme.surfaceVariant
                        else MaterialTheme.colorScheme.primaryContainer,
                      ),
                ) {
                  if (!viewer.photoUri.isNullOrBlank()) {
                    AsyncImage(
                      model = viewer.photoUri,
                      contentDescription = viewer.displayName.get(language),
                      modifier = Modifier.fillMaxSize().clip(CircleShape),
                      contentScale = ContentScale.Crop,
                    )
                  } else {
                    Text(
                      text = viewer.initials,
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.Bold,
                      color =
                        if (viewer.isDeletedUser) MaterialTheme.colorScheme.onSurfaceVariant
                        else MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                  }
                }
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text =
                      if (viewer.isDeletedUser) strings.storyDeletedUserLabel
                      else viewer.displayName.get(language),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    viewer.role?.let { r ->
                      val roleLabel =
                        when (r) {
                          com.example.model.UserRole.MANAGER -> strings.managerRoleBadge
                          com.example.model.UserRole.COACH -> strings.coachRoleBadge
                          com.example.model.UserRole.STUDENT -> strings.studentRoleBadge
                        }
                      Text(
                        text = roleLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        maxLines = 1,
                        softWrap = false,
                      )
                    }
                    Text(
                      text = formatStoryViewedTimestamp(viewer.viewedAtEpochMs),
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 1,
                      softWrap = false,
                    )
                  }
                }
              }
            }
          }
        }
      }
    },
    confirmButton = {
      TextButton(
        onClick = onDismiss,
        modifier = Modifier.testTag("story_viewers_close_btn"),
      ) {
        Text(strings.closeLabel)
      }
    },
  )
}

private fun formatStoryViewedTimestamp(epochMs: Long): String {
  if (epochMs <= 0L) return ""
  return try {
    java.text.SimpleDateFormat("HH:mm • dd/MM", java.util.Locale.getDefault())
      .format(java.util.Date(epochMs))
  } catch (_: Exception) {
    ""
  }
}

@Composable
private fun StoryEditorDialog(
  existing: AcademyStory?,
  state: AcademyUiState,
  strings: AppStrings,
  onDismiss: () -> Unit,
  onSubmit: suspend (SaveStoryRequest) -> Result<AcademyStory>,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  var title by remember(existing?.id) {
    mutableStateOf(existing?.title?.get(state.language).orEmpty())
  }
  var subtitle by remember(existing?.id) {
    mutableStateOf(existing?.subtitle?.get(state.language).orEmpty())
  }
  var body by remember(existing?.id) {
    mutableStateOf(existing?.body?.get(state.language).orEmpty())
  }
  var useGymHero by remember(existing?.id) {
    mutableStateOf(existing?.useGymHeroImage ?: true)
  }
  var imageUri by remember(existing?.id) {
    mutableStateOf(existing?.imageUri)
  }
  var localError by remember { mutableStateOf<String?>(null) }
  var submitting by remember { mutableStateOf(false) }

  val photoPickerLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) {
        runCatching {
          context.contentResolver.takePersistableUriPermission(
            uri,
            Intent.FLAG_GRANT_READ_URI_PERMISSION,
          )
        }
        imageUri = uri.toString()
      }
    }

  SafeFormDialog(
    onDismissRequest = { if (!submitting) onDismiss() },
    title = if (existing == null) strings.addStoryAction else strings.editStoryAction,
    dialogTestTag = "story_form_dialog",
    footer = {
      TextButton(
        onClick = onDismiss,
        enabled = !submitting,
        modifier = Modifier.minimumInteractiveComponentSize(),
      ) {
        Text(strings.cancelLabel)
      }
      Button(
        enabled = !submitting,
        onClick = {
          if (title.isBlank()) {
            localError = strings.contentErrorMessage(ContentErrorCode.EMPTY_TITLE)
            return@Button
          }
          if (body.isBlank()) {
            localError = strings.contentErrorMessage(ContentErrorCode.EMPTY_BODY)
            return@Button
          }
          submitting = true
          localError = null
          scope.launch {
            val isAr = state.language == AppLanguage.AR
            val req =
              SaveStoryRequest(
                centerId = state.activeCenterId,
                existingStoryId = existing?.id,
                titleAr = if (isAr) title.trim() else existing?.title?.ar.orEmpty().ifBlank { title.trim() },
                titleTr = if (!isAr) title.trim() else existing?.title?.tr.orEmpty().ifBlank { title.trim() },
                subtitleAr = if (isAr) subtitle.trim() else existing?.subtitle?.ar.orEmpty().ifBlank { subtitle.trim() },
                subtitleTr = if (!isAr) subtitle.trim() else existing?.subtitle?.tr.orEmpty().ifBlank { subtitle.trim() },
                bodyAr = if (isAr) body.trim() else existing?.body?.ar.orEmpty().ifBlank { body.trim() },
                bodyTr = if (!isAr) body.trim() else existing?.body?.tr.orEmpty().ifBlank { body.trim() },
                // Preserve existing DB metadata untouched; omit from UI form
                tagAr = existing?.tag?.ar.orEmpty(),
                tagTr = existing?.tag?.tr.orEmpty(),
                useGymHeroImage = useGymHero,
                imageUri = imageUri,
                publishedDateIso = existing?.publishedDateIso.orEmpty(),
                expiresAtDateIso = existing?.expiresAtDateIso.orEmpty(),
              )
            onSubmit(req).onFailure { err ->
              localError =
                (err as? ContentOperationException)?.let { strings.contentErrorMessage(it.code) }
                  ?: err.message
            }
            submitting = false
          }
        },
        modifier = Modifier.minimumInteractiveComponentSize().testTag("story_form_submit_btn"),
      ) {
        Text(strings.saveLabel)
      }
    },
  ) {
    OutlinedTextField(
      value = title,
      onValueChange = {
        title = it
        localError = null
      },
      label = { Text(strings.storyTitleLabel) },
      singleLine = true,
      modifier = Modifier.fillMaxWidth().testTag("story_title_input"),
    )
    OutlinedTextField(
      value = subtitle,
      onValueChange = { subtitle = it },
      label = { Text(strings.storySubtitleLabel) },
      singleLine = true,
      modifier = Modifier.fillMaxWidth().testTag("story_subtitle_input"),
    )
    OutlinedTextField(
      value = body,
      onValueChange = {
        body = it
        localError = null
      },
      label = { Text(strings.storyBodyLabel) },
      minLines = 3,
      modifier = Modifier.fillMaxWidth().testTag("story_body_input"),
    )
    Text(
      text = strings.storyImageCoverLabel,
      style = MaterialTheme.typography.labelLarge,
      fontWeight = FontWeight.SemiBold,
    )
    // Inline cover preview (gym / sparring / picked device image)
    val previewStory =
      AcademyStory(
        id = existing?.id ?: "preview",
        centerId = state.activeCenterId,
        title = BilingualText(title, title),
        subtitle = BilingualText(subtitle, subtitle),
        body = BilingualText(body, body),
        tag = BilingualText("", ""),
        dateLabel = BilingualText("", ""),
        useGymHeroImage = useGymHero,
        imageUri = imageUri,
      )
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .height(140.dp)
          .clip(MaterialTheme.shapes.medium)
          .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), MaterialTheme.shapes.medium)
          .testTag("story_cover_preview"),
    ) {
      StoryCoverImage(
        story = previewStory,
        contentDescription = strings.storyImageCoverLabel,
        fallbackLabel = strings.storyMissingImageFallback,
        modifier = Modifier.fillMaxSize(),
      )
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      FilterChip(
        selected = useGymHero && imageUri.isNullOrBlank(),
        onClick = {
          imageUri = null
          useGymHero = true
        },
        label = { Text(strings.gymCoverPresetLabel) },
        modifier = Modifier.testTag("story_cover_gym_chip"),
      )
      FilterChip(
        selected = !useGymHero && imageUri.isNullOrBlank(),
        onClick = {
          imageUri = null
          useGymHero = false
        },
        label = { Text(strings.sparringCoverPresetLabel) },
        modifier = Modifier.testTag("story_cover_sparring_chip"),
      )
    }
    OutlinedButton(
      onClick = {
        photoPickerLauncher.launch(
          PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
        )
      },
      modifier = Modifier.fillMaxWidth().testTag("story_pick_image_btn"),
    ) {
      Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
      Spacer(modifier = Modifier.width(6.dp))
      Text(strings.pickFromGallery)
    }
    localError?.let { err ->
      Text(
        text = err,
        color = MaterialTheme.colorScheme.error,
        style = MaterialTheme.typography.bodySmall,
        modifier = Modifier.testTag("story_form_error"),
      )
    }
  }
}

@Composable
fun AchievementImagePreview(
  centerId: String,
  storedPath: String?,
  contentDescription: String,
  fallbackLabel: String,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val model =
    remember(context.filesDir, centerId, storedPath) {
      AchievementImageStorage.resolveCoilModel(context.filesDir, centerId, storedPath)
    }
  if (model == null) {
    Surface(
      color = MaterialTheme.colorScheme.surfaceVariant,
      modifier = modifier,
    ) {
      Column(
        modifier = Modifier.fillMaxSize().padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.BrokenImage,
          contentDescription = fallbackLabel,
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(28.dp),
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = fallbackLabel,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
          maxLines = 2,
        )
      }
    }
  } else {
    SubcomposeAsyncImage(
      model = model,
      contentDescription = contentDescription,
      contentScale = ContentScale.Crop,
      modifier = modifier,
      error = {
        Surface(
          color = MaterialTheme.colorScheme.surfaceVariant,
          modifier = Modifier.fillMaxSize(),
        ) {
          Column(
            modifier = Modifier.fillMaxSize().padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.BrokenImage,
              contentDescription = fallbackLabel,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(28.dp),
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = fallbackLabel,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              textAlign = TextAlign.Center,
              maxLines = 2,
            )
          }
        }
      },
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AchievementEditorDialog(
  existing: Achievement?,
  state: AcademyUiState,
  strings: AppStrings,
  onDismiss: () -> Unit,
  onSubmit: suspend (SaveAchievementRequest) -> Result<Achievement>,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  var title by remember(existing?.id) {
    mutableStateOf(existing?.title?.get(state.language).orEmpty())
  }
  var recipient by remember(existing?.id) {
    mutableStateOf(existing?.recipient?.get(state.language).orEmpty())
  }
  var description by remember(existing?.id) {
    mutableStateOf(existing?.description?.get(state.language).orEmpty())
  }
  var selectedStudentId by remember(existing?.id) {
    mutableStateOf(existing?.studentId)
  }
  var showStudentMenu by remember { mutableStateOf(false) }
  var discipline by remember(existing?.id) {
    mutableStateOf(existing?.discipline ?: CourseDiscipline.KICKBOXING)
  }
  var publishedDateIso by remember(existing?.id) {
    mutableStateOf(
      existing?.publishedDateIso?.ifBlank { "" } ?: RegistrationDateCalculator.todayIso(),
    )
  }
  var imagePath by remember(existing?.id) { mutableStateOf(existing?.imageUri) }
  var pendingDraftPath by remember(existing?.id) { mutableStateOf<String?>(null) }
  var clearExistingImage by remember(existing?.id) { mutableStateOf(false) }
  var copyingImage by remember { mutableStateOf(false) }
  var localError by remember { mutableStateOf<String?>(null) }
  var submitting by remember { mutableStateOf(false) }

  val dismissWithCleanup: () -> Unit = {
    val draft = pendingDraftPath
    if (draft != null) {
      AchievementImageStorage.deleteTempDraftFile(context.filesDir, state.activeCenterId, draft)
      pendingDraftPath = null
    }
    onDismiss()
  }

  val photoPickerLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) {
        copyingImage = true
        localError = null
        scope.launch {
          val copyResult =
            withContext(Dispatchers.IO) {
              AchievementImageStorage.copyFromUri(
                context = context,
                sourceUri = uri,
                centerId = state.activeCenterId,
                achievementId = existing?.id,
              )
            }
          copyResult
            .onSuccess { newRelativePath ->
              val oldDraft = pendingDraftPath
              if (oldDraft != null && oldDraft != newRelativePath) {
                AchievementImageStorage.deleteTempDraftFile(
                  context.filesDir,
                  state.activeCenterId,
                  oldDraft,
                )
              }
              pendingDraftPath = newRelativePath
              imagePath = newRelativePath
              clearExistingImage = false
            }
            .onFailure {
              localError = strings.achievementImageSaveError
            }
          copyingImage = false
        }
      }
    }

  SafeFormDialog(
    onDismissRequest = { if (!submitting && !copyingImage) dismissWithCleanup() },
    title = if (existing == null) strings.addAchievementAction else strings.editAchievementAction,
    dialogTestTag = "achievement_form_dialog",
    footer = {
      TextButton(
        onClick = dismissWithCleanup,
        enabled = !submitting && !copyingImage,
        modifier = Modifier.minimumInteractiveComponentSize(),
      ) {
        Text(strings.cancelLabel)
      }
      Button(
        enabled = !submitting && !copyingImage,
        onClick = {
          if (title.isBlank()) {
            localError = strings.contentErrorMessage(ContentErrorCode.EMPTY_TITLE)
            return@Button
          }
          if (description.isBlank()) {
            localError = strings.contentErrorMessage(ContentErrorCode.EMPTY_BODY)
            return@Button
          }
          submitting = true
          localError = null
          scope.launch {
            val isAr = state.language == AppLanguage.AR
            val submittedDraft = pendingDraftPath
            val req =
              SaveAchievementRequest(
                centerId = state.activeCenterId,
                existingAchievementId = existing?.id,
                studentId = selectedStudentId,
                titleAr = if (isAr) title.trim() else existing?.title?.ar.orEmpty().ifBlank { title.trim() },
                titleTr = if (!isAr) title.trim() else existing?.title?.tr.orEmpty().ifBlank { title.trim() },
                recipientAr = if (isAr) recipient.trim() else existing?.recipient?.ar.orEmpty().ifBlank { recipient.trim() },
                recipientTr = if (!isAr) recipient.trim() else existing?.recipient?.tr.orEmpty().ifBlank { recipient.trim() },
                descriptionAr = if (isAr) description.trim() else existing?.description?.ar.orEmpty().ifBlank { description.trim() },
                descriptionTr = if (!isAr) description.trim() else existing?.description?.tr.orEmpty().ifBlank { description.trim() },
                discipline = discipline,
                publishedDateIso = publishedDateIso,
                isStudentEarned = selectedStudentId != null,
                imageUri = if (clearExistingImage) null else submittedDraft ?: imagePath,
                clearImage = clearExistingImage,
              )
            onSubmit(req)
              .onSuccess {
                pendingDraftPath = null
              }
              .onFailure { err ->
                // Clean up only the newly copied draft file; never touch the existing image.
                if (submittedDraft != null) {
                  AchievementImageStorage.deleteTempDraftFile(
                    context.filesDir,
                    state.activeCenterId,
                    submittedDraft,
                  )
                  pendingDraftPath = null
                  imagePath = existing?.imageUri
                  clearExistingImage = false
                }
                localError =
                  (err as? ContentOperationException)?.let { strings.contentErrorMessage(it.code) }
                    ?: err.message
              }
            submitting = false
          }
        },
        modifier = Modifier.minimumInteractiveComponentSize().testTag("achievement_form_submit_btn"),
      ) {
        Text(strings.saveLabel)
      }
    },
  ) {
    OutlinedTextField(
      value = title,
      onValueChange = {
        title = it
        localError = null
      },
      label = { Text(strings.achievementTitleLabel) },
      singleLine = true,
      modifier = Modifier.fillMaxWidth().testTag("achievement_title_input"),
    )
    Box(modifier = Modifier.fillMaxWidth()) {
      val selectedStudentName =
        state.students.firstOrNull { it.id == selectedStudentId }?.name?.get(state.language)
          ?: strings.academyWideAchievementOption
      OutlinedButton(
        onClick = { showStudentMenu = true },
        modifier = Modifier.fillMaxWidth().testTag("achievement_student_selector"),
      ) {
        Text("${strings.linkStudentOptionalLabel}: $selectedStudentName")
      }
      DropdownMenu(expanded = showStudentMenu, onDismissRequest = { showStudentMenu = false }) {
        DropdownMenuItem(
          text = { Text(strings.academyWideAchievementOption) },
          onClick = {
            selectedStudentId = null
            showStudentMenu = false
          },
        )
        state.students.filter { it.student.isActive }.forEach { stu ->
          DropdownMenuItem(
            text = { Text(stu.name.get(state.language)) },
            onClick = {
              selectedStudentId = stu.id
              if (recipient.isBlank()) {
                recipient = stu.name.get(state.language)
              }
              showStudentMenu = false
            },
          )
        }
      }
    }
    OutlinedTextField(
      value = recipient,
      onValueChange = { recipient = it },
      label = { Text(strings.achievementRecipientLabel) },
      singleLine = true,
      modifier = Modifier.fillMaxWidth().testTag("achievement_recipient_input"),
    )
    OutlinedTextField(
      value = description,
      onValueChange = {
        description = it
        localError = null
      },
      label = { Text(strings.achievementDescriptionLabel) },
      minLines = 3,
      modifier = Modifier.fillMaxWidth().testTag("achievement_description_input"),
    )
    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      listOf(
        CourseDiscipline.KICKBOXING to strings.disciplineKickboxing,
        CourseDiscipline.BOXING to strings.disciplineBoxing,
        CourseDiscipline.KIDS to strings.disciplineKids,
        CourseDiscipline.CONDITIONING to strings.disciplineConditioning,
      ).forEach { (disc, lbl) ->
        FilterChip(
          selected = discipline == disc,
          onClick = { discipline = disc },
          label = { Text(lbl) },
          modifier = Modifier.testTag("achievement_disc_${disc.name}"),
        )
      }
    }
    UnifiedDateField(
      valueIso = publishedDateIso,
      onDateSelected = { publishedDateIso = it },
      label = strings.publishedDateLabel,
      language = state.language,
      strings = strings,
      clearable = true,
      onClear = { publishedDateIso = "" },
      testTag = "achievement_date_input",
      modifier = Modifier.fillMaxWidth(),
    )
    // Optional Achievement Image (Android Photo Picker -> internal durable relative path)
    Column(
      modifier = Modifier.fillMaxWidth().testTag("achievement_image_section"),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Text(
        text = strings.achievementImageLabel,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface,
      )
      if (!imagePath.isNullOrBlank()) {
        AchievementImagePreview(
          centerId = state.activeCenterId,
          storedPath = imagePath,
          contentDescription = strings.achievementImageLabel,
          fallbackLabel = strings.achievementImageMissingFallback,
          modifier =
            Modifier.fillMaxWidth()
              .height(150.dp)
              .clip(MaterialTheme.shapes.medium)
              .testTag("achievement_form_image_preview"),
        )
      }
      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        OutlinedButton(
          enabled = !submitting && !copyingImage,
          onClick = {
            photoPickerLauncher.launch(
              PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
            )
          },
          modifier = Modifier.minimumInteractiveComponentSize().testTag("achievement_image_pick_btn"),
        ) {
          Icon(
            imageVector = Icons.Rounded.AddPhotoAlternate,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            if (imagePath.isNullOrBlank()) strings.attachAchievementImageAction
            else strings.changeAchievementImageAction,
          )
        }
        if (!imagePath.isNullOrBlank()) {
          TextButton(
            enabled = !submitting && !copyingImage,
            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            onClick = {
              val oldDraft = pendingDraftPath
              if (oldDraft != null) {
                AchievementImageStorage.deleteTempDraftFile(
                  context.filesDir,
                  state.activeCenterId,
                  oldDraft,
                )
                pendingDraftPath = null
              }
              imagePath = null
              clearExistingImage = existing?.imageUri != null
            },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("achievement_image_remove_btn"),
          ) {
            Icon(
              imageVector = Icons.Rounded.DeleteOutline,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(strings.removeAchievementImageAction)
          }
        }
      }
    }
    localError?.let { err ->
      Text(
        text = err,
        color = MaterialTheme.colorScheme.error,
        style = MaterialTheme.typography.bodySmall,
        modifier = Modifier.testTag("achievement_form_error"),
      )
    }
  }
}
