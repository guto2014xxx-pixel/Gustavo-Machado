package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.BaseConverter
import com.example.engine.NumberSystemFamily
import com.example.ui.CalculatorUiState
import com.example.ui.ConverterSubTab
import com.example.ui.components.BaseSelectorSlider
import com.example.ui.components.SectionHeaderCard
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.numberSystemColors
import kotlin.math.roundToInt

@Composable
fun ConvertersScreen(
    state: CalculatorUiState,
    onSelectSubTab: (ConverterSubTab) -> Unit,
    onUpdateStdInput: (String) -> Unit,
    onUpdateStdFromBase: (Int) -> Unit,
    onUpdateStdToBase: (Int) -> Unit,
    onSwapStdBases: () -> Unit,
    onApplyStdExample: (String, Int, Int) -> Unit,
    onUpdateBijInput: (String) -> Unit,
    onUpdateBijFromIsDecimal: (Boolean) -> Unit,
    onUpdateBijFromBase: (Int) -> Unit,
    onUpdateBijToBase: (Int) -> Unit,
    onApplyBijExample: (String, Int) -> Unit,
    onUpdateBtInput: (String) -> Unit,
    onUpdateBtDirection: (Boolean) -> Unit,
    onApplyBtExample: (String) -> Unit,
    onUpdateDelInput: (String) -> Unit,
    onUpdateDelDirection: (Boolean) -> Unit,
    onUpdateDelSpec: (Int, Int) -> Unit,
    onCopyFeedback: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Sub-tab selector for the 4 converter widgets
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            items(ConverterSubTab.entries) { sub ->
                FilterChip(
                    selected = state.activeConverterTab == sub,
                    onClick = { onSelectSubTab(sub) },
                    label = { Text(sub.label) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("converter_tab_${sub.name}"),
                )
            }
        }

        when (state.activeConverterTab) {
            ConverterSubTab.STANDARD -> StandardConverterWidget(
                state = state,
                onInputChange = onUpdateStdInput,
                onFromBaseChange = onUpdateStdFromBase,
                onToBaseChange = onUpdateStdToBase,
                onSwap = onSwapStdBases,
                onApplyExample = onApplyStdExample,
                onCopyFeedback = onCopyFeedback,
            )

            ConverterSubTab.BIJECTIVE -> BijectiveConverterWidget(
                state = state,
                onInputChange = onUpdateBijInput,
                onFromIsDecimalChange = onUpdateBijFromIsDecimal,
                onFromBaseChange = onUpdateBijFromBase,
                onToBaseChange = onUpdateBijToBase,
                onApplyExample = onApplyBijExample,
                onCopyFeedback = onCopyFeedback,
            )

            ConverterSubTab.BALANCED_TERNARY -> BalancedTernaryConverterWidget(
                state = state,
                onInputChange = onUpdateBtInput,
                onDirectionChange = onUpdateBtDirection,
                onApplyExample = onApplyBtExample,
                onCopyFeedback = onCopyFeedback,
            )

            ConverterSubTab.BASE_DEL -> BaseDelConverterWidget(
                state = state,
                onInputChange = onUpdateDelInput,
                onDirectionChange = onUpdateDelDirection,
                onUpdateSpec = onUpdateDelSpec,
                onCopyFeedback = onCopyFeedback,
            )
        }
    }
}

