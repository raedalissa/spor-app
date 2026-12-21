package com.example.ui.screens.manager

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.LockReset
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.preferences.AppPreferencesRepository
import com.example.domain.CoachDeleteOutcome
import com.example.domain.CoachOperationException
import com.example.domain.PasswordSecurity
import com.example.domain.RegistrationValidator
import com.example.localization.AppStrings
import com.example.model.AppLanguage
import com.example.model.BilingualText
import com.example.model.Coach
import com.example.model.CoachAccountStatus
import com.example.model.CoachDocument
import com.example.model.CoachDocumentType
import com.example.model.CoachEvaluation
import com.example.model.CoachPaymentType
import com.example.model.CoachProfileDetails
import com.example.model.CoachRewardType
import com.example.model.ConversationStatus
import com.example.model.CourseDiscipline
import com.example.model.DirectConversation
import com.example.model.DirectMessage
import com.example.model.MessageErrorCode
import com.example.model.MessageException
import com.example.model.SessionActor
import com.example.model.Specialization
import com.example.model.SpecializationStatus
import com.example.model.UserRole
import com.example.ui.components.CoachAvatarBadge
import com.example.ui.components.CoachCvProfileSectionCard
import com.example.ui.components.CoachDocumentsSectionCard
import com.example.ui.components.CoachEvaluationsAndHistoryCard
import com.example.ui.components.CoachReportsGeneratorCard
import com.example.ui.components.ConversationThreadDialog
import com.example.ui.components.SafeFormDialog
import com.example.ui.components.SafeFullScreenModal
import com.example.ui.components.StatusBadge
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.ManageAccounts
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.WorkHistory
import com.example.domain.RegistrationDateCalculator
import com.example.ui.components.AthleticAvatarPickerBadge
import com.example.ui.components.AthleticGoldSaveButton
import com.example.ui.components.AthleticProfileBottomPdfBar
import com.example.ui.components.AthleticProfileCurvedHeader
import com.example.ui.components.AthleticProfileHeroSection
import com.example.ui.components.AthleticProfileKpiRow
import com.example.ui.components.AthleticProfileSectionRowCard
import com.example.ui.components.AthleticProfileSummaryCard
import com.example.ui.components.ProfileKpiStat
import com.example.ui.components.formatMoney
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.StatusAbsent
import com.example.ui.theme.StatusAbsentContainer
import com.example.ui.theme.StatusExpiring
import com.example.ui.theme.StatusExpiringContainer
import com.example.ui.theme.StatusPresent
import com.example.ui.theme.StatusPresentContainer
import com.example.ui.viewmodel.AcademyUiState
import com.example.ui.viewmodel.CoachViewModel
import kotlinx.coroutines.launch

