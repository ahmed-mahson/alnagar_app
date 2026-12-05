# قاعدة بيانات Supabase — مكتب النجار

المشروع: `tkppgneehnkxtbofonhd`
الرابط: <https://tkppgneehnkxtbofonhd.supabase.co>

> **الحالة:** المخطط مطبَّق ومُتحقَّق منه على هذا المشروع (13 جدولًا + bucket `documents` + RLS)،
> وقاعدة البيانات فارغة وجاهزة. أعد التطبيق فقط إذا أنشأت مشروعًا جديدًا.

## الملفات

| الملف | الوصف |
| --- | --- |
| `migrations/20261205000000_init.sql` | المخطط الكامل: الجداول، العلاقات، الفهارس، الدوال، RLS، bucket المستندات |
| `scripts/apply-supabase.ps1` | تطبيق المخطط من PowerShell عبر `psql` |
| `scripts/apply-supabase-api.ps1` | تطبيق المخطط عبر Management API باستخدام Personal Access Token |
| `scripts/apply_supabase.py` | تطبيق المخطط عبر Python و`pg8000` باستخدام كلمة مرور قاعدة البيانات |

## طريقة التطبيق (الأسهل)

1. افتح **Supabase Dashboard → SQL Editor → New query**.
2. افتح الملف `migrations/20261205000000_init.sql` وانسخ كامل محتواه.
3. الصق المحتوى في المحرر واضغط **Run**.
4. تحقق من ظهور رسالة `Success. No rows returned`.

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
python .\scripts\apply_supabase.py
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

- **Authentication → Providers → Email:** مفعّل.
- **Confirm email:** يمكن تعطيله أثناء التجربة لتسجيل الدخول مباشرة بعد إنشاء الحساب.
- **Site URL / Redirect URLs:** غير مطلوبة حاليًا لأن التطبيق يستخدم تسجيل دخول مباشر.
- لا تستخدم **Service Role / Secret key** داخل التطبيق مطلقًا.

## صلاحيات الموظفين

كل حساب جديد يُنشأ بدور `client`. لترقية حساب إلى محامٍ أو مدير نفّذ في SQL Editor:

```sql
update public.profiles
set role = 'admin'          -- أو 'lawyer' / 'assistant'
where email = 'you@example.com';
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
- لا يمكن للعميل تعديل حقل `role` أو `id` في `profiles`.
