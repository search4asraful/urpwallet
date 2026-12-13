package io.github.search4asraful.urpwallet.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.search4asraful.urpwallet.data.model.Account
import io.github.search4asraful.urpwallet.data.model.Category
import io.github.search4asraful.urpwallet.data.model.CategoryType
import io.github.search4asraful.urpwallet.data.model.CreateTransactionInput
import io.github.search4asraful.urpwallet.data.model.PaymentType
import io.github.search4asraful.urpwallet.data.model.Tag
import io.github.search4asraful.urpwallet.data.model.TagStatus
import io.github.search4asraful.urpwallet.data.model.TransactionFilter
import io.github.search4asraful.urpwallet.data.model.TransactionStatus
import io.github.search4asraful.urpwallet.data.model.TransactionType
import io.github.search4asraful.urpwallet.data.model.TransactionWithDetails
import io.github.search4asraful.urpwallet.data.model.UpdateTransactionInput
import io.github.search4asraful.urpwallet.logic.CurrencyManager
import io.github.search4asraful.urpwallet.logic.DateFormatUtils
import io.github.search4asraful.urpwallet.ui.WalletUiState
import io.github.search4asraful.urpwallet.ui.components.ArithmeticDialerSheet
import io.github.search4asraful.urpwallet.ui.components.CalendarDateTimeSheet
import io.github.search4asraful.urpwallet.ui.components.ConfirmDeleteDialog
import io.github.search4asraful.urpwallet.ui.components.PickerOption
import io.github.search4asraful.urpwallet.ui.components.UrpAmountText
import io.github.search4asraful.urpwallet.ui.components.UrpBentoCard
import io.github.search4asraful.urpwallet.ui.components.UrpDateRangeDialog
import io.github.search4asraful.urpwallet.ui.components.UrpFullScreenModal
import io.github.search4asraful.urpwallet.ui.components.UrpPickerSheet
import io.github.search4asraful.urpwallet.ui.components.UrpSegmentedPill
import io.github.search4asraful.urpwallet.ui.components.UrpTagPickerSheet
import io.github.search4asraful.urpwallet.ui.components.evaluateAmountExpression
import io.github.search4asraful.urpwallet.ui.components.iconForName
import io.github.search4asraful.urpwallet.ui.components.parseHexColor
import io.github.search4asraful.urpwallet.ui.theme.LocalUrpColors
import io.github.search4asraful.urpwallet.ui.theme.UrpTextStyles
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun TransactionsScreen(
    state: WalletUiState,
    onFilterChange: (TransactionFilter) -> Unit,
    onCreateTransaction: (CreateTransactionInput) -> Unit,
    onUpdateTransaction: (String, UpdateTransactionInput) -> Unit,
    onDeleteTransaction: (String) -> Unit,
    onDeleteBulk: (List<String>) -> Unit,
    showAddSheet: Boolean,
    initialTxType: TransactionType = TransactionType.EXPENSE,
    onDismissAddSheet: () -> Unit
) {
    val colors = LocalUrpColors.current
    var searchQuery by remember(state.txFilter.search) { mutableStateOf(state.txFilter.search ?: "") }
    var editingTx by remember { mutableStateOf<TransactionWithDetails?>(null) }
    var deletingTx by remember { mutableStateOf<TransactionWithDetails?>(null) }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var selectionMode by remember { mutableStateOf(false) }
    var showBulkDeleteConfirm by remember { mutableStateOf(false) }
    var showDateRangePicker by remember { mutableStateOf(false) }
    var showTypeFilterSheet by remember { mutableStateOf(false) }
    var showAccountFilterSheet by remember { mutableStateOf(false) }
    var showCategoryFilterSheet by remember { mutableStateOf(false) }

    val hasDateRange = state.txFilter.startDate != null || state.txFilter.endDate != null
    val activeFilterCount = listOfNotNull(
        state.txFilter.txType,
        state.txFilter.accountId,
        state.txFilter.categoryId,
        state.txFilter.categoryIds?.takeIf { it.isNotEmpty() },
        state.txFilter.tagId,
        if (hasDateRange) true else null
    ).size

    val pageSizes = remember { listOf(25, 50, 100, 500) }
    var pageSize by remember { mutableStateOf(25) }
    var currentPage by remember(state.txFilter) { mutableStateOf(1) }
    val totalItems = state.filteredTransactions.size
    val totalPages = ((totalItems + pageSize - 1) / pageSize).coerceAtLeast(1)
    val safePage = currentPage.coerceIn(1, totalPages)
    if (safePage != currentPage) currentPage = safePage

    val pagedTransactions = remember(state.filteredTransactions, safePage, pageSize) {
        state.filteredTransactions.drop((safePage - 1) * pageSize).take(pageSize)
    }

    val grouped = remember(pagedTransactions) {
        pagedTransactions.groupBy { it.transaction.date }
    }
    val todayStr = remember { LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE) }
    val yesterdayStr = remember { LocalDate.now().minusDays(1).format(DateTimeFormatter.ISO_LOCAL_DATE) }
    val tagMap = remember(state.tags) { state.tags.associateBy { it.id } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        // Sticky Search & Filter Strip
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.canvas)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Search Pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .clip(CircleShape)
                    .background(colors.cardSurface)
                    .border(1.dp, colors.cardBorder, CircleShape)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Search, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(18.dp))
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            "Search payee, note, category...",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = {
                            searchQuery = it
                            onFilterChange(state.txFilter.copy(search = it.takeIf { s -> s.isNotBlank() }))
                        },
                        textStyle = MaterialTheme.typography.bodySmall.copy(color = colors.textPrimary),
                        singleLine = true,
                        cursorBrush = SolidColor(colors.primary),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "Clear search",
                        tint = colors.textMuted,
                        modifier = Modifier
                            .size(18.dp)
                            .clickable {
                                searchQuery = ""
                                onFilterChange(state.txFilter.copy(search = null))
                            }
                    )
                }
            }

            // Horizontal Scrollable Matte Filter Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (activeFilterCount > 0) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(colors.dangerSubtle)
                            .clickable {
                                searchQuery = ""
                                onFilterChange(TransactionFilter())
                            }
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Text(
                            "Clear ($activeFilterCount)",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.danger
                        )
                    }
                }

                // Type chip
                val typeLabel = state.txFilter.txType?.displayName ?: "Type"
                LedgerFilterChip(
                    label = typeLabel,
                    active = state.txFilter.txType != null,
                    onClick = { showTypeFilterSheet = true }
                )

                // Account chip
                val accName = state.accounts.firstOrNull { it.id == state.txFilter.accountId }?.name
                LedgerFilterChip(
                    label = accName ?: "Account",
                    active = state.txFilter.accountId != null,
                    onClick = { showAccountFilterSheet = true }
                )

                // Category chip
                val catName = state.categories.firstOrNull { it.id == state.txFilter.categoryId }?.name
                    ?: if (!state.txFilter.categoryIds.isNullOrEmpty()) "${state.txFilter.categoryIds.size} Categories" else null
                LedgerFilterChip(
                    label = catName ?: "Category",
                    active = state.txFilter.categoryId != null || !state.txFilter.categoryIds.isNullOrEmpty(),
                    onClick = { showCategoryFilterSheet = true }
                )

                // Date Range chip
                val dateLabel = if (hasDateRange) {
                    val s = state.txFilter.startDate?.let { DateFormatUtils.formatDate(it, state.dateFormat) }
                    val e = state.txFilter.endDate?.let { DateFormatUtils.formatDate(it, state.dateFormat) }
                    if (s != null && e != null && s != e) "$s – $e" else (s ?: e ?: "Date Range")
                } else "Date Range"
                LedgerFilterChip(
                    label = dateLabel,
                    active = hasDateRange,
                    onClick = { showDateRangePicker = true }
                )
            }

            // Multi-Select Bulk Action Bar
            if (selectionMode) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(colors.cardSurface)
                        .border(1.dp, colors.cardBorder, CircleShape)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "${selectedIds.size} selected",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Select All",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textSecondary,
                            modifier = Modifier.clickable {
                                selectedIds = pagedTransactions.map { it.transaction.id }.toSet()
                            }
                        )
                        Text(
                            "Cancel",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textMuted,
                            modifier = Modifier.clickable {
                                selectedIds = emptySet()
                                selectionMode = false
                            }
                        )
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(colors.dangerSubtle)
                                .clickable {
                                    if (selectedIds.isNotEmpty()) showBulkDeleteConfirm = true
                                }
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                        ) {
                            Text(
                                "Delete",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.danger
                            )
                        }
                    }
                }
            }
        }

        // Date-Grouped Paginated List
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (grouped.isEmpty()) {
                item {
                    UrpBentoCard(cornerRadius = 24.dp) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(32.dp))
                            Text("No matching transactions", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                            Text("Try clearing your search or filters, or tap + to add a transaction.", style = MaterialTheme.typography.bodySmall, color = colors.textMuted, textAlign = TextAlign.Center)
                        }
                    }
                }
            } else {
                grouped.forEach { (dateKey, txsForDate) ->
                    item(key = "group_$dateKey") {
                        val headerTitle = when (dateKey) {
                            todayStr -> "Today"
                            yesterdayStr -> "Yesterday"
                            else -> DateFormatUtils.formatDate(dateKey, state.dateFormat)
                        }
                        val dailyNet = txsForDate.sumOf { item ->
                            val converted = CurrencyManager.convertCurrency(
                                item.transaction.amount,
                                item.transaction.currency,
                                state.baseCurrency
                            )
                            when (item.transaction.txType) {
                                TransactionType.INCOME -> converted
                                TransactionType.EXPENSE -> -converted
                                TransactionType.TRANSFER -> 0.0
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    headerTitle,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textMuted
                                )
                                UrpAmountText(
                                    amount = kotlin.math.abs(dailyNet),
                                    currency = state.baseCurrency,
                                    prefix = if (dailyNet > 0) "+" else if (dailyNet < 0) "-" else "",
                                    style = UrpTextStyles.amountSmall,
                                    color = if (dailyNet > 0) colors.primary else if (dailyNet < 0) colors.danger else colors.textMuted
                                )
                            }

                            UrpBentoCard(
                                cornerRadius = 20.dp,
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                txsForDate.forEachIndexed { idx, item ->
                                    val tx = item.transaction
                                    val iconTint = parseHexColor(item.categoryColor, colors.primary)
                                    val dismissState = rememberSwipeToDismissBoxState()

                                    LaunchedEffect(dismissState.currentValue) {
                                        when (dismissState.currentValue) {
                                            SwipeToDismissBoxValue.StartToEnd -> {
                                                editingTx = item
                                                dismissState.snapTo(SwipeToDismissBoxValue.Settled)
                                            }
                                            SwipeToDismissBoxValue.EndToStart -> {
                                                deletingTx = item
                                                dismissState.snapTo(SwipeToDismissBoxValue.Settled)
                                            }
                                            SwipeToDismissBoxValue.Settled -> Unit
                                        }
                                    }

                                    SwipeToDismissBox(
                                        state = dismissState,
                                        backgroundContent = {
                                            val dir = dismissState.dismissDirection
                                            val bg = when (dir) {
                                                SwipeToDismissBoxValue.StartToEnd -> colors.infoSubtle
                                                SwipeToDismissBoxValue.EndToStart -> colors.dangerSubtle
                                                else -> Color.Transparent
                                            }
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(bg)
                                                    .padding(horizontal = 20.dp),
                                                horizontalArrangement = if (dir == SwipeToDismissBoxValue.StartToEnd) Arrangement.Start else Arrangement.End,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                if (dir == SwipeToDismissBoxValue.StartToEnd) {
                                                    Icon(Icons.Default.Edit, contentDescription = "Edit", tint = colors.info)
                                                } else if (dir == SwipeToDismissBoxValue.EndToStart) {
                                                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = colors.danger)
                                                }
                                            }
                                        }
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(colors.cardSurface)
                                                .combinedClickable(
                                                    onClick = {
                                                        if (selectionMode) {
                                                            selectedIds = if (selectedIds.contains(tx.id)) selectedIds - tx.id else selectedIds + tx.id
                                                            if (selectedIds.isEmpty()) selectionMode = false
                                                        } else {
                                                            editingTx = item
                                                        }
                                                    },
                                                    onLongClick = {
                                                        selectionMode = true
                                                        selectedIds = selectedIds + tx.id
                                                    }
                                                )
                                                .padding(horizontal = 14.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (selectionMode) {
                                                Checkbox(
                                                    checked = selectedIds.contains(tx.id),
                                                    onCheckedChange = { checked ->
                                                        selectedIds = if (checked) selectedIds + tx.id else selectedIds - tx.id
                                                        if (selectedIds.isEmpty()) selectionMode = false
                                                    },
                                                    modifier = Modifier.size(36.dp)
                                                )
                                            } else {
                                                Box(
                                                    modifier = Modifier
                                                        .size(38.dp)
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .background(iconTint.copy(alpha = 0.14f)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = if (tx.txType == TransactionType.TRANSFER) Icons.Default.SwapHoriz else iconForName(item.categoryIcon),
                                                        contentDescription = null,
                                                        tint = iconTint,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                            Spacer(Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(
                                                    tx.payee?.takeIf { it.isNotBlank() } ?: item.categoryName ?: tx.txType.displayName,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = colors.textPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                val subtitle = if (tx.txType == TransactionType.TRANSFER) {
                                                    "${item.accountName ?: ""} → ${item.toAccountName ?: ""}"
                                                } else {
                                                    "${item.accountName ?: ""} • ${tx.paymentType.displayName}"
                                                }
                                                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = colors.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                if (tx.tagIds.isNotEmpty() || tx.warrantyInMonth > 0 || !tx.debtId.isNullOrBlank()) {
                                                    Row(
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                        modifier = Modifier.padding(top = 2.dp)
                                                    ) {
                                                        if (!tx.debtId.isNullOrBlank()) {
                                                            val isLoan = item.debtType == "loan_owed_to_me"
                                                            val badgeLabel = when (tx.debtRole) {
                                                                "repayment" -> if (isLoan) "Loan Repayment" else "Debt Repayment"
                                                                else -> if (isLoan) "Loan" else "Debt"
                                                            }
                                                            Box(
                                                                modifier = Modifier
                                                                    .clip(CircleShape)
                                                                    .background(colors.warning.copy(alpha = 0.14f))
                                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                                            ) {
                                                                Text(badgeLabel, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = colors.warning)
                                                            }
                                                        }
                                                        tx.tagIds.mapNotNull { tagMap[it] }.take(2).forEach { tag ->
                                                            val tColor = parseHexColor(tag.color, colors.primary)
                                                            Box(
                                                                modifier = Modifier
                                                                    .clip(CircleShape)
                                                                    .background(tColor.copy(alpha = 0.12f))
                                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                                            ) {
                                                                Text("#${tag.name}", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = tColor)
                                                            }
                                                        }
                                                        if (tx.warrantyInMonth > 0) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .clip(CircleShape)
                                                                    .background(colors.infoSubtle)
                                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                                            ) {
                                                                Text("${tx.warrantyInMonth}m warranty", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = colors.info)
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                            Spacer(Modifier.width(8.dp))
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
                                    }
                                    if (idx < txsForDate.lastIndex) {
                                        HorizontalDivider(modifier = Modifier.padding(horizontal = 14.dp), color = colors.cardBorder)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (totalItems > 0) {
                item {
                    var showPageSizeMenu by remember { mutableStateOf(false) }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 96.dp)
                            .clip(CircleShape)
                            .background(colors.cardSurface)
                            .border(1.dp, colors.cardBorder, CircleShape)
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box {
                            Row(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(colors.cardSurfaceSubtle)
                                    .clickable { showPageSizeMenu = true }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "$pageSize / page",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textPrimary
                                )
                                Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(16.dp))
                            }
                            DropdownMenu(expanded = showPageSizeMenu, onDismissRequest = { showPageSizeMenu = false }) {
                                pageSizes.forEach { size ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                "$size per page",
                                                fontWeight = if (pageSize == size) FontWeight.Bold else FontWeight.Normal,
                                                color = if (pageSize == size) colors.primary else colors.textPrimary
                                            )
                                        },
                                        onClick = {
                                            pageSize = size
                                            currentPage = 1
                                            showPageSizeMenu = false
                                        }
                                    )
                                }
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(colors.cardSurfaceSubtle)
                                    .clickable(enabled = safePage > 1) { currentPage = safePage - 1 },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.ChevronLeft,
                                    contentDescription = "Previous page",
                                    tint = if (safePage > 1) colors.textPrimary else colors.textMuted.copy(alpha = 0.4f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = "$safePage / $totalPages",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(colors.cardSurfaceSubtle)
                                    .clickable(enabled = safePage < totalPages) { currentPage = safePage + 1 },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.ChevronRight,
                                    contentDescription = "Next page",
                                    tint = if (safePage < totalPages) colors.textPrimary else colors.textMuted.copy(alpha = 0.4f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            } else {
                item { Spacer(Modifier.height(96.dp)) }
            }
        }
    }

    if (showTypeFilterSheet) {
        UrpPickerSheet(
            title = "Filter by Type",
            options = listOf(PickerOption<TransactionType?>(null, "All Types")) +
                TransactionType.entries.map { PickerOption<TransactionType?>(it, it.displayName) },
            selectedValue = state.txFilter.txType,
            onSelect = { onFilterChange(state.txFilter.copy(txType = it)) },
            onDismiss = { showTypeFilterSheet = false }
        )
    }

    if (showAccountFilterSheet) {
        UrpPickerSheet(
            title = "Filter by Account",
            options = listOf(PickerOption<String?>(null, "All Accounts")) +
                state.accounts.map { PickerOption<String?>(it.id, it.name, it.accountType.displayName, parseHexColor(it.color, colors.primary)) },
            selectedValue = state.txFilter.accountId,
            onSelect = { onFilterChange(state.txFilter.copy(accountId = it)) },
            onDismiss = { showAccountFilterSheet = false }
        )
    }

    if (showCategoryFilterSheet) {
        UrpPickerSheet(
            title = "Filter by Category",
            options = listOf(PickerOption<String?>(null, "All Categories")) +
                state.categories.map { PickerOption<String?>(it.id, it.name, it.categoryType.displayName, parseHexColor(it.color, colors.primary)) },
            selectedValue = state.txFilter.categoryId,
            onSelect = { onFilterChange(state.txFilter.copy(categoryId = it, categoryIds = null)) },
            onDismiss = { showCategoryFilterSheet = false }
        )
    }

    if (showBulkDeleteConfirm) {
        ConfirmDeleteDialog(
            title = "Delete Transactions",
            message = "Delete ${selectedIds.size} selected transaction${if (selectedIds.size == 1) "" else "s"}?",
            onConfirm = {
                onDeleteBulk(selectedIds.toList())
                selectedIds = emptySet()
                selectionMode = false
                showBulkDeleteConfirm = false
            },
            onDismiss = { showBulkDeleteConfirm = false }
        )
    }

    if (showDateRangePicker) {
        UrpDateRangeDialog(
            initialStartDate = state.txFilter.startDate,
            initialEndDate = state.txFilter.endDate,
            dateFormat = state.dateFormat,
            onDismiss = { showDateRangePicker = false },
            onApply = { startIso, endIso ->
                onFilterChange(state.txFilter.copy(startDate = startIso, endDate = endIso))
                showDateRangePicker = false
            }
        )
    }

    if (showAddSheet || editingTx != null) {
        val knownPayees = remember(state.transactions) {
            state.transactions.mapNotNull { it.transaction.payee?.trim()?.takeIf { p -> p.isNotEmpty() } }
                .distinct()
                .sorted()
        }
        TransactionFormModal(
            existing = editingTx,
            initialType = initialTxType,
            accounts = state.accounts.filter { !it.isArchived },
            categories = state.categories,
            tags = state.tags,
            knownPayees = knownPayees,
            dateFormat = state.dateFormat,
            onDismiss = {
                editingTx = null
                onDismissAddSheet()
            },
            onSave = { accountId, toAccountId, categoryId, txType, amount, date, time, payee, note, paymentType, status, warrantyInMonth, tagIds ->
                val existing = editingTx
                if (existing == null) {
                    onCreateTransaction(
                        CreateTransactionInput(
                            accountId = accountId,
                            toAccountId = toAccountId,
                            categoryId = categoryId,
                            txType = txType,
                            amount = amount,
                            date = date,
                            time = time,
                            payee = payee,
                            note = note,
                            paymentType = paymentType,
                            status = status,
                            warrantyInMonth = warrantyInMonth,
                            tagIds = tagIds
                        )
                    )
                } else {
                    onUpdateTransaction(
                        existing.transaction.id,
                        UpdateTransactionInput(
                            accountId = accountId,
                            toAccountId = toAccountId,
                            updateToAccountId = true,
                            categoryId = categoryId,
                            updateCategoryId = true,
                            txType = txType,
                            amount = amount,
                            date = date,
                            time = time,
                            updateTime = true,
                            payee = payee,
                            updatePayee = true,
                            note = note,
                            updateNote = true,
                            paymentType = paymentType,
                            status = status,
                            warrantyInMonth = warrantyInMonth,
                            tagIds = tagIds
                        )
                    )
                }
                editingTx = null
                onDismissAddSheet()
            },
            onDelete = editingTx?.let { item ->
                {
                    deletingTx = item
                    editingTx = null
                }
            }
        )
    }

    deletingTx?.let { item ->
        ConfirmDeleteDialog(
            title = "Delete Transaction",
            message = "Delete this ${item.transaction.txType.displayName.lowercase()} of ${CurrencyManager.formatCurrency(item.transaction.amount, item.transaction.currency, false)}?",
            onConfirm = {
                onDeleteTransaction(item.transaction.id)
                deletingTx = null
            },
            onDismiss = { deletingTx = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TransactionFormModal(
    existing: TransactionWithDetails?,
    initialType: TransactionType = TransactionType.EXPENSE,
    accounts: List<Account>,
    categories: List<Category>,
    tags: List<Tag> = emptyList(),
    knownPayees: List<String> = emptyList(),
    dateFormat: String = "YYYY-MM-DD",
    onDismiss: () -> Unit,
    onSave: (
        accountId: String,
        toAccountId: String?,
        categoryId: String?,
        txType: TransactionType,
        amount: Double,
        date: String,
        time: String?,
        payee: String?,
        note: String?,
        paymentType: PaymentType,
        status: TransactionStatus,
        warrantyInMonth: Int,
        tagIds: List<String>
    ) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    val tx = existing?.transaction
    var txType by remember { mutableStateOf(tx?.txType ?: initialType) }
    var amountStr by remember { mutableStateOf(tx?.amount?.let { CurrencyManager.formatDecimal(it) } ?: "") }
    var accountId by remember { mutableStateOf(tx?.accountId ?: accounts.firstOrNull()?.id ?: "") }
    var toAccountId by remember { mutableStateOf(tx?.toAccountId ?: accounts.getOrNull(1)?.id ?: "") }
    var categoryId by remember { mutableStateOf(tx?.categoryId) }
    var dateStr by remember { mutableStateOf(tx?.date ?: LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)) }
    var timeStr by remember { mutableStateOf(tx?.time ?: LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))) }
    var payee by remember { mutableStateOf(tx?.payee ?: "") }
    var note by remember { mutableStateOf(tx?.note ?: "") }
    var paymentType by remember { mutableStateOf(tx?.paymentType ?: PaymentType.CASH) }
    var status by remember { mutableStateOf(tx?.status ?: TransactionStatus.CLEARED) }
    var warrantyStr by remember { mutableStateOf(if ((tx?.warrantyInMonth ?: 0) > 0) tx!!.warrantyInMonth.toString() else "") }
    var selectedTagIds by remember { mutableStateOf(tx?.tagIds ?: emptyList()) }

    var showDialerSheet by remember { mutableStateOf(false) }
    var showDateTimeSheet by remember { mutableStateOf(false) }
    var dateTimeSheetStartOnTime by remember { mutableStateOf(false) }
    var showAccountSheet by remember { mutableStateOf(false) }
    var showToAccountSheet by remember { mutableStateOf(false) }
    var showCategorySheet by remember { mutableStateOf(false) }
    var showPaymentMethodSheet by remember { mutableStateOf(false) }
    var showWarrantySheet by remember { mutableStateOf(false) }
    var showCustomWarrantyDialog by remember { mutableStateOf(false) }
    var showTagsSheet by remember { mutableStateOf(false) }
    var payeeFocused by remember { mutableStateOf(false) }

    val payeeSuggestions = remember(payee, knownPayees) {
        val q = payee.trim()
        if (q.isEmpty()) {
            knownPayees.take(4)
        } else {
            knownPayees.filter { it.contains(q, ignoreCase = true) && !it.equals(q, ignoreCase = true) }.take(5)
        }
    }

    val colors = LocalUrpColors.current
    val accCurrency = accounts.firstOrNull { it.id == accountId }?.currency ?: "BDT"
    val currencySymbol = CurrencyManager.getCurrencySymbol(accCurrency)
    val resolvedAmount = evaluateAmountExpression(amountStr)?.toDoubleOrNull() ?: 0.0

    val selectedAccount = accounts.firstOrNull { it.id == accountId }
    val selectedToAccount = accounts.firstOrNull { it.id == toAccountId }
    val filteredCats = categories.filter {
        if (txType == TransactionType.INCOME) it.categoryType == CategoryType.INCOME
        else it.categoryType == CategoryType.EXPENSE
    }
    val selectedCategory = filteredCats.firstOrNull { it.id == categoryId }
    val availableTags = tags.filter { it.status == TagStatus.ACTIVE || selectedTagIds.contains(it.id) }
    val selectedTags = availableTags.filter { selectedTagIds.contains(it.id) }
    val txTypes = TransactionType.entries
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(
        initialPage = txTypes.indexOf(txType).coerceAtLeast(0),
        pageCount = { txTypes.size }
    )
    LaunchedEffect(pagerState.currentPage) {
        txType = txTypes[pagerState.currentPage]
    }

    UrpFullScreenModal(onDismiss = onDismiss) {
        // Top Bar: Close X (left), 3-way UrpSegmentedPill (center), soft-rose Trash (right, Edit mode)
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
                options = txTypes.map { it to it.displayName },
                selected = txType,
                onSelect = { selected ->
                    txType = selected
                    scope.launch { pagerState.animateScrollToPage(txTypes.indexOf(selected)) }
                },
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

        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) { page ->
            val pageTxType = txTypes[page]
            val pageFilteredCats = categories.filter {
                if (pageTxType == TransactionType.INCOME) it.categoryType == CategoryType.INCOME
                else it.categoryType == CategoryType.EXPENSE
            }
            val pageSelectedCategory = pageFilteredCats.firstOrNull { it.id == categoryId }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
            // Hero Amount + Date/Time Card
            UrpBentoCard(
                cornerRadius = 24.dp,
                subtleGradient = true,
                contentPadding = PaddingValues(18.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { showDialerSheet = true }
                            .padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (amountStr.isBlank()) "$currencySymbol 0.00" else CurrencyManager.formatCurrency(resolvedAmount, accCurrency, false),
                            style = UrpTextStyles.amountHero,
                            color = if (amountStr.isBlank()) colors.textMuted else colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.width(10.dp))
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(colors.cardSurfaceSubtle)
                                .border(1.dp, colors.cardBorder, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Calculate,
                                contentDescription = "Open Dialer",
                                tint = colors.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    // Two separate compact side-by-side pills for Date and Time
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(colors.cardSurfaceSubtle)
                                .border(1.dp, colors.cardBorder, CircleShape)
                                .clickable {
                                    dateTimeSheetStartOnTime = false
                                    showDateTimeSheet = true
                                }
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.CalendarToday, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(14.dp))
                            Text(
                                DateFormatUtils.formatDate(dateStr, dateFormat),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary
                            )
                        }
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(colors.cardSurfaceSubtle)
                                .border(1.dp, colors.cardBorder, CircleShape)
                                .clickable {
                                    dateTimeSheetStartOnTime = true
                                    showDateTimeSheet = true
                                }
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.AccessTime, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(14.dp))
                            Text(
                                DateFormatUtils.formatTime12h(timeStr),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary
                            )
                        }
                    }
                }
            }

            // 2-Column Bento Selectors: Account & Category (or From & To Account)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                UrpBentoCard(
                    modifier = Modifier.weight(1f),
                    cornerRadius = 18.dp,
                    contentPadding = PaddingValues(14.dp),
                    onClick = { showAccountSheet = true }
                ) {
                    Text(
                        if (pageTxType == TransactionType.TRANSFER) "From Account" else "Account",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted
                    )
                    Spacer(Modifier.height(6.dp))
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
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(18.dp))
                    }
                }

                if (pageTxType == TransactionType.TRANSFER) {
                    UrpBentoCard(
                        modifier = Modifier.weight(1f),
                        cornerRadius = 18.dp,
                        contentPadding = PaddingValues(14.dp),
                        onClick = { showToAccountSheet = true }
                    ) {
                        Text(
                            "To Account",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                selectedToAccount?.name ?: "External",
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
                } else {
                    UrpBentoCard(
                        modifier = Modifier.weight(1f),
                        cornerRadius = 18.dp,
                        contentPadding = PaddingValues(14.dp),
                        onClick = { showCategorySheet = true }
                    ) {
                        Text(
                            "Category",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                pageSelectedCategory?.name ?: "Uncategorized",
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
            }

            // Unified Payee & Note Card
            UrpBentoCard(
                cornerRadius = 18.dp,
                contentPadding = PaddingValues(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Payee / Merchant", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                        BasicTextField(
                            value = payee,
                            onValueChange = { payee = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                color = colors.textPrimary,
                                fontWeight = FontWeight.Medium
                            ),
                            cursorBrush = SolidColor(colors.primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .onFocusChanged { payeeFocused = it.isFocused },
                            decorationBox = { inner ->
                                if (payee.isEmpty()) {
                                    Text("e.g. Grocery, Uber, Landlord", style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
                                }
                                inner()
                            }
                        )
                        if (payeeFocused && payeeSuggestions.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp)
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                payeeSuggestions.forEach { suggestion ->
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(colors.cardSurfaceSubtle)
                                            .border(1.dp, colors.cardBorder, CircleShape)
                                            .clickable { payee = suggestion }
                                            .padding(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text(suggestion, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = colors.cardBorder)

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Note", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                        BasicTextField(
                            value = note,
                            onValueChange = { note = it },
                            maxLines = 3,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary),
                            cursorBrush = SolidColor(colors.primary),
                            modifier = Modifier.fillMaxWidth(),
                            decorationBox = { inner ->
                                if (note.isEmpty()) {
                                    Text("Add optional note...", style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
                                }
                                inner()
                            }
                        )
                    }
                }
            }

            // Compact Parameters Row: Payment Method, Warranty, Tags
            UrpBentoCard(
                cornerRadius = 18.dp,
                contentPadding = PaddingValues(14.dp)
            ) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Payment Method Pill
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(colors.cardSurfaceSubtle)
                            .border(1.dp, colors.cardBorder, CircleShape)
                            .clickable { showPaymentMethodSheet = true }
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Text(
                            paymentType.displayName,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary
                        )
                    }

                    // Warranty Pill (Expense only)
                    if (pageTxType == TransactionType.EXPENSE) {
                        val wMonths = warrantyStr.toIntOrNull() ?: 0
                        val wLabel = if (wMonths > 0) "${wMonths}m warranty" else "Warranty"
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (wMonths > 0) colors.infoSubtle else colors.cardSurfaceSubtle)
                                .border(1.dp, if (wMonths > 0) colors.info.copy(alpha = 0.35f) else colors.cardBorder, CircleShape)
                                .clickable { showWarrantySheet = true }
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Text(
                                wLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (wMonths > 0) colors.info else colors.textSecondary
                            )
                        }
                    }

                    // Selected Tag Pills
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

                    // + Tags Pill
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
            }
        }

        Spacer(Modifier.height(12.dp))

        // Primary CTA: Full-width invertedSurface pill button
        val canSave = resolvedAmount > 0.0 && accountId.isNotBlank()
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .clip(CircleShape)
                .background(if (canSave) colors.invertedSurface else colors.cardSurfaceSubtle)
                .clickable(enabled = canSave) {
                    val amt = evaluateAmountExpression(amountStr)?.toDoubleOrNull() ?: return@clickable
                    if (amt <= 0.0 || accountId.isBlank()) return@clickable
                    if (txType == TransactionType.TRANSFER && toAccountId.isNotBlank() && toAccountId == accountId) return@clickable
                    val warranty = if (txType == TransactionType.EXPENSE) (warrantyStr.toIntOrNull() ?: 0).coerceAtLeast(0) else 0
                    onSave(
                        accountId,
                        if (txType == TransactionType.TRANSFER) toAccountId.takeIf { it.isNotBlank() } else null,
                        if (txType == TransactionType.TRANSFER) null else categoryId,
                        txType,
                        amt,
                        dateStr,
                        timeStr.takeIf { it.isNotBlank() },
                        payee.takeIf { it.isNotBlank() },
                        note.takeIf { it.isNotBlank() },
                        paymentType,
                        status,
                        warranty,
                        selectedTagIds
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (existing == null) "Add Transaction" else "Update Transaction",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = if (canSave) colors.onInvertedSurface else colors.textMuted
            )
        }
    }

    // Bottom Sheets
    if (showDialerSheet) {
        ArithmeticDialerSheet(
            initialAmount = amountStr,
            currencyCode = accCurrency,
            title = "Transaction Amount",
            onDismiss = { showDialerSheet = false },
            onDone = { res ->
                amountStr = res
                showDialerSheet = false
            }
        )
    }

    if (showDateTimeSheet) {
        CalendarDateTimeSheet(
            initialIsoDate = dateStr,
            initialTime24 = timeStr,
            showTimePicker = true,
            startOnTime = dateTimeSheetStartOnTime,
            onDismiss = { showDateTimeSheet = false },
            onApply = { pickedDate, pickedTime ->
                dateStr = pickedDate
                timeStr = pickedTime
                showDateTimeSheet = false
            }
        )
    }

    if (showAccountSheet) {
        UrpPickerSheet(
            title = if (txType == TransactionType.TRANSFER) "From Account" else "Select Account",
            options = accounts.map { acc ->
                PickerOption(
                    value = acc.id,
                    title = acc.name,
                    subtitle = "${acc.accountType.displayName} • ${CurrencyManager.formatCurrency(acc.balance, acc.currency, false)}",
                    badgeColor = parseHexColor(acc.color, colors.primary)
                )
            },
            selectedValue = accountId,
            onSelect = { newId ->
                if (txType == TransactionType.TRANSFER && newId == toAccountId) {
                    val prevFrom = accountId
                    accountId = newId
                    toAccountId = prevFrom
                } else {
                    accountId = newId
                }
            },
            onDismiss = { showAccountSheet = false }
        )
    }

    if (showToAccountSheet) {
        UrpPickerSheet(
            title = "To Account",
            options = listOf(
                PickerOption(
                    value = "",
                    title = "External (no destination account)",
                    subtitle = "Record an outgoing external transfer",
                    badgeColor = colors.textMuted
                )
            ) + accounts.map { acc ->
                PickerOption(
                    value = acc.id,
                    title = acc.name,
                    subtitle = "${acc.accountType.displayName} • ${CurrencyManager.formatCurrency(acc.balance, acc.currency, false)}",
                    badgeColor = parseHexColor(acc.color, colors.info)
                )
            },
            selectedValue = toAccountId,
            onSelect = { newId ->
                if (newId.isNotBlank() && newId == accountId) {
                    val prevTo = toAccountId
                    if (prevTo.isNotBlank()) {
                        toAccountId = newId
                        accountId = prevTo
                    }
                } else {
                    toAccountId = newId
                }
            },
            onDismiss = { showToAccountSheet = false }
        )
    }

    if (showCategorySheet) {
        UrpPickerSheet(
            title = "Select Category",
            options = listOf(PickerOption<String?>(null, "Uncategorized", null, colors.textMuted)) +
                filteredCats.map { cat ->
                    PickerOption<String?>(
                        value = cat.id,
                        title = cat.name,
                        badgeColor = parseHexColor(cat.color, colors.primary)
                    )
                },
            selectedValue = categoryId,
            onSelect = { categoryId = it },
            onDismiss = { showCategorySheet = false }
        )
    }

    if (showPaymentMethodSheet) {
        UrpPickerSheet(
            title = "Payment Method",
            options = PaymentType.entries.map { PickerOption(it, it.displayName) },
            selectedValue = paymentType,
            onSelect = { paymentType = it },
            onDismiss = { showPaymentMethodSheet = false }
        )
    }

    if (showWarrantySheet) {
        val warrantyOptions = listOf(
            PickerOption("0", "No Warranty"),
            PickerOption("3", "3 Months"),
            PickerOption("6", "6 Months"),
            PickerOption("12", "12 Months (1 Year)"),
            PickerOption("24", "24 Months (2 Years)"),
            PickerOption("36", "36 Months (3 Years)"),
            PickerOption("60", "60 Months (5 Years)"),
            PickerOption("custom", "Custom Months...")
        )
        UrpPickerSheet(
            title = "Warranty Period",
            options = warrantyOptions,
            selectedValue = warrantyStr.ifBlank { "0" },
            onSelect = { sel ->
                if (sel == "custom") {
                    showCustomWarrantyDialog = true
                } else {
                    warrantyStr = if (sel == "0") "" else sel
                }
            },
            onDismiss = { showWarrantySheet = false }
        )
    }

    if (showCustomWarrantyDialog) {
        var tempMonths by remember { mutableStateOf(warrantyStr) }
        AlertDialog(
            onDismissRequest = { showCustomWarrantyDialog = false },
            containerColor = colors.cardSurface,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Custom Warranty", fontWeight = FontWeight.Bold, color = colors.textPrimary) },
            text = {
                OutlinedTextField(
                    value = tempMonths,
                    onValueChange = { v -> tempMonths = v.filter { it.isDigit() } },
                    label = { Text("Months") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        warrantyStr = tempMonths
                        showCustomWarrantyDialog = false
                    },
                    shape = CircleShape
                ) { Text("Apply") }
            },
            dismissButton = {
                TextButton(onClick = { showCustomWarrantyDialog = false }) { Text("Cancel") }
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
private fun LedgerFilterChip(
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalUrpColors.current
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (active) colors.invertedSurface else colors.cardSurface)
            .border(1.dp, if (active) colors.invertedSurface else colors.cardBorder, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            color = if (active) colors.onInvertedSurface else colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Icon(
            Icons.Default.KeyboardArrowDown,
            contentDescription = null,
            tint = if (active) colors.onInvertedSurface else colors.textMuted,
            modifier = Modifier.size(14.dp)
        )
    }
}
