package com.phoneuse.app

import android.app.Notification
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import com.phoneuse.i18n.tr
import com.phoneuse.notify.AppScreen
import com.phoneuse.notify.Notifier
import com.phoneuse.notify.Tap

/**
 * Keeps the process (and with it the accessibility binding) out of the background limits while a task runs.
 * Started and stopped with AgentRunner.running; the notification is the silent "running task" one, and the
 * run's own progress notification still carries Stop.
 */
class RunForegroundService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val notification = Notifier.builder(this, Notifier.Channel.PROGRESS)
            .setContentTitle(tr("Running a task", "작업을 실행하는 중", "正在执行任务"))
            .setContentText(tr("Accessibility stays on until it ends", "끝날 때까지 접근성을 유지해요", "任务结束前保持无障碍连接"))
            .setCategory(Notification.CATEGORY_SERVICE)
            .setContentIntent(Notifier.open(this, Tap.Screen(AppScreen.HOME)))
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        stopForeground(STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }

    companion object {
        private const val NOTIFICATION_ID = 4101

        fun start(context: Context) {
            try {
                context.startForegroundService(Intent(context, RunForegroundService::class.java))
            } catch (e: Exception) {
                // Android 12+ refuses a start from the background (a routine firing with the app closed). The
                // run still works, only without the foreground protection.
                Log.w("PhoneUse", "foreground service start refused: ${e.javaClass.simpleName}")
            }
        }

        fun stop(context: Context) = context.stopService(Intent(context, RunForegroundService::class.java))
    }
}
