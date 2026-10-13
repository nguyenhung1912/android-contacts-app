package com.contactsapp.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.contactsapp.data.repository.ContactRepository
import com.contactsapp.data.sync.ContactSyncRepository
import com.contactsapp.model.Contact
import com.contactsapp.model.PhoneNumberItem
import kotlinx.coroutines.launch

class ContactFormViewModel(
    private val repository: ContactRepository,
    private val syncRepository: ContactSyncRepository
) : ViewModel() {

    private val _uiEvent = MutableLiveData<ContactUiEvent?>()
    val uiEvent: LiveData<ContactUiEvent?> = _uiEvent

    suspend fun getContactByIdSync(contactId: Long): Contact? {
        return repository.getContactByIdSync(contactId)
    }

    fun addContact(
        name: String,
        phoneNumbers: List<PhoneNumberItem>,
        email: String? = null,
        onSuccess: (() -> Unit)? = null
    ) {
        viewModelScope.launch {
            val contact = Contact(
                name = name,
                email = email,
                phoneNumbers = phoneNumbers
            )
            syncRepository.syncInsertToSystem(contact)
            _uiEvent.value = ContactUiEvent.ShowToast("Đã thêm liên hệ \"$name\"")
            onSuccess?.invoke()
        }
    }

    fun updateContact(
        contact: Contact,
        onSuccess: (() -> Unit)? = null
    ) {
        viewModelScope.launch {
            syncRepository.syncUpdateToSystem(contact)
            _uiEvent.value = ContactUiEvent.ShowToast("Đã cập nhật liên hệ \"${contact.name}\"")
            onSuccess?.invoke()
        }
    }

    fun clearUiEvent() {
        _uiEvent.value = null
    }
}
