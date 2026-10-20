package com.contactsapp.view.screens

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.ContactPhone
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.rememberNavController
import com.contactsapp.ui.theme.CardBg
import com.contactsapp.ui.theme.PrimaryBlue
import com.contactsapp.ui.theme.PrimaryBlueLight
import com.contactsapp.ui.theme.TextSecondary
import com.contactsapp.view.navigation.ContactNavGraph
import com.contactsapp.view.navigation.UserNavGraph

/**
 * Màn hình chính chứa thanh điều hướng đáy (Bottom Navigation Bar)
 * cho phép chuyển đổi linh hoạt giữa:
 * 1. Tab Người dùng API (Retrofit MockAPI)
 * 2. Tab Danh bạ máy (SQLite Room & System Contacts)
 */
@Composable
fun MainAppScreen() {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val userNavController = rememberNavController()
    val contactNavController = rememberNavController()

    Scaffold(
        containerColor = Color.Transparent,
        bottomBar = {
            NavigationBar(
                containerColor = CardBg,
                tonalElevation = 8.dp
            ) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = {
                        Icon(
                            imageVector = Icons.Default.Cloud,
                            contentDescription = "Người dùng API"
                        )
                    },
                    label = {
                        Text(
                            text = "Người dùng API",
                            fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Medium
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = PrimaryBlue,
                        selectedTextColor = PrimaryBlue,
                        indicatorColor = PrimaryBlueLight,
                        unselectedIconColor = TextSecondary,
                        unselectedTextColor = TextSecondary
                    )
                )

                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = {
                        Icon(
                            imageVector = Icons.Default.ContactPhone,
                            contentDescription = "Danh bạ máy"
                        )
                    },
                    label = {
                        Text(
                            text = "Danh bạ máy",
                            fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Medium
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = PrimaryBlue,
                        selectedTextColor = PrimaryBlue,
                        indicatorColor = PrimaryBlueLight,
                        unselectedIconColor = TextSecondary,
                        unselectedTextColor = TextSecondary
                    )
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            Crossfade(targetState = selectedTab, label = "TabCrossfade") { tab ->
                when (tab) {
                    0 -> UserNavGraph(navController = userNavController)
                    1 -> ContactNavGraph(navController = contactNavController)
                }
            }
        }
    }
}
