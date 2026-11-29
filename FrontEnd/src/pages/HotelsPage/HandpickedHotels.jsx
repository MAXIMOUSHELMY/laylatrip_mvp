import React, { useState } from 'react';
import { useTranslation } from 'react-i18next';
import { HOTEL_OFFERS_CATALOG } from '../../constants/hotelsData';

/**
 * HandpickedHotels — 4-card curated hotels showcase with favorite toggle & details trigger.
 */
export const HandpickedHotels = ({ onSelectHotel }) => {
  const { t, i18n } = useTranslation();
  const isAr = (i18n.language || 'en').startsWith('ar');
  const [favorites, setFavorites] = useState({});

  const featuredHotels = HOTEL_OFFERS_CATALOG.slice(0, 4);

  const toggleFavorite = (id) => {
    setFavorites((prev) => ({ ...prev, [id]: !prev[id] }));
  };

  const getBadgeStyle = (type) => {
    if (type === 'topRated') return 'bg-primary-container text-on-primary-container';
    if (type === 'memberRate') return 'bg-secondary-container text-on-secondary-container';
    return 'bg-tertiary text-on-tertiary';
  };

  return (
    <section className="w-full py-16 lg:py-24 bg-surface">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-12">
        <div className="flex flex-col md:flex-row md:items-end justify-between mb-10 gap-4">
          <div>
            <span className="text-xs sm:text-sm text-primary font-bold uppercase tracking-wider block mb-1">
              {t('hotels.handpicked.eyebrow')}
            </span>
            <h2 className="font-manrope text-2xl sm:text-4xl text-on-surface font-bold">
              {t('hotels.handpicked.title')}
            </h2>
            <p className="text-sm sm:text-base text-on-surface-variant mt-1">
              {t('hotels.handpicked.subtitle')}
            </p>
          </div>
          <div className="flex items-center gap-2">
            <button
              aria-label={t('hotels.handpicked.prev')}
              className="w-10 h-10 rounded-full bg-surface-container flex items-center justify-center text-on-surface hover:bg-surface-container-high transition-colors"
              type="button"
            >
              <span className="material-symbols-outlined text-[20px] rtl-flip">chevron_left</span>
            </button>
            <button
              aria-label={t('hotels.handpicked.next')}
              className="w-10 h-10 rounded-full bg-surface-container flex items-center justify-center text-on-surface hover:bg-surface-container-high transition-colors"
              type="button"
            >
              <span className="material-symbols-outlined text-[20px] rtl-flip">chevron_right</span>
            </button>
          </div>
        </div>

        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-6">
          {featuredHotels.map((hotel) => {
            const isFav = !!favorites[hotel.id];
            const amenities = isAr ? hotel.amenitiesAr : hotel.amenities;

            return (
              <div
                key={hotel.id}
                className="bg-surface-container-lowest rounded-2xl overflow-hidden shadow-sm hover:shadow-xl transition-all duration-300 flex flex-col group border border-outline-variant/10"
              >
                <div className="relative h-56 overflow-hidden">
                  <div
                    className="w-full h-full bg-cover bg-center group-hover:scale-105 transition-transform duration-500"
                    style={{ backgroundImage: `url('${hotel.image}')` }}
                  />
                  <span
                    className={`absolute top-3 ltr:left-3 rtl:right-3 px-3 py-1 rounded-md text-xs font-semibold tracking-wide ${getBadgeStyle(
                      hotel.badgeType
                    )}`}
                  >
                    {t(`hotels.badges.${hotel.badgeType}`)}
                  </span>
                  <button
                    type="button"
                    onClick={() => toggleFavorite(hotel.id)}
                    aria-label={t('header.wishlist')}
                    className={`absolute top-3 ltr:right-3 rtl:left-3 w-8 h-8 rounded-full bg-surface-container-lowest/85 backdrop-blur-md flex items-center justify-center transition-colors ${
                      isFav ? 'text-error' : 'text-on-surface hover:text-error'
                    }`}
                  >
                    <span
                      className="material-symbols-outlined text-[18px]"
                      style={{ fontVariationSettings: isFav ? "'FILL' 1" : "'FILL' 0" }}
                    >
                      favorite
                    </span>
                  </button>
                </div>

                <div className="p-5 flex-1 flex flex-col justify-between">
                  <div>
                    <div className="flex items-center justify-between gap-2 mb-1.5">
                      <span className="text-xs text-outline truncate">
                        {isAr ? `${hotel.cityAr}، ${hotel.countryAr}` : `${hotel.city}, ${hotel.country}`}
                      </span>
                      <div className="flex items-center text-tertiary-container shrink-0">
                        {[...Array(hotel.rating)].map((_, idx) => (
                          <span
                            key={idx}
                            className="material-symbols-outlined text-[14px]"
                            style={{ fontVariationSettings: "'FILL' 1" }}
                          >
                            star
                          </span>
                        ))}
                      </div>
                    </div>

                    <h3 className="font-manrope text-lg font-bold text-on-surface group-hover:text-primary transition-colors">
                      {isAr ? hotel.nameAr : hotel.name}
                    </h3>

                    <div className="flex items-center gap-2 mt-2.5 mb-4">
                      <span className="px-2 py-0.5 rounded bg-primary-fixed text-on-surface text-xs font-bold">
                        {hotel.reviewScore}
                      </span>
                      <span className="text-xs text-on-surface font-semibold">
                        {isAr ? hotel.reviewLabelAr : hotel.reviewLabel}
                      </span>
                      <span className="text-xs text-outline">
                        ({hotel.reviewCount.toLocaleString()} {t('hotels.handpicked.reviews')})
                      </span>
                    </div>

                    <div className="flex flex-wrap gap-1.5 mb-5">
                      {amenities.map((tag) => (
                        <span
                          key={tag}
                          className="px-2 py-1 rounded bg-surface-container-low text-[11px] text-on-surface-variant"
                        >
                          {tag}
                        </span>
                      ))}
                    </div>
                  </div>

                  <div className="pt-4 flex items-end justify-between border-t border-outline-variant/15">
                    <div>
                      <span className="block text-xs text-outline line-through">
                        {hotel.offer.currency} {hotel.originalPrice.toLocaleString()}
                      </span>
                      <div className="flex items-baseline gap-1">
                        <span className="font-manrope text-lg font-bold text-on-surface">
                          {hotel.offer.currency} {hotel.offer.totalPrice.toLocaleString()}
                        </span>
                        <span className="text-xs text-outline">{t('hotels.handpicked.perNight')}</span>
                      </div>
                      <span className="text-[11px] text-tertiary block mt-0.5">
                        {hotel.breakfastIncluded
                          ? t('hotels.search.breakfastIncluded')
                          : t('hotels.badges.freeCancellation')}
                      </span>
                    </div>
                    <button
                      type="button"
                      onClick={() => onSelectHotel(hotel)}
                      className="px-4 py-2 rounded-xl bg-primary text-on-primary text-xs font-semibold hover:bg-primary-container transition-all shadow-sm"
                    >
                      {t('hotels.handpicked.viewDetails')}
                    </button>
                  </div>
                </div>
              </div>
            );
          })}
        </div>
      </div>
    </section>
  );
};

export default HandpickedHotels;
