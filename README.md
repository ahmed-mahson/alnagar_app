# مكتب المحامي الدكتور عبدالناصر النجار — تطبيق Android

تطبيق Android أصلي (Kotlin + Jetpack Compose) لبوابة موكل مكتب المحامي الدكتور عبدالناصر النجار،
مع الشعار كعلامة مائية في خلفية جميع الشاشات، ومزامنة بيانات حقيقية مع Supabase.

- **الحزمة:** `com.najjarlaw.office`
- **أقل إصدار Android:** 7.0 (API 24)
- **هدف البناء:** API 34
- **الإصدار:** 1.3

---

## 1. المزايا

| الشاشة | الوظيفة |
| --- | --- |
| تسجيل الدخول / إنشاء حساب | تسجيل بالاسم ورقم الجوال وكلمة المرور، ودخول برقم الجوال أو اسم المستخدم — بدون بريد إلكتروني |
| إدارة المستخدمين | مسؤول النظام يعتمد الحسابات الجديدة أو يرفضها أو يحذفها |
| الرئيسية | إحصائيات حقيقية، أقرب جلسة، قائمة «إجراء قضائي سريع» |
| القضايا | سجل ودليل القضايا، بحث وتصفية، إضافة قضية جديدة، ملف كل قضية وجلساتها ومستنداتها |
| الموكلون | دليل الموكلين، زر موكل جديد، تعديل بيانات الموكل وحذفه، ملف الموكل الكامل |
| الجلسات | التقويم القضائي والقرارات وتحديث نتيجة الجلسة |
| المستندات | PDF والصور في الاتجاهين (إلى الموكل / من الموكل) مع فتح الملفات |
| الملف المالي | الفواتير والمدفوعات وقيود الدفعات وإشعار SMS للموكل بالمبلغ الموصول والمتبقي |
| المزيد والإعدادات | الاستشارات، الأرشيف، إدارة المستخدمين، ربط Google Drive والنسخ الاحتياطي |
| حسابي | بيانات المستخدم وتغيير كلمة المرور والإشعارات وتسجيل الخروج |

- الشعار `res/drawable/logo.png` يظهر كعلامة مائية شفافة في الخلفية (`ScreenFrame`)، وأيقونة التطبيق من `ICO.ico`.
- الخط الافتراضي للتطبيق بالكامل هو **Cairo** (`res/font/cairo_*.ttf`) عبر `AppTypography`.
- لا يحتاج المستخدم إلى بريد إلكتروني أو تأكيد رسالة: يُولَّد بريد داخلي تلقائيًا في قاعدة البيانات.
- الحساب الجديد يبقى بحالة `pending` حتى يعتمده مسؤول النظام، ولا يستطيع قراءة أو كتابة بيانات البوابة قبل ذلك.
- كل نوافذ الإضافة والتعديل والحذف والمالية متاحة لمدير النظام فقط، والموكل يرى بياناته وقضاياه وجلساته وملفاته فقط.
- يمكن لمدير النظام ربط مجلد داخل Google Drive من الإعدادات، فتُحفظ فيه نسخة من كل ملف (PDF/صورة) ونسخة احتياطية JSON كاملة.
- عند قيد أي دفعة تُرسل رسالة SMS من جوال مدير النظام إلى جوال الموكل بالمبلغ الموصول والمتبقي.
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
│  ├─ app/src/main/res/         # الشعار وخط Cairo والموارد
│  ├─ local-repo/               # حزم Maven محلية (خارج Git)
│  └─ README.md                 # تفاصيل البناء
├─ supabase/
│  ├─ migrations/
│  │  ├─ 20261205000000_init.sql              # المخطط الأساسي + RLS
│  │  └─ 20261206000000_username_phone_admin.sql  # الحسابات والاعتماد والإدارة
│  ├─ scripts/                  # تطبيق المخطط (psql / Management API / Python)
│  └─ README.md                 # دليل إعداد Supabase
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
dist\Najjarlaw-1.3-debug.apk
```

التركيب على الهاتف:

```powershell
adb install -r "E:\Najjarlaw-app\dist\Najjarlaw-1.3-debug.apk"
```

> ملاحظات البناء: مشروع البناء مضبوط على `local-repo` و`aapt2` من Android SDK
> لتفادي مشاكل TLS في بيئة التطوير. على جهاز متصل بالإنترنت يمكن حذف
> `local-repo` والاعتماد على Google Maven وMaven Central مباشرة.

---

## 4. إعداد Supabase

المشروع: `https://tkppgneehnkxtbofonhd.supabase.co`

