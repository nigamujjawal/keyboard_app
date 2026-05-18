package com.uj.desh.ui.activities

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.uj.desh.R
import com.uj.desh.keyboard.KeyboardSettings

class SettingsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            SettingsScreen(context = this)
        }
    }
}

// ─── Data ────────────────────────────────────────────────────────────────────

data class SettingsItem(
    val title: String,
    val icon: ImageVector,
    val onClick: () -> Unit = {}
)

// ─── Main Screen ─────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(context: Context) {
    val green = Color(0xFF2D7A5E)
    val lightGreen = Color(0xFFE8F5E9)

    val settingsItems = remember(context) {
        listOf(
            SettingsItem("Themes", Icons.Outlined.Palette, onClick = {
                context.startActivity(Intent(context, ThemeActivity::class.java))
            }),
            SettingsItem("Keyboard height", Icons.Outlined.Height, onClick = {
                context.startActivity(Intent(context, KeyboardHeightActivity::class.java))
            }),
            SettingsItem("Sound & vibration", Icons.Outlined.VolumeUp, onClick = {
                context.startActivity(Intent(context, SoundVibrationActivity::class.java))
            }),
            SettingsItem("Emojis, numbers & symbols", Icons.Outlined.SentimentSatisfied, onClick = {
                context.startActivity(Intent(context, EmojiNumberSettingsActivity::class.java))
            }),
            SettingsItem("Typing", Icons.Outlined.Keyboard),
            SettingsItem("Handwriting & gestures", Icons.Outlined.Gesture),
            SettingsItem("Extra features", Icons.Outlined.AutoFixHigh),
            SettingsItem("Accessibility", Icons.Outlined.AccessibilityNew),
            SettingsItem("Premium", Icons.Outlined.EmojiEvents),
            SettingsItem("Clear data", Icons.Outlined.CleaningServices),
            SettingsItem("Help", Icons.Outlined.HelpOutline),
            SettingsItem("About", Icons.Outlined.Info)
        )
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
                            Text("G", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Global Keyboard", fontWeight = FontWeight.Bold, fontSize = 18.sp)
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
            NavigationBar(containerColor = Color.White) {
                NavigationBarItem(
                    selected = false,
                    onClick = { context.startActivity(Intent(context, HomeActivity::class.java)) },
                    icon = { Icon(painterResource(id = R.drawable.ic_keyboard), null) },
                    label = { Text("Layouts") }
                )
                NavigationBarItem(
                    selected = false,
                    onClick = { context.startActivity(Intent(context, ThemeActivity::class.java)) },
                    icon = { Icon(Icons.Outlined.Palette, null) },
                    label = { Text("Themes") }
                )
                NavigationBarItem(
                    selected = true,
                    onClick = { },
                    icon = { Icon(Icons.Outlined.Settings, null, tint = green) },
                    label = { Text("Settings", color = green) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = green,
                        indicatorColor = lightGreen
                    )
                )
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
        ) {
            items(settingsItems.size) { index ->
                val item = settingsItems[index]
                SettingsRow(item, green)
                if (index < settingsItems.size - 1) {
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 56.dp),
                        thickness = 0.5.dp,
                        color = Color(0xFFEEEEEE)
                    )
                }
            }
        }
    }
}

@Composable
fun SettingsRow(item: SettingsItem, iconColor: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { item.onClick() }
            .padding(vertical = 16.dp, horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = item.icon,
            contentDescription = null,
            tint = iconColor,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = item.title,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            color = Color.Black,
            modifier = Modifier.weight(1f)
        )
    }
}