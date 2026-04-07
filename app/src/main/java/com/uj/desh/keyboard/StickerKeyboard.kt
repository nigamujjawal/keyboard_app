package com.uj.desh.keyboard

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import coil.compose.AsyncImage

/**
 * Sticker Keyboard View using Tenor API.
 */
@Composable
fun StickerKeyboard(
    textColor: Color,
    onStickerClick: (Uri, String) -> Unit,
    onBack: () -> Unit,
    viewModel: StickerViewModel? = null
) {
    val stickerViewModel = viewModel ?: remember { StickerViewModel() }
    var isSearching by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(280.dp)
            .padding(4.dp)
    ) {
        // Search Header (Matches GifKeyboard style)
        Row(
            modifier = Modifier.fillMaxWidth().height(32.dp).padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.AutoMirrored.Filled.ArrowBack,
                null,
                tint = textColor.copy(0.6f),
                modifier = Modifier.size(20.dp).clickable { 
                    if (isSearching) isSearching = false else onBack()
                }
            )
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(28.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(textColor.copy(0.05f))
                    .padding(horizontal = 12.dp)
                    .clickable { isSearching = true },
                contentAlignment = Alignment.CenterStart
            ) {
                if (stickerViewModel.searchQuery.isEmpty()) {
                    Text("Search Stickers", color = textColor.copy(0.4f), fontSize = 12.sp)
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(stickerViewModel.searchQuery, color = textColor, fontSize = 12.sp, modifier = Modifier.weight(1f))
                        Icon(
                            Icons.Default.Close, 
                            null, 
                            tint = textColor.copy(0.5f), 
                            modifier = Modifier.size(16.dp).clickable { 
                                stickerViewModel.searchStickers("")
                                isSearching = false 
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))
            Text("Tenor", color = textColor.copy(0.4f), fontSize = 9.sp)
        }

        Spacer(modifier = Modifier.height(4.dp))

        if (stickerViewModel.isLoading && stickerViewModel.stickerUrls.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("Loading Stickers...", color = textColor.copy(0.5f), fontSize = 12.sp)
            }
        } else if (!isSearching) {
            // Sticker Grid
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                modifier = Modifier.weight(1f).padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(stickerViewModel.stickerUrls.size) { index ->
                    val (url, desc) = stickerViewModel.stickerUrls[index]
                    Box(
                        modifier = Modifier
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(textColor.copy(0.05f))
                            .clickable { onStickerClick(url.toUri(), desc) },
                        contentAlignment = Alignment.Center
                    ) {
                        AsyncImage(
                            model = url,
                            contentDescription = desc,
                            modifier = Modifier.fillMaxSize().padding(4.dp),
                            contentScale = ContentScale.Fit
                        )
                    }
                }
            }

            // Tag row at bottom (like GifKeyboard)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Love", "Happy", "Sad", "Funny", "Confused", "Wow", "Bye", "Angry", "Cute").forEach { tag ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(textColor.copy(0.1f))
                            .clickable { stickerViewModel.searchStickers(tag) }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(tag, color = textColor, fontSize = 11.sp)
                    }
                }
            }
        } else {
            // Searching Mode: Lock the keyboard to the very bottom
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
                EnglishKeyboard(
                    onKeyPress = { stickerViewModel.searchStickers(stickerViewModel.searchQuery + it) },
                    isShiftActive = false,
                    onShiftChange = {},
                    onDelete = { 
                        if(stickerViewModel.searchQuery.isNotEmpty()) {
                            stickerViewModel.searchStickers(stickerViewModel.searchQuery.substring(0, stickerViewModel.searchQuery.length - 1))
                        }
                    },
                    onSpace = { stickerViewModel.searchStickers(stickerViewModel.searchQuery + " ") },
                    onEnter = { isSearching = false },
                    onSymbols = {},
                    onLanguageSwitch = {},
                    keyColor = Color.White,
                    textColor = Color.Black,
                    funcKeyColor = Color(0xFFDADCE0),
                    onFeedback = {},
                    showBorders = true
                )
            }
        }
    }
}
