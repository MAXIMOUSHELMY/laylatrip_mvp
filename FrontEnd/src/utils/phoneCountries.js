import { getCountries, getCountryCallingCode } from 'libphonenumber-js';
import enLabels from 'react-phone-number-input/locale/en.json';
import arLabels from 'react-phone-number-input/locale/ar.json';

/**
 * Prioritized countries per requirements:
 * 1. Egypt, Saudi Arabia, UAE, Kuwait, Qatar, Bahrain, Oman, Morocco, Algeria, Tunisia, Libya, Jordan
 * 2. All other Arab and North African countries
 */
export const PRIORITY_COUNTRY_CODES = [
  'EG', // Egypt
  'SA', // Saudi Arabia
  'AE', // UAE
  'KW', // Kuwait
  'QA', // Qatar
  'BH', // Bahrain
  'OM', // Oman
  'MA', // Morocco
  'DZ', // Algeria
  'TN', // Tunisia
  'LY', // Libya
  'JO', // Jordan
  'IQ', // Iraq
  'LB', // Lebanon
  'PS', // Palestine
  'SY', // Syria
  'YE', // Yemen
  'SD', // Sudan
  'MR', // Mauritania
  'SO', // Somalia
  'DJ', // Djibouti
  'KM', // Comoros
];

/**
 * Helper to produce flag emoji as a fallback.
 * @param {string} countryCode
 * @returns {string}
 */
export const getFlagEmoji = (countryCode) => {
  if (!countryCode || countryCode.length !== 2) return '🌐';
  const codePoints = countryCode
    .toUpperCase()
    .split('')
    .map((char) => 127397 + char.charCodeAt(0));
  return String.fromCodePoint(...codePoints);
};

// Build cached list of all supported countries
export const ALL_COUNTRY_CODES = getCountries();

export const ALL_COUNTRIES_METADATA = ALL_COUNTRY_CODES.map((code) => {
  let callingCode = '';
  try {
    callingCode = `+${getCountryCallingCode(code)}`;
  } catch (e) {
    callingCode = '';
  }

  const nameEn = enLabels[code] || code;
  const nameAr = arLabels[code] || nameEn;
  const priorityIndex = PRIORITY_COUNTRY_CODES.indexOf(code);
  const isPriority = priorityIndex !== -1;

  return {
    code,
    callingCode,
    nameEn,
    nameAr,
    isPriority,
    priorityIndex: isPriority ? priorityIndex : 9999,
  };
});

/**
 * Checks if a string is a valid ISO-2 country code supported by libphonenumber-js.
 * @param {string} code
 * @returns {boolean}
 */
export const isSupportedCountry = (code) => {
  return typeof code === 'string' && ALL_COUNTRY_CODES.includes(code.toUpperCase());
};

/**
 * Returns country metadata object for an ISO-2 country code or calling code.
 * ALWAYS returns a valid ISO-2 country code (never a dialing code like "966").
 *
 * @param {string} countryOrCallingCode e.g. "SA", "EG", "+966", "966", "+20"
 * @returns {Object}
 */
export const getCountryMeta = (countryOrCallingCode = 'SA') => {
  if (!countryOrCallingCode) {
    return ALL_COUNTRIES_METADATA.find((c) => c.code === 'SA');
  }

  const clean = String(countryOrCallingCode).trim();
  const upper = clean.toUpperCase();

  // 1. Direct match by 2-letter ISO country code (e.g. 'SA', 'EG', 'AE')
  const matchByIso = ALL_COUNTRIES_METADATA.find((c) => c.code === upper);
  if (matchByIso) return matchByIso;

  // 2. Match by calling code (e.g. '+966', '966', '+20', '20')
  const digitsOnly = clean.replace(/\D/g, '');
  if (digitsOnly) {
    // Prefer priority countries first if multiple countries share the same calling code (e.g. +1 US/CA)
    const matchByCallingPriority = ALL_COUNTRIES_METADATA.find(
      (c) => c.callingCode === `+${digitsOnly}` && c.isPriority
    );
    if (matchByCallingPriority) return matchByCallingPriority;

    const matchByCalling = ALL_COUNTRIES_METADATA.find(
      (c) => c.callingCode === `+${digitsOnly}`
    );
    if (matchByCalling) return matchByCalling;
  }

  // 3. Fallback safely to Saudi Arabia ('SA') - guaranteed valid ISO code
  return ALL_COUNTRIES_METADATA.find((c) => c.code === 'SA');
};

/**
 * Filters and categorizes countries based on a search query and current language.
 * @param {string} query
 * @param {string} currentLang 'ar' | 'en'
 * @returns {{ priorityCountries: Array, otherCountries: Array, searchResults: Array, isSearching: boolean }}
 */
export const getFilteredCountries = (query = '', currentLang = 'en') => {
  const isAr = currentLang === 'ar';
  const trimmed = query.trim().toLowerCase();
  const cleanCallingCodeQuery = trimmed.replace(/^\+/, '');

  if (!trimmed) {
    // Partition priority & other countries
    const priorityCountries = [...ALL_COUNTRIES_METADATA]
      .filter((c) => c.isPriority)
      .sort((a, b) => a.priorityIndex - b.priorityIndex);

    const otherCountries = [...ALL_COUNTRIES_METADATA]
      .filter((c) => !c.isPriority)
      .sort((a, b) => {
        const nameA = isAr ? a.nameAr : a.nameEn;
        const nameB = isAr ? b.nameAr : b.nameEn;
        return nameA.localeCompare(nameB);
      });

    return {
      priorityCountries,
      otherCountries,
      searchResults: [],
      isSearching: false,
    };
  }

  // Search across nameEn, nameAr, callingCode, and ISO code
  const searchResults = ALL_COUNTRIES_METADATA.filter((c) => {
    const matchEn = c.nameEn.toLowerCase().includes(trimmed);
    const matchAr = c.nameAr.toLowerCase().includes(trimmed);
    const matchCode = c.code.toLowerCase().includes(trimmed);
    const matchCalling = c.callingCode.replace('+', '').includes(cleanCallingCodeQuery);
    return matchEn || matchAr || matchCode || matchCalling;
  }).sort((a, b) => {
    if (a.isPriority && !b.isPriority) return -1;
    if (!a.isPriority && b.isPriority) return 1;
    if (a.isPriority && b.isPriority) return a.priorityIndex - b.priorityIndex;
    const nameA = isAr ? a.nameAr : a.nameEn;
    const nameB = isAr ? b.nameAr : b.nameEn;
    return nameA.localeCompare(nameB);
  });

  return {
    priorityCountries: [],
    otherCountries: [],
    searchResults,
    isSearching: true,
  };
};
