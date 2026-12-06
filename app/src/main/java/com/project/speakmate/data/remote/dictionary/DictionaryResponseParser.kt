package com.project.speakmate.data.remote.dictionary

import android.util.Log
import com.project.speakmate.utils.AppConstant
import com.project.speakmate.utils.extension.defaultEmpty
import java.util.Locale
import javax.inject.Inject
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

class DictionaryResponseParser @Inject constructor() {
    private data class MeaningCandidate(
        val phonetic: String,
        val partOfSpeech: String,
        val exampleSentence: String,
        val definition: String,
        val searchText: String,
        val orderIndex: Int
    )

    companion object {
        private val LINKING_VERBS = setOf(
            "am", "is", "are", "was", "were", "be", "been", "being",
            "i'm", "you're", "we're", "they're", "he's", "she's", "it's",
            "that's", "there's", "here's", "what's",
            "isn't", "aren't", "wasn't", "weren't",
            "look", "looks", "looked", "seem", "seems", "seemed",
            "feel", "feels", "felt", "sound", "sounds", "sounded",
            "appear", "appears", "appeared", "become", "becomes", "became",
            "get", "gets", "got", "stay", "stays", "stayed",
            "remain", "remains", "remained", "taste", "tastes", "tasted",
            "smell", "smells", "smelled"
        )
        private val DEGREE_ADVERBS = setOf(
            "so", "very", "too", "quite", "really", "pretty", "extremely",
            "super", "more", "most", "less", "as", "how", "rather", "fairly"
        )
        private val STRONG_ADJECTIVE_MODIFIERS = setOf(
            "very", "too", "quite", "really", "pretty", "extremely", "super", "rather", "fairly"
        )
        private val DETERMINERS = setOf(
            "a", "an", "the", "this", "that", "these", "those",
            "my", "your", "his", "her", "its", "our", "their",
            "some", "any", "many", "much", "few", "several", "no", "every", "each"
        )
        private val PREPOSITIONS = setOf(
            "in", "on", "at", "from", "by", "with", "for", "of",
            "about", "along", "near", "into", "onto", "around", "over", "under"
        )
        private val MODALS_AND_AUXILIARIES = setOf(
            "can", "could", "will", "would", "shall", "should",
            "may", "might", "must", "do", "does", "did",
            "cant", "can't", "couldnt", "couldn't", "wont", "won't",
            "wouldnt", "wouldn't", "shouldnt", "shouldn't",
            "dont", "don't", "doesnt", "doesn't", "didnt", "didn't"
        )
        private val SUBJECT_PRONOUNS = setOf("i", "you", "we", "they", "he", "she", "it")
        private val OBJECT_PRONOUNS = setOf("me", "you", "him", "her", "it", "us", "them")
        private val CLAUSE_BOUNDARY_WORDS = setOf(
            "and", "or", "but", "so", "yet", "because", "if", "when", "while", "that", "which", "who"
        )
        private val STOPWORDS = setOf(
            "a", "an", "the", "is", "are", "was", "were", "be", "been", "being",
            "to", "of", "in", "on", "at", "for", "with", "by", "from", "and", "or",
            "it", "this", "that", "i", "you", "he", "she", "we", "they", "so", "very"
        )
        private val TOKEN_REGEX = Regex("[a-zA-Z']+")
    }

    fun readEntry(dictJson: String?, word: String = "", sentence: String = ""): DictionaryEntryResponse {
        if (dictJson == null) return DictionaryEntryResponse()

        val candidates = mutableListOf<MeaningCandidate>()
        var fallbackPhonetic = ""

        try {
            val rootArray = JSONArray(dictJson)
            var order = 0
            for (entryIndex in 0 until rootArray.length()) {
                val entry = rootArray.optJSONObject(entryIndex) ?: continue
                val entryPhonetic = extractPhonetic(entry)
                if (fallbackPhonetic.isBlank() && entryPhonetic.isNotBlank()) {
                    fallbackPhonetic = entryPhonetic
                }

                val meaningsArr = entry.optJSONArray("meanings") ?: continue
                for (meaningIndex in 0 until meaningsArr.length()) {
                    val meaningObj = meaningsArr.optJSONObject(meaningIndex) ?: continue
                    val pos = meaningObj.optString("partOfSpeech", "").defaultEmpty()
                    val defs = meaningObj.optJSONArray("definitions")
                    var example = ""
                    var firstDefinition = ""
                    val textBuilder = StringBuilder()

                    if (defs != null) {
                        for (defIndex in 0 until defs.length()) {
                            val defObj = defs.optJSONObject(defIndex) ?: continue
                            val defText = defObj.optString("definition", "").defaultEmpty()
                            val exText = defObj.optString("example", "").defaultEmpty()
                            if (firstDefinition.isBlank() && defText.isNotBlank()) {
                                firstDefinition = defText
                            }
                            if (example.isBlank() && exText.isNotBlank()) {
                                example = exText
                            }
                            if (defText.isNotBlank()) textBuilder.append(' ').append(defText)
                            if (exText.isNotBlank()) textBuilder.append(' ').append(exText)
                        }
                    }

                    val synonyms = meaningObj.optJSONArray("synonyms")
                    if (synonyms != null) {
                        for (synIndex in 0 until synonyms.length()) {
                            val syn = synonyms.optString(synIndex, "").defaultEmpty()
                            if (syn.isNotBlank()) textBuilder.append(' ').append(syn)
                        }
                    }

                    candidates +=
                        MeaningCandidate(
                            phonetic = entryPhonetic.ifBlank { fallbackPhonetic },
                            partOfSpeech = pos,
                            exampleSentence = example,
                            definition = firstDefinition,
                            searchText = textBuilder.toString(),
                            orderIndex = order++
                        )
                }
            }
        } catch (_: JSONException) {
            Log.w(AppConstant.DICTIONARY_LOG_TAG, "Failed to parse Free Dictionary response")
        }

        if (candidates.isEmpty()) {
            return DictionaryEntryResponse(phonetic = fallbackPhonetic)
        }

        val best =
            if (sentence.isBlank() || word.isBlank() || candidates.size == 1) {
                candidates.first()
            } else {
                selectBestCandidate(candidates, word, sentence)
            }

        return DictionaryEntryResponse(
            phonetic = best.phonetic.ifBlank { fallbackPhonetic },
            partOfSpeech = best.partOfSpeech,
            exampleSentence = best.exampleSentence,
            definition = best.definition
        )
    }

