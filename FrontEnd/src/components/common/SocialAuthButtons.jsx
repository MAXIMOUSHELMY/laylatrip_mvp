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
  const [previewProvider, setPreviewProvider] = useState(null);
  const [demoEmail, setDemoEmail] = useState('layla.traveler@gmail.com');

  const handleSocialClick = async (provider, customHandler) => {
    if (customHandler) {
      customHandler();
      return;
    }

    setBusyProvider(provider);
    try {
      const url = authService.getOAuthRedirectUrl(provider);
      if (provider === 'google' && url.startsWith('https://accounts.google.com')) {
        window.location.href = url;
        return;
      }

      const { available } = await authService.checkOAuthBackendAvailable(provider);
      if (available) {
        window.location.href = url;
        return;
      }

      // Backend OAuth not hosted/reachable yet -> open frontend OAuth preview modal
      setPreviewProvider(provider);
    } finally {
      setBusyProvider(null);
    }
  };

  const handleDemoComplete = (withOtp) => {
    const cleanEmail = (demoEmail || 'layla.traveler@gmail.com').trim();
    const demoToken = `demo-${previewProvider}-oauth-token`;
    authService.setToken(demoToken, null);
    localStorage.setItem('userEmail', cleanEmail);
    localStorage.setItem(
      'userFullName',
      previewProvider === 'apple' ? 'Apple Traveler' : 'Google Traveler'
    );
    setPreviewProvider(null);

    if (withOtp) {
      navigate('/verify-otp', { state: { email: cleanEmail } });
    } else {
      navigate('/');
    }
  };

  return (
    <>
      <div className="flex gap-3 mb-5">
        <button
          type="button"
          disabled={busyProvider !== null}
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

        <button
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
        </button>
      </div>

      {/* OAuth Frontend Preview Modal (when backend OAuth is not yet hosted) */}
      {previewProvider && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 backdrop-blur-sm p-4">
          <div className="bg-white rounded-3xl max-w-md w-full p-6 shadow-2xl space-y-4">
            <div className="flex items-center justify-between border-b border-gray-100 pb-3">
              <div className="flex items-center gap-2.5">
                <span className="w-8 h-8 rounded-full bg-blue-50 text-[#005ab6] flex items-center justify-center font-bold text-sm">
                  {previewProvider === 'google' ? 'G' : ''}
                </span>
                <h3 className="font-bold text-base text-[#021c3a]">
                  {previewProvider === 'google'
                    ? isHi ? 'Google साइन इन (पूर्वावलोकन)' : isAr ? 'تسجيل الدخول عبر جوجل (معاينة الواجهة)' : 'Continue with Google (Frontend Preview)'
                    : isHi ? 'Apple साइन इन (पूर्वावलोकन)' : isAr ? 'تسجيل الدخول عبر أبل (معاينة الواجهة)' : 'Continue with Apple (Frontend Preview)'}
                </h3>
              </div>
              <button
                type="button"
                onClick={() => setPreviewProvider(null)}
                className="p-1 rounded-full hover:bg-gray-100 text-gray-500"
              >
                <span className="material-symbols-outlined text-xl">close</span>
              </button>
            </div>

            <p className="text-xs text-[#414753] leading-relaxed bg-blue-50/70 border border-blue-100 rounded-xl p-3">
              {isHi
                ? 'फ्रंटएंड /api/auth/oauth/google और /oauth/callback से जुड़ा है। चूंकि बैकएंड अभी होस्ट नहीं है, आप नीचे दिए गए विकल्प से प्रवाह का परीक्षण कर सकते हैं।'
                : isAr
                ? 'الفرونت إند مربوط وجاهز على /api/auth/oauth/google و /oauth/callback. وبما إن الباك إند لسه مش مرفوع، تقدر تجرب المسار بالكامل من هنا:'
                : 'Frontend OAuth & /oauth/callback are wired. Since the backend OAuth server is not hosted yet, you can preview the complete flow below:'}
            </p>

            <div>
              <label className="block text-xs font-semibold text-[#021c3a] mb-1">
                {isHi ? 'डेमो ईमेल' : isAr ? 'البريد التجريبي' : 'Account Email'}
              </label>
              <input
                type="email"
                value={demoEmail}
                onChange={(e) => setDemoEmail(e.target.value)}
                className="w-full px-3.5 py-2.5 rounded-xl border border-[#c1c6d6] text-sm focus:outline-none focus:border-[#005ab6]"
              />
            </div>

            <div className="space-y-2 pt-1">
              <button
                type="button"
                onClick={() => handleDemoComplete(false)}
                className="w-full py-2.5 rounded-xl bg-[#005ab6] hover:bg-[#004494] text-white text-sm font-bold transition"
              >
                {isHi ? 'सीधे साइन इन पूरा करें' : isAr ? 'إتمام الدخول مباشرة (معاينة)' : 'Complete Sign-In Preview'}
              </button>
              <button
                type="button"
                onClick={() => handleDemoComplete(true)}
                className="w-full py-2.5 rounded-xl border border-[#005ab6] text-[#005ab6] hover:bg-blue-50 text-xs font-bold transition"
              >
                {isHi ? 'OTP सत्यापन स्क्रीन के साथ टेस्ट करें' : isAr ? 'تجربة التحويل لصفحة الـ OTP' : 'Test Flow with OTP Verification'}
              </button>
            </div>
          </div>
        </div>
      )}
    </>
  );
};

export default SocialAuthButtons;
