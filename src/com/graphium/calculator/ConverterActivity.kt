package com.graphium.calculator

import android.content.ClipData
import android.content.ClipboardManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.graphium.calculator.ui.CalculatorPrefs
import com.graphium.calculator.ui.GraphiumCalculatorTheme
import com.graphium.calculator.ui.GraphiumCircularIconButton
import com.graphium.calculator.ui.GraphiumFilterPill
import com.graphium.calculator.ui.GraphiumSegmentedRow
import java.math.BigDecimal
import java.math.MathContext

/** Pixel + Graphium Expressive Compose Unit Converter (length, mass, volume, speed, area, data, temp). */
class ConverterActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val themeMode = CalculatorPrefs.getThemeMode(this)
        val dynamicColor = CalculatorPrefs.isDynamicColor(this)

        setContent {
            GraphiumCalculatorTheme(
                themeMode = themeMode,
                dynamicColor = dynamicColor,
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    ConverterScreen()
                }
            }
        }
    }

    private fun copyValue(value: String) {
        if (value.isBlank()) return
        getSystemService(ClipboardManager::class.java)
            .setPrimaryClip(ClipData.newPlainText(getString(R.string.unit_converter), value))
        Toast.makeText(this, getString(R.string.copied, value), Toast.LENGTH_SHORT).show()
    }

    private fun formatConverted(v: Double): String = runCatching {
        BigDecimal(v).round(MathContext(10)).stripTrailingZeros().toPlainString()
    }.getOrDefault(v.toString())

    @Composable
    private fun ConverterScreen() {
        var categoryIdx by remember { mutableIntStateOf(0) }
        var fromIdx by remember { mutableIntStateOf(0) }
        var toIdx by remember { mutableIntStateOf(1) }
        var inputText by remember { mutableStateOf("1") }
        var pickingUnitFor by remember { mutableStateOf<String?>(null) } // "from" or "to"

        val category = Units.categories[categoryIdx]
        val safeFromIdx = fromIdx.coerceIn(0, category.units.lastIndex)
        val safeToIdx = toIdx.coerceIn(0, category.units.lastIndex)
        val fromUnit = category.units[safeFromIdx]
        val toUnit = category.units[safeToIdx]

        val parsedValue = inputText.trim().toDoubleOrNull()
        val convertedText = remember(category, fromUnit, toUnit, parsedValue) {
            if (parsedValue == null) "" else formatConverted(Units.convert(category, fromUnit, toUnit, parsedValue))
        }

        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.24f),
                                Color.Transparent,
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .displayCutoutPadding()
                    .navigationBarsPadding()
                    .imePadding(),
            ) {
                // Top Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    GraphiumCircularIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        onClick = { finish() },
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Unit Converter",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = category.name,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Text(
                            text = "Graphium",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        )
                    }
                }

                // Category Pills
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    itemsIndexed(Units.categories) { idx, cat ->
                        GraphiumFilterPill(
                            label = cat.name,
                            selected = idx == categoryIdx,
                            onClick = {
                                categoryIdx = idx
                                fromIdx = 0
                                toIdx = if (cat.units.size > 1) 1 else 0
                            },
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // FROM Card + Swap Button + TO Card
                    item(key = "converter_cards") {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            // FROM
                            Surface(
                                shape = RoundedCornerShape(26.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "FROM",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                        FilledTonalButton(
                                            onClick = { pickingUnitFor = "from" },
                                            shape = RoundedCornerShape(50),
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                        ) {
                                            Text(fromUnit.name)
                                            Icon(Icons.Rounded.KeyboardArrowDown, null, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    OutlinedTextField(
                                        value = inputText,
                                        onValueChange = { inputText = it },
                                        placeholder = { Text("Enter value") },
                                        singleLine = true,
                                        textStyle = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        shape = RoundedCornerShape(18.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                                            unfocusedBorderColor = Color.Transparent,
                                        ),
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }

                            // Swap Button
                            GraphiumCircularIconButton(
                                icon = Icons.Rounded.SwapVert,
                                contentDescription = "Swap units",
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                size = 44.dp,
                                onClick = {
                                    val tmp = safeFromIdx
                                    fromIdx = safeToIdx
                                    toIdx = tmp
                                },
                            )

                            // TO
                            Surface(
                                shape = RoundedCornerShape(26.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "TO",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        )
                                        FilledTonalButton(
                                            onClick = { pickingUnitFor = "to" },
                                            shape = RoundedCornerShape(50),
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                        ) {
                                            Text(toUnit.name)
                                            Icon(Icons.Rounded.KeyboardArrowDown, null, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = convertedText.ifEmpty { "—" },
                                            fontSize = 32.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        if (convertedText.isNotEmpty()) {
                                            GraphiumCircularIconButton(
                                                icon = Icons.Rounded.ContentCopy,
                                                contentDescription = "Copy result",
                                                containerColor = MaterialTheme.colorScheme.primary,
                                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                                size = 38.dp,
                                                onClick = { copyValue(convertedText) },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // All Units Quick Reference
                    if (parsedValue != null) {
                        item(key = "all_units_hdr") {
                            Text(
                                text = "ALL ${category.name.uppercase()} UNITS",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                            )
                        }
                        itemsIndexed(category.units) { idx, targetUnit ->
                            val outStr = formatConverted(Units.convert(category, fromUnit, targetUnit, parsedValue))
                            GraphiumSegmentedRow(
                                title = outStr,
                                subtitle = targetUnit.name,
                                selected = idx == safeToIdx,
                                index = idx,
                                count = category.units.size,
                                onClick = { copyValue(outStr) },
                                trailingContent = {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = "Copy",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                },
                            )
                        }
                    }
                }
            }
        }

        // Unit Picker Modal Sheet
        pickingUnitFor?.let { target ->
            val currentSel = if (target == "from") safeFromIdx else safeToIdx
            ModalBottomSheet(
                onDismissRequest = { pickingUnitFor = null },
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = if (target == "from") "Convert From" else "Convert To",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        category.units.forEachIndexed { idx, unit ->
                            val isSel = idx == currentSel
                            GraphiumSegmentedRow(
                                title = unit.name,
                                selected = isSel,
                                trailingContent = if (isSel) {
                                    { Icon(Icons.Rounded.Check, null, tint = MaterialTheme.colorScheme.primary) }
                                } else null,
                                index = idx,
                                count = category.units.size,
                                onClick = {
                                    if (target == "from") fromIdx = idx else toIdx = idx
                                    pickingUnitFor = null
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}
