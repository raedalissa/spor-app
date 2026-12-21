package com.example.ui.screens.manager

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.localization.AppStrings
import com.example.model.AppLanguage
import com.example.model.ConversationStatus
import com.example.model.DirectConversation
import com.example.model.DirectMessage
import com.example.model.FinancialTransaction
import com.example.model.MessageErrorCode
import com.example.model.MessageException
import com.example.model.PaymentMethod
import com.example.model.ProfileEditRequestStatus
import com.example.model.ReceivableReferenceType
import com.example.model.RenewalType
import com.example.model.Student
import com.example.model.StudentListItem
import com.example.model.StudentProfileEditRequest
import com.example.model.StudentRegistrationRequest
import com.example.model.Subscription
import com.example.model.SubscriptionStatus
import com.example.ui.components.StatusBadge
import com.example.ui.components.formatMoney
import com.example.ui.theme.StatusAbsent
import com.example.ui.theme.StatusAbsentContainer
import com.example.ui.theme.StatusExpiring
import com.example.ui.theme.StatusExpiringContainer
import com.example.ui.theme.StatusPresent
import com.example.ui.theme.StatusPresentContainer
import com.example.ui.viewmodel.AcademyUiState

private const val STUDENTS_PAGE_SIZE = 10

@Composable
fun StudentsScreen(
  state: AcademyUiState,
  strings: AppStrings,
  onRegisterStudent: (StudentRegistrationRequest) -> Unit,
  onCheckNationalId: suspend (String, String) -> Boolean,
  onClearRegistrationFeedback: () -> Unit,
  onUpdateFullStudent: suspend (Student) -> Result<Unit>,
  onSaveEditedMember: (suspend (Student, String?, String?, String?, Boolean?) -> Result<Unit>)? = null,
  onRenewSubscription: (String) -> Unit,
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
  onAddStudentNote: (suspend (studentId: String, title: String, details: String) -> Result<com.example.model.StudentNote>)? = null,
  onEditStudentNote: (suspend (noteId: String, newTitle: String, newDetails: String, reason: String) -> Result<com.example.model.StudentNote>)? = null,
  onAddStudentNoteWithVisibility: (suspend (studentId: String, title: String, details: String, visibleToStudent: Boolean) -> Result<com.example.model.StudentNote>)? = null,
  onEditStudentNoteWithVisibility: (suspend (noteId: String, newTitle: String, newDetails: String, reason: String, visibleToStudent: Boolean?) -> Result<com.example.model.StudentNote>)? = null,
  onUpdateStudentNoteVisibility: (suspend (noteId: String, visibleToStudent: Boolean) -> Result<com.example.model.StudentNote>)? = null,
  onReviewStudentEditRequest: (suspend (requestId: String, approve: Boolean, reviewNote: String) -> Result<StudentProfileEditRequest>)? = null,
  modifier: Modifier = Modifier,
) {
  var query by remember { mutableStateOf("") }
  var selectedFilter by remember { mutableStateOf<SubscriptionStatus?>(null) }
  var showAddModal by remember { mutableStateOf(false) }
  var selectedStudent by remember { mutableStateOf<StudentListItem?>(null) }
  var directEditStudent by remember { mutableStateOf<StudentListItem?>(null) }
  var visibleLimit by remember { mutableIntStateOf(STUDENTS_PAGE_SIZE) }

  val permissions = state.permissions

  LaunchedEffect(state.lastRegistrationResult) {
    if (state.lastRegistrationResult != null) {
      showAddModal = false
    }
  }

  LaunchedEffect(query, selectedFilter) {
    visibleLimit = STUDENTS_PAGE_SIZE
  }

  val allCount = state.students.size
  val activeCount =
    remember(state.students) {
      state.students.count { it.subscriptionStatus == SubscriptionStatus.ACTIVE }
    }
  val expiringCount =
    remember(state.students) {
      state.students.count { it.subscriptionStatus == SubscriptionStatus.EXPIRING_SOON }
    }
  val expiredCount =
    remember(state.students) {
      state.students.count { it.subscriptionStatus == SubscriptionStatus.EXPIRED }
    }
  val frozenCount =
    remember(state.students) {
      state.students.count {
        it.subscriptionStatus == SubscriptionStatus.FROZEN ||
          it.subscriptions.any { s -> s.status == SubscriptionStatus.FROZEN }
      }
    }
  val suspendedCount =
    remember(state.students) {
      state.students.count {
        it.subscriptionStatus == SubscriptionStatus.SUSPENDED ||
          it.subscriptions.any { s -> s.status == SubscriptionStatus.SUSPENDED }
      }
    }

  val filteredStudents =
    remember(state.students, query, selectedFilter) {
      val q = query.trim()
      state.students.filter { student ->
        val matchesQuery =
          q.isEmpty() ||
            student.name.ar.contains(q, ignoreCase = true) ||
            student.name.tr.contains(q, ignoreCase = true) ||
            student.phone.contains(q, ignoreCase = true) ||
            student.student.secondaryPhone.orEmpty().contains(q, ignoreCase = true) ||
            student.student.studentId.contains(q, ignoreCase = true) ||
            student.student.nationalId.orEmpty().contains(q, ignoreCase = true) ||
            student.enrolledCourseTitle.ar.contains(q, ignoreCase = true) ||
            student.enrolledCourseTitle.tr.contains(q, ignoreCase = true) ||
            student.courses.any { c ->
              c.title.ar.contains(q, ignoreCase = true) || c.title.tr.contains(q, ignoreCase = true)
            } ||
            student.primaryGroup?.name?.ar.orEmpty().contains(q, ignoreCase = true) ||
            student.primaryGroup?.name?.tr.orEmpty().contains(q, ignoreCase = true) ||
            student.groups.any { g ->
              g.name.ar.contains(q, ignoreCase = true) || g.name.tr.contains(q, ignoreCase = true)
            }
        val matchesStatus =
          selectedFilter == null ||
            student.subscriptionStatus == selectedFilter ||
            student.subscriptions.any { it.status == selectedFilter }
        matchesQuery && matchesStatus
      }
    }

  val pagedStudents =
    remember(filteredStudents, visibleLimit) {
      filteredStudents.take(visibleLimit)
    }
  val hasMore = pagedStudents.size < filteredStudents.size

  val listState = rememberLazyListState()

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    floatingActionButton = {
      if (permissions.canAddOrEditStudents) {
        FloatingActionButton(
          onClick = {
            onClearRegistrationFeedback()
            showAddModal = true
          },
          containerColor = MaterialTheme.colorScheme.primary,
          contentColor = MaterialTheme.colorScheme.onPrimary,
          modifier = Modifier.testTag("add_student_fab"),
        ) {
          Icon(imageVector = Icons.Rounded.Add, contentDescription = strings.addStudentTitle)
        }
      }
    },
  ) { innerPadding ->
    BoxWithConstraints(
      modifier =
        Modifier.fillMaxSize()
          .padding(innerPadding)
          .imePadding(),
      contentAlignment = Alignment.TopCenter,
    ) {
      val useTwoColumns = maxWidth >= 720.dp

      Column(
        modifier =
          Modifier.fillMaxSize()
            .widthIn(max = 1040.dp)
            .padding(horizontal = 16.dp),
      ) {
        Spacer(modifier = Modifier.height(12.dp))

        // 1. Multi-field Search Bar inside clean white card container
        OutlinedTextField(
          value = query,
          onValueChange = { query = it },
          placeholder = {
            Text(
              text = strings.expandedSectionSearchHint,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          },
          leadingIcon = {
            Icon(
              imageVector = Icons.Rounded.Search,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
          },
          trailingIcon = {
            if (query.isNotEmpty()) {
              IconButton(
                onClick = { query = "" },
                modifier = Modifier.minimumInteractiveComponentSize().testTag("students_search_clear"),
              ) {
                Icon(imageVector = Icons.Rounded.Close, contentDescription = strings.resetFiltersLabel)
              }
            }
          },
          singleLine = true,
          shape = RoundedCornerShape(16.dp),
          colors =
            OutlinedTextFieldDefaults.colors(
              focusedContainerColor = MaterialTheme.colorScheme.surface,
              unfocusedContainerColor = MaterialTheme.colorScheme.surface,
              focusedBorderColor = MaterialTheme.colorScheme.primary,
              unfocusedBorderColor = MaterialTheme.colorScheme.outline,
            ),
          modifier = Modifier.fillMaxWidth().testTag("students_search_input"),
        )

        Spacer(modifier = Modifier.height(10.dp))

        // 2. Functional Filter Chips with live subscription counts + visible pagination indicator
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(
            modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            FilterChip(
              selected = selectedFilter == null,
              onClick = { selectedFilter = null },
              label = { Text("${strings.allLabel} ($allCount)", fontWeight = FontWeight.SemiBold) },
              colors =
                FilterChipDefaults.filterChipColors(
                  selectedContainerColor = MaterialTheme.colorScheme.primary,
                  selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                ),
              modifier = Modifier.testTag("filter_chip_ALL"),
            )
            FilterChip(
              selected = selectedFilter == SubscriptionStatus.ACTIVE,
              onClick = { selectedFilter = SubscriptionStatus.ACTIVE },
              label = { Text("${strings.activeLabel} ($activeCount)", fontWeight = FontWeight.SemiBold) },
              colors =
                FilterChipDefaults.filterChipColors(
                  selectedContainerColor = StatusPresent,
                  selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                ),
              modifier = Modifier.testTag("filter_chip_ACTIVE"),
            )
            FilterChip(
              selected = selectedFilter == SubscriptionStatus.EXPIRING_SOON,
              onClick = { selectedFilter = SubscriptionStatus.EXPIRING_SOON },
              label = {
                Text(
                  "${strings.expiringSoonLabel} ($expiringCount)",
                  fontWeight = FontWeight.SemiBold,
                )
              },
              colors =
                FilterChipDefaults.filterChipColors(
                  selectedContainerColor = StatusExpiring,
                  selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                ),
              modifier = Modifier.testTag("filter_chip_EXPIRING_SOON"),
            )
            FilterChip(
              selected = selectedFilter == SubscriptionStatus.EXPIRED,
              onClick = { selectedFilter = SubscriptionStatus.EXPIRED },
              label = { Text("${strings.expiredLabel} ($expiredCount)", fontWeight = FontWeight.SemiBold) },
              colors =
                FilterChipDefaults.filterChipColors(
                  selectedContainerColor = StatusAbsent,
                  selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                ),
              modifier = Modifier.testTag("filter_chip_EXPIRED"),
            )
            FilterChip(
              selected = selectedFilter == SubscriptionStatus.FROZEN,
              onClick = { selectedFilter = SubscriptionStatus.FROZEN },
              label = { Text("${strings.frozenLabel} ($frozenCount)", fontWeight = FontWeight.SemiBold) },
              modifier = Modifier.testTag("filter_chip_FROZEN"),
            )
            FilterChip(
              selected = selectedFilter == SubscriptionStatus.SUSPENDED,
              onClick = { selectedFilter = SubscriptionStatus.SUSPENDED },
              label = { Text("${strings.suspendedLabel} ($suspendedCount)", fontWeight = FontWeight.SemiBold) },
              modifier = Modifier.testTag("filter_chip_SUSPENDED"),
            )
          }

          if (filteredStudents.isNotEmpty()) {
            Surface(
              shape = RoundedCornerShape(50),
              color = MaterialTheme.colorScheme.primaryContainer,
              modifier = Modifier.semantics(mergeDescendants = true) {},
            ) {
              Text(
                text = "${pagedStudents.size} / ${filteredStudents.size}",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                maxLines = 1,
                softWrap = false,
                modifier =
                  Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    .testTag("students_pagination_count"),
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(8.dp))

        val pendingEditRequests =
          remember(state.studentEditRequests) {
            state.studentEditRequests.filter { it.status == ProfileEditRequestStatus.PENDING }
          }
        if (pendingEditRequests.isNotEmpty() && permissions.canAddOrEditStudents) {
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = StatusExpiringContainer,
            border = BorderStroke(1.dp, StatusExpiring.copy(alpha = 0.45f)),
            modifier =
              Modifier.fillMaxWidth()
                .padding(bottom = 8.dp)
                .clickable {
                  val firstStuId = pendingEditRequests.first().studentId
                  selectedStudent = state.students.firstOrNull { it.id == firstStuId }
                }
                .testTag("pending_student_edit_requests_banner"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "${strings.pendingEditRequestsBadge}: ${pendingEditRequests.size}",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = StatusExpiring,
              )
              Text(
                text = strings.viewAllAction,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = StatusExpiring,
              )
            }
          }
        }

        // 3. Empty States vs Paginated Student Cards
        when {
          state.students.isEmpty() -> {
            Box(
              modifier = Modifier.fillMaxSize().testTag("students_empty_academy"),
              contentAlignment = Alignment.Center,
            ) {
              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(24.dp),
              ) {
                Surface(
                  shape = CircleShape,
                  color = MaterialTheme.colorScheme.primaryContainer,
                  modifier = Modifier.size(68.dp),
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Icon(
                      imageVector = Icons.Rounded.Groups,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.size(34.dp),
                    )
                  }
                }
                Text(
                  text = strings.emptyStudentsTitle,
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  textAlign = TextAlign.Center,
                )
                Text(
                  text = strings.emptyStudentsSubtitle,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  textAlign = TextAlign.Center,
                )
                if (permissions.canAddOrEditStudents) {
                  Spacer(modifier = Modifier.height(4.dp))
                  Button(
                    onClick = {
                      onClearRegistrationFeedback()
                      showAddModal = true
                    },
                    modifier = Modifier.minimumInteractiveComponentSize(),
                  ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.addStudentTitle, fontWeight = FontWeight.Bold)
                  }
                }
              }
            }
          }

          filteredStudents.isEmpty() -> {
            Box(
              modifier = Modifier.fillMaxSize().testTag("students_empty_search"),
              contentAlignment = Alignment.Center,
            ) {
              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(24.dp),
              ) {
                Surface(
                  shape = CircleShape,
                  color = MaterialTheme.colorScheme.surfaceVariant,
                  modifier = Modifier.size(64.dp),
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Icon(
                      imageVector = Icons.Rounded.SearchOff,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.size(32.dp),
                    )
                  }
                }
                Text(
                  text = strings.noMatchingStudents,
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.onSurface,
                  textAlign = TextAlign.Center,
                )
                OutlinedButton(
                  onClick = {
                    query = ""
                    selectedFilter = null
                  },
                  modifier =
                    Modifier.minimumInteractiveComponentSize()
                      .testTag("reset_students_filters_button"),
                ) {
                  Text(strings.resetFiltersLabel, fontWeight = FontWeight.SemiBold)
                }
              }
            }
          }

          else -> {
            LazyColumn(
              state = listState,
              contentPadding = PaddingValues(top = 2.dp, bottom = 92.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
              modifier = Modifier.fillMaxSize().testTag("students_lazy_list"),
            ) {
              if (useTwoColumns) {
                val rows = pagedStudents.chunked(2)
                items(
                  items = rows,
                  key = { pair -> pair.joinToString("_") { it.id } },
                ) { pair ->
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                  ) {
                    pair.forEach { studentItem ->
                      StudentListCard(
                        student = studentItem,
                        currencySymbol = state.profile.currencySymbol,
                        strings = strings,
                        language = state.language,
                        canEdit = permissions.canAddOrEditStudents,
                        onClick = { selectedStudent = studentItem },
                        onEditClick = { directEditStudent = studentItem },
                        modifier = Modifier.weight(1f),
                      )
                    }
                    if (pair.size == 1) {
                      Spacer(modifier = Modifier.weight(1f))
                    }
                  }
                }
              } else {
                items(pagedStudents, key = { it.id }) { studentItem ->
                  StudentListCard(
                    student = studentItem,
                    currencySymbol = state.profile.currencySymbol,
                    strings = strings,
                    language = state.language,
                    canEdit = permissions.canAddOrEditStudents,
                    onClick = { selectedStudent = studentItem },
                    onEditClick = { directEditStudent = studentItem },
                  )
                }
              }

              if (hasMore) {
                item(key = "load_more_footer") {
                  OutlinedButton(
                    onClick = {
                      visibleLimit =
                        (visibleLimit + STUDENTS_PAGE_SIZE).coerceAtMost(filteredStudents.size)
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors =
                      ButtonDefaults.outlinedButtonColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.primary,
                      ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                    modifier =
                      Modifier.fillMaxWidth()
                        .height(48.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("load_more_students_button"),
                  ) {
                    Text(
                      text =
                        "${strings.loadMoreLabel} (${pagedStudents.size} / ${filteredStudents.size})",
                      fontWeight = FontWeight.Bold,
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

  if (showAddModal) {
    UnifiedMemberFormModal(
      mode = MemberFormMode.ADD,
      initialItem = null,
      state = state,
      strings = strings,
      onCheckNationalId = onCheckNationalId,
      onSubmitAdd = onRegisterStudent,
      onCancel = {
        onClearRegistrationFeedback()
        showAddModal = false
      },
    )
  }

  directEditStudent?.let { current ->
    val fresh = state.students.find { it.id == current.id } ?: current
    UnifiedMemberFormModal(
      mode = MemberFormMode.EDIT,
      initialItem = fresh,
      state = state,
      strings = strings,
      onCheckNationalId = onCheckNationalId,
      onSubmitEdit = { updatedStudent, courseId, groupId, newPassword, mustChangePassword ->
        if (onSaveEditedMember != null) {
          onSaveEditedMember(updatedStudent, courseId, groupId, newPassword, mustChangePassword)
        } else {
          onUpdateFullStudent(updatedStudent)
        }
      },
      onCancel = { directEditStudent = null },
      onEditSavedSuccess = {
        directEditStudent = null
      },
    )
  }

  state.lastRegistrationResult?.let { regResult ->
    StudentRegistrationSuccessDialog(
      result = regResult,
      strings = strings,
      onDismiss = onClearRegistrationFeedback,
    )
  }

  selectedStudent?.let { current ->
    val fresh = state.students.find { it.id == current.id } ?: current
    StudentProfileModal(
      item = fresh,
      state = state,
      strings = strings,
      onRenewSubscription = onRenewSubscription,
      onCheckNationalId = onCheckNationalId,
      onSaveEditedStudent = onUpdateFullStudent,
      onSaveEditedMember = onSaveEditedMember,
      onEnrollAdditionalCourse = onEnrollAdditionalCourse,
      onCollectSubscriptionPayment = onCollectSubscriptionPayment,
      onRenewSubscriptionComplete = onRenewSubscriptionComplete,
      onFreezeSubscription = onFreezeSubscription,
      onReactivateSubscription = onReactivateSubscription,
      onSuspendSubscription = onSuspendSubscription,
      onEditTransaction = onEditTransaction,
      onVoidTransaction = onVoidTransaction,
      onOpenDirectConversation = onOpenDirectConversation,
      onSendDirectReply = onSendDirectReply,
      onUpdateConversationStatus = onUpdateConversationStatus,
      onSelectConversation = onSelectConversation,
      onEditDirectMessage = onEditDirectMessage,
      onDeleteDirectMessage = onDeleteDirectMessage,
      onAddStudentNote = onAddStudentNote,
      onEditStudentNote = onEditStudentNote,
      onAddStudentNoteWithVisibility = onAddStudentNoteWithVisibility,
      onEditStudentNoteWithVisibility = onEditStudentNoteWithVisibility,
      onUpdateStudentNoteVisibility = onUpdateStudentNoteVisibility,
      onReviewStudentEditRequest = onReviewStudentEditRequest,
      onRenewSubscriptionPartial = onRenewSubscriptionPartial,
      onRecordStudentDebt = onRecordStudentDebt,
      onCollectStandaloneDebt = onCollectStandaloneDebt,
      onDismiss = { selectedStudent = null },
    )
  }
}

@Composable
private fun StudentListCard(
  student: StudentListItem,
  currencySymbol: String,
  strings: AppStrings,
  language: AppLanguage,
  canEdit: Boolean,
  onClick: () -> Unit,
  onEditClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val statusVisuals = subscriptionStatusVisuals(student.subscriptionStatus, strings)
  val statusText =
    if (student.subscriptionStatus == SubscriptionStatus.EXPIRING_SOON) {
      "${student.daysRemaining} ${strings.daysLeftSuffix}"
    } else {
      statusVisuals.label
    }
  val statusColor = statusVisuals.foreground
  val statusBg = statusVisuals.background

  val groupName = student.primaryGroup?.name?.get(language).orEmpty()
  val extraCoursesSuffix =
    if (student.courses.size > 1) " (+${student.courses.size - 1})" else ""
  val courseAndGroup =
    if (groupName.isNotBlank()) {
      "${student.enrolledCourseTitle.get(language)}$extraCoursesSuffix • $groupName"
    } else {
      "${student.enrolledCourseTitle.get(language)}$extraCoursesSuffix"
    }

  Card(
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    modifier =
      modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(16.dp))
        .clickable(onClick = onClick)
        .testTag("student_card_${student.id}"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Avatar at start
      Box(
        modifier =
          Modifier.size(54.dp)
            .clip(CircleShape)
            .border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f), CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
      ) {
        if (!student.student.photoUri.isNullOrBlank()) {
          AsyncImage(
            model = student.student.photoUri,
            contentDescription = student.name.get(language),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().clip(CircleShape),
          )
        } else {
          Icon(
            imageVector = Icons.Rounded.Person,
            contentDescription = student.name.get(language),
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(28.dp),
          )
        }
      }

      // Main details in center
      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Text(
          text = student.name.get(language),
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )

        Text(
          text = courseAndGroup,
          style = MaterialTheme.typography.bodySmall,
          fontWeight = FontWeight.Medium,
          color = MaterialTheme.colorScheme.primary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.EmojiEvents,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(13.dp),
          )
          Text(
            text = "${student.beltOrLevel.get(language)} • ${strings.attendanceRateLabel}: ${student.attendanceRate}%",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Phone,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(13.dp),
          )
          CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Text(
              text = student.phone,
              style = MaterialTheme.typography.labelSmall,
              fontFamily = FontFamily.Monospace,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
            )
          }
          if (student.remainingAmount > 0) {
            Text(
              text = "• ${formatMoney(student.remainingAmount, currencySymbol)}",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.SemiBold,
              color = StatusExpiring,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }

      // Status Pill at end (single edit entry point lives in StudentProfileDialog hero section)
      Column(
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        StatusBadge(
          text = statusText,
          textColor = statusColor,
          backgroundColor = statusBg,
        )
      }
    }
  }
}
