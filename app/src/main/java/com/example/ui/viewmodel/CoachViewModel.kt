package com.example.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.SampleAcademyData
import com.example.data.local.AcademyDatabase
import com.example.data.preferences.AppPreferencesRepository
import com.example.data.repository.CoachRepository
import com.example.data.repository.LocalCoachRepository
import com.example.domain.CoachDeleteOutcome
import com.example.domain.CoachErrorCode
import com.example.domain.CoachOperationException
import com.example.model.BilingualText
import com.example.model.Coach
import com.example.model.CoachAccountStatus
import com.example.model.CoachAssignmentHistory
import com.example.model.CourseDiscipline
import com.example.model.SessionActor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class CoachUiFeedback(
  val submitting: Boolean = false,
  val error: CoachErrorCode? = null,
  val lastDeleteOutcome: CoachDeleteOutcome? = null,
)

class CoachViewModel(
  private val coachRepository: CoachRepository,
  private val persistCoachPhotoUri: suspend (String?, String, String) -> String? = { uri, _, _ -> uri },
  private val deleteCoachPhotoIfReplaced: (oldUri: String?, newUri: String?, centerId: String) -> Unit = { _, _, _ -> },
  private val getExistingCoachPhotoUri: suspend (centerId: String, coachId: String) -> String? = { _, _ -> null },
) : ViewModel() {

  private val _feedback = MutableStateFlow(CoachUiFeedback())
  val feedback: StateFlow<CoachUiFeedback> = _feedback.asStateFlow()

  fun clearFeedback() {
    _feedback.value = CoachUiFeedback()
  }

  suspend fun createCoach(
    actor: SessionActor,
    centerId: String,
    name: BilingualText,
    username: String,
    rawPassword: String,
    specialty: CourseDiscipline,
    phone: String = "",
    photoUri: String? = null,
    email: String? = null,
    nationalId: String? = null,
    notes: String = "",
    mustChangePassword: Boolean = true,
    specializationIds: List<String> = emptyList(),
    inlineSpecializationNames: List<String> = emptyList(),
  ): Result<Coach> {
    _feedback.update { it.copy(submitting = true, error = null) }
    val persistedPhoto = persistCoachPhotoUri(photoUri, username.ifBlank { "coach" }, centerId)
    val res =
      coachRepository.createCoach(
        actor = actor,
        centerId = centerId,
        name = name,
        username = username,
        rawPassword = rawPassword,
        specialty = specialty,
        phone = phone,
        photoUri = persistedPhoto,
        email = email,
        nationalId = nationalId,
        notes = notes,
        mustChangePassword = mustChangePassword,
        specializationIds = specializationIds,
        inlineSpecializationNames = inlineSpecializationNames,
      )
    _feedback.update {
      it.copy(
        submitting = false,
        error = (res.exceptionOrNull() as? CoachOperationException)?.code,
      )
    }
    return res
  }

  suspend fun updateCoach(
    actor: SessionActor,
    centerId: String,
    coachId: String,
    name: BilingualText,
    username: String,
    specialty: CourseDiscipline,
    phone: String = "",
    photoUri: String? = null,
    email: String? = null,
    nationalId: String? = null,
    notes: String = "",
    newPassword: String? = null,
    forcePasswordChangeOnReset: Boolean = true,
    specializationIds: List<String> = emptyList(),
    inlineSpecializationNames: List<String> = emptyList(),
    clearPhoto: Boolean = false,
  ): Result<Coach> {
    _feedback.update { it.copy(submitting = true, error = null) }
    val previousPhotoUri = getExistingCoachPhotoUri(centerId, coachId)
    val persistedPhoto =
      if (clearPhoto || photoUri.isNullOrBlank()) null
      else persistCoachPhotoUri(photoUri, coachId, centerId)
    val res =
      coachRepository.updateCoach(
        actor = actor,
        centerId = centerId,
        coachId = coachId,
        name = name,
        username = username,
        specialty = specialty,
        phone = phone,
        photoUri = persistedPhoto,
        email = email,
        nationalId = nationalId,
        notes = notes,
        newPassword = newPassword,
        forcePasswordChangeOnReset = forcePasswordChangeOnReset,
        specializationIds = specializationIds,
        inlineSpecializationNames = inlineSpecializationNames,
        clearPhoto = clearPhoto,
      )
    res.onSuccess { updated ->
      deleteCoachPhotoIfReplaced(previousPhotoUri, updated.photoUri, centerId)
    }
    _feedback.update {
      it.copy(
        submitting = false,
        error = (res.exceptionOrNull() as? CoachOperationException)?.code,
      )
    }
    return res
  }

  suspend fun setCoachStatus(
    actor: SessionActor,
    centerId: String,
    coachId: String,
    status: CoachAccountStatus,
  ): Result<Coach> =
    coachRepository.setCoachStatus(actor, centerId, coachId, status)

  suspend fun resetCoachPassword(
    actor: SessionActor,
    centerId: String,
    coachId: String,
    newPassword: String,
    forceChange: Boolean = true,
  ): Result<Coach> =
    coachRepository.resetCoachPassword(actor, centerId, coachId, newPassword, forceChange)

  suspend fun deleteCoachSafe(
    actor: SessionActor,
    centerId: String,
    coachId: String,
  ): Result<CoachDeleteOutcome> {
    val res = coachRepository.deleteCoachSafe(actor, centerId, coachId)
    res.onSuccess { outcome ->
      _feedback.update { it.copy(lastDeleteOutcome = outcome) }
    }
    return res
  }

  fun observeCoaches(centerId: String = SampleAcademyData.DEFAULT_CENTER_ID) =
    coachRepository.observeCoaches(centerId)

  fun observeAssignmentHistory(centerId: String = SampleAcademyData.DEFAULT_CENTER_ID) =
    coachRepository.observeAssignmentHistory(centerId)

  companion object {
    fun factory(context: Context): ViewModelProvider.Factory {
      val appContext = context.applicationContext
      return viewModelFactory {
        initializer {
          val database = AcademyDatabase.getInstance(appContext)
          CoachViewModel(
            coachRepository = LocalCoachRepository(database),
            persistCoachPhotoUri = { uri, coachHint, centerId ->
              AppPreferencesRepository.persistCoachPhotoToInternalStorage(
                context = appContext,
                uriString = uri,
                coachIdHint = coachHint,
                centerId = centerId,
              )
            },
            deleteCoachPhotoIfReplaced = { oldUri, newUri, centerId ->
              AppPreferencesRepository.deleteManagedEntityImageIfReplaced(
                filesDir = appContext.filesDir,
                oldUri = oldUri,
                newUri = newUri,
                folderName = "coach_photos",
                centerId = centerId,
              )
            },
            getExistingCoachPhotoUri = { centerId, coachId ->
              database.coachDao().getCoachById(centerId, coachId)?.photoUri
            },
          )
        }
      }
    }
  }
}
