package com.contactsapp.data.provider

import android.net.TestUri
import org.junit.Assert.*
import org.junit.Test

class ContactsAppProviderTest {

    private val testUri = TestUri()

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
        assertFalse(columns.contains("avatar_color"))
        assertTrue(columns.contains(ContactsAppContract.Columns.PRIMARY_PHONE))
        assertTrue(columns.contains(ContactsAppContract.Columns.PHONE_NUMBERS))
        assertTrue(columns.contains(ContactsAppContract.Columns.SYSTEM_CONTACT_ID))
        assertTrue(columns.contains(ContactsAppContract.Columns.SYSTEM_RAW_CONTACT_ID))
        assertTrue(columns.contains(ContactsAppContract.Columns.SYNC_STATUS))
        assertTrue(columns.contains(ContactsAppContract.Columns.LAST_MODIFIED))
        assertEquals(9, columns.size)
    }

    @Test
    fun provider_codesAndStructureAreValid() {
        assertEquals(100, ContactsAppProvider.CODE_CONTACTS)
        assertEquals(101, ContactsAppProvider.CODE_CONTACT_ID)

        val provider = ContactsAppProvider()
        assertTrue(provider.onCreate())
    }

    @Test(expected = UnsupportedOperationException::class)
    fun provider_insert_throwsUnsupportedOperationException() {
        val provider = ContactsAppProvider()
        provider.insert(testUri, null)
    }

    @Test(expected = UnsupportedOperationException::class)
    fun provider_update_throwsUnsupportedOperationException() {
        val provider = ContactsAppProvider()
        provider.update(testUri, null, null, null)
    }

    @Test(expected = UnsupportedOperationException::class)
    fun provider_delete_throwsUnsupportedOperationException() {
        val provider = ContactsAppProvider()
        provider.delete(testUri, null, null)
    }
}
