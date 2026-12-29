package com.example.languagebridge.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class ConversationHistoryStore(context: Context) {

    private val preferences = context.applicationContext
        .getSharedPreferences("hayrus_history", Context.MODE_PRIVATE)

    fun load(): List<ConversationTurn> {
        val json = preferences.getString(KEY_HISTORY, null)
            ?: return emptyList()

        return runCatching {
            val array = JSONArray(json)

            buildList {
                for (i in 0 until array.length()) {
                    val item = array.getJSONObject(i)

                    val russianText = item.getString("ru")
                    val armenianText = item.getString("hy")

                    add(
                        ConversationTurn(
                            russianText = russianText,
                            armenianText = armenianText,
                            armenianTranscription =
                                ArmenianTransliterator.transliterate(
                                    armenianText
                                )
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun save(conversation: List<ConversationTurn>) {
        val array = JSONArray()

        conversation.takeLast(MAX_MESSAGES).forEach { turn ->
            array.put(
                JSONObject().apply {
                    put("ru", turn.russianText)
                    put("hy", turn.armenianText)
                }
            )
        }

        preferences.edit()
            .putString(KEY_HISTORY, array.toString())
            .apply()
    }

    fun clear() {
        preferences.edit()
            .remove(KEY_HISTORY)
            .apply()
    }

    companion object {
        private const val KEY_HISTORY = "conversation"
        private const val MAX_MESSAGES = 100
    }
}