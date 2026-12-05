# قاعدة بيانات Supabase — مكتب النجار

المشروع: `tkppgneehnkxtbofonhd`
الرابط: <https://tkppgneehnkxtbofonhd.supabase.co>

> **الحالة:** الترحيلان مطبَّقان ومُتحقَّق منهما على هذا المشروع (13 جدولًا + bucket `documents` + RLS
> + نظام اعتماد الحسابات)، وقاعدة البيانات نظيفة ولا تحتوي سوى حساب مسؤول النظام.
> أعد التطبيق فقط إذا أنشأت مشروعًا جديدًا، **بنفس الترتيب**.

## الملفات

| الملف | الوصف |
| --- | --- |
| `migrations/20261205000000_init.sql` | المخطط الكامل: الجداول، العلاقات، الفهارس، الدوال، RLS، bucket المستندات |
| `migrations/20261206000000_username_phone_admin.sql` | الحسابات بالاسم/الجوال، حالة الاعتماد، دوال الإدارة، وسياسات RLS الواعية بالاعتماد |
| `scripts/apply-supabase.ps1` | تطبيق المخطط من PowerShell عبر `psql` |
| `scripts/apply-supabase-api.ps1` | تطبيق المخطط عبر Management API باستخدام Personal Access Token |
| `scripts/apply_supabase.py` | تطبيق المخطط عبر Python و`pg8000` باستخدام كلمة مرور قاعدة البيانات (يدعم `--file`) |

## طريقة التطبيق (الأسهل)

1. افتح **Supabase Dashboard → SQL Editor → New query**.
2. افتح الملف `migrations/20261205000000_init.sql` وانسخ كامل محتواه، ثم اضغط **Run**.
3. افتح الملف `migrations/20261206000000_username_phone_admin.sql` وانسخ كامل محتواه، ثم اضغط **Run**.
4. تحقق من ظهور رسالة `Success. No rows returned` في المرتين.

> يجب تطبيق ملف الحسابات **بعد** المخطط الأساسي؛ فهو يضيف أعمدة ودوالًا تعتمد على `public.profiles`.

## طريقة التطبيق عبر Management API (بدون psql)

يتطلب **Personal Access Token** من
<https://supabase.com/dashboard/account/tokens>:

```powershell
.\scripts\apply-supabase-api.ps1 -AccessToken "sbp_xxxxxxxxxxxxxxxxx"
```

## طريقة التطبيق عبر Python

يتطلب Python 3 و`pg8000`:

```powershell
python -m pip install pg8000
$env:SUPABASE_DB_PASSWORD = "كلمة-مرور-قاعدة-البيانات"
python .\scripts\apply_supabase.py --file .\migrations\20261205000000_init.sql
python .\scripts\apply_supabase.py --file .\migrations\20261206000000_username_phone_admin.sql
```

## طريقة التطبيق عبر psql

يتطلب `psql` مثبتًا. مشروع هذا التطبيق يستخدم Session pooler:

```powershell
.\scripts\apply-supabase.ps1 `
  -DatabaseUrl "postgresql://postgres.tkppgneehnkxtbofonhd:PASSWORD@aws-1-ap-southeast-1.pooler.supabase.com:5432/postgres"
```

إذا كان لديك اتصال IPv6 مباشر يمكن استخدام:

```powershell
.\scripts\apply-supabase.ps1 `
  -DatabaseUrl "postgresql://postgres:PASSWORD@db.tkppgneehnkxtbofonhd.supabase.co:5432/postgres"
```

## طريقة التطبيق عبر Supabase CLI

```powershell
supabase login
supabase link --project-ref tkppgneehnkxtbofonhd
supabase db push
```

## التحقق بعد التطبيق

من REST API (بعد تسجيل الدخول من التطبيق) أو من SQL Editor:

```sql
select table_name
from information_schema.tables
where table_schema = 'public'
order by table_name;
```

يجب أن تظهر الجداول:

`activity_log, archive_records, case_parties, cases, consultations, document_events,
document_versions, documents, hearings, invoices, notifications, payments, profiles`

## إعدادات المصادقة

- **Authentication → Providers → Email:** مفعّل (يُستخدم داخليًا فقط).
- **Confirm email:** غير مطلوب؛ التطبيق ينشئ بريدًا داخليًا `u_<uuid>@najjarlaw.app`
  ويؤكده تلقائيًا، ولا يرى المستخدم بريدًا إلكترونيًا إطلاقًا.
- **تسجيل الدخول:** بالاسم أو رقم الجوال. يُستدعى `resolve_login` لتحويل المدخل إلى
  البريد الداخلي ثم يتم تسجيل الدخول بكلمة المرور.
- **Site URL / Redirect URLs:** غير مطلوبة لأن التطبيق يستخدم تسجيل دخول مباشر.
- لا تستخدم **Service Role / Secret key** داخل التطبيق مطلقًا.

## اعتماد الحسابات

1. يسجّل المستخدم بالاسم ورقم الجوال وكلمة المرور من التطبيق.
2. تُنشأ `profiles.status = 'pending'`، فلا يستطيع المستخدم قراءة أو كتابة بيانات البوابة.
3. يدخل مسؤول النظام (اسم المستخدم `admin`) إلى **حسابي → إدارة المستخدمين**.
4. يمكنه **اعتماد** الحساب أو **رفضه** أو **حذفه**:
   - الاعتماد يغيّر الحالة إلى `approved` فتفتح له سياسات RLS.
   - الرفض يغيّر الحالة إلى `rejected` فيبقى محجوبًا.
   - الحذف متاح فقط للحسابات التي لا تملك قضايا أو مستندات أو فواتير.
5. الدوال الإدارية محمية بـ `is_admin()`، ولا يمكن للمستخدم تعديل حالته أو دوره.

> غيّر كلمة مرور المسؤول الافتراضية فورًا، ولا تضعها في المستودع.

## صلاحيات الموظفين

كل حساب جديد يُنشأ بدور `client` وحالة `pending`. لترقية حساب إلى محامٍ أو مدير نفّذ في SQL Editor:

```sql
update public.profiles
set role = 'admin', status = 'approved'   -- أو 'lawyer' / 'assistant'
where lower(username) = lower('username');
```

## الأرشفة

- العميل يستطيع أرشفة مستنداته من التطبيق عبر دالة `archive_document`.
- الموظفون فقط يستطيعون أرشفة القضايا واستعادة الأرشيف عبر
  `archive_case` و`restore_archive`.
- كل عملية أرشفة تحفظ نسخة JSON كاملة داخل `archive_records`.

## الأمان

- RLS مفعّل على كل الجداول.
- العميل يرى فقط ملفه وقضاياه وجلساته ومستنداته وفواتيره.
- الموظفون يرون كل البيانات.
- لا يمكن للعميل تعديل حقل `role` أو `status` أو `decided_by` أو `id` في `profiles`.
