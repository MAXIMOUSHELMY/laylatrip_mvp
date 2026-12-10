/** GCC country dialing codes used across auth forms */
export const GCC_CODES = [
  { flag: "🇸🇦", code: "+966", country: "SA" },
  { flag: "🇦🇪", code: "+971", country: "AE" },
  { flag: "🇶🇦", code: "+974", country: "QA" },
  { flag: "🇰🇼", code: "+965", country: "KW" },
  { flag: "🇴🇲", code: "+968", country: "OM" },
  { flag: "🇧🇭", code: "+973", country: "BH" },
];

/** Currency options for selectors (Middle East, India & Global) */
export const CURRENCIES = [
  // Middle East & North Africa
  { code: 'SAR', flag: '🇸🇦', label: 'Saudi Riyal' },
  { code: 'AED', flag: '🇦🇪', label: 'UAE Dirham' },
  { code: 'QAR', flag: '🇶🇦', label: 'Qatari Riyal' },
  { code: 'KWD', flag: '🇰🇼', label: 'Kuwaiti Dinar' },
  { code: 'BHD', flag: '🇧🇭', label: 'Bahraini Dinar' },
  { code: 'OMR', flag: '🇴🇲', label: 'Omani Rial' },
  { code: 'EGP', flag: '🇪🇬', label: 'Egyptian Pound' },
  { code: 'JOD', flag: '🇯🇴', label: 'Jordanian Dinar' },
  { code: 'TRY', flag: '🇹🇷', label: 'Turkish Lira' },
  { code: 'MAD', flag: '🇲🇦', label: 'Moroccan Dirham' },
  { code: 'TND', flag: '🇹🇳', label: 'Tunisian Dinar' },
  { code: 'IQD', flag: '🇮🇶', label: 'Iraqi Dinar' },
  { code: 'LBP', flag: '🇱🇧', label: 'Lebanese Pound' },
  // India
  { code: 'INR', flag: '🇮🇳', label: 'Indian Rupee' },
  // Global
  { code: 'USD', flag: '🇺🇸', label: 'US Dollar' },
  { code: 'EUR', flag: '🇪🇺', label: 'Euro' },
  { code: 'GBP', flag: '🇬🇧', label: 'British Pound' },
  { code: 'CHF', flag: '🇨🇭', label: 'Swiss Franc' },
  { code: 'CAD', flag: '🇨🇦', label: 'Canadian Dollar' },
  { code: 'AUD', flag: '🇦🇺', label: 'Australian Dollar' },
  { code: 'JPY', flag: '🇯🇵', label: 'Japanese Yen' },
  { code: 'CNY', flag: '🇨🇳', label: 'Chinese Yuan' },
  { code: 'SGD', flag: '🇸🇬', label: 'Singapore Dollar' },
  { code: 'MYR', flag: '🇲🇾', label: 'Malaysian Ringgit' },
  { code: 'IDR', flag: '🇮🇩', label: 'Indonesian Rupiah' },
  { code: 'THB', flag: '🇹🇭', label: 'Thai Baht' },
  { code: 'KRW', flag: '🇰🇷', label: 'South Korean Won' },
  { code: 'PKR', flag: '🇵🇰', label: 'Pakistani Rupee' },
  { code: 'BRL', flag: '🇧🇷', label: 'Brazilian Real' },
  { code: 'ZAR', flag: '🇿🇦', label: 'South African Rand' },
];

/** Navigation links for the main header */
export const NAV_LINKS = [
  { key: 'flights', label: 'Flights', href: '/flights', active: true },
  { key: 'hotels', label: 'Hotels', href: '/hotels' },
  { key: 'transfers', label: 'Transfers', href: '/transfers' },
  { key: 'activities', label: 'Activities', href: '/activities' },
  { key: 'cruises', label: 'Cruises', href: '/cruises' },
];

/** Footer link columns */
export const FOOTER_COLUMNS = [
  {
    key: 'colLaylaTrip',
    title: 'LaylaTrip',
    links: [
      { key: 'registerAccount', label: 'Register / Create Account', href: '/register' },
      { key: 'memberSignIn', label: 'Member Sign In', href: '/signin' },
      { key: 'careers', label: 'Careers', href: '/careers' },
      { key: 'press', label: 'Press & Media', href: '/press' },
      { key: 'investors', label: 'Investor Relations', href: '/investors' },
      { key: 'corporate', label: 'Corporate Bookings', href: '/corporate' },
    ],
  },
  {
    key: 'colServices',
    title: 'Travel Services',
    links: [
      { key: 'packages', label: 'Travel Packages', href: '/packages' },
      { key: 'transfers', label: 'Airport Transfers', href: '/transfers' },
      { key: 'cruises', label: 'Yacht & Cruises', href: '/cruises' },
    ],
  },
  {
    key: 'colSupport',
    title: 'Support & Help',
    links: [
      { key: 'contact', label: 'Contact Us', href: '/contact' },
      { key: 'manageBooking', label: 'Manage My Booking', href: '/manage-booking' },
      { key: 'faq', label: 'FAQ', href: '/faq' },
      { key: 'baggage', label: 'Baggage Guide', href: '/baggage' },
    ],
  },
  {
    key: 'colLegal',
    title: 'Legal & Trust',
    links: [
      { key: 'termsOfService', label: 'Terms of Service', href: '/terms' },
      { key: 'privacyPolicy', label: 'Privacy Policy', href: '/privacy' },
      { key: 'cookieSettings', label: 'Cookie Settings', href: '/cookies' },
      { key: 'consumerProtection', label: 'Consumer Protection', href: '/consumer-protection' },
    ],
  },
];

