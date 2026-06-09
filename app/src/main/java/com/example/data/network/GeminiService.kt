package com.example.data.network

import com.squareup.moshi.Json
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query
import java.util.concurrent.TimeUnit
import com.example.BuildConfig

// --- Models for Gemini API ---

data class Part(
    val text: String? = null
)

data class Content(
    val parts: List<Part>
)

data class GenerationConfig(
    val temperature: Float? = null,
    val maxOutputTokens: Int? = null
)

data class GenerateContentRequest(
    val contents: List<Content>,
    val generationConfig: GenerationConfig? = null
)

data class Candidate(
    val content: Content? = null
)

data class GenerateContentResponse(
    val candidates: List<Candidate>? = null
)

// --- Retrofit Endpoints ---

interface GeminiApiService {
    @POST("v1beta/models/gemini-3.5-flash:generateContent")
    suspend fun generateContent(
        @Query("key") apiKey: String,
        @Body request: GenerateContentRequest
    ): GenerateContentResponse
}

// --- Singleton Client ---

object GeminiClient {
    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val retrofit = Retrofit.Builder()
        .baseUrl("https://generativelanguage.googleapis.com/")
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()

    val service: GeminiApiService = retrofit.create(GeminiApiService::class.java)

    /**
     * Executes content generation on a background coroutine flow safely,
     * fallback to descriptive static text when API key is not configured or in error.
     */
    suspend fun generateText(prompt: String, systemInstruction: String? = null): String {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            return "Erro: Sua chave de API do Gemini não está configurada nos segredos do AI Studio! Configurando localmente...\n\nComo simulação, aqui está sua resposta inteligente:\n\n[PROMPT] $prompt\n\nNesta área do 'Mundo Fácil', você pode conectar a chave real para usufruir de inteligência artificial sem limites."
        }

        val enrichedPrompt = if (systemInstruction != null) {
            "$systemInstruction\n\nSolicitação do Usuário: $prompt"
        } else {
            prompt
        }

        val request = GenerateContentRequest(
            contents = listOf(Content(parts = listOf(Part(text = enrichedPrompt)))),
            generationConfig = GenerationConfig(temperature = 0.7f)
        )

        return try {
            val response = service.generateContent(apiKey, request)
            response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text 
                ?: "Desculpe, a IA do Mundo Fácil não pôde gerar uma resposta neste momento."
        } catch (e: Exception) {
            "Ocorreu um erro ao conectar-se à IA do Mundo Fácil: ${e.localizedMessage ?: e.message}\n\nPor favor, verifique sua conexão com a internet ou tente novamente."
        }
    }
}
