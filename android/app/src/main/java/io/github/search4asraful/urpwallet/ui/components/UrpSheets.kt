package io.github.search4asraful.urpwallet.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.search4asraful.urpwallet.data.model.Tag
import io.github.search4asraful.urpwallet.logic.CurrencyManager
import io.github.search4asraful.urpwallet.ui.theme.LocalUrpColors
import io.github.search4asraful.urpwallet.ui.theme.UrpTextStyles
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArithmeticDialerSheet(
    initialAmount: String,
    currencyCode: String,
    title: String = "Enter Amount",
    subtitle: String? = null,
    confirmLabel: String = "Done",
    allowNegative: Boolean = false,
    onDismiss: () -> Unit,
    onDone: (String) -> Unit
) {
    val colors = LocalUrpColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var expr by remember(initialAmount) {
        val capped = CurrencyManager.capDecimalString(initialAmount)
        mutableStateOf(if (capped == "0.00" || capped == "0.0" || capped == "0") "" else capped)
    }
    val operators = setOf('+', '-', '*', '/')
    val currencySymbol = remember(currencyCode) {
        if (currencyCode.isBlank()) ""
        else if (currencyCode.length == 3 && currencyCode.all { it.isUpperCase() }) {
            CurrencyManager.getCurrencySymbol(currencyCode)
        } else {
            currencyCode
        }
    }

    fun currentNumberSegment(): String {
        val lastOpIdx = expr.indexOfLast { it in operators }
        return if (lastOpIdx >= 0) expr.substring(lastOpIdx + 1) else expr
    }

    fun appendChar(ch: String) {
        val seg = currentNumberSegment()
        if (ch == ".") {
            if (seg.contains(".")) return
            expr = if (seg.isEmpty()) "${expr}0." else "$expr."
            return
        }
        val decIndex = seg.indexOf('.')
        if (decIndex >= 0 && seg.length - decIndex > 2) return
        if (seg == "0") {
            expr = expr.dropLast(1) + ch
            return
        }
        if (expr.length >= 24) return
        expr += ch
    }

    fun appendOperator(op: Char) {
        if (expr.isEmpty()) {
            if (op == '-' && allowNegative) expr = "-"
            return
        }
        val last = expr.last()
        if (last in operators) {
            if (expr.length == 1 && expr[0] == '-') return
            expr = expr.dropLast(1) + op
            return
        }
        if (last == '.') {
            expr = expr.dropLast(1) + op
            return
        }
        if (expr.length >= 24) return
        expr += op
    }

    val liveResult = remember(expr) {
        evaluateAmountExpression(expr, allowNegative = allowNegative)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.cardSurface,
        contentColor = colors.textPrimary,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = { BottomSheetDefaults.DragHandle(color = colors.cardBorder) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colors.cardSurfaceSubtle)
                        .border(1.dp, colors.cardBorder, CircleShape)
                        .clickable { expr = "" }
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(
                        "Clear",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textMuted
                    )
                }
            }

            // Live Expression Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(colors.cardSurfaceSubtle)
                    .border(1.dp, colors.cardBorder, RoundedCornerShape(18.dp))
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val prettyExpr = expr
                    .replace("*", " × ")
                    .replace("/", " ÷ ")
                    .replace("+", " + ")
                    .replace("-", " - ")
                    .ifBlank { "0" }
                Text(
                    text = if (currencySymbol.isNotBlank()) "$currencySymbol $prettyExpr" else prettyExpr,
                    style = UrpTextStyles.amountLarge.copy(fontSize = 20.sp),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (liveResult != null && expr.any { it in operators }) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "= $liveResult",
                        style = UrpTextStyles.amountMedium.copy(fontSize = 16.sp),
                        fontWeight = FontWeight.Bold,
                        color = colors.primary,
                        maxLines = 1
                    )
                }
            }

            // 4x4 Tactile Matte Keypad
            val rows = listOf(
                listOf("7", "8", "9", "÷"),
                listOf("4", "5", "6", "×"),
                listOf("1", "2", "3", "-"),
                listOf(".", "0", "⌫", "+")
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                rows.forEach { rowKeys ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowKeys.forEach { key ->
                            val isOperator = key in listOf("÷", "×", "-", "+")
                            val bg = if (isOperator) {
                                if (colors.isDark) Color(0xFF252C3B) else Color(0xFFE2E8F0)
                            } else {
                                colors.cardSurfaceSubtle
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(bg)
                                    .border(1.dp, colors.cardBorder, RoundedCornerShape(16.dp))
                                    .clickable {
                                        when (key) {
                                            "÷" -> appendOperator('/')
                                            "×" -> appendOperator('*')
                                            "-" -> appendOperator('-')
                                            "+" -> appendOperator('+')
                                            "⌫" -> if (expr.isNotEmpty()) expr = expr.dropLast(1)
                                            else -> appendChar(key)
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (key == "⌫") {
                                    Icon(
                                        Icons.AutoMirrored.Filled.Backspace,
                                        contentDescription = "Backspace",
                                        tint = colors.textPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                } else {
                                    Text(
                                        text = key,
                                        style = UrpTextStyles.amountLarge.copy(fontSize = if (isOperator) 22.sp else 20.sp),
                                        color = colors.textPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Full-width invertedSurface Done pill button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(CircleShape)
                    .background(colors.invertedSurface)
                    .clickable {
                        val finalVal = evaluateAmountExpression(expr, allowNegative = allowNegative) ?: expr
                        onDone(finalVal)
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    confirmLabel,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.onInvertedSurface
                )
            }
        }
    }
}

private enum class CalendarSheetTab { DATE, TIME }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarDateTimeSheet(
    initialIsoDate: String,
    initialTime24: String,
    showTimePicker: Boolean = true,
    startOnTime: Boolean = false,
    onDismiss: () -> Unit,
    onApply: (isoDate: String, time24: String) -> Unit
) {
    val colors = LocalUrpColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val initialDate = remember(initialIsoDate) {
        runCatching { LocalDate.parse(initialIsoDate) }.getOrElse { LocalDate.now() }
    }
    val initialTime = remember(initialTime24) {
        runCatching { LocalTime.parse(initialTime24, DateTimeFormatter.ofPattern("H:mm")) }
            .recoverCatching { LocalTime.parse(initialTime24, DateTimeFormatter.ofPattern("H:mm:ss")) }
            .getOrElse { LocalTime.now() }
    }

    var selectedDate by remember { mutableStateOf(initialDate) }
    var hour24 by remember { mutableIntStateOf(initialTime.hour) }
    var minute by remember { mutableIntStateOf(initialTime.minute) }
    var sheetTab by remember(showTimePicker, startOnTime) {
        mutableStateOf(if (showTimePicker && startOnTime) CalendarSheetTab.TIME else CalendarSheetTab.DATE)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.cardSurface,
        contentColor = colors.textPrimary,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = { BottomSheetDefaults.DragHandle(color = colors.cardBorder) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (showTimePicker) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.cardSurfaceSubtle)
                        .border(1.dp, colors.cardBorder, RoundedCornerShape(14.dp))
                        .padding(3.dp)
                ) {
                    listOf(CalendarSheetTab.DATE to "Date", CalendarSheetTab.TIME to "Time").forEach { (tab, label) ->
                        val active = sheetTab == tab
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) colors.invertedSurface else Color.Transparent)
                                .clickable { sheetTab = tab }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (active) colors.onInvertedSurface else colors.textMuted
                            )
                        }
                    }
                }
            }

            if (sheetTab == CalendarSheetTab.DATE) {
                UrpMonthCalendar(
                    initialMonth = YearMonth.from(selectedDate),
                    selectedStartDate = selectedDate,
                    showTodayButton = true,
                    pagerHeight = 240.dp,
                    onDateTap = { selectedDate = it }
                )
            } else {
                UrpClockTimePicker(
                    hour24 = hour24,
                    minute = minute,
                    onTimeChange = { newHour, newMinute ->
                        hour24 = newHour
                        minute = newMinute
                    }
                )
            }

            // Full-width invertedSurface Apply Date & Time pill button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(CircleShape)
                    .background(colors.invertedSurface)
                    .clickable {
                        val iso = selectedDate.format(DateTimeFormatter.ISO_LOCAL_DATE)
                        val t24 = String.format(Locale.US, "%02d:%02d", hour24, minute)
                        onApply(iso, t24)
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    if (showTimePicker) "Apply Date & Time" else "Apply Date",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.onInvertedSurface
                )
            }
        }
    }
}

