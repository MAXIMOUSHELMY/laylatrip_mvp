# LaylaTrip Sandbox Booking

## Foundation verification

- قاعدة PostgreSQL 18 معزولة، وبيانات اختبار مستقلة تحت `build`. اختبار الترقية جهّز schema عند V17 ببيانات legacy وطبّق V18–V20، واتأكد من الاحتفاظ بالـ hotel identity والـ prebook session. تشغيل منفصل للتطبيق طبّق V1–V20 من الصفر مع Hibernate validation.
- متغيرات `DUFFEL_API_TOKEN` و`LITEAPI_API_KEY` كانت غير متاحة. Search وownership وrevalidation وprebook اتختبروا على HTTP stubs. Supplier smoke tests الفعلية لسه ناقصة.
- Hotel prebook reconciliation للـ owner تنقل `PENDING` الأقدم من خمس دقايق إلى `UNKNOWN`. النتيجة غير المؤكدة تفضل مقفولة ضد resend. رجوع نتيجة مؤكدة من الـ request الأصلية يقدر يحدّث الحالة. لو prebook ID ضاع، مفيش lookup بالـ original offer reference تم التحقق من عقده في الوثائق المستخدمة. الحالات دي محتاجة supplier support. [HotelPrebookAttempts.java](src/main/java/LaylaTrip/hotel/service/HotelPrebookAttempts.java)

## مسار الحجز

1. JWT وملكية العرض بيتحقق منهم التطبيق. Flight بيقرأ عرض Duffel الحالي قبل الحجز، وhotel بيستخدم السعر من owner-scoped prebook session سارية. العميل بيوافق على amount/currency بالضبط. السعر المتغير بيرجع 409، والعميل يقدر يجيب السعر الحالي من revalidation أو prebook قبل الموافقة.
2. التطبيق بيتحقق من ملكية المسافرين، والـ passenger slots، والـ ages والـ room occupancies. Duffel passenger IDs جاية من قراءة العرض الرسمية، وبتتحفظ في traveler snapshot المشفّرة. الـ itinerary snapshot بتتحفظ مستقلة عن أي تعديلات لاحقة على صف العرض. الـ snapshot في flight مبنية على الـ itinerary المحفوظ من search.
3. transaction واحدة بتحفظ booking والـ traveler links والـ snapshot والـ event والـ provider attempt والـ simulated authorization. Unique indexes بتحجز request key لكل حساب وتحجز supplier offer/session reference مرة واحدة للـ booking kind. Payload مختلف مع نفس المفتاح بيرجع 409، ونفس الطلب بيرجع نفس الحجز وحالته الحالية.
4. الـ supplier creation والـ independent supplier lookup بيحصلوا خارج transaction. Duffel بيستخدم sandbox test balance، وLiteAPI بيستخدم sandbox `ACC_CREDIT_CARD`. التطبيق مفيهوش card input أو real payment gateway. الـ simulated authorization وحده عمره ما ينقل الحجز لـ `CONFIRMED`.
5. رد معروف بالرفض بيسجّل `REJECTED` و`SIMULATED_VOIDED`. Unknown outcome بيسجّل `UNKNOWN` مع الاحتفاظ بالـ simulated authorization. الـ reconcile يعمل supplier GET لو الـ reference معروف. لو الـ reference مفقود، الحالة تفضل `UNKNOWN` لحد ما المورد يدي دليل قابل للمراجعة. مفيش automatic resend أو customer refund.
6. Duffel cancellation بتبدأ بـ supplier quote، وبعد موافقة العميل بيتنفّذ confirm للـ quote السارية. LiteAPI بتقرأ الحالة والـ cancellation policy من المورد، وتطلب موافقة صريحة على احتمال الرسوم قبل الإلغاء. لو نتيجة الإلغاء مبهمة، الـ reconciliation بتستخدم GET، من غير تكرار mutation.

[UnifiedBookingService.java](src/main/java/LaylaTrip/booking/checkout/UnifiedBookingService.java) · [CheckoutStore.java](src/main/java/LaylaTrip/booking/checkout/CheckoutStore.java) · [SandboxBookingProvider.java](src/main/java/LaylaTrip/booking/checkout/SandboxBookingProvider.java)

## API

كل المسارات دي authenticated وowner-scoped. الـ booking submissions بتطلب `Idempotency-Key` من 8 إلى 80 حرف من الحروف والأرقام و`_` و`-`.

