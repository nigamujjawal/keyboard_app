package com.uj.desh.keyboard

import android.content.Context
import android.media.AudioManager
import android.view.HapticFeedbackConstants
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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

@Composable
fun DeshKeyboardUIScreen(onKeyPress: (String) -> Unit, onDelete: () -> Unit, onSpace: () -> Unit, onEnter: () -> Unit) {
    val context = LocalContext.current
    val view = LocalView.current
    val settings = remember { KeyboardSettings(context) }
    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val handwritingManager = remember { HandwritingManager().apply { initialize() } }
    
    var currentLayout by remember { mutableStateOf(settings.selectedLayout) }
    var selectedTheme by remember { mutableStateOf(settings.selectedTheme) }
    var isShiftActive by remember { mutableStateOf(false) }
    var isSymbols     by remember { mutableStateOf(false) }

    val glidePath = remember { mutableStateListOf<Offset>() }
    val keyPos = remember { mutableMapOf<String, androidx.compose.ui.geometry.Rect>() }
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

    Column(modifier = Modifier.fillMaxWidth().background(themeBgColor).padding(bottom = 2.dp).systemBarsPadding(), verticalArrangement = Arrangement.spacedBy(1.dp)) {
        GboardTopBar(textColor)
        Box(modifier = Modifier.padding(horizontal = 4.dp).pointerInput(Unit) {
            detectDragGestures(onDragStart = { glidePath.clear(); swipedChars.clear(); glidePath.add(it) }, onDrag = { change, _ ->
                change.consume(); glidePath.add(change.position)
                val windowDragPos = change.position // detectDragGestures position is already local to the Box
                // We need to check if the current touch point is within any key's bounds
                keyPos.forEach { (txt, rect) -> 
                    // Rect is now in parent coordinates (of the Box)
                    if (rect.contains(change.position)) { 
                        if (swipedChars.isEmpty() || swipedChars.last() != txt) { 
                            swipedChars.add(txt); triggerFeedback() 
                        } 
                    } 
                }
            }, onDragEnd = { if (swipedChars.isNotEmpty()) onKeyPress(swipedChars.joinToString("")); glidePath.clear() }, onDragCancel = { glidePath.clear() })
        }) {
            val boxCoords = remember { mutableStateOf<androidx.compose.ui.layout.LayoutCoordinates?>(null) }
            Box(modifier = Modifier.onGloballyPositioned { boxCoords.value = it }) {
                when {
                    isSymbols -> SymbolsKeyboard(onKeyPress, onDelete, onSpace, onEnter, { isSymbols = false }, themeKeyColor, textColor, themeFuncKeyColor, triggerFeedback)
                    currentLayout.contains("Handwriting", true) -> HandwritingKeyboard(onDelete, onSpace, onEnter, { settings.selectedLayout = "English"; currentLayout = "English" }, handwritingManager, onKeyPress, themeKeyColor, textColor, themeFuncKeyColor, triggerFeedback)
                    currentLayout.contains("\u0905\u0915\u094D\u0937\u0930", true) -> AksharKeyboard(onKeyPress, onDelete, onSpace, onEnter, { isSymbols = true }, { settings.selectedLayout = "English"; currentLayout = "English" }, themeKeyColor, textColor, themeFuncKeyColor, triggerFeedback)
                    currentLayout.contains("English", true) -> EnglishKeyboard(onKeyPress, isShiftActive, { isShiftActive = it }, onDelete, onSpace, onEnter, { isSymbols = true }, { val h = "abc \u2192 \u0939\u093F\u0902\u0926\u0940"; settings.selectedLayout = h; currentLayout = h }, themeKeyColor, textColor, themeFuncKeyColor, triggerFeedback, { t, c -> 
                        boxCoords.value?.let { parent ->
                            val rect = parent.localBoundingBoxOf(c)
                            keyPos[t] = rect
                        }
                    }, isGlideActive = glidePath.isNotEmpty())
                    else -> HindiKeyboard(onKeyPress, onDelete, onSpace, onEnter, { isSymbols = true }, { settings.selectedLayout = "English"; currentLayout = "English" }, themeKeyColor, textColor, themeFuncKeyColor, triggerFeedback)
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

@Composable
private fun EnglishKeyboard(onKeyPress: (String) -> Unit, isShiftActive: Boolean, onShiftChange: (Boolean) -> Unit, onDelete: () -> Unit, onSpace: () -> Unit, onEnter: () -> Unit, onSymbols: () -> Unit, onLanguageSwitch: () -> Unit, keyColor: Color, textColor: Color, funcKeyColor: Color, onFeedback: () -> Unit, onPos: ((String, androidx.compose.ui.layout.LayoutCoordinates) -> Unit)? = null, isGlideActive: Boolean = false) {
    val r1 = listOf("q","w","e","r","t","y","u","i","o","p"); val h1 = listOf("1","2","3","4","5","6","7","8","9","0"); val r2 = listOf("a","s","d","f","g","h","j","k","l"); val r3 = listOf("z","x","c","v","b","n","m")
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { r1.forEachIndexed { i, k -> GboardKey(if(isShiftActive) k.uppercase() else k, h1[i], Modifier.weight(1f), { onFeedback(); onKeyPress(if(isShiftActive) k.uppercase() else k); if(isShiftActive) onShiftChange(false) }, keyColor, textColor, onPos, isGlideActive) } }
        Row(modifier = Modifier.padding(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) { r2.forEach { k -> GboardKey(if(isShiftActive) k.uppercase() else k, "", Modifier.weight(1f), { onFeedback(); onKeyPress(if(isShiftActive) k.uppercase() else k); if(isShiftActive) onShiftChange(false) }, keyColor, textColor, onPos, isGlideActive) } }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            GboardFuncKey(Modifier.weight(1.3f), { onFeedback(); onShiftChange(!isShiftActive) }, funcKeyColor) { Icon(if(isShiftActive) Icons.Default.VerticalAlignTop else Icons.Default.ArrowUpward, null, tint = textColor, modifier = Modifier.size(22.dp)) }
            r3.forEach { k -> GboardKey(if(isShiftActive) k.uppercase() else k, "", Modifier.weight(1f), { onFeedback(); onKeyPress(if(isShiftActive) k.uppercase() else k); if(isShiftActive) onShiftChange(false) }, keyColor, textColor, onPos, isGlideActive) }
            GboardFuncKey(Modifier.weight(1.3f), { onFeedback(); onDelete() }, funcKeyColor, true) { Icon(Icons.Default.Backspace, null, tint = textColor, modifier = Modifier.size(20.dp)) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            GboardFuncKey(Modifier.weight(1.4f), onSymbols, funcKeyColor) { Text("?123", fontSize = 14.sp, color = textColor) }
            GboardFuncKey(Modifier.weight(1f), {}, funcKeyColor) { Icon(Icons.Default.Language, null, tint = textColor, modifier = Modifier.size(18.dp)) }
            GboardKey("\u0905", "", Modifier.weight(1.2f), onLanguageSwitch, funcKeyColor, textColor, null, isGlideActive)
            GboardKey("", "space", Modifier.weight(4f), { onFeedback(); onSpace() }, keyColor, textColor, null, isGlideActive)
            GboardKey(".", "", Modifier.weight(1f), { onFeedback(); onKeyPress(".") }, funcKeyColor, textColor, null, isGlideActive)
            GboardFuncKey(Modifier.weight(1.6f), { onFeedback(); onEnter() }, GboardTeal) { Icon(Icons.Default.Send, null, tint = Color.White, modifier = Modifier.size(20.dp)) }
        }
    }
}

@Composable
private fun GboardKey(text: String, hint: String = "", modifier: Modifier = Modifier, onClick: () -> Unit, bgColor: Color, textColor: Color, onPos: ((String, androidx.compose.ui.layout.LayoutCoordinates) -> Unit)? = null, isGlideActive: Boolean = false) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val animatedColor by animateColorAsState(if (isPressed) bgColor.copy(alpha = 0.8f) else bgColor, tween(100))
    Box(modifier = modifier.height(44.dp).onGloballyPositioned { if(onPos!=null && text.isNotEmpty()) onPos(if(text.length==1) text.lowercase() else text, it) }.shadow(elevation = if(isPressed) 0.dp else 1.dp, shape = RoundedCornerShape(5.dp)).clip(RoundedCornerShape(5.dp)).background(animatedColor).clickable(interactionSource = interactionSource, indication = null, onClick = onClick), contentAlignment = Alignment.Center) {
        if (hint.isNotEmpty()) { val hColor = if(text.isEmpty()) textColor.copy(alpha = 0.4f) else TextHint; val hSize = if(text.isEmpty()) 12.sp else 9.sp; val hAlign = if(text.isEmpty()) Alignment.Center else Alignment.TopEnd; Text(hint, fontSize = hSize, color = hColor, modifier = Modifier.align(hAlign).padding(if(text.isEmpty()) 0.dp else 2.dp)) }
        if (text.isNotEmpty()) Text(text, fontSize = 20.sp, color = textColor)
        if (isPressed && text.isNotEmpty() && !isGlideActive) { Box(modifier = Modifier.offset(y = (-48).dp).size(width = 46.dp, height = 54.dp).background(bgColor, RoundedCornerShape(8.dp)).shadow(8.dp).border(0.5.dp, Color.LightGray, RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) { Text(text, fontSize = 28.sp, fontWeight = FontWeight.Bold, color = textColor) } }
    }
}

@Composable
private fun GboardFuncKey(modifier: Modifier = Modifier, onClick: () -> Unit, bgColor: Color, autoRepeat: Boolean = false, content: @Composable BoxScope.() -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    LaunchedEffect(isPressed) { if (isPressed && autoRepeat) { delay(400); while (isPressed) { onClick(); delay(80) } } }
    Box(modifier = modifier.height(44.dp).clip(RoundedCornerShape(5.dp)).background(if (isPressed) bgColor.copy(alpha = 0.8f) else bgColor).clickable(interactionSource = interactionSource, indication = null, onClick = onClick), contentAlignment = Alignment.Center, content = content)
}

@Composable
private fun GboardTopBar(textColor: Color) {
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

@Composable
private fun HindiKeyboard(onKeyPress: (String) -> Unit, onDelete: () -> Unit, onSpace: () -> Unit, onEnter: () -> Unit, onSymbols: () -> Unit, onLanguageSwitch: () -> Unit, keyColor: Color, textColor: Color, funcKeyColor: Color, onFeedback: () -> Unit) {
    EnglishKeyboard(onKeyPress, false, {}, onDelete, onSpace, onEnter, onSymbols, onLanguageSwitch, keyColor, textColor, funcKeyColor, onFeedback)
}

@Composable
private fun AksharKeyboard(onKeyPress: (String) -> Unit, onDelete: () -> Unit, onSpace: () -> Unit, onEnter: () -> Unit, onSymbols: () -> Unit, onLanguageSwitch: () -> Unit, keyColor: Color, textColor: Color, funcKeyColor: Color, onFeedback: () -> Unit) {
    val rows = listOf(listOf("\u0905","\u0906","\u0907","\u0908","\u0909","\u090A","\u090F","\u0910","\u0913","\u0914"), listOf("\u0915","\u0916","\u0917","\u0918","\u091A","\u091B","\u091C","\u091D","\u091F","\u0920"), listOf("\u0921","\u0922","\u0924","\u0925","\u0926","\u0927","\u0928","\u092A","\u092B","\u092C"), listOf("\u092D","\u092E","\u092F","\u0930","\u0932","\u0935","\u0936","\u0937","\u0938","\u0939"))
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        rows.forEach { row -> Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { row.forEach { k -> GboardKey(k, "", Modifier.weight(1f), { onFeedback(); onKeyPress(k) }, keyColor, textColor) } } }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            GboardFuncKey(Modifier.weight(1f), { onFeedback(); onDelete() }, funcKeyColor, true) { Icon(Icons.Default.Backspace, null, tint = textColor) }
            GboardFuncKey(Modifier.weight(1.4f), onSymbols, funcKeyColor) { Text("?123", fontSize = 14.sp, color = textColor) }
            GboardKey("", "\u0938\u094D\u092A\u0947\u0938", Modifier.weight(4.2f), { onFeedback(); onSpace() }, keyColor, textColor)
            GboardFuncKey(Modifier.weight(1.4f), { onFeedback(); onEnter() }, GboardTeal) { Icon(Icons.Default.KeyboardReturn, null, tint = Color.White) }
        }
    }
}

@Composable
private fun SymbolsKeyboard(onKeyPress: (String) -> Unit, onDelete: () -> Unit, onSpace: () -> Unit, onEnter: () -> Unit, onBack: () -> Unit, keyColor: Color, textColor: Color, funcKeyColor: Color, onFeedback: () -> Unit) {
    val r1 = listOf("1","2","3","4","5","6","7","8","9","0"); val r2 = listOf("-","/",":",";","(",")","\$","&","@","\""); val r3 = listOf(".","?","!",",","'","*","+","=","_","%")
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { r1.forEach { k -> GboardKey(k, "", Modifier.weight(1f), {onFeedback(); onKeyPress(k)}, keyColor, textColor) } }
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) { r2.forEach { k -> GboardKey(k, "", Modifier.weight(1f), {onFeedback(); onKeyPress(k)}, keyColor, textColor) } }
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) { r3.forEach { k -> GboardKey(k, "", Modifier.weight(1f), {onFeedback(); onKeyPress(k)}, keyColor, textColor) } }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            GboardFuncKey(Modifier.weight(1.5f), { onFeedback(); onBack() }, funcKeyColor) { Text("ABC", fontSize = 14.sp, color = textColor) }
            GboardKey("", "space", Modifier.weight(5f), { onFeedback(); onSpace() }, keyColor, textColor)
            GboardFuncKey(Modifier.weight(1.5f), { onFeedback(); onDelete() }, funcKeyColor, true) { Icon(Icons.Default.Backspace, null, tint = textColor) }
        }
    }
}

