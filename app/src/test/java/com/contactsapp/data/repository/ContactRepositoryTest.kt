package com.contactsapp.data.repository

import com.contactsapp.data.local.dao.ContactDao
import com.contactsapp.data.local.entity.ContactEntity
import com.contactsapp.data.local.entity.PhoneNumberEntity
import com.contactsapp.data.local.relation.ContactWithPhoneNumbers
import com.contactsapp.model.Contact
import com.contactsapp.model.PhoneNumberItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

/**
 * Fake implementation của ContactDao để unit test ContactRepository logic
 * mô phỏng chính xác hành vi của Room SQLite và Foreign Key CASCADE.
 */
class FakeContactDao : ContactDao {
    private val contactsMap = mutableMapOf<Long, ContactEntity>()
    private val phonesMap = mutableMapOf<Long, PhoneNumberEntity>()
    private val dataFlow = MutableStateFlow<List<ContactWithPhoneNumbers>>(emptyList())
    private var contactIdSeq = 1L
    private var phoneIdSeq = 1L

    private fun notifyDataChanged() {
        val list = contactsMap.values.map { contact ->
            val phones = phonesMap.values.filter { it.contactId == contact.id }
            ContactWithPhoneNumbers(contact = contact, phoneNumbers = phones)
        }
        dataFlow.value = list
    }

    override fun getAllContactsWithPhones(): Flow<List<ContactWithPhoneNumbers>> = dataFlow

    override fun getContactWithPhonesById(contactId: Long): Flow<ContactWithPhoneNumbers?> {
        return dataFlow.map { list -> list.find { it.contact.id == contactId } }
    }

    override suspend fun getContactWithPhonesByIdSync(contactId: Long): ContactWithPhoneNumbers? {
        val contact = contactsMap[contactId] ?: return null
        val phones = phonesMap.values.filter { it.contactId == contactId }
        return ContactWithPhoneNumbers(contact = contact, phoneNumbers = phones)
    }

    override fun searchContactsWithPhones(query: String): Flow<List<ContactWithPhoneNumbers>> {
        return dataFlow.map { list ->
            list.filter { item ->
                item.contact.name.contains(query, ignoreCase = true) ||
                item.phoneNumbers.any { it.number.contains(query, ignoreCase = true) }
            }
        }
    }

    override suspend fun insertContact(contact: ContactEntity): Long {
        val id = if (contact.id == 0L) contactIdSeq++ else contact.id
        contactsMap[id] = contact.copy(id = id)
        notifyDataChanged()
        return id
    }

    override suspend fun insertPhoneNumbers(phoneNumbers: List<PhoneNumberEntity>): List<Long> {
        val ids = mutableListOf<Long>()
        phoneNumbers.forEach { phone ->
            val id = if (phone.id == 0L) phoneIdSeq++ else phone.id
            phonesMap[id] = phone.copy(id = id)
            ids.add(id)
        }
        notifyDataChanged()
        return ids
    }

    override suspend fun updateContact(contact: ContactEntity) {
        contactsMap[contact.id] = contact
        notifyDataChanged()
    }

    override suspend fun deleteContact(contact: ContactEntity) {
        deleteContactById(contact.id)
    }

    override suspend fun deleteContactById(contactId: Long) {
        contactsMap.remove(contactId)
        // Mô phỏng Foreign Key ON DELETE CASCADE của Room:
        phonesMap.entries.removeIf { it.value.contactId == contactId }
        notifyDataChanged()
    }

    override suspend fun deleteAllContacts() {
        contactsMap.clear()
        phonesMap.clear()
        notifyDataChanged()
    }

    override suspend fun deletePhoneNumbersByContactId(contactId: Long) {
        phonesMap.entries.removeIf { it.value.contactId == contactId }
        notifyDataChanged()
    }

    override suspend fun getAllContactsWithPhonesSync(): List<ContactWithPhoneNumbers> {
        return contactsMap.values.map { contact ->
            val phones = phonesMap.values.filter { it.contactId == contact.id }
            ContactWithPhoneNumbers(contact = contact, phoneNumbers = phones)
        }
    }

    override suspend fun getContactBySystemId(systemContactId: Long): ContactWithPhoneNumbers? {
        val contact = contactsMap.values.find { it.systemContactId == systemContactId } ?: return null
        val phones = phonesMap.values.filter { it.contactId == contact.id }
        return ContactWithPhoneNumbers(contact = contact, phoneNumbers = phones)
    }

    override suspend fun getContactBySystemRawId(systemRawContactId: Long): ContactWithPhoneNumbers? {
        val contact = contactsMap.values.find { it.systemRawContactId == systemRawContactId } ?: return null
        val phones = phonesMap.values.filter { it.contactId == contact.id }
        return ContactWithPhoneNumbers(contact = contact, phoneNumbers = phones)
    }

    override suspend fun updateSystemIds(
        contactId: Long,
        systemContactId: Long,
        systemRawContactId: Long?,
        syncStatus: String,
        lastModified: Long
    ) {
        val contact = contactsMap[contactId] ?: return
        contactsMap[contactId] = contact.copy(
            systemContactId = systemContactId,
            systemRawContactId = systemRawContactId,
            syncStatus = syncStatus,
            lastModified = lastModified
        )
        notifyDataChanged()
    }

    override suspend fun updateSyncStatus(
        contactId: Long,
        syncStatus: String,
        lastModified: Long
    ) {
        val contact = contactsMap[contactId] ?: return
        contactsMap[contactId] = contact.copy(
            syncStatus = syncStatus,
            lastModified = lastModified
        )
        notifyDataChanged()
    }

