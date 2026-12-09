package com.rophone.dialer.telecom

import android.telecom.Call
import android.telecom.InCallService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

object PhoneCallStore {
    private val _currentCall = MutableStateFlow<Call?>(null)
    val currentCall = _currentCall.asStateFlow()
    private val callUiRevision = CallUiRevision()
    val callRevision = callUiRevision.updates

    @Volatile
    private var service: InCallService? = null

    fun attach(service: InCallService) {
        this.service = service
    }

    fun detach(service: InCallService) {
        if (this.service === service) this.service = null
    }

    fun update(call: Call?) {
        _currentCall.value = call
        callUiRevision.notifyChanged()
    }

    fun setMuted(muted: Boolean) {
        service?.setMuted(muted)
    }

    @Suppress("DEPRECATION")
    fun setSpeaker(enabled: Boolean) {
        service?.setAudioRoute(
            if (enabled) android.telecom.CallAudioState.ROUTE_SPEAKER
            else android.telecom.CallAudioState.ROUTE_EARPIECE
        )
    }
}
