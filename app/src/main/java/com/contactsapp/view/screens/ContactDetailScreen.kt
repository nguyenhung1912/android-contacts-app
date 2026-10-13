package com.contactsapp.view.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.contactsapp.model.Contact
import com.contactsapp.model.PhoneNumberItem
import com.contactsapp.ui.theme.*
import com.contactsapp.util.makePhoneCall
import com.contactsapp.view.components.ContactAvatar
import com.contactsapp.view.components.ContactDialog
import com.contactsapp.viewmodel.ContactViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactDetailScreen(
    contactId: Long,
    viewModel: ContactViewModel,
    onBackClick: () -> Unit,
    onEditClick: (Contact) -> Unit,
    onDeleteSuccess: () -> Unit = onBackClick
) {
    val context = LocalContext.current
    // Quan sát Contact từ Flow để UI tự động cập nhật khi CSDL thay đổi
    val contactFlow = remember(contactId) { viewModel.getContactStreamById(contactId) }
    val contact by contactFlow.collectAsState(initial = viewModel.getContactById(contactId))

    var overflowMenuExpanded by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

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
                            text = "Chi tiết liên hệ",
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
                        contact?.let { currentContact ->
                            IconButton(onClick = { onEditClick(currentContact) }) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Chỉnh sửa",
                                    tint = PrimaryBlue,
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            Box {
                                IconButton(onClick = { overflowMenuExpanded = true }) {
                                    Icon(
                                        imageVector = Icons.Default.MoreVert,
                                        contentDescription = "Tùy chọn thêm",
                                        tint = TextPrimary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }

                                DropdownMenu(
                                    expanded = overflowMenuExpanded,
                                    onDismissRequest = { overflowMenuExpanded = false },
                                    shape = RoundedCornerShape(14.dp),
                                    containerColor = CardBg,
                                    border = BorderStroke(1.dp, CardBorder)
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Chia sẻ liên hệ", fontWeight = FontWeight.Medium, color = TextPrimary) },
                                        onClick = {
                                            overflowMenuExpanded = false
                                            val phonesText = currentContact.phoneNumbers.joinToString("\n") {
                                                "${it.label}: ${it.number}${if (it.isPrimary) " (Chính)" else ""}"
                                            }
                                            val emailText = if (!currentContact.email.isNullOrBlank()) "\nEmail: ${currentContact.email}" else ""
                                            val shareText = "Liên hệ: ${currentContact.name}\n$phonesText$emailText"
                                            val sendIntent = Intent().apply {
                                                action = Intent.ACTION_SEND
                                                putExtra(Intent.EXTRA_TEXT, shareText)
                                                type = "text/plain"
                                            }
                                            val shareIntent = Intent.createChooser(sendIntent, "Chia sẻ liên hệ")
                                            try {
                                                context.startActivity(shareIntent)
                                            } catch (_: Exception) {
                                                Toast.makeText(context, "Không thể mở ứng dụng chia sẻ", Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Default.Share,
                                                contentDescription = null,
                                                tint = PrimaryBlue
                                            )
                                        }
                                    )

                                    DropdownMenuItem(
                                        text = { Text("Xóa liên hệ", fontWeight = FontWeight.Medium, color = DeleteRed) },
                                        onClick = {
                                            overflowMenuExpanded = false
                                            showDeleteDialog = true
                                        },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Default.Delete,
                                                contentDescription = null,
                                                tint = DeleteRed
                                            )
                                        }
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent
                    )
                )
            }
        ) { innerPadding ->
            val currentContact = contact
            if (currentContact == null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Không tìm thấy liên hệ",
                        color = TextSecondary,
                        fontSize = 16.sp
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(horizontal = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    contentPadding = PaddingValues(top = 16.dp, bottom = 40.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            ContactAvatar(name = currentContact.name, size = 96.dp)
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = currentContact.name,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            if (!currentContact.email.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = currentContact.email,
                                    fontSize = 14.sp,
                                    color = TextSecondary
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            val (badgeText, badgeIcon, badgeColor, badgeBg) = when (currentContact.syncStatus) {
                                com.contactsapp.model.SyncStatus.SYNCED -> SyncBadge(
                                    text = "Đã đồng bộ với máy",
                                    icon = Icons.Default.Check,
                                    color = Color(0xFF059669),
                                    bg = Color(0xFFD1FAE5)
                                )
                                com.contactsapp.model.SyncStatus.PENDING_INSERT, com.contactsapp.model.SyncStatus.PENDING_UPDATE -> SyncBadge(
                                    text = "Đang chờ đồng bộ",
                                    icon = Icons.Default.Refresh,
                                    color = Color(0xFFD97706),
                                    bg = Color(0xFFFEF3C7)
                                )
                                com.contactsapp.model.SyncStatus.PENDING_DELETE -> SyncBadge(
                                    text = "Đang chờ xóa khỏi máy",
                                    icon = Icons.Default.Refresh,
                                    color = Color(0xFFEF4444),
                                    bg = Color(0xFFFEE2E2)
                                )
                                com.contactsapp.model.SyncStatus.LOCAL_ONLY -> SyncBadge(
                                    text = "Chỉ lưu trong ứng dụng",
                                    icon = Icons.Default.Person,
                                    color = TextSecondary,
                                    bg = CardBorder
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(badgeBg)
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Icon(
                                    imageVector = badgeIcon,
                                    contentDescription = null,
                                    tint = badgeColor,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = badgeText,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = badgeColor
                                )
                            }
                        }
                    }

                    // Tiêu đề số điện thoại
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp, bottom = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Số điện thoại (${currentContact.phoneNumbers.size})",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                        }
                    }

                    // Danh sách từng số điện thoại
                    items(currentContact.phoneNumbers) { phoneItem ->
                        PhoneDetailCard(
                            item = phoneItem,
                            onCallClick = { makePhoneCall(context, phoneItem.number) },
                            onCopyClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                val clip = ClipData.newPlainText("Phone Number", phoneItem.number)
                                clipboard.setPrimaryClip(clip)
                                Toast.makeText(context, "Đã sao chép ${phoneItem.number}", Toast.LENGTH_SHORT).show()
                            }
                        )
                    }

                    // Card Email nếu có
                    if (!currentContact.email.isNullOrBlank()) {
                        item {
                            EmailDetailCard(
                                email = currentContact.email,
                                onSendEmailClick = {
                                    val intent = Intent(Intent.ACTION_SENDTO).apply {
                                        data = Uri.parse("mailto:${currentContact.email}")
                                    }
                                    try {
                                        context.startActivity(intent)
                                    } catch (_: Exception) {
                                        Toast.makeText(context, "Không có ứng dụng email phù hợp", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                onCopyClick = {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    val clip = ClipData.newPlainText("Email", currentContact.email)
                                    clipboard.setPrimaryClip(clip)
                                    Toast.makeText(context, "Đã sao chép Email", Toast.LENGTH_SHORT).show()
                                }
                            )
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    // Nút gọi số chính nhanh nhất
                    if (currentContact.phoneNumber.isNotEmpty()) {
                        item {
                            Button(
                                onClick = { makePhoneCall(context, currentContact.phoneNumber) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = CallGreen)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Phone,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Gọi ${currentContact.phoneNumber}",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.5.sp
                                )
                            }
                        }
                    }

                    // Nút Chỉnh sửa
                    item {
                        OutlinedButton(
                            onClick = { onEditClick(currentContact) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, PrimaryBlue.copy(alpha = 0.5f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = PrimaryBlue)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Chỉnh sửa liên hệ",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp
                            )
                        }
                    }

                    // Nút Xóa
                    item {
                        Button(
                            onClick = { showDeleteDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = DeleteRedBg)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = null,
                                tint = DeleteRed,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Xóa liên hệ này",
                                color = DeleteRed,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.5.sp
                            )
                        }
                    }
                }
            }
        }

        contact?.let { c ->
            ContactDialog(
                visible = showDeleteDialog,
                onDismissRequest = { showDeleteDialog = false },
                title = "Xóa liên hệ?",
                icon = Icons.Default.Delete,
                iconTint = DeleteRed,
                iconBackground = DeleteRedBg,
                message = "Bạn có chắc chắn muốn xóa \"${c.name}\" và toàn bộ các số điện thoại liên kết?\nHành động này không thể hoàn tác.",
                confirmText = "Xóa liên hệ",
                confirmButtonGradient = Brush.horizontalGradient(listOf(DeleteRed, DeleteRed)),
                onConfirm = {
                    showDeleteDialog = false
                    viewModel.deleteContact(c)
                    onDeleteSuccess()
                },
                dismissText = "Hủy",
                onDismiss = { showDeleteDialog = false }
            )
        }
    }
}

