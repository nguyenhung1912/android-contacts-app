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
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class UserViewModelTest {

    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var fakeApiService: FakeApiService
    private lateinit var viewModel: UserViewModel

    private val sampleUsers = UserTestDataFactory.createSampleUserList(3)

    @Before
    fun setUp() {
        fakeApiService = FakeApiService(initialUsers = sampleUsers)
        viewModel = UserViewModel(apiService = fakeApiService)
    }

    @Test
    fun init_automaticallyFetchesUserListSuccessfully() = runTest {
        val userList = viewModel.userList.getOrAwaitValue()
        assertEquals(3, userList.size)
        assertEquals("User #1", userList[0].name)
        assertFalse(viewModel.isLoading.getOrAwaitValue())
        assertNull(viewModel.errorUserList.getOrAwaitValue())
    }

    @Test
    fun fetchUserList_whenNetworkFails_setsErrorUserListAndStopsLoading() = runTest {
        fakeApiService.shouldThrowError = true
        fakeApiService.errorToThrow = IOException("Không thể kết nối đến máy chủ")

        viewModel.fetchUserList()

        val error = viewModel.errorUserList.getOrAwaitValue()
        assertNotNull(error)
        assertTrue(error!!.contains("Không thể kết nối đến máy chủ"))
        assertFalse(viewModel.isLoading.getOrAwaitValue())
    }

    @Test
    fun fetchUserDetail_byStringId_success_updatesUserDetail() = runTest {
        viewModel.fetchUserDetail("2")

        val user = viewModel.userDetail.getOrAwaitValue()
        assertNotNull(user)
        assertEquals("2", user!!.id)
        assertEquals("User #2", user.name)
        assertFalse(viewModel.isLoading.getOrAwaitValue())
        assertNull(viewModel.errorUserDetail.getOrAwaitValue())
    }

    @Test
    fun fetchUserDetail_byIntId_success_updatesUserDetailCorrectly() = runTest {
        viewModel.fetchUserDetail(1)

        val user = viewModel.userDetail.getOrAwaitValue()
        assertNotNull(user)
        assertEquals("1", user!!.id)
        assertEquals("User #1", user.name)
    }

    @Test
    fun fetchUserDetail_whenUserNotFound_setsErrorUserDetail() = runTest {
        viewModel.fetchUserDetail("999")

        assertNull(viewModel.userDetail.getOrAwaitValue())
        val error = viewModel.errorUserDetail.getOrAwaitValue()
        assertNotNull(error)
        assertTrue(error!!.contains("Không tìm thấy user"))
        assertFalse(viewModel.isLoading.getOrAwaitValue())
    }

    @Test
    fun clearUserDetail_resetsUserDetailAndErrorToNull() = runTest {
        viewModel.fetchUserDetail("1")
        assertNotNull(viewModel.userDetail.getOrAwaitValue())

        viewModel.clearUserDetail()

        assertNull(viewModel.userDetail.getOrAwaitValue())
        assertNull(viewModel.errorUserDetail.getOrAwaitValue())
    }

    @Test
    fun createUser_success_updatesUiMessage_callsOnSuccess_andRefreshesList() = runTest {
        var callbackInvoked = false
        val newUser = User(
            name = "Lê Thị Mới",
            email = "lethimoi@gmail.com",
            phone = "0988112233"
        )

        viewModel.createUser(newUser) {
            callbackInvoked = true
        }

        assertTrue("Callback onSuccess cần được kích hoạt", callbackInvoked)
        val message = viewModel.uiMessage.getOrAwaitValue()
        assertNotNull(message)
        assertTrue(message!!.contains("Lê Thị Mới"))
        assertTrue(message.contains("thành công"))

        // Danh sách phải được tự động làm mới thành 4 users
        val updatedList = viewModel.userList.getOrAwaitValue()
        assertEquals(4, updatedList.size)
        assertTrue(updatedList.any { it.name == "Lê Thị Mới" })
        assertFalse(viewModel.isActionInProgress.getOrAwaitValue())
    }

    @Test
    fun createUser_failure_setsUiMessageWithError() = runTest {
        fakeApiService.shouldThrowError = true
        fakeApiService.errorToThrow = IOException("Lỗi mạng khi tạo user")
        var callbackInvoked = false

        viewModel.createUser(User(name = "Test")) {
            callbackInvoked = true
        }

        assertFalse("Callback không được kích hoạt khi có lỗi", callbackInvoked)
        val message = viewModel.uiMessage.getOrAwaitValue()
        assertNotNull(message)
        assertTrue(message!!.contains("Thêm người dùng thất bại"))
        assertFalse(viewModel.isActionInProgress.getOrAwaitValue())
    }

    @Test
    fun updateUser_success_updatesUserDetail_uiMessage_andRefreshesList() = runTest {
        var callbackInvoked = false
        val updatedUser = User(
            name = "User #1 Đã Cập Nhật",
            email = "user1_updated@gmail.com",
            phone = "0911111111"
        )

        viewModel.updateUser("1", updatedUser) {
            callbackInvoked = true
        }

        assertTrue(callbackInvoked)
        val message = viewModel.uiMessage.getOrAwaitValue()
        assertTrue(message!!.contains("Cập nhật thông tin"))
        assertTrue(message.contains("thành công"))

        // Kiểm tra userDetail đã được cập nhật
        val detail = viewModel.userDetail.getOrAwaitValue()
        assertEquals("User #1 Đã Cập Nhật", detail?.name)

        // Kiểm tra danh sách đã được làm mới
        val list = viewModel.userList.getOrAwaitValue()
        assertEquals("User #1 Đã Cập Nhật", list.find { it.id == "1" }?.name)
        assertFalse(viewModel.isActionInProgress.getOrAwaitValue())
    }

    @Test
    fun updateUser_failure_setsUiMessageWithFailureText() = runTest {
        fakeApiService.shouldThrowError = true
        fakeApiService.errorToThrow = IOException("Lỗi máy chủ khi cập nhật")

        viewModel.updateUser("1", User(name = "Lỗi"))

        val message = viewModel.uiMessage.getOrAwaitValue()
        assertTrue(message!!.contains("Cập nhật thất bại"))
        assertFalse(viewModel.isActionInProgress.getOrAwaitValue())
    }

    @Test
    fun deleteUser_success_updatesUiMessage_andRemovesFromList() = runTest {
        var callbackInvoked = false

        viewModel.deleteUser("1") {
            callbackInvoked = true
        }

        assertTrue(callbackInvoked)
        val message = viewModel.uiMessage.getOrAwaitValue()
        assertTrue(message!!.contains("Đã xóa người dùng thành công"))

        // Danh sách giảm từ 3 xuống 2
        val list = viewModel.userList.getOrAwaitValue()
        assertEquals(2, list.size)
        assertFalse(list.any { it.id == "1" })
        assertFalse(viewModel.isActionInProgress.getOrAwaitValue())
    }

    @Test
    fun deleteUser_failure_setsUiMessageWithFailureText() = runTest {
        fakeApiService.shouldThrowError = true
        fakeApiService.errorToThrow = IOException("Không thể xóa user")

        viewModel.deleteUser("1")

        val message = viewModel.uiMessage.getOrAwaitValue()
        assertTrue(message!!.contains("Xóa người dùng thất bại"))
        assertFalse(viewModel.isActionInProgress.getOrAwaitValue())
    }

    @Test
    fun clearUiMessage_resetsUiMessageToNull() = runTest {
        viewModel.createUser(User(name = "A"))
        assertNotNull(viewModel.uiMessage.getOrAwaitValue())

        viewModel.clearUiMessage()

        assertNull(viewModel.uiMessage.getOrAwaitValue())
    }

    @Test
    fun clearErrors_resetsBothErrorListAndDetailToNull() = runTest {
        fakeApiService.shouldThrowError = true
        viewModel.fetchUserList()
        viewModel.fetchUserDetail("1")

        assertNotNull(viewModel.errorUserList.getOrAwaitValue())
        assertNotNull(viewModel.errorUserDetail.getOrAwaitValue())

        viewModel.clearErrors()

        assertNull(viewModel.errorUserList.getOrAwaitValue())
        assertNull(viewModel.errorUserDetail.getOrAwaitValue())
    }
}
