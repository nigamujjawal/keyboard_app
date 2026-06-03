package com.uj.desh.keyboard

import android.content.Context
import android.net.Uri
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun GboardDynamicHeader(
    suggestions: List<String>,
    textColor: Color,
    onClick: (String) -> Unit,
    isGridActive: Boolean = false,
    isVoiceActive: Boolean = false,
    onGridToggle: () -> Unit = {},
    onStickers: () -> Unit = {},
    onStickerClick: (Uri) -> Unit = {},
    onClipboard: () -> Unit = {},
    onTranslate: () -> Unit = {},
    onSettings: () -> Unit = {},
    fontViewModel: FontViewModel = remember { FontViewModel() },
    textStickerViewModel: TextStickerViewModel? = null,
    isTextStickerActive: Boolean = false,
    onTextStickerToggle: (Boolean) -> Unit = {},
    onMic: () -> Unit = {},
    themeBgColor: Color = Color.Transparent,
    hasSelection: Boolean = false,
    onCut: () -> Unit = {},
    onCopy: () -> Unit = {},
    onPaste: () -> Unit = {},
    onSelectAll: () -> Unit = {},
    onClearSelection: () -> Unit = {}
) {
    val infiniteTransition = rememberInfiniteTransition(label = "mic_pulse")
    val micScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.3f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mic_scale"
    )

    Box(modifier = Modifier.fillMaxWidth().height(48.dp).background(if (themeBgColor.alpha < 0.95f) Color.Transparent else themeBgColor)) {
        val uiContext = LocalContext.current
        AnimatedContent(
            targetState = when {
                hasSelection -> "Selection"
                isTextStickerActive -> "Stickers"
                isGridActive -> "Grid"
                suggestions.isNotEmpty() -> "Suggestions"
                else -> "Icons"
            },
            transitionSpec = { fadeIn(tween(80)).togetherWith(fadeOut(tween(80))) },
            label = "header_state"
        ) { state ->
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                when (state) {
                    "Selection" -> {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            // Close/Clear selection
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Clear Selection",
                                tint = textColor.copy(0.6f),
                                modifier = Modifier
                                    .size(20.dp)
                                    .lowLatencyClickable({ onClearSelection() })
                            )

                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Select All
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(textColor.copy(alpha = 0.05f))
                                        .clickable { onSelectAll() }
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Default.SelectAll, null, tint = GboardTeal, modifier = Modifier.size(16.dp))
                                    Text("Select All", fontSize = 11.sp, color = textColor, fontWeight = FontWeight.Bold)
                                }

                                // Cut
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(textColor.copy(alpha = 0.05f))
                                        .clickable { onCut() }
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Default.ContentCut, null, tint = GboardTeal, modifier = Modifier.size(16.dp))
                                    Text("Cut", fontSize = 11.sp, color = textColor, fontWeight = FontWeight.Bold)
                                }

                                // Copy
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(textColor.copy(alpha = 0.05f))
                                        .clickable { onCopy() }
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Default.ContentCopy, null, tint = GboardTeal, modifier = Modifier.size(16.dp))
                                    Text("Copy", fontSize = 11.sp, color = textColor, fontWeight = FontWeight.Bold)
                                }

                                // Paste
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(textColor.copy(alpha = 0.05f))
                                        .clickable { onPaste() }
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Default.ContentPaste, null, tint = GboardTeal, modifier = Modifier.size(16.dp))
                                    Text("Paste", fontSize = 11.sp, color = textColor, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                    "Stickers" -> {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Close, null,
                                tint = textColor.copy(0.6f),
                                modifier = Modifier.size(24.dp).lowLatencyClickable({ onTextStickerToggle(false) })
                            )
                            Spacer(modifier = Modifier.width(8.dp))

                            // Live sticker preview — tappable to send
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .padding(vertical = 4.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color.White)
                                    .border(1.dp, Color(0xFFE0E0E0), RoundedCornerShape(8.dp))
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) {
                                        val vm = textStickerViewModel
                                        if (vm != null && vm.inputText.isNotEmpty()) {
                                            vm.createTextSticker(uiContext) { uri ->
                                                onStickerClick(uri)
                                            }
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                val vm = textStickerViewModel
                                val previewText = vm?.inputText ?: ""
                                val design = vm?.selectedDesign
                                
                                if (design != null) {
                                    Text(
                                        text = previewText.ifEmpty { "Type something" },
                                        color = if (previewText.isEmpty()) Color.LightGray else Color(design.textColor),
                                        fontSize = 18.sp,
                                        style = TextStyle(
                                            shadow = Shadow(
                                                color = Color(design.shadowColor),
                                                offset = Offset(1f, 1f),
                                                blurRadius = design.shadowRadius
                                            )
                                        ),
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 8.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            // Send button
                            Icon(
                                Icons.AutoMirrored.Filled.Send, "Send Sticker",
                                tint = GboardTeal,
                                modifier = Modifier.size(24.dp).lowLatencyClickable({
                                    val vm = textStickerViewModel
                                    if (vm != null && vm.inputText.isNotEmpty()) {
                                        vm.createTextSticker(uiContext) { uri ->
                                            onStickerClick(uri)
                                        }
                                    }
                                })
                            )
                        }
                    }
                    "Grid" -> {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = textColor.copy(0.6f), modifier = Modifier.size(20.dp).lowLatencyClickable({ onGridToggle() }))
                        Spacer(modifier = Modifier.width(16.dp))
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Icon(Icons.Default.AddReaction, "Stickers", tint = textColor.copy(0.6f), modifier = Modifier.size(20.dp).lowLatencyClickable({ onStickers() }))
                            
                            // Text Sticker Toggle Icon
                            Icon(
                                Icons.Default.ChatBubbleOutline, 
                                "Text Stickers", 
                                tint = if (isTextStickerActive) GboardTeal else textColor.copy(0.6f), 
                                modifier = Modifier.size(20.dp).lowLatencyClickable({ 
                                    onTextStickerToggle(!isTextStickerActive)
                                    onGridToggle() // Close grid to reveal sticker strip
                                })
                            )

                            Icon(Icons.AutoMirrored.Filled.Assignment, null, tint = textColor.copy(0.6f), modifier = Modifier.size(20.dp).lowLatencyClickable({ onClipboard() }))
                            
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .lowLatencyClickable({ fontViewModel.toggleFontStrip() }),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (fontViewModel.selectedFont == FontStyle.NORMAL) "A" else {
                                        val ex = fontViewModel.selectedFont.example
                                        if (ex.isEmpty()) "A" else {
                                            val cp = ex.codePointAt(0)
                                            String(Character.toChars(cp))
                                        }
                                    },
                                    color = if (fontViewModel.isFontStripVisible) GboardTeal else textColor.copy(0.6f),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            
                            Icon(Icons.Default.Translate, null, tint = textColor.copy(0.6f), modifier = Modifier.size(20.dp).lowLatencyClickable({ onTranslate() }))
                            Icon(Icons.Default.Settings, null, tint = textColor.copy(0.6f), modifier = Modifier.size(20.dp).lowLatencyClickable({ onSettings() }))
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Icon(
                            imageVector = Icons.Default.Mic,
                            contentDescription = "Voice",
                            tint = if (isVoiceActive) GboardTeal else textColor.copy(0.6f),
                            modifier = Modifier
                                .size(22.dp)
                                .scale(if (isVoiceActive) micScale else 1f)
                                .lowLatencyClickable({ onMic() })
                        )
                    }
                    "Suggestions" -> {
                        Icon(Icons.Default.GridView, null, tint = textColor.copy(0.6f), modifier = Modifier.size(20.dp).lowLatencyClickable({ onGridToggle() }))
                        Row(
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            suggestions.forEach { suggestion ->
                                // ✅ FIX: capture the latest click callback via rememberUpdatedState
                                // so that pointerInput always calls the correct suggestion even
                                // after the list recomposes with new words.
                                val currentSuggestion by rememberUpdatedState(suggestion)
                                Text(
                                    text = suggestion,
                                    color = textColor,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier
                                        // Key on suggestion so pointerInput re-binds when the word changes
                                        .pointerInput(suggestion) {
                                            detectTapGestures(onTap = { onClick(currentSuggestion) })
                                        }
                                        .padding(horizontal = 8.dp),
                                    maxLines = 1
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.Default.Mic,
                            contentDescription = "Voice",
                            tint = if (isVoiceActive) GboardTeal else textColor.copy(0.6f),
                            modifier = Modifier
                                .size(22.dp)
                                .scale(if (isVoiceActive) micScale else 1f)
                                .lowLatencyClickable({ onMic() })
                        )
                    }
                    else -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.GridView, null, tint = textColor.copy(0.6f), modifier = Modifier.size(20.dp).lowLatencyClickable({ onGridToggle() }))
                            Icon(Icons.Default.AddReaction, "Stickers", tint = textColor.copy(0.6f), modifier = Modifier.size(20.dp).lowLatencyClickable({ onStickers() }))
                            Icon(Icons.AutoMirrored.Filled.Assignment, null, tint = textColor.copy(0.6f), modifier = Modifier.size(20.dp).lowLatencyClickable({ onClipboard() }))
                            // Font Icon ("A") replacing Magic icon in default header
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .lowLatencyClickable({ fontViewModel.toggleFontStrip() }),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (fontViewModel.selectedFont == FontStyle.NORMAL) "A" else {
                                        val ex = fontViewModel.selectedFont.example
                                        if (ex.isEmpty()) "A" else {
                                            val cp = ex.codePointAt(0)
                                            String(Character.toChars(cp))
                                        }
                                    },
                                    color = if (fontViewModel.isFontStripVisible) GboardTeal else textColor.copy(0.6f),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )

                            }
                            Icon(Icons.Default.Translate, null, tint = textColor.copy(0.6f), modifier = Modifier.size(20.dp).lowLatencyClickable({ onTranslate() }))
                            Icon(Icons.Default.Settings, null, tint = textColor.copy(0.6f), modifier = Modifier.size(20.dp).lowLatencyClickable({ onSettings() }))
                            Icon(
                                imageVector = Icons.Default.Mic,
                                contentDescription = "Voice",
                                tint = if (isVoiceActive) GboardTeal else textColor.copy(0.6f),
                                modifier = Modifier
                                    .size(22.dp)
                                    .scale(if (isVoiceActive) micScale else 1f)
                                    .lowLatencyClickable({ onMic() })
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun QuickEmojiRow(textColor: Color, onKeyPress: (String) -> Unit, onMoreEmoji: () -> Unit = {}) {
    val quickEmojis = listOf("😊","😂","❤️","🙏","🥰","🤣","👍","😭","👥")
    Row(
        modifier = Modifier.fillMaxWidth().height(42.dp).padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        quickEmojis.forEach { emoji ->
            Text(
                emoji,
                fontSize = 20.sp,
                modifier = Modifier.lowLatencyClickable({ onKeyPress(emoji) }).padding(4.dp)
            )
        }
        Icon(
            Icons.Default.MoreHoriz,
            null,
            tint = textColor.copy(0.5f),
            modifier = Modifier.size(20.dp).clickable { onMoreEmoji() }
        )
    }
}

@Composable
fun NumberRow(
    textColor: Color,
    keyColor: Color,
    onKeyPress: (String) -> Unit,
    onFeedback: (String) -> Unit,
    showBorders: Boolean = true,
    fontViewModel: FontViewModel = remember { FontViewModel() }
) {
    val numbers = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
    val hints = listOf("१", "२", "३", "४", "५", "६", "७", "८", "९", "०")
    
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        numbers.forEachIndexed { i, num ->
            GboardKey(
                text = fontViewModel.applyFont(num),
                hint = hints[i],
                modifier = Modifier.weight(1f),
                onClick = {
                    onKeyPress(num)
                    onFeedback(num)
                },
                bgColor = keyColor,
                textColor = textColor,
                onFeedback = onFeedback,
                showBorders = showBorders,
                onLongClick = {
                    onKeyPress(hints[i])
                    onFeedback(hints[i])
                }
            )
        }
    }
}

