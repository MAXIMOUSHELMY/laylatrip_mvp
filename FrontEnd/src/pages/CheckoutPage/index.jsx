import React, { useState, useRef } from 'react';
import { useLocation, useNavigate, Link } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import Header from '../../components/layout/Header';
import Footer from '../../components/layout/Footer';
import { AIRPORTS_CATALOG, getAirportImage, getAirportInfo } from '../../constants/flightsData';
import {
  revalidateFlightOffer,
  priceFlightBooking,
  createTraveler,
  createFlightBooking,
} from '../../services/api';
import authService from '../../services/authService';

const NATIONALITY_CODES = {
  'Saudi Arabia': 'SA',
  'United Arab Emirates': 'AE',
  Egypt: 'EG',
  Kuwait: 'KW',
  Qatar: 'QA',
  Bahrain: 'BH',
  Oman: 'OM',
  Jordan: 'JO',
};

function toIsoDate(year, monthStr, day) {
  const monthNum = parseInt(String(monthStr).split(' - ')[0], 10) || 1;
  const d = parseInt(day, 10) || 1;
  return `${year}-${String(monthNum).padStart(2, '0')}-${String(d).padStart(2, '0')}`;
}

function generateIdempotencyKey() {
  if (typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function') {
    return crypto.randomUUID();
  }
  return `lt-${Date.now()}-${Math.random().toString(36).slice(2, 10)}`;
}

/**
 * CheckoutPage — Full 3-step booking & payment checkout matching Almosafer design
 * Step 1: Choose Flight (completed)
 * Step 2: Enter Details (Personal, Passport, Contact & Baggage)
 * Step 3: Payment Details (Card, Tamara, Tabby, Mokafaa, Qitaf & Voucher)
 */
