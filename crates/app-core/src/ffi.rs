use std::collections::HashMap;
use chrono::Datelike;

use crate::db::Database;
use crate::error::DbError;
use crate::logic::{currency, date_format, metrics, safe_to_spend};
use crate::models::*;

#[derive(Debug, thiserror::Error, uniffi::Error)]
#[uniffi(flat_error)]
pub enum CoreError {
    #[error("{0}")]
    Message(String),
}

impl From<DbError> for CoreError {
    fn from(err: DbError) -> Self {
        Self::Message(err.user_friendly_message())
    }
}

impl From<serde_json::Error> for CoreError {
    fn from(err: serde_json::Error) -> Self {
        Self::Message(format!("JSON error: {err}"))
    }
}

fn to_json<T: serde::Serialize>(val: &T) -> Result<String, CoreError> {
    serde_json::to_string(val).map_err(CoreError::from)
}

fn from_json<T: serde::de::DeserializeOwned>(s: &str) -> Result<T, CoreError> {
    serde_json::from_str(s).map_err(CoreError::from)
}

#[derive(uniffi::Object)]
pub struct UrpWalletCore {
    db: Database,
}

#[uniffi::export]
impl UrpWalletCore {
    #[uniffi::constructor]
    pub fn open(db_path: String) -> Result<Self, CoreError> {
        let db = Database::open(db_path)?;
        Ok(Self { db })
    }

    #[uniffi::constructor]
    pub fn open_in_memory() -> Result<Self, CoreError> {
        let db = Database::open_in_memory()?;
        Ok(Self { db })
    }

    pub fn db_path(&self) -> String {
        self.db.path().to_string_lossy().to_string()
    }

    // --- Accounts ---
    pub fn create_account_json(&self, input_json: String) -> Result<String, CoreError> {
        let input: CreateAccountInput = from_json(&input_json)?;
        to_json(&self.db.create_account(input)?)
    }

    pub fn get_account_json(&self, id: String) -> Result<String, CoreError> {
        to_json(&self.db.get_account(&id)?)
    }

    pub fn list_accounts_json(&self, include_archived: bool) -> Result<String, CoreError> {
        to_json(&self.db.list_accounts(include_archived)?)
    }

    pub fn update_account_json(&self, id: String, input_json: String) -> Result<String, CoreError> {
        let input: UpdateAccountInput = from_json(&input_json)?;
        to_json(&self.db.update_account(&id, input)?)
    }

    pub fn delete_account(&self, id: String) -> Result<(), CoreError> {
        self.db.delete_account(&id)?;
        Ok(())
    }

    pub fn recalculate_account_balance_json(&self, id: String) -> Result<String, CoreError> {
        to_json(&self.db.recalculate_account_balance(&id)?)
    }

    // --- Categories ---
    pub fn create_category_json(&self, input_json: String) -> Result<String, CoreError> {
        let input: CreateCategoryInput = from_json(&input_json)?;
        to_json(&self.db.create_category(input)?)
    }

    pub fn get_category_json(&self, id: String) -> Result<String, CoreError> {
        to_json(&self.db.get_category(&id)?)
    }

    pub fn list_categories_json(&self, cat_type: Option<String>) -> Result<String, CoreError> {
        let parsed = match cat_type.as_deref() {
            Some("expense") => Some(CategoryType::Expense),
            Some("income") => Some(CategoryType::Income),
            Some(other) => return Err(CoreError::Message(format!("Unknown category type: {other}"))),
            None => None,
        };
        to_json(&self.db.list_categories(parsed)?)
    }

    pub fn list_categories_with_counts_json(&self) -> Result<String, CoreError> {
        to_json(&self.db.list_categories_with_counts()?)
    }

    pub fn update_category_json(&self, id: String, input_json: String) -> Result<String, CoreError> {
        let input: UpdateCategoryInput = from_json(&input_json)?;
        to_json(&self.db.update_category(&id, input)?)
    }

    pub fn delete_category(&self, id: String) -> Result<(), CoreError> {
        self.db.delete_category(&id)?;
        Ok(())
    }

    // --- Tags ---
    pub fn create_tag_json(&self, input_json: String) -> Result<String, CoreError> {
        let input: CreateTagInput = from_json(&input_json)?;
        to_json(&self.db.create_tag(input)?)
    }

