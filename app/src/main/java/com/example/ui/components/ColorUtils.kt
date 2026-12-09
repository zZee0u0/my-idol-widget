package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Colorize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import android.graphics.Color as AndroidColor

fun parseHexColor(hex: String, fallback: Color = Color(0xFFE85D75)): Color {
    val cleaned = hex.trim().let { if (it.startsWith("#")) it else "#$it" }
    return try {
        Color(AndroidColor.parseColor(cleaned))
    } catch (_: IllegalArgumentException) {
        fallback
    }
}

fun Color.toHexString(includeAlpha: Boolean = false): String {
    val argb = toArgb()
    return if (includeAlpha) {
        String.format("#%08X", argb)
    } else {
        String.format("#%06X", argb and 0xFFFFFF)
    }
}

val QuickStudioSwatches = listOf(
    "#FFFFFF", "#FAF7F2", "#1F172C", "#E85D75",
    "#E69F3E", "#3A9D8F", "#7B61FF", "#4D9DE0",
    "#FF9EBB", "#A8E6CF", "#FFD3B6", "#D4C4FB"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColorSwatchPickerRow(
    label: String,
    selectedHex: String,
    onColorSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showHexDialog by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = selectedHex.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QuickStudioSwatches.forEach { hex ->
                val isSelected = hex.equals(selectedHex, ignoreCase = true)
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(parseHexColor(hex))
                        .border(
                            width = if (isSelected) 3.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                            shape = CircleShape
                        )
                        .clickable { onColorSelected(hex) }
                )
            }
            Box(
                modifier = Modifier
                    .height(34.dp)
                    .clip(RoundedCornerShape(17.dp))
                    .background(MaterialTheme.colorScheme.secondaryContainer)
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(17.dp))
                    .clickable { showHexDialog = true }
                    .padding(horizontal = 12.dp)
                    .testTag("custom_hex_picker_button"),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Colorize,
                        contentDescription = "Custom HEX color",
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "HEX",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        }
    }

    if (showHexDialog) {
        HexColorPickerDialog(
            initialHex = selectedHex,
            onDismiss = { showHexDialog = false },
            onConfirm = { newHex ->
                onColorSelected(newHex)
                showHexDialog = false
            }
        )
    }
}

@Composable
fun HexColorPickerDialog(
    initialHex: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val initialColor = remember(initialHex) { parseHexColor(initialHex) }
    var red by remember { mutableFloatStateOf(initialColor.red) }
    var green by remember { mutableFloatStateOf(initialColor.green) }
    var blue by remember { mutableFloatStateOf(initialColor.blue) }
    var hexInput by remember { mutableStateOf(initialColor.toHexString()) }

    val currentColor = Color(red, green, blue, 1f)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Custom HEX Color") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(currentColor)
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                )
                OutlinedTextField(
                    value = hexInput,
                    onValueChange = { input ->
                        hexInput = input
                        val cleaned = input.trim().let { if (it.startsWith("#")) it else "#$it" }
                        if (cleaned.length == 7 || cleaned.length == 9) {
                            runCatching { Color(AndroidColor.parseColor(cleaned)) }.getOrNull()?.let { parsed ->
                                red = parsed.red
                                green = parsed.green
                                blue = parsed.blue
                            }
                        }
                    },
                    label = { Text("HEX Code (#RRGGBB)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("hex_color_input")
                )
                Text("Red ${(red * 255).toInt()}", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = red,
                    onValueChange = {
                        red = it
                        hexInput = Color(red, green, blue).toHexString()
                    }
                )
                Text("Green ${(green * 255).toInt()}", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = green,
                    onValueChange = {
                        green = it
                        hexInput = Color(red, green, blue).toHexString()
                    }
                )
                Text("Blue ${(blue * 255).toInt()}", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = blue,
                    onValueChange = {
                        blue = it
                        hexInput = Color(red, green, blue).toHexString()
                    }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(currentColor.toHexString()) },
                modifier = Modifier.testTag("confirm_hex_button")
            ) {
                Text("Apply")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