@Composable
private fun PhoneDetailCard(
    item: PhoneNumberItem,
    onCallClick: () -> Unit,
    onCopyClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(CardBg)
            .border(
                BorderStroke(1.dp, if (item.isPrimary) PrimaryBlue.copy(alpha = 0.35f) else CardBorder),
                shape = RoundedCornerShape(16.dp)
            )
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(PrimaryBlueLight),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Phone,
                    contentDescription = null,
                    tint = PrimaryBlue,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = item.label,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextSecondary
                    )
                    if (item.isPrimary) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xFFFEF3C7))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = null,
                                    tint = Color(0xFFD97706),
                                    modifier = Modifier.size(11.dp)
                                )
                                Spacer(modifier = Modifier.width(2.dp))
                                Text(
                                    text = "Chính",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFD97706)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = item.number,
                    fontSize = 16.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            }

            IconButton(onClick = onCopyClick) {
                Icon(
                    imageVector = Icons.Default.ContentCopy,
                    contentDescription = "Sao chép",
                    tint = PrimaryBlue,
                    modifier = Modifier.size(19.dp)
                )
            }

            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(CallGreenBg)
                    .clickable { onCallClick() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Phone,
                    contentDescription = "Gọi ngay",
                    tint = CallGreen,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun EmailDetailCard(
    email: String,
    onSendEmailClick: () -> Unit,
    onCopyClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(CardBg)
            .border(BorderStroke(1.dp, CardBorder), shape = RoundedCornerShape(16.dp))
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(PrimaryBlueLight),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Email,
                    contentDescription = null,
                    tint = PrimaryBlue,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Email",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = email,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary
                )
            }

            IconButton(onClick = onCopyClick) {
                Icon(
                    imageVector = Icons.Default.ContentCopy,
                    contentDescription = "Sao chép",
                    tint = PrimaryBlue,
                    modifier = Modifier.size(19.dp)
                )
            }

            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(PrimaryBlueLight)
                    .clickable { onSendEmailClick() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Email,
                    contentDescription = "Gửi email",
                    tint = PrimaryBlue,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

private data class SyncBadge(
    val text: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val color: Color,
    val bg: Color
)
