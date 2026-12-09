package com.rophone.dialer.data

import android.telecom.PhoneAccountHandle

 data class ContactItem(
    val id: String,
    val name: String,
    val number: String,
    val photoUri: String?,
    val starred: Boolean
)

data class CallLogItem(
    val id: String,
    val number: String,
    val cachedName: String?,
    val type: Int,
    val dateMillis: Long,
    val durationSeconds: Long
)

data class SimOption(
    val handle: PhoneAccountHandle,
    val label: String
)

enum class CallFilter { ALL, MISSED, INCOMING, OUTGOING }

enum class HomeTab { RECENTS, CONTACTS, KEYPAD, FAVORITES }
