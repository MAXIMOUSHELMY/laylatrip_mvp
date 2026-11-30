# LaylaTrip Administration Report

30 نوفمبر 2026. التنفيذ على فرع المشروع الحالي. [الحالة الحالية للمشروع](LAYLATRIP-PROGRESS.md)

## النطاق المنفّذ

- Dashboard بصفوف مجمّعة من قاعدة البيانات للفئات users، bookings، trends، payments، refunds، supplier booking/cancellation attempts، pending booking/prebook reconciliation، email، security، وemployee activity. `from` شامل و`to` مستبعد، والـ dates بتتفسر على أساس UTC. الاستعلامات تدعم filters وbounded pagination وsorting. Supplier metrics مبنية على المحاولات المسجلة، وفشل search/revalidation عند المورد خارج التغطية الكاملة للـ telemetry الحالية.
- Employee onboarding بدعوة one-use للحساب الموجود والمتحقق من بريده. الـ token digest فقط في جدول الدعوات والرسالة مشفّرة في outbox. فيها department، role assignment، grants فردية، permission groups، وتعطيل عضوية. تغيير الصلاحيات أو حالة الموظف بيلغي جلساته فورًا. Staff mutation بيتسلسل في PostgreSQL لحماية آخر super admin. الـ bootstrap بيحتاج `ADMIN_BOOTSTRAP_EMAIL` لحساب موجود ومتحقق، والـ invite يحتاج `ADMIN_INVITATION_URL` HTTPS. مفيش default password.
- Customer directory بنتائج redacted، customer booking history عبر filter على bookings، payment/refund history حسب الصلاحيات، notes، suspension، وreactivation مع session revocation. الحساب غير المتحقق اللي بيرجع من suspension بيرجع `PENDING`. الـ active staff خارج customer mutations وself-deactivation عشان offboarding يمر بالـ staff workflow.
- Booking directory/details/history/attempts، case assignment، notes، reconciliation من خلال مسار supplier lookup الحالي. مفيش endpoint يغيّر الحالة إلى `CONFIRMED` يدويًا. Cancellation workflow يقبل quote سبق إصدارها للـ booking مع موافقة العميل على شروطها. طلب cancellation/refund بيتسجل ثم يحتاج موافق مختلف. النتيجة المبهمة تفضل `UNKNOWN` للمراجعة. طلبات الموافقة ما بتعيدش mutation بعد نتيجة غير مؤكدة.
- Finance rule proposals وإصدارات منفصلة للفنادق والطيران لكل عملة. موافقة موظف مختلف بتفعّل fixed/percentage markup وfee وdiscount للـ quotes الجديدة. الـ snapshots التاريخية بتفضل محفوظة. التقارير بتفصل supplier quote والـ commissions والـ captured/refunded simulated values والـ estimated profit؛ real revenue وrealized profit من الـ simulation صفر.
- Business events لـ flight/hotel confirmation وpayment confirmation وcancellation وrefund وtrip reminder بتوصل للـ transactional outbox. الـ confirmation jobs بتحتاج supplier confirmation مُثبت وsandbox capture. الرسائل bilingual، RTL للعربي، وموسومة sandbox. الـ trip reminder مبني على تاريخ الـ itinerary المحفوظ، والـ flight local timestamp لسه محتاج timezone normalization قبل الاعتماد عليه في الإنتاج.

## Permission matrix

الـ roles بتتقرأ من عضوية staff نشطة في قاعدة البيانات وحساب active verified. الـ JWT role لوحده مش مصدر صلاحيات الإدارة. `SUPER_ADMIN` هو الدور الوحيد اللي معاه `STAFF_MANAGE`، والـ permission دي ما ينفعش تتضاف كـ custom/group grant. الـ controller والـ service بيعملوا checks مستقلة. شروط endpoints المجمّعة ممكن تحتاج أكثر من permission.

| الدور | الصلاحيات الأساسية |
| --- | --- |
| SUPER_ADMIN | كل الصلاحيات، إدارة العضويات والأدوار والأقسام والمجموعات. الـ dual approval ينطبق عليه. |
| ADMIN | Dashboard، قراءة staff، إدارة العملاء والحجوزات، reconciliation، قراءة المالية وaudit وpassport maintenance. |
| BOOKING_MANAGER | Dashboard، قراءة العملاء، إدارة الحجوزات وreconciliation. |
| FINANCE_MANAGER | Dashboard، قراءة الحجوزات والمالية، اقتراح واعتماد القواعد والـ refunds بحسابين منفصلين. |
| CUSTOMER_SUPPORT | قراءة وإدارة العملاء وقراءة الحجوزات. |
| EMPLOYEE | قراءة staff directory. |
| AUDITOR | Dashboard، قراءة المالية والـ audit. |
| USER | مسارات العميل حسب ملكية البيانات. |

صلاحيات الإشراف تجريبية ومقفولة في `prod` و`production` وخارج `dev` و`test`. قبل تمكينها في production يلزم MFA مقاوم للتصيد، والتحقق من assurance عند كل privileged action مع re-auth للعمليات الحساسة، وإدارة recovery keys وbreak-glass وتدوير المفاتيح وcentral audit/alerting. تعريف الـ profiles الفعلية والـ proxy/rate limit جزء من تشغيل الإنتاج.

## API

البادئة `/api/admin` للجدول، باستثناء قبول الدعوة.

