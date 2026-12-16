import { $, date, fmt, icon, logo, percent, spark, tone } from "./ui.js";
import { prices, recentPrices, events, locate } from "./charts.js";
import { reports } from "./reports.js";
import { articleRow } from "./stories.js";

let companies = [],
  active = location.hash.slice(1) || "SBER",
  filter = "ALL",
  signals = [],
  articles = [];
let revision = 0,
  newsRevision = 0,
  timer,
  noticeTimer;
const dialog = $("#dialog");

async function api(path, method = "GET") {
  const response = await fetch("/api/" + path, {
    method,
    signal: AbortSignal.timeout(39000),
  });
  if (!response.ok) throw Error(String(response.status));
  if (response.status !== 204) return response.json();
}
function notify(text) {
  const box = $("#notice");
  box.textContent = text;
  box.hidden = false;
  clearTimeout(noticeTimer);
  noticeTimer = setTimeout(() => {
    box.hidden = true;
  }, 5500);
}
function tick() {
  $("#clock").textContent =
    date(Date.now(), { hour: "2-digit", minute: "2-digit" }) + " МСК";
}
function theme(value) {
  document.documentElement.dataset.theme = value;
  $("#theme").innerHTML = icon(value === "dark" ? "sun" : "moon");
  localStorage.setItem("theme", value);
}
theme(localStorage.getItem("theme") || "dark");
$("#theme").onclick = () =>
  theme(document.documentElement.dataset.theme === "dark" ? "light" : "dark");
tick();
setInterval(tick, 15000);
for (const button of document.querySelectorAll("[data-icon]")) {
  button.insertAdjacentHTML("afterbegin", icon(button.dataset.icon));
}

function renderCompanies() {
  const quote = companies.find((q) => q.ticker === active);
  if (!quote) return;
  const position = $("#companies").scrollLeft;
  $("#companies").innerHTML = companies
    .map((q) => {
      const change = q.previous ? (q.close / q.previous - 1) * 100 : null;
      return `<button class="quote" data-symbol="${q.ticker}" aria-pressed="${active === q.ticker}">
    ${logo(q.ticker)}
    <span class="label"><b>${q.name}</b><small class="${tone(change)}">${change == null ? "—" : percent(change)}</small></span>
    <span class="${tone(change)}">${spark(q.history)}</span>
    </button>`;
    })
    .join("");
  $("#companies").scrollLeft = position;
  const { ticker, name, close, previous } = quote;
  document.title = name + " · News Tracker";
  $("#company").innerHTML =
    `${logo(ticker)}<div><h1>${name}</h1><small><b>${ticker}</b> <time>${quote.date ? "· " + date(quote.date) : ""}</time></small></div>`;
  const delta = close - previous;
  $("#price").innerHTML =
    close == null
      ? "—"
      : `<strong>${fmt(close)} ₽</strong>${previous ? `<small class="${tone(delta)}">${delta > 0 ? "+" : ""}${fmt(delta)} ₽ <span>${percent((100 * delta) / previous)}</span></small>` : ""}`;
}

let group = null,
  hasMore = false,
  previousMarkup;
