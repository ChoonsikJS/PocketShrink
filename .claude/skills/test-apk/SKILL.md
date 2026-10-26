---
name: test-apk
description: Build the latest debug APK and copy it to the Desktop as PocketShrink_테스트.apk so the user can install it on a phone. Use when the user says "내가 테스트 해볼게" or runs /test-apk.
---

# /test-apk

1. Build from the repo root (the current worktree):
   ```bash
   ./gradlew assembleDebug
   ```
   If the build fails, stop and show the error. Do not copy an old APK. "SDK location not found" means `local.properties` (`sdk.dir=`) or `ANDROID_HOME` is missing; ask the user where the Android SDK is.

2. Copy the fresh APK, overwriting the previous one:
   ```bash
   cp app/build/outputs/apk/debug/app-debug.apk "$USERPROFILE/Desktop/PocketShrink_테스트.apk"
   ```
   Check that the file's modified time is now, and report its size.

3. Install guide:
   - Find adb, in order: `adb` on PATH, `$ANDROID_HOME/platform-tools/`, `<sdk.dir from local.properties>/platform-tools/`, then `$LOCALAPPDATA/Android/Sdk/platform-tools/`. If none exists, skip to the manual option below.
   - If `adb devices` lists a device, offer to run `adb install -r "$USERPROFILE/Desktop/PocketShrink_테스트.apk"`. Install only if the user says yes.
   - Otherwise, tell the user to copy the APK to the phone, open it, and allow "unknown sources" if Android asks.

4. Report in one short block: APK path, `versionName` from `app/build.gradle.kts`, branch name, and last commit (`git log -1 --oneline`).
