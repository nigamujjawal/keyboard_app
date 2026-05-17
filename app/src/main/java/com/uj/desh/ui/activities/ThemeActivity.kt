package com.uj.desh.ui.activities

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.uj.desh.R
import com.uj.desh.keyboard.KeyboardSettings

class ThemeActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ThemeScreen(context = this)
        }
    }
}

// ─── Data ────────────────────────────────────────────────────────────────────

data class ThemePreview(
    val name: String,
    val primaryColor: Color = Color.Transparent,
    val secondaryColor: Color = Color.Transparent,
    val imageResId: Int? = null,
    val imageUri: String? = null,
    val isDark: Boolean = false,
    val hasDownload: Boolean = false,
    val type: ThemeType = ThemeType.COLOR
)

enum class ThemeType {
    COLOR, PATTERN, IMAGE, EFFECT
}

data class ThemeCategory(
    val title: String,
    val themes: List<ThemePreview>,
    val showMore: Boolean = true
)

// ─── Main Screen ─────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemeScreen(context: Context) {
    val settings = remember { KeyboardSettings(context) }
    var showBorders by remember { mutableStateOf(settings.showKeyBorders) }
    var enableRgbWave by remember { mutableStateOf(settings.enableRgbWave) }
    val green = Color(0xFF2D7A5E)
    val lightGreen = Color(0xFFE8F5E9)

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            // Persist permission if needed, but for now just save URI string
            settings.backgroundImageUri = it.toString()
            settings.selectedTheme = "Custom Photo"
            Toast.makeText(context, "Photo set as background!", Toast.LENGTH_SHORT).show()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .background(green, RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("\u0905", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Desh Hindi Keyboard", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    }
                },
                actions = {
                    IconButton(onClick = {}) { Icon(Icons.Outlined.HelpOutline, null, tint = Color.Black) }
                    IconButton(onClick = {}) { Icon(Icons.Default.MoreVert, null, tint = Color.Black) }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        },
        bottomBar = {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White)
                        .padding(horizontal = 24.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Show key borders", fontSize = 16.sp, fontWeight = FontWeight.Medium)
                    Spacer(modifier = Modifier.width(16.dp))
                    Switch(
                        checked = showBorders,
                        onCheckedChange = { 
                            showBorders = it
                            settings.showKeyBorders = it
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = green
                        )
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White)
                        .padding(horizontal = 24.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("RGB Wave Effects", fontSize = 16.sp, fontWeight = FontWeight.Medium)
                    Spacer(modifier = Modifier.width(16.dp))
                    Switch(
                        checked = enableRgbWave,
                        onCheckedChange = { 
                            enableRgbWave = it
                            settings.enableRgbWave = it
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = green
                        )
                    )
                }
                NavigationBar(containerColor = Color.White) {
                    NavigationBarItem(
                        selected = false,
                        onClick = { context.startActivity(Intent(context, HomeActivity::class.java)) },
                        icon = { Icon(painterResource(id = R.drawable.ic_keyboard), null) },
                        label = { Text("Layouts") }
                    )
                    NavigationBarItem(
                        selected = true,
                        onClick = { },
                        icon = { Icon(Icons.Outlined.Palette, null, tint = green) },
                        label = { Text("Themes", color = green) },
                        colors = NavigationBarItemDefaults.colors(selectedIconColor = green, indicatorColor = lightGreen)
                    )
                    NavigationBarItem(
                        selected = false,
                        onClick = { context.startActivity(Intent(context, SettingsActivity::class.java)) },
                        icon = { Icon(Icons.Outlined.Settings, null) },
                        label = { Text("Settings") }
                    )
                }
            }
        },
        containerColor = Color(0xFFF5F5F5)
    ) { padding ->
        val categories = remember {
            listOf(
                ThemeCategory("Default", listOf(
                    ThemePreview("System auto", Color(0xFF121212), Color(0xFFF5F5F5)),
                    ThemePreview("Dark", Color(0xFF121212), isDark = true),
                    ThemePreview("Light", Color(0xFFE8EAED)),
                    ThemePreview("Dynamic", Color(0xFFD7DBE8))
                )),
                ThemeCategory("Colors", listOf(
                    ThemePreview("Blue", Color(0xFF1967D2)),
                    ThemePreview("Red", Color(0xFFD93025)),
                    ThemePreview("Teal", Color(0xFF00796B)),
                    ThemePreview("Orange", Color(0xFFFF9800))
                )),
                ThemeCategory("Effects", listOf(
                    ThemePreview("Glass", Color.White.copy(0.1f), type = ThemeType.EFFECT),
                    ThemePreview("Neon", Color.Cyan.copy(0.2f), type = ThemeType.EFFECT),
                    ThemePreview("Shadow", Color.Black.copy(0.2f), type = ThemeType.EFFECT)
                )),
                ThemeCategory("Premium Animated", listOf(
                    ThemePreview("Cyberpunk 2077", Color(0xFFFCEE09), Color(0xFF00F0FF), isDark = true),
                    ThemePreview("Aurora Borealis", Color(0xFF0052FF), Color(0xFF00FFD1), isDark = true),
                    ThemePreview("Matrix Hacker", Color.Black, Color(0xFF00FF41), isDark = true),
                    ThemePreview("Galaxy Deep Space", Color(0xFF2A005E), Color(0xFFFF007F), isDark = true),
                    ThemePreview("RGB Mechanical", Color.Red, Color.Blue, isDark = true),
                    ThemePreview("Quantum Flux", Color(0xFF4158D0), Color(0xFFFFCC70), isDark = true),
                    ThemePreview("Liquid Metal", Color(0xFFB0BEC5), Color(0xFFECEFF1), isDark = false),
                    ThemePreview("Lava Inferno", Color(0xFFFF4500), Color(0xFFFFD700), isDark = true),
                    ThemePreview("Ice Crystal", Color(0xFF00BFFF), Color(0xFFE0FFFF), isDark = true),
                    ThemePreview("Neural Network AI", Color(0xFF1F2833), Color(0xFF66FCF1), isDark = true),
                    ThemePreview("Holographic Prism", Color(0xFFFFB6C1), Color(0xFF87CEFA), isDark = false),
                    ThemePreview("Black Hole Singularity", Color(0xFF1A0033), Color(0xFF4B0082), isDark = true),
                    ThemePreview("Electric Storm", Color(0xFF0000FF), Color(0xFF00FFFF), isDark = true),
                    ThemePreview("Synthwave Retro", Color(0xFFFF007F), Color(0xFFFFD700), isDark = true),
                    ThemePreview("Bio-Organic", Color(0xFF11451C), Color(0xFF39FF14), isDark = true)
                )),
                ThemeCategory("Patterns", listOf(
                    ThemePreview("Mesh", Color(0xFF8E24AA), type = ThemeType.PATTERN),
                    ThemePreview("Abstract", Color(0xFF00897B), type = ThemeType.PATTERN, hasDownload = true),
                    ThemePreview("Camo", Color(0xFF33691E), type = ThemeType.PATTERN, hasDownload = true)
                )),
                ThemeCategory("Landscapes", listOf(
                    ThemePreview("Forest", imageUri = "https://images.unsplash.com/photo-1441974231531-c6227db76b6e", type = ThemeType.IMAGE, hasDownload = true),
                    ThemePreview("Mountain", imageUri = "https://images.unsplash.com/photo-1464822759023-fed622ff2c3b", type = ThemeType.IMAGE, hasDownload = true),
                    ThemePreview("Ocean", imageUri = "https://images.unsplash.com/photo-1507525428034-b723cf961d3e", type = ThemeType.IMAGE, hasDownload = true)
                )),
                ThemeCategory("Cities", listOf(
                    ThemePreview("NYC", imageUri = "https://images.unsplash.com/photo-1496442226666-8d4d0e62e6e9", type = ThemeType.IMAGE, hasDownload = true),
                    ThemePreview("Tokyo", imageUri = "https://images.unsplash.com/photo-1540959733332-eab4deabeeaf", type = ThemeType.IMAGE, hasDownload = true),
                    ThemePreview("Paris", imageUri = "https://images.unsplash.com/photo-1502602898657-3e91760cbb34", type = ThemeType.IMAGE, hasDownload = true)
                )),
                ThemeCategory("Cars & Bikes", listOf(
                    ThemePreview("Sport Car", imageUri = "https://images.unsplash.com/photo-1503376780353-7e6692767b70", type = ThemeType.IMAGE, hasDownload = true),
                    ThemePreview("Motorbike", imageUri = "https://images.unsplash.com/photo-1558981403-c5f9899a28bc", type = ThemeType.IMAGE, hasDownload = true)
                )),
                ThemeCategory("Other", listOf(
                    ThemePreview("Space", imageUri = "https://images.unsplash.com/photo-1446776811953-b23d57bd21aa", type = ThemeType.IMAGE, hasDownload = true),
                    ThemePreview("Nature", imageUri = "https://images.unsplash.com/photo-1472214103451-9374bd1c798e", type = ThemeType.IMAGE, hasDownload = true)
                )),
                ThemeCategory("High Contrast", listOf(
                    ThemePreview("B&W", Color.Black, isDark = true),
                    ThemePreview("Yellow", Color.Yellow, isDark = false)
                ))
            )
        }

        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Color.White)
        ) {
            item { SectionHeader("My themes") }
            item {
                Row(modifier = Modifier.padding(horizontal = 16.dp)) {
                    AddPhotoCard(onClick = { imagePickerLauncher.launch("image/*") })
                    Spacer(modifier = Modifier.width(12.dp))
                    ThemeCard(ThemePreview("Last Photo", type = ThemeType.IMAGE, imageUri = settings.backgroundImageUri), showBorders)
                }
            }

            categories.forEach { category ->
                item { SectionHeader(category.title) }
                item {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(category.themes) { theme ->
                            ThemeCard(theme, showBorders)
                        }
                    }
                    if (category.showMore) {
                        Text(
                            "Show more ",
                            color = green,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)
                                .clickable { }
                                .padding(start = 16.dp),
                            textAlign = TextAlign.Start
                        )
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}

@Composable
fun SectionHeader(title: String) {
    Text(
        text = title,
        fontSize = 15.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(start = 16.dp, top = 20.dp, bottom = 8.dp)
    )
}

@Composable
fun AddPhotoCard(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .width(100.dp)
            .height(70.dp)
            .clip(RoundedCornerShape(12.dp))
            .border(1.dp, Color.LightGray.copy(0.5f), RoundedCornerShape(12.dp))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Default.AddPhotoAlternate, null, tint = Color.Gray, modifier = Modifier.size(24.dp))
            Text("Add Photo", fontSize = 10.sp, color = Color.Gray)
        }
    }
}

