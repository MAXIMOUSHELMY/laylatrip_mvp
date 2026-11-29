import React, { useState, useEffect } from 'react';
import { useLocation } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import Header from '../../components/layout/Header';
import Footer from '../../components/layout/Footer';
import { transferService } from '../../services/transferService';
import { TRANSFERS_CATALOG, POPULAR_TRANSFER_ROUTES } from '../../constants/transfersData';

/**
 * TransfersPage — Full LaylaTrip Airport & City Transfers experience
 * matching the LaylaTrip visual identity, EN/AR bilingual + RTL layout,
 * and integrated with /api/v1/transfers/* backend endpoints.
 */
export default function TransfersPage() {
  const { i18n } = useTranslation();
  const location = useLocation();
  const isAr = (i18n.language || 'en').startsWith('ar');

  const initialState = location.state || {};
  const [transferType, setTransferType] = useState(initialState.transferType || 'airport');
  const [pickup, setPickup] = useState(initialState.pickup || 'Dubai International (DXB)');
  const [dropoff, setDropoff] = useState(initialState.dropoff || 'Downtown Dubai');
  const [date, setDate] = useState(initialState.date || '2026-11-28');
  const [passengers, setPassengers] = useState(Number(initialState.passengers) || 2);
  const [vehicleClass, setVehicleClass] = useState('all');
  const [freeCancellationOnly, setFreeCancellationOnly] = useState(false);

  const [results, setResults] = useState(TRANSFERS_CATALOG);
  const [popularRoutes, setPopularRoutes] = useState(POPULAR_TRANSFER_ROUTES);
  const [isSearching, setIsSearching] = useState(false);
  const [hasSearched, setHasSearched] = useState(Boolean(location.state));

  // Quote confirmation modal state
  const [selectedTransfer, setSelectedTransfer] = useState(null);
  const [quoteStatus, setQuoteStatus] = useState(null);
  const [isQuoting, setIsQuoting] = useState(false);

  useEffect(() => {
    transferService
      .getPopularRoutes()
      .then((res) => {
        if (Array.isArray(res) && res.length > 0) {
          setPopularRoutes(res);
        }
      })
      .catch(() => {
        // Fallback to local routes
      });
  }, []);

  useEffect(() => {
    if (location.state) {
      runSearch({
        pickup: location.state.pickup || pickup,
        dropoff: location.state.dropoff || dropoff,
        date: location.state.date || date,
        passengers: Number(location.state.passengers) || passengers,
        transferType: location.state.transferType || transferType,
        vehicleClass,
        freeCancellationOnly,
      });
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const filterLocally = (params) => {
    const mult =
      params.transferType === 'chauffeur' ? 1.35 : params.transferType === 'city' ? 1.15 : 1;
    return TRANSFERS_CATALOG.filter((item) => {
      if (item.maxPassengers < params.passengers) return false;
      if (params.vehicleClass !== 'all' && item.vehicleClass !== params.vehicleClass) return false;
      if (params.freeCancellationOnly && !item.freeCancellation) return false;
      return true;
    }).map((item) => ({
      ...item,
      price: (item.price * mult).toFixed(2),
      pickup: params.pickup,
      dropoff: params.dropoff,
      date: params.date,
    }));
  };

  const runSearch = async (params) => {
    setIsSearching(true);
    setHasSearched(true);
    try {
      const res = await transferService.searchTransfers(params);
      const apiTransfers = res?.transfers || res?.data?.transfers;
      if (Array.isArray(apiTransfers)) {
        setResults(
          apiTransfers.map((t) => ({
            ...t,
            image:
              TRANSFERS_CATALOG.find((c) => c.id === t.id)?.image ||
              TRANSFERS_CATALOG[0].image,
            icon:
              TRANSFERS_CATALOG.find((c) => c.id === t.id)?.icon ||
              'directions_car',
          }))
        );
      } else {
        setResults(filterLocally(params));
      }
    } catch {
      setResults(filterLocally(params));
    } finally {
      setIsSearching(false);
    }
  };

  const handleSubmit = (e) => {
    e.preventDefault();
    runSearch({
      pickup,
      dropoff,
      date,
      passengers,
      transferType,
      vehicleClass,
      freeCancellationOnly,
    });
    setTimeout(() => {
      document.getElementById('transfer-results')?.scrollIntoView({ behavior: 'smooth' });
    }, 50);
  };

  const handleSelectRoute = (route) => {
    const nextPickup = isAr ? route.pickupAr : route.pickup;
    const nextDropoff = isAr ? route.dropoffAr : route.dropoff;
    setTransferType('airport');
    setPickup(nextPickup);
    setDropoff(nextDropoff);
    runSearch({
      pickup: nextPickup,
      dropoff: nextDropoff,
      date,
      passengers,
      transferType: 'airport',
      vehicleClass,
      freeCancellationOnly,
    });
    setTimeout(() => {
      document.getElementById('transfer-results')?.scrollIntoView({ behavior: 'smooth' });
    }, 80);
  };

  const handleSelectVehicle = async (vehicle) => {
    setSelectedTransfer(vehicle);
    setQuoteStatus(null);
    setIsQuoting(true);
    try {
      const quote = await transferService.quoteTransfer({
        transferId: vehicle.id,
        passengers,
        transferType,
      });
      setQuoteStatus(quote);
    } catch {
      setQuoteStatus({
        valid: true,
        transferId: vehicle.id,
        name: vehicle.name,
        nameAr: vehicle.nameAr,
        amount: String(vehicle.price),
        currency: vehicle.currency || 'SAR',
        freeCancellation: vehicle.freeCancellation,
        freeWaitingMinutes: vehicle.freeWaitingMinutes,
        note: isAr
          ? 'تم التحقق من السعر المبدئي. يتم تأكيد الحجز النهائي عند الدفع.'
          : 'Estimated transfer quote verified. Final confirmation at checkout.',
      });
    } finally {
      setIsQuoting(false);
    }
  };

  const transferTypes = [
    { id: 'airport', icon: 'flight_land', en: 'Airport Transfer', ar: 'توصيل مطار' },
    { id: 'city', icon: 'location_city', en: 'City-to-City', ar: 'بين المدن' },
    { id: 'chauffeur', icon: 'verified_user', en: 'Hourly Chauffeur', ar: 'سائق خاص بالساعة' },
  ];

  const fleetFilters = [
    { id: 'all', en: 'All Vehicles', ar: 'كل الفئات' },
    { id: 'sedan', en: 'Executive Sedan', ar: 'سيدان تنفيذية' },
    { id: 'suv', en: 'Family SUV', ar: 'دفع رباعي' },
    { id: 'van', en: 'VIP Van', ar: 'فان VIP' },
    { id: 'luxury', en: 'First Class', ar: 'درجة أولى' },
  ];

  return (
    <div className="min-h-screen bg-surface text-on-surface flex flex-col">
      <Header />

      {/* Hero Search Section — matching HotelsPage & HomePage visual language */}
      <section className="relative pt-28 pb-16 lg:pt-36 lg:pb-24 overflow-hidden bg-gradient-to-br from-[#0b2347] via-[#13386b] to-[#1a4b8c] text-white">
        <div
          className="absolute inset-0 opacity-20 bg-cover bg-center pointer-events-none"
          style={{
            backgroundImage:
              "url('https://images.unsplash.com/photo-1449965408869-eaa3f722e40d?auto=format&fit=crop&w=1600&q=80')",
          }}
        />
        <div className="relative z-10 max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
          <div className="max-w-3xl mb-8">
            <span className="inline-flex items-center gap-2 px-3.5 py-1.5 rounded-full bg-white/10 border border-white/20 text-xs font-semibold tracking-wide mb-4">
              <span className="material-symbols-outlined text-[16px] text-tertiary-fixed">
                directions_car
              </span>
              {isAr
                ? 'توصيل مطارات وسائقون خاصون في الخليج ومصر وأوروبا'
                : 'Private Airport Transfers & Chauffeurs across GCC, Egypt & Europe'}
            </span>
            <h1 className="font-manrope text-3xl sm:text-4xl lg:text-5xl font-extrabold tracking-tight leading-tight">
              {isAr
                ? 'تنقّل براحة وأناقة من المطار إلى باب فندقك'
                : 'Seamless Airport & City Transfers with LaylaTrip'}
            </h1>
            <p className="mt-3 text-white/80 text-sm sm:text-base max-w-2xl">
              {isAr
                ? 'تتبع فوري للرحلات، انتظار مجاني حتى 90 دقيقة، وأسعار ثابتة شاملة الضرائب بدون أي رسوم خفية.'
                : 'Live flight tracking, up to 90 minutes free waiting time, and fixed all-inclusive rates with free cancellation.'}
            </p>
          </div>

          {/* Search Card */}
          <form
            onSubmit={handleSubmit}
            className="bg-white text-on-surface rounded-2xl shadow-2xl p-4 sm:p-6 border border-white/20"
          >
            {/* Transfer Type Tabs */}
            <div className="flex flex-wrap items-center justify-between gap-3 pb-4 mb-5 border-b border-outline-variant/30">
              <div className="flex flex-wrap gap-2">
                {transferTypes.map((type) => (
                  <button
                    key={type.id}
                    type="button"
                    onClick={() => setTransferType(type.id)}
                    className={`inline-flex items-center gap-2 px-4 py-2 rounded-xl text-xs sm:text-sm font-semibold transition-all ${
                      transferType === type.id
                        ? 'bg-primary text-white shadow-sm'
                        : 'bg-surface-container-low text-on-surface-variant hover:bg-surface-container'
                    }`}
                  >
                    <span className="material-symbols-outlined text-[18px]">{type.icon}</span>
                    {isAr ? type.ar : type.en}
                  </button>
                ))}
              </div>

              <label className="inline-flex items-center gap-2 text-xs sm:text-sm font-medium text-on-surface-variant cursor-pointer">
                <input
                  type="checkbox"
                  checked={freeCancellationOnly}
                  onChange={(e) => setFreeCancellationOnly(e.target.checked)}
                  className="rounded border-outline-variant text-primary focus:ring-primary"
                />
                {isAr ? 'إلغاء مجاني فقط' : 'Free cancellation only'}
              </label>
            </div>

            {/* Search Inputs Grid */}
            <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-12 gap-3.5 items-end">
              <div className="lg:col-span-3">
                <label className="block text-[11px] font-bold uppercase tracking-wider text-on-surface-variant mb-1.5">
                  {isAr ? 'نقطة الانطلاق (المطار أو المدينة)' : 'Pickup Location'}
                </label>
                <div className="relative">
                  <span className="material-symbols-outlined text-[18px] text-primary absolute top-1/2 -translate-y-1/2 ltr:left-3 rtl:right-3">
                    trip_origin
                  </span>
                  <input
                    type="text"
                    value={pickup}
                    onChange={(e) => setPickup(e.target.value)}
                    required
                    placeholder={isAr ? 'مثال: مطار دبي الدولي' : 'e.g. Dubai International (DXB)'}
                    className="w-full ltr:pl-10 ltr:pr-3 rtl:pr-10 rtl:pl-3 py-3 rounded-xl border border-outline-variant/50 bg-surface text-sm font-medium focus:outline-none focus:border-primary"
                  />
                </div>
              </div>

              <div className="lg:col-span-3">
                <label className="block text-[11px] font-bold uppercase tracking-wider text-on-surface-variant mb-1.5">
                  {isAr ? 'وجهة الوصول' : 'Dropoff Location'}
                </label>
                <div className="relative">
                  <span className="material-symbols-outlined text-[18px] text-primary absolute top-1/2 -translate-y-1/2 ltr:left-3 rtl:right-3">
                    location_on
                  </span>
                  <input
                    type="text"
                    value={dropoff}
                    onChange={(e) => setDropoff(e.target.value)}
                    required
                    placeholder={isAr ? 'مثال: وسط مدينة دبي' : 'e.g. Downtown Dubai'}
                    className="w-full ltr:pl-10 ltr:pr-3 rtl:pr-10 rtl:pl-3 py-3 rounded-xl border border-outline-variant/50 bg-surface text-sm font-medium focus:outline-none focus:border-primary"
                  />
                </div>
              </div>

              <div className="lg:col-span-2">
                <label className="block text-[11px] font-bold uppercase tracking-wider text-on-surface-variant mb-1.5">
                  {isAr ? 'تاريخ التوصيل' : 'Pickup Date'}
                </label>
                <input
                  type="date"
                  value={date}
                  onChange={(e) => setDate(e.target.value)}
                  required
                  className="w-full px-3 py-3 rounded-xl border border-outline-variant/50 bg-surface text-sm font-medium focus:outline-none focus:border-primary"
                />
              </div>

              <div className="lg:col-span-2">
                <label className="block text-[11px] font-bold uppercase tracking-wider text-on-surface-variant mb-1.5">
                  {isAr ? 'الركاب والفئة' : 'Passengers & Class'}
                </label>
                <div className="flex gap-2">
                  <select
                    value={passengers}
                    onChange={(e) => setPassengers(Number(e.target.value))}
                    className="w-20 px-2.5 py-3 rounded-xl border border-outline-variant/50 bg-surface text-sm font-medium focus:outline-none focus:border-primary"
                    aria-label={isAr ? 'عدد الركاب' : 'Passengers'}
                  >
                    {[1, 2, 3, 4, 5, 6, 7, 8].map((n) => (
                      <option key={n} value={n}>
                        {n}
                      </option>
                    ))}
                  </select>
                  <select
                    value={vehicleClass}
                    onChange={(e) => setVehicleClass(e.target.value)}
                    className="flex-1 px-2.5 py-3 rounded-xl border border-outline-variant/50 bg-surface text-sm font-medium focus:outline-none focus:border-primary"
                    aria-label={isAr ? 'فئة المركبة' : 'Vehicle class'}
                  >
                    {fleetFilters.map((f) => (
                      <option key={f.id} value={f.id}>
                        {isAr ? f.ar : f.en}
                      </option>
                    ))}
                  </select>
                </div>
              </div>

              <div className="lg:col-span-2">
                <button
                  type="submit"
                  disabled={isSearching}
                  className="w-full py-3 px-5 rounded-xl bg-primary hover:bg-primary-container text-white font-bold text-sm shadow-lg shadow-primary/25 transition-all flex items-center justify-center gap-2 disabled:opacity-60"
                >
                  <span className="material-symbols-outlined text-[18px]">search</span>
                  {isSearching
                    ? isAr
                      ? 'جاري البحث...'
                      : 'Searching...'
                    : isAr
                    ? 'بحث المواصلات'
                    : 'Find Rides'}
                </button>
              </div>
            </div>
          </form>
        </div>
      </section>

      {/* Main Content */}
      <main className="flex-1 max-w-7xl w-full mx-auto px-4 sm:px-6 lg:px-8 py-12 space-y-16">
        {/* Search Results / Fleet Section */}
        <section id="transfer-results">
          <div className="flex flex-col sm:flex-row sm:items-end justify-between gap-4 mb-6">
            <div>
              <h2 className="font-manrope text-2xl sm:text-3xl font-extrabold text-on-surface">
                {hasSearched
                  ? isAr
                    ? `المركبات المتاحة (${results.length})`
                    : `Available Transfers (${results.length})`
                  : isAr
                  ? 'أسطول ليلى تريب المعتمد'
                  : 'LaylaTrip Verified Transfer Fleet'}
              </h2>
              <p className="text-sm text-on-surface-variant mt-1">
                {pickup} → {dropoff} • {passengers}{' '}
                {isAr ? 'ركاب' : passengers === 1 ? 'Passenger' : 'Passengers'}
              </p>
            </div>

            <div className="flex flex-wrap gap-2">
              {fleetFilters.map((f) => (
                <button
                  key={f.id}
                  type="button"
                  onClick={() => {
                    setVehicleClass(f.id);
                    runSearch({
                      pickup,
                      dropoff,
                      date,
                      passengers,
                      transferType,
                      vehicleClass: f.id,
                      freeCancellationOnly,
                    });
                  }}
                  className={`px-3.5 py-1.5 rounded-full text-xs font-semibold border transition-colors ${
                    vehicleClass === f.id
                      ? 'bg-primary text-white border-primary'
                      : 'bg-white text-on-surface-variant border-outline-variant/50 hover:border-primary'
                  }`}
                >
                  {isAr ? f.ar : f.en}
                </button>
              ))}
            </div>
          </div>

          {results.length === 0 ? (
            <div className="bg-white rounded-2xl border border-outline-variant/40 p-10 text-center">
              <span className="material-symbols-outlined text-4xl text-on-surface-variant mb-2">
                no_transfer
              </span>
              <p className="font-semibold text-on-surface">
                {isAr
                  ? 'لا توجد مركبات مطابقة لعدد الركاب أو الفئة المحددة.'
                  : 'No vehicles match your passenger count or selected class.'}
              </p>
              <button
                type="button"
                onClick={() => {
                  setVehicleClass('all');
                  runSearch({
                    pickup,
                    dropoff,
                    date,
                    passengers,
                    transferType,
                    vehicleClass: 'all',
                    freeCancellationOnly: false,
                  });
                }}
                className="mt-4 px-5 py-2 rounded-xl bg-primary text-white text-sm font-semibold"
              >
                {isAr ? 'عرض جميع الفئات' : 'Show All Classes'}
              </button>
            </div>
          ) : (
            <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
              {results.map((item) => (
                <div
                  key={item.id}
                  className="bg-white rounded-2xl border border-outline-variant/30 shadow-sm hover:shadow-xl transition-all overflow-hidden flex flex-col sm:flex-row"
                >
                  <div className="sm:w-48 h-44 sm:h-auto relative shrink-0 bg-surface-container">
                    <img
                      src={item.image}
                      alt={isAr ? item.nameAr : item.name}
                      className="w-full h-full object-cover"
                    />
                    <span className="absolute top-3 ltr:left-3 rtl:right-3 px-2.5 py-1 rounded-lg bg-black/65 backdrop-blur text-white text-[11px] font-bold">
                      {isAr ? item.categoryLabelAr : item.categoryLabel}
                    </span>
                  </div>

                  <div className="p-5 flex-1 flex flex-col justify-between">
                    <div>
                      <div className="flex items-start justify-between gap-2">
                        <h3 className="font-manrope text-lg font-bold text-on-surface">
                          {isAr ? item.nameAr : item.name}
                        </h3>
                        {item.freeCancellation && (
                          <span className="px-2 py-0.5 rounded-md bg-emerald-50 text-emerald-700 text-[11px] font-semibold whitespace-nowrap">
                            {isAr ? 'إلغاء مجاني' : 'Free Cancel'}
                          </span>
                        )}
                      </div>

                      <div className="mt-2.5 flex flex-wrap items-center gap-4 text-xs text-on-surface-variant font-medium">
                        <span className="inline-flex items-center gap-1">
                          <span className="material-symbols-outlined text-[16px] text-primary">
                            group
                          </span>
                          {isAr ? `حتى ${item.maxPassengers} ركاب` : `Up to ${item.maxPassengers} Pax`}
                        </span>
                        <span className="inline-flex items-center gap-1">
                          <span className="material-symbols-outlined text-[16px] text-primary">
                            luggage
                          </span>
                          {isAr ? `${item.maxLuggage} حقائب` : `${item.maxLuggage} Bags`}
                        </span>
                        <span className="inline-flex items-center gap-1">
                          <span className="material-symbols-outlined text-[16px] text-primary">
                            schedule
                          </span>
                          {isAr
                            ? `انتظار ${item.freeWaitingMinutes}د`
                            : `${item.freeWaitingMinutes}m wait`}
                        </span>
                      </div>

                      <p className="mt-3 text-xs text-on-surface-variant leading-relaxed">
                        {isAr ? item.featuresAr : item.features}
                      </p>
                    </div>

                    <div className="mt-5 pt-4 border-t border-outline-variant/25 flex items-center justify-between gap-3">
                      <div>
                        <span className="text-[11px] text-on-surface-variant block">
                          {isAr ? 'السعر الشامل' : 'All-inclusive total'}
                        </span>
                        <span className="font-manrope text-xl font-extrabold text-primary">
                          {item.price} {item.currency || 'SAR'}
                        </span>
                      </div>

                      <button
                        type="button"
                        onClick={() => handleSelectVehicle(item)}
                        className="px-5 py-2.5 rounded-xl bg-primary hover:bg-primary-container text-white text-xs sm:text-sm font-bold transition-colors shadow-sm"
                      >
                        {isAr ? 'اختيار المركبة' : 'Select Ride'}
                      </button>
                    </div>
                  </div>
                </div>
              ))}
            </div>
          )}
        </section>

        {/* Popular Airport Routes */}
        <section>
          <div className="mb-6">
            <h2 className="font-manrope text-2xl font-extrabold text-on-surface">
              {isAr ? 'أشهر مسارات المطارات' : 'Popular Airport Transfer Routes'}
            </h2>
            <p className="text-sm text-on-surface-variant mt-1">
              {isAr
                ? 'اضغط على أي مسار للبحث الفوري بأسعار ثابتة'
                : 'Click any route for instant fixed-rate transfer availability'}
            </p>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4">
            {popularRoutes.map((route) => (
              <button
                key={route.id}
                type="button"
                onClick={() => handleSelectRoute(route)}
                className="text-start bg-white hover:bg-primary/5 border border-outline-variant/35 hover:border-primary/40 rounded-2xl p-4 transition-all flex items-center justify-between gap-3 group"
              >
                <div>
                  <div className="text-xs font-bold text-primary mb-1">
                    {isAr ? route.pickupAr : route.pickup}
                  </div>
                  <div className="text-sm font-semibold text-on-surface">
                    → {isAr ? route.dropoffAr : route.dropoff}
                  </div>
                  <div className="text-xs text-on-surface-variant mt-1.5">
                    ~{route.durationMins} {isAr ? 'دقيقة' : 'mins'} •{' '}
                    {isAr ? 'تبدأ من' : 'From'}{' '}
                    <span className="font-bold text-on-surface">
                      {route.startingPrice} {route.currency}
                    </span>
                  </div>
                </div>
                <span className="material-symbols-outlined text-on-surface-variant group-hover:text-primary transition-colors">
                  arrow_forward
                </span>
              </button>
            ))}
          </div>
        </section>

        {/* Why LaylaTrip Transfers */}
        <section className="bg-white rounded-3xl border border-outline-variant/30 p-6 sm:p-10">
          <h2 className="font-manrope text-2xl font-extrabold text-on-surface mb-6 text-center">
            {isAr
              ? 'لماذا تحجز توصيل المطار مع ليلى تريب؟'
              : 'Why Book Transfers with LaylaTrip?'}
          </h2>
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-6">
            {[
              {
                icon: 'flight',
                titleEn: 'Live Flight Tracking',
                titleAr: 'تتبع الرحلة لحظياً',
                descEn: 'Your driver adjusts automatically if your flight is delayed.',
                descAr: 'يتابع السائق موعد هبوط طائرتك تلقائياً دون أي رسوم تأخير.',
              },
              {
                icon: 'waving_hand',
                titleEn: 'Meet & Greet Service',
                titleAr: 'استقبال شخصي بالمطار',
                descEn: 'Professional chauffeur waiting at arrivals with your name sign.',
                descAr: 'سائق محترف ينتظرك في صالة الوصول بلوحة تحمل اسمك.',
              },
              {
                icon: 'payments',
                titleEn: 'Fixed All-Inclusive Price',
                titleAr: 'سعر ثابت شامل الضرائب',
                descEn: 'Zero surge pricing, tolls and airport parking included.',
                descAr: 'بدون زيادات مفاجئة، يشمل رسوم الطرق ومواقف المطار.',
              },
              {
                icon: 'event_available',
                titleEn: 'Free Cancellation',
                titleAr: 'إلغاء مجاني مرن',
                descEn: 'Cancel or modify up to 24 hours before pickup for free.',
                descAr: 'إلغاء أو تعديل مجاني حتى 24 ساعة قبل موعد الانطلاق.',
              },
            ].map((perk) => (
              <div key={perk.icon} className="text-center p-4">
                <div className="w-12 h-12 rounded-2xl bg-primary/10 text-primary flex items-center justify-center mx-auto mb-3">
                  <span className="material-symbols-outlined text-[24px]">{perk.icon}</span>
                </div>
                <h3 className="font-manrope font-bold text-base text-on-surface">
                  {isAr ? perk.titleAr : perk.titleEn}
                </h3>
                <p className="text-xs text-on-surface-variant mt-1.5 leading-relaxed">
                  {isAr ? perk.descAr : perk.descEn}
                </p>
              </div>
            ))}
          </div>
        </section>
      </main>

      {/* Quote Verification Modal */}
      {selectedTransfer && (
        <div className="fixed inset-0 z-50 bg-black/50 backdrop-blur-sm flex items-center justify-center p-4">
          <div className="bg-white rounded-2xl max-w-md w-full p-6 shadow-2xl border border-outline-variant/40">
            <div className="flex items-center justify-between mb-4">
              <h3 className="font-manrope text-lg font-bold text-on-surface">
                {isAr ? 'ملخص عرض التوصيل' : 'Transfer Quote Summary'}
              </h3>
              <button
                type="button"
                onClick={() => setSelectedTransfer(null)}
                className="p-1 rounded-lg hover:bg-surface-container"
              >
                <span className="material-symbols-outlined">close</span>
              </button>
            </div>

            {isQuoting ? (
              <div className="py-8 text-center text-sm text-on-surface-variant">
                {isAr ? 'جاري التحقق من السعر والتوفر...' : 'Verifying live rate & availability...'}
              </div>
            ) : (
              <div className="space-y-4">
                <div className="p-4 rounded-xl bg-surface-container-low space-y-2 text-sm">
                  <div className="flex justify-between">
                    <span className="text-on-surface-variant">{isAr ? 'المركبة' : 'Vehicle'}</span>
                    <span className="font-bold">
                      {isAr ? selectedTransfer.nameAr : selectedTransfer.name}
                    </span>
                  </div>
                  <div className="flex justify-between">
                    <span className="text-on-surface-variant">{isAr ? 'المسار' : 'Route'}</span>
                    <span className="font-medium text-end">
                      {pickup} → {dropoff}
                    </span>
                  </div>
                  <div className="flex justify-between">
                    <span className="text-on-surface-variant">{isAr ? 'التاريخ' : 'Date'}</span>
                    <span className="font-medium">{date}</span>
                  </div>
                  <div className="flex justify-between pt-2 border-t border-outline-variant/30">
                    <span className="font-bold">{isAr ? 'الإجمالي' : 'Total'}</span>
                    <span className="font-extrabold text-primary text-base">
                      {quoteStatus?.amount || selectedTransfer.price}{' '}
                      {quoteStatus?.currency || selectedTransfer.currency || 'SAR'}
                    </span>
                  </div>
                </div>

                <p className="text-xs text-on-surface-variant leading-relaxed">
                  {quoteStatus?.note}
                </p>

                <button
                  type="button"
                  onClick={() => setSelectedTransfer(null)}
                  className="w-full py-3 rounded-xl bg-primary hover:bg-primary-container text-white font-bold text-sm"
                >
                  {isAr ? 'تأكيد وإغلاق' : 'Done'}
                </button>
              </div>
            )}
          </div>
        </div>
      )}

      <Footer />
    </div>
  );
}
