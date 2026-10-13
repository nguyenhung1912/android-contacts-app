package com.contactsapp.view.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.ripple
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.contactsapp.model.Contact
import com.contactsapp.ui.theme.*

@Composable
fun ContactItem(
    contact: Contact,
    onContactClick: () -> Unit,
    onCallClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 5.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(CardBg)
            .border(BorderStroke(1.dp, CardBorder), RoundedCornerShape(14.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = PrimaryBlue.copy(alpha = 0.12f))
            ) { onContactClick() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {

            ContactAvatar(name = contact.name, size = 50.dp)

            Spacer(modifier = Modifier.width(14.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = contact.name,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    when (contact.syncStatus) {
                        com.contactsapp.model.SyncStatus.SYNCED -> {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Đã đồng bộ máy",
                                tint = androidx.compose.ui.graphics.Color(0xFF10B981),
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        com.contactsapp.model.SyncStatus.PENDING_INSERT, com.contactsapp.model.SyncStatus.PENDING_UPDATE -> {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Đang chờ đồng bộ",
                                tint = androidx.compose.ui.graphics.Color(0xFFF59E0B),
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        com.contactsapp.model.SyncStatus.PENDING_DELETE -> {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Đang chờ xóa",
                                tint = androidx.compose.ui.graphics.Color(0xFFEF4444),
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        com.contactsapp.model.SyncStatus.LOCAL_ONLY -> {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = "Chỉ lưu nội bộ",
                                tint = TextSecondary.copy(alpha = 0.5f),
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(3.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = contact.phoneNumber.ifEmpty { "Chưa có số" },
                        fontSize = 13.5.sp,
                        color = TextSecondary
                    )
                    if (contact.phoneNumbers.size > 1) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(PrimaryBlueLight)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "+${contact.phoneNumbers.size - 1}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = PrimaryBlue
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(CallGreenBg)
                    .clickable { onCallClick() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Phone,
                    contentDescription = "Gọi ngay",
                    tint = CallGreen,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}
