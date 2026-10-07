package com.contactsapp.view.navigation

import kotlinx.serialization.Serializable

/**
 * Type-safe navigation destinations for Contacts App.
 */
sealed interface ContactRoute {

    @Serializable
    data object List : ContactRoute

    @Serializable
    data class Detail(val contactId: Long) : ContactRoute

    @Serializable
    data class Form(val contactId: Long? = null) : ContactRoute
}
