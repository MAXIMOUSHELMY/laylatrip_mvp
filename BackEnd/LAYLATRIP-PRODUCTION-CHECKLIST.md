# LaylaTrip Production Checklist

**النشر موقوف.** الـ `prod` و`production` profiles بيرفضوا بدء التطبيق قبل اتصال قاعدة البيانات من خلال production gate.

## Configuration and release gates

- [x] dev/test/staging/production configuration templates. [Environment template](.env.example)
- [x] 36 اختبار functional نجحوا على PostgreSQL 18 معزولة، بما فيهم fresh V1–V26 وترقية V17 وHibernate validation. الـ harness والـ readiness/liveness وgraceful shutdown جاهزين للتحقق في staging.
- [x] CI proposal يشغّل tests وruntime SBOM/OSV. CI نفسه لسه محتاج تشغيل على الـ remote بعد الموافقة على Git.
- [ ] Staging database مستقلة باستخدام `STAGING_DB_URL` وsecret manager. HTTPS، proxy request limits وstrict trusted origin وforwarding policy.
- [ ] Phishing-resistant WebAuthn MFA وhardware-backed step-up proof عبر approved IdP، subject mapping لكل staff، وتجارب enrollment/recovery وتدوير signing keys. غطّي privilege access وlast-admin recovery.
- [ ] Secret store فعلي لمفاتيح JWT وpassport وOTP وoutbox وAI وrate limits والـ suppliers. افصل staging عن production، ودوّر الأسرار واختبر rollback. مفيش real booking/payment أو SMTP بلا موافقة.
- [x] Runtime SBOM اتولد محليًا، وآخر فحص OSV راجع 109 components بنتيجة صفر matches.
- [ ] تشغيل الـ CI على الـ remote والتحقق من تقرير dependencies، وتوقيع الـ artifact وتشغيل release منه بعد التحقق.
- [ ] اختبارات Duffel/LiteAPI/OpenAI على sandbox/approved credentials، وSMTP test approved، وتجارب loading ممتدة على workload ممثل.
- [ ] Approve V27 retention windows and run a staging restore/drill before enabling `RETENTION_ENABLED`. Preserve booking, payment, financial and audit records.
- [ ] Verify actual speech WAV compatibility, multilingual quality, provider retention and the client consent/disclosure flow before enabling speech.
- [ ] Alert routing وon-call، monitoring retention، وproduction authorization sign-off. فتح الـ production gate يتطلب change review بعد إغلاق البنود دي.

## PostgreSQL backup and restore

1. وثّق RPO/RTO واسم الـ database والـ cluster المعتمد قبل أي command. خُد encrypted backups بـ `pg_dump --format=custom` على الـ target confirmed، وسجّل version وchecksum والـ retention. للـ PITR ضبط WAL archive وbase backup حسب سياسة التشغيل.
2. جرّب `pg_restore --exit-on-error --single-transaction` في database جديدة معزولة عن development وproduction، باستخدام credentials من secret manager. ممنوع تشغيل clean/drop/reset على قاعدة التطوير.
3. تحقق من Flyway checksums وschema/row counts وقيود الحجز/الدفع. اختبر قراءة encrypted passports باستخدام المفاتيح اللي تخص backup، وبعدين اختبر login وhealth والـ mocked flows.
4. وثّق زمن restore والبيانات اللي اتفقدت فعليًا، وحدّث RPO/RTO بالأدلة.

## Migration and deployment

- خُد snapshot وrestore rehearsal ببيانات ممثلة قبل V26. سجّل schema وledger invariants وmonitor locks أثناء index creation.
- شغّل Flyway validate وmigrate من حساب محدود على الـ target approved. الـ V1–V25 historical checksums ثابتة، وأي تصحيح عبر migration جديدة.
- Rollout بالـ ingress read-only/maintenance عند احتياج الـ database، وبعدها health readiness واختبار checkout من nonproduction mocks. أوقف rollout عند migration failure أو زيادة الأخطاء.
- Recovery إما forward fix migration، أو استعادة backup في بيئة منفصلة وإقرار cutover حسب الـ RPO. تجنب `flyway repair` من غير مقارنة checksums ومراجعة بشرية.

## Incident response

- Triaging يبدأ بـ request/booking/payment IDs وaggregate metrics من غير raw JWT/OTP/PII. اربط health latency، HTTP 429/5xx، pool wait، outbox FAILED وrefresh reuse والـ supplier unknown attempts بالتنبيه.
- عند compromise عزل الخدمة أو credential source، revoke sessions، rotate keys، وراجع audit trail. احتفظ بسجل incident في system وصوله محدود.
- عند supplier uncertainty اقفل إعادة mutation، واستخدم owner/admin reconciliation للتحقق من outcome الموثق. عند غياب reference ارفع للمورد، واترك الحالة UNKNOWN لغاية evidence.
- عند اختلاف payment وbooking افصل الحالات، وراجع approval events والـ immutable ledger والـ provider receipts. متفترضش refund أو cancellation من timeout أو من نجاح simulated payment.
- Expired offers / passports / OTP / audit / backups لازم يبقى لهم retention معتمد. أي cleanup للـ offers يعتمد على مراجعة foreign keys وdry-run counts وmaintenance window. الحذف التلقائي الحالي محصور في old rate windows وexpired step-up receipts.
