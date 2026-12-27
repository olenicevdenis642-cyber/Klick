import os

def before_apk_build(toolchain):
    try:
        res_xml = os.path.join(toolchain.dist_dir, 'src', 'main', 'res', 'xml')
        os.makedirs(res_xml, exist_ok=True)
        ns = "".join(["http", "://", "schemas.", "android.", "com/", "apk/", "res/", "android"])
        with open(os.path.join(res_xml, 'accessibility_service_config.xml'), 'w', encoding='utf-8') as f:
            f.write(f'''<?xml version="1.0" encoding="utf-8"?>
<accessibility-service xmlns:android="{ns}"
    android:accessibilityEventTypes="typeAllMask"
    android:accessibilityFeedbackType="feedbackGeneric"
    android:canPerformGestures="true"
    android:notificationTimeout="100" />
''')

        manifest = os.path.join(toolchain.dist_dir, 'src', 'main', 'AndroidManifest.xml')
        if os.path.exists(manifest):
            with open(manifest, 'r', encoding='utf-8') as f:
                data = f.read()
            svc = '''
        <service
            android:name="org.bot.jhclicker.AutoClickService"
            android:label="JH Smart Bot"
            android:permission="android.permission.BIND_ACCESSIBILITY_SERVICE"
            android:exported="true">
            <intent-filter>
                <action android:name="android.accessibilityservice.AccessibilityService" />
            </intent-filter>
            <meta-data
                android:name="android.accessibilityservice"
                android:resource="@xml/accessibility_service_config" />
        </service>
'''
            if 'AutoClickService' not in data and '</application>' in data:
                data = data.replace('</application>', svc + '\n    </application>')
                with open(manifest, 'w', encoding='utf-8') as f:
                    f.write(data)
    except Exception as e:
        print("Manifest hook notice:", e)
