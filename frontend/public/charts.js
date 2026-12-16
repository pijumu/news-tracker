import { $, date, fmt, escape, tone, percent } from "./ui.js";
import { stamp, periodSeries, tradingIndex, markers } from "./series.js";

const chart = $("#chart"),
  selector = $("#period");
const periods = [
  ["D", "Д", "Последняя сессия"],
  ["W", "Н", "Неделя"],
  ["1", "М", "Месяц"],
  ["6", "6М", "Полгода"],
  ["12", "Г", "Год"],
  ["0", "Все", "Вся история"],
];
selector.innerHTML = periods
  .map(
    ([id, label, title]) =>
      `<button data-period="${id}" title="${title}" aria-label="${title}">${label}</button>`,
  )
  .join("");
let period = "0",
  daily = [],
  intraday = [],
  signals = [],
  windowRange = null,
  selected = -1,
  drag;
const short = () => period === "D" || period === "W";
const clamp = (v, min, max) => Math.max(min, Math.min(v, max));
const series = () => periodSeries(daily, intraday, period);
function bounds(points) {
  const size = Math.min(points.length, windowRange?.size ?? points.length);
  const start = clamp(windowRange?.start ?? 0, 0, points.length - size);
  return { start, size };
}

export function prices(bars, recent = intraday) {
  if (!bars.length) windowRange = null;
  daily = bars;
  intraday = recent;
  draw();
}
export function recentPrices(points) {
  intraday = points;
  if (short()) draw();
}
export function events(items) {
  signals = items;
  draw();
}
export function locate(time) {
  const i = tradingIndex(daily, time);
  if (i < 0) return false;
  period = "0";
  const size = Math.min(daily.length, 60);
  windowRange = { size, start: clamp(i - 30, 0, daily.length - size) };
  draw(i - windowRange.start);
  chart.scrollIntoView({ block: "nearest", behavior: "smooth" });
  return true;
}

function choose(id) {
  period = id;
  windowRange = null;
  draw();
}
selector.onclick = ({ target }) => {
  if (target.dataset.period) choose(target.dataset.period);
};
$("#return").onclick = () => choose(period);

function zoom(factor, position = 0.5) {
  const points = series();
  if (points.length < 3) return;
  const { size, start } = bounds(points);
  const next = clamp(
    Math.round(size * factor),
    Math.min(10, points.length),
    points.length,
  );
  windowRange =
    next === points.length
      ? null
      : {
          size: next,
          start: clamp(
            start + Math.round((size - next) * position),
            0,
            points.length - next,
          ),
        };
  draw();
}

