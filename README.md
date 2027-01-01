# HeliTouch

Android 螢幕懸浮五向按鈕：一顆半透明小圓圈浮在所有 App 之上，**點一下＝返回**、**左右上下滑＝自訂動作**，不需 root。

- 懸浮鈕極簡：**只有一個圓圈**，不畫箭頭、不顯示文字；收起後變成貼邊的小圓點
- 向下滑**快捷面板**：底部彈出一整排 **7 個圖示按鈕**（Wi‑Fi／藍牙／靜音／音量+／長亮／截圖／設定）
- 五個方向都能在設定頁改綁 19 種動作，外觀（大小／透明度）即時套用

- 語言：Kotlin
- minSdk 26 / targetSdk 35
- UI：Jetpack Compose（設定頁）＋ 自繪 `View`（懸浮圓圈與快捷面板圖示）
- 授權：MIT

---

## 功能特色

### 五向手勢（預設）

| 手勢 | 預設動作 | 說明 |
|---|---|---|
| 點擊（中心） | **返回** | 全域返回鍵 |
| 向右滑 | **選擇鍵** | 模擬 DPAD 中鍵／OK：點擊目前焦點元件 |
| 向上滑 | **收起懸浮鈕** | 縮成邊緣小點，點一下還原 |
| 向左滑 | **首頁** | 全域 Home |
| 向下滑 | **快捷面板** | 底部彈出一整排 7 個圖示按鈕：Wi‑Fi／藍牙／靜音／音量+／長亮／截圖／設定 |
| 長按 | 開啟設定頁 | 任何時候長按球都可以回到設定 |

五個方向都可以在設定頁自由改綁下列任一動作。

### 下滑快捷面板（圖示列）

在懸浮圓圈上**向下滑**，畫面底部中央會彈出一排 7 個圖示（無文字），點一下即執行並自動收起：

| 圖示 | 動作 | 說明 |
|---|---|---|
| Wi‑Fi 扇形 | Wi‑Fi 面板 | 開系統 Wi‑Fi 面板（Android 10+） |
| 藍牙符號 | 藍牙面板 | 開藍牙設定頁 |
| 喇叭＋× | 靜音切換 | 靜音／正常切換（需勿擾模式存取權） |
| 喇叭＋聲波 | 音量 + | 媒體音量 +1 |
| 眼睛 | 螢幕長亮 | 切換 `FLAG_KEEP_SCREEN_ON`，開著時不自動熄屏 |
| 四角取景框＋圓點 | 截圖 | 截圖存到 `Pictures/HeliTouch`（Android 11+） |
| 三條滑桿 | 系統設定 | 開系統設定首頁 |

- 點面板外、再下滑一次、或 6 秒逾時 → 面板自動收起
- 收起懸浮鈕或服務結束時也會一併關閉面板
- 每格最寬 56dp，窄螢幕自動縮小並置中，左右各留 12dp 邊距
- 面板視窗與懸浮球同一型別（`TYPE_ACCESSIBILITY_OVERLAY`），不會搶焦點

### 可選動作（19 種）

| 分類 | 動作 |
|---|---|
| 全域 | 返回、首頁、最近任務、選擇鍵、通知欄、快捷設定、鎖屏、截圖 |
| 懸浮球 | 收起懸浮鈕、螢幕長亮、快捷面板 |
| 系統 | 音量 +／−、靜音切換、亮度 +／− |
| 面板 | 藍牙、Wi-Fi、系統設定 |

### 設定頁

- 五個方向的動作下拉選單，每個方向附「測」按鈕可立即試
- 球大小（56–140 dp）、透明度（0.3–1.0）滑桿，**即時套用**不用重啟
- 重置位置
- 「啟動懸浮球」會啟動前景服務保活；「停止」會關閉前景服務並移除通知（無障礙仍開著時懸浮球照常顯示）
- 五項即時診斷（懸浮窗權限、無障礙設定值、無障礙實例、前景服務、通知權限）

---

## 快速上手

1. 安裝 APK（或從原始碼建置，見下方「建置」）後開啟 **HeliTouch**
2. 點「**無障礙設定**」→ 找到 **HeliTouch** → 開啟（必要）
3. 回到 App 點「**啟動懸浮球**」，並允許通知權限（Android 13+）
4. 畫面上會出現一顆半透明圓圈：**拖曳**可移動位置，**點一下＝返回**，**左右上下滑**執行對應動作，**長按**開啟設定頁
5. 想到修改動作或外觀：長按圓圈，或在 App 內調整

---

## 截圖

| 主畫面：只有一個圓圈 | 下滑快捷面板：7 個圖示 |
|---|---|
| ![主畫面](docs/screenshots/01_home_pad.png) | ![快捷面板](docs/screenshots/05_quick_panel.png) |

