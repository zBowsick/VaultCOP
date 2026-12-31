package com.vaultcop.app.presentation.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AssistChip
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.vaultcop.app.domain.usecase.ThousandsSeparator
import com.vaultcop.app.presentation.theme.LocalThousandsSeparator

class CopThousandsVisualTransformation(
    private val separator: ThousandsSeparator
) : VisualTransformation {

    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        if (raw.isEmpty()) return TransformedText(text, OffsetMapping.Identity)

        val isNegative = raw.startsWith("-")
        val digits = if (isNegative) raw.substring(1) else raw
        if (digits.isEmpty()) return TransformedText(text, OffsetMapping.Identity)

        val formattedDigits = buildString {
            val len = digits.length
            for (i in 0 until len) {
                append(digits[i])
                val remaining = len - 1 - i
                if (remaining > 0 && remaining % 3 == 0) {
                    append(separator.groupingChar)
                }
            }
        }
        val formatted = if (isNegative) "-$formattedDigits" else formattedDigits

        val offsetMapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                val clamped = offset.coerceIn(0, raw.length)
                if (clamped == 0) return 0
                val neg = raw.startsWith("-")
                val signOffset = if (neg) 1 else 0
                val origDigitsIdx = if (neg) (clamped - 1).coerceAtLeast(0) else clamped
                if (origDigitsIdx == 0) return if (clamped > 0) 1 else 0

                val len = digits.length
                var transformedIdx = signOffset
                for (i in 0 until origDigitsIdx) {
                    transformedIdx++
                    val remaining = len - 1 - i
                    if (remaining > 0 && remaining % 3 == 0 && i < origDigitsIdx - 1) {
                        transformedIdx++
                    }
                }
                return transformedIdx.coerceIn(0, formatted.length)
            }

            override fun transformedToOriginal(offset: Int): Int {
                val clamped = offset.coerceIn(0, formatted.length)
                if (clamped == 0) return 0
                val neg = raw.startsWith("-")
                val signOffset = if (neg) 1 else 0
                if (neg && clamped == 1) return 1

                var digitsCount = 0
                for (i in signOffset until clamped) {
                    if (formatted[i] != separator.groupingChar) {
                        digitsCount++
                    }
                }
                return (digitsCount + signOffset).coerceIn(0, raw.length)
            }
        }

        return TransformedText(AnnotatedString(formatted), offsetMapping)
    }
}

@Composable
fun CopAmountField(
    rawDigits: String,
    onRawDigitsChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "0",
    showQuickChips: Boolean = true,
    allowNegative: Boolean = false
) {
    val separator = LocalThousandsSeparator.current
    val transformation = remember(separator) { CopThousandsVisualTransformation(separator) }
    val sep = separator.groupingChar

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedTextField(
            value = rawDigits,
            onValueChange = { input ->
                val isNegative = allowNegative && input.startsWith("-")
                val digits = input.filter { it.isDigit() }.trimStart('0')
                val cleaned = if (isNegative && digits.isNotEmpty()) "-$digits" else if (isNegative && digits.isEmpty()) "-" else digits
                onRawDigitsChange(if (input == "0" || input == "-0") "0" else cleaned.take(13))
            },
            label = { Text(label) },
            placeholder = { Text(placeholder) },
            prefix = { Text("$ ") },
            singleLine = true,
            textStyle = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
            visualTransformation = transformation,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth()
        )
        if (showQuickChips) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(10_000L, 50_000L, 100_000L).forEach { addVal ->
                    val labelTxt = "+${addVal / 1000}${sep}000"
                    AssistChip(
                        onClick = {
                            val current = rawDigits.toLongOrNull() ?: 0L
                            onRawDigitsChange((current + addVal).toString())
                        },
                        label = { Text(labelTxt) }
                    )
                }
                AssistChip(
                    onClick = { onRawDigitsChange("") },
                    label = { Text("Limpiar") }
                )
            }
        }
    }
}
