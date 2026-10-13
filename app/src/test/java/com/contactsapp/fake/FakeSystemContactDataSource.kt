package com.contactsapp.fake

import com.contactsapp.data.system.SystemContactDataSource
import com.contactsapp.model.Contact
import com.contactsapp.model.SyncStatus

/**
 * Fake implementation của SystemContactDataSource để phục vụ test độc lập
 * không phụ thuộc vào thiết bị thật hay Android ContentResolver.
 */
class FakeSystemContactDataSource : SystemContactDataSource {
    private val contacts = mutableListOf<Contact>()
    private var idSequence = 1000L
    var permissionGranted = true
    var shouldFailInsert = false

    override fun hasPermissions(): Boolean = permissionGranted

    override suspend fun readAllSystemContacts(): List<Contact> {
        if (!hasPermissions()) return emptyList()
        return contacts.toList()
    }

    override suspend fun insertSystemContact(contact: Contact): Pair<Long, Long>? {
        if (!hasPermissions() || shouldFailInsert) return null
        val contactId = idSequence++
        val rawId = idSequence++
        val saved = contact.copy(
            systemContactId = contactId,
            systemRawContactId = rawId,
            syncStatus = SyncStatus.SYNCED
        )
        contacts.add(saved)
        return Pair(contactId, rawId)
    }

    override suspend fun updateSystemContact(contact: Contact): Boolean {
        if (!hasPermissions()) return false
        val index = contacts.indexOfFirst { it.systemContactId == contact.systemContactId }
        if (index >= 0) {
            contacts[index] = contact.copy(syncStatus = SyncStatus.SYNCED)
            return true
        }
        return false
    }

    override suspend fun deleteSystemContact(systemContactId: Long?, systemRawContactId: Long?): Boolean {
        if (!hasPermissions()) return false
        if (systemContactId == null && systemRawContactId == null) return false
        return contacts.removeIf {
            (systemContactId != null && it.systemContactId == systemContactId) ||
            (systemRawContactId != null && it.systemRawContactId == systemRawContactId)
        }
    }
}
