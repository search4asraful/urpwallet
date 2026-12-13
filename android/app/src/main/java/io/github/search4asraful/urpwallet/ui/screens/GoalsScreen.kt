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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.search4asraful.urpwallet.data.model.CreateGoalInput
import io.github.search4asraful.urpwallet.data.model.Goal
import io.github.search4asraful.urpwallet.data.model.GoalStatus
import io.github.search4asraful.urpwallet.data.model.UpdateGoalInput
import io.github.search4asraful.urpwallet.logic.CurrencyManager
import io.github.search4asraful.urpwallet.logic.DateFormatUtils
import io.github.search4asraful.urpwallet.ui.WalletUiState
import io.github.search4asraful.urpwallet.ui.components.ArithmeticDialerSheet
import io.github.search4asraful.urpwallet.ui.components.ConfirmDeleteDialog
import io.github.search4asraful.urpwallet.ui.components.PickerOption
import io.github.search4asraful.urpwallet.ui.components.StatusPill
import io.github.search4asraful.urpwallet.ui.components.UrpAmountText
import io.github.search4asraful.urpwallet.ui.components.UrpBentoCard
import io.github.search4asraful.urpwallet.ui.components.UrpDatePickerField
import io.github.search4asraful.urpwallet.ui.components.UrpEmptyState
import io.github.search4asraful.urpwallet.ui.components.UrpFullScreenModal
import io.github.search4asraful.urpwallet.ui.components.UrpPickerSheet
import io.github.search4asraful.urpwallet.ui.components.UrpProgressBar
import io.github.search4asraful.urpwallet.ui.components.UrpSegmentedPill
import io.github.search4asraful.urpwallet.ui.components.evaluateAmountExpression
import io.github.search4asraful.urpwallet.ui.components.iconForName
import io.github.search4asraful.urpwallet.ui.components.parseHexColor
import io.github.search4asraful.urpwallet.ui.theme.LocalUrpColors
import io.github.search4asraful.urpwallet.ui.theme.UrpTextStyles
import kotlin.math.roundToInt

private val GOAL_COLORS = listOf(
    "#10B981", "#3B82F6", "#8B5CF6", "#F59E0B",
    "#EC4899", "#06B6D4", "#14B8A6", "#6366F1"
)

