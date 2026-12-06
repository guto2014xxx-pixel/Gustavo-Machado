package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.HistoryEntry
import com.example.engine.NumberSystemFamily
import com.example.ui.CalculatorUiState
import com.example.ui.LabSubTab
import com.example.ui.components.BaseSelectorSlider
import com.example.ui.components.ConversionResultRow
import com.example.ui.components.SectionHeaderCard
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.numberSystemColors
import kotlin.math.roundToInt

@Composable
fun LabAndHistoryScreen(
    state: CalculatorUiState,
    history: List<HistoryEntry>,
    onSelectLabTab: (LabSubTab) -> Unit,
    onUpdateExplorerInput: (String) -> Unit,
    onUpdateExplorerBases: (Int, Int) -> Unit,
    onUpdateTableConfig: (Int, Int, Int, Int) -> Unit,
    onLoadHistory: (HistoryEntry, Boolean) -> Unit,
    onDeleteHistory: (Long) -> Unit,
    onClearHistory: () -> Unit,
    onUpdateHistoryQuery: (String) -> Unit,
    onCopyFeedback: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            LabSubTab.entries.forEach { tab ->
                FilterChip(
                    selected = state.activeLabTab == tab,
                    onClick = { onSelectLabTab(tab) },
                    label = { Text(tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("lab_tab_${tab.name}"),
                )
            }
        }

        when (state.activeLabTab) {
            LabSubTab.EXPLORER -> NumberSystemExplorerWidget(
                state = state,
                onInputChange = onUpdateExplorerInput,
                onUpdateBases = onUpdateExplorerBases,
                onCopyFeedback = onCopyFeedback,
            )

            LabSubTab.TABLE -> BaseConversionTableWidget(
                state = state,
                onUpdateTableConfig = onUpdateTableConfig,
                onCopyFeedback = onCopyFeedback,
            )

            LabSubTab.HISTORY -> CalculationHistoryWidget(
                history = history,
                query = state.historyQuery,
                onQueryChange = onUpdateHistoryQuery,
                onLoadHistory = onLoadHistory,
                onDeleteHistory = onDeleteHistory,
                onClearHistory = onClearHistory,
                onCopyFeedback = onCopyFeedback,
            )
        }
    }
}

@Composable
private fun NumberSystemExplorerWidget(
    state: CalculatorUiState,
    onInputChange: (String) -> Unit,
    onUpdateBases: (Int, Int) -> Unit,
    onCopyFeedback: (String) -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    val dark = LocalIsDarkTheme.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        SectionHeaderCard(
            title = "Number System Explorer",
            subtitle = "Compare Standard Positional, Bijective, Balanced Ternary, and Base DEL simultaneously for any integer, negative, or decimal value.",
            family = NumberSystemFamily.STANDARD,
        )

        // Worked examples from specification
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val examples = listOf(
                Triple("Dec 10 → Bin 1010", "10", 36 to 2),
                Triple("Dec 35 → B36 Z", "35", 36 to 2),
                Triple("Dec 5 → Bij2 21", "5", 10 to 2),
                Triple("Dec 2 → BT 1T", "2", 16 to 2),
                Triple("Frac -13.5", "-13.5", 16 to 3),
            )
            items(examples) { (label, value, bases) ->
                OutlinedButton(
                    onClick = {
                        onUpdateBases(bases.first, bases.second)
                        onInputChange(value)
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(label)
                }
            }
        }

        OutlinedTextField(
            value = state.explorerInput,
            onValueChange = onInputChange,
            label = { Text("Decimal Input (positive, negative, or fractional)") },
            singleLine = true,
            isError = state.explorerError != null,
            supportingText = { state.explorerError?.let { Text(it) } },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("explorer_input"),
        )

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                BaseSelectorSlider(
                    title = "Custom Standard Base",
                    base = state.explorerStdBase,
                    onBaseChange = { onUpdateBases(it, state.explorerBijBase) },
                    accentColor = numberSystemColors(NumberSystemFamily.STANDARD, dark).accent,
                    quickBases = listOf(3, 5, 12, 20, 32, 36),
                )
                BaseSelectorSlider(
                    title = "Custom Bijective Base",
                    base = state.explorerBijBase,
                    onBaseChange = { onUpdateBases(state.explorerStdBase, it) },
                    accentColor = numberSystemColors(NumberSystemFamily.BIJECTIVE, dark).accent,
                    quickBases = listOf(2, 3, 5, 10, 26, 36),
                )
            }
        }

        state.explorerResults.forEach { item ->
            ConversionResultRow(
                title = item.label,
                badge = item.shortLabel,
                value = item.value,
                family = item.system.family,
                onCopy = {
                    clipboard.setText(AnnotatedString(item.value))
                    onCopyFeedback("Copied ${item.shortLabel}: ${item.value}")
                },
            )
        }
    }
}

