[app]
title = JH Smart Bot
package.name = jhclicker
package.domain = org.bot
source.dir = .
source.include_exts = py,png,jpg,kv,atlas,xml,java
version = 1.0
requirements = python3,kivy,pyjnius
orientation = landscape
fullscreen = 0
android.permissions = INTERNET,SYSTEM_ALERT_WINDOW,FOREGROUND_SERVICE,FOREGROUND_SERVICE_MEDIA_PROJECTION
android.archs = arm64-v8a, armeabi-v7a
android.api = 33
android.minapi = 24
android.ndk = 25b
android.sdk_path = ~/.buildozer/android/platform/android-sdk
android.ndk_path = ~/.buildozer/android/platform/android-sdk/ndk/25.2.9519653
android.accept_sdk_license = True
android.add_src = src
android.add_resources = res
p4a.branch = release-2024.01.21
p4a.hook = p4a_hook.py

[buildozer]
log_level = 2
warn_on_root = 1
