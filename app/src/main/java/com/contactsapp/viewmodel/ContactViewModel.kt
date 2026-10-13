package com.contactsapp.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import com.contactsapp.data.repository.ContactRepository
import com.contactsapp.data.sync.ContactSyncRepository
import com.contactsapp.data.sync.SyncResult
import com.contactsapp.model.Contact
import com.contactsapp.model.PhoneNumberItem
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.Collator
import java.util.Locale

enum class SortOrder {
    ASCENDING,
    DESCENDING
}

sealed interface ContactUiEvent {
    data class ShowToast(val message: String) : ContactUiEvent
}

class ContactViewModel(
    private val repository: ContactRepository,
    private val syncRepository: ContactSyncRepository? = null
) : ViewModel() {

    private val collator: Collator = Collator.getInstance(Locale.forLanguageTag("vi-VN")).apply {
        strength = Collator.PRIMARY
    }

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _sortOrder = MutableStateFlow(SortOrder.ASCENDING)
    val sortOrder: StateFlow<SortOrder> = _sortOrder.asStateFlow()

    val isSyncing: StateFlow<Boolean> = syncRepository?.isSyncing ?: MutableStateFlow(false).asStateFlow()

    // Sử dụng LiveData cho các UI Single Events (Toast thông báo, kết quả thao tác CSDL)
    private val _uiEvent = MutableLiveData<ContactUiEvent?>()
    val uiEvent: LiveData<ContactUiEvent?> = _uiEvent

    // Sử dụng Kotlin Flow để quan sát luồng dữ liệu thay đổi realtime từ Room Database
    val contacts: StateFlow<List<Contact>> = repository.getContactsStream()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Flow kết hợp xử lý lọc tìm kiếm (cả tên và các số điện thoại con) cùng bộ sắp xếp tiếng Việt
    val filteredContacts: StateFlow<List<Contact>> = combine(
        contacts, _searchQuery, _sortOrder
    ) { contactList, query, order ->
        val filtered = if (query.isBlank()) {
            contactList
        } else {
            contactList.filter { contact ->
                contact.name.contains(query, ignoreCase = true) ||
                contact.phoneNumbers.any { it.number.contains(query, ignoreCase = true) } ||
                (contact.email?.contains(query, ignoreCase = true) == true)
            }
        }
        val comparator = when (order) {
            SortOrder.ASCENDING -> Comparator<Contact> { c1, c2 -> collator.compare(c1.name, c2.name) }
            SortOrder.DESCENDING -> Comparator<Contact> { c1, c2 -> collator.compare(c2.name, c1.name) }
        }
        filtered.sortedWith(comparator)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Sử dụng LiveData quan sát danh sách liên hệ để chứng minh kết hợp LiveData & Flow
    val contactsLiveData: LiveData<List<Contact>> = filteredContacts.asLiveData(viewModelScope.coroutineContext)

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun sortContactsAZ() {
        _sortOrder.value = SortOrder.ASCENDING
    }

    fun sortContactsZA() {
        _sortOrder.value = SortOrder.DESCENDING
    }

    fun clearUiEvent() {
        _uiEvent.value = null
    }

    fun syncContacts(onComplete: ((SyncResult) -> Unit)? = null) {
        if (syncRepository == null) return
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

    fun addContact(
        name: String,
        phoneNumbers: List<PhoneNumberItem>,
        email: String? = null,
        avatarColor: Long = 0xFF2563EB,
        onSuccess: (() -> Unit)? = null
    ) {
        viewModelScope.launch {
            val contact = Contact(
                name = name,
                email = email,
                avatarColor = avatarColor,
                phoneNumbers = phoneNumbers
            )
            if (syncRepository != null) {
                syncRepository.syncInsertToSystem(contact)
            } else {
                repository.insertContact(contact)
            }
            _uiEvent.value = ContactUiEvent.ShowToast("Đã thêm liên hệ \"$name\"")
            onSuccess?.invoke()
        }
    }

    fun updateContact(
        contact: Contact,
        onSuccess: (() -> Unit)? = null
    ) {
        viewModelScope.launch {
            if (syncRepository != null) {
                syncRepository.syncUpdateToSystem(contact)
            } else {
                repository.updateContact(contact)
            }
            _uiEvent.value = ContactUiEvent.ShowToast("Đã cập nhật liên hệ \"${contact.name}\"")
            onSuccess?.invoke()
        }
    }

    fun deleteContact(contact: Contact) {
        viewModelScope.launch {
            if (syncRepository != null) {
                syncRepository.syncDeleteToSystem(contact)
            } else {
                repository.deleteContact(contact.id)
            }
            _uiEvent.value = ContactUiEvent.ShowToast("Đã xóa \"${contact.name}\"")
        }
    }

    fun deleteAllContacts() {
        viewModelScope.launch {
            repository.deleteAllContacts()
            _uiEvent.value = ContactUiEvent.ShowToast("Đã xóa tất cả liên hệ")
        }
    }

    fun getContactById(id: Long): Contact? {
        return filteredContacts.value.find { it.id == id }
            ?: contacts.value.find { it.id == id }
    }

    suspend fun getContactByIdSync(id: Long): Contact? {
        return repository.getContactByIdSync(id)
    }

    fun getContactStreamById(id: Long): Flow<Contact?> {
        return repository.getContactById(id)
    }

    fun startObservingSystemContacts() {
        syncRepository?.startObservingSystemContacts()
    }
}

class ContactViewModelFactory(
    private val repository: ContactRepository,
    private val syncRepository: ContactSyncRepository? = null
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ContactViewModel::class.java)) {
            return ContactViewModel(repository, syncRepository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
