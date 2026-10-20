package com.contactsapp.view.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.contactsapp.data.model.User
import com.contactsapp.ui.theme.*
import com.contactsapp.util.appTextFieldColors

@Composable
fun UserFormDialog(
    visible: Boolean,
    userToEdit: User? = null,
    isSubmitting: Boolean = false,
    onDismissRequest: () -> Unit,
    onSubmit: (User) -> Unit
) {
    if (!visible) return

    val isEditing = userToEdit != null

    var name by remember(userToEdit) { mutableStateOf(userToEdit?.name ?: "") }
    var phone by remember(userToEdit) { mutableStateOf(userToEdit?.phone ?: "") }
    var email by remember(userToEdit) { mutableStateOf(userToEdit?.email ?: "") }
    var avatarUrl by remember(userToEdit) { mutableStateOf(userToEdit?.avatar ?: "") }

    var errorMessage by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = {
            if (!isSubmitting) onDismissRequest()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .clip(RoundedCornerShape(20.dp))
                .background(CardBg)
                .border(BorderStroke(1.dp, CardBorder), RoundedCornerShape(20.dp))
                .padding(22.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (isEditing) "Chỉnh sửa người dùng" else "Thêm người dùng mới",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Avatar preview
                UserAvatar(
                    name = name.ifBlank { "User" },
                    avatarUrl = avatarUrl,
                    size = 72.dp
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Error message banner
                AnimatedVisibility(visible = errorMessage != null) {
                    errorMessage?.let {
                        Text(
                            text = it,
                            color = DeleteRed,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(DeleteRedBg)
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                }

                // Name field
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        errorMessage = null
                    },
                    label = { Text("Họ và tên *") },
                    leadingIcon = {
                        Icon(Icons.Default.Person, contentDescription = null, tint = PrimaryBlue)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = appTextFieldColors(),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Phone field
                OutlinedTextField(
                    value = phone,
                    onValueChange = {
                        phone = it
                        errorMessage = null
                    },
                    label = { Text("Số điện thoại *") },
                    leadingIcon = {
                        Icon(Icons.Default.Phone, contentDescription = null, tint = PrimaryBlue)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    shape = RoundedCornerShape(12.dp),
                    colors = appTextFieldColors(),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Email field
                OutlinedTextField(
                    value = email,
                    onValueChange = {
                        email = it
                        errorMessage = null
                    },
                    label = { Text("Email *") },
                    leadingIcon = {
                        Icon(Icons.Default.Email, contentDescription = null, tint = PrimaryBlue)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    shape = RoundedCornerShape(12.dp),
                    colors = appTextFieldColors(),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Avatar URL field
                OutlinedTextField(
                    value = avatarUrl,
                    onValueChange = { avatarUrl = it },
                    label = { Text("Link ảnh đại diện (Tùy chọn)") },
                    leadingIcon = {
                        Icon(Icons.Default.Image, contentDescription = null, tint = PrimaryBlue)
                    },
                    placeholder = { Text("https://example.com/avatar.jpg", fontSize = 12.sp) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = appTextFieldColors(),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Action buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismissRequest,
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp),
                        shape = RoundedCornerShape(12.dp),
                        enabled = !isSubmitting,
                        border = BorderStroke(1.dp, CardBorder)
                    ) {
                        Text("Hủy", color = TextSecondary, fontWeight = FontWeight.Medium)
                    }

                    Button(
                        onClick = {
                            val trimmedName = name.trim()
                            val trimmedPhone = phone.trim()
                            val trimmedEmail = email.trim()

                            if (trimmedName.isBlank()) {
                                errorMessage = "Vui lòng nhập Họ và tên!"
                            } else if (trimmedPhone.isBlank()) {
                                errorMessage = "Vui lòng nhập Số điện thoại!"
                            } else if (trimmedEmail.isBlank() || !trimmedEmail.contains("@")) {
                                errorMessage = "Vui lòng nhập Email hợp lệ!"
                            } else {
                                val user = User(
                                    id = userToEdit?.id ?: "",
                                    name = trimmedName,
                                    phone = trimmedPhone,
                                    email = trimmedEmail,
                                    avatar = avatarUrl.trim()
                                )
                                onSubmit(user)
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp),
                        shape = RoundedCornerShape(12.dp),
                        enabled = !isSubmitting,
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue)
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(
                                text = if (isEditing) "Lưu thay đổi" else "Thêm mới",
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}
