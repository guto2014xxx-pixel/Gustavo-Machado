package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.AngleUnit
import com.example.engine.BaseConverter
import com.example.engine.MathSymbolItem
import com.example.engine.NumberSystem
import com.example.engine.NumberSystemFamily
import com.example.engine.SymbolCategory
import com.example.ui.CalculatorUiState
import com.example.ui.components.BaseSelectorSlider
import com.example.ui.components.CalcKeyRole
import com.example.ui.components.ConversionResultRow
import com.example.ui.components.NumberSystemBadge
import com.example.ui.components.RoundedCalcKey
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.numberSystemColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalculatorScreen(
    state: CalculatorUiState,
    onSelectSystem: (NumberSystem) -> Unit,
    onToggleAngleUnit: () -> Unit,
    onToggleScientific: () -> Unit,
    onAppendToken: (String) -> Unit,
    onBackspace: () -> Unit,
    onClearAll: () -> Unit,
    onToggleNegate: () -> Unit,
    onEvaluate: () -> Unit,
    onPaste: (String) -> Unit,
    onSetSymbolSheetOpen: (Boolean) -> Unit,
    onSearchSymbols: (String) -> Unit,
    onSelectSymbolCategory: (SymbolCategory?) -> Unit,
    onInsertSymbol: (MathSymbolItem) -> Unit,
    onTrySymbolExample: (MathSymbolItem) -> Unit,
    onCopyFeedback: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val clipboard = LocalClipboardManager.current
    val dark = LocalIsDarkTheme.current
    val systemColors = numberSystemColors(state.activeSystem.family, dark)
    var showBasePicker by remember { mutableStateOf(false) }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= 820.dp

        if (isWide) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Column(
                    modifier = Modifier
                        .weight(1.15f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CalculatorDisplayCard(
                        state = state,
                        accentColor = systemColors.accent,
                        onOpenBasePicker = { showBasePicker = true },
                        onToggleAngleUnit = onToggleAngleUnit,
                        onCopy = {
                            val textToCopy = if (!state.evalOutput.isError) {
                                state.evalOutput.primaryDisplay
                            } else {
                                state.expression
                            }
                            clipboard.setText(AnnotatedString(textToCopy))
                            onCopyFeedback("Copied $textToCopy")
                        },
                        onPaste = {
                            val clip = clipboard.getText()?.text
                            if (!clip.isNullOrBlank()) {
                                onPaste(clip)
                            } else {
                                onCopyFeedback("Clipboard is empty")
                            }
                        },
                    )
                    CalculatorKeypadSection(
                        state = state,
                        accentColor = systemColors.accent,
                        onToggleScientific = onToggleScientific,
                        onOpenSymbols = { onSetSymbolSheetOpen(true) },
                        onAppendToken = onAppendToken,
                        onBackspace = onBackspace,
                        onClearAll = onClearAll,
                        onToggleNegate = onToggleNegate,
                        onEvaluate = onEvaluate,
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(0.85f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Live Multi-Base Panel",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    state.livePreviews.forEach { preview ->
                        ConversionResultRow(
                            title = preview.label,
                            badge = preview.shortLabel,
                            value = preview.value,
                            family = preview.system.family,
                            onCopy = {
                                clipboard.setText(AnnotatedString(preview.value))
                                onCopyFeedback("Copied ${preview.shortLabel}: ${preview.value}")
                            },
                            onSelect = { onSelectSystem(preview.system) },
                        )
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                CalculatorDisplayCard(
                    state = state,
                    accentColor = systemColors.accent,
                    onOpenBasePicker = { showBasePicker = true },
                    onToggleAngleUnit = onToggleAngleUnit,
                    onCopy = {
                        val textToCopy = if (!state.evalOutput.isError) {
                            state.evalOutput.primaryDisplay
                        } else {
                            state.expression
                        }
                        clipboard.setText(AnnotatedString(textToCopy))
                        onCopyFeedback("Copied $textToCopy")
                    },
                    onPaste = {
                        val clip = clipboard.getText()?.text
                        if (!clip.isNullOrBlank()) {
                            onPaste(clip)
                        } else {
                            onCopyFeedback("Clipboard is empty")
                        }
                    },
                )

                // Live compact multi-base conversion strip
                if (state.livePreviews.isNotEmpty()) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(horizontal = 2.dp),
                    ) {
                        items(state.livePreviews, key = { it.shortLabel }) { preview ->
                            val previewColors = numberSystemColors(preview.system.family, dark)
                            val isActive = preview.system == state.activeSystem
                            Surface(
                                onClick = { onSelectSystem(preview.system) },
                                shape = RoundedCornerShape(14.dp),
                                color = if (isActive) previewColors.container else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    width = if (isActive) 1.5.dp else 1.dp,
                                    color = previewColors.accent.copy(alpha = if (isActive) 0.9f else 0.35f),
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("live_strip_${preview.shortLabel}"),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                ) {
                                    Text(
                                        text = preview.shortLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = previewColors.accent,
                                    )
                                    Text(
                                        text = preview.value,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }

                CalculatorKeypadSection(
                    state = state,
                    accentColor = systemColors.accent,
                    onToggleScientific = onToggleScientific,
                    onOpenSymbols = { onSetSymbolSheetOpen(true) },
                    onAppendToken = onAppendToken,
                    onBackspace = onBackspace,
                    onClearAll = onClearAll,
                    onToggleNegate = onToggleNegate,
                    onEvaluate = onEvaluate,
                )
            }
        }
    }

    if (showBasePicker) {
        NumberBasePickerDialog(
            currentSystem = state.activeSystem,
            onDismiss = { showBasePicker = false },
            onConfirm = { chosen ->
                onSelectSystem(chosen)
                showBasePicker = false
            },
        )
    }

    if (state.isSymbolSheetOpen) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { onSetSymbolSheetOpen(false) },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.background,
        ) {
            SymbolKeyboardContent(
                query = state.symbolQuery,
                selectedCategory = state.selectedSymbolCategory,
                symbols = state.filteredSymbols,
                selectedSymbolInfo = state.selectedSymbolInfo,
                onQueryChange = onSearchSymbols,
                onSelectCategory = onSelectSymbolCategory,
                onInsertSymbol = { item ->
                    onInsertSymbol(item)
                },
                onInspectSymbol = {},
                onTryExample = onTrySymbolExample,
                isCompactSheet = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 560.dp)
                    .padding(horizontal = 12.dp),
            )
        }
    }
}