| Method | Path | Request / result |
| --- | --- | --- |
| POST | `/api/flights/bookings` | `offerReference`، `approvedAmount`، `approvedCurrency`، و`travelers` مرتبة زي passenger slots. كل traveler له `travelerId` و`title` و`gender` و`phone`. |
| POST | `/api/hotels/bookings` | `prebookSessionId`، `approvedAmount`، `approvedCurrency`، و`travelers` فيها `travelerId` و`room` لكل مسافر. أول traveler لازم يكون adult booking holder. |
| GET | `/api/bookings` | My bookings، حتى 50 نتيجة بكل صفحة. استخدم `before` بآخر booking ID للصفحة التالية. |
| GET | `/api/bookings/{id}` | الحالة والسعر والـ itinerary والـ confirmation reference المتاح والـ simulated payment state. |
| GET | `/api/bookings/{id}/history` | سجل الـ state transitions. |
| POST | `/api/bookings/{id}/reconcile` | قراءة مستقلة من المورد لما يكون ممكن، أو إرجاع الحالة الحالية. |
| POST | `/api/bookings/{id}/cancellation-quote` | Duffel quote أو LiteAPI cancellation terms. |
| POST | `/api/bookings/{id}/cancel` | `quote` من الخطوة السابقة، و`acceptPossibleHotelCharges: true` للـ hotel. |
| POST | `/api/hotels/prebook/reconcile` | `offerReference` ونتيجة attempt الحالية. |

مزودات الحجز sandbox opt-in بـ `BOOKING_SANDBOX_ENABLED`. Booking snapshots تحتاج إعداد `BOOKING_SNAPSHOT_KEY_BASE64` و`BOOKING_SNAPSHOT_KEY_ID` من secret store. المفتاح منفصل عن JWT. الأساس يفضل شغال لو checkout configuration غايبة. ما اتضافتش credentials للـ repo.

## Migration وملفات

[V20](src/main/resources/db/migration/V20__sandbox_checkout.sql) بتضيف request fingerprint وoffer uniqueness وsnapshots وbooking events وcancellation quote table وhotel occupancy snapshot وdeduplication للـ simulated payment. الـ legacy booking rows بتفضل مقروءة. Hotel offers المعمولة قبل occupancy snapshots بتحتاج search جديد قبل checkout. V1–V19 ماتعدّلوش.

ملفات الـ booking الجديدة في `src/main/java/LaylaTrip/booking/checkout/`. اتعدّلت إعدادات Spring Security والـ rate limiter، ومسارات hotel search/persistence/prebook للاحتفاظ بالـ occupancy وإتاحة reconciliation. الاختبارات اتضافت في `src/test/java/LaylaTrip/BackendApplicationTests.java`، والـ ephemeral sandbox configuration في `PostgresTestEnvironment.java`.

## Automated verification

آخر تشغيل للـ Gradle build على Java 25 نجح. **12 passed، 0 failed، 0 skipped** بحسب XML و[Gradle test report](build/reports/tests/test/index.html). التشغيل من خلال `run-integration-tests.ps1` على PostgreSQL 18 وبـ local HTTP stubs فقط. PostgreSQL المؤقتة اتوقفت بعد الاختبار.

التغطية الجديدة تشمل flight وhotel booking، تأكيد المورد بعد محاولة غير مؤكدة، عدم تأكيد الحجز من simulated payment، رفض السعر غير الموافق عليه، expiry، idempotency، concurrency، rollback، supplier rejection وtimeout، cancellation quotes وapproval، history، ورفض access من حساب تاني. الـ suite بتشمل التسع اختبارات الأساسية، مع تحديث توقع schema version.

## Security والـ blockers

- Checkout opt-in، supplier keys بصيغة sandbox، والـ provider transport بدون redirects. Client responses مفيهاش supplier errors الخام أو بيانات المسافرين الخاصة. الـ checkout events والـ supplier metadata فيها IDs للحجز من غير passport details.
- Private traveler snapshots بتتخزن بـ AES-256-GCM مع nonce منفصل وassociated data للمستخدم والـ request key. أي flight بيحتاج identity documents بيتوقف قبل إرسال order. Passport encryption في traveler module والـ issuing-country workflow لسه ناقصين.
- Supplier ambiguity من غير reference محتاجة reconciliation مع المورد. لازم يتحدد operator runbook ويتعمل alert للحالات القديمة. Hotel cancellation disclosure بتعرض policy المورد واحتمال الرسوم، والـ exact fee والـ refund الفعليين خارج simulated payments. تأكيد سعر hotel بيعتمد على prebook والـ booking status lookup.
- قبل production مطلوب supplier sandbox smoke tests، وتجربة upgrade على نسخة ممثلة من البيانات، ومراجعة key rotation وretention وbackup/restore وrate limiting متعدد الـ instances وsecurity monitoring. الـ checkout الحالي sandbox فقط.

## Official supplier references

- Duffel booking، إعادة قراءة العرض، والـ cancellation quote. [Create order](https://duffel.com/docs/api/v2/orders/create-order) · [Get offer](https://duffel.com/docs/api/offers) · [Order cancellations](https://duffel.com/docs/api/v2/order-cancellations)
- LiteAPI prebook، booking payment method، occupancy، وقراءة وإلغاء الحجز. [Prebook](https://docs.liteapi.travel/docs/step-3-pre-booking-a-room) · [Complete booking](https://docs.liteapi.travel/reference/post_rates-book) · [Room guest assignment](https://docs.liteapi.travel/docs/adding-guests-during-the-booking-step) · [Retrieve booking](https://docs.liteapi.travel/reference/get_bookings-bookingid) · [Cancellation policies](https://docs.liteapi.travel/docs/canceling-a-booking)
