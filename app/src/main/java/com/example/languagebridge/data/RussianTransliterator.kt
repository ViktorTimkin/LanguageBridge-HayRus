package com.example.languagebridge.data

object RussianTransliterator {

    private const val VOWELS = "аеёиоуыэюя"
    private const val VOICELESS = "пфктшсхцчщ"
    private const val VOICED = "бгджз"

    private val wordRegex = Regex("[а-яА-ЯёЁ]+")

    private val devoicingMap = mapOf(
        'б' to 'п',
        'в' to 'ф',
        'г' to 'к',
        'д' to 'т',
        'ж' to 'ш',
        'з' to 'с'
    )

    private val voicingMap = devoicingMap.entries
        .associate { (key, value) -> value to key }

    private val prepositions = setOf(
        "в", "без", "из", "под", "над", "об", "перед"
    )

    private val exceptions = mapOf(
        "что" to "што",
        "чтобы" to "штобы",
        "конечно" to "канешна",
        "скучно" to "скушна",
        "сегодня" to "сиводня",
        "здравствуйте" to "здраствуйте",
        "пожалуйста" to "пажалуста",
        "спасибо" to "спасиба",
        "хорошо" to "харашо",
        "пока" to "пака",
        "его" to "йиво",
        "кого" to "каво",
        "чего" to "чиво",
        "лёгкий" to "лёхкий",
        "мягкий" to "мяхкий"
    )

    private val letterMap = mapOf(
        'а' to "ա",
        'б' to "բ",
        'в' to "վ",
        'г' to "գ",
        'д' to "դ",
        'е' to "ե",
        'ё' to "յո",
        'ж' to "ժ",
        'з' to "զ",
        'и' to "ի",
        'й' to "յ",
        'к' to "կ",
        'л' to "լ",
        'м' to "մ",
        'н' to "ն",
        'о' to "ո",
        'п' to "պ",
        'р' to "ր",
        'с' to "ս",
        'т' to "տ",
        'у' to "ու",
        'ф' to "ֆ",
        'х' to "խ",
        'ц' to "ց",
        'ч' to "չ",
        'ш' to "շ",
        'щ' to "շշ",
        'ъ' to "",
        'ы' to "ը",
        'ь' to "",
        'э' to "է",
        'ю' to "յու",
        'я' to "յա"
    )

    fun transliterate(text: String): String {
        return wordRegex.replace(text) { match ->
            transliterateWord(match.value)
        }
    }

    private fun normalizePronunciation(word: String): String {
        val letters = word.toCharArray()

        for (index in letters.lastIndex downTo 0) {
            val current = letters[index]

            val next = when (val following =
                letters.getOrNull(index + 1)) {

                'ь', 'ъ' -> letters.getOrNull(index + 2)
                else -> following
            }

            letters[index] = when {
                next == null &&
                        word.length > 1 &&
                        word !in prepositions ->
                    devoicingMap[current] ?: current

                next != null && next in VOICELESS ->
                    devoicingMap[current] ?: current

                next != null && next in VOICED ->
                    voicingMap[current] ?: current

                else -> current
            }
        }

        return letters.concatToString()
    }

    private fun transliterateWord(word: String): String {
        val lower = word.lowercase()

        val pronunciation = normalizePronunciation(
            exceptions[lower] ?: lower
        )

        val result = buildString {
            pronunciation.forEachIndexed { index, current ->
                val previous = pronunciation.getOrNull(index - 1)

                val sound = when (current) {
                    'о' -> if (index == 0) "օ" else "ո"

                    'е' -> {
                        if (
                            previous != null &&
                            (previous in VOWELS ||
                                    previous == 'ъ' ||
                                    previous == 'ь')
                        ) {
                            "յե"
                        } else {
                            "ե"
                        }
                    }

                    else -> letterMap[current]
                        ?: current.toString()
                }

                append(sound)
            }
        }

        return when {
            word.all { it.isUpperCase() } ->
                result.uppercase()

            word.first().isUpperCase() ->
                result.replaceFirstChar {
                    it.uppercaseChar()
                }

            else -> result
        }
    }
}