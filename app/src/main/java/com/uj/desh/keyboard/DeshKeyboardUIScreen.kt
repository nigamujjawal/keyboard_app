package com.uj.desh.keyboard

import android.content.Context
import android.media.AudioManager
import android.view.HapticFeedbackConstants
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.KeyboardReturn
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import coil.compose.AsyncImage
import kotlinx.coroutines.delay

// ── Gboard Style Design Tokens ──────────────────────────────────────────────
private val GboardLightBg      = Color(0xFFE8EAED)
private val GboardLightKey     = Color(0xFFFFFFFF)
private val GboardLightFuncKey = Color(0xFFDADCE0)
private val GboardDarkBg       = Color(0xFF171717)
private val GboardDarkKey      = Color(0xFF3C4043)
private val GboardDarkFuncKey  = Color(0xFF303134)
private val GboardTeal         = Color(0xFF4DB6AC)
private val TextHint           = Color(0xFF80868B)

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun DeshKeyboardUIScreen(
    onKeyPress: (String) -> Unit,
    onDelete: () -> Unit,
    onSpace: () -> Unit,
    onEnter: () -> Unit,
    suggestions: List<String> = emptyList(),
    onSuggestionClick: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val view = LocalView.current
    val settings = remember { KeyboardSettings(context) }
    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val handwritingManager = remember { HandwritingManager().apply { initialize() } }
    
    var currentLayout by remember { mutableStateOf(settings.selectedLayout) }
    var selectedTheme by remember { mutableStateOf(settings.selectedTheme) }
    var isShiftActive by remember { mutableStateOf(false) }
    var isSymbols     by remember { mutableStateOf(false) }
    var isEmoji       by remember { mutableStateOf(false) }
    var showKeyBorders by remember { mutableStateOf(settings.showKeyBorders) }
    var bgImageUri    by remember { mutableStateOf(settings.backgroundImageUri) }

    val glidePath = remember { mutableStateListOf<Offset>() }
    val keyPos = remember { mutableMapOf<String, Rect>() }
    val swipedChars = remember { mutableStateListOf<String>() }

    val triggerFeedback = {
        if (settings.vibrateOnKey) view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        if (settings.soundOnKey) audioManager.playSoundEffect(AudioManager.FX_KEYPRESS_STANDARD)
    }

    DisposableEffect(context) {
        val prefs = context.getSharedPreferences("keyboard_settings", Context.MODE_PRIVATE)
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { p, key ->
            if (key == "selected_layout") currentLayout = p.getString(key, "English") ?: "English"
            if (key == "selected_theme") selectedTheme = p.getString(key, "Light") ?: "Light"
            if (key == "show_key_borders") showKeyBorders = p.getBoolean(key, true)
            if (key == "background_image_uri") bgImageUri = p.getString(key, null)
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    val isDark = selectedTheme.contains("Dark", true) || selectedTheme == "1A1A1A" || selectedTheme == "Blue" || selectedTheme == "Red"
    val themeBgColor = when(selectedTheme) {
        "Pale Green" -> Color(0xFFE8F5E9)
        "Blue" -> Color(0xFFE3F2FD)
        "Red" -> Color(0xFFFFEBEE)
        "Teal", "Mesh" -> Color(0xFFE0F2F1)
        else -> if (isDark) GboardDarkBg else GboardLightBg
    }
    val themeKeyColor = if (isDark && !selectedTheme.contains("Pale")) GboardDarkKey else GboardLightKey
    val themeFuncKeyColor = if (isDark && !selectedTheme.contains("Pale")) GboardDarkFuncKey else GboardLightFuncKey
    val textColor = if (isDark && !selectedTheme.contains("Pale")) Color.White else Color(0xFF202124)

    Box(modifier = Modifier.fillMaxWidth().background(themeBgColor)) {
        if (bgImageUri != null) {
            AsyncImage(
                model = bgImageUri,
                contentDescription = null,
                modifier = Modifier.matchParentSize().alpha(0.6f),
                contentScale = ContentScale.Crop
            )
        }
    Column(modifier = Modifier.fillMaxWidth().padding(bottom = 2.dp).systemBarsPadding(), verticalArrangement = Arrangement.spacedBy(1.dp)) {
        // HeliBoard-style Suggestion Strip with Premium Animations
        SuggestionStrip(suggestions, textColor, onSuggestionClick)
        
        GboardTopBar(textColor)
        Box(modifier = Modifier.padding(horizontal = 4.dp).pointerInput(Unit) {
            detectDragGestures(onDragStart = { glidePath.clear(); swipedChars.clear(); glidePath.add(it) }, onDrag = { change, _ ->
                change.consume(); glidePath.add(change.position)
                keyPos.forEach { (txt, rect) -> 
                    if (rect.contains(change.position)) { 
                        if (swipedChars.isEmpty() || swipedChars.last() != txt) { 
                            swipedChars.add(txt); triggerFeedback() 
                        } 
                    } 
                }
            }, onDragEnd = { if (swipedChars.isNotEmpty()) onKeyPress(swipedChars.joinToString("")); glidePath.clear() }, onDragCancel = { glidePath.clear() })
        }) {
            val boxCoords = remember { mutableStateOf<LayoutCoordinates?>(null) }
            Box(modifier = Modifier.onGloballyPositioned { boxCoords.value = it }) {
                AnimatedContent(
                    targetState = if (isEmoji) "Emoji" else if (isSymbols) "Symbols" else currentLayout,
                    transitionSpec = { fadeIn(tween(150)).togetherWith(fadeOut(tween(150))) }
                ) { state ->
                    when (state) {
                        "Emoji" -> EmojiKeyboard(onKeyPress, { isEmoji = false }, textColor, themeFuncKeyColor, triggerFeedback)
                        "Symbols" -> SymbolsKeyboard(onKeyPress, onDelete, onSpace, { isSymbols = false }, themeKeyColor, textColor, themeFuncKeyColor, triggerFeedback, showBorders = showKeyBorders)
                        else -> {
                            when {
                                state.contains("Handwriting", true) -> HandwritingKeyboard(onDelete, onSpace, onEnter, { settings.selectedLayout = "English"; currentLayout = "English" }, handwritingManager, onKeyPress, themeKeyColor, textColor, themeFuncKeyColor, triggerFeedback)
                                state.contains("\u0905\u0915\u094D\u0937\u0930", true) -> AksharKeyboard(onKeyPress, onDelete, onSpace, onEnter, { isSymbols = true; isEmoji = false }, themeKeyColor, textColor, themeFuncKeyColor, triggerFeedback, { isEmoji = true; isSymbols = false }, showBorders = showKeyBorders)
                                state.contains("English", true) -> EnglishKeyboard(onKeyPress, isShiftActive, { isShiftActive = it }, onDelete, onSpace, onEnter, { isSymbols = true; isEmoji = false }, { val h = "abc \u2192 \u0939\u093F\u0902\u0926\u0940"; settings.selectedLayout = h; currentLayout = h }, themeKeyColor, textColor, themeFuncKeyColor, triggerFeedback, { t, c ->
                                    boxCoords.value?.let { parent ->
                                        val rect = parent.localBoundingBoxOf(c)
                                        keyPos[t] = rect
                                    }
                                }, isGlideActive = glidePath.isNotEmpty(), onEmoji = { isEmoji = true; isSymbols = false }, showBorders = showKeyBorders)
                                else -> HindiKeyboard(onKeyPress, onDelete, onSpace, onEnter, { isSymbols = true; isEmoji = false }, { settings.selectedLayout = "English"; currentLayout = "English" }, themeKeyColor, textColor, themeFuncKeyColor, triggerFeedback, { isEmoji = true; isSymbols = false }, showBorders = showKeyBorders)
                            }
                        }
                    }
                }
            if (glidePath.size > 1) Canvas(modifier = Modifier.matchParentSize()) {
                val p = Path().apply { moveTo(glidePath[0].x, glidePath[0].y); glidePath.forEach { lineTo(it.x, it.y) } }
                drawPath(p, GboardTeal.copy(0.4f), style = Stroke(10.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawPath(p, GboardTeal, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
    }
}
}
}

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun SuggestionStrip(suggestions: List<String>, textColor: Color, onClick: (String) -> Unit) {
    AnimatedContent(
        targetState = suggestions,
        transitionSpec = {
            (slideInVertically { it } + fadeIn()).togetherWith(slideOutVertically { -it } + fadeOut())
        }
    ) { currentSuggestions ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
                .background(Color.Transparent),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            currentSuggestions.forEach { suggestion ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable { onClick(suggestion) }
                        .padding(horizontal = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = suggestion,
                        color = textColor,
                        fontSize = if (suggestion.length > 1 && suggestion.any { it.isSurrogate() }) 22.sp else 15.sp, // Larger for emojis
                        fontWeight = FontWeight.Medium,
                        maxLines = 1
                    )
                }
                if (currentSuggestions.indexOf(suggestion) < currentSuggestions.size - 1) {
                    Box(modifier = Modifier.width(1.dp).height(20.dp).background(textColor.copy(alpha = 0.1f)))
                }
            }
        }
    }
}

@Composable
fun EnglishKeyboard(onKeyPress: (String) -> Unit, isShiftActive: Boolean, onShiftChange: (Boolean) -> Unit, onDelete: () -> Unit, onSpace: () -> Unit, onEnter: () -> Unit, onSymbols: () -> Unit, onLanguageSwitch: () -> Unit, keyColor: Color, textColor: Color, funcKeyColor: Color, onFeedback: () -> Unit, onPos: ((String, LayoutCoordinates) -> Unit)? = null, isGlideActive: Boolean = false, onEmoji: () -> Unit = {}, showBorders: Boolean = true) {
    val r1 = listOf("q","w","e","r","t","y","u","i","o","p"); val h1 = listOf("1","2","3","4","5","6","7","8","9","0"); val r2 = listOf("a","s","d","f","g","h","j","k","l"); val r3 = listOf("z","x","c","v","b","n","m")
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { r1.forEachIndexed { i, k -> GboardKey(if(isShiftActive) k.uppercase() else k, h1[i], Modifier.weight(1f), { onFeedback(); onKeyPress(if(isShiftActive) k.uppercase() else k); if(isShiftActive) onShiftChange(false) }, keyColor, textColor, onPos, isGlideActive) } }
        Row(modifier = Modifier.padding(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) { r2.forEach { k -> GboardKey(if(isShiftActive) k.uppercase() else k, "", Modifier.weight(1f), { onFeedback(); onKeyPress(if(isShiftActive) k.uppercase() else k); if(isShiftActive) onShiftChange(false) }, keyColor, textColor, onPos, isGlideActive) } }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            GboardFuncKey(Modifier.weight(1.3f), { onFeedback(); onShiftChange(!isShiftActive) }, funcKeyColor) { Icon(if(isShiftActive) Icons.Default.VerticalAlignTop else Icons.Default.ArrowUpward, null, tint = textColor, modifier = Modifier.size(22.dp)) }
            r3.forEach { k -> GboardKey(if(isShiftActive) k.uppercase() else k, "", Modifier.weight(1f), { onFeedback(); onKeyPress(if(isShiftActive) k.uppercase() else k); if(isShiftActive) onShiftChange(false) }, keyColor, textColor, onPos, isGlideActive) }
            GboardFuncKey(Modifier.weight(1.3f), { onFeedback(); onDelete() }, funcKeyColor, true) { Icon(Icons.AutoMirrored.Filled.Backspace, null, tint = textColor, modifier = Modifier.size(20.dp)) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            GboardFuncKey(Modifier.weight(1.4f), onSymbols, funcKeyColor) { Text("?123", fontSize = 14.sp, color = textColor) }
            GboardFuncKey(Modifier.weight(1f), onEmoji, funcKeyColor) { Icon(Icons.Default.EmojiEmotions, null, tint = textColor.copy(0.7f), modifier = Modifier.size(20.dp)) }
            GboardKey("\u0905", "", Modifier.weight(1.2f), onLanguageSwitch, funcKeyColor, textColor, null, isGlideActive)
            GboardKey("", "space", Modifier.weight(4f), { onFeedback(); onSpace() }, keyColor, textColor, null, isGlideActive)
            GboardKey(".", "", Modifier.weight(1f), { onFeedback(); onKeyPress(".") }, funcKeyColor, textColor, null, isGlideActive)
            GboardFuncKey(Modifier.weight(1.6f), { onFeedback(); onEnter() }, GboardTeal, showBorders = showBorders) { Icon(Icons.AutoMirrored.Filled.Send, null, tint = Color.White, modifier = Modifier.size(20.dp)) }
        }
    }
}

@Composable
fun HindiKeyboard(onKeyPress: (String) -> Unit, onDelete: () -> Unit, onSpace: () -> Unit, onEnter: () -> Unit, onSymbols: () -> Unit, onLanguageSwitch: () -> Unit, keyColor: Color, textColor: Color, funcKeyColor: Color, onFeedback: () -> Unit, onEmoji: () -> Unit, showBorders: Boolean = true) {
    EnglishKeyboard(onKeyPress, false, {}, onDelete, onSpace, onEnter, onSymbols, onLanguageSwitch, keyColor, textColor, funcKeyColor, onFeedback, onEmoji = onEmoji, showBorders = showBorders)
}

@Composable
fun AksharKeyboard(onKeyPress: (String) -> Unit, onDelete: () -> Unit, onSpace: () -> Unit, onEnter: () -> Unit, onSymbols: () -> Unit, keyColor: Color, textColor: Color, funcKeyColor: Color, onFeedback: () -> Unit, onEmoji: () -> Unit, showBorders: Boolean = true) {
    val rows = listOf(listOf("\u0905","\u0906","\u0907","\u0908","\u0909","\u090A","\u090F","\u0910","\u0913","\u0914"), listOf("\u0915","\u0916","\u0917","\u0918","\u091A","\u091B","\u091C","\u091D","\u091F","\u0920"), listOf("\u0921","\u0922","\u0924","\u0925","\u0926","\u0927","\u0928","\u092A","\u092B","\u092C"), listOf("\u092D","\u092E","\u092F","\u0930","\u0932","\u0935","\u0936","\u0937","\u0938","\u0939"))
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        rows.forEach { row -> Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { row.forEach { k -> GboardKey(k, "", Modifier.weight(1f), { onFeedback(); onKeyPress(k) }, keyColor, textColor, showBorders = showBorders) } } }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            GboardFuncKey(Modifier.weight(1f), { onFeedback(); onDelete() }, funcKeyColor, true, showBorders = showBorders) { Icon(Icons.AutoMirrored.Filled.Backspace, null, tint = textColor) }
            GboardFuncKey(Modifier.weight(1.1f), onSymbols, funcKeyColor, showBorders = showBorders) { Text("?123", fontSize = 14.sp, color = textColor) }
            GboardFuncKey(Modifier.weight(0.9f), onEmoji, funcKeyColor, showBorders = showBorders) { Icon(Icons.Default.EmojiEmotions, null, tint = textColor.copy(0.7f), modifier = Modifier.size(18.dp)) }
            GboardKey("", "\u0938\u094D092P\u0947\u0938", Modifier.weight(4.2f), { onFeedback(); onSpace() }, keyColor, textColor, showBorders = showBorders)
            GboardFuncKey(Modifier.weight(1.4f), { onFeedback(); onEnter() }, GboardTeal, showBorders = showBorders) { Icon(Icons.AutoMirrored.Filled.KeyboardReturn, null, tint = Color.White) }
        }
    }
}

@Composable
fun EmojiKeyboard(
    onEmojiPress: (String) -> Unit,
    onBack: () -> Unit,
    textColor: Color,
    funcKeyColor: Color,
    onFeedback: () -> Unit
) {
    var selectedCategory by remember { mutableStateOf(EmojiData.categories.keys.first()) }
    
    Column(modifier = Modifier.fillMaxWidth().height(260.dp).padding(4.dp)) {
        // Category Tabs
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            EmojiData.categories.keys.forEach { category ->
                val isSelected = category == selectedCategory
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (isSelected) GboardTeal.copy(0.15f) else Color.Transparent)
                        .clickable { selectedCategory = category; onFeedback() }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        category,
                        color = if (isSelected) GboardTeal else textColor.copy(0.6f),
                        fontSize = 13.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }
        
        // Emoji Grid
        Box(modifier = Modifier.weight(1f)) {
            val emojis = EmojiData.categories[selectedCategory] ?: emptyList()
            LazyVerticalGrid(
                columns = GridCells.Fixed(8),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(emojis.size) { index ->
                    val emoji = emojis[index]
                    Box(
                        modifier = Modifier
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onEmojiPress(emoji); onFeedback() },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(emoji, fontSize = 24.sp)
                    }
                }
            }
        }
        
        // Bottom Control Bar
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GboardFuncKey(Modifier.weight(1.5f), onBack, funcKeyColor) {
                Text("ABC", fontSize = 14.sp, color = textColor, fontWeight = FontWeight.Bold)
            }
            Box(Modifier.weight(5f)) // Spacer
            GboardFuncKey(Modifier.weight(1.5f), { onFeedback(); onEmojiPress("\b") }, funcKeyColor, true) {
                Icon(Icons.AutoMirrored.Filled.Backspace, null, tint = textColor, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
fun SymbolsKeyboard(onKeyPress: (String) -> Unit, onDelete: () -> Unit, onSpace: () -> Unit, onBack: () -> Unit, keyColor: Color, textColor: Color, funcKeyColor: Color, onFeedback: () -> Unit, showBorders: Boolean = true) {
    val r1 = listOf("1","2","3","4","5","6","7","8","9","0"); val r2 = listOf("-","/",":",";","(",")","\$","&","@","\""); val r3 = listOf(".","?","!",",","'","*","+","=","_","%")
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { r1.forEach { k -> GboardKey(k, "", Modifier.weight(1f), {onFeedback(); onKeyPress(k)}, keyColor, textColor, showBorders = showBorders) } }
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) { r2.forEach { k -> GboardKey(k, "", Modifier.weight(1f), {onFeedback(); onKeyPress(k)}, keyColor, textColor, showBorders = showBorders) } }
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) { r3.forEach { k -> GboardKey(k, "", Modifier.weight(1f), {onFeedback(); onKeyPress(k)}, keyColor, textColor, showBorders = showBorders) } }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            GboardFuncKey(Modifier.weight(1.5f), { onFeedback(); onBack() }, funcKeyColor, showBorders = showBorders) { Text("ABC", fontSize = 14.sp, color = textColor) }
            GboardKey("", "space", Modifier.weight(5f), { onFeedback(); onSpace() }, keyColor, textColor, showBorders = showBorders)
            GboardFuncKey(Modifier.weight(1.5f), { onFeedback(); onDelete() }, funcKeyColor, true, showBorders = showBorders) { Icon(Icons.AutoMirrored.Filled.Backspace, null, tint = textColor) }
        }
    }
}


@Composable
fun HandwritingKeyboard(onDelete: () -> Unit, onSpace: () -> Unit, onEnter: () -> Unit, onABC: () -> Unit, manager: HandwritingManager, onResult: (String) -> Unit, themeKeyColor: Color, textColor: Color, themeFuncKeyColor: Color, onFeedback: () -> Unit) {
    val paths = remember { mutableStateListOf<Path>() }
    var currentPath by remember { mutableStateOf<Path?>(null) }
    val lastInputTime = remember { mutableStateOf(0L) }
    val suggestionText = remember { mutableStateOf("") }
    LaunchedEffect(paths.size) { if (paths.isNotEmpty()) { while (true) { delay(800); if (System.currentTimeMillis() - lastInputTime.value >= 800) { manager.recognize { if (it.isNotEmpty()) { onResult(it); suggestionText.value = "" }; paths.clear() }; break } } } }
    Column(modifier = Modifier.fillMaxWidth().height(280.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth().height(30.dp).background(Color.White.copy(0.05f)), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) { Text(suggestionText.value.ifEmpty { "Drawing area (AI enabled)" }, color = textColor.copy(0.4f), fontSize = 11.sp) }
        Box(modifier = Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(Color.White.copy(0.05f)).border(0.5.dp, textColor.copy(0.1f), RoundedCornerShape(8.dp)).pointerInput(Unit) { detectDragGestures(onDragStart = { lastInputTime.value = System.currentTimeMillis(); manager.startStroke(it.x, it.y); currentPath = Path().apply { moveTo(it.x, it.y) }; paths.add(currentPath!!) }, onDrag = { change, _ -> lastInputTime.value = System.currentTimeMillis(); change.consume(); manager.addPoint(change.position.x, change.position.y); currentPath?.lineTo(change.position.x, change.position.y); manager.recognize { suggestionText.value = it } }, onDragEnd = { manager.endStroke(); currentPath = null }) }) {
            Canvas(modifier = Modifier.fillMaxSize()) { paths.forEach { drawPath(it, textColor, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)) } }
            if (paths.isEmpty()) Column(modifier = Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) { Icon(Icons.Default.Gesture, null, tint = textColor.copy(0.15f), modifier = Modifier.size(40.dp)); Text("Draw Hindi or English here", color = textColor.copy(0.3f), fontSize = 14.sp) }
            Icon(Icons.Default.Refresh, null, tint = textColor.copy(0.5f), modifier = Modifier.align(Alignment.TopEnd).padding(12.dp).size(20.dp).clickable { paths.clear(); manager.clear() })
        }
        Row(modifier = Modifier.fillMaxWidth().padding(bottom = 2.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            GboardFuncKey(Modifier.weight(1.4f), onABC, themeFuncKeyColor) { Text("ABC", fontSize = 14.sp, color = textColor, fontWeight = FontWeight.Bold) }
            GboardFuncKey(Modifier.weight(1f), { onFeedback() }, themeFuncKeyColor) { Icon(Icons.Default.Language, null, tint = textColor, modifier = Modifier.size(18.dp)) }
            GboardKey("", "Space", Modifier.weight(4f), { onFeedback(); onSpace() }, themeKeyColor, textColor)
            GboardFuncKey(Modifier.weight(1.3f), { onFeedback(); onDelete() }, themeFuncKeyColor, true) { Icon(Icons.AutoMirrored.Filled.Backspace, null, tint = textColor, modifier = Modifier.size(20.dp)) }
            GboardFuncKey(Modifier.weight(1.5f), { onFeedback(); onEnter() }, GboardTeal) { Icon(Icons.AutoMirrored.Filled.Send, null, tint = Color.White, modifier = Modifier.size(20.dp)) }
        }
    }
}

@Composable
@Suppress("ModifierParameter")
fun GboardKey(text: String, hint: String = "", modifier: Modifier = Modifier, onClick: () -> Unit, bgColor: Color, textColor: Color, onPos: ((String, LayoutCoordinates) -> Unit)? = null, isGlideActive: Boolean = false, showBorders: Boolean = true) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val animatedColor by animateColorAsState(if (isPressed) bgColor.copy(alpha = 0.8f) else bgColor, tween(100))
    val shadowElev = if (isPressed || !showBorders) 0.dp else 1.dp
    val borderAlpha = if (showBorders) 0.1f else 0f
    Box(modifier = modifier.height(44.dp).onGloballyPositioned { if(onPos!=null && text.isNotEmpty()) onPos(if(text.length==1) text.lowercase() else text, it) }.shadow(elevation = shadowElev, shape = RoundedCornerShape(5.dp)).clip(RoundedCornerShape(5.dp)).background(animatedColor).border(if(showBorders) 0.5.dp else 0.dp, Color.Black.copy(alpha = borderAlpha), RoundedCornerShape(5.dp)).clickable(interactionSource = interactionSource, indication = null, onClick = onClick), contentAlignment = Alignment.Center) {
        if (hint.isNotEmpty()) { val hColor = if(text.isEmpty()) textColor.copy(alpha = 0.4f) else TextHint; val hSize = if(text.isEmpty()) 12.sp else 9.sp; val hAlign = if(text.isEmpty()) Alignment.Center else Alignment.TopEnd; Text(hint, fontSize = hSize, color = hColor, modifier = Modifier.align(hAlign).padding(if(text.isEmpty()) 0.dp else 2.dp)) }
        if (text.isNotEmpty()) Text(text, fontSize = 20.sp, color = textColor)
        if (isPressed && text.isNotEmpty() && !isGlideActive) { Box(modifier = Modifier.offset(y = (-48).dp).size(width = 46.dp, height = 54.dp).background(bgColor, RoundedCornerShape(8.dp)).shadow(8.dp).border(0.5.dp, Color.LightGray, RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) { Text(text, fontSize = 28.sp, fontWeight = FontWeight.Bold, color = textColor) } }
    }
}

@Composable
fun GboardFuncKey(modifier: Modifier = Modifier, onClick: () -> Unit, bgColor: Color, autoRepeat: Boolean = false, showBorders: Boolean = true, content: @Composable BoxScope.() -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    LaunchedEffect(isPressed) { if (isPressed && autoRepeat) { delay(400); while (isPressed) { onClick(); delay(80) } } }
    Box(modifier = modifier.height(44.dp).shadow(if(showBorders && !isPressed) 0.5.dp else 0.dp, RoundedCornerShape(5.dp)).clip(RoundedCornerShape(5.dp)).background(if (isPressed) bgColor.copy(alpha = 0.8f) else bgColor).clickable(interactionSource = interactionSource, indication = null, onClick = onClick), contentAlignment = Alignment.Center, content = content)
}

@Composable
fun GboardTopBar(textColor: Color) {
    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Icon(Icons.Default.GridView, null, tint = textColor.copy(alpha = 0.6f), modifier = Modifier.size(18.dp))
        Row(modifier = Modifier.weight(1f).height(28.dp).background(Color.White.copy(alpha = 0.05f), RoundedCornerShape(14.dp)).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.ContentPaste, null, tint = textColor.copy(alpha = 0.4f), modifier = Modifier.size(12.dp))
            Text("9625825086", fontSize = 11.sp, color = textColor.copy(alpha = 0.7f), modifier = Modifier.padding(start = 6.dp))
            Spacer(Modifier.weight(1f))
            Icon(Icons.Default.Close, null, tint = textColor.copy(alpha = 0.3f), modifier = Modifier.size(12.dp))
        }
        Icon(Icons.Default.Mic, null, tint = textColor.copy(alpha = 0.6f), modifier = Modifier.size(20.dp))
    }
}
