import React from 'react';
import { useTranslation } from 'react-i18next';
import { POPULAR_HOTEL_DESTINATIONS } from '../../constants/hotelsData';

/**
 * PopularDestinations — 6-card destination grid for HotelsPage.
 * Clicking a destination triggers a hotel search in that city.
 */
export const PopularDestinations = ({ onSelectCity }) => {
  const { t, i18n } = useTranslation();
  const isAr = (i18n.language || 'en').startsWith('ar');

  return (
    <section className="w-full py-16 lg:py-24 bg-surface">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-12">
        <div className="flex flex-col md:flex-row md:items-end justify-between mb-10 gap-4">
          <div>
            <span className="text-xs sm:text-sm text-primary font-bold uppercase tracking-wider block mb-1">
              {t('hotels.popular.eyebrow')}
            </span>
            <h2 className="font-manrope text-2xl sm:text-4xl text-on-surface font-bold">
              {t('hotels.popular.title')}
            </h2>
            <p className="text-sm sm:text-base text-on-surface-variant mt-1">
              {t('hotels.popular.subtitle')}
            </p>
          </div>
          <button
            type="button"
            onClick={() => onSelectCity('')}
            className="inline-flex items-center gap-1.5 text-sm text-primary hover:text-primary-container font-semibold group transition-all"
          >
            <span>{t('hotels.popular.viewAll')}</span>
            <span className="material-symbols-outlined text-[18px] rtl-flip group-hover:translate-x-1 transition-transform">
              arrow_forward
            </span>
          </button>
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-6">
          {POPULAR_HOTEL_DESTINATIONS.map((dest) => (
            <button
              key={dest.id}
              type="button"
              onClick={() => onSelectCity(dest.city)}
              className="group relative h-80 rounded-2xl overflow-hidden shadow-sm hover:shadow-xl transition-all duration-300 text-start w-full"
            >
              <div
                className="absolute inset-0 bg-cover bg-center group-hover:scale-105 transition-transform duration-500"
                style={{ backgroundImage: `url('${dest.image}')` }}
              />
              <div className="absolute inset-0 bg-gradient-to-t from-inverse-surface/90 via-inverse-surface/30 to-transparent" />
              <div className="absolute top-4 ltr:right-4 rtl:left-4 bg-surface/90 backdrop-blur-md px-3 py-1 rounded-full shadow-sm">
                <span className="text-xs font-bold text-on-surface">
                  {t('hotels.popular.fromPrice', { price: dest.priceFrom })}
                </span>
              </div>
              <div className="absolute bottom-5 left-5 right-5 text-inverse-on-surface">
                <span className="text-[11px] uppercase tracking-wider text-tertiary-fixed font-semibold">
                  {isAr ? dest.countryAr : dest.country}
                </span>
                <h3 className="font-manrope text-xl font-bold text-surface-bright mt-0.5">
                  {isAr ? dest.cityAr : dest.city}
                </h3>
                <p className="text-xs text-inverse-on-surface/80 mt-1">
                  {isAr ? dest.subtitleAr : dest.subtitle}
                </p>
              </div>
            </button>
          ))}
        </div>
      </div>
    </section>
  );
};

export default PopularDestinations;
