package com.contactsapp.fake

import com.contactsapp.data.repository.ContactRepository
import com.contactsapp.model.Contact
import com.contactsapp.model.SyncStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakeContactRepository : ContactRepository {
    val contactsFlow = MutableStateFlow<List<Contact>>(emptyList())

    override fun getContactsStream(): Flow<List<Contact>> = contactsFlow

    override fun getContactById(id: Long): Flow<Contact?> {
        return contactsFlow.map { list -> list.find { c -> c.id == id } }
    }

    override suspend fun getContactByIdSync(id: Long): Contact? {
        return contactsFlow.value.find { it.id == id }
    }

    override suspend fun insertContact(contact: Contact): Long {
        val nextId = (contactsFlow.value.maxOfOrNull { it.id } ?: 0L) + 1L
        val saved = contact.copy(id = nextId)
        contactsFlow.value = contactsFlow.value + saved
        return nextId
    }

    override suspend fun updateContact(contact: Contact) {
        contactsFlow.value = contactsFlow.value.map { if (it.id == contact.id) contact else it }
    }

    override suspend fun deleteContact(contactId: Long) {
        contactsFlow.value = contactsFlow.value.filter { it.id != contactId }
    }

    override suspend fun getAllContactsSync(): List<Contact> = contactsFlow.value

    override suspend fun updateSystemIds(
        contactId: Long,
        systemContactId: Long,
        systemRawContactId: Long?,
        syncStatus: SyncStatus
    ) {
        contactsFlow.value = contactsFlow.value.map {
            if (it.id == contactId) it.copy(
                systemContactId = systemContactId,
                systemRawContactId = systemRawContactId,
                syncStatus = syncStatus
            ) else it
        }
    }

    override suspend fun updateSyncStatus(contactId: Long, syncStatus: SyncStatus) {
        contactsFlow.value = contactsFlow.value.map {
            if (it.id == contactId) it.copy(syncStatus = syncStatus) else it
        }
    }
}
