package com.oneunited.textguard

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Telephony
import androidx.core.app.NotificationCompat
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

private const val ANALYSE_URL = "https://ca-oneunited.com/smishing/api/analyse.php"

private const val CHANNEL_ID = "textguard_scan_results"
private val executor = Executors.newSingleThreadExecutor()

class SmsReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return

        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        if (messages.isNullOrEmpty()) return

        val fullBody = messages.joinToString(separator = "") { it.messageBody ?: "" }
        if (fullBody.isBlank()) return

        val pendingResult = goAsync()
        executor.execute {
            try {
                val result = callAnalyseApi(fullBody)
                showResultNotification(context, result, fullBody)
            } catch (e: Exception) {
                // Fail silently — a network hiccup shouldn't crash SMS handling.
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun callAnalyseApi(message: String): JSONObject {
        val url = URL(ANALYSE_URL)
        val conn = url.openConnection() as HttpURLConnection
        conn.requestMethod = "POST"
        conn.setRequestProperty("Content-Type", "application/json")
        conn.doOutput = true
        conn.connectTimeout = 15000
        conn.readTimeout = 20000

        val body = JSONObject().put("message", message).toString()
        OutputStreamWriter(conn.outputStream).use { it.write(body) }

        val responseText = conn.inputStream.bufferedReader().use { it.readText() }
        return JSONObject(responseText)
    }

    private fun showResultNotification(context: Context, result: JSONObject, originalMessage: String) {
        val verdict     = result.optString("verdict", "safe")
        val title       = result.optString("title", "Message checked")
        val explanation = result.optString("explanation", "")

        createChannelIfNeeded(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("notif_verdict", verdict)
            putExtra("notif_title", title)
            putExtra("notif_explanation", explanation)
            putExtra("notif_message", originalMessage)
        }
        val pendingFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            System.currentTimeMillis().toInt(),
            openIntent,
            pendingFlags
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle("TextGuard: ${verdict.replaceFirstChar { it.uppercase() }}")
            .setContentText("$title — $explanation")
            .setStyle(NotificationCompat.BigTextStyle().bigText("$title — $explanation"))
            .setPriority(
                if (verdict == "dangerous") NotificationCompat.PRIORITY_HIGH
                else NotificationCompat.PRIORITY_DEFAULT
            )
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(System.currentTimeMillis().toInt(), notification)
    }

    private fun createChannelIfNeeded(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "SMS scan results",
                    NotificationManager.IMPORTANCE_HIGH
                )
                channel.description = "Shows the verdict after TextGuard checks an incoming SMS."
                nm.createNotificationChannel(channel)
            }
        }
    }
}
