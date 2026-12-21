package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.localization.AppStrings
import com.example.model.AcademyWeekdayOrder
import com.example.model.AppLanguage
import com.example.model.Coach
import com.example.model.CoachAccountStatus
import com.example.model.CoachAssignmentHistory
import com.example.model.CoachAssignmentTargetType
import androidx.compose.ui.draw.clip
import com.example.model.Course
import com.example.model.CourseDiscipline
import com.example.model.CourseListItem
import com.example.model.CourseStatus
import com.example.model.EnrollmentStatus
import com.example.model.StudentListItem
import com.example.model.TimeDisplayFormat
import com.example.model.TimeFormatUtils
import com.example.model.TrainingGroup
import com.example.model.WeeklyScheduleSlot
import com.example.ui.screens.manager.subscriptionStatusVisuals
import com.example.ui.theme.StatusAbsent
import com.example.ui.theme.StatusAbsentContainer
import com.example.ui.theme.StatusExpiring
import com.example.ui.theme.StatusExpiringContainer
import com.example.ui.theme.StatusPresent
import com.example.ui.theme.StatusPresentContainer

/**
 * Resolves active enrolled students for [course] strictly isolated within [centerId].
 */
fun enrolledStudentsForCourse(
  course: Course,
  students: List<StudentListItem>,
  activeCenterId: String,
): List<StudentListItem> {
  val targetCenterId = course.centerId.ifBlank { activeCenterId }
  return students
    .filter { stu ->
      val centerMatches = targetCenterId.isBlank() || stu.student.centerId == targetCenterId
      val hasActiveEnrollment =
        stu.enrollments.any { enrollment ->
          enrollment.courseId == course.courseId &&
            enrollment.status == EnrollmentStatus.ACTIVE &&
            (targetCenterId.isBlank() || enrollment.centerId == targetCenterId)
        }
      centerMatches && hasActiveEnrollment
    }
    .distinctBy { it.id }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CourseDetailsModal(
  courseItem: CourseListItem,
  coaches: List<Coach>,
  groups: List<TrainingGroup>,
  assignmentHistory: List<CoachAssignmentHistory>,
  language: AppLanguage,
  currencySymbol: String,
  strings: AppStrings,
  showPrice: Boolean = true,
  canEditCourse: Boolean = false,
  canViewCoachProfile: Boolean = false,
  onOpenCoachProfile: ((Coach) -> Unit)? = null,
  onEditCourse: (() -> Unit)? = null,
  onToggleStatus: ((CourseStatus, Boolean) -> Unit)? = null,
  onDismiss: () -> Unit,
  extraFooterContent: (@Composable ColumnScope.() -> Unit)? = null,
  weeklySlots: List<WeeklyScheduleSlot> = emptyList(),
  timeDisplayFormat: TimeDisplayFormat = TimeDisplayFormat.HOUR_24,
  enrolledStudents: List<StudentListItem> = emptyList(),
  showEnrolledStudents: Boolean = false,
  onOpenStudentProfile: ((StudentListItem) -> Unit)? = null,
) {
  val course = courseItem.course
  val dynamicCoach: Coach? =
    course.coachId
      .takeIf { it.isNotBlank() }
      ?.let { cid -> coaches.firstOrNull { it.coachId == cid } ?: courseItem.coach }
  val courseGroups = groups.filter { it.courseId == course.courseId }
  val courseSlots =
    weeklySlots
      .filter { it.courseId == course.courseId && it.isActive }
      .sortedWith(compareBy({ AcademyWeekdayOrder.sortRank(it.dayIndex) }, { it.startMinuteOfDay }))
  val courseHistory =
    assignmentHistory.filter {
      it.targetType == CoachAssignmentTargetType.COURSE && it.targetId == course.courseId
    }

  val statusVisual =
    when (course.status) {
      CourseStatus.ACTIVE -> Triple(strings.courseStatusActive, StatusPresent, StatusPresentContainer)
      CourseStatus.PAUSED -> Triple(strings.courseStatusPaused, StatusExpiring, StatusExpiringContainer)
      CourseStatus.ARCHIVED -> Triple(strings.courseStatusArchived, StatusAbsent, StatusAbsentContainer)
    }

  val disciplineLabel =
    when (course.discipline) {
      CourseDiscipline.KICKBOXING -> strings.disciplineKickboxing
      CourseDiscipline.BOXING -> strings.disciplineBoxing
      CourseDiscipline.KIDS -> strings.disciplineKids
      CourseDiscipline.CONDITIONING -> strings.disciplineConditioning
    }

  SafeFullScreenModal(onDismissRequest = onDismiss, maxWidth = 720.dp, fillHeight = true) {
    Scaffold(
      modifier = Modifier.fillMaxSize().testTag("course_details_modal_${course.courseId}"),
      contentWindowInsets = WindowInsets(0, 0, 0, 0),
      topBar = {
        Surface(color = MaterialTheme.colorScheme.surface) {
          Column {
            TopAppBar(
              colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
              navigationIcon = {
                IconButton(
                  onClick = onDismiss,
                  modifier = Modifier.testTag("course_details_close_btn"),
                ) {
                  Icon(imageVector = Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.closeLabel)
                }
              },
              title = {
                Text(
                  text = strings.courseDetailsTitle,
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              },
              actions = {
                if (canEditCourse && onEditCourse != null) {
                  IconButton(
                    onClick = onEditCourse,
                    modifier = Modifier.testTag("course_details_edit_btn"),
                  ) {
                    Icon(imageVector = Icons.Rounded.Edit, contentDescription = strings.editCourseTitle)
                  }
                }
              },
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
          }
        }
      },
    ) { innerPadding ->
      val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
      val scopedEnrolledStudents =
        if (course.centerId.isNotBlank()) {
          enrolledStudents.filter { it.student.centerId == course.centerId }.distinctBy { it.id }
        } else {
          enrolledStudents.distinctBy { it.id }
        }
      LazyColumn(
        modifier = Modifier.fillMaxSize().padding(innerPadding).testTag("course_details_lazy_list"),
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = navBarBottom + 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        item {
          CourseBannerImage(
            imageUri = course.imageUri,
            discipline = course.discipline,
            contentDescription = course.title.get(language),
            height = 180.dp,
            modifier = Modifier.testTag("course_detail_banner_image"),
          )
        }

        item {
          Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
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
                Text(
                  text = course.title.get(language),
                  style = MaterialTheme.typography.titleLarge,
                  fontWeight = FontWeight.Bold,
                  modifier = Modifier.weight(1f),
                )
                StatusBadge(
                  text = statusVisual.first,
                  textColor = statusVisual.second,
                  backgroundColor = statusVisual.third,
                )
              }

              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                StatusBadge(
                  text = course.specialization?.name?.get(language)?.takeIf { it.isNotBlank() } ?: disciplineLabel,
                  textColor = MaterialTheme.colorScheme.secondary,
                  backgroundColor = MaterialTheme.colorScheme.secondaryContainer,
                )
                StatusBadge(
                  text = "${courseItem.activeEnrolledCount} ${strings.enrolledOfCapacity} ${course.capacity}",
                  textColor = MaterialTheme.colorScheme.primary,
                  backgroundColor = MaterialTheme.colorScheme.primaryContainer,
                )
                if (course.isPublishedForEnrollment && course.status == CourseStatus.ACTIVE) {
                  StatusBadge(
                    text = strings.coursePublishForEnrollmentLabel,
                    textColor = StatusPresent,
                    backgroundColor = StatusPresentContainer,
                  )
                }
              }

              val descText = course.description.get(language)
              if (descText.isNotBlank()) {
                Text(
                  text = descText,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }

              HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                  Text(
                    text = "${strings.levelLabel}: ${course.level.get(language)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  Text(
                    text =
                      "${strings.ageCategoryLabel}: ${
                        course.ageCategory?.name?.get(language)?.takeIf { it.isNotBlank() }
                          ?: course.ageGroup.get(language)
                      }",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  if (course.startDateIso.isNotBlank() || course.endDateIso.isNotBlank()) {
                    Text(
                      text = strings.formatDateRange(
                        course.startDateIso.ifBlank { "-" },
                        course.endDateIso.ifBlank { "-" },
                      ),
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  if (courseSlots.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                      courseSlots.forEach { slot ->
                        val dayLbl = strings.weekdaysShort.getOrNull(slot.dayIndex).orEmpty()
                        val formattedRange =
                          TimeFormatUtils.formatTimeRange(
                            startMinuteOfDay = slot.startMinuteOfDay,
                            endMinuteOfDay = slot.endMinuteOfDay,
                            format = timeDisplayFormat,
                            language = language,
                          )
                        Row(
                          verticalAlignment = Alignment.CenterVertically,
                          horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                          Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                          )
                          Text(
                            text = "$dayLbl • $formattedRange (${slot.hall.get(language)})",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                          )
                        }
                      }
                    }
                  } else {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                      )
                      Text(
                        text = TimeFormatUtils.formatRawTimeRange(
                          rawRange = course.scheduleSummary.get(language),
                          format = timeDisplayFormat,
                          language = language,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                      )
                    }
                  }
                }
                if (showPrice) {
                  Column(horizontalAlignment = Alignment.End) {
                    Text(
                      text = "${formatMoney(course.monthlyPrice, currencySymbol)} / ${strings.monthlySuffix}",
                      style = MaterialTheme.typography.titleMedium,
                      fontWeight = FontWeight.Bold,
                      color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                      text = "${course.durationMonths} ${strings.renewalDurationLabel}",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }
            }
          }
        }

        // Dynamic Coach Section ("المدرب المسؤول") with circular coach photo
        item {
          Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
            modifier =
              Modifier.fillMaxWidth()
                .testTag("course_detail_coach_card")
                .let { base ->
                  if (canViewCoachProfile && dynamicCoach != null && onOpenCoachProfile != null) {
                    base.clickable { onOpenCoachProfile(dynamicCoach) }
                  } else {
                    base
                  }
                },
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Text(
                text = strings.responsibleCoachTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
              if (dynamicCoach == null) {
                Text(
                  text = strings.noCoachAssignedLabel,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.testTag("course_detail_no_coach_label"),
                )
              } else {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  CoachAvatarBadge(
                    coach = dynamicCoach,
                    size = 56.dp,
                    modifier = Modifier.testTag("course_detail_coach_photo_${dynamicCoach.coachId}"),
                  )
                  Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                      text = dynamicCoach.name.get(language),
                      style = MaterialTheme.typography.titleMedium,
                      fontWeight = FontWeight.Bold,
                    )
                    val coachSpecialty =
                      if (dynamicCoach.specializations.isNotEmpty()) {
                        dynamicCoach.specializations.joinToString(" • ") { it.name.get(language) }
                      } else {
                        when (dynamicCoach.specialty) {
                          CourseDiscipline.KICKBOXING -> strings.disciplineKickboxing
                          CourseDiscipline.BOXING -> strings.disciplineBoxing
                          CourseDiscipline.KIDS -> strings.disciplineKids
                          CourseDiscipline.CONDITIONING -> strings.disciplineConditioning
                        }
                      }
                    Text(
                      text = coachSpecialty,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  if (canViewCoachProfile && onOpenCoachProfile != null) {
                    OutlinedButton(
                      onClick = { onOpenCoachProfile(dynamicCoach) },
                      modifier = Modifier.testTag("course_detail_view_coach_btn"),
                    ) {
                      Text(strings.viewCoachDetailsAction)
                    }
                  }
                }
                if (dynamicCoach.status != CoachAccountStatus.ACTIVE) {
                  StatusBadge(
                    text =
                      if (dynamicCoach.status == CoachAccountStatus.SUSPENDED) strings.coachStatusSuspended
                      else strings.coachStatusArchived,
                    textColor = StatusExpiring,
                    backgroundColor = StatusExpiringContainer,
                  )
                }
              }
            }
          }
        }

        // Training Groups list
        if (courseGroups.isNotEmpty()) {
          item {
            Card(
              shape = MaterialTheme.shapes.large,
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Groups,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                  )
                  Text(
                    text = strings.coachLinkedGroupsTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                  )
                }
                courseGroups.forEach { grp ->
                  Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    Row(
                      modifier = Modifier.fillMaxWidth().padding(10.dp),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Column(modifier = Modifier.weight(1f)) {
                        Text(
                          text = grp.name.get(language),
                          style = MaterialTheme.typography.bodyMedium,
                          fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                          text = grp.scheduleSummary.get(language),
                          style = MaterialTheme.typography.bodySmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                      }
                      Text(
                        text = "${strings.spotsLabel}: ${grp.capacity}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                      )
                    }
                  }
                }
              }
            }
          }
        }

        // Enrolled Students Section
        if (showEnrolledStudents) {
          item(key = "enrolled_students") {
            Card(
              shape = MaterialTheme.shapes.large,
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
              modifier = Modifier.fillMaxWidth().testTag("course_detail_enrolled_students_section"),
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
                    Icon(
                      imageVector = Icons.Rounded.Person,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.size(18.dp),
                    )
                    Text(
                      text = strings.enrolledStudentsTitle,
                      style = MaterialTheme.typography.titleMedium,
                      fontWeight = FontWeight.Bold,
                    )
                  }
                  StatusBadge(
                    text = scopedEnrolledStudents.size.toString(),
                    textColor = MaterialTheme.colorScheme.primary,
                    backgroundColor = MaterialTheme.colorScheme.primaryContainer,
                  )
                }

                if (scopedEnrolledStudents.isEmpty()) {
                  Text(
                    text = strings.noEnrolledStudentsInCourse,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("course_detail_no_students_label"),
                  )
                } else {
                  scopedEnrolledStudents.forEach { stu ->
                    val displayName = stu.name.get(language).ifBlank { stu.student.studentId }
                    val initial = displayName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?"
                    val canOpen = onOpenStudentProfile != null
                    Surface(
                      shape = RoundedCornerShape(12.dp),
                      color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                      modifier =
                        Modifier.fillMaxWidth()
                          .heightIn(min = 48.dp)
                          .clip(RoundedCornerShape(12.dp))
                          .testTag("course_detail_student_item_${stu.id}")
                          .let { base ->
                            if (canOpen) base.clickable { onOpenStudentProfile?.invoke(stu) }
                            else base
                          },
                    ) {
                      Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                      ) {
                        Box(
                          modifier =
                            Modifier.size(38.dp)
                              .clip(CircleShape)
                              .background(MaterialTheme.colorScheme.primaryContainer),
                          contentAlignment = Alignment.Center,
                        ) {
                          Text(
                            text = initial,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                          )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                          Text(
                            text = displayName,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                          )
                          val beltLabel = stu.beltOrLevel.get(language)
                          if (beltLabel.isNotBlank()) {
                            Text(
                              text = beltLabel,
                              style = MaterialTheme.typography.bodySmall,
                              color = MaterialTheme.colorScheme.onSurfaceVariant,
                              maxLines = 1,
                              overflow = TextOverflow.Ellipsis,
                            )
                          }
                        }
                        if (canOpen) {
                          val subVisual = subscriptionStatusVisuals(stu.subscriptionStatus, strings)
                          StatusBadge(
                            text = subVisual.label,
                            textColor = subVisual.foreground,
                            backgroundColor = subVisual.background,
                          )
                          Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = strings.viewStudentProfileAction,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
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

        // Manager quick status actions + Assignment history
        if (canEditCourse && onToggleStatus != null) {
          item {
            Card(
              shape = MaterialTheme.shapes.large,
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                FlowRow(
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  if (course.status != CourseStatus.ACTIVE) {
                    Button(
                      onClick = { onToggleStatus(CourseStatus.ACTIVE, true) },
                      modifier = Modifier.testTag("course_activate_btn"),
                    ) {
                      Icon(Icons.Rounded.PlayCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                      Spacer(modifier = Modifier.width(6.dp))
                      Text(strings.activateCourseAction)
                    }
                  }
                  if (course.status == CourseStatus.ACTIVE) {
                    OutlinedButton(
                      onClick = { onToggleStatus(CourseStatus.PAUSED, false) },
                      modifier = Modifier.testTag("course_pause_btn"),
                    ) {
                      Icon(Icons.Rounded.PauseCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                      Spacer(modifier = Modifier.width(6.dp))
                      Text(strings.pauseCourseAction)
                    }
                  }
                  if (course.status != CourseStatus.ARCHIVED) {
                    OutlinedButton(
                      onClick = { onToggleStatus(CourseStatus.ARCHIVED, false) },
                      modifier = Modifier.testTag("course_archive_btn"),
                    ) {
                      Icon(Icons.Rounded.FitnessCenter, contentDescription = null, modifier = Modifier.size(18.dp))
                      Spacer(modifier = Modifier.width(6.dp))
                      Text(strings.archiveCourseAction)
                    }
                  }
                }
              }
            }
          }
        }

        if (canEditCourse && courseHistory.isNotEmpty()) {
          item {
            Card(
              shape = MaterialTheme.shapes.large,
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Text(
                  text = strings.coachAssignmentHistoryTitle,
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                )
                courseHistory.take(8).forEach { entry ->
                  val prevName =
                    entry.previousCoachId?.let { pid -> coaches.firstOrNull { it.coachId == pid }?.name?.get(language) }
                      ?: strings.noCoachAssignedLabel
                  val newName =
                    coaches.firstOrNull { it.coachId == entry.newCoachId }?.name?.get(language)
                      ?: entry.newCoachId
                  Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                      Text(
                        text = "$prevName -> $newName",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                      )
                      if (entry.reason.isNotBlank()) {
                        Text(
                          text = entry.reason,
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

        if (extraFooterContent != null) {
          item {
            Column(
              modifier = Modifier.fillMaxWidth(),
              verticalArrangement = Arrangement.spacedBy(10.dp),
              content = extraFooterContent,
            )
          }
        }
      }
    }
  }
}
