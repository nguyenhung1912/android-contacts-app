package com.contactsapp.viewmodel

sealed interface ContactUiEvent {
    data class ShowToast(val message: String) : ContactUiEvent
}
