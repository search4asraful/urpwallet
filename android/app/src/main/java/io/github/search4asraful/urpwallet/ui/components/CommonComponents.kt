package io.github.search4asraful.urpwallet.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.ArrowOutward
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.CurrencyBitcoin
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Laptop
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import io.github.search4asraful.urpwallet.logic.CurrencyManager
import io.github.search4asraful.urpwallet.logic.DateFormatUtils
import io.github.search4asraful.urpwallet.ui.theme.UrpTextStyles
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.text.TextStyle as ComposeTextStyle
import androidx.compose.ui.unit.Dp
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.search4asraful.urpwallet.ui.theme.LocalUrpColors

fun parseHexColor(hex: String?, fallback: Color = Color(0xFF10B981)): Color {
    if (hex.isNullOrBlank()) return fallback
    return runCatching {
        Color(android.graphics.Color.parseColor(hex.trim()))
    }.getOrDefault(fallback)
}

fun iconForName(name: String?): ImageVector = when (name) {
    "ShoppingBag" -> Icons.Default.ShoppingBag
    "Utensils" -> Icons.Default.Restaurant
    "Shirt" -> Icons.Default.ShoppingCart
    "Home" -> Icons.Default.Home
    "Car" -> Icons.Default.DirectionsCar
    "Fuel" -> Icons.Default.LocalGasStation
    "Film" -> Icons.Default.Movie
    "Wifi" -> Icons.Default.Wifi
    "Activity" -> Icons.Default.FitnessCenter
    "Landmark" -> Icons.Default.AccountBalance
    "Briefcase" -> Icons.Default.Work
    "Laptop" -> Icons.Default.Laptop
    "TrendingUp" -> Icons.AutoMirrored.Filled.TrendingUp
    "Gift" -> Icons.Default.CardGiftcard
    "CreditCard" -> Icons.Default.CreditCard
    "PiggyBank" -> Icons.Default.Savings
    "Smartphone" -> Icons.Default.Smartphone
    "Crypto" -> Icons.Default.CurrencyBitcoin
    "Wallet" -> Icons.Default.AccountBalanceWallet
    else -> Icons.Default.AttachMoney
}

val LocalPrivacyMode = compositionLocalOf { false }

@Composable
fun UrpAmountText(
    amount: Double,
    currency: String,
    modifier: Modifier = Modifier,
    style: ComposeTextStyle = UrpTextStyles.amountMedium,
    color: Color = LocalUrpColors.current.textPrimary,
    prefix: String = "",
    suffix: String = "",
    privacyMode: Boolean = LocalPrivacyMode.current,
    maxLines: Int = 1,
    overflow: TextOverflow = TextOverflow.Ellipsis,
    textAlign: TextAlign? = null
) {
    val formatted = CurrencyManager.formatCurrency(amount, currency, privacyMode)
    val display = if (privacyMode) formatted else "$prefix$formatted$suffix"
    Text(
        text = display,
        modifier = modifier,
        style = style.copy(fontFeatureSettings = "tnum"),
        color = color,
        maxLines = maxLines,
        overflow = overflow,
        textAlign = textAlign
    )
}

@Composable
fun UrpBentoCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 18.dp,
    subtleGradient: Boolean = false,
    containerColor: Color? = null,
    borderColor: Color? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = LocalUrpColors.current
    val shape = RoundedCornerShape(cornerRadius)
    val bgColor = containerColor ?: colors.cardSurface
    val borderCol = borderColor ?: colors.cardBorder

    val baseModifier = modifier
        .clip(shape)
        .then(
            if (subtleGradient) {
                Modifier.background(
                    Brush.linearGradient(
                        colors = listOf(
                            bgColor,
                            colors.cardSurfaceSubtle
                        )
                    )
                )
            } else {
                Modifier.background(bgColor)
            }
        )
        .border(1.dp, borderCol, shape)
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
        .padding(contentPadding)

    Column(modifier = baseModifier, content = content)
}

