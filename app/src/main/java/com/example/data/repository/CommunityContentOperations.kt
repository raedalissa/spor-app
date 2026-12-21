package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.AcademyDatabase
import com.example.data.local.AcademyStoryEntity
import com.example.data.local.AchievementEntity
import com.example.data.local.AchievementImageStorage
import com.example.data.local.CommunityDao
import com.example.data.local.CoreAcademyDao
import com.example.data.local.StoryPublishingSettingsEntity
import com.example.data.local.StoryViewEntity
import com.example.data.local.toDomain
import java.io.File
import com.example.domain.RegistrationDateCalculator
import com.example.model.AcademyStory
import com.example.model.Achievement
import com.example.model.AchievementPublishStatus
import com.example.model.BilingualText
import com.example.model.ContentErrorCode
import com.example.model.ContentOperationException
import com.example.model.STORY_TTL_24H_MS
import com.example.model.SaveAchievementRequest
import com.example.model.SaveStoryRequest
import com.example.model.StoryPublishMode
import com.example.model.StoryPublishStatus
import com.example.model.StoryPublishingSettings
import com.example.model.StoryViewerInfo
import com.example.model.UserRole
import com.example.model.canViewStoryInsights
import com.example.model.generateOpaqueId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal class CommunityContentOperations(
  private val database: AcademyDatabase,
  private val coreDao: CoreAcademyDao,
  private val commDao: CommunityDao,
  private val wallClockMs: () -> Long = { System.currentTimeMillis() },
  private val appFilesDir: File? = null,
) {
  /** Unified 24h validity check shared by repository and viewer logic. */
  fun isStoryCurrentlyValid(
    story: AcademyStory,
    nowEpochMs: Long = wallClockMs(),
    referenceDateIso: String = RegistrationDateCalculator.todayIso(),
  ): Boolean = story.isPubliclyVisible(referenceDateIso = referenceDateIso, nowEpochMs = nowEpochMs)
  suspend fun saveStory(
    request: SaveStoryRequest,
    canManageContent: Boolean = true,
  ): Result<AcademyStory> =
    runCatching {
      val settings =
        commDao.getStoryPublishingSettings(request.centerId)?.toDomain()
          ?: StoryPublishingSettings(centerId = request.centerId)
      val effectiveMode =
        if (request.authorRole == UserRole.MANAGER && canManageContent) {
          StoryPublishMode.DIRECT_PUBLISH
        } else {
          settings.modeFor(request.authorRole)
        }
      if (request.authorRole != UserRole.MANAGER && effectiveMode == StoryPublishMode.VIEW_ONLY) {
        throw ContentOperationException(ContentErrorCode.PERMISSION_DENIED)
      }
      // Non-managers cannot edit existing stories
      if (!canManageContent && !request.existingStoryId.isNullOrBlank()) {
        throw ContentOperationException(ContentErrorCode.PERMISSION_DENIED)
      }

      val rawTitleAr = request.titleAr.trim()
      val rawTitleTr = request.titleTr.trim()
      if (rawTitleAr.isEmpty() && rawTitleTr.isEmpty()) {
        throw ContentOperationException(ContentErrorCode.EMPTY_TITLE)
      }
      val rawBodyAr = request.bodyAr.trim()
      val rawBodyTr = request.bodyTr.trim()
      if (rawBodyAr.isEmpty() && rawBodyTr.isEmpty()) {
        throw ContentOperationException(ContentErrorCode.EMPTY_BODY)
      }

      val pubIso = request.publishedDateIso.trim().ifBlank { RegistrationDateCalculator.todayIso() }
      if (RegistrationDateCalculator.parseIsoCalendar(pubIso) == null) {
        throw ContentOperationException(ContentErrorCode.INVALID_DATE_FORMAT)
      }
      val expIso = request.expiresAtDateIso.trim()
      if (expIso.isNotBlank()) {
        if (RegistrationDateCalculator.parseIsoCalendar(expIso) == null) {
          throw ContentOperationException(ContentErrorCode.INVALID_DATE_FORMAT)
        }
        if (expIso < pubIso) {
          throw ContentOperationException(ContentErrorCode.INVALID_DATE_RANGE)
        }
      }

      val resolvedTitleAr = rawTitleAr.ifBlank { rawTitleTr }
      val resolvedTitleTr = rawTitleTr.ifBlank { resolvedTitleAr }
      val resolvedSubtitleAr = request.subtitleAr.trim().ifBlank { request.subtitleTr.trim() }
      val resolvedSubtitleTr = request.subtitleTr.trim().ifBlank { resolvedSubtitleAr }
      val resolvedBodyAr = rawBodyAr.ifBlank { rawBodyTr }
      val resolvedBodyTr = rawBodyTr.ifBlank { resolvedBodyAr }
      val resolvedTagAr =
        request.tagAr.trim().ifBlank { request.tagTr.trim() }.ifBlank { "أخبار الأكاديمية" }
      val resolvedTagTr =
        request.tagTr.trim().ifBlank { request.tagAr.trim() }.ifBlank { "Akademi Haberleri" }
      val now = wallClockMs()
      val linkedAchievementId = request.achievementId?.trim()?.takeIf { it.isNotBlank() }

      database.withTransaction {
        if (linkedAchievementId != null) {
          val ach =
            commDao.getAchievementById(linkedAchievementId)
              ?: throw ContentOperationException(ContentErrorCode.NOT_FOUND)
          if (ach.centerId != request.centerId) {
            throw ContentOperationException(ContentErrorCode.CENTER_MISMATCH)
          }
        }

        val existingId = request.existingStoryId?.takeIf { it.isNotBlank() }
        val existing =
          if (existingId != null) {
            commDao.getStoryById(existingId)
              ?: throw ContentOperationException(ContentErrorCode.NOT_FOUND)
          } else if (linkedAchievementId != null) {
            commDao.getStoryByAchievementId(request.centerId, linkedAchievementId)
          } else {
            null
          }
        if (existing != null && existing.centerId != request.centerId) {
          throw ContentOperationException(ContentErrorCode.CENTER_MISMATCH)
        }

        val targetStatus =
          when {
            existing != null -> existing.status
            request.authorRole != UserRole.MANAGER && effectiveMode == StoryPublishMode.REQUIRES_APPROVAL ->
              StoryPublishStatus.PENDING_APPROVAL
            request.authorRole != UserRole.MANAGER && effectiveMode == StoryPublishMode.DIRECT_PUBLISH ->
              StoryPublishStatus.PUBLISHED
            else -> StoryPublishStatus.ACTIVE
          }

        val resolvedExpiresAtEpochMs =
          when {
            targetStatus == StoryPublishStatus.PENDING_APPROVAL -> 0L
            request.expiresAtEpochMs > 0L -> request.expiresAtEpochMs
            existing != null && existing.expiresAtEpochMs > 0L -> existing.expiresAtEpochMs
            expIso.isNotBlank() -> 0L // Honor explicit ISO expiry date for legacy/date-based tests
            else -> now + STORY_TTL_24H_MS
          }

        val entity =
          AcademyStoryEntity(
            id = existing?.id ?: generateOpaqueId("str"),
            centerId = request.centerId,
            titleAr = resolvedTitleAr,
            titleTr = resolvedTitleTr,
            subtitleAr = resolvedSubtitleAr,
            subtitleTr = resolvedSubtitleTr,
            bodyAr = resolvedBodyAr,
            bodyTr = resolvedBodyTr,
            tagAr = resolvedTagAr,
            tagTr = resolvedTagTr,
            dateLabelAr = pubIso,
            dateLabelTr = pubIso,
            useGymHeroImage = request.useGymHeroImage,
            imageUri = request.imageUri?.trim()?.takeIf { it.isNotBlank() },
            status = targetStatus,
            publishedDateIso = pubIso,
            expiresAtDateIso = expIso,
            expiresAtEpochMs = resolvedExpiresAtEpochMs,
            achievementId = linkedAchievementId ?: existing?.achievementId,
            authorRole =
              existing?.authorRole?.takeIf { it.isNotBlank() } ?: request.authorRole.name,
            authorDisplayName =
              existing?.authorDisplayName?.takeIf { it.isNotBlank() }
                ?: request.authorDisplayName.trim(),
            createdByUserId =
              existing?.createdByUserId?.takeIf { it.isNotBlank() } ?: request.actorUserId,
            createdAtEpochMs =
              existing?.createdAtEpochMs?.takeIf { it > 0L } ?: now,
            updatedAtEpochMs = now,
            archivedAtEpochMs = existing?.archivedAtEpochMs,
          )
        commDao.upsertStory(entity)
        entity.toDomain()
      }
    }

  suspend fun approveStory(
    centerId: String,
    storyId: String,
    canManageContent: Boolean = true,
  ): Result<AcademyStory> =
    runCatching {
      if (!canManageContent) {
        throw ContentOperationException(ContentErrorCode.PERMISSION_DENIED)
      }
      val now = wallClockMs()
      database.withTransaction {
        val existing =
          commDao.getStoryById(storyId)
            ?: throw ContentOperationException(ContentErrorCode.NOT_FOUND)
        if (existing.centerId != centerId) {
          throw ContentOperationException(ContentErrorCode.CENTER_MISMATCH)
        }
        val updated =
          existing.copy(
            status = StoryPublishStatus.PUBLISHED,
            createdAtEpochMs = now, // Actual publish timestamp; 24h TTL starts here
            publishedDateIso = RegistrationDateCalculator.todayIso(),
            expiresAtEpochMs = now + STORY_TTL_24H_MS,
            archivedAtEpochMs = null,
            updatedAtEpochMs = now,
          )
        commDao.upsertStory(updated)
        updated.toDomain()
      }
    }

  fun observeStoryPublishingSettings(centerId: String): Flow<StoryPublishingSettings> =
    commDao.observeStoryPublishingSettings(centerId).map { entity ->
      entity?.toDomain() ?: StoryPublishingSettings(centerId = centerId)
    }

  suspend fun getStoryPublishingSettings(centerId: String): StoryPublishingSettings =
    commDao.getStoryPublishingSettings(centerId)?.toDomain()
      ?: StoryPublishingSettings(centerId = centerId)

  suspend fun updateStoryPublishingSettings(
    centerId: String,
    coachMode: StoryPublishMode,
    studentMode: StoryPublishMode,
    actorUserId: String,
    canManageContent: Boolean,
  ): Result<StoryPublishingSettings> =
    runCatching {
      if (!canManageContent) {
        throw ContentOperationException(ContentErrorCode.PERMISSION_DENIED)
      }
      val now = System.currentTimeMillis()
      val entity =
        StoryPublishingSettingsEntity(
          centerId = centerId,
          coachMode = coachMode,
          studentMode = studentMode,
          updatedByUserId = actorUserId,
          updatedAtEpochMs = now,
        )
      commDao.upsertStoryPublishingSettings(entity)
      entity.toDomain()
    }

  fun observeViewedStoryIds(centerId: String, viewerUserId: String): Flow<Set<String>> =
    commDao.observeViewedStoryIds(centerId, viewerUserId).map { it.toSet() }

  fun observeStoryViewCounts(centerId: String): Flow<Map<String, Int>> =
    commDao.observeStoryViewCounts(centerId).map { rows ->
      rows.associate { it.storyId to it.viewCount }
    }

  /**
   * Idempotently records a single unique view per (centerId, storyId, viewerUserId).
   * - Rejects blank IDs, missing stories, or cross-center access.
   * - Never counts a publisher viewing their own story.
   * - Never counts views for pending, archived, hidden, unpublished, or expired stories.
   * - Uses INSERT OR IGNORE so duplicate/concurrent calls never create duplicate rows or alter
   *   the original viewedAtEpochMs timestamp.
   */
  suspend fun markStoryViewed(
    centerId: String,
    storyId: String,
    viewerUserId: String,
  ): Result<Unit> =
    runCatching {
      if (centerId.isBlank() || storyId.isBlank() || viewerUserId.isBlank()) return@runCatching
      val story = commDao.getStoryById(storyId) ?: return@runCatching
      if (story.centerId != centerId) return@runCatching
      if (story.createdByUserId.isNotBlank() && story.createdByUserId == viewerUserId) {
        return@runCatching
      }
      val now = wallClockMs()
      if (!isStoryCurrentlyValid(story.toDomain(), nowEpochMs = now)) {
        return@runCatching
      }
      commDao.insertStoryViewIfAbsent(
        StoryViewEntity(
          centerId = centerId,
          storyId = storyId,
          viewerUserId = viewerUserId,
          viewedAtEpochMs = now,
        ),
      )
    }

  /**
   * Returns total unique view count for a story ONLY to its publisher or an admin with
   * content-management permission inside the same centerId.
   */
  suspend fun getStoryViewCount(
    centerId: String,
    storyId: String,
    requesterUserId: String,
    canManageContent: Boolean,
  ): Result<Int> =
    runCatching {
      val story =
        commDao.getStoryById(storyId)
          ?: throw ContentOperationException(ContentErrorCode.NOT_FOUND)
      if (story.centerId != centerId) {
        throw ContentOperationException(ContentErrorCode.CENTER_MISMATCH)
      }
      if (!canViewStoryInsights(story.toDomain(), requesterUserId, canManageContent)) {
        throw ContentOperationException(ContentErrorCode.PERMISSION_DENIED)
      }
      commDao.getStoryViewCount(centerId, storyId)
    }

  /**
   * Returns the deduplicated, reverse-chronological viewer list for a story ONLY to its publisher
   * or an admin with content-management permission inside the same centerId.
   * Resolves viewer profiles across all user sources (users, coaches, students, managers).
   * Safely handles deleted or missing user records without crashing.
   */
  suspend fun getStoryViewers(
    centerId: String,
    storyId: String,
    requesterUserId: String,
    canManageContent: Boolean,
  ): Result<List<StoryViewerInfo>> =
    runCatching {
      val story =
        commDao.getStoryById(storyId)
          ?: throw ContentOperationException(ContentErrorCode.NOT_FOUND)
      if (story.centerId != centerId) {
        throw ContentOperationException(ContentErrorCode.CENTER_MISMATCH)
      }
      val requesterUser =
        coreDao.getUser(centerId, requesterUserId)
          ?: coreDao.getUserByUsername(centerId, requesterUserId)
      val isAuthor =
        story.createdByUserId.isNotBlank() &&
          (story.createdByUserId == requesterUserId ||
            (requesterUser != null &&
              (requesterUser.userId == story.createdByUserId ||
                requesterUser.username == story.createdByUserId ||
                requesterUser.linkedEntityId == story.createdByUserId)))
      if (!canManageContent && !isAuthor && !canViewStoryInsights(story.toDomain(), requesterUserId, canManageContent)) {
        throw ContentOperationException(ContentErrorCode.PERMISSION_DENIED)
      }
      val rows = commDao.getStoryViews(centerId, storyId)
      rows.map { row ->
        resolveViewerInfo(centerId, row)
      }
    }

  private suspend fun resolveViewerInfo(centerId: String, row: StoryViewEntity): StoryViewerInfo {
    val rawId = row.viewerUserId

    // 1. First, search the users table by userId, username, or linkedEntityId
    val user =
      coreDao.getUser(centerId, rawId)
        ?: coreDao.getUserByUsername(centerId, rawId)
        ?: coreDao.getUserByLinkedEntityId(centerId, rawId)

    if (user != null) {
      when (user.role) {
        UserRole.STUDENT -> {
          val student =
            user.linkedEntityId?.takeIf { it.isNotBlank() }?.let { coreDao.getStudent(centerId, it) }
              ?: coreDao.getStudentByUserIdOrNationalId(centerId, user.userId)
              ?: user.username?.takeIf { it.isNotBlank() }?.let { coreDao.getStudentByUserIdOrNationalId(centerId, it) }
          val resolvedNameAr =
            student?.nameAr?.takeIf { it.isNotBlank() }
              ?: user.displayNameAr?.takeIf { it.isNotBlank() }
              ?: user.username?.takeIf { it.isNotBlank() }
              ?: rawId
          val resolvedNameTr =
            student?.nameTr?.takeIf { it.isNotBlank() }
              ?: user.displayNameTr?.takeIf { it.isNotBlank() }
              ?: resolvedNameAr
          return StoryViewerInfo(
            viewerUserId = rawId,
            displayName = BilingualText(resolvedNameAr, resolvedNameTr),
            role = UserRole.STUDENT,
            photoUri = student?.photoUri,
            viewedAtEpochMs = row.viewedAtEpochMs,
            isDeletedUser = false,
          )
        }
        UserRole.COACH -> {
          val coach =
            user.linkedEntityId?.takeIf { it.isNotBlank() }?.let { coreDao.getCoach(centerId, it) }
              ?: coreDao.getCoachByUserId(centerId, user.userId)
          val resolvedNameAr =
            coach?.nameAr?.takeIf { it.isNotBlank() }
              ?: user.displayNameAr?.takeIf { it.isNotBlank() }
              ?: user.username?.takeIf { it.isNotBlank() }
              ?: rawId
          val resolvedNameTr =
            coach?.nameTr?.takeIf { it.isNotBlank() }
              ?: user.displayNameTr?.takeIf { it.isNotBlank() }
              ?: resolvedNameAr
          return StoryViewerInfo(
            viewerUserId = rawId,
            displayName = BilingualText(resolvedNameAr, resolvedNameTr),
            role = UserRole.COACH,
            photoUri = coach?.photoUri,
            viewedAtEpochMs = row.viewedAtEpochMs,
            isDeletedUser = false,
          )
        }
        UserRole.MANAGER -> {
          val manager =
            user.linkedEntityId?.takeIf { it.isNotBlank() }?.let { coreDao.getManagerByIdOrUserId(centerId, it) }
              ?: coreDao.getManagerByIdOrUserId(centerId, user.userId)
              ?: coreDao.getFirstManager(centerId)
          val rawNameAr =
            manager?.nameAr?.takeIf { it.isNotBlank() }
              ?: user.displayNameAr?.takeIf { it.isNotBlank() }
              ?: user.username?.takeIf { it.isNotBlank() }
          val resolvedNameAr =
            if (rawNameAr.isNullOrBlank() || rawNameAr.equals("manager", ignoreCase = true) || rawNameAr.equals("admin", ignoreCase = true)) {
              "مدير الأكاديمية"
            } else {
              rawNameAr
            }
          val rawNameTr =
            manager?.nameTr?.takeIf { it.isNotBlank() }
              ?: user.displayNameTr?.takeIf { it.isNotBlank() }
          val resolvedNameTr =
            if (rawNameTr.isNullOrBlank() || rawNameTr.equals("manager", ignoreCase = true) || rawNameTr.equals("admin", ignoreCase = true)) {
              "Akademi Yöneticisi"
            } else {
              rawNameTr
            }
          return StoryViewerInfo(
            viewerUserId = rawId,
            displayName = BilingualText(resolvedNameAr, resolvedNameTr),
            role = UserRole.MANAGER,
            photoUri = null,
            viewedAtEpochMs = row.viewedAtEpochMs,
            isDeletedUser = false,
          )
        }
      }
    }

    // 2. Direct lookup in students table (by studentId, nationalId, or userId)
    val directStudent =
      coreDao.getStudent(centerId, rawId)
        ?: coreDao.getStudentByUserIdOrNationalId(centerId, rawId)
    if (directStudent != null) {
      val nameAr = directStudent.nameAr.ifBlank { rawId }
      val nameTr = directStudent.nameTr.ifBlank { nameAr }
      return StoryViewerInfo(
        viewerUserId = rawId,
        displayName = BilingualText(nameAr, nameTr),
        role = UserRole.STUDENT,
        photoUri = directStudent.photoUri,
        viewedAtEpochMs = row.viewedAtEpochMs,
        isDeletedUser = false,
      )
    }

    // 3. Direct lookup in coaches table (by coachId or userId)
    val directCoach =
      coreDao.getCoach(centerId, rawId)
        ?: coreDao.getCoachByUserId(centerId, rawId)
    if (directCoach != null) {
      val nameAr = directCoach.nameAr.ifBlank { rawId }
      val nameTr = directCoach.nameTr.ifBlank { nameAr }
      return StoryViewerInfo(
        viewerUserId = rawId,
        displayName = BilingualText(nameAr, nameTr),
        role = UserRole.COACH,
        photoUri = directCoach.photoUri,
        viewedAtEpochMs = row.viewedAtEpochMs,
        isDeletedUser = false,
      )
    }

    // 4. Direct lookup in managers table (by managerId or userId)
    val directManager = coreDao.getManagerByIdOrUserId(centerId, rawId)
    if (directManager != null) {
      val nameAr = directManager.nameAr.ifBlank { "مدير الأكاديمية" }
      val nameTr = directManager.nameTr.ifBlank { "Akademi Yöneticisi" }
      return StoryViewerInfo(
        viewerUserId = rawId,
        displayName = BilingualText(nameAr, nameTr),
        role = UserRole.MANAGER,
        photoUri = null,
        viewedAtEpochMs = row.viewedAtEpochMs,
        isDeletedUser = false,
      )
    }

    // 5. Role string fallbacks (e.g. "manager", "coach", "student")
    if (rawId.equals("manager", ignoreCase = true) || rawId.equals("admin", ignoreCase = true) || rawId.startsWith("usr_mgr", ignoreCase = true)) {
      val mgrUser = coreDao.getFirstUserByRole(centerId, UserRole.MANAGER.name)
      val mgr = coreDao.getFirstManager(centerId)
      val nameAr =
        mgr?.nameAr?.takeIf { it.isNotBlank() }
          ?: mgrUser?.displayNameAr?.takeIf { it.isNotBlank() && !it.equals("manager", ignoreCase = true) }
          ?: "مدير الأكاديمية"
      val nameTr =
        mgr?.nameTr?.takeIf { it.isNotBlank() }
          ?: mgrUser?.displayNameTr?.takeIf { it.isNotBlank() && !it.equals("manager", ignoreCase = true) }
          ?: "Akademi Yöneticisi"
      return StoryViewerInfo(
        viewerUserId = rawId,
        displayName = BilingualText(nameAr, nameTr),
        role = UserRole.MANAGER,
        photoUri = null,
        viewedAtEpochMs = row.viewedAtEpochMs,
        isDeletedUser = false,
      )
    }
    if (rawId.equals("coach", ignoreCase = true) || rawId.startsWith("usr_cch", ignoreCase = true)) {
      val coachUser = coreDao.getFirstUserByRole(centerId, UserRole.COACH.name)
      val firstCoach = coreDao.getCoaches(centerId).firstOrNull()
      val nameAr =
        firstCoach?.nameAr?.takeIf { it.isNotBlank() }
          ?: coachUser?.displayNameAr?.takeIf { it.isNotBlank() && !it.equals("coach", ignoreCase = true) }
          ?: "مدرب"
      val nameTr =
        firstCoach?.nameTr?.takeIf { it.isNotBlank() }
          ?: coachUser?.displayNameTr?.takeIf { it.isNotBlank() && !it.equals("coach", ignoreCase = true) }
          ?: "Antrenör"
      return StoryViewerInfo(
        viewerUserId = rawId,
        displayName = BilingualText(nameAr, nameTr),
        role = UserRole.COACH,
        photoUri = firstCoach?.photoUri,
        viewedAtEpochMs = row.viewedAtEpochMs,
        isDeletedUser = false,
      )
    }
    if (rawId.equals("student", ignoreCase = true) || rawId.startsWith("usr_stu", ignoreCase = true)) {
      val stuUser = coreDao.getFirstUserByRole(centerId, UserRole.STUDENT.name)
      val firstStudent = coreDao.getActiveStudents(centerId).firstOrNull()
      val nameAr =
        firstStudent?.nameAr?.takeIf { it.isNotBlank() }
          ?: stuUser?.displayNameAr?.takeIf { it.isNotBlank() && !it.equals("student", ignoreCase = true) }
          ?: "طالب"
      val nameTr =
        firstStudent?.nameTr?.takeIf { it.isNotBlank() }
          ?: stuUser?.displayNameTr?.takeIf { it.isNotBlank() && !it.equals("student", ignoreCase = true) }
          ?: "Öğrenci"
      return StoryViewerInfo(
        viewerUserId = rawId,
        displayName = BilingualText(nameAr, nameTr),
        role = UserRole.STUDENT,
        photoUri = firstStudent?.photoUri,
        viewedAtEpochMs = row.viewedAtEpochMs,
        isDeletedUser = false,
      )
    }

    // 6. User record is truly deleted or not in center data sources
    return StoryViewerInfo(
      viewerUserId = rawId,
      displayName = BilingualText("مستخدم محذوف", "Silinmiş Kullanıcı"),
      role = null,
      photoUri = null,
      viewedAtEpochMs = row.viewedAtEpochMs,
      isDeletedUser = true,
    )
  }

  suspend fun archiveStory(
    centerId: String,
    storyId: String,
    canManageContent: Boolean = true,
  ): Result<AcademyStory> =
    runCatching {
      if (!canManageContent) {
        throw ContentOperationException(ContentErrorCode.PERMISSION_DENIED)
      }
      val now = System.currentTimeMillis()
      database.withTransaction {
        val existing =
          commDao.getStoryById(storyId)
            ?: throw ContentOperationException(ContentErrorCode.NOT_FOUND)
        if (existing.centerId != centerId) {
          throw ContentOperationException(ContentErrorCode.CENTER_MISMATCH)
        }
        val updated =
          existing.copy(
            status = StoryPublishStatus.ARCHIVED,
            archivedAtEpochMs = now,
            updatedAtEpochMs = now,
          )
        commDao.upsertStory(updated)
        updated.toDomain()
      }
    }

  suspend fun restoreStory(
    centerId: String,
    storyId: String,
    newExpiresAtDateIso: String? = null,
    referenceDateIso: String = RegistrationDateCalculator.todayIso(),
    canManageContent: Boolean = true,
  ): Result<AcademyStory> =
    runCatching {
      if (!canManageContent) {
        throw ContentOperationException(ContentErrorCode.PERMISSION_DENIED)
      }
      val now = System.currentTimeMillis()
      database.withTransaction {
        val existing =
          commDao.getStoryById(storyId)
            ?: throw ContentOperationException(ContentErrorCode.NOT_FOUND)
        if (existing.centerId != centerId) {
          throw ContentOperationException(ContentErrorCode.CENTER_MISMATCH)
        }
        val resolvedExpiry =
          when {
            newExpiresAtDateIso != null -> {
              val trimmed = newExpiresAtDateIso.trim()
              if (trimmed.isNotBlank()) {
                if (RegistrationDateCalculator.parseIsoCalendar(trimmed) == null) {
                  throw ContentOperationException(ContentErrorCode.INVALID_DATE_FORMAT)
                }
                val baselineStart = existing.publishedDateIso.trim()
                if (baselineStart.isNotBlank() && trimmed < baselineStart) {
                  throw ContentOperationException(ContentErrorCode.INVALID_DATE_RANGE)
                }
              }
              trimmed
            }
            existing.expiresAtDateIso.isNotBlank() && existing.expiresAtDateIso < referenceDateIso ->
              ""
            else -> existing.expiresAtDateIso
          }
        val updated =
          existing.copy(
            status = StoryPublishStatus.ACTIVE,
            expiresAtDateIso = resolvedExpiry,
            archivedAtEpochMs = null,
            updatedAtEpochMs = now,
          )
        commDao.upsertStory(updated)
        updated.toDomain()
      }
    }

  suspend fun deleteStory(
    centerId: String,
    storyId: String,
    canManageContent: Boolean = true,
    requesterUserId: String = "",
  ): Result<Unit> =
    runCatching {
      database.withTransaction {
        val existing =
          commDao.getStoryById(storyId)
            ?: throw ContentOperationException(ContentErrorCode.NOT_FOUND)
        if (existing.centerId != centerId) {
          throw ContentOperationException(ContentErrorCode.CENTER_MISMATCH)
        }
        if (canManageContent) {
          commDao.deleteStoryById(centerId, storyId)
        } else {
          val actorId = requesterUserId.trim()
          if (actorId.isBlank() || existing.createdByUserId != actorId) {
            throw ContentOperationException(ContentErrorCode.PERMISSION_DENIED)
          }
          val deletedRows = commDao.deleteOwnedStoryById(centerId, storyId, actorId)
          if (deletedRows <= 0) {
            throw ContentOperationException(ContentErrorCode.PERMISSION_DENIED)
          }
        }
      }
    }

  suspend fun saveAchievement(
    request: SaveAchievementRequest,
    canManageContent: Boolean = true,
  ): Result<Achievement> =
    runCatching {
      if (!canManageContent) {
        throw ContentOperationException(ContentErrorCode.PERMISSION_DENIED)
      }
      val rawTitleAr = request.titleAr.trim()
      val rawTitleTr = request.titleTr.trim()
      if (rawTitleAr.isEmpty() && rawTitleTr.isEmpty()) {
        throw ContentOperationException(ContentErrorCode.EMPTY_TITLE)
      }
      val rawDescAr = request.descriptionAr.trim()
      val rawDescTr = request.descriptionTr.trim()
      if (rawDescAr.isEmpty() && rawDescTr.isEmpty()) {
        throw ContentOperationException(ContentErrorCode.EMPTY_BODY)
      }
      val pubIso = request.publishedDateIso.trim().ifBlank { RegistrationDateCalculator.todayIso() }
      if (RegistrationDateCalculator.parseIsoCalendar(pubIso) == null) {
        throw ContentOperationException(ContentErrorCode.INVALID_DATE_FORMAT)
      }

      val requestedImage = request.imageUri?.trim()?.takeIf { it.isNotBlank() }
      if (
        requestedImage != null &&
          requestedImage.replace('\\', '/').startsWith("achievements/") &&
          !AchievementImageStorage.isManagedRelativePathForCenter(requestedImage, request.centerId)
      ) {
        throw ContentOperationException(ContentErrorCode.CENTER_MISMATCH)
      }

      var previousImageToMaybeDelete: String? = null
      val now = System.currentTimeMillis()
      database.withTransaction {
        val existingId = request.existingAchievementId?.takeIf { it.isNotBlank() }
        val existing =
          if (existingId != null) {
            commDao.getAchievementById(existingId)
              ?: throw ContentOperationException(ContentErrorCode.NOT_FOUND)
          } else {
            null
          }
        if (existing != null && existing.centerId != request.centerId) {
          throw ContentOperationException(ContentErrorCode.CENTER_MISMATCH)
        }

        val targetStudentId = request.studentId?.trim()?.takeIf { it.isNotBlank() }
        val linkedStudent =
          if (targetStudentId != null) {
            coreDao.getStudent(request.centerId, targetStudentId)
              ?: throw ContentOperationException(ContentErrorCode.STUDENT_NOT_FOUND)
          } else {
            null
          }

        val resolvedTitleAr = rawTitleAr.ifBlank { rawTitleTr }
        val resolvedTitleTr = rawTitleTr.ifBlank { resolvedTitleAr }
        val resolvedDescAr = rawDescAr.ifBlank { rawDescTr }
        val resolvedDescTr = rawDescTr.ifBlank { resolvedDescAr }
        val resolvedRecipientAr =
          request.recipientAr.trim().ifBlank {
            request.recipientTr.trim().ifBlank {
              linkedStudent?.nameAr ?: "فريق الأكاديمية"
            }
          }
        val resolvedRecipientTr =
          request.recipientTr.trim().ifBlank {
            request.recipientAr.trim().ifBlank {
              linkedStudent?.nameTr ?: "Akademi Takımı"
            }
          }

        val resolvedImageUri =
          when {
            requestedImage != null -> requestedImage
            request.clearImage -> null
            else -> existing?.imageUri
          }
        if (
          existing?.imageUri != null &&
            existing.imageUri != resolvedImageUri &&
            AchievementImageStorage.isManagedRelativePathForCenter(existing.imageUri, request.centerId)
        ) {
          previousImageToMaybeDelete = existing.imageUri
        }

        val finalStatus = existing?.publishStatus ?: request.publishStatus
        val entity =
          AchievementEntity(
            id = existing?.id ?: generateOpaqueId("ach"),
            centerId = request.centerId,
            studentId = targetStudentId,
            titleAr = resolvedTitleAr,
            titleTr = resolvedTitleTr,
            recipientAr = resolvedRecipientAr,
            recipientTr = resolvedRecipientTr,
            descriptionAr = resolvedDescAr,
            descriptionTr = resolvedDescTr,
            dateLabelAr = pubIso,
            dateLabelTr = pubIso,
            discipline = request.discipline,
            isStudentEarned = targetStudentId != null || request.isStudentEarned,
            publishStatus = finalStatus,
            publishedDateIso = pubIso,
            imageUri = resolvedImageUri,
            createdByUserId =
              existing?.createdByUserId?.takeIf { it.isNotBlank() } ?: request.actorUserId,
            createdAtEpochMs = existing?.createdAtEpochMs?.takeIf { it > 0L } ?: now,
            updatedAtEpochMs = now,
            archivedAtEpochMs =
              if (finalStatus == AchievementPublishStatus.PUBLISHED) null
              else existing?.archivedAtEpochMs ?: now,
          )
        commDao.upsertAchievement(entity)
        entity.toDomain()
      }.also { savedAchievement ->
        // Delete replaced/removed internal image ONLY after DB transaction succeeds and nothing references it.
        val oldPath = previousImageToMaybeDelete
        val filesRoot = appFilesDir
        if (oldPath != null && filesRoot != null && oldPath != savedAchievement.imageUri) {
          runCatching {
            val refs =
              commDao.countAchievementsUsingImage(oldPath) +
                commDao.countStoriesUsingImage(oldPath)
            AchievementImageStorage.deleteIfUnreferenced(
              filesDir = filesRoot,
              centerId = savedAchievement.centerId,
              relativePath = oldPath,
              referenceCount = refs,
            )
          }
        }
        // Auto-create a 24-hour linked story for newly created published achievements.
        // Runs independently in runCatching so a story failure NEVER breaks achievement saving.
        val isNewAchievement = request.existingAchievementId.isNullOrBlank()
        if (isNewAchievement && savedAchievement.publishStatus == AchievementPublishStatus.PUBLISHED) {
          runCatching {
            val existingStory =
              commDao.getStoryByAchievementId(savedAchievement.centerId, savedAchievement.id)
            if (existingStory == null) {
              val storyNow = wallClockMs()
              commDao.upsertStory(
                AcademyStoryEntity(
                  id = generateOpaqueId("str"),
                  centerId = savedAchievement.centerId,
                  titleAr = savedAchievement.title.ar,
                  titleTr = savedAchievement.title.tr,
                  subtitleAr = savedAchievement.recipient.ar,
                  subtitleTr = savedAchievement.recipient.tr,
                  bodyAr = savedAchievement.description.ar,
                  bodyTr = savedAchievement.description.tr,
                  tagAr = "إنجاز جديد",
                  tagTr = "Yeni Başarı",
                  dateLabelAr = savedAchievement.publishedDateIso,
                  dateLabelTr = savedAchievement.publishedDateIso,
                  useGymHeroImage = savedAchievement.imageUri.isNullOrBlank(),
                  imageUri = savedAchievement.imageUri,
                  status = StoryPublishStatus.PUBLISHED,
                  publishedDateIso = savedAchievement.publishedDateIso,
                  expiresAtDateIso = "",
                  expiresAtEpochMs = storyNow + STORY_TTL_24H_MS,
                  achievementId = savedAchievement.id,
                  authorRole = UserRole.MANAGER.name,
                  authorDisplayName = savedAchievement.recipient.ar,
                  createdByUserId = savedAchievement.createdByUserId,
                  createdAtEpochMs = storyNow,
                  updatedAtEpochMs = storyNow,
                  archivedAtEpochMs = null,
                ),
              )
            }
          }
        }
      }
    }

  suspend fun setAchievementPublishStatus(
    centerId: String,
    achievementId: String,
    newStatus: AchievementPublishStatus,
    canManageContent: Boolean = true,
  ): Result<Achievement> =
    runCatching {
      if (!canManageContent) {
        throw ContentOperationException(ContentErrorCode.PERMISSION_DENIED)
      }
      val now = System.currentTimeMillis()
      database.withTransaction {
        val existing =
          commDao.getAchievementById(achievementId)
            ?: throw ContentOperationException(ContentErrorCode.NOT_FOUND)
        if (existing.centerId != centerId) {
          throw ContentOperationException(ContentErrorCode.CENTER_MISMATCH)
        }
        val updated =
          existing.copy(
            publishStatus = newStatus,
            archivedAtEpochMs =
              if (newStatus == AchievementPublishStatus.PUBLISHED) null
              else existing.archivedAtEpochMs ?: now,
            updatedAtEpochMs = now,
          )
        commDao.upsertAchievement(updated)
        updated.toDomain()
      }
    }

  suspend fun deleteAchievement(
    centerId: String,
    achievementId: String,
    canManageContent: Boolean = true,
  ): Result<Unit> =
    runCatching {
      if (!canManageContent) {
        throw ContentOperationException(ContentErrorCode.PERMISSION_DENIED)
      }
      var imageToMaybeDelete: String? = null
      database.withTransaction {
        val existing =
          commDao.getAchievementById(achievementId)
            ?: throw ContentOperationException(ContentErrorCode.NOT_FOUND)
        if (existing.centerId != centerId) {
          throw ContentOperationException(ContentErrorCode.CENTER_MISMATCH)
        }
        imageToMaybeDelete = existing.imageUri
        commDao.deleteAchievementById(centerId, achievementId)
      }
      val filesRoot = appFilesDir
      val oldPath = imageToMaybeDelete
      if (filesRoot != null && !oldPath.isNullOrBlank()) {
        runCatching {
          val refs =
            commDao.countAchievementsUsingImage(oldPath) +
              commDao.countStoriesUsingImage(oldPath)
          AchievementImageStorage.deleteIfUnreferenced(
            filesDir = filesRoot,
            centerId = centerId,
            relativePath = oldPath,
            referenceCount = refs,
          )
        }
      }
    }
}
