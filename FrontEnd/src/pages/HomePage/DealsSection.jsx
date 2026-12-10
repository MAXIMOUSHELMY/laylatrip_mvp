import React, { useState, useEffect } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { DEAL_FILTERS, DEALS } from '../../constants';

/**
 * DealsSection — Exclusive Travel Deals inspired by Almosafer & Akbar Travels.
 * Clicking a deal opens a floating preview modal with full offer details before proceeding to booking.
 */
export const DealsSection = () => {
  const { t, i18n } = useTranslation();
  const navigate = useNavigate();
  const lang = (i18n.language || 'en').split('-')[0].toLowerCase();
  const isAr = lang === 'ar';
  const isHi = lang === 'hi';

  const [activeDealFilter, setActiveDealFilter] = useState('all');
  const [selectedDeal, setSelectedDeal] = useState(null);

  useEffect(() => {
    if (!selectedDeal) return undefined;
    const onKeyDown = (e) => {
      if (e.key === 'Escape') setSelectedDeal(null);
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [selectedDeal]);

  const getFilterLabel = (filter) => {
    if (isHi && filter.labelHi) return filter.labelHi;
    if (isAr && filter.labelAr) return filter.labelAr;
    return filter.label;
  };

  const getDealFields = (deal) => ({
    title: isHi ? deal.titleHi : isAr ? deal.titleAr : deal.title,
    desc: isHi ? deal.descriptionHi : isAr ? deal.descriptionAr : deal.description,
    city: isHi ? deal.cityHi : isAr ? deal.cityAr : deal.city,
    typeLabel: isHi ? deal.typeLabelHi : isAr ? deal.typeLabelAr : deal.typeLabel,
    perk: isHi ? deal.perkHi : isAr ? deal.perkAr : deal.perk,
    validity: isHi ? deal.validityHi : isAr ? deal.validityAr : deal.validity,
  });

  const getIncludedItems = (deal) => {
    if (deal.category === 'flights') {
      return isHi
        ? ['कैबिन और चेक-इन बैगेज शामिल', 'तुरंत ई-टिकट पुष्टिकरण', 'लचीली तारीख परिवर्तन नीति']
        : isAr
        ? ['تشمل أمتعة المقصورة والأمتعة المشحونة', 'إصدار فوري للتذكرة الإلكترونية', 'خيارات مرنة لتعديل التاريخ']
        : ['Cabin & checked baggage allowance', 'Instant e-ticket confirmation', 'Flexible date change options'];
    }
    if (deal.category === 'hotels') {
      return isHi
        ? ['दैनिक बुफे नाश्ता', 'चुनिंदा कमरों पर मुफ्त रद्दीकरण', 'त्वरित चेक-इन सहायता']
        : isAr
        ? ['إفطار بوفيه يومي', 'إلغاء مجاني على الغرف المختارة', 'تأكيد فوري لحجز الفندق']
        : ['Daily buffet breakfast', 'Free cancellation on select rooms', 'Instant hotel confirmation'];
    }
    return isHi
      ? ['उड़ान + होटल + एयरपोर्ट पिकअप समन्वित', '24/7 बहुभाषी सहायता', 'तुरंत बुकिंग पुष्टिकरण']
      : isAr
      ? ['تنسيق متكامل للطيران والفندق والتوصيل', 'دعم عملاء على مدار الساعة', 'تأكيد فوري للحجز']
      : ['Coordinated flight, stay & transfer options', '24/7 multilingual traveler support', 'Instant booking confirmation'];
  };

  const filteredDeals =
    activeDealFilter === 'all'
      ? DEALS
      : DEALS.filter((d) => d.category === activeDealFilter);

  const activeFields = selectedDeal ? getDealFields(selectedDeal) : null;

  return (
    <section className="max-w-7xl mx-auto px-4 lg:px-6 mb-16">
      {/* Header */}
      <div className="flex flex-col sm:flex-row items-start sm:items-end justify-between gap-4 mb-6">
        <div>
          <div className="flex items-center gap-2.5 mb-1.5">
            <span className="inline-flex items-center gap-1 bg-primary/10 text-primary text-xs font-bold px-3 py-1 rounded-full">
              <span className="material-symbols-outlined text-sm">verified</span>
              {isHi ? 'क्यूरेटेड ऑफ़र' : isAr ? 'عروض مختارة' : 'Curated Offers'}
            </span>
          </div>
          <h2 className="text-2xl sm:text-3xl font-bold font-manrope text-on-surface">
            {t('deals.title')}
          </h2>
          <p className="text-sm text-on-surface-variant mt-1">
            {isHi
              ? 'उड़ानों, होटलों और संपूर्ण हॉलिडे पैकेज पर पारदर्शी किराया और लचीले लाभ।'
              : isAr
              ? 'أسعار واضحة ومزايا مرنة على الطيران والفنادق وباقات العطلات.'
              : 'Transparent fares and flexible perks across flights, hotels, and curated holiday packages.'}
          </p>
        </div>

        <Link
          to="/packages"
          className="inline-flex items-center gap-1.5 text-sm font-bold text-primary hover:underline shrink-0"
        >
          <span>{isHi ? 'सभी पैकेज देखें' : isAr ? 'استعرض جميع الباقات' : 'View All Packages'}</span>
          <span className="material-symbols-outlined text-base rtl-flip">arrow_forward</span>
        </Link>
      </div>

      {/* Category Filter Pills */}
      <div className="flex flex-wrap gap-2 mb-6">
        {DEAL_FILTERS.map((filter) => (
          <button
            key={filter.id}
            type="button"
            onClick={() => setActiveDealFilter(filter.id)}
            className={`px-4 py-2 rounded-full text-sm font-semibold transition-colors ${
              activeDealFilter === filter.id
                ? 'bg-primary text-white shadow-sm'
                : 'bg-surface-container text-on-surface-variant hover:bg-surface-container-high'
            }`}
          >
            {getFilterLabel(filter)}
          </button>
        ))}
      </div>

      {/* Deal Cards */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-5">
        {filteredDeals.map((deal) => {
          const { title, desc, city, typeLabel, perk, validity } = getDealFields(deal);

          return (
            <div
              key={deal.id}
              onClick={() => setSelectedDeal(deal)}
              className="bg-white rounded-2xl border border-outline-variant/50 overflow-hidden hover:shadow-xl hover:border-primary/30 transition-all group cursor-pointer flex flex-col"
            >
              {/* Image */}
              <div className="relative h-44 overflow-hidden">
                <img
                  src={deal.image}
                  alt={title}
                  className="w-full h-full object-cover group-hover:scale-105 transition-transform duration-500"
                />
                <div className="absolute inset-0 bg-gradient-to-t from-black/60 via-transparent to-black/20" />
                <div className="absolute top-3 ltr:left-3 rtl:right-3 flex items-center gap-1.5">
                  <span className="bg-white/95 text-[#021c3a] text-[10px] font-bold px-2.5 py-1 rounded-lg shadow-sm">
                    {typeLabel}
                  </span>
                </div>
                <div className="absolute bottom-3 ltr:left-3 rtl:right-3 right-3 flex items-center justify-between gap-2">
                  <span className="text-white text-sm font-bold drop-shadow">
                    {city}
                  </span>
                  <span className="bg-emerald-500/90 text-white text-[10px] font-bold px-2 py-0.5 rounded-md">
                    {perk}
                  </span>
                </div>
              </div>

              {/* Content */}
              <div className="p-4 flex-1 flex flex-col justify-between">
                <div>
                  <div className="flex items-center gap-1.5 text-[11px] text-primary font-semibold mb-1.5">
                    <span className="material-symbols-outlined text-sm">event_available</span>
                    <span>{validity}</span>
                  </div>
                  <h3 className="font-bold text-on-surface text-sm mb-1.5 line-clamp-1">
                    {title}
                  </h3>
                  <p className="text-on-surface-variant text-xs mb-4 line-clamp-2 leading-relaxed">
                    {desc}
                  </p>
                </div>

                <div className="flex items-end justify-between pt-3 border-t border-outline-variant/20">
                  <div>
                    <p className="text-[11px] text-on-surface-variant">{t('common.from')}</p>
                    <p className="text-lg font-extrabold text-primary font-manrope">
                      {t('common.sar')} {deal.price.toLocaleString()}
                    </p>
                  </div>
                  <span className="inline-flex items-center gap-1 bg-primary/10 group-hover:bg-primary text-primary group-hover:text-white text-xs font-bold px-3 py-1.5 rounded-xl transition-colors">
                    {isHi ? 'विवरण देखें' : isAr ? 'عرض التفاصيل' : 'View Deal'}
                    <span className="material-symbols-outlined text-sm rtl-flip">arrow_forward</span>
                  </span>
                </div>
              </div>
            </div>
          );
        })}
      </div>

      {/* Floating Deal Preview Modal */}
      {selectedDeal && activeFields && (
        <div
          onClick={() => setSelectedDeal(null)}
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/60 backdrop-blur-sm p-4"
        >
          <div
            onClick={(e) => e.stopPropagation()}
            className="bg-white rounded-3xl max-w-lg w-full overflow-hidden shadow-2xl border border-outline-variant/30 animate-fade-in"
          >
            {/* Modal Image Header */}
            <div className="relative h-56">
              <img
                src={selectedDeal.image}
                alt={activeFields.title}
                className="w-full h-full object-cover"
              />
              <div className="absolute inset-0 bg-gradient-to-t from-black/75 via-black/25 to-transparent" />
              <button
                type="button"
                onClick={() => setSelectedDeal(null)}
                aria-label="Close"
                className="absolute top-4 ltr:right-4 rtl:left-4 w-9 h-9 rounded-full bg-white/90 hover:bg-white text-[#021c3a] flex items-center justify-center shadow-md transition-colors"
              >
                <span className="material-symbols-outlined text-xl">close</span>
              </button>
              <div className="absolute top-4 ltr:left-4 rtl:right-4 flex items-center gap-2">
                <span className="bg-white/95 text-[#021c3a] text-xs font-bold px-3 py-1 rounded-lg">
                  {activeFields.typeLabel}
                </span>
                <span className="bg-emerald-500 text-white text-xs font-bold px-3 py-1 rounded-lg">
                  {activeFields.perk}
                </span>
              </div>
              <div className="absolute bottom-4 ltr:left-5 rtl:right-5 ltr:right-5 rtl:left-5 text-white">
                <p className="text-xs font-semibold text-white/80 uppercase tracking-wider">
                  {activeFields.city}
                </p>
                <h3 className="font-manrope text-xl font-extrabold mt-0.5">
                  {activeFields.title}
                </h3>
              </div>
            </div>

            {/* Modal Body */}
            <div className="p-6 space-y-5">
              <div className="flex flex-wrap items-center justify-between gap-2 pb-3 border-b border-outline-variant/20">
                <div className="inline-flex items-center gap-1.5 text-xs font-semibold text-primary bg-primary/10 px-3 py-1.5 rounded-full">
                  <span className="material-symbols-outlined text-base">event_available</span>
                  <span>{activeFields.validity}</span>
                </div>
                <div className="text-end">
                  <span className="text-[11px] text-on-surface-variant block">{t('common.from')}</span>
                  <span className="font-manrope text-2xl font-extrabold text-primary">
                    {t('common.sar')} {selectedDeal.price.toLocaleString()}
                  </span>
                </div>
              </div>

              <p className="text-sm text-on-surface-variant leading-relaxed">
                {activeFields.desc}
              </p>

              {/* What's Included */}
              <div className="bg-surface-container-low rounded-2xl p-4 space-y-2">
                <p className="text-xs font-bold text-on-surface uppercase tracking-wide">
                  {isHi ? 'इस ऑफ़र में क्या शामिल है' : isAr ? 'ماذا يشمل هذا العرض؟' : "What's included"}
                </p>
                <ul className="space-y-1.5">
                  {getIncludedItems(selectedDeal).map((item) => (
                    <li key={item} className="flex items-center gap-2 text-xs text-on-surface">
                      <span className="material-symbols-outlined text-emerald-600 text-base">check_circle</span>
                      <span>{item}</span>
                    </li>
                  ))}
                </ul>
              </div>

              {/* Actions */}
              <div className="flex items-center gap-3 pt-1">
                <button
                  type="button"
                  onClick={() => setSelectedDeal(null)}
                  className="px-5 py-3 rounded-xl border border-outline-variant text-sm font-bold text-on-surface hover:bg-surface-container transition-colors"
                >
                  {isHi ? 'बंद करें' : isAr ? 'إغلاق' : 'Close'}
                </button>
                <button
                  type="button"
                  onClick={() => {
                    const target = selectedDeal.targetRoute || '/packages';
                    setSelectedDeal(null);
                    navigate(target);
                  }}
                  className="flex-1 py-3 px-5 rounded-xl bg-primary hover:bg-primary-container text-white text-sm font-bold transition-colors shadow-md flex items-center justify-center gap-2"
                >
                  <span>{isHi ? 'बुकिंग के लिए आगे बढ़ें' : isAr ? 'المتابعة للحجز' : 'Continue to Booking'}</span>
                  <span className="material-symbols-outlined text-base rtl-flip">arrow_forward</span>
                </button>
              </div>
            </div>
          </div>
        </div>
      )}
    </section>
  );
};

export default DealsSection;
