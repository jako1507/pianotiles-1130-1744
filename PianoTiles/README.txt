PIANO TILES - Android (Kotlin + Jetpack Compose)

Talablar: Android Studio (Hedgehog yoki yangiroq), JDK 17, internet.

1. Android Studio -> Open -> PianoTiles papkasini tanlang.
2. Gradle Sync tugashini kuting.
3. APK: Build -> Build Bundle(s) / APK(s) -> Build APK(s)
   (debug APK: app/build/outputs/apk/debug/app-debug.apk)
4. Google Play uchun: Build -> Generate Signed Bundle / APK -> Android App Bundle.

Reklama:
- Debug build: Google'ning TEST reklamasi chiqadi (xavfsiz).
- Release build: o'zingizning AdMob reklamangiz chiqadi.

Ikonka va splash:
- Ikonka: app/src/main/res/mipmap-* (adaptive + oddiy). Splash rasmi: res/drawable-nodpi/splash_logo.png
- Splash yozuvi va davomiyligi: ui/SplashScreen.kt (SPLASH_TEXT, SPLASH_DURATION_MS)
