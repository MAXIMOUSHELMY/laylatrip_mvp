import React, { useState, useEffect } from 'react';
import { Link } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import Header from '../../components/layout/Header';
import Footer from '../../components/layout/Footer';
import apiClient from '../../services/api';
import { ENDPOINTS } from '../../services/endpoints';

const TAILORED_EXPERIENCES = [
  {
    id: 'tail-winter',
    title: 'Winter Desert Experiences',
    titleAr: 'تجارب الشتاء والصحراء',
    location: 'AlUla & Riyadh',
    locationAr: 'العلا والرياض',
    cityFilter: 'Riyadh',
    image: 'https://images.unsplash.com/photo-1586724237569-f3d0c1dee8c6?auto=format&fit=crop&w=800&q=80',
  },
  {
    id: 'tail-theme',
    title: 'Theme Parks & Thrills',
    titleAr: 'مدن الملاهي والمغامرات',
    location: 'Dubai & Riyadh',
    locationAr: 'دبي والرياض',
    cityFilter: 'Dubai',
    image: 'https://images.unsplash.com/photo-1513889961551-628c1e5e2ee9?auto=format&fit=crop&w=800&q=80',
  },
  {
    id: 'tail-redsea',
    title: 'Red Sea Diving & Yachts',
    titleAr: 'الغوص واليخوت بالبحر الأحمر',
    location: 'Hurghada & Jeddah',
    locationAr: 'الغردقة وجدة',
    cityFilter: 'Hurghada',
    image: 'https://images.unsplash.com/photo-1544551763-46a013bb70d5?auto=format&fit=crop&w=800&q=80',
  },
  {
    id: 'tail-heritage',
    title: 'Ancient Heritage Tours',
    titleAr: 'جولات التراث والحضارة',
    location: 'Cairo & Luxor',
    locationAr: 'القاهرة والأقصر',
    cityFilter: 'Cairo',
    image: 'https://images.unsplash.com/photo-1503177119275-0aa32b3a9368?auto=format&fit=crop&w=800&q=80',
  },
];

const DOMESTIC_CITIES = [
  {
    name: 'Riyadh',
    nameAr: 'الرياض',
    count: '120+ Activities',
    countAr: '+120 نشاط',
    image: 'https://images.unsplash.com/photo-1586724237569-f3d0c1dee8c6?auto=format&fit=crop&w=700&q=80',
  },
  {
    name: 'Jeddah',
    nameAr: 'جدة',
    count: '85+ Activities',
    countAr: '+85 نشاط',
    image: 'https://images.unsplash.com/photo-1578895101408-1a36b834405b?auto=format&fit=crop&w=700&q=80',
  },
  {
    name: 'Cairo',
    nameAr: 'القاهرة',
    count: '190+ Activities',
    countAr: '+190 نشاط',
    image: 'https://images.unsplash.com/photo-1572252009286-268acec5ca0a?auto=format&fit=crop&w=700&q=80',
  },
  {
    name: 'Hurghada',
    nameAr: 'الغردقة',
    count: '95+ Activities',
    countAr: '+95 نشاط',
    image: 'https://images.unsplash.com/photo-1544551763-46a013bb70d5?auto=format&fit=crop&w=700&q=80',
  },
];

const ABROAD_CITIES = [
  {
    name: 'Dubai',
    nameAr: 'دبي',
    count: '340+ Activities',
    countAr: '+340 نشاط',
    image: 'https://images.unsplash.com/photo-1512453979798-5ea266f8880c?auto=format&fit=crop&w=700&q=80',
  },
  {
    name: 'London',
    nameAr: 'لندن',
    count: '260+ Activities',
    countAr: '+260 نشاط',
    image: 'https://images.unsplash.com/photo-1513635269975-59663e0ac1ad?auto=format&fit=crop&w=700&q=80',
  },
  {
    name: 'Paris',
    nameAr: 'باريس',
    count: '220+ Activities',
    countAr: '+220 نشاط',
    image: 'https://images.unsplash.com/photo-1502602898657-3e91760cbb34?auto=format&fit=crop&w=700&q=80',
  },
  {
    name: 'Istanbul',
    nameAr: 'إسطنبول',
    count: '175+ Activities',
    countAr: '+175 نشاط',
    image: 'https://images.unsplash.com/photo-1524231757912-21f4fe3a7200?auto=format&fit=crop&w=700&q=80',
  },
];

