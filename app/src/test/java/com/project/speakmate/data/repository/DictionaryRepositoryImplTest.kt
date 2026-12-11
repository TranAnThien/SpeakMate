package com.project.speakmate.data.repository

import com.project.speakmate.data.remote.dictionary.DictionaryClient
import com.project.speakmate.data.remote.dictionary.DictionaryResponseParser
import com.project.speakmate.domain.model.DictionaryLookupResult
import java.io.IOException
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import okhttp3.Call
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DictionaryRepositoryImplTest {

    private fun createRepositoryWithHandler(handler: (String) -> Response): DictionaryRepositoryImpl {
        val interceptor = Interceptor { chain ->
            val url = chain.request().url.toString()
            handler(url)
        }
        val client = OkHttpClient.Builder().addInterceptor(interceptor).build()
        return DictionaryRepositoryImpl(client = DictionaryClient(client), responseParser = DictionaryResponseParser())
    }

    private fun makeResponse(url: String, code: Int, json: String): Response {
        val request = okhttp3.Request.Builder().url(url).build()
        return Response.Builder()
            .request(request)
            .protocol(Protocol.HTTP_1_1)
            .code(code)
            .message("")
            .body(json.toResponseBody("application/json".toMediaType()))
            .build()
    }

    @Test
    fun lookUpReturnsFoundWhenApisReturnValidData() = runTest {
        val freeDictJson =
            """
                [
                  {
                    "word": "service",
                    "phonetic": "/ˈsɜː.vɪs/",
                    "meanings": [
                      {
                        "partOfSpeech": "noun",
                        "definitions": [
                          {
                            "definition": "An act of assistance",
                            "example": "He provided good service."
                          }
                        ]
                      }
                    ]
                  }
                ]
            """
                .trimIndent()

        val myMemoryWordJson =
            """
                {
                  "responseData": {
                    "translatedText": "dịch vụ"
                  }
                }
            """
                .trimIndent()

        val myMemoryExJson =
            """
                {
                  "responseData": {
                    "translatedText": "Anh ấy đã cung cấp dịch vụ tốt."
                  }
                }
            """
                .trimIndent()

        val repository = createRepositoryWithHandler { url ->
            when {
                url.contains("dictionaryapi.dev") -> makeResponse(url = url, code = 200, json = freeDictJson)
                url.contains("He+provided+good+service") || url.contains("He%20provided%20good%20service") ->
                    makeResponse(url = url, code = 200, json = myMemoryExJson)
                url.contains("mymemory") -> makeResponse(url = url, code = 200, json = myMemoryWordJson)
                else -> makeResponse(url = url, code = 404, json = "")
            }
        }

        val result = repository.lookUp("service", "taking a ride-sharing service")
        assertTrue(result is DictionaryLookupResult.Found)
        val found = result as DictionaryLookupResult.Found
        assertEquals("service", found.item.word)
        assertEquals("dịch vụ", found.item.mean)
        assertEquals("/ˈsɜː.vɪs/", found.item.phonetic)
        assertEquals("noun", found.item.partOfSpeech)
        assertEquals("He provided good service.", found.item.example.sentence)
    }

    @Test
    fun lookUpFallsBackToContextSentenceWhenFreeDictHasNoExample() = runTest {
        val freeDictJson =
            """
                [
                  {
                    "word": "service",
                    "phonetic": "/ˈsɜː.vɪs/",
                    "meanings": [
                      {
                        "partOfSpeech": "noun",
                        "definitions": [
                          {
                            "definition": "An act of assistance"
                          }
                        ]
                      }
                    ]
                  }
                ]
            """
                .trimIndent()

        val myMemoryWordJson = """{"responseData":{"translatedText":"dịch vụ"}}"""

        val repository = createRepositoryWithHandler { url ->
            when {
                url.contains("dictionaryapi.dev") -> makeResponse(url = url, code = 200, json = freeDictJson)
                url.contains("mymemory") -> makeResponse(url = url, code = 200, json = myMemoryWordJson)
                else -> makeResponse(url = url, code = 404, json = "")
            }
        }

        val context = "taking a ride-sharing service"
        val result = repository.lookUp("service", context)
        assertTrue(result is DictionaryLookupResult.Found)
        val found = result as DictionaryLookupResult.Found
        assertEquals(context, found.item.example.sentence)
    }

    @Test
    fun lookUpReturnsNotFoundWhenBothApisFail() = runTest {
        val repository = createRepositoryWithHandler { url -> makeResponse(url = url, code = 404, json = "") }

        val result = repository.lookUp("xyzunknown", "")
        assertTrue(result is DictionaryLookupResult.NotFound)
    }

    @Test
    fun lookUpReturnsNotFoundWhenWordIsBlank() = runTest {
        val repository = createRepositoryWithHandler { url -> makeResponse(url = url, code = 200, json = "{}") }

        val result = repository.lookUp("   ", "")
        assertTrue(result is DictionaryLookupResult.NotFound)
    }

    @Test
    fun lookUpReturnsErrorWhenNetworkThrowsException() = runTest {
        val interceptor = Interceptor { throw IOException("Connection failed") }
        val client = OkHttpClient.Builder().addInterceptor(interceptor).build()
        val repository =
            DictionaryRepositoryImpl(client = DictionaryClient(client), responseParser = DictionaryResponseParser())

        val result = repository.lookUp("test", "")
        assertTrue(result is DictionaryLookupResult.Error)
    }

    @Test
    fun lookUpUsesInMemoryCacheForRepeatedWordAndContext() = runTest {
        var requestCount = 0
        val freeDictJson =
            """[{"word":"bank","phonetic":"/bæŋk/","meanings":[{"partOfSpeech":"noun","definitions":[{"definition":"A financial institution"}]}]}]"""
        val myMemoryJson = """{"responseData":{"translatedText":"ngân hàng"}}"""

        val repository = createRepositoryWithHandler { url ->
            requestCount++
            when {
                url.contains("dictionaryapi.dev") -> makeResponse(url = url, code = 200, json = freeDictJson)
                url.contains("mymemory") -> makeResponse(url = url, code = 200, json = myMemoryJson)
                else -> makeResponse(url = url, code = 404, json = "")
            }
        }

        val first = repository.lookUp("Bank", "go to the bank")
        val countAfterFirst = requestCount
        val second = repository.lookUp("bank", "go to the bank")

        assertTrue(first is DictionaryLookupResult.Found)
        assertTrue(second is DictionaryLookupResult.Found)
        assertEquals(first, second)
        assertEquals(countAfterFirst, requestCount)
    }

    @Test
    fun lookUpSelectsAdjectiveMeaningInLinkingVerbContextWhenNounComesFirst() = runTest {
        val freeDictJson =
            """
                [
                  {
                    "word": "cozy",
                    "phonetic": "/ˈkəʊ.zi/",
                    "meanings": [
                      {
                        "partOfSpeech": "noun",
                        "definitions": [
                          {
                            "definition": "A padded covering for a teapot."
                          }
                        ]
                      },
                      {
                        "partOfSpeech": "adjective",
                        "definitions": [
                          {
                            "definition": "Giving a feeling of comfort, warmth, and relaxation.",
                            "example": "A cozy little room."
                          }
                        ]
                      }
                    ]
                  }
                ]
            """.trimIndent()
        val myMemoryJson = """{"responseData":{"translatedText":"ấm cúng"}}"""

        val repository = createRepositoryWithHandler { url ->
            when {
                url.contains("dictionaryapi.dev") -> makeResponse(url = url, code = 200, json = freeDictJson)
                url.contains("mymemory") -> makeResponse(url = url, code = 200, json = myMemoryJson)
                else -> makeResponse(url = url, code = 404, json = "")
            }
        }

        val result = repository.lookUp("cozy", "It looks so cozy and welcoming")
        assertTrue(result is DictionaryLookupResult.Found)
        val found = result as DictionaryLookupResult.Found
        assertEquals("adjective", found.item.partOfSpeech)
        assertEquals("A cozy little room.", found.item.example.sentence)
    }

    @Test
    fun lookUpSelectsVerbMeaningInInfinitiveContextWhenNounComesFirst() = runTest {
        val freeDictJson =
            """
                [
                  {
                    "word": "book",
                    "phonetic": "/bʊk/",
                    "meanings": [
                      {
                        "partOfSpeech": "noun",
                        "definitions": [
                          {
                            "definition": "A written or printed work."
                          }
                        ]
                      },
                      {
                        "partOfSpeech": "verb",
                        "definitions": [
                          {
                            "definition": "Reserve accommodation, a ticket, or a table in advance.",
                            "example": "I booked a table for two."
                          }
                        ]
                      }
                    ]
                  }
                ]
            """.trimIndent()
        val myMemoryJson = """{"responseData":{"translatedText":"đặt chỗ"}}"""

        val repository = createRepositoryWithHandler { url ->
            when {
                url.contains("dictionaryapi.dev") -> makeResponse(url = url, code = 200, json = freeDictJson)
                url.contains("mymemory") -> makeResponse(url = url, code = 200, json = myMemoryJson)
                else -> makeResponse(url = url, code = 404, json = "")
            }
        }

        val result = repository.lookUp("book", "I want to book a table")
        assertTrue(result is DictionaryLookupResult.Found)
        val found = result as DictionaryLookupResult.Found
        assertEquals("verb", found.item.partOfSpeech)
    }

    @Test
    fun lookUpSelectsAdjectiveForBarePreNominalPhraseCozyRoomAndLovelyRoom() = runTest {
        val cozyJson =
            """
                [
                  {
                    "word": "cozy",
                    "phonetic": "/ˈkəʊ.zi/",
                    "meanings": [
                      {"partOfSpeech": "noun", "definitions": [{"definition": "A padded covering."}]},
                      {"partOfSpeech": "adjective", "definitions": [{"definition": "Warm and comfortable."}]}
                    ]
                  }
                ]
            """.trimIndent()
        val lovelyJson =
            """
                [
                  {
                    "word": "lovely",
                    "phonetic": "/ˈlʌv.li/",
                    "meanings": [
                      {"partOfSpeech": "noun", "definitions": [{"definition": "A beautiful woman."}]},
                      {"partOfSpeech": "adjective", "definitions": [{"definition": "Exquisitely beautiful."}]}
                    ]
                  }
                ]
            """.trimIndent()
        val myMemoryJson = """{"responseData":{"translatedText":"đẹp"}}"""

        val repository = createRepositoryWithHandler { url ->
            when {
                url.contains("dictionaryapi.dev/api/v2/entries/en/cozy") -> makeResponse(url, 200, cozyJson)
                url.contains("dictionaryapi.dev/api/v2/entries/en/lovely") -> makeResponse(url, 200, lovelyJson)
                url.contains("mymemory") -> makeResponse(url, 200, myMemoryJson)
                else -> makeResponse(url, 404, "")
            }
        }

        val cozyResult = repository.lookUp("cozy", "cozy room") as DictionaryLookupResult.Found
        val lovelyResult = repository.lookUp("lovely", "lovely room") as DictionaryLookupResult.Found
        val lovelyInPrepResult = repository.lookUp("lovely", "in lovely room") as DictionaryLookupResult.Found
        val contractedResult = repository.lookUp("cozy", "It's so cozy!") as DictionaryLookupResult.Found
        val coordinatedResult = repository.lookUp("cozy", "a cozy and lovely room") as DictionaryLookupResult.Found

        assertEquals("adjective", cozyResult.item.partOfSpeech)
        assertEquals("adjective", lovelyResult.item.partOfSpeech)
        assertEquals("adjective", lovelyInPrepResult.item.partOfSpeech)
        assertEquals("adjective", contractedResult.item.partOfSpeech)
        assertEquals("adjective", coordinatedResult.item.partOfSpeech)
    }

    @Test
    fun lookUpPrefersAccentedMatchAndFallsBackToDefinitionTranslationForNoisySingleWord() = runTest {
        val grapesDictJson =
            """
                [
                  {
                    "word": "grapes",
                    "phonetic": "/ɡɹeɪps/",
                    "meanings": [
                      {
                        "partOfSpeech": "noun",
                        "definitions": [
                          {
                            "definition": "A small, round, smooth-skinned edible fruit."
                          }
                        ]
                      }
                    ]
                  }
                ]
            """.trimIndent()
        val noisyWordWithGoodMatch =
            """
                {
                  "responseData": { "translatedText": "cuoc goi nho" },
                  "matches": [
                    { "translation": "cuoc goi nho", "quality": 0, "match": 1.0, "created-by": "" },
                    { "translation": "quả nho", "quality": 74, "match": 1.0, "created-by": "MT!" }
                  ]
                }
            """.trimIndent()
        val noisyWordWithoutGoodMatch =
            """
                {
                  "responseData": { "translatedText": "cuoc goi nho" },
                  "matches": [
                    { "translation": "cuoc goi nho", "quality": 0, "match": 1.0, "created-by": "" }
                  ]
                }
            """.trimIndent()
        val translatedDefinitionJson =
            """{"responseData":{"translatedText":"Một loại quả nhỏ, tròn, vỏ nhẵn ăn được."}}"""

        val repoFromMatches = createRepositoryWithHandler { url ->
            when {
                url.contains("dictionaryapi.dev") -> makeResponse(url, 200, grapesDictJson)
                url.contains("mymemory") -> makeResponse(url, 200, noisyWordWithGoodMatch)
                else -> makeResponse(url, 404, "")
            }
        }
        val fromMatches = repoFromMatches.lookUp("grapes", "I ate grapes") as DictionaryLookupResult.Found
        assertEquals("quả nho", fromMatches.item.mean)

        val repoFromDef = createRepositoryWithHandler { url ->
            when {
                url.contains("dictionaryapi.dev") -> makeResponse(url, 200, grapesDictJson)
                url.contains("small") -> makeResponse(url, 200, translatedDefinitionJson)
                url.contains("mymemory") -> makeResponse(url, 200, noisyWordWithoutGoodMatch)
                else -> makeResponse(url, 404, "")
            }
        }
        val fromDef = repoFromDef.lookUp("grapes", "I ate grapes") as DictionaryLookupResult.Found
        assertEquals("Một loại quả nhỏ, tròn, vỏ nhẵn ăn được.", fromDef.item.mean)
    }

    @Test
    fun lookUpFallsBackToSingularFormWhenPluralReturns404FromDictionaryApi() = runTest {
        val grapeDictJson =
            """
                [
                  {
                    "word": "grape",
                    "phonetic": "/ɡɹeɪp/",
                    "meanings": [
                      {
                        "partOfSpeech": "noun",
                        "definitions": [
                          {
                            "definition": "A small, round, smooth-skinned edible fruit."
                          }
                        ]
                      }
                    ]
                  }
                ]
            """.trimIndent()
        val noisyGrapesJson = """{"responseData":{"translatedText":"cuoc goi nho"}}"""
        val grapeViJson = """{"responseData":{"translatedText":"quả nho"}}"""

        val repository = createRepositoryWithHandler { url ->
            when {
                url.endsWith("/en/grapes") -> makeResponse(url, 404, "")
                url.endsWith("/en/grape") -> makeResponse(url, 200, grapeDictJson)
                url.contains("q=grapes") -> makeResponse(url, 200, noisyGrapesJson)
                url.contains("q=grape&") -> makeResponse(url, 200, grapeViJson)
                else -> makeResponse(url, 404, "")
            }
        }

        val result = repository.lookUp("grapes", "I bought some grapes") as DictionaryLookupResult.Found
        assertEquals("noun", result.item.partOfSpeech)
        assertEquals("quả nho", result.item.mean)
    }

    @Test
    fun cancellingLookupCancelsInFlightHttpCall() = runTest {
        val started = CountDownLatch(1)
        val release = CountDownLatch(1)
        val capturedCall = AtomicReference<Call?>()
        val interceptor = Interceptor { chain ->
            capturedCall.compareAndSet(null, chain.call())
            started.countDown()
            release.await(5, TimeUnit.SECONDS)
            throw IOException("Cancelled")
        }
        val client = OkHttpClient.Builder().addInterceptor(interceptor).build()
        val repository =
            DictionaryRepositoryImpl(client = DictionaryClient(client), responseParser = DictionaryResponseParser())

        val job = launch(Dispatchers.Default) { repository.lookUp("service", "") }
        try {
            assertTrue(started.await(5, TimeUnit.SECONDS))
            job.cancel()
            job.join()
            assertTrue(capturedCall.get()?.isCanceled() == true)
        } finally {
            release.countDown()
        }
    }
}
