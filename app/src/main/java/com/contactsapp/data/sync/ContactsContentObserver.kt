package com.contactsapp.data.sync

import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class ContactsContentObserver(
    private val scope: CoroutineScope,
    private val debounceDelayMs: Long = 1200L,
    private val onContactsChanged: suspend () -> Unit,
    handler: Handler? = try { Handler(Looper.getMainLooper()) } catch (_: Exception) { null }
) : ContentObserver(handler) {

    private var debounceJob: Job? = null

    @Volatile
    var isSuppressed: Boolean = false

    override fun onChange(selfChange: Boolean) {
        onChange(selfChange, null)
    }

    override fun onChange(selfChange: Boolean, uri: Uri?) {
        super.onChange(selfChange, uri)
        if (isSuppressed) return

        debounceJob?.cancel()
        debounceJob = scope.launch {
            delay(debounceDelayMs)
            if (!isSuppressed) {
                onContactsChanged()
            }
        }
    }
}
