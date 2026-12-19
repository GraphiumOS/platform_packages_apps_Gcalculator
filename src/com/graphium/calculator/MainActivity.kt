package com.graphium.calculator

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.graphium.calculator.ui.CalcThemeMode
import com.graphium.calculator.ui.CalculatorPrefs
import com.graphium.calculator.ui.GraphiumCalculatorTheme
import com.graphium.calculator.ui.GraphiumCircularIconButton
import com.graphium.calculator.ui.GraphiumExpressiveSwitch
import com.graphium.calculator.ui.GraphiumFilterPill
import com.graphium.calculator.ui.GraphiumSegmentedRow

class MainActivity : AppCompatActivity() {

    private var expression by mutableStateOf("")
    private var result by mutableStateOf("0")
    private var expanded by mutableStateOf(false)
    private var degrees by mutableStateOf(false)
    private var inverse by mutableStateOf(false)
    private var stateError by mutableStateOf(false)
    private var justEvaluated by mutableStateOf(false)

    private var themeMode by mutableStateOf(CalcThemeMode.SYSTEM)
    private var dynamicColor by mutableStateOf(true)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        themeMode = CalculatorPrefs.getThemeMode(this)
        dynamicColor = CalculatorPrefs.isDynamicColor(this)

        savedInstanceState?.let {
            expression = it.getString(KEY_EXPRESSION, "")
            result = it.getString(KEY_RESULT, "0")
            expanded = it.getBoolean(KEY_EXPANDED)
            degrees = it.getBoolean(KEY_DEGREES)
            inverse = it.getBoolean(KEY_INVERSE)
            stateError = it.getBoolean(KEY_ERROR)
            justEvaluated = it.getBoolean(KEY_EVALUATED)
        }

