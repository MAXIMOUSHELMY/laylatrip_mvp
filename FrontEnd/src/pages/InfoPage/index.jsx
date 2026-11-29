import React, { useState } from 'react';
import { Link } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import Header from '../../components/layout/Header';
import Footer from '../../components/layout/Footer';

const PAGES_CONTENT = {
  contact: {
    titleEn: 'Contact LaylaTrip Support',
    titleAr: 'تواصل مع دعم ليلى تريب',
    subtitleEn: '24/7 bilingual travel assistance in Arabic and English.',
    subtitleAr: 'خدمة عملاء متواصلة 24/7 باللغتين العربية والإنجليزية.',
    bodyEn:
      'Need help with an existing booking, flight schedule change, or hotel request? Reach our concierge team anytime via email at support@laylatrip.com or through Ask Layla AI assistant.',
    bodyAr:
      'هل تحتاج مساعدة في حجز حالي أو تعديل موعد رحلة؟ فريقنا متاح على مدار الساعة عبر البريد support@laylatrip.com أو مباشرة من خلال مساعد ليلى الذكي.',
    showContactForm: true,
  },
  faq: {
    titleEn: 'Frequently Asked Questions',
    titleAr: 'الأسئلة الشائعة',
    subtitleEn: 'Quick answers about bookings, refunds, OTP verification, and Ask Layla.',
    subtitleAr: 'إجابات سريعة حول الحجوزات، الاسترداد، التحقق، ومساعد ليلى الذكي.',
    bodyEn:
      '• Can I cancel my hotel booking? Most hotel rates marked "Free Cancellation" can be cancelled directly from Manage My Booking.\n• How does Ask Layla work? Simply type your destination, travel dates, travelers, and budget in Arabic or English to receive tailored trip plans.',
    bodyAr:
      '• هل يمكنني إلغاء حجز الفندق؟ نعم، الحجوزات التي تشمل "إلغاء مجاني" يمكن إلغاؤها من صفحة إدارة الحجوزات.\n• كيف يعمل مساعد ليلى؟ اكتب وجهتك وميزانيتك وعدد المسافرين بالعامية المصرية أو الفصحى أو الإنجليزية ليقترح لك أفضل خطة.',
  },
  baggage: {
    titleEn: 'Baggage Allowance Guide',
    titleAr: 'دليل الأمتعة والحقائب',
    subtitleEn: 'Understand cabin & checked baggage rules before you fly.',
    subtitleAr: 'تعرّف على سياسات حقائب اليد والشحن قبل السفر.',
    bodyEn:
      'Checked baggage allowance depends on the airline fare class displayed during flight search. LaylaTrip clearly labels every offer with included checked bags before checkout.',
    bodyAr:
      'تختلف أوزان الحقائب المشحونة حسب شركة الطيران وفئة التذكرة. تعرض ليلى تريب بوضوح عدد الحقائب المشمولة في كل عرض طيران قبل إتمام الحجز.',
  },
  terms: {
    titleEn: 'Terms of Service',
    titleAr: 'شروط الاستخدام',
    subtitleEn: 'LaylaTrip Platform Terms & Conditions.',
    subtitleAr: 'الشروط والأحكام الخاصة بمنصة ليلى تريب.',
    bodyEn:
      'All flight and hotel quotes are subject to real-time supplier revalidation prior to final ticketing and confirmation. Users are responsible for ensuring valid passports and travel visas.',
    bodyAr:
      'تخضع جميع أسعار الطيران والفنادق لإعادة التحقق الفوري من المزود قبل الإصدار النهائي. يتحمل المسافر مسؤولية صلاحية جواز السفر والتأشيرات المطلوبة.',
  },
  privacy: {
    titleEn: 'Privacy Policy',
    titleAr: 'سياسة الخصوصية',
    subtitleEn: 'How LaylaTrip protects your personal & travel data.',
    subtitleAr: 'كيف تحمي ليلى تريب بياناتك الشخصية وبيانات السفر.',
    bodyEn:
      'LaylaTrip encrypts authentication credentials with BCrypt, secures API sessions with JWT tokens, and never sells traveler details to third parties.',
    bodyAr:
      'تقوم ليلى تريب بتشفير كلمات المرور باستخدام BCrypt وتأمين الجلسات عبر JWT ولا تشارك بيانات المسافرين مع أي جهات خارجية لأغراض تجارية.',
  },
  cookies: {
    titleEn: 'Cookie Settings',
    titleAr: 'إعدادات ملفات تعريف الارتباط',
    subtitleEn: 'Manage your language, currency, and session preferences.',
    subtitleAr: 'إدارة تفضيلات اللغة والعملة والجلسات.',
    bodyEn:
      'We use essential storage tokens to remember your preferred language (EN/AR), selected currency, and authenticated session.',
    bodyAr:
      'نستخدم ملفات التخزين الأساسية لحفظ تفضيلات اللغة (العربية/الإنجليزية)، العملة المختارة، وجلسة تسجيل الدخول.',
  },
  'consumer-protection': {
    titleEn: 'Consumer Protection',
    titleAr: 'حماية المستهلك وحقوق المسافر',
    subtitleEn: 'Transparent pricing with zero hidden fees.',
    subtitleAr: 'شفافية كاملة في الأسعار بدون أي رسوم خفية.',
    bodyEn:
      'LaylaTrip displays supplier prices, service fees, and cancellation policies transparently before you confirm any booking.',
    bodyAr:
      'تعرض ليلى تريب تفاصيل السعر ورسوم الخدمة وسياسة الإلغاء بوضوح تام قبل تأكيد أي حجز.',
  },
  careers: {
    titleEn: 'Careers at LaylaTrip',
    titleAr: 'الوظائف في ليلى تريب',
    subtitleEn: 'Build the future of AI-powered travel in the Middle East.',
    subtitleAr: 'شارك في بناء مستقبل السفر المدعوم بالذكاء الاصطناعي في الشرق الأوسط.',
    bodyEn:
      'We are always looking for talented engineers, AI researchers, and travel operations specialists. Send your portfolio to careers@laylatrip.com.',
    bodyAr:
      'نبحث دائماً عن مطورين، مهندسي ذكاء اصطناعي، ومختصين في قطاع السياحة والسفر. أرسل سيرتك الذاتية إلى careers@laylatrip.com.',
  },
  press: {
    titleEn: 'Press & Media',
    titleAr: 'المركز الإعلامي',
    subtitleEn: 'LaylaTrip brand assets and media inquiries.',
    subtitleAr: 'أخبار ليلى تريب والبيانات الصحفية.',
    bodyEn: 'For press inquiries and official LaylaTrip brand kits, contact press@laylatrip.com.',
    bodyAr: 'للاستفسارات الإعلامية والملفات الصحفية الرسمية، تواصل عبر press@laylatrip.com.',
  },
  investors: {
    titleEn: 'Investor Relations',
    titleAr: 'علاقات المستثمرين',
    subtitleEn: 'LaylaTrip growth metrics & regional travel technology roadmap.',
    subtitleAr: 'رؤية ليلى تريب ونمو تقنيات السفر في المنطقة.',
    bodyEn:
      'LaylaTrip combines multilingual conversational AI (Ask Layla) with direct global travel supplier connectivity across GCC and Egypt.',
    bodyAr:
      'تجمع ليلى تريب بين المساعد الذكي متعدد اللغات (اسأل ليلى) والربط المباشر مع مزودي الطيران والفنادق العالميين.',
  },
  corporate: {
    titleEn: 'Corporate Travel Solutions',
    titleAr: 'حجوزات الشركات والأعمال',
    subtitleEn: 'Streamlined business travel, consolidated invoicing, and 24/7 support.',
    subtitleAr: 'إدارة سفر الشركات بفواتير موحدة ودعم مخصص على مدار الساعة.',
    bodyEn:
      'Manage executive flights, hotel stays, and airport chauffeur transfers under one corporate dashboard.',
    bodyAr:
      'أدر رحلات العمل وحجوزات الفنادق وتنقلات كبار الشخصيات من لوحة تحكم موحدة لشركتك.',
  },
};