    private fun extractPhonetic(entry: JSONObject): String {
        val direct = entry.optString("phonetic", "").defaultEmpty()
        if (direct.isNotBlank()) return direct
        val phoneticsArr = entry.optJSONArray("phonetics") ?: return ""
        for (i in 0 until phoneticsArr.length()) {
            val text = phoneticsArr.optJSONObject(i)?.optString("text", "").defaultEmpty()
            if (text.isNotBlank()) return text
        }
        return ""
    }

    private fun selectBestCandidate(
        candidates: List<MeaningCandidate>,
        word: String,
        sentence: String
    ): MeaningCandidate {
        val tokens = TOKEN_REGEX.findAll(sentence.lowercase(Locale.ROOT)).map { it.value }.toList()
        val cleanWord = word.trim().lowercase(Locale.ROOT)
        val targetIndex = tokens.indexOfFirst { it == cleanWord }
        val availablePos = candidates.map { it.partOfSpeech.trim().lowercase(Locale.ROOT) }.toSet()
        val preferredPos = if (targetIndex >= 0) inferPreferredPos(tokens, targetIndex, cleanWord, availablePos) else null
        val contextKeywords =
            tokens.filter { it != cleanWord && it.length > 2 && it !in STOPWORDS }.toSet()

        return candidates.maxByOrNull { candidate ->
            var score = 0
            val candidatePos = candidate.partOfSpeech.trim().lowercase(Locale.ROOT)
            if (preferredPos != null && candidatePos == preferredPos) {
                score += 100
            }
            if (contextKeywords.isNotEmpty()) {
                val candidateTokens =
                    TOKEN_REGEX.findAll(candidate.searchText.lowercase(Locale.ROOT))
                        .map { it.value }
                        .toSet()
                val overlap = contextKeywords.count { it in candidateTokens }
                score += overlap * 15
            }
            // Preserve original dictionary order as tie-breaker
            score * 1000 - candidate.orderIndex
        } ?: candidates.first()
    }

    private fun inferPreferredPos(
        tokens: List<String>,
        index: Int,
        word: String,
        availablePos: Set<String>
    ): String? {
        val prev1 = tokens.getOrNull(index - 1)
        val prev2 = tokens.getOrNull(index - 2)
        val next1 = tokens.getOrNull(index + 1)
        val next2 = tokens.getOrNull(index + 2)
        val next3 = tokens.getOrNull(index + 3)

        // Infinitive or modal/auxiliary before word -> verb ("to book", "can bank", "will run")
        if (prev1 in MODALS_AND_AUXILIARIES || (prev1 == "to" && prev2 !in PREPOSITIONS)) {
            return "verb"
        }

        // Linking verb (+ optional degree adverb) -> adjective ("It's so cozy", "looks very nice")
        if (prev1 in DEGREE_ADVERBS && (prev2 in LINKING_VERBS || prev2 == null)) {
            return "adjective"
        }
        if (prev1 in STRONG_ADJECTIVE_MODIFIERS) {
            return if (word.endsWith("ly") && "adverb" in availablePos && !isLikelyContentNoun(next1)) {
                "adverb"
            } else {
                "adjective"
            }
        }
        if (prev1 in LINKING_VERBS && next1 !in DETERMINERS) {
            return "adjective"
        }

        // Followed by object pronoun or determiner -> verb ("bank it", "book a table")
        if (next1 in OBJECT_PRONOUNS || (next1 in DETERMINERS && prev1 !in PREPOSITIONS)) {
            return "verb"
        }

        // Subject pronoun directly before word -> verb ("they bank", "we book rooms")
        if (prev1 in SUBJECT_PRONOUNS) {
            return "verb"
        }

        val nextIsLikelyNoun = isLikelyContentNoun(next1)
        val isCoordinatedBeforeNoun =
            (next1 == "and" || next1 == "or") &&
                (isLikelyContentNoun(next2) || isLikelyContentNoun(next3))

        // Preceded by determiner or preposition: "a cozy room", "a cozy and lovely room" -> adjective; "the bank" -> noun
        if (prev1 in DETERMINERS || prev1 in PREPOSITIONS) {
            return if (nextIsLikelyNoun || isCoordinatedBeforeNoun) "adjective" else "noun"
        }

        // Bare pre-nominal modifier: "cozy room", "lovely room", "have cozy room"
        if (nextIsLikelyNoun) {
            return "adjective"
        }

        // Coordinated with "and/or" after linking verb ("so cozy and welcoming")
        if ((next1 == "and" || next1 == "or") && (prev1 in DEGREE_ADVERBS || prev2 in LINKING_VERBS)) {
            return "adjective"
        }

        if (word.endsWith("ly") && word.length > 4) {
            if ("adverb" in availablePos) return "adverb"
            if ("adjective" in availablePos) return "adjective"
        }

        return null
    }

