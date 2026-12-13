package io.github.search4asraful.urpwallet.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.search4asraful.urpwallet.data.model.BillWithDetails
import io.github.search4asraful.urpwallet.data.model.TransactionType
import io.github.search4asraful.urpwallet.data.model.TransactionWithDetails
import io.github.search4asraful.urpwallet.data.repository.BillRepository
import io.github.search4asraful.urpwallet.logic.CurrencyManager
import io.github.search4asraful.urpwallet.logic.DateFormatUtils
import io.github.search4asraful.urpwallet.ui.WalletUiState
import io.github.search4asraful.urpwallet.ui.components.ConfirmPayBillDialog
import io.github.search4asraful.urpwallet.ui.components.ConfirmSettleOverdueDialog
import io.github.search4asraful.urpwallet.ui.components.StatusPill
import io.github.search4asraful.urpwallet.ui.components.UrpAmountText
import io.github.search4asraful.urpwallet.ui.components.UrpBentoCard
import io.github.search4asraful.urpwallet.ui.components.UrpEmptyState
import io.github.search4asraful.urpwallet.ui.components.UrpProgressBar
import io.github.search4asraful.urpwallet.ui.components.UrpSectionHeader
import io.github.search4asraful.urpwallet.ui.components.iconForName
import io.github.search4asraful.urpwallet.ui.components.parseHexColor
import io.github.search4asraful.urpwallet.ui.theme.LocalUrpColors
import io.github.search4asraful.urpwallet.ui.theme.UrpTextStyles
import java.time.LocalDate

