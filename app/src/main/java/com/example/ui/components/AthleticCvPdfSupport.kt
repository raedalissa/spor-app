package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import com.example.data.local.ProfileDocumentStorage
import com.example.model.ProfileErrorCode
import com.example.model.ProfileOperationException
import com.example.model.UserRole
import java.io.File
import java.net.URI
import java.util.concurrent.ConcurrentHashMap

enum class PdfImageOwnerType {
  STUDENT,
  COACH,
  ACADEMY_LOGO,
}

/**
 * Explicit ownership binding for any image loaded or drawn inside an Athletic CV PDF.
 */
data class PdfImageOwner(
  val centerId: String,
  val ownerType: PdfImageOwnerType,
  val ownerId: String,
  val usernameHint: String? = null,
)

/**
 * Wrapper proving an in-memory Bitmap explicitly belongs to a specific center and entity.
 * Renderers MUST NEVER call recycle() on a caller-provided OwnedPdfBitmap.
 */
data class OwnedPdfBitmap(
  val bitmap: Bitmap,
  val centerId: String,
  val ownerType: PdfImageOwnerType,
  val ownerId: String,
  val sourceLabel: String = "owned_memory_bitmap",
) {
  fun belongsTo(owner: PdfImageOwner): Boolean =
    centerId.isNotBlank() &&
      centerId == owner.centerId &&
      ownerType == owner.ownerType &&
      ownerId == owner.ownerId &&
      !bitmap.isRecycled
}

enum class PdfAvatarSource {
  APPROVED_PATH,
  ALTERNATE_CENTER_PATH,
  OWNED_MEMORY_BITMAP,
  INITIALS_FALLBACK,
  DISABLED_BY_OPTION,
}

data class PdfAvatarDiagnostic(
  val source: PdfAvatarSource,
  val reason: String,
  val attemptedSteps: List<String>,
)

/**
 * Result of resolving an image through the strict fallback chain.
 * [shouldRecycle] is true ONLY when the bitmap was freshly decoded from disk by this resolver.
 */
data class PdfAvatarResolution(
  val bitmap: Bitmap?,
  val shouldRecycle: Boolean,
  val diagnostic: PdfAvatarDiagnostic,
)

/**
 * Runtime session & ownership context verified directly inside PDF generation/export/print paths.
 */
data class PdfExportAccessContext(
  val isLoggedIn: Boolean,
  val actorRole: UserRole,
  val actorCenterId: String,
  val actorLinkedEntityId: String? = null,
  val allowCoachViewFinance: Boolean = false,
)

/**
 * Structured two-column field displayed inside the Athletic CV quick info grid.
 * Blank values are omitted automatically during layout.
 */
data class CvInfoField(
  val label: String,
  val value: String,
)

data class CvTableColumn(
  val title: String,
  val weight: Float,
)

data class CvTableRow(
  val cells: List<String>,
)

/**
 * Multi-column table block with repeating headers when split across PDF pages.
 */
data class CvTableBlock(
  val sectionTitle: String,
  val columns: List<CvTableColumn>,
  val rows: List<CvTableRow>,
  val emptyMessage: String = "-",
)

data class CvFinancialSummaryBlock(
  val sectionTitle: String,
  val metrics: List<CvKpiItem>,
  val rows: List<CvTableRow> = emptyList(),
  val columns: List<CvTableColumn> = emptyList(),
)

/**
 * Tracks active/open generated PDF files so center-scoped pruning never deletes a file in use.
 * Stores canonical paths only; never touches user documents in coach_documents/.
 */
object ActivePdfRegistry {
  private val activePaths = ConcurrentHashMap.newKeySet<String>()

  fun markActive(file: File?) {
    val path = file?.let { runCatching { it.canonicalFile.path }.getOrNull() } ?: return
    activePaths.add(path)
  }

  fun release(file: File?) {
    val path = file?.let { runCatching { it.canonicalFile.path }.getOrNull() } ?: return
    activePaths.remove(path)
  }

  fun isActive(file: File): Boolean {
    val path = runCatching { file.canonicalFile.path }.getOrNull() ?: return false
    return path in activePaths
  }

  fun snapshot(): Set<String> = activePaths.toSet()

  fun clearForTest() {
    activePaths.clear()
  }
}

object AthleticCvPdfSupport {
  private const val TAG = "AthleticCvPdf"
  private val imageExtensions = listOf("jpg", "jpeg", "png", "webp")

