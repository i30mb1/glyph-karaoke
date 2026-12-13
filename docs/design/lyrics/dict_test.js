// Dictionary check: node dict_test.js (from this folder). The Kotlin port keeps the same table as a unit test.
const GM=require('./engine.js');
const T={
 heart:'любовь любви любовью люблю любишь любит любила любил любимая любимый любимой полюбил полюбила влюбился влюбилась влюблён разлюбила нелюбовь сердце сердца сердечко сердечный поцелуй поцелуи целую целуй зацелую обними обнимаю обняла объятия нежность милая родная love loves loved lover loving lovin lovely heart hearts heartbeat heartbreak heartbroken kiss kisses kissing hug darling',
 star:'звезда звезды звёзды звёздная звёздочка созвездие star stars starry starlight superstar',
 sun:'солнце солнца солнечный солнышко рассвет рассвета закат заката заря sun sunny sunshine sunlight sunset sunrise summer',
 moon:'ночь ночи ночью ночной полночь полуночи луна луну лунный сон сны снах сне бессонница сонный спать сплю спишь спит спи уснул усну засыпай засыпаю снится снилась колыбельная moon moonlight night nights tonight midnight sleep sleeping slept asleep dream dreams dreaming dreamin',
 fire:'огонь огня огнём огни огонёк пламя пламени пожар жар жара жаркий жарко искры искра пылаю пылает горю горит гори сгорю сгораю догорает зажигай зажги костёр fire fires burn burning burnin burnt flame flames hot heat spark sparks',
 rain:'дождь дождя дожди дождик ливень ливни слёзы слезы слезами слеза плачу плачь плачет заплакала рыдаю гроза грозы rain raining rainy tears tear teardrops cry cries cried crying storm',
 sea:'море моря морем морю морской океан океаны волна волны волну волн паруса парус прибой sea ocean wave waves sail sailing beach shore',
 boom:'взорву взорвал взорвём взрыв взрывы бомба бомбы бомбит бум boom bomb explode explosion bang',
 money:'деньги денег деньгами денежный бабки бабло кэш лаве доллары баксы рубль миллион миллионы богатый золото money cash dollar dollars rich gold diamonds racks million millions',
 blood:'кровь крови кровью кровавый окровавленный кровоточит blood bloody bleed bleeding',
 snow:'снег снега снежный снежинка вьюга метель зима зимой зимний мороз сугробы лёд льдом snow snowflake winter ice icy frozen cold',
 light:'свет света светлый яркий ярко ослепительных сияет сияние light lights shine shining bright blinded blinding glow',
 eyes:'глаза глазами глаз взгляд взглядом смотри посмотри смотрю гляжу вижу видишь eyes eye look looking stare watch',
 phone:'звони позвони позвоню звонок звонки телефон телефоне мобильный айфон call calling called phone ringing',
 clock:'время времени часы минута минуты секунды тик-так time clock tick minutes seconds hours',
 car:'машина машине тачка тачке гоним мчим едем трасса дорога дорогу руль car cars drive driving ride road highway',
 sky:'небо небе небеса небесный летать летим улетаю улетел полетели лечу полёт взлёт птица птицы крылья sky skies fly flying wings bird birds',
 skull:'смерть смерти умру умрём умри умирай умирать умер убью убит мёртвый die died dying dead death kill killing',
 crown:'король королева королевство царь царица принц принцесса king queen crown princess',
 bolt:'молния молнии гром громом lightning thunder',
 smile:'улыбка улыбайся улыбнись смех смешно смеюсь ха-ха хаха smile smiling laugh laughing haha',
 flower:'цветы цветок цветёт розы роза букет flower flowers rose roses bloom',
 home:'дом дома домой доме home house',
 note:'музыка музыку песня песни песен мелодия трек припев гитара пою поём петь спой спою пела music song songs sing singing sang melody guitar radio',
};
const NONE='лет годы дорогая дорогой громко громче летом летний светофор свет?? часто часть домик? минус дорогу? любой любая любое любую любом любопытство кровать кровля искренне искренний погнали погнал волнуюсь волнует горы город горе слезай старт start started sunday сонет персона пыль пыльный мороженое морда мороз? лунка нежели милиция золушка coldplay nightmare? heartless?';
let bad=0;
for(const k in T) for(const w of T[k].split(' ')){const a=GM.accentOf(w).acc; if(a!==k){bad++;console.log('MISS',k,w,'->',a);}}
for(const w of NONE.split(' ').filter(w=>!w.endsWith('?'))){const a=GM.accentOf(w).acc; if(a){bad++;console.log('FALSE',w,'->',a);}}
const tot=Object.values(T).reduce((a,s)=>a+s.split(' ').length,0);
console.log('forms',tot,'negatives',NONE.split(' ').length,'bad',bad);
for(const w of ['dance','dancing','танцуй','станцуем','ooh','hey']) console.log(w, GM.accentOf(w).wave);
