import React, { useState, useEffect } from 'react';
import { useTranslation } from 'react-i18next';
import { DEAL_FILTERS, DEALS } from '../../constants';

/**
 * DealsSection — Flash promotions and limited-time vacation discounts with live countdown.
 */
export const DealsSection = () => {
  const { t } = useTranslation();
  const [activeDealFilter, setActiveDealFilter] = useState('all');
  const [countdown, setCountdown] = useState({ hours: 18, minutes: 42, seconds: 15 });

  useEffect(() => {
    const interval = setInterval(() => {
      setCountdown((prev) => {
        let { hours, minutes, seconds } = prev;
        seconds--;
        if (seconds < 0) {
          seconds = 59;
          minutes--;
        }
        if (minutes < 0) {
          minutes = 59;
          hours--;
        }
        if (hours < 0) {
          hours = 0;
          minutes = 0;
          seconds = 0;
        }
        return { hours, minutes, seconds };
      });
    }, 1000);
    return () => clearInterval(interval);
  }, []);

  const getFilterLabel = (id, fallback) => {
    switch (id) {
      case 'all':
        return t('deals.all');
      case 'flights':
        return t('deals.flightsFilter');
      case 'luxury':
        return t('deals.luxuryFilter');
      case 'gcc':
        return t('deals.gccFilter');
      default:
        return fallback;
    }
  };

  const filteredDeals =
    activeDealFilter === 'all'
      ? DEALS
      : DEALS.filter((d) => d.category === activeDealFilter);

  return (
    <section className="max-w-7xl mx-auto px-4 lg:px-6 mb-16">
      {/* Header */}
      <div className="flex flex-col sm:flex-row items-start sm:items-center justify-between gap-4 mb-6">
        <div>
          <div className="flex items-center gap-3 mb-2">
            <h2 className="text-2xl font-bold font-manrope text-on-surface">{t('deals.title')}</h2>
            <span className="bg-red-500 text-white text-xs font-bold px-3 py-1 rounded-full uppercase tracking-wide animate-pulse-gentle">
              {t('deals.badge')}
            </span>
          </div>
          <div className="flex items-center gap-2 text-sm text-on-surface-variant">
            <span className="material-symbols-outlined text-base">timer</span>
            {t('deals.endsIn')}{' '}
            <span className="font-mono font-bold text-red-600 ltr:direction-ltr inline-block">
              {String(countdown.hours).padStart(2, '0')}h{' '}
              {String(countdown.minutes).padStart(2, '0')}m{' '}
              {String(countdown.seconds).padStart(2, '0')}s
            </span>
          </div>
        </div>
      </div>

      {/* Filter Pills */}
      <div className="flex flex-wrap gap-2 mb-6">
        {DEAL_FILTERS.map((filter) => (
          <button
            key={filter.id}
            onClick={() => setActiveDealFilter(filter.id)}
            className={`px-4 py-2 rounded-full text-sm font-medium transition-colors ${
              activeDealFilter === filter.id
                ? 'bg-primary text-white'
                : 'bg-surface-container text-on-surface-variant hover:bg-surface-container-high'
            }`}
          >
            {getFilterLabel(filter.id, filter.label)}
          </button>
        ))}
      </div>

      {/* Deal Cards */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-5">
        {filteredDeals.map((deal) => (
          <div
            key={deal.id}
            className="bg-white rounded-2xl border border-outline-variant/50 overflow-hidden hover:shadow-xl hover:border-primary/20 transition-all group cursor-pointer"
          >
            {/* Image */}
            <div className="relative h-48 overflow-hidden">
              <img
                src={deal.image}
                alt={deal.title}
                className="w-full h-full object-cover group-hover:scale-105 transition-transform duration-500"
              />
              <div className="absolute top-3 ltr:left-3 rtl:right-3 flex items-center gap-2">
                <span className="bg-red-500 text-white text-[10px] font-bold px-2 py-1 rounded-lg uppercase">
                  {deal.badge}
                </span>
                <span className="bg-black/60 text-white text-[10px] font-bold px-2 py-1 rounded-lg">
                  {deal.save}
                </span>
              </div>
              <button
                className="absolute top-3 ltr:right-3 rtl:left-3 w-8 h-8 bg-white/80 backdrop-blur-sm rounded-full flex items-center justify-center hover:bg-white transition-colors"
                aria-label="Save to wishlist"
              >
                <span className="material-symbols-outlined text-on-surface text-lg">favorite</span>
              </button>
              <div className="absolute bottom-3 ltr:left-3 rtl:right-3 bg-black/50 backdrop-blur-sm text-white text-xs font-semibold px-2.5 py-1 rounded-lg">
                {deal.city}
              </div>
            </div>

            {/* Content */}
            <div className="p-4">
              <h3 className="font-bold text-on-surface text-sm mb-1">{deal.title}</h3>
              <p className="text-on-surface-variant text-xs mb-3 line-clamp-2">{deal.description}</p>
              <div className="flex items-end justify-between">
                <div>
                  <p className="text-xs text-on-surface-variant">{t('common.from')}</p>
                  <p className="text-xl font-bold text-primary font-manrope">
                    {t('common.sar')} {deal.price.toLocaleString()}
                  </p>
                </div>
                <span className="bg-primary/10 text-primary text-[10px] font-bold px-2 py-1 rounded-lg">
                  {t('common.code')}: {deal.promoCode}
                </span>
              </div>
            </div>
          </div>
        ))}
      </div>
    </section>
  );
};

export default DealsSection;
