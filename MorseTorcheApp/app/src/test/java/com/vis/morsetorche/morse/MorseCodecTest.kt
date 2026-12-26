package com.vis.morsetorche.morse

import org.junit.Assert.assertEquals
import org.junit.Test

class MorseCodecTest {

    @Test
    fun encodeFrenchSos() {
        val result = MorseCodec.encode("SOS", MorseLanguage.FRENCH)
        assertEquals("... --- ...", result.morseString)
    }

    @Test
    fun encodeFrenchWithAccentsAndSpaces() {
        val result = MorseCodec.encode("Café à Paris", MorseLanguage.AUTO)
        assertEquals(MorseLanguage.FRENCH, result.detectedLanguage)
        // C(-.-.) A(.-) F(..-.) E(.) / A(.-) / P(.--.) A(.-) R(.-.) I(..) S(...)
        assertEquals("-.-. .- ..-. . / .- / .--. .- .-. .. ...", result.morseString)
    }

    @Test
    fun encodeArabicGreeting() {
        val result = MorseCodec.encode("مرحبا", MorseLanguage.AUTO)
        assertEquals(MorseLanguage.ARABIC, result.detectedLanguage)
        // م(--) ر(.-.) ح(....) ب(-...) ا(.-)
        assertEquals("-- .-. .... -... .-", result.morseString)
    }

    @Test
    fun encodeArabicWithDiacriticsAndVariants() {
        val result = MorseCodec.encode("أَهْلاً", MorseLanguage.ARABIC)
        // أ->ا(.-) ه(..-..) ل(.-..) ا(.-)
        assertEquals(".- ..-.. .-.. .-", result.morseString)
    }

    @Test
    fun decodeFrenchMorse() {
        val decoded = MorseCodec.decode("... --- ... / -... --- -. .--- --- ..- .-.", MorseLanguage.FRENCH)
        assertEquals("SOS BONJOUR", decoded)
    }

    @Test
    fun decodeArabicMorse() {
        val decoded = MorseCodec.decode("-- .-. .... -... .-", MorseLanguage.ARABIC)
        assertEquals("مرحبا", decoded)
    }
}
