package com.contactsapp.fake

import com.contactsapp.data.sync.ContactSyncRepository
import com.contactsapp.data.sync.SyncResult
import com.contactsapp.model.Contact
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class FakeContactSyncRepository(
    var syncResultToReturn: SyncResult = SyncResult.Success(importedCount = 0, exportedCount = 0, updatedCount = 0, deletedCount = 0),
    private val fakeRepo: FakeContactRepository? = null
) : ContactSyncRepository {

    private val _isSyncing = MutableStateFlow(false)
    override val isSyncing: StateFlow<Boolean> = _isSyncing

    var insertedContacts = mutableListOf<Contact>()
    var updatedContacts = mutableListOf<Contact>()
    var deletedContacts = mutableListOf<Contact>()
    var observeStarted = false

    override suspend fun syncAll(): SyncResult {
        return syncResultToReturn
    }

    override suspend fun syncInsertToSystem(contact: Contact): Contact {
        insertedContacts.add(contact)
        val id = fakeRepo?.insertContact(contact) ?: (contact.id)
        return contact.copy(id = id)
    }

    override suspend fun syncUpdateToSystem(contact: Contact): Boolean {
        updatedContacts.add(contact)
        fakeRepo?.updateContact(contact)
        return true
    }

    override suspend fun syncDeleteToSystem(contact: Contact): Boolean {
        deletedContacts.add(contact)
        fakeRepo?.deleteContact(contact.id)
        return true
    }

    override fun startObservingSystemContacts() {
        observeStarted = true
    }
}