@Composable
private fun StandardConverterWidget(
    state: CalculatorUiState,
    onInputChange: (String) -> Unit,
    onFromBaseChange: (Int) -> Unit,
    onToBaseChange: (Int) -> Unit,
    onSwap: () -> Unit,
    onApplyExample: (String, Int, Int) -> Unit,
    onCopyFeedback: (String) -> Unit,
) {
    val dark = LocalIsDarkTheme.current
    val colors = numberSystemColors(NumberSystemFamily.STANDARD, dark)
    val clipboard = LocalClipboardManager.current

    SectionHeaderCard(
        title = "Standard Base Converter (2–36)",
        subtitle = "Convert positive, negative, and fractional values across any positional radix using 0–9 and A–Z.",
        family = NumberSystemFamily.STANDARD,
    )

    // Worked Examples
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedButton(
            onClick = { onApplyExample("10", 10, 2) },
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag("example_std_10_bin"),
        ) {
            Text("10 → Bin 1010", maxLines = 1)
        }
        OutlinedButton(
            onClick = { onApplyExample("35", 10, 36) },
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag("example_std_35_b36"),
        ) {
            Text("35 → B36 Z", maxLines = 1)
        }
    }

    OutlinedTextField(
        value = state.stdInput,
        onValueChange = onInputChange,
        label = { Text("Input in Base ${state.stdFromBase}") },
        singleLine = true,
        isError = state.stdError != null,
        supportingText = {
            Text(
                text = state.stdError ?: "Decimal value: ${state.stdDecimalEcho}",
                fontFamily = JetBrainsMonoFontFamily,
            )
        },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("std_converter_input"),
    )

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.3f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            BaseSelectorSlider(
                title = "From Base",
                base = state.stdFromBase,
                onBaseChange = onFromBaseChange,
                accentColor = colors.accent,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
            ) {
                Button(
                    onClick = onSwap,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("std_swap_button"),
                ) {
                    Icon(Icons.Rounded.SwapHoriz, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Swap Bases")
                }
            }

            BaseSelectorSlider(
                title = "To Base",
                base = state.stdToBase,
                onBaseChange = onToBaseChange,
                accentColor = colors.accent,
            )
        }
    }

    ConverterOutputCard(
        title = "Result in Base ${state.stdToBase}",
        output = state.stdOutput,
        accentColor = colors.accent,
        onCopy = {
            clipboard.setText(AnnotatedString(state.stdOutput))
            onCopyFeedback("Copied ${state.stdOutput}")
        },
        testTagName = "std_converter_output",
    )
}

@Composable
private fun BijectiveConverterWidget(
    state: CalculatorUiState,
    onInputChange: (String) -> Unit,
    onFromIsDecimalChange: (Boolean) -> Unit,
    onFromBaseChange: (Int) -> Unit,
    onToBaseChange: (Int) -> Unit,
    onApplyExample: (String, Int) -> Unit,
    onCopyFeedback: (String) -> Unit,
) {
    val dark = LocalIsDarkTheme.current
    val colors = numberSystemColors(NumberSystemFamily.BIJECTIVE, dark)
    val clipboard = LocalClipboardManager.current

    SectionHeaderCard(
        title = "Bijective Base Converter (2–36)",
        subtitle = "Digits span 1..base with NO zero digit (1–9, A–Z, @ for 36). Zero is empty ∅.",
        family = NumberSystemFamily.BIJECTIVE,
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FilterChip(
            selected = state.bijFromIsDecimal,
            onClick = { onFromIsDecimalChange(true) },
            label = { Text("From Decimal (10)") },
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag("bij_mode_decimal"),
        )
        FilterChip(
            selected = !state.bijFromIsDecimal,
            onClick = { onFromIsDecimalChange(false) },
            label = { Text("From Bijective") },
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag("bij_mode_bijective"),
        )
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedButton(
            onClick = { onApplyExample("5", 2) },
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag("example_bij_5_2"),
        ) {
            Text("Dec 5 → Bij2: 21")
        }
        OutlinedButton(
            onClick = { onApplyExample("26", 26) },
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag("example_bij_26_26"),
        ) {
            Text("Dec 26 → Bij26: Q")
        }
    }

    OutlinedTextField(
        value = state.bijInput,
        onValueChange = onInputChange,
        label = {
            Text(
                if (state.bijFromIsDecimal) "Decimal Input"
                else "Bijective Base ${state.bijFromBase} Input (No 0)",
            )
        },
        singleLine = true,
        isError = state.bijError != null,
        supportingText = {
            Text(
                text = state.bijError ?: "Decimal value: ${state.bijDecimalEcho}",
                fontFamily = JetBrainsMonoFontFamily,
            )
        },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("bij_converter_input"),
    )

    // Interactive valid digit chips for quick entry without '0'
    if (!state.bijFromIsDecimal) {
        val validChars = (1..state.bijFromBase).map { BaseConverter.bijectiveDigitChar(it) }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(validChars) { ch ->
                Surface(
                    onClick = { onInputChange(state.bijInput + ch) },
                    shape = RoundedCornerShape(12.dp),
                    color = colors.container,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                        Text(
                            text = ch.toString(),
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = colors.onContainer,
                        )
                    }
                }
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.3f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (!state.bijFromIsDecimal) {
                BaseSelectorSlider(
                    title = "Source Bijective Base",
                    base = state.bijFromBase,
                    onBaseChange = onFromBaseChange,
                    accentColor = colors.accent,
                )
            }
            BaseSelectorSlider(
                title = "Target Bijective Base",
                base = state.bijToBase,
                onBaseChange = onToBaseChange,
                accentColor = colors.accent,
            )
        }
    }

    ConverterOutputCard(
        title = "Bijective Base ${state.bijToBase} Output",
        output = state.bijOutput,
        accentColor = colors.accent,
        onCopy = {
            clipboard.setText(AnnotatedString(state.bijOutput))
            onCopyFeedback("Copied ${state.bijOutput}")
        },
        testTagName = "bij_converter_output",
    )
}

