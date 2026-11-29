import React from 'react';
import { useTranslation } from 'react-i18next';

/**
 * InstallmentBanner — Tamara & Tabby 0% interest monthly installment promo banner.
 */
export const InstallmentBanner = () => {
  const { t } = useTranslation();

  return (
    <section className="max-w-7xl mx-auto px-4 lg:px-6 mb-16">
      <div className="bg-gradient-to-r from-teal-600 to-emerald-600 rounded-2xl p-8 md:p-12 flex flex-col md:flex-row items-center justify-between gap-6 overflow-hidden relative">
        {/* Decorative circles */}
        <div className="absolute -top-10 -right-10 w-40 h-40 bg-white/10 rounded-full" />
        <div className="absolute -bottom-8 -left-8 w-32 h-32 bg-white/5 rounded-full" />

        <div className="relative z-10">
          <div className="flex items-center gap-2 mb-3">
            <span className="material-symbols-outlined text-white text-2xl">payments</span>
            <span className="bg-white/20 text-white text-xs font-bold px-3 py-1 rounded-full uppercase tracking-wide">
              {t('installment.badge')}
            </span>
          </div>
          <h3 className="text-white font-bold text-xl md:text-2xl font-manrope mb-2">
            {t('installment.title')}
          </h3>
          <p className="text-white/80 text-sm max-w-lg">
            {t('installment.description')}
          </p>
        </div>
        <button className="relative z-10 bg-white text-teal-700 px-8 py-3.5 rounded-xl text-sm font-bold hover:bg-white/90 transition-colors whitespace-nowrap shadow-lg">
          {t('installment.button')}
        </button>
      </div>
    </section>
  );
};

export default InstallmentBanner;
