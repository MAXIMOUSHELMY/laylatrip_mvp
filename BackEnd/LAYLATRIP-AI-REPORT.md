# LaylaTrip Ask Layla

30 نوفمبر 2026. التنفيذ في الـ modular monolith الحالي. [الحالة الحالية](LAYLATRIP-PROGRESS.md)

## التنفيذ

- `LanguageModel` abstraction وOpenAI Responses API adapter باستخدام REST. إعداد الـ model والـ API key خارج الكود. الـ adapter يبعت `store:false`، ويطلب JSON schema للرد والـ intent المستخرج، ويتعامل مع function calls وusage. الـ provider errors بتطلع للعميل كـ error عام. مفيش endpoint بيتحول تلقائيًا إلى mock لو الإعدادات ناقصة.
- محادثات مملوكة للمستخدم، وhistory بصفحات، وسياق آخر 8 رسائل في كل turn، وlease يمنع turn متزامن لنفس المحادثة. الناتج فيه اللغة، plain text، missing inputs، و`extractedIntent` كاقتراح يراجعه المستخدم. الـ prompts تدعم اللهجات ومنها المصري وcode-switching. جودة أي لغة على الموديل الحقيقي لسه محتاجة تحقق لما credentials تتوفر.
- SSE بيبعث مراحل model/tool، وبعدين قطع النص بعد اكتمال الرد والتحقق من شكله، ثم الـ structured answer. ده عقد للعرض التدريجي والـ screen reader. الـ token-by-token streaming من المورد، وTTS/STT، وتجربة الـ accessibility في الـ frontend لسه خارج التنفيذ الحالي. فيه تفضيل لغة وaccessible-text قابل للتخزين.
- Travel tools هتستخدم خدمات الطيران والفنادق الحالية، بما فيها ذهاب وعودة، الأعمار والرضع وتوزيع الغرف. الـ backend بيعمل validate للـ schema والـ DTOs، وبيدي المساعد aliases وحقول مالية/عددية محددة. الـ supplier free text والـ provider references بتتبعت في structured cards للعميل فقط. العميل لازم يعرض حقول المورد كنص.
- الـ package comparison بـ BigDecimal على نفس العملة فقط، وبيطابق المدينة عبر كتالوج المطارات المحلي وتواريخ الإقامة مع الوصول والعودة عند وجودها. أقل تكلفة وترتيب الراحة جوه النتائج اللي اتعمل لها search في التيرن الحالي، مع over-budget flag. التوتال مبني على أسعار الـ offers اللي اتجمعت، وبيستبعد أي رسوم غير متحقق منها. Taxes and fees المعروفة موجودة على مستوى الـ hotel room rates مع included flag. مفيش FX conversion. الـ model يقدر يقترح تغيير التاريخ أو الوجهة، ويحتاج مدخلات مؤكدة عشان يعمل search جديد.
- اختيار العرض والـ traveler IDs والتحقق من السعر والحجز والإلغاء أعمال server-side. الـ model أدواته محدودة بالبحث والمقارنة وflight revalidation. الـ prebook وتجهيز/اعتماد الحجز والإلغاء مستخدمين authenticated APIs منفصلة. تقدر تستخدم traveler directory الحالية واختيار IDs في BookingRequest، وتتابع حجوزات الحساب من Ask Layla.
- الـ prepare بيرجع itinerary، والمبلغ، والعملة، وشروط المورد، والـ selected traveler IDs. الحجز الجوي بيراجع نفس segments والتوقيت والرقم من أحدث Duffel offer. الفندق يحتاج شروط الإلغاء من استجابة LiteAPI prebook، والـ sessions الأقدم اللي ملهاش القيم دي تحتاج عرض/prebook جديد. الـ policy text جزء من الـ client review فقط.
- الـ confirmation token عشوائي، صالح 3 دقايق، واستخدامه مرة واحدة بعملية DB atomic. الـ digest مربوط بالمستخدم والمحادثة ونوع العملية، وHMAC منفصل بيربط الـ payload والـ review بالـ token. لازم العميل يبعت `approved:true` ونفس الـ action. لو السعر أو الشروط أو الـ itinerary اتغيرت بيترفض الطلب. الـ booking بياخد idempotency key من confirmation ID وبيستخدم نفس supplier verification وsandbox guards الحالية. إعادة الطلب بعد استهلاك الرمز ماتعملش supplier call جديدة. لو النتيجة مبهمة، المستخدم يتابع الـ booking/reconciliation بدل تكرار العملية.
- Cancel preparation بيرتبط بالـ booking ومبلغ/عملة الحجز والـ cancellation quote أو policy. الإلغاء بيستخدم نفس شروط الـ quote الحالية، بما فيها موافقة صريحة على احتمال رسوم الفندق. الفندق عند resume لسه محتاج search/prebook جديدين عشان إعادة التحقق من التوافر.

## الأدوات المسموحة للـ model

| Tool | النتيجة |
| --- | --- |
| `search_flights` | Offers من flight service بالأعمار والتواريخ والـ cabin. |
| `search_hotels` | Offers من hotel service بالـ occupancies والعملة والجنسية. |
| `compare_packages` | مقارنة حتمية للـ offers المتوافقة في نفس العملة ضمن التيرن الحالي. |
| `revalidate_flight` | سعر وتوقيت جديد لعرض ضمن نتائج التيرن، مع ownership check في الـ service. |

أي اسم خارج القائمة بيتسجل كـ BLOCKED بدون حفظ اسم أداة عشوائي أو arguments. مفيش shell أو DB tool أو credential tool أو supplier mutation للـ model.

## الـ endpoints

