package io.github.search4asraful.urpwallet.data.repository

import android.content.ContentValues
import android.database.Cursor
import io.github.search4asraful.urpwallet.data.db.WalletDbHelper
import io.github.search4asraful.urpwallet.data.model.BillFrequency
import io.github.search4asraful.urpwallet.data.model.BillSubscription
import io.github.search4asraful.urpwallet.data.model.BillWithDetails
import io.github.search4asraful.urpwallet.data.model.CreateBillInput
import io.github.search4asraful.urpwallet.data.model.CreateTransactionInput
import io.github.search4asraful.urpwallet.data.model.TransactionType
import io.github.search4asraful.urpwallet.data.model.TransactionWithDetails
import io.github.search4asraful.urpwallet.data.model.UpdateBillInput
import io.github.search4asraful.urpwallet.logic.CurrencyManager
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.UUID

class BillRepository(
    private val dbHelper: WalletDbHelper,
    private val transactionRepository: TransactionRepository
) {

    fun mapBill(c: Cursor): BillSubscription {
        val catIdx = c.getColumnIndexOrThrow("category_id")
        val payeeIdx = c.getColumnIndexOrThrow("payee")
        val nextTimeIdx = c.getColumnIndex("next_time")
        val currIdx = c.getColumnIndex("currency")
        val tagIdsIdx = c.getColumnIndex("tag_ids")
        val rawTagIds = if (tagIdsIdx >= 0 && !c.isNull(tagIdsIdx)) c.getString(tagIdsIdx) else null
        val tagIds = if (!rawTagIds.isNullOrBlank()) {
            runCatching { Json.decodeFromString<List<String>>(rawTagIds) }.getOrDefault(emptyList())
        } else {
            emptyList()
        }
        return BillSubscription(
            id = c.getString(c.getColumnIndexOrThrow("id")),
            name = c.getString(c.getColumnIndexOrThrow("name")),
            amount = c.getDouble(c.getColumnIndexOrThrow("amount")),
            currency = if (currIdx < 0 || c.isNull(currIdx)) null else c.getString(currIdx)?.takeIf { it.isNotBlank() },
            billType = TransactionType.fromDb(c.getString(c.getColumnIndexOrThrow("type"))),
            accountId = c.getString(c.getColumnIndexOrThrow("account_id")),
            categoryId = if (c.isNull(catIdx)) null else c.getString(catIdx),
            payee = if (c.isNull(payeeIdx)) null else c.getString(payeeIdx),
            frequency = BillFrequency.fromDb(c.getString(c.getColumnIndexOrThrow("frequency"))),
            nextDate = c.getString(c.getColumnIndexOrThrow("next_date")),
            nextTime = if (nextTimeIdx < 0 || c.isNull(nextTimeIdx)) null else c.getString(nextTimeIdx),
            autoRecord = c.getInt(c.getColumnIndexOrThrow("auto_record")) != 0,
            isActive = c.getInt(c.getColumnIndexOrThrow("is_active")) != 0,
            tagIds = tagIds,
            createdAt = c.getString(c.getColumnIndexOrThrow("created_at"))
        )
    }

    fun createBill(input: CreateBillInput): BillSubscription {
        require(input.name.isNotBlank()) { "Bill name cannot be empty" }
        require(input.amount > 0.0) { "Bill amount must be greater than zero" }
        val db = dbHelper.writableDatabase
        val id = input.id ?: "plan_${UUID.randomUUID().toString().take(8)}"
        val now = Instant.now().toString()
        val cv = ContentValues().apply {
            put("id", id)
            put("name", input.name.trim())
            put("amount", input.amount)
            put("currency", input.currency?.takeIf { it.isNotBlank() })
            put("type", input.billType.dbValue)
            put("account_id", input.accountId)
            put("category_id", input.categoryId)
            put("payee", input.payee)
            put("frequency", input.frequency.dbValue)
            put("next_date", input.nextDate)
            put("next_time", input.nextTime?.takeIf { it.isNotBlank() })
            put("auto_record", if (input.autoRecord) 1 else 0)
            put("is_active", if (input.isActive) 1 else 0)
            put("tag_ids", Json.encodeToString(input.tagIds))
            put("created_at", now)
        }
        db.insertOrThrow("bills_subscriptions", null, cv)
        return getBill(id)
    }

    fun getBill(id: String): BillSubscription {
        val db = dbHelper.readableDatabase
        return db.rawQuery(
            """
            SELECT id, name, amount, currency, type, account_id, category_id, payee, frequency, next_date, next_time, auto_record, is_active, tag_ids, created_at
            FROM bills_subscriptions WHERE id = ?
            """.trimIndent(),
            arrayOf(id)
        ).use { c ->
            if (!c.moveToFirst()) throw NoSuchElementException("Bill not found: $id")
            mapBill(c)
        }
    }

    fun listBills(activeOnly: Boolean = false): List<BillWithDetails> {
        val db = dbHelper.readableDatabase
        val where = if (activeOnly) "WHERE b.is_active = 1" else ""
        val sql = """
            SELECT b.id, b.name, b.amount, b.currency, b.type, b.account_id, b.category_id, b.payee,
                   b.frequency, b.next_date, b.next_time, b.auto_record, b.is_active, b.tag_ids, b.created_at,
                   a.name AS account_name, a.currency AS account_currency,
                   c.name AS category_name, c.color AS category_color, c.icon AS category_icon
            FROM bills_subscriptions b
            LEFT JOIN accounts a ON b.account_id = a.id
            LEFT JOIN categories c ON b.category_id = c.id
            $where
            ORDER BY b.is_active DESC, b.next_date ASC
        """.trimIndent()
        return db.rawQuery(sql, null).use { c ->
            fun optStr(col: String): String? {
                val idx = c.getColumnIndex(col)
                return if (idx < 0 || c.isNull(idx)) null else c.getString(idx)
            }
            buildList {
                while (c.moveToNext()) {
                    add(
                        BillWithDetails(
                            bill = mapBill(c),
                            accountName = optStr("account_name"),
                            accountCurrency = optStr("account_currency"),
                            categoryName = optStr("category_name"),
                            categoryColor = optStr("category_color"),
                            categoryIcon = optStr("category_icon")
                        )
                    )
                }
            }
        }
    }

    fun updateBill(id: String, input: UpdateBillInput): BillSubscription {
        val current = getBill(id)
        val db = dbHelper.writableDatabase
        val cv = ContentValues().apply {
            put("name", input.name?.trim() ?: current.name)
            put("amount", input.amount ?: current.amount)
            put("currency", input.currency?.takeIf { it.isNotBlank() } ?: current.currency)
            put("type", (input.billType ?: current.billType).dbValue)
            put("account_id", input.accountId ?: current.accountId)
            put("category_id", if (input.updateCategoryId) input.categoryId else current.categoryId)
            put("payee", if (input.updatePayee) input.payee else current.payee)
            put("frequency", (input.frequency ?: current.frequency).dbValue)
            put("next_date", input.nextDate ?: current.nextDate)
            put("next_time", if (input.updateNextTime) input.nextTime?.takeIf { it.isNotBlank() } else current.nextTime)
            put("auto_record", if (input.autoRecord ?: current.autoRecord) 1 else 0)
            put("is_active", if (input.isActive ?: current.isActive) 1 else 0)
            put("tag_ids", Json.encodeToString(input.tagIds ?: current.tagIds))
        }
        db.update("bills_subscriptions", cv, "id = ?", arrayOf(id))
        return getBill(id)
    }

    fun deleteBill(id: String) {
        val db = dbHelper.writableDatabase
        val rows = db.delete("bills_subscriptions", "id = ?", arrayOf(id))
        if (rows == 0) throw NoSuchElementException("Bill not found: $id")
    }

    fun calculateNextDate(currentDateStr: String, freq: BillFrequency): String =
        Companion.calculateNextDate(currentDateStr, freq)

    /** Returns all scheduled occurrence dates (ISO YYYY-MM-DD) due on or before the given date/time. */
    fun getDueOccurrences(
        bill: BillSubscription,
        nowDate: LocalDate = LocalDate.now(),
        nowTime: LocalTime = LocalTime.now(),
        maxOccurrences: Int = 366
    ): List<String> = Companion.computeDueOccurrences(bill, nowDate, nowTime, maxOccurrences)

    companion object {
        fun calculateNextDate(currentDateStr: String, freq: BillFrequency): String {
            val parsed = runCatching { LocalDate.parse(currentDateStr, DateTimeFormatter.ISO_LOCAL_DATE) }
                .getOrElse { LocalDate.now(ZoneOffset.UTC) }
            val next = when (freq) {
                BillFrequency.DAILY -> parsed.plusDays(1)
                BillFrequency.WEEKLY -> parsed.plusWeeks(1)
                BillFrequency.MONTHLY -> parsed.plusMonths(1)
                BillFrequency.YEARLY -> parsed.plusYears(1)
            }
            return next.format(DateTimeFormatter.ISO_LOCAL_DATE)
        }

        fun computeDueOccurrences(
            bill: BillSubscription,
            nowDate: LocalDate = LocalDate.now(),
            nowTime: LocalTime = LocalTime.now(),
            maxOccurrences: Int = 366
        ): List<String> {
            val todayStr = nowDate.format(DateTimeFormatter.ISO_LOCAL_DATE)
            val nowTimeStr = nowTime.format(DateTimeFormatter.ofPattern("HH:mm"))
            val schedTime = bill.nextTime?.takeIf { it.isNotBlank() }
            val result = mutableListOf<String>()
            var cursor = bill.nextDate
            while (result.size < maxOccurrences) {
                val isDue = cursor < todayStr || (cursor == todayStr && (schedTime == null || schedTime <= nowTimeStr))
                if (!isDue) break
                result.add(cursor)
                val next = calculateNextDate(cursor, bill.frequency)
                if (next <= cursor) break
                cursor = next
            }
            return result
        }
    }

    private fun recordOccurrence(bill: BillSubscription, scheduledDate: String, fallbackTime: String): TransactionWithDetails {
        val payeeName = bill.payee ?: bill.name
        val note = "Recurring: ${bill.name}"
        val scheduledTime = bill.nextTime?.takeIf { it.isNotBlank() } ?: fallbackTime
        val accCurrency = dbHelper.readableDatabase.rawQuery(
            "SELECT currency FROM accounts WHERE id = ?",
            arrayOf(bill.accountId)
        ).use { c -> if (c.moveToFirst()) c.getString(0) else null }
        val billCurr = bill.currency?.takeIf { it.isNotBlank() } ?: accCurrency
        val txAmount = if (billCurr != null && accCurrency != null && billCurr != accCurrency) {
            CurrencyManager.convertCurrency(bill.amount, billCurr, accCurrency)
        } else {
            bill.amount
        }
        return transactionRepository.createTransaction(
            CreateTransactionInput(
                accountId = bill.accountId,
                categoryId = bill.categoryId,
                txType = bill.billType,
                amount = txAmount,
                currency = accCurrency,
                date = scheduledDate,
                time = scheduledTime,
                payee = payeeName,
                note = note,
                tagIds = bill.tagIds
            )
        )
    }

    fun executeBillPayment(id: String): TransactionWithDetails {
        val db = dbHelper.writableDatabase
        lateinit var tx: TransactionWithDetails
        db.beginTransaction()
        try {
            val bill = getBill(id)
            val fallbackTime = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))
            tx = recordOccurrence(bill, bill.nextDate, fallbackTime)

            val nextDateStr = calculateNextDate(bill.nextDate, bill.frequency)
            db.execSQL(
                "UPDATE bills_subscriptions SET next_date = ? WHERE id = ?",
                arrayOf(nextDateStr, id)
            )
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        return tx
    }

    /** Settles all due/overdue occurrences for a bill at once using each occurrence's exact scheduled date/time. */
    fun settleAllDueOccurrences(
        id: String,
        nowDate: LocalDate = LocalDate.now(),
        nowTime: LocalTime = LocalTime.now()
    ): List<TransactionWithDetails> {
        val db = dbHelper.writableDatabase
        val recorded = mutableListOf<TransactionWithDetails>()
        db.beginTransaction()
        try {
            val bill = getBill(id)
            val dueDates = getDueOccurrences(bill, nowDate, nowTime).ifEmpty { listOf(bill.nextDate) }
            val fallbackTime = nowTime.format(DateTimeFormatter.ofPattern("HH:mm"))
            for (dateStr in dueDates) {
                recorded.add(recordOccurrence(bill, dateStr, fallbackTime))
            }
            val nextDateStr = calculateNextDate(dueDates.last(), bill.frequency)
            db.execSQL(
                "UPDATE bills_subscriptions SET next_date = ? WHERE id = ?",
                arrayOf(nextDateStr, id)
            )
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        return recorded
    }

    /** Records all active auto-record bills whose scheduled date/time is on or before now. */
    fun processDueAutoBillsDetailed(): List<TransactionWithDetails> {
        val nowDate = LocalDate.now()
        val nowTime = LocalTime.now()
        val dueBills = listBills(activeOnly = true)
            .filter { it.bill.autoRecord && getDueOccurrences(it.bill, nowDate, nowTime).isNotEmpty() }
        val recorded = mutableListOf<TransactionWithDetails>()
        for (item in dueBills) {
            runCatching {
                recorded.addAll(settleAllDueOccurrences(item.bill.id, nowDate, nowTime))
            }
        }
        return recorded
    }

    fun processDueAutoBills(): Int = processDueAutoBillsDetailed().size
}