@Composable
fun <T> UrpSegmentedPill(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    activeContainerColor: Color? = null,
    activeContentColor: Color? = null
) {
    val colors = LocalUrpColors.current
    val activeBg = activeContainerColor ?: colors.invertedSurface
    val activeFg = activeContentColor ?: colors.onInvertedSurface
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(colors.cardSurfaceSubtle)
            .border(1.dp, colors.cardBorder, CircleShape)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEach { (item, label) ->
            val isSelected = item == selected
            val pillColor by animateColorAsState(
                targetValue = if (isSelected) activeBg else Color.Transparent,
                animationSpec = tween(150),
                label = "pillColor"
            )
            val labelColor by animateColorAsState(
                targetValue = if (isSelected) activeFg else colors.textSecondary,
                animationSpec = tween(150),
                label = "pillLabelColor"
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(CircleShape)
                    .background(pillColor)
                    .clickable { onSelect(item) }
                    .padding(vertical = 8.dp, horizontal = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = labelColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun UrpSectionHeader(
    title: String,
    actionLabel: String? = null,
    showArrowButton: Boolean = false,
    onAction: (() -> Unit)? = null
) {
    val colors = LocalUrpColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = colors.textPrimary
        )
        if (onAction != null) {
            if (showArrowButton) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(colors.cardSurfaceSubtle)
                        .border(1.dp, colors.cardBorder, CircleShape)
                        .clickable { onAction() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.ArrowOutward,
                        contentDescription = actionLabel ?: "See all",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            } else if (actionLabel != null) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textSecondary,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { onAction() }
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
fun UrpEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    ctaLabel: String? = null,
    onCtaClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = LocalUrpColors.current
    UrpBentoCard(modifier = modifier.fillMaxWidth(), cornerRadius = 24.dp) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(colors.cardSurfaceSubtle)
                    .border(1.dp, colors.cardBorder, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(22.dp))
            }
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = colors.textPrimary)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textMuted,
                textAlign = TextAlign.Center
            )
            if (ctaLabel != null && onCtaClick != null) {
                Box(
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .clip(CircleShape)
                        .background(colors.invertedSurface)
                        .clickable { onCtaClick() }
                        .padding(horizontal = 18.dp, vertical = 9.dp)
                ) {
                    Text(
                        ctaLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.onInvertedSurface
                    )
                }
            }
        }
    }
}

@Composable
fun UrpDeleteDialog(
    title: String,
    message: String,
    confirmLabel: String = "Delete",
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalUrpColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.cardSurface,
        shape = RoundedCornerShape(24.dp),
        icon = {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(colors.dangerSubtle),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Warning, contentDescription = null, tint = colors.danger, modifier = Modifier.size(22.dp))
            }
        },
        title = { Text(title, fontWeight = FontWeight.Bold, color = colors.textPrimary) },
        text = { Text(message, color = colors.textSecondary, textAlign = TextAlign.Center) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.dangerSubtle,
                    contentColor = colors.danger
                )
            ) { Text(confirmLabel, fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = colors.textMuted) }
        }
    )
}

@Composable
fun StatusPill(
    text: String,
    textColor: Color,
    backgroundColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(backgroundColor)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = textColor
        )
    }
}

@Composable
fun UrpProgressBar(
    progress: Float,
    color: Color,
    modifier: Modifier = Modifier
) {
    val colors = LocalUrpColors.current
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
        label = "progress_bar"
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(colors.surfaceSubtle)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(animatedProgress)
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(color)
        )
    }
}

@Composable
fun ConfirmDeleteDialog(
    title: String,
    message: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    UrpDeleteDialog(
        title = title,
        message = message,
        onConfirm = onConfirm,
        onDismiss = onDismiss
    )
}

@Composable
fun ConfirmPayBillDialog(
    billName: String,
    billTypeLabel: String,
    formattedAmount: String,
    scheduleLabel: String? = null,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalUrpColors.current
    val schedulePart = if (!scheduleLabel.isNullOrBlank()) " ($scheduleLabel)" else ""
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.cardSurface,
        shape = RoundedCornerShape(24.dp),
        icon = {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(colors.primarySubtle),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.CalendarToday, contentDescription = null, tint = colors.primary, modifier = Modifier.size(22.dp))
            }
        },
        title = { Text("Confirm Payment", fontWeight = FontWeight.Bold, color = colors.textPrimary) },
        text = {
            Text(
                "Record $billTypeLabel of $formattedAmount for '$billName'$schedulePart and advance its next due date?",
                color = colors.textSecondary,
                textAlign = TextAlign.Center
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.invertedSurface,
                    contentColor = colors.onInvertedSurface
                )
            ) { Text("Pay Now", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = colors.textMuted) }
        }
    )
}

