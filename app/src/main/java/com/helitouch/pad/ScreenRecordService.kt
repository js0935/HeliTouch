// 禾秝軟體開發團隊 代碼:js0935
package com.helitouch.pad

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Point
import android.graphics.Rect
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.MediaRecorder
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.MediaStore
import android.util.Log
import android.view.WindowManager
import android.widget.Toast
import java.io.File

/**
 * 螢幕錄影前景服務（MediaProjection + MediaRecorder，H.264 MP4，無音軌）。
 * 由 RecordRequestActivity 取得使用者同意後啟動；停止時把影片存到 Movies/HeliTouch。
 */
class ScreenRecordService : Service() {

    private var projection: MediaProjection? = null
    private var projectionCallback: MediaProjection.Callback? = null
    private var recorder: MediaRecorder? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var outputFile: File? = null
    private var finalizing = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, "HeliTouch 錄影", NotificationManager.IMPORTANCE_LOW)
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> stopSelf()
            ACTION_START -> {
                startForegroundCompat()
                if (!recording) startRecording(intent)
            }
            else -> {
                startForegroundCompat()
                stopSelf()
            }
        }
        return START_NOT_STICKY
    }

    private fun say(msg: String) {
        val h = PadHostHolder.current
        if (h != null) h.toast(msg) else Toast.makeText(applicationContext, msg, Toast.LENGTH_SHORT).show()
    }

    private fun startRecording(intent: Intent) {
        val code = intent.getIntExtra(EXTRA_RESULT_CODE, Activity.RESULT_CANCELED)
        val data: Intent? = if (Build.VERSION.SDK_INT >= 33) {
            intent.getParcelableExtra(EXTRA_RESULT_DATA, Intent::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(EXTRA_RESULT_DATA)
        }
        if (code != Activity.RESULT_OK || data == null) {
            Log.w(TAG, "record: missing consent")
            stopSelf()
            return
        }
        var rec: MediaRecorder? = null
        try {
            val mpm = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            val mp = mpm.getMediaProjection(code, data) ?: error("getMediaProjection returned null")
            projection = mp
            val cb = object : MediaProjection.Callback() {
                override fun onStop() {
                    Log.d(TAG, "projection stopped by system")
                    if (recording) {
                        finishRecording(publish = true)
                        stopSelf()
                    }
                }
            }
            projectionCallback = cb
            mp.registerCallback(cb, Handler(Looper.getMainLooper()))
            val (vw, vh) = captureSize()
            val dir = getExternalFilesDir(null) ?: filesDir
            val f = File(dir, "rec_${System.currentTimeMillis()}.mp4")
            outputFile = f
            rec = if (Build.VERSION.SDK_INT >= 31) MediaRecorder(this) else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            rec.setVideoSource(MediaRecorder.VideoSource.SURFACE)
            rec.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            rec.setVideoEncoder(MediaRecorder.VideoEncoder.H264)
            rec.setVideoSize(vw, vh)
            rec.setVideoFrameRate(30)
            rec.setVideoEncodingBitRate(6_000_000)
            rec.setOutputFile(f.absolutePath)
            rec.prepare()
            val vd = mp.createVirtualDisplay(
                "HeliTouchRec", vw, vh, resources.displayMetrics.densityDpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, rec.surface, null, null
            )
            rec.start()
            virtualDisplay = vd
            recorder = rec
            recording = true
            startForegroundCompat()
            Log.d(TAG, "recording started ${vw}x${vh} -> ${f.absolutePath}")
            say(tr(applicationContext, "開始螢幕錄影", "Screen recording started", "开始屏幕录制"))
        } catch (t: Throwable) {
            Log.e(TAG, "start recording failed", t)
            ErrorReporter.record(applicationContext, "screen_record", "start failed: ${t.javaClass.simpleName}: ${t.message}")
            try { rec?.reset() } catch (_: Throwable) {}
            try { rec?.release() } catch (_: Throwable) {}
            recorder = null
            finishRecording(publish = false)
            say(tr(applicationContext, "螢幕錄影啟動失敗", "Could not start screen recording", "屏幕录制启动失败"))
            stopSelf()
        }
    }

    private fun captureSize(): Pair<Int, Int> {
        val wm = getSystemService(WINDOW_SERVICE) as WindowManager
        val b = if (Build.VERSION.SDK_INT >= 30) {
            wm.currentWindowMetrics.bounds
        } else {
            val p = Point()
            @Suppress("DEPRECATION")
            wm.defaultDisplay.getRealSize(p)
            Rect(0, 0, p.x, p.y)
        }
        var w = b.width()
        var h = b.height()
        val max = 1280
        if (maxOf(w, h) > max) {
            val s = max.toFloat() / maxOf(w, h)
            w = (w * s).toInt()
            h = (h * s).toInt()
        }
        w = (w and 1.inv()).coerceAtLeast(2)
        h = (h and 1.inv()).coerceAtLeast(2)
        return w to h
    }

    private fun startForegroundCompat() {
        val stop = PendingIntent.getService(
            this, 2,
            Intent(this, ScreenRecordService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val n: Notification = Notification.Builder(this, CHANNEL)
            .setContentTitle(tr(this, "HeliTouch 錄影中", "HeliTouch recording", "HeliTouch 录制中"))
            .setContentText(tr(this, "點「停止」結束並儲存", "Tap Stop to finish and save", "点“停止”结束并保存"))
            .setSmallIcon(android.R.drawable.ic_menu_camera)
            .setOngoing(true)
            .addAction(android.R.drawable.ic_media_pause, tr(this, "停止", "Stop", "停止"), stop)
            .build()
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
        } else {
            startForeground(NOTIF_ID, n)
        }
    }

    private fun finishRecording(publish: Boolean) {
        if (finalizing) return
        finalizing = true
        val wasRecording = recording
        recording = false
        val rec = recorder
        recorder = null
        val p = projection
        projection = null
        val cb = projectionCallback
        projectionCallback = null
        var stopOk = true
        if (rec != null) {
            try { rec.stop() } catch (t: Throwable) { stopOk = false; Log.w(TAG, "recorder.stop", t) }
            try { rec.reset() } catch (_: Throwable) {}
            try { rec.release() } catch (_: Throwable) {}
        }
        try { virtualDisplay?.release() } catch (_: Throwable) {}
        virtualDisplay = null
        if (p != null) {
            try { if (cb != null) p.unregisterCallback(cb) } catch (_: Throwable) {}
            try { p.stop() } catch (_: Throwable) {}
        }
        val f = outputFile
        outputFile = null
        finalizing = false
        if (f != null) {
            val len = f.length()
            Log.d(TAG, "recording finished wasRecording=$wasRecording stopOk=$stopOk size=$len publish=$publish")
            if (publish && wasRecording && stopOk && len > 0) publishVideo(f) else f.delete()
        }
    }

    private fun publishVideo(file: File) {
        val name = "heli_rec_${System.currentTimeMillis()}.mp4"
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                val values = ContentValues().apply {
                    put(MediaStore.Video.Media.DISPLAY_NAME, name)
                    put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                    put(MediaStore.Video.Media.RELATIVE_PATH, Environment.DIRECTORY_MOVIES + "/HeliTouch")
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                }
                val uri = contentResolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                if (uri != null) {
                    contentResolver.openOutputStream(uri)?.use { out ->
                        file.inputStream().use { it.copyTo(out) }
                    }
                    values.clear()
                    values.put(MediaStore.Video.Media.IS_PENDING, 0)
                    contentResolver.update(uri, values, null, null)
                    file.delete()
                    Log.d(TAG, "recording saved $uri")
                    say(tr(applicationContext, "已儲存螢幕錄影到 Movies/HeliTouch", "Recording saved to Movies/HeliTouch", "已保存屏幕录制到 Movies/HeliTouch"))
                    return
                }
            }
        } catch (t: Throwable) {
            Log.e(TAG, "publish failed", t)
        }
        // 失敗時影片仍留在 App 專屬資料夾
        say(tr(applicationContext, "錄影已儲存到 App 專屬資料夾", "Recording kept in app-specific storage", "录制已保存到应用专属文件夹"))
    }

    override fun onDestroy() {
        finishRecording(publish = true)
        stopForeground(STOP_FOREGROUND_REMOVE)
        Log.d(TAG, "screen record service destroyed")
        super.onDestroy()
    }

    companion object {
        private const val TAG = "HeliTouch"
        const val ACTION_START = "com.helitouch.pad.RECORD_START"
        const val ACTION_STOP = "com.helitouch.pad.RECORD_STOP"
        const val EXTRA_RESULT_CODE = "result_code"
        const val EXTRA_RESULT_DATA = "result_data"
        private const val CHANNEL = "heli_record"
        private const val NOTIF_ID = 2

        @Volatile
        var recording = false

        /** 螢幕錄影開關：錄影中→停止；否則開啟系統同意畫面 */
        fun toggle(ctx: Context) {
            if (recording) {
                ctx.stopService(Intent(ctx, ScreenRecordService::class.java))
            } else {
                ctx.startActivity(
                    Intent(ctx, RecordRequestActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        }
    }
}
