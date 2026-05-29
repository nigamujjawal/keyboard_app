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

class ShayariViewModel : ViewModel() {

    var apiShayarisHindi = mutableStateMapOf<String, List<String>>()
        private set

    var apiShayarisEnglish = mutableStateMapOf<String, List<String>>()
        private set

    var isLoading by mutableStateOf(false)
        private set

    private val activeJobs = mutableMapOf<String, Job>()

    private val categoryMapping = mapOf(
        "Love"         to "love",
        "Sad"          to "sad",
        "Attitude"     to "attitude",
        "Dosti"        to "success",
        "Motivational" to "success",
        "Life"         to "love"
    )

    private val offlineFallbackHindi = mapOf(
        "Love" to listOf(
            "नसीब में कुछ रिश्ते अजब होते है,\nजो दिल को छू ले वो लोग भी गजब होते है।",
            "हजारों राहें बदलती है पर मन्जिल एक ही होती है,\nदिल बदलता है पर प्यार एक ही होता है।",
            "मेरे दिल की धड़कन तुम हो, मेरी हर सांस में बसी तुम हो।",
            "तुम हँसो तो खुशी मुझे होती है, तुम रूठो तो आँखें मेरी रोती हैं।",
            "मोहब्बत तो सिर्फ एक एहसास है, जिससे मिल जाए वो खास है।",
            "दिल का हाल बताना नहीं आता,\nहमें किसी को सताना नहीं आता,\nबस एक बार देख कर मुस्कुरा देना,\nक्योंकि हमें अपनी मोहब्बत छुपाना नहीं आता।",
            "धड़कन मेरी तुमसे है, मेरी हर खुशी तुमसे है।",
            "सच्चा प्यार कभी मरता नहीं, वह समय के साथ और गहरा होता जाता है।",
            "आँखों में तुम्हारी खो जाते हैं,\nहम खुद को भूल जाते हैं।",
            "तेरी यादों के बिना जिंदगी अधूरी है,\nतू मिल जाए तो हर ख्वाब पूरी है।"
        ),
        "Sad" to listOf(
            "ख्वाहिशें भला पूरी कहाँ होती है,\nफिर भी हम उम्मीदें कहाँ छोड़ते है।",
            "कहाँ मिलता है कोई समझने वाला,\nजो भी मिलता है समझा के चला जाता है।",
            "वो छोड़ गए हमें उस मोड़ पर, जहाँ से कोई रास्ता नहीं जाता।",
            "दर्द की भी अपनी एक अदा है, ये सहने वालों पर फिदा है।",
            "अकेले रहना सीख लिया मैंने, क्योंकि यहाँ कोई किसी का नहीं होता।",
            "टूट जाता है दिल जब कोई अपना दूर चला जाता है।",
            "रोती हुई आँखें कभी झूठ नहीं बोलतीं।",
            "वक्त ने कैसा सितम ढा दिया,\nजिसे सबसे ज्यादा चाहा, उसी ने भुला दिया।",
            "खामोशी ही सबसे बेहतर जवाब है,\nहर किसी को हर बात समझाई नहीं जाती।",
            "दिल में छुपा रखा है दर्द पुराना,\nआसान नहीं है इसे दुनिया को दिखाना।"
        ),
        "Attitude" to listOf(
            "हम अपना अंदाज नहीं बदलते,\nक्योंकि हमारी शख्सियत ही हमारी पहचान है।",
            "शेर के पाँव में अगर कांटा चुभ जाए,\nतो इसका मतलब ये नहीं कि अब कुत्ते राज करेंगे।",
            "हम थोड़े चुप क्या हुए, लोगों ने तो हमें बेसहारा समझ लिया।",
            "नाम बनाओ ऐसा कि दुनिया याद रखे,\nकाम करो ऐसा कि इतिहास बन जाए।",
            "हमारा तो अंदाज ही कुछ ऐसा है,\nकि हम दुश्मनों को भी हंसकर हरा देते हैं।",
            "दुनिया क्या सोचेगी, ये हम नहीं सोचते।",
            "हमारी खामोशी को हमारी कमजोरी मत समझना।",
            "हम अकेले ही काफी हैं, महफिल सजाने के लिए।",
            "रूठने वाले रूठते रहें, हमें मनाने की आदत नहीं।",
            "हमारी हस्ती भी कुछ खास है, जो हमसे मिलता है वो याद रखता है।"
        ),
        "Dosti" to listOf(
            "जिन्दगी का सफर यूँ ही कट जायेगा,\nकोई अपना सा मिल जाये तो गम भी बट जायेगा।",
            "दोस्ती वो नहीं जो जान देती है,\nदोस्ती वो है जो मुस्कान देती है।",
            "सच्चा दोस्त वही है जो सब कुछ जानते हुए भी आपका साथ न छोड़े।",
            "मिले जो गम तुम्हें बाँट लेंगे हम,\nदोस्ती की ये वफ़ा याद रखेंगे हम।",
            "दोस्ती एक प्यारा सा तोहफा है,\nइसे दिल से संभाल कर रखना।",
            "दोस्त कभी पुराना नहीं होता, बस यादें ताजा होती हैं।",
            "जिंदगी की राहों में दोस्त ही तो सहारा होते हैं।",
            "सच्ची दोस्ती कभी खत्म नहीं होती,\nचाहे कितनी भी दूरियां आ जाएं।",
            "तेरे जैसा यार कहाँ, कहाँ ऐसा याराना।",
            "मुसीबत में जो काम आए, वही सच्चा यार है।"
        ),
        "Motivational" to listOf(
            "लहरों से डरकर नौका पार नहीं होती,\nकोशिश करने वालों की कभी हार नहीं होती।",
            "मंजिलें उन्हीं को मिलती हैं, जिनके सपनों में जान होती है।",
            "उठो, जागो और तब तक मत रुको,\nजब तक लक्ष्य की प्राप्ति न हो जाए।",
            "कठिन समय में भी मुस्कुराना सीखो,\nयही सफलता की सबसे बड़ी सीढ़ी है।",
            "खुद पर विश्वास रखो, तुम कुछ भी कर सकते हो।",
            "हार से डरना मत, हार ही जीत का पहला रास्ता है।",
            "मेहनत इतनी खामोशी से करो,\nकि सफलता शोर मचा दे।",
            "जो मुस्कुरा रहा है, उसे दर्द ने पाला होगा।",
            "सपने वो नहीं जो हम सोते हुए देखते हैं,\nसपने वो हैं जो हमें सोने नहीं देते।",
            "वक़्त बदलता है, बस मेहनत जारी रखो।"
        ),
        "Life" to listOf(
            "जिंदगी एक सफर है सुहाना,\nयहाँ कल क्या हो किसने जाना।",
            "जिंदगी में खुश रहना सीखो,\nक्योंकि हर दिन एक नया अवसर लेकर आता है।",
            "जिंदगी आसान नहीं होती, इसे आसान बनाना पड़ता है।",
            "वक्त हर जख्म को भर देता है,\nबस थोड़ा सा सब्र करना पड़ता है।",
            "जिंदगी की सबसे बड़ी सीख: कभी हार मत मानो।",
            "खुशी छोटी-छोटी चीजों में छिपी होती है।",
            "जिंदगी जीने के दो ही तरीके हैं:\nजो पसंद है उसे हासिल करो या जो हासिल है उसे पसंद करो।",
            "कल की चिंता में आज को मत खोओ।",
            "वक्त बहुत कीमती है, इसे सही जगह इस्तेमाल करो।",
            "जिंदगी का हर पल खास है, इसे खुशी से जियो।"
        ),
        "Funny" to listOf(
            "शादी वो लड्डू है जो खाए वो पछताए,\nजो न खाए वो भी पछताए।",
            "अगर नशा करना ही है तो मेहनत का करो,\nबीमारी भी कामयाबी वाली आएगी!",
            "टीचर: बताओ, शेर को हिंदी में क्या कहते हैं?\nछात्र: अपनी बीवी का पति!",
            "पप्पू: दूध का असली मालिक कौन है?\nमम्मी: गाय!\nपप्पू: नहीं, भैंस, क्योंकि गाय तो बस दूध देती है।",
            "अरे हम तो हंसते हैं दूसरों को हंसाने के लिए,\nवरना हमारे दिल में भी कम दर्द नहीं है!",
            "जिंदगी में बस दो ही चीजें सबसे प्यारी हैं:\nएक सोने को मिल जाए और दूसरा जगाने वाला न हो।",
            "पप्पू ने डॉक्टर से पूछा: वजन कम करने की कोई आसान दवा है?\nडॉक्टर: बस रोज अपनी गर्दन बाएं से दाएं घुमाएं।\nपप्पू: कब?\nडॉक्टर: जब कोई खाने को पूछे!",
            "शादी के बाद पति सिर्फ दो ही सूरतों में खुश रहता है:\nजब टीवी चल रहा हो या पत्नी सो रही हो।",
            "अक्ल बादाम खाने से नहीं, ठोकर खाने से आती है।"
        )
    )

