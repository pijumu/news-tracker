export const $ = (selector) => document.querySelector(selector);
export const fmt = (n, digits = 2) =>
  n == null
    ? "—"
    : n.toLocaleString("ru-RU", {
        minimumFractionDigits: digits,
        maximumFractionDigits: digits,
      });
export const percent = (n) => (n > 0 ? "+" : "") + fmt(n) + "%";
export const tone = (n) => (n > 0 ? "up" : n < 0 ? "down" : "muted");
export const date = (
  value,
  options = { day: "numeric", month: "short", year: "numeric" },
) =>
  new Date(value)
    .toLocaleString("ru-RU", { timeZone: "Europe/Moscow", ...options })
    .replace(" г.", "");
export const escape = (s) =>
  String(s)
    .replaceAll("&", "&amp;")
    .replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;")
    .replaceAll('"', "&quot;");
const icons = {
  chart: "M3 19V5m0 14h18M6 14l5-6 4 3 6-7",
  moon: "M21 13A9 9 0 0 1 11 3a9 9 0 1 0 10 10Z",
  sun: "M17 12a5 5 0 1 1-10 0 5 5 0 0 1 10 0ZM12 1v2m0 18v2M1 12h2m18 0h2M4 4l1.5 1.5m13 13L20 20M4 20l1.5-1.5m13-13L20 4",
  close: "M6 6l12 12M6 18 18 6",
  bookmark: "M7 3h10q2 0 2 2v16l-7-5-7 5V5q0-2 2-2Z",
  expand: "M9 4H4v5m11-5h5v5M4 15v5h5m6 0h5v-5",
  info: "M21 12a9 9 0 1 1-18 0 9 9 0 0 1 18 0ZM12 11v5m0-9v.3",
  external: "M6 18 18 6M6 6h12v12",
};
export const icon = (name, size = 18, solid = false) =>
  `<svg width="${size}" height="${size}" viewBox="0 0 24 24" fill="${solid ? "currentColor" : "none"}" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="${icons[name]}"/></svg>`;

const logos = {
  SBER: [
    "#16af50",
    '<path stroke="white" fill="none" stroke-width="3.3" d="M28 11a13 13 0 1 0 5 10"/><path fill="white" d="m13 14 7 4 15-11 2 3-17 13-7-4z"/><path fill="#f3ce35" d="M10 15 7 14Q10 6 19 5v4q-6 0-9 6"/>',
  ],
  YDEX: [
    "#ff3822",
    '<path fill="white" d="M27 7v26h-4V11h-2c-4 0-6 2-6 5 0 4 3 5 6 7l-6 10h-5l7-10q-6-3-6-7 0-9 11-9Z"/>',
  ],
  T: [
    "#ffdc2f",
    '<path fill="#17181b" d="M9 9h22v8q-2-3-7-3h-1v13l1 4h-8l1-4V14h-1q-5 0-7 3Z"/>',
  ],
  RAGR: [
    "#2c8038",
    '<g fill="#ffda59"><path d="M20 5q-8 8 0 13 8-5 0-13m-2 19Q7 24 7 13q11 1 11 11m4 0q0-10 11-11 0 11-11 11M19 33Q8 33 8 23q10 1 11 10m2 0q1-9 11-10 0 10-11 10"/></g>',
  ],
  GAZP: [
    "#087bc9",
    '<path fill="white" d="M24 3q-7 10 0 18-2-5 1-9 2 5 0 9 7-7-1-18M10 20h10v3h-6v8h5v-4h-2v-3h8v9H10z"/><path fill="white" d="M29 19q8 11-3 15v-7z"/>',
  ],
  MTSS: [
    "#ff1238",
    '<path fill="white" d="M20 7c-5 0-10 10-10 16 0 13 20 13 20 0 0-6-5-16-10-16"/>',
  ],
  PLZL: [
    "#141b25",
    '<path fill="#ebb73a" d="M6 30 17 10h5L11 30zm8 0 11-20 9 20h-5l-4-10-6 10Z"/>',
  ],
};
export function logo(ticker) {
  const [fill, shape] = logos[ticker];
  return `<span class="logo"><svg viewBox="0 0 40 40" aria-hidden="true"><rect width="40" height="40" fill="${fill}"/>${shape}</svg></span>`;
}
export function spark(values) {
  if (values.length < 2) return "";
  const min = Math.min(...values),
    span = Math.max(...values) - min || 1;
  const path = values
    .map(
      (p, i) =>
        `${i ? "L" : "M"}${(i * 56) / (values.length - 1)} ${26 - ((p - min) * 22) / span}`,
    )
    .join("");
  return `<svg viewBox="0 0 56 30" class="spark" aria-hidden="true"><path d="${path}" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linejoin="round"/></svg>`;
}

export function assessment(value) {
  const labels = {
    positive: ["up", "Позитивно"],
    negative: ["down", "Негативно"],
    mixed: ["muted", "Неоднозначно"],
    neutral: ["muted", "Нейтрально"],
  };
  const [style, title] = labels[value] ?? labels.neutral;
  return `<span class="${style}">${title}</span>`;
}
