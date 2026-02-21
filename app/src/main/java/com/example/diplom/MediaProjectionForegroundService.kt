package com.example.diplom

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.CompletableDeferred

class MediaProjectionForegroundService : Service() {

    companion object {
        private const val CHANNEL_ID = "MediaProjectionChannel"
        private const val NOTIFICATION_ID = 1001
        private const val TAG = "ЛОГ 10"

        // 🔥 Deferred для синхронизации готовности сервиса
        private var serviceReadyDeferred: CompletableDeferred<Unit>? = null

        /**
         * Запускает сервис и возвращает Deferred, который завершится,
         * когда сервис вызовет startForeground()
         */
        fun startServiceAndWait(context: Context): CompletableDeferred<Unit> {
            serviceReadyDeferred = CompletableDeferred()
            val intent = Intent(context, MediaProjectionForegroundService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
            return serviceReadyDeferred!!
        }

        fun stopService(context: Context) {
            val intent = Intent(context, MediaProjectionForegroundService::class.java)
            context.stopService(intent)
            serviceReadyDeferred = null
        }

        /** Вызывается из сервиса при успешном старте */
        internal fun onServiceReady() {
            serviceReadyDeferred?.complete(Unit)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "MediaProjectionForegroundService: onCreate")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.d(TAG, "MediaProjectionForegroundService: onStartCommand")

        createNotificationChannel()
        val notification = createNotification()
        startForeground(NOTIFICATION_ID, notification)
        Log.d(TAG, "MediaProjectionForegroundService: startForeground выполнен")

        // 🔥 Сигнализируем, что сервис готов
        onServiceReady()

        return START_NOT_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        Log.d(TAG, "MediaProjectionForegroundService: onDestroy")
        serviceReadyDeferred?.cancel()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Запись экрана",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Сервис записи экрана для дактильной азбуки"
                lockscreenVisibility = Notification.VISIBILITY_PRIVATE
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    private fun createNotification(): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Запись экрана")
            .setContentText("Идёт запись жеста дактильной азбуки")
            .setSmallIcon(android.R.drawable.ic_menu_camera)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .build()
    }
}