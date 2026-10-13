package com.contactsapp.view.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.contactsapp.model.Contact
import com.contactsapp.model.PhoneNumberItem
import com.contactsapp.ui.theme.*
import com.contactsapp.viewmodel.ContactViewModel

private val AVAILABLE_LABELS = listOf("Di động", "Công việc", "Nhà riêng", "Khác")

private data class PhoneDraft(
    val id: Long = 0,
    var number: String,
    var label: String,
    var isPrimary: Boolean
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactFormScreen(
    contactId: Long? = null,
    viewModel: ContactViewModel,
    onBackClick: () -> Unit,
    onSaveSuccess: () -> Unit
) {
    val isEditing = contactId != null
    var existingContact by remember(contactId) { mutableStateOf<Contact?>(null) }

    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf("") }

    // Quản lý danh sách động các số điện thoại
    val phoneList = remember { mutableStateListOf<PhoneDraft>() }
    var isInitialized by remember(contactId) { mutableStateOf(false) }

    LaunchedEffect(contactId) {
        if (contactId != null) {
            val contact = viewModel.getContactByIdSync(contactId)
                ?: viewModel.getContactById(contactId)
            existingContact = contact
            if (contact != null && !isInitialized) {
                name = contact.name
                email = contact.email ?: ""
                phoneList.clear()
                if (contact.phoneNumbers.isNotEmpty()) {
                    phoneList.addAll(contact.phoneNumbers.map {
                        PhoneDraft(id = it.id, number = it.number, label = it.label, isPrimary = it.isPrimary)
                    })
                } else {
                    phoneList.add(PhoneDraft(number = "", label = "Di động", isPrimary = true))
                }
                isInitialized = true
            }
        } else if (!isInitialized) {
            phoneList.add(PhoneDraft(number = "", label = "Di động", isPrimary = true))
            isInitialized = true
        }
    }

    val handleSave = {
        val trimmedName = name.trim()
        val validPhones = phoneList
            .map { it.copy(number = it.number.trim()) }
            .filter { it.number.isNotEmpty() }

        if (trimmedName.isBlank()) {
            errorMessage = "Vui lòng nhập Họ và tên!"
        } else if (validPhones.isEmpty()) {
            errorMessage = "Vui lòng nhập ít nhất một Số điện thoại hợp lệ!"
        } else {
            // Đảm bảo có ít nhất 1 số được đánh dấu là chính
            val hasPrimary = validPhones.any { it.isPrimary }
            val finalPhoneItems = validPhones.mapIndexed { index, draft ->
                PhoneNumberItem(
                    id = draft.id,
                    number = draft.number,
                    label = draft.label,
                    isPrimary = if (!hasPrimary && index == 0) true else draft.isPrimary
                )
            }

            if (contactId != null) {
                val base = existingContact ?: Contact(id = contactId, name = trimmedName)
                val updatedContact = base.copy(
                    name = trimmedName,
                    email = email.trim().ifEmpty { null },
                    phoneNumbers = finalPhoneItems
                )
                viewModel.updateContact(updatedContact) {
                    onSaveSuccess()
                }
            } else {
                viewModel.addContact(
                    name = trimmedName,
                    email = email.trim().ifEmpty { null },
                    avatarColor = 0xFF2563EB,
                    phoneNumbers = finalPhoneItems
                ) {
                    onSaveSuccess()
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBgGradient)
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = if (isEditing) "Chỉnh sửa liên hệ" else "Thêm liên hệ mới",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onBackClick) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Quay lại",
                                tint = TextPrimary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    },
                    actions = {
                        IconButton(onClick = handleSave) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = if (isEditing) "Cập nhật" else "Lưu",
                                tint = PrimaryBlue,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent
                    )
                )
            }
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(vertical = 16.dp)
            ) {

                if (errorMessage.isNotEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(DeleteRedBg)
                                .padding(14.dp)
                        ) {
                            Text(
                                text = errorMessage,
                                color = DeleteRed,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                // Họ và tên
                item {
                    OutlinedTextField(
                        value = name,
                        onValueChange = {
                            name = it
                            if (errorMessage.isNotEmpty()) errorMessage = ""
                        },
                        label = { Text("Họ và tên (*)", color = TextSecondary) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = null,
                                tint = PrimaryBlue,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White,
                            focusedBorderColor = PrimaryBlue,
                            unfocusedBorderColor = InputBorder,
                            cursorColor = PrimaryBlue,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Email
                item {
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email (Tùy chọn)", color = TextSecondary) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Email,
                                contentDescription = null,
                                tint = PrimaryBlue,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White,
                            focusedBorderColor = PrimaryBlue,
                            unfocusedBorderColor = InputBorder,
                            cursorColor = PrimaryBlue,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Header Phần Số điện thoại
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Danh sách số điện thoại (*)",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )

                        TextButton(
                            onClick = {
                                phoneList.add(PhoneDraft(number = "", label = "Di động", isPrimary = false))
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                tint = PrimaryBlue,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Thêm số", color = PrimaryBlue, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Danh sách động các trường nhập số điện thoại
                itemsIndexed(phoneList) { index, draft ->
                    PhoneInputItem(
                        draft = draft,
                        canDelete = phoneList.size > 1,
                        onNumberChange = { newNumber ->
                            phoneList[index] = draft.copy(number = newNumber)
                            if (errorMessage.isNotEmpty()) errorMessage = ""
                        },
                        onLabelChange = { newLabel ->
                            phoneList[index] = draft.copy(label = newLabel)
                        },
                        onPrimaryClick = {
                            // Đặt số này thành số chính và bỏ chọn các số khác
                            for (i in phoneList.indices) {
                                phoneList[i] = phoneList[i].copy(isPrimary = (i == index))
                            }
                        },
                        onDeleteClick = {
                            phoneList.removeAt(index)
                            // Nếu xóa số chính và còn số khác thì gán số đầu tiên làm chính
                            if (draft.isPrimary && phoneList.isNotEmpty()) {
                                phoneList[0] = phoneList[0].copy(isPrimary = true)
                            }
                        }
                    )
                }

                item {
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = handleSave,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PrimaryBlue
                        )
                    ) {
                        Text(
                            text = if (isEditing) "Cập nhật liên hệ" else "Lưu liên hệ",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.5.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PhoneInputItem(
    draft: PhoneDraft,
    canDelete: Boolean,
    onNumberChange: (String) -> Unit,
    onLabelChange: (String) -> Unit,
    onPrimaryClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    var labelMenuExpanded by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(CardBg)
            .border(
                BorderStroke(1.dp, if (draft.isPrimary) PrimaryBlue.copy(alpha = 0.5f) else CardBorder),
                RoundedCornerShape(14.dp)
            )
            .padding(12.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Thanh công cụ nhãn & số chính
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Nhãn phân loại (Dropdown)
                Box {
                    Surface(
                        onClick = { labelMenuExpanded = true },
                        shape = RoundedCornerShape(8.dp),
                        color = PrimaryBlueLight,
                        modifier = Modifier.height(32.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp)
                        ) {
                            Text(
                                text = draft.label,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = PrimaryBlue
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = null,
                                tint = PrimaryBlue,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = labelMenuExpanded,
                        onDismissRequest = { labelMenuExpanded = false }
                    ) {
                        AVAILABLE_LABELS.forEach { labelOption ->
                            DropdownMenuItem(
                                text = { Text(labelOption) },
                                onClick = {
                                    onLabelChange(labelOption)
                                    labelMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Đánh dấu số chính
                    Surface(
                        onClick = onPrimaryClick,
                        shape = RoundedCornerShape(8.dp),
                        color = if (draft.isPrimary) Color(0xFFFEF3C7) else Color(0xFFF1F5F9),
                        modifier = Modifier.height(32.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        ) {
                            Icon(
                                imageVector = if (draft.isPrimary) Icons.Default.Star else Icons.Outlined.StarOutline,
                                contentDescription = null,
                                tint = if (draft.isPrimary) Color(0xFFD97706) else TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (draft.isPrimary) "Số chính" else "Đặt số chính",
                                fontSize = 12.sp,
                                fontWeight = if (draft.isPrimary) FontWeight.Bold else FontWeight.Normal,
                                color = if (draft.isPrimary) Color(0xFFD97706) else TextSecondary
                            )
                        }
                    }

                    // Nút xóa số điện thoại
                    if (canDelete) {
                        Spacer(modifier = Modifier.width(8.dp))
                        IconButton(
                            onClick = onDeleteClick,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Xóa số này",
                                tint = DeleteRed,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Trường nhập số điện thoại
            OutlinedTextField(
                value = draft.number,
                onValueChange = onNumberChange,
                placeholder = { Text("Nhập số điện thoại...", color = TextSecondary, fontSize = 14.sp) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Phone,
                        contentDescription = null,
                        tint = PrimaryBlue,
                        modifier = Modifier.size(18.dp)
                    )
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White,
                    focusedBorderColor = PrimaryBlue,
                    unfocusedBorderColor = InputBorder,
                    cursorColor = PrimaryBlue,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
