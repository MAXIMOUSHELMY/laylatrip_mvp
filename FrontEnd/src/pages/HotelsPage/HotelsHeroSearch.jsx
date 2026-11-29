import React, { useState, useRef } from 'react';
import { Link } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { HERO_RESORT_BG, HOTEL_CITIES } from '../../constants/hotelsData';
import { useClickOutside } from '../../hooks/useClickOutside';

/**
 * HotelsHeroSearch — Hero banner with interactive Hotel Search Console.
 * Search state maps directly to backend HOTEL_OFFERS & CITIES query params:
 * city, checkIn, checkOut, roomsCount, guestsCount, freeCancellationOnly, minRating.
 */
export const HotelsHeroSearch = ({ searchParams, onSearch, isSearching }) => {
  const { t, i18n } = useTranslation();
  const isAr = (i18n.language || 'en').startsWith('ar');

  const [cityQuery, setCityQuery] = useState(searchParams.city || 'Dubai');
  const [showCityDropdown, setShowCityDropdown] = useState(false);
  const [checkIn, setCheckIn] = useState(searchParams.checkIn || '2026-11-28');
  const [checkOut, setCheckOut] = useState(searchParams.checkOut || '2026-12-02');
  const [roomsCount, setRoomsCount] = useState(searchParams.roomsCount || 1);
  const [adultsCount, setAdultsCount] = useState(searchParams.adultsCount || 2);
  const [childrenCount, setChildrenCount] = useState(searchParams.childrenCount || 0);
  const [showGuestsPopover, setShowGuestsPopover] = useState(false);

  const [propertyType, setPropertyType] = useState(searchParams.propertyType || 'all');
  const [minRating, setMinRating] = useState(searchParams.minRating || 5);
  const [showRatingMenu, setShowRatingMenu] = useState(false);
  const [freeCancellationOnly, setFreeCancellationOnly] = useState(
    searchParams.freeCancellationOnly ?? true
  );
  const [breakfastIncluded, setBreakfastIncluded] = useState(
    searchParams.breakfastIncluded ?? false
  );

  const cityRef = useRef(null);
  const guestsRef = useRef(null);
  const ratingRef = useRef(null);

  useClickOutside(cityRef, () => setShowCityDropdown(false));
  useClickOutside(guestsRef, () => setShowGuestsPopover(false));
  useClickOutside(ratingRef, () => setShowRatingMenu(false));

  const filteredCities = HOTEL_CITIES.filter((c) => {
    const q = cityQuery.trim().toLowerCase();
    if (!q) return true;
    return (
      c.name.toLowerCase().includes(q) ||
      c.nameAr.includes(q) ||
      c.country.toLowerCase().includes(q) ||
      c.countryCode.toLowerCase().includes(q)
    );
  });

  const selectedCityObj = HOTEL_CITIES.find(
    (c) => c.name.toLowerCase() === cityQuery.trim().toLowerCase()
  );

  const calcNights = () => {
    const start = new Date(checkIn);
    const end = new Date(checkOut);
    const diff = Math.round((end - start) / (1000 * 60 * 60 * 24));
    return diff > 0 ? diff : 1;
  };

  const nights = calcNights();
  const guestsCount = adultsCount + childrenCount;

  const handleSubmit = (e) => {
    if (e) e.preventDefault();
    onSearch({
      city: cityQuery.trim() || 'Dubai',
      checkIn,
      checkOut,
      nights,
      roomsCount,
      adultsCount,
      childrenCount,
      guestsCount,
      propertyType,
      minRating,
      freeCancellationOnly,
      breakfastIncluded,
    });
  };

  const ratingLabels = {
    5: t('hotels.search.rating5Star'),
    4: t('hotels.search.rating4Star'),
    0: t('hotels.search.ratingAll'),
  };

  return (
    <section
      className="relative w-full pt-36 pb-20 md:pb-28 bg-cover bg-center overflow-visible"
      style={{ backgroundImage: `url('${HERO_RESORT_BG}')` }}
    >
      {/* Gradient Scrim for Readability */}
      <div className="absolute inset-0 bg-gradient-to-b from-inverse-surface/85 via-inverse-surface/65 to-surface" />

      <div className="relative max-w-7xl mx-auto px-4 sm:px-6 lg:px-12 w-full flex flex-col items-center text-center">
        {/* Trust Pill */}
        <div className="inline-flex items-center gap-2 px-4 py-1.5 rounded-full bg-surface/20 backdrop-blur-md text-surface-bright mb-6 shadow-sm">
          <div className="flex items-center text-tertiary-fixed">
            {[...Array(5)].map((_, idx) => (
              <span
                key={idx}
                className="material-symbols-outlined text-[16px]"
                style={{ fontVariationSettings: "'FILL' 1" }}
              >
                star
              </span>
            ))}
          </div>
          <span className="text-xs font-semibold tracking-wide">
            {t('hotels.hero.trustPill')}
          </span>
        </div>

        {/* Hero Heading & Copy */}
        <h1 className="font-manrope text-3xl sm:text-5xl text-surface-bright font-bold max-w-3xl leading-tight mb-4 drop-shadow-sm">
          {t('hotels.hero.title')}
        </h1>
        <p className="text-base sm:text-lg text-inverse-on-surface/90 max-w-2xl mb-10">
          {t('hotels.hero.subtitle')}
        </p>

        {/* Prominent Floating Hotel Search Console */}
        <form
          onSubmit={handleSubmit}
          className="w-full bg-surface-container-lowest rounded-3xl shadow-[0_20px_40px_-8px_rgba(9,44,92,0.14)] p-5 sm:p-6 md:p-8 text-start relative z-20 border border-outline-variant/20"
        >
          {/* Top Segment Tabs & Stay Filters Row */}
          <div className="flex items-center justify-between flex-wrap gap-4 pb-6 mb-6 border-b border-outline-variant/20">
            {/* Primary Navigation Tabs */}
            <div className="flex items-center gap-2 bg-surface-container-low p-1.5 rounded-full">
              <button
                type="button"
                className="inline-flex items-center gap-2 px-5 py-2.5 rounded-full bg-primary text-on-primary text-sm shadow-sm font-semibold transition-all"
              >
                <span className="material-symbols-outlined text-[18px]">hotel</span>
                <span>{t('header.hotels')}</span>
              </button>
              <Link
                to="/flights"
                className="inline-flex items-center gap-2 px-4 py-2.5 rounded-full text-on-surface-variant hover:text-primary hover:bg-surface-container text-sm font-semibold transition-colors"
              >
                <span className="material-symbols-outlined text-[18px]">flight</span>
                <span>{t('header.flights')}</span>
              </Link>
              <a
                href="#transfers"
                onClick={(e) => e.preventDefault()}
                className="inline-flex items-center gap-2 px-4 py-2.5 rounded-full text-on-surface-variant hover:text-primary hover:bg-surface-container text-sm font-semibold transition-colors"
              >
                <span className="material-symbols-outlined text-[18px]">directions_car</span>
                <span>{t('header.transfers')}</span>
              </a>
            </div>

            {/* Radio Stay Selectors & Rating Dropdown */}
            <div className="flex items-center flex-wrap gap-4 text-on-surface-variant text-xs sm:text-sm">
              <div className="flex items-center gap-4">
                {[
                  { id: 'all', label: t('hotels.search.allStays') },
                  { id: 'resorts', label: t('hotels.search.resortsVillas') },
                  { id: 'apartments', label: t('hotels.search.apartments') },
                ].map((opt) => (
                  <label
                    key={opt.id}
                    className={`flex items-center gap-2 cursor-pointer transition-colors ${
                      propertyType === opt.id
                        ? 'font-semibold text-primary'
                        : 'text-on-surface hover:text-primary'
                    }`}
                  >
                    <input
                      type="radio"
                      name="stay-type"
                      value={opt.id}
                      checked={propertyType === opt.id}
                      onChange={() => setPropertyType(opt.id)}
                      className="w-4 h-4 text-primary focus:ring-primary"
                    />
                    <span>{opt.label}</span>
                  </label>
                ))}
              </div>

              <div className="h-4 w-px bg-outline-variant/30 hidden sm:block" />

              {/* Rating Filter Dropdown */}
              <div className="relative" ref={ratingRef}>
                <button
                  type="button"
                  onClick={() => setShowRatingMenu((prev) => !prev)}
                  className="flex items-center gap-2 cursor-pointer bg-surface-container-low hover:bg-surface-container px-3.5 py-1.5 rounded-xl border border-outline-variant/30 transition-colors"
                >
                  <span className="material-symbols-outlined text-[16px] text-primary">
                    hotel_class
                  </span>
                  <span className="font-medium text-on-surface">
                    {ratingLabels[minRating]}
                  </span>
                  <span className="material-symbols-outlined text-[16px] text-on-surface-variant">
                    expand_more
                  </span>
                </button>
                {showRatingMenu && (
                  <div className="absolute ltr:right-0 rtl:left-0 mt-2 w-48 bg-surface-container-lowest rounded-xl shadow-xl border border-outline-variant/30 py-1.5 z-50">
                    {[5, 4, 0].map((val) => (
                      <button
                        key={val}
                        type="button"
                        onClick={() => {
                          setMinRating(val);
                          setShowRatingMenu(false);
                        }}
                        className={`w-full text-start px-4 py-2 text-xs sm:text-sm hover:bg-surface-container-low transition-colors ${
                          minRating === val ? 'text-primary font-semibold bg-primary/5' : 'text-on-surface'
                        }`}
                      >
                        {ratingLabels[val]}
                      </button>
                    ))}
                  </div>
                )}
              </div>
            </div>
          </div>

          {/* 3-Segment Input Hub Grid */}
          <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-12 gap-3.5 mb-6">
            {/* Destination & City Hub */}
            <div
              ref={cityRef}
              className="lg:col-span-5 bg-surface-container-low/70 hover:bg-surface-container-low rounded-2xl p-4 transition-all border border-outline-variant/20 relative group"
            >
              <div className="flex items-start gap-3.5">
                <div className="w-11 h-11 rounded-xl bg-surface-container-lowest flex items-center justify-center text-primary shadow-sm shrink-0 mt-0.5">
                  <span className="material-symbols-outlined text-[24px]">location_on</span>
                </div>
                <div className="flex-1 min-w-0">
                  <label
                    className="block text-[11px] uppercase tracking-wider text-outline mb-1 font-semibold"
                    htmlFor="hotel-destination-input"
                  >
                    {t('hotels.search.destinationLabel')}
                  </label>
                  <input
                    id="hotel-destination-input"
                    type="text"
                    value={cityQuery}
                    onFocus={() => setShowCityDropdown(true)}
                    onChange={(e) => {
                      setCityQuery(e.target.value);
                      setShowCityDropdown(true);
                    }}
                    placeholder={t('hotels.search.destinationPlaceholder')}
                    className="w-full bg-transparent text-base sm:text-lg font-manrope text-on-surface font-bold focus:outline-none truncate placeholder:text-outline-variant"
                  />
                  <div className="text-on-surface-variant text-xs truncate mt-1 flex items-center gap-1.5">
                    <span className="material-symbols-outlined text-[14px] text-tertiary">
                      trending_up
                    </span>
                    <span className="truncate">
                      {selectedCityObj?.areas || t('hotels.search.popularAreasHint')}
                    </span>
                  </div>
                </div>
              </div>

              {/* City Autocomplete Dropdown */}
              {showCityDropdown && filteredCities.length > 0 && (
                <div className="absolute left-0 right-0 top-full mt-2 bg-surface-container-lowest rounded-2xl shadow-2xl border border-outline-variant/30 py-2 max-h-64 overflow-y-auto z-50">
                  {filteredCities.map((c) => (
                    <button
                      key={c.id}
                      type="button"
                      onClick={() => {
                        setCityQuery(c.name);
                        setShowCityDropdown(false);
                      }}
                      className="w-full text-start px-4 py-2.5 hover:bg-surface-container-low flex items-center justify-between gap-3 transition-colors"
                    >
                      <div className="flex items-center gap-3 min-w-0">
                        <span className="material-symbols-outlined text-primary text-[18px]">
                          location_city
                        </span>
                        <div className="min-w-0">
                          <div className="text-sm font-bold text-on-surface truncate">
                            {isAr ? c.nameAr : c.name}
                          </div>
                          <div className="text-xs text-on-surface-variant truncate">
                            {isAr ? c.countryAr : c.country}
                          </div>
                        </div>
                      </div>
                      <span className="text-[11px] font-semibold text-primary bg-primary/10 px-2 py-0.5 rounded-full shrink-0">
                        {c.countryCode}
                      </span>
                    </button>
                  ))}
                </div>
              )}
            </div>

            {/* Check-In & Check-Out Date Hub */}
            <div className="lg:col-span-4 bg-surface-container-low/70 hover:bg-surface-container-low rounded-2xl p-4 transition-all border border-outline-variant/20 relative">
              <div className="flex items-start gap-3.5">
                <div className="w-11 h-11 rounded-xl bg-surface-container-lowest flex items-center justify-center text-primary shadow-sm shrink-0 mt-0.5">
                  <span className="material-symbols-outlined text-[22px]">date_range</span>
                </div>
                <div className="flex-1 min-w-0">
                  <span className="block text-[11px] uppercase tracking-wider text-outline mb-1 font-semibold">
                    {t('hotels.search.datesLabel')}
                  </span>
                  <div className="grid grid-cols-2 gap-2">
                    <input
                      type="date"
                      value={checkIn}
                      onChange={(e) => setCheckIn(e.target.value)}
                      className="bg-transparent text-xs sm:text-sm font-bold text-on-surface focus:outline-none cursor-pointer"
                      aria-label={t('hotels.search.checkIn')}
                    />
                    <input
                      type="date"
                      value={checkOut}
                      min={checkIn}
                      onChange={(e) => setCheckOut(e.target.value)}
                      className="bg-transparent text-xs sm:text-sm font-bold text-on-surface focus:outline-none cursor-pointer"
                      aria-label={t('hotels.search.checkOut')}
                    />
                  </div>
                  <span className="block text-xs text-on-surface-variant mt-1">
                    {t('hotels.search.nightsCount', { count: nights })}
                  </span>
                </div>
              </div>
            </div>

            {/* Guests & Rooms Hub */}
            <div
              ref={guestsRef}
              className="lg:col-span-3 bg-surface-container-low/70 hover:bg-surface-container-low rounded-2xl p-4 transition-all border border-outline-variant/20 cursor-pointer relative"
            >
              <button
                type="button"
                onClick={() => setShowGuestsPopover((prev) => !prev)}
                className="w-full text-start flex items-start gap-3.5"
              >
                <div className="w-11 h-11 rounded-xl bg-surface-container-lowest flex items-center justify-center text-primary shadow-sm shrink-0 mt-0.5">
                  <span className="material-symbols-outlined text-[22px]">group</span>
                </div>
                <div className="flex-1 min-w-0">
                  <span className="block text-[11px] uppercase tracking-wider text-outline mb-1 font-semibold">
                    {t('hotels.search.roomsGuestsLabel')}
                  </span>
                  <div className="text-sm sm:text-base font-manrope text-on-surface font-bold truncate">
                    {t('hotels.search.roomsAdultsSummary', {
                      rooms: roomsCount,
                      adults: adultsCount,
                    })}
                  </div>
                  <span className="block text-xs text-on-surface-variant mt-1">
                    {t('hotels.search.childrenSummary', { children: childrenCount })}
                  </span>
                </div>
              </button>

              {/* Rooms & Guests Popover */}
              {showGuestsPopover && (
                <div className="absolute ltr:right-0 rtl:left-0 top-full mt-2 w-72 bg-surface-container-lowest rounded-2xl shadow-2xl border border-outline-variant/30 p-4 space-y-3.5 z-50">
                  {[
                    {
                      label: t('hotels.search.rooms'),
                      value: roomsCount,
                      min: 1,
                      max: 8,
                      setter: setRoomsCount,
                    },
                    {
                      label: t('hotels.search.adults'),
                      value: adultsCount,
                      min: 1,
                      max: 16,
                      setter: setAdultsCount,
                    },
                    {
                      label: t('hotels.search.children'),
                      value: childrenCount,
                      min: 0,
                      max: 10,
                      setter: setChildrenCount,
                    },
                  ].map((item) => (
                    <div key={item.label} className="flex items-center justify-between">
                      <span className="text-sm font-semibold text-on-surface">{item.label}</span>
                      <div className="flex items-center gap-2.5">
                        <button
                          type="button"
                          onClick={() => item.setter(Math.max(item.min, item.value - 1))}
                          className="w-8 h-8 rounded-full bg-surface-container-low hover:bg-surface-container text-on-surface font-bold flex items-center justify-center"
                        >
                          -
                        </button>
                        <span className="w-5 text-center text-sm font-bold text-on-surface">
                          {item.value}
                        </span>
                        <button
                          type="button"
                          onClick={() => item.setter(Math.min(item.max, item.value + 1))}
                          className="w-8 h-8 rounded-full bg-surface-container-low hover:bg-surface-container text-on-surface font-bold flex items-center justify-center"
                        >
                          +
                        </button>
                      </div>
                    </div>
                  ))}
                  <button
                    type="button"
                    onClick={() => setShowGuestsPopover(false)}
                    className="w-full py-2 rounded-xl bg-primary text-on-primary text-xs font-bold hover:bg-primary-container transition-colors"
                  >
                    {t('hotels.search.done')}
                  </button>
                </div>
              )}
            </div>
          </div>

          {/* Bottom Bar: Perks, Filters & Large Search CTA */}
          <div className="flex items-center justify-between flex-wrap gap-4 pt-1 pb-4 border-b border-outline-variant/20">
            <div className="flex items-center flex-wrap gap-3 text-xs sm:text-sm text-on-surface">
              <label className="flex items-center gap-2 cursor-pointer font-medium hover:text-primary transition-colors">
                <input
                  type="checkbox"
                  checked={freeCancellationOnly}
                  onChange={(e) => setFreeCancellationOnly(e.target.checked)}
                  className="w-4 h-4 rounded text-primary focus:ring-primary border-outline-variant"
                />
                <span>{t('hotels.search.freeCancellationOnly')}</span>
              </label>

              <button
                type="button"
                onClick={() => setBreakfastIncluded((prev) => !prev)}
                className={`inline-flex items-center gap-1.5 px-3 py-1.5 rounded-full font-medium border transition-colors ${
                  breakfastIncluded
                    ? 'bg-primary text-on-primary border-primary'
                    : 'bg-surface-container-low text-on-surface border-outline-variant/30 hover:bg-surface-container'
                }`}
              >
                <span
                  className={`material-symbols-outlined text-[16px] ${
                    breakfastIncluded ? 'text-on-primary' : 'text-primary'
                  }`}
                >
                  restaurant
                </span>
                <span>{t('hotels.search.breakfastIncluded')}</span>
              </button>

              <div className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-full bg-tertiary-fixed/40 text-on-surface font-semibold">
                <span className="material-symbols-outlined text-[16px] text-tertiary">bolt</span>
                <span>{t('hotels.search.installmentsBadge')}</span>
              </div>
            </div>

            <button
              type="submit"
              disabled={isSearching}
              className="px-7 py-3.5 rounded-xl bg-primary text-on-primary text-sm sm:text-base font-manrope font-semibold hover:bg-primary-container transition-all flex items-center justify-center gap-2.5 shadow-[0_8px_20px_rgba(22,119,232,0.3)] active:scale-95 cursor-pointer ltr:ml-auto rtl:mr-auto disabled:opacity-70"
            >
              <span className="material-symbols-outlined text-[20px]">search</span>
              <span>
                {isSearching ? t('hotels.search.searching') : t('hotels.search.searchBtn')}
              </span>
              <span className="material-symbols-outlined text-[18px] rtl-flip">
                arrow_forward
              </span>
            </button>
          </div>

          {/* Layla AI Assistant Banner */}
          <div className="pt-4 flex items-center justify-between flex-wrap gap-3">
            <div className="flex items-center gap-2 text-on-surface-variant text-xs sm:text-sm">
              <span className="material-symbols-outlined text-[18px] text-primary">smart_toy</span>
              <span>{t('hotels.search.aiPrompt')}</span>
            </div>
            <button
              type="button"
              onClick={handleSubmit}
              className="inline-flex items-center gap-1.5 px-3.5 py-1.5 rounded-full bg-primary/10 hover:bg-primary/20 text-primary text-xs font-semibold transition-colors cursor-pointer"
            >
              <span>{t('hotels.search.aiCta')}</span>
              <span>✨</span>
            </button>
          </div>
        </form>
      </div>
    </section>
  );
};

export default HotelsHeroSearch;
