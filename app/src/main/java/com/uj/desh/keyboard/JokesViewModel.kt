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

class JokesViewModel : ViewModel() {

    var apiJokesHindi = mutableStateMapOf<String, List<String>>()
        private set

    var apiJokesEnglish = mutableStateMapOf<String, List<String>>()
        private set

    var isLoading by mutableStateOf(false)
        private set

    private val activeJobs = mutableMapOf<String, Job>()

    // Pool of extra Hindi jokes to append when clicking "Fetch More" (since no direct Hindi joke API exists)
    private val extraHindiJokesPool = mapOf(
        "Teacher-Student" to listOf(
            "टीचर: ओए संजू! कल स्कूल क्यों नहीं आया?\nसंजू: मैम, कल मुझे बर्ड फ्लू हो गया था।\nटीचर: पर यह तो पक्षियों को होता है, इंसानों को नहीं!\nसंजू: मैम, आप ही तो कहती हो कि तुम गधे हो, कभी कहती हो बैल हो, कभी मुर्गा बनाती हो, तो मुझे तो होगा ही ना!",
            "टीचर: 15 फल के नाम बताओ।\nसंजू: आम, केला, सेब...\nटीचर: और बताओ...\nसंजू: एक दर्जन केले मैम!",
            "टीचर: 'पढ़ाई करना' किसे कहते हैं?\nपप्पू: पढ़ाई करना उस प्रक्रिया को कहते हैं, जिसमें किताबें खोलने पर सीधे नींद के दर्शन होते हैं!"
        ),
        "Pappu" to listOf(
            "पप्पू बिजली की दुकान पर गया:\nपप्पू: भाईसाहब, एक चार्जिंग वाला बल्ब देना।\nदुकानदार: कौन सा, जो बिजली जाने पर भी जले?\nपप्पू: नहीं, जो चालू करने पर बिजली का बिल आधा कर दे!",
            "पप्पू ने नया फोन खरीदा और घर आकर जोर-जोर से चिल्लाने लगा:\nपप्पू: अरे सुनो, मेरा नया नंबर पुराना हो गया है!\nमम्मी: वो कैसे?\nपप्पू: क्योंकि मैंने इसे कल ही खरीदा था!",
            "पप्पू डॉक्टर के पास गया:\nपप्पू: डॉक्टर साहब, मुझे दो-दो दिखाई दे रहे हैं।\nडॉक्टर: ठीक है, सामने वाली एक कुर्सी पर बैठ जाओ।"
        ),
        "Doctor" to listOf(
            "मरीज: डॉक्टर साहब, मुझे कुछ ऐसी दवा दो जिसे खाकर मैं 100 साल तक जी सकूं।\nडॉक्टर: ठीक है, शादी कर लो।\nमरीज: क्या इससे उम्र बढ़ जाएगी?\nडॉक्टर: नहीं, पर 100 साल जीने की इच्छा जरूर खत्म हो जाएगी!",
            "डॉक्टर: आपका मानसिक संतुलन ठीक नहीं है।\nमरीज: डॉक्टर साहब, आपके पास दिमाग की कोई दवा है?\nडॉक्टर: नहीं, वो तो नहीं है।\nमरीज: ठीक है, अपना दिमाग ही दे दो!"
        ),
        "Husband-Wife" to listOf(
            "पति: सुनो जी, आज ऑफिस में बॉस ने मेरी बहुत तारीफ की।\nपत्नी: अच्छा! क्या कहा?\nपति: कहा कि तुम जैसे गधे को मैंने आज तक नहीं देखा!",
            "पत्नी: अजी सुनते हो, आज मेरा खाना बनाने का मन नहीं है, होटल चलें?\nपति: ठीक है, चलो, तुम बर्तन धो लेना मैं रोटी बना लूँगा!",
            "पति: तुम इतनी सुंदर क्यों हो?\nपत्नी: क्योंकि भगवान ने मुझे फुर्सत में बनाया था।\nपति: अच्छा, और मुझे?\nपत्नी: तुम्हें तो बस जल्दबाजी में बना दिया!"
        ),
        "General" to listOf(
            "एक शराबी भगवान से प्रार्थना कर रहा था:\nहे भगवान, बस एक बार पानी को शराब बना दो!\nअगले दिन नदी के पास गया तो नदी का पानी वैसे ही था।\nशराबी: कोई बात नहीं, कल फिर ट्राई करूँगा!",
            "दुनिया का सबसे बड़ा सस्पेंस:\nजब कोई आपसे कहे, 'कल तुमसे एक बहुत जरूरी बात कहनी है!'"
        )
    )

