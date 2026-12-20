#!/bin/bash
set -e
echo "========================================================"
echo "  YAVUZ27 - Building APK / بناء ملف التطبيق"
echo "========================================================"
if [ ! -f "debug.keystore" ] && [ -f "debug.keystore.base64" ]; then
    echo "Restoring debug.keystore from debug.keystore.base64..."
    base64 -d debug.keystore.base64 > debug.keystore 2>/dev/null || base64 -D -i debug.keystore.base64 -o debug.keystore
fi
chmod +x gradlew
./gradlew assembleDebug
if [ -f "app/build/outputs/apk/debug/app-debug.apk" ]; then
    cp "app/build/outputs/apk/debug/app-debug.apk" "app-debug.apk"
    echo ""
    echo "========================================================"
    echo "  SUCCESS / تم بنجاح!"
    echo "  File created: app-debug.apk"
    echo "========================================================"
else
    echo "Error building APK. Make sure JDK 21 and Android SDK (API 36.1) are installed."
fi
