# LaylaTrip Security Hardening

## التنفيذ

- Exact CORS origins، وcredentials مقفولة في المتصفح. JWT بيتبعت في Authorization والـ refresh token في body، فالمسارات الحالية ما بتعتمدش على cookie credentials. CSRF protection لازم تتراجع لما الـ architecture تضيف auth cookies، session cookies أو HTML forms.
- Spring Security headers مع CSP تقفل تحميل الموارد أو framing، وNo-Referrer وnosniff. الـ HSTS الافتراضي على HTTPS. القيم اللي جاية من المستخدم والمورد نص داخل JSON، والـ frontend مسؤول عن عرضها من غير HTML escaping bypass.
- حد 256 KiB للـ API write bodies، بما فيها النقل بـ chunked، ومفيش compressed request bodies. الـ webhook بيحتفظ بالـ raw bytes عشان HMAC. الـ proxy لسه عليه slow-header/read timeouts وحدود الاتصالات.
- Supplier base origins محددة للهُوستات المعتمدة، والـ loopback HTTP متاح فقط في `test`. HTTP redirects مقفولة للـ supplier calls. OpenAI endpoint ثابت. SMTP وIdP وجهاتهم operator config. Forwarded headers مش موثوق فيها افتراضيًا.
- DB-backed shared rate windows بـ HMAC اختياري بدل الـ per-instance limiter. استهلاك الـ window atomic، والـ buckets القديمة بتتنضف. الـ shared mode محتاج مفتاح موحّد وساعة متزامنة. مفيش Redis.
- Step-up لطلبات Admin المتغيرة للحالة عند إعداد IdP، باستخدام JWT موقّع من الـ issuer، و`aud=laylatrip-admin-step-up`، وACR مضبوط لـ WebAuthn hardware و`amr=hwk`، وإثبات حديث خلال 5 دقائق. الـ subject مربوط بسجل الجهاز الإداري في `privileged_identities` والـ proof مرتبط بالـ LaylaTrip session. الـ receipt في PostgreSQL تمنع إعادة استخدام JWT ID تحت نفس الـ issuer. الـ IdP الحقيقي وإعادة enrollment/recovery والتوافق مع عقد الـ claims لسه محتاجين تحقق. الـ prod/production profiles موقوفين قبل بدء التطبيق.
- Redacted counters لطلبات reconciliation القديمة والـ failed mail والـ refresh reuse، مع receipts/rate retention محدودة. لسه محتاجين ربط telemetry بالـ central monitoring والتنبيه الفعلي. مفيش payloads أو credentials في signals.
- الـ passport keyring موجود من المرحلة السابقة. Outbox وJWT وOTP وrate HMAC مفاتيح منفصلة. الـ OTP rotation تتم بعد قفل إصدار الرموز وتصريف آخر window. الـ email outbox لازم يتصرف قبل تغيير المفتاح الحالي، أو يتضاف key versioning للـ queued payloads. JWT rotation الحالية تحتاج session restart. الـ step-up JWKS rotation مسؤولية الـ IdP مع احتفاظ بمفاتيح التحقق للفترة المعتمدة.

## OWASP Top 10:2025

| الفئة | حالة التغطية |
| --- | --- |
| A01 Broken Access Control | Existing owner checks وRBAC في service/endpoint. اختبارات عزل booking accessibility ورفض anonymous. |
| A02 Security Misconfiguration | CORS مغلق افتراضيًا، CSP/headers، production gate، إعدادات staging منفصلة. TLS/proxy review لسه مطلوب. |
| A03 Software Supply Chain Failures | Runtime CycloneDX SBOM وOSV gating script في CI، شامل Angus Mail والـ transitive runtime jars. |
| A04 Cryptographic Failures | Passport encryption، signed webhook، refresh token digests، step-up verification وreplay receipts. Secret-store deployment والـ key rotation drill لسه مطلوبين. |
| A05 Injection | SQL parameters وvalidated DTOs. Response HTML يفضل plain text على الـ frontend. Supplier redirects مقفولة والـ host allowlist ثابتة. |
| A06 Insecure Design | Approval gates، idempotency وlimits. Production review للـ abuse scenarios والـ booking recovery لسه مطلوب. |
| A07 Authentication Failures | JWT sessions وownership وOTP quotas وstep-up verifier. MFA enrollment الفعلي واسترداد الحساب لم يُختبرا مع IdP حقيقي. |
| A08 Integrity Failures | Flyway history وSBOM hashes وsigned webhooks. CI provenance وsigning محسوبين ضمن شروط النشر. |
| A09 Logging and Alerting Failures | Audit وoperational counters بدون secrets. SIEM/on-call integration لسه مطلوب. |
| A10 Exceptional Conditions | Bounded request bodies وAI concurrency وsupplier timeout وfail-closed readiness. Timeout/overload testing بحجم ممثل لسه مطلوب. |

[OWASP Top 10:2025](https://owasp.org/Top10/2025/) · [CycloneDX](https://cyclonedx.org/specification/overview/) · [OSV API](https://osv.dev/docs/)

## النشر والـ retention

V26 بتضيف rate windows وprivileged identity/replay receipts وaccessibility preferences وindexes. V1–V25 ماتعدّلوش. حذف بيانات الـ bookings والـ offers والـ audit والـ inbox/outbox محتاج جدول retention معتمد. مفيش purge للبيانات دي اتفعّل. فحص OSV الأول راجع 159 runtime component وطلع 3 advisories في Apache HttpComponents. الـ dependencies دي كانت جاية من Spring Boot Admin starter غير مستخدم في الكود. اتشال الـ starter واتضاف Spring Boot Actuator مباشرة للحفاظ على health endpoints. إعادة الفحص راجعت 109 runtime components وطلعت صفر package/advisory matches في OSV وقت الفحص. الفحص اتعمل محليًا والـ remote CI لسه محتاج تشغيل. [Runtime SBOM](build/reports/sbom/runtime.cdx.json) · [HttpClient advisory](https://github.com/advisories/GHSA-hjcp-jmpx-g3qm) · [HTTP/2 advisory](https://github.com/advisories/GHSA-v3jc-474w-2wm6) · [HttpCore advisory](https://github.com/advisories/GHSA-hf6x-8p5f-cgmf)
