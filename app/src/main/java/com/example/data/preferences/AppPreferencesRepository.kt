package com.example.data.preferences

import android.content.Context
import android.net.Uri
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.SampleAcademyData
import com.example.model.AppLanguage
import com.example.model.QrTokenType
import com.example.model.ThemePreference
import com.example.model.UserRole
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

interface QrPosterStorage {
  suspend fun saveQrPosterPayload(centerId: String, type: QrTokenType, payload: String)

  suspend fun getQrPosterPayload(centerId: String, type: QrTokenType): String?

  fun observeQrPosterPair(centerId: String): Flow<Pair<String?, String?>>
}

private val Context.academyPreferencesDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "academy_preferences")

data class AppSettingsState(
  val isSetupComplete: Boolean = false,
  val isLoggedIn: Boolean = false,
  val activeCenterId: String = SampleAcademyData.DEFAULT_CENTER_ID,
  val activeUserId: String = "",
  val activeRole: UserRole = UserRole.MANAGER,
  val language: AppLanguage = AppLanguage.AR,
  val themePreference: ThemePreference = ThemePreference.BLACK_GOLD,
  val selectedScheduleDay: Int = 0,
  val customLogoInternalPath: String? = null,
  val timeDisplayFormat: com.example.model.TimeDisplayFormat = com.example.model.TimeDisplayFormat.HOUR_24,
)

