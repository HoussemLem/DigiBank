import { useEffect, useRef } from 'react';

/**
 * Calls fn every `ms` while enabled (and once right away unless immediate is false).
 * The latest fn is always used; ticks are skipped while the tab is hidden.
 */
export function usePolling(fn, ms, enabled = true, immediate = true) {
  const saved = useRef(fn);
  useEffect(() => {
    saved.current = fn;
  }, [fn]);
  useEffect(() => {
    if (!enabled) return undefined;
    if (immediate) saved.current();
    const id = setInterval(() => {
      if (document.visibilityState === 'visible') saved.current();
    }, ms);
    return () => clearInterval(id);
  }, [ms, enabled, immediate]);
}