البادئة `/api/ask-layla`. كل المسارات authenticated.

| Method | Path | الاستخدام |
| --- | --- | --- |
| POST / GET | `/conversations` | إنشاء محادثة أو قائمة محادثات الحساب. |
| GET / POST | `/conversations/{id}/messages` | قراءة history بـ `before` أو إرسال `{"text":"..."}`. |
| POST | `/conversations/{id}/stream` | نفس الرسالة، SSE باسم progress/text/answer/unavailable. |
| GET / PUT | `/preferences` | اللغة وaccessible-text preference. |
| POST | `/conversations/{id}/prebook` | Hotel prebook لعرض مملوك للحساب مع `reference`. |
| POST | `/conversations/{id}/actions/prepare` | `operation` من BOOK_FLIGHT/BOOK_HOTEL/CANCEL، و`booking` أو `bookingId` و`quote`. |
| POST | `/conversations/{id}/actions/confirm` | `token`، `approved`، ونفس الـ `action`. |
| GET | `/bookings` | حجوزات الحساب، مع paging. |
| POST | `/bookings/{id}/cancellation-quote` | Quote/terms من مسار المورد الحالي. |
| POST | `/checkout/resume` | Resume token من checkout reminder. |

## Migration والملفات

[V25](src/main/resources/db/migration/V25__ask_layla.sql) بتضيف conversation leases، وتفضيلات المستخدم، وdaily usage، وtool audit، وconfirmation tokens، وsupplier cancellation terms للـ prebook. V1–V24 ماتعدّلوش. المحادثات والرسائل الأصلية بتستخدم الجداول الموجودة من V8.

- AI code في [ai/assistant](src/main/java/LaylaTrip/ai/assistant)، وcheckout bridge في [ChatBooking](src/main/java/LaylaTrip/booking/checkout/ChatBooking.java).
- الـ historical user/assistant messages في V8 بتتقرأ بعد redaction filters. المحتوى اللي مايطابقش الأنماط المعروفة ممكن يفضل فيه بيانات دخلها المستخدم يدويًا. الـ client محتاج يوجّه المستخدم بعيد عن إدخال أسرار، ومطلوب data-retention/privacy review قبل production.
- مفيش stored passwords أو OTP أو token أو passport data بتتقرأ من الـ account/payment/traveler modules عشان تتبعت للـ model. الـ user input بيمر بقواعد redaction، والـ output بيتعرض plain text. الـ model مش مصدر سلطة للأسعار أو التنفيذ.

## Configuration والـ limits

- `OPENAI_API_KEY` و`OPENAI_MODEL` لموديل يدعم Responses API وstructured outputs وtools. مفيش default model ولا مفتاح.
- `AI_DAILY_USD` و`AI_ACCOUNT_DAILY_USD` للحدود اليومية، و`AI_INPUT_USD_PER_MILLION` و`AI_OUTPUT_USD_PER_MILLION` حسب سعر الموديل المعتمد. الـ backend بيحجز estimated upper-bound قبل كل call، وبيسوي الاستخدام المعلن بعد نجاحها. على failure مبهم بيفضل الحجز محسوب. الـ local accounting بيعتمد على أسعار الإعداد وusage المعلن. الـ upstream account budget لسه يحتاج متابعة منفصلة.
- `AI_CONFIRMATION_KEY_BASE64` مفتاح مستقل من secret store، 32 byte أو أكتر. حجز المورد محتاج sandbox checkout config الموجودة. الـ email delivery لسه تحت إعداد الـ SMTP approval الحالي.
- حد الـ context وoutput tokens، ومراحل tool محدودة لكل turn، وrate limit per account للـ POSTs. لو model أو budget settings غير متاحة المسار بيفشل من غير محاولة إنشاء رد مولّد اصطناعيًا.

## الاختبارات والـ blockers

آخر Gradle build نجح و**33 passed، 0 failed، 0 skipped**، بما فيهم الـ 27 اختبار السابقين. اتحقق clean migration لـ V1–V25 وHibernate validation وترقية fixture من V17. نتيجة الإلغاء بتأكيد صريح اتختبرت مع Duffel mock، والـ hotel search tool اتختبر باستجابات synthetic. الـ hotel chat checkout end-to-end على LiteAPI لسه محتاج تحقق. [Gradle test report](build/reports/tests/test/index.html). الـ suite بتشتغل على PostgreSQL 18 معزولة، وLLM/supplier mocks. اختبارات Ask Layla بتغطي Egyptian Arabic intent وmissing data، الفرنسية والسياق، عزل المحادثات، blocked tools، SSE، limit accounting، missing credentials، المورد الفاشل، tool validation، same-currency comparisons، price change، owner-only explicit confirmation وduplicate booking prevention.

`OPENAI_API_KEY` مش موجود في بيئة التنفيذ، فـ OpenAI smoke test وجودة الاستجابة الحقيقية غير متحقق منهم. Duffel/LiteAPI sandbox credentials وSMTP الفعلي لسه محتاجين الإعدادات الحالية. ما اتنفذش دفع أو حجز أو إرسال بريد حقيقي. الـ frontend/voice integration، تقييم prompt-injection وظروف الحمل، وupstream cost monitoring لسه production blockers.

## المراجع الرسمية

[OpenAI Quickstart](https://developers.openai.com/api/docs/quickstart) · [Responses API](https://developers.openai.com/api/reference/resources/responses/methods/create) · [Function calling](https://developers.openai.com/api/docs/guides/function-calling) · [Streaming](https://developers.openai.com/api/docs/guides/streaming-responses) · [LiteAPI prebook terms](https://docs.nuitee.com/reference/post_rates-prebook)
