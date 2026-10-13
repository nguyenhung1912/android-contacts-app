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

    private val _lastSyncTime = MutableStateFlow<Long?>(null)
    override val lastSyncTime: StateFlow<Long?> = _lastSyncTime.asStateFlow()

    private val syncMutex = Mutex()
    private var contentObserver: ContactsContentObserver? = null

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

                // Đọc dữ liệu từ cả 2 nguồn
                val systemContacts = systemContactDataSource.readAllSystemContacts()
                val roomContacts = contactRepository.getAllContactsSync()

                // Tạo map tra cứu nhanh
                val systemContactsById = systemContacts
                    .filter { it.systemContactId != null }
                    .associateBy { it.systemContactId!! }

                val roomContactsBySystemId = roomContacts
                    .filter { it.systemContactId != null }
                    .associateBy { it.systemContactId!! }

                // Danh sách các liên hệ trong Room chưa được gắn ID hệ thống
                val unlinkedRoomContacts = roomContacts
                    .filter { it.systemContactId == null }
                    .toMutableList()

                // Chiều 1: Xử lý danh bạ từ Hệ thống -> Room
                for (sysContact in systemContacts) {
                    val sysId = sysContact.systemContactId ?: continue
                    val matchedRoomContact = roomContactsBySystemId[sysId]

                    if (matchedRoomContact != null) {
                        // Đã liên kết trước đó
                        if (matchedRoomContact.syncStatus == SyncStatus.PENDING_UPDATE) {
                            // Room có thay đổi offline cần đẩy lên Hệ thống
                            val success = systemContactDataSource.updateSystemContact(matchedRoomContact)
                            if (success) {
                                contactRepository.updateSyncStatus(matchedRoomContact.id, SyncStatus.SYNCED.name)
                                updatedCount++
                            }
                        } else if (isContentDifferent(matchedRoomContact, sysContact)) {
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
                            contactRepository.updateSyncStatus(matchedRoomContact.id, SyncStatus.SYNCED.name)
                        }
                    } else {
                        // Chưa khớp theo systemContactId, thử đối soát với danh sách Room chưa liên kết
                        val unlinkedMatchIndex = unlinkedRoomContacts.indexOfFirst { unlinked ->
                            isMatchByPhoneOrName(unlinked, sysContact)
                        }

                        if (unlinkedMatchIndex >= 0) {
                            val unlinkedMatch = unlinkedRoomContacts.removeAt(unlinkedMatchIndex)
                            contactRepository.updateSystemIds(
                                contactId = unlinkedMatch.id,
                                systemContactId = sysId,
                                systemRawContactId = sysContact.systemRawContactId,
                                syncStatus = SyncStatus.SYNCED.name
                            )
                            if (isContentDifferent(unlinkedMatch, sysContact)) {
                                contactRepository.updateContact(
                                    unlinkedMatch.copy(
                                        name = sysContact.name,
                                        email = sysContact.email,
                                        phoneNumbers = sysContact.phoneNumbers,
                                        systemContactId = sysId,
                                        systemRawContactId = sysContact.systemRawContactId,
                                        syncStatus = SyncStatus.SYNCED
                                    )
                                )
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
                            syncStatus = SyncStatus.SYNCED.name
                        )
                        exportedCount++
                    }
                }

                // Phát hiện liên hệ đã bị xóa trên Hệ thống -> Xóa khỏi Room
                for (roomContact in roomContactsBySystemId.values) {
                    val sysId = roomContact.systemContactId ?: continue
                    if (!systemContactsById.containsKey(sysId)) {
                        contactRepository.deleteContact(roomContact.id)
                        deletedCount++
                    }
                }

                val now = System.currentTimeMillis()
                _lastSyncTime.value = now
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
        if (!systemContactDataSource.hasPermissions()) {
            val localContact = contact.copy(syncStatus = SyncStatus.LOCAL_ONLY)
            val newId = contactRepository.insertContact(localContact)
            return@withContext localContact.copy(id = newId)
        }

        contentObserver?.isSuppressed = true
        try {
            val ids = systemContactDataSource.insertSystemContact(contact)
            val toSave = if (ids != null) {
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

    override suspend fun syncUpdateToSystem(contact: Contact): Boolean = withContext(ioDispatcher) {
        contactRepository.updateContact(contact)

        if (!systemContactDataSource.hasPermissions()) {
            contactRepository.updateSyncStatus(contact.id, SyncStatus.PENDING_UPDATE.name)
            return@withContext false
        }

        if (contact.systemContactId == null && contact.systemRawContactId == null) {
            contentObserver?.isSuppressed = true
            return@withContext try {
                val ids = systemContactDataSource.insertSystemContact(contact)
                if (ids != null) {
                    contactRepository.updateSystemIds(
                        contact.id,
                        ids.first,
                        ids.second,
                        SyncStatus.SYNCED.name
                    )
                    true
                } else {
                    false
                }
            } finally {
                contentObserver?.isSuppressed = false
            }
        }

        contentObserver?.isSuppressed = true
        return@withContext try {
            val success = systemContactDataSource.updateSystemContact(contact)
            if (success) {
                contactRepository.updateSyncStatus(contact.id, SyncStatus.SYNCED.name)
            } else {
                contactRepository.updateSyncStatus(contact.id, SyncStatus.PENDING_UPDATE.name)
            }
            success
        } finally {
            contentObserver?.isSuppressed = false
        }
    }

    override suspend fun syncDeleteToSystem(contact: Contact): Boolean = withContext(ioDispatcher) {
        contactRepository.deleteContact(contact.id)

        if (!systemContactDataSource.hasPermissions()) return@withContext false

        if (contact.systemContactId != null || contact.systemRawContactId != null) {
            contentObserver?.isSuppressed = true
            return@withContext try {
                systemContactDataSource.deleteSystemContact(contact.systemContactId, contact.systemRawContactId)
            } finally {
                contentObserver?.isSuppressed = false
            }
        }
        return@withContext true
    }

    override fun startObservingSystemContacts() {
        if (contentObserver != null || context == null) return

        val observer = ContactsContentObserver(
            scope = appScope,
            debounceDelayMs = 1500L,
            onContactsChanged = {
                if (systemContactDataSource.hasPermissions()) {
                    syncAll()
                }
            }
        )
        contentObserver = observer
        try {
            context.contentResolver.registerContentObserver(
                ContactsContract.Contacts.CONTENT_URI,
                true,
                observer
            )
        } catch (_: Exception) {
            // Không làm gián đoạn khi chạy trong môi trường không hỗ trợ ContentResolver
        }
    }

    override fun stopObservingSystemContacts() {
        val observer = contentObserver ?: return
        try {
            context?.contentResolver?.unregisterContentObserver(observer)
        } catch (_: Exception) {
        }
        contentObserver = null
    }

    private fun isMatchByPhoneOrName(room: Contact, sys: Contact): Boolean {
        val sysPhones = sys.phoneNumbers.map { cleanPhone(it.number) }.filter { it.isNotBlank() }
        val roomPhones = room.phoneNumbers.map { cleanPhone(it.number) }.filter { it.isNotBlank() }

        if (sysPhones.isNotEmpty() && roomPhones.any { it in sysPhones }) {
            return true
        }

        val nameMatches = room.name.trim().equals(sys.name.trim(), ignoreCase = true)
        val emailMatches = !room.email.isNullOrBlank() && room.email.trim().equals(sys.email?.trim(), ignoreCase = true)
        return nameMatches && emailMatches
    }

    private fun isContentDifferent(c1: Contact, c2: Contact): Boolean {
        if (c1.name.trim() != c2.name.trim()) return true
        val e1 = c1.email?.trim() ?: ""
        val e2 = c2.email?.trim() ?: ""
        if (e1 != e2) return true
        if (c1.phoneNumbers.size != c2.phoneNumbers.size) return true

        val p1 = c1.phoneNumbers.map { cleanPhone(it.number) to it.label.trim() }.toSet()
        val p2 = c2.phoneNumbers.map { cleanPhone(it.number) to it.label.trim() }.toSet()
        return p1 != p2
    }

    private fun cleanPhone(number: String): String {
        return number.replace("[^0-9+]".toRegex(), "")
    }
}
