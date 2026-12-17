package com.crabby.studio.data.mcp

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.crabby.studio.MainActivity
import com.crabby.studio.R

/**
 * Android Foreground Service that keeps Crabby's MCP JSON-RPC 2.0 server alive
 * when the user switches to Claude, Gemini, ChatGPT, or locks the screen.
 */
class McpForegroundService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            CrabbyMcpRuntime.stop()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        val port = intent?.getIntExtra(EXTRA_PORT, 3842) ?: 3842
        val token = intent?.getStringExtra(EXTRA_TOKEN).orEmpty()

        ensureChannel()
        val notification = buildNotification(port)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        val started = CrabbyMcpRuntime.start(applicationContext, port, token)
        if (started.isFailure) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        return START_STICKY
    }

    override fun onDestroy() {
        CrabbyMcpRuntime.stop()
        super.onDestroy()
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Crabby MCP Server",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Keeps Crabby Studio MCP connectors active in the background"
                setShowBadge(false)
            }
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(port: Int): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, McpForegroundService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPending = PendingIntent.getService(
            this,
            1,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Crabby MCP Server Online")
            .setContentText("Port $port • Ready for Claude, Gemini & ChatGPT")
            .setOngoing(true)
            .setContentIntent(openPending)
            .addAction(0, "Stop Server", stopPending)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "crabby_mcp_channel"
        private const val NOTIFICATION_ID = 3842
        private const val ACTION_STOP = "com.crabby.studio.action.STOP_MCP"
        private const val EXTRA_PORT = "extra_port"
        private const val EXTRA_TOKEN = "extra_token"

        fun startService(context: Context, port: Int, token: String) {
            val intent = Intent(context, McpForegroundService::class.java).apply {
                putExtra(EXTRA_PORT, port)
                putExtra(EXTRA_TOKEN, token)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun stopService(context: Context) {
            val intent = Intent(context, McpForegroundService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }
}
