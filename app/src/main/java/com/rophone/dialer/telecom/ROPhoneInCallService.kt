package com.rophone.dialer.telecom

import android.content.Intent
import android.telecom.Call
import android.telecom.InCallService
import com.rophone.dialer.ui.CallActivity
import com.rophone.dialer.data.PhoneRepository

class ROPhoneInCallService : InCallService() {
    private val callbacks = mutableMapOf<Call, Call.Callback>()

    override fun onCreate() {
        super.onCreate()
        PhoneCallStore.attach(this)
    }

    override fun onCallAdded(call: Call) {
        super.onCallAdded(call)
        val incomingNumber = call.details.handle?.schemeSpecificPart.orEmpty()
        if (call.state == Call.STATE_RINGING && PhoneRepository(this).isBlocked(incomingNumber)) {
            // Fallback blocking path for numbers delivered to the default dialer, including saved contacts.
            call.reject(false, null)
            return
        }
        val callback = object : Call.Callback() {
            override fun onStateChanged(call: Call, state: Int) {
                PhoneCallStore.update(call)
            }

            override fun onDetailsChanged(call: Call, details: Call.Details) {
                PhoneCallStore.update(call)
            }
        }
        callbacks[call] = callback
        call.registerCallback(callback)
        PhoneCallStore.update(call)

        val activityIntent = Intent(this, CallActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        try {
            startActivity(activityIntent)
        } catch (_: Exception) {
            // Telecom remains in control of the call; the system call notification can still reopen the UI.
        }
    }

    override fun onCallRemoved(call: Call) {
        callbacks.remove(call)?.let { call.unregisterCallback(it) }
        if (PhoneCallStore.currentCall.value === call) {
            PhoneCallStore.update(calls.lastOrNull())
        }
        super.onCallRemoved(call)
    }

    override fun onDestroy() {
        callbacks.forEach { (call, callback) -> call.unregisterCallback(callback) }
        callbacks.clear()
        PhoneCallStore.detach(this)
        super.onDestroy()
    }
}
