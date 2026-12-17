import React, { useState, useEffect, useCallback } from 'react';
import { Link, useLocation } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import Header from '../../components/layout/Header';
import Footer from '../../components/layout/Footer';
import {
  listBookings,
  getCancellationQuote,
  cancelBooking,
  reconcileBooking,
} from '../../services/api';
import authService from '../../services/authService';
import { getAirportImage, getAirportInfo } from '../../constants/flightsData';

function parseItineraryData(booking) {
  let parsed = booking?.itinerary;
  if (typeof parsed === 'string') {
    try {
      parsed = JSON.parse(parsed);
    } catch {
      parsed = null;
    }
  }
  return parsed && typeof parsed === 'object' ? parsed : null;
}

function extractFlightAirports(booking) {
  const parsed = parseItineraryData(booking);
  let origin = parsed?.origin || parsed?.from || '';
  let destination = parsed?.destination || parsed?.to || '';
  if ((!origin || !destination) && typeof parsed?.route === 'string') {
    const codes = parsed.route.match(/\b[A-Z]{3}\b/g);
    if (codes && codes.length >= 2) {
      origin = origin || codes[0];
      destination = destination || codes[1];
    }
  }
  if (Array.isArray(parsed?.segments) && parsed.segments.length > 0) {
    origin = origin || parsed.segments[0]?.origin || '';
    destination = destination || parsed.segments.find(x=>(x.sliceOrder??1)===1)?.destination || parsed.segments[0]?.destination || '';
  }
  return {
    origin: origin || 'RUH',
    destination: destination || 'DXB',
    originImageUrl:
      parsed?.originImageUrl ||
      parsed?.airportImageUrl ||
      booking?.originImageUrl ||
      booking?.imageUrl ||
      null,
    destinationImageUrl:
      parsed?.destinationImageUrl ||
      parsed?.imageUrl ||
      booking?.destinationImageUrl ||
      booking?.imageUrl ||
      null,
  };
}

function parseItineraryTitle(booking, isAr) {
  const parsed = parseItineraryData(booking);
  if (parsed) {
    if (parsed.route && !/King Khalid.*King Khalid/.test(parsed.route)) return parsed.route;
    const a=extractFlightAirports(booking); if(a.origin&&a.destination) return `${a.origin} → ${a.destination}`;
    if (parsed.hotelName || parsed.hotel) return parsed.hotelName || parsed.hotel;
    if (parsed.origin && parsed.destination) return `${parsed.origin} → ${parsed.destination}`;
    if (parsed.city) return parsed.city;
  }
  const typeLabel =
    (booking?.type || '').toUpperCase() === 'HOTEL'
      ? isAr
        ? 'حجز فندق'
        : 'Hotel Stay'
      : isAr
      ? 'حجز طيران'
      : 'Flight Booking';
  return `${typeLabel} #${booking?.id ?? ''}`;
}

