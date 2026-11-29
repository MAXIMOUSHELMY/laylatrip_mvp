import { isValidPhoneNumber } from 'libphonenumber-js';

/**
 * Form validation and security helper utilities.
 */

export const EMAIL_REGEX = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
export const PHONE_REGEX = /^\d{7,10}$/;

/**
 * Validates an international phone number in E.164 format using international numbering rules.
 * @param {string} phone
 * @param {string} [defaultCountry]
 * @returns {boolean}
 */
export const isValidInternationalPhone = (phone, defaultCountry) => {
  if (!phone || typeof phone !== 'string') return false;
  const trimmed = phone.trim();
  if (!trimmed) return false;
  try {
    return isValidPhoneNumber(trimmed, defaultCountry);
  } catch (e) {
    return false;
  }
};

/**
 * Validates an email address.
 * @param {string} email
 * @returns {boolean}
 */
export const isValidEmail = (email) => {
  return EMAIL_REGEX.test(email?.trim() || '');
};

/**
 * Validates a mobile phone number (supports E.164 international numbers and local digits).
 * @param {string} phone
 * @returns {boolean}
 */
export const isValidPhone = (phone) => {
  if (!phone || typeof phone !== 'string') return false;
  const trimmed = phone.trim();
  if (trimmed.startsWith('+')) {
    return isValidInternationalPhone(trimmed);
  }
  const cleaned = trimmed.replace(/\s/g, '');
  return isValidInternationalPhone(trimmed) || PHONE_REGEX.test(cleaned);
};

/**
 * Calculates password complexity score from 0 to 4.
 * Criteria: min 8 chars, 1 uppercase, 1 digit, 1 special symbol.
 * @param {string} password
 * @returns {number}
 */
export const getPasswordStrength = (password = '') => {
  let score = 0;
  if (password.length >= 8) score++;
  if (/[A-Z]/.test(password)) score++;
  if (/\d/.test(password)) score++;
  if (/[^A-Za-z0-9]/.test(password)) score++;
  return score;
};

/**
 * Returns breakdown of password requirements.
 * @param {string} password
 * @param {Function} [t]
 * @returns {Array<{label: string, met: boolean}>}
 */
export const getPasswordRequirements = (password = '', t) => {
  const getLabel = (key, fallback) => (t ? t(key) : fallback);
  return [
    { label: getLabel('auth.req8Chars', '8+ chars'), met: password.length >= 8 },
    { label: getLabel('auth.reqUppercase', '1 uppercase'), met: /[A-Z]/.test(password) },
    { label: getLabel('auth.reqNumber', '1 number'), met: /\d/.test(password) },
    { label: getLabel('auth.reqSymbol', '1 symbol'), met: /[^A-Za-z0-9]/.test(password) },
  ];
};

/**
 * Validates sign-in form inputs.
 * @param {{ email: string, password: string }} fields
 * @param {Function} [t]
 * @returns {{ isValid: boolean, errors: Object }}
 */
export const validateSignInForm = ({ email, password }, t) => {
  const getMsg = (key, fallback) => (t ? t(key) : fallback);
  const errors = {};
  if (!email?.trim()) {
    errors.email = getMsg('validation.emailRequired', 'Email address is required.');
  } else if (!isValidEmail(email)) {
    errors.email = getMsg('validation.emailValid', 'Enter a valid email address.');
  }

  if (!password) {
    errors.password = getMsg('validation.passwordRequired', 'Password is required.');
  } else if (password.length < 6) {
    errors.password = getMsg('validation.passwordMin', 'Password must be at least 6 characters.');
  }

  return {
    isValid: Object.keys(errors).length === 0,
    errors,
  };
};

/**
 * Validates register form inputs.
 * @param {{ fullName: string, email: string, phone: string, password: string, confirmPassword: string, agreeTerms: boolean }} fields
 * @param {Function} [t]
 * @returns {{ isValid: boolean, errors: Object }}
 */
export const validateRegisterForm = (
  {
    fullName,
    email,
    phone,
    password,
    confirmPassword,
    agreeTerms,
  },
  t
) => {
  const getMsg = (key, fallback) => (t ? t(key) : fallback);
  const errors = {};
  if (!fullName?.trim()) {
    errors.fullName = getMsg('validation.fullNameRequired', 'Full name is required.');
  }

  if (!email?.trim()) {
    errors.email = getMsg('validation.emailRequired', 'Email is required.');
  } else if (!isValidEmail(email)) {
    errors.email = getMsg('validation.emailValid', 'Enter a valid email.');
  }

  if (!phone?.trim()) {
    errors.phone = getMsg('validation.phoneRequired', 'Mobile number is required.');
  } else if (!isValidPhone(phone)) {
    errors.phone = getMsg('validation.phoneValid', 'Enter a valid mobile number.');
  }

  const strength = getPasswordStrength(password);
  if (!password) {
    errors.password = getMsg('validation.passwordRequired', 'Password is required.');
  } else if (strength < 2) {
    errors.password = getMsg('validation.passwordWeak', 'Password is too weak.');
  }

  if (!confirmPassword) {
    errors.confirmPassword = getMsg('validation.confirmRequired', 'Please confirm your password.');
  } else if (password !== confirmPassword) {
    errors.confirmPassword = getMsg('validation.passwordsMismatch', 'Passwords do not match.');
  }

  if (!agreeTerms) {
    errors.terms = getMsg('validation.termsRequired', 'You must accept the Terms & Conditions.');
  }

  return {
    isValid: Object.keys(errors).length === 0,
    errors,
  };
};
