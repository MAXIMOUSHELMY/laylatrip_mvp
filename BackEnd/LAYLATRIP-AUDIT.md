# LaylaTrip Backend Audit

مراجعة النسخة قبل تنفيذ الإصلاحات يوم 30 نوفمبر 2026. الفرع وقت المراجعة `feature/hotel-search` عند `4329c4b`. نتائج الإصلاحات والاختبارات اللاحقة في [LAYLATRIP-PROGRESS.md](LAYLATRIP-PROGRESS.md).

## Git والـ build

- راجعنا 75 ملف Java، بما فيهم test واحد، و17 Flyway migration. الموديولات الموجودة هي auth، user، traveler، flight، hotel، provider، location، booking، payment، وAI.
- الـ working tree كان فيه 8 ملفات tracked متعدّلة. الـ untracked شملت flight ownership service، وhotel وtraveler files، وV14–V17، و`ssx`. الـ untracked code والمigrations جزء من النسخة المحلية ومش موجودين في `HEAD`.
- `gradlew.bat compileJava compileTestJava --rerun-tasks --offline --console=plain` نجح على Java 25 مع deprecated API warning.
- `gradlew.bat compileJava compileTestJava test --offline --console=plain` فشل. اختبار `contextLoads` الوحيد وصل لـ Flyway، وPostgreSQL رد بـ SQLSTATE `28P01`. خدمة PostgreSQL 18 كانت شغّالة ومتغيرات الـ credentials المطلوبة غايبة من بيئة المراجعة. الـ migrations والـ Hibernate validation ما اتنفذوش في التشغيل ده. `src/test/java/LaylaTrip/BackendApplicationTests.java:6` في نسخة المراجعة.
- VS Code Java Language Server سجّل diagnostics قديمة في `src/main/java/LaylaTrip/flight/controller/FlightRevalidationController.java:23` وextension bundle loading failure. آخر تسجيل للملف كان صفر problems، والـ fresh compile نجح. نص باقي الـ Problems panel ماكانش متاح.

## حالة التنفيذ قبل الإصلاحات

| Feature | الحالة وقت المراجعة |
| --- | --- |
| Auth وJWT | Registration/login/me وBCrypt وrole mapping موجودين. JWT مدته ساعة مع issuer validation. `src/main/java/LaylaTrip/auth/controller/AuthController.java:25`، `src/main/java/LaylaTrip/config/SecurityConfig.java:50` |
| Flight | Duffel search وone-way/round-trip وadults/children/infants وfiltering وpersistence وrevalidation موجودين. Flight revalidation بيعمل lookup بالـ user قبل طلب Duffel. `src/main/java/LaylaTrip/flight/service/FlightSearchService.java:30`، `src/main/java/LaylaTrip/flight/service/FlightRevalidationService.java:59` |
| Hotel | LiteAPI search وrooms/rates/taxes وcancellation parsing وhotel ownership وprebook price verification موجودين. `src/main/java/LaylaTrip/provider/hotel/LiteApiHotelProvider.java:186`، `src/main/java/LaylaTrip/hotel/service/HotelPrebookService.java:54` |
| Travelers | CRUD مع user-scoped queries وحماية حذف الـ traveler المربوط بحجز. `src/main/java/LaylaTrip/traveler/controller/TravelerController.java:17`، `src/main/java/LaylaTrip/traveler/service/TravelerService.java:158` |
| Booking، payments، وAI | جداول وentities وrepositories. الـ business workflows لسه ناقصة. `src/main/resources/db/migration/V6__create_booking_tables.sql:1`، `src/main/resources/db/migration/V7__create_payment_tables.sql:1`، `src/main/resources/db/migration/V8__create_ai_tables.sql:1` |

نجاح search وrevalidation وdirect prebook السابق في sandbox حسب وصف صاحب المشروع. الـ audit قبل الإصلاحات أكد compilation فقط.

## المخاطر بالأولوية

