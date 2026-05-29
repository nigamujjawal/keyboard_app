package com.uj.desh.keyboard

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun ClipboardKeyboard(
    textColor: Color,
    onItemClick: (String) -> Unit,
    onBack: () -> Unit,
    context: Context,
    funcKeyColor: Color,
    viewModel: ClipboardHistoryViewModel? = null,
    heightScale: Float = 1.0f,
    keyboardHeight: androidx.compose.ui.unit.Dp = (280 * heightScale).dp
) {
    val historyItems = viewModel?.history ?: remember { mutableStateListOf<String>() }
    val pinnedItems = viewModel?.pinned ?: remember { mutableStateListOf<String>() }
 
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(keyboardHeight)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        // Title Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    null,
                    tint = textColor.copy(0.8f),
                    modifier = Modifier
                        .size(24.dp)
                        .clickable { onBack() }
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = "Clipboard", 
                    color = textColor, 
                    fontWeight = FontWeight.Bold, 
                    fontSize = 20.sp
                )
            }
            
            if (historyItems.isNotEmpty()) {
                Text(
                    text = "Clear All", 
                    color = GboardTeal, 
                    fontSize = 13.sp, 
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { viewModel?.clearHistory() }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (historyItems.isEmpty() && pinnedItems.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.AutoMirrored.Filled.Assignment, 
                        null, 
                        tint = textColor.copy(0.1f), 
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Your clipboard history is empty", 
                        color = textColor.copy(0.4f), 
                        fontSize = 14.sp
                    )
                    Text(
                        "Copied text will appear here", 
                        color = textColor.copy(0.4f), 
                        fontSize = 12.sp
                    )
                }
            }
        } else {
            Column(modifier = Modifier.weight(1f)) {
                // 1. Pinned Text Section (if there are pinned items)
                if (pinnedItems.isNotEmpty()) {
                    Text(
                        text = "Pinned Text",
                        color = textColor.copy(0.6f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                    
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(pinnedItems.size) { index ->
                            val text = pinnedItems[index]
                            Box(
                                modifier = Modifier
                                    .width(150.dp)
                                    .height(72.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(textColor.copy(0.04f))
                                    .border(1.dp, textColor.copy(0.12f), RoundedCornerShape(8.dp))
                                    .clickable { onItemClick(text) }
                                    .padding(8.dp)
                            ) {
                                // Pin icon in top right
                                Icon(
                                    imageVector = Icons.Default.PushPin,
                                    contentDescription = "Unpin",
                                    tint = textColor.copy(0.7f),
                                    modifier = Modifier
                                        .size(16.dp)
                                        .align(Alignment.TopEnd)
                                        .rotate(45f)
                                        .clickable { viewModel?.unpinItem(text) }
                                )
                                
                                // Text at the bottom/start
                                Text(
                                    text = text,
                                    color = textColor,
                                    fontSize = 13.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .fillMaxWidth()
                                        .padding(end = 16.dp) // Leave space for pin icon area
                                )
                            }
                        }
                    }
                }

                // 2. History Section
                if (historyItems.isNotEmpty()) {
                    Text(
                        text = "History",
                        color = textColor.copy(0.6f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                    
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 8.dp)
                    ) {
                        items(historyItems.size) { index ->
                            val text = historyItems[index]
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(textColor.copy(0.04f))
                                    .border(1.dp, textColor.copy(0.12f), RoundedCornerShape(8.dp))
                                    .clickable { onItemClick(text) }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = text, 
                                    color = textColor, 
                                    fontSize = 14.sp, 
                                    maxLines = 2, 
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    IconButton(
                                        onClick = { viewModel?.pinItem(text) },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.PushPin,
                                            contentDescription = "Pin",
                                            tint = textColor.copy(0.4f),
                                            modifier = Modifier.size(16.dp).rotate(45f)
                                        )
                                    }
                                    IconButton(
                                        onClick = { viewModel?.deleteItem(text) },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Delete",
                                            tint = textColor.copy(0.4f),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
