package com.eyadmkv.mawja.core.model

/**
 * The folding Arabic search needs (PRD F3): a name typed with a plain alef has to find a station
 * published with a hamza, and the other way round.
 *
 * It folds the letters people type interchangeably, drops the diacritics and the tatweel, and
 * normalises the Arabic-Indic digits to Western ones, because a station published as "٩٠٩٠" and
 * typed as "9090" is the same station to a listener.
 */
object ArabicText {

    private val DIACRITICS = "\u0610\u0611\u0612\u0613\u0614\u0615\u0616\u0617\u0618\u0619\u061A\u064B\u064C\u064D\u064E\u064F\u0650\u0651\u0652\u0653\u0654\u0655\u0656\u0657\u0658\u0670\u06D6\u06D7\u06D8\u06D9\u06DA\u06DB\u06DC\u06DF\u06E0\u06E1\u06E2\u06E3\u06E4\u06E7\u06E8\u06EA\u06EB\u06EC\u06ED"

    fun normalize(text: String): String = buildString(text.length) {
        text.forEach { char ->
            when {
                char in DIACRITICS -> Unit
                char == '\u0640' -> Unit // tatweel
                char == '\u0623' || char == '\u0625' || char == '\u0622' || char == '\u0671' -> append('\u0627')
                char == '\u0649' -> append('\u064A')
                char == '\u0629' -> append('\u0647')
                char in '\u0660'..'\u0669' -> append('0' + (char - '\u0660'))
                char in '\u06F0'..'\u06F9' -> append('0' + (char - '\u06F0'))
                else -> append(char)
            }
        }
    }.lowercase()

    /** True when [query] appears in [text] once both are folded. */
    fun matches(text: String, query: String): Boolean =
        normalize(text).contains(normalize(query).trim())
}
