package com.contactsapp.data.system

import com.contactsapp.model.Contact
import com.contactsapp.model.PhoneNumberItem
import com.contactsapp.model.SyncStatus
import com.contactsapp.util.PermissionUtils
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

/**
 * Fake implementation của SystemContactDataSource để phục vụ test độc lập
 * không cần thiết bị thật / Android ContentResolver.
 */
class FakeSystemContactDataSource : SystemContactDataSource {
    private val contacts = mutableListOf<Contact>()
    private var idSequence = 1000L
    var permissionGranted = true

    override fun hasPermissions(): Boolean = permissionGranted

    override suspend fun readAllSystemContacts(): List<Contact> {
        if (!hasPermissions()) return emptyList()
        return contacts.toList()
    }

    override suspend fun insertSystemContact(contact: Contact): Pair<Long, Long>? {
        if (!hasPermissions()) return null
        val contactId = idSequence++
        val rawId = idSequence++
        val saved = contact.copy(
            systemContactId = contactId,
            systemRawContactId = rawId,
            syncStatus = SyncStatus.SYNCED
        )
        contacts.add(saved)
        return Pair(contactId, rawId)
    }

    override suspend fun updateSystemContact(contact: Contact): Boolean {
        if (!hasPermissions()) return false
        val index = contacts.indexOfFirst { it.systemContactId == contact.systemContactId }
        if (index >= 0) {
            contacts[index] = contact.copy(syncStatus = SyncStatus.SYNCED)
            return true
        }
        return false
    }

    override suspend fun deleteSystemContact(systemContactId: Long?, systemRawContactId: Long?): Boolean {
        if (!hasPermissions()) return false
        return contacts.removeIf { it.systemContactId == systemContactId || it.systemRawContactId == systemRawContactId }
    }
}

class SystemContactDataSourceTest {

    @Test
    fun permissionUtils_containsRequiredPermissions() {
        val permissions = PermissionUtils.CONTACTS_PERMISSIONS
        assertTrue(permissions.contains(android.Manifest.permission.READ_CONTACTS))
        assertTrue(permissions.contains(android.Manifest.permission.WRITE_CONTACTS))
        assertEquals(2, permissions.size)
    }

    @Test
    fun fakeSystemContactDataSource_crudOperationsWorkCorrectly() = runTest {
        val dataSource = FakeSystemContactDataSource()

        // 1. Thêm contact mới vào hệ thống
        val contact = Contact(
            name = "Trần Hoàng",
            email = "hoang@system.com",
            phoneNumbers = listOf(
                PhoneNumberItem(number = "0933445566", label = "Di động", isPrimary = true)
            )
        )
        val ids = dataSource.insertSystemContact(contact)
        assertNotNull(ids)
        val (contactId, rawId) = ids!!

        // 2. Đọc lại danh bạ hệ thống
        val all = dataSource.readAllSystemContacts()
        assertEquals(1, all.size)
        assertEquals("Trần Hoàng", all[0].name)
        assertEquals(contactId, all[0].systemContactId)
        assertEquals(rawId, all[0].systemRawContactId)

        // 3. Cập nhật contact trên hệ thống
        val updated = all[0].copy(name = "Trần Hoàng Nam")
        val updateSuccess = dataSource.updateSystemContact(updated)
        assertTrue(updateSuccess)
        val afterUpdate = dataSource.readAllSystemContacts()
        assertEquals("Trần Hoàng Nam", afterUpdate[0].name)

        // 4. Xóa contact khỏi hệ thống
        val deleteSuccess = dataSource.deleteSystemContact(contactId, rawId)
        assertTrue(deleteSuccess)
        assertTrue(dataSource.readAllSystemContacts().isEmpty())
    }

    @Test
    fun fakeSystemContactDataSource_returnsEmptyWhenPermissionDenied() = runTest {
        val dataSource = FakeSystemContactDataSource()
        dataSource.permissionGranted = false

        assertFalse(dataSource.hasPermissions())
        val result = dataSource.readAllSystemContacts()
        assertTrue(result.isEmpty())

        val insertResult = dataSource.insertSystemContact(Contact(name = "Test"))
        assertNull(insertResult)
    }
}
