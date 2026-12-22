package com.imtrinity94.pitch.data

import android.Manifest
import android.app.AlarmManager
import android.app.AppOpsManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.RingtoneManager
import android.os.Build
import android.os.Process
import androidx.core.content.ContextCompat
import com.imtrinity94.pitch.MainActivity
import com.imtrinity94.pitch.R

/** Small readings of the phone. Each simply returns nothing when it isn't allowed. */
object Phone {
    fun usageAllowed(c: Context): Boolean = runCatching {
        @Suppress("DEPRECATION")
        c.getSystemService(AppOpsManager::class.java).checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), c.packageName) == AppOpsManager.MODE_ALLOWED
    }.getOrDefault(false)

    fun earbuds(c: Context): Boolean = runCatching {
        c.getSystemService(AudioManager::class.java).getDevices(AudioManager.GET_DEVICES_OUTPUTS).any {
            it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP || it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES || it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                it.type == AudioDeviceInfo.TYPE_USB_HEADSET || it.type == 26 // Bluetooth LE headset
        }
    }.getOrDefault(false)

    /** The next alarm set in any clock app, or 0. */
    fun nextAlarm(c: Context): Long = runCatching { c.getSystemService(AlarmManager::class.java).nextAlarmClock?.triggerTime }.getOrNull() ?: 0L

    fun mayNotify(c: Context) = Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(c, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    private fun timer(c: Context) = PendingIntent.getBroadcast(c, 1, Intent(c, TimerDone::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    /** Not setAlarmClock: that would show up as the phone's next alarm. */
    fun startTimer(c: Context, end: Long) {
        val a = c.getSystemService(AlarmManager::class.java)
        val exact = Build.VERSION.SDK_INT < 31 || a.canScheduleExactAlarms()
        if (!exact || runCatching { a.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, end, timer(c)) }.isFailure) a.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, end, timer(c))
    }
    fun stopTimer(c: Context) = c.getSystemService(AlarmManager::class.java).cancel(timer(c))
}

/** The countdown ended, whether or not home is showing. */
class TimerDone : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent?) {
        Store(c).timerEnd = 0
        val n = c.getSystemService(NotificationManager::class.java)
        val sound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM) ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        n.createNotificationChannel(NotificationChannel("timer", "Timer", NotificationManager.IMPORTANCE_HIGH).apply {
            setSound(sound, AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
            enableVibration(true)
        })
        val open = PendingIntent.getActivity(c, 2, Intent(c, MainActivity::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val note = Notification.Builder(c, "timer").setSmallIcon(R.drawable.ic_timer).setContentTitle("Time is up").setContentText("Tap or swipe away to stop the sound")
            .setCategory(Notification.CATEGORY_ALARM).setContentIntent(open).setAutoCancel(true).setTimeoutAfter(120_000).build()
        note.flags = note.flags or Notification.FLAG_INSISTENT
        runCatching { n.notify(1, note) }
    }
}
