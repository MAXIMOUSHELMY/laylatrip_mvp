# LaylaTrip Payment, Finance and Passport Protection

30 نوفمبر 2026. التنفيذ على الـ working tree الحالي، باستخدام Java 25 وSpring Boot وPostgreSQL 18. [التقدم الحالي](LAYLATRIP-PROGRESS.md) · [مرحلة الحجز](LAYLATRIP-BOOKING-REPORT.md)

## الدفع والـ booking

- الـ `PaymentGateway` له implementation محلي `SANDBOX_SIMULATED`. المسارات الخارجية للـ payment محتاجة opt-in بـ `PAYMENT_SANDBOX_ENABLED`، والـ default بيتبع sandbox checkout. الطلبات بتقبل المبلغ والعملة وخيار محاكاة الرفض في authorization. الـ DTO بيرفض الحقول الإضافية، والـ backend مفيهوش card processing أو storage.
- Checkout بيسجّل payment intent وsimulated authorization مع حجز الـ offer في transaction واحدة. تأكيد الحجز بيعتمد على supplier lookup مستقل وبعده الـ simulated capture. فشل المورد المؤكد بيلغي authorization، أو يعمل simulated compensation refund للرصيد المتبقي لو الدفع كان captured بالفعل. الـ unknown outcome يحتفظ بالحالة لحد ظهور دليل.
- الـ payment amount والعملة جايين من booking snapshot. بنقارن القيم من العميل بالقيم المؤكدة على السيرفر. لكل booking payment محلي واحد. بنقفل صف الحجز والـ payment وقت التعديل، وبنربط الـ idempotency key بالعملية والمبلغ. refunds بتتخصم من نفس الـ captured balance، وتكرار نفس المفتاح ما بيعملش refund تاني. كل عملية ليها transaction reference وhistory.
- Manual sandbox intents للحجوزات `PENDING`. Capture بيشترط `CONFIRMED`. Refund بطلب المستخدم متاح للحجز `CANCELED` أو `REJECTED` بالـ captured balance المتاح. تأكيد إلغاء المورد بيسجّل حالة مستقلة ويتحفظ في الـ ledger. مبلغ الإلغاء أو الـ supplier refund بيحتاج دليل مستقل.
- الـ signed webhook بيستخدم HMAC-SHA256 على `timestamp + "." + raw JSON body`، وبيتحقق من freshness خلال 5 دقايق. الرسالة بتتربط بالـ booking والـ payment reference والمبلغ والعملة. نفس event ID ونفس الـ body بيرجعوا 204 من غير تكرار، وتغيير الـ body تحت نفس ID بيرجع conflict. استلام receipt وتطبيق الأثر في نفس transaction. مفتاح sandbox webhook منفصل في `PAYMENT_SANDBOX_WEBHOOK_KEY_BASE64`.
- الـ reconcile بيراجع `SIMULATED_UNKNOWN` من غير إعادة authorization. الـ simulator بيرجع unknown في غياب دليل، وsigned sandbox events تقدر تحسمه لما الحالة تسمح. عمليات الـ capture والـ void والـ refund هنا عمليات ledger محلية. أي production adapter هيحتاج dispatch وstatus lookup وwebhook contract منفصل قبل توصيله.

[PaymentGateway.java](src/main/java/LaylaTrip/payment/workflow/PaymentGateway.java) · [PaymentWorkflow.java](src/main/java/LaylaTrip/payment/workflow/PaymentWorkflow.java) · [SandboxWebhookController.java](src/main/java/LaylaTrip/payment/workflow/SandboxWebhookController.java)

## API endpoints

