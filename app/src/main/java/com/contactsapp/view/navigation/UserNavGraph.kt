package com.contactsapp.view.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.contactsapp.ui.theme.AppBgGradient
import com.contactsapp.view.screens.UserDetailScreen
import com.contactsapp.view.screens.UserListScreen
import com.contactsapp.viewmodel.UserViewModel

/**
 * Đồ thị điều hướng chính cho phân hệ quản lý người dùng với Retrofit MockAPI.
 */
@Composable
fun UserNavGraph(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
    userViewModel: UserViewModel = viewModel()
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(AppBgGradient)
    ) {
        NavHost(
            navController = navController,
            startDestination = UserRoute.List,
            enterTransition = {
                slideIntoContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.Start,
                    animationSpec = tween(300, easing = FastOutSlowInEasing)
                )
            },
            exitTransition = {
                slideOutOfContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.Start,
                    animationSpec = tween(300, easing = FastOutSlowInEasing)
                )
            },
            popEnterTransition = {
                slideIntoContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.End,
                    animationSpec = tween(300, easing = FastOutSlowInEasing)
                )
            },
            popExitTransition = {
                slideOutOfContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.End,
                    animationSpec = tween(300, easing = FastOutSlowInEasing)
                )
            }
        ) {
            // Màn hình danh sách người dùng
            composable<UserRoute.List> {
                UserListScreen(
                    viewModel = userViewModel,
                    onUserClick = { userId ->
                        navController.navigate(UserRoute.Detail(userId))
                    }
                )
            }

            // Màn hình chi tiết người dùng
            composable<UserRoute.Detail> { backStackEntry ->
                val detailRoute = backStackEntry.toRoute<UserRoute.Detail>()
                UserDetailScreen(
                    userId = detailRoute.userId,
                    viewModel = userViewModel,
                    onBackClick = {
                        navController.popBackStack()
                    },
                    onDeleteSuccess = {
                        navController.popBackStack()
                    }
                )
            }
        }
    }
}