@Composable
private fun CalculatorDisplayCard(
    state: CalculatorUiState,
    accentColor: androidx.compose.ui.graphics.Color,
    onOpenBasePicker: () -> Unit,
    onToggleAngleUnit: () -> Unit,
    onCopy: () -> Unit,
    onPaste: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 3.dp,
        border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Top controls row: Mode Badge, DEG/RAD, Copy, Paste
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                NumberSystemBadge(
                    system = state.activeSystem,
                    onClick = onOpenBasePicker,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .testTag("base_selector_badge"),
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Surface(
                        onClick = onToggleAngleUnit,
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("angle_unit_button"),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 10.dp),
                        ) {
                            Text(
                                text = state.angleUnit.name,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = accentColor,
                            )
                        }
                    }

                    IconButton(
                        onClick = onCopy,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("copy_display_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Copy result",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    IconButton(
                        onClick = onPaste,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("paste_display_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentPaste,
                            contentDescription = "Paste expression",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // Expression input line
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Text(
                    text = state.expression.ifEmpty { "0" },
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface.copy(
                        alpha = if (state.expression.isEmpty()) 0.45f else 0.9f,
                    ),
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    modifier = Modifier.testTag("calculator_expression_text"),
                )
            }

            // Primary evaluated readout + decimal echo or error message
            val isErr = state.evalOutput.isError
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Text(
                    text = if (isErr) state.evalOutput.primaryDisplay else "= ${state.evalOutput.primaryDisplay}",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isErr) MaterialTheme.colorScheme.error else accentColor,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    modifier = Modifier.testTag("calculator_result_text"),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (isErr) {
                        state.evalOutput.errorMessage ?: "Invalid expression"
                    } else {
                        "Dec: ${state.evalOutput.decimalDisplay}"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isErr) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )

                TextButton(
                    onClick = onOpenBasePicker,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("change_base_text_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Change Base")
                }
            }
        }
    }
}