    pub fn list_tags_json(&self, include_archived: bool) -> Result<String, CoreError> {
        to_json(&self.db.list_tags(include_archived)?)
    }

    pub fn update_tag_json(&self, id: String, input_json: String) -> Result<String, CoreError> {
        let input: UpdateTagInput = from_json(&input_json)?;
        to_json(&self.db.update_tag(&id, input)?)
    }

    pub fn delete_tag(&self, id: String) -> Result<(), CoreError> {
        self.db.delete_tag(&id)?;
        Ok(())
    }

    // --- Transactions ---
    pub fn create_transaction_json(&self, input_json: String) -> Result<String, CoreError> {
        let input: CreateTransactionInput = from_json(&input_json)?;
        to_json(&self.db.create_transaction(input)?)
    }

    pub fn get_transaction_json(&self, id: String) -> Result<String, CoreError> {
        to_json(&self.db.get_transaction(&id)?)
    }

    pub fn list_transactions_json(&self, filter_json: String) -> Result<String, CoreError> {
        let filter: TransactionFilter = from_json(&filter_json)?;
        to_json(&self.db.list_transactions(&filter)?)
    }

    pub fn update_transaction_json(&self, id: String, input_json: String) -> Result<String, CoreError> {
        let input: UpdateTransactionInput = from_json(&input_json)?;
        to_json(&self.db.update_transaction(&id, input)?)
    }

    pub fn delete_transaction(&self, id: String) -> Result<(), CoreError> {
        self.db.delete_transaction(&id)?;
        Ok(())
    }

    pub fn delete_transactions_bulk(&self, ids: Vec<String>) -> Result<u64, CoreError> {
        Ok(self.db.delete_transactions_bulk(&ids)? as u64)
    }

    pub fn list_payees_json(&self) -> Result<String, CoreError> {
        to_json(&self.db.list_payees()?)
    }

    // --- Budgets ---
    pub fn create_budget_json(&self, input_json: String) -> Result<String, CoreError> {
        let input: CreateBudgetInput = from_json(&input_json)?;
        to_json(&self.db.create_budget(input)?)
    }

    pub fn get_budget_json(&self, id: String) -> Result<String, CoreError> {
        to_json(&self.db.get_budget(&id)?)
    }

    pub fn list_budgets_json(&self) -> Result<String, CoreError> {
        to_json(&self.db.list_budgets()?)
    }

    pub fn list_budgets_with_progress_json(
        &self,
        base_currency: Option<String>,
    ) -> Result<String, CoreError> {
        to_json(&self.db.list_budgets_with_progress(base_currency.as_deref())?)
    }

    pub fn update_budget_json(&self, id: String, input_json: String) -> Result<String, CoreError> {
        let input: UpdateBudgetInput = from_json(&input_json)?;
        to_json(&self.db.update_budget(&id, input)?)
    }

    pub fn delete_budget(&self, id: String) -> Result<(), CoreError> {
        self.db.delete_budget(&id)?;
        Ok(())
    }

    // --- Bills & Subscriptions ---
    pub fn create_bill_json(&self, input_json: String) -> Result<String, CoreError> {
        let input: CreateBillInput = from_json(&input_json)?;
        to_json(&self.db.create_bill(input)?)
    }

    pub fn get_bill_json(&self, id: String) -> Result<String, CoreError> {
        to_json(&self.db.get_bill(&id)?)
    }

    pub fn list_bills_json(&self, active_only: bool) -> Result<String, CoreError> {
        to_json(&self.db.list_bills(active_only)?)
    }

    pub fn update_bill_json(&self, id: String, input_json: String) -> Result<String, CoreError> {
        let input: UpdateBillInput = from_json(&input_json)?;
        to_json(&self.db.update_bill(&id, input)?)
    }

    pub fn delete_bill(&self, id: String) -> Result<(), CoreError> {
        self.db.delete_bill(&id)?;
        Ok(())
    }

    pub fn execute_bill_payment_json(&self, id: String) -> Result<String, CoreError> {
        to_json(&self.db.execute_bill_payment(&id)?)
    }

    pub fn settle_overdue_bill(&self, id: String) -> Result<u64, CoreError> {
        Ok(self.db.settle_overdue_bill(&id)? as u64)
    }

