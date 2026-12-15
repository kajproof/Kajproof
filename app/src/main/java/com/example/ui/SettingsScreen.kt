package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppLanguage
import com.example.data.AppSettings
import com.example.data.WhatsAppPreference
import com.example.ui.theme.EmeraldPrimary

@Composable
fun SettingsScreen(
    settings: AppSettings,
    onSaveSettings: (AppSettings) -> Unit,
    onValidationError: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val language = settings.language

    var bossName by remember(settings.bossName) { mutableStateOf(settings.bossName) }
    var bossPhone by remember(settings.bossPhone) {
        mutableStateOf(settings.bossPhone.ifBlank { "+880" })
    }
    var managerPin by remember(settings.managerPin) { mutableStateOf(settings.managerPin) }
    var workerName by remember(settings.workerName) { mutableStateOf(settings.workerName) }
    var workerId by remember(settings.workerId) { mutableStateOf(settings.workerId) }
    var waPref by remember(settings.whatsAppPreference) { mutableStateOf(settings.whatsAppPreference) }

    var bossSectionUnlocked by remember(settings.hasManagerPin) {
        mutableStateOf(!settings.hasManagerPin)
    }
    var showPinDialog by remember { mutableStateOf(false) }
    var pinAttempt by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf(false) }

    LaunchedEffect(settings.hasManagerPin) {
        if (!settings.hasManagerPin) {
            bossSectionUnlocked = true
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = biString(language, R.string.settings_title_bn, R.string.settings_title_en),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground
        )

        // Boss / Manager WhatsApp Setup Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = biString(
                            language,
                            R.string.section_boss_config_bn,
                            R.string.section_boss_config_en
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (settings.hasManagerPin && !bossSectionUnlocked) {
                        TextButton(
                            onClick = {
                                pinAttempt = ""
                                pinError = false
                                showPinDialog = true
                            },
                            modifier = Modifier.testTag("unlock_boss_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.LockOpen,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(biString(language, R.string.btn_unlock_bn, R.string.btn_unlock_en))
                        }
                    }
                }

                if (settings.hasManagerPin && !bossSectionUnlocked) {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer
                        ),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = biString(
                                    language,
                                    R.string.pin_locked_banner_bn,
                                    R.string.pin_locked_banner_en
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = bossName,
                    onValueChange = { bossName = it },
                    enabled = bossSectionUnlocked,
                    label = {
                        Text(biString(language, R.string.label_boss_name_bn, R.string.label_boss_name_en))
                    },
                    placeholder = {
                        Text(
                            biString(
                                language,
                                R.string.placeholder_boss_name_bn,
                                R.string.placeholder_boss_name_en
                            )
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Business,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next
                    ),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("boss_name_input")
                )

                OutlinedTextField(
                    value = bossPhone,
                    onValueChange = { input ->
                        bossPhone = input.filter { it.isDigit() || it == '+' || it == ' ' || it == '-' }
                    },
                    enabled = bossSectionUnlocked,
                    label = {
                        Text(biString(language, R.string.label_boss_phone_bn, R.string.label_boss_phone_en))
                    },
                    placeholder = {
                        Text(stringResourcePlaceholder(R.string.placeholder_boss_phone_bn))
                    },
                    supportingText = {
                        Text(biString(language, R.string.phone_helper_bn, R.string.phone_helper_en))
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Phone,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Phone,
                        imeAction = ImeAction.Next
                    ),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("boss_phone_input")
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = biString(
                            language,
                            R.string.label_wa_app_choice_bn,
                            R.string.label_wa_app_choice_en
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val options = listOf(
                            WhatsAppPreference.AUTO to biString(language, R.string.wa_pref_auto_bn, R.string.wa_pref_auto_en),
                            WhatsAppPreference.PERSONAL to biString(language, R.string.wa_pref_personal_bn, R.string.wa_pref_personal_en),
                            WhatsAppPreference.BUSINESS to biString(language, R.string.wa_pref_business_bn, R.string.wa_pref_business_en)
                        )
                        options.forEach { (pref, label) ->
                            FilterChip(
                                selected = waPref == pref,
                                enabled = bossSectionUnlocked,
                                onClick = { waPref = pref },
                                label = { Text(label) },
                                modifier = Modifier.testTag("wa_pref_${pref.name.lowercase()}")
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = managerPin,
                    onValueChange = { input ->
                        managerPin = input.filter { it.isDigit() }.take(4)
                    },
                    enabled = bossSectionUnlocked,
                    label = {
                        Text(biString(language, R.string.label_manager_pin_bn, R.string.label_manager_pin_en))
                    },
                    supportingText = {
                        Text(biString(language, R.string.pin_helper_bn, R.string.pin_helper_en))
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.NumberPassword,
                        imeAction = ImeAction.Next
                    ),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("manager_pin_input")
                )
            }
        }

        // Default Worker Profile Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = biString(
                        language,
                        R.string.section_worker_profile_bn,
                        R.string.section_worker_profile_en
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                OutlinedTextField(
                    value = workerName,
                    onValueChange = { workerName = it },
                    label = {
                        Text(biString(language, R.string.label_worker_name_bn, R.string.label_worker_name_en))
                    },
                    placeholder = {
                        Text(
                            biString(
                                language,
                                R.string.placeholder_worker_name_bn,
                                R.string.placeholder_worker_name_en
                            )
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next
                    ),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("default_worker_name_input")
                )

                OutlinedTextField(
                    value = workerId,
                    onValueChange = { workerId = it },
                    label = {
                        Text(biString(language, R.string.label_worker_id_bn, R.string.label_worker_id_en))
                    },
                    placeholder = {
                        Text(
                            biString(
                                language,
                                R.string.placeholder_worker_id_bn,
                                R.string.placeholder_worker_id_en
                            )
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Badge,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Done
                    ),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("default_worker_id_input")
                )
            }
        }

        Button(
            onClick = {
                val effectivePhone = if (bossSectionUnlocked) bossPhone.trim() else settings.bossPhone
                val digitsCount = effectivePhone.filter { it.isDigit() }.length
                if (digitsCount < 10) {
                    onValidationError(
                        context.getString(
                            if (language == AppLanguage.BANGLA) R.string.err_invalid_phone_bn
                            else R.string.err_invalid_phone_en
                        )
                    )
                    return@Button
                }
                val updated = settings.copy(
                    bossName = if (bossSectionUnlocked) bossName.trim() else settings.bossName,
                    bossPhone = effectivePhone,
                    managerPin = if (bossSectionUnlocked) managerPin.trim() else settings.managerPin,
                    whatsAppPreference = if (bossSectionUnlocked) waPref else settings.whatsAppPreference,
                    workerName = workerName.trim(),
                    workerId = workerId.trim()
                )
                onSaveSettings(updated)
                if (updated.hasManagerPin) {
                    bossSectionUnlocked = false
                }
            },
            shape = MaterialTheme.shapes.medium,
            colors = ButtonDefaults.buttonColors(
                containerColor = EmeraldPrimary,
                contentColor = Color.White
            ),
            contentPadding = PaddingValues(vertical = 14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 54.dp)
                .testTag("save_settings_button")
        ) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = biString(language, R.string.btn_save_settings_bn, R.string.btn_save_settings_en),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(Modifier.height(16.dp))
    }

    if (showPinDialog) {
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            title = {
                Text(biString(language, R.string.dialog_unlock_title_bn, R.string.dialog_unlock_title_en))
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = pinAttempt,
                        onValueChange = {
                            pinAttempt = it.filter { ch -> ch.isDigit() }.take(4)
                            pinError = false
                        },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        isError = pinError,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("unlock_pin_input")
                    )
                    if (pinError) {
                        Text(
                            text = biString(language, R.string.err_wrong_pin_bn, R.string.err_wrong_pin_en),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (pinAttempt == settings.managerPin) {
                            bossSectionUnlocked = true
                            showPinDialog = false
                        } else {
                            pinError = true
                        }
                    },
                    modifier = Modifier.testTag("confirm_unlock_button")
                ) {
                    Text(biString(language, R.string.btn_unlock_bn, R.string.btn_unlock_en))
                }
            },
            dismissButton = {
                TextButton(onClick = { showPinDialog = false }) {
                    Text(biString(language, R.string.action_close_bn, R.string.action_close_en))
                }
            }
        )
    }
}

@Composable
private fun stringResourcePlaceholder(resId: Int): String =
    androidx.compose.ui.res.stringResource(id = resId)
