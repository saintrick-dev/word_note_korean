package com.englishwordbook.app.api

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query

// Gemini GenerateContent 요청 모델
data class GeminiContentPart(
    val text: String
)

data class GeminiContent(
    val role: String = "user",
    val parts: List<GeminiContentPart>
)

data class GeminiRequest(
    val contents: List<GeminiContent>
)

// Gemini 응답 모델 (필요한 부분만)
data class GeminiCandidate(
    val content: GeminiContentResponse?
)

data class GeminiContentResponse(
    val parts: List<GeminiContentPart>?
)

data class GeminiResponse(
    val candidates: List<GeminiCandidate>?
)

interface GeminiApiService {

    @POST("v1beta/models/gemini-1.5-flash:generateContent")
    suspend fun generateContent(
        @Query("key") apiKey: String,
        @Body request: GeminiRequest
    ): Response<GeminiResponse>
}