@Composable
fun ConfirmSettleOverdueDialog(
    billName: String,
    billTypeLabel: String,
    singleFormattedAmount: String,
    totalFormattedAmount: String,
    dueDates: List<String>,
    scheduleTime: String?,
    dateFormat: String,
    nextDateAfterSettle: String,
    onSettleAll: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalUrpColors.current
    val timeSuffix = scheduleTime?.takeIf { it.isNotBlank() }?.let { " • ${DateFormatUtils.formatTime12h(it)}" } ?: ""
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.cardSurface,
        shape = RoundedCornerShape(24.dp),
        icon = {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(colors.warningSubtle),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.CalendarToday, contentDescription = null, tint = colors.warning, modifier = Modifier.size(22.dp))
            }
        },
        title = {
            Text(
                "Settle ${dueDates.size} Overdue Entries",
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary,
                textAlign = TextAlign.Center
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Record ${dueDates.size} $billTypeLabel entries of $singleFormattedAmount each (Total: $totalFormattedAmount) for '$billName' at their scheduled date & time:",
                    color = colors.textSecondary,
                    style = MaterialTheme.typography.bodySmall
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 168.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.cardSurfaceSubtle)
                        .border(1.dp, colors.cardBorder, RoundedCornerShape(14.dp))
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    dueDates.forEach { d ->
                        Text(
                            text = "${DateFormatUtils.formatDate(d, dateFormat)}$timeSuffix",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textPrimary
                        )
                    }
                }
                Text(
                    "Next due date will advance to ${DateFormatUtils.formatDate(nextDateAfterSettle, dateFormat)}.",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onSettleAll,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.invertedSurface,
                    contentColor = colors.onInvertedSurface
                )
            ) { Text("Settle All (${dueDates.size})", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = colors.textMuted) }
        }
    )
}

class UrpModalEntry(
    val id: Any,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    var onDismiss by mutableStateOf(onDismiss)
    var content by mutableStateOf(content)
}

class UrpModalHostState {
    val entries = mutableStateListOf<UrpModalEntry>()
}

val LocalUrpModalHost = compositionLocalOf<UrpModalHostState?> { null }

@Composable
fun UrpModalHost(content: @Composable () -> Unit) {
    val colors = LocalUrpColors.current
    val hostState = remember { UrpModalHostState() }
    CompositionLocalProvider(LocalUrpModalHost provides hostState) {
        Box(modifier = Modifier.fillMaxSize()) {
            content()
            hostState.entries.forEach { entry ->
                key(entry.id) {
                    BackHandler(enabled = entry.id == hostState.entries.lastOrNull()?.id) {
                        entry.onDismiss()
                    }
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = colors.canvas
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            if (!colors.isDark) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(140.dp)
                                        .background(
                                            Brush.verticalGradient(
                                                colorStops = arrayOf(
                                                    0.0f to Color(0xFF065F46),
                                                    0.42f to Color(0xFF10B981).copy(alpha = 0.72f),
                                                    0.78f to Color(0xFFA7F3D0).copy(alpha = 0.45f),
                                                    1.0f to colors.canvas
                                                )
                                            )
                                        )
                                )
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .systemBarsPadding()
                                    .imePadding()
                                    .padding(horizontal = 20.dp, vertical = 12.dp),
                                content = entry.content
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun UrpFullScreenModal(
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val modalHost = LocalUrpModalHost.current
    if (modalHost != null) {
        val entry = remember { UrpModalEntry(id = Any(), onDismiss = onDismiss, content = content) }
        SideEffect {
            entry.onDismiss = onDismiss
            entry.content = content
        }
        DisposableEffect(modalHost, entry) {
            modalHost.entries.add(entry)
            onDispose {
                modalHost.entries.remove(entry)
            }
        }
        return
    }

    val colors = LocalUrpColors.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val view = LocalView.current
        val surfaceArgb = colors.surface.toArgb()
        SideEffect {
            val window = (view.parent as? DialogWindowProvider)?.window
            if (window != null) {
                window.setWindowAnimations(0)
                window.setLayout(
                    android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                    android.view.ViewGroup.LayoutParams.MATCH_PARENT
                )
                window.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(surfaceArgb))
                window.addFlags(android.view.WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
                window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                if (android.os.Build.VERSION.SDK_INT < 35) {
                    @Suppress("DEPRECATION")
                    window.statusBarColor = surfaceArgb
                    @Suppress("DEPRECATION")
                    window.navigationBarColor = surfaceArgb
                }
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                    window.isNavigationBarContrastEnforced = false
                }
                WindowCompat.setDecorFitsSystemWindows(window, false)
            }
        }
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = colors.surface
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                if (!colors.isDark) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .background(
                                Brush.verticalGradient(
                                    colorStops = arrayOf(
                                        0.0f to Color(0xFF065F46),
                                        0.42f to Color(0xFF10B981).copy(alpha = 0.72f),
                                        0.78f to Color(0xFFA7F3D0).copy(alpha = 0.45f),
                                        1.0f to colors.surface
                                    )
                                )
                            )
                    )
                }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .systemBarsPadding()
                        .imePadding()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    content = content
                )
            }
        }
    }
}

