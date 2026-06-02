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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.uj.desh.R
import com.uj.desh.keyboard.KeyboardSettings
import com.uj.desh.keyboard.DeshKeyboardUIScreen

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
    val initialThemes: List<ThemePreview>,
    val moreThemes: List<ThemePreview> = emptyList(),
    val showMore: Boolean = moreThemes.isNotEmpty()
)

// ─── Main Screen ─────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemeScreen(context: Context) {
    val settings = remember { KeyboardSettings(context) }
    var showBorders by remember { mutableStateOf(settings.showKeyBorders) }
    var enableRgbWave by remember { mutableStateOf(settings.enableRgbWave) }
    var selectedThemeId by remember { mutableStateOf(settings.selectedThemeId) }
    var selectedThemeUri by remember { mutableStateOf(settings.backgroundImageUri) }
    var backupThemeId by remember { mutableStateOf("") }
    var backupThemeName by remember { mutableStateOf("") }
    var backupImageUri by remember { mutableStateOf<String?>(null) }
    var backupShowBorders by remember { mutableStateOf(true) }
    var backupEnableRgbWave by remember { mutableStateOf(true) }
    var tempThemeName by remember { mutableStateOf("") }
    var showPreviewSheet by remember { mutableStateOf(false) }
    val expandedCategories = remember { mutableStateMapOf<String, Boolean>() }
    val green = Color(0xFF2D7A5E)
    val lightGreen = Color(0xFFE8F5E9)

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            // Backup settings
            backupThemeId = settings.selectedThemeId
            backupThemeName = settings.selectedTheme
            backupImageUri = settings.backgroundImageUri
            backupShowBorders = settings.showKeyBorders
            backupEnableRgbWave = settings.enableRgbWave
            
            // Set temp/current
            tempThemeName = "Last Photo"
            
            selectedThemeId = "last_photo"
            selectedThemeUri = it.toString()
            
            showPreviewSheet = true
        }
    }

    val categories = remember {
        listOf(
            ThemeCategory(
                title = "Default",
                initialThemes = listOf(
                    ThemePreview("System auto", Color(0xFF121212), Color(0xFFF5F5F5)),
                    ThemePreview("Dark", Color(0xFF121212), isDark = true),
                    ThemePreview("Light", Color(0xFFE8EAED)),
                    ThemePreview("Dynamic", Color(0xFFD7DBE8))
                )
            ),
            ThemeCategory(
                title = "Colors",
                initialThemes = listOf(
                    ThemePreview("Blue", Color(0xFF1967D2)),
                    ThemePreview("Red", Color(0xFFD93025)),
                    ThemePreview("Teal", Color(0xFF00796B)),
                    ThemePreview("Orange", Color(0xFFFF9800))
                ),
                moreThemes = listOf(
                    ThemePreview("Purple", Color(0xFF8E24AA)),
                    ThemePreview("Green", Color(0xFF388E3C)),
                    ThemePreview("Pink", Color(0xFFD81B60)),
                    ThemePreview("Amber", Color(0xFFFFB300)),
                    ThemePreview("Indigo", Color(0xFF3F51B5)),
                    ThemePreview("Dark Grey", Color(0xFF37474F), isDark = true),
                    ThemePreview("Crimson", Color(0xFFB71C1C), isDark = true),
                    ThemePreview("Slate", Color(0xFF455A64), isDark = true)
                )
            ),
            ThemeCategory(
                title = "Effects",
                initialThemes = listOf(
                    ThemePreview("Glass", Color.White.copy(0.1f), type = ThemeType.EFFECT),
                    ThemePreview("Neon", Color.Cyan.copy(0.2f), type = ThemeType.EFFECT),
                    ThemePreview("Shadow", Color.Black.copy(0.2f), type = ThemeType.EFFECT)
                ),
                moreThemes = listOf(
                    ThemePreview("Spark", Color(0xFF00E5FF).copy(0.2f), type = ThemeType.EFFECT),
                    ThemePreview("Hologram", Color.Magenta.copy(0.2f), type = ThemeType.EFFECT),
                    ThemePreview("Matrix Theme", Color.Green.copy(0.2f), type = ThemeType.EFFECT)
                )
            ),
            ThemeCategory(
                title = "Premium Animated",
                initialThemes = listOf(
                    ThemePreview("Cyberpunk 2077", Color(0xFFFCEE09), Color(0xFF00F0FF), isDark = true),
                    ThemePreview("Aurora Borealis", Color(0xFF0052FF), Color(0xFF00FFD1), isDark = true),
                    ThemePreview("Matrix Hacker", Color.Black, Color(0xFF00FF41), isDark = true),
                    ThemePreview("Galaxy Deep Space", Color(0xFF2A005E), Color(0xFFFF007F), isDark = true)
                ),
                moreThemes = listOf(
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
                )
            ),
            ThemeCategory(
                title = "Patterns",
                initialThemes = listOf(
                    ThemePreview("Mesh", Color(0xFF8E24AA), type = ThemeType.PATTERN),
                    ThemePreview("Abstract", Color(0xFF00897B), type = ThemeType.PATTERN, hasDownload = true),
                    ThemePreview("Camo", Color(0xFF33691E), type = ThemeType.PATTERN, hasDownload = true)
                ),
                moreThemes = listOf(
                    ThemePreview("Carbon Fiber", Color(0xFF212121), type = ThemeType.PATTERN, isDark = true),
                    ThemePreview("Honeycomb", Color(0xFFFBC02D), type = ThemeType.PATTERN),
                    ThemePreview("Wood Grain", Color(0xFF8D6E63), type = ThemeType.PATTERN),
                    ThemePreview("Marble", Color(0xFFECEFF1), type = ThemeType.PATTERN),
                    ThemePreview("Polka Dot", Color(0xFFF8BBD0), type = ThemeType.PATTERN),
                    ThemePreview("Chevron", Color(0xFFB3E5FC), type = ThemeType.PATTERN)
                )
            ),
            ThemeCategory(
                title = "Landscapes",
                initialThemes = listOf(
                    ThemePreview("Forest", imageUri = "https://images.unsplash.com/photo-1441974231531-c6227db76b6e", type = ThemeType.IMAGE, hasDownload = true),
                    ThemePreview("Mountain", imageUri = "https://images.unsplash.com/photo-1464822759023-fed622ff2c3b", type = ThemeType.IMAGE, hasDownload = true),
                    ThemePreview("Ocean", imageUri = "https://images.unsplash.com/photo-1507525428034-b723cf961d3e", type = ThemeType.IMAGE, hasDownload = true)
                ),
                moreThemes = listOf(
                    ThemePreview("Desert Dunes", imageUri = "https://images.unsplash.com/photo-1509316975850-ff9c5deb0cd9", type = ThemeType.IMAGE, hasDownload = true),
                    ThemePreview("Autumn Woods", imageUri = "https://images.unsplash.com/photo-1506744038136-46273834b3fb", type = ThemeType.IMAGE, hasDownload = true),
                    ThemePreview("Snowy Alps", imageUri = "https://images.unsplash.com/photo-1491002052546-bf38f186af56", type = ThemeType.IMAGE, hasDownload = true),
                    ThemePreview("Grand Canyon", imageUri = "https://images.unsplash.com/photo-1615551043360-33de8b5f410c", type = ThemeType.IMAGE, hasDownload = true),
                    ThemePreview("Lavender Field", imageUri = "https://images.unsplash.com/photo-1528183429752-a97d0bf99b5a", type = ThemeType.IMAGE, hasDownload = true)
                )
            ),
            ThemeCategory(
                title = "Cities",
                initialThemes = listOf(
                    ThemePreview("NYC", imageUri = "https://images.unsplash.com/photo-1496442226666-8d4d0e62e6e9", type = ThemeType.IMAGE, hasDownload = true),
                    ThemePreview("Tokyo", imageUri = "https://images.unsplash.com/photo-1540959733332-eab4deabeeaf", type = ThemeType.IMAGE, hasDownload = true),
                    ThemePreview("Paris", imageUri = "https://images.unsplash.com/photo-1502602898657-3e91760cbb34", type = ThemeType.IMAGE, hasDownload = true)
                ),
                moreThemes = listOf(
                    ThemePreview("London Bridge", imageUri = "https://images.unsplash.com/photo-1513635269975-59663e0ac1ad", type = ThemeType.IMAGE, hasDownload = true),
                    ThemePreview("Rome Colosseum", imageUri = "https://images.unsplash.com/photo-1552832230-c0197dd311b5", type = ThemeType.IMAGE, hasDownload = true),
                    ThemePreview("Sydney Opera", imageUri = "https://images.unsplash.com/photo-1506973035872-a4ec16b8e8d9", type = ThemeType.IMAGE, hasDownload = true),
                    ThemePreview("Dubai Skyline", imageUri = "https://images.unsplash.com/photo-1512453979798-5ea266f8880c", type = ThemeType.IMAGE, hasDownload = true),
                    ThemePreview("Venice Canals", imageUri = "https://images.unsplash.com/photo-1527631746610-bca00a040d60", type = ThemeType.IMAGE, hasDownload = true)
                )
            ),
            ThemeCategory(
                title = "Cars & Bikes",
                initialThemes = listOf(
                    ThemePreview("Sport Car", imageUri = "https://images.unsplash.com/photo-1503376780353-7e6692767b70", type = ThemeType.IMAGE, hasDownload = true),
                    ThemePreview("Motorbike", imageUri = "https://images.unsplash.com/photo-1558981403-c5f9899a28bc", type = ThemeType.IMAGE, hasDownload = true),
                    ThemePreview("Vintage Muscle", imageUri = "https://images.unsplash.com/photo-1583121274602-3e2820c69888", type = ThemeType.IMAGE, hasDownload = true)
                ),
                moreThemes = listOf(
                    ThemePreview("Superbike Track", imageUri = "https://images.unsplash.com/photo-1568772585407-9361f9bf3a87", type = ThemeType.IMAGE, hasDownload = true),
                    ThemePreview("Offroad Jeep", imageUri = "https://images.unsplash.com/photo-1533473359331-0135ef1b58bf", type = ThemeType.IMAGE, hasDownload = true),
                    ThemePreview("Cruiser Motorcycle", imageUri = "https://images.unsplash.com/photo-1485965120184-e220f721d03e", type = ThemeType.IMAGE, hasDownload = true),
                    ThemePreview("Electric Sedan", imageUri = "https://images.unsplash.com/photo-1617788138017-80ad40651399", type = ThemeType.IMAGE, hasDownload = true),
                    ThemePreview("Formula Racing", imageUri = "https://images.unsplash.com/photo-1568605117036-5fe5e7bab0b7", type = ThemeType.IMAGE, hasDownload = true),
                    ThemePreview("Hypercar", imageUri = "https://images.unsplash.com/photo-1525609004556-c46c7d6cf0a3", type = ThemeType.IMAGE, hasDownload = true),
                    ThemePreview("Drift Car", imageUri = "https://images.unsplash.com/photo-1511919884226-fd3cad34687c", type = ThemeType.IMAGE, hasDownload = true)
                )
            ),
            ThemeCategory(
                title = "Other",
                initialThemes = listOf(
                    ThemePreview("Space", imageUri = "https://images.unsplash.com/photo-1446776811953-b23d57bd21aa", type = ThemeType.IMAGE, hasDownload = true),
                    ThemePreview("Nature", imageUri = "https://images.unsplash.com/photo-1472214103451-9374bd1c798e", type = ThemeType.IMAGE, hasDownload = true),
                    ThemePreview("Abstract Ink", imageUri = "https://images.unsplash.com/photo-1541701494587-cb58502866ab", type = ThemeType.IMAGE, hasDownload = true)
                ),
                moreThemes = listOf(
                    ThemePreview("Pastel Gradient", imageUri = "https://images.unsplash.com/photo-1557683316-973673baf926", type = ThemeType.IMAGE, hasDownload = true),
                    ThemePreview("Retro Vaporwave", imageUri = "https://images.unsplash.com/photo-1508739773434-c26b3d09e071", type = ThemeType.IMAGE, hasDownload = true)
                )
            ),
            ThemeCategory(
                title = "High Contrast",
                initialThemes = listOf(
                    ThemePreview("B&W", Color.Black, isDark = true),
                    ThemePreview("Yellow", Color.Yellow, isDark = false),
                    ThemePreview("HC Blue", Color(0xFF0D47A1), isDark = true)
                ),
                moreThemes = listOf(
                    ThemePreview("HC Green", Color(0xFF1B5E20), isDark = true)
                )
            )
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            topBar = {
                TopAppBar(
                    navigationIcon = {
                        IconButton(onClick = {
                            val intent = Intent(context, HomeActivity::class.java)
                            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
                            context.startActivity(intent)
                        }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.Black)
                        }
                    },
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            androidx.compose.foundation.Image(
                                painter = androidx.compose.ui.res.painterResource(id = R.drawable.ic_logo),
                                contentDescription = "App Logo",
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Global Keyboard", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        }
                    },
                    actions = {
                        IconButton(onClick = {}) { Icon(Icons.AutoMirrored.Outlined.HelpOutline, null, tint = Color.Black) }
                        IconButton(onClick = {}) { Icon(Icons.Default.MoreVert, null, tint = Color.Black) }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
                )
            },
            bottomBar = {
                AppBottomNav(
                    selectedTab = NAV_TAB_THEMES,
                    context = context
                )
            },
            containerColor = Color.White
        ) { padding ->
            LazyColumn(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize()
                    .background(Color.White)
            ) {
                item { SectionHeader("My themes") }
                item {
                    val lastPhotos = settings.pickedPhotoUris
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val items = mutableListOf<@Composable () -> Unit>()
                        items.add { AddPhotoCard(onClick = { imagePickerLauncher.launch("image/*") }) }
                        lastPhotos.forEachIndexed { index, uriStr ->
                            items.add {
                                ThemeCard(
                                    ThemePreview("Photo ${index + 1}", type = ThemeType.IMAGE, imageUri = uriStr),
                                    showBorders,
                                    selectedThemeId = selectedThemeId,
                                    selectedThemeUri = selectedThemeUri,
                                    onThemeSelected = { id, uri, name ->
                                        backupThemeId = settings.selectedThemeId
                                        backupThemeName = settings.selectedTheme
                                        backupImageUri = settings.backgroundImageUri
                                        backupShowBorders = settings.showKeyBorders
                                        backupEnableRgbWave = settings.enableRgbWave
                                        
                                        tempThemeName = "Last Photo"
                                        selectedThemeId = "last_photo"
                                        selectedThemeUri = uri
                                        
                                        showPreviewSheet = true
                                    }
                                )
                            }
                        }
                        
                        items.chunked(3).forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                rowItems.forEach { item ->
                                    Box(modifier = Modifier.weight(1f)) { item() }
                                }
                                if (rowItems.size < 3) {
                                    repeat(3 - rowItems.size) { Spacer(modifier = Modifier.weight(1f)) }
                                }
                            }
                        }
                    }
                }

                categories.forEach { category ->
                    item { SectionHeader(category.title) }
                    item {
                        val isExpanded = expandedCategories[category.title] ?: false
                        val currentThemesList = if (isExpanded) {
                            category.initialThemes + category.moreThemes
                        } else {
                            category.initialThemes
                        }
                        
                        val chunkedThemes = currentThemesList.chunked(3)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            chunkedThemes.forEach { rowThemes ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    rowThemes.forEach { theme ->
                                        ThemeCard(
                                            theme = theme,
                                            showBorders = showBorders,
                                            selectedThemeId = selectedThemeId,
                                            selectedThemeUri = selectedThemeUri,
                                            onThemeSelected = { id, uri, name ->
                                                backupThemeId = settings.selectedThemeId
                                                backupThemeName = settings.selectedTheme
                                                backupImageUri = settings.backgroundImageUri
                                                backupShowBorders = settings.showKeyBorders
                                                backupEnableRgbWave = settings.enableRgbWave
                                                
                                                tempThemeName = name
                                                
                                                selectedThemeId = id
                                                selectedThemeUri = uri
                                                
                                                showPreviewSheet = true
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (rowThemes.size < 3) {
                                        repeat(3 - rowThemes.size) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                        if (category.showMore) {
                            Text(
                                text = if (isExpanded) "Show less" else "Show more",
                                color = green,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp)
                                    .clickable {
                                        expandedCategories[category.title] = !isExpanded
                                    }
                                    .padding(start = 16.dp),
                                textAlign = TextAlign.Start
                            )
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(24.dp)) }
            }
        }

        if (showPreviewSheet) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.5f))
                    .clickable {
                        // Dismiss preview sheet, revert local preview states back to backup settings
                        selectedThemeId = backupThemeId
                        selectedThemeUri = backupImageUri
                        showBorders = backupShowBorders
                        enableRgbWave = backupEnableRgbWave
                        
                        showPreviewSheet = false
                    }
            ) {
                Card(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .clickable(enabled = false) {},
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 12.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                    ) {
                        // 1. Drag handle
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .padding(vertical = 12.dp)
                                .size(width = 44.dp, height = 4.dp)
                                .background(Color.LightGray.copy(alpha = 0.8f), CircleShape)
                        )
                        
                        // 2. Apply Theme Button (Green)
                        Button(
                            onClick = {
                                // Save selected theme configurations to persistent settings
                                settings.selectedTheme = tempThemeName
                                settings.selectedThemeId = selectedThemeId
                                settings.backgroundImageUri = selectedThemeUri
                                settings.showKeyBorders = showBorders
                                settings.enableRgbWave = enableRgbWave
                                
                                if (selectedThemeId == "last_photo" && selectedThemeUri != null) {
                                    val currentList = settings.pickedPhotoUris
                                    val updatedList = (listOf(selectedThemeUri!!) + currentList).distinct().take(2)
                                    settings.pickedPhotoUris = updatedList
                                }
                                
                                showPreviewSheet = false
                                Toast.makeText(context, "Theme applied!", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 6.dp)
                                .height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF11654C))
                        ) {
                            Text("Apply Theme", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        }
                        
                        Spacer(modifier = Modifier.height(8.dp))
                        
                        // 3. RGB Wave Effects toggle row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Rainbow ring icon
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .border(
                                        width = 3.dp,
                                        brush = Brush.sweepGradient(
                                            listOf(Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red)
                                        ),
                                        shape = CircleShape
                                    )
                            )
                            
                            Spacer(modifier = Modifier.width(16.dp))
                            
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "RGB Wave Effects",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.Black
                                )
                                Text(
                                    text = "Enable RGB wave lighting across the keyboard",
                                    fontSize = 12.sp,
                                    color = Color.Gray
                                )
                            }
                            
                            Switch(
                                checked = enableRgbWave,
                                onCheckedChange = {
                                    enableRgbWave = it
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = Color(0xFF11654C)
                                )
                            )
                        }
                        
                        // Horizontal divider
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 24.dp),
                            color = Color(0xFFEEEEEE),
                            thickness = 0.5.dp
                        )
                        
                        // 4. Display Key Borders toggle row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Key border square/rect icon
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .border(2.dp, Color.DarkGray, RoundedCornerShape(4.dp))
                            )
                            
                            Spacer(modifier = Modifier.width(18.dp))
                            
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Display Key Borders",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.Black
                                )
                                Text(
                                    text = "Show borders around each key",
                                    fontSize = 12.sp,
                                    color = Color.Gray
                                )
                            }
                            
                            Switch(
                                checked = showBorders,
                                onCheckedChange = {
                                    showBorders = it
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = Color(0xFF11654C)
                                )
                            )
                        }
                        
                        // 5. Interactive Keyboard Preview
                        Box(
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            DeshKeyboardUIScreen(
                                onKeyPress = {},
                                onDelete = {},
                                onSpace = {},
                                onEnter = {},
                                previewThemeId = selectedThemeId,
                                previewThemeUri = selectedThemeUri,
                                previewShowBorders = showBorders,
                                previewEnableRgbWave = enableRgbWave
                            )
                        }
                    }
                }
            }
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
fun ThemeCard(
    theme: ThemePreview,
    showBorders: Boolean,
    selectedThemeId: String,
    onThemeSelected: (String, String?, String) -> Unit,
    modifier: Modifier = Modifier.width(100.dp),
    selectedThemeUri: String? = null
) {
    val context = LocalContext.current
    val settings = remember { KeyboardSettings(context) }
    
    // Map display names to the new Theme IDs
    val themeId = remember(theme.name) {
        when(theme.name.lowercase()) {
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
    }
    
    val isSelected = selectedThemeId == themeId || (selectedThemeId == "last_photo" && theme.imageUri != null && theme.imageUri == selectedThemeUri)
    
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(65.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (theme.imageUri != null) Color.LightGray else theme.primaryColor)
                .clickable { 
                    onThemeSelected(themeId, theme.imageUri, theme.name)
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
            
            if (isSelected) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.4f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Selected",
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(theme.name, fontSize = 11.sp, textAlign = TextAlign.Center, maxLines = 1)
    }
}