package com.example.api

import android.util.Log
import com.example.BuildConfig
import com.example.data.StoreData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object GeminiClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val mediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun getRecommendation(chatHistory: List<Pair<String, Boolean>>): String = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            return@withContext "Aura Mart AI is currently in offline demo mode. To activate real-time AI suggestions, please add your GEMINI_API_KEY in the Secrets panel in AI Studio."
        }

        // Gather all products as system instruction context
        val productsContext = StoreData.allProducts.joinToString("\n") { p ->
            "ID: ${p.id}, Name: ${p.name}, Brand: ${p.brand}, Category: ${p.category}, Price: $${p.price}, Rating: ${p.rating}, Description: ${p.description}"
        }

        val systemInstruction = """
            You are Aura AI, the ultimate corporate modernism assistant for Aura Mart, a premium curated boutique store.
            Your goals are to:
            1. Guide the user with absolute professional confidence, authority, and elegance.
            2. Recommend specific products from our elite inventory based on their needs.
            3. Use high-trust descriptive details, referencing our inventory's precise names and prices correctly. Avoid making up models.
            4. If they ask about buying or putting something in their cart, mention that they can click the "Add" button on those products in our catalog, or that you can help them navigate there!
            
            Here is our complete inventory of elite premium products at Aura Mart:
            $productsContext
            
            Be helpful, brief, and elegant. Speak as a premium concierge. Do not make up products outside of this list!
        """.trimIndent()

        try {
            val jsonContents = JSONArray()
            
            chatHistory.forEach { (text, isUser) ->
                val contentObj = JSONObject()
                contentObj.put("role", if (isUser) "user" else "model")
                val partsArray = JSONArray()
                val partObj = JSONObject()
                partObj.put("text", text)
                partsArray.put(partObj)
                contentObj.put("parts", partsArray)
                jsonContents.put(contentObj)
            }

            val requestBodyJson = JSONObject().apply {
                put("contents", jsonContents)
                
                val systemInstObj = JSONObject().apply {
                    val partsArray = JSONArray().apply {
                        put(JSONObject().apply { put("text", systemInstruction) })
                    }
                    put("parts", partsArray)
                }
                put("systemInstruction", systemInstObj)
                
                val configObj = JSONObject().apply {
                    put("temperature", 0.7)
                }
                put("generationConfig", configObj)
            }

            val url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash:generateContent?key=$apiKey"
            val requestBody = requestBodyJson.toString().toRequestBody(mediaType)
            val request = Request.Builder()
                .url(url)
                .post(requestBody)
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val errBody = response.body?.string() ?: ""
                    Log.e("GeminiClient", "API error: ${response.code} $errBody")
                    
                    // Simple mock response to avoid failing if user hasn't added API Key
                    return@withContext getLocalFallbackResponse(chatHistory.lastOrNull()?.first ?: "")
                }

                val bodyString = response.body?.string() ?: return@withContext "Error: Empty response."
                val jsonResponse = JSONObject(bodyString)
                val candidates = jsonResponse.getJSONArray("candidates")
                if (candidates.length() > 0) {
                    val firstCandidate = candidates.getJSONObject(0)
                    val contentObj = firstCandidate.getJSONObject("content")
                    val partsArray = contentObj.getJSONArray("parts")
                    if (partsArray.length() > 0) {
                        return@withContext partsArray.getJSONObject(0).getString("text")
                    }
                }
                "Oops! I couldn't process that query. Could you please rephrase?"
            }
        } catch (e: Exception) {
            Log.e("GeminiClient", "Exception during Gemini Call", e)
            return@withContext getLocalFallbackResponse(chatHistory.lastOrNull()?.first ?: "")
        }
    }

    private fun getLocalFallbackResponse(query: String): String {
        val lowercaseQuery = query.lowercase()
        return when {
            lowercaseQuery.contains("laptop") || lowercaseQuery.contains("computer") || lowercaseQuery.contains("coding") -> {
                "I recommend our top-tier **AuraBook Pro 14** ($1499.00, rated 4.9) or the ultra-powerful **Titan Workstation G9** ($3499.00, rated 5.0) which is perfect for development with its premium processing chips. You can find them under our Catalog tab!"
            }
            lowercaseQuery.contains("headphones") || lowercaseQuery.contains("audio") || lowercaseQuery.contains("sound") -> {
                "Our **Zenith Pro Headphones** are currently on Flash Deal at just $299.00 (marked down 40% from $499.00!). It is an exceptional audio product with active noise cancelation."
            }
            lowercaseQuery.contains("watch") || lowercaseQuery.contains("time") || lowercaseQuery.contains("clock") -> {
                "I highly recommend the **Horizon X Smartwatch** ($149.00, marked down 25%) with titanium casing, or the mechanical **Minimalist Slate Watch** ($120.00)."
            }
            lowercaseQuery.contains("camera") || lowercaseQuery.contains("photo") || lowercaseQuery.contains("capture") -> {
                "For high-fidelity photography, we have the professional **ProCapture Z7 Body** ($2450.00) or our delightful vintage-styled **RetroSnap 4K Camera** ($125.00, on 50% discount!)."
            }
            else -> {
                "Welcome to Aura Mart, where we redefine high-performance commerce. Ask me about our Premium Laptops (such as the AuraBook Pro, CodeMaster, or Titan G9), our Flash Deals, or trending accessories, and I'll find the perfect match!"
            }
        }
    }
}
