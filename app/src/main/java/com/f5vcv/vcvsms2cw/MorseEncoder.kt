

package com.f5vcv.vcvsms2cw

object MorseEncoder {
    private val morseMap = mapOf(
        'A' to ".-",    'B' to "-...",  'C' to "-.-.",  'D' to "-..",
        'E' to ".",     'F' to "..-.",  'G' to "--.",   'H' to "....",
        'I' to "..",    'J' to ".---",  'K' to "-.-",   'L' to ".-..",
        'M' to "--",    'N' to "-.",    'O' to "---",   'P' to ".--.",
        'Q' to "--.-",  'R' to ".-.",   'S' to "...",   'T' to "-",
        'U' to "..-",   'V' to "...-",  'W' to ".--",   'X' to "-..-",
        'Y' to "-.--",  'Z' to "--..",
        '0' to "-----", '1' to ".----", '2' to "..---", '3' to "...--",
        '4' to "....-", '5' to ".....", '6' to "-....", '7' to "--...",
        '8' to "---..", '9' to "----.",
        '.' to ".-.-.-", ',' to "--..--", '?' to "..--..", '\'' to ".----.",
        '!' to "-.-.--", '/' to "-..-.", '(' to "-.--.", ')' to "-.--.-",
        '&' to ".-...", ':' to "---...", ';' to "-.-.-.", '=' to "-...-",
        '+' to ".-.-.", '-' to "-....-", '_' to "..--.-", '"' to ".-..-.",
        '$' to "...-..-", '@' to ".--.-.", ' ' to "/"
    )

    fun encode(text: String): String {
        return text.uppercase().mapNotNull { char ->
            morseMap[char] ?: morseMap[normalize(char)]
        }.joinToString(" ")
    }

    private fun normalize(char: Char): Char {
        return when (char) {
            'À', 'Á', 'Â', 'Ã', 'Ä', 'Å', 'Ā' -> 'A'
            'Ç' -> 'C'
            'È', 'É', 'Ê', 'Ë' -> 'E'
            'Ì', 'Í', 'Î', 'Ï' -> 'I'
            'Ñ' -> 'N'
            'Ò', 'Ó', 'Ô', 'Õ', 'Ö' -> 'O'
            'Ù', 'Ú', 'Û', 'Ü' -> 'U'
            'Ý', 'Ÿ' -> 'Y'
            else -> char
        }
    }
}
