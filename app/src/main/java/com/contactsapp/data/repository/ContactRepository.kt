package com.contactsapp.data.repository

import com.contactsapp.model.Contact
import com.contactsapp.model.SyncStatus
import kotlinx.coroutines.flow.Flow

interface ContactRepository {
    fun getContactsStream(): Flow<List<Contact>>
    fun getContactById(id: Long): Flow<Contact?>
    suspend fun getContactByIdSync(id: Long): Contact?
    suspend fun insertContact(contact: Contact): Long
    suspend fun updateContact(contact: Contact)
    suspend fun deleteContact(contactId: Long)
    suspend fun getAllContactsSync(): List<Contact>
    suspend fun updateSystemIds(
        contactId: Long,
        systemContactId: Long,
        systemRawContactId: Long?,
        syncStatus: SyncStatus = SyncStatus.SYNCED
    )
    suspend fun updateSyncStatus(contactId: Long, syncStatus: SyncStatus)
}
