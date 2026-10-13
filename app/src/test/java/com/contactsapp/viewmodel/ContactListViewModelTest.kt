package com.contactsapp.viewmodel

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import com.contactsapp.data.sync.SyncResult
import com.contactsapp.fake.FakeContactRepository
import com.contactsapp.fake.FakeContactSyncRepository
import com.contactsapp.model.Contact
import com.contactsapp.model.PhoneNumberItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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

@OptIn(ExperimentalCoroutinesApi::class)
class ContactListViewModelTest {

    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var fakeRepository: FakeContactRepository
    private lateinit var fakeSyncRepository: FakeContactSyncRepository
    private lateinit var viewModel: ContactListViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakeRepository = FakeContactRepository()
        fakeSyncRepository = FakeContactSyncRepository(fakeRepo = fakeRepository)
        viewModel = ContactListViewModel(fakeRepository, fakeSyncRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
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
    fun filteredContacts_sortsContactsAZ_usingVietnameseCollator_byDefault() = runTest(testDispatcher) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.contacts.collect {} }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.filteredContacts.collect {} }

        fakeRepository.contactsFlow.value = listOf(
            Contact(id = 1L, name = "Đỗ Cường", phoneNumbers = listOf(PhoneNumberItem(number = "01"))),
            Contact(id = 2L, name = "An Nhiên", phoneNumbers = listOf(PhoneNumberItem(number = "02"))),
            Contact(id = 3L, name = "Bảo Long", phoneNumbers = listOf(PhoneNumberItem(number = "03")))
        )
        testDispatcher.scheduler.advanceUntilIdle()

        // Mặc định luôn sắp xếp A-Z theo Tiếng Việt
        val listAZ = viewModel.filteredContacts.value
        assertEquals("An Nhiên", listAZ[0].name)
        assertEquals("Bảo Long", listAZ[1].name)
        assertEquals("Đỗ Cường", listAZ[2].name)
    }

    @Test
    fun syncContacts_invokesSyncRepository_andTriggersUiEvent() = runTest(testDispatcher) {
        fakeSyncRepository.syncResultToReturn = SyncResult.Success(
            importedCount = 2,
            exportedCount = 1,
            updatedCount = 0,
            deletedCount = 0
        )

        var callbackInvoked = false
        viewModel.syncContacts { callbackInvoked = true }
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(callbackInvoked)
        val event = viewModel.uiEvent.value
        assertNotNull(event)
        assertTrue(event is ContactUiEvent.ShowToast)
        assertTrue((event as ContactUiEvent.ShowToast).message.contains("+2 nhập"))
    }

    @Test
    fun syncContacts_permissionRequired_showsAppropriateToast() = runTest(testDispatcher) {
        fakeSyncRepository.syncResultToReturn = SyncResult.PermissionRequired

        viewModel.syncContacts()
        testDispatcher.scheduler.advanceUntilIdle()

        val event = viewModel.uiEvent.value
        assertNotNull(event)
        assertTrue(event is ContactUiEvent.ShowToast)
        assertEquals("Cần cấp quyền danh bạ để đồng bộ", (event as ContactUiEvent.ShowToast).message)
    }

    @Test
    fun clearUiEvent_resetsEventToNull() {
        viewModel.syncContacts()
        testDispatcher.scheduler.advanceUntilIdle()
        assertNotNull(viewModel.uiEvent.value)

        viewModel.clearUiEvent()
        assertNull(viewModel.uiEvent.value)
    }
}
