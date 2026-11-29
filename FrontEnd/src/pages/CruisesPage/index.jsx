import React, { useState } from 'react';
import { Link } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import Header from '../../components/layout/Header';
import Footer from '../../components/layout/Footer';
import apiClient from '../../services/api';
import { ENDPOINTS } from '../../services/endpoints';

const CRUISE_COLLECTIONS = [
  {
    id: 'col-school',
    title: 'School Break Calls for the Sea',
    titleAr: 'إجازة المدارس تنادي للبحر',
    sub: '7-Night Gulf & Red Sea Voyages',
    subAr: 'رحلات 7 ليالٍ بالخليج والبحر الأحمر',
    regionFilter: 'GCC',
    image: 'https://images.unsplash.com/photo-1548574505-5e239809ee19?auto=format&fit=crop&w=800&q=80',
  },
  {
    id: 'col-yacht',
    title: 'Private Red Sea Yacht Charters',
    titleAr: 'يخوت خاصة في البحر الأحمر',
    sub: 'Hurghada • Jeddah • Sharm',
    subAr: 'الغردقة • جدة • شرم الشيخ',
    regionFilter: 'Red Sea',
    image: 'https://images.unsplash.com/photo-1567899378494-47b22a2ae96a?auto=format&fit=crop&w=800&q=80',
  },
  {
    id: 'col-med',
    title: 'Mediterranean & Greek Isles',
    titleAr: 'البحر المتوسط والجزر اليونانية',
    sub: 'Istanbul • Athens • Santorini',
    subAr: 'إسطنبول • أثينا • سانتوريني',
    regionFilter: 'Mediterranean',
    image: 'https://images.unsplash.com/photo-1599640842225-85d111c60e6b?auto=format&fit=crop&w=800&q=80',
  },
  {
    id: 'col-family',
    title: 'All-Inclusive Family Suites',
    titleAr: 'أجنحة عائلية شاملة الوجبات',
    sub: 'Kids Sail Free on Select Dates',
    subAr: 'إبحار مجاني للأطفال في مواعيد مختارة',
    regionFilter: 'all',
    image: 'https://images.unsplash.com/photo-1580541832626-2a7131ee809f?auto=format&fit=crop&w=800&q=80',
  },
];

const DEPARTURE_PORTS = [
  {
    name: 'Dubai Port',
    nameAr: 'ميناء دبي',
    region: 'GCC',
    sailings: '24 Sailings',
    sailingsAr: '24 رحلة بحرية',
    image: 'https://images.unsplash.com/photo-1512453979798-5ea266f8880c?auto=format&fit=crop&w=700&q=80',
  },
  {
    name: 'Jeddah Port',
    nameAr: 'ميناء جدة',
    region: 'Red Sea',
    sailings: '18 Sailings',
    sailingsAr: '18 رحلة بحرية',
    image: 'https://images.unsplash.com/photo-1578895101408-1a36b834405b?auto=format&fit=crop&w=700&q=80',
  },
  {
    name: 'Doha Port',
    nameAr: 'ميناء الدوحة',
    region: 'GCC',
    sailings: '15 Sailings',
    sailingsAr: '15 رحلة بحرية',
    image: 'https://images.unsplash.com/photo-1559564484-e48b3e040ff4?auto=format&fit=crop&w=700&q=80',
  },
  {
    name: 'Istanbul Port',
    nameAr: 'ميناء إسطنبول',
    region: 'Mediterranean',
    sailings: '20 Sailings',
    sailingsAr: '20 رحلة بحرية',
    image: 'https://images.unsplash.com/photo-1524231757912-21f4fe3a7200?auto=format&fit=crop&w=700&q=80',
  },
];

