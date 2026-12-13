package io.github.search4asraful.urpwallet.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.search4asraful.urpwallet.data.model.Account
import io.github.search4asraful.urpwallet.data.model.AccountType
import io.github.search4asraful.urpwallet.data.model.CreateAccountInput
import io.github.search4asraful.urpwallet.data.model.UpdateAccountInput
import io.github.search4asraful.urpwallet.logic.CurrencyManager
import io.github.search4asraful.urpwallet.ui.WalletUiState
import io.github.search4asraful.urpwallet.ui.components.ArithmeticDialerSheet
import io.github.search4asraful.urpwallet.ui.components.ConfirmDeleteDialog
import io.github.search4asraful.urpwallet.ui.components.PickerOption
import io.github.search4asraful.urpwallet.ui.components.StatusPill
import io.github.search4asraful.urpwallet.ui.components.UrpAmountInputCard
import io.github.search4asraful.urpwallet.ui.components.UrpAmountText
import io.github.search4asraful.urpwallet.ui.components.UrpBentoCard
import io.github.search4asraful.urpwallet.ui.components.UrpEmptyState
import io.github.search4asraful.urpwallet.ui.components.UrpFullScreenModal
import io.github.search4asraful.urpwallet.ui.components.UrpModalActionBar
import io.github.search4asraful.urpwallet.ui.components.UrpModalHeader
import io.github.search4asraful.urpwallet.ui.components.UrpPickerSheet
import io.github.search4asraful.urpwallet.ui.components.iconForName
import io.github.search4asraful.urpwallet.ui.components.parseHexColor
import io.github.search4asraful.urpwallet.ui.theme.LocalUrpColors
import io.github.search4asraful.urpwallet.ui.theme.UrpTextStyles