| 設定頁（診斷＋權限） | 五向動作設定 |
|---|---|
| ![設定頁](docs/screenshots/02_settings_top.png) | ![五向](docs/screenshots/03_settings_directions.png) |

| 收起狀態：貼邊小圓點 |
|---|
| ![收起](docs/screenshots/04_collapsed.png) |

---

## 系統需求與權限

| 權限 | 用途 | 必要性 |
|---|---|---|
| 無障礙服務（`QuickAccessService`） | 全域動作（返回／首頁／選擇鍵／鎖屏／截圖） | **必要** |
| 通知（Android 13+） | 前景服務通知 | 必要 |
| 顯示在其他應用程式上層 | 沒有無障礙時的備援路徑 | 可選 |
| 勿擾模式存取權 | 靜音切換 | 只在使用「靜音切換」時需要 |
| 修改系統設定 | 亮度調整 | 只在使用「亮度 ±」時需要 |

> **重點**：無障礙服務開著的時候，懸浮球是用 `TYPE_ACCESSIBILITY_OVERLAY` 掛上去的，**不需要**「顯示在其他應用程式上層」權限。只有無障礙沒開時才會退回 `TYPE_APPLICATION_OVERLAY`。

### 開啟無障礙服務

1. 開啟 App → 點「無障礙設定」
2. 找到 **HeliTouch** → 開啟
3. 若為側載 APK 且 Android 13+：先到「設定 → 應用程式 → 特殊應用程式存取權」放行「受限制的設定」，服務才會出現在清單

---

## 建置

```bash
git clone https://github.com/js0935/HeliTouch.git
cd HeliTouch
./gradlew assembleDebug
```

- 需要 JDK 17+、Android SDK Platform 35
- 或直接用 Android Studio 開啟此資料夾同步

產物：`app/build/outputs/apk/debug/app-debug.apk`

---

## 專案結構

```
app/src/main/java/com/helitouch/pad/
├─ Action.kt               Direction / PadAction / ActionExecutor
├─ Prefs.kt                五向映射與外觀設定的 SharedPreferences 存取
├─ PadView.kt              自繪懸浮圓圈（只有圓圈；五向判定、收起小點、長按）
├─ QuickPanelView.kt       下滑快捷面板（7 個自繪圖示：Wi-Fi／藍牙／靜音／音量+／長亮／截圖／設定）
├─ PadHost.kt              懸浮球視窗宿主（加視窗／拖曳／長亮／大小／透明度）
├─ QuickAccessService.kt   無障礙服務：全域動作、performSelect、截圖
├─ OverlayService.kt       前景服務（保活＋無障礙關閉時的備援）
├─ Panels.kt               藍牙 / Wi-Fi 面板
├─ SystemControls.kt       靜音 / 音量 / 亮度
├─ Diagnostics.kt          五項即時診斷
└─ MainActivity.kt         Compose 設定頁
```

### 架構重點

- **`PadHost`** 把「加視窗／拖曳／收起／長亮／大小／透明度／快捷面板」收成一個類別，由 `PadHostHolder.current` 持有唯一實例。
- **`QuickAccessService.onServiceConnected()`** 用自己的 `WindowManager` ＋ `TYPE_ACCESSIBILITY_OVERLAY` 掛球，因此免懸浮窗權限。
- **`OverlayService`** 只負責前景通知與保活；只有在無障礙沒開、且有懸浮窗權限時才用 `TYPE_APPLICATION_OVERLAY` 補上；停止時會一併移除前景通知。
- **`ActionExecutor`** 是唯一的動作派發點，每個動作都有 log。

---

## 除錯

```powershell
# 看 HeliTouch 的 log
adb logcat -s HeliTouch:V

# 確認懸浮球視窗與型別（ACCESSIBILITY_OVERLAY / APPLICATION_OVERLAY）
adb shell dumpsys window windows | findstr "helitouch"
```

### 一鍵驗證腳本

`tools/verify_on_emulator.ps1` 會：啟動 AVD → 安裝 → 驗證「免權限 a11y 路徑」→ 驗證「無 a11y 備援路徑」→ 跑手勢冒煙測試（返回、選擇鍵、收起）。

```powershell
powershell -ExecutionPolicy Bypass -File tools\verify_on_emulator.ps1
```

---

## 已知限制

- 系統敏感畫面（設定中的權限頁等）會把非系統懸浮窗強制隱藏，這是 Android 12+ 的行為，回到一般畫面即恢復。
- `am force-stop` 會把無障礙服務從 `ENABLED_ACCESSIBILITY_SERVICES` 清掉，需重新開啟。
- 截圖需要 Android 11+（API 30）。
- 鎖屏需要 Android 9+（API 28）。
- 靜音切換需要使用者手動授予「勿擾模式存取權」。
- 亮度調整需要使用者手動授予「修改系統設定」權限。

---

## 授權

[MIT](LICENSE)
