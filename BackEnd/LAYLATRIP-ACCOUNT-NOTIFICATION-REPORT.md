# LaylaTrip Account Security and Notifications

30 نوفمبر 2026. التغييرات في المشروع الحالي. [التقدم الحالي](LAYLATRIP-PROGRESS.md)

## الحسابات والـ sessions

- V23 بتضيف حالات `LEGACY` و`PENDING` و`ACTIVE` و`DEACTIVATED`. الحسابات الموجودة بتفضل تشتغل بحالة `LEGACY` و`email_verified_at=NULL`. الحسابات الجديدة `PENDING`، وتقدر تدخل على profile وإدارة الحساب، واستخدام الحجز والـ travel endpoints يحتاج تفعيل.
- الـ access JWT مدته 15 دقيقة، مع issuer وaudience `laylatrip-backend` وsession ID. Spring Security بتراجع الجلسة وحالة الحساب وقت الطلب. الـ JWT القديمة من غير audience/session هتحتاج تسجيل دخول بعد الترقية.
- الـ refresh tokens عشوائية 256-bit وبتتخزن SHA-256 digest. كل استخدام بيعمل rotation. إعادة استخدام refresh token قديم بتلغي الـ session family وتسجّل event. الجلسة ليها حد أقصى 30 يوم.
- Logout بيلغي الجلسة الحالية. Password reset أو change أو verified email change أو deactivation بيلغي كل الجلسات. تغيير البريد يتطلب كلمة المرور الحالية ورمز مربوط بالبريد الجديد. الـ security history بيرجع أسماء الأحداث وأوقاتها بدون secrets.
- الـ password-reset request بيرجع نفس 202 ونفس الـ body للإيميل الموجود وغير الموجود. Login بيرجع خطأ عام. مسار التسجيل الحالي احتفظ بـ duplicate-email 409 للتوافق مع الـ API والاختبارات السابقة، وده لسه بيسمح بالـ enumeration من المسار ده.

[AccountManagement](src/main/java/LaylaTrip/account/AccountManagement.java) · [AccountSessions](src/main/java/LaylaTrip/account/AccountSessions.java) · [SecurityConfig](src/main/java/LaylaTrip/config/SecurityConfig.java)

## OTP security

- رمز من 7 أرقام بالضبط، بما فيها leading zeros. `SecureRandom` للتوليد، وصلاحية 60 ثانية بنهاية حصرية حسب injectable clock. الرمز مربوط بالشخص والغرض والـ recipient والـ challenge، وبيستخدم HMAC-SHA256 بمفتاح مستقل خارج القاعدة.
- المقارنة constant-time. PostgreSQL row locks وtransaction واحدة للـ consume وتغيير الحساب. 3 محاولات غلط كحد أقصى للـ challenge، مع حد تراكمي لكل account/purpose خلال نافذة 15 دقيقة يمنع استخدام resend كطريقة لتجديد المحاولات.
- الـ resend cooldown 30 ثانية لكل account/purpose. فيه quotas durable منفصلة للـ account والـ recipient والـ IP. الاستبدال بيبطل الرمز السابق. الـ OTP email بيتشال من الصف لو انتهت صلاحيته أو اتستهلك أو اتقفل قبل محاولة الإرسال.
- الـ plaintext OTP ما بيتخزنش في PostgreSQL وما بيرجعش من API. الـ outbox محتفظ بنسخة مشفّرة فقط لحد محاولة التسليم. الـ clock في الاختبارات بيتقدم بدون انتظار فعلي.

[OtpService](src/main/java/LaylaTrip/account/OtpService.java)

## Email outbox والـ SMTP

- `EmailService` بيدعم SMTP مع STARTTLS إجباري وتحقق من hostname، وdev discard adapter، ومزود ذاكرة للاختبارات synthetic. الـ SMTP disabled افتراضيًا. تشغيله محتاج `EMAIL_MODE=smtp` و`SMTP_SEND_APPROVED=true` وإعدادات `SMTP_HOST` و`SMTP_PORT` و`SMTP_USERNAME` و`SMTP_PASSWORD` و`SMTP_FROM`. خلي الـ credentials في secret store.
- `OTP_HMAC_KEY_BASE64` منفصل عن `EMAIL_OUTBOX_KEY_BASE64`. الـ outbox بيشفّر recipient واللغة والـ sensitive detail بـ AES-256-GCM. Retry بحد أقصى 5 محاولات وexponential backoff، وفيه claim lease وdurable delivery status وdedupe key. الـ SMTP call برّه transaction.
- المتوفر حاليًا templates عربي وإنجليزي وRTL للعربي للـ welcome والتحقق والـ OTP والـ reset وتغيير كلمة المرور، وكمان أسماء ومحتوى مبدئي للـ flight/hotel confirmation والدفع والإلغاء والـ refund والـ trip reminder. الـ account emails وabandoned checkout متوصلين بالـ outbox. باقي قوالب الحجوزات والمدفوعات جاهزة للتوصيل بالـ business events في مرحلة لاحقة.
- SMTP ما يضمنش exactly-once لو السيرفر قبل الرسالة والاتصال قطع قبل acknowledgment. الرسالة تستخدم Message-ID ثابت على retries، والـ OTP يتوقف عن الإرسال بعد expiry. وصول البريد عند recipient قبل انتهاء الـ 60 ثانية بيعتمد على المورد وسرعة التسليم.

