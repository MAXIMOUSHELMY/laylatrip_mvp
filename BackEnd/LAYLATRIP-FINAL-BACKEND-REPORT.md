# LaylaTrip final backend verification

30 نوفمبر 2026. التقرير بيوثّق حالة التسليم المحلي. Production startup gate لسه مقفول.

## التنفيذ والإصلاحات

- الـ login وregistration pending، OTP، تدوير refresh tokens، عزل الحسابات، travelers، والـ flight/hotel search وprebook مستخدمين نفس المسارات. الـ booking/payment/cancellation والـ financial snapshots والـ reporting شغّالين في حدود الـ mocks والـ sandbox الموثّقة. التقارير التاريخية فيها نتيجة كل مرحلة. [Progress](LAYLATRIP-PROGRESS.md)
- في `UnifiedBookingService` و`CheckoutStore`، الرد المؤكد من المورد يقدر يحرّك الحالة من `UNKNOWN` لو الـ reconciliation سبق الرد. تسجيل المرجع بيحافظ على الحالة الموجودة. الاسترداد من timeout يعتمد على supplier lookup لو فيه reference، والحالة المجهولة من غير مرجع بتحتاج تدخل تشغيلي. مفيش إعادة تلقائية لطلب حجز أو إلغاء.
- في `OpenAiSpeech` و`AccessibleController`، اتضاف OpenAI STT/TTS عبر HTTPS. أول dev smoke كشف إن `RestClient.Builder` مش متاح كـ bean في الإعداد ده، فاتصلح إنشاء العميل داخل الـ adapter. التشغيل بمفتاح synthetic بيتحقق من الـ wiring من غير طلبات للمورد. الإرسال الفعلي مربوط بموافقة الحساب والطلب، وحد 4 مكالمات speech متزامنة لكل instance، وfallback واضح للعملاء في حالة عدم الإعداد. `WaveAudio` بيراجع RIFF chunks وPCM 16-bit ومعدل 8–48 kHz وحجم الملف الفعلي. الردود محدودة، والـ audio/transcript بدون persistence من LaylaTrip أو تخزين cache. لازم تتأكد سياسة الاحتفاظ لدى المزود قبل التفعيل. [Transcription API](https://developers.openai.com/api/reference/resources/audio/subresources/transcriptions/methods/create) · [Speech API](https://developers.openai.com/api/reference/resources/audio/subresources/speech/methods/create)
- `V27__bounded_retention.sql` بيضيف indexes للـ expiry والـ references وFK actions محدودة. الـ sweep يشتغل اختياريًا عبر `RETENTION_ENABLED=true`، وبحد 200 سجل من كل فئة في الدورة، مع `FOR UPDATE SKIP LOCKED`. النوافذ هي يوم بعد نهاية session، 7 أيام للـ confirmations والعروض غير المرتبطة، 30 يوم للـ OTP، و90 يوم للرسائل. الـ sweep بيحافظ على audit، booking، payment والـ financial records وسجلات AI tool audit. العروض المرتبطة بحجز أو checkout مفتوح أو hotel prebook محفوظة. V1–V26 محفوظة.
- `EmailOutbox` بيعالج دفعات expiry محدودة ويتجنب انتظار locks على records بيتعامل معاها worker تاني. الـ scheduler عنده 3 threads عشان SMTP ما يوقفش كل شغل الـ scheduling. الـ signals فيها عدادات redacted للـ payment unknown والـ mail اللي متأخر. إرسال التنبيهات لـ on-call محتاج إعداد خارجي.

## مراجعة الوحدات والعقود

| الوحدات | اللي اتراجع |
| --- | --- |
| Auth, account, user, traveler | JWT claims والجلسة، التدوير وreplay، معاملة OTP، الملكية، passport envelope والـ redacted response. |
| Flight, hotel, location, provider | Provider allowlist، ownership وexpiry، أسعار من المورد، transactions ومواضع الـ writes المتكررة حسب عدد العروض. |
| Booking, payment, finance | Durable attempts وidempotency، CAS للحالات، فصل supplier عن transaction، مبالغ refund وsimulated revenue وفصل الـ audit. |
| Admin, notification, ops | RBAC state/permissions، فصل مقدّم الطلب عن المعتمد، step-up، replay receipts، outbox lease وتغطية التنبيهات. |
| AI, accessibility, config, exception | فصل بيانات الأدوات عن تعليمات النموذج، allowlist لأدوات القراءة، التأكيد الصريح للمُعاملات، SSE، حدود الـ upload وصياغة أخطاء عامة. |

الجولة شملت جرد Java modules و`TODO/FIXME` ومطابقة 100 عملية مع MVC runtime inventory والـ health routes. اتصلح شكل `AskTurn.verifications` عشان يطابق `{id, verified}`، وstep-up header موثّق على admin reads في required mode. OpenAPI 3.1 وPostman schema و128 مثال JSON عدّوا validation. TypeScript عدّى strict check. الـ dev HTTP smoke تحقق من Swagger 0.2.1 وCORS preflight مع الـ speech adapter متفعّل بمفتاح synthetic. الـ suite بتراجع CORS وSSE وملكية المسارات المُمثّلة، وفيه مسارات تحتاج خدمة خارجية أو staff setup عشان تتجرب end-to-end. بعض response projections بتعتمد على JSON مرن من المورد وSQL aliases. الجرد كشف Spring Data repositories قديمة مفيش مراجع Java مباشرة ليها، منها `AiConversationRepository` و`ChatMessageRepository` و`BookingRepository` و`FlightOfferRepository`. سيبتها لتوافق Hibernate schema والمراجعة المنفصلة على الاستخدام الفعلي. الـ `UnsupportedOperationException` الموجود في wrapper خاص بـ Servlet nonblocking body listener، والمسارات الحالية بتقرأ الـ JSON قبل SSE.

## OWASP Top 10:2025

| الفئة | الضوابط أو التحقق المتبقي |
| --- | --- |
| A01 Broken Access Control | Owner checks وstaff permissions، verified staff وdual approval، اختبارات عزل. |
| A02 Security Misconfiguration | Dev-only Swagger، exact CORS، production deny، TLS/proxy والـ staging لسه محتاجين تحقق تشغيلي. |
| A03 Software Supply Chain Failures | CycloneDX SBOM وOSV فحصوا 110 runtime components including dev runtime وطلع صفر matches وقت القياس. CI remote والتوقيع لسه مطلوبين. |
| A04 Cryptographic Failures | AEAD passport/outbox، webhook HMAC، وأسرار جلسات منفصلة. Rotation وrestore drill في staging مطلوبين. |
| A05 Injection | SQL bound parameters، DTO validation، tool argument schemas، وoutput plain text. الـ frontend مسؤول عن العرض الآمن. |
| A06 Insecure Design | Explicit approval، safe retries، حدود للـ speech والـ AI. Provider outage drills وadversarial LLM evaluation مطلوبين. |
| A07 Authentication Failures | Expiring JWTs، session revocation، refresh rotation، وphishing-resistant proof verifier. `ADMIN_STEP_UP_REQUIRED=true` بيقفّل التشغيل لو IdP مش متضبط وبيطلب إثبات حديث لكل طلب admin. WebAuthn enrollment وrecovery والـ IdP الحقيقي لسه محتاجين تحقق. |
| A08 Software or Data Integrity Failures | Flyway validation، DB constraints وmetadata على provider attempts. Release signing وprovenance لسه مطلوبين. |
| A09 Security Logging and Alerting Failures | عدادات بدون PII، audit أحداث للحجز والإدارة، وقياس stuck emails/payments. On-call routing ناقص. |
| A10 Mishandling of Exceptional Conditions | حدود request/response، scheduling leases، وحالات UNKNOWN عند غياب دليل المورد. حمل 1,000 لازم يتقرا حسب النتيجة أدناه. |

[OWASP](https://owasp.org/Top10/2025/) · [SBOM الحالي](build/reports/sbom/runtime.cdx.json)

## Gradle والأداء

Gradle compilation نجحت. جولة 1,000 شغّلت 42 اختبار بنجاح، منهم 41 functional وload scenario واحد. الـ41 فيهم الـ36 اختبار السابقين وخمس اختبارات جديدة للـ speech protocol، WAV malformed/oversized، required MFA configuration، retention، ونتيجة المورد المتأخرة بعد reconciliation. Flyway V1–V27 وHibernate validation اتجربوا من الصفر، وكمان ترقية fixture من V17 على PostgreSQL 18 معزولة.

| Concurrent users | Requests | Errors | Req/s | p50 ms | p95 ms | p99 ms | Avg JVM cores | Peak JVM MiB | Hikari active / waiting max |
| ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| 100 | 300 | 0 | 555.48 | 166.06 | 289.75 | 399.15 | 6.16 | 92.95 | 10 / 5 |
| 500 | 1,500 | 0 | 774.09 | 486.74 | 1,208.11 | 1,363.80 | 6.27 | 180.63 | 10 / 0 |
| 1,000 | 3,000 | 0 | 577.77 | 1,282.58 | 2,644.57 | 3,336.81 | 5.77 | 241.87 | 10 / 12 |

القياسات من 3 runs منفصلة خلال الجولة. تعديل الـ outbox والـ scheduler دخل في جولة 1,000. نتيجة 1,000 دي local burst واحد، والتقرير السابق فيه runs فشلت بأخطاء اتصال. مفيش إثبات لاستقرار التشغيل تحت حمل ممتد أو 100,000 concurrent users. [100](build/reports/load/load-100.json) · [500](build/reports/load/load-500.json) · [1,000](build/reports/load/load-1000.json) · [Gradle](build/reports/tests/test/index.html)

الـ load scenario بيعمل قراءات profile وbookings وAsk Layla preferences باستخدام بيانات synthetic. اختبار الحالات والـ rollback وduplicate booking prevention موجود في الـ functional suite بصورة مستقلة. الـ benchmark بيسجّل JVM CPU والـ heap، والـ Hikari utilization. محتاج staging بجلسات ممتدة وأحجام بيانات ممثلة لقياس search/checkout writes وN+1 على الـ traces. قراءة bookings بتستخدم query مجمعة وkeyset pagination. EXPLAIN أكد `Index Only Scan` على `idx_bookings_user_page` لاختيار IDs، والعقدة استغرقت 0.026 ms في عينة 500. في flight/hotel search لسه فيه writes لكل offer/airport، وقياس تكلفتها على حجم ممثل ممكن يوجّه أي batching إضافي. [Performance report](LAYLATRIP-PERFORMANCE-REPORT.md)

## المتبقي قبل النشر

- Duffel/LiteAPI sandbox credentials موثقة وsmoke tests على الموردين، OpenAI model/budgets وspeech key وسياسة الخصوصية، SMTP sandbox بموافقة التشغيل، وIdP WebAuthn مع provisioning/rotation/recovery.
- إعداد secret manager وتهيئة horizontal replicas على shared-rate-limit، alert routing، restore وmigration rehearsal، test خاص بواجهة React وسيناريوهات SSE/voice مع browser حقيقي، وحمل ممثل وتعافي عند supplier timeout.
- الـ frontend مسؤول عن الحفاظ على التصميم، ربط الـ DTOs، single-flight refresh، prompts لموافقة السعر والإلغاء، حالة UNKNOWN، accessibility keyboard/screen reader وRTL، وإشعار AI voice وموافقة المستخدم. [Frontend handover](frontend-handover/README.md)
- اقتراح Git checkpoint بعد الموافقة فقط. راجع `git status --short`، اعمل stage لمسارات الـ backend والـ migrations والوثائق المطلوبة بالاسم، افحص `git diff --cached --check` والملفات المرحّلة، وبعدها checkpoint محلي. `ssx` وملفات build والأسرار خارج الـ checkpoint. مفيش commit أو push أو merge اتعمل.

الحزمة النهائية في [ZIP](build/handover-delivery/LaylaTrip-backend-handover.zip) ومعاها [SHA-256](build/handover-delivery/LaylaTrip-backend-handover.zip.sha256). بتتولّد من allowlist تشمل source والـ wrapper والـ migrations والوثائق.
