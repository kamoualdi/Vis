package com.vis.morsetorche.morse

enum class MorseLanguage(val label: String) {
    AUTO("Auto"),
    FRENCH("Français"),
    ARABIC("العربية")
}

data class MorseToken(
    val sourceChar: Char,
    val morse: String,
    val isWordSeparator: Boolean = false
)

data class MorseEncodeResult(
    val detectedLanguage: MorseLanguage,
    val tokens: List<MorseToken>,
    val morseString: String,
    val prettyMorseString: String
)

object MorseCodec {

    val frenchMorseMap: Map<Char, String> = mapOf(
        'A' to ".-",
        'B' to "-...",
        'C' to "-.-.",
        'D' to "-..",
        'E' to ".",
        'F' to "..-.",
        'G' to "--.",
        'H' to "....",
        'I' to "..",
        'J' to ".---",
        'K' to "-.-",
        'L' to ".-..",
        'M' to "--",
        'N' to "-.",
        'O' to "---",
        'P' to ".--.",
        'Q' to "--.-",
        'R' to ".-.",
        'S' to "...",
        'T' to "-",
        'U' to "..-",
        'V' to "...-",
        'W' to ".--",
        'X' to "-..-",
        'Y' to "-.--",
        'Z' to "--..",
        '0' to "-----",
        '1' to ".----",
        '2' to "..---",
        '3' to "...--",
        '4' to "....-",
        '5' to ".....",
        '6' to "-....",
        '7' to "--...",
        '8' to "---..",
        '9' to "----.",
        '.' to ".-.-.-",
        ',' to "--..--",
        '?' to "..--..",
        '\'' to ".----.",
        '!' to "-.-.--",
        '/' to "-..-.",
        '(' to "-.--.",
        ')' to "-.--.-",
        '&' to ".-...",
        ':' to "---...",
        ';' to "-.-.-.",
        '=' to "-...-",
        '+' to ".-.-.",
        '-' to "-....-",
        '_' to "..--.-",
        '"' to ".-..-.",
        '$' to "...-..-",
        '@' to ".--.-."
    )

    val arabicMorseMap: Map<Char, String> = linkedMapOf(
        'ا' to ".-",
        'ب' to "-...",
        'ت' to "-",
        'ث' to "-.-.",
        'ج' to ".---",
        'ح' to "....",
        'خ' to "---",
        'د' to "-..",
        'ذ' to "--..",
        'ر' to ".-.",
        'ز' to "---.",
        'س' to "...",
        'ش' to "----",
        'ص' to "-..-",
        'ض' to "...-",
        'ط' to "..-",
        'ظ' to "-.--",
        'ع' to ".-.-",
        'غ' to "--.",
        'ف' to "..-.",
        'ق' to "--.-",
        'ك' to "-.-",
        'ل' to ".-..",
        'م' to "--",
        'ن' to "-.",
        'ه' to "..-..",
        'و' to ".--",
        'ي' to "..",
        'ء' to ".",
        '0' to "-----",
        '1' to ".----",
        '2' to "..---",
        '3' to "...--",
        '4' to "....-",
        '5' to ".....",
        '6' to "-....",
        '7' to "--...",
        '8' to "---..",
        '9' to "----.",
        '.' to ".-.-.-",
        ',' to "--..--",
        '؟' to "..--..",
        '?' to "..--..",
        '،' to "--..--",
        '؛' to "-.-.-.",
        '!' to "-.-.--",
        '-' to "-....-"
    )

    private val reverseFrenchMap: Map<String, Char> =
        frenchMorseMap.entries.associate { (k, v) -> v to k }

    private val reverseArabicMap: Map<String, Char> =
        arabicMorseMap.entries.associate { (k, v) -> v to k }

    private val frenchAccentReplacements: Map<Char, String> = mapOf(
        'À' to "A", 'Á' to "A", 'Â' to "A", 'Ã' to "A", 'Ä' to "A", 'Å' to "A",
        'Æ' to "AE",
        'Ç' to "C",
        'È' to "E", 'É' to "E", 'Ê' to "E", 'Ë' to "E",
        'Ì' to "I", 'Í' to "I", 'Î' to "I", 'Ï' to "I",
        'Ñ' to "N",
        'Ò' to "O", 'Ó' to "O", 'Ô' to "O", 'Õ' to "O", 'Ö' to "O",
        'Œ' to "OE",
        'Ù' to "U", 'Ú' to "U", 'Û' to "U", 'Ü' to "U",
        'Ý' to "Y", 'Ÿ' to "Y",
        '’' to "'"
    )

