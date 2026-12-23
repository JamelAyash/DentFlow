package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.UserRole
import com.example.i18n.LocalStrings
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AlertRedContainer
import com.example.ui.theme.DentFlowAqua
import com.example.ui.theme.DentFlowBlue
import com.example.ui.theme.DentFlowNavy
import com.example.ui.theme.KpiAquaTint
import com.example.ui.theme.KpiBlueTint
import com.example.util.AvatarStorageHelper

/**
 * Displays the user's custom locally saved avatar if available,
 * otherwise falls back gracefully to the bundled Doctor/Receptionist illustration.
 */
@Composable
fun ProfileAvatarImage(
    role: UserRole,
    clinicId: String,
    avatarVersion: Int,
    contentDescription: String,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val customBitmap = remember(clinicId, role.key, avatarVersion) {
        val path = AvatarStorageHelper.getExistingAvatarPath(context, clinicId, role.key)
        AvatarStorageHelper.decodeAvatarBitmap(path)?.asImageBitmap()
    }

    if (customBitmap != null) {
        Image(
            bitmap = customBitmap,
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier
                .size(size)
                .clip(CircleShape)
        )
    } else {
        Image(
            painter = painterResource(
                if (role == UserRole.DOCTOR) R.drawable.img_doctor_avatar_1797787388782
                else R.drawable.img_reception_avatar_1797787389545
            ),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier
                .size(size)
                .clip(CircleShape)
        )
    }
}

@Composable
fun AvatarSourcePickerDialog(
    hasCustomAvatar: Boolean,
    onDismiss: () -> Unit,
    onPickGallery: () -> Unit,
    onPickCamera: () -> Unit,
    onResetDefault: () -> Unit
) {
    val s = LocalStrings.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = {
            Text(
                text = s.chooseAvatarSource,
                style = MaterialTheme.typography.titleMedium,
                color = DentFlowNavy,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                AvatarOptionRow(
                    icon = Icons.Outlined.PhotoLibrary,
                    label = s.pickFromGallery,
                    tint = DentFlowBlue,
                    containerTint = KpiBlueTint,
                    testTag = "avatar_pick_gallery_button",
                    onClick = {
                        onDismiss()
                        onPickGallery()
                    }
                )
                AvatarOptionRow(
                    icon = Icons.Outlined.PhotoCamera,
                    label = s.takeFromCamera,
                    tint = DentFlowAqua,
                    containerTint = KpiAquaTint,
                    testTag = "avatar_pick_camera_button",
                    onClick = {
                        onDismiss()
                        onPickCamera()
                    }
                )
                if (hasCustomAvatar) {
                    AvatarOptionRow(
                        icon = Icons.Outlined.RestartAlt,
                        label = s.resetDefaultAvatar,
                        tint = AlertRed,
                        containerTint = AlertRedContainer.copy(alpha = 0.65f),
                        testTag = "avatar_reset_default_button",
                        onClick = {
                            onDismiss()
                            onResetDefault()
                        }
                    )
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("avatar_picker_cancel")) {
                Text(s.cancel)
            }
        }
    )
}

@Composable
private fun AvatarOptionRow(
    icon: ImageVector,
    label: String,
    tint: Color,
    containerTint: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = Color.White,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(containerTint),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = tint,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = DentFlowNavy,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
