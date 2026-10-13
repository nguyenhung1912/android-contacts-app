package com.contactsapp.viewmodel

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import com.contactsapp.fake.FakeContactRepository
import com.contactsapp.fake.FakeContactSyncRepository
import com.contactsapp.model.Contact
import com.contactsapp.model.PhoneNumberItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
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
class ContactDetailViewModelTest {

    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var fakeRepository: FakeContactRepository
    private lateinit var fakeSyncRepository: FakeContactSyncRepository
    private lateinit var viewModel: ContactDetailViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakeRepository = FakeContactRepository()
        fakeSyncRepository = FakeContactSyncRepository(fakeRepo = fakeRepository)
        viewModel = ContactDetailViewModel(fakeRepository, fakeSyncRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun getContactStreamById_emitsContactFromRepository() = runTest(testDispatcher) {
        val contact = Contact(
            id = 42L,
            name = "Trần An",
            phoneNumbers = listOf(PhoneNumberItem(number = "0987654321"))
        )
        fakeRepository.contactsFlow.value = listOf(contact)

        val result = viewModel.getContactStreamById(42L).first()
        assertEquals(contact, result)
    }

    @Test
    fun deleteContact_removesFromRepository_andNotifiesLiveData() = runTest(testDispatcher) {
        val contact = Contact(
            id = 5L,
            name = "Người cần xóa",
            phoneNumbers = listOf(PhoneNumberItem(number = "0999"))
        )
        fakeRepository.contactsFlow.value = listOf(contact)

        var callbackCalled = false
        viewModel.deleteContact(contact) { callbackCalled = true }
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(callbackCalled)
        assertTrue(fakeRepository.contactsFlow.value.isEmpty())
        val event = viewModel.uiEvent.value
        assertTrue(event is ContactUiEvent.ShowToast)
        assertEquals("Đã xóa \"Người cần xóa\"", (event as ContactUiEvent.ShowToast).message)
    }
}
