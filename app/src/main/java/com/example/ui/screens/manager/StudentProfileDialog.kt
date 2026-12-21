package com.example.ui.screens.manager

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SportsMma
import androidx.compose.material.icons.rounded.SupervisorAccount
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.localization.AppStrings
import com.example.model.AppLanguage
import com.example.model.ConversationStatus
import com.example.model.DirectConversation
import com.example.model.DirectMessage
import com.example.model.FinancialTransaction
import com.example.model.GuardianRelation
import com.example.model.MessageErrorCode
import com.example.model.MessageException
import com.example.model.PaymentMethod
import com.example.model.ProfileEditRequestStatus
import com.example.model.ReceivableReferenceType
import com.example.model.RenewalType
import com.example.model.StandaloneReceivableSummary
import com.example.model.Student
import com.example.model.StudentGender
import com.example.model.StudentListItem
import com.example.model.StudentNote
import com.example.model.StudentProfileEditRequest
import com.example.model.Subscription
import com.example.model.SubscriptionStatus
import com.example.model.UserRole
import com.example.model.computeStandaloneReceivables
import com.example.model.isGeneralOrStoreEntry
import com.example.model.isLegacyDebtEntry
import com.example.ui.components.ConversationThreadDialog
import com.example.ui.components.SafeFullScreenModal
import com.example.ui.components.StatusBadge
import com.example.ui.components.formatMoney
import com.example.ui.components.rememberSafeScreenInsets
import com.example.domain.RegistrationDateCalculator
import com.example.ui.components.AthleticProfileCurvedHeader
import com.example.ui.components.AthleticProfileHeroSection
import com.example.ui.components.AthleticProfileKpiRow
import com.example.ui.components.AthleticProfileSummaryCard
import com.example.ui.components.ProfileKpiStat
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.ObsidianOnSurface
import com.example.ui.theme.StatusAbsent
import com.example.ui.theme.StatusAbsentContainer
import com.example.ui.theme.StatusExpiring
import com.example.ui.theme.StatusExpiringContainer
import com.example.ui.theme.StatusLate
import com.example.ui.theme.StatusLateContainer
import com.example.ui.theme.StatusPresent
import com.example.ui.theme.StatusPresentContainer
import com.example.ui.viewmodel.AcademyUiState
import kotlinx.coroutines.launch

