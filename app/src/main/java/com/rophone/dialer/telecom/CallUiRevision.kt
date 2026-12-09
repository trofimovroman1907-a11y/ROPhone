package com.rophone.dialer.telecom

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

internal class CallUiRevision {
    private val _updates = MutableStateFlow(0L)
    val updates = _updates.asStateFlow()

    fun notifyChanged() {
        _updates.value = _updates.value + 1L
    }
}
