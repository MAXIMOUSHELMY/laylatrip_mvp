# LaylaTrip Progress

30 نوفمبر 2026، فرع `feature/hotel-search`. التنفيذ في المشروع الحالي. تقرير الحالة الأولية في [LAYLATRIP-AUDIT.md](LAYLATRIP-AUDIT.md).

## الحالة الحالية — Final backend verification

V27 بتضيف bounded retention قابلة للتفعيل، speech adapter اختياري، required admin step-up mode، وإصلاح لنتيجة المورد المتأخرة أثناء reconciliation. Gradle نجح مع 41 اختبار functional. جولة الحمل عند 1,000 شغّلت 42 اختبار بما فيهم load scenario، وخلصت بـ3,000 طلب قراءة وصفر أخطاء ومتوسط 577.77 طلب/ثانية. افتح التقرير للحدود وخطوات التحقق الخارجي. Production لسه مقفول. [Final backend report](LAYLATRIP-FINAL-BACKEND-REPORT.md)

## سجل تاريخي — Security، Accessibility وProduction Preparation

V26 بتضيف shared rate windows اختيارية، step-up verification وإعادة استخدام proof protection، accessibility preferences، وindexes. Production مقفول ببوابة تشغيل. الاختبارات والقياسات isolated، من غير تحميل على الموردين. [Security](LAYLATRIP-SECURITY-REPORT.md) · [Performance](LAYLATRIP-PERFORMANCE-REPORT.md) · [Accessibility](LAYLATRIP-ACCESSIBILITY-REPORT.md) · [Frontend integration](LAYLATRIP-FRONTEND-INTEGRATION.md) · [Production checklist](LAYLATRIP-PRODUCTION-CHECKLIST.md)

Gradle compilation نجحت، و36 اختبار functional نجحوا، منهم الـ33 السابقين. اختبار الحمل اختياري واتشغّل منفصلًا. اتختبر Flyway V1–V26 من الصفر، وترقية قاعدة اختبار من V17، وHibernate schema validation على PostgreSQL 18 معزولة. الحمل عند 100 و500 قراءة متزامنة انتهى بصفر أخطاء، وعند 1,000 سجّل 16 خطأ اتصال من 3,000 طلب في آخر محاولة. OSV رجّع صفر matches من 109 runtime components. Production لسه مقفول. [Gradle test report](build/reports/tests/test/index.html)

## Frontend developer handover

حزمة الـ React integration بتضم OpenAPI 3.1 لـ89 مسار و100 عملية، Postman، TypeScript، وsetup وsandbox workflows. Swagger UI متاح في `dev` عبر `bootRun` واتحققنا من استجابة الصفحة والـ assets وعقد الـ API والـ CORS preflight على PostgreSQL معزولة. الـ frontend نفسه ما اتعدّلش. [Handover](frontend-handover/README.md)

## سجل تاريخي — Ask Layla

V25 بتضيف Ask Layla باستخدام OpenAI Responses API، ومحادثات وأدوات بحث ومقارنة، وSSE وتأكيد server-side للحجز والإلغاء. أحدث Gradle build نجح و33 من 33 اختبار نجحوا، بما فيهم الـ 27 اختبار السابقين. اتختبر تطبيق V1–V25 وترقية fixture من V17 وHibernate validation على PostgreSQL 18 معزولة. التشغيل الفعلي مع OpenAI في انتظار credentials وإعداد model/limits. [تقرير Ask Layla](LAYLATRIP-AI-REPORT.md)

## سجل تاريخي — Administration، RBAC وBusiness Notifications

V24 بتضيف إدارة الموظفين والعملاء والحجوزات، dashboard وaudit، وموافقات مالية منفصلة، وتوصيل إشعارات الحجز والدفع والإلغاء والـ refunds والرحلات بالـ outbox. التسجيل الحالي افتراضيًا 202 موحّد للإيميل الجديد والمكرر. صلاحيات الإدارة للـ dev/test لحد اعتماد production MFA. أحدث Gradle build نجح و27 من 27 اختبار نجحوا، مع تطبيق V1–V24 وHibernate validation وترقية fixture من V17 على PostgreSQL 18 معزولة. الـ SMTP والـ supplier sandbox smoke tests الفعلية لسه محتاجة إعدادات خارجية. [تقرير الإدارة](LAYLATRIP-ADMIN-REPORT.md)

