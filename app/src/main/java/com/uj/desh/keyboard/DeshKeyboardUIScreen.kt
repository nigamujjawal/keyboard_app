package com.uj.desh.keyboard
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.net.Uri
import android.util.Log
import android.view.HapticFeedbackConstants
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.KeyboardReturn
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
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
import androidx.compose.ui.text.style.TextOverflow
import com.uj.desh.ui.activities.SettingsActivity
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URL
import java.net.URLEncoder
import coil.compose.AsyncImage
import coil.ImageLoader
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import android.os.Build
import android.content.SharedPreferences
import androidx.compose.ui.graphics.graphicsLayer
import androidx.core.net.toUri
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.draw.scale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconButton
import coil.request.ImageRequest

import com.google.mlkit.nl.translate.TranslateLanguage
// ── Gboard Style Design Tokens ──────────────────────────────────────────────
private val GboardLightKey     = Color(0xFFFFFFFF)
private val GboardLightFuncKey = Color(0xFFDADCE0)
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
    onSuggestionClick: (String) -> Unit = {},
    onCommitContent: (Uri, String, String) -> Unit = { _, _, _ -> },
    onMicClick: () -> Unit = {},
    onCreateGifClick: () -> Unit = {},
    onShareLocationClick: () -> Unit = {},
    promotedViewModel: PromotedSuggestionViewModel = remember { PromotedSuggestionViewModel() }
) {
    val context = LocalContext.current
    val view = LocalView.current
    val settings = remember { KeyboardSettings(context) }
    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val suggestionManager = remember { SuggestionManager(context) }
    val handwritingManager = remember { HandwritingManager().apply { initialize() } }
    val translationManager = remember { TranslationManager() }
    val voiceViewModel: VoiceViewModel = remember { VoiceViewModel() }


    var currentLayout by remember { mutableStateOf(settings.selectedLayout) }
    var selectedTheme by remember { mutableStateOf(settings.selectedTheme) }
    var themeUri by remember { mutableStateOf(settings.backgroundImageUri) }
    var isShiftActive by remember { mutableStateOf(false) }
    var isSymbols     by remember { mutableStateOf(false) }
    var isEmoji       by remember { mutableStateOf(false) }
    var isGridMenu    by remember { mutableStateOf(false) }
    var isNumberPad   by remember { mutableStateOf(false) }
    var showKeyBorders by remember { mutableStateOf(settings.showKeyBorders) }
    var activeFeature by remember { mutableStateOf("Main") } // For Stickers, GIF, etc.
    var sourceLang by remember { mutableStateOf(TranslateLanguage.ENGLISH) }
    var targetLang by remember { mutableStateOf(TranslateLanguage.HINDI) }
    var translationInput by remember { mutableStateOf("") }
    var translationResult by remember { mutableStateOf("") }
    
    val gifImageLoader = remember {
        ImageLoader.Builder(context)
            .components {
                if (Build.VERSION.SDK_INT >= 28) add(ImageDecoderDecoder.Factory()) else add(GifDecoder.Factory())
            }
            .build()
    }

    LaunchedEffect(translationInput, sourceLang, targetLang) {
        if (translationInput.isNotEmpty()) {
            delay(500) // Debounce
            translationResult = translationManager.translateSync(translationInput)
        } else {
            translationResult = ""
        }
    }
    LaunchedEffect(sourceLang, targetLang) {
        translationManager.setLanguages(sourceLang, targetLang) { _ ->
            // Model downloaded callback
        }
    }
    val glidePath = remember { mutableStateListOf<Offset>() }
    val keyPos = remember { mutableMapOf<String, Rect>() }
    val swipedChars = remember { mutableStateListOf<String>() }
    
    // Performance: Optimize Glide Typing by limiting point frequency
    val glideSensitivity = 10f // px
    fun addGlidePoint(offset: Offset) {
        if (glidePath.isEmpty()) {
            glidePath.add(offset)
        } else {
            val last = glidePath.last()
            val dist = (offset.x - last.x) * (offset.x - last.x) + (offset.y - last.y) * (offset.y - last.y)
            if (dist > glideSensitivity * glideSensitivity) {
                glidePath.add(offset)
            }
        }
    }
    val triggerFeedback = {
        if (settings.vibrateOnKey) {
            view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
        }
        if (settings.soundOnKey) {
            audioManager.playSoundEffect(AudioManager.FX_KEYPRESS_STANDARD)
        }
    }
    DisposableEffect(Unit) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { p, key ->
            if (key == "selected_layout") currentLayout = p.getString(key, "English") ?: "English"
            if (key == "selected_theme") selectedTheme = p.getString(key, "Light") ?: "Light"
            if (key == "background_image_uri") themeUri = p.getString(key, null)
            if (key == "show_key_borders") showKeyBorders = p.getBoolean(key, true)
        }
        val p = context.getSharedPreferences("keyboard_settings", Context.MODE_PRIVATE)
        p.registerOnSharedPreferenceChangeListener(listener)
        onDispose { p.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    val isDark = selectedTheme.contains("Dark", true) || selectedTheme == "1A1A1A" || selectedTheme == "Blue" || selectedTheme == "Red" || themeUri != null
    val themeBgColor = when(selectedTheme) {
        "Dark" -> Color(0xFF1F1F1F)
        "Pale Green" -> Color(0xFFE8F5E9)
        "Blue" -> Color(0xFF1565C0)
        "Red" -> Color(0xFFC62828)
        else -> Color(0xFFE8EAED)
    }
    val themeKeyColor = if (isDark && !selectedTheme.contains("Pale")) GboardDarkKey else GboardLightKey
    val themeFuncKeyColor = if (isDark && !selectedTheme.contains("Pale")) GboardDarkFuncKey else GboardLightFuncKey
    val textColor = if (isDark && !selectedTheme.contains("Pale")) Color.White else Color(0xFF202124)
    Box(modifier = Modifier.fillMaxWidth().background(themeBgColor)) {
        if (themeUri != null) {
            AsyncImage(
                model = themeUri,
                contentDescription = null,
                modifier = Modifier.fillMaxWidth().height(280.dp),
                contentScale = ContentScale.Crop,
                alpha = 0.8f
            )
        }
        Column(modifier = Modifier.fillMaxWidth().background(if(themeUri!=null) Color.Transparent else themeBgColor), verticalArrangement = Arrangement.spacedBy(0.dp)) {
            val promotedApps = promotedViewModel.getPromotedSuggestions()
            if (promotedApps.isNotEmpty()) {
                PromotedSuggestionsBar(
                    viewModel = promotedViewModel,
                    apps = promotedApps,
                    textColor = textColor,
                    onInstallClick = { url ->
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        context.startActivity(intent)
                    }
                )
            }

            GboardDynamicHeader(
                suggestions = suggestions,
                textColor = textColor,
                onClick = onSuggestionClick,
                isGridActive = isGridMenu,
                isVoiceActive = activeFeature == "Voice",
                onGridToggle = { isGridMenu = !isGridMenu },
                onStickers = { activeFeature = "Stickers"; isGridMenu = false; isEmoji = false; isSymbols = false; isNumberPad = false },
                onClipboard = { activeFeature = "Clipboard"; isGridMenu = false; isEmoji = false; isSymbols = false; isNumberPad = false },
                onTranslate = { activeFeature = "Translate"; isGridMenu = false; isEmoji = false; isSymbols = false; isNumberPad = false },
                onSettings = { context.startActivity(Intent(context, SettingsActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) },
                onMic = { 
                    if (activeFeature == "Voice") {
                        activeFeature = "Main"
                    } else {
                        activeFeature = "Voice"
                        isGridMenu = false
                        isEmoji = false
                        isSymbols = false
                        isNumberPad = false
                    }
                    onMicClick() 
                }
            )

            // Hide Emoji Row when an active sub-feature is being used to save space
            if (activeFeature == "Main" && !isGridMenu && !isNumberPad && !isEmoji && !isSymbols) {
                QuickEmojiRow(textColor, onKeyPress, onMoreEmoji = { 
                    isEmoji = true; isSymbols = false; isGridMenu = false; isNumberPad = false; activeFeature = "Main" 
                })
            }

            Box(modifier = Modifier.padding(horizontal = 4.dp).pointerInput(Unit) {
                detectDragGestures(onDragStart = { glidePath.clear(); swipedChars.clear(); addGlidePoint(it) }, onDrag = { change, _ ->
                    change.consume()
                    val pos = change.position
                    addGlidePoint(pos)
                    
                    // Optimization: Only check the key if we moved far enough or it's a new point
                    keyPos.forEach { (txt, rect) ->
                        if (rect.contains(pos)) {
                            val distToCenter = ((pos.x - rect.center.x) * (pos.x - rect.center.x) + 
                                               (pos.y - rect.center.y) * (pos.y - rect.center.y))
                            if (distToCenter < 1200f) { 
                                if (swipedChars.isEmpty() || swipedChars.last() != txt) {
                                    swipedChars.add(txt); triggerFeedback()
                                }
                            }
                        }
                    }
            }, onDragEnd = {
                if (swipedChars.isNotEmpty()) {
                    val rawSwipe = swipedChars.joinToString("")
                    val matches = suggestionManager.getGlideSuggestions(rawSwipe)
                    // If no matches, use the original greedy string
                    val bestMatch = matches.firstOrNull() ?: rawSwipe
                    onKeyPress(bestMatch)
                }
                glidePath.clear()
            }, onDragCancel = { glidePath.clear() })
            }) {
                val boxCoords = remember { mutableStateOf<LayoutCoordinates?>(null) }
                Box(modifier = Modifier.onGloballyPositioned { boxCoords.value = it }) {
                    AnimatedContent(
                        targetState = when {
                            isGridMenu -> "Grid"
                            isNumberPad -> "NumberPad"
                            activeFeature == "Stickers" -> "Stickers"
                            activeFeature == "Text Sticker" -> "TextStickers"
                            activeFeature == "GIF" -> "GIFs"
                            activeFeature == "Themes" -> "ThemePicker"
                            activeFeature == "Clipboard" -> "Clipboard"
                            activeFeature == "Translate" -> "Translate"
                            isEmoji -> "Emoji"
                            isSymbols -> "Symbols"
                            activeFeature == "Voice" -> "Voice"
                            else -> currentLayout
                        },
                        transitionSpec = { fadeIn(tween(150)).togetherWith(fadeOut(tween(150))) }
                    ) { state ->
                        when (state) {
                            "Stickers" -> StickerKeyboard(
                                textColor = textColor,
                                onStickerClick = { uri, desc -> onCommitContent(uri, desc, "image/gif") },
                                onBack = { activeFeature = "Main" }
                            )
                            "TextStickers" -> FeaturePlaceholderScreen(
                                "Text Stickers",
                                Icons.Default.ChatBubbleOutline,
                                textColor,
                                { activeFeature = "Main"; isGridMenu = true },
                                themeFuncKeyColor
                            )
                            "Translate" -> TranslationKeyboard(
                                inputText = translationInput,
                                resultText = translationResult,
                                sourceLang = sourceLang,
                                targetLang = targetLang,
                                onSwap = {
                                    val temp = sourceLang
                                    sourceLang = targetLang
                                    targetLang = temp
                                },
                                onClose = { activeFeature = "Main" },
                                onInsert = {
                                    onKeyPress(translationResult)
                                    translationInput = ""
                                    translationResult = ""
                                    activeFeature = "Main"
                                },
                                textColor = textColor,
                                themeBgColor = themeBgColor,
                                onKeyPress = { k ->
                                    if (k == "\b") {
                                        if (translationInput.isNotEmpty()) {
                                            translationInput = translationInput.dropLast(1)
                                        }
                                    } else {
                                        translationInput += k
                                    }
                                }
                            )
                            "Grid" -> GridMenuKeyboard(
                                onSectionSelect = { section ->
                                    isGridMenu = false
                                    when(section) {
                                        "Emoji" -> { isEmoji = true; isSymbols = false; isNumberPad = false }
                                        "Number Pad" -> { isNumberPad = true; isEmoji = false; isSymbols = false }
                                        "Themes" -> { activeFeature = "Themes"; isGridMenu = false }
                                        "Share Location" -> { onShareLocationClick() }
                                        "GIF", "Text Sticker", "Translate" -> { activeFeature = section; isGridMenu = false }
                                    }
                                },
                                onLayoutSelect = { layout ->
                                    isGridMenu = false
                                    settings.selectedLayout = layout
                                    currentLayout = layout
                                },
                                textColor = textColor,
                                currentLayout = currentLayout
                            )
                            "Voice" -> VoiceRow(
                                voiceViewModel = voiceViewModel,
                                textColor = textColor,
                                onCancel = { 
                                    activeFeature = "Main"
                                    onMicClick() // Will be used to stop listening
                                }
                            )
                            "NumberPad" -> NumberPadKeyboard(
                                onKeyPress = onKeyPress,
                                onDelete = onDelete,
                                onEnter = onEnter,
                                onABC = { isNumberPad = false },
                                textColor = textColor,
                                keyColor = themeKeyColor,
                                funcKeyColor = themeFuncKeyColor,
                                onFeedback = triggerFeedback,
                                showBorders = showKeyBorders
                            )
                            "GIFs" -> GifKeyboard(
                                textColor = textColor,
                                onItemClick = { uri, desc -> onCommitContent(uri, desc, "image/gif") },
                                onBack = { activeFeature = "Main"; isGridMenu = true },
                                imageLoader = gifImageLoader,
                                onCreateGif = onCreateGifClick
                            )
                            "ThemePicker" -> ThemePickerKeyboard(
                                onThemeSelect = { themeName, imageUri ->
                                    settings.selectedTheme = themeName
                                    settings.backgroundImageUri = imageUri
                                    selectedTheme = themeName
                                },
                                onBack = { activeFeature = "Main"; isGridMenu = true },
                                onSettings = { context.startActivity(Intent(context, SettingsActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) },
                                textColor = textColor,
                                currentTheme = selectedTheme
                            )
                            "Clipboard" -> ClipboardKeyboard(
                                textColor = textColor,
                                onItemClick = { onKeyPress(it); activeFeature = "Main" },
                                onBack = { activeFeature = "Main" },
                                context = context,
                                funcKeyColor = themeFuncKeyColor
                            )
                            "Emoji" -> EmojiKeyboard(
                                onEmojiPress = onKeyPress,
                                onBack = { isEmoji = false },
                                textColor = textColor,
                                funcKeyColor = themeFuncKeyColor,
                                onFeedback = triggerFeedback
                            )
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
                }
                if (glidePath.size > 1) Canvas(modifier = Modifier.matchParentSize()) {
                    val p = Path().apply { moveTo(glidePath[0].x, glidePath[0].y); glidePath.forEach { lineTo(it.x, it.y) } }
                    drawPath(p, GboardTeal.copy(0.4f), style = Stroke(10.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                    drawPath(p, GboardTeal, style = Stroke(4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
            }
            // This spacer correctly handles the navigation bar gap without double-padding the features
            Spacer(Modifier.navigationBarsPadding())
        }
    }
}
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
    onClipboard: () -> Unit = {},
    onTranslate: () -> Unit = {},
    onSettings: () -> Unit = {},
    onMic: () -> Unit = {}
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

    Box(modifier = Modifier.fillMaxWidth().height(48.dp)) {
        AnimatedContent(
            targetState = if (isGridActive) "Grid" else if (suggestions.isNotEmpty()) "Suggestions" else "Icons",
            transitionSpec = { fadeIn(tween(200)).togetherWith(fadeOut(tween(200))) }
        ) { state ->
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                when (state) {
                    "Grid" -> {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = textColor.copy(0.6f), modifier = Modifier.size(20.dp).clickable { onGridToggle() })
                        Spacer(modifier = Modifier.width(16.dp))
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Icon(Icons.Default.AddReaction, "Stickers", tint = textColor.copy(0.6f), modifier = Modifier.size(20.dp).clickable { onStickers() })
                            Icon(Icons.AutoMirrored.Filled.Assignment, null, tint = textColor.copy(0.6f), modifier = Modifier.size(20.dp).clickable { onClipboard() })
                            Icon(Icons.Default.AutoFixHigh, null, tint = textColor.copy(0.6f), modifier = Modifier.size(20.dp))
                            Icon(Icons.Default.Translate, null, tint = textColor.copy(0.6f), modifier = Modifier.size(20.dp).clickable { onTranslate() })
                            Icon(Icons.Default.Settings, null, tint = textColor.copy(0.6f), modifier = Modifier.size(20.dp).clickable { onSettings() })
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Icon(
                            imageVector = Icons.Default.Mic,
                            contentDescription = "Voice",
                            tint = if (isVoiceActive) GboardTeal else textColor.copy(0.6f),
                            modifier = Modifier
                                .size(22.dp)
                                .scale(if (isVoiceActive) micScale else 1f)
                                .clickable { onMic() }
                        )
                    }
                    "Suggestions" -> {
                        Icon(Icons.Default.GridView, null, tint = textColor.copy(0.6f), modifier = Modifier.size(20.dp).clickable { onGridToggle() })
                        Row(
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            suggestions.forEach { suggestion ->
                                Text(
                                    text = suggestion,
                                    color = textColor,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier
                                        .clickable { onClick(suggestion) }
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
                                .clickable { onMic() }
                        )
                    }
                    else -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.GridView, null, tint = textColor.copy(0.6f), modifier = Modifier.size(20.dp).clickable { onGridToggle() })
                            Icon(Icons.Default.AddReaction, "Stickers", tint = textColor.copy(0.6f), modifier = Modifier.size(20.dp).clickable { onStickers() })
                            Icon(Icons.AutoMirrored.Filled.Assignment, null, tint = textColor.copy(0.6f), modifier = Modifier.size(20.dp).clickable { onClipboard() })
                            Icon(Icons.Default.AutoFixHigh, null, tint = textColor.copy(0.6f), modifier = Modifier.size(20.dp))
                            Icon(Icons.Default.Translate, null, tint = textColor.copy(0.6f), modifier = Modifier.size(20.dp).clickable { onTranslate() })
                            Icon(Icons.Default.Settings, null, tint = textColor.copy(0.6f), modifier = Modifier.size(20.dp).clickable { onSettings() })
                            Icon(
                                imageVector = Icons.Default.Mic,
                                contentDescription = "Voice",
                                tint = if (isVoiceActive) GboardTeal else textColor.copy(0.6f),
                                modifier = Modifier
                                    .size(22.dp)
                                    .scale(if (isVoiceActive) micScale else 1f)
                                    .clickable { onMic() }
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
                modifier = Modifier.clickable { onKeyPress(emoji) }.padding(4.dp)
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
fun EnglishKeyboard(onKeyPress: (String) -> Unit, isShiftActive: Boolean, onShiftChange: (Boolean) -> Unit, onDelete: () -> Unit, onSpace: () -> Unit, onEnter: () -> Unit, onSymbols: () -> Unit, onLanguageSwitch: () -> Unit, keyColor: Color, textColor: Color, funcKeyColor: Color, onFeedback: () -> Unit, onPos: ((String, LayoutCoordinates) -> Unit)? = null, isGlideActive: Boolean = false, onEmoji: () -> Unit = {}, showBorders: Boolean = true) {
    val r1 = listOf("q","w","e","r","t","y","u","i","o","p"); val h1 = listOf("1","2","3","4","5","6","7","8","9","0"); val r2 = listOf("a","s","d","f","g","h","j","k","l"); val r3 = listOf("z","x","c","v","b","n","m")
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { r1.forEachIndexed { i, k -> GboardKey(if(isShiftActive) k.uppercase() else k, h1[i], Modifier.weight(1f), { onKeyPress(if(isShiftActive) k.uppercase() else k); if(isShiftActive) onShiftChange(false) }, keyColor, textColor, onFeedback, onPos, isGlideActive, showBorders = showBorders) } }
        Row(modifier = Modifier.padding(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) { r2.forEach { k -> GboardKey(if(isShiftActive) k.uppercase() else k, "", Modifier.weight(1f), { onKeyPress(if(isShiftActive) k.uppercase() else k); if(isShiftActive) onShiftChange(false) }, keyColor, textColor, onFeedback, onPos, isGlideActive, showBorders = showBorders) } }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            GboardFuncKey(Modifier.weight(1.3f), { onFeedback(); onShiftChange(!isShiftActive) }, funcKeyColor, showBorders = showBorders) { Icon(if(isShiftActive) Icons.Default.VerticalAlignTop else Icons.Default.ArrowUpward, null, tint = textColor, modifier = Modifier.size(22.dp)) }
            r3.forEach { k -> GboardKey(if(isShiftActive) k.uppercase() else k, "", Modifier.weight(1f), { onKeyPress(if(isShiftActive) k.uppercase() else k); if(isShiftActive) onShiftChange(false) }, keyColor, textColor, onFeedback, onPos, isGlideActive, showBorders = showBorders) }
            GboardFuncKey(Modifier.weight(1.3f), { onFeedback(); onDelete() }, funcKeyColor, true, showBorders = showBorders) { Icon(Icons.AutoMirrored.Filled.Backspace, null, tint = textColor, modifier = Modifier.size(20.dp)) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            GboardFuncKey(Modifier.weight(1.4f), onSymbols, funcKeyColor, showBorders = showBorders) { Text("?123", fontSize = 14.sp, color = textColor) }
            GboardFuncKey(Modifier.weight(1f), onEmoji, funcKeyColor, showBorders = showBorders) { Icon(Icons.Default.EmojiEmotions, null, tint = textColor.copy(0.7f), modifier = Modifier.size(20.dp)) }
            GboardKey("\u0905", "", Modifier.weight(1.2f), onLanguageSwitch, funcKeyColor, textColor, onFeedback, null, isGlideActive, showBorders = showBorders)
            GboardKey("", "space", Modifier.weight(4f), { onSpace() }, keyColor, textColor, onFeedback, null, isGlideActive, showBorders = showBorders)
            GboardKey(".", "", Modifier.weight(1f), { onKeyPress(".") }, funcKeyColor, textColor, onFeedback, null, isGlideActive, showBorders = showBorders)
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
        rows.forEach { row -> Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { row.forEach { k -> GboardKey(k, "", Modifier.weight(1f), { onKeyPress(k) }, keyColor, textColor, onFeedback, showBorders = showBorders) } } }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            GboardFuncKey(Modifier.weight(1f), { onFeedback(); onDelete() }, funcKeyColor, true, showBorders = showBorders) { Icon(Icons.AutoMirrored.Filled.Backspace, null, tint = textColor) }
            GboardFuncKey(Modifier.weight(1.1f), onSymbols, funcKeyColor, showBorders = showBorders) { Text("?123", fontSize = 14.sp, color = textColor) }
            GboardFuncKey(Modifier.weight(0.9f), onEmoji, funcKeyColor, showBorders = showBorders) { Icon(Icons.Default.EmojiEmotions, null, tint = textColor.copy(0.7f), modifier = Modifier.size(18.dp)) }
            GboardKey("", "\u0938\u094D092P\u0947\u0938", Modifier.weight(4.2f), { onSpace() }, keyColor, textColor, onFeedback, showBorders = showBorders)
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
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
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
            // Close button (Cross)
            IconButton(
                onClick = { onFeedback(); onBack() },
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    Icons.Default.Close,
                    null,
                    tint = textColor.copy(0.6f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // Emoji Grid
        Box(modifier = Modifier.weight(1f)) {
            val emojis = remember(selectedCategory) { EmojiData.categories[selectedCategory] ?: emptyList() }
            LazyVerticalGrid(
                columns = GridCells.Fixed(8),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(emojis.size, key = { index -> "${selectedCategory}_$index" }) { index ->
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
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { r1.forEach { k -> GboardKey(k, "", Modifier.weight(1f), { onKeyPress(k) }, keyColor, textColor, onFeedback, showBorders = showBorders) } }
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) { r2.forEach { k -> GboardKey(k, "", Modifier.weight(1f), { onKeyPress(k) }, keyColor, textColor, onFeedback, showBorders = showBorders) } }
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) { r3.forEach { k -> GboardKey(k, "", Modifier.weight(1f), { onKeyPress(k) }, keyColor, textColor, onFeedback, showBorders = showBorders) } }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            GboardFuncKey(Modifier.weight(1.4f), { onFeedback(); onBack() }, funcKeyColor, showBorders = showBorders) { Text("ABC", fontSize = 14.sp, color = textColor) }
            GboardKey("", "space", Modifier.weight(4.2f), { onSpace() }, keyColor, textColor, onFeedback, showBorders = showBorders)
            GboardFuncKey(Modifier.weight(1f), { onFeedback(); onBack() }, funcKeyColor, showBorders = showBorders) { Icon(Icons.Default.Close, null, tint = textColor, modifier = Modifier.size(18.dp)) }
            GboardFuncKey(Modifier.weight(1.4f), { onFeedback(); onDelete() }, funcKeyColor, true, showBorders = showBorders) { Icon(Icons.AutoMirrored.Filled.Backspace, null, tint = textColor) }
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
            GboardKey("", "Space", Modifier.weight(4f), { onSpace() }, themeKeyColor, textColor, onFeedback)
            GboardFuncKey(Modifier.weight(1.3f), { onFeedback(); onDelete() }, themeFuncKeyColor, true) { Icon(Icons.AutoMirrored.Filled.Backspace, null, tint = textColor, modifier = Modifier.size(20.dp)) }
            GboardFuncKey(Modifier.weight(1.5f), { onFeedback(); onEnter() }, GboardTeal) { Icon(Icons.AutoMirrored.Filled.Send, null, tint = Color.White, modifier = Modifier.size(20.dp)) }
        }
    }
}
@Composable
@Suppress("ModifierParameter")
fun GboardKey(
    text: String,
    hint: String = "",
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    bgColor: Color,
    textColor: Color,
    onFeedback: () -> Unit = {},
    onPos: ((String, LayoutCoordinates) -> Unit)? = null,
    isGlideActive: Boolean = false,
    showBorders: Boolean = true
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    // Trigger vibration and sound on press down, not on release
    LaunchedEffect(isPressed) {
        if (isPressed) {
            onFeedback()
        }
    }
    val animatedColor by animateColorAsState(if (isPressed) bgColor.copy(alpha = 0.8f) else bgColor, tween(100))
    val shadowElev = if (isPressed || !showBorders) 0.dp else 1.dp

    Box(
        modifier = modifier
            .height(44.dp)
            .onGloballyPositioned { if(onPos!=null && text.isNotEmpty()) onPos(if(text.length==1) text.lowercase() else text, it) }
            .shadow(elevation = shadowElev, shape = RoundedCornerShape(5.dp))
            .background(animatedColor, RoundedCornerShape(5.dp))
            .border(if(showBorders) 0.5.dp else 0.dp, Color.Black.copy(alpha = if(showBorders) 0.1f else 0f), RoundedCornerShape(5.dp))
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        // Hint text (like numbers on top row)
        if (hint.isNotEmpty()) {
            val hColor = if(text.isEmpty()) textColor.copy(alpha = 0.4f) else TextHint
            val hSize = if(text.isEmpty()) 12.sp else 9.sp
            val hAlign = if(text.isEmpty()) Alignment.Center else Alignment.TopEnd
            Text(hint, fontSize = hSize, color = hColor, modifier = Modifier.align(hAlign).padding(if(text.isEmpty()) 0.dp else 2.dp))
        }

        // Main key text
        if (text.isNotEmpty()) {
            Text(text, fontSize = 20.sp, color = textColor)
        }

        // Pop-up Preview (Visual "Pop")
        if (isPressed && text.isNotEmpty() && !isGlideActive) {
            // Use a higher z-index if possible, but the key is to not have the parent clip children.
            // In our structure, the key's Box has a background and shadow, but it's not strictly clipping children unless we add .clip()
            Box(
                modifier = Modifier
                    .offset(y = (-52).dp)
                    .size(width = 48.dp, height = 60.dp)
                    .shadow(8.dp, RoundedCornerShape(8.dp))
                    .background(bgColor, RoundedCornerShape(8.dp))
                    .border(0.5.dp, Color.LightGray, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = text,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                    color = textColor
                )
            }
        }
    }
}
@Composable
fun GboardFuncKey(modifier: Modifier = Modifier, onClick: () -> Unit, bgColor: Color, autoRepeat: Boolean = false, showBorders: Boolean = true, onFeedback: (() -> Unit)? = null, content: @Composable BoxScope.() -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    // Trigger feedback on press for functional keys too
    LaunchedEffect(isPressed) {
        if (isPressed) {
            onFeedback?.invoke()
        }
    }
    LaunchedEffect(isPressed) { if (isPressed && autoRepeat) { delay(400); while (isPressed) { onClick(); delay(80) } } }
    Box(modifier = modifier.height(44.dp).shadow(if(showBorders && !isPressed) 0.5.dp else 0.dp, RoundedCornerShape(5.dp)).clip(RoundedCornerShape(5.dp)).background(if (isPressed) bgColor.copy(alpha = 0.8f) else bgColor).clickable(interactionSource = interactionSource, indication = null, onClick = onClick), contentAlignment = Alignment.Center, content = content)
}
@Composable
fun TranslationKeyboard(
    inputText: String,
    resultText: String,
    sourceLang: String,
    targetLang: String,
    onSwap: () -> Unit,
    onClose: () -> Unit,
    onInsert: () -> Unit,
    textColor: Color,
    themeBgColor: Color,
    onKeyPress: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(280.dp) // Optimized height
            .background(themeBgColor)
            .padding(4.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        // Top row with result and controls (Very Compact)
        Row(
            modifier = Modifier.fillMaxWidth().height(32.dp).padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(28.dp)
                    .border(1.dp, Color(0xFF4DB6AC), RoundedCornerShape(4.dp))
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = resultText.ifEmpty { "Trans" },
                    color = if (resultText.isEmpty()) textColor.copy(0.4f) else textColor,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(textColor.copy(0.05f))
                    .clickable { onSwap() }
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(if (sourceLang == "en") "En" else "Hi", fontSize = 11.sp, color = textColor)
                Icon(Icons.Default.SwapHoriz, null, modifier = Modifier.size(12.dp), tint = textColor)
                Text(if (targetLang == "hi") "Hi" else "En", fontSize = 11.sp, color = textColor)
            }
            Spacer(modifier = Modifier.width(4.dp))
            Icon(Icons.Default.Close, null, modifier = Modifier.size(20.dp).clickable { onClose() }, tint = textColor.copy(0.5f))
        }
        // Input Field (Very Compact)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(textColor.copy(0.05f))
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            if (inputText.isEmpty()) Text("Type here...", color = textColor.copy(0.4f), fontSize = 12.sp)
            Text(inputText, color = textColor, fontSize = 12.sp, modifier = Modifier.align(Alignment.CenterStart))

            // Insert button inside the input field to save row space
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF4DB6AC))
                    .clickable { onInsert() }
                    .padding(horizontal = 10.dp, vertical = 2.dp)
            ) {
                Text("Insert", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
        // Push EnglishKeyboard to the very bottom of the feature box
        Spacer(Modifier.weight(1f))
        // --- Standard Keyboard for input ---
        EnglishKeyboard(
            onKeyPress = onKeyPress,
            isShiftActive = false,
            onShiftChange = {},
            onDelete = { onKeyPress("\b") },
            onSpace = { onKeyPress(" ") },
            onEnter = onInsert,
            onSymbols = {},
            onLanguageSwitch = {},
            keyColor = Color.White,
            textColor = Color.Black,
            funcKeyColor = Color(0xFFDADCE0),
            onFeedback = {},
            showBorders = true
        )
    }
}
@Composable
fun GridMenuKeyboard(
    onSectionSelect: (String) -> Unit,
    onLayoutSelect: (String) -> Unit,
    textColor: Color,
    currentLayout: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(280.dp)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Feature Grid
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            val features = listOf(
                "Share Location" to Icons.Default.LocationOn,
                "Emoji" to Icons.Default.EmojiEmotions,
                "GIF" to Icons.Default.Gif,
                "Translate" to Icons.Default.Translate,
                "Number Pad" to Icons.Default.TableChart,
                "Themes" to Icons.Default.Palette
            )
            features.forEach { (label, icon) ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clickable { onSectionSelect(label) }
                        .padding(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(icon, null, tint = textColor.copy(0.7f), modifier = Modifier.size(28.dp))
                    Text(label, fontSize = 11.sp, color = textColor.copy(0.6f))
                }
            }
        }
        HorizontalDivider(color = textColor.copy(0.1f))
        // Layout Selection Grid
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            val layouts = listOf(
                "abc \u2192 \u0939\u093F\u0902\u0926\u0940",
                "English",
                "\u0905\u0915\u094D\u0937\u0930",
                "Handwriting"
            )
            items(layouts.size) { index ->
                val layout = layouts[index]
                val isSelected = layout == currentLayout
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isSelected) GboardTeal.copy(0.1f) else textColor.copy(0.05f))
                        .border(1.dp, if (isSelected) GboardTeal else Color.Transparent, RoundedCornerShape(8.dp))
                        .clickable { onLayoutSelect(layout) },
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (layout.contains("Handwriting")) "\u0905" else if(layout.contains("abc")) "a b c" else layout,
                            color = textColor,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(layout, fontSize = 10.sp, color = textColor.copy(0.5f))
                    }
                    if (isSelected) {
                        Icon(
                            Icons.Default.CheckCircle,
                            null,
                            tint = GboardTeal,
                            modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(14.dp)
                        )
                    }
                }
            }
        }
    }
}
@Composable
fun NumberPadKeyboard(
    onKeyPress: (String) -> Unit,
    onDelete: () -> Unit,
    onEnter: () -> Unit,
    onABC: () -> Unit,
    textColor: Color,
    keyColor: Color,
    funcKeyColor: Color,
    onFeedback: () -> Unit,
    showBorders: Boolean = true
) {
    Column(
        modifier = Modifier.padding(4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        val keys = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
            listOf(".", "0", "_")
        )

        Row(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.weight(3f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                keys.forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        row.forEach { k ->
                            GboardKey(k, "", Modifier.weight(1f), { onKeyPress(k) }, keyColor, textColor, onFeedback, showBorders = showBorders)
                        }
                    }
                }
            }

            Column(modifier = Modifier.weight(1f).padding(start = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                GboardFuncKey(Modifier.fillMaxWidth().height(44.dp), onABC, funcKeyColor, showBorders = showBorders, onFeedback = onFeedback) {
                    Text("ABC", fontSize = 14.sp, color = textColor, fontWeight = FontWeight.Bold)
                }
                GboardKey(",", "", Modifier.fillMaxWidth().height(44.dp), { onKeyPress(",") }, keyColor, textColor, onFeedback, showBorders = showBorders)
                GboardFuncKey(Modifier.fillMaxWidth().height(44.dp), onDelete, funcKeyColor, true, showBorders = showBorders, onFeedback = onFeedback) {
                    Icon(Icons.AutoMirrored.Filled.Backspace, null, tint = textColor)
                }
                GboardFuncKey(Modifier.fillMaxWidth().height(44.dp), onEnter, GboardTeal, showBorders = showBorders, onFeedback = onFeedback) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardReturn, null, tint = Color.White)
                }
            }
        }
    }
}
@Composable
fun FeaturePlaceholderScreen(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    textColor: Color,
    onBack: () -> Unit,
    funcKeyColor: Color
) {
    Column(
        modifier = Modifier.fillMaxWidth().height(260.dp).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(icon, null, tint = textColor.copy(0.2f), modifier = Modifier.size(60.dp))
        Spacer(modifier = Modifier.height(12.dp))
        Text(title, color = textColor, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        Text("Coming Soon", color = textColor.copy(0.5f), fontSize = 14.sp)
        Spacer(modifier = Modifier.height(24.dp))
        GboardFuncKey(Modifier.width(100.dp), onBack, funcKeyColor) {
            Text("Back", color = textColor, fontWeight = FontWeight.Bold)
        }
    }
}
@Composable
fun ThemePickerKeyboard(
    onThemeSelect: (String, String?) -> Unit,
    onBack: () -> Unit,
    onSettings: () -> Unit,
    textColor: Color,
    currentTheme: String
) {
    val green = Color(0xFF2D7A5E)
    val lightGreen = Color(0xFFE8F5E9)
    Column(
        modifier = Modifier.fillMaxWidth().height(280.dp)
    ) {
        // Theme Grid
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier.weight(1f).padding(8.dp),
            contentPadding = PaddingValues(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val themes = listOf(
                Triple("Light", Color(0xFFFFFFFF), null),
                Triple("Dark", Color(0xFF1B1B1B), null),
                Triple("Pale Green", Color(0xFFE8F5E9), null),
                Triple("Blue", Color(0xFFE3F2FD), null),
                Triple("Red", Color(0xFFFFEBEE), null),
                Triple("Car", Color.DarkGray, "https://images.unsplash.com/photo-1492144534655-ae79c964c9d7?auto=format&fit=crop&q=80&w=600"),
                Triple("Bike", Color.DarkGray, "https://images.unsplash.com/photo-1558981403-c5f97cb92ad8?auto=format&fit=crop&q=80&w=600"),
                Triple("Forest", Color.DarkGray, "https://images.unsplash.com/photo-1441974231531-c6227db76b6e?auto=format&fit=crop&q=80&w=600")
            )

            items(themes.size) { index ->
                val (name, color, uri) = themes[index]
                val isSelected = name == currentTheme
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.clickable { onThemeSelect(name, uri) }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(55.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(color)
                            .border(2.dp, if (isSelected) green else Color.Transparent, RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (uri != null) {
                            AsyncImage(
                                model = uri,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Text("Aa", color = if (name == "Dark" || uri != null) Color.White else Color.Black, fontWeight = FontWeight.Bold)
                        if (isSelected) {
                            Icon(Icons.Default.CheckCircle, null, tint = green, modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(14.dp))
                        }
                    }
                    Text(name, fontSize = 10.sp, color = textColor.copy(0.6f))
                }
            }
        }
        // Bottom Navbar
        NavigationBar(
            containerColor = Color.White,
            modifier = Modifier.height(56.dp)
        ) {
            NavigationBarItem(
                selected = false,
                onClick = onBack,
                icon = { Icon(Icons.Default.GridView, null) },
                label = { Text("Layouts", fontSize = 10.sp) }
            )
            NavigationBarItem(
                selected = true,
                onClick = {},
                icon = { Icon(Icons.Default.Palette, null, tint = green) },
                label = { Text("Themes", color = green, fontSize = 10.sp) },
                colors = NavigationBarItemDefaults.colors(selectedIconColor = green, indicatorColor = lightGreen)
            )
            NavigationBarItem(
                selected = false,
                onClick = onSettings,
                icon = { Icon(Icons.Default.Settings, null) },
                label = { Text("Settings", fontSize = 10.sp) }
            )
        }
    }
}
@Composable
fun ClipboardKeyboard(
    textColor: Color,
    onItemClick: (String) -> Unit,
    onBack: () -> Unit,
    context: Context,
    funcKeyColor: Color
) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
    val items = remember {
        val list = mutableListOf<String>()
        val clip = clipboard.primaryClip
        if (clip != null) {
            for (i in 0 until clip.itemCount) {
                clip.getItemAt(i).text?.toString()?.let { list.add(it) }
            }
        }
        list.distinct()
    }
    Column(modifier = Modifier.fillMaxWidth().height(280.dp).padding(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Clipboard", color = textColor, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Icon(
                Icons.AutoMirrored.Filled.ArrowBack,
                null,
                tint = textColor.copy(0.6f),
                modifier = Modifier.size(20.dp).clickable { onBack() }
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (items.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Your clipboard is empty", color = textColor.copy(0.4f), fontSize = 14.sp)
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(items.size) { index ->
                    val text = items[index]
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(textColor.copy(0.05f))
                            .clickable { onItemClick(text) }
                            .padding(12.dp)
                    ) {
                        Text(
                            text = text,
                            color = textColor,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        GboardFuncKey(Modifier.fillMaxWidth(), onBack, funcKeyColor) {
            Text("Back to keyboard", color = textColor, fontWeight = FontWeight.Bold)
        }
    }
}
@Composable
fun GifKeyboard(
    textColor: Color,
    onItemClick: (Uri, String) -> Unit,
    onBack: () -> Unit,
    imageLoader: ImageLoader,
    onCreateGif: () -> Unit = {}
) {
    var searchQuery by remember { mutableStateOf("") }
    val gifUrls = remember { mutableStateListOf<Pair<String, String>>() }
    var isLoading by remember { mutableStateOf(false) }
    // ImageLoader not needed for placeholder display

    LaunchedEffect(searchQuery) {
        isLoading = true
        withContext(Dispatchers.IO) {
            try {
                // Official documentation demo key
                val apiKey = "LIVDSRZULELA"

                // Using api.tenor.com as a more stable fallback for some regions
                val endpoint = if (searchQuery.isEmpty())
                    "https://api.tenor.com/v1/trending?key=$apiKey&limit=20&media_filter=minimal"
                else
                    "https://api.tenor.com/v1/search?q=${URLEncoder.encode(searchQuery, "UTF-8")}&key=$apiKey&limit=20&media_filter=minimal"

                Log.d("GifKeyboard", "Fetching GIFs: $endpoint")
                val response = URL(endpoint).readText()
                val json = JSONObject(response)

                if (json.has("results")) {
                    val results = json.getJSONArray("results")
                    val newGifs = mutableListOf<Pair<String, String>>()
                    for (i in 0 until results.length()) {
                        val obj = results.getJSONObject(i)
                        val media = obj.getJSONArray("media")
                        if (media.length() > 0) {
                            val formats = media.getJSONObject(0)
                            // Try multiple formats: tinygif is best for previews, otherwise gif
                            val url = when {
                                formats.has("tinygif") -> formats.getJSONObject("tinygif").getString("url")
                                formats.has("gif") -> formats.getJSONObject("gif").getString("url")
                                formats.has("nanogif") -> formats.getJSONObject("nanogif").getString("url")
                                else -> null
                            }
                            
                            if (url != null) {
                                val desc = obj.optString("content_description", "Gif")
                                newGifs.add(url to desc)
                                Log.d("GifKeyboard", "Added GIF: $url")
                            }
                        }
                    }
                    withContext(Dispatchers.Main) {
                        gifUrls.clear()
                        gifUrls.addAll(newGifs)
                        isLoading = false
                        Log.d("GifKeyboard", "Successfully loaded ${newGifs.size} GIFs")
                    }
                } else {
                    Log.e("GifKeyboard", "API Response has no 'results' field. Response: $response")
                    withContext(Dispatchers.Main) { isLoading = false }
                }
            } catch (e: Exception) {
                Log.e("GifKeyboard", "Error: ${e.message}", e)
                withContext(Dispatchers.Main) { isLoading = false }
            }
        }
    }
    var isSearching by remember { mutableStateOf(false) }
    Column(modifier = Modifier.fillMaxWidth().height(280.dp)) {
        // Search Header (Optimized)
        Row(
            modifier = Modifier.fillMaxWidth().height(32.dp).padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.AutoMirrored.Filled.ArrowBack,
                null,
                tint = textColor.copy(0.6f),
                modifier = Modifier.size(20.dp).clickable { onBack() }
            )
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(28.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(textColor.copy(0.05f))
                    .padding(horizontal = 12.dp)
                    .clickable { isSearching = true },
                contentAlignment = Alignment.CenterStart
            ) {
                if (searchQuery.isEmpty()) {
                    Text("Search", color = textColor.copy(0.4f), fontSize = 12.sp)
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(searchQuery, color = textColor, fontSize = 12.sp, modifier = Modifier.weight(1f))
                        Icon(Icons.Default.Close, null, tint = textColor.copy(0.5f), modifier = Modifier.size(16.dp).clickable { searchQuery = ""; isSearching = false })
                    }
                }
            }

            // --- Powered by Tenor ---
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                Icons.Default.CameraAlt,
                "Create GIF",
                tint = GboardTeal,
                modifier = Modifier.size(20.dp).clickable { onCreateGif() }
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Tenor", color = textColor.copy(0.4f), fontSize = 9.sp)
        }
        if (isLoading && gifUrls.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("Loading...", color = textColor.copy(0.5f), fontSize = 12.sp)
            }
        } else if (!isSearching) {
            // Display GIFs Grid
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.weight(1f).padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(gifUrls.size) { index ->
                    val (url, desc) = gifUrls[index]
                    // GIF display using AsyncImage with click feedback
                    val interactionSource = remember { MutableInteractionSource() }
                    val isPressed by interactionSource.collectIsPressedAsState()
                    val scale by animateFloatAsState(if (isPressed) 0.95f else 1f)
                    
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp) // Slightly taller for better view
                            .graphicsLayer(scaleX = scale, scaleY = scale)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.Gray.copy(0.1f))
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null,
                                onClick = { onItemClick(url.toUri(), desc) }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        AsyncImage(
                            model = ImageRequest.Builder(LocalContext.current)
                                .data(url)
                                .crossfade(true)
                                .build(),
                            contentDescription = desc,
                            imageLoader = imageLoader,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        // Add a small "GIF" tag to make it clear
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

            // Tag row at bottom
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Love", "Happy", "Sad", "Funny", "Confused", "Wow", "Bye").forEach { tag ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(textColor.copy(0.1f))
                            .clickable { searchQuery = tag }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(tag, color = textColor, fontSize = 11.sp)
                    }
                }
            }
        } else {
            // Searching Mode: Lock the keyboard to the very bottom of the GIF area
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
                EnglishKeyboard(
                    onKeyPress = { searchQuery += it },
                    isShiftActive = false,
                    onShiftChange = {},
                    onDelete = { if(searchQuery.isNotEmpty()) searchQuery = searchQuery.substring(0, searchQuery.length-1) },
                    onSpace = { searchQuery += " " },
                    onEnter = { isSearching = false },
                    onSymbols = {},
                    onLanguageSwitch = {},
                    keyColor = Color.White,
                    textColor = Color.Black,
                    funcKeyColor = Color(0xFFDADCE0),
                    onFeedback = {},
                    showBorders = true
                )
            }
        }
    }
}
@Composable
fun VoiceRow(
    voiceViewModel: VoiceViewModel,
    textColor: Color,
    onCancel: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(280.dp)
            .background(Color.Black.copy(0.05f)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(16.dp)
        ) {
            val infiniteTransition = rememberInfiniteTransition(label = "voice_pulse")
            val scale by infiniteTransition.animateFloat(
                initialValue = 1f,
                targetValue = 1.3f,
                animationSpec = infiniteRepeatable(
                    animation = tween(600, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "scale"
            )

            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF4DB6AC).copy(0.2f))
                    .scale(if (voiceViewModel.voiceState == VoiceInputManager.VoiceState.LISTENING) scale else 1f),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Mic,
                    contentDescription = "Voice Input",
                    tint = if (voiceViewModel.voiceState == VoiceInputManager.VoiceState.LISTENING) Color(0xFF4DB6AC) else textColor,
                    modifier = Modifier.size(40.dp)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = when (voiceViewModel.voiceState) {
                    VoiceInputManager.VoiceState.LISTENING -> "Listening..."
                    VoiceInputManager.VoiceState.PROCESSING -> "Processing..."
                    VoiceInputManager.VoiceState.ERROR -> voiceViewModel.errorMessage ?: "Try again"
                    else -> "Speak now..."
                },
                color = textColor,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )

            if (voiceViewModel.partialText.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = voiceViewModel.partialText,
                    color = textColor.copy(0.6f),
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 2
                )
            }

            Spacer(modifier = Modifier.height(32.dp))

            Button(
                onClick = onCancel,
                colors = ButtonDefaults.buttonColors(containerColor = Color.Red.copy(0.1f)),
                shape = RoundedCornerShape(20.dp)
            ) {
                Text("Cancel", color = Color.Red, fontSize = 14.sp)
            }
        }
    }
}

// ── Promoted Suggestions UI ──────────────────────────────────────────────────

@Composable
fun PromotedSuggestionsBar(
    viewModel: PromotedSuggestionViewModel,
    apps: List<PromotedApp>,
    textColor: Color,
    onInstallClick: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.Transparent)
    ) {
        // Expandable Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp)
                .clickable { viewModel.isExpanded = !viewModel.isExpanded }
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Customise these suggestions",
                color = textColor.copy(0.7f),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
            Icon(
                imageVector = if (viewModel.isExpanded) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowUp,
                contentDescription = null,
                tint = Color(0xFF00C853), // Green arrow as in screenshot
                modifier = Modifier.size(20.dp)
            )
        }

        AnimatedVisibility(visible = viewModel.isExpanded) {
            if (viewModel.searchQuery.isEmpty()) {
                // Horizontal Cards (Image 3)
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(apps.size) { index ->
                        PromotedAppCard(apps[index], textColor, onInstallClick)
                    }
                }
            } else {
                // Vertical List (Image 1 & 2)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                ) {
                    apps.forEach { app ->
                        PromotedAppItem(app, textColor, onInstallClick)
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            thickness = 0.5.dp,
                            color = textColor.copy(0.05f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PromotedAppCard(app: PromotedApp, textColor: Color, onClick: (String) -> Unit) {
    Column(
        modifier = Modifier
            .width(80.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(textColor.copy(0.03f))
            .clickable { onClick(app.installUrl) }
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White)
        ) {
             AsyncImage(
                model = app.iconUrl,
                contentDescription = app.name,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = app.name,
            color = textColor,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun PromotedAppItem(app: PromotedApp, textColor: Color, onClick: (String) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clickable { onClick(app.installUrl) }
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color.White)
        ) {
            AsyncImage(
                model = app.iconUrl,
                contentDescription = app.name,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit
            )
        }
        
        Spacer(modifier = Modifier.width(12.dp))
        
        Text(
            text = app.name,
            color = textColor,
            fontSize = 14.sp,
            fontWeight = FontWeight.Normal,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        if (app.name == "Cricbuzz" || app.name.contains("Bajaj")) {
            // Install Button
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color(0xFF00BFA5)) // Teal/Cyan install button
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Text(
                    "Install",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        } else {
            // Arrow Icon
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = textColor.copy(0.4f),
                modifier = Modifier.size(18.dp).graphicsLayer(rotationZ = -45f)
            )
        }
    }
}
