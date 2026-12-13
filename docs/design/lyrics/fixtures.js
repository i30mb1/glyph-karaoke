// Writes app/src/test/resources/parity.txt: what the prototype draws, for the Kotlin engine to match cell by cell.
// Run from the repo root: node docs/design/lyrics/fixtures.js. Uses a made-up song, no real lyrics.
const fs = require('fs');
const GM = require('./engine.js');
const out = [];
const enc = f => { const p = []; for (let i = 0; i < 625; i++) { const v = Math.round(f[i] * 1000); if (v) p.push(i + ':' + v); } return p.join(','); };
const SONG = {
  title: 'Test Song', artist: 'Nobody', end: 128000,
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
    // tricks, counting, repeats and the new pictures
    { s: 63000, e: 66000, text: 'Раз, два, три, упал', w: [['Раз,', 63000], ['два,', 63700], ['три,', 64400], ['упал', 65100]] },
    { s: 67000, e: 70000, text: 'Hey hey hey, кружит ветер', w: [['Hey', 67000], ['hey', 67400], ['hey,', 67800], ['кружит', 68300], ['ветер', 69100]] },
    { s: 71000, e: 74000, text: 'Глюк в зеркале, снова тихо', w: [['Глюк', 71000], ['в', 71600], ['зеркале,', 71700], ['снова', 72600], ['тихо', 73200]] },
    { s: 75000, e: 78000, text: 'Кричу: беги! Подожди, прыгай', w: [['Кричу:', 75000], ['беги!', 75600], ['Подожди,', 76200], ['прыгай', 77100]] },
    { s: 79000, e: 82000, text: 'Пьяный ангел выше, выше', w: [['Пьяный', 79000], ['ангел', 79800], ['выше,', 80500], ['выше', 81200]] },
    { s: 83000, e: 86000, text: 'Он разбил мне сердце', w: [['Он', 83000], ['разбил', 83400], ['мне', 84300], ['сердце', 84700]] },
    { s: 87500, e: 90000, text: 'Кот ищет космос и дым', w: [['Кот', 87500], ['ищет', 88200], ['космос', 88900], ['и', 89500], ['дым', 89600]] },
    { s: 91000, e: 94500, text: 'Прыг, пьян, жду, broke, 10, 9', w: [['Прыг,', 91000], ['пьян,', 91700], ['жду,', 92400], ['broke,', 93000], ['10,', 93600], ['9', 94000]] },
    // the second batch: tricks, "...", CAPITALS, a stutter, a held letter, a patter line; the song ends with the iris
    { s: 96000, e: 99000, text: 'Big, мал, дрожу и таю', w: [['Big,', 96000], ['мал,', 96700], ['дрожу', 97300], ['и', 97900], ['таю', 98000]] },
    { s: 100000, e: 103000, text: 'Нож, рядом, прощай, живи', w: [['Нож,', 100000], ['рядом,', 100700], ['прощай,', 101400], ['живи', 102100]] },
    { s: 104000, e: 107000, text: 'Тьма, назад, собака навсегда', w: [['Тьма,', 104000], ['назад,', 104700], ['собака', 105400], ['навсегда', 106000]] },
    { s: 108000, e: 111500, text: 'Я... ЛЮБЛЮ, п-п-прости, дааа', w: [['Я...', 108000], ['ЛЮБЛЮ,', 108700], ['п-п-прости,', 109500], ['дааа', 110400]] },
    { s: 112500, e: 114400, text: 'мы бежим по краю ночи без огня', w: [['мы', 112500], ['бежим', 112770], ['по', 113040], ['краю', 113310], ['ночи', 113580], ['без', 113850], ['огня', 114120]] },
    // other alphabets: Ukrainian letters, Korean, a Latin letter with a mark, a word in Chinese characters (left out)
    { s: 116000, e: 119500, text: 'Він їде, 사랑해 mi corazón 愛', w: [['Він', 116000], ['їде,', 116600], ['사랑해', 117200], ['mi', 118000], ['corazón', 118300], ['愛', 119200]] },
  ],
};
out.push(['src', SONG.title, SONG.artist, SONG.end].join('|'));
for (const l of SONG.lines) out.push(['line', l.s, l.e, l.text, l.w.map(([r, t]) => r + '~' + t).join(';')].join('|'));
const VARIANTS = [
  ['mix-sync-fx', { mode: 'mix', wordSync: true, fx: true }],
  ['chunks-sync-fx', { mode: 'chunks', wordSync: true, fx: true }],
  ['two-est-fx', { mode: 'two', wordSync: false, fx: true }],
  // no word times, a beat heard: the words go on it
  ['mix-grid-fx', { mode: 'mix', wordSync: false, fx: true, grid: { p: 480, a: 130 } }],
  ['marquee-sync-plain', { mode: 'marquee', wordSync: true, fx: false }],
];
for (const [name, opt] of VARIANTS) {
  const song = GM.buildSong(SONG, opt);
  for (const it of song.items) out.push(['item', name, it.text, it.s, it.e, it.acc || '-', it.wave ? 1 : 0, it.style, it.inv ? 1 : 0, it.rhyme ? 1 : 0, it.held ? 1 : 0, it.adlib ? 1 : 0, it.trick || '-', it.num == null ? -1 : it.num, it.reps ? it.rep + '/' + it.reps : '-',
    (it.dots ? 'd' : '') + (it.caps ? 'c' : '') + (it.stut ? 's' + it.stut : '') + (it.run ? 'r' + it.run.join('-') : '') + (it.seq ? 'q' + it.seq.i + '/' + it.seq.n : '') || '-',
    it.frames.map(f => f.marquee ? '~' + f.marquee : (f.small ? '_' : '') + f.lines.join('/') + '@' + f.f.toFixed(4)).join('+')].join('|'));
  for (const f of song.fx) out.push(['fx', name, f.type, f.kind || '-', f.s, f.e].join('|'));
  for (let t = 0; t < song.end; t += 131) out.push(['frame', name, t, enc(GM.frameAt(song, t))].join('|'));
}
const PICS = ['heart', 'star', 'sun', 'moon', 'fire', 'rain', 'sea', 'boom', 'money', 'blood', 'snow', 'note',
  'light', 'eyes', 'phone', 'clock', 'car', 'sky', 'skull', 'crown', 'bolt', 'smile', 'flower', 'home',
  'broken', 'angel', 'devil', 'cat', 'ghost', 'rocket', 'globe', 'game', 'code', 'tree', 'gift', 'radar', 'smoke', 'glass',
  'dog', 'bfly', 'gem', 'lips', 'plane', 'coffee', 'camera', 'dice', 'inf', 'mail', 'wish', 'sad', 'alone', 'ear', 'disco'];
