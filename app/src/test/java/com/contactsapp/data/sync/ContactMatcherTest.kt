package com.contactsapp.data.sync

import com.contactsapp.model.Contact
import com.contactsapp.model.PhoneNumberItem
import org.junit.Assert.*
import org.junit.Test

class ContactMatcherTest {

    @Test
    fun cleanPhone_removesDashesSpacesParentheses() {
        assertEquals("0912345678", ContactMatcher.cleanPhone("091-234-5678"))
        assertEquals("+84912345678", ContactMatcher.cleanPhone("+84 (912) 345 678"))
        assertEquals("0901", ContactMatcher.cleanPhone("  0901  "))
    }

    @Test
    fun isMatchByPhoneOrName_matchesWhenAnyPhoneMatches() {
        val contact1 = Contact(
            name = "Nguyen Van A",
            phoneNumbers = listOf(PhoneNumberItem(number = "091-234-5678"))
        )
        val contact2 = Contact(
            name = "A. Nguyen",
            phoneNumbers = listOf(
                PhoneNumberItem(number = "098-000-0000"),
                PhoneNumberItem(number = "0912345678")
            )
        )

        assertTrue(ContactMatcher.isMatchByPhoneOrName(contact1, contact2))
    }

    @Test
    fun isMatchByPhoneOrName_matchesWhenNameAndEmailMatch_evenIfPhonesDiffer() {
        val contact1 = Contact(
            name = "Nguyen Van A",
            email = "a@example.com",
            phoneNumbers = emptyList()
        )
        val contact2 = Contact(
            name = "nguyen van a ",
            email = "A@example.com",
            phoneNumbers = emptyList()
        )

        assertTrue(ContactMatcher.isMatchByPhoneOrName(contact1, contact2))
    }

    @Test
    fun isMatchByPhoneOrName_returnsFalseWhenNoPhoneAndDifferentEmail() {
        val contact1 = Contact(
            name = "Nguyen Van A",
            email = "a1@example.com",
            phoneNumbers = emptyList()
        )
        val contact2 = Contact(
            name = "Nguyen Van A",
            email = "a2@example.com",
            phoneNumbers = emptyList()
        )

        assertFalse(ContactMatcher.isMatchByPhoneOrName(contact1, contact2))
    }

    @Test
    fun isContentDifferent_returnsFalseForIdenticalContacts() {
        val c1 = Contact(
            name = "Le B",
            email = "b@gmail.com",
            phoneNumbers = listOf(PhoneNumberItem(number = "0901", label = "Di động"))
        )
        val c2 = Contact(
            name = "Le B",
            email = "b@gmail.com",
            phoneNumbers = listOf(PhoneNumberItem(number = "090-1", label = "Di động"))
        )

        assertFalse(ContactMatcher.isContentDifferent(c1, c2))
    }

    @Test
    fun isContentDifferent_returnsTrueWhenPhoneOrLabelChanges() {
        val c1 = Contact(
            name = "Le B",
            phoneNumbers = listOf(PhoneNumberItem(number = "0901", label = "Di động"))
        )
        val c2 = Contact(
            name = "Le B",
            phoneNumbers = listOf(PhoneNumberItem(number = "0901", label = "Công việc"))
        )

        assertTrue(ContactMatcher.isContentDifferent(c1, c2))
    }
}
