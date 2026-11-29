import React from 'react';
import { useTranslation } from 'react-i18next';

/**
 * HotelSearchResults — Displays filtered hotels and offers matching the search query,
 * with ERD-backed offer fields (cancellationPolicy, roomDescription, totalPrice, currency).
 */
export const HotelSearchResults = ({
  results,
  searchParams,
  hasSearched,
  onSelectHotel,
  onClearSearch,
}) => {
  const { t, i18n } = useTranslation();
  const isAr = (i18n.language || 'en').startsWith('ar');

  if (!hasSearched) return null;

  return (
    <section id="hotel-search-results" className="w-full py-12 bg-surface-container-low border-b border-outline-variant/20">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-12">
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 mb-8">
          <div>
            <span className="text-xs font-bold uppercase tracking-wider text-primary block mb-1">
              {t('hotels.results.eyebrow')}
            </span>
            <h2 className="font-manrope text-2xl sm:text-3xl font-bold text-on-surface">
              {t('hotels.results.title', {
                count: results.length,
                city: searchParams.city || t('hotels.results.allCities'),
              })}
            </h2>
            <p className="text-sm text-on-surface-variant mt-1">
              {searchParams.checkIn} → {searchParams.checkOut} •{' '}
              {t('hotels.search.roomsAdultsSummary', {
                rooms: searchParams.roomsCount,
                adults: searchParams.adultsCount,
              })}
            </p>
          </div>
          <button
            type="button"
            onClick={onClearSearch}
            className="self-start sm:self-auto px-4 py-2 rounded-xl border border-outline-variant bg-surface-container-lowest text-sm font-semibold text-on-surface hover:bg-surface-container transition-colors"
          >
            {t('hotels.results.clearFilters')}
          </button>
        </div>

        {results.length === 0 ? (
          <div className="bg-surface-container-lowest rounded-2xl p-10 text-center border border-outline-variant/20">
            <span className="material-symbols-outlined text-4xl text-outline mb-3">
              hotel_class
            </span>
            <h3 className="font-manrope text-lg font-bold text-on-surface mb-1">
              {t('hotels.results.emptyTitle')}
            </h3>
            <p className="text-sm text-on-surface-variant mb-4">
              {t('hotels.results.emptyDesc')}
            </p>
            <button
              type="button"
              onClick={onClearSearch}
              className="px-5 py-2.5 rounded-xl bg-primary text-on-primary text-sm font-semibold hover:bg-primary-container transition-colors"
            >
              {t('hotels.results.resetBtn')}
            </button>
          </div>
        ) : (
          <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
            {results.map((hotel) => {
              const nights = searchParams.nights || 1;
              const totalStayPrice = hotel.offer.totalPrice * nights * (searchParams.roomsCount || 1);

              return (
                <div
                  key={hotel.id}
                  className="bg-surface-container-lowest rounded-2xl overflow-hidden shadow-sm hover:shadow-xl transition-all duration-300 flex flex-col border border-outline-variant/15 group"
                >
                  <div className="relative h-52 overflow-hidden">
                    <div
                      className="w-full h-full bg-cover bg-center group-hover:scale-105 transition-transform duration-500"
                      style={{ backgroundImage: `url('${hotel.image}')` }}
                    />
                    {hotel.freeCancellation && (
                      <span className="absolute top-3 ltr:left-3 rtl:right-3 px-3 py-1 rounded-md bg-tertiary text-on-tertiary text-xs font-semibold">
                        {t('hotels.badges.freeCancellation')}
                      </span>
                    )}
                    <span className="absolute bottom-3 ltr:left-3 rtl:right-3 px-2.5 py-1 rounded-full bg-inverse-surface/80 backdrop-blur-md text-white text-[11px] font-semibold">
                      {hotel.offer.providerOfferReference}
                    </span>
                  </div>

                  <div className="p-5 flex-1 flex flex-col justify-between">
                    <div>
                      <div className="flex items-center justify-between gap-2 mb-1">
                        <span className="text-xs text-outline">
                          {isAr ? `${hotel.cityAr}، ${hotel.countryAr}` : `${hotel.city}, ${hotel.country}`}
                        </span>
                        <div className="flex items-center text-tertiary-container">
                          {[...Array(hotel.rating)].map((_, i) => (
                            <span
                              key={i}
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
                      <p className="text-xs text-on-surface-variant mt-1">
                        {isAr ? hotel.offer.roomDescriptionAr : hotel.offer.roomDescription}
                      </p>
                      <p className="text-[11px] text-tertiary font-medium mt-2">
                        {isAr ? hotel.offer.cancellationPolicyAr : hotel.offer.cancellationPolicy}
                      </p>
                    </div>

                    <div className="pt-4 mt-4 border-t border-outline-variant/20 flex items-end justify-between">
                      <div>
                        <span className="text-[11px] text-outline block">
                          {t('hotels.results.totalForNights', {
                            nights,
                            rooms: searchParams.roomsCount || 1,
                          })}
                        </span>
                        <div className="flex items-baseline gap-1">
                          <span className="font-manrope text-xl font-bold text-on-surface">
                            {hotel.offer.currency} {totalStayPrice.toLocaleString()}
                          </span>
                        </div>
                      </div>
                      <button
                        type="button"
                        onClick={() => onSelectHotel(hotel)}
                        className="px-4 py-2 rounded-xl bg-primary text-on-primary text-xs sm:text-sm font-semibold hover:bg-primary-container transition-all shadow-sm"
                      >
                        {t('hotels.handpicked.viewDetails')}
                      </button>
                    </div>
                  </div>
                </div>
              );
            })}
          </div>
        )}
      </div>
    </section>
  );
};

export default HotelSearchResults;
