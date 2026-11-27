package com.example.diabetescalculator

import androidx.compose.foundation.isSystemInDarkTheme
import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bloodtype
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Калькулятор Диабетика
 *
 * Расчёты:
 *  1. Хлебные единицы (ХЕ)  = углеводы (г) / граммов углеводов в 1 ХЕ (обычно 12 г)
 *  2. Доза инсулина (ед)    = ХЕ * количество единиц инсулина на 1 ХЕ
 *
 * Настройки (граммы в 1 ХЕ и инсулин на 1 ХЕ) сохраняются на устройстве.
 */
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences("diabetes_calc", Context.MODE_PRIVATE)
        val savedCarbsPerXE = prefs.getFloat(KEY_CARBS_PER_XE, 12f)
        val savedInsulinPerXE = prefs.getFloat(KEY_INSULIN_PER_XE, 1f)

        setContent {
            MaterialTheme(colorScheme = appColorScheme()) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    CalculatorScreen(
                        initialCarbsPerXE = savedCarbsPerXE,
                        initialInsulinPerXE = savedInsulinPerXE,
                        onSaveSettings = { carbsPerXE, insulinPerXE ->
                            prefs.edit()
                                .putFloat(KEY_CARBS_PER_XE, carbsPerXE)
                                .putFloat(KEY_INSULIN_PER_XE, insulinPerXE)
                                .apply()
                        }
                    )
                }
            }
        }
    }

    private companion object {
        const val KEY_CARBS_PER_XE = "carbs_per_xe"
        const val KEY_INSULIN_PER_XE = "insulin_per_xe"
    }
}

// ---------------------------------------------------------------------------
// Расчётная логика
// ---------------------------------------------------------------------------

/** Расчёт хлебных единиц: углеводы в граммах / граммов углеводов в 1 ХЕ. */
fun calcBreadUnits(carbsGrams: Double, carbsPerXE: Double): Double =
    carbsGrams / carbsPerXE

/** Расчёт дозы инсулина: ХЕ * единиц инсулина на 1 ХЕ. */
fun calcInsulinDose(breadUnits: Double, insulinPerXE: Double): Double =
    breadUnits * insulinPerXE

/** Безопасный разбор числа: принимает и точку, и запятую ("12,5" и "12.5"). */
fun parseNumber(text: String): Double? =
    text.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it >= 0 }

/** Форматирование без лишних нулей: 1.0 -> "1", 1.5 -> "1,5". */
fun formatResult(value: Double): String {
    val rounded = Math.round(value * 10.0) / 10.0
    return if (rounded == rounded.toLong().toDouble()) {
        rounded.toLong().toString()
    } else {
        String.format(java.util.Locale.US, "%.1f", rounded).replace('.', ',')
    }
}

// ---------------------------------------------------------------------------
// Цветовая схема
// ---------------------------------------------------------------------------

private fun appColorScheme() = lightColorScheme(
    primary = Color(0xFF2E7D32),        // зелёный — медицинская тема
    onPrimary = Color.White,
    primaryContainer = Color(0xFFB9F0B4),
    onPrimaryContainer = Color(0xFF00210A),
    secondary = Color(0xFF1565C0),      // синий для инсулина
    secondaryContainer = Color(0xFFD3E4FF),
    onSecondaryContainer = Color(0xFF001C38),
    surface = Color(0xFFFCFDF6),
    background = Color(0xFFFCFDF6)
)

// ---------------------------------------------------------------------------
// Экран калькулятора
// ---------------------------------------------------------------------------

@Composable
fun CalculatorScreen(
    initialCarbsPerXE: Float,
    initialInsulinPerXE: Float,
    onSaveSettings: (Float, Float) -> Unit
) {
    var carbsText by remember { mutableStateOf("") }
    var carbsPerXEText by remember { mutableStateOf(formatResult(initialCarbsPerXE.toDouble())) }
    var insulinPerXEText by remember { mutableStateOf(formatResult(initialInsulinPerXE.toDouble())) }

    val carbs = parseNumber(carbsText)
    val carbsPerXE = parseNumber(carbsPerXEText) ?: 12.0
    val insulinPerXE = parseNumber(insulinPerXEText) ?: 1.0

    // Сохраняем настройки при каждом изменении
    androidx.compose.runtime.LaunchedEffect(carbsPerXEText, insulinPerXEText) {
        val c = parseNumber(carbsPerXEText) ?: return@LaunchedEffect
        val i = parseNumber(insulinPerXEText) ?: return@LaunchedEffect
        onSaveSettings(c.toFloat(), i.toFloat())
    }

    val breadUnits = carbs?.let { calcBreadUnits(it, carbsPerXE) }
    val insulinDose = breadUnits?.let { calcInsulinDose(it, insulinPerXE) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Калькулятор Диабетика",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center
        )

        // ---- Ввод углеводов ------------------------------------------------
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Bloodtype,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Углеводы в порции",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                OutlinedTextField(
                    value = carbsText,
                    onValueChange = { carbsText = it },
                    label = { Text("Углеводы, грамм") },
                    placeholder = { Text("например, 60") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // ---- Результаты ----------------------------------------------------
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ResultCard(
                modifier = Modifier.weight(1f),
                icon = Icons.Default.Insights,
                title = "Хлебные единицы",
                value = breadUnits?.let { formatResult(it) } ?: "—",
                unit = "ХЕ",
                container = MaterialTheme.colorScheme.primaryContainer
            )
            ResultCard(
                modifier = Modifier.weight(1f),
                icon = Icons.Default.Medication,
                title = "Доза инсулина",
                value = insulinDose?.let { formatResult(it) } ?: "—",
                unit = "ед",
                container = MaterialTheme.colorScheme.secondaryContainer
            )
        }

        // ---- Настройки -----------------------------------------------------
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Settings,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Настройки", style = MaterialTheme.typography.titleMedium)
                }
                OutlinedTextField(
                    value = carbsPerXEText,
                    onValueChange = { carbsPerXEText = it },
                    label = { Text("Грамм углеводов в 1 ХЕ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = insulinPerXEText,
                    onValueChange = { insulinPerXEText = it },
                    label = { Text("Единиц инсулина на 1 ХЕ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "Подберите коэффициенты вместе с врачом. " +
                            "Настройки сохраняются автоматически.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(8.dp))
    }
}

@Composable
fun ResultCard(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    title: String,
    value: String,
    unit: String,
    container: Color
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = container)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(24.dp))
            Text(
                title,
                style = MaterialTheme.typography.labelMedium,
                textAlign = TextAlign.Center
            )
            Text(
                value,
                fontSize = 32.sp,
                style = MaterialTheme.typography.headlineMedium
            )
            Text(
                unit,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
