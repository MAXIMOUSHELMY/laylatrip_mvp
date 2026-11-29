import { useState, useEffect, useCallback } from 'react';
import { formatCountdown } from '../utils/formatters';

/**
 * Custom hook to manage countdown timers.
 * @param {number} initialSeconds
 * @param {boolean} [autoStart=true]
 */
export const useCountdown = (initialSeconds = 60, autoStart = true) => {
  const [seconds, setSeconds] = useState(initialSeconds);
  const [isActive, setIsActive] = useState(autoStart);

  useEffect(() => {
    if (!isActive || seconds <= 0) return;

    const interval = setInterval(() => {
      setSeconds((prev) => {
        if (prev <= 1) {
          setIsActive(false);
          return 0;
        }
        return prev - 1;
      });
    }, 1000);

    return () => clearInterval(interval);
  }, [isActive, seconds]);

  const reset = useCallback((newSeconds = initialSeconds) => {
    setSeconds(newSeconds);
    setIsActive(true);
  }, [initialSeconds]);

  const stop = useCallback(() => {
    setIsActive(false);
  }, []);

  const start = useCallback(() => {
    if (seconds > 0) setIsActive(true);
  }, [seconds]);

  return {
    seconds,
    formatted: formatCountdown(seconds),
    isFinished: seconds === 0,
    isActive,
    reset,
    stop,
    start,
  };
};

export default useCountdown;
