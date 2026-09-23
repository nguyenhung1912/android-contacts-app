package com.example.contacts_app

import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs

val AvatarColors = listOf(
    Color(0xFF007AFF),
    Color(0xFF34C759),
    Color(0xFFFF9500),
    Color(0xFFAF52DE),
    Color(0xFFFF2D55),
    Color(0xFF5856D6),
    Color(0xFF5AC8FA)  
)

/**
 * Hàm tiện ích sử dụng Intent để thực hiện cuộc gọi:
 * Sử dụng Intent.ACTION_DIAL để mở màn hình quay số điện thoại với số được điền sẵn.
 * Cách làm này an toàn, tuân thủ tiêu chuẩn Android và không bắt buộc cấp quyền nguy hiểm lúc runtime.
 */
fun makePhoneCall(context: Context, phoneNumber: String) {
    try {
        val intent = Intent(Intent.ACTION_DIAL).apply {
            data = "tel:${phoneNumber.trim()}".toUri()
        }
        context.startActivity(intent)
    } catch (e: Exception) {
        Toast.makeText(context, "Không thể mở ứng dụng gọi điện", Toast.LENGTH_SHORT).show()
    }
}

/**
 * Thanh tìm kiếm liên lạc phong cách iOS:
 * - Bo tròn các góc mềm mại.
 * - Có biểu tượng kính lúp và nút xóa nhanh nội dung tìm kiếm.
 */
@Composable
fun ContactSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        placeholder = {
            Text(
                text = "Tìm kiếm theo tên hoặc số điện thoại...",
                color = Color.Gray,
                fontSize = 14.sp
            )
        },
        leadingIcon = {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = "Tìm kiếm",
                tint = Color.Gray
            )
        },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Xóa tìm kiếm",
                        tint = Color.Gray
                    )
                }
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = Color.LightGray.copy(alpha = 0.5f),
            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
        )
    )
}

/**
 * Thành phần hiển thị Avatar hình tròn phong cách iOS:
 * Lấy chữ cái đầu tiên của tên và tự động gán một màu nền tương ứng.
 */
@Composable
fun ContactAvatar(
    name: String,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp
) {
    // Lấy ký tự đầu tiên viết hoa
    val initial = if (name.isNotBlank()) name.trim().first().uppercase() else "?"
    // Chọn màu nền dựa trên mã băm của tên
    val colorIndex = abs(name.hashCode()) % AvatarColors.size
    val backgroundColor = AvatarColors[colorIndex]

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(backgroundColor),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initial,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = (size.value * 0.42).sp
        )
    }
}

/**
 * Thành phần hiển thị một dòng liên hệ:
 * - Sử dụng Card làm khung chứa.
 * - Sử dụng Modifier.shadow() để đổ bóng và Modifier.padding() để căn chỉnh lề.
 * - Sử dụng Row để xếp Avatar cạnh thông tin liên hệ.
 * - Sử dụng Column để xếp Tên và Số điện thoại theo chiều dọc.
 * - Tích hợp DropdownMenu (Menu popup) khi bấm nút 3 chấm.
 */
@Composable
fun ContactItem(
    contact: Contact,
    onContactClick: () -> Unit,
    onCallClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Trạng thái đóng/mở menu DropdownMenu
    var menuExpanded by remember { mutableStateOf(false) }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .shadow(elevation = 2.dp, shape = RoundedCornerShape(14.dp))
            .clickable { onContactClick() },
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 1. Avatar tròn
            ContactAvatar(name = contact.name, size = 48.dp)

            Spacer(modifier = Modifier.width(14.dp))

            // 2. Bố cục Column chứa Tên và Số điện thoại
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = contact.name,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = contact.phoneNumber,
                    fontSize = 14.sp,
                    color = Color.Gray
                )
            }

            // 3. Nút 3 chấm mở DropdownMenu
            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "Menu tùy chọn",
                        tint = Color.Gray
                    )
                }

                // Menu hiển thị các thao tác cho liên hệ
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Xem chi tiết") },
                        onClick = {
                            menuExpanded = false
                            onContactClick()
                        },
                        leadingIcon = {
                            Icon(Icons.Default.Info, contentDescription = null, tint = Color(0xFF007AFF))
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Gọi điện") },
                        onClick = {
                            menuExpanded = false
                            onCallClick()
                        },
                        leadingIcon = {
                            Icon(Icons.Default.Phone, contentDescription = null, tint = Color(0xFF34C759))
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Chỉnh sửa") },
                        onClick = {
                            menuExpanded = false
                            onEditClick()
                        },
                        leadingIcon = {
                            Icon(Icons.Default.Edit, contentDescription = null, tint = Color(0xFFFF9500))
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Xóa", color = MaterialTheme.colorScheme.error) },
                        onClick = {
                            menuExpanded = false
                            onDeleteClick()
                        },
                        leadingIcon = {
                            Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        }
                    )
                }
            }
        }
    }
}

