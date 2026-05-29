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
    var selectedLanguage by remember { mutableStateOf("Hindi") }

    val categories = remember(selectedLanguage) {
        if (selectedLanguage == "Hindi") {
            viewModel.apiShayarisHindi.keys.toList()
        } else {
            viewModel.apiShayarisEnglish.keys.toList()
        }
    }

    var selectedCategory by remember(selectedLanguage, categories) {
        mutableStateOf(categories.firstOrNull() ?: "Love")
    }

    val combinedList = if (selectedLanguage == "Hindi") {
        viewModel.apiShayarisHindi[selectedCategory] ?: emptyList()
    } else {
        viewModel.apiShayarisEnglish[selectedCategory] ?: emptyList()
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
                    tint = textColor.copy(0.6f), 
                    modifier = Modifier.size(20.dp).clickable { onBack() }
                )
                Spacer(Modifier.width(12.dp))
                Text("Shayari", color = textColor, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                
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
                                .background(if (isLangSelected) Color(0xFFE91E63) else Color.Transparent)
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
            
            // Icon to indicate the category section
            Icon(Icons.Default.AutoStories, null, tint = Color(0xFFE91E63).copy(0.6f), modifier = Modifier.size(20.dp))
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

            // Load More button (Except for Funny category)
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
                                viewModel.fetchMore(selectedCategory, selectedLanguage) 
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