    pub fn process_due_auto_bills_json(&self) -> Result<String, CoreError> {
        to_json(&self.db.process_due_auto_bills()?)
    }

    // --- Debts & Loans ---
    pub fn create_debt_json(&self, input_json: String) -> Result<String, CoreError> {
        let input: CreateDebtInput = from_json(&input_json)?;
        to_json(&self.db.create_debt(input)?)
    }

    pub fn get_debt_json(&self, id: String) -> Result<String, CoreError> {
        to_json(&self.db.get_debt(&id)?)
    }

    pub fn list_debts_json(&self, active_only: bool) -> Result<String, CoreError> {
        to_json(&self.db.list_debts(active_only)?)
    }

    pub fn update_debt_json(&self, id: String, input_json: String) -> Result<String, CoreError> {
        let input: UpdateDebtInput = from_json(&input_json)?;
        to_json(&self.db.update_debt(&id, input)?)
    }

    pub fn delete_debt(&self, id: String) -> Result<(), CoreError> {
        self.db.delete_debt(&id)?;
        Ok(())
    }

    pub fn record_debt_payment_json(
        &self,
        id: String,
        amount: f64,
        account_id: Option<String>,
    ) -> Result<String, CoreError> {
        to_json(&self.db.record_debt_payment(&id, amount, account_id.as_deref())?)
    }

    // --- Goals ---
    pub fn create_goal_json(&self, input_json: String) -> Result<String, CoreError> {
        let input: CreateGoalInput = from_json(&input_json)?;
        to_json(&self.db.create_goal(input)?)
    }

    pub fn list_goals_json(&self, status: Option<String>) -> Result<String, CoreError> {
        let parsed = match status.as_deref() {
            Some("active") => Some(GoalStatus::Active),
            Some("completed") => Some(GoalStatus::Completed),
            Some("paused") => Some(GoalStatus::Paused),
            Some(other) => return Err(CoreError::Message(format!("Unknown goal status: {other}"))),
            None => None,
        };
        to_json(&self.db.list_goals(parsed)?)
    }

    pub fn update_goal_json(&self, id: String, input_json: String) -> Result<String, CoreError> {
        let input: UpdateGoalInput = from_json(&input_json)?;
        to_json(&self.db.update_goal(&id, input)?)
    }

    pub fn add_goal_contribution_json(&self, id: String, amount: f64) -> Result<String, CoreError> {
        to_json(&self.db.add_goal_contribution(&id, amount)?)
    }

    pub fn delete_goal(&self, id: String) -> Result<(), CoreError> {
        self.db.delete_goal(&id)?;
        Ok(())
    }

    // --- Shopping List ---
    pub fn create_shopping_item_json(&self, input_json: String) -> Result<String, CoreError> {
        let input: CreateShoppingInput = from_json(&input_json)?;
        to_json(&self.db.create_shopping_item(input)?)
    }

    pub fn list_shopping_items_json(&self) -> Result<String, CoreError> {
        to_json(&self.db.list_shopping_items()?)
    }

    pub fn update_shopping_item_json(
        &self,
        id: String,
        input_json: String,
    ) -> Result<String, CoreError> {
        let input: UpdateShoppingInput = from_json(&input_json)?;
        to_json(&self.db.update_shopping_item(&id, input)?)
    }

    pub fn toggle_shopping_item_json(&self, id: String) -> Result<String, CoreError> {
        to_json(&self.db.toggle_shopping_item(&id)?)
    }

    pub fn clear_checked_shopping_items(&self) -> Result<u64, CoreError> {
        Ok(self.db.clear_checked_shopping_items()? as u64)
    }

    pub fn delete_shopping_item(&self, id: String) -> Result<(), CoreError> {
        self.db.delete_shopping_item(&id)?;
        Ok(())
    }

    // --- Settings & Master PIN ---
    pub fn get_setting(&self, key: String) -> Result<Option<String>, CoreError> {
        Ok(self.db.get_setting(&key)?)
    }

    pub fn set_setting(&self, key: String, value: String) -> Result<(), CoreError> {
        self.db.set_setting(&key, &value)?;
        Ok(())
    }

    pub fn get_all_settings_json(&self) -> Result<String, CoreError> {
        let map: HashMap<String, String> = self.db.get_all_settings()?.into_iter().collect();
        to_json(&map)
    }

