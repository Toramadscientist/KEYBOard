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