export default function ManageBookingPage() {
  const { i18n } = useTranslation();
  const lang = (i18n.language || 'en').split('-')[0].toLowerCase();
  const isAr = lang === 'ar';
  const isHi = lang === 'hi';
  const location = useLocation();
  const isLoggedIn = Boolean(authService.getToken());

  const [bookings, setBookings] = useState([]);
  const [loading, setLoading] = useState(false);
  const [loadingMore, setLoadingMore] = useState(false);
  const [hasMore, setHasMore] = useState(false);
  const [referenceQuery, setReferenceQuery] = useState('');
  const [statusMessage, setStatusMessage] = useState('');
  const [pendingCancel, setPendingCancel] = useState(null); // { booking, quoteData }
  const [cancelBusyId, setCancelBusyId] = useState(null);

  const loadTrips = useCallback(async () => {
    if (!isLoggedIn) return;
    setLoading(true);
    try {
      const list = await listBookings();
      const items = Array.isArray(list) ? list : [];
      setBookings(items);
      setHasMore(items.length >= 20);
    } catch (err) {
      setStatusMessage(
        err?.message || (isAr ? 'تعذر تحميل الحجوزات حالياً.' : 'Unable to load bookings.')
      );
    } finally {
      setLoading(false);
    }
  }, [isLoggedIn, isAr]);

  useEffect(() => {
    loadTrips();
  }, [loadTrips]);

  useEffect(() => {
    const nb = location.state?.newBooking;
    if (nb?.reference) {
      setStatusMessage(
        isAr
          ? `تم تأكيد الحجز بنجاح (المرجع: ${nb.reference}).`
          : `Booking confirmed (Ref: ${nb.reference}).`
      );
    }
  }, [location.state, isAr]);

  const handleLoadMore = async () => {
    if (!bookings.length || loadingMore) return;
    const lastId = bookings[bookings.length - 1]?.id;
    if (lastId === undefined || lastId === null) return;
    setLoadingMore(true);
    try {
      const next = await listBookings(lastId);
      const items = Array.isArray(next) ? next : [];
      if (items.length > 0) {
        setBookings((prev) => [...prev, ...items]);
        setHasMore(items.length >= 20);
      } else {
        setHasMore(false);
      }
    } catch {
      setHasMore(false);
    } finally {
      setLoadingMore(false);
    }
  };

  const handleRequestCancelQuote = async (booking) => {
    setCancelBusyId(booking.id);
    setStatusMessage('');
    try {
      const quoteData = await getCancellationQuote(booking.id);
      setPendingCancel({ booking, quoteData });
    } catch (err) {
      setStatusMessage(
        err?.message || (isAr ? 'تعذر جلب شروط الإلغاء حالياً.' : 'Unable to fetch cancellation quote.')
      );
    } finally {
      setCancelBusyId(null);
    }
  };

  const handleConfirmCancel = async () => {
    if (!pendingCancel) return;
    const { booking, quoteData } = pendingCancel;
    const isHotel = (booking.type || '').toUpperCase() === 'HOTEL';
    setCancelBusyId(booking.id);
    try {
      await cancelBooking(booking.id, {
        quote: quoteData?.quote,
        ...(isHotel ? { acceptPossibleHotelCharges: true } : {}),
      });
      setPendingCancel(null);
      setStatusMessage(
        isAr ? 'تم إرسال طلب إلغاء الحجز بنجاح.' : 'Booking cancellation submitted successfully.'
      );
      loadTrips();
    } catch (err) {
      setStatusMessage(err?.message || (isAr ? 'تعذر الإلغاء حالياً.' : 'Unable to cancel booking.'));
    } finally {
      setCancelBusyId(null);
    }
  };

  const handleReconcile = async (bookingId) => {
    setCancelBusyId(bookingId);
    try {
      await reconcileBooking(bookingId);
      await loadTrips();
      setStatusMessage(
        isAr ? 'تم تحديث حالة الحجز.' : 'Booking status reconciled.'
      );
    } catch (err) {
      setStatusMessage(err?.message || (isAr ? 'تعذر تحديث الحالة حالياً.' : 'Unable to reconcile booking.'));
    } finally {
      setCancelBusyId(null);
    }
  };

  const flightOrders = bookings.filter(
    (b) => (b.type || 'FLIGHT').toUpperCase() !== 'HOTEL'
  );
  const stayOrders = bookings.filter(
    (b) => (b.type || '').toUpperCase() === 'HOTEL'
  );

  const filterByQuery = (item) =>
    !referenceQuery ||
    JSON.stringify(item).toLowerCase().includes(referenceQuery.toLowerCase());

  return (
    <div className="min-h-screen bg-surface text-on-surface flex flex-col">
      <Header />

      <section className="pt-28 pb-12 lg:pt-36 lg:pb-16 bg-gradient-to-br from-[#0b2347] via-[#13386b] to-[#1a4b8c] text-white">
        <div className="max-w-5xl mx-auto px-4 sm:px-6 lg:px-8">
          <h1 className="font-manrope text-3xl sm:text-4xl font-extrabold">
            {isHi ? 'मेरी बुकिंग प्रबंधित करें' : isAr ? 'إدارة حجوزاتي' : 'Manage My Bookings'}
          </h1>
          <p className="mt-2 text-white/80 text-sm sm:text-base">
            {isHi
              ? 'अपनी उड़ान और होटल बुकिंग देखें, स्थिति जांचें या रद्दीकरण का अनुरोध करें।'
              : isAr
              ? 'استعرض رحلاتك وحجوزات الفنادق، أو تحقق من حالة الحجز والإلغاء.'
              : 'View your flight & hotel reservations, check status, or request cancellations.'}
          </p>
        </div>
      </section>

      <main className="flex-1 max-w-5xl w-full mx-auto px-4 sm:px-6 lg:px-8 py-12 space-y-8">
        {statusMessage && (
          <div
            role="status"
            aria-live="polite"
            className="p-4 rounded-xl bg-primary/10 text-primary text-sm font-semibold"
          >
            {statusMessage}
          </div>
        )}

        {pendingCancel && (
          <div className="bg-white rounded-2xl border border-amber-300 p-5 shadow-sm space-y-3">
            <h3 className="font-bold text-base text-[#0c1a30]">
              {isAr ? 'تأكيد إلغاء الحجز' : 'Confirm Booking Cancellation'}
            </h3>
            <p className="text-xs text-on-surface-variant">
              {pendingCancel.quoteData?.policy ||
                (isAr ? 'يرجى مراجعة تفاصيل الإلغاء قبل التأكيد.' : 'Please review cancellation terms before confirming.')}
            </p>
            {pendingCancel.quoteData?.refundAmount !== null &&
              pendingCancel.quoteData?.refundAmount !== undefined && (
                <p className="text-sm font-bold text-emerald-700">
                  {isAr ? 'المبلغ المسترد المتوقع:' : 'Refundable amount:'}{' '}
                  {pendingCancel.quoteData.refundAmount} {pendingCancel.quoteData.currency || pendingCancel.booking.currency}
                </p>
              )}
            <div className="flex flex-wrap gap-3 pt-1">
              <button
                type="button"
                onClick={handleConfirmCancel}
                disabled={cancelBusyId === pendingCancel.booking.id}
                className="px-4 py-2 rounded-xl bg-red-600 text-white text-xs font-bold hover:bg-red-700 disabled:opacity-50"
              >
                {isAr ? 'تأكيد الإلغاء' : 'Confirm Cancellation'}
              </button>
              <button
                type="button"
                onClick={() => setPendingCancel(null)}
                className="px-4 py-2 rounded-xl border border-outline-variant text-xs font-bold text-on-surface"
              >
                {isAr ? 'تراجع' : 'Keep Booking'}
              </button>
            </div>
          </div>
        )}

        {!isLoggedIn ? (
          <div className="bg-white rounded-2xl border border-outline-variant/40 p-8 text-center shadow-sm">
            <span className="material-symbols-outlined text-4xl text-primary mb-2">
              confirmation_number
            </span>
            <h2 className="font-manrope text-xl font-bold mb-2">
              {isHi ? 'अपनी सभी यात्राएं देखने के लिए साइन इन करें' : isAr ? 'سجّل الدخول لعرض جميع حجوزاتك' : 'Sign in to view all your trips'}
            </h2>
            <p className="text-sm text-on-surface-variant max-w-md mx-auto mb-6">
              {isHi
                ? 'उड़ान और होटल बुकिंग प्रबंधित करने के लिए अपने LaylaTrip खाते में साइन इन करें।'
                : isAr
                ? 'يمكنك تسجيل الدخول بحسابك في ليلى تريب لإدارة حجوزات الطيران والفنادق والمواصلات.'
                : 'Sign in to your LaylaTrip account to manage flight orders, hotel stays, and cancellations.'}
            </p>
            <div className="flex flex-wrap justify-center gap-3">
              <Link
                to="/signin"
                className="px-6 py-3 rounded-xl bg-primary text-white font-bold text-sm"
              >
                {isHi ? 'साइन इन' : isAr ? 'تسجيل الدخول' : 'Sign In'}
              </Link>
              <Link
                to="/register"
                className="px-6 py-3 rounded-xl border border-outline-variant text-on-surface font-bold text-sm"
              >
                {isHi ? 'खाता बनाएं' : isAr ? 'إنشاء حساب' : 'Create Account'}
              </Link>
            </div>
          </div>
        ) : loading ? (
          <div className="text-center py-12 text-sm text-on-surface-variant" aria-busy="true">
            {isHi ? 'आपकी बुकिंग लोड हो रही हैं...' : isAr ? 'جاري تحميل حجوزاتك...' : 'Loading your bookings...'}
          </div>
        ) : (
          <>
            <div className="flex items-center justify-between gap-4">
              <input
                type="text"
                value={referenceQuery}
                onChange={(e) => setReferenceQuery(e.target.value)}
                placeholder={isHi ? 'बुकिंग रेफरेंस या रूट से खोजें...' : isAr ? 'ابحث برقم الحجز أو الوجهة...' : 'Filter by booking reference or route...'}
                className="w-full max-w-sm px-4 py-2.5 rounded-xl border border-outline-variant/50 bg-white text-sm"
              />
            </div>

            <section className="space-y-4">
              <h2 className="font-manrope text-xl font-bold">
                {isHi ? `उड़ान बुकिंग (${flightOrders.length})` : isAr ? `حجوزات الطيران (${flightOrders.length})` : `Flight Bookings (${flightOrders.length})`}
              </h2>
              {flightOrders.length === 0 ? (
                <p className="text-sm text-on-surface-variant">
                  {isHi ? 'अभी तक कोई उड़ान बुकिंग नहीं मिली।' : isAr ? 'لا توجد حجوزات طيران حالياً.' : 'No flight bookings found yet.'}
                </p>
              ) : (
                <div className="grid gap-4">
                  {flightOrders.filter(filterByQuery).map((order) => {
                    const ap = extractFlightAirports(order);
                    const origInfo = getAirportInfo(ap.origin);
                    const destInfo = getAirportInfo(ap.destination);
                    return (
                    <div
                      key={order.id}
                      className="bg-white rounded-2xl border border-outline-variant/30 p-4 sm:p-5 flex flex-wrap items-center justify-between gap-4"
                    >
                      <div className="flex items-center gap-4 min-w-0">
                        {/* Origin & Destination Airport Thumbnails */}
                        <div className="flex items-center -space-x-2 rtl:space-x-reverse shrink-0">
                          <img
                            src={getAirportImage(ap.origin, ap.originImageUrl)}
                            alt={ap.origin}
                            title={isAr ? origInfo.nameAr : origInfo.name}
                            className="w-12 h-12 rounded-xl object-cover border-2 border-white shadow-sm"
                          />
                          <img
                            src={getAirportImage(ap.destination, ap.destinationImageUrl)}
                            alt={ap.destination}
                            title={isAr ? destInfo.nameAr : destInfo.name}
                            className="w-12 h-12 rounded-xl object-cover border-2 border-white shadow-sm"
                          />
                        </div>
                        <div className="min-w-0">
                          <div className="font-bold text-base truncate">{parseItineraryTitle(order, isAr)}</div>
                          <div className="text-[11px] text-on-surface-variant truncate">
                            {isAr ? origInfo.nameAr : origInfo.name} → {isAr ? destInfo.nameAr : destInfo.name}
                          </div>
                          <div className="text-xs text-on-surface-variant mt-0.5">
                            Ref: {order.confirmationReference || order.id} • Status: {order.status}
                            {order.paymentStatus ? ` • Payment: ${order.paymentStatus}` : ''}
                            {order.simulatedPayment ? (isAr ? ' (دفع تجريبي)' : ' (Simulated)') : ''}
                          </div>
                        </div>
                      </div>
                      <div className="flex items-center gap-4">
                        <div className="font-manrope font-extrabold text-primary text-lg">
                          {order.amount ?? '--'} {order.currency || ''}
                        </div>
                        {(order.status === 'PENDING' || order.status === 'UNKNOWN') && (
                          <button
                            type="button"
                            onClick={() => handleReconcile(order.id)}
                            disabled={cancelBusyId === order.id}
                            className="px-4 py-2 rounded-xl border border-primary/30 text-primary hover:bg-primary/5 text-xs font-bold disabled:opacity-50"
                          >
                            {isAr ? 'تحديث الحالة' : 'Check Status'}
                          </button>
                        )}
                        {order.status === 'CONFIRMED' && (
                          <button
                            type="button"
                            onClick={() => handleRequestCancelQuote(order)}
                            disabled={cancelBusyId === order.id}
                            className="px-4 py-2 rounded-xl border border-red-200 text-red-600 hover:bg-red-50 text-xs font-bold disabled:opacity-50"
                          >
                            {isAr ? 'إلغاء الحجز' : 'Cancel Flight'}
                          </button>
                        )}
                      </div>
                    </div>
                    );
                  })}
                </div>
              )}
            </section>

            <section className="space-y-4">
              <h2 className="font-manrope text-xl font-bold">
                {isHi ? `होटल बुकिंग (${stayOrders.length})` : isAr ? `حجوزات الفنادق (${stayOrders.length})` : `Hotel Stays (${stayOrders.length})`}
              </h2>
              {stayOrders.length === 0 ? (
                <p className="text-sm text-on-surface-variant">
                  {isHi ? 'अभी तक कोई होटल बुकिंग नहीं मिली।' : isAr ? 'لا توجد حجوزات فنادق حالياً.' : 'No hotel stay bookings found yet.'}
                </p>
              ) : (
                <div className="grid gap-4">
                  {stayOrders.filter(filterByQuery).map((stay) => (
                    <div
                      key={stay.id}
                      className="bg-white rounded-2xl border border-outline-variant/30 p-5 flex flex-wrap items-center justify-between gap-4"
                    >
                      <div>
                        <div className="font-bold text-base">{parseItineraryTitle(stay, isAr)}</div>
                        <div className="text-xs text-on-surface-variant mt-1">
                          Ref: {stay.confirmationReference || stay.id} • Status: {stay.status}
                          {stay.paymentStatus ? ` • Payment: ${stay.paymentStatus}` : ''}
                          {stay.simulatedPayment ? (isAr ? ' (دفع تجريبي)' : ' (Simulated)') : ''}
                        </div>
                      </div>
                      <div className="flex items-center gap-4">
                        <span className="font-manrope font-extrabold text-primary text-lg">
                          {stay.amount ?? '--'} {stay.currency || ''}
                        </span>
                        {(stay.status === 'PENDING' || stay.status === 'UNKNOWN') && (
                          <button
                            type="button"
                            onClick={() => handleReconcile(stay.id)}
                            disabled={cancelBusyId === stay.id}
                            className="px-4 py-2 rounded-xl border border-primary/30 text-primary hover:bg-primary/5 text-xs font-bold disabled:opacity-50"
                          >
                            {isAr ? 'تحديث الحالة' : 'Check Status'}
                          </button>
                        )}
                        {stay.status === 'CONFIRMED' && (
                          <button
                            type="button"
                            onClick={() => handleRequestCancelQuote(stay)}
                            disabled={cancelBusyId === stay.id}
                            className="px-4 py-2 rounded-xl border border-red-200 text-red-600 hover:bg-red-50 text-xs font-bold disabled:opacity-50"
                          >
                            {isAr ? 'إلغاء الحجز' : 'Cancel Stay'}
                          </button>
                        )}
                      </div>
                    </div>
                  ))}
                </div>
              )}
            </section>

            {hasMore && (
              <div className="text-center pt-2">
                <button
                  type="button"
                  onClick={handleLoadMore}
                  disabled={loadingMore}
                  className="px-5 py-2.5 rounded-xl border border-outline-variant text-xs font-bold text-on-surface hover:bg-surface-container-low disabled:opacity-50"
                >
                  {loadingMore
                    ? isAr
                      ? 'جاري التحميل...'
                      : 'Loading...'
                    : isAr
                    ? 'عرض المزيد'
                    : 'Load more bookings'}
                </button>
              </div>
            )}
          </>
        )}
      </main>

      <Footer />
    </div>
  );
}
