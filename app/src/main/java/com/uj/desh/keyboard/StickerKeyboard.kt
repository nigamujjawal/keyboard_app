package com.uj.desh.keyboard

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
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


@Composable
fun StickerKeyboard(
    textColor: Color,
    onStickerClick: (Uri, String, String) -> Unit,
    onBack: () -> Unit,
    viewModel: StickerViewModel = remember { StickerViewModel() },
    keyColor: Color = Color.White,
    funcKeyColor: Color = Color(0xFFDADCE0),
    heightScale: Float = 1.0f
) {
    val displayTextColor = if (textColor == Color.Unspecified) Color.Black else textColor
    val stickerUrls = viewModel.stickerUrls
    var isSearching by remember { mutableStateOf(false) }

    val context = androidx.compose.ui.platform.LocalContext.current
    val settings = remember(context) { KeyboardSettings(context) }
    var activeHeightScale by remember(heightScale) { mutableStateOf(heightScale) }
    
    DisposableEffect(context) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { p, key ->
            if (key == "keyboard_height_scale") {
                activeHeightScale = p?.getFloat(key, 1.0f) ?: 1.0f
            }
        }
        val prefs = context.getSharedPreferences("keyboard_settings", android.content.Context.MODE_PRIVATE)
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    val finalHeight = remember(activeHeightScale, isSearching) {
        if (isSearching) {
            maxOf((280 * activeHeightScale).dp, (176 * activeHeightScale + 66).dp)
        } else {
            (280 * activeHeightScale).dp
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(finalHeight)
    ) {
        // --- 1. Search Header ---
        Row(
            modifier = Modifier.fillMaxWidth().height(48.dp).padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.AutoMirrored.Filled.ArrowBack,
                null,
                tint = displayTextColor.copy(0.6f),
                modifier = Modifier.size(20.dp).clickable { 
                    if (isSearching) isSearching = false else onBack()
                }
            )
            Spacer(modifier = Modifier.width(12.dp))
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(36.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(displayTextColor.copy(0.05f))
                    .padding(horizontal = 12.dp)
                    .clickable { isSearching = true },
                contentAlignment = Alignment.CenterStart
            ) {
                if (viewModel.searchQuery.isEmpty()) {
                    Text("Search Stickers", color = displayTextColor.copy(0.4f), fontSize = 14.sp)
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(viewModel.searchQuery, color = displayTextColor, fontSize = 14.sp, modifier = Modifier.weight(1f))
                        Icon(
                            Icons.Default.Close, 
                            null, 
                            tint = displayTextColor.copy(0.5f), 
                            modifier = Modifier.size(18.dp).clickable { viewModel.searchStickers("") }
                        )
                    }
                }
            }
            
            Spacer(modifier = Modifier.width(8.dp))
            Text("Stipop", color = displayTextColor.copy(0.4f), fontSize = 10.sp)
        }

        // --- 2. Results Area ---
        // We always show the results area, but it shrinks when the keyboard is open
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxSize()) {
                if (viewModel.isLoading && stickerUrls.isEmpty()) {
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), color = displayTextColor.copy(0.5f), strokeWidth = 2.dp)
                    }
                } else {
                    // Display Stickers Grid (Staggered for premium "edge-to-edge" look)
                    LazyVerticalStaggeredGrid(
                        columns = StaggeredGridCells.Fixed(3),
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(1.dp), // Minimal spacing for "fit" look
                        verticalItemSpacing = 1.dp
                    ) {
                        items(stickerUrls.size) { index ->
                            // Pagination: Trigger loadMore when we reach the last few items
                            if (index >= stickerUrls.size - 6) {
                                viewModel.loadMore()
                            }
                            
                            val item = stickerUrls[index]
                            val url = item.url
                            val desc = item.keyword
                            val id = item.id
                            
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { 
                                        viewModel.registerStickerSend(id)
                                        onStickerClick(url.toUri(), desc, id) 
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                AsyncImage(
                                    model = url,
                                    contentDescription = desc,
                                    contentScale = ContentScale.FillWidth,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                        
                        // Show loading indicator at the bottom if more are being fetched
                        if (viewModel.isLoading && stickerUrls.isNotEmpty()) {
                            item {
                                Box(modifier = Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = displayTextColor.copy(0.5f))
                                }
                            }
                        }
                    }

                    // Tag row (only visible when not searching)
                    if (!isSearching) {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 4.dp, horizontal = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("Love", "Happy", "Sad", "Funny", "Confused", "Wow", "Bye").forEach { tag ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(displayTextColor.copy(0.1f))
                                        .clickable { 
                                            viewModel.searchStickers(tag)
                                        }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(tag, color = displayTextColor, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }

            // --- 3. Typing Overlay ---
            // If searching, we show the keyboard at the bottom
            if (isSearching) {
                Box(
                    modifier = Modifier.fillMaxSize().background(Color.Black.copy(0.05f)), // Subtle overlay to focus on keyboard
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Box(modifier = Modifier.fillMaxWidth().background(keyColor.copy(0.95f))) {
                        EnglishKeyboard(
                            onKeyPress = { viewModel.searchStickers(viewModel.searchQuery + it) },
                            isShiftActive = false,
                            onShiftChange = { _, _ -> },
                            onDelete = { 
                                if(viewModel.searchQuery.isNotEmpty()) {
                                    viewModel.searchStickers(viewModel.searchQuery.dropLast(1))
                                }
                            },
                            onSpace = { viewModel.searchStickers(viewModel.searchQuery + " ") },
                            onEnter = { isSearching = false },
                            onSymbols = {},
                            onLanguageSwitch = {},
                            keyColor = keyColor,
                            textColor = displayTextColor,
                            funcKeyColor = funcKeyColor,
                            onFeedback = {},
                            showBorders = true
                        )
                    }
                }
            }
        }
    }
}