const RECOMMENDED_ACTIVITIES = [
  {
    id: 'act-dxb-safari',
    city: 'Dubai',
    cityAr: 'دبي',
    country: 'UAE',
    countryAr: 'الإمارات',
    title: 'Premium Desert Safari & BBQ Dinner',
    titleAr: 'سفاري صحراوي فاخر وعشاء شواء',
    category: 'Adventure',
    categoryAr: 'مغامرات',
    durationHours: 6,
    price: 295,
    currency: 'SAR',
    rating: 4.9,
    reviews: 1240,
    freeCancellation: true,
    image: 'https://images.unsplash.com/photo-1451337516015-6b6e9a44a8a3?auto=format&fit=crop&w=800&q=80',
  },
  {
    id: 'act-cai-pyramids',
    city: 'Cairo',
    cityAr: 'القاهرة',
    country: 'Egypt',
    countryAr: 'مصر',
    title: 'Giza Pyramids & Grand Egyptian Museum Tour',
    titleAr: 'جولة أهرامات الجيزة والمتحف المصري الكبير',
    category: 'Culture',
    categoryAr: 'ثقافة وتاريخ',
    durationHours: 5,
    price: 210,
    currency: 'SAR',
    rating: 4.9,
    reviews: 980,
    freeCancellation: true,
    image: 'https://images.unsplash.com/photo-1503177119275-0aa32b3a9368?auto=format&fit=crop&w=800&q=80',
  },
  {
    id: 'act-ruh-edge',
    city: 'Riyadh',
    cityAr: 'الرياض',
    country: 'Saudi Arabia',
    countryAr: 'السعودية',
    title: 'Edge of the World Sunset Expedition',
    titleAr: 'رحلة حافة العالم وقت الغروب',
    category: 'Adventure',
    categoryAr: 'مغامرات',
    durationHours: 7,
    price: 340,
    currency: 'SAR',
    rating: 4.8,
    reviews: 640,
    freeCancellation: true,
    image: 'https://images.unsplash.com/photo-1586724237569-f3d0c1dee8c6?auto=format&fit=crop&w=800&q=80',
  },
  {
    id: 'act-ist-bosphorus',
    city: 'Istanbul',
    cityAr: 'إسطنبول',
    country: 'Turkey',
    countryAr: 'تركيا',
    title: 'Bosphorus Sunset Yacht & Old City Walk',
    titleAr: 'جولة البوسفور والمدينة القديمة',
    category: 'Sightseeing',
    categoryAr: 'معالم سياحية',
    durationHours: 4,
    price: 185,
    currency: 'SAR',
    rating: 4.8,
    reviews: 820,
    freeCancellation: true,
    image: 'https://images.unsplash.com/photo-1524231757912-21f4fe3a7200?auto=format&fit=crop&w=800&q=80',
  },
  {
    id: 'act-lhr-eye',
    city: 'London',
    cityAr: 'لندن',
    country: 'UK',
    countryAr: 'بريطانيا',
    title: 'London Eye Fast-Track & Thames Cruise',
    titleAr: 'تذكرة عين لندن السريعة ورحلة نهر التايمز',
    category: 'Sightseeing',
    categoryAr: 'معالم سياحية',
    durationHours: 3,
    price: 260,
    currency: 'SAR',
    rating: 4.7,
    reviews: 1510,
    freeCancellation: true,
    image: 'https://images.unsplash.com/photo-1513635269975-59663e0ac1ad?auto=format&fit=crop&w=800&q=80',
  },
  {
    id: 'act-cdg-disney',
    city: 'Paris',
    cityAr: 'باريس',
    country: 'France',
    countryAr: 'فرنسا',
    title: 'Disneyland Paris 1-Day Park Hopper Ticket',
    titleAr: 'تذكرة ديزني لاند باريس ليوم كامل',
    category: 'Theme Park',
    categoryAr: 'مدن ترفيهية',
    durationHours: 10,
    price: 495,
    currency: 'SAR',
    rating: 4.9,
    reviews: 2340,
    freeCancellation: false,
    image: 'https://images.unsplash.com/photo-1502602898657-3e91760cbb34?auto=format&fit=crop&w=800&q=80',
  },
];

