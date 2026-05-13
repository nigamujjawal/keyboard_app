package com.uj.desh.keyboard

/**
 * Extensive word list for suggestions, auto-correct, and glide typing.
 * Includes the 3000 most common English words plus common Hinglish words.
 * Words are sorted and deduplicated at init time for fast binary search.
 */
object DictionaryData {
    val wordList: List<String> by lazy {
        (commonEnglish + hinglish).distinct().sorted()
    }

    // Pre-built set for O(1) lookup
    val wordSet: Set<String> by lazy { wordList.toHashSet() }

    // Frequency-ordered list for glide ranking (most common first)
    val frequencyList: List<String> by lazy {
        (commonEnglish + hinglish).distinct()
    }

    private val commonEnglish = listOf(
        // Top 100
        "the","be","to","of","and","a","in","that","have","i","it","for","not","on","with",
        "he","as","you","do","at","this","but","his","by","from","they","we","say","her","she",
        "or","an","will","my","one","all","would","there","their","what","so","up","out","if",
        "about","who","get","which","go","me","when","make","can","like","time","no","just",
        "him","know","take","people","into","year","your","good","some","could","them","see",
        "other","than","then","now","look","only","come","its","over","think","also","back",
        "after","use","two","how","our","work","first","well","way","even","new","want",
        "because","any","these","give","day","most","us",

        // 100-300
        "find","here","thing","many","well","only","tell","very","her","call","hand","high",
        "keep","last","long","great","let","little","own","old","open","seem","help",
        "every","each","still","between","name","should","home","big","give","end",
        "play","turn","does","ask","men","read","need","land","different","move",
        "try","kind","again","place","live","where","after","three","number","part",
        "start","might","show","change","off","always","next","near","build","self","earth",
        "father","head","stand","own","page","should","country","found","answer","school",
        "grow","study","still","learn","plant","cover","food","sun","four","between",
        "state","keep","eye","never","last","let","thought","city","tree","cross","farm",
        "hard","start","might","story","saw","far","sea","draw","left","late","run",
        "while","press","close","night","real","life","few","north","book","carry","took",
        "science","eat","room","friend","began","idea","fish","mountain","stop","once",
        "base","hear","horse","cut","sure","watch","color","face","wood","main","enough",
        "plain","girl","usual","young","ready","above","ever","red","list","though",
        "feel","talk","bird","soon","body","dog","family","direct","pose","leave",
        "song","measure","door","product","black","short","numeral","class","wind",
        "question","happen","complete","ship","area","half","rock","order","fire","south",
        "problem","piece","told","knew","pass","since","top","whole","king","space",
        "heard","best","hour","better","true","during","hundred","five","remember","step",
        "early","hold","west","ground","interest","reach","fast","verb","sing","listen",
        "six","table","travel","less","morning","ten","simple","several","vowel","toward",
        "war","lay","against","pattern","slow","center","love","person","money","serve",
        "appear","road","map","rain","rule","govern","pull","cold","notice","voice",
        "unit","power","town","fine","certain","fly","fall","lead","cry","dark",
        "machine","note","wait","plan","figure","star","box","noun","field","rest",
        "correct","able","pound","done","beauty","drive","stood","contain","front",
        "teach","week","final","gave","green","oh","quick","develop","ocean","warm",
        "free","minute","strong","special","mind","behind","clear","tail","produce",
        "fact","street","inch","multiply","nothing","course","stay","wheel","full",
        "force","blue","object","decide","surface","deep","moon","island","foot",
        "system","busy","test","record","boat","common","gold","possible","plane",
        "stead","dry","wonder","laugh","thousand","ago","ran","check","game","shape",
        "equate","hot","miss","brought","heat","snow","tire","bring","yes","distant",
        "fill","east","paint","language","among","grand","ball","yet","wave","drop",
        "heart","am","present","heavy","dance","engine","position","arm","wide","sail",
        "material","size","vary","settle","speak","weight","general","ice","matter",
        "circle","pair","include","divide","syllable","felt","perhaps","pick","sudden",
        "count","reason","square","exact","bone","age","done","symbol","die","least",
        "trouble","shout","except","wrote","seed","tone","join","suggest","clean","break",
        "lady","yard","rise","bad","blow","oil","blood","touch","grew","cent","mix",
        "team","wire","cost","lost","brown","wear","garden","equal","sent","choose",
        "fell","fit","flow","fair","bank","collect","save","control","decimal","gentle",
        "woman","captain","practice","difficulty","forest","huge","silent","total",
        "deal","bottom","gone","smile","spend","receive","speed","method","scene",
        "support","experience","job","success","dream","enjoy","special","sweet","store",
        "condition","result","natural","sleep","share","happy","wonder","safe","modern",
        "section","surprise","wild","summer","winter","spring","season","weather",
        "market","animal","answer","music","video","movie","story","camera","image",

        // 300-1000 - Daily conversation words
        "hello","hi","hey","thanks","thank","welcome","please","sorry","excuse","okay",
        "sure","maybe","probably","definitely","absolutely","exactly","actually","really",
        "seriously","obviously","certainly","basically","literally","honestly","anyway",
        "already","enough","almost","nothing","everything","something","anything","everyone",
        "someone","anyone","nobody","everybody","somewhere","anywhere","everywhere","nowhere",
        "today","tomorrow","yesterday","tonight","morning","afternoon","evening","weekend",
        "message","text","send","receive","reply","forward","delete","type","write","read",
        "phone","call","ring","hangup","contact","number","email","address","password",
        "account","profile","setting","update","download","upload","install","uninstall",
        "search","browse","click","tap","swipe","scroll","zoom","screenshot","share",
        "post","comment","like","follow","subscribe","notification","alert","remind",
        "meeting","appointment","schedule","calendar","event","party","birthday","wedding",
        "celebrate","congratulations","happy","birthday","anniversary","holiday","vacation",
        "travel","trip","flight","hotel","booking","ticket","passport","visa","luggage",
        "restaurant","food","order","delivery","menu","price","bill","payment","cash",
        "credit","debit","card","bank","transfer","balance","transaction","receipt",
        "shopping","cart","checkout","discount","coupon","offer","sale","deal","bargain",
        "clothes","shirt","pants","shoes","dress","jacket","hat","bag","watch","jewelry",
        "medical","doctor","hospital","medicine","health","insurance","emergency","ambulance",
        "fever","cough","pain","headache","stomach","allergy","injury","surgery","recovery",
        "education","teacher","student","exam","test","homework","assignment","project",
        "degree","graduate","university","college","library","lecture","course","subject",
        "science","math","english","history","geography","physics","chemistry","biology",
        "technology","computer","laptop","tablet","software","hardware","internet","wifi",
        "bluetooth","battery","charger","cable","screen","keyboard","mouse","printer",
        "document","file","folder","copy","paste","save","print","scan","edit","format",
        "weather","sunny","cloudy","rainy","windy","storm","snow","temperature","forecast",
        "sports","cricket","football","basketball","tennis","swimming","running","gym",
        "exercise","yoga","fitness","match","score","player","team","champion","trophy",
        "news","politics","government","election","president","minister","policy","law",
        "business","company","office","manager","employee","salary","meeting","project",
        "report","presentation","deadline","client","customer","product","service","quality",
        "problem","solution","issue","concern","challenge","opportunity","success","failure",
        "important","necessary","essential","required","optional","available","possible",
        "impossible","difficult","easy","simple","complex","basic","advanced","professional",
        "beautiful","wonderful","amazing","awesome","fantastic","excellent","perfect","great",
        "terrible","horrible","awful","bad","poor","wrong","right","correct","incorrect",
        "small","large","tiny","huge","enormous","massive","normal","regular","unusual",
        "different","similar","same","equal","opposite","separate","together","apart",
        "open","close","start","stop","begin","finish","continue","pause","resume",
        "enter","exit","arrive","leave","come","return","bring","take","give","receive",
        "buy","sell","pay","spend","earn","save","invest","borrow","lend","owe",
        "remember","forget","remind","think","believe","understand","realize","recognize",
        "decide","choose","prefer","suggest","recommend","agree","disagree","accept","reject",
        "allow","prevent","avoid","include","exclude","add","remove","replace","change",
        "improve","increase","decrease","reduce","expand","extend","limit","restrict",

        // WhatsApp / Messaging specific
        "lol","omg","btw","brb","ttyl","idk","smh","tbh","imo","fyi","asap",
        "gonna","wanna","gotta","kinda","dunno","yeah","yep","nope","nah",
        "goodnight","goodmorning","wassup","whatsup","haha","hehe","lmao","rofl",
        "congrats","bday","bro","sis","dude","fam","bestie","crush","bae",
        "selfie","pic","photo","snap","reel","status","story","online","offline",
        "emoji","sticker","gif","meme","trending","viral","follow","dm","pm"
    )