@Composable
fun UrpModalHeader(
    title: String,
    subtitle: String? = null,
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    onDismiss: () -> Unit
) {
    val colors = LocalUrpColors.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(iconBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
                }
                Column {
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                    if (subtitle != null) {
                        Text(subtitle, style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                    }
                }
            }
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
        }
        Spacer(Modifier.height(12.dp))
        HorizontalDivider(color = colors.border)
    }
}

fun evaluateAmountExpression(expr: String, allowNegative: Boolean = false): String? {
    val clean = expr.trim().trimEnd('+', '-', '*', '/', '.')
    if (clean.isEmpty()) return null
    val tokens = mutableListOf<String>()
    val current = StringBuilder()
    for (i in clean.indices) {
        val ch = clean[i]
        val isUnaryMinus = ch == '-' && (i == 0 || clean[i - 1] in charArrayOf('+', '-', '*', '/'))
        if (ch in charArrayOf('+', '-', '*', '/') && !isUnaryMinus) {
            if (current.isNotEmpty()) {
                tokens.add(current.toString())
                current.clear()
            }
            tokens.add(ch.toString())
        } else {
            current.append(ch)
        }
    }
    if (current.isNotEmpty()) tokens.add(current.toString())
    if (tokens.isEmpty()) return null

    // Pass 1: * and /
    val pass1 = mutableListOf<String>()
    var i = 0
    while (i < tokens.size) {
        val tok = tokens[i]
        if ((tok == "*" || tok == "/") && pass1.isNotEmpty() && i + 1 < tokens.size) {
            val left = pass1.removeAt(pass1.lastIndex).toDoubleOrNull() ?: return null
            val right = tokens[i + 1].toDoubleOrNull() ?: return null
            if (tok == "/" && right == 0.0) return null
            val res = if (tok == "*") left * right else left / right
            pass1.add(res.toString())
            i += 2
        } else {
            pass1.add(tok)
            i++
        }
    }

    // Pass 2: + and -
    var total = pass1.firstOrNull()?.toDoubleOrNull() ?: return null
    var j = 1
    while (j + 1 < pass1.size) {
        val op = pass1[j]
        val right = pass1[j + 1].toDoubleOrNull() ?: return null
        total = if (op == "+") total + right else total - right
        j += 2
    }
    if (total.isNaN() || total.isInfinite()) return null
    if (!allowNegative && total < 0.0) total = 0.0
    val rounded = kotlin.math.round(total * 100.0) / 100.0
    return if (rounded % 1.0 == 0.0) {
        rounded.toLong().toString()
    } else {
        String.format(Locale.US, "%.2f", rounded).trimEnd('0').trimEnd('.')
    }
}

