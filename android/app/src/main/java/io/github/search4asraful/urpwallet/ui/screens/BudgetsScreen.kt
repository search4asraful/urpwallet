package io.github.search4asraful.urpwallet.ui.screens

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.search4asraful.urpwallet.data.model.BudgetPeriod
import io.github.search4asraful.urpwallet.data.model.BudgetWithProgress
import io.github.search4asraful.urpwallet.data.model.Category
import io.github.search4asraful.urpwallet.data.model.CategoryType
import io.github.search4asraful.urpwallet.data.model.CreateBudgetInput
import io.github.search4asraful.urpwallet.data.model.TransactionFilter
import io.github.search4asraful.urpwallet.data.model.TransactionType
import io.github.search4asraful.urpwallet.data.model.UpdateBudgetInput
import io.github.search4asraful.urpwallet.logic.CurrencyManager
import io.github.search4asraful.urpwallet.logic.DateFormatUtils
import io.github.search4asraful.urpwallet.ui.WalletUiState
import io.github.search4asraful.urpwallet.ui.components.ConfirmDeleteDialog
import io.github.search4asraful.urpwallet.ui.components.PickerOption
import io.github.search4asraful.urpwallet.ui.components.StatusPill
import io.github.search4asraful.urpwallet.ui.components.UrpAmountInputCard
import io.github.search4asraful.urpwallet.ui.components.UrpAmountText
import io.github.search4asraful.urpwallet.ui.components.UrpBentoCard
import io.github.search4asraful.urpwallet.ui.components.UrpDatePickerField
import io.github.search4asraful.urpwallet.ui.components.UrpEmptyState
import io.github.search4asraful.urpwallet.ui.components.UrpFullScreenModal
import io.github.search4asraful.urpwallet.ui.components.UrpPickerSheet
import io.github.search4asraful.urpwallet.ui.components.UrpProgressBar
import io.github.search4asraful.urpwallet.ui.components.UrpSegmentedPill
import io.github.search4asraful.urpwallet.ui.components.UrpSelectableChip
import io.github.search4asraful.urpwallet.ui.components.parseHexColor
import io.github.search4asraful.urpwallet.ui.theme.LocalUrpColors
import io.github.search4asraful.urpwallet.ui.theme.UrpTextStyles
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters
import java.util.Locale

