package com.contactsapp.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.contactsapp.data.repository.ContactRepository
import com.contactsapp.data.sync.ContactSyncRepository
import com.contactsapp.model.Contact
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

class ContactDetailViewModel(
    private val repository: ContactRepository,
    private val syncRepository: ContactSyncRepository
) : ViewModel() {

    private val _uiEvent = MutableLiveData<ContactUiEvent?>()
    val uiEvent: LiveData<ContactUiEvent?> = _uiEvent

    fun getContactStreamById(contactId: Long): Flow<Contact?> {
        return repository.getContactById(contactId)
    }

    suspend fun getContactByIdSync(contactId: Long): Contact? {
        return repository.getContactByIdSync(contactId)
    }

    fun deleteContact(contact: Contact, onSuccess: (() -> Unit)? = null) {
        viewModelScope.launch {
            syncRepository.syncDeleteToSystem(contact)
            _uiEvent.value = ContactUiEvent.ShowToast("Đã xóa \"${contact.name}\"")
            onSuccess?.invoke()
        }
    }

    fun clearUiEvent() {
        _uiEvent.value = null
    }
}
