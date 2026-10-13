package com.contactsapp.view.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.contactsapp.model.Contact
import com.contactsapp.ui.theme.*
import com.contactsapp.util.PermissionUtils
import com.contactsapp.util.makePhoneCall
import com.contactsapp.view.components.ContactDialog
import com.contactsapp.view.components.ContactList
import com.contactsapp.view.components.ContactSearchBar
import com.contactsapp.viewmodel.ContactViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactListScreen(
    viewModel: ContactViewModel,
    onContactClick: (Contact) -> Unit,
    onAddClick: () -> Unit,
    onEditClick: (Contact) -> Unit,
    onDeleteClick: (Contact) -> Unit = { contact ->
        viewModel.deleteContact(contact)
    }
) {
    val context = LocalContext.current
    val searchQuery by viewModel.searchQuery.collectAsState()
    val filteredContacts by viewModel.filteredContacts.collectAsState()
    val isSyncing by viewModel.isSyncing.collectAsState()

    var contactToDelete by remember { mutableStateOf<Contact?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val readGranted = permissions[android.Manifest.permission.READ_CONTACTS] ?: false
        val writeGranted = permissions[android.Manifest.permission.WRITE_CONTACTS] ?: false
        if (readGranted && writeGranted) {
            Toast.makeText(context, "Đã cấp quyền danh bạ hệ thống", Toast.LENGTH_SHORT).show()
            viewModel.startObservingSystemContacts()
            viewModel.syncContacts()
        } else {
            Toast.makeText(context, "Cần cấp quyền danh bạ để đồng bộ với máy", Toast.LENGTH_LONG).show()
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
                            text = "Danh bạ",
                            fontSize = 28.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = TextPrimary,
                            letterSpacing = (-0.5).sp
                        )
                    },
                    actions = {
                        IconButton(
                            onClick = {
                                if (!isSyncing) {
                                    if (PermissionUtils.hasContactsPermissions(context)) {
                                        viewModel.startObservingSystemContacts()
                                        viewModel.syncContacts()
                                    } else {
                                        permissionLauncher.launch(PermissionUtils.CONTACTS_PERMISSIONS)
                                    }
                                }
                            },
                            enabled = !isSyncing
                        ) {
                            if (isSyncing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = PrimaryBlue
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Đồng bộ danh bạ",
                                    tint = PrimaryBlue,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        IconButton(onClick = onAddClick) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Thêm liên hệ",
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
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {

                ContactSearchBar(
                    query = searchQuery,
                    onQueryChange = { viewModel.updateSearchQuery(it) }
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${filteredContacts.size} số liên lạc khả dụng",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextSecondary
                    )

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(PrimaryBlue)
                            .clickable { onAddClick() }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Thêm mới",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                        }
                    }
                }

                ContactList(
                    contacts = filteredContacts,
                    onContactClick = { contact ->
                        onContactClick(contact)
                    },
                    onCallClick = { contact ->
                        makePhoneCall(context, contact.phoneNumber)
                    }
                )
            }
        }

        ContactDialog(
            visible = contactToDelete != null,
            onDismissRequest = { contactToDelete = null },
            title = "Xóa liên hệ?",
            icon = Icons.Default.Delete,
            iconTint = DeleteRed,
            iconBackground = DeleteRedBg,
            message = "Bạn có chắc chắn muốn xóa \"${contactToDelete?.name}\"?\nHành động này không thể hoàn tác.",
            confirmText = "Xóa liên hệ",
            confirmButtonGradient = Brush.horizontalGradient(listOf(DeleteRed, DeleteRed)),
            onConfirm = {
                val contact = contactToDelete
                contactToDelete = null
                if (contact != null) {
                    onDeleteClick(contact)
                    Toast.makeText(context, "Đã xóa ${contact.name}", Toast.LENGTH_SHORT).show()
                }
            },
            dismissText = "Hủy",
            onDismiss = { contactToDelete = null }
        )
    }
}