@Composable
fun UrpAmountInputCard(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    currencySymbol: String = "",
    accentColor: Color? = null,
    allowNegative: Boolean = false,
    inlineDialer: Boolean = false,
    subtitle: String? = null,
    onClickOverride: (() -> Unit)? = null
) {
    val colors = LocalUrpColors.current
    val tint = accentColor ?: colors.primary
    var showDialerModal by remember { mutableStateOf(false) }

    UrpBentoCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 24.dp,
        subtleGradient = true,
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
        onClick = if (!inlineDialer) ({ onClickOverride?.invoke() ?: run { showDialerModal = true } }) else null
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = colors.textMuted)
            if (!inlineDialer) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colors.cardSurfaceSubtle)
                        .border(1.dp, colors.cardBorder, CircleShape)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text("Dialer", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = colors.textSecondary)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (currencySymbol.isNotBlank()) {
                Text(currencySymbol, style = UrpTextStyles.amountLarge, color = tint)
            }
            val displayValue = remember(value) {
                if (value.isEmpty()) "0.00" else CurrencyManager.capDecimalString(value)
            }
            Text(
                text = displayValue,
                style = UrpTextStyles.amountHero,
                color = if (value.isEmpty()) colors.textMuted.copy(alpha = 0.45f) else colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (!subtitle.isNullOrBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = colors.textMuted
            )
        }
    }

    if (!inlineDialer && showDialerModal) {
        ArithmeticDialerSheet(
            initialAmount = value,
            currencyCode = currencySymbol,
            title = label,
            allowNegative = allowNegative,
            onDismiss = { showDialerModal = false },
            onDone = { res ->
                onValueChange(res)
                showDialerModal = false
            }
        )
    }
}

@Composable
fun <T> UrpSegmentedSelector(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    activeColor: Color? = null
) {
    UrpSegmentedPill(
        options = options,
        selected = selected,
        onSelect = onSelect,
        activeContainerColor = activeColor,
        activeContentColor = if (activeColor != null) Color(0xFFFFFFFF) else null
    )
}

@Composable
fun UrpModalActionBar(
    saveLabel: String = "Save",
    saveEnabled: Boolean = true,
    onSave: () -> Unit,
    onDelete: (() -> Unit)? = null
) {
    val colors = LocalUrpColors.current
    Column(modifier = Modifier.fillMaxWidth()) {
        HorizontalDivider(color = colors.cardBorder)
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onDelete != null) {
                Box(
                    modifier = Modifier
                        .height(50.dp)
                        .clip(CircleShape)
                        .background(colors.dangerSubtle)
                        .clickable { onDelete() }
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = colors.danger, modifier = Modifier.size(18.dp))
                        Text("Delete", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = colors.danger)
                    }
                }
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .clip(CircleShape)
                    .background(if (saveEnabled) colors.invertedSurface else colors.cardSurfaceSubtle)
                    .clickable(enabled = saveEnabled) { onSave() },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    saveLabel,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (saveEnabled) colors.onInvertedSurface else colors.textMuted
                )
            }
        }
    }
}

