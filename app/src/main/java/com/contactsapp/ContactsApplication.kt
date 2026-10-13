package com.contactsapp

import android.app.Application
import com.contactsapp.data.local.database.AppDatabase
import com.contactsapp.data.repository.ContactRepository
import com.contactsapp.data.repository.ContactRepositoryImpl

class ContactsApplication : Application() {

    val database: AppDatabase by lazy {
        AppDatabase.getDatabase(this)
    }

    val contactRepository: ContactRepository by lazy {
        ContactRepositoryImpl(database.contactDao())
    }

    val systemContactDataSource: com.contactsapp.data.system.SystemContactDataSource by lazy {
        com.contactsapp.data.system.SystemContactDataSourceImpl(this)
    }

    val syncRepository: com.contactsapp.data.sync.ContactSyncRepository by lazy {
        com.contactsapp.data.sync.ContactSyncRepositoryImpl(
            context = this,
            contactRepository = contactRepository,
            systemContactDataSource = systemContactDataSource
        )
    }

    override fun onCreate() {
        super.onCreate()
        if (com.contactsapp.util.PermissionUtils.hasContactsPermissions(this)) {
            syncRepository.startObservingSystemContacts()
        }
    }
}