    val offlineFallbackEnglish = mapOf(
        "Love" to listOf(
            "Dil ke paas aapka ghar bana liya,\nTaqdeer ki lakeeron mein aapka naam likh liya.",
            "You are the beat of my heart, the light of my soul,\nWithout you, my love, I am never whole.",
            "Mohabbat hai tumse is kadar,\nHar lamha dil ko rehta hai tera hi intezar.",
            "Your smile is my happiness, your tears are my pain,\nLoving you is like walking in sweet summer rain.",
            "A drop of love can change a lifetime,\nBeing with you is truly sublime.",
            "My love for you grows with each passing day.",
            "You are my forever and always.",
            "Hold my hand and I will go anywhere with you.",
            "In your arms is the only place I want to be.",
            "Your love is the best part of my life."
        ),
        "Sad" to listOf(
            "Khwahishein to adhuri hi reh jaati hain,\nHar baar bas yaadein hi rula jaati hain.",
            "They left me at a crossroad where no path goes,\nLife is full of thorns now, no longer a rose.",
            "Dard ki bhi apni ek khoobsurat shakhsiyat hai,\nYeh usi par fida hota hai jo iska aadi hota hai.",
            "Sometimes the eyes cry silently from inside,\nWith a smile on the face and secrets to hide.",
            "Some broken hearts can never heal,\nNo matter how normal they try to feel.",
            "The hardest part is pretending to be okay.",
            "Memories are the only things left behind.",
            "Sometimes silence speaks louder than words.",
            "I built a wall around my heart to save it from pain.",
            "Pain makes you stronger, tears make you braver."
        ),
        "Attitude" to listOf(
            "Hum apna andaz nahi badalte,\nHumari shakhsiyat hi humari pehchan hai.",
            "If a lion takes a step back, it doesn't mean he is afraid,\nIt means he is preparing for a majestic jump.",
            "Success is the best revenge,\nMy silence is my power, not my weakness.",
            "Love me or hate me, I'm still gonna shine,\nYour opinion doesn't change what is mine.",
            "A champion is defined not by their wins,\nBut by how they rise after their falls.",
            "My attitude is based on how you treat me.",
            "I am not perfect, but I am unique.",
            "Born to stand out, not to fit in.",
            "Your style defines you, my attitude rules me.",
            "I don't race with anyone, I run my own path."
        ),
        "Dosti" to listOf(
            "Dosti ki hai to nibhana sikho,\nHar mod par muskurana sikho.",
            "A true friend is the greatest blessing of life,\nSomeone who stays in both joy and strife.",
            "Dosti ek pyara sa rishta hai jo dil se banta hai,\nYeh woh phool hai jo har mausam mein khilta hai.",
            "Walking with a friend in the dark is better\nThan walking alone in the bright light.",
            "Dear friend, your smile is my strength,\nI will walk with you to any length.",
            "A friend is someone who knows all about you and still loves you.",
            "Friends are the family we choose for ourselves.",
            "Dosti mein no sorry, no thank you!",
            "True friendship never ends, it just gets stronger.",
            "Thank you for being my constant support, buddy."
        ),
        "Motivational" to listOf(
            "Don't limit your challenges, challenge your limits.",
            "The only way to do great work is to love what you do.",
            "Believe you can and you're halfway there.",
            "Difficulties in life don't come to destroy you,\nBut to help you realize your hidden potential.",
            "Success is not final, failure is not fatal:\nIt is the courage to continue that counts.",
            "Do something today that your future self will thank you for.",
            "Dream big, work hard, stay focused.",
            "Every day is a new beginning. Take a deep breath and start again.",
            "Your limit is only your imagination.",
            "Push yourself, because no one else is going to do it for you."
        ),
        "Life" to listOf(
            "Life is what happens when you're busy making other plans.",
            "In the end, it's not the years in your life that count,\nIt's the life in your years.",
            "Life is short, live it. Love is rare, grab it.",
            "Enjoy the little things in life, for one day you may look back\nAnd realize they were the big things.",
            "Life isn't about finding yourself. Life is about creating yourself.",
            "Change is the only constant in life.",
            "Life is like a bicycle. To keep your balance, you must keep moving.",
            "Be happy for this moment. This moment is your life.",
            "Live life to the fullest, and focus on the positive.",
            "Life is a one-time offer, use it well."
        ),
        "Funny" to listOf(
            "I asked my friend: 'What is true love?'\nHe replied: 'Sharing your Wi-Fi password!'",
            "Teacher: What is the chemical formula for water?\nStudent: H-I-J-K-L-M-N-O!\nTeacher: What is that?\nStudent: You said H to O!",
            "My wallet is like an onion,\nOpening it makes me cry!",
            "Pappu: Mom, why do birds fly south for winter?\nMom: Because it's too far to walk!",
            "Behind every successful man is a surprised mother-in-law!",
            "I'm not lazy, I'm just on energy-saving mode.",
            "A bank is a place that will lend you money if you can prove\nThat you don't need it.",
            "I told my doctor that I broke my arm in two places.\nHe told me to stop going to those places!",
            "My bed is a magical place where I suddenly remember\nEverything I was supposed to do."
        )
    )

