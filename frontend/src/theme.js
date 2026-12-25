import { createContext, useContext, useEffect, useMemo, useState } from "react";

const ThemeContext = createContext({
  dark: false,
  toggle: () => {},
});

function readStoredTheme() {
  try {
    return localStorage.getItem("theme") === "dark";
  } catch (e) {
    return false;
  }
}

export function ThemeProvider({ children }) {
  const [dark, setDark] = useState(readStoredTheme);

  useEffect(() => {
    const value = dark ? "dark" : "light";
    try {
      localStorage.setItem("theme", value);
    } catch (e) {
      // Ignore private-mode storage errors; the page still switches theme.
    }
    document.documentElement.setAttribute("data-theme", value);
    document.documentElement.setAttribute("data-bs-theme", value);
  }, [dark]);

  const value = useMemo(
    () => ({
      dark,
      toggle: () => setDark((current) => !current),
    }),
    [dark],
  );

  return <ThemeContext.Provider value={value}>{children}</ThemeContext.Provider>;
}

export function useTheme() {
  return useContext(ThemeContext);
}
