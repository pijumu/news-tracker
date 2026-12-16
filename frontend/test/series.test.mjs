import test from "node:test";
import assert from "node:assert/strict";
import {
  comparisons,
  range,
  markers,
  periodSeries,
  tradingIndex,
  stamp,
} from "../public/series.js";
const days = ["2024-02-28", "2024-02-29", "2024-03-01", "2024-03-04"].map(
  (start) => ({ start, close: 10 }),
);
test("month end includes leap day", () =>
  assert.equal(
    range([...days, { start: "2024-03-31" }], 1)[0].start,
    "2024-02-29",
  ));
test("calendar dates are Moscow time regardless of browser", () => {
  assert.equal(
    stamp("2024-03-01T10:00:00"),
    Date.parse("2024-03-01T07:00:00Z"),
  );
  assert.equal(tradingIndex(days, "2024-02-28T22:00:00Z"), 1);
  assert.equal(tradingIndex(days, "2024-03-02T17:10:00Z"), 3);
  assert.equal(tradingIndex(days, "2024-03-05T17:10:00Z"), -1);
});
test("intraday sessions use a rolling seven day range", () => {
  const points = ["01", "02", "08", "08"].map((day, i) => ({
    start: "2024-03-" + day + "T10:" + i + "0:00",
  }));
  assert.equal(periodSeries([], points, "W").length, 3);
  assert.equal(periodSeries([], points, "D").length, 2);
  assert.equal(tradingIndex(points, "2024-03-08T07:27:00Z", true), 2);
  assert.equal(tradingIndex(points, "2024-03-08T07:30:00Z", true), 3);
});
test("only measured signals appear at publication, grouped by actual screen distance", () => {
  const event = {
    publishedAt: "2024-02-28T06:00:00Z",
    peakAt: "2024-03-01T06:00:00Z",
    status: "SIGNAL",
  };
  const items = [
    event,
    { ...event, status: "PENDING" },
    { ...event, status: "BELOW" },
    { ...event, publishedAt: "2024-02-29T11:15:00Z" },
  ];
  const groups = markers(
    days,
    items,
    false,
    (i) => i * 10,
    () => 10,
  );
  assert.equal(groups.length, 1);
  assert.equal(groups[0].i, 0);
  assert.equal(groups[0].items.length, 2);
  assert.equal(
    markers(
      days,
      items,
      false,
      (i) => 10 * i,
      (i) => 30 * i,
    ).length,
    2,
  );
});
test("only matching consecutive periods have a year over year delta", () => {
  const points = [
    { period: "FY", year: 2022, value: 2 },
    { period: "H1", year: 2023, value: 1 },
    { year: 2024, value: 8 },
    { year: 2025, value: 10, url: "report" },
  ];
  const annual = comparisons(points, "FY");
  assert.equal(annual[1].delta, null);
  assert.equal(annual[2].delta, 25);
  assert.equal(annual[2].url, "report");
  assert.equal(comparisons(points, "H1")[0].delta, null);
});
test("zoom never moves an older intraday story to the left edge", () => {
  const points = ["10", "11", "12", "13"].map((h) => ({
    start: "2024-02-28T" + h + ":00:00",
  }));
  const story = { publishedAt: "2024-02-28T07:02:00Z", status: "SIGNAL" };
  assert.deepEqual(
    markers(
      points.slice(2),
      [story],
      true,
      (i) => i,
      (i) => i,
      points,
    ),
    [],
  );
});
test("weekend story survives if the following session is the left edge", () => {
  const story = { publishedAt: "2024-03-02T09:00:00Z", status: "SIGNAL" };
  assert.equal(
    markers(
      days.slice(3),
      [story],
      false,
      (i) => i,
      (i) => i,
      days,
    )[0].i,
    0,
  );
});

import { articleRow } from "../public/stories.js";
test("separates model relevance from market returns and escapes headlines", () => {
  const story = {
    id: "a",
    source: "ЦБ",
    title: "<img src=x>",
    publishedAt: "2024-12-20T10:30:00Z",
    url: "https://www.cbr.ru",
    category: "MACRO",
    status: "SIGNAL",
    change: 7.08,
    scores: {
      SBER: 100,
      YDEX: 100,
      T: 100,
      RAGR: 100,
      PLZL: 100,
      MTSS: 100,
      GAZP: 100,
    },
    model: "local",
    tone: "neutral",
  };
  const html = articleRow(story, "SBER");
  assert.equal(html.includes("<img"), false);
  assert.match(html, /одинаковый балл/);
  assert.equal(html.match(/<meter /g).length, 7);
  assert.match(html, /7,08%/);
  assert.match(html, /100\/100/);
  const below = articleRow(
    {
      ...story,
      status: "BELOW",
      change: 2,
      scores: { ...story.scores, YDEX: 10 },
    },
    "YDEX",
  );
  assert.match(below, /Связь с YDEX/);
  assert.doesNotMatch(below, /data-time|одинаковый балл/);
});