@Composable
fun FontSelectionStrip(viewModel: FontViewModel, textColor: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        FontStyle.entries.forEach { style ->
            val isSelected = viewModel.selectedFont == style
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isSelected) GboardTeal.copy(0.15f) else Color.Transparent)
                    .clickable { 
                        viewModel.selectedFont = style
                    }
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Text(
                    text = style.example,
                    color = if (isSelected) GboardTeal else textColor,
                    fontSize = 16.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                )
                Text(
                    text = style.label,
                    color = if (isSelected) GboardTeal.copy(0.7f) else textColor.copy(0.4f),
                    fontSize = 10.sp
                )
            }
        }
    }
}

@Composable
fun StickerDesignStrip(viewModel: TextStickerViewModel, textColor: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        viewModel.designs.forEach { design ->
            val isSelected = viewModel.selectedDesign.id == design.id
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isSelected) GboardTeal.copy(0.15f) else Color.Transparent)
                    .border(
                        if (isSelected) 1.5.dp else 0.dp, 
                        if (isSelected) GboardTeal else Color.Transparent, 
                        RoundedCornerShape(10.dp)
                    )
                    .clickable { 
                        viewModel.selectedDesign = design
                    }
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text(
                    text = design.label,
                    color = Color(design.textColor),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    style = TextStyle(
                        shadow = Shadow(
                            color = Color(design.shadowColor),
                            offset = Offset(0.5f, 0.5f),
                            blurRadius = 2f
                        )
                    )
                )
            }
        }
    }
}