@Composable
fun ThemeCard(theme: ThemePreview, showBorders: Boolean) {
    val context = LocalContext.current
    val settings = remember { KeyboardSettings(context) }
    
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(100.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(65.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (theme.imageUri != null) Color.LightGray else theme.primaryColor)
                .clickable { 
                    // Update both old and new keys for maximum compatibility
                    settings.selectedTheme = theme.name
                    settings.backgroundImageUri = theme.imageUri
                    
                    // Map display names to the new Theme IDs
                    val themeId = when(theme.name.lowercase()) {
                        "light" -> "light"
                        "dark" -> "dark"
                        "neon" -> "premium_neon"
                        "glass" -> "glass"
                        "spark" -> "spark"
                        "cyberpunk 2077" -> "cyberpunk"
                        "aurora borealis" -> "aurora"
                        "matrix hacker" -> "matrix"
                        "galaxy deep space" -> "galaxy"
                        "rgb mechanical" -> "rgb_mechanical"
                        "quantum flux" -> "quantum_flux"
                        "liquid metal" -> "liquid_metal"
                        "lava inferno" -> "lava_inferno"
                        "ice crystal" -> "ice_crystal"
                        "neural network ai" -> "neural_network"
                        "holographic prism" -> "holographic_prism"
                        "black hole singularity" -> "black_hole"
                        "electric storm" -> "electric_storm"
                        "synthwave retro" -> "synthwave"
                        "bio-organic" -> "bio_organic"
                        else -> theme.name.lowercase().replace(" ", "_")
                    }
                    settings.selectedThemeId = themeId
                    
                    Toast.makeText(context, "Theme '${theme.name}' applied!", Toast.LENGTH_SHORT).show()
                    // Return to Home to see the keyboard
                    val intent = Intent(context, HomeActivity::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
                    context.startActivity(intent)
                },   
            contentAlignment = Alignment.Center
        ) {
            if (theme.imageUri != null) {
                AsyncImage(
                    model = theme.imageUri,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(Modifier.fillMaxSize().background(Color.Black.copy(0.2f)))
            } else if (theme.secondaryColor != Color.Transparent) {
                Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(theme.primaryColor, theme.secondaryColor))))
            }

            Text("Aa", color = if (theme.isDark || (theme.primaryColor != Color.Transparent && theme.primaryColor.luminance() < 0.5f)) Color.White else Color.Black, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            
            // Preview bars
            Box(modifier = Modifier.align(Alignment.BottomStart).padding(8.dp).fillMaxWidth(0.5f).height(4.dp).background(Color.White.copy(alpha = 0.3f), CircleShape))
            Box(modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp).size(6.dp).background(Color(0xFF4DB6AC), CircleShape))

            if (theme.hasDownload) {
                Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.1f)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.FileDownload, null, tint = Color.White, modifier = Modifier.size(18.dp))
                }
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(theme.name, fontSize = 11.sp, textAlign = TextAlign.Center, maxLines = 1)
    }
}