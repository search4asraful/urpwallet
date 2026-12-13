package io.github.search4asraful.urpwallet.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.search4asraful.urpwallet.data.model.Account
import io.github.search4asraful.urpwallet.data.model.CreateDebtInput
import io.github.search4asraful.urpwallet.data.model.Debt
import io.github.search4asraful.urpwallet.data.model.DebtStatus
import io.github.search4asraful.urpwallet.data.model.DebtType
import io.github.search4asraful.urpwallet.data.model.UpdateDebtInput
import io.github.search4asraful.urpwallet.logic.CurrencyManager
import io.github.search4asraful.urpwallet.logic.DateFormatUtils
import io.github.search4asraful.urpwallet.ui.WalletUiState
import io.github.search4asraful.urpwallet.ui.components.ArithmeticDialerSheet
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
import io.github.search4asraful.urpwallet.ui.theme.LocalUrpColors
import io.github.search4asraful.urpwallet.ui.theme.UrpTextStyles

private enum class DebtFilterMode { ALL, OWED_TO_ME, I_OWE, SETTLED }

@Composable
fun DebtsScreen(
    state: WalletUiState,
    onCreateDebt: (CreateDebtInput) -> Unit,
    onUpdateDebt: (String, UpdateDebtInput) -> Unit,
    onDeleteDebt: (String) -> Unit,
    onRecordPayment: (String, Double, String?) -> Unit
) {
    val colors = LocalUrpColors.current
    var filterMode by remember { mutableStateOf(DebtFilterMode.ALL) }
    var showAdd by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Debt?>(null) }
    var repaying by remember { mutableStateOf<Debt?>(null) }
    var deleting by remember { mutableStateOf<Debt?>(null) }

    val displayed = remember(state.debts, filterMode) {
        when (filterMode) {
            DebtFilterMode.ALL -> state.debts
            DebtFilterMode.OWED_TO_ME -> state.debts.filter { it.debtType == DebtType.LOAN_OWED_TO_ME && it.status == DebtStatus.ACTIVE }
            DebtFilterMode.I_OWE -> state.debts.filter { it.debtType == DebtType.DEBT_I_OWE && it.status == DebtStatus.ACTIVE }
            DebtFilterMode.SETTLED -> state.debts.filter { it.status == DebtStatus.SETTLED }
        }
    }
    val owedToMe = state.debts.filter { it.debtType == DebtType.LOAN_OWED_TO_ME && it.status == DebtStatus.ACTIVE }
        .sumOf { d ->
            val rem = (d.amount - d.settledAmount).coerceAtLeast(0.0)
            val dCurr = d.currency?.takeIf { it.isNotBlank() } ?: state.baseCurrency
            CurrencyManager.convertCurrency(rem, dCurr, state.baseCurrency)
        }
    val iOwe = state.debts.filter { it.debtType == DebtType.DEBT_I_OWE && it.status == DebtStatus.ACTIVE }
        .sumOf { d ->
            val rem = (d.amount - d.settledAmount).coerceAtLeast(0.0)
            val dCurr = d.currency?.takeIf { it.isNotBlank() } ?: state.baseCurrency
            CurrencyManager.convertCurrency(rem, dCurr, state.baseCurrency)
        }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 2-Column Summary Bento
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                UrpBentoCard(
                    modifier = Modifier.weight(1f),
                    cornerRadius = 18.dp,
                    containerColor = colors.primarySubtle.copy(alpha = if (colors.isDark) 0.5f else 0.7f),
                    borderColor = colors.primary.copy(alpha = 0.25f),
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Text("Owed to You", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                    Spacer(Modifier.height(6.dp))
                    UrpAmountText(
                        amount = owedToMe,
                        currency = state.baseCurrency,
                        style = UrpTextStyles.amountLarge,
                        color = colors.primary
                    )
                }
                UrpBentoCard(
                    modifier = Modifier.weight(1f),
                    cornerRadius = 18.dp,
                    containerColor = colors.dangerSubtle.copy(alpha = if (colors.isDark) 0.5f else 0.7f),
                    borderColor = colors.danger.copy(alpha = 0.25f),
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Text("You Owe", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                    Spacer(Modifier.height(6.dp))
                    UrpAmountText(
                        amount = iOwe,
                        currency = state.baseCurrency,
                        style = UrpTextStyles.amountLarge,
                        color = colors.danger
                    )
                }
            }
        }

        // Filter Switcher + Add Pill
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                UrpSegmentedPill(
                    options = listOf(
                        DebtFilterMode.ALL to "All",
                        DebtFilterMode.OWED_TO_ME to "Owed",
                        DebtFilterMode.I_OWE to "I Owe",
                        DebtFilterMode.SETTLED to "Settled"
                    ),
                    selected = filterMode,
                    onSelect = { filterMode = it },
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colors.invertedSurface)
                        .clickable { showAdd = true }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add Debt", tint = colors.onInvertedSurface, modifier = Modifier.size(18.dp))
                }
            }
        }

        if (displayed.isEmpty()) {
            item {
                UrpEmptyState(
                    icon = Icons.Default.Handshake,
                    title = "No debts or loans",
                    subtitle = "Keep track of money you lent or borrowed.",
                    ctaLabel = "Add Entry",
                    onCtaClick = { showAdd = true }
                )
            }
        } else {
            items(displayed, key = { it.id }) { debt ->
                val debtCurr = debt.currency?.takeIf { it.isNotBlank() } ?: state.baseCurrency
                val linkedAccountName = debt.accountId?.let { aid -> state.accounts.firstOrNull { it.id == aid }?.name }
                val remaining = (debt.amount - debt.settledAmount).coerceAtLeast(0.0)
                val progress = if (debt.amount > 0.0) (debt.settledAmount / debt.amount).toFloat() else 0f
                val accent = if (debt.debtType == DebtType.LOAN_OWED_TO_ME) colors.primary else colors.danger
                val pillBg = if (debt.debtType == DebtType.LOAN_OWED_TO_ME) colors.primarySubtle else colors.dangerSubtle

                UrpBentoCard(
                    cornerRadius = 20.dp,
                    contentPadding = PaddingValues(16.dp),
                    onClick = { editing = debt }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    debt.personName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                )
                                StatusPill(debt.status.displayName, accent, pillBg)
                            }
                            Text(
                                buildString {
                                    append(debt.debtType.displayName)
                                    if (!linkedAccountName.isNullOrBlank()) append(" • $linkedAccountName")
                                    debt.dueDate?.let { append(" • Due ${DateFormatUtils.formatDate(it, state.dateFormat)}") }
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textMuted,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                            )
                        }
                        if (debt.status == DebtStatus.ACTIVE) {
                            Spacer(Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(colors.invertedSurface)
                                    .clickable { repaying = debt }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    "Record Payment",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.onInvertedSurface
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    UrpProgressBar(progress = progress, color = accent)
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("Remaining", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                            UrpAmountText(
                                amount = remaining,
                                currency = debtCurr,
                                style = UrpTextStyles.amountSmall,
                                color = accent
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("Total", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                            UrpAmountText(
                                amount = debt.amount,
                                currency = debtCurr,
                                style = UrpTextStyles.amountSmall,
                                color = colors.textSecondary
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAdd || editing != null) {
        DebtFormModal(
            existing = editing,
            accounts = state.accounts.filter { !it.isArchived },
            baseCurrency = state.baseCurrency,
            dateFormat = state.dateFormat,
            onDismiss = {
                showAdd = false
                editing = null
            },
            onSave = { type, person, amount, currency, accountId, settled, due, notes ->
                val cur = editing
                if (cur == null) {
                    onCreateDebt(CreateDebtInput(debtType = type, personName = person, amount = amount, currency = currency, accountId = accountId, settledAmount = settled, dueDate = due, notes = notes))
                } else {
                    onUpdateDebt(cur.id, UpdateDebtInput(debtType = type, personName = person, amount = amount, currency = currency, accountId = accountId, updateAccountId = true, settledAmount = settled, dueDate = due, updateDueDate = true, notes = notes, updateNotes = true))
                }
                showAdd = false
                editing = null
            },
            onDelete = editing?.let { d ->
                {
                    deleting = d
                    editing = null
                }
            }
        )
    }

    repaying?.let { debt ->
        RepayDebtModal(
            debt = debt,
            accounts = state.accounts.filter { !it.isArchived },
            baseCurrency = state.baseCurrency,
            onDismiss = { repaying = null },
            onConfirm = { amt, accId ->
                onRecordPayment(debt.id, amt, accId)
                repaying = null
            }
        )
    }

    deleting?.let { debt ->
        ConfirmDeleteDialog(
            title = "Delete Record",
            message = "Delete debt record with '${debt.personName}'?",
            onConfirm = {
                onDeleteDebt(debt.id)
                deleting = null
            },
            onDismiss = { deleting = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DebtFormModal(
    existing: Debt?,
    accounts: List<Account>,
    baseCurrency: String = "BDT",
    dateFormat: String = "YYYY-MM-DD",
    onDismiss: () -> Unit,
    onSave: (DebtType, String, Double, String, String?, Double, String?, String?) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    var type by remember { mutableStateOf(existing?.debtType ?: DebtType.DEBT_I_OWE) }
    var person by remember { mutableStateOf(existing?.personName ?: "") }
    var amountStr by remember { mutableStateOf(existing?.amount?.let { CurrencyManager.formatDecimal(it) } ?: "") }
    var accountId by remember { mutableStateOf(existing?.accountId ?: "") }
    var currency by remember {
        mutableStateOf(
            existing?.currency?.takeIf { it.isNotBlank() }
                ?: accounts.firstOrNull { it.id == accountId }?.currency
                ?: baseCurrency
        )
    }
    var settledStr by remember { mutableStateOf(CurrencyManager.formatDecimal(existing?.settledAmount ?: 0.0)) }
    var dueDate by remember { mutableStateOf(existing?.dueDate ?: "") }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var showAmountDialer by remember { mutableStateOf(false) }
    var showSettledDialer by remember { mutableStateOf(false) }
    var showAccountSheet by remember { mutableStateOf(false) }
    var showCurrencySheet by remember { mutableStateOf(false) }

    val colors = LocalUrpColors.current
    val currSymbol = CurrencyManager.getCurrencySymbol(currency)
    val canSave = person.isNotBlank() && (amountStr.toDoubleOrNull() ?: 0.0) > 0.0

    UrpFullScreenModal(onDismiss = onDismiss) {
        // Compact Top Bar: Close X, 2-way UrpSegmentedPill (I Owe | Owed to Me), Delete Trash (edit mode)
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
                options = listOf(DebtType.DEBT_I_OWE to "I Owe", DebtType.LOAN_OWED_TO_ME to "Owed to Me"),
                selected = type,
                onSelect = { type = it },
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
            // 2-Column Hero Amount Row: Total Amount & Already Settled
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                UrpBentoCard(
                    modifier = Modifier.weight(1f),
                    cornerRadius = 20.dp,
                    subtleGradient = true,
                    contentPadding = PaddingValues(14.dp),
                    onClick = { showAmountDialer = true }
                ) {
                    Text("Total Amount", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (amountStr.isBlank()) "$currSymbol 0" else "$currSymbol $amountStr",
                        style = UrpTextStyles.amountLarge,
                        color = if (amountStr.isBlank()) colors.textMuted else colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                UrpBentoCard(
                    modifier = Modifier.weight(1f),
                    cornerRadius = 20.dp,
                    subtleGradient = true,
                    contentPadding = PaddingValues(14.dp),
                    onClick = { showSettledDialer = true }
                ) {
                    Text("Already Settled", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (settledStr.isBlank()) "$currSymbol 0" else "$currSymbol $settledStr",
                        style = UrpTextStyles.amountLarge,
                        color = colors.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Unified Person Name & Notes Card
            UrpBentoCard(cornerRadius = 18.dp, contentPadding = PaddingValues(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Person Name", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                        BasicTextField(
                            value = person,
                            onValueChange = { person = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                color = colors.textPrimary,
                                fontWeight = FontWeight.SemiBold
                            ),
                            cursorBrush = SolidColor(colors.primary),
                            modifier = Modifier.fillMaxWidth(),
                            decorationBox = { inner ->
                                if (person.isEmpty()) {
                                    Text("e.g. Alex, Sarah, John", style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
                                }
                                inner()
                            }
                        )
                    }
                    HorizontalDivider(color = colors.cardBorder)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Notes (optional)", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                        BasicTextField(
                            value = notes,
                            onValueChange = { notes = it },
                            maxLines = 2,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary),
                            cursorBrush = SolidColor(colors.primary),
                            modifier = Modifier.fillMaxWidth(),
                            decorationBox = { inner ->
                                if (notes.isEmpty()) {
                                    Text("Add optional note...", style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
                                }
                                inner()
                            }
                        )
                    }
                }
            }

            // 2-Column Bento Row: Linked Account & Currency
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                UrpBentoCard(
                    modifier = Modifier.weight(1.4f),
                    cornerRadius = 18.dp,
                    contentPadding = PaddingValues(14.dp),
                    onClick = { showAccountSheet = true }
                ) {
                    Text(
                        if (existing == null) "Account (records tx)" else "Linked Account",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            accounts.firstOrNull { it.id == accountId }?.name ?: "None",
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
                UrpBentoCard(
                    modifier = Modifier.weight(0.8f),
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
                        Text(currency, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                        Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(18.dp))
                    }
                }
            }

            UrpDatePickerField(
                label = "Due Date",
                isoDate = dueDate,
                dateFormat = dateFormat,
                optional = true,
                onDateSelected = { dueDate = it },
                modifier = Modifier.fillMaxWidth()
            )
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
                    val set = settledStr.toDoubleOrNull() ?: 0.0
                    if (person.isNotBlank() && amt > 0.0) {
                        onSave(type, person.trim(), amt, currency, accountId.takeIf { it.isNotBlank() }, set, dueDate.takeIf { it.isNotBlank() }, notes.takeIf { it.isNotBlank() })
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (existing == null) "Save Record" else "Update Record",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = if (canSave) colors.onInvertedSurface else colors.textMuted
            )
        }
    }

    if (showAmountDialer) {
        ArithmeticDialerSheet(
            initialAmount = amountStr,
            currencyCode = currency,
            title = "Total Amount",
            onDismiss = { showAmountDialer = false },
            onDone = { res ->
                amountStr = res
                showAmountDialer = false
            }
        )
    }

    if (showSettledDialer) {
        ArithmeticDialerSheet(
            initialAmount = settledStr,
            currencyCode = currency,
            title = "Already Settled",
            onDismiss = { showSettledDialer = false },
            onDone = { res ->
                settledStr = res
                showSettledDialer = false
            }
        )
    }

    if (showAccountSheet) {
        UrpPickerSheet(
            title = "Linked Account",
            options = listOf(PickerOption("", "None (no transaction)")) +
                accounts.map { PickerOption(it.id, it.name, "${it.accountType.displayName} • ${it.currency}") },
            selectedValue = accountId,
            onSelect = { newId ->
                accountId = newId
                accounts.firstOrNull { it.id == newId }?.let { acc -> currency = acc.currency }
            },
            onDismiss = { showAccountSheet = false }
        )
    }

    if (showCurrencySheet) {
        UrpPickerSheet(
            title = "Currency",
            options = CurrencyManager.SUPPORTED_CURRENCIES.map { PickerOption(it.code, it.code, it.label) },
            selectedValue = currency,
            onSelect = { currency = it },
            onDismiss = { showCurrencySheet = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RepayDebtModal(
    debt: Debt,
    accounts: List<Account>,
    baseCurrency: String = "BDT",
    onDismiss: () -> Unit,
    onConfirm: (Double, String?) -> Unit
) {
    val colors = LocalUrpColors.current
    val debtCurr = debt.currency?.takeIf { it.isNotBlank() } ?: baseCurrency
    val remaining = (debt.amount - debt.settledAmount).coerceAtLeast(0.0)
    var payStr by remember { mutableStateOf(CurrencyManager.formatDecimal(remaining)) }
    var accountId by remember { mutableStateOf(debt.accountId ?: accounts.firstOrNull()?.id ?: "") }
    var showAccountSheet by remember { mutableStateOf(false) }
    var showOverRepayWarning by remember { mutableStateOf(false) }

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
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Record Payment", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                Text(debt.personName, style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
            }

            UrpAmountInputCard(
                label = "Payment Amount",
                value = payStr,
                onValueChange = { payStr = it },
                currencySymbol = CurrencyManager.getCurrencySymbol(debtCurr),
                accentColor = colors.primary
            )

            UrpBentoCard(
                cornerRadius = 18.dp,
                contentPadding = PaddingValues(14.dp),
                onClick = { showAccountSheet = true }
            ) {
                Text("Linked Account (Optional)", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        accounts.firstOrNull { it.id == accountId }?.name ?: "None (no transaction)",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                    Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(18.dp))
                }
            }

            val amt = payStr.toDoubleOrNull() ?: 0.0
            val isOverRepayment = amt > remaining + 0.0001 && remaining >= 0.0
            if (isOverRepayment) {
                Text(
                    text = "This exceeds the remaining balance (${CurrencyManager.formatCurrency(remaining, debtCurr, false)}). You will be asked to confirm.",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.warning
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .clip(CircleShape)
                    .background(if (amt > 0.0) colors.invertedSurface else colors.cardSurfaceSubtle)
                    .clickable(enabled = amt > 0.0) {
                        if (amt <= 0.0) return@clickable
                        if (isOverRepayment) {
                            showOverRepayWarning = true
                        } else {
                            onConfirm(amt, accountId.takeIf { it.isNotBlank() })
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "Record Payment",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (amt > 0.0) colors.onInvertedSurface else colors.textMuted
                )
            }
            Spacer(Modifier.height(10.dp))
        }
    }

    if (showAccountSheet) {
        UrpPickerSheet(
            title = "Select Account",
            options = listOf(PickerOption("", "None (no transaction)")) +
                accounts.map { PickerOption(it.id, it.name, "${it.accountType.displayName} • ${it.currency}") },
            selectedValue = accountId,
            onSelect = { accountId = it },
            onDismiss = { showAccountSheet = false }
        )
    }

    if (showOverRepayWarning) {
        val amt = payStr.toDoubleOrNull() ?: 0.0
        val excess = (amt - remaining).coerceAtLeast(0.0)
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showOverRepayWarning = false },
            containerColor = colors.cardSurface,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            title = { Text("Over-repayment warning", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "You are recording ${CurrencyManager.formatCurrency(amt, debtCurr, false)}, which is ${CurrencyManager.formatCurrency(excess, debtCurr, false)} more than the remaining balance of ${CurrencyManager.formatCurrency(remaining, debtCurr, false)}. Record it anyway?"
                )
            },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = {
                    showOverRepayWarning = false
                    onConfirm(amt, accountId.takeIf { it.isNotBlank() })
                }) {
                    Text("Record Anyway", color = colors.warning, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { showOverRepayWarning = false }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        )
    }
}
