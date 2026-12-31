package com.vaultcop.app.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.vaultcop.app.presentation.theme.LocalVaultColors
import com.vaultcop.app.presentation.theme.VaultThemeStyle

@Composable
fun ResetComparisonDialog(
    currentTheme: VaultThemeStyle,
    currentSeparator: String,
    onCancel: () -> Unit,
    onConfirm: () -> Unit
) {
    val colors = LocalVaultColors.current

    Dialog(onDismissRequest = onCancel) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = colors.navBarBackground,
            border = BorderStroke(1.dp, colors.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Restablecer por defecto · Comparación",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary
                )
                Text(
                    text = "Revisa los cambios que se aplicarán al restablecer la configuración gráfica y de temas de VaultCOP Banca Glass:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )

                // Comparison card
                GlassCard {
                    ComparisonRow("Tema activo", currentTheme.displayName, "Banca Privada")
                    Spacer(Modifier.height(8.dp))
                    ComparisonRow("Separador de miles", currentSeparator, "Punto ( 1.250.000 )")
                    Spacer(Modifier.height(8.dp))
                    ComparisonRow("Superficie Glass", "Personalizada", "Banca Glass (#18202A)")
                    Spacer(Modifier.height(8.dp))
                    ComparisonRow("Gráficas (Canvas)", "Estándar", "Paleta ejecutiva & Guías")
                }

                Text(
                    text = "Nota: Al confirmar, podrás deshacer esta acción mediante el aviso flotante (Snackbar).",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.warningColor
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f)) {
                        Text("Cancelar")
                    }
                    Button(
                        onClick = onConfirm,
                        colors = ButtonDefaults.buttonColors(containerColor = colors.primaryAccent, contentColor = colors.onPrimaryAccent),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Confirmar")
                    }
                }
            }
        }
    }
}

@Composable
private fun ComparisonRow(label: String, actual: String, defecto: String) {
    val colors = LocalVaultColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
            Text(actual, style = MaterialTheme.typography.bodyMedium, color = colors.expenseColor)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text("Por defecto", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
            Text(defecto, style = MaterialTheme.typography.bodyMedium, color = colors.incomeColor)
        }
    }
}
