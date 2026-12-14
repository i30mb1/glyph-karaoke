package n7.glyphkaraoke.game

/*
 * The words of the app's own pictures (NewPics.kt, NewPics2.kt): the prototype (engine.js) has no such pictures, so they are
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
)