@Composable
fun StudentProfileModal(
  item: StudentListItem,
  state: AcademyUiState,
  strings: AppStrings,
  onRenewSubscription: (String) -> Unit,
  onCheckNationalId: suspend (String, String) -> Boolean,
  onSaveEditedStudent: suspend (Student) -> Result<Unit>,
  onSaveEditedMember: (suspend (Student, String?, String?, String?, Boolean?) -> Result<Unit>)? = null,
  onEnrollAdditionalCourse:
    suspend (
      studentId: String,
      courseId: String,
      groupId: String,
      durationMonths: Int,
      customPrice: Int,
      paidNow: Int,
      paymentMethod: PaymentMethod,
      startDateIso: String,
      notes: String,
    ) -> Result<Subscription> = { _, _, _, _, _, _, _, _, _ ->
    Result.failure(IllegalStateException("Enroll handler unavailable"))
  },
  onCollectSubscriptionPayment:
    suspend (
      subscriptionId: String,
      amount: Int,
      method: PaymentMethod,
      receiptDateIso: String,
      notes: String,
      sourceTransactionId: String?,
    ) -> Result<FinancialTransaction> = { _, _, _, _, _, _ ->
    Result.failure(IllegalStateException("Collect payment handler unavailable"))
  },
  onRenewSubscriptionComplete:
    suspend (
      subscriptionId: String,
      renewalType: RenewalType,
      durationMonths: Int,
      customAmount: Int,
      startDateIso: String,
      paymentMethod: PaymentMethod?,
      reasonOrNotes: String,
    ) -> Result<Subscription> = { _, _, _, _, _, _, _ ->
    Result.failure(IllegalStateException("Renew handler unavailable"))
  },
  onFreezeSubscription:
    suspend (
      subscriptionId: String,
      startDateIso: String,
      endDateIso: String,
      reason: String,
    ) -> Result<Subscription> = { _, _, _, _ ->
    Result.failure(IllegalStateException("Freeze handler unavailable"))
  },
  onReactivateSubscription: suspend (subscriptionId: String) -> Result<Subscription> = {
    Result.failure(IllegalStateException("Reactivate handler unavailable"))
  },
  onSuspendSubscription: suspend (subscriptionId: String, reason: String) -> Result<Subscription> =
    { _, _ ->
      Result.failure(IllegalStateException("Suspend handler unavailable"))
    },
  onEditTransaction:
    suspend (
      transactionId: String,
      newAmount: Int,
      newDateIso: String,
      newMethod: PaymentMethod?,
      newNotes: String,
      reason: String,
    ) -> Result<FinancialTransaction> = { _, _, _, _, _, _ ->
    Result.failure(IllegalStateException("Edit transaction handler unavailable"))
  },
  onVoidTransaction: suspend (transactionId: String, reason: String) -> Result<FinancialTransaction> =
    { _, _ ->
      Result.failure(IllegalStateException("Void transaction handler unavailable"))
    },
  onOpenDirectConversation: suspend (studentId: String) -> Result<DirectConversation> = {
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
  onAddStudentNote: (suspend (studentId: String, title: String, details: String) -> Result<StudentNote>)? = null,
  onEditStudentNote: (suspend (noteId: String, newTitle: String, newDetails: String, reason: String) -> Result<StudentNote>)? = null,
  onAddStudentNoteWithVisibility: (suspend (studentId: String, title: String, details: String, visibleToStudent: Boolean) -> Result<StudentNote>)? = null,
  onEditStudentNoteWithVisibility: (suspend (noteId: String, newTitle: String, newDetails: String, reason: String, visibleToStudent: Boolean?) -> Result<StudentNote>)? = null,
  onUpdateStudentNoteVisibility: (suspend (noteId: String, visibleToStudent: Boolean) -> Result<StudentNote>)? = null,
  onReviewStudentEditRequest: (suspend (requestId: String, approve: Boolean, reviewNote: String) -> Result<StudentProfileEditRequest>)? = null,
  onRenewSubscriptionPartial:
    (suspend (
      subscriptionId: String,
      renewalType: RenewalType,
      durationMonths: Int,
      customAmount: Int,
      startDateIso: String,
      paymentMethod: PaymentMethod?,
      reasonOrNotes: String,
      paidNowAmount: Int?,
      allowOverpayment: Boolean,
    ) -> Result<Subscription>)? = null,
  onRecordStudentDebt:
    (suspend (
      studentId: String,
      referenceType: ReceivableReferenceType,
      courseId: String?,
      description: String,
      totalAmount: Int,
      paidNowAmount: Int,
      allowOverpayment: Boolean,
      paymentMethod: PaymentMethod?,
      dateIso: String,
      reasonOrNotes: String,
      isLegacyDebt: Boolean,
    ) -> Result<FinancialTransaction>)? = null,
  onCollectStandaloneDebt:
    (suspend (
      sourceTransactionId: String,
      amount: Int,
      paymentMethod: PaymentMethod,
      receiptDateIso: String,
      notes: String,
    ) -> Result<FinancialTransaction>)? = null,
  onDismiss: () -> Unit,
) {
  var isEditing by remember { mutableStateOf(false) }
  var saveSuccessNotice by remember { mutableStateOf(false) }
  var showMenu by remember { mutableStateOf(false) }
  var showSubscriptionDetails by remember { mutableStateOf(false) }
  var expandedAction by remember { mutableStateOf<Int?>(null) }
  var selectedSubscriptionForDetail by remember { mutableStateOf<Subscription?>(null) }
  var showEnrollAdditionalCourseDialog by remember { mutableStateOf(false) }
  var showRecordStudentDebtDialog by remember { mutableStateOf(false) }
  var collectingStandaloneDebt by remember { mutableStateOf<StandaloneReceivableSummary?>(null) }
  var activeDirectConversation by remember { mutableStateOf<DirectConversation?>(null) }
  var isOpeningConversation by remember { mutableStateOf(false) }
  var directMessageError by remember { mutableStateOf<String?>(null) }
  val directScope = rememberCoroutineScope()

  val student = item.student
  val lang = state.language
  val isAr = lang == AppLanguage.AR
  val permissions = state.permissions
  val studentTransactions =
    remember(state.transactions, student.studentId) {
      state.transactions.filter { it.studentId == student.studentId }
    }
  val standaloneDebts =
    remember(studentTransactions, student.studentId) {
      computeStandaloneReceivables(studentTransactions, student.studentId)
    }
  val standaloneRemainingTotal =
    remember(standaloneDebts) {
      standaloneDebts.sumOf { it.remainingAmount.coerceAtLeast(0) }
    }
  val combinedRemainingTotal = item.remainingAmount.coerceAtLeast(0) + standaloneRemainingTotal

  SafeFullScreenModal(
    onDismissRequest = {
      activeDirectConversation = null
      onSelectConversation(null)
      onDismiss()
    },
    maxWidth = 700.dp,
    fillHeight = true,
  ) {
    if (isEditing) {
      UnifiedMemberFormBody(
        mode = MemberFormMode.EDIT,
        initialItem = item,
        state = state,
        strings = strings,
        onCheckNationalId = onCheckNationalId,
        onSubmitEdit = { updatedStudent, courseId, groupId, newPassword, mustChangePassword ->
          if (onSaveEditedMember != null) {
            onSaveEditedMember(updatedStudent, courseId, groupId, newPassword, mustChangePassword)
          } else {
            onSaveEditedStudent(updatedStudent)
          }
        },
        onCancel = { isEditing = false },
        onEditSavedSuccess = {
          isEditing = false
          saveSuccessNotice = true
        },
      )
    } else {
      val context = LocalContext.current
      val safeInsets = rememberSafeScreenInsets()
      val hasPhone = student.phone.isNotBlank()
      val canEdit = permissions.canAddOrEditStudents
      val canRenew =
        permissions.canRenewSubscriptions && item.subscriptionStatus != SubscriptionStatus.ACTIVE

      Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
          AthleticProfileCurvedHeader(
            title = strings.profileHeaderTitle,
            navigationIcon = Icons.AutoMirrored.Rounded.ArrowBack,
            navigationContentDescription = strings.closeLabel,
            navigationTestTag = "profile_close_button",
            onNavigationClick = onDismiss,
            trailingAction = {
              Box {
                IconButton(
                  onClick = { showMenu = true },
                  modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = strings.moreMenu,
                    tint = ObsidianOnSurface,
                  )
                }
                DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                  if (canRenew) {
                    DropdownMenuItem(
                      text = { Text(strings.renewAction) },
                      leadingIcon = { Icon(Icons.Rounded.CreditCard, contentDescription = null) },
                      onClick = {
                        showMenu = false
                        onRenewSubscription(item.id)
                      },
                    )
                  }
                  DropdownMenuItem(
                    text = { Text(strings.closeLabel) },
                    leadingIcon = { Icon(Icons.Rounded.Close, contentDescription = null) },
                    onClick = {
                      showMenu = false
                      onDismiss()
                    },
                  )
                }
              }
            },
          )
        },
        bottomBar = {
          Surface(
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 8.dp,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth().testTag("profile_bottom_bar"),
          ) {
            Column(
              modifier =
                Modifier.fillMaxWidth()
                  .windowInsetsPadding(safeInsets.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
                  .navigationBarsPadding()
                  .imePadding(),
            ) {
              HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
              BoxWithConstraints(
                modifier =
                  Modifier.fillMaxWidth()
                    .padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 16.dp),
              ) {
                val useSingleSplitRow = maxWidth >= 330.dp && !canRenew
                val callButton: @Composable () -> Unit = {
                  OutlinedButton(
                    onClick = {
                      val dialUri = Uri.parse("tel:${student.phone.trim()}")
                      runCatching {
                        context.startActivity(Intent(Intent.ACTION_DIAL, dialUri))
                      }
                    },
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier =
                      Modifier.heightIn(min = 48.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("profile_call_button"),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Phone,
                      contentDescription = strings.callPhoneAction,
                      modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                      text = strings.callPhoneAction,
                      fontWeight = FontWeight.SemiBold,
                      maxLines = 1,
                      softWrap = false,
                    )
                  }
                }
                val renewButton: @Composable () -> Unit = {
                  FilledTonalButton(
                    onClick = {
                      onRenewSubscription(item.id)
                      onDismiss()
                    },
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier =
                      Modifier.heightIn(min = 48.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("profile_bottom_renew_button"),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.CreditCard,
                      contentDescription = strings.renewAction,
                      modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                      text = strings.renewAction,
                      fontWeight = FontWeight.SemiBold,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }
                val closeButton: @Composable () -> Unit = {
                  Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                    modifier =
                      Modifier.heightIn(min = 48.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("profile_bottom_close_button"),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Close,
                      contentDescription = null,
                      modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                      text = strings.closeLabel,
                      fontWeight = FontWeight.Bold,
                      maxLines = 1,
                      softWrap = false,
                    )
                  }
                }

                if (useSingleSplitRow) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    if (hasPhone) {
                      callButton()
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    closeButton()
                  }
                } else {
                  @OptIn(ExperimentalLayoutApi::class)
                  FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    if (hasPhone) {
                      callButton()
                    }
                    if (canRenew) {
                      renewButton()
                    }
                    closeButton()
                  }
                }
              }
            }
          }
        },
      ) { innerPadding ->
        Box(
          modifier =
            Modifier.fillMaxSize()
              .padding(innerPadding)
              .windowInsetsPadding(safeInsets.only(WindowInsetsSides.Horizontal)),
          contentAlignment = Alignment.TopCenter,
        ) {
          Column(
            modifier =
              Modifier.fillMaxSize()
                .widthIn(max = 840.dp)
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
          AnimatedVisibility(visible = saveSuccessNotice) {
            Surface(
              shape = MaterialTheme.shapes.medium,
              color = StatusPresentContainer,
              border = BorderStroke(1.dp, StatusPresent.copy(alpha = 0.4f)),
              modifier = Modifier.fillMaxWidth().testTag("profile_save_success_banner"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.CheckCircle,
                  contentDescription = null,
                  tint = StatusPresent,
                  modifier = Modifier.size(18.dp),
                )
                Text(
                  text = strings.studentEditSavedNotice,
                  style = MaterialTheme.typography.bodySmall,
                  fontWeight = FontWeight.Bold,
                  color = StatusPresent,
                )
              }
            }
          }

          // 1. Unified YAVUZ27 Hero Identity Header Card
          val statusVisuals = subscriptionStatusVisuals(item.subscriptionStatus, strings)
          val statusLabel =
            if (item.subscriptionStatus == SubscriptionStatus.ACTIVE) {
              strings.activeMemberBadge
            } else {
              statusVisuals.label
            }
          AthleticProfileHeroSection(
            name = student.name.get(lang),
            subtitle = student.beltOrLevel.get(lang),
            secondaryIdText = student.studentId,
            secondaryIdTestTag = "profile_student_id",
            statusText = statusLabel,
            statusColor = statusVisuals.foreground,
            statusBackground = statusVisuals.background,
            photoUri = student.photoUri,
            isReadOnly = !permissions.canAddOrEditStudents,
            readOnlyBadgeText = strings.readOnlyViewBadge,
            editButtonText = strings.editActionShort,
            editButtonTestTag = "edit_student_button",
            onEditClick =
              if (permissions.canAddOrEditStudents) {
                {
                  saveSuccessNotice = false
                  isEditing = true
                }
              } else {
                null
              },
            inlineActionBesideEdit =
              if (state.currentRole == UserRole.MANAGER && permissions.canSendMessages) {
                {
                  Button(
                    onClick = {
                      if (isOpeningConversation) return@Button
                      isOpeningConversation = true
                      directMessageError = null
                      directScope.launch {
                        onOpenDirectConversation(student.studentId)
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
                        .testTag("student_profile_send_message_btn"),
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
                    modifier = Modifier.testTag("student_profile_message_error"),
                  )
                }
              } else {
                null
              },
          )

          // Reliable Room-backed KPI row (hide metrics without reliable backing data)
          val hasAttendanceEvidence =
            remember(state.attendance, state.academyAttendanceLogs, item.id, item.attendanceRate) {
              state.attendance.any { it.studentId == item.id } ||
                state.academyAttendanceLogs.any { it.studentId == item.id } ||
                item.attendanceRate > 0
            }
          val studentKpis =
            buildList {
              if (hasAttendanceEvidence) {
                add(
                  ProfileKpiStat(
                    icon = Icons.Rounded.TrackChanges,
                    value = "${item.attendanceRate}%",
                    label = strings.attendanceRateLabel,
                    accentColor = GoldPrimary,
                  ),
                )
              }
              if (item.courses.isNotEmpty()) {
                add(
                  ProfileKpiStat(
                    icon = Icons.Rounded.FitnessCenter,
                    value = item.courses.size.toString(),
                    label = strings.coursesTitle,
                    accentColor = GoldPrimary,
                  ),
                )
              }
              if (item.groups.isNotEmpty()) {
                add(
                  ProfileKpiStat(
                    icon = Icons.Rounded.Groups,
                    value = item.groups.size.toString(),
                    label = strings.groupLabel,
                    accentColor = GoldPrimary,
                  ),
                )
              }
              if (item.latestSubscription != null) {
                add(
                  ProfileKpiStat(
                    icon = Icons.Rounded.CalendarMonth,
                    value = if (item.daysRemaining <= 0) "0" else item.daysRemaining.toString(),
                    label = strings.daysRemainingLabel,
                    accentColor = if (item.daysRemaining <= 0) StatusExpiring else GoldPrimary,
                  ),
                )
              }
            }
          AthleticProfileKpiRow(items = studentKpis)

          var summaryExpanded by remember { mutableStateOf(false) }
          val studentBioText = student.athleticGoalsNotes.trim().ifBlank { student.priorSportsExperience.trim() }
          if (studentBioText.isNotBlank()) {
            AthleticProfileSummaryCard(
              title = if (isAr) "نبذة مختصرة" else "Özet Bilgi",
              body = studentBioText,
              expanded = summaryExpanded,
              expandLabel = if (isAr) "عرض التفاصيل" else "Detayları Gör",
              collapseLabel = if (isAr) "إخفاء التفاصيل" else "Detayları Gizle",
              onToggleExpand = { summaryExpanded = !summaryExpanded },
            )
          }

          // 2. Athletic Summary Card (2x2 Grid)
          PillTitledCard(
            title = strings.athleticSummaryTitle,
            icon = Icons.Rounded.FitnessCenter,
            pillColor = MaterialTheme.colorScheme.primary,
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              val coursesDisplay =
                if (item.courses.size > 1) {
                  item.courses.joinToString(" • ") { it.title.get(lang) }
                } else {
                  item.enrolledCourseTitle.get(lang)
                }
              AthleticTile(
                label = strings.studentCourseLabel,
                value = coursesDisplay,
                icon = Icons.Rounded.SportsMma,
                iconTint = MaterialTheme.colorScheme.error,
                modifier = Modifier.weight(1f),
              )
              AthleticTile(
                label = strings.startDateShortLabel,
                value = student.trainingStartDateIso.ifBlank { "—" },
                icon = Icons.Rounded.CalendarMonth,
                iconTint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f),
              )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              AthleticTile(
                label = strings.groupLabel,
                value = item.primaryGroup?.name?.get(lang) ?: "—",
                icon = Icons.Rounded.Groups,
                iconTint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f),
              )
              AthleticTile(
                label = strings.coachLabel,
                value = item.primaryCoach?.name?.get(lang) ?: "—",
                icon = Icons.Rounded.Person,
                iconTint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f),
              )
            }
          }

          // 3. Personal Info Card (All 8 personal fields in clean 2-column grid)
          PillTitledCard(
            title = strings.step1Title,
            icon = Icons.Rounded.Person,
            pillColor = MaterialTheme.colorScheme.primary,
          ) {
            TwoColumnDetailRow(
              leftLabel = strings.fullNameLabel.removeSuffix(" *"),
              leftValue = student.name.get(lang),
              rightLabel = strings.genderLabel.removeSuffix(" *"),
              rightValue =
                if (student.gender == StudentGender.MALE) strings.genderMale
                else strings.genderFemale,
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            TwoColumnDetailRow(
              leftLabel = strings.fatherNameLabel.removeSuffix(" *"),
              leftValue = student.fatherName.ifBlank { "—" },
              rightLabel = strings.nationalityLabel.removeSuffix(" *"),
              rightValue = student.nationality.ifBlank { "—" },
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            TwoColumnDetailRow(
              leftLabel = strings.motherNameLabel.removeSuffix(" *"),
              leftValue = student.motherName.ifBlank { "—" },
              rightLabel = strings.nationalIdLabel.removeSuffix(" *"),
              rightValue = student.nationalId.orEmpty().ifBlank { "—" },
              rightMonospace = true,
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            TwoColumnDetailRow(
              leftLabel =
                strings.birthDateLabel
                  .removeSuffix(" (YYYY-MM-DD) *")
                  .removeSuffix(" (YYYY-AA-GG) *"),
              leftValue = student.birthDateIso.ifBlank { "—" },
              leftMonospace = true,
              leftLtrIsolated = true,
              rightLabel = strings.studentAgeLabel,
              rightValue = "${student.age} ${strings.yearsUnit}",
            )
          }

          // 4. Contact & Address Card
          PillTitledCard(
            title = strings.step2Title,
            icon = Icons.Rounded.LocationOn,
            pillColor = MaterialTheme.colorScheme.primary,
          ) {
            TwoColumnDetailRow(
              leftLabel = strings.primaryPhoneLabel.removeSuffix(" *"),
              leftValue = student.phone,
              leftMonospace = true,
              rightLabel = strings.cityOnlyLabel.removeSuffix(" *"),
              rightValue = student.city.ifBlank { "—" },
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            TwoColumnDetailRow(
              leftLabel = strings.countryLabel.removeSuffix(" *"),
              leftValue = student.country.ifBlank { "—" },
              rightLabel = strings.districtLabel.removeSuffix(" *"),
              rightValue = student.district.ifBlank { "—" },
            )
            if (
              !student.secondaryPhone.isNullOrBlank() ||
                !student.email.isNullOrBlank() ||
                student.streetAddress.isNotBlank()
            ) {
              HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
              if (!student.secondaryPhone.isNullOrBlank()) {
                ProfileKeyValueRow(strings.secondaryPhoneLabel, student.secondaryPhone, monospace = true)
              }
              if (!student.email.isNullOrBlank()) {
                ProfileKeyValueRow(strings.emailOptionalLabel, student.email)
              }
              if (student.streetAddress.isNotBlank()) {
                ProfileKeyValueRow(
                  strings.streetAddressLabel.removeSuffix(" *"),
                  student.streetAddress,
                )
              }
            }
          }

          // 5. Subscription & Payments Card (Summary + Independent per-course subscription cards — Manager / Finance permission only)
          if (state.currentRole == UserRole.MANAGER || permissions.canViewFinance) {
          val studentSubscriptions =
            remember(item.subscriptions, item.latestSubscription) {
              if (item.subscriptions.isNotEmpty()) item.subscriptions
              else listOfNotNull(item.latestSubscription)
            }
          val sub = item.latestSubscription
          val cur =
            sub?.currencySymbol?.ifBlank { state.profile.currencySymbol } ?: state.profile.currencySymbol
          val totalBilled =
            if (studentSubscriptions.isNotEmpty()) studentSubscriptions.sumOf { it.amount }
            else (sub?.amount ?: 0)
          PillTitledCard(
            title = strings.subscriptionsSummaryTitle,
            icon = Icons.Rounded.CreditCard,
            pillColor = StatusPresent,
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              // Days remaining
              Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.CalendarMonth,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(15.dp),
                  )
                  Text(
                    text =
                      if (item.daysRemaining <= 0) strings.expiredLabel
                      else "${item.daysRemaining}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                  )
                }
                Text(
                  text = strings.daysRemainingLabel,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }

              // Total price
              Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
              ) {
                Text(
                  text = formatMoney(totalBilled, cur),
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = strings.subscriptionPriceLabel.removeSuffix(" *"),
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }

              // Paid amount
              Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
              ) {
                Text(
                  text = formatMoney(item.paidAmount, cur),
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = strings.paidLabel,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }

              // Remaining amount pill (includes course subscriptions + standalone legacy/general debts)
              val hasDebt = combinedRemainingTotal > 0
              Surface(
                shape = MaterialTheme.shapes.medium,
                color = if (hasDebt) StatusExpiringContainer else StatusPresentContainer,
                modifier = Modifier.weight(1f),
              ) {
                Column(
                  modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                  Icon(
                    imageVector =
                      if (hasDebt) Icons.Rounded.WarningAmber else Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = if (hasDebt) StatusExpiring else StatusPresent,
                    modifier = Modifier.size(16.dp),
                  )
                  Text(
                    text = formatMoney(combinedRemainingTotal, cur),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (hasDebt) StatusExpiring else StatusPresent,
                  )
                  Text(
                    text = strings.remainingLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (hasDebt) StatusExpiring else StatusPresent,
                    maxLines = 1,
                  )
                }
              }
            }

            if (studentSubscriptions.isNotEmpty()) {
              Spacer(modifier = Modifier.height(10.dp))
              Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                studentSubscriptions.forEach { courseSub ->
                  val subCourse =
                    state.courses.firstOrNull { it.id == courseSub.courseId }?.course
                      ?: item.courses.firstOrNull { it.courseId == courseSub.courseId }
                  val subEnrollment =
                    item.enrollments.firstOrNull { it.enrollmentId == courseSub.enrollmentId }
                      ?: item.enrollments.firstOrNull { it.courseId == courseSub.courseId }
                  val subGroup = state.groups.firstOrNull { it.groupId == subEnrollment?.groupId }
                  val subVisuals = subscriptionStatusVisuals(courseSub.status, strings)
                  val subCurrency =
                    courseSub.currencySymbol.ifBlank { state.profile.currencySymbol }

                  Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth().testTag("profile_sub_card_${courseSub.subscriptionId}"),
                  ) {
                    Column(
                      modifier = Modifier.fillMaxWidth().padding(12.dp),
                      verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                      ) {
                        Column(modifier = Modifier.weight(1f)) {
                          Text(
                            text = subCourse?.title?.get(lang) ?: courseSub.planTitle.get(lang),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                          )
                          if (subGroup != null) {
                            Text(
                              text = subGroup.name.get(lang),
                              style = MaterialTheme.typography.labelSmall,
                              color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                          }
                        }
                        StatusBadge(
                          text = subVisuals.label,
                          textColor = subVisuals.foreground,
                          backgroundColor = subVisuals.background,
                        )
                      }
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                      ) {
                        Text(
                          text = "${strings.paidLabel}: ${formatMoney(courseSub.paidAmount, subCurrency)}",
                          style = MaterialTheme.typography.labelSmall,
                          color = StatusPresent,
                          fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                          text = "${strings.remainingLabel}: ${formatMoney(courseSub.remainingAmount, subCurrency)}",
                          style = MaterialTheme.typography.labelSmall,
                          color =
                            if (courseSub.remainingAmount > 0) StatusExpiring
                            else StatusPresent,
                          fontWeight = FontWeight.Bold,
                        )
                        Text(
                          text = "${courseSub.daysRemaining} ${strings.daysLeftSuffix}",
                          style = MaterialTheme.typography.labelSmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                      }
                      if (courseSub.startDateIso.isNotBlank() && courseSub.endDateIso.isNotBlank()) {
                        Text(
                          text =
                            strings.formatDateRange(
                              courseSub.startDateIso,
                              courseSub.endDateIso,
                            ),
                          style = MaterialTheme.typography.labelSmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                      }
                      FilledTonalButton(
                        onClick = { selectedSubscriptionForDetail = courseSub },
                        shape = RoundedCornerShape(50),
                        modifier =
                          Modifier.fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("open_subscription_detail_${courseSub.subscriptionId}"),
                      ) {
                        Icon(
                          imageVector = Icons.Rounded.CreditCard,
                          contentDescription = null,
                          modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.manageSubscriptionAction, fontWeight = FontWeight.Bold)
                      }
                    }
                  }
                }
              }
            } else {
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = strings.noSubscriptionsYet,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }

            if (standaloneDebts.isNotEmpty()) {
              Spacer(modifier = Modifier.height(10.dp))
              Text(
                text = strings.standaloneDebtsSectionTitle,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
              )
              Spacer(modifier = Modifier.height(6.dp))
              Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                standaloneDebts.forEach { summary ->
                  val tx = summary.transaction
                  val isSettled = summary.remainingAmount <= 0
                  Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth().testTag("standalone_debt_${tx.transactionId}"),
                  ) {
                    Column(
                      modifier = Modifier.padding(12.dp),
                      verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                      ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                          Text(
                            text = tx.title.get(lang),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                          )
                          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (tx.isLegacyDebtEntry()) {
                              StatusBadge(
                                text = strings.legacyDebtBadgeLabel,
                                textColor = StatusLate,
                                backgroundColor = StatusLateContainer,
                              )
                            } else if (tx.isGeneralOrStoreEntry()) {
                              StatusBadge(
                                text = strings.generalStoreBadgeLabel,
                                textColor = MaterialTheme.colorScheme.primary,
                                backgroundColor = MaterialTheme.colorScheme.primaryContainer,
                              )
                            }
                            Text(
                              text = tx.dateLabel.get(lang),
                              style = MaterialTheme.typography.labelSmall,
                              color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                          }
                        }
                        if (!isSettled && onCollectStandaloneDebt != null && permissions.canCollectPayments) {
                          FilledTonalButton(
                            onClick = { collectingStandaloneDebt = summary },
                            shape = RoundedCornerShape(50),
                            modifier =
                              Modifier.minimumInteractiveComponentSize()
                                .testTag("collect_standalone_debt_btn_${tx.transactionId}"),
                          ) {
                            Text(strings.collectDebtAction, fontWeight = FontWeight.Bold)
                          }
                        } else if (isSettled) {
                          StatusBadge(
                            text = strings.statusReceivedLabel,
                            textColor = StatusPresent,
                            backgroundColor = StatusPresentContainer,
                          )
                        }
                      }
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                      ) {
                        Text(
                          text = "${strings.paidLabel}: ${formatMoney(summary.collectedAmount, cur)}",
                          style = MaterialTheme.typography.labelSmall,
                          color = StatusPresent,
                        )
                        Text(
                          text = "${strings.remainingLabel}: ${formatMoney(summary.remainingAmount, cur)}",
                          style = MaterialTheme.typography.labelSmall,
                          color = if (isSettled) StatusPresent else StatusExpiring,
                          fontWeight = FontWeight.Bold,
                        )
                      }
                    }
                  }
                }
              }
            }

            if ((permissions.canAddOrEditStudents || permissions.canRenewSubscriptions) && state.courses.isNotEmpty()) {
              Spacer(modifier = Modifier.height(8.dp))
              FilledTonalButton(
                onClick = { showEnrollAdditionalCourseDialog = true },
                shape = RoundedCornerShape(50),
                modifier =
                  Modifier.fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("enroll_additional_course_button"),
              ) {
                Text(strings.enrollAdditionalCourseLabel, fontWeight = FontWeight.Bold)
              }
            }

            if (onRecordStudentDebt != null && (permissions.canRenewSubscriptions || permissions.canManageFinance)) {
              Spacer(modifier = Modifier.height(8.dp))
              OutlinedButton(
                onClick = { showRecordStudentDebtDialog = true },
                shape = RoundedCornerShape(50),
                modifier =
                  Modifier.fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("student_record_debt_button"),
              ) {
                Text(strings.recordLegacyOrGeneralDebtAction, fontWeight = FontWeight.SemiBold)
              }
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedButton(
              onClick = { showSubscriptionDetails = !showSubscriptionDetails },
              shape = RoundedCornerShape(50),
              modifier =
                Modifier.fillMaxWidth()
                  .minimumInteractiveComponentSize()
                  .testTag("toggle_subscription_details_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Description,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text =
                  if (showSubscriptionDetails) strings.hideDetailsButton
                  else strings.subscriptionDetailsButton,
                fontWeight = FontWeight.SemiBold,
              )
            }

            AnimatedVisibility(visible = showSubscriptionDetails) {
              Column(
                modifier = Modifier.padding(top = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                HorizontalDivider()
                if (sub != null) {
                  ProfileKeyValueRow(strings.subscriptionLabel, sub.planTitle.get(lang))
                  if (sub.startDateIso.isNotBlank() && sub.endDateIso.isNotBlank()) {
                    ProfileKeyValueRow(
                      if (isAr) "الفترة" else "Dönem",
                      strings.formatDateRange(sub.startDateIso, sub.endDateIso),
                      monospace = false,
                    )
                  }
                  ProfileKeyValueRow(
                    strings.paymentMethodLabel.removeSuffix(" *"),
                    paymentMethodLabel(sub.paymentMethod, strings),
                  )
                  if (sub.notes.isNotBlank()) {
                    ProfileKeyValueRow(strings.subscriptionNotesLabel, sub.notes)
                  }
                }
                studentTransactions.forEach { tx: FinancialTransaction ->
                  ProfileKeyValueRow(
                    tx.title.get(lang),
                    "${formatMoney(tx.amount, tx.currencySymbol)} • ${tx.transactionId}",
                    monospace = true,
                  )
                }
              }
            }
          }
          }

          // 6. Additional Actions Card (Account, Guardian/Emergency, Experience/Goals)
          PillTitledCard(
            title = strings.additionalActionsTitle,
            icon = Icons.Rounded.Settings,
            pillColor = MaterialTheme.colorScheme.primary,
          ) {
            if (state.currentRole == UserRole.MANAGER && permissions.canAddOrEditStudents) {
              ExpandableActionRow(
                title = strings.accountAndSecurityItem,
                icon = Icons.Rounded.VerifiedUser,
                expanded = expandedAction == 0,
                onToggle = { expandedAction = if (expandedAction == 0) null else 0 },
              ) {
                val user = item.accountUser
                val safeUsername = user?.username ?: student.nationalId.orEmpty()
                com.example.ui.components.MaskedUsernameSecurityRow(
                  username = safeUsername,
                  label = strings.managerOnlyCredentialsLabel,
                  revealContentDescription = strings.revealUsernameAction,
                  hideContentDescription = strings.hideUsernameAction,
                  copyContentDescription = strings.copyUsernameAction,
                  copiedNotice = strings.usernameCopiedNotice,
                  passwordProtectedNotice = strings.credentialsPasswordProtectedNotice,
                  testTagPrefix = "student_profile_username",
                )
                ProfileKeyValueRow(
                  if (isAr) "تغيير كلمة المرور عند أول دخول" else "İlk Giriş Şifre Değişimi",
                  if (user?.mustChangePassword == true) {
                    if (isAr) "مطلوب" else "Zorunlu"
                  } else {
                    if (isAr) "غير مطلوب" else "Gerekli Değil"
                  },
                )
              }

              HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            }

            ExpandableActionRow(
              title = strings.guardianAndEmergencyItem,
              icon = Icons.Rounded.SupervisorAccount,
              expanded = expandedAction == 1,
              onToggle = { expandedAction = if (expandedAction == 1) null else 1 },
            ) {
              if (!student.guardianName.isNullOrBlank()) {
                val relLabel = guardianRelationLabel(student.guardianRelation, strings)
                ProfileKeyValueRow(
                  strings.guardianNameLabel,
                  if (relLabel.isNotBlank()) "${student.guardianName} ($relLabel)"
                  else student.guardianName,
                )
              }
              if (!student.guardianPhone.isNullOrBlank()) {
                ProfileKeyValueRow(strings.guardianPhoneLabel, student.guardianPhone, monospace = true)
              }
              if (student.emergencyContactName.isNotBlank()) {
                ProfileKeyValueRow(
                  strings.emergencyContactNameLabel.removeSuffix(" *"),
                  "${student.emergencyContactName} (${student.emergencyContactPhone})",
                )
              }
              ProfileKeyValueRow(
                strings.minorConsentTitle.removeSuffix(" *"),
                if (student.guardianConsentConfirmed) (if (isAr) "مؤكدة" else "Onaylı")
                else (if (isAr) "غير مطلوبة / غير محددة" else "Yok"),
              )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

            ExpandableActionRow(
              title = strings.experienceAndGoalsItem,
              icon = Icons.Rounded.TrackChanges,
              expanded = expandedAction == 2,
              onToggle = { expandedAction = if (expandedAction == 2) null else 2 },
            ) {
              ProfileKeyValueRow(
                strings.priorExperienceLabel,
                student.priorSportsExperience.ifBlank { "—" },
              )
              ProfileKeyValueRow(
                strings.athleticGoalsLabel,
                student.athleticGoalsNotes.ifBlank { "—" },
              )
            }
          }

          val studentEditRequests =
            remember(state.studentEditRequests, item.id) {
              state.studentEditRequests.filter { it.studentId == item.id }
            }
          if (state.currentRole == UserRole.MANAGER && studentEditRequests.isNotEmpty()) {
            PillTitledCard(
              title = strings.studentEditRequestsTitle,
              icon = Icons.Rounded.Edit,
              pillColor = StatusExpiring,
            ) {
              studentEditRequests.take(6).forEach { req ->
                val isPending = req.status == ProfileEditRequestStatus.PENDING
                Surface(
                  shape = MaterialTheme.shapes.medium,
                  color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                  modifier = Modifier.fillMaxWidth().testTag("manager_edit_req_${req.requestId}"),
                ) {
                  Column(
                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Text(
                        text = "${strings.phoneLabel}: ${req.requestedPhone}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                      )
                      StatusBadge(
                        text =
                          when (req.status) {
                            ProfileEditRequestStatus.PENDING -> strings.requestStatusPending
                            ProfileEditRequestStatus.APPROVED -> strings.requestStatusApproved
                            ProfileEditRequestStatus.REJECTED -> strings.requestStatusRejected
                          },
                        textColor =
                          when (req.status) {
                            ProfileEditRequestStatus.PENDING -> StatusExpiring
                            ProfileEditRequestStatus.APPROVED -> StatusPresent
                            ProfileEditRequestStatus.REJECTED -> StatusAbsent
                          },
                        backgroundColor =
                          when (req.status) {
                            ProfileEditRequestStatus.PENDING -> StatusExpiringContainer
                            ProfileEditRequestStatus.APPROVED -> StatusPresentContainer
                            ProfileEditRequestStatus.REJECTED -> StatusAbsentContainer
                          },
                      )
                    }
                    val detailsJoined =
                      listOf(req.requestedEmail, req.requestedCountry, req.requestedCity, req.requestedDistrict, req.requestedStreetAddress)
                        .filter { it.isNotBlank() }
                        .joinToString(" • ")
                    if (detailsJoined.isNotBlank()) {
                      Text(text = detailsJoined, style = MaterialTheme.typography.bodySmall)
                    }
                    if (req.requestedNotes.isNotBlank()) {
                      Text(text = req.requestedNotes, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (isPending && onReviewStudentEditRequest != null && permissions.canAddOrEditStudents) {
                      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                          onClick = {
                            directScope.launch {
                              onReviewStudentEditRequest(req.requestId, true, "")
                            }
                          },
                          modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("approve_edit_req_${req.requestId}"),
                        ) {
                          Text(strings.approveEditRequestAction, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                          onClick = {
                            directScope.launch {
                              onReviewStudentEditRequest(req.requestId, false, "")
                            }
                          },
                          modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("reject_edit_req_${req.requestId}"),
                        ) {
                          Text(strings.rejectEditRequestAction)
                        }
                      }
                    }
                  }
                }
              }
            }
          }

          StudentNotesAndReportSection(
            item = item,
            state = state,
            strings = strings,
            onAddStudentNote = onAddStudentNote,
            onEditStudentNote = onEditStudentNote,
            onAddStudentNoteWithVisibility = onAddStudentNoteWithVisibility,
            onEditStudentNoteWithVisibility = onEditStudentNoteWithVisibility,
            onUpdateStudentNoteVisibility = onUpdateStudentNoteVisibility,
          )
        }
        }
      }
    }
  }

  selectedSubscriptionForDetail?.let { targetSub ->
    SubscriptionDetailModal(
      subscription = targetSub,
      studentItem = item,
      state = state,
      strings = strings,
      onCollectPayment = onCollectSubscriptionPayment,
      onRenewSubscription = onRenewSubscriptionComplete,
      onFreezeSubscription = onFreezeSubscription,
      onReactivateSubscription = onReactivateSubscription,
      onSuspendSubscription = onSuspendSubscription,
      onEditTransaction = onEditTransaction,
      onVoidTransaction = onVoidTransaction,
      onDismiss = { selectedSubscriptionForDetail = null },
      onRenewSubscriptionPartial = onRenewSubscriptionPartial,
      onRecordStudentDebt = onRecordStudentDebt,
    )
  }

  if (showRecordStudentDebtDialog && onRecordStudentDebt != null) {
    val enrolledCourseOptions =
      remember(state.courses, state.subscriptions, item, state.activeCenterId) {
        val enrolledIds =
          buildSet {
            item.enrollments.filter { it.centerId == state.activeCenterId }.forEach { add(it.courseId) }
            item.subscriptions.filter { it.centerId == state.activeCenterId }.forEach { add(it.courseId) }
            state.subscriptions
              .filter { it.studentId == student.studentId && it.centerId == state.activeCenterId }
              .forEach { add(it.courseId) }
          }
        state.courses.filter { it.course.centerId == state.activeCenterId && it.id in enrolledIds }
      }
    RecordStudentDebtDialog(
      studentItem = item,
      enrolledCourses = enrolledCourseOptions,
      initialCourseId = item.latestSubscription?.courseId,
      existingOldDebt = combinedRemainingTotal,
      currency = item.latestSubscription?.currencySymbol?.ifBlank { state.profile.currencySymbol } ?: state.profile.currencySymbol,
      strings = strings,
      onDismiss = { showRecordStudentDebtDialog = false },
      onConfirm = { refType, courseId, desc, total, paidNow, allowOver, method, dateIso, notes, isLegacy ->
        val res =
          onRecordStudentDebt(
            student.studentId,
            refType,
            courseId,
            desc,
            total,
            paidNow,
            allowOver,
            method,
            dateIso,
            notes,
            isLegacy,
          )
        if (res.isSuccess) {
          showRecordStudentDebtDialog = false
          saveSuccessNotice = true
        }
        res
      },
    )
  }

  collectingStandaloneDebt?.let { summary ->
    if (onCollectStandaloneDebt != null) {
      CollectStandaloneDebtDialog(
        summary = summary,
        currency = summary.transaction.currencySymbol.ifBlank { state.profile.currencySymbol },
        strings = strings,
        onDismiss = { collectingStandaloneDebt = null },
        onConfirm = { amount, method, dateIso, notes ->
          val res =
            onCollectStandaloneDebt(
              summary.transaction.transactionId,
              amount,
              method,
              dateIso,
              notes,
            )
          if (res.isSuccess) {
            collectingStandaloneDebt = null
            saveSuccessNotice = true
          }
          res
        },
      )
    }
  }

  if (showEnrollAdditionalCourseDialog) {
    EnrollAdditionalCourseDialog(
      studentItem = item,
      state = state,
      strings = strings,
      onDismiss = { showEnrollAdditionalCourseDialog = false },
      onConfirm = { courseId, groupId, durationMonths, customPrice, paidNow, paymentMethod, startDateIso, notes ->
        val res =
          onEnrollAdditionalCourse(
            student.studentId,
            courseId,
            groupId,
            durationMonths,
            customPrice,
            paidNow,
            paymentMethod,
            startDateIso,
            notes,
          )
        if (res.isSuccess) {
          showEnrollAdditionalCourseDialog = false
          saveSuccessNotice = true
        }
        res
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

@Composable
private fun PillTitledCard(
  title: String,
  icon: ImageVector,
  pillColor: Color,
  content: @Composable () -> Unit,
) {
  Card(
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Start,
      ) {
        Surface(
          shape =
            RoundedCornerShape(
              topStart = 18.dp,
              topEnd = 4.dp,
              bottomStart = 4.dp,
              bottomEnd = 18.dp,
            ),
          color = pillColor,
          contentColor = Color.White,
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = icon,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = title,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }
      Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        content()
      }
    }
  }
}

@Composable
private fun AthleticTile(
  label: String,
  value: String,
  icon: ImageVector,
  iconTint: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = MaterialTheme.shapes.medium,
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
    modifier = modifier,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = iconTint,
        modifier = Modifier.size(22.dp),
      )
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = label,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = value,
          style = MaterialTheme.typography.bodySmall,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
private fun TwoColumnDetailRow(
  leftLabel: String,
  leftValue: String,
  rightLabel: String,
  rightValue: String,
  leftMonospace: Boolean = false,
  rightMonospace: Boolean = false,
  leftLtrIsolated: Boolean = false,
) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    verticalAlignment = Alignment.Top,
  ) {
    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Text(
        text = leftLabel,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      if (leftLtrIsolated) {
        androidx.compose.runtime.CompositionLocalProvider(
          androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr,
        ) {
          Text(
            text = com.example.ui.components.isolateBidiLtrText(leftValue),
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold,
            fontFamily = if (leftMonospace) FontFamily.Monospace else FontFamily.Default,
          )
        }
      } else {
        Text(
          text = leftValue,
          style = MaterialTheme.typography.bodySmall,
          fontWeight = FontWeight.Bold,
          fontFamily = if (leftMonospace) FontFamily.Monospace else FontFamily.Default,
        )
      }
    }
    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Text(
        text = rightLabel,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = rightValue,
        style = MaterialTheme.typography.bodySmall,
        fontWeight = FontWeight.Bold,
        fontFamily = if (rightMonospace) FontFamily.Monospace else FontFamily.Default,
      )
    }
  }
}

