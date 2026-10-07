package com.contactsapp.view.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.contactsapp.model.Contact
import com.contactsapp.view.screens.ContactListScreen
import com.contactsapp.viewmodel.ContactViewModel

fun NavController.navigateToContactList() {
    navigate(ContactRoute.List)
}

fun NavGraphBuilder.contactListScreen(
    viewModel: ContactViewModel,
    onContactClick: (Contact) -> Unit,
    onAddClick: () -> Unit,
    onEditClick: (Contact) -> Unit
) {
    composable<ContactRoute.List> {
        ContactListScreen(
            viewModel = viewModel,
            onContactClick = onContactClick,
            onAddClick = onAddClick,
            onEditClick = onEditClick
        )
    }
}
