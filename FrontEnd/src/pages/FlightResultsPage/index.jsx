import React, { useState, useEffect, useMemo } from 'react';
import { useLocation, useNavigate } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import Header from '../../components/layout/Header';
import Footer from '../../components/layout/Footer';
import { AIRPORTS_CATALOG, generateMockFlights } from '../../constants/flightsData';
import { searchFlights } from '../../services/api';

const futureIso = (days) => {
  const d = new Date();
  d.setDate(d.getDate() + days);
  return d.toISOString().split('T')[0];
};

const formatTime = (time24, useAmPm) => {
  if (!time24 || !useAmPm) return time24;
  const [hStr, mStr] = time24.split(':');
  const h = Number(hStr);
  const period = h >= 12 ? 'PM' : 'AM';
  const h12 = h % 12 === 0 ? 12 : h % 12;
  return `${String(h12).padStart(2, '0')}:${mStr} ${period}`;
};

const formatDuration = (mins, isAr) => {
  const h = Math.floor(mins / 60);
  const m = mins % 60;
  return isAr ? `${h}س ${m}د` : `${String(h).padStart(2, '0')}h ${String(m).padStart(2, '0')}m`;
};

const TIME_SLOTS = [
  { id: 'before6', label: 'Before 6 AM', labelAr: 'قبل 6 ص', min: 0, max: 5 },
  { id: '6to12', label: '6 AM - 12 PM', labelAr: '6 ص - 12 م', min: 6, max: 11 },
  { id: '12to18', label: '12 PM - 6 PM', labelAr: '12 م - 6 م', min: 12, max: 17 },
  { id: 'after18', label: 'After 6 PM', labelAr: 'بعد 6 م', min: 18, max: 23 },
];

