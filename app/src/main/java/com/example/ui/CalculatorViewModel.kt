package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CalculatorRepository
import com.example.data.HistoryEntry
import com.example.engine.AngleUnit
import com.example.engine.BaseConverter
import com.example.engine.BaseDelSpec
import com.example.engine.CalcValue
import com.example.engine.EvalOutput
import com.example.engine.MathEvaluator
import com.example.engine.MathSymbolCatalog
import com.example.engine.MathSymbolItem
import com.example.engine.ModularBaseDelCodec
import com.example.engine.NumberSystem
import com.example.engine.SymbolCategory
import com.example.ui.theme.ThemePreference
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.BigInteger

enum class AppTab(val label: String) {
    CALCULATOR("Calculator"),
    CONVERTERS("Converters"),
    SYMBOLS("100+ Symbols"),
    EXPLORER("Lab & History"),
}

enum class ConverterSubTab(val label: String) {
    STANDARD("Standard 2–36"),
    BIJECTIVE("Bijective 2–36"),
    BALANCED_TERNARY("Balanced 3"),
    BASE_DEL("Base DEL"),
}

enum class LabSubTab(val label: String) {
    EXPLORER("System Explorer"),
    TABLE("Base Table"),
    HISTORY("History"),
}

data class LiveBasePreview(
    val label: String,
    val shortLabel: String,
    val value: String,
    val system: NumberSystem,
)

data class TritItem(
    val symbol: Char,
    val weightLabel: String,
    val contribution: BigInteger,
)

data class ConversionTableRow(
    val decimal: BigInteger,
    val binary: String,
    val octal: String,
    val hex: String,
    val customStd: String,
    val bijective: String,
    val balancedTernary: String,
    val baseDel: String,
)

data class CalculatorUiState(
    val activeTab: AppTab = AppTab.CALCULATOR,
    val activeConverterTab: ConverterSubTab = ConverterSubTab.STANDARD,
    val activeLabTab: LabSubTab = LabSubTab.EXPLORER,
    val expression: String = "",
    val evalOutput: EvalOutput = EvalOutput(
        value = CalcValue.IntVal(BigInteger.ZERO),
        primaryDisplay = "0",
        decimalDisplay = "0",
    ),
    val hasCommittedResult: Boolean = false,
    val activeSystem: NumberSystem = NumberSystem.Decimal,
    val angleUnit: AngleUnit = AngleUnit.DEG,
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val isScientificExpanded: Boolean = true,
    val isSymbolSheetOpen: Boolean = false,
    val livePreviews: List<LiveBasePreview> = emptyList(),
    // Standard Base Converter (2..36)
    val stdInput: String = "10",
    val stdFromBase: Int = 10,
    val stdToBase: Int = 2,
    val stdOutput: String = "1010",
    val stdDecimalEcho: String = "10",
    val stdError: String? = null,
    // Bijective Base Converter (2..36)
    val bijInput: String = "5",
    val bijFromBase: Int = 10,
    val bijFromIsDecimal: Boolean = true,
    val bijToBase: Int = 2,
    val bijOutput: String = "21",
    val bijDecimalEcho: String = "5",
    val bijError: String? = null,
    // Balanced Ternary Converter
    val btInput: String = "2",
    val btInputIsDecimal: Boolean = true,
    val btOutput: String = "1T",
    val btDecimalEcho: String = "2",
    val btTritBreakdown: List<TritItem> = emptyList(),
    val btError: String? = null,
    // Base DEL Modular Converter
    val baseDelSpec: BaseDelSpec = BaseDelSpec(),
    val delInput: String = "1024",
    val delInputIsDecimal: Boolean = true,
    val delOutput: String = "1·024",
    val delError: String? = null,
    // Number System Explorer
    val explorerInput: String = "35",
    val explorerStdBase: Int = 36,
    val explorerBijBase: Int = 2,
    val explorerError: String? = null,
    val explorerResults: List<LiveBasePreview> = emptyList(),
    // Base-to-Base Table
    val tableStart: Int = 0,
    val tableCount: Int = 16,
    val tableCustomStdBase: Int = 36,
    val tableBijectiveBase: Int = 2,
    val tableRows: List<ConversionTableRow> = emptyList(),
    // Symbol Keyboard
    val symbolQuery: String = "",
    val selectedSymbolCategory: SymbolCategory? = null,
    val filteredSymbols: List<MathSymbolItem> = MathSymbolCatalog.allSymbols,
    val selectedSymbolInfo: MathSymbolItem? = null,
    // History search
    val historyQuery: String = "",
)

class CalculatorViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = CalculatorRepository(application.applicationContext)
    private val converter = BaseConverter()
    private val evaluator = MathEvaluator(converter)

    private val _uiState = MutableStateFlow(CalculatorUiState())
    val uiState: StateFlow<CalculatorUiState> = _uiState.asStateFlow()

    val history: StateFlow<List<HistoryEntry>> = repository.historyFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    init {
        recomputeCalculatorPreview()
        recomputeStandardConverter()
        recomputeBijectiveConverter()
        recomputeBalancedTernary()
        recomputeBaseDel()
        recomputeExplorer()
        recomputeTable()

        viewModelScope.launch {
            repository.settingsFlow.collect { settings ->
                val spec = BaseDelSpec(
                    radix = settings.baseDelRadix,
                    groupSize = settings.baseDelGroupSize,
                )
                converter.baseDelCodec = ModularBaseDelCodec(spec)
                _uiState.update {
                    it.copy(
                        themePreference = settings.themePreference,
                        angleUnit = settings.angleUnit,
                        baseDelSpec = spec,
                    )
                }
                recomputeCalculatorPreview()
                recomputeBaseDel()
                recomputeExplorer()
                recomputeTable()
            }
        }
    }

    // --- Navigation & Global Preferences ---

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun selectConverterTab(tab: ConverterSubTab) {
        _uiState.update { it.copy(activeConverterTab = tab) }
    }

    fun selectLabTab(tab: LabSubTab) {
        _uiState.update { it.copy(activeLabTab = tab) }
    }

    fun cycleTheme() {
        val next = when (_uiState.value.themePreference) {
            ThemePreference.SYSTEM -> ThemePreference.LIGHT
            ThemePreference.LIGHT -> ThemePreference.DARK
            ThemePreference.DARK -> ThemePreference.SYSTEM
        }
        _uiState.update { it.copy(themePreference = next) }
        viewModelScope.launch { repository.setThemePreference(next) }
    }

    fun toggleAngleUnit() {
        val next = if (_uiState.value.angleUnit == AngleUnit.DEG) AngleUnit.RAD else AngleUnit.DEG
        _uiState.update { it.copy(angleUnit = next) }
        recomputeCalculatorPreview()
        viewModelScope.launch { repository.setAngleUnit(next) }
    }

    fun toggleScientificExpanded() {
        _uiState.update { it.copy(isScientificExpanded = !it.isScientificExpanded) }
    }

    fun setSymbolSheetOpen(open: Boolean) {
        _uiState.update { it.copy(isSymbolSheetOpen = open) }
    }

    // --- Calculator Actions ---

    fun selectNumberSystem(newSystem: NumberSystem) {
        val current = _uiState.value
        // If current expression is a single valid literal or we have a committed scalar result, convert it smoothly!
        val currentExpr = current.expression.trim()
        var convertedExpr = currentExpr
        if (currentExpr.isNotEmpty() && !current.evalOutput.isError) {
            val valObj = current.evalOutput.value
            val isPlainScalar = current.hasCommittedResult || converter.isValidInput(currentExpr, current.activeSystem)
            if (isPlainScalar) {
                convertedExpr = when (valObj) {
                    is CalcValue.IntVal -> converter.formatFromBigInteger(valObj.value, newSystem)
                    is CalcValue.DecVal -> converter.formatFromDecimal(valObj.value, newSystem)
                    else -> currentExpr
                }
            }
        }
        _uiState.update {
            it.copy(
                activeSystem = newSystem,
                expression = convertedExpr,
                hasCommittedResult = false,
            )
        }
        recomputeCalculatorPreview()
    }

    fun appendToken(text: String) {
        _uiState.update { state ->
            val operators = setOf("+", "−", "×", "÷", "^", " mod ", "²", "³", "!", "⁻¹", "%", "°")
            val baseExpr = if (state.hasCommittedResult && text !in operators) {
                ""
            } else {
                state.expression
            }
            state.copy(
                expression = baseExpr + text,
                hasCommittedResult = false,
            )
        }
        recomputeCalculatorPreview()
    }

    fun backspace() {
        _uiState.update { state ->
            val expr = state.expression
            if (expr.isEmpty()) return@update state
            val multiTokens = listOf("d/dx(", "log₁₀(", "log₂(", "logₐ(", "sinh(", "cosh(", "tanh(", "asin(", "acos(", "atan(", "conj(", "prime(", " mod ", "sin(", "cos(", "tan(", "sec(", "csc(", "cot(", "log(", "exp(", "abs(", "arg(", "gcd(", "lcm(", "lim(", "ln(", "Re(", "Im(", "ⁿ√(", "√(", "∛(", "∜(", "Σ(", "Π(", "∏(", "∫(", "φ(", "μ(", "⁻¹")
            val matched = multiTokens.firstOrNull { expr.endsWith(it) }
            val next = if (matched != null) expr.dropLast(matched.length) else expr.dropLast(1)
            state.copy(expression = next, hasCommittedResult = false)
        }
        recomputeCalculatorPreview()
    }

    fun clearAll() {
        _uiState.update {
            it.copy(
                expression = "",
                hasCommittedResult = false,
            )
        }
        recomputeCalculatorPreview()
    }

    fun toggleNegate() {
        _uiState.update { state ->
            val expr = state.expression.trim()
            val next = when {
                expr.isEmpty() -> "−"
                expr.startsWith("−") -> expr.removePrefix("−")
                expr.startsWith("-") -> expr.removePrefix("-")
                else -> "−($expr)"
            }
            state.copy(expression = next, hasCommittedResult = false)
        }
        recomputeCalculatorPreview()
    }

    fun pasteExpression(pastedText: String) {
        val clean = pastedText.trim().replace("\n", " ")
        if (clean.isEmpty()) return
        _uiState.update { state ->
            val base = if (state.hasCommittedResult) "" else state.expression
            state.copy(expression = base + clean, hasCommittedResult = false)
        }
        recomputeCalculatorPreview()
    }

    fun evaluateAndCommit() {
        val state = _uiState.value
        val expr = state.expression.trim()
        if (expr.isEmpty()) return
        val output = evaluator.evaluate(expr, state.activeSystem, state.angleUnit)
        if (!output.isError) {
            val nextExpr = when (output.value) {
                is CalcValue.IntVal, is CalcValue.DecVal -> output.primaryDisplay
                else -> expr
            }
            _uiState.update {
                it.copy(
                    expression = nextExpr,
                    evalOutput = output,
                    hasCommittedResult = true,
                    livePreviews = buildLivePreviews(output.value),
                )
            }
            viewModelScope.launch {
                repository.addHistoryEntry(
                    HistoryEntry(
                        id = System.currentTimeMillis(),
                        expression = expr,
                        result = output.primaryDisplay,
                        decimalResult = output.decimalDisplay,
                        systemLabel = state.activeSystem.label,
                        timestampMs = System.currentTimeMillis(),
                    ),
                )
            }
        } else {
            _uiState.update { it.copy(evalOutput = output) }
        }
    }

    fun loadFromHistory(entry: HistoryEntry, useResult: Boolean = false) {
        _uiState.update {
            it.copy(
                activeTab = AppTab.CALCULATOR,
                expression = if (useResult) entry.result else entry.expression,
                hasCommittedResult = false,
            )
        }
        recomputeCalculatorPreview()
    }

    fun deleteHistoryEntry(id: Long) {
        viewModelScope.launch { repository.deleteHistoryEntry(id) }
    }

    fun clearHistory() {
        viewModelScope.launch { repository.clearHistory() }
    }

    fun updateHistoryQuery(query: String) {
        _uiState.update { it.copy(historyQuery = query) }
    }

    private fun recomputeCalculatorPreview() {
        val state = _uiState.value
        val output = evaluator.evaluate(state.expression, state.activeSystem, state.angleUnit)
        val previews = if (!output.isError) buildLivePreviews(output.value) else emptyList()
        _uiState.update {
            it.copy(
                evalOutput = output,
                livePreviews = previews,
            )
        }
    }

    private fun buildLivePreviews(value: CalcValue): List<LiveBasePreview> {
        val decValue: BigDecimal? = when (value) {
            is CalcValue.IntVal -> BigDecimal(value.value)
            is CalcValue.DecVal -> value.value
            else -> null
        }
        if (decValue == null) return emptyList()
        val systems = listOf(
            NumberSystem.Binary,
            NumberSystem.Octal,
            NumberSystem.Decimal,
            NumberSystem.Hexadecimal,
            NumberSystem.Base36,
            NumberSystem.Bijective(2),
            NumberSystem.BalancedTernary,
            NumberSystem.BaseDel,
        )
        return systems.map { sys ->
            val formatted = converter.formatFromDecimal(decValue, sys, fractionalPrecision = 10)
            LiveBasePreview(
                label = sys.label,
                shortLabel = sys.shortLabel,
                value = formatted,
                system = sys,
            )
        }
    }

    // --- Widget 1: Standard Base Converter (2..36) ---

    fun updateStdInput(input: String) {
        _uiState.update { it.copy(stdInput = input.uppercase()) }
        recomputeStandardConverter()
    }

    fun updateStdFromBase(base: Int) {
        _uiState.update { it.copy(stdFromBase = base.coerceIn(2, 36)) }
        recomputeStandardConverter()
    }

    fun updateStdToBase(base: Int) {
        _uiState.update { it.copy(stdToBase = base.coerceIn(2, 36)) }
        recomputeStandardConverter()
    }

    fun swapStdBases() {
        val s = _uiState.value
        val nextInput = if (s.stdError == null && s.stdOutput.isNotEmpty()) s.stdOutput else s.stdInput
        _uiState.update {
            it.copy(
                stdFromBase = s.stdToBase,
                stdToBase = s.stdFromBase,
                stdInput = nextInput,
            )
        }
        recomputeStandardConverter()
    }

    fun applyStandardExample(input: String, fromBase: Int, toBase: Int) {
        _uiState.update {
            it.copy(
                stdInput = input,
                stdFromBase = fromBase,
                stdToBase = toBase,
            )
        }
        recomputeStandardConverter()
    }

    private fun recomputeStandardConverter() {
        val s = _uiState.value
        if (s.stdInput.trim().isEmpty()) {
            _uiState.update { it.copy(stdOutput = "0", stdDecimalEcho = "0", stdError = null) }
            return
        }
        try {
            val res = converter.convert(
                input = s.stdInput,
                from = NumberSystem.Standard(s.stdFromBase),
                to = NumberSystem.Standard(s.stdToBase),
            )
            _uiState.update {
                it.copy(
                    stdOutput = res.formatted,
                    stdDecimalEcho = res.decimalValue.toPlainString(),
                    stdError = null,
                )
            }
        } catch (e: Exception) {
            _uiState.update {
                it.copy(
                    stdOutput = "—",
                    stdDecimalEcho = "—",
                    stdError = e.message ?: "Invalid base-${s.stdFromBase} input",
                )
            }
        }
    }

    // --- Widget 2: Bijective Base Converter (2..36) ---

    fun updateBijInput(input: String) {
        _uiState.update { it.copy(bijInput = input.uppercase()) }
        recomputeBijectiveConverter()
    }

    fun updateBijFromIsDecimal(isDec: Boolean) {
        _uiState.update { it.copy(bijFromIsDecimal = isDec) }
        recomputeBijectiveConverter()
    }

    fun updateBijFromBase(base: Int) {
        _uiState.update { it.copy(bijFromBase = base.coerceIn(2, 36)) }
        recomputeBijectiveConverter()
    }

    fun updateBijToBase(base: Int) {
        _uiState.update { it.copy(bijToBase = base.coerceIn(2, 36)) }
        recomputeBijectiveConverter()
    }

    fun applyBijectiveExample(decimalInput: String, targetBase: Int) {
        _uiState.update {
            it.copy(
                bijInput = decimalInput,
                bijFromIsDecimal = true,
                bijToBase = targetBase,
            )
        }
        recomputeBijectiveConverter()
    }

    private fun recomputeBijectiveConverter() {
        val s = _uiState.value
        if (s.bijInput.trim().isEmpty()) {
            _uiState.update { it.copy(bijOutput = BaseConverter.BIJECTIVE_ZERO_DISPLAY, bijDecimalEcho = "0", bijError = null) }
            return
        }
        try {
            val fromSys = if (s.bijFromIsDecimal) NumberSystem.Decimal else NumberSystem.Bijective(s.bijFromBase)
            val res = converter.convert(
                input = s.bijInput,
                from = fromSys,
                to = NumberSystem.Bijective(s.bijToBase),
            )
            _uiState.update {
                it.copy(
                    bijOutput = res.formatted,
                    bijDecimalEcho = res.decimalValue.toPlainString(),
                    bijError = null,
                )
            }
        } catch (e: Exception) {
            _uiState.update {
                it.copy(
                    bijOutput = "—",
                    bijDecimalEcho = "—",
                    bijError = e.message ?: "Invalid bijective input",
                )
            }
        }
    }

    // --- Widget 3: Balanced Ternary Converter ---

    fun updateBtInput(input: String) {
        _uiState.update { it.copy(btInput = input.uppercase()) }
        recomputeBalancedTernary()
    }

    fun updateBtDirection(inputIsDecimal: Boolean) {
        _uiState.update { it.copy(btInputIsDecimal = inputIsDecimal) }
        recomputeBalancedTernary()
    }

    fun applyBalancedTernaryExample(decimalInput: String) {
        _uiState.update {
            it.copy(
                btInput = decimalInput,
                btInputIsDecimal = true,
            )
        }
        recomputeBalancedTernary()
    }

    private fun recomputeBalancedTernary() {
        val s = _uiState.value
        if (s.btInput.trim().isEmpty()) {
            _uiState.update { it.copy(btOutput = "0", btDecimalEcho = "0", btTritBreakdown = emptyList(), btError = null) }
            return
        }
        try {
            val fromSys = if (s.btInputIsDecimal) NumberSystem.Decimal else NumberSystem.BalancedTernary
            val toSys = if (s.btInputIsDecimal) NumberSystem.BalancedTernary else NumberSystem.Decimal
            val res = converter.convert(s.btInput, fromSys, toSys)
            val btRepresentation = if (s.btInputIsDecimal) res.formatted else s.btInput.trim().uppercase()
            val breakdown = if (!btRepresentation.contains('.')) {
                val clean = btRepresentation.removePrefix("-").removePrefix("+")
                val len = clean.length
                clean.mapIndexed { idx, ch ->
                    val power = len - 1 - idx
                    val digit = when (ch) {
                        'T' -> -1L
                        '1' -> 1L
                        else -> 0L
                    }
                    val weight = BigInteger.valueOf(3L).pow(power)
                    TritItem(
                        symbol = ch,
                        weightLabel = "3^$power",
                        contribution = weight.multiply(BigInteger.valueOf(digit)),
                    )
                }
            } else emptyList()

            _uiState.update {
                it.copy(
                    btOutput = res.formatted,
                    btDecimalEcho = res.decimalValue.toPlainString(),
                    btTritBreakdown = breakdown,
                    btError = null,
                )
            }
        } catch (e: Exception) {
            _uiState.update {
                it.copy(
                    btOutput = "—",
                    btDecimalEcho = "—",
                    btTritBreakdown = emptyList(),
                    btError = e.message ?: "Invalid balanced ternary input",
                )
            }
        }
    }

    // --- Base DEL Modular Converter ---

    fun updateDelInput(input: String) {
        _uiState.update { it.copy(delInput = input.uppercase()) }
        recomputeBaseDel()
    }

    fun updateDelDirection(isDecimal: Boolean) {
        _uiState.update { it.copy(delInputIsDecimal = isDecimal) }
        recomputeBaseDel()
    }

    fun updateBaseDelSpec(radix: Int, groupSize: Int) {
        val newSpec = _uiState.value.baseDelSpec.copy(
            radix = radix.coerceIn(2, 36),
            groupSize = groupSize.coerceIn(1, 12),
        )
        converter.baseDelCodec = ModularBaseDelCodec(newSpec)
        _uiState.update { it.copy(baseDelSpec = newSpec) }
        recomputeBaseDel()
        recomputeExplorer()
        recomputeTable()
        viewModelScope.launch { repository.setBaseDelSpec(newSpec) }
    }

    private fun recomputeBaseDel() {
        val s = _uiState.value
        if (s.delInput.trim().isEmpty()) {
            _uiState.update { it.copy(delOutput = "0", delError = null) }
            return
        }
        try {
            val fromSys = if (s.delInputIsDecimal) NumberSystem.Decimal else NumberSystem.BaseDel
            val toSys = if (s.delInputIsDecimal) NumberSystem.BaseDel else NumberSystem.Decimal
            val res = converter.convert(s.delInput, fromSys, toSys)
            _uiState.update { it.copy(delOutput = res.formatted, delError = null) }
        } catch (e: Exception) {
            _uiState.update {
                it.copy(
                    delOutput = "—",
                    delError = e.message ?: "Invalid Base DEL input",
                )
            }
        }
    }

    // --- Widget 6: Number System Explorer ---

    fun updateExplorerInput(input: String) {
        _uiState.update { it.copy(explorerInput = input) }
        recomputeExplorer()
    }

    fun updateExplorerBases(stdBase: Int, bijBase: Int) {
        _uiState.update {
            it.copy(
                explorerStdBase = stdBase.coerceIn(2, 36),
                explorerBijBase = bijBase.coerceIn(2, 36),
            )
        }
        recomputeExplorer()
    }

    private fun recomputeExplorer() {
        val s = _uiState.value
        if (s.explorerInput.trim().isEmpty()) {
            _uiState.update { it.copy(explorerError = null, explorerResults = emptyList()) }
            return
        }
        try {
            val dec = converter.parseToDecimal(s.explorerInput, NumberSystem.Decimal)
            val systems = listOf(
                NumberSystem.Binary,
                NumberSystem.Octal,
                NumberSystem.Decimal,
                NumberSystem.Hexadecimal,
                NumberSystem.Standard(s.explorerStdBase),
                NumberSystem.Bijective(s.explorerBijBase),
                NumberSystem.BalancedTernary,
                NumberSystem.BaseDel,
            ).distinctBy { it.shortLabel }
            val results = systems.map { sys ->
                LiveBasePreview(
                    label = sys.label,
                    shortLabel = sys.shortLabel,
                    value = converter.formatFromDecimal(dec, sys),
                    system = sys,
                )
            }
            _uiState.update { it.copy(explorerError = null, explorerResults = results) }
        } catch (e: Exception) {
            _uiState.update {
                it.copy(
                    explorerError = e.message ?: "Enter a valid decimal number",
                    explorerResults = emptyList(),
                )
            }
        }
    }

    // --- Widget 8: Base-to-Base Conversion Table ---

    fun updateTableConfig(start: Int, count: Int, customStdBase: Int, bijectiveBase: Int) {
        _uiState.update {
            it.copy(
                tableStart = start.coerceIn(-10_000, 100_000),
                tableCount = count.coerceIn(4, 40),
                tableCustomStdBase = customStdBase.coerceIn(2, 36),
                tableBijectiveBase = bijectiveBase.coerceIn(2, 36),
            )
        }
        recomputeTable()
    }

    private fun recomputeTable() {
        val s = _uiState.value
        val rows = (0 until s.tableCount).map { offset ->
            val n = BigInteger.valueOf((s.tableStart + offset).toLong())
            ConversionTableRow(
                decimal = n,
                binary = converter.formatFromBigInteger(n, NumberSystem.Binary),
                octal = converter.formatFromBigInteger(n, NumberSystem.Octal),
                hex = converter.formatFromBigInteger(n, NumberSystem.Hexadecimal),
                customStd = converter.formatFromBigInteger(n, NumberSystem.Standard(s.tableCustomStdBase)),
                bijective = converter.formatFromBigInteger(n, NumberSystem.Bijective(s.tableBijectiveBase)),
                balancedTernary = converter.formatFromBigInteger(n, NumberSystem.BalancedTernary),
                baseDel = converter.formatFromBigInteger(n, NumberSystem.BaseDel),
            )
        }
        _uiState.update { it.copy(tableRows = rows) }
    }

    // --- Widget 5: 100+ Mathematical Symbol Keyboard ---

    fun updateSymbolSearch(query: String) {
        val cat = _uiState.value.selectedSymbolCategory
        _uiState.update {
            it.copy(
                symbolQuery = query,
                filteredSymbols = MathSymbolCatalog.search(query, cat),
            )
        }
    }

    fun selectSymbolCategory(category: SymbolCategory?) {
        val query = _uiState.value.symbolQuery
        _uiState.update {
            it.copy(
                selectedSymbolCategory = category,
                filteredSymbols = MathSymbolCatalog.search(query, category),
            )
        }
    }

    fun inspectSymbol(item: MathSymbolItem?) {
        _uiState.update { it.copy(selectedSymbolInfo = item) }
    }

    fun insertSymbolAndOptionallySwitch(item: MathSymbolItem, switchToCalculator: Boolean = false) {
        appendToken(item.insertText)
        if (switchToCalculator) {
            _uiState.update {
                it.copy(
                    activeTab = AppTab.CALCULATOR,
                    isSymbolSheetOpen = false,
                )
            }
        }
    }

    fun trySymbolExample(item: MathSymbolItem) {
        _uiState.update {
            it.copy(
                activeTab = AppTab.CALCULATOR,
                activeSystem = NumberSystem.Decimal,
                expression = item.example,
                hasCommittedResult = false,
                isSymbolSheetOpen = false,
            )
        }
        recomputeCalculatorPreview()
    }
}