  /**
   * Validates session, center isolation, and entity/financial authorization directly inside
   * PDF generation/export/print paths — even when invoked outside the UI.
   */
  fun validatePdfExportAccess(
    context: PdfExportAccessContext,
    targetCenterId: String,
    targetOwnerType: PdfImageOwnerType,
    targetOwnerId: String,
    isFinancialReport: Boolean = false,
  ): Result<Unit> {
    if (!context.isLoggedIn || context.actorCenterId.isBlank() || targetCenterId.isBlank()) {
      return Result.failure(ProfileOperationException(ProfileErrorCode.PERMISSION_DENIED))
    }
    if (context.actorCenterId != targetCenterId) {
      return Result.failure(ProfileOperationException(ProfileErrorCode.CROSS_CENTER_DENIED))
    }
    when (context.actorRole) {
      UserRole.MANAGER -> Unit
      UserRole.COACH -> {
        if (targetOwnerType == PdfImageOwnerType.COACH &&
          !context.actorLinkedEntityId.isNullOrBlank() &&
          context.actorLinkedEntityId != targetOwnerId
        ) {
          return Result.failure(ProfileOperationException(ProfileErrorCode.PERMISSION_DENIED))
        }
        if (isFinancialReport && !context.allowCoachViewFinance) {
          return Result.failure(ProfileOperationException(ProfileErrorCode.PERMISSION_DENIED))
        }
      }
      UserRole.STUDENT -> {
        if (targetOwnerType != PdfImageOwnerType.STUDENT ||
          context.actorLinkedEntityId.isNullOrBlank() ||
          context.actorLinkedEntityId != targetOwnerId
        ) {
          return Result.failure(ProfileOperationException(ProfileErrorCode.PERMISSION_DENIED))
        }
      }
    }
    return Result.success(Unit)
  }

  /**
   * Extracts a normalized local file path from internal file URIs — explicitly supporting
   * Java's single-slash `file:/data/...` output produced by `File.toURI().toString()`,
   * standard `file:///data/...`, and managed relative paths under filesDir.
   * Rejects `content://`, `http(s)://`, `..`, and unowned absolute paths.
   */
  internal fun normalizeCandidateToFile(
    filesDir: File,
    rawPathOrUri: String,
  ): Pair<File?, String?> {
    val clean = rawPathOrUri.trim()
    if (clean.isEmpty()) return null to "empty_uri"
    if (clean.contains("..")) return null to "path_traversal_rejected"
    val lower = clean.lowercase()
    if (lower.startsWith("content://") || lower.startsWith("http://") || lower.startsWith("https://")) {
      return null to "unsupported_scheme_rejected"
    }

    val rawPath =
      when {
        lower.startsWith("file://") -> {
          val parsedPath = runCatching { URI(clean).path }.getOrNull()
          parsedPath ?: clean.removePrefix("file://")
        }
        lower.startsWith("file:/") -> {
          val parsedPath = runCatching { URI(clean).path }.getOrNull()
          parsedPath ?: clean.removePrefix("file:")
        }
        clean.startsWith("/") -> clean
        else -> {
          // Relative managed path inside filesDir (e.g. student_photos/<center>/<id>.jpg)
          return runCatching {
            val filesRoot = filesDir.canonicalFile
            val candidate = File(filesRoot, clean.replace('\\', '/')).canonicalFile
            val rootPrefix = filesRoot.path.trimEnd(File.separatorChar) + File.separatorChar
            if (!candidate.path.startsWith(rootPrefix)) null to "outside_files_dir"
            else candidate to null
          }.getOrElse { null to "invalid_relative_path" }
        }
      }

    if (rawPath.contains("..")) return null to "path_traversal_rejected"
    return runCatching {
      val filesRoot = filesDir.canonicalFile
      val candidate = File(rawPath).canonicalFile
      val rootPrefix = filesRoot.path.trimEnd(File.separatorChar) + File.separatorChar
      if (!candidate.path.startsWith(rootPrefix)) null to "external_absolute_path_rejected"
      else candidate to null
    }.getOrElse { null to "invalid_path" }
  }

  private fun expectedDirForOwner(ownerType: PdfImageOwnerType): String =
    when (ownerType) {
      PdfImageOwnerType.STUDENT -> "student_photos"
      PdfImageOwnerType.COACH -> "coach_photos"
      PdfImageOwnerType.ACADEMY_LOGO -> "academy_logos"
    }

  private fun allowedStemsForOwner(owner: PdfImageOwner): Set<String> {
    if (owner.ownerType == PdfImageOwnerType.ACADEMY_LOGO) return setOf("logo")
    val stems = mutableSetOf<String>()
    val safeId = ProfileDocumentStorage.sanitizeSegment(owner.ownerId, "")
    if (safeId.isNotEmpty()) stems.add(safeId.lowercase())
    // Legacy coach photos created before ID assignment were persisted using sanitized username.
    if (owner.ownerType == PdfImageOwnerType.COACH && !owner.usernameHint.isNullOrBlank()) {
      val safeUser = ProfileDocumentStorage.sanitizeSegment(owner.usernameHint, "")
      if (safeUser.isNotEmpty()) stems.add(safeUser.lowercase())
    }
    return stems
  }