export default function FlightResultsPage() {
  const { i18n } = useTranslation();
  const isAr = (i18n.language || 'en').startsWith('ar');
  const location = useLocation();
  const navigate = useNavigate();

  const initialState = location.state || {};
  const [origin, setOrigin] = useState(initialState.fromAirport?.code || 'RUH');
  const [destination, setDestination] = useState(initialState.toAirport?.code || 'DXB');
  const [departureDate, setDepartureDate] = useState(initialState.departureDate || futureIso(14));
  const returnDate = initialState.returnDate !== undefined ? initialState.returnDate || '' : futureIso(18);
  const tripType = initialState.tripType || 'round';
  const [cabinClass, setCabinClass] = useState(initialState.cabinClass || 'Economy');
  const [adults, setAdults] = useState(initialState.guests?.adults || 2);
  const children = initialState.guests?.children || 1;

  const [allFlights, setAllFlights] = useState([]);
  const [loading, setLoading] = useState(true);
  const [dataSource, setDataSource] = useState('MOCK');

  // Filter states
  const [maxStops, setMaxStops] = useState(initialState.directOnly ? 0 : 2);
  const [baggageFilter, setBaggageFilter] = useState('all'); // all | checked | cabin
  const [selectedAirlines, setSelectedAirlines] = useState([]);
  const [selectedTimeSlots, setSelectedTimeSlots] = useState([]);
  const [maxPrice, setMaxPrice] = useState(20000);
  const [useAmPm, setUseAmPm] = useState(true);
  const [sortBy, setSortBy] = useState('cheapest'); // cheapest | best | shortest

  // Modals
  const [fareModalFlight, setFareModalFlight] = useState(null);
  const [detailsModalFlight, setDetailsModalFlight] = useState(null);

  const loadFlights = async () => {
    setLoading(true);
    const mockList = generateMockFlights({
      origin,
      destination,
      departureDate,
      returnDate,
      tripType,
      adults,
      children,
      cabin: cabinClass,
    });

    try {
      const cabinMap = {
        Economy: 'ECONOMY',
        'Premium Economy': 'PREMIUM_ECONOMY',
        Business: 'BUSINESS',
        'First Class': 'FIRST',
      };
      const res = await searchFlights({
        origin: origin.toUpperCase(),
        destination: destination.toUpperCase(),
        departureDate,
        ...(tripType === 'round' && returnDate ? { returnDate } : {}),
        adults,
        ...(children > 0 ? { minorAges: Array(children).fill(8) } : {}),
        cabinClass: cabinMap[cabinClass] || 'ECONOMY',
        ...(maxStops === 0 ? { maxConnections: 0 } : {}),
      });
      const offers = Array.isArray(res) ? res : res?.offers || [];
      if (offers.length > 0) {
        const mapped = offers.map((o, idx) => {
          const segs = Array.isArray(o.segments) ? o.segments : [];
          const outSegs = segs.filter((s) => (s.sliceOrder ?? 0) === 0);
          const retSegs = segs.filter((s) => s.sliceOrder === 1);
          const firstOut = outSegs[0] || segs[0] || {};
          const lastOut = outSegs[outSegs.length - 1] || firstOut;
          const firstRet = retSegs[0];
          const lastRet = retSegs[retSegs.length - 1] || firstRet;
          const depT = (firstOut.departureAt || o.departureAt || '').slice(11, 16) || '09:00';
          const arrT = (lastOut.arrivalAt || o.arrivalAt || '').slice(11, 16) || '12:00';
          return {
            id: o.providerOfferReference || `live-${idx}`,
            providerOfferReference: o.providerOfferReference,
            expiresAt: o.expiresAt,
            airlineCode: (firstOut.airlineName || 'LT').slice(0, 2).toUpperCase(),
            airlineName: firstOut.airlineName || 'Airline Partner',
            airlineNameAr: firstOut.airlineName || 'شركة طيران',
            airlineColor: '#005ab6',
            flightNumber: firstOut.flightNumber || 'LT 101',
            origin: o.origin || origin,
            destination: o.destination || destination,
            departureDate,
            returnDate: tripType === 'round' ? returnDate : null,
            tripType,
            cabin: o.cabinClass || cabinClass,
            depHour: Number(depT.split(':')[0]) || 9,
            depTime24: depT,
            arrTime24: arrT,
            arrDayOffset: 0,
            durationMins: 180,
            stops: o.stops ?? Math.max(0, outSegs.length - 1),
            checkedBaggage: true,
            cabinKg: 7,
            checkedKg: 23,
            price: Math.round(Number(o.totalPrice) || 950),
            currency: o.currency || 'SAR',
            seatsLeft: 5,
            refundable: false,
            changeable: true,
            returnLeg: firstRet
              ? {
                  origin: firstRet.origin || destination,
                  destination: lastRet.destination || origin,
                  airlineName: firstRet.airlineName,
                  airlineNameAr: firstRet.airlineName,
                  depTime24: (firstRet.departureAt || '').slice(11, 16) || '14:00',
                  arrTime24: (lastRet.arrivalAt || '').slice(11, 16) || '17:00',
                  arrDayOffset: 0,
                  durationMins: 180,
                  stops: Math.max(0, retSegs.length - 1),
                }
              : null,
            fareOptions: mockList[0].fareOptions,
          };
        });
        setAllFlights(mapped);
        setDataSource('LIVE');
      } else {
        setAllFlights(mockList);
        setDataSource('MOCK');
      }
    } catch {
      setAllFlights(mockList);
      setDataSource('MOCK');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadFlights();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const priceBounds = useMemo(() => {
    if (allFlights.length === 0) return { min: 0, max: 10000 };
    const prices = allFlights.map((f) => f.price);
    return { min: Math.min(...prices), max: Math.max(...prices) };
  }, [allFlights]);

  useEffect(() => {
    if (priceBounds.max > 0) setMaxPrice(priceBounds.max);
  }, [priceBounds.max]);

  const airlinesList = useMemo(() => {
    const map = new Map();
    allFlights.forEach((f) => {
      if (!map.has(f.airlineCode)) {
        map.set(f.airlineCode, {
          code: f.airlineCode,
          name: isAr ? f.airlineNameAr : f.airlineName,
          color: f.airlineColor,
          count: 1,
        });
      } else {
        map.get(f.airlineCode).count += 1;
      }
    });
    return Array.from(map.values());
  }, [allFlights, isAr]);

  const filteredFlights = useMemo(() => {
    const list = allFlights.filter((f) => {
      if (f.stops > maxStops) return false;
      if (baggageFilter === 'checked' && !f.checkedBaggage) return false;
      if (baggageFilter === 'cabin' && f.checkedBaggage) return false;
      if (selectedAirlines.length > 0 && !selectedAirlines.includes(f.airlineCode)) return false;
      if (selectedTimeSlots.length > 0) {
        const matchesSlot = selectedTimeSlots.some((slotId) => {
          const slot = TIME_SLOTS.find((s) => s.id === slotId);
          return slot && f.depHour >= slot.min && f.depHour <= slot.max;
        });
        if (!matchesSlot) return false;
      }
      if (f.price > maxPrice) return false;
      return true;
    });

    return [...list].sort((a, b) => {
      if (sortBy === 'cheapest') return a.price - b.price;
      if (sortBy === 'shortest') return a.durationMins - b.durationMins;
      // best value = weighted score of price + duration + stops
      const scoreA = a.price + a.durationMins * 1.5 + a.stops * 200;
      const scoreB = b.price + b.durationMins * 1.5 + b.stops * 200;
      return scoreA - scoreB;
    });
  }, [allFlights, maxStops, baggageFilter, selectedAirlines, selectedTimeSlots, maxPrice, sortBy]);

  const cheapestFlight = useMemo(
    () => (allFlights.length ? [...allFlights].sort((a, b) => a.price - b.price)[0] : null),
    [allFlights]
  );
  const shortestFlight = useMemo(
    () => (allFlights.length ? [...allFlights].sort((a, b) => a.durationMins - b.durationMins)[0] : null),
    [allFlights]
  );

  const toggleAirline = (code) => {
    setSelectedAirlines((prev) =>
      prev.includes(code) ? prev.filter((c) => c !== code) : [...prev, code]
    );
  };

  const toggleTimeSlot = (id) => {
    setSelectedTimeSlots((prev) =>
      prev.includes(id) ? prev.filter((t) => t !== id) : [...prev, id]
    );
  };

  const resetFilters = () => {
    setMaxStops(2);
    setBaggageFilter('all');
    setSelectedAirlines([]);
    setSelectedTimeSlots([]);
    setMaxPrice(priceBounds.max);
  };

  const handleSelectFare = (flight, fare) => {
    navigate('/checkout', {
      state: {
        flight,
        fare,
        travelers: { adults, children },
      },
    });
  };

  return (
    <div className="min-h-screen bg-[#f5f7fb] text-on-surface flex flex-col">
      <Header />

      {/* Top Search Bar */}
      <div className="bg-[#0b2347] text-white pt-28 pb-6 shadow-md">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
          <div className="bg-white text-on-surface rounded-2xl p-3 sm:p-4 shadow-xl grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-12 gap-2.5 items-center">
            <div className="lg:col-span-3">
              <label className="text-[10px] uppercase font-bold text-on-surface-variant block">
                {isAr ? 'من' : 'From'}
              </label>
              <select
                value={origin}
                onChange={(e) => setOrigin(e.target.value)}
                className="w-full font-bold text-sm bg-transparent focus:outline-none"
              >
                {AIRPORTS_CATALOG.map((ap) => (
                  <option key={ap.code} value={ap.code}>
                    {ap.code} · {isAr ? ap.cityAr : ap.city}
                  </option>
                ))}
              </select>
            </div>

            <div className="lg:col-span-3">
              <label className="text-[10px] uppercase font-bold text-on-surface-variant block">
                {isAr ? 'إلى' : 'To'}
              </label>
              <select
                value={destination}
                onChange={(e) => setDestination(e.target.value)}
                className="w-full font-bold text-sm bg-transparent focus:outline-none"
              >
                {AIRPORTS_CATALOG.map((ap) => (
                  <option key={ap.code} value={ap.code}>
                    {ap.code} · {isAr ? ap.cityAr : ap.city}
                  </option>
                ))}
              </select>
            </div>

            <div className="lg:col-span-2">
              <label className="text-[10px] uppercase font-bold text-on-surface-variant block">
                {isAr ? 'المغادرة' : 'Departure'}
              </label>
              <input
                type="date"
                value={departureDate}
                onChange={(e) => setDepartureDate(e.target.value)}
                className="w-full text-xs font-bold bg-transparent focus:outline-none"
              />
            </div>

            <div className="lg:col-span-2">
              <label className="text-[10px] uppercase font-bold text-on-surface-variant block">
                {isAr ? 'الركاب والدرجة' : 'Travelers'}
              </label>
              <div className="flex items-center gap-1.5 text-xs font-bold">
                <input
                  type="number"
                  min={1}
                  max={9}
                  value={adults}
                  onChange={(e) => setAdults(Math.max(1, Number(e.target.value) || 1))}
                  className="w-10 border border-outline-variant/40 rounded px-1 py-0.5 text-center"
                />
                <span>{isAr ? 'بالغ' : 'Adt'}</span>
                <select
                  value={cabinClass}
                  onChange={(e) => setCabinClass(e.target.value)}
                  className="bg-transparent focus:outline-none truncate"
                >
                  <option value="Economy">{isAr ? 'اقتصادية' : 'Economy'}</option>
                  <option value="Business">{isAr ? 'أعمال' : 'Business'}</option>
                  <option value="First Class">{isAr ? 'أولى' : 'First'}</option>
                </select>
              </div>
            </div>

            <div className="lg:col-span-2 flex justify-end">
              <button
                type="button"
                onClick={loadFlights}
                className="w-full py-3 px-4 rounded-xl bg-primary hover:bg-primary-container text-white font-bold text-sm transition-colors flex items-center justify-center gap-1.5"
              >
                <span className="material-symbols-outlined text-lg">search</span>
                {isAr ? 'بحث' : 'Search'}
              </button>
            </div>
          </div>
        </div>
      </div>

      {/* Main Content: Sidebar Filters + Flight Results */}
      <main className="flex-1 max-w-7xl w-full mx-auto px-4 sm:px-6 lg:px-8 py-8">
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
          {/* Left Sidebar Filters */}
          <aside className="lg:col-span-3 bg-white rounded-2xl border border-outline-variant/20 p-5 shadow-sm space-y-6">
            <div className="flex items-center justify-between border-b border-outline-variant/20 pb-3">
              <div>
                <h2 className="font-manrope font-bold text-base flex items-center gap-1.5">
                  <span className="material-symbols-outlined text-lg text-primary">tune</span>
                  {isAr ? 'الفلاتر' : 'Filters'}
                </h2>
                <p className="text-xs text-on-surface-variant mt-0.5">
                  {isAr
                    ? `عرض ${filteredFlights.length} من أصل ${allFlights.length} رحلة`
                    : `${filteredFlights.length} out of ${allFlights.length} flights found`}
                </p>
              </div>
              <button
                type="button"
                onClick={resetFilters}
                className="text-xs font-bold text-primary hover:underline"
              >
                {isAr ? 'مسح' : 'Reset'}
              </button>
            </div>

            {/* Stops */}
            <div className="space-y-2.5">
              <h3 className="font-bold text-sm">{isAr ? 'التوقفات' : 'Stops'}</h3>
              {[
                { val: 0, label: isAr ? 'رحلات مباشرة فقط' : 'Direct flights only' },
                { val: 1, label: isAr ? 'توقف واحد أو أقل' : '1 stop or less' },
                { val: 2, label: isAr ? 'توقفان أو أقل' : '2 stops or less' },
              ].map((opt) => (
                <label key={opt.val} className="flex items-center gap-2 text-xs cursor-pointer">
                  <input
                    type="radio"
                    name="stops"
                    checked={maxStops === opt.val}
                    onChange={() => setMaxStops(opt.val)}
                    className="text-primary focus:ring-primary"
                  />
                  <span>{opt.label}</span>
                </label>
              ))}
            </div>

            {/* Baggage */}
            <div className="space-y-2.5 border-t border-outline-variant/20 pt-4">
              <h3 className="font-bold text-sm">{isAr ? 'الأمتعة' : 'Baggage'}</h3>
              <div className="flex flex-wrap gap-2">
                {[
                  { id: 'all', label: isAr ? 'الكل' : 'All' },
                  { id: 'checked', label: isAr ? 'تشمل حقيبة مشحونة' : 'Checked baggage included' },
                  { id: 'cabin', label: isAr ? 'حقيبة يد فقط' : 'No checked baggage' },
                ].map((b) => (
                  <button
                    key={b.id}
                    type="button"
                    onClick={() => setBaggageFilter(b.id)}
                    className={`px-3 py-1.5 rounded-full text-xs font-semibold border transition ${
                      baggageFilter === b.id
                        ? 'bg-primary text-white border-primary'
                        : 'bg-white text-on-surface border-outline-variant/40 hover:border-primary'
                    }`}
                  >
                    {b.label}
                  </button>
                ))}
              </div>
            </div>

            {/* Airlines */}
            <div className="space-y-2.5 border-t border-outline-variant/20 pt-4">
              <h3 className="font-bold text-sm">{isAr ? 'شركات الطيران' : 'Airlines'}</h3>
              <div className="space-y-2">
                {airlinesList.map((air) => (
                  <label key={air.code} className="flex items-center justify-between text-xs cursor-pointer">
                    <span className="flex items-center gap-2">
                      <input
                        type="checkbox"
                        checked={selectedAirlines.includes(air.code)}
                        onChange={() => toggleAirline(air.code)}
                        className="rounded text-primary focus:ring-primary"
                      />
                      <span
                        className="w-5 h-5 rounded-md text-white text-[10px] font-bold flex items-center justify-center"
                        style={{ backgroundColor: air.color }}
                      >
                        {air.code}
                      </span>
                      <span className="font-medium">{air.name}</span>
                    </span>
                    <span className="text-on-surface-variant">{air.count}</span>
                  </label>
                ))}
              </div>
            </div>

            {/* Departure Time */}
            <div className="space-y-2.5 border-t border-outline-variant/20 pt-4">
              <h3 className="font-bold text-sm">{isAr ? 'وقت الإقلاع' : 'Departure Time'}</h3>
              <div className="grid grid-cols-2 gap-2">
                {TIME_SLOTS.map((slot) => (
                  <button
                    key={slot.id}
                    type="button"
                    onClick={() => toggleTimeSlot(slot.id)}
                    className={`p-2 rounded-xl border text-[11px] font-semibold transition ${
                      selectedTimeSlots.includes(slot.id)
                        ? 'bg-primary/10 border-primary text-primary'
                        : 'border-outline-variant/30 text-on-surface-variant hover:border-primary/50'
                    }`}
                  >
                    {isAr ? slot.labelAr : slot.label}
                  </button>
                ))}
              </div>
            </div>

            {/* Price Range */}
            <div className="space-y-2 border-t border-outline-variant/20 pt-4">
              <div className="flex items-center justify-between text-xs font-bold">
                <span>{isAr ? 'السعر الأقصى' : 'Max Price'}</span>
                <span className="text-primary">{maxPrice.toLocaleString()} SAR</span>
              </div>
              <input
                type="range"
                min={priceBounds.min}
                max={priceBounds.max || 5000}
                value={maxPrice}
                onChange={(e) => setMaxPrice(Number(e.target.value))}
                className="w-full accent-primary"
              />
              <div className="flex justify-between text-[10px] text-on-surface-variant">
                <span>{priceBounds.min.toLocaleString()} SAR</span>
                <span>{priceBounds.max.toLocaleString()} SAR</span>
              </div>
            </div>

            {/* AM / PM Toggle */}
            <div className="flex items-center justify-between border-t border-outline-variant/20 pt-4">
              <span className="text-xs font-medium">
                {isAr ? 'عرض الوقت بنظام AM / PM' : 'Display times in AM / PM'}
              </span>
              <button
                type="button"
                onClick={() => setUseAmPm((v) => !v)}
                className={`w-11 h-6 rounded-full transition-colors p-0.5 ${
                  useAmPm ? 'bg-primary' : 'bg-gray-300'
                }`}
              >
                <div
                  className={`w-5 h-5 rounded-full bg-white shadow transition-transform ${
                    useAmPm ? 'ltr:translate-x-5 rtl:-translate-x-5' : ''
                  }`}
                />
              </button>
            </div>
          </aside>

          {/* Right Results Column */}
          <div className="lg:col-span-9 space-y-4">
            {/* Sort Bar */}
            <div className="bg-white rounded-2xl border border-outline-variant/20 p-2 grid grid-cols-3 gap-2 shadow-sm">
              {[
                {
                  id: 'cheapest',
                  title: isAr ? 'الأرخص' : 'Cheapest',
                  sub: cheapestFlight
                    ? `${cheapestFlight.price.toLocaleString()} SAR · ${formatDuration(cheapestFlight.durationMins, isAr)}`
                    : '',
                },
                {
                  id: 'best',
                  title: isAr ? 'الأفضل قيمة' : 'Best value',
                  sub: isAr ? 'توازن السعر والمدة' : 'Best balance of price & time',
                },
                {
                  id: 'shortest',
                  title: isAr ? 'الأقصر مدة' : 'Shortest',
                  sub: shortestFlight
                    ? `${shortestFlight.price.toLocaleString()} SAR · ${formatDuration(shortestFlight.durationMins, isAr)}`
                    : '',
                },
              ].map((tab) => (
                <button
                  key={tab.id}
                  type="button"
                  onClick={() => setSortBy(tab.id)}
                  className={`p-3 rounded-xl text-start transition ${
                    sortBy === tab.id
                      ? 'bg-primary/10 border border-primary/30 text-primary'
                      : 'hover:bg-surface-container-low text-on-surface'
                  }`}
                >
                  <span className="font-bold text-sm block">{tab.title}</span>
                  <span className="text-[11px] text-on-surface-variant">{tab.sub}</span>
                </button>
              ))}
            </div>

            {dataSource === 'MOCK' && (
              <div className="px-4 py-2.5 rounded-xl bg-primary/5 border border-primary/20 text-xs text-primary font-medium flex items-center justify-between">
                <span>
                  {isAr
                    ? 'عرض بيانات رحلات تجريبية متكاملة لحين تفعيل مفتاح البحث المباشر.'
                    : 'Showing curated mock flight inventory until live supplier API token is connected.'}
                </span>
                <span className="font-mono font-bold">{origin} → {destination}</span>
              </div>
            )}

            {/* Flight Cards */}
            {loading ? (
              <div className="bg-white rounded-2xl p-12 text-center border border-outline-variant/20">
                <p className="text-sm font-semibold text-on-surface-variant">
                  {isAr ? 'جاري تحميل الرحلات المتاحة...' : 'Searching available flights...'}
                </p>
              </div>
            ) : filteredFlights.length === 0 ? (
              <div className="bg-white rounded-2xl p-12 text-center border border-outline-variant/20 space-y-3">
                <span className="material-symbols-outlined text-4xl text-outline">flight_takeoff</span>
                <p className="font-bold text-base">
                  {isAr ? 'لا توجد رحلات مطابقة للفلاتر المحددة' : 'No flights match your selected filters'}
                </p>
                <button
                  type="button"
                  onClick={resetFilters}
                  className="px-5 py-2.5 rounded-xl bg-primary text-white text-xs font-bold"
                >
                  {isAr ? 'إعادة ضبط الفلاتر' : 'Reset all filters'}
                </button>
              </div>
            ) : (
              <div className="space-y-4">
                {filteredFlights.map((flight) => (
                  <div
                    key={flight.id}
                    className="bg-white rounded-2xl border border-outline-variant/20 shadow-sm hover:shadow-md transition-all overflow-hidden"
                  >
                    <div className="grid grid-cols-1 md:grid-cols-12">
                      {/* Legs Section */}
                      <div className="md:col-span-9 p-5 space-y-4">
                        <div className="flex flex-wrap items-center gap-2">
                          {cheapestFlight?.id === flight.id && (
                            <span className="px-2.5 py-0.5 rounded-md bg-emerald-50 text-emerald-700 text-[11px] font-bold">
                              {isAr ? 'الأرخص' : 'Cheapest'}
                            </span>
                          )}
                          {shortestFlight?.id === flight.id && (
                            <span className="px-2.5 py-0.5 rounded-md bg-blue-50 text-primary text-[11px] font-bold">
                              {isAr ? 'الأسرع' : 'Shortest'}
                            </span>
                          )}
                        </div>

                        {/* Departure Leg */}
                        <div className="grid grid-cols-12 items-center gap-2">
                          <div className="col-span-4 flex items-center gap-2.5">
                            <div
                              className="w-9 h-9 rounded-xl text-white font-bold text-xs flex items-center justify-center shrink-0"
                              style={{ backgroundColor: flight.airlineColor }}
                            >
                              {flight.airlineCode}
                            </div>
                            <div className="min-w-0">
                              <p className="font-bold text-sm truncate">
                                {isAr ? flight.airlineNameAr : flight.airlineName}
                              </p>
                              <p className="text-[11px] text-on-surface-variant">{flight.flightNumber}</p>
                            </div>
                          </div>

                          <div className="col-span-5 flex items-center justify-between text-center">
                            <div>
                              <p className="font-manrope font-extrabold text-base">
                                {formatTime(flight.depTime24, useAmPm)}
                              </p>
                              <p className="text-xs font-bold text-on-surface-variant">{flight.origin}</p>
                            </div>
                            <div className="px-2 flex-1">
                              <p className="text-[10px] font-semibold text-primary">
                                {flight.stops === 0
                                  ? isAr
                                    ? 'مباشر'
                                    : 'Direct'
                                  : `${flight.stops} ${isAr ? 'توقف' : 'Stop'}`}
                              </p>
                              <div className="h-px bg-outline-variant/50 my-1 relative" />
                              <p className="text-[10px] text-on-surface-variant">
                                {formatDuration(flight.durationMins, isAr)}
                              </p>
                            </div>
                            <div>
                              <p className="font-manrope font-extrabold text-base">
                                {formatTime(flight.arrTime24, useAmPm)}
                                {flight.arrDayOffset > 0 && (
                                  <sup className="text-[10px] text-rose-500 ml-0.5">+{flight.arrDayOffset}</sup>
                                )}
                              </p>
                              <p className="text-xs font-bold text-on-surface-variant">{flight.destination}</p>
                            </div>
                          </div>

                          <div className="col-span-3 flex items-center justify-end gap-1 text-xs text-on-surface-variant">
                            <span className="material-symbols-outlined text-base text-primary">luggage</span>
                            <span>
                              {flight.checkedBaggage
                                ? isAr
                                  ? `${flight.checkedKg} كجم`
                                  : 'Checked baggage'
                                : isAr
                                ? 'حقيبة يد'
                                : 'Cabin baggage'}
                            </span>
                          </div>
                        </div>

                        {/* Return Leg */}
                        {flight.returnLeg && (
                          <div className="grid grid-cols-12 items-center gap-2 pt-3 border-t border-outline-variant/15">
                            <div className="col-span-4 flex items-center gap-2.5">
                              <div
                                className="w-9 h-9 rounded-xl text-white font-bold text-xs flex items-center justify-center shrink-0 opacity-85"
                                style={{ backgroundColor: flight.airlineColor }}
                              >
                                {flight.airlineCode}
                              </div>
                              <div className="min-w-0">
                                <p className="font-bold text-sm truncate">
                                  {isAr ? flight.airlineNameAr : flight.airlineName}
                                </p>
                                <p className="text-[11px] text-on-surface-variant">{isAr ? 'رحلة العودة' : 'Return'}</p>
                              </div>
                            </div>

                            <div className="col-span-5 flex items-center justify-between text-center">
                              <div>
                                <p className="font-manrope font-extrabold text-base">
                                  {formatTime(flight.returnLeg.depTime24, useAmPm)}
                                </p>
                                <p className="text-xs font-bold text-on-surface-variant">
                                  {flight.returnLeg.origin}
                                </p>
                              </div>
                              <div className="px-2 flex-1">
                                <p className="text-[10px] font-semibold text-primary">
                                  {flight.returnLeg.stops === 0
                                    ? isAr
                                      ? 'مباشر'
                                      : 'Direct'
                                    : `${flight.returnLeg.stops} ${isAr ? 'توقف' : 'Stop'}`}
                                </p>
                                <div className="h-px bg-outline-variant/50 my-1" />
                                <p className="text-[10px] text-on-surface-variant">
                                  {formatDuration(flight.returnLeg.durationMins, isAr)}
                                </p>
                              </div>
                              <div>
                                <p className="font-manrope font-extrabold text-base">
                                  {formatTime(flight.returnLeg.arrTime24, useAmPm)}
                                </p>
                                <p className="text-xs font-bold text-on-surface-variant">
                                  {flight.returnLeg.destination}
                                </p>
                              </div>
                            </div>

                            <div className="col-span-3 flex items-center justify-end gap-1 text-xs text-on-surface-variant">
                              <span className="material-symbols-outlined text-base text-primary">luggage</span>
                              <span>{flight.checkedBaggage ? (isAr ? 'أمتعة مشمولة' : 'Checked baggage') : isAr ? 'حقيبة يد' : 'Cabin baggage'}</span>
                            </div>
                          </div>
                        )}
                      </div>

                      {/* Price & Select Column */}
                      <div className="md:col-span-3 bg-surface-container-low/60 border-t md:border-t-0 ltr:md:border-l rtl:md:border-r border-outline-variant/20 p-5 flex flex-col items-center justify-center text-center gap-2.5">
                        <span className="text-[11px] text-on-surface-variant">
                          {tripType === 'round' ? (isAr ? 'ذهاب وعودة' : 'Round-trip') : isAr ? 'ذهاب فقط' : 'One-way'}
                        </span>
                        <div className="font-manrope text-2xl font-extrabold text-on-surface">
                          {flight.price.toLocaleString()} <span className="text-sm font-bold">{flight.currency}</span>
                        </div>
                        {flight.seatsLeft <= 4 && (
                          <span className="text-[11px] font-semibold text-rose-600">
                            {isAr ? `متبقي ${flight.seatsLeft} مقاعد بهذا السعر` : `${flight.seatsLeft} seats left at this price`}
                          </span>
                        )}
                        <button
                          type="button"
                          onClick={() => setFareModalFlight(flight)}
                          className="w-full py-2.5 px-4 rounded-xl bg-primary hover:bg-primary-container text-white font-bold text-sm transition-colors shadow-sm"
                        >
                          {isAr ? 'اختر الرحلة' : 'Select Flight'}
                        </button>
                        <button
                          type="button"
                          onClick={() => setDetailsModalFlight(flight)}
                          className="text-xs font-semibold text-primary hover:underline"
                        >
                          {isAr ? 'تفاصيل الرحلة' : 'Flight details'}
                        </button>
                      </div>
                    </div>
                  </div>
                ))}
              </div>
            )}
          </div>
        </div>
      </main>

      {/* Select Fare Type Modal */}
      {fareModalFlight && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 backdrop-blur-sm p-4">
          <div className="bg-white rounded-3xl max-w-2xl w-full p-6 shadow-2xl space-y-5">
            <div className="flex items-center justify-between border-b border-outline-variant/20 pb-3">
              <h3 className="font-manrope text-xl font-bold">
                {isAr ? 'اختر فئة التذكرة' : 'Select fare type'}
              </h3>
              <button
                type="button"
                onClick={() => setFareModalFlight(null)}
                className="p-1.5 rounded-full hover:bg-surface-container"
              >
                <span className="material-symbols-outlined">close</span>
              </button>
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
              {fareModalFlight.fareOptions.map((fare) => (
                <div
                  key={fare.id}
                  className="border border-outline-variant/30 rounded-2xl p-5 flex flex-col justify-between space-y-4 hover:border-primary transition"
                >
                  <div className="space-y-3">
                    <div className="flex items-baseline justify-between">
                      <span className="font-bold text-base text-on-surface">
                        {isAr ? fare.nameAr : fare.name}
                      </span>
                      <span className="font-manrope font-extrabold text-lg text-primary">
                        + {fare.priceAdd.toLocaleString()} SAR
                      </span>
                    </div>
                    <div className="space-y-2 text-xs text-on-surface-variant">
                      <p className="flex items-center gap-2">
                        <span className="material-symbols-outlined text-base text-primary">work</span>
                        {isAr ? `حقيبة مقصورة: ${fare.cabinKg} كجم` : `Cabin baggage: ${fare.cabinKg} kg`}
                      </p>
                      <p className="flex items-center gap-2">
                        <span className="material-symbols-outlined text-base text-primary">luggage</span>
                        {fare.checkedKg > 0
                          ? isAr
                            ? `حقيبة مشحونة: ${fare.checkedKg} كجم`
                            : `Checked baggage: ${fare.checkedKg} kg`
                          : isAr
                          ? 'بدون حقيبة مشحونة'
                          : 'No checked baggage'}
                      </p>
                      <p className="flex items-center gap-2">
                        <span className="material-symbols-outlined text-base text-primary">event_repeat</span>
                        {isAr ? fare.changeableAr : fare.changeable}
                      </p>
                    </div>
                  </div>
                  <button
                    type="button"
                    onClick={() => handleSelectFare(fareModalFlight, fare)}
                    className="w-full py-2.5 rounded-xl bg-primary hover:bg-primary-container text-white font-bold text-sm transition"
                  >
                    {isAr
                      ? `اختر (${(fareModalFlight.price + fare.priceAdd).toLocaleString()} ر.س)`
                      : `Select (${(fareModalFlight.price + fare.priceAdd).toLocaleString()} SAR)`}
                  </button>
                </div>
              ))}
            </div>
          </div>
        </div>
      )}

      {/* Flight Details Modal */}
      {detailsModalFlight && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 backdrop-blur-sm p-4">
          <div className="bg-white rounded-3xl max-w-md w-full p-6 shadow-2xl space-y-4">
            <div className="flex items-center justify-between">
              <h3 className="font-manrope text-lg font-bold">
                {isAr ? 'تفاصيل الرحلة' : 'Flight details'}
              </h3>
              <button
                type="button"
                onClick={() => setDetailsModalFlight(null)}
                className="p-1 rounded-full hover:bg-surface-container"
              >
                <span className="material-symbols-outlined">close</span>
              </button>
            </div>
            <div className="bg-surface-container-low rounded-2xl p-4 text-sm space-y-2">
              <p className="font-bold">
                {isAr ? detailsModalFlight.airlineNameAr : detailsModalFlight.airlineName} ·{' '}
                {detailsModalFlight.flightNumber}
              </p>
              <p>
                {detailsModalFlight.origin} ({formatTime(detailsModalFlight.depTime24, useAmPm)}) →{' '}
                {detailsModalFlight.destination} ({formatTime(detailsModalFlight.arrTime24, useAmPm)})
              </p>
              <p className="text-xs text-on-surface-variant">
                {isAr ? 'المدة:' : 'Duration:'} {formatDuration(detailsModalFlight.durationMins, isAr)}
              </p>
            </div>
            <button
              type="button"
              onClick={() => {
                const f = detailsModalFlight;
                setDetailsModalFlight(null);
                setFareModalFlight(f);
              }}
              className="w-full py-3 rounded-xl bg-primary text-white font-bold text-sm"
            >
              {isAr ? 'اختر هذه الرحلة' : 'Choose this flight'}
            </button>
          </div>
        </div>
      )}

      <Footer />
    </div>
  );
}