function draw(initial = -1) {
  const all = series();
  const { start, size } = bounds(all);
  const points = all.slice(start, start + size);
  selected = -1;
  for (const btn of selector.children)
    btn.setAttribute("aria-pressed", period === btn.dataset.period);
  $("#return").hidden = !windowRange;
  const caption = $("#event-caption");
  caption.textContent = short() ? "Шаг 10 минут" : "Цена закрытия";
  if (!points.length) {
    chart.innerHTML = `<div class="empty">${short() ? "Внутридневных данных пока нет" : "Загружаем цены MOEX…"}</div>`;
    chart.onpointermove = chart.onkeydown = chart.onpointerdown = null;
    return;
  }
  const w = chart.clientWidth,
    h = chart.clientHeight;
  const left = 13,
    right = w - 15,
    top = 28,
    bottom = h - 38;
  const values = points.map((p) => p.close);
  const times = points.map((p) => stamp(p.start));
  const low = Math.min(...values),
    high = Math.max(...values);
  const duration = times.at(-1) - times[0];
  const x = (i) =>
    duration
      ? left + ((times[i] - times[0]) / duration) * (right - left)
      : w / 2;
  const y = (i) =>
    high === low
      ? (top + bottom) / 2
      : top + ((high - values[i]) / (high - low)) * (bottom - top);
  const last = points.length - 1;
  const groups = markers(
    points,
    signals,
    short(),
    x,
    y,
    short() ? intraday : daily,
  );
  const count = groups.reduce((n, g) => n + g.items.length, 0);
  caption.innerHTML += count
    ? `<span class="legend"><i></i><i></i> Новости на графике · ${count}</span>`
    : "";
  let path = "",
    fill = "",
    first = 0;
  for (let i = 0; i < points.length; i++) {
    const gap =
      i > 0 &&
      times[i] - times[i - 1] > (short() ? 2 * 3600000 : 10 * 86400000);
    if (gap) {
      fill += `L${x(i - 1)} ${bottom}L${x(first)} ${bottom}Z`;
      first = i;
    }
    const segment = `${first === i ? "M" : "L"}${x(i).toFixed(2)} ${y(i).toFixed(2)}`;
    path += segment;
    fill += segment;
  }
  fill += `L${x(last)} ${bottom}L${x(first)} ${bottom}Z`;
  const steps = Math.max(1, Math.min(Math.floor(w / 95), size - 1));
  const options =
    short() && duration < 86400000
      ? { hour: "2-digit", minute: "2-digit" }
      : duration > 400 * 86400000
        ? { month: "short", year: "2-digit" }
        : { day: "numeric", month: "short" };
  const ticks = Array.from(
    { length: steps + 1 },
    (_, i) =>
      `<text class="axis" x="${(i * w) / steps}" y="${h - 6}" text-anchor="${i === 0 ? "start" : i === steps ? "end" : "middle"}">${date(times[0] + (duration * i) / steps, options)}</text>`,
  ).join("");
  const buttons = groups
    .map(({ i, items }) => {
      const lead = items[0],
        colors = new Set(items.map((a) => tone(a.change)));
      const label =
        items.length > 1
          ? `Событий в группе — ${items.length}. ${lead.title}`
          : `${lead.title}. ${percent(lead.change)}`;
      return `<button class="event ${colors.size === 1 ? tone(lead.change) : "mixed"} ${items.length > 1 ? "cluster" : ""}" data-event="${items.map((s) => s.id).join(",")}" aria-label="${escape(label)}" style="left:${x(i)}px;top:${y(i)}px"><span>${items.length > 1 ? items.length : ""}</span></button>`;
    })
    .join("");
  chart.innerHTML = `<svg width="100%" height="100%" aria-hidden="true">
   <defs><linearGradient id="wash" x1="0" x2="0" y1="0" y2="1"><stop stop-color="currentColor" stop-opacity=".075"/><stop offset="1" stop-color="currentColor" stop-opacity="0"/></linearGradient></defs>
   <path d="${fill}" fill="url(#wash)"/>
   <path d="${path}" stroke="currentColor" stroke-width="${size > 800 ? 1.55 : 2}" stroke-linecap="round" stroke-linejoin="round" fill="none"/>
   ${ticks}
   <circle cx="${x(last)}" cy="${y(last)}" r="3.5" fill="currentColor"/>
   <g id="cross" visibility="hidden"><path d="M0 10V${bottom + 8}" stroke="var(--muted)" stroke-dasharray="3 4"/><circle r="4" fill="var(--text)" stroke="var(--panel)" stroke-width="2"/></g>
  </svg>${buttons}<div class="hint" role="status" hidden></div>`;
  const tip = chart.querySelector(".hint"),
    cross = $("#cross");
  function inspect(i, items = []) {
    selected = i;
    const value = fmt(values[i]) + " ₽";
    const timestamp = short()
      ? date(times[i], {
          day: "numeric",
          month: "short",
          hour: "2-digit",
          minute: "2-digit",
        })
      : date(times[i]);
    tip.innerHTML =
      `<div>${timestamp} <b>${value}</b></div>` +
      items
        .slice(0, 2)
        .map(
          (item) =>
            `<p><b class="${tone(item.change)}">${percent(item.change)}</b> ${date(item.publishedAt, { day: "numeric", month: "short", hour: "2-digit", minute: "2-digit" })} · ${escape(item.title)}</p>`,
        )
        .join("") +
      (items.length > 2 ? `<small>Ещё ${items.length - 2}</small>` : "");
    tip.hidden = false;
    tip.style.left =
      clamp(x(i) - tip.offsetWidth / 2, 0, w - tip.offsetWidth) + "px";
    tip.style.top =
      clamp(
        y(i) > h / 2 ? y(i) - tip.offsetHeight - 20 : y(i) + 21,
        0,
        h - tip.offsetHeight,
      ) + "px";
    cross.setAttribute("visibility", "visible");
    cross.setAttribute("transform", `translate(${x(i)},0)`);
    cross.querySelector("circle").setAttribute("cy", y(i));
  }
  function hide() {
    selected = -1;
    tip.hidden = true;
    cross.setAttribute("visibility", "hidden");
  }
  chart.querySelectorAll(".event").forEach((btn, index) => {
    const { i, items } = groups[index];
    btn.onfocus = () => inspect(i, items);
    btn.onblur = hide;
  });
  if (initial >= 0 && initial <= last)
    inspect(initial, groups.find((g) => g.i === initial)?.items);
  chart.onpointerdown = (e) => {
    if (windowRange && !e.target.closest(".event")) {
      drag = { x: e.clientX, start };
      chart.setPointerCapture(e.pointerId);
    }
  };
  chart.onpointermove = (e) => {
    if (drag) {
      const offset = Math.round(((drag.x - e.clientX) * size) / w);
      if (
        windowRange &&
        start !== clamp(drag.start + offset, 0, all.length - size)
      ) {
        windowRange.start = clamp(drag.start + offset, 0, all.length - size);
        draw();
      }
      return;
    }
    const button = e.target.closest(".event");
    if (button) {
      const g = groups.find(
        (g) => g.items[0].id === button.dataset.event.split(",")[0],
      );
      if (g) inspect(g.i, g.items);
      return;
    }
    const mouse = e.clientX - chart.getBoundingClientRect().left;
    let nearest = 0;
    for (let i = 1; i <= last; i++)
      if (Math.abs(x(i) - mouse) < Math.abs(x(nearest) - mouse)) nearest = i;
    if (selected !== nearest || tip.querySelector("p")) inspect(nearest);
  };
  chart.onpointerleave = hide;
  chart.onkeydown = (e) => {
    if (e.key === "Escape") hide();
    if (e.key === "Enter" && e.target === chart && selected >= 0) {
      const index = groups.findIndex((g) => g.i === selected);
      if (index >= 0) chart.querySelectorAll(".event")[index].click();
    }
    if (e.key === "+" || e.key === "=" || e.key === "-")
      zoom(e.key === "-" ? 1.6 : 0.65);
    if (e.key === "ArrowRight" || e.key === "ArrowLeft") {
      e.preventDefault();
      const current = selected;
      chart.focus({ preventScroll: true });
      const i =
        current < 0
          ? last
          : clamp(current + (e.key === "ArrowRight" ? 1 : -1), 0, last);
      inspect(i, groups.find((g) => g.i === i)?.items);
    }
  };
}
chart.onlostpointercapture =
  chart.onpointercancel =
  chart.onpointerup =
    () => {
      drag = null;
    };
chart.addEventListener(
  "wheel",
  (e) => {
    if (Math.abs(e.deltaY) < 1) return;
    if (e.ctrlKey || e.metaKey || !e.shiftKey) return;
    e.preventDefault();
    zoom(
      e.deltaY < 0 ? 0.76 : 1.32,
      (e.clientX - chart.getBoundingClientRect().left) / chart.clientWidth,
    );
  },
  { passive: false },
);
new ResizeObserver(() => draw()).observe(chart);