@Composable
private fun BalancedTernaryConverterWidget(
    state: CalculatorUiState,
    onInputChange: (String) -> Unit,
    onDirectionChange: (Boolean) -> Unit,
    onApplyExample: (String) -> Unit,
    onCopyFeedback: (String) -> Unit,
) {
    val dark = LocalIsDarkTheme.current
    val colors = numberSystemColors(NumberSystemFamily.BALANCED_TERNARY, dark)
    val clipboard = LocalClipboardManager.current

    SectionHeaderCard(
        title = "Balanced Ternary Converter (Base 3)",
        subtitle = "Signed base-3 using symbols T (-1), 0 (0), and 1 (+1). Represents negatives natively without a minus sign.",
        family = NumberSystemFamily.BALANCED_TERNARY,
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FilterChip(
            selected = state.btInputIsDecimal,
            onClick = { onDirectionChange(true) },
            label = { Text("Decimal → Balanced 3") },
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag("bt_mode_dec_to_bt"),
        )
        FilterChip(
            selected = !state.btInputIsDecimal,
            onClick = { onDirectionChange(false) },
            label = { Text("Balanced 3 → Decimal") },
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag("bt_mode_bt_to_dec"),
        )
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedButton(
            onClick = { onApplyExample("2") },
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag("example_bt_2"),
        ) {
            Text("Dec 2 → 1T")
        }
        OutlinedButton(
            onClick = { onApplyExample("-5") },
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag("example_bt_neg5"),
        ) {
            Text("Dec -5 → T11")
        }
    }

    OutlinedTextField(
        value = state.btInput,
        onValueChange = onInputChange,
        label = {
            Text(if (state.btInputIsDecimal) "Decimal Input (e.g. 2, -5, 0.5)" else "Balanced Ternary (T, 0, 1)")
        },
        singleLine = true,
        isError = state.btError != null,
        supportingText = {
            Text(
                text = state.btError ?: "Decimal value: ${state.btDecimalEcho}",
                fontFamily = JetBrainsMonoFontFamily,
            )
        },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("bt_converter_input"),
    )

    if (!state.btInputIsDecimal) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf("T" to "T (-1)", "0" to "0", "1" to "1 (+1)", "." to ".").forEach { (tok, label) ->
                Surface(
                    onClick = { onInputChange(state.btInput + tok) },
                    shape = RoundedCornerShape(14.dp),
                    color = colors.container,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = label,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = colors.onContainer,
                        )
                    }
                }
            }
        }
    }

    ConverterOutputCard(
        title = if (state.btInputIsDecimal) "Balanced Ternary Output" else "Decimal Output",
        output = state.btOutput,
        accentColor = colors.accent,
        onCopy = {
            clipboard.setText(AnnotatedString(state.btOutput))
            onCopyFeedback("Copied ${state.btOutput}")
        },
        testTagName = "bt_converter_output",
    )

    if (state.btTritBreakdown.isNotEmpty()) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.25f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Trit Weight Breakdown",
                    style = MaterialTheme.typography.titleMedium,
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(state.btTritBreakdown) { trit ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = colors.container.copy(alpha = 0.6f),
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            ) {
                                Text(
                                    text = trit.symbol.toString(),
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.accent,
                                )
                                Text(
                                    text = trit.weightLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = trit.contribution.toString(),
                                    fontFamily = JetBrainsMonoFontFamily,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.onContainer,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BaseDelConverterWidget(
    state: CalculatorUiState,
    onInputChange: (String) -> Unit,
    onDirectionChange: (Boolean) -> Unit,
    onUpdateSpec: (Int, Int) -> Unit,
    onCopyFeedback: (String) -> Unit,
) {
    val dark = LocalIsDarkTheme.current
    val colors = numberSystemColors(NumberSystemFamily.BASE_DEL, dark)
    val clipboard = LocalClipboardManager.current

    SectionHeaderCard(
        title = "Base DEL (Modular Engine)",
        subtitle = "Isolated BaseDelCodec interface ready for custom specification. Currently configured with Radix ${state.baseDelSpec.radix} and delimiter '${state.baseDelSpec.delimiter}'.",
        family = NumberSystemFamily.BASE_DEL,
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FilterChip(
            selected = state.delInputIsDecimal,
            onClick = { onDirectionChange(true) },
            label = { Text("Decimal → Base DEL") },
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp),
        )
        FilterChip(
            selected = !state.delInputIsDecimal,
            onClick = { onDirectionChange(false) },
            label = { Text("Base DEL → Decimal") },
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp),
        )
    }

    OutlinedTextField(
        value = state.delInput,
        onValueChange = onInputChange,
        label = { Text(if (state.delInputIsDecimal) "Decimal Input" else "Base DEL Input") },
        singleLine = true,
        isError = state.delError != null,
        supportingText = {
            state.delError?.let { Text(it) }
        },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("del_converter_input"),
    )

    ConverterOutputCard(
        title = if (state.delInputIsDecimal) "Base DEL Encoded Output" else "Decoded Decimal Output",
        output = state.delOutput,
        accentColor = colors.accent,
        onCopy = {
            clipboard.setText(AnnotatedString(state.delOutput))
            onCopyFeedback("Copied ${state.delOutput}")
        },
        testTagName = "del_converter_output",
    )

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.3f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "Modular Codec Parameters",
                style = MaterialTheme.typography.titleMedium,
            )
            BaseSelectorSlider(
                title = "Codec Radix",
                base = state.baseDelSpec.radix,
                onBaseChange = { newRadix -> onUpdateSpec(newRadix, state.baseDelSpec.groupSize) },
                accentColor = colors.accent,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Delimiter Group Size", style = MaterialTheme.typography.labelLarge)
                Text(
                    text = "${state.baseDelSpec.groupSize} digits",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = colors.accent,
                )
            }
            Slider(
                value = state.baseDelSpec.groupSize.toFloat(),
                onValueChange = { onUpdateSpec(state.baseDelSpec.radix, it.roundToInt()) },
                valueRange = 1f..8f,
                steps = 6,
                colors = SliderDefaults.colors(thumbColor = colors.accent, activeTrackColor = colors.accent),
            )
        }
    }
}

@Composable
private fun ConverterOutputCard(
    title: String,
    output: String,
    accentColor: androidx.compose.ui.graphics.Color,
    onCopy: () -> Unit,
    testTagName: String,
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = output,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = accentColor,
                    modifier = Modifier.testTag(testTagName),
                )
            }
            IconButton(
                onClick = onCopy,
                modifier = Modifier.size(48.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = "Copy converted result",
                    tint = accentColor,
                )
            }
        }
    }
}
