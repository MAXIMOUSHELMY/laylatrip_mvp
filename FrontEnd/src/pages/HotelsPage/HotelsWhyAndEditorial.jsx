import React from 'react';
import { useTranslation } from 'react-i18next';
import {
  HOTEL_EDITORIALS,
  TRENDING_HOTEL_COLUMNS,
} from '../../constants/hotelsData';
import { NewsletterSection } from '../HomePage/NewsletterSection';

/**
 * HotelsWhyAndEditorial — LaylaTrip Standard pillars, Editorial Desk,
 * Trending Hotel Searches directory, and Newsletter subscription.
 */
export const HotelsWhyAndEditorial = ({ onSelectCity }) => {
  const { t } = useTranslation();

  const pillars = [
    {
      icon: 'price_check',
      titleKey: 'hotels.why.p1Title',
      descKey: 'hotels.why.p1Desc',
    },
    {
      icon: 'verified_user',
      titleKey: 'hotels.why.p2Title',
      descKey: 'hotels.why.p2Desc',
    },
    {
      icon: 'event_available',
      titleKey: 'hotels.why.p3Title',
      descKey: 'hotels.why.p3Desc',
    },
    {
      icon: 'headset_mic',
      titleKey: 'hotels.why.p4Title',
      descKey: 'hotels.why.p4Desc',
    },
  ];

  return (
    <>
      {/* Why Book With LaylaTrip */}
      <section className="w-full py-16 lg:py-24 bg-surface-container-low">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-12">
          <div className="text-center max-w-2xl mx-auto mb-14">
            <span className="text-xs sm:text-sm text-primary font-bold uppercase tracking-wider block mb-1">
              {t('hotels.why.eyebrow')}
            </span>
            <h2 className="font-manrope text-2xl sm:text-4xl text-on-surface font-bold">
              {t('hotels.why.title')}
            </h2>
            <p className="text-sm sm:text-base text-on-surface-variant mt-2">
              {t('hotels.why.subtitle')}
            </p>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-6">
            {pillars.map((pillar) => (
              <div
                key={pillar.titleKey}
                className="bg-surface-container-lowest rounded-2xl p-6 shadow-sm hover:shadow-md transition-all flex flex-col"
              >
                <div className="w-12 h-12 rounded-xl bg-primary-fixed flex items-center justify-center text-primary mb-5">
                  <span className="material-symbols-outlined text-[26px]">{pillar.icon}</span>
                </div>
                <h3 className="font-manrope text-lg font-bold text-on-surface mb-2">
                  {t(pillar.titleKey)}
                </h3>
                <p className="text-xs sm:text-sm text-on-surface-variant leading-relaxed">
                  {t(pillar.descKey)}
                </p>
              </div>
            ))}
          </div>
        </div>
      </section>

      {/* Travel Inspiration / Editorial */}
      <section className="w-full py-16 lg:py-24 bg-surface">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-12">
          <div className="flex flex-col md:flex-row md:items-end justify-between mb-10 gap-4">
            <div>
              <span className="text-xs sm:text-sm text-primary font-bold uppercase tracking-wider block mb-1">
                {t('hotels.editorial.eyebrow')}
              </span>
              <h2 className="font-manrope text-2xl sm:text-4xl text-on-surface font-bold">
                {t('hotels.editorial.title')}
              </h2>
              <p className="text-sm sm:text-base text-on-surface-variant mt-1">
                {t('hotels.editorial.subtitle')}
              </p>
            </div>
            <a
              href="#magazine"
              onClick={(e) => e.preventDefault()}
              className="inline-flex items-center gap-1.5 text-sm text-primary hover:text-primary-container font-semibold transition-all"
            >
              <span>{t('hotels.editorial.exploreMagazine')}</span>
              <span className="material-symbols-outlined text-[18px] rtl-flip">arrow_forward</span>
            </a>
          </div>

          <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
            {HOTEL_EDITORIALS.map((article) => (
              <article
                key={article.id}
                className="bg-surface-container-lowest rounded-2xl overflow-hidden shadow-sm hover:shadow-lg transition-all group flex flex-col"
              >
                <div className="h-60 overflow-hidden relative">
                  <div
                    className="w-full h-full bg-cover bg-center group-hover:scale-105 transition-transform duration-500"
                    style={{ backgroundImage: `url('${article.image}')` }}
                  />
                  <span className="absolute top-4 ltr:left-4 rtl:right-4 px-3 py-1 rounded-full bg-surface/90 backdrop-blur-md text-xs font-semibold text-on-surface">
                    {t(article.tagKey)}
                  </span>
                </div>
                <div className="p-6 flex-1 flex flex-col justify-between">
                  <div>
                    <span className="text-xs text-outline">{t(article.metaKey)}</span>
                    <h3 className="font-manrope text-lg font-bold text-on-surface group-hover:text-primary transition-colors mt-2 mb-3">
                      {t(article.titleKey)}
                    </h3>
                    <p className="text-xs sm:text-sm text-on-surface-variant line-clamp-2">
                      {t(article.descKey)}
                    </p>
                  </div>
                  <div className="pt-5">
                    <a
                      href="#article"
                      onClick={(e) => e.preventDefault()}
                      className="inline-flex items-center gap-1 text-sm text-primary hover:text-primary-container font-semibold transition-all"
                    >
                      <span>{t('hotels.editorial.readArticle')}</span>
                      <span className="material-symbols-outlined text-[18px] rtl-flip">
                        arrow_forward
                      </span>
                    </a>
                  </div>
                </div>
              </article>
            ))}
          </div>
        </div>
      </section>

      {/* Trending Hotel Searches */}
      <section className="w-full py-16 bg-surface-container-low mb-12">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-12">
          <div className="mb-8">
            <span className="text-xs sm:text-sm text-primary font-bold uppercase tracking-wider block mb-1">
              {t('hotels.trending.eyebrow')}
            </span>
            <h2 className="font-manrope text-2xl sm:text-4xl text-on-surface font-bold">
              {t('hotels.trending.title')}
            </h2>
          </div>

          <div className="grid grid-cols-2 md:grid-cols-4 gap-8">
            {TRENDING_HOTEL_COLUMNS.map((col) => (
              <div key={col.titleKey}>
                <h4 className="font-manrope text-base font-bold text-on-surface mb-4">
                  {t(col.titleKey)}
                </h4>
                <ul className="space-y-2.5">
                  {col.cities.map((item) => (
                    <li key={item.city}>
                      <button
                        type="button"
                        onClick={() => onSelectCity(item.city)}
                        className="text-xs sm:text-sm text-on-surface-variant hover:text-primary transition-colors text-start"
                      >
                        {t(item.labelKey)}
                      </button>
                    </li>
                  ))}
                </ul>
              </div>
            ))}
          </div>
        </div>
      </section>

      <NewsletterSection />
    </>
  );
};

export default HotelsWhyAndEditorial;
