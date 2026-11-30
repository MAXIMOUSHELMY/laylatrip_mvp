import i18n from 'i18next';
import { initReactI18next } from 'react-i18next';
import enTranslation from '../locales/en/translation.json';
import arTranslation from '../locales/ar/translation.json';
import hiTranslation from '../locales/hi/translation.json';

const STORAGE_KEY = 'laylatrip_lang';
const SUPPORTED_LANGS = ['en', 'ar', 'hi'];
const rawSaved = (localStorage.getItem(STORAGE_KEY) || 'en').split('-')[0].toLowerCase();
const savedLanguage = SUPPORTED_LANGS.includes(rawSaved) ? rawSaved : 'en';

const resources = {
  en: {
    translation: enTranslation,
  },
  ar: {
    translation: arTranslation,
  },
  hi: {
    translation: hiTranslation,
  },
};

/**
 * Updates DOM document element attributes (lang & dir) for proper LTR/RTL rendering.
 */
export const updateDocumentDirection = (lang) => {
  const dir = lang === 'ar' ? 'rtl' : 'ltr';
  document.documentElement.lang = lang;
  document.documentElement.dir = dir;

  // Toggle RTL CSS class on document body/root if needed by Tailwind
  if (dir === 'rtl') {
    document.documentElement.classList.add('rtl');
    document.documentElement.classList.remove('ltr');
  } else {
    document.documentElement.classList.add('ltr');
    document.documentElement.classList.remove('rtl');
  }
};

/**
 * Helper to change language, update DOM direction, and persist in localStorage.
 */
export const changeAppLanguage = (lang) => {
  const normalized = (lang || 'en').split('-')[0].toLowerCase();
  const targetLang = SUPPORTED_LANGS.includes(normalized) ? normalized : 'en';
  i18n.changeLanguage(targetLang);
  localStorage.setItem(STORAGE_KEY, targetLang);
  updateDocumentDirection(targetLang);
};

i18n
  .use(initReactI18next)
  .init({
    resources,
    lng: savedLanguage,
    fallbackLng: 'en',
    interpolation: {
      escapeValue: false, // React already escapes values
    },
    detection: {
      order: ['localStorage'],
      caches: ['localStorage'],
    },
  });

// Apply initial language and direction
updateDocumentDirection(savedLanguage);

// Keep direction in sync whenever i18n language changes
i18n.on('languageChanged', (lng) => {
  updateDocumentDirection(lng);
});

export default i18n;