const CRUISE_CATALOG = [
  {
    id: 'crs-arabian-gulf',
    title: '7-Night Arabian Gulf Discovery',
    titleAr: 'رحلة بحرية 7 ليالٍ في الخليج العربي',
    region: 'GCC',
    departurePort: 'Dubai / Doha / Abu Dhabi',
    departurePortAr: 'دبي / الدوحة / أبوظبي',
    nights: 7,
    price: 3450,
    currency: 'SAR',
    ship: 'Layla Seas Explorer',
    cabinType: 'Balcony Ocean Suite',
    cabinTypeAr: 'جناح شرفة مطل على البحر',
    rating: 4.9,
    image: 'https://images.unsplash.com/photo-1548574505-5e239809ee19?auto=format&fit=crop&w=900&q=80',
  },
  {
    id: 'crs-red-sea',
    title: '4-Night Red Sea & Hurghada Yacht Escape',
    titleAr: 'رحلة يخت 4 ليالٍ في البحر الأحمر والغردقة',
    region: 'Red Sea',
    departurePort: 'Jeddah / Hurghada',
    departurePortAr: 'جدة / الغردقة',
    nights: 4,
    price: 2190,
    currency: 'SAR',
    ship: 'Coral Crown Yacht',
    cabinType: 'Deluxe Sea View Cabin',
    cabinTypeAr: 'كابينة ديلوكس بإطلالة بحرية',
    rating: 4.8,
    image: 'https://images.unsplash.com/photo-1567899378494-47b22a2ae96a?auto=format&fit=crop&w=900&q=80',
  },
  {
    id: 'crs-mediterranean',
    title: '5-Night Istanbul & Aegean Islands',
    titleAr: '5 ليالٍ إسطنبول وجزر بحر إيجه',
    region: 'Mediterranean',
    departurePort: 'Istanbul',
    departurePortAr: 'إسطنبول',
    nights: 5,
    price: 2890,
    currency: 'SAR',
    ship: 'Aegean Pearl',
    cabinType: 'Oceanview Stateroom',
    cabinTypeAr: 'غرفة بحرية فاخرة',
    rating: 4.9,
    image: 'https://images.unsplash.com/photo-1599640842225-85d111c60e6b?auto=format&fit=crop&w=900&q=80',
  },
];

