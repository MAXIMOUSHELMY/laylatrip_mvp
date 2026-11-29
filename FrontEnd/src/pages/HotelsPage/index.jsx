import React, { useState, useEffect, useCallback } from 'react';
import { useLocation } from 'react-router-dom';
import Header from '../../components/layout/Header';
import Footer from '../../components/layout/Footer';
import { HOTEL_OFFERS_CATALOG } from '../../constants/hotelsData';
import { hotelService } from '../../services/hotelService';
import { HotelsHeroSearch } from './HotelsHeroSearch';
import { HotelSearchResults } from './HotelSearchResults';
import { PopularDestinations } from './PopularDestinations';
import { ExclusiveDeals } from './ExclusiveDeals';
import { HandpickedHotels } from './HandpickedHotels';
import { InternationalAndGccStays } from './InternationalAndGccStays';
import { HotelsWhyAndEditorial } from './HotelsWhyAndEditorial';
import { HotelOfferModal } from './HotelOfferModal';

/**
 * HotelsPage — Full LaylaTrip Hotels landing and search experience,
 * integrated with Header/Footer, EN/AR i18next + RTL, and backend-aligned hotelService.
 */
export default function HotelsPage() {
  const [searchParams, setSearchParams] = useState({
    city: 'Dubai',
    checkIn: '2026-11-28',
    checkOut: '2026-12-02',
    nights: 4,
    roomsCount: 1,
    adultsCount: 2,
    childrenCount: 0,
    guestsCount: 2,
    propertyType: 'all',
    minRating: 5,
    freeCancellationOnly: true,
    breakfastIncluded: false,
  });

  const location = useLocation();
  const [hasSearched, setHasSearched] = useState(false);
  const [isSearching, setIsSearching] = useState(false);
  const [searchResults, setSearchResults] = useState([]);
  const [selectedHotel, setSelectedHotel] = useState(null);

  const normalizeBackendHotel = (item, params) => {
    if (item?.offer && item?.image) return item;
    const nights = Math.max(1, Number(item.nights || params.nights || 1));
    const rooms = Math.max(1, Number(item.rooms || params.roomsCount || 1));
    const total = parseFloat(item.amount) || 0;
    const perNight = total > 0 ? Math.round(total / (nights * rooms)) : 450;
    return {
      id: item.id,
      name: item.name || 'Accommodation',
      nameAr: item.nameAr || item.name || 'إقامة فندقية',
      city: item.city || params.city || 'Dubai',
      cityAr: item.cityAr || item.city || 'دبي',
      country: item.country || '',
      countryAr: item.countryAr || '',
      image:
        item.photoUrl ||
        'https://images.unsplash.com/photo-1566073771259-6a8506099945?auto=format&fit=crop&w=900&q=80',
      rating: Math.max(1, Math.min(5, Math.round(Number(item.rating) || 4))),
      freeCancellation: Boolean(params.freeCancellationOnly),
      breakfastIncluded: Boolean(params.breakfastIncluded),
      propertyType: 'hotels',
      offer: {
        id: item.id,
        providerOfferReference: item.id || 'DUFFEL-STAY',
        roomDescription: item.description || item.address || 'Standard Room',
        roomDescriptionAr: item.description || item.address || 'غرفة قياسية',
        cancellationPolicy: params.freeCancellationOnly
          ? 'Free cancellation available'
          : 'Standard hotel policy',
        cancellationPolicyAr: params.freeCancellationOnly
          ? 'إلغاء مجاني متاح'
          : 'سياسة الفندق القياسية',
        totalPrice: perNight,
        currency: item.currency || 'SAR',
      },
    };
  };

  const filterCatalogLocally = (params) => {
    return HOTEL_OFFERS_CATALOG.filter((hotel) => {
      if (params.city) {
        const q = params.city.trim().toLowerCase();
        const matchesCity =
          hotel.city.toLowerCase().includes(q) ||
          hotel.cityAr.includes(q) ||
          hotel.country.toLowerCase().includes(q) ||
          hotel.name.toLowerCase().includes(q);
        if (!matchesCity) return false;
      }
      if (params.propertyType && params.propertyType !== 'all') {
        if (hotel.propertyType !== params.propertyType) return false;
      }
      if (params.minRating && hotel.rating < params.minRating) {
        return false;
      }
      if (params.freeCancellationOnly && !hotel.freeCancellation) {
        return false;
      }
      if (params.breakfastIncluded && !hotel.breakfastIncluded) {
        return false;
      }
      return true;
    });
  };

  const handleSearch = useCallback(async (params) => {
    setSearchParams(params);
    setIsSearching(true);
    setHasSearched(true);

    try {
      const response = await hotelService.searchHotels({
        city: params.city,
        checkIn: params.checkIn,
        checkOut: params.checkOut,
        roomsCount: params.roomsCount,
        guestsCount: params.guestsCount,
        freeCancellationOnly: params.freeCancellationOnly,
        minRating: params.minRating,
      });

      const rawItems = response?.hotels || response?.data?.data || response?.data;
      if (Array.isArray(rawItems) && rawItems.length > 0) {
        setSearchResults(rawItems.map((item) => normalizeBackendHotel(item, params)));
      } else {
        setSearchResults(filterCatalogLocally(params));
      }
    } catch {
      // Backend not connected yet — use ERD-aligned local catalog filtering
      setSearchResults(filterCatalogLocally(params));
    } finally {
      setIsSearching(false);
      setTimeout(() => {
        const el = document.getElementById('hotel-search-results');
        if (el) el.scrollIntoView({ behavior: 'smooth', block: 'start' });
      }, 60);
    }
  }, []);

  useEffect(() => {
    if (location.state && location.state.city) {
      handleSearch({
        ...searchParams,
        ...location.state,
      });
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [location.state]);

  const handleQuickCitySelect = (cityName) => {
    handleSearch({
      ...searchParams,
      city: cityName,
      propertyType: 'all',
      breakfastIncluded: false,
    });
  };

  const handleClearSearch = () => {
    setHasSearched(false);
    setSearchResults([]);
  };

  return (
    <div className="min-h-screen bg-surface text-on-surface flex flex-col">
      <Header />
      <main className="flex-1 w-full">
        <HotelsHeroSearch
          searchParams={searchParams}
          onSearch={handleSearch}
          isSearching={isSearching}
        />
        <HotelSearchResults
          results={searchResults}
          searchParams={searchParams}
          hasSearched={hasSearched}
          onSelectHotel={setSelectedHotel}
          onClearSearch={handleClearSearch}
        />
        <PopularDestinations onSelectCity={handleQuickCitySelect} />
        <ExclusiveDeals onSelectCity={handleQuickCitySelect} />
        <HandpickedHotels onSelectHotel={setSelectedHotel} />
        <InternationalAndGccStays onSelectCity={handleQuickCitySelect} />
        <HotelsWhyAndEditorial onSelectCity={handleQuickCitySelect} />
      </main>
      <Footer />
      <HotelOfferModal
        hotel={selectedHotel}
        searchParams={searchParams}
        onClose={() => setSelectedHotel(null)}
      />
    </div>
  );
}
