#!/usr/bin/env python3
"""Chỉnh dự án Android do Capacitor tạo ra: khoá ký cố định, số phiên bản tự tăng, icon thông báo."""
import pathlib, shutil
root = pathlib.Path(__file__).resolve().parent.parent
extra, android = root / 'android-extra', root / 'android'
shutil.copy(extra / 'ic_stat_cafe.xml', android / 'app/src/main/res/drawable/ic_stat_cafe.xml')
shutil.copy(extra / 'caphe-release.p12', android / 'app/caphe-release.p12')
shutil.copy(extra / 'keystore.properties', android / 'keystore.properties')
p = android / 'app/build.gradle'
s = p.read_text()
def rep(a, b):
    global s
    assert s.count(a) == 1, 'Không tìm thấy: ' + a[:60]
    s = s.replace(a, b)
rep("android {\n    namespace", """def keystoreProps = new Properties()
def keystoreFile = rootProject.file('keystore.properties')
if (keystoreFile.exists()) { keystoreFile.withInputStream { keystoreProps.load(it) } }

android {
    namespace""")
rep('        versionCode 1\n        versionName "1.0"', """        versionCode((System.getenv('GITHUB_RUN_NUMBER') ?: '1').toInteger())
        versionName "1.0." + (System.getenv('GITHUB_RUN_NUMBER') ?: '0')""")
rep("    buildTypes {\n        release {\n            minifyEnabled true", """    signingConfigs {
        release {
            storeFile file(keystoreProps['storeFile'])
            storePassword keystoreProps['storePassword']
            keyAlias keystoreProps['keyAlias']
            keyPassword keystoreProps['keyPassword']
        }
    }
    buildTypes {
        release {
            signingConfig signingConfigs.release
            minifyEnabled false""")
p.write_text(s)
print('Đã chỉnh android/')

# ----- tự tích "đã trả" khi có tin báo tiền vào (đọc thông báo Zalo / ngân hàng) -----
pkg = android / 'app/src/main/java/vn/sobancaphe/app'
for f in (extra / 'java').glob('*.java'):
    shutil.copy(f, pkg / f.name)
m = pkg / 'MainActivity.java'
s = m.read_text()
if 'registerPlugin(TienVaoPlugin.class)' not in s:
    if 'super.onCreate(savedInstanceState);' in s:
        rep('super.onCreate(savedInstanceState);', 'registerPlugin(TienVaoPlugin.class);\n        super.onCreate(savedInstanceState);')
    elif 'extends BridgeActivity {}' in s:
        rep('extends BridgeActivity {}', '''extends BridgeActivity {
    @Override
    protected void onCreate(android.os.Bundle savedInstanceState) {
        registerPlugin(TienVaoPlugin.class);
        super.onCreate(savedInstanceState);
    }
}''')
    else:
        rep('extends BridgeActivity {', '''extends BridgeActivity {
    @Override
    protected void onCreate(android.os.Bundle savedInstanceState) {
        registerPlugin(TienVaoPlugin.class);
        super.onCreate(savedInstanceState);
    }
''')
    m.write_text(s)
mf = android / 'app/src/main/AndroidManifest.xml'
s = mf.read_text()
if 'TienVaoService' not in s:
    rep('    </application>', '''        <service
            android:name=".TienVaoService"
            android:label="Sổ bán cà phê – tự tích tiền vào"
            android:permission="android.permission.BIND_NOTIFICATION_LISTENER_SERVICE"
            android:exported="true">
            <intent-filter>
                <action android:name="android.service.notification.NotificationListenerService" />
            </intent-filter>
        </service>
    </application>''')
    mf.write_text(s)
print('Đã thêm phần tự tích tiền vào')

# ----- báo thức giao hàng kiểu đồng hồ báo thức (kêu liên tục, hiện danh sách đơn trên màn hình khoá) -----
s = mf.read_text()
if 'BaoThucActivity' not in s:
    perms = ''.join('    <uses-permission android:name="android.permission.%s" />\n' % x for x in
                    ('USE_FULL_SCREEN_INTENT', 'USE_EXACT_ALARM', 'SCHEDULE_EXACT_ALARM', 'RECEIVE_BOOT_COMPLETED', 'WAKE_LOCK', 'VIBRATE', 'POST_NOTIFICATIONS'))
    rep('    <application', perms + '    <application')
    rep('    </application>', '''        <activity
            android:name=".BaoThucActivity"
            android:exported="false"
            android:excludeFromRecents="true"
            android:launchMode="singleTask"
            android:taskAffinity="vn.sobancaphe.app.baothuc"
            android:theme="@android:style/Theme.Material.NoActionBar" />
        <receiver android:name=".BaoThucReceiver" android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.BOOT_COMPLETED" />
                <action android:name="android.intent.action.LOCKED_BOOT_COMPLETED" />
                <action android:name="android.intent.action.MY_PACKAGE_REPLACED" />
                <action android:name="android.intent.action.TIME_SET" />
                <action android:name="android.intent.action.TIMEZONE_CHANGED" />
            </intent-filter>
        </receiver>
    </application>''')
    mf.write_text(s)
print('Đã thêm báo thức giao hàng')

# ----- lưu file sao lưu thẳng vào Tài liệu/SoBanCaPhe (không hỏi) -----
s = mf.read_text()
if 'requestLegacyExternalStorage' not in s:
    rep('    <application', '    <uses-permission android:name="android.permission.WRITE_EXTERNAL_STORAGE" android:maxSdkVersion="29" />\n    <uses-permission android:name="android.permission.READ_EXTERNAL_STORAGE" android:maxSdkVersion="32" />\n    <application android:requestLegacyExternalStorage="true"')
    mf.write_text(s)
print('Đã cho lưu file sao lưu vào Tài liệu')
