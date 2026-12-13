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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.search4asraful.urpwallet.data.model.Account
import io.github.search4asraful.urpwallet.data.model.BillFrequency
import io.github.search4asraful.urpwallet.data.model.BillWithDetails
import io.github.search4asraful.urpwallet.data.model.Category
import io.github.search4asraful.urpwallet.data.model.CreateBillInput
import io.github.search4asraful.urpwallet.data.model.Tag
import io.github.search4asraful.urpwallet.data.model.TagStatus
import io.github.search4asraful.urpwallet.data.model.TransactionType
import io.github.search4asraful.urpwallet.data.model.UpdateBillInput
import io.github.search4asraful.urpwallet.data.repository.BillRepository
import io.github.search4asraful.urpwallet.logic.CurrencyManager
import io.github.search4asraful.urpwallet.logic.DateFormatUtils
import io.github.search4asraful.urpwallet.ui.WalletUiState
import io.github.search4asraful.urpwallet.ui.components.CalendarDateTimeSheet
import io.github.search4asraful.urpwallet.ui.components.ConfirmDeleteDialog
import io.github.search4asraful.urpwallet.ui.components.ConfirmPayBillDialog
import io.github.search4asraful.urpwallet.ui.components.ConfirmSettleOverdueDialog
import io.github.search4asraful.urpwallet.ui.components.PickerOption
import io.github.search4asraful.urpwallet.ui.components.StatusPill
import io.github.search4asraful.urpwallet.ui.components.UrpAmountInputCard
import io.github.search4asraful.urpwallet.ui.components.UrpAmountText
import io.github.search4asraful.urpwallet.ui.components.UrpBentoCard
import io.github.search4asraful.urpwallet.ui.components.UrpDatePickerField
import io.github.search4asraful.urpwallet.ui.components.UrpEmptyState
import io.github.search4asraful.urpwallet.ui.components.UrpFullScreenModal
import io.github.search4asraful.urpwallet.ui.components.UrpPickerSheet
import io.github.search4asraful.urpwallet.ui.components.UrpSegmentedPill
import io.github.search4asraful.urpwallet.ui.components.UrpTagPickerSheet
import io.github.search4asraful.urpwallet.ui.components.parseHexColor
import io.github.search4asraful.urpwallet.ui.theme.LocalUrpColors
import io.github.search4asraful.urpwallet.ui.theme.UrpTextStyles
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters
import java.util.Locale

