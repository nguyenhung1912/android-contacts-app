package com.contactsapp.data.sync

import com.contactsapp.model.Contact
import kotlinx.coroutines.flow.StateFlow

interface ContactSyncRepository {
    val isSyncing: StateFlow<Boolean>
    val lastSyncTime: StateFlow<Long?>

    suspend fun syncAll(): SyncResult

    suspend fun syncInsertToSystem(contact: Contact): Contact

    suspend fun syncUpdateToSystem(contact: Contact): Boolean

    suspend fun syncDeleteToSystem(contact: Contact): Boolean

    fun startObservingSystemContacts()

    fun stopObservingSystemContacts()
}
