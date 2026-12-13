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
pause and seek). Offset = per-track offset + 200 ms when the output is Bluetooth (A2DP/LE); both tunable on the app screen.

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
  same title. Own cache `filesDir/lyrics_more/`, "not found" for 7 days. Probe 14.12.2026 on 12 popular songs: it adds little over
  LRCLIB. Not used: YouTube Music (worked, but YouTube's terms forbid automated access and Play may pull the app — a strike risks
  every n7 app), Musixmatch (without an account answers a decoy), Yandex (not reachable to test, lyrics need a user token).
**Text cleanup.** Upper case; Ё → Е; inside a Cyrillic word Latin look-alikes become Cyrillic (LRCLIB has «умиpай», «пeсни»);
keep letters, digits, `-`, the apostrophe inside a word (I'VE); `?` and `!` become flags of the word. Words inside parentheses
(backing vocals: «(oh)», «(Hey, hey, hey)») are drawn at 45 % brightness.

**Timing rules** (prototype numbers, tune on the phone):
- A word lasts until the next word of its line; the last word of a line lasts `max(lineEnd, start+700)`, at most 2.5 s, never past
  next line − 80 ms.
- No word sync: a line gets `max(1.2 s, 230 ms × syllables + 300)`, capped by the next line; words share it by syllables + 0.6.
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
  loving, lovin', lovely; dream, dreamin', dreamt). The prototype rules (`engine.js`, `ACC`) pass 464 forms and 51 look-alikes;
  the Kotlin port keeps the same table as a unit test and grows it with every miss found on real songs.
  Pictures: heart (love, kiss, hug), star, sun (also sunset, summer), moon (night, sleep, dream), fire (burn, flames, sparks), rain (tears,
  cry, storm), sea (waves, sail, ocean), boom (the word shakes, then flies apart in its last 450 ms), money (cash, gold, rich), blood (two
  drips run from the letters), snow (winter, ice, cold), note (music, song, sing), light (свет, ослепительный, blinded, shine: two
  full flashes at most, never more than 3 flashes a second, then turning rays), eyes (blink and look aside), phone (vibrates; call,
  звони), clock (hands race; time, время), car (road rushing at you; едем, drive), sky (a bird flaps across; небо, лечу, fly),
  skull (jaw chatters; смерть, умру, dead), crown (sits on top of the word; король, queen), bolt (молния, гром, thunder; not «громко»),
  smile (letters laugh, the face winks; смех, ха-ха, laugh), flower (opens; розы, цветы, bloom), home (windows light up; домой, home).
  24 pictures in all. Dance words (танцуй, dance, party) make the wave.
  During the word the decoration runs in the empty caps above and below; on a two-line word there is no room, so none. An accent word that
  ends a line with ≥ 600 ms of pause after it: a full-disc picture for up to 1.7 s.
- **Line entrances**: every line has its own entrance for its words, in turn: cut, slide up 5 LEDs, drop from above, dissolve
  (cells appear in a fixed random order), typewriter (letter by letter); 150 ms; words shorter than 350 ms just cut in.
- **Chorus inverted**: a line that occurs more than once is drawn as dark letters on a lit disc (field 32 %, the first word of the
  line lands with a 60 % flash for 120 ms); no decorations on it; the pictures and rings in the pause after it stay normal.
- **Rhyme**: the last word of a line whose ending (from the last vowel, or the letter before a final vowel) matches the last word of one
  of the three lines before (AA, ABAB, ABCABC; the same word does not count) gets a line sweeping left to right over it (row 7) once it
  has landed: «умирай / рай», «живи / любви», «тобою / головою».
- **Rhythm**: `!` shakes the word 350 ms; `?` slides a question mark up under the word; a word held ≥ 1 s grows a bar under itself and its last letter trembles (vibrato);
  ла-ла / на-на / оу / yeah make the letters bounce (weak syllables like «на» only when repeated, it is also a preposition);
  a repeated line (chorus) flashes the rim on its first word and sends rings in the pause after it.
- **Pauses without words** (13 animations in turn: ripple, vinyl record, equaliser, warp through stars, comet round a sun, fireworks, galaxy,
  heart monitor, storm, wireframe cube, wave after the prototype, plus the app's own flying saucer and flame between them; since 14.12.2026 every one hits
  on the beat in its own way, the beats heard or 120 BPM, so they no longer match the prototype frame for frame; the atlas shows them):
  a pause ≥ 3 s (intro, solo, outro) gets one interlude for all of it, then the 1.5 s countdown before the
  words. Nothing runs over the words (owner, 13.12.2026: the 20 s inserts and the rim comet interrupted the song). Never over an
  accent picture.
