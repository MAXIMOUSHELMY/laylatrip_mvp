# LaylaTrip Performance and Scalability

## نتائج الجولة النهائية

القياسات المحدثة عند 100 و500 و1,000 موجودة في التقرير النهائي. نتيجة 1,000 من الجولة الأخيرة كانت 3,000 طلب وصفر أخطاء، مع p95 حوالي 2.64 ثانية. الأرقام اللي تحت تخص الجولة الأسبق. [Final measurements](LAYLATRIP-FINAL-BACKEND-REPORT.md)

## اللي اتنفّذ

- V26 بتضيف index للـ booking keyset paging حسب user/ID وpartial index للـ pending/unknown prebook reconciliation.
- اختفت تكاليف إنشاء HTTP client لكل supplier adapter في المسارات الأساسية عبر shared JDK client مع الوقت المحدد وredirects مقفولة. Checkout HTTP له client منفصل حسب timeout contract بتاعه.
- AI semaphore وusage quotas، وحدود HTTP body، وDB rate quota option. Pool الحالي configurable وحجمه الافتراضي 10. Graceful shutdown وreadiness بتشمل DB، والـ liveness مستقلة عن DB.
- الـ outbox worker الحالي يستخدم claims محدودة، وBooking reconciliation لسه مبنية على read-only operation من الخدمة. مفيش blind supplier retries أو destructive expired-offer cleanup. الـ purge لازم يتصمم بعلاقات الـ bookings والـ legal retention.

## طريقة تشغيل القياس

شغّل `run-integration-tests.ps1 -PostgresBin <postgres-bin> -Offline -LoadConcurrency 100` من جذر المشروع. القيم المدعومة 100 و500 و1000 و5000. الاختبار يبدأ فقط مع قاعدة الاختبار PostgreSQL 18 الجديدة والـ cluster marker. كل مستخدم synthetic يشغّل profile وbooking page وAsk Layla preferences. مش بيسمح بإرسال traffic للموردين.

القياس burst قصير مع client/server/test runner في نفس JVM والـ PostgreSQL محلية. الـ p95/p99 وأقصى pool utilization خاصين بالـ workload دي. الـ CPU هو متوسط cores المستخدمة على مستوى JVM. الـ heap ليس memory الخاصة بعملية PostgreSQL أو RSS.

## نتيجة 100 مستخدم متزامن

300 طلب، صفر أخطاء، 575.48 طلب/ثانية، p50 = 47.26 ms، p95 = 370.97 ms، p99 = 461.44 ms. الـ JVM حوالي 6.68 cores في المتوسط، وأعلى heap عينة 97.75 MiB. Hikari pool = 10، وأعلى active = 4 وأعلى waiting = 0. [Measured output](build/reports/load/load-100.json)

الـ PostgreSQL `EXPLAIN (ANALYZE, BUFFERS)` لاستعلام booking IDs استخدم `idx_bookings_user_page` كـ Index Only Scan وأرجع صف واحد مع heap fetch واحد، ووقت عقدة Limit حوالي 0.02 ms. ده plan لبيانات الاختبار الصغيرة، والاستعلام المقاس هو اختيار IDs من غير joins الخاصة بالتفاصيل.

## نتيجة 500 مستخدم متزامن

1,500 طلب، صفر أخطاء، 664.48 طلب/ثانية، p50 = 396.38 ms، p95 = 1261.86 ms، p99 = 1519.61 ms. الـ JVM حوالي 5.86 cores في المتوسط، وأعلى heap عينة 176.00 MiB. أعلى Hikari active = 9 من 10 وأعلى waiting = 0. [Measured output](build/reports/load/load-500.json)

## نتيجة 1,000 مستخدم متزامن

القياس الأول سجّل 48 خطأ من 3,000 طلب. بعد ضبط حد طابور قبول Tomcat على 1,024 وإضافة تصنيف الأخطاء، القياس التاني سجّل 16 `ConnectException` من 3,000 طلب (0.53%) وفشل شرط صفر أخطاء. السبب الدقيق لأخطاء الاتصال لسه محتاج قياس منفصل للـ client والـ server على بيئة staging. قياسات 100 و500 اتاخدت قبل الضبط الأخير وتغيير الـ runtime dependencies.

الإعادة سجّلت 818.38 طلب/ثانية، p50 = 627.03 ms، p95 = 2738.29 ms، وp99 = 2938.33 ms. الـ JVM استخدم 6.03 cores في المتوسط، وأعلى heap عينة كانت 217.73 MiB. أعلى Hikari active = 8 من 10 وأعلى waiting = 2. سيناريو 5,000 متاح في الـ runner، وتشغيله متأجل لبيئة قياس منفصلة بعد حل أخطاء الاتصال عند 1,000. [Measured output](build/reports/load/load-1000.json)

## حدود الأدلة

- اختبار الحمل عبارة عن قراءات. الـ suite فيها اختبارات منفصلة لـ booking consistency وduplicate prevention على mocks، لكن الـ concurrent write capacity لم تتقاس بالـ read workload.
- باقي مراجعة N+1 وslow SQL محتاجة traces وpg_stat_statements من حجم بيانات ممثل، ويفضل قياس sustained workload في بيئة منفصلة، وCPU/RSS لعملية PostgreSQL، وoutbox / AI / booking lanes منفصلة.
- عدد الحسابات المسجلة هدف مختلف عن المستخدمين المتزامنين. القياسات الحالية لا تثبت سعة 100,000 مستخدم متزامن. مفيش Redis أو بنية توزيع جديدة غير اختيار PostgreSQL-backed rate windows.
