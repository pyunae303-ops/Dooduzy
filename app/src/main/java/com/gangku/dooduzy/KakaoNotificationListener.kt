package com.gangku.dooduzy

import android.app.*
import android.content.*
import android.os.Build
import android.service.notification.*
import androidx.core.app.NotificationCompat

class KakaoNotificationListener : NotificationListenerService() {
    override fun onListenerConnected() {
        super.onListenerConnected()
        val cid = "dooduzy_radar"
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(NotificationChannel(cid, "두더지 초음파 감지", NotificationManager.IMPORTANCE_LOW))
        val noti = NotificationCompat.Builder(this, cid)
            .setContentTitle("두더지 초음파 감지중")
            .setContentText("두더지가 카카오톡 배차방 일감을 물어오는중...")
            .setSmallIcon(android.R.drawable.ic_dialog_info).setOngoing(true).build()
        startForeground(1001, noti)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn?.packageName != "com.kakao.talk") return
        val prefs = getSharedPreferences("dooduzy_prefs", Context.MODE_PRIVATE)
        if (!prefs.getBoolean("radar_enabled", true)) return

        val ex = sbn.notification.extras
        val room = ex.getString(Notification.EXTRA_SUB_TEXT) ?: ex.getString(Notification.EXTRA_TITLE) ?: "카카오톡 배차방"
        val msg = ex.getCharSequence(Notification.EXTRA_TEXT)?.toString() ?: return

        val rooms = prefs.getStringSet("known_rooms", mutableSetOf())?.toMutableSet() ?: mutableSetOf()
        if (rooms.add(room)) prefs.edit().putStringSet("known_rooms", rooms).apply()
        if ((prefs.getStringSet("muted_rooms", emptySet()) ?: emptySet()).contains(room)) return

        val kws = (prefs.getString("keywords", "03W,06W,탈부착 캐노피,화성,포천,서울") ?: "").split(",").map { it.trim().lowercase() }.filter { it.isNotEmpty() }
        val norm = msg.lowercase().replace("투껑없고", "탈부착 캐노피").replace("투껑없음", "탈부착 캐노피").replace("회링", "회전링크").replace("3w", "03w").replace("6w", "06w")
        val hit = kws.filter { norm.contains(it) || msg.lowercase().contains(it) }
        if (hit.isEmpty()) return

        SoundAndAlertHelper.lastMatchedRoom = room
        SoundAndAlertHelper.lastMatchedText = msg
        SoundAndAlertHelper.lastMatchedSummary = "일치 조건: ${hit.joinToString(", ")}"
        SoundAndAlertHelper.lastContentIntent = sbn.notification.contentIntent
        SoundAndAlertHelper.playCashRegisterSound(this)

        val aid = "dooduzy_match"
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(NotificationChannel(aid, "두더지 일감 포착", NotificationManager.IMPORTANCE_HIGH))
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("show_popup", true)
        }
        val pi = PendingIntent.getActivity(this, 2002, openIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val alert = NotificationCompat.Builder(this, aid)
            .setContentTitle("[두더지 포착!] $room")
            .setContentText("[${hit.joinToString(", ")}] $msg")
            .setStyle(NotificationCompat.BigTextStyle().bigText("[${hit.joinToString(", ")}]\n$msg"))
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setPriority(NotificationCompat.PRIORITY_MAX).setAutoCancel(true)
            .setContentIntent(sbn.notification.contentIntent ?: pi).setFullScreenIntent(pi, true).build()
        nm.notify(System.currentTimeMillis().toInt(), alert)
        try { startActivity(openIntent) } catch (_: Exception) {}
    }
}