export default function InfoPage({ pageKey }) {
  const { i18n } = useTranslation();
  const isAr = (i18n.language || 'en').startsWith('ar');
  const content = PAGES_CONTENT[pageKey] || PAGES_CONTENT.faq;

  const [sent, setSent] = useState(false);

  return (
    <div className="min-h-screen bg-surface text-on-surface flex flex-col">
      <Header />

      <section className="pt-28 pb-12 lg:pt-36 lg:pb-16 bg-gradient-to-br from-[#0b2347] via-[#13386b] to-[#1a4b8c] text-white">
        <div className="max-w-4xl mx-auto px-4 sm:px-6 lg:px-8">
          <h1 className="font-manrope text-3xl sm:text-4xl font-extrabold">
            {isAr ? content.titleAr : content.titleEn}
          </h1>
          <p className="mt-2 text-white/80 text-sm sm:text-base">
            {isAr ? content.subtitleAr : content.subtitleEn}
          </p>
        </div>
      </section>

      <main className="flex-1 max-w-4xl w-full mx-auto px-4 sm:px-6 lg:px-8 py-12 space-y-8">
        <div className="bg-white rounded-2xl border border-outline-variant/30 p-6 sm:p-8 shadow-sm whitespace-pre-line text-sm sm:text-base leading-relaxed text-on-surface">
          {isAr ? content.bodyAr : content.bodyEn}
        </div>

        {content.showContactForm && (
          <form
            onSubmit={(e) => {
              e.preventDefault();
              setSent(true);
            }}
            className="bg-white rounded-2xl border border-outline-variant/30 p-6 sm:p-8 shadow-sm space-y-4"
          >
            <h2 className="font-manrope text-lg font-bold">
              {isAr ? 'أرسل لنا رسالة' : 'Send us a message'}
            </h2>
            <input
              type="email"
              required
              placeholder={isAr ? 'بريدك الإلكتروني' : 'Your email address'}
              className="w-full px-4 py-3 rounded-xl border border-outline-variant/50 text-sm"
            />
            <textarea
              rows={4}
              required
              placeholder={isAr ? 'كيف يمكننا مساعدتك؟' : 'How can we help you?'}
              className="w-full px-4 py-3 rounded-xl border border-outline-variant/50 text-sm"
            />
            <button
              type="submit"
              className="px-6 py-3 rounded-xl bg-primary text-white font-bold text-sm"
            >
              {sent
                ? isAr
                  ? 'تم إرسال رسالتك بنجاح ✓'
                  : 'Message sent ✓'
                : isAr
                ? 'إرسال الرسالة'
                : 'Send Message'}
            </button>
          </form>
        )}

        <div>
          <Link to="/" className="text-primary font-semibold text-sm hover:underline">
            {isAr ? '← العودة للرئيسية' : '← Back to Home'}
          </Link>
        </div>
      </main>

      <Footer />
    </div>
  );
}
