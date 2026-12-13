// Writes app/src/test/resources/parity.txt: what the prototype draws, for the Kotlin engine to match cell by cell.
// Run from the repo root: node docs/design/lyrics/fixtures.js. Uses a made-up song, no real lyrics.
const fs = require('fs');
const GM = require('./engine.js');
const out = [];
const enc = f => { const p = []; for (let i = 0; i < 625; i++) { const v = Math.round(f[i] * 1000); if (v) p.push(i + ':' + v); } return p.join(','); };
const SONG = {
  title: 'Test Song', artist: 'Nobody', end: 70000,
  lines: [
    { s: 9000, e: 11000, text: 'Я люблю тебя!', w: [['Я', 9000], ['люблю', 9050], ['тебя!', 9900]] },
    { s: 12000, e: 14500, text: 'Звёзды падают в рай', w: [['Звёзды', 12000], ['падают', 12700], ['в', 13400], ['рай', 13460]] },
    { s: 15200, e: 16800, text: 'Где же ты?', w: [['Где', 15200], ['же', 15500], ['ты?', 15800]] },
    { s: 17500, e: 20000, text: 'Ослепительный свет и май', w: [['Ослепительный', 17500], ['свет', 18600], ['и', 19000], ['май', 19100]] },
    { s: 21500, e: 23500, text: 'Ла ла ла, oh yeah', w: [['Ла', 21500], ['ла', 21800], ['ла,', 22100], ['oh', 22500], ['yeah', 22800]] },
    { s: 31500, e: 33500, text: 'Ла ла ла, oh yeah', w: [['Ла', 31500], ['ла', 31800], ['ла,', 32100], ['oh', 32500], ['yeah', 32800]] },
    { s: 34200, e: 37000, text: '(hey) Fire in the sky', w: [['(hey)', 34200], ['Fire', 34600], ['in', 35400], ['the', 35500], ['sky', 35600]] },
    { s: 38000, e: 41000, text: 'Достопримечательностями взрыв', w: [['Достопримечательностями', 38000], ['взрыв', 39900]] },
    { s: 43000, e: 47000, text: 'Кровь и деньги, время ждёт', w: [['Кровь', 43000], ['и', 43600], ['деньги,', 43700], ['время', 44700], ['ждёт', 45300]] },
    { s: 48000, e: 52000, text: 'Снег идёт, а я домой', w: [['Снег', 48000], ['идёт,', 48500], ['а', 49200], ['я', 49250], ['домой', 49300]] },
    { s: 53000, e: 56000, text: 'Сердце бьётся всё сильней', w: [['Сердце', 53000], ['бьётся', 53700], ['всё', 54400], ['сильней', 54700]] },
    { s: 57000, e: 62000, text: 'Underneath the starlight tonight', w: [['Underneath', 57000], ['the', 58200], ['starlight', 58400], ['tonight', 60000]] },
  ],
};
out.push(['src', SONG.title, SONG.artist, SONG.end].join('|'));
for (const l of SONG.lines) out.push(['line', l.s, l.e, l.text, l.w.map(([r, t]) => r + '~' + t).join(';')].join('|'));
const VARIANTS = [
  ['mix-sync-fx', { mode: 'mix', wordSync: true, fx: true }],
  ['chunks-sync-fx', { mode: 'chunks', wordSync: true, fx: true }],
  ['two-est-fx', { mode: 'two', wordSync: false, fx: true }],
  ['marquee-sync-plain', { mode: 'marquee', wordSync: true, fx: false }],
];
for (const [name, opt] of VARIANTS) {
  const song = GM.buildSong(SONG, opt);
  for (const it of song.items) out.push(['item', name, it.text, it.s, it.e, it.acc || '-', it.wave ? 1 : 0, it.style, it.inv ? 1 : 0, it.rhyme ? 1 : 0, it.held ? 1 : 0, it.adlib ? 1 : 0,
    it.frames.map(f => f.marquee ? '~' + f.marquee : (f.small ? '_' : '') + f.lines.join('/') + '@' + f.f.toFixed(4)).join('+')].join('|'));
  for (const f of song.fx) out.push(['fx', name, f.type, f.kind || '-', f.s, f.e].join('|'));
  for (let t = 0; t < song.end; t += 131) out.push(['frame', name, t, enc(GM.frameAt(song, t))].join('|'));
}
const PICS = ['heart', 'star', 'sun', 'moon', 'fire', 'rain', 'sea', 'boom', 'money', 'blood', 'snow', 'note',
  'light', 'eyes', 'phone', 'clock', 'car', 'sky', 'skull', 'crown', 'bolt', 'smile', 'flower', 'home'];
for (const k of PICS) for (const D of [900, 1700]) for (let t = 0; t < D; t += 97) { const b = GM.buf(); GM.pict(k, b, t, D); out.push(['pict', k, t, D, enc(b)].join('|')); }
for (const k of ['ripple', 'vinyl', 'eq', 'warp', 'comet', 'fireworks', 'spiral', 'ecg', 'rain', 'cube', 'wave'])
  for (const D of [3000, 4200]) for (let t = 0; t < D; t += 151) { const b = GM.buf(); GM.inter(k, b, t, D); out.push(['inter', k, t, D, enc(b)].join('|')); }
fs.writeFileSync(process.argv[2] || 'app/src/test/resources/parity.txt', out.join('\n') + '\n');
console.log('lines', out.length);