@Composable
private fun BaseConversionTableWidget(
    state: CalculatorUiState,
    onUpdateTableConfig: (Int, Int, Int, Int) -> Unit,
    onCopyFeedback: (String) -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    val dark = LocalIsDarkTheme.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        SectionHeaderCard(
            title = "Base-to-Base Conversion Table",
            subtitle = "Interactive multi-radix reference matrix across Standard, Bijective, Balanced Ternary, and Base DEL.",
            family = NumberSystemFamily.BIJECTIVE,
        )

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Start Value: ${state.tableStart}", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(-5, 0, 10, 30, 100).forEach { preset ->
                            FilterChip(
                                selected = state.tableStart == preset,
                                onClick = {
                                    onUpdateTableConfig(
                                        preset,
                                        state.tableCount,
                                        state.tableCustomStdBase,
                                        state.tableBijectiveBase,
                                    )
                                },
                                label = { Text("$preset") },
                                modifier = Modifier.heightIn(min = 48.dp),
                            )
                        }
                    }
                }

                Text("Row Count: ${state.tableCount}", style = MaterialTheme.typography.labelLarge)
                Slider(
                    value = state.tableCount.toFloat(),
                    onValueChange = {
                        onUpdateTableConfig(
                            state.tableStart,
                            it.roundToInt(),
                            state.tableCustomStdBase,
                            state.tableBijectiveBase,
                        )
                    },
                    valueRange = 5f..30f,
                    steps = 24,
                )

                BaseSelectorSlider(
                    title = "Table Standard Base",
                    base = state.tableCustomStdBase,
                    onBaseChange = {
                        onUpdateTableConfig(state.tableStart, state.tableCount, it, state.tableBijectiveBase)
                    },
                    accentColor = numberSystemColors(NumberSystemFamily.STANDARD, dark).accent,
                )

                BaseSelectorSlider(
                    title = "Table Bijective Base",
                    base = state.tableBijectiveBase,
                    onBaseChange = {
                        onUpdateTableConfig(state.tableStart, state.tableCount, state.tableCustomStdBase, it)
                    },
                    accentColor = numberSystemColors(NumberSystemFamily.BIJECTIVE, dark).accent,
                )
            }
        }

        // Horizontally scrollable table
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(12.dp),
            ) {
                TableRowLine(
                    cells = listOf(
                        "DEC" to 64,
                        "BIN (2)" to 96,
                        "OCT (8)" to 78,
                        "HEX (16)" to 78,
                        "B${state.tableCustomStdBase}" to 78,
                        "BIJ-${state.tableBijectiveBase}" to 90,
                        "BAL-3" to 86,
                        "DEL" to 84,
                    ),
                    isHeader = true,
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                state.tableRows.forEach { row ->
                    Surface(
                        onClick = {
                            val summary = "${row.decimal} | BIN:${row.binary} | HEX:${row.hex} | BIJ:${row.bijective} | BT:${row.balancedTernary}"
                            clipboard.setText(AnnotatedString(summary))
                            onCopyFeedback("Copied row ${row.decimal}")
                        },
                        color = MaterialTheme.colorScheme.surface,
                    ) {
                        TableRowLine(
                            cells = listOf(
                                row.decimal.toString() to 64,
                                row.binary to 96,
                                row.octal to 78,
                                row.hex to 78,
                                row.customStd to 78,
                                row.bijective to 90,
                                row.balancedTernary to 86,
                                row.baseDel to 84,
                            ),
                            isHeader = false,
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
                }
            }
        }
    }
}

@Composable
private fun TableRowLine(
    cells: List<Pair<String, Int>>,
    isHeader: Boolean,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(vertical = 8.dp),
    ) {
        cells.forEach { (text, widthDp) ->
            Text(
                text = text,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = if (isHeader) 12.sp else 13.sp,
                fontWeight = if (isHeader) FontWeight.Bold else FontWeight.Medium,
                color = if (isHeader) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .width(widthDp.dp)
                    .padding(horizontal = 4.dp),
            )
        }
    }
}

@Composable
private fun CalculationHistoryWidget(
    history: List<HistoryEntry>,
    query: String,
    onQueryChange: (String) -> Unit,
    onLoadHistory: (HistoryEntry, Boolean) -> Unit,
    onDeleteHistory: (Long) -> Unit,
    onClearHistory: () -> Unit,
    onCopyFeedback: (String) -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    val filtered = history.filter {
        query.isBlank() ||
            it.expression.contains(query, ignoreCase = true) ||
            it.result.contains(query, ignoreCase = true) ||
            it.systemLabel.contains(query, ignoreCase = true)
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Calculation History (${history.size})",
                style = MaterialTheme.typography.titleLarge,
            )
            if (history.isNotEmpty()) {
                TextButton(
                    onClick = onClearHistory,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("clear_history_button"),
                ) {
                    Text("Clear All", color = MaterialTheme.colorScheme.error)
                }
            }
        }

        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = { Text("Filter history...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "Search history") },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(Icons.Rounded.Clear, contentDescription = "Clear filter")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth(),
        )

        if (filtered.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.size(48.dp),
                    )
                    Text(
                        text = if (history.isEmpty()) {
                            "Evaluate an expression with '=' to save it here."
                        } else {
                            "No matching history items."
                        },
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                items(filtered, key = { it.id }) { entry ->
                    Surface(
                        onClick = { onLoadHistory(entry, false) },
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("history_item_${entry.id}"),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                ) {
                                    Text(
                                        text = entry.systemLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                                Row {
                                    IconButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(entry.result))
                                            onCopyFeedback("Copied ${entry.result}")
                                        },
                                        modifier = Modifier.size(48.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ContentCopy,
                                            contentDescription = "Copy result",
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteHistory(entry.id) },
                                        modifier = Modifier.size(48.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Delete entry",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                            Text(
                                text = entry.expression,
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "= ${entry.result}",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f),
                                )
                                TextButton(
                                    onClick = { onLoadHistory(entry, true) },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                ) {
                                    Text("Use Result")
                                }
                            }
                            if (entry.decimalResult != entry.result) {
                                Text(
                                    text = "Dec: ${entry.decimalResult}",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
