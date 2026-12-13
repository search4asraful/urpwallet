package io.github.search4asraful.urpwallet.data.db

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneOffset

class WalletDbHelper(
    context: Context,
    dbName: String = DEFAULT_DB_NAME
) : SQLiteOpenHelper(context, dbName, null, DATABASE_VERSION) {

    companion object {
        const val DEFAULT_DB_NAME = "wallet.db"
        const val DATABASE_VERSION = 9

        private val MIGRATION_1_STATEMENTS = listOf(
            """
            CREATE TABLE IF NOT EXISTS accounts (
                id TEXT PRIMARY KEY,
                name TEXT NOT NULL,
                type TEXT NOT NULL,
                currency TEXT NOT NULL DEFAULT 'BDT',
                balance REAL NOT NULL DEFAULT 0.0,
                color TEXT NOT NULL DEFAULT '#10B981',
                icon TEXT NOT NULL DEFAULT 'Wallet',
                is_archived INTEGER NOT NULL DEFAULT 0,
                created_at TEXT NOT NULL,
                updated_at TEXT NOT NULL
            )
            """.trimIndent(),
            """
            CREATE TABLE IF NOT EXISTS categories (
                id TEXT PRIMARY KEY,
                name TEXT NOT NULL,
                type TEXT NOT NULL,
                icon TEXT NOT NULL DEFAULT 'CircleDollarSign',
                color TEXT NOT NULL DEFAULT '#64748B',
                parent_id TEXT,
                created_at TEXT NOT NULL,
                FOREIGN KEY (parent_id) REFERENCES categories(id) ON DELETE SET NULL
            )
            """.trimIndent(),
            """
            CREATE TABLE IF NOT EXISTS transactions (
                id TEXT PRIMARY KEY,
                account_id TEXT NOT NULL,
                to_account_id TEXT,
                category_id TEXT,
                type TEXT NOT NULL,
                amount REAL NOT NULL,
                currency TEXT NOT NULL DEFAULT 'BDT',
                date TEXT NOT NULL,
                time TEXT,
                payee TEXT,
                note TEXT,
                status TEXT NOT NULL DEFAULT 'cleared',
                payment_type TEXT NOT NULL DEFAULT 'cash',
                created_at TEXT NOT NULL,
                FOREIGN KEY (account_id) REFERENCES accounts(id) ON DELETE CASCADE,
                FOREIGN KEY (to_account_id) REFERENCES accounts(id) ON DELETE SET NULL,
                FOREIGN KEY (category_id) REFERENCES categories(id) ON DELETE RESTRICT
            )
            """.trimIndent(),
            """
            CREATE TABLE IF NOT EXISTS budgets (
                id TEXT PRIMARY KEY,
                name TEXT NOT NULL,
                amount REAL NOT NULL,
                currency TEXT,
                period TEXT NOT NULL DEFAULT 'monthly',
                category_id TEXT,
                category_ids TEXT,
                start_date TEXT NOT NULL,
                end_date TEXT NOT NULL,
                created_at TEXT NOT NULL,
                FOREIGN KEY (category_id) REFERENCES categories(id) ON DELETE CASCADE
            )
            """.trimIndent(),
            """
            CREATE TABLE IF NOT EXISTS bills_subscriptions (
                id TEXT PRIMARY KEY,
                name TEXT NOT NULL,
                amount REAL NOT NULL,
                currency TEXT,
                type TEXT NOT NULL DEFAULT 'expense',
                account_id TEXT NOT NULL,
                category_id TEXT,
                payee TEXT,
                frequency TEXT NOT NULL DEFAULT 'monthly',
                next_date TEXT NOT NULL,
                next_time TEXT,
                auto_record INTEGER NOT NULL DEFAULT 0,
                is_active INTEGER NOT NULL DEFAULT 1,
                tag_ids TEXT NOT NULL DEFAULT '[]',
                created_at TEXT NOT NULL,
                FOREIGN KEY (account_id) REFERENCES accounts(id) ON DELETE CASCADE,
                FOREIGN KEY (category_id) REFERENCES categories(id) ON DELETE SET NULL
            )
            """.trimIndent(),
            """
            CREATE TABLE IF NOT EXISTS debts (
                id TEXT PRIMARY KEY,
                type TEXT NOT NULL,
                person_name TEXT NOT NULL,
                amount REAL NOT NULL,
                currency TEXT,
                account_id TEXT,
                settled_amount REAL NOT NULL DEFAULT 0.0,
                due_date TEXT,
                notes TEXT,
                status TEXT NOT NULL DEFAULT 'active',
                created_at TEXT NOT NULL
            )
            """.trimIndent(),
            """
            CREATE TABLE IF NOT EXISTS settings (
                key TEXT PRIMARY KEY,
                value TEXT NOT NULL
            )
            """.trimIndent(),
            "CREATE INDEX IF NOT EXISTS idx_transactions_date ON transactions(date DESC, time DESC, created_at DESC)",
            "CREATE INDEX IF NOT EXISTS idx_transactions_account ON transactions(account_id)",
            "CREATE INDEX IF NOT EXISTS idx_transactions_to_account ON transactions(to_account_id)",
            "CREATE INDEX IF NOT EXISTS idx_transactions_category ON transactions(category_id)",
            "CREATE INDEX IF NOT EXISTS idx_budgets_category ON budgets(category_id)",
            "CREATE INDEX IF NOT EXISTS idx_bills_next_date ON bills_subscriptions(next_date)",
            "CREATE INDEX IF NOT EXISTS idx_debts_status ON debts(status)"
        )
    }

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
        db.enableWriteAheadLogging()
    }

    override fun onCreate(db: SQLiteDatabase) {
        runMigrations(db)
        seedInitialData(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        runMigrations(db)
    }

    override fun onOpen(db: SQLiteDatabase) {
        super.onOpen(db)
        // Ensure compatibility when opening a desktop wallet.db directly
        if (!db.isReadOnly) {
            runMigrations(db)
        }
    }

    fun runMigrations(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS schema_migrations (
                version INTEGER PRIMARY KEY,
                name TEXT NOT NULL,
                applied_at TEXT NOT NULL
            )
            """.trimIndent()
        )

        val applied = mutableSetOf<Int>()
        db.rawQuery("SELECT version FROM schema_migrations ORDER BY version ASC", null).use { cursor ->
            while (cursor.moveToNext()) {
                applied.add(cursor.getInt(0))
            }
        }

        val now = Instant.now().toString()

        if (!applied.contains(1)) {
            db.beginTransaction()
            try {
                MIGRATION_1_STATEMENTS.forEach { db.execSQL(it) }
                db.execSQL(
                    "INSERT INTO schema_migrations (version, name, applied_at) VALUES (?, ?, ?)",
                    arrayOf(1, "initial_single_user_schema", now)
                )
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }

        if (!applied.contains(2)) {
            db.beginTransaction()
            try {
                db.execSQL("DROP TABLE IF EXISTS sessions")
                db.execSQL("DROP TABLE IF EXISTS users")

                val hasLegacyPlanned = db.rawQuery(
                    "SELECT COUNT(*) FROM sqlite_master WHERE type='table' AND name='planned_payments'",
                    null
                ).use { c -> c.moveToFirst() && c.getInt(0) > 0 }

                if (hasLegacyPlanned) {
                    db.execSQL(
                        """
                        INSERT OR IGNORE INTO bills_subscriptions (
                            id, name, amount, type, account_id, category_id, payee, frequency, next_date, auto_record, is_active, created_at
                        )
                        SELECT id, name, amount, type, account_id, category_id, payee, frequency, next_date, auto_record, is_active, created_at
                        FROM planned_payments
                        """.trimIndent()
                    )
                    db.execSQL("DROP TABLE planned_payments")
                }

                db.execSQL(
                    "INSERT INTO schema_migrations (version, name, applied_at) VALUES (?, ?, ?)",
                    arrayOf(2, "drop_legacy_multiuser_and_migrate_bills", now)
                )
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }

        if (!applied.contains(3)) {
            db.beginTransaction()
            try {
                var hasCategoryIds = false
                db.rawQuery("PRAGMA table_info(budgets)", null).use { c ->
                    val nameIdx = c.getColumnIndex("name")
                    while (c.moveToNext()) {
                        if (nameIdx >= 0 && c.getString(nameIdx) == "category_ids") {
                            hasCategoryIds = true
                            break
                        }
                    }
                }
                if (!hasCategoryIds) {
                    db.execSQL("ALTER TABLE budgets ADD COLUMN category_ids TEXT")
                }

                db.execSQL(
                    "INSERT INTO schema_migrations (version, name, applied_at) VALUES (?, ?, ?)",
                    arrayOf(3, "add_budget_category_ids", now)
                )
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }

        if (!applied.contains(4)) {
            db.beginTransaction()
            try {
                var hasNextTime = false
                db.rawQuery("PRAGMA table_info(bills_subscriptions)", null).use { c ->
                    val nameIdx = c.getColumnIndex("name")
                    while (c.moveToNext()) {
                        if (nameIdx >= 0 && c.getString(nameIdx) == "next_time") {
                            hasNextTime = true
                            break
                        }
                    }
                }
                if (!hasNextTime) {
                    db.execSQL("ALTER TABLE bills_subscriptions ADD COLUMN next_time TEXT")
                }

                db.execSQL(
                    "INSERT INTO schema_migrations (version, name, applied_at) VALUES (?, ?, ?)",
                    arrayOf(4, "add_bill_next_time", now)
                )
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }

        if (!applied.contains(5)) {
            db.beginTransaction()
            try {
                fun hasColumn(table: String, col: String): Boolean {
                    db.rawQuery("PRAGMA table_info($table)", null).use { c ->
                        val nameIdx = c.getColumnIndex("name")
                        while (c.moveToNext()) {
                            if (nameIdx >= 0 && c.getString(nameIdx) == col) return true
                        }
                    }
                    return false
                }
                if (!hasColumn("budgets", "currency")) {
                    db.execSQL("ALTER TABLE budgets ADD COLUMN currency TEXT")
                }
                if (!hasColumn("bills_subscriptions", "currency")) {
                    db.execSQL("ALTER TABLE bills_subscriptions ADD COLUMN currency TEXT")
                }
                if (!hasColumn("debts", "currency")) {
                    db.execSQL("ALTER TABLE debts ADD COLUMN currency TEXT")
                }
                if (!hasColumn("debts", "account_id")) {
                    db.execSQL("ALTER TABLE debts ADD COLUMN account_id TEXT")
                }

                db.execSQL(
                    "INSERT INTO schema_migrations (version, name, applied_at) VALUES (?, ?, ?)",
                    arrayOf(5, "add_currency_and_debt_account", now)
                )
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }

        if (!applied.contains(6)) {
            db.beginTransaction()
            try {
                fun hasColumn(table: String, col: String): Boolean {
                    db.rawQuery("PRAGMA table_info($table)", null).use { c ->
                        val nameIdx = c.getColumnIndex("name")
                        while (c.moveToNext()) {
                            if (nameIdx >= 0 && c.getString(nameIdx) == col) return true
                        }
                    }
                    return false
                }

                if (!hasColumn("transactions", "warranty_in_month")) {
                    db.execSQL("ALTER TABLE transactions ADD COLUMN warranty_in_month INTEGER NOT NULL DEFAULT 0")
                }
                if (!hasColumn("transactions", "tag_ids")) {
                    db.execSQL("ALTER TABLE transactions ADD COLUMN tag_ids TEXT NOT NULL DEFAULT '[]'")
                }

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS tags (
                        id TEXT PRIMARY KEY,
                        name TEXT NOT NULL,
                        color TEXT NOT NULL DEFAULT '#10B981',
                        note TEXT,
                        status TEXT NOT NULL DEFAULT 'active',
                        created_at TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS goals (
                        id TEXT PRIMARY KEY,
                        name TEXT NOT NULL,
                        target_amount REAL NOT NULL,
                        current_amount REAL NOT NULL DEFAULT 0.0,
                        currency TEXT,
                        deadline TEXT,
                        color TEXT NOT NULL DEFAULT '#10B981',
                        icon TEXT NOT NULL DEFAULT 'Flag',
                        note TEXT,
                        status TEXT NOT NULL DEFAULT 'active',
                        created_at TEXT NOT NULL,
                        updated_at TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS shopping_items (
                        id TEXT PRIMARY KEY,
                        title TEXT NOT NULL,
                        quantity TEXT,
                        estimated_price REAL,
                        currency TEXT,
                        category TEXT,
                        note TEXT,
                        is_checked INTEGER NOT NULL DEFAULT 0,
                        priority TEXT NOT NULL DEFAULT 'normal',
                        created_at TEXT NOT NULL,
                        updated_at TEXT NOT NULL
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    "INSERT INTO schema_migrations (version, name, applied_at) VALUES (?, ?, ?)",
                    arrayOf(6, "add_tags_tx_warranty_goals_shopping", now)
                )
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }

        if (!applied.contains(7)) {
            db.beginTransaction()
            try {
                fun hasColumn(table: String, col: String): Boolean {
                    db.rawQuery("PRAGMA table_info($table)", null).use { c ->
                        val nameIdx = c.getColumnIndex("name")
                        while (c.moveToNext()) {
                            if (nameIdx >= 0 && c.getString(nameIdx) == col) return true
                        }
                    }
                    return false
                }
                if (!hasColumn("bills_subscriptions", "tag_ids")) {
                    db.execSQL("ALTER TABLE bills_subscriptions ADD COLUMN tag_ids TEXT NOT NULL DEFAULT '[]'")
                }
                db.execSQL(
                    "INSERT INTO schema_migrations (version, name, applied_at) VALUES (?, ?, ?)",
                    arrayOf(7, "add_bill_tag_ids", now)
                )
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }

        if (!applied.contains(8)) {
            db.beginTransaction()
            try {
                var hasInitialBalance = false
                db.rawQuery("PRAGMA table_info(accounts)", null).use { c ->
                    val nameIdx = c.getColumnIndex("name")
                    while (c.moveToNext()) {
                        if (nameIdx >= 0 && c.getString(nameIdx) == "initial_balance") {
                            hasInitialBalance = true
                            break
                        }
                    }
                }
                if (!hasInitialBalance) {
                    db.execSQL("ALTER TABLE accounts ADD COLUMN initial_balance REAL NOT NULL DEFAULT 0.0")
                }
                db.execSQL(
                    "INSERT INTO schema_migrations (version, name, applied_at) VALUES (?, ?, ?)",
                    arrayOf(8, "add_account_initial_balance", now)
                )
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }

        if (!applied.contains(9)) {
            db.beginTransaction()
            try {
                fun hasColumn(table: String, col: String): Boolean {
                    db.rawQuery("PRAGMA table_info($table)", null).use { c ->
                        val nameIdx = c.getColumnIndex("name")
                        while (c.moveToNext()) {
                            if (nameIdx >= 0 && c.getString(nameIdx) == col) return true
                        }
                    }
                    return false
                }
                if (!hasColumn("transactions", "debt_id")) {
                    db.execSQL("ALTER TABLE transactions ADD COLUMN debt_id TEXT")
                }
                if (!hasColumn("transactions", "debt_role")) {
                    db.execSQL("ALTER TABLE transactions ADD COLUMN debt_role TEXT")
                }
                db.execSQL("CREATE INDEX IF NOT EXISTS idx_transactions_debt ON transactions(debt_id)")
                db.execSQL(
                    "INSERT INTO schema_migrations (version, name, applied_at) VALUES (?, ?, ?)",
                    arrayOf(9, "add_transaction_debt_link", now)
                )
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }
    }

    fun seedInitialData(db: SQLiteDatabase) {
        val now = Instant.now().toString()
        db.beginTransaction()
        try {
            val defaultSettings = listOf(
                "base_currency" to "BDT",
                "theme" to "dark",
                "privacy_mode" to "false",
                "date_format" to "YYYY-MM-DD",
                "pin_enabled" to "false"
            )
            defaultSettings.forEach { (k, v) ->
                db.execSQL("INSERT OR IGNORE INTO settings (key, value) VALUES (?, ?)", arrayOf(k, v))
            }

            val categories = listOf(
                listOf("cat_groceries", "Groceries", "expense", "ShoppingBag", "#10B981"),
                listOf("cat_food_drinks", "Food & Drinks", "expense", "Utensils", "#F59E0B"),
                listOf("cat_shopping", "Shopping", "expense", "Shirt", "#8B5CF6"),
                listOf("cat_housing", "Housing & Rent", "expense", "Home", "#3B82F6"),
                listOf("cat_transport", "Transportation", "expense", "Car", "#06B6D4"),
                listOf("cat_vehicle", "Vehicle & Fuel", "expense", "Fuel", "#EC4899"),
                listOf("cat_entertainment", "Entertainment", "expense", "Film", "#F43F5E"),
                listOf("cat_communication", "Internet & Phone", "expense", "Wifi", "#6366F1"),
                listOf("cat_fitness", "Health & Fitness", "expense", "Activity", "#14B8A6"),
                listOf("cat_financial", "Financial Expenses", "expense", "Landmark", "#64748B"),
                listOf("cat_salary", "Salary", "income", "Briefcase", "#10B981"),
                listOf("cat_freelance", "Freelance & Side Gig", "income", "Laptop", "#3B82F6"),
                listOf("cat_investments", "Investments & Dividends", "income", "TrendingUp", "#8B5CF6"),
                listOf("cat_gifts", "Gifts & Bonuses", "income", "Gift", "#EC4899")
            )
            categories.forEach { (id, name, catType, icon, color) ->
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO categories (id, name, type, icon, color, parent_id, created_at)
                    VALUES (?, ?, ?, ?, ?, NULL, ?)
                    """.trimIndent(),
                    arrayOf(id, name, catType, icon, color, now)
                )
            }

            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun seedDemoData(db: SQLiteDatabase) {
        val now = Instant.now().toString()
        val yearMonth = YearMonth.now(ZoneOffset.UTC).toString()
        val baseCurr = db.rawQuery("SELECT value FROM settings WHERE key = 'base_currency'", null).use { c ->
            if (c.moveToFirst()) c.getString(0) else "BDT"
        }

        db.beginTransaction()
        try {
            val accounts = listOf(
                arrayOf<Any>("acc_checking", "Main Checking (Chase)", "bank", baseCurr, 5240.50, "#3B82F6", "CreditCard", now),
                arrayOf<Any>("acc_cash", "Cash Wallet", "cash", baseCurr, 260.00, "#10B981", "Wallet", now),
                arrayOf<Any>("acc_savings", "Emergency Fund", "savings", baseCurr, 14500.00, "#06B6D4", "PiggyBank", now),
                arrayOf<Any>("acc_credit", "Amex Gold Card", "credit_card", baseCurr, -385.40, "#F59E0B", "CreditCard", now)
            )
            accounts.forEach { args ->
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO accounts (id, name, type, currency, balance, color, icon, is_archived, created_at, updated_at)
                    VALUES (?, ?, ?, ?, ?, ?, ?, 0, ?, ?)
                    """.trimIndent(),
                    args + args.last()
                )
            }

            val startOfMonth = "$yearMonth-01"
            val endOfMonth = "$yearMonth-31"
            val budgets = listOf(
                arrayOf<Any>("b_food", "Food & Dining Out", 450.0, "monthly", "cat_food_drinks", "[\"cat_food_drinks\"]", startOfMonth, endOfMonth, now),
                arrayOf<Any>("b_groceries", "Monthly Groceries", 500.0, "monthly", "cat_groceries", "[\"cat_groceries\"]", startOfMonth, endOfMonth, now),
                arrayOf<Any>("b_shopping", "Discretionary Shopping", 250.0, "monthly", "cat_shopping", "[\"cat_shopping\"]", startOfMonth, endOfMonth, now),
                arrayOf<Any>("b_transport", "Commute & Fuel", 180.0, "monthly", "cat_transport", "[\"cat_transport\"]", startOfMonth, endOfMonth, now)
            )
            budgets.forEach { args ->
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO budgets (id, name, amount, period, category_id, category_ids, start_date, end_date, created_at)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """.trimIndent(),
                    args
                )
            }

            val bills = listOf(
                arrayOf<Any?>("plan_rent", "Apartment Rent", 1250.0, "expense", "acc_checking", "cat_housing", "Avalon Properties", "monthly", "$yearMonth-01", now),
                arrayOf<Any?>("plan_net_spo", "Streaming (Netflix & Spotify)", 27.98, "expense", "acc_credit", "cat_entertainment", "Media Subscriptions", "monthly", "$yearMonth-15", now),
                arrayOf<Any?>("plan_wifi", "Fiber Gigabit Internet", 69.99, "expense", "acc_checking", "cat_communication", "AT&T Fiber", "monthly", "$yearMonth-28", now),
                arrayOf<Any?>("plan_salary", "Monthly Base Salary", 4800.0, "income", "acc_checking", "cat_salary", "Tech Corp Inc", "monthly", "$yearMonth-01", now)
            )
            bills.forEach { args ->
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO bills_subscriptions (id, name, amount, type, account_id, category_id, payee, frequency, next_date, auto_record, is_active, created_at)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, 1, 1, ?)
                    """.trimIndent(),
                    args
                )
            }

            val debts = listOf(
                arrayOf<Any?>("d_1", "loan_owed_to_me", "Sayem Ahamed", 160.0, 60.0, "$yearMonth-30", "Concert tickets upfront cost", "active", now),
                arrayOf<Any?>("d_2", "debt_i_owe", "Sarah Miller", 45.0, 0.0, "$yearMonth-25", "Group dinner bill split", "active", now)
            )
            debts.forEach { args ->
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO debts (id, type, person_name, amount, settled_amount, due_date, notes, status, created_at)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """.trimIndent(),
                    args
                )
            }

            val txs = listOf(
                arrayOf<Any?>("tx_inc_1", "acc_checking", null, "cat_salary", "income", 4800.0, baseCurr, "$yearMonth-01", "09:00", "Tech Corp Inc", "Monthly Salary direct deposit", "cleared", "transfer", now),
                arrayOf<Any?>("tx_inc_2", "acc_checking", null, "cat_freelance", "income", 650.0, baseCurr, "$yearMonth-12", "14:20", "Client: FinTech App", "UI design consulting milestone 1", "cleared", "transfer", now),
                arrayOf<Any?>("tx_inc_3", "acc_savings", null, "cat_investments", "income", 48.75, baseCurr, "$yearMonth-15", "11:00", "HYSA Yield", "Interest payment 4.5% APY", "cleared", "transfer", now),
                arrayOf<Any?>("tx_exp_1", "acc_checking", null, "cat_housing", "expense", 1250.0, baseCurr, "$yearMonth-01", "10:15", "Avalon Properties", "Rent payment", "cleared", "transfer", now),
                arrayOf<Any?>("tx_exp_2", "acc_checking", null, "cat_groceries", "expense", 132.40, baseCurr, "$yearMonth-03", "17:30", "Whole Foods Market", "Weekly grocery run", "cleared", "debit_card", now),
                arrayOf<Any?>("tx_exp_3", "acc_credit", null, "cat_groceries", "expense", 94.60, baseCurr, "$yearMonth-10", "18:45", "Trader Joe's", "Produce and dairy", "cleared", "credit_card", now),
                arrayOf<Any?>("tx_exp_4", "acc_checking", null, "cat_groceries", "expense", 115.20, baseCurr, "$yearMonth-17", "16:10", "Costco Wholesale", "Household supplies", "cleared", "debit_card", now),
                arrayOf<Any?>("tx_exp_5", "acc_cash", null, "cat_food_drinks", "expense", 18.50, baseCurr, "$yearMonth-04", "12:45", "Blue Bottle Coffee", "Espresso & toast", "cleared", "cash", now),
                arrayOf<Any?>("tx_exp_6", "acc_credit", null, "cat_food_drinks", "expense", 68.30, baseCurr, "$yearMonth-08", "20:15", "Bella Italia Trattoria", "Dinner with colleagues", "cleared", "credit_card", now),
                arrayOf<Any?>("tx_exp_7", "acc_credit", null, "cat_food_drinks", "expense", 34.00, baseCurr, "$yearMonth-14", "19:00", "Chipotle Mexican Grill", "Takeout dinner", "cleared", "credit_card", now),
                arrayOf<Any?>("tx_exp_8", "acc_cash", null, "cat_food_drinks", "expense", 22.50, baseCurr, "$yearMonth-21", "13:10", "Street Taco Stand", "Lunch with friend", "cleared", "cash", now),
                arrayOf<Any?>("tx_exp_9", "acc_credit", null, "cat_vehicle", "expense", 52.00, baseCurr, "$yearMonth-05", "08:30", "Shell Gas Station", "Full tank fuel", "cleared", "credit_card", now),
                arrayOf<Any?>("tx_exp_10", "acc_checking", null, "cat_transport", "expense", 35.00, baseCurr, "$yearMonth-11", "09:20", "Metro Transit Card", "Monthly subway refill", "cleared", "debit_card", now),
                arrayOf<Any?>("tx_exp_11", "acc_credit", null, "cat_transport", "expense", 24.50, baseCurr, "$yearMonth-18", "23:15", "Uber Technologies", "Late night ride", "cleared", "credit_card", now),
                arrayOf<Any?>("tx_exp_12", "acc_credit", null, "cat_shopping", "expense", 79.99, baseCurr, "$yearMonth-09", "15:20", "Uniqlo", "Autumn jacket", "cleared", "credit_card", now),
                arrayOf<Any?>("tx_exp_13", "acc_credit", null, "cat_shopping", "expense", 45.00, baseCurr, "$yearMonth-16", "11:45", "Amazon.com", "Desk accessories", "cleared", "credit_card", now),
                arrayOf<Any?>("tx_exp_14", "acc_credit", null, "cat_entertainment", "expense", 27.98, baseCurr, "$yearMonth-15", "06:00", "Netflix & Spotify", "Monthly streaming", "cleared", "credit_card", now),
                arrayOf<Any?>("tx_exp_15", "acc_checking", null, "cat_fitness", "expense", 65.00, baseCurr, "$yearMonth-02", "07:00", "Equinox Gym", "Gym pass", "cleared", "debit_card", now),
                arrayOf<Any?>("tx_trf_1", "acc_checking", "acc_savings", null, "transfer", 500.00, baseCurr, "$yearMonth-02", "10:00", null, "Savings auto-transfer", "cleared", "transfer", now),
                arrayOf<Any?>("tx_trf_2", "acc_checking", "acc_cash", null, "transfer", 150.00, baseCurr, "$yearMonth-07", "13:00", null, "ATM Cash withdrawal", "cleared", "cash", now)
            )
            txs.forEach { args ->
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO transactions (
                        id, account_id, to_account_id, category_id, type, amount, currency,
                        date, time, payee, note, status, payment_type, created_at
                    ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """.trimIndent(),
                    args
                )
            }

            val tags = listOf(
                arrayOf<Any?>("tag_groceries", "Groceries", "#10B981", null, "active", now),
                arrayOf<Any?>("tag_lunch", "Lunch", "#F97316", null, "active", now),
                arrayOf<Any?>("tag_snacks", "Snacks", "#F59E0B", null, "active", now),
                arrayOf<Any?>("tag_transportation", "Transportation", "#06B6D4", null, "active", now),
                arrayOf<Any?>("tag_cashback", "Cashback", "#22C55E", null, "active", now)
            )
            tags.forEach { args ->
                db.execSQL(
                    "INSERT OR IGNORE INTO tags (id, name, color, note, status, created_at) VALUES (?, ?, ?, ?, ?, ?)",
                    args
                )
            }

            val goals = listOf(
                arrayOf<Any?>("goal_emergency", "Emergency Fund", 15000.0, 14500.0, baseCurr, "$yearMonth-28", "#10B981", "PiggyBank", "6 months of living expenses", "active", now, now),
                arrayOf<Any?>("goal_laptop", "New Laptop", 1800.0, 650.0, baseCurr, null, "#3B82F6", "Laptop", "Upgrade workstation", "active", now, now)
            )
            goals.forEach { args ->
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO goals (
                        id, name, target_amount, current_amount, currency, deadline, color, icon, note, status, created_at, updated_at
                    ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """.trimIndent(),
                    args
                )
            }

            val shopping = listOf(
                arrayOf<Any?>("shop_1", "Soybean Oil", "2 L", 340.0, baseCurr, "Groceries", null, 0, "high", now, now),
                arrayOf<Any?>("shop_2", "USB-C Cable", "1 pc", 250.0, baseCurr, "Electronics", "Braided 100W", 0, "normal", now, now),
                arrayOf<Any?>("shop_3", "Coffee Beans", "250 g", 480.0, baseCurr, "Food & Drinks", null, 1, "low", now, now)
            )
            shopping.forEach { args ->
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO shopping_items (
                        id, title, quantity, estimated_price, currency, category, note, is_checked, priority, created_at, updated_at
                    ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """.trimIndent(),
                    args
                )
            }

            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun resetAndSeedDemoData(db: SQLiteDatabase) {
        db.execSQL("PRAGMA foreign_keys = OFF")
        db.beginTransaction()
        try {
            db.execSQL("DELETE FROM transactions")
            db.execSQL("DELETE FROM tags")
            db.execSQL("DELETE FROM budgets")
            db.execSQL("DELETE FROM bills_subscriptions")
            db.execSQL("DELETE FROM debts")
            db.execSQL("DELETE FROM goals")
            db.execSQL("DELETE FROM shopping_items")
            db.execSQL("DELETE FROM accounts")
            db.execSQL("DELETE FROM categories")
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
            db.execSQL("PRAGMA foreign_keys = ON")
        }
        seedInitialData(db)
        seedDemoData(db)
    }
}
