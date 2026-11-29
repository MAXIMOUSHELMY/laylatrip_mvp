import React, { useState, useRef, useEffect, useMemo, useCallback } from 'react';
import { useTranslation } from 'react-i18next';
import PhoneInputInput from 'react-phone-number-input/input';
import flags from 'react-phone-number-input/flags';
import { parsePhoneNumber, getCountryCallingCode } from 'libphonenumber-js';
import {
  getCountryMeta,
  getFilteredCountries,
  getFlagEmoji,
} from '../../utils/phoneCountries';

/**
 * FlagRenderer — Renders high-quality SVG flag or emoji fallback.
 */
const FlagRenderer = ({ countryCode, countryName, className = 'w-5 h-3.5 object-cover rounded-xs shrink-0' }) => {
  const FlagComponent = flags[countryCode];
  if (FlagComponent) {
    return <FlagComponent title={countryName} className={className} />;
  }
  return <span className="text-base leading-none shrink-0">{getFlagEmoji(countryCode)}</span>;
};

/**
 * PhoneInput — Professional International Phone Number Input component.
 *
 * Requirements:
 * 1. Uses react-phone-number-input and libphonenumber-js.
 * 2. Full international country support with instant search.
 * 3. Special priority for Egypt, Saudi Arabia, UAE, Kuwait, Qatar, Bahrain, Oman,
 *    Morocco, Algeria, Tunisia, Libya, Jordan, and all Arab/North African countries.
 * 4. Strictly separates 2-letter ISO country codes ('SA', 'EG') from calling codes ('+966', '+20')
 *    so libphonenumber-js always receives valid ISO country codes.
 * 5. Returns the complete phone number in E.164 format as a String.
 * 6. Preserves the exact Stitch UI design and full LTR/RTL support.
 */
