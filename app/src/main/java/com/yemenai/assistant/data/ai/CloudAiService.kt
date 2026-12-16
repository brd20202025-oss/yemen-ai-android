package com.yemenai.assistant.data.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class CloudAiService(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .build()
) {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun generateCloudReply(
        apiKey: String,
        modelName: String,
        prompt: String,
        contextSnippet: String = ""
    ): Result<String> = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        if (cleanKey.isEmpty()) {
            return@withContext Result.failure(
                IllegalStateException("لم يتم إدخال مفتاح API للسحابة. أضفه من الإعدادات أو بدّل إلى الوضع المحلي.")
            )
        }

        val cleanPrompt = prompt.trim()
        if (cleanPrompt.isEmpty()) {
            return@withContext Result.failure(
                IllegalArgumentException("يرجى كتابة سؤال أو رسالة أولاً.")
            )
        }

        val model = modelName.trim().ifEmpty { "gemini-2.5-flash" }
        val endpoint = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=$cleanKey"

        val fullText = if (contextSnippet.isNotBlank()) {
            """
            سياق إضافي محفوظ من المستخدم:
            $contextSnippet

            سؤال المستخدم:
            $cleanPrompt
            """.trimIndent()
        } else {
            cleanPrompt
        }

        val bodyJson = JSONObject().apply {
            put(
                "contents",
                JSONArray().put(
                    JSONObject().put(
                        "parts",
                        JSONArray().put(
                            JSONObject().put("text", fullText)
                        )
                    )
                )
            )
        }

        val request = Request.Builder()
            .url(endpoint)
            .post(bodyJson.toString().toRequestBody(jsonMediaType))
            .build()

        runCatching {
            client.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw IllegalStateException("فشل الاتصال السحابي (رمز ${response.code}): ${rawBody.take(240)}")
                }

                val root = JSONObject(rawBody)
                val candidates = root.optJSONArray("candidates")
                    ?: throw IllegalStateException("لم يرجع الخادم السحابي أي رد.")
                val firstCandidate = candidates.optJSONObject(0)
                    ?: throw IllegalStateException("الرد السحابي فارغ.")
                val contentObj = firstCandidate.optJSONObject("content")
                    ?: throw IllegalStateException("تعذر قراءة محتوى الرد السحابي.")
                val parts = contentObj.optJSONArray("parts")
                    ?: throw IllegalStateException("لا توجد أجزاء نصية في الرد السحابي.")

                val replyBuilder = StringBuilder()
                for (i in 0 until parts.length()) {
                    val partObj = parts.optJSONObject(i)
                    val text = partObj?.optString("text").orEmpty()
                    if (text.isNotEmpty()) {
                        replyBuilder.append(text)
                    }
                }

                val finalReply = replyBuilder.toString().trim()
                if (finalReply.isEmpty()) {
                    throw IllegalStateException("الرد النصي من الخدمة السحابية فارغ.")
                }
                finalReply
            }
        }
    }
}