// every look of a picture: "heart:1" is its second one
const LOOKS = PICS.map(k => [k, 0]); for (const k in GM.VARS) for (let v = 1; v < GM.VARS[k]; v++) LOOKS.push([k, v]);
const kv = (k, v) => v ? k + ':' + v : k;
for (const [k, v] of LOOKS) for (const D of [900, 1700]) for (let t = 0; t < D; t += 97) { const b = GM.buf(); GM.pict(k, b, t, D, v); out.push(['pict', kv(k, v), t, D, enc(b)].join('|')); }
// the small decorations above and below a word
for (const [k, v] of LOOKS) for (let t = 0; t < 1500; t += 173) { const b = GM.buf(); GM.deco(k, b, t, v); out.push(['deco', kv(k, v), t, 0, enc(b)].join('|')); }
// the groove, its five ways through a beat
for (let k = 0; k < 5; k++) for (const sm of [false, true]) for (let q = 0; q < 12; q++) { const b = GM.buf(); GM.groove(k, b, (q % 6) / 6, Math.floor(q / 6) * 3 - 1, sm); out.push(['groove', k + (sm ? 's' : ''), q, 0, enc(b)].join('|')); }
for (const k of ['ripple', 'vinyl', 'eq', 'warp', 'comet', 'fireworks', 'spiral', 'ecg', 'rain', 'cube', 'wave',
  'tennis', 'globe', 'radar', 'matrix', 'dna', 'lava', 'snake', 'cradle', 'tunnel', 'kaleido'])
  for (const D of [3000, 4200]) for (let t = 0; t < D; t += 151) { const b = GM.buf(); GM.inter(k, b, t, D); out.push(['inter', k, t, D, enc(b)].join('|')); }
// other alphabets: what the font shows of a text
for (const t of ['Corazón', 'Señorita', 'Çok güzel', 'Straße', 'Æther Øst', 'Beyoncé', 'İstanbul ığdır', 'Đà Nẵng', 'naïve café', 'déjà vu',
  'Він їде в Київ', "Моє м'ясо ґанок", 'Быў там', 'Қазақстан әні', 'Љубав',
  '사랑해', '좋아해요', '없어', '한국어', '빨리', '읽어', '괜찮아',
  'ありがとう', 'カタカナ ラブ', 'きょう しゃしん', 'がっこう ロケット', 'ファイト ティー ウィ', '君の名は', '愛 love 사랑',
  'ἀγάπη моя', 'привет!', 'don’t', 'Ёлка й ёж']) out.push(['fold', t, GM.display(t).s].join('|'));
fs.writeFileSync(process.argv[2] || 'app/src/test/resources/parity.txt', out.join('\n') + '\n');
console.log('lines', out.length);
