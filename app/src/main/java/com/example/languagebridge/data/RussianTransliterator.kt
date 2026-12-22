package com.example.languagebridge.data

object RussianTransliterator {

    private const val VOWELS = "аеёиоуыэюя"

    private val wordRegex = Regex("[а-яА-ЯёЁ]+")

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

    private fun transliterateWord(word: String): String {
        val lower = word.lowercase()

        val result = buildString {
            lower.forEachIndexed { index, current ->
                val previous = lower.getOrNull(index - 1)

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