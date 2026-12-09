package com.rophone.dialer.telecom

import android.content.Intent
import android.os.Build
import android.telecom.Call
import android.telecom.InCallService
import android.telecom.TelecomManager
import android.provider.CallLog
import com.rophone.dialer.data.LocalCallHistory
import com.rophone.dialer.data.PhoneRepository
import com.rophone.dialer.ui.CallActivity
import java.util.UUID

class ROPhoneInCallService : InCallService() {
    private val callbacks = mutableMapOf<Call, Call.Callback>()
    private val sessions = mutableMapOf<Call, CallSession>()
    private lateinit var history: LocalCallHistory

    private data class CallSession(
        val id: String,
        val number: String,
        val name: String?,
        val incoming: Boolean,
        val createdAt: Long,
        var connectedAt: Long = 0L
    )

    override fun onCreate() {
        super.onCreate()
        history = LocalCallHistory(applicationContext)
        PhoneCallStore.attach(this)
    }

    override fun onCallAdded(call: Call) {
        super.onCallAdded(call)

        val details = call.details
        val number = details.handle?.schemeSpecificPart.orEmpty()
        val incoming = details.callDirection == Call.Details.DIRECTION_INCOMING ||
            (details.callDirection == Call.Details.DIRECTION_UNKNOWN && call.state == Call.STATE_RINGING)
        val type = if (incoming) CallLog.Calls.INCOMING_TYPE else CallLog.Calls.OUTGOING_TYPE
        val createdAt = details.creationTimeMillis.takeIf { it > 0L } ?: System.currentTimeMillis()
        val displayName = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            details.contactDisplayName ?: details.callerDisplayName
        } else {
            details.callerDisplayName
        }
        val callId = UUID.randomUUID().toString()
        val session = CallSession(callId, number, displayName, incoming, createdAt)

        val connectedAt = details.connectTimeMillis
        if (connectedAt > 0L) session.connectedAt = connectedAt
        sessions[call] = session
        history.addStartedCall(callId, number, displayName, type, createdAt)

        val callback = object : Call.Callback() {
            override fun onStateChanged(call: Call, state: Int) {
                val tracked = sessions[call]
                if (tracked != null && state == Call.STATE_ACTIVE && tracked.connectedAt == 0L) {
                    tracked.connectedAt = call.details.connectTimeMillis.takeIf { it > 0L } ?: System.currentTimeMillis()
                }
                PhoneCallStore.update(call)
            }

            override fun onDetailsChanged(call: Call, details: Call.Details) {
                val tracked = sessions[call]
                if (tracked != null && tracked.connectedAt == 0L && details.connectTimeMillis > 0L) {
                    tracked.connectedAt = details.connectTimeMillis
                }
                PhoneCallStore.update(call)
            }
        }
        callbacks[call] = callback
        call.registerCallback(callback)
        PhoneCallStore.update(call)

        if (call.state == Call.STATE_RINGING && PhoneRepository(this).isBlocked(number)) {
            call.reject(false, null)
            return
        }

        val activityIntent = Intent(this, CallActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        try {
            startActivity(activityIntent)
        } catch (_: Exception) {
            // Telecom retains the call; its in-call notification can still reopen ROPhone.
        }
    }

    override fun onCallRemoved(call: Call) {
        val session = sessions.remove(call)
        if (session != null) {
            val connectedAt = session.connectedAt.takeIf { it > 0L }
                ?: call.details.connectTimeMillis.takeIf { it > 0L }
                ?: 0L
            val wasConnected = connectedAt > 0L
            val finalType = when {
                session.incoming && !wasConnected -> CallLog.Calls.MISSED_TYPE
                session.incoming -> CallLog.Calls.INCOMING_TYPE
                else -> CallLog.Calls.OUTGOING_TYPE
            }
            val duration = if (wasConnected) {
                ((System.currentTimeMillis() - connectedAt) / 1000L).coerceAtLeast(0L)
            } else 0L
            history.finishCall(session.id, finalType, duration)
        }

        callbacks.remove(call)?.let { call.unregisterCallback(it) }
        if (PhoneCallStore.currentCall.value === call) {
            PhoneCallStore.update(calls.lastOrNull())
        }
        super.onCallRemoved(call)
    }

    override fun onDestroy() {
        callbacks.forEach { (call, callback) -> call.unregisterCallback(callback) }
        callbacks.clear()
        sessions.clear()
        PhoneCallStore.detach(this)
        super.onDestroy()
    }
}
