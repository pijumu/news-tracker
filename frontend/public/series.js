export function range(bars, months) {
  if (!months || !bars.length) return bars;
  const cutoff = new Date(bars.at(-1).start.slice(0, 10));
  const day = cutoff.getUTCDate();
  cutoff.setUTCMonth(cutoff.getUTCMonth() - months, 1);
  const end = new Date(cutoff);
  end.setUTCMonth(end.getUTCMonth() + 1, 0);
  cutoff.setUTCDate(Math.min(day, end.getUTCDate()));
  const start = cutoff.toISOString().slice(0, 10);
  return bars.filter((bar) => bar.start >= start);
}

export function comparisons(points, period) {
  const selected = points
    .filter((p) => (p.period ?? "FY") === period)
    .sort((a, b) => a.year - b.year);
  return selected.map((point, i) => {
    const previous = selected[i - 1];
    const comparable =
      previous && previous.year === point.year - 1 && previous.value > 0;
    return {
      ...point,
      delta: comparable ? (point.value / previous.value - 1) * 100 : null,
    };
  });
}

export function stamp(start) {
  return Date.parse(
    start.slice(0, 10) + "T" + (start.slice(11) || "00:00:00") + "+03:00",
  );
}

export function periodSeries(daily, intraday, period) {
  if (period !== "D" && period !== "W") return range(daily, Number(period));
  if (!intraday.length) return [];
  const last = intraday.at(-1).start.slice(0, 10);
  const cutoff = stamp(last) - (period === "W" ? 6 : 0) * 86400000;
  return intraday.filter((p) => stamp(p.start) >= cutoff);
}

export function tradingIndex(points, publishedAt, intraday = false) {
  const time = Date.parse(publishedAt);
  const day = new Date(time + 10800000).toISOString().slice(0, 10);
  if (!points.length || day < points[0].start.slice(0, 10)) return -1;
  return points.findIndex((p) =>
    intraday ? stamp(p.start) + 600000 > time : p.start.slice(0, 10) >= day,
  );
}

// A group always sits on a real quote. Close neighbours keep every headline.
export function markers(points, events, intraday, x, y, full = points) {
  const offset = full.indexOf(points[0]);
  const groups = [];
  for (const event of events) {
    if (event.status !== "SIGNAL") continue;
    const i = tradingIndex(full, event.publishedAt, intraday) - offset;
    if (offset < 0 || i < 0 || i >= points.length) continue;
    const near = groups.find(
      (g) => Math.hypot(x(i) - x(g.i), y(i) - y(g.i)) < 23,
    );
    if (near) near.items.push(event);
    else groups.push({ i, items: [event] });
  }
  return groups;
}
