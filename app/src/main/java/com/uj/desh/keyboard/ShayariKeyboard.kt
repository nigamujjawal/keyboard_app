package com.uj.desh.keyboard

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun ShayariKeyboard(
    onShayariClick: (String) -> Unit,
    onBack: () -> Unit,
    textColor: Color,
    viewModel: ShayariViewModel,
    heightScale: Float = 1.0f
) {
    val shayariData = mapOf(
        "Love" to listOf(
            "नसीब में कुछ रिश्ते अजब होते है,\nजो दिल को छू ले वो लोग भी गजब होते है।",
            "हजारों राहें बदलती है पर मन्जिल एक ही होती है,\nदिल बदलता है पर प्यार एक ही होता है।",
            "मेरे दिल की धड़कन तुम हो, मेरी हर सांस में बसी तुम हो।",
            "तुम हँसो तो खुशी मुझे होती है, तुम रूठो तो आँखें मेरी रोती हैं।",
            "मोहब्बत तो सिर्फ एक एहसास है, जिससे मिल जाए वो खास है।"
        ),
        "Sad" to listOf(
            "ख्वाहिशें भला पूरी कहाँ होती है,\nफिर भी हम उम्मीदें कहाँ छोड़ते है।",
            "कहाँ मिलता है कोई समझने वाला,\nजो भी मिलता है समझा के चला जाता है।",
            "वो छोड़ गए हमें उस मोड़ पर, जहाँ से कोई रास्ता नहीं जाता।",
            "दर्द की भी अपनी एक अदा है, ये सहने वालों पर फिदा है।",
            "अकेले रहना सीख लिया मैंने, क्योंकि यहाँ कोई किसी का नहीं होता।"
        ),
        "Attitude" to listOf(
            "हम अपना अंदाज नहीं बदलते,\nक्योंकि हमारी शख्सियत ही हमारी पहचान है।",
            "शेर के पाँव में अगर कांटा चुभ जाए,\nतो इसका मतलब ये नहीं कि अब कुत्ते राज करेंगे।",
            "हम थोड़े चुप क्या हुए, लोगों ने तो हमें बेसहारा समझ लिया।",
            "नाम बनाओ ऐसा कि दुनिया याद रखे,\nकाम करो ऐसा कि इतिहास बन जाए।"
        ),
        "Dosti" to listOf(
            "जिन्दगी का सफर यूँ ही कट जायेगा,\nकोई अपना सा मिल जाये तो गम भी बट जायेगा।",
            "दोस्ती वो नहीं जो जान देती है,\nदोस्ती वो है जो मुस्कान देती है।",
            "सच्चा दोस्त वही है जो सब कुछ जानते हुए भी आपका साथ न छोड़े।",
            "मिले जो गम तुम्हें बाँट लेंगे हम,\nदोस्ती की ये वफ़ा याद रखेंगे हम।"
        ),
        "Funny" to listOf(
            "शादी वो लड्डू है जो खाए वो पछताए,\nजो न खाए वो भी पछताए।",
            "अगर नशा करना ही है तो मेहनत का करो,\nबीमारी भी कामयाबी वाली आएगी!",
            "टीचर: बताओ, शेर को हिंदी में क्या कहते हैं?\nछात्र: अपनी बीवी का पति!",
            "पप्पू: दूध का असली मालिक कौन है?\nमम्मी: गाय!\nपप्पू: नहीं, भैंस, क्योंकि गाय तो बस दूध देती है।"
        )
    )

    var selectedCategory by remember { mutableStateOf(shayariData.keys.first()) }

    Column(modifier = Modifier.fillMaxWidth().height((280 * heightScale).dp).padding(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack, 
                    null, 
                    tint = textColor.copy(0.6f), 
                    modifier = Modifier.size(20.dp).clickable { onBack() }
                )
                Spacer(Modifier.width(12.dp))
                Text("Shayari", color = textColor, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            }
            
            // Icon to indicate the category section
            Icon(Icons.Default.AutoStories, null, tint = Color(0xFFE91E63).copy(0.6f), modifier = Modifier.size(20.dp))
        }
        
        Spacer(Modifier.height(12.dp))

        // Category Row
        LazyRow(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(shayariData.keys.size) { index ->
                val category = shayariData.keys.elementAt(index)
                val isSelected = category == selectedCategory
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (isSelected) Color(0xFFE91E63).copy(0.15f) else textColor.copy(0.05f))
                        .clickable { selectedCategory = category }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = category,
                        color = if (isSelected) Color(0xFFE91E63) else textColor.copy(0.6f),
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }

        Spacer(Modifier.height(4.dp))

        // Shayari List
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 8.dp)
        ) {
            val hardcodedList = shayariData[selectedCategory] ?: emptyList()
            val apiList = viewModel.apiShayaris[selectedCategory] ?: emptyList()
            val combinedList = hardcodedList + apiList

            items(combinedList.size) { index ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(textColor.copy(0.04f))
                        .border(0.5.dp, textColor.copy(0.05f), RoundedCornerShape(12.dp))
                        .clickable { onShayariClick(combinedList[index]) }
                        .padding(14.dp)
                ) {
                    Text(
                        text = combinedList[index], 
                        color = textColor, 
                        fontSize = 14.sp,
                        lineHeight = 20.sp
                    )
                }
            }

            // Load More button (Except for Funny as API doesn't support it)
            if (selectedCategory != "Funny") {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFE91E63).copy(0.05f))
                            .border(1.dp, Color(0xFFE91E63).copy(0.1f), RoundedCornerShape(12.dp))
                            .clickable(enabled = !viewModel.isLoading) { 
                                viewModel.fetchMore(selectedCategory) 
                            }
                            .padding(12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (viewModel.isLoading) "Fetching more..." else "✨ Fetch More $selectedCategory Shayari",
                            color = Color(0xFFE91E63),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