## سجل تاريخي — Account security وNotifications

V23 بتضيف إدارة الحساب والجلسات والـ OTP والـ email outbox والـ checkout reminders. الحسابات القديمة ليها وضع توافق من غير اعتبار الإيميل verified. الـ Gradle build نجح و23 من 23 اختبار نجحوا، بما فيهم الـ 17 اختبار السابقين. V1–V23 وHibernate validation وترقية fixture من V17 اتختبروا على PostgreSQL 18 معزولة. SMTP والـ supplier smoke tests الفعلية لسه محتاجين إعدادات وcredentials خارجية. [تقرير الحسابات والإشعارات](LAYLATRIP-ACCOUNT-NOTIFICATION-REPORT.md)

## سجل تاريخي — Payment وFinance وPassport protection

الـ sandbox payment workflow والـ immutable financial ledger والـ passport encryption/rotation مضافين في V21–V22. آخر Gradle build نجح و17 من 17 اختبار نجحوا، بما فيهم الـ 12 اختبار السابقين. اتحقق startup على V1–V22 وترقية fixture من V17 وHibernate validation. الـ simulated payments منفصلة عن supplier confirmation والـ revenue الفعلية. التفاصيل والـ API والنتائج الحالية في [LAYLATRIP-PAYMENT-REPORT.md](LAYLATRIP-PAYMENT-REPORT.md). الأقسام تحت بتحتفظ بنتائج مراحل الـ booking والـ foundation وقت تنفيذها.

## تحديث مرحلة الـ sandbox checkout (سجل تاريخي)

اتنفّذ booking workflow وV20 وsafe hotel prebook reconciliation على نفس المشروع. الـ Gradle build نجح و12 من 12 tests نجحوا على PostgreSQL 18 معزولة، بما فيهم التسع اختبارات الأساسية. اتختبر clean migration لـ V1–V20 وترقية fixture من V17. الـ sandbox smoke tests الفعلية لسه متوقفة على supplier credentials. التفاصيل والـ API والمخاطر في [LAYLATRIP-BOOKING-REPORT.md](LAYLATRIP-BOOKING-REPORT.md). الأقسام التالية بتوثق baseline المراحل A–D قبل إضافة checkout.

## سجل تاريخي — Foundation A–D

- **Testing:** الـ runner بيبدأ PostgreSQL 18 جديد على loopback تحت `build`، وبيوقفه بعد الاختبار. الـ suite بتتحقق من إصدار PostgreSQL والـ cluster marker قبل توصيل Spring أو Flyway. قاعدة التطوير خارج مسار التشغيل. الـ provider HTTP requests بتروح لـ loopback stubs، والـ JWT test key والـ provider fixtures بتتولد محليًا. `run-integration-tests.ps1:1`، `src/test/java/LaylaTrip/PostgresTestEnvironment.java:24`.
- **Flights:** طلب Duffel بيخلص قبل transaction حفظ الـ offers والـ segments والـ ownership. فشل تسجيل الـ ownership بيرجّع كل كتابات الـ transaction. تكرار نفس offer reference بيحدّث السعر والعملة والـ expiry والـ itinerary، مع منع snapshot أقدم من الكتابة فوق Snapshot أحدث بحسب وقت الاستلام المحلي. `src/main/java/LaylaTrip/flight/service/FlightSearchService.java:29`، `src/main/java/LaylaTrip/flight/service/FlightPersistenceService.java:28` و`:82`.
- **Hotels:** الـ prebook بيعمل ownership lookup الأول. قاعدة البيانات بتحجز attempt واحدة لكل user/provider/offer reference، حتى لو المرجع ظهر في search تاني. الـ request المتزامنة بتاخد 409. الـ retry بعد النجاح بيرجع نفس session. Provider timeout أو response غير مؤكدة بتقفل المحاولة قدام الإرسال التلقائي المتكرر. إنشاء الـ session وتسجيل النجاح في transaction واحدة. `src/main/java/LaylaTrip/hotel/service/HotelPrebookService.java:56` و`:130`، `src/main/java/LaylaTrip/hotel/service/HotelPrebookAttempts.java:25`.
- **Expiration وmoney:** Hotel prebook بيرجع نوع المهلة `LOCAL_REPLAY_DEADLINE`. المهلة محلية ومحدودة بخمس دقايق أو نهاية مهلة الـ offer، أيهما أقرب. الـ response اللي يوصل متأخر بيتسجل لتفادي التكرار والعميل بياخد 410 لو انتهت المهلة. الـ connection session والـ entity timestamps المعنية بقت UTC. أوقات إقلاع وهبوط الرحلات لسه محفوظة كـ airport-local times. أسعار الـ offers بتتقبل لو العملة معروفة والمبلغ ممكن يتخزن بدقة في الـ schema الحالية، من غير rounding ضمني. `src/main/java/LaylaTrip/hotel/service/HotelPrebookService.java:130` و`:237`، `src/main/resources/application.properties:10`، `src/main/java/LaylaTrip/provider/ProviderMoney.java:11`.