  private fun matchesOwnerPath(
    filesDir: File,
    candidate: File,
    owner: PdfImageOwner,
  ): Pair<Boolean, String?> {
    if (owner.centerId.isBlank() || owner.ownerId.isBlank()) {
      return false to "missing_owner_identity"
    }
    val filesRoot = runCatching { filesDir.canonicalFile }.getOrNull() ?: return false to "bad_files_dir"
    val rootPrefix = filesRoot.path.trimEnd(File.separatorChar) + File.separatorChar
    val canonical = runCatching { candidate.canonicalFile }.getOrNull() ?: return false to "bad_candidate"
    if (!canonical.path.startsWith(rootPrefix)) {
      return false to "outside_files_dir"
    }
    val safeCenter = ProfileDocumentStorage.sanitizeSegment(owner.centerId, "")
    if (safeCenter.isEmpty()) return false to "invalid_center_id"

    val expectedDir = expectedDirForOwner(owner.ownerType)
    val expectedCenterDir = "${expectedDir}/${safeCenter}/"
    val relative = canonical.path.removePrefix(rootPrefix).replace('\\', '/')
    if (!relative.startsWith(expectedCenterDir)) {
      return false to "wrong_center_or_directory"
    }

    val fileName = relative.removePrefix(expectedCenterDir)
    if (fileName.contains('/')) return false to "nested_path_rejected"
    val ext = fileName.substringAfterLast('.', "").lowercase()
    if (ext !in imageExtensions) return false to "unsupported_extension"
    val stem = fileName.substringBeforeLast('.', "").lowercase()
    val allowedStems = allowedStemsForOwner(owner)
    val stemMatches = allowedStems.any { allowed -> stem == allowed || stem.startsWith("${allowed}_") }
    if (!stemMatches) return false to "owner_mismatch"
    if (!canonical.exists() || !canonical.isFile || canonical.length() <= 0L) {
      return false to "file_missing_or_empty"
    }
    return true to null
  }

  private fun calculateInSampleSize(srcWidth: Int, srcHeight: Int, reqSize: Int): Int {
    var inSampleSize = 1
    if (srcWidth > reqSize || srcHeight > reqSize) {
      val halfW = srcWidth / 2
      val halfH = srcHeight / 2
      while (halfW / inSampleSize >= reqSize && halfH / inSampleSize >= reqSize) {
        inSampleSize *= 2
      }
    }
    return inSampleSize.coerceAtLeast(1)
  }