    override suspend fun deleteContactBySystemId(systemContactId: Long) {
        val contact = contactsMap.values.find { it.systemContactId == systemContactId } ?: return
        deleteContactById(contact.id)
    }

    // Tiện ích kiểm tra nội bộ trong test
    fun getPhoneCount(): Int = phonesMap.size
}

class ContactRepositoryTest {

    private lateinit var fakeDao: FakeContactDao
    private lateinit var repository: ContactRepository
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        fakeDao = FakeContactDao()
        repository = ContactRepositoryImpl(fakeDao, testDispatcher)
    }

    @Test
    fun insertContact_withMultiplePhoneNumbers_savesCorrectly() = runTest(testDispatcher) {
        val newContact = Contact(
            name = "Nguyễn Văn Hưng",
            email = "hung@test.com",
            phoneNumbers = listOf(
                PhoneNumberItem(number = "0909000111", label = "Di động", isPrimary = true),
                PhoneNumberItem(number = "0243111222", label = "Công việc", isPrimary = false)
            )
        )

        val id = repository.insertContact(newContact)
        assertTrue(id > 0)

        val contacts = repository.getContactsStream().first()
        assertEquals(1, contacts.size)
        assertEquals("Nguyễn Văn Hưng", contacts[0].name)
        assertEquals(2, contacts[0].phoneNumbers.size)
        assertEquals("0909000111", contacts[0].phoneNumber)
    }

    @Test
    fun cascadeDelete_deletesContactAndAllAssociatedPhoneNumbers() = runTest(testDispatcher) {
        val contact = Contact(
            name = "Người cần xóa",
            phoneNumbers = listOf(
                PhoneNumberItem(number = "0111", isPrimary = true),
                PhoneNumberItem(number = "0222", isPrimary = false),
                PhoneNumberItem(number = "0333", isPrimary = false)
            )
        )
        val id = repository.insertContact(contact)
        assertEquals(3, fakeDao.getPhoneCount())

        // Thực hiện xóa Contact
        repository.deleteContact(id)

        // Kiểm tra contact đã xóa khỏi stream
        val contacts = repository.getContactsStream().first()
        assertTrue(contacts.isEmpty())

        // Kiểm tra Cascade: Cả 3 số điện thoại liên quan đều đã bị xóa sạch khỏi bảng phone_numbers
        assertEquals(0, fakeDao.getPhoneCount())
    }

    @Test
    fun updateContact_replacesOldPhoneNumbersWithNewOnes() = runTest(testDispatcher) {
        val original = Contact(
            name = "Lê Lan",
            phoneNumbers = listOf(
                PhoneNumberItem(number = "0900000001", isPrimary = true),
                PhoneNumberItem(number = "0900000002", isPrimary = false)
            )
        )
        val id = repository.insertContact(original)

        // Cập nhật: Đổi tên và thay bằng 1 số điện thoại mới duy nhất
        val updated = Contact(
            id = id,
            name = "Lê Lan Hương",
            phoneNumbers = listOf(
                PhoneNumberItem(number = "0988888888", label = "Di động mới", isPrimary = true)
            )
        )
        repository.updateContact(updated)

        val result = repository.getContactById(id).first()
        assertNotNull(result)
        assertEquals("Lê Lan Hương", result!!.name)
        assertEquals(1, result.phoneNumbers.size)
        assertEquals("0988888888", result.phoneNumbers[0].number)
        assertEquals(1, fakeDao.getPhoneCount())
    }

    @Test
    fun searchContacts_findsByContactName_orByAnySubPhoneNumber() = runTest(testDispatcher) {
        repository.insertContact(
            Contact(
                name = "Vũ Quang Hải",
                phoneNumbers = listOf(PhoneNumberItem(number = "0911223344", isPrimary = true))
            )
        )
        repository.insertContact(
            Contact(
                name = "Trần Thị Mai",
                phoneNumbers = listOf(
                    PhoneNumberItem(number = "0988000111", isPrimary = true),
                    PhoneNumberItem(number = "0243555999", label = "Công ty", isPrimary = false)
                )
            )
        )

        // 1. Tìm theo tên
        val searchByName = repository.searchContacts("Hải").first()
        assertEquals(1, searchByName.size)
        assertEquals("Vũ Quang Hải", searchByName[0].name)

        // 2. Tìm theo số điện thoại phụ của Mai (0243555999)
        val searchBySubPhone = repository.searchContacts("555999").first()
        assertEquals(1, searchBySubPhone.size)
        assertEquals("Trần Thị Mai", searchBySubPhone[0].name)
    }

    @Test
    fun syncMethods_updateAndRetrieveBySystemContactId() = runTest(testDispatcher) {
        val contact = Contact(
            name = "Trần Sync",
            phoneNumbers = listOf(PhoneNumberItem(number = "0988776655", isPrimary = true))
        )
        val id = repository.insertContact(contact)
        repository.updateSystemIds(
            contactId = id,
            systemContactId = 777L,
            systemRawContactId = 888L,
            syncStatus = "SYNCED"
        )

        val retrieved = repository.getContactBySystemId(777L)
        assertNotNull(retrieved)
        assertEquals(id, retrieved?.id)
        assertEquals("Trần Sync", retrieved?.name)
        assertEquals(777L, retrieved?.systemContactId)
        assertEquals(888L, retrieved?.systemRawContactId)

        // Test đồng bộ tất cả
        val allSync = repository.getAllContactsSync()
        assertEquals(1, allSync.size)
        assertEquals(777L, allSync[0].systemContactId)

        // Test xóa theo system id
        repository.deleteContactBySystemId(777L)
        assertNull(repository.getContactBySystemId(777L))
        assertTrue(repository.getAllContactsSync().isEmpty())
    }
}
