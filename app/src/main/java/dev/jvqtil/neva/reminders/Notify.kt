package dev.jvqtil.neva.reminders

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.TaskStackBuilder
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import dev.jvqtil.neva.MainActivity
import dev.jvqtil.neva.R
import org.json.JSONObject

object EntryReminder {

    private const val CHANNEL_ID = "entry_reminders"
    private const val PREFS = "neva_reminders"

    internal const val ACTION_REMINDER =
        "dev.jvqtil.neva.action.ENTRY_REMINDER"

    internal const val EXTRA_ID = "entry_id"
    internal const val EXTRA_TITLE = "entry_title"

    fun schedule(context: Context, id: String, title: String, triggerAt: Long) {
        cancelAlarm(context, id)

        if (triggerAt <= System.currentTimeMillis()) {
            removeStored(context, id)
            return
        }

        store(context, id, title, triggerAt)
        setAlarm(context, id, title, triggerAt)
    }

    fun cancel(context: Context, id: String) {
        cancelAlarm(context, id)
        removeStored(context, id)
    }

    fun rescheduleAll(context: Context) {
        val now = System.currentTimeMillis()

        for ((id, reminder) in stored(context)) {
            if (reminder.triggerAt <= now) {
                removeStored(context, id)
                continue
            }

            setAlarm(context, id, reminder.title, reminder.triggerAt)
        }
    }

    private fun setAlarm(
        context: Context,
        id: String,
        title: String,
        triggerAt: Long,
    ) {
        val alarmManager = context.getSystemService(AlarmManager::class.java)
        val pendingIntent = createPendingIntent(context, id, title)

        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerAt,
            pendingIntent,
        )
    }

    private fun cancelAlarm(context: Context, id: String) {
        val alarmManager = context.getSystemService(AlarmManager::class.java)
        val pendingIntent = createPendingIntent(context, id, null)

        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    private fun createPendingIntent(
        context: Context,
        id: String,
        title: String?,
    ): PendingIntent {
        val intent = Intent(
            context,
            EntryReminderReceiver::class.java,
        ).apply {
            action = ACTION_REMINDER
            data = "neva://reminder/$id".toUri()
            putExtra(EXTRA_ID, id)
            putExtra(EXTRA_TITLE, title)
        }

        return PendingIntent.getBroadcast(
            context,
            id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or
                    PendingIntent.FLAG_IMMUTABLE,
        )
    }

    internal fun showNotification(
        context: Context,
        id: String,
        title: String,
    ) {
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val lines = title.lines()
        val notificationTitle = lines.firstOrNull().orEmpty().trim()
        val notificationBody = lines.drop(1).joinToString("\n").trim()

        val manager = context.getSystemService(NotificationManager::class.java)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    "Reminders",
                    NotificationManager.IMPORTANCE_DEFAULT,
                ),
            )
        }

        val openApp = Intent(
            context,
            MainActivity::class.java,
        ).apply {
            action = Intent.ACTION_VIEW
            data = Uri.Builder()
                .scheme("neva")
                .authority("entry")
                .appendPath(id)
                .build()
        }

        val contentIntent = TaskStackBuilder.create(context)
            .addNextIntentWithParentStack(openApp)
            .getPendingIntent(
                id.hashCode(),
                PendingIntent.FLAG_UPDATE_CURRENT or
                        PendingIntent.FLAG_IMMUTABLE,
            ) ?: return

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notify)
            .setContentTitle(notificationTitle)
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)

        if (notificationBody.isNotBlank()) {
            builder
                .setContentText(notificationBody)
                .setStyle(
                    NotificationCompat.BigTextStyle()
                        .bigText(notificationBody),
                )
        }

        try {
            NotificationManagerCompat.from(context).notify(
                id.hashCode(),
                builder.build(),
            )
        } catch (_: SecurityException) {
        }
    }

    private fun store(context: Context, id: String, title: String, triggerAt: Long) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val root = loadRoot(prefs)

        root.put(
            id,
            JSONObject().apply {
                put("title", title)
                put("at", triggerAt)
            },
        )

        prefs.edit().putString("reminders", root.toString()).apply()
    }

    private fun removeStored(context: Context, id: String) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val root = loadRoot(prefs)

        root.remove(id)
        prefs.edit().putString("reminders", root.toString()).apply()
    }

    private fun stored(context: Context): Map<String, StoredReminder> {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val root = loadRoot(prefs)
        val result = mutableMapOf<String, StoredReminder>()

        for (id in root.keys()) {
            val reminder = root.optJSONObject(id) ?: continue
            val title = reminder.optString("title")
            val at = reminder.optLong("at")

            if (title.isNotBlank() && at > 0) {
                result[id] = StoredReminder(title, at)
            }
        }

        return result
    }

    private fun loadRoot(prefs: android.content.SharedPreferences): JSONObject {
        val raw = prefs.getString("reminders", null) ?: return JSONObject()

        return try {
            JSONObject(raw)
        } catch (_: org.json.JSONException) {
            JSONObject()
        }
    }

    private data class StoredReminder(
        val title: String,
        val triggerAt: Long,
    )
}

class EntryReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            EntryReminder.rescheduleAll(context)
            return
        }

        if (intent.action != EntryReminder.ACTION_REMINDER) return

        val id = intent.getStringExtra(EntryReminder.EXTRA_ID) ?: return
        val title = intent.getStringExtra(EntryReminder.EXTRA_TITLE) ?: return

        EntryReminder.showNotification(
            context = context,
            id = id,
            title = title,
        )
        EntryReminder.cancel(context, id)
    }
}
