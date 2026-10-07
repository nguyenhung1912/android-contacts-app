package com.contactsapp.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "contacts")
data class ContactEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val email: String? = null,
    val avatarColor: Long = 0xFF2563EB,
    val createdAt: Long = System.currentTimeMillis()
)