data class PickerOption<T>(
    val value: T,
    val title: String,
    val subtitle: String? = null,
    val badgeColor: Color? = null
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> UrpPickerSheet(
    title: String,
    options: List<PickerOption<T>>,
    selectedValue: T?,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalUrpColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.cardSurface,
        contentColor = colors.textPrimary,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = { BottomSheetDefaults.DragHandle(color = colors.cardBorder) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary
            )
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(bottom = 8.dp)
            ) {
                items(options) { opt ->
                    val isSelected = opt.value == selectedValue
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isSelected) colors.cardSurfaceSubtle else Color.Transparent)
                            .border(
                                1.dp,
                                if (isSelected) colors.invertedSurface.copy(alpha = 0.45f) else colors.cardBorder,
                                RoundedCornerShape(14.dp)
                            )
                            .clickable {
                                onSelect(opt.value)
                                onDismiss()
                            }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            if (opt.badgeColor != null) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(opt.badgeColor)
                                )
                            }
                            Column {
                                Text(
                                    opt.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (!opt.subtitle.isNullOrBlank()) {
                                    Text(
                                        opt.subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        if (isSelected) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(colors.invertedSurface),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.Check,
                                    contentDescription = "Selected",
                                    tint = colors.onInvertedSurface,
                                    modifier = Modifier.size(14.dp)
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
fun UrpSelectableChip(
    label: String,
    dotColor: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalUrpColors.current
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(if (selected) dotColor.copy(alpha = 0.18f) else colors.cardSurfaceSubtle)
            .border(1.dp, if (selected) dotColor else colors.cardBorder, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier.size(14.dp),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Icon(
                    Icons.Default.Check,
                    contentDescription = null,
                    tint = dotColor,
                    modifier = Modifier.size(14.dp)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) dotColor else colors.textPrimary
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun UrpTagPickerSheet(
    tags: List<Tag>,
    selectedTagIds: List<String>,
    onToggleTag: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalUrpColors.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.cardSurface,
        contentColor = colors.textPrimary,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = { BottomSheetDefaults.DragHandle(color = colors.cardBorder) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Select Tags", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                TextButton(onClick = onDismiss) {
                    Text("Done", fontWeight = FontWeight.Bold, color = colors.primary)
                }
            }
            if (tags.isEmpty()) {
                Text("No tags created yet.", style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    tags.forEach { tag ->
                        val isSelected = selectedTagIds.contains(tag.id)
                        val dotColor = parseHexColor(tag.color, colors.primary)
                        UrpSelectableChip(
                            label = "#${tag.name}",
                            dotColor = dotColor,
                            selected = isSelected,
                            onClick = { onToggleTag(tag.id) }
                        )
                    }
                }
            }
        }
    }
}
