package com.contactsapp.data.provider

import android.content.ContentProvider
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.UriMatcher
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import com.contactsapp.ContactsApplication
import com.contactsapp.data.local.database.AppDatabase
import com.contactsapp.data.repository.ContactRepository
import com.contactsapp.data.repository.ContactRepositoryImpl
import com.contactsapp.model.Contact
import com.contactsapp.model.SyncStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

open class ContactsAppProvider : ContentProvider() {

    internal var databaseOverride: AppDatabase? = null
    internal var repositoryOverride: ContactRepository? = null

    protected val database: AppDatabase
        get() = databaseOverride ?: AppDatabase.getDatabase(context!!.applicationContext)

    protected val repository: ContactRepository
        get() = repositoryOverride
            ?: (context?.applicationContext as? ContactsApplication)?.contactRepository
            ?: ContactRepositoryImpl(database.contactDao())

    private val providerScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var observerJob: Job? = null

    companion object {
        const val CODE_CONTACTS = 100
        const val CODE_CONTACT_ID = 101

        val uriMatcher: UriMatcher by lazy {
            UriMatcher(UriMatcher.NO_MATCH).apply {
                addURI(ContactsAppContract.AUTHORITY, ContactsAppContract.PATH_CONTACTS, CODE_CONTACTS)
                addURI(ContactsAppContract.AUTHORITY, "${ContactsAppContract.PATH_CONTACTS}/#", CODE_CONTACT_ID)
            }
        }
    }

    private fun getSafeContext(): Context? {
        return try {
            context
        } catch (_: RuntimeException) {
            null
        }
    }

    override fun onCreate(): Boolean {
        val ctx = getSafeContext() ?: return true
        startObservingFlow(ctx)
        return true
    }

    private fun startObservingFlow(ctx: Context) {
        observerJob?.cancel()
        observerJob = providerScope.launch {
            try {
                // Lắng nghe thay đổi dữ liệu từ Room và thông báo cho các Cursor đang mở
                repository.getContactsStream().drop(1).collect {
                    try {
                        ctx.contentResolver.notifyChange(ContactsAppContract.CONTENT_URI, null)
                    } catch (_: Exception) {
                    }
                }
            } catch (_: Exception) {
            }
        }
    }

    override fun getType(uri: Uri): String? {
        return when (uriMatcher.match(uri)) {
            CODE_CONTACTS -> ContactsAppContract.CONTENT_TYPE
            CODE_CONTACT_ID -> ContactsAppContract.CONTENT_ITEM_TYPE
            else -> null
        }
    }

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?
    ): Cursor? {
        val ctx = context
        val match = uriMatcher.match(uri)
        if (match != CODE_CONTACTS && match != CODE_CONTACT_ID) {
            throw IllegalArgumentException("Unknown URI: $uri")
        }

        val cols = projection ?: ContactsAppContract.Columns.ALL_COLUMNS
        val matrixCursor = MatrixCursor(cols)

        val contacts: List<Contact> = runBlocking(Dispatchers.IO) {
            when (match) {
                CODE_CONTACT_ID -> {
                    val id = ContentUris.parseId(uri)
                    val single = repository.getContactByIdSync(id)
                    if (single != null && single.syncStatus != SyncStatus.PENDING_DELETE) {
                        listOf(single)
                    } else {
                        emptyList()
                    }
                }
                CODE_CONTACTS -> {
                    repository.getAllContactsSync().filter { it.syncStatus != SyncStatus.PENDING_DELETE }
                }
                else -> emptyList()
            }
        }

        val sortedContacts = if (sortOrder?.contains("DESC", ignoreCase = true) == true) {
            contacts.sortedByDescending { it.name }
        } else {
            contacts.sortedBy { it.name }
        }

        for (contact in sortedContacts) {
            val phonesFormatted = contact.phoneNumbers.joinToString("; ") { "${it.number} (${it.label})" }
            val row = matrixCursor.newRow()
            for (col in cols) {
                when (col) {
                    ContactsAppContract.Columns._ID -> row.add(contact.id)
                    ContactsAppContract.Columns.NAME -> row.add(contact.name)
                    ContactsAppContract.Columns.EMAIL -> row.add(contact.email)
                    ContactsAppContract.Columns.PRIMARY_PHONE -> row.add(contact.phoneNumber.ifEmpty { null })
                    ContactsAppContract.Columns.PHONE_NUMBERS -> row.add(phonesFormatted.ifEmpty { null })
                    ContactsAppContract.Columns.SYSTEM_CONTACT_ID -> row.add(contact.systemContactId)
                    ContactsAppContract.Columns.SYSTEM_RAW_CONTACT_ID -> row.add(contact.systemRawContactId)
                    ContactsAppContract.Columns.SYNC_STATUS -> row.add(contact.syncStatus.name)
                    ContactsAppContract.Columns.LAST_MODIFIED -> row.add(contact.lastModified)
                    else -> row.add(null)
                }
            }
        }

        if (ctx != null) {
            try {
                matrixCursor.setNotificationUri(ctx.contentResolver, uri)
            } catch (_: Exception) {
            }
        }
        return matrixCursor
    }

    override fun insert(uri: Uri, values: ContentValues?): Uri? {
        throw UnsupportedOperationException("ContactsAppProvider is read-only")
    }

    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?
    ): Int {
        throw UnsupportedOperationException("ContactsAppProvider is read-only")
    }

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int {
        throw UnsupportedOperationException("ContactsAppProvider is read-only")
    }
}
