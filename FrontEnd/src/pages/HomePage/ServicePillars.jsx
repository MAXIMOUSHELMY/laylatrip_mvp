import React from 'react';
import { useTranslation } from 'react-i18next';
import { SERVICE_PILLARS } from '../../constants';

/**
 * ServicePillars — Grid highlighting verified hotels, airline partners, best rate guarantee, and 24/7 support.
 */
export const ServicePillars = () => {
  const { t } = useTranslation();

  const getPillarLabel = (icon, fallback) => {
    switch (icon) {
      case 'airlines':
        return t('pillars.airlines');
      case 'domain':
        return t('pillars.hotels');
      case 'verified_user':
        return t('pillars.bestRate');
      case 'support_agent':
        return t('pillars.support');
      default:
        return fallback;
    }
  };

  return (
    <section className="max-w-7xl mx-auto px-4 lg:px-6 mb-16">
      <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
        {SERVICE_PILLARS.map((pillar) => (
          <div
            key={pillar.label}
            className="bg-white rounded-2xl border border-outline-variant/50 p-6 text-center hover:shadow-lg hover:border-primary/20 transition-all group"
          >
            <div className="w-14 h-14 mx-auto mb-3 rounded-2xl bg-primary/10 flex items-center justify-center group-hover:bg-primary/15 transition-colors">
              <span className="material-symbols-outlined text-primary text-2xl">{pillar.icon}</span>
            </div>
            <p className="font-bold text-on-surface text-lg font-manrope">{pillar.value}</p>
            <p className="text-on-surface-variant text-sm mt-0.5">{getPillarLabel(pillar.icon, pillar.label)}</p>
          </div>
        ))}
      </div>
    </section>
  );
};

export default ServicePillars;
