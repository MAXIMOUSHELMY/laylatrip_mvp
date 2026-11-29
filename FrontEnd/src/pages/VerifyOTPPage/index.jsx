import React, { useState, useRef, useCallback } from 'react';
import { useNavigate, useLocation, Link } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { authService } from '../../services/authService';
import { maskEmail } from '../../utils/formatters';
import { useCountdown } from '../../hooks/useCountdown';

/**
 * VerifyOTPPage — 6-digit OTP verification with countdown timer.
 * Receives email via router location state from SignIn or Register flows.
 */

const OTP_LENGTH = 7;
const DEMO_PASSKEY = '8392014';

export default function VerifyOTPPage() {
  const navigate = useNavigate();
  const location = useLocation();
  const { t } = useTranslation();
  const email = location.state?.email || '';
  const registrationData = location.state?.registrationData || null;

  /* ---- state ---- */
  const [otp, setOtp] = useState(Array(OTP_LENGTH).fill(''));
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState(false);
  const inputRefs = useRef([]);

  /* ---- countdown timer hook ---- */
  const { formatted: timerFormatted, seconds: countdownSeconds, reset: resetTimer } = useCountdown(60, true);

  /* ---- OTP input handlers ---- */
  const handleChange = useCallback(
    (index, value) => {
      if (!/^\d?$/.test(value)) return;
      const newOtp = [...otp];
      newOtp[index] = value;
      setOtp(newOtp);
      setError('');

      // Auto-advance
      if (value && index < OTP_LENGTH - 1) {
        inputRefs.current[index + 1]?.focus();
      }
    },
    [otp]
  );

  const handleKeyDown = useCallback(
    (index, e) => {
      if (e.key === 'Backspace' && !otp[index] && index > 0) {
        inputRefs.current[index - 1]?.focus();
      }
    },
    [otp]
  );

  const handlePaste = useCallback((e) => {
    e.preventDefault();
    const pasted = e.clipboardData.getData('text').replace(/\D/g, '').slice(0, OTP_LENGTH);
    if (!pasted) return;
    const newOtp = Array(OTP_LENGTH).fill('');
    for (let i = 0; i < pasted.length; i++) newOtp[i] = pasted[i];
    setOtp(newOtp);
    const focusIdx = Math.min(pasted.length, OTP_LENGTH - 1);
    inputRefs.current[focusIdx]?.focus();
  }, []);

  /* ---- auto-fill demo passkey ---- */
  const handleAutoFill = () => {
    const newOtp = DEMO_PASSKEY.split('');
    setOtp(newOtp);
    inputRefs.current[OTP_LENGTH - 1]?.focus();
  };

  /* ---- submit ---- */
  const handleVerify = async () => {
    const code = otp.join('');
    if (code.length < OTP_LENGTH) {
      setError(t('validation.enterCompleteOtp'));
      return;
    }
    setLoading(true);
    setError('');
    try {
      if (registrationData) {
        await authService.register(registrationData, code);
        const loginRes = await authService.signIn({
          email: registrationData.email,
          password: registrationData.password,
        });
        const token = loginRes?.accessToken || loginRes?.token;
        if (token) {
          authService.setToken(token);
          localStorage.setItem('userEmail', registrationData.email);
        }
      } else {
        const res = await authService.verifyOTP({ email, code, type: 'signin' });
        const token = res?.accessToken || res?.token;
        if (token) {
          authService.setToken(token);
        }
      }
      setSuccess(true);
      setTimeout(() => navigate('/'), 1200);
    } catch (err) {
      setError(err?.message || t('validation.invalidOtp'));
    } finally {
      setLoading(false);
    }
  };

  /* ---- resend ---- */
  const handleResend = async () => {
    if (countdownSeconds > 0) return;
    try {
      await authService.resendOTP({ email, type: 'signin' });
      resetTimer(60);
      setOtp(Array(OTP_LENGTH).fill(''));
      inputRefs.current[0]?.focus();
    } catch (err) {
      setError(err?.message || t('validation.resendFailed'));
    }
  };

  return (
    <div className="min-h-screen flex items-center justify-center bg-[#f9f9ff] relative overflow-hidden px-4 py-8">
      {/* Background blobs */}
      <div className="absolute -top-40 -right-40 w-[500px] h-[500px] bg-[#d7e2ff]/50 rounded-full blur-3xl pointer-events-none" />
      <div className="absolute -bottom-40 -left-40 w-[500px] h-[500px] bg-[#aaedff]/30 rounded-full blur-3xl pointer-events-none" />

      <div className="relative w-full max-w-[480px]">
        {/* Top blue gradient bar */}
        <div className="h-1.5 rounded-t-2xl bg-gradient-to-r from-[#005ab6] via-[#0472e3] to-[#008095]" />

        {/* Card */}
        <div className="bg-white rounded-b-2xl shadow-xl px-6 sm:px-10 py-10">
          {/* Shield icon */}
          <div className="flex justify-center mb-5">
            <div className="relative">
              <div className="w-20 h-20 rounded-full bg-[#e7eeff] flex items-center justify-center">
                <span className="material-symbols-outlined text-[#005ab6]" style={{ fontSize: 40 }}>
                  mail_lock
                </span>
              </div>
              <div className="absolute -bottom-1 -right-1 w-7 h-7 rounded-full bg-[#005ab6] flex items-center justify-center border-2 border-white">
                <span className="material-symbols-outlined text-white" style={{ fontSize: 16 }}>
                  verified
                </span>
              </div>
            </div>
          </div>

          {/* Badge */}
          <div className="flex justify-center mb-4">
            <span className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-full bg-[#e7eeff] text-[#005ab6] text-[10px] font-bold tracking-wider uppercase">
              <span className="material-symbols-outlined" style={{ fontSize: 14 }}>
                shield
              </span>
              {t('verify.shieldBadge')}
            </span>
          </div>

          {/* Title */}
          <h1 className="text-2xl font-bold text-center text-[#021c3a] mb-2 font-[Manrope]">
            {t('verify.title')}
          </h1>
          <p className="text-sm text-[#414753] text-center mb-6 leading-relaxed">
            {t('verify.subtitle')}
          </p>

          {/* Email display */}
          <div className="flex items-center justify-between bg-[#f0f3ff] rounded-xl px-4 py-3 mb-6">
            <div className="flex items-center gap-2.5">
              <span className="material-symbols-outlined text-[#005ab6]" style={{ fontSize: 20 }}>
                alternate_email
              </span>
              <div>
                <p className="text-sm font-semibold text-[#021c3a]">
                  {maskEmail(email)}{' '}
                  <Link to="/signin" className="text-[#005ab6] text-xs font-medium hover:underline ltr:ml-1 rtl:mr-1">
                    ✏ {t('verify.edit')}
                  </Link>
                </p>
                <p className="text-[11px] text-[#717785]">
                  <span className="material-symbols-outlined align-middle" style={{ fontSize: 12 }}>
                    check_circle
                  </span>{' '}
                  {t('verify.verifiedMobile')}
                </p>
              </div>
            </div>
            <span className="text-[10px] font-bold text-[#006576] bg-[#aaedff]/40 px-2 py-1 rounded-full">
              {t('verify.gccActive')}
            </span>
          </div>

          {/* Demo passkey */}
          <div className="flex items-center justify-between mb-5">
            <p className="text-xs text-[#414753]">
              <span className="material-symbols-outlined align-middle ltr:mr-1 rtl:ml-1" style={{ fontSize: 14 }}>
                key
              </span>
              {t('verify.demoPasskey')}{' '}
              <span className="font-bold text-[#021c3a]">{DEMO_PASSKEY}</span>
            </p>
            <button
              type="button"
              onClick={handleAutoFill}
              className="flex items-center gap-1 text-xs font-semibold text-[#005ab6] hover:text-[#0472e3] transition"
            >
              <span className="material-symbols-outlined" style={{ fontSize: 14 }}>
                bolt
              </span>
              {t('verify.autoFillCode')}
            </button>
          </div>

          {/* OTP Inputs */}
          <div className="flex justify-center gap-2.5 sm:gap-3 mb-4" onPaste={handlePaste} dir="ltr">
            {otp.map((digit, i) => (
              <input
                key={i}
                ref={(el) => (inputRefs.current[i] = el)}
                type="text"
                inputMode="numeric"
                maxLength={1}
                value={digit}
                onChange={(e) => handleChange(i, e.target.value)}
                onKeyDown={(e) => handleKeyDown(i, e)}
                className={`w-12 h-14 sm:w-14 sm:h-16 text-center text-xl font-bold rounded-xl border-2 outline-none transition-all ${
                  digit
                    ? 'border-[#005ab6] bg-[#f0f3ff] text-[#021c3a]'
                    : 'border-[#c1c6d6] bg-[#f0f3ff]/50 text-[#717785]'
                } focus:border-[#005ab6] focus:ring-2 focus:ring-[#005ab6]/20`}
              />
            ))}
          </div>

          {/* Timer note */}
          <p className="text-xs text-center text-[#717785] mb-6">
            <span className="material-symbols-outlined align-middle ltr:mr-0.5 rtl:ml-0.5" style={{ fontSize: 14 }}>
              schedule
            </span>
            {t('verify.expiresIn')}
          </p>

          {/* Error */}
          {error && (
            <div className="bg-red-50 border border-red-200 text-red-700 rounded-xl p-3 mb-4 text-sm text-center">
              {error}
            </div>
          )}

          {/* Success */}
          {success && (
            <div className="bg-emerald-50 border border-emerald-200 text-emerald-700 rounded-xl p-3 mb-4 text-sm text-center flex items-center justify-center gap-2">
              <span className="material-symbols-outlined" style={{ fontSize: 18 }}>
                check_circle
              </span>
              {t('verify.verifySuccess')}
            </div>
          )}

          {/* Verify Button */}
          <button
            type="button"
            onClick={handleVerify}
            disabled={loading || success}
            className="w-full flex items-center justify-center gap-2 py-3.5 rounded-xl text-white font-semibold text-sm transition-all disabled:opacity-70 mb-5"
            style={{ backgroundColor: loading ? '#0472e3' : '#005ab6' }}
          >
            {loading ? (
              <>
                <svg className="animate-spin h-4 w-4 text-white" viewBox="0 0 24 24" fill="none">
                  <circle className="opacity-25" cx="12" cy="12" r="10" stroke="currentColor" strokeWidth="4" />
                  <path className="opacity-75" fill="currentColor" d="M4 12a8 8 0 018-8V0C5.4 0 0 5.4 0 12h4z" />
                </svg>
                {t('verify.verifying')}
              </>
            ) : success ? (
              <>
                <span className="material-symbols-outlined" style={{ fontSize: 18 }}>
                  check_circle
                </span>
                {t('verify.verified')}
              </>
            ) : (
              t('verify.verifyBtn')
            )}
          </button>

          {/* Resend section */}
          <div className="flex items-center justify-between bg-[#f0f3ff] rounded-xl px-4 py-3 mb-5">
            <div className="flex items-center gap-2">
              <span className="material-symbols-outlined text-[#005ab6]" style={{ fontSize: 18 }}>
                schedule
              </span>
              <div>
                <p className="text-[10px] text-[#717785] uppercase tracking-wider font-semibold">
                  {t('verify.resendWindow')}
                </p>
                <p className="text-sm font-semibold text-[#021c3a]">
                  {t('verify.resendIn')}{' '}
                  <span className="text-[#005ab6]">{timerFormatted}</span>
                </p>
              </div>
            </div>
            <button
              type="button"
              onClick={handleResend}
              disabled={countdownSeconds > 0}
              className={`flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-xs font-semibold transition ${
                countdownSeconds > 0
                  ? 'bg-gray-100 text-gray-400 cursor-not-allowed'
                  : 'bg-white border border-[#c1c6d6] text-[#021c3a] hover:bg-gray-50 cursor-pointer'
              }`}
            >
              <span className="material-symbols-outlined" style={{ fontSize: 14 }}>
                refresh
              </span>
              {t('verify.resendCode')}
            </button>
          </div>

          {/* Help text */}
          <p className="text-xs text-[#717785] text-center mb-5">
            {t('verify.didntReceive')}{' '}
            <button className="text-[#005ab6] font-semibold hover:underline">
              {t('verify.requestSms')}
            </button>{' '}
            {t('verify.orCheckJunk')}
          </p>

          {/* Navigation links */}
          <div className="flex items-center justify-between text-sm mb-6">
            <Link to="/signin" className="flex items-center gap-1 text-[#414753] hover:text-[#005ab6] transition">
              <span className="material-symbols-outlined rtl-flip" style={{ fontSize: 16 }}>
                arrow_back
              </span>
              {t('verify.backToSignIn')}
            </Link>
            <Link to="/signin" className="flex items-center gap-1 text-[#414753] hover:text-[#005ab6] transition">
              <span className="material-symbols-outlined" style={{ fontSize: 16 }}>
                mail
              </span>
              {t('verify.useDifferent')}
            </Link>
          </div>

          {/* Security footer */}
          <div className="border-t border-[#c1c6d6]/30 pt-4 flex items-center justify-between">
            <p className="text-[10px] text-[#717785] uppercase tracking-wider font-semibold flex items-center gap-1">
              <span className="material-symbols-outlined text-[#005ab6]" style={{ fontSize: 14 }}>
                verified_user
              </span>
              {t('verify.protectedBy')}
            </p>
            <button className="text-[10px] text-[#005ab6] font-semibold hover:underline flex items-center gap-1">
              <span className="material-symbols-outlined" style={{ fontSize: 12 }}>
                support_agent
              </span>
              {t('verify.conciergeSupport')}
            </button>
          </div>
        </div>

        {/* Bottom bar */}
        <div className="flex items-center justify-center gap-3 mt-4 text-[10px] text-[#717785] flex-wrap">
          <span className="flex items-center gap-1">
            <span className="material-symbols-outlined" style={{ fontSize: 12 }}>flight</span>
            {t('verify.directFlight')}
          </span>
          <span>•</span>
          <span className="flex items-center gap-1">
            <span className="material-symbols-outlined" style={{ fontSize: 12 }}>shield</span>
            {t('verify.pciDss')}
          </span>
          <span>•</span>
          <span className="flex items-center gap-1">
            <span className="material-symbols-outlined" style={{ fontSize: 12 }}>schedule</span>
            {t('verify.gccDesk')}
          </span>
        </div>
      </div>
    </div>
  );
}
