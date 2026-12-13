package io.github.search4asraful.urpwallet.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.ArrowOutward
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.search4asraful.urpwallet.data.model.TransactionFilter
import io.github.search4asraful.urpwallet.data.model.TransactionType
import io.github.search4asraful.urpwallet.logic.CurrencyManager
import io.github.search4asraful.urpwallet.logic.MetricsCalculator
import io.github.search4asraful.urpwallet.ui.WalletUiState
import io.github.search4asraful.urpwallet.ui.components.PickerOption
import io.github.search4asraful.urpwallet.ui.components.UrpAmountText
import io.github.search4asraful.urpwallet.ui.components.UrpBentoCard
import io.github.search4asraful.urpwallet.ui.components.UrpEmptyState
import io.github.search4asraful.urpwallet.ui.components.UrpPickerSheet
import io.github.search4asraful.urpwallet.ui.components.UrpSectionHeader
import io.github.search4asraful.urpwallet.ui.components.iconForName
import io.github.search4asraful.urpwallet.ui.components.parseHexColor
import io.github.search4asraful.urpwallet.ui.theme.LocalUrpColors
import io.github.search4asraful.urpwallet.ui.theme.UrpTextStyles
import java.time.YearMonth
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

@Composable
fun ReportsScreen(
    state: WalletUiState,
    onMonthChange: (YearMonth) -> Unit,
    onDrillDownToLedger: (TransactionFilter) -> Unit = {}
) {
    val colors = LocalUrpColors.current
    val curr = state.baseCurrency
    val monthTitle = state.reportMonth.format(DateTimeFormatter.ofPattern("MMM yyyy"))
    val currentYm = remember { YearMonth.now(ZoneOffset.UTC) }
    val monthStr = state.reportMonth.toString()
    val monthStart = state.reportMonth.atDay(1).toString()
    val monthEnd = state.reportMonth.atEndOfMonth().toString()

    var selectedAccountId by remember { mutableStateOf<String?>(null) }
    var showAccountSheet by remember { mutableStateOf(false) }

    val selectedAccount = remember(state.accounts, selectedAccountId) {
        state.accounts.firstOrNull { it.id == selectedAccountId }
    }

    val scopedTransactions = remember(state.transactions, selectedAccountId) {
        if (selectedAccountId == null) state.transactions
        else state.transactions.filter {
            it.transaction.accountId == selectedAccountId || it.transaction.toAccountId == selectedAccountId
        }
    }

    val monthCashFlow = remember(scopedTransactions, monthStr, curr) {
        MetricsCalculator.calculateCashFlow(scopedTransactions, monthStr, curr)
    }
    val categoryBreakdown = remember(scopedTransactions, monthStr, curr) {
        MetricsCalculator.calculateCategoryBreakdown(scopedTransactions, monthStr, curr)
    }
    val weeklyFlow = remember(scopedTransactions, state.reportMonth, curr) {
        MetricsCalculator.calculateWeeklyFlow(scopedTransactions, state.reportMonth.year, state.reportMonth.monthValue, curr)
    }
    val monthlyTrends = remember(scopedTransactions, state.reportMonth, curr) {
        MetricsCalculator.calculateMonthlyTrends(scopedTransactions, state.reportMonth.year, state.reportMonth.monthValue, 6, curr)
    }

    val totalExpense = categoryBreakdown.sumOf { it.total }
    val categoryMap = remember(state.categories) { state.categories.associateBy { it.id } }

    // Count items per category for the selected month
    val categoryItemCounts = remember(scopedTransactions, monthStr) {
        scopedTransactions
            .filter { it.transaction.date.startsWith(monthStr) && it.transaction.txType == TransactionType.EXPENSE }
            .groupingBy { it.transaction.categoryId ?: "uncat" }
            .eachCount()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Top Controls: Month Selector Pill + Full-Width Account Switcher Pill
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(colors.cardSurface)
                        .border(1.dp, colors.cardBorder, CircleShape)
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(colors.cardSurfaceSubtle)
                            .clickable { onMonthChange(state.reportMonth.minusMonths(1)) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.ChevronLeft, contentDescription = "Previous month", tint = colors.textPrimary, modifier = Modifier.size(18.dp))
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.clickable {
                            if (state.reportMonth != currentYm) onMonthChange(currentYm)
                        }
                    ) {
                        Text(
                            monthTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                        if (state.reportMonth != currentYm) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(colors.primarySubtle)
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text("Today", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = colors.primary)
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(colors.cardSurfaceSubtle)
                            .clickable { onMonthChange(state.reportMonth.plusMonths(1)) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.ChevronRight, contentDescription = "Next month", tint = colors.textPrimary, modifier = Modifier.size(18.dp))
                    }
                }

                // Full-width Account Switcher Pill
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(colors.cardSurface)
                        .border(1.dp, colors.cardBorder, CircleShape)
                        .clickable { showAccountSheet = true }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(
                                    if (selectedAccount != null) parseHexColor(selectedAccount.color, colors.primary).copy(alpha = 0.16f)
                                    else colors.cardSurfaceSubtle
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (selectedAccount != null) iconForName(selectedAccount.icon) else Icons.Default.AccountBalanceWallet,
                                contentDescription = null,
                                tint = if (selectedAccount != null) parseHexColor(selectedAccount.color, colors.primary) else colors.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Column {
                            Text(
                                selectedAccount?.name ?: "All Accounts",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                selectedAccount?.accountType?.displayName ?: "${state.accounts.count { !it.isArchived }} active accounts",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textMuted
                            )
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        UrpAmountText(
                            amount = selectedAccount?.balance ?: state.netWorth,
                            currency = selectedAccount?.currency ?: curr,
                            style = UrpTextStyles.amountSmall,
                            color = colors.textPrimary
                        )
                        Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // 2. Contrast Analytics Hero Card
        item {
            val heroBg = if (colors.isDark) Color(0xFF181E29) else Color(0xFF0F172A)
            val heroFg = Color(0xFFF8FAFC)
            val heroMuted = Color(0xFF94A3B8)
            val available = (monthCashFlow.income - monthCashFlow.expense).coerceAtLeast(0.0)
            val savingsPct = monthCashFlow.savingsRate.toInt()

            UrpBentoCard(
                cornerRadius = 24.dp,
                containerColor = heroBg,
                borderColor = if (colors.isDark) colors.cardBorder else Color(0xFF1E293B),
                contentPadding = PaddingValues(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            "Monthly Overview",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = heroFg
                        )
                        Text(
                            monthTitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = heroMuted
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.1f))
                            .clickable {
                                onDrillDownToLedger(
                                    TransactionFilter(
                                        accountId = selectedAccountId,
                                        startDate = monthStart,
                                        endDate = monthEnd
                                    )
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.ArrowOutward,
                            contentDescription = "View in Ledger",
                            tint = heroFg,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Left: Category Donut Chart with centered total
                    Box(
                        modifier = Modifier.size(116.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.size(116.dp)) {
                            val strokeW = 14.dp.toPx()
                            if (categoryBreakdown.isEmpty() || totalExpense <= 0.0) {
                                drawArc(
                                    color = Color.White.copy(alpha = 0.1f),
                                    startAngle = 0f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    style = Stroke(width = strokeW)
                                )
                            } else {
                                var startAngle = -90f
                                categoryBreakdown.forEach { cat ->
                                    val sweep = ((cat.total / totalExpense) * 360.0).toFloat()
                                    val segColor = parseHexColor(cat.categoryColor, colors.primary)
                                    drawArc(
                                        color = segColor,
                                        startAngle = startAngle,
                                        sweepAngle = (sweep - 2f).coerceAtLeast(1f),
                                        useCenter = false,
                                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                                    )
                                    startAngle += sweep
                                }
                            }
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Spent", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = heroMuted)
                            UrpAmountText(
                                amount = totalExpense,
                                currency = curr,
                                style = UrpTextStyles.amountSmall.copy(fontSize = 12.sp),
                                color = heroFg
                            )
                        }
                    }

                    // Right: 2x2 Metric Legend (Earned, Spent, Available, Savings)
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            HeroLegendCell(
                                label = "Earned",
                                dotColor = colors.primary,
                                amount = monthCashFlow.income,
                                currency = curr,
                                fg = heroFg,
                                muted = heroMuted,
                                modifier = Modifier.weight(1f)
                            )
                            HeroLegendCell(
                                label = "Spent",
                                dotColor = colors.danger,
                                amount = monthCashFlow.expense,
                                currency = curr,
                                fg = heroFg,
                                muted = heroMuted,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            HeroLegendCell(
                                label = "Available",
                                dotColor = colors.info,
                                amount = available,
                                currency = curr,
                                fg = heroFg,
                                muted = heroMuted,
                                modifier = Modifier.weight(1f)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(colors.purple))
                                    Text("Savings", style = MaterialTheme.typography.labelSmall, color = heroMuted)
                                }
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    "$savingsPct%",
                                    style = UrpTextStyles.amountSmall,
                                    color = heroFg
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Weekly Flow Pill Bar Chart
        item {
            UrpBentoCard(cornerRadius = 24.dp, contentPadding = PaddingValues(18.dp)) {
                Text(
                    "Weekly Spending Flow",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
                Spacer(Modifier.height(14.dp))
                val maxWeekVal = (weeklyFlow.maxOfOrNull { it.expense } ?: 0.0).coerceAtLeast(1.0)
                val peakIndex = weeklyFlow.indices.maxByOrNull { weeklyFlow[it].expense } ?: -1

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(144.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    weeklyFlow.forEachIndexed { idx, day ->
                        val isPeak = idx == peakIndex && day.expense > 0.0
                        val ratio = (day.expense / maxWeekVal).toFloat().coerceIn(0.12f, 1f)
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom
                        ) {
                            if (isPeak) {
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(colors.primarySubtle)
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    UrpAmountText(
                                        amount = day.expense,
                                        currency = curr,
                                        style = UrpTextStyles.amountSmall.copy(fontSize = 9.sp),
                                        color = colors.primary
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                            }
                            Box(
                                modifier = Modifier
                                    .width(26.dp)
                                    .height((92.dp * ratio).coerceAtLeast(18.dp))
                                    .clip(CircleShape)
                                    .background(if (isPeak) colors.invertedSurface else colors.cardSurfaceSubtle)
                                    .border(1.dp, if (isPeak) colors.invertedSurface else colors.cardBorder, CircleShape)
                                    .padding(top = 5.dp),
                                contentAlignment = Alignment.TopCenter
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(5.dp)
                                        .clip(CircleShape)
                                        .background(if (isPeak) colors.onInvertedSurface else colors.textMuted.copy(alpha = 0.4f))
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                day.label.take(3),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isPeak) FontWeight.Bold else FontWeight.Medium,
                                color = if (isPeak) colors.textPrimary else colors.textMuted
                            )
                        }
                    }
                }
            }
        }

        // 4. 6-Month Trend Comparison
        if (monthlyTrends.isNotEmpty()) {
            item {
                val maxTrend = monthlyTrends.maxOfOrNull { maxOf(it.income, it.expense) }?.coerceAtLeast(1.0) ?: 1.0
                UrpBentoCard(cornerRadius = 24.dp, contentPadding = PaddingValues(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "6-Month Trend",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(colors.primary))
                                Text("In", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(colors.danger))
                                Text("Out", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        monthlyTrends.forEach { m ->
                            val inRatio = (m.income / maxTrend).toFloat().coerceIn(0.06f, 1f)
                            val outRatio = (m.expense / maxTrend).toFloat().coerceIn(0.06f, 1f)
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    verticalAlignment = Alignment.Bottom
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(8.dp)
                                            .height((78.dp * inRatio).coerceAtLeast(6.dp))
                                            .clip(CircleShape)
                                            .background(colors.primary)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .width(8.dp)
                                            .height((78.dp * outRatio).coerceAtLeast(6.dp))
                                            .clip(CircleShape)
                                            .background(colors.danger)
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    m.monthName.take(3),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textMuted,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // 5. 2-Column Category Breakdown Grid
        item {
            UrpSectionHeader(
                title = "Category Breakdown",
                actionLabel = if (categoryBreakdown.isNotEmpty()) "${categoryBreakdown.size} categories" else null
            )
        }

        if (categoryBreakdown.isEmpty()) {
            item {
                UrpEmptyState(
                    icon = Icons.Default.BarChart,
                    title = "No spending data",
                    subtitle = "No expenses recorded for $monthTitle."
                )
            }
        } else {
            items(categoryBreakdown.chunked(2).size) { rowIdx ->
                val rowCats = categoryBreakdown.chunked(2)[rowIdx]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    rowCats.forEach { cat ->
                        val catObj = categoryMap[cat.categoryId]
                        val tint = parseHexColor(cat.categoryColor, colors.primary)
                        val count = categoryItemCounts[cat.categoryId ?: "uncat"] ?: 0
                        UrpBentoCard(
                            modifier = Modifier.weight(1f),
                            cornerRadius = 18.dp,
                            contentPadding = PaddingValues(14.dp),
                            onClick = {
                                onDrillDownToLedger(
                                    TransactionFilter(
                                        txType = TransactionType.EXPENSE,
                                        accountId = selectedAccountId,
                                        categoryId = cat.categoryId,
                                        startDate = monthStart,
                                        endDate = monthEnd
                                    )
                                )
                            }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(tint.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = iconForName(catObj?.icon),
                                        contentDescription = null,
                                        tint = tint,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(colors.cardSurfaceSubtle)
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        "$count items",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = colors.textMuted
                                    )
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            Text(
                                cat.categoryName,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(2.dp))
                            UrpAmountText(
                                amount = cat.total,
                                currency = curr,
                                style = UrpTextStyles.amountMedium,
                                color = colors.textPrimary
                            )
                        }
                    }
                    if (rowCats.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }

    if (showAccountSheet) {
        UrpPickerSheet(
            title = "Filter Reports by Account",
            options = listOf(PickerOption<String?>(null, "All Accounts", "Combined net cash flow")) +
                state.accounts.filter { !it.isArchived }.map { acc ->
                    PickerOption<String?>(
                        value = acc.id,
                        title = acc.name,
                        subtitle = "${acc.accountType.displayName} • ${CurrencyManager.formatCurrency(acc.balance, acc.currency, false)}",
                        badgeColor = parseHexColor(acc.color, colors.primary)
                    )
                },
            selectedValue = selectedAccountId,
            onSelect = { selectedAccountId = it },
            onDismiss = { showAccountSheet = false }
        )
    }
}

@Composable
private fun HeroLegendCell(
    label: String,
    dotColor: Color,
    amount: Double,
    currency: String,
    fg: Color,
    muted: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(dotColor))
            Text(label, style = MaterialTheme.typography.labelSmall, color = muted)
        }
        Spacer(Modifier.height(2.dp))
        UrpAmountText(
            amount = amount,
            currency = currency,
            style = UrpTextStyles.amountSmall,
            color = fg
        )
    }
}
