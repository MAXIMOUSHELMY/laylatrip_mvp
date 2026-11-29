import React from 'react';
import { useTranslation } from 'react-i18next';
import { INTERNATIONAL_STAYS, GCC_CLOSER_STAYS } from '../../constants/hotelsData';

/**
 * InternationalAndGccStays — International 4-card grid + GCC 6-city regional strip.
 */
export const InternationalAndGccStays = ({ onSelectCity }) => {
  const { t, i18n } = useTranslation();
  const isAr = (i18n.language || 'en').startsWith('ar');

  return (
    <>
      {/* International Hotel Destinations */}
      <section className="w-full py-16 bg-surface-container-low">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-12">
          <div className="mb-10">
            <span className="text-xs sm:text-sm text-primary font-bold uppercase tracking-wider block mb-1">
              {t('hotels.international.eyebrow')}
            </span>
            <h2 className="font-manrope text-2xl sm:text-4xl text-on-surface font-bold">
              {t('hotels.international.title')}
            </h2>
            <p className="text-sm sm:text-base text-on-surface-variant mt-1">
              {t('hotels.international.subtitle')}
            </p>
          </div>

          <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-6">
            {INTERNATIONAL_STAYS.map((item) => (
              <div
                key={item.id}
                className="bg-surface-container-lowest rounded-2xl overflow-hidden shadow-sm hover:shadow-lg transition-all group flex flex-col"
              >
                <div className="h-64 overflow-hidden relative">
                  <div
                    className="w-full h-full bg-cover bg-center group-hover:scale-105 transition-transform duration-500"
                    style={{ backgroundImage: `url('${item.image}')` }}
                  />
                  <div className="absolute inset-0 bg-gradient-to-t from-inverse-surface/80 via-transparent to-transparent" />
                  <span className="absolute bottom-3 ltr:left-4 rtl:right-4 text-[11px] font-bold text-tertiary-fixed uppercase">
                    {isAr ? item.countryAr : item.country}
                  </span>
                </div>
                <div className="p-6 flex-1 flex flex-col justify-between">
                  <div>
                    <h3 className="font-manrope text-xl font-bold text-on-surface mb-1">
                      {isAr ? item.cityAr : item.city}
                    </h3>
                    <p className="text-xs sm:text-sm text-on-surface-variant mb-4">
                      {isAr ? item.descAr : item.desc}
                    </p>
                  </div>
                  <button
                    type="button"
                    onClick={() => onSelectCity(item.city)}
                    className="inline-flex items-center gap-1.5 text-sm text-primary hover:text-primary-container font-semibold transition-all"
                  >
                    <span>{t('hotels.international.exploreCta')}</span>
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

      {/* GCC Closer to Home */}
      <section className="w-full py-16 lg:py-24 bg-surface">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-12">
          <div className="mb-10">
            <span className="text-xs sm:text-sm text-primary font-bold uppercase tracking-wider block mb-1">
              {t('hotels.gcc.eyebrow')}
            </span>
            <h2 className="font-manrope text-2xl sm:text-4xl text-on-surface font-bold">
              {t('hotels.gcc.title')}
            </h2>
            <p className="text-sm sm:text-base text-on-surface-variant mt-1">
              {t('hotels.gcc.subtitle')}
            </p>
          </div>

          <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-6 gap-4">
            {GCC_CLOSER_STAYS.map((hub) => (
              <button
                key={hub.city}
                type="button"
                onClick={() => onSelectCity(hub.city)}
                className="bg-surface-container-low hover:bg-surface-container p-4 rounded-2xl transition-all group text-center flex flex-col items-center"
              >
                <div className="w-16 h-16 rounded-full overflow-hidden mb-3 shadow-sm group-hover:scale-105 transition-transform">
                  <div
                    className="w-full h-full bg-cover bg-center"
                    style={{ backgroundImage: `url('${hub.image}')` }}
                  />
                </div>
                <h4 className="font-manrope text-base font-bold text-on-surface group-hover:text-primary transition-colors">
                  {isAr ? hub.cityAr : hub.city}
                </h4>
                <span className="text-xs text-outline mt-0.5">
                  {t('hotels.gcc.staysCount', { count: hub.staysCount })}
                </span>
              </button>
            ))}
          </div>
        </div>
      </section>
    </>
  );
};

export default InternationalAndGccStays;
