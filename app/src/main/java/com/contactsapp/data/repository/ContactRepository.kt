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
}
