package com.contactsapp.view.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.contactsapp.view.screens.ContactFormScreen
import com.contactsapp.viewmodel.ContactFormViewModel

fun NavController.navigateToContactForm(contactId: Long? = null) {
    navigate(ContactRoute.Form(contactId = contactId))
}

fun NavGraphBuilder.contactFormScreen(
    viewModel: ContactFormViewModel,
    onBackClick: () -> Unit,
    onSaveSuccess: () -> Unit
) {
    composable<ContactRoute.Form> { backStackEntry ->
        val route = backStackEntry.toRoute<ContactRoute.Form>()
        ContactFormScreen(
            contactId = route.contactId,
            viewModel = viewModel,
            onBackClick = onBackClick,
            onSaveSuccess = onSaveSuccess
        )
    }
}
