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
fun JokesKeyboard(
    onJokeClick: (String) -> Unit,
    onBack: () -> Unit,
    textColor: Color,
    viewModel: JokesViewModel,
    heightScale: Float = 1.0f
) {
    val jokesData = mapOf(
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
        )
    )

    var selectedCategory by remember { mutableStateOf(jokesData.keys.first()) }

    Column(modifier = Modifier.fillMaxWidth().height((280 * heightScale).dp).padding(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.AutoMirrored.Filled.ArrowBack, 
                null, 
                tint = textColor, 
                modifier = Modifier.size(20.dp).clickable { onBack() }
            )
            Spacer(Modifier.width(12.dp))
            Text("Jokes", color = textColor, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        }
        
        Spacer(Modifier.height(12.dp))

        // Category Row
        LazyRow(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(jokesData.keys.size) { index ->
                val category = jokesData.keys.elementAt(index)
                val isSelected = category == selectedCategory
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (isSelected) Color(0xFFFF9800).copy(0.15f) else textColor.copy(0.05f))
                        .clickable { selectedCategory = category }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = category,
                        color = if (isSelected) Color(0xFFFF9800) else textColor.copy(0.6f),
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }

        Spacer(Modifier.height(4.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 8.dp)
        ) {
            val hardcodedList = jokesData[selectedCategory] ?: emptyList()
            val apiList = viewModel.apiJokes[selectedCategory] ?: emptyList()
            val combinedList = hardcodedList + apiList

            items(combinedList.size) { index ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(textColor.copy(0.04f))
                        .border(0.5.dp, textColor.copy(0.05f), RoundedCornerShape(12.dp))
                        .clickable { onJokeClick(combinedList[index]) }
                        .padding(14.dp)
                ) {
                    Text(combinedList[index], color = textColor, fontSize = 14.sp)
                }
            }

            // Fetch More button for Jokes
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFFF9800).copy(0.05f))
                        .border(1.dp, Color(0xFFFF9800).copy(0.1f), RoundedCornerShape(12.dp))
                        .clickable(enabled = !viewModel.isLoading) { 
                            viewModel.fetchMore(selectedCategory) 
                        }
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (viewModel.isLoading) "Fetching more jokes..." else "✨ Fetch More $selectedCategory Jokes",
                        color = Color(0xFFFF9800),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
