package n7.glyphkaraoke.game

/*
 * The words of the app's own pictures (NewPics.kt, NewPics2.kt, the packs): the prototype (engine.js) has no such pictures, so they are
 * kept out of the generated Tables.kt (gen_tables.js would drop them) and are tried after its rules. The parity tests turn
 * them off ([SongOptions.ownWords]) to compare with the prototype.
 */

internal val OWN_ACCENT_RULES: List<AccentRule> = listOf(
    AccentRule(Pic.THINK, Regex("^зна(ю|ешь|ет|ем|ете|ют|л|ла|ли|ть|й)\$|^дума(ю|ешь|ет|ем|ете|ют|л|ла|ли|ть|й)\$|^мысл(ь|и|ей|ям|ями|ях)\$|^голов(а|е|у|ой|ы)\$|^понима(ю|ешь|ет|ем|ют|л|ла|ли|ть)\$|^помн(ю|ишь|ит|им|ят|и|ил|ила|или|ить)\$|^(know|knew|known|knows|think|thinks|thinking|thought|thoughts|mind|head|brain|remember|understand)\$"), null),
    AccentRule(Pic.HAND, Regex("^рук(а|и|е|у|ой|ами|ах|ам)\$|^ладон(ь|и|ей|ями|ях)\$|^пал(ец|ьцы|ьцев|ьцами|ьцах)\$|^(hand|hands|finger|fingers|touch)\$"), null),
    AccentRule(Pic.CITY, Regex("^город(а|е|у|ом|ов|ам|ах)?\$|^улиц(а|ы|е|у|ей|ам|ах)\$|^столиц|^мегаполис|^район(а|е|ы|ах)?\$|^(city|cities|town|street|streets|downtown|avenue)\$"), null),
    AccentRule(Pic.FRIEND, Regex("^друг(а|у|ом|е)?\$|^друз(ья|ей|ьям|ьями|ьях)\$|^дружб|^подруг(а|и|е|у|ой)\$|^братан|^бро\$|^(friend|friends|friendship|bro|buddy|homie|homies)\$"), null),
    AccentRule(Pic.GIRL, Regex("^девоч|^девушк|^девчон|^девчул|^девк(а|и|у|ой)\$|^(girl|girls|girlfriend|gurl|lady|ladies)\$"), null),
    AccentRule(Pic.BOY, Regex("^мальчи|^парн(я|ю|ем|е|и|ей|ям|ями)\$|^парень\$|^пацан|^(boy|boys|boyfriend|guy|guys)\$"), null),
    AccentRule(Pic.PEOPLE, Regex("^люд(и|ей|ям|ьми|ях)\$|^толп(а|ы|е|у|ой)\$|^народ(а|у|ом|е)?\$|^(people|crowd|crowds)\$"), null),
    AccentRule(Pic.SORRY, Regex("^прост(и|ите|ишь|ит|ил|ила|или|ить)\$|^прощ(у|аю|аешь|ает)\$|^извин|^(sorry|forgive|forgiven|forgiveness|apologize|apology)\$"), null),
    AccentRule(Pic.BELIEVE, Regex("^вер(ю|ишь|ит|им|ите|ят|ил|ила|или|ить|ь|ьте)\$|^повер(ю|ишь|ит|ил|ила|или|ить|ь|ьте)\$|^вер(а|у|ой|ы)\$|^(believe|believes|believed|believing|believin|faith|trust)\$"), null),
    AccentRule(Pic.NAME, Regex("^им(я|ени|енем|ена|ен)\$|^зовут\$|^(name|names|named)\$"), null),
    AccentRule(Pic.VOICE, Regex("^голос|^микрофон|^(voice|voices|mic|microphone)\$"), null),
    AccentRule(Pic.WINDOW, Regex("^окн(о|а|е|у|ом|ами|ах|ам)\$|^окон\$|^окош|^подоконник|^(window|windows|windowsill)\$"), null),
    AccentRule(Pic.ROOM, Regex("^комнат|^стен(а|ы|е|у|ой|ами|ах|ам)\$|^(room|rooms|bedroom|wall|walls)\$"), null),
    AccentRule(Pic.WOUND, Regex("^ран(а|ы|у|ой|ами|ах|ам)\$|^ранен|^шрам|^пластыр|^(wound|wounds|wounded|scar|scars|bandage)\$"), null),
    AccentRule(Pic.STEPS, Regex("^след(ы|ов|ам|ами|ах)?\$|^шаг(и|а|ов|ам|ами|ах|ом)?\$|^(footsteps?|footprints?|steps)\$"), null),
    AccentRule(Pic.MOVIE, Regex("^кино(театр)?|^фильм|^голливуд|^(movie|movies|film|films|cinema|hollywood)\$"), null),
    AccentRule(Pic.PAST, Regex("^прошл(ое|ом|ого|ым|ая|ой|ую|ый|ые|ых)\$|^воспоминани|^памят(ь|и|ью)\$|^вчера\$|^(past|memories|memory|yesterday|nostalgia)\$"), null),
    AccentRule(Pic.RAINBOW, Regex("^радуг|^краск|^цвет(а|ом)?\$|^разноцвет|^(rainbow|rainbows|colors?|colours?|colorful|colourful)\$"), null),
    AccentRule(Pic.AUTUMN, Regex("^осен|^листопад|^листь(я|ев|ям|ями|ях)\$|^autumn\$"), null),
    // sixteen more words (16.12.2026): the most sung ones on the owner's 250 songs that had no picture yet
    AccentRule(Pic.LIFE, Regex("^жизн|^жить\$|^жив(у|ешь|ет|ем|ут|и|ой|ая|ые|ы)?\$|^жил(а|и)?\$|^(life|lives|live|living|lived|alive)\$"), null),
    AccentRule(Pic.AGAIN, Regex("^снова\$|^опять\$|^вновь\$|^заново\$|^повтор|^(again|repeat|repeating|replay)\$"), null),
    AccentRule(Pic.BEST, Regex("^лучш(ий|ая|ие|их|им|ими|его|ей|ую|ем|ему)\$|^перв(ый|ая|ое|ые|ым|ой|ого|ую|ых|ому)\$|^побед|^чемпион|^(best|first|victory|champion|champions|number-one)\$"), null),
    AccentRule(Pic.GO, Regex("^ид(у|ешь|ет|ем|ут|и|ите|ти)\$|^пойд(у|ешь|ет|ем|ут)\$|^пош(ел|ла|ли)\$|^пут(ь|и|ем|ями|ях)\$|^(walk|walks|walking|walkin|walked|path|journey)\$"), null),
    AccentRule(Pic.TOGETHER, Regex("^вместе\$|^рядом\$|^вдвоем\$|^двое\$|^двоих\$|^(together|both|beside)\$"), null),
    AccentRule(Pic.WHY, Regex("^почему\$|^зачем\$|^отчего\$|^вопрос|^(why|question|questions)\$"), null),
    AccentRule(Pic.BYE, Regex("^ухожу\$|^уход(и|ишь|ит|ят|ить|ила|ил)\$|^уйд(у|ешь|ет|ем|ут|и|ите)\$|^уйти\$|^ушл(а|и)\$|^ушел\$|^уезжа|^уех(ал|ала|али|ать)\$|^проща(й|йте|ться|юсь|емся|ние|лись)\$|^(leave|leaves|leaving|leavin|gone|goodbye|goodbyes|bye|farewell)\$"), null),
    AccentRule(Pic.TRUTH, Regex("^правд(а|ы|у|е|ой)\$|^(true|truth)\$"), null), // never with LIE: an honest "true" must not bring Pinocchio
    AccentRule(Pic.LIE, Regex("^неправд(а|ы|у|е|ой)\$|^лож(ь|ью)\$|^лжи\$|^лже(т|шь|ц)|^вра(ть|л|ла|ли|нье|нья)\$|^вр(у|ешь|ет|ут|и)\$|^совра|^обман|^(lie|lies|lied|lying|liar|liars)\$"), Regex("^лжет[а-я]")),
    AccentRule(Pic.WAIT, Regex("^жд(у|ешь|ет|ем|ете|ут|ал|ала|али|ать|и|ите)\$|^подожд|^дожд(усь|ешься|ется|емся|утся|аться|ись|ался|алась|ались)\$|^ожида|^(wait|waits|waiting|waitin|waited)\$"), null),
    AccentRule(Pic.STRONG, Regex("^сил(а|ы|у|ой|е|ам|ами|ах)?\$|^сильн|^силен\$|^(strong|stronger|strongest|strength|power|powerful)\$"), null),
    AccentRule(Pic.BEAUTY, Regex("^красив|^красот|^красав|^прекрас(н|ен)|^(beautiful|beauty|pretty|prettier|prettiest|gorgeous|cute)\$"), null),
    AccentRule(Pic.WATER, Regex("^вод(а|ы|у|ой|е|ою|ам|ами|ах)\$|^рек(а|и|у|ой|е|ам|ами|ах)\$|^капл(я|и|ю|ей|ям|ями|ях)\$|^капель\$|^дн(о|е|ом)\$|^(water|waters|river|rivers|wet)\$"), null),
    AccentRule(Pic.CRAZY, Regex("^безум|^сумасш|^псих|^дур(а|у|ак|аки|ака|аком|ой|очка)\$|^схо(жу|дишь|дит|дим)\$|^(crazy|insane|insanity|mad|madness|fool|fools|foolish|psycho)\$"), null),
    AccentRule(Pic.STOP, Regex("^стоп\$|^хватит\$|^сто(й|йте)\$|^перестан|^останов|^достаточно\$|^(stop|stops|stopped|stopping|enough)\$"), null),
    AccentRule(Pic.WEAR, Regex("^плать|^джинс|^худи\$|^шарф|^кед(ы|ах|ов|ам|ами)?\$|^кроссов|^куртк|^туфл|^одежд|^одет|^модн|^шмот|^шорт|^(dress|dresses|jeans|shoes|sneakers|jacket|fashion|clothes|shirt|hoodie|style)\$"), null),
    AccentRule(Pic.FEAR, Regex("^бо(юсь|ишься|ится|имся|ятся|йся|йтесь|яться|ялся|ялась)\$|^страх|^страш|^испуг|^(afraid|scared|scary|fear|fears|fearless)\$"), null),
)

