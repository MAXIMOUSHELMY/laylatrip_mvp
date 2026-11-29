import React, { useState, useEffect } from 'react';
import { Link } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import Header from '../../components/layout/Header';
import Footer from '../../components/layout/Footer';
import apiClient from '../../services/api';
import authService from '../../services/authService';

export default function ManageBookingPage() {
  const { i18n } = useTranslation();
  const isAr = (i18n.language || 'en').startsWith('ar');
  const isLoggedIn = Boolean(authService.getToken());

  const [flightOrders, setFlightOrders] = useState([]);
  const [stayOrders, setStayOrders] = useState([]);
  const [loading, setLoading] = useState(false);
  const [referenceQuery, setReferenceQuery] = useState('');
  const [statusMessage, setStatusMessage] = useState('');

  const loadTrips = async () => {
    if (!isLoggedIn) return;
    setLoading(true);
    try {
      const [flights, stays] = await Promise.all([
        apiClient.get('/test-orders').catch(() => []),
        apiClient.get('/test-stays').catch(() => []),
      ]);
      setFlightOrders(Array.isArray(flights) ? flights : []);
      setStayOrders(Array.isArray(stays) ? stays : []);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadTrips();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [isLoggedIn]);

  const handleCancelStay = async (bookingId) => {
    try {
      await apiClient.post(`/test-stays/${bookingId}/cancellation`, { confirmed: true });
      setStatusMessage(
        isAr ? 'تم إرسال طلب إلغاء حجز الفندق بنجاح.' : 'Stay cancellation submitted successfully.'
      );
      loadTrips();
    } catch (err) {
      setStatusMessage(err?.message || (isAr ? 'تعذر الإلغاء حالياً.' : 'Unable to cancel booking.'));
    }
  };

  return (
    <div className="min-h-screen bg-surface text-on-surface flex flex-col">
      <Header />

      <section className="pt-28 pb-12 lg:pt-36 lg:pb-16 bg-gradient-to-br from-[#0b2347] via-[#13386b] to-[#1a4b8c] text-white">
        <div className="max-w-5xl mx-auto px-4 sm:px-6 lg:px-8">
          <h1 className="font-manrope text-3xl sm:text-4xl font-extrabold">
            {isAr ? 'إدارة حجوزاتي' : 'Manage My Bookings'}
          </h1>
          <p className="mt-2 text-white/80 text-sm sm:text-base">
            {isAr
              ? 'استعرض رحلاتك وحجوزات الفنادق، أو تحقق من حالة الحجز والإلغاء.'
              : 'View your flight & hotel reservations, check status, or request cancellations.'}
          </p>
        </div>
      </section>

      <main className="flex-1 max-w-5xl w-full mx-auto px-4 sm:px-6 lg:px-8 py-12 space-y-8">
        {statusMessage && (
          <div className="p-4 rounded-xl bg-primary/10 text-primary text-sm font-semibold">
            {statusMessage}
          </div>
        )}

        {!isLoggedIn ? (
          <div className="bg-white rounded-2xl border border-outline-variant/40 p-8 text-center shadow-sm">
            <span className="material-symbols-outlined text-4xl text-primary mb-2">
              confirmation_number
            </span>
            <h2 className="font-manrope text-xl font-bold mb-2">
              {isAr ? 'سجّل الدخول لعرض جميع حجوزاتك' : 'Sign in to view all your trips'}
            </h2>
            <p className="text-sm text-on-surface-variant max-w-md mx-auto mb-6">
              {isAr
                ? 'يمكنك تسجيل الدخول بحسابك في ليلى تريب لإدارة حجوزات الطيران والفنادق والمواصلات.'
                : 'Sign in to your LaylaTrip account to manage flight orders, hotel stays, and cancellations.'}
            </p>
            <div className="flex flex-wrap justify-center gap-3">
              <Link
                to="/signin"
                className="px-6 py-3 rounded-xl bg-primary text-white font-bold text-sm"
              >
                {isAr ? 'تسجيل الدخول' : 'Sign In'}
              </Link>
              <Link
                to="/register"
                className="px-6 py-3 rounded-xl border border-outline-variant text-on-surface font-bold text-sm"
              >
                {isAr ? 'إنشاء حساب' : 'Create Account'}
              </Link>
            </div>
          </div>
        ) : loading ? (
          <div className="text-center py-12 text-sm text-on-surface-variant">
            {isAr ? 'جاري تحميل حجوزاتك...' : 'Loading your bookings...'}
          </div>
        ) : (
          <>
            <div className="flex items-center justify-between gap-4">
              <input
                type="text"
                value={referenceQuery}
                onChange={(e) => setReferenceQuery(e.target.value)}
                placeholder={isAr ? 'ابحث برقم الحجز أو الوجهة...' : 'Filter by booking reference or route...'}
                className="w-full max-w-sm px-4 py-2.5 rounded-xl border border-outline-variant/50 bg-white text-sm"
              />
            </div>

            <section className="space-y-4">
              <h2 className="font-manrope text-xl font-bold">
                {isAr ? `حجوزات الطيران (${flightOrders.length})` : `Flight Bookings (${flightOrders.length})`}
              </h2>
              {flightOrders.length === 0 ? (
                <p className="text-sm text-on-surface-variant">
                  {isAr ? 'لا توجد حجوزات طيران حالياً.' : 'No flight bookings found yet.'}
                </p>
              ) : (
                <div className="grid gap-4">
                  {flightOrders
                    .filter((o) =>
                      !referenceQuery ||
                      JSON.stringify(o).toLowerCase().includes(referenceQuery.toLowerCase())
                    )
                    .map((order) => (
                      <div
                        key={order.offer_id || order.order_id}
                        className="bg-white rounded-2xl border border-outline-variant/30 p-5 flex flex-wrap items-center justify-between gap-4"
                      >
                        <div>
                          <div className="font-bold text-base">{order.route}</div>
                          <div className="text-xs text-on-surface-variant mt-1">
                            Ref: {order.booking_reference || order.order_id} • Status: {order.status}
                          </div>
                        </div>
                        <div className="font-manrope font-extrabold text-primary text-lg">
                          {order.amount} {order.currency}
                        </div>
                      </div>
                    ))}
                </div>
              )}
            </section>

            <section className="space-y-4">
              <h2 className="font-manrope text-xl font-bold">
                {isAr ? `حجوزات الفنادق (${stayOrders.length})` : `Hotel Stays (${stayOrders.length})`}
              </h2>
              {stayOrders.length === 0 ? (
                <p className="text-sm text-on-surface-variant">
                  {isAr ? 'لا توجد حجوزات فنادق حالياً.' : 'No hotel stay bookings found yet.'}
                </p>
              ) : (
                <div className="grid gap-4">
                  {stayOrders
                    .filter((s) =>
                      !referenceQuery ||
                      JSON.stringify(s).toLowerCase().includes(referenceQuery.toLowerCase())
                    )
                    .map((stay) => (
                      <div
                        key={stay.quote_id || stay.booking_id}
                        className="bg-white rounded-2xl border border-outline-variant/30 p-5 flex flex-wrap items-center justify-between gap-4"
                      >
                        <div>
                          <div className="font-bold text-base">{stay.hotel}</div>
                          <div className="text-xs text-on-surface-variant mt-1">
                            Ref: {stay.booking_reference || stay.booking_id} • Status: {stay.status}
                          </div>
                        </div>
                        <div className="flex items-center gap-4">
                          <span className="font-manrope font-extrabold text-primary text-lg">
                            {stay.amount} {stay.currency}
                          </span>
                          {stay.status === 'TEST_BOOKING_CONFIRMED' && stay.booking_id && (
                            <button
                              type="button"
                              onClick={() => handleCancelStay(stay.booking_id)}
                              className="px-4 py-2 rounded-xl border border-red-200 text-red-600 hover:bg-red-50 text-xs font-bold"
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
          </>
        )}
      </main>

      <Footer />
    </div>
  );
}
