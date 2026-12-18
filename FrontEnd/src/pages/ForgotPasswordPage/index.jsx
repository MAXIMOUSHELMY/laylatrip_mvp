import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { authService } from '../../services/authService';

export default function ForgotPasswordPage() {
  const { t, i18n } = useTranslation();
  const ar = i18n.language?.startsWith('ar');
  const navigate = useNavigate();
  const [step, setStep] = useState(1);
  const [email, setEmail] = useState('');
  const [code, setCode] = useState('');
  const [password, setPassword] = useState('');
  const [confirm, setConfirm] = useState('');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [sent, setSent] = useState(false);

  const request = async (e) => {
    e.preventDefault(); setLoading(true); setError('');
    try { await authService.requestPasswordReset(email.trim()); setSent(true); setStep(2); }
    catch (err) { setError(err?.message || t('validation.genericError')); }
    finally { setLoading(false); }
  };
  const reset = async (e) => {
    e.preventDefault(); setError('');
    if (!/^\d{7}$/.test(code)) return setError(ar ? 'ادخل الكود المكون من 7 أرقام' : 'Enter the 7-digit code');
    if (password.length < 8) return setError(ar ? 'كلمة المرور 8 حروف على الأقل' : 'Password must be at least 8 characters');
    if (password !== confirm) return setError(ar ? 'كلمتا المرور مش زي بعض' : 'Passwords do not match');
    setLoading(true);
    try { await authService.confirmPasswordReset(email.trim(), code, password); navigate('/signin'); }
    catch (err) { setError(err?.message || t('validation.genericError')); }
    finally { setLoading(false); }
  };
  const input = 'w-full py-2.5 px-4 rounded-xl border border-[#c1c6d6] text-sm outline-none focus:ring-2 focus:ring-[#005ab6]/30';
  return (
    <div className="min-h-screen flex items-center justify-center bg-[#f9f9ff] px-4 py-8">
      <div className="w-full max-w-[480px] bg-white rounded-2xl shadow-xl px-6 sm:px-10 py-10">
        <h1 className="text-2xl font-bold text-center text-[#021c3a] mb-2">{ar ? 'استعادة كلمة المرور' : 'Reset your password'}</h1>
        <p className="text-sm text-[#414753] text-center mb-6">{step === 1
          ? (ar ? 'اكتب إيميلك وهنبعت لك كود من 7 أرقام، صالح لمدة 10 دقائق.' : 'Enter your email and we will send a 7-digit code, valid for 10 minutes.')
          : (ar ? 'ادخل الكود اللي وصلك وكلمة المرور الجديدة. الكود صالح لمدة 10 دقائق.' : 'Enter the code and your new password. The code is valid for 10 minutes.')}</p>
        {sent && step === 2 && <div className="bg-emerald-50 border border-emerald-200 text-emerald-800 rounded-xl p-3 mb-4 text-sm text-center">{ar ? 'لو الإيميل مسجل، الكود هيوصلك دلوقتي.' : 'If the email is registered, the code is on its way.'}</div>}
        {error && <div className="bg-red-50 border border-red-200 text-red-700 rounded-xl p-3 mb-4 text-sm text-center">{error}</div>}
        {step === 1 ? (
          <form onSubmit={request} className="space-y-4">
            <input type="email" required value={email} onChange={(e) => setEmail(e.target.value)} placeholder="email@example.com" className={input} />
            <button disabled={loading} className="w-full py-3.5 rounded-xl bg-[#005ab6] text-white font-semibold text-sm disabled:opacity-70">{loading ? '…' : (ar ? 'ابعت الكود' : 'Send code')}</button>
          </form>
        ) : (
          <form onSubmit={reset} className="space-y-4">
            <input inputMode="numeric" maxLength={7} value={code} onChange={(e) => setCode(e.target.value.replace(/\D/g, ''))} placeholder="1234567" className={`${input} text-center tracking-[0.4em] font-bold`} dir="ltr" />
            <input type="password" required value={password} onChange={(e) => setPassword(e.target.value)} placeholder={ar ? 'كلمة المرور الجديدة' : 'New password'} className={input} />
            <input type="password" required value={confirm} onChange={(e) => setConfirm(e.target.value)} placeholder={ar ? 'أكد كلمة المرور' : 'Confirm password'} className={input} />
            <button disabled={loading} className="w-full py-3.5 rounded-xl bg-[#005ab6] text-white font-semibold text-sm disabled:opacity-70">{loading ? '…' : (ar ? 'غير كلمة المرور' : 'Reset password')}</button>
            <button type="button" onClick={request} className="w-full text-xs text-[#005ab6] font-semibold hover:underline">{ar ? 'ابعت الكود تاني' : 'Resend code'}</button>
          </form>
        )}
        <p className="text-center text-sm mt-6"><Link to="/signin" className="text-[#005ab6] font-semibold hover:underline">{ar ? 'ارجع لتسجيل الدخول' : 'Back to sign in'}</Link></p>
      </div>
    </div>
  );
}
