package com.example.data.local

import android.content.Context
import android.net.Uri
import android.webkit.MimeTypeMap
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/**
 * Safe internal local storage helper for Achievement images.
 *
 * Files are stored under `<filesDir>/achievements/<sanitizedCenterId>/<sanitizedAch>_<uuid>.<ext>`
 * and ONLY the relative path is stored in Room (`AchievementEntity.imageUri`), never a temporary
 * Photo Picker `content://` URI.
 */
object AchievementImageStorage {
  private const val BASE_DIR_NAME = "achievements"
  private const val MAX_IMAGE_BYTES = 20L * 1024L * 1024L // 20 MB safety guard

  private val allowedExtensions = setOf("jpg", "jpeg", "png", "webp")

  fun sanitizeSegment(raw: String, fallback: String): String {
    val cleaned = raw.trim().replace(Regex("[^a-zA-Z0-9_-]"), "_").trim('_')
    return cleaned.takeIf { it.isNotEmpty() }?.take(64) ?: fallback
  }

  private fun centerDirectory(filesDir: File, centerId: String): File {
    val safeCenter = sanitizeSegment(centerId, "default_center")
    return File(File(filesDir, BASE_DIR_NAME), safeCenter)
  }

  fun isManagedRelativePathForCenter(relativePath: String?, centerId: String): Boolean {
    if (relativePath.isNullOrBlank()) return false
    val normalized = relativePath.replace('\\', '/').trim()
    if (normalized.startsWith("/") || normalized.contains("://") || normalized.contains("..")) {
      return false
    }
    val safeCenter = sanitizeSegment(centerId, "default_center")
    val expectedPrefix = "$BASE_DIR_NAME/$safeCenter/"
    return normalized.startsWith(expectedPrefix)
  }

  /**
   * Copies an image picked via Android Photo Picker into durable internal app storage.
   * Writes to a temp file first and atomically renames into place; deletes temp on failure.
   * Returns the relative path suitable for Room persistence.
   */
  fun copyFromUri(
    context: Context,
    sourceUri: Uri,
    centerId: String,
    achievementId: String? = null,
  ): Result<String> =
    runCatching {
      val appContext = context.applicationContext
      val mimeType = runCatching { appContext.contentResolver.getType(sourceUri) }.getOrNull()
      val ext = resolveExtension(mimeType, sourceUri)
      val safeCenter = sanitizeSegment(centerId, "default_center")
      val safeAch = sanitizeSegment(achievementId ?: "new", "new")
      val uniqueToken = UUID.randomUUID().toString().replace("-", "").take(12)
      val fileName = "${safeAch}_${uniqueToken}.$ext"
      val relativePath = "$BASE_DIR_NAME/$safeCenter/$fileName"

      val targetDir = centerDirectory(appContext.filesDir, centerId)
      if (!targetDir.exists() && !targetDir.mkdirs()) {
        throw IllegalStateException("Unable to create achievement image directory")
      }
      val tempFile = File(targetDir, ".$fileName.tmp")
      val finalFile = File(targetDir, fileName)

      try {
        val inputStream =
          appContext.contentResolver.openInputStream(sourceUri)
            ?: throw IllegalStateException("Unable to open selected image stream")
        inputStream.use { input ->
          FileOutputStream(tempFile).use { output ->
            val buffer = ByteArray(16 * 1024)
            var totalBytes = 0L
            while (true) {
              val read = input.read(buffer)
              if (read <= 0) break
              totalBytes += read
              if (totalBytes > MAX_IMAGE_BYTES) {
                throw IllegalStateException("Selected image exceeds maximum allowed size")
              }
              output.write(buffer, 0, read)
            }
            output.flush()
            if (totalBytes <= 0L) {
              throw IllegalStateException("Selected image is empty")
            }
          }
        }
        if (!tempFile.renameTo(finalFile)) {
          tempFile.copyTo(finalFile, overwrite = true)
          tempFile.delete()
        }
        relativePath
      } catch (t: Throwable) {
        if (tempFile.exists()) tempFile.delete()
        if (finalFile.exists()) finalFile.delete()
        throw t
      }
    }

  /**
   * Resolves a stored relative path strictly within the specified center's internal folder.
   * Returns `null` safely if the path is invalid, belongs to another center, is missing, or is empty.
   */
  fun resolveFile(filesDir: File, centerId: String, relativePath: String?): File? {
    if (!isManagedRelativePathForCenter(relativePath, centerId)) return null
    return runCatching {
      val baseDir = centerDirectory(filesDir, centerId).canonicalFile
      val candidate = File(filesDir, relativePath!!.replace('\\', '/')).canonicalFile
      val basePath = baseDir.path.trimEnd(File.separatorChar) + File.separatorChar
      if (!candidate.path.startsWith(basePath)) return@runCatching null
      if (!candidate.exists() || !candidate.isFile || candidate.length() <= 0L) return@runCatching null
      candidate
    }.getOrNull()
  }

  /**
   * Resolves a stored achievement image model for Coil loading.
   * - Managed relative paths are strictly verified for centerId ownership and existence.
   * - Legacy external paths (e.g., pre-existing `file://` or `http(s)://` records) are passed through safely.
   * - Missing/corrupted/cross-center managed paths return `null`.
   */
  fun resolveCoilModel(filesDir: File, centerId: String, storedPath: String?): Any? {
    val raw = storedPath?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val normalized = raw.replace('\\', '/')
    if (normalized.startsWith("$BASE_DIR_NAME/")) {
      return resolveFile(filesDir, centerId, normalized)
    }
    if (normalized.startsWith("http://") || normalized.startsWith("https://")) {
      return raw
    }
    if (normalized.startsWith("file://")) {
      val path = runCatching { Uri.parse(raw).path }.getOrNull() ?: return null
      val f = File(path)
      return f.takeIf { it.exists() && it.isFile && it.length() > 0L }
    }
    return null
  }

  /**
   * Deletes a managed relative file ONLY if it belongs to `centerId` and has zero DB references.
   */
  fun deleteIfUnreferenced(
    filesDir: File,
    centerId: String,
    relativePath: String?,
    referenceCount: Int,
  ): Boolean {
    if (referenceCount > 0) return false
    if (!isManagedRelativePathForCenter(relativePath, centerId)) return false
    return runCatching {
      val baseDir = centerDirectory(filesDir, centerId).canonicalFile
      val candidate = File(filesDir, relativePath!!.replace('\\', '/')).canonicalFile
      val basePath = baseDir.path.trimEnd(File.separatorChar) + File.separatorChar
      if (!candidate.path.startsWith(basePath)) return@runCatching false
      if (candidate.exists() && candidate.isFile) candidate.delete() else false
    }.getOrDefault(false)
  }

  /** Removes a newly copied temporary/draft image file after cancel or failed save. */
  fun deleteTempDraftFile(filesDir: File, centerId: String, relativePath: String?): Boolean =
    deleteIfUnreferenced(filesDir, centerId, relativePath, referenceCount = 0)

  private fun resolveExtension(mimeType: String?, uri: Uri): String {
    val fromMime =
      mimeType?.let { MimeTypeMap.getSingleton().getExtensionFromMimeType(it)?.lowercase() }
    if (fromMime != null && fromMime in allowedExtensions) {
      return if (fromMime == "jpeg") "jpg" else fromMime
    }
    val fromPath =
      uri.lastPathSegment?.substringAfterLast('.', "")?.lowercase()
    if (fromPath != null && fromPath in allowedExtensions) {
      return if (fromPath == "jpeg") "jpg" else fromPath
    }
    return "jpg"
  }
}
