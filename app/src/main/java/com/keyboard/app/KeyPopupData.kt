package com.keyboard.app

/**
 * Open-source Unicode Latin diacritics, digits, and unique symbol popup table.
 * Long-pressing a key reveals its primary digit/accent plus unique Unicode variants.
 */
object KeyPopupData {

    private val variantsMap: Map<String, List<String>> = mapOf(
        // Top row (digits 1-0 + Latin diacritics + unique symbols)
        "q" to listOf("1", "¹", "①", "q", "♛"),
        "w" to listOf("2", "²", "②", "ŵ", "ẃ", "ẁ", "ẅ"),
        "e" to listOf("3", "³", "③", "é", "è", "ê", "ë", "ē", "€"),
        "r" to listOf("4", "⁴", "④", "ŕ", "ř", "ŗ", "®"),
        "t" to listOf("5", "⁵", "⑤", "ŧ", "þ", "ț", "ť", "™"),
        "y" to listOf("6", "⁶", "⑥", "ý", "ÿ", "ŷ", "¥"),
        "u" to listOf("7", "⁷", "⑦", "ú", "ù", "û", "ü", "ū", "ů"),
        "i" to listOf("8", "⁸", "⑧", "í", "ì", "î", "ï", "ī", "∞"),
        "o" to listOf("9", "⁹", "⑨", "ó", "ò", "ô", "ö", "õ", "ø", "œ", "ō"),
        "p" to listOf("0", "⁰", "⓪", "π", "¶"),

        // Middle row
        "a" to listOf("á", "à", "â", "ä", "ã", "å", "æ", "ā", "@", "★"),
        "s" to listOf("ß", "ś", "š", "ş", "ŝ", "ș", "§", "$", "✦"),
        "d" to listOf("ð", "ď", "đ", "°", "◆"),
        "f" to listOf("ƒ", "✿", "❁"),
        "g" to listOf("ğ", "ĝ", "ġ", "ģ", "✧"),
        "h" to listOf("ĥ", "ħ", "♡", "♥"),
        "j" to listOf("ĵ", "♪", "♫"),
        "k" to listOf("ķ", "✓", "✔"),
        "l" to listOf("ł", "ĺ", "ľ", "ļ", "£", "⚡"),

        // Bottom letter row
        "z" to listOf("ž", "ź", "ż", "💤"),
        "x" to listOf("×", "✕", "✖", "✘"),
        "c" to listOf("ç", "ć", "č", "ĉ", "©", "¢"),
        "v" to listOf("√", "✓", "✔"),
        "b" to listOf("•", "●", "★"),
        "n" to listOf("ñ", "ń", "ň", "ņ", "№"),
        "m" to listOf("µ", "™", "♂"),

        // Digits & Symbols (Numpad / Symbols long-press)
        "1" to listOf("¹", "½", "⅓", "¼", "①", "Ⅰ"),
        "2" to listOf("²", "⅔", "②", "Ⅱ"),
        "3" to listOf("³", "¾", "③", "Ⅲ"),
        "4" to listOf("⁴", "④", "Ⅳ"),
        "5" to listOf("⁵", "⑤", "Ⅴ"),
        "6" to listOf("⁶", "⑥", "Ⅵ"),
        "7" to listOf("⁷", "⑦", "Ⅶ"),
        "8" to listOf("⁸", "∞", "⑧", "Ⅷ"),
        "9" to listOf("⁹", "⑨", "Ⅸ"),
        "0" to listOf("⁰", "°", "∅", "⓪"),
        "*" to listOf("★", "☆", "✦", "✧", "❋", "※"),
        "#" to listOf("№", "♯", "⌘"),
        "+" to listOf("±", "⊕", "†"),
        "-" to listOf("–", "—", "−", "•"),
        "/" to listOf("\\", "÷", "√"),

        // Punctuation
        "," to listOf(",", ";", ":", "(", ")", "«", "»"),
        "." to listOf(".", "!", "?", "…", "-", "_", "@", "#", "★", "♡")
    )

    fun getVariants(keyLabel: String, uppercase: Boolean): List<String> {
        val list = variantsMap[keyLabel.lowercase()] ?: return emptyList()
        if (!uppercase) return list
        return list.map { item ->
            if (item.length == 1 && item[0].isLetter()) item.uppercase() else item
        }
    }
}
