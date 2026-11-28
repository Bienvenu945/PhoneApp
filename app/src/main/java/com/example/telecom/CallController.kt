package com.example.telecom

import android.telecom.Call
import android.telecom.CallAudioState
import com.example.data.model.PostCallSummary
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class ObsidianCallStatus {
  IDLE,
  RINGING,
  DIALING,
  CONNECTING,
  ACTIVE,
  HOLDING,
  DISCONNECTED,
}

data class ActiveCallUiState(
  val hasCall: Boolean = false,
  val displayName: String = "",
  val phoneNumber: String = "",
  val photoUri: String? = null,
  val status: ObsidianCallStatus = ObsidianCallStatus.IDLE,
  val connectedAtMillis: Long? = null,
  val elapsedSeconds: Long = 0L,
  val isMuted: Boolean = false,
  val isSpeakerOn: Boolean = false,
  val isBluetoothOn: Boolean = false,
  val canHold: Boolean = false,
  val canSwap: Boolean = false,
  val simLabel: String? = null,
)

object CallController {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private var serviceRef: ObsidianInCallService? = null
  private var activeCall: Call? = null
  private val calls = mutableListOf<Call>()
  private var timerJob: Job? = null

  private val _uiState = MutableStateFlow(ActiveCallUiState())
  val uiState: StateFlow<ActiveCallUiState> = _uiState.asStateFlow()

  private val _postCallSummary = MutableStateFlow<PostCallSummary?>(null)
  val postCallSummary: StateFlow<PostCallSummary?> = _postCallSummary.asStateFlow()

  private val callCallback =
    object : Call.Callback() {
      override fun onStateChanged(call: Call, state: Int) {
        updateFromCurrentCall()
      }

      override fun onDetailsChanged(call: Call, details: Call.Details) {
        updateFromCurrentCall()
      }
    }

  fun attachService(service: ObsidianInCallService) {
    serviceRef = service
  }

  fun detachService() {
    serviceRef = null
  }

  fun onCallAdded(call: Call, resolvedName: String?, resolvedPhoto: String?, simLabel: String?) {
    if (call !in calls) {
      calls += call
      call.registerCallback(callCallback)
    }
    activeCall = call
    val number = call.details?.handle?.schemeSpecificPart.orEmpty()
    val name = resolvedName?.takeIf { it.isNotBlank() } ?: call.details?.callerDisplayName.orEmpty()
    _uiState.value =
      _uiState.value.copy(
        hasCall = true,
        displayName = name.ifBlank { number },
        phoneNumber = number,
        photoUri = resolvedPhoto,
        simLabel = simLabel,
      )
    updateFromCurrentCall()
  }

  fun onCallRemoved(call: Call) {
    call.unregisterCallback(callCallback)
    calls.remove(call)
    val endedState = _uiState.value
    if (calls.isEmpty()) {
      stopTimer()
      if (endedState.phoneNumber.isNotBlank()) {
        _postCallSummary.value =
          PostCallSummary(
            displayName = endedState.displayName.takeIf { it != endedState.phoneNumber },
            number = endedState.phoneNumber,
            timestampMillis = System.currentTimeMillis(),
            durationSeconds = endedState.elapsedSeconds,
            simLabel = endedState.simLabel,
          )
      }
      activeCall = null
      _uiState.value = ActiveCallUiState()
    } else {
      activeCall = calls.last()
      updateFromCurrentCall()
    }
  }

  fun onAudioStateChanged(audioState: CallAudioState) {
    _uiState.value =
      _uiState.value.copy(
        isMuted = audioState.isMuted,
        isSpeakerOn = audioState.route == CallAudioState.ROUTE_SPEAKER,
        isBluetoothOn = audioState.route == CallAudioState.ROUTE_BLUETOOTH,
      )
  }

  fun answer() {
    activeCall?.answer(android.telecom.VideoProfile.STATE_AUDIO_ONLY)
  }

  fun rejectOrDisconnect() {
    val call = activeCall ?: return
    if (call.state == Call.STATE_RINGING) {
      call.reject(false, null)
    } else {
      call.disconnect()
    }
  }

  fun toggleMute() {
    val next = !_uiState.value.isMuted
    serviceRef?.setMuted(next)
  }

  fun toggleSpeaker() {
    val route =
      if (_uiState.value.isSpeakerOn) CallAudioState.ROUTE_EARPIECE
      else CallAudioState.ROUTE_SPEAKER
    serviceRef?.setAudioRoute(route)
  }

  fun toggleHold() {
    val call = activeCall ?: return
    if (call.state == Call.STATE_HOLDING) call.unhold() else call.hold()
  }

  fun swapCalls() {
    if (calls.size < 2) return
    val current = activeCall
    val other = calls.firstOrNull { it != current } ?: return
    current?.hold()
    other.unhold()
    activeCall = other
    updateFromCurrentCall()
  }

  fun playDtmf(digit: Char) {
    val call = activeCall ?: return
    call.playDtmfTone(digit)
    scope.launch {
      delay(140)
      call.stopDtmfTone()
    }
  }

  fun dismissPostCallSummary() {
    _postCallSummary.value = null
  }

  private fun updateFromCurrentCall() {
    val call = activeCall ?: return
    val status =
      when (call.state) {
        Call.STATE_RINGING -> ObsidianCallStatus.RINGING
        Call.STATE_DIALING -> ObsidianCallStatus.DIALING
        Call.STATE_CONNECTING -> ObsidianCallStatus.CONNECTING
        Call.STATE_ACTIVE -> ObsidianCallStatus.ACTIVE
        Call.STATE_HOLDING -> ObsidianCallStatus.HOLDING
        Call.STATE_DISCONNECTED -> ObsidianCallStatus.DISCONNECTED
        else -> ObsidianCallStatus.CONNECTING
      }

    val caps = call.details?.callCapabilities ?: 0
    val canHold = (caps and Call.Details.CAPABILITY_SUPPORT_HOLD) != 0
    val canSwap = calls.size > 1 && (caps and Call.Details.CAPABILITY_SWAP_CONFERENCE) != 0
    val connectTime = call.details?.connectTimeMillis?.takeIf { it > 0L }

    if (status == ObsidianCallStatus.ACTIVE && timerJob == null) {
      startTimer(connectTime ?: System.currentTimeMillis())
    } else if (status == ObsidianCallStatus.DISCONNECTED) {
      stopTimer()
    }

    _uiState.value =
      _uiState.value.copy(
        hasCall = true,
        status = status,
        connectedAtMillis = connectTime ?: _uiState.value.connectedAtMillis,
        canHold = canHold,
        canSwap = canSwap,
      )
  }

  private fun startTimer(startMillis: Long) {
    timerJob?.cancel()
    timerJob =
      scope.launch {
        while (true) {
          val elapsed = ((System.currentTimeMillis() - startMillis) / 1000L).coerceAtLeast(0L)
          _uiState.value = _uiState.value.copy(elapsedSeconds = elapsed)
          delay(1000L)
        }
      }
  }

  private fun stopTimer() {
    timerJob?.cancel()
    timerJob = null
  }
}
