import { createContext, useCallback, useContext, useMemo, useState } from 'react';

const LogContext = createContext(null);
const MAX_ENTRIES = 200;

/** Keeps the last API calls made by the console, like Postman's history. */
export function LogProvider({ children }) {
  const [entries, setEntries] = useState([]);

  const add = useCallback((entry) => {
    setEntries((current) => [entry, ...current].slice(0, MAX_ENTRIES));
  }, []);
  const clear = useCallback(() => setEntries([]), []);

  const value = useMemo(() => ({ entries, add, clear }), [entries, add, clear]);
  return <LogContext.Provider value={value}>{children}</LogContext.Provider>;
}

export function useLog() {
  return useContext(LogContext);
}
