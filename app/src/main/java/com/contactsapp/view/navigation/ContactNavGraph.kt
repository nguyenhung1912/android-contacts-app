package com.contactsapp.view.navigation

import android.widget.Toast
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.contactsapp.ui.theme.AppBgGradient
import com.contactsapp.view.screens.ContactDetailScreen
import com.contactsapp.view.screens.ContactFormScreen
import com.contactsapp.view.screens.ContactListScreen
import com.contactsapp.viewmodel.ContactViewModel
import kotlinx.serialization.Serializable

@Serializable
object ContactListRoute

@Serializable
data class ContactDetailRoute(val contactId: Int)

@Serializable
object AddContactRoute

@Serializable
data class EditContactRoute(val contactId: Int)

@Composable
fun ContactNavGraph() {
    val navController = rememberNavController()
    val viewModel: ContactViewModel = viewModel()
    val context = LocalContext.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBgGradient)
    ) {
        NavHost(
            navController = navController,
            startDestination = ContactListRoute,
            enterTransition = {
                slideIntoContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.Start,
                    animationSpec = tween(320, easing = FastOutSlowInEasing)
                )
            },
            exitTransition = {
                slideOutOfContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.Start,
                    animationSpec = tween(320, easing = FastOutSlowInEasing)
                )
            },
            popEnterTransition = {
                slideIntoContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.End,
                    animationSpec = tween(320, easing = FastOutSlowInEasing)
                )
            },
            popExitTransition = {
                slideOutOfContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.End,
                    animationSpec = tween(320, easing = FastOutSlowInEasing)
                )
            }
        ) {

        composable<ContactListRoute> {
            ContactListScreen(
                viewModel = viewModel,
                onContactClick = { contact ->
                    navController.navigate(ContactDetailRoute(contactId = contact.id))
                },
                onAddClick = {
                    navController.navigate(AddContactRoute)
                },
                onEditClick = { contact ->
                    navController.navigate(EditContactRoute(contactId = contact.id))
                },
                onDeleteClick = { contact ->
                    viewModel.deleteContact(contact)
                    Toast.makeText(context, "Đã xóa ${contact.name}", Toast.LENGTH_SHORT).show()
                }
            )
        }

        composable<ContactDetailRoute> { backStackEntry ->
            val route: ContactDetailRoute = backStackEntry.toRoute()
            ContactDetailScreen(
                contactId = route.contactId,
                viewModel = viewModel,
                onBackClick = {
                    navController.popBackStack()
                },
                onEditClick = { contact ->
                    navController.navigate(EditContactRoute(contactId = contact.id))
                },
                onDeleteClick = { contact ->
                    viewModel.deleteContact(contact)
                    Toast.makeText(context, "Đã xóa ${contact.name}", Toast.LENGTH_SHORT).show()
                    navController.popBackStack()
                }
            )
        }

        composable<AddContactRoute> {
            ContactFormScreen(
                contactId = null,
                viewModel = viewModel,
                onBackClick = {
                    navController.popBackStack()
                },
                onSaveSuccess = {
                    Toast.makeText(context, "Đã thêm liên hệ mới!", Toast.LENGTH_SHORT).show()
                    navController.popBackStack()
                }
            )
        }

        composable<EditContactRoute> { backStackEntry ->
            val route: EditContactRoute = backStackEntry.toRoute()
            ContactFormScreen(
                contactId = route.contactId,
                viewModel = viewModel,
                onBackClick = {
                    navController.popBackStack()
                },
                onSaveSuccess = {
                    Toast.makeText(context, "Đã cập nhật liên hệ!", Toast.LENGTH_SHORT).show()
                    navController.popBackStack()
                }
            )
        }
    }
}
}