### الـ migrations في المرحلة التاريخية

| Migration | تغيير البيانات |
| --- | --- |
| [V18](/D:/LaylaTrip-MVP/backend/backend/src/main/resources/db/migration/V18__scope_hotel_identity_to_provider.sql:1) | Unique constraint على provider identifier. الـ hotel upsert بقى scoped بالـ provider والمدينة والـ external reference. الـ backfill بيحدد provider لما عروض الفندق القديمة تشير لمورد واحد. الصفوف اللي ملكيتها غامضة بتحتفظ بالـ IDs والـ foreign keys وprovider يفضل nullable فيها. الـ prebook lookup له index يدعم الـ long references، مع exact equality بعد الـ hash filter. |
| [V19](/D:/LaylaTrip-MVP/backend/backend/src/main/resources/db/migration/V19__hotel_prebook_attempts.sql:1) | Durable attempts وحالات PENDING/UNKNOWN/UNAVAILABLE/COMPLETED. الـ backfill بيسجل آخر session قديمة لكل user/provider/reference معروف. الـ attempt key مبني على SHA-256 للـ reference الطويل. |

V1–V17 فضلت زي ما كانت. V18 بترفض duplicate provider identifiers لو موجودة بالفعل، عشان ما تتدمجش سجلات provider لها روابط مختلفة تلقائيًا.

### Compilation والـ tests وقت المرحلة

- Java 25 وGradle compilation للـ main والـ test نجحوا. Deprecated API warnings لسه موجودة.
- تشغيل PostgreSQL 18 المعزول طبّق V1–V19 من الصفر، وSpring Boot بدأ مع `ddl-auto=validate`. اختبار مستقل داخل database الاختبار بدأ من V17 populated fixture وطبّق V18–V19 واتأكد من legacy hotel identity والـ prebook session وعزل provider identity.
- **نتيجة الـ suite بعد إضافة اختبار الترقية: 9 passed، 0 failed، 0 skipped.** النتائج من `build/test-results/test/TEST-LaylaTrip.BackendApplicationTests.xml`. التفاصيل في [تقرير Gradle](build/reports/tests/test/index.html).
- التغطية شملت registration/login/duplicate email/invalid credentials، JWT ناقص أو منتهي، ADMIN route fixture، traveler CRUD والعزل، flight search round trip مع طفل ورضيع، flight offer ownership/refresh/expiry/price-change/rollback، hotel multi-room search مع أطفال، owner/non-owner، prebook replay/concurrency/expired offer، provider 502 وtimeout من غير resend، وprovider per-user rate limit.
- إعادة التشغيل من جذر المشروع على Windows بـ `powershell.exe -NoProfile -File .\run-integration-tests.ps1 -PostgresBin <PostgreSQL-bin>`. استخدم `-Offline` لو dependencies موجودة في الـ cache. الـ execution policy المحلي لازم يسمح بتشغيل الـ runner. `gradlew test` لوحده بيعمل skip للـ suite المعزولة من غير opt-in. الـ runner بيستخدم port 55483. الـ cluster مؤقت وبيسمع على localhost فقط، والملفات المولَّدة بتفضل تحت `build`.

### Security وOWASP وقت المرحلة

