package com.helitouch.pad

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.net.Uri
import android.provider.Settings
import android.util.Log

object SystemControls {
    private const val TAG = "HeliTouch"

    fun toggleMute(ctx: Context) {
        val am = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        try {
            val before = am.ringerMode
            val target =
                if (before == AudioManager.RINGER_MODE_NORMAL) {
                    AudioManager.RINGER_MODE_SILENT
                } else {
                    AudioManager.RINGER_MODE_NORMAL
                }
            am.ringerMode = target
            Log.d(TAG, "MUTE_TOGGLE ringerMode $before -> ${am.ringerMode}")
        } catch (e: SecurityException) {
            Log.e(TAG, "MUTE_TOGGLE denied (need ACCESS_NOTIFICATION_POLICY)", e)
            ctx.startActivity(
                Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    fun volume(ctx: Context, delta: Int) {
        val am = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        am.adjustStreamVolume(
            AudioManager.STREAM_MUSIC,
            if (delta > 0) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER,
            AudioManager.FLAG_SHOW_UI
        )
        Log.d(TAG, "VOLUME delta=$delta -> ${am.getStreamVolume(AudioManager.STREAM_MUSIC)}")
    }

    fun brightness(ctx: Context, delta: Int) {
        if (!Settings.System.canWrite(ctx)) {
            Log.e(TAG, "BRIGHTNESS denied (need WRITE_SETTINGS)")
            ctx.startActivity(
                Intent(
                    Settings.ACTION_MANAGE_WRITE_SETTINGS,
                    Uri.parse("package:${ctx.packageName}")
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            return
        }
        val cur = Settings.System.getInt(
            ctx.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 128
        )
        val next = (cur + delta).coerceIn(0, 255)
        Settings.System.putInt(ctx.contentResolver, Settings.System.SCREEN_BRIGHTNESS, next)
        Log.d(TAG, "BRIGHTNESS $cur -> $next")
    }
}
