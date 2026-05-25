package com.uj.desh.keyboard

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class ToolItem(
    val label: String,
    val subtitle: String,
    val icon: ImageVector,
    val iconColor: Color,
    val sectionCode: String
)

private data class LayoutItem(
    val title: String,
    val subtitle: String,
    val layoutCode: String,
    val isDefault: Boolean
)

@Composable
fun GridMenuKeyboard(
    onSectionSelect: (String) -> Unit,
    onLayoutSelect: (String) -> Unit,
    textColor: Color,
    currentLayout: String,
    heightScale: Float = 1.0f,
    themeBgColor: Color = Color.Transparent,
    themeKeyColor: Color = Color.Transparent
) {
    val context = LocalContext.current
    val isDark = textColor.luminance() > 0.5f
    
    var activeTab by remember { mutableStateOf("Tools") } // "Tools" or "Layout"
    
    val activeColor = if (isDark) Color(0xFF80CBC4) else Color(0xFF0F6B45)
    val inactiveColor = if (isDark) Color(0xFF9E9E9E) else Color(0xFF757575)
    val containerBg = if (themeBgColor != Color.Transparent) themeBgColor else (if (isDark) Color(0xFF161719) else Color(0xFFF7F7F8))
    
    val toolItems = remember {
        listOf(
            ToolItem("Text Sticker", "Add creative\ntext stickers", Icons.Default.ChatBubbleOutline, Color(0xFF7C4DFF), "Text Sticker"),
            ToolItem("Translate", "Translate text\ninstantly", Icons.Default.Translate, Color(0xFF607D8B), "Translate"),
            ToolItem("Clipboard", "Access your\ncopied text", Icons.AutoMirrored.Filled.Assignment, Color(0xFF4CAF50), "Clipboard"),
            ToolItem("Emoji", "Express with\nemojis", Icons.Default.EmojiEmotions, Color(0xFFFFB300), "Emoji"),
            ToolItem("GIF", "Search and share\nGIFs", Icons.Default.Gif, Color(0xFFE91E63), "GIF"),
            ToolItem("Number Pad", "Easy number\ninput", Icons.Default.Dialpad, Color(0xFF2196F3), "Number Pad"),
            ToolItem("Shayari", "Express your\nfeelings", Icons.Default.AutoStories, Color(0xFFFF4081), "Shayari"),
            ToolItem("Jokes", "Get daily\nlaughs", Icons.Default.SentimentVerySatisfied, Color(0xFFFF9100), "Jokes"),
            ToolItem("Location", "Share places\neasily", Icons.Default.LocationOn, Color(0xFF00C853), "Location"),
            ToolItem("Themes", "Customize your\nkeyboard", Icons.Default.Palette, Color(0xFF9C27B0), "Themes"),
            ToolItem("Stickers", "Explore fun\nstickers", Icons.Default.AddReaction, Color(0xFFE040FB), "Stickers"),
            ToolItem("Settings", "Configure your\nsettings", Icons.Default.Settings, Color(0xFF78909C), "Settings")
        )
    }
    
    val layoutItems = remember {
        listOf(
            LayoutItem("English (QWERTY)", "Standard QWERTY layout", "English", isDefault = true),
            LayoutItem("Hindi (Phonetic)", "Type in English to write in Hindi", "abc \u2192 \u0939\u093F\u0902\u0926\u0940", isDefault = false),
            LayoutItem("Hindi (Akshar)", "Native Hindi keyboard layout", "\u0905\u0915\u094D\u0937\u0930", isDefault = false),
            LayoutItem("English (Handwriting)", "Draw letters directly on screen", "Handwriting", isDefault = false)
        )
    }
    
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height((280 * heightScale).dp)
            .background(containerBg)
            .padding(top = 8.dp, bottom = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Tab Headers Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Tab 1: Keyboard Tools
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (activeTab == "Tools") {
                            if (isDark) Color(0xFF2E3135) else Color.White
                        } else {
                            if (isDark) Color(0xFF25272A) else Color(0xFFEFEFED)
                        }
                    )
                    .border(
                        width = 1.dp,
                        color = if (activeTab == "Tools") activeColor else (if (isDark) Color(0xFF333538) else Color(0xFFE8E8E8)),
                        shape = RoundedCornerShape(12.dp)
                    )
                    .clickable { activeTab = "Tools" },
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Apps,
                        contentDescription = "Keyboard Tools",
                        tint = if (activeTab == "Tools") activeColor else inactiveColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Keyboard Tools",
                        fontSize = 13.sp,
                        fontWeight = if (activeTab == "Tools") FontWeight.Bold else FontWeight.Medium,
                        color = if (activeTab == "Tools") activeColor else inactiveColor
                    )
                }
            }
            
            // Tab 2: Keyboard Layout
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (activeTab == "Layout") {
                            if (isDark) Color(0xFF2E3135) else Color.White
                        } else {
                            if (isDark) Color(0xFF25272A) else Color(0xFFEFEFED)
                        }
                    )
                    .border(
                        width = 1.dp,
                        color = if (activeTab == "Layout") activeColor else (if (isDark) Color(0xFF333538) else Color(0xFFE8E8E8)),
                        shape = RoundedCornerShape(12.dp)
                    )
                    .clickable { activeTab = "Layout" },
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Keyboard,
                        contentDescription = "Keyboard Layout",
                        tint = if (activeTab == "Layout") activeColor else inactiveColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Keyboard Layout",
                        fontSize = 13.sp,
                        fontWeight = if (activeTab == "Layout") FontWeight.Bold else FontWeight.Medium,
                        color = if (activeTab == "Layout") activeColor else inactiveColor
                    )
                }
            }
        }
        
        HorizontalDivider(
            color = if (isDark) Color(0xFF333538) else Color(0xFFE8E8E8),
            thickness = 0.5.dp,
            modifier = Modifier.padding(horizontal = 12.dp)
        )
        
        // Tab Contents
        if (activeTab == "Tools") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                Text(
                    text = "KEYBOARD TOOLS",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isDark) Color(0xFFB0B0B0) else Color(0xFF757575),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
                )
                
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(toolItems.size) { index ->
                        val item = toolItems[index]
                        ToolCard(
                            label = item.label,
                            subtitle = item.subtitle,
                            icon = item.icon,
                            iconColor = item.iconColor,
                            textColor = textColor,
                            isDark = isDark,
                            onClick = { onSectionSelect(item.sectionCode) }
                        )
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                Text(
                    text = "KEYBOARD LAYOUT",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isDark) Color(0xFFB0B0B0) else Color(0xFF757575),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 1.dp)
                )
                
                Text(
                    text = "Choose your preferred keyboard layout.",
                    fontSize = 11.sp,
                    color = if (isDark) Color(0xFF808080) else Color(0xFF666666),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 1.dp)
                )
                
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(layoutItems.size) { index ->
                        val item = layoutItems[index]
                        LayoutRow(
                            title = item.title,
                            subtitle = item.subtitle,
                            layoutCode = item.layoutCode,
                            isDefault = item.isDefault,
                            isSelected = currentLayout == item.layoutCode,
                            isDark = isDark,
                            activeColor = activeColor,
                            onClick = { onLayoutSelect(item.layoutCode) }
                        )
                    }
                    
                    item {
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = "Info",
                                tint = activeColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Changing the layout will not delete your personal data.",
                                fontSize = 11.sp,
                                color = if (isDark) Color(0xFF9E9E9E) else Color(0xFF757575)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ToolCard(
    label: String,
    subtitle: String,
    icon: ImageVector,
    iconColor: Color,
    textColor: Color,
    isDark: Boolean,
    onClick: () -> Unit
) {
    val cardBg = if (isDark) Color(0xFF25272A) else Color.White
    val cardBorder = if (isDark) Color(0xFF333538) else Color(0xFFE8E8E8)
    
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(cardBg)
            .border(1.dp, cardBorder, RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .padding(horizontal = 4.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .background(iconColor.copy(alpha = 0.08f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconColor,
                modifier = Modifier.size(20.dp)
            )
        }
        
        Spacer(modifier = Modifier.height(6.dp))
        
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (isDark) Color.White else Color.Black,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        
        Spacer(modifier = Modifier.height(2.dp))
        
        Text(
            text = subtitle,
            fontSize = 8.5.sp,
            color = if (isDark) Color(0xFF9E9E9E) else Color(0xFF757575),
            textAlign = TextAlign.Center,
            lineHeight = 10.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 2.dp)
        )
    }
}

@Composable
private fun LayoutRow(
    title: String,
    subtitle: String,
    layoutCode: String,
    isDefault: Boolean,
    isSelected: Boolean,
    isDark: Boolean,
    activeColor: Color,
    onClick: () -> Unit
) {
    val cardBg = if (isSelected) {
        if (isDark) activeColor.copy(alpha = 0.08f) else activeColor.copy(alpha = 0.04f)
    } else {
        if (isDark) Color(0xFF25272A) else Color.White
    }
    
    val cardBorderColor = if (isSelected) {
        activeColor
    } else {
        if (isDark) Color(0xFF333538) else Color(0xFFE8E8E8)
    }
    
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(cardBg)
            .border(1.5.dp, cardBorderColor, RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        MiniKeyboardPreview(layout = layoutCode, isDark = isDark, activeColor = activeColor)
        
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isDark) Color.White else Color.Black
                )
                
                if (isDefault) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (isDark) Color(0xFF0F5A37) else Color(0xFFE8F5E9))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "Default",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDark) Color(0xFF81C784) else Color(0xFF2E7D32)
                        )
                    }
                }
            }
            
            Text(
                text = subtitle,
                fontSize = 11.sp,
                color = if (isDark) Color(0xFF9E9E9E) else Color(0xFF757575)
            )
        }
        
        if (isSelected) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = "Selected",
                tint = activeColor,
                modifier = Modifier.size(22.dp)
            )
        } else {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .border(
                        width = 1.5.dp,
                        color = if (isDark) Color(0xFF666666) else Color(0xFFCCCCCC),
                        shape = CircleShape
                    )
            )
        }
    }
}