export default function CruisesPage() {
  const { i18n } = useTranslation();
  const isAr = (i18n.language || 'en').startsWith('ar');

  const [regionFilter, setRegionFilter] = useState('all');
  const [searchPort, setSearchPort] = useState('');
  const [nightsFilter, setNightsFilter] = useState('all');
  const [cruises, setCruises] = useState(CRUISE_CATALOG);
  const [selectedCruise, setSelectedCruise] = useState(null);
  const [selectedCabin, setSelectedCabin] = useState('oceanview');
  const [reserved, setReserved] = useState(false);

  const applySearch = (regionVal, portVal, nightsVal) => {
    apiClient
      .get(ENDPOINTS.DISCOVERY.CRUISES, {
        params: regionVal && regionVal !== 'all' ? { region: regionVal } : {},
      })
      .then((res) => {
        const list = Array.isArray(res) && res.length > 0 ? res : CRUISE_CATALOG;
        const merged = list.map((item) => ({
          ...(CRUISE_CATALOG.find((c) => c.id === item.id) || {}),
          ...item,
        }));
        setCruises(filterCruises(merged, regionVal, portVal, nightsVal));
      })
      .catch(() => {
        setCruises(filterCruises(CRUISE_CATALOG, regionVal, portVal, nightsVal));
      });
  };

  const filterCruises = (list, regionVal, portVal, nightsVal) => {
    return list.filter((c) => {
      if (regionVal && regionVal !== 'all' && c.region !== regionVal) return false;
      if (portVal && portVal.trim()) {
        const q = portVal.trim().toLowerCase();
        const hay = `${c.title} ${c.titleAr} ${c.departurePort} ${c.departurePortAr} ${c.ship}`.toLowerCase();
        if (!hay.includes(q)) return false;
      }
      if (nightsVal === 'short' && c.nights > 5) return false;
      if (nightsVal === 'long' && c.nights <= 5) return false;
      return true;
    });
  };

  const handleSubmit = (e) => {
    e.preventDefault();
    applySearch(regionFilter, searchPort, nightsFilter);
    setTimeout(() => {
      document.getElementById('cruise-results')?.scrollIntoView({ behavior: 'smooth' });
    }, 60);
  };

  const regions = [
    { id: 'all', en: 'All Voyages', ar: 'كل الرحلات' },
    { id: 'GCC', en: 'Arabian Gulf', ar: 'الخليج العربي' },
    { id: 'Red Sea', en: 'Red Sea', ar: 'البحر الأحمر' },
    { id: 'Mediterranean', en: 'Mediterranean', ar: 'البحر المتوسط' },
  ];

  const cabinUpgrades = [
    { id: 'interior', en: 'Interior Classic (+0 SAR)', ar: 'كابينة داخلية (+0 ر.س)', extra: 0 },
    { id: 'oceanview', en: 'Oceanview Balcony (+450 SAR)', ar: 'شرفة مطلة على البحر (+450 ر.س)', extra: 450 },
    { id: 'suite', en: 'Royal Yacht Suite (+1,200 SAR)', ar: 'جناح يخت ملكي (+1,200 ر.س)', extra: 1200 },
  ];

  const extraCost = cabinUpgrades.find((c) => c.id === selectedCabin)?.extra || 0;

  return (
    <div className="min-h-screen bg-surface text-on-surface flex flex-col">
      <Header />

      {/* 1. Hero Search Banner */}
      <section className="relative pt-28 pb-16 lg:pt-36 lg:pb-24 overflow-hidden bg-gradient-to-br from-[#0b2347] via-[#13386b] to-[#1a4b8c] text-white">
        <div
          className="absolute inset-0 opacity-30 bg-cover bg-center pointer-events-none"
          style={{
            backgroundImage:
              "url('https://images.unsplash.com/photo-1548574505-5e239809ee19?auto=format&fit=crop&w=1600&q=80')",
          }}
        />
        <div className="absolute inset-0 bg-gradient-to-t from-[#0b2347]/80 via-[#0b2347]/35 to-transparent pointer-events-none" />

        <div className="relative z-10 max-w-6xl mx-auto px-4 sm:px-6 lg:px-8">
          <div className="max-w-3xl mb-8">
            <span className="inline-flex items-center gap-2 px-3.5 py-1.5 rounded-full bg-white/10 border border-white/20 text-xs font-semibold mb-4">
              <span className="material-symbols-outlined text-[16px] text-tertiary-fixed">
                directions_boat
              </span>
              {isAr ? 'كروزات الخليج والبحر الأحمر والمتوسط' : 'Arabian Gulf, Red Sea & Mediterranean Cruises'}
            </span>
            <h1 className="font-manrope text-3xl sm:text-4xl lg:text-5xl font-extrabold tracking-tight leading-tight">
              {isAr ? 'أبحر في رحلة لا تُنسى مع ليلى تريب' : 'Set Sail on Luxury Cruises & Private Yachts'}
            </h1>
            <p className="mt-3 text-white/85 text-sm sm:text-lg">
              {isAr
                ? 'أجنحة بحرية فاخرة، مطاعم عالمية، وتوقفات في أجمل الجزر والموانئ.'
                : 'All-inclusive ocean suites, world-class dining, and curated island stops.'}
            </p>
          </div>

          <form
            onSubmit={handleSubmit}
            className="bg-white text-on-surface rounded-2xl p-3 sm:p-4 shadow-2xl grid grid-cols-1 md:grid-cols-12 gap-3 items-end"
          >
            <div className="md:col-span-5">
              <label className="block text-[11px] font-bold uppercase tracking-wider text-on-surface-variant mb-1">
                {isAr ? 'ميناء المغادرة أو الوجهة' : 'Departure Port or Destination'}
              </label>
              <input
                type="text"
                value={searchPort}
                onChange={(e) => setSearchPort(e.target.value)}
                placeholder={isAr ? 'مثال: دبي، جدة، الدوحة، إسطنبول...' : 'e.g. Dubai, Jeddah, Doha, Istanbul...'}
                className="w-full px-4 py-3 rounded-xl border border-outline-variant/50 bg-surface text-sm font-medium focus:outline-none focus:border-primary"
              />
            </div>

            <div className="md:col-span-3">
              <label className="block text-[11px] font-bold uppercase tracking-wider text-on-surface-variant mb-1">
                {isAr ? 'المنطقة البحرية' : 'Cruise Region'}
              </label>
              <select
                value={regionFilter}
                onChange={(e) => setRegionFilter(e.target.value)}
                className="w-full px-3 py-3 rounded-xl border border-outline-variant/50 bg-surface text-sm font-medium focus:outline-none focus:border-primary"
              >
                {regions.map((r) => (
                  <option key={r.id} value={r.id}>
                    {isAr ? r.ar : r.en}
                  </option>
                ))}
              </select>
            </div>

            <div className="md:col-span-2">
              <label className="block text-[11px] font-bold uppercase tracking-wider text-on-surface-variant mb-1">
                {isAr ? 'مدة الرحلة' : 'Duration'}
              </label>
              <select
                value={nightsFilter}
                onChange={(e) => setNightsFilter(e.target.value)}
                className="w-full px-3 py-3 rounded-xl border border-outline-variant/50 bg-surface text-sm font-medium focus:outline-none focus:border-primary"
              >
                <option value="all">{isAr ? 'كل المدد' : 'Any Length'}</option>
                <option value="short">{isAr ? '3–5 ليالٍ' : '3–5 Nights'}</option>
                <option value="long">{isAr ? '6+ ليالٍ' : '6+ Nights'}</option>
              </select>
            </div>

            <div className="md:col-span-2">
              <button
                type="submit"
                className="w-full py-3 px-5 rounded-xl bg-primary hover:bg-primary-container text-white font-bold text-sm shadow-lg shadow-primary/25 transition-all flex items-center justify-center gap-2"
              >
                <span className="material-symbols-outlined text-[18px]">search</span>
                {isAr ? 'ابحث' : 'Search'}
              </button>
            </div>
          </form>
        </div>
      </section>

      <main className="flex-1 max-w-7xl w-full mx-auto px-4 sm:px-6 lg:px-8 py-12 space-y-16">
        {/* 2. Curated Cruise Collections */}
        <section>
          <h2 className="font-manrope text-2xl font-extrabold text-on-surface mb-6">
            {isAr ? 'رحلات بحرية مصممة لعطلتك' : 'Curated voyages for every getaway'}
          </h2>
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-5">
            {CRUISE_COLLECTIONS.map((col) => (
              <button
                key={col.id}
                type="button"
                onClick={() => {
                  setRegionFilter(col.regionFilter);
                  applySearch(col.regionFilter, '', nightsFilter);
                  document.getElementById('cruise-results')?.scrollIntoView({ behavior: 'smooth' });
                }}
                className="group relative h-72 rounded-2xl overflow-hidden text-start shadow-sm hover:shadow-xl transition-all"
              >
                <img
                  src={col.image}
                  alt={isAr ? col.titleAr : col.title}
                  className="w-full h-full object-cover group-hover:scale-105 transition-transform duration-500"
                />
                <div className="absolute inset-0 bg-gradient-to-t from-black/80 via-black/20 to-transparent" />
                <div className="absolute bottom-4 inset-x-4 text-white">
                  <h3 className="font-manrope font-bold text-base leading-snug">
                    {isAr ? col.titleAr : col.title}
                  </h3>
                  <p className="text-xs text-white/80 mt-1">{isAr ? col.subAr : col.sub}</p>
                </div>
              </button>
            ))}
          </div>
        </section>

        {/* 3. Top Departure Ports */}
        <section>
          <h2 className="font-manrope text-2xl font-extrabold text-on-surface mb-6">
            {isAr ? 'أشهر موانئ الانطلاق' : 'Sail from top regional ports'}
          </h2>
          <div className="grid grid-cols-2 lg:grid-cols-4 gap-5">
            {DEPARTURE_PORTS.map((port) => (
              <button
                key={port.name}
                type="button"
                onClick={() => {
                  setRegionFilter(port.region);
                  applySearch(port.region, '', 'all');
                  document.getElementById('cruise-results')?.scrollIntoView({ behavior: 'smooth' });
                }}
                className="group relative h-60 rounded-2xl overflow-hidden text-start shadow-sm hover:shadow-xl transition-all"
              >
                <img
                  src={port.image}
                  alt={isAr ? port.nameAr : port.name}
                  className="w-full h-full object-cover group-hover:scale-105 transition-transform duration-500"
                />
                <div className="absolute inset-0 bg-gradient-to-t from-black/80 via-transparent to-transparent" />
                <div className="absolute bottom-4 inset-x-4 text-white">
                  <div className="font-manrope font-bold text-lg">
                    {isAr ? port.nameAr : port.name}
                  </div>
                  <div className="text-xs text-white/80">
                    {isAr ? port.sailingsAr : port.sailings}
                  </div>
                </div>
              </button>
            ))}
          </div>
        </section>

        {/* 4. Recommended Cruises */}
        <section id="cruise-results">
          <div className="flex flex-col sm:flex-row sm:items-end justify-between gap-4 mb-6">
            <h2 className="font-manrope text-2xl font-extrabold text-on-surface">
              {isAr ? 'الرحلات البحرية المتاحة' : 'Recommended Cruises & Yachts'}
            </h2>
            <div className="flex flex-wrap gap-2">
              {regions.map((r) => (
                <button
                  key={r.id}
                  type="button"
                  onClick={() => {
                    setRegionFilter(r.id);
                    applySearch(r.id, searchPort, nightsFilter);
                  }}
                  className={`px-3.5 py-1.5 rounded-full text-xs font-semibold border transition-colors ${
                    regionFilter === r.id
                      ? 'bg-primary text-white border-primary'
                      : 'bg-white text-on-surface-variant border-outline-variant/50 hover:border-primary'
                  }`}
                >
                  {isAr ? r.ar : r.en}
                </button>
              ))}
            </div>
          </div>

          <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
            {cruises.map((cruise) => (
              <div
                key={cruise.id}
                className="bg-white rounded-2xl border border-outline-variant/30 shadow-sm hover:shadow-xl transition-all overflow-hidden flex flex-col"
              >
                <div className="h-52 relative bg-surface-container">
                  <img
                    src={cruise.image}
                    alt={isAr ? cruise.titleAr : cruise.title}
                    className="w-full h-full object-cover"
                  />
                  <span className="absolute top-3 ltr:left-3 rtl:right-3 px-2.5 py-1 rounded-lg bg-black/65 text-white text-[11px] font-bold">
                    {cruise.nights} {isAr ? 'ليالٍ' : 'Nights'}
                  </span>
                  <span className="absolute top-3 ltr:right-3 rtl:left-3 px-2 py-1 rounded-lg bg-white/95 text-on-surface text-[11px] font-bold">
                    ★ {cruise.rating || 4.9}
                  </span>
                </div>
                <div className="p-5 flex-1 flex flex-col justify-between">
                  <div>
                    <div className="text-xs font-bold text-primary mb-1">
                      {cruise.ship} • {isAr ? cruise.departurePortAr : cruise.departurePort}
                    </div>
                    <h3 className="font-manrope text-lg font-bold text-on-surface">
                      {isAr ? cruise.titleAr : cruise.title}
                    </h3>
                    <p className="text-xs text-on-surface-variant mt-2">
                      {isAr ? cruise.cabinTypeAr : cruise.cabinType} •{' '}
                      {isAr ? 'إقامة شاملة الوجبات' : 'Full Board Included'}
                    </p>
                  </div>

                  <div className="mt-5 pt-4 border-t border-outline-variant/25 flex items-center justify-between">
                    <div>
                      <span className="text-[11px] text-on-surface-variant block">
                        {isAr ? 'تبدأ من' : 'From'}
                      </span>
                      <span className="font-manrope font-extrabold text-xl text-primary">
                        {cruise.price} {cruise.currency}
                      </span>
                    </div>
                    <button
                      type="button"
                      onClick={() => {
                        setSelectedCruise(cruise);
                        setSelectedCabin('oceanview');
                        setReserved(false);
                      }}
                      className="px-4 py-2.5 rounded-xl bg-primary hover:bg-primary-container text-white text-xs font-bold"
                    >
                      {isAr ? 'اختر الكابينة' : 'Select Cabin'}
                    </button>
                  </div>
                </div>
              </div>
            ))}
          </div>
        </section>

        {/* 5. Bottom Link Directory */}
        <section className="pt-8 border-t border-outline-variant/30 flex flex-wrap justify-between items-center gap-4 text-xs">
          <div className="text-on-surface-variant">
            {isAr
              ? 'جميع الرحلات البحرية تشمل الضرائب والرسوم الملاحية.'
              : 'All cruise fares include port taxes and full-board dining.'}
          </div>
          <Link to="/packages" className="text-primary font-semibold hover:underline">
            {isAr ? 'استكشف باقات الطيران والفنادق ←' : 'Explore Flight + Hotel Packages →'}
          </Link>
        </section>
      </main>

      {/* Cabin Selection Modal */}
      {selectedCruise && (
        <div className="fixed inset-0 z-50 bg-black/50 backdrop-blur-sm flex items-center justify-center p-4">
          <div className="bg-white rounded-2xl max-w-md w-full p-6 shadow-2xl">
            <div className="flex items-center justify-between mb-3">
              <h3 className="font-manrope text-lg font-bold">
                {isAr ? selectedCruise.titleAr : selectedCruise.title}
              </h3>
              <button
                type="button"
                onClick={() => setSelectedCruise(null)}
                className="p-1 rounded-lg hover:bg-surface-container"
              >
                <span className="material-symbols-outlined">close</span>
              </button>
            </div>
            <p className="text-xs text-on-surface-variant mb-4">
              {selectedCruise.ship} • {selectedCruise.nights} {isAr ? 'ليالٍ' : 'Nights'}
            </p>

            <div className="space-y-2 mb-4">
              <label className="block text-xs font-bold text-on-surface-variant">
                {isAr ? 'اختر فئة الكابينة' : 'Select Cabin Class'}
              </label>
              {cabinUpgrades.map((cab) => (
                <label
                  key={cab.id}
                  className={`flex items-center gap-2.5 p-3 rounded-xl border cursor-pointer text-xs font-semibold ${
                    selectedCabin === cab.id
                      ? 'border-primary bg-primary/5 text-primary'
                      : 'border-outline-variant/50'
                  }`}
                >
                  <input
                    type="radio"
                    name="cabin"
                    checked={selectedCabin === cab.id}
                    onChange={() => setSelectedCabin(cab.id)}
                  />
                  {isAr ? cab.ar : cab.en}
                </label>
              ))}
            </div>

            <div className="p-4 rounded-xl bg-surface-container-low flex justify-between items-center mb-4">
              <span className="text-sm font-semibold">{isAr ? 'الإجمالي' : 'Total Cabin Rate'}</span>
              <span className="font-manrope font-extrabold text-primary text-lg">
                {Number(selectedCruise.price) + extraCost} {selectedCruise.currency}
              </span>
            </div>

            {reserved && (
              <div className="p-3 rounded-xl bg-emerald-50 text-emerald-700 text-xs font-bold text-center mb-3">
                {isAr ? 'تم تسجيل طلب الكابينة بنجاح ✓' : 'Cabin request saved ✓'}
              </div>
            )}

            <button
              type="button"
              onClick={() => setReserved(true)}
              className="w-full py-3 rounded-xl bg-primary hover:bg-primary-container text-white font-bold text-sm"
            >
              {reserved
                ? isAr
                  ? 'تم الحجز ✓'
                  : 'Reserved ✓'
                : isAr
                ? 'تأكيد اختيار الكابينة'
                : 'Confirm Cabin Selection'}
            </button>
          </div>
        </div>
      )}

      <Footer />
    </div>
  );
}
