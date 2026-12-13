package io.github.search4asraful.urpwallet.data.repository

import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import io.github.search4asraful.urpwallet.data.db.WalletDbHelper
import io.github.search4asraful.urpwallet.data.model.CreateTransactionInput
import io.github.search4asraful.urpwallet.data.model.PaymentType
import io.github.search4asraful.urpwallet.data.model.Transaction
import io.github.search4asraful.urpwallet.data.model.TransactionFilter
import io.github.search4asraful.urpwallet.data.model.TransactionStatus
import io.github.search4asraful.urpwallet.data.model.TransactionType
import io.github.search4asraful.urpwallet.data.model.TransactionWithDetails
import io.github.search4asraful.urpwallet.data.model.UpdateTransactionInput
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.UUID

class TransactionRepository(private val dbHelper: WalletDbHelper) {

    fun mapTransaction(c: Cursor): Transaction {
        fun optStr(col: String): String? {
            val idx = c.getColumnIndexOrThrow(col)
            return if (c.isNull(idx)) null else c.getString(idx)
        }
        val warrantyIdx = c.getColumnIndex("warranty_in_month")
        val warrantyInMonth = if (warrantyIdx >= 0 && !c.isNull(warrantyIdx)) c.getInt(warrantyIdx) else 0
        val debtIdIdx = c.getColumnIndex("debt_id")
        val debtId = if (debtIdIdx >= 0 && !c.isNull(debtIdIdx)) c.getString(debtIdIdx) else null
        val debtRoleIdx = c.getColumnIndex("debt_role")
        val debtRole = if (debtRoleIdx >= 0 && !c.isNull(debtRoleIdx)) c.getString(debtRoleIdx) else null
        val tagIdsIdx = c.getColumnIndex("tag_ids")
        val rawTagIds = if (tagIdsIdx >= 0 && !c.isNull(tagIdsIdx)) c.getString(tagIdsIdx) else null
        val tagIds = if (!rawTagIds.isNullOrBlank()) {
            runCatching { Json.decodeFromString<List<String>>(rawTagIds) }.getOrDefault(emptyList())
        } else {
            emptyList()
        }
        return Transaction(
            id = c.getString(c.getColumnIndexOrThrow("id")),
            accountId = c.getString(c.getColumnIndexOrThrow("account_id")),
            toAccountId = optStr("to_account_id"),
            categoryId = optStr("category_id"),
            txType = TransactionType.fromDb(c.getString(c.getColumnIndexOrThrow("type"))),
            amount = c.getDouble(c.getColumnIndexOrThrow("amount")),
            currency = c.getString(c.getColumnIndexOrThrow("currency")),
            date = c.getString(c.getColumnIndexOrThrow("date")),
            time = optStr("time"),
            payee = optStr("payee"),
            note = optStr("note"),
            status = TransactionStatus.fromDb(c.getString(c.getColumnIndexOrThrow("status"))),
            paymentType = PaymentType.fromDb(c.getString(c.getColumnIndexOrThrow("payment_type"))),
            warrantyInMonth = warrantyInMonth,
            tagIds = tagIds,
            debtId = debtId,
            debtRole = debtRole,
            createdAt = c.getString(c.getColumnIndexOrThrow("created_at"))
        )
    }

    fun mapTransactionWithDetails(c: Cursor): TransactionWithDetails {
        fun optStr(col: String): String? {
            val idx = c.getColumnIndex(col)
            return if (idx < 0 || c.isNull(idx)) null else c.getString(idx)
        }
        return TransactionWithDetails(
            transaction = mapTransaction(c),
            categoryName = optStr("category_name"),
            categoryIcon = optStr("category_icon"),
            categoryColor = optStr("category_color"),
            accountName = optStr("account_name"),
            accountColor = optStr("account_color"),
            accountIcon = optStr("account_icon"),
            accountCurrency = optStr("account_currency"),
            toAccountName = optStr("to_account_name"),
            toAccountCurrency = optStr("to_account_currency"),
            debtType = optStr("debt_type"),
            debtPersonName = optStr("debt_person_name")
        )
    }

