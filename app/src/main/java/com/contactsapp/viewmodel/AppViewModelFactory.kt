package com.contactsapp.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.contactsapp.data.repository.ContactRepository
import com.contactsapp.data.sync.ContactSyncRepository

class AppViewModelFactory(
    private val repository: ContactRepository,
    private val syncRepository: ContactSyncRepository
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(ContactListViewModel::class.java) -> {
                ContactListViewModel(repository, syncRepository) as T
            }
            modelClass.isAssignableFrom(ContactDetailViewModel::class.java) -> {
                ContactDetailViewModel(repository, syncRepository) as T
            }
            modelClass.isAssignableFrom(ContactFormViewModel::class.java) -> {
                ContactFormViewModel(repository, syncRepository) as T
            }
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