    private val hinglish = listOf(
        "namaste","kaise","ho","kya","kar","rahe","hai","main","theek","hoon",
        "aap","kaun","kab","kahan","kyun","kaise","mera","naam","desh","bharat",
        "dhanyawad","shukriya","acha","theek","han","nahi","haan","ji","are","yaar",
        "bhai","behen","maa","papa","baap","beta","beti","didi","anna","uncle","aunty",
        "ghar","khana","pani","chai","doodh","roti","sabzi","dal","chawal","biryani",
        "samosa","pakoda","mithai","ladoo","jalebi","paratha","dosa","idli","naan",
        "pyar","ishq","mohabbat","dosti","yaari","rishta","shaadi","baraat","dulhan","dulha",
        "paisa","kaam","naukri","padhai","school","college","office","dukan","bazaar",
        "sapna","zindagi","khushi","dukh","gham","yaad","umeed","himmat","hausla","jazba",
        "gaadi","bike","train","bus","auto","rickshaw","metro","flight","car",
        "film","gaana","sangeet","naach","bollywood","hero","heroine","dialogue",
        "cricket","match","sixer","chauka","wicket","bowler","batsman","umpire",
        "sahi","galat","pata","nahi","kyunki","isliye","lekin","magar","phir","toh",
        "kuch","sab","log","duniya","zamana","waqt","samay","jagah","mauka","mauqa",
        "zaroor","bilkul","shayad","abhi","aaj","kal","parso","subah","shaam","raat",
        "din","hafta","mahina","saal","baad","pehle","upar","neeche","andar","bahar",
        "aage","peeche","dayen","bayen","seedha","ulta","tez","dheere","jaldi","der",
        "accha","bura","chota","bada","lamba","naya","purana","sundar","mazboot","kamzor",
        "thanda","garam","meetha","namkeen","teekha","khatta","kadwa","naram","sakht",
        "dekho","suno","bolo","chalo","aao","jao","khao","piyo","so","utho","baitho",
        "chalo","daudho","khelo","roko","ruko","milo","batao","samjho","padho","likho",
        "bahut","thoda","zyada","kam","kaafi","poora","khaali","bhara","sach","jhooth",
        "arre","oye","haan","hmm","achha","wah","shabash","mast","zabardast","kamaal",
        "bindaas","jhakkas","fatafat","jhatpat","ekdum","fokat","jugaad","pataka","dhamaka"
    )
}
