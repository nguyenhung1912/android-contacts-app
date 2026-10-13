package com.contactsapp.data.provider

import org.junit.Assert.*
import org.junit.Test

class ContactsAppProviderTest {

    @Test
    fun contract_constantsAreValid() {
        assertEquals("com.contactsapp.provider", ContactsAppContract.AUTHORITY)
        assertEquals("contacts", ContactsAppContract.PATH_CONTACTS)
        assertEquals("content://com.contactsapp.provider/contacts", ContactsAppContract.CONTENT_URI_STRING)
        assertEquals("vnd.android.cursor.dir/vnd.com.contactsapp.provider.contacts", ContactsAppContract.CONTENT_TYPE)
        assertEquals("vnd.android.cursor.item/vnd.com.contactsapp.provider.contacts", ContactsAppContract.CONTENT_ITEM_TYPE)

        val columns = ContactsAppContract.Columns.ALL_COLUMNS
        assertTrue(columns.contains(ContactsAppContract.Columns._ID))
        assertTrue(columns.contains(ContactsAppContract.Columns.NAME))
        assertTrue(columns.contains(ContactsAppContract.Columns.EMAIL))
        assertTrue(columns.contains(ContactsAppContract.Columns.AVATAR_COLOR))
        assertTrue(columns.contains(ContactsAppContract.Columns.PRIMARY_PHONE))
        assertTrue(columns.contains(ContactsAppContract.Columns.PHONE_NUMBERS))
        assertTrue(columns.contains(ContactsAppContract.Columns.SYSTEM_CONTACT_ID))
        assertTrue(columns.contains(ContactsAppContract.Columns.SYSTEM_RAW_CONTACT_ID))
        assertTrue(columns.contains(ContactsAppContract.Columns.SYNC_STATUS))
        assertTrue(columns.contains(ContactsAppContract.Columns.LAST_MODIFIED))
        assertEquals(10, columns.size)
    }

    @Test
    fun provider_codesAndStructureAreValid() {
        assertEquals(100, ContactsAppProvider.CODE_CONTACTS)
        assertEquals(101, ContactsAppProvider.CODE_CONTACT_ID)

        val provider = ContactsAppProvider()
        assertTrue(provider.onCreate())
    }
}