@Composable
fun BudgetsScreen(
    state: WalletUiState,
    onCreateBudget: (CreateBudgetInput) -> Unit,
    onUpdateBudget: (String, UpdateBudgetInput) -> Unit,
    onDeleteBudget: (String) -> Unit,
    onDrillDownToLedger: (TransactionFilter) -> Unit = {}
) {
    val colors = LocalUrpColors.current
    var showAdd by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<BudgetWithProgress?>(null) }
    var deleting by remember { mutableStateOf<BudgetWithProgress?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            UrpBentoCard(
                cornerRadius = 24.dp,
                subtleGradient = true,
                contentPadding = PaddingValues(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            "Daily Safe-to-Spend",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.textMuted
                        )
                        UrpAmountText(
                            amount = state.safeToSpend.dailySafeToSpend,
                            currency = state.baseCurrency,
                            style = UrpTextStyles.amountHero,
                            color = if (state.safeToSpend.isOverBudget) colors.danger else colors.textPrimary
                        )
                        StatusPill(
                            text = if (state.safeToSpend.isOverBudget) "Over budget" else "${state.safeToSpend.daysLeftInMonth} days left",
                            textColor = if (state.safeToSpend.isOverBudget) colors.danger else colors.primary,
                            backgroundColor = if (state.safeToSpend.isOverBudget) colors.dangerSubtle else colors.primarySubtle
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(colors.invertedSurface)
                            .clickable { showAdd = true }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Default.Add, contentDescription = null, tint = colors.onInvertedSurface, modifier = Modifier.size(16.dp))
                            Text(
                                "New Budget",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.onInvertedSurface
                            )
                        }
                    }
                }
            }
        }

        if (state.budgets.isEmpty()) {
            item {
                UrpEmptyState(
                    icon = Icons.Default.TrackChanges,
                    title = "No budgets configured",
                    subtitle = "Create a monthly or weekly budget to track spending limits.",
                    ctaLabel = "Create Budget",
                    onCtaClick = { showAdd = true }
                )
            }
        } else {
            items(state.budgets, key = { it.budget.id }) { item ->
                val budgetCurrency = item.budget.currency?.takeIf { it.isNotBlank() } ?: state.baseCurrency
                val isOver = item.spent > item.budget.amount
                val isNear = !isOver && item.spentPercentage >= 80.0
                val barColor = when {
                    isOver -> colors.danger
                    isNear -> colors.warning
                    else -> colors.primary
                }
                val catCount = item.budget.categoryIds.ifEmpty { listOfNotNull(item.budget.categoryId) }.size

                UrpBentoCard(
                    cornerRadius = 20.dp,
                    contentPadding = PaddingValues(16.dp),
                    onClick = {
                        val cats = item.budget.categoryIds.ifEmpty { listOfNotNull(item.budget.categoryId) }
                        onDrillDownToLedger(
                            TransactionFilter(
                                txType = TransactionType.EXPENSE,
                                categoryId = if (cats.size == 1) cats.first() else null,
                                categoryIds = if (cats.size > 1) cats else null,
                                startDate = item.budget.startDate,
                                endDate = item.budget.endDate
                            )
                        )
                    }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    item.budget.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(colors.cardSurfaceSubtle)
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        item.budget.period.displayName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textMuted
                                    )
                                }
                            }
                            Text(
                                if (catCount == 0) "All expense categories" else "$catCount ${if (catCount == 1) "category" else "categories"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textMuted
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(colors.cardSurfaceSubtle)
                                .border(1.dp, colors.cardBorder, CircleShape)
                                .clickable { editing = item },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit budget", tint = colors.textSecondary, modifier = Modifier.size(15.dp))
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    UrpProgressBar(progress = (item.spent / item.budget.amount).toFloat(), color = barColor)
                    Spacer(Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                            UrpAmountText(
                                amount = item.spent,
                                currency = budgetCurrency,
                                style = UrpTextStyles.amountSmall,
                                color = barColor
                            )
                            Text(
                                "(${item.spentPercentage.toInt()}%)",
                                style = UrpTextStyles.amountSmall,
                                color = colors.textMuted
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("of", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                            UrpAmountText(
                                amount = item.budget.amount,
                                currency = budgetCurrency,
                                style = UrpTextStyles.amountSmall,
                                color = colors.textPrimary
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAdd || editing != null) {
        BudgetFormModal(
            existing = editing,
            categories = state.categories.filter { it.categoryType == CategoryType.EXPENSE },
            defaultCurrency = state.baseCurrency,
            dateFormat = state.dateFormat,
            onDismiss = {
                showAdd = false
                editing = null
            },
            onSave = { name, amount, currency, period, catIds, start, end ->
                val cur = editing
                if (cur == null) {
                    onCreateBudget(
                        CreateBudgetInput(
                            name = name,
                            amount = amount,
                            currency = currency,
                            period = period,
                            categoryId = catIds.firstOrNull(),
                            categoryIds = catIds,
                            startDate = start,
                            endDate = end
                        )
                    )
                } else {
                    onUpdateBudget(
                        cur.budget.id,
                        UpdateBudgetInput(
                            name = name,
                            amount = amount,
                            currency = currency,
                            period = period,
                            categoryIds = catIds,
                            startDate = start,
                            endDate = end
                        )
                    )
                }
                showAdd = false
                editing = null
            },
            onDelete = editing?.let { item ->
                {
                    deleting = item
                    editing = null
                }
            }
        )
    }

    deleting?.let { item ->
        ConfirmDeleteDialog(
            title = "Delete Budget",
            message = "Delete budget '${item.budget.name}'?",
            onConfirm = {
                onDeleteBudget(item.budget.id)
                deleting = null
            },
            onDismiss = { deleting = null }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun BudgetFormModal(
    existing: BudgetWithProgress?,
    categories: List<Category>,
    defaultCurrency: String = "BDT",
    dateFormat: String = "YYYY-MM-DD",
    onDismiss: () -> Unit,
    onSave: (String, Double, String, BudgetPeriod, List<String>, String, String) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    val ym = YearMonth.now()
    val today = remember { LocalDate.now() }
    var name by remember { mutableStateOf(existing?.budget?.name ?: "") }
    var amountStr by remember { mutableStateOf(existing?.budget?.amount?.let { CurrencyManager.formatDecimal(it) } ?: "") }
    var currency by remember { mutableStateOf(existing?.budget?.currency?.takeIf { it.isNotBlank() } ?: defaultCurrency) }
    var period by remember { mutableStateOf(existing?.budget?.period ?: BudgetPeriod.MONTHLY) }
    var selectedCatIds by remember {
        mutableStateOf(
            existing?.budget?.categoryIds?.ifEmpty {
                listOfNotNull(existing.budget.categoryId)
            } ?: emptyList()
        )
    }
    var selectedMonth by remember {
        mutableStateOf(
            existing?.budget?.startDate?.let { runCatching { YearMonth.from(LocalDate.parse(it)) }.getOrNull() } ?: ym
        )
    }
    var selectedWeekStart by remember {
        mutableStateOf(
            existing?.budget?.startDate?.let {
                runCatching { LocalDate.parse(it).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)) }.getOrNull()
            } ?: today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        )
    }
    var selectedYear by remember {
        mutableStateOf(
            existing?.budget?.startDate?.let { runCatching { LocalDate.parse(it).year }.getOrNull() } ?: today.year
        )
    }
    var startDate by remember { mutableStateOf(existing?.budget?.startDate ?: ym.atDay(1).toString()) }
    var endDate by remember { mutableStateOf(existing?.budget?.endDate ?: ym.atEndOfMonth().toString()) }
    var showCurrencySheet by remember { mutableStateOf(false) }
    var showCategoriesSheet by remember { mutableStateOf(false) }

    fun syncPeriodDates(targetPeriod: BudgetPeriod) {
        when (targetPeriod) {
            BudgetPeriod.MONTHLY -> {
                startDate = selectedMonth.atDay(1).toString()
                endDate = selectedMonth.atEndOfMonth().toString()
            }
            BudgetPeriod.WEEKLY -> {
                startDate = selectedWeekStart.toString()
                endDate = selectedWeekStart.plusDays(6).toString()
            }
            BudgetPeriod.YEARLY -> {
                startDate = LocalDate.of(selectedYear, 1, 1).toString()
                endDate = LocalDate.of(selectedYear, 12, 31).toString()
            }
            BudgetPeriod.ONE_TIME -> Unit
        }
    }

    val colors = LocalUrpColors.current
    val canSave = name.isNotBlank() && (amountStr.toDoubleOrNull() ?: 0.0) > 0.0

    UrpFullScreenModal(onDismiss = onDismiss) {
        // Compact Top Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(colors.cardSurfaceSubtle)
                    .border(1.dp, colors.cardBorder, CircleShape)
                    .clickable { onDismiss() },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Close, contentDescription = "Close", tint = colors.textPrimary, modifier = Modifier.size(18.dp))
            }
            Text(
                text = if (existing == null) "New Budget" else "Edit Budget",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f)
            )
            if (onDelete != null) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(colors.dangerSubtle)
                        .clickable { onDelete() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = colors.danger, modifier = Modifier.size(18.dp))
                }
            } else {
                Spacer(Modifier.size(38.dp))
            }
        }

        Spacer(Modifier.height(14.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            UrpAmountInputCard(
                label = "Budget Limit",
                value = amountStr,
                onValueChange = { amountStr = it },
                currencySymbol = CurrencyManager.getCurrencySymbol(currency),
                accentColor = colors.primary
            )

            UrpSegmentedPill(
                options = BudgetPeriod.entries.map { it to it.displayName },
                selected = period,
                onSelect = { newPeriod ->
                    period = newPeriod
                    syncPeriodDates(newPeriod)
                }
            )

            // 2-Column Bento Row: Budget Name + Currency
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                UrpBentoCard(
                    modifier = Modifier.weight(1.6f),
                    cornerRadius = 18.dp,
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Text("Budget Name", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                    Spacer(Modifier.height(4.dp))
                    BasicTextField(
                        value = name,
                        onValueChange = { name = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = colors.textPrimary,
                            fontWeight = FontWeight.SemiBold
                        ),
                        cursorBrush = SolidColor(colors.primary),
                        modifier = Modifier.fillMaxWidth(),
                        decorationBox = { inner ->
                            if (name.isEmpty()) {
                                Text("e.g. Groceries", style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
                            }
                            inner()
                        }
                    )
                }

                UrpBentoCard(
                    modifier = Modifier.weight(1f),
                    cornerRadius = 18.dp,
                    contentPadding = PaddingValues(14.dp),
                    onClick = { showCurrencySheet = true }
                ) {
                    Text("Currency", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            currency,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                        Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(18.dp))
                    }
                }
            }

            UrpBentoCard(
                cornerRadius = 18.dp,
                containerColor = colors.cardSurfaceSubtle,
                contentPadding = PaddingValues(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    when (period) {
                        BudgetPeriod.MONTHLY -> {
                            BudgetPeriodStepper(
                                title = "${selectedMonth.month.getDisplayName(TextStyle.FULL, Locale.getDefault())} ${selectedMonth.year}",
                                rangeText = "${DateFormatUtils.formatDate(startDate, dateFormat)} – ${DateFormatUtils.formatDate(endDate, dateFormat)}",
                                onPrev = {
                                    selectedMonth = selectedMonth.minusMonths(1)
                                    syncPeriodDates(BudgetPeriod.MONTHLY)
                                },
                                onNext = {
                                    selectedMonth = selectedMonth.plusMonths(1)
                                    syncPeriodDates(BudgetPeriod.MONTHLY)
                                }
                            )
                            Text(
                                "Covers the full calendar month from the 1st to the last day.",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textMuted
                            )
                        }

                        BudgetPeriod.WEEKLY -> {
                            BudgetPeriodStepper(
                                title = "Week of ${DateFormatUtils.formatDate(startDate, dateFormat)}",
                                rangeText = "${DateFormatUtils.formatDate(startDate, dateFormat)} – ${DateFormatUtils.formatDate(endDate, dateFormat)}",
                                onPrev = {
                                    selectedWeekStart = selectedWeekStart.minusWeeks(1)
                                    syncPeriodDates(BudgetPeriod.WEEKLY)
                                },
                                onNext = {
                                    selectedWeekStart = selectedWeekStart.plusWeeks(1)
                                    syncPeriodDates(BudgetPeriod.WEEKLY)
                                }
                            )
                            Text(
                                "Covers a full 7-day week from Monday to Sunday.",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textMuted
                            )
                        }

                        BudgetPeriod.YEARLY -> {
                            BudgetPeriodStepper(
                                title = selectedYear.toString(),
                                rangeText = "${DateFormatUtils.formatDate(startDate, dateFormat)} – ${DateFormatUtils.formatDate(endDate, dateFormat)}",
                                onPrev = {
                                    selectedYear = (selectedYear - 1).coerceAtLeast(1970)
                                    syncPeriodDates(BudgetPeriod.YEARLY)
                                },
                                onNext = {
                                    selectedYear = (selectedYear + 1).coerceAtMost(2100)
                                    syncPeriodDates(BudgetPeriod.YEARLY)
                                }
                            )
                            Text(
                                "Covers the full calendar year from Jan 1 to Dec 31.",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textMuted
                            )
                        }

                        BudgetPeriod.ONE_TIME -> {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                UrpDatePickerField(
                                    label = "Start Date",
                                    isoDate = startDate,
                                    dateFormat = dateFormat,
                                    onDateSelected = { picked ->
                                        startDate = picked
                                        if (endDate < picked) endDate = picked
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                UrpDatePickerField(
                                    label = "End Date",
                                    isoDate = endDate,
                                    dateFormat = dateFormat,
                                    onDateSelected = { picked ->
                                        endDate = picked
                                        if (startDate > picked) startDate = picked
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Text(
                                "Pick any custom start and end dates from the calendar.",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textMuted
                            )
                        }
                    }
                }
            }

            val selectedCatNames = categories.filter { selectedCatIds.contains(it.id) }.map { it.name }
            UrpBentoCard(
                cornerRadius = 18.dp,
                contentPadding = PaddingValues(14.dp),
                onClick = { showCategoriesSheet = true }
            ) {
                Text("Categories", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (selectedCatNames.isEmpty()) "All expense categories" else selectedCatNames.joinToString(", "),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(18.dp))
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .clip(CircleShape)
                .background(if (canSave) colors.invertedSurface else colors.cardSurfaceSubtle)
                .clickable(enabled = canSave) {
                    val amt = amountStr.toDoubleOrNull() ?: return@clickable
                    if (name.isNotBlank() && amt > 0.0) onSave(name.trim(), amt, currency, period, selectedCatIds, startDate, endDate)
                },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (existing == null) "Create Budget" else "Update Budget",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = if (canSave) colors.onInvertedSurface else colors.textMuted
            )
        }
    }

    if (showCurrencySheet) {
        UrpPickerSheet(
            title = "Budget Currency",
            options = CurrencyManager.SUPPORTED_CURRENCIES.map { PickerOption(it.code, it.code, it.label) },
            selectedValue = currency,
            onSelect = { currency = it },
            onDismiss = { showCurrencySheet = false }
        )
    }

    if (showCategoriesSheet) {
        ModalBottomSheet(
            onDismissRequest = { showCategoriesSheet = false },
            containerColor = colors.cardSurface,
            contentColor = colors.textPrimary,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            dragHandle = { BottomSheetDefaults.DragHandle(color = colors.cardBorder) }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Select Categories", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Leave empty to include all expenses", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (selectedCatIds.isNotEmpty()) {
                            TextButton(onClick = { selectedCatIds = emptyList() }) {
                                Text("Clear", color = colors.textMuted)
                            }
                        }
                        TextButton(onClick = { showCategoriesSheet = false }) {
                            Text("Done", fontWeight = FontWeight.Bold, color = colors.primary)
                        }
                    }
                }
                if (categories.isEmpty()) {
                    Text("No expense categories available.", style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        categories.forEach { cat ->
                            val isSelected = selectedCatIds.contains(cat.id)
                            val dotColor = parseHexColor(cat.color, colors.primary)
                            UrpSelectableChip(
                                label = cat.name,
                                dotColor = dotColor,
                                selected = isSelected,
                                onClick = {
                                    selectedCatIds = if (isSelected) selectedCatIds - cat.id else selectedCatIds + cat.id
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BudgetPeriodStepper(
    title: String,
    rangeText: String,
    onPrev: () -> Unit,
    onNext: () -> Unit
) {
    val colors = LocalUrpColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onPrev, modifier = Modifier.size(32.dp)) {
            Icon(Icons.Default.ChevronLeft, contentDescription = "Previous", tint = colors.textPrimary)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary
            )
            Text(
                rangeText,
                style = MaterialTheme.typography.labelSmall,
                color = colors.textMuted
            )
        }
        IconButton(onClick = onNext, modifier = Modifier.size(32.dp)) {
            Icon(Icons.Default.ChevronRight, contentDescription = "Next", tint = colors.textPrimary)
        }
    }
}
