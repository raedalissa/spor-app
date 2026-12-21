package com.example.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.ProfileDocumentStorage
import com.example.domain.QrTokenCodec
import com.example.domain.RegistrationDateCalculator
import com.example.localization.AppStrings
import com.example.model.AppLanguage
import com.example.model.Coach
import com.example.model.CoachAssignmentHistory
import com.example.model.CoachDocument
import com.example.model.CoachDocumentType
import com.example.model.CoachEvaluation
import com.example.model.CoachProfileAuditLog
import com.example.model.CoachProfileDetails
import com.example.model.ProfileOperationException
import com.example.ui.theme.StatusPresent
import com.example.ui.theme.StatusPresentContainer
import kotlinx.coroutines.launch

@Composable
fun CoachCvProfileSectionCard(
  coach: Coach,
  details: CoachProfileDetails?,
  strings: AppStrings,
  isReadOnly: Boolean,
  onSaveProfileDetails: (suspend (CoachProfileDetails, String) -> Result<CoachProfileDetails>)? = null,
) {
  val scope = rememberCoroutineScope()
  var showEditDialog by remember { mutableStateOf(false) }
  var savedBanner by remember { mutableStateOf(false) }

  val effectiveJoinDate =
    RegistrationDateCalculator.formatCoachJoinDateOrDash(
      details?.joinDateIso,
      coach.createdAtEpochMs,
    )
  val editableJoinDate =
    RegistrationDateCalculator.formatCoachJoinDateOrEmpty(
      details?.joinDateIso,
      coach.createdAtEpochMs,
    )

  Card(
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
    modifier = Modifier.fillMaxWidth().testTag("coach_cv_profile_card"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          modifier = Modifier.weight(1f),
        ) {
          Icon(Icons.Rounded.Badge, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
          Text(
            text = strings.coachSectionCv,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
        }
        if (!isReadOnly && onSaveProfileDetails != null) {
          OutlinedButton(
            onClick = {
              savedBanner = false
              showEditDialog = true
            },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("coach_edit_cv_btn"),
          ) {
            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(strings.editActionShort)
          }
        }
      }

      if (savedBanner) {
        Surface(
          shape = MaterialTheme.shapes.medium,
          color = StatusPresentContainer,
          modifier = Modifier.fillMaxWidth().testTag("coach_cv_saved_banner"),
        ) {
          Text(
            text = strings.coachProfileSavedNotice,
            style = MaterialTheme.typography.bodySmall,
            color = StatusPresent,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(10.dp),
          )
        }
      }

      ProfileDetailLine(strings.coachJoinDateLabel, effectiveJoinDate)
      ProfileDetailLine(strings.coachBioLabel, details?.bio.orEmpty())
      ProfileDetailLine(strings.coachQualificationsLabel, details?.qualifications.orEmpty())
      ProfileDetailLine(strings.coachCertificationsLabel, details?.certifications.orEmpty())
      ProfileDetailLine(strings.coachCompletedCoursesLabel, details?.completedCourses.orEmpty())
      ProfileDetailLine(strings.coachExperienceLabel, details?.experience.orEmpty())
      ProfileDetailLine(strings.coachAchievementsLabel, details?.achievements.orEmpty())
      ProfileDetailLine(strings.coachSkillsLabel, details?.skills.orEmpty())
      if (!isReadOnly) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
        ProfileDetailLine(strings.coachAdminNotesLabel, details?.adminNotes.orEmpty())
        Text(
          text =
            "${strings.allowCoachViewFinanceLabel}: " +
              if (details?.allowCoachViewFinance != false) "✓" else "✕",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.primary,
          fontWeight = FontWeight.SemiBold,
        )
      }
    }
  }

  if (showEditDialog && !isReadOnly && onSaveProfileDetails != null) {
    var joinDateIso by remember(details, coach) { mutableStateOf(editableJoinDate) }
    var bio by remember(details) { mutableStateOf(details?.bio.orEmpty()) }
    var qualifications by remember(details) { mutableStateOf(details?.qualifications.orEmpty()) }
    var certifications by remember(details) { mutableStateOf(details?.certifications.orEmpty()) }
    var completedCourses by remember(details) { mutableStateOf(details?.completedCourses.orEmpty()) }
    var experience by remember(details) { mutableStateOf(details?.experience.orEmpty()) }
    var achievements by remember(details) { mutableStateOf(details?.achievements.orEmpty()) }
    var skills by remember(details) { mutableStateOf(details?.skills.orEmpty()) }
    var adminNotes by remember(details) { mutableStateOf(details?.adminNotes.orEmpty()) }
    var allowFinance by remember(details) { mutableStateOf(details?.allowCoachViewFinance != false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    SafeFormDialog(
      title = strings.coachSectionCv,
      onDismissRequest = { showEditDialog = false },
      footer = {
        TextButton(onClick = { showEditDialog = false }) { Text(strings.cancelLabel) }
        Button(
          onClick = {
            errorMsg = null
            scope.launch {
              val payload =
                CoachProfileDetails(
                  coachId = coach.coachId,
                  centerId = coach.centerId,
                  joinDateIso = joinDateIso.trim(),
                  bio = bio.trim(),
                  qualifications = qualifications.trim(),
                  certifications = certifications.trim(),
                  completedCourses = completedCourses.trim(),
                  experience = experience.trim(),
                  achievements = achievements.trim(),
                  skills = skills.trim(),
                  adminNotes = adminNotes.trim(),
                  allowCoachViewFinance = allowFinance,
                )
              onSaveProfileDetails(payload, "Manager profile update")
                .onSuccess {
                  savedBanner = true
                  showEditDialog = false
                }
                .onFailure { err ->
                  errorMsg =
                    (err as? ProfileOperationException)?.let { strings.profileErrorMessage(it.code) }
                      ?: err.message
                }
            }
          },
          modifier = Modifier.testTag("coach_save_cv_btn"),
        ) {
          Text(strings.saveCoachProfileAction)
        }
      },
    ) {
      if (errorMsg != null) {
        Text(text = errorMsg.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
      }
      OutlinedTextField(
        value = joinDateIso,
        onValueChange = { joinDateIso = it },
        label = { Text(strings.coachJoinDateLabel) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("coach_cv_join_date_input"),
      )
      OutlinedTextField(
        value = bio,
        onValueChange = { bio = it },
        label = { Text(strings.coachBioLabel) },
        minLines = 2,
        modifier = Modifier.fillMaxWidth().testTag("coach_cv_bio_input"),
      )
      OutlinedTextField(
        value = qualifications,
        onValueChange = { qualifications = it },
        label = { Text(strings.coachQualificationsLabel) },
        minLines = 2,
        modifier = Modifier.fillMaxWidth().testTag("coach_cv_qualifications_input"),
      )
      OutlinedTextField(
        value = certifications,
        onValueChange = { certifications = it },
        label = { Text(strings.coachCertificationsLabel) },
        minLines = 2,
        modifier = Modifier.fillMaxWidth(),
      )
      OutlinedTextField(
        value = completedCourses,
        onValueChange = { completedCourses = it },
        label = { Text(strings.coachCompletedCoursesLabel) },
        minLines = 2,
        modifier = Modifier.fillMaxWidth(),
      )
      OutlinedTextField(
        value = experience,
        onValueChange = { experience = it },
        label = { Text(strings.coachExperienceLabel) },
        minLines = 2,
        modifier = Modifier.fillMaxWidth(),
      )
      OutlinedTextField(
        value = achievements,
        onValueChange = { achievements = it },
        label = { Text(strings.coachAchievementsLabel) },
        minLines = 2,
        modifier = Modifier.fillMaxWidth(),
      )
      OutlinedTextField(
        value = skills,
        onValueChange = { skills = it },
        label = { Text(strings.coachSkillsLabel) },
        minLines = 2,
        modifier = Modifier.fillMaxWidth(),
      )
      OutlinedTextField(
        value = adminNotes,
        onValueChange = { adminNotes = it },
        label = { Text(strings.coachAdminNotesLabel) },
        minLines = 2,
        modifier = Modifier.fillMaxWidth(),
      )
      Row(
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = strings.allowCoachViewFinanceLabel,
          style = MaterialTheme.typography.bodySmall,
          modifier = Modifier.weight(1f).padding(end = 8.dp),
        )
        Switch(
          checked = allowFinance,
          onCheckedChange = { allowFinance = it },
          modifier = Modifier.testTag("coach_allow_view_finance_switch"),
        )
      }
    }
  }
}

@Composable
fun CoachDocumentsSectionCard(
  coach: Coach,
  centerId: String,
  documents: List<CoachDocument>,
  strings: AppStrings,
  isReadOnly: Boolean,
  onAddDocument: (suspend (coachId: String, title: String, docType: CoachDocumentType, relativePath: String, mimeType: String, issueDateIso: String, notes: String) -> Result<CoachDocument>)? = null,
  onDeleteDocument: (suspend (documentId: String, reason: String) -> Result<Unit>)? = null,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  var showAddDocDialog by remember { mutableStateOf(false) }
  var docErrorMsg by remember { mutableStateOf<String?>(null) }

  Card(
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
    modifier = Modifier.fillMaxWidth().testTag("coach_documents_card"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          modifier = Modifier.weight(1f),
        ) {
          Icon(Icons.Rounded.AttachFile, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
          Text(
            text = "${strings.coachDocumentsTitle} (${documents.size})",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
        }
        if (!isReadOnly && onAddDocument != null) {
          OutlinedButton(
            onClick = {
              docErrorMsg = null
              showAddDocDialog = true
            },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("coach_add_doc_btn"),
          ) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(strings.addDocumentAction)
          }
        }
      }

      if (docErrorMsg != null) {
        Text(text = docErrorMsg.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
      }

      if (documents.isEmpty()) {
        Text(
          text = strings.noDocumentsAttachedYet,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      } else {
        documents.forEach { doc ->
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            modifier = Modifier.fillMaxWidth().testTag("coach_doc_item_${doc.documentId}"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(Icons.Rounded.Description, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(text = doc.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                val typeLabel = docTypeLabel(doc.docType, strings)
                val datePart = doc.issueDateIso.ifBlank { RegistrationDateCalculator.epochMsToIso(doc.createdAtEpochMs) }
                Text(
                  text = "$typeLabel • $datePart",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (doc.notes.isNotBlank()) {
                  Text(text = doc.notes, style = MaterialTheme.typography.bodySmall)
                }
              }
              IconButton(
                onClick = {
                  CoachPdfReportGenerator.openDocumentFile(context, doc.relativePath, centerId, doc.mimeType)
                    .onFailure { err ->
                      docErrorMsg =
                        (err as? ProfileOperationException)?.let { strings.profileErrorMessage(it.code) }
                          ?: err.message
                    }
                },
                modifier = Modifier.minimumInteractiveComponentSize().testTag("coach_open_doc_${doc.documentId}"),
              ) {
                Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = strings.openDocumentAction)
              }
              if (!isReadOnly && onDeleteDocument != null) {
                IconButton(
                  onClick = {
                    scope.launch {
                      onDeleteDocument(doc.documentId, "Manager removed document")
                        .onFailure { err -> docErrorMsg = err.message }
                    }
                  },
                  modifier = Modifier.minimumInteractiveComponentSize().testTag("coach_delete_doc_${doc.documentId}"),
                ) {
                  Icon(
                    Icons.Rounded.DeleteOutline,
                    contentDescription = strings.deleteDocumentAction,
                    tint = MaterialTheme.colorScheme.error,
                  )
                }
              }
            }
          }
        }
      }
    }
  }

  if (showAddDocDialog && !isReadOnly && onAddDocument != null) {
    var title by remember { mutableStateOf("") }
    var docType by remember { mutableStateOf(CoachDocumentType.CERTIFICATE) }
    var issueDateIso by remember { mutableStateOf(RegistrationDateCalculator.todayIso()) }
    var notes by remember { mutableStateOf("") }
    var storedRelativePath by remember { mutableStateOf("") }
    var storedMimeType by remember { mutableStateOf("application/pdf") }
    var modalError by remember { mutableStateOf<String?>(null) }

    val imagePicker =
      rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
          ProfileDocumentStorage.copyDocumentFromUri(context, uri, centerId, coach.coachId)
            .onSuccess { (relPath, mime) ->
              storedRelativePath = relPath
              storedMimeType = mime
              modalError = null
            }
            .onFailure { modalError = it.message }
        }
      }

    val filePicker =
      rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
          ProfileDocumentStorage.copyDocumentFromUri(context, uri, centerId, coach.coachId)
            .onSuccess { (relPath, mime) ->
              storedRelativePath = relPath
              storedMimeType = mime
              modalError = null
            }
            .onFailure { modalError = it.message }
        }
      }

    SafeFormDialog(
      title = strings.addDocumentAction,
      onDismissRequest = { showAddDocDialog = false },
      footer = {
        TextButton(onClick = { showAddDocDialog = false }) { Text(strings.cancelLabel) }
        Button(
          enabled = title.isNotBlank() && storedRelativePath.isNotBlank(),
          onClick = {
            scope.launch {
              onAddDocument(coach.coachId, title.trim(), docType, storedRelativePath, storedMimeType, issueDateIso.trim(), notes.trim())
                .onSuccess { showAddDocDialog = false }
                .onFailure { modalError = it.message }
            }
          },
          modifier = Modifier.testTag("coach_doc_save_btn"),
        ) {
          Text(strings.saveLabel)
        }
      },
    ) {
      if (modalError != null) {
        Text(text = modalError.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
      }
      OutlinedTextField(
        value = title,
        onValueChange = { title = it },
        label = { Text(strings.documentTitleLabel) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("coach_doc_title_input"),
      )
      Text(text = strings.documentTypeLabel, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        CoachDocumentType.entries.forEach { entry ->
          FilterChip(
            selected = docType == entry,
            onClick = { docType = entry },
            label = { Text(docTypeLabel(entry, strings)) },
          )
        }
      }
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
          onClick = { filePicker.launch(arrayOf("application/pdf", "image/*")) },
          modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("coach_pick_doc_file_btn"),
        ) {
          Icon(Icons.Rounded.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text(strings.pickFileOrPhotoAction, maxLines = 1)
        }
        OutlinedButton(
          onClick = {
            imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
          },
          modifier = Modifier.minimumInteractiveComponentSize().testTag("coach_pick_doc_photo_btn"),
        ) {
          Icon(Icons.Rounded.PhotoLibrary, contentDescription = strings.pickFromGallery, modifier = Modifier.size(18.dp))
        }
      }
      if (storedRelativePath.isNotBlank()) {
        Text(
          text = "${strings.selectedFileLabel}: ${storedRelativePath.substringAfterLast('/')}",
          style = MaterialTheme.typography.labelSmall,
          color = StatusPresent,
          fontWeight = FontWeight.SemiBold,
        )
      }
      OutlinedTextField(
        value = issueDateIso,
        onValueChange = { issueDateIso = it },
        label = { Text(strings.issueDateOptionalLabel) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )
      OutlinedTextField(
        value = notes,
        onValueChange = { notes = it },
        label = { Text(strings.coachNotesLabel) },
        minLines = 2,
        modifier = Modifier.fillMaxWidth(),
      )
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CoachEvaluationsAndHistoryCard(
  coachId: String,
  evaluations: List<CoachEvaluation>,
  assignmentHistory: List<CoachAssignmentHistory>,
  auditLogs: List<CoachProfileAuditLog>,
  isReadOnly: Boolean,
  strings: AppStrings,
  onAddEvaluation: (suspend (coachId: String, rating: Int, summary: String, strengths: String, improvements: String, evaluationDateIso: String) -> Result<CoachEvaluation>)? = null,
) {
  val scope = rememberCoroutineScope()
  var showAddEval by remember { mutableStateOf(false) }

  Card(
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
    modifier = Modifier.fillMaxWidth().testTag("coach_history_card"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          modifier = Modifier.weight(1f),
        ) {
          Icon(Icons.Rounded.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
          Text(
            text = strings.coachSectionHistory,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
        }
        if (!isReadOnly && onAddEvaluation != null) {
          OutlinedButton(
            onClick = { showAddEval = true },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("coach_add_evaluation_btn"),
          ) {
            Icon(Icons.Rounded.Star, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(strings.addEvaluationAction)
          }
        }
      }

      Text(
        text = "${strings.coachEvaluationsTitle} (${evaluations.size})",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
      )
      if (evaluations.isEmpty()) {
        Text(text = strings.noEvaluationsYet, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      } else {
        evaluations.forEach { ev ->
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
            modifier = Modifier.fillMaxWidth().testTag("coach_eval_item_${ev.evaluationId}"),
          ) {
            Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = "${ev.rating}/5 ★ • ${ev.evaluatorName}",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.primary,
                )
                Text(text = ev.evaluationDateIso, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
              Text(text = ev.summary, style = MaterialTheme.typography.bodySmall)
              if (ev.strengths.isNotBlank()) {
                Text(text = "+ ${ev.strengths}", style = MaterialTheme.typography.labelSmall, color = StatusPresent)
              }
              if (ev.improvements.isNotBlank()) {
                Text(text = "Δ ${ev.improvements}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
            }
          }
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
      Text(
        text = "${strings.coachAssignmentHistoryTitle} (${assignmentHistory.size})",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
      )
      if (assignmentHistory.isEmpty()) {
        Text(text = "-", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      } else {
        assignmentHistory.take(10).forEach { hist ->
          val dateIso = RegistrationDateCalculator.epochMsToIso(hist.createdAtEpochMs)
          val prev = hist.previousCoachId ?: "-"
          val next = hist.newCoachId ?: "-"
          Text(
            text = "• $dateIso | ${hist.targetType.name}:${hist.targetId} | $prev → $next",
            style = MaterialTheme.typography.bodySmall,
          )
        }
      }

      if (!isReadOnly) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
        Text(
          text = "${strings.coachAuditLogsTitle} (${auditLogs.size})",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
        )
        if (auditLogs.isEmpty()) {
          Text(text = strings.noAuditLogsYet, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
          auditLogs.take(10).forEach { aud ->
            Text(
              text = "• ${QrTokenCodec.formatEpochToDateTimeHhMmSs(aud.createdAtEpochMs)} | ${aud.sectionName} (${aud.actionType}) | ${aud.performedByName}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
  }

  if (showAddEval && !isReadOnly && onAddEvaluation != null) {
    var rating by remember { mutableIntStateOf(5) }
    var summary by remember { mutableStateOf("") }
    var strengths by remember { mutableStateOf("") }
    var improvements by remember { mutableStateOf("") }
    var evalDate by remember { mutableStateOf(RegistrationDateCalculator.todayIso()) }
    var evalErr by remember { mutableStateOf<String?>(null) }

    AlertDialog(
      onDismissRequest = { showAddEval = false },
      title = { Text(strings.addEvaluationAction) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          if (evalErr != null) {
            Text(text = evalErr.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
          }
          Text(text = strings.evaluationRatingLabel, style = MaterialTheme.typography.labelMedium)
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            (1..5).forEach { star ->
              FilterChip(
                selected = rating == star,
                onClick = { rating = star },
                label = { Text("$star ★") },
              )
            }
          }
          OutlinedTextField(
            value = summary,
            onValueChange = { summary = it },
            label = { Text(strings.evaluationSummaryLabel) },
            minLines = 2,
            modifier = Modifier.fillMaxWidth().testTag("coach_eval_summary_input"),
          )
          OutlinedTextField(
            value = strengths,
            onValueChange = { strengths = it },
            label = { Text(strings.evaluationStrengthsLabel) },
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = improvements,
            onValueChange = { improvements = it },
            label = { Text(strings.evaluationImprovementsLabel) },
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = evalDate,
            onValueChange = { evalDate = it },
            label = { Text(strings.newDateIsoLabel) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
        }
      },
      confirmButton = {
        Button(
          enabled = summary.isNotBlank(),
          onClick = {
            scope.launch {
              onAddEvaluation(coachId, rating, summary.trim(), strengths.trim(), improvements.trim(), evalDate.trim())
                .onSuccess { showAddEval = false }
                .onFailure { evalErr = it.message }
            }
          },
          modifier = Modifier.testTag("coach_eval_save_btn"),
        ) { Text(strings.saveLabel) }
      },
      dismissButton = {
        TextButton(onClick = { showAddEval = false }) { Text(strings.cancelLabel) }
      },
    )
  }
}

@Composable
private fun ProfileDetailLine(label: String, value: String) {
  Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
    Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text(
      text = value.ifBlank { "—" },
      style = MaterialTheme.typography.bodySmall,
      fontWeight = FontWeight.Medium,
    )
  }
}

private fun docTypeLabel(docType: CoachDocumentType, strings: AppStrings): String =
  when (docType) {
    CoachDocumentType.CERTIFICATE -> strings.docTypeCertificate
    CoachDocumentType.ID_CARD -> strings.docTypeIdCard
    CoachDocumentType.CONTRACT -> strings.docTypeContract
    CoachDocumentType.CV_FILE -> strings.docTypeCvFile
    CoachDocumentType.OTHER -> strings.docTypeOther
  }
