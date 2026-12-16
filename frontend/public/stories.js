import { assessment, date, escape, icon, percent, tone } from "./ui.js";

const labels = {
  CAPITAL: "Акции",
  DEAL: "Сделка",
  EXPANSION: "Развитие",
  DIVIDEND: "Дивиденды",
  RISK: "Риски",
  RESULTS: "Результаты",
  MACRO: "Макроэкономика",
  OTHER: "Компания",
};

export function articleRow(a, ticker, allowJump = true) {
  const when = date(a.publishedAt, {
    day: "numeric",
    month: "short",
    year: "numeric",
    hour: "2-digit",
    minute: "2-digit",
  });
  const action = a.saved ? "Убрать из сохранённых" : "Сохранить новость";
  const change =
    a.change == null
      ? a.status === "PENDING"
        ? "Идёт расчёт"
        : "Нет данных"
      : percent(a.change);
  const source = escape(a.source.split(" · ")[0]);
  const time = a.publishedAt;
  const hint = a.peakAt
    ? "Максимальное отклонение · " + date(a.peakAt, { day: "numeric", month: "short", hour: "2-digit", minute: "2-digit" }) + " мск"
    : a.status === "PENDING" ? "Ждём 120 полных минут со сделками после публикации" : "";
  const text = `<span class="${tone(a.change)}" title="${escape(hint)}">${change}</span>`;
  return `<article data-story="${a.id}">
 <div class="meta"><time>${when}</time> <button class="icon save" data-id="${a.id}" title="${action}" aria-label="${action}" aria-pressed="${a.saved}">${icon("bookmark", 17, a.saved)}</button></div>
 <a href="${escape(a.url)}" class="title" rel="noopener noreferrer" target="_blank">${escape(a.title)} ${icon("external", 14)}</a>
 <div class="details"><span>${source}</span><span class="category">${labels[a.category] ?? labels.OTHER}</span>
 <span class="reaction">${text}${allowJump && a.status === "SIGNAL" ? `<button class="jump" data-time="${time}" title="Показать новость на графике" aria-label="Показать новость на графике">${icon("chart", 17)}</button>` : ""}</span></div>
 ${analysis(a, ticker)}
 </article>`;
}

function analysis(a, ticker) {
  if (!a.scores) return '<div class="awaiting">ИИ · анализ в очереди</div>';
  const entries = Object.entries(a.scores).sort((a, b) => b[1] - a[1]);
  const equal = entries.every(([, score]) => score === a.scores[ticker]);
  const subject = equal ? "Все 7 акций" : "Связь с " + ticker;
  return `<details class="insight">
  <summary>ИИ · ${assessment(a.tone)} <span>${escape(subject)} <b>${a.scores[ticker]}/100</b></span></summary>
  ${equal ? "<p>Модель дала одинаковый балл всем компаниям. По этой оценке нельзя определить, какая акция чувствительнее к новости.</p>" : ""}
  <div class="scores">${entries.map(([key, score]) => `<div><b>${escape(key)}</b><meter min="0" max="100" value="${score}"></meter>${score}</div>`).join("")}</div>
  <small>${escape(a.model)} · ${a.origin === "MODEL" ? "Связь нашла модель" : "Прямое упоминание"}</small></details>`;
}