@Composable
fun AccountsScreen(
    state: WalletUiState,
    onCreateAccount: (CreateAccountInput) -> Unit,
    onUpdateAccount: (String, UpdateAccountInput) -> Unit,
    onDeleteAccount: (String) -> Unit,
    onRecalculateAccount: (String, Double?) -> Unit = { _, _ -> }
) {
    val colors = LocalUrpColors.current
    var showAdd by remember { mutableStateOf(false) }
    var editingId by remember { mutableStateOf<String?>(null) }
    val editing = remember(editingId, state.accounts) {
        editingId?.let { id -> state.accounts.firstOrNull { it.id == id } }
    }
    var deleting by remember { mutableStateOf<Account?>(null) }
    var showArchived by remember { mutableStateOf(false) }

    val active = remember(state.accounts) { state.accounts.filter { !it.isArchived } }
    val groupedActive = remember(active) { active.groupBy { it.accountType } }
    val archived = remember(state.accounts) { state.accounts.filter { it.isArchived } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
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
                        Text("Total Net Worth", style = MaterialTheme.typography.labelLarge, color = colors.textMuted)
                        UrpAmountText(
                            amount = state.netWorth,
                            currency = state.baseCurrency,
                            style = UrpTextStyles.amountHero,
                            color = colors.textPrimary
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
                            Text("New", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = colors.onInvertedSurface)
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = colors.cardBorder)
                Spacer(Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(colors.primary))
                        Text("Assets", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                        UrpAmountText(
                            amount = state.totalAssets,
                            currency = state.baseCurrency,
                            style = UrpTextStyles.amountSmall,
                            color = colors.textPrimary
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(colors.danger))
                        Text("Liabilities", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                        UrpAmountText(
                            amount = state.totalLiabilities,
                            currency = state.baseCurrency,
                            style = UrpTextStyles.amountSmall,
                            color = colors.textPrimary
                        )
                    }
                }
            }
        }

        if (state.accounts.isEmpty()) {
            item {
                UrpEmptyState(
                    icon = Icons.Default.AccountBalanceWallet,
                    title = "No accounts yet",
                    subtitle = "Add your bank, cash, savings, or credit card accounts.",
                    ctaLabel = "Add Account",
                    onCtaClick = { showAdd = true }
                )
            }
        } else {
            groupedActive.forEach { (type, accs) ->
                item(key = "group_${type.name}") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            type.displayName,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.textMuted,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                        UrpBentoCard(cornerRadius = 20.dp, contentPadding = PaddingValues(0.dp)) {
                            accs.forEachIndexed { idx, acc ->
                                AccountRowContent(
                                    acc = acc,
                                    onClick = { editingId = acc.id },
                                    onRecalculate = { onRecalculateAccount(acc.id, null) }
                                )
                                if (idx < accs.lastIndex) {
                                    HorizontalDivider(modifier = Modifier.padding(horizontal = 14.dp), color = colors.cardBorder)
                                }
                            }
                        }
                    }
                }
            }

            if (archived.isNotEmpty()) {
                item {
                    UrpBentoCard(cornerRadius = 20.dp, contentPadding = PaddingValues(0.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showArchived = !showArchived }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Archived (${archived.size})",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = colors.textMuted
                            )
                            Icon(
                                if (showArchived) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = null,
                                tint = colors.textMuted
                            )
                        }
                        if (showArchived) {
                            HorizontalDivider(color = colors.cardBorder)
                            archived.forEachIndexed { idx, acc ->
                                AccountRowContent(
                                    acc = acc,
                                    onClick = { editingId = acc.id },
                                    onRecalculate = { onRecalculateAccount(acc.id, null) }
                                )
                                if (idx < archived.lastIndex) {
                                    HorizontalDivider(modifier = Modifier.padding(horizontal = 14.dp), color = colors.cardBorder)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAdd || editing != null) {
        AccountFormModal(
            existing = editing,
            defaultCurrency = state.baseCurrency,
            onDismiss = {
                showAdd = false
                editingId = null
            },
            onSave = { name, type, currency, initialBalance, balance, color, isArch ->
                val cur = editing
                val icon = defaultIconForAccountType(type)
                if (cur == null) {
                    val init = initialBalance ?: 0.0
                    onCreateAccount(
                        CreateAccountInput(
                            name = name,
                            accountType = type,
                            currency = currency,
                            balance = init,
                            initialBalance = init,
                            color = color,
                            icon = icon
                        )
                    )
                } else {
                    onUpdateAccount(
                        cur.id,
                        UpdateAccountInput(
                            name = name,
                            accountType = type,
                            currency = currency,
                            balance = balance,
                            initialBalance = initialBalance,
                            color = color,
                            icon = icon,
                            isArchived = isArch
                        )
                    )
                }
                showAdd = false
                editingId = null
            },
            onDelete = editing?.let { acc ->
                {
                    deleting = acc
                    editingId = null
                }
            }
        )
    }

    deleting?.let { acc ->
        ConfirmDeleteDialog(
            title = "Delete Account",
            message = "Deleting '${acc.name}' will also delete its transactions. Continue?",
            onConfirm = {
                onDeleteAccount(acc.id)
                deleting = null
            },
            onDismiss = { deleting = null }
        )
    }
}

private fun defaultIconForAccountType(type: AccountType): String = when (type) {
    AccountType.CASH -> "Wallet"
    AccountType.BANK -> "Landmark"
    AccountType.MFS -> "Smartphone"
    AccountType.CREDIT_CARD -> "CreditCard"
    AccountType.SAVINGS -> "PiggyBank"
    AccountType.INVESTMENT -> "TrendingUp"
    AccountType.CRYPTO -> "Crypto"
    AccountType.LOAN -> "AttachMoney"
}

@Composable
private fun AccountRowContent(
    acc: Account,
    onClick: () -> Unit,
    onRecalculate: () -> Unit
) {
    val colors = LocalUrpColors.current
    val accColor = parseHexColor(acc.color, colors.primary)
    val effectiveIcon = if (acc.icon == "Wallet" && acc.accountType != AccountType.CASH) {
        defaultIconForAccountType(acc.accountType)
    } else {
        acc.icon
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(accColor.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(iconForName(effectiveIcon), contentDescription = null, tint = accColor, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    acc.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (acc.isArchived) colors.textMuted else colors.textPrimary,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
                if (acc.isArchived) {
                    StatusPill("Archived", colors.textMuted, colors.cardSurfaceSubtle)
                }
            }
            Text(
                "${acc.accountType.displayName} • ${acc.currency}",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textMuted,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
        }
        UrpAmountText(
            amount = acc.balance,
            currency = acc.currency,
            style = UrpTextStyles.amountMedium,
            color = if (acc.balance < 0) colors.danger else colors.textPrimary
        )
        Spacer(Modifier.width(4.dp))
        IconButton(
            onClick = onRecalculate,
            modifier = Modifier.size(32.dp)
        ) {
            Icon(
                Icons.Default.Refresh,
                contentDescription = "Recalculate balance",
                tint = colors.textMuted,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

private enum class BalanceEditTarget {
    CURRENT,
    INITIAL
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountFormModal(
    existing: Account?,
    defaultCurrency: String,
    onDismiss: () -> Unit,
    onSave: (String, AccountType, String, Double?, Double?, String, Boolean) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    var name by remember(existing?.id) { mutableStateOf(existing?.name ?: "") }
    var type by remember(existing?.id) { mutableStateOf(existing?.accountType ?: AccountType.BANK) }
    var currency by remember(existing?.id) { mutableStateOf(existing?.currency ?: defaultCurrency) }
    var initialBalanceStr by remember(existing?.id) {
        mutableStateOf(CurrencyManager.formatDecimal(existing?.initialBalance ?: 0.0))
    }
    var balanceStr by remember(existing?.id) {
        mutableStateOf(CurrencyManager.formatDecimal(existing?.balance ?: 0.0))
    }
    var editedTarget by remember(existing?.id) { mutableStateOf<BalanceEditTarget?>(null) }
    var showBalanceChoiceSheet by remember { mutableStateOf(false) }
    var dialerTarget by remember { mutableStateOf<BalanceEditTarget?>(null) }
    var color by remember(existing?.id) { mutableStateOf(existing?.color ?: "#10B981") }
    var isArchived by remember(existing?.id) { mutableStateOf(existing?.isArchived ?: false) }
    var showCurrencySheet by remember { mutableStateOf(false) }

    val colors = LocalUrpColors.current
    UrpFullScreenModal(onDismiss = onDismiss) {
        UrpModalHeader(
            title = if (existing == null) "New Account" else "Edit Account",
            subtitle = "Bank, cash, savings, or credit card",
            icon = Icons.Default.AccountBalanceWallet,
            iconTint = colors.primary,
            iconBg = colors.primarySubtle,
            onDismiss = onDismiss
        )
        Spacer(Modifier.height(14.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (existing == null) {
                UrpAmountInputCard(
                    label = "Initial Balance",
                    value = initialBalanceStr,
                    onValueChange = {
                        initialBalanceStr = it
                        balanceStr = it
                    },
                    currencySymbol = CurrencyManager.getCurrencySymbol(currency),
                    accentColor = colors.primary,
                    allowNegative = true
                )
            } else {
                val showingInitial = editedTarget == BalanceEditTarget.INITIAL
                val initVal = initialBalanceStr.toDoubleOrNull() ?: 0.0
                val balVal = balanceStr.toDoubleOrNull() ?: 0.0
                UrpAmountInputCard(
                    label = if (showingInitial) "Initial Balance" else "Current Balance",
                    value = if (showingInitial) initialBalanceStr else balanceStr,
                    onValueChange = {},
                    currencySymbol = CurrencyManager.getCurrencySymbol(currency),
                    accentColor = colors.primary,
                    allowNegative = true,
                    subtitle = if (showingInitial) {
                        "Current: ${CurrencyManager.formatCurrency(balVal, currency, privacyMode = false)}"
                    } else {
                        "Initial: ${CurrencyManager.formatCurrency(initVal, currency, privacyMode = false)}"
                    },
                    onClickOverride = { showBalanceChoiceSheet = true }
                )
            }
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Account Name") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Account Type", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AccountType.entries.forEach { t ->
                        val selected = type == t
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (selected) colors.invertedSurface else colors.cardSurface)
                                .border(1.dp, if (selected) colors.invertedSurface else colors.cardBorder, CircleShape)
                                .clickable { type = t }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                t.displayName,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) colors.onInvertedSurface else colors.textPrimary
                            )
                        }
                    }
                }
            }
            UrpBentoCard(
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
                        CurrencyManager.SUPPORTED_CURRENCIES.firstOrNull { it.code == currency }?.label ?: currency,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                    Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(18.dp))
                }
            }
            if (existing != null) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Archived", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                    Switch(checked = isArchived, onCheckedChange = { isArchived = it })
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        UrpModalActionBar(
            saveLabel = if (existing == null) "Create Account" else "Update Account",
            saveEnabled = name.isNotBlank(),
            onSave = {
                val initBal = initialBalanceStr.toDoubleOrNull() ?: 0.0
                val bal = balanceStr.toDoubleOrNull() ?: 0.0
                if (name.isNotBlank()) {
                    if (existing == null) {
                        onSave(name.trim(), type, currency, initBal, initBal, color, isArchived)
                    } else {
                        when (editedTarget) {
                            BalanceEditTarget.INITIAL -> onSave(name.trim(), type, currency, initBal, null, color, isArchived)
                            BalanceEditTarget.CURRENT -> onSave(name.trim(), type, currency, null, bal, color, isArchived)
                            null -> onSave(name.trim(), type, currency, null, null, color, isArchived)
                        }
                    }
                }
            },
            onDelete = onDelete
        )
    }

    if (showBalanceChoiceSheet && existing != null) {
        val initVal = initialBalanceStr.toDoubleOrNull() ?: 0.0
        val balVal = balanceStr.toDoubleOrNull() ?: 0.0
        UrpPickerSheet(
            title = "Which balance to update?",
            options = listOf(
                PickerOption(
                    BalanceEditTarget.CURRENT.name,
                    "Current Balance",
                    CurrencyManager.formatCurrency(balVal, currency, privacyMode = false)
                ),
                PickerOption(
                    BalanceEditTarget.INITIAL.name,
                    "Initial Balance",
                    CurrencyManager.formatCurrency(initVal, currency, privacyMode = false)
                )
            ),
            selectedValue = (editedTarget ?: BalanceEditTarget.CURRENT).name,
            onSelect = { selected ->
                showBalanceChoiceSheet = false
                dialerTarget = BalanceEditTarget.valueOf(selected)
            },
            onDismiss = { showBalanceChoiceSheet = false }
        )
    }

    dialerTarget?.let { target ->
        val delta = (existing?.balance ?: 0.0) - (existing?.initialBalance ?: 0.0)
        ArithmeticDialerSheet(
            initialAmount = if (target == BalanceEditTarget.INITIAL) initialBalanceStr else balanceStr,
            currencyCode = CurrencyManager.getCurrencySymbol(currency),
            title = if (target == BalanceEditTarget.INITIAL) "Initial Balance" else "Current Balance",
            allowNegative = true,
            onDismiss = { dialerTarget = null },
            onDone = { res ->
                val newVal = res.toDoubleOrNull() ?: 0.0
                if (target == BalanceEditTarget.INITIAL) {
                    initialBalanceStr = CurrencyManager.capDecimalString(res)
                    balanceStr = CurrencyManager.formatDecimal(newVal + delta)
                } else {
                    balanceStr = CurrencyManager.capDecimalString(res)
                    initialBalanceStr = CurrencyManager.formatDecimal(newVal - delta)
                }
                editedTarget = target
                dialerTarget = null
            }
        )
    }

    if (showCurrencySheet) {
        UrpPickerSheet(
            title = "Account Currency",
            options = CurrencyManager.SUPPORTED_CURRENCIES.map { PickerOption(it.code, it.code, it.label) },
            selectedValue = currency,
            onSelect = { currency = it },
            onDismiss = { showCurrencySheet = false }
        )
    }
}
