package io.github.search4asraful.urpwallet.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.filled.SystemUpdate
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.search4asraful.urpwallet.logic.CurrencyManager
import io.github.search4asraful.urpwallet.ui.WalletUiState
import io.github.search4asraful.urpwallet.ui.components.PickerOption
import io.github.search4asraful.urpwallet.ui.components.StatusPill
import io.github.search4asraful.urpwallet.ui.components.UrpBentoCard
import io.github.search4asraful.urpwallet.ui.components.UrpDeleteDialog
import io.github.search4asraful.urpwallet.ui.components.UrpFullScreenModal
import io.github.search4asraful.urpwallet.ui.components.UrpModalActionBar
import io.github.search4asraful.urpwallet.ui.components.UrpModalHeader
import io.github.search4asraful.urpwallet.ui.components.UrpPickerSheet
import io.github.search4asraful.urpwallet.ui.components.UrpPinDialer
import io.github.search4asraful.urpwallet.ui.components.UrpSegmentedPill
import io.github.search4asraful.urpwallet.ui.theme.LocalUrpColors
import io.github.search4asraful.urpwallet.ui.theme.colorsForMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    state: WalletUiState,
    onSetTheme: (Int) -> Unit,
    onSetCurrency: (String) -> Unit,
    onSetDateFormat: (String) -> Unit,
    onSetPin: (String) -> Unit,
    onDisablePin: (String) -> Unit,
    onSetScreenSecurity: (Boolean) -> Unit,
    onSetAutoLockOnBackground: (Boolean) -> Unit,
    onSetAutoLockDelay: (String) -> Unit,
    onExportJson: (android.content.Context, android.net.Uri) -> Unit,
    onImportJson: (android.content.Context, android.net.Uri) -> Unit,
    onExportXls: (android.content.Context, android.net.Uri) -> Unit,
    onSaveGDrive: (String, String, Boolean, String, Int) -> Unit,
    onCompleteGDriveOAuth: (String, String?, Long) -> Unit,
    onBackupNowGDrive: () -> Unit,
    onRefreshGDriveBackups: () -> Unit,
    onRestoreGDrive: (String) -> Unit,
    onDeleteGDrive: (String) -> Unit,
    onDisconnectGDrive: () -> Unit,
    onCheckForUpdates: () -> Unit,
    onDismissUpdateDialog: () -> Unit,
    onResetDemo: () -> Unit
) {
    val colors = LocalUrpColors.current
    val context = LocalContext.current
    val appVersion = remember(context) {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull().orEmpty().ifBlank { "0.1.8" }
    }

    var showPinDialog by remember { mutableStateOf(false) }
    var showGDriveSheet by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var showCurrencySheet by remember { mutableStateOf(false) }
    var showDateFormatSheet by remember { mutableStateOf(false) }

    val exportJsonLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        uri?.let { onExportJson(context, it) }
    }
    val importJsonLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { onImportJson(context, it) }
    }
    val exportXlsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
    ) { uri ->
        uri?.let { onExportXls(context, it) }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. APPEARANCE
        item {
            SettingsGroupTitle("Appearance")
            Spacer(Modifier.height(8.dp))
            UrpBentoCard(cornerRadius = 24.dp, contentPadding = PaddingValues(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SettingsIconBadge(Icons.Default.Palette, colors.primary, colors.primarySubtle)
                    Column {
                        Text("Theme", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                        Text("Tap a theme to preview & apply", style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
                    }
                }
                Spacer(Modifier.height(14.dp))
                val themeRows = listOf(
                    listOf(0 to "Light", 1 to "Dark Obsidian"),
                    listOf(2 to "Midnight OLED", 3 to "Emerald Forest")
                )
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    themeRows.forEach { rowItems ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            rowItems.forEach { (id, label) ->
                                val preview = colorsForMode(id)
                                val selected = state.themeMode == id
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(preview.canvas)
                                        .border(
                                            width = if (selected) 2.dp else 1.dp,
                                            color = if (selected) colors.invertedSurface else colors.cardBorder,
                                            shape = RoundedCornerShape(18.dp)
                                        )
                                        .clickable { onSetTheme(id) }
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(preview.primary))
                                            Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(preview.accent))
                                        }
                                        if (selected) {
                                            Box(
                                                modifier = Modifier
                                                    .size(18.dp)
                                                    .clip(CircleShape)
                                                    .background(colors.invertedSurface),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(Icons.Default.Check, contentDescription = null, tint = colors.onInvertedSurface, modifier = Modifier.size(12.dp))
                                            }
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(18.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(preview.cardSurface)
                                            .border(1.dp, preview.cardBorder, RoundedCornerShape(6.dp))
                                            .padding(horizontal = 6.dp),
                                        contentAlignment = Alignment.CenterStart
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(0.55f)
                                                .height(4.dp)
                                                .clip(RoundedCornerShape(2.dp))
                                                .background(preview.textSecondary.copy(alpha = 0.6f))
                                        )
                                    }
                                    Text(
                                        label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = preview.textPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. PREFERENCES
        item {
            SettingsGroupTitle("Preferences")
            Spacer(Modifier.height(8.dp))
            UrpBentoCard(cornerRadius = 24.dp, contentPadding = PaddingValues(0.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showCurrencySheet = true }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SettingsIconBadge(Icons.Default.CurrencyExchange, colors.info, colors.infoSubtle)
                        Column {
                            Text("Base Currency", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                            Text("Used for net worth, budgets & reports", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(colors.cardSurfaceSubtle)
                                .border(1.dp, colors.cardBorder, CircleShape)
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(state.baseCurrency, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                        }
                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(18.dp))
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = colors.cardBorder)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showDateFormatSheet = true }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SettingsIconBadge(Icons.Default.CalendarToday, colors.purple, colors.purple.copy(alpha = 0.14f))
                        Column {
                            Text("Date Format", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                            Text("Display format across ledger & bills", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(colors.cardSurfaceSubtle)
                                .border(1.dp, colors.cardBorder, CircleShape)
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(state.dateFormat, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                        }
                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // 3. SECURITY
        item {
            SettingsGroupTitle("Security")
            Spacer(Modifier.height(8.dp))
            UrpBentoCard(cornerRadius = 24.dp, contentPadding = PaddingValues(16.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        SettingsIconBadge(Icons.Default.Lock, colors.primary, colors.primarySubtle)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Master PIN Lock", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                            StatusPill(
                                text = if (state.pinEnabled) "Active (Argon2id)" else "Disabled",
                                textColor = if (state.pinEnabled) colors.primary else colors.textMuted,
                                backgroundColor = if (state.pinEnabled) colors.primarySubtle else colors.cardSurfaceSubtle
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (state.pinEnabled) colors.dangerSubtle else colors.invertedSurface)
                            .clickable { showPinDialog = true }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            if (state.pinEnabled) "Disable" else "Enable",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (state.pinEnabled) colors.danger else colors.onInvertedSurface
                        )
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 14.dp), color = colors.cardBorder)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text("Block Screenshots & Recents", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
                        Text("Prevents screenshots, screen recording & app-switcher previews", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                    }
                    Switch(
                        checked = state.screenSecurityEnabled,
                        onCheckedChange = onSetScreenSecurity
                    )
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 14.dp), color = colors.cardBorder)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text("Auto-Lock on Background", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
                        Text("Locks UrpWallet when you leave the app (requires PIN)", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                    }
                    Switch(
                        checked = state.autoLockOnBackground,
                        enabled = state.pinEnabled,
                        onCheckedChange = onSetAutoLockOnBackground
                    )
                }
                if (state.pinEnabled && state.autoLockOnBackground) {
                    Spacer(Modifier.height(12.dp))
                    UrpSegmentedPill(
                        options = listOf(
                            "instant" to "Instant",
                            "1m" to "1m",
                            "3m" to "3m",
                            "5m" to "5m"
                        ),
                        selected = state.autoLockDelay,
                        onSelect = onSetAutoLockDelay
                    )
                }
            }
        }

        // 4. CLOUD & DATA PORTABILITY
        item {
            SettingsGroupTitle("Cloud & Data")
            Spacer(Modifier.height(8.dp))
            UrpBentoCard(cornerRadius = 24.dp, contentPadding = PaddingValues(16.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        SettingsIconBadge(Icons.Default.CloudUpload, colors.info, colors.infoSubtle)
                        Column {
                            Text("Google Drive Sync", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                            Text(
                                if (state.gdriveSettings.accessToken.isNotBlank()) "Connected (${state.gdriveSettings.userEmail.ifBlank { "OAuth" }})" else "Automated encrypted-ledger backups",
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
                            .background(colors.invertedSurface)
                            .clickable { showGDriveSheet = true }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            if (state.gdriveSettings.accessToken.isNotBlank()) "Manage" else "Setup",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.onInvertedSurface
                        )
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 14.dp), color = colors.cardBorder)

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SettingsIconBadge(Icons.Default.Storage, colors.purple, colors.purple.copy(alpha = 0.14f))
                    Column {
                        Text("Local Backups & Portability", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                        Text("Compatible with urpwallet Desktop", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SettingsPillButton(
                        icon = Icons.Default.Upload,
                        label = "Export JSON",
                        onClick = { exportJsonLauncher.launch("urpwallet_backup.json") },
                        modifier = Modifier.weight(1f)
                    )
                    SettingsPillButton(
                        icon = Icons.Default.Download,
                        label = "Import JSON",
                        onClick = { importJsonLauncher.launch(arrayOf("application/json", "*/*")) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(8.dp))
                SettingsPillButton(
                    icon = Icons.Default.TableChart,
                    label = "Export Transactions XLSX",
                    onClick = { exportXlsLauncher.launch("urpwallet_transactions.xlsx") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // 5. ABOUT & UPDATES
        item {
            SettingsGroupTitle("About")
            Spacer(Modifier.height(8.dp))
            UrpBentoCard(cornerRadius = 24.dp, contentPadding = PaddingValues(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        SettingsIconBadge(Icons.Default.SystemUpdate, colors.primary, colors.primarySubtle)
                        Column {
                            Text("App Updates", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                            Text(
                                state.updateResult?.message ?: "Version v$appVersion • GitHub Releases",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textMuted
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(colors.cardSurfaceSubtle)
                            .border(1.dp, colors.cardBorder, CircleShape)
                            .clickable(enabled = !state.isCheckingUpdate) { onCheckForUpdates() }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            if (state.isCheckingUpdate) "Checking..." else "Check",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                    }
                }
            }
        }

        // 6. DANGER ZONE
        item {
            SettingsGroupTitle("Danger Zone")
            Spacer(Modifier.height(8.dp))
            UrpBentoCard(
                cornerRadius = 24.dp,
                containerColor = colors.dangerSubtle.copy(alpha = if (colors.isDark) 0.3f else 0.6f),
                borderColor = colors.danger.copy(alpha = 0.35f),
                contentPadding = PaddingValues(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        SettingsIconBadge(Icons.Default.RestartAlt, colors.danger, colors.dangerSubtle)
                        Column {
                            Text("Reset & Demo Data", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                            Text("Wipes current ledger and loads sample data", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(colors.dangerSubtle)
                            .border(1.dp, colors.danger.copy(alpha = 0.4f), CircleShape)
                            .clickable { showResetConfirm = true }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text("Reset", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = colors.danger)
                    }
                }
            }
        }

        // Footer
        item {
            Text(
                "UrpWallet v$appVersion • Local-first & Private",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 8.dp)
            )
        }
    }

    if (showCurrencySheet) {
        UrpPickerSheet(
            title = "Base Currency",
            options = CurrencyManager.SUPPORTED_CURRENCIES.map { PickerOption(it.code, it.code, it.label) },
            selectedValue = state.baseCurrency,
            onSelect = onSetCurrency,
            onDismiss = { showCurrencySheet = false }
        )
    }

    if (showDateFormatSheet) {
        UrpPickerSheet(
            title = "Date Format",
            options = listOf(
                PickerOption("YYYY-MM-DD", "YYYY-MM-DD", "e.g. 2026-11-30"),
                PickerOption("DD/MM/YYYY", "DD/MM/YYYY", "e.g. 30/11/2026"),
                PickerOption("MM/DD/YYYY", "MM/DD/YYYY", "e.g. 11/30/2026")
            ),
            selectedValue = state.dateFormat,
            onSelect = onSetDateFormat,
            onDismiss = { showDateFormatSheet = false }
        )
    }

    state.updateResult?.takeIf { it.isUpdateAvailable }?.let { upd ->
        AlertDialog(
            onDismissRequest = onDismissUpdateDialog,
            containerColor = colors.cardSurface,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Update Available: v${upd.latestVersion}", fontWeight = FontWeight.Bold, color = colors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("A new release of UrpWallet is available (current: v${upd.currentVersion}).", color = colors.textSecondary)
                    if (upd.releaseNotes.isNotBlank()) {
                        Text(upd.releaseNotes, style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(upd.downloadUrl)))
                        }
                        onDismissUpdateDialog()
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.invertedSurface,
                        contentColor = colors.onInvertedSurface
                    )
                ) { Text("Download", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = onDismissUpdateDialog) { Text("Later", color = colors.textMuted) }
            }
        )
    }

    if (showPinDialog) {
        var pinInput by remember { mutableStateOf("") }
        val pinSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showPinDialog = false },
            sheetState = pinSheetState,
            containerColor = colors.cardSurface,
            contentColor = colors.textPrimary,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            dragHandle = { BottomSheetDefaults.DragHandle(color = colors.cardBorder) }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = if (state.pinEnabled) "Disable Master PIN" else "Set Master PIN",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                    Text(
                        text = if (state.pinEnabled) "Enter your 4-digit PIN to disable lock" else "Choose a 4-digit numeric PIN",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted
                    )
                }
                UrpPinDialer(
                    pin = pinInput,
                    onPinChange = { pinInput = it },
                    onPinComplete = { completed ->
                        if (state.pinEnabled) onDisablePin(completed) else onSetPin(completed)
                        showPinDialog = false
                    }
                )
            }
        }
    }

    if (showResetConfirm) {
        UrpDeleteDialog(
            title = "Reset Ledger?",
            message = "This will replace all current accounts, transactions, budgets, bills, and debts with sample demo data.",
            confirmLabel = "Reset",
            onConfirm = {
                onResetDemo()
                showResetConfirm = false
            },
            onDismiss = { showResetConfirm = false }
        )
    }

    if (showGDriveSheet) {
        GDriveConfigSheet(
            state = state,
            onDismiss = { showGDriveSheet = false },
            onAutoSaveSettings = onSaveGDrive,
            onSaveCredentialsOnly = { cid, csec ->
                onSaveGDrive(cid, csec, state.gdriveSettings.autoBackup, state.gdriveSettings.frequency, state.gdriveSettings.retentionCount)
            },
            onCompleteOAuth = onCompleteGDriveOAuth,
            onBackupNow = onBackupNowGDrive,
            onRefreshBackups = onRefreshGDriveBackups,
            onRestore = onRestoreGDrive,
            onDeleteBackup = onDeleteGDrive,
            onDisconnect = onDisconnectGDrive
        )
    }
}

@Composable
private fun SettingsGroupTitle(text: String) {
    val colors = LocalUrpColors.current
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = colors.textMuted,
        modifier = Modifier.padding(horizontal = 4.dp)
    )
}

@Composable
private fun SettingsIconBadge(icon: ImageVector, tint: Color, bg: Color) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bg),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun SettingsPillButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalUrpColors.current
    Row(
        modifier = modifier
            .height(44.dp)
            .clip(CircleShape)
            .background(colors.cardSurfaceSubtle)
            .border(1.dp, colors.cardBorder, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GDriveConfigSheet(
    state: WalletUiState,
    onDismiss: () -> Unit,
    onAutoSaveSettings: (String, String, Boolean, String, Int) -> Unit,
    onSaveCredentialsOnly: (String, String) -> Unit,
    onCompleteOAuth: (String, String?, Long) -> Unit,
    onBackupNow: () -> Unit,
    onRefreshBackups: () -> Unit,
    onRestore: (String) -> Unit,
    onDeleteBackup: (String) -> Unit,
    onDisconnect: () -> Unit
) {
    val colors = LocalUrpColors.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val sha1Fingerprint = remember(context) { getAppSha1Fingerprint(context) }
    val g = state.gdriveSettings
    var clientId by remember { mutableStateOf(g.clientId) }
    var clientSecret by remember { mutableStateOf(g.clientSecret) }
    var autoBackup by remember { mutableStateOf(g.autoBackup) }
    var frequency by remember { mutableStateOf(g.frequency) }
    var retention by remember { mutableStateOf(g.retentionCount.toString()) }
    var oauthInProgress by remember { mutableStateOf(false) }

    val authService = remember(context) { net.openid.appauth.AuthorizationService(context) }
    androidx.compose.runtime.DisposableEffect(authService) {
        onDispose { authService.dispose() }
    }

    androidx.compose.runtime.LaunchedEffect(g.accessToken.isNotBlank()) {
        if (g.accessToken.isNotBlank() && state.gdriveBackups.isEmpty()) {
            onRefreshBackups()
        }
    }

    val oauthLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val data = result.data
        if (data == null) {
            oauthInProgress = false
            android.widget.Toast.makeText(context, "Google sign-in cancelled", android.widget.Toast.LENGTH_SHORT).show()
            return@rememberLauncherForActivityResult
        }
        val resp = net.openid.appauth.AuthorizationResponse.fromIntent(data)
        val ex = net.openid.appauth.AuthorizationException.fromIntent(data)
        if (resp != null) {
            val tokenReq = resp.createTokenExchangeRequest()
            val secret = clientSecret.trim()
            val callback = net.openid.appauth.AuthorizationService.TokenResponseCallback { tokenResp, tokenEx ->
                oauthInProgress = false
                if (tokenResp?.accessToken != null) {
                    val expiresAtSec = (tokenResp.accessTokenExpirationTime ?: (System.currentTimeMillis() + 3600_000L)) / 1000L
                    onCompleteOAuth(tokenResp.accessToken!!, tokenResp.refreshToken, expiresAtSec)
                } else {
                    val msg = tokenEx?.errorDescription ?: tokenEx?.error ?: "Token exchange failed"
                    android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_LONG).show()
                }
            }
            if (secret.isNotBlank()) {
                authService.performTokenRequest(tokenReq, net.openid.appauth.ClientSecretPost(secret), callback)
            } else {
                authService.performTokenRequest(tokenReq, callback)
            }
        } else {
            oauthInProgress = false
            val msg = ex?.errorDescription ?: ex?.error ?: "Google sign-in failed"
            android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_LONG).show()
        }
    }

    fun launchOAuth() {
        val cleanId = clientId.trim()
            .removePrefix("https://")
            .removePrefix("http://")
            .trimEnd('/')
        if (cleanId.isBlank()) {
            android.widget.Toast.makeText(context, "Please enter your OAuth Client ID", android.widget.Toast.LENGTH_SHORT).show()
            return
        }
        clientId = cleanId
        onSaveCredentialsOnly(cleanId, clientSecret.trim())
        oauthInProgress = true
        val serviceConfig = net.openid.appauth.AuthorizationServiceConfiguration(
            android.net.Uri.parse("https://accounts.google.com/o/oauth2/v2/auth"),
            android.net.Uri.parse("https://oauth2.googleapis.com/token")
        )
        val redirectUri = android.net.Uri.parse("${context.packageName}:/oauth2redirect")
        val authReq = net.openid.appauth.AuthorizationRequest.Builder(
            serviceConfig,
            cleanId,
            net.openid.appauth.ResponseTypeValues.CODE,
            redirectUri
        )
            .setScopes("https://www.googleapis.com/auth/drive.file", "email")
            .setPrompt("consent")
            .setAdditionalParameters(mapOf("access_type" to "offline"))
            .build()
        val intent = authService.getAuthorizationRequestIntent(authReq)
        oauthLauncher.launch(intent)
    }

    UrpFullScreenModal(onDismiss = onDismiss) {
        UrpModalHeader(
            title = "Google Drive Sync",
            subtitle = "Automated ledger snapshot backups",
            icon = Icons.Default.CloudUpload,
            iconTint = colors.info,
            iconBg = colors.infoSubtle,
            onDismiss = onDismiss
        )
        Spacer(Modifier.height(14.dp))
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            val isSetupComplete = g.accessToken.isNotBlank()

            if (!isSetupComplete) {
                UrpBentoCard(cornerRadius = 20.dp, contentPadding = PaddingValues(16.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "OAuth Credentials",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                        OutlinedTextField(
                            value = clientId,
                            onValueChange = { clientId = it },
                            label = { Text("OAuth Client ID") },
                            visualTransformation = PasswordVisualTransformation('•'),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = clientSecret,
                            onValueChange = { clientSecret = it },
                            label = { Text("OAuth Client Secret (optional)") },
                            visualTransformation = PasswordVisualTransformation('•'),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = "Credentials are masked and encrypted on-device.",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted
                        )
                    }
                }

                // Setup Guide
                UrpBentoCard(cornerRadius = 20.dp, contentPadding = PaddingValues(16.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Google Drive Setup Guide",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                        val guideSteps = listOf(
                            "Open Google Cloud Console and create or select a project.",
                            "Enable the Google Drive API for that project.",
                            "Configure OAuth Consent Screen (Audience) and add your Google email as a Test User (required for personal Client IDs in Testing mode).",
                            "Create an OAuth 2.0 Client ID (Android) using the Package Name and SHA-1 below, and enable \"Custom URI scheme\" under its Advanced settings.",
                            "Paste your OAuth Client ID above and tap Save & Connect Google.",
                            "If Google warns \"Google hasn't verified this app\", tap Advanced → Go to urpwallet (unsafe) — this is normal for your own Client ID.",
                            "On the permissions screen, make sure to check the box allowing Google Drive file access so backups and restores work."
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            guideSteps.forEachIndexed { index, step ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(colors.invertedSurface),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${index + 1}",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.onInvertedSurface
                                        )
                                    }
                                    Text(
                                        text = step,
                                        style = MaterialTheme.typography.bodySmall,
                                        lineHeight = 19.sp,
                                        color = colors.textSecondary,
                                        modifier = Modifier.weight(1f).padding(top = 2.dp)
                                    )
                                }
                            }
                        }
                        HorizontalDivider(color = colors.cardBorder)
                        CopyableOAuthInfoRow(
                            label = "Package Name",
                            value = context.packageName,
                            onCopy = {
                                clipboard.setText(AnnotatedString(context.packageName))
                                android.widget.Toast.makeText(context, "Package name copied", android.widget.Toast.LENGTH_SHORT).show()
                            }
                        )
                        CopyableOAuthInfoRow(
                            label = "SHA-1 Fingerprint",
                            value = sha1Fingerprint,
                            onCopy = {
                                clipboard.setText(AnnotatedString(sha1Fingerprint))
                                android.widget.Toast.makeText(context, "SHA-1 fingerprint copied", android.widget.Toast.LENGTH_SHORT).show()
                            }
                        )
                    }
                }
            } else {
                // Connected Account Hero Card
                UrpBentoCard(
                    cornerRadius = 24.dp,
                    subtleGradient = true,
                    contentPadding = PaddingValues(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Google Drive Connected",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary
                            )
                            StatusPill("Active", colors.primary, colors.primarySubtle)
                        }
                        Text(
                            text = g.userEmail.ifBlank { "Google OAuth" },
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textSecondary
                        )
                        Text(
                            text = "Client ID & Secret: •••••••••••• (Encrypted)",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted
                        )
                        if (g.lastBackupTime.isNotBlank()) {
                            Text(
                                text = "Last backup: ${formatIsoTimestamp(g.lastBackupTime)} (${g.lastBackupStatus.ifBlank { "success" }})",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Auto Backup Card
                UrpBentoCard(cornerRadius = 20.dp, contentPadding = PaddingValues(16.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Auto Backup",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Scheduled Backup", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = colors.textPrimary)
                                Text("Runs automatically in the background", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                            }
                            Switch(
                                checked = autoBackup,
                                onCheckedChange = { newVal ->
                                    autoBackup = newVal
                                    onAutoSaveSettings(clientId, clientSecret, newVal, frequency, retention.toIntOrNull() ?: 10)
                                }
                            )
                        }
                        Text("Frequency", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                        UrpSegmentedPill(
                            options = listOf("hourly" to "Hourly", "daily" to "Daily", "weekly" to "Weekly"),
                            selected = frequency,
                            onSelect = { newFreq ->
                                frequency = newFreq
                                onAutoSaveSettings(clientId, clientSecret, autoBackup, newFreq, retention.toIntOrNull() ?: 10)
                            }
                        )
                        OutlinedTextField(
                            value = retention,
                            onValueChange = { newRet ->
                                retention = newRet
                                val parsed = newRet.toIntOrNull()
                                if (parsed != null && parsed > 0) {
                                    onAutoSaveSettings(clientId, clientSecret, autoBackup, frequency, parsed)
                                }
                            },
                            label = { Text("Retention Count (max backups kept)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // Manual Backup & Restore Card
                UrpBentoCard(cornerRadius = 20.dp, contentPadding = PaddingValues(16.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Manual Backup & Restore",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .clip(CircleShape)
                                    .background(if (!state.isSyncing) colors.invertedSurface else colors.cardSurfaceSubtle)
                                    .clickable(enabled = !state.isSyncing) { onBackupNow() },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    if (state.isSyncing) "Syncing..." else "Backup Now",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (!state.isSyncing) colors.onInvertedSurface else colors.textMuted
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .clip(CircleShape)
                                    .background(colors.cardSurfaceSubtle)
                                    .border(1.dp, colors.cardBorder, CircleShape)
                                    .clickable { onRefreshBackups() },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "List Backups",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textPrimary
                                )
                            }
                        }
                        if (state.gdriveBackups.isNotEmpty()) {
                            var deletingBackup by remember { mutableStateOf<io.github.search4asraful.urpwallet.sync.BackupFileInfo?>(null) }
                            HorizontalDivider(color = colors.cardBorder)
                            state.gdriveBackups.forEach { file ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(colors.cardSurfaceSubtle)
                                        .border(1.dp, colors.cardBorder, RoundedCornerShape(14.dp))
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = formatBackupTimestamp(file),
                                        modifier = Modifier.weight(1f),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium,
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(CircleShape)
                                                .background(colors.primarySubtle)
                                                .clickable { onRestore(file.id) },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Default.Restore, contentDescription = "Restore", tint = colors.primary, modifier = Modifier.size(17.dp))
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(CircleShape)
                                                .background(colors.dangerSubtle)
                                                .clickable { deletingBackup = file },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete backup", tint = colors.danger, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                            deletingBackup?.let { target ->
                                UrpDeleteDialog(
                                    title = "Delete Backup",
                                    message = "Delete backup from ${formatBackupTimestamp(target)} on Google Drive?",
                                    onConfirm = {
                                        onDeleteBackup(target.id)
                                        deletingBackup = null
                                    },
                                    onDismiss = { deletingBackup = null }
                                )
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(CircleShape)
                        .background(colors.dangerSubtle)
                        .border(1.dp, colors.danger.copy(alpha = 0.35f), CircleShape)
                        .clickable { onDisconnect() },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "Disconnect Google Drive",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = colors.danger
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        if (g.accessToken.isBlank()) {
            UrpModalActionBar(
                saveLabel = if (oauthInProgress) "Connecting..." else "Save & Connect Google",
                saveEnabled = !oauthInProgress,
                onSave = { launchOAuth() }
            )
        }
    }
}

@Composable
private fun CopyableOAuthInfoRow(
    label: String,
    value: String,
    onCopy: () -> Unit
) {
    val colors = LocalUrpColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(colors.cardSurfaceSubtle)
            .border(1.dp, colors.cardBorder, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = colors.textMuted)
            Text(value, style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
        }
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(colors.cardSurface)
                .border(1.dp, colors.cardBorder, CircleShape)
                .clickable(onClick = onCopy),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.ContentCopy, contentDescription = "Copy $label", tint = colors.textPrimary, modifier = Modifier.size(15.dp))
        }
    }
}

private fun getAppSha1Fingerprint(context: android.content.Context): String {
    return runCatching {
        val pm = context.packageManager
        val pkgName = context.packageName
        @Suppress("DEPRECATION")
        val signatures = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
            val info = pm.getPackageInfo(pkgName, android.content.pm.PackageManager.GET_SIGNING_CERTIFICATES)
            info.signingInfo?.apkContentsSigners ?: info.signingInfo?.signingCertificateHistory
        } else {
            pm.getPackageInfo(pkgName, android.content.pm.PackageManager.GET_SIGNATURES).signatures
        }
        val certBytes = signatures?.firstOrNull()?.toByteArray() ?: return "Unavailable"
        val digest = java.security.MessageDigest.getInstance("SHA-1").digest(certBytes)
        digest.joinToString(":") { "%02X".format(it) }
    }.getOrDefault("Unavailable")
}

private fun formatIsoTimestamp(raw: String): String {
    val instant = runCatching { java.time.Instant.parse(raw) }.getOrNull() ?: return raw
    val localDt = java.time.LocalDateTime.ofInstant(instant, java.time.ZoneId.systemDefault())
    val formatter = java.time.format.DateTimeFormatter.ofPattern("MMM dd, yyyy • h:mm a", java.util.Locale.getDefault())
    return localDt.format(formatter)
}

private fun formatBackupTimestamp(file: io.github.search4asraful.urpwallet.sync.BackupFileInfo): String {
    val rawIso = (file.modifiedTime ?: file.createdTime)?.takeIf { it.isNotBlank() }
    if (rawIso != null) {
        val formatted = formatIsoTimestamp(rawIso)
        if (formatted != rawIso) return formatted
    }
    val stem = file.name.removePrefix("urpwallet_backup_").removeSuffix(".json")
    val tIdx = stem.indexOf('T')
    if (tIdx > 0) {
        val candidate = "${stem.substring(0, tIdx)}T${stem.substring(tIdx + 1).replace('-', ':')}"
        val formatted = formatIsoTimestamp(candidate)
        if (formatted != candidate) return formatted
    }
    return file.name
}
