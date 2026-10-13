package com.contactsapp.data.repository

import com.contactsapp.model.Contact
import kotlinx.coroutines.flow.Flow

interface ContactRepository {
    fun getContactsStream(): Flow<List<Contact>>
    fun getContactById(id: Long): Flow<Contact?>
    suspend fun getContactByIdSync(id: Long): Contact?
    fun searchContacts(query: String): Flow<List<Contact>>
    suspend fun insertContact(contact: Contact): Long
    suspend fun updateContact(contact: Contact)
    suspend fun deleteContact(contactId: Long)
    suspend fun deleteAllContacts()
    suspend fun getAllContactsSync(): List<Contact>
    suspend fun getContactBySystemId(systemContactId: Long): Contact?
    suspend fun getContactBySystemRawId(systemRawContactId: Long): Contact?
    suspend fun updateSystemIds(
        contactId: Long,
        systemContactId: Long,
        systemRawContactId: Long?,
        syncStatus: String = "SYNCED"
    )
    suspend fun updateSyncStatus(contactId: Long, syncStatus: String)
    suspend fun deleteContactBySystemId(systemContactId: Long)
}