@Composable
fun DashboardScreen(
    state: WalletUiState,
    onQuickAddTransaction: (TransactionType) -> Unit,
    onEditTransaction: (TransactionWithDetails) -> Unit,
    onNavigateToTransactions: () -> Unit,
    onNavigateToBills: () -> Unit,
    onNavigateToBudgets: () -> Unit,
    onPayBill: (String) -> Unit,
    onSettleOverdue: (String) -> Unit = onPayBill,
    onSeedDemo: () -> Unit
) {
    val colors = LocalUrpColors.current
    val curr = state.baseCurrency
    var payingBill by remember { mutableStateOf<BillWithDetails?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (state.accounts.isEmpty() && state.transactions.isEmpty()) {
            item {
                UrpBentoCard(cornerRadius = 24.dp) {
                    Text(
                        "Welcome to UrpWallet",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Your ledger is currently empty. Add an account or load sample demo data to explore all features.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textMuted
                    )
                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = onSeedDemo,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.invertedSurface,
                            contentColor = colors.onInvertedSurface
                        )
                    ) {
                        Text("Load Demo Data", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 1. Net Worth Hero Card with sparkline & delta pill
        item {
            val monthlyNet = state.cashFlow.income - state.cashFlow.expense
            val isPositiveDelta = monthlyNet >= 0
            val sparkPoints = remember(state.monthlyTrends) {
                if (state.monthlyTrends.isEmpty()) listOf(0.4f, 0.45f, 0.42f, 0.5f, 0.55f, 0.6f)
                else {
                    val nets = state.monthlyTrends.map { it.income - it.expense }
                    val min = nets.minOrNull() ?: 0.0
                    val max = nets.maxOrNull() ?: 1.0
                    val span = (max - min).takeIf { it > 0.0 } ?: 1.0
                    nets.map { ((it - min) / span).toFloat().coerceIn(0.1f, 0.95f) }
                }
            }

            UrpBentoCard(
                cornerRadius = 24.dp,
                subtleGradient = true,
                contentPadding = PaddingValues(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Total Net Worth",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textMuted
                    )
                    StatusPill(
                        text = if (isPositiveDelta) "+${state.cashFlow.savingsRate.toInt()}% saved" else "Deficit",
                        textColor = if (isPositiveDelta) colors.primary else colors.danger,
                        backgroundColor = if (isPositiveDelta) colors.primarySubtle else colors.dangerSubtle
                    )
                }

                Spacer(Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    UrpAmountText(
                        amount = state.netWorth,
                        currency = curr,
                        style = UrpTextStyles.amountHero,
                        color = colors.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(12.dp))
                    // Thin sparkline trend
                    val lineColor = if (isPositiveDelta) colors.primary else colors.danger
                    Canvas(modifier = Modifier.width(72.dp).height(28.dp)) {
                        if (sparkPoints.size >= 2) {
                            val stepX = size.width / (sparkPoints.size - 1)
                            val path = Path()
                            sparkPoints.forEachIndexed { idx, v ->
                                val x = idx * stepX
                                val y = size.height * (1f - v)
                                if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                            }
                            drawPath(
                                path = path,
                                color = lineColor,
                                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = colors.cardBorder)
                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(colors.primary))
                        Text("Assets", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                        UrpAmountText(
                            amount = state.totalAssets,
                            currency = curr,
                            style = UrpTextStyles.amountSmall,
                            color = colors.textPrimary
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(colors.danger))
                        Text("Debt", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                        UrpAmountText(
                            amount = state.totalLiabilities,
                            currency = curr,
                            style = UrpTextStyles.amountSmall,
                            color = colors.textPrimary
                        )
                    }
                }
            }
        }

        // 2. 4-Tile Quick-Action Strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionTile(
                    icon = Icons.Default.ArrowUpward,
                    label = "Expense",
                    tint = colors.danger,
                    bg = colors.dangerSubtle,
                    onClick = { onQuickAddTransaction(TransactionType.EXPENSE) },
                    modifier = Modifier.weight(1f)
                )
                QuickActionTile(
                    icon = Icons.Default.ArrowDownward,
                    label = "Income",
                    tint = colors.primary,
                    bg = colors.primarySubtle,
                    onClick = { onQuickAddTransaction(TransactionType.INCOME) },
                    modifier = Modifier.weight(1f)
                )
                QuickActionTile(
                    icon = Icons.Default.SwapHoriz,
                    label = "Transfer",
                    tint = colors.info,
                    bg = colors.infoSubtle,
                    onClick = { onQuickAddTransaction(TransactionType.TRANSFER) },
                    modifier = Modifier.weight(1f)
                )
                QuickActionTile(
                    icon = Icons.Default.EventRepeat,
                    label = "Bills",
                    tint = colors.purple,
                    bg = colors.purple.copy(alpha = 0.14f),
                    onClick = onNavigateToBills,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 3. 2-Column Bento Metric Grid: Daily Safe-to-Spend & Monthly Flow
        item {
            val sts = state.safeToSpend
            val stsProgress = if (sts.totalBudgeted > 0.0) (sts.totalSpent / sts.totalBudgeted).toFloat().coerceIn(0f, 1f) else 0f
            val flowRatio = if (state.cashFlow.income > 0.0) {
                (state.cashFlow.expense / state.cashFlow.income).toFloat().coerceIn(0f, 1f)
            } else if (state.cashFlow.expense > 0.0) 1f else 0f

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Left Tile: Daily Safe-to-Spend
                UrpBentoCard(
                    modifier = Modifier.weight(1f),
                    cornerRadius = 18.dp,
                    contentPadding = PaddingValues(14.dp),
                    onClick = onNavigateToBudgets
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Safe-to-Spend",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            if (sts.isOverBudget) "Over" else "${sts.daysLeftInMonth}d",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (sts.isOverBudget) colors.danger else colors.primary
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    UrpAmountText(
                        amount = sts.dailySafeToSpend,
                        currency = curr,
                        style = UrpTextStyles.amountLarge.copy(fontSize = 19.sp),
                        color = if (sts.isOverBudget) colors.danger else colors.textPrimary
                    )
                    Spacer(Modifier.height(10.dp))
                    UrpProgressBar(
                        progress = stsProgress,
                        color = if (sts.isOverBudget) colors.danger else colors.primary
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        if (sts.totalBudgeted > 0) "Daily limit" else "No budgets set",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted
                    )
                }

                // Right Tile: Monthly Flow with minimal circular progress ring
                UrpBentoCard(
                    modifier = Modifier.weight(1f),
                    cornerRadius = 18.dp,
                    contentPadding = PaddingValues(14.dp),
                    onClick = onNavigateToTransactions
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Monthly Flow",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textMuted
                        )
                        val trackColor = colors.cardSurfaceSubtle
                        val ringColor = if (flowRatio > 0.9f) colors.danger else colors.primary
                        Canvas(modifier = Modifier.size(22.dp)) {
                            val strokeW = 3.dp.toPx()
                            drawArc(
                                color = trackColor,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = strokeW)
                            )
                            drawArc(
                                color = ringColor,
                                startAngle = -90f,
                                sweepAngle = 360f * flowRatio,
                                useCenter = false,
                                style = Stroke(width = strokeW, cap = StrokeCap.Round)
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    UrpAmountText(
                        amount = state.cashFlow.income,
                        currency = curr,
                        prefix = "+",
                        style = UrpTextStyles.amountMedium,
                        color = colors.primary
                    )
                    Spacer(Modifier.height(4.dp))
                    UrpAmountText(
                        amount = state.cashFlow.expense,
                        currency = curr,
                        prefix = "-",
                        style = UrpTextStyles.amountMedium,
                        color = colors.danger
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "In vs Out",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted
                    )
                }
            }
        }

        // 4. Upcoming & Overdue Bills
        val activeBills = state.bills.filter { it.bill.isActive }.take(3)
        if (activeBills.isNotEmpty()) {
            item {
                UrpSectionHeader(
                    title = "Upcoming Bills",
                    showArrowButton = true,
                    onAction = onNavigateToBills
                )
            }
            item {
                val todayIso = LocalDate.now().toString()
                UrpBentoCard(cornerRadius = 24.dp, contentPadding = PaddingValues(0.dp)) {
                    activeBills.forEachIndexed { idx, item ->
                        val isOverdue = item.bill.nextDate < todayIso
                        val billCurr = item.bill.currency?.takeIf { it.isNotBlank() } ?: item.accountCurrency ?: curr
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { payingBill = item }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    item.bill.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "${if (isOverdue) "Overdue" else "Due"} ${DateFormatUtils.formatDate(item.bill.nextDate, state.dateFormat)} • ${item.bill.frequency.displayName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isOverdue) colors.danger else colors.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                UrpAmountText(
                                    amount = item.bill.amount,
                                    currency = billCurr,
                                    style = UrpTextStyles.amountSmall,
                                    color = if (item.bill.billType == TransactionType.INCOME) colors.primary else colors.textPrimary
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (isOverdue) colors.dangerSubtle else colors.invertedSurface)
                                        .clickable { payingBill = item }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = if (isOverdue) "Settle" else "Pay",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isOverdue) colors.danger else colors.onInvertedSurface
                                    )
                                }
                            }
                        }
                        if (idx < activeBills.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                color = colors.cardBorder
                            )
                        }
                    }
                }
            }
        }

        // 5. Budget Progress Preview
        val topBudgets = state.budgets.take(3)
        if (topBudgets.isNotEmpty()) {
            item {
                UrpSectionHeader(
                    title = "Budgets",
                    showArrowButton = true,
                    onAction = onNavigateToBudgets
                )
            }
            item {
                UrpBentoCard(
                    cornerRadius = 24.dp,
                    contentPadding = PaddingValues(16.dp),
                    onClick = onNavigateToBudgets
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        topBudgets.forEach { b ->
                            val pct = (b.spentPercentage / 100.0).toFloat()
                            val barColor = when {
                                pct >= 1f -> colors.danger
                                pct >= 0.8f -> colors.warning
                                else -> colors.primary
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        b.budget.name,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    val budgetCurr = b.budget.currency?.takeIf { it.isNotBlank() } ?: curr
                                    val displaySpent = CurrencyManager.convertCurrency(b.spent, budgetCurr, curr)
                                    val displayBudget = CurrencyManager.convertCurrency(b.budget.amount, budgetCurr, curr)
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        UrpAmountText(
                                            amount = displaySpent,
                                            currency = curr,
                                            style = UrpTextStyles.amountSmall,
                                            color = barColor
                                        )
                                        Text("/", style = UrpTextStyles.amountSmall, color = colors.textMuted)
                                        UrpAmountText(
                                            amount = displayBudget,
                                            currency = curr,
                                            style = UrpTextStyles.amountSmall,
                                            color = colors.textMuted
                                        )
                                    }
                                }
                                UrpProgressBar(progress = pct, color = barColor)
                            }
                        }
                    }
                }
            }
        }

        // 6. Recent Transactions
        item {
            UrpSectionHeader(
                title = "Recent Activity",
                actionLabel = "See all",
                onAction = onNavigateToTransactions
            )
        }

        val recentTxs = state.transactions.take(6)
        if (recentTxs.isEmpty()) {
            item {
                UrpEmptyState(
                    icon = Icons.AutoMirrored.Filled.ReceiptLong,
                    title = "No transactions yet",
                    subtitle = "Tap Expense or Income above to record your first entry.",
                    ctaLabel = "Add Expense",
                    onCtaClick = { onQuickAddTransaction(TransactionType.EXPENSE) }
                )
            }
        } else {
            item {
                UrpBentoCard(cornerRadius = 24.dp, contentPadding = PaddingValues(0.dp)) {
                    recentTxs.forEachIndexed { idx, item ->
                        val tx = item.transaction
                        val iconTint = parseHexColor(item.categoryColor, colors.primary)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onEditTransaction(item) }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(iconTint.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (tx.txType == TransactionType.TRANSFER) Icons.Default.SwapHoriz else iconForName(item.categoryIcon),
                                    contentDescription = null,
                                    tint = iconTint,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    tx.payee?.takeIf { it.isNotBlank() } ?: item.categoryName ?: tx.txType.displayName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "${DateFormatUtils.formatDate(tx.date, state.dateFormat)} • ${item.accountName ?: ""}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            val amountColor = when (tx.txType) {
                                TransactionType.INCOME -> colors.primary
                                TransactionType.EXPENSE -> colors.danger
                                TransactionType.TRANSFER -> colors.info
                            }
                            val prefix = when (tx.txType) {
                                TransactionType.INCOME -> "+"
                                TransactionType.EXPENSE -> "-"
                                TransactionType.TRANSFER -> ""
                            }
                            UrpAmountText(
                                amount = tx.amount,
                                currency = tx.currency,
                                prefix = prefix,
                                style = UrpTextStyles.amountMedium,
                                color = amountColor
                            )
                        }
                        if (idx < recentTxs.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                color = colors.cardBorder
                            )
                        }
                    }
                }
            }
        }
    }

    payingBill?.let { item ->
        val billCurr = item.bill.currency?.takeIf { it.isNotBlank() } ?: item.accountCurrency ?: curr
        val dueDates = remember(item.bill) {
            BillRepository.computeDueOccurrences(item.bill)
        }
        if (dueDates.size > 1) {
            val nextAfter = BillRepository.calculateNextDate(dueDates.last(), item.bill.frequency)
            ConfirmSettleOverdueDialog(
                billName = item.bill.name,
                billTypeLabel = item.bill.billType.displayName.lowercase(),
                singleFormattedAmount = CurrencyManager.formatCurrency(item.bill.amount, billCurr, false),
                totalFormattedAmount = CurrencyManager.formatCurrency(item.bill.amount * dueDates.size, billCurr, false),
                dueDates = dueDates,
                scheduleTime = item.bill.nextTime,
                dateFormat = state.dateFormat,
                nextDateAfterSettle = nextAfter,
                onSettleAll = {
                    onSettleOverdue(item.bill.id)
                    payingBill = null
                },
                onDismiss = { payingBill = null }
            )
        } else {
            val schedLabel = buildString {
                append(DateFormatUtils.formatDate(item.bill.nextDate, state.dateFormat))
                item.bill.nextTime?.takeIf { it.isNotBlank() }?.let {
                    append(" • ")
                    append(DateFormatUtils.formatTime12h(it))
                }
            }
            ConfirmPayBillDialog(
                billName = item.bill.name,
                billTypeLabel = item.bill.billType.displayName.lowercase(),
                formattedAmount = CurrencyManager.formatCurrency(item.bill.amount, billCurr, false),
                scheduleLabel = schedLabel,
                onConfirm = {
                    onPayBill(item.bill.id)
                    payingBill = null
                },
                onDismiss = { payingBill = null }
            )
        }
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    tint: Color,
    bg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalUrpColors.current
    UrpBentoCard(
        modifier = modifier,
        cornerRadius = 18.dp,
        contentPadding = PaddingValues(vertical = 12.dp, horizontal = 6.dp),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(bg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(18.dp))
            }
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = colors.textPrimary,
                maxLines = 1
            )
        }
    }
}
