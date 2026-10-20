package com.contactsapp.view.navigation

import kotlinx.serialization.Serializable

/**
 * Các điểm đến điều hướng (type-safe routes) cho màn hình quản lý người dùng API.
 */
sealed interface UserRoute {

    /**
     * Màn hình danh sách người dùng (UserListScreen)
     */
    @Serializable
    data object List : UserRoute

    /**
     * Màn hình chi tiết người dùng (UserDetailScreen)
     */
    @Serializable
    data class Detail(val userId: String) : UserRoute
}
