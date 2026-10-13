package com.contactsapp.view.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.contactsapp.model.Contact
import com.contactsapp.view.screens.ContactListScreen
import com.contactsapp.viewmodel.ContactListViewModel

fun NavGraphBuilder.contactListScreen(
    viewModel: ContactListViewModel,
    onContactClick: (Contact) -> Unit,
    onAddClick: () -> Unit
) {
    composable<ContactRoute.List> {
        ContactListScreen(
            viewModel = viewModel,
            onContactClick = onContactClick,
            onAddClick = onAddClick
        )
    }
}
