package com.zobaer53.zedmovies.notification

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import com.zobaer53.zedmovies.R

/** Notifikasi selama jendela kecil aktif; diketuk = balik ke pemutar. */
object MiniPlayerNotif {
    private const val Id = 4201

    fun update(activity: Activity, active: Boolean, title: String) {
        val nm = activity.getSystemService(NotificationManager::class.java)
        if (!active) return nm.cancel(Id)
        nm.createNotificationChannel(NotificationChannel("mini", "Mini player", NotificationManager.IMPORTANCE_LOW))
        val open = PendingIntent.getActivity(
            activity, Id,
            Intent(activity, activity.javaClass).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val n = Notification.Builder(activity, "mini")
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title.ifBlank { "Rulvix+" })
            .setContentText("Rulvix+ \u2022 mini player")
            .setContentIntent(open)
            .setOngoing(true)
            .build()
        runCatching { nm.notify(Id, n) }
    }
}
