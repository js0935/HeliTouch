# 禾秝軟體開發團隊 代碼:js0935
# HeliTouch emulator verification (new flow)
#   A) a11y only  -> TYPE_ACCESSIBILITY_OVERLAY (no SYSTEM_ALERT_WINDOW needed)
#   B) no a11y    -> OverlayService falls back to TYPE_APPLICATION_OVERLAY
#   C) gesture smoke test
# usage: powershell -ExecutionPolicy Bypass -File tools\verify_on_emulator.ps1
$ErrorActionPreference = "Continue"

$AVD  = "heliobd35"
$S    = "emulator-5556"
$P    = "com.helitouch.pad"
$A11Y = "$P/$P.QuickAccessService"
$APK  = "D:\HeliTouch\app\build\outputs\apk\debug\app-debug.apk"
$EMU  = Join-Path $env:ANDROID_HOME "emulator\emulator.exe"

function Say($m) { Write-Host "[$(Get-Date -Format HH:mm:ss)] $m" }
function Adb { adb -s $S @args 2>&1 }

function Wait-Boot {
    $deadline = (Get-Date).AddMinutes(12)
    while ((Get-Date) -lt $deadline) {
        Start-Sleep -Seconds 10
        $dev = (adb devices) -match "$S\s+device"
        if ($dev) {
            $b = (Adb shell getprop sys.boot_completed) -replace "`r", ""
            if ($b -eq "1") { return $true }
        }
    }
    return $false
}

function Get-PadWindow {
    $out = Adb shell dumpsys window windows
    ($out | Select-String -Pattern "mAttrs=\{\((\d+),(\d+)\)\((\d+)x(\d+)\).*ty=(ACCESSIBILITY|APPLICATION)_OVERLAY") |
        ForEach-Object { $_.Line.Trim() } | Select-Object -First 1
}

function Start-App {
    Adb shell am start -n "$P/.MainActivity" | Out-Null
    Start-Sleep -Seconds 8
}

function Enable-A11y {
    # 注意：force-stop 之後系統會把服務記成 Crashed services，直接 put 不會重新 bind，
    # 要先 delete + 關閉再開一次。
    Adb shell settings delete secure enabled_accessibility_services | Out-Null
    Adb shell settings put secure accessibility_enabled 0 | Out-Null
    Start-Sleep -Seconds 2
    Adb shell settings put secure enabled_accessibility_services $A11Y | Out-Null
    Adb shell settings put secure accessibility_enabled 1 | Out-Null
}

function Disable-A11y {
    Adb shell settings delete secure enabled_accessibility_services | Out-Null
    Adb shell settings put secure accessibility_enabled 0 | Out-Null
}

# ---------- 0. emulator ----------
# 注意：adb daemon 剛重啟時 devices 可能一時回空，先 start-server 再判斷，
# 不要一看到空清單就 kill 模擬器（之前就是這樣誤殺的）。
adb start-server | Out-Null
Start-Sleep -Seconds 3

$qemu = Get-Process -Name "qemu-system-*" -ErrorAction SilentlyContinue
if ($qemu) {
    Say "emulator process alive, waiting for boot"
    if (-not (Wait-Boot)) {
        Say "existing emulator not ready in 12min, killing it"
        Adb emu kill | Out-Null
        $qemu | ForEach-Object { try { $_.Kill() } catch {} }
        Start-Sleep -Seconds 5
        $qemu = $null
    }
}

if (-not $qemu) {
    Say "start $AVD (headless, cold boot)"
    Start-Process -FilePath $EMU -ArgumentList @(
        "-avd", $AVD, "-no-window", "-no-snapshot", "-no-audio",
        "-no-boot-anim", "-gpu", "swiftshader_indirect"
    ) -WindowStyle Hidden
    if (-not (Wait-Boot)) { Say "BOOT TIMEOUT"; exit 1 }
    Start-Sleep -Seconds 15
}
Say "emulator ready"

# ---------- 1. install ----------
Say "install apk"
Adb install -r $APK | Select-Object -Last 1

# ---------- 2. PATH A: no overlay permission ----------
Say "=== PATH A: a11y only, SYSTEM_ALERT_WINDOW = deny ==="
Adb shell am force-stop $P | Out-Null
Start-Sleep -Seconds 3
Adb shell appops set $P SYSTEM_ALERT_WINDOW deny | Out-Null
Disable-A11y
Adb logcat -c | Out-Null
Start-App
Enable-A11y
Start-Sleep -Seconds 15
Say "logcat:"
Adb logcat -d | Select-String -Pattern "D HeliTouch|E HeliTouch" | Select-Object -Last 5 | ForEach-Object { $_.Line }
Say "window: $(Get-PadWindow)"

# ---------- 3. PATH B: fallback ----------
Say "=== PATH B: no a11y, SYSTEM_ALERT_WINDOW = allow ==="
Disable-A11y
Start-Sleep -Seconds 8
Adb shell appops set $P SYSTEM_ALERT_WINDOW allow | Out-Null
Adb logcat -c | Out-Null
Start-App
Adb shell am start -n "$P/.MainActivity" --ez autostart true | Out-Null
Start-Sleep -Seconds 15
Say "logcat:"
Adb logcat -d | Select-String -Pattern "D HeliTouch|E HeliTouch" | Select-Object -Last 5 | ForEach-Object { $_.Line }
Say "window: $(Get-PadWindow)"

# ---------- 4. PATH C: gesture smoke test ----------
Say "=== PATH C: gesture smoke test (a11y host) ==="
Adb shell am force-stop $P | Out-Null
Start-Sleep -Seconds 3
Disable-A11y
Start-App
Enable-A11y
Start-Sleep -Seconds 15
Adb shell input keyevent KEYCODE_HOME | Out-Null
Start-Sleep -Seconds 4

$w = Get-PadWindow
Say "pad window: $w"
if ($w -match '\((\d+),(\d+)\)\((\d+)x(\d+)\)') {
    $cx = [int]$Matches[1] + [int]([int]$Matches[3] / 2)
    $cy = [int]$Matches[2] + [int]([int]$Matches[4] / 2)
    Say "center = ($cx,$cy)"

    Adb logcat -c | Out-Null
    Adb shell input swipe $cx $cy $cx $cy 400 | Out-Null
    Start-Sleep -Seconds 3
    Adb shell input swipe $cx $cy ($cx + 260) $cy 220 | Out-Null
    Start-Sleep -Seconds 3
    Adb shell input swipe $cx $cy $cx ($cy - 260) 220 | Out-Null
    Start-Sleep -Seconds 4

    $w2 = Get-PadWindow
    Say "after collapse: $w2"

    Say "logcat:"
    Adb logcat -d | Select-String -Pattern "D HeliTouch" | Select-Object -Last 10 | ForEach-Object { $_.Line }
} else {
    Say "pad window not found, skip gesture test"
}

Say "done"
