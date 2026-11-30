# LaylaTrip Frontend Integration

## Frontend handover

حزمة التكامل الحالية موثّقة في [frontend-handover](frontend-handover/README.md)، وفيها OpenAPI الموسّع وPostman وTypeScript وتعليمات Swagger في `dev`. استخدم الحزمة دي كمرجع لعقد الـ React. التفاصيل اللي تحت بتوثّق المرحلة السابقة.

## API reference

[OpenAPI 3.1](LAYLATRIP-OPENAPI.json) يضم مسارات الـ controllers الحالية، ويربط body/path/header/query بالأنواع اللي ممكن استنتاجها من الـ DTOs. المسارات اللي بترجع generic Object/Map محتاجة اعتماد payload examples من تقارير الموديولات. التوليد من `GET /api/docs/openapi`، وsnapshot بتتولد ضمن اختبارات التكامل.

- [Accounts وOTP](LAYLATRIP-ACCOUNT-NOTIFICATION-REPORT.md)
- [Flight/hotel booking وcancellation](LAYLATRIP-BOOKING-REPORT.md)
- [Sandbox payment وrefund](LAYLATRIP-PAYMENT-REPORT.md)
- [Admin APIs وRBAC](LAYLATRIP-ADMIN-REPORT.md)
- [Ask Layla وSSE](LAYLATRIP-AI-REPORT.md)
- [Accessibility](LAYLATRIP-ACCESSIBILITY-REPORT.md)

## Flows وأمثلة

### Authentication

`POST /api/auth/register` بيرجع 202 للإيميل الجديد والمكرر. اعمل login منفصل بـ `{"email":"guest@example.test","password":"<entered-password>"}`. خزّن توكنات الجلسة بأقل exposure واستخدم `Authorization: Bearer <access-token>`. عند انتهاء التوكن استخدم `POST /api/auth/refresh` بـ `{"refreshToken":"<current-refresh-token>"}` مرة واحدة واستبدل الاتنين atomically. نفّذ refresh single-flight لتجنب reuse detection على device نفسه. التحقق من الحساب من verification request/confirm والـ OTP value يبقى string للحفاظ على leading zeros. Logout يمسح التوكنات المحلية ويلغي الجلسة على السيرفر.

### Flights والفنادق

- Search `POST /api/flights/search`، مثال `{"origin":"CAI","destination":"HRG","departureDate":"2030-01-10","adults":2,"cabinClass":"economy"}`. لو round trip أضف `returnDate`. اعرض الـ verified price من revalidate endpoint، وبعدها اعرض seller quote من `/api/flights/bookings/price`.
- Search `POST /api/hotels/search`، مثال `{"city":"Hurghada","countryCode":"EG","checkIn":"2030-01-10","checkOut":"2030-01-13","occupancies":[{"adults":2,"children":[]}],"currency":"EGP","guestNationality":"EG"}`. استعمل offer reference في prebook، وsession ID للـ quote والـ booking.
- Booking payload فيه verified offer/session، approved amount/currency والـ travelers. استخدم `Idempotency-Key` ثابت retry لنفس العملية. خلي حالة unknown ظاهرة كـ under review واتبع GET booking/history وreconciliation. اعرض سياسات الإلغاء واطلب موافقة صريحة على quote صالح.
- Payment APIs local sandbox. مثال intent `{"amount":100,"currency":"EGP"}` بدون card data. حالة payment مختلفة عن booking. اعرض simulated refunds كعمليات مستقلة، وبالنسبة لطلبات Admin التزم بالـ dual approval.

### الإدارة وAsk Layla

- Admin dashboard يدعم date range `from` inclusive و`to` exclusive، وpagination وfilters. الـ UI يخفي العمليات اللي المستخدم مالوش صلاحية فيها، والـ backend يتحقق مستقل. Step-up proof في `X-Layla-Step-Up` في البيئات المفعّل فيها verifier.
- Ask Layla SSE يُقرأ بـ fetch streaming عشان المسار POST وBearer header. اعرض `progress` كحالة، و`text` كعرض مرحلي، و`answer` كالحقيقة الـ structured لنفس التيرن. اعرض provider text كـ text، واطلب موافقة مستقلة لعملية الحجز/الإلغاء. المتصفح يحط resume fragment في body للـ API المناسبة بدل URL query.

### Error contracts

Validation مثال `{"success":false,"status":400,"message":"textSizePercent: must be less than or equal to 200","code":"VALIDATION_FAILED","issues":[{"field":"textSizePercent","code":"INVALID_FIELD"}]}`. اعتمد على HTTP status و`code` لو موجود. Security/transport failures ممكن ترجع body فاضي. `401` لإعادة الدخول عند الحاجة، `403` للصلاحية أو الموافقة، `409` لتعارض السعر أو الحالة أو idempotency، `410` لعرض منتهي، `413` لحجم الطلب، `429` احترم Retry-After، و`503` للـ provider/feature غير المتاح.

## Checklist

- استخدم exact frontend origin في CORS. بدون credentials/cookies على العقد الحالي.
- فرّق ترتيب أحداث SSE عن الحالة النهائية، واستعمل linked field errors وRTL والـ accessibility preferences.
- اعرض sandbox labels وcurrency codes والمصدر الفعلي للقيم، وسلوك إعادة التحقق من السعر والتوافر.
- اعمل اختبارات interactive داخل واجهة الشركة بدون تغيير visual identity. الموديولات والـ UI الحالية لسه محتاجين اختبار integration staging مع credentials مناسبة.
