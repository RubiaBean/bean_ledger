package com.fengdoudou.ledger.ai

import android.graphics.Bitmap
import android.util.Base64
import com.fengdoudou.ledger.data.RecordType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit
import kotlin.math.roundToLong

object GeminiClient {

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private const val DEFAULT_BASE_URL = "https://generativelanguage.googleapis.com"
    const val DEFAULT_MODEL = "gemini-3.6-flash"

    val AVAILABLE_MODELS = listOf(
        "gemini-3.6-flash",
        "gemini-3.5-flash",
        "gemini-3.8-flash",
        "gemini-3.5-flash-lite",
    )

    private val CANDIDATE_MODELS = listOf(
        "gemini-3.6-flash",
        "gemini-3.5-flash",
        "gemini-3.7-flash",
        "gemini-3.8-flash",
        "gemini-3.5-flash-lite",
        "gemini-2.5-flash",
        "gemini-2.0-flash",
    )

    @Volatile
    private var activeModel: String = DEFAULT_MODEL

    private fun buildUrl(base: String, model: String, apiKey: String): String {
        val trimmed = base.trim().removeSuffix("/")
        val finalBase = if (trimmed.isBlank()) DEFAULT_BASE_URL else trimmed
        return if (finalBase.contains(":generateContent")) {
            if (finalBase.contains("key=")) finalBase else "$finalBase?key=$apiKey"
        } else if (model.isEmpty()) {
            finalBase
        } else if (finalBase.endsWith("/models/$model")) {
            "$finalBase:generateContent?key=$apiKey"
        } else if (finalBase.endsWith("/v1beta")) {
            "$finalBase/models/$model:generateContent?key=$apiKey"
        } else {
            "$finalBase/v1beta/models/$model:generateContent?key=$apiKey"
        }
    }

    private fun stripJson(raw: String): String {
        var text = raw.trim()
        if (text.startsWith("```json")) {
            text = text.removePrefix("```json")
        } else if (text.startsWith("```")) {
            text = text.removePrefix("```")
        }
        if (text.endsWith("```")) {
            text = text.removeSuffix("```")
        }
        return text.trim()
    }

