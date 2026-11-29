import React, { useState, useMemo } from 'react';
import { useNavigate, Link } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { parsePhoneNumberFromString } from 'libphonenumber-js';
import { PASSWORD_STRENGTH_META } from '../../constants';
import { authService } from '../../services/authService';
import {
  isValidEmail,
  isValidPhone,
  getPasswordStrength,
  getPasswordRequirements,
  validateRegisterForm,
} from '../../utils/validation';
import {
  AuthHeroPanel,
  SocialAuthButtons,
  SubmitButton,
} from '../../components/common';
import PhoneInput from '../../components/common/PhoneInput';

/**
 * RegisterPage — Split-layout registration page for LaylaTrip.
 */
export default function RegisterPage() {
  const navigate = useNavigate();
  const { t, i18n } = useTranslation();

  /* ---- form state ---- */
  const [fullName, setFullName] = useState('');
  const [email, setEmail] = useState('');
  const [phone, setPhone] = useState('');
  const [password, setPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [showConfirm, setShowConfirm] = useState(false);
  const [agreeTerms, setAgreeTerms] = useState(false);
  const [loading, setLoading] = useState(false);
  const [errors, setErrors] = useState({});
  const [successAlert, setSuccessAlert] = useState(false);

  const strength = useMemo(() => getPasswordStrength(password), [password]);
  const requirements = useMemo(() => getPasswordRequirements(password, t), [password, t]);

  const strengthLabels = useMemo(
    () => ['', t('auth.weak'), t('auth.fair'), t('auth.good'), t('auth.strong')],
    [t]
  );

  /* ---- validation helpers for inline indicators ---- */
  const isEmailValidState = useMemo(() => isValidEmail(email), [email]);
  const isPhoneValidState = useMemo(() => isValidPhone(phone), [phone]);
  const passwordsMatch = confirmPassword.length > 0 && password === confirmPassword;

  const handleSubmit = async (e) => {
    e.preventDefault();
    const validation = validateRegisterForm(
      {
        fullName,
        email,
        phone,
        password,
        confirmPassword,
        agreeTerms,
      },
      t
    );

    if (!validation.isValid) {
      setErrors(validation.errors);
      return;
    }

    setLoading(true);
    setErrors({});
    const parts = fullName.trim().split(/\s+/);
    const firstName = parts[0] || fullName.trim();
    const lastName = parts.length > 1 ? parts.slice(1).join(' ') : firstName;

    const parsedPhone = phone ? parsePhoneNumberFromString(phone) : null;
    const payload = {
      firstName,
      lastName,
      email: email.trim(),
      password,
      ...(parsedPhone && parsedPhone.countryCallingCode && parsedPhone.nationalNumber
        ? {
            phoneCountryCode: `+${parsedPhone.countryCallingCode}`,
            phoneNumber: parsedPhone.nationalNumber,
          }
        : {}),
    };

    try {
      await authService.register(payload);
      try {
        const loginRes = await authService.signIn({ email: payload.email, password });
        const token = loginRes?.accessToken || loginRes?.token;
        if (token) {
          authService.setToken(token);
          localStorage.setItem('userEmail', payload.email);
        }
        setSuccessAlert(true);
        setTimeout(() => navigate('/'), 1000);
      } catch {
        setSuccessAlert(true);
        setTimeout(() => navigate('/signin'), 1200);
      }
    } catch (err) {
      const msg = err?.message || '';
      if (err?.status === 400 && msg.toLowerCase().includes('verification code')) {
        try {
          await authService.resendOTP({ email: payload.email });
          navigate('/verify-otp', { state: { email: payload.email, registrationData: payload } });
          return;
        } catch (otpErr) {
          setErrors({ form: otpErr?.message || msg });
          return;
        }
      }
      setErrors({ form: msg || t('validation.genericError') });
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="flex min-h-screen bg-white">
      {/* ===================== LEFT PANEL ===================== */}
      <AuthHeroPanel
        title={t('auth.heroRegisterTitle')}
        description={t('auth.heroRegisterDesc')}
        memberRole={t('auth.vipMember')}
      />

      {/* ===================== RIGHT PANEL ===================== */}
      <div className="w-full lg:w-[55%] flex flex-col">
        {/* top bar */}
        <div className="flex items-center justify-between px-6 py-4 border-b border-[#c1c6d6]/40">
          <span className="text-[11px] tracking-wider font-semibold text-[#005ab6]">
            {t('auth.fastConcierge')}
          </span>
          <span className="text-xs text-[#717785] bg-gray-100 px-3 py-1.5 rounded-full">
            {i18n.language === 'ar' ? 'ر.س · العربية (الخليج)' : 'SAR · English (GCC)'}
          </span>
        </div>

        {/* form container */}
        <div className="flex-1 flex items-start justify-center px-6 py-8 overflow-y-auto">
          <div className="w-full max-w-md">
            <h2 className="text-2xl font-bold text-[#021c3a] mb-1">
              {t('auth.registerTitle')}
            </h2>
            <p className="text-sm text-[#414753] mb-6">
              {t('auth.registerSubtitle')}
            </p>

            {/* success alert */}
            {successAlert && (
              <div className="flex items-start gap-2 bg-emerald-50 border border-emerald-200 text-emerald-800 rounded-xl p-4 mb-5 text-sm">
                <span className="material-symbols-outlined text-emerald-600 mt-0.5">check_circle</span>
                <span>
                  {t('auth.registerToast')}
                </span>
              </div>
            )}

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
                {t('auth.orRegisterEmail')}
              </span>
              <div className="flex-1 h-px bg-[#c1c6d6]/60" />
            </div>

            {/* form */}
            <form onSubmit={handleSubmit} className="space-y-4">
              {/* Full Name */}
              <div>
                <label className="flex items-center gap-1 text-sm font-semibold text-[#021c3a] mb-1">
                  {t('auth.fullNameLabel')}
                  {fullName.trim().length > 2 && (
                    <span className="text-emerald-500 text-xs">✓</span>
                  )}
                </label>
                <p className="text-[11px] text-[#717785] mb-1.5">{t('auth.asPerPassport')}</p>
                <div className="relative">
                  <span className="material-symbols-outlined absolute ltr:left-3 rtl:right-3 top-1/2 -translate-y-1/2 text-[#717785] text-lg">
                    person
                  </span>
                  <input
                    type="text"
                    value={fullName}
                    onChange={(e) => {
                      setFullName(e.target.value);
                      if (errors.fullName) setErrors((p) => ({ ...p, fullName: '' }));
                    }}
                    placeholder={t('auth.fullNamePlaceholder')}
                    className={`w-full ltr:pl-10 ltr:pr-4 rtl:pr-10 rtl:pl-4 py-2.5 rounded-xl border text-sm outline-none transition focus:ring-2 focus:ring-[#005ab6]/30 ${
                      errors.fullName ? 'border-red-400 bg-red-50/50' : 'border-[#c1c6d6] bg-white'
                    }`}
                  />
                </div>
                {errors.fullName && (
                  <p className="text-xs text-red-500 mt-1">{errors.fullName}</p>
                )}
              </div>

              {/* Email */}
              <div>
                <label className="flex items-center gap-1 text-sm font-semibold text-[#021c3a] mb-1">
                  {t('auth.emailLabel')}
                  {isEmailValidState && <span className="text-emerald-500 text-xs">✓</span>}
                </label>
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
                      errors.email ? 'border-red-400 bg-red-50/50' : 'border-[#c1c6d6] bg-white'
                    }`}
                  />
                </div>
                {errors.email && (
                  <p className="text-xs text-red-500 mt-1">{errors.email}</p>
                )}
              </div>

              {/* Mobile */}
              <div>
                <label className="flex items-center gap-1 text-sm font-semibold text-[#021c3a] mb-1">
                  {t('auth.mobileLabel')}
                  {isPhoneValidState && <span className="text-emerald-500 text-xs">✓</span>}
                </label>
                <PhoneInput
                  value={phone}
                  onChange={(val) => {
                    setPhone(val || '');
                    if (errors.phone) setErrors((p) => ({ ...p, phone: '' }));
                  }}
                  defaultCountry="SA"
                  error={errors.phone}
                />
              </div>

              {/* Password */}
              <div>
                <label className="flex items-center gap-1 text-sm font-semibold text-[#021c3a] mb-1">
                  {t('auth.passwordLabel')}
                  {strength === 4 && <span className="text-emerald-500 text-xs">✓</span>}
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
                    placeholder={t('auth.passwordPlaceholder')}
                    className={`w-full ltr:pl-10 ltr:pr-12 rtl:pr-10 rtl:pl-12 py-2.5 rounded-xl border text-sm outline-none transition focus:ring-2 focus:ring-[#005ab6]/30 ${
                      errors.password ? 'border-red-400 bg-red-50/50' : 'border-[#c1c6d6] bg-white'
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
                {errors.password && (
                  <p className="text-xs text-red-500 mt-1">{errors.password}</p>
                )}

                {/* strength meter */}
                {password.length > 0 && (
                  <div className="mt-2">
                    <div className="flex gap-1 mb-1.5">
                      {[1, 2, 3, 4].map((i) => (
                        <div
                          key={i}
                          className={`h-1 flex-1 rounded-full transition-colors ${
                            i <= strength ? PASSWORD_STRENGTH_META[strength].color : 'bg-gray-200'
                          }`}
                        />
                      ))}
                    </div>
                    {strength > 0 && (
                      <p className="text-[11px] text-[#717785]">
                        {t('auth.strength')}{' '}
                        <span className="font-semibold">
                          {strengthLabels[strength]}
                        </span>
                      </p>
                    )}
                    <div className="flex flex-wrap gap-1.5 mt-2">
                      {requirements.map((r) => (
                        <span
                          key={r.label}
                          className={`text-[11px] px-2 py-0.5 rounded-full font-medium transition-colors ${
                            r.met
                              ? 'bg-emerald-100 text-emerald-700'
                              : 'bg-gray-100 text-[#717785]'
                          }`}
                        >
                          {r.met ? '✓' : '○'} {r.label}
                        </span>
                      ))}
                    </div>
                  </div>
                )}
              </div>

              {/* Confirm Password */}
              <div>
                <label className="flex items-center gap-1 text-sm font-semibold text-[#021c3a] mb-1">
                  {t('auth.confirmPasswordLabel')}
                  {passwordsMatch && <span className="text-emerald-500 text-xs">✓</span>}
                </label>
                <div className="relative">
                  <span className="material-symbols-outlined absolute ltr:left-3 rtl:right-3 top-1/2 -translate-y-1/2 text-[#717785] text-lg">
                    lock_reset
                  </span>
                  <input
                    type={showConfirm ? 'text' : 'password'}
                    value={confirmPassword}
                    onChange={(e) => {
                      setConfirmPassword(e.target.value);
                      if (errors.confirmPassword)
                        setErrors((p) => ({ ...p, confirmPassword: '' }));
                    }}
                    placeholder={t('auth.confirmPasswordPlaceholder')}
                    className={`w-full ltr:pl-10 ltr:pr-12 rtl:pr-10 rtl:pl-12 py-2.5 rounded-xl border text-sm outline-none transition focus:ring-2 focus:ring-[#005ab6]/30 ${
                      errors.confirmPassword
                        ? 'border-red-400 bg-red-50/50'
                        : 'border-[#c1c6d6] bg-white'
                    }`}
                  />
                  <button
                    type="button"
                    onClick={() => setShowConfirm(!showConfirm)}
                    className="absolute ltr:right-3 rtl:left-3 top-1/2 -translate-y-1/2 text-[#717785] hover:text-[#021c3a]"
                  >
                    <span className="material-symbols-outlined text-lg">
                      {showConfirm ? 'visibility_off' : 'visibility'}
                    </span>
                  </button>
                </div>
                {errors.confirmPassword && (
                  <p className="text-xs text-red-500 mt-1">{errors.confirmPassword}</p>
                )}
                {confirmPassword && !passwordsMatch && !errors.confirmPassword && (
                  <p className="text-xs text-amber-600 mt-1">{t('auth.passwordsDoNotMatchYet')}</p>
                )}
              </div>

              {/* Terms */}
              <div>
                <label className="flex items-start gap-2 cursor-pointer select-none">
                  <input
                    type="checkbox"
                    checked={agreeTerms}
                    onChange={(e) => {
                      setAgreeTerms(e.target.checked);
                      if (errors.terms) setErrors((p) => ({ ...p, terms: '' }));
                    }}
                    className="w-4 h-4 mt-0.5 rounded border-[#c1c6d6] text-[#005ab6] focus:ring-[#005ab6]/40"
                  />
                  <span className="text-sm text-[#414753] leading-snug">
                    {t('auth.agreeTermsText1')}
                    <a href="#terms" className="text-[#005ab6] underline">
                      {t('auth.termsAndConditions')}
                    </a>
                    {t('auth.agreeTermsText2')}
                    <a href="#privacy" className="text-[#005ab6] underline">
                      {t('auth.privacyPolicy')}
                    </a>
                    {t('auth.agreeTermsText3')}
                  </span>
                </label>
                {errors.terms && (
                  <p className="text-xs text-red-500 mt-1 ltr:ml-6 rtl:mr-6">{errors.terms}</p>
                )}
              </div>

              {/* submit */}
              <SubmitButton loading={loading} loadingText={t('auth.enrollingMember')}>
                {t('auth.createAccountBtn')}
              </SubmitButton>
            </form>

            {/* footer */}
            <p className="text-center text-sm text-[#414753] mt-6">
              {t('auth.alreadyHaveAccount')}{' '}
              <Link
                to="/signin"
                className="font-semibold text-[#005ab6] hover:underline"
              >
                {t('auth.signIn')}
              </Link>
            </p>

            <div className="flex items-center justify-center gap-3 text-[11px] text-[#717785] mt-8">
              <span>{t('auth.complianceText')}</span>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
