package com.contactsapp.data.sync

import com.contactsapp.fake.FakeSystemContactDataSource
import com.contactsapp.model.Contact
import com.contactsapp.model.PhoneNumberItem
import com.contactsapp.model.SyncStatus
import com.contactsapp.fake.FakeContactRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ContactSyncRepositoryTest {

    private val testDispatcher = StandardTestDispatcher()
    private val testScope = TestScope(testDispatcher)

    private lateinit var fakeContactRepo: FakeContactRepository
    private lateinit var fakeSystemDataSource: FakeSystemContactDataSource
    private lateinit var syncRepository: ContactSyncRepositoryImpl

    @Before
    fun setUp() {
        fakeContactRepo = FakeContactRepository()
        fakeSystemDataSource = FakeSystemContactDataSource()
        syncRepository = ContactSyncRepositoryImpl(
            context = null,
            contactRepository = fakeContactRepo,
            systemContactDataSource = fakeSystemDataSource,
            ioDispatcher = testDispatcher,
            appScope = testScope
        )
    }

    @Test
    fun syncAll_whenPermissionDenied_returnsPermissionRequired() = runTest(testDispatcher) {
        fakeSystemDataSource.permissionGranted = false

        val result = syncRepository.syncAll()
        assertTrue(result is SyncResult.PermissionRequired)
    }

    @Test
    fun syncAll_importsNewContactsFromSystemToRoom() = runTest(testDispatcher) {
        // Hệ thống có 2 liên hệ
        fakeSystemDataSource.insertSystemContact(
            Contact(
                name = "Nguyễn Văn Nam",
                email = "nam@system.com",
                phoneNumbers = listOf(PhoneNumberItem(number = "0901234567", isPrimary = true))
            )
        )
        fakeSystemDataSource.insertSystemContact(
            Contact(
                name = "Trần Thị Lan",
                email = "lan@system.com",
                phoneNumbers = listOf(PhoneNumberItem(number = "0909888777", isPrimary = true))
            )
        )

        val result = syncRepository.syncAll()

        assertTrue(result is SyncResult.Success)
        val success = result as SyncResult.Success
        assertEquals(2, success.importedCount)
        assertEquals(0, success.exportedCount)

        // Kiểm tra Room đã có 2 liên hệ này
        val roomContacts = fakeContactRepo.getAllContactsSync()
        assertEquals(2, roomContacts.size)
        assertTrue(roomContacts.any { it.name == "Nguyễn Văn Nam" && it.syncStatus == SyncStatus.SYNCED })
        assertTrue(roomContacts.any { it.name == "Trần Thị Lan" && it.syncStatus == SyncStatus.SYNCED })
    }

    @Test
    fun syncAll_exportsUnlinkedRoomContactsToSystem() = runTest(testDispatcher) {
        // App tạo liên hệ mới trong Room chưa có ID hệ thống
        fakeContactRepo.insertContact(
            Contact(
                name = "Phạm Hoàng",
                phoneNumbers = listOf(PhoneNumberItem(number = "0912345678", isPrimary = true)),
                syncStatus = SyncStatus.LOCAL_ONLY
            )
        )

        val result = syncRepository.syncAll()

        assertTrue(result is SyncResult.Success)
        val success = result as SyncResult.Success
        assertEquals(0, success.importedCount)
        assertEquals(1, success.exportedCount)

        // Kiểm tra hệ thống đã nhận liên hệ này
        val sysContacts = fakeSystemDataSource.readAllSystemContacts()
        assertEquals(1, sysContacts.size)
        assertEquals("Phạm Hoàng", sysContacts[0].name)

        // Kiểm tra Room contact đã được cập nhật system IDs
        val roomContacts = fakeContactRepo.getAllContactsSync()
        assertEquals(1, roomContacts.size)
        assertEquals(sysContacts[0].systemContactId, roomContacts[0].systemContactId)
        assertEquals(SyncStatus.SYNCED, roomContacts[0].syncStatus)
    }

    @Test
    fun syncAll_matchesUnlinkedRoomContactWithSystemContactByPhone() = runTest(testDispatcher) {
        // Hệ thống đã có sẵn số 0988776655
        val sysIds = fakeSystemDataSource.insertSystemContact(
            Contact(
                name = "Đặng Hải",
                phoneNumbers = listOf(PhoneNumberItem(number = "0988776655", isPrimary = true))
            )
        )!!

        // App cũng có liên hệ cùng số điện thoại nhưng chưa được link
        fakeContactRepo.insertContact(
            Contact(
                name = "Đặng Hải",
                phoneNumbers = listOf(PhoneNumberItem(number = "0988 776 655", isPrimary = true)),
                syncStatus = SyncStatus.LOCAL_ONLY
            )
        )

        val result = syncRepository.syncAll()

        assertTrue(result is SyncResult.Success)
        val success = result as SyncResult.Success
        // Không tạo liên hệ trùng lặp (không nhập mới thêm 1 bản ghi vào Room)
        assertEquals(0, success.importedCount)
        assertEquals(0, success.exportedCount)

        // Room contact đã được liên kết với ID hệ thống
        val roomContacts = fakeContactRepo.getAllContactsSync()
        assertEquals(1, roomContacts.size)
        assertEquals(sysIds.first, roomContacts[0].systemContactId)
        assertEquals(SyncStatus.SYNCED, roomContacts[0].syncStatus)
    }

    @Test
    fun syncAll_updatesModifiedContactsFromSystemToRoom() = runTest(testDispatcher) {
        // Liên hệ ban đầu đã liên kết
        val sysIds = fakeSystemDataSource.insertSystemContact(
            Contact(
                name = "Vũ Tuấn Ban Đầu",
                phoneNumbers = listOf(PhoneNumberItem(number = "0911223344", isPrimary = true))
            )
        )!!
        fakeContactRepo.insertContact(
            Contact(
                name = "Vũ Tuấn Ban Đầu",
                phoneNumbers = listOf(PhoneNumberItem(number = "0911223344", isPrimary = true)),
                systemContactId = sysIds.first,
                systemRawContactId = sysIds.second,
                syncStatus = SyncStatus.SYNCED
            )
        )

        // Thay đổi tên ngoài hệ thống
        val sysContact = fakeSystemDataSource.readAllSystemContacts()[0]
        fakeSystemDataSource.updateSystemContact(sysContact.copy(name = "Vũ Tuấn (Đã Sửa Ngoài Hệ Thống)"))

        val result = syncRepository.syncAll()

        assertTrue(result is SyncResult.Success)
        val success = result as SyncResult.Success
        assertEquals(1, success.updatedCount)

        // Kiểm tra Room đã được cập nhật theo hệ thống
        val roomContacts = fakeContactRepo.getAllContactsSync()
        assertEquals(1, roomContacts.size)
        assertEquals("Vũ Tuấn (Đã Sửa Ngoài Hệ Thống)", roomContacts[0].name)
    }

    @Test
    fun syncAll_pushesPendingLocalUpdatesToSystem() = runTest(testDispatcher) {
        val sysIds = fakeSystemDataSource.insertSystemContact(
            Contact(
                name = "Ngô Quyền",
                phoneNumbers = listOf(PhoneNumberItem(number = "0933112233", isPrimary = true))
            )
        )!!
        fakeContactRepo.insertContact(
            Contact(
                name = "Ngô Quyền (Sửa Trong App Offline)",
                phoneNumbers = listOf(PhoneNumberItem(number = "0933112233", isPrimary = true)),
                systemContactId = sysIds.first,
                systemRawContactId = sysIds.second,
                syncStatus = SyncStatus.PENDING_UPDATE
            )
        )

        val result = syncRepository.syncAll()

        assertTrue(result is SyncResult.Success)
        val success = result as SyncResult.Success
        assertEquals(1, success.updatedCount)

        // Kiểm tra hệ thống nhận được bản sửa từ App
        val sysContacts = fakeSystemDataSource.readAllSystemContacts()
        assertEquals(1, sysContacts.size)
        assertEquals("Ngô Quyền (Sửa Trong App Offline)", sysContacts[0].name)

        // Room được đánh dấu SYNCED
        val roomContacts = fakeContactRepo.getAllContactsSync()
        assertEquals(SyncStatus.SYNCED, roomContacts[0].syncStatus)
    }

    @Test
    fun syncAll_deletesContactsFromRoomWhenRemovedFromSystem() = runTest(testDispatcher) {
        val sysIds = fakeSystemDataSource.insertSystemContact(
            Contact(
                name = "Người Sắp Bị Xóa Ngoài Danh Bạ Máy",
                phoneNumbers = listOf(PhoneNumberItem(number = "0944556677", isPrimary = true))
            )
        )!!
        fakeContactRepo.insertContact(
            Contact(
                name = "Người Sắp Bị Xóa Ngoài Danh Bạ Máy",
                phoneNumbers = listOf(PhoneNumberItem(number = "0944556677", isPrimary = true)),
                systemContactId = sysIds.first,
                systemRawContactId = sysIds.second,
                syncStatus = SyncStatus.SYNCED
            )
        )

        // Xóa khỏi hệ thống
        fakeSystemDataSource.deleteSystemContact(sysIds.first, sysIds.second)

        val result = syncRepository.syncAll()

        assertTrue(result is SyncResult.Success)
        val success = result as SyncResult.Success
        assertEquals(1, success.deletedCount)

        // Room cũng tự động xóa
        val roomContacts = fakeContactRepo.getAllContactsSync()
        assertTrue(roomContacts.isEmpty())
    }

    @Test
    fun syncInsertToSystem_addsToBothSystemAndRoom() = runTest(testDispatcher) {
        val newContact = Contact(
            name = "Trịnh Cương",
            phoneNumbers = listOf(PhoneNumberItem(number = "0977889900", isPrimary = true))
        )

        val saved = syncRepository.syncInsertToSystem(newContact)

        assertNotNull(saved.systemContactId)
        assertNotNull(saved.systemRawContactId)
        assertEquals(SyncStatus.SYNCED, saved.syncStatus)

        // Có trong cả Room lẫn Hệ thống
        assertEquals(1, fakeContactRepo.getAllContactsSync().size)
        assertEquals(1, fakeSystemDataSource.readAllSystemContacts().size)
    }

    @Test
    fun syncUpdateToSystem_updatesBothSystemAndRoom() = runTest(testDispatcher) {
        val initial = syncRepository.syncInsertToSystem(
            Contact(
                name = "Lý Nam Đế",
                phoneNumbers = listOf(PhoneNumberItem(number = "0919191919", isPrimary = true))
            )
        )

        val toUpdate = initial.copy(name = "Lý Bí")
        val success = syncRepository.syncUpdateToSystem(toUpdate)
        assertTrue(success)

        val room = fakeContactRepo.getAllContactsSync()[0]
        val system = fakeSystemDataSource.readAllSystemContacts()[0]
        assertEquals("Lý Bí", room.name)
        assertEquals("Lý Bí", system.name)
    }

    @Test
    fun syncDeleteToSystem_removesFromBothSystemAndRoom() = runTest(testDispatcher) {
        val initial = syncRepository.syncInsertToSystem(
            Contact(
                name = "Liên Hệ Xóa",
                phoneNumbers = listOf(PhoneNumberItem(number = "0918181818", isPrimary = true))
            )
        )

        val success = syncRepository.syncDeleteToSystem(initial)
        assertTrue(success)

        assertTrue(fakeContactRepo.getAllContactsSync().isEmpty())
        assertTrue(fakeSystemDataSource.readAllSystemContacts().isEmpty())
    }

    @Test
    fun syncDeleteToSystem_whenPermissionDenied_marksPendingDelete() = runTest(testDispatcher) {
        val contact = Contact(
            id = 1L,
            name = "Xóa Offline",
            phoneNumbers = listOf(PhoneNumberItem(number = "0911002200", isPrimary = true)),
            systemContactId = 999L,
            systemRawContactId = 888L,
            syncStatus = SyncStatus.SYNCED
        )
        fakeContactRepo.insertContact(contact)
        fakeSystemDataSource.permissionGranted = false

        val result = syncRepository.syncDeleteToSystem(contact)
        assertFalse(result)

        // Contact still in Room but marked as PENDING_DELETE
        val roomContacts = fakeContactRepo.getAllContactsSync()
        assertEquals(1, roomContacts.size)
        assertEquals(SyncStatus.PENDING_DELETE, roomContacts[0].syncStatus)
    }

    @Test
    fun syncAll_processesPendingDeletesAndRemovesFromSystemAndRoom() = runTest(testDispatcher) {
        val sysIds = fakeSystemDataSource.insertSystemContact(
            Contact(
                name = "Liên hệ chờ xóa",
                phoneNumbers = listOf(PhoneNumberItem(number = "0944001122", isPrimary = true))
            )
        )!!

        fakeContactRepo.insertContact(
            Contact(
                id = 50L,
                name = "Liên hệ chờ xóa",
                phoneNumbers = listOf(PhoneNumberItem(number = "0944001122", isPrimary = true)),
                systemContactId = sysIds.first,
                systemRawContactId = sysIds.second,
                syncStatus = SyncStatus.PENDING_DELETE
            )
        )

        val result = syncRepository.syncAll()
        assertTrue(result is SyncResult.Success)
        val success = result as SyncResult.Success
        assertEquals(1, success.deletedCount)

        assertTrue(fakeContactRepo.getAllContactsSync().isEmpty())
        assertTrue(fakeSystemDataSource.readAllSystemContacts().isEmpty())
    }

    @Test
    fun syncAll_whenPendingUpdateDeletedOutside_reExportsToSystem() = runTest(testDispatcher) {
        fakeContactRepo.insertContact(
            Contact(
                id = 60L,
                name = "Sửa offline nhưng bị xóa bên ngoài",
                phoneNumbers = listOf(PhoneNumberItem(number = "0955667788", isPrimary = true)),
                systemContactId = 1234L,
                systemRawContactId = 5678L,
                syncStatus = SyncStatus.PENDING_UPDATE
            )
        )

        // Bên ngoài hệ thống không có ID 1234 (đã bị xóa ngoài máy)
        val result = syncRepository.syncAll()
        assertTrue(result is SyncResult.Success)
        val success = result as SyncResult.Success
        assertEquals(1, success.exportedCount)

        // Kiểm tra hệ thống nhận lại contact và Room được đánh dấu SYNCED
        val sysContacts = fakeSystemDataSource.readAllSystemContacts()
        assertEquals(1, sysContacts.size)
        assertEquals("Sửa offline nhưng bị xóa bên ngoài", sysContacts[0].name)

        val roomContacts = fakeContactRepo.getAllContactsSync()
        assertEquals(1, roomContacts.size)
        assertEquals(SyncStatus.SYNCED, roomContacts[0].syncStatus)
    }

    @Test
    fun syncInsertToSystem_whenPermissionDenied_savesAsLocalOnlyInRoom() = runTest(testDispatcher) {
        fakeSystemDataSource.permissionGranted = false

        val newContact = Contact(
            name = "Thêm Offline",
            phoneNumbers = listOf(PhoneNumberItem(number = "0988001122", isPrimary = true))
        )

        val saved = syncRepository.syncInsertToSystem(newContact)

        assertNull(saved.systemContactId)
        assertNull(saved.systemRawContactId)
        assertEquals(SyncStatus.LOCAL_ONLY, saved.syncStatus)

        val roomContacts = fakeContactRepo.getAllContactsSync()
        assertEquals(1, roomContacts.size)
        assertEquals(SyncStatus.LOCAL_ONLY, roomContacts[0].syncStatus)
        assertNull(roomContacts[0].systemContactId)
    }

    @Test
    fun syncInsertToSystem_whenSystemInsertFails_savesAsPendingInsertInRoom() = runTest(testDispatcher) {
        fakeSystemDataSource.shouldFailInsert = true

        val newContact = Contact(
            name = "Thêm Thất Bại Hệ Thống",
            phoneNumbers = listOf(PhoneNumberItem(number = "0988001122", isPrimary = true))
        )

        val saved = syncRepository.syncInsertToSystem(newContact)

        assertNull(saved.systemContactId)
        assertEquals(SyncStatus.PENDING_INSERT, saved.syncStatus)

        val roomContacts = fakeContactRepo.getAllContactsSync()
        assertEquals(1, roomContacts.size)
        assertEquals(SyncStatus.PENDING_INSERT, roomContacts[0].syncStatus)
    }

    @Test
    fun syncAll_pushesPendingInsertsToSystem() = runTest(testDispatcher) {
        fakeContactRepo.insertContact(
            Contact(
                name = "Liên hệ thêm offline",
                phoneNumbers = listOf(PhoneNumberItem(number = "0988112233", isPrimary = true)),
                syncStatus = SyncStatus.PENDING_INSERT
            )
        )

        val result = syncRepository.syncAll()
        assertTrue(result is SyncResult.Success)
        val success = result as SyncResult.Success
        assertEquals(1, success.exportedCount)

        val sysContacts = fakeSystemDataSource.readAllSystemContacts()
        assertEquals(1, sysContacts.size)
        assertEquals("Liên hệ thêm offline", sysContacts[0].name)

        val roomContacts = fakeContactRepo.getAllContactsSync()
        assertEquals(1, roomContacts.size)
        assertEquals(SyncStatus.SYNCED, roomContacts[0].syncStatus)
        assertEquals(sysContacts[0].systemContactId, roomContacts[0].systemContactId)
    }

    @Test
    fun syncOperations_runSequentiallyUnderMutex() = runTest(testDispatcher) {
        val contact1 = Contact(name = "User 1", phoneNumbers = listOf(PhoneNumberItem(number = "0111")))
        val contact2 = Contact(name = "User 2", phoneNumbers = listOf(PhoneNumberItem(number = "0222")))

        syncRepository.syncInsertToSystem(contact1)
        syncRepository.syncInsertToSystem(contact2)
        val syncResult = syncRepository.syncAll()

        assertTrue(syncResult is SyncResult.Success)
        assertEquals(2, fakeContactRepo.getAllContactsSync().size)
        assertEquals(2, fakeSystemDataSource.readAllSystemContacts().size)
    }
}