@Composable
private fun CalculatorKeypadSection(
    state: CalculatorUiState,
    accentColor: androidx.compose.ui.graphics.Color,
    onToggleScientific: () -> Unit,
    onOpenSymbols: () -> Unit,
    onAppendToken: (String) -> Unit,
    onBackspace: () -> Unit,
    onClearAll: () -> Unit,
    onToggleNegate: () -> Unit,
    onEvaluate: () -> Unit,
) {
    val activeSystem = state.activeSystem

    fun isDigitEnabled(ch: Char): Boolean {
        return when (activeSystem) {
            is NumberSystem.Standard -> BaseConverter.standardDigitChar(0).let {
                val valInt = when (ch) {
                    in '0'..'9' -> ch - '0'
                    in 'A'..'Z' -> ch - 'A' + 10
                    else -> Int.MAX_VALUE
                }
                valInt < activeSystem.base
            }
            is NumberSystem.Bijective -> {
                if (ch == '0') false
                else {
                    val valInt = when (ch) {
                        in '1'..'9' -> ch - '0'
                        in 'A'..'Z' -> ch - 'A' + 10
                        BaseConverter.BIJECTIVE_36_CHAR -> 36
                        else -> Int.MAX_VALUE
                    }
                    valInt <= activeSystem.base
                }
            }
            NumberSystem.BalancedTernary -> ch in setOf('T', '0', '1')
            NumberSystem.BaseDel -> {
                val valInt = if (ch in '0'..'9') ch - '0' else ch - 'A' + 10
                valInt < state.baseDelSpec.radix
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Scientific + 100+ Symbols toggle row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                onClick = onToggleScientific,
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("toggle_scientific_button"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 12.dp),
                ) {
                    Text(
                        text = "Scientific",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = if (state.isScientificExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = "Toggle scientific keys",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Surface(
                onClick = onOpenSymbols,
                shape = RoundedCornerShape(16.dp),
                color = accentColor.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("open_symbols_sheet_button"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Functions,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "100+ Symbols",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = accentColor,
                    )
                }
            }
        }

        // Expandable scientific pad
        AnimatedVisibility(
            visible = state.isScientificExpanded,
            enter = expandVertically(),
            exit = shrinkVertically(),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val sciRows = listOf(
                    listOf("sin" to "sin(", "cos" to "cos(", "tan" to "tan(", "ln" to "ln(", "log" to "log("),
                    listOf("√" to "√(", "∛" to "∛(", "x²" to "²", "xʸ" to "^", "!" to "!"),
                    listOf("π" to "π", "e" to "e", "i" to "i", "gcd" to "gcd(", "mod" to " mod "),
                    listOf("(" to "(", ")" to ")", "1/x" to "⁻¹", "Σ" to "Σ(", "∫" to "∫("),
                )
                sciRows.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        row.forEach { (label, token) ->
                            RoundedCalcKey(
                                label = label,
                                onClick = { onAppendToken(token) },
                                role = CalcKeyRole.SCIENTIFIC,
                                accentColor = accentColor,
                                minHeight = 46.dp,
                                fontSizeSp = 14,
                                testTagName = "sci_$label",
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }

        // Extra digit bar for Balanced Ternary ('T'), Hex (A..F), or Base > 16 (G..Z, @)
        if (activeSystem is NumberSystem.BalancedTernary) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf("T (-1)" to "T", "0" to "0", "1 (+1)" to "1").forEach { (label, tok) ->
                    RoundedCalcKey(
                        label = label,
                        onClick = { onAppendToken(tok) },
                        role = CalcKeyRole.OPERATOR,
                        accentColor = accentColor,
                        minHeight = 48.dp,
                        fontSizeSp = 15,
                        testTagName = "bt_key_$tok",
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        val showExtendedAlpha = (activeSystem is NumberSystem.Standard && activeSystem.base > 10) ||
            (activeSystem is NumberSystem.Bijective && activeSystem.base >= 10) ||
            (activeSystem is NumberSystem.BaseDel && state.baseDelSpec.radix > 10)

        if (showExtendedAlpha) {
            val maxLetter = when (activeSystem) {
                is NumberSystem.Standard -> activeSystem.base - 1
                is NumberSystem.Bijective -> activeSystem.base
                is NumberSystem.BaseDel -> state.baseDelSpec.radix - 1
                else -> 10
            }
            val letters = buildList {
                for (v in 10..minOf(maxLetter, 35)) {
                    add(('A' + (v - 10)))
                }
                if (activeSystem is NumberSystem.Bijective && activeSystem.base == 36) {
                    add(BaseConverter.BIJECTIVE_36_CHAR)
                }
            }
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(letters) { letter ->
                    RoundedCalcKey(
                        label = letter.toString(),
                        onClick = { onAppendToken(letter.toString()) },
                        role = CalcKeyRole.OPERATOR,
                        accentColor = accentColor,
                        minHeight = 48.dp,
                        fontSizeSp = 15,
                        testTagName = "alpha_$letter",
                        modifier = Modifier.width(52.dp),
                    )
                }
            }
        }

        // Core Calculator Grid (5 rows x 4 cols)
        val coreRows = listOf(
            listOf("AC", "⌫", "%", "÷"),
            listOf("7", "8", "9", "×"),
            listOf("4", "5", "6", "−"),
            listOf("1", "2", "3", "+"),
            listOf("±", "0", ".", "="),
        )

        coreRows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                row.forEach { key ->
                    when (key) {
                        "AC" -> RoundedCalcKey(
                            label = "AC",
                            onClick = onClearAll,
                            role = CalcKeyRole.CLEAR,
                            contentDescriptionText = "Clear all",
                            testTagName = "key_clear",
                            modifier = Modifier.weight(1f),
                        )
                        "⌫" -> Surface(
                            onClick = onBackspace,
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 52.dp)
                                .testTag("key_backspace"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                    contentDescription = "Backspace",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        "=" -> RoundedCalcKey(
                            label = "=",
                            onClick = onEvaluate,
                            role = CalcKeyRole.PRIMARY_ACTION,
                            accentColor = accentColor,
                            contentDescriptionText = "Equals",
                            testTagName = "key_equals",
                            modifier = Modifier.weight(1f),
                        )
                        "±" -> RoundedCalcKey(
                            label = "±",
                            onClick = onToggleNegate,
                            role = CalcKeyRole.SCIENTIFIC,
                            contentDescriptionText = "Toggle sign",
                            testTagName = "key_negate",
                            modifier = Modifier.weight(1f),
                        )
                        "%", "÷", "×", "−", "+" -> RoundedCalcKey(
                            label = key,
                            onClick = { onAppendToken(key) },
                            role = CalcKeyRole.OPERATOR,
                            accentColor = accentColor,
                            testTagName = "op_$key",
                            modifier = Modifier.weight(1f),
                        )
                        "." -> RoundedCalcKey(
                            label = ".",
                            onClick = { onAppendToken(".") },
                            role = CalcKeyRole.DIGIT,
                            contentDescriptionText = "Decimal point",
                            testTagName = "key_dot",
                            modifier = Modifier.weight(1f),
                        )
                        else -> {
                            val ch = key.first()
                            val enabled = isDigitEnabled(ch)
                            RoundedCalcKey(
                                label = key,
                                onClick = { onAppendToken(key) },
                                enabled = enabled,
                                role = CalcKeyRole.DIGIT,
                                accentColor = accentColor,
                                testTagName = "digit_$key",
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NumberBasePickerDialog(
    currentSystem: NumberSystem,
    onDismiss: () -> Unit,
    onConfirm: (NumberSystem) -> Unit,
) {
    var selectedFamily by remember { mutableStateOf(currentSystem.family) }
    var stdBase by remember {
        mutableIntStateOf((currentSystem as? NumberSystem.Standard)?.base ?: 10)
    }
    var bijBase by remember {
        mutableIntStateOf((currentSystem as? NumberSystem.Bijective)?.base ?: 2)
    }
    val dark = LocalIsDarkTheme.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Select Number System",
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.verticalScroll(rememberScrollState()),
            ) {
                NumberSystemFamily.entries.forEach { family ->
                    val colors = numberSystemColors(family, dark)
                    val selected = family == selectedFamily
                    FilterChip(
                        selected = selected,
                        onClick = { selectedFamily = family },
                        label = {
                            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                Text(
                                    text = family.displayName,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = family.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("picker_family_${family.name}"),
                    )
                }

                if (selectedFamily == NumberSystemFamily.STANDARD) {
                    val accent = numberSystemColors(NumberSystemFamily.STANDARD, dark).accent
                    BaseSelectorSlider(
                        title = "Standard Base (2–36)",
                        base = stdBase,
                        onBaseChange = { stdBase = it },
                        accentColor = accent,
                    )
                } else if (selectedFamily == NumberSystemFamily.BIJECTIVE) {
                    val accent = numberSystemColors(NumberSystemFamily.BIJECTIVE, dark).accent
                    BaseSelectorSlider(
                        title = "Bijective Base (2–36)",
                        base = bijBase,
                        onBaseChange = { bijBase = it },
                        accentColor = accent,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val chosen = when (selectedFamily) {
                        NumberSystemFamily.STANDARD -> NumberSystem.Standard(stdBase)
                        NumberSystemFamily.BIJECTIVE -> NumberSystem.Bijective(bijBase)
                        NumberSystemFamily.BALANCED_TERNARY -> NumberSystem.BalancedTernary
                        NumberSystemFamily.BASE_DEL -> NumberSystem.BaseDel
                    }
                    onConfirm(chosen)
                },
                modifier = Modifier.testTag("confirm_base_picker"),
            ) {
                Text("Apply")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}
