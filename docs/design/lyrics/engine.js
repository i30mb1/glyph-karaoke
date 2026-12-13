// Glyph Musics mockup engine: lyrics with word timing -> 25x25 brightness frames (0..1).
// Pure functions of time, so the page can scrub. Mirrors what the Kotlin ToyEngine will do.
(function (root) {
  'use strict';

  // ---------- matrix geometry (Nothing Phone (3), verified outline)
  const ROWS = [[9, 15], [7, 17], [5, 19], [4, 20], [3, 21], [2, 22], [2, 22], [1, 23], [1, 23],
    [0, 24], [0, 24], [0, 24], [0, 24], [0, 24], [0, 24], [0, 24],
    [1, 23], [1, 23], [2, 22], [2, 22], [3, 21], [4, 20], [5, 19], [7, 17], [9, 15]];
  const VIS = new Uint8Array(625);
  for (let y = 0; y < 25; y++) for (let x = 0; x < 25; x++) VIS[y * 25 + x] = x >= ROWS[y][0] && x <= ROWS[y][1] ? 1 : 0;
  const vis = (x, y) => x >= 0 && y >= 0 && x < 25 && y < 25 && VIS[y * 25 + x] === 1;
  const RIM = [];
  for (let y = 0; y < 25; y++) for (let x = 0; x < 25; x++) {
    if (!vis(x, y)) continue;
    if (!vis(x - 1, y) || !vis(x + 1, y) || !vis(x, y - 1) || !vis(x, y + 1)) RIM.push([x, y, Math.atan2(y - 12, x - 12)]);
  }
  RIM.sort((a, b) => a[2] - b[2]);

  const buf = () => new Float32Array(625);
  function put(b, x, y, v) {
    if (x < 0 || y < 0 || x > 24 || y > 24) return;
    const i = y * 25 + x;
    if (!VIS[i]) return;
    if (v > b[i]) b[i] = v > 1 ? 1 : v;
  }
  const hash = n => { const s = Math.sin(n * 12.9898 + 78.233) * 43758.5453; return s - Math.floor(s); };
  const clamp = (v, a, b) => v < a ? a : v > b ? b : v;

  // ---------- font: 7 rows tall, variable width, Cyrillic + Latin + digits
  const F = {
    'А': '.##./#..#/#..#/####/#..#/#..#/#..#', 'Б': '####/#.../#.../###./#..#/#..#/###.',
    'В': '###./#..#/#..#/###./#..#/#..#/###.', 'Г': '###/#../#../#../#../#../#..',
    'Д': '.###./.#.#./.#.#./.#.#./.#.#./#####/#...#', 'Е': '####/#.../#.../###./#.../#.../####',
    'Ж': '#.#.#/#.#.#/.###./..#../.###./#.#.#/#.#.#', 'З': '###./...#/...#/.##./...#/...#/###.',
    'И': '#..#/#..#/#.##/#.##/##.#/##.#/#..#', 'Й': '.##./..../#..#/#.##/##.#/#..#/#..#',
    'К': '#..#/#..#/#.#./##../#.#./#..#/#..#', 'Л': '.###/.#.#/.#.#/.#.#/.#.#/.#.#/#..#',
    'М': '#...#/##.##/#.#.#/#.#.#/#...#/#...#/#...#', 'Н': '#..#/#..#/#..#/####/#..#/#..#/#..#',
    'О': '.##./#..#/#..#/#..#/#..#/#..#/.##.', 'П': '####/#..#/#..#/#..#/#..#/#..#/#..#',
    'Р': '###./#..#/#..#/###./#.../#.../#...', 'С': '.###/#.../#.../#.../#.../#.../.###',
    'Т': '###/.#./.#./.#./.#./.#./.#.', 'У': '#..#/#..#/#..#/.###/...#/...#/###.',
    'Ф': '.###./#.#.#/#.#.#/#.#.#/.###./..#../..#..', 'Х': '#..#/#..#/.##./.##./.##./#..#/#..#',
    'Ц': '#..#./#..#./#..#./#..#./#..#./#####/....#', 'Ч': '#..#/#..#/#..#/.###/...#/...#/...#',
    'Ш': '#.#.#/#.#.#/#.#.#/#.#.#/#.#.#/#.#.#/#####', 'Щ': '#.#.#./#.#.#./#.#.#./#.#.#./#.#.#./######/.....#',
    'Ъ': '##.../.#.../.#.../.###./.#..#/.#..#/.###.', 'Ы': '#...#/#...#/#...#/###.#/#.#.#/#.#.#/###.#',
    'Ь': '#.../#.../#.../###./#..#/#..#/###.', 'Э': '###./...#/...#/.###/...#/...#/###.',
    'Ю': '#..#./#.#.#/#.#.#/###.#/#.#.#/#.#.#/#..#.', 'Я': '.###/#..#/#..#/.###/.#.#/#..#/#..#',
    'D': '###./#..#/#..#/#..#/#..#/#..#/###.', 'F': '####/#.../#.../###./#.../#.../#...',
    'G': '.###/#.../#.../#.##/#..#/#..#/.###', 'I': '###/.#./.#./.#./.#./.#./###',
    'J': '..##/...#/...#/...#/...#/#..#/.##.', 'L': '#.../#.../#.../#.../#.../#.../####',
    'N': '#..#/##.#/##.#/#.##/#.##/#..#/#..#', 'Q': '.##./#..#/#..#/#..#/#.#./#..#/.#.#',
    'R': '###./#..#/#..#/###./#.#./#..#/#..#', 'S': '.###/#.../#.../.##./...#/...#/###.',
    'U': '#..#/#..#/#..#/#..#/#..#/#..#/.##.', 'V': '#...#/#...#/#...#/#...#/.#.#./.#.#./..#..',
    'W': '#...#/#...#/#...#/#.#.#/#.#.#/##.##/#...#', 'Y': '#...#/#...#/.#.#./..#../..#../..#../..#..',
    'Z': '####/...#/..#./..#./.#../#.../####',
    '1': '.#./##./.#./.#./.#./.#./###', '2': '.##./#..#/...#/..#./.#../#.../####',
    '4': '#..#/#..#/#..#/####/...#/...#/...#', '5': '####/#.../#.../###./...#/...#/###.',
    '6': '.##./#.../#.../###./#..#/#..#/.##.', '7': '####/...#/..#./..#./.#../.#../.#..',
    '8': '.##./#..#/#..#/.##./#..#/#..#/.##.', '9': '.##./#..#/#..#/.###/...#/...#/.##.',
    '-': '.../.../.../###/.../.../...', '?': '.##./#..#/...#/..#./.#../..../.#..',
    '!': '#/#/#/#/#/./#', "'": '#/#/./././././.', ' ': './././././././.', '$': '..#../.####/#.#../.###./..#.#/####./..#..',
  };
  const SAME = { 'Ё': 'Е', 'A': 'А', 'B': 'В', 'C': 'С', 'E': 'Е', 'H': 'Н', 'K': 'К', 'M': 'М', 'O': 'О', 'P': 'Р', 'T': 'Т', 'X': 'Х', '0': 'О', '3': 'З' };
  const FONT = {};
  for (const k in F) FONT[k] = F[k].split('/');
  for (const k in SAME) FONT[k] = FONT[SAME[k]];
  // the small font, 5 rows tall, most letters 3 LEDs wide: for a word the big one cannot fit on one line
  const SF = {
    'А': '.#./#.#/###/#.#/#.#', 'Б': '###/#../##./#.#/##.', 'В': '##./#.#/##./#.#/##.', 'Г': '###/#../#../#../#..',
    'Д': '.###./.#.#./.#.#./#####/#...#', 'Е': '###/#../##./#../###', 'Ж': '#.#.#/#.#.#/.###./#.#.#/#.#.#', 'З': '##./..#/.#./..#/##.',
    'И': '#..#/#..#/#.##/##.#/#..#', 'Й': '.##./#..#/#.##/##.#/#..#', 'К': '#.#/#.#/##./#.#/#.#', 'Л': '.##/#.#/#.#/#.#/#.#',
    'М': '#...#/##.##/#.#.#/#...#/#...#', 'Н': '#.#/#.#/###/#.#/#.#', 'О': '###/#.#/#.#/#.#/###', 'П': '###/#.#/#.#/#.#/#.#',
    'Р': '##./#.#/##./#../#..', 'С': '.##/#../#../#../.##', 'Т': '###/.#./.#./.#./.#.', 'У': '#.#/#.#/.##/..#/##.',
    'Ф': '.###./#.#.#/.###./..#../..#..', 'Х': '#.#/#.#/.#./#.#/#.#', 'Ц': '#.#./#.#./#.#./####/...#', 'Ч': '#.#/#.#/.##/..#/..#',
    'Ш': '#.#.#/#.#.#/#.#.#/#.#.#/#####', 'Щ': '#.#.#./#.#.#./#.#.#./######/.....#', 'Ъ': '##../.#../.##./.#.#/.##.', 'Ы': '#...#/#...#/##..#/#.#.#/##..#',
    'Ь': '#../#../##./#.#/##.', 'Э': '##./..#/.##/..#/##.', 'Ю': '#.###/#.#.#/###.#/#.#.#/#.###', 'Я': '.##/#.#/.##/#.#/#.#',
    'D': '##./#.#/#.#/#.#/##.', 'F': '###/#../##./#../#..', 'G': '.##/#../#.#/#.#/.##', 'I': '###/.#./.#./.#./###',
    'J': '..#/..#/..#/#.#/.#.', 'L': '#../#../#../#../###', 'N': '#..#/##.#/#.##/#..#/#..#', 'Q': '.#./#.#/#.#/##./.##',
    'R': '##./#.#/##./#.#/#.#', 'S': '.##/#../.#./..#/##.', 'U': '#.#/#.#/#.#/#.#/###', 'V': '#.#/#.#/#.#/#.#/.#.',
    'W': '#...#/#...#/#.#.#/##.##/#...#', 'Y': '#.#/#.#/.#./.#./.#.', 'Z': '###/..#/.#./#../###', '1': '.#./##./.#./.#./###',
    '2': '##./..#/.#./#../###', '4': '#.#/#.#/###/..#/..#', '5': '###/#../##./..#/##.', '6': '.##/#../###/#.#/###',
    '7': '###/..#/.#./.#./.#.', '8': '###/#.#/###/#.#/###', '9': '###/#.#/###/..#/##.', '-': '.../.../###/.../...',
    '?': '##./..#/.#./.../.#.', '!': '#/#/#/./#', "'": '#/#/././.', ' ': '././././.',
    '$': '.###./#.#../.###./..#.#/.###.',
  };
  const SMALL = {};
  for (const k in SF) SMALL[k] = SF[k].split('/');
  for (const k in SAME) SMALL[k] = SMALL[SAME[k]];

  function textWidth(s, small) {
    const FT = small ? SMALL : FONT;
    let w = 0, n = 0;
    for (const c of s) { const g = FT[c]; if (!g) continue; w += g[0].length; n++; }
    return w + Math.max(0, n - 1);
  }
  // dy(i): vertical offset of glyph i (for the wave); returns the lit cells too, for halo and shatter
  function drawText(b, s, x0, y0, v, dy, n, small) {
    let x = x0, i = 0;
    for (const c of s) {
      const g = (small ? SMALL : FONT)[c]; if (!g) continue;
      if (n !== undefined && i >= n) break;
      const oy = dy ? dy(i) : 0;
      for (let r = 0; r < g.length; r++) for (let k = 0; k < g[r].length; k++) if (g[r][k] === '#') put(b, x + k, y0 + r + oy, v);
      x += g[0].length + 1; i++;
    }
  }

  // ---------- text cleanup
  const HOMO = { 'A': 'А', 'B': 'В', 'C': 'С', 'E': 'Е', 'H': 'Н', 'K': 'К', 'M': 'М', 'O': 'О', 'P': 'Р', 'T': 'Т', 'X': 'Х', 'Y': 'У' };
  function display(raw) {
    let s = raw.toUpperCase().replace(/Ё/g, 'Е');
    // LRCLIB texts mix in Latin look-alikes ("умиpай", "пeсни"): inside a Cyrillic word they become Cyrillic
    s = s.split(' ').map(w => /[А-Я]/.test(w) ? w.replace(/[ABCEHKMOPTXY]/g, c => HOMO[c]) : w).join(' ');
    const q = s.includes('?'), ex = s.includes('!');
    s = s.replace(/[’`]/g, "'").replace(/[^А-ЯA-Z0-9\-' ]/g, '').replace(/(^|\s)'+|'+(\s|$)/g, '$1$2').replace(/\s+/g, ' ').replace(/^-+|-+$/g, '').trim();
    return { s, q, ex };
  }
  const low = s => s.toLowerCase().replace(/ё/g, 'е');
  const VOW = new Set('АЕИОУЫЭЮЯAEIOUY');
  const syll = s => Math.max(1, [...s.toUpperCase().replace(/Ё/g, 'Е')].filter(c => VOW.has(c)).length);

  // ---------- long words
  const HY = 4; // '-' is 3 wide + 1 gap
  // break before position p, with a penalty (0 best); null where Russian hyphenation forbids it
  function breakPen(s, p) {
    const L = s.slice(0, p), R = s.slice(p);
    if (![...L].some(c => VOW.has(c)) || ![...R].some(c => VOW.has(c))) return null;
    if ('ЬЪЙ'.includes(s[p])) return null;
    const a = s[p - 1], b = s[p];
    if (a === '-' || a === ' ') return 0;
    if (b === '-' || b === ' ' || b === "'" || a === "'") return null;
    const va = VOW.has(a), vb = VOW.has(b);
    if (!va && vb) return null;            // ХОЧ|ЕШЬ: a consonant never leaves its vowel
    if (va && !vb) return VOW.has(s[p + 1] || '') ? 0 : 2.5; // ПО|ЖА best; ТО|ЛЬКО, ЗВЕ|ЗДЫ poor
    if (!va && !vb) return 'ЬЙ'.includes(a) || a === b ? 0 : 1; // ТОЛЬ|КО, ГРУП|ПА best; СЛАД|КИХ fair
    return 3;                              // ДУМА|Ю: allowed, last resort
  }
  function breaks(s) { const out = []; for (let p = 1; p < s.length; p++) if (breakPen(s, p) !== null) out.push(p); return out; }
  // fewest pieces, then the best breaks, then pieces of even width
  function chunk(s, maxW) {
    const n = s.length, best = new Array(n + 1).fill(null);
    best[0] = { cost: 0, prev: -1 };
    const ends = [...breaks(s), n];
    const starts = [0, ...breaks(s)];
    for (const i of starts) {
      if (!best[i]) continue;
      for (const j of ends) {
        if (j <= i) continue;
        const piece = s.slice(i, j).trim();
        const hy = j < n && !piece.endsWith('-');
        const w = textWidth(piece) + (hy ? HY : 0);
        if (w > maxW) break;
        const cost = best[i].cost + 1000 + (j < n ? breakPen(s, j) * 60 : 0) + Math.pow(maxW - w, 2) * 0.3;
        if (!best[j] || cost < best[j].cost) best[j] = { cost, prev: i };
      }
    }
    if (!best[n]) { // no vowel to break at: cut where it fits
      const out = []; let rest = s;
      while (textWidth(rest) > maxW) { let p = 1; while (p < rest.length - 1 && textWidth(rest.slice(0, p + 1)) + HY <= maxW) p++; out.push(rest.slice(0, p) + '-'); rest = rest.slice(p); }
      out.push(rest); return out;
    }
    const cuts = []; for (let j = n; j > 0; j = best[j].prev) cuts.unshift([best[j].prev, j]);
    return cuts.map(([i, j]) => { const piece = s.slice(i, j).trim(); return j < n && !piece.endsWith('-') ? piece + '-' : piece; });
  }
  // two lines fit 21 LEDs of the big font (the disc narrows at rows 5 and 19), 23 of the small one (rows 7..17)
  function twoLines(s, small) {
    const maxW = small ? 23 : 21;
    let best = null;
    const spaces = [...s].map((c, i) => c === ' ' ? i : -1).filter(i => i > 0);
    const cands = spaces.length ? spaces : breaks(s);
    for (const p of cands) {
      const a = s.slice(0, p).trim(), b = s.slice(p).trim();
      const wa = textWidth(a, small), wb = textWidth(b, small);
      const pen = spaces.length ? 0 : breakPen(s, p);
      if (a.replace(/-/g, '').length < 2 || b.replace(/-/g, '').length < 2 || pen > 1) continue; // no "A / ROUND", no "THRO / UGH"
      if (wa <= maxW && wb <= maxW) { const sc = Math.abs(wa - wb) + pen * 10; if (!best || sc < best.sc) best = { a, b, sc }; }
    }
    return best;
  }
  // frames of one item: [{lines:[..] | marquee, f: share of time}]
  function layout(text, mode) {
    if (textWidth(text) <= 25) return [{ lines: [text], f: 1 }];
    // the small font on one line beats any split or scroll ("ХОЧЕШЬ" whole); two big lines beat two small ones
    if (textWidth(text, true) <= 25) return [{ lines: [text], f: 1, small: true }];
    if (mode === 'two' || mode === 'mix') {
      const t = twoLines(text); if (t) return [{ lines: [t.a, t.b], f: 1 }];
      const u = twoLines(text, true); if (u) return [{ lines: [u.a, u.b], f: 1, small: true }];
    }
    if (mode === 'mix') return [{ marquee: text, f: 1 }];
    if (mode === 'marquee') return [{ marquee: text, f: 1 }];
    const parts = chunk(text, 25);
    const len = p => p.replace(/-$/, '').length;
    const tot = parts.reduce((a, p) => a + len(p), 0);
    return parts.map(p => ({ lines: [p], f: len(p) / tot }));
  }

  // ---------- accent words
  // One rule per picture: a Russian root with any prefix and ending, or an English word with its forms.
  // `no` lists look-alikes that are not the picture (любой = any, искренне = sincerely, кровать = bed).
  const ACC = [
    ['heart', /люб|сердц|сердеч|поцел|целу|целов|обним|обнял|обнима|объят|^нежн|^мил(ая|ый|ой|ую)$|^родн(ая|ой|ую)$|^(lov(e|es|ed|er|ers|ing|in|ely|ey|esick)|hearts?|heart(beat|beats|break|breaks|broken|less)|kiss(es|ed|ing|in)?|hug(s|ged|ging)?|darling|sweetheart|valentine)$/,
      /^люб(ой|ая|ое|ые|ого|ому|ым|ых|ую|ом|ыми)$|любопыт/],
    ['star', /звезд|^(stars?|starry|starlight|starlit|stardust|superstar)$/],
    ['sun', /солн|рассвет|^зар(я|и|ю|ей)$|закат|^(suns?|sunny|sunshine|sunlight|sunset|sunsets|sunrise|sunrises|daylight|summer)$/],
    ['moon', /^(пол|полу)?ноч|^лун(?!к)|^(сон|сны|снах|снов|сне|сном|снам)$|сонн|бессон|^(у|за|вы|про|по)?сп(ать|лю|ишь|ит|им|ите|ят|ал|ала|али|и)$|^(у|за)?сн(ул|ула|ули|уть|у|ешь|ет|ем|ете)$|засып|^сни(тся|лась|лся|лось|шься|лись)$|колыбел|^(moons?|moonlight|moonlit|nights?|nighttime|tonight|midnight|asleep|sleep|sleeps|sleeping|sleepin|sleepy|sleepless|slept|dreams?|dreaming|dreamin|dreamed|dreamt|dreamer|dreamers|dreamy|lullaby)$/],
    ['fire', /^огн|^огон|пламя|пламен|пожар|^жар|^жгу|^жжет|^жечь|искр|пыла|^(с|за|до|про|раз|об)?гор(ю|ит|им|ишь|ят|ел|ела|ели|еть|и)$|сгора|догора|зажига|зажг|^костр|^костер|^(fires?|fired|firework|fireworks|fireball|burn|burns|burned|burning|burnin|burnt|flames?|blaze|blazing|heat|hot|hotter|hottest|sparks?|sparkle|sparkles|sparkling|ignite)$/,
      /искрен/],
    ['rain', /дожд|ливн|^ливен|слез|плак|плач|рыда|^гроз|^(rain|rains|raining|rainin|rainy|raindrop|raindrops|tears?|teardrop|teardrops|cry|cries|cried|crying|cryin|storms?|stormy|weep|weeps|weeping|wept)$/,
      /^слез(ай|ть|ла|ли|ь|ешь|ет|ают)$|^гроз(ит|ишь|ят|ил|ила)$/],
    ['sea', /^мор(е|я|ю|ем|ей|ям|ях|ями|ск)|океан|^волн(а|ы|у|ой|е|ам|ами|ах)?$|парус|^прибо|^(seas?|seaside|oceans?|waves?|sail|sails|sailing|sailin|sailor|sailors|tides?|shore|beach|surf|surfing)$/],
    ['boom', /взорв|взрыв|бомб|^(бах|бум)$|динамит|^(boom|bombs?|explode|explodes|exploded|exploding|explosion|dynamite|bang)$/],
    ['money', /деньг|денег|денеж|^бабк|^бабл|^бабос|^кэш|^лаве$|^доллар|^бакс|^рубл(ь|я|ей|ями|ях)$|^миллион|^миллиард|^богат|^золот|^(money|cash|dollars?|rich|richer|gold|golden|diamonds?|racks|bling|millions?|billions?|millionaire)$/],
    ['blood', /^кров(ь|и|ью|ей|ав|оточ|иночк|инк)|окровав|^(blood|bloody|bloodline|bleed|bleeds|bleeding|bleedin|bled)$/],
    ['snow', /^снег|снеж|^вьюг|^метел|^зим|^мороз|сугроб|^лед$|^льд|^(snow|snows|snowing|snowy|snowflake|snowflakes|snowfall|winter|ice|icy|freeze|freezing|frozen|cold|colder)$/],
    ['light', /^свет(а|у|е|ом|ит|ят|ишь|ла|ло|лый|лая|лое|лые|лой)?$|^ярк|ослеп|сия(ет|ют|ешь|ние|ть)|^(light|lights|shine|shines|shining|shinin|bright|brighter|blind|blinded|blinding|glow|glowing)$/],
    ['eyes', /^глаз|^взгляд|^(по)?смотр|^гляж|^гляд|^(вижу|видишь|видит)$|^(eyes?|look|looks|looking|lookin|stare|staring|watch|watching)$/],
    ['phone', /звони|звонок|звонк|^позвон|телефон|^мобил|айфон|^(call|calls|calling|callin|called|phone|phones|telephone|ringing)$/],
    ['clock', /^врем|^час(ы|ов|ам|ики)$|^минут|^секунд|^тик-так$|^(time|times|clock|clocks|tick|minute|minutes|second|seconds|hour|hours)$/],
    ['car', /^машин|^тачк|^гон(им|ю|ишь|ит|ят)$|^мчим|^мчусь|^(еду|едем|едешь|едет|едут)$|^трасс|^дорог(а|у|е|и)$|^руль|^(car|cars|drive|drives|driving|drivin|ride|riding|ridin|road|roads|highway|speed)$/],
    ['sky', /^неб(о|а|е|у|ом)$|небес|^(у|по|за|при|вз|от)?лет(ать|аю|аешь|ает|аем|ают|ала|ал|им|ит|ишь|ели|ела|ел)$|^лечу$|полет|^взлет|^птиц|^крыл|^(sky|skies|fly|flies|flying|flyin|flew|wings?|birds?)$/],
    ['skull', /смерт|^(у|по)?мр(у|ешь|ет|ем|ут|и)$|^умир|^умер|^убь[юе]|^убит|^убил|^мертв|^(die|dies|died|dying|dead|death|kill|kills|killed|killing|killin)$/],
    ['crown', /корол|^цар(ь|я|ю|ица|ицу|ицей|ство)$|принц|^(king|kings|queen|queens|crown|prince|princess)$/],
    ['bolt', /молни|^гром|^(lightning|thunder|thunderstruck)$/, /^громк|^громч/],
    ['smile', /улыб|^смех|^смеш|^смея|^смеюсь|^ха(-?ха)+$|^(smile|smiles|smiling|smilin|laugh|laughs|laughing|laughin|haha|lol)$/],
    ['flower', /^цвет(ы|ок|очек|ов|ами|ах|ет|ут)$|^роз(а|ы|у|ой|ами)$|^букет|^(flowers?|roses?|bloom|blooming)$/],
    ['home', /^дом(а|ой|е|у|ом|ах)?$|^(home|house)$/],
    ['note', /музык|^песн|^песен|^мелоди|^трек|^припев|^гитар|^(пою|поем|петь|пел|пела|пели|пой|пойте)$|^спо[йю]|^спел|^(music|songs?|sing|sings|singing|singin|sang|sung|melody|rhythm|guitar|radio|tune)$/],
  ];
  const DANCE = /танц|^пляс|^тверк|^диско|^(dance|dances|danced|dancer|dancing|dancin|party|disco)$/;
  // "на" and "ла" are also plain words: they make a wave only when repeated (ла-ла, на на на)
  const WAVE_WEAK = new Set(['ла', 'на', 'ля', 'ой', 'а', 'о', 'у', 'la', 'na', 'oh', 'ah', 'uh']);
  const WAVE = new Set(['оу', 'эй', 'хей', 'йо', 'уу', 'ууу', 'аа', 'ааа', 'оо', 'yeah', 'yeh', 'ooh', 'oooh', 'hey', 'yo', 'woah', 'whoa', 'ayy', 'woo']);
  const isWaveTok = (t, line) => {
    const parts = t.split('-').filter(Boolean);
    if (!parts.length) return false;
    if (parts.every(p => WAVE.has(p) || /^(.)\1{2,}$/.test(p))) return true;
    if (parts.every(p => WAVE_WEAK.has(p) || WAVE.has(p))) return parts.length > 1 || line.filter(x => x === t).length > 1;
    return false;
  };
  const tokens = s => low(s).replace(/[^a-zа-я\- ]/g, '').split(/\s+/).map(t => t.replace(/^-+|-+$/g, '')).filter(Boolean);
  function accentOf(raw, lineText) {
    const line = tokens(lineText || raw);
    let acc = null, wave = false;
    for (const t of tokens(raw)) {
      if (!acc) for (const [k, yes, no] of ACC) if (yes.test(t) && !(no && no.test(t))) { acc = k; break; }
      if (isWaveTok(t, line) || DANCE.test(t)) wave = true;
    }
    return { acc, wave };
  }

  // ---------- song: lines with word timing -> items (what is on the matrix when) + fx (pictures, interludes)
  const MIN_SHOW = 240;
  const STYLES = ['cut', 'up', 'drop', 'dissolve', 'type'];
  // marquee: 450 ms plus 22 ms for every LED that has to scroll past (about 45 LED/s at most)
  function readTime(it) {
    const f = it.frames;
    if (f.length > 1) return f.length * 260;
    if (f[0].marquee) return 450 + (textWidth(f[0].marquee) - 25) * 22;
    if (f[0].small) return f[0].lines.length === 2 ? 520 : 250;
    if (f[0].lines.length === 2) return 420;
    return 0;
  }
  function estimateWords(l, nextS) {
    const toks = l.text.split(/\s+/).filter(Boolean);
    const wts = toks.map(t => syll(t) + 0.6), sum = wts.reduce((a, b) => a + b, 0);
    const total = Math.min(nextS - l.s - 150, Math.max(1200, toks.reduce((a, t) => a + syll(t), 0) * 230 + 300));
    let s = l.s; const out = [];
    toks.forEach((t, i) => { out.push({ raw: t, s: Math.round(s) }); s += total * wts[i] / sum; });
    return { words: out, end: Math.round(s) };
  }
  function buildSong(src, opt) {
    const lines = src.lines.filter(l => l.text && l.text.trim());
    const key = l => low(l.text).replace(/[^a-zа-я ]/g, '').replace(/\s+/g, ' ').trim();
    const cnt = {}; lines.forEach(l => { cnt[key(l)] = (cnt[key(l)] || 0) + 1; });
    const end = src.end;
    const lineItems = [];
    lines.forEach((l, li) => {
      const nextS = li + 1 < lines.length ? lines[li + 1].s : end;
      let words, lineEnd;
      if (opt.wordSync && l.w && l.w.length) { words = l.w.map(([raw, s]) => ({ raw, s })); lineEnd = l.e || 0; }
      else { const e = estimateWords(l, nextS); words = e.words; lineEnd = e.end; }
      // backing vocals in parentheses, "(oh)", "(Hey, hey, hey)": drawn at half brightness
      let paren = false;
      words.forEach(w => { const open = w.raw.includes('('); w.adlib = paren || open; if (open) paren = true; if (w.raw.includes(')')) paren = false; });
      words.forEach((w, i) => {
        if (i + 1 < words.length) w.e = words[i + 1].s;
        else w.e = Math.min(nextS - 20, Math.max(w.s + 150, Math.min(nextS - 80, w.s + 2500, Math.max(lineEnd, w.s + 700))));
      });
      const items = [];
      for (let i = 0; i < words.length; i++) {
        let raw = words[i].raw, s = words[i].s, e = words[i].e; const adlib = words[i].adlib;
        // too quick to read alone ("А я не" in 80 ms): glue to the next word while it still fits one line
        while (e - s < MIN_SHOW && i + 1 < words.length && textWidth(display(raw + ' ' + words[i + 1].raw).s) <= 25) {
          raw += ' ' + words[i + 1].raw; e = words[i + 1].e; i++;
        }
        const d = display(raw);
        if (!d.s) continue;
        const a = accentOf(raw, l.text);
        items.push({ raw, text: d.s, q: d.q, ex: d.ex, adlib, s, e, acc: a.acc, wave: a.wave, line: li, chorus: cnt[key(l)] > 1 });
      }
      if (!items.length) return;
      items[0].first = true; items[items.length - 1].last = true;
      items.forEach(it => { it.frames = layout(it.text, opt.mode || 'chunks'); });
      // a word too short to read takes time from the next one ("Я" 50 ms before "взорву")
      for (let i = 0; i + 1 < items.length; i++) {
        const it = items[i], nx = items[i + 1], need = MIN_SHOW - (it.e - it.s);
        if (need > 0 && nx.e - nx.s - need >= 400) { it.e += need; nx.s += need; }
      }
      // a word that needs reading time (pieces, two lines, a marquee) takes it from a long-held neighbour: from the next word
      // first, so it still comes in when it is sung and only stays longer; from the word before (coming in early) only when the
      // next word cannot spare it. On the phone early words read as "the words hurry".
      for (let i = 0; i < items.length; i++) {
        const it = items[i], need = readTime(it) - (it.e - it.s);
        if (need <= 0) continue;
        const pv = items[i - 1], nx = items[i + 1];
        if (nx && nx.e - nx.s - need >= 500) { it.e += need; nx.s += need; }
        else if (pv && pv.e - pv.s - need >= 600) { pv.e -= need; it.s -= need; }
      }
      items.forEach(it => { it.held = it.e - it.s >= 1000; });
      lineItems.push(items);
    });
    // every line comes in its own way; a chorus line is drawn inverted; the last word of a line that rhymes with one of the
    // three lines before it (AA, ABAB, ABCABC) gets a sweep
    const rkey = raw => {
      const w = low(raw.split(/\s+/).pop()).replace(/[^a-zа-я]/g, '');
      let lv = -1; for (let i = w.length - 1; i >= 0; i--) if ('аеиоуыэюяaeiouy'.includes(w[i])) { lv = i; break; }
      if (lv < 0) return null;
      const st = lv === w.length - 1 ? lv - 1 : lv;
      return st < 0 ? null : { key: w.slice(st), word: w };
    };
    lineItems.forEach((items, k) => {
      items.forEach(it => { it.style = STYLES[k % STYLES.length]; it.inv = it.chorus; });
      const last = items[items.length - 1], r = rkey(last.raw);
      if (!r || r.key.length < 2) return;
      for (const j of [k - 1, k - 2, k - 3]) {
        if (j < 0) continue;
        const o = rkey(lineItems[j][lineItems[j].length - 1].raw);
        if (o && o.key === r.key && o.word !== r.word) { last.rhyme = true; break; }
      }
    });
    const song = { title: src.title, artist: src.artist, end, lines, lineItems, items: lineItems.flat(), opt };
    song.fx = buildFx(song, opt);
    return song;
  }

  const INTER = ['ripple', 'vinyl', 'eq', 'warp', 'comet', 'fireworks', 'spiral', 'ecg', 'rain', 'cube', 'wave'];
  const PICT = new Set(['heart', 'star', 'sun', 'moon', 'fire', 'rain', 'sea', 'boom', 'money', 'blood', 'snow', 'note',
    'light', 'eyes', 'phone', 'clock', 'car', 'sky', 'skull', 'crown', 'bolt', 'smile', 'flower', 'home']);
  const titleText = song => display(`${song.artist} - ${song.title}`).s;
  const titleDur = song => Math.round((textWidth(titleText(song)) + 25) / 16 * 1000);
  const PAUSE_MIN = 3000, PAUSE_MAX = 12000;

  // The matrix is never dark while a song plays: every gap between lines gets something, and one thing hands over to the next
  // with an overlap (XF): the old one fades out while the new one fades in.
  const XF = 200, GLOW = 450, REST_DOTS = 900;

  function buildFx(song, opt) {
    const fx = [];
    const gaps = []; let prevEnd = 0, prevLast = null;
    song.lineItems.forEach((li, k) => {
      gaps.push({ a: prevEnd, b: li[0].s, after: prevLast, before: li[0], intro: k === 0 });
      prevEnd = li[li.length - 1].e; prevLast = li[li.length - 1];
    });
    gaps.push({ a: prevEnd, b: song.end, after: prevLast, before: null, intro: !song.lineItems.length });
    // words only: just the breathing dots between lines
    if (!opt.fx) { for (const g of gaps) if (g.b > g.a) fx.push({ type: 'rest', s: g.a, e: g.b, lone: !g.after }); return fx; }
    // a song has few wordless pauses: each song starts the rotation at its own place (from its title), so songs differ
    let rot = 0; const title = song.title || '';
    for (let i = 0; i < title.length; i++) rot += title.charCodeAt(i);
    const pick = () => INTER[(rot++) % INTER.length];
    for (const g of gaps) {
      let a = g.a; const b = g.b;
      const L = g.after;
      // a picture or a flash: to the next words when little is left after it, else fading out over what comes next
      const shot = (type, kind, max) => {
        let d = Math.min(b - a, max); if (b - a - d < 300) d = b - a;
        fx.push(kind ? { type, kind, s: a, e: a + d } : { type, s: a, e: a + d });
        a = a + d < b ? a + d - 150 : b;
      };
      if (L && L.acc && PICT.has(L.acc) && b - a >= 600) shot('pict', L.acc, 1700);
      else if (L && L.chorus && b - a >= 600) shot('burst', null, 700);
      // the title runs off to the left while what follows fades in under its tail
      if (g.intro && song.title && !opt.noTitle) { const td = titleDur(song); if (b - a >= td + 800) { fx.push({ type: 'title', s: a, e: a + td }); a += td - 300; } }
      // an animation only where nobody sings (intro, solo, outro): one for the whole pause, never over the words
      const len = b - a, cd = g.before && len >= 4000 && !opt.noInterlude ? 1500 : 0;
      if (len >= PAUSE_MIN && !opt.noInterlude) {
        // a long pause (or a song without words) changes the animation every 12 s at most; each one fades into the next,
        // the last into the countdown or the next words
        const e = b - cd, n = Math.max(1, Math.ceil((e - a) / PAUSE_MAX));
        for (let k = 0; k < n; k++) fx.push({ type: 'inter', kind: pick(), long: true, s: a + Math.floor((e - a) * k / n), e: a + Math.floor((e - a) * (k + 1) / n) + XF });
      } else if (len > 0) fx.push({ type: 'rest', s: a, e: b, lone: a !== g.a || !L });
      if (cd) fx.push({ type: 'count', s: b - cd, e: b });
    }
    fx.sort((p, q) => p.s - q.s);
    return fx;
  }

  // ---------- drawing pieces
  const HEART5 = ['.#.#.', '#####', '#####', '.###.', '..#..'];
  const NOTE5 = ['.##', '.#.', '.#.', '##.', '##.'];
  const FLAKE3 = ['#.#', '.#.', '#.#'];
  function line(b, x0, y0, x1, y1, v) {
    const dx = Math.abs(x1 - x0), dy = -Math.abs(y1 - y0), sx = x0 < x1 ? 1 : -1, sy = y0 < y1 ? 1 : -1;
    let e = dx + dy;
    for (;;) { put(b, x0, y0, v); if (x0 === x1 && y0 === y1) break; const e2 = 2 * e; if (e2 >= dy) { e += dy; x0 += sx; } if (e2 <= dx) { e += dx; y0 += sy; } }
  }
  function sprite(b, sp, x0, y0, v) { for (let r = 0; r < sp.length; r++) for (let k = 0; k < sp[r].length; k++) if (sp[r][k] === '#') put(b, x0 + k, y0 + r, v); }
  function plus(b, x, y, v) { put(b, x, y, v); if (v > 0.3) { put(b, x - 1, y, v * 0.5); put(b, x + 1, y, v * 0.5); put(b, x, y - 1, v * 0.5); put(b, x, y + 1, v * 0.5); } }
  function each(fn) { for (let y = 0; y < 25; y++) for (let x = 0; x < 25; x++) if (VIS[y * 25 + x]) fn(x, y); }

  // small decorations in the empty caps above and below the word
  function deco(kind, b, t) {
    switch (kind) {
      case 'heart':
        [[3, 0], [10, 470], [17, 930]].forEach(([x, ph]) => sprite(b, HEART5, x, 24 - Math.floor(((t + ph) % 1400) / 1400 * 9), 0.65));
        break;
      case 'star':
        [[6, 4], [18, 3], [12, 2], [5, 19], [19, 20], [12, 22]].forEach(([x, y], i) => plus(b, x, y, Math.max(0, Math.sin(t / 260 + i * 1.7))));
        break;
      case 'sun':
        RIM.forEach(([x, y, a]) => { if ((y < 8 || y > 16) && (((a / (2 * Math.PI)) * 8 + t / 600) % 1 + 1) % 1 < 0.35) put(b, x, y, 0.75); });
        break;
      case 'moon':
        each((x, y) => { if (y < 8 && Math.hypot(x - 12, y - 4) <= 3.6 && Math.hypot(x - 13.6, y - 3.2) > 3.0) put(b, x, y, 0.8); });
        plus(b, 5, 6, 0.5 + 0.5 * Math.sin(t / 400)); plus(b, 19, 5, 0.5 + 0.5 * Math.sin(t / 400 + 2));
        break;
      case 'fire':
        for (let x = 0; x < 25; x++) {
          const h = 3 + 2.5 * (0.5 + 0.5 * Math.sin(x * 0.8 + t * 0.012)) + 2 * hash(x * 7 + Math.floor(t / 90));
          for (let k = 0; k <= h; k++) { const y = 24 - k; if (y < 17) break; put(b, x, y, (1 - k / (h + 1)) * 0.85); }
        }
        break;
      case 'rain':
        [3, 6, 9, 12, 15, 18, 21].forEach((x, i) => {
          const y = Math.floor((t * (18 + i * 1.3) / 1000 + hash(i) * 30) % 30) - 3;
          put(b, x, y, 0.65); put(b, x, y - 1, 0.3);
        });
        break;
      case 'sea':
        for (let x = 0; x < 25; x++) {
          put(b, x, 19 + Math.round(1.3 * Math.sin(x * 0.5 - t * 0.006)), 0.7);
          put(b, x, 22 + Math.round(Math.sin(x * 0.45 - t * 0.005 + 1.5)), 0.4);
        }
        break;
      case 'light':
        for (let k = -2; k <= 2; k++) {
          const v = 0.45 + 0.3 * Math.sin(t / 160 + k);
          line(b, 12 + k * 2, 6, 12 + k * 4, 1, v); line(b, 12 + k * 2, 18, 12 + k * 4, 23, v);
        }
        break;
      case 'eyes': {
        const blink = (t % 1300) > 1150, look = Math.round(Math.sin(t / 300));
        for (const cx of [9, 15]) {
          if (blink) { for (let x = cx - 1; x <= cx + 1; x++) put(b, x, 4, 0.7); continue; }
          sprite(b, ['.#.', '#.#', '.#.'], cx - 1, 3, 0.6); put(b, cx + look, 4, 0.95);
        }
        break;
      }
      case 'phone': {
        const j = Math.floor(t / 45) % 2;
        sprite(b, ['###', '#.#', '#.#', '#.#', '###'], 11 + j, 18, 0.75);
        if (Math.floor(t / 150) % 2) for (let y = 19; y <= 21; y++) { put(b, 8 + j, y, 0.5); put(b, 16 + j, y, 0.5); }
        break;
      }
      case 'clock': {
        each((x, y) => { const d = Math.hypot(x - 12, y - 20.5); if (y >= 17 && d >= 2.6 && d <= 3.4) put(b, x, y, 0.55); });
        const a = t * 0.008; line(b, 12, 20, Math.round(12 + 2 * Math.cos(a)), Math.round(20 + 2 * Math.sin(a)), 0.85);
        break;
      }
      case 'car':
        for (let x = 0; x < 25; x++) if (((x + Math.floor(t / 35)) % 5) < 3) put(b, x, 20, 0.6);
        for (let x = 0; x < 25; x++) put(b, x, 23, 0.3);
        break;
      case 'sky':
        [[2, 0], [5, 900]].forEach(([y, ph]) => {
          const x = -5 + Math.floor(((t + ph) * 0.012) % 32), up = Math.floor((t + ph) / 160) % 2;
          sprite(b, up ? ['#...#', '.#.#.', '..#..'] : ['..#..', '.#.#.', '#...#'], x, y, 0.7);
        });
        break;
      case 'skull': sprite(b, ['.###.', '#.#.#', '#####', '.#.#.'], 10, 19, 0.7); break;
      case 'crown':
        sprite(b, ['#.#.#', '#####', '#####'], 10, 4, 0.85);
        put(b, 10 + 2 * (Math.floor(t / 200) % 3), 3, 1);
        break;
      case 'bolt': if (hash(Math.floor(t / 70)) > 0.25) sprite(b, ['..#', '.#.', '###', '.#.', '#..'], 11, 1, 0.85); break;
      case 'smile': break;
      case 'flower':
        [4, 11, 18].forEach((x, i) => {
          sprite(b, ['#.#', '###', '.#.'], x, 19 + (Math.sin(t / 250 + i * 2) > 0.6 ? 1 : 0), 0.75);
          put(b, x + 1, 22, 0.5); put(b, x + 1, 23, 0.5);
        });
        break;
      case 'home': sprite(b, ['..#..', '.###.', '#####', '#.#.#', '#####'], 10, 2, 0.7); break;
      case 'snow':
        [3, 8, 13, 18, 21].forEach((x, i) => {
          const y = Math.floor((t * 7 / 1000 + hash(i + 20) * 30) % 30) - 3;
          sprite(b, FLAKE3, x - 1 + Math.round(Math.sin(t / 500 + i)), y, 0.6);
        });
        break;
      case 'note':
        [[4, 0], [11, 300], [18, 600]].forEach(([x, ph]) => {
          const hop = Math.round(1.5 * Math.abs(Math.sin((t + ph) / 230)));
          sprite(b, NOTE5, x, 19 - hop, 0.7); sprite(b, NOTE5, x + 1, 1 + hop, 0.5);
        });
        break;
      case 'money':
        [4, 9, 15, 20].forEach((x, i) => {
          const y = Math.floor((t * 12 / 1000 + hash(i + 9) * 30) % 30) - 3;
          sprite(b, ['.#.', '#.#', '.#.'], x - 1, y, 0.6);
        });
        break;
    }
  }

  // a full-matrix picture in the pause after an accent word that ends a line
  function pict(kind, b, t, D) {
    const fade = clamp(Math.min(t / 80, (D - t) / 150), 0, 1);
    const V = v => v * (0.5 + 0.5 * fade);
    switch (kind) {
      case 'heart': {
        const big = (t % 700) < 160 || (t % 700 > 260 && t % 700 < 380);
        const s = big ? 7.4 : 6.4;
        each((x, y) => { const X = (x - 12) / s, Y = -(y - 12.75) / s; if (Math.pow(X * X + Y * Y - 1, 3) - X * X * Y * Y * Y <= 0) put(b, x, y, V(0.95)); });
        break;
      }
      case 'star': {
        const pts = []; for (let i = 0; i < 10; i++) { const r = i % 2 ? 4.4 : 11, a = -Math.PI / 2 + i * Math.PI / 5; pts.push([12 + r * Math.cos(a), 12.6 + r * Math.sin(a)]); }
        each((x, y) => { if (inPoly(x, y, pts)) put(b, x, y, V(0.95)); });
        break;
      }
      case 'sun': {
        const rot = Math.floor(t / 120) * (Math.PI / 24);
        each((x, y) => {
          const d = Math.hypot(x - 12, y - 12);
          if (d <= 4.6) { put(b, x, y, V(1)); return; }
          if (d >= 6.5 && d <= 10.5) { const a = Math.atan2(y - 12, x - 12) - rot; const m = ((a % (Math.PI / 4)) + Math.PI / 4) % (Math.PI / 4); if (Math.min(m, Math.PI / 4 - m) * d < 0.8) put(b, x, y, V(0.8)); }
        });
        break;
      }
      case 'moon':
        each((x, y) => { if (Math.hypot(x - 12, y - 12) <= 9.5 && Math.hypot(x - 16.5, y - 8.5) > 8) put(b, x, y, V(0.9)); });
        plus(b, 17, 15, V(0.5 + 0.5 * Math.sin(t / 220))); plus(b, 20, 9, V(0.5 + 0.5 * Math.sin(t / 220 + 2)));
        break;
      case 'fire': {
        const cx = 12 + Math.round(1.2 * Math.sin(t * 0.006));
        each((x, y) => {
          const yn = (24 - y) / 22, hw = 8.5 * Math.pow(Math.max(0, 1 - yn), 0.8) * (0.85 + 0.15 * Math.sin(t * 0.02 + y));
          const dx = Math.abs(x - cx - yn * 2 * Math.sin(t * 0.005 + yn * 3));
          if (dx > hw) return;
          if (yn > 0.6 && hash(x + y * 25 + Math.floor(t / 70) * 625) > 0.7) return;
          put(b, x, y, V(0.35 + 0.65 * (1 - dx / (hw + 0.01)) * (1 - yn * 0.5)));
        });
        break;
      }
      case 'rain':
        each((x, y) => { if (y <= 8 && (Math.hypot(x - 8, y - 6) <= 3.5 || Math.hypot(x - 13, y - 4.5) <= 4.2 || Math.hypot(x - 17.5, y - 6.5) <= 3)) put(b, x, y, V(0.75)); });
        for (let i = 0; i < 8; i++) { const x = 5 + i * 2 + (i % 2); const y = 10 + Math.floor((t * 22 / 1000 + hash(i) * 14) % 14); put(b, x, y, V(0.9)); put(b, x, y - 1, V(0.4)); }
        break;
      case 'sea': {
        const surf = x => 13 + Math.round(2 * Math.sin(x * 0.4 - t * 0.006));
        each((x, y) => { const s = surf(x); if (y === s) put(b, x, y, V(1)); else if (y > s) put(b, x, y, V(0.3)); });
        const bob = Math.round(Math.sin(t * 0.006));
        for (let r = 0; r < 6; r++) for (let k = 0; k <= r; k++) put(b, 12 + k, 5 + r + bob, V(0.95));
        for (let k = 9; k <= 16; k++) put(b, k, 11 + bob, V(0.8));
        break;
      }
      case 'boom':
        each((x, y) => {
          const d = Math.hypot(x - 12, y - 12), r1 = t * 0.024, r2 = t * 0.024 - 5;
          const v = Math.max(0, 1 - Math.abs(d - r1) * 1.2) * (1 - r1 / 20) + (r2 > 0 ? Math.max(0, 1 - Math.abs(d - r2) * 1.2) * 0.6 : 0);
          if (v > 0.15) put(b, x, y, V(v));
        });
        for (let i = 0; i < 12; i++) { const a = i / 12 * 2 * Math.PI + hash(i) * 0.4, r = t * (0.012 + hash(i + 3) * 0.008); put(b, Math.round(12 + r * Math.cos(a)), Math.round(12 + r * Math.sin(a)), V(0.9)); }
        break;
      case 'money': {
        const rx = 8.5 * Math.abs(Math.cos(t * 0.006)) + 0.6;
        each((x, y) => { const e = Math.pow((x - 12) / rx, 2) + Math.pow((y - 12) / 9.5, 2); if (e <= 1 && e >= 0.62) put(b, x, y, V(0.9)); });
        if (rx > 6.5) drawText(b, '$', 10, 9, V(1));
        break;
      }
      case 'snow': {
        const rot = Math.floor(t / 300) * (Math.PI / 12);
        for (let k = 0; k < 6; k++) {
          const a = rot + k * Math.PI / 3, P = r => [Math.round(12 + r * Math.cos(a)), Math.round(12 + r * Math.sin(a))];
          const [ex, ey] = P(10.5), [mx, my] = P(6);
          line(b, 12, 12, ex, ey, V(0.95));
          for (const s of [-1, 1]) { const ba = a + s * Math.PI / 3; line(b, mx, my, Math.round(mx + 3 * Math.cos(ba)), Math.round(my + 3 * Math.sin(ba)), V(0.8)); }
        }
        break;
      }
      case 'note': {
        const bob = Math.round(1.5 * Math.sin(t / 160));
        each((x, y) => {
          const Y = y - bob;
          const head = (cx, cy) => Math.pow((x - cx) / 3.2, 2) + Math.pow((Y - cy) / 2.4, 2) <= 1;
          const beamY = 4 + Math.round((x - 9) * -0.2);
          if (head(7, 18) || head(17, 16) || ((x === 9 || x === 10) && Y >= 5 && Y <= 18) || ((x === 19 || x === 20) && Y >= 3 && Y <= 16) || (x >= 9 && x <= 20 && Y >= beamY && Y <= beamY + 2)) put(b, x, y, V(0.95));
        });
        break;
      }
      case 'light': {
        // two flashes only (photosensitivity: never more than 3 flashes a second), then turning rays
        if (t < 110 || (t >= 330 && t < 440)) { each((x, y) => put(b, x, y, V(0.85))); break; }
        const rot = Math.floor(t / 90) * (Math.PI / 36);
        for (let k = 0; k < 12; k++) { const a = rot + k * Math.PI / 6; line(b, Math.round(12 + 4 * Math.cos(a)), Math.round(12 + 4 * Math.sin(a)), Math.round(12 + 11 * Math.cos(a)), Math.round(12 + 11 * Math.sin(a)), V(k % 2 ? 0.5 : 0.9)); }
        each((x, y) => { if (Math.hypot(x - 12, y - 12) <= 2.5) put(b, x, y, V(1)); });
        break;
      }
      case 'eyes': {
        const blink = (t % 1100) > 960, look = Math.round(1.6 * Math.sin(t * 0.005));
        for (const cx of [7, 17]) {
          if (blink) { for (let x = cx - 4; x <= cx + 4; x++) put(b, x, 12, V(0.9)); continue; }
          each((x, y) => {
            const e = Math.pow((x - cx) / 4.6, 2) + Math.pow((y - 12) / 3.4, 2);
            if (e <= 1 && e >= 0.45) put(b, x, y, V(0.85));
            if (Math.abs(x - cx - look) <= 1 && Math.abs(y - 12) <= 1) put(b, x, y, V(1));
          });
        }
        break;
      }
      case 'phone': {
        const j = Math.floor(t / 40) % 2;
        each((x, y) => {
          const X = x - j;
          if (X >= 8 && X <= 16 && y >= 4 && y <= 20 && (X === 8 || X === 16 || y === 4 || y === 20)) put(b, x, y, V(0.9));
          if (X >= 11 && X <= 13 && y === 18) put(b, x, y, V(0.6));
        });
        if (Math.floor(t / 160) % 2) for (let y = 9; y <= 15; y++) {
          put(b, 5 + j, y, V(0.6)); put(b, 19 + j, y, V(0.6));
          if (y >= 10 && y <= 14) { put(b, 3 + j, y, V(0.35)); put(b, 21 + j, y, V(0.35)); }
        }
        break;
      }
      case 'clock': {
        each((x, y) => { const d = Math.hypot(x - 12, y - 12); if (d >= 9.6 && d <= 10.6) put(b, x, y, V(0.6)); });
        for (let k = 0; k < 12; k++) { const a = k * Math.PI / 6; put(b, Math.round(12 + 8.3 * Math.cos(a)), Math.round(12 + 8.3 * Math.sin(a)), V(k % 3 ? 0.35 : 0.8)); }
        const am = t * 0.012 - Math.PI / 2, ah = t * 0.0015 - Math.PI / 2;
        line(b, 12, 12, Math.round(12 + 8 * Math.cos(am)), Math.round(12 + 8 * Math.sin(am)), V(1));
        line(b, 12, 12, Math.round(12 + 5 * Math.cos(ah)), Math.round(12 + 5 * Math.sin(ah)), V(0.9));
        break;
      }
      case 'car': {
        line(b, 1, 24, 10, 8, V(0.8)); line(b, 23, 24, 14, 8, V(0.8));
        for (let x = 2; x <= 22; x++) put(b, x, 7, V(0.25));
        for (let k = 0; k < 4; k++) {
          const p = (t * 0.0013 + k / 4) % 1, y = Math.round(8 + 16 * p * p), L = 1 + Math.round(3 * p);
          for (let j = 0; j < L; j++) put(b, 12, y + j, V(0.5 + 0.5 * p));
        }
        break;
      }
      case 'sky': {
        each((x, y) => { if (Math.hypot(x - 5 - (t * 0.004) % 4, y - 18) <= 2.4 || Math.hypot(x - 18, y - 5) <= 2.2) put(b, x, y, V(0.3)); });
        const bx = Math.round(3 + 18 * clamp(t / D, 0, 1)), wy = Math.floor(t / 170) % 2 ? 7 : 15;
        line(b, bx - 6, wy, bx - 1, 12, V(0.95)); line(b, bx + 1, 12, bx + 6, wy, V(0.95));
        put(b, bx, 12, V(1)); put(b, bx, 11, V(1)); put(b, bx - 1, 12, V(1)); put(b, bx + 1, 12, V(1));
        break;
      }
      case 'skull': {
        const jaw = Math.floor(t / 130) % 2;
        each((x, y) => {
          const jy = y - jaw, jw = x >= 8 && x <= 16 && jy >= 16 && jy <= 20;
          let on = (Math.hypot(x - 12, y - 10) <= 7.6 && y <= 15) || jw;
          if (Math.hypot(x - 9, y - 10) <= 1.9 || Math.hypot(x - 15, y - 10) <= 1.9) on = false;
          if ((x === 12 && y === 13) || (y === 14 && x >= 11 && x <= 13)) on = false;
          if (jw && (x === 10 || x === 12 || x === 14) && jy >= 18) on = false;
          if (on) put(b, x, y, V(0.9));
        });
        break;
      }
      case 'crown': {
        each((x, y) => {
          const band = x >= 4 && x <= 20 && y >= 16 && y <= 20 && !(y === 18 && (x === 8 || x === 12 || x === 16));
          let spike = false;
          for (const [tx, ty] of [[5, 7], [12, 4], [19, 7]]) if (y >= ty && y < 16 && Math.abs(x - tx) <= (y - ty) / (16 - ty) * 4 + 0.5) spike = true;
          if (band || spike) put(b, x, y, V(0.9));
        });
        const tip = [[5, 7], [12, 4], [19, 7]][Math.floor(t / 250) % 3];
        plus(b, tip[0], tip[1] - 2, V(1));
        break;
      }
      case 'bolt': {
        const pts = [[15, 0], [7, 13], [12, 13], [9, 25], [19, 9], [13, 9], [17, 0]];
        if (t >= 150 && t < 230) each((x, y) => put(b, x, y, V(0.45)));
        const fl = t > 230 && hash(Math.floor(t / 60)) < 0.3 ? 0.55 : 1;
        each((x, y) => { if (y <= t / 150 * 25 && inPoly(x + 0.5, y + 0.5, pts)) put(b, x, y, V(0.95 * fl)); });
        break;
      }
      case 'smile': {
        const wink = (t % 1300) > 800 && (t % 1300) < 1050;
        each((x, y) => {
          const d = Math.hypot(x - 12, y - 12), m = Math.hypot(x - 12, y - 11);
          let on = d >= 10 && d <= 11;
          if (y >= 7 && y <= 10 && (x === 8 || x === 9)) on = true;
          if (!wink && y >= 7 && y <= 10 && (x === 15 || x === 16)) on = true;
          if (wink && y === 9 && x >= 14 && x <= 17) on = true;
          if (y >= 14 && m >= 5.4 && m <= 6.5) on = true;
          if (on) put(b, x, y, V(0.9));
        });
        break;
      }
      case 'flower': {
        const g = clamp(t / 450, 0.3, 1), rot = Math.floor(t / 200) * 0.1;
        line(b, 12, 24, 12, 14, V(0.6)); line(b, 12, 20, 15, 18, V(0.5)); line(b, 12, 21, 9, 19, V(0.5));
        each((x, y) => {
          let on = false;
          for (let k = 0; k < 6; k++) { const a = rot + k * Math.PI / 3; if (Math.hypot(x - 12 - 5 * g * Math.cos(a), y - 8 - 5 * g * Math.sin(a)) <= 1.7 * g + 0.3) on = true; }
          const c = Math.hypot(x - 12, y - 8);
          if (c <= 1.6) put(b, x, y, V(1)); else if (on && c > 2.2) put(b, x, y, V(0.8));
        });
        break;
      }
      case 'home': {
        const lit = Math.floor(t / 400) % 2;
        each((x, y) => {
          const wall = x >= 6 && x <= 18 && y >= 12 && y <= 21 && (x === 6 || x === 18 || y === 21);
          const roof = y >= 4 && y <= 11 && Math.abs(Math.abs(x - 12) - (y - 4) * 8 / 7) <= 0.6;
          const eave = y === 11 && x >= 4 && x <= 20, chim = (x === 16 || x === 17) && y >= 5 && y <= 8;
          if (wall || roof || eave || chim) put(b, x, y, V(0.9));
          if (x >= 11 && x <= 13 && y >= 16 && y <= 20) put(b, x, y, V(0.4));
          if (y >= 14 && y <= 15 && ((lit && (x === 8 || x === 9)) || (!lit && (x === 15 || x === 16)))) put(b, x, y, V(1));
        });
        break;
      }
      case 'blood': {
        const dy = Math.min(0, Math.floor(t / 20) - 10);
        each((x, y) => { const Y = y - dy; if (Math.hypot(x - 12, Y - 15) <= 6 || (Y >= 3 && Y <= 15 && Math.abs(x - 12) <= (Y - 3) / 12 * 6)) put(b, x, y, V(0.9)); });
        break;
      }
    }
  }
  function inPoly(x, y, p) {
    let c = false;
    for (let i = 0, j = p.length - 1; i < p.length; j = i++) if ((p[i][1] > y) !== (p[j][1] > y) && x < (p[j][0] - p[i][0]) * (y - p[i][1]) / (p[j][1] - p[i][1]) + p[i][0]) c = !c;
    return c;
  }

  // interludes (about every 20 s, in pauses between lines)
  function inter(kind, b, t, D) {
    const f = clamp(Math.min(t / 200, (D - t) / 200), 0, 1);
    switch (kind) {
      case 'ripple':
        each((x, y) => {
          const d = Math.hypot(x - 12, y - 12); let v = 0;
          for (let k = 0; k < 3; k++) { const r = (t * 0.012 + k * 5) % 15; v = Math.max(v, Math.max(0, 1 - Math.abs(d - r) * 1.2) * (1 - r / 15)); }
          if (v > 0.1) put(b, x, y, v * f);
        });
        break;
      case 'comet': comet(b, t, f); break;
      case 'eq':
        for (let i = 0; i < 6; i++) {
          const h = 2 + Math.floor(10 * Math.abs(Math.sin(t * 0.0037 * (1 + i * 0.31) + i * 1.3)) * (0.6 + 0.4 * Math.abs(Math.sin(t * 0.0011 + i))));
          for (let k = 0; k < h; k++) for (let w = 0; w < 2; w++) put(b, 4 + i * 3 + w, 18 - k, (k === h - 1 ? 1 : 0.7) * f);
        }
        break;
      case 'spiral':
        each((x, y) => {
          const d = Math.hypot(x - 12, y - 12), a = Math.atan2(y - 12, x - 12);
          if (Math.cos(a * 2 + d * 0.45 - t * 0.005) > 0.6) put(b, x, y, (0.35 + 0.65 * (1 - d / 13)) * f);
        });
        break;
      case 'rain':
        for (let x = 1; x < 25; x += 2) {
          const sp = 14 + hash(x) * 16, head = Math.floor((t * sp / 1000 + hash(x + 50) * 34) % 34) - 5;
          for (let j = 0; j < 5; j++) put(b, x, head - j, (1 - j / 5) * f);
        }
        break;
      case 'vinyl': {
        const rot = t * 0.006;
        each((x, y) => {
          const d = Math.hypot(x - 12, y - 12), a = Math.atan2(y - 12, x - 12);
          if (d > 11.6 || d < 1) return;
          if (d <= 3.6) { put(b, x, y, 0.8 * f); return; }
          let v = Math.floor(d) % 2 ? 0.22 : 0.1;
          const da = Math.abs((((a - rot) % (2 * Math.PI)) + 3 * Math.PI) % (2 * Math.PI) - Math.PI);
          if (da < 0.22) v = 0.75; else if (da > Math.PI - 0.15) v = 0.4;
          put(b, x, y, v * f);
        });
        break;
      }
      case 'warp':
        for (let k = 0; k < 36; k++) {
          const th = hash(k) * 2 * Math.PI, sp = 0.006 + hash(k + 7) * 0.01, r = (t * sp + hash(k + 3) * 13) % 13;
          const v = clamp(r / 11, 0.15, 1) * f;
          put(b, Math.round(12 + r * Math.cos(th)), Math.round(12 + r * Math.sin(th)), v);
          if (r > 5) put(b, Math.round(12 + (r - 1.2) * Math.cos(th)), Math.round(12 + (r - 1.2) * Math.sin(th)), v * 0.45);
        }
        break;
      case 'fireworks':
        for (let k = 0; k < 3; k++) {
          const p = (t + k * 470) % 1400, x0 = 6 + k * 6, top = 6 + (k % 2) * 3;
          if (p < 500) { const y = Math.round(24 - (24 - top) * p / 500); put(b, x0, y, f); put(b, x0, y + 1, 0.5 * f); put(b, x0, y + 2, 0.2 * f); }
          else {
            const q = (p - 500) / 900, r = q * 8, fall = Math.round(q * q * 4);
            for (let j = 0; j < 10; j++) { const a = j / 10 * 2 * Math.PI; put(b, Math.round(x0 + r * Math.cos(a)), Math.round(top + r * Math.sin(a)) + fall, (1 - q) * f); }
          }
        }
        break;
      case 'ecg': {
        const head = Math.floor(t * 0.03) % 25;
        const yAt = x => [12, 12, 12, 12, 12, 12, 12, 12, 12, 12, 10, 4, 18, 11, 12, 12, 11, 11, 12, 12, 12, 12, 12, 12, 12][x];
        for (let j = 1; j < 25; j++) { const x = (head - j + 25) % 25; if (x === 24) continue; line(b, x, yAt(x), x + 1, yAt(x + 1), (1 - j / 25) * f); }
        put(b, head, yAt(head), f);
        break;
      }
      case 'cube': {
        const ax = t * 0.0011, ay = t * 0.0017, P = [];
        for (const X of [-1, 1]) for (const Y of [-1, 1]) for (const Z of [-1, 1]) {
          const y1 = Y * Math.cos(ax) - Z * Math.sin(ax), z1 = Y * Math.sin(ax) + Z * Math.cos(ax);
          const x2 = X * Math.cos(ay) + z1 * Math.sin(ay), z2 = -X * Math.sin(ay) + z1 * Math.cos(ay);
          const sc = 5.2 / (1 - z2 * 0.18);
          P.push([Math.round(12 + x2 * sc), Math.round(12 + y1 * sc)]);
        }
        for (let i = 0; i < 8; i++) for (let j = i + 1; j < 8; j++) if ([1, 2, 4].includes(i ^ j)) line(b, P[i][0], P[i][1], P[j][0], P[j][1], 0.9 * f);
        break;
      }
      case 'wave':
        for (let x = 0; x < 25; x++) {
          put(b, x, 12 + Math.round(5 * Math.sin(x * 0.42 - t * 0.007)), f);
          put(b, x, 12 + Math.round(5 * Math.sin(x * 0.42 - t * 0.007 + 2.1)), 0.4 * f);
        }
        break;
    }
  }
  function comet(b, t, f) {
    const n = RIM.length, head = Math.floor(((t / 1300) % 1) * n);
    for (let j = 0; j < 14; j++) { const [x, y] = RIM[(head - j + n) % n]; put(b, x, y, (1 - j / 14) * f); }
  }

  // ---------- one frame
  // three dots that breathe in the beat while nobody sings ("..." in a chat); only in a gap long enough to notice
  // [lone]: no word just before (the start of a song, after a picture), so there is no crumbling word to wait for
  function rest(b, tau, D, beat, lone) {
    if (D < (lone ? 400 : REST_DOTS)) return;
    const f = clamp(Math.min((tau - (lone ? 0 : 150)) / 250, (D - tau) / 150), 0, 1);
    if (f <= 0) return;
    for (let k = 0; k < 3; k++) {
      const p = ((beat - k / 3) % 1 + 1) % 1;
      const v = (0.3 + 0.6 * Math.exp(-p * 4)) * f, y = 12 - (p < 0.25 ? 1 : 0);
      plus(b, 8 + 4 * k, y, v);
    }
  }

  // the word that was just sung, crumbling away dot by dot into whatever comes next
  function glow(song, p, q, dec) {
    const tmp = buf(), junk = buf();
    if (drawItem(song, p, p.e - 1, tmp, junk, [])) for (let i = 0; i < 625; i++) tmp[i] = VIS[i] && !(tmp[i] > 0) ? 0.32 : 0;
    for (let i = 0; i < 625; i++) if (tmp[i] > 0 && hash(i * 7 + p.s) >= q * 0.9) dec[i] = Math.max(dec[i], tmp[i] * (1 - q * 0.6));
  }

  function frameAt(song, t, info) {
    const text = buf(), dec = buf();
    const opt = song.opt;
    const it = song.items.find(i => t >= i.s && t < i.e);
    const labels = [];
    const inv = it ? drawItem(song, it, t, text, dec, labels) : false;
    if (!it) {
      // a gap too short for the dots: the word crumbles all through it
      let p = null, nx = null; for (const i of song.items) { if (i.e <= t) p = i; else if (i.s > t) { nx = i; break; } }
      const gap = (nx ? nx.s : song.end) - (p ? p.e : 0), G = gap < REST_DOTS ? gap : GLOW;
      if (p && t - p.e < G) { glow(song, p, (t - p.e) / G, dec); labels.push('слово рассыпается'); }
    }
    for (const f of song.fx) {
      if (t < f.s || t >= f.e) continue;
      const tau = t - f.s, D = f.e - f.s;
      if (f.type === 'pict') { pict(f.kind, dec, tau, D); labels.push('картинка в паузе: ' + KIND_RU[f.kind]); }
      if (f.type === 'burst') { inter('ripple', dec, tau * 1.6, D * 1.6); labels.push('конец строки припева: вспышка'); }
      if (f.type === 'inter') { inter(f.kind, dec, tau, D); labels.push('пауза без слов: ' + INTER_RU[f.kind]); }
      if (f.type === 'rest') { rest(dec, tau, D, t / 500, f.lone); if (D >= REST_DOTS) labels.push('пауза между строками: точки'); }
      if (f.type === 'count') {
        const lit = 3 - Math.floor(3 * tau / D);
        for (let k = 0; k < lit; k++) sprite(dec, ['###', '###', '###'], 5 + k * 6, 11, 0.8 * clamp(tau / XF, 0, 1));
        labels.push('отсчёт до строки');
      }
      if (f.type === 'title') {
        const s = titleText(song); drawText(text, s, 25 - Math.floor(tau * 16 / 1000), 9, 1);
        labels.push('начало песни: исполнитель и название');
      }
    }
    // keep decorations off the letters: 1 LED of black around every lit letter cell
    const out = buf();
    if (inv) {
      // chorus: the whole disc lit, the letters dark; the first word of the line lands with a brighter flash
      const field = it.first && t - it.s < 120 ? 0.6 : 0.32;
      for (let i = 0; i < 625; i++) out[i] = VIS[i] ? (text[i] > 0 ? 0 : field) : 0;
      if (info) { info.item = it; info.labels = labels; }
      return out;
    }
    for (let i = 0; i < 625; i++) {
      if (!VIS[i]) continue;
      let near = false;
      const x = i % 25, y = (i / 25) | 0;
      for (let dy = -1; dy <= 1 && !near; dy++) for (let dx = -1; dx <= 1; dx++) {
        const xx = x + dx, yy = y + dy;
        if (xx >= 0 && yy >= 0 && xx < 25 && yy < 25 && text[yy * 25 + xx] > 0) { near = true; break; }
      }
      out[i] = Math.max(text[i], near ? 0 : dec[i]);
    }
    if (info) { info.item = it || null; info.labels = labels; }
    return out;
  }

  const KIND_RU = { heart: 'сердце', star: 'звезда', sun: 'солнце', moon: 'луна', fire: 'огонь', rain: 'дождь и слёзы', sea: 'море', boom: 'взрыв', money: 'деньги', blood: 'кровь', snow: 'снег и холод', note: 'музыка',
    light: 'свет', eyes: 'глаза', phone: 'телефон', clock: 'часы', car: 'дорога', sky: 'небо и птица', skull: 'череп', crown: 'корона', bolt: 'молния', smile: 'смайлик', flower: 'цветок', home: 'дом' };
  const INTER_RU = { ripple: 'круги', eq: 'эквалайзер', comet: 'комета', spiral: 'спираль', rain: 'ливень', wave: 'волна', vinyl: 'пластинка', warp: 'полёт сквозь звёзды', fireworks: 'салют', ecg: 'кардиограмма', cube: 'куб' };
  const STYLE_RU = { up: 'выезжает снизу', drop: 'падает сверху', dissolve: 'проявляется по точкам', type: 'печатается по буквам' };

  function drawItem(song, it, t, text, dec, labels) {
    const fx = song.opt.fx;
    const tau = t - it.s, D = it.e - it.s;
    // which frame of a long word
    let acc = 0, fr = it.frames[0], ft = tau, fD = D;
    for (const f of it.frames) { const d = f.f * D; if (tau < acc + d) { fr = f; ft = tau - acc; fD = d; break; } acc += d; }
    const inv = !!(fx && it.inv);
    // how the word comes in: its line's style for 150 ms; quick words and the chorus just cut in
    const E = 150, styled = fx && !inv && D >= 350 && it.style !== 'cut';
    const style = styled && tau < E ? it.style : 'cut', k = tau / E;
    let dx = 0, oy = 0, nMax = Infinity;
    const all = fr.marquee || fr.lines.join('');
    if (style === 'up') oy = Math.round(5 * (1 - k));
    if (style === 'drop') oy = -Math.round(5 * (1 - k));
    if (style === 'type') nMax = Math.max(1, Math.ceil(k * [...all].filter(c => FONT[c]).length));
    if (fx && it.ex && tau < 350) dx = [1, -1, 1, -1, 1, -1, 0][Math.floor(tau / 50)] || 0;
    if (fx && it.acc === 'boom' && tau < D - 450) dx = Math.round((hash(Math.floor(t / 60)) - 0.5) * 2);
    const one = !fr.marquee && fr.lines.length === 1;
    const sm = !!fr.small; // the small font: rows 10..14 alone, 7..11 and 13..17 on two lines
    const bounce = fx && (it.wave || it.acc === 'smile');
    const vib = fx && it.held && one && tau > 300;
    const v = (!styled && tau < 60 && !inv ? 0.55 : 1) * (it.adlib ? 0.45 : 1);
    const count = s => [...s].filter(c => FONT[c]).length;
    const dyFor = s => { const n = count(s); return i => (bounce ? Math.round(1.5 * Math.sin(t / 110 - i * 0.9)) : 0) + (vib && i === n - 1 ? Math.round(Math.sin(t / 55)) : 0); };
    const tmp = buf();
    if (fr.marquee) {
      const w = textWidth(fr.marquee), p = clamp((ft / fD - 0.15) / 0.7, 0, 1);
      drawText(tmp, fr.marquee, Math.round((25 - w) * p) + dx, 9 + oy, v, dyFor(fr.marquee), nMax);
    } else if (one) {
      const w = textWidth(fr.lines[0], sm); drawText(tmp, fr.lines[0], Math.floor((25 - w) / 2) + dx, (sm ? 10 : 9) + oy, v, dyFor(fr.lines[0]), nMax, sm);
    } else {
      const n0 = count(fr.lines[0]);
      fr.lines.forEach((s, j) => drawText(tmp, s, Math.floor((25 - textWidth(s, sm)) / 2) + dx, (j ? 13 : sm ? 7 : 5) + oy, v, dyFor(s), j ? Math.max(0, nMax - n0) : Math.min(nMax, n0), sm));
    }
    if (style === 'dissolve') for (let i = 0; i < 625; i++) if (hash(i * 7 + it.s) > k) tmp[i] = 0;
    // explosion: the word flies apart in its last 450 ms
    if (fx && !inv && it.acc === 'boom' && D > 600 && tau > D - 450) {
      const q = (tau - (D - 450)) / 450;
      for (let i = 0; i < 625; i++) if (tmp[i] > 0) {
        const x = i % 25, y = (i / 25) | 0;
        put(text, Math.round(x + (x - 12) * q * 1.4 + (hash(i) - 0.5) * q * 4), Math.round(y + (y - 12) * q * 1.4 + (hash(i + 99) - 0.5) * q * 4), tmp[i] * (1 - q * 0.7));
      }
    } else for (let i = 0; i < 625; i++) text[i] = Math.max(text[i], tmp[i]);
    if (!fx) return false;
    const tags = [];
    if (styled) tags.push('подача строки: ' + STYLE_RU[it.style]);
    if (inv) tags.push('припев: инверсия');
    if (it.acc) {
      tags.push('акцент: ' + KIND_RU[it.acc]);
      // two lines leave no room above and below: no decorations there, the full picture still comes in the pause
      if (!inv && (fr.marquee || one)) deco(it.acc, dec, tau);
    }
    if (it.acc === 'blood' && one && !inv) {
      const bot = sm ? 14 : 15, cols = []; for (let x = 0; x < 25; x++) if (tmp[bot * 25 + x] > 0) cols.push(x);
      if (cols.length) [cols[Math.floor(cols.length / 3)], cols[Math.floor(cols.length * 2 / 3)]].forEach((x, j) => {
        const L = Math.floor(Math.min(7, (tau / D) * (9 - j * 3)));
        for (let q = 0; q < L; q++) put(text, x, bot + 1 + q, q === L - 1 ? 0.9 : 0.6);
      });
    }
    if (bounce) tags.push(it.acc === 'smile' ? 'смех: буквы прыгают' : 'волна: ла-ла, оу, yeah');
    if (it.ex) tags.push('восклицание: тряска');
    if (it.q && one && !inv) { const y = 17 + Math.max(0, Math.round(7 * (1 - tau / 250))); drawText(dec, '?', 10, y, 0.7); tags.push('вопрос: знак выезжает снизу'); }
    if (it.rhyme) {
      tags.push('рифма: черта над словом');
      const tt = tau - E; // after the word has landed, so the sweep never touches a moving word
      if (one && !inv && tt >= 0 && tt < 450) {
        const w = textWidth(fr.lines[0], sm), x0 = Math.floor((25 - w) / 2) + dx, L = Math.round(w * clamp(tt / 250, 0, 1)), fade = tt < 250 ? 1 : 1 - (tt - 250) / 200;
        for (let x = x0; x < x0 + L; x++) put(dec, x, sm ? 8 : 7, 0.85 * fade);
      }
    }
    if (it.held && !it.acc && !inv) {
      const L = Math.round(11 * clamp(tau / D, 0, 1)), y = one ? 17 : sm ? 20 : 21;
      for (let x = 12 - L; x <= 12 + L; x++) put(dec, x, y, 0.55);
      tags.push(one ? 'тянется: полоса и вибрато последней буквы' : 'тянется: полоса растёт');
    }
    if (it.chorus && !inv) {
      tags.push('припев');
      if (it.first && tau < 350) RIM.forEach(([x, y]) => put(dec, x, y, 0.9 * (1 - tau / 350)));
    }
    if (fr.marquee) tags.push('длинное слово: бегущая строка');
    else if (fr.lines.length === 2) tags.push('длинное слово: две строки');
    if (it.frames.length > 1) tags.push('длинное слово: по слогам');
    if (it.raw.includes(' ')) tags.push('быстрые слова склеены');
    labels.push(...tags);
    return inv;
  }

  const api = { buildSong, frameAt, textWidth, drawText, layout, display, accentOf, FONT, SMALL, VIS, ROWS, buf, put, pict, inter, KIND_RU, INTER_RU };
  if (typeof module !== 'undefined' && module.exports) module.exports = api; else root.GM = api;
})(typeof window !== 'undefined' ? window : globalThis);