/**
 * Hộp thoại hiển thị thông tin chi tiết một liên lạc (AlertDialog):
 * - Hiển thị Avatar lớn, Tên, Số điện thoại, Email, Ghi chú.
 * - Có nút "Gọi điện thoại" nổi bật để kích hoạt Intent gọi điện.
 * - Có nút "Chỉnh sửa" và "Đóng".
 */
@Composable
fun ContactDetailDialog(
    contact: Contact,
    onDismiss: () -> Unit,
    onCallClick: () -> Unit,
    onEditClick: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(20.dp),
        title = null,
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Avatar kích thước lớn
                ContactAvatar(name = contact.name, size = 70.dp)

                Spacer(modifier = Modifier.height(12.dp))

                // Tên liên hệ
                Text(
                    text = contact.name,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Khung chứa thông tin số điện thoại
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp)
                    ) {
                        DetailInfoRow(label = "Số điện thoại", value = contact.phoneNumber)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Nút Gọi điện thoại (Kích hoạt Intent)
                Button(
                    onClick = onCallClick,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF34C759) // Màu xanh lá đặc trưng của nút gọi iOS
                    )
                ) {
                    Icon(imageVector = Icons.Default.Phone, contentDescription = null, tint = Color.White)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "Gọi điện thoại", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onEditClick) {
                Text(text = "Chỉnh sửa", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "Đóng", color = Color.Gray)
            }
        }
    )
}

/**
 * Hiển thị một dòng nhãn và giá trị chi tiết
 */
@Composable
fun DetailInfoRow(label: String, value: String) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(text = label, fontSize = 12.sp, color = Color.Gray)
        Spacer(modifier = Modifier.height(2.dp))
        Text(text = value, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
    }
}

/**
 * Thành phần danh sách sử dụng LazyColumn để cuộn danh bạ một cách tối ưu.
 */
@Composable
fun ContactList(
    contacts: List<Contact>,
    onContactClick: (Contact) -> Unit,
    onCallClick: (Contact) -> Unit,
    onEditClick: (Contact) -> Unit,
    onDeleteClick: (Contact) -> Unit,
    modifier: Modifier = Modifier
) {
    if (contacts.isEmpty()) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Không tìm thấy liên hệ nào",
                color = Color.Gray,
                fontSize = 16.sp
            )
        }
    } else {
        LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 4.dp, bottom = 80.dp)
        ) {
            items(contacts, key = { it.id }) { contact ->
                ContactItem(
                    contact = contact,
                    onContactClick = { onContactClick(contact) },
                    onCallClick = { onCallClick(contact) },
                    onEditClick = { onEditClick(contact) },
                    onDeleteClick = { onDeleteClick(contact) }
                )
            }
        }
    }
}

/**
 * Hộp thoại Thêm mới hoặc Chỉnh sửa một liên hệ (AlertDialog):
 * - Nếu initialContact == null: Là chức năng "Thêm mới liên hệ".
 * - Nếu initialContact != null: Là chức năng "Chỉnh sửa liên hệ".
 * - Kiểm tra hợp lệ: Bắt buộc người dùng nhập Họ tên và Số điện thoại.
 */
@Composable
fun ContactFormDialog(
    initialContact: Contact? = null,
    onDismiss: () -> Unit,
    onSave: (name: String, phoneNumber: String) -> Unit
) {
    val isEditing = initialContact != null
    var name by remember { mutableStateOf(initialContact?.name ?: "") }
    var phoneNumber by remember { mutableStateOf(initialContact?.phoneNumber ?: "") }
    var errorMessage by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(20.dp),
        title = {
            Text(
                text = if (isEditing) "Chỉnh sửa liên hệ" else "Thêm liên hệ mới",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (errorMessage.isNotEmpty()) {
                    Text(
                        text = errorMessage,
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        if (errorMessage.isNotEmpty()) errorMessage = ""
                    },
                    label = { Text("Họ và tên (*)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = phoneNumber,
                    onValueChange = {
                        phoneNumber = it
                        if (errorMessage.isNotEmpty()) errorMessage = ""
                    },
                    label = { Text("Số điện thoại (*)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isBlank()) {
                        errorMessage = "Vui lòng nhập Họ và tên!"
                    } else if (phoneNumber.isBlank()) {
                        errorMessage = "Vui lòng nhập Số điện thoại!"
                    } else {
                        onSave(name.trim(), phoneNumber.trim())
                    }
                },
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(text = if (isEditing) "Cập nhật" else "Lưu")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "Hủy", color = Color.Gray)
            }
        }
    )
}
