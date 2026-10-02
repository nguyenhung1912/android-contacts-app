package com.contactsapp.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.contactsapp.model.Contact
import com.contactsapp.model.getSampleContacts
import kotlinx.coroutines.flow.*
import java.text.Collator
import java.util.Locale

class ContactViewModel : ViewModel() {

    private val collator: Collator = Collator.getInstance(Locale.forLanguageTag("vi-VN")).apply {
        strength = Collator.PRIMARY
    }

    private val _contacts = MutableStateFlow(getSampleContacts())
    val contacts: StateFlow<List<Contact>> = _contacts.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val filteredContacts: StateFlow<List<Contact>> = combine(
        _contacts, _searchQuery
    ) { contactList, query ->
        val filtered = if (query.isBlank()) {
            contactList
        } else {
            contactList.filter { contact ->
                contact.name.contains(query, ignoreCase = true) ||
                contact.phoneNumber.contains(query, ignoreCase = true)
            }
        }
        filtered.sortedWith { c1, c2 -> collator.compare(c1.name, c2.name) }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = getSampleContacts().sortedWith { c1, c2 ->
            Collator.getInstance(Locale.forLanguageTag("vi-VN")).compare(c1.name, c2.name)
        }
    )

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun addContact(name: String, phoneNumber: String) {
        val nextId = (_contacts.value.maxOfOrNull { it.id } ?: 0) + 1
        val newContact = Contact(id = nextId, name = name, phoneNumber = phoneNumber)
        _contacts.value = _contacts.value + newContact
    }

    fun updateContact(id: Int, name: String, phoneNumber: String) {
        _contacts.value = _contacts.value.map { contact ->
            if (contact.id == id) {
                contact.copy(name = name, phoneNumber = phoneNumber)
            } else {
                contact
            }
        }
    }

    fun deleteContact(contact: Contact) {
        _contacts.value = _contacts.value.filter { it.id != contact.id }
    }

    fun deleteAllContacts() {
        _contacts.value = emptyList()
    }

    fun sortContactsAZ() {
        _contacts.value = _contacts.value.sortedWith { c1, c2 -> collator.compare(c1.name, c2.name) }
    }

    fun sortContactsZA() {
        _contacts.value = _contacts.value.sortedWith { c1, c2 -> collator.compare(c2.name, c1.name) }
    }

    fun getContactById(id: Int): Contact? {
        return _contacts.value.find { it.id == id }
    }
}