    private fun applyBalanceEffect(
        db: SQLiteDatabase,
        txType: TransactionType,
        accountId: String,
        toAccountId: String?,
        amount: Double,
        reverse: Boolean
    ) {
        val sign = if (reverse) -1.0 else 1.0
        val now = Instant.now().toString()
        when (txType) {
            TransactionType.INCOME -> {
                db.execSQL(
                    "UPDATE accounts SET balance = balance + ?, updated_at = ? WHERE id = ?",
                    arrayOf(amount * sign, now, accountId)
                )
            }
            TransactionType.EXPENSE -> {
                db.execSQL(
                    "UPDATE accounts SET balance = balance - ?, updated_at = ? WHERE id = ?",
                    arrayOf(amount * sign, now, accountId)
                )
            }
            TransactionType.TRANSFER -> {
                db.execSQL(
                    "UPDATE accounts SET balance = balance - ?, updated_at = ? WHERE id = ?",
                    arrayOf(amount * sign, now, accountId)
                )
                if (!toAccountId.isNullOrBlank()) {
                    db.execSQL(
                        "UPDATE accounts SET balance = balance + ?, updated_at = ? WHERE id = ?",
                        arrayOf(amount * sign, now, toAccountId)
                    )
                }
            }
        }
    }

    fun createTransaction(input: CreateTransactionInput): TransactionWithDetails {
        require(input.amount > 0.0) { "Transaction amount must be greater than zero" }
        if (input.txType == TransactionType.TRANSFER) {
            if (!input.toAccountId.isNullOrBlank()) {
                require(input.toAccountId != input.accountId) { "Source and destination accounts must differ" }
            }
        }

        val db = dbHelper.writableDatabase
        val id = input.id ?: "tx_${UUID.randomUUID().toString().take(8)}"
        val now = Instant.now().toString()
        val date = input.date?.takeIf { it.isNotBlank() }
            ?: LocalDate.now(ZoneOffset.UTC).format(DateTimeFormatter.ISO_LOCAL_DATE)
        val time = input.time?.takeIf { it.isNotBlank() }
            ?: LocalTime.now(ZoneOffset.UTC).format(DateTimeFormatter.ofPattern("HH:mm"))

        db.beginTransaction()
        try {
            val accCurrency = input.currency ?: db.rawQuery(
                "SELECT currency FROM accounts WHERE id = ?",
                arrayOf(input.accountId)
            ).use { c ->
                if (!c.moveToFirst()) throw NoSuchElementException("Account not found: ${input.accountId}")
                c.getString(0)
            }

            val cv = ContentValues().apply {
                put("id", id)
                put("account_id", input.accountId)
                put("to_account_id", input.toAccountId)
                put("category_id", input.categoryId)
                put("type", input.txType.dbValue)
                put("amount", input.amount)
                put("currency", accCurrency)
                put("date", date)
                put("time", time)
                put("payee", input.payee)
                put("note", input.note)
                put("status", (input.status ?: TransactionStatus.CLEARED).dbValue)
                put("payment_type", (input.paymentType ?: PaymentType.CASH).dbValue)
                put("warranty_in_month", input.warrantyInMonth.coerceAtLeast(0))
                put("tag_ids", Json.encodeToString(input.tagIds))
                put("debt_id", input.debtId)
                put("debt_role", input.debtRole)
                put("created_at", now)
            }
            db.insertOrThrow("transactions", null, cv)

            applyBalanceEffect(db, input.txType, input.accountId, input.toAccountId, input.amount, reverse = false)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        return getTransaction(id)
    }

    fun getTransaction(id: String): TransactionWithDetails {
        val db = dbHelper.readableDatabase
        val sql = """
            SELECT t.id, t.account_id, t.to_account_id, t.category_id, t.type, t.amount, t.currency,
                   t.date, t.time, t.payee, t.note, t.status, t.payment_type, t.warranty_in_month, t.tag_ids,
                   t.debt_id, t.debt_role, t.created_at,
                   c.name AS category_name, c.icon AS category_icon, c.color AS category_color,
                   a.name AS account_name, a.color AS account_color, a.icon AS account_icon, a.currency AS account_currency,
                   ta.name AS to_account_name, ta.currency AS to_account_currency,
                   d.type AS debt_type, d.person_name AS debt_person_name
            FROM transactions t
            LEFT JOIN categories c ON t.category_id = c.id
            LEFT JOIN accounts a ON t.account_id = a.id
            LEFT JOIN accounts ta ON t.to_account_id = ta.id
            LEFT JOIN debts d ON t.debt_id = d.id
            WHERE t.id = ?
        """.trimIndent()
        return db.rawQuery(sql, arrayOf(id)).use { c ->
            if (!c.moveToFirst()) throw NoSuchElementException("Transaction not found: $id")
            mapTransactionWithDetails(c)
        }
    }

    fun listTransactions(filter: TransactionFilter = TransactionFilter()): List<TransactionWithDetails> {
        val db = dbHelper.readableDatabase
        val whereClauses = mutableListOf<String>()
        val args = mutableListOf<String>()

        filter.txType?.let {
            whereClauses.add("t.type = ?")
            args.add(it.dbValue)
        }
        filter.accountId?.takeIf { it.isNotBlank() }?.let {
            whereClauses.add("(t.account_id = ? OR t.to_account_id = ?)")
            args.add(it)
            args.add(it)
        }
        filter.categoryId?.takeIf { it.isNotBlank() }?.let {
            whereClauses.add("t.category_id = ?")
            args.add(it)
        }
        filter.categoryIds?.takeIf { it.isNotEmpty() }?.let { ids ->
            val placeholders = ids.joinToString(",") { "?" }
            whereClauses.add("t.category_id IN ($placeholders)")
            args.addAll(ids)
        }
        filter.tagId?.takeIf { it.isNotBlank() }?.let {
            whereClauses.add("t.tag_ids LIKE ?")
            args.add("%\"$it\"%")
        }
        filter.startDate?.takeIf { it.isNotBlank() }?.let {
            whereClauses.add("t.date >= ?")
            args.add(it)
        }
        filter.endDate?.takeIf { it.isNotBlank() }?.let {
            whereClauses.add("t.date <= ?")
            args.add(it)
        }
        filter.search?.trim()?.takeIf { it.isNotEmpty() }?.let { q ->
            val like = "%$q%"
            whereClauses.add("(t.payee LIKE ? OR t.note LIKE ? OR c.name LIKE ? OR a.name LIKE ?)")
            args.add(like)
            args.add(like)
            args.add(like)
            args.add(like)
        }

        val whereSql = if (whereClauses.isEmpty()) "" else "WHERE ${whereClauses.joinToString(" AND ")}"
        val limitSql = filter.limit?.let { "LIMIT $it" } ?: ""
        val offsetSql = filter.offset?.let { "OFFSET $it" } ?: ""

        val sql = """
            SELECT t.id, t.account_id, t.to_account_id, t.category_id, t.type, t.amount, t.currency,
                   t.date, t.time, t.payee, t.note, t.status, t.payment_type, t.warranty_in_month, t.tag_ids,
                   t.debt_id, t.debt_role, t.created_at,
                   c.name AS category_name, c.icon AS category_icon, c.color AS category_color,
                   a.name AS account_name, a.color AS account_color, a.icon AS account_icon, a.currency AS account_currency,
                   ta.name AS to_account_name, ta.currency AS to_account_currency,
                   d.type AS debt_type, d.person_name AS debt_person_name
            FROM transactions t
            LEFT JOIN categories c ON t.category_id = c.id
            LEFT JOIN accounts a ON t.account_id = a.id
            LEFT JOIN accounts ta ON t.to_account_id = ta.id
            LEFT JOIN debts d ON t.debt_id = d.id
            $whereSql
            ORDER BY t.date DESC, t.time DESC, t.created_at DESC
            $limitSql $offsetSql
        """.trimIndent()

        return db.rawQuery(sql, args.toTypedArray()).use { c ->
            buildList {
                while (c.moveToNext()) add(mapTransactionWithDetails(c))
            }
        }
    }

    fun updateTransaction(id: String, input: UpdateTransactionInput): TransactionWithDetails {
        val db = dbHelper.writableDatabase
        db.beginTransaction()
        try {
            val oldTx = getTransaction(id).transaction

            val newAccountId = input.accountId ?: oldTx.accountId
            val newToAccountId = if (input.updateToAccountId) input.toAccountId else oldTx.toAccountId
            val newCategoryId = if (input.updateCategoryId) input.categoryId else oldTx.categoryId
            val newType = input.txType ?: oldTx.txType
            val newAmount = input.amount ?: oldTx.amount
            require(newAmount > 0.0) { "Transaction amount must be greater than zero" }
            if (newType == TransactionType.TRANSFER) {
                if (!newToAccountId.isNullOrBlank()) {
                    require(newToAccountId != newAccountId) { "Source and destination accounts must differ" }
                }
            }

            // Reverse old balance effect, then apply new balance effect
            applyBalanceEffect(db, oldTx.txType, oldTx.accountId, oldTx.toAccountId, oldTx.amount, reverse = true)

            val cv = ContentValues().apply {
                put("account_id", newAccountId)
                put("to_account_id", newToAccountId)
                put("category_id", newCategoryId)
                put("type", newType.dbValue)
                put("amount", newAmount)
                put("currency", input.currency ?: oldTx.currency)
                put("date", input.date ?: oldTx.date)
                put("time", if (input.updateTime) input.time else oldTx.time)
                put("payee", if (input.updatePayee) input.payee else oldTx.payee)
                put("note", if (input.updateNote) input.note else oldTx.note)
                put("status", (input.status ?: oldTx.status).dbValue)
                put("payment_type", (input.paymentType ?: oldTx.paymentType).dbValue)
                put("warranty_in_month", (input.warrantyInMonth ?: oldTx.warrantyInMonth).coerceAtLeast(0))
                put("tag_ids", Json.encodeToString(input.tagIds ?: oldTx.tagIds))
            }
            db.update("transactions", cv, "id = ?", arrayOf(id))

            applyBalanceEffect(db, newType, newAccountId, newToAccountId, newAmount, reverse = false)

            // Sync linked debt/loan when editing an auto-created debt transaction
            val linkedDebtId = oldTx.debtId
            if (!linkedDebtId.isNullOrBlank()) {
                val debtRow = db.rawQuery(
                    "SELECT amount, settled_amount, person_name FROM debts WHERE id = ?",
                    arrayOf(linkedDebtId)
                ).use { c ->
                    if (c.moveToFirst()) Triple(c.getDouble(0), c.getDouble(1), c.getString(2)) else null
                }
                if (debtRow != null) {
                    val (debtAmount, debtSettled, debtPerson) = debtRow
                    when (oldTx.debtRole) {
                        "principal" -> {
                            val newPayee = (if (input.updatePayee) input.payee else oldTx.payee)
                                ?.trim()
                                ?.takeIf { it.isNotEmpty() }
                                ?: debtPerson
                            val updatedStatus = if (debtSettled >= newAmount) "settled" else "active"
                            db.execSQL(
                                "UPDATE debts SET amount = ?, person_name = ?, account_id = ?, status = ? WHERE id = ?",
                                arrayOf(newAmount, newPayee, newAccountId, updatedStatus, linkedDebtId)
                            )
                        }
                        "repayment" -> {
                            val newSettled = (debtSettled - oldTx.amount + newAmount).coerceAtLeast(0.0)
                            val updatedStatus = if (newSettled >= debtAmount) "settled" else "active"
                            db.execSQL(
                                "UPDATE debts SET settled_amount = ?, status = ? WHERE id = ?",
                                arrayOf(newSettled, updatedStatus, linkedDebtId)
                            )
                        }
                    }
                }
            }

            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        return getTransaction(id)
    }

    private fun revertLinkedDebtRepayment(db: SQLiteDatabase, debtId: String?, debtRole: String?, txAmount: Double) {
        if (debtId.isNullOrBlank() || debtRole != "repayment") return
        val debtRow = db.rawQuery(
            "SELECT amount, settled_amount FROM debts WHERE id = ?",
            arrayOf(debtId)
        ).use { c ->
            if (c.moveToFirst()) Pair(c.getDouble(0), c.getDouble(1)) else null
        } ?: return
        val (debtAmount, debtSettled) = debtRow
        val newSettled = (debtSettled - txAmount).coerceAtLeast(0.0)
        val updatedStatus = if (newSettled >= debtAmount) "settled" else "active"
        db.execSQL(
            "UPDATE debts SET settled_amount = ?, status = ? WHERE id = ?",
            arrayOf(newSettled, updatedStatus, debtId)
        )
    }

    fun deleteTransaction(id: String) {
        val db = dbHelper.writableDatabase
        db.beginTransaction()
        try {
            val tx = getTransaction(id).transaction
            applyBalanceEffect(db, tx.txType, tx.accountId, tx.toAccountId, tx.amount, reverse = true)
            revertLinkedDebtRepayment(db, tx.debtId, tx.debtRole, tx.amount)
            db.delete("transactions", "id = ?", arrayOf(id))
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun deleteTransactionsBulk(ids: List<String>): Int {
        if (ids.isEmpty()) return 0
        val db = dbHelper.writableDatabase
        var count = 0
        db.beginTransaction()
        try {
            for (id in ids) {
                val tx = runCatching { getTransaction(id).transaction }.getOrNull() ?: continue
                applyBalanceEffect(db, tx.txType, tx.accountId, tx.toAccountId, tx.amount, reverse = true)
                revertLinkedDebtRepayment(db, tx.debtId, tx.debtRole, tx.amount)
                count += db.delete("transactions", "id = ?", arrayOf(id))
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        return count
    }
}
