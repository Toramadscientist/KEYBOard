package com.keyboard.app

/**
 * Lightweight, 100% offline, open-source Indonesian <-> English quick translator
 * and phrasebook. Zero network permissions, zero external dependencies.
 */
object TranslateData {

    enum class Direction(val label: String) {
        ID_TO_EN("ID → EN"),
        EN_TO_ID("EN → ID")
    }

    private val idToEn: Map<String, String> = mapOf(
        // Greetings & Common
        "halo" to "hello", "hai" to "hi", "selamat pagi" to "good morning",
        "selamat siang" to "good afternoon", "selamat sore" to "good evening",
        "selamat malam" to "good night", "terima kasih" to "thank you",
        "makasih" to "thanks", "sama-sama" to "you're welcome",
        "maaf" to "sorry", "permisi" to "excuse me", "tolong" to "please",
        "ya" to "yes", "iya" to "yes", "tidak" to "no", "nggak" to "no", "bukan" to "not",
        "apa kabar" to "how are you", "baik" to "good", "bagus" to "nice",
        "keren" to "cool", "mantap" to "awesome", "oke" to "okay", "siap" to "ready",
        "sampai jumpa" to "see you", "dadah" to "bye", "selamat tinggal" to "goodbye",
        // Pronouns & Question words
        "saya" to "I", "aku" to "I", "kamu" to "you", "anda" to "you",
        "dia" to "he/she", "kami" to "we", "kita" to "we", "mereka" to "they",
        "ini" to "this", "itu" to "that", "sini" to "here", "sana" to "there",
        "apa" to "what", "siapa" to "who", "kapan" to "when", "dimana" to "where",
        "di mana" to "where", "kenapa" to "why", "mengapa" to "why", "bagaimana" to "how",
        "berapa" to "how much", "yang" to "which",
        // Verbs
        "makan" to "eat", "minum" to "drink", "tidur" to "sleep", "bangun" to "wake up",
        "pergi" to "go", "datang" to "come", "pulang" to "go home", "jalan" to "walk",
        "lari" to "run", "duduk" to "sit", "berdiri" to "stand", "lihat" to "see",
        "nonton" to "watch", "dengar" to "hear", "bicara" to "speak", "bilang" to "say",
        "tanya" to "ask", "jawab" to "answer", "tulis" to "write", "baca" to "read",
        "belajar" to "learn", "kerja" to "work", "main" to "play", "beli" to "buy",
        "jual" to "sell", "bayar" to "pay", "cari" to "search", "temu" to "find",
        "buat" to "make", "bikin" to "make", "pakai" to "use", "buka" to "open",
        "tutup" to "close", "mulai" to "start", "selesai" to "finish", "tunggu" to "wait",
        "bantu" to "help", "coba" to "try", "pikir" to "think", "tahu" to "know",
        "mengerti" to "understand", "paham" to "understand", "lupa" to "forget",
        "ingat" to "remember", "suka" to "like", "cinta" to "love", "sayang" to "love",
        "benci" to "hate", "mau" to "want", "ingin" to "want", "butuh" to "need",
        "harus" to "must", "bisa" to "can", "dapat" to "get", "kasih" to "give",
        "beri" to "give", "ambil" to "take", "kirim" to "send", "terima" to "receive",
        "simpan" to "save", "hapus" to "delete", "ubah" to "change", "perbaiki" to "fix",
        // Nouns & Time
        "hari" to "day", "sekarang" to "now", "nanti" to "later", "besok" to "tomorrow",
        "kemarin" to "yesterday", "pagi" to "morning", "siang" to "noon", "malam" to "night",
        "waktu" to "time", "jam" to "hour", "menit" to "minute", "minggu" to "week",
        "bulan" to "month", "tahun" to "year", "rumah" to "home", "sekolah" to "school",
        "kantor" to "office", "kota" to "city", "jalan" to "road", "mobil" to "car",
        "motor" to "motorcycle", "air" to "water", "makanan" to "food", "uang" to "money",
        "teman" to "friend", "keluarga" to "family", "orang" to "person", "anak" to "child",
        "buku" to "book", "telepon" to "phone", "hp" to "phone", "komputer" to "computer",
        "layar" to "screen", "tombol" to "button", "pesan" to "message", "nama" to "name",
        "masalah" to "problem", "solusi" to "solution", "hasil" to "result",
        // Adjectives & Connectors
        "besar" to "big", "kecil" to "small", "panjang" to "long", "pendek" to "short",
        "tinggi" to "tall", "rendah" to "low", "baru" to "new", "lama" to "old",
        "cepat" to "fast", "lambat" to "slow", "mudah" to "easy", "susah" to "hard",
        "sulit" to "difficult", "mahal" to "expensive", "murah" to "cheap",
        "panas" to "hot", "dingin" to "cold", "senang" to "happy", "sedih" to "sad",
        "marah" to "angry", "capek" to "tired", "lelah" to "tired", "lapar" to "hungry",
        "haus" to "thirsty", "sakit" to "sick", "sehat" to "healthy", "aman" to "safe",
        "benar" to "true", "salah" to "wrong", "sama" to "same", "beda" to "different",
        "banyak" to "many", "sedikit" to "few", "semua" to "all", "kosong" to "empty",
        "penuh" to "full", "dan" to "and", "atau" to "or", "tapi" to "but",
        "tetapi" to "but", "karena" to "because", "jika" to "if", "kalau" to "if",
        "untuk" to "for", "dari" to "from", "ke" to "to", "di" to "at", "dengan" to "with",
        "tanpa" to "without", "sudah" to "already", "belum" to "not yet", "sedang" to "currently",
        "akan" to "will", "sangat" to "very", "sekali" to "very", "juga" to "also",
        "lagi" to "again", "masih" to "still", "hanya" to "only", "cuma" to "just"
    )

