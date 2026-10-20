package com.contactsapp.data.model

import com.google.gson.annotations.SerializedName

/**
 * Data class ánh xạ cấu trúc JSON từ MockAPI:
 * https://6ad78bbd95e98f36aef2a0fe.mockapi.io/users
 */
data class User(
    @SerializedName("id")
    val id: String = "",

    @SerializedName("name")
    val name: String = "",

    @SerializedName("email")
    val email: String = "",

    @SerializedName("phone")
    val phone: String = "",

    @SerializedName("avatar")
    val avatar: String = ""
)
