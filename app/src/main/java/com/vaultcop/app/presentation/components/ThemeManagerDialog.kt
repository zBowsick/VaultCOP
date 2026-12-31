package com.vaultcop.app.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.vaultcop.app.domain.usecase.ThousandsSeparator
import com.vaultcop.app.presentation.theme.CustomTheme
import com.vaultcop.app.presentation.theme.LocalVaultColors
import com.vaultcop.app.presentation.theme.VaultThemeStyle
import com.vaultcop.app.presentation.theme.paletteFor

private val swatchColors = listOf(
    "#6EE7B7" to "Menta",
    "#38BDF8" to "Cian",
    "#34D399" to "Esmeralda",
    "#F59E0B" to "Ámbar",
    "#A78BFA" to "Violeta",
    "#FB7185" to "Rosa",
    "#3B82F6" to "Azul",
    "#E6C687" to "Oro",
    "#22C55E" to "Verde",
    "#EF4444" to "Rojo",
    "#EC4899" to "Fucsia",
    "#06B6D4" to "Turquesa",
    "#0E1318" to "Negro Banca",
    "#18202A" to "Glass Oscuro",
    "#1E293B" to "Azul Oscuro"
)

@Composable
fun ThemeManagerDialog(
    currentThemeName: String,
    customThemes: List<CustomTheme>,
    deletedDefaults: Set<VaultThemeStyle>,
    thousandsSeparator: ThousandsSeparator,
    onSelectDefaultTheme: (VaultThemeStyle) -> Unit,
    onSelectCustomTheme: (CustomTheme) -> Unit,
    onSaveCustomTheme: (CustomTheme) -> Unit,
    onDeleteCustomTheme: (String) -> Unit,
    onHideDefaultStyle: (VaultThemeStyle) -> Unit,
    onRestoreAllThemes: () -> Unit,
    onResetToDefaultClick: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalVaultColors.current
    var showRestoreConfirm by remember { mutableStateOf(false) }
    var editingCustom by remember { mutableStateOf<CustomTheme?>(null) }
    var showEditor by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp),
            shape = RoundedCornerShape(28.dp),
            color = colors.navBarBackground,
            border = BorderStroke(1.dp, colors.cardBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.Palette, contentDescription = null, tint = colors.primaryAccent)
                        Text(
                            text = "Gestor de Temas",
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.textPrimary
                        )
                    }
                    OutlinedButton(
                        onClick = { showRestoreConfirm = true },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("Restaurar todos")
                    }
                }

                Text(
                    text = "Crea y edita temas personalizados con rueda cromática y paleta completa. Elimina temas o restaura valores de fábrica.",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary
                )

                // Add custom theme button
                Button(
                    onClick = {
                        editingCustom = CustomTheme(
                            id = System.currentTimeMillis().toString(),
                            name = "Nuevo Tema",
                            subtitle = "Personalizado · Glass",
                            primaryHex = "#6EE7B7",
                            bgHex = "#0E1318",
                            cardBgHex = "#18202A",
                            incomeHex = "#22C55E",
                            expenseHex = "#F43F5E"
                        )
                        showEditor = true
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Crear tema personalizado")
                }

                Text("Temas por defecto", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)

                // Default themes list
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    VaultThemeStyle.entries.filter { it !in deletedDefaults }.forEach { style ->
                        val selected = currentThemeName == style.name
                        val preview = paletteFor(style)
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onSelectDefaultTheme(style) },
                            shape = RoundedCornerShape(16.dp),
                            color = colors.cardBackground,
                            border = BorderStroke(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) colors.primaryAccent else colors.cardBorder
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(Modifier.size(28.dp).clip(CircleShape).background(preview.backgroundBrush)) {
                                        Box(Modifier.size(12.dp).align(Alignment.Center).clip(CircleShape).background(preview.primaryAccent))
                                    }
                                    Column {
                                        Text(style.displayName, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                                        Text(style.subtitle, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    if (selected) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = "Activo", tint = colors.primaryAccent)
                                    }
                                    IconButton(onClick = { onHideDefaultStyle(style) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Eliminar tema", tint = colors.expenseColor, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                // Custom themes list
                if (customThemes.isNotEmpty()) {
                    Text("Temas personalizados", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        customThemes.forEach { ct ->
                            val selected = currentThemeName == "custom_${ct.id}"
                            val previewPalette = ct.toPalette()
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onSelectCustomTheme(ct) },
                                shape = RoundedCornerShape(16.dp),
                                color = colors.cardBackground,
                                border = BorderStroke(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) colors.primaryAccent else colors.cardBorder
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(Modifier.size(28.dp).clip(CircleShape).background(previewPalette.backgroundBrush)) {
                                            Box(Modifier.size(12.dp).align(Alignment.Center).clip(CircleShape).background(previewPalette.primaryAccent))
                                        }
                                        Column {
                                            Text(ct.name, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                                            Text(ct.subtitle, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                                        }
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        if (selected) {
                                            Icon(Icons.Rounded.CheckCircle, contentDescription = "Activo", tint = colors.primaryAccent)
                                        }
                                        IconButton(onClick = {
                                            editingCustom = ct
                                            showEditor = true
                                        }) {
                                            Icon(Icons.Rounded.Edit, contentDescription = "Editar", tint = colors.primaryAccent, modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = { onDeleteCustomTheme(ct.id) }) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "Eliminar", tint = colors.expenseColor, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Reset to default button
                Button(
                    onClick = onResetToDefaultClick,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.expenseColor),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Restablecer por defecto", color = Color.White)
                }

                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Cerrar")
                }
            }
        }
    }

    if (showRestoreConfirm) {
        Dialog(onDismissRequest = { showRestoreConfirm = false }) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = colors.navBarBackground,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("¿Restaurar todos los temas?", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Text("Se recuperarán todos los temas por defecto eliminados y se eliminarán los temas personalizados, volviendo al estado de fábrica.", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { showRestoreConfirm = false }, modifier = Modifier.weight(1f)) {
                            Text("Cancelar")
                        }
                        Button(
                            onClick = {
                                onRestoreAllThemes()
                                showRestoreConfirm = false
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Restaurar fábrica")
                        }
                    }
                }
            }
        }
    }

    // Custom Theme Editor with Color Wheel & Swatches
    if (showEditor && editingCustom != null) {
        val currentEdit = editingCustom!!
        var name by remember(currentEdit) { mutableStateOf(currentEdit.name) }
        var subtitle by remember(currentEdit) { mutableStateOf(currentEdit.subtitle) }
        var primaryHex by remember(currentEdit) { mutableStateOf(currentEdit.primaryHex) }
        var bgHex by remember(currentEdit) { mutableStateOf(currentEdit.bgHex) }
        var cardBgHex by remember(currentEdit) { mutableStateOf(currentEdit.cardBgHex) }
        var incomeHex by remember(currentEdit) { mutableStateOf(currentEdit.incomeHex) }
        var expenseHex by remember(currentEdit) { mutableStateOf(currentEdit.expenseHex) }

        Dialog(onDismissRequest = { showEditor = false }) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = colors.navBarBackground,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text("Editor de Tema Personalizado", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)

                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Nombre del tema") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = subtitle,
                        onValueChange = { subtitle = it },
                        label = { Text("Subtítulo / Estilo") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    ColorPickerField(label = "Color Primario (Acento / Botones)", hex = primaryHex, onColorSelected = { primaryHex = it })
                    ColorPickerField(label = "Color de Fondo", hex = bgHex, onColorSelected = { bgHex = it })
                    ColorPickerField(label = "Color de Tarjetas (Glass)", hex = cardBgHex, onColorSelected = { cardBgHex = it })
                    ColorPickerField(label = "Color Ingresos", hex = incomeHex, onColorSelected = { incomeHex = it })
                    ColorPickerField(label = "Color Gastos", hex = expenseHex, onColorSelected = { expenseHex = it })

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { showEditor = false }, modifier = Modifier.weight(1f)) {
                            Text("Cancelar")
                        }
                        Button(
                            onClick = {
                                if (name.isNotBlank()) {
                                    val saved = currentEdit.copy(
                                        name = name.trim(),
                                        subtitle = subtitle.trim(),
                                        primaryHex = primaryHex,
                                        bgHex = bgHex,
                                        cardBgHex = cardBgHex,
                                        incomeHex = incomeHex,
                                        expenseHex = expenseHex
                                    )
                                    onSaveCustomTheme(saved)
                                    showEditor = false
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Guardar y Aplicar")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ColorPickerField(
    label: String,
    hex: String,
    onColorSelected: (String) -> Unit
) {
    var showPicker by remember { mutableStateOf(false) }
    val colors = LocalVaultColors.current
    val parsedColor = parseHexColor(hex)

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .clickable { showPicker = true },
                shape = CircleShape,
                color = parsedColor,
                border = BorderStroke(2.dp, Color.White)
            ) {}
            OutlinedButton(
                onClick = { showPicker = true },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.Palette, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Abrir rueda cromática ($hex)")
            }
        }
        SwatchColorGrid(selectedHex = hex, onSelect = onColorSelected)
    }

    if (showPicker) {
        ColorPickerDialog(
            initialColorHex = hex,
            title = label,
            onDismiss = { showPicker = false },
            onColorSelected = { newHex ->
                onColorSelected(newHex)
                showPicker = false
            }
        )
    }
}

@Composable
private fun ColorPickerDialog(
    initialColorHex: String,
    title: String,
    onDismiss: () -> Unit,
    onColorSelected: (String) -> Unit
) {
    val colors = LocalVaultColors.current
    var hue by remember { mutableStateOf(0f) }
    var saturation by remember { mutableStateOf(1f) }
    var value by remember { mutableStateOf(1f) }

    remember(initialColorHex) {
        val c = parseHexColor(initialColorHex, Color(0xFF6EE7B7))
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(c.toArgb(), hsv)
        hue = hsv[0]
        saturation = hsv[1]
        value = hsv[2]
        c
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = colors.navBarBackground,
            border = BorderStroke(1.dp, colors.cardBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)

                val currentColor = Color.hsv(hue, saturation, value)
                val currentHex = String.format("#%06X", (0xFFFFFF and currentColor.toArgb()))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(currentColor)
                        .border(1.dp, Color.White, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        currentHex,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (value > 0.5f && saturation < 0.5f) Color.Black else Color.White
                    )
                }

                Text("Matiz (Hue): ${hue.toInt()}°", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                Slider(
                    value = hue,
                    onValueChange = { hue = it },
                    valueRange = 0f..360f
                )

                Text("Saturación: ${(saturation * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                Slider(
                    value = saturation,
                    onValueChange = { saturation = it },
                    valueRange = 0f..1f
                )

                Text("Brillo (Value): ${(value * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                Slider(
                    value = value,
                    onValueChange = { value = it },
                    valueRange = 0f..1f
                )

                Text("Muestras rápidas", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                SwatchColorGrid(selectedHex = currentHex) { hex ->
                    val c = parseHexColor(hex, Color.White)
                    val hsv = FloatArray(3)
                    android.graphics.Color.colorToHSV(c.toArgb(), hsv)
                    hue = hsv[0]
                    saturation = hsv[1]
                    value = hsv[2]
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text("Cancelar")
                    }
                    Button(
                        onClick = {
                            onColorSelected(currentHex)
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Seleccionar")
                    }
                }
            }
        }
    }
}

@Composable
private fun SwatchColorGrid(
    selectedHex: String,
    onSelect: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        swatchColors.chunked(4).forEach { row ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { (hex, _) ->
                    val isSelected = selectedHex.equals(hex, ignoreCase = true)
                    val color = parseHexColor(hex)
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelect(hex) },
                        shape = RoundedCornerShape(10.dp),
                        color = color,
                        border = BorderStroke(width = if (isSelected) 3.dp else 1.dp, color = if (isSelected) Color.White else Color.Transparent)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isSelected) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(Color.White)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
