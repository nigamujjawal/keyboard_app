package com.uj.desh.ui.activities

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.KeyboardReturn
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.uj.desh.keyboard.KeyboardSettings

class AccessibilityActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            AccessibilityScreen(
                context = this,
                onBackClick = { finish() }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccessibilityScreen(
    context: Context,
    onBackClick: () -> Unit
) {
    val settings = remember { KeyboardSettings(context) }
    
    var isHighContrastEnabled by remember {
        mutableStateOf(settings.isHighContrastModeEnabled)
    }
    
    var selectedThemeOption by remember {
        mutableIntStateOf(settings.highContrastThemeOption)
    }
    
    var isGlideEnabled by remember {
        mutableStateOf(settings.isGlideTypingEnabled)
    }

    val green = Color(0xFF2D7A5E)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Accessibility", fontWeight = FontWeight.Bold, fontSize = 18.sp) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = {}) { Icon(Icons.Outlined.HelpOutline, null, tint = Color.Black) }
                    IconButton(onClick = {}) { Icon(Icons.Default.MoreVert, null, tint = Color.Black) }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        },
        containerColor = Color(0xFFF5F5F5)
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
        ) {
            // Main control card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    // Title and toggle row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "High contrast mode",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.Black
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Show keyboard in high contrast for better visibility",
                                fontSize = 13.sp,
                                color = Color.Gray,
                                lineHeight = 18.sp
                            )
                        }

                        Switch(
                            checked = isHighContrastEnabled,
                            onCheckedChange = { isChecked ->
                                isHighContrastEnabled = isChecked
                                settings.isHighContrastModeEnabled = isChecked
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = green,
                                uncheckedThumbColor = Color.Gray,
                                uncheckedTrackColor = Color(0xFFE0E0E0)
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // Theme selector cards row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Card 1: Yellow option
                        AccessibilityThemeCard(
                            modifier = Modifier.weight(1f),
                            textColor = Color.White,
                            spaceColor = Color.White,
                            dotColor = Color(0xFFFFD54F),
                            isSelected = selectedThemeOption == 0,
                            isEnabled = isHighContrastEnabled,
                            onClick = {
                                if (isHighContrastEnabled) {
                                    selectedThemeOption = 0
                                    settings.highContrastThemeOption = 0
                                }
                            }
                        )

                        // Card 2: Teal/Cyan option
                        AccessibilityThemeCard(
                            modifier = Modifier.weight(1f),
                            textColor = Color.Gray,
                            spaceColor = Color.Gray,
                            dotColor = Color(0xFF00E5FF),
                            isSelected = selectedThemeOption == 1,
                            isEnabled = isHighContrastEnabled,
                            onClick = {
                                if (isHighContrastEnabled) {
                                    selectedThemeOption = 1
                                    settings.highContrastThemeOption = 1
                                }
                            }
                        )
                    }
                }
            }

            // Glide typing control card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Glide typing",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Input words by sliding your finger across the letters",
                            fontSize = 13.sp,
                            color = Color.Gray,
                            lineHeight = 18.sp
                        )
                    }

                    Switch(
                        checked = isGlideEnabled,
                        onCheckedChange = { isChecked ->
                            isGlideEnabled = isChecked
                            settings.isGlideTypingEnabled = isChecked
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = green,
                            uncheckedThumbColor = Color.Gray,
                            uncheckedTrackColor = Color(0xFFE0E0E0)
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // Keyboard Preview Box (at the bottom, just like standard keyboards)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (isHighContrastEnabled) Color(0xFF12131A) else Color(0xFFE3E4E8))
                    .padding(vertical = 8.dp, horizontal = 4.dp)
            ) {
                // Determine preview colors
                val kbBg = if (isHighContrastEnabled) Color(0xFF12131A) else Color(0xFFE3E4E8)
                val keyBg = if (isHighContrastEnabled) Color(0xFF2D303D) else Color.White
                val keyTextColor = if (isHighContrastEnabled) Color.White else Color.Black
                
                val funcBg = if (isHighContrastEnabled) {
                    if (selectedThemeOption == 0) Color(0xFFFFD54F) else Color(0xFF00E5FF)
                } else {
                    Color(0xFFCFD2D9)
                }

                val funcTextColor = if (isHighContrastEnabled) Color.Black else Color.Black

                // Row 1: q w e r t y u i o p
                KeyboardPreviewRow(
                    keys = listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p"),
                    keyBg = keyBg,
                    textColor = keyTextColor
                )

                Spacer(modifier = Modifier.height(6.dp))

                // Row 2: a s d f g h j k l
                KeyboardPreviewRow(
                    keys = listOf("a", "s", "d", "f", "g", "h", "j", "k", "l"),
                    keyBg = keyBg,
                    textColor = keyTextColor,
                    sidePadding = 16.dp
                )

                Spacer(modifier = Modifier.height(6.dp))

                // Row 3: Shift z x c v b n m Backspace
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // Shift Key
                    Box(
                        modifier = Modifier
                            .weight(1.3f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(funcBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.ArrowUpward,
                            contentDescription = null,
                            tint = funcTextColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    // Alphabet letters
                    listOf("z", "x", "c", "v", "b", "n", "m").forEach { key ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(keyBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = key, color = keyTextColor, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                        }
                    }

                    // Delete Key
                    Box(
                        modifier = Modifier
                            .weight(1.3f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(funcBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Backspace,
                            contentDescription = null,
                            tint = funcTextColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Row 4: ?123 Globe Space . Return
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // ?123 Key
                    Box(
                        modifier = Modifier
                            .weight(1.4f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(funcBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = "?123", color = funcTextColor, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }

                    // Globe / Language Key
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(funcBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Language,
                            contentDescription = null,
                            tint = funcTextColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    // Spacebar Key
                    Box(
                        modifier = Modifier
                            .weight(4.2f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(keyBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Global Keyboard",
                            color = keyTextColor.copy(alpha = 0.6f),
                            fontSize = 13.sp
                        )
                    }

                    // Period Key
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(funcBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = ".", color = funcTextColor, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }

                    // Return Key
                    Box(
                        modifier = Modifier
                            .weight(1.4f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(funcBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardReturn,
                            contentDescription = null,
                            tint = funcTextColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun KeyboardPreviewRow(
    keys: List<String>,
    keyBg: Color,
    textColor: Color,
    sidePadding: androidx.compose.ui.unit.Dp = 4.dp
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = sidePadding),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        keys.forEach { key ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(keyBg),
                contentAlignment = Alignment.Center
            ) {
                Text(text = key, color = textColor, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
}

@Composable
fun AccessibilityThemeCard(
    modifier: Modifier = Modifier,
    textColor: Color,
    spaceColor: Color,
    dotColor: Color,
    isSelected: Boolean,
    isEnabled: Boolean,
    onClick: () -> Unit
) {
    val alpha = if (isEnabled) 1.0f else 0.4f

    Box(
        modifier = modifier
            .height(84.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF1E212B).copy(alpha = alpha))
            .border(
                width = 2.dp,
                color = if (isSelected && isEnabled) Color(0xFF2D7A5E) else Color.Transparent,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(enabled = isEnabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(12.dp)
        ) {
            Text(
                text = "Aa",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = textColor.copy(alpha = alpha)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Mock spacebar
                Box(
                    modifier = Modifier
                        .width(44.dp)
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(spaceColor.copy(alpha = alpha))
                )
                Spacer(modifier = Modifier.width(8.dp))
                // Dot
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(dotColor.copy(alpha = alpha))
                )
            }
        }

        if (isSelected && isEnabled) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(6.dp),
                contentAlignment = Alignment.TopEnd
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier
                        .size(16.dp)
                        .background(Color(0xFF2D7A5E), CircleShape)
                        .padding(2.dp)
                )
            }
        }
    }
}
