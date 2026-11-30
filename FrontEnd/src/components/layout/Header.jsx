import React, { useState, useEffect, useRef } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { CURRENCIES, NAV_LINKS } from '../../constants';
import { changeAppLanguage } from '../../i18n/i18n';
import { authService } from '../../services/authService';
import laylaTripLogo from '../../assets/images/laylatrip-nav.png';

/**
 * Header — Fixed top navigation bar for LaylaTrip with full bilingual support.
 * Features logo, nav links with promo badges, language/currency selectors,
 * wishlist icon, and sign-in button. Responsive with hamburger menu on mobile.
 */
const Header = () => {
  const { t, i18n } = useTranslation();
  const location = useLocation();
  const navigate = useNavigate();
  const isAr = (i18n.language || 'en').startsWith('ar');
  const isHi = (i18n.language || 'en').startsWith('hi');
  const currentLangCode = (i18n.language || 'en').split('-')[0].toUpperCase();
  const [scrolled, setScrolled] = useState(false);
  const [isAuthenticated, setIsAuthenticated] = useState(() => Boolean(authService.getToken()));
  const userEmail = localStorage.getItem('userEmail') || '';

  useEffect(() => {
    setIsAuthenticated(Boolean(authService.getToken()));
  }, [location.pathname]);

  const handleLogout = () => {
    authService.logout();
    localStorage.removeItem('userEmail');
    setIsAuthenticated(false);
    setMobileMenuOpen(false);
    navigate('/');
  };

  const isLinkActive = (href) => {
    if (href === '/flights') {
      return location.pathname === '/' || location.pathname === '/flights';
    }
    return location.pathname === href;
  };
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false);
  const [langDropdownOpen, setLangDropdownOpen] = useState(false);
  const [currencyDropdownOpen, setCurrencyDropdownOpen] = useState(false);
  const [selectedCurrency, setSelectedCurrency] = useState(CURRENCIES[0]);

  const langRef = useRef(null);
  const currencyRef = useRef(null);

  const handleLanguageChange = (lang) => {
    changeAppLanguage(lang.toLowerCase());
    setLangDropdownOpen(false);
  };

  // Shadow on scroll
  useEffect(() => {
    const handleScroll = () => setScrolled(window.scrollY > 10);
    window.addEventListener('scroll', handleScroll, { passive: true });
    return () => window.removeEventListener('scroll', handleScroll);
  }, []);

  // Close dropdowns on outside click
  useEffect(() => {
    const handleClick = (e) => {
      if (langRef.current && !langRef.current.contains(e.target)) setLangDropdownOpen(false);
      if (currencyRef.current && !currencyRef.current.contains(e.target)) setCurrencyDropdownOpen(false);
    };
    document.addEventListener('mousedown', handleClick);
    return () => document.removeEventListener('mousedown', handleClick);
  }, []);

  return (
    <header
      className={`fixed top-0 left-0 right-0 z-50 bg-white/95 backdrop-blur-md transition-shadow duration-300 ${
        scrolled ? 'shadow-lg shadow-black/5' : ''
      }`}
    >
      <div className="w-full max-w-screen-2xl mx-auto px-4 sm:px-6 xl:px-10">
        <div className="flex items-center justify-between gap-4 h-[68px] lg:h-[76px]">
          {/* Logo */}
          <Link to="/" className="flex items-center justify-start shrink-0" title={t('common.brandName')}>
            <img
              src={laylaTripLogo}
              alt={t('common.brandName')}
              className="h-14 sm:h-[60px] lg:h-[68px] w-auto object-contain mix-blend-multiply"
            />
          </Link>

          {/* Desktop Navigation */}
          <nav className="hidden lg:flex flex-1 items-center justify-center gap-1 xl:gap-2">
            {NAV_LINKS.map((link) => {
              const active = isLinkActive(link.href);
              return (
                <Link
                  key={link.label}
                  to={link.href}
                  className={`relative px-3 xl:px-4 py-2.5 text-sm font-semibold whitespace-nowrap rounded-xl transition-colors ${
                    active
                      ? 'text-primary bg-primary/5'
                      : 'text-on-surface hover:text-primary hover:bg-primary/5'
                  }`}
                >
                  {t(`header.${link.key || link.label.toLowerCase()}`, link.label)}
                  {link.badge && (
                    <span className="absolute -top-1 ltr:-right-1 rtl:-left-1 bg-red-500 text-white text-[10px] font-bold px-1.5 py-0.5 rounded-full leading-none">
                      {link.badge}
                    </span>
                  )}
                </Link>
              );
            })}
          </nav>

          {/* Right Actions */}
          <div className="flex items-center justify-end gap-1.5 sm:gap-2 lg:gap-2.5 shrink-0">
            {/* Language Selector */}
            <div className="relative hidden md:block" ref={langRef}>
              <button
                onClick={() => {
                  setLangDropdownOpen(!langDropdownOpen);
                  setCurrencyDropdownOpen(false);
                }}
                className="flex items-center gap-1 px-2 py-2 text-sm font-semibold text-on-surface hover:bg-surface-container rounded-xl transition-colors whitespace-nowrap"
              >
                <span className="material-symbols-outlined text-lg">language</span>
                {currentLangCode}
                <span className="material-symbols-outlined text-base">expand_more</span>
              </button>
              {langDropdownOpen && (
                <div className="absolute ltr:right-0 rtl:left-0 top-full mt-1 bg-white rounded-xl shadow-xl border border-outline-variant py-1 min-w-[130px] z-50">
                  <button
                    onClick={() => handleLanguageChange('EN')}
                    className={`w-full text-start px-4 py-2 text-sm hover:bg-surface-container flex items-center gap-2 transition-colors ${
                      currentLangCode === 'EN' ? 'text-primary font-semibold' : 'text-on-surface'
                    }`}
                  >
                    <span>🇬🇧</span>
                    <span>English</span>
                  </button>
                  <button
                    onClick={() => handleLanguageChange('AR')}
                    className={`w-full text-start px-4 py-2 text-sm hover:bg-surface-container flex items-center gap-2 transition-colors ${
                      currentLangCode === 'AR' ? 'text-primary font-semibold' : 'text-on-surface'
                    }`}
                  >
                    <span>🇸🇦</span>
                    <span>العربية</span>
                  </button>
                  <button
                    onClick={() => handleLanguageChange('HI')}
                    className={`w-full text-start px-4 py-2 text-sm hover:bg-surface-container flex items-center gap-2 transition-colors ${
                      currentLangCode === 'HI' ? 'text-primary font-semibold' : 'text-on-surface'
                    }`}
                  >
                    <span>🇮🇳</span>
                    <span>हिन्दी</span>
                  </button>
                </div>
              )}
            </div>

            {/* Currency Selector */}
            <div className="relative hidden md:block" ref={currencyRef}>
              <button
                onClick={() => {
                  setCurrencyDropdownOpen(!currencyDropdownOpen);
                  setLangDropdownOpen(false);
                }}
                className="flex items-center gap-1 px-2 py-2 text-sm font-semibold text-on-surface hover:bg-surface-container rounded-xl transition-colors whitespace-nowrap"
              >
                <span>{selectedCurrency.flag}</span>
                {selectedCurrency.code}
                <span className="material-symbols-outlined text-base">expand_more</span>
              </button>
              {currencyDropdownOpen && (
                <div className="absolute ltr:right-0 rtl:left-0 top-full mt-1 bg-white rounded-xl shadow-xl border border-outline-variant py-1 min-w-[240px] max-h-80 overflow-y-auto z-50">
                  {CURRENCIES.map((curr) => (
                    <button
                      key={curr.code}
                      onClick={() => {
                        setSelectedCurrency(curr);
                        setCurrencyDropdownOpen(false);
                      }}
                      className={`w-full text-start px-4 py-2.5 text-sm hover:bg-surface-container flex items-center gap-2 transition-colors ${
                        selectedCurrency.code === curr.code ? 'text-primary font-semibold bg-primary/5' : 'text-on-surface'
                      }`}
                    >
                      <span>{curr.flag}</span>
                      <span className="font-semibold">{curr.code}</span>
                      <span className="text-on-surface-variant text-xs ltr:ml-auto rtl:mr-auto truncate">{curr.label}</span>
                    </button>
                  ))}
                </div>
              )}
            </div>

            {/* Sign In & Register Buttons / Account */}
            {isAuthenticated ? (
              <div className="hidden sm:flex items-center gap-2">
                <Link
                  to="/manage-booking"
                  className="inline-flex items-center gap-1.5 text-xs font-semibold text-primary bg-primary/10 px-3 py-2 rounded-xl whitespace-nowrap"
                >
                  <span className="material-symbols-outlined text-base">account_circle</span>
                  <span className="max-w-[140px] truncate">{userEmail || (isHi ? 'मेरा खाता' : isAr ? 'حسابي' : 'My Account')}</span>
                </Link>
                <button
                  type="button"
                  onClick={handleLogout}
                  className="inline-flex items-center gap-1 border border-outline-variant text-on-surface hover:bg-surface-container px-3 py-2 rounded-xl text-xs font-semibold transition-colors whitespace-nowrap"
                >
                  <span className="material-symbols-outlined text-base">logout</span>
                  {isHi ? 'साइन आउट' : isAr ? 'خروج' : 'Sign Out'}
                </button>
              </div>
            ) : (
              <>
                <Link
                  to="/signin"
                  className="hidden sm:inline-flex items-center text-sm font-semibold text-on-surface hover:text-primary px-3 py-2.5 rounded-xl transition-colors whitespace-nowrap"
                >
                  {t('header.signIn')}
                </Link>
                <Link
                  to="/register"
                  className="hidden sm:inline-flex items-center gap-1.5 bg-primary hover:bg-primary-container text-white px-4 sm:px-5 py-2.5 rounded-xl text-sm font-semibold transition-colors shadow-sm whitespace-nowrap"
                >
                  <span className="material-symbols-outlined text-lg">person_add</span>
                  {t('header.register')}
                </Link>
              </>
            )}

            {/* Mobile Hamburger */}
            <button
              className="lg:hidden p-2 text-on-surface hover:bg-surface-container rounded-lg transition-colors"
              onClick={() => setMobileMenuOpen(!mobileMenuOpen)}
              aria-label="Toggle menu"
            >
              <span className="material-symbols-outlined text-2xl">
                {mobileMenuOpen ? 'close' : 'menu'}
              </span>
            </button>
          </div>
        </div>
      </div>

      {/* Mobile Menu */}
      {mobileMenuOpen && (
        <div className="lg:hidden bg-white border-t border-outline-variant shadow-lg">
          <div className="max-w-7xl mx-auto px-4 py-4 space-y-1">
            {NAV_LINKS.map((link) => {
              const active = isLinkActive(link.href);
              return (
                <Link
                  key={link.label}
                  to={link.href}
                  onClick={() => setMobileMenuOpen(false)}
                  className={`flex items-center justify-between px-4 py-3 rounded-xl text-sm font-medium transition-colors ${
                    active
                      ? 'text-primary bg-primary/5'
                      : 'text-on-surface hover:bg-surface-container'
                  }`}
                >
                  {t(`header.${link.key || link.label.toLowerCase()}`, link.label)}
                  {link.badge && (
                    <span className="bg-red-500 text-white text-[10px] font-bold px-2 py-0.5 rounded-full">
                      {link.badge}
                    </span>
                  )}
                </Link>
              );
            })}

            <hr className="my-3 border-outline-variant" />

            {/* Mobile Lang & Currency */}
            <div className="flex items-center justify-between gap-3 px-4 py-2">
              <div className="flex flex-wrap items-center gap-2">
                <button
                  onClick={() => handleLanguageChange('EN')}
                  className={`px-3 py-1.5 rounded-lg text-sm font-semibold transition-colors ${
                    currentLangCode === 'EN' ? 'bg-primary text-white' : 'bg-surface-container text-on-surface'
                  }`}
                >
                  🇬🇧 English
                </button>
                <button
                  onClick={() => handleLanguageChange('AR')}
                  className={`px-3 py-1.5 rounded-lg text-sm font-semibold transition-colors ${
                    currentLangCode === 'AR' ? 'bg-primary text-white' : 'bg-surface-container text-on-surface'
                  }`}
                >
                  🇸🇦 العربية
                </button>
                <button
                  onClick={() => handleLanguageChange('HI')}
                  className={`px-3 py-1.5 rounded-lg text-sm font-semibold transition-colors ${
                    currentLangCode === 'HI' ? 'bg-primary text-white' : 'bg-surface-container text-on-surface'
                  }`}
                >
                  🇮🇳 हिन्दी
                </button>
              </div>
              <span className="text-sm font-medium text-on-surface">
                {selectedCurrency.flag} {selectedCurrency.code}
              </span>
            </div>

            {/* Mobile Auth Actions */}
            <div className="pt-2 space-y-2">
              {isAuthenticated ? (
                <>
                  <Link
                    to="/manage-booking"
                    onClick={() => setMobileMenuOpen(false)}
                    className="w-full flex items-center justify-center gap-2 bg-primary/10 text-primary px-4 py-2.5 rounded-xl text-sm font-semibold"
                  >
                    <span className="material-symbols-outlined text-lg">account_circle</span>
                    {userEmail || (isHi ? 'मेरा खाता' : isAr ? 'حسابي' : 'My Account')}
                  </Link>
                  <button
                    type="button"
                    onClick={handleLogout}
                    className="w-full flex items-center justify-center gap-2 border border-outline-variant text-on-surface hover:bg-surface-container px-4 py-2 rounded-xl text-sm font-medium transition-colors"
                  >
                    <span className="material-symbols-outlined text-lg">logout</span>
                    {isHi ? 'साइन आउट' : isAr ? 'تسجيل الخروج' : 'Sign Out'}
                  </button>
                </>
              ) : (
                <>
                  <Link
                    to="/register"
                    onClick={() => setMobileMenuOpen(false)}
                    className="w-full flex items-center justify-center gap-2 bg-primary hover:bg-primary-container text-white px-4 py-2.5 rounded-xl text-sm font-semibold transition-colors shadow-sm"
                  >
                    <span className="material-symbols-outlined text-lg">person_add</span>
                    {t('header.registerAccount')}
                  </Link>
                  <Link
                    to="/signin"
                    onClick={() => setMobileMenuOpen(false)}
                    className="w-full flex items-center justify-center gap-2 border border-outline-variant text-on-surface hover:bg-surface-container px-4 py-2 rounded-xl text-sm font-medium transition-colors"
                  >
                    <span className="material-symbols-outlined text-lg">login</span>
                    {t('header.signIn')}
                  </Link>
                </>
              )}
            </div>
          </div>
        </div>
      )}
    </header>
  );
};

export default Header;
