import React, { useState, useEffect } from 'react';
import { Link } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import Header from '../../components/layout/Header';
import Footer from '../../components/layout/Footer';
import apiClient from '../../services/api';
import { ENDPOINTS } from '../../services/endpoints';

const FALLBACK_PACKAGES = [
  {
    id: 'pkg-dxb-4n',
    city: 'Dubai',
    cityAr: 'دبي',
    title: 'Flight + 4 Nights Address Downtown',
    titleAr: 'طيران + 4 ليالٍ في أدرس داون تاون',
    nights: 4,
    price: 3290,
    currency: 'SAR',
    includes: 'Flights • 5★ Hotel • Airport Transfer',
    includesAr: 'طيران • فندق 5 نجوم • توصيل مطار',
    image: 'https://images.unsplash.com/photo-1512453979798-5ea266f8880c?auto=format&fit=crop&w=900&q=80',
  },
  {
    id: 'pkg-hrg-4n',
    city: 'Hurghada',
    cityAr: 'الغردقة',
    title: 'Cairo to Hurghada All-Inclusive Escape',
    titleAr: 'طيران + إقامة شاملة 4 ليالٍ في الغردقة',
    nights: 4,
    price: 1950,
    currency: 'SAR',
    includes: 'Flights • Beach Resort • All Meals',
    includesAr: 'طيران • منتجع شاطئي • وجبات شاملة',
    image: 'https://images.unsplash.com/photo-1544551763-46a013bb70d5?auto=format&fit=crop&w=900&q=80',
  },
  {
    id: 'pkg-ist-5n',
    city: 'Istanbul',
    cityAr: 'إسطنبول',
    title: '5 Nights Bosphorus & City Break',
    titleAr: '5 ليالٍ إطلالة البوسفور وإسطنبول',
    nights: 5,
    price: 2790,
    currency: 'SAR',
    includes: 'Flights • Boutique Hotel • Breakfast',
    includesAr: 'طيران • فندق بوتيك • إفطار يومي',
    image: 'https://images.unsplash.com/photo-1527838832700-5059252407fa?auto=format&fit=crop&w=900&q=80',
  },
];

export default function PackagesPage() {
  const { i18n } = useTranslation();
  const isAr = (i18n.language || 'en').startsWith('ar');
  const [packages, setPackages] = useState(FALLBACK_PACKAGES);

  useEffect(() => {
    apiClient
      .get(ENDPOINTS.DISCOVERY.PACKAGES)
      .then((res) => {
        if (Array.isArray(res) && res.length > 0) {
          setPackages(
            res.map((item) => ({
              ...item,
              image:
                FALLBACK_PACKAGES.find((f) => f.id === item.id)?.image ||
                FALLBACK_PACKAGES[0].image,
            }))
          );
        }
      })
      .catch(() => {});
  }, []);

  return (
    <div className="min-h-screen bg-surface text-on-surface flex flex-col">
      <Header />

      <section className="pt-28 pb-14 lg:pt-36 lg:pb-20 bg-gradient-to-br from-[#0b2347] via-[#13386b] to-[#1a4b8c] text-white">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
          <span className="inline-flex items-center gap-2 px-3.5 py-1.5 rounded-full bg-white/10 border border-white/20 text-xs font-semibold mb-4">
            <span className="material-symbols-outlined text-[16px] text-tertiary-fixed">
              luggage
            </span>
            {isAr ? 'باقات متكاملة — وفر حتى 25%' : 'Flight + Hotel Bundles — Save up to 25%'}
          </span>
          <h1 className="font-manrope text-3xl sm:text-4xl lg:text-5xl font-extrabold">
            {isAr ? 'باقات عطلات ليلى تريب الجاهزة' : 'Curated LaylaTrip Travel Packages'}
          </h1>
          <p className="mt-3 text-white/80 text-sm sm:text-base max-w-2xl">
            {isAr
              ? 'اجمع بين تذكرة الطيران والفندق وتوصيل المطار في باقة واحدة بأفضل سعر.'
              : 'Bundle your flights, hotel stay, and airport transfers in one seamless itinerary.'}
          </p>
        </div>
      </section>

      <main className="flex-1 max-w-7xl w-full mx-auto px-4 sm:px-6 lg:px-8 py-12">
        <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
          {packages.map((pkg) => (
            <div
              key={pkg.id}
              className="bg-white rounded-2xl border border-outline-variant/30 shadow-sm hover:shadow-xl transition-all overflow-hidden flex flex-col"
            >
              <div className="h-52 relative bg-surface-container">
                <img
                  src={pkg.image}
                  alt={isAr ? pkg.titleAr : pkg.title}
                  className="w-full h-full object-cover"
                />
                <span className="absolute top-3 ltr:left-3 rtl:right-3 px-2.5 py-1 rounded-lg bg-black/65 text-white text-[11px] font-bold">
                  {pkg.nights} {isAr ? 'ليالٍ' : 'Nights'}
                </span>
              </div>
              <div className="p-5 flex-1 flex flex-col justify-between">
                <div>
                  <div className="text-xs font-bold text-primary mb-1">
                    {isAr ? pkg.cityAr : pkg.city}
                  </div>
                  <h3 className="font-manrope text-lg font-bold text-on-surface">
                    {isAr ? pkg.titleAr : pkg.title}
                  </h3>
                  <p className="mt-2 text-xs text-on-surface-variant">
                    {isAr ? pkg.includesAr : pkg.includes}
                  </p>
                </div>

                <div className="mt-5 pt-4 border-t border-outline-variant/25 flex items-center justify-between">
                  <div>
                    <span className="text-[11px] text-on-surface-variant block">
                      {isAr ? 'للشخصين' : 'Starting package'}
                    </span>
                    <span className="font-manrope font-extrabold text-xl text-primary">
                      {pkg.price} {pkg.currency}
                    </span>
                  </div>
                  <Link
                    to="/hotels"
                    className="px-4 py-2 rounded-xl bg-primary hover:bg-primary-container text-white text-xs font-bold"
                  >
                    {isAr ? 'تخصيص الباقة' : 'Customize'}
                  </Link>
                </div>
              </div>
            </div>
          ))}
        </div>
      </main>

      <Footer />
    </div>
  );
}
