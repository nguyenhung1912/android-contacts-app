package com.contactsapp.viewmodel

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import com.contactsapp.data.repository.ContactRepository
import com.contactsapp.model.Contact
import com.contactsapp.model.PhoneNumberItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class FakeContactRepository : ContactRepository {
    val contactsFlow = MutableStateFlow<List<Contact>>(emptyList())

    override fun getContactsStream(): Flow<List<Contact>> = contactsFlow

    override fun getContactById(id: Long): Flow<Contact?> {
        return contactsFlow.map { list -> list.find { c -> c.id == id } }
    }

    override suspend fun getContactByIdSync(id: Long): Contact? {
        return contactsFlow.value.find { it.id == id }
    }

    override fun searchContacts(query: String): Flow<List<Contact>> {
        return contactsFlow.map { list ->
            list.filter { c ->
                c.name.contains(query, ignoreCase = true) ||
                c.phoneNumbers.any { it.number.contains(query, ignoreCase = true) }
            }
        }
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

    override suspend fun deleteAllContacts() {
        contactsFlow.value = emptyList()
    }

    override suspend fun getAllContactsSync(): List<Contact> = contactsFlow.value

    override suspend fun getContactBySystemId(systemContactId: Long): Contact? {
        return contactsFlow.value.find { it.systemContactId == systemContactId }
    }

    override suspend fun getContactBySystemRawId(systemRawContactId: Long): Contact? {
        return contactsFlow.value.find { it.systemRawContactId == systemRawContactId }
    }

    override suspend fun updateSystemIds(
        contactId: Long,
        systemContactId: Long,
        systemRawContactId: Long?,
        syncStatus: String
    ) {
        val status = try {
            com.contactsapp.model.SyncStatus.valueOf(syncStatus)
        } catch (_: Exception) {
            com.contactsapp.model.SyncStatus.SYNCED
        }
        contactsFlow.value = contactsFlow.value.map {
            if (it.id == contactId) it.copy(
                systemContactId = systemContactId,
                systemRawContactId = systemRawContactId,
                syncStatus = status
            ) else it
        }
    }

    override suspend fun updateSyncStatus(contactId: Long, syncStatus: String) {
        val status = try {
            com.contactsapp.model.SyncStatus.valueOf(syncStatus)
        } catch (_: Exception) {
            com.contactsapp.model.SyncStatus.SYNCED
        }
        contactsFlow.value = contactsFlow.value.map {
            if (it.id == contactId) it.copy(syncStatus = status) else it
        }
    }

    override suspend fun deleteContactBySystemId(systemContactId: Long) {
        contactsFlow.value = contactsFlow.value.filter { it.systemContactId != systemContactId }
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class ContactViewModelTest {

    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var fakeRepository: FakeContactRepository
    private lateinit var viewModel: ContactViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakeRepository = FakeContactRepository()
        viewModel = ContactViewModel(fakeRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun addContact_insertsIntoRepository_andTriggersUiEventLiveData() = runTest(testDispatcher) {
        viewModel.addContact(
            name = "Trần Tuấn",
            phoneNumbers = listOf(PhoneNumberItem(number = "0911222333", isPrimary = true))
        )
        testDispatcher.scheduler.advanceUntilIdle()

        // 1. Kiểm tra dữ liệu được thêm vào repository
        assertEquals(1, fakeRepository.contactsFlow.value.size)
        assertEquals("Trần Tuấn", fakeRepository.contactsFlow.value[0].name)

        // 2. Kiểm tra LiveData uiEvent được cập nhật
        val event = viewModel.uiEvent.value
        assertNotNull(event)
        assertTrue(event is ContactUiEvent.ShowToast)
        assertEquals("Đã thêm liên hệ \"Trần Tuấn\"", (event as ContactUiEvent.ShowToast).message)
    }

    @Test
    fun filteredContacts_filtersByName_andByAnySubPhoneNumber() = runTest(testDispatcher) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.contacts.collect {} }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.filteredContacts.collect {} }

        fakeRepository.contactsFlow.value = listOf(
            Contact(
                id = 1L,
                name = "Nguyễn An",
                phoneNumbers = listOf(PhoneNumberItem(number = "0901111111", isPrimary = true))
            ),
            Contact(
                id = 2L,
                name = "Lê Bình",
                phoneNumbers = listOf(
                    PhoneNumberItem(number = "0902222222", isPrimary = true),
                    PhoneNumberItem(number = "0243999888", label = "Công ty", isPrimary = false)
                )
            )
        )
        testDispatcher.scheduler.advanceUntilIdle()

        // Lọc theo tên
        viewModel.updateSearchQuery("An")
        testDispatcher.scheduler.advanceUntilIdle()
        var filtered = viewModel.filteredContacts.value
        assertEquals(1, filtered.size)
        assertEquals("Nguyễn An", filtered[0].name)

        // Lọc theo số điện thoại phụ của Bình
        viewModel.updateSearchQuery("999888")
        testDispatcher.scheduler.advanceUntilIdle()
        filtered = viewModel.filteredContacts.value
        assertEquals(1, filtered.size)
        assertEquals("Lê Bình", filtered[0].name)
    }

    @Test
    fun sortOrder_sortsContactsAZ_and_ZA_correctly() = runTest(testDispatcher) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.contacts.collect {} }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.filteredContacts.collect {} }

        fakeRepository.contactsFlow.value = listOf(
            Contact(id = 1L, name = "Đỗ Cường", phoneNumbers = listOf(PhoneNumberItem(number = "01"))),
            Contact(id = 2L, name = "An Nhiên", phoneNumbers = listOf(PhoneNumberItem(number = "02"))),
            Contact(id = 3L, name = "Bảo Long", phoneNumbers = listOf(PhoneNumberItem(number = "03")))
        )
        testDispatcher.scheduler.advanceUntilIdle()

        // Mặc định là A-Z
        viewModel.sortContactsAZ()
        testDispatcher.scheduler.advanceUntilIdle()
        val listAZ = viewModel.filteredContacts.value
        assertEquals("An Nhiên", listAZ[0].name)
        assertEquals("Bảo Long", listAZ[1].name)
        assertEquals("Đỗ Cường", listAZ[2].name)

        // Sắp xếp Z-A
        viewModel.sortContactsZA()
        testDispatcher.scheduler.advanceUntilIdle()
        val listZA = viewModel.filteredContacts.value
        assertEquals("Đỗ Cường", listZA[0].name)
        assertEquals("Bảo Long", listZA[1].name)
        assertEquals("An Nhiên", listZA[2].name)
    }

    @Test
    fun deleteContact_removesFromRepository_andNotifiesLiveData() = runTest(testDispatcher) {
        val contact = Contact(
            id = 5L,
            name = "Người cần xóa",
            phoneNumbers = listOf(PhoneNumberItem(number = "0999"))
        )
        fakeRepository.contactsFlow.value = listOf(contact)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.deleteContact(contact)
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(fakeRepository.contactsFlow.value.isEmpty())
        val event = viewModel.uiEvent.value
        assertTrue(event is ContactUiEvent.ShowToast)
        assertEquals("Đã xóa \"Người cần xóa\"", (event as ContactUiEvent.ShowToast).message)
    }

    @Test
    fun syncContacts_invokesSyncRepository_andTriggersUiEvent() = runTest(testDispatcher) {
        val fakeSyncRepo = object : com.contactsapp.data.sync.ContactSyncRepository {
            val _syncing = MutableStateFlow(false)
            override val isSyncing: StateFlow<Boolean> = _syncing
            override val lastSyncTime: StateFlow<Long?> = MutableStateFlow(null)

            override suspend fun syncAll(): com.contactsapp.data.sync.SyncResult {
                return com.contactsapp.data.sync.SyncResult.Success(importedCount = 2, exportedCount = 1, updatedCount = 0, deletedCount = 0)
            }
            override suspend fun syncInsertToSystem(contact: Contact): Contact = contact
            override suspend fun syncUpdateToSystem(contact: Contact): Boolean = true
            override suspend fun syncDeleteToSystem(contact: Contact): Boolean = true
            override fun startObservingSystemContacts() {}
            override fun stopObservingSystemContacts() {}
        }

        val syncViewModel = ContactViewModel(fakeRepository, fakeSyncRepo)
        var callbackInvoked = false
        syncViewModel.syncContacts { callbackInvoked = true }
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(callbackInvoked)
        val event = syncViewModel.uiEvent.value
        assertNotNull(event)
        assertTrue(event is ContactUiEvent.ShowToast)
        assertTrue((event as ContactUiEvent.ShowToast).message.contains("+2 nhập"))
    }
}
