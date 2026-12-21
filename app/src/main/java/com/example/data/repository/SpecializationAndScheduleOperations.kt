package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.AcademyDatabase
import com.example.data.local.ActualClassSessionEntity
import com.example.data.local.AgeCategoryEntity
import com.example.data.local.CatalogAndScheduleDao
import com.example.data.local.CoachDao
import com.example.data.local.CoachSpecializationEntity
import com.example.data.local.CoreAcademyDao
import com.example.data.local.OperationsDao
import com.example.data.local.ScheduleChangeLogEntity
import com.example.data.local.ScheduleSessionEntity
import com.example.data.local.SpecializationEntity
import com.example.data.local.WeeklyScheduleSlotEntity
import com.example.data.local.toDomain
import com.example.domain.RegistrationDateCalculator
import com.example.model.AcademyWeekdayOrder
import com.example.model.ActualClassSession
import com.example.model.ActualClassSessionStatus
import com.example.model.AgeCategory
import com.example.model.AgeCategoryStatus
import com.example.model.BilingualText
import com.example.model.CoachAccountStatus
import com.example.model.CourseDiscipline
import com.example.model.ScheduleChangeLog
import com.example.model.ScheduleErrorCode
import com.example.model.ScheduleOperationException
import com.example.model.Specialization
import com.example.model.SpecializationStatus
import com.example.model.TimeFormatUtils
import com.example.model.WeeklyScheduleSlot
import com.example.model.WeeklyScheduleSlotDraft
import com.example.model.CatalogErrorCode
import com.example.model.CatalogOperationException
import com.example.model.generateOpaqueId

