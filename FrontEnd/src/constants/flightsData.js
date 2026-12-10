/**
 * Bilingual Airport & Flight Mock Catalog for LaylaTrip.
 * Ready to be seamlessly replaced/augmented by GET /api/v1/airports and GET /api/v1/flights/search.
 */

export const AIRPORTS_CATALOG = [
  { code: 'RUH', city: 'Riyadh', cityAr: 'الرياض', country: 'Saudi Arabia', countryAr: 'المملكة العربية السعودية', name: 'King Khalid International Airport', nameAr: 'مطار الملك خالد الدولي', imageUrl: 'https://images.unsplash.com/photo-1586724237569-f3d0c1dee8c6?auto=format&fit=crop&w=600&q=80' },
  { code: 'JED', city: 'Jeddah', cityAr: 'جدة', country: 'Saudi Arabia', countryAr: 'المملكة العربية السعودية', name: 'King Abdulaziz International Airport', nameAr: 'مطار الملك عبدالعزيز الدولي', imageUrl: 'https://images.unsplash.com/photo-1578895101408-1a36b834405b?auto=format&fit=crop&w=600&q=80' },
  { code: 'DMM', city: 'Dammam', cityAr: 'الدمام', country: 'Saudi Arabia', countryAr: 'المملكة العربية السعودية', name: 'King Fahd International Airport', nameAr: 'مطار الملك فهد الدولي', imageUrl: 'https://images.unsplash.com/photo-1569154941061-e231b4725ef1?auto=format&fit=crop&w=600&q=80' },
  { code: 'MED', city: 'Madinah', cityAr: 'المدينة المنورة', country: 'Saudi Arabia', countryAr: 'المملكة العربية السعودية', name: 'Prince Mohammad bin Abdulaziz Airport', nameAr: 'مطار الأمير محمد بن عبدالعزيز الدولي', imageUrl: 'https://images.unsplash.com/photo-1591604129939-f1efa4d9f7fa?auto=format&fit=crop&w=600&q=80' },
  { code: 'DXB', city: 'Dubai', cityAr: 'دبي', country: 'United Arab Emirates', countryAr: 'الإمارات العربية المتحدة', name: 'Dubai International Airport', nameAr: 'مطار دبي الدولي', imageUrl: 'https://images.unsplash.com/photo-1512453979798-5ea266f8880c?auto=format&fit=crop&w=600&q=80' },
  { code: 'AUH', city: 'Abu Dhabi', cityAr: 'أبوظبي', country: 'United Arab Emirates', countryAr: 'الإمارات العربية المتحدة', name: 'Zayed International Airport', nameAr: 'مطار زايد الدولي', imageUrl: 'https://images.unsplash.com/photo-1512632578888-169bbbc64f33?auto=format&fit=crop&w=600&q=80' },
  { code: 'DOH', city: 'Doha', cityAr: 'الدوحة', country: 'Qatar', countryAr: 'قطر', name: 'Hamad International Airport', nameAr: 'مطار حمد الدولي', imageUrl: 'https://images.unsplash.com/photo-1559628376-f3fe5f782a2e?auto=format&fit=crop&w=600&q=80' },
  { code: 'KWI', city: 'Kuwait City', cityAr: 'مدينة الكويت', country: 'Kuwait', countryAr: 'الكويت', name: 'Kuwait International Airport', nameAr: 'مطار الكويت الدولي', imageUrl: 'https://images.unsplash.com/photo-1580834341580-8c17a3a630ca?auto=format&fit=crop&w=600&q=80' },
  { code: 'BAH', city: 'Manama', cityAr: 'المنامة', country: 'Bahrain', countryAr: 'البحرين', name: 'Bahrain International Airport', nameAr: 'مطار البحرين الدولي', imageUrl: 'https://images.unsplash.com/photo-1548013146-72479768bada?auto=format&fit=crop&w=600&q=80' },
  { code: 'MCT', city: 'Muscat', cityAr: 'مسقط', country: 'Oman', countryAr: 'عُمان', name: 'Muscat International Airport', nameAr: 'مطار مسقط الدولي', imageUrl: 'https://images.unsplash.com/photo-1597212618440-806262de4f6b?auto=format&fit=crop&w=600&q=80' },
  { code: 'CAI', city: 'Cairo', cityAr: 'القاهرة', country: 'Egypt', countryAr: 'مصر', name: 'Cairo International Airport', nameAr: 'مطار القاهرة الدولي', imageUrl: 'https://images.unsplash.com/photo-1572252009286-268acec5ca0a?auto=format&fit=crop&w=600&q=80' },
  { code: 'HRG', city: 'Hurghada', cityAr: 'الغردقة', country: 'Egypt', countryAr: 'مصر', name: 'Hurghada International Airport', nameAr: 'مطار الغردقة الدولي', imageUrl: 'https://images.unsplash.com/photo-1539768942893-daf53e448371?auto=format&fit=crop&w=600&q=80' },
  { code: 'SSH', city: 'Sharm El Sheikh', cityAr: 'شرم الشيخ', country: 'Egypt', countryAr: 'مصر', name: 'Sharm El Sheikh International Airport', nameAr: 'مطار شرم الشيخ الدولي', imageUrl: 'https://images.unsplash.com/photo-1544551763-46a013bb70d5?auto=format&fit=crop&w=600&q=80' },
  { code: 'AMM', city: 'Amman', cityAr: 'عمّان', country: 'Jordan', countryAr: 'الأردن', name: 'Queen Alia International Airport', nameAr: 'مطار الملكة علياء الدولي', imageUrl: 'https://images.unsplash.com/photo-1547234935-80c7145ec969?auto=format&fit=crop&w=600&q=80' },
  { code: 'IST', city: 'Istanbul', cityAr: 'إسطنبول', country: 'Turkey', countryAr: 'تركيا', name: 'Istanbul Airport', nameAr: 'مطار إسطنبول الدولي', imageUrl: 'https://images.unsplash.com/photo-1524231757912-21f4fe3a7200?auto=format&fit=crop&w=600&q=80' },
  { code: 'LHR', city: 'London', cityAr: 'لندن', country: 'United Kingdom', countryAr: 'المملكة المتحدة', name: 'London Heathrow Airport', nameAr: 'مطار هيثرو لندن', imageUrl: 'https://images.unsplash.com/photo-1513635269975-59663e0ac1ad?auto=format&fit=crop&w=600&q=80' },
  { code: 'CDG', city: 'Paris', cityAr: 'باريس', country: 'France', countryAr: 'فرنسا', name: 'Charles de Gaulle Airport', nameAr: 'مطار شارل ديغول', imageUrl: 'https://images.unsplash.com/photo-1502602898657-3e91760cbb34?auto=format&fit=crop&w=600&q=80' },
  { code: 'ORY', city: 'Paris', cityAr: 'باريس', country: 'France', countryAr: 'فرنسا', name: 'Paris Orly Airport', nameAr: 'مطار باريس أورلي', imageUrl: 'https://images.unsplash.com/photo-1499856871958-5b9627545d1a?auto=format&fit=crop&w=600&q=80' },
  { code: 'BCN', city: 'Barcelona', cityAr: 'برشلونة', country: 'Spain', countryAr: 'إسبانيا', name: 'Barcelona-El Prat Airport', nameAr: 'مطار برشلونة الدولي', imageUrl: 'https://images.unsplash.com/photo-1583422409516-2895a77efded?auto=format&fit=crop&w=600&q=80' },
  { code: 'MAD', city: 'Madrid', cityAr: 'مدريد', country: 'Spain', countryAr: 'إسبانيا', name: 'Adolfo Suárez Madrid-Barajas', nameAr: 'مطار مدريد باراخاس', imageUrl: 'https://images.unsplash.com/photo-1539037116277-4db20889f2d4?auto=format&fit=crop&w=600&q=80' },
];

