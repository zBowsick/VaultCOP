package com.vaultcop.app.presentation.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.vaultcop.app.data.local.LockGracePeriod
import com.vaultcop.app.data.local.entity.AccountEntity
import com.vaultcop.app.data.local.entity.CategoryEntity
import com.vaultcop.app.domain.usecase.LoanCalculatorUseCase
import com.vaultcop.app.domain.usecase.ThousandsSeparator
import com.vaultcop.app.presentation.components.GlassCard
import com.vaultcop.app.presentation.components.NewCategoryMiniDialog
import com.vaultcop.app.presentation.components.ResetComparisonDialog
import com.vaultcop.app.presentation.components.ThemeManagerDialog
import com.vaultcop.app.presentation.components.parseHexColor
import com.vaultcop.app.presentation.theme.CustomTheme
import com.vaultcop.app.presentation.theme.LocalVaultColors
import com.vaultcop.app.presentation.theme.VaultThemeStyle
import com.vaultcop.app.presentation.theme.paletteFor

@Composable
fun SettingsScreen(
    currentThemeName: String,
    customThemes: List<CustomTheme>,
    deletedDefaults: Set<VaultThemeStyle>,
    thousandsSeparator: ThousandsSeparator,
    accounts: List<AccountEntity>,
    categories: List<CategoryEntity>,
    tax4x1000Enabled: Boolean,
    tax4x1000RecordAsTx: Boolean,
    appLockEnabled: Boolean,
    biometricEnabled: Boolean,
    lockGracePeriod: LockGracePeriod,
    hasPinConfigured: Boolean,
    onSelectDefaultTheme: (VaultThemeStyle) -> Unit,
    onSelectCustomTheme: (CustomTheme) -> Unit,
    onSaveCustomTheme: (CustomTheme) -> Unit,
    onDeleteCustomTheme: (String) -> Unit,
    onHideDefaultStyle: (VaultThemeStyle) -> Unit,
    onSelectThousandsSeparator: (ThousandsSeparator) -> Unit,
    onToggleTax4x1000: (Boolean) -> Unit,
    onToggleTaxRecordAsTx: (Boolean) -> Unit,
    onToggleAppLock: (Boolean) -> Unit,
    onToggleBiometric: (Boolean) -> Unit,
    onSelectLockGrace: (LockGracePeriod) -> Unit,
    onSetPin: (String) -> Unit,
    onAddCategory: (name: String, type: String, colorHex: String) -> Unit,
    onToggleArchiveCategory: (CategoryEntity) -> Unit,
    onDeleteCategory: (CategoryEntity) -> Unit,
    onAddAccount: () -> Unit,
    onEditAccount: (AccountEntity) -> Unit,
    onToggleArchiveAccount: (AccountEntity) -> Unit,
    onExportJson: () -> Unit,
    onExportCsv: () -> Unit,
    onImportJson: () -> Unit,
    onShareSummary: () -> Unit,
    onResetToDefault: () -> Unit,
    onRestoreAllThemes: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalVaultColors.current
    var themesExpanded by remember { mutableStateOf(false) }
    var showPinDialog by remember { mutableStateOf(false) }
    var showAddCategoryDialog by remember { mutableStateOf(false) }
    var newCategoryType by remember { mutableStateOf("EXPENSE") }
    var categoriesExpanded by remember { mutableStateOf(false) }
    var showThemeManager by remember { mutableStateOf(false) }
    var showResetComparison by remember { mutableStateOf(false) }

    val arrowRotation by animateFloatAsState(
        targetValue = if (themesExpanded) 180f else 0f,
        label = "themeAccordionArrow"
    )

    val activePreview = remember(currentThemeName, customThemes) {
        when {
            currentThemeName.startsWith("custom_") -> {
                val cid = currentThemeName.removePrefix("custom_")
                customThemes.firstOrNull { it.id == cid }?.toPalette() ?: paletteFor(VaultThemeStyle.BANCA_PRIVADA)
            }
            else -> {
                val style = runCatching { VaultThemeStyle.valueOf(currentThemeName) }.getOrDefault(VaultThemeStyle.BANCA_PRIVADA)
                paletteFor(style)
            }
        }
    }

    val themeDisplayName = remember(currentThemeName, customThemes) {
        when {
            currentThemeName.startsWith("custom_") -> {
                val cid = currentThemeName.removePrefix("custom_")
                customThemes.firstOrNull { it.id == cid }?.name ?: "Personalizado"
            }
            else -> {
                val style = runCatching { VaultThemeStyle.valueOf(currentThemeName) }.getOrNull()
                style?.displayName ?: "Banca Privada"
            }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 28.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Ajustes", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
            Text("Temas, 4x1000, seguridad, cuentas y respaldo offline", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
        }

        // Theme Manager Entry Button
        item {
            Button(
                onClick = { showThemeManager = true },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = colors.cardBackground, contentColor = colors.textPrimary),
                border = BorderStroke(1.dp, colors.primaryAccent)
            ) {
                Icon(Icons.Rounded.Palette, contentDescription = null, tint = colors.primaryAccent)
                Spacer(Modifier.width(8.dp))
                Text("Administrar temas y estilo gráfico")
            }
        }

        // Collapsible Theme Accordion (includes defaults and custom themes)
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = colors.cardBackground,
                border = BorderStroke(1.dp, colors.cardBorder)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { themesExpanded = !themesExpanded }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            // Compact swatch preview
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Box(Modifier.size(18.dp).clip(CircleShape).background(activePreview.backgroundBrush))
                                Box(Modifier.size(18.dp).clip(CircleShape).background(activePreview.primaryAccent))
                                Box(Modifier.size(18.dp).clip(CircleShape).background(activePreview.incomeColor))
                            }
                            Column {
                                Text("Tema: $themeDisplayName", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                Text(
                                    if (themesExpanded) "Toca para ocultar opciones" else "Toca para cambiar entre los temas",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textSecondary
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.Rounded.ExpandMore,
                            contentDescription = "Desplegar temas",
                            tint = colors.primaryAccent,
                            modifier = Modifier.rotate(arrowRotation)
                        )
                    }

                    AnimatedVisibility(visible = themesExpanded) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            VaultThemeStyle.entries.filter { it !in deletedDefaults }.forEach { style ->
                                val selected = currentThemeName == style.name
                                val preview = paletteFor(style)
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            onSelectDefaultTheme(style)
                                            themesExpanded = false
                                        },
                                    shape = RoundedCornerShape(14.dp),
                                    color = colors.navBarBackground.copy(alpha = 0.6f),
                                    border = BorderStroke(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) colors.primaryAccent else colors.cardBorder
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Box(Modifier.size(28.dp).clip(CircleShape).background(preview.backgroundBrush)) {
                                                Box(Modifier.size(12.dp).align(Alignment.Center).clip(CircleShape).background(preview.primaryAccent))
                                            }
                                            Column {
                                                Text(style.displayName, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                                                Text(style.subtitle, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                                            }
                                        }
                                        if (selected) {
                                            Icon(Icons.Rounded.CheckCircle, contentDescription = "Activo", tint = colors.primaryAccent)
                                        }
                                    }
                                }
                            }

                            customThemes.forEach { ct ->
                                val selected = currentThemeName == "custom_${ct.id}"
                                val preview = ct.toPalette()
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            onSelectCustomTheme(ct)
                                            themesExpanded = false
                                        },
                                    shape = RoundedCornerShape(14.dp),
                                    color = colors.navBarBackground.copy(alpha = 0.6f),
                                    border = BorderStroke(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) colors.primaryAccent else colors.cardBorder
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Box(Modifier.size(28.dp).clip(CircleShape).background(preview.backgroundBrush)) {
                                                Box(Modifier.size(12.dp).align(Alignment.Center).clip(CircleShape).background(preview.primaryAccent))
                                            }
                                            Column {
                                                Text(ct.name, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                                                Text(ct.subtitle, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                                            }
                                        }
                                        if (selected) {
                                            Icon(Icons.Rounded.CheckCircle, contentDescription = "Activo", tint = colors.primaryAccent)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Thousands Separator (Colombia DOT / COMMA)
        item {
            GlassCard {
                Text("Formato de moneda (COP)", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Text(
                    "Ejemplo actual: ${LoanCalculatorUseCase.formatCop(1_250_000L, thousandsSeparator)} · <1.000: ${LoanCalculatorUseCase.formatCop(850L, thousandsSeparator)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThousandsSeparator.entries.forEach { sep ->
                        FilterChip(
                            selected = thousandsSeparator == sep,
                            onClick = { onSelectThousandsSeparator(sep) },
                            label = { Text("${sep.label} (${sep.example})") }
                        )
                    }
                }
            }
        }

        // 4x1000 Rule (Colombia)
        item {
            GlassCard {
                Text("Regla 4x1000 (Colombia)", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Calcular 4x1000 automático", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                        Text("0.4% en cuentas bancarias/billeteras marcadas", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                    }
                    Switch(checked = tax4x1000Enabled, onCheckedChange = onToggleTax4x1000)
                }
                AnimatedVisibility(visible = tax4x1000Enabled) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Registrar como impuesto", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                            Text("Si está desactivado, solo se muestra como referencia", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                        }
                        Switch(checked = tax4x1000RecordAsTx, onCheckedChange = onToggleTaxRecordAsTx)
                    }
                }
            }
        }

        // Security (Biometrics + PIN)
        item {
            GlassCard {
                Text("Seguridad (Biometría / PIN)", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Bloqueo al abrir la app", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                        Text(if (hasPinConfigured) "PIN de respaldo configurado ✓" else "Configura un PIN de 4 dígitos", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                    }
                    Switch(checked = appLockEnabled, onCheckedChange = { wantEnable ->
                        if (wantEnable && !hasPinConfigured) {
                            showPinDialog = true
                        } else {
                            onToggleAppLock(wantEnable)
                        }
                    })
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Usar huella / rostro", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                    Switch(checked = biometricEnabled, onCheckedChange = onToggleBiometric)
                }
                Spacer(Modifier.height(6.dp))
                Text("Tiempo de gracia al salir", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    LockGracePeriod.entries.forEach { g ->
                        FilterChip(
                            selected = lockGracePeriod == g,
                            onClick = { onSelectLockGrace(g) },
                            label = { Text(g.label) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = { showPinDialog = true }) {
                    Text(if (hasPinConfigured) "Cambiar PIN de 4 dígitos" else "Crear PIN de 4 dígitos")
                }
            }
        }

        // Custom Categories management (collapsible)
        item {
            GlassCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { categoriesExpanded = !categoriesExpanded },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Categorías personalizadas (${categories.size})", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        Text("Crea, archiva o elimina sin romper movimientos históricos", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                    }
                    Icon(
                        imageVector = Icons.Rounded.ExpandMore,
                        contentDescription = "Desplegar categorías",
                        tint = colors.primaryAccent,
                        modifier = Modifier.rotate(if (categoriesExpanded) 180f else 0f)
                    )
                }
                AnimatedVisibility(visible = categoriesExpanded) {
                    Column(modifier = Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = {
                                newCategoryType = "EXPENSE"
                                showAddCategoryDialog = true
                            }) { Text("+ Gasto") }
                            OutlinedButton(onClick = {
                                newCategoryType = "INCOME"
                                showAddCategoryDialog = true
                            }) { Text("+ Ingreso") }
                        }
                        categories.forEach { cat ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(Modifier.size(10.dp).clip(CircleShape).background(parseHexColor(cat.colorHex)))
                                    Text(
                                        text = "${cat.name} (${if (cat.type == "INCOME") "Ingreso" else "Gasto"})${if (cat.isArchived) " · Archivada" else ""}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (cat.isArchived) colors.textSecondary else colors.textPrimary
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    OutlinedButton(
                                        onClick = { onToggleArchiveCategory(cat) },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                    ) { Text(if (cat.isArchived) "Activar" else "Archivar") }
                                    OutlinedButton(
                                        onClick = { onDeleteCategory(cat) },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                    ) { Text("✕") }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Accounts management
        item {
            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Cuentas y medios de pago", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    OutlinedButton(onClick = onAddAccount) { Text("+ Nueva") }
                }
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    accounts.forEach { acc ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f).clickable { onEditAccount(acc) }
                            ) {
                                Box(Modifier.size(12.dp).clip(CircleShape).background(parseHexColor(acc.colorHex)))
                                Column {
                                    Text(
                                        text = if (acc.isArchived) "${acc.name} (Archivada)" else acc.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (acc.isArchived) colors.textSecondary else colors.textPrimary
                                    )
                                    Text(
                                        text = "${acc.type}${if (acc.isTax4x1000Eligible) " · 4x1000" else ""}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textSecondary
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = { onToggleArchiveAccount(acc) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(if (acc.isArchived) "Restaurar" else "Archivar")
                            }
                        }
                    }
                }
            }
        }

        // Local Backup & Import (SAF + Share)
        item {
            GlassCard {
                Text("Respaldo local", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Text(
                    "Exporta tus datos completos en JSON/CSV con el selector del sistema o restaura un respaldo validado.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(onClick = onExportJson, modifier = Modifier.weight(1f)) { Text("Exportar JSON") }
                    OutlinedButton(onClick = onExportCsv, modifier = Modifier.weight(1f)) { Text("Exportar CSV") }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onImportJson, modifier = Modifier.weight(1f)) { Text("Importar JSON") }
                    OutlinedButton(onClick = onShareSummary, modifier = Modifier.weight(1f)) { Text("Compartir") }
                }
            }
        }
    }

    if (showThemeManager) {
        ThemeManagerDialog(
            currentThemeName = currentThemeName,
            customThemes = customThemes,
            deletedDefaults = deletedDefaults,
            thousandsSeparator = thousandsSeparator,
            onSelectDefaultTheme = { style ->
                onSelectDefaultTheme(style)
                showThemeManager = false
            },
            onSelectCustomTheme = { custom ->
                onSelectCustomTheme(custom)
                showThemeManager = false
            },
            onSaveCustomTheme = onSaveCustomTheme,
            onDeleteCustomTheme = onDeleteCustomTheme,
            onHideDefaultStyle = onHideDefaultStyle,
            onRestoreAllThemes = onRestoreAllThemes,
            onResetToDefaultClick = { showResetComparison = true },
            onDismiss = { showThemeManager = false }
        )
    }

    if (showResetComparison) {
        ResetComparisonDialog(
            currentTheme = VaultThemeStyle.BANCA_PRIVADA,
            currentSeparator = thousandsSeparator.label,
            onCancel = { showResetComparison = false },
            onConfirm = {
                showResetComparison = false
                showThemeManager = false
                onResetToDefault()
            }
        )
    }

    if (showPinDialog) {
        var pin by remember { mutableStateOf("") }
        var confirmPin by remember { mutableStateOf("") }
        var err by remember { mutableStateOf<String?>(null) }

        Dialog(onDismissRequest = { showPinDialog = false }) {
            Surface(shape = RoundedCornerShape(22.dp), color = colors.navBarBackground, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Configurar PIN (4 dígitos)", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    OutlinedTextField(
                        value = pin,
                        onValueChange = { if (it.length <= 4) pin = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Nuevo PIN") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = confirmPin,
                        onValueChange = { if (it.length <= 4) confirmPin = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Confirmar PIN") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (err != null) Text(err.orEmpty(), style = MaterialTheme.typography.labelSmall, color = colors.expenseColor)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { showPinDialog = false }, modifier = Modifier.weight(1f)) { Text("Cancelar") }
                        Button(
                            onClick = {
                                when {
                                    pin.length != 4 -> err = "El PIN debe tener exactamente 4 dígitos."
                                    pin != confirmPin -> err = "Los PIN no coinciden."
                                    else -> {
                                        onSetPin(pin)
                                        onToggleAppLock(true)
                                        showPinDialog = false
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Guardar") }
                    }
                }
            }
        }
    }

    if (showAddCategoryDialog) {
        NewCategoryMiniDialog(
            type = newCategoryType,
            onDismiss = { showAddCategoryDialog = false },
            onSave = { name, colorHex ->
                onAddCategory(name, newCategoryType, colorHex)
                showAddCategoryDialog = false
            }
        )
    }
}
