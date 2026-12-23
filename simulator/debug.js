// Отладка: служебные экраны, которых клиент не видит.
const Debug = (() => {
  const TABS = [['disp', 'Курьеры'], ['analytics', 'Аналитика'], ['break', 'Проверка на прочность'], ['lab', 'Медленно и быстро'], ['all', 'Все функции']];
  let A = null, L = null, man = -1, second = -1, stops = [], way = null, share = null, tested = {};
  let pair = 'delivery', labN = 20000;
  const reset = () => { A = L = way = share = null; man = second = -1; stops = []; tested = {}; };

  function head() {
    $('#head').className = 'debug-head';
    $('#head').innerHTML = `<div><strong>Отладка</strong><span>не для клиентов</span><a href="#">Вернуться на сайт</a></div><nav aria-label="Разделы отладки">${TABS.map(([k, n]) => `<a href="#debug/${k}"${k === (route[1] || 'disp') ? ' aria-current="page"' : ''}>${n}</a>`).join('')}</nav>`;
  }
  async function open(t) { if (t === 'analytics') { const r = await api('analytics', 'Открыть аналитику'); if (r.data) A = r.data; } }

  // ---------- Курьеры ----------
  const S = {};
  S.disp = () => {
    const m = V.couriers[man], from = V.restaurants[V.selected];
    const dots = stops.map((p, i) => `<g class="stop" transform="${go(p.x, p.y)}"><circle r="12"/><text y="5">${way ? way.order.indexOf(i) + 1 : i + 1}</text></g>`).join('');
    return `<div class="disp"><div class="pick">${mapSvg({ from: V.selected, home: false, couriers: true, stops: dots, picked: [man, second], way: way ? path([from, ...way.order.map((i) => stops[i])]) : '' })}<p class="dim">Щелчок по карте добавляет адрес маршрута, по курьеру — выбирает его, по ресторану — ищет ближайшего курьера.</p></div>
    <div><h1>Курьеры</h1><p>Свободны ${V.freeCount} из ${V.couriers.length}. Самая маленькая разница в числе заказов: ${V.gap}</p>
    <div class="row"><button class="soft" data-act="least">Кто меньше всех загружен</button><button class="soft" data-act="near">Кто ближе к «${esc(from.name)}»</button></div>
    <div class="team">${V.couriers.map((c, i) => `<button data-pick="${i}" aria-pressed="${i === man || i === second}"><strong>${esc(c.name)}</strong><span>${many(c.orders, 'заказ', 'заказа', 'заказов')}, ${rub(c.earned)}</span><em class="${c.busy ? 'bad' : 'good'}">${c.busy ? 'на заказе' : 'на месте'}</em></button>`).join('')}</div>
    ${m ? `<div class="row"><strong>${esc(m.name)}</strong><button class="soft" data-act="take">Выдать заказ</button>${m.busy ? '<button class="soft" data-act="free">Заказ доставлен</button>' : ''}<button class="soft" data-act="compare"${second < 0 ? ' disabled' : ''}>${second < 0 ? 'Сравнить: выберите второго' : 'Сравнить: ' + esc(V.couriers[second].name)}</button></div>` : ''}
    <h2>Маршрут от «${esc(from.name)}»</h2><p>${stops.length ? 'Адресов: ' + stops.length + '.' : 'Отметьте адреса на карте. Если их ровно 4, найдём и самый короткий путь.'}${way ? ` Длина ${way.length} км.${way.best !== undefined ? ` Самый короткий — ${way.best} км${way.best < way.length ? ', жадный путь длиннее' : ', жадный путь не хуже'}.` : ''}` : ''}</p>
    <div class="row"><button class="soft" data-act="route"${stops.length ? '' : ' disabled'}>Построить маршрут</button><button class="link" data-act="noStops">Убрать адреса</button></div>
    <h2>Раздать заказы утренней смене</h2><form class="row" id="shareForm"><label>Заказов <input type="number" id="k" min="0" max="500" value="5"></label><button class="soft">Раздать</button></form>${share ? `<p>${share.map((n, i) => `${esc(V.couriers[i].name)}: <strong>${n}</strong>`).join(', ')}</p>` : ''}
    <h2>Новый курьер</h2><form class="row" id="newForm"><input type="text" id="nn" placeholder="Имя" aria-label="Имя" size="10"><label>x <input type="number" id="nx" value="4"></label><label>y <input type="number" id="ny" value="7"></label><button class="soft">Принять</button></form></div></div>`;
  };
  function map(e, m, pin) {
    if (pin && pin.dataset.shop) return nearest(+pin.dataset.shop);
    if (pin) return pick(+pin.dataset.man);
    const [x, y] = spot(e, m);
    if (x < 0 || y < 0 || x > 10 || y > 10) return toast('Это уже за городом. Адреса — от 0 до 10', true);
    const at = stops.findIndex((p) => p.x === x && p.y === y);
    way = null;
    if (at >= 0) stops.splice(at, 1); else if (stops.length < 9) stops.push({ x, y });
    draw();
  }
  function pick(i) { if (man === i) { man = second; second = -1; } else if (second === i) second = -1; else if (man < 0) man = i; else second = i; draw(); }
  async function nearest(id) { const r = await api('disp/nearest', 'Ближайший курьер к «' + V.restaurants[id].name + '»', { id }); if (r.data) { man = r.data.courier; second = -1; } way = null; draw(); }
  const ACT = {
    least: async () => { const r = await api('disp/least', 'Кто меньше всех загружен'); if (r.data) { man = r.data.courier; second = -1; } },
    near: () => nearest(V.selected),
    take: () => api('disp/take', 'Выдать заказ: ' + V.couriers[man].name, { courier: man }),
    free: () => api('disp/free', 'Заказ доставлен: ' + V.couriers[man].name, { courier: man }),
    compare: () => api('disp/compare', 'Сравнить курьеров', { a: man, b: second }),
    route: async () => { const r = await api('disp/route', 'Построить маршрут', { id: V.selected, stops: stops.map((p) => p.x + ',' + p.y).join(';') }); if (r.data) way = r.data; },
    noStops: () => { stops = []; way = null; },
    run: async () => { const b = $('[data-act=run]'); b.disabled = true; b.textContent = 'Считаю…'; const r = await api('lab', 'Сравнить: ' + PAIRS[pair][0].toLowerCase(), { pair, n: labN }); if (r.data) L = r.data; },
    tests: async () => { for (const i of TESTS.keys()) await test(i, true); toast('Проверено: ' + many(TESTS.length, 'случай', 'случая', 'случаев')); },
  };

  // ---------- Аналитика ----------
  S.analytics = () => {
    if (!A) return '';
    const max = Math.max(...A.byHour, 1), top = A.byHour.map((n, h) => n === max ? h : -1).filter((h) => h >= 0);      // часов пик может быть несколько
    const big = Math.max(...A.byRestaurant.map((r) => r.sum), 1), W = 960, bw = W / 24;
    return `<h1>День в цифрах</h1><dl class="numbers">${[['Выручка', rub(A.revenue)], ['Заказов', A.count], top.length > 1 ? ['Часы пик', top.map((h) => h + ':00').join(', ')] : ['Час пик', A.peak + ':00'], ['Заказов от 1000 ₽', A.big], ['Заказов вечером, 18–22 ч', A.evening], ['Заказали не один раз', A.repeat + ' чел.']].map(([a, b]) => `<div><dt>${a}</dt><dd>${b}</dd></div>`).join('')}</dl>
    <h2>Заказы по часам</h2><svg class="chart" viewBox="0 0 ${W} 250" role="img" aria-label="Заказы по часам">${A.byHour.map((n, h) => { const t = n / max * 190, x = h * bw; return `<rect x="${x + 4}" y="${218 - t}" width="${bw - 8}" height="${Math.max(t, 2)}" rx="3" fill="${h === A.peak || top.includes(h) ? '#d8391c' : n ? '#0f5b41' : '#cfd9d2'}"/>${n ? `<text x="${x + bw / 2}" y="${210 - t}">${n}</text>` : ''}<text x="${x + bw / 2}" y="240">${h}</text>`; }).join('')}</svg>
    ${top.length > 1 ? `<p class="dim">Заказов поровну, поэтому выделены все часы пик. Функция Analytics.peakHour возвращает один из них: ${A.peak}.</p>` : ''}
    <div class="halves"><div><h2>Выручка ресторанов</h2><div class="bars wide">${A.byRestaurant.map((r, i) => `<span>${esc(r.name)}</span><i><u style="width:${r.sum / big * 100}%;background:${Art.shops[i].dot}"></u></i><span>${rub(r.text)}</span>`).join('')}</div><p class="dim">По утренним данным: средний чек ${rub(A.average)}, выручка ресторана с лучшим рейтингом ${rub(A.best)}</p></div>
    <div><h2>Записать заказ</h2><form class="row" id="recForm"><label>Час <input type="number" id="rh" value="19"></label><label>Сумма, коп. <input type="number" id="rt" value="120000" style="width:112px"></label><label>Клиент <input type="number" id="rc" value="3"></label><label>Ресторан <select id="rr">${V.restaurants.map((r) => `<option value="${r.id}">${esc(r.name)}</option>`).join('')}</select></label><button class="soft">Записать</button></form></div></div>`;
  };

  // ---------- Проверка на прочность ----------
  const hire = (name, x, y, orders) => ({ name, x, y, orders });
  const TESTS = [
    ['Положить 0 порций', 'order/add', () => ({ dish: V.menu[0].id, count: 0 })],
    ['Адрес (12, 3)', 'order/client', { x: 12, y: 3 }],
    ['Промокод bad!', 'order/promo', { code: 'bad!' }],
    ['Промокод FREE100, которого нет', 'order/promo', { code: 'FREE100' }],
    ['Блюдо «Суп»', 'order/find', { name: 'Суп' }],
    ['Выдать заказ занятому курьеру', 'disp/take', () => ({ courier: Math.max(0, V.couriers.findIndex((c) => c.busy)) })],
    ['Курьер без имени', 'disp/new', hire('', 4, 7, 0)],
    ['Курьер в точке (15, 2)', 'disp/new', hire('Гость', 15, 2, 0)],
    ['Курьер, у которого −3 заказа', 'disp/new', hire('Гость', 4, 7, -3)],
    ['Заказ в 25 часов', 'analytics/add', { hour: 25, total: 50000, client: 1, restaurant: 1 }],
    ['Заказ на 0 рублей', 'analytics/add', { hour: 12, total: 0, client: 1, restaurant: 1 }],
    ['Клиент с номером −1', 'analytics/add', { hour: 12, total: 50000, client: -1, restaurant: 1 }],
    ['Отзыв на 7 звёзд', 'reviews/add', { id: 1, stars: 7 }],
    ['Отзыв на 0 звёзд', 'reviews/add', { id: 1, stars: 0 }],
  ];
  async function test(i, quiet) { const [t, a, p] = TESTS[i]; const r = await api(a, t, typeof p === 'function' ? p() : p, quiet); if (!r.failed) tested[i] = r; }
  S.break = () => `<h1>Проверка на прочность</h1><p>Кнопки специально передают в функции неправильные данные. Хорошая функция не пропускает их дальше.</p><div class="row"><button class="cta" data-act="tests">Проверить всё</button></div>
    <table><thead><tr><th>Что делаем</th><th>Что ответил код</th><th>Автор</th></tr></thead><tbody>${TESTS.map(([t], i) => { const r = tested[i]; return `<tr><td><button class="soft" data-test="${i}">${t}</button></td><td>${!r ? '<span class="dim">ещё не проверяли</span>' : r.errorType ? `<strong class="${r.own ? 'good' : 'bad'}">${esc(r.error)}</strong><small>${r.own ? 'сработала проверка' : 'код не обработал ошибку'}: ${esc(r.errorType)}</small>` : `${esc(r.message || r.error || 'Приняли без ошибки')}<small>без исключения</small>`}</td><td>${r && r.at ? `${ava(r.at.author)} ${esc(r.at.author)}` : ''}</td></tr>`; }).join('')}</tbody></table>`;

  // ---------- Медленно и быстро ----------
  const PAIRS = { cart: ['Разные блюда в корзине', 'Valeriia177'], delivery: ['Самые далёкие точки', 'SmRegina'], couriers: ['Разница загрузки', 'Maks-man79'], reviews: ['Медиана оценок', 'bluora111'], analytics: ['Повторные клиенты', 'Poceluy-Vsadnicu'] };
  S.lab = () => {
    let out = `<h1>Медленно и быстро</h1><p>Две версии одной функции на одинаковых случайных данных.</p><div class="chips">${Object.entries(PAIRS).map(([k, v]) => `<button class="chip" data-pair="${k}" aria-pressed="${k === pair}">${v[0]}, ${v[1]}</button>`).join('')}</div>
    <div class="row"><label>Элементов <input type="range" id="n" min="1000" max="20000" step="1000" value="${labN}"></label><output id="nOut">${labN}</output><button class="cta" data-act="run">Сравнить</button></div>`;
    if (!L) return out;
    const W = 960, max = Math.max(...L.rows.map((r) => r.slow), .001), end = L.rows[L.rows.length - 1], X = (n) => 70 + n / end.n * (W - 310), Y = (t) => 290 - t / max * 250;
    const line = (k) => 'M' + X(0) + ' ' + Y(0) + L.rows.map((r) => 'L' + X(r.n) + ' ' + Y(r[k])).join(''), f = (t) => (t >= 10 ? Math.round(t) : t.toFixed(1).replace('.', ',')) + ' мс', gap = Math.abs(Y(end.slow) - Y(end.fast)) < 24 ? 24 : 0, x = Math.round(end.slow / Math.max(end.fast, .001));
    out += `<svg class="chart" viewBox="0 0 ${W} 330" role="img" aria-label="Время работы двух версий"><path d="M70 290H${W - 220}M70 30V290" stroke="#9fb0a6" stroke-width="1.500"/>${L.rows.map((r) => `<text x="${X(r.n)}" y="314">${r.n}</text>`).join('')}<text x="60" y="${Y(max) + 5}" text-anchor="end" style="text-anchor:end">${f(max)}</text>${[['slow', '#d8391c'], ['fast', '#0f5b41']].map(([k, c]) => `<path d="${line(k)}" fill="none" stroke="${c}" stroke-width="5" stroke-linejoin="round"/>${L.rows.map((r) => `<circle cx="${X(r.n)}" cy="${Y(r[k])}" r="6" fill="${c}"/>`).join('')}<text x="${X(end.n) + 16}" y="${Y(end[k]) + 4 - (k === 'slow' ? gap : 0)}" style="text-anchor:start">${esc(L[k].split('.')[1])}, ${f(end[k])}</text>`).join('')}</svg>
    <p class="verdict">${end.slow / Math.max(end.fast, .001) >= 1.5 ? 'Быстрая версия быстрее примерно в ' + many(x, 'раз', 'раза', 'раз') : 'На таких данных разницы почти нет'}. ${end.same ? 'Ответы совпали: ' + esc(end.answer) : `<span class="bad">Ответы разные: ${esc(end.slowAnswer)} и ${esc(end.answer)}</span>`}</p>`;
    return out;
  };

  // ---------- Все функции ----------
  S.all = () => {
    const by = {}, n = functions.filter((f) => used.has(f.id)).length;
    functions.forEach((f) => (by[f.author] = by[f.author] || []).push(f));
    return `<h1>Все функции</h1><p>Сработало ${n} из ${functions.length}. Закрашенные уже вызывались. Нажмите на любую, чтобы увидеть код и вызвать её со своими аргументами.</p><div class="meter"><i style="width:${n / functions.length * 100}%"></i></div>
    <div class="authors">${Object.keys(COLORS).filter((a) => by[a]).map((a) => `<section style="--c:${color(a)}"><h2>${ava(a)}${a}<small>${by[a].filter((f) => used.has(f.id)).length} из ${by[a].length}</small></h2><div>${by[a].map((f) => `<button class="fn${used.has(f.id) ? ' used' : ''}" data-fn="${esc(f.id)}">${esc(bare(f.id))}</button>`).join('')}</div></section>`).join('')}</div>`;
  };

  async function click(b) {
    const d = b.dataset;
    if (d.act) await ACT[d.act]();
    else if (d.pick) return pick(+d.pick);
    else if (d.test) await test(+d.test);
    else if (d.pair) { pair = d.pair; L = null; }
    else return;
    draw();
  }
  async function submit(id, v) {
    if (id === 'shareForm') { const r = await api('disp/share', 'Раздать заказы: ' + v('k'), { k: Math.min(500, v('k')) }); if (r.data) share = r.data.share; }
    if (id === 'newForm') await api('disp/new', 'Новый курьер', hire(v('nn'), v('nx'), v('ny'), 0));
    if (id === 'recForm') { const r = await api('analytics/add', 'Записать заказ', { hour: v('rh'), total: v('rt'), client: v('rc'), restaurant: v('rr') }); if (r.data) { A = r.data; toast('Заказ записан'); } }
    draw();
  }
  function input(el) { if (el.id === 'n') { labN = +el.value; $('#nOut').textContent = labN; } }
  return { head, open, page: (t) => `<div class="debug-page">${(S[t] || S.disp)()}</div>`, map, click, submit, input, reset };
})();