export const DEFAULT_AIRPORT_IMAGE =
  'https://images.unsplash.com/photo-1436491865332-7a61a109cc05?auto=format&fit=crop&w=600&q=80';

/**
 * Returns the backend-provided airport image if present, otherwise looks up
 * the airport in AIRPORTS_CATALOG and falls back to DEFAULT_AIRPORT_IMAGE.
 */
export function getAirportImage(code, apiImageUrl) {
  if (apiImageUrl && typeof apiImageUrl === 'string' && apiImageUrl.trim()) {
    return apiImageUrl;
  }
  const normalized = (code || '').trim().toUpperCase();
  const match = AIRPORTS_CATALOG.find((a) => a.code === normalized);
  return match?.imageUrl || DEFAULT_AIRPORT_IMAGE;
}

export function getAirportInfo(code) {
  const normalized = (code || '').trim().toUpperCase();
  return (
    AIRPORTS_CATALOG.find((a) => a.code === normalized) || {
      code: normalized || '---',
      city: normalized || 'Unknown',
      cityAr: normalized || 'غير معروف',
      country: '',
      countryAr: '',
      name: normalized ? `${normalized} Airport` : 'Airport',
      nameAr: normalized ? `مطار ${normalized}` : 'مطار',
      imageUrl: DEFAULT_AIRPORT_IMAGE,
    }
  );
}

