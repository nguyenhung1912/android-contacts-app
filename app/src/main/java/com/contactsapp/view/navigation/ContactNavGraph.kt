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
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import com.contactsapp.ContactsApplication
import com.contactsapp.ui.theme.AppBgGradient
import com.contactsapp.viewmodel.AppViewModelFactory
import com.contactsapp.viewmodel.ContactDetailViewModel
import com.contactsapp.viewmodel.ContactFormViewModel
import com.contactsapp.viewmodel.ContactListViewModel
import com.contactsapp.viewmodel.ContactUiEvent

@Composable
fun ContactNavGraph(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController()
) {
    val context = LocalContext.current
    val app = context.applicationContext as ContactsApplication
    val viewModelFactory = remember {
        AppViewModelFactory(
            repository = app.contactRepository,
            syncRepository = app.syncRepository
        )
    }

    val listViewModel: ContactListViewModel = viewModel(factory = viewModelFactory)
    val detailViewModel: ContactDetailViewModel = viewModel(factory = viewModelFactory)
    val formViewModel: ContactFormViewModel = viewModel(factory = viewModelFactory)

    // Quan sát LiveData thông báo sự kiện UI (ShowToast) qua observeAsState()
    val listUiEvent by listViewModel.uiEvent.observeAsState()
    val detailUiEvent by detailViewModel.uiEvent.observeAsState()
    val formUiEvent by formViewModel.uiEvent.observeAsState()

    LaunchedEffect(listUiEvent) {
        listUiEvent?.let { event ->
            if (event is ContactUiEvent.ShowToast) {
                Toast.makeText(context, event.message, Toast.LENGTH_SHORT).show()
                listViewModel.clearUiEvent()
            }
        }
    }

    LaunchedEffect(detailUiEvent) {
        detailUiEvent?.let { event ->
            if (event is ContactUiEvent.ShowToast) {
                Toast.makeText(context, event.message, Toast.LENGTH_SHORT).show()
                detailViewModel.clearUiEvent()
            }
        }
    }

    LaunchedEffect(formUiEvent) {
        formUiEvent?.let { event ->
            if (event is ContactUiEvent.ShowToast) {
                Toast.makeText(context, event.message, Toast.LENGTH_SHORT).show()
                formViewModel.clearUiEvent()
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
                viewModel = listViewModel,
                onContactClick = { contact ->
                    navController.navigateToContactDetail(contact.id)
                },
                onAddClick = {
                    navController.navigateToContactForm()
                }
            )

            contactDetailScreen(
                viewModel = detailViewModel,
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
                viewModel = formViewModel,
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
