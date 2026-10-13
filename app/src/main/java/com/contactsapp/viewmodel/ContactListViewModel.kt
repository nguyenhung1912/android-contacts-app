package com.contactsapp.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.contactsapp.data.repository.ContactRepository
import com.contactsapp.data.sync.ContactSyncRepository
import com.contactsapp.data.sync.SyncResult
import com.contactsapp.model.Contact
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.Collator
import java.util.Locale

class ContactListViewModel(
    private val repository: ContactRepository,
    private val syncRepository: ContactSyncRepository
) : ViewModel() {

    private val collator: Collator = Collator.getInstance(Locale.forLanguageTag("vi-VN")).apply {
        strength = Collator.PRIMARY
    }

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val isSyncing: StateFlow<Boolean> = syncRepository.isSyncing

    private val _uiEvent = MutableLiveData<ContactUiEvent?>()
    val uiEvent: LiveData<ContactUiEvent?> = _uiEvent

    val contacts: StateFlow<List<Contact>> = repository.getContactsStream()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val filteredContacts: StateFlow<List<Contact>> = combine(
        contacts, _searchQuery
    ) { contactList, query ->
        val filtered = if (query.isBlank()) {
            contactList
        } else {
            contactList.filter { contact ->
                contact.name.contains(query, ignoreCase = true) ||
                contact.phoneNumbers.any { it.number.contains(query, ignoreCase = true) } ||
                (contact.email?.contains(query, ignoreCase = true) == true)
            }
        }
        filtered.sortedWith { c1, c2 -> collator.compare(c1.name, c2.name) }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun clearUiEvent() {
        _uiEvent.value = null
    }

    fun syncContacts(onComplete: ((SyncResult) -> Unit)? = null) {
        viewModelScope.launch {
            val result = syncRepository.syncAll()
            when (result) {
                is SyncResult.Success -> {
                    val total = result.importedCount + result.exportedCount + result.updatedCount + result.deletedCount
                    val msg = if (total > 0) {
                        "Đã đồng bộ (+${result.importedCount} nhập, +${result.exportedCount} xuất, ${result.updatedCount} sửa, ${result.deletedCount} xóa)"
                    } else {
                        "Danh bạ đã đồng bộ mới nhất"
                    }
                    _uiEvent.value = ContactUiEvent.ShowToast(msg)
                }
                is SyncResult.PermissionRequired -> {
                    _uiEvent.value = ContactUiEvent.ShowToast("Cần cấp quyền danh bạ để đồng bộ")
                }
                is SyncResult.Error -> {
                    _uiEvent.value = ContactUiEvent.ShowToast("Lỗi đồng bộ: ${result.message}")
                }
            }
            onComplete?.invoke(result)
        }
    }

    fun startObservingSystemContacts() {
        syncRepository.startObservingSystemContacts()
    }
}
