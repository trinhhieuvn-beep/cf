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
