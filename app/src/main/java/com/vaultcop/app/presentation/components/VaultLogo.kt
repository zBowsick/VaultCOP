package com.vaultcop.app.presentation.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.vaultcop.app.R
import com.vaultcop.app.presentation.theme.LocalVaultColors

@Composable
fun VaultLogo(
    modifier: Modifier = Modifier,
    size: Dp = 28.dp,
    accentColor: Color = LocalVaultColors.current.primaryAccent,
    baseColor: Color = LocalVaultColors.current.textPrimary
) {
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(id = R.drawable.ic_vaultcop_shield),
            contentDescription = null,
            tint = baseColor,
            modifier = Modifier.size(size)
        )
        Icon(
            painter = painterResource(id = R.drawable.ic_vaultcop_check),
            contentDescription = "Logo VaultCOP",
            tint = accentColor,
            modifier = Modifier.size(size * 0.55f)
        )
    }
}
