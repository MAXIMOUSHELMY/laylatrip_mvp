import React, { useState, useCallback, useRef } from 'react';
import { useNavigate } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { BOOKING_TABS, TRIP_TYPES, CABIN_CLASSES } from '../../constants';
import { HOTEL_CITIES } from '../../constants/hotelsData';
import { AIRPORTS_CATALOG } from '../../constants/flightsData';
import { useClickOutside } from '../../hooks/useClickOutside';

const futureIsoDate = (days) => {
  const d = new Date();
  d.setDate(d.getDate() + days);
  return d.toISOString().split('T')[0];
};

const formatShortDate = (iso) => {
  if (!iso) return '';
  const d = new Date(`${iso}T00:00:00`);
  return d.toLocaleDateString('en-GB', { day: '2-digit', month: 'short' });
};

const formatDayName = (iso) => {
  if (!iso) return '';
  const d = new Date(`${iso}T00:00:00`);
  return d.toLocaleDateString('en-GB', { weekday: 'short' });
};

/**
 * BookingEngine — Floating interactive search widget for flights, hotels, and transfers.
 * Dynamically switches form fields when toggling between Flights, Hotels, and Transfers.
 */
export const BookingEngine = ({ onSearch }) => {
  const { t, i18n } = useTranslation();
  const navigate = useNavigate();
  const lang = (i18n.language || 'en').split('-')[0].toLowerCase();
  const isAr = lang === 'ar';
  const isHi = lang === 'hi';

  const [activeTab, setActiveTab] = useState('flights');

  // Flights state
  const [tripType, setTripType] = useState('round');
  const [cabinClass, setCabinClass] = useState('Economy');
  const [fromAirport, setFromAirport] = useState(AIRPORTS_CATALOG[0]);
  const [toAirport, setToAirport] = useState(AIRPORTS_CATALOG[4]);
  const [showFromDropdown, setShowFromDropdown] = useState(false);
  const [showToDropdown, setShowToDropdown] = useState(false);
  const [fromQuery, setFromQuery] = useState('');
  const [toQuery, setToQuery] = useState('');
  const [departureDate, setDepartureDate] = useState(() => futureIsoDate(14));
  const [returnDate, setReturnDate] = useState(() => futureIsoDate(18));
  const [showFlightDates, setShowFlightDates] = useState(false);
  const [guests, setGuests] = useState({ adults: 1, children: 0, infants: 0 });
  const [showFlightGuests, setShowFlightGuests] = useState(false);
  const [directOnly, setDirectOnly] = useState(false);

  // Multi-city legs state (2 to 5 legs)
  const [multiLegs, setMultiLegs] = useState(() => [
    { id: 1, from: AIRPORTS_CATALOG[0], to: AIRPORTS_CATALOG[4], date: futureIsoDate(14) },
    { id: 2, from: AIRPORTS_CATALOG[4], to: AIRPORTS_CATALOG[1], date: futureIsoDate(18) },
  ]);
  const [activeMultiDropdown, setActiveMultiDropdown] = useState(null);
  const [multiAirportQuery, setMultiAirportQuery] = useState('');

  // Hotels state
  const [hotelCity, setHotelCity] = useState('Dubai');
  const [showHotelCities, setShowHotelCities] = useState(false);
  const [hotelCheckIn, setHotelCheckIn] = useState('2026-11-28');
  const [hotelCheckOut, setHotelCheckOut] = useState('2026-12-02');
  const [hotelStayType, setHotelStayType] = useState('all');
  const [hotelRating, setHotelRating] = useState('5');
  const [hotelRooms, setHotelRooms] = useState(1);
  const [hotelAdults, setHotelAdults] = useState(1);
  const [hotelChildren, setHotelChildren] = useState(0);
  const [showHotelGuests, setShowHotelGuests] = useState(false);
  const [freeCancellationOnly, setFreeCancellationOnly] = useState(true);

  // Transfers state
  const [transferType, setTransferType] = useState('oneway');
  const [transferPickup, setTransferPickup] = useState('Dubai International (DXB)');
  const [transferDropoff, setTransferDropoff] = useState('Downtown Dubai / Hotel');
  const [transferDate, setTransferDate] = useState('2026-11-28');
  const [transferPassengers, setTransferPassengers] = useState(1);

  const hotelCityRef = useRef(null);
  const hotelGuestsRef = useRef(null);
  const fromAirportRef = useRef(null);
  const toAirportRef = useRef(null);
  const flightDatesRef = useRef(null);
  const flightGuestsRef = useRef(null);
  const multiCityRef = useRef(null);
  useClickOutside(hotelCityRef, () => setShowHotelCities(false));
  useClickOutside(hotelGuestsRef, () => setShowHotelGuests(false));
  useClickOutside(fromAirportRef, () => setShowFromDropdown(false));
  useClickOutside(toAirportRef, () => setShowToDropdown(false));
  useClickOutside(flightDatesRef, () => setShowFlightDates(false));
  useClickOutside(flightGuestsRef, () => setShowFlightGuests(false));
  useClickOutside(multiCityRef, () => setActiveMultiDropdown(null));

  const filterAirports = (q) => {
    const query = q.trim().toLowerCase();
    if (!query) return AIRPORTS_CATALOG;
    return AIRPORTS_CATALOG.filter(
      (a) =>
        a.code.toLowerCase().includes(query) ||
        a.city.toLowerCase().includes(query) ||
        a.cityAr.includes(q.trim()) ||
        a.name.toLowerCase().includes(query) ||
        a.nameAr.includes(q.trim()) ||
        a.country.toLowerCase().includes(query)
    );
  };

  const flightNights = Math.max(
    1,
    Math.round((new Date(returnDate) - new Date(departureDate)) / (1000 * 60 * 60 * 24)) || 1
  );

  const swapAirports = useCallback(() => {
    setFromAirport(toAirport);
    setToAirport(fromAirport);
  }, [fromAirport, toAirport]);

  const updateMultiLeg = useCallback((idx, patch) => {
    setMultiLegs((prev) =>
      prev.map((leg, i) => (i === idx ? { ...leg, ...patch } : leg))
    );
  }, []);

  const swapMultiLeg = useCallback((idx) => {
    setMultiLegs((prev) =>
      prev.map((leg, i) =>
        i === idx ? { ...leg, from: leg.to, to: leg.from } : leg
      )
    );
  }, []);

  const addMultiLeg = useCallback(() => {
    setMultiLegs((prev) => {
      if (prev.length >= 5) return prev;
      const last = prev[prev.length - 1];
      const nextFrom = last?.to || AIRPORTS_CATALOG[0];
      const nextTo =
        AIRPORTS_CATALOG.find((a) => a.code !== nextFrom.code) || AIRPORTS_CATALOG[1];
      const baseDate = new Date(`${last?.date || futureIsoDate(14)}T00:00:00`);
      baseDate.setDate(baseDate.getDate() + 3);
      return [
        ...prev,
        {
          id: Date.now(),
          from: nextFrom,
          to: nextTo,
          date: baseDate.toISOString().split('T')[0],
        },
      ];
    });
  }, []);

  const removeMultiLeg = useCallback((idx) => {
    setMultiLegs((prev) => (prev.length <= 2 ? prev : prev.filter((_, i) => i !== idx)));
  }, []);

  const calcHotelNights = () => {
    const diff = Math.round(
      (new Date(hotelCheckOut) - new Date(hotelCheckIn)) / (1000 * 60 * 60 * 24)
    );
    return diff > 0 ? diff : 1;
  };

  const filteredHotelCities = HOTEL_CITIES.filter((c) => {
    const q = hotelCity.trim().toLowerCase();
    if (!q) return true;
    return (
      c.name.toLowerCase().includes(q) ||
      c.nameAr.includes(q) ||
      c.country.toLowerCase().includes(q)
    );
  });

  const handleSearchClick = () => {
    if (activeTab === 'hotels') {
      const hotelParams = {
        activeTab: 'hotels',
        city: hotelCity,
        checkIn: hotelCheckIn,
        checkOut: hotelCheckOut,
        nights: calcHotelNights(),
        roomsCount: hotelRooms,
        guestsCount: hotelAdults + hotelChildren,
        propertyType: hotelStayType,
        minRating: Number(hotelRating),
        freeCancellationOnly,
      };
      if (onSearch) onSearch(hotelParams);
      navigate('/hotels', { state: hotelParams });
      return;
    }

    if (activeTab === 'transfers') {
      const transferParams = {
        activeTab: 'transfers',
        transferType,
        pickup: transferPickup,
        dropoff: transferDropoff,
        date: transferDate,
        passengers: transferPassengers,
      };
      if (onSearch) onSearch(transferParams);
      navigate('/transfers', { state: transferParams });
      return;
    }

    const searchParams =
      tripType === 'multi'
        ? {
            activeTab,
            tripType,
            cabinClass,
            fromAirport: multiLegs[0]?.from || fromAirport,
            toAirport: multiLegs[multiLegs.length - 1]?.to || toAirport,
            departureDate: multiLegs[0]?.date || departureDate,
            returnDate: null,
            legs: multiLegs.map((l) => ({
              fromAirport: l.from,
              toAirport: l.to,
              departureDate: l.date,
            })),
            guests,
            directOnly,
          }
        : {
            activeTab,
            tripType,
            cabinClass,
            fromAirport,
            toAirport,
            departureDate,
            returnDate: tripType === 'oneway' ? null : returnDate,
            guests,
            directOnly,
          };
    if (onSearch) {
      onSearch(searchParams);
    }
    navigate('/flights/results', { state: searchParams });
  };

  const getTripTypeLabel = (id, fallback) => {
    switch (id) {
      case 'round':
        return t('booking.roundTrip');
      case 'oneway':
        return t('booking.oneWay');
      case 'multi':
        return t('booking.multiCity');
      default:
        return fallback;
    }
  };

  const getCabinClassLabel = (cls) => {
    switch (cls) {
      case 'Economy':
        return t('booking.economy');
      case 'Premium Economy':
        return t('booking.premiumEconomy');
      case 'Business':
        return t('booking.business');
      case 'First Class':
        return t('booking.first');
      default:
        return cls;
    }
  };

  return (
    <section className="relative z-20 max-w-5xl mx-auto px-4 lg:px-6 -mt-24 md:-mt-28 mb-16">
      <div className="bg-white rounded-2xl shadow-2xl shadow-black/10 border border-outline-variant/50 overflow-visible">
        {/* Tabs */}
        <div className="flex border-b border-outline-variant rounded-t-2xl overflow-hidden">
          {BOOKING_TABS.map((tab) => (
            <button
              key={tab.id}
              type="button"
              onClick={() => setActiveTab(tab.id)}
              className={`flex-1 flex items-center justify-center gap-2 py-4 text-sm font-semibold transition-colors ${
                activeTab === tab.id
                  ? 'text-primary border-b-2 border-primary bg-primary/5'
                  : 'text-on-surface-variant hover:text-on-surface hover:bg-surface-container-low'
              }`}
            >
              <span className="material-symbols-outlined text-xl">{tab.icon}</span>
              {t(`booking.${tab.id}`, tab.label)}
            </button>
          ))}
        </div>

        {/* FLIGHTS TAB CONTENT */}
        {activeTab === 'flights' && (
          <div className="p-5 md:p-6">
            {/* Trip Type + Cabin Class Row */}
            <div className="flex flex-wrap items-center justify-between gap-4 mb-5">
              <div className="flex items-center gap-4">
                {TRIP_TYPES.map((type) => (
                  <label
                    key={type.id}
                    className="flex items-center gap-1.5 cursor-pointer text-sm"
                  >
                    <input
                      type="radio"
                      name="tripType"
                      value={type.id}
                      checked={tripType === type.id}
                      onChange={(e) => setTripType(e.target.value)}
                      className="w-4 h-4 text-primary focus:ring-primary"
                    />
                    <span
                      className={
                        tripType === type.id
                          ? 'font-semibold text-on-surface'
                          : 'text-on-surface-variant'
                      }
                    >
                      {getTripTypeLabel(type.id, type.label)}
                    </span>
                  </label>
                ))}
              </div>

              <select
                value={cabinClass}
                onChange={(e) => setCabinClass(e.target.value)}
                className="text-sm border border-outline-variant rounded-lg px-3 py-2 text-on-surface focus:outline-none focus:ring-2 focus:ring-primary/30 focus:border-primary bg-white"
              >
                {CABIN_CLASSES.map((cls) => (
                  <option key={cls} value={cls}>
                    {getCabinClassLabel(cls)}
                  </option>
                ))}
              </select>
            </div>

            {/* Multi-City Legs Builder */}
            {tripType === 'multi' ? (
              <div className="space-y-3 mb-4" ref={multiCityRef}>
                {multiLegs.map((leg, idx) => {
                  const isFromOpen =
                    activeMultiDropdown?.idx === idx && activeMultiDropdown?.field === 'from';
                  const isToOpen =
                    activeMultiDropdown?.idx === idx && activeMultiDropdown?.field === 'to';
                  return (
                    <div
                      key={leg.id}
                      className="grid grid-cols-1 md:grid-cols-12 gap-2.5 items-center p-3 rounded-xl bg-surface-container-low/60 border border-outline-variant/60"
                    >
                      {/* Leg Badge */}
                      <div className="md:col-span-1 flex items-center justify-between md:justify-center">
                        <span className="inline-flex items-center justify-center px-2.5 py-1 rounded-lg bg-primary/10 text-primary text-xs font-bold">
                          {isHi ? `उड़ान ${idx + 1}` : isAr ? `رحلة ${idx + 1}` : `Flight ${idx + 1}`}
                        </span>
                        {multiLegs.length > 2 && (
                          <button
                            type="button"
                            onClick={() => removeMultiLeg(idx)}
                            className="md:hidden text-xs text-red-500 font-semibold px-2 py-1"
                          >
                            ✕
                          </button>
                        )}
                      </div>

                      {/* From */}
                      <div className="md:col-span-3 relative">
                        <div
                          onClick={() => {
                            setActiveMultiDropdown(isFromOpen ? null : { idx, field: 'from' });
                            setMultiAirportQuery('');
                          }}
                          className="bg-white border border-outline-variant rounded-xl px-3.5 py-2.5 hover:border-primary/50 transition-colors cursor-pointer"
                        >
                          <label className="text-[10px] uppercase tracking-wider text-on-surface-variant font-medium cursor-pointer block">
                            {t('booking.fromLabel')}
                          </label>
                          <p className="font-semibold text-on-surface text-sm truncate">
                            {isAr ? leg.from.cityAr : leg.from.city} ({leg.from.code})
                          </p>
                        </div>

                        {isFromOpen && (
                          <div className="absolute left-0 right-0 sm:w-80 top-full mt-1.5 bg-white rounded-2xl shadow-2xl border border-outline-variant/40 z-50 overflow-hidden">
                            <div className="p-2.5 border-b border-outline-variant/20">
                              <input
                                type="text"
                                autoFocus
                                value={multiAirportQuery}
                                onChange={(e) => setMultiAirportQuery(e.target.value)}
                                placeholder={
                                  isHi
                                    ? 'शहर, एयरपोर्ट या कोड खोजें...'
                                    : isAr
                                    ? 'ابحث بالمدينة، المطار أو الكود...'
                                    : 'Search city, airport or IATA code...'
                                }
                                className="w-full px-3 py-2 text-xs rounded-xl bg-surface-container-low border border-outline-variant/30 focus:outline-none focus:border-primary"
                              />
                            </div>
                            <div className="max-h-56 overflow-y-auto divide-y divide-outline-variant/10">
                              {filterAirports(multiAirportQuery).map((ap) => (
                                <button
                                  key={ap.code}
                                  type="button"
                                  onClick={() => {
                                    updateMultiLeg(idx, { from: ap });
                                    setActiveMultiDropdown(null);
                                  }}
                                  className="w-full text-start px-3.5 py-2 hover:bg-primary/5 flex items-center justify-between gap-2 transition-colors"
                                >
                                  <div className="min-w-0">
                                    <p className="text-sm font-bold text-on-surface truncate">
                                      {isAr ? ap.cityAr : ap.city}, {isAr ? ap.countryAr : ap.country}
                                    </p>
                                    <p className="text-[11px] text-on-surface-variant truncate">
                                      {isAr ? ap.nameAr : ap.name}
                                    </p>
                                  </div>
                                  <span className="shrink-0 px-2 py-0.5 rounded-md bg-primary/10 text-primary font-mono text-xs font-bold">
                                    {ap.code}
                                  </span>
                                </button>
                              ))}
                            </div>
                          </div>
                        )}
                      </div>

                      {/* Swap */}
                      <div className="md:col-span-1 flex justify-center">
                        <button
                          type="button"
                          onClick={() => swapMultiLeg(idx)}
                          className="w-8 h-8 rounded-full border border-outline-variant bg-white hover:bg-primary hover:border-primary hover:text-white text-on-surface-variant flex items-center justify-center transition-all"
                          aria-label={t('booking.swapAirports')}
                        >
                          <span className="material-symbols-outlined text-base rtl-flip">swap_horiz</span>
                        </button>
                      </div>

                      {/* To */}
                      <div className="md:col-span-3 relative">
                        <div
                          onClick={() => {
                            setActiveMultiDropdown(isToOpen ? null : { idx, field: 'to' });
                            setMultiAirportQuery('');
                          }}
                          className="bg-white border border-outline-variant rounded-xl px-3.5 py-2.5 hover:border-primary/50 transition-colors cursor-pointer"
                        >
                          <label className="text-[10px] uppercase tracking-wider text-on-surface-variant font-medium cursor-pointer block">
                            {t('booking.toLabel')}
                          </label>
                          <p className="font-semibold text-on-surface text-sm truncate">
                            {isAr ? leg.to.cityAr : leg.to.city} ({leg.to.code})
                          </p>
                        </div>

                        {isToOpen && (
                          <div className="absolute left-0 right-0 sm:w-80 top-full mt-1.5 bg-white rounded-2xl shadow-2xl border border-outline-variant/40 z-50 overflow-hidden">
                            <div className="p-2.5 border-b border-outline-variant/20">
                              <input
                                type="text"
                                autoFocus
                                value={multiAirportQuery}
                                onChange={(e) => setMultiAirportQuery(e.target.value)}
                                placeholder={
                                  isHi
                                    ? 'शहर, एयरपोर्ट या कोड खोजें...'
                                    : isAr
                                    ? 'ابحث بالمدينة، المطار أو الكود...'
                                    : 'Search city, airport or IATA code...'
                                }
                                className="w-full px-3 py-2 text-xs rounded-xl bg-surface-container-low border border-outline-variant/30 focus:outline-none focus:border-primary"
                              />
                            </div>
                            <div className="max-h-56 overflow-y-auto divide-y divide-outline-variant/10">
                              {filterAirports(multiAirportQuery).map((ap) => (
                                <button
                                  key={ap.code}
                                  type="button"
                                  onClick={() => {
                                    updateMultiLeg(idx, { to: ap });
                                    setActiveMultiDropdown(null);
                                  }}
                                  className="w-full text-start px-3.5 py-2 hover:bg-primary/5 flex items-center justify-between gap-2 transition-colors"
                                >
                                  <div className="min-w-0">
                                    <p className="text-sm font-bold text-on-surface truncate">
                                      {isAr ? ap.cityAr : ap.city}, {isAr ? ap.countryAr : ap.country}
                                    </p>
                                    <p className="text-[11px] text-on-surface-variant truncate">
                                      {isAr ? ap.nameAr : ap.name}
                                    </p>
                                  </div>
                                  <span className="shrink-0 px-2 py-0.5 rounded-md bg-primary/10 text-primary font-mono text-xs font-bold">
                                    {ap.code}
                                  </span>
                                </button>
                              ))}
                            </div>
                          </div>
                        )}
                      </div>

                      {/* Date */}
                      <div className="md:col-span-3">
                        <div className="bg-white border border-outline-variant rounded-xl px-3.5 py-2">
                          <label className="text-[10px] uppercase tracking-wider text-on-surface-variant font-medium block">
                            {isHi ? 'प्रस्थान' : isAr ? 'المغادرة' : 'Departure'}
                          </label>
                          <input
                            type="date"
                            value={leg.date}
                            min={idx > 0 ? multiLegs[idx - 1].date : undefined}
                            onChange={(e) => updateMultiLeg(idx, { date: e.target.value })}
                            className="w-full text-xs font-semibold text-on-surface bg-transparent focus:outline-none"
                          />
                        </div>
                      </div>

                      {/* Remove Leg */}
                      <div className="hidden md:flex md:col-span-1 justify-center">
                        {multiLegs.length > 2 && (
                          <button
                            type="button"
                            onClick={() => removeMultiLeg(idx)}
                            title={isAr ? 'حذف الرحلة' : 'Remove flight'}
                            className="w-8 h-8 rounded-full text-on-surface-variant hover:text-red-600 hover:bg-red-50 flex items-center justify-center transition-colors"
                          >
                            <span className="material-symbols-outlined text-lg">delete_outline</span>
                          </button>
                        )}
                      </div>
                    </div>
                  );
                })}

                <div className="flex flex-wrap items-center justify-between gap-3 pt-1">
                  {multiLegs.length < 5 ? (
                    <button
                      type="button"
                      onClick={addMultiLeg}
                      className="inline-flex items-center gap-1.5 text-sm font-bold text-primary hover:text-primary-container px-3 py-2 rounded-xl border border-dashed border-primary/40 hover:bg-primary/5 transition-colors"
                    >
                      <span className="material-symbols-outlined text-lg">add_circle_outline</span>
                      {isHi ? 'एक और उड़ान जोड़ें' : isAr ? 'إضافة رحلة أخرى' : 'Add another flight'}
                    </button>
                  ) : (
                    <span className="text-xs text-on-surface-variant">
                      {isHi ? 'अधिकतम 5 उड़ानें' : isAr ? 'الحد الأقصى 5 رحلات' : 'Maximum 5 flights'}
                    </span>
                  )}

                  {/* Shared Guests Picker for Multi-City */}
                  <div className="relative" ref={flightGuestsRef}>
                    <div
                      onClick={() => setShowFlightGuests((v) => !v)}
                      className="border border-outline-variant rounded-xl px-4 py-2.5 hover:border-primary/50 transition-colors cursor-pointer bg-white min-w-[200px]"
                    >
                      <label className="text-[10px] uppercase tracking-wider text-on-surface-variant font-medium cursor-pointer block">
                        {t('booking.guestsLabel')}
                      </label>
                      <div className="flex items-center gap-2 mt-0.5">
                        <span className="material-symbols-outlined text-primary text-lg">group</span>
                        <p className="font-semibold text-on-surface text-sm">
                          {guests.adults}{' '}
                          {guests.adults === 1
                            ? isHi ? 'वयस्क' : isAr ? 'بالغ' : 'Adult'
                            : t('booking.adults')}
                          {guests.children > 0
                            ? `, ${guests.children} ${
                                guests.children === 1 ? t('booking.child') : t('booking.children')
                              }`
                            : ''}
                          {guests.infants > 0
                            ? `, ${guests.infants} ${
                                isHi ? 'शिशु' : isAr ? (guests.infants === 1 ? 'رضيع' : 'رضّع') : guests.infants === 1 ? 'Infant' : 'Infants'
                              }`
                            : ''}
                        </p>
                      </div>
                    </div>

                    {showFlightGuests && (
                      <div className="absolute ltr:right-0 rtl:left-0 top-full mt-2 w-64 bg-white rounded-2xl shadow-2xl border border-outline-variant/40 p-4 z-50 space-y-3">
                        <div className="flex items-center justify-between">
                          <div>
                            <span className="text-sm font-bold text-on-surface block">{t('booking.adults')}</span>
                            <span className="text-[11px] text-on-surface-variant">{isHi ? '12+ वर्ष' : isAr ? '12+ سنة' : 'Age 12+'}</span>
                          </div>
                          <div className="flex items-center gap-2">
                            <button
                              type="button"
                              onClick={() => setGuests((g) => ({ ...g, adults: Math.max(1, g.adults - 1) }))}
                              className="w-7 h-7 rounded-full border border-outline-variant flex items-center justify-center font-bold"
                            >
                              -
                            </button>
                            <span className="w-5 text-center text-sm font-bold">{guests.adults}</span>
                            <button
                              type="button"
                              onClick={() => setGuests((g) => ({ ...g, adults: Math.min(9, g.adults + 1) }))}
                              className="w-7 h-7 rounded-full border border-outline-variant flex items-center justify-center font-bold"
                            >
                              +
                            </button>
                          </div>
                        </div>
                        <div className="flex items-center justify-between">
                          <div>
                            <span className="text-sm font-bold text-on-surface block">{t('booking.children')}</span>
                            <span className="text-[11px] text-on-surface-variant">{isHi ? '2–11 वर्ष' : isAr ? '2-11 سنة' : 'Age 2–11'}</span>
                          </div>
                          <div className="flex items-center gap-2">
                            <button
                              type="button"
                              onClick={() => setGuests((g) => ({ ...g, children: Math.max(0, g.children - 1) }))}
                              className="w-7 h-7 rounded-full border border-outline-variant flex items-center justify-center font-bold"
                            >
                              -
                            </button>
                            <span className="w-5 text-center text-sm font-bold">{guests.children}</span>
                            <button
                              type="button"
                              onClick={() => setGuests((g) => ({ ...g, children: Math.min(6, g.children + 1) }))}
                              className="w-7 h-7 rounded-full border border-outline-variant flex items-center justify-center font-bold"
                            >
                              +
                            </button>
                          </div>
                        </div>
                        <div className="flex items-center justify-between">
                          <div>
                            <span className="text-sm font-bold text-on-surface block">{isHi ? 'शिशु' : isAr ? 'رضّع' : 'Infants'}</span>
                            <span className="text-[11px] text-on-surface-variant">{isHi ? '2 वर्ष से कम' : isAr ? 'أقل من سنتين' : 'Under 2'}</span>
                          </div>
                          <div className="flex items-center gap-2">
                            <button
                              type="button"
                              onClick={() => setGuests((g) => ({ ...g, infants: Math.max(0, g.infants - 1) }))}
                              className="w-7 h-7 rounded-full border border-outline-variant flex items-center justify-center font-bold"
                            >
                              -
                            </button>
                            <span className="w-5 text-center text-sm font-bold">{guests.infants}</span>
                            <button
                              type="button"
                              onClick={() => setGuests((g) => ({ ...g, infants: Math.min(g.adults, g.infants + 1) }))}
                              className="w-7 h-7 rounded-full border border-outline-variant flex items-center justify-center font-bold"
                            >
                              +
                            </button>
                          </div>
                        </div>
                        <button
                          type="button"
                          onClick={() => setShowFlightGuests(false)}
                          className="w-full py-2 rounded-xl bg-primary text-white text-xs font-bold"
                        >
                          {isHi ? 'पूर्ण' : isAr ? 'تم' : 'Done'}
                        </button>
                      </div>
                    )}
                  </div>
                </div>
              </div>
            ) : (
            /* Search Fields Grid */
            <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-12 gap-3 mb-4">
              {/* From */}
              <div className="lg:col-span-3 relative" ref={fromAirportRef}>
                <div
                  onClick={() => {
                    setShowFromDropdown((v) => !v);
                    setShowToDropdown(false);
                    setFromQuery('');
                  }}
                  className="border border-outline-variant rounded-xl px-4 py-3 hover:border-primary/50 transition-colors cursor-pointer group"
                >
                  <label className="text-[11px] uppercase tracking-wider text-on-surface-variant font-medium cursor-pointer">
                    {t('booking.fromLabel')}
                  </label>
                  <div className="flex items-center gap-2 mt-0.5">
                    <span className="material-symbols-outlined text-primary text-lg">
                      flight_takeoff
                    </span>
                    <div className="min-w-0">
                      <p className="font-semibold text-on-surface text-sm truncate">
                        {isAr ? fromAirport.cityAr : fromAirport.city} ({fromAirport.code})
                      </p>
                      <p className="text-xs text-on-surface-variant truncate">
                        {isAr ? fromAirport.nameAr : fromAirport.name}
                      </p>
                    </div>
                  </div>
                </div>

                {showFromDropdown && (
                  <div className="absolute left-0 right-0 sm:w-80 top-full mt-2 bg-white rounded-2xl shadow-2xl border border-outline-variant/40 z-50 overflow-hidden">
                    <div className="p-2.5 border-b border-outline-variant/20">
                      <input
                        type="text"
                        autoFocus
                        value={fromQuery}
                        onChange={(e) => setFromQuery(e.target.value)}
                        placeholder={
                          isHi
                            ? 'शहर, एयरपोर्ट या कोड खोजें (RUH)...'
                            : isAr
                            ? 'ابحث بالمدينة، المطار أو الكود (RUH)...'
                            : 'Search city, airport or IATA code...'
                        }
                        className="w-full px-3 py-2 text-xs rounded-xl bg-surface-container-low border border-outline-variant/30 focus:outline-none focus:border-primary"
                      />
                    </div>
                    <div className="max-h-64 overflow-y-auto divide-y divide-outline-variant/10">
                      {filterAirports(fromQuery).map((ap) => (
                        <button
                          key={ap.code}
                          type="button"
                          onClick={() => {
                            setFromAirport(ap);
                            setShowFromDropdown(false);
                          }}
                          className="w-full text-start px-3.5 py-2.5 hover:bg-primary/5 flex items-center justify-between gap-2 transition-colors"
                        >
                          <div className="min-w-0">
                            <p className="text-sm font-bold text-on-surface truncate">
                              {isAr ? ap.cityAr : ap.city}, {isAr ? ap.countryAr : ap.country}
                            </p>
                            <p className="text-[11px] text-on-surface-variant truncate">
                              {isAr ? ap.nameAr : ap.name}
                            </p>
                          </div>
                          <span className="shrink-0 px-2 py-0.5 rounded-md bg-primary/10 text-primary font-mono text-xs font-bold">
                            {ap.code}
                          </span>
                        </button>
                      ))}
                    </div>
                  </div>
                )}
              </div>

              {/* Swap Button */}
              <div className="lg:col-span-1 flex items-center justify-center">
                <button
                  type="button"
                  onClick={swapAirports}
                  className="w-10 h-10 rounded-full border-2 border-outline-variant bg-white hover:bg-primary hover:border-primary hover:text-white text-on-surface-variant flex items-center justify-center transition-all shadow-sm hover:shadow-md"
                  aria-label={t('booking.swapAirports')}
                >
                  <span className="material-symbols-outlined text-lg rtl-flip">swap_horiz</span>
                </button>
              </div>

              {/* To */}
              <div className="lg:col-span-3 relative" ref={toAirportRef}>
                <div
                  onClick={() => {
                    setShowToDropdown((v) => !v);
                    setShowFromDropdown(false);
                    setToQuery('');
                  }}
                  className="border border-outline-variant rounded-xl px-4 py-3 hover:border-primary/50 transition-colors cursor-pointer group"
                >
                  <label className="text-[11px] uppercase tracking-wider text-on-surface-variant font-medium cursor-pointer">
                    {t('booking.toLabel')}
                  </label>
                  <div className="flex items-center gap-2 mt-0.5">
                    <span className="material-symbols-outlined text-primary text-lg">
                      flight_land
                    </span>
                    <div className="min-w-0">
                      <p className="font-semibold text-on-surface text-sm truncate">
                        {isAr ? toAirport.cityAr : toAirport.city} ({toAirport.code})
                      </p>
                      <p className="text-xs text-on-surface-variant truncate">
                        {isAr ? toAirport.nameAr : toAirport.name}
                      </p>
                    </div>
                  </div>
                </div>

                {showToDropdown && (
                  <div className="absolute left-0 right-0 sm:w-80 top-full mt-2 bg-white rounded-2xl shadow-2xl border border-outline-variant/40 z-50 overflow-hidden">
                    <div className="p-2.5 border-b border-outline-variant/20">
                      <input
                        type="text"
                        autoFocus
                        value={toQuery}
                        onChange={(e) => setToQuery(e.target.value)}
                        placeholder={
                          isHi
                            ? 'शहर, एयरपोर्ट या कोड खोजें (DXB)...'
                            : isAr
                            ? 'ابحث بالمدينة، المطار أو الكود (DXB)...'
                            : 'Search city, airport or IATA code...'
                        }
                        className="w-full px-3 py-2 text-xs rounded-xl bg-surface-container-low border border-outline-variant/30 focus:outline-none focus:border-primary"
                      />
                    </div>
                    <div className="max-h-64 overflow-y-auto divide-y divide-outline-variant/10">
                      {filterAirports(toQuery).map((ap) => (
                        <button
                          key={ap.code}
                          type="button"
                          onClick={() => {
                            setToAirport(ap);
                            setShowToDropdown(false);
                          }}
                          className="w-full text-start px-3.5 py-2.5 hover:bg-primary/5 flex items-center justify-between gap-2 transition-colors"
                        >
                          <div className="min-w-0">
                            <p className="text-sm font-bold text-on-surface truncate">
                              {isAr ? ap.cityAr : ap.city}, {isAr ? ap.countryAr : ap.country}
                            </p>
                            <p className="text-[11px] text-on-surface-variant truncate">
                              {isAr ? ap.nameAr : ap.name}
                            </p>
                          </div>
                          <span className="shrink-0 px-2 py-0.5 rounded-md bg-primary/10 text-primary font-mono text-xs font-bold">
                            {ap.code}
                          </span>
                        </button>
                      ))}
                    </div>
                  </div>
                )}
              </div>

              {/* Dates */}
              <div className="lg:col-span-3 relative" ref={flightDatesRef}>
                <div
                  onClick={() => setShowFlightDates((v) => !v)}
                  className="border border-outline-variant rounded-xl px-4 py-3 hover:border-primary/50 transition-colors cursor-pointer"
                >
                  <label className="text-[11px] uppercase tracking-wider text-on-surface-variant font-medium cursor-pointer">
                    {t('booking.datesLabel')}
                  </label>
                  <div className="flex items-center gap-2 mt-0.5">
                    <span className="material-symbols-outlined text-primary text-lg">
                      calendar_month
                    </span>
                    <div>
                      <p className="font-semibold text-on-surface text-sm">
                        {formatShortDate(departureDate)}
                        {tripType !== 'oneway' ? ` – ${formatShortDate(returnDate)}` : ''}
                      </p>
                      <p className="text-xs text-on-surface-variant">
                        {formatDayName(departureDate)}
                        {tripType !== 'oneway'
                          ? ` – ${formatDayName(returnDate)} (${flightNights} ${t('common.nights')})`
                          : ''}
                      </p>
                    </div>
                  </div>
                </div>

                {showFlightDates && (
                  <div className="absolute left-0 right-0 sm:w-72 top-full mt-2 bg-white rounded-2xl shadow-2xl border border-outline-variant/40 p-4 z-50 space-y-3">
                    <div>
                      <label className="text-[11px] font-bold text-on-surface-variant block mb-1">
                        {isHi ? 'प्रस्थान तिथि' : isAr ? 'تاريخ المغادرة' : 'Departure Date'}
                      </label>
                      <input
                        type="date"
                        value={departureDate}
                        onChange={(e) => {
                          setDepartureDate(e.target.value);
                          if (returnDate < e.target.value) setReturnDate(e.target.value);
                        }}
                        className="w-full px-3 py-2 rounded-xl border border-outline-variant text-xs font-semibold"
                      />
                    </div>
                    {tripType !== 'oneway' && (
                      <div>
                        <label className="text-[11px] font-bold text-on-surface-variant block mb-1">
                          {isHi ? 'वापसी तिथि' : isAr ? 'تاريخ العودة' : 'Return Date'}
                        </label>
                        <input
                          type="date"
                          value={returnDate}
                          min={departureDate}
                          onChange={(e) => setReturnDate(e.target.value)}
                          className="w-full px-3 py-2 rounded-xl border border-outline-variant text-xs font-semibold"
                        />
                      </div>
                    )}
                    <button
                      type="button"
                      onClick={() => setShowFlightDates(false)}
                      className="w-full py-2 rounded-xl bg-primary text-white text-xs font-bold"
                    >
                      {isHi ? 'तिथियाँ चुनें' : isAr ? 'تأكيد التواريخ' : 'Done'}
                    </button>
                  </div>
                )}
              </div>

              {/* Guests */}
              <div className="lg:col-span-2 relative" ref={flightGuestsRef}>
                <div
                  onClick={() => setShowFlightGuests((v) => !v)}
                  className="border border-outline-variant rounded-xl px-4 py-3 hover:border-primary/50 transition-colors cursor-pointer"
                >
                  <label className="text-[11px] uppercase tracking-wider text-on-surface-variant font-medium cursor-pointer">
                    {t('booking.guestsLabel')}
                  </label>
                  <div className="flex items-center gap-2 mt-0.5">
                    <span className="material-symbols-outlined text-primary text-lg">group</span>
                    <div>
                      <p className="font-semibold text-on-surface text-sm">
                        {guests.adults}{' '}
                        {guests.adults === 1
                          ? isHi ? 'वयस्क' : isAr ? 'بالغ' : 'Adult'
                          : t('booking.adults')}
                        {guests.children > 0
                          ? `, ${guests.children} ${
                              guests.children === 1 ? t('booking.child') : t('booking.children')
                            }`
                          : ''}
                        {guests.infants > 0
                          ? `, ${guests.infants} ${
                              isHi ? 'शिशु' : isAr ? (guests.infants === 1 ? 'رضيع' : 'رضّع') : guests.infants === 1 ? 'Infant' : 'Infants'
                            }`
                          : ''}
                      </p>
                    </div>
                  </div>
                </div>

                {showFlightGuests && (
                  <div className="absolute ltr:right-0 rtl:left-0 top-full mt-2 w-64 bg-white rounded-2xl shadow-2xl border border-outline-variant/40 p-4 z-50 space-y-3">
                    <div className="flex items-center justify-between">
                      <div>
                        <span className="text-sm font-bold text-on-surface block">{t('booking.adults')}</span>
                        <span className="text-[11px] text-on-surface-variant">{isHi ? '12+ वर्ष' : isAr ? '12+ سنة' : 'Age 12+'}</span>
                      </div>
                      <div className="flex items-center gap-2">
                        <button
                          type="button"
                          onClick={() => setGuests((g) => ({ ...g, adults: Math.max(1, g.adults - 1) }))}
                          className="w-7 h-7 rounded-full border border-outline-variant flex items-center justify-center font-bold"
                        >
                          -
                        </button>
                        <span className="w-5 text-center text-sm font-bold">{guests.adults}</span>
                        <button
                          type="button"
                          onClick={() => setGuests((g) => ({ ...g, adults: Math.min(9, g.adults + 1) }))}
                          className="w-7 h-7 rounded-full border border-outline-variant flex items-center justify-center font-bold"
                        >
                          +
                        </button>
                      </div>
                    </div>
                    <div className="flex items-center justify-between">
                      <div>
                        <span className="text-sm font-bold text-on-surface block">{t('booking.children')}</span>
                        <span className="text-[11px] text-on-surface-variant">{isHi ? '2–11 वर्ष' : isAr ? '2-11 سنة' : 'Age 2–11'}</span>
                      </div>
                      <div className="flex items-center gap-2">
                        <button
                          type="button"
                          onClick={() => setGuests((g) => ({ ...g, children: Math.max(0, g.children - 1) }))}
                          className="w-7 h-7 rounded-full border border-outline-variant flex items-center justify-center font-bold"
                        >
                          -
                        </button>
                        <span className="w-5 text-center text-sm font-bold">{guests.children}</span>
                        <button
                          type="button"
                          onClick={() => setGuests((g) => ({ ...g, children: Math.min(6, g.children + 1) }))}
                          className="w-7 h-7 rounded-full border border-outline-variant flex items-center justify-center font-bold"
                        >
                          +
                        </button>
                      </div>
                    </div>
                    <div className="flex items-center justify-between">
                      <div>
                        <span className="text-sm font-bold text-on-surface block">{isHi ? 'शिशु' : isAr ? 'رضّع' : 'Infants'}</span>
                        <span className="text-[11px] text-on-surface-variant">{isHi ? '2 वर्ष से कम' : isAr ? 'أقل من سنتين' : 'Under 2'}</span>
                      </div>
                      <div className="flex items-center gap-2">
                        <button
                          type="button"
                          onClick={() => setGuests((g) => ({ ...g, infants: Math.max(0, g.infants - 1) }))}
                          className="w-7 h-7 rounded-full border border-outline-variant flex items-center justify-center font-bold"
                        >
                          -
                        </button>
                        <span className="w-5 text-center text-sm font-bold">{guests.infants}</span>
                        <button
                          type="button"
                          onClick={() => setGuests((g) => ({ ...g, infants: Math.min(g.adults, g.infants + 1) }))}
                          className="w-7 h-7 rounded-full border border-outline-variant flex items-center justify-center font-bold"
                        >
                          +
                        </button>
                      </div>
                    </div>
                    <button
                      type="button"
                      onClick={() => setShowFlightGuests(false)}
                      className="w-full py-2 rounded-xl bg-primary text-white text-xs font-bold"
                    >
                      {isHi ? 'पूर्ण' : isAr ? 'تم' : 'Done'}
                    </button>
                  </div>
                )}
              </div>
            </div>
            )}

            {/* Bottom Row */}
            <div className="flex flex-wrap items-center justify-between gap-4">
              <div className="flex items-center gap-5">
                <label className="flex items-center gap-2 cursor-pointer text-sm">
                  <input
                    type="checkbox"
                    checked={directOnly}
                    onChange={(e) => setDirectOnly(e.target.checked)}
                    className="w-4 h-4 rounded text-primary focus:ring-primary"
                  />
                  <span className="text-on-surface-variant">{t('common.directFlightsOnly')}</span>
                </label>

                <div className="hidden sm:flex items-center gap-1.5 text-xs text-green-700 bg-green-50 border border-green-200 rounded-lg px-3 py-1.5 font-medium">
                  <span className="material-symbols-outlined text-sm text-green-600">payments</span>
                  {t('common.tamaraTabbyBadge')}
                </div>
              </div>

              <button
                type="button"
                onClick={handleSearchClick}
                className="bg-primary hover:bg-primary-container text-white px-8 py-3.5 rounded-xl text-sm font-bold transition-all shadow-lg shadow-primary/25 hover:shadow-xl hover:shadow-primary/30 flex items-center gap-2"
              >
                {t('booking.searchFlights')}
                <span className="material-symbols-outlined text-lg rtl-flip">arrow_forward</span>
              </button>
            </div>
          </div>
        )}

        {/* HOTELS TAB CONTENT */}
        {activeTab === 'hotels' && (
          <div className="p-5 md:p-6">
            {/* Stay Type + Rating Row */}
            <div className="flex flex-wrap items-center justify-between gap-4 mb-5">
              <div className="flex items-center gap-4">
                {[
                  { id: 'all', label: t('hotels.search.allStays') },
                  { id: 'resorts', label: t('hotels.search.resortsVillas') },
                  { id: 'apartments', label: t('hotels.search.apartments') },
                ].map((opt) => (
                  <label key={opt.id} className="flex items-center gap-1.5 cursor-pointer text-sm">
                    <input
                      type="radio"
                      name="homeStayType"
                      value={opt.id}
                      checked={hotelStayType === opt.id}
                      onChange={(e) => setHotelStayType(e.target.value)}
                      className="w-4 h-4 text-primary focus:ring-primary"
                    />
                    <span
                      className={
                        hotelStayType === opt.id
                          ? 'font-semibold text-on-surface'
                          : 'text-on-surface-variant'
                      }
                    >
                      {opt.label}
                    </span>
                  </label>
                ))}
              </div>

              <select
                value={hotelRating}
                onChange={(e) => setHotelRating(e.target.value)}
                className="text-sm border border-outline-variant rounded-lg px-3 py-2 text-on-surface focus:outline-none focus:ring-2 focus:ring-primary/30 focus:border-primary bg-white"
              >
                <option value="5">{t('hotels.search.rating5Star')}</option>
                <option value="4">{t('hotels.search.rating4Star')}</option>
                <option value="0">{t('hotels.search.ratingAll')}</option>
              </select>
            </div>

            {/* Hotel Fields Grid */}
            <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-12 gap-3 mb-4">
              {/* Destination / City */}
              <div className="lg:col-span-5 relative" ref={hotelCityRef}>
                <div className="border border-outline-variant rounded-xl px-4 py-3 hover:border-primary/50 transition-colors">
                  <label className="text-[11px] uppercase tracking-wider text-on-surface-variant font-medium block">
                    {t('hotels.search.destinationLabel')}
                  </label>
                  <div className="flex items-center gap-2 mt-0.5">
                    <span className="material-symbols-outlined text-primary text-lg">
                      location_on
                    </span>
                    <input
                      type="text"
                      value={hotelCity}
                      onFocus={() => setShowHotelCities(true)}
                      onChange={(e) => {
                        setHotelCity(e.target.value);
                        setShowHotelCities(true);
                      }}
                      placeholder={t('hotels.search.destinationPlaceholder')}
                      className="w-full font-semibold text-on-surface text-sm bg-transparent focus:outline-none"
                    />
                  </div>
                </div>
                {showHotelCities && filteredHotelCities.length > 0 && (
                  <div className="absolute left-0 right-0 top-full mt-1.5 bg-white rounded-xl shadow-xl border border-outline-variant py-1.5 max-h-56 overflow-y-auto z-50">
                    {filteredHotelCities.map((c) => (
                      <button
                        key={c.id}
                        type="button"
                        onClick={() => {
                          setHotelCity(c.name);
                          setShowHotelCities(false);
                        }}
                        className="w-full text-start px-4 py-2 hover:bg-surface-container-low flex items-center justify-between text-sm"
                      >
                        <span className="font-semibold text-on-surface">
                          {isAr ? c.nameAr : c.name}
                        </span>
                        <span className="text-xs text-on-surface-variant">
                          {isAr ? c.countryAr : c.country}
                        </span>
                      </button>
                    ))}
                  </div>
                )}
              </div>

              {/* Check-in / Check-out */}
              <div className="lg:col-span-4">
                <div className="border border-outline-variant rounded-xl px-4 py-3 hover:border-primary/50 transition-colors">
                  <label className="text-[11px] uppercase tracking-wider text-on-surface-variant font-medium block">
                    {t('hotels.search.datesLabel')}
                  </label>
                  <div className="flex items-center gap-2 mt-0.5">
                    <span className="material-symbols-outlined text-primary text-lg">
                      calendar_month
                    </span>
                    <div className="grid grid-cols-2 gap-2 flex-1">
                      <input
                        type="date"
                        value={hotelCheckIn}
                        onChange={(e) => setHotelCheckIn(e.target.value)}
                        className="text-xs font-semibold text-on-surface bg-transparent focus:outline-none"
                      />
                      <input
                        type="date"
                        value={hotelCheckOut}
                        min={hotelCheckIn}
                        onChange={(e) => setHotelCheckOut(e.target.value)}
                        className="text-xs font-semibold text-on-surface bg-transparent focus:outline-none"
                      />
                    </div>
                  </div>
                </div>
              </div>

              {/* Rooms & Guests */}
              <div className="lg:col-span-3 relative" ref={hotelGuestsRef}>
                <button
                  type="button"
                  onClick={() => setShowHotelGuests((prev) => !prev)}
                  className="w-full text-start border border-outline-variant rounded-xl px-4 py-3 hover:border-primary/50 transition-colors"
                >
                  <label className="text-[11px] uppercase tracking-wider text-on-surface-variant font-medium block">
                    {t('hotels.search.roomsGuestsLabel')}
                  </label>
                  <div className="flex items-center gap-2 mt-0.5">
                    <span className="material-symbols-outlined text-primary text-lg">group</span>
                    <p className="font-semibold text-on-surface text-sm truncate">
                      {t('hotels.search.roomsAdultsSummary', {
                        rooms: hotelRooms,
                        adults: hotelAdults,
                      })}
                    </p>
                  </div>
                </button>
                {showHotelGuests && (
                  <div className="absolute ltr:right-0 rtl:left-0 top-full mt-1.5 w-64 bg-white rounded-xl shadow-xl border border-outline-variant p-4 space-y-3 z-50">
                    {[
                      { label: t('hotels.search.rooms'), val: hotelRooms, set: setHotelRooms, min: 1 },
                      { label: t('hotels.search.adults'), val: hotelAdults, set: setHotelAdults, min: 1 },
                      { label: t('hotels.search.children'), val: hotelChildren, set: setHotelChildren, min: 0 },
                    ].map((row) => (
                      <div key={row.label} className="flex items-center justify-between text-sm">
                        <span className="font-semibold text-on-surface">{row.label}</span>
                        <div className="flex items-center gap-2">
                          <button
                            type="button"
                            onClick={() => row.set(Math.max(row.min, row.val - 1))}
                            className="w-7 h-7 rounded-full bg-surface-container-low font-bold"
                          >
                            -
                          </button>
                          <span className="w-4 text-center font-bold">{row.val}</span>
                          <button
                            type="button"
                            onClick={() => row.set(row.val + 1)}
                            className="w-7 h-7 rounded-full bg-surface-container-low font-bold"
                          >
                            +
                          </button>
                        </div>
                      </div>
                    ))}
                  </div>
                )}
              </div>
            </div>

            {/* Bottom Row */}
            <div className="flex flex-wrap items-center justify-between gap-4">
              <div className="flex items-center gap-5">
                <label className="flex items-center gap-2 cursor-pointer text-sm">
                  <input
                    type="checkbox"
                    checked={freeCancellationOnly}
                    onChange={(e) => setFreeCancellationOnly(e.target.checked)}
                    className="w-4 h-4 rounded text-primary focus:ring-primary"
                  />
                  <span className="text-on-surface-variant">
                    {t('hotels.search.freeCancellationOnly')}
                  </span>
                </label>

                <div className="hidden sm:flex items-center gap-1.5 text-xs text-green-700 bg-green-50 border border-green-200 rounded-lg px-3 py-1.5 font-medium">
                  <span className="material-symbols-outlined text-sm text-green-600">payments</span>
                  {t('common.tamaraTabbyBadge')}
                </div>
              </div>

              <button
                type="button"
                onClick={handleSearchClick}
                className="bg-primary hover:bg-primary-container text-white px-8 py-3.5 rounded-xl text-sm font-bold transition-all shadow-lg shadow-primary/25 hover:shadow-xl hover:shadow-primary/30 flex items-center gap-2"
              >
                {t('hotels.search.searchBtn')}
                <span className="material-symbols-outlined text-lg rtl-flip">arrow_forward</span>
              </button>
            </div>
          </div>
        )}

        {/* TRANSFERS TAB CONTENT */}
        {activeTab === 'transfers' && (
          <div className="p-5 md:p-6">
            <div className="flex flex-wrap items-center justify-between gap-4 mb-5">
              <div className="flex items-center gap-4">
                {[
                  { id: 'oneway', label: t('booking.oneWay') },
                  { id: 'round', label: t('booking.roundTrip') },
                ].map((opt) => (
                  <label key={opt.id} className="flex items-center gap-1.5 cursor-pointer text-sm">
                    <input
                      type="radio"
                      name="transferType"
                      value={opt.id}
                      checked={transferType === opt.id}
                      onChange={(e) => setTransferType(e.target.value)}
                      className="w-4 h-4 text-primary focus:ring-primary"
                    />
                    <span
                      className={
                        transferType === opt.id
                          ? 'font-semibold text-on-surface'
                          : 'text-on-surface-variant'
                      }
                    >
                      {opt.label}
                    </span>
                  </label>
                ))}
              </div>
            </div>

            <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-12 gap-3 mb-4">
              <div className="lg:col-span-4 border border-outline-variant rounded-xl px-4 py-3">
                <label className="text-[11px] uppercase tracking-wider text-on-surface-variant font-medium block">
                  {t('booking.fromLabel')}
                </label>
                <div className="flex items-center gap-2 mt-0.5">
                  <span className="material-symbols-outlined text-primary text-lg">
                    flight_land
                  </span>
                  <input
                    type="text"
                    value={transferPickup}
                    onChange={(e) => setTransferPickup(e.target.value)}
                    className="w-full font-semibold text-on-surface text-sm bg-transparent focus:outline-none"
                  />
                </div>
              </div>

              <div className="lg:col-span-4 border border-outline-variant rounded-xl px-4 py-3">
                <label className="text-[11px] uppercase tracking-wider text-on-surface-variant font-medium block">
                  {t('booking.toLabel')}
                </label>
                <div className="flex items-center gap-2 mt-0.5">
                  <span className="material-symbols-outlined text-primary text-lg">
                    location_on
                  </span>
                  <input
                    type="text"
                    value={transferDropoff}
                    onChange={(e) => setTransferDropoff(e.target.value)}
                    className="w-full font-semibold text-on-surface text-sm bg-transparent focus:outline-none"
                  />
                </div>
              </div>

              <div className="lg:col-span-2 border border-outline-variant rounded-xl px-4 py-3">
                <label className="text-[11px] uppercase tracking-wider text-on-surface-variant font-medium block">
                  {t('booking.datesLabel')}
                </label>
                <input
                  type="date"
                  value={transferDate}
                  onChange={(e) => setTransferDate(e.target.value)}
                  className="w-full mt-0.5 text-xs font-semibold text-on-surface bg-transparent focus:outline-none"
                />
              </div>

              <div className="lg:col-span-2 border border-outline-variant rounded-xl px-4 py-3">
                <label className="text-[11px] uppercase tracking-wider text-on-surface-variant font-medium block">
                  {t('booking.guestsLabel')}
                </label>
                <div className="flex items-center gap-2 mt-0.5">
                  <span className="material-symbols-outlined text-primary text-lg">group</span>
                  <input
                    type="number"
                    min="1"
                    max="16"
                    value={transferPassengers}
                    onChange={(e) => setTransferPassengers(Number(e.target.value) || 1)}
                    className="w-full font-semibold text-on-surface text-sm bg-transparent focus:outline-none"
                  />
                </div>
              </div>
            </div>

            <div className="flex flex-wrap items-center justify-between gap-4">
              <div className="hidden sm:flex items-center gap-1.5 text-xs text-green-700 bg-green-50 border border-green-200 rounded-lg px-3 py-1.5 font-medium">
                <span className="material-symbols-outlined text-sm text-green-600">payments</span>
                {t('common.tamaraTabbyBadge')}
              </div>

              <button
                type="button"
                onClick={handleSearchClick}
                className="bg-primary hover:bg-primary-container text-white px-8 py-3.5 rounded-xl text-sm font-bold transition-all shadow-lg shadow-primary/25 hover:shadow-xl hover:shadow-primary/30 flex items-center gap-2 ltr:ml-auto rtl:mr-auto"
              >
                {t('booking.transfers')}
                <span className="material-symbols-outlined text-lg rtl-flip">arrow_forward</span>
              </button>
            </div>
          </div>
        )}
      </div>
    </section>
  );
};

export default BookingEngine;
