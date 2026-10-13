package com.contactsapp.data.local.dao

import androidx.room.*
import com.contactsapp.data.local.entity.ContactEntity
import com.contactsapp.data.local.entity.PhoneNumberEntity
import com.contactsapp.data.local.relation.ContactWithPhoneNumbers
import kotlinx.coroutines.flow.Flow

@Dao
interface ContactDao {

    @Transaction
    @Query("SELECT * FROM contacts WHERE syncStatus != 'PENDING_DELETE' ORDER BY name ASC")
    fun getAllContactsWithPhones(): Flow<List<ContactWithPhoneNumbers>>

    @Transaction
    @Query("SELECT * FROM contacts WHERE id = :contactId AND syncStatus != 'PENDING_DELETE'")
    fun getContactWithPhonesById(contactId: Long): Flow<ContactWithPhoneNumbers?>

    @Transaction
    @Query("SELECT * FROM contacts WHERE id = :contactId")
    suspend fun getContactWithPhonesByIdSync(contactId: Long): ContactWithPhoneNumbers?

    @Transaction
    @Query("""
        SELECT DISTINCT c.* FROM contacts c 
        LEFT JOIN phone_numbers p ON c.id = p.contactId 
        WHERE c.syncStatus != 'PENDING_DELETE' 
          AND (c.name LIKE '%' || :query || '%' OR p.number LIKE '%' || :query || '%')
        ORDER BY c.name ASC
    """)
    fun searchContactsWithPhones(query: String): Flow<List<ContactWithPhoneNumbers>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContact(contact: ContactEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPhoneNumbers(phoneNumbers: List<PhoneNumberEntity>): List<Long>

    @Update
    suspend fun updateContact(contact: ContactEntity)

    @Delete
    suspend fun deleteContact(contact: ContactEntity)

    @Query("DELETE FROM contacts WHERE id = :contactId")
    suspend fun deleteContactById(contactId: Long)

    @Query("DELETE FROM contacts")
    suspend fun deleteAllContacts()

    @Query("DELETE FROM phone_numbers WHERE contactId = :contactId")
    suspend fun deletePhoneNumbersByContactId(contactId: Long)

    @Transaction
    suspend fun insertContactWithPhones(
        contact: ContactEntity,
        phoneNumbers: List<PhoneNumberEntity>
    ): Long {
        val contactId = insertContact(contact)
        val numbersWithContactId = phoneNumbers.map { it.copy(id = 0, contactId = contactId) }
        insertPhoneNumbers(numbersWithContactId)
        return contactId
    }

    @Transaction
    suspend fun updateContactWithPhones(
        contact: ContactEntity,
        phoneNumbers: List<PhoneNumberEntity>
    ) {
        updateContact(contact)
        deletePhoneNumbersByContactId(contact.id)
        val numbersWithContactId = phoneNumbers.map { it.copy(id = 0, contactId = contact.id) }
        insertPhoneNumbers(numbersWithContactId)
    }

    @Transaction
    @Query("SELECT * FROM contacts ORDER BY name ASC")
    suspend fun getAllContactsWithPhonesSync(): List<ContactWithPhoneNumbers>

    @Transaction
    @Query("SELECT * FROM contacts WHERE systemContactId = :systemContactId LIMIT 1")
    suspend fun getContactBySystemId(systemContactId: Long): ContactWithPhoneNumbers?

    @Transaction
    @Query("SELECT * FROM contacts WHERE systemRawContactId = :systemRawContactId LIMIT 1")
    suspend fun getContactBySystemRawId(systemRawContactId: Long): ContactWithPhoneNumbers?

    @Query("""
        UPDATE contacts 
        SET systemContactId = :systemContactId, 
            systemRawContactId = :systemRawContactId, 
            syncStatus = :syncStatus,
            lastModified = :lastModified
        WHERE id = :contactId
    """)
    suspend fun updateSystemIds(
        contactId: Long,
        systemContactId: Long,
        systemRawContactId: Long?,
        syncStatus: String = "SYNCED",
        lastModified: Long = System.currentTimeMillis()
    )

    @Query("UPDATE contacts SET syncStatus = :syncStatus, lastModified = :lastModified WHERE id = :contactId")
    suspend fun updateSyncStatus(
        contactId: Long,
        syncStatus: String,
        lastModified: Long = System.currentTimeMillis()
    )

    @Query("DELETE FROM contacts WHERE systemContactId = :systemContactId")
    suspend fun deleteContactBySystemId(systemContactId: Long)
}
