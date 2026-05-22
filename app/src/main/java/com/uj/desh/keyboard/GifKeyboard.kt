package com.uj.desh.keyboard

import android.net.Uri
import android.util.Log
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.request.ImageRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.URL
import java.net.URLEncoder

sealed class CustomGifItem {
    data class FileItem(val file: File) : CustomGifItem()
    object NewItem : CustomGifItem()
}

@Composable
fun DottedDivider(
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val strokeWidth = 1.dp.toPx()
        val pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(
            floatArrayOf(4f, 4f),
            0f
        )
        drawLine(
            color = color,
            start = Offset(0f, 0f),
            end = Offset(0f, size.height),
            strokeWidth = strokeWidth,
            pathEffect = pathEffect
        )
    }
}

@Composable
fun CustomGifPlaceholder(
    textColor: Color,
    onCreateClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF121212))
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Film strip illustration
        Box(
            modifier = Modifier
                .size(140.dp)
                .clickable { onCreateClick() },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(color = Color(0xFFFFD54F), radius = 5f, center = Offset(center.x - 50f, center.y - 40f))
                drawCircle(color = Color(0xFFFFD54F), radius = 4f, center = Offset(center.x + 50f, center.y + 40f))
                drawCircle(color = Color(0xFFBA68C8), radius = 6f, center = Offset(center.x + 40f, center.y - 50f))
                drawCircle(color = Color(0xFFBA68C8), radius = 5f, center = Offset(center.x - 45f, center.y + 50f))
            }

            Box(
                modifier = Modifier
                    .size(100.dp, 80.dp)
                    .graphicsLayer { rotationZ = -8f }
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF673AB7))
                    .border(1.5.dp, Color(0xFF9575CD), RoundedCornerShape(10.dp))
                    .padding(vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        repeat(5) {
                            Box(modifier = Modifier.size(5.dp, 3.dp).background(Color.Black.copy(0.4f), RoundedCornerShape(0.5.dp)))
                        }
                    }

                    Box(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                "GIF",
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(Color.White),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    tint = Color(0xFF673AB7),
                                    modifier = Modifier.size(12.dp).padding(start = 1.dp)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        repeat(5) {
                            Box(modifier = Modifier.size(5.dp, 3.dp).background(Color.Black.copy(0.4f), RoundedCornerShape(0.5.dp)))
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "Make your first custom GIF",
            color = Color.White,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "Use your photos and ideas to create something awesome!",
            color = Color.White.copy(0.6f),
            fontSize = 11.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 24.dp)
        )

        Spacer(modifier = Modifier.height(20.dp))

        Button(
            onClick = onCreateClick,
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4DB6AC)),
            shape = RoundedCornerShape(18.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Text(
                text = "Create Custom GIF",
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun GifKeyboard(
    textColor: Color,
    onItemClick: (Uri, String) -> Unit,
    onBack: () -> Unit,
    imageLoader: ImageLoader,
    onCreateGif: () -> Unit = {},
    heightScale: Float = 1.0f
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    val gifUrls = remember { mutableStateListOf<Pair<String, String>>() }
    var isLoading by remember { mutableStateOf(false) }
    
    // TAB STATE: "TRENDING" or "CAMERA"
    var activeTab by remember { mutableStateOf("TRENDING") }
    
    // Custom GIFs directory & list
    val customGifsDir = remember { File(context.filesDir, "custom_gifs") }
    var customGifsList by remember { mutableStateOf<List<CustomGifItem>>(listOf(CustomGifItem.NewItem)) }
    
    // Load custom gifs from disk – always keeps NewItem at index 0
    fun loadCustomGifs() {
        val fileItems: List<CustomGifItem> = if (customGifsDir.exists()) {
            customGifsDir.listFiles()
                ?.filter { it.extension.lowercase() == "gif" }
                ?.sortedByDescending { it.lastModified() }
                ?.map { CustomGifItem.FileItem(it) }
                ?: emptyList()
        } else emptyList()
        // "+ New" tile is always the first item
        customGifsList = listOf(CustomGifItem.NewItem) + fileItems
    }
    
    // Trigger reloading custom gifs when activeTab changes or new capture is saved
    LaunchedEffect(activeTab, SharedState.isNewGifAvailable) {
        loadCustomGifs()
    }

    LaunchedEffect(searchQuery, activeTab) {
        if (activeTab == "TRENDING") {
            isLoading = true
            withContext(Dispatchers.IO) {
                try {
                    val apiKey = "LIVDSRZULELA"
                    val endpoint = if (searchQuery.isEmpty())
                        "https://g.tenor.com/v1/trending?key=$apiKey&limit=25"
                    else
                        "https://g.tenor.com/v1/search?q=${URLEncoder.encode(searchQuery, "UTF-8")}&key=$apiKey&limit=25"

                    Log.d("GifKeyboard", "Fetching GIFs from Tenor: $endpoint")
                    val response = URL(endpoint).readText()
                    val json = JSONObject(response)

                    if (json.has("results")) {
                        val results = json.getJSONArray("results")
                        val newGifs = mutableListOf<Pair<String, String>>()
                        for (i in 0 until results.length()) {
                            val obj = results.getJSONObject(i)
                            val media = obj.getJSONArray("media").getJSONObject(0)
                            val url = media.getJSONObject("tinygif").getString("url")
                            val desc = obj.optString("content_description", "Gif")
                            newGifs.add(url to desc)
                        }
                        withContext(Dispatchers.Main) {
                            gifUrls.clear()
                            gifUrls.addAll(newGifs)
                        }
                    }
                } catch (e: Exception) {
                    Log.e("GifKeyboard", "Error loading GIFs: ${e.message}")
                } finally {
                    isLoading = false
                }
            }
        }
    }

    var isSearching by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height((280 * heightScale).dp)
    ) {
        // --- 1. Horizontal Tab Header (Camera / GIFs) ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { 
                    if (isSearching) {
                        isSearching = false
                        searchQuery = ""
                    } else {
                        onBack()
                    }
                },
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Close",
                    tint = textColor.copy(0.6f),
                    modifier = Modifier.size(18.dp)
                )
            }
            
            Spacer(modifier = Modifier.width(6.dp))
            
            // Camera (Custom GIFs) tab button
            val isCameraActive = activeTab == "CAMERA"
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (isCameraActive) Color(0xFF4DB6AC).copy(0.12f) else Color.Transparent)
                    .clickable { 
                        activeTab = "CAMERA" 
                        isSearching = false
                    }
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "My GIFs",
                    color = if (isCameraActive) Color(0xFF4DB6AC) else textColor.copy(0.6f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            
            Spacer(modifier = Modifier.width(4.dp))
            
            // Standard search tab button
            val isTenorActive = activeTab == "TRENDING"
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (isTenorActive) Color(0xFF4DB6AC).copy(0.12f) else Color.Transparent)
                    .clickable { activeTab = "TRENDING" }
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "Tenor GIFs",
                    color = if (isTenorActive) Color(0xFF4DB6AC) else textColor.copy(0.6f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            
            Spacer(modifier = Modifier.width(6.dp))
            
            // Divider
            DottedDivider(
                color = textColor.copy(0.2f),
                modifier = Modifier
                    .fillMaxHeight()
                    .width(1.dp)
                    .padding(vertical = 12.dp)
            )
            
            Spacer(modifier = Modifier.width(6.dp))
            
            if (isSearching) {
                // Expanded search text input
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                        .clip(RoundedCornerShape(17.dp))
                        .background(textColor.copy(0.06f))
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search",
                        tint = textColor.copy(0.4f),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (searchQuery.isEmpty()) {
                            Text("Search Tenor GIFs", color = textColor.copy(0.4f), fontSize = 13.sp)
                        }
                        Text(searchQuery, color = textColor, fontSize = 13.sp)
                    }
                    if (searchQuery.isNotEmpty()) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Clear",
                            tint = textColor.copy(0.5f),
                            modifier = Modifier.size(16.dp).clickable { searchQuery = "" }
                        )
                    }
                }
            } else {
                // Default view showing search icon & horizontal scrollable tags
                IconButton(
                    onClick = { 
                        isSearching = true 
                        activeTab = "TRENDING"
                    },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search",
                        tint = textColor.copy(0.6f),
                        modifier = Modifier.size(18.dp)
                    )
                }
                
                Spacer(modifier = Modifier.width(4.dp))
                
                // Categories Row (Horizontal Scroll)
                val categories = listOf("D", "CONFUSED", "EXCITED", "CONGRATULATIONS", "HAPPY", "SAD", "BYE")
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    categories.forEach { tag ->
                        val isSelected = if (activeTab == "TRENDING") {
                            if (tag == "D") searchQuery.isEmpty() else searchQuery.equals(tag, ignoreCase = true)
                        } else false
                        
                        Text(
                            text = tag,
                            color = if (isSelected) Color(0xFF4DB6AC) else textColor.copy(0.6f),
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier
                                .clickable {
                                    activeTab = "TRENDING"
                                    searchQuery = if (tag == "D") "" else tag
                                }
                                .padding(vertical = 4.dp, horizontal = 2.dp)
                        )
                    }
                }
            }
            
            Spacer(modifier = Modifier.width(4.dp))
            Text("Tenor", color = textColor.copy(0.4f), fontSize = 9.sp)
        }

        // --- 2. Results Area ---
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (activeTab == "CAMERA") {
                // --- CUSTOM GIFS CAMERA TAB VIEW ---
                // Always show the grid (NewItem is always index 0, files follow)
                LazyVerticalStaggeredGrid(
                    columns = StaggeredGridCells.Fixed(2),
                    modifier = Modifier.fillMaxSize().padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalItemSpacing = 6.dp
                ) {
                    items(customGifsList.size) { index ->
                        when (val item = customGifsList[index]) {

                            // ── "+ New GIF" tile ─────────────────────────────
                            CustomGifItem.NewItem -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(90.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFF4DB6AC).copy(0.12f))
                                        .border(1.5.dp, Color(0xFF4DB6AC).copy(0.5f), RoundedCornerShape(10.dp))
                                        .clickable { onCreateGif() },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFF4DB6AC)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Add,
                                                contentDescription = "Create New GIF",
                                                tint = Color.White,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = "New GIF",
                                            color = Color(0xFF4DB6AC),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            // ── Real saved GIF tile ───────────────────────────
                            is CustomGifItem.FileItem -> {
                                val file = item.file
                                val uri = Uri.fromFile(file)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(textColor.copy(0.05f))
                                        .clickable { onItemClick(uri, "Custom GIF") },
                                    contentAlignment = Alignment.Center
                                ) {
                                    AsyncImage(
                                        model = ImageRequest.Builder(context)
                                            .data(file)
                                            .crossfade(true)
                                            .build(),
                                        contentDescription = "Custom GIF",
                                        imageLoader = imageLoader,
                                        contentScale = ContentScale.FillWidth,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    // Trash icon
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(4.dp)
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(0.6f))
                                            .clickable {
                                                file.delete()
                                                loadCustomGifs()
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Delete",
                                            tint = Color.White,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // --- STANDARD TENOR GIFS VIEW ---
                Column(modifier = Modifier.fillMaxSize()) {
                    if (isLoading && gifUrls.isEmpty()) {
                        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp), color = textColor.copy(0.5f), strokeWidth = 2.dp)
                        }
                    } else {
                        // Display GIFs Grid
                        LazyVerticalStaggeredGrid(
                            columns = StaggeredGridCells.Fixed(2),
                            modifier = Modifier.weight(1f).padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalItemSpacing = 6.dp
                        ) {
                            items(gifUrls.size) { index ->
                                val (url, desc) = gifUrls[index]
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(textColor.copy(0.05f))
                                        .clickable { onItemClick(url.toUri(), desc) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    AsyncImage(
                                        model = ImageRequest.Builder(context)
                                            .data(url)
                                            .crossfade(true)
                                            .build(),
                                        contentDescription = desc,
                                        imageLoader = imageLoader,
                                        contentScale = ContentScale.FillWidth,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(4.dp)
                                            .background(Color.Black.copy(0.6f), RoundedCornerShape(2.dp))
                                            .padding(horizontal = 4.dp, vertical = 1.dp)
                                    ) {
                                        Text("GIF", color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        // Tag row (only if not searching)
                        if (!isSearching) {
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 4.dp, horizontal = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf("Love", "Happy", "Sad", "Funny", "Confused", "Wow", "Bye").forEach { tag ->
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(textColor.copy(0.1f))
                                            .clickable { searchQuery = tag }
                                            .padding(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Text(tag, color = textColor, fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // --- 3. Typing Overlay ---
            if (isSearching) {
                Box(
                    modifier = Modifier.fillMaxSize().background(Color.Black.copy(0.05f)),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    val isDark = textColor == Color.White
                    Box(modifier = Modifier.fillMaxWidth().background(if(isDark) Color(0xFF303134) else Color(0xFFDADCE0))) {
                        EnglishKeyboard(
                            onKeyPress = { searchQuery += it },
                            isShiftActive = false,
                            onShiftChange = { _, _ -> },
                            onDelete = { if(searchQuery.isNotEmpty()) searchQuery = searchQuery.substring(0, searchQuery.length-1) },
                            onSpace = { searchQuery += " " },
                            onEnter = { isSearching = false },
                            onSymbols = {},
                            onLanguageSwitch = {},
                            keyColor = if(isDark) Color(0xFF3C4043) else Color.White,
                            textColor = textColor,
                            funcKeyColor = if(isDark) Color(0xFF303134) else Color(0xFFDADCE0),
                            onFeedback = {},
                            showBorders = true
                        )
                    }
                }
            }
        }
    }
}