@Composable
fun BillsScreen(
    state: WalletUiState,
    onCreateBill: (CreateBillInput) -> Unit,
    onUpdateBill: (String, UpdateBillInput) -> Unit,
    onDeleteBill: (String) -> Unit,
    onPayBill: (String) -> Unit,
    onSettleOverdue: (String) -> Unit = onPayBill
) {
    val colors = LocalUrpColors.current
    var showAdd by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<BillWithDetails?>(null) }
    var deleting by remember { mutableStateOf<BillWithDetails?>(null) }
    var paying by remember { mutableStateOf<BillWithDetails?>(null) }
    var activeFilter by remember { mutableStateOf(true) }
    val today = remember { LocalDate.now().toString() }
    val currentMonthPrefix = remember { YearMonth.now().toString() }

    val activeBills = remember(state.bills) { state.bills.filter { it.bill.isActive } }
    val upcomingThisMonthTotal = remember(activeBills, state.baseCurrency, currentMonthPrefix, today) {
        activeBills.filter { item ->
            item.bill.nextDate.startsWith(currentMonthPrefix) && item.bill.nextDate >= today
        }.sumOf { item ->
            val c = item.bill.currency?.takeIf { it.isNotBlank() } ?: item.accountCurrency ?: state.baseCurrency
            CurrencyManager.convertCurrency(item.bill.amount, c, state.baseCurrency)
        }
    }
    val overdueTotal = remember(activeBills, state.baseCurrency, today) {
        activeBills.filter { item -> item.bill.nextDate < today }
            .sumOf { item ->
                val c = item.bill.currency?.takeIf { it.isNotBlank() } ?: item.accountCurrency ?: state.baseCurrency
                CurrencyManager.convertCurrency(item.bill.amount, c, state.baseCurrency)
            }
    }
    val filteredBills = remember(state.bills, activeFilter) {
        state.bills.filter { it.bill.isActive == activeFilter }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 2-Column Bento Summary Strip: Upcoming This Month vs Overdue
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                UrpBentoCard(
                    modifier = Modifier.weight(1f),
                    cornerRadius = 18.dp,
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Text("Upcoming Month", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                    Spacer(Modifier.height(6.dp))
                    UrpAmountText(
                        amount = upcomingThisMonthTotal,
                        currency = state.baseCurrency,
                        style = UrpTextStyles.amountLarge,
                        color = colors.textPrimary
                    )
                }
                UrpBentoCard(
                    modifier = Modifier.weight(1f),
                    cornerRadius = 18.dp,
                    containerColor = if (overdueTotal > 0.0) colors.dangerSubtle else colors.cardSurface,
                    borderColor = if (overdueTotal > 0.0) colors.danger.copy(alpha = 0.35f) else colors.cardBorder,
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Text(
                        "Overdue",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (overdueTotal > 0.0) colors.danger else colors.textMuted
                    )
                    Spacer(Modifier.height(6.dp))
                    UrpAmountText(
                        amount = overdueTotal,
                        currency = state.baseCurrency,
                        style = UrpTextStyles.amountLarge,
                        color = if (overdueTotal > 0.0) colors.danger else colors.textPrimary
                    )
                }
            }
        }

        // Active / Inactive Switcher + Add Pill
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                UrpSegmentedPill(
                    options = listOf(true to "Active", false to "Inactive"),
                    selected = activeFilter,
                    onSelect = { activeFilter = it },
                    modifier = Modifier.weight(1f)
                )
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
                            "Add",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.onInvertedSurface
                        )
                    }
                }
            }
        }

        if (filteredBills.isEmpty()) {
            item {
                UrpEmptyState(
                    icon = Icons.AutoMirrored.Filled.ReceiptLong,
                    title = if (activeFilter) "No active bills" else "No inactive bills",
                    subtitle = "Track rent, subscriptions, utilities, or recurring salary deposits.",
                    ctaLabel = "Add Bill",
                    onCtaClick = { showAdd = true }
                )
            }
        } else {
            items(filteredBills, key = { it.bill.id }) { item ->
                val b = item.bill
                val billCurr = b.currency?.takeIf { it.isNotBlank() } ?: item.accountCurrency ?: state.baseCurrency
                val dueOccurrences = remember(b) {
                    if (b.isActive) BillRepository.computeDueOccurrences(b) else emptyList()
                }
                val isOverdue = b.isActive && b.nextDate < today
                val isDueToday = b.isActive && b.nextDate == today
                val timeLabel = b.nextTime?.takeIf { it.isNotBlank() }?.let { " • ${DateFormatUtils.formatTime12h(it)}" } ?: ""

                UrpBentoCard(
                    cornerRadius = 20.dp,
                    contentPadding = PaddingValues(16.dp),
                    onClick = { editing = item }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    b.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (b.isActive) colors.textPrimary else colors.textMuted,
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                )
                                when {
                                    !b.isActive -> StatusPill("Paused", colors.textMuted, colors.cardSurfaceSubtle)
                                    dueOccurrences.size > 1 -> StatusPill("${dueOccurrences.size} Overdue", colors.danger, colors.dangerSubtle)
                                    isOverdue -> StatusPill("Overdue", colors.danger, colors.dangerSubtle)
                                    isDueToday -> StatusPill("Due Today", colors.warning, colors.warningSubtle)
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(colors.cardSurfaceSubtle)
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        b.frequency.displayName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textSecondary
                                    )
                                }
                                if (b.autoRecord) {
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(colors.primarySubtle)
                                            .padding(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            "Auto",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.primary
                                        )
                                    }
                                }
                                Text(
                                    item.accountName ?: "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textMuted,
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                "Next: ${DateFormatUtils.formatDate(b.nextDate, state.dateFormat)}$timeLabel",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isOverdue) colors.danger else colors.textSecondary,
                                maxLines = 1
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            UrpAmountText(
                                amount = b.amount,
                                currency = billCurr,
                                style = UrpTextStyles.amountMedium,
                                color = if (b.billType == TransactionType.INCOME) colors.primary else colors.textPrimary
                            )
                            if (b.isActive) {
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (isOverdue) colors.dangerSubtle else colors.invertedSurface)
                                        .clickable { paying = item }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = if (dueOccurrences.size > 1) "Settle (${dueOccurrences.size})" else "Pay Now",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isOverdue) colors.danger else colors.onInvertedSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAdd || editing != null) {
        BillFormModal(
            existing = editing,
            accounts = state.accounts.filter { !it.isArchived },
            categories = state.categories,
            tags = state.tags,
            baseCurrency = state.baseCurrency,
            dateFormat = state.dateFormat,
            onDismiss = {
                showAdd = false
                editing = null
            },
            onSave = { name, amount, currency, billType, accountId, categoryId, payee, freq, nextDate, nextTime, autoRec, active, tagIds ->
                val cur = editing
                if (cur == null) {
                    onCreateBill(CreateBillInput(name = name, amount = amount, currency = currency, billType = billType, accountId = accountId, categoryId = categoryId, payee = payee, frequency = freq, nextDate = nextDate, nextTime = nextTime, autoRecord = autoRec, isActive = active, tagIds = tagIds))
                } else {
                    onUpdateBill(cur.bill.id, UpdateBillInput(name = name, amount = amount, currency = currency, billType = billType, accountId = accountId, categoryId = categoryId, updateCategoryId = true, payee = payee, updatePayee = true, frequency = freq, nextDate = nextDate, nextTime = nextTime, updateNextTime = true, autoRecord = autoRec, isActive = active, tagIds = tagIds))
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
            title = "Delete Bill",
            message = "Delete recurring bill '${item.bill.name}'?",
            onConfirm = {
                onDeleteBill(item.bill.id)
                deleting = null
            },
            onDismiss = { deleting = null }
        )
    }

    paying?.let { item ->
        val billCurr = item.bill.currency?.takeIf { it.isNotBlank() } ?: item.accountCurrency ?: state.baseCurrency
        val dueDates = remember(item.bill) { BillRepository.computeDueOccurrences(item.bill) }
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
                    paying = null
                },
                onDismiss = { paying = null }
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
                    paying = null
                },
                onDismiss = { paying = null }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BillFormModal(
    existing: BillWithDetails?,
    accounts: List<Account>,
    categories: List<Category>,
    tags: List<Tag> = emptyList(),
    baseCurrency: String = "BDT",
    dateFormat: String = "YYYY-MM-DD",
    onDismiss: () -> Unit,
    onSave: (String, Double, String, TransactionType, String, String?, String?, BillFrequency, String, String?, Boolean, Boolean, List<String>) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    val b = existing?.bill
    var name by remember { mutableStateOf(b?.name ?: "") }
    var amountStr by remember { mutableStateOf(b?.amount?.let { CurrencyManager.formatDecimal(it) } ?: "") }
    var billType by remember { mutableStateOf(b?.billType ?: TransactionType.EXPENSE) }
    var accountId by remember { mutableStateOf(b?.accountId ?: accounts.firstOrNull()?.id ?: "") }
    val selectedAccount = accounts.firstOrNull { it.id == accountId }
    val accountCurrency = selectedAccount?.currency ?: baseCurrency
    var currency by remember { mutableStateOf(b?.currency?.takeIf { it.isNotBlank() } ?: accountCurrency) }
    val showCurrencyField = accountCurrency != baseCurrency
    val effectiveCurrency = if (showCurrencyField) currency else accountCurrency
    var categoryId by remember { mutableStateOf(b?.categoryId) }
    var payee by remember { mutableStateOf(b?.payee ?: "") }
    var freq by remember { mutableStateOf(b?.frequency ?: BillFrequency.MONTHLY) }
    var nextDate by remember { mutableStateOf(b?.nextDate ?: LocalDate.now().toString()) }
    var nextTime by remember {
        mutableStateOf(
            b?.nextTime?.takeIf { it.isNotBlank() }
                ?: LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))
        )
    }
    var autoRecord by remember { mutableStateOf(b?.autoRecord ?: false) }
    var isActive by remember { mutableStateOf(b?.isActive ?: true) }
    var selectedTagIds by remember { mutableStateOf(b?.tagIds ?: emptyList()) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showAccountSheet by remember { mutableStateOf(false) }
    var showCategorySheet by remember { mutableStateOf(false) }
    var showCurrencySheet by remember { mutableStateOf(false) }
    var showTagsSheet by remember { mutableStateOf(false) }

    val availableTags = remember(tags, selectedTagIds) {
        tags.filter { it.status == TagStatus.ACTIVE || selectedTagIds.contains(it.id) }
    }
    val selectedTags = remember(availableTags, selectedTagIds) {
        availableTags.filter { selectedTagIds.contains(it.id) }
    }

    val colors = LocalUrpColors.current
    val activeAccent = if (billType == TransactionType.INCOME) colors.primary else colors.info
    val parsedNextDate = remember(nextDate) {
        runCatching { LocalDate.parse(nextDate, DateTimeFormatter.ISO_LOCAL_DATE) }
            .getOrElse { LocalDate.now() }
    }
    val canSave = name.isNotBlank() && (amountStr.toDoubleOrNull() ?: 0.0) > 0.0 && accountId.isNotBlank()

    UrpFullScreenModal(onDismiss = onDismiss) {
        // Compact Top Bar: Close X, 2-way UrpSegmentedPill (Expense | Income), Delete Trash (edit mode)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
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

            UrpSegmentedPill(
                options = listOf(TransactionType.EXPENSE to "Expense", TransactionType.INCOME to "Income"),
                selected = billType,
                onSelect = { billType = it },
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

        Spacer(Modifier.height(12.dp))

        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            UrpAmountInputCard(
                label = if (existing == null) "New Bill Amount" else "Bill Amount",
                value = amountStr,
                onValueChange = { amountStr = it },
                currencySymbol = CurrencyManager.getCurrencySymbol(effectiveCurrency),
                accentColor = activeAccent
            )

            // Unified Bill Name & Payee Card
            UrpBentoCard(cornerRadius = 18.dp, contentPadding = PaddingValues(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Bill Name", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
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
                                    Text("e.g. Netflix, Apartment Rent, Salary", style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
                                }
                                inner()
                            }
                        )
                    }
                    HorizontalDivider(color = colors.cardBorder)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Payee (optional)", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                        BasicTextField(
                            value = payee,
                            onValueChange = { payee = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary),
                            cursorBrush = SolidColor(colors.primary),
                            modifier = Modifier.fillMaxWidth(),
                            decorationBox = { inner ->
                                if (payee.isEmpty()) {
                                    Text("e.g. Landlord, ISP", style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
                                }
                                inner()
                            }
                        )
                    }
                }
            }

            // 2-Column Bento Selectors: Account & Category
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                UrpBentoCard(
                    modifier = Modifier.weight(1f),
                    cornerRadius = 18.dp,
                    contentPadding = PaddingValues(14.dp),
                    onClick = { showAccountSheet = true }
                ) {
                    Text("Account", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            selectedAccount?.name ?: "Select",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(18.dp))
                    }
                }
                UrpBentoCard(
                    modifier = Modifier.weight(1f),
                    cornerRadius = 18.dp,
                    contentPadding = PaddingValues(14.dp),
                    onClick = { showCategorySheet = true }
                ) {
                    Text("Category", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            categories.firstOrNull { it.id == categoryId }?.name ?: "None",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(18.dp))
                    }
                }
            }

            if (showCurrencyField) {
                UrpBentoCard(
                    cornerRadius = 18.dp,
                    contentPadding = PaddingValues(14.dp),
                    onClick = { showCurrencySheet = true }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Currency", style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(currency, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                            Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            if (availableTags.isNotEmpty() || selectedTags.isNotEmpty()) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    selectedTags.forEach { tag ->
                        val tColor = parseHexColor(tag.color, colors.primary)
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(tColor.copy(alpha = 0.14f))
                                .border(1.dp, tColor.copy(alpha = 0.35f), CircleShape)
                                .clickable { showTagsSheet = true }
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                        ) {
                            Text(
                                "#${tag.name}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = tColor
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(colors.cardSurfaceSubtle)
                            .border(1.dp, colors.cardBorder, CircleShape)
                            .clickable { showTagsSheet = true }
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Default.Add, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(14.dp))
                            Text(
                                if (selectedTags.isEmpty()) "Tags" else "Edit",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textSecondary
                            )
                        }
                    }
                }
            }

            Text(
                "Frequency & Schedule",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = colors.textSecondary
            )
            UrpSegmentedPill(
                options = BillFrequency.entries.map { it to it.displayName },
                selected = freq,
                onSelect = { freq = it }
            )

            UrpBentoCard(
                cornerRadius = 20.dp,
                containerColor = colors.cardSurfaceSubtle,
                contentPadding = PaddingValues(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    when (freq) {
                        BillFrequency.DAILY -> {
                            Text(
                                "Daily Time",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(colors.cardSurface)
                                    .border(1.dp, colors.cardBorder, RoundedCornerShape(14.dp))
                                    .clickable { showTimePicker = true }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.AccessTime, contentDescription = null, modifier = Modifier.size(18.dp), tint = colors.textPrimary)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    DateFormatUtils.formatTime12h(nextTime),
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                Text("Change", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = colors.primary)
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { showDatePicker = true }
                                    .padding(vertical = 4.dp, horizontal = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Starts / Next Date", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                                Text(
                                    DateFormatUtils.formatDate(nextDate, dateFormat),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textPrimary
                                )
                            }
                        }

                        BillFrequency.WEEKLY -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Repeat Every Week On",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textPrimary
                                )
                                ScheduleTimePill(
                                    time24 = nextTime,
                                    accent = colors.textPrimary,
                                    onClick = { showTimePicker = true }
                                )
                            }
                            val selectedDay = parsedNextDate.dayOfWeek
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                DayOfWeek.entries.forEach { day ->
                                    val isSelected = day == selectedDay
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(38.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (isSelected) colors.invertedSurface else colors.cardSurface)
                                            .border(
                                                1.dp,
                                                if (isSelected) colors.invertedSurface else colors.cardBorder,
                                                RoundedCornerShape(10.dp)
                                            )
                                            .clickable {
                                                val todayDate = LocalDate.now()
                                                nextDate = todayDate.with(TemporalAdjusters.nextOrSame(day))
                                                    .format(DateTimeFormatter.ISO_LOCAL_DATE)
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = day.getDisplayName(TextStyle.SHORT, Locale.getDefault()).take(3),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) colors.onInvertedSurface else colors.textPrimary,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { showDatePicker = true }
                                    .padding(vertical = 2.dp, horizontal = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Next Occurrence", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                                Text(
                                    DateFormatUtils.formatDate(nextDate, dateFormat),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textPrimary
                                )
                            }
                        }

                        BillFrequency.MONTHLY -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Monthly Schedule",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textPrimary
                                )
                                ScheduleTimePill(
                                    time24 = nextTime,
                                    accent = colors.textPrimary,
                                    onClick = { showTimePicker = true }
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(colors.cardSurface)
                                    .border(1.dp, colors.cardBorder, RoundedCornerShape(14.dp))
                                    .clickable { showDatePicker = true }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(18.dp), tint = colors.textPrimary)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    DateFormatUtils.formatDate(nextDate, dateFormat),
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                Text("Change", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = colors.primary)
                            }
                        }

                        BillFrequency.YEARLY -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Yearly Schedule",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textPrimary
                                )
                                ScheduleTimePill(
                                    time24 = nextTime,
                                    accent = colors.textPrimary,
                                    onClick = { showTimePicker = true }
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(colors.cardSurface)
                                    .border(1.dp, colors.cardBorder, RoundedCornerShape(14.dp))
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = {
                                        val updated = parsedNextDate.withYear((parsedNextDate.year - 1).coerceAtLeast(1970))
                                        nextDate = updated.format(DateTimeFormatter.ISO_LOCAL_DATE)
                                    }
                                ) {
                                    Icon(Icons.Default.ChevronLeft, contentDescription = "Previous Year", tint = colors.textPrimary)
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("Year", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                                    Text(
                                        parsedNextDate.year.toString(),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.textPrimary
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        val updated = parsedNextDate.withYear((parsedNextDate.year + 1).coerceAtMost(2100))
                                        nextDate = updated.format(DateTimeFormatter.ISO_LOCAL_DATE)
                                    }
                                ) {
                                    Icon(Icons.Default.ChevronRight, contentDescription = "Next Year", tint = colors.textPrimary)
                                }
                            }
                            UrpDatePickerField(
                                label = "Date",
                                isoDate = nextDate,
                                dateFormat = dateFormat,
                                onDateSelected = { nextDate = it },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // Auto-record & Active Toggles Card
            UrpBentoCard(cornerRadius = 18.dp, contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Auto-record when due", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                    Switch(checked = autoRecord, onCheckedChange = { autoRecord = it })
                }
                HorizontalDivider(color = colors.cardBorder)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Active", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                    Switch(checked = isActive, onCheckedChange = { isActive = it })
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
                    if (name.isNotBlank() && amt > 0.0 && accountId.isNotBlank()) {
                        onSave(name.trim(), amt, effectiveCurrency, billType, accountId, categoryId, payee.takeIf { it.isNotBlank() }, freq, nextDate, nextTime, autoRecord, isActive, selectedTagIds)
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (existing == null) "Create Bill" else "Update Bill",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = if (canSave) colors.onInvertedSurface else colors.textMuted
            )
        }
    }

    if (showAccountSheet) {
        UrpPickerSheet(
            title = "Select Account",
            options = accounts.map { PickerOption(it.id, it.name, "${it.accountType.displayName} • ${it.currency}") },
            selectedValue = accountId,
            onSelect = { newId ->
                accountId = newId
                currency = accounts.firstOrNull { it.id == newId }?.currency ?: baseCurrency
            },
            onDismiss = { showAccountSheet = false }
        )
    }

    if (showCategorySheet) {
        UrpPickerSheet(
            title = "Select Category",
            options = listOf(PickerOption<String?>(null, "None")) +
                categories.map { PickerOption<String?>(it.id, it.name) },
            selectedValue = categoryId,
            onSelect = { categoryId = it },
            onDismiss = { showCategorySheet = false }
        )
    }

    if (showCurrencySheet) {
        UrpPickerSheet(
            title = "Bill Currency",
            options = CurrencyManager.SUPPORTED_CURRENCIES.map { PickerOption(it.code, it.code, it.label) },
            selectedValue = currency,
            onSelect = { currency = it },
            onDismiss = { showCurrencySheet = false }
        )
    }

    if (showTimePicker) {
        CalendarDateTimeSheet(
            initialIsoDate = nextDate,
            initialTime24 = nextTime,
            showTimePicker = true,
            startOnTime = true,
            onDismiss = { showTimePicker = false },
            onApply = { pickedDate, pickedTime ->
                nextDate = pickedDate
                nextTime = pickedTime
                showTimePicker = false
            }
        )
    }

    if (showDatePicker) {
        CalendarDateTimeSheet(
            initialIsoDate = nextDate,
            initialTime24 = nextTime,
            showTimePicker = true,
            startOnTime = false,
            onDismiss = { showDatePicker = false },
            onApply = { pickedDate, pickedTime ->
                nextDate = pickedDate
                nextTime = pickedTime
                showDatePicker = false
            }
        )
    }

    if (showTagsSheet) {
        UrpTagPickerSheet(
            tags = availableTags,
            selectedTagIds = selectedTagIds,
            onToggleTag = { tagId ->
                selectedTagIds = if (selectedTagIds.contains(tagId)) selectedTagIds - tagId else selectedTagIds + tagId
            },
            onDismiss = { showTagsSheet = false }
        )
    }
}

@Composable
private fun ScheduleTimePill(
    time24: String,
    accent: Color,
    onClick: () -> Unit
) {
    val colors = LocalUrpColors.current
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(colors.surface)
            .border(1.dp, colors.border, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(Icons.Default.AccessTime, contentDescription = null, modifier = Modifier.size(14.dp), tint = accent)
        Text(
            text = DateFormatUtils.formatTime12h(time24),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = colors.textPrimary
        )
    }
}
