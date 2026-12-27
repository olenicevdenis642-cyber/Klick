import os
from pythonforandroid.toolchain import Hook

class ManifestHook(Hook):
    def before_apk_build(self, toolchain):
        try:
            manifest = os.path.join(toolchain.dist_dir, 'src', 'main', 'AndroidManifest.xml')
            if os.path.exists(manifest):
                with open(manifest, 'r', encoding='utf-8') as f:
                    data = f.read()
                svc = '''
        <service
            android:name="org.bot.jhclicker.AutoClickService"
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

hook = ManifestHook()