@Composable
private fun MiniKeyboardPreview(
    layout: String,
    isDark: Boolean,
    activeColor: Color
) {
    val previewBg = if (isDark) Color(0xFF1E2124) else Color(0xFFF5F5F7)
    val keyBg = if (isDark) Color(0xFF333639) else Color.White
    val keyText = if (isDark) Color.White.copy(alpha = 0.8f) else Color.Black.copy(alpha = 0.8f)
    
    Box(
        modifier = Modifier
            .size(width = 68.dp, height = 44.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(previewBg)
            .border(0.5.dp, if (isDark) Color(0xFF3C3F41) else Color(0xFFE0E0E2), RoundedCornerShape(6.dp))
            .padding(3.dp),
        contentAlignment = Alignment.Center
    ) {
        if (layout == "Handwriting") {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val path = androidx.compose.ui.graphics.Path().apply {
                    moveTo(size.width * 0.2f, size.height * 0.7f)
                    quadraticTo(
                        size.width * 0.4f, size.height * 0.2f,
                        size.width * 0.6f, size.height * 0.6f
                    )
                    quadraticTo(
                        size.width * 0.8f, size.height * 0.3f,
                        size.width * 0.9f, size.height * 0.4f
                    )
                }
                drawPath(
                    path = path,
                    color = activeColor,
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }
        } else {
            val rows = when (layout) {
                "English" -> listOf(
                    listOf("q", "w", "e", "r", "t", "y"),
                    listOf("a", "s", "d", "f", "g", "h"),
                    listOf("z", "x", "c", "v", "b", "n")
                )
                "abc \u2192 \u0939\u093F\u0902\u0926\u0940" -> listOf(
                    listOf("a", "b", "c"),
                    listOf("\u2192"),
                    listOf("\u0905", "\u092C", "\u0938")
                )
                else -> listOf(
                    listOf("\u0915", "\u0916", "\u0917", "\u0918"),
                    listOf("\u091A", "\u091B", "\u091C", "\u091D"),
                    listOf("\u092F", "\u0930", "\u0932", "\u0935")
                )
            }
            
            Column(
                verticalArrangement = Arrangement.spacedBy(1.5.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxSize()
            ) {
                rows.forEach { rowKeys ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(1.5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        rowKeys.forEach { char ->
                            Box(
                                modifier = Modifier
                                    .size(width = if (rowKeys.size <= 3) 14.dp else 8.dp, height = 10.dp)
                                    .clip(RoundedCornerShape(1.5.dp))
                                    .background(keyBg)
                                    .border(0.2.dp, if (isDark) Color.Black.copy(0.3f) else Color.Black.copy(0.08f), RoundedCornerShape(1.5.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = char,
                                    fontSize = if (rowKeys.size <= 3) 5.sp else 4.sp,
                                    color = keyText,
                                    fontWeight = FontWeight.Bold,
                                    lineHeight = 5.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

