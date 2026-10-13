package com.contactsapp.viewmodel

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import com.contactsapp.fake.FakeContactRepository
import com.contactsapp.fake.FakeContactSyncRepository
import com.contactsapp.model.Contact
import com.contactsapp.model.PhoneNumberItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ContactFormViewModelTest {

    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var fakeRepository: FakeContactRepository
    private lateinit var fakeSyncRepository: FakeContactSyncRepository
    private lateinit var viewModel: ContactFormViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakeRepository = FakeContactRepository()
        fakeSyncRepository = FakeContactSyncRepository(fakeRepo = fakeRepository)
        viewModel = ContactFormViewModel(fakeRepository, fakeSyncRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun addContact_insertsIntoRepository_andTriggersUiEventLiveData() = runTest(testDispatcher) {
        var callbackCalled = false
        viewModel.addContact(
            name = "Trần Tuấn",
            phoneNumbers = listOf(PhoneNumberItem(number = "0911222333", isPrimary = true)),
            email = "tuan@example.com"
        ) {
            callbackCalled = true
        }
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(callbackCalled)
        assertEquals(1, fakeRepository.contactsFlow.value.size)
        assertEquals("Trần Tuấn", fakeRepository.contactsFlow.value[0].name)
        assertEquals("tuan@example.com", fakeRepository.contactsFlow.value[0].email)

        val event = viewModel.uiEvent.value
        assertNotNull(event)
        assertTrue(event is ContactUiEvent.ShowToast)
        assertEquals("Đã thêm liên hệ \"Trần Tuấn\"", (event as ContactUiEvent.ShowToast).message)
    }

    @Test
    fun updateContact_updatesRepository_andTriggersUiEventLiveData() = runTest(testDispatcher) {
        val existing = Contact(
            id = 10L,
            name = "Cũ",
            phoneNumbers = listOf(PhoneNumberItem(number = "0123"))
        )
        fakeRepository.contactsFlow.value = listOf(existing)

        val updated = existing.copy(name = "Mới", email = "moi@example.com")
        var callbackCalled = false
        viewModel.updateContact(updated) {
            callbackCalled = true
        }
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(callbackCalled)
        assertEquals("Mới", fakeRepository.contactsFlow.value[0].name)
        assertEquals("moi@example.com", fakeRepository.contactsFlow.value[0].email)

        val event = viewModel.uiEvent.value
        assertNotNull(event)
        assertTrue(event is ContactUiEvent.ShowToast)
        assertEquals("Đã cập nhật liên hệ \"Mới\"", (event as ContactUiEvent.ShowToast).message)
    }

    @Test
    fun getContactByIdSync_returnsContact() = runTest(testDispatcher) {
        val contact = Contact(id = 55L, name = "Test Contact")
        fakeRepository.contactsFlow.value = listOf(contact)

        val found = viewModel.getContactByIdSync(55L)
        assertNotNull(found)
        assertEquals("Test Contact", found?.name)
    }

    @Test
    fun updateContact_preservesSystemContactIds_andSyncStatus() = runTest(testDispatcher) {
        val linkedContact = Contact(
            id = 20L,
            name = "Trần Gốc",
            email = "goc@test.com",
            phoneNumbers = listOf(PhoneNumberItem(number = "0900112233")),
            systemContactId = 9999L,
            systemRawContactId = 8888L,
            syncStatus = com.contactsapp.model.SyncStatus.SYNCED
        )
        fakeRepository.contactsFlow.value = listOf(linkedContact)

        // Khi người dùng chỉnh sửa thông tin qua form, các ID hệ thống phải được giữ nguyên
        val edited = linkedContact.copy(
            name = "Trần Sau Khi Sửa",
            email = "sua@test.com"
        )
        viewModel.updateContact(edited)
        testDispatcher.scheduler.advanceUntilIdle()

        val saved = fakeRepository.contactsFlow.value.find { it.id == 20L }
        assertNotNull(saved)
        assertEquals("Trần Sau Khi Sửa", saved?.name)
        assertEquals(9999L, saved?.systemContactId)
        assertEquals(8888L, saved?.systemRawContactId)
        assertEquals(1, fakeSyncRepository.updatedContacts.size)
    }
}