| Method | Path | Contract |
| --- | --- | --- |
| POST | `/api/flights/bookings/price` | Owner-scoped quote بـ `offerReference`. |
| POST | `/api/hotels/bookings/price` | Owner-scoped quote بـ `prebookSessionId`. |
| POST | `/api/bookings/{id}/payments/intent` | `Idempotency-Key` مع `amount` و`currency`. |
| POST | `/api/bookings/{id}/payments/authorize` | نفس الـ contract، و`simulateFailure` اختياري. |
| POST | `/api/bookings/{id}/payments/capture` و`/void` و`/refund` | نفس المفتاح والمبلغ والعملة حسب allowed state. |
| GET | `/api/bookings/{id}/payments` و`/history` | Payment status والـ transaction references للمالك. |
| POST | `/api/bookings/{id}/payments/reconcile` | مراجعة الحالة من غير إعادة عملية مالية. |
| POST | `/api/payments/webhooks/sandbox` | Signed sandbox JSON فقط مع `X-Sandbox-Timestamp` و`X-Sandbox-Signature`. |
| GET | `/api/admin/finance` | ملخص حسب العملة، بصلاحية ADMIN. |
| POST | `/api/admin/travelers/passports/migrate` | ADMIN يعالج لحد 100 صف في batch واحدة، والرد count فقط. |

## الحسابات المالية

- قواعد flight وhotel منفصلة. `app.finance.<flight|hotel>.markup-percent` نسبة عامة للنوع. تحت نفس الـ prefix، أضف currency ثم `markup` أو `service-fee` أو `discount` أو `tax` أو `additional-charge` أو `provider-commission` أو `processing-fee`. إعدادات الأسعار الإضافية بتبدأ من صفر. الـ provider commission والـ processing fee يفضلوا غير معروفين لو مفيش قيمة معتمدة.
- Selling price = supplier quote + fixed markup + percentage markup + service fee + tax + additional charge − discount. الـ supplier call بيحتفظ بالـ supplier amount، والـ payment intent بياخد الـ selling price. الـ snapshot immutable بعد الإنشاء.
- الحساب بـ BigDecimal. بنرفض المبلغ اللي دقته أكبر من minor unit للعملة أو أكبر من دقة الـ storage. الـ percentage اللي يطلع كسر غير قابل للتمثيل يرفض الـ quote بدل التقريب. التقارير بتتجمع حسب العملة من غير exchange rates.
- التقرير بيجمع simulated capture والـ simulated refunds مرة واحدة لكل payment. بيطلع estimate قبل التكاليف غير المعروفة، وestimated gross profit لو الـ processing fee والـ provider commission معروفين لكل صف. الـ estimate بيستخدم supplier quote والـ quoted tax من الـ immutable snapshot، وبيخصم refunds المسجلة. أي actual supplier credit أو tax adjustment لسه غير متحقق، عشان كده الـ estimate يفضل تقديري. الـ legacy rows من غير snapshot بتظهر في simulated totals وتخلي الـ estimate غير متاح للمجموعة لما مفيش معلومات كفاية.
- `realRevenueRecognized` و`realizedProfitRecognized` صفر للـ simulator.

[BookingFinance.java](src/main/java/LaylaTrip/finance/BookingFinance.java)

## الـ migrations وPassport protection

- [V21](src/main/resources/db/migration/V21__sandbox_payment_finance.sql) بتضيف append-only financial snapshots وpayment operations وwebhook receipt deduplication وrefund transaction uniqueness للـ simulator.
- [V22](src/main/resources/db/migration/V22__traveler_passport_envelopes.sql) بتضيف ciphertext وkey ID وconstraint تمنع plaintext وciphertext في نفس الصف. V1–V20 ماتعدّلوش.
- Traveler create/update بيستخدم AES-256-GCM مع nonce عشوائي، وAAD بيربط الـ envelope بالـ user والـ traveler. الـ APIs بترجع `passportSaved` بس من ناحية محتوى رقم الباسبور. Passport number القديم يفضل متاح للـ batch migration فقط، من غير API أو JPA getter.
- إعدادات التشغيل `PASSPORT_ACTIVE_KEY_ID` و`PASSPORT_KEYRING`. الـ keyring عبارة عن قائمة `id:base64` مفصولة بفواصل، من secret store. للـ rotation، حمّل المفتاحين وحدّد الـ active ID الجديد، شغّل batches لحد ما يبقى مفيش صفوف محتاجة معالجة، واحتفظ بالمفاتيح القديمة حسب backup retention. كل batch بتتحقق من GCM tag، وفشل التحقق بيرجع الـ batch من غير partial writes.
- شغّل backfill بعد توحيد نسخة الـ writers. الـ schema بتحتفظ بعمود plaintext للـ migration. النسخ الاحتياطية وWAL القديمة ممكن تفضل فيها بيانات سابقة، فتحتاج retention ومراجعة مستقلة. الـ booking الخاص برحلات بتطلب passport لسه متوقف لحد اعتماد مسار supplier document handling.