@Composable
fun CoachesScreen(
  state: AcademyUiState,
  strings: AppStrings,
  coachViewModel: CoachViewModel,
  modifier: Modifier = Modifier,
  onOpenCoachFinance: ((String) -> Unit)? = null,
  onOpenDirectConversation: suspend (coachId: String) -> Result<DirectConversation> = {
    Result.failure(MessageException(MessageErrorCode.PERMISSION_DENIED))
  },
  onSendDirectReply: suspend (conversationId: String, body: String) -> Result<DirectMessage> = { _, _ ->
    Result.failure(MessageException(MessageErrorCode.PERMISSION_DENIED))
  },
  onUpdateConversationStatus: suspend (conversationId: String, status: ConversationStatus) -> Result<DirectConversation> = { _, _ ->
    Result.failure(MessageException(MessageErrorCode.PERMISSION_DENIED))
  },
  onSelectConversation: (String?) -> Unit = {},
  onEditDirectMessage: (suspend (String, String, String) -> Result<DirectMessage>)? = null,
  onDeleteDirectMessage: (suspend (String, String, String) -> Result<DirectMessage>)? = null,
  onSaveCoachProfileDetails: (suspend (CoachProfileDetails, String) -> Result<CoachProfileDetails>)? = null,
  onAddCoachDocument: (suspend (coachId: String, title: String, docType: CoachDocumentType, relativePath: String, mimeType: String, issueDateIso: String, notes: String) -> Result<CoachDocument>)? = null,
  onDeleteCoachDocument: (suspend (documentId: String, reason: String) -> Result<Unit>)? = null,
  onAddCoachEvaluation: (suspend (coachId: String, rating: Int, summary: String, strengths: String, improvements: String, evaluationDateIso: String) -> Result<CoachEvaluation>)? = null,
) {
  val scope = rememberCoroutineScope()
  val feedback by coachViewModel.feedback.collectAsStateWithLifecycle()
  var searchQuery by remember { mutableStateOf("") }
  var statusFilter by remember { mutableStateOf<CoachAccountStatus?>(null) }
  var showFormForCoach by remember { mutableStateOf<Coach?>(null) }
  var showCreateForm by remember { mutableStateOf(false) }
  var selectedCoachIdForDetail by remember { mutableStateOf<String?>(null) }
  var bannerMessage by remember { mutableStateOf<String?>(null) }

  val filteredCoaches =
    remember(state.coaches, searchQuery, statusFilter) {
      val q = searchQuery.trim().lowercase()
      state.coaches.filter { coach ->
        val matchesStatus = statusFilter == null || coach.status == statusFilter
        val matchesQuery =
          q.isEmpty() ||
            coach.name.ar.lowercase().contains(q) ||
            coach.name.tr.lowercase().contains(q) ||
            (coach.username?.lowercase()?.contains(q) == true) ||
            coach.phone.lowercase().contains(q)
        matchesStatus && matchesQuery
      }
    }

  val selectedDetailCoach =
    selectedCoachIdForDetail?.let { cid -> state.coaches.firstOrNull { it.coachId == cid } }

  Scaffold(
    modifier = modifier.fillMaxSize().testTag("coaches_screen"),
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    floatingActionButton = {
      if (state.permissions.canManageCoaches) {
        FloatingActionButton(
          onClick = { showCreateForm = true },
          containerColor = MaterialTheme.colorScheme.secondary,
          contentColor = MaterialTheme.colorScheme.onSecondary,
          modifier = Modifier.testTag("add_coach_fab"),
        ) {
          Icon(imageVector = Icons.Rounded.Add, contentDescription = strings.addCoachTitle)
        }
      }
    },
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(innerPadding).testTag("coaches_list"),
      contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 88.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      if (bannerMessage != null) {
        item {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = StatusPresentContainer,
            border = BorderStroke(1.dp, StatusPresent.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth().testTag("coach_feedback_banner"),
          ) {
            Text(
              text = bannerMessage.orEmpty(),
              style = MaterialTheme.typography.bodySmall,
              fontWeight = FontWeight.SemiBold,
              color = StatusPresent,
              modifier = Modifier.padding(12.dp),
            )
          }
        }
      }

      item {
        OutlinedTextField(
          value = searchQuery,
          onValueChange = { searchQuery = it },
          label = { Text(strings.searchHint) },
          leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("coaches_search_input"),
        )
      }

      item {
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          FilterChip(
            selected = statusFilter == null,
            onClick = { statusFilter = null },
            label = { Text("${strings.allLabel} (${state.coaches.size})") },
          )
          FilterChip(
            selected = statusFilter == CoachAccountStatus.ACTIVE,
            onClick = { statusFilter = CoachAccountStatus.ACTIVE },
            label = { Text(strings.coachStatusActive) },
          )
          FilterChip(
            selected = statusFilter == CoachAccountStatus.SUSPENDED,
            onClick = { statusFilter = CoachAccountStatus.SUSPENDED },
            label = { Text(strings.coachStatusSuspended) },
          )
          FilterChip(
            selected = statusFilter == CoachAccountStatus.ARCHIVED,
            onClick = { statusFilter = CoachAccountStatus.ARCHIVED },
            label = { Text(strings.coachStatusArchived) },
          )
        }
      }

      if (filteredCoaches.isEmpty()) {
        item {
          Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = strings.noCoachesYet,
              style = MaterialTheme.typography.bodyMedium,
              modifier = Modifier.padding(18.dp),
            )
          }
        }
      } else {
        items(filteredCoaches, key = { it.coachId }) { coach ->
          val assignedCourses = state.courses.count { it.course.coachId == coach.coachId }
          val assignedStudents =
            state.students.count { it.primaryCoach?.coachId == coach.coachId }
          CoachCard(
            coach = coach,
            assignedCoursesCount = assignedCourses,
            assignedStudentsCount = assignedStudents,
            state = state,
            strings = strings,
            onClick = { selectedCoachIdForDetail = coach.coachId },
          )
        }
      }
    }
  }

  if (showCreateForm || showFormForCoach != null) {
    CoachFormDialog(
      existingCoach = showFormForCoach,
      state = state,
      availableSpecializations = state.specializations,
      language = state.language,
      strings = strings,
      isSubmitting = feedback.submitting,
      onDismiss = {
        coachViewModel.clearFeedback()
        showCreateForm = false
        showFormForCoach = null
      },
      onSaveCoachProfileDetails = onSaveCoachProfileDetails,
      onAddCoachDocument = onAddCoachDocument,
      onDeleteCoachDocument = onDeleteCoachDocument,
      onAddCoachEvaluation = onAddCoachEvaluation,
      onSubmit = { form ->
        scope.launch {
          val actor =
            SessionActor(
              userId = state.activeUserId,
              role = state.currentRole,
              centerId = state.activeCenterId,
              linkedEntityId = state.activeUser?.linkedEntityId,
              displayName = state.activeUser?.displayName?.get(state.language).orEmpty(),
            )
          val res =
            if (showFormForCoach == null) {
              coachViewModel.createCoach(
                actor = actor,
                centerId = state.activeCenterId,
                name = BilingualText(form.nameAr.trim(), form.nameTr.trim().ifBlank { form.nameAr.trim() }),
                username = form.username.trim(),
                rawPassword = form.password,
                specialty = form.specialty,
                phone = form.phone.trim(),
                photoUri = form.photoUri,
                email = form.email.trim().ifBlank { null },
                nationalId = form.nationalId.trim().ifBlank { null },
                notes = form.notes.trim(),
                mustChangePassword = form.mustChangePassword,
                specializationIds = form.specializationIds,
                inlineSpecializationNames = form.inlineSpecializationNames,
              )
            } else {
              val target = showFormForCoach!!
              coachViewModel.updateCoach(
                actor = actor,
                centerId = state.activeCenterId,
                coachId = target.coachId,
                name = BilingualText(form.nameAr.trim(), form.nameTr.trim().ifBlank { form.nameAr.trim() }),
                username = form.username.trim(),
                specialty = form.specialty,
                phone = form.phone.trim(),
                photoUri = form.photoUri,
                email = form.email.trim().ifBlank { null },
                nationalId = form.nationalId.trim().ifBlank { null },
                notes = form.notes.trim(),
                newPassword = form.password.takeIf { it.isNotBlank() },
                forcePasswordChangeOnReset = form.mustChangePassword,
                specializationIds = form.specializationIds,
                inlineSpecializationNames = form.inlineSpecializationNames,
                clearPhoto = form.clearPhoto,
              )
            }
          res.fold(
            onSuccess = {
              bannerMessage = strings.coachSavedSuccess
              showCreateForm = false
              showFormForCoach = null
            },
            onFailure = {},
          )
        }
      },
      externalError = feedback.error?.let { strings.coachErrorMessage(it) },
    )
  }

  if (selectedDetailCoach != null) {
    CoachDetailModal(
      coach = selectedDetailCoach,
      state = state,
      strings = strings,
      onEdit = {
        selectedCoachIdForDetail = null
        showFormForCoach = selectedDetailCoach
      },
      onOpenCoachFinance =
        if (onOpenCoachFinance != null) {
          { cid ->
            selectedCoachIdForDetail = null
            onOpenCoachFinance(cid)
          }
        } else {
          null
        },
      onSetStatus = { newStatus ->
        scope.launch {
          val actor =
            SessionActor(
              userId = state.activeUserId,
              role = state.currentRole,
              centerId = state.activeCenterId,
              linkedEntityId = state.activeUser?.linkedEntityId,
              displayName = state.activeUser?.displayName?.get(state.language).orEmpty(),
            )
          coachViewModel.setCoachStatus(
            actor = actor,
            centerId = state.activeCenterId,
            coachId = selectedDetailCoach.coachId,
            status = newStatus,
          ).onSuccess {
            bannerMessage = strings.coachSavedSuccess
          }
        }
      },
      onResetPassword = { newPwd, forceChange ->
        scope.launch {
          val actor =
            SessionActor(
              userId = state.activeUserId,
              role = state.currentRole,
              centerId = state.activeCenterId,
              linkedEntityId = state.activeUser?.linkedEntityId,
              displayName = state.activeUser?.displayName?.get(state.language).orEmpty(),
            )
          coachViewModel.resetCoachPassword(
            actor = actor,
            centerId = state.activeCenterId,
            coachId = selectedDetailCoach.coachId,
            newPassword = newPwd,
            forceChange = forceChange,
          ).onSuccess {
            bannerMessage = strings.coachSavedSuccess
          }
        }
      },
      onDeleteSafe = {
        scope.launch {
          val actor =
            SessionActor(
              userId = state.activeUserId,
              role = state.currentRole,
              centerId = state.activeCenterId,
              linkedEntityId = state.activeUser?.linkedEntityId,
              displayName = state.activeUser?.displayName?.get(state.language).orEmpty(),
            )
          coachViewModel.deleteCoachSafe(
            actor = actor,
            centerId = state.activeCenterId,
            coachId = selectedDetailCoach.coachId,
          ).onSuccess { outcome ->
            bannerMessage =
              if (outcome == CoachDeleteOutcome.DELETED) strings.coachDeletedSuccess
              else strings.coachArchivedInsteadNotice
            if (outcome == CoachDeleteOutcome.DELETED) {
              selectedCoachIdForDetail = null
            }
          }
        }
      },
      onDismiss = { selectedCoachIdForDetail = null },
      onOpenDirectConversation = onOpenDirectConversation,
      onSendDirectReply = onSendDirectReply,
      onUpdateConversationStatus = onUpdateConversationStatus,
      onSelectConversation = onSelectConversation,
      onEditDirectMessage = onEditDirectMessage,
      onDeleteDirectMessage = onDeleteDirectMessage,
      onSaveCoachProfileDetails = onSaveCoachProfileDetails,
      onAddCoachDocument = onAddCoachDocument,
      onDeleteCoachDocument = onDeleteCoachDocument,
      onAddCoachEvaluation = onAddCoachEvaluation,
    )
  }
}

