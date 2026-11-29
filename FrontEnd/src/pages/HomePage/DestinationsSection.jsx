import React, { useState } from 'react';
import { useTranslation } from 'react-i18next';
import { DESTINATIONS } from '../../constants';

/**
 * DestinationsSection — Showcase of trending destinations with grid/slides toggle view.
 */
export const DestinationsSection = () => {
  const { t } = useTranslation();
  const [destView, setDestView] = useState('grid');

  return (
    <section className="max-w-7xl mx-auto px-4 lg:px-6 mb-16">
      <div className="flex flex-col sm:flex-row items-start sm:items-center justify-between gap-4 mb-6">
        <div>
          <h2 className="text-2xl font-bold font-manrope text-on-surface mb-1">
            {t('destinations.title')}
          </h2>
          <p className="text-on-surface-variant text-sm">
            {t('destinations.subtitle')}
          </p>
        </div>

        {/* View Toggles */}
        <div className="flex items-center bg-surface-container rounded-xl p-1">
          <button
            onClick={() => setDestView('grid')}
            className={`p-2 rounded-lg transition-colors ${
              destView === 'grid' ? 'bg-white shadow-sm text-primary' : 'text-on-surface-variant'
            }`}
            aria-label={t('destinations.gridView')}
          >
            <span className="material-symbols-outlined text-xl">grid_view</span>
          </button>
          <button
            onClick={() => setDestView('slides')}
            className={`p-2 rounded-lg transition-colors ${
              destView === 'slides' ? 'bg-white shadow-sm text-primary' : 'text-on-surface-variant'
            }`}
            aria-label={t('destinations.slidesView')}
          >
            <span className="material-symbols-outlined text-xl">view_carousel</span>
          </button>
        </div>
      </div>

      {/* Destination Cards */}
      <div
        className={
          destView === 'grid'
            ? 'grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-4 gap-4'
            : 'flex gap-4 overflow-x-auto pb-4 snap-x snap-mandatory scrollbar-hide'
        }
      >
        {DESTINATIONS.map((dest) => (
          <div
            key={dest.id}
            className={`relative rounded-2xl overflow-hidden group cursor-pointer ${
              destView === 'slides' ? 'min-w-[260px] snap-start' : ''
            }`}
          >
            <div className="aspect-[3/4] relative">
              <img
                src={dest.image}
                alt={dest.name}
                className="w-full h-full object-cover group-hover:scale-105 transition-transform duration-500"
              />
              <div className="absolute inset-0 bg-gradient-to-t from-black/70 via-transparent to-transparent" />
              <div className="absolute bottom-0 left-0 right-0 p-4">
                <h3 className="text-white font-bold text-lg">{dest.name}</h3>
                <p className="text-white/70 text-xs">{dest.country}</p>
                <p className="text-white text-sm mt-1">
                  {t('common.from')}{' '}
                  <span className="font-bold text-lg font-manrope">
                    {t('common.sar')} {dest.price.toLocaleString()}
                  </span>
                </p>
              </div>
            </div>
          </div>
        ))}
      </div>
    </section>
  );
};

export default DestinationsSection;
