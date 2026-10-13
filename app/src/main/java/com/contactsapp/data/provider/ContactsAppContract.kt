package com.contactsapp.data.provider

import android.net.Uri
import android.provider.BaseColumns

/**
 * Contract định nghĩa Authority, URI và các cột dữ liệu
 * của Custom ContentProvider để chia sẻ dữ liệu Room CSDL danh bạ ra các ứng dụng khác.
 */
object ContactsAppContract {
    const val AUTHORITY = "com.contactsapp.provider"
    const val PATH_CONTACTS = "contacts"
    const val CONTENT_URI_STRING = "content://$AUTHORITY/$PATH_CONTACTS"

    val CONTENT_URI: Uri
        get() = Uri.parse(CONTENT_URI_STRING)

    const val CONTENT_TYPE = "vnd.android.cursor.dir/vnd.com.contactsapp.provider.contacts"
    const val CONTENT_ITEM_TYPE = "vnd.android.cursor.item/vnd.com.contactsapp.provider.contacts"

    object Columns : BaseColumns {
        const val _ID = BaseColumns._ID
        const val NAME = "name"
        const val EMAIL = "email"
        const val AVATAR_COLOR = "avatar_color"
        const val PRIMARY_PHONE = "primary_phone"
        const val PHONE_NUMBERS = "phone_numbers"
        const val SYSTEM_CONTACT_ID = "system_contact_id"
        const val SYSTEM_RAW_CONTACT_ID = "system_raw_contact_id"
        const val SYNC_STATUS = "sync_status"
        const val LAST_MODIFIED = "last_modified"

        val ALL_COLUMNS = arrayOf(
            _ID,
            NAME,
            EMAIL,
            AVATAR_COLOR,
            PRIMARY_PHONE,
            PHONE_NUMBERS,
            SYSTEM_CONTACT_ID,
            SYSTEM_RAW_CONTACT_ID,
            SYNC_STATUS,
            LAST_MODIFIED
        )
    }
}
