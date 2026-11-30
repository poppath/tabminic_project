# TabMiniC Project

โปรเจกต์สำหรับบันทึกการเชื่อมต่อและจัดการอุปกรณ์ **BOOX TabMiniC** ผ่าน **USB Debugging (ADB)** บน Windows

## ข้อมูลอุปกรณ์ที่เชื่อมต่อ
- **Model:** `TabMiniC` (`product:BOOX`, `device:BOOX`)
- **Serial:** `F5E95305`
- **USB Interface:** `Android Composite ADB Interface` (`USB\VID_18D1&PID_4EE2\F5E95305`)
- **Android Version (`ro.build.version.release`):** `11`
- **Internal Shared Storage:** `/sdcard`

## เครื่องมือที่ติดตั้ง
- **Android SDK Platform-Tools (`Google.PlatformTools` v37.0.3)** ติดตั้งผ่าน `winget`:
  ```powershell
  winget install --id Google.PlatformTools --accept-package-agreements --accept-source-agreements
  ```

## คำสั่ง ADB พื้นฐาน
เปิด Terminal ใหม่แล้วใช้คำสั่ง `adb` (หรือเรียกผ่าน path เต็มหากยังไม่รีสตาร์ท shell):

```powershell
# ตรวจสอบอุปกรณ์ที่เชื่อมต่อ
adb devices -l

# ตรวจสอบเวอร์ชัน Android
adb -s F5E95305 shell getprop ro.build.version.release

# ดูรายการไฟล์ใน Internal shared storage
adb -s F5E95305 shell ls /sdcard
```

## Development environment (Windows)
- JDK: Temurin 17 (JAVA_HOME = C:\Program Files\Eclipse Adoptium\jdk-17.0.21.10002-hotspot)
- Android SDK: C:\Android\Sdk (ANDROID_HOME), platforms android-30 and android-34, build-tools 34.0.0, cmdline-tools
- scrcpy (Genymobile.scrcpy 5.0.1) for screen mirroring
- Gradle: use the Gradle wrapper (gradlew) per project; target device is Android 11 (API 30)


## Dashboard app
See dashboard/ : e-ink daily dashboard (calendar of waradhapobb@gmail.com via on-device Calendar Provider, Open-Meteo weather for Bangkok, to-do from /sdcard/Android/data/com.poppath.tabmini.dashboard/files/todo.txt). Build: cd dashboard; .\gradlew.bat assembleDebug. BOOX may disable newly installed apps: run adb shell pm enable com.poppath.tabmini.dashboard.

