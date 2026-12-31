/** @type {import('tailwindcss').Config} */
module.exports = {
  content: ["./src/**/*.{html,ts}"],
  theme: {
    extend: {
      colors: {
        // Paleta institucional en azul (reemplaza la terracota anterior) con
        // el verde oliva como acento secundario. Todos los componentes usan
        // estos nombres semánticos (primary/secondary/tertiary/...), nunca un
        // color de Tailwind literal, así que el cambio se propaga solo.
        primary: "#1d4e74",
        "primary-dark": "#123049",
        "primary-light": "#bcd4e6",
        "primary-fixed": "#e3edf5",
        secondary: "#3c5937",
        "secondary-light": "#dde8d7",
        "on-secondary-container": "#2a4225",
        // Tomados del logo: la tinta granate de sus trazos y el ocre de sus rostros.
        tinta: "#4b1a22",
        ocre: "#d2a24c",
        tertiary: "#3f151c",
        "tertiary-container": "#5a2630",
        "on-tertiary-container": "#e3cdc9",
        surface: "#f7f7f9",
        "surface-card": "#ffffff",
        "surface-low": "#f1f2f4",
        "surface-high": "#e4e5e8",
        "on-surface": "#15171a",
        "on-surface-variant": "#43454f",
        outline: "#70717d",
        "outline-variant": "#d8dade",
        error: "#ba1a1a",
        "error-container": "#ffdad6",
        "on-error-container": "#93000a",
      },
      fontFamily: {
        sans: ["Source Sans 3", "system-ui", "sans-serif"],
        // Diseñada para textos bilingües en español y guaraní.
        titulo: ["Andada Pro", "Georgia", "serif"],
      },
      boxShadow: {
        // Las superficies se separan con su borde; la sombra queda para lo que flota.
        card: "none",
        "card-hover": "0 2px 8px 0 rgba(63,21,28,0.10)",
      },
      borderRadius: {
        lg: "0.375rem",
        xl: "0.5rem",
        "2xl": "0.625rem",
        "3xl": "0.75rem",
      },
      fontSize: {
        xs: ["0.8125rem", "1.15rem"],
        sm: ["0.9375rem", "1.35rem"],
      },
      fontWeight: {
        bold: "600",
        extrabold: "700",
      },
    },
  },
  plugins: [],
};
