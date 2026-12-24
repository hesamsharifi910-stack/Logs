package io.github.hesamsharifi910.logs.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.github.hesamsharifi910.logs.data.AppLanguage
import io.github.hesamsharifi910.logs.data.LogEntry
import io.github.hesamsharifi910.logs.data.LogRepository
import io.github.hesamsharifi910.logs.data.PreferencesRepository
import io.github.hesamsharifi910.logs.permissions.CapabilityAvailability
import io.github.hesamsharifi910.logs.permissions.PermissionHelper
import io.github.hesamsharifi910.logs.permissions.PermissionSnapshot
import io.github.hesamsharifi910.logs.permissions.PrivacyCapabilityDetails
import io.github.hesamsharifi910.logs.service.LoggingForegroundService
import io.github.hesamsharifi910.logs.service.ServiceStatusTracker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MainUiState(
  val isRecording: Boolean = false,
  val sessionStartedAtMillis: Long? = null,
  val usageRevokedDuringSession: Boolean = false,
  val stoppedByRevokedPermission: String? = null,
  val lastErrorMessage: String? = null,
  val latestFiveChronological: List<LogEntry> = emptyList(),
  val totalCount: Int = 0,
  val language: AppLanguage = AppLanguage.EN,
  val permissionsLoaded: Boolean = false,
  val permissions: PermissionSnapshot = PermissionSnapshot(
    usageAccessGranted = false,
    notificationsGranted = true,
    bluetoothAdapterPresent = false,
    privacyDetails = PrivacyCapabilityDetails(
      deviceReportsCameraToggle = false,
      deviceReportsMicToggle = false,
      availability = CapabilityAvailability.UNSUPPORTED
    )
  )
) {
  val hasAllRequiredPermissions: Boolean
    get() = permissions.usageAccessGranted && permissions.notificationsGranted
}

class MainViewModel(
  private val repository: LogRepository,
  private val preferences: PreferencesRepository,
  private val serviceStatus: ServiceStatusTracker
) : ViewModel() {

  private val permissionSnapshot = MutableStateFlow(MainUiState().permissions)
  private val permissionsLoaded = MutableStateFlow(false)

  val uiState: StateFlow<MainUiState> = combine(
    combine(
      serviceStatus.state,
      repository.latestFive,
      repository.totalCount
    ) { service, latestDesc, total -> Triple(service, latestDesc, total) },
    combine(
      preferences.languageFlow,
      permissionSnapshot,
      permissionsLoaded
    ) { language, perms, loaded -> Triple(language, perms, loaded) }
  ) { (service, latestDesc, total), (language, perms, loaded) ->
    MainUiState(
      isRecording = service.isRecording,
      sessionStartedAtMillis = service.sessionStartedAtMillis,
      usageRevokedDuringSession = service.usageAccessRevokedDuringSession,
      stoppedByRevokedPermission = service.stoppedByRevokedPermission,
      lastErrorMessage = service.lastErrorMessage,
      latestFiveChronological = latestDesc.asReversed(),
      totalCount = total,
      language = language,
      permissionsLoaded = loaded,
      permissions = perms
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5_000),
    initialValue = MainUiState()
  )

  fun refreshPermissions(context: Context) {
    val snapshot = PermissionHelper.snapshot(context)
    permissionSnapshot.value = snapshot
    permissionsLoaded.value = true

    val allGranted = snapshot.usageAccessGranted && snapshot.notificationsGranted
    if (allGranted) {
      serviceStatus.clearRevocationNotice()
    } else if (serviceStatus.state.value.isRecording) {
      // Auto-stop immediately if user revoked any required permission outside the app
      val missing = if (!snapshot.usageAccessGranted) "Usage Access" else "Notifications"
      serviceStatus.markStoppedByRevocation(missing)
      LoggingForegroundService.stop(context)
    }
  }

  fun toggleLanguage() {
    val next = if (uiState.value.language == AppLanguage.EN) AppLanguage.FA else AppLanguage.EN
    viewModelScope.launch {
      preferences.setLanguage(next)
    }
  }

  fun startLogging(context: Context) {
    val snapshot = PermissionHelper.snapshot(context)
    permissionSnapshot.value = snapshot
    permissionsLoaded.value = true
    if (!snapshot.usageAccessGranted || !snapshot.notificationsGranted) {
      val missing = if (!snapshot.usageAccessGranted) "Usage Access" else "Notifications"
      serviceStatus.markStoppedByRevocation(missing)
      return
    }
    serviceStatus.clearRevocationNotice()
    LoggingForegroundService.start(context)
  }

  fun stopLogging(context: Context) {
    LoggingForegroundService.stop(context)
  }

  fun syncUsageNow(context: Context) {
    if (uiState.value.isRecording) {
      LoggingForegroundService.syncNow(context)
    }
  }

  class Factory(
    private val repository: LogRepository,
    private val preferences: PreferencesRepository,
    private val serviceStatus: ServiceStatusTracker
  ) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      return MainViewModel(repository, preferences, serviceStatus) as T
    }
  }
}