/*
 * The love words (15.12.2026): the prototype's table gives поцелуй, обними, детка, мама, чувства to the heart, кольцо to the
 * gem, скучаю to sadness, and its rules come first; these are tried before it (with [SongOptions.ownWords] on), so the app
 * shows their own pictures while the parity tests (ownWords off) still compare with the prototype's dictionary. The heart
 * keeps любовь, сердце, love, heart.
 */
internal val OWN_FIRST_RULES: List<AccentRule> = listOf(
    AccentRule(Pic.KISS, Regex("^поцел|^целу(ю|ешь|ет|ем|ете|ют|й|йте)\$|^зацел|^расцел|^целова|^чмок|^(kiss|kisses|kissed|kissing|kissin|smooch)\$"), null),
    AccentRule(Pic.HUG, Regex("^обним|^обнял|^обнима|^объят|^(hug|hugs|hugged|hugging|huggin|embrace|embraced|cuddle|cuddles)\$"), null),
    AccentRule(Pic.RING, Regex("^кольц(о|а|ом|е|ами|ах)\$|^колечк|^свадьб|^свадеб|^свадебн|^невест|^жених|^обручальн|^венчан|^жен(юсь|ишься|ится|имся|ился|илась|ились|иться)\$|^замуж|^(ring|rings|wedding|weddings|marry|married|marrying|bride|groom|engaged)\$"), null),
    AccentRule(Pic.MISS, Regex("^скуча(ю|ешь|ет|ем|ете|ют|л|ла|ли|ть|й|йте)\$|^соскуч|^тоску(ю|ешь|ет|ем|ете|ют)\$|^тосков(ал|ала|али|ать)\$|^(miss|missing|missin|missed)\$"), null),
    AccentRule(Pic.BABY, Regex("^детк(а|и|у|ой|е)\$|^малыш(ка|ки|ку|кой|ке|ок)?\$|^(baby|babe|babies|bae|babygirl)\$"), null),
    AccentRule(Pic.MOM, Regex("^мам(а|ы|е|у|ой|очка|очки|очку|очке|очкой|уля|уле|улю|ин|ина|ину|ины|ино|ам)\$|^мамуль|^(mom|moms|mama|mamma|momma|mommy|mother|mothers|mum|mummy)\$"), null),
    AccentRule(Pic.FEEL, Regex("^чувств|^почувств|^(feel|feels|feeling|feelings|felt|feelin)\$"), null),
    // the prototype gives these to the lips: in 151 of the owner's 291 songs they brought the same lips (TalkLooks.kt)
    AccentRule(Pic.SAY, Regex("^скаж(и|у|ешь|ет|ем|ите|ут)\$|^сказа(л|ла|ли|ть)\$|^говор(ю|ишь|ит|им|ят|и|ил|ила|или|ить)\$|^слов(о|а|ами|ах)?\$|^(say|says|said|saying|tell|tells|told|talk|talks|talking|words?)\$"), null),
)