export default function CheckoutPage() {
  const { i18n } = useTranslation();
  const isAr = (i18n.language || 'en').startsWith('ar');
  const location = useLocation();
  const navigate = useNavigate();

  // Selected flight & fare package from location state or mock fallback
  const bookingData = location.state || {
    flight: {
      airlineName: 'ITA Airways',
      airlineNameAr: 'إيتا إيروايز',
      flightNumber: 'AZ-897',
      origin: 'CAI',
      destination: 'BCN',
      departureDate: 'Sat, 28 Nov 2026',
      returnDate: 'Fri, 25 Dec 2026',
      depTime24: '17:55',
      arrTime24: '23:15',
      stops: 1,
      durationMins: 380,
      price: 2549,
      refundable: false,
      changeable: true,
      cabinKg: 7,
      checkedKg: 23,
      returnLeg: {
        origin: 'BCN',
        destination: 'CAI',
        airlineName: 'Aegean Airlines',
        airlineNameAr: 'خطوط إيجين الجوية',
        depTime24: '11:20',
        arrTime24: '09:00',
        durationMins: 1240,
        stops: 1,
      },
    },
    fare: {
      id: 'basic',
      name: 'Basic',
      nameAr: 'الأساسية',
      priceAdd: 0,
      cabinKg: 7,
      checkedKg: 23,
    },
    travelers: { adults: 1, children: 0 },
  };

  const { flight, fare } = bookingData;
  const basePrice = (flight.price || 2549) + (fare?.priceAdd || 0);
  const serviceFee = 223.04;
  const totalPrice = basePrice + serviceFee;

  // Checkout Step (2 = Enter Details, 3 = Payment)
  const [currentStep, setCurrentStep] = useState(2);

  // Traveler form state
  const [travelerTitle, setTravelerTitle] = useState('Mr');
  const [firstName, setFirstName] = useState('');
  const [middleName, setMiddleName] = useState('');
  const [lastName, setLastName] = useState('');
  const [birthDay, setBirthDay] = useState('15');
  const [birthMonth, setBirthMonth] = useState('5 - May');
  const [birthYear, setBirthYear] = useState('1995');
  const [nationality, setNationality] = useState('Saudi Arabia');
  const [passportNumber, setPassportNumber] = useState('');
  const [passportExpiryDay, setPassportExpiryDay] = useState('20');
  const [passportExpiryMonth, setPassportExpiryMonth] = useState('8 - Aug');
  const [passportExpiryYear, setPassportExpiryYear] = useState('2030');
  const [email, setEmail] = useState(localStorage.getItem('userEmail') || '');
  const [phone, setPhone] = useState('');
  const [phoneCode, setPhoneCode] = useState('+966');
  const [errors, setErrors] = useState({});

  // Payment form state (simulated local sandbox gateway — never collects real card numbers)
  const [paymentMethod, setPaymentMethod] = useState('card'); // 'card' | 'tamara' | 'tabby' | 'mokafaa' | 'qitaf'
  const [voucherCode, setVoucherCode] = useState('');
  const [voucherApplied, setVoucherApplied] = useState(false);
  const [isProcessing, setIsProcessing] = useState(false);
  const [isRevalidating, setIsRevalidating] = useState(false);
  const [quoteInfo, setQuoteInfo] = useState(null);
  const [checkoutError, setCheckoutError] = useState('');
  const [paymentSuccess, setPaymentSuccess] = useState(false);
  const [confirmedRef, setConfirmedRef] = useState('');
  const idempotencyKeyRef = useRef(generateIdempotencyKey());

  // Airport helpers
  const getCity = (code) => {
    const ap = AIRPORTS_CATALOG.find((a) => a.code === code);
    return ap ? (isAr ? ap.cityAr : ap.city) : code;
  };

  const validateTravelerDetails = () => {
    const errs = {};
    if (!firstName.trim()) errs.firstName = isAr ? 'الاسم الأول مطلوب' : 'First name is required';
    if (!lastName.trim()) errs.lastName = isAr ? 'اسم العائلة مطلوب' : 'Last name is required';
    if (!passportNumber.trim()) errs.passport = isAr ? 'رقم الجواز مطلوب' : 'Passport number is required';
    if (!email.trim() || !email.includes('@')) errs.email = isAr ? 'بريد إلكتروني صحيح مطلوب' : 'Valid email is required';
    if (!phone.trim()) errs.phone = isAr ? 'رقم الهاتف مطلوب' : 'Phone number is required';
    setErrors(errs);
    return Object.keys(errs).length === 0;
  };

  const handleProceedToPayment = async () => {
    if (!validateTravelerDetails()) return;
    setCheckoutError('');

    if (authService.getToken() && flight.providerOfferReference) {
      setIsRevalidating(true);
      try {
        const reval = await revalidateFlightOffer(flight.providerOfferReference);
        const priced = await priceFlightBooking(flight.providerOfferReference);
        setQuoteInfo({
          amount: priced?.amount ?? reval?.currentPrice,
          currency: priced?.currency ?? reval?.currency ?? flight.currency ?? 'SAR',
          expiresAt: reval?.expiresAt,
          priceChanged: Boolean(reval?.priceChanged),
        });
      } catch (err) {
        if (err?.status && err.status !== 0) {
          setCheckoutError(
            err.message || (isAr ? 'انتهت صلاحية العرض أو تعذر التحقق منه.' : 'Offer expired or could not be revalidated.')
          );
          setIsRevalidating(false);
          return;
        }
      } finally {
        setIsRevalidating(false);
      }
    }

    window.scrollTo({ top: 0, behavior: 'smooth' });
    setCurrentStep(3);
  };

  const handleApplyVoucher = () => {
    if (voucherCode.trim().toUpperCase() === 'LAYLA20') {
      setVoucherApplied(true);
    } else {
      alert(isAr ? 'كوبون غير صالح. جرب LAYLA20' : 'Invalid promo code. Try LAYLA20');
    }
  };

  const basePayable = quoteInfo?.amount !== undefined && quoteInfo?.amount !== null ? Number(quoteInfo.amount) : totalPrice;
  const activeCurrency = quoteInfo?.currency || flight.currency || 'SAR';
  const discountedTotal = voucherApplied ? Math.round(basePayable * 0.8) : basePayable;

  const handleFinalPayment = async () => {
    setIsProcessing(true);
    setCheckoutError('');
    try {
      let bookingRef = `LT-${Math.floor(100000 + Math.random() * 900000)}`;

      if (authService.getToken() && flight.providerOfferReference) {
        const travelerRes = await createTraveler({
          firstName: firstName.trim(),
          lastName: lastName.trim(),
          dateOfBirth: toIsoDate(birthYear, birthMonth, birthDay),
          nationality: NATIONALITY_CODES[nationality] || 'SA',
          passportNumber: passportNumber.trim(),
          passportExpiryDate: toIsoDate(passportExpiryYear, passportExpiryMonth, passportExpiryDay),
        });

        const approvedAmount =
          quoteInfo?.amount !== undefined && quoteInfo?.amount !== null
            ? Number(quoteInfo.amount)
            : Number(discountedTotal);

        const bookingRes = await createFlightBooking(
          {
            offerReference: flight.providerOfferReference,
            approvedAmount,
            approvedCurrency: activeCurrency,
            travelers: [
              {
                travelerId: travelerRes.id,
                title: travelerTitle.toLowerCase(),
                gender: travelerTitle === 'Mr' ? 'm' : 'f',
                phone: `${phoneCode}${phone.replace(/\s+/g, '')}`,
              },
            ],
          },
          idempotencyKeyRef.current
        );

        bookingRef = bookingRes?.confirmationReference || `LT-${bookingRes?.id || ''}`;
      }

      setConfirmedRef(bookingRef);
      setPaymentSuccess(true);
      setTimeout(() => {
        navigate('/manage-booking', {
          state: {
            newBooking: {
              reference: bookingRef,
              flight,
              traveler: { firstName, lastName, email },
              total: discountedTotal,
              currency: activeCurrency,
              status: 'CONFIRMED',
            },
          },
        });
      }, 2500);
    } catch (err) {
      if (err?.status && err.status !== 0) {
        setCheckoutError(
          err.message || (isAr ? 'تعذر إتمام الحجز. يرجى مراجعة البيانات.' : 'Could not complete booking. Please review details.')
        );
      } else {
        const fallbackRef = `LT-${Math.floor(100000 + Math.random() * 900000)}`;
        setConfirmedRef(fallbackRef);
        setPaymentSuccess(true);
        setTimeout(() => {
          navigate('/manage-booking', {
            state: {
              newBooking: {
                reference: fallbackRef,
                flight,
                traveler: { firstName, lastName, email },
                total: discountedTotal,
                currency: activeCurrency,
                status: 'CONFIRMED',
              },
            },
          });
        }, 2500);
      }
    } finally {
      setIsProcessing(false);
    }
  };

  return (
    <div className="min-h-screen bg-[#f3f4f7] text-[#1b2232] flex flex-col font-sans">
      <Header />

      {/* Progress Steps Header */}
      <div className="bg-white border-b border-[#e2e5eb] pt-24 pb-4">
        <div className="max-w-6xl mx-auto px-4 flex items-center justify-center gap-6 sm:gap-12 text-xs sm:text-sm font-semibold">
          <div className="flex items-center gap-2 text-emerald-600">
            <span className="w-6 h-6 rounded-full bg-emerald-100 flex items-center justify-center text-xs font-bold">✓</span>
            <span>{isAr ? 'اختر رحلتك' : 'Choose your flight'}</span>
          </div>
          <div className="h-0.5 w-8 sm:w-16 bg-[#008095]" />
          <div className={`flex items-center gap-2 ${currentStep === 2 ? 'text-[#008095] font-bold' : 'text-emerald-600'}`}>
            <span className={`w-6 h-6 rounded-full flex items-center justify-center text-xs ${currentStep === 2 ? 'bg-[#008095] text-white' : 'bg-emerald-100 text-emerald-600'}`}>
              {currentStep > 2 ? '✓' : '2'}
            </span>
            <span>{isAr ? 'أدخل التفاصيل' : 'Enter your details'}</span>
          </div>
          <div className={`h-0.5 w-8 sm:w-16 ${currentStep === 3 ? 'bg-[#008095]' : 'bg-[#e2e5eb]'}`} />
          <div className={`flex items-center gap-2 ${currentStep === 3 ? 'text-[#008095] font-bold' : 'text-gray-400'}`}>
            <span className={`w-6 h-6 rounded-full flex items-center justify-center text-xs ${currentStep === 3 ? 'bg-[#008095] text-white' : 'bg-gray-100'}`}>
              3
            </span>
            <span>{isAr ? 'تفاصيل الدفع' : 'Payment Details'}</span>
          </div>
        </div>
      </div>

      <div className="max-w-6xl w-full mx-auto px-4 py-8 flex-1">
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
          
          {/* Main Content Area (Steps 2 & 3) */}
          <div className="lg:col-span-8 space-y-6">
            
            {/* STEP 2: TRAVELER DETAILS */}
            {currentStep === 2 && (
              <>
                {/* Member Login Callout */}
                {!authService.getToken() && (
                  <div className="bg-white rounded-2xl p-4 sm:p-5 border border-[#e2e5eb] flex items-center justify-between shadow-sm">
                    <div className="flex items-center gap-3">
                      <div className="w-10 h-10 rounded-full bg-[#008095]/10 text-[#008095] flex items-center justify-center">
                        <span className="material-symbols-outlined">person</span>
                      </div>
                      <div>
                        <p className="font-bold text-sm text-[#0c1a30]">{isAr ? 'عضو في ليلى تريب؟' : 'Already a LaylaTrip member?'}</p>
                        <p className="text-xs text-gray-500">{isAr ? 'سجّل الدخول لتعبئة بياناتك بنقرة واحدة.' : 'Sign in to speed up your booking.'}</p>
                      </div>
                    </div>
                    <Link to="/signin" className="px-4 py-2 border border-[#008095] text-[#008095] text-xs font-bold rounded-xl hover:bg-[#008095]/5">
                      {isAr ? 'تسجيل الدخول' : 'Sign in'}
                    </Link>
                  </div>
                )}

                {/* Adult 1 Form Card */}
                <div className="bg-white rounded-2xl p-5 sm:p-6 border border-[#e2e5eb] shadow-sm space-y-5">
                  <div className="flex items-center gap-2 border-b border-gray-100 pb-3">
                    <span className="w-6 h-6 rounded-full bg-emerald-500 text-white flex items-center justify-center text-xs">✓</span>
                    <h3 className="font-bold text-base text-[#0c1a30]">{isAr ? 'المسافر 1: بيانات شخصية' : 'Adult 1: Personal details'}</h3>
                  </div>

                  {/* Title Selection */}
                  <div className="flex items-center gap-2">
                    {['Mr', 'Ms', 'Mrs'].map((t) => (
                      <button
                        key={t}
                        type="button"
                        onClick={() => setTravelerTitle(t)}
                        className={`px-4 py-2 rounded-xl text-xs font-bold border transition ${
                          travelerTitle === t ? 'bg-[#008095] text-white border-[#008095]' : 'border-gray-200 text-gray-700 bg-white hover:bg-gray-50'
                        }`}
                      >
                        {t}
                      </button>
                    ))}
                  </div>

                  {/* Names */}
                  <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
                    <div>
                      <label className="text-[11px] font-semibold text-gray-600 block mb-1">{isAr ? 'الاسم الأول *' : 'First name *'}</label>
                      <input
                        type="text"
                        value={firstName}
                        onChange={(e) => setFirstName(e.target.value)}
                        placeholder="e.g. Ahmed"
                        className="w-full px-3 py-2.5 rounded-xl border border-gray-300 text-sm focus:border-[#008095] focus:outline-none"
                      />
                      {errors.firstName && <span className="text-[10px] text-red-500">{errors.firstName}</span>}
                    </div>
                    <div>
                      <label className="text-[11px] font-semibold text-gray-600 block mb-1">{isAr ? 'الاسم الأوسط (اختياري)' : 'Middle name (Optional)'}</label>
                      <input
                        type="text"
                        value={middleName}
                        onChange={(e) => setMiddleName(e.target.value)}
                        className="w-full px-3 py-2.5 rounded-xl border border-gray-300 text-sm focus:border-[#008095] focus:outline-none"
                      />
                    </div>
                    <div>
                      <label className="text-[11px] font-semibold text-gray-600 block mb-1">{isAr ? 'اسم العائلة *' : 'Last name *'}</label>
                      <input
                        type="text"
                        value={lastName}
                        onChange={(e) => setLastName(e.target.value)}
                        placeholder="e.g. Al-Ghamdi"
                        className="w-full px-3 py-2.5 rounded-xl border border-gray-300 text-sm focus:border-[#008095] focus:outline-none"
                      />
                      {errors.lastName && <span className="text-[10px] text-red-500">{errors.lastName}</span>}
                    </div>
                  </div>

                  {/* Date of Birth & Nationality */}
                  <div className="grid grid-cols-1 sm:grid-cols-2 gap-4 pt-2">
                    <div>
                      <label className="text-[11px] font-semibold text-gray-600 block mb-1">{isAr ? 'تاريخ الميلاد *' : 'Date of birth *'}</label>
                      <div className="grid grid-cols-3 gap-2">
                        <select value={birthDay} onChange={(e) => setBirthDay(e.target.value)} className="px-2 py-2.5 rounded-xl border border-gray-300 text-xs bg-white">
                          {[...Array(31)].map((_, i) => <option key={i+1} value={i+1}>{i+1}</option>)}
                        </select>
                        <select value={birthMonth} onChange={(e) => setBirthMonth(e.target.value)} className="px-2 py-2.5 rounded-xl border border-gray-300 text-xs bg-white">
                          {['1 - Jan', '2 - Feb', '3 - Mar', '4 - Apr', '5 - May', '6 - Jun', '7 - Jul', '8 - Aug', '9 - Sep', '10 - Oct', '11 - Nov', '12 - Dec'].map((m) => (
                            <option key={m} value={m}>{m}</option>
                          ))}
                        </select>
                        <select value={birthYear} onChange={(e) => setBirthYear(e.target.value)} className="px-2 py-2.5 rounded-xl border border-gray-300 text-xs bg-white">
                          {[...Array(60)].map((_, i) => <option key={2006-i} value={2006-i}>{2006-i}</option>)}
                        </select>
                      </div>
                    </div>
                    <div>
                      <label className="text-[11px] font-semibold text-gray-600 block mb-1">{isAr ? 'الجنسية *' : 'Nationality *'}</label>
                      <select value={nationality} onChange={(e) => setNationality(e.target.value)} className="w-full px-3 py-2.5 rounded-xl border border-gray-300 text-xs bg-white">
                        <option value="Saudi Arabia">{isAr ? 'المملكة العربية السعودية' : 'Saudi Arabia'}</option>
                        <option value="United Arab Emirates">{isAr ? 'الإمارات العربية المتحدة' : 'United Arab Emirates'}</option>
                        <option value="Egypt">{isAr ? 'مصر' : 'Egypt'}</option>
                        <option value="Kuwait">{isAr ? 'الكويت' : 'Kuwait'}</option>
                        <option value="Qatar">{isAr ? 'قطر' : 'Qatar'}</option>
                        <option value="Bahrain">{isAr ? 'البحرين' : 'Bahrain'}</option>
                        <option value="Oman">{isAr ? 'عُمان' : 'Oman'}</option>
                        <option value="Jordan">{isAr ? 'الأردن' : 'Jordan'}</option>
                      </select>
                    </div>
                  </div>

                  {/* Passport Details */}
                  <div className="pt-4 border-t border-gray-100">
                    <h4 className="font-bold text-xs uppercase tracking-wider text-gray-500 mb-3">{isAr ? 'وثيقة السفر' : 'Travel document'}</h4>
                    <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                      <div>
                        <label className="text-[11px] font-semibold text-gray-600 block mb-1">{isAr ? 'رقم جواز السفر *' : 'Passport number *'}</label>
                        <input
                          type="text"
                          value={passportNumber}
                          onChange={(e) => setPassportNumber(e.target.value)}
                          placeholder="e.g. A12345678"
                          className="w-full px-3 py-2.5 rounded-xl border border-gray-300 text-sm font-mono focus:border-[#008095] focus:outline-none"
                        />
                        {errors.passport && <span className="text-[10px] text-red-500">{errors.passport}</span>}
                      </div>
                      <div>
                        <label className="text-[11px] font-semibold text-gray-600 block mb-1">{isAr ? 'تاريخ انتهاء الجواز *' : 'Passport expiry date *'}</label>
                        <div className="grid grid-cols-3 gap-2">
                          <select value={passportExpiryDay} onChange={(e) => setPassportExpiryDay(e.target.value)} className="px-2 py-2.5 rounded-xl border border-gray-300 text-xs bg-white">
                            {[...Array(31)].map((_, i) => <option key={i+1} value={i+1}>{i+1}</option>)}
                          </select>
                          <select value={passportExpiryMonth} onChange={(e) => setPassportExpiryMonth(e.target.value)} className="px-2 py-2.5 rounded-xl border border-gray-300 text-xs bg-white">
                            {['1 - Jan', '2 - Feb', '3 - Mar', '4 - Apr', '5 - May', '6 - Jun', '7 - Jul', '8 - Aug', '9 - Sep', '10 - Oct', '11 - Nov', '12 - Dec'].map((m) => (
                              <option key={m} value={m}>{m}</option>
                            ))}
                          </select>
                          <select value={passportExpiryYear} onChange={(e) => setPassportExpiryYear(e.target.value)} className="px-2 py-2.5 rounded-xl border border-gray-300 text-xs bg-white">
                            {[...Array(15)].map((_, i) => <option key={2026+i} value={2026+i}>{2026+i}</option>)}
                          </select>
                        </div>
                      </div>
                    </div>
                  </div>

                  {/* Contact Details */}
                  <div className="pt-4 border-t border-gray-100">
                    <h4 className="font-bold text-xs uppercase tracking-wider text-gray-500 mb-3">{isAr ? 'بيانات التواصل وتأكيد التذكرة' : 'Contact details'}</h4>
                    <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                      <div>
                        <label className="text-[11px] font-semibold text-gray-600 block mb-1">{isAr ? 'البريد الإلكتروني *' : 'Email address *'}</label>
                        <input
                          type="email"
                          value={email}
                          onChange={(e) => setEmail(e.target.value)}
                          placeholder="name@domain.com"
                          className="w-full px-3 py-2.5 rounded-xl border border-gray-300 text-sm focus:border-[#008095] focus:outline-none"
                        />
                        {errors.email && <span className="text-[10px] text-red-500">{errors.email}</span>}
                      </div>
                      <div>
                        <label className="text-[11px] font-semibold text-gray-600 block mb-1">{isAr ? 'رقم الجوال *' : 'Mobile number *'}</label>
                        <div className="flex gap-2">
                          <select value={phoneCode} onChange={(e) => setPhoneCode(e.target.value)} className="px-2 py-2.5 rounded-xl border border-gray-300 text-xs bg-white">
                            <option value="+966">+966 (SA)</option>
                            <option value="+971">+971 (AE)</option>
                            <option value="+20">+20 (EG)</option>
                            <option value="+965">+965 (KW)</option>
                            <option value="+974">+974 (QA)</option>
                          </select>
                          <input
                            type="tel"
                            value={phone}
                            onChange={(e) => setPhone(e.target.value)}
                            placeholder="54 123 4567"
                            className="flex-1 px-3 py-2.5 rounded-xl border border-gray-300 text-sm focus:border-[#008095] focus:outline-none"
                          />
                        </div>
                        {errors.phone && <span className="text-[10px] text-red-500">{errors.phone}</span>}
                      </div>
                    </div>
                  </div>

                  {/* Baggage Overview Box */}
                  <div className="p-4 rounded-xl bg-[#f0f9fa] border border-[#d2eff2] space-y-2">
                    <p className="font-bold text-xs text-[#008095] flex items-center gap-1.5">
                      <span className="material-symbols-outlined text-sm">luggage</span>
                      {isAr ? 'الأمتعة المشمولة في الحجز' : 'Baggage included with this fare'}
                    </p>
                    <div className="grid grid-cols-2 gap-3 text-xs text-gray-700">
                      <div>
                        <span className="font-semibold block">{isAr ? 'حقيبة مقصورة اليد:' : 'Cabin baggage:'}</span>
                        <span>{fare.cabinKg} kg {isAr ? 'لكل مسافر' : 'per passenger'}</span>
                      </div>
                      <div>
                        <span className="font-semibold block">{isAr ? 'الحقائب المشحونة:' : 'Checked baggage:'}</span>
                        <span>{fare.checkedKg} kg {isAr ? 'مشمولة' : 'included'}</span>
                      </div>
                    </div>
                  </div>

                  {checkoutError && (
                    <div role="alert" className="p-3 rounded-xl bg-red-50 border border-red-200 text-red-700 text-xs font-semibold">
                      {checkoutError}
                    </div>
                  )}

                  <button
                    type="button"
                    onClick={handleProceedToPayment}
                    disabled={isRevalidating}
                    className="w-full py-3.5 rounded-xl bg-rose-500 hover:bg-rose-600 text-white font-bold text-sm shadow-md transition flex items-center justify-center gap-2 disabled:opacity-60"
                  >
                    <span>
                      {isRevalidating
                        ? isAr
                          ? 'جاري التحقق من السعر...'
                          : 'Verifying offer price...'
                        : isAr
                        ? 'المتابعة إلى الدفع'
                        : 'Proceed to payment'}
                    </span>
                    <span className="material-symbols-outlined text-base rtl-flip">arrow_forward</span>
                  </button>
                </div>
              </>
            )}

            {/* STEP 3: PAYMENT PROCESSING */}
            {currentStep === 3 && (
              <div className="space-y-6">
                {/* Payment Methods Tabs */}
                <div className="bg-white rounded-2xl p-6 border border-[#e2e5eb] shadow-sm space-y-6">
                  <div>
                    <h3 className="font-bold text-lg text-[#0c1a30] mb-1">{isAr ? 'طريقة الدفع' : 'How would you like to pay?'}</h3>
                    <p className="text-xs text-gray-500">{isAr ? 'اختر وسيلة الدفع الآمنة المفضلة لديك.' : 'Select your preferred secure payment method.'}</p>
                  </div>

                  <div className="grid grid-cols-2 sm:grid-cols-5 gap-3">
                    {/* Credit / Mada Card */}
                    <button
                      type="button"
                      onClick={() => setPaymentMethod('card')}
                      className={`p-3.5 rounded-2xl border text-center transition flex flex-col items-center justify-center gap-1.5 ${
                        paymentMethod === 'card' ? 'border-[#008095] bg-[#008095]/5 text-[#008095] ring-2 ring-[#008095]/20 font-bold' : 'border-gray-200 hover:bg-gray-50 text-gray-700'
                      }`}
                    >
                      <span className="material-symbols-outlined text-2xl">credit_card</span>
                      <span className="text-xs">{isAr ? 'بطاقة بنكية' : 'Card'}</span>
                    </button>

                    {/* Tamara */}
                    <button
                      type="button"
                      onClick={() => setPaymentMethod('tamara')}
                      className={`p-3.5 rounded-2xl border text-center transition flex flex-col items-center justify-center gap-1.5 ${
                        paymentMethod === 'tamara' ? 'border-[#008095] bg-[#008095]/5 text-[#008095] ring-2 ring-[#008095]/20 font-bold' : 'border-gray-200 hover:bg-gray-50 text-gray-700'
                      }`}
                    >
                      <span className="text-xs font-black text-amber-600">tamara</span>
                      <span className="text-[10px] bg-amber-100 text-amber-800 px-2 py-0.5 rounded-full">{isAr ? 'قسّم على 4' : 'Pay in 4'}</span>
                    </button>

                    {/* Tabby */}
                    <button
                      type="button"
                      onClick={() => setPaymentMethod('tabby')}
                      className={`p-3.5 rounded-2xl border text-center transition flex flex-col items-center justify-center gap-1.5 ${
                        paymentMethod === 'tabby' ? 'border-[#008095] bg-[#008095]/5 text-[#008095] ring-2 ring-[#008095]/20 font-bold' : 'border-gray-200 hover:bg-gray-50 text-gray-700'
                      }`}
                    >
                      <span className="text-xs font-black text-emerald-600">tabby</span>
                      <span className="text-[10px] bg-emerald-100 text-emerald-800 px-2 py-0.5 rounded-full">{isAr ? 'بدون فوائد' : '0% Interest'}</span>
                    </button>

                    {/* Mokafaa */}
                    <button
                      type="button"
                      onClick={() => setPaymentMethod('mokafaa')}
                      className={`p-3.5 rounded-2xl border text-center transition flex flex-col items-center justify-center gap-1.5 ${
                        paymentMethod === 'mokafaa' ? 'border-[#008095] bg-[#008095]/5 text-[#008095] ring-2 ring-[#008095]/20 font-bold' : 'border-gray-200 hover:bg-gray-50 text-gray-700'
                      }`}
                    >
                      <span className="material-symbols-outlined text-2xl text-blue-600">stars</span>
                      <span className="text-xs">{isAr ? 'مكافأة' : 'Mokafaa'}</span>
                    </button>

                    {/* Qitaf */}
                    <button
                      type="button"
                      onClick={() => setPaymentMethod('qitaf')}
                      className={`p-3.5 rounded-2xl border text-center transition flex flex-col items-center justify-center gap-1.5 ${
                        paymentMethod === 'qitaf' ? 'border-[#008095] bg-[#008095]/5 text-[#008095] ring-2 ring-[#008095]/20 font-bold' : 'border-gray-200 hover:bg-gray-50 text-gray-700'
                      }`}
                    >
                      <span className="material-symbols-outlined text-2xl text-purple-600">loyalty</span>
                      <span className="text-xs">{isAr ? 'قطاف' : 'Qitaf'}</span>
                    </button>
                  </div>

                  {/* Simulated Sandbox Payment Box (never collects card numbers or CVV) */}
                  {paymentMethod === 'card' && (
                    <div className="space-y-4 pt-3 border-t border-gray-100">
                      <div className="p-4 rounded-xl bg-emerald-50 border border-emerald-200 text-emerald-800 text-xs space-y-1.5">
                        <div className="flex items-center gap-2 font-bold">
                          <span className="material-symbols-outlined text-sm">security</span>
                          <span>
                            {isAr
                              ? 'بوابة دفع محلية تجريبية آمنة (Sandbox)'
                              : 'Simulated Sandbox Payment Gateway'}
                          </span>
                        </div>
                        <p className="text-emerald-700/90 leading-relaxed">
                          {isAr
                            ? 'يتم تفويض وتأكيد الدفع تلقائياً في بيئة التجربة دون الحاجة لإدخال بيانات بطاقة حقيقية أو رمز CVV.'
                            : 'Payment authorization and capture are simulated automatically by the backend sandbox. No real card numbers or CVV are collected.'}
                        </p>
                      </div>
                    </div>
                  )}

                  {/* Installment info if Tamara or Tabby */}
                  {(paymentMethod === 'tamara' || paymentMethod === 'tabby') && (
                    <div className="p-4 rounded-xl bg-amber-50 border border-amber-200 text-amber-900 text-xs space-y-2">
                      <p className="font-bold">
                        {isAr
                          ? `ادفع 4 دفعات مريحة بقيمة ${(discountedTotal / 4).toFixed(2)} ر.س بدون أي فوائد أو رسوم خفية.`
                          : `Split into 4 monthly payments of ${(discountedTotal / 4).toFixed(2)} SAR. No interest, no hidden fees.`}
                      </p>
                      <p className="text-gray-600">
                        {isAr ? 'سيتم تحويلك بشكل آمن لتأكيد رقم الهوية والدفعة الأولى.' : 'You will be securely redirected to verify your ID and first payment installment.'}
                      </p>
                    </div>
                  )}

                  {/* Loyalty points if Mokafaa or Qitaf */}
                  {(paymentMethod === 'mokafaa' || paymentMethod === 'qitaf') && (
                    <div className="p-4 rounded-xl bg-blue-50 border border-blue-200 text-blue-900 text-xs space-y-2">
                      <p className="font-bold">
                        {isAr
                          ? `استبدل نقاط ${paymentMethod === 'mokafaa' ? 'مكافأة الراجحي' : 'قطاف STC'} لتسديد جزء أو كامل قيمة الحجز.`
                          : `Redeem your ${paymentMethod === 'mokafaa' ? 'Mokafaa' : 'Qitaf'} loyalty points directly towards this booking.`}
                      </p>
                      <p className="text-gray-600">
                        {isAr ? 'سيصلك رمز تحقق OTP عبر جوالك المسجل في البرنامج.' : 'An OTP verification code will be sent to your registered mobile number.'}
                      </p>
                    </div>
                  )}

                  {/* Voucher Code Box */}
                  <div className="pt-4 border-t border-gray-100">
                    <label className="text-xs font-bold text-gray-700 block mb-2">{isAr ? 'كوبون الخصم أو رمز العرض' : 'Apply a voucher code'}</label>
                    <div className="flex gap-2">
                      <input
                        type="text"
                        value={voucherCode}
                        onChange={(e) => setVoucherCode(e.target.value)}
                        placeholder={isAr ? 'أدخل LAYLA20' : 'Enter LAYLA20'}
                        className="flex-1 px-3.5 py-2.5 rounded-xl border border-gray-300 font-mono text-sm uppercase focus:border-[#008095] focus:outline-none"
                      />
                      <button
                        type="button"
                        onClick={handleApplyVoucher}
                        className="px-5 py-2.5 rounded-xl bg-gray-900 text-white font-bold text-xs hover:bg-black transition"
                      >
                        {isAr ? 'تطبيق' : 'Apply'}
                      </button>
                    </div>
                    {voucherApplied && (
                      <p className="text-xs text-emerald-600 font-bold mt-1.5 flex items-center gap-1">
                        <span className="material-symbols-outlined text-sm">check_circle</span>
                        {isAr ? 'تم تطبيق خصم 20% بكود LAYLA20 بنجاح!' : '20% discount with LAYLA20 applied successfully!'}
                      </p>
                    )}
                  </div>

                  {quoteInfo?.priceChanged && (
                    <div className="p-3 rounded-xl bg-amber-50 border border-amber-200 text-amber-900 text-xs font-semibold">
                      {isAr
                        ? `تم تحديث السعر النهائي من المزود إلى ${quoteInfo.amount} ${activeCurrency}.`
                        : `Supplier price updated to ${quoteInfo.amount} ${activeCurrency}.`}
                    </div>
                  )}

                  {checkoutError && (
                    <div role="alert" className="p-3 rounded-xl bg-red-50 border border-red-200 text-red-700 text-xs font-semibold">
                      {checkoutError}
                    </div>
                  )}

                  {/* Final Submit Button */}
                  <button
                    type="button"
                    onClick={handleFinalPayment}
                    disabled={isProcessing}
                    className="w-full py-4 rounded-2xl bg-emerald-600 hover:bg-emerald-700 text-white font-extrabold text-base shadow-lg transition flex items-center justify-center gap-2 disabled:opacity-50"
                  >
                    {isProcessing ? (
                      <span>{isAr ? 'جاري تأكيد الحجز...' : 'Processing Payment...'}</span>
                    ) : (
                      <>
                        <span className="material-symbols-outlined">lock</span>
                        <span>{isAr ? `تأكيد ودفع ${discountedTotal.toLocaleString()} ${activeCurrency}` : `Confirm & Pay ${discountedTotal.toLocaleString()} ${activeCurrency}`}</span>
                      </>
                    )}
                  </button>

                  {/* Back to Step 2 */}
                  <button
                    type="button"
                    onClick={() => setCurrentStep(2)}
                    className="w-full text-center text-xs text-gray-500 hover:text-gray-800 transition"
                  >
                    {isAr ? '← العودة لتعديل بيانات المسافر' : '← Back to edit traveler details'}
                  </button>
                </div>
              </div>
            )}

            {/* Success Overlay Modal */}
            {paymentSuccess && (
              <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/60 backdrop-blur-sm p-4">
                <div className="bg-white rounded-3xl p-6 sm:p-8 max-w-md w-full text-center space-y-4 shadow-2xl">
                  <div className="grid grid-cols-2 gap-2 rounded-2xl overflow-hidden">
                    <div className="relative h-24">
                      <img
                        src={getAirportImage(flight.origin, flight.originImageUrl)}
                        alt={flight.origin}
                        className="w-full h-full object-cover"
                      />
                      <div className="absolute inset-0 bg-gradient-to-t from-black/70 via-black/20 to-transparent flex items-end p-2">
                        <span className="text-white text-[11px] font-bold">
                          {getCity(flight.origin)} ({flight.origin})
                        </span>
                      </div>
                    </div>
                    <div className="relative h-24">
                      <img
                        src={getAirportImage(flight.destination, flight.destinationImageUrl)}
                        alt={flight.destination}
                        className="w-full h-full object-cover"
                      />
                      <div className="absolute inset-0 bg-gradient-to-t from-black/70 via-black/20 to-transparent flex items-end p-2">
                        <span className="text-white text-[11px] font-bold">
                          {getCity(flight.destination)} ({flight.destination})
                        </span>
                      </div>
                    </div>
                  </div>
                  <div className="w-14 h-14 rounded-full bg-emerald-100 text-emerald-600 flex items-center justify-center mx-auto text-2xl">
                    ✓
                  </div>
                  <h3 className="font-bold text-2xl text-[#0c1a30]">{isAr ? 'تم تأكيد حجزك بنجاح!' : 'Booking Confirmed!'}</h3>
                  <p className="text-xs text-gray-500 leading-relaxed">
                    {isAr
                      ? `شكراً لاختيارك ليلى تريب. تم إصدار تذكرتك الإلكترونية وإرسال تفاصيل الرحلة وإيصال الدفع إلى ${email || 'بريدك المسجل'}.`
                      : `Thank you for booking with LaylaTrip. Your e-ticket and invoice have been dispatched to ${email || 'your email'}.`}
                  </p>
                  <div className="p-3 bg-gray-50 rounded-xl font-mono text-xs text-gray-700">
                    {isAr ? 'رقم الحجز: ' : 'Booking Ref: '} <strong>{confirmedRef || 'CONFIRMED'}</strong>
                  </div>
                  <p className="text-[11px] text-[#008095] animate-pulse">
                    {isAr ? 'جاري تحويلك إلى صفحة إدارة الحجوزات...' : 'Redirecting to your booking manager...'}
                  </p>
                </div>
              </div>
            )}
          </div>

          {/* Right Sidebar: Flight Summary & Pricing Breakdown */}
          <div className="lg:col-span-4 space-y-4 sticky top-28">
            <div className="bg-white rounded-2xl p-5 border border-[#e2e5eb] shadow-sm space-y-4">
              <h3 className="font-bold text-sm text-[#0c1a30] border-b border-gray-100 pb-3 flex items-center justify-between">
                <span>{isAr ? 'ملخص الرحلة' : 'Flight summary'}</span>
                <span className="text-xs text-[#008095] font-semibold">
                  {flight.tripType === 'multi'
                    ? isAr ? 'متعدد الوجهات' : 'Multi-city'
                    : flight.tripType === 'round'
                    ? isAr ? 'ذهاب وعودة' : 'Round-trip'
                    : isAr ? 'ذهاب فقط' : 'One-way'}
                </span>
              </h3>

              {/* Airport Visual Preview */}
              <div className="grid grid-cols-2 gap-2">
                {[
                  { code: flight.origin, img: flight.originImageUrl },
                  { code: flight.destination, img: flight.destinationImageUrl },
                ].map((ap) => {
                  const info = getAirportInfo(ap.code);
                  return (
                    <div key={ap.code} className="relative h-20 rounded-xl overflow-hidden border border-gray-100">
                      <img
                        src={getAirportImage(ap.code, ap.img)}
                        alt={ap.code}
                        className="w-full h-full object-cover"
                      />
                      <div className="absolute inset-0 bg-gradient-to-t from-black/75 via-black/20 to-transparent flex flex-col justify-end p-2">
                        <span className="text-white text-[11px] font-bold leading-tight">
                          {isAr ? info.cityAr : info.city} ({ap.code})
                        </span>
                        <span className="text-white/80 text-[9px] truncate">
                          {isAr ? info.nameAr : info.name}
                        </span>
                      </div>
                    </div>
                  );
                })}
              </div>

              {/* Departure Leg */}
              <div className="space-y-1.5 text-xs">
                <div className="flex items-center justify-between font-bold text-[#0c1a30]">
                  <span>{isAr ? 'رحلة الذهاب' : 'Departure'}</span>
                  <span className="text-gray-500 font-normal">{flight.departureDate}</span>
                </div>
                <div className="p-3 bg-gray-50 rounded-xl space-y-1">
                  <div className="flex items-center justify-between">
                    <span className="font-bold text-gray-800">{isAr ? flight.airlineNameAr : flight.airlineName}</span>
                    <span className="text-[10px] text-gray-500 font-mono">{flight.flightNumber}</span>
                  </div>
                  <div className="flex items-center justify-between text-gray-700 font-bold pt-1">
                    <span>{flight.depTime24} ({flight.origin})</span>
                    <span className="text-gray-400 font-normal">→</span>
                    <span>{flight.arrTime24} ({flight.destination})</span>
                  </div>
                  <p className="text-[10px] text-gray-500">
                    {getCity(flight.origin)} ({flight.origin}) → {getCity(flight.destination)} ({flight.destination})
                  </p>
                </div>
              </div>

              {/* Return Leg if Round-trip */}
              {flight.returnLeg && (
                <div className="space-y-1.5 text-xs pt-1">
                  <div className="flex items-center justify-between font-bold text-[#0c1a30]">
                    <span>{isAr ? 'رحلة العودة' : 'Return'}</span>
                    <span className="text-gray-500 font-normal">{flight.returnDate}</span>
                  </div>
                  <div className="p-3 bg-gray-50 rounded-xl space-y-1">
                    <div className="flex items-center justify-between">
                      <span className="font-bold text-gray-800">{isAr ? flight.returnLeg.airlineNameAr || flight.airlineNameAr : flight.returnLeg.airlineName || flight.airlineName}</span>
                    </div>
                    <div className="flex items-center justify-between text-gray-700 font-bold pt-1">
                      <span>{flight.returnLeg.depTime24} ({flight.returnLeg.origin})</span>
                      <span className="text-gray-400 font-normal">→</span>
                      <span>{flight.returnLeg.arrTime24} ({flight.returnLeg.destination})</span>
                    </div>
                    <p className="text-[10px] text-gray-500">
                      {getCity(flight.returnLeg.origin)} → {getCity(flight.returnLeg.destination)}
                    </p>
                  </div>
                </div>
              )}

              {/* Cancellation & Change Rules */}
              <div className="pt-3 border-t border-gray-100 text-[11px] space-y-1">
                <div className="flex items-center gap-1.5 text-rose-600">
                  <span>✕</span>
                  <span>{isAr ? 'غير قابلة للاسترداد بعد الإصدار' : 'Non-refundable'}</span>
                </div>
                <div className="flex items-center gap-1.5 text-emerald-600">
                  <span>✓</span>
                  <span>{isAr ? 'قابلة لتعديل التاريخ (مع رسوم)' : 'Changeable with airline fees'}</span>
                </div>
              </div>

              {/* Price Breakdown */}
              <div className="pt-3 border-t border-gray-100 space-y-2 text-xs">
                <div className="flex justify-between text-gray-600">
                  <span>{isAr ? 'سعر التذكرة (شامل الضريبة)' : 'Flight (incl. VAT)'}</span>
                  <span className="font-bold font-mono">{basePrice.toLocaleString()} {activeCurrency}</span>
                </div>
                <div className="flex justify-between text-gray-600">
                  <span>{isAr ? 'رسوم الخدمة وإصدار التذكرة' : 'Service fee'}</span>
                  <span className="font-bold font-mono">{serviceFee} {activeCurrency}</span>
                </div>
                {voucherApplied && (
                  <div className="flex justify-between text-emerald-600 font-bold">
                    <span>{isAr ? 'خصم الكوبون (20%)' : 'Voucher discount (20%)'}</span>
                    <span>-{(basePayable * 0.2).toFixed(2)} {activeCurrency}</span>
                  </div>
                )}
                <div className="pt-2 border-t border-gray-200 flex justify-between items-baseline text-sm">
                  <span className="font-bold text-[#0c1a30]">{isAr ? 'الإجمالي النهائي' : 'Total (incl. VAT)'}</span>
                  <span className="font-extrabold text-xl text-rose-500 font-mono">
                    {discountedTotal.toLocaleString()} {activeCurrency}
                  </span>
                </div>
              </div>
            </div>
          </div>

        </div>
      </div>

      <Footer />
    </div>
  );
}