@Composable
fun UrpPinDialer(
    pin: String,
    maxLength: Int = 4,
    enabled: Boolean = true,
    onPinChange: (String) -> Unit,
    onPinComplete: ((String) -> Unit)? = null,
    onBiometricClick: (() -> Unit)? = null
) {
    val colors = LocalUrpColors.current

    fun handleDigit(digit: String) {
        if (!enabled || pin.length >= maxLength) return
        val next = pin + digit
        onPinChange(next)
        if (next.length == maxLength) {
            onPinComplete?.invoke(next)
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        // PIN Dots Indicator
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (i in 0 until maxLength) {
                val filled = i < pin.length
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(if (filled) colors.invertedSurface else colors.cardSurfaceSubtle)
                        .border(
                            width = 1.5.dp,
                            color = if (filled) colors.invertedSurface else colors.cardBorder,
                            shape = CircleShape
                        )
                )
            }
        }

        // 3x4 Tactile Matte Numeric Keypad
        val rows = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9")
        )
        Column(verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            rows.forEach { rowDigits ->
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    rowDigits.forEach { digit ->
                        DialerKeyButton(
                            label = digit,
                            enabled = enabled && pin.length < maxLength,
                            onClick = { handleDigit(digit) }
                        )
                    }
                }
            }
            // Bottom row: Backspace (or Clear), 0, Biometric (or Backspace)
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                if (onBiometricClick != null) {
                    Box(
                        modifier = Modifier
                            .size(width = 76.dp, height = 60.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(colors.cardSurfaceSubtle)
                            .border(1.dp, colors.cardBorder, RoundedCornerShape(20.dp))
                            .clickable(enabled = enabled && pin.isNotEmpty()) {
                                if (pin.isNotEmpty()) onPinChange(pin.dropLast(1))
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.Backspace,
                            contentDescription = "Backspace",
                            tint = if (pin.isNotEmpty()) colors.textPrimary else colors.textMuted.copy(alpha = 0.4f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(width = 76.dp, height = 60.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .clickable(enabled = enabled && pin.isNotEmpty()) { onPinChange("") },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "Clear",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (pin.isNotEmpty()) colors.textMuted else colors.textMuted.copy(alpha = 0.3f)
                        )
                    }
                }

                DialerKeyButton(
                    label = "0",
                    enabled = enabled && pin.length < maxLength,
                    onClick = { handleDigit("0") }
                )

                if (onBiometricClick != null) {
                    Box(
                        modifier = Modifier
                            .size(width = 76.dp, height = 60.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(colors.primarySubtle)
                            .border(1.dp, colors.primary.copy(alpha = 0.3f), RoundedCornerShape(20.dp))
                            .clickable(enabled = enabled) { onBiometricClick() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Fingerprint, contentDescription = "Biometrics", tint = colors.primary, modifier = Modifier.size(24.dp))
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(width = 76.dp, height = 60.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(colors.cardSurfaceSubtle)
                            .border(1.dp, colors.cardBorder, RoundedCornerShape(20.dp))
                            .clickable(enabled = enabled && pin.isNotEmpty()) {
                                if (pin.isNotEmpty()) onPinChange(pin.dropLast(1))
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.Backspace,
                            contentDescription = "Backspace",
                            tint = if (pin.isNotEmpty()) colors.textPrimary else colors.textMuted.copy(alpha = 0.4f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DialerKeyButton(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalUrpColors.current
    Box(
        modifier = Modifier
            .size(width = 76.dp, height = 60.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(colors.cardSurfaceSubtle)
            .border(1.dp, colors.cardBorder, RoundedCornerShape(20.dp))
            .clickable(enabled = enabled) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = UrpTextStyles.amountLarge,
            color = if (enabled) colors.textPrimary else colors.textMuted
        )
    }
}

@Composable
fun PinLockOverlay(
    pinError: String?,
    lockoutRemainingSec: Int = 0,
    onUnlock: (String) -> Unit,
    onBiometricClick: (() -> Unit)? = null
) {
    val colors = LocalUrpColors.current
    var pin by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        if (!colors.isDark) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to Color(0xFF065F46),
                                0.42f to Color(0xFF10B981).copy(alpha = 0.72f),
                                0.78f to Color(0xFFA7F3D0).copy(alpha = 0.45f),
                                1.0f to colors.canvas
                            )
                        )
                    )
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(colors.invertedSurface),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = colors.onInvertedSurface, modifier = Modifier.size(28.dp))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("UrpWallet", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                Text(
                    if (lockoutRemainingSec > 0) "Locked • Try again in ${lockoutRemainingSec}s" else "Enter Master PIN",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (lockoutRemainingSec > 0) colors.danger else colors.textMuted
                )
            }

            if (pinError != null && lockoutRemainingSec == 0) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colors.dangerSubtle)
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(pinError, color = colors.danger, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
                }
            }

            UrpPinDialer(
                pin = pin,
                enabled = lockoutRemainingSec == 0,
                onPinChange = { pin = it },
                onPinComplete = { completed ->
                    onUnlock(completed)
                    pin = ""
                },
                onBiometricClick = onBiometricClick
            )
        }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UrpDatePickerField(
    label: String,
    isoDate: String,
    dateFormat: String = "YYYY-MM-DD",
    optional: Boolean = false,
    onDateSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalUrpColors.current
    var showPicker by remember { mutableStateOf(false) }
    val displayText = if (isoDate.isBlank()) {
        if (optional) "$label (Optional)" else label
    } else {
        DateFormatUtils.formatDate(isoDate, dateFormat)
    }

    Row(
        modifier = modifier
            .height(50.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(colors.cardSurface)
            .border(1.dp, colors.cardBorder, RoundedCornerShape(14.dp))
            .clickable { showPicker = true }
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp), tint = colors.textMuted)
        Spacer(Modifier.width(8.dp))
        Text(
            displayText,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = if (isoDate.isBlank()) colors.textMuted else colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (optional && isoDate.isNotBlank()) {
            IconButton(
                onClick = { onDateSelected("") },
                modifier = Modifier.size(24.dp)
            ) {
                Icon(Icons.Default.Close, contentDescription = "Clear date", modifier = Modifier.size(14.dp), tint = colors.textMuted)
            }
        }
    }

    if (showPicker) {
        CalendarDateTimeSheet(
            initialIsoDate = isoDate,
            initialTime24 = "12:00",
            showTimePicker = false,
            onDismiss = { showPicker = false },
            onApply = { picked, _ ->
                onDateSelected(picked)
                showPicker = false
            }
        )
    }
}

@Composable
fun UrpDateRangeDialog(
    initialStartDate: String?,
    initialEndDate: String?,
    dateFormat: String = "YYYY-MM-DD",
    onDismiss: () -> Unit,
    onApply: (String?, String?) -> Unit
) {
    var startDate by remember(initialStartDate) {
        mutableStateOf(
            initialStartDate?.let { runCatching { LocalDate.parse(it, DateTimeFormatter.ISO_LOCAL_DATE) }.getOrNull() }
        )
    }
    var endDate by remember(initialEndDate) {
        mutableStateOf(
            initialEndDate?.let { runCatching { LocalDate.parse(it, DateTimeFormatter.ISO_LOCAL_DATE) }.getOrNull() }
        )
    }

    val startText = startDate?.let {
        DateFormatUtils.formatDate(it.format(DateTimeFormatter.ISO_LOCAL_DATE), dateFormat)
    } ?: "Start date"
    val endText = endDate?.let {
        DateFormatUtils.formatDate(it.format(DateTimeFormatter.ISO_LOCAL_DATE), dateFormat)
    } ?: "End date"

    UrpCalendarDialogBody(
        titleLabel = "Select Date Range",
        summaryText = "$startText  –  $endText",
        summaryHasValue = startDate != null,
        initialMonth = startDate?.let { YearMonth.from(it) } ?: YearMonth.now(),
        startDate = startDate,
        endDate = endDate,
        showClear = startDate != null || endDate != null,
        onDateTap = { tapped ->
            val s = startDate
            val e = endDate
            if (s == null || e != null) {
                startDate = tapped
                endDate = null
            } else if (tapped.isBefore(s)) {
                startDate = tapped
                endDate = s
            } else {
                endDate = tapped
            }
        },
        onClear = { onApply(null, null) },
        onDismiss = onDismiss,
        onConfirm = {
            val sIso = startDate?.format(DateTimeFormatter.ISO_LOCAL_DATE)
            val eIso = (endDate ?: startDate)?.format(DateTimeFormatter.ISO_LOCAL_DATE)
            onApply(sIso, eIso)
        }
    )
}

/**
 * Reusable swipeable month calendar supporting both single-date and date-range selection.
 */
@Composable
fun UrpMonthCalendar(
    initialMonth: YearMonth,
    selectedStartDate: LocalDate?,
    selectedEndDate: LocalDate? = selectedStartDate,
    showTodayButton: Boolean = false,
    pagerHeight: Dp = 232.dp,
    onDateTap: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalUrpColors.current
    val baseMonth = remember { YearMonth.now().minusMonths(120) }
    val initialMonthOffset = remember(initialMonth) {
        val diff = (initialMonth.year - baseMonth.year) * 12 + (initialMonth.monthValue - baseMonth.monthValue)
        diff.coerceIn(0, 240)
    }
    val pagerState = rememberPagerState(initialPage = initialMonthOffset, pageCount = { 241 })
    val scope = rememberCoroutineScope()
    val visibleMonth = remember(pagerState.currentPage) { baseMonth.plusMonths(pagerState.currentPage.toLong()) }
    val today = remember { LocalDate.now() }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "${visibleMonth.month.getDisplayName(TextStyle.FULL, Locale.getDefault())} ${visibleMonth.year}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (showTodayButton) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(colors.cardSurfaceSubtle)
                            .border(1.dp, colors.cardBorder, CircleShape)
                            .clickable {
                                onDateTap(today)
                                val todayYm = YearMonth.from(today)
                                val targetPage = ((todayYm.year - baseMonth.year) * 12 + (todayYm.monthValue - baseMonth.monthValue))
                                    .coerceIn(0, 240)
                                scope.launch { pagerState.animateScrollToPage(targetPage) }
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            "Today",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(colors.cardSurfaceSubtle)
                        .border(1.dp, colors.cardBorder, CircleShape)
                        .clickable {
                            if (pagerState.currentPage > 0) {
                                scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.ChevronLeft, contentDescription = "Previous month", tint = colors.textPrimary, modifier = Modifier.size(18.dp))
                }
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(colors.cardSurfaceSubtle)
                        .border(1.dp, colors.cardBorder, CircleShape)
                        .clickable {
                            if (pagerState.currentPage < 240) {
                                scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.ChevronRight, contentDescription = "Next month", tint = colors.textPrimary, modifier = Modifier.size(18.dp))
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        Row(modifier = Modifier.fillMaxWidth()) {
            listOf("Su", "Mo", "Tu", "We", "Th", "Fr", "Sa").forEach { dayName ->
                Text(
                    text = dayName,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textMuted
                )
            }
        }

        Spacer(Modifier.height(4.dp))

        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 0,
            modifier = Modifier
                .fillMaxWidth()
                .height(pagerHeight)
        ) { page ->
            val month = remember(page) { baseMonth.plusMonths(page.toLong()) }
            val firstDayOffset = remember(month) { month.atDay(1).dayOfWeek.value % 7 }
            val daysInMonth = remember(month) { month.lengthOfMonth() }

            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceEvenly
            ) {
                for (week in 0 until 6) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (dow in 0 until 7) {
                            val dayNum = week * 7 + dow - firstDayOffset + 1
                            if (dayNum in 1..daysInMonth) {
                                val date = month.atDay(dayNum)
                                val isStart = date == selectedStartDate
                                val isEnd = date == selectedEndDate
                                val isInRange = selectedStartDate != null && selectedEndDate != null &&
                                    date.isAfter(selectedStartDate) && date.isBefore(selectedEndDate)
                                val isToday = date == today

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(36.dp)
                                        .background(
                                            if (isInRange) colors.primarySubtle else Color.Transparent
                                        )
                                        .clickable { onDateTap(date) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isStart || isEnd) colors.invertedSurface else Color.Transparent
                                            )
                                            .then(
                                                if (isToday && !isStart && !isEnd) {
                                                    Modifier.border(1.dp, colors.primary.copy(alpha = 0.5f), CircleShape)
                                                } else {
                                                    Modifier
                                                }
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = dayNum.toString(),
                                            fontSize = 12.sp,
                                            fontWeight = if (isStart || isEnd || isToday) FontWeight.Bold else FontWeight.Medium,
                                            color = when {
                                                isStart || isEnd -> colors.onInvertedSurface
                                                isInRange -> colors.primary
                                                else -> colors.textPrimary
                                            }
                                        )
                                    }
                                }
                            } else {
                                Spacer(Modifier.weight(1f).height(36.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UrpCalendarDialogBody(
    titleLabel: String,
    summaryText: String,
    summaryHasValue: Boolean,
    initialMonth: YearMonth,
    startDate: LocalDate?,
    endDate: LocalDate?,
    showClear: Boolean,
    onDateTap: (LocalDate) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val colors = LocalUrpColors.current

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = colors.cardSurface,
            tonalElevation = 0.dp,
            border = BorderStroke(1.dp, colors.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.Start
                ) {
                    Text(
                        titleLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = summaryText,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (summaryHasValue) colors.textPrimary else colors.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Start
                    )
                }

                Spacer(Modifier.height(12.dp))

                UrpMonthCalendar(
                    initialMonth = initialMonth,
                    selectedStartDate = startDate,
                    selectedEndDate = endDate,
                    showTodayButton = false,
                    pagerHeight = 232.dp,
                    onDateTap = onDateTap
                )

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (showClear) {
                        TextButton(onClick = onClear) {
                            Text("Clear", color = colors.danger)
                        }
                    } else {
                        Spacer(Modifier.width(1.dp))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = onDismiss) {
                            Text("Cancel", color = colors.textMuted)
                        }
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(colors.invertedSurface)
                                .clickable { onConfirm() }
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Text("Apply", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = colors.onInvertedSurface)
                        }
                    }
                }
            }
        }
    }
}
