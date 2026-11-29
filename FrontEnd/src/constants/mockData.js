/**
 * Mock data for LaylaTrip travel platform.
 * Mirrors API responses for deals, destinations, trending routes, and travel stories.
 */

export const DEALS = [
  {
    id: 1,
    image: 'https://picsum.photos/400/300?random=10',
    badge: 'Hot Deal',
    save: '-30%',
    city: 'Dubai',
    title: 'Dubai Luxury Weekender',
    description: '3 nights at a 5-star resort with spa access and city tour included.',
    price: 2899,
    currency: 'SAR',
    promoCode: 'LAYLA20',
    category: 'luxury',
  },
  {
    id: 2,
    image: 'https://picsum.photos/400/300?random=11',
    badge: 'Flash Sale',
    save: '-30%',
    city: 'London',
    title: 'Riyadh to London',
    description: 'Direct flights with premium economy upgrades available.',
    price: 1840,
    currency: 'SAR',
    promoCode: 'LAYLA20',
    category: 'flights',
  },
  {
    id: 3,
    image: 'https://picsum.photos/400/300?random=12',
    badge: 'Limited',
    save: '-25%',
    city: 'Salalah',
    title: 'Salalah Escape',
    description: 'Escape to the lush greenery and waterfalls of Dhofar region.',
    price: 2780,
    currency: 'SAR',
    promoCode: 'LAYLA20',
    category: 'gcc',
  },
  {
    id: 4,
    image: 'https://picsum.photos/400/300?random=13',
    badge: 'Value Pick',
    save: '-20%',
    city: 'Cairo',
    title: 'Cairo Stay',
    description: 'Explore the Pyramids with a boutique hotel stay near the Nile.',
    price: 1498,
    currency: 'SAR',
    promoCode: 'LAYLA20',
    category: 'luxury',
  },
];

export const DESTINATIONS = [
  { id: 1, name: 'Dubai', country: 'UAE', price: 1299, image: 'https://picsum.photos/400/500?random=20' },
  { id: 2, name: 'Riyadh', country: 'Saudi Arabia', price: 899, image: 'https://picsum.photos/400/500?random=21' },
  { id: 3, name: 'Jeddah', country: 'Saudi Arabia', price: 799, image: 'https://picsum.photos/400/500?random=22' },
  { id: 4, name: 'Makkah', country: 'Saudi Arabia', price: 950, image: 'https://picsum.photos/400/500?random=23' },
  { id: 5, name: 'Doha', country: 'Qatar', price: 1450, image: 'https://picsum.photos/400/500?random=24' },
  { id: 6, name: 'Cairo', country: 'Egypt', price: 1100, image: 'https://picsum.photos/400/500?random=25' },
  { id: 7, name: 'Istanbul', country: 'Turkey', price: 1680, image: 'https://picsum.photos/400/500?random=26' },
  { id: 8, name: 'Manama', country: 'Bahrain', price: 1050, image: 'https://picsum.photos/400/500?random=27' },
];

export const TRENDING_ROUTES = [
  { id: 1, from: 'RUH', to: 'DXB', fromCity: 'Riyadh', toCity: 'Dubai', airline: 'Saudia', flightPrice: 680, hotelPrice: 450, totalPrice: 1130 },
  { id: 2, from: 'JED', to: 'CAI', fromCity: 'Jeddah', toCity: 'Cairo', airline: 'flynas', flightPrice: 520, hotelPrice: 320, totalPrice: 840 },
  { id: 3, from: 'RUH', to: 'LHR', fromCity: 'Riyadh', toCity: 'London', airline: 'Saudia', flightPrice: 1840, hotelPrice: 980, totalPrice: 2820 },
  { id: 4, from: 'RUH', to: 'IST', fromCity: 'Riyadh', toCity: 'Istanbul', airline: 'Turkish', flightPrice: 1200, hotelPrice: 550, totalPrice: 1750 },
  { id: 5, from: 'JED', to: 'DOH', fromCity: 'Jeddah', toCity: 'Doha', airline: 'Qatar Airways', flightPrice: 750, hotelPrice: 620, totalPrice: 1370 },
  { id: 6, from: 'RUH', to: 'BAH', fromCity: 'Riyadh', toCity: 'Manama', airline: 'Gulf Air', flightPrice: 420, hotelPrice: 380, totalPrice: 800 },
  { id: 7, from: 'DMM', to: 'KWI', fromCity: 'Dammam', toCity: 'Kuwait', airline: 'Kuwait Airways', flightPrice: 580, hotelPrice: 450, totalPrice: 1030 },
  { id: 8, from: 'RUH', to: 'MCT', fromCity: 'Riyadh', toCity: 'Muscat', airline: 'Oman Air', flightPrice: 640, hotelPrice: 420, totalPrice: 1060 },
];

export const TRAVEL_STORIES = [
  { id: 1, title: 'The Hidden Gems of AlUla: A Journey Through Time', image: 'https://picsum.photos/400/250?random=30', category: 'Discover' },
  { id: 2, title: 'Top 10 Luxury Resorts in the Maldives for 2026', image: 'https://picsum.photos/400/250?random=31', category: 'Luxury' },
  { id: 3, title: 'A Weekend Guide to Old Dubai: Heritage & Culture', image: 'https://picsum.photos/400/250?random=32', category: 'City Guide' },
  { id: 4, title: 'Ramadan Travel: Best Destinations for Spiritual Journeys', image: 'https://picsum.photos/400/250?random=33', category: 'Inspiration' },
];
