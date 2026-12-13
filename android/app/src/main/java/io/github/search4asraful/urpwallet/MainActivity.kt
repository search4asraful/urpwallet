package io.github.search4asraful.urpwallet

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import io.github.search4asraful.urpwallet.data.model.CreateTransactionInput
import io.github.search4asraful.urpwallet.data.model.TransactionFilter
import io.github.search4asraful.urpwallet.data.model.TransactionType
import io.github.search4asraful.urpwallet.data.model.TransactionWithDetails
import io.github.search4asraful.urpwallet.data.model.UpdateTransactionInput
import io.github.search4asraful.urpwallet.logic.CurrencyManager
import io.github.search4asraful.urpwallet.ui.MainViewModel
import io.github.search4asraful.urpwallet.ui.components.ConfirmDeleteDialog
import io.github.search4asraful.urpwallet.ui.components.LocalPrivacyMode
import io.github.search4asraful.urpwallet.ui.components.PinLockOverlay
import io.github.search4asraful.urpwallet.ui.components.UrpModalHost
import io.github.search4asraful.urpwallet.ui.screens.AccountsScreen
import io.github.search4asraful.urpwallet.ui.screens.CategoriesScreen
import io.github.search4asraful.urpwallet.ui.screens.DashboardScreen
import io.github.search4asraful.urpwallet.ui.screens.MoreDestination
import io.github.search4asraful.urpwallet.ui.screens.MoreHubScreen
import io.github.search4asraful.urpwallet.ui.screens.PlanScreen
import io.github.search4asraful.urpwallet.ui.screens.PlanSubTab
import io.github.search4asraful.urpwallet.ui.screens.ReportsScreen
import io.github.search4asraful.urpwallet.ui.screens.SettingsScreen
import io.github.search4asraful.urpwallet.ui.screens.ShoppingListScreen
import io.github.search4asraful.urpwallet.ui.screens.TagsScreen
import io.github.search4asraful.urpwallet.ui.screens.TransactionFormModal
import io.github.search4asraful.urpwallet.ui.screens.TransactionsScreen
import io.github.search4asraful.urpwallet.ui.theme.LocalUrpColors
import io.github.search4asraful.urpwallet.ui.theme.UrpWalletTheme

class MainActivity : FragmentActivity() {
    private val viewModel: MainViewModel by viewModels()
    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ -> }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        window.decorView.filterTouchesWhenObscured = true
        enableEdgeToEdge()
        setContent {
            val state by viewModel.uiState.collectAsState()
            LaunchedEffect(state.screenSecurityEnabled) {
                if (state.screenSecurityEnabled) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }
            UrpWalletTheme(themeMode = state.themeMode) {
                if (state.isLocked) {
                    val canBiometric = remember {
                        BiometricManager.from(this).canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG) ==
                            BiometricManager.BIOMETRIC_SUCCESS
                    }
                    PinLockOverlay(
                        pinError = state.pinError,
                        lockoutRemainingSec = state.pinLockoutRemainingSec,
                        onUnlock = viewModel::unlockWithPin,
                        onBiometricClick = if (canBiometric) {
                            { showBiometricPrompt() }
                        } else null
                    )
                } else {
                    MainAppShell(viewModel = viewModel)
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        viewModel.onAppForegrounded()
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) {
            viewModel.onAppBackgrounded()
        }
    }

    private fun showBiometricPrompt() {
        val executor = ContextCompat.getMainExecutor(this)
        val prompt = BiometricPrompt(
            this,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    viewModel.unlockWithBiometric()
                }
            }
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Unlock UrpWallet")
            .setSubtitle("Authenticate using your biometric credential")
            .setNegativeButtonText("Use PIN")
            .build()
        prompt.authenticate(info)
    }
}

