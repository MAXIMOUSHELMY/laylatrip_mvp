import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { authService } from '../../services/authService';

/**
 * Social authentication buttons for Google and Apple.
 * Connects to Google OAuth / backend OAuth endpoints when configured, and
 * provides a clean frontend preview modal when the backend is not yet hosted.
 */
export const SocialAuthButtons = ({ onGoogleClick, onAppleClick }) => {
  const { t, i18n } = useTranslation();
  const navigate = useNavigate();
  const lang = (i18n.language || 'en').split('-')[0].toLowerCase();
  const isAr = lang === 'ar';
  const isHi = lang === 'hi';

  const [busyProvider, setBusyProvider] = useState(null);
  const [error, setError] = useState('');
  const googleConfigured = Boolean(process.env.REACT_APP_GOOGLE_CLIENT_ID);
  const appleConfigured = Boolean(process.env.REACT_APP_APPLE_CLIENT_ID);

  const handleSocialClick = async (provider, customHandler) => {
    if (customHandler) {
      customHandler();
      return;
    }

    setBusyProvider(provider);
    try {
      const url = provider === 'google' && googleConfigured
        ? await authService.getGoogleOAuthUrl()
        : authService.getOAuthRedirectUrl(provider);
      if (provider === 'google' && url.startsWith('https://accounts.google.com')) {
        window.location.href = url;
        return;
      }

      setError(isAr ? 'تسجيل الدخول الاجتماعي غير مفعّل حاليًا' : 'Social sign-in is not configured yet');
    } finally {
      setBusyProvider(null);
    }
  };


  return (
    <>
      <div className="flex gap-3 mb-5">
        <button
          type="button"
          disabled={busyProvider !== null || !googleConfigured}
          onClick={() => handleSocialClick('google', onGoogleClick)}
          className="flex-1 flex items-center justify-center gap-2 border border-[#c1c6d6] rounded-xl py-2.5 text-xs sm:text-sm font-medium text-[#021c3a] hover:bg-gray-50 transition whitespace-nowrap disabled:opacity-60"
        >
          <svg className="w-5 h-5 shrink-0" viewBox="0 0 48 48">
            <path fill="#FFC107" d="M43.6 20.1H42V20H24v8h11.3C33.6 33.4 29.2 36 24 36c-6.6 0-12-5.4-12-12s5.4-12 12-12c3 0 5.8 1.1 7.9 3l5.7-5.7C33.9 5.8 29.2 4 24 4 12.9 4 4 12.9 4 24s8.9 20 20 20 20-8.9 20-20c0-1.3-.2-2.7-.4-3.9z"/>
            <path fill="#FF3D00" d="M6.3 14.7l6.6 4.8C14.5 15.5 18.8 12 24 12c3 0 5.8 1.1 7.9 3l5.7-5.7C33.9 5.8 29.2 4 24 4 16.3 4 9.7 8.3 6.3 14.7z"/>
            <path fill="#4CAF50" d="M24 44c5 0 9.5-1.7 13.1-4.5l-6.1-5.2C29.1 35.7 26.7 36 24 36c-5.2 0-9.6-2.6-11.3-8l-6.5 5C9.5 39.6 16.2 44 24 44z"/>
            <path fill="#1976D2" d="M43.6 20.1H42V20H24v8h11.3c-.8 2.2-2.2 4.1-4 5.4l6.1 5.2C36.9 39 44 34 44 24c0-1.3-.2-2.7-.4-3.9z"/>
          </svg>
          <span>
            {busyProvider === 'google'
              ? isHi ? 'कनेक्ट हो रहा है...' : isAr ? 'جاري الاتصال...' : 'Connecting...'
              : t('auth.continueGoogle')}
          </span>
        </button>

        {appleConfigured && (<button
          type="button"
          disabled={busyProvider !== null}
          onClick={() => handleSocialClick('apple', onAppleClick)}
          className="flex-1 flex items-center justify-center gap-2 border border-[#c1c6d6] rounded-xl py-2.5 text-xs sm:text-sm font-medium text-[#021c3a] hover:bg-gray-50 transition whitespace-nowrap disabled:opacity-60"
        >
          <svg className="w-5 h-5 shrink-0" viewBox="0 0 24 24" fill="currentColor">
            <path d="M17.05 20.28c-.98.95-2.05.88-3.08.4-1.09-.5-2.08-.48-3.24 0-1.44.62-2.2.44-3.06-.4C2.79 15.25 3.51 7.59 9.05 7.31c1.35.07 2.29.74 3.08.8 1.18-.24 2.31-.93 3.57-.84 1.51.12 2.65.72 3.4 1.8-3.12 1.87-2.38 5.98.48 7.13-.57 1.5-1.31 2.99-2.54 4.09zM12.03 7.25c-.15-2.23 1.66-4.07 3.74-4.25.29 2.58-2.34 4.5-3.74 4.25z"/>
          </svg>
          <span>
            {busyProvider === 'apple'
              ? isHi ? 'कनेक्ट हो रहा है...' : isAr ? 'جاري الاتصال...' : 'Connecting...'
              : t('auth.continueApple')}
          </span>
        </button>)}
      </div>

      {error && <p className="text-xs text-red-600 mb-3">{error}</p>}
    </>
  );
};

export default SocialAuthButtons;
