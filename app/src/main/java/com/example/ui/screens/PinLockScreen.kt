package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.PinConfigState
import com.example.data.model.UserRole
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalStrings
import com.example.ui.components.DentFlowWaveBackdrop
import com.example.ui.components.DentFlowWordmark
import com.example.ui.components.ProfileAvatarImage
import com.example.ui.theme.AlertRed
import com.example.ui.theme.DentFlowAqua
import com.example.ui.theme.DentFlowBlue
import com.example.ui.theme.DentFlowNavy
import com.example.ui.theme.KpiBlueTint
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun PinLockScreen(
    clinicName: String,
    clinicId: String = "default",
    avatarVersion: Int = 0,
    pinConfig: PinConfigState,
    initialRole: UserRole,
    onVerifyPin: (UserRole, String) -> Boolean,
    onUnlocked: (UserRole) -> Unit,
    onSignOut: () -> Unit
) {
    val s = LocalStrings.current
    val isAr = LocalAppLanguage.current == AppLanguage.AR
    val availableRoles = remember(pinConfig) {
        buildList {
            if (pinConfig.isDoctorPinSet) add(UserRole.DOCTOR)
            if (pinConfig.isReceptionPinSet) add(UserRole.RECEPTIONIST)
        }.ifEmpty { listOf(UserRole.DOCTOR) }
    }

    var selectedRole by remember(availableRoles) {
        mutableStateOf(if (initialRole in availableRoles) initialRole else availableRoles.first())
    }
    var enteredPin by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var failedAttempts by remember { mutableIntStateOf(0) }
    var cooldownSeconds by remember { mutableIntStateOf(0) }
    var showSwitchAccountConfirm by remember { mutableStateOf(false) }
    val shakeOffset = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(cooldownSeconds) {
        if (cooldownSeconds > 0) {
            delay(1000L)
            cooldownSeconds--
        }
    }

    fun handleDigit(digit: String) {
        if (cooldownSeconds > 0 || enteredPin.length >= 4) return
        errorMessage = null
        val updated = enteredPin + digit
        enteredPin = updated
        if (updated.length == 4) {
            if (onVerifyPin(selectedRole, updated)) {
                failedAttempts = 0
                enteredPin = ""
                onUnlocked(selectedRole)
            } else {
                failedAttempts++
                if (failedAttempts >= 5) {
                    cooldownSeconds = 15
                    failedAttempts = 0
                    errorMessage = s.pinTooManyAttempts
                } else {
                    errorMessage = s.pinWrongCode
                }
                scope.launch {
                    repeat(3) {
                        shakeOffset.animateTo(18f, tween(45))
                        shakeOffset.animateTo(-18f, tween(45))
                    }
                    shakeOffset.animateTo(0f, tween(45))
                    enteredPin = ""
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        DentFlowWaveBackdrop(waveHeightFraction = 0.14f)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .widthIn(max = 420.dp)
                .align(Alignment.Center)
                .padding(horizontal = 24.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_launcher_art_clean),
                        contentDescription = s.authLogoDesc,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(13.dp))
                    )
                    DentFlowWordmark(style = MaterialTheme.typography.headlineSmall)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = clinicName,
                    style = MaterialTheme.typography.titleMedium,
                    color = DentFlowNavy,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = s.pinSelectRolePrompt,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(18.dp))

                // Role Selector Cards with DentFlow tint
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    availableRoles.forEach { role ->
                        val isSelected = selectedRole == role
                        val borderColor by animateColorAsState(
                            if (isSelected) DentFlowBlue else MaterialTheme.colorScheme.outlineVariant,
                            label = "roleBorder"
                        )
                        val bgColor by animateColorAsState(
                            if (isSelected) KpiBlueTint else Color.White,
                            label = "roleBg"
                        )
                        Surface(
                            onClick = {
                                selectedRole = role
                                enteredPin = ""
                                errorMessage = null
                            },
                            color = bgColor,
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(if (isSelected) 2.dp else 1.dp, borderColor),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pin_role_${role.key}")
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ProfileAvatarImage(
                                    role = role,
                                    clinicId = clinicId,
                                    avatarVersion = avatarVersion,
                                    contentDescription = role.label(isAr),
                                    size = 48.dp
                                )
                                Text(
                                    text = role.label(isAr),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) DentFlowBlue else DentFlowNavy
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                // 4-Digit PIN Dots
                Row(
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
                ) {
                    repeat(4) { index ->
                        val filled = index < enteredPin.length
                        val dotColor by animateColorAsState(
                            when {
                                errorMessage != null && enteredPin.isNotEmpty() -> AlertRed
                                filled -> if (index % 2 == 0) DentFlowBlue else DentFlowAqua
                                else -> MaterialTheme.colorScheme.outline
                            },
                            label = "pinDot"
                        )
                        Box(
                            modifier = Modifier
                                .size(if (filled) 18.dp else 16.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Box(modifier = Modifier.height(24.dp), contentAlignment = Alignment.Center) {
                    when {
                        cooldownSeconds > 0 -> Text(
                            text = s.pinCooldownMessage(cooldownSeconds),
                            style = MaterialTheme.typography.bodySmall,
                            color = AlertRed,
                            fontWeight = FontWeight.Bold
                        )
                        errorMessage != null -> Text(
                            text = errorMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = AlertRed,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // Keypad (strictly LTR)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val rows = listOf(
                        listOf("1", "2", "3"),
                        listOf("4", "5", "6"),
                        listOf("7", "8", "9")
                    )
                    rows.forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                            row.forEach { digit ->
                                PinDigitKey(
                                    label = digit,
                                    enabled = cooldownSeconds == 0,
                                    onClick = { handleDigit(digit) }
                                )
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(22.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(70.dp)
                                .clip(CircleShape)
                                .clickable(enabled = enteredPin.isNotEmpty() && cooldownSeconds == 0) {
                                    enteredPin = ""
                                    errorMessage = null
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (enteredPin.isNotEmpty()) {
                                Text(s.clearLabel, style = MaterialTheme.typography.labelLarge, color = DentFlowNavy)
                            }
                        }
                        PinDigitKey(
                            label = "0",
                            enabled = cooldownSeconds == 0,
                            onClick = { handleDigit("0") }
                        )
                        Box(
                            modifier = Modifier
                                .size(70.dp)
                                .clip(CircleShape)
                                .clickable(enabled = enteredPin.isNotEmpty() && cooldownSeconds == 0) {
                                    enteredPin = enteredPin.dropLast(1)
                                    errorMessage = null
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                contentDescription = s.backspaceDigit,
                                tint = DentFlowNavy
                            )
                        }
                    }
                }
            }

            TextButton(
                onClick = { showSwitchAccountConfirm = true },
                modifier = Modifier.testTag("pin_sign_out_button")
            ) {
                Text(s.switchClinicGoogleAccount, color = Color.White, fontWeight = FontWeight.SemiBold)
            }
        }
    }

    if (showSwitchAccountConfirm) {
        AlertDialog(
            onDismissRequest = { showSwitchAccountConfirm = false },
            containerColor = Color.White,
            title = { Text(s.confirmSignOutTitle, fontWeight = FontWeight.Bold, color = DentFlowNavy) },
            text = {
                Text(
                    s.confirmSwitchAccountBody,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSwitchAccountConfirm = false
                        onSignOut()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("confirm_pin_sign_out_button")
                ) {
                    Text(s.signOut)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showSwitchAccountConfirm = false },
                    modifier = Modifier.testTag("cancel_pin_sign_out_button")
                ) {
                    Text(s.cancel)
                }
            }
        )
    }
}

@Composable
private fun PinDigitKey(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        color = Color.White.copy(alpha = 0.96f),
        shape = CircleShape,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .size(70.dp)
            .testTag("pin_key_$label")
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = DentFlowNavy
            )
        }
    }
}
