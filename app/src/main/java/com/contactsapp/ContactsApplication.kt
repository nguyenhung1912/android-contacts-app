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

    override fun onCreate() {
        super.onCreate()
    }
}