function renderNews() {
  $("#group").hidden = !group;
  $("#filter").hidden = Boolean(group);
  for (const btn of $("#filter").children)
    btn.setAttribute("aria-pressed", btn.dataset.value === filter);
  const rows = group ? signals.filter((a) => group.has(a.id)) : articles;
  const list = $("#articles");
  $("#total").textContent = rows.length + (hasMore && !group ? "+" : "");
  const focused = document.activeElement.closest("[data-story]")?.dataset.story;
  const selected = list.querySelector(".active")?.dataset.story;
  const markup = rows.length
    ? rows.map((a) => articleRow(a, active)).join("") +
      (hasMore && !group ? '<button id="more">Загрузить ещё</button>' : "")
    : `<div class="empty">Нет публикаций${filter === "ALL" ? "" : '<button id="all">Все новости</button>'}</div>`;
  if (previousMarkup !== markup || !list.querySelector("article")) {
    const focusClass = document.activeElement.classList.contains("save")
      ? ".save"
      : document.activeElement.classList.contains("jump")
        ? ".jump"
        : ".title";
    const expanded = new Set(
      [...list.querySelectorAll("details[open]")].map(
        (d) => d.closest("[data-story]").dataset.story,
      ),
    );
    list.innerHTML = markup;
    for (const item of list.querySelectorAll("article details"))
      item.open = expanded.has(item.closest("article").dataset.story);
    previousMarkup = markup;
    if (selected)
      list.querySelector(`[data-story="${selected}"]`)?.classList.add("active");
    if (focused)
      list
        .querySelector(`[data-story="${focused}"] ${focusClass}`)
        ?.focus({ preventScroll: true });
  }
}
$("#group button").onclick = () => {
  group = null;
  renderNews();
  $("#articles").scrollTop = 0;
};
$("#chart").addEventListener("click", (e) => {
  const btn = e.target.closest("[data-event]");
  if (!btn) return;
  const ids = btn.dataset.event.split(",");
  group = new Set(ids);
  renderNews();
  const id = ids[0];
  const row = document.querySelector(`#articles [data-story="${id}"]`);
  if (!row) return;
  if ($("#chart-card").classList.contains("full")) $("#expand").click();
  document
    .querySelectorAll("article.active")
    .forEach((a) => a.classList.remove("active"));
  row.classList.add("active");
  const detail = row.querySelector("details");
  if (detail && ids.length === 1) detail.open = true;
  row.querySelector(".title").focus({ preventScroll: true });
  if (matchMedia("(max-width:850px)").matches)
    $(".stories").scrollIntoView({ block: "start", behavior: "smooth" });
  else row.scrollIntoView({ block: "nearest", behavior: "smooth" });
});
async function page(ticker, filter, before) {
  return api(
    `companies/${ticker}/news?filter=${filter}${before ? "&before=" + before : ""}`,
  );
}
async function loadSignals(ticker, version) {
  const list = [];
  let data;
  do {
    data = await page(ticker, "SIGNAL", list.at(-1)?.id);
    if (version !== revision) return;
    list.push(...data);
  } while (data.length === 250);
  signals = list;
  events(signals);
  if (group) renderNews();
}
async function loadNews(more = false) {
  const request = ++newsRevision;
  const fresh = more ? [...articles] : [];
  const desired = more ? fresh.length + 250 : Math.max(250, articles.length);
  do {
    const data = await page(active, filter, fresh.at(-1)?.id);
    if (request !== newsRevision) return;
    fresh.push(...data);
    hasMore = data.length === 250;
  } while (hasMore && fresh.length < desired);
  articles = fresh;
  renderNews();
}
async function switchFilter(next) {
  filter = next;
  articles = [];
  group = null;
  $("#group").hidden = true;
  $("#filter").hidden = false;
  $("#total").textContent = "";

  for (const btn of $("#filter").children)
    btn.setAttribute("aria-pressed", btn.dataset.value === filter);
  $("#articles").innerHTML = '<div class="empty">Загрузка…</div>';
  try {
    await loadNews();
  } catch {
    $("#articles").innerHTML =
      '<div class="empty">Новости временно недоступны</div>';
  }
}
$("#filter").onclick = (e) => {
  if (e.target.dataset.value) switchFilter(e.target.dataset.value);
};
$("#articles").onclick = (e) => {
  if (e.target.id === "more") {
    e.target.disabled = true;
    loadNews(true).catch(() => {
      e.target.disabled = false;
      notify("Не удалось загрузить страницу");
    });
    return;
  }
  if (e.target.id === "all") switchFilter("ALL");
  const jump = e.target.closest("[data-time]");
  if (jump) {
    document
      .querySelectorAll("article.active")
      .forEach((a) => a.classList.remove("active"));
    jump.closest("article").classList.add("active");
    if (!locate(jump.dataset.time)) notify("За эту дату пока нет цены");
  }
};
$("#companies").onclick = (e) => {
  const button = e.target.closest("button");
  if (!button || active === button.dataset.symbol) return;
  group = null;
  active = button.dataset.symbol;
  history.replaceState(null, "", "#" + active);
  renderCompanies();
  articles = [];
  ++newsRevision;
  signals = [];
  events([]);
  $("#total").textContent = "";
  document
    .querySelector('[data-symbol="' + active + '"]')
    .scrollIntoView({ inline: "nearest", block: "nearest" });
  reports(null);
  prices([], []);
  $("#articles").innerHTML = "";
  $("#group").hidden = true;
  $("#filter").hidden = false;
  refresh(true);
};

