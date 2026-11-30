package com.focusreminders.alert

import android.content.Context
import android.media.RingtoneManager
import android.net.Uri
import com.focusreminders.R

object AlertSounds {
    fun defaultAlarmUri(): Uri =
        RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

    /** `null` or blank = Auto (system default alarm). */
    fun playbackUri(context: Context, storedUri: String?): Uri {
        if (storedUri.isNullOrBlank()) return defaultAlarmUri()
        return Uri.parse(storedUri)
    }

    fun displayLabel(context: Context, storedUri: String?): String {
        if (storedUri.isNullOrBlank()) {
            return context.getString(R.string.alert_sound_auto)
        }
        val ringtone = RingtoneManager.getRingtone(context, Uri.parse(storedUri))
        return ringtone?.getTitle(context) ?: context.getString(R.string.alert_sound_custom)
    }
}