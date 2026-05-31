package com.example.data

import android.util.Log
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class GeminiPart(
    val text: String
)

@JsonClass(generateAdapter = true)
data class GeminiContent(
    val parts: List<GeminiPart>
)

@JsonClass(generateAdapter = true)
data class GeminiRequestConfig(
    val responseMimeType: String? = null
)

@JsonClass(generateAdapter = true)
data class GeminiRequest(
    val contents: List<GeminiContent>,
    val generationConfig: GeminiRequestConfig? = null
)

@JsonClass(generateAdapter = true)
data class GeminiCandidate(
    val content: GeminiContent
)

@JsonClass(generateAdapter = true)
data class GeminiResponse(
    val candidates: List<GeminiCandidate>?
)

// The target structured representation
@JsonClass(generateAdapter = true)
data class GlobalMusicOracleResult(
    val title: String,
    val artist: String,
    val album: String,
    val genre: String,
    val durationSeconds: Int,
    val synthType: String,
    val lyricData: String,
    val artworkColor1: String,
    val artworkColor2: String
)

interface GeminiApiService {
    @POST("v1beta/models/gemini-3.5-flash:generateContent")
    suspend fun generateContent(
        @Query("key") apiKey: String,
        @Body request: GeminiRequest
    ): GeminiResponse
}

object GeminiNetwork {
    private const val BASE_URL = "https://generativelanguage.googleapis.com/"

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    val service: GeminiApiService by lazy {
        val moshi = Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()

        val retrofit = Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()

        retrofit.create(GeminiApiService::class.java)
    }

    suspend fun queryGlobalMusic(query: String, apiKey: String): GlobalMusicOracleResult {
        // Build prompt
        val systemPrompt = "You are a global music oracle. The user is searching for: '$query'. " +
                "Discover or generate a high-fidelity song simulation of this track (including Ugandan music like Bobi Wine, Jose Chameleone, Eddy Kenzo, Radio & Weasel or any artist around the world!). " +
                "Return a JSON object conforming exactly to this structure:\n" +
                "{\n" +
                "  \"title\": \"string\",\n" +
                "  \"artist\": \"string\",\n" +
                "  \"album\": \"string\",\n" +
                "  \"genre\": \"string\",\n" +
                "  \"durationSeconds\": integer (between 120 and 240),\n" +
                "  \"synthType\": \"LOFI\" | \"CYBER\" | \"FOREST\" | \"SPACE\" (choose the most matching sound palette for the song's energy. Use LOFI for slower tracks, CYBER for electronic/synth pop/rhythmic tracks, FOREST for acoustic, SPACE for ambient strings),\n" +
                "  \"lyricData\": \"string formatted as time-synced lyrics e.g. '[0] • Intro •|[5] Floating in space|[12] ...' containing 6 to 10 lines aligned nicely to durationSeconds, ending around the duration. Separated strictly by | \",\n" +
                "  \"artworkColor1\": \"string Hex color starting with #FF, e.g. #FF1E1E24\",\n" +
                "  \"artworkColor2\": \"string Hex color starting with #FF, e.g. #FF4A0E4E\"\n" +
                "}\n" +
                "Only output the raw JSON object and nothing else. No markdown wrapping."

        val request = GeminiRequest(
            contents = listOf(GeminiContent(parts = listOf(GeminiPart(text = systemPrompt)))),
            generationConfig = GeminiRequestConfig(responseMimeType = "application/json")
        )

        Log.d("GeminiNetwork", "Executing query for query: $query")
        val response = service.generateContent(apiKey, request)
        val textResult = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
            ?: throw Exception("Empty response received from Gemini API")

        Log.d("GeminiNetwork", "Received raw text response: $textResult")

        val moshi = Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
        val adapter = moshi.adapter(GlobalMusicOracleResult::class.java)
        
        // Sanitize response to remove markdown wrappers if the model returned them anyway
        val sanitized = textResult.trim().trimLineMarkdowns()
        
        return adapter.fromJson(sanitized) ?: throw Exception("Failed to parse JSON result mapping")
    }

    private fun String.trimLineMarkdowns(): String {
        var str = this
        if (str.startsWith("```json")) {
            str = str.substringAfter("```json")
        } else if (str.startsWith("```")) {
            str = str.substringAfter("```")
        }
        if (str.endsWith("```")) {
            str = str.substringBeforeLast("```")
        }
        return str.trim()
    }
}
