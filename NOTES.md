# Project Memory / Handoff Notes

Context for resuming work on this project (written 2026-11-30). User prefers Thai replies.

## User
- Git identity: `poppath <waaradhapobb@gmail.com>` (set globally)
- GitHub repo: https://github.com/poppath/tabminic_project (branch `main`, tracking `origin/main`)

## Device
- BOOX TabMiniC (e-ink), Android 11 (API 30), serial `F5E95305`
- USB debugging authorized on this PC. Internal storage: `/sdcard` (folders: Books, note, meb, ookbee, kindle, ...)

## Tool paths (Windows)
- adb: `C:\Users\POPPATH\AppData\Local\Microsoft\WinGet\Packages\Google.PlatformTools_Microsoft.Winget.Source_8wekyb3d8bbwe\platform-tools\adb.exe` (also on PATH in new shells)
- JDK 17: `C:\Program Files\Eclipse Adoptium\jdk-17.0.21.10002-hotspot` (JAVA_HOME)
- Android SDK: `C:\Android\Sdk` (ANDROID_HOME): platforms 30 and 34, build-tools 34.0.0, cmdline-tools
- scrcpy 5.0.1 installed; no standalone Gradle (use project `gradlew`)

## Gotchas learned
- Sandboxed shell cannot run winget/git init/adb daemon: those need BypassSandbox.
- adb server must stay running or authorization resets; `adb kill-server` to stop.
- `git push` may hang waiting for GitHub login (Git Credential Manager).
- E-ink design: black/white, no animations, large text.

## Status / Next
- Environment fully set up. Undecided what to build for the TabMiniC; ask the user.
