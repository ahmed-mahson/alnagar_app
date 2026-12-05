# Najjarlaw Android App

تطبيق Kotlin + Jetpack Compose لواجهة مكتب المحامي الدكتور عبدالناصر النجار،
مربوط بـ Supabase Auth وPostgREST.

## المتطلبات

- JDK 17
- Android SDK Platform 34 + Build Tools 34.0.0
- Gradle 8.7 (عبر wrapper)

## البناء

```powershell
cd E:\Najjarlaw-app\android-app
.\gradlew.bat :app:assembleDebug --offline
```

الناتج:

```
app\build\outputs\apk\debug\app-debug.apk
```

## ملاحظات البيئة المحلية

- `local.properties` يحتوي `sdk.dir=C:/Android/Sdk` (غير مرفوع إلى Git).
- `gradle.properties` يحتوي:
  - `android.overridePathCheck=true` للسماح بالبناء من مسار عربي.
  - `android.aapt2FromMavenOverride=C:/Android/Sdk/build-tools/34.0.0/aapt2.exe`.
- `local-repo/` يحتوي حزم AndroidX/Kotlin المحلية المستخدمة عندما يفشل
  اتصال Gradle بـ Google Maven. هذا المجلد غير مرفوع إلى Git.
- `gradle/wrapper/gradle-wrapper.properties` يشير محليًا إلى توزيع Gradle
  الموجود على الجهاز. في المستودع يشير إلى التوزيع الرسمي.

## المصادقة والبيانات

- `data/SupabaseClient.kt`: تسجيل بالاسم/الجوال، تحويل المدخل إلى البريد الداخلي
  عبر `resolve_login`، تخزين الجلسة في `SharedPreferences`، تحديث تلقائي للتوكن،
  وطلبات PostgREST.
- `data/LawRepository.kt`: تحميل الملف الشخصي والقضايا والجلسات
  والمستندات والفواتير، وحجز الاستشارات، وأرشفة المستندات، وإدارة المستخدمين
  (قائمة/اعتماد/رفض/حذف).
- المفتاح المستخدم في التطبيق هو **publishable key** فقط.
- الحسابات الجديدة تبقى `pending` حتى يعتمدها مسؤول النظام.
- عند تعذّر الوصول للجداول تعمل الواجهة ببيانات تجريبية.
- الخط الافتراضي: **Cairo** من `res/font/` عبر `AppTypography` في `MainActivity.kt`.

## الحزمة

- `applicationId`: `com.najjarlaw.office`
- `minSdk`: 24
- `targetSdk` / `compileSdk`: 34
- الإصدار: 1.1