@Composable
private fun HandwritingKeyboard(onDelete: () -> Unit, onSpace: () -> Unit, onEnter: () -> Unit, onABC: () -> Unit, manager: HandwritingManager, onResult: (String) -> Unit, themeKeyColor: Color, textColor: Color, themeFuncKeyColor: Color, onFeedback: () -> Unit) {
    val paths = remember { mutableStateListOf<Path>() }
    var currentPath by remember { mutableStateOf<Path?>(null) }
    val lastInputTime = remember { mutableStateOf(0L) }
    val suggestionText = remember { mutableStateOf("") }
    LaunchedEffect(paths.size) { if (paths.isNotEmpty()) { while (true) { delay(800); if (System.currentTimeMillis() - lastInputTime.value >= 800) { manager.recognize { if (it.isNotEmpty()) { onResult(it); suggestionText.value = "" }; paths.clear() }; break } } } }
    Column(modifier = Modifier.fillMaxWidth().height(280.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth().height(30.dp).background(Color.White.copy(0.05f)), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) { Text(suggestionText.value.ifEmpty { "Drawing area (AI enabled)" }, color = textColor.copy(0.4f), fontSize = 11.sp) }
        Box(modifier = Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(Color.White.copy(0.05f)).border(0.5.dp, textColor.copy(0.1f), RoundedCornerShape(8.dp)).pointerInput(Unit) { detectDragGestures(onDragStart = { lastInputTime.value = System.currentTimeMillis(); manager.startStroke(it.x, it.y); currentPath = Path().apply { moveTo(it.x, it.y) }; paths.add(currentPath!!) }, onDrag = { change, _ -> lastInputTime.value = System.currentTimeMillis(); change.consume(); manager.addPoint(change.position.x, change.position.y); currentPath?.lineTo(change.position.x, change.position.y); manager.recognize { suggestionText.value = it } }, onDragEnd = { manager.endStroke(); currentPath = null }) }) {
            androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) { paths.forEach { drawPath(it, textColor, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)) } }
            if (paths.isEmpty()) Column(modifier = Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) { Icon(Icons.Default.Gesture, null, tint = textColor.copy(0.15f), modifier = Modifier.size(40.dp)); Text("Draw Hindi or English here", color = textColor.copy(0.3f), fontSize = 14.sp) }
            Icon(Icons.Default.Refresh, null, tint = textColor.copy(0.5f), modifier = Modifier.align(Alignment.TopEnd).padding(12.dp).size(20.dp).clickable { paths.clear(); manager.clear() })
        }
        Row(modifier = Modifier.fillMaxWidth().padding(bottom = 2.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            GboardFuncKey(Modifier.weight(1.4f), onABC, themeFuncKeyColor) { Text("ABC", fontSize = 14.sp, color = textColor, fontWeight = FontWeight.Bold) }
            GboardFuncKey(Modifier.weight(1f), { onFeedback() }, themeFuncKeyColor) { Icon(Icons.Default.Language, null, tint = textColor, modifier = Modifier.size(18.dp)) }
            GboardKey("", "Space", Modifier.weight(4f), { onFeedback(); onSpace() }, themeKeyColor, textColor)
            GboardFuncKey(Modifier.weight(1.3f), { onFeedback(); onDelete() }, themeFuncKeyColor, true) { Icon(Icons.Default.Backspace, null, tint = textColor, modifier = Modifier.size(20.dp)) }
            GboardFuncKey(Modifier.weight(1.5f), { onFeedback(); onEnter() }, GboardTeal) { Icon(Icons.Default.Send, null, tint = Color.White, modifier = Modifier.size(20.dp)) }
        }
    }
}