internal class SpecializationAndScheduleOperations(
  private val database: AcademyDatabase,
  private val coreDao: CoreAcademyDao,
  private val opsDao: OperationsDao,
  private val coachDao: CoachDao,
  private val catDao: CatalogAndScheduleDao,
) {
  suspend fun saveSpecialization(
    centerId: String,
    existingId: String? = null,
    name: BilingualText,
    legacyDiscipline: CourseDiscipline? = null,
    canManage: Boolean = true,
  ): Result<Specialization> =
    runCatching {
      if (!canManage) throw CatalogOperationException(CatalogErrorCode.PERMISSION_DENIED)
      val nameAr = name.ar.trim().ifBlank { name.tr.trim() }
      val nameTr = name.tr.trim().ifBlank { name.ar.trim() }
      if (nameAr.isBlank()) throw CatalogOperationException(CatalogErrorCode.EMPTY_NAME)
      val now = System.currentTimeMillis()
      database.withTransaction {
        val all = catDao.getSpecializations(centerId)
        val duplicate =
          all.firstOrNull {
            it.specializationId != existingId &&
              (it.nameAr.equals(nameAr, ignoreCase = true) ||
                it.nameTr.equals(nameTr, ignoreCase = true))
          }
        if (duplicate != null) {
          throw CatalogOperationException(CatalogErrorCode.DUPLICATE_NAME)
        }
        val existing =
          existingId?.takeIf { it.isNotBlank() }?.let { id ->
            catDao.getSpecialization(centerId, id)
              ?: throw CatalogOperationException(CatalogErrorCode.NOT_FOUND)
          }
        val entity =
          if (existing == null) {
            SpecializationEntity(
              specializationId = generateOpaqueId("spec"),
              centerId = centerId,
              nameAr = nameAr,
              nameTr = nameTr,
              legacyDiscipline = legacyDiscipline,
              status = SpecializationStatus.ACTIVE,
              createdAtEpochMs = now,
              updatedAtEpochMs = now,
            ).also { catDao.insertSpecialization(it) }
          } else {
            existing
              .copy(
                nameAr = nameAr,
                nameTr = nameTr,
                legacyDiscipline = legacyDiscipline ?: existing.legacyDiscipline,
                updatedAtEpochMs = now,
              )
              .also { catDao.updateSpecialization(it) }
          }
        entity.toDomain()
      }
    }

  suspend fun findOrCreateSpecializationByNameInTx(
    centerId: String,
    rawName: String,
    legacyDiscipline: CourseDiscipline? = null,
  ): SpecializationEntity {
    val clean = rawName.trim()
    if (clean.isBlank()) throw CatalogOperationException(CatalogErrorCode.EMPTY_NAME)
    val existing =
      catDao.getSpecializations(centerId).firstOrNull {
        it.nameAr.equals(clean, ignoreCase = true) || it.nameTr.equals(clean, ignoreCase = true)
      }
    if (existing != null) {
      return existing
    }
    val now = System.currentTimeMillis()
    val created =
      SpecializationEntity(
        specializationId = generateOpaqueId("spec"),
        centerId = centerId,
        nameAr = clean,
        nameTr = clean,
        legacyDiscipline = legacyDiscipline,
        status = SpecializationStatus.ACTIVE,
        createdAtEpochMs = now,
        updatedAtEpochMs = now,
      )
    catDao.insertSpecialization(created)
    return created
  }

  suspend fun setSpecializationArchived(
    centerId: String,
    specializationId: String,
    archived: Boolean,
    canManage: Boolean = true,
  ): Result<Specialization> =
    runCatching {
      if (!canManage) throw CatalogOperationException(CatalogErrorCode.PERMISSION_DENIED)
      database.withTransaction {
        val existing =
          catDao.getSpecialization(centerId, specializationId)
            ?: throw CatalogOperationException(CatalogErrorCode.NOT_FOUND)
        val status = if (archived) SpecializationStatus.ARCHIVED else SpecializationStatus.ACTIVE
        val now = System.currentTimeMillis()
        catDao.updateSpecializationStatus(centerId, specializationId, status, now)
        existing.copy(status = status, updatedAtEpochMs = now).toDomain()
      }
    }

  suspend fun syncCoachSpecializations(
    centerId: String,
    coachId: String,
    specializationIds: List<String>,
    inlineSpecializationNames: List<String> = emptyList(),
    fallbackDiscipline: CourseDiscipline? = null,
    canManage: Boolean = true,
  ): Result<List<String>> =
    runCatching {
      if (!canManage) throw CatalogOperationException(CatalogErrorCode.PERMISSION_DENIED)
      database.withTransaction {
        syncCoachSpecializationsInTx(
          centerId = centerId,
          coachId = coachId,
          specializationIds = specializationIds,
          inlineSpecializationNames = inlineSpecializationNames,
          fallbackDiscipline = fallbackDiscipline,
        )
      }
    }

  internal suspend fun syncCoachSpecializationsInTx(
    centerId: String,
    coachId: String,
    specializationIds: List<String>,
    inlineSpecializationNames: List<String>,
    fallbackDiscipline: CourseDiscipline?,
  ): List<String> {
    val existingLinks = catDao.getLinksForCoach(centerId, coachId).map { it.specializationId }.toSet()
    val resolvedIds = LinkedHashSet<String>()

    for (rawId in specializationIds) {
      val id = rawId.trim()
      if (id.isEmpty()) continue
      val spec =
        catDao.getSpecialization(centerId, id)
          ?: throw CatalogOperationException(CatalogErrorCode.NOT_FOUND)
      if (spec.status == SpecializationStatus.ARCHIVED && id !in existingLinks) {
        throw CatalogOperationException(CatalogErrorCode.ARCHIVED_ITEM)
      }
      resolvedIds += spec.specializationId
    }

    for (rawName in inlineSpecializationNames) {
      val trimmed = rawName.trim()
      if (trimmed.isEmpty()) continue
      val spec = findOrCreateSpecializationByNameInTx(centerId, trimmed, fallbackDiscipline)
      if (spec.status == SpecializationStatus.ARCHIVED && spec.specializationId !in existingLinks) {
        throw CatalogOperationException(CatalogErrorCode.ARCHIVED_ITEM)
      }
      resolvedIds += spec.specializationId
    }

    if (resolvedIds.isEmpty() && fallbackDiscipline != null) {
      val matchingFallback =
        catDao.getSpecializations(centerId).firstOrNull {
          it.legacyDiscipline == fallbackDiscipline && it.status == SpecializationStatus.ACTIVE
        }
      if (matchingFallback != null) {
        resolvedIds += matchingFallback.specializationId
      }
    }

    catDao.deleteLinksForCoach(centerId, coachId)
    val now = System.currentTimeMillis()
    if (resolvedIds.isNotEmpty()) {
      catDao.upsertCoachSpecializations(
        resolvedIds.map { specId ->
          CoachSpecializationEntity(
            centerId = centerId,
            coachId = coachId,
            specializationId = specId,
            createdAtEpochMs = now,
          )
        },
      )
    }
    return resolvedIds.toList()
  }

  suspend fun saveAgeCategory(
    centerId: String,
    existingId: String? = null,
    name: BilingualText,
    minAge: Int? = null,
    maxAge: Int? = null,
    canManage: Boolean = true,
  ): Result<AgeCategory> =
    runCatching {
      if (!canManage) throw CatalogOperationException(CatalogErrorCode.PERMISSION_DENIED)
      val nameAr = name.ar.trim().ifBlank { name.tr.trim() }
      val nameTr = name.tr.trim().ifBlank { name.ar.trim() }
      if (nameAr.isBlank()) throw CatalogOperationException(CatalogErrorCode.EMPTY_NAME)
      if (minAge != null && minAge < 0) {
        throw CatalogOperationException(CatalogErrorCode.INVALID_AGE_RANGE)
      }
      if (maxAge != null && maxAge < 0) {
        throw CatalogOperationException(CatalogErrorCode.INVALID_AGE_RANGE)
      }
      if (minAge != null && maxAge != null && maxAge < minAge) {
        throw CatalogOperationException(CatalogErrorCode.INVALID_AGE_RANGE)
      }
      val now = System.currentTimeMillis()
      database.withTransaction {
        val duplicate =
          catDao.getAgeCategories(centerId).firstOrNull {
            it.ageCategoryId != existingId &&
              (it.nameAr.equals(nameAr, ignoreCase = true) ||
                it.nameTr.equals(nameTr, ignoreCase = true))
          }
        if (duplicate != null) throw CatalogOperationException(CatalogErrorCode.DUPLICATE_NAME)
        val existing =
          existingId?.takeIf { it.isNotBlank() }?.let { id ->
            catDao.getAgeCategory(centerId, id)
              ?: throw CatalogOperationException(CatalogErrorCode.NOT_FOUND)
          }
        val entity =
          if (existing == null) {
            AgeCategoryEntity(
              ageCategoryId = generateOpaqueId("age"),
              centerId = centerId,
              nameAr = nameAr,
              nameTr = nameTr,
              minAge = minAge,
              maxAge = maxAge,
              status = AgeCategoryStatus.ACTIVE,
              createdAtEpochMs = now,
              updatedAtEpochMs = now,
            ).also { catDao.insertAgeCategory(it) }
          } else {
            existing
              .copy(
                nameAr = nameAr,
                nameTr = nameTr,
                minAge = minAge,
                maxAge = maxAge,
                updatedAtEpochMs = now,
              )
              .also { catDao.updateAgeCategory(it) }
          }
        entity.toDomain()
      }
    }

  suspend fun findOrCreateAgeCategoryByNameInTx(
    centerId: String,
    rawName: String,
  ): AgeCategoryEntity {
    val clean = rawName.trim()
    if (clean.isBlank()) throw CatalogOperationException(CatalogErrorCode.EMPTY_NAME)
    val existing =
      catDao.getAgeCategories(centerId).firstOrNull {
        it.nameAr.equals(clean, ignoreCase = true) || it.nameTr.equals(clean, ignoreCase = true)
      }
    if (existing != null) return existing
    val now = System.currentTimeMillis()
    val created =
      AgeCategoryEntity(
        ageCategoryId = generateOpaqueId("age"),
        centerId = centerId,
        nameAr = clean,
        nameTr = clean,
        minAge = null,
        maxAge = null,
        status = AgeCategoryStatus.ACTIVE,
        createdAtEpochMs = now,
        updatedAtEpochMs = now,
      )
    catDao.insertAgeCategory(created)
    return created
  }

  suspend fun setAgeCategoryArchived(
    centerId: String,
    ageCategoryId: String,
    archived: Boolean,
    canManage: Boolean = true,
  ): Result<AgeCategory> =
    runCatching {
      if (!canManage) throw CatalogOperationException(CatalogErrorCode.PERMISSION_DENIED)
      database.withTransaction {
        val existing =
          catDao.getAgeCategory(centerId, ageCategoryId)
            ?: throw CatalogOperationException(CatalogErrorCode.NOT_FOUND)
        val status = if (archived) AgeCategoryStatus.ARCHIVED else AgeCategoryStatus.ACTIVE
        val now = System.currentTimeMillis()
        catDao.updateAgeCategoryStatus(centerId, ageCategoryId, status, now)
        existing.copy(status = status, updatedAtEpochMs = now).toDomain()
      }
    }

  // --- Weekly Schedule Slots Builder & Validation ---

  suspend fun saveWeeklyScheduleSlot(
    centerId: String,
    courseId: String,
    existingSlotId: String? = null,
    groupId: String? = null,
    coachIdOverride: String? = null,
    dayIndex: Int,
    startMinuteOfDay: Int,
    endMinuteOfDay: Int,
    hall: BilingualText = BilingualText("القاعة الرئيسية", "Ana Salon"),
    reason: String = "",
    performedBy: String = "manager",
    canManage: Boolean = true,
  ): Result<WeeklyScheduleSlot> =
    runCatching {
      if (!canManage) throw ScheduleOperationException(ScheduleErrorCode.PERMISSION_DENIED)
      validateMinuteRange(dayIndex, startMinuteOfDay, endMinuteOfDay)
      val now = System.currentTimeMillis()
      val actor = performedBy.ifBlank { "manager" }

      database.withTransaction {
        val course =
          coreDao.getCourse(centerId, courseId)
            ?: throw ScheduleOperationException(ScheduleErrorCode.COURSE_NOT_FOUND)
        val resolvedCoachId =
          coachIdOverride?.trim()?.ifBlank { null }
            ?: course.coachId?.trim()?.ifBlank { null }
            ?: throw ScheduleOperationException(ScheduleErrorCode.COACH_NOT_ACTIVE)
        val coach = coachDao.getCoachById(centerId, resolvedCoachId)
        if (coach == null || coach.status != CoachAccountStatus.ACTIVE) {
          throw ScheduleOperationException(ScheduleErrorCode.COACH_NOT_ACTIVE)
        }
        val groups = coreDao.getGroupsForCourse(centerId, courseId)
        val resolvedGroupId =
          groupId?.takeIf { g -> groups.any { it.groupId == g } }
            ?: groups.firstOrNull()?.groupId
            ?: run {
              val newGrp =
                com.example.data.local.TrainingGroupEntity(
                  groupId = generateOpaqueId("grp"),
                  centerId = centerId,
                  courseId = courseId,
                  coachId = resolvedCoachId,
                  nameAr = "${course.titleAr} - المجموعة A",
                  nameTr = "${course.titleTr} - Grup A",
                  scheduleSummaryAr = course.scheduleSummaryAr,
                  scheduleSummaryTr = course.scheduleSummaryTr,
                  capacity = course.capacity,
                )
              coreDao.insertTrainingGroup(newGrp)
              newGrp.groupId
            }

        val daySlots = catDao.getActiveWeeklySlotsForDay(centerId, dayIndex)
        for (other in daySlots) {
          if (other.slotId == existingSlotId) continue
          if (TimeFormatUtils.hasTimeOverlap(startMinuteOfDay, endMinuteOfDay, other.startMinuteOfDay, other.endMinuteOfDay)) {
            if (other.coachId == resolvedCoachId) {
              throw ScheduleOperationException(ScheduleErrorCode.COACH_TIME_CONFLICT)
            }
            if (other.groupId == resolvedGroupId) {
              throw ScheduleOperationException(ScheduleErrorCode.GROUP_TIME_CONFLICT)
            }
          }
        }

        val hallAr = hall.ar.trim().ifBlank { hall.tr.trim().ifBlank { "القاعة الرئيسية" } }
        val hallTr = hall.tr.trim().ifBlank { hall.ar.trim().ifBlank { "Ana Salon" } }
        val existingSlot =
          existingSlotId?.takeIf { it.isNotBlank() }?.let { id ->
            catDao.getWeeklySlot(centerId, id)
              ?: throw ScheduleOperationException(ScheduleErrorCode.SLOT_NOT_FOUND)
          }

        val saved =
          if (existingSlot == null) {
            WeeklyScheduleSlotEntity(
              slotId = generateOpaqueId("slot"),
              centerId = centerId,
              courseId = courseId,
              groupId = resolvedGroupId,
              coachId = resolvedCoachId,
              dayIndex = dayIndex,
              startMinuteOfDay = startMinuteOfDay,
              endMinuteOfDay = endMinuteOfDay,
              hallAr = hallAr,
              hallTr = hallTr,
              effectiveStartDateIso = course.startDateIso,
              effectiveEndDateIso = course.endDateIso,
              isActive = true,
              createdAtEpochMs = now,
              updatedAtEpochMs = now,
            ).also { catDao.insertWeeklyScheduleSlot(it) }
          } else {
            existingSlot
              .copy(
                groupId = resolvedGroupId,
                coachId = resolvedCoachId,
                dayIndex = dayIndex,
                startMinuteOfDay = startMinuteOfDay,
                endMinuteOfDay = endMinuteOfDay,
                hallAr = hallAr,
                hallTr = hallTr,
                effectiveStartDateIso = course.startDateIso,
                effectiveEndDateIso = course.endDateIso,
                updatedAtEpochMs = now,
              )
              .also { catDao.updateWeeklyScheduleSlot(it) }
          }

        catDao.insertScheduleChangeLog(
          ScheduleChangeLogEntity(
            logId = generateOpaqueId("scl"),
            centerId = centerId,
            courseId = courseId,
            slotId = saved.slotId,
            actualSessionId = null,
            actionType = if (existingSlot == null) "CREATE_SLOT" else "UPDATE_SLOT",
            summary = "day=$dayIndex ${TimeFormatUtils.formatRange24(startMinuteOfDay, endMinuteOfDay)}",
            reason = reason.trim().ifBlank { "تحديث جدول الكورس" },
            performedBy = actor,
            createdAtEpochMs = now,
          ),
        )

        syncCourseScheduleProjectionInTx(centerId, courseId)
        saved.toDomain()
      }
    }

  internal suspend fun replaceCourseWeeklySlotsInTx(
    centerId: String,
    courseId: String,
    resolvedGroupId: String,
    resolvedCoachId: String,
    startDateIso: String,
    endDateIso: String,
    drafts: List<WeeklyScheduleSlotDraft>,
    performedBy: String,
  ) {
    // 1. Validate drafts internally and against other courses in the center
    drafts.forEach { d -> validateMinuteRange(d.dayIndex, d.startMinuteOfDay, d.endMinuteOfDay) }
    for (i in drafts.indices) {
      for (j in i + 1 until drafts.size) {
        val a = drafts[i]
        val b = drafts[j]
        if (a.dayIndex == b.dayIndex &&
          TimeFormatUtils.hasTimeOverlap(a.startMinuteOfDay, a.endMinuteOfDay, b.startMinuteOfDay, b.endMinuteOfDay)
        ) {
          throw ScheduleOperationException(ScheduleErrorCode.COACH_TIME_CONFLICT)
        }
      }
    }

    val existingSlots = catDao.getWeeklySlotsForCourse(centerId, courseId)
    val existingIds = existingSlots.map { it.slotId }.toSet()

    drafts.groupBy { it.dayIndex }.forEach { (dayIdx, dayDrafts) ->
      val otherSlots = catDao.getActiveWeeklySlotsForDay(centerId, dayIdx).filter { it.courseId != courseId }
      dayDrafts.forEach { draft ->
        val gid = draft.groupId ?: resolvedGroupId
        otherSlots.forEach { other ->
          if (TimeFormatUtils.hasTimeOverlap(draft.startMinuteOfDay, draft.endMinuteOfDay, other.startMinuteOfDay, other.endMinuteOfDay)) {
            if (other.coachId == resolvedCoachId) {
              throw ScheduleOperationException(ScheduleErrorCode.COACH_TIME_CONFLICT)
            }
            if (other.groupId == gid) {
              throw ScheduleOperationException(ScheduleErrorCode.GROUP_TIME_CONFLICT)
            }
          }
        }
      }
    }

    val now = System.currentTimeMillis()
    val keptIds = HashSet<String>()
    for (draft in drafts) {
      val gid = draft.groupId ?: resolvedGroupId
      val hallAr = draft.hall.ar.trim().ifBlank { draft.hall.tr.trim().ifBlank { "القاعة الرئيسية" } }
      val hallTr = draft.hall.tr.trim().ifBlank { draft.hall.ar.trim().ifBlank { "Ana Salon" } }
      val existing = draft.existingSlotId?.takeIf { it in existingIds }?.let { id ->
        existingSlots.firstOrNull { it.slotId == id }
      }
      if (existing != null) {
        keptIds += existing.slotId
        catDao.updateWeeklyScheduleSlot(
          existing.copy(
            groupId = gid,
            coachId = resolvedCoachId,
            dayIndex = draft.dayIndex,
            startMinuteOfDay = draft.startMinuteOfDay,
            endMinuteOfDay = draft.endMinuteOfDay,
            hallAr = hallAr,
            hallTr = hallTr,
            effectiveStartDateIso = startDateIso,
            effectiveEndDateIso = endDateIso,
            isActive = true,
            updatedAtEpochMs = now,
          ),
        )
      } else {
        val newId = generateOpaqueId("slot")
        keptIds += newId
        catDao.insertWeeklyScheduleSlot(
          WeeklyScheduleSlotEntity(
            slotId = newId,
            centerId = centerId,
            courseId = courseId,
            groupId = gid,
            coachId = resolvedCoachId,
            dayIndex = draft.dayIndex,
            startMinuteOfDay = draft.startMinuteOfDay,
            endMinuteOfDay = draft.endMinuteOfDay,
            hallAr = hallAr,
            hallTr = hallTr,
            effectiveStartDateIso = startDateIso,
            effectiveEndDateIso = endDateIso,
            isActive = true,
            createdAtEpochMs = now,
            updatedAtEpochMs = now,
          ),
        )
      }
    }

    existingSlots.filter { it.slotId !in keptIds }.forEach { removed ->
      catDao.deleteWeeklyScheduleSlot(centerId, removed.slotId)
      catDao.insertScheduleChangeLog(
        ScheduleChangeLogEntity(
          logId = generateOpaqueId("scl"),
          centerId = centerId,
          courseId = courseId,
          slotId = removed.slotId,
          actualSessionId = null,
          actionType = "DELETE_SLOT",
          summary = "day=${removed.dayIndex} ${TimeFormatUtils.formatRange24(removed.startMinuteOfDay, removed.endMinuteOfDay)}",
          reason = "تحديث مواعيد الكورس",
          performedBy = performedBy.ifBlank { "manager" },
          createdAtEpochMs = now,
        ),
      )
    }

    syncCourseScheduleProjectionInTx(centerId, courseId)
  }

  suspend fun deleteWeeklyScheduleSlot(
    centerId: String,
    slotId: String,
    reason: String = "",
    performedBy: String = "manager",
    canManage: Boolean = true,
  ): Result<Unit> =
    runCatching {
      if (!canManage) throw ScheduleOperationException(ScheduleErrorCode.PERMISSION_DENIED)
      val now = System.currentTimeMillis()
      val actor = performedBy.ifBlank { "manager" }
      database.withTransaction {
        val existing =
          catDao.getWeeklySlot(centerId, slotId)
            ?: throw ScheduleOperationException(ScheduleErrorCode.SLOT_NOT_FOUND)
        catDao.deleteWeeklyScheduleSlot(centerId, slotId)
        catDao.insertScheduleChangeLog(
          ScheduleChangeLogEntity(
            logId = generateOpaqueId("scl"),
            centerId = centerId,
            courseId = existing.courseId,
            slotId = slotId,
            actualSessionId = null,
            actionType = "DELETE_SLOT",
            summary = "day=${existing.dayIndex} ${TimeFormatUtils.formatRange24(existing.startMinuteOfDay, existing.endMinuteOfDay)}",
            reason = reason.trim().ifBlank { "حذف موعد أسبوعي" },
            performedBy = actor,
            createdAtEpochMs = now,
          ),
        )
        syncCourseScheduleProjectionInTx(centerId, existing.courseId)
      }
    }

  internal suspend fun syncCourseScheduleProjectionInTx(centerId: String, courseId: String) {
    val slots =
      catDao.getWeeklySlotsForCourse(centerId, courseId)
        .filter { it.isActive }
        .sortedWith(
          compareBy<WeeklyScheduleSlotEntity>(
            { AcademyWeekdayOrder.sortRank(it.dayIndex) },
            { it.startMinuteOfDay },
          ),
        )
    // Rebuild schedule_sessions for this course ONLY if attendance records don't depend on exact legacy IDs
    val existingSessions = opsDao.getSessionsForCourse(centerId, courseId)
    val slotIds = slots.map { it.slotId }.toSet()

    // Keep schedule_sessions aligned 1-to-1 with weekly slots via derived sessionId or reuse matching day/range
    val bySlotSessionId =
      existingSessions.associateBy { ses ->
        if (ses.sessionId.startsWith("ses_")) "slot_${ses.sessionId}" else ses.sessionId
      }

    val updatedIds = HashSet<String>()
    slots.forEach { slot ->
      val mappedSesId =
        if (slot.slotId.startsWith("slot_")) slot.slotId.removePrefix("slot_")
        else "ses_${slot.slotId}"
      updatedIds += mappedSesId
      val entity =
        ScheduleSessionEntity(
          sessionId = mappedSesId,
          centerId = centerId,
          courseId = courseId,
          groupId = slot.groupId,
          coachId = slot.coachId,
          dayIndex = slot.dayIndex,
          timeRange = TimeFormatUtils.formatRange24(slot.startMinuteOfDay, slot.endMinuteOfDay),
          hallAr = slot.hallAr,
          hallTr = slot.hallTr,
        )
      opsDao.upsertScheduleSessions(listOf(entity))
    }

    existingSessions.filter { it.sessionId !in updatedIds }.forEach { orphan ->
      opsDao.deleteScheduleSession(centerId, orphan.sessionId)
    }

    if (slots.isNotEmpty()) {
      val summaryAr =
        slots.joinToString(" • ") { s ->
          "${DAY_AR[s.dayIndex] ?: ""} ${TimeFormatUtils.formatRange24(s.startMinuteOfDay, s.endMinuteOfDay)}"
        }
      val summaryTr =
        slots.joinToString(" • ") { s ->
          "${DAY_TR[s.dayIndex] ?: ""} ${TimeFormatUtils.formatRange24(s.startMinuteOfDay, s.endMinuteOfDay)}"
        }
      coreDao.getCourse(centerId, courseId)?.let { course ->
        coreDao.updateCourse(
          course.copy(
            scheduleSummaryAr = summaryAr,
            scheduleSummaryTr = summaryTr,
          ),
        )
      }
      coreDao.getGroupsForCourse(centerId, courseId).forEach { grp ->
        coreDao.updateTrainingGroup(
          grp.copy(
            scheduleSummaryAr = summaryAr,
            scheduleSummaryTr = summaryTr,
          ),
        )
      }
    }
  }

  // --- Actual Class Sessions: Record / Execute / Override / Cancel ---

  suspend fun recordOrExecuteActualClassSession(
    centerId: String,
    courseId: String,
    groupId: String? = null,
    slotId: String? = null,
    coachIdOverride: String? = null,
    sessionDateIso: String,
    startMinuteOfDay: Int,
    endMinuteOfDay: Int,
    hall: BilingualText = BilingualText("القاعة الرئيسية", "Ana Salon"),
    markExecuted: Boolean = true,
    approvedForPay: Boolean = true,
    notes: String = "",
    performedBy: String = "manager",
    canManage: Boolean = true,
  ): Result<ActualClassSession> =
    runCatching {
      if (!canManage) throw ScheduleOperationException(ScheduleErrorCode.PERMISSION_DENIED)
      validateMinuteRange(0, startMinuteOfDay, endMinuteOfDay)
      val cleanDate = sessionDateIso.trim()
      if (!RegistrationDateCalculator.isValidIsoDate(cleanDate)) {
        throw ScheduleOperationException(ScheduleErrorCode.INVALID_DATE_RANGE)
      }
      val now = System.currentTimeMillis()
      val actor = performedBy.ifBlank { "manager" }

      database.withTransaction {
        val course =
          coreDao.getCourse(centerId, courseId)
            ?: throw ScheduleOperationException(ScheduleErrorCode.COURSE_NOT_FOUND)
        val resolvedCoachId =
          coachIdOverride?.trim()?.ifBlank { null }
            ?: course.coachId?.trim()?.ifBlank { null }
            ?: throw ScheduleOperationException(ScheduleErrorCode.COACH_NOT_ACTIVE)
        val coach = coachDao.getCoachById(centerId, resolvedCoachId)
        if (coach == null || coach.status != CoachAccountStatus.ACTIVE) {
          throw ScheduleOperationException(ScheduleErrorCode.COACH_NOT_ACTIVE)
        }
        val groups = coreDao.getGroupsForCourse(centerId, courseId)
        val resolvedGroupId =
          groupId?.takeIf { id -> groups.any { it.groupId == id } }
            ?: groups.firstOrNull()?.groupId
            ?: throw ScheduleOperationException(ScheduleErrorCode.COURSE_NOT_FOUND)

        val existingForSlotDate =
          slotId?.takeIf { it.isNotBlank() }?.let { sid ->
            catDao.findActualSessionBySlotAndDate(centerId, sid, cleanDate)
          }

        // Check conflicts against other non-cancelled actual sessions on the same date
        val coachSessions =
          catDao.getActualSessionsForCoachOnDate(centerId, cleanDate, resolvedCoachId)
            .filter { it.status != ActualClassSessionStatus.CANCELLED && it.actualSessionId != existingForSlotDate?.actualSessionId }
        if (coachSessions.any { TimeFormatUtils.hasTimeOverlap(startMinuteOfDay, endMinuteOfDay, it.startMinuteOfDay, it.endMinuteOfDay) }) {
          throw ScheduleOperationException(ScheduleErrorCode.COACH_TIME_CONFLICT)
        }
        val groupSessions =
          catDao.getActualSessionsForGroupOnDate(centerId, cleanDate, resolvedGroupId)
            .filter { it.status != ActualClassSessionStatus.CANCELLED && it.actualSessionId != existingForSlotDate?.actualSessionId }
        if (groupSessions.any { TimeFormatUtils.hasTimeOverlap(startMinuteOfDay, endMinuteOfDay, it.startMinuteOfDay, it.endMinuteOfDay) }) {
          throw ScheduleOperationException(ScheduleErrorCode.GROUP_TIME_CONFLICT)
        }

        val status = if (markExecuted) ActualClassSessionStatus.EXECUTED else ActualClassSessionStatus.SCHEDULED
        val hallAr = hall.ar.trim().ifBlank { hall.tr.trim().ifBlank { "القاعة الرئيسية" } }
        val hallTr = hall.tr.trim().ifBlank { hall.ar.trim().ifBlank { "Ana Salon" } }

        val saved =
          if (existingForSlotDate == null) {
            ActualClassSessionEntity(
              actualSessionId = generateOpaqueId("acs"),
              centerId = centerId,
              courseId = courseId,
              groupId = resolvedGroupId,
              slotId = slotId?.takeIf { it.isNotBlank() },
              coachId = resolvedCoachId,
              sessionDateIso = cleanDate,
              startMinuteOfDay = startMinuteOfDay,
              endMinuteOfDay = endMinuteOfDay,
              hallAr = hallAr,
              hallTr = hallTr,
              status = status,
              approvedForPay = markExecuted && approvedForPay,
              originalDateIso = null,
              originalStartMinuteOfDay = null,
              originalEndMinuteOfDay = null,
              originalCoachId = null,
              changeReason = "",
              notes = notes.trim(),
              modifiedBy = actor,
              modifiedAtEpochMs = now,
              executedAtEpochMs = if (markExecuted) now else null,
              createdAtEpochMs = now,
              updatedAtEpochMs = now,
            ).also { catDao.insertActualClassSession(it) }
          } else {
            existingForSlotDate
              .copy(
                coachId = resolvedCoachId,
                startMinuteOfDay = startMinuteOfDay,
                endMinuteOfDay = endMinuteOfDay,
                hallAr = hallAr,
                hallTr = hallTr,
                status = status,
                approvedForPay = markExecuted && approvedForPay,
                notes = notes.trim().ifBlank { existingForSlotDate.notes },
                modifiedBy = actor,
                modifiedAtEpochMs = now,
                executedAtEpochMs = if (markExecuted) now else existingForSlotDate.executedAtEpochMs,
                updatedAtEpochMs = now,
              )
              .also { catDao.updateActualClassSession(it) }
          }

        catDao.insertScheduleChangeLog(
          ScheduleChangeLogEntity(
            logId = generateOpaqueId("scl"),
            centerId = centerId,
            courseId = courseId,
            slotId = saved.slotId,
            actualSessionId = saved.actualSessionId,
            actionType = if (markExecuted) "EXECUTE_SESSION" else "RECORD_SESSION",
            summary = "$cleanDate ${TimeFormatUtils.formatRange24(startMinuteOfDay, endMinuteOfDay)}",
            reason = notes.trim().ifBlank { if (markExecuted) "تسجيل حصة منفذة" else "جدولة حصة فعلية" },
            performedBy = actor,
            createdAtEpochMs = now,
          ),
        )
        saved.toDomain()
      }
    }

  suspend fun markActualSessionExecuted(
    centerId: String,
    actualSessionId: String,
    approvedForPay: Boolean = true,
    notes: String = "",
    performedBy: String = "manager",
    canManage: Boolean = true,
  ): Result<ActualClassSession> =
    runCatching {
      if (!canManage) throw ScheduleOperationException(ScheduleErrorCode.PERMISSION_DENIED)
      val now = System.currentTimeMillis()
      val actor = performedBy.ifBlank { "manager" }
      database.withTransaction {
        val existing =
          catDao.getActualClassSession(centerId, actualSessionId)
            ?: throw ScheduleOperationException(ScheduleErrorCode.SESSION_NOT_FOUND)
        val updated =
          existing.copy(
            status = ActualClassSessionStatus.EXECUTED,
            approvedForPay = approvedForPay,
            notes = notes.trim().ifBlank { existing.notes },
            modifiedBy = actor,
            modifiedAtEpochMs = now,
            executedAtEpochMs = now,
            updatedAtEpochMs = now,
          )
        catDao.updateActualClassSession(updated)
        catDao.insertScheduleChangeLog(
          ScheduleChangeLogEntity(
            logId = generateOpaqueId("scl"),
            centerId = centerId,
            courseId = existing.courseId,
            slotId = existing.slotId,
            actualSessionId = actualSessionId,
            actionType = "EXECUTE_SESSION",
            summary = "${existing.sessionDateIso} ${TimeFormatUtils.formatRange24(existing.startMinuteOfDay, existing.endMinuteOfDay)} pay=$approvedForPay",
            reason = notes.trim().ifBlank { "اعتماد تنفيذ الحصة" },
            performedBy = actor,
            createdAtEpochMs = now,
          ),
        )
        updated.toDomain()
      }
    }

  suspend fun overrideSingleOccurrence(
    centerId: String,
    actualSessionId: String? = null,
    slotId: String? = null,
    originalDateIso: String? = null,
    newDateIso: String,
    newStartMinuteOfDay: Int,
    newEndMinuteOfDay: Int,
    newCoachId: String? = null,
    hall: BilingualText? = null,
    reason: String,
    performedBy: String = "manager",
    canManage: Boolean = true,
  ): Result<ActualClassSession> =
    runCatching {
      if (!canManage) throw ScheduleOperationException(ScheduleErrorCode.PERMISSION_DENIED)
      val cleanReason = reason.trim()
      if (cleanReason.isEmpty()) throw ScheduleOperationException(ScheduleErrorCode.REASON_REQUIRED)
      validateMinuteRange(0, newStartMinuteOfDay, newEndMinuteOfDay)
      val cleanNewDate = newDateIso.trim()
      if (!RegistrationDateCalculator.isValidIsoDate(cleanNewDate)) {
        throw ScheduleOperationException(ScheduleErrorCode.INVALID_DATE_RANGE)
      }
      val now = System.currentTimeMillis()
      val actor = performedBy.ifBlank { "manager" }

      database.withTransaction {
        val existingActual =
          actualSessionId?.takeIf { it.isNotBlank() }?.let { id ->
            catDao.getActualClassSession(centerId, id)
              ?: throw ScheduleOperationException(ScheduleErrorCode.SESSION_NOT_FOUND)
          }
        val slot =
          (existingActual?.slotId ?: slotId)?.takeIf { it.isNotBlank() }?.let { sid ->
            catDao.getWeeklySlot(centerId, sid)
          }
        val baseCourseId =
          existingActual?.courseId ?: slot?.courseId
            ?: throw ScheduleOperationException(ScheduleErrorCode.SESSION_NOT_FOUND)
        val baseGroupId =
          existingActual?.groupId ?: slot?.groupId
            ?: throw ScheduleOperationException(ScheduleErrorCode.SESSION_NOT_FOUND)
        val resolvedCoachId =
          newCoachId?.trim()?.ifBlank { null }
            ?: existingActual?.coachId
            ?: slot?.coachId
            ?: throw ScheduleOperationException(ScheduleErrorCode.COACH_NOT_ACTIVE)
        val coach = coachDao.getCoachById(centerId, resolvedCoachId)
        if (coach == null || coach.status != CoachAccountStatus.ACTIVE) {
          throw ScheduleOperationException(ScheduleErrorCode.COACH_NOT_ACTIVE)
        }

        // Check conflict on newDateIso
        val coachDaySessions =
          catDao.getActualSessionsForCoachOnDate(centerId, cleanNewDate, resolvedCoachId)
            .filter { it.status != ActualClassSessionStatus.CANCELLED && it.actualSessionId != existingActual?.actualSessionId }
        if (coachDaySessions.any { TimeFormatUtils.hasTimeOverlap(newStartMinuteOfDay, newEndMinuteOfDay, it.startMinuteOfDay, it.endMinuteOfDay) }) {
          throw ScheduleOperationException(ScheduleErrorCode.COACH_TIME_CONFLICT)
        }
        val groupDaySessions =
          catDao.getActualSessionsForGroupOnDate(centerId, cleanNewDate, baseGroupId)
            .filter { it.status != ActualClassSessionStatus.CANCELLED && it.actualSessionId != existingActual?.actualSessionId }
        if (groupDaySessions.any { TimeFormatUtils.hasTimeOverlap(newStartMinuteOfDay, newEndMinuteOfDay, it.startMinuteOfDay, it.endMinuteOfDay) }) {
          throw ScheduleOperationException(ScheduleErrorCode.GROUP_TIME_CONFLICT)
        }

        val hallAr =
          hall?.ar?.trim()?.takeIf { it.isNotBlank() }
            ?: existingActual?.hallAr
            ?: slot?.hallAr
            ?: "القاعة الرئيسية"
        val hallTr =
          hall?.tr?.trim()?.takeIf { it.isNotBlank() }
            ?: existingActual?.hallTr
            ?: slot?.hallTr
            ?: "Ana Salon"

        val origDate = existingActual?.originalDateIso ?: existingActual?.sessionDateIso ?: originalDateIso ?: cleanNewDate
        val origStart = existingActual?.originalStartMinuteOfDay ?: existingActual?.startMinuteOfDay ?: slot?.startMinuteOfDay ?: newStartMinuteOfDay
        val origEnd = existingActual?.originalEndMinuteOfDay ?: existingActual?.endMinuteOfDay ?: slot?.endMinuteOfDay ?: newEndMinuteOfDay
        val origCoach = existingActual?.originalCoachId ?: existingActual?.coachId ?: slot?.coachId ?: resolvedCoachId

        val saved =
          if (existingActual != null) {
            existingActual
              .copy(
                coachId = resolvedCoachId,
                sessionDateIso = cleanNewDate,
                startMinuteOfDay = newStartMinuteOfDay,
                endMinuteOfDay = newEndMinuteOfDay,
                hallAr = hallAr,
                hallTr = hallTr,
                status = ActualClassSessionStatus.MODIFIED,
                originalDateIso = origDate,
                originalStartMinuteOfDay = origStart,
                originalEndMinuteOfDay = origEnd,
                originalCoachId = origCoach,
                changeReason = cleanReason,
                modifiedBy = actor,
                modifiedAtEpochMs = now,
                updatedAtEpochMs = now,
              )
              .also { catDao.updateActualClassSession(it) }
          } else {
            ActualClassSessionEntity(
              actualSessionId = generateOpaqueId("acs"),
              centerId = centerId,
              courseId = baseCourseId,
              groupId = baseGroupId,
              slotId = slot?.slotId,
              coachId = resolvedCoachId,
              sessionDateIso = cleanNewDate,
              startMinuteOfDay = newStartMinuteOfDay,
              endMinuteOfDay = newEndMinuteOfDay,
              hallAr = hallAr,
              hallTr = hallTr,
              status = ActualClassSessionStatus.MODIFIED,
              approvedForPay = true,
              originalDateIso = origDate,
              originalStartMinuteOfDay = origStart,
              originalEndMinuteOfDay = origEnd,
              originalCoachId = origCoach,
              changeReason = cleanReason,
              notes = "",
              modifiedBy = actor,
              modifiedAtEpochMs = now,
              executedAtEpochMs = null,
              createdAtEpochMs = now,
              updatedAtEpochMs = now,
            ).also { catDao.insertActualClassSession(it) }
          }

        catDao.insertScheduleChangeLog(
          ScheduleChangeLogEntity(
            logId = generateOpaqueId("scl"),
            centerId = centerId,
            courseId = baseCourseId,
            slotId = saved.slotId,
            actualSessionId = saved.actualSessionId,
            actionType = "OVERRIDE_SESSION",
            summary = "$origDate -> $cleanNewDate ${TimeFormatUtils.formatRange24(newStartMinuteOfDay, newEndMinuteOfDay)}",
            reason = cleanReason,
            performedBy = actor,
            createdAtEpochMs = now,
          ),
        )
        saved.toDomain()
      }
    }

  suspend fun cancelSingleOccurrence(
    centerId: String,
    actualSessionId: String? = null,
    slotId: String? = null,
    sessionDateIso: String? = null,
    reason: String,
    performedBy: String = "manager",
    canManage: Boolean = true,
  ): Result<ActualClassSession> =
    runCatching {
      if (!canManage) throw ScheduleOperationException(ScheduleErrorCode.PERMISSION_DENIED)
      val cleanReason = reason.trim()
      if (cleanReason.isEmpty()) throw ScheduleOperationException(ScheduleErrorCode.REASON_REQUIRED)
      val now = System.currentTimeMillis()
      val actor = performedBy.ifBlank { "manager" }

      database.withTransaction {
        val existing =
          actualSessionId?.takeIf { it.isNotBlank() }?.let { id ->
            catDao.getActualClassSession(centerId, id)
          }
            ?: if (!slotId.isNullOrBlank() && !sessionDateIso.isNullOrBlank()) {
              catDao.findActualSessionBySlotAndDate(centerId, slotId, sessionDateIso.trim())
            } else {
              null
            }

        val saved =
          if (existing != null) {
            existing
              .copy(
                status = ActualClassSessionStatus.CANCELLED,
                approvedForPay = false,
                originalDateIso = existing.originalDateIso ?: existing.sessionDateIso,
                originalStartMinuteOfDay = existing.originalStartMinuteOfDay ?: existing.startMinuteOfDay,
                originalEndMinuteOfDay = existing.originalEndMinuteOfDay ?: existing.endMinuteOfDay,
                originalCoachId = existing.originalCoachId ?: existing.coachId,
                changeReason = cleanReason,
                modifiedBy = actor,
                modifiedAtEpochMs = now,
                updatedAtEpochMs = now,
              )
              .also { catDao.updateActualClassSession(it) }
          } else {
            val slot =
              slotId?.takeIf { it.isNotBlank() }?.let { sid ->
                catDao.getWeeklySlot(centerId, sid)
              } ?: throw ScheduleOperationException(ScheduleErrorCode.SESSION_NOT_FOUND)
            val dateIso =
              sessionDateIso?.trim()?.takeIf { RegistrationDateCalculator.isValidIsoDate(it) }
                ?: RegistrationDateCalculator.todayIso()
            ActualClassSessionEntity(
              actualSessionId = generateOpaqueId("acs"),
              centerId = centerId,
              courseId = slot.courseId,
              groupId = slot.groupId,
              slotId = slot.slotId,
              coachId = slot.coachId,
              sessionDateIso = dateIso,
              startMinuteOfDay = slot.startMinuteOfDay,
              endMinuteOfDay = slot.endMinuteOfDay,
              hallAr = slot.hallAr,
              hallTr = slot.hallTr,
              status = ActualClassSessionStatus.CANCELLED,
              approvedForPay = false,
              originalDateIso = dateIso,
              originalStartMinuteOfDay = slot.startMinuteOfDay,
              originalEndMinuteOfDay = slot.endMinuteOfDay,
              originalCoachId = slot.coachId,
              changeReason = cleanReason,
              notes = "",
              modifiedBy = actor,
              modifiedAtEpochMs = now,
              executedAtEpochMs = null,
              createdAtEpochMs = now,
              updatedAtEpochMs = now,
            ).also { catDao.insertActualClassSession(it) }
          }

        catDao.insertScheduleChangeLog(
          ScheduleChangeLogEntity(
            logId = generateOpaqueId("scl"),
            centerId = centerId,
            courseId = saved.courseId,
            slotId = saved.slotId,
            actualSessionId = saved.actualSessionId,
            actionType = "CANCEL_SESSION",
            summary = "${saved.sessionDateIso} ${TimeFormatUtils.formatRange24(saved.startMinuteOfDay, saved.endMinuteOfDay)}",
            reason = cleanReason,
            performedBy = actor,
            createdAtEpochMs = now,
          ),
        )
        saved.toDomain()
      }
    }

  private fun validateMinuteRange(dayIndex: Int, startMin: Int, endMin: Int) {
    if (dayIndex !in 0..6) {
      throw ScheduleOperationException(ScheduleErrorCode.INVALID_TIME_RANGE)
    }
    if (startMin !in 0 until 24 * 60 || endMin !in 1..24 * 60 || endMin <= startMin) {
      throw ScheduleOperationException(ScheduleErrorCode.INVALID_TIME_RANGE)
    }
  }

  companion object {
    private val DAY_AR = mapOf(
      0 to "إثنين",
      1 to "ثلاثاء",
      2 to "أربعاء",
      3 to "خميس",
      4 to "جمعة",
      5 to "سبت",
      6 to "أحد",
    )
    private val DAY_TR = mapOf(
      0 to "Pzt",
      1 to "Sal",
      2 to "Çar",
      3 to "Per",
      4 to "Cum",
      5 to "Cmt",
      6 to "Paz",
    )
  }
}
