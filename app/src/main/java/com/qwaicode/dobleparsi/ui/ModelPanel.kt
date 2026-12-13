/*
 * Doble Parsi V1.3.0 - live AI dubbing for Android
 * Built with care by QW-AI-Code
 *
 * Copyright (c) 2026 QW-AI-Code - https://github.com/QW-AI-Code
 * SPDX-FileCopyrightText: 2026 QW-AI-Code (github.com/QW-AI-Code)
 */
package com.qwaicode.dobleparsi.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.qwaicode.dobleparsi.R
import com.qwaicode.dobleparsi.core.LiveModels
import com.qwaicode.dobleparsi.core.ModelCatalog
import com.qwaicode.dobleparsi.core.Settings
import com.qwaicode.dobleparsi.net.ModelDiscovery

/**
 * Live model picker (new in 1.3.0).
 *
 * - built-in models (gemini-3.5-live-translate-preview, gemini-4-live) are always there;
 * - Live models Google announces for the key are added on their own and marked "New";
 * - any model ID can be typed in and is kept in the list.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModelPicker(
    settings: Settings,
    running: Boolean,
    catalog: ModelCatalog,
    onSettingsChange: ((Settings) -> Settings) -> Unit,
    onRefresh: () -> Unit,
    onSeen: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    var customOpen by remember { mutableStateOf(false) }
    var customText by remember { mutableStateOf("") }
    var customError by remember { mutableStateOf(false) }

    val selected = LiveModels.resolve(settings.translateModel)
    val options = remember(catalog.discovered, settings.customModels, selected) {
        LiveModels.merge(catalog.discovered, settings.customModels, selected)
    }
    val close = {
        expanded = false
        onSeen()
    }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { if (!running) expanded = it }
    ) {
        OutlinedTextField(
            value = selected,
            onValueChange = {},
            readOnly = true,
            enabled = !running,
            singleLine = true,
            label = { Text(str(R.string.model)) },
            supportingText = { Text(modelKind(selected)) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            shape = RoundedCornerShape(14.dp),
            colors = fieldColors(),
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { close() },
            modifier = Modifier.background(DP.CardHigh)
        ) {
            options.forEach { id ->
                val isSelected = id == selected
                val isNew = catalog.fresh.contains(id)
                DropdownMenuItem(
                    text = {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = id,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isSelected) DP.Accent else DP.Text
                                )
                                if (isNew) {
                                    Spacer(Modifier.width(6.dp))
                                    NewBadge()
                                }
                            }
                            Text(
                                text = modelKind(id),
                                style = MaterialTheme.typography.labelSmall,
                                color = DP.TextMuted
                            )
                        }
                    },
                    colors = MenuDefaults.itemColors(
                        textColor = DP.Text,
                        leadingIconColor = DP.Brand,
                        trailingIconColor = DP.Brand,
                        disabledTextColor = DP.TextMuted
                    ),
                    onClick = {
                        onSettingsChange { it.copy(translateModel = id) }
                        close()
                    }
                )
            }
            DropdownMenuItem(
                text = {
                    Text(
                        text = str(R.string.model_custom),
                        style = MaterialTheme.typography.bodyMedium,
                        color = DP.Brand,
                        fontWeight = FontWeight.Bold
                    )
                },
                colors = MenuDefaults.itemColors(textColor = DP.Brand),
                onClick = {
                    close()
                    customOpen = true
                }
            )
        }
    }

    AnimatedVisibility(visible = customOpen && !running) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = customText,
                onValueChange = { value ->
                    customText = value
                    customError = false
                },
                singleLine = true,
                isError = customError,
                label = { Text(str(R.string.model_custom_label)) },
                placeholder = { Text(LiveModels.GEMINI_4_LIVE) },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Ascii,
                    imeAction = ImeAction.Done
                ),
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            if (customError) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = str(R.string.model_custom_invalid),
                    style = MaterialTheme.typography.labelSmall,
                    color = DP.DangerSoft
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = {
                        val id = LiveModels.normalize(customText)
                        if (id == null) {
                            customError = true
                        } else {
                            onSettingsChange { current ->
                                current.copy(
                                    translateModel = id,
                                    customModels = (current.customModels + id).distinct()
                                )
                            }
                            customText = ""
                            customOpen = false
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(str(R.string.model_custom_add), color = DP.Text)
                }
                Spacer(Modifier.width(8.dp))
                OutlinedButton(
                    onClick = {
                        customOpen = false
                        customError = false
                    },
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(str(R.string.model_custom_cancel), color = DP.TextSecondary)
                }
            }
        }
    }

    // A model the user typed in can be taken out of the list again.
    if (!running && settings.customModels.contains(selected) && !LiveModels.BUILT_IN.contains(selected)) {
        Spacer(Modifier.height(6.dp))
        Text(
            text = str(R.string.model_custom_remove),
            style = MaterialTheme.typography.labelMedium,
            color = DP.Brand,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable {
                    onSettingsChange { current ->
                        current.copy(
                            customModels = current.customModels.filter { it != selected },
                            translateModel = LiveModels.TRANSLATE_DEFAULT
                        )
                    }
                }
                .padding(vertical = 4.dp)
        )
    }

    Spacer(Modifier.height(10.dp))
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(
            text = modelStatus(settings, catalog),
            style = MaterialTheme.typography.labelSmall,
            color = if (catalog.fresh.isNotEmpty()) DP.Accent else DP.TextMuted,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(8.dp))
        OutlinedButton(
            onClick = onRefresh,
            enabled = !catalog.checking && settings.apiKey.isNotBlank(),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text(
                text = str(if (catalog.checking) R.string.model_checking_short else R.string.model_refresh),
                color = DP.Text
            )
        }
    }
    SwitchRow(
        title = str(R.string.model_auto_update),
        hint = str(R.string.model_auto_update_hint),
        checked = settings.autoModelUpdate
    ) { value -> onSettingsChange { it.copy(autoModelUpdate = value) } }
}

@Composable
private fun modelKind(id: String): String =
    if (LiveModels.isTranslate(id)) str(R.string.model_kind_translate) else str(R.string.model_kind_interpret)

@Composable
private fun modelStatus(settings: Settings, catalog: ModelCatalog): String {
    val strings = LocalStrings.current
    return when {
        settings.apiKey.isBlank() -> strings[R.string.model_need_key]
        catalog.checking -> strings[R.string.model_checking]
        catalog.fresh.isNotEmpty() -> strings.format(R.string.model_new_found, catalog.fresh.joinToString(", "))
        catalog.lastKind != null && catalog.lastKind != ModelDiscovery.Kind.OK -> strings[R.string.model_check_failed]
        catalog.discovered.isNotEmpty() -> strings.format(R.string.model_checked, catalog.discovered.size)
        else -> strings[R.string.model_builtin]
    }
}

@Composable
private fun NewBadge() {
    Text(
        text = str(R.string.model_new),
        style = MaterialTheme.typography.labelSmall,
        color = DP.Bg,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(DP.Accent)
            .padding(horizontal = 6.dp, vertical = 1.dp)
    )
}
