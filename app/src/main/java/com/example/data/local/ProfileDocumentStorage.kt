package com.example.data.local

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/**
 * Safe internal local storage helper for Coach documents/certificates and exported PDF reports.
 *
 * Documents are stored under `<filesDir>/coach_documents/<sanitizedCenterId>/<sanitizedCoach>_<uuid>.<ext>`
 * and ONLY the relative path is stored in Room (`coach_documents.relativePath`), never temporary
 * Photo Picker `content://` URIs.
 */
object ProfileDocumentStorage {
  private const val DOCS_DIR_NAME = "coach_documents"
  private const val REPORTS_DIR_NAME = "reports"
  private const val MAX_FILE_BYTES = 25L * 1024L * 1024L

  private val allowedExtensions = setOf("jpg", "jpeg", "png", "webp", "pdf")

  fun sanitizeSegment(raw: String, fallback: String): String {
    val cleaned = raw.trim().replace(Regex("[^a-zA-Z0-9_-]"), "_").trim('_')
    return cleaned.takeIf { it.isNotEmpty() }?.take(64) ?: fallback
  }

  private fun centerDocsDir(filesDir: File, centerId: String): File {
    val safeCenter = sanitizeSegment(centerId, "default_center")
    return File(File(filesDir, DOCS_DIR_NAME), safeCenter)
  }

  fun centerReportsDir(filesDir: File, centerId: String): File {
    val safeCenter = sanitizeSegment(centerId, "default_center")
    return File(File(filesDir, REPORTS_DIR_NAME), safeCenter).apply { mkdirs() }
  }

  fun isManagedDocumentPathForCenter(relativePath: String?, centerId: String): Boolean {
    if (relativePath.isNullOrBlank()) return false
    val normalized = relativePath.replace('\\', '/').trim()
    if (normalized.startsWith("/") || normalized.contains("://") || normalized.contains("..")) {
      return false
    }
    val safeCenter = sanitizeSegment(centerId, "default_center")
    return normalized.startsWith("$DOCS_DIR_NAME/$safeCenter/")
  }

  fun copyDocumentFromUri(
    context: Context,
    sourceUri: Uri,
    centerId: String,
    coachId: String,
  ): Result<Pair<String, String>> =
    runCatching {
      val appContext = context.applicationContext
      val mimeType =
        runCatching { appContext.contentResolver.getType(sourceUri) }
          .getOrNull()
          ?.takeIf { it.isNotBlank() }
          ?: "image/jpeg"
      val ext = resolveExtension(mimeType, sourceUri)
      val safeCenter = sanitizeSegment(centerId, "default_center")
      val safeCoach = sanitizeSegment(coachId, "coach")
      val token = UUID.randomUUID().toString().replace("-", "").take(12)
      val fileName = "${safeCoach}_${token}.$ext"
      val relativePath = "$DOCS_DIR_NAME/$safeCenter/$fileName"

      val targetDir = centerDocsDir(appContext.filesDir, centerId)
      if (!targetDir.exists() && !targetDir.mkdirs()) {
        throw IllegalStateException("Unable to create coach documents directory")
      }
      val tempFile = File(targetDir, ".$fileName.tmp")
      val finalFile = File(targetDir, fileName)

      try {
        val inputStream =
          appContext.contentResolver.openInputStream(sourceUri)
            ?: throw IllegalStateException("Unable to open selected document stream")
        inputStream.use { input ->
          FileOutputStream(tempFile).use { output ->
            val buffer = ByteArray(16 * 1024)
            var totalBytes = 0L
            while (true) {
              val read = input.read(buffer)
              if (read <= 0) break
              totalBytes += read
              if (totalBytes > MAX_FILE_BYTES) {
                throw IllegalStateException("Selected file exceeds 25 MB limit")
              }
              output.write(buffer, 0, read)
            }
            output.flush()
            if (totalBytes <= 0L) {
              throw IllegalStateException("Selected file is empty")
            }
          }
        }
        if (!tempFile.renameTo(finalFile)) {
          tempFile.copyTo(finalFile, overwrite = true)
          tempFile.delete()
        }
        relativePath to mimeType
      } catch (t: Throwable) {
        if (tempFile.exists()) tempFile.delete()
        if (finalFile.exists()) finalFile.delete()
        throw t
      }
    }

  fun resolveDocumentFile(filesDir: File, centerId: String, relativePath: String?): File? {
    if (!isManagedDocumentPathForCenter(relativePath, centerId)) return null
    return runCatching {
      val baseDir = centerDocsDir(filesDir, centerId).canonicalFile
      val candidate = File(filesDir, relativePath!!.replace('\\', '/')).canonicalFile
      val basePath = baseDir.path.trimEnd(File.separatorChar) + File.separatorChar
      if (!candidate.path.startsWith(basePath)) return@runCatching null
      if (!candidate.exists() || !candidate.isFile || candidate.length() <= 0L) return@runCatching null
      candidate
    }.getOrNull()
  }

  fun deleteDocumentFile(filesDir: File, centerId: String, relativePath: String?): Boolean {
    if (!isManagedDocumentPathForCenter(relativePath, centerId)) return false
    return runCatching {
      val baseDir = centerDocsDir(filesDir, centerId).canonicalFile
      val candidate = File(filesDir, relativePath!!.replace('\\', '/')).canonicalFile
      val basePath = baseDir.path.trimEnd(File.separatorChar) + File.separatorChar
      if (!candidate.path.startsWith(basePath)) return@runCatching false
      if (candidate.exists() && candidate.isFile) candidate.delete() else false
    }.getOrDefault(false)
  }

  fun contentUriForFile(context: Context, file: File): Uri =
    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

  fun buildOpenIntent(context: Context, file: File, mimeType: String): Intent {
    val uri = contentUriForFile(context, file)
    return Intent(Intent.ACTION_VIEW).apply {
      setDataAndType(uri, mimeType)
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
  }

  fun buildShareIntent(context: Context, file: File, mimeType: String, title: String): Intent {
    val uri = contentUriForFile(context, file)
    val shareIntent =
      Intent(Intent.ACTION_SEND).apply {
        type = mimeType
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, title)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
    return Intent.createChooser(shareIntent, title)
  }

  private fun resolveExtension(mimeType: String?, uri: Uri): String {
    val fromMime =
      mimeType?.let { MimeTypeMap.getSingleton().getExtensionFromMimeType(it)?.lowercase() }
    if (fromMime != null && fromMime in allowedExtensions) {
      return if (fromMime == "jpeg") "jpg" else fromMime
    }
    val fromPath = uri.lastPathSegment?.substringAfterLast('.', "")?.lowercase()
    if (fromPath != null && fromPath in allowedExtensions) {
      return if (fromPath == "jpeg") "jpg" else fromPath
    }
    return if (mimeType == "application/pdf") "pdf" else "jpg"
  }
}
