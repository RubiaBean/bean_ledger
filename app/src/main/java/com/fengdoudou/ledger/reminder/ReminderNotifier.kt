package com.fengdoudou.ledger.reminder

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.fengdoudou.ledger.MainActivity
import com.fengdoudou.ledger.R

object ReminderNotifier {
    const val CHANNEL_ID = "ledger_remind_v2"
    const val NOTIFICATION_ID = 7103
    const val EXTRA_OPEN_ADD = "open_add"

    fun show(context: Context, line: ReminderLine = ReminderCopy.forToday()) {
        ensureChannel(context)
        val open = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_ADD, true)
        }
        val pending = PendingIntent.getActivity(
            context,
            7102,
            open,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_ledger)
            .setLargeIcon(notificationAvatar(context))
            .setContentTitle(line.title)
            .setContentText(line.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(line.body))
            .setContentIntent(pending)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setColor(ContextCompat.getColor(context, R.color.notif_accent))
            .build()
        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        }
    }

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java)
        val existing = manager.getNotificationChannel(CHANNEL_ID)
        if (existing != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "记账提醒",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "当天还没记账时提醒你"
        }
        manager.createNotificationChannel(channel)
    }

    private fun notificationAvatar(context: Context): Bitmap {
        val options = BitmapFactory.Options().apply {
            inScaled = false
            inDensity = 0
            inTargetDensity = 0
        }
        val src = BitmapFactory.decodeResource(context.resources, R.drawable.notif_cover, options)
            ?: BitmapFactory.decodeResource(context.resources, R.drawable.brand_cover, options)
        val slotW = context.resources.getDimensionPixelSize(android.R.dimen.notification_large_icon_width)
            .coerceAtLeast(128)
        val slotH = context.resources.getDimensionPixelSize(android.R.dimen.notification_large_icon_height)
            .coerceAtLeast(128)
        // This notification shade draws the left icon taller than 1:1 and stretches
        // a square bitmap. Extra canvas height keeps the face from looking long.
        val width = maxOf(slotW, slotH)
        val height = (width * 1.18f).toInt()
        val out = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
            density = Bitmap.DENSITY_NONE
        }
        if (src == null) return out
        val crop = minOf(src.width, src.height)
        val sx = (src.width - crop) / 2
        val sy = (src.height - crop) / 2
        val top = (height - width) / 2
        val canvas = Canvas(out)
        if (src.width > 4 && src.height > 4) {
            canvas.drawColor(src.getPixel(4, 4))
        }
        canvas.drawBitmap(
            src,
            Rect(sx, sy, sx + crop, sy + crop),
            Rect(0, top, width, top + width),
            Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG),
        )
        return out
    }
}
