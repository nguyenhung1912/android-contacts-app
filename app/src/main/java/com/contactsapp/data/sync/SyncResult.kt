package com.contactsapp.data.sync

sealed interface SyncResult {
    data class Success(
        val importedCount: Int,
        val exportedCount: Int,
        val updatedCount: Int,
        val deletedCount: Int
    ) : SyncResult

    data class Error(val message: String, val exception: Throwable? = null) : SyncResult

    object PermissionRequired : SyncResult
}
