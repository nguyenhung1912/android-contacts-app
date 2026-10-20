package com.contactsapp.view.components

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.contactsapp.data.model.User
import com.contactsapp.view.screens.UserItemCard
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

/**
 * UI Component Test cho UserItemCard sử dụng Compose Testing Rule.
 */
class UserItemCardTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val testUser = User(
        id = "5",
        name = "Hoàng Thị Mai",
        email = "mai.hoang@gmail.com",
        phone = "0933445566",
        avatar = "https://example.com/mai.jpg"
    )

    @Test
    fun userItemCard_rendersNamePhoneAndEmail() {
        composeTestRule.setContent {
            UserItemCard(
                user = testUser,
                onClick = {},
                onCallClick = {},
                onEditClick = {},
                onDeleteClick = {}
            )
        }

        composeTestRule.onNodeWithText("Hoàng Thị Mai").assertIsDisplayed()
        composeTestRule.onNodeWithText("0933445566").assertIsDisplayed()
        composeTestRule.onNodeWithText("mai.hoang@gmail.com").assertIsDisplayed()
    }

    @Test
    fun userItemCard_clickCallButton_triggersOnCallClick() {
        var callClicked = false

        composeTestRule.setContent {
            UserItemCard(
                user = testUser,
                onClick = {},
                onCallClick = { callClicked = true },
                onEditClick = {},
                onDeleteClick = {}
            )
        }

        composeTestRule.onNodeWithContentDescription("Gọi ngay").performClick()
        assertTrue("onCallClick phải được gọi khi nhấn nút Gọi", callClicked)
    }

    @Test
    fun userItemCard_clickEditButton_triggersOnEditClick() {
        var editClicked = false

        composeTestRule.setContent {
            UserItemCard(
                user = testUser,
                onClick = {},
                onCallClick = {},
                onEditClick = { editClicked = true },
                onDeleteClick = {}
            )
        }

        composeTestRule.onNodeWithContentDescription("Chỉnh sửa").performClick()
        assertTrue("onEditClick phải được gọi khi nhấn nút Sửa", editClicked)
    }

    @Test
    fun userItemCard_clickDeleteButton_triggersOnDeleteClick() {
        var deleteClicked = false

        composeTestRule.setContent {
            UserItemCard(
                user = testUser,
                onClick = {},
                onCallClick = {},
                onEditClick = {},
                onDeleteClick = { deleteClicked = true }
            )
        }

        composeTestRule.onNodeWithContentDescription("Xóa").performClick()
        assertTrue("onDeleteClick phải được gọi khi nhấn nút Xóa", deleteClicked)
    }

    @Test
    fun userItemCard_clickWholeCard_triggersOnClick() {
        var cardClicked = false

        composeTestRule.setContent {
            UserItemCard(
                user = testUser,
                onClick = { cardClicked = true },
                onCallClick = {},
                onEditClick = {},
                onDeleteClick = {}
            )
        }

        composeTestRule.onNodeWithText("Hoàng Thị Mai").performClick()
        assertTrue("onClick phải được gọi khi nhấn vào thân card", cardClicked)
    }
}
