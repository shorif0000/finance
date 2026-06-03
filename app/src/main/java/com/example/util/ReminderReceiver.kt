package com.example.util

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R
import com.example.data.pref.SettingsManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Calendar

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val type = intent.getStringExtra("REMINDER_TYPE") ?: "DAILY_EXPENSE"
        Log.d("ReminderReceiver", "Alarm onReceive running for type: $type")
        
        val settings = SettingsManager(context)
        
        CoroutineScope(Dispatchers.IO).launch {
            when (type) {
                "DAILY_EXPENSE" -> {
                    if (settings.notifyExpense.first()) {
                        showNotification(
                            context = context,
                            notificationId = 101,
                            title = "আজকের খরচ যোগ করেছেন কি? 💸",
                            text = "শুভ সন্ধ্যা! আর্থিক শৃঙ্খলা বজায় রাখতে দৈনিক এক্সপ্রেস খুলে আজকে হওয়া খরচগুলো ঝটপট লিখে রাখুন।"
                        )
                    }
                }
                "WEEKLY_SAVINGS" -> {
                    if (settings.notifySavings.first()) {
                        showNotification(
                            context = context,
                            notificationId = 102,
                            title = "সঞ্চয় লক্ষ্যের পথে এগিয়ে যান! 🎯",
                            text = "আপনার তৈরি করা সঞ্চয় লক্ষ্যগুলো কি মনে আছে? আজই কিছু টাকা জমিয়ে লক্ষ্য পূরণের কাছাকাছি যান।"
                        )
                    }
                }
                "PENDING_DEBTS" -> {
                    if (settings.notifyDebt.first()) {
                        showNotification(
                            context = context,
                            notificationId = 103,
                            title = "বকেয়া দেনা-পাওনা চেক করুন ⏳",
                            text = "কোন দেনা বা পাওনা কি এখনো পরিশোধ করা বাকি রয়ে গেছে? অমীমাংসিত হিসাবগুলো আজই মিটিয়ে ফেলুন।"
                        )
                    }
                }
            }
        }
    }

    private fun showNotification(context: Context, notificationId: Int, title: String, text: String) {
        createNotificationChannel(context)
        
        val mainIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            mainIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Built-in standard notification styling
        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm) // Safe fallback icon
            .setContentTitle(title)
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)

        try {
            // Using NotificationManagerCompat
            val notificationManager = NotificationManagerCompat.from(context)
            notificationManager.notify(notificationId, builder.build())
        } catch (e: SecurityException) {
            Log.e("ReminderReceiver", "Permission POST_NOTIFICATIONS missing on Android 13+: ${e.message}")
        }
    }

    companion object {
        const val CHANNEL_ID = "dainik_express_alerts"
        const val CHANNEL_NAME = "দৈনিক এক্সপ্রেস রিমাইন্ডার"

        private fun createNotificationChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val importance = NotificationManager.IMPORTANCE_DEFAULT
                val channel = NotificationChannel(CHANNEL_ID, CHANNEL_NAME, importance).apply {
                    description = "দৈনিক এক্সপ্রেস হিসাব সংরক্ষণের জন্য রিমাইন্ডার অ্যালার্ট"
                }
                val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                notificationManager.createNotificationChannel(channel)
            }
        }

        // Schedule Daily 8 PM Reminder
        fun scheduleDailyReminder(context: Context) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, ReminderReceiver::class.java).apply {
                putExtra("REMINDER_TYPE", "DAILY_EXPENSE")
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                201,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val calendar = Calendar.getInstance().apply {
                timeInMillis = System.currentTimeMillis()
                set(Calendar.HOUR_OF_DAY, 20) // 8 PM
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                // If 8 PM is already passed today, shift to tomorrow
                if (before(Calendar.getInstance())) {
                    add(Calendar.DAY_OF_YEAR, 1)
                }
            }

            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, calendar.timeInMillis, pendingIntent)
                } else {
                    alarmManager.set(AlarmManager.RTC_WAKEUP, calendar.timeInMillis, pendingIntent)
                }
                Log.d("ReminderReceiver", "Daily 8 PM expense reminder scheduled!")
            } catch (e: SecurityException) {
                Log.e("ReminderReceiver", "Cannot schedule exact alarm: ${e.message}")
            }
        }

        // Schedule Weekly Savings Reminder
        fun scheduleWeeklyReminder(context: Context) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, ReminderReceiver::class.java).apply {
                putExtra("REMINDER_TYPE", "WEEKLY_SAVINGS")
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                202,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val calendar = Calendar.getInstance().apply {
                timeInMillis = System.currentTimeMillis()
                add(Calendar.DAY_OF_WEEK, 7) // Every 7 days
                set(Calendar.HOUR_OF_DAY, 11) // 11 AM
                set(Calendar.MINUTE, 0)
            }

            alarmManager.set(AlarmManager.RTC_WAKEUP, calendar.timeInMillis, pendingIntent)
            Log.d("ReminderReceiver", "Weekly savings progress tracker scheduled!")
        }

        // Schedule Pending Debts check
        fun schedulePendingDebtsReminder(context: Context) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, ReminderReceiver::class.java).apply {
                putExtra("REMINDER_TYPE", "PENDING_DEBTS")
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                203,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val calendar = Calendar.getInstance().apply {
                timeInMillis = System.currentTimeMillis()
                add(Calendar.DAY_OF_WEEK, 3) // Every 3 days
                set(Calendar.HOUR_OF_DAY, 17) // 5 PM
                set(Calendar.MINUTE, 0)
            }

            alarmManager.set(AlarmManager.RTC_WAKEUP, calendar.timeInMillis, pendingIntent)
            Log.d("ReminderReceiver", "Pending debts reminder scheduled!")
        }
    }
}
