package com.contactsapp.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "contacts",
    indices = [
        Index(value = ["systemContactId"]),
        Index(value = ["systemRawContactId"])
    ]
)
data class ContactEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val email: String? = null,
    val avatarColor: Long = 0xFF2563EB,
    val systemContactId: Long? = null,
    val systemRawContactId: Long? = null,
    val syncStatus: String = "SYNCED",
    val lastModified: Long = System.currentTimeMillis(),
    val createdAt: Long = System.currentTimeMillis()
)
