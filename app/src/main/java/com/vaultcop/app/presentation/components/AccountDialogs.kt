package com.vaultcop.app.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.vaultcop.app.data.local.entity.AccountEntity
import com.vaultcop.app.domain.VaultConstants
import com.vaultcop.app.presentation.theme.LocalVaultColors

fun parseHexColor(hex: String, fallback: Color = Color(0xFF38BDF8)): Color =
    runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(fallback)

@Composable
fun AccountEditorDialog(
    initial: AccountEntity? = null,
    onDismiss: () -> Unit,
    onSave: (AccountEntity) -> Unit
) {
    val colors = LocalVaultColors.current
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var type by remember { mutableStateOf(initial?.type ?: "WALLET") }
    var balanceRaw by remember { mutableStateOf(initial?.balanceCop?.toString() ?: "0") }
    var colorHex by remember { mutableStateOf(initial?.colorHex ?: VaultConstants.ACCOUNT_COLORS.first()) }
    var taxEligible by remember { mutableStateOf(initial?.isTax4x1000Eligible ?: false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val types = listOf(
        "CASH" to "Efectivo",
        "WALLET" to "Billetera",
        "BANK" to "Banco",
        "CARD" to "Tarjeta"
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            shape = RoundedCornerShape(24.dp),
            color = colors.navBarBackground
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (initial == null) "Nueva cuenta / medio" else "Editar cuenta",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        errorText = null
                    },
                    label = { Text("Nombre (ej. Nequi, Caja)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    types.forEach { (code, label) ->
                        FilterChip(
                            selected = type == code,
                            onClick = { type = code },
                            label = { Text(label) }
                        )
                    }
                }

                CopAmountField(
                    rawDigits = balanceRaw,
                    onRawDigitsChange = { balanceRaw = it },
                    label = if (initial == null) "Saldo inicial (COP)" else "Saldo actual (COP)",
                    showQuickChips = false,
                    allowNegative = true
                )

                Text("Color identificador", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    VaultConstants.ACCOUNT_COLORS.forEach { hex ->
                        val c = parseHexColor(hex)
                        val selected = hex == colorHex
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(c)
                                .border(
                                    width = if (selected) 3.dp else 1.dp,
                                    color = if (selected) colors.textPrimary else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { colorHex = hex }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Sujeta a 4x1000", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                        Text("Aplica cálculo opcional al retirar o transferir", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                    }
                    Switch(checked = taxEligible, onCheckedChange = { taxEligible = it })
                }

                if (errorText != null) {
                    Text(errorText.orEmpty(), style = MaterialTheme.typography.labelSmall, color = colors.expenseColor)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancelar") }
                    Button(
                        onClick = {
                            val cleanName = name.trim()
                            if (cleanName.isEmpty()) {
                                errorText = "Ingresa el nombre de la cuenta."
                                return@Button
                            }
                            val balance = balanceRaw.toLongOrNull() ?: 0L
                            val entity = (initial ?: AccountEntity(name = cleanName, balanceCop = balance)).copy(
                                name = cleanName,
                                balanceCop = balance,
                                type = type,
                                colorHex = colorHex,
                                isTax4x1000Eligible = taxEligible
                            )
                            onSave(entity)
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Guardar") }
                }
            }
        }
    }
}