@Composable
private fun CoachCard(
  coach: Coach,
  assignedCoursesCount: Int,
  assignedStudentsCount: Int,
  state: AcademyUiState,
  strings: AppStrings,
  onClick: () -> Unit,
) {
  val (statusText, statusColor, statusBg) =
    when (coach.status) {
      CoachAccountStatus.ACTIVE -> Triple(strings.coachStatusActive, StatusPresent, StatusPresentContainer)
      CoachAccountStatus.SUSPENDED -> Triple(strings.coachStatusSuspended, StatusExpiring, StatusExpiringContainer)
      CoachAccountStatus.ARCHIVED -> Triple(strings.coachStatusArchived, StatusAbsent, StatusAbsentContainer)
    }
  val specialtyLabel =
    if (coach.specializations.isNotEmpty()) {
      coach.specializations.joinToString(" • ") { it.name.get(state.language) }
    } else {
      when (coach.specialty) {
        CourseDiscipline.KICKBOXING -> strings.disciplineKickboxing
        CourseDiscipline.BOXING -> strings.disciplineBoxing
        CourseDiscipline.KIDS -> strings.disciplineKids
        CourseDiscipline.CONDITIONING -> strings.disciplineConditioning
      }
    }

  Card(
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
    modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).testTag("coach_card_${coach.coachId}"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      CoachAvatarBadge(coach = coach, size = 54.dp)
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
          text = coach.name.get(state.language),
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = specialtyLabel,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = "${strings.coachLinkedCoursesTitle}: $assignedCoursesCount • ${strings.studentsCountLabel}: $assignedStudentsCount",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.primary,
        )
      }
      StatusBadge(text = statusText, textColor = statusColor, backgroundColor = statusBg)
    }
  }
}

