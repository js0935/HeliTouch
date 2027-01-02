// 禾秝軟體開發團隊 代碼:js0935
package com.helitouch.pad

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Path
import android.graphics.Rect
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.MediaStore
import android.provider.Settings
import android.util.Log
import android.view.Display
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat

class QuickAccessService : AccessibilityService() {

    private var host: PadHost? = null
    private var receiverRegistered = false
    private var imeVisible = false
    private var imeTop = 0
    private val mainHandler = Handler(Looper.getMainLooper())

    private var lastLockHide: Boolean? = null
    private var lockRecheckScheduled = false

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            Log.d(TAG, "screen broadcast ${intent?.action}")
            refreshLockState()
        }
    }

    /** 隱藏期間每秒重查一次鎖屏狀態，避免 OEM 沒送 USER_PRESENT 或事件漏收時卡在隱藏 */
    private val lockRecheck = object : Runnable {
        override fun run() {
            lockRecheckScheduled = false
            refreshLockState()
        }
    }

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
        registerScreenReceiver()
        refreshLockState()
        mainHandler.postDelayed({
            detectForeground()
            updateIme()
        }, 400L)
    }

    /** 服務連線時的主動式前景偵測（之後靠視窗事件更新） */
    private fun detectForeground() {
        try {
            val app = windows.firstOrNull { it.type == AccessibilityWindowInfo.TYPE_APPLICATION && it.isActive }
                ?: windows.firstOrNull { it.type == AccessibilityWindowInfo.TYPE_APPLICATION }
            val pkg = app?.root?.packageName?.toString()
            if (!pkg.isNullOrEmpty()) {
                Log.d(TAG, "initial foreground pkg=$pkg")
                updateForeground(pkg, "")
            }
        } catch (t: Throwable) {
            Log.w(TAG, "detectForeground failed", t)
        }
    }

    override fun onUnbind(intent: Intent?): Boolean {
        Log.d(TAG, "a11y UNBOUND")
        ActionExecutor.a11y = null
        mainHandler.removeCallbacks(lockRecheck)
        unregisterScreenReceiver()
        releaseHost()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        Log.d(TAG, "a11y destroyed")
        ActionExecutor.a11y = null
        mainHandler.removeCallbacks(lockRecheck)
        unregisterScreenReceiver()
        releaseHost()
        super.onDestroy()
    }

    private fun releaseHost() {
        val h = host ?: return
        if (PadHostHolder.current === h) PadHostHolder.current = null
        h.detach()
        host = null
    }

    /* ---------- 螢幕鎖定／關閉時自動隱藏 ---------- */

    private fun registerScreenReceiver() {
        if (receiverRegistered) return
        val f = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        try {
            // 系統廣播（SCREEN_ON/OFF、USER_PRESENT）在 Android 14+ 用 NOT_EXPORTED 可能收不到 USER_PRESENT，
            // 這些都是 protected broadcast，用 EXPORTED 才穩定收到解鎖事件。
            ContextCompat.registerReceiver(this, screenReceiver, f, ContextCompat.RECEIVER_EXPORTED)
            receiverRegistered = true
        } catch (t: Throwable) {
            Log.e(TAG, "registerReceiver failed", t)
        }
    }

    private fun unregisterScreenReceiver() {
        if (!receiverRegistered) return
        receiverRegistered = false
        try {
            unregisterReceiver(screenReceiver)
        } catch (_: Throwable) {
        }
    }

    private fun refreshLockState() {
        val km = getSystemService(KEYGUARD_SERVICE) as KeyguardManager
        val pm = getSystemService(POWER_SERVICE) as PowerManager
        val interactive = pm.isInteractive
        val keyguard = km.isKeyguardLocked
        val hide = (!interactive || keyguard) && Prefs.hideOnLock(this)
        if (lastLockHide != hide) {
            lastLockHide = hide
            Log.d(TAG, "lockState interactive=$interactive keyguard=$keyguard hide=$hide")
        }
        host?.setLockedHidden(hide)
        if (hide) {
            if (!lockRecheckScheduled) {
                lockRecheckScheduled = true
                mainHandler.postDelayed(lockRecheck, 1000L)
            }
        } else {
            mainHandler.removeCallbacks(lockRecheck)
            lockRecheckScheduled = false
        }
    }

    /* ---------- 前景 App 追蹤與鍵盤讓位 ---------- */

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        when (event.eventType) {
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> {
                // 解鎖時不一定收得到 USER_PRESENT；視窗事件也順便重查鎖屏狀態
                refreshLockState()
                updateForeground(event.packageName?.toString(), event.className?.toString() ?: "")
                if (imeVisible) updateIme()
            }
            AccessibilityEvent.TYPE_WINDOWS_CHANGED -> {
                refreshLockState()
                updateIme()
            }
        }
    }

    private fun updateForeground(pkg: String?, cls: String) {
        if (pkg.isNullOrEmpty()) return
        if (pkg == "com.android.systemui") return
        val imePkg = Settings.Secure.getString(
            contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD
        )?.substringBefore('/')
        if (pkg == imePkg) return
        if (pkg == packageName) {
            // 快捷面板、徑向選單等功能表視窗也會送出自己的視窗事件；
            // 只有設定頁在前景時才把自己當成前景 App。
            val main = AppState.mainVisible || cls.contains("MainActivity")
            if (!main) {
                Log.d(TAG, "ignore own overlay event cls=$cls")
                return
            }
        }
        host?.onForegroundPackage(pkg)
    }

    private fun updateIme() {
        var imeTopFound = 0
        var visible = false
        try {
            val r = Rect()
            for (w in windows) {
                if (w.type != AccessibilityWindowInfo.TYPE_INPUT_METHOD) continue
                w.getBoundsInScreen(r)
                if (r.width() > 0 && r.height() > 0) {
                    visible = true
                    imeTopFound = r.top
                    break
                }
            }
        } catch (t: Throwable) {
            Log.w(TAG, "windows failed", t)
        }
        val top = imeTopFound
        if (visible != imeVisible || (visible && top != imeTop)) {
            imeVisible = visible
            imeTop = top
            Log.d(TAG, "ime changed visible=$visible top=$top")
            host?.onImeChanged(visible, top)
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        host?.onConfigurationChanged()
    }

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
            PadHostHolder.current?.toast(
                tr(this, "截圖需要 Android 11 以上", "Screenshot needs Android 11+", "截图需要 Android 11 以上")
            )
            return
        }
        // 先收起快捷面板／徑向選單並隱藏懸浮球，等畫面更新後再截圖，避免把功能列錄進截圖
        val host = PadHostHolder.current
        val wasVisible = host?.hideForScreenshot() ?: false
        mainHandler.postDelayed({ doCapture(wasVisible) }, 300L)
    }

    @RequiresApi(Build.VERSION_CODES.R)
    private fun doCapture(wasVisible: Boolean) {
        takeScreenshot(
            Display.DEFAULT_DISPLAY,
            mainExecutor,
            object : TakeScreenshotCallback {
                override fun onSuccess(result: ScreenshotResult) {
                    val bmp = Bitmap.wrapHardwareBuffer(result.hardwareBuffer, result.colorSpace)
                        ?.copy(Bitmap.Config.ARGB_8888, false)
                    result.hardwareBuffer.close()
                    if (bmp != null) saveBitmap(bmp)
                    PadHostHolder.current?.restoreAfterScreenshot(wasVisible)
                }

                override fun onFailure(errorCode: Int) {
                    Log.w(TAG, "screenshot failed: $errorCode")
                    ErrorReporter.record(applicationContext, "screenshot", "takeScreenshot failed code=$errorCode")
                    PadHostHolder.current?.restoreAfterScreenshot(wasVisible)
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
