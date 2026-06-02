package com.uj.desh.keyboard

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray

class ClientAppRepository(private val context: Context) {

    suspend fun loadApps(): List<PromotedApp>? = withContext(Dispatchers.IO) {
        try {
            val json = context.assets.open("promoted_apps.json")
                .bufferedReader()
                .use { it.readText() }
            parseJson(json)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun parseJson(json: String): List<PromotedApp> {
        val result = mutableListOf<PromotedApp>()
        val array = JSONArray(json)
        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            val keywordsArray = obj.optJSONArray("keywords")
            val keywords = mutableListOf<String>()
            if (keywordsArray != null) {
                for (j in 0 until keywordsArray.length()) {
                    keywords.add(keywordsArray.getString(j))
                }
            }
            result.add(
                PromotedApp(
                    id = obj.getString("id"),
                    name = obj.getString("name"),
                    iconUrl = obj.optString("iconUrl", ""),
                    installUrl = obj.optString("installUrl", ""),
                    type = obj.optString("type", "App"),
                    category = obj.optString("category", "General"),
                    keywords = keywords
                )
            )
        }
        return result
    }
}