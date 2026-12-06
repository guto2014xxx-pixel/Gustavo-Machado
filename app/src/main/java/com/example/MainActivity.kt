package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Functions
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.AppTab
import com.example.ui.CalculatorViewModel
import com.example.ui.screens.CalculatorScreen
import com.example.ui.screens.ConvertersScreen
import com.example.ui.screens.LabAndHistoryScreen
import com.example.ui.screens.SymbolKeyboardContent
import com.example.ui.theme.MultibaseCalculatorTheme
import com.example.ui.theme.ThemePreference
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: CalculatorViewModel = viewModel()
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val history by viewModel.history.collectAsStateWithLifecycle()

            MultibaseCalculatorTheme(themePreference = state.themePreference) {
                MultibaseCalculatorApp(
                    viewModel = viewModel,
                    state = state,
                    history = history,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MultibaseCalculatorApp(
    viewModel: CalculatorViewModel,
    state: com.example.ui.CalculatorUiState,
    history: List<com.example.data.HistoryEntry>,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    fun showMessage(message: String) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(
                message = message,
                duration = SnackbarDuration.Short,
            )
        }
    }

    BackHandler(enabled = state.isSymbolSheetOpen || state.activeTab != AppTab.CALCULATOR) {
        if (state.isSymbolSheetOpen) {
            viewModel.setSymbolSheetOpen(false)
        } else {
            viewModel.selectTab(AppTab.CALCULATOR)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 700.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = "Multibase Calculator 100+",
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    actions = {
                        IconButton(
                            onClick = { viewModel.cycleTheme() },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("theme_toggle_button"),
                        ) {
                            val (icon, desc) = when (state.themePreference) {
                                ThemePreference.SYSTEM -> Icons.Rounded.BrightnessAuto to "Theme: System"
                                ThemePreference.LIGHT -> Icons.Rounded.LightMode to "Theme: Light"
                                ThemePreference.DARK -> Icons.Rounded.DarkMode to "Theme: Dark"
                            }
                            Icon(imageVector = icon, contentDescription = desc)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                    ),
                )
            },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar {
                        AppTab.entries.forEach { tab ->
                            val selected = state.activeTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = tab.label,
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                modifier = Modifier.testTag("nav_${tab.name}"),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useNavRail) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        AppTab.entries.forEach { tab ->
                            val selected = state.activeTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = tab.label,
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                modifier = Modifier.testTag("rail_${tab.name}"),
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (state.activeTab) {
                        AppTab.CALCULATOR -> CalculatorScreen(
                            state = state,
                            onSelectSystem = viewModel::selectNumberSystem,
                            onToggleAngleUnit = viewModel::toggleAngleUnit,
                            onToggleScientific = viewModel::toggleScientificExpanded,
                            onAppendToken = viewModel::appendToken,
                            onBackspace = viewModel::backspace,
                            onClearAll = viewModel::clearAll,
                            onToggleNegate = viewModel::toggleNegate,
                            onEvaluate = viewModel::evaluateAndCommit,
                            onPaste = viewModel::pasteExpression,
                            onSetSymbolSheetOpen = viewModel::setSymbolSheetOpen,
                            onSearchSymbols = viewModel::updateSymbolSearch,
                            onSelectSymbolCategory = viewModel::selectSymbolCategory,
                            onInsertSymbol = { item ->
                                viewModel.insertSymbolAndOptionallySwitch(item, switchToCalculator = false)
                                showMessage("Inserted ${item.glyph}")
                            },
                            onTrySymbolExample = viewModel::trySymbolExample,
                            onCopyFeedback = ::showMessage,
                        )

                        AppTab.CONVERTERS -> ConvertersScreen(
                            state = state,
                            onSelectSubTab = viewModel::selectConverterTab,
                            onUpdateStdInput = viewModel::updateStdInput,
                            onUpdateStdFromBase = viewModel::updateStdFromBase,
                            onUpdateStdToBase = viewModel::updateStdToBase,
                            onSwapStdBases = viewModel::swapStdBases,
                            onApplyStdExample = viewModel::applyStandardExample,
                            onUpdateBijInput = viewModel::updateBijInput,
                            onUpdateBijFromIsDecimal = viewModel::updateBijFromIsDecimal,
                            onUpdateBijFromBase = viewModel::updateBijFromBase,
                            onUpdateBijToBase = viewModel::updateBijToBase,
                            onApplyBijExample = viewModel::applyBijectiveExample,
                            onUpdateBtInput = viewModel::updateBtInput,
                            onUpdateBtDirection = viewModel::updateBtDirection,
                            onApplyBtExample = viewModel::applyBalancedTernaryExample,
                            onUpdateDelInput = viewModel::updateDelInput,
                            onUpdateDelDirection = viewModel::updateDelDirection,
                            onUpdateDelSpec = viewModel::updateBaseDelSpec,
                            onCopyFeedback = ::showMessage,
                        )

                        AppTab.SYMBOLS -> SymbolKeyboardContent(
                            query = state.symbolQuery,
                            selectedCategory = state.selectedSymbolCategory,
                            symbols = state.filteredSymbols,
                            selectedSymbolInfo = state.selectedSymbolInfo,
                            onQueryChange = viewModel::updateSymbolSearch,
                            onSelectCategory = viewModel::selectSymbolCategory,
                            onInsertSymbol = { item ->
                                viewModel.insertSymbolAndOptionallySwitch(item, switchToCalculator = false)
                                showMessage("Added ${item.glyph} to calculator")
                            },
                            onInspectSymbol = viewModel::inspectSymbol,
                            onTryExample = viewModel::trySymbolExample,
                            isCompactSheet = false,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        )

                        AppTab.EXPLORER -> LabAndHistoryScreen(
                            state = state,
                            history = history,
                            onSelectLabTab = viewModel::selectLabTab,
                            onUpdateExplorerInput = viewModel::updateExplorerInput,
                            onUpdateExplorerBases = viewModel::updateExplorerBases,
                            onUpdateTableConfig = viewModel::updateTableConfig,
                            onLoadHistory = viewModel::loadFromHistory,
                            onDeleteHistory = viewModel::deleteHistoryEntry,
                            onClearHistory = viewModel::clearHistory,
                            onUpdateHistoryQuery = viewModel::updateHistoryQuery,
                            onCopyFeedback = ::showMessage,
                        )
                    }
                }
            }
        }
    }
}

private fun tabIcon(tab: AppTab, selected: Boolean) = when (tab) {
    AppTab.CALCULATOR -> if (selected) Icons.Rounded.Calculate else Icons.Outlined.Calculate
    AppTab.CONVERTERS -> if (selected) Icons.Rounded.SwapHoriz else Icons.Outlined.SwapHoriz
    AppTab.SYMBOLS -> if (selected) Icons.Rounded.Functions else Icons.Outlined.Functions
    AppTab.EXPLORER -> if (selected) Icons.Rounded.Explore else Icons.Outlined.Explore
}
