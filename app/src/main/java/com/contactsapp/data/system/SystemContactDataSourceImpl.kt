package com.contactsapp.data.system

import android.content.ContentProviderOperation
import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.ContactsContract
import com.contactsapp.model.Contact
import com.contactsapp.model.PhoneNumberItem
import com.contactsapp.model.SyncStatus
import com.contactsapp.util.PermissionUtils
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SystemContactDataSourceImpl(
    private val context: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : SystemContactDataSource {

    private val contentResolver: ContentResolver
        get() = context.contentResolver

    override fun hasPermissions(): Boolean {
        return PermissionUtils.hasContactsPermissions(context)
    }

    override suspend fun readAllSystemContacts(): List<Contact> = withContext(ioDispatcher) {
        if (!hasPermissions()) return@withContext emptyList()

        val uri = ContactsContract.Data.CONTENT_URI
        val projection = arrayOf(
            ContactsContract.Data.CONTACT_ID,
            ContactsContract.Data.RAW_CONTACT_ID,
            ContactsContract.Data.MIMETYPE,
            ContactsContract.Data.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER,
            ContactsContract.CommonDataKinds.Phone.TYPE,
            ContactsContract.CommonDataKinds.Phone.LABEL,
            ContactsContract.CommonDataKinds.Phone.IS_PRIMARY,
            ContactsContract.CommonDataKinds.Email.ADDRESS
        )

        val selection = "${ContactsContract.Data.MIMETYPE} IN (?, ?, ?)"
        val selectionArgs = arrayOf(
            ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE,
            ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE,
            ContactsContract.CommonDataKinds.Email.CONTENT_ITEM_TYPE
        )

        val cursor = try {
            contentResolver.query(
                uri,
                projection,
                selection,
                selectionArgs,
                "${ContactsContract.Data.CONTACT_ID} ASC"
            )
        } catch (_: Exception) {
            null
        } ?: return@withContext emptyList()

        val contactsMap = mutableMapOf<Long, SystemContactAccumulator>()

        cursor.use { c ->
            val contactIdIdx = c.getColumnIndex(ContactsContract.Data.CONTACT_ID)
            val rawContactIdIdx = c.getColumnIndex(ContactsContract.Data.RAW_CONTACT_ID)
            val mimeTypeIdx = c.getColumnIndex(ContactsContract.Data.MIMETYPE)
            val displayNameIdx = c.getColumnIndex(ContactsContract.Data.DISPLAY_NAME)
            val phoneIdx = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
            val phoneTypeIdx = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.TYPE)
            val phoneLabelIdx = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.LABEL)
            val isPrimaryIdx = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.IS_PRIMARY)
            val emailIdx = c.getColumnIndex(ContactsContract.CommonDataKinds.Email.ADDRESS)

            while (c.moveToNext()) {
                val contactId = if (contactIdIdx >= 0) c.getLong(contactIdIdx) else continue
                val accumulator = contactsMap.getOrPut(contactId) {
                    SystemContactAccumulator(contactId = contactId)
                }

                if (rawContactIdIdx >= 0 && !c.isNull(rawContactIdIdx) && accumulator.rawContactId == null) {
                    accumulator.rawContactId = c.getLong(rawContactIdIdx)
                }

                val mimeType = if (mimeTypeIdx >= 0) c.getString(mimeTypeIdx) else ""

                when (mimeType) {
                    ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE -> {
                        val name = if (displayNameIdx >= 0) c.getString(displayNameIdx) else null
                        if (!name.isNullOrBlank()) {
                            accumulator.displayName = name
                        }
                    }
                    ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE -> {
                        val number = if (phoneIdx >= 0) c.getString(phoneIdx) else null
                        if (!number.isNullOrBlank()) {
                            val cleanNumber = number.replace("\\s+".toRegex(), "")
                            val type = if (phoneTypeIdx >= 0) c.getInt(phoneTypeIdx) else ContactsContract.CommonDataKinds.Phone.TYPE_OTHER
                            val customLabel = if (phoneLabelIdx >= 0) c.getString(phoneLabelIdx) else null
                            val isPrimary = if (isPrimaryIdx >= 0) c.getInt(isPrimaryIdx) > 0 else false

                            val label = when (type) {
                                ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE -> "Di động"
                                ContactsContract.CommonDataKinds.Phone.TYPE_WORK -> "Công việc"
                                ContactsContract.CommonDataKinds.Phone.TYPE_HOME -> "Nhà riêng"
                                ContactsContract.CommonDataKinds.Phone.TYPE_CUSTOM -> customLabel ?: "Khác"
                                else -> "Khác"
                            }

                            if (accumulator.phoneNumbers.none { it.number == cleanNumber }) {
                                accumulator.phoneNumbers.add(
                                    PhoneNumberItem(
                                        number = cleanNumber,
                                        label = label,
                                        isPrimary = isPrimary
                                    )
                                )
                            }
                        }
                    }
                    ContactsContract.CommonDataKinds.Email.CONTENT_ITEM_TYPE -> {
                        val email = if (emailIdx >= 0) c.getString(emailIdx) else null
                        if (!email.isNullOrBlank() && accumulator.email == null) {
                            accumulator.email = email
                        }
                    }
                }
            }
        }

        contactsMap.values.map { acc ->
            // Đảm bảo có ít nhất 1 số điện thoại được đánh dấu chính
            val phones = if (acc.phoneNumbers.isNotEmpty() && acc.phoneNumbers.none { it.isPrimary }) {
                acc.phoneNumbers.mapIndexed { i, p -> if (i == 0) p.copy(isPrimary = true) else p }
            } else {
                acc.phoneNumbers
            }

            Contact(
                id = 0L,
                name = acc.displayName.ifBlank { "Không tên" },
                email = acc.email,
                avatarColor = 0xFF2563EB,
                phoneNumbers = phones,
                systemContactId = acc.contactId,
                systemRawContactId = acc.rawContactId,
                syncStatus = SyncStatus.SYNCED,
                lastModified = acc.lastUpdated
            )
        }
    }

    override suspend fun insertSystemContact(contact: Contact): Pair<Long, Long>? = withContext(ioDispatcher) {
        if (!hasPermissions()) return@withContext null

        try {
            val ops = ArrayList<ContentProviderOperation>()
            val rawContactIndex = ops.size

            // Thêm bản ghi RawContact mới
            ops.add(
                ContentProviderOperation.newInsert(ContactsContract.RawContacts.CONTENT_URI)
                    .withValue(ContactsContract.RawContacts.ACCOUNT_TYPE, null)
                    .withValue(ContactsContract.RawContacts.ACCOUNT_NAME, null)
                    .build()
            )

            // Thêm Họ và Tên vào bảng Data
            ops.add(
                ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                    .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, rawContactIndex)
                    .withValue(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE)
                    .withValue(ContactsContract.CommonDataKinds.StructuredName.DISPLAY_NAME, contact.name)
                    .build()
            )

            // Thêm danh sách các Số điện thoại vào Data
            contact.phoneNumbers.forEach { phone ->
                val type = mapLabelToPhoneType(phone.label)
                ops.add(
                    ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                        .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, rawContactIndex)
                        .withValue(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE)
                        .withValue(ContactsContract.CommonDataKinds.Phone.NUMBER, phone.number)
                        .withValue(ContactsContract.CommonDataKinds.Phone.TYPE, type)
                        .withValue(ContactsContract.CommonDataKinds.Phone.IS_PRIMARY, if (phone.isPrimary) 1 else 0)
                        .build()
                )
            }

            // Thêm Email vào Data (nếu có)
            if (!contact.email.isNullOrBlank()) {
                ops.add(
                    ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                        .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, rawContactIndex)
                        .withValue(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.Email.CONTENT_ITEM_TYPE)
                        .withValue(ContactsContract.CommonDataKinds.Email.ADDRESS, contact.email)
                        .withValue(ContactsContract.CommonDataKinds.Email.TYPE, ContactsContract.CommonDataKinds.Email.TYPE_WORK)
                        .build()
                )
            }

            val results = contentResolver.applyBatch(ContactsContract.AUTHORITY, ops)
            val rawContactUri = results[0]?.uri ?: return@withContext null
            val rawContactId = ContentUris.parseId(rawContactUri)
            val contactId = getContactIdFromRawContactId(rawContactId) ?: rawContactId
            Pair(contactId, rawContactId)
        } catch (_: Exception) {
            null
        }
    }

    override suspend fun updateSystemContact(contact: Contact): Boolean = withContext(ioDispatcher) {
        if (!hasPermissions()) return@withContext false

        val rawId = contact.systemRawContactId
            ?: (contact.systemContactId?.let { getRawContactIdFromContactId(it) })
            ?: return@withContext false

        try {
            val ops = ArrayList<ContentProviderOperation>()

            // Cập nhật Họ Tên
            ops.add(
                ContentProviderOperation.newUpdate(ContactsContract.Data.CONTENT_URI)
                    .withSelection(
                        "${ContactsContract.Data.RAW_CONTACT_ID} = ? AND ${ContactsContract.Data.MIMETYPE} = ?",
                        arrayOf(rawId.toString(), ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE)
                    )
                    .withValue(ContactsContract.CommonDataKinds.StructuredName.DISPLAY_NAME, contact.name)
                    .build()
            )

            // Xóa các số điện thoại cũ của RawContact này
            ops.add(
                ContentProviderOperation.newDelete(ContactsContract.Data.CONTENT_URI)
                    .withSelection(
                        "${ContactsContract.Data.RAW_CONTACT_ID} = ? AND ${ContactsContract.Data.MIMETYPE} = ?",
                        arrayOf(rawId.toString(), ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE)
                    )
                    .build()
            )

            // Thêm các số điện thoại mới
            contact.phoneNumbers.forEach { phone ->
                val type = mapLabelToPhoneType(phone.label)
                ops.add(
                    ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                        .withValue(ContactsContract.Data.RAW_CONTACT_ID, rawId)
                        .withValue(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE)
                        .withValue(ContactsContract.CommonDataKinds.Phone.NUMBER, phone.number)
                        .withValue(ContactsContract.CommonDataKinds.Phone.TYPE, type)
                        .withValue(ContactsContract.CommonDataKinds.Phone.IS_PRIMARY, if (phone.isPrimary) 1 else 0)
                        .build()
                )
            }

            // Cập nhật Email (Xóa cũ rồi thêm mới nếu có)
            ops.add(
                ContentProviderOperation.newDelete(ContactsContract.Data.CONTENT_URI)
                    .withSelection(
                        "${ContactsContract.Data.RAW_CONTACT_ID} = ? AND ${ContactsContract.Data.MIMETYPE} = ?",
                        arrayOf(rawId.toString(), ContactsContract.CommonDataKinds.Email.CONTENT_ITEM_TYPE)
                    )
                    .build()
            )

            if (!contact.email.isNullOrBlank()) {
                ops.add(
                    ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                        .withValue(ContactsContract.Data.RAW_CONTACT_ID, rawId)
                        .withValue(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.Email.CONTENT_ITEM_TYPE)
                        .withValue(ContactsContract.CommonDataKinds.Email.ADDRESS, contact.email)
                        .withValue(ContactsContract.CommonDataKinds.Email.TYPE, ContactsContract.CommonDataKinds.Email.TYPE_WORK)
                        .build()
                )
            }

            contentResolver.applyBatch(ContactsContract.AUTHORITY, ops)
            true
        } catch (_: Exception) {
            false
        }
    }

    override suspend fun deleteSystemContact(
        systemContactId: Long?,
        systemRawContactId: Long?
    ): Boolean = withContext(ioDispatcher) {
        if (!hasPermissions()) return@withContext false

        try {
            var deleted = false
            if (systemRawContactId != null && systemRawContactId > 0) {
                val uri = ContentUris.withAppendedId(ContactsContract.RawContacts.CONTENT_URI, systemRawContactId)
                val rows = contentResolver.delete(uri, null, null)
                if (rows > 0) deleted = true
            }
            if (!deleted && systemContactId != null && systemContactId > 0) {
                val uri = Uri.withAppendedPath(ContactsContract.Contacts.CONTENT_URI, systemContactId.toString())
                val rows = contentResolver.delete(uri, null, null)
                if (rows > 0) deleted = true
            }
            deleted
        } catch (_: Exception) {
            false
        }
    }

    private fun getContactIdFromRawContactId(rawContactId: Long): Long? {
        val cursor = contentResolver.query(
            ContentUris.withAppendedId(ContactsContract.RawContacts.CONTENT_URI, rawContactId),
            arrayOf(ContactsContract.RawContacts.CONTACT_ID),
            null, null, null
        ) ?: return null
        return cursor.use {
            if (it.moveToFirst() && !it.isNull(0)) it.getLong(0) else null
        }
    }

    private fun getRawContactIdFromContactId(contactId: Long): Long? {
        val cursor = contentResolver.query(
            ContactsContract.RawContacts.CONTENT_URI,
            arrayOf(ContactsContract.RawContacts._ID),
            "${ContactsContract.RawContacts.CONTACT_ID} = ?",
            arrayOf(contactId.toString()),
            null
        ) ?: return null
        return cursor.use {
            if (it.moveToFirst() && !it.isNull(0)) it.getLong(0) else null
        }
    }

    private fun mapLabelToPhoneType(label: String): Int {
        return when (label.trim().lowercase()) {
            "di động" -> ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE
            "công việc" -> ContactsContract.CommonDataKinds.Phone.TYPE_WORK
            "nhà riêng" -> ContactsContract.CommonDataKinds.Phone.TYPE_HOME
            else -> ContactsContract.CommonDataKinds.Phone.TYPE_OTHER
        }
    }

    private data class SystemContactAccumulator(
        val contactId: Long,
        var rawContactId: Long? = null,
        var displayName: String = "",
        var email: String? = null,
        var lastUpdated: Long = System.currentTimeMillis(),
        val phoneNumbers: MutableList<PhoneNumberItem> = mutableListOf()
    )
}
