/**
 * Formatting helpers for LaylaTrip.
 */

/**
 * Masks an email for privacy (e.g. sarah.mansoor@example.com -> s***r@example.com).
 * @param {string} email
 * @returns {string}
 */
export const maskEmail = (email) => {
  if (!email || !email.includes('@')) return email || '';
  const [user, domain] = email.split('@');
  if (user.length <= 2) return `${user[0]}***@${domain}`;
  return `${user[0]}***${user.slice(-1)}@${domain}`;
};

/**
 * Formats a total number of seconds into mm:ss string.
 * @param {number} totalSeconds
 * @returns {string}
 */
export const formatCountdown = (totalSeconds) => {
  const m = String(Math.floor(totalSeconds / 60)).padStart(2, '0');
  const s = String(totalSeconds % 60).padStart(2, '0');
  return `${m}:${s}`;
};

/**
 * Formats currency values nicely with thousands separators.
 * @param {number} amount
 * @param {string} currency
 * @returns {string}
 */
export const formatCurrency = (amount, currency = 'SAR') => {
  return `${currency} ${Number(amount || 0).toLocaleString()}`;
};