    private val offlineFallbackHindi = mapOf(
        "Teacher-Student" to listOf(
            "टीचर: बताओ, सबसे ज्यादा नशा किसमें होता है?\nछात्र: किताबों में!\nटीचर: वो कैसे?\nछात्र: खोलते ही नींद आ जाती है!",
            "टीचर: संजू, यमुना नदी कहां बहती है?\nसंजू: जमीन पर मैम!\nटीचर: नक्शे में बताओ कहां बहती है?\nसंजू: नक्शे में कैसे बह सकती है मैम, नक्शा गीला नहीं हो जाएगा!"
        ),
        "Pappu" to listOf(
            "पप्पू: मम्मी, क्या मैं टीवी देख सकता हूँ?\nमम्मी: हाँ, लेकिन उसे ऑन मत करना!",
            "इंटरव्यूर: क्या आपको अंग्रेजी आती है?\nपप्पू: हाँ, बिल्कुल!\nइंटरव्यूर: अच्छा, तो 'Water' का मतलब बताओ।\nपप्पू: पानी!\nइंटरव्यूर: और 'Milk' का?\nपप्पू: दूध!\nइंटरव्यूर: और 'Exit' का?\nपप्पू: बाहर!"
        ),
        "Doctor" to listOf(
            "डॉक्टर: आपका वजन कितना है?\nमरीज: चश्मे के साथ 70 किलो।\nडॉक्टर: और बिना चश्मे के?\nमरीज: वो मुझे दिखता ही नहीं!",
            "मरीज: डॉक्टर साहब, इस फल को खाने से क्या होगा?\nडॉक्टर: कुछ नहीं होगा, बस इसे धोकर खाना!\nमरीज: क्यों?\nडॉक्टर: क्योंकि ये प्लास्टिक का है!"
        ),
        "Husband-Wife" to listOf(
            "पत्नी: अजी सुनते हो, शादी से पहले तो आप मुझे बहुत गिफ्ट देते थे, अब क्या हुआ?\nपति: कभी किसी ने मछली पकड़ने के बाद उसे चारा खिलाया है!",
            "पत्नी: अगर मैं खो गई तो आप क्या करोगे?\nपति: मैं अखबार में इस्तेहार दूंगा।\nपत्नी: क्या लिखोगे?\nपति: जिसे मिले वो रखे!"
        ),
        "General" to listOf(
            "एक बकरी ने शेर को टक्कर मार दी।\nशेर गुस्से में: तुम्हारी हिम्मत कैसे हुई?\nबकरी: भाई, हेलमेट पहना था इसलिए बच गई, वरना आज तो काम तमाम था!",
            "समोसे ने जलेबी से कहा: तुम्हारे पास बहुत मिठास है।\nजलेबी: पर तुम्हारे पास आलू का गरम स्वभाव है!"
        )
    )