    pub fn is_pin_enabled(&self) -> Result<bool, CoreError> {
        Ok(self.db.is_pin_enabled()?)
    }

    pub fn set_master_pin(&self, pin: String) -> Result<(), CoreError> {
        self.db.set_master_pin(&pin)?;
        Ok(())
    }

    pub fn verify_master_pin(&self, pin: String) -> Result<bool, CoreError> {
        Ok(self.db.verify_master_pin(&pin)?)
    }

    pub fn disable_master_pin(&self, current_pin: String) -> Result<(), CoreError> {
        self.db.disable_master_pin(&current_pin)?;
        Ok(())
    }

    // --- Backup, Export, Seed ---
    pub fn export_full_backup_json(&self) -> Result<String, CoreError> {
        to_json(&self.db.export_full_backup()?)
    }

    pub fn import_full_backup_json(&self, backup_json: String) -> Result<(), CoreError> {
        let backup: FullBackupData = from_json(&backup_json)?;
        self.db.import_full_backup(&backup)?;
        Ok(())
    }

    pub fn export_transactions_csv(&self) -> Result<String, CoreError> {
        Ok(self.db.export_transactions_csv()?)
    }

    pub fn seed_initial_data(&self) -> Result<(), CoreError> {
        self.db.seed()?;
        Ok(())
    }

    pub fn seed_demo_data(&self) -> Result<(), CoreError> {
        self.db.seed_demo()?;
        Ok(())
    }

    pub fn reset_and_seed_demo(&self) -> Result<(), CoreError> {
        self.db.reset_and_seed_demo()?;
        Ok(())
    }

    // --- Analytics & Metrics ---
    pub fn get_dashboard_metrics_json(&self, base_currency: String) -> Result<String, CoreError> {
        let accounts = self.db.list_accounts(true)?;
        let budgets = self.db.list_budgets_with_progress(Some(&base_currency))?;
        let all_txs = self.db.list_transactions(&TransactionFilter {
            limit: Some(5000),
            ..Default::default()
        })?;
        let today = chrono::Local::now().date_naive();
        let month_prefix = format!("{:04}-{:02}", today.year(), today.month());

        let payload = serde_json::json!({
            "net_worth": metrics::calculate_net_worth_breakdown(&accounts, &base_currency),
            "cash_flow": metrics::calculate_cash_flow(&all_txs, &month_prefix, &base_currency),
            "safe_to_spend": safe_to_spend::calculate_safe_to_spend_in_currency(&budgets, today, &base_currency),
            "monthly_trends": metrics::calculate_monthly_trends(&all_txs, today.year(), today.month(), 6, &base_currency),
            "weekly_flow": metrics::calculate_weekly_flow(&all_txs, today.year(), today.month(), &base_currency),
            "category_breakdown": metrics::calculate_category_breakdown(&all_txs, &month_prefix, &base_currency),
        });
        to_json(&payload)
    }

    pub fn get_reports_metrics_json(
        &self,
        year: i32,
        month: u32,
        account_id: Option<String>,
        base_currency: String,
    ) -> Result<String, CoreError> {
        let filter = TransactionFilter {
            account_id: account_id.clone().filter(|s| !s.is_empty()),
            limit: Some(10000),
            ..Default::default()
        };
        let txs = self.db.list_transactions(&filter)?;
        let month_prefix = format!("{:04}-{:02}", year, month);
        let payload = serde_json::json!({
            "year": year,
            "month": month,
            "account_id": account_id,
            "cash_flow": metrics::calculate_cash_flow(&txs, &month_prefix, &base_currency),
            "category_breakdown": metrics::calculate_category_breakdown(&txs, &month_prefix, &base_currency),
            "weekly_flow": metrics::calculate_weekly_flow(&txs, year, month, &base_currency),
            "monthly_trends": metrics::calculate_monthly_trends(&txs, year, month, 6, &base_currency),
        });
        to_json(&payload)
    }
}

#[uniffi::export]
pub fn core_version() -> String {
    env!("CARGO_PKG_VERSION").to_string()
}

#[uniffi::export]
pub fn format_currency(amount: f64, curr: String, privacy_mode: bool) -> String {
    currency::format_currency(amount, &curr, privacy_mode)
}

#[uniffi::export]
pub fn convert_currency(amount: f64, from_curr: String, to_curr: String) -> f64 {
    currency::convert_currency(amount, &from_curr, &to_curr)
}