/** Social media links */
export const SOCIAL_LINKS = [
  { icon: '𝕏', label: 'Twitter/X', href: '#' },
  { icon: 'f', label: 'Facebook', href: '#' },
  { icon: 'in', label: 'LinkedIn', href: '#' },
  { icon: '▶', label: 'YouTube', href: '#' },
  { icon: '📷', label: 'Instagram', href: '#' },
  { icon: '🎵', label: 'TikTok', href: '#' },
];

/** Payment methods shown in footer */
export const PAYMENT_METHODS = ['Visa', 'Mastercard', 'Mada', 'Apple Pay', 'Tamara', 'Tabby'];

/** Regional country flags for footer flybar */
export const REGIONS = [
  { flag: '🇸🇦', name: 'Saudi Arabia', code: 'SA' },
  { flag: '🇦🇪', name: 'UAE', code: 'AE' },
  { flag: '🇶🇦', name: 'Qatar', code: 'QA' },
  { flag: '🇰🇼', name: 'Kuwait', code: 'KW' },
  { flag: '🇧🇭', name: 'Bahrain', code: 'BH' },
  { flag: '🇴🇲', name: 'Oman', code: 'OM' },
  { flag: '🇪🇬', name: 'Egypt', code: 'EG' },
];

/** Booking engine tabs */
export const BOOKING_TABS = [
  { id: 'flights', label: 'Flights', icon: 'flight' },
  { id: 'hotels', label: 'Hotels', icon: 'hotel' },
  { id: 'transfers', label: 'Transfers', icon: 'directions_car' },
];

/** Trip type options */
export const TRIP_TYPES = [
  { id: 'round', label: 'Round Trip' },
  { id: 'oneway', label: 'One Way' },
  { id: 'multi', label: 'Multi-City' },
];

/** Cabin classes */
export const CABIN_CLASSES = ['Economy', 'Premium Economy', 'Business', 'First Class'];

/** Service pillar stats */
export const SERVICE_PILLARS = [
  { icon: 'airlines', value: '450+', label: 'Partner Airlines' },
  { icon: 'domain', value: '1M+', label: 'Verified Hotels' },
  { icon: 'verified_user', value: '✓', label: 'Best Rate Guarantee' },
  { icon: 'support_agent', value: '24/7', label: 'Dedicated Support' },
];

/** Deal filter options */
export const DEAL_FILTERS = [
  { id: 'all', label: 'All Offers', labelAr: 'جميع العروض', labelHi: 'सभी ऑफ़र' },
  { id: 'flights', label: 'Flight Deals', labelAr: 'عروض الطيران', labelHi: 'फ़्लाइट डील्स' },
  { id: 'hotels', label: 'Hotel Stays', labelAr: 'إقامات الفنادق', labelHi: 'होटल स्टे' },
  { id: 'packages', label: 'Holiday Packages', labelAr: 'باقات العطلات', labelHi: 'हॉलिडे पैकेज' },
  { id: 'gcc', label: 'GCC & Regional', labelAr: 'الخليج والمنطقة', labelHi: 'जीसीसी और क्षेत्रीय' },
];

/** Route filter tabs */
export const ROUTE_FILTERS = [
  { id: 'domestic', label: 'Gulf Domestic' },
  { id: 'international', label: 'International' },
  { id: 'business', label: 'Business Class' },
];

/** Platform features */
export const PLATFORM_FEATURES = [
  { icon: 'bolt', title: 'Instant Booking Engine', description: 'Search and book flights, hotels, and transfers in under 60 seconds.' },
  { icon: 'workspace_premium', title: 'Best Price Promise', description: "Found a lower price? We'll match it and give you an extra 5% off." },
  { icon: 'account_balance', title: 'Local GCC Payments', description: 'Pay with Mada, Apple Pay, Tamara, Tabby, and all major local methods.' },
  { icon: 'headset_mic', title: '24/7 Human Concierge', description: 'Real humans available around the clock in Arabic and English.' },
];

/** Password strength metadata */
export const PASSWORD_STRENGTH_META = [
  { label: "", color: "" },
  { label: "Weak", color: "bg-red-500" },
  { label: "Fair", color: "bg-amber-500" },
  { label: "Good", color: "bg-[#005ab6]" },
  { label: "Strong", color: "bg-emerald-500" },
];

export * from './mockData';
