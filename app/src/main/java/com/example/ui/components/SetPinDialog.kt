package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.local.PinConfigState
import com.example.data.model.UserRole
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalStrings

@Composable
fun SetPinDialog(
    initialRole: UserRole,
    pinConfig: PinConfigState,
    onDismiss: () -> Unit,
    onSave: (UserRole, String) -> Unit,
    onClear: (UserRole) -> Unit
) {
    val s = LocalStrings.current
    val isAr = LocalAppLanguage.current == AppLanguage.AR
    var role by remember { mutableStateOf(initialRole) }
    var pin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val isCurrentlySet = if (role == UserRole.DOCTOR) pinConfig.isDoctorPinSet else pinConfig.isReceptionPinSet

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(s.setPinTitle, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(s.setPinSelectAccount, style = MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    UserRole.entries.forEach { r ->
                        FilterChip(
                            selected = role == r,
                            onClick = { role = r; error = null },
                            label = { Text(r.label(isAr)) }
                        )
                    }
                }
                OutlinedTextField(
                    value = pin,
                    onValueChange = { if (it.length <= 4) pin = it.filter(Char::isDigit); error = null },
                    label = { Text(s.newPinLabel) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth().testTag("new_pin_input")
                )
                OutlinedTextField(
                    value = confirmPin,
                    onValueChange = { if (it.length <= 4) confirmPin = it.filter(Char::isDigit); error = null },
                    label = { Text(s.confirmPinLabel) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth().testTag("confirm_pin_input")
                )
                error?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        pin.length != 4 -> error = s.pinLengthError
                        pin != confirmPin -> error = s.pinMismatchError
                        else -> onSave(role, pin)
                    }
                },
                modifier = Modifier.testTag("save_pin_button")
            ) {
                Text(s.savePin)
            }
        },
        dismissButton = {
            Row {
                if (isCurrentlySet) {
                    TextButton(onClick = { onClear(role) }) {
                        Text(s.disableLock, color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(s.close)
                }
            }
        },
        shape = RoundedCornerShape(22.dp)
    )
}
