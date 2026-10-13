package com.contactsapp.data.system

import com.contactsapp.model.Contact

interface SystemContactDataSource {
    fun hasPermissions(): Boolean

    suspend fun readAllSystemContacts(): List<Contact>

    suspend fun insertSystemContact(contact: Contact): Pair<Long, Long>?

    suspend fun updateSystemContact(contact: Contact): Boolean

    suspend fun deleteSystemContact(systemContactId: Long?, systemRawContactId: Long?): Boolean
}