- **Never dark while a song plays** (owner, 13.12.2026). A pause between lines under 3 s holds the last word: it dims to half over
  1.5 s and crumbles away dot by dot in the last 450 ms before the next words, also with effects off (the breathing "..." dots tried
  first looked like a needless extra, owner). A picture or flash runs on to the next words unless an interlude follows; before an
  interlude the word crumbles away under it (450 ms). Before the first line, when no title fits, a music note; before the song and past
  its end the breathing note of the idle toy. Hand-overs overlap: an interlude fades into the next one, into the countdown and into the
  words (200 ms); the title scrolls off while the interlude fades in. Mode changes (loading → words, pause, next track, a seek)
  cross-fade over 350 ms.
- Brightness: words 100 %; decorations 40-80 %, so the word always leads.

## 5a. Supporter

Owner-approved (13.12.2026): the family coffee and sparkles (from the kit), plus a big heart after the last word of every song.
The three supporter interludes (flame, hourglass, fish) went on 14.12.2026: the flame joined everybody's rotation, the other two were
too plain. Nothing else for supporters in the pauses until there are many good animations (owner: decide then).

## 6. Always-on

No. Lyrics need a live frame rate; one frame a minute shows nothing useful. `aod_support` is not declared.

## 7. Saved data

`offset_global_ms` (Int, 0), `offset_<trackKey>` (Int, 0), `fx_on` (Bool, true), `long_mode` (String, owner's pick),
`bt_offset_ms` (Int, 200). Lyrics cache in `filesDir/lyrics/` (≤ 200 files).

## 8. App screen

House order: headline, tagline; **setup card** (1. «Дай доступ к уведомлениям — так приложение видит, что играет. Текст уведомлений
не читается.» button → `ACTION_NOTIFICATION_LISTENER_SETTINGS`; 2. add the toy → Toys manager); **live stage** (`ToyStage` with the same
engine on the current song); **Now playing** card: title, artist, `Текст найден / по строкам / не найден`, offset stepper ±50 ms
(−2…+2 s) for this song, "Bluetooth +200 ms" switch; **Effects** switch; How it works (3 steps); MoreFromN7; signature.
Adaptive per the global rules: no `screenOrientation`, state in `rememberSaveable`/ViewModel, two columns on a wide window.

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
- Accents: the prototype's table of 464 forms in 24 pictures and 51 look-alikes (generated into the Kotlin tests by `gen_tables.js`) (`dict_test` in the prototype), RU and EN; «на» alone→nothing, «на-на»→wave.
- Layout: ХОЧЕШЬ→small font, ЗВЕЗДЫ→ЗВЕЗ/ДЫ, MAYBE→MAY/BE, АПЕЛЬСИНОВ→small АПЕЛЬ/СИНОВ, ПОЖАЛУЙСТА, THROUGH→marquee.
- Schedule: Земфира fragment → the 17 s instrumental is one interlude and ends with a countdown; no interlude in pauses < 3 s.
- Invariants over long random runs: 625 values in range, only visible cells lit, decorations never next to a letter.
- Parity: `fixtures.js` renders a made-up song (4 option sets), all 24 pictures and 11 interludes; the Kotlin engine must match every
  cell (`SongParityTest`, `PicturesParityTest`).
- Parser: the real `lyricsfile` and LRC of the three records parse to the same line and word counts (checked by hand; real lyrics
  are not committed to the repo).

## 12. Check on the real phone

Position drift per player (Spotify, YouTube Music, Яндекс Музыка, VK Музыка, local files); Bluetooth delay; whether 240/260 ms
minimums are readable on the LEDs; 7-row font legibility from 1 m; whether the toy keeps drawing for a whole album (3-4 minute dark-out
reported for static frames); how often `getActiveSessions` needs re-subscribing after the player is killed.

## 13. Not in version 1

Background mode without the toy (`todo.md`), swear-word censor (`todo.md`), album-art intro (25×25 dithered cover), Phone (4a) Pro 13×13, real audio-reactive visualizer (needs RECORD_AUDIO).
