package com.example.ui.screens.manager

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.NoteAlt
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.unit.dp
import com.example.domain.QrTokenCodec
import com.example.domain.RegistrationDateCalculator
import com.example.localization.AppStrings
import com.example.model.StudentListItem
import com.example.model.StudentNote
import com.example.model.UserRole
import com.example.ui.components.AttendancePdfReportGenerator
import com.example.ui.viewmodel.AcademyUiState
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Switch
import androidx.compose.material3.minimumInteractiveComponentSize
import com.example.ui.components.CoachPdfReportGenerator
import com.example.ui.components.CvExportOptions
import com.example.ui.components.CvExportOptionsPanel
import com.example.ui.components.PdfExportAccessContext
import com.example.ui.components.PdfImageOwner
import com.example.ui.components.PdfImageOwnerType
import com.example.ui.components.StatusBadge
import com.example.ui.theme.StatusPresent
import com.example.ui.theme.StatusPresentContainer
import java.io.File
import kotlinx.coroutines.launch

@Composable
fun StudentNotesAndReportSection(
  item: StudentListItem,
  state: AcademyUiState,
  strings: AppStrings,
  onAddStudentNote: (suspend (studentId: String, title: String, details: String) -> Result<StudentNote>)? = null,
  onEditStudentNote: (suspend (noteId: String, newTitle: String, newDetails: String, reason: String) -> Result<StudentNote>)? = null,
  onAddStudentNoteWithVisibility: (suspend (studentId: String, title: String, details: String, visibleToStudent: Boolean) -> Result<StudentNote>)? = null,
  onEditStudentNoteWithVisibility: (suspend (noteId: String, newTitle: String, newDetails: String, reason: String, visibleToStudent: Boolean?) -> Result<StudentNote>)? = null,
  onUpdateStudentNoteVisibility: (suspend (noteId: String, visibleToStudent: Boolean) -> Result<StudentNote>)? = null,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val notes =
    remember(state.studentNotes, item.id, state.activeCenterId) {
      state.studentNotes.filter {
        it.studentId == item.id &&
          (state.activeCenterId.isBlank() || it.centerId == state.activeCenterId)
      }
    }
  val noteAuditsByNote =
    remember(state.studentNoteAuditLogs, item.id, state.activeCenterId) {
      state.studentNoteAuditLogs
        .filter {
          it.studentId == item.id &&
            (state.activeCenterId.isBlank() || it.centerId == state.activeCenterId)
        }
        .groupBy { it.noteId }
    }

  var showAddDialog by remember { mutableStateOf(false) }
  var editingNote by remember { mutableStateOf<StudentNote?>(null) }
  var exportedPdfFile by remember { mutableStateOf<File?>(null) }
  val isReadOnlyFinance = state.currentRole != UserRole.MANAGER
  var cvOptions by remember(state.currentRole) { mutableStateOf(CvExportOptions()) }
  val savePdfLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
      val file = exportedPdfFile
      if (uri != null && file != null) {
        CoachPdfReportGenerator.copyPdfToDestinationUri(context, file, uri)
      }
    }

  fun buildReport(): com.example.ui.components.StructuredPdfReport {
    val effectiveOptions = cvOptions.normalizedForRole(state.currentRole)
    return AttendancePdfReportGenerator.buildStudentComprehensiveReport(
      academyName = state.profile.displayName(state.language),
      centerId = state.activeCenterId,
      student = item,
      generalLogs = state.academyAttendanceLogs,
      courseRecords = state.attendance,
      attendanceAudits = state.attendanceAuditLogs,
      notes = notes,
      noteAudits = state.studentNoteAuditLogs.filter { it.studentId == item.id },
      language = state.language,
      currencySymbol = state.profile.currencySymbol,
      strings = strings,
      includeFinancials = effectiveOptions.includeFinancials,
      options = effectiveOptions,
      viewerRole = state.currentRole,
    )
  }

  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    CvExportOptionsPanel(
      options = cvOptions.normalizedForRole(state.currentRole),
      onOptionsChange = { cvOptions = it.normalizedForRole(state.currentRole) },
      isReadOnlyFinance = isReadOnlyFinance,
      strings = strings,
    )

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      val studentOwner =
        PdfImageOwner(
          centerId = state.activeCenterId,
          ownerType = PdfImageOwnerType.STUDENT,
          ownerId = item.id,
        )
      val accessCtx =
        PdfExportAccessContext(
          isLoggedIn = state.isLoggedIn,
          actorRole = state.currentRole,
          actorCenterId = state.activeCenterId,
          actorLinkedEntityId =
            state.activeUser?.linkedEntityId
              ?: state.activeStudentProfile?.id
              ?: state.activeCoachProfile?.coachId,
          allowCoachViewFinance = false,
        )
      OutlinedButton(
        onClick = {
          val report = buildReport()
          AttendancePdfReportGenerator.printStructuredReport(
            context = context,
            jobName = "AKD-Student-Report-${item.id}-${RegistrationDateCalculator.todayIso()}",
            report = report,
            logoPathOrUri = state.profile.customLogoUri,
            avatarPathOrUri = if (cvOptions.includePhoto) item.student.photoUri else null,
            centerId = state.activeCenterId,
            avatarOwner = studentOwner,
            accessContext = accessCtx,
            isFinancialReport = report.financialSummary != null,
            includePhoto = cvOptions.includePhoto,
          )
        },
        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("student_comprehensive_pdf_btn"),
      ) {
        Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(strings.comprehensiveStudentReportAction, fontWeight = FontWeight.Bold)
      }
      OutlinedButton(
        onClick = {
          val report = buildReport()
          AttendancePdfReportGenerator.exportStructuredReportToPdfFile(
            context = context,
            centerId = state.activeCenterId,
            fileNamePrefix = "student_${item.id}_report",
            report = report,
            logoPathOrUri = state.profile.customLogoUri,
            avatarPathOrUri = if (cvOptions.includePhoto) item.student.photoUri else null,
            avatarOwner = studentOwner,
            accessContext = accessCtx,
            isFinancialReport = report.financialSummary != null,
            includePhoto = cvOptions.includePhoto,
          ).onSuccess { exportedPdfFile = it }
        },
        modifier = Modifier.minimumInteractiveComponentSize().testTag("student_export_pdf_btn"),
      ) {
        Icon(Icons.Rounded.PictureAsPdf, contentDescription = strings.generatePdfAction, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text(strings.generatePdfAction)
      }
    }

    exportedPdfFile?.let { file ->
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
          onClick = { CoachPdfReportGenerator.openPdfFile(context, file) },
          modifier = Modifier.minimumInteractiveComponentSize().testTag("manager_student_pdf_open_btn"),
        ) {
          Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text(strings.openPdfAction)
        }
        OutlinedButton(
          onClick = { CoachPdfReportGenerator.sharePdfFile(context, file, strings.comprehensiveStudentReportAction) },
          modifier = Modifier.minimumInteractiveComponentSize().testTag("manager_student_pdf_share_btn"),
        ) {
          Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text(strings.sharePdfAction)
        }
        OutlinedButton(
          onClick = { savePdfLauncher.launch(file.name) },
          modifier = Modifier.minimumInteractiveComponentSize().testTag("manager_student_pdf_save_btn"),
        ) {
          Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text(strings.savePdfAction)
        }
      }
    }

    // Student Notes Card
    Card(
      shape = MaterialTheme.shapes.large,
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
      modifier = Modifier.fillMaxWidth().testTag("student_notes_section"),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(14.dp),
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
          ) {
            Icon(Icons.Rounded.NoteAlt, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(
              text = strings.studentNotesTitle,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
          }
          if (onAddStudentNote != null || onAddStudentNoteWithVisibility != null) {
            TextButton(
              onClick = { showAddDialog = true },
              modifier = Modifier.testTag("student_add_note_btn"),
            ) {
              Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text(strings.addNoteAction)
            }
          }
        }

        if (notes.isEmpty()) {
          Text(
            text = strings.noStudentNotesYet,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        } else {
          notes.forEach { note ->
            val audits = noteAuditsByNote[note.noteId].orEmpty()
            val canEdit =
              (onEditStudentNote != null || onEditStudentNoteWithVisibility != null) &&
                (state.currentRole == UserRole.MANAGER ||
                  (state.currentRole == UserRole.COACH && note.authorUserId == state.activeUserId))
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
              modifier = Modifier.fillMaxWidth().testTag("student_note_item_${note.noteId}"),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = note.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                  )
                  StatusBadge(
                    text =
                      if (note.visibleToStudent) strings.visibleToStudentBadge
                      else strings.hiddenFromStudentBadge,
                    textColor =
                      if (note.visibleToStudent) StatusPresent
                      else MaterialTheme.colorScheme.onSurfaceVariant,
                    backgroundColor =
                      if (note.visibleToStudent) StatusPresentContainer
                      else MaterialTheme.colorScheme.surfaceVariant,
                  )
                  if (canEdit) {
                    IconButton(
                      onClick = { editingNote = note },
                      modifier = Modifier.minimumInteractiveComponentSize().testTag("student_edit_note_${note.noteId}"),
                    ) {
                      Icon(Icons.Rounded.Edit, contentDescription = strings.editNoteAction, modifier = Modifier.size(18.dp))
                    }
                  }
                }
                Text(text = note.details, style = MaterialTheme.typography.bodySmall)
                if (state.currentRole == UserRole.MANAGER && onUpdateStudentNoteVisibility != null) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text(
                      text = strings.visibleToStudentLabel,
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.weight(1f),
                    )
                    Switch(
                      checked = note.visibleToStudent,
                      onCheckedChange = { checked ->
                        scope.launch { onUpdateStudentNoteVisibility(note.noteId, checked) }
                      },
                      modifier = Modifier.testTag("student_note_visibility_switch_${note.noteId}"),
                    )
                  }
                }
                Text(
                  text = "${note.authorName} (${note.authorRole}) • ${QrTokenCodec.formatEpochToDateTimeHhMmSs(note.createdAtEpochMs)}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (audits.isNotEmpty()) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                  ) {
                    Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.secondary)
                    Text(
                      text = "${strings.noteHistoryTitle}: ${audits.size}",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.secondary,
                      fontWeight = FontWeight.SemiBold,
                    )
                  }
                  audits.take(3).forEach { aud ->
                    Text(
                      text = "• ${QrTokenCodec.formatEpochToDateTimeHhMmSs(aud.editedAtEpochMs)} (${aud.editedByName}/${aud.editedByRole}): ${aud.oldTitle} → ${aud.newTitle} | ${aud.reason}",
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
    }
  }

  if (showAddDialog && (onAddStudentNote != null || onAddStudentNoteWithVisibility != null)) {
    var title by remember { mutableStateOf("") }
    var details by remember { mutableStateOf("") }
    var visibleToStudent by remember { mutableStateOf(false) }
    AlertDialog(
      onDismissRequest = { showAddDialog = false },
      title = { Text(strings.addNoteAction) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text(strings.noteTitleLabel) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("note_title_input"),
          )
          OutlinedTextField(
            value = details,
            onValueChange = { details = it },
            label = { Text(strings.noteDetailsLabel) },
            minLines = 2,
            modifier = Modifier.fillMaxWidth().testTag("note_details_input"),
          )
          if (state.currentRole == UserRole.MANAGER) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = strings.visibleToStudentLabel,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.weight(1f).padding(end = 8.dp),
              )
              Switch(
                checked = visibleToStudent,
                onCheckedChange = { visibleToStudent = it },
                modifier = Modifier.testTag("note_add_visible_switch"),
              )
            }
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            if (title.isNotBlank() && details.isNotBlank()) {
              scope.launch {
                val res =
                  if (onAddStudentNoteWithVisibility != null) {
                    onAddStudentNoteWithVisibility(item.id, title, details, visibleToStudent)
                  } else {
                    onAddStudentNote!!.invoke(item.id, title, details)
                  }
                res.onSuccess { showAddDialog = false }
              }
            }
          },
          modifier = Modifier.testTag("note_save_btn"),
        ) { Text(strings.saveLabel) }
      },
      dismissButton = {
        TextButton(onClick = { showAddDialog = false }) { Text(strings.cancelLabel) }
      },
    )
  }

  editingNote?.let { note ->
    if (onEditStudentNote != null || onEditStudentNoteWithVisibility != null) {
      var title by remember(note) { mutableStateOf(note.title) }
      var details by remember(note) { mutableStateOf(note.details) }
      var reason by remember(note) { mutableStateOf("") }
      var visibleToStudent by remember(note) { mutableStateOf(note.visibleToStudent) }
      AlertDialog(
        onDismissRequest = { editingNote = null },
        title = { Text(strings.editNoteAction) },
        text = {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
              value = title,
              onValueChange = { title = it },
              label = { Text(strings.noteTitleLabel) },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("note_edit_title_input"),
            )
            OutlinedTextField(
              value = details,
              onValueChange = { details = it },
              label = { Text(strings.noteDetailsLabel) },
              minLines = 2,
              modifier = Modifier.fillMaxWidth().testTag("note_edit_details_input"),
            )
            OutlinedTextField(
              value = reason,
              onValueChange = { reason = it },
              label = { Text(strings.noteEditReasonLabel) },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("note_edit_reason_input"),
            )
            if (state.currentRole == UserRole.MANAGER) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = strings.visibleToStudentLabel,
                  style = MaterialTheme.typography.bodySmall,
                  modifier = Modifier.weight(1f).padding(end = 8.dp),
                )
                Switch(
                  checked = visibleToStudent,
                  onCheckedChange = { visibleToStudent = it },
                  modifier = Modifier.testTag("note_edit_visible_switch"),
                )
              }
            }
          }
        },
        confirmButton = {
          Button(
            onClick = {
              if (title.isNotBlank() && details.isNotBlank() && reason.isNotBlank()) {
                scope.launch {
                  val res =
                    if (onEditStudentNoteWithVisibility != null) {
                      onEditStudentNoteWithVisibility(note.noteId, title, details, reason, visibleToStudent)
                    } else {
                      onEditStudentNote!!.invoke(note.noteId, title, details, reason)
                    }
                  res.onSuccess { editingNote = null }
                }
              }
            },
            modifier = Modifier.testTag("note_edit_save_btn"),
          ) { Text(strings.saveLabel) }
        },
        dismissButton = {
          TextButton(onClick = { editingNote = null }) { Text(strings.cancelLabel) }
        },
      )
    }
  }
}