    private val enToId: Map<String, String> by lazy {
        val reversed = HashMap<String, String>(idToEn.size)
        for ((k, v) in idToEn) {
            reversed.putIfAbsent(v.lowercase(), k)
        }
        reversed["hello"] = "halo"
        reversed["hi"] = "hai"
        reversed["thanks"] = "terima kasih"
        reversed["thank you"] = "terima kasih"
        reversed["sorry"] = "maaf"
        reversed["please"] = "tolong"
        reversed["yes"] = "ya"
        reversed["no"] = "tidak"
        reversed["good"] = "baik"
        reversed["bad"] = "buruk"
        reversed["love"] = "cinta"
        reversed["friend"] = "teman"
        reversed["home"] = "rumah"
        reversed["work"] = "kerja"
        reversed["help"] = "bantu"
        reversed["time"] = "waktu"
        reversed["today"] = "hari ini"
        reversed["tomorrow"] = "besok"
        reversed["yesterday"] = "kemarin"
        reversed["now"] = "sekarang"
        reversed
    }

    val quickPhrasesIdToEn: List<Pair<String, String>> = listOf(
        "Apa kabar?" to "How are you?",
        "Terima kasih" to "Thank you",
        "Maaf" to "I'm sorry",
        "Tolong bantu" to "Please help",
        "Di mana?" to "Where is it?",
        "Berapa harganya?" to "How much is it?",
        "Saya mengerti" to "I understand",
        "Tunggu sebentar" to "Wait a moment",
        "Sampai jumpa" to "See you later",
        "Selamat pagi" to "Good morning"
    )

    val quickPhrasesEnToId: List<Pair<String, String>> = listOf(
        "How are you?" to "Apa kabar?",
        "Thank you" to "Terima kasih",
        "I'm sorry" to "Maaf",
        "Please help" to "Tolong bantu",
        "Where is it?" to "Di mana?",
        "How much?" to "Berapa harganya?",
        "I understand" to "Saya mengerti",
        "Wait a moment" to "Tunggu sebentar",
        "See you later" to "Sampai jumpa",
        "Good morning" to "Selamat pagi"
    )

    fun translate(input: String, direction: Direction): String {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return ""
        val dict = if (direction == Direction.ID_TO_EN) idToEn else enToId
        val lower = trimmed.lowercase()

        // Direct phrase match first
        dict[lower]?.let { return it }

        // Tokenize and translate word-by-word preserving punctuation
        val words = trimmed.split(Regex("\\s+"))
        val result = ArrayList<String>(words.size)
        var i = 0
        while (i < words.size) {
            if (i + 1 < words.size) {
                val bigram = "${words[i].lowercase()} ${words[i + 1].lowercase()}"
                val bigramMatch = dict[bigram]
                if (bigramMatch != null) {
                    result.add(bigramMatch)
                    i += 2
                    continue
                }
            }
            val token = words[i]
            val clean = token.trimEnd('.', ',', '!', '?', ';', ':')
            val suffix = token.substring(clean.length)
            val translated = dict[clean.lowercase()] ?: clean
            result.add(translated + suffix)
            i++
        }
        return result.joinToString(" ")
    }
}
