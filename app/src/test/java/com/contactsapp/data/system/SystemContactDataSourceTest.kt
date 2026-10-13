package com.contactsapp.data.system

import com.contactsapp.util.PermissionUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SystemContactDataSourceTest {

    @Test
    fun permissionUtils_containsRequiredPermissions() {
        val permissions = PermissionUtils.CONTACTS_PERMISSIONS
        assertTrue(permissions.contains(android.Manifest.permission.READ_CONTACTS))
        assertTrue(permissions.contains(android.Manifest.permission.WRITE_CONTACTS))
        assertEquals(2, permissions.size)
    }
}