export default function ActivitiesPage() {
  const { i18n } = useTranslation();
  const isAr = (i18n.language || 'en').startsWith('ar');

  const [searchQuery, setSearchQuery] = useState('');
  const [cityFilter, setCityFilter] = useState('all');
  const [categoryFilter, setCategoryFilter] = useState('all');
  const [activities, setActivities] = useState(RECOMMENDED_ACTIVITIES);
  const [selectedActivity, setSelectedActivity] = useState(null);
  const [ticketsCount, setTicketsCount] = useState(2);
  const [bookingConfirmed, setBookingConfirmed] = useState(false);

  const loadActivities = (cityVal, queryVal) => {
    apiClient
      .get(ENDPOINTS.DISCOVERY.ACTIVITIES, {
        params: cityVal && cityVal !== 'all' ? { city: cityVal } : {},
      })
      .then((res) => {
        const list = Array.isArray(res) && res.length > 0 ? res : RECOMMENDED_ACTIVITIES;
        const merged = list.map((item) => {
          const fallback = RECOMMENDED_ACTIVITIES.find((r) => r.id === item.id) || {};
          return { ...fallback, ...item };
        });
        setActivities(filterLocally(merged, cityVal, categoryFilter, queryVal));
      })
      .catch(() => {
        setActivities(filterLocally(RECOMMENDED_ACTIVITIES, cityVal, categoryFilter, queryVal));
      });
  };

  const filterLocally = (list, cityVal, catVal, queryVal) => {
    return list.filter((a) => {
      if (cityVal && cityVal !== 'all') {
        const matchCity =
          (a.city || '').toLowerCase().includes(cityVal.toLowerCase()) ||
          (a.cityAr || '').includes(cityVal);
        if (!matchCity) return false;
      }
      if (catVal && catVal !== 'all') {
        if ((a.category || '').toLowerCase() !== catVal.toLowerCase()) return false;
      }
      if (queryVal && queryVal.trim()) {
        const q = queryVal.trim().toLowerCase();
        const hay = `${a.title} ${a.titleAr} ${a.city} ${a.cityAr} ${a.category}`.toLowerCase();
        if (!hay.includes(q)) return false;
      }
      return true;
    });
  };

  useEffect(() => {
    setActivities(filterLocally(RECOMMENDED_ACTIVITIES, cityFilter, categoryFilter, searchQuery));
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [cityFilter, categoryFilter]);

  const handleSearchSubmit = (e) => {
    e.preventDefault();
    loadActivities(cityFilter, searchQuery);
    setTimeout(() => {
      document.getElementById('recommended-activities')?.scrollIntoView({ behavior: 'smooth' });
    }, 60);
  };

  const handleCityQuickSelect = (cityName) => {
    setCityFilter(cityName);
    setSearchQuery('');
    loadActivities(cityName, '');
    setTimeout(() => {
      document.getElementById('recommended-activities')?.scrollIntoView({ behavior: 'smooth' });
    }, 60);
  };

  const categories = [
    { id: 'all', en: 'All Experiences', ar: 'كل التجارب' },
    { id: 'Adventure', en: 'Adventure', ar: 'مغامرات' },
    { id: 'Culture', en: 'Culture & Heritage', ar: 'ثقافة وتراث' },
    { id: 'Sightseeing', en: 'Sightseeing', ar: 'معالم سياحية' },
    { id: 'Theme Park', en: 'Theme Parks', ar: 'مدن ترفيهية' },
  ];

  const trendingSearches = [
    ['Dubai Desert Safari', 'Burj Khalifa Tickets', 'Abu Dhabi Yas Island', 'AlUla Winter Tours'],
    ['Pyramids & Museum Tour', 'Hurghada Red Sea Snorkeling', 'Bosphorus Sunset Cruise', 'London Eye Tickets'],
    ['Disneyland Paris Passes', 'Riyadh Edge of the World', 'Doha Souq Waqif Walk', 'Jeddah Historic Al-Balad'],
  ];

  return (
    <div className="min-h-screen bg-surface text-on-surface flex flex-col">
      <Header />

      {/* 1. Hero Banner + Full-width Search Bar (Almosafer-inspired layout in LaylaTrip palette) */}
      <section className="relative pt-28 pb-16 lg:pt-36 lg:pb-24 overflow-hidden bg-gradient-to-br from-[#0b2347] via-[#13386b] to-[#1a4b8c] text-white">
        <div
          className="absolute inset-0 opacity-30 bg-cover bg-center pointer-events-none"
          style={{
            backgroundImage:
              "url('https://images.unsplash.com/photo-1513889961551-628c1e5e2ee9?auto=format&fit=crop&w=1600&q=80')",
          }}
        />
        <div className="absolute inset-0 bg-gradient-to-t from-[#0b2347]/80 via-[#0b2347]/30 to-transparent pointer-events-none" />

        <div className="relative z-10 max-w-6xl mx-auto px-4 sm:px-6 lg:px-8">
          <div className="max-w-3xl mb-8">
            <h1 className="font-manrope text-3xl sm:text-4xl lg:text-5xl font-extrabold tracking-tight leading-tight">
              {isAr ? 'اجعل كل لحظة في رحلتك لا تُنسى!' : 'Make every single moment count!'}
            </h1>
            <p className="mt-3 text-white/85 text-sm sm:text-lg">
              {isAr
                ? 'احجز الأنشطة، التذاكر السياحية، والجولات المختارة في الخليج ومصر والعالم.'
                : 'Book activities, experiences & bucket-list tours across GCC, Egypt & worldwide.'}
            </p>
          </div>

          <form
            onSubmit={handleSearchSubmit}
            className="bg-white rounded-2xl p-2.5 sm:p-3 shadow-2xl flex flex-col sm:flex-row gap-2.5 items-stretch"
          >
            <div className="flex-1 relative flex items-center">
              <span className="material-symbols-outlined text-primary text-[22px] absolute ltr:left-4 rtl:right-4">
                location_on
              </span>
              <input
                type="text"
                value={searchQuery}
                onChange={(e) => setSearchQuery(e.target.value)}
                placeholder={
                  isAr
                    ? 'ابحث عن نشاط أو مدينة (مثال: دبي، الأهرامات، سفاري...)'
                    : 'Search for activities, landmarks, or cities (e.g. Dubai, Pyramids...)'
                }
                className="w-full py-3.5 ltr:pl-12 ltr:pr-4 rtl:pr-12 rtl:pl-4 rounded-xl text-on-surface text-sm sm:text-base font-medium focus:outline-none"
              />
            </div>
            <button
              type="submit"
              className="px-8 py-3.5 rounded-xl bg-primary hover:bg-primary-container text-white font-bold text-sm sm:text-base shadow-lg shadow-primary/25 transition-all flex items-center justify-center gap-2 shrink-0"
            >
              <span className="material-symbols-outlined text-[20px]">search</span>
              {isAr ? 'بحث' : 'Search'}
            </button>
          </form>
        </div>
      </section>

      <main className="flex-1 max-w-7xl w-full mx-auto px-4 sm:px-6 lg:px-8 py-12 space-y-16">
        {/* 2. LaylaTrip Rewards Promo Card */}
        <section className="bg-white rounded-2xl border border-outline-variant/30 shadow-sm overflow-hidden grid grid-cols-1 md:grid-cols-12 items-center">
          <div className="md:col-span-5 h-52 md:h-60 bg-gradient-to-br from-[#0e2d5c] to-[#1d54a3] p-6 flex items-center justify-center relative overflow-hidden">
            <div className="bg-white/10 backdrop-blur-md border border-white/20 rounded-2xl p-5 text-white w-64 shadow-xl transform -rotate-2">
              <div className="flex justify-between items-center mb-4">
                <span className="font-manrope font-extrabold text-sm tracking-wide">LAYLATRIP</span>
                <span className="px-2 py-0.5 rounded bg-emerald-400/20 text-emerald-200 text-[10px] font-bold">
                  VIP PASS
                </span>
              </div>
              <div className="text-2xl font-extrabold font-manrope">LAYLA20</div>
              <div className="text-xs text-white/75 mt-1">
                {isAr ? 'خصم 20% على الأنشطة والجولات' : '20% OFF Activities & Tours'}
              </div>
            </div>
          </div>

          <div className="md:col-span-7 p-6 sm:p-10">
            <span className="inline-block px-3 py-1 rounded-md bg-emerald-50 text-emerald-700 text-xs font-bold mb-3">
              {isAr ? 'عرض لفترة محدودة' : 'Limited Time Offer'}
            </span>
            <h2 className="font-manrope text-2xl sm:text-3xl font-extrabold text-on-surface">
              {isAr
                ? 'استمتع بخصم حتى 20% على كل الأنشطة والتذاكر'
                : 'Save up to 20% with LaylaTrip Experiences'}
            </h2>
            <p className="mt-2 text-sm text-on-surface-variant max-w-xl">
              {isAr
                ? 'استخدم كود الخصم LAYLA20 عند حجز أي جولة سياحية أو تذكرة ترفيهية، مع مرونة كاملة في التعديل والإلغاء.'
                : 'Apply code LAYLA20 on curated desert safaris, museum passes, and theme parks with instant mobile tickets.'}
            </p>
            <button
              type="button"
              onClick={() =>
                document.getElementById('recommended-activities')?.scrollIntoView({ behavior: 'smooth' })
              }
              className="mt-5 px-6 py-2.5 rounded-xl bg-primary hover:bg-primary-container text-white font-bold text-sm transition-colors"
            >
              {isAr ? 'استكشف العروض' : 'Explore Offers'}
            </button>
          </div>
        </section>

        {/* 3. Tailored experiences, just for you */}
        <section>
          <h2 className="font-manrope text-2xl font-extrabold text-on-surface mb-6">
            {isAr ? 'تجارب مصممة خصيصاً لك' : 'Tailored experiences, just for you'}
          </h2>
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-5">
            {TAILORED_EXPERIENCES.map((item) => (
              <button
                key={item.id}
                type="button"
                onClick={() => handleCityQuickSelect(item.cityFilter)}
                className="group relative h-72 rounded-2xl overflow-hidden text-start shadow-sm hover:shadow-xl transition-all"
              >
                <img
                  src={item.image}
                  alt={isAr ? item.titleAr : item.title}
                  className="w-full h-full object-cover group-hover:scale-105 transition-transform duration-500"
                />
                <div className="absolute inset-0 bg-gradient-to-t from-black/80 via-black/20 to-transparent" />
                <div className="absolute bottom-4 inset-x-4 text-white">
                  <h3 className="font-manrope font-bold text-base leading-snug">
                    {isAr ? item.titleAr : item.title}
                  </h3>
                  <p className="text-xs text-white/80 mt-1">
                    {isAr ? item.locationAr : item.location}
                  </p>
                </div>
              </button>
            ))}
          </div>
        </section>

        {/* 4. Discover domestic / regional activities */}
        <section>
          <h2 className="font-manrope text-2xl font-extrabold text-on-surface mb-6">
            {isAr ? 'اكتشف الأنشطة في الخليج ومصر' : 'Discover regional activities'}
          </h2>
          <div className="grid grid-cols-2 lg:grid-cols-4 gap-5">
            {DOMESTIC_CITIES.map((city) => (
              <button
                key={city.name}
                type="button"
                onClick={() => handleCityQuickSelect(city.name)}
                className="group relative h-64 rounded-2xl overflow-hidden text-start shadow-sm hover:shadow-xl transition-all"
              >
                <img
                  src={city.image}
                  alt={isAr ? city.nameAr : city.name}
                  className="w-full h-full object-cover group-hover:scale-105 transition-transform duration-500"
                />
                <div className="absolute inset-0 bg-gradient-to-t from-black/80 via-transparent to-transparent" />
                <div className="absolute bottom-4 inset-x-4 text-white">
                  <div className="font-manrope font-bold text-lg">
                    {isAr ? city.nameAr : city.name}
                  </div>
                  <div className="text-xs text-white/80">
                    {isAr ? city.countAr : city.count}
                  </div>
                </div>
              </button>
            ))}
          </div>
        </section>

        {/* 5. Explore activities abroad */}
        <section>
          <h2 className="font-manrope text-2xl font-extrabold text-on-surface mb-6">
            {isAr ? 'استكشف الأنشطة حول العالم' : 'Explore activities abroad'}
          </h2>
          <div className="grid grid-cols-2 lg:grid-cols-4 gap-5">
            {ABROAD_CITIES.map((city) => (
              <button
                key={city.name}
                type="button"
                onClick={() => handleCityQuickSelect(city.name)}
                className="group relative h-64 rounded-2xl overflow-hidden text-start shadow-sm hover:shadow-xl transition-all"
              >
                <img
                  src={city.image}
                  alt={isAr ? city.nameAr : city.name}
                  className="w-full h-full object-cover group-hover:scale-105 transition-transform duration-500"
                />
                <div className="absolute inset-0 bg-gradient-to-t from-black/80 via-transparent to-transparent" />
                <div className="absolute bottom-4 inset-x-4 text-white">
                  <div className="font-manrope font-bold text-lg">
                    {isAr ? city.nameAr : city.name}
                  </div>
                  <div className="text-xs text-white/80">
                    {isAr ? city.countAr : city.count}
                  </div>
                </div>
              </button>
            ))}
          </div>
        </section>

        {/* 6. Top activities recommended by LaylaTrip */}
        <section id="recommended-activities">
          <div className="flex flex-col sm:flex-row sm:items-end justify-between gap-4 mb-6">
            <div>
              <h2 className="font-manrope text-2xl font-extrabold text-on-surface">
                {isAr
                  ? 'أفضل الأنشطة الموصى بها من ليلى تريب'
                  : 'Top activities recommended by LaylaTrip'}
              </h2>
              {cityFilter !== 'all' && (
                <button
                  type="button"
                  onClick={() => {
                    setCityFilter('all');
                    setSearchQuery('');
                  }}
                  className="text-xs font-bold text-primary hover:underline mt-1"
                >
                  {isAr ? 'عرض جميع المدن ✕' : 'Clear city filter ✕'}
                </button>
              )}
            </div>

            <div className="flex flex-wrap gap-2">
              {categories.map((cat) => (
                <button
                  key={cat.id}
                  type="button"
                  onClick={() => setCategoryFilter(cat.id)}
                  className={`px-3.5 py-1.5 rounded-full text-xs font-semibold border transition-colors ${
                    categoryFilter === cat.id
                      ? 'bg-primary text-white border-primary'
                      : 'bg-white text-on-surface-variant border-outline-variant/50 hover:border-primary'
                  }`}
                >
                  {isAr ? cat.ar : cat.en}
                </button>
              ))}
            </div>
          </div>

          {activities.length === 0 ? (
            <div className="bg-white rounded-2xl border border-outline-variant/40 p-10 text-center">
              <p className="font-semibold text-on-surface">
                {isAr ? 'لا توجد أنشطة مطابقة لبحثك حالياً.' : 'No activities match your current filter.'}
              </p>
              <button
                type="button"
                onClick={() => {
                  setCityFilter('all');
                  setCategoryFilter('all');
                  setSearchQuery('');
                  setActivities(RECOMMENDED_ACTIVITIES);
                }}
                className="mt-4 px-5 py-2 rounded-xl bg-primary text-white text-sm font-bold"
              >
                {isAr ? 'عرض جميع الأنشطة' : 'Reset Filters'}
              </button>
            </div>
          ) : (
            <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
              {activities.map((act) => (
                <div
                  key={act.id}
                  className="bg-white rounded-2xl border border-outline-variant/30 shadow-sm hover:shadow-xl transition-all overflow-hidden flex flex-col"
                >
                  <div className="h-48 relative bg-surface-container">
                    <img
                      src={act.image}
                      alt={isAr ? act.titleAr : act.title}
                      className="w-full h-full object-cover"
                    />
                    <span className="absolute top-3 ltr:left-3 rtl:right-3 px-2.5 py-1 rounded-lg bg-black/65 text-white text-[11px] font-bold">
                      {isAr ? act.categoryAr : act.category}
                    </span>
                    <span className="absolute top-3 ltr:right-3 rtl:left-3 px-2 py-1 rounded-lg bg-white/95 text-on-surface text-[11px] font-bold">
                      ★ {act.rating} ({act.reviews})
                    </span>
                  </div>

                  <div className="p-5 flex-1 flex flex-col justify-between">
                    <div>
                      <h3 className="font-manrope font-bold text-base text-on-surface leading-snug">
                        {isAr ? act.titleAr : act.title}
                      </h3>
                      <p className="text-xs text-on-surface-variant mt-1">
                        {isAr ? `${act.cityAr}، ${act.countryAr}` : `${act.city}, ${act.country}`} •{' '}
                        {act.durationHours} {isAr ? 'ساعات' : 'hours'}
                      </p>
                      {act.freeCancellation && (
                        <span className="inline-block mt-2.5 px-2 py-0.5 rounded bg-emerald-50 text-emerald-700 text-[11px] font-semibold">
                          {isAr ? 'إلغاء مجاني' : 'Free Cancellation'}
                        </span>
                      )}
                    </div>

                    <div className="mt-5 pt-4 border-t border-outline-variant/25 flex items-center justify-between">
                      <div>
                        <span className="text-[11px] text-on-surface-variant block">
                          {isAr ? 'ابتداءً من' : 'From'}
                        </span>
                        <span className="font-manrope font-extrabold text-lg text-primary">
                          {act.price} {act.currency}
                        </span>
                      </div>
                      <button
                        type="button"
                        onClick={() => {
                          setSelectedActivity(act);
                          setTicketsCount(2);
                          setBookingConfirmed(false);
                        }}
                        className="px-5 py-2.5 rounded-xl bg-primary hover:bg-primary-container text-white text-xs font-bold transition-colors"
                      >
                        {isAr ? 'احجز الآن' : 'Book Activity'}
                      </button>
                    </div>
                  </div>
                </div>
              ))}
            </div>
          )}
        </section>

        {/* 7. Trending Searches Directory (Almosafer-style bottom directory) */}
        <section className="pt-8 border-t border-outline-variant/30">
          <h3 className="font-manrope text-lg font-bold text-on-surface mb-4">
            {isAr ? 'عمليات البحث الرائجة للأنشطة' : 'Trending Activity Searches'}
          </h3>
          <div className="grid grid-cols-1 sm:grid-cols-3 gap-4 text-xs">
            {trendingSearches.map((col, idx) => (
              <ul key={idx} className="space-y-2">
                {col.map((label) => (
                  <li key={label}>
                    <button
                      type="button"
                      onClick={() => {
                        setSearchQuery(label.split(' ')[0]);
                        loadActivities('all', label.split(' ')[0]);
                        document
                          .getElementById('recommended-activities')
                          ?.scrollIntoView({ behavior: 'smooth' });
                      }}
                      className="text-primary hover:underline font-medium"
                    >
                      {label}
                    </button>
                  </li>
                ))}
              </ul>
            ))}
          </div>
          <div className="mt-6 text-xs text-on-surface-variant">
            <Link to="/hotels" className="text-primary font-semibold hover:underline">
              {isAr ? 'تصفح الفنادق الموصى بها ←' : 'Explore Trending Hotels →'}
            </Link>
          </div>
        </section>
      </main>

      {/* Activity Booking Modal */}
      {selectedActivity && (
        <div className="fixed inset-0 z-50 bg-black/50 backdrop-blur-sm flex items-center justify-center p-4">
          <div className="bg-white rounded-2xl max-w-md w-full p-6 shadow-2xl">
            <div className="flex items-center justify-between mb-3">
              <h3 className="font-manrope text-lg font-bold">
                {isAr ? selectedActivity.titleAr : selectedActivity.title}
              </h3>
              <button
                type="button"
                onClick={() => setSelectedActivity(null)}
                className="p-1 rounded-lg hover:bg-surface-container"
              >
                <span className="material-symbols-outlined">close</span>
              </button>
            </div>
            <p className="text-xs text-on-surface-variant mb-4">
              {isAr ? selectedActivity.cityAr : selectedActivity.city} • {selectedActivity.durationHours}{' '}
              {isAr ? 'ساعات' : 'hours'}
            </p>

            <div className="mb-4">
              <label className="block text-xs font-bold text-on-surface-variant mb-1">
                {isAr ? 'عدد التذاكر' : 'Number of Tickets'}
              </label>
              <select
                value={ticketsCount}
                onChange={(e) => setTicketsCount(Number(e.target.value))}
                className="w-full px-3 py-2.5 rounded-xl border border-outline-variant/50 text-sm"
              >
                {[1, 2, 3, 4, 5, 6].map((n) => (
                  <option key={n} value={n}>
                    {n} {isAr ? 'تذاكر' : 'Tickets'}
                  </option>
                ))}
              </select>
            </div>

            <div className="p-4 rounded-xl bg-surface-container-low flex justify-between items-center mb-5">
              <span className="text-sm font-semibold">{isAr ? 'الإجمالي' : 'Total'}</span>
              <span className="font-manrope font-extrabold text-primary text-lg">
                {selectedActivity.price * ticketsCount} {selectedActivity.currency}
              </span>
            </div>

            {bookingConfirmed ? (
              <div className="p-3 rounded-xl bg-emerald-50 text-emerald-700 text-xs font-bold text-center mb-3">
                {isAr
                  ? 'تم حفظ طلبك بنجاح! يمكنك متابعته من صفحة إدارة الحجوزات.'
                  : 'Request saved! You can review details in Manage My Bookings.'}
              </div>
            ) : null}

            <button
              type="button"
              onClick={() => setBookingConfirmed(true)}
              className="w-full py-3 rounded-xl bg-primary hover:bg-primary-container text-white font-bold text-sm"
            >
              {bookingConfirmed
                ? isAr
                  ? 'تم التأكيد ✓'
                  : 'Confirmed ✓'
                : isAr
                ? 'تأكيد طلب النشاط'
                : 'Confirm Activity Request'}
            </button>
          </div>
        </div>
      )}

      <Footer />
    </div>
  );
}
