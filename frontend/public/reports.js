import { assessment, $, fmt, icon, percent, tone, escape } from "./ui.js";
import { comparisons } from "./series.js";

const plot = $("#report-chart");
const selector = $("#period-report");
let catalog;
let period = "FY";
let selectedYear;

export function reports(data) {
  if (JSON.stringify(data) === JSON.stringify(catalog)) return;
  catalog = data;
  if (!catalog) selectedYear = null;
  render();
}

selector.onclick = ({ target }) => {
  if (!target.dataset.report) return;
  period = target.dataset.report;
  selectedYear = null;
  render();
};

function render() {
  const summary = $("#report-summary"),
    link = $("#report-link");
  for (const button of selector.children)
    button.setAttribute("aria-pressed", button.dataset.report === period);
  $("#metric").textContent = catalog?.metric ?? "Финансы";
  const points = comparisons(catalog?.points ?? [], period);
  if (!points.length) {
    $("#opinion").hidden = true;
    plot.textContent = catalog ? "Нет отчётов за период" : "";
    summary.replaceChildren();
    link.replaceChildren();
    link.removeAttribute("href");
    return;
  }
  const width = plot.clientWidth,
    height = plot.clientHeight;
  const first = points[0].year,
    last = points.at(-1).year;
  const values = points.map((p) => p.value);
  const low = Math.min(...values),
    span = Math.max(...values) - low || 1;
  const x = (year) =>
    first === last
      ? width / 2
      : 32 + ((width - 64) * (year - first)) / (last - first);
  const y = (value) => height - 36 - ((height - 60) * (value - low)) / span;
  const path = points
    .map(
      ({ year, value }, i) =>
        `${points[i - 1]?.year === year - 1 ? "L" : "M"}${x(year)} ${y(value)}`,
    )
    .join(" ");
  const touch = matchMedia("(pointer:coarse)").matches;
  plot.innerHTML = `<svg width="100%" height="100%">
 ${[24, (height - 12) / 2, height - 36].map((line) => `<path d="M20 ${line}H${width - 20}" stroke="var(--grid)" stroke-dasharray="3 4"/>`).join("")}
 <path d="${path}" fill="none" stroke="var(--accent)" stroke-width="2.4" stroke-linejoin="round"/>
 ${points
   .map(
     ({
       value,
       year,
       url,
     }) => `<a href="${escape(url)}" target="_blank" rel="noopener noreferrer" aria-label="${period === "H1" ? "Первое полугодие" : "Год"} ${year}, ${fmt(value, 1)} ${catalog.unit}. ${touch ? "Выбрать период" : "Открыть отчёт"}">
 <text class="axis" x="${x(year)}" y="${height - 6}" text-anchor="middle">${year}</text>
 <text class="value" x="${x(year)}" y="${y(value) - 12}" text-anchor="middle">${fmt(value, 1)}</text>
 <circle cx="${x(year)}" cy="${y(value)}" r="4.8" stroke-width="2.5"/>
 <rect x="${x(year) - 24}" width="48" height="${height}" fill="transparent"/></a>`,
   )
   .join("")}</svg>`;
  const links = [...plot.querySelectorAll("a")];
  function select(point) {
    selectedYear = point.year;
    links.forEach((a, i) => a.classList.toggle("current", points[i] === point));
    summary.innerHTML = `<strong>${fmt(point.value, 1)} <small>${catalog.unit}</small></strong><div>${point.delta == null ? "Нет базы за прошлый год" : `<b class="${tone(point.delta)}">${percent(point.delta)}</b> год к году`}</div>`;
    const opinion = $("#opinion");
    opinion.hidden = false;
    opinion.innerHTML = point.explanation
      ? `<div>ИИ · ${assessment(point.tone)} <small>${escape(point.model)}</small></div><p>${escape(point.explanation)}</p>`
      : point.year === first
        ? "Здесь начинается история сопоставимых отчётов."
        : "ИИ · сравнение с прошлыми отчётами в очереди";
    link.href = point.url;
    const download = point.url.startsWith("https://www.e-disclosure.ru/portal/FileLoad.ashx?");
    link.title = download ? "Скачать раскрытие эмитента (PDF или архив)" : "Открыть отчёт";
    link.innerHTML = `${period === "H1" ? "I полугодие" : "Отчёт за"} ${point.year}${download ? " · скачать" : ""} ${icon("external", 15)}`;
  }
  links.forEach((link, i) => {
    link.onmouseenter = link.onfocus = () => select(points[i]);
    link.onclick = (event) => {
      if (touch) {
        event.preventDefault();
        select(points[i]);
      }
    };
  });
  select(points.find((p) => p.year === selectedYear) ?? points.at(-1));
}
new ResizeObserver(render).observe(plot);
