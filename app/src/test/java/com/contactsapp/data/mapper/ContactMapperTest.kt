package com.contactsapp.data.mapper

import com.contactsapp.data.local.entity.ContactEntity
import com.contactsapp.data.local.entity.PhoneNumberEntity
import com.contactsapp.data.local.relation.ContactWithPhoneNumbers
import com.contactsapp.model.Contact
import com.contactsapp.model.PhoneNumberItem
import org.junit.Assert.*
import org.junit.Test

class ContactMapperTest {

    @Test
    fun toDomain_mapsContactAndMultiplePhoneNumbersCorrectly() {
        val contactEntity = ContactEntity(
            id = 10L,
            name = "Trần Văn Bình",
            email = "binh.tran@test.com",
            avatarColor = 0xFF123456,
            systemContactId = 555L,
            systemRawContactId = 666L,
            syncStatus = "SYNCED",
            lastModified = 1700000000L
        )
        val phoneEntities = listOf(
            PhoneNumberEntity(id = 1L, contactId = 10L, number = "0901112222", label = "Di động", isPrimary = true),
            PhoneNumberEntity(id = 2L, contactId = 10L, number = "0243888999", label = "Công việc", isPrimary = false)
        )
        val relation = ContactWithPhoneNumbers(contact = contactEntity, phoneNumbers = phoneEntities)

        val domain = relation.toDomain()

        assertEquals(10L, domain.id)
        assertEquals("Trần Văn Bình", domain.name)
        assertEquals("binh.tran@test.com", domain.email)
        assertEquals(0xFF123456, domain.avatarColor)
        assertEquals(555L, domain.systemContactId)
        assertEquals(666L, domain.systemRawContactId)
        assertEquals(com.contactsapp.model.SyncStatus.SYNCED, domain.syncStatus)
        assertEquals(1700000000L, domain.lastModified)
        assertEquals(2, domain.phoneNumbers.size)
        assertEquals("0901112222", domain.phoneNumber) // Primary number
        assertEquals("Di động", domain.phoneNumbers[0].label)
        assertTrue(domain.phoneNumbers[0].isPrimary)
        assertEquals("Công việc", domain.phoneNumbers[1].label)
        assertFalse(domain.phoneNumbers[1].isPrimary)
    }

    @Test
    fun toEntity_and_toPhoneEntities_mapDomainToEntitiesCorrectly() {
        val domain = Contact(
            id = 25L,
            name = "Lê Thị Mai",
            email = "mai.le@test.com",
            avatarColor = 0xFFAABBCC,
            phoneNumbers = listOf(
                PhoneNumberItem(id = 1L, number = "0912334455", label = "Nhà riêng", isPrimary = false),
                PhoneNumberItem(id = 2L, number = "0987654321", label = "Di động", isPrimary = true)
            ),
            systemContactId = 888L,
            systemRawContactId = 999L,
            syncStatus = com.contactsapp.model.SyncStatus.PENDING_UPDATE,
            lastModified = 1710000000L
        )

        val entity = domain.toEntity()
        assertEquals(25L, entity.id)
        assertEquals("Lê Thị Mai", entity.name)
        assertEquals("mai.le@test.com", entity.email)
        assertEquals(0xFFAABBCC, entity.avatarColor)
        assertEquals(888L, entity.systemContactId)
        assertEquals(999L, entity.systemRawContactId)
        assertEquals("PENDING_UPDATE", entity.syncStatus)
        assertEquals(1710000000L, entity.lastModified)

        val phoneEntities = domain.toPhoneEntities(contactId = 25L)
        assertEquals(2, phoneEntities.size)
        assertEquals(25L, phoneEntities[0].contactId)
        assertEquals("0912334455", phoneEntities[0].number)
        assertEquals(25L, phoneEntities[1].contactId)
        assertEquals("0987654321", phoneEntities[1].number)
    }

    @Test
    fun contact_phoneNumberGetter_handlesFallbackCorrectly() {
        // Trường hợp 1: Có số chính rõ ràng
        val contactWithPrimary = Contact(
            id = 1L,
            name = "Test 1",
            phoneNumbers = listOf(
                PhoneNumberItem(number = "0111", isPrimary = false),
                PhoneNumberItem(number = "0222", isPrimary = true)
            )
        )
        assertEquals("0222", contactWithPrimary.phoneNumber)

        // Trường hợp 2: Không có số nào được đánh dấu là chính -> lấy số đầu tiên
        val contactWithoutPrimary = Contact(
            id = 2L,
            name = "Test 2",
            phoneNumbers = listOf(
                PhoneNumberItem(number = "0333", isPrimary = false),
                PhoneNumberItem(number = "0444", isPrimary = false)
            )
        )
        assertEquals("0333", contactWithoutPrimary.phoneNumber)

        // Trường hợp 3: Danh sách số rỗng -> trả về chuỗi rỗng
        val contactEmpty = Contact(id = 3L, name = "Test 3", phoneNumbers = emptyList())
        assertEquals("", contactEmpty.phoneNumber)
    }
}