    init {
        offlineFallbackHindi.forEach { (cat, list) ->
            apiShayarisHindi[cat] = list
        }
        offlineFallbackEnglish.forEach { (cat, list) ->
            apiShayarisEnglish[cat] = list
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
                        val apiCategory = categoryMapping[category]
                        if (apiCategory != null) {
                            repeat(3) {
                                if (!isActive) return@repeat
                                val quote = fetchFromHindiApi(apiCategory)
                                if (quote != null && quote.isNotBlank() && !newItems.contains(quote)) {
                                    newItems.add(quote)
                                }
                            }
                        }
                    } else {
                        // Fetch from English API
                        repeat(3) {
                            if (!isActive) return@repeat
                            val quote = fetchFromEnglishApi()
                            if (quote != null && quote.isNotBlank() && !newItems.contains(quote)) {
                                newItems.add(quote)
                            }
                        }
                    }
                }

                if (newItems.isNotEmpty()) {
                    if (language == "Hindi") {
                        val current = apiShayarisHindi[category] ?: emptyList()
                        apiShayarisHindi[category] = (current + newItems).distinct()
                    } else {
                        val current = apiShayarisEnglish[category] ?: emptyList()
                        apiShayarisEnglish[category] = (current + newItems).distinct()
                    }
                }
            } catch (e: Exception) {
                Log.e("ShayariViewModel", "Error fetching shayaris for $jobKey: ${e.message}")
            } finally {
                isLoading = false
                activeJobs.remove(jobKey)
            }
        }
    }

    private fun fetchFromHindiApi(category: String): String? {
        return try {
            val url = URL("https://hindi-quotes.vercel.app/random/$category")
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

    private fun fetchFromEnglishApi(): String? {
        return try {
            val url = URL("https://dummyjson.com/quotes/random")
            val connection = url.openConnection() as HttpURLConnection
            connection.requestMethod = "GET"
            connection.connectTimeout = 4000
            connection.readTimeout = 4000
            if (connection.responseCode == HttpURLConnection.HTTP_OK) {
                val response = connection.inputStream.bufferedReader().readText()
                val json = JSONObject(response)
                val quote = json.optString("quote")
                val author = json.optString("author")
                if (quote.isNotBlank()) {
                    "$quote\n— $author"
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
