package com.keyboard.app

/**
 * Open-source, 100% offline multilingual quick translator & phrasebook.
 * Supports Auto-detect, Indonesian, English, Japanese (Romaji/Kana), Arabic,
 * Spanish, French, German, Korean, Chinese, Javanese, and Sundanese.
 * Zero network permissions, zero external dependencies.
 */
object TranslateData {

    enum class Lang(val code: String, val displayName: String) {
        AUTO("auto", "Auto"),
        ID("id", "Indonesian"),
        EN("en", "English"),
        JA("ja", "Japanese"),
        AR("ar", "Arabic"),
        ES("es", "Spanish"),
        FR("fr", "French"),
        DE("de", "German"),
        KO("ko", "Korean"),
        ZH("zh", "Chinese"),
        JV("jv", "Javanese"),
        SU("su", "Sundanese")
    }

    // Canonical English -> translations map (open-source core lexicon)
    private val lexicon: Map<String, Map<Lang, String>> = mapOf(
        "hello" to mapOf(
            Lang.ID to "halo", Lang.JA to "konnichiwa (こんにちは)", Lang.AR to "مرحبا",
            Lang.ES to "hola", Lang.FR to "bonjour", Lang.DE to "hallo",
            Lang.KO to "안녕하세요", Lang.ZH to "你好", Lang.JV to "halo", Lang.SU to "halo"
        ),
        "good morning" to mapOf(
            Lang.ID to "selamat pagi", Lang.JA to "ohayou (おはよう)", Lang.AR to "صباح الخير",
            Lang.ES to "buenos días", Lang.FR to "bonjour", Lang.DE to "guten Morgen",
            Lang.KO to "좋은 아침", Lang.ZH to "早上好", Lang.JV to "sugeng enjang", Lang.SU to "wilujeng enjing"
        ),
        "good night" to mapOf(
            Lang.ID to "selamat malam", Lang.JA to "oyasumi (おやすみ)", Lang.AR to "تصبح على خير",
            Lang.ES to "buenas noches", Lang.FR to "bonne nuit", Lang.DE to "gute Nacht",
            Lang.KO to "잘 자요", Lang.ZH to "晚安", Lang.JV to "sugeng dalu", Lang.SU to "wilujeng wengi"
        ),
        "thank you" to mapOf(
            Lang.ID to "terima kasih", Lang.JA to "arigatou (ありがとう)", Lang.AR to "شكرا لك",
            Lang.ES to "gracias", Lang.FR to "merci", Lang.DE to "danke",
            Lang.KO to "감사합니다", Lang.ZH to "谢谢", Lang.JV to "matur nuwun", Lang.SU to "hatur nuhun"
        ),
        "you're welcome" to mapOf(
            Lang.ID to "sama-sama", Lang.JA to "douitashimashite", Lang.AR to "عفوا",
            Lang.ES to "de nada", Lang.FR to "de rien", Lang.DE to "bitte",
            Lang.KO to "천만에요", Lang.ZH to "不客气", Lang.JV to "sami-sami", Lang.SU to "sami-sami"
        ),
        "sorry" to mapOf(
            Lang.ID to "maaf", Lang.JA to "gomen (ごめん)", Lang.AR to "آسف",
            Lang.ES to "lo siento", Lang.FR to "pardon", Lang.DE to "entschuldigung",
            Lang.KO to "미안해요", Lang.ZH to "对不起", Lang.JV to "nyuwun pangapunten", Lang.SU to "hapunten"
        ),
        "please" to mapOf(
            Lang.ID to "tolong", Lang.JA to "onegai (お願い)", Lang.AR to "من فضلك",
            Lang.ES to "por favor", Lang.FR to "s'il vous plaît", Lang.DE to "bitte",
            Lang.KO to "제발", Lang.ZH to "请", Lang.JV to "tulung", Lang.SU to "punten"
        ),
        "yes" to mapOf(
            Lang.ID to "ya", Lang.JA to "hai (はい)", Lang.AR to "نعم",
            Lang.ES to "sí", Lang.FR to "oui", Lang.DE to "ja",
            Lang.KO to "네", Lang.ZH to "是", Lang.JV to "nggih", Lang.SU to "muhun"
        ),
        "no" to mapOf(
            Lang.ID to "tidak", Lang.JA to "iie (いいえ)", Lang.AR to "لا",
            Lang.ES to "no", Lang.FR to "non", Lang.DE to "nein",
            Lang.KO to "아니요", Lang.ZH to "不", Lang.JV to "mboten", Lang.SU to "henteu"
        ),
        "how are you" to mapOf(
            Lang.ID to "apa kabar", Lang.JA to "ogenki desu ka", Lang.AR to "كيف حالك",
            Lang.ES to "cómo estás", Lang.FR to "comment ça va", Lang.DE to "wie geht's",
            Lang.KO to "잘 지내세요", Lang.ZH to "你好吗", Lang.JV to "piye kabare", Lang.SU to "kumaha damang"
        ),
        "i love you" to mapOf(
            Lang.ID to "aku cinta kamu", Lang.JA to "aishiteru (愛してる)", Lang.AR to "أحبك",
            Lang.ES to "te quiero", Lang.FR to "je t'aime", Lang.DE to "ich liebe dich",
            Lang.KO to "사랑해", Lang.ZH to "我爱你", Lang.JV to "aku tresna kowe", Lang.SU to "abdi bogoh ka anjeun"
        ),
        "good" to mapOf(
            Lang.ID to "baik", Lang.JA to "ii (いい)", Lang.AR to "جيد",
            Lang.ES to "bueno", Lang.FR to "bon", Lang.DE to "gut",
            Lang.KO to "좋아요", Lang.ZH to "好", Lang.JV to "apik", Lang.SU to "sae"
        ),
        "okay" to mapOf(
            Lang.ID to "oke", Lang.JA to "daijoubu", Lang.AR to "حسنا",
            Lang.ES to "vale", Lang.FR to "d'accord", Lang.DE to "okay",
            Lang.KO to "좋아", Lang.ZH to "好的", Lang.JV to "oke", Lang.SU to "oke"
        ),
        "wait" to mapOf(
            Lang.ID to "tunggu", Lang.JA to "matte (待って)", Lang.AR to "انتظر",
            Lang.ES to "espera", Lang.FR to "attends", Lang.DE to "warte",
            Lang.KO to "잠깐만", Lang.ZH to "等一下", Lang.JV to "enteni", Lang.SU to "antosan"
        ),
        "help" to mapOf(
            Lang.ID to "bantu", Lang.JA to "tasukete (助けて)", Lang.AR to "مساعدة",
            Lang.ES to "ayuda", Lang.FR to "aide", Lang.DE to "hilfe",
            Lang.KO to "도와주세요", Lang.ZH to "帮助", Lang.JV to "tulung", Lang.SU to "tulungan"
        ),
        "where" to mapOf(
            Lang.ID to "dimana", Lang.JA to "doko (どこ)", Lang.AR to "أين",
            Lang.ES to "dónde", Lang.FR to "où", Lang.DE to "wo",
            Lang.KO to "어디", Lang.ZH to "哪里", Lang.JV to "ngendi", Lang.SU to "dimana"
        ),
        "what" to mapOf(
            Lang.ID to "apa", Lang.JA to "nani (何)", Lang.AR to "ماذا",
            Lang.ES to "qué", Lang.FR to "quoi", Lang.DE to "was",
            Lang.KO to "뭐", Lang.ZH to "什么", Lang.JV to "opo", Lang.SU to "naon"
        ),
        "who" to mapOf(
            Lang.ID to "siapa", Lang.JA to "dare (誰)", Lang.AR to "من",
            Lang.ES to "quién", Lang.FR to "qui", Lang.DE to "wer",
            Lang.KO to "누구", Lang.ZH to "谁", Lang.JV to "sopo", Lang.SU to "saha"
        ),
        "when" to mapOf(
            Lang.ID to "kapan", Lang.JA to "itsu (いつ)", Lang.AR to "متى",
            Lang.ES to "cuándo", Lang.FR to "quand", Lang.DE to "wann",
            Lang.KO to "언제", Lang.ZH to "什么时候", Lang.JV to "kapan", Lang.SU to "iraha"
        ),
        "why" to mapOf(
            Lang.ID to "kenapa", Lang.JA to "naze (なぜ)", Lang.AR to "لماذا",
            Lang.ES to "por qué", Lang.FR to "pourquoi", Lang.DE to "warum",
            Lang.KO to "왜", Lang.ZH to "为什么", Lang.JV to "kenopo", Lang.SU to "naha"
        ),
        "i" to mapOf(
            Lang.ID to "saya", Lang.JA to "watashi", Lang.AR to "أنا",
            Lang.ES to "yo", Lang.FR to "je", Lang.DE to "ich",
            Lang.KO to "나", Lang.ZH to "我", Lang.JV to "aku", Lang.SU to "abdi"
        ),
        "you" to mapOf(
            Lang.ID to "kamu", Lang.JA to "anata", Lang.AR to "أنت",
            Lang.ES to "tú", Lang.FR to "tu", Lang.DE to "du",
            Lang.KO to "너", Lang.ZH to "你", Lang.JV to "kowe", Lang.SU to "anjeun"
        ),
        "eat" to mapOf(
            Lang.ID to "makan", Lang.JA to "taberu", Lang.AR to "أكل",
            Lang.ES to "comer", Lang.FR to "manger", Lang.DE to "essen",
            Lang.KO to "먹다", Lang.ZH to "吃", Lang.JV to "mangan", Lang.SU to "tuang"
        ),
        "drink" to mapOf(
            Lang.ID to "minum", Lang.JA to "nomu", Lang.AR to "شرب",
            Lang.ES to "beber", Lang.FR to "boire", Lang.DE to "trinken",
            Lang.KO to "마시다", Lang.ZH to "喝", Lang.JV to "ngombe", Lang.SU to "nginum"
        ),
        "sleep" to mapOf(
            Lang.ID to "tidur", Lang.JA to "neru", Lang.AR to "نوم",
            Lang.ES to "dormir", Lang.FR to "dormir", Lang.DE to "schlafen",
            Lang.KO to "자다", Lang.ZH to "睡觉", Lang.JV to "turu", Lang.SU to "sare"
        ),
        "go" to mapOf(
            Lang.ID to "pergi", Lang.JA to "iku", Lang.AR to "اذهب",
            Lang.ES to "ir", Lang.FR to "aller", Lang.DE to "gehen",
            Lang.KO to "가다", Lang.ZH to "去", Lang.JV to "lungo", Lang.SU to "indit"
        ),
        "home" to mapOf(
            Lang.ID to "rumah", Lang.JA to "ie", Lang.AR to "بيت",
            Lang.ES to "casa", Lang.FR to "maison", Lang.DE to "haus",
            Lang.KO to "집", Lang.ZH to "家", Lang.JV to "omah", Lang.SU to "imah"
        ),
        "friend" to mapOf(
            Lang.ID to "teman", Lang.JA to "tomodachi", Lang.AR to "صديق",
            Lang.ES to "amigo", Lang.FR to "ami", Lang.DE to "freund",
            Lang.KO to "친구", Lang.ZH to "朋友", Lang.JV to "kanca", Lang.SU to "babaturan"
        ),
        "today" to mapOf(
            Lang.ID to "hari ini", Lang.JA to "kyou", Lang.AR to "اليوم",
            Lang.ES to "hoy", Lang.FR to "aujourd'hui", Lang.DE to "heute",
            Lang.KO to "오늘", Lang.ZH to "今天", Lang.JV to "dina iki", Lang.SU to "ayeuna"
        ),
        "tomorrow" to mapOf(
            Lang.ID to "besok", Lang.JA to "ashita", Lang.AR to "غدا",
            Lang.ES to "mañana", Lang.FR to "demain", Lang.DE to "morgen",
            Lang.KO to "내일", Lang.ZH to "明天", Lang.JV to "sesuk", Lang.SU to "isukan"
        ),
        "now" to mapOf(
            Lang.ID to "sekarang", Lang.JA to "ima", Lang.AR to "الآن",
            Lang.ES to "ahora", Lang.FR to "maintenant", Lang.DE to "jetzt",
            Lang.KO to "지금", Lang.ZH to "现在", Lang.JV to "saiki", Lang.SU to "ayeuna"
        ),
        "work" to mapOf(
            Lang.ID to "kerja", Lang.JA to "shigoto", Lang.AR to "عمل",
            Lang.ES to "trabajo", Lang.FR to "travail", Lang.DE to "arbeit",
            Lang.KO to "일", Lang.ZH to "工作", Lang.JV to "nyambut gawe", Lang.SU to "gawe"
        ),
        "water" to mapOf(
            Lang.ID to "air", Lang.JA to "mizu", Lang.AR to "ماء",
            Lang.ES to "agua", Lang.FR to "eau", Lang.DE to "wasser",
            Lang.KO to "물", Lang.ZH to "水", Lang.JV to "banyu", Lang.SU to "cai"
        ),
        "food" to mapOf(
            Lang.ID to "makanan", Lang.JA to "tabemono", Lang.AR to "طعام",
            Lang.ES to "comida", Lang.FR to "nourriture", Lang.DE to "essen",
            Lang.KO to "음식", Lang.ZH to "食物", Lang.JV to "panganan", Lang.SU to "dahareun"
        ),
        "money" to mapOf(
            Lang.ID to "uang", Lang.JA to "okane", Lang.AR to "مال",
            Lang.ES to "dinero", Lang.FR to "argent", Lang.DE to "geld",
            Lang.KO to "돈", Lang.ZH to "钱", Lang.JV to "dhuwit", Lang.SU to "duit"
        ),
        "see you" to mapOf(
            Lang.ID to "sampai jumpa", Lang.JA to "mata ne", Lang.AR to "إلى اللقاء",
            Lang.ES to "hasta luego", Lang.FR to "à bientôt", Lang.DE to "bis bald",
            Lang.KO to "또 봐요", Lang.ZH to "再见", Lang.JV to "ketemu maneh", Lang.SU to "dugi ka pendak deui"
        ),
        "good afternoon" to mapOf(
            Lang.ID to "selamat siang", Lang.JA to "konnichiwa", Lang.AR to "مساء الخير",
            Lang.ES to "buenas tardes", Lang.FR to "bon après-midi", Lang.DE to "guten Tag",
            Lang.KO to "좋은 오후", Lang.ZH to "下午好", Lang.JV to "sugeng siang", Lang.SU to "wilujeng siang"
        ),
        "good evening" to mapOf(
            Lang.ID to "selamat sore", Lang.JA to "konbanwa (こんばんは)", Lang.AR to "مساء الخير",
            Lang.ES to "buenas tardes", Lang.FR to "bonsoir", Lang.DE to "guten Abend",
            Lang.KO to "좋은 저녁", Lang.ZH to "晚上好", Lang.JV to "sugeng sonten", Lang.SU to "wilujeng sonten"
        ),
        "how much" to mapOf(
            Lang.ID to "berapa harganya", Lang.JA to "ikura desu ka", Lang.AR to "كم السعر",
            Lang.ES to "cuánto cuesta", Lang.FR to "combien", Lang.DE to "wie viel",
            Lang.KO to "얼마예요", Lang.ZH to "多少钱", Lang.JV to "piro regane", Lang.SU to "sabaraha hargana"
        ),
        "i understand" to mapOf(
            Lang.ID to "saya mengerti", Lang.JA to "wakarimashita", Lang.AR to "أنا أفهم",
            Lang.ES to "entiendo", Lang.FR to "je comprends", Lang.DE to "ich verstehe",
            Lang.KO to "이해했어요", Lang.ZH to "我明白了", Lang.JV to "aku ngerti", Lang.SU to "abdi ngartos"
        ),
        "don't know" to mapOf(
            Lang.ID to "tidak tahu", Lang.JA to "shiranai", Lang.AR to "لا أعرف",
            Lang.ES to "no sé", Lang.FR to "je ne sais pas", Lang.DE to "ich weiß nicht",
            Lang.KO to "모르겠어요", Lang.ZH to "不知道", Lang.JV to "ora ngerti", Lang.SU to "teu terang"
        ),
        "happy" to mapOf(
            Lang.ID to "senang", Lang.JA to "ureshii", Lang.AR to "سعيد",
            Lang.ES to "feliz", Lang.FR to "heureux", Lang.DE to "glücklich",
            Lang.KO to "행복해요", Lang.ZH to "开心", Lang.JV to "seneng", Lang.SU to "bungah"
        ),
        "sad" to mapOf(
            Lang.ID to "sedih", Lang.JA to "kanashii", Lang.AR to "حزين",
            Lang.ES to "triste", Lang.FR to "triste", Lang.DE to "traurig",
            Lang.KO to "슬퍼요", Lang.ZH to "难过", Lang.JV to "sedhih", Lang.SU to "sedih"
        ),
        "tired" to mapOf(
            Lang.ID to "capek", Lang.JA to "tsukareta", Lang.AR to "متعب",
            Lang.ES to "cansado", Lang.FR to "fatigué", Lang.DE to "müde",
            Lang.KO to "피곤해요", Lang.ZH to "累了", Lang.JV to "kesel", Lang.SU to "cape"
        ),
        "hungry" to mapOf(
            Lang.ID to "lapar", Lang.JA to "onaka suita", Lang.AR to "جائع",
            Lang.ES to "hambre", Lang.FR to "faim", Lang.DE to "hungrig",
            Lang.KO to "배고파요", Lang.ZH to "饿了", Lang.JV to "luwe", Lang.SU to "lapar"
        ),
        "nice" to mapOf(
            Lang.ID to "bagus", Lang.JA to "suteki", Lang.AR to "جميل",
            Lang.ES to "genial", Lang.FR to "super", Lang.DE to "schön",
            Lang.KO to "멋져요", Lang.ZH to "不错", Lang.JV to "apik", Lang.SU to "alus"
        ),
        "cool" to mapOf(
            Lang.ID to "keren", Lang.JA to "kakkoii", Lang.AR to "رائع",
            Lang.ES to "genial", Lang.FR to "cool", Lang.DE to "cool",
            Lang.KO to "멋있다", Lang.ZH to "酷", Lang.JV to "keren", Lang.SU to "keren"
        ),
        "fast" to mapOf(
            Lang.ID to "cepat", Lang.JA to "hayai", Lang.AR to "سريع",
            Lang.ES to "rápido", Lang.FR to "rapide", Lang.DE to "schnell",
            Lang.KO to "빨리", Lang.ZH to "快", Lang.JV to "cepet", Lang.SU to "gancang"
        ),
        "slow" to mapOf(
            Lang.ID to "lambat", Lang.JA to "osoi", Lang.AR to "بطيء",
            Lang.ES to "lento", Lang.FR to "lent", Lang.DE to "langsam",
            Lang.KO to "천천히", Lang.ZH to "慢", Lang.JV to "alon", Lang.SU to "laun"
        ),
        "beautiful" to mapOf(
            Lang.ID to "cantik", Lang.JA to "kirei", Lang.AR to "جميلة",
            Lang.ES to "hermosa", Lang.FR to "belle", Lang.DE to "schön",
            Lang.KO to "예쁘다", Lang.ZH to "漂亮", Lang.JV to "ayu", Lang.SU to "geulis"
        ),
        "come" to mapOf(
            Lang.ID to "datang", Lang.JA to "kuru", Lang.AR to "تعال",
            Lang.ES to "venir", Lang.FR to "venir", Lang.DE to "kommen",
            Lang.KO to "오다", Lang.ZH to "来", Lang.JV to "teko", Lang.SU to "dongkap"
        ),
        "see" to mapOf(
            Lang.ID to "lihat", Lang.JA to "miru", Lang.AR to "انظر",
            Lang.ES to "ver", Lang.FR to "voir", Lang.DE to "sehen",
            Lang.KO to "보다", Lang.ZH to "看", Lang.JV to "ndelok", Lang.SU to "ningali"
        ),
        "read" to mapOf(
            Lang.ID to "baca", Lang.JA to "yomu", Lang.AR to "اقرأ",
            Lang.ES to "leer", Lang.FR to "lire", Lang.DE to "lesen",
            Lang.KO to "읽다", Lang.ZH to "读", Lang.JV to "moco", Lang.SU to "maca"
        ),
        "write" to mapOf(
            Lang.ID to "tulis", Lang.JA to "kaku", Lang.AR to "اكتب",
            Lang.ES to "escribir", Lang.FR to "écrire", Lang.DE to "schreiben",
            Lang.KO to "쓰다", Lang.ZH to "写", Lang.JV to "nulis", Lang.SU to "nulis"
        ),
        "buy" to mapOf(
            Lang.ID to "beli", Lang.JA to "kau", Lang.AR to "اشتري",
            Lang.ES to "comprar", Lang.FR to "acheter", Lang.DE to "kaufen",
            Lang.KO to "사다", Lang.ZH to "买", Lang.JV to "tuku", Lang.SU to "meuli"
        ),
        "and" to mapOf(
            Lang.ID to "dan", Lang.JA to "to", Lang.AR to "و",
            Lang.ES to "y", Lang.FR to "et", Lang.DE to "und",
            Lang.KO to "그리고", Lang.ZH to "和", Lang.JV to "lan", Lang.SU to "sareng"
        ),
        "or" to mapOf(
            Lang.ID to "atau", Lang.JA to "matawa", Lang.AR to "أو",
            Lang.ES to "o", Lang.FR to "ou", Lang.DE to "oder",
            Lang.KO to "또는", Lang.ZH to "或", Lang.JV to "utawa", Lang.SU to "atanapi"
        ),
        "but" to mapOf(
            Lang.ID to "tapi", Lang.JA to "demo", Lang.AR to "لكن",
            Lang.ES to "pero", Lang.FR to "mais", Lang.DE to "aber",
            Lang.KO to "하지만", Lang.ZH to "但是", Lang.JV to "nanging", Lang.SU to "tapi"
        ),
        "because" to mapOf(
            Lang.ID to "karena", Lang.JA to "nazena", Lang.AR to "لأن",
            Lang.ES to "porque", Lang.FR to "parce que", Lang.DE to "weil",
            Lang.KO to "왜냐하면", Lang.ZH to "因为", Lang.JV to "amarga", Lang.SU to "sabab"
        )
    )

