import React from 'react';
import { useTranslation } from 'react-i18next';
import { TRAVEL_STORIES } from '../../constants';

/**
 * TravelStories — Editorial cards linking to LaylaTrip travel journal articles.
 */
export const TravelStories = () => {
  const { t } = useTranslation();

  return (
    <section className="max-w-7xl mx-auto px-4 lg:px-6 mb-16">
      <div className="flex items-center justify-between mb-6">
        <h2 className="text-2xl font-bold font-manrope text-on-surface">
          {t('travelStories.title')}
        </h2>
        <a
          href="/journal"
          className="hidden sm:flex items-center gap-1 text-primary text-sm font-semibold hover:underline"
        >
          {t('travelStories.readJournal')}
          <span className="material-symbols-outlined text-lg rtl-flip">arrow_forward</span>
        </a>
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-5">
        {TRAVEL_STORIES.map((story) => (
          <div
            key={story.id}
            className="bg-white rounded-2xl border border-outline-variant/50 overflow-hidden hover:shadow-lg hover:border-primary/20 transition-all group cursor-pointer"
          >
            <div className="h-44 overflow-hidden">
              <img
                src={story.image}
                alt={story.title}
                className="w-full h-full object-cover group-hover:scale-105 transition-transform duration-500"
              />
            </div>
            <div className="p-4">
              <span className="text-[10px] font-bold uppercase tracking-wider text-primary bg-primary/10 px-2 py-0.5 rounded-full">
                {story.category}
              </span>
              <h3 className="font-semibold text-on-surface text-sm mt-2 mb-3 line-clamp-2 leading-snug">
                {story.title}
              </h3>
              <a href="/journal" className="text-primary text-xs font-semibold flex items-center gap-1 hover:underline">
                {t('travelStories.readMore')}
                <span className="material-symbols-outlined text-sm rtl-flip">arrow_forward</span>
              </a>
            </div>
          </div>
        ))}
      </div>

      <div className="sm:hidden mt-4 text-center">
        <a href="/journal" className="text-primary text-sm font-semibold hover:underline inline-flex items-center gap-1">
          {t('travelStories.readJournal')}
          <span className="material-symbols-outlined text-lg rtl-flip">arrow_forward</span>
        </a>
      </div>
    </section>
  );
};

export default TravelStories;
