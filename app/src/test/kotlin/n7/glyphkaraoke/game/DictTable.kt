package n7.glyphkaraoke.game

// GENERATED from docs/design/lyrics/dict_test.js: the same table the prototype passes.

internal val DICT_FORMS: Map<Pic, List<String>> = mapOf(
    Pic.HEART to "любовь любви любовью люблю любишь любит любила любил любимая любимый любимой полюбил полюбила влюбился влюбилась влюблён разлюбила нелюбовь сердце сердца сердечко сердечный поцелуй поцелуи целую целуй зацелую обними обнимаю обняла объятия нежность милая родная love loves loved lover loving lovin lovely heart hearts heartbeat heartbreak heartbroken kiss kisses kissing hug darling".split(' '),
    Pic.STAR to "звезда звезды звёзды звёздная звёздочка созвездие star stars starry starlight superstar".split(' '),
    Pic.SUN to "солнце солнца солнечный солнышко рассвет рассвета закат заката заря sun sunny sunshine sunlight sunset sunrise summer".split(' '),
    Pic.MOON to "ночь ночи ночью ночной полночь полуночи луна луну лунный сон сны снах сне бессонница сонный спать сплю спишь спит спи уснул усну засыпай засыпаю снится снилась колыбельная moon moonlight night nights tonight midnight sleep sleeping slept asleep dream dreams dreaming dreamin".split(' '),
    Pic.FIRE to "огонь огня огнём огни огонёк пламя пламени пожар жар жара жаркий жарко искры искра пылаю пылает горю горит гори сгорю сгораю догорает зажигай зажги костёр fire fires burn burning burnin burnt flame flames hot heat spark sparks".split(' '),
    Pic.RAIN to "дождь дождя дожди дождик ливень ливни слёзы слезы слезами слеза плачу плачь плачет заплакала рыдаю гроза грозы rain raining rainy tears tear teardrops cry cries cried crying storm".split(' '),
    Pic.SEA to "море моря морем морю морской океан океаны волна волны волну волн паруса парус прибой sea ocean wave waves sail sailing beach shore".split(' '),
    Pic.BOOM to "взорву взорвал взорвём взрыв взрывы бомба бомбы бомбит бум boom bomb explode explosion bang".split(' '),
    Pic.MONEY to "деньги денег деньгами денежный бабки бабло кэш лаве доллары баксы рубль миллион миллионы богатый золото money cash dollar dollars rich gold diamonds racks million millions".split(' '),
    Pic.BLOOD to "кровь крови кровью кровавый окровавленный кровоточит blood bloody bleed bleeding".split(' '),
    Pic.SNOW to "снег снега снежный снежинка вьюга метель зима зимой зимний мороз сугробы лёд льдом snow snowflake winter ice icy frozen cold".split(' '),
    Pic.LIGHT to "свет света светлый яркий ярко ослепительных сияет сияние light lights shine shining bright blinded blinding glow".split(' '),
    Pic.EYES to "глаза глазами глаз взгляд взглядом смотри посмотри смотрю гляжу вижу видишь eyes eye look looking stare watch".split(' '),
    Pic.PHONE to "звони позвони позвоню звонок звонки телефон телефоне мобильный айфон call calling called phone ringing".split(' '),
    Pic.CLOCK to "время времени часы минута минуты секунды тик-так time clock tick minutes seconds hours".split(' '),
    Pic.CAR to "машина машине тачка тачке гоним мчим едем трасса дорога дорогу руль car cars drive driving ride road highway".split(' '),
    Pic.SKY to "небо небе небеса небесный летать летим улетаю улетел полетели лечу полёт взлёт птица птицы крылья sky skies fly flying wings bird birds".split(' '),
    Pic.SKULL to "смерть смерти умру умрём умри умирай умирать умер убью убит мёртвый die died dying dead death kill killing".split(' '),
    Pic.CROWN to "король королева королевство царь царица принц принцесса king queen crown princess".split(' '),
    Pic.BOLT to "молния молнии гром громом lightning thunder".split(' '),
    Pic.SMILE to "улыбка улыбайся улыбнись смех смешно смеюсь ха-ха хаха smile smiling laugh laughing haha".split(' '),
    Pic.FLOWER to "цветы цветок цветёт розы роза букет flower flowers rose roses bloom".split(' '),
    Pic.HOME to "дом дома домой доме home house".split(' '),
    Pic.NOTE to "музыка музыку песня песни песен мелодия трек припев гитара пою поём петь спой спою пела music song songs sing singing sang melody guitar radio".split(' '),
)

internal val DICT_NONE: List<String> = "лет годы дорогая дорогой громко громче летом летний светофор свет?? часто часть домик? минус дорогу? любой любая любое любую любом любопытство кровать кровля искренне искренний погнали погнал волнуюсь волнует горы город горе слезай старт start started sunday сонет персона пыль пыльный мороженое морда мороз? лунка нежели милиция золушка coldplay nightmare? heartless?".split(' ').filter { !it.endsWith("?") }
