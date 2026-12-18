# Glyph Karaoke: concept spec (draft for the owner's review)

Package `n7.glyphkaraoke` (family style, like `n7.glyphpet`; the Android Studio skeleton has `n7.glyph.musics`, settled when the project is regenerated), project `D:\AndroidProject\GlyphMusics`. One Glyph Toy: the words of the song playing on the phone,
one word at a time, big, on time, on the Glyph Matrix of the Nothing Phone (3). Accent words get their picture, and an animation
fills every pause where nobody sings.

Look and timing are prototyped in `docs/design/lyrics/` (`index.html`, `engine.js`; the Kotlin engine mirrors `engine.js`).
Where this spec and the prototype differ, the spec wins.

Owner's decisions (13.12.2026): v1 is **Toy only** (no drawing from the background). The swear-word censor and the
background mode are parked in `todo.md`. Name: **Glyph Karaoke**. Long words: **two lines when they split well, else a marquee**.
The dictionary must catch derived forms (any prefix and ending) and English songs as well as Russian ones.

**Unlike every other app of the family** this one needs the network and notification access. Both are core to what it does,
both are explained on the screen before the system asks, and the privacy policy and Play Data safety say exactly what leaves the phone
(section 9).

---

## 1. Identity

| | EN | RU |
|---|---|---|
| Play title | `Glyph Karaoke: Song Lyrics` (26) | same |
| App / toy name | `Glyph Karaoke` | `Glyph Karaoke` |
| Tagline (≤40) | `Song lyrics on the Glyph Matrix` | `Текст песни на Glyph Matrix` |
| Toy summary | Words of the playing song, in time, with a picture on the big words. | Слова играющей песни в такт, с картинками на главных словах. |
| Pitch | Play any song and its words light up on the back of your phone, one by one, in time, with hearts, stars and fire on the big words. | Включи песню, и на задней панели загораются её слова: по одному, в такт, с сердцами, звёздами и огнём на главных словах. |

Why a viewer of a 15-second video wants it: the phone lies face down on the table, the song plays, and the back sings along: «ХО-ЧЕШЬ…
ЗВЕЗ-ДЫ» and a star fills the disc. Every one of those beats is a big shape changing in time with a song the viewer knows.


## 2. First ten seconds

| Time | Matrix | Player |
|---|---|---|
| 0 s | Toy selected, nothing plays: a note pictogram breathes (period 2.4 s). | Turns on music in any player. |
| ~0.3 s | Track found, lyrics fetched (or cached): if more than ~7 s to the first words, `ARTIST - TITLE` scrolls at 16 LED/s. | |
| then | Instrumental intro: interludes of 4.2 s each (ripple, eq, comet, spiral, rain, wave); 1.5 s before the words, three dots go out one by one. | |
| words | One word at a time, 7 LEDs high in the middle band (rows 9-15), for exactly its sung time. | Sees «ПОЖАЛУЙСТА» glide by, «НЕ», «УМИ / РАЙ». |
| accent | «ЗВЕЗ / ДЫ», then the line ends and a big star fills the disc in the pause. | "Wow." |

## 3. Controls

| Input | Playing | Paused / nothing plays |
|---|---|---|
| Long press | play/pause the player (`transportControls`) | play |
| Hold then release | nothing extra in v1 | nothing |
| Motion | not used | not used |

The phone usually lies face down while the song plays, so the toy uses no motion and no sensors.

## 4. Data flow and state

