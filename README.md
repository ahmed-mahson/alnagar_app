# مكتب المحامي الدكتور عبدالناصر النجار — تطبيق Android

تطبيق Android أصلي (Kotlin + Jetpack Compose) لبوابة موكل مكتب المحامي الدكتور عبدالناصر النجار،
مع الشعار كعلامة مائية في خلفية جميع الشاشات، ومزامنة بيانات حقيقية مع Supabase.

- **الحزمة:** `com.najjarlaw.office`
- **أقل إصدار Android:** 7.0 (API 24)
- **هدف البناء:** API 34
- **الإصدار:** 1.0

---

## 1. المزايا

| الشاشة | الوظيفة |
| --- | --- |
| تسجيل الدخول / إنشاء حساب | Supabase Auth (بريد إلكتروني + كلمة مرور) |
| الرئيسية | إحصائيات القضايا والجلسات والمستندات، أقرب جلسة، إجراءات سريعة |
| القضايا | قائمة القضايا، رقم الملف، المحكمة، الحالة، نسبة التقدم |
| التقويم | جلسات المكتب مع التاريخ والوقت والمكان |
| المستندات | الأرشيف الإلكتروني مع النوع والحجم والتاريخ |
| حسابي | بيانات الموكل، الملف المالي، حجز استشارة، تسجيل الخروج |

- الشعار `res/drawable/logo.png` يظهر كعلامة مائية شفافة في الخلفية (`ScreenFrame`).
- عند غياب الجداول أو تعذّر الاتصال تعرض الشاشات بيانات تجريبية بدلًا من شاشة فارغة.
- يتم تحديث جلسة الدخول تلقائيًا باستخدام `refresh_token` عند انتهاء صلاحية التوكن.

---

## 2. هيكل المشروع

```
Najjarlaw-app/
├─ android-app/                 # تطبيق Android (Kotlin + Compose)
│  ├─ app/src/main/java/com/najjarlaw/office/
│  │  ├─ MainActivity.kt        # الشاشات والواجهة
│  │  └─ data/                  # طبقة Supabase
│  │     ├─ SupabaseClient.kt   # Auth + PostgREST (HttpURLConnection)
│  │     ├─ LawRepository.kt    # قراءة/كتابة البيانات
│  │     └─ Models.kt           # نماذج البيانات
│  ├─ app/src/main/res/         # الشعار والموارد
│  ├─ local-repo/               # حزم Maven محلية (خارج Git)
│  └─ README.md                 # تفاصيل البناء
├─ supabase/
│  ├─ migrations/20261205000000_init.sql   # مخطط قاعدة البيانات + RLS
│  ├─ scripts/apply-supabase.ps1           # تطبيق المخطط عبر psql
│  └─ README.md                            # دليل إعداد Supabase
├─ dist/                        # ملف APK (خارج Git)
└─ README.md
```

---

## 3. بناء التطبيق

المتطلبات: JDK 17، Android SDK 34، وGradle 8.7 (عبر `gradlew`).

```powershell
cd E:\Najjarlaw-app\android-app
.\gradlew.bat :app:assembleDebug --offline
```

الناتج:

```
android-app\app\build\outputs\apk\debug\app-debug.apk
```

نسخة جاهزة للتركيب موجودة في:

```
dist\Najjarlaw-1.0-debug.apk
```

التركيب على الهاتف:

```powershell
adb install -r "E:\Najjarlaw-app\dist\Najjarlaw-1.0-debug.apk"
```

> ملاحظات البناء: مشروع البناء مضبوط على `local-repo` و`aapt2` من Android SDK
> لتفادي مشاكل TLS في بيئة التطوير. على جهاز متصل بالإنترنت يمكن حذف
> `local-repo` والاعتماد على Google Maven وMaven Central مباشرة.

---

## 4. إعداد Supabase

المشروع: `https://tkppgneehnkxtbofonhd.supabase.co`

> **الحالة: المخطط مطبَّق ومُتحقَّق منه بالفعل** على المشروع الحقيقي
> (13 جدولًا + bucket `documents` + RLS). قاعدة البيانات فارغة وجاهزة للاستخدام.
> الخطوات 1 و2 مطلوبة فقط عند إعادة إنشاء المشروع من الصفر.

1. افتح **Supabase Dashboard → SQL Editor**.
2. الصق كامل محتوى `supabase/migrations/20261205000000_init.sql` واضغط **Run**.
3. من **Authentication → Providers** تأكد من تفعيل **Email**.
   - للتجربة السريعة يمكن تعطيل **Confirm email**.
4. (اختياري) أنشئ حسابًا من التطبيق، ثم امنحه صلاحية موظف:

```sql
update public.profiles
set role = 'admin'
where email = 'you@example.com';
```

5. أعد تشغيل التطبيق وسجّل الدخول. سيظهر مؤشر **متصل** في الشاشة الرئيسية.

تطبيق المخطط عبر سطر الأوامر (بديل):

```powershell
.\supabase\scripts\apply-supabase.ps1 -DatabaseUrl "postgresql://postgres.tkppgneehnkxtbofonhd:PASSWORD@aws-1-ap-southeast-1.pooler.supabase.com:5432/postgres"
```

أو عبر Python باستخدام كلمة مرور قاعدة البيانات:

```powershell
python -m pip install pg8000
$env:SUPABASE_DB_PASSWORD = "PASSWORD"
python .\supabase\scripts\apply_supabase.py
```

أو عبر Management API باستخدام Personal Access Token:

```powershell
.\supabase\scripts\apply-supabase-api.ps1 -AccessToken "sbp_xxxxxxxxxxxxxxxxx"
```

### ما الذي ينشئه المخطط؟

- **المستخدمون:** `profiles` مرتبط بـ `auth.users` مع trigger إنشاء تلقائي، وصلاحيات `client / lawyer / assistant / admin`.
- **القضايا:** `cases`, `case_parties`, `hearings`.
- **المستندات والأرشفة:** `documents`, `document_versions`, `document_events`, `archive_records` ودوال `archive_case`, `archive_document`, `restore_archive`.
- **الاستشارات:** `consultations`.
- **الفواتير:** `invoices`, `payments`.
- **الإشعارات والسجل:** `notifications`, `activity_log`.
- **التخزين:** bucket خاص باسم `documents`.
- **الأمان:** تفعيل RLS على كل الجداول، ومنع العميل من تعديل حقل `role` في ملفه.

---

## 5. الأمان

- التطبيق يستخدم **المفتاح القابل للنشر** (publishable) فقط، وهو آمن للاستخدام في العميل.
- **لا تضع أبدًا** المفتاح السري `sb_secret_...` في التطبيق أو في Git.
- إذا تم مشاركة المفتاح السري في أي محادثة أو ملف، **قم بتدويره** من:
  `Supabase Dashboard → Settings → API Keys`.
- RLS يمنع أي مستخدم من رؤية قضايا أو مستندات أو فواتير موكل آخر.

---

## 6. الروابط

- المستودع: <https://github.com/ahmed-mahson/alnagar_app>
- Supabase: <https://tkppgneehnkxtbofonhd.supabase.co>

---

## 7. الترخيص

جميع الحقوق محفوظة لمكتب المحامي الدكتور عبدالناصر النجار.