async function refresh(changed = false) {
  const version = ++revision;
  clearTimeout(timer);
  let delay = 60000;
  try {
    if (!companies.length || !changed) {
      const result = await api("companies");
      if (version !== revision) return;
      companies = result;
      if (!companies.some((q) => q.ticker === active)) active = "SBER";
      renderCompanies();
    }
    const path = "companies/" + active;
    const tasks = [
      api(path + "/candles").then((data) => {
        if (version !== revision) return;
        prices(data);
        if (!data.length) delay = 10000;
      }),
      api(path + "/intraday").then((data) => {
        if (version === revision) recentPrices(data);
      }),
      loadNews(),
      loadSignals(active, version),
      api(path + "/reports").then((data) => {
        if (version === revision) reports(data);
      }),
    ];
    await Promise.all(tasks);
    if (companies.some((q) => !q.close)) delay = 12000;
  } catch {
    if (version === revision) {
      delay = 8000;
      notify("Связь с сервером прервалась. Повторяем запрос…");
    }
  } finally {
    if (version === revision) timer = setTimeout(() => refresh(), delay);
  }
}

function show(title, body) {
  $("#dialog h2").textContent = title;
  $("#dialog-body").innerHTML = body;
  if (!dialog.open) dialog.showModal();
}
async function saved() {
  show("Сохранённые новости", "<p>Загрузка…</p>");
  try {
    const groups = await Promise.all(
      companies.map(async (company) => {
        const items = await api(
          `companies/${company.ticker}/news?filter=SAVED`,
        );
        return items.length
          ? `<p>${company.name} · ${company.ticker}</p>` +
              items
                .map((article) => articleRow(article, company.ticker, false))
                .join("")
          : "";
      }),
    );
    if (dialog.open)
      $("#dialog-body").innerHTML =
        groups.join("") ||
        "<p>Нажмите на закладку под новостью, чтобы вернуться к ней позже.</p>";
  } catch {
    $("#dialog-body").textContent = "Не удалось загрузить сохранённые новости.";
  }
}
$("#saved").onclick = saved;
document.addEventListener("click", async (e) => {
  const btn = e.target.closest("button[data-id]");
  if (!btn) return;
  const id = btn.dataset.id,
    remove = btn.getAttribute("aria-pressed") === "true";
  btn.disabled = true;
  try {
    await api("bookmarks/" + id, remove ? "DELETE" : "PUT");
    for (const row of [...articles, ...signals])
      if (row.id === id) row.saved = !remove;
    renderNews();
    if (dialog.open) await saved();
    else
      notify(remove ? "Новость удалена из сохранённых" : "Новость сохранена");
  } catch {
    btn.disabled = false;
    notify("Не удалось изменить закладку");
  }
});
$("#info").onclick = () =>
  show(
    "Движение цены после новости",
    "<p>Для точки нужно движение цены от 5%. Первый запрос цен — через два часа после публикации или позже. Ждём 120 закрытых минут со сделками. Вечером расчёт может перейти на следующую сессию. Зелёная точка означает рост, красная — снижение. Число объединяет соседние события. Синий маркер означает, что в группе есть и рост, и падение.</p><p>Сравниваем закрытие полной минуты до публикации с последующими максимумами и минимумами. Знак показывает самое большое по модулю отклонение. На линии точка привязана к дате публикации или ближайшим следующим торгам. Нажмите её, чтобы открыть новости.</p><p>Модель оценивает связь заголовка с каждой акцией по шкале от 0 до 100 и общий тон новости. В ленту также попадают прямые упоминания. «Бизнес» включает сделки, изменения капитала и расширение. Оценка модели может быть ошибочной. Совпадение по времени не доказывает причину движения цены.</p>",
  );
$("#dialog button").onclick = () => dialog.close();
$("#expand").onclick = () => {
  const full = $("#chart-card").classList.toggle("full");
  $("#expand").innerHTML = icon(full ? "close" : "expand");
  $("#expand").setAttribute(
    "aria-label",
    full ? "Свернуть график" : "Развернуть график",
  );
};
document.onkeydown = (e) => {
  if (e.key === "Escape" && $("#chart-card").classList.contains("full"))
    $("#expand").click();
};
refresh(true);
