import React from 'react';
import { useTranslation } from 'react-i18next';
import { PLATFORM_FEATURES } from '../../constants';

/**
 * PlatformFeatures — Pillars engineered for seamless Gulf travel.
 */
export const PlatformFeatures = () => {
  const { t } = useTranslation();

  const getFeatureData = (icon, defaultTitle, defaultDesc) => {
    switch (icon) {
      case 'bolt':
        return {
          title: t('platform.instantTitle'),
          description: t('platform.instantDesc'),
        };
      case 'workspace_premium':
        return {
          title: t('platform.promiseTitle'),
          description: t('platform.promiseDesc'),
        };
      case 'account_balance':
        return {
          title: t('platform.paymentsTitle'),
          description: t('platform.paymentsDesc'),
        };
      case 'headset_mic':
        return {
          title: t('platform.conciergeTitle'),
          description: t('platform.conciergeDesc'),
        };
      default:
        return { title: defaultTitle, description: defaultDesc };
    }
  };

  return (
    <section className="bg-surface-container-low py-16 mb-16">
      <div className="max-w-7xl mx-auto px-4 lg:px-6">
        <div className="text-center mb-10">
          <h2 className="text-2xl font-bold font-manrope text-on-surface mb-2">
            {t('platform.title')}
          </h2>
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-6">
          {PLATFORM_FEATURES.map((feature) => {
            const data = getFeatureData(feature.icon, feature.title, feature.description);
            return (
              <div key={feature.title} className="text-center">
                <div className="w-16 h-16 mx-auto mb-4 rounded-2xl bg-primary/10 flex items-center justify-center">
                  <span className="material-symbols-outlined text-primary text-3xl">{feature.icon}</span>
                </div>
                <h3 className="font-bold text-on-surface text-sm mb-1.5">{data.title}</h3>
                <p className="text-on-surface-variant text-xs leading-relaxed">{data.description}</p>
              </div>
            );
          })}
        </div>
      </div>
    </section>
  );
};

export default PlatformFeatures;