    private suspend fun callGeminiApi(
        apiKey: String,
        endpoint: String,
        preferredModel: String?,
        systemInstruction: String?,
        promptParts: List<JSONObject>,
    ): Result<String> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext Result.failure(IllegalStateException("请先在【我的 -> AI 绿豆实验室】设置 Gemini API Key"))
        }

        val trimmedEndpoint = endpoint.trim()
        val isExplicitCustom = trimmedEndpoint.contains(":generateContent") || trimmedEndpoint.contains("/models/")

        val targetModel = preferredModel?.trim().orEmpty().ifBlank { activeModel }

        val modelsToTry = if (isExplicitCustom) {
            listOf("")
        } else {
            listOf(targetModel) + CANDIDATE_MODELS.filter { it != targetModel }
        }

        var lastError: Exception? = null

        for (model in modelsToTry) {
            try {
                val url = buildUrl(trimmedEndpoint, model, apiKey)
                val root = JSONObject()

                systemInstruction?.takeIf { it.isNotBlank() }?.let { instruction ->
                    root.put("system_instruction", JSONObject().apply {
                        put("parts", JSONArray().apply {
                            put(JSONObject().apply { put("text", instruction) })
                        })
                    })
                }

                val contents = JSONArray().apply {
                    put(JSONObject().apply {
                        val partsArray = JSONArray()
                        promptParts.forEach { partsArray.put(it) }
                        put("parts", partsArray)
                    })
                }
                root.put("contents", contents)

                val body = root.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
                val request = Request.Builder()
                    .url(url)
                    .addHeader("x-goog-api-key", apiKey)
                    .post(body)
                    .build()

                httpClient.newCall(request).execute().use { response ->
                    val responseStr = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        val errMsg = try {
                            JSONObject(responseStr).optJSONObject("error")?.optString("message")
                        } catch (e: Exception) {
                            null
                        } ?: "HTTP ${response.code}: $responseStr"

                        val isFallbackable = !isExplicitCustom && (
                            response.code == 404 ||
                            response.code == 400 ||
                            response.code == 429 ||
                            response.code == 500 ||
                            response.code == 502 ||
                            response.code == 503 ||
                            response.code == 504 ||
                            errMsg.contains("no longer available", ignoreCase = true) ||
                            errMsg.contains("high demand", ignoreCase = true) ||
                            errMsg.contains("spikes in demand", ignoreCase = true) ||
                            errMsg.contains("overloaded", ignoreCase = true) ||
                            errMsg.contains("temporarily unavailable", ignoreCase = true) ||
                            errMsg.contains("resource exhausted", ignoreCase = true) ||
                            errMsg.contains("quota", ignoreCase = true) ||
                            errMsg.contains("rate limit", ignoreCase = true) ||
                            errMsg.contains("not found", ignoreCase = true) ||
                            errMsg.contains("not supported", ignoreCase = true)
                        )

                        if (isFallbackable) {
                            lastError = Exception(errMsg)
                            return@use
                        }

                        return@withContext Result.failure(Exception(formatUserFriendlyError(errMsg)))
                    }

                    val json = JSONObject(responseStr)
                    val candidates = json.optJSONArray("candidates")
                    if (candidates == null || candidates.length() == 0) {
                        return@withContext Result.failure(Exception("Gemini 未返回任何结果，可能是内容被过滤"))
                    }
                    val content = candidates.getJSONObject(0).optJSONObject("content")
                    val parts = content?.optJSONArray("parts")
                    val text = parts?.optJSONObject(0)?.optString("text").orEmpty()

                    if (model.isNotBlank()) {
                        activeModel = model
                    }
                    return@withContext Result.success(text)
                }
            } catch (e: Exception) {
                lastError = e
            }
        }

        val finalErrMsg = lastError?.message ?: "请求失败，请稍后重试"
        Result.failure(Exception(formatUserFriendlyError(finalErrMsg)))
    }

    fun formatUserFriendlyError(rawMsg: String): String {
        val trimmed = rawMsg.trim()
        return when {
            trimmed.contains("no longer available", ignoreCase = true) ->
                "该模型已被官方下线或停止服务，建议在【我的-AI绿豆实验室】切换为官方推荐的主流模型 gemini-3.6-flash。"

            trimmed.contains("high demand", ignoreCase = true) ||
            trimmed.contains("spikes in demand", ignoreCase = true) ||
            trimmed.contains("overloaded", ignoreCase = true) ->
                "Google AI 官方服务器正处于全球高峰繁忙期（High Demand），自动尝试备选模型仍繁忙。建议稍候重试，或在【我的】切换为 gemini-3.6-flash。"

            trimmed.contains("API_KEY_INVALID", ignoreCase = true) ||
            trimmed.contains("API key not valid", ignoreCase = true) ->
                "API Key 无效或未启用，请前往【我的-AI绿豆实验室】重新核对。"

            trimmed.contains("quota", ignoreCase = true) ||
            trimmed.contains("RESOURCE_EXHAUSTED", ignoreCase = true) ||
            trimmed.contains("rate limit", ignoreCase = true) ->
                "调用频率已达免费上限，请稍等 1~2 分钟再试。"

            trimmed.contains("Unable to resolve host", ignoreCase = true) ->
                "无法解析 Google 域名，请检查科学上网环境与网络连接。"

            trimmed.contains("timeout", ignoreCase = true) ->
                "网络请求超时，请检查科学上网代理节点连接状态。"

            else -> trimmed
        }
    }

    suspend fun testConnection(apiKey: String, endpoint: String, model: String = DEFAULT_MODEL): Result<String> = withContext(Dispatchers.IO) {
        val parts = listOf(JSONObject().apply {
            put("text", "测试连接：请简短回答‘你好豆豆，绿豆AI准备就绪！’")
        })
        callGeminiApi(apiKey, endpoint, model, "你是一个友好的记账助手", parts)
    }

    suspend fun parseReceipt(
        bitmap: Bitmap,
        availableCategories: List<String>,
        apiKey: String,
        endpoint: String,
        model: String = DEFAULT_MODEL,
    ): Result<AiParsedRecord> = withContext(Dispatchers.IO) {
        val stream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 85, stream)
        val base64 = Base64.encodeToString(stream.toByteArray(), Base64.NO_WRAP)

        val promptParts = listOf(
            JSONObject().apply {
                put("inline_data", JSONObject().apply {
                    put("mime_type", "image/jpeg")
                    put("data", base64)
                })
            },
            JSONObject().apply {
                put(
                    "text",
                    """
                    请识别这张图片中的账单/发票/支付凭证或收据。
                    现有的支出/收入分类有：${availableCategories.joinToString(", ")}。
                    请提取信息并严格输出一个 JSON 对象，格式如下：
                    {
                      "amountYuan": 28.50,
                      "type": "EXPENSE", // 或 "INCOME"
                      "category": "餐饮", // 尽量从现有分类中匹配最吻合的
                      "merchant": "商家名或商品名",
                      "date": "2026-09-18" // 若无明确日期填当前日期或空
                    }
                    请仅输出 JSON，不要附带额外多余解释。
                    """.trimIndent()
                )
            }
        )

        val sys = "你是一个精确的财务票据与消费凭证识别专家，负责将图片转成结构化记账数据。"
        val rawRes = callGeminiApi(apiKey, endpoint, model, sys, promptParts)
        rawRes.mapCatching { text ->
            val jsonStr = stripJson(text)
            val obj = JSONObject(jsonStr)
            val amountYuan = obj.optDouble("amountYuan", 0.0)
            val cents = (amountYuan * 100.0).roundToLong()
            val typeStr = obj.optString("type", "EXPENSE")
            val type = if (typeStr.equals("INCOME", ignoreCase = true)) RecordType.INCOME else RecordType.EXPENSE
            val category = obj.optString("category", "").trim()
            val merchant = obj.optString("merchant", "").trim()
            val dateStr = obj.optString("date", "")

            val happenedAt = try {
                if (dateStr.isNotBlank()) {
                    LocalDate.parse(dateStr, DateTimeFormatter.ISO_LOCAL_DATE)
                        .atStartOfDay(ZoneId.systemDefault())
                        .toInstant()
                        .toEpochMilli()
                } else null
            } catch (e: Exception) {
                null
            }

            AiParsedRecord(
                amountCents = cents,
                type = type,
                suggestedCategory = category,
                note = merchant,
                happenedAt = happenedAt
            )
        }
    }

    suspend fun parseNaturalLanguage(
        text: String,
        availableCategories: List<String>,
        apiKey: String,
        endpoint: String,
        model: String = DEFAULT_MODEL,
    ): Result<List<AiParsedRecord>> = withContext(Dispatchers.IO) {
        val today = LocalDate.now().toString()
        val sys = """
            你是一个极简生活记账小助手。用户会说一段关于消费或收入的大白话（可能包含单笔、多笔、AA制分摊算账）。
            今天是 $today。现有的账单分类有：${availableCategories.joinToString(", ")}。
            请解析用户的语句，并严格输出一个 JSON 数组，数组中每个对象代表一笔账单：
            [
              {
                "amountYuan": 130.00, // 注意AA制需算出单人分摊金额
                "type": "EXPENSE", // 或 "INCOME"
                "category": "餐饮", // 匹配现有分类列表
                "note": "聚餐吃火锅AA",
                "date": "$today" // 识别今天、昨天或具体日期，默认 $today
              }
            ]
            仅输出 JSON 数组，不要包裹其他解释。
        """.trimIndent()

        val promptParts = listOf(JSONObject().apply { put("text", text) })
        val rawRes = callGeminiApi(apiKey, endpoint, model, sys, promptParts)
        rawRes.mapCatching { resText ->
            val clean = stripJson(resText)
            val array = JSONArray(clean)
            val list = mutableListOf<AiParsedRecord>()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val amountYuan = obj.optDouble("amountYuan", 0.0)
                val cents = (amountYuan * 100.0).roundToLong()
                val typeStr = obj.optString("type", "EXPENSE")
                val type = if (typeStr.equals("INCOME", ignoreCase = true)) RecordType.INCOME else RecordType.EXPENSE
                val category = obj.optString("category", "").trim()
                val note = obj.optString("note", "").trim()
                val dateStr = obj.optString("date", "")
                val happenedAt = try {
                    if (dateStr.isNotBlank()) {
                        LocalDate.parse(dateStr, DateTimeFormatter.ISO_LOCAL_DATE)
                            .atStartOfDay(ZoneId.systemDefault())
                            .toInstant()
                            .toEpochMilli()
                    } else null
                } catch (e: Exception) {
                    null
                }

                if (cents > 0) {
                    list.add(
                        AiParsedRecord(
                            amountCents = cents,
                            type = type,
                            suggestedCategory = category,
                            note = note,
                            happenedAt = happenedAt
                        )
                    )
                }
            }
            list
        }
    }

    suspend fun generateFinancialReview(
        periodSummary: String,
        personality: AiPersonality,
        apiKey: String,
        endpoint: String,
        model: String = DEFAULT_MODEL,
    ): Result<String> = withContext(Dispatchers.IO) {
        val sys = """
            你是《绿豆小账本》的专属 AI 管家“绿豆”。用户叫豆豆。
            你的当前性格设定是：【${personality.label}】（${personality.description}）。
            请根据用户提供的这段周/月财务开销与分类统计数据，给出一段 60~120 字的精炼锐评/点评。
            要求：
            1. 切合人设语气，有趣、有互动感，不要像死板的报表机器；
            2. 点出最大的开销项或值得注意的消费特征（如奶茶、餐饮、冲动购物或省钱亮点）；
            3. 给出一句贴心或犀利的小建议；
            4. 纯文本输出，不要使用 markdown 标题，可适当使用可爱的 emoji。
        """.trimIndent()

        val promptParts = listOf(JSONObject().apply {
            put("text", "这是我的账单开销统计：\n$periodSummary\n请为我点评一下吧！")
        })

        callGeminiApi(apiKey, endpoint, model, sys, promptParts)
    }

    suspend fun adviseImpulseSpending(
        item: String,
        amountYuan: Double,
        monthlyRemainingYuan: Double,
        budgetYuan: Double,
        apiKey: String,
        endpoint: String,
        model: String = DEFAULT_MODEL,
    ): Result<AiSpendingAdvice> = withContext(Dispatchers.IO) {
        val sys = """
            你是专治冲动消费的“绿豆拔草劝退参谋”。
            用户想买一件东西，请你结合商品名称、价格、以及用户本月目前的预算结余情况，帮用户做理智的“拔草/劝退”分析。
            请严格输出 JSON 对象：
            {
              "stars": 4, // 1~5 整数，代表拔草指数（1星表示支持买，5星表示强烈劝退）
              "title": "简短醒目的结论，如：冷敷三天再看！",
              "analysis": "1~2句一针见血的分析（从实用性、占本月结余比例、情绪消费心理等维度）",
              "suggestion": "一条具体的平替或替代行动建议"
            }
            只输出 JSON，不要其他内容。
        """.trimIndent()

        val content = """
            想买商品：$item
            商品价格：$amountYuan 元
            本月月度总预算：$budgetYuan 元
            本月目前剩余预算：$monthlyRemainingYuan 元
        """.trimIndent()

        val promptParts = listOf(JSONObject().apply { put("text", content) })
        val rawRes = callGeminiApi(apiKey, endpoint, model, sys, promptParts)
        rawRes.mapCatching { text ->
            val clean = stripJson(text)
            val obj = JSONObject(clean)
            AiSpendingAdvice(
                stars = obj.optInt("stars", 3).coerceIn(1, 5),
                title = obj.optString("title", "先冷静一下哦"),
                analysis = obj.optString("analysis", "建议审视这件物品的真实使用频率。"),
                suggestion = obj.optString("suggestion", "加入购物车放置 48 小时，如果还强烈想买再考虑。")
            )
        }
    }
}