    private val offlineFallbackEnglish = mapOf(
        "Teacher-Student" to listOf(
            "Teacher: Why are you late to class today?\nStudent: Because of the sign down the road.\nTeacher: What did the sign say?\nStudent: 'School Ahead, Go Slow'!",
            "Teacher: If you had 10 chocolates and someone asked for 2, how many would you have left?\nStudent: 10, because I would say NO!",
            "Teacher: Give me an example of an active verb.\nStudent: Running.\nTeacher: Good. Now a passive one.\nStudent: Sleeping!",
            "Teacher: How can we prevent diseases caused by biting insects?\nStudent: Don't bite them!"
        ),
        "Pappu" to listOf(
            "Pappu called the operator: 'My phone is not working!'\nOperator: 'Is the plug in?'\nPappu: 'Yes, but the socket is in the other room, so I used 5 extension cords!'",
            "Interviewer: Tell me your strengths.\nPappu: I can complete a 1000-piece puzzle in just 2 hours!\nInterviewer: Wow, that's impressive!\nPappu: Yeah, especially since the box says 3-5 years!",
            "Pappu bought new shoes: 'Mom, these shoes hurt my feet.'\nMom: 'You wore them on the wrong feet!'\nPappu: 'But Mom, these are the only feet I have!'"
        ),
        "Doctor" to listOf(
            "Doctor: You need to walk 5 miles a day for your health.\nPatient 3 months later: Doctor, I've walked 450 miles, but I'm lost!",
            "Patient: Doctor, help me! I think I'm invisible!\nDoctor: Who said that? Next patient, please!",
            "Doctor: Your cough sounds much better today.\nPatient: It should be, I've been practicing all night!",
            "Patient: Doctor, my leg hurts when I touch it.\nDoctor: Simple, don't touch it!"
        ),
        "Husband-Wife" to listOf(
            "Wife: Let's go to a fancy restaurant tonight.\nHusband: Sure, put on your shoes, we are going to McDonald's!",
            "Wife: Am I looking fat in this dress?\nHusband: No, not at all, the dress is looking small!",
            "Wife: Our new neighbor always kisses his wife when he leaves for work. Why don't you do that?\nHusband: But honey, I don't even know her that well!"
        ),
        "General" to listOf(
            "My wife told me to stop impersonating a flamingo.\nI had to put my foot down!",
            "Why don't scientists trust atoms?\nBecause they make up everything!"
        )
    )

    init {
        offlineFallbackHindi.forEach { (cat, list) ->
            apiJokesHindi[cat] = list
        }
        offlineFallbackEnglish.forEach { (cat, list) ->
            apiJokesEnglish[cat] = list
        }
    }

    fun fetchMore(category: String, language: String) {
        val jobKey = "${language}_${category}"
        activeJobs[jobKey]?.cancel()

        activeJobs[jobKey] = viewModelScope.launch {
            isLoading = true
            try {
                val newItems = mutableListOf<String>()
                withContext(Dispatchers.IO) {
                    if (language == "Hindi") {
                        // Hindi: Append from local extra pool to guarantee good jokes
                        val extraList = extraHindiJokesPool[category] ?: emptyList()
                        if (extraList.isNotEmpty()) {
                            newItems.addAll(extraList.shuffled().take(2))
                        }
                    } else {
                        // English: Fetch from official English joke API
                        repeat(2) {
                            if (!isActive) return@repeat
                            val joke = fetchFromEnglishJokeApi()
                            if (joke != null && joke.isNotBlank() && !newItems.contains(joke)) {
                                newItems.add(joke)
                            }
                        }
                    }
                }

                if (newItems.isNotEmpty()) {
                    if (language == "Hindi") {
                        val current = apiJokesHindi[category] ?: emptyList()
                        apiJokesHindi[category] = (current + newItems).distinct()
                    } else {
                        val current = apiJokesEnglish[category] ?: emptyList()
                        apiJokesEnglish[category] = (current + newItems).distinct()
                    }
                }
            } catch (e: Exception) {
                Log.e("JokesViewModel", "Error fetching jokes for $jobKey: ${e.message}")
            } finally {
                isLoading = false
                activeJobs.remove(jobKey)
            }
        }
    }

    private fun fetchFromEnglishJokeApi(): String? {
        return try {
            val url = URL("https://official-joke-api.appspot.com/random_joke")
            val connection = url.openConnection() as HttpURLConnection
            connection.requestMethod = "GET"
            connection.connectTimeout = 4000
            connection.readTimeout = 4000
            if (connection.responseCode == HttpURLConnection.HTTP_OK) {
                val response = connection.inputStream.bufferedReader().readText()
                val json = JSONObject(response)
                val setup = json.optString("setup")
                val punchline = json.optString("punchline")
                if (setup.isNotBlank() && punchline.isNotBlank()) {
                    "$setup\n\n$punchline"
                } else null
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