@Composable
private fun ExpandableActionRow(
  title: String,
  icon: ImageVector,
  expanded: Boolean,
  onToggle: () -> Unit,
  content: @Composable () -> Unit,
) {
  Column(modifier = Modifier.fillMaxWidth()) {
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .minimumInteractiveComponentSize()
          .clickable(onClick = onToggle)
          .padding(vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(20.dp),
      )
      Text(
        text = title,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.weight(1f),
      )
      Icon(
        imageVector =
          if (expanded) Icons.Rounded.ExpandLess else Icons.AutoMirrored.Rounded.KeyboardArrowRight,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    AnimatedVisibility(visible = expanded) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(start = 30.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        content()
      }
    }
  }
}

@Composable
private fun ProfileKeyValueRow(
  label: String,
  value: String,
  monospace: Boolean = false,
  valueColor: Color = MaterialTheme.colorScheme.onSurface,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.Top,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.weight(0.45f),
    )
    Spacer(modifier = Modifier.width(8.dp))
    Text(
      text = value,
      style = MaterialTheme.typography.bodySmall,
      fontWeight = FontWeight.SemiBold,
      fontFamily = if (monospace) FontFamily.Monospace else FontFamily.Default,
      color = valueColor,
      modifier = Modifier.weight(0.55f),
    )
  }
}

private fun guardianRelationLabel(relation: GuardianRelation?, strings: AppStrings): String =
  when (relation) {
    GuardianRelation.FATHER -> strings.relationFather
    GuardianRelation.MOTHER -> strings.relationMother
    GuardianRelation.SIBLING -> strings.relationSibling
    GuardianRelation.RELATIVE -> strings.relationRelative
    GuardianRelation.LEGAL_GUARDIAN -> strings.relationLegalGuardian
    null -> ""
  }

internal fun paymentMethodLabel(method: PaymentMethod, strings: AppStrings): String =
  when (method) {
    PaymentMethod.CASH -> strings.paymentCash
    PaymentMethod.BANK_TRANSFER -> strings.paymentBankTransfer
    PaymentMethod.CARD -> strings.paymentCard
  }