class AppPreferencesRepository(
  private val dataStore: DataStore<Preferences>,
) : QrPosterStorage {
  val settingsFlow: Flow<AppSettingsState> =
    dataStore.data
      .catch { e ->
        if (e is IOException) emit(emptyPreferences()) else throw e
      }
      .map { prefs ->
        val langCode = prefs[KEY_LANGUAGE]
        val language = AppLanguage.entries.firstOrNull { it.code == langCode } ?: AppLanguage.AR
        val themeName = prefs[KEY_THEME]
        val theme = ThemePreference.entries.firstOrNull { it.name == themeName } ?: ThemePreference.BLACK_GOLD
        val roleName = prefs[KEY_ACTIVE_ROLE]
        val role = UserRole.entries.firstOrNull { it.name == roleName } ?: UserRole.MANAGER
        val timeFmtName = prefs[KEY_TIME_DISPLAY_FORMAT]
        val timeFmt =
          com.example.model.TimeDisplayFormat.entries.firstOrNull { it.name == timeFmtName }
            ?: com.example.model.TimeDisplayFormat.HOUR_24

        AppSettingsState(
          isSetupComplete = prefs[KEY_SETUP_COMPLETE] ?: false,
          isLoggedIn = prefs[KEY_IS_LOGGED_IN] ?: false,
          activeCenterId = prefs[KEY_ACTIVE_CENTER_ID] ?: SampleAcademyData.DEFAULT_CENTER_ID,
          activeUserId = prefs[KEY_ACTIVE_USER_ID] ?: "",
          activeRole = role,
          language = language,
          themePreference = theme,
          selectedScheduleDay = (prefs[KEY_SCHEDULE_DAY] ?: 0).coerceIn(0, 6),
          customLogoInternalPath = prefs[KEY_CUSTOM_LOGO_PATH],
          timeDisplayFormat = timeFmt,
        )
      }

  suspend fun setLanguage(language: AppLanguage) {
    dataStore.edit { it[KEY_LANGUAGE] = language.code }
  }

  suspend fun setThemePreference(preference: ThemePreference) {
    dataStore.edit { it[KEY_THEME] = preference.name }
  }

  suspend fun setSetupComplete(complete: Boolean) {
    dataStore.edit { it[KEY_SETUP_COMPLETE] = complete }
  }

  suspend fun setActiveCenterId(centerId: String) {
    dataStore.edit { it[KEY_ACTIVE_CENTER_ID] = centerId }
  }

  suspend fun setActiveSession(
    centerId: String,
    userId: String,
    role: UserRole,
    isLoggedIn: Boolean = true,
  ) {
    dataStore.edit { prefs ->
      prefs[KEY_ACTIVE_CENTER_ID] = centerId
      prefs[KEY_ACTIVE_USER_ID] = userId
      prefs[KEY_ACTIVE_ROLE] = role.name
      prefs[KEY_IS_LOGGED_IN] = isLoggedIn
    }
  }

  suspend fun logout() {
    dataStore.edit { prefs ->
      prefs[KEY_IS_LOGGED_IN] = false
      prefs[KEY_ACTIVE_USER_ID] = ""
    }
  }

  suspend fun setSelectedScheduleDay(dayIndex: Int) {
    dataStore.edit { it[KEY_SCHEDULE_DAY] = dayIndex.coerceIn(0, 6) }
  }

  suspend fun setTimeDisplayFormat(format: com.example.model.TimeDisplayFormat) {
    dataStore.edit { it[KEY_TIME_DISPLAY_FORMAT] = format.name }
  }

  suspend fun setCustomLogoInternalPath(path: String?) {
    dataStore.edit { prefs ->
      if (path.isNullOrBlank()) {
        prefs.remove(KEY_CUSTOM_LOGO_PATH)
      } else {
        prefs[KEY_CUSTOM_LOGO_PATH] = path
      }
    }
  }

  override suspend fun saveQrPosterPayload(
    centerId: String,
    type: QrTokenType,
    payload: String,
  ) {
    val key = qrPosterKey(centerId, type)
    dataStore.edit { prefs -> prefs[key] = payload }
  }

  override suspend fun getQrPosterPayload(centerId: String, type: QrTokenType): String? {
    val key = qrPosterKey(centerId, type)
    return dataStore.data
      .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
      .first()[key]
  }

  override fun observeQrPosterPair(centerId: String): Flow<Pair<String?, String?>> {
    val inKey = qrPosterKey(centerId, QrTokenType.ACADEMY_CHECK_IN)
    val outKey = qrPosterKey(centerId, QrTokenType.ACADEMY_CHECK_OUT)
    return dataStore.data
      .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
      .map { prefs -> prefs[inKey] to prefs[outKey] }
  }

  private fun qrPosterKey(centerId: String, type: QrTokenType): Preferences.Key<String> =
    stringPreferencesKey("qr_poster_${centerId}_${type.name}")

  companion object {
    private val KEY_SETUP_COMPLETE = booleanPreferencesKey("is_setup_complete")
    private val KEY_IS_LOGGED_IN = booleanPreferencesKey("is_logged_in")
    private val KEY_ACTIVE_CENTER_ID = stringPreferencesKey("active_center_id")
    private val KEY_ACTIVE_USER_ID = stringPreferencesKey("active_user_id")
    private val KEY_ACTIVE_ROLE = stringPreferencesKey("active_role")
    private val KEY_LANGUAGE = stringPreferencesKey("language_code")
    private val KEY_THEME = stringPreferencesKey("theme_preference")
    private val KEY_SCHEDULE_DAY = intPreferencesKey("selected_schedule_day")
    private val KEY_CUSTOM_LOGO_PATH = stringPreferencesKey("custom_logo_internal_path")
    private val KEY_TIME_DISPLAY_FORMAT = stringPreferencesKey("time_display_format")

    fun create(context: Context): AppPreferencesRepository =
      AppPreferencesRepository(context.applicationContext.academyPreferencesDataStore)

    private const val MAX_IMAGE_BYTES = 15L * 1024L * 1024L
    private val allowedImageExtensions = setOf("jpg", "jpeg", "png", "webp")

    private fun sanitizePathSegment(raw: String, fallback: String): String =
      raw.trim().replace(Regex("[^A-Za-z0-9_-]"), "_").trim('_').take(64).ifBlank { fallback }

    suspend fun persistPickedLogoToInternalStorage(
      context: Context,
      uriString: String?,
      centerId: String = SampleAcademyData.DEFAULT_CENTER_ID,
    ): String? {
      val safeCenter = sanitizePathSegment(centerId, "default_center")
      return persistImageToInternalDir(context, uriString, "academy_logos/$safeCenter/logo")
    }

    suspend fun persistStudentPhotoToInternalStorage(
      context: Context,
      uriString: String?,
      studentIdHint: String,
      centerId: String = SampleAcademyData.DEFAULT_CENTER_ID,
    ): String? {
      val safeCenter = sanitizePathSegment(centerId, "default_center")
      val safeId = sanitizePathSegment(studentIdHint, "student")
      return persistImageToInternalDir(
        context = context,
        uriString = uriString,
        relativeBasePath = "student_photos/$safeCenter/${safeId}_${System.currentTimeMillis()}",
      )
    }

    suspend fun persistCoachPhotoToInternalStorage(
      context: Context,
      uriString: String?,
      coachIdHint: String,
      centerId: String = SampleAcademyData.DEFAULT_CENTER_ID,
    ): String? {
      val safeCenter = sanitizePathSegment(centerId, "default_center")
      val safeId = sanitizePathSegment(coachIdHint, "coach")
      return persistImageToInternalDir(
        context = context,
        uriString = uriString,
        relativeBasePath = "coach_photos/$safeCenter/${safeId}_${System.currentTimeMillis()}",
      )
    }

    suspend fun persistCourseImageToInternalStorage(
      context: Context,
      uriString: String?,
      courseIdHint: String,
      centerId: String = SampleAcademyData.DEFAULT_CENTER_ID,
    ): String? {
      val safeCenter = sanitizePathSegment(centerId, "default_center")
      val safeId = sanitizePathSegment(courseIdHint, "course")
      return persistImageToInternalDir(
        context = context,
        uriString = uriString,
        relativeBasePath = "course_images/$safeCenter/${safeId}_${System.currentTimeMillis()}",
      )
    }

    fun resolveManagedInternalFile(
      filesDir: File,
      uriString: String?,
      allowedRelativeDir: String? = null,
    ): File? {
      if (uriString.isNullOrBlank()) return null
      val trimmed = uriString.trim()
      if (!trimmed.startsWith("file:", ignoreCase = true) && !trimmed.startsWith("/")) {
        return null
      }
      val rawPath =
        if (trimmed.startsWith("file:", ignoreCase = true)) {
          Uri.parse(trimmed).path ?: trimmed.removePrefix("file://").removePrefix("file:")
        } else {
          trimmed
        }
      if (rawPath.isBlank()) return null
      val baseRoot =
        if (allowedRelativeDir.isNullOrBlank()) {
          runCatching { filesDir.canonicalFile }.getOrNull() ?: return null
        } else {
          runCatching { File(filesDir.canonicalFile, allowedRelativeDir).canonicalFile }.getOrNull()
            ?: return null
        }
      val rootPrefix = baseRoot.path.trimEnd(File.separatorChar) + File.separatorChar
      val resolved = runCatching { File(rawPath).canonicalFile }.getOrNull() ?: return null
      return resolved.takeIf { it.path.startsWith(rootPrefix) }
    }

    /**
     * Deletes an old entity image file ONLY when it has been replaced by a different URI
     * (or explicitly cleared to null) and strictly resides inside
     * `filesDir/<folderName>/<safeCenter>/`. Callers MUST invoke this ONLY after the new
     * URI has been committed to Room successfully.
     */
    fun deleteManagedEntityImageIfReplaced(
      filesDir: File,
      oldUri: String?,
      newUri: String?,
      folderName: String,
      centerId: String,
    ): Boolean {
      if (oldUri.isNullOrBlank()) return false
      if (oldUri.trim() == newUri?.trim()) return false
      val safeCenter = sanitizePathSegment(centerId, "default_center")
      val safeFolder = sanitizePathSegment(folderName, "images")
      val allowedDir = "$safeFolder/$safeCenter"
      val oldFile = resolveManagedInternalFile(filesDir, oldUri, allowedDir) ?: return false
      val newFile = resolveManagedInternalFile(filesDir, newUri, allowedDir)
      if (newFile != null && oldFile.path == newFile.path) return false
      return runCatching { oldFile.exists() && oldFile.isFile && oldFile.delete() }.getOrDefault(false)
    }

    private suspend fun persistImageToInternalDir(
      context: Context,
      uriString: String?,
      relativeBasePath: String,
    ): String? {
      if (uriString.isNullOrBlank()) return null
      val trimmed = uriString.trim()
      val appContext = context.applicationContext
      val filesRoot = appContext.filesDir.canonicalFile
      val rootPrefix = filesRoot.path.trimEnd(File.separatorChar) + File.separatorChar

      // Allow already-persisted local internal paths ONLY if strictly inside filesDir.
      // Handle both standard triple-slash `file:///...` and Java's single-slash `file:/...`.
      if (trimmed.startsWith("file:", ignoreCase = true) || trimmed.startsWith("/")) {
        val rawPath =
          if (trimmed.startsWith("file:", ignoreCase = true)) {
            Uri.parse(trimmed).path ?: trimmed.removePrefix("file://").removePrefix("file:")
          } else {
            trimmed
          }
        val resolved = runCatching { File(rawPath).canonicalFile }.getOrNull()
        if (resolved != null && resolved.path.startsWith(rootPrefix) && resolved.exists() && resolved.isFile) {
          return Uri.fromFile(resolved).toString()
        }
        return null
      }

      return withContext(Dispatchers.IO) {
        runCatching {
          val parsed = Uri.parse(trimmed)
          if (parsed.scheme != "content") return@runCatching null
          val mimeType = appContext.contentResolver.getType(parsed)?.lowercase()
          val ext =
            when (mimeType) {
              "image/png" -> "png"
              "image/webp" -> "webp"
              "image/jpeg", "image/jpg" -> "jpg"
              else -> {
                val fromPath = parsed.lastPathSegment?.substringAfterLast('.', "")?.lowercase()
                if (fromPath in allowedImageExtensions) {
                  if (fromPath == "jpeg") "jpg" else fromPath
                } else if (mimeType == null || mimeType.startsWith("image/")) {
                  "jpg"
                } else {
                  return@runCatching null
                }
              }
            }
          val internalTarget = File(filesRoot, "$relativeBasePath.$ext").canonicalFile
          if (!internalTarget.path.startsWith(rootPrefix)) return@runCatching null
          internalTarget.parentFile?.mkdirs()
          val tempFile = File(internalTarget.parentFile, ".${internalTarget.name}.tmp")
          try {
            val input = appContext.contentResolver.openInputStream(parsed) ?: return@runCatching null
            input.use { stream ->
              tempFile.outputStream().use { out ->
                val buffer = ByteArray(16 * 1024)
                var total = 0L
                while (true) {
                  val read = stream.read(buffer)
                  if (read <= 0) break
                  total += read
                  if (total > MAX_IMAGE_BYTES) {
                    throw IllegalStateException("Selected image exceeds 15 MB limit")
                  }
                  out.write(buffer, 0, read)
                }
                out.flush()
                if (total <= 0L) return@runCatching null
              }
            }
            if (!tempFile.renameTo(internalTarget)) {
              tempFile.copyTo(internalTarget, overwrite = true)
              tempFile.delete()
            }
            Uri.fromFile(internalTarget).toString()
          } finally {
            if (tempFile.exists()) tempFile.delete()
          }
        }.getOrNull()
      }
    }
  }
}