> **الحالة: الترحيلان مطبَّقان ومُتحقَّق منهما بالفعل** على المشروع الحقيقي
> (13 جدولًا + bucket `documents` + RLS + نظام اعتماد الحسابات).
> قاعدة البيانات نظيفة ولا تحتوي سوى حساب مسؤول النظام.
> الخطوات التالية مطلوبة فقط عند إعادة إنشاء المشروع من الصفر.

1. افتح **Supabase Dashboard → SQL Editor**.
2. الصق كامل محتوى `supabase/migrations/20261205000000_init.sql` واضغط **Run**.
3. ثم الصق كامل محتوى `supabase/migrations/20261206000000_username_phone_admin.sql` واضغط **Run**.
   - من المهم تطبيقه **بعد** المخطط الأساسي لأن دواله تعتمد على جدول `profiles`.
4. من **Authentication → Providers** تأكد من تفعيل **Email**.
   - لا حاجة لتأكيد البريد أو SMS؛ فالتطبيق ينشئ بريدًا داخليًا تلقائيًا لكل حساب.
5. سجّل الدخول بحساب مسؤول النظام (اسم المستخدم `admin`) ثم غيّر كلمة مروره من
   **Authentication → Users** أو عبر دالة تحديث كلمة المرور.
6. أنشئ حسابًا جديدًا من التطبيق (اسم + جوال + كلمة مرور). سيبقى **قيد المراجعة**
   حتى تعتمده من بطاقة **إدارة المستخدمين** داخل شاشة «حسابي».
7. بعد الاعتماد أعد تشغيل التطبيق وسجّل الدخول. سيظهر مؤشر **متصل** في الشاشة الرئيسية.

> ⚠️ لا تُنشر كلمة مرور المسؤول أو المفتاح السري في المستودع. غيّر كلمة المرور
> الافتراضية فورًا بعد أول دخول، ودوّر أي مفتاح سري تم مشاركته.

تطبيق المخطط عبر سطر الأوامر (بديل) — نفّذ الملفين بالترتيب:

```powershell
.\supabase\scripts\apply-supabase.ps1 -DatabaseUrl "postgresql://postgres.tkppgneehnkxtbofonhd:PASSWORD@aws-1-ap-southeast-1.pooler.supabase.com:5432/postgres"
```

أو عبر Python باستخدام كلمة مرور قاعدة البيانات:

```powershell
python -m pip install pg8000
$env:SUPABASE_DB_PASSWORD = "PASSWORD"
python .\supabase\scripts\apply_supabase.py --file .\supabase\migrations\20261205000000_init.sql
python .\supabase\scripts\apply_supabase.py --file .\supabase\migrations\20261206000000_username_phone_admin.sql
```

أو عبر Management API باستخدام Personal Access Token:

```powershell
.\supabase\scripts\apply-supabase-api.ps1 -AccessToken "sbp_xxxxxxxxxxxxxxxxx"
```

### ما الذي ينشئه المخطط؟

- **المستخدمون:** `profiles` مرتبط بـ `auth.users` مع trigger إنشاء تلقائي، وصلاحيات `client / lawyer / assistant / admin`.
- **الحسابات والاعتماد:** تسجيل بالاسم/الجوال، حالة `pending / approved / rejected`، ودوال `register_user`, `resolve_login`, `admin_set_status`, `admin_delete_user`.
- **القضايا:** `cases`, `case_parties`, `hearings`.
- **المستندات والأرشفة:** `documents`, `document_versions`, `document_events`, `archive_records` ودوال `archive_case`, `archive_document`, `restore_archive`.
- **الاستشارات:** `consultations`.
- **الفواتير:** `invoices`, `payments`.
- **الإشعارات والسجل:** `notifications`, `activity_log`.
- **التخزين:** bucket خاص باسم `documents`.
- **الأمان:** تفعيل RLS على كل الجداول، ومنع العميل من تعديل حقل `role` أو `status` في ملفه، وربط كل سياسات القراءة/الكتابة بحالة `approved`.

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
