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
    'Д': '..###/.#..#/.#..#/.#..#/.#..#/#####/#...#', 'Е': '####/#.../#.../###./#.../#.../####',
    'Ж': '#.#.#/#.#.#/.###./..#../.###./#.#.#/#.#.#', 'З': '###./...#/...#/.##./...#/...#/###.',
    'И': '#..#/#..#/#.##/#.##/##.#/##.#/#..#', 'Й': '#..#/.##./#..#/#.##/##.#/#..#/#..#',
    'К': '#..#/#..#/#.#./##../#.#./#..#/#..#', 'Л': '.###/.#.#/.#.#/.#.#/.#.#/.#.#/#..#',
    'М': '#...#/##.##/#.#.#/#.#.#/#...#/#...#/#...#', 'Н': '#..#/#..#/#..#/####/#..#/#..#/#..#',
    'О': '.##./#..#/#..#/#..#/#..#/#..#/.##.', 'П': '####/#..#/#..#/#..#/#..#/#..#/#..#',
    'Р': '###./#..#/#..#/###./#.../#.../#...', 'С': '.###/#.../#.../#.../#.../#.../.###',
    'Т': '###/.#./.#./.#./.#./.#./.#.', 'У': '#..#/#..#/#..#/.###/...#/...#/###.',
    'Ф': '.###./#.#.#/#.#.#/#.#.#/.###./..#../..#..', 'Х': '#..#/#..#/.##./.##./.##./#..#/#..#',
    'Ц': '#..#./#..#./#..#./#..#./#..#./####./...##', 'Ч': '#..#/#..#/#..#/.###/...#/...#/...#',
    'Ш': '#.#.#/#.#.#/#.#.#/#.#.#/#.#.#/#.#.#/#####', 'Щ': '#.#.#./#.#.#./#.#.#./#.#.#./#.#.#./#####./....##',
    'Ъ': '##.../.#.../.#.../.###./.#..#/.#..#/.###.', 'Ы': '#...#/#...#/#...#/###.#/#.#.#/#.#.#/###.#',
    'Ь': '#.../#.../#.../###./#..#/#..#/###.', 'Э': '###./...#/...#/.###/...#/...#/###.',
    'Ю': '#..#./#.#.#/#.#.#/###.#/#.#.#/#.#.#/#..#.', 'Я': '.###/#..#/#..#/.###/.#.#/#..#/#..#',
    'Ї': '#.#/.../###/.#./.#./.#./###', 'Є': '.###/#.../#.../###./#.../#.../.###',
    'Ґ': '..#/###/#../#../#../#../#..', 'Ў': '.##./..../#..#/#..#/.###/...#/###.',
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
  const SAME = { 'Ё': 'Е', 'І': 'I', 'A': 'А', 'B': 'В', 'C': 'С', 'E': 'Е', 'H': 'Н', 'K': 'К', 'M': 'М', 'O': 'О', 'P': 'Р', 'T': 'Т', 'X': 'Х', '0': 'О', '3': 'З' };
  const FONT = {};
  for (const k in F) FONT[k] = F[k].split('/');
  for (const k in SAME) FONT[k] = FONT[SAME[k]];
  // the small font, 5 rows tall, most letters 3 LEDs wide: for a word the big one cannot fit on one line
  const SF = {
    'А': '.#./#.#/###/#.#/#.#', 'Б': '###/#../##./#.#/##.', 'В': '##./#.#/##./#.#/##.', 'Г': '###/#../#../#../#..',
    'Д': '..###/.#..#/.#..#/#####/#...#', 'Е': '###/#../##./#../###', 'Ж': '#.#.#/#.#.#/.###./#.#.#/#.#.#', 'З': '##./..#/.#./..#/##.',
    'И': '#..#/#..#/#.##/##.#/#..#', 'Й': '.##./#..#/#.##/##.#/#..#', 'К': '#.#/#.#/##./#.#/#.#', 'Л': '.##/#.#/#.#/#.#/#.#',
    'М': '#...#/##.##/#.#.#/#...#/#...#', 'Н': '#.#/#.#/###/#.#/#.#', 'О': '###/#.#/#.#/#.#/###', 'П': '###/#.#/#.#/#.#/#.#',
    'Р': '##./#.#/##./#../#..', 'С': '.##/#../#../#../.##', 'Т': '###/.#./.#./.#./.#.', 'У': '#.#/#.#/.##/..#/##.',
    'Ф': '.###./#.#.#/.###./..#../..#..', 'Х': '#.#/#.#/.#./#.#/#.#', 'Ц': '#.#./#.#./#.#./###./..##', 'Ч': '#.#/#.#/.##/..#/..#',
    'Ш': '#.#.#/#.#.#/#.#.#/#.#.#/#####', 'Щ': '#.#.#./#.#.#./#.#.#./#####./....##', 'Ъ': '##../.#../.##./.#.#/.##.', 'Ы': '#...#/#...#/##..#/#.#.#/##..#',
    'Ь': '#../#../##./#.#/##.', 'Э': '##./..#/.##/..#/##.', 'Ю': '#.###/#.#.#/###.#/#.#.#/#.###', 'Я': '.##/#.#/.##/#.#/#.#',
    'Ї': '#.#/.../###/.#./###', 'Є': '.##/#../##./#../.##', 'Ґ': '..#/###/#../#../#..', 'Ў': '.#./#.#/.##/..#/##.',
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
  // [dy] cut back towards 0 until the box x0..x1 x y..y+h-1 moved by it is all on the disc; a box off the disc stays put
  function fitDy(x0, x1, y, h, dy) {
    const on = d => vis(x0, y + d) && vis(x1, y + d) && vis(x0, y + d + h - 1) && vis(x1, y + d + h - 1);
    if (!on(0)) return 0;
    let d = dy;
    while (d !== 0 && !on(d)) d -= d > 0 ? 1 : -1;
    return d;
  }
  // sway(i): a lasting move (a bounce, a hop on the beat) that never takes a glyph past the round edge of the disc
  function drawText(b, s, x0, y0, v, dy, n, small, sway) {
    let x = x0, i = 0;
    for (const c of s) {
      const g = (small ? SMALL : FONT)[c]; if (!g) continue;
      if (n !== undefined && i >= n) break;
      const base = dy ? dy(i) : 0;
      const oy = base + (sway ? fitDy(x, x + g[0].length - 1, y0 + base, g.length, sway(i)) : 0);
      for (let r = 0; r < g.length; r++) for (let k = 0; k < g[r].length; k++) if (g[r][k] === '#') put(b, x + k, y0 + r + oy, v);
      x += g[0].length + 1; i++;
    }
  }

  // ---------- other alphabets: everything becomes letters the font has
  // Latin letters with marks lose them (é -> e); these have no plain twin under the mark
  const FOLD = { 'ß': 'ss', 'ẞ': 'SS', 'Æ': 'AE', 'æ': 'ae', 'Œ': 'OE', 'œ': 'oe', 'Ø': 'O', 'ø': 'o', 'Ł': 'L', 'ł': 'l', 'Đ': 'D', 'đ': 'd',
    'Ð': 'D', 'ð': 'd', 'Þ': 'TH', 'þ': 'th', 'ı': 'i' };
  // Cyrillic letters of Kazakh, Serbian, Macedonian and Tajik, drawn with the nearest letters of the font
  const FOLD_CYR = { 'Ә': 'А', 'Ғ': 'Г', 'Қ': 'К', 'Ң': 'Н', 'Ө': 'О', 'Ұ': 'У', 'Ү': 'У', 'Һ': 'Х', 'Ј': 'Й', 'Љ': 'ЛЬ', 'Њ': 'НЬ', 'Ћ': 'Ч',
    'Ђ': 'ДЖ', 'Џ': 'ДЖ', 'Ѓ': 'Г', 'Ќ': 'К', 'Ѕ': 'ДЗ', 'Ӣ': 'И', 'Ӯ': 'У', 'Ҳ': 'Х', 'Ҷ': 'Ч', 'Ѐ': 'Е', 'Ѝ': 'И' };
  for (const k in FOLD_CYR) { FOLD[k] = FOLD_CYR[k]; FOLD[k.toLowerCase()] = FOLD_CYR[k].toLowerCase(); }
  // Korean: every syllable block is first consonant + vowel + last consonant (Revised Romanization, without sound changes
  // across syllables other than the last consonant moving over to a vowel: 좋아해 -> joahae, 없어 -> eopseo)
  const H_L = ['g', 'kk', 'n', 'd', 'tt', 'r', 'm', 'b', 'pp', 's', 'ss', '', 'j', 'jj', 'ch', 'k', 't', 'p', 'h'];
  const H_V = ['a', 'ae', 'ya', 'yae', 'eo', 'e', 'yeo', 'ye', 'o', 'wa', 'wae', 'oe', 'yo', 'u', 'wo', 'we', 'wi', 'yu', 'eu', 'ui', 'i'];
  const H_T = ['', 'k', 'k', 'k', 'n', 'n', 'n', 't', 'l', 'k', 'm', 'l', 'l', 'l', 'p', 'l', 'm', 'p', 'p', 't', 't', 'ng', 't', 't', 'k', 't', 'p', 't'];
  const H_LINK = ['', 'g', 'kk', 'ks', 'n', 'nj', 'n', 'd', 'r', 'lg', 'lm', 'lb', 'ls', 'lt', 'lp', 'r', 'm', 'b', 'ps', 's', 'ss', 'ng', 'j', 'ch', 'k', 't', 'p', ''];
  function hangul(s) {
    let out = '', ll = false;
    for (let i = 0; i < s.length; i++) {
      const c = s.charCodeAt(i) - 0xAC00;
      if (!(c >= 0 && c <= 11171)) { out += s[i]; ll = false; continue; }
      const l = Math.floor(c / 588), v = Math.floor(c % 588 / 28), t = c % 28;
      const n = s.charCodeAt(i + 1) - 0xAC00, nl = n >= 0 && n <= 11171 ? Math.floor(n / 588) : -1;
      out += (ll ? 'l' : H_L[l]) + H_V[v] + (nl === 11 ? H_LINK[t] : H_T[t]);
      ll = t === 8 && nl === 5; // ㄹ + ㄹ is "ll"
    }
    return out;
  }
  // Japanese kana (Hepburn); katakana is read as hiragana. Kanji cannot be read without a dictionary.
  const KANA = {};
  ('あa いi うu えe おo かka きki くku けke こko さsa しshi すsu せse そso たta ちchi つtsu てte とto なna にni ぬnu ねne のno ' +
    'はha ひhi ふfu へhe ほho まma みmi むmu めme もmo やya ゆyu よyo らra りri るru れre ろro わwa をo んn ' +
    'がga ぎgi ぐgu げge ごgo ざza じji ずzu ぜze ぞzo だda ぢji づzu でde どdo ばba びbi ぶbu べbe ぼbo ぱpa ぴpi ぷpu ぺpe ぽpo ' +
    'ゔvu ゐi ゑe ゃya ゅyu ょyo ぁa ぃi ぅu ぇe ぉo ゎwa').split(' ').forEach(p => { KANA[p[0]] = p.slice(1); });
  const hira = (s, i) => { const c = s.charCodeAt(i); return c >= 0x30A1 && c <= 0x30F6 ? String.fromCharCode(c - 0x60) : s[i] || ''; };
  function kana(s) {
    let out = '', dbl = false;
    for (let i = 0; i < s.length; i++) {
      const c = hira(s, i);
      if (c === 'ー') { const m = /[aeiou]$/.exec(out); if (m) out += m[0]; continue; } // a long vowel
      if (c === 'っ') { dbl = true; continue; }
      let r = KANA[c];
      if (r === undefined) { out += s[i]; dbl = false; continue; }
      const n = hira(s, i + 1), y = 'ゃゅょ'.indexOf(n), sv = 'ぁぃぅぇぉ'.indexOf(n);
      if (n && y >= 0 && r.length > 1 && r.endsWith('i')) { // きゃ kya, しゅ shu
        const stem = r.slice(0, -1);
        r = stem + (stem === 'sh' || stem === 'ch' || stem === 'j' ? '' : 'y') + 'auo'[y]; i++;
      } else if (n && sv >= 0) { r = (r === 'u' ? 'w' : r.slice(0, -1)) + 'aiueo'[sv]; i++; } // ファ fa, ティ ti, ウィ wi
      if (dbl && !'aeiou'.includes(r[0])) r = (r.startsWith('ch') ? 't' : r[0]) + r; // っ doubles the next consonant
      dbl = false;
      out += r;
    }
    return out;
  }
  const HAN = /[\u3400-\u9FFF\uF900-\uFAFF々〆]/;
  // What the font can show of a text in any alphabet. Russian and English come through untouched.
  function fold(raw) {
    let s = raw.normalize('NFC');
    if (!/[^\u0000-\u007F\u0401\u0410-\u044F\u0451]/.test(s)) return s;
    // a word with Chinese characters cannot be read out: it is left out whole
    s = kana(hangul(s.split(' ').map(w => HAN.test(w) ? '' : w).join(' ')));
    let out = '';
    for (const c of s) {
      if (FOLD[c] !== undefined) out += FOLD[c];
      else if ((c >= '\u00C0' && c <= '\u024F') || (c >= '\u1E00' && c <= '\u1EFF')) {
        const b = c.normalize('NFD').replace(/[\u0300-\u036F]/g, '');
        if (/^[A-Za-z]+$/.test(b)) out += b;
      } else out += c;
    }
    return out;
  }

  // ---------- text cleanup
  const HOMO = { 'A': 'А', 'B': 'В', 'C': 'С', 'E': 'Е', 'H': 'Н', 'K': 'К', 'M': 'М', 'O': 'О', 'P': 'Р', 'T': 'Т', 'X': 'Х', 'Y': 'У' };
  function display(raw) {
    let s = fold(raw).toUpperCase().replace(/Ё/g, 'Е');
    // LRCLIB texts mix in Latin look-alikes ("умиpай", "пeсни"): inside a Cyrillic word they become Cyrillic
    s = s.split(' ').map(w => /[А-ЯІЇЄҐЎ]/.test(w) ? w.replace(/[ABCEHKMOPTXY]/g, c => HOMO[c]) : w).join(' ');
    const q = s.includes('?'), ex = s.includes('!'), dots = /\.\.\.|…/.test(raw);
    s = s.replace(/[’`]/g, "'").replace(/[^А-ЯІЇЄҐЎA-Z0-9\-' ]/g, '').replace(/(^|\s)'+|'+(\s|$)/g, '$1$2').replace(/\s+/g, ' ').replace(/^-+|-+$/g, '').trim();
    return { s, q, ex, dots };
  }
  const low = s => s.toLowerCase().replace(/ё/g, 'е');
  const VOW = new Set('АЕИОУЫЭЮЯІЇЄAEIOUY');
  const syll = s => Math.max(1, [...fold(s).toUpperCase().replace(/Ё/g, 'Е')].filter(c => VOW.has(c)).length);

  // ---------- long words
  const HY = 4; // '-' is 3 wide + 1 gap
  // break before position p, with a penalty (0 best); null where Russian hyphenation forbids it
  function breakPen(s, p) {
    const L = s.slice(0, p), R = s.slice(p);
    if (![...L].some(c => VOW.has(c)) || ![...R].some(c => VOW.has(c))) return null;
    if ('ЬЪЙЎ'.includes(s[p])) return null;
    const a = s[p - 1], b = s[p];
    if (a === '-' || a === ' ') return 0;
    if (b === '-' || b === ' ' || b === "'" || a === "'") return null;
    const va = VOW.has(a), vb = VOW.has(b);
    if (!va && vb) return null;            // ХОЧ|ЕШЬ: a consonant never leaves its vowel
    if (va && !vb) return VOW.has(s[p + 1] || '') ? 0 : 2.5; // ПО|ЖА best; ТО|ЛЬКО, ЗВЕ|ЗДЫ poor
    if (!va && !vb) return 'ЬЙЎ'.includes(a) || a === b ? 0 : 1; // ТОЛЬ|КО, ГРУП|ПА best; СЛАД|КИХ fair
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
  // three lines of the small font, a word with no space only: rows 4..8, 10..14, 16..20 hold 19, 25 and 19 LEDs of the disc;
  // the middle line the widest, like the disc. Before a marquee: the whole word at once beats it going past in pieces.
  const THREE_ROWS = [4, 10, 16], THREE_W = [19, 25, 19];
  function threeLines(s) {
    if (s.includes(' ')) return null;
    const br = breaks(s).filter(p => breakPen(s, p) <= 1);
    let best = null;
    for (let i = 0; i < br.length; i++) for (let j = i + 1; j < br.length; j++) {
      const parts = [s.slice(0, br[i]), s.slice(br[i], br[j]), s.slice(br[j])];
      if (parts.some(q => q.replace(/-/g, '').length < 2)) continue;
      const w = parts.map(q => textWidth(q, true));
      if (w.some((x, k) => x > THREE_W[k])) continue;
      const sc = Math.max(...w) - Math.min(...w) + (breakPen(s, br[i]) + breakPen(s, br[j])) * 10 + Math.max(0, w[0] - w[1]) + Math.max(0, w[2] - w[1]);
      if (!best || sc < best.sc) best = { parts, sc };
    }
    return best && best.parts;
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
    if (mode === 'mix') { const v = threeLines(text); return [v ? { lines: v, f: 1, small: true } : { marquee: text, f: 1 }]; }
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
    ['broken', /^бол(ь|ью|и|ит|ят|ела|ело|ел|ьно|ьнее|ьней)$|^(hurts?|hurting|pain|painful|heartbreak|heartbreaks|heartbreaker|heartbroken|heartache|heartaches)$/],
    ['heart',/^(baby|babe)$|^детк(а|и|у|ой|е)$|^малыш(ка|ки|ку|кой)?$|люб|сердц|сердеч|поцел|целу|целов|обним|обнял|обнима|объят|^нежн|^мил(ая|ый|ой|ую)$|^родн(ая|ой|ую)$|^(lov(e|es|ed|er|ers|ing|in|ely|ey|esick)|hearts?|heart(beat|beats|break|breaks|broken|less)|kiss(es|ed|ing|in)?|hug(s|ged|ging)?|darling|sweetheart|valentine)$/,
      /^люб(ой|ая|ое|ые|ого|ому|ым|ых|ую|ом|ыми)$|любопыт/],
    ['star', /звезд|^(stars?|starry|starlight|starlit|stardust|superstar)$/],
    ['sun', /^тепл(о|ый|ая|ое|ые|ым|ом|ее|ого|ую)$|^(warm|warmer|warmth)$|солн|рассвет|^зар(я|и|ю|ей)$|закат|^(suns?|sunny|sunshine|sunlight|sunset|sunsets|sunrise|sunrises|daylight|summer)$/],
    ['moon', /^(пол|полу)?ноч|^лун(?!к)|^(сон|сны|снах|снов|сне|сном|снам)$|сонн|бессон|^(у|за|вы|про|по)?сп(ать|лю|ишь|ит|им|ите|ят|ал|ала|али|и)$|^(у|за)?сн(ул|ула|ули|уть|у|ешь|ет|ем|ете)$|засып|^сни(тся|лась|лся|лось|шься|лись)$|колыбел|^(moons?|moonlight|moonlit|nights?|nighttime|tonight|midnight|asleep|sleep|sleeps|sleeping|sleepin|sleepy|sleepless|slept|dreams?|dreaming|dreamin|dreamed|dreamt|dreamer|dreamers|dreamy|lullaby)$/],
    ['fire', /^горяч|^страст|^(passion|passionate)$|^огн|^огон|пламя|пламен|пожар|^жар|^жгу|^жжет|^жечь|искр|пыла|^(с|за|до|про|раз|об)?гор(ю|ит|им|ишь|ят|ел|ела|ели|еть|и)$|сгора|догора|зажига|зажг|^костр|^костер|^(fires?|fired|firework|fireworks|fireball|burn|burns|burned|burning|burnin|burnt|flames?|blaze|blazing|heat|hot|hotter|hottest|sparks?|sparkle|sparkles|sparkling|ignite)$/,
      /искрен/],
    ['rain', /дожд|ливн|^ливен|слез|плак|плач|рыда|^гроз|^(rain|rains|raining|rainin|rainy|raindrop|raindrops|tears?|teardrop|teardrops|cry|cries|cried|crying|cryin|storms?|stormy|weep|weeps|weeping|wept)$/,
      /^слез(ай|ть|ла|ли|ь|ешь|ет|ают)$|^гроз(ит|ишь|ят|ил|ила)$|^подожд|^дожд(усь|ешься|ется|емся|утся|аться|ись|ался|алась|ались)$/],
    ['sea', /^мор(е|я|ю|ем|ей|ям|ях|ями|ск)|океан|^волн(а|ы|у|ой|е|ам|ами|ах)?$|парус|^прибо|^(seas?|seaside|oceans?|waves?|sail|sails|sailing|sailin|sailor|sailors|tides?|shore|beach|surf|surfing)$/],
    ['boom', /взорв|взрыв|бомб|^(бах|бум)$|динамит|^(boom|bombs?|explode|explodes|exploded|exploding|explosion|dynamite|bang)$/],
    ['money', /деньг|денег|денеж|^бабк|^бабл|^бабос|^кэш|^лаве$|^доллар|^бакс|^рубл(ь|я|ей|ями|ях)$|^миллион|^миллиард|^богат|^золот|^(money|cash|dollars?|rich|richer|gold|golden|racks|bling|millions?|billions?|millionaire)$/],
    ['blood', /^кров(ь|и|ью|ей|ав|оточ|иночк|инк)|окровав|^(blood|bloody|bloodline|bleed|bleeds|bleeding|bleedin|bled)$/],
    ['snow', /^снег|^холод|^стуж|снеж|^вьюг|^метел|^зим|^мороз|сугроб|^лед$|^льд|^(snow|snows|snowing|snowy|snowflake|snowflakes|snowfall|winter|ice|icy|freeze|freezing|frozen|cold|colder)$/],
    ['light', /^свет(а|у|е|ом|ит|ят|ишь|ла|ло|лый|лая|лое|лые|лой)?$|^ярк|ослеп|сия(ет|ют|ешь|ние|ть)|^(light|lights|shine|shines|shining|shinin|bright|brighter|blind|blinded|blinding|glow|glowing)$/],
    ['eyes', /^вид(еть|ел|ела|ели|им|ите|ят|но)$|^увид|^лиц(о|а|у|ом|е)$|^(see|sees|seeing|seen|saw|face|faces)$|^глаз|^взгляд|^(по)?смотр|^гляж|^гляд|^(вижу|видишь|видит)$|^(eyes?|look|looks|looking|lookin|stare|staring|watch|watching)$/],
    ['phone', /звони|звонок|звонк|^позвон|телефон|^мобил|айфон|^(call|calls|calling|callin|called|phone|phones|telephone|ringing)$/],
    ['clock', /^момент|^мгновен|^(moments?)$|^врем|^час(ы|ов|ам|ики)$|^минут|^секунд|^тик-так$|^(time|times|clock|clocks|tick|minute|minutes|second|seconds|hour|hours)$/],
    ['car', /^лимузин|^такси$|^мерседес|^ламбо|^порш|^феррари|^(limo|limousine|taxi|bmw|benz|mercedes|lambo|lamborghini|porsche|ferrari)$|^машин|^тачк|^гон(им|ю|ишь|ит|ят)$|^мчим|^мчусь|^(еду|едем|едешь|едет|едут)$|^трасс|^дорог(а|у|е|и)$|^руль|^(car|cars|drive|drives|driving|drivin|ride|riding|ridin|road|roads|highway|speed)$/],
    ['sky', /^неб(о|а|е|у|ом)$|небес|^(у|по|за|при|вз|от)?лет(ать|аю|аешь|ает|аем|ают|ала|ал|им|ит|ишь|ели|ела|ел)$|^лечу$|полет|^взлет|^птиц|^крыл|^(sky|skies|fly|flies|flying|flyin|flew|wings?|birds?)$/],
    ['skull', /смерт|^кладбищ|^могил|^(у|по)?мр(у|ешь|ет|ем|ут|и)$|^умир|^умер|^убь[юе]|^убит|^убил|^мертв|^(die|dies|died|dying|dead|death|kill|kills|killed|killing|killin)$/],
    ['crown', /корол|^цар(ь|я|ю|ица|ицу|ицей|ство)$|принц|^(king|kings|queen|queens|crown|prince|princess)$/],
    ['bolt', /молни|^гром|^(lightning|thunder|thunderstruck)$/, /^громк|^громч/],
    ['smile', /^рад(а|ы)?$|^радост|^весел|^(fun|funny|glad|joy)$|улыб|^хорошо$|^счаст(ь|л)|^(happy|happiness)$|^смех|^смеш|^смея|^смеюсь|^ха(-?ха)+$|^(smile|smiles|smiling|smilin|laugh|laughs|laughing|laughin|haha|lol)$/],
    ['flower', /^цвет(ы|ок|очек|ов|ами|ах|ет|ут)$|^роз(а|ы|у|ой|ами)$|^букет|^(flowers?|roses?|bloom|blooming)$/],
    ['home', /^двер(ь|и|ью|ей|ям)$|^(doors?)$|^дом(а|ой|е|у|ом|ах)?$|^(home|house)$/],
    ['note', /^бит$|^басы?$|^диджей|^(beat|beats|bass|dj)$|музык|^(ла|ля|на|la|na)(-(ла|ля|на|la|na)){2,}$|^пластин|^дискотек|^вечерин|^тусовк|^(party|parties|partying|vinyl|disco)$|^песн|^песен|^мелоди|^трек|^припев|^гитар|^(пою|поем|петь|пел|пела|пели|пой|пойте)$|^спо[йю]|^спел|^(music|songs?|sing|sings|singing|singin|sang|sung|melody|rhythm|guitar|radio|tune)$/],
    ['angel', /ангел|^ра(й|я|ю|ем|е)$|^свят|^бог(а|у|ом|и)?$|^боже$|^господ|^молит|^молю(сь)?$|^(angels?|heavens?|heavenly|holy|gods?|pray|prays|praying|prayin|prayer|prayers|halo|hallelujah|amen|saint|bless|blessed|blessing)$/],
    ['devil', /дьявол|^демон|^черт(а|у|и|ей|ом|овски)?$|^ад(а|у|е|ом)?$|^адск|сатан|^бес(ы|а|ов|ом)?$|^грех|^греш|^(devils?|demons?|hell|sins?|sinner|sinners|sinning|evil|satan|wicked|lucifer|hellfire)$/],
    ['cat', /^кот(а|у|ом|е|ы|ов|ик|ики|ика|енок|енка|ята)?$|^кош(ка|ки|ку|кой|ке|ек|ечка|ак)$|^кис(а|ка|ки|ку)$|^кис(-кис)+$|^мяу$|^мур(-?мур)*$|^(cats?|kitty|kitten|kittens|meow|pussycat|purr)$/],
    ['ghost', /призрак|привиден|^вампир|^(vampires?)$|^(ghosts?|ghostly|haunt|haunts|haunted|haunting|spooky|boo|phantom|phantoms)$/],
    ['rocket', /космос|космич|космонавт|^ракет|галактик|вселенн|^орбит|^марс(а|е|у|ом)?$|невесом|^(space|rockets?|galaxy|galaxies|universe|cosmos|cosmic|orbit|astronaut|spaceship|mars|rocketman|spaceman)$/],
    ['globe', /^мир(а|у|е|ом|ы|ов)?$|^земл(я|и|ю|е|ей)$|^планет|^глобус|^(worlds?|earth|globe|planets?|worldwide)$/],
    ['game', /^игр(а|ы|у|е|ой|ам|ах|ать|аю|аешь|ает|аем|ают|ай|айте|ал|ала|али|ок|оки|ока)$|^игруш|^сыгра|^поигра|^проигра|^выигра|^геймер|^(games?|gamer|play|plays|playing|playin|played|players?|arcade|win|wins|winning|winner|lose|loser|level)$/],
    ['code', /^код(а|у|ом|е|ы)?$|хакер|матриц|компьютер|^интернет|^онлайн|^робот|^цифр|^сет(ь|и|ью|ей|ях)$|^пиксел|^(codes?|hackers?|matrix|computers?|internet|online|digital|robots?|cyber|pixels?|data|wifi|download|algorithm)$/],
    ['tree', /^елк|^елоч|новогод|рождеств|^санта|^гирлянд|^(christmas|xmas|santa|mistletoe|jingle|noel)$/],
    ['gift', /^подар|^праздн|^сюрприз|^рождени|^юбиле|^торт|^(gifts?|presents?|birthday|birthdays|surprise|celebrate|celebration|holiday|holidays|cake)$/],
    ['radar', /^ищ(у|ешь|ет|ем|ут|и|ите)$|^иска(л|ла|ли|ть)$|^най(ду|дешь|дет|дем|дут|ди|ти)$|^наш(ел|ла|ли)$|^поиск|^разыщ|^отыщ|^(search|searching|searchin|searched|find|finds|finding|findin|found|seek|seeking|radar)$/],
    ['smoke', /^дым|^кур(ю|ишь|ит|им|ят|ить|ил|ила)$|сигарет|^туман|^кальян|^пепел|^пепл|^(smokes?|smoking|smokin|smoked|smoky|cigarettes?|fog|foggy|mist|misty|haze|hazy|ashes|vape)$/],
    ['glass', /^вин(о|ом)$|^водк|^виски$|^шампанск|^пив(о|а|у|ом|е)$|^бокал|^коктейл|^коньяк|^текил|^тост(а|ы|ом)?$|^пь(ю|ем|ешь|ет|ют)$|^напь|^выпь|^выпи(л|ла|ли|ть|в)$|^налива|^налей|^(drink|drinks|drinking|drinkin|drank|wine|whiskey|whisky|vodka|champagne|tequila|beers?|liquor|booze|alcohol|cocktails?|cheers|toast)$/],
    ['dog', /^(соба(ка|ки|ку|ке|кой|чка|чки|чку)|пес|пса|псу|псы|псом|псов|песик|щен(ок|ка|ки|ят|ята)|гав|гав-гав)$|^(dogs?|doggy|puppy|puppies|pup|woof|bark|barking|hound)$/],
    ['bfly', /бабоч|мотыл|^(butterfly|butterflies|moth)$/],
    ['gem', /^кольц(о|а|ом|е|ами|ах)$|^(rings?)$|бриллиант|^алмаз|^брюлик|кристалл|драгоценн|^жемчу|^(diamonds?|gem|gems|jewel|jewels|jewelry|crystal|crystals|pearl|pearls|ruby|emerald)$/],
    ['lips', /^губ(ы|ам|ами|ах|ки)?$|^помад|^(lips?|lipstick|lipgloss)$/],
    ['plane', /самолет|аэропорт|^рейс|^пилот|^(planes?|airplanes?|aeroplane|jet|jets|airport|flight|flights|pilot|takeoff)$/],
    ['coffee', /^кофе|^капучин|^латте$|^эспрессо|^ча(й|я|ю|ем|е)$|^чаш(ка|ки|ку|ке|ечка)$|^(coffee|cappuccino|latte|espresso|tea|cup|mug|caffeine)$/],
    ['camera', /^фото|^камер(а|ы|у|е|ой)$|^кадр|^селфи|^снимок|^снимк|^объектив|^(photos?|photograph|photographs|camera|cameras|selfie|selfies|polaroid|paparazzi|snapshot)$/],
    ['dice', /^удач|^карт(ы|ам|ах)$|^везет$|^повезет$|^повезло$|^везуч|^шанс|^казино|^ставк|^азарт|^рулетк|^(luck|lucky|unlucky|chance|chances|dice|gamble|gambling|gambler|bet|bets|casino|jackpot|roulette|poker)$/, /^шансон/],
    ['inf', /навсегда|^вечн|навечно|навеки|бесконечн|^(forever|eternal|eternity|infinite|infinity|endless|always|evermore|forevermore)$/],
    // 13.12.2026, from the owner's playlist: words sung in many songs that had no picture
    ['wish', /^хоч(у|ешь|ет)$|^хот(им|ите|ят|ел|ела|ели|елось|еть)$|^жела(ю|ешь|ет|ем|ют|ние|ния|нье|ний)$|^мечт|^(want|wants|wanted|wanna|wish|wishes|wishing|wished|desire)$/],
    ['sad', /^груст|^грущ|^печал|^тоск|^скуча|^скучн|^уныл|^(sad|sadder|saddest|sadness|blue|blues|sorrow|gloomy|depressed|depression)$/],
    ['alone', /^одинок|^одиноч|^(один|одна|одни|одну)$|^(alone|lonely|loneliness|lonesome|solo)$/],
    ['ear', /^слуша|^послуша|^прослуша|^слыш|^услыш|^звук|^наушник|^(listen|listens|listening|listenin|listened|hear|hears|hearing|heard|sound|sounds|headphones|earphones)$/],
    ['disco', /^танц|^танец$|^пляс|^пляш|^тверк|^клуб(а|е|у|ы|ом)?$|^(dance|dances|danced|dancer|dancers|dancing|dancin|dancefloor|club|clubs|clubbing)$/],
    ['mail', /^письм|^пиш(у|ешь|ет|ем|ут|и|ите)$|напиш|^написа|^писа(л|ла|ли|ть)$|^сообщени|^смс|^конверт|^(letters?|message|messages|mail|email|write|writes|writing|wrote|written|texting|texted|postcard|envelope)$/],
  ];
  // Tricks: the meaning of the word changes how its own letters behave. Same rule format as ACC; a word can have a picture too.
  const TRICKS = [
    ['glitch', /глюк|глюч|^сбой$|^сбо(я|ю|ем|и)$|^ошиб|^помех|^глитч|безум|сумасш|^ума$|^псих|^(glitch|glitches|glitchy|errors?|static|crazy|insane|insanity|psycho|madness|malfunction)$/],
    ['crack', /^разби|^разобь|^разбе(й|йте)$|^слом|^полома|^поломк|осколк|трещин|^вдребезги$|^(broken|break|breaks|breaking|breakin|broke|shatter|shattered|cracks?|cracked|smash|smashed)$/, /^разбир|^разбег|^разбеж/],
    ['fall', /^тон(у|ешь|ет|ем|ут)$|^утону|^(drown|drowning|sink|sinking)$|^пада|^паден|^упа(л|ла|ли|ду|дешь|дет|дем|сть|ди)$|^вниз$|^(fall|falls|falling|fallin|fallen|fell|down|drop|drops|dropped|dropping|droppin)$/],
    ['rise', /^вверх$|^ввысь$|^выше$|^поднима|^подними|^подня|^(high|higher|highest|rise|rises|rising|risin|raise|above|upward)$/],
    ['echo', /^эх(о|ом|а)$|^снова$|^опять$|^вновь$|^повтор|^(echo|echoes|echoing|again|repeat|repeating|replay|rewind)$/],
    ['mirror', /зеркал|^отраж|^(mirrors?|reflection|reflections|reflect)$/],
    ['wind', /^уход(и|ишь|ит|ят)$|^уйд(у|ешь|ет|и|ите)$|^ушл(а|и)$|^ушел$|^(leave|leaves|leaving|leavin)$|^ветер|^ветр|^ду(ет|ют|ло|л)$|^исчез|^пропа(л|ла|ли|ду|дешь|дет|сть)$|^пропада|растворя|^раствори|^испар|^(winds?|windy|blow|blows|blowing|blowin|blown|breeze|gone|vanish|vanished|disappear|disappeared|fade|fades|fading|fadin|faded|dust)$/, /^ветеран/],
    ['flip', /круж|^верт|^крут(ит|ится|ишь|ят|ятся|и|ись)$|^вокруг$|^кругом$|карусел|^(spin|spins|spinning|spinnin|spun|round|around|turn|turns|turning|turnin|twist|twisted|carousel|roll|rolling|rollin)$/, /^кружев|^кружк|^вертик/],
    ['drunk', /пьян|^кайф|^хмел|^(drunk|drunken|tipsy|wasted|dizzy|stoned|hangover)$/],
    ['whisper', /^тих(о|ий|ая|ое|ие|онько|онечко)$|^тише$|^тишин|шепот|шепч|шепн|^молч|^(quiet|quietly|silence|silent|silently|whisper|whispers|whispering|whispered|hush|shh|shhh)$/],
    ['loud', /^громк|^громч|^крич|^крик|^ору$|^ор(ать|ешь|ет|ем|ут|и|ал|ала)$|^вопл|^(loud|louder|loudest|scream|screams|screaming|screamin|screamed|shout|shouts|shouting|shouted|yell|yelling|roar)$/],
    ['fast', /^быстр|^скор(ей|ее|ость|ости|остью)$|^бег(у|и|ом|ать|ите)$|^беж(ать|им|ит|ишь|ал|ала|али)$|^убега|^побеж|^спеш|^(run|runs|running|runnin|ran|fast|faster|fastest|rush|rushing|hurry|quick|quickly|runaway)$/],
    ['wait', /^жд(у|ешь|ет|ем|ете|ут|ал|ала|али|ать|и|ите)$|^подожд|^дожд(усь|ешься|ется|емся|утся|аться|ись|ался|алась|ались)$|^ожида|^(wait|waits|waiting|waitin|waited)$/],
    ['jump', /^прыг|^прыж|^скач|^подпрыг|^(jump|jumps|jumping|jumpin|jumped|bounce|bounces|bouncing|bouncin|hop|hopping)$/],
    ['grow', /^больш|^огромн|^гигант|^раст(у|ешь|ет|ем|ут|и)$|^вырос|^вырасти|^(big|bigger|biggest|huge|giant|grow|grows|growing|grew|grown|large|larger|massive|enormous)$/, /^больше$|^большинств/],
    ['shrink', /^маленьк|^мал(а|о|ы)?$|^мелк|^крош|^кроха$|^чуть-чуть$|^капельк|^далек(о|ий|ая|ие)?$|^вдал(и|ь)$|^(little|small|smaller|tiny|mini|shrink|shrinking|petite|far|away|distant|faraway)$/],
    ['shiver', /^дрож|^задрож|^трясет|^трясу|^трепе(т|щ)|^озноб|^мурашк|^(shiver|shivers|shivering|tremble|trembles|trembling|shake|shakes|shaking|shook|shaky|quiver|goosebumps|chills)$/],
    ['melt', /^та(ю|ешь|ет|ем|ют|й|ял|яла|яли)$|^раста(ю|ешь|ет|ял|яла|яли|ем|ют|й)$|^плав(люсь|ишься|ится|ит|ятся)$|^расплав|^(melt|melts|melting|melted|molten|dripping|drip|drips)$/],
    ['slice', /^реж(у|ешь|ет|ут|ь|ем)$|^резать$|^разрез|^порез|^нож(а|ом|и|ей|ами)?$|^лезви|^остр(ый|ая|ое|ые|о|ее)$|^бритв|^(cut|cuts|cutting|knife|knives|slice|sliced|blade|blades|razor|sharp|scissors|slash)$/],
    ['join', /^держ(и|у|ать|ишь|ит|им|ите|ал|ала)$|^(hold|holds|holding|holdin|held)$|^вместе$|^вдвоем$|^рядом$|^объедин|^соедин|^(together|united|unite|join|joined)$/],
    ['part', /^проща(й|йте|юсь|емся|ние|нье|ния|лись|лся|лась|ться)$|^расста|^разлук|^врозь$|^порознь$|^пока-пока$|^(goodbye|goodbyes|bye|bye-bye|farewell|apart|separate|separated|parting|adios)$/],
    ['pulse', /^жить$|^прожи(ть|ву|л|ла|ли)$|^выжи(ть|ву|л|ла|ли)$|^жив(у|ешь|ет|ем|ут|и|ой|ая|ые|ы)?$|^жизн|^пульс|^дыш|^бь(ется|ются)$|^(alive|live|lives|living|life|pulse|breathing|breathe|breath)$/],
    ['flicker', /^темн|^тьм(а|ы|у|е|ой)$|^мрак|^тен(ь|и|ью|ей|ями)$|^неон|^мерца|^мига|^(dark|darker|darkness|shadow|shadows|neon|flicker|flickering|blackout|dim|gloom)$/],
    ['back', /^назад$|^обратно$|^наоборот$|^верн(усь|ись|ется|емся|и|ите|у|ешь|уть|уться|улся|улась|улись)$|^возвращ|^(back|backwards|backward|reverse|return|returns|returning|returned)$/],
  ];
  // Counting: a number word next to its neighbour number ("раз, два, три", "three, two, one") is drawn as a big digit.
  const NUM = { 'ноль': 0, 'раз': 1, 'один': 1, 'одна': 1, 'два': 2, 'две': 2, 'три': 3, 'четыре': 4, 'пять': 5, 'шесть': 6, 'семь': 7, 'восемь': 8, 'девять': 9, 'десять': 10,
    'zero': 0, 'one': 1, 'two': 2, 'three': 3, 'four': 4, 'five': 5, 'six': 6, 'seven': 7, 'eight': 8, 'nine': 9, 'ten': 10 };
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
  const tokens = s => low(s).replace(/[^a-zа-яіїєґў\- ]/g, '').split(/\s+/).map(t => t.replace(/^-+|-+$/g, '')).filter(Boolean);
  function accentOf(raw, lineText) {
    const line = tokens(lineText || raw);
    let acc = null, wave = false, trick = null;
    for (const t of tokens(raw)) {
      if (!acc) for (const [k, yes, no] of ACC) if (yes.test(t) && !(no && no.test(t))) { acc = k; break; }
      if (!trick) for (const [k, yes, no] of TRICKS) if (yes.test(t) && !(no && no.test(t))) { trick = k; break; }
      if (isWaveTok(t, line) || DANCE.test(t)) wave = true;
    }
    return { acc, wave, trick };
  }

  // ---------- song: lines with word timing -> items (what is on the matrix when) + fx (pictures, interludes)
  const MIN_SHOW = 240;
  const STYLES = ['cut', 'up', 'drop', 'dissolve', 'type', 'wipe', 'cascade', 'curtain'];
  // marquee: 450 ms plus 22 ms for every LED that has to scroll past (about 45 LED/s at most)
  function readTime(it) {
    const f = it.frames;
    if (f.length > 1) return f.length * 260;
    if (f[0].marquee) return 450 + (textWidth(f[0].marquee) - 25) * 22;
    if (f[0].small) return f[0].lines.length === 3 ? 650 : f[0].lines.length === 2 ? 520 : 250;
    if (f[0].lines.length === 2) return 420;
    return 0;
  }
  // the song's own pace: ms a syllable on its tighter lines (a fifth of the lines go faster), for lines without word times
  function songPace(lines, end) {
    const r = [];
    lines.forEach((l, i) => {
      const n = i + 1 < lines.length ? lines[i + 1].s : end, sy = l.text.split(/\s+/).filter(Boolean).reduce((a, t) => a + syll(t), 0);
      if (sy >= 3) r.push((n - l.s) / sy);
    });
    r.sort((a, b) => a - b);
    return r.length ? clamp(r[Math.floor(r.length * 0.2)], 140, 420) : 230;
  }
  // [grid]: the beat heard in the song ({ p: period, a: one beat }, song time). Then a line without word times is sung on it:
  // a syllable a step (the subdivision of the beat nearest the song's pace, smaller when the line would not fit), every word
  // after the first on the beat's own grid. A guess either way, but the words change in time with the music.
  function estimateWords(l, nextS, grid, pace) {
    const toks = l.text.split(/\s+/).filter(Boolean);
    if (grid && grid.p > 0) {
      const sy = toks.map(t => syll(t)), n = sy.reduce((a, b) => a + b, 0), room = nextS - l.s - 150, P = grid.p;
      let step = P / 4;
      for (const c of [P / 2, P, P * 2]) if (Math.abs(Math.log(c / pace)) < Math.abs(Math.log(step / pace))) step = c;
      while (step * n > room && step > P / 4 + 1) step /= 2;
      if (step * n <= room) {
        const out = []; let s = l.s, prev = -Infinity;
        toks.forEach((t, i) => {
          let at = i ? grid.a + Math.round((s - grid.a) / step) * step : l.s;
          at = Math.min(nextS - 200, Math.max(at, prev + 1));
          out.push({ raw: t, s: Math.round(at) }); prev = at; s += step * sy[i];
        });
        return { words: out, end: Math.round(s) };
      }
    }
    const wts = toks.map(t => syll(t) + 0.6), sum = wts.reduce((a, b) => a + b, 0);
    const total = Math.min(nextS - l.s - 150, Math.max(1200, toks.reduce((a, t) => a + syll(t), 0) * 230 + 300));
    let s = l.s; const out = [];
    toks.forEach((t, i) => { out.push({ raw: t, s: Math.round(s) }); s += total * wts[i] / sum; });
    return { words: out, end: Math.round(s) };
  }
  // a word written in capitals inside an ordinary line is shouted
  const isCaps = w => w === w.toUpperCase() && w.replace(/[^A-Za-zА-Яа-яЁёІЇЄҐЎіїєґў]/g, '').length >= 2;
  // "п-п-прощай" -> "прощай" and how many times the first letter stutters
  function unstutter(raw) {
    let n = 0;
    const out = raw.split(' ').map(w => { const m = /^(([a-zа-яіїєґў])-)+(?=\2)/.exec(low(w)); if (!m) return w; n = Math.max(n, m[0].length / 2); return w.slice(m[0].length); }).join(' ');
    return { raw: out, n };
  }
  function buildSong(src, opt) {
    // other alphabets are folded once, here: everything below sees only letters the font has
    const lines = src.lines.filter(l => l.text).map(l => Object.assign({}, l, { text: fold(l.text), w: l.w && l.w.map(([r, t]) => [fold(r), t]) })).filter(l => l.text.trim());
    const key = l => low(l.text).replace(/[^a-zа-яіїєґў ]/g, '').replace(/\s+/g, ' ').trim();
    const cnt = {}; lines.forEach(l => { cnt[key(l)] = (cnt[key(l)] || 0) + 1; });
    const end = src.end;
    const lineItems = [], pace = songPace(lines, end);
    lines.forEach((l, li) => {
      const nextS = li + 1 < lines.length ? lines[li + 1].s : end;
      let words, lineEnd;
      if (opt.wordSync && l.w && l.w.length) { words = l.w.map(([raw, s]) => ({ raw, s })); lineEnd = l.e || 0; }
      else { const e = estimateWords(l, nextS, opt.grid, pace); words = e.words; lineEnd = e.end; }
      // backing vocals in parentheses, "(oh)", "(Hey, hey, hey)": drawn at half brightness
      let paren = false;
      words.forEach(w => { const open = w.raw.includes('('); w.adlib = paren || open; if (open) paren = true; if (w.raw.includes(')')) paren = false; });
      words.forEach((w, i) => {
        if (i + 1 < words.length) w.e = words[i + 1].s;
        else w.e = Math.min(nextS - 20, Math.max(w.s + 150, Math.min(nextS - 80, w.s + 2500, Math.max(lineEnd, w.s + 700))));
      });
      const items = [], lineCaps = l.text === l.text.toUpperCase();
      for (let i = 0; i < words.length; i++) {
        let raw = words[i].raw, s = words[i].s, e = words[i].e; const adlib = words[i].adlib;
        // too quick to read alone ("А я не" in 80 ms): glue to the next word while they still fit one picture, small or on two
        // lines if need be (a quick rock line left words on for 100 ms, two or three frames)
        const onePicture = r => { const f = layout(display(r).s, opt.mode || 'chunks'); return f.length === 1 && !f[0].marquee; };
        while (e - s < MIN_SHOW && i + 1 < words.length && onePicture(raw + ' ' + words[i + 1].raw)) {
          raw += ' ' + words[i + 1].raw; e = words[i + 1].e; i++;
        }
        // "п-п-прощай": the stutter is played by the first letter, the word itself is drawn whole
        const stut = unstutter(raw); raw = stut.raw;
        const d = display(raw);
        if (!d.s) continue;
        const a = accentOf(raw, l.text), run = /([A-ZА-ЯІЇЄҐЎ])\1{2,}/.exec(d.s); // "ДАААА": the held letter rides a wave
        items.push({ raw, text: d.s, q: d.q, ex: d.ex, dots: d.dots, adlib, s, e, acc: a.acc, wave: a.wave, trick: a.trick, line: li, chorus: cnt[key(l)] > 1,
          stut: stut.n, caps: !lineCaps && raw.split(' ').every(isCaps), run: run && !d.s.includes(' ') ? [run.index, run.index + run[0].length] : null });
      }
      if (!items.length) return;
      items[0].first = true; items[items.length - 1].last = true;
      // a mirror word needs the room under it for its reflection: a marquee, never two lines
      items.forEach(it => { it.frames = layout(it.text, it.trick === 'mirror' && opt.mode === 'mix' ? 'marquee' : opt.mode || 'chunks'); });
      // a word too short to read takes time from the next one ("Я" 50 ms before "взорву") while that one stays readable too;
      // in a run of quick words each one hands the delay on to the next
      for (let i = 0; i + 1 < items.length; i++) {
        const it = items[i], nx = items[i + 1], need = MIN_SHOW - (it.e - it.s);
        if (need > 0 && nx.e - nx.s - need >= MIN_SHOW) { it.e += need; nx.s += need; }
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
      // a patter line (five to nine quick words): a row of dots under the words counts them off
      if (items.length >= 5 && items.length <= 9 && (items[items.length - 1].s - items[0].s) / (items.length - 1) <= 330) items.forEach((it, i) => { it.seq = { i, n: items.length }; });
      lineItems.push(items);
    });
    // every line comes in its own way; a chorus line is drawn inverted; the last word of a line that rhymes with one of the
    // three lines before it (AA, ABAB, ABCABC) gets a sweep
    const rkey = raw => {
      const w = low(raw.split(/\s+/).pop()).replace(/[^a-zа-яіїєґў]/g, '');
      let lv = -1; for (let i = w.length - 1; i >= 0; i--) if ('аеиоуыэюяіїєaeiouy'.includes(w[i])) { lv = i; break; }
      if (lv < 0) return null;
      const st = lv === w.length - 1 ? lv - 1 : lv;
      return st < 0 ? null : { key: w.slice(st), word: w };
    };
    lineItems.forEach((items, k) => {
      // the chorus lights up the whole disc once, on its first line; the lines after it keep their pictures and tricks
      const opens = items[0].chorus && !(k > 0 && lineItems[k - 1][0].chorus);
      items.forEach(it => { it.style = STYLES[k % STYLES.length]; it.inv = opens; });
      const last = items[items.length - 1], r = rkey(last.raw);
      if (!r || r.key.length < 2) return;
      for (const j of [k - 1, k - 2, k - 3]) {
        if (j < 0) continue;
        const o = rkey(lineItems[j][lineItems[j].length - 1].raw);
        if (o && o.key === r.key && o.word !== r.word) { last.rhyme = true; break; }
      }
    });
    // counting: a number word whose neighbour number (same line or the next one) differs by one becomes a big digit
    const nums = [];
    lineItems.forEach((items, k) => items.forEach(it => {
      const tk = tokens(it.raw);
      const n = /^[0-9]{1,2}$/.test(it.text) ? +it.text : tk.length === 1 && Object.prototype.hasOwnProperty.call(NUM, tk[0]) ? NUM[tk[0]] : null;
      if (n !== null) nums.push({ it, k, n });
    }));
    nums.forEach((a, i) => { for (const o of [nums[i - 1], nums[i + 1]]) if (o && Math.abs(o.k - a.k) <= 1 && Math.abs(o.n - a.n) === 1) a.it.num = a.n; });
    lineItems.forEach(items => {
      // the same word several times in a row ("hey, hey, hey"): each one brighter than the one before
      for (let i = 0; i < items.length;) {
        let j = i; while (j + 1 < items.length && items[j + 1].text === items[i].text) j++;
        if (j > i) for (let q = i; q <= j; q++) { items[q].rep = q - i; items[q].reps = j - i + 1; }
        i = j + 1;
      }
      // "разбил мне сердце": the heart after a line with a breaking word is a broken one
      const last = items[items.length - 1];
      if (last.acc === 'heart' && items.some(i => i.trick === 'crack')) last.acc = 'broken';
    });
    // a picture's looks in turn through the song
    const seen = {};
    lineItems.forEach(items => items.forEach(it => { if (it.acc) { const n = seen[it.acc] || 0; it.pv = n % (VARS[it.acc] || 1); seen[it.acc] = n + 1; } }));
    // the beat the groove goes with: the one heard, else twice the song's pace from its first line
    const pulse = opt.grid && opt.grid.p > 0 ? opt.grid : { p: clamp(Math.round(pace * 2), 340, 720), a: lines.length ? lines[0].s : 0 };
    const song = { title: src.title, artist: src.artist, end, lines, lineItems, items: lineItems.flat(), opt, pulse };
    song.fx = buildFx(song, opt);
    return song;
  }

  const INTER = ['ripple', 'vinyl', 'eq', 'warp', 'comet', 'fireworks', 'spiral', 'ecg', 'rain', 'cube', 'wave',
    'tennis', 'globe', 'radar', 'matrix', 'dna', 'lava', 'snake', 'cradle', 'tunnel', 'kaleido'];
  const PICT = new Set(['heart', 'star', 'sun', 'moon', 'fire', 'rain', 'sea', 'boom', 'money', 'blood', 'snow', 'note',
    'light', 'eyes', 'phone', 'clock', 'car', 'sky', 'skull', 'crown', 'bolt', 'smile', 'flower', 'home',
    'broken', 'angel', 'devil', 'cat', 'ghost', 'rocket', 'globe', 'game', 'code', 'tree', 'gift', 'radar', 'smoke', 'glass',
    'dog', 'bfly', 'gem', 'lips', 'plane', 'coffee', 'camera', 'dice', 'inf', 'mail', 'wish', 'sad', 'alone', 'ear', 'disco']);
  const titleText = song => display(`${song.artist} - ${song.title}`).s;
  const titleDur = song => Math.round((textWidth(titleText(song)) + 25) / 16 * 1000);
  const PAUSE_MIN = 3000, PAUSE_MAX = 8000;
  // the end of a chorus line: a quick flash, a different one each time
  const BURSTS = ['ripple', 'fireworks', 'warp', 'kaleido', 'spiral', 'tunnel'];
  const COUNTS = ['squares', 'digits', 'ring'];

  // The matrix is never dark while a song plays: every gap between lines gets something, and one thing hands over to the next
  // with an overlap (XF): the old one fades out while the new one fades in.
  const XF = 200, GLOW = 450, LEAVE = 500;

  function buildFx(song, opt) {
    const fx = [];
    const gaps = []; let prevEnd = 0, prevLast = null, prevLine = null;
    song.lineItems.forEach((li, k) => {
      gaps.push({ a: prevEnd, b: li[0].s, after: prevLast, line: prevLine, before: li[0], intro: k === 0 });
      prevEnd = li[li.length - 1].e; prevLast = li[li.length - 1]; prevLine = li;
    });
    gaps.push({ a: prevEnd, b: song.end, after: prevLast, line: prevLine, before: null, intro: !song.lineItems.length });
    // words only: the last word stays between lines
    if (!opt.fx) { for (const g of gaps) if (g.b > g.a) fx.push({ type: 'rest', s: g.a, e: g.b, lone: !g.after, after: g.after }); return fx; }
    // a song has few wordless pauses: each song deals them in its own order (from its title), so songs differ (in one fixed
    // order every song showed the same runs)
    let rot = 0; const title = song.title || '';
    for (let i = 0; i < title.length; i++) rot += title.charCodeAt(i);
    const key = k => hash(rot * 7 + INTER.indexOf(k) * 13);
    const order = INTER.slice().sort((p, q) => key(p) - key(q));
    let np = 0;
    const pick = () => order[(np++) % order.length];
    let nb = rot, nc = rot, lastPic = null, lastPicAt = -1e9;
    for (const g of gaps) {
      let a = g.a; const b = g.b;
      const L = g.after;
      // a picture or a flash: on to the next words when no animation would follow it, else fading out over the animation
      const shot = (type, kind, max) => {
        let d = Math.min(b - a, max); if (opt.noInterlude || b - a - d < PAUSE_MIN) d = b - a;
        fx.push(kind ? { type, kind, s: a, e: a + d, toWords: a + d >= b } : { type, s: a, e: a + d });
        a = a + d < b ? a + d - 150 : b;
      };
      // the picture of the line: its last word that has one (not the one just shown, unless 10 s went by)
      let pk = null, pv = 0;
      if (g.line) for (let i = g.line.length - 1; i >= 0 && !pk; i--) { const c = g.line[i].acc; if (c && PICT.has(c) && (c !== lastPic || a - lastPicAt > 10000)) { pk = c; pv = g.line[i].pv; } }
      if (pk && b - a >= 600) { lastPic = pk; lastPicAt = a; shot('pict', pk, 1700); fx[fx.length - 1].pv = pv; }
      else if (L && L.chorus && b - a >= 600) shot('burst', BURSTS[(nb++) % BURSTS.length], 700);
      // the title runs off to the left while what follows fades in under its tail
      if (g.intro && song.title && !opt.noTitle) { const td = titleDur(song); if (b - a >= td + 800) { fx.push({ type: 'title', s: a, e: a + td }); a += td - 300; } }
      // an animation only where nobody sings (intro, solo, outro): one for the whole pause, never over the words
      const len = b - a, cd = g.before && len >= 4000 && !opt.noInterlude ? 1500 : 0;
      if (len >= PAUSE_MIN && !opt.noInterlude) {
        // a long pause (or a song without words) changes the animation every 12 s at most; each one fades into the next,
        // the last into the countdown or the next words
        const e = b - cd, n = Math.max(1, Math.ceil((e - a) / PAUSE_MAX));
        // one animation leaves (LEAVE) while the next comes in over it
        for (let k = 0; k < n; k++) fx.push({ type: 'inter', kind: pick(), long: true, s: a + Math.floor((e - a) * k / n), e: a + Math.floor((e - a) * (k + 1) / n) + (k < n - 1 || cd ? LEAVE : XF) });
      } else if (len > 0) fx.push({ type: 'rest', s: a, e: b, lone: a !== g.a || !L, after: L });
      if (cd) fx.push({ type: 'count', kind: COUNTS[(nc++) % COUNTS.length], s: b - cd, e: b });
    }
    fx.sort((p, q) => p.s - q.s);
    return fx;
  }

  // ---------- drawing pieces
  const HEART5 = ['.#.#.', '#####', '#####', '.###.', '..#..'];
  const NOTE5 = ['.##', '.#.', '.#.', '##.', '##.'];
  const FLAKE3 = ['#.#', '.#.', '#.#'];
  const EYE3 = ['.#.', '#.#', '.#.'];
  const SMILE5 = ['.#.#.', '.....', '#...#', '.###.'];
  const FROWN5 = ['.#.#.', '.....', '.###.', '#...#'];
  const Z4 = ['####', '..#.', '.#..', '####'];
  const FIG3 = ['.#.', '###', '.#.', '#.#'];
  const FIG5 = ['.#.', '###', '.#.', '.#.', '#.#'];
  // the most frequent pictures have more than one look; a song shows them in turn (13.12.2026: on the owner's playlist five
  // pictures were half of all of them, and each looked the same every time)
  const VARS = { heart: 3, note: 3, moon: 3, eyes: 3, smile: 3, fire: 3 };
  // smooth value noise 0..1 on a hashed integer lattice (the flame of Glyph Flame)
  function noise(x, y) {
    const xi = Math.floor(x), yi = Math.floor(y), fx = x - xi, fy = y - yi;
    const sx = fx * fx * (3 - 2 * fx), sy = fy * fy * (3 - 2 * fy);
    const h = (i, j) => hash(i * 57 + j * 131);
    const top = h(xi, yi) + (h(xi + 1, yi) - h(xi, yi)) * sx, bottom = h(xi, yi + 1) + (h(xi + 1, yi + 1) - h(xi, yi + 1)) * sx;
    return top + (bottom - top) * sy;
  }
  function line(b, x0, y0, x1, y1, v) {
    const dx = Math.abs(x1 - x0), dy = -Math.abs(y1 - y0), sx = x0 < x1 ? 1 : -1, sy = y0 < y1 ? 1 : -1;
    let e = dx + dy;
    for (;;) { put(b, x0, y0, v); if (x0 === x1 && y0 === y1) break; const e2 = 2 * e; if (e2 >= dy) { e += dy; x0 += sx; } if (e2 <= dx) { e += dx; y0 += sy; } }
  }
  function sprite(b, sp, x0, y0, v) { for (let r = 0; r < sp.length; r++) for (let k = 0; k < sp[r].length; k++) if (sp[r][k] === '#') put(b, x0 + k, y0 + r, v); }
  function sprite2(b, sp, x0, y0, v, sc) {
    for (let r = 0; r < sp.length; r++) for (let k = 0; k < sp[r].length; k++) if (sp[r][k] === '#') for (let i = 0; i < sc; i++) for (let j = 0; j < sc; j++) put(b, x0 + k * sc + j, y0 + r * sc + i, v);
  }
  const heartIn = (x, y, cx, cy, s) => { const X = (x - cx) / s, Y = -(y - cy) / s; return Math.pow(X * X + Y * Y - 1, 3) - X * X * Y * Y * Y <= 0; };
  function plus(b, x, y, v) { put(b, x, y, v); if (v > 0.3) { put(b, x - 1, y, v * 0.5); put(b, x + 1, y, v * 0.5); put(b, x, y - 1, v * 0.5); put(b, x, y + 1, v * 0.5); } }
  function each(fn) { for (let y = 0; y < 25; y++) for (let x = 0; x < 25; x++) if (VIS[y * 25 + x]) fn(x, y); }

  // a phone buzzing: 1 LED aside every 80 ms for half a second, then still (a shake every frame read as a flicker)
  const buzz = t => Math.floor(t / 500) % 2 === 0 ? Math.floor(t / 80) % 2 : 0;
  // small decorations in the empty caps above and below the word
  function deco(kind, b, t, v) {
    if (v) { decoVar(kind + v, b, t); return; }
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
        const j = buzz(t);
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
      case 'broken': // hearts sink instead of rising
        [[3, 0], [10, 470], [17, 930]].forEach(([x, ph]) => sprite(b, HEART5, x, 16 + Math.floor(((t + ph) % 1400) / 1400 * 9), 0.55));
        break;
      case 'angel': { // a halo hovers over the word
        const by = Math.round(0.8 * Math.sin(t / 300));
        each((x, y) => { if (y > 7) return; const e = Math.pow((x - 12) / 5.4, 2) + Math.pow((y - 4 - by) / 2.2, 2); if (e <= 1 && e >= 0.42) put(b, x, y, 0.85); });
        break;
      }
      case 'devil': { // horns on the word, a tail with an arrow under it
        sprite(b, ['#...', '##..', '.##.', '.###'], 6, 3, 0.85); sprite(b, ['...#', '..##', '.##.', '###.'], 15, 3, 0.85);
        const ty = x => 20 + Math.round(1.4 * Math.sin(x * 0.7 + t / 180));
        for (let x = 7; x <= 16; x++) put(b, x, ty(x), 0.6);
        sprite(b, ['#.', '##', '#.'], 17, ty(17) - 1, 0.85);
        break;
      }
      case 'cat': { // ears on the word, a tail wags under it
        sprite(b, ['..#..', '.###.', '#####'], 4, 5, 0.8); sprite(b, ['..#..', '.###.', '#####'], 16, 5, 0.8);
        const sw = Math.round(2 * Math.sin(t / 220));
        line(b, 12, 18, 12 + sw, 21, 0.7); line(b, 12 + sw, 21, 12 + sw + (sw >= 0 ? 2 : -2), 23, 0.7);
        break;
      }
      case 'ghost': {
        const G = ['.###.', '#.#.#', '#####', '#####', '#.#.#'], sw = Math.round(3 * Math.sin(t / 450));
        sprite(b, G, 10 + sw, 1 + Math.floor(t / 300) % 2, 0.75); sprite(b, G, 10 - sw, 18 + Math.floor(t / 300 + 1) % 2, 0.55);
        break;
      }
      case 'rocket': { // a small rocket crosses the top, stars under the word
        const x = -8 + Math.floor((t * 0.022) % 40);
        sprite(b, ['#.##.', '#####', '#.##.'], x, 3, 0.85);
        for (let j = 1; j <= 3; j++) put(b, x - j, 4, (0.7 - j * 0.18) * (0.6 + 0.4 * hash(j + Math.floor(t / 70))));
        [[6, 20], [13, 21], [19, 19]].forEach(([sx, sy], i) => plus(b, sx, sy, Math.max(0, Math.sin(t / 240 + i * 2.1))));
        break;
      }
      case 'globe': { // a little globe turns over the word
        each((x, y) => { if (y > 7) return; const d = Math.hypot(x - 12, y - 4); if (d >= 2.9 && d <= 3.7) put(b, x, y, 0.75); });
        const mx = 3 * Math.sin(t / 350);
        for (let y = 1; y <= 7; y++) put(b, 12 + Math.round(mx * Math.sqrt(Math.max(0, 1 - Math.pow((y - 4) / 3.3, 2)))), y, 0.5);
        for (let x = 9; x <= 15; x++) put(b, x, 4, 0.4);
        break;
      }
      case 'game': { // an invader marches over the word, a cannon shoots from below
        const st = Math.floor(t / 250), x0 = 6 + [0, 1, 2, 3, 4, 5, 6, 5, 4, 3, 2, 1][st % 12];
        sprite(b, st % 2 ? ['#.....#', '.#####.', '##.#.##', '#######', '.#...#.'] : ['.#...#.', '.#####.', '##.#.##', '#######', '#.....#'], x0, 2, 0.8);
        sprite(b, ['.#.', '###'], 11, 22, 0.7);
        put(b, 12, 21 - Math.floor(t / 90) % 4, 0.9);
        break;
      }
      case 'code': // digital rain above and below the word
        for (let x = 1; x < 25; x += 3) {
          const sp = 9 + hash(x + 3) * 9, head = Math.floor((t * sp / 1000 + hash(x) * 30) % 30) - 3;
          for (let j = 0; j < 4; j++) { const y = head - j; if (y > 7 && y < 17) continue; put(b, x, y, j ? 0.55 - j * 0.13 : 0.85); }
        }
        break;
      case 'tree': { // two garlands, the lamps blink in turn
        const ph = Math.floor(t / 280) % 2;
        [0, 1, 1, 2, 2, 2, 1, 1, 0].forEach((sag, i) => {
          put(b, 4 + i * 2, 3 + sag, i % 2 === ph ? 0.95 : 0.3); put(b, 4 + i * 2, 21 - sag, i % 2 !== ph ? 0.95 : 0.3);
        });
        break;
      }
      case 'gift': // confetti
        for (let i = 0; i < 12; i++) {
          const y = Math.floor((t * (5 + hash(i) * 6) / 1000 + hash(i + 30) * 26) % 26) - 1;
          if (y > 7 && y < 17) continue;
          put(b, 1 + Math.floor(hash(i + 60) * 23) + Math.round(Math.sin(t / 300 + i)), y, 0.35 + 0.6 * hash(i * 3 + Math.floor(t / 160)));
        }
        break;
      case 'radar': { // a beam runs round the rim, two blips answer
        const n = RIM.length, head = Math.floor(((t / 1100) % 1) * n);
        for (let j = 0; j < 12; j++) { const [x, y] = RIM[(head - j + n) % n]; if (y < 8 || y > 16) put(b, x, y, 0.9 * (1 - j / 12)); }
        if (Math.floor(t / 300) % 2) { plus(b, 8, 4, 0.8); plus(b, 16, 20, 0.8); }
        break;
      }
      case 'smoke': { // wisps rise over the word, a cigarette glows under it
        for (const [x0, ph] of [[6, 0], [12, 2], [18, 4]]) for (let y = 0; y <= 7; y++) put(b, x0 + Math.round(1.4 * Math.sin(y * 0.9 + t / 260 + ph)), y, 0.15 + 0.07 * y);
        for (let x = 6; x <= 15; x++) put(b, x, 20, x <= 7 ? 0.3 : 0.55);
        put(b, 16, 20, 0.6 + 0.4 * hash(Math.floor(t / 120)));
        break;
      }
      case 'glass': { // two glasses clink over the word, bubbles rise under it
        const c = (t % 700) < 150 ? 1 : 0, G = ['#.#', '###', '.#.', '.#.', '###'];
        sprite(b, G, 8 + c, 2, 0.8); sprite(b, G, 14 - c, 2, 0.8);
        if (c) { put(b, 12, 1, 1); put(b, 12, 2, 0.6); }
        for (let i = 0; i < 5; i++) put(b, 4 + i * 4 + Math.round(Math.sin(t / 200 + i)), 24 - Math.floor((t * 6 / 1000 + hash(i + 5) * 8) % 8), 0.6);
        break;
      }
      case 'dog': { // a bone over the word, paw prints walk under it
        sprite(b, ['##...##', '#######', '##...##'], 9 + Math.round(Math.sin(t / 200)), 3, 0.8);
        const st = Math.floor(t / 350) % 2;
        sprite(b, ['.#.#.', '#...#', '.###.', '.###.'], st ? 15 : 5, st ? 20 : 19, 0.65);
        break;
      }
      case 'bfly': { // two butterflies flutter about
        const BF = [['#.#', '###', '#.#'], ['.#.', '.#.', '.#.']];
        sprite(b, BF[Math.floor(t / 140) % 2], 5 + Math.round(3 * Math.sin(t / 500)), 3 + Math.round(Math.sin(t / 310)), 0.8);
        sprite(b, BF[Math.floor(t / 140 + 1) % 2], 17 - Math.round(3 * Math.sin(t / 430)), 20 + Math.round(Math.sin(t / 270)), 0.6);
        break;
      }
      case 'gem':
        sprite(b, ['.###.', '#####', '.###.', '..#..'], 10, 2, 0.8);
        [[6, 4], [18, 3], [7, 20], [17, 21]].forEach(([x, y], i) => plus(b, x, y, Math.max(0, Math.sin(t / 200 + i * 1.6))));
        break;
      case 'lips': { // kisses light up in turn
        const n = Math.floor(t / 400) % 3;
        [[4, 3], [16, 4], [10, 20]].forEach(([x, y], i) => sprite(b, ['.#.#.', '#####', '.###.'], x, y, i === n ? 0.9 : 0.3));
        break;
      }
      case 'plane': { // it crosses over the word, clouds under it
        const x = -6 + Math.floor((t * 0.02) % 38);
        sprite(b, ['.#...', '.##..', '#####', '.##..', '.#...'], x, 2, 0.85);
        for (let j = 1; j <= 3; j++) put(b, x - j * 2, 4, 0.5 - j * 0.12);
        sprite(b, ['.##.', '####'], 4, 20, 0.35); sprite(b, ['.##.', '####'], 15, 21, 0.35);
        break;
      }
      case 'coffee': // steam over the word, a cup under it
        for (const [x0, ph] of [[9, 0], [15, 2]]) for (let y = 1; y <= 6; y++) put(b, x0 + Math.round(Math.sin(y * 1.1 + t / 250 + ph)), y, 0.2 + 0.08 * y);
        sprite(b, ['#####.', '######', '#####.', '.###..'], 9, 19, 0.7);
        break;
      case 'camera':
        sprite(b, ['.##...', '######', '#.##.#', '######'], 9, 2, 0.75);
        if (t % 700 < 130) plus(b, 18, 3, 1);
        break;
      case 'dice': { // two dice tumble
        const F = [['#####', '#...#', '#.#.#', '#...#', '#####'], ['#####', '#.#.#', '#...#', '#.#.#', '#####'], ['#####', '##..#', '#...#', '#..##', '#####']], n = Math.floor(t / 300);
        sprite(b, F[n % 3], 4, 2, 0.75); sprite(b, F[(n + 1) % 3], 16, 18, 0.6);
        break;
      }
      case 'inf': { // a small sign over the word, a light runs round it
        const Q = a => { const sn = Math.sin(a), c = Math.cos(a), k = 1 + sn * sn; return [Math.round(12 + 7 * c / k), Math.round(4 + 7 * sn * c / k)]; };
        for (let i = 0; i < 40; i++) { const [x, y] = Q(i / 40 * 2 * Math.PI); put(b, x, y, 0.35); }
        for (let j = 0; j < 8; j++) { const [x, y] = Q(t * 0.006 - j * 0.12); put(b, x, y, 0.95 - j * 0.08); }
        break;
      }
      case 'mail': // an envelope flies over the word
        sprite(b, ['#####', '##.##', '#.#.#', '#####'], -6 + Math.floor((t * 0.018) % 38), 2 + Math.round(Math.sin(t / 180)), 0.8);
        break;
      case 'wish': { // a star falls across the top, sparkles under the word
        const x = -3 + Math.floor((t * 0.02) % 32), y = 1 + Math.round((x + 3) * 0.15);
        for (let j = 1; j <= 4; j++) put(b, x - j, y - Math.round(j * 0.15), 0.6 - j * 0.12);
        plus(b, x, y, 0.95);
        plus(b, 6, 20, Math.max(0, Math.sin(t / 220))); plus(b, 18, 21, Math.max(0, Math.sin(t / 220 + 2)));
        break;
      }
      case 'sad': // a sad face over the word, a tear runs down
        sprite(b, FROWN5, 10, 1, 0.75);
        put(b, 11, 2 + Math.floor((t % 900) / 900 * 5), 0.7);
        break;
      case 'alone': // a small figure under the word, one star over it
        plus(b, 12, 3, 0.4 + 0.4 * Math.sin(t / 400));
        sprite(b, FIG3, 11 + Math.floor(t / 800) % 2, 18, 0.75);
        for (let x = 6; x <= 18; x++) put(b, x, 22, 0.25);
        break;
      case 'ear': // headphones on the word, a sound wave under it
        each((x, y) => { if (y <= 7) { const d = Math.hypot(x - 12, y - 8); if (d >= 6.3 && d <= 7.3) put(b, x, y, 0.7); } });
        for (let y = 5; y <= 7; y++) { put(b, 4, y, 0.85); put(b, 5, y, 0.85); put(b, 19, y, 0.85); put(b, 20, y, 0.85); }
        for (let x = 4; x <= 20; x++) put(b, x, 20 + Math.round(1.5 * Math.sin(x * 0.9 - t * 0.015)), 0.5);
        break;
      case 'disco': { // a mirror ball turns over the word, spots of light dance under it
        put(b, 12, 0, 0.4); put(b, 12, 1, 0.4);
        const sh = Math.floor(t / 120), st = Math.floor(t / 200);
        each((x, y) => { if (y <= 7 && Math.hypot(x - 12, y - 4.5) <= 2.6) put(b, x, y, (x + y + sh) % 2 ? 0.9 : 0.35); });
        for (let k = 0; k < 4; k++) put(b, 4 + Math.floor(hash(st * 5 + k) * 17), 18 + Math.floor(hash(st * 3 + k + 40) * 5), 0.75);
        break;
      }
    }
  }
  // the other looks of the frequent pictures, round the word
  function decoVar(kv, b, t) {
    switch (kv) {
      case 'heart1': { // hearts in the four corners light up crosswise
        const on = Math.floor(t / 350) % 2;
        [[3, 2, 0], [17, 2, 1], [3, 18, 1], [17, 18, 0]].forEach(([x, y, k]) => sprite(b, HEART5, x, y, k === on ? 0.85 : 0.3));
        break;
      }
      case 'heart2': { // Cupid's arrow flies through a heart over the word
        sprite(b, HEART5, 10, 1, 0.75);
        const ax = -4 + Math.floor((t * 0.025) % 34);
        for (let j = 1; j <= 6; j++) put(b, ax - j, 3, 0.55);
        put(b, ax, 3, 0.95); put(b, ax - 1, 2, 0.7); put(b, ax - 1, 4, 0.7); put(b, ax - 6, 2, 0.5); put(b, ax - 6, 4, 0.5);
        sprite(b, HEART5, 5, 19, 0.35); sprite(b, HEART5, 15, 19, 0.35);
        break;
      }
      case 'note1': // a note bobs over the word, an equaliser jumps under it
        sprite(b, NOTE5, 11, 1 + Math.round(Math.abs(Math.sin(t / 230))), 0.75);
        for (let x = 4; x <= 20; x += 2) { const h = 1 + Math.round(4 * Math.abs(Math.sin(t / 180 + x * 0.7))); for (let k = 0; k < h; k++) put(b, x, 23 - k, 0.6); }
        break;
      case 'note2': // notes run along a stave, to the left over the word, to the right under it
        for (const y of [2, 4, 6, 18, 20, 22]) for (let x = 0; x < 25; x++) put(b, x, y, 0.15);
        for (let k = 0; k < 3; k++) {
          const p = Math.floor((t * 0.012 + k * 11) % 33);
          sprite(b, NOTE5, 25 - p, 2 + k % 2, 0.8); sprite(b, NOTE5, p - 4, 18 + (k + 1) % 2, 0.6);
        }
        break;
      case 'moon1': { // stars twinkle, now and then one falls
        [[4, 5], [20, 4], [12, 2], [7, 20], [18, 21], [12, 23]].forEach(([x, y], i) => plus(b, x, y, Math.max(0, Math.sin(t / 300 + i * 1.3))));
        const q = (t % 1600) / 600;
        if (q < 1) { const x = 3 + Math.round(q * 18), y = 1 + Math.round(q * 5); for (let j = 0; j < 4; j++) put(b, x - j, y - Math.round(j * 0.3), 0.9 - j * 0.2); }
        break;
      }
      case 'moon2': // asleep: z's float up over the word, a small moon under it
        for (let k = 0; k < 3; k++) { const p = ((t + k * 500) % 1500) / 1500; sprite(b, Z4, 13 + k * 2 + Math.round(p * 2), 4 - Math.floor(p * 4), 0.85 * (1 - p)); }
        each((x, y) => { if (y > 17 && Math.hypot(x - 12, y - 21) <= 3.2 && Math.hypot(x - 13.4, y - 20.2) > 2.6) put(b, x, y, 0.6); });
        break;
      case 'eyes1': // one big eye over the word looks left and right, blinks
        if ((t % 1700) > 1550) { for (let x = 7; x <= 17; x++) put(b, x, 4, 0.7); break; }
        each((x, y) => { if (y > 7) return; const e = Math.pow((x - 12) / 5.5, 2) + Math.pow((y - 4) / 2.6, 2); if (e <= 1 && e >= 0.45) put(b, x, y, 0.65); });
        { const px = 12 + Math.round(2.5 * Math.sin(t / 350)); for (let x = px - 1; x <= px; x++) for (let y = 3; y <= 4; y++) put(b, x, y, 0.95); }
        break;
      case 'eyes2': // eyes open and shut all round the word
        [[4, 4], [10, 2], [16, 3], [19, 6], [6, 19], [13, 21], [18, 19]].forEach(([x, y], i) => {
          if (hash(Math.floor(t / 400) * 7 + i) > 0.3) { sprite(b, EYE3, x - 1, y - 1, 0.55); put(b, x, y, 0.95); }
          else for (let k = -1; k <= 1; k++) put(b, x + k, y, 0.45);
        });
        break;
      case 'smile1': // little smileys bob above and below
        [[3, 2], [17, 3], [10, 19]].forEach(([x, y], i) => sprite(b, SMILE5, x, y + Math.round(Math.sin(t / 200 + i * 2)), 0.8));
        break;
      case 'smile2': { // "ха" laughs in turn above and below
        const n = Math.floor(t / 300) % 3;
        [[4, 2], [13, 2], [9, 19]].forEach(([x, y], i) => drawText(b, 'ХА', x, y, i === n ? 0.9 : 0.3, undefined, undefined, true));
        break;
      }
      case 'fire1': // embers rise past the word, flickering
        for (let i = 0; i < 10; i++) {
          const p = (t * (0.006 + hash(i * 3) * 0.004) + hash(i * 3 + 1) * 26) % 26, y = 24 - Math.floor(p);
          if (y >= 8 && y <= 16) continue;
          const x = 2 + Math.floor(hash(i * 3 + 2) * 21) + Math.round(Math.sin(t / 300 + i));
          put(b, x, y, hash(i + Math.floor(t / 90) * 7) > 0.3 ? 0.8 : 0.35);
        }
        break;
      case 'fire2': // three candles burn under the word, their smoke curls up over it
        [7, 12, 17].forEach((x, k) => {
          for (let y = 21; y <= 23; y++) put(b, x, y, 0.4);
          const fl = hash(Math.floor(t / 90) * 5 + k);
          put(b, x, 20, 0.95);
          if (fl > 0.4) put(b, x, 19, 0.6);
          if (fl > 0.75) put(b, x + (fl > 0.87 ? 1 : -1), 19, 0.3);
        });
        for (let j = 0; j < 3; j++) { const q = ((t + j * 600) % 1800) / 1800; put(b, 12 + Math.round(2 * Math.sin(q * 7 + j * 2)), 7 - Math.floor(q * 7), 0.4 * (1 - q)); }
        break;
    }
  }

  // a full-matrix picture in the pause after an accent word that ends a line
  function pict(kind, b, t, D, pv) {
    const fade = clamp(Math.min(t / 80, (D - t) / 150), 0, 1);
    const V = v => v * (0.5 + 0.5 * fade);
    if (pv) { pictVar(kind + pv, b, t, D, V); return; }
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
        const j = buzz(t);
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
      case 'broken': { // a heart that cracks down the middle; the halves slide apart
        const s = 6.9, q = clamp((t - 450) / 350, 0, 1);
        each((x, y) => {
          const X = (x - 12) / s, Y = -(y - 12.75) / s;
          if (Math.pow(X * X + Y * Y - 1, 3) - X * X * Y * Y * Y > 0) return;
          const z = 12 + [0, 1, 0, -1][y % 4];
          if (t >= 300 && x === z) return;
          const side = x < z ? -1 : 1;
          put(b, x + side * Math.round(q * 2), y + side * Math.round(q), V(0.95));
        });
        break;
      }
      case 'angel': { // halo, head, robe; the wings beat
        const fl = 1.5 * Math.sin(t / 180);
        each((x, y) => {
          const ax = Math.abs(x - 12);
          const e = Math.pow((x - 12) / 4.6, 2) + Math.pow((y - 3) / 1.6, 2);
          if (e <= 1 && e >= 0.4) { put(b, x, y, V(1)); return; }
          if (Math.hypot(x - 12, y - 8) <= 2.3) { put(b, x, y, V(0.95)); return; }
          if (y >= 11 && y <= 21 && ax <= 1 + (y - 11) * 0.38) { put(b, x, y, V(0.9)); return; }
          if (ax >= 3 && ax <= 11) {
            const u = (ax - 3) / 8, top = 11 - fl * u - Math.sin(u * Math.PI) * 3.5, bot = top + 1.5 + (1 - u) * 5 + (ax % 3 === 2 ? 1 : 0);
            if (y >= top && y <= bot) put(b, x, y, V(0.7));
          }
        });
        break;
      }
      case 'devil': { // a horned head that laughs
        const bob = Math.floor(t / 140) % 2;
        each((x, y) => {
          const ax = Math.abs(x - 12), Y = y - bob + 1;
          let on = Math.hypot(x - 12, Y - 14) <= 7.6;
          if (Y >= 2 && Y <= 9 && ax >= 4.5 + (9 - Y) / 7 * 5 && ax <= 8 + (9 - Y) / 7 * 1.5) on = true;
          if (ax >= 2 && ax <= 5 && Y >= 11 && Y <= 13 && Y - 11 >= (5 - ax) * 0.67 - 0.5) on = false;
          if ((Y === 17 && ax <= 4 && ax % 2 === 0) || (Y === 18 && ax <= 3) || (Y === 16 && ax === 5)) on = false;
          if (on) put(b, x, y, V(0.9));
        });
        break;
      }
      case 'cat': { // a cat's face: it blinks, an ear twitches
        const blink = (t % 1200) > 1050, tw = Math.floor(t / 300) % 4 === 0 ? 1 : 0;
        each((x, y) => {
          const ax = Math.abs(x - 12), u = (10 - y) / (x > 12 ? 6 + tw : 6); // the right ear grows a dot when it twitches
          let on = Math.pow((x - 12) / 8.2, 2) + Math.pow((y - 15) / 6.6, 2) <= 1;
          if (u >= 0 && u <= 1 && ax >= 3 + u * 4 && ax <= 8.5 - u * 1.5) on = true;
          if (ax >= 3 && ax <= 5 && (blink ? y === 14 : y >= 13 && y <= 15 && ax !== 4)) on = false;
          if ((y === 17 && ax <= 1) || (y === 18 && ax === 0) || (y === 19 && ax === 1)) on = false;
          if (on) put(b, x, y, V(0.9));
        });
        for (const s of [-1, 1]) { line(b, 12 + s * 9, 16, 12 + s * 12, 15, V(0.5)); line(b, 12 + s * 9, 18, 12 + s * 11, 19, V(0.5)); }
        break;
      }
      case 'ghost': { // it floats, looks about, its hem ripples
        const bob = Math.round(1.5 * Math.sin(t / 260)), look = Math.round(Math.sin(t / 420)), ph = Math.floor(t / 160);
        each((x, y) => {
          const Y = y - bob, ax = Math.abs(x - 12);
          let on = (Y <= 10 && Math.hypot(x - 12, Y - 10) <= 7.5) || (Y > 10 && Y <= 18 && ax <= 7) || (Y > 18 && Y <= 20 && ax <= 7 && (x + ph) % 4 < 2);
          if (Y >= 8 && Y <= 11 && (Math.abs(x - 9 - look) <= 1 || Math.abs(x - 15 - look) <= 1)) on = false;
          if (Y >= 14 && Y <= 15 && ax <= 1) on = false;
          if (on) put(b, x, y, V(0.9));
        });
        break;
      }
      case 'rocket': { // shakes on the pad, then lifts off past the stars
        const p = clamp(t / D, 0, 1), go = p >= 0.3, up = go ? Math.round(Math.pow((p - 0.3) / 0.7, 2) * 9) : 0, sh = go ? 0 : Math.floor(t / 50) % 2;
        [2, 5, 8, 16, 19, 22, 20].forEach((sx, i) => {
          const sy = Math.floor(((go ? (t - 0.3 * D) * 0.03 : 0) + hash(i) * 25) % 25);
          put(b, sx, sy, V(0.5)); if (go) put(b, sx, sy - 1, V(0.25));
        });
        each((x, y) => {
          const X = x - 12 - sh, Y = y - 4 + up, ax = Math.abs(X);
          let on = (Y >= 0 && Y < 4 && ax <= Y * 0.75) || (Y >= 4 && Y <= 12 && ax <= 3) || (Y >= 9 && Y <= 13 && ax >= 4 && ax <= 4 + (Y - 9) * 0.5);
          if (on && Math.hypot(X, Y - 6.5) <= 1.5) on = false;
          if (on) { put(b, x, y, V(0.9)); return; }
          if (Y >= 13 && ax <= 2) {
            const L = 3 + (go ? 3 : p / 0.3 * 2) + 2 * hash(X + Math.floor(t / 60) * 7);
            if (Y - 13 <= L - ax * 1.5) put(b, x, y, V(0.45 + 0.5 * hash(X * 3 + Y + Math.floor(t / 60))));
          }
        });
        break;
      }
      case 'globe': { // a wire globe turns
        const R = 10.6, rot = t * 0.0022;
        each((x, y) => { const d = Math.hypot(x - 12, y - 12); if (d >= R - 0.5 && d <= R + 0.5) put(b, x, y, V(0.9)); });
        for (const lat of [-0.52, 0, 0.52]) { const yy = Math.round(12 + R * Math.sin(lat)), hw = R * Math.cos(lat); for (let x = Math.ceil(12 - hw); x <= 12 + hw; x++) put(b, x, yy, V(0.4)); }
        for (let k = 0; k < 6; k++) {
          const lon = rot + k * Math.PI / 3, c = Math.cos(lon), sn = Math.sin(lon);
          if (c <= 0) continue;
          let px = 0, py = 0;
          for (let j = -9; j <= 9; j++) {
            const lat = j * Math.PI / 20, x = Math.round(12 + R * Math.cos(lat) * sn), y = Math.round(12 + R * Math.sin(lat));
            if (j > -9) line(b, px, py, x, y, V(0.4 + 0.5 * c));
            px = x; py = y;
          }
        }
        break;
      }
      case 'game': { // pong
        const tri = (v, lo, hi) => { const sp = hi - lo, m = v % (2 * sp); return lo + (m < sp ? m : 2 * sp - m); };
        const bx = Math.round(tri(t * 0.014, 4, 19)), by = Math.round(tri(t * 0.009 + 3, 5, 18));
        for (let y = 4; y <= 20; y += 2) put(b, 12, y, V(0.3));
        const pl = clamp(by, 6, 18), pr = clamp(Math.round(by * 0.6 + 5), 6, 18);
        for (let k = -2; k <= 2; k++) { put(b, 3, pl + k, V(0.9)); put(b, 21, pr + k, V(0.9)); }
        put(b, bx, by, V(1)); put(b, bx + 1, by, V(1)); put(b, bx, by + 1, V(1)); put(b, bx + 1, by + 1, V(1));
        break;
      }
      case 'code': // digital rain over the whole disc
        for (let x = 0; x < 25; x++) {
          const sp = 12 + hash(x * 3 + 1) * 16, head = Math.floor((t * sp / 1000 + hash(x + 40) * 32) % 32) - 4;
          for (let j = 0; j < 7; j++) { const y = head - j; put(b, x, y, V(j === 0 ? 1 : (0.85 - j * 0.1) * (0.55 + 0.45 * hash(x * 31 + y * 7 + Math.floor(t / 110))))); }
        }
        break;
      case 'tree': { // a fir tree: the lamps blink in turn, the star twinkles
        const ph = Math.floor(t / 260) % 2;
        each((x, y) => {
          const ax = Math.abs(x - 12);
          if (y >= 20 && y <= 22 && ax <= 1) { put(b, x, y, V(0.6)); return; }
          if ((y >= 4 && y <= 9 && ax <= (y - 4) * 0.7 + 0.3) || (y >= 9 && y <= 14 && ax <= (y - 9) * 0.9 + 1.5) || (y >= 14 && y <= 19 && ax <= (y - 14) * 1.1 + 2.6)) put(b, x, y, V(0.4));
        });
        [[12, 7], [10, 10], [14, 12], [11, 13], [8, 16], [13, 16], [16, 18], [10, 18], [6, 19], [13, 19]].forEach(([x, y], i) => put(b, x, y, V(i % 2 === ph ? 1 : 0.4)));
        plus(b, 12, 2, V(0.7 + 0.3 * Math.sin(t / 120)));
        break;
      }
      case 'gift': { // a box with a bow: the lid jumps and sparks fly out
        const u = t - 350, pop = u < 0 ? 0 : Math.round(4 * Math.abs(Math.sin(u / 170)) * Math.exp(-u / 450));
        each((x, y) => {
          const ax = Math.abs(x - 12), ly = y + pop;
          if (y >= 12 && y <= 21 && ax <= 7) put(b, x, y, V(ax <= 1 ? 1 : ax === 7 || y === 21 ? 0.9 : 0.4));
          if (ly >= 9 && ly <= 11 && ax <= 8) put(b, x, y, V(ax <= 1 ? 1 : 0.9));
          if ((ly === 6 && ax >= 2 && ax <= 3) || (ly === 7 && ax >= 1 && ax <= 4) || (ly === 8 && ax <= 2)) put(b, x, y, V(1));
        });
        if (u >= 0 && u < 900) for (let i = 0; i < 6; i++) {
          const a = -Math.PI / 2 + (i - 2.5) * 0.5, r = u * 0.02;
          put(b, Math.round(12 + r * Math.cos(a)), Math.round(9 + r * Math.sin(a) + Math.pow(u / 400, 2) * 3), V(1 - u / 900));
        }
        break;
      }
      case 'radar': { // the beam turns, the blips light up as it passes
        const a0 = t * 0.0045, ago = (x, y) => (((a0 - Math.atan2(y - 12, x - 12)) % (2 * Math.PI)) + 2 * Math.PI) % (2 * Math.PI);
        each((x, y) => {
          const d = Math.hypot(x - 12, y - 12);
          if (d > 11.8) return;
          let v = Math.abs(d - 5.5) <= 0.5 || Math.abs(d - 11) <= 0.5 ? 0.22 : x === 12 || y === 12 ? 0.15 : 0;
          const da = ago(x, y);
          if (da < 1.3 && d > 0.5) v = Math.max(v, 0.85 * (1 - da / 1.3));
          if (v > 0.05) put(b, x, y, V(v));
        });
        [[17, 7], [6, 15], [15, 18]].forEach(([x, y]) => plus(b, x, y, V(Math.max(0, 1 - ago(x, y) / 4))));
        line(b, 12, 12, Math.round(12 + 11 * Math.cos(a0)), Math.round(12 + 11 * Math.sin(a0)), V(1));
        break;
      }
      case 'smoke': { // a cigarette; the smoke curls up from its ember
        for (let x = 6; x <= 16; x++) for (let y = 21; y <= 22; y++) put(b, x, y, V(x <= 8 ? 0.35 : 0.7));
        for (let y = 21; y <= 22; y++) put(b, 17, y, V(0.6 + 0.4 * hash(Math.floor(t / 110) + y)));
        for (let k = 0; k < 2; k++) for (let y = 19; y >= 2; y--) {
          const h = 19 - y, x = Math.round(17 - h * 0.25 + (1 + h * 0.22) * Math.sin(h * 0.55 - t / 240 + k * 2.4)), v = (0.85 - h * 0.035) * (k ? 0.6 : 1);
          put(b, x, y, V(v)); if (h > 5) put(b, x + 1, y, V(v * 0.6));
        }
        break;
      }
      case 'glass': { // a cocktail glass: the drink sways, bubbles rise
        const tilt = 0.12 * Math.sin(t / 240);
        each((x, y) => {
          const ax = Math.abs(x - 12), hw = (13 - y) * 1.05;
          if (y >= 4 && y <= 13) {
            if (Math.abs(ax - hw) <= 0.6 || (y === 4 && ax <= hw)) put(b, x, y, V(0.9));
            else if (ax < hw && y >= 7 + Math.round((x - 12) * tilt)) put(b, x, y, V(0.4));
          } else if ((y > 13 && y <= 20 && ax === 0) || (y === 21 && ax <= 5)) put(b, x, y, V(0.9));
        });
        for (let i = 0; i < 4; i++) {
          const yy = 12 - Math.floor((t * 5 / 1000 + hash(i) * 5) % 5);
          put(b, 12 + Math.round((hash(i + 9) - 0.5) * 2 * Math.max(0, 11 - yy)), yy, V(1));
        }
        break;
      }
      case 'dog': { // a dog's face: the tongue pants, an ear flaps
        const pant = Math.floor(t / 180) % 2, fl = Math.floor(t / 400) % 3 === 0 ? 1 : 0;
        each((x, y) => {
          const ax = Math.abs(x - 12);
          let v = Math.pow((x - 12) / 7.2, 2) + Math.pow((y - 13) / 7, 2) <= 1 ? 0.6 : 0;
          if (Math.pow((ax - 8.5) / 2.6, 2) + Math.pow((y - 10 - (x > 12 ? fl : 0)) / 5.2, 2) <= 1) v = 0.95;
          if (ax >= 2 && ax <= 3 && y >= 10 && y <= 11) v = 0;
          if ((ax <= 1 && y >= 13 && y <= 14) || (ax === 0 && y === 15) || (ax >= 1 && ax <= 2 && y === 16)) v = 0;
          if (ax <= 1 && y >= 17 && y <= 19 + pant) v = 1;
          if (v) put(b, x, y, V(v));
        });
        break;
      }
      case 'bfly': { // the wings beat
        const w = 0.25 + 0.75 * Math.abs(Math.cos(t / 170));
        each((x, y) => {
          const ax = Math.abs(x - 12);
          if (ax === 0) { if (y >= 7 && y <= 19) put(b, x, y, V(1)); return; }
          const up = Math.pow((ax - 1 - 5 * w) / (5 * w), 2) + Math.pow((y - 10) / 4.6, 2) <= 1;
          const lo = Math.pow((ax - 1 - 3.5 * w) / (3.5 * w), 2) + Math.pow((y - 17) / 3.3, 2) <= 1;
          if (!(up || lo)) return;
          put(b, x, y, V(w > 0.7 && Math.hypot(ax - 1 - 5 * w, y - 10) <= 1.2 ? 0.25 : 0.75));
        });
        line(b, 12, 7, 10, 4, V(0.6)); line(b, 12, 7, 14, 4, V(0.6));
        break;
      }
      case 'gem': { // a cut stone: a shine slides over it, the corners glint
        const G = [[7, 5], [17, 5], [21, 9], [12, 21], [3, 9]];
        each((x, y) => { if (inPoly(x + 0.01, y + 0.01, G) && ((x + y - Math.floor(t * 0.02)) % 30 + 30) % 30 < 3) put(b, x, y, V(0.45)); });
        [[7, 5, 17, 5], [7, 5, 3, 9], [17, 5, 21, 9], [3, 9, 21, 9], [3, 9, 12, 21], [21, 9, 12, 21], [9, 9, 12, 21], [15, 9, 12, 21], [7, 5, 9, 9], [17, 5, 15, 9], [12, 5, 9, 9], [12, 5, 15, 9]]
          .forEach(([x0, y0, x1, y1]) => line(b, x0, y0, x1, y1, V(0.85)));
        const g = [[7, 5], [21, 9], [12, 5], [3, 9]][Math.floor(t / 300) % 4]; plus(b, g[0], g[1], V(1));
        break;
      }
      case 'lips': { // lips that pucker for a kiss
        const pk = Math.max(0, Math.sin(t / 260)), sx = 1 - 0.3 * pk, sy = 1 + 0.25 * pk;
        each((x, y) => {
          const u = Math.abs(x - 12) / (10 * sx); if (u > 1) return;
          const top = 12 - sy * (4.2 * (1 - u * u) + 1.3 * Math.exp(-Math.pow((u - 0.3) / 0.2, 2)) - 1.6 * Math.exp(-Math.pow(u / 0.15, 2)));
          const bot = 12 + sy * 5.5 * Math.pow(1 - u * u, 0.8);
          if (y === 12 && u < 0.85) return;
          if (y >= top && y <= bot) put(b, x, y, V(y < 12 ? 0.95 : 0.8));
        });
        break;
      }
      case 'plane': { // seen from above: it banks, clouds slide past
        const sh = Math.round(2 * Math.sin(t / 270));
        [3, 7, 17, 21, 10].forEach((cx, i) => { const cy = Math.floor((t * 0.012 + hash(i + 2) * 28) % 28) - 2; for (let j = 0; j < 3; j++) put(b, cx + j - 1, cy, V(0.3)); });
        each((x, y) => {
          const ax = Math.abs(x - 12 - sh);
          if ((y >= 3 && y <= 21 && ax <= (y < 5 ? 0 : 1)) || (y >= 9 && y <= 13 && ax <= (y - 8) * 2) || (y >= 19 && y <= 21 && ax <= (y - 18) * 1.4 + 0.5)) put(b, x, y, V(0.9));
        });
        break;
      }
      case 'coffee': { // a cup; the steam curls
        each((x, y) => {
          if (y >= 11 && y <= 19 && x >= 5 + Math.max(0, y - 17) && x <= 16 - Math.max(0, y - 17)) put(b, x, y, V(y === 11 ? 1 : 0.7));
          if (x >= 17 && x <= 20 && y >= 12 && y <= 17 && (x === 20 || y === 12 || y === 17) && !(x === 20 && (y === 12 || y === 17))) put(b, x, y, V(0.7));
          if (y === 21 && x >= 4 && x <= 20) put(b, x, y, V(0.5));
        });
        for (let k = 0; k < 2; k++) for (let y = 9; y >= 2; y--) put(b, 8 + k * 5 + Math.round(1.3 * Math.sin((9 - y) * 0.8 - t / 230 + k * 2)), y, V(0.25 + 0.06 * y));
        break;
      }
      case 'camera': { // the shutter clicks, the flash lamp pops
        const shot = t % 1100 < 140;
        each((x, y) => {
          const d = Math.hypot(x - 12, y - 13.5);
          let v = x >= 3 && x <= 21 && y >= 8 && y <= 19 ? (x === 3 || x === 21 || y === 8 || y === 19 ? 0.9 : 0.35) : 0;
          if (x >= 7 && x <= 11 && y >= 6 && y <= 7) v = 0.9;
          if (d <= 4.4) v = d >= 3.4 || shot ? 1 : d <= 1.3 ? 0.8 : 0.12;
          if (v) put(b, x, y, V(v));
        });
        if (shot) plus(b, 18, 5, V(1)); else put(b, 18, 6, V(0.5));
        break;
      }
      case 'dice': { // it rolls, then lands on six
        const roll = t < D * 0.6, n = roll ? 1 + Math.floor(hash(Math.floor(t / 130) + 5) * 6) : 6, j = roll ? [0, 1, 0, -1][Math.floor(t / 65) % 4] : 0;
        const PIP = [[], [4], [0, 8], [0, 4, 8], [0, 2, 6, 8], [0, 2, 4, 6, 8], [0, 2, 3, 5, 6, 8]][n];
        each((x, y) => {
          const X = x - 12 - j, Y = y - 12, ax = Math.abs(X), ay = Math.abs(Y);
          if (ax > 8 || ay > 8 || ax + ay > 15) return;
          if (ax === 8 || ay === 8 || ax + ay === 15) { put(b, x, y, V(0.9)); return; }
          const cx = Math.round(X / 5), cy = Math.round(Y / 5);
          put(b, x, y, V(Math.abs(X - cx * 5) <= 1 && Math.abs(Y - cy * 5) <= 1 && PIP.includes((cy + 1) * 3 + cx + 1) ? 1 : 0.12));
        });
        break;
      }
      case 'inf': { // a light runs round the sign for ever
        const Q = a => { const sn = Math.sin(a), c = Math.cos(a), k = 1 + sn * sn; return [Math.round(12 + 10.4 * c / k), Math.round(12 + 14.5 * sn * c / k)]; };
        for (let i = 0; i < 96; i++) { const [x, y] = Q(i / 96 * 2 * Math.PI); put(b, x, y, V(0.35)); put(b, x, y + 1, V(0.35)); }
        for (let j = 0; j < 22; j++) { const [x, y] = Q(t * 0.0042 - j * 0.07); put(b, x, y, V(1 - j / 24)); put(b, x, y + 1, V(1 - j / 24)); }
        break;
      }
      case 'mail': { // an envelope lands with a shake; a new-message light blinks on its corner
        const sx = t < 400 ? [0, 1, 0, -1][Math.floor(t / 50) % 4] : 0;
        [[3, 7, 21, 7], [3, 19, 21, 19], [3, 7, 3, 19], [21, 7, 21, 19], [3, 7, 12, 14], [21, 7, 12, 14]].forEach(([x0, y0, x1, y1]) => line(b, x0 + sx, y0, x1 + sx, y1, V(0.9)));
        line(b, 3 + sx, 19, 8 + sx, 14, V(0.4)); line(b, 21 + sx, 19, 16 + sx, 14, V(0.4));
        if (t > 400 && Math.floor(t / 250) % 2) plus(b, 21, 6, V(1));
        break;
      }
      case 'wish': { // a star falls across the sky, then sparkles
        const p = clamp(t / 700, 0, 1), cx = 5 + 9 * p, cy = 5 + 8 * p, pts = [];
        for (let i = 0; i < 10; i++) { const r = i % 2 ? 2.4 : 5.6, a = -Math.PI / 2 + i * Math.PI / 5; pts.push([cx + r * Math.cos(a), cy + r * Math.sin(a)]); }
        each((x, y) => { if (inPoly(x, y, pts)) put(b, x, y, V(1)); });
        for (let j = 2; j <= 14; j++) for (const o of [-1, 0, 1]) put(b, Math.round(cx - j * 0.75 + o * 0.6), Math.round(cy - j * 0.66 - o * 0.7), V(0.75 * (1 - j / 15) * (1 - 0.6 * p)));
        if (p >= 1) [[5, 17], [19, 6], [8, 21], [20, 18], [3, 10]].forEach(([x, y], i) => plus(b, x, y, V(Math.max(0, Math.sin((t - 700) / 150 + i * 1.4)))));
        break;
      }
      case 'sad': { // a sad face, a tear runs down
        each((x, y) => {
          const d = Math.hypot(x - 12, y - 12), m = Math.hypot(x - 12, y - 21);
          if ((d >= 10 && d <= 11) || (y >= 7 && y <= 10 && (x === 8 || x === 9 || x === 15 || x === 16)) || (y >= 15 && y <= 18 && m >= 5.4 && m <= 6.5)) put(b, x, y, V(0.9));
        });
        const ty = 11 + Math.floor((t % 1000) / 1000 * 9); put(b, 8, ty, V(0.8)); put(b, 8, ty + 1, V(0.6));
        break;
      }
      case 'alone': { // a figure alone under a street lamp
        for (let y = 4; y <= 19; y++) put(b, 17, y, V(0.55));
        line(b, 13, 4, 17, 4, V(0.55));
        for (let x = 12; x <= 14; x++) put(b, x, 5, V(1));
        const fl = 0.18 + 0.08 * hash(Math.floor(t / 110));
        each((x, y) => { if (y >= 6 && y <= 19 && Math.abs(x - 13) <= (y - 5) * 0.45) put(b, x, y, V(fl)); });
        sprite(b, FIG5, 11, 15, V(0.95));
        for (let x = 3; x <= 21; x++) put(b, x, 20, V(0.35));
        break;
      }
      case 'ear': { // headphones, the beat rings out between them
        each((x, y) => {
          const d = Math.hypot(x - 12, y - 13);
          if (y <= 13 && d >= 8.3 && d <= 9.5) put(b, x, y, V(0.85));
          if (((x >= 2 && x <= 5) || (x >= 19 && x <= 22)) && y >= 11 && y <= 18) put(b, x, y, V(0.95));
        });
        const r = 1 + ((t / 400) % 1) * 5;
        each((x, y) => { if (x > 6 && x < 18 && Math.abs(Math.hypot(x - 12, y - 15) - r) < 0.5) put(b, x, y, V(0.7 * (1 - (r - 1) / 5))); });
        break;
      }
      case 'disco': { // a mirror ball turns, sparks fly off it
        line(b, 12, 0, 12, 3, V(0.5));
        const sh = Math.floor(t / 100), st = Math.floor(t / 150);
        each((x, y) => { if (Math.hypot(x - 12, y - 12) <= 8.2) put(b, x, y, V((x + sh) % 3 === 0 ? 1 : (x + y) % 2 ? 0.55 : 0.3)); });
        for (let k = 0; k < 4; k++) { const n = st * 4 + k, a = hash(n) * 2 * Math.PI, r = 9.6 + hash(n + 50) * 2; plus(b, Math.round(12 + r * Math.cos(a)), Math.round(12 + r * Math.sin(a)), V(0.85)); }
        break;
      }
    }
  }
  // the other looks of the frequent pictures, on the whole disc
  function pictVar(kv, b, t, D, V) {
    switch (kv) {
      case 'heart1': { // the heart fills up from the bottom
        const lv = 21 - Math.round(clamp(t / (D * 0.7), 0, 1) * 16);
        each((x, y) => { if (heartIn(x, y, 12, 12.75, 7.4)) put(b, x, y, V(heartIn(x, y, 12, 12.75, 5.9) ? (y >= lv ? 0.85 : 0.12) : 0.95)); });
        break;
      }
      case 'heart2': // hearts float up all over the disc
        for (let i = 0; i < 9; i++) sprite(b, HEART5, 1 + (i * 7) % 20, 25 - Math.floor((t * (8 + hash(i) * 6) / 1000 + hash(i + 3) * 30) % 30), V(0.5 + 0.45 * hash(i + 7)));
        break;
      case 'note1': { // a speaker throbs
        const p = 0.5 + 0.5 * Math.sin(t / 90);
        each((x, y) => {
          const d = Math.hypot(x - 12, y - 12);
          if (d >= 9.8 && d <= 10.8) put(b, x, y, V(0.8));
          else if (d <= 2.2) put(b, x, y, V(0.95));
          else if (Math.abs(d - (4.2 + 1.2 * p)) < 0.5 || Math.abs(d - (7 + 0.8 * p)) < 0.45) put(b, x, y, V(0.6));
        });
        break;
      }
      case 'note2': // three big notes hop in a row
        for (let i = 0; i < 3; i++) sprite2(b, NOTE5, 3 + i * 7, 7 - Math.round(3 * Math.abs(Math.sin((t + i * 200) / 230))), V(0.95), 2);
        break;
      case 'moon1': { // a full moon with craters, a cloud drifts over it
        const cx = -4 + (t * 0.014) % 36;
        each((x, y) => {
          const cl = Math.min(Math.hypot(x - cx, y - 15) - 2.6, Math.hypot(x - cx - 3, y - 13) - 2.8, Math.hypot(x - cx - 6, y - 15) - 2.6);
          if (cl <= 0) { put(b, x, y, V(0.95)); return; }
          if (cl <= 1 || Math.hypot(x - 12, y - 12) > 8.5) return; // a dark edge keeps the cloud apart from the moon
          put(b, x, y, V(Math.hypot(x - 9, y - 9) <= 1.6 || Math.hypot(x - 15, y - 14) <= 2.1 || Math.hypot(x - 10, y - 16) <= 1.2 ? 0.2 : 0.55));
        });
        break;
      }
      case 'moon2': // a crescent sleeps, z's float up
        each((x, y) => { if (Math.hypot(x - 9, y - 13) <= 6.5 && Math.hypot(x - 11.5, y - 11) > 5.6) put(b, x, y, V(0.85)); });
        for (let k = 0; k < 3; k++) { const p = ((t + k * 600) % 1800) / 1800; sprite(b, Z4, 14 + Math.round(p * 6), 14 - Math.round(p * 12), V(0.95 * (1 - p * 0.7))); }
        break;
      case 'eyes1': { // one big eye looks round and blinks
        if ((t % 1600) > 1450) { for (let x = 2; x <= 22; x++) put(b, x, 12, V(0.9)); break; }
        const lx = 12 + Math.round(4 * Math.sin(t / 400));
        each((x, y) => {
          const e = Math.pow((x - 12) / 10.5, 2) + Math.pow((y - 12) / 6.2, 2), d = Math.hypot(x - lx, y - 12);
          if (e <= 1 && e >= 0.72) put(b, x, y, V(0.85));
          else if (e < 0.72 && d <= 2.2) put(b, x, y, V(1));
          else if (e < 0.72 && d >= 3.2 && d <= 4.2) put(b, x, y, V(0.6));
        });
        break;
      }
      case 'eyes2': { // two eyes roll round, the right one winks
        const lx = Math.round(1.6 * Math.cos(t / 250)), ly = Math.round(1.2 * Math.sin(t / 250)), wink = (t % 1400) > 1100;
        for (const cx of [7, 17]) {
          if (wink && cx === 17) { for (let x = cx - 4; x <= cx + 4; x++) put(b, x, 12, V(0.9)); continue; }
          each((x, y) => {
            const e = Math.pow((x - cx) / 4.6, 2) + Math.pow((y - 12) / 3.4, 2);
            if (e <= 1 && e >= 0.45) put(b, x, y, V(0.85));
            if (e < 1 && Math.abs(x - cx - lx) <= 1 && Math.abs(y - 12 - ly) <= 1) put(b, x, y, V(1));
          });
        }
        break;
      }
      case 'smile1': { // laughing: squeezed eyes, open mouth, it shakes
        const sx = Math.round(Math.sin(t / 60));
        each((x, y) => { const X = x - sx, d = Math.hypot(X - 12, y - 12); if ((d >= 10 && d <= 11) || (y >= 14 && Math.hypot(X - 12, y - 13) <= 6.2)) put(b, x, y, V(0.9)); });
        line(b, 6 + sx, 7, 9 + sx, 9, V(0.9)); line(b, 9 + sx, 9, 6 + sx, 11, V(0.9));
        line(b, 18 + sx, 7, 15 + sx, 9, V(0.9)); line(b, 15 + sx, 9, 18 + sx, 11, V(0.9));
        break;
      }
      case 'smile2': // a wink and a kiss
        each((x, y) => {
          const d = Math.hypot(x - 12, y - 12), m = Math.hypot(x - 12, y - 11);
          if ((d >= 10 && d <= 11) || (y >= 7 && y <= 10 && (x === 8 || x === 9)) || (y === 9 && x >= 14 && x <= 17) || (y >= 14 && m >= 5.4 && m <= 6.5)) put(b, x, y, V(0.9));
        });
        if (t > 500) sprite(b, HEART5, 17, 3 - Math.floor(((t - 500) % 900) / 900 * 3), V(0.85));
        break;
      case 'fire1': { // the flame of Glyph Flame rises from the bottom of the disc, sparks fly out of its tips
        const grow = clamp(t / 400, 0, 1);
        each((x, y) => {
          const rise = (y - 4) / 20, n = noise(x * 0.45, y * 0.35 + t / 110) * 0.65 + noise(x * 0.9, y * 0.7 + t / 60) * 0.35;
          const v = rise * 1.5 - 0.62 - (1 - grow) * 0.8 + (n - 0.5) * 0.9 - Math.abs(x - 12) / 26;
          if (v > 0.05) put(b, x, y, V(clamp(v * 1.6, 0, 1)));
        });
        const m = Math.floor(t / 350), ph = (t % 350) / 350;
        for (let i = 0; i < 4; i++) put(b, Math.round(8 + hash(m * 11 + i) * 8 + Math.sin(ph * 3 + i) * 1.2), Math.round(12 - ph * 9 - hash(m * 5 + i) * 2), V((1 - ph) * 0.9 * grow));
        break;
      }
      case 'fire2': { // a match is struck: it slides, flares and burns with a flickering flame
        const sx = t < 250 ? Math.round((1 - t / 250) * 6) : 0;
        line(b, 5 + sx, 21, 14 + sx, 12, V(0.45));
        for (let dx = 0; dx <= 1; dx++) for (let dy = 0; dy <= 1; dy++) put(b, 15 + sx + dx, 10 + dy, V(t < 250 ? 0.6 : 0.95));
        if (t >= 250 && t < 500) { const r = (t - 250) / 250 * 7; each((x, y) => { if (Math.abs(Math.hypot(x - 15.5, y - 10.5) - r) < 0.7) put(b, x, y, V(0.8 * (1 - (t - 250) / 250))); }); }
        if (t >= 250) {
          const g = clamp((t - 250) / 300, 0, 1), fl = hash(Math.floor(t / 80) * 3), h = (4 + 3 * g) * (0.85 + 0.3 * fl);
          each((x, y) => {
            const up = 10 - y; // rows above the head
            if (up < -1 || up > h) return;
            const w = 2.2 * g * Math.sin(Math.PI * (up + 1) / (h + 1)) + 0.3; // a teardrop
            const dist = Math.abs(x - (15.5 + (fl - 0.5) * 0.8 * up / h));
            if (dist <= w) put(b, x, y, V(dist < w * 0.45 && up < h * 0.6 ? 1 : 0.55));
          });
        }
        break;
      }
    }
  }
  // the groove: a word with nothing of its own moves with the beat, one way a line (13.12.2026: on the owner's playlist half
  // the song was a bare word on black). [ph] is how far into beat [n] it is.
  const GROOVE_RU = ['эквалайзер', 'край вспыхивает', 'искры', 'бегущие огни', 'слово подпрыгивает'];
  function groove(k, b, ph, n, sm) {
    switch (k) {
      case 0: for (let x = 4; x <= 20; x += 2) { // an equaliser under the word, its echo over it
        const h = Math.round((1 + hash(n * 13 + x) * 5) * Math.pow(1 - ph, 1.3));
        for (let j = 0; j < h; j++) { put(b, x, 23 - j, 0.55); put(b, x, 1 + j, 0.3); }
      } break;
      case 1: { const v = (n % 4 === 0 ? 0.8 : 0.55) * (1 - ph) * (1 - ph); RIM.forEach(([x, y]) => put(b, x, y, v)); break; }
      case 2: for (let j = 0; j < 8; j++) { // sparks fly off the word on every beat
        const a = j / 8 * 2 * Math.PI + n * 0.7, r = 7 + ph * 6, x = Math.round(12 + r * Math.cos(a)), y = Math.round(12 + r * Math.sin(a));
        if (y < 8 || y > 16) put(b, x, y, 0.75 * (1 - ph));
      } break;
      case 3: { // two lights run round the rim, a lap in four beats
        const L = RIM.length, h = Math.floor(((((n + ph) / 4) % 1) + 1) % 1 * L);
        for (let j = 0; j < 6; j++) for (const o of [0, L >> 1]) { const c = RIM[((h + o - j) % L + L) % L]; put(b, c[0], c[1], 0.8 - j * 0.12); }
        break;
      }
      case 4: { const L = Math.round(6 * (1 - ph)); for (let x = 12 - L; x <= 12 + L; x++) put(b, x, sm ? 17 : 18, 0.5); break; }
    }
  }
  function inPoly(x, y, p) {
    let c = false;
    for (let i = 0, j = p.length - 1; i < p.length; j = i++) if ((p[i][1] > y) !== (p[j][1] > y) && x < (p[j][0] - p[i][0]) * (y - p[i][1]) / (p[j][1] - p[i][1]) + p[i][0]) c = !c;
    return c;
  }

  // every animation leaves its own way in its last half second (one fade-out for all read as the same ending every time)
  const EXIT = { ripple: 'shrink', vinyl: 'slide', eq: 'sink', warp: 'expand', comet: 'slide', fireworks: 'sink', spiral: 'shrink', ecg: 'squash',
    rain: 'sink', cube: 'shrink', wave: 'squash', tennis: 'split', globe: 'iris', radar: 'sweep', matrix: 'sink', dna: 'split', lava: 'rise',
    snake: 'dissolve', cradle: 'squash', tunnel: 'expand', kaleido: 'iris' };
  const EXIT_RU = { shrink: 'сжимается в точку', expand: 'разлетается', sink: 'тонет вниз', rise: 'уплывает вверх', slide: 'уезжает вправо',
    squash: 'сплющивается в линию', split: 'половинки разъезжаются', iris: 'круг закрывается', sweep: 'стирается по кругу', dissolve: 'рассыпается' };
  function leave(how, src, b, q) {
    const at = (x, y) => x >= 0 && y >= 0 && x < 25 && y < 25 ? src[y * 25 + x] : 0;
    const w = q * q; // moves off slowly, then faster
    for (let y = 0; y < 25; y++) for (let x = 0; x < 25; x++) {
      const i = y * 25 + x;
      if (!VIS[i]) continue;
      let v;
      if (how === 'shrink') { const k = 1 - w; v = k > 0.08 ? at(Math.round(12 + (x - 12) / k), Math.round(12 + (y - 12) / k)) : 0; }
      else if (how === 'expand') { const k = 1 + 2 * w; v = at(Math.round(12 + (x - 12) / k), Math.round(12 + (y - 12) / k)) * (1 - q); }
      else if (how === 'sink') v = at(x, y - Math.round(w * 25));
      else if (how === 'rise') v = at(x, y + Math.round(w * 25));
      else if (how === 'slide') v = at(x - Math.round(w * 25), y);
      else if (how === 'squash') { const k = 1 - w; v = k > 0.08 ? at(x, Math.round(12 + (y - 12) / k)) : 0; }
      else if (how === 'split') v = x < 12 ? at(x + Math.round(w * 13), y) : x > 12 ? at(x - Math.round(w * 13), y) : 0;
      else if (how === 'iris') v = Math.hypot(x - 12, y - 12) > 13.5 * (1 - w) ? 0 : at(x, y);
      else if (how === 'sweep') v = ((Math.atan2(x - 12, 12 - y) / (2 * Math.PI)) + 1) % 1 < q ? 0 : at(x, y);
      else v = hash(i * 7 + 3) < q ? 0 : at(x, y);
      if (v > 0) put(b, x, y, v);
    }
  }
  // interludes (in pauses between lines): in for 200 ms, out the animation's own way
  function inter(kind, b, t, D) {
    const X = Math.min(500, D * 0.2);
    if (t <= D - X) { inter0(kind, b, t, D); return; }
    const tmp = buf(); inter0(kind, tmp, t, D);
    leave(EXIT[kind] || 'dissolve', tmp, b, (t - (D - X)) / X);
  }
  function inter0(kind, b, t, D) {
    const f = clamp(t / 200, 0, 1);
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
      case 'tennis': case 'globe': case 'radar': case 'matrix': { // the pictures of "game", "world", "search" and "code", for a whole pause
        const tmp = buf(); pict({ tennis: 'game', globe: 'globe', radar: 'radar', matrix: 'code' }[kind], tmp, t, 1e9);
        for (let i = 0; i < 625; i++) if (tmp[i] > 0) put(b, i % 25, (i / 25) | 0, tmp[i] * f);
        break;
      }
      case 'dna': // a double helix turns: the strand in front is the brighter one
        for (let x = 0; x < 25; x++) {
          const ph = x * 0.45 - t * 0.004, sn = Math.sin(ph), z = Math.cos(ph), y1 = 12 + Math.round(7 * sn), y2 = 12 - Math.round(7 * sn);
          if (x % 3 === 0) for (let y = Math.min(y1, y2) + 1; y < Math.max(y1, y2); y++) put(b, x, y, 0.22 * f);
          put(b, x, y1, (0.6 + 0.4 * z) * f); put(b, x, y2, (0.6 - 0.4 * z) * f);
        }
        break;
      case 'lava': // three blobs merge and part
        each((x, y) => {
          if (Math.abs(x - 12) > 9 || Math.abs(y - 12) > 9) return;
          let v = 0;
          for (let k = 0; k < 3; k++) {
            const cx = 12 + 6 * Math.sin(t * 0.0011 * (k + 1) + k * 2.1), cy = 12 + 6.5 * Math.cos(t * 0.0009 * (k + 1.3) + k), r = 3.4 - k * 0.5;
            v += r * r / (Math.pow(x - cx, 2) + Math.pow(y - cy, 2) + 0.5);
          }
          if (v > 1) put(b, x, y, (v > 1.5 ? 0.95 : 0.5) * f);
        });
        break;
      case 'snake': { // a snake crawls to an apple and eats it; the next one appears
        const Q = u => [Math.round(12 + 9 * Math.sin(u * 0.0019)), Math.round(12 + 9 * Math.sin(u * 0.0027 + 1))];
        const [ax, ay] = Q((Math.floor(t / 2000) + 1) * 2000); put(b, ax, ay, (0.65 + 0.35 * Math.sin(t / 110)) * f);
        for (let j = 17; j >= 0; j--) { const [x, y] = Q(t - j * 45); put(b, x, y, (1 - j / 20) * f); }
        break;
      }
      case 'cradle': { // Newton's cradle: the end balls swing in turn
        const sw = Math.sin(t * 0.0055);
        for (let x = 4; x <= 20; x++) put(b, x, 6, 0.5 * f);
        for (let k = 0; k < 5; k++) {
          const a = (k === 0 && sw < 0) || (k === 4 && sw > 0) ? sw * 0.5 : 0, px = 6 + k * 3;
          const bx = Math.round(px + 11 * Math.sin(a)), by = Math.round(6 + 11 * Math.cos(a));
          line(b, px, 6, bx, by, 0.3 * f);
          for (let dy = -1; dy <= 1; dy++) for (let dx = -1; dx <= 1; dx++) if (dx === 0 || dy === 0) put(b, bx + dx, by + dy, 0.95 * f);
        }
        break;
      }
      case 'tunnel': // square frames fly at you, turning
        each((x, y) => {
          const dx = x - 12, dy = y - 12; let v = 0;
          for (let k = 0; k < 4; k++) {
            const sz = (t * 0.006 + k * 3.5) % 14, a = t * 0.0006 + sz * 0.07, u = dx * Math.cos(a) + dy * Math.sin(a), w = -dx * Math.sin(a) + dy * Math.cos(a);
            if (Math.abs(Math.max(Math.abs(u), Math.abs(w)) - sz) < 0.55) v = Math.max(v, 0.25 + 0.75 * sz / 14);
          }
          if (v) put(b, x, y, v * f);
        });
        break;
      case 'kaleido': // a kaleidoscope: eight mirrored sectors
        each((x, y) => {
          const ax = Math.abs(x - 12), ay = Math.abs(y - 12), p = Math.min(ax, ay), q = Math.max(ax, ay);
          const v = Math.sin(p * 0.9 + t * 0.003) + Math.sin(q * 0.7 - t * 0.004) + Math.sin((p + q) * 0.5 + t * 0.002);
          if (v > 0.8) put(b, x, y, Math.min(1, 0.4 + 0.3 * (v - 0.8)) * f);
        });
        break;
    }
  }
  // a number as big as the disc: the font scaled [sc] times, centred
  function bigText(b, s, sc, v) {
    const y0 = Math.floor((25 - 7 * sc) / 2);
    let x = Math.floor((25 - textWidth(s) * sc) / 2);
    for (const c of s) {
      const g = FONT[c]; if (!g) continue;
      for (let r = 0; r < 7; r++) for (let k = 0; k < g[r].length; k++) if (g[r][k] === '#')
        for (let a = 0; a < sc; a++) for (let q = 0; q < sc; q++) put(b, x + k * sc + a, y0 + r * sc + q, v);
      x += (g[0].length + 1) * sc;
    }
  }
  function comet(b, t, f) {
    const n = RIM.length, head = Math.floor(((t / 1300) % 1) * n);
    for (let j = 0; j < 14; j++) { const [x, y] = RIM[(head - j + n) % n]; put(b, x, y, (1 - j / 14) * f); }
  }

  // ---------- one frame
  // A short pause between lines (under 3 s): the last word stays, dimming to half, and crumbles away just before the next
  // words. With no word just before it ([f.lone]: the start of a song, after the title) a music note waits instead.
  function rest(song, f, tau, D, dec) {
    if (f.lone) { if (D >= 300) pict('note', dec, tau, D); return; }
    const X = Math.min(GLOW, D / 2);
    glow(song, f.after, clamp((tau - (D - X)) / X, 0, 1), dec, 1 - 0.5 * clamp(tau / 1500, 0, 1));
  }

  // the countdown to the words, three ways in turn: three squares go out, 3-2-1, the rim runs out
  const COUNT_RU = { squares: 'три квадрата', digits: 'цифры 3-2-1', ring: 'кольцо тает' };
  function count(kind, b, tau, D) {
    const v = 0.8 * clamp(tau / XF, 0, 1), lit = 3 - Math.floor(3 * tau / D);
    if (kind === 'digits') bigText(b, String(lit), 2, v);
    else if (kind === 'ring') {
      const left = 1 - tau / D;
      for (const [x, y] of RIM) if (((Math.atan2(x - 12, 12 - y) / (2 * Math.PI)) + 1) % 1 < left) put(b, x, y, v);
      plus(b, 12, 12, v * (0.5 + 0.5 * Math.cos(Math.PI * 2 * 3 * tau / D)));
    } else for (let k = 0; k < lit; k++) sprite(b, ['###', '###', '###'], 5 + k * 6, 11, v);
  }

  // the word [p] as it last looked, at brightness [dim], crumbling away dot by dot ([q] 0..1) into whatever comes next
  function glow(song, p, q, dec, dim) {
    const tmp = buf(), junk = buf();
    if (drawItem(song, p, p.e - 1, tmp, junk, [])) for (let i = 0; i < 625; i++) tmp[i] = VIS[i] && !(tmp[i] > 0) ? 0.32 : 0;
    // never under 0.2 (a whispered word held at half would all but vanish)
    for (let i = 0; i < 625; i++) if (tmp[i] > 0 && hash(i * 7 + p.s) >= q * 0.9) dec[i] = Math.max(dec[i], tmp[i] * dim * (1 - q * 0.6), Math.min(tmp[i], 0.2));
  }

  // the end of the song: the picture closes like an iris in its last 1.2 s
  const FINALE = 1200;
  function iris(out, left) {
    if (left >= FINALE) return;
    const R = 13.5 * left / FINALE;
    for (let i = 0; i < 625; i++) {
      if (!VIS[i]) continue;
      const d = Math.hypot(i % 25 - 12, ((i / 25) | 0) - 12);
      if (d > R + 0.7) out[i] = 0; else if (d > R - 0.7 && R > 0.5) out[i] = Math.max(out[i], 0.8);
    }
  }

  function frameAt(song, t, info) {
    const text = buf(), dec = buf();
    const opt = song.opt;
    const it = song.items.find(i => t >= i.s && t < i.e);
    const labels = [];
    const inv = it ? drawItem(song, it, t, text, dec, labels) : false;
    if (!it) {
      // before a picture or an animation the word just sung crumbles away under it (a short pause holds the word: rest)
      let p = null; for (const i of song.items) { if (i.e <= t) p = i; else break; }
      const held = song.fx.some(f => f.type === 'rest' && !f.lone && t >= f.s && t < f.e);
      if (p && !held && t - p.e < GLOW) { glow(song, p, (t - p.e) / GLOW, dec, 1); labels.push('слово рассыпается'); }
    }
    for (const f of song.fx) {
      if (t < f.s || t >= f.e) continue;
      const tau = t - f.s, D = f.e - f.s;
      if (f.type === 'pict') { pict(f.kind, dec, tau, D, f.pv); labels.push('картинка в паузе: ' + KIND_RU[f.kind]); }
      // a flash right before the words never runs out to black: the word cuts in over its last look
      if (f.type === 'burst') { const dd = D * 1.6, cap = !f.toWords ? dd : f.kind === 'ripple' ? dd - 100 : dd - 0.4 * Math.min(500, dd * 0.2); inter(f.kind, dec, Math.min(tau * 1.6, cap), dd); labels.push('конец строки припева: вспышка — ' + INTER_RU[f.kind]); }
      if (f.type === 'inter') { inter(f.kind, dec, tau, D); labels.push('пауза без слов: ' + INTER_RU[f.kind]); }
      if (f.type === 'rest') { rest(song, f, tau, D, dec); labels.push(f.lone ? 'до первой строки: нота' : 'пауза между строками: слово остаётся'); }
      if (f.type === 'count') { count(f.kind, dec, tau, D); labels.push('отсчёт до строки: ' + COUNT_RU[f.kind]); }
      if (f.type === 'title') {
        const s = titleText(song); drawText(text, s, 24 - Math.floor(tau * 16 / 1000), 9, 1); // its first column at once
        labels.push('начало песни: исполнитель и название');
      }
    }
    // keep decorations off the letters: 1 LED of black around every lit letter cell
    const out = buf();
    if (inv) {
      // chorus: the whole disc lit, the letters dark; the first word of the line lands with a brighter flash
      const field = it.first && t - it.s < 120 ? 0.6 : 0.32;
      for (let i = 0; i < 625; i++) out[i] = VIS[i] ? (text[i] > 0 ? 0 : field) : 0;
      if (opt.fx) iris(out, song.end - t);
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
    if (opt.fx) iris(out, song.end - t);
    if (info) { info.item = it || null; info.labels = labels; if (song.end - t < FINALE) labels.push('конец песни: круг закрывается'); }
    return out;
  }

  const KIND_RU = { heart: 'сердце', star: 'звезда', sun: 'солнце', moon: 'луна', fire: 'огонь', rain: 'дождь и слёзы', sea: 'море', boom: 'взрыв', money: 'деньги', blood: 'кровь', snow: 'снег и холод', note: 'музыка',
    light: 'свет', eyes: 'глаза', phone: 'телефон', clock: 'часы', car: 'дорога', sky: 'небо и птица', skull: 'череп', crown: 'корона', bolt: 'молния', smile: 'смайлик', flower: 'цветок', home: 'дом',
    broken: 'разбитое сердце', angel: 'ангел', devil: 'чёрт', cat: 'кот', ghost: 'призрак', rocket: 'ракета', globe: 'глобус', game: 'игра', code: 'код',
    tree: 'ёлка', gift: 'подарок', radar: 'радар', smoke: 'дым', glass: 'бокал',
    dog: 'собака', bfly: 'бабочка', gem: 'бриллиант', lips: 'губы', plane: 'самолёт', coffee: 'кофе', camera: 'фотоаппарат', dice: 'кубик',
    inf: 'бесконечность', mail: 'письмо', wish: 'падающая звезда', sad: 'грусть', alone: 'один под фонарём', ear: 'наушники', disco: 'диско-шар' };
  const TRICK_RU = { glitch: 'глитч', crack: 'слово треснуло', fall: 'буквы падают', rise: 'буквы взлетают', echo: 'эхо', mirror: 'отражение', wind: 'сдувает ветром',
    flip: 'переворот', drunk: 'буквы шатаются', whisper: 'шёпотом', loud: 'крик', fast: 'на скорости', wait: 'три точки', jump: 'слово прыгает',
    grow: 'слово растёт', shrink: 'слово сжимается', shiver: 'буквы дрожат', melt: 'буквы тают', slice: 'слово разрезано', join: 'половинки сходятся',
    part: 'половинки расходятся', pulse: 'бьётся как сердце', flicker: 'мерцает как неон', back: 'задом наперёд' };
  const INTER_RU = { tennis: 'теннис', globe: 'глобус', radar: 'радар', matrix: 'цифровой дождь', dna: 'спираль ДНК', lava: 'лава-лампа', snake: 'змейка',
    cradle: 'маятник Ньютона', tunnel: 'тоннель', kaleido: 'калейдоскоп', ripple: 'круги', eq: 'эквалайзер', comet: 'комета', spiral: 'спираль', rain: 'ливень', wave: 'волна', vinyl: 'пластинка', warp: 'полёт сквозь звёзды', fireworks: 'салют', ecg: 'кардиограмма', cube: 'куб' };
  const STYLE_RU = { wipe: 'открывается слева направо', cascade: 'буквы падают по очереди', curtain: 'половинки съезжаются', up: 'выезжает снизу', drop: 'падает сверху', dissolve: 'проявляется по точкам', type: 'печатается по буквам' };

  function drawItem(song, it, t, text, dec, labels) {
    const fx = song.opt.fx;
    const tau = t - it.s, D = it.e - it.s;
    const inv = !!(fx && it.inv);
    // counting: the number itself, as big as the disc
    if (fx && it.num != null) {
      const s = String(it.num), sc = s.length > 1 ? 2 : 3;
      bigText(text, s, tau < 70 ? sc - 1 : sc, it.adlib ? 0.45 : 1);
      if (!inv && tau < 250) RIM.forEach(([x, y]) => put(dec, x, y, 0.8 * (1 - tau / 250)));
      labels.push('счёт: большая цифра');
      return inv;
    }
    // a trick: the word's meaning moves its own letters (never in the inverted chorus; the explosion has its own)
    const tr = fx && !inv && it.acc !== 'boom' ? it.trick : null;
    // which frame of a long word
    let acc = 0, fr = it.frames[0], ft = tau, fD = D;
    for (const f of it.frames) { const d = f.f * D; if (tau < acc + d) { fr = f; ft = tau - acc; fD = d; break; } acc += d; }
    // how the word comes in: its line's style for 150 ms; quick words and the chorus just cut in
    const E = 150, styled = fx && !inv && D >= 350 && it.style !== 'cut' && tr !== 'fast' && !it.stut;
    const style = styled && tau < E ? it.style : 'cut', k = tau / E;
    let dx = 0, oy = 0, nMax = Infinity;
    const all = fr.marquee || fr.lines.join('');
    if (style === 'up') oy = Math.round(5 * (1 - k));
    if (style === 'drop') oy = -Math.round(5 * (1 - k));
    if (style === 'type') nMax = Math.max(1, Math.ceil(k * [...all].filter(c => FONT[c]).length));
    if (fx && it.ex && tau < 350) dx = [1, -1, 1, -1, 1, -1, 0][Math.floor(tau / 50)] || 0;
    if (fx && it.acc === 'boom' && tau < D - 450) dx = Math.round((hash(Math.floor(t / 60)) - 0.5) * 2);
    if (tr === 'loud' && tau < 480) dx = Math.floor(tau / 80) % 2 ? -1 : 1; // two frames a side: at 60 ms it jittered unevenly
    if (tr === 'drunk') dx += Math.round(1.5 * Math.sin(t / 420));
    if (tr === 'fast' && tau < 180) dx += Math.round(25 * Math.pow(1 - tau / 180, 2));
    if (tr === 'shiver') dx += Math.round((hash(Math.floor(t / 70) + 3) - 0.5) * 1.6);
    // "п-п-прощай": the first letter alone blinks once for every stutter, then the word comes
    const stOn = fx && !!it.stut && tau < Math.min(D * 0.45, it.stut * 200);
    if (stOn) nMax = 1;
    const one = !fr.marquee && fr.lines.length === 1, room = one || !!fr.marquee;
    const sm = !!fr.small; // the small font: rows 10..14 alone, 7..11 and 13..17 on two lines
    // a word as wide as the matrix shakes only as far as the matrix goes (a column of its letters fell off the edge); a quick
    // word still flies in from the right
    if (one && tr !== 'fast') { const w1 = textWidth(fr.lines[0], sm), x0 = Math.floor((25 - w1) / 2); dx = clamp(dx, Math.min(0, -x0), Math.max(0, 25 - w1 - x0)); }
    const bounce = fx && (it.wave || it.acc === 'smile');
    const vib = fx && it.held && one && tau > 300;
    // the groove (one of five ways a line) for a word with nothing of its own; on the beat the word may hop
    const grooveOn = fx && !inv && !it.acc && !tr && !it.seq && !it.dots && !it.held && !it.q && !bounce && !it.stut;
    let gP = song.pulse.p; while (gP < 340) gP *= 2;
    const gb = (t - song.pulse.a) / gP, gn = Math.floor(gb), gph = gb - gn, gk = grooveOn ? it.line % 5 : -1;
    const gdy = gk === 4 && gph < 0.18 ? -1 : 0;
    // a living word beats like a heart, a dark one flickers like neon, a word that trails off ("...") fades, a stuttered letter blinks
    const pb = (tau % 800) / 800;
    const vx = (tr === 'pulse' && !(pb < 0.15 || (pb > 0.28 && pb < 0.4)) ? 0.6 : 1) * (tr === 'flicker' && hash(Math.floor(t / 90) * 3 + it.s) < 0.2 ? 0.25 : 1)
      * (fx && it.dots && !inv ? 1 - 0.6 * clamp((tau - D * 0.6) / (D * 0.4), 0, 1) : 1) * (stOn && tau % 200 >= 120 ? 0.15 : 1); // the letter blinks down, the matrix never goes black
    // the same word again and again: from half brightness up to full
    const v = (!styled && tau < 60 && !inv ? 0.55 : 1) * (it.adlib ? 0.45 : 1) * (tr === 'whisper' ? 0.4 : 1) * (fx && it.reps ? 0.5 + 0.5 * it.rep / (it.reps - 1) : 1) * vx;
    const count = s => [...s].filter(c => FONT[c]).length;
    // fall, rise and wind let the word be read first: they start in its last 45 % (0.6 s at most)
    const end = D - Math.min(D * 0.45, 600), late = D >= 500 && tau > end;
    const trickDy = i => {
      if (tr === 'jump') return -Math.round(3 * Math.abs(Math.sin(Math.PI * tau / 400)));
      if (tr === 'drunk') return Math.round(1.4 * Math.sin(t / 260 + i * 1.9));
      if (tr === 'shiver') return Math.round((hash(Math.floor(t / 50) * 7 + i * 13) - 0.5) * 2.4);
      if ((tr === 'fall' || tr === 'rise') && late) { const q = (tau - end - i * 70) / 300; return q > 0 ? Math.round(q * q * 18) * (tr === 'fall' ? 1 : -1) : 0; }
      return 0;
    };
    const dyFor = s => { const n = count(s); return i => trickDy(i)
      + (style === 'cascade' ? -Math.round(7 * (1 - clamp((k - 0.5 * i / n) / 0.5, 0, 1))) : 0); }; // letters drop in one after another
    // the lasting moves stay on the disc: a word as wide as the matrix bouncing lost its edge letters to the round rim
    const swayFor = s => { const n = count(s); return i => (bounce ? Math.round(1.5 * Math.sin(t / 110 - i * 0.9)) : 0) + (vib && i === n - 1 ? Math.round(Math.sin(t / 55)) : 0) + gdy
      + (fx && it.run && s === it.text && i >= it.run[0] && i < it.run[1] ? Math.round(1.5 * Math.sin(t / 90 - i * 1.1)) : 0); };
    const tmp = buf();
    if (fr.marquee) {
      const w = textWidth(fr.marquee), p = clamp((ft / fD - 0.15) / 0.7, 0, 1);
      drawText(tmp, fr.marquee, Math.round((25 - w) * p) + dx, 9 + oy, v, dyFor(fr.marquee), nMax, false, swayFor(fr.marquee));
    } else if (one) {
      // "big" starts in the small font and grows out of it; "little" shrinks into it
      const smd = sm || (tr === 'grow' && tau < Math.min(300, D * 0.25)) || (tr === 'shrink' && tau >= Math.min(400, D * 0.35));
      const w = textWidth(fr.lines[0], smd); drawText(tmp, fr.lines[0], Math.floor((25 - w) / 2) + dx, (smd ? 10 : 9) + oy, v, dyFor(fr.lines[0]), nMax, smd, swayFor(fr.lines[0]));
    } else {
      let n0 = 0; // letters on the lines above: a typed word goes on from the line before
      fr.lines.forEach((s, j) => {
        const y = fr.lines.length === 3 ? THREE_ROWS[j] : j ? 13 : sm ? 7 : 5;
        drawText(tmp, s, Math.floor((25 - textWidth(s, sm)) / 2) + dx, y + oy, v, dyFor(s), Math.max(0, nMax - n0), sm, swayFor(s));
        n0 += count(s);
      });
    }
    if (style === 'dissolve') for (let i = 0; i < 625; i++) if (hash(i * 7 + it.s) > 0.35 + 0.65 * k) tmp[i] = 0;
    if (style === 'wipe') { // from the word's own left edge
      let x0 = 25; for (let i = 0; i < 625; i++) if (tmp[i] > 0 && i % 25 < x0) x0 = i % 25;
      for (let i = 0; i < 625; i++) if (i % 25 > x0 + 2 + k * 25) tmp[i] = 0;
    }
    // tricks that move the lit cells of the finished word
    let word = tmp, wx0 = 25, wx1 = -1;
    for (let i = 0; i < 625; i++) if (tmp[i] > 0) { const x = i % 25; if (x < wx0) wx0 = x; if (x > wx1) wx1 = x; }
    const xc = Math.round((wx0 + wx1) / 2), n90 = Math.floor(t / 90), burst = tau < 180 || hash(Math.floor(t / 270) + 0.5) < 0.5;
    // double-struck letters: a word grown to its full size, a word shouted in capitals
    const bold = (tr === 'grow' && tau > D * 0.6) || (fx && !!it.caps && !inv && tau < 300);
    const lq = late ? clamp((tau - end) / (D - end), 0, 1) : 0;
    if (tr === 'glitch' || tr === 'flip' || tr === 'crack' || tr === 'fast' || tr === 'wind' || tr === 'melt' || tr === 'slice' || tr === 'join' || tr === 'part' || tr === 'back'
      || style === 'curtain' || bold) {
      const u = tau - 200, turn = D >= 750 && u >= 0 && u % 1400 < 500 ? Math.cos((u % 1400) / 500 * 2 * Math.PI) : 1;
      word = buf();
      for (let i = 0; i < 625; i++) if (tmp[i] > 0) {
        const x = i % 25, y = (i / 25) | 0; let X = x, Y = y, vv = tmp[i];
        if (tr === 'glitch' && burst) { // rows jump aside, now and then one drops out
          if (hash(n90 * 13 + y * 7) < 0.08) continue;
          if (hash(n90 * 31 + y) < 0.35) X = x + Math.round((hash(n90 * 17 + y * 3) - 0.5) * 6);
        }
        if (tr === 'flip') Y = 12 + Math.round((y - 12) * turn); // a full turn about the middle row
        if (tr === 'crack' && tau >= 140) Y = y + (x < xc + [0, 1, 0, -1][y % 4] ? -1 : 1); // the halves slip along a zigzag
        if (tr === 'fast' && room && y <= 11) X = x + 1; // leaning forward
        if (tr === 'wind' && late) { // blown off to the right, the right end first
          const q = clamp((tau - end - (wx1 - x) * 12) / 320, 0, 1);
          X = x + Math.round(q * (6 + hash(i) * 12)); Y = y + Math.round((hash(i + 7) - 0.6) * q * 7); vv *= 1 - q;
        }
        if (tr === 'slice' && tau >= 160) X = x + (y <= 11 ? -1 : 1) * Math.min(2, Math.round((tau - 160) / 80)); // the top slides off the bottom
        if (tr === 'join' && tau < 260) X = x + (x < xc ? -1 : 1) * Math.round(8 * Math.pow(1 - tau / 260, 2)); // the halves come together
        if (style === 'curtain') X += (x < xc ? -1 : 1) * Math.round(10 * (1 - k));
        if (tr === 'part' && late) { X = x + (x < xc ? -1 : 1) * Math.round(lq * lq * 10); vv *= 1 - 0.6 * lq; } // the halves drift apart
        if (tr === 'back' && tau < 280) X = wx0 + wx1 - x; // mirrored first, then it snaps round
        if (tr === 'melt' && late) vv *= 1 - 0.4 * lq;
        put(word, X, Y, vv);
        if (bold) put(word, X + 1, Y, vv);
      }
      if (tr === 'melt' && late) for (let x = 0; x < 25; x++) { // drops run down from the letters
        if (hash(x * 5 + it.s) >= 0.6) continue;
        let by = -1; for (let y = 24; y >= 0; y--) if (tmp[y * 25 + x] > 0) { by = y; break; }
        const L = by < 0 ? 0 : Math.round(lq * (2 + hash(x * 3 + it.s) * 6));
        for (let j = 1; j <= L; j++) put(word, x, by + j, 0.8 - 0.5 * j / L);
      }
      if (tr === 'slice' && tau >= 100 && tau < 220) for (let x = 0; x < Math.round((tau - 100) / 60 * 25); x++) put(word, x, 12, 1); // the blade
    }
    // explosion: the word flies apart in its last 450 ms
    if (fx && !inv && it.acc === 'boom' && D > 600 && tau > D - 450) {
      const q = (tau - (D - 450)) / 450;
      for (let i = 0; i < 625; i++) if (tmp[i] > 0) {
        const x = i % 25, y = (i / 25) | 0;
        put(text, Math.round(x + (x - 12) * q * 1.4 + (hash(i) - 0.5) * q * 4), Math.round(y + (y - 12) * q * 1.4 + (hash(i + 99) - 0.5) * q * 4), tmp[i] * (1 - q * 0.7));
      }
    } else for (let i = 0; i < 625; i++) text[i] = Math.max(text[i], word[i]);
    if (!fx) return false;
    const tags = [];
    if (styled) tags.push('подача строки: ' + STYLE_RU[it.style]);
    if (inv) tags.push('припев: инверсия');
    if (it.acc) {
      tags.push('акцент: ' + KIND_RU[it.acc]);
      // two lines leave no room above and below: no decorations there, the full picture still comes in the pause
      if (!inv && (fr.marquee || one)) deco(it.acc, dec, tau, it.pv);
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
    if (tr) {
      tags.push('прикол: ' + TRICK_RU[tr]);
      const s0 = one ? fr.lines[0] : '', w0 = textWidth(s0, sm), xs = Math.floor((25 - w0) / 2) + dx;
      switch (tr) {
        case 'glitch': if (burst) for (let k = 0; k < 5; k++) put(dec, Math.floor(hash(n90 * 3 + k) * 25), Math.floor(hash(n90 * 5 + k + 40) * 25), 0.5); break;
        case 'flip': comet(dec, tau, 0.6); break;
        case 'crack': if (tau >= 140) { // a flash on the rim, shards drop from the crack
          if (tau < 260) RIM.forEach(([x, y]) => put(dec, x, y, 0.8 * (1 - (tau - 140) / 120)));
          const q = (tau - 140) / 500;
          if (q < 1) for (let k = 0; k < 4; k++) put(dec, xc + Math.round((hash(k + it.s) - 0.5) * 8 * q), 17 + Math.round(q * q * 7), 0.7 * (1 - q));
        } break;
        case 'fast': if (room) for (let k = 0; k < 6; k++) { // speed lines
          const x = 28 - Math.floor((t * 0.06 + hash(k) * 40) % 40);
          for (let j = 0; j < 4; j++) put(dec, x + j, [2, 4, 6, 18, 20, 22][k], 0.6 - j * 0.12);
        } break;
        case 'wind': if (room) for (let k = 0; k < 6; k++) {
          const x = Math.floor((t * 0.03 + hash(k + 11) * 34) % 34) - 4;
          for (let j = 0; j < 3; j++) put(dec, x + j, [2, 4, 6, 18, 20, 22][k], 0.25 + j * 0.12);
        } break;
        case 'echo': if (one && tau >= 150) { // the word again under itself, then over, each fainter
          const p = (tau - 150) % 1100;
          if (p >= 150) drawText(dec, s0, xs, 17, 0.5 * clamp(1 - (p - 150) / 700, 0, 1), undefined, undefined, sm);
          if (p >= 350) drawText(dec, s0, xs, sm ? 3 : 1, 0.3 * clamp(1 - (p - 350) / 700, 0, 1), undefined, undefined, sm);
        } break;
        case 'mirror': if (room) for (let i = 0; i < 625; i++) if (tmp[i] > 0) { // upside down under the word, rippling like water
          const x = i % 25, y = (i / 25) | 0;
          const bot = sm ? 14 : 15; // the last row of the word: the small font is two rows shorter
          put(dec, x + Math.round(0.8 * Math.sin(t / 230 + y * 0.9)), 2 * bot + 2 - y, 0.42 - (bot - y) * 0.04);
        } break;
        case 'loud': { // the rim flashes, sound rings run out above and below
          if (tau < 300) RIM.forEach(([x, y]) => put(dec, x, y, 0.9 * (1 - tau / 300)));
          const p = (tau * 0.012) % 4.5;
          if (room) each((x, y) => { if ((y < 8 || y > 16) && Math.abs(Math.hypot(x - 12, y - 12) - 7.5 - p) < 0.6) put(dec, x, y, 0.75 * (1 - p / 4.5)); });
          break;
        }
        case 'wait': if (room) for (let k = 0; k < 3; k++) { // "..." as in a chat
          const on = Math.floor(tau / 220) % 4 === k;
          for (let a = 0; a < 2; a++) for (let q = 0; q < 2; q++) put(dec, 7 + k * 5 + a, 19 + q - (on ? 1 : 0), on ? 0.9 : 0.4);
        } break;
        case 'jump': if (one) { // its shadow shrinks as it goes up
          const L = Math.max(1, Math.round(w0 / 2) - 2 * Math.round(3 * Math.abs(Math.sin(Math.PI * tau / 400))));
          for (let x = 12 - L; x <= 12 + L; x++) put(dec, x, sm ? 17 : 18, 0.45);
        } break;
        case 'join': if (tau >= 260 && tau < 460) plus(dec, xc, 6, 0.9 * (1 - (tau - 260) / 200)); break; // a spark where they met
        case 'back': if (tau < 280) sprite(dec, ['.#.#', '#.#.', '.#.#'], 10, 3, 0.7); break; // a rewind sign
        case 'pulse': if (room) { // a heartbeat trace runs under the word
          const sh = Math.floor(tau / 40);
          for (let x = 2; x <= 22; x++) put(dec, x, 20 + [0, 0, 0, 0, 0, -1, 2, -3, 1, 0, 0, 0][((x - sh) % 12 + 12) % 12], 0.6);
        } break;
        case 'drunk': if (room) for (let k = 0; k < 3; k++) { // stars circle over its head
          const a = t / 300 + k * 2.094;
          plus(dec, 12 + Math.round(7 * Math.cos(a)), 4 + Math.round(2 * Math.sin(a)), 0.7);
        } break;
      }
    }
    if (it.reps) {
      tags.push('повтор: каждое следующее ярче');
      if (it.rep === it.reps - 1 && !inv && tau < 300) RIM.forEach(([x, y]) => put(dec, x, y, 0.9 * (1 - tau / 300)));
    }
    if (it.dots && room && !inv) { // "...": dots come one by one under the word as it fades
      for (let j = 0; j < 3; j++) if (tau >= D * (0.3 + 0.2 * j)) put(dec, 10 + 2 * j, sm ? 17 : 18, 0.7);
      tags.push('многоточие: слово затихает');
    }
    if (it.caps && !inv) { // shouted: struck twice as it lands, underlined
      tags.push('КАПС: жирно и с чертой');
      if (one && !it.held) { const w = textWidth(fr.lines[0], sm), x0 = Math.floor((25 - w) / 2) + dx; for (let x = x0; x < x0 + w; x++) put(dec, x, sm ? 16 : 17, 0.8); }
    }
    if (it.stut) tags.push('заикание: первая буква мигает');
    if (it.run) tags.push('тянет букву: она идёт волной');
    if (it.seq && !inv) {
      for (let j = 0; j < it.seq.n; j++) put(dec, 12 - (it.seq.n - 1) + 2 * j, 21, j === it.seq.i ? 0.95 : j < it.seq.i ? 0.3 : 0.12);
      tags.push('скороговорка: точки считают слова');
    }
    if (it.held && !it.acc && !tr && !inv) {
      const L = Math.round(11 * clamp(tau / D, 0, 1)), y = one ? 17 : fr.lines && fr.lines.length === 3 ? 22 : sm ? 20 : 21;
      for (let x = 12 - L; x <= 12 + L; x++) put(dec, x, y, 0.55);
      tags.push(one ? 'тянется: полоса и вибрато последней буквы' : 'тянется: полоса растёт');
    }
    if (it.chorus && !inv) {
      tags.push('припев');
      if (it.first && tau < 350) RIM.forEach(([x, y]) => put(dec, x, y, 0.9 * (1 - tau / 350)));
    }
    if (gk >= 0) { // two lines leave no room above and below: the rim instead of the equaliser and the sparks
      const gx = room ? gk : gk === 0 || gk === 2 ? 1 : gk;
      if (room || gx !== 4) groove(gx, dec, gph, gn, sm);
      tags.push('ритм: ' + GROOVE_RU[gx]);
    }
    if (fr.marquee) tags.push('длинное слово: бегущая строка');
    else if (fr.lines.length === 2) tags.push('длинное слово: две строки');
    else if (fr.lines.length === 3) tags.push('длинное слово: три строки');
    if (it.frames.length > 1) tags.push('длинное слово: по слогам');
    if (it.raw.includes(' ')) tags.push('быстрые слова склеены');
    labels.push(...tags);
    return inv;
  }

  const api = { VARS, GROOVE_RU, groove, FINALE, STYLES, EXIT, BURSTS, COUNTS, leave, count, fold, buildSong, frameAt, textWidth, drawText, layout, display, accentOf, FONT, SMALL, VIS, ROWS, buf, put, pict, inter, deco, KIND_RU, INTER_RU, TRICK_RU };
  if (typeof module !== 'undefined' && module.exports) module.exports = api; else root.GM = api;
})(typeof window !== 'undefined' ? window : globalThis);