**Now playing.** `NotificationListenerService` (only so the system lets us call `MediaSessionManager.getActiveSessions`; it never
reads notification content, same pattern as Glyph Pet's listener). Pick the session in state PLAYING; prefer the last one that changed.
From `MediaMetadata`: title, artist, album, duration. Position:
`pos = state.position + (elapsedRealtime() - state.lastPositionUpdateTime) * speed` while PLAYING; ignore `lastPositionUpdateTime <= 0`;
speed 0 while PLAYING counts as 1; re-read on every `onPlaybackStateChanged` / `onMetadataChanged` (Spotify reports only on start,
pause and seek). Offset = 200 ms when the output is Bluetooth (A2DP/LE), always; nothing to tune (owner, 14.12.2026: the
per-song «раньше / позже» and the Bluetooth switch are not for an ordinary user).

**Words put on the voice** (owner, 14.12.2026; `VoiceBand`, `ShiftFinder`, `VoiceSync`). While «В такт музыке» listens, the words
find their own shift, nothing to set. Each spectrum gives the share of the held sound (harmonic half of a median
harmonic-percussive split: median over 9 spectra in time against over 17 bins in frequency) that lies in 250 Hz-3.5 kHz, of all the
held sound 40 Hz-8 kHz, median of 5 (a share, because the Visualizer scales every capture to its loudest sample and a kick made the
whole spectrum dip). Every 5 s the last 45 s of it, placed in song time by notes of the player's position taken every second (seeks and
pauses left out), are laid against the line starts: each shift from −2.5 s to +2.5 s scores the mean rise of the share across the
starts (300 ms after against 250 ms before, ±12 dB a line, ≥ 6 lines). The best counts when it stands ≥ 2.6 of the scores' spread
over their median and the best ≥ 300 ms away from it is under 0.7 of it; two such estimates in a row within 150 ms move the words by
their mean, a shift under 150 ms is left at 0. On top of the Bluetooth delay; kept per track while the app runs. Made-up songs
(drums, bass, chords, a voice in the lines, the Visualizer's 8-bit 1024-sample spectra; `ShiftFinderTest`): shifts from −2 s to
+1.5 s come back within 100 ms (most within 60); no voice, another song's words, too few lines or a voice buried under the chords give
none, never a wrong one. Unchecked on real songs: debug builds log every estimate (`VoiceSync`).

**Lyrics.** lrclib.net, one request per track, from the listener as soon as the track changes (so the words are ready before the toy
is selected):
1. `GET /api/get?track_name&artist_name&album_name&duration` (±2 s matching on their side).
2. On 404: `GET /api/search?track_name&artist_name`, take the closest duration within ±3 s that has `syncedLyrics`.
3. Word timing from `lyricsfile` (YAML: `lines[].words[].start_ms`) when `hasWordSync`; else from `syncedLyrics` (LRC) with the
   per-word estimate below. Plain lyrics only, or `instrumental`: title + interludes for the whole song.
- Clean the query: drop `(feat. …)`, `- Remastered …`, `(Official Video)`, `[Lyrics]`, ` - Topic` (YouTube Music).
- `User-Agent: GlyphKaraoke/<version> (https://github.com/i30mb1/glyph-karaoke)`; one request at a time; on 429/503 wait
  `Retry-After` + 0-2 s jitter; no retry loop on 404. Register an `Lrclib-App-Id` (free) before release.
- Cache: one file per track (`artist|title|duration` hash), last 200 tracks, plus "not found" entries for 7 days.
- A small hand-written parser for the `lyricsfile` subset (no YAML dependency); a test feeds it the real records from the prototype.

- **Fallback** (owner, 14.12.2026) when LRCLIB has no timed words and the music folder has none either (`MoreLyrics`): NetEase Cloud
  Music (`api/cloudsearch/pc`, then `api/song/lyric/v1`: word times from YRC, else LRC; Chinese credit lines dropped). Unofficial,
  no account, only artist + title are sent. A result counts only with the same artist (either alphabet) and length ±3 s, else the
  same title. Own cache `filesDir/lyrics_more/`, "not found" for 7 days. Also asked when LRCLIB has a song in Japanese, for its romaji. Probe 14.12.2026 on 12 popular songs: it adds little over
  LRCLIB. Not used: YouTube Music (worked, but YouTube's terms forbid automated access and Play may pull the app — a strike risks
  every n7 app), Musixmatch (without an account answers a decoy), Yandex (not reachable to test, lyrics need a user token).
**Text cleanup.** Upper case; Ё → Е; inside a Cyrillic word Latin look-alikes become Cyrillic (LRCLIB has «умиpай», «пeсни»);
keep letters, digits, `-`, the apostrophe inside a word (I'VE); `?` and `!` become flags of the word. Words inside parentheses
(backing vocals: «(oh)», «(Hey, hey, hey)») are drawn at 45 % brightness.

**Other alphabets** (owner, 13.12.2026; `fold` in `engine.js`, `Fold.kt`). Before anything else a text becomes letters the font
has: Latin letters lose their marks (corazón → CORAZON, Straße → STRASSE, Đà Nẵng → DA NANG); Ukrainian and Belarusian І Ї Є Ґ Ў
have their own glyphs in both fonts (І is the Latin I); Kazakh, Serbian, Macedonian and Tajik Cyrillic letters are drawn with the
nearest ones (Қ → К, Љ → ЛЬ); Korean is spelled in Latin letters (Revised Romanization, the last consonant moves over to a
following vowel: 사랑해 → SARANGHAE, 좋아해요 → JOAHAEYO); Japanese kana in Hepburn (ありがとう → ARIGATOU). A word with Chinese
characters (kanji too) cannot be read without a dictionary and is left out whole. Other scripts (Greek, Arabic, Thai) are dropped
as before. The widget shows the line as the lyrics layer gives it (after the step below). The accent dictionary is still Russian and
English only. `fixtures.js` writes `fold|text|shown` rows; `FoldTest` checks them.

**Chinese and Japanese in Latin letters** (owner, 14.12.2026; `lyrics/Cjk.kt`, before the engine, so `fold` and the prototype are
untouched; `CjkTest`). A song is Japanese when two lines or more have kana, Chinese when it has Chinese characters and no kana.
- **Chinese**: every character becomes its pinyin without tones, a syllable a word (我爱你 → WO AI NI); Chinese punctuation goes,
  ？ and ！ stay on the word before. Word times stay: a timed word of several characters shares its time out evenly; NetEase YRC of a
  Chinese song keeps a time for every character (before, a whole line was one word). Table `PinyinTable.kt`, 8836 characters (GB2312
  and Big5 level 1), from Unicode Unihan kMandarin, first reading; songs' readings for 长 cháng, 得 de, 地 dì. Generator:
  `python -I docs/design/lyrics/gen_pinyin.py <Unihan_Readings.txt>`. LRCLIB and NetEase alike (`Cjk.latin` in `Karaoke`).
- **Japanese** takes NetEase's romaji: `api/song/lyric/v1` already asked with `rv=-1` returns `romalrc` (the LRC lines) and, with
  YRC, `yromalrc` (the YRC lines, timed ~0.1 s apart), both a mora at a time: `shi zu mu yo u ni`. Morae become words: «n», a long
  vowel and a repeated vowel join the mora before; a word ends after a particle or an ending (wa ga no ni wo de to mo he ne yo te ba
  ya ru ta da tta tte) once it has two pieces, at most 6 letters (8 with its particle), a particle alone at the end of a line joins
  the word before; a non-mora (an English word) is a word of its own. With YRC the morae are shared out to the timed tokens
  (`Cjk.align`: kana are read and found, the morae between belong to the kanji between, one piece at the first kanji's time; っ goes
  with the next kana, small kana and ー with the one before; は may be wa, を wo, へ e), so the words keep their times; when they do
  not add up, the romaji line with the line's time. On a real song (14.12.2026) 35 of 44 lines kept word times. A line without romaji
  stays as it was (kanji left out). When LRCLIB has the song in Japanese, its words show at once and NetEase is asked for the same
  song (same artist and length rules); its version takes their place when fewer of its lines are left in Japanese letters. Artist
  names in kanji against romaji (米津玄師 / Kenshi Yonezu) do not match, so such songs keep LRCLIB's words. NetEase cache version 2:
  older entries are asked again.

**Timing rules** (prototype numbers, tune on the phone):
- A word lasts until the next word of its line; the last word of a line lasts `max(lineEnd, start+700)`, at most 2.5 s, never past
  next line − 80 ms.
- No word sync: a line gets `max(1.2 s, 230 ms × syllables + 300)`, capped by the next line; words share it by syllables + 0.6.
  When a beat is heard (`SongOptions.grid`, the app only; the engine rebuilds the song once a beat is heard, again when the tempo moves
  more than 4 % or the beat more than an eighth, at most every 4 s): a syllable a step, the step being the subdivision of the beat
  (¼, ½, 1 or 2 beats) nearest the song's own pace (ms a syllable on its tighter lines: the fifth fastest, 140..420), halved while the
  line does not fit; every word after the first on the beat's grid. Measured on the three prototype songs with real word times, any
  guess from line starts is off by about 0.4 s (median); on the beat it is a little closer (24-26 % of words within 0.15 s against
  21 %) and, what the owner noticed, the words change in time with the music. 13.12.2026: none of the 21 songs with words in the
  owner's playlist had word times, only line times ("ритм привирает").
- Shorter than 240 ms: glue to the next word if both fit one line («А Я НЕ»), else take the missing time from the next word.
- Reading time: two lines need 420 ms, the small font 250 ms (two small lines 520 ms), a marquee 450 ms + 22 ms per LED that
  scrolls past (≤ ~45 LED/s). A word short of it takes the time from a long-held neighbour (the word after, else the word before).

**Long words** (owner's choice). 25 LEDs across the middle band = 4-5 letters. A longer word first tries the **small font** (5 rows,
most letters 3 LEDs, rows 10-14) on one line: ХОЧЕШЬ, ДУМАЮ, ТОЛЬКО (owner, 13.12.2026: «шрифт уменьшать когда нужно»). Then
it goes on **two lines** (rows 5-11 and
13-19, each ≤ 21 LEDs) when it splits at a good hyphenation point with ≥ 2 letters on each line: ХО / ЧЕШЬ, ЗВЕЗ / ДЫ, ПАРУ / САМИ,
MAY / BE, BLIN / DED; then two lines of the small font (rows 7-11 and 13-17, each ≤ 23 LEDs): АПЕЛЬ / СИНОВ, ОТПЕ / ЧАТКОВ.
Otherwise a **marquee** in the middle band: the start of the word is on at once, it holds 15 % of the word's time,
scrolls one LED at a time and shows the end from 85 %: ПОЖАЛУЙСТА, ОСЛЕПИТЕЛЬНЫХ, WITHDRAWALS, THROUGH (5 words of 226 in three
test songs, 24 before the small font).
Hyphenation points (both alphabets): V|CV 0, after Ь/Й or between double letters 0, C|C 1; worse ones (V|CC 2.5, V|V 3) are not used
for two lines; C|V never. Syllable pieces with hyphens (ХО- → ЧЕШЬ) stay in the code only as a fallback setting.

**Toy states:** `NO_ACCESS` (notification access off: lock pictogram + `OPEN APP` scrolling), `IDLE` (nothing plays: breathing note),
`LOADING` (track known, fetching: comet), `LYRICS` (words + fx), `NO_LYRICS` (title once, then interludes back to back), `PAUSED`
(the current word dims to 30 %, a pause sign blinks in the bottom cap every 1 s).

## 5. Pictures

All from the prototype; the gallery in `docs/design/lyrics/index.html` shows each one live.

- **Font**: 7 rows, widths 3-5 (Ш Щ Ж Ы Ю М Д Ф Ц Ъ are 5-6), 1 LED between letters, 3 between words. Cyrillic + Latin + digits + `- ? ! $`.
- **Halo**: decorations never light a cell next to a lit letter cell (8-neighbourhood), so effects cannot eat the word.
- **Accent words**: one rule per picture. Russian: a root with any prefix and ending (люб → любовь, влюбилась, полюбил,
  нелюбовь; звезд → созвездие; ноч → полночь), short words as exact forms (сон, сны, спи), plus a "not" list for look-alikes
  (любой, любопытство, кровать, искренне, погнали, волнуюсь, лунка). English: each word with its forms (love, loves, loved, lover,
  loving, lovin', lovely; dream, dreamin', dreamt). The prototype rules (`engine.js`, `ACC`) pass 820 forms and 67 look-alikes;
  the Kotlin port keeps the same table as a unit test and grows it with every miss found on real songs.
  Pictures: heart (love, kiss, hug), star, sun (also sunset, summer), moon (night, sleep, dream), fire (burn, flames, sparks), rain (tears,
  cry, storm), sea (waves, sail, ocean), boom (the word shakes, then flies apart in its last 450 ms), money (cash, gold, rich), blood (two
  drips run from the letters), snow (winter, ice, cold), note (music, song, sing), light (свет, ослепительный, blinded, shine: two
  full flashes at most, never more than 3 flashes a second, then turning rays), eyes (blink and look aside), phone (vibrates; call,
  звони), clock (hands race; time, время), car (road rushing at you; едем, drive), sky (a bird flaps across; небо, лечу, fly),
  skull (jaw chatters; смерть, умру, dead), crown (sits on top of the word; король, queen), bolt (молния, гром, thunder; not «громко»),
  smile (letters laugh, the face winks; смех, ха-ха, laugh), flower (opens; розы, цветы, bloom), home (windows light up; домой, home).
  Added 13.12.2026 (owner: «больше приколов на слова», after Glyph Museum 2.x and 404+): angel (halo over the word; рай, бог, holy,
  pray), devil (horns and a tail; ад, грех, hell, sin), cat (ears, a wagging tail; the face blinks), ghost, rocket (космос, space:
  shakes on the pad, lifts off), globe (мир, земля, world: a wire globe turns), game (an invader marches over the word; pong in the
  pause), code (digital rain; хакер, матрица, online), tree (ёлка, новогодний, christmas: garlands blink in turn), gift (confetti; the
  lid jumps; праздник, торт, birthday), radar (ищу, найду, search, find: a beam sweeps, blips answer), smoke (дым, туман, cigarette),
  glass (two glasses clink; вино, пью, drink, cheers), broken heart (heartbreak, heartbroken, or a heart word ending a line that has a
  breaking word in it: «он разбил мне сердце»).
  Our own second batch, 13.12.2026 (owner: «давай ещё сами сделаем новых»): dog (собака, пёс, щенок, woof: a bone over the word, paw prints
  under it; a face that pants), butterfly (бабочка, мотылёк: the wings beat), gem (бриллиант, алмаз, кристалл, diamond: a shine slides
  over the facets; «diamond» left the money rule), lips (губы, помада: they pucker for a kiss), plane (самолёт, аэропорт, рейс, flight:
  seen from above, clouds slide past), coffee (кофе, чай, чашка, tea: steam curls), camera (фото, кадр, селфи, photo: the shutter
  clicks, the flash pops once a second), dice (удача, повезёт, шанс, казино, luck, bet: rolls, lands on six; not «шансон»), infinity
  (навсегда, вечно, forever, always: a light runs round the sign), mail (письмо, пишу, напиши, сообщение, letter, message, write: an
  envelope with a new-message light). 14.12.2026, from the owner's playlist (words sung in many songs that brought nothing): wish
  (хочу, хотел, желание, мечта, want, wanna, wish: a star falls), sad (грусть, тоска, скучаю, sad, blue: a sad face, a tear), alone
  (один, одна, одинокий, alone, lonely: a figure under a street lamp), ear (слушай, слышу, звук, listen, hear, sound: headphones),
  disco (танцуй, танец, клуб, dance, club: a mirror ball); and more forms for the old ones (видеть, лицо, see, face → eyes; детка,
  малыш, baby → heart; дверь, door → home; тепло, warm → sun; момент → clock; лимузин, такси → car; кольцо, ring → gem; рад,
  радость, весело → smile; бит, басы, dj → note; жить → pulse; держи, hold → join; тону, drown → fall; уходи, ушла, leave → wind).
  53 pictures in the prototype. The app has more of its own (`OwnWords.kt`: their words are tried after the prototype's table,
  which `gen_tables.js` generates; the parity tests turn them off with `SongOptions.ownWords`): think, hands, city, friend
  (14.12.2026, NewPics.kt) and, 15.12.2026 (NewPics2.kt), girl (девочка, девушка, girl: long hair, a bow, a blink), boy (парень,
  пацан, boy, guy: a cap tipped with a wink), people (люди, толпа, народ, crowd: hands up in a wave at a concert), sorry (прости,
  извини, sorry, forgive: pleading eyes, a tear), believe (верю, поверь, вера, believe, faith, trust: a candle lights), name (имя,
  зовут, name: a name tag signed), voice (голос, микрофон, voice, mic: a microphone sending out rings), window (окно, window:
  curtains part on a night sky), room (комната, стены, room, wall: a lamp swings and lights the floor), wound (рана, шрам, wound,
  scar: a plaster over a scratch), steps (следы, шаги, footsteps: footprints walk up), movie (кино, фильм, movie, film: a
  clapperboard claps), past (прошлое, память, вчера, memories, yesterday: a polaroid develops), colours (радуга, краски, цвета,
  rainbow, colors: a rainbow from cloud to cloud), autumn (осень, листопад, листья, autumn: leaves fall into a heap). Love
  (15.12.2026, NewPics3.kt; the owner: the heart took too many words): kiss (поцелуй, целую, kiss: lips come close and leave a
  heart-shaped print), hug (обними, объятия, hug: two lean in cheek to cheek, a heart lights between them), ring (кольцо,
  свадьба, невеста, жених, замуж, ring, wedding, marry: a ring with a stone turns and flashes), miss (скучаю, тоскую, соскучилась,
  miss: a sad heart looks up at a thought with a heart in it), baby (детка, малыш, малышка, baby, babe: a face whose eyes turn to
  hearts), mom (мама, мамочка, mom, mother: a mother and child hand in hand, a heart over them), feel (чувства, чувствую, feel,
  felt: a heart lights up in a chest). Their words come *before* the prototype's table (`OWN_FIRST_RULES`, also off with
  `ownWords`): the prototype gives them to heart, gem (кольцо, ring) and sadness (скучаю, тоскую). The heart keeps любовь, сердце,
  нежность, милая, love, heart, darling. Talk (15.12.2026, `TalkLooks.kt`; the owner: «часто эти губы попадаются»): say (скажи, говорю,
  слова, say, tell, talk, words: a speech bubble being typed) left the lips, which came up in 151 of the owner's 291 songs while only 18
  sing «губы»; the lips keep губы, помада, lips. 80 pictures in all. Dance words (танцуй, dance, party) make the wave.
  **Looks** (`VARS` in `engine.js`, `PIC_LOOKS` in Kotlin): heart, note, moon, eyes and smile were half of all the pictures on the
  owner's playlist, each the same every time; they have three looks each, and a song shows them in turn (the first «люблю» the
  beating heart, the second hearts lighting up in the corners and a heart filling up from the bottom, the third Cupid's arrow and
  hearts floating up; note: equaliser / speaker, stave / three hopping notes; moon: falling star / full moon with a cloud, z's /
  sleeping crescent; eyes: one big eye / eyes all round, rolling eyes and a wink; smile: bobbing smileys / laughing face, «ХА» /
  wink and a kiss). The big picture in the pause takes the look of the word that brought it. The app adds more looks the more
  often a picture comes up (`MoreLooks*.kt`); the heart, in 186 of the owner's 216 songs, has sixteen (`HeartLooks.kt`, 15.12.2026:
  Cupid's arrow, a padlock and key, a heart on fogged glass, puzzle halves, loading to 100 %, a sprout, cupped hands, fireworks,
  bubbles, a love letter, each small round the word and big in the pause). 15.12.2026, `TalkLooks.kt`: talk five (typing, two bubbles,
  a megaphone, tins on a string, a parrot), lips three (a kiss, a lipstick, a smile), the sun, in 137 songs, four (rays, rising from the
  sea, in sunglasses, from behind a cloud).
  **The revision** (15.12.2026, the owner: «очень много вариантов, и разные»): counted on the owner's 291 songs, the more songs a picture
  is in, the more looks: 116 new ones, every picture but the explosion (the word itself blows up) has at least two. They live in packs by theme
  (`LoveLooks`, `PeopleLooks`, `NatureLooks`, `ThingLooks`, `PlayLooks`; `LookPacks.kt`: one `Look` entry = small, big and the hint words),
  the atlas texts in `tools/*LooksRu.kt`. Each look is another thing with its own plot (feel: a thermometer, a spark between fingers, a
  volcano). `LookPacksTest`: every look is lit and unlike the others of its picture. The same day, second round («по видов 10 минимум»): every
  picture in 60 or more of the owner's 291 songs has at least ten looks (but the fire, which the owner likes as it is); the looks of one
  picture also differ in approach: a close-up, a scene, a flat icon, line-art, a dark silhouette on a lit disc, big digits or letters.
  **Manners** (`Manners.kt`): the same big picture is also shown differently: a neon outline, dark on a lit disc, a soft light behind it, or
  coming in by an iris, from below, out of dots, in two halves, in stripes. Every other big picture of a song is plain, those between take
  the manners in turn, each song from its own place (`MannerDeal`). A manner a picture would not read in is passed over (`Manner.fits`:
  measured on the picture's own frames). The prototype and the atlas's picture clips are plain.
  **The guard** (`tools/Variety.kt`, in every test run): enough looks for how often a picture is sung; every big picture big, bright and up
  by 400 ms; no two looks of a picture nearly the same drawing (correlation of five moments under 0.88); in a made-up playlist of 60 songs
  the same look comes back within 40 pictures in under 6 % of cases. With `VARIETY=<folder>` it reports on real lyrics what to draw next.
  The star (the owner: «часто звезда попадается») has ten looks too (`StarLooks.kt`). It came up so often because the first look of
  "want", sung eight times as often, ended as the same big star: now a comet; the kiss ended as the big heart: now prints on a face. So the
  guard also compares different pictures with each other, cell for cell at their fullest (under 0.845; smile/sad and heart/broken are meant).
  Counted by showings (a chorus sings a word many times) nine more had too few: fire, Christmas tree, friend, car, money, forever, pain,
  dance, world: ten each (`FireTreeLooks`, `FriendPainLooks`, `RoadMoneyLooks`, `WorldDanceLooks`). The fire's old looks are untouched.
  Dealing, measured on the owner's 261 songs (15.12.2026): a big picture came back with the same look within 40 in 16.2 % of cases, though
  the made-up playlist said 3 %: choruses moved the turn on, and a hint in a chorus brought its look every time. Now the big pictures have
  their own turn (the look longest not seen big, kept across songs) and a hint works once a song: 7.3 %, with 5.1 % the least possible with
  so many looks. The guard also plays made-up songs with a chorus sung three times.
  What still came back on those songs had two or three looks: name, room, flower, lips and kiss now have ten, hug, ghost, believe, wine,
  ring, phone, sorry, sea, rainbow, death, city and mum six (`NameRoomLooks`, `FlowerSeaLooks`, `LipsKissLooks`, `GhostMomLooks`, `CityRingLooks`).
  **Which look** (`LookDeal.kt`, owner 15.12.2026: «ратировать правильно а не рандомно»; before, every song started on the first
  look, so the first heart of every song was the same): a hint in the line first (`HINTS`: «половинка» the puzzle heart, «ключ»
  the padlock, «стрела» the arrow, «держу» the hands, «овцы» the sheep on the moon, «зонт» the umbrella...), then the chorus gets
  the heart's loud looks (beating, two meeting, arrow, puzzle, loading, fireworks) and a verse the quiet ones, else a look not shown
  yet: what the last songs showed is kept (`LookShelf`, the `looks` key of the `pictures` file), so a song goes on where the last
  stopped and every look comes round before any comes again. Never the same look twice in a row; the same track gets the same
  looks on every surface. The prototype deals in turn (`ownWords` off), and so does the atlas (`dealLooks` off) to show each look.
  During the word the decoration runs in the empty caps above and below; on a two-line word there is no room, so none. A line with an
  accent word anywhere in it (the last such word counts) and ≥ 600 ms of pause after it: a full-disc picture for up to 1.7 s; the same
  picture twice running only 10 s apart (13.12.2026: before, only a line's last word could bring it, 3 pictures a song on the owner's
  playlist; now about twice as many).
- **Line entrances**: every line has its own entrance for its words, in turn: cut, slide up 5 LEDs, drop from above, dissolve
  (cells appear in a fixed random order), typewriter (letter by letter), wipe (uncovered from left to right), cascade (letters drop
  in one after another), curtain (the halves slide in from the sides); 150 ms; words shorter than 350 ms just cut in. Dissolve starts
  with a third of the cells lit and wipe at the word's own left edge (14.12.2026: on a quick line every word began with a dark frame).
- **The groove** (14.12.2026; owner: «бедные на анимации»): on the owner's playlist a quarter of the song was a bare word on black.
  A word with no picture, trick, held bar, patter dots, «...», «?», wave or stutter now moves with the beat, one way a line in turn
  (the line's number): an equaliser jumps under it (its echo over it), the rim flashes (brighter on the first of four), sparks fly
  off it, two lights run round the rim (a lap in four beats), it hops one LED with a line shrinking under it. Two-line words have no
  room above and below: the rim instead of the equaliser and the sparks. The beat is the one heard (`SongOptions.grid`, at least
  340 ms: a quicker one is doubled, so the rim never flashes more than 3 times a second), else twice the song's pace from its first
  line (`Song.pulse`). Decorations 30-80 %, so the word still leads.
- **What the spelling says** (13.12.2026): «...» after a word — it fades to 40 % over its last 40 % while three dots come up under
  it one by one; a word in CAPITALS inside an ordinary line (≥ 2 letters; not in a line that is all capitals) lands double-struck for
  300 ms and is underlined; a stutter («п-п-прощай», «b-b-baby») is taken off the word, and its first letter alone blinks once per
  stutter (200 ms each, at most 45 % of the word's time) before the word comes; a letter held in the text (three or more the same,
  «дааа», «nooo») rides a wave.
- **Patter**: a line of five to nine words that come every 330 ms or faster gets a row of dots on row 21, one per word: sung ones
  dim, the current one bright.
- **The end of the song**: in its last 1.2 s the picture closes like an iris, a bright ring shrinking to the centre (with fx only).
- **Chorus inverted, once**: a line that occurs more than once is the chorus. Only the first line of a chorus (a run of such lines)
  is drawn as dark letters on a lit disc (field 32 %, the first word lands with a 60 % flash for 120 ms; no decorations, no tricks).
  The lines after it are drawn as usual, with their pictures and tricks (owner, 13.12.2026, on his playlist: 60 % of the words were
  chorus lines, so the disc was lit nearly all the time and the accents never showed).
- **Rhyme**: the last word of a line whose ending (from the last vowel, or the letter before a final vowel) matches the last word of one
  of the three lines before (AA, ABAB, ABCABC; the same word does not count) gets a line sweeping left to right over it (row 7) once it
  has landed: «умирай / рай», «живи / любви», «тобою / головою».
- **Rhythm**: `!` shakes the word 350 ms; `?` slides a question mark up under the word; a word held ≥ 1 s grows a bar under itself and a wave runs
  through its letters (`HeldWave`, owner, 18.12.2026: each in turn lights up and, in a one-line word, rises by a row; the rest wait at 58 %;
  the prototype's trembling last letter stays only in the parity tests);
  ла-ла / на-на / оу / yeah make the letters bounce (weak syllables like «на» only when repeated, it is also a preposition);
  a repeated line (chorus) flashes the rim on its first word and sends a flash into the pause after it, a different one each time
  (`BURSTS`: ripple, fireworks, warp, kaleidoscope, spiral, tunnel, sped up 1.6×).
- **The drop** (owner, 18.12.2026; the idea is Toaster's, MIT; only with «В такт музыке»): `DrumEar` follows the share of the lowest two
  bins (35-110 Hz) in the sound: the bass away for 3 s or more and back (or coming in for the first time after 8 s of music) is a drop,
  told in ~0.1 s; 0.8 s later it is taken back if the bass has not stayed, and no more drops are told until it plays on. Tuned on eight
  real tracks (`DROPS=<folder> … tools.Drops` → `build/drops.txt`); it misses soft drops rather than invents them. `DropShow`: from 3 s of a
  break the pause animation draws itself together (`hush`); the drop bursts over the pause with one flash of 170 ms and a scene (`Drop`:
  loudspeaker, rock sign, volcano, supernova, in turn) for 8 beats, 4.8 s at most, or up to the next words or their countdown. The beat and
  the claps move different parts of it. With a word on the matrix, or under 1.3 s to the next: only a shock round the rim, the letters
  untouched. None in the first 6 s of a song.
- **Tricks** (`TRICKS` in `engine.js`, `Trick` in Kotlin; 24 of them, 315 forms in the test): the meaning of a word moves its own letters. A word
  can have a picture and a trick at once. Never in the inverted chorus, never on the exploding word. Glitch (глюк, сбой, безумие,
  crazy: rows jump aside in bursts), crack (разбил, сломан, broken, break: the halves slip along a zigzag, shards fall), fall (падаю,
  вниз, down) and rise (вверх, выше, high): letters go one by one, wind (ветер, исчез, gone, fade: blown off to the right) — these three
  only in the last 45 % of the word (0.6 s at most), so it is read first; echo (снова, опять, again: fainter copies under and over),
  mirror (зеркало, mirror: a rippling reflection under the word; such a word is never split in two lines, it scrolls), flip (кружит,
  вокруг, spin, round: a turn about the middle row every 1.4 s), drunk (пьяный, dizzy: letters sway, stars circle), whisper (тихо,
  шёпот, quiet: 40 % brightness), loud (кричу, громко, scream: shake, rim flash, sound rings), fast (беги, быстро, run: flies in
  from the right leaning forward, speed lines), wait (жду, подожди, wait: three chat dots hop), jump (прыгай, jump: hops over its shadow).
  Second batch, 13.12.2026: grow (большой, огромный, расту, big, huge; not «больше»: starts in the small font, grows to the big one,
  double-struck for its last 40 %), shrink (маленький, мало, little, tiny: shrinks into the small font), shiver (дрожу, мурашки,
  shiver, shake: every letter jitters on its own), melt (таю, тает, melt: drops run down from the letters in the last 45 %), slice
  (нож, режу, острый, cut, knife: a blade crosses row 12, the top slides off the bottom), join (вместе, рядом, together: the halves
  come in from the sides, a spark where they meet), part (прощай, расстались, goodbye, bye; not «прощаю»: the halves drift apart in
  the last 45 %), pulse (живу, жизнь, дышу, alive, life: lub-dub brightness every 0.8 s, a heartbeat trace under the word), flicker
  (темно, тьма, тень, неон, dark, shadow: dips to 25 % like a bad neon tube, 2 dips a second on average), back (назад, обратно,
  вернись, back, return: mirrored for 280 ms under a rewind sign, then it snaps round). Grow and shrink only on a one-line word.
- **Counting**: a number word («раз, два, три», «three, two, one», digits) next to another number that differs by one (same line or
  the neighbour line) is drawn as a digit the size of the disc (the 7-row font ×3, ×2 for 10) with a rim flash; a lone «раз» or «one»
  stays a word.
- **Repeats**: the same word several times in a row within a line («hey, hey, hey») goes from half brightness up to full; the last
  one flashes the rim.
- **Pauses without words** (28 animations in turn: ripple, vinyl record, equaliser, warp through stars, comet round a sun, fireworks,
  galaxy, heart monitor, storm, wireframe cube, wave — since 14.12.2026 each of these eleven hits on the beat in its own way, the beats
  heard or 120 BPM, so they no longer match the prototype frame for frame; the atlas shows them — then tennis (a ball between two
  rackets), wire globe, radar, digital rain — the pause pictures of game, world, search and code for a whole pause — DNA helix, lava
  lamp (three blobs merge and part), snake (crawls to an apple, eats it, the next one appears), Newton's cradle, tunnel of turning
  square frames, kaleidoscope, still as the prototype draws them; plus the app's own scenes between them — flying saucer, flame
  (Scenes.kt) and, since 15.12.2026 (Scenes2.kt), birds on four wires like notes on a staff (one hops to the next wire on each
  beat, the wire it left bounces; all fly to a new tune every eighth beat), a whale (comes up, blows a spout that opens into
  glittering spray on every beat, dives with its tail flukes last), a cat on the windowsill (tail swings in time, a star falls
  every third beat and its head follows), a rocket (3-2-1 with steam on the beat, lift-off, the flame pulses, stars stream past,
  the Earth shrinks to a ball) and a lighthouse (the lamp turns every four beats and pulses on each, a boat lit as the beam
  passes) and (`Scenes3.kt`) a jellyfish that squeezes and pushes up on the beat, a night train puffing smoke on the beat, a
  Ferris wheel whose lit spokes chase round, a swinging microphone throwing out notes, fireflies flashing in turn in a jar whose lid hops): a pause
  ≥ 3 s (intro, solo, outro) gets one interlude for all of it (a new one every 8 s at most), then the 1.5 s countdown before the
  words. The countdowns take turns (`COUNTS`): three squares go out, the digits 3-2-1, the rim runs out round the clock with a
  blinking centre. Every interlude leaves its own way in its last 0.5 s (`EXIT`: shrinks to a point, flies apart, sinks, floats up,
  slides off to the right, squashes into a line, splits in two, an iris closes, a sweep wipes it, it crumbles), moving off slowly and
  then faster; the next interlude or the countdown comes in over it (`LEAVE` 500 ms). Owner, 13.12.2026: «даже анимации
  заканчиваются однотипно, так нельзя». Nothing runs over the words (owner, 13.12.2026: the 20 s inserts and the rim comet interrupted the song). Never over an
  accent picture.
- **Never dark while a song plays** (owner, 13.12.2026). A pause between lines under 3 s holds the last word: it dims to half over
  1.5 s (never under 20 %: a whispered word would vanish) and crumbles away dot by dot in the last 450 ms before the next words, also with effects off (the breathing "..." dots tried
  first looked like a needless extra, owner). A picture or flash runs on to the next words unless an interlude follows; before an
  interlude the word crumbles away under it (450 ms). Before the first line, when no title fits, a music note; before the song and past
  its end the breathing note of the idle toy. Hand-overs overlap: an interlude fades into the next one, into the countdown and into the
  words (200 ms); the title scrolls off while the interlude fades in. Mode changes (loading → words, pause, next track, a seek)
  cross-fade over 350 ms.
- Brightness: words 100 %; decorations 40-80 %, so the word always leads.

## 4a. Album cover at the start

Owner, 14.12.2026. When the player gives an album cover (`MediaMetadata` picture: album art, art or display icon; else a
`content:` address of one; a web address is never fetched) and the first words are at least 2.5 s away, the song opens with it
(`Cover.kt`, `FxType.COVER`): an iris opens it from the middle (the song ends with one closing), it glides back from 118 % to 100 %
and breathes a little on the beat, then crumbles away cell by cell under the title or the first animation (3.2 s; the title starts
0.6 s before its end). With less than 3 s left after it for anything else, it stays up to the words and the first word cuts in over
it whole (crumbled, it left dark frames). The picture: the middle square, light averaged to 75×75 (three samples a cell, so it glides
between cells), levels stretched over the disc (2-98 %), then to the LED's light (^1.8); every cell the mean of 3×3 points, sharpened a
little against its neighbours, below 0.05 off. A cover of about one colour (spread under 0.12) is not shown. Built off the main thread
(`CoverReader`), once a track (again only while the player had none yet); a cover that comes after the words rebuilds the song only
while its start is still ahead. Not stored, not sent; the policy says so. Atlas: «Обложка альбома», «Обложка до первых слов»
(a made-up sunset); `CoverTest`.

## 5a. Supporter

**Since 15.12.2026 (owner) the coffee gives two things: pictures in colour (`Inks.kt`; widgets and the screen, a switch in the settings)
and a finale of its own for every song (`Finales.kt`).** The cup and the sparkles on the matrix are gone, the six stage scenes (band,
DJ, crowd, pet, cat choir, karaoke bar) are everybody's, the kit's dialog is short (n7-glyph-ui 0.6.0). Before that:

Owner-approved (13.12.2026): the family coffee and sparkles (from the kit), plus a big heart after the last word of every song (it
takes the whole matrix, cross-fading in and out, and covers the song's own picture after that word to its end: laid over it, it made
a blob of both, owner 14.12.2026), plus every pause animation open at once (5b). The three supporter interludes (flame, hourglass,
fish) went on 14.12.2026: the flame joined everybody's rotation, the other two were too plain.

## 5b. Pause animations open by days, and their board

Owner, 13.12.2026: «каждый день открывалась новая, если пользовался, и табло прям как в Glyph Pet»; «за донат бы сразу открылись все».

- **Rule** (`game/Unlocks.kt`, pure; `UnlocksTest`): 23 pause animations. Five are open from the first start: ripple, equaliser, comet,
  rain, wave. Every day on which a song plays while the app shows it (the toy on the matrix, the widget or the app screen: wherever
  an `EngineFeeder` runs) opens one more, in a fixed order that spreads the big pictures between the calm ones: UFO, vinyl, tennis, flame,
  fireworks, globe, snake, galaxy, DNA, cube, lava, warp, radar, heart monitor, cradle, digital rain, tunnel, kaleidoscope. The
  first day of music counts too, so the first song already opens the UFO; 18 days of music open all 23. A day counts
  once; days without music open nothing and take nothing away; a clock set back does not count.
- **Supporter** opens all 23 at once, the moment the purchase is known (the song on the matrix is rebuilt).
- **Where it lives**: `UnlockStore` (preferences file `unlocks`: days, the last day counted, the day the last one opened), read by
  `Settings.options()` into `SongOptions.open`; `Inter.pool(own, open)` keeps only the open ones and never returns an
  empty rotation. `open = null` is everything: the prototype, the parity tests, a supporter. A day counted in the middle of a song
  changes the songs after it, not the one playing.
- **Board** (`AnimationsBoard.kt`, on the app screen under «Now playing»; on a wide window across both columns): after the Nursery of
  Glyph Pet. A header with «open / 23», one line of status (play a song and a new one opens / opened today: its name / all open), then
  a tile per animation in the order they open, four to a row on a phone and up to eight on a wide window. An open tile shows a still
  of the animation and its name; a tap plays it on the tile for 6 s. A tile not opened yet is a dim question mark with no name (the
  next one says «next»); a tap frames it and the status line tells how many more days of music it needs, or all at once for a coffee.
  The one opened today is framed. A button «Open them all at once» opens the Supporter
  dialog; it is gone once bought. Debug builds have «+1 day» and «day 0» buttons.

## 6. Always-on

No. Lyrics need a live frame rate; one frame a minute shows nothing useful. `aod_support` is not declared.

## 7. Saved data

`fx_on` (Bool, true), `beat_sync` (Bool, false), the music folder, the days of the pause animations. Lyrics cache in
`filesDir/lyrics/` (≤ 200 files). Older keys (`offset_<trackKey>`, `bt_delay`, `long_mode`) are no longer read.

## 8. App screen

House order: headline, tagline; **setup card** (1. «Дай доступ к уведомлениям — так приложение видит, что играет. Текст уведомлений
не читается.» button → `ACTION_NOTIFICATION_LISTENER_SETTINGS`; 2. add the toy → Toys manager); **live stage** (`ToyStage` with the same
engine on the current song, no hold button: the player buttons do that); **Now playing** card: title and artist (one line each),
the state of the words in one line (and «Выбрать папку с MP3» beside «Слов не нашлось» only), then back / play-pause / next for the
player playing (`NowPlaying.previous/next`). The card keeps its height from song to song, and keeps the last song for 1.5 s when the
player drops its session while switching; buffering or skipping counts as playing, so the button does not blink. **Collection**
card under it (8a). **Clip** (`ClipActivity`, owner, 18.12.2026): a button under the
playing song makes 15 s of it into a silent MP4 (1080×1920, 30 fps, H.264 from the same engine; `ClipRaster` draws only the dots that
changed) and hands it to the share sheet. It opens on the best place (`ClipPick`: chorus, pictures, held words; without words before the
first drop heard), the slider goes from line to line, the screen says from which second to add the song in TikTok or Reels. Colours as on
the screen: supporters' only. **Settings**: moving to the beat. No «Как это работает», no lrclib line (owner, 14.12.2026). MoreFromN7; signature.
**Widget**: the matrix; the artist — title, the line in two lines always (top-aligned), the next line; back / play-pause / next
under them. Nothing in it changes size or hides, so the words never jump; the buttons go invisible (not gone) with no player.
**Smoothness** (14.12.2026: the screen stuttered): songs are built off the main thread (`KaraokeEngine(build = …)`, the old song
stays until the new one is ready); the beat Visualizer and its fit run on their own thread (they took a quarter of the main thread);
the widget does not draw while the app covers the home screen; the kit 0.5.2 draws the glass and the unlit LEDs once, the lit ones
from a colour ramp, in a layer of its own (before, every matrix frame re-recorded every text on the screen). A build without
debugging on the Phone (3): frames over the 120 Hz budget 79-88 % -> 4-16 %, on a song switch 46 % -> 1.5 %.
Adaptive per the global rules: no `screenOrientation`, state in `rememberSaveable`/ViewModel, two columns on a wide window.

## 8a. Collection of pictures

Owner, 14.12.2026 (from the list of ideas: «о супер, надо сделать только как-то компактно + отдельный экран»). Nothing is locked: the
collection only records which word pictures (`Pic`, all of them: the count comes from the code, never from the store text) came up.
- **Recording**: `KaraokeEngine.onPicture(pic, look, word)` fires once per word with a picture while a song plays with words, from
  `frame()` only (a matrix someone sees: the toy, a widget that draws, the app screen), never from `still()` or while paused.
  `EngineFeeder` passes it to `PictureBook` (preferences file `pictures`, a key per picture `time|looks|word`): the first time, the
  first word as the matrix showed it, and the looks seen as bits. One shared book dedupes the engines that run at once. On the device
  only.
- **Main screen card** (under Now playing): «Коллекция картинок», «17 из 57» (before any: «Картинки собираются сами, пока играют
  песни»), the last four found as tiny matrices, a thin bar; the whole card opens the collection.
- **Screen** (`CollectionActivity`): back button, title, count, bar, one line of hint; a grid of tiles, columns by the window's width
  (min 112 dp: 3 on a phone, 6-7 on an unfolded Fold), at most 1100 dp wide. A found tile: the picture's still (the brightest frame of
  its 1.7 s that does not fill more than ~55 % of the disc), its name, «СЛОВО», then «новая сегодня» or «виды 2/4» when it has several
  looks; a tap plays it once, the next of its looks seen each time; Tab moves a visible white frame. Not found: the still's outline at
  one dim level, «?», no name, not clickable. Order: found first, the latest at the top (what was just met is where the eye lands), then
  the rest in the app's order. Unit tests: `FoundPicsTest`.

## 9. Permissions, privacy, Play

- `INTERNET`; `BIND_NOTIFICATION_LISTENER_SERVICE` on the listener; `com.nothing.ketchum.permission.ENABLE`. Nothing else.
- Leaves the phone: track title, artist, album, duration → lrclib.net; when it has nothing, artist + title → music.163.com. Nothing else, no account, no analytics.
  Data safety: "App activity → Other actions", not linked to the user, not shared, used for app functionality.
- Policy page `i30mb1.github.io/glyph-karaoke/policy/`.
- Lyrics belong to their rights holders; LRCLIB is community data with no licence for the texts. The app shows them transiently and
  never as a feature list in the store ("shows the words of the song you play"); no lyrics in screenshots beyond one word. Risk: a
  takedown complaint, same as for every lyrics viewer.

## 10. Store

Screens: (1) a word with stars on the phone back, "SING / ALONG"; works with Russian and English songs; (2) a big heart after «ЛЮБВИ»; (3) grid of 6 accents; (4) the app
screen with "Now playing"; (5) steps: grant access, add the toy, play a song. Icon: the round matrix with a note in white LEDs, the note
head is the one red element.

## 11. Engine test plan

- Font: every char of `АБВГДЕЁЖЗИЙКЛМНОПРСТУФХЦЧШЩЪЫЬЭЮЯ`, A-Z, 0-9 is 7 rows, width 1-6.
- Hyphenation points: ХО|ЧЕШЬ, ЗВЕЗ|ДЫ, ТОЛЬ|КО, ГРУП|ПА, never ХОЧ|ЕШЬ or ТО|ЛЬКО.
- Timing on the three prototype records (Земфира «Хочешь?», Кино «Группа крови», The Weeknd «Blinding Lights»): no item shorter than 240 ms unless the line is
  too short, items never overlap, no item crosses the next line.
- Accents: the prototype's table of 991 forms in 53 pictures and 84 look-alikes, and 315 forms in 24 tricks (generated into the Kotlin tests by `gen_tables.js`) (`dict_test` in the prototype), RU and EN; «на» alone→nothing, «на-на»→wave; «подожди»→wait, not rain.
- Layout: ХОЧЕШЬ→small font, ЗВЕЗДЫ→ЗВЕЗ/ДЫ, MAYBE→MAY/BE, АПЕЛЬСИНОВ→small АПЕЛЬ/СИНОВ, ПОЖАЛУЙСТА, THROUGH→marquee.
- Schedule: Земфира fragment → the 17 s instrumental is one interlude and ends with a countdown; no interlude in pauses < 3 s.
- Invariants over long random runs: 625 values in range, only visible cells lit, decorations never next to a letter.
- Parity: `fixtures.js` renders a made-up song (4 option sets; its last lines run every trick, counting, repeats, «...», capitals, a stutter, a held letter, a patter line and the closing iris), all 53 pictures and every look of them, the five ways of the groove
  with their small decorations and 21 interludes; the Kotlin engine must match every
  cell (`SongParityTest`, `PicturesParityTest`).
- Parser: the real `lyricsfile` and LRC of the three records parse to the same line and word counts (checked by hand; real lyrics
  are not committed to the repo).

## 12. Check on the real phone

Position drift per player (Spotify, YouTube Music, Яндекс Музыка, VK Музыка, local files); Bluetooth delay; whether 240/260 ms
minimums are readable on the LEDs; 7-row font legibility from 1 m; whether the toy keeps drawing for a whole album (3-4 minute dark-out
reported for static frames); how often `getActiveSessions` needs re-subscribing after the player is killed.

## 13. Not in version 1

Background mode without the toy (`todo.md`), swear-word censor (`todo.md`), Phone (4a) Pro 13×13, real audio-reactive visualizer (needs RECORD_AUDIO).