        setContent {
            GraphiumCalculatorTheme(
                themeMode = themeMode,
                dynamicColor = dynamicColor,
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    CalculatorScreen()
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        themeMode = CalculatorPrefs.getThemeMode(this)
        dynamicColor = CalculatorPrefs.isDynamicColor(this)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(KEY_EXPRESSION, expression)
        outState.putString(KEY_RESULT, result)
        outState.putBoolean(KEY_EXPANDED, expanded)
        outState.putBoolean(KEY_DEGREES, degrees)
        outState.putBoolean(KEY_INVERSE, inverse)
        outState.putBoolean(KEY_ERROR, stateError)
        outState.putBoolean(KEY_EVALUATED, justEvaluated)
    }

    // ---- Calculator Input Actions ----

    private fun prepareInput(startNew: Boolean) {
        if (stateError || (justEvaluated && startNew)) {
            expression = ""
            result = "0"
        }
        stateError = false
        justEvaluated = false
    }

    private fun appendToken(token: String) {
        expression += token
        recalculate()
    }

    private fun onDigit(digit: String) {
        prepareInput(startNew = true)
        appendToken(digit)
    }

    private fun onDot() {
        prepareInput(startNew = true)
        if (CalculatorEngine.currentNumberHasDot(expression)) return
        appendToken(if (expression.lastOrNull()?.isDigit() == true) "." else "0.")
    }

    private fun onClear() {
        expression = ""
        result = "0"
        stateError = false
        justEvaluated = false
    }

    private fun onBackspace() {
        if (stateError) {
            prepareInput(startNew = true)
            return
        }
        justEvaluated = false
        if (expression.isEmpty()) return
        val len = CalculatorEngine.FUNCTION_TOKENS.firstOrNull { expression.endsWith(it) }?.length ?: 1
        expression = expression.dropLast(len)
        if (expression.isEmpty()) result = "0" else recalculate()
    }

    private fun onBinaryOperator(op: String) {
        prepareInput(startNew = false)
        val prev = expression.lastOrNull()
        when {
            CalculatorEngine.operandEndsString(expression) -> appendToken(op)
            op == CalculatorEngine.MINUS && (prev == null || prev == '(' || prev in "×÷^") -> appendToken(op)
            prev != null && prev in CalculatorEngine.BINARY_OPERATORS && expression.length > 1 &&
                expression[expression.length - 2] !in CalculatorEngine.BINARY_OPERATORS &&
                expression[expression.length - 2] != '(' -> {
                expression = expression.dropLast(1) + op
                recalculate()
            }
        }
    }

    private fun onPercent() {
        prepareInput(startNew = false)
        if (CalculatorEngine.operandEndsString(expression)) appendToken("%")
    }

    private fun onFactorial() {
        prepareInput(startNew = false)
        if (CalculatorEngine.operandEndsString(expression)) appendToken("!")
    }

    private fun onParentheses() {
        prepareInput(startNew = false)
        val open = expression.count { it == '(' } - expression.count { it == ')' }
        if (open > 0 && CalculatorEngine.operandEndsString(expression)) appendToken(")") else appendToken("(")
    }

    private fun onFunction(normal: String, inverted: String) {
        val postfix = inverse && inverted.startsWith("^")
        prepareInput(startNew = !postfix)
        if (postfix && !CalculatorEngine.operandEndsString(expression)) return
        appendToken(if (inverse) inverted else normal)
    }

    private fun onConstant(sym: String) {
        prepareInput(startNew = true)
        appendToken(sym)
    }

    private fun onEqual() {
        if (stateError || expression.isEmpty()) return
        try {
            val expr = expression
            val formatted = CalculatorEngine.format(CalculatorEngine.evaluate(expr, degrees))
            History.add(this, expr, formatted)
            result = formatted
            expression = formatted
            justEvaluated = true
        } catch (_: Exception) {
            result = getString(R.string.calc_error)
            stateError = true
        }
    }

    private fun recalculate() {
        if (stateError) return
        if (expression.isEmpty()) {
            result = "0"
            return
        }
        try {
            result = CalculatorEngine.format(CalculatorEngine.evaluate(expression, degrees))
        } catch (_: Exception) {
            // Keep last valid preview while typing
        }
    }

    private fun copyToClipboard(value: String) {
        val plain = value.replace(CalculatorEngine.MINUS, "-")
        getSystemService(ClipboardManager::class.java)
            .setPrimaryClip(ClipData.newPlainText(getString(R.string.app_name), plain))
        Toast.makeText(this, getString(R.string.copied, plain), Toast.LENGTH_SHORT).show()
    }

    private fun pasteExpression() {
        val clip = getSystemService(ClipboardManager::class.java).primaryClip
        val pasted = clip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(this)?.toString()
        if (pasted.isNullOrBlank()) {
            Toast.makeText(this, R.string.paste_empty, Toast.LENGTH_SHORT).show()
            return
        }
        val clean = CalculatorEngine.sanitizePasted(pasted)
        if (clean.isEmpty()) {
            Toast.makeText(this, R.string.paste_empty, Toast.LENGTH_SHORT).show()
            return
        }
        prepareInput(startNew = true)
        appendToken(clean)
    }

    // ---- Compose UI ----

    @OptIn(ExperimentalLayoutApi::class)
    @Composable
    private fun CalculatorScreen() {
        val haptics = LocalHapticFeedback.current
        var showHistorySheet by remember { mutableStateOf(false) }
        var showBasesSheet by remember { mutableStateOf(false) }
        var showMoreSheet by remember { mutableStateOf(false) }
        var historyEntries by remember { mutableStateOf<List<History.Entry>>(emptyList()) }

        val exprScroll = rememberScrollState()
        LaunchedEffect(expression) {
            exprScroll.scrollTo(exprScroll.maxValue)
        }

        val exprFontSize = when {
            expression.length > 22 -> 28.sp
            expression.length > 14 -> 36.sp
            else -> 48.sp
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
        ) {
            val isLandscape = maxWidth > maxHeight && maxHeight < 560.dp
            val landscapeExprFontSize = when {
                expression.length > 26 -> 22.sp
                expression.length > 16 -> 26.sp
                else -> 32.sp
            }

            Column(modifier = Modifier.fillMaxSize()) {
                // Expressive Curved Display Surface
                Surface(
                    shape = RoundedCornerShape(
                        bottomStart = if (isLandscape) 24.dp else 32.dp,
                        bottomEnd = if (isLandscape) 24.dp else 32.dp,
                    ),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(
                            when {
                                isLandscape -> 0.31f
                                expanded -> 0.30f
                                else -> 0.36f
                            }
                        ),
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        // Subtle top oceanic/sky gradient wash
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(if (isLandscape) 80.dp else 140.dp)
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.22f),
                                            Color.Transparent,
                                        )
                                    )
                                )
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .statusBarsPadding()
                                .then(if (isLandscape) Modifier.displayCutoutPadding() else Modifier)
                                .padding(
                                    horizontal = 16.dp,
                                    vertical = if (isLandscape) 4.dp else 10.dp,
                                ),
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            val iconSize = if (isLandscape) 32.dp else 38.dp
                            // Top Bar
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    ) {
                                        Text(
                                            text = "Graphium",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(
                                                horizontal = 10.dp,
                                                vertical = if (isLandscape) 3.dp else 5.dp,
                                            ),
                                        )
                                    }
                                    Surface(
                                        onClick = {
                                            degrees = !degrees
                                            recalculate()
                                        },
                                        shape = RoundedCornerShape(50),
                                        color = if (degrees) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                                    ) {
                                        Text(
                                            text = if (degrees) "DEG" else "RAD",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (degrees) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(
                                                horizontal = 10.dp,
                                                vertical = if (isLandscape) 3.dp else 5.dp,
                                            ),
                                        )
                                    }
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    GraphiumCircularIconButton(
                                        icon = Icons.Rounded.History,
                                        contentDescription = "History",
                                        size = iconSize,
                                        onClick = {
                                            historyEntries = History.load(this@MainActivity)
                                            showHistorySheet = true
                                        },
                                    )
                                    GraphiumCircularIconButton(
                                        icon = Icons.Rounded.Straighten,
                                        contentDescription = "Unit Converter",
                                        size = iconSize,
                                        onClick = {
                                            startActivity(Intent(this@MainActivity, ConverterActivity::class.java))
                                        },
                                    )
                                    GraphiumCircularIconButton(
                                        icon = Icons.Rounded.Tag,
                                        contentDescription = "Number Bases",
                                        size = iconSize,
                                        onClick = { showBasesSheet = true },
                                    )
                                    GraphiumCircularIconButton(
                                        icon = Icons.Rounded.MoreVert,
                                        contentDescription = "More",
                                        size = iconSize,
                                        onClick = { showMoreSheet = true },
                                    )
                                }
                            }

                            // Expression & Result Readout
                            if (isLandscape) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.Bottom,
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                ) {
                                    if (result.isNotEmpty()) {
                                        Text(
                                            text = "= $result",
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = if (justEvaluated) FontWeight.Bold else FontWeight.Medium,
                                            color = when {
                                                stateError -> MaterialTheme.colorScheme.error
                                                justEvaluated -> MaterialTheme.colorScheme.primary
                                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .combinedClickable(
                                                    onClick = {},
                                                    onLongClick = { copyToClipboard(result) },
                                                )
                                                .padding(horizontal = 4.dp, vertical = 2.dp),
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .horizontalScroll(exprScroll),
                                        contentAlignment = Alignment.CenterEnd,
                                    ) {
                                        Text(
                                            text = expression.ifEmpty { "0" },
                                            fontSize = landscapeExprFontSize,
                                            lineHeight = landscapeExprFontSize * 1.1f,
                                            fontWeight = FontWeight.Bold,
                                            color = if (expression.isEmpty()) {
                                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            },
                                            maxLines = 1,
                                            textAlign = TextAlign.End,
                                        )
                                    }
                                }
                            } else {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 6.dp, vertical = 6.dp),
                                    horizontalAlignment = Alignment.End,
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(exprScroll),
                                        contentAlignment = Alignment.CenterEnd,
                                    ) {
                                        Text(
                                            text = expression.ifEmpty { "0" },
                                            fontSize = exprFontSize,
                                            lineHeight = exprFontSize * 1.1f,
                                            fontWeight = FontWeight.Bold,
                                            color = if (expression.isEmpty()) {
                                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            },
                                            maxLines = 1,
                                            textAlign = TextAlign.End,
                                        )
                                    }

                                    Text(
                                        text = result,
                                        style = MaterialTheme.typography.headlineMedium,
                                        fontWeight = if (justEvaluated) FontWeight.Bold else FontWeight.Medium,
                                        color = when {
                                            stateError -> MaterialTheme.colorScheme.error
                                            justEvaluated -> MaterialTheme.colorScheme.primary
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .combinedClickable(
                                                onClick = {},
                                                onLongClick = { copyToClipboard(result) },
                                            )
                                            .padding(horizontal = 4.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                // Adaptive Keypad Region
                if (isLandscape) {
                    // Pixel Landscape Layout: Left 3x4 Scientific Pad + Right 4x5 Numeric Pad
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(0.69f)
                            .displayCutoutPadding()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        // Left: 3x4 Full Scientific Pad
                        Column(
                            modifier = Modifier
                                .weight(0.40f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                SciKeyPill(
                                    label = "INV",
                                    active = inverse,
                                    fillHeight = true,
                                    modifier = Modifier.weight(1f).fillMaxHeight(),
                                    onClick = { inverse = !inverse },
                                )
                                SciKeyPill(
                                    label = if (degrees) "DEG" else "RAD",
                                    active = degrees,
                                    fillHeight = true,
                                    modifier = Modifier.weight(1f).fillMaxHeight(),
                                    onClick = {
                                        degrees = !degrees
                                        recalculate()
                                    },
                                )
                                SciKeyPill(
                                    label = if (inverse) "sin⁻¹" else "sin",
                                    fillHeight = true,
                                    modifier = Modifier.weight(1f).fillMaxHeight(),
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onFunction("sin(", "asin(")
                                    },
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                SciKeyPill(
                                    label = if (inverse) "cos⁻¹" else "cos",
                                    fillHeight = true,
                                    modifier = Modifier.weight(1f).fillMaxHeight(),
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onFunction("cos(", "acos(")
                                    },
                                )
                                SciKeyPill(
                                    label = if (inverse) "tan⁻¹" else "tan",
                                    fillHeight = true,
                                    modifier = Modifier.weight(1f).fillMaxHeight(),
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onFunction("tan(", "atan(")
                                    },
                                )
                                SciKeyPill(
                                    label = "π",
                                    fillHeight = true,
                                    modifier = Modifier.weight(1f).fillMaxHeight(),
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onConstant("π")
                                    },
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                SciKeyPill(
                                    label = if (inverse) "eˣ" else "ln",
                                    fillHeight = true,
                                    modifier = Modifier.weight(1f).fillMaxHeight(),
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onFunction("ln(", "e^(")
                                    },
                                )
                                SciKeyPill(
                                    label = if (inverse) "10ˣ" else "log",
                                    fillHeight = true,
                                    modifier = Modifier.weight(1f).fillMaxHeight(),
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onFunction("log(", "10^(")
                                    },
                                )
                                SciKeyPill(
                                    label = "e",
                                    fillHeight = true,
                                    modifier = Modifier.weight(1f).fillMaxHeight(),
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onConstant("e")
                                    },
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                SciKeyPill(
                                    label = if (inverse) "x²" else "√",
                                    fillHeight = true,
                                    modifier = Modifier.weight(1f).fillMaxHeight(),
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onFunction("√(", "^2")
                                    },
                                )
                                SciKeyPill(
                                    label = "^",
                                    fillHeight = true,
                                    modifier = Modifier.weight(1f).fillMaxHeight(),
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onBinaryOperator("^")
                                    },
                                )
                                SciKeyPill(
                                    label = "!",
                                    fillHeight = true,
                                    modifier = Modifier.weight(1f).fillMaxHeight(),
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onFactorial()
                                    },
                                )
                            }
                        }

                        // Right: 4x5 Compact Expressive Numeric Keypad
                        NumericKeypadGrid(
                            compact = true,
                            modifier = Modifier
                                .weight(0.60f)
                                .fillMaxHeight(),
                        )
                    }
                } else {
                    // Portrait Layout: Scientific Strip + 5x4 Expressive Keypad
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(if (expanded) 0.70f else 0.64f)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        // Primary Scientific Quick Row + Expand Toggle
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SciKeyPill(
                                label = if (inverse) "x²" else "√",
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onFunction("√(", "^2")
                                },
                            )
                            SciKeyPill(
                                label = "π",
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onConstant("π")
                                },
                            )
                            SciKeyPill(
                                label = "^",
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onBinaryOperator("^")
                                },
                            )
                            SciKeyPill(
                                label = "!",
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onFactorial()
                                },
                            )
                            GraphiumCircularIconButton(
                                icon = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                                contentDescription = if (expanded) "Collapse scientific" else "Expand scientific",
                                size = 38.dp,
                                containerColor = if (expanded) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = if (expanded) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                onClick = { expanded = !expanded },
                            )
                        }

                        // Expandable Extra Scientific Rows
                        AnimatedVisibility(
                            visible = expanded,
                            enter = expandVertically(spring(dampingRatio = 0.8f)) + fadeIn(),
                            exit = shrinkVertically() + fadeOut(),
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    SciKeyPill(
                                        label = if (degrees) "DEG" else "RAD",
                                        active = degrees,
                                        modifier = Modifier.weight(1f),
                                        onClick = {
                                            degrees = !degrees
                                            recalculate()
                                        },
                                    )
                                    SciKeyPill(
                                        label = if (inverse) "sin⁻¹" else "sin",
                                        modifier = Modifier.weight(1f),
                                        onClick = { onFunction("sin(", "asin(") },
                                    )
                                    SciKeyPill(
                                        label = if (inverse) "cos⁻¹" else "cos",
                                        modifier = Modifier.weight(1f),
                                        onClick = { onFunction("cos(", "acos(") },
                                    )
                                    SciKeyPill(
                                        label = if (inverse) "tan⁻¹" else "tan",
                                        modifier = Modifier.weight(1f),
                                        onClick = { onFunction("tan(", "atan(") },
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    SciKeyPill(
                                        label = "INV",
                                        active = inverse,
                                        modifier = Modifier.weight(1f),
                                        onClick = { inverse = !inverse },
                                    )
                                    SciKeyPill(
                                        label = "e",
                                        modifier = Modifier.weight(1f),
                                        onClick = { onConstant("e") },
                                    )
                                    SciKeyPill(
                                        label = if (inverse) "eˣ" else "ln",
                                        modifier = Modifier.weight(1f),
                                        onClick = { onFunction("ln(", "e^(") },
                                    )
                                    SciKeyPill(
                                        label = if (inverse) "10ˣ" else "log",
                                        modifier = Modifier.weight(1f),
                                        onClick = { onFunction("log(", "10^(") },
                                    )
                                }
                            }
                        }

                        NumericKeypadGrid(
                            compact = false,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                        )
                    }
                }
            }
        }

        // ---- Modal Bottom Sheets ----

        // History Sheet
        if (showHistorySheet) {
            ModalBottomSheet(
                onDismissRequest = { showHistorySheet = false },
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("History", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        if (historyEntries.isNotEmpty()) {
                            FilledTonalButton(
                                onClick = {
                                    History.clear(this@MainActivity)
                                    historyEntries = emptyList()
                                },
                                shape = RoundedCornerShape(50),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            ) {
                                Icon(Icons.Rounded.DeleteSweep, null, modifier = Modifier.size(16.dp))
                                Text(" Clear")
                            }
                        }
                    }

                    if (historyEntries.isEmpty()) {
                        Text(
                            text = getString(R.string.history_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 380.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            itemsIndexed(historyEntries) { idx, entry ->
                                GraphiumSegmentedRow(
                                    title = "= ${entry.result}",
                                    subtitle = entry.expression,
                                    index = idx,
                                    count = historyEntries.size,
                                    onClick = {
                                        stateError = false
                                        justEvaluated = false
                                        expression = entry.expression
                                        recalculate()
                                        showHistorySheet = false
                                    },
                                    onLongClick = { copyToClipboard(entry.result) },
                                    trailingContent = {
                                        IconButton(onClick = { copyToClipboard(entry.result) }) {
                                            Icon(
                                                imageVector = Icons.Rounded.ContentCopy,
                                                contentDescription = "Copy result",
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }

        // Number Bases Sheet
        if (showBasesSheet) {
            val shown = result.replace(CalculatorEngine.MINUS, "-")
            val value = shown.toBigDecimalOrNull()
            val integer = value?.takeIf { it.signum() == 0 || it.stripTrailingZeros().scale() <= 0 }?.toBigInteger()

            ModalBottomSheet(
                onDismissRequest = { showBasesSheet = false },
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text("Number Bases", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    if (integer == null) {
                        Text(
                            text = getString(R.string.bases_not_integer),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        val rows = listOf(
                            "DEC (Base 10)" to integer.toString(10),
                            "HEX (Base 16)" to integer.toString(16).uppercase(),
                            "BIN (Base 2)" to integer.toString(2),
                            "OCT (Base 8)" to integer.toString(8),
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            rows.forEachIndexed { idx, (label, formattedVal) ->
                                GraphiumSegmentedRow(
                                    title = formattedVal,
                                    subtitle = label,
                                    index = idx,
                                    count = rows.size,
                                    onClick = {
                                        copyToClipboard(formattedVal)
                                        showBasesSheet = false
                                    },
                                    trailingContent = {
                                        Icon(
                                            imageVector = Icons.Rounded.ContentCopy,
                                            contentDescription = "Copy",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }

        // More & Appearance Sheet
        if (showMoreSheet) {
            ModalBottomSheet(
                onDismissRequest = { showMoreSheet = false },
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text("Actions & Appearance", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)

                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        GraphiumSegmentedRow(
                            title = "Copy Result",
                            subtitle = result,
                            icon = Icons.Rounded.ContentCopy,
                            index = 0,
                            count = 3,
                            onClick = {
                                copyToClipboard(result)
                                showMoreSheet = false
                            },
                        )
                        GraphiumSegmentedRow(
                            title = "Paste Expression",
                            subtitle = "Insert calculation from clipboard",
                            icon = Icons.Rounded.ContentPaste,
                            index = 1,
                            count = 3,
                            onClick = {
                                pasteExpression()
                                showMoreSheet = false
                            },
                        )
                        GraphiumSegmentedRow(
                            title = "Unit Converter",
                            subtitle = "Length, mass, volume, speed, area, data, temp",
                            icon = Icons.Rounded.Straighten,
                            showChevron = true,
                            index = 2,
                            count = 3,
                            onClick = {
                                showMoreSheet = false
                                startActivity(Intent(this@MainActivity, ConverterActivity::class.java))
                            },
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text("Theme Mode", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                CalcThemeMode.entries.forEach { mode ->
                                    GraphiumFilterPill(
                                        label = mode.label,
                                        selected = themeMode == mode,
                                        onClick = {
                                            themeMode = mode
                                            CalculatorPrefs.setThemeMode(this@MainActivity, mode)
                                        },
                                    )
                                }
                            }
                        }
                    }

                    GraphiumSegmentedRow(
                        title = "Dynamic Wallpaper Color",
                        subtitle = "Off uses Graphium Sky oceanic palette",
                        icon = Icons.Rounded.Palette,
                        index = 0,
                        count = 1,
                        onClick = {
                            dynamicColor = !dynamicColor
                            CalculatorPrefs.setDynamicColor(this@MainActivity, dynamicColor)
                        },
                        trailingContent = {
                            GraphiumExpressiveSwitch(
                                checked = dynamicColor,
                                onCheckedChange = {
                                    dynamicColor = it
                                    CalculatorPrefs.setDynamicColor(this@MainActivity, it)
                                },
                            )
                        },
                    )
                }
            }
        }
    }

    @Composable
    private fun NumericKeypadGrid(
        compact: Boolean,
        modifier: Modifier = Modifier,
    ) {
        val haptics = LocalHapticFeedback.current
        val gap = if (compact) 6.dp else 10.dp
        Column(
            modifier = modifier,
            verticalArrangement = Arrangement.spacedBy(gap),
        ) {
            // Row 1: AC, ( ), %, ÷
            Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.spacedBy(gap),
            ) {
                CalcKey(
                    label = "AC",
                    compact = compact,
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onClear()
                    },
                )
                CalcKey(
                    label = "( )",
                    compact = compact,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onParentheses()
                    },
                )
                CalcKey(
                    label = "%",
                    compact = compact,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onPercent()
                    },
                )
                CalcKey(
                    label = "÷",
                    compact = compact,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onBinaryOperator("÷")
                    },
                )
            }

            // Row 2: 7, 8, 9, ×
            Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.spacedBy(gap),
            ) {
                listOf("7", "8", "9").forEach { d ->
                    CalcKey(
                        label = d,
                        compact = compact,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onDigit(d)
                        },
                    )
                }
                CalcKey(
                    label = "×",
                    compact = compact,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onBinaryOperator("×")
                    },
                )
            }

            // Row 3: 4, 5, 6, −
            Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.spacedBy(gap),
            ) {
                listOf("4", "5", "6").forEach { d ->
                    CalcKey(
                        label = d,
                        compact = compact,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onDigit(d)
                        },
                    )
                }
                CalcKey(
                    label = CalculatorEngine.MINUS,
                    compact = compact,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onBinaryOperator(CalculatorEngine.MINUS)
                    },
                )
            }

            // Row 4: 1, 2, 3, +
            Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.spacedBy(gap),
            ) {
                listOf("1", "2", "3").forEach { d ->
                    CalcKey(
                        label = d,
                        compact = compact,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onDigit(d)
                        },
                    )
                }
                CalcKey(
                    label = "+",
                    compact = compact,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onBinaryOperator("+")
                    },
                )
            }

            // Row 5: 0, ., ⌫, =
            Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.spacedBy(gap),
            ) {
                CalcKey(
                    label = "0",
                    compact = compact,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onDigit("0")
                    },
                )
                CalcKey(
                    label = ".",
                    compact = compact,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onDot()
                    },
                )
                CalcKey(
                    icon = Icons.AutoMirrored.Rounded.Backspace,
                    contentDescription = "Delete",
                    compact = compact,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onBackspace()
                    },
                )
                CalcKey(
                    label = "=",
                    compact = compact,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onEqual()
                    },
                )
            }
        }
    }

    companion object {
        private const val KEY_EXPRESSION = "expression"
        private const val KEY_RESULT = "result"
        private const val KEY_EXPANDED = "expanded"
        private const val KEY_DEGREES = "degrees"
        private const val KEY_INVERSE = "inverse"
        private const val KEY_ERROR = "error"
        private const val KEY_EVALUATED = "evaluated"
    }
}

@Composable
private fun SciKeyPill(
    label: String,
    active: Boolean = false,
    fillHeight: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = if (fillHeight) modifier else modifier.height(38.dp),
        shape = RoundedCornerShape(50),
        color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
        contentColor = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun CalcKey(
    label: String? = null,
    icon: ImageVector? = null,
    contentDescription: String? = null,
    compact: Boolean = false,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val corner by animateDpAsState(
        targetValue = when {
            compact && pressed -> 12.dp
            compact -> 20.dp
            pressed -> 18.dp
            else -> 32.dp
        },
        animationSpec = spring(stiffness = 600f),
        label = "keyCorner",
    )
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(stiffness = 700f),
        label = "keyScale",
    )

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(corner),
        color = containerColor,
        contentColor = contentColor,
        modifier = modifier.scale(scale),
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    modifier = Modifier.size(if (compact) 20.dp else 26.dp),
                )
            } else if (label != null) {
                Text(
                    text = label,
                    fontSize = when {
                        compact && label.length > 2 -> 15.sp
                        compact -> 20.sp
                        label.length > 2 -> 22.sp
                        else -> 28.sp
                    },
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
            }
        }
    }
}
