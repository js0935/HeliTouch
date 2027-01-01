package com.helitouch.pad

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.ContentValues
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Path
import android.graphics.Rect
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import android.view.Display
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import androidx.annotation.RequiresApi

class QuickAccessService : AccessibilityService() {

    private var host: PadHost? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        Log.d(TAG, "a11y connected")
        ActionExecutor.a11y = this

        // 用無障礙服務自己的 WindowManager + TYPE_ACCESSIBILITY_OVERLAY 掛懸浮球，不需要懸浮窗權限
        if (PadHostHolder.current == null) {
            val wm = getSystemService(WINDOW_SERVICE) as WindowManager
            val h = PadHost(this, wm, WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY)
            if (h.attach()) {
                host = h
                PadHostHolder.current = h
            }
        }
    }

    override fun onUnbind(intent: Intent?): Boolean {
        Log.d(TAG, "a11y UNBOUND")
        ActionExecutor.a11y = null
        releaseHost()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        Log.d(TAG, "a11y destroyed")
        ActionExecutor.a11y = null
        releaseHost()
        super.onDestroy()
    }

    private fun releaseHost() {
        val h = host ?: return
        if (PadHostHolder.current === h) PadHostHolder.current = null
        h.detach()
        host = null
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}

    override fun onInterrupt() {}

    /**
     * 模擬「選擇鍵 / 中鍵 / OK」：
     * 1) 找目前輸入焦點節點 → 往上找可點擊祖先 → ACTION_CLICK
     * 2) 找不到可點擊祖先就對焦點中心補一個手勢點擊
     * 3) 完全沒有焦點就回傳 false
     */
    fun performSelect(): Boolean {
        val root = rootInActiveWindow ?: return false

        val focused = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
            ?: root.findFocus(AccessibilityNodeInfo.FOCUS_ACCESSIBILITY)
            ?: firstClickable(root)

        if (focused != null) {
            var n: AccessibilityNodeInfo? = focused
            while (n != null) {
                if (n.isClickable && n.isEnabled && n.isVisibleToUser) {
                    return n.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                }
                n = n.parent
            }
            val r = Rect()
            focused.getBoundsInScreen(r)
            if (!r.isEmpty) {
                val p = Path().apply { moveTo(r.exactCenterX(), r.exactCenterY()) }
                dispatchGesture(
                    GestureDescription.Builder()
                        .addStroke(GestureDescription.StrokeDescription(p, 0, 60))
                        .build(),
                    null,
                    null
                )
                return true
            }
        }
        return false
    }

    private fun firstClickable(root: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        val q = ArrayDeque<AccessibilityNodeInfo>()
        q.add(root)
        while (q.isNotEmpty()) {
            val n = q.removeFirst()
            if (n.isClickable && n.isEnabled && n.isVisibleToUser) return n
            for (i in 0 until n.childCount) {
                n.getChild(i)?.let { q.add(it) }
            }
        }
        return null
    }

    fun captureScreenshot() {
        if (Build.VERSION.SDK_INT < 30) {
            PadHostHolder.current?.toast("截圖需要 Android 11 以上")
            return
        }
        if (Build.VERSION.SDK_INT < 29) {
            PadHostHolder.current?.toast("儲存截圖需要 Android 10 以上")
            return
        }
        doCapture()
    }

    @RequiresApi(Build.VERSION_CODES.R)
    private fun doCapture() {
        takeScreenshot(
            Display.DEFAULT_DISPLAY,
            mainExecutor,
            object : TakeScreenshotCallback {
                override fun onSuccess(result: ScreenshotResult) {
                    val bmp = Bitmap.wrapHardwareBuffer(result.hardwareBuffer, result.colorSpace)
                        ?.copy(Bitmap.Config.ARGB_8888, false)
                    result.hardwareBuffer.close()
                    if (bmp != null) saveBitmap(bmp)
                }

                override fun onFailure(errorCode: Int) {
                    Log.w(TAG, "screenshot failed: $errorCode")
                }
            }
        )
    }

    private fun saveBitmap(bmp: Bitmap) {
        val name = "heli_${System.currentTimeMillis()}.png"
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, name)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(
                MediaStore.Images.Media.RELATIVE_PATH,
                Environment.DIRECTORY_PICTURES + "/HeliTouch"
            )
        }
        val uri = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
        if (uri == null) {
            Log.w(TAG, "screenshot insert failed")
            return
        }
        contentResolver.openOutputStream(uri)?.use { out ->
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        Log.d(TAG, "screenshot saved $uri")
    }

    companion object {
        private const val TAG = "HeliTouch"
    }
}
