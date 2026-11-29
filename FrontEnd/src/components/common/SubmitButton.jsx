import React from 'react';

/**
 * Reusable submit button with spinning loader state.
 * Preserves exact colors, hover effects and Tailwind styling.
 */
export const SubmitButton = ({
  loading = false,
  loadingText = 'Processing…',
  children,
  className = '',
  disabled = false,
  onClick,
  type = 'submit',
}) => {
  return (
    <button
      type={type}
      disabled={loading || disabled}
      onClick={onClick}
      className={`w-full flex items-center justify-center gap-2 py-3 rounded-xl text-white font-semibold text-sm transition-colors disabled:opacity-70 ${className}`}
      style={{ backgroundColor: loading ? '#0472e3' : '#005ab6' }}
      onMouseEnter={(e) => {
        if (!loading && !disabled) e.currentTarget.style.backgroundColor = '#0472e3';
      }}
      onMouseLeave={(e) => {
        if (!loading && !disabled) e.currentTarget.style.backgroundColor = '#005ab6';
      }}
    >
      {loading ? (
        <>
          <svg
            className="animate-spin h-4 w-4 text-white"
            viewBox="0 0 24 24"
            fill="none"
          >
            <circle
              className="opacity-25"
              cx="12"
              cy="12"
              r="10"
              stroke="currentColor"
              strokeWidth="4"
            />
            <path
              className="opacity-75"
              fill="currentColor"
              d="M4 12a8 8 0 018-8V0C5.4 0 0 5.4 0 12h4z"
            />
          </svg>
          {loadingText}
        </>
      ) : (
        children
      )}
    </button>
  );
};

export default SubmitButton;
