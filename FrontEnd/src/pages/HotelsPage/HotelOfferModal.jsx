import React, { useState, useEffect } from 'react';
import { useTranslation } from 'react-i18next';
import { hotelService } from '../../services/hotelService';
import { createTraveler } from '../../services/api';

/**
 * HotelOfferModal — Implements the backend Booking Flow preview:
 * Selected Offer -> Revalidate Price & Availability -> Ready for Pending Booking & Payment.
 */
export const HotelOfferModal = ({ hotel, searchParams, onClose }) => {
  const { t, i18n } = useTranslation();
  const isAr = (i18n.language || 'en').startsWith('ar');

  const [revalidationState, setRevalidationState] = useState('idle');
  const [sessionId, setSessionId] = useState(null);
  const guestCount = Math.max(1, (searchParams?.adultsCount || 2) * (searchParams?.roomsCount || 1));
  const [guests, setGuests] = useState(() => Array.from({length: guestCount}, (_,i)=>({ firstName: i===0?'Mostafa':'', lastName: i===0?'Ahmed':'', phone: i===0?'+966541234567':'' })));
  const [bookingState, setBookingState] = useState('idle');
  const [confirmation, setConfirmation] = useState('');
  const [bookingError, setBookingError] = useState('');

  useEffect(() => {
    setRevalidationState('idle');
  }, [hotel?.id]);

  if (!hotel) return null;

  const nights = searchParams?.nights || 4;
  const rooms = searchParams?.roomsCount || 1;
  const totalAmount = hotel.offer.totalPrice * nights * rooms;

  const handleRevalidate = async () => {
    setRevalidationState('checking');
    try {
      const res = await hotelService.revalidateOffer({
        offerId: hotel.offer.id,
        providerOfferReference: hotel.offer.providerOfferReference,
      });
      setSessionId(res?.sessionId || res?.prebookSessionId || null);
      setRevalidationState('valid');
    } catch (e) {
      setBookingError(e?.message || 'Could not revalidate offer');
      setRevalidationState('error');
    }
  };

  const handleBook = async () => {
    setBookingState('booking'); setBookingError('');
    try {
      const travelers = [];
      for (const g of guests) {
        travelers.push(await createTraveler({
          firstName: g.firstName, lastName: g.lastName,
          dateOfBirth: '1995-05-15', nationality: 'SA',
          passportNumber: 'A12345678', passportExpiryDate: '2030-08-20',
        }));
      }
      const priced = await hotelService.priceHotelBooking(sessionId);
      const booking = await hotelService.createHotelBooking({
        prebookSessionId: sessionId,
        approvedAmount: Math.round(Number(priced?.amount ?? totalAmount) * 100) / 100,
        approvedCurrency: priced?.currency || hotel.offer.currency,
        travelers: travelers.map((t,i)=>({ travelerId: t.id, title: 'mr', gender: 'm', phone: guests[i].phone || guests[0].phone, room: Math.floor(i/(searchParams?.adultsCount||2))+1 })),
      }, `hotel-${Date.now()}-${Math.random().toString(36).slice(2)}`);
      setConfirmation(booking?.confirmationReference || `LT-${booking?.id || ''}`);
      setBookingState('done');
    } catch (e) {
      setBookingError(e?.message || 'Booking failed');
      setBookingState('idle');
    }
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-inverse-surface/60 backdrop-blur-sm p-4">
      <div className="bg-surface-container-lowest rounded-3xl max-w-xl w-full max-h-[92vh] overflow-y-auto shadow-2xl border border-outline-variant/20">
        <div className="relative h-52">
          <div
            className="w-full h-full bg-cover bg-center"
            style={{ backgroundImage: `url('${hotel.image}')` }}
          />
          <div className="absolute inset-0 bg-gradient-to-t from-inverse-surface/85 via-transparent to-transparent" />
          <button
            type="button"
            onClick={onClose}
            aria-label="Close"
            className="absolute top-4 ltr:right-4 rtl:left-4 w-9 h-9 rounded-full bg-surface-container-lowest/90 text-on-surface flex items-center justify-center hover:bg-surface-container transition-colors"
          >
            <span className="material-symbols-outlined text-[20px]">close</span>
          </button>
          <div className="absolute bottom-4 left-5 right-5 text-white">
            <span className="text-xs text-tertiary-fixed font-semibold">
              {isAr ? `${hotel.cityAr}، ${hotel.countryAr}` : `${hotel.city}, ${hotel.country}`}
            </span>
            <h3 className="font-manrope text-xl font-bold">
              {isAr ? hotel.nameAr : hotel.name}
            </h3>
          </div>
        </div>

        <div className="p-6 space-y-4">
          <div className="bg-surface-container-low rounded-2xl p-4 space-y-2">
            <div className="text-sm font-bold text-on-surface">
              {isAr ? hotel.offer.roomDescriptionAr : hotel.offer.roomDescription}
            </div>
            <div className="text-xs text-tertiary font-medium">
              {isAr ? hotel.offer.cancellationPolicyAr : hotel.offer.cancellationPolicy}
            </div>
          </div>

          <div className="grid grid-cols-2 gap-3 text-xs sm:text-sm">
            <div className="p-3 rounded-xl border border-outline-variant/30">
              <span className="text-outline block text-[11px]">{t('hotels.search.datesLabel')}</span>
              <span className="font-bold text-on-surface">
                {searchParams.checkIn} → {searchParams.checkOut}
              </span>
            </div>
            <div className="p-3 rounded-xl border border-outline-variant/30">
              <span className="text-outline block text-[11px]">
                {t('hotels.search.roomsGuestsLabel')}
              </span>
              <span className="font-bold text-on-surface">
                {t('hotels.search.roomsAdultsSummary', {
                  rooms,
                  adults: searchParams.adultsCount || 2,
                })}
              </span>
            </div>
          </div>

          {revalidationState === 'valid' && (
            <div className="flex items-start gap-2.5 p-3.5 rounded-xl bg-emerald-50 border border-emerald-200 text-emerald-800 text-xs sm:text-sm">
              <span className="material-symbols-outlined text-[20px] text-emerald-600 shrink-0">
                check_circle
              </span>
              <div>
                <p className="font-bold">{t('hotels.modal.revalidatedTitle')}</p>
                <p className="text-xs opacity-90">{t('hotels.modal.revalidatedDesc')}</p>
              </div>
            </div>
          )}

          {revalidationState === 'valid' && bookingState !== 'done' && (
            <div className="space-y-3">
              {guests.map((g,i)=>(
                <div key={i} className="grid grid-cols-2 gap-3">
                  <input value={g.firstName} onChange={(e)=>setGuests(guests.map((x,j)=>j===i?{...x,firstName:e.target.value}:x))} placeholder={`Guest ${i+1} first name`} className="p-3 rounded-xl border border-outline-variant/30" />
                  <input value={g.lastName} onChange={(e)=>setGuests(guests.map((x,j)=>j===i?{...x,lastName:e.target.value}:x))} placeholder={`Guest ${i+1} last name`} className="p-3 rounded-xl border border-outline-variant/30" />
                  <input value={g.phone} onChange={(e)=>setGuests(guests.map((x,j)=>j===i?{...x,phone:e.target.value}:x))} placeholder={`Guest ${i+1} phone`} className="p-3 rounded-xl border border-outline-variant/30 col-span-2" />
                </div>
              ))}
            </div>
          )}
          {bookingError && <p className="text-sm text-red-600">{bookingError}</p>}
          {bookingState === 'done' && <p className="text-sm font-bold text-emerald-700">Booking confirmed (Ref: {confirmation})</p>}
          <div className="pt-3 border-t border-outline-variant/20 flex items-center justify-between gap-4">
            <div>
              <span className="text-xs text-outline block">
                {t('hotels.results.totalForNights', { nights, rooms })}
              </span>
              <span className="font-manrope text-2xl font-bold text-on-surface">
                {hotel.offer.currency} {totalAmount.toLocaleString()}
              </span>
            </div>

            <button
              type="button"
              onClick={revalidationState === 'valid' ? handleBook : handleRevalidate}
              disabled={revalidationState === 'checking' || bookingState === 'booking' || bookingState === 'done'}
              className="px-6 py-3 rounded-xl bg-primary hover:bg-primary-container text-on-primary text-sm font-bold transition-colors shadow-sm disabled:opacity-60"
            >
              {revalidationState === 'checking'
                ? t('hotels.modal.revalidating')
                : revalidationState === 'valid'
                ? t('hotels.modal.proceedToTravelers')
                : t('hotels.modal.revalidateAndBook')}
            </button>
          </div>
        </div>
      </div>
    </div>
  );
};

export default HotelOfferModal;
