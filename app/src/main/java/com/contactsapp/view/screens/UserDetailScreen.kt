package com.contactsapp.view.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.contactsapp.data.model.User
import com.contactsapp.ui.theme.*
import com.contactsapp.util.copyToClipboard
import com.contactsapp.util.makePhoneCall
import com.contactsapp.view.components.ContactDialog
import com.contactsapp.view.components.UserAvatar
import com.contactsapp.view.components.UserFormDialog
import com.contactsapp.viewmodel.UserViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserDetailScreen(
    userId: String,
    viewModel: UserViewModel,
    onBackClick: () -> Unit,
    onDeleteSuccess: () -> Unit
) {
    val context = LocalContext.current

    // Luồng dữ liệu một chiều (UDF): Quan sát các LiveData từ UserViewModel
    val user by viewModel.userDetail.observeAsState(null)
    val isLoading by viewModel.isLoading.observeAsState(false)
    val isActionInProgress by viewModel.isActionInProgress.observeAsState(false)
    val errorUserDetail by viewModel.errorUserDetail.observeAsState(null)
    val uiMessage by viewModel.uiMessage.observeAsState(null)

    var showEditDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    // Gọi API lấy thông tin chi tiết khi mở màn hình
    LaunchedEffect(userId) {
        viewModel.fetchUserDetail(userId)
    }

    DisposableEffect(Unit) {
        onDispose {
            viewModel.clearUserDetail()
        }
    }

    // Hiển thị thông báo Toast
    LaunchedEffect(uiMessage) {
        uiMessage?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            viewModel.clearUiMessage()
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
                            text = "Chi tiết người dùng",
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
                        user?.let {
                            IconButton(onClick = { showEditDialog = true }) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Chỉnh sửa",
                                    tint = PrimaryBlue,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            IconButton(onClick = { showDeleteDialog = true }) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Xóa",
                                    tint = DeleteRed,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent
                    )
                )
            }
        ) { innerPadding ->
            when {
                isLoading && user == null -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = PrimaryBlue, strokeWidth = 3.dp)
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "Đang tải thông tin chi tiết...",
                                color = TextSecondary,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
                errorUserDetail != null && user == null -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = DeleteRed, modifier = Modifier.size(48.dp))
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("Không thể tải thông tin", fontWeight = FontWeight.Bold, fontSize = 17.sp, color = TextPrimary)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(text = errorUserDetail ?: "", fontSize = 13.sp, color = TextSecondary)
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = { viewModel.fetchUserDetail(userId) },
                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Thử lại")
                            }
                        }
                    }
                }
                user != null -> {
                    val currentUser = user!!
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .padding(horizontal = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        contentPadding = PaddingValues(top = 16.dp, bottom = 40.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Profile Header
                        item {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                UserAvatar(
                                    name = currentUser.name,
                                    avatarUrl = currentUser.avatar,
                                    size = 100.dp
                                )

                                Spacer(modifier = Modifier.height(16.dp))

                                Text(
                                    text = currentUser.name,
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )

                                Spacer(modifier = Modifier.height(6.dp))

                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(PrimaryBlueLight)
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "MockAPI ID: #${currentUser.id}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = PrimaryBlue
                                    )
                                }
                            }
                        }

                        // Phone Card
                        item {
                            UserDetailInfoCard(
                                icon = Icons.Default.Phone,
                                iconTint = PrimaryBlue,
                                iconBg = PrimaryBlueLight,
                                label = "Số điện thoại",
                                value = currentUser.phone,
                                onActionClick = { makePhoneCall(context, currentUser.phone) },
                                actionText = "Gọi",
                                actionColor = CallGreen,
                                onCopyClick = {
                                    copyToClipboard(context, "Số điện thoại", currentUser.phone)
                                    Toast.makeText(context, "Đã sao chép: ${currentUser.phone}", Toast.LENGTH_SHORT).show()
                                }
                            )
                        }

                        // Email Card
                        if (currentUser.email.isNotBlank()) {
                            item {
                                UserDetailInfoCard(
                                    icon = Icons.Default.Email,
                                    iconTint = PrimaryBlue,
                                    iconBg = PrimaryBlueLight,
                                    label = "Địa chỉ Email",
                                    value = currentUser.email,
                                    onActionClick = {
                                        val intent = Intent(Intent.ACTION_SENDTO).apply {
                                            data = Uri.parse("mailto:${currentUser.email}")
                                        }
                                        try {
                                            context.startActivity(intent)
                                        } catch (_: Exception) {
                                            Toast.makeText(context, "Không tìm thấy ứng dụng email", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    actionText = "Gửi",
                                    actionColor = PrimaryBlue,
                                    onCopyClick = {
                                        copyToClipboard(context, "Email", currentUser.email)
                                        Toast.makeText(context, "Đã sao chép: ${currentUser.email}", Toast.LENGTH_SHORT).show()
                                    }
                                )
                            }
                        }

                        item {
                            Spacer(modifier = Modifier.height(12.dp))
                        }

                        // Edit Button
                        item {
                            OutlinedButton(
                                onClick = { showEditDialog = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, PrimaryBlue),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = PrimaryBlue)
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Chỉnh sửa thông tin", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }

                        // Delete Button
                        item {
                            Button(
                                onClick = { showDeleteDialog = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = DeleteRedBg)
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = null, tint = DeleteRed, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Xóa người dùng này", color = DeleteRed, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }

        // Dialog Sửa thông tin User
        user?.let { currentUser ->
            UserFormDialog(
                visible = showEditDialog,
                userToEdit = currentUser,
                isSubmitting = isActionInProgress,
                onDismissRequest = { showEditDialog = false },
                onSubmit = { updatedUser ->
                    viewModel.updateUser(currentUser.id, updatedUser) {
                        showEditDialog = false
                    }
                }
            )

            // Dialog Xác nhận Xóa User
            ContactDialog(
                visible = showDeleteDialog,
                onDismissRequest = { showDeleteDialog = false },
                title = "Xóa người dùng?",
                icon = Icons.Default.Delete,
                iconTint = DeleteRed,
                iconBackground = DeleteRedBg,
                message = "Bạn có chắc chắn muốn xóa \"${currentUser.name}\" (ID: ${currentUser.id}) khỏi MockAPI?\nHành động này không thể hoàn tác.",
                confirmText = "Xóa người dùng",
                onConfirm = {
                    showDeleteDialog = false
                    viewModel.deleteUser(currentUser.id) {
                        onDeleteSuccess()
                    }
                },
                dismissText = "Hủy",
                onDismiss = { showDeleteDialog = false }
            )
        }
    }
}

@Composable
private fun UserDetailInfoCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    iconBg: Color,
    label: String,
    value: String,
    actionText: String,
    actionColor: Color,
    onActionClick: () -> Unit,
    onCopyClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(CardBg)
            .border(BorderStroke(1.dp, CardBorder), RoundedCornerShape(16.dp))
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
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = value,
                    fontSize = 16.sp,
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
                    .clip(RoundedCornerShape(10.dp))
                    .background(actionColor.copy(alpha = 0.12f))
                    .clickable { onActionClick() }
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = actionText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = actionColor
                )
            }
        }
    }
}
