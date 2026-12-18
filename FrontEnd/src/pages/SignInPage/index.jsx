import React, { useState } from 'react';
import { useNavigate, Link } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { authService } from '../../services/authService';
import { validateSignInForm } from '../../utils/validation';
import {
  AuthHeroPanel,
  SocialAuthButtons,
  SubmitButton,
} from '../../components/common';

/**
 * SignInPage — Split-layout sign-in page for LaylaTrip.
 * Left panel: hero / branding. Right panel: sign-in form.
 */
export default function SignInPage() {
  const navigate = useNavigate();
  const { t, i18n } = useTranslation();
  const isAr = (i18n.language || 'en').startsWith('ar');

  /* ---- form state ---- */
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [rememberDevice, setRememberDevice] = useState(false);
  const [loading, setLoading] = useState(false);
  const [errors, setErrors] = useState({});
  const [successToast, setSuccessToast] = useState(false);

  /* ---- submit handler ---- */
  const handleSubmit = async (e) => {
    e.preventDefault();
    const validation = validateSignInForm({ email, password }, t);
    if (!validation.isValid) {
      setErrors(validation.errors);
      return;
    }

    setLoading(true);
    setErrors({});
    try {
      const res = await authService.signIn({
        email: email.trim(),
        password,
      });
      const token = res?.token || res?.accessToken;
      if (token) {
        authService.setToken(token, res?.refreshToken);
        localStorage.setItem('userEmail', res?.email || email.trim());
        if (res?.fullName) localStorage.setItem('userFullName', res.fullName);
      }
      setSuccessToast(true);
      setTimeout(() => {
        if (res && res.emailVerified === false) {
          navigate('/verify-otp', { state: { email: email.trim() } });
        } else {
          navigate('/');
        }
      }, 900);
    } catch (err) {
      setErrors({ form: err?.message || t('validation.genericError') });
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="flex min-h-screen bg-white">
      {/* ===================== LEFT PANEL ===================== */}
      <AuthHeroPanel />

      {/* ===================== RIGHT PANEL ===================== */}
      <div className="w-full lg:w-[55%] flex flex-col">
        {/* top bar */}
        <div className="flex items-center justify-between px-6 py-4 border-b border-[#c1c6d6]/40">
          <Link
            to="/"
            className="flex items-center gap-1 text-xs font-semibold text-[#414753] hover:text-[#005ab6] transition"
          >
            <span className="material-symbols-outlined text-base rtl-flip">arrow_back</span>
            {t('auth.backHome')}
          </Link>
          <span className="text-xs text-[#717785] bg-gray-100 px-3 py-1.5 rounded-full">
            {t('common.currencyLang')}
          </span>
        </div>

        {/* form container */}
        <div className="flex-1 flex items-center justify-center px-6 py-10 overflow-y-auto">
          <div className="w-full max-w-md">
            {/* badge */}
            <span className="inline-block text-[11px] tracking-wider font-semibold text-[#005ab6] bg-blue-50 px-3 py-1.5 rounded-full mb-5">
              {t('auth.securityBadge')}
            </span>

            <h2 className="text-2xl font-bold text-[#021c3a] mb-1">
              {t('auth.signInTitle')}
            </h2>
            <p className="text-sm text-[#414753] mb-6">
              {t('auth.signInSubtitle')}
            </p>

            {/* success toast */}
            {successToast && (
              <div className="flex items-start gap-2 bg-emerald-50 border border-emerald-200 text-emerald-800 rounded-xl p-4 mb-5 text-sm animate-fade-in">
                <span className="material-symbols-outlined text-emerald-600 mt-0.5">check_circle</span>
                <span>
                  {t('auth.signInToast')}
                </span>
              </div>
            )}

            {/* form error */}
            {errors.form && (
              <div className="bg-red-50 border border-red-200 text-red-700 rounded-xl p-4 mb-5 text-sm">
                {errors.form}
              </div>
            )}

            {/* social buttons */}
            <SocialAuthButtons />

            {/* divider */}
            <div className="flex items-center gap-3 mb-5">
              <div className="flex-1 h-px bg-[#c1c6d6]/60" />
              <span className="text-[11px] text-[#717785] font-medium tracking-wider whitespace-nowrap">
                {t('auth.orCredentials')}
              </span>
              <div className="flex-1 h-px bg-[#c1c6d6]/60" />
            </div>

            {/* form */}
            <form onSubmit={handleSubmit} className="space-y-4">
              {/* email */}
              <div>
                <label className="block text-sm font-semibold text-[#021c3a] mb-1">
                  {t('auth.emailLabel')}
                </label>
                <p className="text-[11px] text-[#717785] mb-1.5">
                  {t('auth.emailSubtext')}
                </p>
                <div className="relative">
                  <span className="material-symbols-outlined absolute ltr:left-3 rtl:right-3 top-1/2 -translate-y-1/2 text-[#717785] text-lg">
                    mail
                  </span>
                  <input
                    type="email"
                    value={email}
                    onChange={(e) => {
                      setEmail(e.target.value);
                      if (errors.email) setErrors((p) => ({ ...p, email: '' }));
                    }}
                    placeholder={t('auth.emailPlaceholder')}
                    className={`w-full ltr:pl-10 ltr:pr-4 rtl:pr-10 rtl:pl-4 py-2.5 rounded-xl border text-sm outline-none transition focus:ring-2 focus:ring-[#005ab6]/30 ${
                      errors.email
                        ? 'border-red-400 bg-red-50/50'
                        : 'border-[#c1c6d6] bg-white'
                    }`}
                  />
                </div>
                {errors.email && (
                  <p className="text-xs text-red-500 mt-1">{errors.email}</p>
                )}
              </div>

              {/* password */}
              <div>
                <label className="block text-sm font-semibold text-[#021c3a] mb-1">
                  {t('auth.passwordLabel', isAr ? 'كلمة المرور' : 'Password')}
                </label>
                <div className="relative">
                  <span className="material-symbols-outlined absolute ltr:left-3 rtl:right-3 top-1/2 -translate-y-1/2 text-[#717785] text-lg">
                    lock
                  </span>
                  <input
                    type={showPassword ? 'text' : 'password'}
                    value={password}
                    onChange={(e) => {
                      setPassword(e.target.value);
                      if (errors.password) setErrors((p) => ({ ...p, password: '' }));
                    }}
                    placeholder={isAr ? 'أدخل كلمة المرور' : 'Enter your password'}
                    className={`w-full ltr:pl-10 ltr:pr-10 rtl:pr-10 rtl:pl-10 py-2.5 rounded-xl border text-sm outline-none transition focus:ring-2 focus:ring-[#005ab6]/30 ${
                      errors.password
                        ? 'border-red-400 bg-red-50/50'
                        : 'border-[#c1c6d6] bg-white'
                    }`}
                  />
                  <button
                    type="button"
                    onClick={() => setShowPassword(!showPassword)}
                    className="absolute ltr:right-3 rtl:left-3 top-1/2 -translate-y-1/2 text-[#717785] hover:text-[#021c3a]"
                  >
                    <span className="material-symbols-outlined text-lg">
                      {showPassword ? 'visibility_off' : 'visibility'}
                    </span>
                  </button>
                </div>
                <div className="text-end mt-1"><a href="/forgot-password" className="text-xs text-[#005ab6] font-semibold hover:underline">{t('auth.forgotPassword', isAr ? 'نسيت كلمة المرور؟' : 'Forgot password?')}</a></div>
                {errors.password && (
                  <p className="text-xs text-red-500 mt-1">{errors.password}</p>
                )}
              </div>

              {/* remember device */}
              <label className="flex items-center gap-2 cursor-pointer select-none">
                <input
                  type="checkbox"
                  checked={rememberDevice}
                  onChange={(e) => setRememberDevice(e.target.checked)}
                  className="w-4 h-4 rounded border-[#c1c6d6] text-[#005ab6] focus:ring-[#005ab6]/40"
                />
                <span className="text-sm text-[#414753]">
                  {t('auth.rememberDevice')}
                </span>
              </label>

              {/* security note */}
              <p className="text-xs text-[#717785] bg-gray-50 rounded-lg px-3 py-2">
                {t('auth.securityNote')}
              </p>

              {/* submit */}
              <SubmitButton loading={loading} loadingText={t('auth.securingSession')}>
                {t('header.signIn', isAr ? 'تسجيل الدخول' : 'Sign In')}
              </SubmitButton>
            </form>

            {/* bottom link */}
            <p className="text-center text-sm text-[#414753] mt-6">
              {t('auth.noAccount')}{' '}
              <Link
                to="/register"
                className="font-semibold text-[#005ab6] hover:underline"
              >
                {t('auth.createAccount')}
              </Link>
            </p>

            {/* footer */}
            <p className="text-center text-[11px] text-[#717785] mt-8">
              {t('auth.complianceText')}
            </p>
          </div>
        </div>
      </div>
    </div>
  );
}