[EmailConfiguration](src/main/java/LaylaTrip/notification/EmailConfiguration.java) · [EmailOutbox](src/main/java/LaylaTrip/notification/EmailOutbox.java) · [EmailTemplates](src/main/java/LaylaTrip/notification/EmailTemplates.java)

## Checkout reminders

- Checkout بيبدأ من عرض مملوك للمستخدم. Reminder worker بيشتغل على الـ OPEN sessions بس، للحسابات email-verified واللي اختارت reminders. `CHECKOUT_REMINDER_MINUTES` بيحدد المواعيد بعد إنشاء الـ checkout، و`CHECKOUT_RESUME_URL` محتاج HTTPS frontend URL. الـ token عشوائي ومخزن digest، صلاحيته 48 ساعة، مربوط بالمالك، وبيتبعت في URL fragment عشان ما يدخلش في server access URL.
- الخروج من checkout عبر cancel أو booking submission بيبطل الـ links. Unsubscribe أو تغيير البريد أو deactivation بيلغي الـ links. الـ scheduler بيمنع التكرار لكل موعد ويحد عدد الإشعارات لكل حساب.
- Flight resume بيجيب سعر حالي من Duffel مع expiry checks. لو اتغير، بيرجع `approvalRequired` والـ checkout ساعتها محتاج مبلغ موافق عليه يطابق السعر الجديد. الـ offer المنتهي يحتاج search جديد. Hotel resume بيرجع `NEW_SEARCH_AND_PREBOOK_REQUIRED` لأن الـ prebook القديم ما يثبتش سعر وتوافر حاليين. مفيش silent retry على supplier عمليات الحجز أو الـ prebook.

[CheckoutReminders](src/main/java/LaylaTrip/booking/checkout/CheckoutReminders.java)

## API

| Method | Endpoint | الوظيفة |
| --- | --- | --- |
| GET / PUT | `/api/account/profile` | قراءة وتحديث الاسم والتليفون واللغة وتفضيلات reminders |
| GET | `/api/account/security-history` | أحداث الأمان للحساب |
| POST | `/api/account/verification/request` و`/confirm` | إصدار رمز التفعيل واستهلاكه |
| POST | `/api/auth/password-reset/request` و`/confirm` | طلب عام، وبعده تأكيد بنفس البريد والرمز وكلمة المرور الجديدة |
| POST | `/api/account/password` | تغيير كلمة المرور مع الحالية |
| POST | `/api/account/email/request` و`/confirm` | إثبات امتلاك البريد الجديد |
| POST | `/api/account/deactivate` | تعطيل الحساب وإلغاء الجلسات |
| POST | `/api/auth/refresh` و`/logout` | تدوير التوكن وإلغاء الجلسة |
| POST | `/api/checkouts` و`/resume` | بدء checkout وإعادة فتح العرض للتحقق |
| DELETE | `/api/checkouts/{id}` | إلغاء checkout |
| POST | `/api/checkouts/unsubscribe` | إيقاف الـ reminders وإبطال الروابط |

## Migration وsecurity review

[V23](src/main/resources/db/migration/V23__accounts_otp_notifications.sql) بتضيف account state والجلسات وrefresh digests والـ security events والـ OTP state والـ rate windows والـ outbox والـ checkout sessions. V1–V22 ماتعدّلوش.

مراجعة الـ endpoints على [OWASP Top 10:2025](https://top10.owasp.org/2025/) شملت access checks وsession revocation وcryptographic keys وSQL parameter binding والـ abuse quotas والـ replay والـ redacted events وحالات فشل البريد. Dependency scanning للـ Angus Mail والـ TLS والـ trusted proxy rate-limit policies والـ retention لبيانات OTP/sessions/outbox، وalerts للـ refresh reuse والـ delivery failures لسه جزء من rollout. الإنتاج كمان محتاج إدارة مفاتيح الـ outbox بطريقة تحافظ على pending messages وقت التدوير.

## Test results والـ production blockers

الـ Gradle build نجح، و**23 passed، 0 failed، 0 skipped**، بما فيهم الـ 17 اختبار السابقين. اتختبر clean migration لـ V1–V23 وHibernate validation وترقية fixture من V17. التشغيل على PostgreSQL 18 معزولة والـ travel providers mocked والـ SMTP مقفول. [Gradle test report](build/reports/tests/test/index.html)

- تفعيل الحساب والصلاحيات والـ OTP rounds والـ refresh/reset والتغيير والإلغاء والـ outbox والـ reminders مغطّيين باختبارات synthetic. تقرير Gradle فيه نتيجة كل test.
- في بيئة التنفيذ SMTP credentials ومفاتيح OTP/outbox الخارجية وDuffel/LiteAPI credentials ماكانوش متاحين. الاختبارات ولّدت مفاتيح مؤقتة. SMTP الحقيقي محتاج موافقة تشغيل صريحة وإعدادات خارجية. مفيش رسائل حقيقية اتبعتت. Supplier sandbox credentials لازم تكون متاحة قبل التحقق من Duffel وLiteAPI خارج الـ mocks.
- قبل الإنتاج راجع عقد التسجيل العام اللي بيرجع 409، وتوصيل booking/payment/trip templates، وسياسة key rotation والـ retention، وواجهة الـ frontend لاستقبال resume fragment. مراجعة SMTP delivery الفعلية وتوقيت OTP تحت الحمل لسه مطلوبة.