  private fun decodeDownsampledFile(file: File, maxDimPx: Int): Bitmap? = runCatching {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.absolutePath, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null

    val safeMax = maxDimPx.coerceIn(64, 512)
    val opts =
      BitmapFactory.Options().apply {
        inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, safeMax)
        inPreferredConfig = Bitmap.Config.ARGB_8888
      }
    val decoded = BitmapFactory.decodeFile(file.absolutePath, opts) ?: return@runCatching null
    val largest = maxOf(decoded.width, decoded.height)
    if (largest > safeMax) {
      val scale = safeMax.toFloat() / largest.toFloat()
      val dstW = (decoded.width * scale).toInt().coerceAtLeast(1)
      val dstH = (decoded.height * scale).toInt().coerceAtLeast(1)
      val scaled = Bitmap.createScaledBitmap(decoded, dstW, dstH, true)
      if (scaled !== decoded) decoded.recycle()
      scaled
    } else {
      decoded
    }
  }.getOrNull()

  /**
   * Strict ownership-verified image resolution chain:
   * 1. Approved center+owner path (supports `file:/`, `file:///`, and managed relative path)
   * 2. Alternate allowed filename within the SAME center & owner directory
   * 3. Explicitly owned in-memory [OwnedPdfBitmap] (NEVER recycled by PDF renderer)
   * 4. Initials monogram fallback with structured diagnostic reason
   */
  fun resolveVerifiedBitmap(
    filesDir: File,
    owner: PdfImageOwner,
    approvedPathOrUri: String?,
    ownedMemoryBitmap: OwnedPdfBitmap? = null,
    maxDimPx: Int = 320,
    enabled: Boolean = true,
  ): PdfAvatarResolution {
    if (!enabled) {
      return PdfAvatarResolution(
        bitmap = null,
        shouldRecycle = false,
        diagnostic = PdfAvatarDiagnostic(PdfAvatarSource.DISABLED_BY_OPTION, "disabled_by_option", emptyList()),
      )
    }

    val steps = mutableListOf<String>()

    // Step 1: Approved path/URI
    if (!approvedPathOrUri.isNullOrBlank()) {
      val (candidate, normErr) = normalizeCandidateToFile(filesDir, approvedPathOrUri)
      if (candidate == null) {
        steps.add("approved_rejected:$normErr")
      } else {
        val (valid, ownErr) = matchesOwnerPath(filesDir, candidate, owner)
        if (!valid) {
          steps.add("approved_rejected:$ownErr")
        } else {
          val bmp = decodeDownsampledFile(candidate, maxDimPx)
          if (bmp != null) {
            steps.add("approved_loaded:${candidate.name}")
            return PdfAvatarResolution(
              bitmap = bmp,
              shouldRecycle = true,
              diagnostic = PdfAvatarDiagnostic(PdfAvatarSource.APPROVED_PATH, "ok", steps),
            )
          }
          steps.add("approved_decode_failed:${candidate.name}")
        }
      }
    } else {
      steps.add("approved_empty")
    }

    // Step 2: Alternate allowed file inside the exact same center & owner directory
    val safeCenter = ProfileDocumentStorage.sanitizeSegment(owner.centerId, "")
    val stems = allowedStemsForOwner(owner)
    if (safeCenter.isNotEmpty() && stems.isNotEmpty()) {
      val dir = File(File(filesDir, expectedDirForOwner(owner.ownerType)), safeCenter)
      if (dir.exists() && dir.isDirectory) {
        for (stem in stems) {
          for (ext in imageExtensions) {
            val alt = File(dir, "$stem.$ext")
            if (alt.exists() && alt.isFile) {
              val (valid, ownErr) = matchesOwnerPath(filesDir, alt, owner)
              if (valid) {
                val bmp = decodeDownsampledFile(alt, maxDimPx)
                if (bmp != null) {
                  steps.add("alternate_loaded:${alt.name}")
                  return PdfAvatarResolution(
                    bitmap = bmp,
                    shouldRecycle = true,
                    diagnostic = PdfAvatarDiagnostic(PdfAvatarSource.ALTERNATE_CENTER_PATH, "ok", steps),
                  )
                }
                steps.add("alternate_decode_failed:${alt.name}")
              } else {
                steps.add("alternate_rejected:$ownErr")
              }
            }
          }
        }
      }
      steps.add("alternate_not_found")
    } else {
      steps.add("alternate_skipped_missing_owner")
    }

    // Step 3: Explicitly ownership-verified in-memory bitmap (never recycled by us)
    if (ownedMemoryBitmap != null) {
      if (ownedMemoryBitmap.belongsTo(owner)) {
        steps.add("memory_verified:${ownedMemoryBitmap.sourceLabel}")
        return PdfAvatarResolution(
          bitmap = ownedMemoryBitmap.bitmap,
          shouldRecycle = false,
          diagnostic = PdfAvatarDiagnostic(PdfAvatarSource.OWNED_MEMORY_BITMAP, "ok", steps),
        )
      } else {
        steps.add("memory_rejected_owner_mismatch")
      }
    }

    // Step 4: Fallback to monogram initials with diagnostic log
    val reason = steps.joinToString(" | ").ifBlank { "no_image_available" }
    runCatching { Log.d(TAG, "Avatar fallback for ${owner.ownerType}/${owner.centerId}/${owner.ownerId}: $reason") }
    return PdfAvatarResolution(
      bitmap = null,
      shouldRecycle = false,
      diagnostic = PdfAvatarDiagnostic(PdfAvatarSource.INITIALS_FALLBACK, reason, steps),
    )
  }

  /**
   * Prunes ONLY generated PDF files directly inside the current center's reports directory,
   * never touching user documents (`coach_documents/`) or any file currently tracked as active/open.
   */
  fun pruneCenterReports(
    reportsDir: File,
    maxRetained: Int = 20,
    protectedCanonicalPaths: Set<String> = ActivePdfRegistry.snapshot(),
  ): Int {
    if (!reportsDir.exists() || !reportsDir.isDirectory) return 0
    val safeMax = maxRetained.coerceAtLeast(1)
    var deletedCount = 0
    runCatching {
      val basePath = reportsDir.canonicalFile.path.trimEnd(File.separatorChar) + File.separatorChar
      val pdfs =
        reportsDir.listFiles { file ->
          file.isFile &&
            file.extension.equals("pdf", ignoreCase = true) &&
            runCatching { file.canonicalFile.path.startsWith(basePath) }.getOrDefault(false)
        }?.sortedByDescending { it.lastModified() } ?: return 0

      if (pdfs.size <= safeMax) return 0
      val toDeleteCandidates = pdfs.drop(safeMax)
      toDeleteCandidates.forEach { file ->
        val canonicalPath = runCatching { file.canonicalFile.path }.getOrNull()
        if (canonicalPath != null && canonicalPath !in protectedCanonicalPaths) {
          if (file.delete()) deletedCount++
        }
      }
    }
    return deletedCount
  }
}
