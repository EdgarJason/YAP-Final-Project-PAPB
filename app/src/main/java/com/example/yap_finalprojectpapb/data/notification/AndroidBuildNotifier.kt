package com.example.yap_finalprojectpapb.data.notification

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.yap_finalprojectpapb.MainActivity
import com.example.yap_finalprojectpapb.R
import com.example.yap_finalprojectpapb.domain.repository.BuildNotifier

class AndroidBuildNotifier(
    context: Context
) : BuildNotifier {

    private val appContext = context.applicationContext

    override fun ensureChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Pemberitahuan saat build aplikasi YAP selesai atau gagal"
        }
        manager.createNotificationChannel(channel)
    }

    override fun notifyBuildReady(prompt: String) {
        send(
            title = "APK Siap Diunduh!",
            body = "Aplikasi \"${prompt.trim().take(60)}\" selesai dibuat. Ketuk untuk membuka dan memasang APK."
        )
    }

    override fun notifyBuildFailed(prompt: String, reason: String) {
        send(
            title = "Build APK Gagal",
            body = "Gagal membuat \"${prompt.trim().take(50)}\": ${reason.take(100)}"
        )
    }

    override fun notifyAwaitingAnswer(prompt: String) {
        send(
            title = "YAP Butuh Konfirmasi Kamu",
            body = "Ada pertanyaan lanjutan untuk \"${prompt.trim().take(60)}\". Ketuk untuk menjawab."
        )
    }

    private fun canNotify(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun send(title: String, body: String) {
        ensureChannel()
        if (!canNotify()) return

        val intent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            appContext,
            NOTIFICATION_ID,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.mascot_normal)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(appContext).notify(NOTIFICATION_ID, notification)
        }
    }

    companion object {
        const val CHANNEL_ID = "yap_build_status"
        const val CHANNEL_NAME = "Status Build APK"
        const val NOTIFICATION_ID = 2001
    }
}