private data class CoachFormInput(
  val nameAr: String,
  val nameTr: String,
  val username: String,
  val password: String,
  val specialty: CourseDiscipline,
  val specializationIds: List<String>,
  val inlineSpecializationNames: List<String>,
  val phone: String,
  val email: String,
  val nationalId: String,
  val notes: String,
  val photoUri: String?,
  val mustChangePassword: Boolean,
  val clearPhoto: Boolean = false,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CoachFormDialog(
  existingCoach: Coach?,
  state: AcademyUiState,
  availableSpecializations: List<Specialization>,
  language: AppLanguage,
  strings: AppStrings,
  isSubmitting: Boolean,
  externalError: String?,
  onDismiss: () -> Unit,
  onSaveCoachProfileDetails: (suspend (CoachProfileDetails, String) -> Result<CoachProfileDetails>)? = null,
  onAddCoachDocument: (suspend (coachId: String, title: String, docType: CoachDocumentType, relativePath: String, mimeType: String, issueDateIso: String, notes: String) -> Result<CoachDocument>)? = null,
  onDeleteCoachDocument: (suspend (documentId: String, reason: String) -> Result<Unit>)? = null,
  onAddCoachEvaluation: (suspend (coachId: String, rating: Int, summary: String, strengths: String, improvements: String, evaluationDateIso: String) -> Result<CoachEvaluation>)? = null,
  onSubmit: (CoachFormInput) -> Unit,
) {
  val isAr = language == AppLanguage.AR
  val context = LocalContext.current
  val formScope = rememberCoroutineScope()
  var nameAr by remember(existingCoach?.coachId) { mutableStateOf(existingCoach?.name?.ar.orEmpty()) }
  var nameTr by remember(existingCoach?.coachId) { mutableStateOf(existingCoach?.name?.tr.orEmpty()) }
  var username by remember(existingCoach?.coachId) { mutableStateOf(existingCoach?.username.orEmpty()) }
  var password by remember(existingCoach?.coachId) { mutableStateOf("") }
  var passwordVisible by remember(existingCoach?.coachId) { mutableStateOf(true) }
  var specialty by remember(existingCoach?.coachId) { mutableStateOf(existingCoach?.specialty ?: CourseDiscipline.KICKBOXING) }
  var selectedSpecIds by remember(existingCoach?.coachId, availableSpecializations) {
    mutableStateOf(
      existingCoach?.specializationIds?.takeIf { it.isNotEmpty() }?.toSet()
        ?: availableSpecializations.firstOrNull {
          it.status == SpecializationStatus.ACTIVE && it.legacyDiscipline == (existingCoach?.specialty ?: CourseDiscipline.KICKBOXING)
        }?.specializationId?.let { setOf(it) }
        ?: emptySet(),
    )
  }
  var inlineSpecInput by remember { mutableStateOf("") }
  var pendingInlineSpecs by remember(existingCoach?.coachId) { mutableStateOf<List<String>>(emptyList()) }
  var phone by remember(existingCoach?.coachId) { mutableStateOf(existingCoach?.phone.orEmpty()) }
  var email by remember(existingCoach?.coachId) { mutableStateOf(existingCoach?.email.orEmpty()) }
  var nationalId by remember(existingCoach?.coachId) { mutableStateOf(existingCoach?.nationalId.orEmpty()) }
  var notes by remember(existingCoach?.coachId) { mutableStateOf(existingCoach?.notes.orEmpty()) }
  var photoUri by remember(existingCoach?.coachId) { mutableStateOf(existingCoach?.photoUri) }
  var photoRemoved by remember(existingCoach?.coachId) { mutableStateOf(false) }
  var mustChangePassword by remember(existingCoach?.coachId) { mutableStateOf(true) }
  var localError by remember { mutableStateOf<String?>(null) }
  var expandedEditSection by remember { mutableStateOf<String?>(null) }

  val visibleSpecializations =
    remember(availableSpecializations, existingCoach) {
      val linkedIds = existingCoach?.specializationIds?.toSet() ?: emptySet()
      availableSpecializations.filter {
        it.status == SpecializationStatus.ACTIVE || it.specializationId in linkedIds
      }
    }

  val photoLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.PickVisualMedia(),
      onResult = { uri ->
        if (uri != null) {
          formScope.launch {
            val savedPath =
              AppPreferencesRepository.persistCoachPhotoToInternalStorage(
                context = context,
                uriString = uri.toString(),
                coachIdHint = existingCoach?.coachId ?: username.ifBlank { "coach" },
                centerId = state.activeCenterId,
              )
            if (!savedPath.isNullOrBlank()) {
              photoUri = savedPath
              photoRemoved = false
            }
          }
        }
      },
    )

  fun submitForm() {
    localError = null
    val allInline =
      (pendingInlineSpecs + inlineSpecInput.trim())
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .distinct()
    val firstMatchedDisc =
      availableSpecializations
        .firstOrNull { it.specializationId in selectedSpecIds }
        ?.legacyDiscipline ?: specialty
    when {
      nameAr.isBlank() -> localError = strings.requiredFieldHint
      username.trim().length < 3 || username.any { it.isWhitespace() } ->
        localError = strings.usernameRequiredError
      existingCoach == null && !PasswordSecurity.isValidPassword(password) ->
        localError = strings.passwordFormatError
      existingCoach != null && password.isNotBlank() && !PasswordSecurity.isValidPassword(password) ->
        localError = strings.passwordFormatError
      else ->
        onSubmit(
          CoachFormInput(
            nameAr = nameAr,
            nameTr = nameTr,
            username = username,
            password = password,
            specialty = firstMatchedDisc,
            specializationIds = selectedSpecIds.toList(),
            inlineSpecializationNames = allInline,
            phone = phone,
            email = email,
            nationalId = nationalId,
            notes = notes,
            photoUri =
              if (photoRemoved) null
              else photoUri?.takeIf { it.isNotBlank() } ?: existingCoach?.photoUri,
            mustChangePassword = mustChangePassword,
            clearPhoto = photoRemoved,
          ),
        )
    }
  }

  val existingDetails =
    existingCoach?.let { ec -> state.coachProfiles.firstOrNull { it.coachId == ec.coachId } }
  val existingDocs =
    existingCoach?.let { ec -> state.coachDocuments.filter { it.coachId == ec.coachId } }.orEmpty()
  val existingEvals =
    existingCoach?.let { ec -> state.coachEvaluations.filter { it.coachId == ec.coachId } }.orEmpty()
  val existingAssignments =
    existingCoach?.let { ec ->
      state.coachAssignmentHistory.filter { it.newCoachId == ec.coachId || it.previousCoachId == ec.coachId }
    }.orEmpty()
  val existingAudits =
    existingCoach?.let { ec -> state.coachProfileAuditLogs.filter { it.coachId == ec.coachId } }.orEmpty()
  val existingCourses =
    existingCoach?.let { ec -> state.courses.filter { it.course.coachId == ec.coachId } }.orEmpty()
  val existingGroups =
    existingCoach?.let { ec -> state.groups.filter { it.coachId == ec.coachId } }.orEmpty()

  SafeFullScreenModal(
    onDismissRequest = onDismiss,
    maxWidth = 720.dp,
    fillHeight = true,
  ) {
    Scaffold(
      modifier = Modifier.fillMaxSize(),
      containerColor = MaterialTheme.colorScheme.background,
      contentWindowInsets = WindowInsets(0, 0, 0, 0),
      topBar = {
        AthleticProfileCurvedHeader(
          title = if (existingCoach == null) strings.addCoachTitle else strings.editCoachTitle,
          navigationIcon = Icons.Rounded.Home,
          navigationContentDescription = strings.closeLabel,
          onNavigationClick = onDismiss,
        )
      },
      bottomBar = {
        Surface(
          color = MaterialTheme.colorScheme.surface,
          shadowElevation = 8.dp,
        ) {
          Column(
            modifier =
              Modifier.fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            AthleticGoldSaveButton(
              text =
                if (isSubmitting) strings.savingLabel
                else if (isAr) "حفظ التغييرات"
                else strings.saveLabel,
              enabled = !isSubmitting,
              icon = Icons.Rounded.Check,
              onClick = { submitForm() },
              modifier = Modifier.testTag("coach_form_submit_btn"),
            )
          }
        }
      },
    ) { innerPadding ->
      Column(
        modifier =
          Modifier.fillMaxSize()
            .padding(innerPadding)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        val shownError = localError ?: externalError
        if (shownError != null) {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = StatusAbsentContainer,
            border = BorderStroke(1.dp, StatusAbsent.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth().testTag("coach_form_error"),
          ) {
            Row(
              modifier = Modifier.padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = StatusAbsent)
              Text(text = shownError, style = MaterialTheme.typography.bodySmall, color = StatusAbsent)
            }
          }
        }

        // Personal Info Card matching reference right screen
        Card(
          shape = RoundedCornerShape(20.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.25f)),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.ManageAccounts,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = if (isAr) "المعلومات الشخصية" else "Kişisel Bilgiler",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.Top,
              horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                AthleticAvatarPickerBadge(
                  photoUri = photoUri,
                  displayName = nameAr.ifBlank { nameTr }.ifBlank { "C" },
                  changePhotoLabel = if (isAr) "تغيير الصورة" else strings.pickCoachPhoto,
                  cameraIcon = Icons.Rounded.PhotoCamera,
                  onPickClick = {
                    photoLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                  },
                  buttonTestTag = "pick_coach_photo_btn",
                )
                if (!photoUri.isNullOrBlank()) {
                  TextButton(
                    onClick = {
                      photoUri = null
                      photoRemoved = true
                    },
                  ) {
                    Text(strings.removePhotoLabel, style = MaterialTheme.typography.labelSmall)
                  }
                }
              }

              Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                OutlinedTextField(
                  value = nameAr,
                  onValueChange = { nameAr = it },
                  label = { Text("${strings.fullNameLabel} (AR)") },
                  singleLine = true,
                  modifier = Modifier.fillMaxWidth().testTag("coach_name_ar_input"),
                )
                OutlinedTextField(
                  value = nameTr,
                  onValueChange = { nameTr = it },
                  label = { Text("${strings.fullNameLabel} (TR)") },
                  singleLine = true,
                  modifier = Modifier.fillMaxWidth().testTag("coach_name_tr_input"),
                )
              }
            }

            OutlinedTextField(
              value = username,
              onValueChange = { username = it.filter { ch -> !ch.isWhitespace() } },
              label = { Text(strings.coachUsernameLabel) },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("coach_username_input"),
            )
            OutlinedTextField(
              value = password,
              onValueChange = { password = it },
              label = {
                Text(if (existingCoach == null) strings.temporaryPasswordLabel else strings.optionalNewPasswordLabel)
              },
              visualTransformation =
                if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
              trailingIcon = {
                IconButton(
                  onClick = { passwordVisible = !passwordVisible },
                  modifier = Modifier.testTag("coach_password_visibility_toggle"),
                ) {
                  Icon(
                    imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                    contentDescription =
                      if (passwordVisible) strings.hidePasswordContentDesc
                      else strings.showPasswordContentDesc,
                  )
                }
              },
              keyboardOptions =
                KeyboardOptions(
                  keyboardType = if (passwordVisible) KeyboardType.Text else KeyboardType.Password,
                ),
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("coach_password_input"),
            )
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = strings.coachMustChangePasswordLabel,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.weight(1f),
              )
              Switch(checked = mustChangePassword, onCheckedChange = { mustChangePassword = it })
            }

            Text(text = strings.specializationsTitle, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            if (visibleSpecializations.isNotEmpty() || pendingInlineSpecs.isNotEmpty()) {
              FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                visibleSpecializations.forEach { spec ->
                  val isSelected = spec.specializationId in selectedSpecIds
                  val isArchived = spec.status == SpecializationStatus.ARCHIVED
                  FilterChip(
                    selected = isSelected,
                    onClick = {
                      if (!isArchived || isSelected) {
                        selectedSpecIds =
                          if (isSelected) selectedSpecIds - spec.specializationId
                          else selectedSpecIds + spec.specializationId
                        if (spec.legacyDiscipline != null && spec.specializationId !in selectedSpecIds) {
                          specialty = spec.legacyDiscipline
                        }
                      }
                    },
                    label = {
                      Text(
                        if (isArchived) "${spec.name.get(language)} (${strings.specializationArchivedLabel})"
                        else spec.name.get(language),
                      )
                    },
                    modifier = Modifier.testTag("coach_spec_chip_${spec.specializationId}"),
                  )
                }
                pendingInlineSpecs.forEach { inlineName ->
                  FilterChip(
                    selected = true,
                    onClick = { pendingInlineSpecs = pendingInlineSpecs - inlineName },
                    label = { Text(inlineName) },
                  )
                }
              }
            } else {
              FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                  CourseDiscipline.KICKBOXING to strings.disciplineKickboxing,
                  CourseDiscipline.BOXING to strings.disciplineBoxing,
                  CourseDiscipline.KIDS to strings.disciplineKids,
                  CourseDiscipline.CONDITIONING to strings.disciplineConditioning,
                ).forEach { (disc, label) ->
                  FilterChip(
                    selected = specialty == disc,
                    onClick = { specialty = disc },
                    label = { Text(label) },
                  )
                }
              }
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              OutlinedTextField(
                value = inlineSpecInput,
                onValueChange = { inlineSpecInput = it },
                label = { Text(strings.addSpecializationHint) },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("coach_inline_spec_input"),
              )
              OutlinedButton(
                onClick = {
                  val trimmed = inlineSpecInput.trim()
                  if (trimmed.isNotEmpty() && trimmed !in pendingInlineSpecs) {
                    pendingInlineSpecs = pendingInlineSpecs + trimmed
                    inlineSpecInput = ""
                  }
                },
                modifier = Modifier.minimumInteractiveComponentSize().testTag("coach_inline_spec_add_btn"),
              ) {
                Text(strings.addSpecializationInlineAction)
              }
            }

            OutlinedTextField(
              value = phone,
              onValueChange = { phone = RegistrationValidator.filterDigits(it, 11) },
              label = { Text(strings.phoneLabel) },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("coach_phone_input"),
            )
            if (existingCoach != null) {
              OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text(strings.coachEmailOptionalLabel) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
              )
              OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text(strings.coachNotesLabel) },
                maxLines = 3,
                modifier = Modifier.fillMaxWidth(),
              )
            }
          }
        }

        // Structured expandable section rows matching reference right screen (Edit existing coach)
        if (existingCoach != null) {
          val cvFieldsCount =
            existingDetails?.let { d ->
              listOf(d.qualifications, d.certifications, d.completedCourses, d.experience, d.achievements, d.skills)
                .count { it.isNotBlank() }
            } ?: 0
          AthleticProfileSectionRowCard(
            icon = Icons.Rounded.School,
            title = if (isAr) "السيرة الذاتية والمؤهلات" else "Özgeçmiş ve Nitelikler",
            subtitle = if (isAr) "إدارة الخبرات والمؤهلات" else "Deneyim ve nitelikleri yönet",
            countBadgeText = if (cvFieldsCount > 0) "$cvFieldsCount" else null,
            expanded = expandedEditSection == "cv",
            onToggleOrClick = { expandedEditSection = if (expandedEditSection == "cv") null else "cv" },
          ) {
            CoachCvProfileSectionCard(
              coach = existingCoach,
              details = existingDetails,
              strings = strings,
              isReadOnly = !state.permissions.canManageCoaches,
              onSaveProfileDetails = onSaveCoachProfileDetails,
            )
          }

          AthleticProfileSectionRowCard(
            icon = Icons.Rounded.WorkHistory,
            title = if (isAr) "الخبرات والإنجازات والتقييمات" else "Deneyim, Başarılar ve Değerlendirme",
            subtitle = if (isAr) "الخبرات والإنجازات المهنية" else "Mesleki geçmiş ve değerlendirmeler",
            countBadgeText = if (existingEvals.isNotEmpty()) "${existingEvals.size}" else null,
            expanded = expandedEditSection == "evals",
            onToggleOrClick = { expandedEditSection = if (expandedEditSection == "evals") null else "evals" },
          ) {
            CoachEvaluationsAndHistoryCard(
              coachId = existingCoach.coachId,
              evaluations = existingEvals,
              assignmentHistory = existingAssignments,
              auditLogs = existingAudits,
              isReadOnly = !state.permissions.canManageCoaches,
              strings = strings,
              onAddEvaluation = onAddCoachEvaluation,
            )
          }

          AthleticProfileSectionRowCard(
            icon = Icons.Rounded.CalendarMonth,
            title = if (isAr) "الدورات والمجموعات" else "Kurslar ve Gruplar",
            subtitle = if (isAr) "الدورات والمجموعات التدريبية" else "Atanan eğitim grupları",
            countBadgeText =
              if (existingCourses.isNotEmpty() || existingGroups.isNotEmpty()) {
                "${existingCourses.size + existingGroups.size}"
              } else {
                null
              },
            expanded = expandedEditSection == "courses",
            onToggleOrClick = { expandedEditSection = if (expandedEditSection == "courses") null else "courses" },
          ) {
            if (existingCourses.isEmpty()) {
              Text(
                text = if (isAr) "لا توجد دورات مسندة حالياً" else "Henüz atanmış kurs yok",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            } else {
              existingCourses.forEach { course ->
                Text(
                  text = "• ${course.title.get(language)} (${course.activeEnrolledCount}/${course.capacity})",
                  style = MaterialTheme.typography.bodySmall,
                )
              }
            }
          }

          AthleticProfileSectionRowCard(
            icon = Icons.Rounded.FolderOpen,
            title = strings.coachDocumentsTitle,
            subtitle = if (isAr) "الشهادات والوثائق الرسمية" else "Resmi belgeler ve sertifikalar",
            countBadgeText = if (existingDocs.isNotEmpty()) "${existingDocs.size}" else null,
            expanded = expandedEditSection == "docs",
            onToggleOrClick = { expandedEditSection = if (expandedEditSection == "docs") null else "docs" },
          ) {
            CoachDocumentsSectionCard(
              coach = existingCoach,
              centerId = state.activeCenterId,
              documents = existingDocs,
              strings = strings,
              isReadOnly = !state.permissions.canManageCoaches,
              onAddDocument = onAddCoachDocument,
              onDeleteDocument = onDeleteCoachDocument,
            )
          }
        }

        TextButton(
          onClick = onDismiss,
          modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
        ) {
          Text(strings.cancelLabel)
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CoachDetailModal(
  coach: Coach,
  state: AcademyUiState,
  strings: AppStrings,
  onEdit: () -> Unit,
  onSetStatus: (CoachAccountStatus) -> Unit,
  onResetPassword: (String, Boolean) -> Unit,
  onDeleteSafe: () -> Unit,
  onDismiss: () -> Unit,
  onOpenCoachFinance: ((String) -> Unit)? = null,
  onOpenDirectConversation: suspend (coachId: String) -> Result<DirectConversation> = {
    Result.failure(MessageException(MessageErrorCode.PERMISSION_DENIED))
  },
  onSendDirectReply: suspend (conversationId: String, body: String) -> Result<DirectMessage> = { _, _ ->
    Result.failure(MessageException(MessageErrorCode.PERMISSION_DENIED))
  },
  onUpdateConversationStatus: suspend (conversationId: String, status: ConversationStatus) -> Result<DirectConversation> = { _, _ ->
    Result.failure(MessageException(MessageErrorCode.PERMISSION_DENIED))
  },
  onSelectConversation: (String?) -> Unit = {},
  onEditDirectMessage: (suspend (String, String, String) -> Result<DirectMessage>)? = null,
  onDeleteDirectMessage: (suspend (String, String, String) -> Result<DirectMessage>)? = null,
  onSaveCoachProfileDetails: (suspend (CoachProfileDetails, String) -> Result<CoachProfileDetails>)? = null,
  onAddCoachDocument: (suspend (coachId: String, title: String, docType: CoachDocumentType, relativePath: String, mimeType: String, issueDateIso: String, notes: String) -> Result<CoachDocument>)? = null,
  onDeleteCoachDocument: (suspend (documentId: String, reason: String) -> Result<Unit>)? = null,
  onAddCoachEvaluation: (suspend (coachId: String, rating: Int, summary: String, strengths: String, improvements: String, evaluationDateIso: String) -> Result<CoachEvaluation>)? = null,
) {
  var showResetPwdDialog by remember { mutableStateOf(false) }
  var showDeleteConfirm by remember { mutableStateOf(false) }
  var resetPwdText by remember { mutableStateOf("") }
  var resetForceChange by remember { mutableStateOf(true) }
  var activeDirectConversation by remember { mutableStateOf<DirectConversation?>(null) }
  var isOpeningConversation by remember { mutableStateOf(false) }
  var directMessageError by remember { mutableStateOf<String?>(null) }
  val directScope = rememberCoroutineScope()

  val linkedCourses = state.courses.filter { it.course.coachId == coach.coachId }
  val linkedGroups = state.groups.filter { it.coachId == coach.coachId }
  val linkedSessions = state.schedule.filter { it.session.coachId == coach.coachId }
  val linkedCourseIds = remember(linkedCourses, linkedGroups) {
    (linkedCourses.map { it.id } + linkedGroups.map { it.courseId }).toSet()
  }
  val linkedGroupIds = remember(linkedGroups) { linkedGroups.map { it.groupId }.toSet() }
  val linkedEnrolledStudentIds = remember(state.enrollments, linkedCourseIds, linkedGroupIds) {
    state.enrollments.filter { it.courseId in linkedCourseIds || it.groupId in linkedGroupIds }.map { it.studentId }.toSet()
  }
  val linkedStudents = remember(state.students, coach.coachId, linkedEnrolledStudentIds) {
    state.students.filter { it.primaryCoach?.coachId == coach.coachId || it.id in linkedEnrolledStudentIds }
  }
  val coachProfileDetails = remember(state.coachProfiles, coach.coachId) {
    state.coachProfiles.firstOrNull { it.coachId == coach.coachId }
  }
  val coachDocs = remember(state.coachDocuments, coach.coachId) {
    state.coachDocuments.filter { it.coachId == coach.coachId }
  }
  val coachEvaluations = remember(state.coachEvaluations, coach.coachId) {
    state.coachEvaluations.filter { it.coachId == coach.coachId }
  }
  val coachAssignments = remember(state.coachAssignmentHistory, coach.coachId) {
    state.coachAssignmentHistory.filter { it.newCoachId == coach.coachId || it.previousCoachId == coach.coachId }
  }
  val coachAudits = remember(state.coachProfileAuditLogs, coach.coachId) {
    state.coachProfileAuditLogs.filter { it.coachId == coach.coachId }
  }

  val (statusText, statusColor, statusBg) =
    when (coach.status) {
      CoachAccountStatus.ACTIVE -> Triple(strings.coachStatusActive, StatusPresent, StatusPresentContainer)
      CoachAccountStatus.SUSPENDED -> Triple(strings.coachStatusSuspended, StatusExpiring, StatusExpiringContainer)
      CoachAccountStatus.ARCHIVED -> Triple(strings.coachStatusArchived, StatusAbsent, StatusAbsentContainer)
    }

  val isAr = state.language == AppLanguage.AR
  var bioExpanded by remember { mutableStateOf(false) }
  var expandedSection by remember { mutableStateOf<String?>("courses") }
  val listState = rememberLazyListState()
  val issueDateIso = remember { RegistrationDateCalculator.todayIso() }
  val specialtySubtitle =
    if (coach.specializations.isNotEmpty()) {
      coach.specializations.joinToString(" • ") { it.name.get(state.language) }
    } else {
      when (coach.specialty) {
        CourseDiscipline.KICKBOXING -> strings.disciplineKickboxing
        CourseDiscipline.BOXING -> strings.disciplineBoxing
        CourseDiscipline.KIDS -> strings.disciplineKids
        CourseDiscipline.CONDITIONING -> strings.disciplineConditioning
      }
    }
  val pdfSectionIndex = if (state.permissions.canViewFinance) 10 else 9

  SafeFullScreenModal(
    onDismissRequest = {
      activeDirectConversation = null
      onSelectConversation(null)
      onDismiss()
    },
    maxWidth = 720.dp,
    fillHeight = true,
  ) {
    Scaffold(
      modifier = Modifier.fillMaxSize().testTag("coach_detail_modal_${coach.coachId}"),
      containerColor = MaterialTheme.colorScheme.background,
      contentWindowInsets = WindowInsets(0, 0, 0, 0),
      topBar = {
        AthleticProfileCurvedHeader(
          title = strings.coachDetailsTitle,
          navigationIcon = Icons.AutoMirrored.Rounded.ArrowBack,
          navigationContentDescription = strings.closeLabel,
          onNavigationClick = onDismiss,
        )
      },
      bottomBar = {
        AthleticProfileBottomPdfBar(
          issueDateIso = issueDateIso,
          issueDateLabel = if (isAr) "تاريخ الإصدار" else "Tarih",
          exportLabel = if (isAr) "تصدير تقرير PDF" else "PDF Rapor",
          onExportClick = {
            expandedSection = "pdf"
            directScope.launch { listState.animateScrollToItem(pdfSectionIndex) }
          },
          testTag = "coach_detail_bottom_pdf_bar",
        )
      },
    ) { innerPadding ->
      LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize().padding(innerPadding),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        item {
          val contactBits =
            listOfNotNull(
              coach.phone.takeIf { it.isNotBlank() },
              coach.email?.takeIf { it.isNotBlank() },
            ).joinToString(" • ")

          AthleticProfileHeroSection(
            name = coach.name.get(state.language),
            subtitle = specialtySubtitle,
            secondaryIdText = contactBits.ifBlank { null },
            statusText = statusText,
            statusColor = statusColor,
            statusBackground = statusBg,
            photoUri = coach.photoUri,
            avatarTestTag = "coach_detail_avatar",
            isReadOnly = !state.permissions.canManageCoaches,
            readOnlyBadgeText = strings.readOnlyViewBadge,
            editButtonText = if (isAr) "تعديل الملف" else strings.editActionShort,
            editButtonTestTag = "coach_detail_edit_btn",
            onEditClick = if (state.permissions.canManageCoaches) onEdit else null,
            inlineActionBesideEdit =
              if (state.currentRole == UserRole.MANAGER && state.permissions.canSendMessages) {
                {
                  Button(
                    onClick = {
                      if (isOpeningConversation) return@Button
                      isOpeningConversation = true
                      directMessageError = null
                      directScope.launch {
                        onOpenDirectConversation(coach.coachId)
                          .onSuccess { conv ->
                            activeDirectConversation = conv
                            isOpeningConversation = false
                          }
                          .onFailure { err ->
                            isOpeningConversation = false
                            directMessageError =
                              (err as? MessageException)?.let { strings.messageErrorMessage(it.code) }
                                ?: err.message
                          }
                      }
                    },
                    enabled = !isOpeningConversation,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier =
                      Modifier.weight(1f)
                        .heightIn(min = 48.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("coach_profile_send_message_btn"),
                  ) {
                    if (isOpeningConversation) {
                      CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                      )
                    } else {
                      Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Chat,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                      )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                      text = strings.sendDirectMessageAction,
                      style = MaterialTheme.typography.labelLarge,
                      fontWeight = FontWeight.Bold,
                    )
                  }
                }
              } else {
                null
              },
            footerContent =
              if (directMessageError != null) {
                {
                  Text(
                    text = directMessageError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.testTag("coach_profile_message_error"),
                  )
                }
              } else {
                null
              },
          )
        }

        // Reliable Room-backed KPIs ONLY (never invent fake years of experience or misleading zeros)
        item {
          val kpis =
            buildList {
              if (linkedStudents.isNotEmpty() || linkedCourses.isNotEmpty()) {
                add(
                  ProfileKpiStat(
                    icon = Icons.Rounded.Groups,
                    value = linkedStudents.size.toString(),
                    label = strings.coachLinkedStudentsTitle,
                    accentColor = GoldPrimary,
                  ),
                )
              }
              if (linkedGroups.isNotEmpty()) {
                add(
                  ProfileKpiStat(
                    icon = Icons.Rounded.FitnessCenter,
                    value = linkedGroups.size.toString(),
                    label = strings.groupLabel,
                    accentColor = GoldPrimary,
                  ),
                )
              }
              if (linkedCourses.isNotEmpty()) {
                add(
                  ProfileKpiStat(
                    icon = Icons.Rounded.CalendarMonth,
                    value = linkedCourses.size.toString(),
                    label = strings.coursesTitle,
                    accentColor = GoldPrimary,
                  ),
                )
              }
              if (coachDocs.isNotEmpty()) {
                add(
                  ProfileKpiStat(
                    icon = Icons.Rounded.Description,
                    value = coachDocs.size.toString(),
                    label = strings.coachDocumentsTitle,
                    accentColor = GoldPrimary,
                  ),
                )
              }
            }
          AthleticProfileKpiRow(items = kpis)
        }

        val summaryBody = coachProfileDetails?.bio?.trim().orEmpty().ifBlank { coach.notes.trim() }
        if (summaryBody.isNotBlank()) {
          item {
            AthleticProfileSummaryCard(
              title = if (isAr) "نبذة مختصرة" else "Özet Bilgi",
              body = summaryBody,
              expanded = bioExpanded,
              expandLabel = if (isAr) "عرض التفاصيل" else "Detayları Gör",
              collapseLabel = if (isAr) "إخفاء التفاصيل" else "Detayları Gizle",
              onToggleExpand = { bioExpanded = !bioExpanded },
            )
          }
        }

        if (state.permissions.canManageCoaches) {
          item {
            AthleticProfileSectionRowCard(
              icon = Icons.Rounded.ManageAccounts,
              title = if (isAr) "إدارة الحساب والأمان" else "Hesap ve Güvenlik Yönetimi",
              subtitle = if (isAr) "إعادة تعيين كلمة المرور، التجميد، الأرشفة" else "Şifre sıfırlama, askıya alma, arşivleme",
              expanded = expandedSection == "account",
              onToggleOrClick = { expandedSection = if (expandedSection == "account") null else "account" },
            ) {
              com.example.ui.components.MaskedUsernameSecurityRow(
                username = coach.username.orEmpty(),
                label = strings.managerOnlyCredentialsLabel,
                revealContentDescription = strings.revealUsernameAction,
                hideContentDescription = strings.hideUsernameAction,
                copyContentDescription = strings.copyUsernameAction,
                copiedNotice = strings.usernameCopiedNotice,
                passwordProtectedNotice = strings.credentialsPasswordProtectedNotice,
                testTagPrefix = "coach_profile_username",
              )
              FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                OutlinedButton(
                  onClick = { showResetPwdDialog = true },
                  modifier = Modifier.minimumInteractiveComponentSize().testTag("coach_reset_password_btn"),
                ) {
                  Icon(Icons.Rounded.LockReset, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(strings.resetCoachPasswordAction)
                }
                if (coach.status == CoachAccountStatus.ACTIVE) {
                  OutlinedButton(
                    onClick = { onSetStatus(CoachAccountStatus.SUSPENDED) },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("coach_suspend_btn"),
                  ) {
                    Icon(Icons.Rounded.PauseCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.suspendCoachAction)
                  }
                } else {
                  Button(
                    onClick = { onSetStatus(CoachAccountStatus.ACTIVE) },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("coach_reactivate_btn"),
                  ) {
                    Icon(Icons.Rounded.PlayCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.reactivateCoachAction)
                  }
                }
                if (coach.status != CoachAccountStatus.ARCHIVED) {
                  OutlinedButton(
                    onClick = { onSetStatus(CoachAccountStatus.ARCHIVED) },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("coach_archive_btn"),
                  ) {
                    Icon(Icons.Rounded.Archive, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.archiveCoachAction)
                  }
                }
                OutlinedButton(
                  onClick = { showDeleteConfirm = true },
                  colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                  modifier = Modifier.minimumInteractiveComponentSize().testTag("coach_delete_btn"),
                ) {
                  Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(strings.deleteCoachAction)
                }
              }
            }
          }
        }

        // Section: CV & Qualifications
        val cvFieldsCount =
          coachProfileDetails?.let { d ->
            listOf(d.qualifications, d.certifications, d.completedCourses, d.experience, d.achievements, d.skills)
              .count { it.isNotBlank() }
          } ?: 0
        item {
          AthleticProfileSectionRowCard(
            icon = Icons.Rounded.School,
            title = if (isAr) "السيرة الذاتية والمؤهلات" else "Özgeçmiş ve Nitelikler",
            subtitle = if (isAr) "شهادات وخبرات احترافية" else "Sertifikalar ve deneyimler",
            countBadgeText = if (cvFieldsCount > 0) "$cvFieldsCount" else null,
            expanded = expandedSection == "cv",
            onToggleOrClick = { expandedSection = if (expandedSection == "cv") null else "cv" },
          ) {
            CoachCvProfileSectionCard(
              coach = coach,
              details = coachProfileDetails,
              strings = strings,
              isReadOnly = !state.permissions.canManageCoaches,
              onSaveProfileDetails = onSaveCoachProfileDetails,
            )
          }
        }

        // Section: Courses & Groups
        item {
          AthleticProfileSectionRowCard(
            icon = Icons.Rounded.CalendarMonth,
            title = strings.coachLinkedCoursesTitle,
            subtitle = if (isAr) "الدورات الحالية والمجموعات" else "Aktif kurslar ve gruplar",
            countBadgeText = if (linkedCourses.isNotEmpty()) "${linkedCourses.size}" else null,
            expanded = expandedSection == "courses",
            onToggleOrClick = { expandedSection = if (expandedSection == "courses") null else "courses" },
          ) {
            if (linkedCourses.isEmpty()) {
              Text(
                text = if (isAr) "لا توجد دورات مسندة حالياً" else "Henüz atanmış kurs yok",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            } else {
              linkedCourses.forEach { course ->
                Text(
                  text = "• ${course.title.get(state.language)} (${course.activeEnrolledCount}/${course.capacity})",
                  style = MaterialTheme.typography.bodyMedium,
                )
              }
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            Text(
              text = "${strings.coachLinkedGroupsTitle}: ${linkedGroups.size} • ${strings.coachLinkedSessionsTitle}: ${linkedSessions.size} • ${strings.coachLinkedStudentsTitle}: ${linkedStudents.size}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        // Section: Linked Students
        item {
          AthleticProfileSectionRowCard(
            icon = Icons.Rounded.Groups,
            title = strings.coachSectionStudents,
            subtitle = if (isAr) "قائمة الطلاب المسجلين" else "Kayıtlı öğrenci listesi",
            countBadgeText = if (linkedStudents.isNotEmpty()) "${linkedStudents.size}" else null,
            expanded = expandedSection == "students",
            onToggleOrClick = { expandedSection = if (expandedSection == "students") null else "students" },
            modifier = Modifier.testTag("coach_detail_students_card"),
          ) {
            if (linkedStudents.isEmpty()) {
              Text(
                text = strings.noMatchingStudents,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            } else {
              linkedStudents.take(25).forEach { stu ->
                val courseNames = stu.courses.joinToString(", ") { it.title.get(state.language) }.ifBlank { "—" }
                Text(
                  text = "• ${stu.name.get(state.language)} • $courseNames • ${stu.beltOrLevel.get(state.language)} (${stu.attendanceRate}%)",
                  style = MaterialTheme.typography.bodySmall,
                )
              }
            }
          }
        }

        // Section: Documents & Attachments
        item {
          AthleticProfileSectionRowCard(
            icon = Icons.Rounded.FolderOpen,
            title = strings.coachDocumentsTitle,
            subtitle = if (isAr) "الشهادات والوثائق الرسمية" else "Resmi belgeler ve sertifikalar",
            countBadgeText = if (coachDocs.isNotEmpty()) "${coachDocs.size}" else null,
            expanded = expandedSection == "docs",
            onToggleOrClick = { expandedSection = if (expandedSection == "docs") null else "docs" },
          ) {
            CoachDocumentsSectionCard(
              coach = coach,
              centerId = state.activeCenterId,
              documents = coachDocs,
              strings = strings,
              isReadOnly = !state.permissions.canManageCoaches,
              onAddDocument = onAddCoachDocument,
              onDeleteDocument = onDeleteCoachDocument,
            )
          }
        }

        // Section: Activity, Evaluations & Audits
        item {
          val activityCount = coachEvaluations.size + coachAssignments.size + coachAudits.size
          AthleticProfileSectionRowCard(
            icon = Icons.Rounded.History,
            title = if (isAr) "سجل النشاط" else "Etkinlik Kaydı",
            subtitle = if (isAr) "الأنشطة والتقييمات والتقارير" else "Değerlendirmeler ve geçmiş",
            countBadgeText = if (activityCount > 0) "$activityCount" else null,
            expanded = expandedSection == "activity",
            onToggleOrClick = { expandedSection = if (expandedSection == "activity") null else "activity" },
          ) {
            CoachEvaluationsAndHistoryCard(
              coachId = coach.coachId,
              evaluations = coachEvaluations,
              assignmentHistory = coachAssignments,
              auditLogs = coachAudits,
              isReadOnly = !state.permissions.canManageCoaches,
              strings = strings,
              onAddEvaluation = onAddCoachEvaluation,
            )
          }
        }

        // Section: Finance (strictly Manager / canViewFinance)
        if (state.permissions.canViewFinance) {
          val summary = state.coachFinanceSummaryFor(coach.coachId)
          val activeAgreement =
            state.coachAgreements.firstOrNull { it.coachId == coach.coachId && it.isActive }
          val coachRewards = state.coachRewards.filter { it.coachId == coach.coachId }
          val currency = state.profile.currencySymbol
          item {
            AthleticProfileSectionRowCard(
              icon = Icons.Rounded.AccountBalanceWallet,
              title = strings.navCoachFinance,
              subtitle = if (isAr) "المدفوعات والمستحقات" else "Ödemeler ve hakedişler",
              expanded = expandedSection == "finance",
              onToggleOrClick = { expandedSection = if (expandedSection == "finance") null else "finance" },
              modifier = Modifier.testTag("coach_detail_finance_card"),
            ) {
              if (activeAgreement != null) {
                val agreementLabel =
                  when (activeAgreement.paymentType) {
                    CoachPaymentType.MONTHLY_FIXED -> strings.paymentTypeFixed
                    CoachPaymentType.PERCENT_OF_RECEIVED -> strings.paymentTypePercent
                    CoachPaymentType.PER_EXECUTED_SESSION -> strings.paymentTypePerSession
                    CoachPaymentType.MIXED -> strings.paymentTypeMixed
                  }
                StatusBadge(
                  text = agreementLabel,
                  textColor = MaterialTheme.colorScheme.primary,
                  backgroundColor = MaterialTheme.colorScheme.primaryContainer,
                )
              } else {
                Text(
                  text = strings.noAgreementYetNotice,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Column {
                  Text(
                    text = strings.totalCoachPayablesLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  Text(
                    text = formatMoney(summary.totalUnpaidPayables, currency),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = StatusExpiring,
                  )
                }
                Column {
                  Text(
                    text = strings.totalCoachPaidLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  Text(
                    text = formatMoney(summary.totalPaidOut, currency),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = StatusPresent,
                  )
                }
                Column(horizontalAlignment = Alignment.End) {
                  Text(
                    text = strings.actualSessionsTabLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  Text(
                    text = summary.executedSessionsCount.toString(),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                  )
                }
              }
              if (coachRewards.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Icon(
                    Icons.Rounded.CardGiftcard,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(16.dp),
                  )
                  Text(
                    text = "${strings.rewardsTabLabel} (${coachRewards.size})",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                  )
                }
                coachRewards.take(3).forEach { reward ->
                  val typeLabel =
                    when (reward.rewardType) {
                      CoachRewardType.FINANCIAL_INCENTIVE -> strings.rewardTypeFinancialIncentive
                      CoachRewardType.FINANCIAL_BONUS -> strings.rewardTypeFinancialBonus
                      CoachRewardType.HONORARY_AWARD -> strings.rewardTypeHonoraryAward
                      CoachRewardType.IN_KIND_GIFT -> strings.rewardTypeInKindGift
                    }
                  Text(
                    text = "• ${reward.title} ($typeLabel)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
              if (onOpenCoachFinance != null) {
                Button(
                  onClick = { onOpenCoachFinance(coach.coachId) },
                  modifier =
                    Modifier.fillMaxWidth()
                      .minimumInteractiveComponentSize()
                      .testTag("coach_detail_open_finance_btn"),
                ) {
                  Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(strings.manageCoachFinanceAction)
                }
              }
            }
          }
        }

        // Section: 4 Coach PDF Reports & Printing
        item {
          AthleticProfileSectionRowCard(
            icon = Icons.Rounded.PictureAsPdf,
            title = if (isAr) "تقارير PDF والطباعة" else "PDF Raporları ve Yazdırma",
            subtitle = if (isAr) "تصدير السيرة الذاتية والتقارير" else "Özgeçmiş ve rapor dışa aktarımı",
            expanded = expandedSection == "pdf",
            onToggleOrClick = { expandedSection = if (expandedSection == "pdf") null else "pdf" },
          ) {
            CoachReportsGeneratorCard(
              coach = coach,
              details = coachProfileDetails,
              state = state,
              strings = strings,
              viewerRole = UserRole.MANAGER,
            )
          }
        }
      }
    }
  }

  if (showResetPwdDialog) {
    AlertDialog(
      onDismissRequest = { showResetPwdDialog = false },
      title = { Text(strings.resetCoachPasswordAction) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = resetPwdText,
            onValueChange = { resetPwdText = it },
            label = { Text(strings.newPasswordLabel) },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            singleLine = true,
            isError = resetPwdText.isNotBlank() && !PasswordSecurity.isValidPassword(resetPwdText),
            supportingText = { Text(strings.passwordFormatError) },
            modifier = Modifier.fillMaxWidth().testTag("coach_reset_pwd_input"),
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(text = strings.coachMustChangePasswordLabel, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
            Switch(checked = resetForceChange, onCheckedChange = { resetForceChange = it })
          }
        }
      },
      confirmButton = {
        Button(
          enabled = PasswordSecurity.isValidPassword(resetPwdText),
          onClick = {
            onResetPassword(resetPwdText, resetForceChange)
            showResetPwdDialog = false
          },
          modifier = Modifier.testTag("coach_reset_pwd_confirm"),
        ) {
          Text(strings.saveLabel)
        }
      },
      dismissButton = {
        TextButton(onClick = { showResetPwdDialog = false }) { Text(strings.cancelLabel) }
      },
    )
  }

  if (showDeleteConfirm) {
    AlertDialog(
      onDismissRequest = { showDeleteConfirm = false },
      title = { Text(strings.deleteCoachAction) },
      text = { Text(strings.coachArchivedInsteadNotice) },
      confirmButton = {
        Button(
          onClick = {
            onDeleteSafe()
            showDeleteConfirm = false
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
          modifier = Modifier.testTag("coach_delete_confirm_btn"),
        ) {
          Text(strings.deleteCoachAction)
        }
      },
      dismissButton = {
        TextButton(onClick = { showDeleteConfirm = false }) { Text(strings.cancelLabel) }
      },
    )
  }

  activeDirectConversation?.let { openedConv ->
    val liveConv =
      state.directConversations.firstOrNull { it.conversationId == openedConv.conversationId }
        ?: openedConv
    val liveMessages =
      if (state.activeConversationId == openedConv.conversationId) {
        state.activeConversationMessages
      } else {
        openedConv.messages
      }
    ConversationThreadDialog(
      conversation = liveConv,
      messages = liveMessages,
      state = state,
      strings = strings,
      returnLabel = strings.backToProfileAction,
      onDismiss = {
        activeDirectConversation = null
        onSelectConversation(null)
      },
      onSendReply = { body -> onSendDirectReply(liveConv.conversationId, body) },
      onUpdateStatus = { newStatus -> onUpdateConversationStatus(liveConv.conversationId, newStatus) },
      onEditMessage =
        onEditDirectMessage?.let { cb ->
          { msgId, newBody -> cb(liveConv.conversationId, msgId, newBody) }
        },
      onDeleteMessage =
        onDeleteDirectMessage?.let { cb ->
          { msgId, reason -> cb(liveConv.conversationId, msgId, reason) }
        },
    )
  }
}