export const PhoneInput = ({
  value,
  onChange,
  defaultCountry = 'SA',
  country: controlledCountry,
  onCountryChange,
  error,
  placeholder,
  id,
  name = 'phone',
  disabled = false,
  className = '',
  // Legacy props support for backward-compatibility
  phone,
  onPhoneChange,
  countryCode,
  onCountryCodeChange,
}) => {
  const { i18n } = useTranslation();
  const currentLang = i18n.language === 'ar' ? 'ar' : 'en';

  /* ---- determine if legacy mode is active ---- */
  const isLegacyMode = value === undefined && (phone !== undefined || onPhoneChange !== undefined);

  /* ---- guarantee initial country is a valid 2-letter ISO code ---- */
  const [internalCountry, setInternalCountry] = useState(() => {
    const rawCountry = controlledCountry || countryCode || defaultCountry;
    return getCountryMeta(rawCountry).code;
  });

  /* ---- active ISO code (ALWAYS 2 letters like 'SA', 'EG' - never a dialing code) ---- */
  const selectedCountry = useMemo(() => {
    const raw = controlledCountry || internalCountry || defaultCountry;
    return getCountryMeta(raw).code;
  }, [controlledCountry, internalCountry, defaultCountry]);

  /* ---- active country metadata ---- */
  const activeCountryMeta = useMemo(() => getCountryMeta(selectedCountry), [selectedCountry]);

  /* ---- dropdown and search state ---- */
  const [isOpen, setIsOpen] = useState(false);
  const [searchQuery, setSearchQuery] = useState('');

  const containerRef = useRef(null);
  const searchInputRef = useRef(null);
  const dropdownRef = useRef(null);

  /* ---- compute effective E.164 string value ---- */
  const effectiveValue = useMemo(() => {
    if (!isLegacyMode) return typeof value === 'string' ? value : '';
    if (!phone) return '';
    const phoneStr = String(phone).trim();
    if (phoneStr.startsWith('+')) return phoneStr;
    const callingCode = activeCountryMeta.callingCode;
    return `${callingCode}${phoneStr.replace(/^0+/, '')}`;
  }, [isLegacyMode, value, phone, activeCountryMeta]);

  /* ---- sync country if value contains an international number ---- */
  useEffect(() => {
    if (effectiveValue && effectiveValue.startsWith('+')) {
      try {
        const parsed = parsePhoneNumber(effectiveValue);
        if (parsed?.country && parsed.country !== selectedCountry) {
          const validIso = getCountryMeta(parsed.country).code;
          setInternalCountry(validIso);
          if (onCountryChange) onCountryChange(validIso);
        }
      } catch (e) {
        // Parsing in progress as user types
      }
    }
  }, [effectiveValue, selectedCountry, onCountryChange]);

  /* ---- handle phone change -> emits E.164 string ---- */
  const handlePhoneChange = useCallback(
    (newVal) => {
      const e164String = newVal ? String(newVal) : '';

      if (onChange) {
        onChange(e164String, selectedCountry);
      }

      if (isLegacyMode && onPhoneChange) {
        let nationalDigits = e164String;
        try {
          if (e164String && e164String.startsWith('+')) {
            const parsed = parsePhoneNumber(e164String);
            nationalDigits = parsed?.nationalNumber || e164String;
          }
        } catch (e) {
          nationalDigits = e164String.replace(activeCountryMeta.callingCode, '');
        }
        onPhoneChange({
          target: {
            name,
            value: nationalDigits,
          },
        });
      }
    },
    [onChange, isLegacyMode, onPhoneChange, selectedCountry, name, activeCountryMeta]
  );

  /* ---- handle country select ---- */
  const handleSelectCountry = useCallback(
    (newCountryCode) => {
      const validIso = getCountryMeta(newCountryCode).code;
      setInternalCountry(validIso);

      if (onCountryChange) {
        onCountryChange(validIso);
      }

      if (onCountryCodeChange) {
        const newMeta = getCountryMeta(validIso);
        onCountryCodeChange(newMeta.callingCode);
      }

      // If there's an existing number, reformat with the new country
      if (effectiveValue) {
        try {
          const parsed = parsePhoneNumber(effectiveValue);
          if (parsed?.nationalNumber) {
            const newCalling = getCountryCallingCode(validIso);
            const reformatted = `+${newCalling}${parsed.nationalNumber}`;
            handlePhoneChange(reformatted);
          }
        } catch (e) {
          // If not parseable, leave as is
        }
      }

      setIsOpen(false);
      setSearchQuery('');
    },
    [onCountryChange, onCountryCodeChange, effectiveValue, handlePhoneChange]
  );

  /* ---- close on outside click or ESC ---- */
  useEffect(() => {
    if (!isOpen) return;

    const handleOutsideClick = (e) => {
      if (containerRef.current && !containerRef.current.contains(e.target)) {
        setIsOpen(false);
        setSearchQuery('');
      }
    };

    const handleKeyDown = (e) => {
      if (e.key === 'Escape') {
        setIsOpen(false);
        setSearchQuery('');
      }
    };

    document.addEventListener('mousedown', handleOutsideClick);
    document.addEventListener('keydown', handleKeyDown);
    return () => {
      document.removeEventListener('mousedown', handleOutsideClick);
      document.removeEventListener('keydown', handleKeyDown);
    };
  }, [isOpen]);

  /* ---- focus search on open ---- */
  useEffect(() => {
    if (isOpen) {
      setTimeout(() => {
        searchInputRef.current?.focus();
      }, 50);
    }
  }, [isOpen]);

  /* ---- filtered countries ---- */
  const { priorityCountries, otherCountries, searchResults, isSearching } = useMemo(
    () => getFilteredCountries(searchQuery, currentLang),
    [searchQuery, currentLang]
  );

  const localizedCountryName = currentLang === 'ar' ? activeCountryMeta.nameAr : activeCountryMeta.nameEn;
  const searchPlaceholder = currentLang === 'ar' ? 'ابحث عن الدولة أو مفتاح الاتصال…' : 'Search country or code…';
  const popularSectionTitle = currentLang === 'ar' ? 'الدول الشائعة والخليج' : 'Popular & Arab Countries';
  const allCountriesTitle = currentLang === 'ar' ? 'جميع الدول' : 'All Countries';
  const noResultsText = currentLang === 'ar' ? 'لم يتم العثور على أي دولة' : 'No countries found';

  return (
    <div className={`relative ${className}`} ref={containerRef}>
      <div className="flex gap-2">
        {/* Country Selector Trigger Button */}
        <button
          type="button"
          disabled={disabled}
          onClick={() => setIsOpen((prev) => !prev)}
          className="w-[125px] sm:w-[130px] border border-[#c1c6d6] rounded-xl px-2.5 py-2.5 text-sm bg-white hover:bg-gray-50/80 outline-none focus:ring-2 focus:ring-[#005ab6]/30 shrink-0 flex items-center justify-between gap-1.5 transition select-none disabled:opacity-60 disabled:cursor-not-allowed"
          aria-haspopup="listbox"
          aria-expanded={isOpen}
          title={localizedCountryName}
        >
          <span className="flex items-center gap-1.5 min-w-0">
            <FlagRenderer countryCode={selectedCountry} countryName={localizedCountryName} />
            <span className="font-semibold text-xs text-[#021c3a] tracking-tight font-mono" dir="ltr">
              {activeCountryMeta.callingCode}
            </span>
          </span>
          <span className="material-symbols-outlined text-[#717785] text-base shrink-0 transition-transform duration-200">
            {isOpen ? 'expand_less' : 'expand_more'}
          </span>
        </button>

        {/* Phone Input with international auto-formatting */}
        <div className="relative flex-1">
          <span className="material-symbols-outlined absolute ltr:left-3 rtl:right-3 top-1/2 -translate-y-1/2 text-[#717785] text-lg pointer-events-none">
            phone_android
          </span>
          <PhoneInputInput
            id={id}
            name={name}
            disabled={disabled}
            international
            withCountryCallingCode={false}
            country={selectedCountry}
            value={effectiveValue}
            onChange={handlePhoneChange}
            placeholder={placeholder || (selectedCountry === 'SA' ? '5X XXX XXXX' : selectedCountry === 'EG' ? '1X XXXX XXXX' : 'Phone number')}
            dir="ltr"
            className={`w-full ltr:pl-10 ltr:pr-4 rtl:pr-10 rtl:pl-4 py-2.5 rounded-xl border text-sm outline-none transition focus:ring-2 focus:ring-[#005ab6]/30 text-start font-[Inter,sans-serif] ${
              error ? 'border-red-400 bg-red-50/50' : 'border-[#c1c6d6] bg-white'
            }`}
          />
        </div>
      </div>

      {/* Searchable Country Selection Dropdown */}
      {isOpen && (
        <div
          ref={dropdownRef}
          className="absolute top-full mt-1.5 ltr:left-0 rtl:right-0 w-[300px] sm:w-[340px] max-w-[calc(100vw-2rem)] z-50 bg-white rounded-2xl shadow-2xl border border-[#c1c6d6]/60 overflow-hidden flex flex-col"
          style={{ animation: 'fade-in-up 0.15s ease-out forwards' }}
        >
          {/* Search Header */}
          <div className="p-2.5 border-b border-gray-100 bg-gray-50/70">
            <div className="relative">
              <span className="material-symbols-outlined absolute ltr:left-2.5 rtl:right-2.5 top-1/2 -translate-y-1/2 text-gray-400 text-base pointer-events-none">
                search
              </span>
              <input
                ref={searchInputRef}
                type="text"
                value={searchQuery}
                onChange={(e) => setSearchQuery(e.target.value)}
                placeholder={searchPlaceholder}
                className="w-full ltr:pl-8 ltr:pr-7 rtl:pr-8 rtl:pl-7 py-1.5 text-xs sm:text-sm bg-white border border-[#c1c6d6] rounded-xl outline-none focus:ring-2 focus:ring-[#005ab6]/30 transition"
              />
              {searchQuery && (
                <button
                  type="button"
                  onClick={() => setSearchQuery('')}
                  className="absolute ltr:right-2 rtl:left-2 top-1/2 -translate-y-1/2 text-gray-400 hover:text-gray-600 transition"
                  aria-label="Clear search"
                >
                  <span className="material-symbols-outlined text-sm">close</span>
                </button>
              )}
            </div>
          </div>

          {/* Country List */}
          <div className="max-h-64 overflow-y-auto divide-y divide-gray-50 py-1" role="listbox">
            {isSearching ? (
              searchResults.length > 0 ? (
                searchResults.map((c) => {
                  const isSelected = c.code === selectedCountry;
                  const cName = currentLang === 'ar' ? c.nameAr : c.nameEn;
                  return (
                    <button
                      key={c.code}
                      type="button"
                      onClick={() => handleSelectCountry(c.code)}
                      className={`w-full px-3 py-2 text-start flex items-center justify-between hover:bg-blue-50/60 transition-colors text-xs sm:text-sm ${
                        isSelected ? 'bg-blue-50/90 text-[#005ab6] font-semibold' : 'text-[#021c3a]'
                      }`}
                      role="option"
                      aria-selected={isSelected}
                    >
                      <span className="flex items-center gap-2.5 min-w-0">
                        <FlagRenderer countryCode={c.code} countryName={cName} />
                        <span className="truncate">{cName}</span>
                      </span>
                      <span className="flex items-center gap-2 shrink-0 ltr:ml-2 rtl:mr-2">
                        <span className="text-xs text-[#717785] font-mono" dir="ltr">
                          {c.callingCode}
                        </span>
                        {isSelected && <span className="text-[#005ab6] font-bold text-xs">✓</span>}
                      </span>
                    </button>
                  );
                })
              ) : (
                <div className="p-4 text-center text-xs text-[#717785]">
                  <span className="material-symbols-outlined text-gray-300 text-2xl block mb-1">
                    travel_explore
                  </span>
                  {noResultsText}
                </div>
              )
            ) : (
              <>
                {/* Priority Section */}
                <div>
                  <div className="px-3 py-1.5 text-[10px] font-bold tracking-wider text-[#717785] uppercase bg-gray-50/80">
                    {popularSectionTitle}
                  </div>
                  {priorityCountries.map((c) => {
                    const isSelected = c.code === selectedCountry;
                    const cName = currentLang === 'ar' ? c.nameAr : c.nameEn;
                    return (
                      <button
                        key={c.code}
                        type="button"
                        onClick={() => handleSelectCountry(c.code)}
                        className={`w-full px-3 py-2 text-start flex items-center justify-between hover:bg-blue-50/60 transition-colors text-xs sm:text-sm ${
                          isSelected ? 'bg-blue-50/90 text-[#005ab6] font-semibold' : 'text-[#021c3a]'
                        }`}
                        role="option"
                        aria-selected={isSelected}
                      >
                        <span className="flex items-center gap-2.5 min-w-0">
                          <FlagRenderer countryCode={c.code} countryName={cName} />
                          <span className="truncate">{cName}</span>
                        </span>
                        <span className="flex items-center gap-2 shrink-0 ltr:ml-2 rtl:mr-2">
                          <span className="text-xs text-[#717785] font-mono" dir="ltr">
                            {c.callingCode}
                          </span>
                          {isSelected && <span className="text-[#005ab6] font-bold text-xs">✓</span>}
                        </span>
                      </button>
                    );
                  })}
                </div>

                {/* All Countries Section */}
                <div>
                  <div className="px-3 py-1.5 text-[10px] font-bold tracking-wider text-[#717785] uppercase bg-gray-50/80">
                    {allCountriesTitle}
                  </div>
                  {otherCountries.map((c) => {
                    const isSelected = c.code === selectedCountry;
                    const cName = currentLang === 'ar' ? c.nameAr : c.nameEn;
                    return (
                      <button
                        key={c.code}
                        type="button"
                        onClick={() => handleSelectCountry(c.code)}
                        className={`w-full px-3 py-2 text-start flex items-center justify-between hover:bg-blue-50/60 transition-colors text-xs sm:text-sm ${
                          isSelected ? 'bg-blue-50/90 text-[#005ab6] font-semibold' : 'text-[#021c3a]'
                        }`}
                        role="option"
                        aria-selected={isSelected}
                      >
                        <span className="flex items-center gap-2.5 min-w-0">
                          <FlagRenderer countryCode={c.code} countryName={cName} />
                          <span className="truncate">{cName}</span>
                        </span>
                        <span className="flex items-center gap-2 shrink-0 ltr:ml-2 rtl:mr-2">
                          <span className="text-xs text-[#717785] font-mono" dir="ltr">
                            {c.callingCode}
                          </span>
                          {isSelected && <span className="text-[#005ab6] font-bold text-xs">✓</span>}
                        </span>
                      </button>
                    );
                  })}
                </div>
              </>
            )}
          </div>
        </div>
      )}

      {error && <p className="text-xs text-red-500 mt-1">{error}</p>}
    </div>
  );
};

export default PhoneInput;
