// 禾秝軟體開發團隊 代碼:js0935
package com.helitouch.pad

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat

/** 透明 Activity：向系統要螢幕錄影同意，取得結果後交給 ScreenRecordService */
class RecordRequestActivity : ComponentActivity() {

    private val launcher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == Activity.RESULT_OK && res.data != null) {
            val i = Intent(this, ScreenRecordService::class.java)
                .setAction(ScreenRecordService.ACTION_START)
                .putExtra(ScreenRecordService.EXTRA_RESULT_CODE, res.resultCode)
                .putExtra(ScreenRecordService.EXTRA_RESULT_DATA, res.data)
            try {
                ContextCompat.startForegroundService(this, i)
            } catch (t: Throwable) {
                Log.e("HeliTouch", "start record service failed", t)
                Toast.makeText(this, tr(this, "無法啟動螢幕錄影", "Could not start screen recording", "无法启动屏幕录制"), Toast.LENGTH_SHORT).show()
            }
        } else {
            Toast.makeText(this, tr(this, "已取消螢幕錄影", "Screen recording cancelled", "已取消屏幕录制"), Toast.LENGTH_SHORT).show()
        }
        finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState != null) return
        try {
            val mpm = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            launcher.launch(mpm.createScreenCaptureIntent())
        } catch (t: Throwable) {
            Log.e("HeliTouch", "createScreenCaptureIntent failed", t)
            finish()
        }
    }
}
