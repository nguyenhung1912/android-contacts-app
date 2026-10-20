package com.contactsapp.view.components

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.contactsapp.data.model.User
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

/**
 * UI Component Test cho UserFormDialog sử dụng Compose Testing Rule.
 */
class UserFormDialogTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun userFormDialog_whenVisible_rendersAllFieldsAndTitle() {
        composeTestRule.setContent {
            UserFormDialog(
                visible = true,
                userToEdit = null,
                isSubmitting = false,
                onDismissRequest = {},
                onSubmit = {}
            )
        }

        composeTestRule.onNodeWithText("Thêm người dùng mới").assertIsDisplayed()
        composeTestRule.onNodeWithText("Họ và tên *").assertIsDisplayed()
        composeTestRule.onNodeWithText("Số điện thoại *").assertIsDisplayed()
        composeTestRule.onNodeWithText("Email *").assertIsDisplayed()
        composeTestRule.onNodeWithText("Link ảnh đại diện (Tùy chọn)").assertIsDisplayed()
        composeTestRule.onNodeWithText("Thêm mới").assertIsDisplayed()
        composeTestRule.onNodeWithText("Hủy").assertIsDisplayed()
    }

    @Test
    fun userFormDialog_whenEditing_rendersEditTitleAndPopulatesValues() {
        val userToEdit = User(
            id = "1",
            name = "Trần Thị Lan",
            email = "lan@gmail.com",
            phone = "0988776655",
            avatar = "https://example.com/lan.jpg"
        )

        composeTestRule.setContent {
            UserFormDialog(
                visible = true,
                userToEdit = userToEdit,
                isSubmitting = false,
                onDismissRequest = {},
                onSubmit = {}
            )
        }

        composeTestRule.onNodeWithText("Chỉnh sửa người dùng").assertIsDisplayed()
        composeTestRule.onNodeWithText("Lưu thay đổi").assertIsDisplayed()
        composeTestRule.onNodeWithText("Trần Thị Lan").assertIsDisplayed()
        composeTestRule.onNodeWithText("lan@gmail.com").assertIsDisplayed()
        composeTestRule.onNodeWithText("0988776655").assertIsDisplayed()
    }

    @Test
    fun userFormDialog_emptySubmit_showsValidationError() {
        composeTestRule.setContent {
            UserFormDialog(
                visible = true,
                userToEdit = null,
                isSubmitting = false,
                onDismissRequest = {},
                onSubmit = {}
            )
        }

        // Bấm Thêm mới khi chưa nhập gì
        composeTestRule.onNodeWithText("Thêm mới").performClick()

        // Phải hiển thị thông báo lỗi
        composeTestRule.onNodeWithText("Vui lòng nhập Họ và tên!").assertIsDisplayed()
    }

    @Test
    fun userFormDialog_clickCancel_invokesOnDismiss() {
        var dismissClicked = false

        composeTestRule.setContent {
            UserFormDialog(
                visible = true,
                userToEdit = null,
                isSubmitting = false,
                onDismissRequest = { dismissClicked = true },
                onSubmit = {}
            )
        }

        composeTestRule.onNodeWithText("Hủy").performClick()
        assertTrue("Callback onDismissRequest phải được gọi", dismissClicked)
    }

    @Test
    fun userFormDialog_validInputs_triggersOnSubmitWithCorrectUser() {
        var submittedUser: User? = null

        composeTestRule.setContent {
            UserFormDialog(
                visible = true,
                userToEdit = null,
                isSubmitting = false,
                onDismissRequest = {},
                onSubmit = { user -> submittedUser = user }
            )
        }

        // Nhập các trường
        composeTestRule.onNodeWithText("Họ và tên *").performTextInput("Nguyễn Văn Hùng")
        composeTestRule.onNodeWithText("Số điện thoại *").performTextInput("0912345678")
        composeTestRule.onNodeWithText("Email *").performTextInput("hung@gmail.com")

        // Bấm Thêm mới
        composeTestRule.onNodeWithText("Thêm mới").performClick()

        assertNotNull(submittedUser)
        assertEquals("Nguyễn Văn Hùng", submittedUser?.name)
        assertEquals("0912345678", submittedUser?.phone)
        assertEquals("hung@gmail.com", submittedUser?.email)
    }
}
