package com.example.contacts_app

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.contacts_app.ui.theme.ContactsAppTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ContactsAppTheme {
                ContactsAppMainScreen()
            }
        }
    }
}

/**
 * Màn hình chính của ứng dụng danh bạ
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactsAppMainScreen() {
    val context = LocalContext.current

    // 1. Khởi tạo danh sách liên hệ từ sampleContacts (dùng mutableStateListOf để cập nhật giao diện tự động)
    val contacts = remember {
        mutableStateListOf<Contact>().apply {
            addAll(getSampleContacts())
        }
    }

    // 2. Trạng thái từ khóa tìm kiếm
    var searchQuery by remember { mutableStateOf("") }

    // 3. Trạng thái liên hệ đang được chọn để xem chi tiết qua AlertDialog
    var selectedContactForDetail by remember { mutableStateOf<Contact?>(null) }

    // 4. Trạng thái mở hộp thoại Thêm mới liên hệ
    var showAddDialog by remember { mutableStateOf(false) }

    // 5. Trạng thái liên hệ đang được chọn để Chỉnh sửa
    var contactToEdit by remember { mutableStateOf<Contact?>(null) }

    // Lọc danh sách liên hệ theo thời gian thực dựa trên từ khóa tìm kiếm (tên hoặc số điện thoại)
    val filteredContacts = remember(searchQuery, contacts.toList()) {
        if (searchQuery.isBlank()) {
            contacts
        } else {
            contacts.filter { contact ->
                contact.name.contains(searchQuery, ignoreCase = true) ||
                contact.phoneNumber.contains(searchQuery, ignoreCase = true)
            }
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Danh bạ",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    )
                },
                actions = {
                    // Nút thêm mới liên hệ (+)
                    IconButton(onClick = { showAddDialog = true }) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Thêm liên hệ",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // 1. Thanh tìm kiếm liên lạc phong cách iOS
            ContactSearchBar(
                query = searchQuery,
                onQueryChange = { searchQuery = it }
            )

            // 2. Danh sách hiển thị các liên hệ (LazyColumn)
            ContactList(
                contacts = filteredContacts,
                onContactClick = { contact ->
                    // Mở hộp thoại xem chi tiết khi bấm vào liên hệ
                    selectedContactForDetail = contact
                },
                onCallClick = { contact ->
                    // Thực hiện cuộc gọi qua Intent
                    makePhoneCall(context, contact.phoneNumber)
                },
                onEditClick = { contact ->
                    // Mở form chỉnh sửa liên hệ
                    contactToEdit = contact
                },
                onDeleteClick = { contact ->
                    contacts.remove(contact)
                    Toast.makeText(context, "Đã xóa ${contact.name}", Toast.LENGTH_SHORT).show()
                }
            )
        }

        // 3. Hộp thoại xem chi tiết liên hệ (AlertDialog)
        selectedContactForDetail?.let { contact ->
            ContactDetailDialog(
                contact = contact,
                onDismiss = { selectedContactForDetail = null },
                onCallClick = {
                    // Gọi điện từ trong hộp thoại chi tiết qua Intent
                    makePhoneCall(context, contact.phoneNumber)
                },
                onEditClick = {
                    // Chuyển sang chế độ chỉnh sửa
                    val target = contact
                    selectedContactForDetail = null
                    contactToEdit = target
                }
            )
        }

        // 4. Hộp thoại Thêm mới liên hệ (AlertDialog)
        if (showAddDialog) {
            ContactFormDialog(
                initialContact = null,
                onDismiss = { showAddDialog = false },
                onSave = { name, phoneNumber ->
                    val nextId = (contacts.maxOfOrNull { it.id } ?: 0) + 1
                    val newContact = Contact(
                        id = nextId,
                        name = name,
                        phoneNumber = phoneNumber
                    )
                    // Thêm liên hệ mới lên đầu danh sách
                    contacts.add(0, newContact)
                    showAddDialog = false
                    Toast.makeText(context, "Đã thêm liên hệ mới!", Toast.LENGTH_SHORT).show()
                }
            )
        }

        // 5. Hộp thoại Chỉnh sửa liên hệ (AlertDialog)
        contactToEdit?.let { targetContact ->
            ContactFormDialog(
                initialContact = targetContact,
                onDismiss = { contactToEdit = null },
                onSave = { name, phoneNumber ->
                    val index = contacts.indexOfFirst { it.id == targetContact.id }
                    if (index != -1) {
                        contacts[index] = targetContact.copy(
                            name = name,
                            phoneNumber = phoneNumber
                        )
                    }
                    contactToEdit = null
                    Toast.makeText(context, "Đã cập nhật liên hệ!", Toast.LENGTH_SHORT).show()
                }
            )
        }
    }
}