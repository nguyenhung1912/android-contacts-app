package com.contactsapp.model

import android.provider.ContactsContract
import org.junit.Assert.*
import org.junit.Test

class PhoneLabelTest {

    @Test
    fun phoneLabel_hasExpectedDisplayNamesAndTypes() {
        assertEquals("Di động", PhoneLabel.MOBILE.displayName)
        assertEquals(ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE, PhoneLabel.MOBILE.systemType)

        assertEquals("Công việc", PhoneLabel.WORK.displayName)
        assertEquals(ContactsContract.CommonDataKinds.Phone.TYPE_WORK, PhoneLabel.WORK.systemType)

        assertEquals("Nhà riêng", PhoneLabel.HOME.displayName)
        assertEquals(ContactsContract.CommonDataKinds.Phone.TYPE_HOME, PhoneLabel.HOME.systemType)

        assertEquals("Khác", PhoneLabel.OTHER.displayName)
        assertEquals(ContactsContract.CommonDataKinds.Phone.TYPE_OTHER, PhoneLabel.OTHER.systemType)
    }

    @Test
    fun fromDisplayName_mapsAccuratelyAndHandlesFallbacks() {
        assertEquals(PhoneLabel.MOBILE, PhoneLabel.fromDisplayName("Di động"))
        assertEquals(PhoneLabel.MOBILE, PhoneLabel.fromDisplayName("  di động  "))
        assertEquals(PhoneLabel.WORK, PhoneLabel.fromDisplayName("Công việc"))
        assertEquals(PhoneLabel.HOME, PhoneLabel.fromDisplayName("Nhà riêng"))
        assertEquals(PhoneLabel.OTHER, PhoneLabel.fromDisplayName("Khác"))

        // Null or blank falls back to DEFAULT (MOBILE)
        assertEquals(PhoneLabel.DEFAULT, PhoneLabel.fromDisplayName(null))
        assertEquals(PhoneLabel.DEFAULT, PhoneLabel.fromDisplayName(""))
        assertEquals(PhoneLabel.DEFAULT, PhoneLabel.fromDisplayName("   "))

        // Unknown display name falls back to OTHER
        assertEquals(PhoneLabel.OTHER, PhoneLabel.fromDisplayName("Tùy chỉnh cá nhân"))
    }

    @Test
    fun fromSystemType_mapsAndroidContactContractTypes() {
        assertEquals(PhoneLabel.MOBILE, PhoneLabel.fromSystemType(ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE))
        assertEquals(PhoneLabel.WORK, PhoneLabel.fromSystemType(ContactsContract.CommonDataKinds.Phone.TYPE_WORK))
        assertEquals(PhoneLabel.HOME, PhoneLabel.fromSystemType(ContactsContract.CommonDataKinds.Phone.TYPE_HOME))
        assertEquals(PhoneLabel.OTHER, PhoneLabel.fromSystemType(ContactsContract.CommonDataKinds.Phone.TYPE_OTHER))

        // Unknown type maps to OTHER
        assertEquals(PhoneLabel.OTHER, PhoneLabel.fromSystemType(999))
    }

    @Test
    fun allLabels_containsFourMainLabelsInOrder() {
        val expected = listOf("Di động", "Công việc", "Nhà riêng", "Khác")
        assertEquals(expected, PhoneLabel.ALL_LABELS)
    }
}
