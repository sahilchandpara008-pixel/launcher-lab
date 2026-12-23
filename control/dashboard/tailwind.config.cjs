const path = require("path");
module.exports = {
  darkMode: "class",
  content: [path.join(__dirname, "index.html"), path.join(__dirname, "src/**/*.{ts,tsx}")],
  theme: {
    extend: {
      colors: {
        bg: "rgb(var(--bg) / <alpha-value>)",
        surface: "rgb(var(--surface) / <alpha-value>)",
        raised: "rgb(var(--raised) / <alpha-value>)",
        line: "rgb(var(--line) / <alpha-value>)",
        ink: "rgb(var(--ink) / <alpha-value>)",
        muted: "rgb(var(--muted) / <alpha-value>)",
        coral: "rgb(var(--accent) / <alpha-value>)",
        "on-accent": "rgb(var(--on-accent) / <alpha-value>)",
        pink: "rgb(var(--accent) / <alpha-value>)",
        tang: "rgb(var(--accent) / <alpha-value>)",
      },
      // 16px body text, 14px secondary, 24px page titles.
      fontSize: {
        "2xs": ["0.8125rem", { lineHeight: "1.25rem" }],
        xs: ["0.875rem", { lineHeight: "1.25rem" }],
        sm: ["1rem", { lineHeight: "1.5rem" }],
        base: ["1rem", { lineHeight: "1.5rem" }],
        lg: ["1.125rem", { lineHeight: "1.75rem" }],
        xl: ["1.25rem", { lineHeight: "1.75rem" }],
        "2xl": ["1.5rem", { lineHeight: "2rem" }],
      },
      fontFamily: { sans: ["Inter", "ui-sans-serif", "system-ui", "-apple-system", "Segoe UI", "Roboto", "sans-serif"], mono: ["ui-monospace", "SFMono-Regular", "Menlo", "monospace"] },
      spacing: { "safe-b": "env(safe-area-inset-bottom)" },
      keyframes: { shimmer: { "100%": { transform: "translateX(100%)" } }, in: { from: { opacity: 0 }, to: { opacity: 1 } } },
      animation: { in: "in .15s ease-out" },
    },
  },
  plugins: [],
};
