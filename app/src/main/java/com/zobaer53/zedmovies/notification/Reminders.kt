package com.zobaer53.zedmovies.notification

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.zobaer53.zedmovies.R
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.ZoneId

/**
 * Pengingat tayang: user ketuk "Ingatkan saya" di judul yang belum rilis, lalu notifikasi muncul
 * jam 09.00 di hari Play-nya kebuka. Disimpan di SharedPreferences, dijadwalin lewat AlarmManager
 * (alarm tidak tepat waktu, jadi bisa meleset beberapa menit) dan dijadwalin ulang waktu HP restart.
 */
object Reminders {
    private const val File = "rulvix_reminders"
    private const val Key = "items"
    const val ChannelId = "rulvix_reminders"
    const val ActionRemind = "com.stream.rulvix.REMIND"

    data class Item(val id: Int, val isTv: Boolean, val title: String, val epochDay: Long)

    fun all(context: Context): List<Item> = runCatching {
        val arr = JSONArray(prefs(context).getString(Key, "[]"))
        (0 until arr.length()).mapNotNull {
            val o = arr.optJSONObject(it) ?: return@mapNotNull null
            Item(o.optInt("id"), o.optBoolean("tv"), o.optString("title"), o.optLong("day"))
        }
    }.getOrDefault(emptyList())

    fun has(context: Context, id: Int, isTv: Boolean) = all(context).any { it.id == id && it.isTv == isTv }

    fun add(context: Context, id: Int, isTv: Boolean, title: String, epochDay: Long) {
        val item = Item(id, isTv, title, epochDay)
        save(context, all(context).filterNot { it.id == id && it.isTv == isTv } + item)
        schedule(context, item)
    }

    fun remove(context: Context, id: Int, isTv: Boolean) {
        save(context, all(context).filterNot { it.id == id && it.isTv == isTv })
        runCatching {
            val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            alarm.cancel(pending(context, Item(id, isTv, "", 0L)))
        }
    }

    /** Dipanggil setelah HP restart: alarm hilang waktu restart, jadi dipasang ulang. */
    fun rescheduleAll(context: Context) = all(context).forEach { schedule(context, it) }

    private fun schedule(context: Context, item: Item) {
        runCatching {
            val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val day = LocalDate.ofEpochDay(item.epochDay + com.zobaer53.zedmovies.data.model.ReleaseUnlockDelayDays)
            val at = day.atTime(9, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            // Kalau jamnya sudah lewat, bunyi sebentar lagi (set() tanpa izin alarm tepat waktu).
            alarm.set(AlarmManager.RTC_WAKEUP, maxOf(at, System.currentTimeMillis() + 5_000L), pending(context, item))
        }
    }

    private fun pending(context: Context, item: Item): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ActionRemind
            putExtra("id", item.id)
            putExtra("tv", item.isTv)
            putExtra("title", item.title)
        }
        val code = item.id * 2 + if (item.isTv) 1 else 0
        return PendingIntent.getBroadcast(
            context, code, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun save(context: Context, items: List<Item>) {
        val arr = JSONArray()
        items.forEach {
            arr.put(JSONObject().put("id", it.id).put("tv", it.isTv).put("title", it.title).put("day", it.epochDay))
        }
        runCatching { prefs(context).edit().putString(Key, arr.toString()).apply() }
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(File, Context.MODE_PRIVATE)
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED -> Reminders.rescheduleAll(context)
            Reminders.ActionRemind -> show(context, intent)
        }
    }

    private fun show(context: Context, intent: Intent) {
        val id = intent.getIntExtra("id", 0)
        val isTv = intent.getBooleanExtra("tv", false)
        val title = intent.getStringExtra("title").orEmpty().ifBlank { "Rulvix+" }
        val localized = com.zobaer53.zedmovies.ui.AppLanguage.wrap(context)
        runCatching {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                manager.createNotificationChannel(
                    NotificationChannel(Reminders.ChannelId, "Pengingat tayang", NotificationManager.IMPORTANCE_DEFAULT)
                )
            }
            val open = context.packageManager.getLaunchIntentForPackage(context.packageName)
            val tap = open?.let {
                PendingIntent.getActivity(context, id, it, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            }
            val notification = NotificationCompat.Builder(context, Reminders.ChannelId)
                .setSmallIcon(R.drawable.ic_bell)
                .setContentTitle(localized.getString(R.string.remind_notif_title))
                .setContentText(title)
                .setContentIntent(tap)
                .setAutoCancel(true)
                .build()
            manager.notify(id * 2 + if (isTv) 1 else 0, notification)
        }
        Reminders.remove(context, id, isTv)
    }
}
