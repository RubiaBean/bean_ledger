package com.fengdoudou.zdm.reminder

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.fengdoudou.zdm.R
import com.fengdoudou.zdm.data.WatchSummary
import com.fengdoudou.zdm.util.toYuanLabel

object ReminderNotifier {
    private const val CHANNEL_ID = "zdm_price"
    private const val DAILY_ID = 8103

    fun showDaily(
        context: Context,
        summary: WatchSummary,
        expiring: List<String> = emptyList(),
        protects: List<String> = emptyList(),
    ) {
        val couponLine = if (expiring.isEmpty()) "" else "。券快到期：${expiring.take(2).joinToString("、")}"
        val protectLine = if (protects.isEmpty()) "" else "。价保可申请：${protects.take(2).joinToString("、")}"
        val extra = couponLine + protectLine
        val (title, body) = when {
            protects.isNotEmpty() -> "有商品可以申请价保" to protects.take(3).joinToString("、") + couponLine
            summary.hitCount > 0 -> "有商品到目标价了" to buildString {
                append("${summary.hitCount} 个关注已经到价")
                if (summary.hitNames.isNotEmpty()) {
                    append("：")
                    append(summary.hitNames.take(2).joinToString("、"))
                }
                if (summary.waitingCount > 0) append("。还有 ${summary.waitingCount} 个在等")
                append(extra)
            }
            summary.watching > 0 -> "看看关注的价格" to "${summary.waitingCount} 个商品还没到目标价，有空去各平台对一下$extra"
            expiring.isNotEmpty() -> "有券快到期" to expiring.take(3).joinToString("、")
            else -> "记一笔今天看到的价格" to "看到好价或券，随手记下来"
        }
        notify(context, DAILY_ID, title, body)
    }

    fun showHit(context: Context, productName: String, priceCents: Long, targetCents: Long) {
        notify(
            context,
            (productName.hashCode() and 0xffff) + 20_000,
            "$productName 到价了",
            "到手 ${priceCents.toYuanLabel()}，目标 ${targetCents.toYuanLabel()}",
        )
    }

    private fun notify(context: Context, id: Int, title: String, body: String) {
        ensureChannel(context)
        val open = (context.packageManager.getLaunchIntentForPackage(context.packageName) ?: Intent()).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pending = PendingIntent.getActivity(
            context,
            id,
            open,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_deal)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(pending)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        runCatching { NotificationManagerCompat.from(context).notify(id, notification) }
    }

    private fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java)
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "好价提醒", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "目标价到了，或每天提醒你去对一下关注的价格"
            },
        )
    }
}
