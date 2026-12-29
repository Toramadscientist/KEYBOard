package com.keyboard.app

/**
 * Open-source Unicode Latin diacritics & secondary character popup table.
 * When a key is long-pressed, the first item is its primary hint (e.g., 1-0 on top row),
 * followed by Latin diacritic variants.
 */
object KeyPopupData {

    private val variantsMap: Map<String, List<String>> = mapOf(
        // Top row (digits 1-0 + Latin diacritics)
        "q" to listOf("1", "q"),
        "w" to listOf("2", "ŵ", "ẃ", "ẁ", "ẅ"),
        "e" to listOf("3", "é", "è", "ê", "ë", "ē", "ė", "ę", "ě"),
        "r" to listOf("4", "ŕ", "ř", "ŗ"),
        "t" to listOf("5", "ŧ", "þ", "ț", "ť"),
        "y" to listOf("6", "ý", "ÿ", "ŷ"),
        "u" to listOf("7", "ú", "ù", "û", "ü", "ū", "ů", "ű", "ų"),
        "i" to listOf("8", "í", "ì", "î", "ï", "ī", "į", "ı"),
        "o" to listOf("9", "ó", "ò", "ô", "ö", "õ", "ø", "œ", "ō", "ő"),
        "p" to listOf("0", "p"),

        // Middle row
        "a" to listOf("á", "à", "â", "ä", "ã", "å", "æ", "ā", "ą", "ă"),
        "s" to listOf("ß", "ś", "š", "ş", "ŝ", "ș"),
        "d" to listOf("ð", "ď", "đ"),
        "g" to listOf("ğ", "ĝ", "ġ", "ģ"),
        "h" to listOf("ĥ", "ħ"),
        "j" to listOf("ĵ"),
        "k" to listOf("ķ"),
        "l" to listOf("ł", "ĺ", "ľ", "ļ"),

        // Bottom letter row
        "z" to listOf("ž", "ź", "ż"),
        "c" to listOf("ç", "ć", "č", "ĉ"),
        "n" to listOf("ñ", "ń", "ň", "ņ"),

        // Punctuation
        "," to listOf(",", ";", ":", "(", ")"),
        "." to listOf(".", "!", "?", "…", "-", "_", "@", "#")
    )

    fun getVariants(keyLabel: String, uppercase: Boolean): List<String> {
        val list = variantsMap[keyLabel.lowercase()] ?: return emptyList()
        if (!uppercase) return list
        return list.map { item ->
            if (item.length == 1 && item[0].isLetter()) item.uppercase() else item
        }
    }
}
