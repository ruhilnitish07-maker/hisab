package com.example.hisaab

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException

/**
 * Talks to the Hisaab backend (backend/server.js in this project).
 *
 * BASE_URL:
 * - Android emulator -> your laptop's localhost is 10.0.2.2
 * - Real device on same wifi -> your laptop's LAN IP, e.g. http://192.168.1.5:3000
 * - Production -> your deployed https:// backend URL
 */
object ApiClient {
    const val BASE_URL = "http://10.0.2.2:3000"

    private val client = OkHttpClient()
    private val JSON = "application/json".toMediaType()

    data class Transaction(
        val id: String,
        val amount: Double,
        val merchant: String,
        val category: String?,
        val flag: String?,
        val reason: String?
    )

    data class AnalysisResult(
        val summary: String,
        val suggestions: List<String>
    )

    fun fetchTransactions(onResult: (List<Transaction>) -> Unit, onError: (Exception) -> Unit) {
        val request = Request.Builder().url("$BASE_URL/api/transactions").get().build()
        client.newCall(request).enqueue(object : okhttp3.Callback {
            override fun onFailure(call: okhttp3.Call, e: IOException) = onError(e)
            override fun onResponse(call: okhttp3.Call, response: okhttp3.Response) {
                try {
                    val arr = JSONArray(response.body?.string() ?: "[]")
                    val list = mutableListOf<Transaction>()
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        list.add(
                            Transaction(
                                id = o.getString("id"),
                                amount = o.getDouble("amount"),
                                merchant = o.getString("merchant"),
                                category = o.optString("category", null),
                                flag = o.optString("flag", null),
                                reason = o.optString("reason", null)
                            )
                        )
                    }
                    onResult(list)
                } catch (e: Exception) {
                    onError(e)
                } finally {
                    response.close()
                }
            }
        })
    }

    fun addTransaction(amount: Double, merchant: String, onDone: () -> Unit, onError: (Exception) -> Unit) {
        val json = JSONObject().apply {
            put("amount", amount)
            put("merchant", merchant)
            put("raw_text", "manual entry")
            put("source_app", "manual")
            put("timestamp", System.currentTimeMillis())
        }
        val request = Request.Builder()
            .url("$BASE_URL/api/transactions")
            .post(json.toString().toRequestBody(JSON))
            .build()
        client.newCall(request).enqueue(object : okhttp3.Callback {
            override fun onFailure(call: okhttp3.Call, e: IOException) = onError(e)
            override fun onResponse(call: okhttp3.Call, response: okhttp3.Response) {
                response.close()
                onDone()
            }
        })
    }

    fun deleteTransaction(id: String, onDone: () -> Unit) {
        val request = Request.Builder().url("$BASE_URL/api/transactions/$id").delete().build()
        client.newCall(request).enqueue(object : okhttp3.Callback {
            override fun onFailure(call: okhttp3.Call, e: IOException) {}
            override fun onResponse(call: okhttp3.Call, response: okhttp3.Response) {
                response.close()
                onDone()
            }
        })
    }

    fun analyze(budget: Double, onResult: (AnalysisResult) -> Unit, onError: (Exception) -> Unit) {
        val json = JSONObject().apply { put("budget", budget) }
        val request = Request.Builder()
            .url("$BASE_URL/api/analyze")
            .post(json.toString().toRequestBody(JSON))
            .build()
        client.newCall(request).enqueue(object : okhttp3.Callback {
            override fun onFailure(call: okhttp3.Call, e: IOException) = onError(e)
            override fun onResponse(call: okhttp3.Call, response: okhttp3.Response) {
                try {
                    val body = JSONObject(response.body?.string() ?: "{}")
                    val suggestions = mutableListOf<String>()
                    body.optJSONArray("suggestions")?.let {
                        for (i in 0 until it.length()) suggestions.add(it.getString(i))
                    }
                    onResult(
                        AnalysisResult(
                            summary = body.optString("summary", ""),
                            suggestions = suggestions
                        )
                    )
                } catch (e: Exception) {
                    onError(e)
                } finally {
                    response.close()
                }
            }
        })
    }

    // Used directly by UpiNotificationListener when it detects a payment
    fun postRawTransaction(amount: Double, merchant: String, rawText: String, sourceApp: String) {
        val json = JSONObject().apply {
            put("amount", amount)
            put("merchant", merchant)
            put("raw_text", rawText)
            put("source_app", sourceApp)
            put("timestamp", System.currentTimeMillis())
        }
        val request = Request.Builder()
            .url("$BASE_URL/api/transactions")
            .post(json.toString().toRequestBody(JSON))
            .build()
        client.newCall(request).enqueue(object : okhttp3.Callback {
            override fun onFailure(call: okhttp3.Call, e: IOException) {}
            override fun onResponse(call: okhttp3.Call, response: okhttp3.Response) {
                response.close()
            }
        })
    }
}
