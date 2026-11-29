import React, { useState } from 'react';
import { useTranslation } from 'react-i18next';

/**
 * NewsletterSection — Email subscription box for private escapes and fare drops.
 */
export const NewsletterSection = ({ onSubscribe }) => {
  const { t } = useTranslation();
  const [email, setEmail] = useState('');

  const handleSubmit = (e) => {
    e.preventDefault();
    if (onSubscribe) {
      onSubscribe(email);
    } else {
      console.log('Newsletter subscribe:', email);
    }
    setEmail('');
  };

  return (
    <section className="max-w-7xl mx-auto px-4 lg:px-6 mb-16">
      <div className="bg-white border border-outline-variant/50 rounded-2xl p-8 md:p-12 text-center">
        <span className="material-symbols-outlined text-primary text-4xl mb-4">mark_email_read</span>
        <h3 className="text-xl md:text-2xl font-bold font-manrope text-on-surface mb-2">
          {t('newsletter.title')}
        </h3>
        <p className="text-on-surface-variant text-sm max-w-md mx-auto mb-6">
          {t('newsletter.description')}
        </p>
        <form
          onSubmit={handleSubmit}
          className="flex flex-col sm:flex-row items-center justify-center gap-3 max-w-lg mx-auto"
        >
          <input
            type="email"
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            placeholder={t('newsletter.placeholder')}
            className="w-full px-5 py-3.5 rounded-xl border border-outline-variant text-sm text-on-surface placeholder-on-surface-variant/50 focus:outline-none focus:ring-2 focus:ring-primary/30 focus:border-primary transition-colors"
            required
          />
          <button
            type="submit"
            className="w-full sm:w-auto bg-primary hover:bg-primary-container text-white px-8 py-3.5 rounded-xl text-sm font-bold transition-colors whitespace-nowrap"
          >
            {t('newsletter.subscribeBtn')}
          </button>
        </form>
      </div>
    </section>
  );
};

export default NewsletterSection;
