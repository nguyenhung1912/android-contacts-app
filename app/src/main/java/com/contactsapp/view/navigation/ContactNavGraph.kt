package com.contactsapp.view.navigation

import android.widget.Toast
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import com.contactsapp.ContactsApplication
import com.contactsapp.ui.theme.AppBgGradient
import com.contactsapp.viewmodel.ContactUiEvent
import com.contactsapp.viewmodel.ContactViewModel
import com.contactsapp.viewmodel.ContactViewModelFactory

@Composable
fun ContactNavGraph(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController()
) {
    val context = LocalContext.current
    val app = context.applicationContext as ContactsApplication
    val viewModel: ContactViewModel = viewModel(
        factory = ContactViewModelFactory(
            repository = app.contactRepository,
            syncRepository = app.syncRepository
        )
    )

    // Quan sát LiveData thông báo sự kiện UI (ShowToast) qua observeAsState()
    val uiEvent by viewModel.uiEvent.observeAsState()
    LaunchedEffect(uiEvent) {
        uiEvent?.let { event ->
            when (event) {
                is ContactUiEvent.ShowToast -> {
                    Toast.makeText(context, event.message, Toast.LENGTH_SHORT).show()
                    viewModel.clearUiEvent()
                }
            }
        }
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(AppBgGradient)
    ) {
        NavHost(
            navController = navController,
            startDestination = ContactRoute.List,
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
            contactListScreen(
                viewModel = viewModel,
                onContactClick = { contact ->
                    navController.navigateToContactDetail(contact.id)
                },
                onAddClick = {
                    navController.navigateToContactForm()
                },
                onEditClick = { contact ->
                    navController.navigateToContactForm(contact.id)
                }
            )

            contactDetailScreen(
                viewModel = viewModel,
                onBackClick = {
                    navController.popBackStack()
                },
                onEditClick = { contact ->
                    navController.navigateToContactForm(contact.id)
                },
                onDeleteSuccess = {
                    navController.popBackStack()
                }
            )

            contactFormScreen(
                viewModel = viewModel,
                onBackClick = {
                    navController.popBackStack()
                },
                onSaveSuccess = {
                    navController.popBackStack()
                }
            )
        }
    }
}
