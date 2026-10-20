package com.contactsapp.view.screens

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.contactsapp.data.model.User
import com.contactsapp.fake.TestApiService
import com.contactsapp.viewmodel.UserViewModel
import org.junit.Rule
import org.junit.Test
import java.io.IOException

/**
 * UI State & Screen Integration Test cho UserListScreen và UserDetailScreen.
 */
class UserScreensStateTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun userListScreen_emptyState_rendersEmptyMessageAndAddButton() {
        val fakeApi = TestApiService(initialUsers = emptyList())
        val viewModel = UserViewModel(apiService = fakeApi)

        composeTestRule.setContent {
            UserListScreen(
                viewModel = viewModel,
                onUserClick = {}
            )
        }

        composeTestRule.onNodeWithText("Danh bạ API").assertIsDisplayed()
        composeTestRule.onNodeWithText("Danh sách người dùng trống").assertIsDisplayed()
        composeTestRule.onNodeWithText("Thêm người dùng ngay").assertIsDisplayed()
    }

    @Test
    fun userListScreen_errorState_rendersErrorBanner() {
        val fakeApi = TestApiService().apply {
            shouldThrowError = true
            errorToThrow = IOException("Mất kết nối máy chủ")
        }
        val viewModel = UserViewModel(apiService = fakeApi)

        composeTestRule.setContent {
            UserListScreen(
                viewModel = viewModel,
                onUserClick = {}
            )
        }

        composeTestRule.onNodeWithText("Không thể tải dữ liệu").assertIsDisplayed()
        composeTestRule.onNodeWithText("Thử lại").assertIsDisplayed()
    }

    @Test
    fun userListScreen_populatedState_rendersUsersAndCount() {
        val users = listOf(
            User(id = "1", name = "Nguyễn Văn Một", phone = "0900000001", email = "mot@test.com"),
            User(id = "2", name = "Trần Văn Hai", phone = "0900000002", email = "hai@test.com")
        )
        val fakeApi = TestApiService(initialUsers = users)
        val viewModel = UserViewModel(apiService = fakeApi)

        composeTestRule.setContent {
            UserListScreen(
                viewModel = viewModel,
                onUserClick = {}
            )
        }

        composeTestRule.onNodeWithText("2 người dùng khả dụng").assertIsDisplayed()
        composeTestRule.onNodeWithText("Nguyễn Văn Một").assertIsDisplayed()
        composeTestRule.onNodeWithText("Trần Văn Hai").assertIsDisplayed()
    }

    @Test
    fun userDetailScreen_populatedState_rendersProfileAndCards() {
        val user = User(
            id = "10",
            name = "Vũ Đình Tuấn",
            phone = "0977889900",
            email = "tuan.vu@gmail.com"
        )
        val fakeApi = TestApiService(initialUsers = listOf(user))
        val viewModel = UserViewModel(apiService = fakeApi)

        composeTestRule.setContent {
            UserDetailScreen(
                userId = "10",
                viewModel = viewModel,
                onBackClick = {},
                onDeleteSuccess = {}
            )
        }

        composeTestRule.onNodeWithText("Chi tiết người dùng").assertIsDisplayed()
        composeTestRule.onNodeWithText("Vũ Đình Tuấn").assertIsDisplayed()
        composeTestRule.onNodeWithText("MockAPI ID: #10").assertIsDisplayed()
        composeTestRule.onNodeWithText("Số điện thoại").assertIsDisplayed()
        composeTestRule.onNodeWithText("0977889900").assertIsDisplayed()
        composeTestRule.onNodeWithText("Địa chỉ Email").assertIsDisplayed()
        composeTestRule.onNodeWithText("tuan.vu@gmail.com").assertIsDisplayed()
        composeTestRule.onNodeWithText("Chỉnh sửa thông tin").assertIsDisplayed()
        composeTestRule.onNodeWithText("Xóa người dùng này").assertIsDisplayed()
    }
}
