@echo off
echo ========================================================
echo   YAVUZ27 - Building APK / بناء ملف التطبيق
echo ========================================================
echo.
if not exist "debug.keystore" (
    if exist "debug.keystore.base64" (
        echo Restoring debug.keystore from debug.keystore.base64...
        certutil -decode "debug.keystore.base64" "debug.keystore" >nul 2>&1
    )
)
call gradlew.bat assembleDebug
if exist "app\build\outputs\apk\debug\app-debug.apk" (
    copy /Y "app\build\outputs\apk\debug\app-debug.apk" "app-debug.apk" >nul
    echo.
    echo ========================================================
    echo   SUCCESS / تم بنجاح!
    echo   File created: app-debug.apk
    echo ========================================================
) else (
    echo.
    echo Error building APK. Make sure JDK 21 and Android SDK (API 36.1) are installed.
)
pause
