package io.github.search4asraful.urpwallet.sync

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import io.github.search4asraful.urpwallet.MainActivity
import io.github.search4asraful.urpwallet.R
import io.github.search4asraful.urpwallet.data.model.TransactionWithDetails
import io.github.search4asraful.urpwallet.logic.CurrencyManager
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Local notification helper for auto-recorded recurring bills and app release updates.
 */
object UrpNotificationHelper {
    private const val CHANNEL_BILLS = "urpwallet_bills"
    private const val CHANNEL_UPDATES = "urpwallet_updates"
    private const val CHANNEL_REMINDERS = "urpwallet_reminders"
    private const val PREFS_NAME = "urpwallet_notifications"
    private const val KEY_LAST_NOTIFIED_RELEASE = "last_notified_release"
    private const val KEY_LAST_DAILY_REMINDER_DATE = "last_daily_reminder_date"
    private const val NOTIF_ID_BILLS_BASE = 2100
    private const val NOTIF_ID_UPDATE = 2200
    private const val NOTIF_ID_DAILY_REMINDER = 2300

    private fun ensureChannels(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (manager.getNotificationChannel(CHANNEL_BILLS) == null) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_BILLS,
                    "Recurring Bills",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Notifications when scheduled bills are automatically recorded"
                }
            )
        }
        if (manager.getNotificationChannel(CHANNEL_UPDATES) == null) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_UPDATES,
                    "App Updates",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Notifications when a new UrpWallet release is available"
                }
            )
        }
        if (manager.getNotificationChannel(CHANNEL_REMINDERS) == null) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_REMINDERS,
                    "Daily Reminders",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Daily 9:00 PM reminder to record today's transactions"
                }
            )
        }
    }

    private fun canNotify(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                return false
            }
        }
        return true
    }

    private val shortDateFmt = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.US)

    private fun formatShortDate(isoDate: String): String =
        runCatching { LocalDate.parse(isoDate, DateTimeFormatter.ISO_LOCAL_DATE).format(shortDateFmt) }
            .getOrDefault(isoDate)

    /**
     * Groups auto-recorded recurring bill transactions by bill name, including the date range
     * and total amount per bill so repeated overdue entries appear as a single entry.
     */
    fun formatAutoRecordedSummary(recorded: List<TransactionWithDetails>): Pair<String, String> {
        val grouped = recorded.groupBy { item ->
            val tx = item.transaction
            tx.note?.removePrefix("Recurring: ")?.takeIf { it.isNotBlank() }
                ?: tx.payee?.takeIf { it.isNotBlank() }
                ?: "Recurring Bill"
        }

        val entries = grouped.entries.map { (name, items) ->
            val count = items.size
            val total = items.sumOf { it.transaction.amount }
            val currency = items.first().transaction.currency
            val formattedTotal = CurrencyManager.formatCurrency(total, currency, false)
            val dates = items.map { it.transaction.date }.sorted()
            val minDate = dates.first()
            val maxDate = dates.last()
            val range = if (minDate == maxDate) {
                formatShortDate(minDate)
            } else {
                "${formatShortDate(minDate)} – ${formatShortDate(maxDate)}"
            }
            if (count == 1) {
                "$name: $formattedTotal ($range)"
            } else {
                "$name ×$count: $formattedTotal ($range)"
            }
        }

        val title = if (grouped.size == 1) {
            val singleName = grouped.keys.first()
            if (recorded.size == 1) "Auto-Recorded: $singleName"
            else "Auto-Recorded: $singleName (×${recorded.size})"
        } else {
            "${grouped.size} Recurring Bills Auto-Recorded (${recorded.size} entries)"
        }

        val body = entries.joinToString("\n")
        return title to body
    }

    fun notifyAutoRecordedBills(context: Context, recorded: List<TransactionWithDetails>) {
        if (recorded.isEmpty() || !canNotify(context)) return
        ensureChannels(context)

        val openAppIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val (title, body) = formatAutoRecordedSummary(recorded)

        val notification = NotificationCompat.Builder(context, CHANNEL_BILLS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(openAppIntent)
            .setAutoCancel(true)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(
                NOTIF_ID_BILLS_BASE + (System.currentTimeMillis() % 100).toInt(),
                notification
            )
        }
    }

    fun notifyNewRelease(context: Context, latestVersion: String, downloadUrl: String) {
        if (!canNotify(context)) return
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.getString(KEY_LAST_NOTIFIED_RELEASE, null) == latestVersion) return

        ensureChannels(context)

        val viewIntent = PendingIntent.getActivity(
            context,
            1,
            Intent(Intent.ACTION_VIEW, Uri.parse(downloadUrl)),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_UPDATES)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("UrpWallet v$latestVersion Available")
            .setContentText("Tap to download the latest release from GitHub.")
            .setContentIntent(viewIntent)
            .setAutoCancel(true)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIF_ID_UPDATE, notification)
            prefs.edit().putString(KEY_LAST_NOTIFIED_RELEASE, latestVersion).apply()
        }
    }

    fun formatDailyReminderContent(todayCount: Int): Pair<String, String> = when {
        todayCount <= 0 ->
            "Log today's transactions" to
                "You haven't recorded any transactions today. Tap to keep your UrpWallet ledger up to date."
        todayCount == 1 ->
            "1 transaction logged today" to
                "Did you have any other expenses or income today? Tap to add anything you missed."
        else ->
            "$todayCount transactions logged today" to
                "Great progress! Double-check if you missed any entries before the day ends."
    }

    fun notifyDailyTransactionReminder(
        context: Context,
        todayCount: Int,
        todayIso: String = LocalDate.now().toString()
    ) {
        if (!canNotify(context)) return
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.getString(KEY_LAST_DAILY_REMINDER_DATE, null) == todayIso) return

        ensureChannels(context)

        val openAppIntent = PendingIntent.getActivity(
            context,
            2,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val (title, body) = formatDailyReminderContent(todayCount)

        val notification = NotificationCompat.Builder(context, CHANNEL_REMINDERS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(openAppIntent)
            .setAutoCancel(true)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIF_ID_DAILY_REMINDER, notification)
            prefs.edit().putString(KEY_LAST_DAILY_REMINDER_DATE, todayIso).apply()
        }
    }
}
