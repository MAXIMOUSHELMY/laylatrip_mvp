import React, { useState } from "react";

/**
 * PasswordField with lock icon and visibility toggle button.
 * Preserves exact Tailwind classes from Stitch designs.
 */
export const PasswordField = ({
  value,
  onChange,
  error,
  placeholder = "Minimum 8 characters",
  icon = "lock",
}) => {
  const [showPassword, setShowPassword] = useState(false);

  return (
    <div>
      <div className="relative">
        <span className="material-symbols-outlined absolute ltr:left-3 rtl:right-3 top-1/2 -translate-y-1/2 text-[#717785] text-lg">
          {icon}
        </span>
        <input
          type={showPassword ? "text" : "password"}
          value={value}
          onChange={onChange}
          placeholder={placeholder}
          className={`w-full ltr:pl-10 ltr:pr-12 rtl:pr-10 rtl:pl-12 py-2.5 rounded-xl border text-sm outline-none transition focus:ring-2 focus:ring-[#005ab6]/30 ${
            error ? "border-red-400 bg-red-50/50" : "border-[#c1c6d6] bg-white"
          }`}
        />
        <button
          type="button"
          onClick={() => setShowPassword(!showPassword)}
          className="absolute ltr:right-3 rtl:left-3 top-1/2 -translate-y-1/2 text-[#717785] hover:text-[#021c3a]"
          aria-label={showPassword ? "Hide password" : "Show password"}
        >
          <span className="material-symbols-outlined text-lg">
            {showPassword ? "visibility_off" : "visibility"}
          </span>
        </button>
      </div>
      {error && <p className="text-xs text-red-500 mt-1">{error}</p>}
    </div>
  );
};

export default PasswordField;
