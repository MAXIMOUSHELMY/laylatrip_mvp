import React from "react";
import { useTranslation } from "react-i18next";

/**
 * AuthHeroPanel — Reusable left hero panel for authentication screens.
 * Preserves exact gradient, background image, typography and trust elements.
 */
export const AuthHeroPanel = ({
  badge,
  subtitle,
  title,
  description,
  memberRole,
}) => {
  const { t } = useTranslation();

  const finalBadge = badge || t('auth.heroBadge');
  const finalSubtitle = subtitle || t('auth.heroSubtitle');
  const finalTitle = title || t('auth.heroSignInTitle');
  const finalDescription = description || t('auth.heroSignInDesc');
  const finalMemberRole = memberRole || t('auth.goldMember');

  return (
    <div
      className="hidden lg:flex lg:w-[45%] relative flex-col justify-between p-10 text-white overflow-hidden"
      style={{
        background:
          "linear-gradient(160deg, rgba(0,30,70,0.92) 0%, rgba(0,90,182,0.88) 50%, rgba(4,114,227,0.85) 100%)",
      }}
    >
      {/* background image layer */}
      <div
        className="absolute inset-0 -z-10 bg-cover bg-center"
        style={{
          backgroundImage:
            "url('https://images.unsplash.com/photo-1512453979798-5ea266f8880c?w=1200&q=80')",
        }}
      />

      {/* top content */}
      <div>
        <span className="inline-block bg-white/15 backdrop-blur-md text-xs font-semibold tracking-widest px-4 py-2 rounded-full border border-white/20 mb-8">
          {finalBadge}
        </span>
        <p className="text-[11px] tracking-[0.25em] text-blue-200 mb-4 uppercase">
          {finalSubtitle}
        </p>
        <h1 className="text-4xl font-extrabold leading-tight mb-4 whitespace-pre-line">{finalTitle}</h1>
        <p className="text-blue-100 text-sm leading-relaxed max-w-md">
          {finalDescription}
        </p>
      </div>

      {/* trust badges & testimonial */}
      <div className="space-y-6">
        <div className="flex flex-wrap gap-3 text-xs">
          <span className="bg-white/10 backdrop-blur px-3 py-1.5 rounded-full border border-white/15">
            {t('auth.ratingBadge')}
          </span>
          <span className="bg-white/10 backdrop-blur px-3 py-1.5 rounded-full border border-white/15">
            {t('auth.airlinesBadge')}
          </span>
          <span className="bg-white/10 backdrop-blur px-3 py-1.5 rounded-full border border-white/15">
            {t('auth.certifiedBadge')}
          </span>
        </div>

        {/* testimonial card */}
        <div className="bg-white/10 backdrop-blur-lg rounded-2xl p-5 border border-white/15 max-w-md">
          <div className="flex items-center gap-3 mb-3">
            <div className="w-10 h-10 rounded-full bg-blue-400/50 flex items-center justify-center text-sm font-bold">
              LH
            </div>
            <div>
              <p className="text-sm font-semibold">Layla H. · Riyadh</p>
              <p className="text-[11px] text-blue-200">{finalMemberRole}</p>
            </div>
          </div>
          <p className="text-sm text-blue-100 italic leading-relaxed">
            {t('auth.testimonial')}
          </p>
        </div>
      </div>
    </div>
  );
};

export default AuthHeroPanel;
