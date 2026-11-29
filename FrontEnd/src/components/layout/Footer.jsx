import React, { useState } from 'react';
import { Link } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { FOOTER_COLUMNS, SOCIAL_LINKS, PAYMENT_METHODS, REGIONS } from '../../constants';

/**
 * Footer — Comprehensive footer for LaylaTrip with navigation columns,
 * social links, payment methods, newsletter subscription, and regional flybar.
 */
const Footer = () => {
  const { t } = useTranslation();
  const [email, setEmail] = useState('');
  const [subscribed, setSubscribed] = useState(false);

  /**
   * Handle newsletter subscription.
   * @param {React.FormEvent} e - Form submit event
   */
  const handleSubscribe = (e) => {
    e.preventDefault();
    if (email.trim()) {
      setSubscribed(true);
      setEmail('');
      setTimeout(() => setSubscribed(false), 3000);
    }
  };

  return (
    <footer className="bg-[#1b3150] text-white">
      {/* Newsletter Section */}
      <div className="border-b border-white/10">
        <div className="max-w-7xl mx-auto px-4 lg:px-6 py-10">
          <div className="flex flex-col md:flex-row items-center justify-between gap-6">
            <div>
              <h3 className="text-xl font-bold font-manrope">
                {t('footer.stayUpdated')}
              </h3>
              <p className="text-white/60 text-sm mt-1">
                {t('footer.stayUpdatedDesc')}
              </p>
            </div>
            <form onSubmit={handleSubscribe} className="flex w-full md:w-auto gap-2">
              <input
                type="email"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                placeholder={t('footer.emailPlaceholder')}
                className="w-full md:w-72 px-4 py-3 rounded-xl bg-white/10 border border-white/20 text-white placeholder-white/40 text-sm focus:outline-none focus:border-white/50 focus:ring-1 focus:ring-white/30 transition-colors"
                required
              />
              <button
                type="submit"
                className="px-6 py-3 bg-primary hover:bg-primary-container text-white rounded-xl text-sm font-semibold transition-colors whitespace-nowrap"
              >
                {subscribed ? t('footer.subscribed') : t('footer.subscribe')}
              </button>
            </form>
          </div>
        </div>
      </div>

      {/* Main Footer Grid */}
      <div className="max-w-7xl mx-auto px-4 lg:px-6 py-12">
        <div className="grid grid-cols-2 md:grid-cols-3 lg:grid-cols-5 gap-8">
          {FOOTER_COLUMNS.map((column) => (
            <div key={column.title}>
              <h4 className="font-semibold text-sm uppercase tracking-wider mb-4 text-white/90">
                {column.key ? t(`footer.${column.key}`, column.title) : column.title}
              </h4>
              <ul className="space-y-2.5">
                {column.links.map((link) => (
                  <li key={link.label}>
                    {link.href.startsWith('/') ? (
                      <Link
                        to={link.href}
                        className="text-white/60 hover:text-white text-sm transition-colors"
                      >
                        {link.key ? t(`footer.links.${link.key}`, link.label) : link.label}
                      </Link>
                    ) : (
                      <a
                        href={link.href}
                        className="text-white/60 hover:text-white text-sm transition-colors"
                      >
                        {link.key ? t(`footer.links.${link.key}`, link.label) : link.label}
                      </a>
                    )}
                  </li>
                ))}
              </ul>
            </div>
          ))}

          {/* Connect With Us */}
          <div>
            <h4 className="font-semibold text-sm uppercase tracking-wider mb-4 text-white/90">
              {t('footer.connectWithUs')}
            </h4>
            <div className="flex flex-wrap gap-2 mb-5">
              {SOCIAL_LINKS.map((social) => (
                <a
                  key={social.label}
                  href={social.href}
                  aria-label={social.label}
                  className="w-9 h-9 rounded-lg bg-white/10 hover:bg-white/20 flex items-center justify-center text-sm transition-colors"
                >
                  {social.icon}
                </a>
              ))}
            </div>

            {/* IATA Badge */}
            <div className="inline-flex items-center gap-2 bg-white/10 rounded-lg px-3 py-2 mb-5">
              <span className="material-symbols-outlined text-lg text-green-400">verified</span>
              <span className="text-xs font-semibold text-white/80">{t('footer.iataCertified')}</span>
            </div>

            {/* Payment Methods */}
            <div>
              <p className="text-white/40 text-xs mb-2 uppercase tracking-wider">{t('footer.weAccept')}</p>
              <div className="flex flex-wrap gap-1.5">
                {PAYMENT_METHODS.map((method) => (
                  <span
                    key={method}
                    className="px-2 py-1 bg-white/10 rounded text-[10px] font-medium text-white/70"
                  >
                    {method}
                  </span>
                ))}
              </div>
            </div>
          </div>
        </div>
      </div>

      {/* Copyright Bar */}
      <div className="border-t border-white/10">
        <div className="max-w-7xl mx-auto px-4 lg:px-6 py-4 flex flex-col sm:flex-row items-center justify-between gap-3">
          <p className="text-white/40 text-xs">
            {t('footer.copyright')}
          </p>
          <div className="flex items-center gap-4 text-white/40 text-xs">
            <a href="/terms" className="hover:text-white/70 transition-colors">{t('footer.terms')}</a>
            <a href="/privacy" className="hover:text-white/70 transition-colors">{t('footer.privacy')}</a>
            <a href="/cookies" className="hover:text-white/70 transition-colors">{t('footer.cookies')}</a>
          </div>
        </div>
      </div>

      {/* Regional Flybar */}
      <div className="bg-[#152640]">
        <div className="max-w-7xl mx-auto px-4 lg:px-6 py-3">
          <div className="flex items-center justify-center gap-4 flex-wrap">
            <span className="text-white/40 text-xs ltr:mr-2 rtl:ml-2">{t('footer.availableIn')}</span>
            {REGIONS.map((region) => (
              <button
                key={region.code}
                className="flex items-center gap-1.5 text-white/60 hover:text-white text-xs transition-colors"
                title={region.name}
              >
                <span className="text-base">{region.flag}</span>
                <span className="hidden sm:inline">{region.name}</span>
              </button>
            ))}
          </div>
        </div>
      </div>
    </footer>
  );
};

export default Footer;
