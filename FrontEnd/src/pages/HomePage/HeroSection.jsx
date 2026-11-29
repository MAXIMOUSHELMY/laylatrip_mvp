import React from 'react';
import { useTranslation } from 'react-i18next';

/**
 * HeroSection — Top hero banner with trust badge, main headline, and promo code.
 */
export const HeroSection = () => {
  const { t } = useTranslation();

  return (
    <section className="relative pt-[calc(4rem+2rem)] pb-32 md:pb-40 overflow-hidden">
      {/* Background Image */}
      <div className="absolute inset-0">
        <img
          src="https://picsum.photos/1920/800?random=1"
          alt="Hero background"
          className="w-full h-full object-cover"
        />
        <div className="absolute inset-0 bg-gradient-to-b from-[#021c3a]/70 via-[#021c3a]/50 to-[#021c3a]/80" />
      </div>

      <div className="relative z-10 max-w-7xl mx-auto px-4 lg:px-6 pt-12 md:pt-20">
        {/* Trust Pill */}
        <div className="flex justify-center mb-6">
          <div className="inline-flex items-center gap-2 bg-white/15 backdrop-blur-sm border border-white/20 rounded-full px-5 py-2 text-white text-sm">
            <span>⭐</span>
            <span>{t('hero.trustPill')}</span>
            <span className="w-px h-4 bg-white/30" />
            <span className="text-green-300 font-semibold text-xs uppercase tracking-wide">
              {t('hero.iataCertified')}
            </span>
          </div>
        </div>

        {/* Headline */}
        <h1 className="text-center text-white font-manrope font-extrabold text-4xl sm:text-5xl md:text-6xl lg:text-7xl uppercase tracking-tight mb-5">
          {t('hero.title')}
        </h1>

        {/* Subtitle */}
        <p className="text-center text-white/80 text-base sm:text-lg max-w-2xl mx-auto mb-8 leading-relaxed">
          {t('hero.subtitle')}
        </p>

        {/* Promo Banner */}
        <div className="flex justify-center">
          <div className="inline-flex items-center gap-3 bg-gradient-to-r from-amber-500/90 to-orange-500/90 backdrop-blur-sm rounded-xl px-5 py-3 text-white text-sm font-medium animate-pulse-gentle">
            <span className="material-symbols-outlined text-lg">local_offer</span>
            <span>
              <strong>{t('hero.offerTitle')}</strong> {t('hero.offerDesc')}
            </span>
          </div>
        </div>
      </div>
    </section>
  );
};

export default HeroSection;
