package com.uj.desh.keyboard

import android.util.Log
import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * ViewModel for fetching Jokes.
 *
 * OPTIMISATIONS vs original:
 *  1. Local offline fallback — app works with zero network (critical for 1M users on poor
 *     connectivity). The offline list is served immediately; API jokes are appended on arrival.
 *  2. Request deduplication — a per-category in-flight Job is tracked and cancelled before
 *     starting a new fetch so we never fire duplicate API calls.
 *  3. In-memory deduplication — `distinct()` ensures no repeated jokes are shown.
 */
class JokesViewModel : ViewModel() {

    var apiJokes = mutableStateMapOf<String, List<String>>()
        private set

    var isLoading by mutableStateOf(false)
        private set

    // Track one in-flight job per category to avoid stacking requests
    private val activeJobs = mutableMapOf<String, Job>()

    // Offline fallback content shown instantly with no network required
    private val offlineFallback = mapOf(
        "Teacher-Student" to listOf(
            "Teacher: Why are you late? Student: Because of a sign. Teacher: What sign? Student: 'School Ahead, Go Slow!'",
            "Teacher: What is the chemical formula for water? Student: H-I-J-K-L-M-N-O. Teacher: What? Student: H2O!",
            "Teacher: Tell me a sentence with the word 'politics'. Student: My parrot swallowed a watch and now Polly ticks!"
        ),
        "Pappu" to listOf(
            "Pappu: Papa, main exam mein first aya! Papa: Kab se? Pappu: Jab se roll number likhna shuru kiya!",
            "Teacher: Pappu, agar ek aadmi ne 500 ka note diya aur exchange maanga, toh kya karoge? Pappu: Bhaag jaaunga!",
            "Pappu ne shop mein pocha: Kya aapke paas 10 rupaye ka 50 paise mein change milega? Shopkeeper: Pagal ho gaye ho?"
        ),
        "Doctor" to listOf(
            "Doctor: Aapko neend nahi aati? Patient: Nahi. Doctor: Raat ko kya sochte ho? Patient: Ke neend kyun nahi aati!",
            "Patient: Doctor, mujhe lagta hai main sab kuch bhool jaata hoon. Doctor: Yeh problem kab se hai? Patient: Kaun si problem?",
            "Doctor: Aap theek ho jaoge. Patient: Pichle doctor ne bhi yahi kaha tha. Doctor: Tab kya hua? Patient: Woh bhi theek ho gaye!"
        ),
        "Husband-Wife" to listOf(
            "Wife: Suniye, aaj main bore ho rahi hoon. Husband: Chalte hain shopping. Wife: Boring mat karo!",
            "Husband: Main apni life se bohot khush hoon. Wife: Kyun? Husband: Tumse shaadi se pehle ki baat kar raha hoon!",
            "Wife: Main unhe bhool sakti hoon jinse pyar nahi kiya. Husband (nervous): Main kaisa hoon?"
        ),
        "General" to listOf(
            "Ek aadmi doctor ke paas gaya: Doctor mujhe neend nahi aati. Doctor: Roz subah 5 baje uth jao. Aadmi: Kyun? Doctor: Raat ko neend aane ki guarantee!",
            "Ek bakra roz library jaata tha. Librarian ne pocha: Kya padhte ho? Bakra: Jo bhi haath aaye!",
            "Aadmi: Meri biwi mujhse bohot pyar karti hai. Dost: Kaise pata? Aadmi: Kyunki woh 24 ghante meri jaan leti hai!"
        )
    )

    fun fetchMore(category: String) {
        // Cancel any existing in-flight request for this category
        activeJobs[category]?.cancel()

        // Seed with offline content immediately if the category is empty
        if (apiJokes[category].isNullOrEmpty()) {
            apiJokes[category] = offlineFallback[category] ?: emptyList()
        }

        activeJobs[category] = viewModelScope.launch {
            isLoading = true
            try {
                val newItems = mutableListOf<String>()
                withContext(Dispatchers.IO) {
                    repeat(3) {
                        if (!isActive) return@repeat
                        val joke = fetchFromApi()
                        if (joke != null && joke.isNotBlank() && !newItems.contains(joke)) {
                            newItems.add(joke)
                        }
                    }
                }
                if (newItems.isNotEmpty()) {
                    val current = apiJokes[category] ?: emptyList()
                    apiJokes[category] = (current + newItems).distinct()
                    Log.d("JokesViewModel", "Fetched ${newItems.size} new jokes for $category")
                }
            } catch (e: Exception) {
                Log.e("JokesViewModel", "Error fetching jokes: ${e.message}")
                // Keep offline fallback visible — don't clear the list on error
            } finally {
                isLoading = false
                activeJobs.remove(category)
            }
        }
    }

    private fun fetchFromApi(): String? {
        return try {
            val url = URL("https://hindi-quotes.vercel.app/random/attitude")
            val connection = url.openConnection() as HttpURLConnection
            connection.requestMethod = "GET"
            connection.connectTimeout = 4000
            connection.readTimeout = 4000
            if (connection.responseCode == HttpURLConnection.HTTP_OK) {
                val response = connection.inputStream.bufferedReader().readText()
                JSONObject(response).optString("quote").takeIf { it.isNotBlank() }
            } else null
        } catch (e: Exception) {
            null
        }
    }

    override fun onCleared() {
        activeJobs.values.forEach { it.cancel() }
        activeJobs.clear()
        super.onCleared()
    }
}
