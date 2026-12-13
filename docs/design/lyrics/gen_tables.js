// Emits Kotlin tables from the prototype so the app and the mockup share one source of truth.
const fs = require('fs');
const src = fs.readFileSync(process.argv[2], 'utf8');
const kstr = s => '"' + s.replace(/\\/g, '\\\\').replace(/"/g, '\\"').replace(/\$/g, '\\$') + '"';
// font
const fBlock = src.slice(src.indexOf('const F = {'), src.indexOf('};', src.indexOf('const F = {')) + 2);
const F = eval('(' + fBlock.replace('const F = ', '').replace(/;$/, '') + ')');
const sBlock = src.slice(src.indexOf('const SAME = {'), src.indexOf('};', src.indexOf('const SAME = {')) + 2);
const SAME = eval('(' + sBlock.replace('const SAME = ', '').replace(/;$/, '') + ')');
const smBlock = src.slice(src.indexOf('const SF = {'), src.indexOf('};', src.indexOf('const SF = {')) + 2);
const SF = eval('(' + smBlock.replace('const SF = ', '').replace(/;$/, '') + ')');
// accents
const aStart = src.indexOf('const ACC = ['), aEnd = src.indexOf('];', aStart) + 2;
const ACC = eval(src.slice(aStart, aEnd).replace('const ACC = ', '').replace(/;$/, ''));
const tStart = src.indexOf('const TRICKS = ['), tEnd = src.indexOf('];', tStart) + 2;
const TRICKS = eval(src.slice(tStart, tEnd).replace('const TRICKS = ', '').replace(/;$/, ''));
const nStart = src.indexOf('const NUM = {'), nEnd = src.indexOf('};', nStart) + 2;
const NUM = eval('(' + src.slice(nStart, nEnd).replace('const NUM = ', '').replace(/;$/, '') + ')');
const dStart = src.indexOf('const DANCE = '); const DANCE = eval(src.slice(dStart, src.indexOf(';', dStart)).replace('const DANCE = ', ''));
const ws = name => { const i = src.indexOf(`const ${name} = new Set(`); return eval(src.slice(i, src.indexOf(');', i) + 1).replace(`const ${name} = new Set(`, '').replace(/\)$/, '')); };
let out = `package n7.glyphkaraoke.game

// GENERATED from docs/design/lyrics/engine.js by the prototype's gen_tables.js: change the prototype, then regenerate.

/** Glyphs of the 7-row font, rows top to bottom, '#' lit. */
internal val FONT_SRC: Map<Char, String> = mapOf(
${Object.entries(F).map(([k, v]) => `    '${k === "'" ? "\\'" : k}' to ${kstr(v)},`).join('\n')}
)

/** Glyphs of the 5-row font for words the big one cannot fit on one line; the same look-alikes as the big one. */
internal val SMALL_SRC: Map<Char, String> = mapOf(
${Object.entries(SF).map(([k, v]) => `    '${k === "'" ? "\\'" : k}' to ${kstr(v)},`).join('\n')}
)

/** Characters drawn with another glyph (Ё as Е, Latin twins of Cyrillic letters, 0 as О, 3 as З). */
internal val FONT_SAME: Map<Char, Char> = mapOf(
${Object.entries(SAME).map(([k, v]) => `    '${k}' to '${v}',`).join('\n')}
)

/** One rule per picture: [yes] matches a token (lower case, ё as е, letters and '-' only), [no] lists look-alikes. */
internal class AccentRule(val pic: Pic, val yes: Regex, val no: Regex?)

internal val ACCENT_RULES: List<AccentRule> = listOf(
${ACC.map(([k, yes, no]) => `    AccentRule(Pic.${k.toUpperCase()}, Regex(${kstr(yes.source)}), ${no ? `Regex(${kstr(no.source)})` : 'null'}),`).join('\n')}
)

/** Tricks, same format: the meaning of the word changes how its own letters behave. */
internal class TrickRule(val trick: Trick, val yes: Regex, val no: Regex?)

internal val TRICK_RULES: List<TrickRule> = listOf(
${TRICKS.map(([k, yes, no]) => `    TrickRule(Trick.${k.toUpperCase()}, Regex(${kstr(yes.source)}), ${no ? `Regex(${kstr(no.source)})` : 'null'}),`).join('\n')}
)

/** Number words for counting ("раз, два, три"): drawn as a big digit next to a neighbour number. */
internal val NUMBER_WORDS: Map<String, Int> = mapOf(${Object.entries(NUM).map(([k, v]) => `${kstr(k)} to ${v}`).join(', ')})

internal val DANCE_RULE = Regex(${kstr(DANCE.source)})
internal val WAVE_WEAK: Set<String> = setOf(${ws('WAVE_WEAK').map(kstr).join(', ')})
internal val WAVE_STRONG: Set<String> = setOf(${ws('WAVE').map(kstr).join(', ')})
`;
fs.writeFileSync(process.argv[3], out);
// dictionary test table
const t = fs.readFileSync(process.argv[4], 'utf8');
const T = eval('(' + t.slice(t.indexOf('const T={') + 8, t.indexOf('};', t.indexOf('const T={')) + 1) + ')');
const NONE = eval(t.slice(t.indexOf("const NONE=") + 11, t.indexOf(';', t.indexOf("const NONE="))));
const TR = eval('(' + t.slice(t.indexOf('const TR={') + 9, t.indexOf('};', t.indexOf('const TR={')) + 1) + ')');
const TR_NONE = eval(t.slice(t.indexOf("const TR_NONE=") + 14, t.indexOf(';', t.indexOf("const TR_NONE="))));
let test = `package n7.glyphkaraoke.game

// GENERATED from docs/design/lyrics/dict_test.js: the same table the prototype passes.

internal val DICT_FORMS: Map<Pic, List<String>> = mapOf(
${Object.entries(T).map(([k, v]) => `    Pic.${k.toUpperCase()} to ${kstr(v)}.split(' '),`).join('\n')}
)

internal val DICT_NONE: List<String> = ${kstr(NONE)}.split(' ').filter { !it.endsWith("?") }

internal val DICT_TRICKS: Map<Trick, List<String>> = mapOf(
${Object.entries(TR).map(([k, v]) => `    Trick.${k.toUpperCase()} to ${kstr(v)}.split(' '),`).join('\n')}
)

internal val DICT_TRICK_NONE: List<String> = ${kstr(TR_NONE)}.split(' ')
`;
fs.writeFileSync(process.argv[5], test);
console.log('font', Object.keys(F).length, 'rules', ACC.length, 'forms', Object.values(T).join(' ').split(' ').length);
console.log('pics', ACC.map(a => a[0]).join(','));
console.log('tricks', TRICKS.map(a => a[0]).join(','), 'numbers', Object.keys(NUM).length);