[PassportVault.java](src/main/java/LaylaTrip/traveler/service/PassportVault.java) · [PassportMaintenance.java](src/main/java/LaylaTrip/traveler/service/PassportMaintenance.java)

## Security review

مراجعة مسارات الدفع والإدارة الجديدة على [OWASP Top 10:2025](https://top10.owasp.org/2025/).

| المجال | اللي متغطّي والمتبقي |
| --- | --- |
| A01 وA07 | Ownership بالـ JWT على payment routes، ADMIN للـ finance والـ backfill، signed webhook بدل JWT على callback المحدد، وحدود طلبات في التطبيق. راجع trusted proxy وshared limits قبل scale-out. |
| A02 وA04 | Sandbox opt-in ومفاتيح منفصلة وread محدود للـ webhook body. الـ production key access والـ rotations والـ TLS محتاجين تحقق في deployment. |
| A03 وA08 | مفيش dependency جديدة. Migrations وappend-only ledger وsigned events بيدعموا integrity. Dependency scanning وprovenance لسه مطلوبين. |
| A05 | Bound parameters للعمليات والـ report. Payment request بيرفض حقول غير معروفة. |
| A06 وA10 | فصل supplier confirmation عن payment، compensation عند فشل مؤكد، webhook deduplication، وstate locking. الحالات غير المؤكدة تفضل مفتوحة للمراجعة. |
| A09 | Redacted payment operation events، وgeneric audit events لرفض webhook ولمعالجة batch. ربط الـ alerts بالـ monitoring لسه مطلوب. |

## Reconciliation runbook

1. راجع booking/payment history والـ transaction reference المسجل. لو الـ booking attempt عنده supplier reference، استخدم reconciliation endpoint لقراءة حالة المورد. لو المرجع مش موجود، استخدم الـ supplier support/correlation ومن غير إعادة إنشاء الحجز.
2. لو الدفع `SIMULATED_UNKNOWN`، استخدم payment reconcile وافصل supplier outcome عن payment outcome. signed sandbox event هو الدليل المتاح لتسوية النتيجة في البيئة دي. أي source حقيقي مستقبلي لازم يتراجع عقده بشكل مستقل.
3. بعد فشل حجز مؤكد، راجع الـ simulated void أو compensation refund والرصيد المتبقي. الإلغاء أو timeout وحده ما يثبتش supplier credit أو refund. احتفظ بالـ event وtransaction references في التحقيق من غير raw payloads أو بيانات المسافرين.

## Verification والـ blockers

آخر Gradle build نجح و**17 passed، 0 failed، 0 skipped** بحسب XML و[Gradle test report](build/reports/tests/test/index.html). اتختبر clean migration لـ V1–V22 وHibernate validation وترقية fixture من V17. الـ test harness بيرجّع schema الاتصال بعد تجربة الترقية عشان باقي الاختبارات تفضل معزولة عن الـ fixture. PostgreSQL 18 معزولة والـ travel providers mocked. الـ suite بتغطي 12 اختبار أساسي بالإضافة لاختبارات authorization وrefund concurrency والـ webhook والـ reconciliation والـ finance والـ passport vault والـ compensation. بيانات passport في الاختبارات synthetic.

متغيرات Duffel وLiteAPI sandbox ماكانتش متاحة، فـ supplier smoke tests الفعلية لسه ناقصة. اختيار production gateway، real settlement/reconciliation، معاملة ضرائب وsupplier credits من بيانات مؤكدة، key management deployment، وتجربة upgrade على بيانات ممثلة لسه مطلوبين. قاعدة التطوير خارج الاختبارات. مفيش real bookings أو real payments.
