package com.project.speakmate.data.repository

import android.util.Log
import com.project.speakmate.data.remote.dictionary.DictionaryClient
import com.project.speakmate.data.remote.dictionary.DictionaryResponseParser
import com.project.speakmate.domain.model.DictionaryLookupResult
import com.project.speakmate.domain.model.LearningExample
import com.project.speakmate.domain.model.VocabularyItem
import com.project.speakmate.domain.repository.DictionaryRepository
import com.project.speakmate.utils.AppConstant
import java.net.URLEncoder
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext

class DictionaryRepositoryImpl
@Inject
constructor(private val client: DictionaryClient, private val responseParser: DictionaryResponseParser) :
    DictionaryRepository {
    companion object {
        private const val DICTIONARY_BASE_URL = "https://api.dictionaryapi.dev/api/v2/entries/en/"
        private const val TRANSLATION_BASE_URL = "https://api.mymemory.translated.net/get?q="
        private const val LANGUAGE_PAIR_QUERY = "&langpair=en|vi"
        private const val CHARSET_NAME = "UTF-8"
        private const val LOOKUP_FAILED = "Dictionary lookup failed"
        private const val MAX_CACHE_ENTRIES = 100
    }

    private data class LookupCacheKey(val word: String, val sentence: String)

    private val lookupCache =
        object : LinkedHashMap<LookupCacheKey, VocabularyItem>(MAX_CACHE_ENTRIES, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<LookupCacheKey, VocabularyItem>?): Boolean =
                size > MAX_CACHE_ENTRIES
        }

    override suspend fun lookUp(word: String, sentence: String): DictionaryLookupResult =
        withContext(Dispatchers.IO) {
            val cleanWord = word.trim().lowercase(Locale.ROOT)
            if (cleanWord.isBlank()) {
                return@withContext DictionaryLookupResult.NotFound
            }

            val cacheKey = LookupCacheKey(cleanWord, sentence.trim())
            val cachedItem = synchronized(lookupCache) { lookupCache[cacheKey] }
            if (cachedItem != null) {
                return@withContext DictionaryLookupResult.Found(cachedItem)
            }

            try {
                val encodedWord = URLEncoder.encode(cleanWord, CHARSET_NAME)
                val freeDictUrl = "$DICTIONARY_BASE_URL$encodedWord"
                val myMemoryWordUrl = "$TRANSLATION_BASE_URL$encodedWord$LANGUAGE_PAIR_QUERY"

                val (initialDictJson, myMemoryJson) =
                    coroutineScope {
                        val dictDeferred = async { client.fetchJson(freeDictUrl) }
                        val myMemoryDeferred = async { client.fetchJson(myMemoryWordUrl) }
                        Pair(dictDeferred.await(), myMemoryDeferred.await())
                    }

                var dictJson = initialDictJson
                var resolvedWord = cleanWord
                if (dictJson == null) {
                    for (candidate in getBaseFormCandidates(cleanWord)) {
                        val encodedCandidate = URLEncoder.encode(candidate, CHARSET_NAME)
                        val candidateJson = client.fetchJson("$DICTIONARY_BASE_URL$encodedCandidate")
                        if (candidateJson != null) {
                            dictJson = candidateJson
                            resolvedWord = candidate
                            break
                        }
                    }
                }

                val entry = responseParser.readEntry(dictJson, cleanWord, sentence)
                val phonetic = entry.phonetic
                val partOfSpeech = entry.partOfSpeech
                var exampleSentence = entry.exampleSentence

                var meaning = responseParser.readMeaning(myMemoryJson, cleanWord)

                if (meaning.isBlank() && dictJson == null) {
                    return@withContext DictionaryLookupResult.NotFound
                }

                if (exampleSentence.isBlank() &&
                    sentence.isNotBlank() &&
                    sentence.contains(cleanWord, ignoreCase = true)) {
                    exampleSentence = sentence.trim()
                }

                val isWordMeaningLowQuality = responseParser.isLikelyLowQualityMeaning(meaning, cleanWord)
                val shouldTranslateBaseWord = isWordMeaningLowQuality && resolvedWord != cleanWord
                val shouldTranslateDefinition = entry.definition.isNotBlank() && isWordMeaningLowQuality

                val (translatedBaseWord, translatedDefinition, exampleTranslate) =
                    coroutineScope {
                        val baseDeferred =
                            if (shouldTranslateBaseWord) {
                                async {
                                    val encodedBase = URLEncoder.encode(resolvedWord, CHARSET_NAME)
                                    val baseJson = client.fetchJson("$TRANSLATION_BASE_URL$encodedBase$LANGUAGE_PAIR_QUERY")
                                    responseParser.readMeaning(baseJson, resolvedWord)
                                }
                            } else {
                                null
                            }
                        val defDeferred =
                            if (shouldTranslateDefinition) {
                                async { translateText(entry.definition) }
                            } else {
                                null
                            }
                        val exDeferred =
                            if (exampleSentence.isNotBlank()) {
                                async { translateText(exampleSentence) }
                            } else {
                                null
                            }
                        Triple(
                            baseDeferred?.await().orEmpty(),
                            defDeferred?.await().orEmpty(),
                            exDeferred?.await().orEmpty()
                        )
                    }

                if (translatedBaseWord.isNotBlank() &&
                    !responseParser.isLikelyLowQualityMeaning(translatedBaseWord, resolvedWord)) {
                    meaning = translatedBaseWord
                } else if (translatedDefinition.isNotBlank() &&
                    !responseParser.isLikelyLowQualityMeaning(translatedDefinition, entry.definition)) {
                    meaning = translatedDefinition
                } else if (meaning.isBlank()) {
                    meaning = entry.definition.ifBlank { cleanWord }
                }

                val item =
                    VocabularyItem(
                        word = cleanWord,
                        mean = meaning,
                        phonetic = phonetic,
                        partOfSpeech = partOfSpeech,
                        example = LearningExample(sentence = exampleSentence, translate = exampleTranslate)
                    )

                synchronized(lookupCache) { lookupCache[cacheKey] = item }
                DictionaryLookupResult.Found(item)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (e: Exception) {
                Log.e(AppConstant.DICTIONARY_LOG_TAG, LOOKUP_FAILED)
                DictionaryLookupResult.Error(e)
            }
        }

    private fun getBaseFormCandidates(word: String): List<String> = buildList {
        if (word.length <= 3) return@buildList
        if (word.endsWith("ies") && word.length > 4) {
            add(word.dropLast(3) + "y")
        }
        if ((word.endsWith("ses") || word.endsWith("xes") || word.endsWith("zes") ||
                word.endsWith("ches") || word.endsWith("shes")) && word.length > 4) {
            add(word.dropLast(2))
        }
        if (word.endsWith("s") && !word.endsWith("ss")) {
            add(word.dropLast(1))
        }
        if (word.endsWith("ied") && word.length > 4) {
            add(word.dropLast(3) + "y")
        }
        if (word.endsWith("ed") && word.length > 4) {
            add(word.dropLast(2))
            add(word.dropLast(1))
        }
        if (word.endsWith("ing") && word.length > 5) {
            add(word.dropLast(3))
            add(word.dropLast(3) + "e")
        }
    }.distinct()

    private suspend fun translateText(text: String): String =
        try {
            val encoded = URLEncoder.encode(text, CHARSET_NAME)
            val url = "$TRANSLATION_BASE_URL$encoded$LANGUAGE_PAIR_QUERY"
            val json = client.fetchJson(url)
            responseParser.readExampleTranslation(json)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            ""
        }
}