الـ review مبني على الكود والـ automated coverage المتاحة، وفق تصنيف [OWASP Top 10:2025](https://top10.owasp.org/2025/).

| الفئة | النتيجة والمتبقي |
| --- | --- |
| A01 Broken Access Control | اختبرنا عزل flight/hotel/traveler والـ admin matcher بحسابات منفصلة. الـ admin endpoint المستخدم test fixture. |
| A02 Security Misconfiguration | اتشال DEBUG/TRACE من app config، وerror messages والـ stack traces والـ binding details بقت مخفية افتراضيًا. مسارات Duffel/LiteAPI بتقبل sandbox-format credentials، والـ automated tests بتحوّل كل provider URLs للـ stub. راجع external logging overrides وTLS والـ production proxy config. |
| A03 Software Supply Chain Failures | التغييرات استخدمت dependencies المشروع الحالية. Dependency/SBOM scanning والـ CI provenance لسه ناقصين. |
| A04 Cryptographic Failures | JWT HMAC key من environment والـ test key مؤقت. Passport column لسه plaintext. خطة التشفير تحت. |
| A05 Injection | الـ runtime SQL بيربط identifiers والـ references كـ parameters. تم اختبار أهم قيود DB، والمراجعة مش scan شامل. |
| A06 Insecure Design | Flight writes والـ ownership atomic، والـ prebook reservation durable، والـ ambiguous attempts بتتقفل من غير blind retry. |
| A07 Authentication Failures | JWT بيشترط expiration وpositive numeric subject مع signature وissuer validation. Rate limit محلي على login/register بالـ remote IP، وعلى search/prebook/revalidate بالـ account. التوكنات الموجودة فضلت متوافقة. Audience/revocation لسه محتاجين rollout متوافق. |
| A08 Software or Data Integrity Failures | اتختبر Flyway validation وupgrade، والـ schema بتحط CHECK constraint على اتساق حالة الـ attempt مع session ID. Supply-chain signing وrelease provenance لسه ناقصين. |
| A09 Security Logging and Alerting Failures | تفاصيل errors الحساسة متشالة من الـ client responses. لسه مطلوب redacted security events وalerts لارتفاع 429/5xx ولـ stuck attempts من غير تسجيل tokens أو passport numbers. |
| A10 Mishandling of Exceptional Conditions | نتائج timeout والـ ambiguous provider responses مش بتتشغل تاني تلقائيًا. Database errors بترجع رسالة عامة. لسه مطلوب reconciliation وrunbook واضح للـ stuck attempts. |

### Passport encryption rollout

بعد تحديد key management للـ production، أضف migration جديدة فيها nullable ciphertext وkey version. خزّن القيم الجديدة بـ authenticated encryption مع nonce منفصل لكل encryption واربط الـ ciphertext بالـ traveler والـ field عبر associated data. خلي القراءة تقدر تتعامل مع الـ legacy rows أثناء backfill، واعمل backfill على دفعات قابلة لإعادة التشغيل مع التحقق من فك التشفير من غير تسجيل القيمة. بعد تأكيد اكتمال الـ backfill وتوافق الـ readers والـ backup/restore، أوقف قراءة وكتابة الـ plaintext ونضّف العمود بخطوة منفصلة. الـ key خارج DB وGit. الـ rollout ده لسه تصميم.

### الملفات المعدّلة في المرحلة دي

- `build.gradle`، `src/main/resources/application.properties`.
- `src/main/java/LaylaTrip/config/SecurityConfig.java`، `src/main/java/LaylaTrip/exception/GlobalExceptionHandler.java`.
- `src/main/java/LaylaTrip/flight/service/FlightSearchService.java`، `FlightPersistenceService.java`، `FlightRevalidationService.java` في نفس الـ directory.
- `src/main/java/LaylaTrip/hotel/service/HotelPersistenceService.java` و`HotelPrebookService.java`، و`src/main/java/LaylaTrip/hotel/entity/Hotel.java`.
- `src/main/java/LaylaTrip/provider/flight/DuffelFlightProvider.java`، `src/main/java/LaylaTrip/provider/hotel/LiteApiHotelProvider.java`، `src/main/java/LaylaTrip/provider/entity/TravelProvider.java`، `src/main/java/LaylaTrip/user/entity/User.java`.
- `src/test/java/LaylaTrip/BackendApplicationTests.java`.

### الملفات الجديدة

- `run-integration-tests.ps1`، `src/test/java/LaylaTrip/PostgresTestEnvironment.java`.
- `src/main/java/LaylaTrip/config/ApiRateLimitFilter.java`، `src/main/java/LaylaTrip/hotel/service/HotelPrebookAttempts.java`، `src/main/java/LaylaTrip/provider/ProviderMoney.java`.
- V18 وV19 تحت `src/main/resources/db/migration/`، و`LAYLATRIP-AUDIT.md`، والتقرير ده.

ملفات الـ working tree الموجودة قبل المرحلة فضلت محفوظة. `ssx` لسه untracked، وما اتعملش staging أو commit أو push أو merge.

### المخاطر والمهام المسجلة وقت المرحلة

- اعمل sandbox smoke tests فعلية لـ Duffel وLiteAPI بعد توفير credentials بالطريقة المعتمدة. الـ mocks بتثبت سلوك التطبيق تجاه الـ fixtures، ولسه محتاجين تحقق من الـ supplier responses والـ expiration الحقيقي.
- جرّب upgrade على نسخة من بيانات شبيهة بالـ production واتأكد من عدم وجود provider identifiers مكررة. راجع legacy rows اللي provider ownership بتاعها غير واضح، والـ historical timestamps اللي اتكتبت بتوقيت JVM مختلف.
- الـ prebook بدون reconciliation لسه ممكن يفضل PENDING بعد crash، أو UNKNOWN بعد نتيجة مبهمة. المهلة محلية والمورد ممكن يرفض الطلب بعد كده. راجع retention وسياسة التشغيل قبل production.
- الـ rate limit per-instance. لو التطبيق ورا reverse proxy لازم يتحدد trusted address handling، ويتحدد enforcement مشترك لو التشغيل بقى على أكتر من instance.
- دقة التخزين الحالية منزلتين عشريتين. مبلغ بدقة أعلى بيتعامل كـ unsupported في المسارات الحالية. قرر العملة والدقة المطلوبة قبل widening migration أو إضافة payments.
- نفّذ passport encryption rollout وتحقق من backup/restore وretention، security monitoring، dependency scanning وCI، واعمل staging وأداء/load tests بعد تحديد concurrency ونوع الـ traffic لهدف 100,000 مستخدم.
- Unified booking وpayment workflows لسه ما اتبدأوش. باقي الـ roadmap يشمل booking status/idempotency/orders/cancellation/refunds/payments/commissions، account verification/reset/OTP وnotifications، admin/employee APIs، multilingual Ask Layla وaccessibility.

**تقييم النشر وقت مرحلة Foundation:** الأساس اتتحقق آليًا على PostgreSQL 18 مع mocks. النشر لسه محتاج supplier sandbox verification، وتجربة ترقية على بيانات ممثلة، والـ security/operations checks المتبقية.

### 2026-12-17 — Free API readiness (branch feature/free-api-readiness, local only)
- Verified repo MAXIMOUSHELMY/laylatrip_mvp: BackEnd (Java 25/Spring Boot 4, Flyway V1–V27, 142 Java files) + FrontEnd (React 19). OpenAPI: 89 paths / 100 operations.
- Free API research: Duffel test mode + LiteAPI/Nuitée sandbox are the recommended free start and are already integrated; Amadeus Self-Service closed 2026-07-17. See FREE-API-GUIDE.md.
- Fixed null-safety in Duffel/LiteAPI sandbox-key guards (fail closed 503, no NPE, no fabricated results) and added ProviderConfigurationGuardTests.
- No push, no live booking/payment/email. Sandbox smoke tests still need owner-provided test keys via environment.

## 2026-12-17 sandbox smoke tests (local machine)
- Backend started locally (Spring Boot 4.0.10, Java 25, PostgreSQL 18.6, Flyway V27).
- Duffel flight search verified: CAI->DXB 2027-01-15 returned real sandbox offers (cheapest 118.6 USD).
- LiteAPI hotel search verified: Dubai 2027-01-15 to 2027-01-18 returned offers (e.g. Rove Dubai Marina 292.39 USD).
- Exposed test credentials were rotated by owner; new values kept only in local env/session.