    private fun isLikelyContentNoun(token: String?): Boolean {
        if (token == null) return false
        return token !in LINKING_VERBS &&
            token !in PREPOSITIONS &&
            token !in DETERMINERS &&
            token !in MODALS_AND_AUXILIARIES &&
            token !in SUBJECT_PRONOUNS &&
            token !in OBJECT_PRONOUNS &&
            token !in DEGREE_ADVERBS &&
            token !in CLAUSE_BOUNDARY_WORDS &&
            !token.endsWith("ly")
    }

    fun readMeaning(myMemoryJson: String?, sourceWord: String = ""): String {
        if (myMemoryJson == null) return ""
        try {
            val rootObj = JSONObject(myMemoryJson)
            val responseText =
                rootObj.optJSONObject("responseData")?.optString("translatedText", "").defaultEmpty()
                    .takeIf { it.isNotBlank() && !it.startsWith("MYMEMORY WARNING") }
                    ?.let(::cleanHtmlEntities)
                    .defaultEmpty()

            val bestMatch = selectBestMyMemoryMatch(rootObj.optJSONArray("matches"), sourceWord)
            if (bestMatch.isNotBlank() &&
                (responseText.isBlank() || isLikelyLowQualityMeaning(responseText, sourceWord))
            ) {
                return bestMatch
            }
            return responseText
        } catch (_: JSONException) {
            Log.w(AppConstant.DICTIONARY_LOG_TAG, "Failed to parse MyMemory response")
        }
        return ""
    }

    fun isLikelyLowQualityMeaning(meaning: String, sourceWord: String): Boolean {
        val trimmed = meaning.trim()
        if (trimmed.isBlank()) return true
        if (sourceWord.isNotBlank() && trimmed.equals(sourceWord.trim(), ignoreCase = true)) return true
        // Unaccented pure-ASCII text for an English->Vietnamese lookup is usually untranslated or noisy
        return trimmed.all { it.code < 128 }
    }

    private fun selectBestMyMemoryMatch(matches: JSONArray?, sourceWord: String): String {
        if (matches == null || matches.length() == 0) return ""
        var bestText = ""
        var bestScore = Double.NEGATIVE_INFINITY
        for (i in 0 until matches.length()) {
            val item = matches.optJSONObject(i) ?: continue
            val raw = item.optString("translation", "").defaultEmpty()
            if (raw.isBlank() || raw.startsWith("MYMEMORY WARNING")) continue
            val cleaned = cleanHtmlEntities(raw)
            if (cleaned.isBlank() || cleaned.equals(sourceWord.trim(), ignoreCase = true)) continue

            val quality = item.optDouble("quality", 0.0)
            val matchRatio = item.optDouble("match", 0.0)
            val hasVietnameseDiacritics = cleaned.any { it.code >= 128 }
            val createdBy = item.optString("created-by", "").defaultEmpty()

            var score = quality + matchRatio * 100.0
            if (hasVietnameseDiacritics) score += 150.0
            if (createdBy == "MT!") score += 40.0

            if (score > bestScore && hasVietnameseDiacritics) {
                bestScore = score
                bestText = cleaned
            }
        }
        return bestText
    }

    fun readExampleTranslation(exJson: String?): String {
        var exampleTranslate = ""
        if (exJson != null) {
            val rootEx = JSONObject(exJson)
            val exTrans = rootEx.optJSONObject("responseData")?.optString("translatedText", "").defaultEmpty()
            if (exTrans.isNotBlank() && !exTrans.startsWith("MYMEMORY WARNING")) {
                exampleTranslate = cleanHtmlEntities(exTrans)
            }
        }
        return exampleTranslate
    }

    private fun cleanHtmlEntities(text: String): String {
        return text
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .trim()
    }
}
