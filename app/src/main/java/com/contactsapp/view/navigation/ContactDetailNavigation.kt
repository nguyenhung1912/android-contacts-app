package com.contactsapp.view.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.contactsapp.model.Contact
import com.contactsapp.view.screens.ContactDetailScreen
import com.contactsapp.viewmodel.ContactDetailViewModel

fun NavController.navigateToContactDetail(contactId: Long) {
    navigate(ContactRoute.Detail(contactId = contactId))
}

fun NavGraphBuilder.contactDetailScreen(
    viewModel: ContactDetailViewModel,
    onBackClick: () -> Unit,
    onEditClick: (Contact) -> Unit,
    onDeleteSuccess: () -> Unit
) {
    composable<ContactRoute.Detail> { backStackEntry ->
        val route = backStackEntry.toRoute<ContactRoute.Detail>()
        ContactDetailScreen(
            contactId = route.contactId,
            viewModel = viewModel,
            onBackClick = onBackClick,
            onEditClick = onEditClick,
            onDeleteSuccess = onDeleteSuccess
        )
    }
}
