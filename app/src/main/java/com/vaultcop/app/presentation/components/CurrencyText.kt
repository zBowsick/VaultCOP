package com.vaultcop.app.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vaultcop.app.domain.usecase.LoanCalculatorUseCase
import com.vaultcop.app.presentation.theme.LocalThousandsSeparator
import com.vaultcop.app.presentation.theme.LocalVaultColors
import kotlin.math.abs

@Composable
fun CurrencyText(
    amountCop: Long,
    hidden: Boolean,
    modifier: Modifier = Modifier,
    color: Color = LocalVaultColors.current.textPrimary,
    style: TextStyle = MaterialTheme.typography.titleLarge,
    fontWeight: FontWeight = FontWeight.Bold
) {
    val separator = LocalThousandsSeparator.current
    val isSubThousand = !hidden && abs(amountCop) in 1L..999L
    val formatted = if (hidden) "$ ••••••" else LoanCalculatorUseCase.formatCop(amountCop, separator)

    val effectiveStyle = style.copy(
        fontFeatureSettings = "tnum",
        fontSize = if (isSubThousand && style.fontSize.isSp) {
            (style.fontSize.value * 0.90f).sp
        } else {
            style.fontSize
        },
        letterSpacing = if (isSubThousand) 0.2.sp else style.letterSpacing
    )

    val finalModifier = if (isSubThousand) {
        modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.12f))
            .padding(horizontal = 5.dp, vertical = 1.dp)
    } else {
        modifier
    }

    Text(
        text = formatted,
        modifier = finalModifier,
        color = if (isSubThousand) color.copy(alpha = 0.92f) else color,
        style = effectiveStyle,
        fontWeight = if (isSubThousand) FontWeight.SemiBold else fontWeight,
        maxLines = 1
    )
}
