package com.example.data.repository

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class CloudSyncStatus {
  UNCONFIGURED_USER_DECLINED,
  READY,
  SYNCING,
  ERROR,
}

data class SyncResult(
  val success: Boolean,
  val status: CloudSyncStatus,
  val message: String,
)

/**
 * Abstraction boundary for shared cloud synchronization (Firebase Firestore / Auth).
 * In Phase 1, Firebase setup was declined by the user, so [UnconfiguredCloudSyncGateway]
 * reports [CloudSyncStatus.UNCONFIGURED_USER_DECLINED] without adding Firebase SDK calls.
 */
interface CloudSyncGateway {
  val syncStatus: StateFlow<CloudSyncStatus>

  suspend fun syncCenter(centerId: String): SyncResult
}

class UnconfiguredCloudSyncGateway : CloudSyncGateway {
  private val _syncStatus = MutableStateFlow(CloudSyncStatus.UNCONFIGURED_USER_DECLINED)
  override val syncStatus: StateFlow<CloudSyncStatus> = _syncStatus.asStateFlow()

  override suspend fun syncCenter(centerId: String): SyncResult =
    SyncResult(
      success = false,
      status = CloudSyncStatus.UNCONFIGURED_USER_DECLINED,
      message = "Cloud sync is not configured because Firebase setup was declined.",
    )
}