| Endpoint | العمليات |
| --- | --- |
| `/dashboard/{metric}`، `/audit` | GET مع date range وfilters وpagination |
| `/employees`، `/employees/invite` | GET directory، POST invite |
| `/employees/{id}`، `/employees/{id}/permissions` | PUT role/status أو grants/groups |
| `/departments`، `/departments/{id}`، `/permission-groups` | GET/POST departments، PUT department، POST permission group |
| `/api/staff/accept` | POST باستخدام حساب المستلم والرمز |
| `/customers`، `/customers/{id}`، `/customers/{id}/status` | GET search/details، PUT suspension/reactivation |
| `/customers/{id}/payments`، `/customers/{id}/refunds` | GET history بصلاحيات العميل والمالية |
| `/bookings`، `/bookings/{id}`، `/history`، `/attempts` | GET directory، details، booking history، supplier attempts |
| `/bookings/{id}/reconcile`، `/assignment` | POST supplier evidence refresh، PUT assign case |
| `/customers/{id}/notes`، `/bookings/{id}/notes` | GET/POST internal notes |
| `/bookings/{id}/refund-requests`، `/cancellation-requests`، `/requests` | POST طلب، GET قوائم الطلبات حسب النوع |
| `/booking-requests/{id}/approve` | POST اعتماد بحساب مختلف |
| `/finance`، `/finance/commissions` | GET reports حسب العملة، مع دعم date range |
| `/finance/rules`، `/finance/rules/{id}/approve` | GET history وPOST propose/approve |
| `/travelers/passports/migrate` | POST batch الحالية بحماية staff permission |

[V24](src/main/resources/db/migration/V24__administration.sql) بتضيف staff، grants، departments، invitations، immutable admin audit، finance proposals، booking approvals، وdurable notification jobs. V1–V23 ماتعدّلوش.

## Security والـ rollout

- التسجيل `POST /api/auth/register` افتراضيًا بيرجع `202` وجسم فاضي للإيميل الجديد والمكرر. الـ client يحتفظ بنفس URL وrequest schema، وينفذ login صريح بعد acceptance ثم verification. `AUTH_LEGACY_REGISTRATION=true` يحتفظ مؤقتًا بـ 201/409 وtoken response للـ clients القديمة، وبيسترجع خطر enumeration طول فترة التوافق. اتغيّر assertion التسجيل القديم والفـ fixture login عشان يجربوا العقد الجديد.
- الحسابات `LEGACY` تفضل unverified. الانتقال المخطط هو دعوة للتحقق أولًا، ومراقبة نجاحه، وبعد اعتماد rollout منفصل تحويل باقي `LEGACY` إلى `PENDING`. ممنوع backfill يعلّم البريد verified تلقائيًا.
- OWASP A01/A07 عبر RBAC وsession revocation، A02/A04 عبر production gate وفصل مفاتيح JWT/OTP/outbox، A05 عبر bound SQL وDTOs، A06/A08/A10 عبر dual approval وtransaction guards وتمريرة read-only للحالات المبهمة، A09 عبر append-only audit وredacted security events جاهزة للربط بالـ alerts. حدود الطلبات لكل موظف محلية للـ instance. [OWASP Top 10:2025](https://top10.owasp.org/2025/en/)
- راجعت Angus Mail 2.0.5 وقارنتها بإصلاح CVE-2025-7962 الموجود من 2.0.4. المراجعة المركّزة دي ما تغنيش عن SCA scanning مُحدّث لكل dependency مباشرة أو transitive. [Angus 2.0.4 release](https://github.com/eclipse-ee4j/angus-mail/releases/tag/2.0.4) · [Angus 2.0.5 release](https://github.com/eclipse-ee4j/angus-mail/releases/tag/2.0.5) · [NVD](https://nvd.nist.gov/vuln/detail/CVE-2025-7962)

## Verification والـ blockers

آخر Gradle build نجح، والنتيجة **27 passed، 0 failed، 0 skipped**. الـ 23 اختبار السابقين ضمن النتيجة، مع تعديل الـ registration assertions للعقد الأمني الموثق. V1–V24 وHibernate validation وترقية fixture من V17 اتنفّذوا على PostgreSQL 18 معزولة. الـ providers HTTP mocks والـ SMTP test mailbox. [Gradle test report](build/reports/tests/test/index.html)

- الاختبارات المضافة بتغطي صلاحيات الأدوار السبعة والعميل، invitation replay، privileges escalation، التعديلات المتزامنة للـ super admins، grant rollback وsession revocation، customer paging/filters/suspension، booking details/history/reconciliation، financial dual approvals وفلترة الـ audit، والـ notification dedupe وافتراضية Sandbox.
- Duffel/LiteAPI sandbox credentials وإعدادات SMTP وbootstrap account غير متاحة في بيئة التنفيذ. ما حصلش supplier smoke أو SMTP حقيقي. لسه مطلوب staging migration على بيانات ممثلة، MFA، dependency scan كامل وmonitoring، provider telemetry كاملة، وتحديد مسار manual review لحالات التنفيذ غير المؤكدة. مفيش real booking أو real payment اتنفذ.
- الإدارة جاهزة للتحقق في dev/test. مفاتيح الإنتاج وMFA وتجربة supplier والـ SMTP لازم تتراجع قبل النشر.

## Git checkpoint proposal

خلي checkpoint مقسوم على foundation/booking/finance/accounts السابقة، وبعدها V24 مع admin/security/notification/tests والتقرير الحالي. قبل staging راجع الملفات بالاسم، خصوصًا الـ untracked Java ومigrations V14–V24، واستبعد `ssx` وملفات `build/` وتكوينات الـ secrets. راجع `git diff --cached --check` وملفات الـ staged بعد موافقتك على تقسيم الـ checkpoints. ما اتعملش staging أو commit أو push أو merge.
