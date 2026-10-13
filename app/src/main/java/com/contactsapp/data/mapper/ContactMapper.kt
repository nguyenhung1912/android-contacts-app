package com.contactsapp.data.mapper

import com.contactsapp.data.local.entity.ContactEntity
import com.contactsapp.data.local.entity.PhoneNumberEntity
import com.contactsapp.data.local.relation.ContactWithPhoneNumbers
import com.contactsapp.model.Contact
import com.contactsapp.model.PhoneNumberItem
import com.contactsapp.model.SyncStatus

fun ContactWithPhoneNumbers.toDomain(): Contact {
    val status = try {
        SyncStatus.valueOf(contact.syncStatus)
    } catch (_: Exception) {
        SyncStatus.SYNCED
    }
    return Contact(
        id = contact.id,
        name = contact.name,
        email = contact.email,
        avatarColor = contact.avatarColor,
        phoneNumbers = phoneNumbers.map { it.toDomain() },
        systemContactId = contact.systemContactId,
        systemRawContactId = contact.systemRawContactId,
        syncStatus = status,
        lastModified = contact.lastModified
    )
}

fun PhoneNumberEntity.toDomain(): PhoneNumberItem {
    return PhoneNumberItem(
        id = id,
        number = number,
        label = label,
        isPrimary = isPrimary
    )
}

fun Contact.toEntity(): ContactEntity {
    return ContactEntity(
        id = id,
        name = name,
        email = email,
        avatarColor = avatarColor,
        systemContactId = systemContactId,
        systemRawContactId = systemRawContactId,
        syncStatus = syncStatus.name,
        lastModified = lastModified
    )
}

fun PhoneNumberItem.toEntity(contactId: Long): PhoneNumberEntity {
    return PhoneNumberEntity(
        id = id,
        contactId = contactId,
        number = number,
        label = label,
        isPrimary = isPrimary
    )
}

fun Contact.toPhoneEntities(contactId: Long = this.id): List<PhoneNumberEntity> {
    return phoneNumbers.map { it.toEntity(contactId) }
}
