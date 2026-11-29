import React from 'react';
import { useTranslation } from 'react-i18next';
import { EXCLUSIVE_HOTEL_DEALS } from '../../constants/hotelsData';

/**
 * ExclusiveDeals — 3-card promotional deals grid for HotelsPage.
 */
export const ExclusiveDeals = ({ onSelectCity }) => {
  const { t } = useTranslation();

  return (
    <section className="w-full py-16 bg-surface-container-low">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-12">
        <div className="mb-10">
          <span className="text-xs sm:text-sm text-primary font-bold uppercase tracking-wider block mb-1">
            {t('hotels.deals.eyebrow')}
          </span>
          <h2 className="font-manrope text-2xl sm:text-4xl text-on-surface font-bold">
            {t('hotels.deals.title')}
          </h2>
          <p className="text-sm sm:text-base text-on-surface-variant mt-1">
            {t('hotels.deals.subtitle')}
          </p>
        </div>

        <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
          {EXCLUSIVE_HOTEL_DEALS.map((deal) => (
            <div
              key={deal.id}
              className="bg-surface-container-lowest rounded-2xl overflow-hidden shadow-sm hover:shadow-md transition-all flex flex-col justify-between p-6 relative group"
            >
              <div>
                <div className="flex items-center justify-between gap-4 mb-4">
                  <span className="px-3 py-1 rounded-full bg-error text-on-error text-[11px] font-bold tracking-wide uppercase">
                    {t(deal.badgeKey)}
                  </span>
                  <span className="text-xs text-outline">{t(deal.validityKey)}</span>
                </div>
                <div className="h-44 rounded-xl overflow-hidden mb-5">
                  <div
                    className="w-full h-full bg-cover bg-center group-hover:scale-105 transition-transform duration-500"
                    style={{ backgroundImage: `url('${deal.image}')` }}
                  />
                </div>
                <h3 className="font-manrope text-xl font-bold text-on-surface mb-2">
                  {t(deal.titleKey)}
                </h3>
                <p className="text-xs sm:text-sm text-on-surface-variant mb-6">
                  {t(deal.descKey)}
                </p>
              </div>
              <div className="pt-4 flex items-center justify-between border-t border-outline-variant/15">
                <span className="text-xs sm:text-sm font-bold text-primary">
                  {t(deal.priceLabelKey)}
                </span>
                <button
                  type="button"
                  onClick={() => onSelectCity(deal.cityFilter)}
                  className="inline-flex items-center gap-1 text-sm text-primary hover:text-primary-container font-semibold transition-all"
                >
                  <span>{t('hotels.deals.exploreDeal')}</span>
                  <span className="material-symbols-outlined text-[18px] rtl-flip">
                    arrow_forward
                  </span>
                </button>
              </div>
            </div>
          ))}
        </div>
      </div>
    </section>
  );
};

export default ExclusiveDeals;