#[uniffi::export]
pub fn get_currency_symbol(curr: String) -> String {
    currency::get_currency_symbol(&curr).to_string()
}

#[uniffi::export]
pub fn set_exchange_rates_json(update_time_unix: u64, rates_json: String) -> Result<(), CoreError> {
    let rates: HashMap<String, f64> = from_json(&rates_json)?;
    currency::set_exchange_rates(update_time_unix, rates).map_err(CoreError::Message)
}

#[uniffi::export]
pub fn format_date_display(date_str: String, fmt: String) -> String {
    date_format::format_date(&date_str, &fmt)
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn test_ffi_external_transfer_and_debt_link_json_contract() {
        let core = UrpWalletCore::open_in_memory().expect("open in-memory core");
        core.seed_initial_data().expect("seed initial data");

        let acc_json = core
            .create_account_json(
                serde_json::json!({
                    "id": "acc_ffi_1",
                    "name": "Main Bank",
                    "account_type": "bank",
                    "currency": "USD",
                    "balance": 1000.0
                })
                .to_string(),
            )
            .expect("create account");
        let acc: Account = serde_json::from_str(&acc_json).expect("parse account");
        assert_eq!(acc.balance, 1000.0);

        // External transfer (no destination account)
        let trf_json = core
            .create_transaction_json(
                serde_json::json!({
                    "account_id": "acc_ffi_1",
                    "to_account_id": null,
                    "tx_type": "transfer",
                    "amount": 150.0,
                    "date": "2026-12-13",
                    "note": "External wire"
                })
                .to_string(),
            )
            .expect("create external transfer");
        let trf: TransactionWithDetails = serde_json::from_str(&trf_json).expect("parse transfer");
        assert!(trf.transaction.to_account_id.is_none());
        assert_eq!(trf.transaction.tx_type, TransactionType::Transfer);

        // Account balance should drop by 150.0
        let updated_acc: Account =
            serde_json::from_str(&core.get_account_json("acc_ffi_1".into()).unwrap()).unwrap();
        assert_eq!(updated_acc.balance, 850.0);

        // Linked debt creation + repayment
        let debt_json = core
            .create_debt_json(
                serde_json::json!({
                    "id": "debt_ffi_1",
                    "debt_type": "loan_owed_to_me",
                    "person_name": "Alex",
                    "amount": 200.0,
                    "currency": "USD",
                    "account_id": "acc_ffi_1"
                })
                .to_string(),
            )
            .expect("create debt");
        let debt: Debt = serde_json::from_str(&debt_json).expect("parse debt");
        assert_eq!(debt.status, DebtStatus::Active);

        let repaid_json = core
            .record_debt_payment_json("debt_ffi_1".into(), 200.0, Some("acc_ffi_1".into()))
            .expect("record repayment");
        let repaid: Debt = serde_json::from_str(&repaid_json).expect("parse repaid debt");
        assert_eq!(repaid.status, DebtStatus::Settled);

        // Verify both principal and repayment transactions are linked to debt_ffi_1
        let txs_json = core.list_transactions_json("{}".into()).expect("list txs");
        let txs: Vec<TransactionWithDetails> = serde_json::from_str(&txs_json).expect("parse txs");
        let linked_roles: Vec<&str> = txs
            .iter()
            .filter(|t| t.transaction.debt_id.as_deref() == Some("debt_ffi_1"))
            .filter_map(|t| t.transaction.debt_role.as_deref())
            .collect();
        assert!(linked_roles.contains(&"principal"));
        assert!(linked_roles.contains(&"repayment"));

        // Verify dashboard metrics JSON includes expected keys
        let metrics_json = core.get_dashboard_metrics_json("USD".into()).expect("metrics");
        let metrics_val: serde_json::Value = serde_json::from_str(&metrics_json).unwrap();
        assert!(metrics_val.get("net_worth").is_some());
        assert!(metrics_val.get("cash_flow").is_some());
        assert!(metrics_val.get("safe_to_spend").is_some());

        // Verify exported utility functions
        assert_eq!(format_date_display("2026-12-13".into(), "DD/MM/YYYY".into()), "13/12/2026");
        assert_eq!(get_currency_symbol("BDT".into()), "৳");
        assert!(!core_version().is_empty());
    }
}
