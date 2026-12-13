package io.github.search4asraful.urpwallet.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.search4asraful.urpwallet.data.model.CreateBillInput
import io.github.search4asraful.urpwallet.data.model.CreateBudgetInput
import io.github.search4asraful.urpwallet.data.model.CreateDebtInput
import io.github.search4asraful.urpwallet.data.model.CreateGoalInput
import io.github.search4asraful.urpwallet.data.model.TransactionFilter
import io.github.search4asraful.urpwallet.data.model.UpdateBillInput
import io.github.search4asraful.urpwallet.data.model.UpdateBudgetInput
import io.github.search4asraful.urpwallet.data.model.UpdateDebtInput
import io.github.search4asraful.urpwallet.data.model.UpdateGoalInput
import io.github.search4asraful.urpwallet.ui.WalletUiState
import io.github.search4asraful.urpwallet.ui.components.UrpSegmentedPill
import io.github.search4asraful.urpwallet.ui.theme.LocalUrpColors

enum class PlanSubTab(val label: String) {
    BUDGETS("Budgets"),
    BILLS("Bills"),
    GOALS("Goals"),
    DEBTS("Debts")
}

@Composable
fun PlanScreen(
    state: WalletUiState,
    selectedSubTab: PlanSubTab,
    onSelectSubTab: (PlanSubTab) -> Unit,
    onDrillDownToLedger: (TransactionFilter) -> Unit,
    // Budgets
    onCreateBudget: (CreateBudgetInput) -> Unit,
    onUpdateBudget: (String, UpdateBudgetInput) -> Unit,
    onDeleteBudget: (String) -> Unit,
    // Bills
    onCreateBill: (CreateBillInput) -> Unit,
    onUpdateBill: (String, UpdateBillInput) -> Unit,
    onDeleteBill: (String) -> Unit,
    onPayBill: (String) -> Unit,
    onSettleOverdue: (String) -> Unit,
    // Goals
    onCreateGoal: (CreateGoalInput) -> Unit,
    onUpdateGoal: (String, UpdateGoalInput) -> Unit,
    onAddGoalContribution: (String, Double) -> Unit,
    onDeleteGoal: (String) -> Unit,
    // Debts
    onCreateDebt: (CreateDebtInput) -> Unit,
    onUpdateDebt: (String, UpdateDebtInput) -> Unit,
    onDeleteDebt: (String) -> Unit,
    onRecordDebtPayment: (String, Double, String?) -> Unit
) {
    val colors = LocalUrpColors.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            UrpSegmentedPill(
                options = listOf(
                    PlanSubTab.BUDGETS to "Budgets",
                    PlanSubTab.BILLS to "Bills",
                    PlanSubTab.GOALS to "Goals",
                    PlanSubTab.DEBTS to "Debts"
                ),
                selected = selectedSubTab,
                onSelect = onSelectSubTab
            )
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            AnimatedContent(
                targetState = selectedSubTab,
                transitionSpec = {
                    val forward = targetState.ordinal >= initialState.ordinal
                    if (forward) {
                        (fadeIn(tween(150)) + slideInHorizontally(tween(160)) { it / 10 })
                            .togetherWith(fadeOut(tween(100)) + slideOutHorizontally(tween(140)) { -it / 12 })
                    } else {
                        (fadeIn(tween(150)) + slideInHorizontally(tween(160)) { -it / 10 })
                            .togetherWith(fadeOut(tween(100)) + slideOutHorizontally(tween(140)) { it / 12 })
                    }
                },
                label = "PlanSubTabTransition"
            ) { currentSubTab ->
                when (currentSubTab) {
                    PlanSubTab.BUDGETS -> BudgetsScreen(
                        state = state,
                        onCreateBudget = onCreateBudget,
                        onUpdateBudget = onUpdateBudget,
                        onDeleteBudget = onDeleteBudget,
                        onDrillDownToLedger = onDrillDownToLedger
                    )
                    PlanSubTab.BILLS -> BillsScreen(
                        state = state,
                        onCreateBill = onCreateBill,
                        onUpdateBill = onUpdateBill,
                        onDeleteBill = onDeleteBill,
                        onPayBill = onPayBill,
                        onSettleOverdue = onSettleOverdue
                    )
                    PlanSubTab.GOALS -> GoalsScreen(
                        state = state,
                        onCreateGoal = onCreateGoal,
                        onUpdateGoal = onUpdateGoal,
                        onAddContribution = onAddGoalContribution,
                        onDeleteGoal = onDeleteGoal
                    )
                    PlanSubTab.DEBTS -> DebtsScreen(
                        state = state,
                        onCreateDebt = onCreateDebt,
                        onUpdateDebt = onUpdateDebt,
                        onDeleteDebt = onDeleteDebt,
                        onRecordPayment = onRecordDebtPayment
                    )
                }
            }
        }
    }
}
