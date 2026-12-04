package com.harimu.app.feature.studios

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.harimu.app.R
import com.harimu.app.core.converter.UnitConverter
import com.harimu.app.core.design.HariMuThemeTokens
import com.harimu.app.core.design.utilities.UtilityScreenScaffold
import com.harimu.app.core.design.utilities.UtilitySectionCard

/**
 * Layar Konverter Satuan (CNV-29): 7 kategori, murni matematika, tanpa
 * jaringan. Rumus dan faktor konversi ditampilkan di bawah hasil
 * (transparansi rumus, pola skill pendukung medical-unit-converter).
 * Satuan Indonesia: ons, kuintal, are, hektar.
 */
@Composable
fun UnitConverterScreen(isEnglish: Boolean, onBack: () -> Unit) {
    var category by remember { mutableStateOf(UnitConverter.Category.LENGTH) }
    var inputText by remember { mutableStateOf("1") }
    var fromId by remember { mutableStateOf(defaultPair(category).first) }
    var toId by remember { mutableStateOf(defaultPair(category).second) }
    val spacing = HariMuThemeTokens.spacing

    val parsed = remember(inputText) {
        inputText.trim().replace(',', '.').toDoubleOrNull()
    }
    val conversion = remember(category, fromId, toId, parsed) {
        if (parsed == null) {
            null
        } else {
            runCatching {
                UnitConverter.convertWithFormula(category, fromId, toId, parsed)
            }.getOrNull()
        }
    }

    UtilityScreenScaffold(
        title = stringResource(R.string.uc_title),
        onBack = onBack
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.md)
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    UnitConverter.Category.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = {
                                category = cat
                                val pair = defaultPair(cat)
                                fromId = pair.first
                                toId = pair.second
                            },
                            label = { Text(categoryLabel(cat, isEnglish)) },
                            modifier = Modifier.testTag("uc_category_${cat.name.lowercase()}")
                        )
                    }
                }
            }
            item {
                UtilitySectionCard {
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        label = { Text(stringResource(R.string.uc_input_label)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("uc_input_field")
                    )
                    Spacer(Modifier.height(spacing.xs))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        UnitDropdown(
                            label = stringResource(R.string.uc_from_label),
                            category = category,
                            selectedId = fromId,
                            testTag = "uc_from_menu",
                            onSelect = { fromId = it },
                            modifier = Modifier.weight(1f)
                        )
                        val swapDescription = stringResource(R.string.uc_swap_description)
                        IconButton(
                            onClick = {
                                val tmp = fromId
                                fromId = toId
                                toId = tmp
                            },
                            modifier = Modifier
                                .testTag("uc_swap_button")
                                .semantics { contentDescription = swapDescription }
                        ) {
                            Icon(Icons.Filled.SwapHoriz, contentDescription = null)
                        }
                        UnitDropdown(
                            label = stringResource(R.string.uc_to_label),
                            category = category,
                            selectedId = toId,
                            testTag = "uc_to_menu",
                            onSelect = { toId = it },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
            item {
                UtilitySectionCard(highlighted = true) {
                    Text(
                        text = stringResource(R.string.uc_result_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    when {
                        inputText.isBlank() -> Text(
                            text = stringResource(R.string.uc_input_label),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        parsed == null -> Text(
                            text = stringResource(R.string.uc_invalid_number),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                        conversion == null -> Text(
                            text = stringResource(R.string.uc_invalid_number),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                        else -> {
                            Text(
                                text = "${UnitConverter.formatNumber(conversion.value)} " +
                                    UnitConverter.symbolOf(category, toId),
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.testTag("uc_result_text")
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = conversion.formula,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.testTag("uc_formula_text")
                            )
                            Text(
                                text = conversion.factorText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.testTag("uc_factor_text")
                            )
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(spacing.md)) }
        }
    }
}

/** Pasangan default tiap kategori (dipakai saat layar dibuka & ganti kategori). */
private fun defaultPair(category: UnitConverter.Category): Pair<String, String> = when (category) {
    UnitConverter.Category.LENGTH -> "km" to "m"
    UnitConverter.Category.WEIGHT -> "kg" to "ons"
    UnitConverter.Category.TEMPERATURE -> "celsius" to "fahrenheit"
    UnitConverter.Category.VOLUME -> "liter" to "ml"
    UnitConverter.Category.DATA -> "mb" to "kb"
    UnitConverter.Category.SPEED -> "kmph" to "mps"
    UnitConverter.Category.AREA -> "hektar" to "m2"
}

@Composable
private fun categoryLabel(category: UnitConverter.Category, isEnglish: Boolean): String {
    val res = when (category) {
        UnitConverter.Category.LENGTH -> R.string.uc_category_length
        UnitConverter.Category.WEIGHT -> R.string.uc_category_weight
        UnitConverter.Category.TEMPERATURE -> R.string.uc_category_temperature
        UnitConverter.Category.VOLUME -> R.string.uc_category_volume
        UnitConverter.Category.DATA -> R.string.uc_category_data
        UnitConverter.Category.SPEED -> R.string.uc_category_speed
        UnitConverter.Category.AREA -> R.string.uc_category_area
    }
    return stringResource(res)
}

@Composable
private fun UnitDropdown(
    label: String,
    category: UnitConverter.Category,
    selectedId: String,
    testTag: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedButton(
                onClick = { expanded = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(testTag)
            ) {
                Text(UnitConverter.symbolOf(category, selectedId))
                Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            UnitConverter.unitIds(category).forEach { id ->
                DropdownMenuItem(
                    text = { Text(UnitConverter.symbolOf(category, id)) },
                    onClick = {
                        onSelect(id)
                        expanded = false
                    },
                    modifier = Modifier.testTag("uc_unit_$id")
                )
            }
        }
    }
}
