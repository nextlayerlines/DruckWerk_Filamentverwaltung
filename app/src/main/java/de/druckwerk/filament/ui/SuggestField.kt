package de.druckwerk.filament.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.input.KeyboardType

/**
 * Textfeld mit Vorschlagsliste aus dem Bestand. Der Wert kann frei eingegeben
 * oder aus den Vorschlägen gewählt werden. Mit [clearOnFocus] wird der alte
 * Inhalt beim Antippen geleert, damit direkt neu eingegeben werden kann.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SuggestField(
    value: String,
    onValueChange: (String) -> Unit,
    options: List<String>,
    label: String,
    modifier: Modifier = Modifier,
    helper: String? = null,
    required: Boolean = false,
    clearOnFocus: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
) {
    var expanded by remember { mutableStateOf(false) }
    var wasFocused by remember { mutableStateOf(false) }
    val matches = remember(value, options) {
        val query = value.trim()
        if (query.isEmpty()) {
            options
        } else {
            options.filter { it.contains(query, ignoreCase = true) }
        }
    }
    val showMenu = expanded && matches.isNotEmpty()

    ExposedDropdownMenuBox(
        expanded = showMenu,
        onExpandedChange = { if (matches.isNotEmpty()) expanded = it },
        modifier = modifier,
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = {
                onValueChange(it)
                expanded = true
            },
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { focus ->
                    if (focus.isFocused && !wasFocused) {
                        if (clearOnFocus) onValueChange("")
                        expanded = true
                    }
                    wasFocused = focus.isFocused
                }
                .menuAnchor(MenuAnchorType.PrimaryEditable),
            label = { Text(if (required) "$label *" else label) },
            singleLine = true,
            supportingText = helper?.let { { Text(it) } },
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            trailingIcon = {
                ExposedDropdownMenuDefaults.TrailingIcon(expanded = showMenu)
            },
        )
        ExposedDropdownMenu(
            expanded = showMenu,
            onDismissRequest = { expanded = false },
        ) {
            matches.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        onValueChange(option)
                        expanded = false
                    },
                )
            }
        }
    }
}
