package com.contactsapp.data.sync

import android.content.Context
import android.provider.ContactsContract
import com.contactsapp.data.repository.ContactRepository
import com.contactsapp.data.system.SystemContactDataSource
import com.contactsapp.model.Contact
import com.contactsapp.model.SyncStatus
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class ContactSyncRepositoryImpl(
    private val context: Context? = null,
    private val contactRepository: ContactRepository,
    private val systemContactDataSource: SystemContactDataSource,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val appScope: CoroutineScope = CoroutineScope(SupervisorJob() + ioDispatcher)
) : ContactSyncRepository {

    private val _isSyncing = MutableStateFlow(false)
    override val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val syncMutex = Mutex()
    private var contentObserver: ContactsContentObserver? = null

    @Volatile
    private var lastSelfWriteTime: Long = 0L

    override suspend fun syncAll(): SyncResult = withContext(ioDispatcher) {
        if (!systemContactDataSource.hasPermissions()) {
            return@withContext SyncResult.PermissionRequired
        }

        syncMutex.withLock {
            _isSyncing.value = true
            contentObserver?.isSuppressed = true

            try {
                var importedCount = 0
                var exportedCount = 0
                var updatedCount = 0
                var deletedCount = 0

                // Đọc dữ liệu từ Room trước để xử lý các liên hệ đang chờ xóa (PENDING_DELETE)
                val roomContacts = contactRepository.getAllContactsSync()
                val pendingDeletes = roomContacts.filter { it.syncStatus == SyncStatus.PENDING_DELETE }
                for (pending in pendingDeletes) {
                    if (pending.systemContactId != null || pending.systemRawContactId != null) {
                        systemContactDataSource.deleteSystemContact(pending.systemContactId, pending.systemRawContactId)
                    }
                    contactRepository.deleteContact(pending.id)
                    deletedCount++
                }

                // Đọc danh bạ hệ thống sau khi đã dọn dẹp các bản ghi PENDING_DELETE
                val systemContacts = systemContactDataSource.readAllSystemContacts()

                // Cập nhật lại snapshot liên hệ từ Room sau khi xóa
                val activeRoomContacts = contactRepository.getAllContactsSync().filter { it.syncStatus != SyncStatus.PENDING_DELETE }
                val roomContactsBySystemId = activeRoomContacts
                    .filter { it.systemContactId != null }
                    .associateBy { it.systemContactId!! }
                    .toMutableMap()

                val unlinkedRoomContacts = activeRoomContacts
                    .filter { it.systemContactId == null }
                    .toMutableList()

                val systemContactsById = systemContacts.associateBy { it.systemContactId ?: 0L }

                // Chiều 1: Hệ thống -> Room
                for (sysContact in systemContacts) {
                    val sysId = sysContact.systemContactId ?: continue
                    val matchedRoomContact = roomContactsBySystemId[sysId]

                    if (matchedRoomContact != null) {
                        // Đã liên kết trước đó
                        if (matchedRoomContact.syncStatus == SyncStatus.PENDING_UPDATE) {
                            // Room có thay đổi offline cần đẩy lên Hệ thống
                            val success = systemContactDataSource.updateSystemContact(matchedRoomContact)
                            if (success) {
                                contactRepository.updateSyncStatus(matchedRoomContact.id, SyncStatus.SYNCED)
                                updatedCount++
                            }
                        } else if (ContactMatcher.isContentDifferent(matchedRoomContact, sysContact)) {
                            // Dữ liệu ngoài hệ thống mới hơn hoặc bị sửa bên ngoài
                            val updated = matchedRoomContact.copy(
                                name = sysContact.name,
                                email = sysContact.email,
                                phoneNumbers = sysContact.phoneNumbers,
                                systemRawContactId = sysContact.systemRawContactId ?: matchedRoomContact.systemRawContactId,
                                syncStatus = SyncStatus.SYNCED,
                                lastModified = System.currentTimeMillis()
                            )
                            contactRepository.updateContact(updated)
                            updatedCount++
                        } else if (matchedRoomContact.syncStatus != SyncStatus.SYNCED) {
                            contactRepository.updateSyncStatus(matchedRoomContact.id, SyncStatus.SYNCED)
                        }
                    } else {
                        // Chưa khớp theo systemContactId, thử đối soát với danh sách Room chưa liên kết
                        val unlinkedMatchIndex = unlinkedRoomContacts.indexOfFirst { unlinked ->
                            ContactMatcher.isMatchByPhoneOrName(unlinked, sysContact)
                        }

                        if (unlinkedMatchIndex >= 0) {
                            val unlinkedMatch = unlinkedRoomContacts.removeAt(unlinkedMatchIndex)
                            val isDiff = ContactMatcher.isContentDifferent(unlinkedMatch, sysContact)
                            val updated = unlinkedMatch.copy(
                                name = sysContact.name,
                                email = sysContact.email,
                                phoneNumbers = sysContact.phoneNumbers,
                                systemContactId = sysId,
                                systemRawContactId = sysContact.systemRawContactId,
                                syncStatus = SyncStatus.SYNCED,
                                lastModified = System.currentTimeMillis()
                            )
                            contactRepository.updateContact(updated)
                            if (isDiff) {
                                updatedCount++
                            }
                        } else {
                            // Liên hệ hoàn toàn mới từ hệ thống -> Nạp vào Room
                            val newContact = sysContact.copy(
                                id = 0L,
                                syncStatus = SyncStatus.SYNCED,
                                lastModified = System.currentTimeMillis()
                            )
                            contactRepository.insertContact(newContact)
                            importedCount++
                        }
                    }
                }

                // Chiều 2: Các liên hệ còn lại trong Room chưa có ID hệ thống -> Xuất lên Hệ thống
                for (unlinked in unlinkedRoomContacts) {
                    val ids = systemContactDataSource.insertSystemContact(unlinked)
                    if (ids != null) {
                        val (newSysId, newSysRawId) = ids
                        contactRepository.updateSystemIds(
                            contactId = unlinked.id,
                            systemContactId = newSysId,
                            systemRawContactId = newSysRawId,
                            syncStatus = SyncStatus.SYNCED
                        )
                        exportedCount++
                    }
                }

                // Phát hiện liên hệ đã bị xóa trên Hệ thống -> Xóa khỏi Room hoặc re-export nếu PENDING_UPDATE
                for (roomContact in roomContactsBySystemId.values) {
                    val sysId = roomContact.systemContactId ?: continue
                    if (!systemContactsById.containsKey(sysId)) {
                        if (roomContact.syncStatus == SyncStatus.PENDING_UPDATE) {
                            val ids = systemContactDataSource.insertSystemContact(roomContact)
                            if (ids != null) {
                                contactRepository.updateSystemIds(
                                    contactId = roomContact.id,
                                    systemContactId = ids.first,
                                    systemRawContactId = ids.second,
                                    syncStatus = SyncStatus.SYNCED
                                )
                                exportedCount++
                            }
                        } else {
                            contactRepository.deleteContact(roomContact.id)
                            deletedCount++
                        }
                    }
                }

                val now = System.currentTimeMillis()
                lastSelfWriteTime = now
                SyncResult.Success(
                    importedCount = importedCount,
                    exportedCount = exportedCount,
                    updatedCount = updatedCount,
                    deletedCount = deletedCount
                )
            } catch (e: Exception) {
                SyncResult.Error(message = e.localizedMessage ?: "Unknown error", exception = e)
            } finally {
                contentObserver?.isSuppressed = false
                _isSyncing.value = false
            }
        }
    }

    override suspend fun syncInsertToSystem(contact: Contact): Contact = withContext(ioDispatcher) {
        syncMutex.withLock {
            if (!systemContactDataSource.hasPermissions()) {
                val localContact = contact.copy(syncStatus = SyncStatus.LOCAL_ONLY)
                val newId = contactRepository.insertContact(localContact)
                return@withLock localContact.copy(id = newId)
            }

            contentObserver?.isSuppressed = true
            try {
                val ids = systemContactDataSource.insertSystemContact(contact)
                val toSave = if (ids != null) {
                    lastSelfWriteTime = System.currentTimeMillis()
                    contact.copy(
                        systemContactId = ids.first,
                        systemRawContactId = ids.second,
                        syncStatus = SyncStatus.SYNCED
                    )
                } else {
                    contact.copy(syncStatus = SyncStatus.PENDING_INSERT)
                }
                val newId = contactRepository.insertContact(toSave)
                toSave.copy(id = newId)
            } finally {
                contentObserver?.isSuppressed = false
            }
        }
    }

    override suspend fun syncUpdateToSystem(contact: Contact): Boolean = withContext(ioDispatcher) {
        syncMutex.withLock {
            contactRepository.updateContact(contact)

            if (!systemContactDataSource.hasPermissions()) {
                contactRepository.updateSyncStatus(contact.id, SyncStatus.PENDING_UPDATE)
                return@withLock false
            }

            if (contact.systemContactId == null && contact.systemRawContactId == null) {
                contentObserver?.isSuppressed = true
                return@withLock try {
                    val ids = systemContactDataSource.insertSystemContact(contact)
                    if (ids != null) {
                        lastSelfWriteTime = System.currentTimeMillis()
                        contactRepository.updateSystemIds(
                            contact.id,
                            ids.first,
                            ids.second,
                            SyncStatus.SYNCED
                        )
                        true
                    } else {
                        contactRepository.updateSyncStatus(contact.id, SyncStatus.PENDING_INSERT)
                        false
                    }
                } finally {
                    contentObserver?.isSuppressed = false
                }
            }

            contentObserver?.isSuppressed = true
            return@withLock try {
                val success = systemContactDataSource.updateSystemContact(contact)
                if (success) {
                    lastSelfWriteTime = System.currentTimeMillis()
                    contactRepository.updateSyncStatus(contact.id, SyncStatus.SYNCED)
                } else {
                    contactRepository.updateSyncStatus(contact.id, SyncStatus.PENDING_UPDATE)
                }
                success
            } finally {
                contentObserver?.isSuppressed = false
            }
        }
    }

    override suspend fun syncDeleteToSystem(contact: Contact): Boolean = withContext(ioDispatcher) {
        syncMutex.withLock {
            if (!systemContactDataSource.hasPermissions()) {
                contactRepository.updateSyncStatus(contact.id, SyncStatus.PENDING_DELETE)
                return@withLock false
            }

            contentObserver?.isSuppressed = true
            try {
                var deleted = true
                if (contact.systemContactId != null || contact.systemRawContactId != null) {
                    lastSelfWriteTime = System.currentTimeMillis()
                    deleted = systemContactDataSource.deleteSystemContact(contact.systemContactId, contact.systemRawContactId)
                }
                contactRepository.deleteContact(contact.id)
                deleted
            } finally {
                contentObserver?.isSuppressed = false
            }
        }
    }

    override fun startObservingSystemContacts() {
        if (context == null || !systemContactDataSource.hasPermissions()) return
        if (contentObserver != null) return

        val observer = ContactsContentObserver(
            scope = appScope,
            debounceDelayMs = 1000L,
            onContactsChanged = {
                val now = System.currentTimeMillis()
                if (now - lastSelfWriteTime < 2500L) {
                    return@ContactsContentObserver
                }
                if (systemContactDataSource.hasPermissions()) {
                    syncAll()
                }
            }
        )

        var registeredAny = false
        val urisToObserve = listOf(
            ContactsContract.Contacts.CONTENT_URI,
            ContactsContract.RawContacts.CONTENT_URI,
            ContactsContract.Data.CONTENT_URI
        )
        for (uri in urisToObserve) {
            try {
                context.contentResolver.registerContentObserver(
                    uri,
                    true,
                    observer
                )
                registeredAny = true
            } catch (_: Exception) {
                // Bỏ qua nếu môi trường test hoặc không hỗ trợ URI cụ thể
            }
        }

        if (registeredAny) {
            contentObserver = observer
        }
    }
}
