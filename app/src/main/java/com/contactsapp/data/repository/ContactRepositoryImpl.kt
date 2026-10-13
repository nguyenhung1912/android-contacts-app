package com.contactsapp.data.repository

import com.contactsapp.data.local.dao.ContactDao
import com.contactsapp.data.mapper.toDomain
import com.contactsapp.data.mapper.toEntity
import com.contactsapp.data.mapper.toPhoneEntities
import com.contactsapp.model.Contact
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class ContactRepositoryImpl(
    private val contactDao: ContactDao,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : ContactRepository {

    override fun getContactsStream(): Flow<List<Contact>> {
        return contactDao.getAllContactsWithPhones()
            .map { list -> list.map { it.toDomain() } }
            .flowOn(ioDispatcher)
    }

    override fun getContactById(id: Long): Flow<Contact?> {
        return contactDao.getContactWithPhonesById(id)
            .map { it?.toDomain() }
            .flowOn(ioDispatcher)
    }

    override suspend fun getContactByIdSync(id: Long): Contact? = withContext(ioDispatcher) {
        contactDao.getContactWithPhonesByIdSync(id)?.toDomain()
    }

    override fun searchContacts(query: String): Flow<List<Contact>> {
        return contactDao.searchContactsWithPhones(query)
            .map { list -> list.map { it.toDomain() } }
            .flowOn(ioDispatcher)
    }

    override suspend fun insertContact(contact: Contact): Long = withContext(ioDispatcher) {
        val contactEntity = contact.toEntity()
        val phoneEntities = contact.toPhoneEntities(contactId = 0)
        contactDao.insertContactWithPhones(contactEntity, phoneEntities)
    }

    override suspend fun updateContact(contact: Contact) = withContext(ioDispatcher) {
        val contactEntity = contact.toEntity()
        val phoneEntities = contact.toPhoneEntities(contactId = contact.id)
        contactDao.updateContactWithPhones(contactEntity, phoneEntities)
    }

    override suspend fun deleteContact(contactId: Long) = withContext(ioDispatcher) {
        contactDao.deleteContactById(contactId)
    }

    override suspend fun deleteAllContacts() = withContext(ioDispatcher) {
        contactDao.deleteAllContacts()
    }

    override suspend fun getAllContactsSync(): List<Contact> = withContext(ioDispatcher) {
        contactDao.getAllContactsWithPhonesSync().map { it.toDomain() }
    }

    override suspend fun getContactBySystemId(systemContactId: Long): Contact? = withContext(ioDispatcher) {
        contactDao.getContactBySystemId(systemContactId)?.toDomain()
    }

    override suspend fun getContactBySystemRawId(systemRawContactId: Long): Contact? = withContext(ioDispatcher) {
        contactDao.getContactBySystemRawId(systemRawContactId)?.toDomain()
    }

    override suspend fun updateSystemIds(
        contactId: Long,
        systemContactId: Long,
        systemRawContactId: Long?,
        syncStatus: String
    ) = withContext(ioDispatcher) {
        contactDao.updateSystemIds(contactId, systemContactId, systemRawContactId, syncStatus)
    }

    override suspend fun updateSyncStatus(
        contactId: Long,
        syncStatus: String
    ) = withContext(ioDispatcher) {
        contactDao.updateSyncStatus(contactId, syncStatus)
    }

    override suspend fun deleteContactBySystemId(systemContactId: Long) = withContext(ioDispatcher) {
        contactDao.deleteContactBySystemId(systemContactId)
    }
}
