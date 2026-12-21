package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.AcademyDatabase
import com.example.data.local.AgeCategoryEntity
import com.example.data.local.CatalogAndScheduleDao
import com.example.data.local.CoachAssignmentHistoryEntity
import com.example.data.local.CoachDao
import com.example.data.local.CoreAcademyDao
import com.example.data.local.CourseEntity
import com.example.data.local.OperationsDao
import com.example.data.local.ScheduleSessionEntity
import com.example.data.local.SpecializationEntity
import com.example.data.local.TrainingGroupEntity
import com.example.data.local.toDomain
import com.example.domain.CourseErrorCode
import com.example.domain.CourseOperationException
import com.example.domain.RegistrationDateCalculator
import com.example.model.AgeCategoryStatus
import com.example.model.BilingualText
import com.example.model.CoachAccountStatus
import com.example.model.CoachAssignmentTargetType
import com.example.model.Course
import com.example.model.CourseDiscipline
import com.example.model.CourseStatus
import com.example.model.SpecializationStatus
import com.example.model.TimeFormatUtils
import com.example.model.WeeklyScheduleSlotDraft
import com.example.model.generateOpaqueId

internal class CourseAndCoachOperations(
  private val database: AcademyDatabase,
  private val coreDao: CoreAcademyDao,
  private val opsDao: OperationsDao,
  private val coachDao: CoachDao,
  private val catDao: CatalogAndScheduleDao,
  private val specSchedOps: SpecializationAndScheduleOperations,
  private val coachFinanceOps: CoachFinanceOperations? = null,
) {
  suspend fun saveCourseFull(
    centerId: String,
    existingCourseId: String?,
    title: BilingualText,
    discipline: CourseDiscipline,
    coachId: String?,
    level: BilingualText,
    scheduleSummary: BilingualText,
    capacity: Int,
    monthlyPrice: Int,
    description: BilingualText,
    imageUri: String?,
    durationMonths: Int,
    ageGroup: BilingualText,
    status: CourseStatus,
    isPublishedForEnrollment: Boolean,
    allowWaitlist: Boolean,
    primaryGroupName: BilingualText?,
    primarySessionDayIndex: Int,
    primarySessionTimeRange: String,
    primarySessionHall: BilingualText,
    reasonForCoachChange: String,
    performedBy: String,
    canManageCourses: Boolean,
    specializationId: String? = null,
    inlineSpecializationName: String? = null,
    ageCategoryId: String? = null,
    inlineAgeCategoryName: String? = null,
    startDateIso: String = "",
    endDateIso: String = "",
    weeklySlotDrafts: List<WeeklyScheduleSlotDraft>? = null,
    requireQualifiedCoach: Boolean = false,
    clearImage: Boolean = false,
  ): Result<Course> =
    runCatching {
      if (!canManageCourses) {
        throw CourseOperationException(CourseErrorCode.PERMISSION_DENIED)
      }
      val titleAr = title.ar.trim().ifBlank { title.tr.trim() }
      val titleTr = title.tr.trim().ifBlank { title.ar.trim() }
      if (titleAr.isBlank()) {
        throw CourseOperationException(CourseErrorCode.EMPTY_TITLE)
      }
      if (capacity < 1) {
        throw CourseOperationException(CourseErrorCode.INVALID_CAPACITY)
      }
      if (monthlyPrice < 0) {
        throw CourseOperationException(CourseErrorCode.INVALID_PRICE)
      }
      if (durationMonths < 1) {
        throw CourseOperationException(CourseErrorCode.INVALID_DURATION)
      }

      val cleanStartDate = startDateIso.trim()
      val cleanEndDate = endDateIso.trim()
      if (cleanStartDate.isNotEmpty() && !RegistrationDateCalculator.isValidIsoDate(cleanStartDate)) {
        throw CourseOperationException(CourseErrorCode.INVALID_DATE_RANGE)
      }
      if (cleanEndDate.isNotEmpty() && !RegistrationDateCalculator.isValidIsoDate(cleanEndDate)) {
        throw CourseOperationException(CourseErrorCode.INVALID_DATE_RANGE)
      }
      if (cleanStartDate.isNotEmpty() && cleanEndDate.isNotEmpty() && cleanEndDate < cleanStartDate) {
        throw CourseOperationException(CourseErrorCode.INVALID_DATE_RANGE)
      }

      val resolvedCoachId = coachId?.trim()?.ifBlank { null }
      val now = System.currentTimeMillis()
      val actor = performedBy.ifBlank { "manager" }

      database.withTransaction {
        val existingCourse =
          existingCourseId?.takeIf { it.isNotBlank() }?.let { id ->
            coreDao.getCourse(centerId, id)
              ?: throw CourseOperationException(CourseErrorCode.COURSE_NOT_FOUND)
          }
        if (existingCourse != null && existingCourse.centerId != centerId) {
          throw CourseOperationException(CourseErrorCode.CROSS_CENTER_DENIED)
        }

        // Resolve dynamic specialization (inline name takes priority, then explicit ID, then existing/legacy match)
        val resolvedSpec: SpecializationEntity? =
          when {
            !inlineSpecializationName.isNullOrBlank() -> {
              val found =
                specSchedOps.findOrCreateSpecializationByNameInTx(
                  centerId = centerId,
                  rawName = inlineSpecializationName,
                  legacyDiscipline = discipline,
                )
              if (found.status == SpecializationStatus.ARCHIVED &&
                found.specializationId != existingCourse?.specializationId
              ) {
                throw CourseOperationException(CourseErrorCode.ARCHIVED_SPECIALIZATION)
              }
              found
            }
            !specializationId.isNullOrBlank() -> {
              val spec = catDao.getSpecialization(centerId, specializationId.trim())
              if (spec != null &&
                spec.status == SpecializationStatus.ARCHIVED &&
                spec.specializationId != existingCourse?.specializationId
              ) {
                throw CourseOperationException(CourseErrorCode.ARCHIVED_SPECIALIZATION)
              }
              spec
            }
            existingCourse?.specializationId != null ->
              catDao.getSpecialization(centerId, existingCourse.specializationId)
            else ->
              catDao.getSpecializations(centerId).firstOrNull {
                it.legacyDiscipline == discipline && it.status == SpecializationStatus.ACTIVE
              }
          }

        // Resolve independent age category
        val resolvedAgeCategory: AgeCategoryEntity? =
          when {
            !inlineAgeCategoryName.isNullOrBlank() -> {
              val found =
                specSchedOps.findOrCreateAgeCategoryByNameInTx(
                  centerId = centerId,
                  rawName = inlineAgeCategoryName,
                )
              if (found.status == AgeCategoryStatus.ARCHIVED &&
                found.ageCategoryId != existingCourse?.ageCategoryId
              ) {
                throw CourseOperationException(CourseErrorCode.ARCHIVED_AGE_CATEGORY)
              }
              found
            }
            !ageCategoryId.isNullOrBlank() -> {
              val cat = catDao.getAgeCategory(centerId, ageCategoryId.trim())
              if (cat != null &&
                cat.status == AgeCategoryStatus.ARCHIVED &&
                cat.ageCategoryId != existingCourse?.ageCategoryId
              ) {
                throw CourseOperationException(CourseErrorCode.ARCHIVED_AGE_CATEGORY)
              }
              cat
            }
            existingCourse?.ageCategoryId != null ->
              catDao.getAgeCategory(centerId, existingCourse.ageCategoryId)
            else -> null
          }

        if (resolvedCoachId != null) {
          val coach =
            coachDao.getCoachById(centerId, resolvedCoachId)
              ?: throw CourseOperationException(CourseErrorCode.COACH_NOT_FOUND)
          if (coach.centerId != centerId) {
            throw CourseOperationException(CourseErrorCode.CROSS_CENTER_DENIED)
          }
          val coachChanged = existingCourse == null || existingCourse.coachId != resolvedCoachId
          if (coachChanged && coach.status != CoachAccountStatus.ACTIVE) {
            throw CourseOperationException(CourseErrorCode.COACH_NOT_ACTIVE)
          }
          if (requireQualifiedCoach && resolvedSpec != null) {
            val links = catDao.getLinksForCoach(centerId, resolvedCoachId)
            if (links.none { it.specializationId == resolvedSpec.specializationId }) {
              throw CourseOperationException(CourseErrorCode.COACH_NOT_QUALIFIED)
            }
          }
        }

        val effectiveDiscipline = resolvedSpec?.legacyDiscipline ?: discipline
        val resolvedLevel =
          BilingualText(
            level.ar.trim().ifBlank { level.tr.trim().ifBlank { "جميع المستويات" } },
            level.tr.trim().ifBlank { level.ar.trim().ifBlank { "Tüm Seviyeler" } },
          )
        val resolvedSchedule =
          BilingualText(
            scheduleSummary.ar.trim().ifBlank { scheduleSummary.tr.trim().ifBlank { "إثنين • أربعاء | 18:00" } },
            scheduleSummary.tr.trim().ifBlank { scheduleSummary.ar.trim().ifBlank { "Pzt • Çar | 18:00" } },
          )
        val resolvedDesc =
          BilingualText(
            description.ar.trim().ifBlank { description.tr.trim() },
            description.tr.trim().ifBlank { description.ar.trim() },
          )
        val resolvedAge =
          when {
            resolvedAgeCategory != null &&
              (ageGroup.ar.isBlank() || ageGroup.ar == "جميع الأعمار") ->
              BilingualText(resolvedAgeCategory.nameAr, resolvedAgeCategory.nameTr)
            else ->
              BilingualText(
                ageGroup.ar.trim().ifBlank { resolvedAgeCategory?.nameAr ?: "جميع الأعمار" },
                ageGroup.tr.trim().ifBlank { resolvedAgeCategory?.nameTr ?: "Tüm Yaşlar" },
              )
          }

        val finalStartDate = cleanStartDate.ifBlank { existingCourse?.startDateIso.orEmpty() }
        val finalEndDate = cleanEndDate.ifBlank { existingCourse?.endDateIso.orEmpty() }

        val courseId = existingCourse?.courseId ?: generateOpaqueId("crs")
        val resolvedImageUri =
          when {
            clearImage -> null
            !imageUri.isNullOrBlank() -> imageUri.trim()
            else -> existingCourse?.imageUri?.takeIf { it.isNotBlank() }
          }
        val courseEntity =
          CourseEntity(
            courseId = courseId,
            centerId = centerId,
            titleAr = titleAr,
            titleTr = titleTr,
            discipline = effectiveDiscipline,
            coachId = resolvedCoachId,
            levelAr = resolvedLevel.ar,
            levelTr = resolvedLevel.tr,
            scheduleSummaryAr = resolvedSchedule.ar,
            scheduleSummaryTr = resolvedSchedule.tr,
            capacity = capacity,
            monthlyPrice = monthlyPrice,
            descriptionAr = resolvedDesc.ar,
            descriptionTr = resolvedDesc.tr,
            imageUri = resolvedImageUri,
            durationMonths = durationMonths,
            ageGroupAr = resolvedAge.ar,
            ageGroupTr = resolvedAge.tr,
            status = status,
            isPublishedForEnrollment = isPublishedForEnrollment,
            allowWaitlist = allowWaitlist,
            updatedAtEpochMs = now,
            specializationId = resolvedSpec?.specializationId,
            ageCategoryId = resolvedAgeCategory?.ageCategoryId,
            startDateIso = finalStartDate,
            endDateIso = finalEndDate,
          )

        if (existingCourse == null) {
          coreDao.insertCourse(courseEntity)
        } else {
          coreDao.updateCourse(courseEntity)
          if (existingCourse.coachId != resolvedCoachId) {
            val prevCoachId = existingCourse.coachId
            val handoverDateIso = RegistrationDateCalculator.todayIso()
            if (!prevCoachId.isNullOrBlank()) {
              coachFinanceOps?.handleCourseCoachReassignmentInTx(
                centerId = centerId,
                courseId = courseId,
                previousCoachId = prevCoachId,
                newCoachId = resolvedCoachId,
                handoverDateIso = handoverDateIso,
                now = now,
              )
            }
            coachDao.insertAssignmentHistory(
              CoachAssignmentHistoryEntity(
                historyId = generateOpaqueId("cah"),
                centerId = centerId,
                targetType = CoachAssignmentTargetType.COURSE,
                targetId = courseId,
                previousCoachId = prevCoachId,
                newCoachId = resolvedCoachId,
                reason = reasonForCoachChange.trim().ifBlank { "تحديث مدرب الكورس" },
                performedBy = actor,
                createdAtEpochMs = now,
              ),
            )
          }
        }

        // Sync or create primary TrainingGroup safely when a coach is present
        val existingGroups = coreDao.getGroupsForCourse(centerId, courseId)
        val effectiveGroupNameAr =
          primaryGroupName?.ar?.trim()?.takeIf { it.isNotBlank() } ?: "$titleAr - المجموعة A"
        val effectiveGroupNameTr =
          primaryGroupName?.tr?.trim()?.takeIf { it.isNotBlank() } ?: "$titleTr - Grup A"

        val primaryGroupId: String? =
          if (existingGroups.isEmpty() && resolvedCoachId != null) {
            val newGroupId = generateOpaqueId("grp")
            coreDao.insertTrainingGroup(
              TrainingGroupEntity(
                groupId = newGroupId,
                centerId = centerId,
                courseId = courseId,
                coachId = resolvedCoachId,
                nameAr = effectiveGroupNameAr,
                nameTr = effectiveGroupNameTr,
                scheduleSummaryAr = resolvedSchedule.ar,
                scheduleSummaryTr = resolvedSchedule.tr,
                capacity = capacity,
              ),
            )
            if (weeklySlotDrafts == null) {
              opsDao.insertScheduleSession(
                ScheduleSessionEntity(
                  sessionId = generateOpaqueId("ses"),
                  centerId = centerId,
                  courseId = courseId,
                  groupId = newGroupId,
                  coachId = resolvedCoachId,
                  dayIndex = primarySessionDayIndex.coerceIn(0, 6),
                  timeRange = primarySessionTimeRange.trim().ifBlank { "18:00 - 19:00" },
                  hallAr = primarySessionHall.ar.trim().ifBlank { "القاعة الرئيسية" },
                  hallTr = primarySessionHall.tr.trim().ifBlank { "Ana Salon" },
                ),
              )
            }
            newGroupId
          } else if (existingGroups.isNotEmpty() && resolvedCoachId != null) {
            val primaryGroup = existingGroups.first()
            coreDao.updateTrainingGroup(
              primaryGroup.copy(
                coachId = resolvedCoachId,
                nameAr = primaryGroupName?.ar?.trim()?.takeIf { it.isNotBlank() } ?: primaryGroup.nameAr,
                nameTr = primaryGroupName?.tr?.trim()?.takeIf { it.isNotBlank() } ?: primaryGroup.nameTr,
                scheduleSummaryAr = resolvedSchedule.ar,
                scheduleSummaryTr = resolvedSchedule.tr,
                capacity = capacity,
              ),
            )
            val sessions = opsDao.getSessionsForCourse(centerId, courseId)
            sessions.forEach { ses ->
              if (ses.coachId != resolvedCoachId) {
                opsDao.updateScheduleSession(ses.copy(coachId = resolvedCoachId))
              }
            }
            if (weeklySlotDrafts == null && existingCourse?.coachId != resolvedCoachId) {
              catDao.getWeeklySlotsForCourse(centerId, courseId).forEach { slot ->
                if (slot.isActive && slot.coachId != resolvedCoachId) {
                  catDao.updateWeeklyScheduleSlot(slot.copy(coachId = resolvedCoachId))
                }
              }
            }
            primaryGroup.groupId
          } else {
            existingGroups.firstOrNull()?.groupId
          }

        if (weeklySlotDrafts != null && resolvedCoachId != null && primaryGroupId != null) {
          specSchedOps.replaceCourseWeeklySlotsInTx(
            centerId = centerId,
            courseId = courseId,
            resolvedGroupId = primaryGroupId,
            resolvedCoachId = resolvedCoachId,
            startDateIso = finalStartDate,
            endDateIso = finalEndDate,
            drafts = weeklySlotDrafts,
            performedBy = actor,
          )
        } else if (weeklySlotDrafts == null && existingCourse == null && resolvedCoachId != null && primaryGroupId != null) {
          // Ensure a WeeklyScheduleSlot also exists for newly created legacy-mode courses
          val (sMin, eMin) = TimeFormatUtils.parseTimeRangeToMinutes(primarySessionTimeRange)
          val initialDraft =
            WeeklyScheduleSlotDraft(
              groupId = primaryGroupId,
              dayIndex = primarySessionDayIndex.coerceIn(0, 6),
              startMinuteOfDay = sMin,
              endMinuteOfDay = eMin,
              hall = primarySessionHall,
            )
          // Only insert directly without throwing if no conflict check requested on legacy quick create
          val existingDay = catDao.getActiveWeeklySlotsForDay(centerId, initialDraft.dayIndex)
          val conflict =
            existingDay.any {
              (it.coachId == resolvedCoachId || it.groupId == primaryGroupId) &&
                TimeFormatUtils.hasTimeOverlap(sMin, eMin, it.startMinuteOfDay, it.endMinuteOfDay)
            }
          if (!conflict) {
            specSchedOps.replaceCourseWeeklySlotsInTx(
              centerId = centerId,
              courseId = courseId,
              resolvedGroupId = primaryGroupId,
              resolvedCoachId = resolvedCoachId,
              startDateIso = finalStartDate,
              endDateIso = finalEndDate,
              drafts = listOf(initialDraft),
              performedBy = actor,
            )
          }
        }

        val reloaded = coreDao.getCourse(centerId, courseId) ?: courseEntity
        reloaded.toDomain().copy(
          specialization = resolvedSpec?.toDomain(),
          ageCategory = resolvedAgeCategory?.toDomain(),
        )
      }
    }

  suspend fun setCourseStatus(
    centerId: String,
    courseId: String,
    status: CourseStatus,
    isPublishedForEnrollment: Boolean,
    canManageCourses: Boolean,
  ): Result<Course> =
    runCatching {
      if (!canManageCourses) {
        throw CourseOperationException(CourseErrorCode.PERMISSION_DENIED)
      }
      database.withTransaction {
        val existing =
          coreDao.getCourse(centerId, courseId)
            ?: throw CourseOperationException(CourseErrorCode.COURSE_NOT_FOUND)
        val updated =
          existing.copy(
            status = status,
            isPublishedForEnrollment = isPublishedForEnrollment,
            updatedAtEpochMs = System.currentTimeMillis(),
          )
        coreDao.updateCourse(updated)
        updated.toDomain()
      }
    }

  suspend fun assignCoachToTarget(
    centerId: String,
    targetType: CoachAssignmentTargetType,
    targetId: String,
    newCoachId: String,
    reason: String,
    performedBy: String,
    canManage: Boolean,
  ): Result<Unit> =
    runCatching {
      if (!canManage) {
        throw CourseOperationException(CourseErrorCode.PERMISSION_DENIED)
      }
      val trimmedCoachId = newCoachId.trim()
      if (trimmedCoachId.isEmpty()) {
        throw CourseOperationException(CourseErrorCode.COACH_NOT_FOUND)
      }
      database.withTransaction {
        val coach =
          coachDao.getCoachById(centerId, trimmedCoachId)
            ?: throw CourseOperationException(CourseErrorCode.COACH_NOT_FOUND)
        if (coach.centerId != centerId) {
          throw CourseOperationException(CourseErrorCode.CROSS_CENTER_DENIED)
        }
        if (coach.status != CoachAccountStatus.ACTIVE) {
          throw CourseOperationException(CourseErrorCode.COACH_NOT_ACTIVE)
        }

        val now = System.currentTimeMillis()
        val actor = performedBy.ifBlank { "manager" }
        val prevCoachId: String? =
          when (targetType) {
            CoachAssignmentTargetType.COURSE -> {
              val course =
                coreDao.getCourse(centerId, targetId)
                  ?: throw CourseOperationException(CourseErrorCode.COURSE_NOT_FOUND)
              coreDao.updateCourse(course.copy(coachId = trimmedCoachId, updatedAtEpochMs = now))
              course.coachId
            }
            CoachAssignmentTargetType.GROUP -> {
              val group =
                coreDao.getTrainingGroup(centerId, targetId)
                  ?: throw CourseOperationException(CourseErrorCode.COURSE_NOT_FOUND)
              coreDao.updateTrainingGroup(group.copy(coachId = trimmedCoachId))
              group.coachId
            }
            CoachAssignmentTargetType.SESSION -> {
              val session =
                coreDao.getCourses(centerId).flatMap { c ->
                  opsDao.getSessionsForCourse(centerId, c.courseId)
                }.firstOrNull { it.sessionId == targetId }
                  ?: throw CourseOperationException(CourseErrorCode.COURSE_NOT_FOUND)
              opsDao.updateScheduleSession(session.copy(coachId = trimmedCoachId))
              session.coachId
            }
            CoachAssignmentTargetType.STUDENT -> {
              val student =
                coreDao.getStudent(centerId, targetId)
                  ?: throw CourseOperationException(CourseErrorCode.COURSE_NOT_FOUND)
              coreDao.updateStudent(student.copy(primaryCoachId = trimmedCoachId))
              student.primaryCoachId
            }
          }

        if (prevCoachId != trimmedCoachId) {
          if (targetType == CoachAssignmentTargetType.COURSE && !prevCoachId.isNullOrBlank()) {
            coachFinanceOps?.handleCourseCoachReassignmentInTx(
              centerId = centerId,
              courseId = targetId,
              previousCoachId = prevCoachId,
              newCoachId = trimmedCoachId,
              handoverDateIso = RegistrationDateCalculator.todayIso(),
              now = now,
            )
            catDao.getWeeklySlotsForCourse(centerId, targetId).forEach { slot ->
              if (slot.isActive && slot.coachId != trimmedCoachId) {
                catDao.updateWeeklyScheduleSlot(slot.copy(coachId = trimmedCoachId))
              }
            }
          }
          coachDao.insertAssignmentHistory(
            CoachAssignmentHistoryEntity(
              historyId = generateOpaqueId("cah"),
              centerId = centerId,
              targetType = targetType,
              targetId = targetId,
              previousCoachId = prevCoachId,
              newCoachId = trimmedCoachId,
              reason = reason.trim().ifBlank { "تغيير تعيين المدرب" },
              performedBy = actor,
              createdAtEpochMs = now,
            ),
          )
        }
      }
    }
}