- **Critical release blocker:** فشل smoke test قبل startup، فمفيش إثبات إن Flyway وHibernate والـ API شغالين مع بعض. مفيش Critical security vulnerability مؤكدة من الـ review. `src/test/java/LaylaTrip/BackendApplicationTests.java:6`.
- **High:** test startup بيعتمد على إعدادات الـ development ومفيش قاعدة معزولة. Flight persistence والـ grant في transactions مختلفة، فممكن يحصل partial state. `ON CONFLICT DO NOTHING` ممكن يخلّي السعر والـ expiry قدام رغم استلام قيم أحدث. `src/main/java/LaylaTrip/flight/service/FlightSearchService.java:40`، `src/main/java/LaylaTrip/flight/service/FlightPersistenceService.java:76`.
- **High:** prebook retries ممكن تنشئ أكثر من session أو provider request. مدة الـ hotel offer والـ session محلية، وسلوك المورد محتاج تحقق. `src/main/java/LaylaTrip/hotel/service/HotelPrebookService.java:200`، `src/main/java/LaylaTrip/hotel/service/HotelPersistenceService.java:55`.
- **High:** DEBUG وTRACE وerror messages مفعّلين، ومفيش application rate limiting أو sandbox guard موحّد. `src/main/resources/application.properties:19`، `src/main/java/LaylaTrip/config/SecurityConfig.java:96`.
- **Medium:** JWT roles بتفضل لحد expiry، ومفيش audience validation أو revocation ظاهرين. عزل الـ accounts متغطّي في SQL لكنه كان من غير automated negative tests. `src/main/java/LaylaTrip/auth/service/JwtService.java:27`، `src/main/java/LaylaTrip/traveler/service/TravelerService.java:103`.
- **Medium:** Passport number موجود كـ plaintext على مستوى الـ schema. Traveler response بيستخدم مؤشر وجوده. سياسة الوصول للرقم والـ retention وحماية الـ backups محتاجة مراجعة. `src/main/resources/db/migration/V2__create_travelers.sql:8`، `src/main/java/LaylaTrip/traveler/service/TravelerService.java:40`.
- **Low:** deprecated API warning، وIDE diagnostics غير متطابقة مع الـ compile. `ssx` untracked وفيه مؤشرات terminal output وSQL. ما اتطبعش محتواه.

## OWASP ومراجعة الـ secrets

الكود بيربط ownership بالـ JWT subject وبيمنع الوصول افتراضيًا إلا للـ routes المصرّح بيها. الـ SQL اللي اتراجع في مسارات الملكية بيستخدم bound parameters. أهم المخاطر كانت Security Misconfiguration، Authentication Failures، عدم وجود اختبارات لـ Broken Access Control، وحماية Passport PII. الـ config بتقرأ الـ credentials من environment variables. Pattern scan على الملفات والـ Git history المتاح ماطلعش matches لأنماط المفاتيح والـ tokens اللي اتفحصت، وده فحص محدود. تقارير dependencies وruntime security testing ماكانتش متاحة. `src/main/resources/application.properties:4` و`:16`، `src/main/java/LaylaTrip/config/SecurityConfig.java:96`، `src/main/java/LaylaTrip/flight/service/FlightRevalidationService.java:70`.

## قاعدة البيانات

- V16 أضافت `user_id` nullable من غير backfill، وV17 أضافت grants table من غير بيانات الـ offers القديمة. الـ legacy offers من غير owner أو grant بترجع 404 في المسارات المحمية. `src/main/resources/db/migration/V16__hotel_prebook_sessions.sql:1`، `src/main/resources/db/migration/V17__flight_offer_ownership.sql:1`.
- `travel_providers.api_identifier` مستخدم كـ lookup من غير uniqueness. هوية الفندق مبنية على city وreference من غير provider ID. V10/V11/V15 محتاجين upgrade test على بيانات فيها duplicates. `src/main/resources/db/migration/V3__create_locations_and_providers.sql:20`، `src/main/resources/db/migration/V15__hotel_search_indexes.sql:1`.
- V14 غيّرت hotel offer reference لـ TEXT والـ entity اتعدّلت معاه. Hibernate validation وحده ما بيختبرش جداول ومسارات JDBC المباشرة. `src/main/resources/db/migration/V14__register_liteapi_provider.sql:1`، `src/main/java/LaylaTrip/hotel/entity/HotelOffer.java:28`.
- `TIMESTAMP` من غير timezone مع خلط UTC وJVM time، وNUMERIC(12,2) ممكن يقيّد أسعار عملات مختلفة. `src/main/resources/db/migration/V4__create_flight_tables.sql:20`، `src/main/java/LaylaTrip/user/entity/User.java:99`، `src/main/resources/db/migration/V16__hotel_prebook_sessions.sql:16`.

## الـ roadmap والـ release readiness

1. قاعدة PostgreSQL 18 معزولة، clean migrations وupgrade وHibernate validation، وبعدها automated tests للـ auth وtraveler والـ ownership والـ expiry والـ retry على mocks.
2. أصلح transaction boundaries والـ stale flight prices والـ hotel prebook idempotency، وراجع timestamps والعملات والـ legacy identity. بعدها راجع sandbox flows.
3. Unified booking وstatus وidempotency وDuffel orders وLiteAPI booking، وبعدها cancellations/refunds وpayment gateway وcommissions/profit.
4. Account verification وpassword reset وOTP من 7 أرقام، 60 ثانية، 3 محاولات غلط. Email notifications وabandoned checkout. Admin dashboard وemployee permissions وmultilingual Ask Layla وaccessibility.
5. اكمل OWASP/security testing وdependency review وCI وmonitoring وbackup/restore وdeployment plan. حدّد concurrency والـ load mix قبل اختبار هدف 100,000 مستخدم.
