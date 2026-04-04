package com.uj.desh.ui.activities

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
    val primaryColor: Color,
    val secondaryColor: Color = Color.Transparent,
    val isDark: Boolean = false,
    val hasDownload: Boolean = false
)

// ─── Main Screen ─────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemeScreen(context: Context) {
    val settings = remember { KeyboardSettings(context) }
    var showBorders by remember { mutableStateOf(settings.showKeyBorders) }
    val green = Color(0xFF2D7A5E)
    val lightGreen = Color(0xFFE8F5E9)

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
                    @Suppress("DEPRECATION")
                    IconButton(onClick = {}) { Icon(Icons.Outlined.HelpOutline, null, tint = Color.Black) }
                    IconButton(onClick = {}) { Icon(Icons.Default.MoreVert, null, tint = Color.Black) }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        },
        bottomBar = {
            Column {
                // Show Key Borders Switch
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White)
                        .padding(horizontal = 24.dp, vertical = 12.dp),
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
                // Bottom Navigation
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
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = green,
                            indicatorColor = lightGreen
                        )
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
        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(16.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Color.White)
                .padding(bottom = 16.dp)
        ) {
            item { SectionHeader("My themes") }
            item { AddPhotoCard() }

            item { SectionHeader("Default") }
            item {
                LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    val defaults = listOf(
                        ThemePreview("System auto", Color(0xFF121212), Color(0xFFF5F5F5)),
                        ThemePreview("Dark", Color(0xFF121212), isDark = true),
                        ThemePreview("Light", Color(0xFFE8EAED)),
                        ThemePreview("Dynamic", Color(0xFFD7DBE8))
                    )
                    items(defaults) { ThemeCard(it) }
                }
            }

            item { SectionHeader("Colors") }
            item {
                LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    val colors = listOf(
                        ThemePreview("Dark Grey", Color(0xFF3C4043)),
                        ThemePreview("Pale Green", Color(0xFFE8F5E9)),
                        ThemePreview("Blue", Color(0xFF1967D2)),
                        ThemePreview("Red", Color(0xFFD93025))
                    )
                    items(colors) { ThemeCard(it) }
                }
            }

            item { SectionHeader("Patterns") }
            item {
                LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    val patterns = listOf(
                        ThemePreview("Mesh", Color(0xFF8E24AA)),
                        ThemePreview("Teal", Color(0xFF00897B)),
                        ThemePreview("Download 1", Color(0xFF263238), hasDownload = true)
                    )
                    items(patterns) { ThemeCard(it) }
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
        fontSize = 16.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(start = 16.dp, top = 20.dp, bottom = 12.dp)
    )
}

@Composable
fun AddPhotoCard() {
    Box(
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .width(100.dp)
            .height(70.dp)
            .drawBehindDashedBorder(Color.LightGray)
            .clickable { },
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Default.AddPhotoAlternate, null, tint = Color.Gray, modifier = Modifier.size(24.dp))
            Text("Add Photo", fontSize = 10.sp, color = Color.Gray)
        }
    }
}

@Composable
fun ThemeCard(theme: ThemePreview) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(100.dp)) {
        val cardBackground = if (theme.secondaryColor != Color.Transparent) {
            Modifier.background(Brush.horizontalGradient(listOf(theme.primaryColor, theme.secondaryColor)))
        } else {
            Modifier.background(theme.primaryColor)
        }

        val context = LocalContext.current
        val settings = remember { KeyboardSettings(context) }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(65.dp)
                .clip(RoundedCornerShape(8.dp))
                .then(cardBackground)
                .clickable { 
                    settings.selectedTheme = theme.name
                },   
            contentAlignment = Alignment.Center
        ) {
            Text("Aa", color = if (theme.isDark || theme.primaryColor.luminance() < 0.5f) Color.White else Color.Black, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            
            // Bottom preview bar
            Box(modifier = Modifier.align(Alignment.BottomStart).padding(8.dp).fillMaxWidth(0.6f).height(6.dp).background(Color.White.copy(alpha = 0.3f), CircleShape))
            
            // Small color dot
            Box(modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp).size(8.dp).background(Color(0xFF4DB6AC), CircleShape))

            if (theme.hasDownload) {
                Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.2f)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.FileDownload, null, tint = Color.White, modifier = Modifier.size(20.dp))
                }
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(theme.name, fontSize = 11.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    }
}

// ─── Utils ───────────────────────────────────────────────────────────────────

fun Color.luminance(): Float = (0.2126f * r + 0.7152f * g + 0.0722f * b)

private val Color.r get() = red
private val Color.g get() = green
private val Color.b get() = blue

fun Modifier.drawBehindDashedBorder(color: Color) = this.border(
    width = 1.dp,
    color = color,
    shape = RoundedCornerShape(8.dp) // Using standard border for now as custom dash requires Canvas
)