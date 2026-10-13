package com.contactsapp.data.provider

import android.content.ContentProvider
import android.content.ContentUris
import android.content.ContentValues
import android.content.UriMatcher
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import com.contactsapp.data.local.database.AppDatabase
import com.contactsapp.data.local.entity.ContactEntity
import com.contactsapp.data.local.relation.ContactWithPhoneNumbers
import com.contactsapp.data.local.entity.PhoneNumberEntity
import com.contactsapp.model.SyncStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking

/**
 * Custom ContentProvider của ứng dụng Danh bạ.
 * Cho phép các ứng dụng khác trên thiết bị truy vấn, thêm, sửa, xóa danh bạ được lưu
 * trong Room Database thông qua URI chuẩn:
 * - Danh sách: content://com.contactsapp.provider/contacts
 * - Chi tiết: content://com.contactsapp.provider/contacts/#
 */
open class ContactsAppProvider : ContentProvider() {

    internal var databaseOverride: AppDatabase? = null

    protected val database: AppDatabase
        get() = databaseOverride ?: AppDatabase.getDatabase(context!!.applicationContext)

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

    override fun onCreate(): Boolean {
        return true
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

        runBlocking(Dispatchers.IO) {
            val contacts: List<ContactWithPhoneNumbers> = when (match) {
                CODE_CONTACT_ID -> {
                    val id = ContentUris.parseId(uri)
                    val single = database.contactDao().getContactWithPhonesByIdSync(id)
                    if (single != null) listOf(single) else emptyList()
                }
                CODE_CONTACTS -> {
                    database.contactDao().getAllContactsWithPhonesSync()
                }
                else -> emptyList()
            }

            for (item in contacts) {
                val contact = item.contact
                val phones = item.phoneNumbers
                val primaryPhone = phones.find { it.isPrimary }?.number ?: phones.firstOrNull()?.number
                val phonesFormatted = phones.joinToString("; ") { "${it.number} (${it.label})" }

                val row = matrixCursor.newRow()
                for (col in cols) {
                    when (col) {
                        ContactsAppContract.Columns._ID -> row.add(contact.id)
                        ContactsAppContract.Columns.NAME -> row.add(contact.name)
                        ContactsAppContract.Columns.EMAIL -> row.add(contact.email)
                        ContactsAppContract.Columns.AVATAR_COLOR -> row.add(contact.avatarColor)
                        ContactsAppContract.Columns.PRIMARY_PHONE -> row.add(primaryPhone)
                        ContactsAppContract.Columns.PHONE_NUMBERS -> row.add(phonesFormatted)
                        ContactsAppContract.Columns.SYSTEM_CONTACT_ID -> row.add(contact.systemContactId)
                        ContactsAppContract.Columns.SYSTEM_RAW_CONTACT_ID -> row.add(contact.systemRawContactId)
                        ContactsAppContract.Columns.SYNC_STATUS -> row.add(contact.syncStatus)
                        ContactsAppContract.Columns.LAST_MODIFIED -> row.add(contact.lastModified)
                        else -> row.add(null)
                    }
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
        val ctx = context
        if (uriMatcher.match(uri) != CODE_CONTACTS) {
            throw IllegalArgumentException("Unsupported URI for insert: $uri")
        }
        if (values == null) return null

        val name = values.getAsString(ContactsAppContract.Columns.NAME) ?: "Không tên"
        val email = values.getAsString(ContactsAppContract.Columns.EMAIL)
        val avatarColor = values.getAsLong(ContactsAppContract.Columns.AVATAR_COLOR) ?: 0xFF2563EBL
        val phoneStr = values.getAsString(ContactsAppContract.Columns.PRIMARY_PHONE)
            ?: values.getAsString(ContactsAppContract.Columns.PHONE_NUMBERS)

        val phoneList = if (!phoneStr.isNullOrBlank()) {
            listOf(PhoneNumberEntity(contactId = 0, number = phoneStr, label = "Di động", isPrimary = true))
        } else {
            emptyList()
        }

        val newId = runBlocking(Dispatchers.IO) {
            val entity = ContactEntity(
                name = name,
                email = email,
                avatarColor = avatarColor,
                syncStatus = SyncStatus.PENDING_INSERT.name,
                lastModified = System.currentTimeMillis()
            )
            database.contactDao().insertContactWithPhones(entity, phoneList)
        }

        val newUri = ContentUris.withAppendedId(ContactsAppContract.CONTENT_URI, newId)
        if (ctx != null) {
            try {
                ctx.contentResolver.notifyChange(newUri, null)
                ctx.contentResolver.notifyChange(ContactsAppContract.CONTENT_URI, null)
            } catch (_: Exception) {
            }
        }
        return newUri
    }

    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?
    ): Int {
        val ctx = context
        val match = uriMatcher.match(uri)
        if (match != CODE_CONTACT_ID && match != CODE_CONTACTS) {
            throw IllegalArgumentException("Unsupported URI for update: $uri")
        }
        if (values == null) return 0

        val targetId = if (match == CODE_CONTACT_ID) {
            ContentUris.parseId(uri)
        } else {
            values.getAsLong(ContactsAppContract.Columns._ID) ?: return 0
        }

        val updated = runBlocking(Dispatchers.IO) {
            val existing = database.contactDao().getContactWithPhonesByIdSync(targetId) ?: return@runBlocking 0
            val name = values.getAsString(ContactsAppContract.Columns.NAME) ?: existing.contact.name
            val email = if (values.containsKey(ContactsAppContract.Columns.EMAIL)) {
                values.getAsString(ContactsAppContract.Columns.EMAIL)
            } else {
                existing.contact.email
            }
            val phoneStr = values.getAsString(ContactsAppContract.Columns.PRIMARY_PHONE)

            val updatedPhones = if (!phoneStr.isNullOrBlank()) {
                listOf(PhoneNumberEntity(contactId = targetId, number = phoneStr, label = "Di động", isPrimary = true))
            } else {
                existing.phoneNumbers
            }

            val updatedContact = existing.contact.copy(
                name = name,
                email = email,
                syncStatus = SyncStatus.PENDING_UPDATE.name,
                lastModified = System.currentTimeMillis()
            )
            database.contactDao().updateContactWithPhones(updatedContact, updatedPhones)
            1
        }

        if (updated > 0 && ctx != null) {
            try {
                ctx.contentResolver.notifyChange(uri, null)
                ctx.contentResolver.notifyChange(ContactsAppContract.CONTENT_URI, null)
            } catch (_: Exception) {
            }
        }
        return updated
    }

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int {
        val ctx = context
        val match = uriMatcher.match(uri)
        val rowsDeleted = runBlocking(Dispatchers.IO) {
            when (match) {
                CODE_CONTACT_ID -> {
                    val id = ContentUris.parseId(uri)
                    database.contactDao().deleteContactById(id)
                    1
                }
                CODE_CONTACTS -> {
                    database.contactDao().deleteAllContacts()
                    1
                }
                else -> throw IllegalArgumentException("Unsupported URI for delete: $uri")
            }
        }

        if (rowsDeleted > 0 && ctx != null) {
            try {
                ctx.contentResolver.notifyChange(uri, null)
                ctx.contentResolver.notifyChange(ContactsAppContract.CONTENT_URI, null)
            } catch (_: Exception) {
            }
        }
        return rowsDeleted
    }
}
