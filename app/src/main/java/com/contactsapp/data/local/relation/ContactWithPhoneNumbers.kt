package com.contactsapp.data.local.relation

import androidx.room.Embedded
import androidx.room.Relation
import com.contactsapp.data.local.entity.ContactEntity
import com.contactsapp.data.local.entity.PhoneNumberEntity

data class ContactWithPhoneNumbers(
    @Embedded
    val contact: ContactEntity,

    @Relation(
        parentColumn = "id",
        entityColumn = "contactId"
    )
    val phoneNumbers: List<PhoneNumberEntity>
)