private enum class MainTab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Default.Dashboard),
    LEDGER("Ledger", Icons.AutoMirrored.Filled.ReceiptLong),
    PLAN("Plan", Icons.Default.TrackChanges),
    MORE("More", Icons.Default.GridView)
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun MainAppShell(viewModel: MainViewModel) {
    val state by viewModel.uiState.collectAsState()
    val colors = LocalUrpColors.current
    val snackbarHostState = remember { SnackbarHostState() }

    var activeTab by remember { mutableStateOf(MainTab.HOME) }
    var planSubTab by remember { mutableStateOf(PlanSubTab.BUDGETS) }
    var moreSubScreen by remember { mutableStateOf<MoreDestination?>(null) }

    var showQuickAddTx by remember { mutableStateOf(false) }
    var quickAddInitialType by remember { mutableStateOf(TransactionType.EXPENSE) }
    var showFabSpeedDial by remember { mutableStateOf(false) }
    var editingDashboardTx by remember { mutableStateOf<TransactionWithDetails?>(null) }
    var deletingDashboardTx by remember { mutableStateOf<TransactionWithDetails?>(null) }

    BackHandler(enabled = activeTab == MainTab.MORE && moreSubScreen != null) {
        moreSubScreen = null
    }

    LaunchedEffect(state.toast) {
        state.toast?.let { t ->
            snackbarHostState.showSnackbar(t.message)
            viewModel.dismissToast()
        }
    }

    fun navigateToLedger(filter: TransactionFilter = TransactionFilter()) {
        viewModel.updateTxFilter(filter)
        moreSubScreen = null
        activeTab = MainTab.LEDGER
    }

    val topBarTitle = when (activeTab) {
        MainTab.HOME -> "UrpWallet"
        MainTab.LEDGER -> "Ledger"
        MainTab.PLAN -> "Plan"
        MainTab.MORE -> moreSubScreen?.title ?: "More"
    }

    CompositionLocalProvider(LocalPrivacyMode provides state.privacyMode) {
        UrpModalHost {
            Box(modifier = Modifier.fillMaxSize().background(colors.canvas)) {
                Scaffold(
                    containerColor = colors.canvas,
                    snackbarHost = {
                        SnackbarHost(
                            hostState = snackbarHostState,
                            modifier = Modifier.padding(bottom = 84.dp)
                        ) { data ->
                            Snackbar(
                                snackbarData = data,
                                shape = RoundedCornerShape(16.dp),
                                containerColor = colors.invertedSurface,
                                contentColor = colors.onInvertedSurface
                            )
                        }
                    },
                    topBar = {
                        val topBarBrush = if (!colors.isDark) {
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.0f to Color(0xFF065F46),
                                    0.42f to Color(0xFF10B981).copy(alpha = 0.72f),
                                    0.78f to Color(0xFFA7F3D0).copy(alpha = 0.45f),
                                    1.0f to colors.canvas
                                )
                            )
                        } else {
                            Brush.verticalGradient(listOf(colors.canvas, colors.canvas))
                        }
                        Column(
                            modifier = Modifier.background(topBarBrush)
                        ) {
                            TopAppBar(
                                navigationIcon = {
                                    AnimatedVisibility(
                                        visible = activeTab == MainTab.MORE && moreSubScreen != null,
                                        enter = fadeIn(tween(140)) + expandHorizontally(tween(150)),
                                        exit = fadeOut(tween(100)) + shrinkHorizontally(tween(140))
                                    ) {
                                        IconButton(onClick = { moreSubScreen = null }) {
                                            Icon(
                                                Icons.AutoMirrored.Filled.ArrowBack,
                                                contentDescription = "Back",
                                                tint = colors.textPrimary
                                            )
                                        }
                                    }
                                },
                                title = {
                                    Text(
                                        topBarTitle,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = colors.textPrimary
                                    )
                                },
                                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                                actions = {
                                    IconButton(onClick = viewModel::togglePrivacyMode) {
                                        Icon(
                                            imageVector = if (state.privacyMode) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                            contentDescription = "Toggle privacy mode",
                                            tint = if (state.privacyMode) colors.primary else colors.textSecondary
                                        )
                                    }
                                    if (state.pinEnabled) {
                                        IconButton(onClick = viewModel::lockApp) {
                                            Icon(Icons.Default.Lock, contentDescription = "Lock app", tint = colors.textSecondary)
                                        }
                                    }
                                }
                            )
                            HorizontalDivider(
                                thickness = 1.dp,
                                color = if (!colors.isDark) colors.primary.copy(alpha = 0.14f) else colors.cardBorder
                            )
                        }
                    }
                ) { padding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = padding.calculateTopPadding())
                    ) {
                        AnimatedContent(
                            targetState = activeTab,
                            transitionSpec = {
                                (fadeIn(tween(150)) + slideInVertically(tween(150)) { it / 48 })
                                    .togetherWith(fadeOut(tween(100)))
                            },
                            label = "MainTabTransition"
                        ) { currentTab ->
                            when (currentTab) {
                            MainTab.HOME -> DashboardScreen(
                                state = state,
                                onQuickAddTransaction = { type ->
                                    quickAddInitialType = type
                                    showQuickAddTx = true
                                },
                                onEditTransaction = { item -> editingDashboardTx = item },
                                onNavigateToTransactions = { navigateToLedger(TransactionFilter()) },
                                onNavigateToBills = {
                                    planSubTab = PlanSubTab.BILLS
                                    activeTab = MainTab.PLAN
                                },
                                onNavigateToBudgets = {
                                    planSubTab = PlanSubTab.BUDGETS
                                    activeTab = MainTab.PLAN
                                },
                                onPayBill = viewModel::payBillNow,
                                onSettleOverdue = viewModel::settleBillOverdue,
                                onSeedDemo = viewModel::resetAndSeedDemoData
                            )
                            MainTab.LEDGER -> TransactionsScreen(
                                state = state,
                                onFilterChange = viewModel::updateTxFilter,
                                onCreateTransaction = viewModel::createTransaction,
                                onUpdateTransaction = viewModel::updateTransaction,
                                onDeleteTransaction = viewModel::deleteTransaction,
                                onDeleteBulk = viewModel::deleteTransactionsBulk,
                                showAddSheet = showQuickAddTx,
                                initialTxType = quickAddInitialType,
                                onDismissAddSheet = { showQuickAddTx = false }
                            )
                            MainTab.PLAN -> PlanScreen(
                                state = state,
                                selectedSubTab = planSubTab,
                                onSelectSubTab = { planSubTab = it },
                                onDrillDownToLedger = { filter -> navigateToLedger(filter) },
                                onCreateBudget = viewModel::createBudget,
                                onUpdateBudget = viewModel::updateBudget,
                                onDeleteBudget = viewModel::deleteBudget,
                                onCreateBill = viewModel::createBill,
                                onUpdateBill = viewModel::updateBill,
                                onDeleteBill = viewModel::deleteBill,
                                onPayBill = viewModel::payBillNow,
                                onSettleOverdue = viewModel::settleBillOverdue,
                                onCreateGoal = viewModel::createGoal,
                                onUpdateGoal = viewModel::updateGoal,
                                onAddGoalContribution = viewModel::addGoalContribution,
                                onDeleteGoal = viewModel::deleteGoal,
                                onCreateDebt = viewModel::createDebt,
                                onUpdateDebt = viewModel::updateDebt,
                                onDeleteDebt = viewModel::deleteDebt,
                                onRecordDebtPayment = viewModel::recordDebtPayment
                            )
                            MainTab.MORE -> AnimatedContent(
                                targetState = moreSubScreen,
                                transitionSpec = {
                                    if (targetState != null) {
                                        (fadeIn(tween(150)) + slideInHorizontally(tween(160)) { it / 8 })
                                            .togetherWith(fadeOut(tween(100)) + slideOutHorizontally(tween(140)) { -it / 12 })
                                    } else {
                                        (fadeIn(tween(150)) + slideInHorizontally(tween(160)) { -it / 8 })
                                            .togetherWith(fadeOut(tween(100)) + slideOutHorizontally(tween(140)) { it / 12 })
                                    }
                                },
                                label = "MoreSubScreenTransition"
                            ) { currentSubScreen ->
                                when (currentSubScreen) {
                                    null -> MoreHubScreen(
                                        state = state,
                                        onNavigate = { dest -> moreSubScreen = dest }
                                    )
                                    MoreDestination.ACCOUNTS -> AccountsScreen(
                                        state = state,
                                        onCreateAccount = viewModel::createAccount,
                                        onUpdateAccount = viewModel::updateAccount,
                                        onDeleteAccount = viewModel::deleteAccount,
                                        onRecalculateAccount = viewModel::recalculateAccountBalance
                                    )
                                    MoreDestination.REPORTS -> ReportsScreen(
                                        state = state,
                                        onMonthChange = viewModel::setReportMonth,
                                        onDrillDownToLedger = { filter -> navigateToLedger(filter) }
                                    )
                                    MoreDestination.SHOPPING -> ShoppingListScreen(
                                        state = state,
                                        onCreateItem = viewModel::createShoppingItem,
                                        onUpdateItem = viewModel::updateShoppingItem,
                                        onToggleChecked = viewModel::toggleShoppingItem,
                                        onDeleteItem = viewModel::deleteShoppingItem,
                                        onClearChecked = viewModel::clearCheckedShoppingItems
                                    )
                                    MoreDestination.CATEGORIES -> CategoriesScreen(
                                        state = state,
                                        onCreateCategory = viewModel::createCategory,
                                        onUpdateCategory = viewModel::updateCategory,
                                        onDeleteCategory = viewModel::deleteCategory,
                                        onDrillDownToLedger = { filter -> navigateToLedger(filter) }
                                    )
                                    MoreDestination.TAGS -> TagsScreen(
                                        state = state,
                                        onCreateTag = viewModel::createTag,
                                        onUpdateTag = viewModel::updateTag,
                                        onDeleteTag = viewModel::deleteTag,
                                        onDrillDownToLedger = { filter -> navigateToLedger(filter) }
                                    )
                                    MoreDestination.SETTINGS -> SettingsScreen(
                                        state = state,
                                        onSetTheme = viewModel::setThemeMode,
                                        onSetCurrency = viewModel::setBaseCurrency,
                                        onSetDateFormat = viewModel::setDateFormat,
                                        onSetPin = viewModel::setMasterPin,
                                        onDisablePin = viewModel::disableMasterPin,
                                        onSetScreenSecurity = viewModel::setScreenSecurity,
                                        onSetAutoLockOnBackground = viewModel::setAutoLockOnBackground,
                                        onSetAutoLockDelay = viewModel::setAutoLockDelay,
                                        onExportJson = viewModel::exportJsonToUri,
                                        onImportJson = viewModel::importJsonFromUri,
                                        onExportXls = viewModel::exportXlsToUri,
                                        onSaveGDrive = viewModel::saveGDriveConfig,
                                        onCompleteGDriveOAuth = viewModel::completeGDriveOAuth,
                                        onBackupNowGDrive = viewModel::triggerGDriveBackupNow,
                                        onRefreshGDriveBackups = viewModel::refreshGDriveBackups,
                                        onRestoreGDrive = viewModel::restoreGDriveBackup,
                                        onDeleteGDrive = viewModel::deleteGDriveBackup,
                                        onDisconnectGDrive = viewModel::disconnectGDrive,
                                        onCheckForUpdates = viewModel::checkForUpdates,
                                        onDismissUpdateDialog = viewModel::dismissUpdateDialog,
                                        onResetDemo = viewModel::resetAndSeedDemoData
                                    )
                                }
                            }
                        }
                        }
                    }
                }

                // Speed-dial backdrop & menu
                AnimatedVisibility(
                    visible = showFabSpeedDial,
                    enter = fadeIn(tween(150)),
                    exit = fadeOut(tween(120)),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.45f))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { showFabSpeedDial = false }
                    )
                }

                AnimatedVisibility(
                    visible = showFabSpeedDial,
                    enter = fadeIn(tween(160)) + slideInVertically(tween(160)) { it / 3 },
                    exit = fadeOut(tween(120)) + slideOutVertically(tween(120)) { it / 3 },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .navigationBarsPadding()
                        .padding(end = 16.dp, bottom = 84.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SpeedDialPill(
                            label = "Expense",
                            icon = Icons.Default.ArrowUpward,
                            tint = colors.danger,
                            onClick = {
                                showFabSpeedDial = false
                                quickAddInitialType = TransactionType.EXPENSE
                                showQuickAddTx = true
                            }
                        )
                        SpeedDialPill(
                            label = "Income",
                            icon = Icons.Default.ArrowDownward,
                            tint = colors.primary,
                            onClick = {
                                showFabSpeedDial = false
                                quickAddInitialType = TransactionType.INCOME
                                showQuickAddTx = true
                            }
                        )
                        SpeedDialPill(
                            label = "Transfer",
                            icon = Icons.Default.SwapHoriz,
                            tint = colors.info,
                            onClick = {
                                showFabSpeedDial = false
                                quickAddInitialType = TransactionType.TRANSFER
                                showQuickAddTx = true
                            }
                        )
                        SpeedDialPill(
                            label = "Shopping Item",
                            icon = Icons.Default.ShoppingCart,
                            tint = colors.warning,
                            onClick = {
                                showFabSpeedDial = false
                                activeTab = MainTab.MORE
                                moreSubScreen = MoreDestination.SHOPPING
                            }
                        )
                    }
                }

                // Floating Matte Pill Bottom Bar + Docked Circular '+' Quick-Add FAB
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(colors.cardSurface)
                            .border(1.dp, colors.cardBorder, CircleShape)
                            .padding(6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MainTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            val tabWeight by animateFloatAsState(
                                targetValue = if (selected) 1.35f else 1f,
                                animationSpec = tween(170),
                                label = "tabWeight"
                            )
                            val pillBg by animateColorAsState(
                                targetValue = if (selected) colors.invertedSurface else Color.Transparent,
                                animationSpec = tween(150),
                                label = "tabBg"
                            )
                            val tintColor by animateColorAsState(
                                targetValue = if (selected) colors.onInvertedSurface else colors.textMuted,
                                animationSpec = tween(150),
                                label = "tabTint"
                            )
                            Row(
                                modifier = Modifier
                                    .weight(tabWeight)
                                    .clip(CircleShape)
                                    .background(pillBg)
                                    .clickable {
                                        if (tab == MainTab.MORE && activeTab == MainTab.MORE) {
                                            moreSubScreen = null
                                        }
                                        activeTab = tab
                                    }
                                    .padding(vertical = 10.dp, horizontal = 8.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = tab.label,
                                    tint = tintColor,
                                    modifier = Modifier.size(20.dp)
                                )
                                AnimatedVisibility(
                                    visible = selected,
                                    enter = fadeIn(tween(140)) + expandHorizontally(tween(170)),
                                    exit = fadeOut(tween(90)) + shrinkHorizontally(tween(140))
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = tab.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.onInvertedSurface,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Docked Circular '+' Quick-Add FAB (Tap = New Tx, Long-press = Speed-Dial)
                    val fabRotation by animateFloatAsState(
                        targetValue = if (showFabSpeedDial) 45f else 0f,
                        animationSpec = tween(160),
                        label = "fabRotation"
                    )
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(colors.invertedSurface)
                            .border(1.dp, colors.cardBorder, CircleShape)
                            .combinedClickable(
                                onClick = {
                                    quickAddInitialType = TransactionType.EXPENSE
                                    showQuickAddTx = true
                                },
                                onLongClick = { showFabSpeedDial = true }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = "Quick Add",
                            tint = colors.onInvertedSurface,
                            modifier = Modifier
                                .size(24.dp)
                                .rotate(fabRotation)
                        )
                    }
                }
            }

            if (activeTab != MainTab.LEDGER && (showQuickAddTx || editingDashboardTx != null)) {
                val knownPayees = remember(state.transactions) {
                    state.transactions.mapNotNull { it.transaction.payee?.trim()?.takeIf { p -> p.isNotEmpty() } }
                        .distinct()
                        .sorted()
                }
                TransactionFormModal(
                    existing = editingDashboardTx,
                    initialType = quickAddInitialType,
                    accounts = state.accounts.filter { !it.isArchived },
                    categories = state.categories,
                    tags = state.tags,
                    knownPayees = knownPayees,
                    dateFormat = state.dateFormat,
                    onDismiss = {
                        showQuickAddTx = false
                        editingDashboardTx = null
                    },
                    onSave = { accountId, toAccountId, categoryId, txType, amount, date, time, payee, note, paymentType, status, warrantyInMonth, tagIds ->
                        val cur = editingDashboardTx
                        if (cur == null) {
                            viewModel.createTransaction(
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
                            viewModel.updateTransaction(
                                cur.transaction.id,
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
                        showQuickAddTx = false
                        editingDashboardTx = null
                    },
                    onDelete = editingDashboardTx?.let { item ->
                        {
                            deletingDashboardTx = item
                            editingDashboardTx = null
                        }
                    }
                )
            }

            deletingDashboardTx?.let { item ->
                ConfirmDeleteDialog(
                    title = "Delete Transaction",
                    message = "Delete this ${item.transaction.txType.displayName.lowercase()} of ${CurrencyManager.formatCurrency(item.transaction.amount, item.transaction.currency, false)}?",
                    onConfirm = {
                        viewModel.deleteTransaction(item.transaction.id)
                        deletingDashboardTx = null
                    },
                    onDismiss = { deletingDashboardTx = null }
                )
            }
        }
    }
}

@Composable
private fun SpeedDialPill(
    label: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit
) {
    val colors = LocalUrpColors.current
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(colors.cardSurface)
            .border(1.dp, colors.cardBorder, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = colors.textPrimary
        )
    }
}
