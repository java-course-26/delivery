// Сайт службы доставки. Страница сама ничего не считает: каждая кнопка просит Simulator.java
// вызвать методы проекта, а панель справа показывает, чьи функции сработали.
const $ = (s, root = document) => root.querySelector(s);
const esc = (s) => String(s).replace(/[&<>"]/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;' }[c]));
const rub = (s) => esc(String(s).replace(',00', ''));               // 550,00 ₽ → 550 ₽
const many = (n, one, few, lots) => { const a = n % 10, b = n % 100; return n + ' ' + (a === 1 && b !== 11 ? one : a >= 2 && a <= 4 && (b < 12 || b > 14) ? few : lots); };
const hhmm = (m) => String(Math.floor(m / 60) % 24).padStart(2, '0') + ':' + String(m % 60).padStart(2, '0');
const wait = (m) => m >= 60 ? Math.floor(m / 60) + ' ч' + (m % 60 ? ' ' + m % 60 + ' мин' : '') : m + ' мин';
const calm = matchMedia('(prefers-reduced-motion: reduce)').matches;

// ники с GitHub
const COLORS = { 'shurupovmot-dotcom': '#ff8fa8', 'Valeriia177': '#ffa66b', 'nikaragya': '#c4a5ff', 'SmRegina': '#74cdf0', 'ILT-dev': '#f3d05e', 'Maks-man79': '#86dc97', 'bluora111': '#ff9ade', 'Poceluy-Vsadnicu': '#9db4ff', 'taysheg-k': '#c3cfc9' };
const TEACHER = 'taysheg-k';
const color = (who) => COLORS[who] || '#c3cfc9';
const ava = (who) => `<span class="ava" style="--c:${color(who)}" aria-hidden="true">${who.slice(0, 2)}</span>`;

let V = null;                         // что сейчас в городе: ответ Simulator.java
let functions = [], used = new Set();
let groups = [], only = null, fresh = false;
let route = [''], R = null, found = -1, price = null;
let rides = {}, day = 0;             // курьеры в пути: номер заказа → где сейчас; day меняется при сбросе
let panel = innerWidth > 1100;
try { const p = localStorage.getItem('panel'); if (p) panel = p === '1'; } catch (e) { /* хранилище закрыто */ }

// ==================== Связь с Java ====================
async function api(action, title, params = {}, quiet = false) {
  let r;
  try {
    r = await (await fetch('/api/' + action, { method: 'POST', body: new URLSearchParams(params) })).json();
  } catch (e) {
    toast('Сайт не отвечает. Проверьте, что Simulator запущен в IntelliJ, и обновите страницу', true);
    return { failed: true, log: [] };
  }
  V = r.view;
  used = new Set(r.used);
  if (r.log.length && title) { groups.unshift({ title, log: r.log }); groups.length = Math.min(groups.length, 60); fresh = true; }
  if (r.errorType) {
    const at = [...r.log].reverse().find((c) => c.error !== undefined);
    r.at = at;
    if (r.own) toast(r.error, true, `Сработала проверка: ${r.errorType}${at ? ` из ${fname(at)}, автор ${at.author}` : ''}`);
    else if (!quiet) showCrash(r, at || r.log[r.log.length - 1]);
  } else if (r.error) toast(r.error, true);
  else if (r.message) toast(r.message);
  drawTape();
  return r;
}
let toastTimer = 0, toastAt = 0;
const POPOVER = 'popover' in HTMLElement.prototype;       // в старых браузерах сообщение просто показываем и прячем
const hideToast = () => { const t = $('#toast'); if (!POPOVER) t.hidden = true; else if (t.matches(':popover-open')) t.hidePopover(); };
function toast(text, bad = false, tech = '') {
  const t = $('#toast');
  clearTimeout(toastTimer);
  hideToast();
  if (!text) return;
  t.className = 'toast' + (bad ? ' bad' : '');
  t.innerHTML = esc(text) + (tech && (panel || route[0] === 'debug') ? `<small>${esc(tech)}</small>` : '');
  if (POPOVER) t.showPopover(); else t.hidden = false;
  toastAt = Date.now();
  toastTimer = setTimeout(hideToast, bad ? 6500 : 4000);
}

// ==================== Окно неожиданной ошибки ====================
const CRASH = 'Кажется, случилась ошибка, которую код не обработал';
const HINTS = {
  ArrayIndexOutOfBoundsException: 'Код обратился к элементу массива, которого нет.', StringIndexOutOfBoundsException: 'Код обратился к символу строки, которого нет.',
  NullPointerException: 'Код обратился к объекту, а там null.', NumberFormatException: 'Код превращал в число текст, в котором не число.',
  ArithmeticException: 'Код разделил на ноль.', NegativeArraySizeException: 'Код создавал массив отрицательной длины.', StackOverflowError: 'Функция без конца вызывала саму себя.',
};
function showCrash(r, call) {
  const w = r.where, box = $('#crash');
  // исключения в самих функциях не было: сайт споткнулся о то, что одна из них вернула, скорее всего null
  const odd = !w && !(call && call.error !== undefined);
  if (odd) call = [...r.log].reverse().find((c) => c.result === 'null' && !c.isVoid);
  const id = w && w.id || call && call.id;
  box.innerHTML = `<div class="dialog-head"><h2>${CRASH}</h2><button class="iconbtn" data-do="close" aria-label="Закрыть">${Art.icon.close}</button></div>
  <p>${odd ? 'Функции отработали, но сайт не смог использовать то, что вернула одна из них.' + (call ? ' Похоже, дело в этой: она вернула null.' : ' Посмотрите последние вызовы в панели.') : (HINTS[r.errorType] || 'Исключение прилетело не из проверки, а само по себе.') + ' Обычная программа на этом месте остановилась бы.'}</p>
  <dl class="crash-facts">${call ? `<dt>Вызывали</dt><dd><code>${esc(fname(call))}(${esc(cut(call.argsShort, 160))})</code></dd>` : ''}${w ? `<dt>Сломалось</dt><dd>${esc(w.file)}, строка ${w.line}</dd>` : ''}${w && w.author || call ? `<dt>Автор</dt><dd>${esc(w && w.author || call.author)}</dd>` : ''}<dt>Ответ Java</dt><dd><code>${esc(r.errorType)}${r.error && r.error !== 'null' ? ': ' + esc(r.error) : ''}</code></dd></dl>
  <div class="row">${id ? `<button class="cta" data-fn="${esc(id)}">Посмотреть код</button>` : ''}<button class="soft" data-do="close">Закрыть</button></div>`;
  hideToast();
  if (!box.open) box.showModal();
}

// ==================== Панель вызовов ====================
const fname = (c) => c.name === 'new' ? 'new ' + c.cls : c.cls + '.' + c.name;
const short = (id) => { const i = id.indexOf('.'), cls = id.slice(0, i), rest = id.slice(i + 1); return rest.startsWith('new(') ? 'new ' + cls + rest.slice(3) : cls + '.' + rest; };
const bare = (id) => short(id).replace(/\(.*/, '');
const cut = (s, n) => s.length > n ? s.slice(0, n) + '…' : s;
const authorOf = (id) => (functions.find((x) => x.id === id) || {}).author || '';
// c.inner — что сработало внутри на самом деле, см. SimTrace.java
const inside = (c) => c.inner && c.inner.length ? `<span class="inside">внутри: ${[...new Map(c.inner.map((id) => [bare(id), id])).values()].map((id) => `<b style="--c:${color(authorOf(id))}">${esc(bare(id))}</b>`).join(', ')}</span>` : '';
function drawTape() {
  document.body.classList.toggle('with-tape', panel);
  $('#tape').hidden = !panel;
  $('#pill').hidden = panel;
  const last = groups.length && groups[0].log[groups[0].log.length - 1];
  $('#pill').innerHTML = `${Art.icon.code}<span>${last ? `<b>${esc(fname(last))}</b> ${esc(last.author)}` : 'Показать код'}</span>`;
  $('#pill').setAttribute('aria-label', 'Показать, какие функции сработали');
  if (!panel) return;
  const shown = groups.map((g, gi) => {
    const calls = [];
    g.log.forEach((c, i) => {
      if (only && c.author !== only && !(c.inner || []).some((id) => authorOf(id) === only)) return;
      const same = calls.find((x) => x.c.id === c.id && c.error === undefined && x.c.error === undefined);
      if (same) same.n++; else calls.push({ c, i, n: 1 });
    });
    if (!calls.length) return '';
    return `<section class="group"><h3>${esc(g.title)}</h3>${calls.map(({ c, i, n }) => {
      const val = c.error !== undefined ? `${esc(c.errorType)}: ${esc(c.error)}` : c.isVoid ? 'готово' : esc(cut(c.resultShort, 90));
      return `<button class="call${c.error !== undefined ? ' err' : ''}" data-call="${gi},${i}" style="--c:${color(c.author)}"><span class="sig"><b>${esc(fname(c))}</b>(${esc(cut(c.argsShort, 90))})${n > 1 ? ` <i>× ${n}</i>` : ''}</span><span class="res"><span class="who">${esc(c.author)}</span><span class="val">${val}</span></span>${inside(c)}${c.console ? `<span class="out">${esc(c.console.trim())}</span>` : ''}</button>`;
    }).join('')}</section>`;
  }).join('');
  $('#paper').innerHTML = shown || `<p class="none">${only ? 'Функции этого автора пока не вызывались. Весь список — в отладке, раздел «Все функции».' : 'Нажмите что-нибудь на сайте.'}</p>`;
  if (fresh) $('#paper').scrollTop = 0;
  fresh = false;
  $('#people').className = only ? 'some' : '';
  $('#people').innerHTML = Object.keys(COLORS).map((p) => `<button data-only="${p}" aria-pressed="${only === p}" title="${p}" aria-label="${p}">${ava(p)}</button>`).join('');
}

// ==================== Карта ====================
const city = Art.city();
const go = (x, y) => `translate(${Art.px(x)} ${Art.py(y)})`;
const street = (pts) => pts.flatMap((p, i) => i === 0 ? [p] : [{ x: p.x, y: pts[i - 1].y }, p]);   // по улицам, не напрямик
const path = (pts) => 'M' + street(pts).map((p) => Art.px(p.x) + ' ' + Art.py(p.y)).join('L');
const label = (x, y, text) => `<text class="name" x="${Art.px(x)}" y="${Art.py(y)}">${esc(text)}</text>`;
function mapSvg({ from = -1, home = V.client, couriers = false, rider = null, way = '', stops = '', picked = [] }) {
  const h = V.now / 60, dark = h < 5 || h >= 22 ? 1 : h < 8 ? (8 - h) / 3 : h >= 18 ? (h - 18) / 4 : 0;
  return `<svg class="map" viewBox="0 0 ${Art.SIZE} ${Art.SIZE}" role="img" aria-label="Карта города">${city.base}<rect class="night" width="${Art.SIZE}" height="${Art.SIZE}" opacity="${(dark * .6).toFixed(2)}"/><g class="lights" opacity="${dark.toFixed(2)}">${city.lights}</g><g class="axis">${city.axis}</g>
  ${way ? `<path class="way-bg" d="${way}"/><path class="way" d="${way}"/>` : ''}<circle class="cursor" r="8" cx="-50" cy="-50"/>
  ${V.restaurants.map((r) => `<g class="pin" data-shop="${r.id}" transform="${go(r.x, r.y)}">${Art.shopPin(r.id, V.status[r.id].open, r.id === from)}</g>`).join('')}
  ${couriers ? V.couriers.map((c, i) => `<g class="pin${c.busy ? ' busy' : ''}" data-man="${i}" transform="${go(c.x, c.y)}">${picked.includes(i) ? '<ellipse class="ring" cy="10" rx="24" ry="8"/>' : ''}${Art.courier}</g>`).join('') : ''}
  ${stops}${home ? `<g transform="${go(home.x, home.y)}">${Art.home}</g>` : ''}${rider ? `<g id="rider" transform="${go(rider.x, rider.y)}">${Art.courier}</g>` : ''}
  <g pointer-events="none">${V.restaurants.map((r) => label(r.x, r.y - .82, r.name)).join('')}${couriers ? V.couriers.map((c) => label(c.x, c.y - .62, c.name)).join('') : ''}</g></svg>`;
}
function spot(e, m) {
  const b = m.getBoundingClientRect(), k = Art.SIZE / b.width, lim = (v) => Math.max(-1, Math.min(11, v));
  return [lim(Math.round(((e.clientX - b.left) * k - Art.PAD) / Art.C) - 1), lim(11 - Math.round(((e.clientY - b.top) * k - Art.PAD) / Art.C))];
}
document.addEventListener('mousemove', (e) => {
  const m = e.target.closest && e.target.closest('.pick .map');
  if (!m) return;
  const [x, y] = spot(e, m), c = $('.cursor', m);
  c.setAttribute('cx', Art.px(x)); c.setAttribute('cy', Art.py(y));
});

// ==================== Куски страницы ====================
const meal = () => { const h = V.now / 60; return h < 5 ? 'Ночной перекус' : h < 11 ? 'Завтрак' : h < 16 ? 'Обед' : h < 23 ? 'Ужин' : 'Ночной перекус'; };
const stars = (id) => { const q = V.ratings[id]; return `<span class="rate">${Art.star()}${(Math.round(q.rating * 10) / 10).toFixed(1).replace('.', ',')}</span>`; };
const ship = (id) => { const r = V.reach[id]; return r.far ? 'Не довезём: ' + r.km + ' км' : `Доставка ${rub(r.cost)}, ${r.km} км`; };
const cost = (d) => `<span class="cost">${d.id === V.deal.dish ? `<s>${rub(V.deal.old)}</s> ` : ''}${rub(d.price)}${V.promoPrice[d.id] ? `<small>с ${esc(V.promo)} ${rub(V.promoPrice[d.id])}</small>` : ''}</span>`;
const dealTag = (id) => id === V.deal.dish ? `<span class="tag deal">Скидка дня −${V.deal.percent}%</span>` : '';
const count = (id) => { const c = V.cart.find((x) => x.id === id); return c ? c.count : 0; };
const cartCount = () => V.cart.reduce((a, c) => a + c.count, 0);
const stepper = (id, name) => `<span class="stepper"><button data-set="${id},${count(id) - 1}" aria-label="Меньше: ${esc(name)}">${Art.icon.minus}</button><b>${count(id)}</b><button data-set="${id},${count(id) + 1}" aria-label="Больше: ${esc(name)}">${Art.icon.plus}</button></span>`;
const rateRow = (id) => `<div class="stars" role="group" aria-label="Ваша оценка">${[1, 2, 3, 4, 5].map((n) => `<button data-star="${id},${n}" aria-label="Оценка ${n}" aria-pressed="${V.mine[id] === n}">${Art.star(n <= V.mine[id])}</button>`).join('')}</div>`;
const rateBox = (id, ask) => `<div class="ask"><span>${V.mine[id] ? 'Ваша оценка' : ask}</span>${rateRow(id)}${V.mine[id] ? `<button class="link" data-star="${id},0">Убрать</button>` : ''}</div>`;

function drawHead() {
  const n = cartCount(), at = (p) => route[0] === p ? ' aria-current="page"' : '', going = V.history.filter((t) => !t.delivered).length;
  $('#head').className = 'head';
  $('#head').innerHTML = `<a class="logo" href="#">уже едет</a>
  <button class="addr" data-do="address">${Art.icon.pin}<span><small>Куда везти</small>Адрес (${V.client.x}, ${V.client.y})</span></button>
  <form class="search" id="findForm" role="search">${Art.icon.search}<input type="search" id="dishName" list="dishes" placeholder="Борщ, пицца, моти" aria-label="Найти блюдо" autocomplete="off"><datalist id="dishes">${[...new Set(V.catalog.map((d) => d.name))].map((d) => `<option>${esc(d)}</option>`).join('')}</datalist></form>
  <nav><a class="nav" href="#orders"${at('orders')}>${Art.icon.list}<span>Заказы</span>${going ? `<b class="dot" title="Сейчас в пути">${going}</b>` : ''}</a><a class="nav quiet" href="#debug">${Art.icon.code}<span>Отладка</span></a>
  <a class="basket${n ? ' full' : ''}" href="#cart"${at('cart')} aria-label="Корзина${n ? ', ' + many(n, 'порция', 'порции', 'порций') : ''}">${n ? Art.photo(V.main) : Art.icon.bag}<span>${V.quote ? rub(V.quote.total || V.quote.sum) : 'Корзина'}</span></a></nav>`;
}
function drawFoot() {
  $('#foot').className = 'foot';
  $('#foot').innerHTML = `<p class="logo">уже едет</p><p>Учебный проект java-course-26. Всё, что считает этот сайт, считают функции написанные ${Object.keys(COLORS).filter((a) => a !== TEACHER).join(', ')}.</p><p><a href="#debug">Отладка, не для клиентов</a><button class="link" data-do="reset">Начать день заново</button></p>`;
}

// ---------- Загруженность: Analytics.countByHour, Analytics.peakHour и Couriers.freeCount ----------
function load() {
  const by = V.load.byHour, max = Math.max(...by, 1), hour = Math.floor(V.now / 60) % 24, n = by[hour];
  const [mood, title, text] = !n ? ['calm', 'Сейчас тихо', 'В этот час почти не заказывают.'] : n === max ? ['peak', 'Сейчас час пик', 'В этот час заказывают чаще всего.']
    : n * 2 >= max ? ['busy', 'Сейчас оживлённо', 'Заказов много, но бывает и больше.'] : ['calm', 'Сейчас спокойно', 'Заказов немного.'];
  return { by, max, hour, mood, title, text, tops: by.map((x, h) => x === max ? h : -1).filter((h) => h >= 0) };
}
const freeText = () => !V.freeCount ? 'Все курьеры сейчас заняты' : (V.freeCount % 10 === 1 && V.freeCount % 100 !== 11 ? 'Свободен ' : 'Свободны ') + many(V.freeCount, 'курьер', 'курьера', 'курьеров') + ' из ' + V.couriers.length;
function loadBlock() {
  const l = load(), rest = l.tops.filter((h) => h !== l.hour);
  return `<section class="block load"><div><h2>${l.title}</h2><p>${l.text}${rest.length ? ` ${l.mood === 'peak' ? 'Столько же заказов' : 'Больше всего заказов'} в ${rest.map((h) => h + ':00').join(' и в ')}.` : ''}</p>
    <div class="fleet" aria-hidden="true">${V.couriers.map((c) => `<img src="img/courier.webp" alt="" class="${c.busy ? 'away' : ''}" title="${esc(c.name)}: ${c.busy ? 'на заказе' : 'на месте'}">`).join('')}</div><p class="free">${freeText()}</p></div>
    <figure><figcaption>Когда заказывают</figcaption><div class="hours" role="img" aria-label="Заказы по часам. Больше всего в ${l.tops.map((h) => h + ':00').join(', ')}">${l.by.map((n, h) => `<div class="${h === l.hour ? 'now ' + l.mood : ''}" title="${h}:00–${h + 1}:00, ${many(n, 'заказ', 'заказа', 'заказов')}"><i style="height:${n / l.max * 100}%"></i><span>${h === l.hour ? 'сейчас' : h % 3 || Math.abs(h - l.hour) < 3 ? '' : h}</span></div>`).join('')}</div></figure></section>`;
}

function dealBlock() {
  const d = V.catalog[V.deal.dish], r = V.restaurants[d.restaurant];
  return `<section class="block daily" style="--t:${Art.shops[r.id].tint}"><div><h2>Скидка дня −${V.deal.percent}%</h2><p><strong>${esc(d.name)}</strong> в «${esc(r.name)}»</p><p class="daily-cost"><s>${rub(V.deal.old)}</s> ${rub(d.price)}</p><button class="cta" data-want="${d.id}">Посмотреть в меню</button></div>${Art.photo(d.id)}</section>`;
}

const PAGES = {};
// ---------- Главная ----------
PAGES[''] = () => {
  const kop = (d) => !price || (d.kop >= price[0] * 100 && d.kop <= price[1] * 100);
  const cards = V.restaurants.map((r) => {
    const s = V.status[r.id], art = Art.shops[r.id];
    return `<a class="shop${s.open ? '' : ' shut'}" href="#r/${r.id}"><span class="cover" style="--t:${art.tint}">${Art.photo(art.dishes[0], 'main')}${Art.photo(art.dishes[1], 'side')}${s.open ? '' : `<b class="closed-tag">Откроется через ${wait(s.wait)}</b>`}</span><span class="shop-text"><strong>${esc(r.name)}</strong>${stars(r.id)}<span class="dim${V.reach[r.id].far ? ' bad' : ''}">${ship(r.id)}</span></span></a>`;
  }).join('');
  const promos = V.promos.map((p, i) => `<button class="ticket t${i}" data-code="${p.code}"${p.spent ? ' disabled' : ''}>${Art.photo([2, 9, 5, 15][i])}<b>−${p.percent ? p.value + '%' : p.value / 100 + '\u00a0₽'}</b><span>${p.spent ? 'уже использован' : [p.rule, p.min ? 'от ' + p.min / 100 + '\u00a0₽' : ''].filter(Boolean).join(' ') || 'на любой заказ'}</span><code>${p.code}</code></button>`).join('');
  const filters = [[null, 'Всё'], [[0, 200], 'до 200 ₽'], [[200, 350], '200–350 ₽'], [[350, 1000], 'от 350 ₽']];
  return `<section class="hero"><div class="hero-text"><h1>${meal()} уже едет</h1><p>Сейчас ${V.clock}, ${V.openCount ? 'открыто ' + many(V.openCount, 'ресторан', 'ресторана', 'ресторанов') : 'все рестораны закрыты'}. От 1500\u00a0₽ везём бесплатно.</p>
    <p class="pulse ${load().mood}"><i></i>${load().title}. ${freeText()}</p>
    <div class="when"><button class="field" data-do="address">${Art.icon.pin}<span><small>Куда</small>Адрес (${V.client.x}, ${V.client.y})</span></button><label class="field">${Art.icon.clock}<span><small>Который час</small><output id="clock">${V.clock}</output></span><input type="range" id="now" min="0" max="1430" step="10" value="${V.now}"></label></div></div>
    <img class="rider" src="img/courier.webp" alt="Курьер на скутере с жёлтым коробом" width="1200" height="1000"></section>
  <section class="block"><h2>Рестораны</h2><div class="shops">${cards}</div></section>
  ${loadBlock()}
  ${dealBlock()}
  <section class="block"><h2>Промокоды</h2><div class="tickets">${promos}</div></section>
  <section class="block"><div class="line"><h2>Чего хочется?</h2><div class="chips">${filters.map(([f, t]) => `<button class="chip" data-price="${f || ''}" aria-pressed="${String(f || '') === String(price || '')}">${t}</button>`).join('')}</div></div>
    <div class="menu five">${V.catalog.filter(kop).map((d) => `<button class="dish" data-want="${d.id}"><span class="pic">${Art.photo(d.id)}${dealTag(d.id)}</span><strong>${esc(d.name)}</strong><span class="dim">${esc(V.restaurants[d.restaurant].name)}</span>${cost(d)}</button>`).join('')}</div></section>`;
};
// ---------- Ресторан ----------
PAGES.r = () => {
  const r = V.restaurants[V.selected], s = V.status[r.id], art = Art.shops[r.id];
  const open = r.open === 0 && r.close === 1440 ? 'Круглосуточно' : hhmm(r.open) + '–' + hhmm(r.close);
  const f = (x) => (Math.round(x * 10) / 10).toString().replace('.', ',');
  return `<a class="back" href="#">${Art.icon.back}Все рестораны</a>
  <section class="banner" style="--t:${art.tint}"><div><h1>${esc(r.name)}</h1><p class="facts">${stars(r.id)}<span>${open}</span><span>${ship(r.id)}</span><span>Заказ от ${rub(r.minOrder)}</span></p>${s.open ? '' : `<p class="shut-line">Сейчас закрыто. Откроется через ${wait(s.wait)}</p>`}</div><div class="banner-pics">${art.dishes.map((d) => Art.photo(d)).join('')}</div></section>
  <div class="two-col"><div><h2>Меню</h2><div class="menu">${V.menu.map((d) => `<article class="dish${d.id === found ? ' found' : ''}"><button class="pic" data-dish="${d.id}" aria-label="Добавить: ${esc(d.name)}">${Art.photo(d.id)}${d.cheapest ? '<span class="tag">Дешевле всего</span>' : dealTag(d.id)}</button><strong>${esc(d.name)}</strong><span class="dim">${d.drink ? 'Напиток' : 'Готовят ' + d.cook + ' мин'}</span><span class="buy">${cost(d)}${count(d.id) ? stepper(d.id, d.name) : `<button class="add" data-dish="${d.id}" aria-label="Добавить в корзину: ${esc(d.name)}">${Art.icon.plus}</button>`}</span></article>`).join('')}</div>
  ${R && R.id === r.id ? `<section class="reviews"><h2>Отзывы</h2><div class="rev-grid"><div class="big-rate"><b>${f(R.average)}</b><span>${many(R.count, 'отзыв', 'отзыва', 'отзывов')}</span></div><div class="bars">${[5, 4, 3, 2, 1].map((n) => `<span>${n}</span><i><u style="width:${R.histogram[n - 1] / Math.max(R.count, 1) * 100}%"></u></i><span>${R.histogram[n - 1]}</span>`).join('')}</div><ul class="moods"><li>${Art.face('good')}<b>${R.positive}</b> понравилось</li><li>${Art.face('ok')}<b>${R.count - R.positive - R.negative}</b> нормально</li><li>${Art.face('bad')}<b>${R.negative}</b> не понравилось</li></ul></div>
  ${rateBox(r.id, 'Уже пробовали? Поставьте оценку')}<p class="dim">Медиана оценок ${f(R.median)}. У ресторана может быть одна ваша оценка, её можно поменять.</p></section>` : ''}</div>
  ${cartBox()}</div>`;
};
const cartItems = (big) => `<ul class="items${big ? ' big' : ''}">${V.cart.map((c) => `<li>${Art.photo(c.id)}<span><strong>${esc(c.name)}</strong>${big ? `<span class="dim">${rub(V.catalog[c.id].price)} за порцию</span>` : rub(c.total)}</span>${stepper(c.id, c.name)}${big ? `<b>${rub(c.total)}</b><button class="iconbtn" data-set="${c.id},0" aria-label="Убрать: ${esc(c.name)}">${Art.icon.close}</button>` : ''}</li>`).join('')}</ul>`;
function cartSum() {
  const q = V.quote, r = V.restaurants[V.cartRestaurant];
  return `<form class="promo" id="promoForm"><input type="text" id="code" placeholder="Промокод" aria-label="Промокод" autocomplete="off" value="${esc(V.promo)}"><button class="soft">Применить</button></form><button class="link" data-do="best">Подобрать самый выгодный</button>${q.promoNote ? `<p class="bad">${rub(q.promoNote)}</p>` : ''}${q.promoHint ? `<p class="hint" role="status">${rub(q.promoHint)}</p>` : ''}
  <dl><dt>Блюда</dt><dd>${rub(q.sum)}</dd>${q.saved ? `<dt class="dim">Скидка дня уже в цене</dt><dd class="good">${rub(q.saved)}</dd>` : ''}${q.discount ? `<dt>Скидка ${esc(V.promo)}</dt><dd class="good">−${rub(q.discount)}</dd>` : ''}<dt>Доставка, ${q.distance} км</dt><dd>${q.far ? '<span class="bad">далеко</span>' : rub(q.delivery)}</dd></dl>
  ${q.far ? '<p class="bad">Дальше 10 км не доставляем. <button class="link" data-do="address">Выбрать другой адрес</button></p>' : `<p class="dim">${q.left ? 'До бесплатной доставки ' + rub(q.left) : 'Доставка бесплатная'}</p>`}${q.enough ? '' : `<p class="bad">Здесь заказывают от ${rub(r.minOrder)}</p>`}
  ${V.freeCount ? '' : '<p class="bad">Все курьеры заняты. Заказать можно, когда кто-нибудь освободится.</p>'}
  <button class="cta" data-do="place"${q.far ? ' disabled' : ''}><span>Заказать</span><b>${rub(q.total) || '—'}</b></button>${q.far ? '' : `<p class="eta">Привезём в ${esc(q.eta)} по адресу <button class="link" data-do="address">(${V.client.x}, ${V.client.y})</button></p>`}`;
}
// корзина рядом с меню ресторана
function cartBox() {
  if (!V.quote) return `<aside class="cart"><h2>Корзина</h2><div class="nothing">${Art.photo(Art.shops[V.selected].dishes[2])}<p>Пока пусто. Нажмите плюс у блюда.</p></div></aside>`;
  const r = V.restaurants[V.cartRestaurant];
  return `<aside class="cart"><h2><a href="#cart">Корзина</a></h2>${r.id !== V.selected ? `<p class="dim">Из ресторана <a href="#r/${r.id}">${esc(r.name)}</a></p>` : ''}${cartItems()}${cartSum()}</aside>`;
}
// ---------- Корзина ----------
PAGES.cart = () => {
  if (!V.quote) return `<section class="blank">${Art.photo(4)}<h1>В корзине пусто</h1><p>Добавьте блюда из меню любого ресторана.</p><a class="cta" href="#">Выбрать ресторан</a></section>`;
  const r = V.restaurants[V.cartRestaurant], more = V.catalog.filter((d) => d.restaurant === r.id && !count(d.id));
  return `<h1>Корзина</h1><p class="dim from">${many(V.different, 'блюдо', 'блюда', 'блюд')} из ресторана <a href="#r/${r.id}">${esc(r.name)}</a>, всего ${many(cartCount(), 'порция', 'порции', 'порций')}</p>
  <div class="two-col"><div>${cartItems(true)}<p class="under"><button class="link" data-do="details">Подробнее о заказе</button><button class="link" data-do="clear">Очистить корзину</button></p>
  ${more.length ? `<section class="block"><h2>Добавить ещё</h2><div class="menu">${more.map((d) => `<article class="dish"><button class="pic" data-dish="${d.id}" aria-label="Добавить: ${esc(d.name)}">${Art.photo(d.id)}</button><strong>${esc(d.name)}</strong><span class="buy">${cost(d)}<button class="add" data-dish="${d.id}" aria-label="Добавить в корзину: ${esc(d.name)}">${Art.icon.plus}</button></span></article>`).join('')}</div></section>` : ''}</div>
  <aside class="cart"><h2>Итого</h2>${cartSum()}</aside></div>`;
};
// ---------- Заказы ----------
const STEPS = ['Заказ принят', 'Курьер едет в ресторан', 'Ресторан готовит', 'Курьер едет к вам', 'Доставлен'], DONE = 4;
// сколько длятся этапы на экране, в миллисекундах
const PACE = { accept: 2000, cook: 5000, start: 700, km: 750 };
const pause = (ms) => new Promise((ok) => setTimeout(ok, calm ? ms / 2 : ms));
const stepOf = (t) => t.delivered ? DONE : rides[t.no] ? rides[t.no].step : 0;
const what = (t) => t.items.map((c) => c.name + (c.count > 1 ? ' × ' + c.count : '')).join(', ');
const orderCard = (t) => `<li class="order${t.delivered ? '' : ' going'}"><div class="order-pics">${t.items.slice(0, 3).map((c) => Art.photo(c.id)).join('')}</div>
  <div class="order-text"><p class="state">${t.delivered ? 'Доставлен в ' + esc(t.eta) : STEPS[stepOf(t)] + ', будет в ' + esc(t.eta)}</p><h2>${esc(t.restaurantName)}</h2><p>${esc(what(t))}</p><p class="dim">Заказ № ${t.no}, оформлен в ${esc(t.clock)}. Курьер ${esc(t.name)}</p></div>
  <div class="order-side"><b>${rub(t.total)}</b><a class="${t.delivered ? 'soft' : 'cta'}" href="#orders/${t.no}">${t.delivered ? 'Подробнее' : 'Следить'}</a><button class="soft" data-again="${t.no}">Повторить</button></div></li>`;
PAGES.orders = () => {
  if (!V.history.length) return `<section class="blank">${Art.photo(9)}<h1>Заказов пока нет</h1><p>Здесь будут все заказы за день, с курьером на карте.</p><a class="cta" href="#">Выбрать ресторан</a></section>`;
  const t = V.history.find((x) => x.no === +route[1]);
  if (!t) return `<h1>Заказы</h1><p class="dim from">Сегодня ${many(V.history.length, 'заказ', 'заказа', 'заказов')}</p><ul class="orders">${V.history.map(orderCard).join('')}</ul>`;
  const step = stepOf(t), now = rides[t.no];
  return `<a class="back" href="#orders">${Art.icon.back}Все заказы</a>
  <div class="track"><section class="status"><p class="dim">Заказ № ${t.no}, ${esc(t.restaurantName)}</p><h1>${step === DONE ? 'Приятного аппетита!' : 'Привезём в ' + esc(t.eta)}</h1><p>${step === DONE ? 'Доставили в ' + esc(t.eta) + '. ' : ''}Курьер ${esc(t.name)}: из свободных был ближе всех к ресторану, ${t.km} км</p>
    <ol>${STEPS.map((n, i) => `<li class="${i < step || step === DONE ? 'done' : i === step ? 'now' : ''}">${i < step || step === DONE ? Art.icon.check : '<i></i>'}${n}</li>`).join('')}</ol>
    ${step === DONE ? rateBox(t.restaurantId, 'Как вам «' + esc(t.restaurantName) + '»?') : ''}
    <ul class="bill">${t.items.map((c) => `<li><span>${esc(c.name)}${c.count > 1 ? ' × ' + c.count : ''}</span>${rub(c.total)}</li>`).join('')}<li><span>Доставка</span>${rub(t.quote.delivery)}</li>${t.quote.discount ? `<li><span>Скидка ${esc(t.promo)}</span>−${rub(t.quote.discount)}</li>` : ''}<li><b>Итого</b><b>${rub(t.total)}</b></li></ul>
    <button class="soft" data-again="${t.no}">Повторить заказ</button></section>
    <div class="map-wrap">${mapSvg({ from: t.restaurantId, home: t.client, rider: step === DONE ? { x: t.client.x + (t.client.x > 9 ? -.8 : .8), y: t.client.y } : now ? now.at : t.from, way: path([t.from, t.restaurant, t.client]) })}</div></div>`;
};
async function place() {
  const r = await api('order/place', 'Оформить заказ');
  if (!r.data) return draw();
  ride(V.history[0]);
  location.hash = 'orders/' + V.history[0].no;
}
// перерисовать страницу, если человек сейчас ничего не вводит
const refresh = () => { if (!document.activeElement.matches('input,textarea,select') && !$('dialog[open]')) draw(); };
async function ride(t) {
  const today = day, me = rides[t.no] = { step: 0, at: t.from };
  await pause(PACE.accept);
  for (const [n, a, b] of [[1, t.from, t.restaurant], [3, t.restaurant, t.client]]) {
    if (today !== day) return;
    if (n === 3) {
      me.step = 2;
      if (route[0] === 'orders') refresh();
      await pause(PACE.cook);
      if (today !== day) return;
    }
    me.step = n;
    if (route[0] === 'orders') refresh();
    await leg(t.no, me, street([a, b]).filter((p, i, all) => !i || p.x !== all[i - 1].x || p.y !== all[i - 1].y));
  }
  if (today !== day) return;
  await api('order/delivered', 'Заказ № ' + t.no + ' доставлен', { no: t.no });
  delete rides[t.no];
  if (route.join('/') !== 'orders/' + t.no) toast('Заказ № ' + t.no + ' доставлен');
  refresh();
}
function leg(no, me, pts) {
  const len = pts.slice(1).map((p, i) => Math.abs(p.x - pts[i].x) + Math.abs(p.y - pts[i].y)), all = len.reduce((a, b) => a + b, 0);
  if (calm || !all) return new Promise((ok) => setTimeout(ok, 700));
  const time = PACE.start + all * PACE.km;
  return new Promise((ok) => {
    const t0 = performance.now(), timer = setInterval(() => {
      const now = performance.now(), g = route[0] === 'orders' && +route[1] === no && $('#rider');
      let d = Math.min(1, (now - t0) / time) * all, i = 0;
      while (i < len.length - 1 && d > len[i]) d -= len[i++];
      const k = Math.min(1, d / len[i]), a = pts[i], b = pts[i + 1];
      me.at = { x: a.x + (b.x - a.x) * k, y: a.y + (b.y - a.y) * k };
      if (g) g.setAttribute('transform', go(me.at.x, me.at.y) + (b.x < a.x ? ' scale(-1 1)' : ''));
      if (now - t0 >= time) { clearInterval(timer); ok(); }
    }, 16);
  });
}

// ---------- Адрес ----------
function drawAddress() {
  $('#address').innerHTML = `<div class="dialog-head"><h2>Куда везти?</h2><button class="iconbtn" data-do="close" aria-label="Закрыть">${Art.icon.close}</button></div><div class="pick">${mapSvg({ from: V.cartRestaurant })}</div>
  <form class="row" id="addrForm"><label>x <input type="number" id="cx" value="${V.client.x}"></label><label>y <input type="number" id="cy" value="${V.client.y}"></label><button class="soft">Найти</button><button type="button" class="cta" data-do="close">Готово</button></form><p class="dim">Щёлкните по карте или введите координаты от 0 до 10.</p>`;
}
async function setClient(x, y) { await api('order/client', `Адрес (${x}, ${y})`, { x, y }); drawAddress(); draw(); }

// ==================== Карточка функции ====================
let D = null;
async function openFn(id, call) {
  const r = await fetch('/api/fn/info', { method: 'POST', body: new URLSearchParams({ id }) }).then((x) => x.json()).catch(() => null);
  if (!r || !r.data) return toast('Не получилось открыть функцию', true);
  D = { ...r.data, call };
  drawDrawer();
  if (!$('#drawer').open) $('#drawer').showModal();
  $('#drawer').scrollTop = 0;
}
function paint(code) {
  return code.split(/(\/\*[\s\S]*?\*\/|\/\/[^\n]*|"(?:\\.|[^"\\\n])*"|'(?:\\.|[^'\\])')/).map((p, i) => i % 2 ? `<span class="${p[0] === '/' ? 'cm' : 's'}">${esc(p)}</span>`
    : esc(p).replace(/\b(public|private|static|final|int|long|double|boolean|void|return|if|else|for|while|break|continue|new|null|true|false|throw|try|catch|this|class)\b|\b(\d+(?:\.\d+)?)\b/g, (m, k) => `<span class="${k ? 'k' : 'n'}">${m}</span>`)).join('');
}
function answerBox(c) {
  if (!c) return '';
  if (c.error !== undefined) return `<div class="answer bad-box"><b>${c.own ? 'Сработала проверка: ' : CRASH + ': '}${esc(c.errorType)}</b>${c.own ? '' : (HINTS[c.errorType] || '') + '\n'}${esc(c.error)}${c.console ? '\n\n' + esc(c.console.trim()) : ''}</div>`;
  return `<div class="answer"><b>${c.isVoid ? 'Выполнилась, ничего не возвращает' : 'Вернула'}</b>${c.isVoid ? (c.after ? 'после вызова: ' + esc(c.after) : '') : esc(c.result)}${c.console ? '\n\nВ консоли:\n' + esc(c.console.trim()) : ''}</div>`;
}
function drawDrawer() {
  const c = D.call;
  $('#drawer').innerHTML = `<div class="dialog-head">${ava(D.author)}<div><h2>${esc(short(D.id))}</h2><p class="dim">${esc(D.author)}, ${esc(D.file)}, строка ${D.line}</p></div><button class="iconbtn" data-do="close" aria-label="Закрыть">${Art.icon.close}</button></div>
  ${c ? `<p>${c.target ? 'Объект: ' + esc(c.target) + '<br>' : ''}${c.args ? 'Аргументы: ' + esc(c.args) : 'Без аргументов'}</p>${answerBox(c)}` : ''}<pre tabindex="0">${paint(D.code || 'Код не нашёлся')}</pre>
  ${D.inner.length ? `<p>Внутри вызывает: ${D.inner.map((n) => { const f = functions.find((x) => x.id.startsWith(n + '(')); return f ? `<button class="link" data-fn="${esc(f.id)}">${esc(bare(f.id))}</button> (${esc(f.author)})` : esc(n); }).join(', ')}</p>` : ''}
  <form id="runForm"><h3>Вызвать самостоятельно</h3>${D.fields.map((f, i) => `<label class="arg"><span><code>${esc(f.type)} ${esc(f.name)}</code><small>${esc(f.hint)}</small></span>${/^все, кто/.test(f.hint) ? '<span>подставится из симулятора</span>' : f.type === 'String[]' ? `<textarea name="a${i}" spellcheck="false">${esc(f.value)}</textarea>` : `<input type="text" name="a${i}" value="${esc(f.value)}" autocomplete="off" spellcheck="false">`}</label>`).join('') || '<p>Аргументов нет.</p>'}<button class="cta">Вызвать</button></form><div id="out" role="status"></div>`;
}
async function runFn(form) {
  const p = { id: D.id };
  D.fields.forEach((f, i) => { const el = form.elements['a' + i]; f.value = el ? el.value : ''; p['a' + i] = f.value; });
  const r = await api('fn/run', 'Вызвать самостоятельно: ' + bare(D.id), p, true);
  if (r.failed) return;
  toast('');
  const c = [...r.log].reverse().find((x) => x.id === D.id);
  $('#out').innerHTML = c ? answerBox(c) : `<div class="answer bad-box"><b>Не дошло до вызова</b>${esc(r.error || '')}</div>`;
  $('#out').scrollIntoView({ block: 'nearest' });
  if (route[0] === 'debug') draw();
}

// ==================== Общее ====================
const keyOf = (el) => { if (!el || !el.closest || !el.closest('#page,#head')) return null; if (el.id) return '#' + el.id; for (const a of el.attributes) if (a.name.startsWith('data-')) return `[${a.name}="${a.value}"]`; return null; };
function draw() {
  const debug = route[0] === 'debug', key = keyOf(document.activeElement);
  $('#site').classList.toggle('debug', debug);
  if (debug) Debug.head(); else drawHead();
  $('#page').innerHTML = debug ? Debug.page(route[1] || '') : (PAGES[route[0]] || PAGES[''])();
  if (debug) $('#foot').innerHTML = $('#foot').className = ''; else drawFoot();
  document.title = debug ? 'Отладка — Уже едет' : route[0] === 'r' ? V.restaurants[V.selected].name + ' — Уже едет' : route[0] === 'cart' ? 'Корзина — Уже едет' : route[0] === 'orders' ? 'Заказы — Уже едет' : 'Уже едет — доставка еды';
  drawTape();
  const el = key && $(key);
  if (el) el.focus({ preventScroll: true });
}
async function openRoute() {
  const next = location.hash.slice(1).split('/'), moved = next.join() !== route.join();
  route = next;
  if (moved && Date.now() - toastAt > 800) toast('');
  if (route[0] === 'r') {
    const id = Math.max(0, Math.min(4, +route[1] || 0)), name = V.restaurants[id].name;
    if (found < 0 || V.selected !== id) await api('order/restaurant', 'Открыть «' + name + '»', { id });
    const r = await api('reviews', 'Отзывы: «' + name + '»', { id });
    R = r.data || null;
  } else found = -1;
  if (route[0] === 'debug') await Debug.open(route[1] || '');
  draw();
  if (moved) scrollTo(0, 0);
}
addEventListener('hashchange', openRoute);
const showPanel = (on) => { panel = on; try { localStorage.setItem('panel', on ? '1' : '0'); } catch (e) { /* хранилище закрыто */ } drawTape(); };

const DO = {
  show: () => { showPanel(true); $('#paper').focus(); }, hide: () => { showPanel(false); $('#pill').focus(); },
  address: () => { drawAddress(); $('#address').showModal(); },
  close: (b) => b.closest('dialog').close(),
  best: async () => { await api('order/best', 'Подобрать промокод'); draw(); },
  clear: async () => { await api('order/clear', 'Очистить корзину'); draw(); },
  place,
  details: async () => { const r = await api('order/details', 'Подробнее о заказе'), d = r.data; if (d) toast(`${many(d.different, 'разное блюдо', 'разных блюда', 'разных блюд')}, самое дорогое — ${d.expensive}. Если готовить порции одного блюда по очереди, дольше всего займёт ${d.cook} мин`); },
  reset: async () => { groups = []; rides = {}; day++; found = -1; price = null; Debug.reset(); await api('reset', 'Начать день заново'); toast('Все заказы и отзывы сброшены'); location.hash = ''; if (route[0] === '') draw(); scrollTo(0, 0); },
};
document.addEventListener('click', async (e) => {
  const m = e.target.closest('.pick .map'), pin = e.target.closest('.pick [data-shop], .pick [data-man]');
  if (m) return m.closest('#address') ? setClient(...spot(e, m)) : Debug.map(e, m, pin);
  if (e.target.tagName === 'DIALOG') { const b = e.target.getBoundingClientRect(); if (e.clientX < b.left || e.clientX > b.right || e.clientY < b.top || e.clientY > b.bottom) e.target.close(); return; }
  const b = e.target.closest('button');
  if (!b || b.disabled) return;
  const d = b.dataset;
  if (d.fn) { if ($('#crash').open) $('#crash').close(); return openFn(d.fn); }
  if (d.call) { const [g, i] = d.call.split(',').map(Number); return openFn(groups[g].log[i].id, groups[g].log[i]); }
  if (d.only) { only = only === d.only ? null : d.only; return drawTape(); }
  if (d.do === 'show' || d.do === 'hide' || d.do === 'close') return DO[d.do](b);
  if (d.do) return DO[d.do](b);
  if (d.dish) { const id = +d.dish, x = V.catalog[id]; await api('order/add', 'Добавить: ' + x.name, { dish: id, count: 1 }); return draw(); }
  if (d.set) { const [id, n] = d.set.split(',').map(Number); await api('order/set', `${V.catalog[id].name}: ${n ? many(n, 'порция', 'порции', 'порций') : 'убрать'}`, { dish: id, count: n }); return draw(); }
  if (d.want) { found = +d.want; const x = V.catalog[found]; if (V.selected !== x.restaurant) await api('order/restaurant', 'Открыть «' + V.restaurants[x.restaurant].name + '»', { id: x.restaurant }); location.hash = 'r/' + x.restaurant; return; }
  if (d.price !== undefined) { price = d.price ? d.price.split(',').map(Number) : null; if (price) await api('order/range', 'Блюда ' + b.textContent, { min: price[0], max: price[1] }); return draw(); }
  if (d.code) { await api('order/promo', 'Промокод ' + d.code, { code: d.code }); return draw(); }
  if (d.star) {
    const [id, n] = d.star.split(',').map(Number), name = V.restaurants[id].name;
    const x = n ? await api('reviews/add', `Оценка ${n}: «${name}»`, { id, stars: n }) : await api('reviews/remove', `Убрать оценку: «${name}»`, { id });
    if (x.data) { R = x.data; toast(n ? 'Спасибо за оценку!' : 'Оценка убрана'); }
    return draw();
  }
  if (d.again) { const r = await api('order/again', 'Повторить заказ № ' + d.again, { no: d.again }); if (!r.errorType && V.cart.length) location.hash = 'cart'; return draw(); }
  Debug.click(b);
});
document.addEventListener('submit', async (e) => {
  e.preventDefault();
  const v = (id) => $('#' + id).value, id = e.target.id;
  if (id === 'runForm') return runFn(e.target);
  if (id === 'findForm') { const r = await api('order/find', 'Найти: ' + v('dishName'), { name: v('dishName').trim() }); if (!r.data) return; found = r.data.dish; const to = 'r/' + V.selected; return location.hash === '#' + to ? openRoute() : void (location.hash = to); }
  if (id === 'promoForm') { await api('order/promo', 'Промокод ' + v('code'), { code: v('code') }); return draw(); }
  if (id === 'addrForm') return setClient(v('cx'), v('cy'));
  Debug.submit(id, v);
});
document.addEventListener('input', (e) => { if (e.target.id === 'now') $('#clock').textContent = hhmm(+e.target.value); else Debug.input(e.target); });
document.addEventListener('change', async (e) => { if (e.target.id === 'now') { await api('time', 'Который час: ' + hhmm(+e.target.value), { now: e.target.value }); draw(); } });

(async () => {
  hideToast();
  $('#tape .iconbtn').innerHTML = Art.icon.close;
  const r = await api('start', 'Открыть сайт');
  if (r.failed) return;
  if (!r.data) {
    $('#page').innerHTML = '<section class="blank"><h1>Сайт не открылся</h1><p>Одна из функций сломалась на запуске. Её название есть в окне с ошибкой и в панели вызовов. Исправьте функцию и перезапустите Simulator.</p></section>';
    return;
  }
  functions = r.data.functions;
  V.history.filter((t) => !t.delivered).forEach(ride);      // после обновления страницы курьеры едут дальше
  await openRoute();
})();
