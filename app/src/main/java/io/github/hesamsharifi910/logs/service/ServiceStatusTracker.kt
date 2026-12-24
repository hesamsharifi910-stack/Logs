package io.github.hesamsharifi910.logs.service

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class ServiceRuntimeState(
  val isRecording: Boolean = false,
  val sessionStartedAtMillis: Long? = null,
  val usageAccessRevokedDuringSession: Boolean = false,
  val stoppedByRevokedPermission: String? = null,
  val lastErrorMessage: String? = null
)

class ServiceStatusTracker {
  private val _state = MutableStateFlow(ServiceRuntimeState())
  val state: StateFlow<ServiceRuntimeState> = _state.asStateFlow()

  fun markStarted(startedAtMillis: Long) {
    _state.update {
      it.copy(
        isRecording = true,
        sessionStartedAtMillis = startedAtMillis,
        usageAccessRevokedDuringSession = false,
        stoppedByRevokedPermission = null,
        lastErrorMessage = null
      )
    }
  }

  fun markStopped() {
    _state.update {
      it.copy(
        isRecording = false,
        sessionStartedAtMillis = null
      )
    }
  }

  fun markStoppedByRevocation(permissionLabel: String) {
    _state.update {
      it.copy(
        isRecording = false,
        sessionStartedAtMillis = null,
        usageAccessRevokedDuringSession = permissionLabel.contains("Usage", ignoreCase = true),
        stoppedByRevokedPermission = permissionLabel
      )
    }
  }

  fun clearRevocationNotice() {
    _state.update {
      it.copy(
        usageAccessRevokedDuringSession = false,
        stoppedByRevokedPermission = null
      )
    }
  }

  fun markUsageAccessRevoked(revoked: Boolean) {
    _state.update { it.copy(usageAccessRevokedDuringSession = revoked) }
  }

  fun reportError(message: String?) {
    _state.update { it.copy(lastErrorMessage = message) }
  }
}
