import React, { useEffect, useState } from 'react';
import { useNavigate, useSearchParams, Link } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { authService } from '../../services/authService';

/**
 * OAuthCallbackPage — Handles OAuth2 redirects from Google/Apple or Spring Boot OAuth2 success handler.
 * Supports:
 * 1) Direct token params: ?token=...&refreshToken=...&email=...&fullName=...&requiresOtp=true
 * 2) Authorization code flow: ?code=...&provider=google (exchanged via POST /api/auth/oauth/{provider}/callback)
 * 3) Error param: ?error=...
 */
export default function OAuthCallbackPage() {
  const [searchParams] = useSearchParams();
  const navigate = useNavigate();
  const { i18n } = useTranslation();
  const lang = (i18n.language || 'en').split('-')[0].toLowerCase();
  const isAr = lang === 'ar';
  const isHi = lang === 'hi';

  const [error, setError] = useState('');

  useEffect(() => {
    let cancelled = false;

    const handleCallback = async () => {
      const oauthError = searchParams.get('error');
      if (oauthError) {
        if (!cancelled) setError(oauthError);
        return;
      }

      const provider = searchParams.get('provider') || 'google';
      const code = searchParams.get('code');
      const saved = JSON.parse(sessionStorage.getItem('googleOAuth') || '{}');
      sessionStorage.removeItem('googleOAuth');
      if (provider === 'google' && (!saved.state || searchParams.get('state') !== saved.state)) {
        if (!cancelled) setError(isAr ? 'انتهت جلسة تسجيل الدخول، حاول تاني' : 'Sign-in session expired, please try again');
        return;
      }

      try {
        let token; let refresh; let email; let fullName; let otpRequired = false;
        if (code) {
          const res = await authService.exchangeOAuthCode(provider, code, {
            codeVerifier: saved.verifier, nonce: saved.nonce,
          });
          token = res?.token || res?.accessToken;
          refresh = res?.refreshToken;
          email = res?.email || email;
          fullName = res?.fullName || fullName;
          otpRequired = Boolean(res?.requiresOtp);
        }

        if (!token) {
          throw new Error(
            isHi
              ? 'OAuth लॉगिन पूरा नहीं हो सका। कृपया पुनः प्रयास करें।'
              : isAr
              ? 'لم يكتمل تسجيل الدخول عبر الحساب الخارجي. يرجى المحاولة مرة أخرى.'
              : 'OAuth sign-in did not return an access token.'
          );
        }

        authService.setToken(token, refresh);
        if (email) localStorage.setItem('userEmail', email);
        if (fullName) localStorage.setItem('userFullName', fullName);

        if (!cancelled) {
          if (otpRequired) {
            navigate('/verify-otp', { replace: true, state: { email: email || '' } });
          } else {
            navigate('/', { replace: true });
          }
        }
      } catch (err) {
        if (!cancelled) {
          setError(
            err?.message ||
              (isHi
                ? 'प्रमाणीकरण विफल रहा।'
                : isAr
                ? 'تعذر إتمام تسجيل الدخول.'
                : 'Authentication failed.')
          );
        }
      }
    };

    handleCallback();
    return () => {
      cancelled = true;
    };
  }, [searchParams, navigate, isAr, isHi]);

  return (
    <div className="min-h-screen bg-[#f5f7fb] flex items-center justify-center p-6">
      <div className="bg-white rounded-3xl shadow-xl border border-[#c1c6d6]/40 max-w-md w-full p-8 text-center space-y-4">
        {error ? (
          <>
            <div className="w-14 h-14 rounded-full bg-red-100 text-red-600 flex items-center justify-center mx-auto">
              <span className="material-symbols-outlined text-3xl">error</span>
            </div>
            <h2 className="text-xl font-bold text-[#021c3a]">
              {isHi ? 'साइन इन विफल' : isAr ? 'تعذر تسجيل الدخول' : 'Sign-in Failed'}
            </h2>
            <p className="text-sm text-[#414753]">{error}</p>
            <Link
              to="/signin"
              className="inline-flex items-center justify-center px-6 py-2.5 rounded-xl bg-[#005ab6] text-white text-sm font-bold"
            >
              {isHi ? 'साइन इन पर लौटें' : isAr ? 'العودة لتسجيل الدخول' : 'Back to Sign In'}
            </Link>
          </>
        ) : (
          <>
            <div className="w-12 h-12 rounded-full border-4 border-[#005ab6]/20 border-t-[#005ab6] animate-spin mx-auto" />
            <h2 className="text-lg font-bold text-[#021c3a]">
              {isHi
                ? 'आपके खाते से साइन इन हो रहा है...'
                : isAr
                ? 'جاري إتمام تسجيل الدخول...'
                : 'Completing your sign-in...'}
            </h2>
            <p className="text-xs text-[#717785]">
              {isHi
                ? 'कृपया प्रतीक्षा करें, हम आपका सत्र सत्यापित कर रहे हैं।'
                : isAr
                ? 'يرجى الانتظار لحظة بينما نتحقق من جلستك.'
                : 'Please wait a moment while we verify your session.'}
            </p>
          </>
        )}
      </div>
    </div>
  );
}
