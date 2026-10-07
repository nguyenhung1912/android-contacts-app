package com.contactsapp.data.mapper

import com.contactsapp.data.local.entity.ContactEntity
import com.contactsapp.data.local.entity.PhoneNumberEntity
import com.contactsapp.data.local.relation.ContactWithPhoneNumbers
import com.contactsapp.model.Contact
import com.contactsapp.model.PhoneNumberItem

fun ContactWithPhoneNumbers.toDomain(): Contact {
    return Contact(
        id = contact.id,
        name = contact.name,
        email = contact.email,
        avatarColor = contact.avatarColor,
        phoneNumbers = phoneNumbers.map { it.toDomain() }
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
        avatarColor = avatarColor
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
