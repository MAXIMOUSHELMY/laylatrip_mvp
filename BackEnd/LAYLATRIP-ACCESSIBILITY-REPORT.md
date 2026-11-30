# LaylaTrip Accessibility Preparation

- `GET/PUT /api/accessibility/preferences` تحفظ اللغة، screen reader، contrast، reduced motion، حجم النص 100–200%، وvoice opt-in. تدخل اللغة في Ask Layla كتفضيل. الـ UI يطبّق تفضيلات العرض.
- `GET /api/accessibility/bookings/{id}/confirmation` ترجع heading عربي/إنجليزي حسب الحساب، status ثابت، وtext itinerary كبديل للعرض البصري، مع نفس ownership checks. `CONFIRMED` تُستخدم فقط لو الحجز نفسه confirmed.
- أخطاء validation فيها field issues من غير rejected values، ومسارات Ask Layla SSE فيها مراحل وقطع نص ورد نهائي قابل للعرض كـ plain text. الـ frontend يربط الأخطاء بالحقل، ويراعي إن بعض transport/security errors body بتاعها فاضي.
- `SpeechProvider` abstraction لـ STT/TTS. `POST /api/accessibility/speech/transcribe` بياخد WAV base64 ضمن حد 150 KB، و`/synthesize` بيرجع audio/wav. اللغتين بتتحدد من الطلب. لازم account opt-in و`consent:true` لكل طلب. الـ endpoints no-store وما بتحفظش audio/transcript. ما اتوصلش provider فعلي، فالـ response بعد الموافقة 503 لو مفيش adapter. اختيار provider محتاج سياسة retention متناغمة مع سياسة التطبيق. الـ client يرسل transcript للـ chat بعد مراجعة المستخدم.
- اختبارات الإعدادات والتحكم في الوصول وموافقة الصوت والحجز النصي وإتاحة ملف الـ OpenAPI بتشتغل على بيانات synthetic.

## Frontend checklist

1. اختبر [WCAG 2.2 AA](https://www.w3.org/TR/WCAG22/) على واجهة الشركة الحالية. اعمل keyboard-only وscreen reader tests على search، اختيار المسافر، checkout، cancellation وOTP.
2. Logical focus order وvisible focus، labels لمدخلات التاريخ والأسعار، status announcements بدون تكرار، وربط الحقول بالأخطاء. اختبر accessible headings لكل حالة حجز وتأكّد من عدم عرض pending كتأكيد.
3. حافظ على العربية RTL مع isolation للأكواد والعملات والإيميلات، و200% zoom، وreduced motion. طبّق contrast thresholds على النص وعناصر التفاعل واختبرها عمليًا.
4. اعرض الأسعار ومصادرها والـ itinerary كنص structured. وفر captions/transcript وtext alternatives للرسائل الصوتية، وتحكم واضح في التسجيل والرفع والحذف. تفضيل الصوت اختياري.
5. اختبر SSE مع keyboard وARIA live regions بدون قراءة كل token أو مضاعفة قراءة final answer. اعرض زر confirm واضح بملخص السعر والشروط.

واجهة الشركة خارج التعديل، والـ frontend compliance وتجربة مزود الصوت الحقيقي لسه محتاجين اختبار فعلي.
