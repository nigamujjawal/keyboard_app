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
    var selectedLanguage by remember { mutableStateOf("Hindi") }

    val categories = remember(selectedLanguage) {
        if (selectedLanguage == "Hindi") {
            viewModel.apiJokesHindi.keys.toList()
        } else {
            viewModel.apiJokesEnglish.keys.toList()
        }
    }

    var selectedCategory by remember(selectedLanguage, categories) {
        mutableStateOf(categories.firstOrNull() ?: "Teacher-Student")
    }

    val combinedList = if (selectedLanguage == "Hindi") {
        viewModel.apiJokesHindi[selectedCategory] ?: emptyList()
    } else {
        viewModel.apiJokesEnglish[selectedCategory] ?: emptyList()
    }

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
                    tint = textColor, 
                    modifier = Modifier.size(20.dp).clickable { onBack() }
                )
                Spacer(Modifier.width(12.dp))
                Text("Jokes", color = textColor, fontWeight = FontWeight.Bold, fontSize = 18.sp)

                Spacer(Modifier.width(16.dp))

                // Language Switcher
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(textColor.copy(0.05f))
                        .padding(2.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    listOf("Hindi", "English").forEach { lang ->
                        val isLangSelected = selectedLanguage == lang
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (isLangSelected) Color(0xFFFF9800) else Color.Transparent)
                                .clickable { selectedLanguage = lang }
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = if (lang == "Hindi") "हिन्दी" else "English",
                                color = if (isLangSelected) Color.White else textColor.copy(0.6f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
        
        Spacer(Modifier.height(12.dp))

        // Category Row
        LazyRow(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(categories.size) { index ->
                val category = categories[index]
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

            // Fetch More button for Jokes in both languages
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFFF9800).copy(0.05f))
                        .border(1.dp, Color(0xFFFF9800).copy(0.1f), RoundedCornerShape(12.dp))
                        .clickable(enabled = !viewModel.isLoading) { 
                            viewModel.fetchMore(selectedCategory, selectedLanguage) 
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
