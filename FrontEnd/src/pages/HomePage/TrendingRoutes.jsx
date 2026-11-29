import React, { useState } from 'react';
import { useTranslation } from 'react-i18next';
import { ROUTE_FILTERS, TRENDING_ROUTES } from '../../constants';

/**
 * TrendingRoutes — Lowest fares and package breakdowns for Gulf Domestic, International, and Business Class.
 */
export const TrendingRoutes = () => {
  const { t } = useTranslation();
  const [activeRouteFilter, setActiveRouteFilter] = useState('domestic');

  const getFilterLabel = (id, fallback) => {
    switch (id) {
      case 'domestic':
        return t('trendingRoutes.domestic');
      case 'international':
        return t('trendingRoutes.international');
      case 'business':
        return t('trendingRoutes.business');
      default:
        return fallback;
    }
  };

  return (
    <section className="bg-surface-container-low py-16 mb-16">
      <div className="max-w-7xl mx-auto px-4 lg:px-6">
        <div className="text-center mb-8">
          <h2 className="text-2xl font-bold font-manrope text-on-surface mb-2">
            {t('trendingRoutes.title')}
          </h2>
          <p className="text-on-surface-variant text-sm max-w-lg mx-auto">
            {t('trendingRoutes.subtitle')}
          </p>
        </div>

        {/* Filter Tabs */}
        <div className="flex justify-center gap-2 mb-8">
          {ROUTE_FILTERS.map((filter) => (
            <button
              key={filter.id}
              onClick={() => setActiveRouteFilter(filter.id)}
              className={`px-5 py-2 rounded-full text-sm font-medium transition-colors ${
                activeRouteFilter === filter.id
                  ? 'bg-primary text-white'
                  : 'bg-white text-on-surface-variant hover:bg-surface-container-high border border-outline-variant'
              }`}
            >
              {getFilterLabel(filter.id, filter.label)}
            </button>
          ))}
        </div>

        {/* Route Cards */}
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
          {TRENDING_ROUTES.map((route) => (
            <div
              key={route.id}
              className="bg-white rounded-2xl border border-outline-variant/50 p-5 hover:shadow-lg hover:border-primary/20 transition-all cursor-pointer group"
            >
              {/* Route Header */}
              <div className="flex items-center justify-between mb-4">
                <div className="flex items-center gap-2">
                  <span className="font-bold text-on-surface text-lg font-manrope">{route.from}</span>
                  <span className="material-symbols-outlined text-primary text-sm rtl-flip">arrow_forward</span>
                  <span className="font-bold text-on-surface text-lg font-manrope">{route.to}</span>
                </div>
                <span className="text-xs text-on-surface-variant bg-surface-container px-2 py-1 rounded-lg">
                  {route.airline}
                </span>
              </div>

              {/* Route Cities */}
              <p className="text-xs text-on-surface-variant mb-4">
                {route.fromCity} <span className="inline-block rtl-flip">→</span> {route.toCity}
              </p>

              {/* Pricing */}
              <div className="space-y-2 border-t border-outline-variant/50 pt-3">
                <div className="flex items-center justify-between text-xs">
                  <span className="text-on-surface-variant flex items-center gap-1">
                    <span className="material-symbols-outlined text-sm">flight</span>
                    {t('trendingRoutes.bestFlight')}
                  </span>
                  <span className="font-semibold text-on-surface">{t('common.sar')} {route.flightPrice.toLocaleString()}</span>
                </div>
                <div className="flex items-center justify-between text-xs">
                  <span className="text-on-surface-variant flex items-center gap-1">
                    <span className="material-symbols-outlined text-sm">hotel</span>
                    {t('trendingRoutes.bestHotel')}
                  </span>
                  <span className="font-semibold text-on-surface">{t('common.sar')} {route.hotelPrice.toLocaleString()}</span>
                </div>
                <div className="flex items-center justify-between text-sm border-t border-dashed border-outline-variant/50 pt-2">
                  <span className="text-on-surface-variant font-medium">{t('trendingRoutes.totalCombined')}</span>
                  <span className="font-bold text-primary text-base font-manrope">
                    {t('common.sar')} {route.totalPrice.toLocaleString()}
                  </span>
                </div>
              </div>
            </div>
          ))}
        </div>
      </div>
    </section>
  );
};

export default TrendingRoutes;