export const AIRLINES_META = [
  { code: 'SV', name: 'Saudia', nameAr: 'الخطوط السعودية', color: '#006b3f' },
  { code: 'XY', name: 'flynas', nameAr: 'طيران ناس', color: '#00a896' },
  { code: 'EK', name: 'Emirates', nameAr: 'طيران الإمارات', color: '#c8102e' },
  { code: 'QR', name: 'Qatar Airways', nameAr: 'الخطوط القطرية', color: '#5c0632' },
  { code: 'EY', name: 'Etihad Airways', nameAr: 'الاتحاد للطيران', color: '#b6862c' },
  { code: 'MS', name: 'EgyptAir', nameAr: 'مصر للطيران', color: '#003876' },
  { code: 'TK', name: 'Turkish Airlines', nameAr: 'الخطوط التركية', color: '#c70a0c' },
  { code: 'BA', name: 'British Airways', nameAr: 'الخطوط البريطانية', color: '#075aaa' },
];

export function generateMockFlights({
  origin = 'RUH',
  destination = 'DXB',
  departureDate = '2026-12-10',
  returnDate = '2026-12-14',
  tripType = 'round',
  adults = 1,
  children = 0,
  cabin = 'Economy',
} = {}) {
  const travelers = Math.max(1, Number(adults) + Number(children));
  const cabinMultiplier =
    cabin === 'First Class' ? 2.8 : cabin === 'Business' ? 1.95 : cabin === 'Premium Economy' ? 1.35 : 1;

  const templates = [
    {
      id: 'flt-sv-101',
      airline: AIRLINES_META[0],
      flightNumber: 'SV 590',
      depHour: 7,
      depMin: 15,
      durationMins: 115,
      stops: 0,
      stopAirport: null,
      checkedBaggage: true,
      cabinKg: 7,
      checkedKg: 23,
      basePrice: 890,
      seatsLeft: 4,
      refundable: false,
      changeable: true,
    },
    {
      id: 'flt-xy-204',
      airline: AIRLINES_META[1],
      flightNumber: 'XY 204',
      depHour: 5,
      depMin: 30,
      durationMins: 120,
      stops: 0,
      stopAirport: null,
      checkedBaggage: false,
      cabinKg: 7,
      checkedKg: 0,
      basePrice: 640,
      seatsLeft: 7,
      refundable: false,
      changeable: true,
    },
    {
      id: 'flt-ek-818',
      airline: AIRLINES_META[2],
      flightNumber: 'EK 818',
      depHour: 13,
      depMin: 40,
      durationMins: 110,
      stops: 0,
      stopAirport: null,
      checkedBaggage: true,
      cabinKg: 7,
      checkedKg: 30,
      basePrice: 1240,
      seatsLeft: 3,
      refundable: true,
      changeable: true,
    },
    {
      id: 'flt-qr-116',
      airline: AIRLINES_META[3],
      flightNumber: 'QR 1165',
      depHour: 16,
      depMin: 20,
      durationMins: 245,
      stops: 1,
      stopAirport: 'DOH',
      checkedBaggage: true,
      cabinKg: 7,
      checkedKg: 25,
      basePrice: 1090,
      seatsLeft: 6,
      refundable: true,
      changeable: true,
    },
    {
      id: 'flt-ey-312',
      airline: AIRLINES_META[4],
      flightNumber: 'EY 312',
      depHour: 19,
      depMin: 50,
      durationMins: 210,
      stops: 1,
      stopAirport: 'AUH',
      checkedBaggage: true,
      cabinKg: 7,
      checkedKg: 23,
      basePrice: 980,
      seatsLeft: 5,
      refundable: false,
      changeable: true,
    },
    {
      id: 'flt-ms-652',
      airline: AIRLINES_META[5],
      flightNumber: 'MS 652',
      depHour: 10,
      depMin: 10,
      durationMins: 320,
      stops: 1,
      stopAirport: 'CAI',
      checkedBaggage: true,
      cabinKg: 8,
      checkedKg: 23,
      basePrice: 1150,
      seatsLeft: 9,
      refundable: true,
      changeable: true,
    },
    {
      id: 'flt-tk-143',
      airline: AIRLINES_META[6],
      flightNumber: 'TK 143',
      depHour: 21,
      depMin: 15,
      durationMins: 460,
      stops: 2,
      stopAirport: 'IST',
      checkedBaggage: true,
      cabinKg: 8,
      checkedKg: 23,
      basePrice: 1390,
      seatsLeft: 2,
      refundable: true,
      changeable: true,
    },
    {
      id: 'flt-sv-309',
      airline: AIRLINES_META[0],
      flightNumber: 'SV 596',
      depHour: 15,
      depMin: 5,
      durationMins: 115,
      stops: 0,
      stopAirport: null,
      checkedBaggage: true,
      cabinKg: 7,
      checkedKg: 23,
      basePrice: 940,
      seatsLeft: 8,
      refundable: true,
      changeable: true,
    },
  ];

  const pad = (n) => String(n).padStart(2, '0');
  const calcArrival = (h, m, mins) => {
    const total = h * 60 + m + mins;
    const dayOffset = Math.floor(total / (24 * 60));
    const rem = total % (24 * 60);
    return { hour: Math.floor(rem / 60), min: rem % 60, dayOffset };
  };

  return templates.map((tpl) => {
    const arr = calcArrival(tpl.depHour, tpl.depMin, tpl.durationMins);
    const roundMultiplier = tripType === 'round' ? 1.75 : 1;
    const totalPrice = Math.round(tpl.basePrice * cabinMultiplier * roundMultiplier * travelers);
    const retDepHour = (tpl.depHour + 4) % 24;
    const retArr = calcArrival(retDepHour, tpl.depMin, tpl.durationMins + 10);

    return {
      id: `${tpl.id}-${origin}-${destination}`,
      airlineCode: tpl.airline.code,
      airlineName: tpl.airline.name,
      airlineNameAr: tpl.airline.nameAr,
      airlineColor: tpl.airline.color,
      flightNumber: tpl.flightNumber,
      origin,
      destination,
      originImageUrl: getAirportImage(origin),
      destinationImageUrl: getAirportImage(destination),
      departureDate,
      returnDate: tripType === 'round' ? returnDate : null,
      tripType,
      cabin,
      depHour: tpl.depHour,
      depTime24: `${pad(tpl.depHour)}:${pad(tpl.depMin)}`,
      arrHour: arr.hour,
      arrTime24: `${pad(arr.hour)}:${pad(arr.min)}`,
      arrDayOffset: arr.dayOffset,
      durationMins: tpl.durationMins,
      stops: tpl.stops,
      stopAirport: tpl.stopAirport,
      checkedBaggage: tpl.checkedBaggage,
      cabinKg: tpl.cabinKg,
      checkedKg: tpl.checkedKg,
      price: totalPrice,
      currency: 'SAR',
      seatsLeft: tpl.seatsLeft,
      refundable: tpl.refundable,
      changeable: tpl.changeable,
      returnLeg:
        tripType === 'round'
          ? {
              origin: destination,
              destination: origin,
              depTime24: `${pad(retDepHour)}:${pad(tpl.depMin)}`,
              arrTime24: `${pad(retArr.hour)}:${pad(retArr.min)}`,
              arrDayOffset: retArr.dayOffset,
              durationMins: tpl.durationMins + 10,
              stops: tpl.stops,
              stopAirport: tpl.stopAirport,
            }
          : null,
      fareOptions: [
        {
          id: 'basic',
          name: 'Basic',
          nameAr: 'الأساسية',
          priceAdd: 0,
          cabinKg: tpl.cabinKg,
          checkedKg: tpl.checkedBaggage ? tpl.checkedKg : 0,
          refundable: false,
          changeable: 'Charges apply',
          changeableAr: 'تطبق رسوم التعديل',
        },
        {
          id: 'flex',
          name: 'Flex Plus',
          nameAr: 'فليكس بلس',
          priceAdd: Math.round(totalPrice * 0.18),
          cabinKg: tpl.cabinKg + 3,
          checkedKg: Math.max(30, tpl.checkedKg),
          refundable: true,
          changeable: 'Free date change',
          changeableAr: 'تعديل مجاني للتاريخ',
        },
      ],
    };
  });
}