    // Reverse lookup: any word/phrase -> canonical English key
    private val reverseToEnglish: Map<String, String> by lazy {
        val map = HashMap<String, String>(lexicon.size * 6)
        for ((enKey, translations) in lexicon) {
            map[enKey] = enKey
            for ((_, translated) in translations) {
                val clean = translated.substringBefore(" (").lowercase()
                map.putIfAbsent(clean, enKey)
            }
        }
        // Common Indonesian & colloquial aliases
        map["aku"] = "i"
        map["makasih"] = "thank you"
        map["nggak"] = "no"
        map["gak"] = "no"
        map["iya"] = "yes"
        map["hai"] = "hello"
        map["bagus"] = "good"
        map["keren"] = "good"
        map["cepet"] = "now"
        map["dimana"] = "where"
        map["di mana"] = "where"
        map["mengapa"] = "why"
        map["bantuan"] = "help"
        map["selamat"] = "hello"
        map
    }

    fun targetLanguages(): List<Lang> = Lang.values().filter { it != Lang.AUTO }

    fun translate(input: String, source: Lang, target: Lang): String {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return ""
        val effectiveTarget = if (target == Lang.AUTO) Lang.EN else target
        val lower = trimmed.lowercase()

        // 1. Direct full-phrase match
        val directEn = reverseToEnglish[lower]
        if (directEn != null) {
            if (effectiveTarget == Lang.EN) return directEn
            lexicon[directEn]?.get(effectiveTarget)?.let { return it }
        }

        // 2. Bigram + word-by-word translation
        val words = trimmed.split(Regex("\\s+"))
        val out = ArrayList<String>(words.size)
        var i = 0
        while (i < words.size) {
            if (i + 1 < words.size) {
                val bigram = "${words[i].lowercase()} ${words[i + 1].lowercase()}"
                val biEn = reverseToEnglish[bigram]
                if (biEn != null) {
                    val biTrans = if (effectiveTarget == Lang.EN) biEn else lexicon[biEn]?.get(effectiveTarget) ?: biEn
                    out.add(biTrans)
                    i += 2
                    continue
                }
            }
            val token = words[i]
            val clean = token.trimEnd('.', ',', '!', '?', ';', ':')
            val suffix = token.substring(clean.length)
            val enWord = reverseToEnglish[clean.lowercase()]
            val translated = if (enWord != null) {
                if (effectiveTarget == Lang.EN) enWord else lexicon[enWord]?.get(effectiveTarget) ?: clean
            } else {
                clean
            }
            out.add(translated + suffix)
            i++
        }
        return out.joinToString(" ")
    }
}
