package com.rophone.dialer.telecom

import android.telecom.Call
import android.telecom.CallScreeningService
import com.rophone.dialer.data.PhoneRepository

class ROPhoneScreeningService : CallScreeningService() {
    override fun onScreenCall(callDetails: Call.Details) {
        val number = callDetails.handle?.schemeSpecificPart.orEmpty()
        val incoming = callDetails.callDirection == Call.Details.DIRECTION_INCOMING
        val blocked = incoming && PhoneRepository(this).isBlocked(number)

        val response = CallResponse.Builder()
            .setDisallowCall(blocked)
            .setRejectCall(blocked)
            .setSkipCallLog(false)
            .setSkipNotification(false)
            .build()
        respondToCall(callDetails, response)
    }
}