private val GOAL_ICONS = listOf(
    "Flag", "PiggyBank", "Laptop", "Home", "Car",
    "Gift", "GraduationCap", "Heart", "TrendingUp", "Wallet"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalsScreen(
    state: WalletUiState,
    onCreateGoal: (CreateGoalInput) -> Unit,
    onUpdateGoal: (String, UpdateGoalInput) -> Unit,
    onAddContribution: (String, Double) -> Unit,
    onDeleteGoal: (String) -> Unit
) {
    val colors = LocalUrpColors.current
    var filterStatus by remember { mutableStateOf<GoalStatus?>(null) }
    var showAdd by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Goal?>(null) }
    var contributing by remember { mutableStateOf<Goal?>(null) }
    var deleting by remember { mutableStateOf<Goal?>(null) }

    val displayed = state.goals.filter { filterStatus == null || it.status == filterStatus }

    val totalSaved = state.goals.sumOf { g ->
        val gCurr = g.currency?.takeIf { it.isNotBlank() } ?: state.baseCurrency
        CurrencyManager.convertCurrency(g.currentAmount, gCurr, state.baseCurrency)
    }
    val totalTarget = state.goals.sumOf { g ->
        val gCurr = g.currency?.takeIf { it.isNotBlank() } ?: state.baseCurrency
        CurrencyManager.convertCurrency(g.targetAmount, gCurr, state.baseCurrency)
    }
    val overallProgress = if (totalTarget > 0.0) (totalSaved / totalTarget).toFloat().coerceIn(0f, 1f) else 0f
    val overallPct = (overallProgress * 100f).roundToInt()
    val activeCount = state.goals.count { it.status == GoalStatus.ACTIVE }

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
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("Savings Goals", style = MaterialTheme.typography.labelLarge, color = colors.textMuted)
                            UrpAmountText(
                                amount = totalSaved,
                                currency = state.baseCurrency,
                                style = UrpTextStyles.amountHero,
                                color = colors.textPrimary
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text("of", style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
                                UrpAmountText(
                                    amount = totalTarget,
                                    currency = state.baseCurrency,
                                    style = UrpTextStyles.amountSmall,
                                    color = colors.textSecondary
                                )
                                Text("• $overallPct% ($activeCount active)", style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
                            }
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
                    UrpProgressBar(progress = overallProgress, color = colors.primary)
                }
            }
        }

        item {
            UrpSegmentedPill(
                options = listOf<Pair<GoalStatus?, String>>(
                    null to "All",
                    GoalStatus.ACTIVE to "Active",
                    GoalStatus.COMPLETED to "Done",
                    GoalStatus.PAUSED to "Paused"
                ),
                selected = filterStatus,
                onSelect = { filterStatus = it }
            )
        }

        if (displayed.isEmpty()) {
            item {
                UrpEmptyState(
                    icon = Icons.Default.Flag,
                    title = "No savings goals",
                    subtitle = "Set targets for emergencies, gadgets, travel, or milestones.",
                    ctaLabel = "Create Goal",
                    onCtaClick = { showAdd = true }
                )
            }
        } else {
            items(displayed, key = { it.id }) { goal ->
                val gCurr = goal.currency?.takeIf { it.isNotBlank() } ?: state.baseCurrency
                val accent = parseHexColor(goal.color, colors.primary)
                val progress = if (goal.targetAmount > 0.0) (goal.currentAmount / goal.targetAmount).toFloat().coerceIn(0f, 1f) else 0f
                val pct = (progress * 100f).roundToInt()
                val remaining = (goal.targetAmount - goal.currentAmount).coerceAtLeast(0.0)
                val statusColor = when (goal.status) {
                    GoalStatus.ACTIVE -> colors.primary
                    GoalStatus.COMPLETED -> colors.info
                    GoalStatus.PAUSED -> colors.warning
                }
                val statusBg = when (goal.status) {
                    GoalStatus.ACTIVE -> colors.primarySubtle
                    GoalStatus.COMPLETED -> colors.infoSubtle
                    GoalStatus.PAUSED -> colors.warningSubtle
                }

                UrpBentoCard(
                    cornerRadius = 20.dp,
                    contentPadding = PaddingValues(16.dp),
                    onClick = { editing = goal }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(accent.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    iconForName(goal.icon),
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        goal.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    StatusPill(goal.status.displayName, statusColor, statusBg)
                                }
                                Text(
                                    buildString {
                                        append("$pct% funded")
                                        goal.deadline?.let { append(" • ${DateFormatUtils.formatDate(it, state.dateFormat)}") }
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (goal.status != GoalStatus.COMPLETED) {
                                Spacer(Modifier.width(8.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(colors.invertedSurface)
                                        .clickable { contributing = goal }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Icon(Icons.Default.Add, contentDescription = null, tint = colors.onInvertedSurface, modifier = Modifier.size(14.dp))
                                        Text("Fund", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = colors.onInvertedSurface)
                                    }
                                }
                            }
                        }

                        UrpProgressBar(progress = progress, color = accent)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                UrpAmountText(
                                    amount = goal.currentAmount,
                                    currency = gCurr,
                                    style = UrpTextStyles.amountSmall,
                                    color = colors.textPrimary
                                )
                                Text("/", style = UrpTextStyles.amountSmall, color = colors.textMuted)
                                UrpAmountText(
                                    amount = goal.targetAmount,
                                    currency = gCurr,
                                    style = UrpTextStyles.amountSmall,
                                    color = colors.textMuted
                                )
                            }
                            if (remaining > 0.0) {
                                Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                                    UrpAmountText(
                                        amount = remaining,
                                        currency = gCurr,
                                        style = UrpTextStyles.amountSmall,
                                        color = colors.textMuted
                                    )
                                    Text("left", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                                }
                            } else {
                                Text("Goal reached!", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = colors.primary)
                            }
                        }

                        goal.note?.takeIf { it.isNotBlank() }?.let { note ->
                            Text(
                                note,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAdd || editing != null) {
        GoalFormModal(
            existing = editing,
            baseCurrency = state.baseCurrency,
            dateFormat = state.dateFormat,
            onDismiss = {
                showAdd = false
                editing = null
            },
            onSave = { name, targetAmount, currentAmount, currency, deadline, color, icon, status, note ->
                val cur = editing
                if (cur == null) {
                    onCreateGoal(
                        CreateGoalInput(
                            name = name,
                            targetAmount = targetAmount,
                            currentAmount = currentAmount,
                            currency = currency,
                            deadline = deadline,
                            color = color,
                            icon = icon,
                            note = note,
                            status = status
                        )
                    )
                } else {
                    onUpdateGoal(
                        cur.id,
                        UpdateGoalInput(
                            name = name,
                            targetAmount = targetAmount,
                            currentAmount = currentAmount,
                            currency = currency,
                            updateCurrency = true,
                            deadline = deadline,
                            updateDeadline = true,
                            color = color,
                            icon = icon,
                            note = note,
                            updateNote = true,
                            status = status
                        )
                    )
                }
                showAdd = false
                editing = null
            },
            onDelete = editing?.let { g ->
                {
                    deleting = g
                    editing = null
                }
            }
        )
    }

    contributing?.let { goal ->
        val gCurr = goal.currency?.takeIf { it.isNotBlank() } ?: state.baseCurrency
        ArithmeticDialerSheet(
            initialAmount = "",
            currencyCode = gCurr,
            title = "Add Funds",
            subtitle = goal.name,
            confirmLabel = "Add Funds",
            onDismiss = { contributing = null },
            onDone = { res ->
                val resolved = res.toDoubleOrNull() ?: 0.0
                if (resolved > 0.0) {
                    onAddContribution(goal.id, resolved)
                }
                contributing = null
            }
        )
    }

    deleting?.let { goal ->
        ConfirmDeleteDialog(
            title = "Delete Goal",
            message = "Delete goal \"${goal.name}\"?",
            onConfirm = {
                onDeleteGoal(goal.id)
                deleting = null
            },
            onDismiss = { deleting = null }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GoalFormModal(
    existing: Goal?,
    baseCurrency: String,
    dateFormat: String,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        targetAmount: Double,
        currentAmount: Double,
        currency: String?,
        deadline: String?,
        color: String,
        icon: String,
        status: GoalStatus,
        note: String?
    ) -> Unit,
    onDelete: (() -> Unit)?
) {
    val colors = LocalUrpColors.current
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var targetStr by remember { mutableStateOf(existing?.targetAmount?.let { CurrencyManager.formatDecimal(it) } ?: "") }
    var currentStr by remember { mutableStateOf(existing?.currentAmount?.let { CurrencyManager.formatDecimal(it) } ?: "0.00") }
    var currency by remember { mutableStateOf(existing?.currency ?: baseCurrency) }
    var deadline by remember { mutableStateOf(existing?.deadline ?: "") }
    var color by remember { mutableStateOf(existing?.color ?: GOAL_COLORS.first()) }
    var icon by remember { mutableStateOf(existing?.icon ?: GOAL_ICONS.first()) }
    var status by remember { mutableStateOf(existing?.status ?: GoalStatus.ACTIVE) }
    var note by remember { mutableStateOf(existing?.note ?: "") }
    var showTargetDialer by remember { mutableStateOf(false) }
    var showCurrentDialer by remember { mutableStateOf(false) }
    var showCurrencySheet by remember { mutableStateOf(false) }
    val accent = parseHexColor(color, colors.primary)
    val currSymbol = CurrencyManager.getCurrencySymbol(currency)

    val resolvedTarget = evaluateAmountExpression(targetStr)?.toDoubleOrNull() ?: 0.0
    val resolvedCurrent = (evaluateAmountExpression(currentStr)?.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
    val canSave = name.isNotBlank() && resolvedTarget > 0.0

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
                text = if (existing == null) "New Goal" else "Edit Goal",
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

        Spacer(Modifier.height(12.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 2-Column Hero Amount Row: Target Amount & Current Saved
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                UrpBentoCard(
                    modifier = Modifier.weight(1f),
                    cornerRadius = 20.dp,
                    subtleGradient = true,
                    contentPadding = PaddingValues(14.dp),
                    onClick = { showTargetDialer = true }
                ) {
                    Text("Target Amount", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (targetStr.isBlank()) "$currSymbol 0" else "$currSymbol ${targetStr}",
                        style = UrpTextStyles.amountLarge,
                        color = if (targetStr.isBlank()) colors.textMuted else colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                UrpBentoCard(
                    modifier = Modifier.weight(1f),
                    cornerRadius = 20.dp,
                    subtleGradient = true,
                    contentPadding = PaddingValues(14.dp),
                    onClick = { showCurrentDialer = true }
                ) {
                    Text("Current Saved", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (currentStr.isBlank()) "$currSymbol 0" else "$currSymbol ${currentStr}",
                        style = UrpTextStyles.amountLarge,
                        color = colors.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Unified Goal Name & Note Card
            UrpBentoCard(cornerRadius = 18.dp, contentPadding = PaddingValues(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Goal Name", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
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
                                    Text("e.g. Emergency Fund, MacBook, Japan Trip", style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
                                }
                                inner()
                            }
                        )
                    }
                    HorizontalDivider(color = colors.cardBorder)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Note (optional)", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                        BasicTextField(
                            value = note,
                            onValueChange = { note = it },
                            maxLines = 2,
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

            // 2-Column Bento Row: Currency & Target Date
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                UrpBentoCard(
                    modifier = Modifier
                        .weight(0.75f)
                        .height(50.dp),
                    cornerRadius = 14.dp,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    onClick = { showCurrencySheet = true }
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(currency, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                        Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(16.dp))
                    }
                }
                UrpDatePickerField(
                    label = "Target Date",
                    isoDate = deadline,
                    dateFormat = dateFormat,
                    optional = true,
                    onDateSelected = { deadline = it },
                    modifier = Modifier.weight(1.25f)
                )
            }

            if (existing != null) {
                UrpSegmentedPill(
                    options = GoalStatus.entries.map { it to it.displayName },
                    selected = status,
                    onSelect = { status = it }
                )
            }

            // Icon & Color Swatch Card
            UrpBentoCard(cornerRadius = 18.dp, contentPadding = PaddingValues(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Icon & Color", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GOAL_ICONS.forEach { ic ->
                            val selected = icon == ic
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) accent.copy(alpha = 0.16f) else colors.cardSurfaceSubtle)
                                    .border(1.dp, if (selected) accent else colors.cardBorder, RoundedCornerShape(12.dp))
                                    .clickable { icon = ic },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    iconForName(ic),
                                    contentDescription = ic,
                                    tint = if (selected) accent else colors.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = colors.cardBorder)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        GOAL_COLORS.forEach { hex ->
                            val swatch = parseHexColor(hex, colors.primary)
                            val isSelected = color.equals(hex, ignoreCase = true)
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(swatch)
                                    .then(
                                        if (isSelected) Modifier.border(2.dp, colors.invertedSurface, CircleShape)
                                        else Modifier
                                    )
                                    .clickable { color = hex },
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSelected) {
                                    Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                                }
                            }
                        }
                    }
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
                    if (name.isNotBlank() && resolvedTarget > 0.0) {
                        onSave(
                            name.trim(),
                            resolvedTarget,
                            resolvedCurrent,
                            currency.takeIf { it.isNotBlank() },
                            deadline.takeIf { it.isNotBlank() },
                            color,
                            icon,
                            status,
                            note.trim().takeIf { it.isNotEmpty() }
                        )
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (existing == null) "Create Goal" else "Update Goal",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = if (canSave) colors.onInvertedSurface else colors.textMuted
            )
        }
    }

    if (showTargetDialer) {
        ArithmeticDialerSheet(
            initialAmount = targetStr,
            currencyCode = currency,
            title = "Target Amount",
            onDismiss = { showTargetDialer = false },
            onDone = { res ->
                targetStr = res
                showTargetDialer = false
            }
        )
    }

    if (showCurrentDialer) {
        ArithmeticDialerSheet(
            initialAmount = currentStr,
            currencyCode = currency,
            title = "Current Saved",
            onDismiss = { showCurrentDialer = false },
            onDone = { res ->
                currentStr = res
                showCurrentDialer = false
            }
        )
    }

    if (showCurrencySheet) {
        UrpPickerSheet(
            title = "Goal Currency",
            options = CurrencyManager.SUPPORTED_CURRENCIES.map { PickerOption(it.code, it.code, it.label) },
            selectedValue = currency,
            onSelect = { currency = it },
            onDismiss = { showCurrencySheet = false }
        )
    }
}