    private val arabicVariants: Map<Char, Char> = mapOf(
        'أ' to 'ا', 'إ' to 'ا', 'آ' to 'ا', 'ٱ' to 'ا', 'ى' to 'ا',
        'ة' to 'ه',
        'ؤ' to 'و',
        'ئ' to 'ي',
        '٠' to '0', '١' to '1', '٢' to '2', '٣' to '3', '٤' to '4',
        '٥' to '5', '٦' to '6', '٧' to '7', '٨' to '8', '٩' to '9'
    )

    fun detectLanguage(text: String): MorseLanguage {
        var arabicCount = 0
        var latinCount = 0
        for (ch in text) {
            when {
                ch in '\u0600'..'\u06FF' || ch in '\u0750'..'\u077F' -> arabicCount++
                ch in 'A'..'Z' || ch in 'a'..'z' || frenchAccentReplacements.containsKey(ch.uppercaseChar()) -> latinCount++
            }
        }
        return if (arabicCount > latinCount) MorseLanguage.ARABIC else MorseLanguage.FRENCH
    }

    private fun isArabicDiacriticOrTatweel(ch: Char): Boolean {
        return ch in '\u064B'..'\u065F' || ch == '\u0670' || ch == '\u0640'
    }

    fun encode(text: String, language: MorseLanguage = MorseLanguage.AUTO): MorseEncodeResult {
        val resolvedLang = if (language == MorseLanguage.AUTO) detectLanguage(text) else language
        val tokens = mutableListOf<MorseToken>()
        var pendingSpace = false

        for (rawChar in text.trim()) {
            if (rawChar.isWhitespace()) {
                if (tokens.isNotEmpty()) {
                    pendingSpace = true
                }
                continue
            }

            if (isArabicDiacriticOrTatweel(rawChar)) continue

            val mappedTokens = encodeSingleChar(rawChar, resolvedLang)
            if (mappedTokens.isNotEmpty()) {
                if (pendingSpace) {
                    tokens.add(MorseToken(sourceChar = ' ', morse = "/", isWordSeparator = true))
                    pendingSpace = false
                }
                tokens.addAll(mappedTokens)
            }
        }

        val morseString = tokens.joinToString(" ") { it.morse }
        val prettyMorseString = morseString.replace('.', '•').replace('-', '−')

        return MorseEncodeResult(
            detectedLanguage = resolvedLang,
            tokens = tokens,
            morseString = morseString,
            prettyMorseString = prettyMorseString
        )
    }

    private fun encodeSingleChar(rawChar: Char, primaryLang: MorseLanguage): List<MorseToken> {
        val isArabicChar = rawChar in '\u0600'..'\u06FF' || rawChar in '\u0750'..'\u077F'
        if (primaryLang == MorseLanguage.ARABIC || isArabicChar) {
            val normalizedArabic = arabicVariants[rawChar] ?: rawChar
            arabicMorseMap[normalizedArabic]?.let {
                return listOf(MorseToken(sourceChar = rawChar, morse = it))
            }
        }

        val upper = rawChar.uppercaseChar()
        val replacement = frenchAccentReplacements[upper]
        if (replacement != null) {
            return replacement.mapNotNull { ch ->
                frenchMorseMap[ch]?.let { MorseToken(sourceChar = rawChar, morse = it) }
            }
        }

        frenchMorseMap[upper]?.let {
            return listOf(MorseToken(sourceChar = rawChar, morse = it))
        }

        // Fallback to Arabic map if French map didn't match
        val normalizedArabic = arabicVariants[rawChar] ?: rawChar
        arabicMorseMap[normalizedArabic]?.let {
            return listOf(MorseToken(sourceChar = rawChar, morse = it))
        }

        return emptyList()
    }

    fun decode(morseInput: String, targetLanguage: MorseLanguage = MorseLanguage.FRENCH): String {
        val normalized = morseInput
            .replace('•', '.')
            .replace('·', '.')
            .replace('−', '-')
            .replace('–', '-')
            .replace('—', '-')
            .trim()

        if (normalized.isEmpty()) return ""

        val reverseMap = if (targetLanguage == MorseLanguage.ARABIC) {
            reverseArabicMap
        } else {
            reverseFrenchMap
        }

        val words = normalized.split(Regex("\\s*/\\s*|\\s{3,}"))
        return words.joinToString(" ") { word ->
            word.trim()
                .split(Regex("\\s+"))
                .filter { it.isNotEmpty() }
                .map { code -> reverseMap[code] ?: '?' }
                .joinToString("")
        }
    }
}
