package com.contactsapp.viewmodel

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import com.contactsapp.data.model.User
import com.contactsapp.factory.UserTestDataFactory
import com.contactsapp.fake.FakeApiService
import com.contactsapp.util.MainDispatcherRule
import com.contactsapp.util.getOrAwaitValue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * Kiểm thử Concurrency, Race Condition và áp lực thao tác dồn dập (Stress/Spam) trên UserViewModel.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class UserViewModelConcurrencyTest {

    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var fakeApiService: FakeApiService
    private lateinit var viewModel: UserViewModel

    @Before
    fun setUp() {
        fakeApiService = FakeApiService(initialUsers = UserTestDataFactory.createSampleUserList(5))
        viewModel = UserViewModel(apiService = fakeApiService)
    }

    @Test
    fun rapidConsecutiveFetchCalls_maintainConsistentStateWithoutCrash() = runTest {
        // Mô phỏng người dùng bấm nút refresh liên tục 15 lần
        repeat(15) {
            viewModel.fetchUserList()
        }

        advanceUntilIdle()

        val list = viewModel.userList.getOrAwaitValue()
        assertEquals(5, list.size)
        assertFalse(viewModel.isLoading.getOrAwaitValue())
        assertNull(viewModel.errorUserList.getOrAwaitValue())
    }

    @Test
    fun rapidCreateAndDelete_keepsFinalStateAccurate() = runTest {
        val userA = User(id = "100", name = "User 100", phone = "100")
        val userB = User(id = "200", name = "User 200", phone = "200")

        viewModel.createUser(userA)
        viewModel.createUser(userB)
        viewModel.deleteUser("100")

        advanceUntilIdle()

        val list = viewModel.userList.getOrAwaitValue()
        // Ban đầu 5, thêm 2 thành 7, xóa 1 thành 6
        assertEquals(6, list.size)
        assertTrue(list.any { it.id == "200" })
        assertFalse(list.any { it.id == "100" })
        assertFalse(viewModel.isActionInProgress.getOrAwaitValue())
    }

    @Test
    fun networkDelay_doesNotBlockSubsequentSync() = runTest {
        fakeApiService.networkDelayMs = 50L

        viewModel.fetchUserList()
        viewModel.fetchUserDetail("1")

        advanceUntilIdle()

        assertNotNull(viewModel.userDetail.getOrAwaitValue())
        assertEquals(5, viewModel.userList.getOrAwaitValue().size)
    }
}
