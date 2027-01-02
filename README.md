# HeliTouch

[![Downloads](https://img.shields.io/github/downloads/js0935/HeliTouch/total?label=downloads&logo=github)](docs/downloads.md)
[![Release](https://img.shields.io/github/v/release/js0935/HeliTouch?label=release&logo=github)](https://github.com/js0935/HeliTouch/releases/latest)
[![Android CI](https://github.com/js0935/HeliTouch/actions/workflows/android.yml/badge.svg)](https://github.com/js0935/HeliTouch/actions/workflows/android.yml)

Android 螢幕懸浮五向按鈕：一顆半透明小圓圈浮在所有 App 之上，**點一下＝返回**、**左右上下滑＝自訂動作**，不需 root。

> 開發與維護：**禾秝軟體開發團隊**　代碼:js0935

- 懸浮鈕極簡：**只有一個圓圈**，不畫箭頭、不顯示文字；收起後變成貼邊的小圓點
- **7 種觸發**：五向＋長按＋雙擊（雙擊預設關閉，不延遲單擊返回）
- **31 種動作**：全域操作、手電筒、媒體控制、自動旋轉／亮度、螢幕錄影、分割畫面、電源選單、開啟指定 App…全部可在設定頁改綁
- **下滑快捷面板**：純圖示列，可自訂 1–9 個按鈕、排序、逾時 2–15 秒、頂部／底部位置
- **徑向選單**：最多 6 個捷徑，按住圓圈拖向目標放開即執行，中央顯示目前選取的動作名稱
- **顏色可自訂**：10 個預設色票＋色相／飽和度／亮度滑桿，圓圈、收起小點、快捷面板、徑向選單同步變色
- **App 情境規則**：可為個別 App 覆寫任一種觸發動作；也可在指定 App 中自動隱藏懸浮球
- **體驗細節**：鍵盤彈出自動上移、鎖屏隱藏、直向／橫向分開記憶位置、靠邊吸附、安全區避讓、觸覺回饋（關／標準／強）
- **介面**：主題（跟隨系統／淺色／深色）、語言（繁體中文／English／简体中文）、JSON 備份與還原
- **檢查更新**：設定頁直接向 GitHub Releases 查詢最新版本，一鍵下載並安裝新 APK
- **設定介面**：Material 3 卡片式設計、漸層標題與版本資訊、系統狀態一鍵修復、分段選擇器、自繪動作圖示與統一藍色系（含深色主題）
- **問題回報**：閃退自動留下裝置資訊與堆疊，功能失敗（截圖／閃光燈／錄影／無障礙）留下最近錯誤，設定頁一鍵開啟預填的 GitHub Issue

- 語言：Kotlin
- minSdk 26 / targetSdk 35
- UI：Jetpack Compose（設定頁）＋ 自繪 `View`（懸浮圓圈、快捷面板、徑向選單）
- 授權：MIT

---

## 功能特色

### 7 種觸發（預設）

| 觸發 | 預設動作 | 說明 |
|---|---|---|
| 點擊（中心） | **返回** | 全域返回鍵 |
| 向右滑 | **選擇鍵** | 模擬 DPAD 中鍵／OK：點擊目前焦點元件 |
| 向上滑 | **收起懸浮鈕** | 縮成邊緣小點，點一下還原 |
| 向左滑 | **首頁** | 全域 Home |
| 向下滑 | **快捷面板** | 彈出一整排純圖示按鈕 |
| 長按 | **HeliTouch 設定** | 開啟設定頁；可改成「徑向選單」或其他動作 |
| 雙擊 | **無** | 預設關閉（不延遲單擊返回）；改成任一動作或「徑向選單」即可啟用 |

七種觸發都能在設定頁改綁下列任一動作，並附「測」按鈕可立即試。雙擊啟用後，單擊會延遲約 0.3 秒以分辨雙擊。

### 下滑快捷面板（純圖示列）

- 可自由增減、排序，**最多 9 項**，所有動作都有對應的自繪圖示
- 預設 7 項：Wi‑Fi 面板、藍牙面板、靜音切換、音量 +、螢幕長亮、截圖、系統設定
- 顯示位置可選**底部／頂部**，逾時可調 **2–15 秒**（預設 6 秒）
- 點面板外、再下滑一次、收起懸浮鈕或逾時 → 自動收起
- 面板為純圖示；**長按圖示**會顯示該動作的名稱
- 面板底色跟隨圓圈顏色（90% 不透明）；圖示顏色自動選白或深色（依底色亮度）
- 每格最寬 56dp，窄螢幕或項目多時自動縮小並置滿一排

### 徑向選單

- 最多 **6 項**，預設：返回、首頁、最近任務、截圖、手電筒、快捷面板
- 把長按或雙擊設為「徑向選單」後：按住圓圈不放 → 環狀選單展開 → 拖向目標圖示放開即執行；拖回中心附近放開取消
- 由任一動作開啟時為可觸控全螢幕模式：直接點圖示或拖曳選取
- 選取時中央會顯示該動作的名稱，並有觸覺回饋
- 環的中心會自動夾在安全區內：懸浮球靠邊時選單不會超出畫面
- 底色與圖示跟隨圓圈顏色

### 外觀、主題與語言

- **球大小**：56–140 dp
- **透明度**：0.3–1.0
- **圓圈顏色**：10 個一鍵色票（石墨灰、白、紅、橘、黃、綠、青、藍、紫、桃紅）＋「色相／飽和度／亮度」HSV 滑桿，同步顯示 HEX 色碼與目前顏色預覽
- 改色即時套用：懸浮圓圈、收起小點、快捷面板、徑向選單（底色與圖示對比色）一起變
- **主題**：跟隨系統／淺色／深色
- **語言**：繁體中文（預設）／English／简体中文；設定頁、動作名稱、提示與診斷全部跟著切換
- **觸覺回饋**：關／標準／強

### 自動化與手勢

- **鍵盤彈出時自動上移**：偵測輸入法視窗，把懸浮球移到鍵盤上方；鍵盤收起後回到原位
- **鎖屏時隱藏懸浮球**：螢幕關閉或鎖屏時隱藏，解鎖後恢復
- **在指定 App 中自動隱藏**：可多選 App，進入這些 App 時懸浮球隱藏且不可點
- **拖曳後吸附左右邊緣**：放開後以動畫吸附到最近的左右邊緣（可關閉）
- **直向／橫向分開記憶位置**：轉向後各自記住自己的位置
- **安全區避讓**：位置會避開狀態列、導覽列與瀏海（`WindowInsets`／`currentWindowMetrics`）

### App 情境規則

- 為個別 App 覆寫任一種觸發動作（例如在閱讀 App 把「向右滑」改成音量 +）
- 未覆寫的觸發沿用全域設定；規則以目前前景 App 即時套用
- 前景 App 由無障礙服務的視窗事件追蹤（忽略系統列、輸入法與自己的懸浮視窗）

### 備份與還原

- 所有設定（外觀、7 種觸發、面板與徑向選單項目、自動化、App 規則）可**匯出成 JSON 檔**
- 換機或重裝後匯入即可還原；檔案透過系統文件選擇器（SAF）存取，不需儲存權限
- JSON 保留型別（布林／整數／長整數／浮點／字串／字串集合），匯入採整份取代

### 可選動作（31 種）

| 分類 | 動作 |
|---|---|
| 全域 | 返回、首頁、最近任務、選擇鍵、通知欄、快捷設定、鎖屏、截圖、分割畫面、電源選單 |
| 懸浮球 | 收起懸浮鈕、螢幕長亮、快捷面板、徑向選單 |
| 系統 | 音量 +／−、靜音切換、亮度 +／−、手電筒、播放／暫停、下一首、上一首、自動旋轉切換、自動亮度切換、藍牙面板、Wi‑Fi 面板 |
| App／設定 | 開啟 App（可挑目標 App）、系統設定、HeliTouch 設定 |
| 錄影 | 螢幕錄影 |

- 分割畫面、電源選單需要 Android 12+；鎖屏需要 Android 9+；截圖需要 Android 11+
- 截圖前會先收起快捷面板／徑向選單並暫時隱藏懸浮球，等畫面更新後才擷取，截圖完成後自動還原懸浮球（截圖不含功能列與懸浮球）
- 手電筒使用 `CameraManager.setTorchMode`，**不需要相機權限**，並會同步系統實際開關狀態
- 媒體控制使用 `AudioManager.dispatchMediaKeyEvent`（播放／暫停、下一首、上一首）
- 自動旋轉／自動亮度／亮度 ± 需要「修改系統設定」權限
- 靜音切換需要「勿擾模式存取權」

### 螢幕錄影

- 由任一觸發或快捷面板啟動：先顯示系統螢幕錄影同意畫面，同意後開始錄影
- 使用 `MediaProjection` ＋ `MediaRecorder`（H.264／MP4，無音軌），長邊上限 1280
- 前景服務（型別 `mediaProjection`）＋ 常駐通知，通知上有「停止」按鈕
- 停止後儲存到 `Movies/HeliTouch/`（MediaStore，Android 10+）；失敗時留在 App 專屬資料夾
- 注意：錄影會連懸浮球與選單一起錄進去

### 檢查更新

- 設定頁「檢查更新」按鈕會向 GitHub Releases API（`repos/js0935/HeliTouch/releases/latest`）查詢最新版本
- 顯示目前版本、最新版本與 Release 說明，以語意版本比對是否更新
- 有新版本時按「下載並安裝」：
  - 下載最新 APK 到 App 專屬 Download 資料夾並顯示進度
  - 透過 FileProvider 交給系統安裝畫面（Android 8+ 需允許 HeliTouch「安裝未知應用程式」，會自動引導到設定頁）
  - 覆蓋安裝即可保留所有設定
- 也可直接開啟 GitHub Release 頁面手動下載

### 問題回報

- 遇到裝置不相容、功能異常或 App 閃退時，可在設定頁「問題回報」一鍵開啟 GitHub Issue
- **閃退紀錄**：全域例外處理器會把時間、執行緒、裝置資訊與完整堆疊存到 App 內部檔案；下次開啟設定頁會顯示「上次發生閃退」，按「回報閃退到 GitHub」預填 Issue（含堆疊），按「清除」可移除
- **最近錯誤**：截圖失敗、裝置無閃光燈、手電筒不可用、螢幕錄影啟動失敗、無障礙未連線等情況會自動記錄，可一鍵回報或清除
- **一般回報**：「回報問題到 GitHub」會帶入 App 版本、裝置型號、Android 版本、ABI、語系、主題／語言與權限狀態，並提供重現步驟與預期／實際結果範本
- 以瀏覽器開啟 `https://github.com/js0935/HeliTouch/issues/new` 並預填標題、內容與 `bug` 標籤；**不會自動上傳任何資料**，送出前可再編輯，App 內不存放任何 GitHub Token

### 設定頁

- 七項即時診斷（懸浮窗權限、無障礙設定值、無障礙連線、懸浮球服務、通知權限、修改系統設定、勿擾模式存取權），全部以目前語言顯示
- 檢查更新（目前版本／最新版本／下載進度／安裝）
- 一鍵前往各權限頁面、啟動／停止前景服務、重置位置
- 外觀與語言、7 種觸發（各附「測」）、開啟 App 的目標 App 選擇器
- 快捷面板與徑向選單清單編輯器（新增／排序／刪除，達上限提示）
- 自動化開關、隱藏 App 選擇器、觸覺回饋
- App 情境規則編輯器（加入 App、逐一覆寫 7 種觸發）
- 備份／還原（SAF）
- 所有外觀、大小、透明度、顏色設定即時套用，不用重啟

---

## 快速上手

1. 安裝 APK（或從原始碼建置，見下方「建置」）後開啟 **HeliTouch**
2. 點「**無障礙設定**」→ 找到 **HeliTouch** → 開啟（必要）
3. 回到 App，視需要允許「**通知權限**」（Android 13+）、「**勿擾權限**」（要用靜音切換時）、「**修改系統設定**」（要用亮度／自動旋轉時）
4. 畫面上會出現一顆半透明圓圈：**拖曳**可移動位置（靠邊會吸附），**點一下＝返回**，**左右上下滑**執行對應動作，**長按**開啟設定頁（可改成徑向選單或其他動作）
5. 想修改動作、面板、顏色或語言：長按圓圈開啟設定頁，或在 App 內調整

> 只用無障礙服務就能掛懸浮球（`TYPE_ACCESSIBILITY_OVERLAY`），**不需要**「顯示在其他應用程式上層」權限；「啟動懸浮球」是額外的保活路徑，沒開也不影響使用。

---

## 截圖

| 主畫面：只有一個圓圈 | 設定頁：漸層標題＋系統狀態 |
|---|---|
| ![主畫面](docs/screenshots/01_home_pad.png) | ![設定頁](docs/screenshots/02_settings_top.png) |

| 7 種觸發動作 | 外觀與語言：主題／語言／顏色 |
|---|---|
| ![觸發動作](docs/screenshots/03_settings_directions.png) | ![顏色設定](docs/screenshots/06_color_settings.png) |

| 收起狀態：貼邊小圓點 | 下滑快捷面板：純圖示列 |
|---|---|
| ![收起](docs/screenshots/04_collapsed.png) | ![快捷面板](docs/screenshots/05_quick_panel.png) |

| 徑向選單：拖向目標放開執行 | 快捷面板設定：清單、時間、位置 |
|---|---|
| ![徑向選單](docs/screenshots/08_radial_menu.png) | ![快捷面板設定](docs/screenshots/09_settings_panel.png) |

| 徑向選單設定 | 自動化與手勢、App 情境規則、備份 |
|---|---|
| ![徑向選單設定](docs/screenshots/15_settings_radial.png) | ![自動化與備份](docs/screenshots/10_settings_automation.png) |

| App 情境規則、備份與還原、頁尾 | English 介面 |
|---|---|
| ![App 規則與備份](docs/screenshots/13_settings_profiles.png) | ![English](docs/screenshots/12_settings_english.png) |

| 鍵盤彈出時自動上移 |
|---|
| ![鍵盤讓位](docs/screenshots/11_ime_avoid.png) |

---

## 系統需求與權限

| 權限／項目 | 用途 | 必要性 |
|---|---|---|
| 無障礙服務（`QuickAccessService`） | 全域動作、選擇鍵、截圖、前景 App 追蹤、鍵盤偵測、螢幕鎖定偵測 | **必要** |
| 通知（Android 13+） | 螢幕錄影前景服務通知 | 使用錄影時必要 |
| 顯示在其他應用程式上層 | 沒有無障礙時的備援路徑 | 可選 |
| 勿擾模式存取權 | 靜音切換 | 只在使用「靜音切換」時需要 |
| 修改系統設定 | 亮度 ±、自動旋轉、自動亮度 | 只在使用這些動作時需要 |
| 螢幕錄影同意 | 每次開始錄影時由系統詢問 | 錄影時必要 |
| 手電筒 | `CameraManager.setTorchMode` | 免權限 |
| 網際網路（INTERNET） | 檢查更新、下載新版本 APK | 使用「檢查更新」時需要 |
| 安裝未知應用程式（REQUEST_INSTALL_PACKAGES） | 下載後啟動系統安裝畫面 | 更新時由系統詢問 |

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

### 簽章 Release

在專案根目錄建立 `keystore.properties`（已列入 `.gitignore`）：

```properties
storeFile=keystore/helitouch.jks
storePassword=YOUR_STORE_PASSWORD
keyAlias=helitouch
keyPassword=YOUR_KEY_PASSWORD
```

```bash
./gradlew assembleRelease
```

產物：`app/build/outputs/apk/release/app-release.apk`（若無 `keystore.properties` 則為未簽章）

---

## 專案結構

```
app/src/main/java/com/helitouch/pad/
├─ Action.kt               PadAction（31 種動作）/ ActionExecutor / AppState
├─ Prefs.kt                Trigger、動作映射、App 覆寫、外觀、選項、面板／徑向清單、JSON 備份
├─ Tr.kt                   三語字串與動作／觸發名稱
├─ Icons.kt                所有動作的共用自繪圖示
├─ PadView.kt              懸浮圓圈（五向＋長按＋雙擊、收起小點、觸覺、徑向座標轉發）
├─ QuickPanelView.kt       下滑快捷面板（純圖示、長按提示、對比色）
├─ RadialMenuView.kt       徑向選單（安全區夾取、最近圖示選取、中央名稱）
├─ PadHost.kt              視窗宿主（拖曳吸附、直橫向位置、安全區、鍵盤讓位、鎖屏／App 隱藏、面板／徑向）
├─ QuickAccessService.kt   無障礙服務：全域動作、performSelect、截圖、前景 App、IME、鎖屏
├─ OverlayService.kt       前景服務（保活＋無障礙關閉時的備援）
├─ ScreenRecordService.kt  螢幕錄影前景服務（MediaProjection + MediaRecorder）
├─ RecordRequestActivity.kt 取得系統螢幕錄影同意
├─ SystemControls.kt       靜音／音量／亮度／手電筒／媒體鍵／自動旋轉／自動亮度
├─ Panels.kt               藍牙 / Wi-Fi 面板
├─ Diagnostics.kt          七項即時診斷
├─ Updater.kt              GitHub Releases 檢查更新、下載 APK、FileProvider 安裝
├─ ErrorReporter.kt        HeliTouchApp 全域閃退處理、錯誤紀錄、GitHub Issue 預填網址
├─ MainActivity.kt         Compose 設定頁
├─ SettingsSections.kt     設定頁各區塊（外觀、觸發、面板、徑向、自動化、規則、備份）
├─ SettingsComponents.kt   共用元件（下拉選單、開關、清單編輯器）
└─ AppPicker.kt            App 選擇器與背景載入
```

### 架構重點

- **`PadHost`** 把「加視窗／拖曳／收起／長亮／大小／透明度／顏色／快捷面板／徑向選單／位置記憶／安全區／鍵盤讓位／自動隱藏」收成一個類別，由 `PadHostHolder.current` 持有唯一實例，並監聽 `SharedPreferences` 讓外觀設定即時套用。
- **`QuickAccessService.onServiceConnected()`** 用自己的 `WindowManager` ＋ `TYPE_ACCESSIBILITY_OVERLAY` 掛球，因此免懸浮窗權限。
- **`QuickAccessService`** 也負責前景 App 追蹤（`TYPE_WINDOW_STATE_CHANGED`）、輸入法視窗偵測（`TYPE_WINDOWS_CHANGED` ＋ `windows`）、螢幕鎖定廣播。
- **`Prefs`** 是唯一設定來源：`Trigger` × `PadAction`、`profile_<pkg>_<Trigger>` 覆寫、`panel_items`／`radial_items`、JSON 匯入匯出。
- **`ActionExecutor`** 是唯一的動作派發點，每個動作都有 log。
- **`ScreenRecordService`** 由 `RecordRequestActivity` 取得同意後以 `mediaProjection` 型別前景服務啟動，停止時寫入 MediaStore。

---

## 除錯

```powershell
# 看 HeliTouch 的 log
adb logcat -s HeliTouch:V

# 確認懸浮球視窗與型別（ACCESSIBILITY_OVERLAY / APPLICATION_OVERLAY）
adb shell dumpsys window windows | findstr "helitouch"

# 看目前設定（debug build）
adb shell run-as com.helitouch.pad cat shared_prefs/pad.xml
```

### Debug 測試入口（僅 debug build）

```powershell
# 直接執行某個動作（不經手勢），例如 VOL_UP / RADIAL_MENU / SCREEN_RECORD
adb shell am start -n com.helitouch.pad/.MainActivity -d "heli://test/VOL_UP"
```

### 下載統計腳本

`tools/download_stats.py` 會向 GitHub Releases API 取得每個 APK 的下載次數，更新 `docs/downloads.md`、`docs/downloads.json`、`docs/downloads_history.csv`。設定環境變數 `GITHUB_TOKEN` 可避免 API 速率限制。

### 一鍵驗證腳本

`tools/verify_on_emulator.ps1` 會：啟動 AVD → 安裝 → 驗證「免權限 a11y 路徑」→ 驗證「無 a11y 備援路徑」→ 跑手勢冒煙測試（返回、選擇鍵、收起）。

```powershell
powershell -ExecutionPolicy Bypass -File tools\verify_on_emulator.ps1
```

---

## 已知限制

- 系統敏感畫面（設定中的權限頁等）會把非系統懸浮窗強制隱藏，這是 Android 12+ 的行為，回到一般畫面即恢復。
- `am force-stop` 會把無障礙服務從 `ENABLED_ACCESSIBILITY_SERVICES` 清掉，需重新開啟。
- 截圖需要 Android 11+（API 30）；鎖屏需要 Android 9+（API 28）；分割畫面／電源選單需要 Android 12+（API 31）。
- 螢幕錄影每次開始都需要系統同意；Android 14+ 可在同意畫面選擇「整個螢幕」或「單一應用程式」。錄影會包含懸浮球。
- 靜音切換需要手動授予「勿擾模式存取權」；亮度／自動旋轉／自動亮度需要「修改系統設定」權限。
- 隱藏 App 與情境規則以套件名比對，部分 App 的子活動可能使用不同套件名（例如 Google 設定的搜尋頁）。
- 備份檔僅包含 HeliTouch 的設定，不含系統權限授予狀態。

---

## 下載統計

- README 頂部徽章（shields.io）即時顯示全部 Release 的**總下載次數**
- 完整表格（各版本／APK 檔案／下載次數／每日成長）：[docs/downloads.md](docs/downloads.md)
- 機器可讀資料：[docs/downloads.json](docs/downloads.json)；每日總數快照：[docs/downloads_history.csv](docs/downloads_history.csv)
- 由 `.github/workflows/download-stats.yml` 於**每天 UTC 00:17**、**發佈新 Release** 及手動觸發時執行 `tools/download_stats.py` 自動更新並提交
- 也可隨時在本機查詢：

```powershell
python tools\download_stats.py
# 或直接看 GitHub API
gh api "repos/js0935/HeliTouch/releases?per_page=100"
```

## 版本紀錄

見 [CHANGELOG.md](CHANGELOG.md)。目前版本：**v0.8.0**。

---

## 授權

[MIT](LICENSE)

---

禾秝軟體開發團隊 代碼:js0935
