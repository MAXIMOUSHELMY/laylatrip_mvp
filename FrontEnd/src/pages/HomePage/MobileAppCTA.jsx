import React from 'react';
import { useTranslation } from 'react-i18next';

/**
 * MobileAppCTA — Promotional call-to-action to download the LaylaTrip iOS/Android app.
 */
export const MobileAppCTA = () => {
  const { t } = useTranslation();

  const featurePills = [
    t('mobileApp.offlineTickets'),
    t('mobileApp.priceAlerts'),
    t('mobileApp.rateAlerts'),
  ];

  return (
    <section className="max-w-7xl mx-auto px-4 lg:px-6 mb-16">
      <div className="bg-gradient-to-r from-primary to-primary-container rounded-2xl p-8 md:p-12 flex flex-col md:flex-row items-center justify-between gap-8 overflow-hidden relative">
        <div className="absolute -top-16 -right-16 w-48 h-48 bg-white/5 rounded-full" />
        <div className="absolute -bottom-12 -left-12 w-36 h-36 bg-white/5 rounded-full" />

        <div className="relative z-10 text-center md:text-start">
          <h3 className="text-white font-bold text-xl md:text-2xl font-manrope mb-3">
            {t('mobileApp.title')}
          </h3>
          <p className="text-white/70 text-sm mb-5 max-w-md">
            {t('mobileApp.description')}
          </p>

          {/* Feature Pills */}
          <div className="flex flex-wrap gap-2 mb-6 justify-center md:justify-start">
            {featurePills.map((pill) => (
              <span
                key={pill}
                className="bg-white/15 text-white text-xs font-medium px-3 py-1.5 rounded-full border border-white/20"
              >
                {pill}
              </span>
            ))}
          </div>

          {/* App Store Badges */}
          <div className="flex items-center gap-3 justify-center md:justify-start">
            <button className="bg-black text-white px-5 py-2.5 rounded-xl text-xs font-semibold flex items-center gap-2 hover:bg-gray-900 transition-colors">
              <span className="text-lg">🍎</span>
              <div className="text-start">
                <span className="text-[9px] block text-white/60">{t('mobileApp.downloadOn')}</span>
                <span className="text-sm font-bold">{t('mobileApp.appStore')}</span>
              </div>
            </button>
            <button className="bg-black text-white px-5 py-2.5 rounded-xl text-xs font-semibold flex items-center gap-2 hover:bg-gray-900 transition-colors">
              <span className="text-lg">▶️</span>
              <div className="text-start">
                <span className="text-[9px] block text-white/60">{t('mobileApp.getItOn')}</span>
                <span className="text-sm font-bold">{t('mobileApp.googlePlay')}</span>
              </div>
            </button>
          </div>
        </div>

        {/* Phone Mockup Placeholder */}
        <div className="relative z-10 hidden lg:block">
          <div className="w-56 h-96 bg-white/10 rounded-[2rem] border-2 border-white/20 flex items-center justify-center">
            <div className="text-center text-white/40">
              <span className="material-symbols-outlined text-5xl mb-2">smartphone</span>
              <p className="text-xs">{t('mobileApp.appPreview')}</p>
            </div>
          </div>
        </div>
      </div>
    </section>
  );
};

export default MobileAppCTA;
