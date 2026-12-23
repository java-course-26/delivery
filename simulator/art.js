// Рисунки: карта города, значки, лица отзывов. Фотографии блюд лежат в папке img.
const Art = (() => {
  // ---------- Рестораны: цвет обложки, цвет точки, блюда на обложке ----------
  const shops = [
    { tint: '#c9dff2', dot: '#2f74b5', dishes: [2, 0, 1] },
    { tint: '#ffcdb8', dot: '#e2572b', dishes: [5, 4, 7] },
    { tint: '#ffdc7c', dot: '#c23a22', dishes: [9, 8, 10] },
    { tint: '#d5e2a0', dot: '#6d8416', dishes: [13, 14, 12] },
    { tint: '#ecd3bd', dot: '#8a5630', dishes: [15, 16, 17] },
  ];
  const photo = (i, cls = '') => `<img class="${cls}" src="img/${i}.webp" alt="" width="720" height="540" decoding="sync" draggable="false">`;

  const line = (d, extra = '') => `<svg class="ico" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" ${extra}>${d}</svg>`;
  const icon = {
    pin: line('<path d="M12 21s7-6.200 7-11.500A7 7 0 0 0 5 9.500C5 14.800 12 21 12 21z"/><circle cx="12" cy="9.500" r="2.500"/>'),
    clock: line('<circle cx="12" cy="12" r="8.500"/><path d="M12 7.500V12l3 2"/>'),
    search: line('<circle cx="11" cy="11" r="6.500"/><path d="M16 16l4.500 4.500"/>'),
    bag: line('<path d="M5 8h14l-1 12H6zM9 8V7a3 3 0 0 1 6 0v1"/>'),
    list: line('<path d="M7 4h10v16l-2.500-1.600L12 20l-2.500-1.600L7 20zM10 9h4M10 13h4"/>'),
    plus: line('<path d="M12 5v14M5 12h14"/>'),
    minus: line('<path d="M5 12h14"/>'),
    back: line('<path d="M15 5l-7 7 7 7"/>'),
    code: line('<path d="M8 7l-5 5 5 5M16 7l5 5-5 5"/>'),
    close: line('<path d="M6 6l12 12M18 6L6 18"/>'),
    check: line('<path d="M5 12.500l4.500 4.500L19 7.500"/>'),
  };
  const star = (on = true) => `<svg class="star${on ? '' : ' off'}" viewBox="0 0 24 24" aria-hidden="true"><path d="M12 2.500l2.900 6 6.600.900-4.800 4.600 1.200 6.500L12 17.300l-5.900 3.200 1.200-6.500L2.500 9.400l6.600-.900z"/></svg>`;

  // ---------- Карта ----------
  const C = 44, PAD = 26, SIZE = 12 * C + 2 * PAD;
  const px = (x) => PAD + (x + 1) * C, py = (y) => PAD + (11 - y) * C;
  function city() {
    let seed = 11;
    const rnd = () => (seed = (seed * 16807) % 2147483647) / 2147483647;
    let out = `<rect width="${SIZE}" height="${SIZE}" fill="#d3e8c8"/>`, lights = '';
    for (let i = 0; i < 90; i++) {
      const s = i % 4, t = rnd() * SIZE, d = rnd() * (PAD + 16), [x, y] = s === 0 ? [t, d] : s === 1 ? [t, SIZE - d] : s === 2 ? [d, t] : [SIZE - d, t];
      out += `<circle cx="${x}" cy="${y}" r="${7 + rnd() * 9}" fill="#c1ddb3"/>`;
    }
    const a = px(0) - 14, w = C * 10 + 28;
    out += `<rect x="${a}" y="${a}" width="${w}" height="${w}" rx="16" fill="#f0f1ea"/>`;
    const parks = { '3,8': 1, '4,8': 1, '4,7': 1, '0,1': 1, '0,0': 1, '7,2': 1, '9,7': 1 };
    const river = `M${px(-1) - 40} ${py(5.6)}C${px(1.500)} ${py(5.8)} ${px(2.400)} ${py(4.300)} ${px(4.300)} ${py(2.700)}S${px(7.400)} ${py(3.400)} ${px(8.600)} ${py(5.400)} ${px(10.200)} ${py(6.400)} ${px(12)} ${py(6)}`;
    let houses = '';
    for (let bx = 0; bx < 10; bx++) for (let by = 0; by < 10; by++) {
      const x = px(bx) + 5, y = py(by + 1) + 5, s = C - 10;
      if (parks[bx + ',' + by]) { out += `<rect x="${x - 5}" y="${y - 5}" width="${C}" height="${C}" fill="#c4e2b1"/>`; for (let k = 0; k < 5; k++) houses += `<circle cx="${x + 4 + rnd() * (s - 8)}" cy="${y + 4 + rnd() * (s - 8)}" r="${2.500 + rnd() * 2.500}" fill="#a4cf8f"/>`; continue; }
      const cut = 8 + rnd() * 16, g = 3, kind = Math.floor(rnd() * 3);
      const parts = kind === 0 ? [[0, 0, cut, s], [cut + g, 0, s - cut - g, 12], [cut + g, 12 + g, s - cut - g, s - 12 - g]] : kind === 1 ? [[0, 0, s, cut], [0, cut + g, 14, s - cut - g], [14 + g, cut + g, s - 14 - g, s - cut - g]] : [[0, 0, 15, 15], [15 + g, 0, s - 15 - g, 15], [0, 15 + g, s, s - 15 - g]];
      parts.forEach(([dx, dy, pw, ph]) => {
        houses += `<rect x="${x + dx}" y="${y + dy}" width="${pw}" height="${ph}" rx="2.500" fill="${rnd() < .16 ? '#f3dfbf' : '#dcdfd3'}"/>`;
        if (rnd() < .7) lights += `<circle cx="${x + dx + pw / 2}" cy="${y + dy + ph / 2}" r="1.700"/>`;
      });
    }
    const street = (i, v) => v ? `M${px(i)} ${py(-.350)}V${py(10.350)}` : `M${px(-.350)} ${py(i)}H${px(10.350)}`;
    let small = '', big = '';
    for (let i = 0; i <= 10; i++) { (i === 5 ? (big += street(i, 1) + street(i, 0)) : (small += street(i, 1) + street(i, 0))); }
    out += houses + `<path d="${river}" fill="none" stroke="#a9d6ea" stroke-width="22"/><path d="${small}" stroke="#fff" stroke-width="7" stroke-linecap="round"/><path d="${big}" stroke="#f5c95f" stroke-width="11" stroke-linecap="round"/><path d="${big}" stroke="#ffe59b" stroke-width="8.500" stroke-linecap="round"/>`;
    let axis = '';
    for (let i = 0; i <= 10; i++) axis += `<text x="${px(i)}" y="${py(-1) + 8}">${i}</text><text x="${px(-1)}" y="${py(i) + 4}">${i}</text>`;
    return { base: out, lights, axis };
  }
  const shopPin = (id, open, big) => { const r = big ? 21 : 17, s = shops[id]; return `<g class="${open ? '' : 'closed'}"><circle r="${r}" fill="#fff" stroke="${s.dot}" stroke-width="3"/><image href="img/${s.dishes[0]}.webp" x="${-r + 1}" y="${-r * .750}" width="${2 * r - 2}" height="${1.500 * r}"/></g>`; };
  const home = '<path d="M0 3C-13-10-16-16-16-23a16 16 0 0 1 32 0C16-16 13-10 0 3z" fill="#d8391c" stroke="#fff" stroke-width="2.500"/><path d="M-7-22l7-6.500L7-22v8.500H-7z" fill="#fff"/>';
  const courier = '<image href="img/courier.webp" x="-27" y="-32" width="54" height="45"/>';

  const moods = { good: ['#a9dcae', 'M-6.500 3q6.500 7.500 13 0'], ok: ['#ffe08a', 'M-5.500 5h11'], bad: ['#ffb7a3', 'M-6.500 8q6.500-7.500 13 0'] };
  const face = (m) => `<svg viewBox="-17 -17 34 34" aria-hidden="true"><circle r="16" fill="${moods[m][0]}"/><circle cx="-5.500" cy="-3.500" r="2" fill="#17231e"/><circle cx="5.500" cy="-3.500" r="2" fill="#17231e"/><path d="${moods[m][1]}" stroke="#17231e" stroke-width="2.300" fill="none" stroke-linecap="round"/></svg>`;
  return { shops, photo, icon, star, city, shopPin, home, courier, face, px, py, SIZE, C, PAD };
})();
