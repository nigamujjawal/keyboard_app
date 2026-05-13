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
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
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
import androidx.compose.ui.graphics.graphicsLayer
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.Shadow
import com.uj.desh.ui.activities.SettingsActivity
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URL
import java.net.URLEncoder
import coil.compose.AsyncImage
import android.view.animation.Interpolator
import android.view.animation.OvershootInterpolator
import android.os.Build
import android.content.SharedPreferences
import androidx.core.net.toUri
import androidx.compose.ui.draw.scale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.IconButton
import coil.ImageLoader
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import coil.request.ImageRequest
//import com.google.mlkit.nl.translate.Translation
// ── Gboard Style Design Tokens ──────────────────────────────────────────────
fun Modifier.lowLatencyClickable(
    onClick: () -> Unit,
    onPress: (() -> Unit)? = null
): Modifier = this.pointerInput(Unit) {
    detectTapGestures(
        onPress = {
            onPress?.invoke()
            try {
                awaitRelease()
            } finally {
            }
        },
        onTap = { onClick() }
    )
}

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
    promotedViewModel: PromotedSuggestionViewModel = remember { PromotedSuggestionViewModel() },
    textStickerViewModel: TextStickerViewModel = remember { TextStickerViewModel() },
    isTextStickerActive: Boolean = false,
    onTextStickerToggle: (Boolean) -> Unit = {},
    shayariViewModel: ShayariViewModel = remember { ShayariViewModel() },
    jokesViewModel: JokesViewModel = remember { JokesViewModel() },
    clipboardHistoryViewModel: ClipboardHistoryViewModel? = null,
    recentEmojiViewModel: RecentEmojiViewModel? = null,
    onPhoneticModeChange: (Boolean) -> Unit = {}
) {


    val context = LocalContext.current
    val view = LocalView.current
    val settings = remember { KeyboardSettings(context) }
    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val suggestionManager = remember { SuggestionManager(context) }
    val handwritingManager = remember { HandwritingManager().apply { initialize() } }
    val translationManager = remember { TranslationManager() }
    val voiceViewModel: VoiceViewModel = remember { VoiceViewModel() }
    val fontViewModel: FontViewModel = remember { FontViewModel() }


    var currentLayout by remember { mutableStateOf(settings.selectedLayout) }
    var selectedTheme by remember { mutableStateOf(settings.selectedTheme) }
    var themeUri by remember { mutableStateOf(settings.backgroundImageUri) }
    var isShiftActive by remember { mutableStateOf(false) }
    var lastTypedKey by remember { mutableStateOf("") }
    var isCapsLock    by remember { mutableStateOf(false) }
    var lastShiftClickTime by remember { mutableLongStateOf(0L) }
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
    
    val stickerViewModel: StickerViewModel = remember { StickerViewModel() }
    
    // Auto-trigger Voice Typing if selected as primary layout from Home
    LaunchedEffect(Unit) {
        if (currentLayout.contains("Voice", true)) {
            activeFeature = "Voice"
            voiceViewModel.isVoiceVisible = true
            onMicClick()
        }
    }
    val gifImageLoader = remember {
        ImageLoader.Builder(context)
            .components {
                if (Build.VERSION.SDK_INT >= 28) add(ImageDecoderDecoder.Factory()) else add(GifDecoder.Factory())
            }
            .build()
    }

    // Enhanced Phonetic Mode Detection
    val isPhoneticMode = currentLayout.contains("abc", true) || (currentLayout.contains("→") && currentLayout.contains("\u0939"))
    LaunchedEffect(isPhoneticMode) {
        onPhoneticModeChange(isPhoneticMode)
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
    var glideTotalDist by remember { mutableFloatStateOf(0f) }
    var lastGlideCommitTime by remember { mutableLongStateOf(0L) }
    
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
    val cycleLayout = {
        val next = when {
            currentLayout.contains("abc", true) -> "\u0905\u0915\u094D\u0937\u0930"
            currentLayout.contains("\u0905\u0915\u094D\u0937\u0930", true) -> "English"
            else -> "abc \u2192 \u0939\u093F\u0902\u0926\u0940" 
        }
        settings.selectedLayout = next; currentLayout = next 
    }
    DisposableEffect(Unit) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { p: SharedPreferences?, key: String? ->
            if (key == "selected_layout") currentLayout = p?.getString(key, "English") ?: "English"
            if (key == "selected_theme") selectedTheme = p?.getString(key, "Light") ?: "Light"
            if (key == "background_image_uri") themeUri = p?.getString(key, null)
            if (key == "show_key_borders") showKeyBorders = p?.getBoolean(key, true) ?: true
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
            val safeOnKeyPress = { text: String ->
                // Tap Guard: If we just committed a Glide Swipe, ignore phantom taps for 150ms
                val timeSinceGlide = System.currentTimeMillis() - lastGlideCommitTime
                if (timeSinceGlide > 150) {
                    if (isTextStickerActive) {
                        // Route text to sticker preview instead of input field
                        textStickerViewModel.inputText += text
                    } else {
                        onKeyPress(text)
                    }
                    // Track last typed key for auto-capitalize after sentence-ending punctuation
                    lastTypedKey = text
                }
            }
            val stickerAwareDelete = {
                if (isTextStickerActive && textStickerViewModel.inputText.isNotEmpty()) {
                    textStickerViewModel.inputText = textStickerViewModel.inputText.dropLast(1)
                } else {
                    onDelete()
                }
            }
            val stickerAwareSpace = {
                if (isTextStickerActive) {
                    textStickerViewModel.inputText += " "
                } else {
                    onSpace()
                }
                // Auto-capitalize only after sentence-ending punctuation (. ! ?) + space
                if (!isCapsLock && (lastTypedKey == "." || lastTypedKey == "!" || lastTypedKey == "?")) {
                    isShiftActive = true
                }
                lastTypedKey = " "
            }
            val stickerAwareEnter = {
                if (isTextStickerActive && textStickerViewModel.inputText.isNotEmpty()) {
                    // Enter sends the sticker
                    textStickerViewModel.createTextSticker(context) { uri ->
                        onCommitContent(uri, "Desh Sticker", "image/png")
                    }
                } else {
                    onEnter()
                }
            }
            // Stickers are now integrated into GboardDynamicHeader
            val promotedApps = promotedViewModel.getPromotedSuggestions()
            if (promotedApps.isNotEmpty()) {
                PromotedSuggestionsBar(
                    viewModel = promotedViewModel,
                    apps = promotedApps,
                    textColor = textColor,
                    onInstallClick = { url ->
                        val intent = Intent(Intent.ACTION_VIEW, url.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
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
                onStickerClick = { uri ->
                    onCommitContent(uri, "Desh Sticker", "image/png")
                },
                onClipboard = { activeFeature = "Clipboard"; isGridMenu = false; isEmoji = false; isSymbols = false; isNumberPad = false },
                onTranslate = { activeFeature = "Translate"; isGridMenu = false; isEmoji = false; isSymbols = false; isNumberPad = false },
                onSettings = { context.startActivity(Intent(context, SettingsActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) },
                fontViewModel = fontViewModel,
                textStickerViewModel = textStickerViewModel,
                isTextStickerActive = isTextStickerActive,
                onTextStickerToggle = onTextStickerToggle,
                onMic = { 
                    if (activeFeature != "Voice") {
                        activeFeature = "Voice"
                        voiceViewModel.isVoiceVisible = true
                        isGridMenu = false
                        isEmoji = false
                        isSymbols = false
                        isNumberPad = false
                    }
                    onMicClick() 
                }
            )

            // Font selection strip
            AnimatedVisibility(
                visible = fontViewModel.isFontStripVisible && !isGridMenu && suggestions.isEmpty(),
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                FontSelectionStrip(fontViewModel, textColor)
            }
            
            // Sticker Design selection strip
            AnimatedVisibility(
                visible = isTextStickerActive && !isGridMenu,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                StickerDesignStrip(textStickerViewModel, textColor)
            }


            // Hide Emoji Row when an active sub-feature is being used to save space
            if (activeFeature == "Main" && !isGridMenu && !isNumberPad && !isEmoji && !isSymbols) {
                QuickEmojiRow(textColor, onKeyPress, onMoreEmoji = { 
                    isEmoji = true; isSymbols = false; isGridMenu = false; isNumberPad = false; activeFeature = "Main" 
                })
            }

            Box(modifier = Modifier.padding(horizontal = 4.dp).pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { 
                        glidePath.clear()
                        swipedChars.clear()
                        glideTotalDist = 0f
                        addGlidePoint(it) 
                    }, 
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val pos = change.position
                        addGlidePoint(pos)
                        
                        // Track total movement to filter out jitter taps
                        glideTotalDist += dragAmount.getDistance()
                        
                        // Register key hits with lower threshold for responsiveness
                        if (glideTotalDist > 40f) { 
                            keyPos.forEach { (txt, rect) ->
                                if (rect.contains(pos)) {
                                    val distToCenter = ((pos.x - rect.center.x) * (pos.x - rect.center.x) + 
                                                       (pos.y - rect.center.y) * (pos.y - rect.center.y))
                                    // Larger hit area for smoother glide registration
                                    if (distToCenter < 2000f) { 
                                        if (swipedChars.isEmpty() || swipedChars.last() != txt) {
                                            swipedChars.add(txt)
                                        }
                                    }
                                }
                            }
                        }
                    }, 
                    onDragEnd = {
                        // Commit glide if it was a significant swipe (2+ chars captured)
                        if (swipedChars.size > 1 && glideTotalDist > 80f) {
                            val rawSwipe = swipedChars.joinToString("")
                            val matches = suggestionManager.getGlideSuggestions(rawSwipe)
                            val bestMatch = matches.firstOrNull() ?: rawSwipe
                            onKeyPress(bestMatch)
                            // Auto-space after glide word (like Gboard)
                            onSpace()
                            lastTypedKey = ""
                            lastGlideCommitTime = System.currentTimeMillis()
                        }
                        glidePath.clear()
                        swipedChars.clear()
                        glideTotalDist = 0f
                    }, 
                    onDragCancel = { 
                        glidePath.clear()
                        swipedChars.clear()
                        glideTotalDist = 0f
                    }
                )
            }) {
                val boxCoords = remember { mutableStateOf<LayoutCoordinates?>(null) }
                Box(modifier = Modifier.onGloballyPositioned { boxCoords.value = it }) {
                    AnimatedContent(
                        targetState = when {
                            isGridMenu -> "Grid"
                            isNumberPad -> "NumberPad"
                            activeFeature == "Stickers" -> "Stickers"
                            activeFeature == "GIF" -> "GIFs"
                            activeFeature == "Themes" -> "ThemePicker"
                            activeFeature == "Clipboard" -> "Clipboard"
                            activeFeature == "Translate" -> "Translate"
                            isEmoji -> "Emoji"
                            isSymbols -> "Symbols"
                            activeFeature == "Voice" -> "Voice"
                            activeFeature == "Shayari" -> "Shayari"
                            activeFeature == "Jokes" -> "Jokes"
                            else -> currentLayout
                        },
                        transitionSpec = {
                            // Ultra-smooth: crossfade only, no slide to prevent layout jank
                            fadeIn(tween(80, easing = LinearOutSlowInEasing)).togetherWith(
                                fadeOut(tween(60))
                            ).using(SizeTransform(clip = false))
                        },
                        label = "keyboard_context"
                    ) { state ->
                        when (state) {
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
                            "Stickers" -> StickerKeyboard(
                                textColor = textColor,
                                onStickerClick = { uri, desc, id ->
                                    // Prevent double-send: switch back to Main FIRST, then commit
                                    activeFeature = "Main"
                                    onCommitContent(uri, desc, "image/webp")
                                },
                                onBack = { activeFeature = "Main" },
                                viewModel = stickerViewModel,
                                keyColor = themeKeyColor,
                                funcKeyColor = themeFuncKeyColor
                            )
                            "TextStickers" -> {
                                when (currentLayout) {
                                    "\u0905\u0915\u094D\u0937\u0930" -> AksharKeyboard({ txt -> safeOnKeyPress(fontViewModel.applyFont(txt)) }, stickerAwareDelete, stickerAwareSpace, stickerAwareEnter, { isSymbols = true; isEmoji = false }, cycleLayout, themeKeyColor, textColor, themeFuncKeyColor, triggerFeedback, { isEmoji = true; isSymbols = false }, showBorders = showKeyBorders, fontViewModel = fontViewModel)
                                    else -> EnglishKeyboard(
                                        onKeyPress = { txt -> safeOnKeyPress(fontViewModel.applyFont(txt)) },
                                        isShiftActive = isShiftActive,
                                        onShiftChange = { active, _ -> isShiftActive = active },
                                        onDelete = stickerAwareDelete,
                                        onSpace = stickerAwareSpace,
                                        onEnter = stickerAwareEnter,
                                        onSymbols = { isSymbols = true; isEmoji = false },
                                        onLanguageSwitch = cycleLayout,
                                        keyColor = themeKeyColor,
                                        textColor = textColor,
                                        funcKeyColor = themeFuncKeyColor,
                                        onFeedback = triggerFeedback,
                                        onEmoji = { isEmoji = true; isSymbols = false },
                                        showBorders = showKeyBorders,
                                        fontViewModel = fontViewModel
                                    )
                                }
                            }
                            "Grid" -> GridMenuKeyboard(
                                onSectionSelect = { section ->
                                    isGridMenu = false
                                    isEmoji = false
                                    isSymbols = false
                                    isNumberPad = false
                                    onTextStickerToggle(false)
                                    
                                    when(section) {
                                        "Emoji" -> { isEmoji = true }
                                        "Number Pad" -> { isNumberPad = true }
                                        "Themes" -> { activeFeature = "Themes" }
                                        "Location" -> { onShareLocationClick() }
                                        "GIF" -> { activeFeature = "GIF" }
                                        "Stickers" -> { activeFeature = "Stickers" }
                                        "Clipboard" -> { activeFeature = "Clipboard" }
                                        "Text Sticker" -> { onTextStickerToggle(true) }
                                        "Translate" -> { activeFeature = section }
                                        "Shayari" -> { activeFeature = "Shayari" }
                                        "Jokes" -> { activeFeature = "Jokes" }
                                        "Settings" -> { context.startActivity(Intent(context, com.uj.desh.ui.activities.SettingsActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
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
                                onToggle = { onMicClick() },
                                onDelete = stickerAwareDelete,
                                onExit = {
                                    if (voiceViewModel.voiceState == STTState.LISTENING) {
                                        onMicClick()
                                    }
                                    activeFeature = "Main"
                                    voiceViewModel.isVoiceVisible = false
                                    // Fallback to English if we were in pure Voice mode
                                    if (currentLayout.contains("Voice", true)) {
                                        currentLayout = "English"
                                        settings.selectedLayout = "English"
                                    }
                                }
                            )
                            "NumberPad" -> NumberPadKeyboard(
                                onKeyPress = onKeyPress,
                                onDelete = stickerAwareDelete,
                                onEnter = stickerAwareEnter,
                                onABC = { isNumberPad = false },
                                textColor = textColor,
                                keyColor = themeKeyColor,
                                funcKeyColor = themeFuncKeyColor,
                                onFeedback = triggerFeedback,
                                showBorders = showKeyBorders
                            )
                            "GIFs" -> GifKeyboard(
                                textColor = textColor,
                                onItemClick = { uri, desc ->
                                    // Prevent double-send: switch back to Main FIRST, then commit
                                    activeFeature = "Main"
                                    onCommitContent(uri, desc, "image/gif")
                                },
                                onBack = { activeFeature = "Main" },
                                imageLoader = gifImageLoader,
                                onCreateGif = onCreateGifClick
                            )
                            "ThemePicker" -> ThemePickerKeyboard(
                                onThemeSelect = { themeName, imageUri ->
                                    settings.selectedTheme = themeName
                                    settings.backgroundImageUri = imageUri
                                    selectedTheme = themeName
                                },
                                onBack = { activeFeature = "Main" },
                                onSettings = { context.startActivity(Intent(context, SettingsActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) },
                                textColor = textColor,
                                currentTheme = selectedTheme
                            )
                            "Clipboard" -> ClipboardKeyboard(
                                textColor = textColor,
                                onItemClick = { safeOnKeyPress(it); activeFeature = "Main" },
                                onBack = { activeFeature = "Main" },
                                context = context,
                                funcKeyColor = themeFuncKeyColor,
                                viewModel = clipboardHistoryViewModel
                            )
                            "Emoji" -> EmojiKeyboard(
                                onEmojiPress = safeOnKeyPress,
                                onDelete = stickerAwareDelete,
                                onBack = { isEmoji = false },
                                funcKeyColor = themeFuncKeyColor,
                                textColor = textColor,
                                onFeedback = triggerFeedback,
                                fontViewModel = fontViewModel,
                                recentViewModel = recentEmojiViewModel
                            )
                            "Shayari" -> ShayariKeyboard(
                                onShayariClick = { safeOnKeyPress(it); activeFeature = "Main" },
                                onBack = { activeFeature = "Main" },
                                textColor = textColor,
                                viewModel = shayariViewModel
                            )
                            "Jokes" -> JokesKeyboard(
                                onJokeClick = { safeOnKeyPress(it); activeFeature = "Main" },
                                onBack = { activeFeature = "Main" },
                                textColor = textColor,
                                viewModel = jokesViewModel
                            )
                            "Symbols" -> SymbolsKeyboard(safeOnKeyPress, stickerAwareDelete, stickerAwareSpace, { isSymbols = false }, themeKeyColor, textColor, themeFuncKeyColor, triggerFeedback, showBorders = showKeyBorders)
                            else -> {
                                when {
                                    state.contains("Handwriting", true) -> HandwritingKeyboard(stickerAwareDelete, stickerAwareSpace, stickerAwareEnter, { settings.selectedLayout = "English"; currentLayout = "English" }, handwritingManager, { txt -> safeOnKeyPress(fontViewModel.applyFont(txt)) }, themeKeyColor, textColor, themeFuncKeyColor, triggerFeedback, fontViewModel = fontViewModel)
                                    state.contains("\u0905\u0915\u094D\u0937\u0930", true) -> AksharKeyboard({ txt -> safeOnKeyPress(fontViewModel.applyFont(txt)) }, stickerAwareDelete, stickerAwareSpace, stickerAwareEnter, { isSymbols = true; isEmoji = false }, cycleLayout, themeKeyColor, textColor, themeFuncKeyColor, triggerFeedback, { isEmoji = true; isSymbols = false }, showBorders = showKeyBorders, fontViewModel = fontViewModel)
                                    state.contains("English", true) -> EnglishKeyboard(
                                        onKeyPress = { txt -> safeOnKeyPress(fontViewModel.applyFont(txt)) },
                                        isShiftActive = isShiftActive || isCapsLock,
                                        isCapsLock = isCapsLock,
                                        onShiftChange = { active, isExplicit ->
                                            val now = System.currentTimeMillis()
                                            if (isExplicit && now - lastShiftClickTime < 300) {
                                                isCapsLock = !isCapsLock
                                                isShiftActive = isCapsLock
                                            } else {
                                                if (isCapsLock && isExplicit) {
                                                    isCapsLock = false
                                                    isShiftActive = false
                                                } else if (!isCapsLock) {
                                                    isShiftActive = active
                                                }
                                            }
                                            if (isExplicit) lastShiftClickTime = now
                                        },
                                        onDelete = stickerAwareDelete,
                                        onSpace = stickerAwareSpace,
                                        onEnter = stickerAwareEnter,
                                        onSymbols = { isSymbols = true; isEmoji = false },
                                        onLanguageSwitch = cycleLayout,
                                        keyColor = themeKeyColor,
                                        textColor = textColor,
                                        funcKeyColor = themeFuncKeyColor,
                                        onFeedback = triggerFeedback,
                                        onPos = { t, c ->
                                            boxCoords.value?.let { parent ->
                                                val rect = parent.localBoundingBoxOf(c)
                                                keyPos[t] = rect
                                            }
                                        },
                                        isGlideActive = glidePath.isNotEmpty(),
                                        onEmoji = { isEmoji = true; isSymbols = false },
                                        showBorders = showKeyBorders,
                                        fontViewModel = fontViewModel
                                    )
                                    else -> HindiKeyboard(
                                        onKeyPress = { txt -> safeOnKeyPress(fontViewModel.applyFont(txt)) },
                                        isShiftActive = isShiftActive || isCapsLock,
                                        isCapsLock = isCapsLock,
                                        onShiftChange = { active, isExplicit ->
                                            val now = System.currentTimeMillis()
                                            if (isExplicit && now - lastShiftClickTime < 300) {
                                                isCapsLock = !isCapsLock
                                                isShiftActive = isCapsLock
                                            } else {
                                                if (isCapsLock && isExplicit) {
                                                    isCapsLock = false
                                                    isShiftActive = false
                                                } else if (!isCapsLock) {
                                                    isShiftActive = active
                                                }
                                            }
                                            if (isExplicit) lastShiftClickTime = now
                                        },
                                        onDelete = stickerAwareDelete,
                                        onSpace = stickerAwareSpace,
                                        onEnter = stickerAwareEnter,
                                        onSymbols = { isSymbols = true; isEmoji = false },
                                        onLanguageSwitch = cycleLayout,
                                        keyColor = themeKeyColor,
                                        textColor = textColor,
                                        funcKeyColor = themeFuncKeyColor,
                                        onFeedback = triggerFeedback,
                                        onPos = { t, c ->
                                            boxCoords.value?.let { parent ->
                                                val rect = parent.localBoundingBoxOf(c)
                                                keyPos[t] = rect
                                            }
                                        },
                                        isGlideActive = glidePath.isNotEmpty(),
                                        onEmoji = { isEmoji = true; isSymbols = false },
                                        showBorders = showKeyBorders,
                                        fontViewModel = fontViewModel
                                    )
                                }
                            }
                        }
                    }
                }
                if (glidePath.size > 1) {
                    val glidePathObject = remember { Path() }
                    Canvas(modifier = Modifier.matchParentSize().drawWithCache {
                        onDrawBehind {
                            if (glidePath.size > 1) {
                                glidePathObject.reset()
                                glidePathObject.moveTo(glidePath[0].x, glidePath[0].y)
                                for (i in 1 until glidePath.size) {
                                    glidePathObject.lineTo(glidePath[i].x, glidePath[i].y)
                                }
                                drawPath(
                                    path = glidePathObject,
                                    color = GboardTeal.copy(alpha = 0.4f),
                                    style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                                )
                                drawPath(
                                    path = glidePathObject,
                                    color = GboardTeal,
                                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                                )
                            }
                        }
                    }) {
                        // Logic moved to drawWithCache for better performance
                    }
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
    onStickerClick: (Uri) -> Unit = {},
    onClipboard: () -> Unit = {},
    onTranslate: () -> Unit = {},
    onSettings: () -> Unit = {},
    fontViewModel: FontViewModel = remember { FontViewModel() },
    textStickerViewModel: TextStickerViewModel? = null,
    isTextStickerActive: Boolean = false,
    onTextStickerToggle: (Boolean) -> Unit = {},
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
        val uiContext = LocalContext.current
        AnimatedContent(
            targetState = when {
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
                                        // Since we can't easily convert Typeface to FontFamily in Compose without a factory,
                                        // we'll approximate labels for now or just rely on color/shadow preview.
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
                                Text(
                                    text = suggestion,
                                    color = textColor,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier
                                        .lowLatencyClickable({ onClick(suggestion) })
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
fun EnglishKeyboard(onKeyPress: (String) -> Unit, isShiftActive: Boolean, onShiftChange: (Boolean, Boolean) -> Unit, onDelete: () -> Unit, onSpace: () -> Unit, onEnter: () -> Unit, onSymbols: () -> Unit, onLanguageSwitch: () -> Unit, keyColor: Color, textColor: Color, funcKeyColor: Color, onFeedback: () -> Unit, onPos: ((String, LayoutCoordinates) -> Unit)? = null, isGlideActive: Boolean = false, onEmoji: () -> Unit = {}, isCapsLock: Boolean = false, showBorders: Boolean = true, fontViewModel: FontViewModel = remember { FontViewModel() }) {
    val r1 = listOf("q","w","e","r","t","y","u","i","o","p"); val h1 = listOf("1","2","3","4","5","6","7","8","9","0"); val r2 = listOf("a","s","d","f","g","h","j","k","l"); val r3 = listOf("z","x","c","v","b","n","m")
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { r1.forEachIndexed { i, k -> 
            val label = if(isShiftActive) k.uppercase() else k
            GboardKey(fontViewModel.applyFont(label), h1[i], Modifier.weight(1f), { onKeyPress(label); if(isShiftActive && !isCapsLock) onShiftChange(false, false) }, keyColor, textColor, onFeedback, onPos, isGlideActive, showBorders = showBorders) 
        } }
        Row(modifier = Modifier.padding(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) { r2.forEach { k -> 
            val label = if(isShiftActive) k.uppercase() else k
            GboardKey(fontViewModel.applyFont(label), "", Modifier.weight(1f), { onKeyPress(label); if(isShiftActive && !isCapsLock) onShiftChange(false, false) }, keyColor, textColor, onFeedback, onPos, isGlideActive, showBorders = showBorders) 
        } }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            // Updated Shift Key with Triple-State Support (Gboard Style)
            val shiftColor = if (isShiftActive || isCapsLock) GboardTeal else funcKeyColor
            val shiftIconColor = if (isShiftActive || isCapsLock) Color.White else textColor
            
            GboardFuncKey(
                modifier = Modifier.weight(1.3f), 
                onClick = { onFeedback(); onShiftChange(!isShiftActive, true) }, 
                bgColor = shiftColor, 
                showBorders = showBorders
            ) { 
                Icon(
                    imageVector = when {
                        isCapsLock -> Icons.Default.KeyboardCapslock
                        isShiftActive -> Icons.Default.ArrowUpward
                        else -> Icons.Default.ArrowUpward
                    }, 
                    contentDescription = "Shift", 
                    tint = if (isShiftActive || isCapsLock) Color.White else textColor.copy(alpha = 0.7f), 
                    modifier = Modifier.size(22.dp)
                ) 
            }
            
            r3.forEach { k -> 
                val label = if(isShiftActive) k.uppercase() else k
                GboardKey(fontViewModel.applyFont(label), "", Modifier.weight(1f), { onKeyPress(label); if(isShiftActive && !isCapsLock) onShiftChange(false, false) }, keyColor, textColor, onFeedback, onPos, isGlideActive, showBorders = showBorders) 
            }
            GboardFuncKey(Modifier.weight(1.3f), { onFeedback(); onDelete() }, funcKeyColor, true, showBorders = showBorders) { Icon(Icons.AutoMirrored.Filled.Backspace, null, tint = textColor, modifier = Modifier.size(20.dp)) }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            GboardFuncKey(Modifier.weight(1.4f), onSymbols, funcKeyColor, showBorders = showBorders) { Text(fontViewModel.applyFont("?123"), fontSize = 14.sp, color = textColor) }
            GboardFuncKey(Modifier.weight(1f), onEmoji, funcKeyColor, showBorders = showBorders) { Icon(Icons.Default.EmojiEmotions, null, tint = textColor.copy(0.7f), modifier = Modifier.size(20.dp)) }
            GboardKey("\u0905", "", Modifier.weight(1.2f), onLanguageSwitch, funcKeyColor, textColor, onFeedback, null, isGlideActive, showBorders = showBorders)
            GboardKey("", fontViewModel.applyFont("space"), Modifier.weight(4f), { onSpace() }, keyColor, textColor, onFeedback, null, isGlideActive, showBorders = showBorders)
            GboardKey(fontViewModel.applyFont("."), "", Modifier.weight(1f), { onKeyPress(".") }, funcKeyColor, textColor, onFeedback, null, isGlideActive, showBorders = showBorders)
            GboardFuncKey(Modifier.weight(1.6f), { onFeedback(); onEnter() }, GboardTeal, showBorders = showBorders) { Icon(Icons.AutoMirrored.Filled.KeyboardReturn, null, tint = Color.White, modifier = Modifier.size(20.dp)) }

        }
    }
}
@Composable
fun HindiKeyboard(
    onKeyPress: (String) -> Unit,
    isShiftActive: Boolean,
    onShiftChange: (Boolean, Boolean) -> Unit,
    onDelete: () -> Unit,
    onSpace: () -> Unit,
    onEnter: () -> Unit,
    onSymbols: () -> Unit,
    onLanguageSwitch: () -> Unit,
    keyColor: Color,
    textColor: Color,
    funcKeyColor: Color,
    onFeedback: () -> Unit,
    onPos: ((String, LayoutCoordinates) -> Unit)? = null,
    isGlideActive: Boolean = false,
    onEmoji: () -> Unit = {},
    isCapsLock: Boolean = false,
    showBorders: Boolean = true,
    fontViewModel: FontViewModel = remember { FontViewModel() }
) {
    EnglishKeyboard(
        onKeyPress = onKeyPress,
        isShiftActive = isShiftActive,
        onShiftChange = onShiftChange,
        onDelete = onDelete,
        onSpace = onSpace,
        onEnter = onEnter,
        onSymbols = onSymbols,
        onLanguageSwitch = onLanguageSwitch,
        keyColor = keyColor,
        textColor = textColor,
        funcKeyColor = funcKeyColor,
        onFeedback = onFeedback,
        onPos = onPos,
        isGlideActive = isGlideActive,
        onEmoji = onEmoji,
        isCapsLock = isCapsLock,
        showBorders = showBorders,
        fontViewModel = fontViewModel
    )
}
@Composable
fun AksharKeyboard(onKeyPress: (String) -> Unit, onDelete: () -> Unit, onSpace: () -> Unit, onEnter: () -> Unit, onSymbols: () -> Unit, onLanguageSwitch: () -> Unit, keyColor: Color, textColor: Color, funcKeyColor: Color, onFeedback: () -> Unit, onEmoji: () -> Unit, showBorders: Boolean = true, fontViewModel: FontViewModel = remember { FontViewModel() }) {
    val rows = listOf(listOf("\u0905","\u0906","\u0907","\u0908","\u0909","\u090A","\u090F","\u0910","\u0913","\u0914"), listOf("\u0915","\u0916","\u0917","\u0918","\u091A","\u091B","\u091C","\u091D","\u091F","\u0920"), listOf("\u0921","\u0922","\u0924","\u0925","\u0926","\u0927","\u0928","\u092A","\u092B","\u092C"), listOf("\u092D","\u092E","\u092F","\u0930","\u0932","\u0935","\u0936","\u0937","\u0938","\u0939"))
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        rows.forEach { row -> Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { row.forEach { k -> GboardKey(fontViewModel.applyFont(k), "", Modifier.weight(1f), { onKeyPress(k) }, keyColor, textColor, onFeedback, showBorders = showBorders) } } }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            GboardFuncKey(Modifier.weight(1.1f), onSymbols, funcKeyColor, showBorders = showBorders) { Text(fontViewModel.applyFont("?123"), fontSize = 14.sp, color = textColor) }
            GboardFuncKey(Modifier.weight(0.9f), onEmoji, funcKeyColor, showBorders = showBorders) { Icon(Icons.Default.EmojiEmotions, null, tint = textColor.copy(0.7f), modifier = Modifier.size(18.dp)) }
            GboardKey("\u0905", "", Modifier.weight(1.1f), onLanguageSwitch, funcKeyColor, textColor, onFeedback, null, false, showBorders = showBorders)
            GboardKey("", fontViewModel.applyFont("space"), Modifier.weight(3.5f), { onSpace() }, keyColor, textColor, onFeedback, showBorders = showBorders)
            GboardFuncKey(Modifier.weight(1.2f), { onFeedback(); onDelete() }, funcKeyColor, true, showBorders = showBorders) { Icon(Icons.AutoMirrored.Filled.Backspace, null, tint = textColor, modifier = Modifier.size(18.dp)) }
            GboardFuncKey(Modifier.weight(1.4f), { onFeedback(); onEnter() }, GboardTeal, showBorders = showBorders) { Icon(Icons.AutoMirrored.Filled.KeyboardReturn, null, tint = Color.White, modifier = Modifier.size(20.dp)) }
        }
    }
}

@Composable
fun EmojiKeyboard(
    onEmojiPress: (String) -> Unit,
    onBack: () -> Unit,
    textColor: Color,
    funcKeyColor: Color,
    onFeedback: () -> Unit,
    onDelete: () -> Unit = {},
    fontViewModel: FontViewModel = remember { FontViewModel() },
    recentViewModel: RecentEmojiViewModel? = null
) {
    var selectedCategory by remember { mutableStateOf("Recent") }

    val categories = remember {
        val list = mutableListOf("Recent")
        list.addAll(EmojiData.categories.keys)
        list
    }

    Column(modifier = Modifier.fillMaxWidth().height(280.dp).padding(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                categories.forEach { category ->
                    val isSelected = category == selectedCategory
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (isSelected) GboardTeal.copy(0.15f) else Color.Transparent)
                            .clickable { selectedCategory = category; onFeedback() }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = if (category == "Recent") "🕒" else category,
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
            val emojis = remember(selectedCategory, recentViewModel?.recentEmojis?.size) {
                if (selectedCategory == "Recent") {
                    recentViewModel?.recentEmojis ?: emptyList()
                } else {
                    EmojiData.categories[selectedCategory] ?: emptyList()
                }
            }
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
                            .clickable { 
                                onEmojiPress(emoji)
                                onFeedback()
                                recentViewModel?.addEmoji(emoji)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(emoji, fontSize = 24.sp)
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GboardFuncKey(Modifier.weight(1.5f), onBack, funcKeyColor) {
                Text(fontViewModel.applyFont("ABC"), fontSize = 14.sp, color = textColor, fontWeight = FontWeight.Bold)
            }
            Box(Modifier.weight(5f)) // Spacer
            GboardFuncKey(Modifier.weight(1.5f), { onFeedback(); onDelete() }, funcKeyColor, true) {
                Icon(Icons.AutoMirrored.Filled.Backspace, null, tint = textColor, modifier = Modifier.size(20.dp))
            }
        }

    }
}
@Composable
fun SymbolsKeyboard(onKeyPress: (String) -> Unit, onDelete: () -> Unit, onSpace: () -> Unit, onBack: () -> Unit, keyColor: Color, textColor: Color, funcKeyColor: Color, onFeedback: () -> Unit, showBorders: Boolean = true, fontViewModel: FontViewModel = remember { FontViewModel() }) {

    val r1 = listOf("1","2","3","4","5","6","7","8","9","0"); val r2 = listOf("-","/",":",";","(",")","\$","&","@","\""); val r3 = listOf(".","?","!",",","'","*","+","=","_","%")
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { r1.forEach { k -> GboardKey(k, "", Modifier.weight(1f), { onKeyPress(k) }, keyColor, textColor, onFeedback, showBorders = showBorders) } }
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) { r2.forEach { k -> GboardKey(k, "", Modifier.weight(1f), { onKeyPress(k) }, keyColor, textColor, onFeedback, showBorders = showBorders) } }
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) { r3.forEach { k -> GboardKey(k, "", Modifier.weight(1f), { onKeyPress(k) }, keyColor, textColor, onFeedback, showBorders = showBorders) } }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            GboardFuncKey(Modifier.weight(1.4f), { onFeedback(); onBack() }, funcKeyColor, showBorders = showBorders) { Text(fontViewModel.applyFont("ABC"), fontSize = 14.sp, color = textColor) }
            GboardKey("", fontViewModel.applyFont("space"), Modifier.weight(4.2f), { onSpace() }, keyColor, textColor, onFeedback, showBorders = showBorders)
            GboardFuncKey(Modifier.weight(1f), { onFeedback(); onBack() }, funcKeyColor, showBorders = showBorders) { Icon(Icons.Default.Close, null, tint = textColor, modifier = Modifier.size(18.dp)) }
            GboardFuncKey(Modifier.weight(1.4f), { onFeedback(); onDelete() }, funcKeyColor, true, showBorders = showBorders) { Icon(Icons.AutoMirrored.Filled.Backspace, null, tint = textColor) }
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
    var isPressed by remember { mutableStateOf(false) }

    // ⚡ FIX: Use rememberUpdatedState so that pointerInput always calls the LATEST
    // onClick/onFeedback lambdas, even though pointerInput(Unit) only creates the
    // gesture detector once. Without this, the captured lambda is stale and sends
    // the wrong (old) key label after shift state changes — the root cause of the
    // "random capitalization" bug.
    val currentOnClick by rememberUpdatedState(onClick)
    val currentOnFeedback by rememberUpdatedState(onFeedback)

    // Minimal, fast animation - deferred to draw phase
    val animatedAlpha by animateFloatAsState(
        targetValue = if (isPressed) 0.7f else 1f,
        animationSpec = tween(durationMillis = 40),
        label = "key_alpha"
    )
    
    Box(
        modifier = modifier
            .height(44.dp)
            .onGloballyPositioned { coords ->
                if (onPos != null && text.isNotEmpty()) {
                    onPos(if (text.length == 1) text.lowercase() else text, coords)
                }
            }
            .clip(RoundedCornerShape(4.dp))
            .graphicsLayer { 
                alpha = animatedAlpha 
            }
            .drawBehind {
                drawRect(bgColor)
                if (showBorders) {
                    drawRect(
                        color = Color.Black.copy(alpha = 0.08f),
                        style = Stroke(width = 0.5.dp.toPx())
                    )
                }
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        isPressed = true
                        currentOnFeedback() // Instant feedback on press down
                        try {
                            awaitRelease()
                        } finally {
                            isPressed = false
                        }
                    },
                    onTap = { currentOnClick() }
                )
            }
            .indication(interactionSource, null),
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

        // Pop-up Preview (Visual "Pop") — Optimized for zero layout impact
        if (isPressed && text.isNotEmpty() && !isGlideActive) {
            Box(
                modifier = Modifier
                    .offset(y = (-52).dp)
                    .size(width = 44.dp, height = 54.dp)
                    .shadow(4.dp, RoundedCornerShape(6.dp))
                    .background(bgColor, RoundedCornerShape(6.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = text,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = textColor
                )
            }
        }
    }
}

// Extension to use Interpolator as Easing
fun Interpolator.toEasing() = Easing { x -> getInterpolation(x) }
@Composable
fun GboardFuncKey(
    modifier: Modifier = Modifier, 
    onClick: () -> Unit, 
    bgColor: Color, 
    autoRepeat: Boolean = false, 
    showBorders: Boolean = true, 
    onFeedback: (() -> Unit)? = null, 
    content: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    var isPressed by remember { mutableStateOf(false) }

    // Fix stale closure: ensure pointerInput always calls the latest onClick/onFeedback
    val currentOnClick by rememberUpdatedState(onClick)
    val currentOnFeedback by rememberUpdatedState(onFeedback)

    LaunchedEffect(isPressed) { 
        if (isPressed && autoRepeat) { 
            delay(300)
            while (isPressed) { 
                currentOnClick()
                delay(60) 
            } 
        } 
    }

    Box(
        modifier = modifier
            .height(44.dp)
            .shadow(if (showBorders && !isPressed) 0.2.dp else 0.dp, RoundedCornerShape(4.dp))
            .clip(RoundedCornerShape(4.dp))
            .graphicsLayer {
                alpha = if (isPressed) 0.8f else 1f
            }
            .drawBehind {
                drawRect(bgColor)
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        isPressed = true
                        currentOnFeedback?.invoke()
                        try {
                            awaitRelease()
                        } finally {
                            isPressed = false
                        }
                    },
                    onTap = { currentOnClick() }
                )
            },
        contentAlignment = Alignment.Center,
        content = content
    )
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
            onShiftChange = { _, _ -> },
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
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Feature Grid
        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            modifier = Modifier.fillMaxWidth().height(140.dp),
            contentPadding = PaddingValues(4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val features = listOf(
                "Emoji" to Icons.Default.EmojiEmotions,
                "GIF" to Icons.Default.Gif,
                "Stickers" to Icons.Default.AddReaction,
                "Clipboard" to Icons.AutoMirrored.Filled.Assignment,
                "Text Sticker" to Icons.Default.ChatBubbleOutline,
                "Translate" to Icons.Default.Translate,
                "Location" to Icons.Default.LocationOn,
                "Themes" to Icons.Default.Palette,
                "Number Pad" to Icons.Default.TableChart,
                "Shayari" to Icons.Default.AutoStories,
                "Jokes" to Icons.Default.SentimentVerySatisfied,
                "Settings" to Icons.Default.Settings
            )
            items(features.size) { index ->
                val (label, icon) = features[index]
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(textColor.copy(alpha = 0.05f))
                        .clickable { onSectionSelect(label) }
                        .padding(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        icon,
                        null,
                        tint = when(label) {
                            "Shayari" -> Color(0xFFE91E63)
                            "Jokes" -> Color(0xFFFF9800)
                            "Location" -> Color(0xFF4CAF50)
                            "GIF" -> Color(0xFF2196F3)
                            else -> textColor.copy(0.7f)
                        },
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        label,
                        fontSize = 10.sp,
                        color = textColor.copy(0.8f),
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        HorizontalDivider(color = textColor.copy(0.1f), modifier = Modifier.padding(horizontal = 4.dp))
        
        Text(
            "Change Keyboard Layout",
            color = textColor.copy(0.5f),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 8.dp)
        )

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
                        .height(50.dp) // Slightly shorter to fit everything
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSelected) GboardTeal.copy(0.12f) else textColor.copy(0.04f))
                        .border(1.dp, if (isSelected) GboardTeal else Color.Transparent, RoundedCornerShape(10.dp))
                        .clickable { onLayoutSelect(layout) },
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (layout.contains("Handwriting")) "\u0905" else if(layout.contains("abc")) "a b c" else layout,
                            color = if (isSelected) GboardTeal else textColor,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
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
fun ShayariKeyboard(onShayariClick: (String) -> Unit, onBack: () -> Unit, textColor: Color, viewModel: ShayariViewModel) {
    val shayariData = mapOf(
        "Love" to listOf(
            "नसीब में कुछ रिश्ते अजब होते है,\nजो दिल को छू ले वो लोग भी गजब होते है।",
            "हजारों राहें बदलती है पर मन्जिल एक ही होती है,\nदिल बदलता है पर प्यार एक ही होता है।",
            "मेरे दिल की धड़कन तुम हो, मेरी हर सांस में बसी तुम हो।",
            "तुम हँसो तो खुशी मुझे होती है, तुम रूठो तो आँखें मेरी रोती हैं।",
            "मोहब्बत तो सिर्फ एक एहसास है, जिससे मिल जाए वो खास है।"
        ),
        "Sad" to listOf(
            "ख्वाहिशें भला पूरी कहाँ होती है,\nफिर भी हम उम्मीदें कहाँ छोड़ते है।",
            "कहाँ मिलता है कोई समझने वाला,\nजो भी मिलता है समझा के चला जाता है।",
            "वो छोड़ गए हमें उस मोड़ पर, जहाँ से कोई रास्ता नहीं जाता।",
            "दर्द की भी अपनी एक अदा है, ये सहने वालों पर फिदा है।",
            "अकेले रहना सीख लिया मैंने, क्योंकि यहाँ कोई किसी का नहीं होता।"
        ),
        "Attitude" to listOf(
            "हम अपना अंदाज नहीं बदलते,\nक्योंकि हमारी शख्सियत ही हमारी पहचान है।",
            "शेर के पाँव में अगर कांटा चुभ जाए,\nतो इसका मतलब ये नहीं कि अब कुत्ते राज करेंगे।",
            "हम थोड़े चुप क्या हुए, लोगों ने तो हमें बेसहारा समझ लिया।",
            "नाम बनाओ ऐसा कि दुनिया याद रखे,\nकाम करो ऐसा कि इतिहास बन जाए।"
        ),
        "Dosti" to listOf(
            "जिन्दगी का सफर यूँ ही कट जायेगा,\nकोई अपना सा मिल जाये तो गम भी बट जायेगा।",
            "दोस्ती वो नहीं जो जान देती है,\nदोस्ती वो है जो मुस्कान देती है।",
            "सच्चा दोस्त वही है जो सब कुछ जानते हुए भी आपका साथ न छोड़े।",
            "मिले जो गम तुम्हें बाँट लेंगे हम,\nदोस्ती की ये वफ़ा याद रखेंगे हम।"
        ),
        "Funny" to listOf(
            "शादी वो लड्डू है जो खाए वो पछताए,\nजो न खाए वो भी पछताए।",
            "अगर नशा करना ही है तो मेहनत का करो,\nबीमारी भी कामयाबी वाली आएगी!",
            "टीचर: बताओ, शेर को हिंदी में क्या कहते हैं?\nछात्र: अपनी बीवी का पति!",
            "पप्पू: दूध का असली मालिक कौन है?\nमम्मी: गाय!\nपप्पू: नहीं, भैंस, क्योंकि गाय तो बस दूध देती है।"
        )
    )

    var selectedCategory by remember { mutableStateOf(shayariData.keys.first()) }

    Column(modifier = Modifier.fillMaxWidth().height(280.dp).padding(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack, 
                    null, 
                    tint = textColor.copy(0.6f), 
                    modifier = Modifier.size(20.dp).clickable { onBack() }
                )
                Spacer(Modifier.width(12.dp))
                Text("Shayari", color = textColor, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            }
            
            // Icon to indicate the category section
            Icon(Icons.Default.AutoStories, null, tint = Color(0xFFE91E63).copy(0.6f), modifier = Modifier.size(20.dp))
        }
        
        Spacer(Modifier.height(12.dp))

        // Category Row
        LazyRow(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(shayariData.keys.size) { index ->
                val category = shayariData.keys.elementAt(index)
                val isSelected = category == selectedCategory
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (isSelected) Color(0xFFE91E63).copy(0.15f) else textColor.copy(0.05f))
                        .clickable { selectedCategory = category }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = category,
                        color = if (isSelected) Color(0xFFE91E63) else textColor.copy(0.6f),
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }

        Spacer(Modifier.height(4.dp))

        // Shayari List
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 8.dp)
        ) {
            val hardcodedList = shayariData[selectedCategory] ?: emptyList()
            val apiList = viewModel.apiShayaris[selectedCategory] ?: emptyList()
            val combinedList = hardcodedList + apiList

            items(combinedList.size) { index ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(textColor.copy(0.04f))
                        .border(0.5.dp, textColor.copy(0.05f), RoundedCornerShape(12.dp))
                        .clickable { onShayariClick(combinedList[index]) }
                        .padding(14.dp)
                ) {
                    Text(
                        text = combinedList[index], 
                        color = textColor, 
                        fontSize = 14.sp,
                        lineHeight = 20.sp
                    )
                }
            }

            // Load More button (Except for Funny as API doesn't support it)
            if (selectedCategory != "Funny") {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFE91E63).copy(0.05f))
                            .border(1.dp, Color(0xFFE91E63).copy(0.1f), RoundedCornerShape(12.dp))
                            .clickable(enabled = !viewModel.isLoading) { 
                                viewModel.fetchMore(selectedCategory) 
                            }
                            .padding(12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (viewModel.isLoading) "Fetching more..." else "✨ Fetch More $selectedCategory Shayari",
                            color = Color(0xFFE91E63),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun JokesKeyboard(onJokeClick: (String) -> Unit, onBack: () -> Unit, textColor: Color, viewModel: JokesViewModel) {
    val jokesData = mapOf(
        "Teacher-Student" to listOf(
            "टीचर: बताओ, सबसे ज्यादा नशा किसमें होता है?\nछात्र: किताबों में!\nटीचर: वो कैसे?\nछात्र: खोलते ही नींद आ जाती है!",
            "टीचर: संजू, यमुना नदी कहां बहती है?\nसंजू: जमीन पर मैम!\nटीचर: नक्शे में बताओ कहां बहती है?\nसंजू: नक्शे में कैसे बह सकती है मैम, नक्शा गीला नहीं हो जाएगा!"
        ),
        "Pappu" to listOf(
            "पप्पू: मम्मी, क्या मैं टीवी देख सकता हूँ?\nमम्मी: हाँ, लेकिन उसे ऑन मत करना!",
            "इंटरव्यूर: क्या आपको अंग्रेजी आती है?\nपप्पू: हाँ, बिल्कुल!\nइंटरव्यूर: अच्छा, तो 'Water' का मतलब बताओ।\nपप्पू: पानी!\nइंटरव्यूर: और 'Milk' का?\nपप्पू: दूध!\nइंटरव्यूर: और 'Exit' का?\nपप्पू: बाहर!"
        ),
        "Doctor" to listOf(
            "डॉक्टर: आपका वजन कितना है?\nमरीज: चश्मे के साथ 70 किलो।\nडॉक्टर: और बिना चश्मे के?\nमरीज: वो मुझे दिखता ही नहीं!",
            "मरीज: डॉक्टर साहब, इस फल को खाने से क्या होगा?\nडॉक्टर: कुछ नहीं होगा, बस इसे धोकर खाना!\nमरीज: क्यों?\nडॉक्टर: क्योंकि ये प्लास्टिक का है!"
        ),
        "Husband-Wife" to listOf(
            "पत्नी: अजी सुनते हो, शादी से पहले तो आप मुझे बहुत गिफ्ट देते थे, अब क्या हुआ?\nपति: कभी किसी ने मछली पकड़ने के बाद उसे चारा खिलाया है!",
            "पत्नी: अगर मैं खो गई तो आप क्या करोगे?\nपति: मैं अखबार में इस्तेहार दूंगा।\nपत्नी: क्या लिखोगे?\nपति: जिसे मिले वो रखे!"
        )
    )

    var selectedCategory by remember { mutableStateOf(jokesData.keys.first()) }

    Column(modifier = Modifier.fillMaxWidth().height(280.dp).padding(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.AutoMirrored.Filled.ArrowBack, 
                null, 
                tint = textColor, 
                modifier = Modifier.size(20.dp).clickable { onBack() }
            )
            Spacer(Modifier.width(12.dp))
            Text("Jokes", color = textColor, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        }
        
        Spacer(Modifier.height(12.dp))

        // Category Row
        LazyRow(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(jokesData.keys.size) { index ->
                val category = jokesData.keys.elementAt(index)
                val isSelected = category == selectedCategory
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (isSelected) Color(0xFFFF9800).copy(0.15f) else textColor.copy(0.05f))
                        .clickable { selectedCategory = category }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = category,
                        color = if (isSelected) Color(0xFFFF9800) else textColor.copy(0.6f),
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }

        Spacer(Modifier.height(4.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 8.dp)
        ) {
            val hardcodedList = jokesData[selectedCategory] ?: emptyList()
            val apiList = viewModel.apiJokes[selectedCategory] ?: emptyList()
            val combinedList = hardcodedList + apiList

            items(combinedList.size) { index ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(textColor.copy(0.04f))
                        .border(0.5.dp, textColor.copy(0.05f), RoundedCornerShape(12.dp))
                        .clickable { onJokeClick(combinedList[index]) }
                        .padding(14.dp)
                ) {
                    Text(combinedList[index], color = textColor, fontSize = 14.sp)
                }
            }

            // Fetch More button for Jokes
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFFF9800).copy(0.05f))
                        .border(1.dp, Color(0xFFFF9800).copy(0.1f), RoundedCornerShape(12.dp))
                        .clickable(enabled = !viewModel.isLoading) { 
                            viewModel.fetchMore(selectedCategory) 
                        }
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (viewModel.isLoading) "Fetching more jokes..." else "✨ Fetch More $selectedCategory Jokes",
                        color = Color(0xFFFF9800),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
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
@Suppress("UNUSED")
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
        // Header
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.size(32.dp)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = textColor.copy(0.6f), modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(8.dp))
            Text("Themes", color = textColor, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }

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
    funcKeyColor: Color,
    viewModel: ClipboardHistoryViewModel? = null
) {
    // History list from ViewModel
    val items = viewModel?.history ?: remember { mutableStateListOf<String>() }

    Column(modifier = Modifier.fillMaxWidth().height(280.dp).padding(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    null,
                    tint = textColor.copy(0.6f),
                    modifier = Modifier.size(20.dp).clickable { onBack() }
                )
                Spacer(Modifier.width(12.dp))
                Text("Clipboard History", color = textColor, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
            
            if (items.isNotEmpty()) {
                Text(
                    "Clear All", 
                    color = GboardTeal, 
                    fontSize = 12.sp, 
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { viewModel?.clearHistory() }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (items.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.AutoMirrored.Filled.Assignment, null, tint = textColor.copy(0.1f), modifier = Modifier.size(48.dp))
                    Spacer(Modifier.height(8.dp))
                    Text("Your clipboard history is empty", color = textColor.copy(0.4f), fontSize = 14.sp)
                    Text("Copied text will appear here", color = textColor.copy(0.4f), fontSize = 12.sp)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 8.dp)
            ) {
                items(items.size) { index ->
                    val text = items[index]
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(textColor.copy(0.05f))
                            .border(0.5.dp, textColor.copy(0.1f), RoundedCornerShape(12.dp))
                            .clickable { onItemClick(text) }
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = text, 
                            color = textColor, 
                            fontSize = 14.sp, 
                            maxLines = 2, 
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { viewModel?.deleteItem(text) },
                            modifier = Modifier.size(20.dp)
                        ) {
                            Icon(Icons.Default.Delete, null, tint = textColor.copy(0.3f), modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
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
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    val gifUrls = remember { mutableStateListOf<Pair<String, String>>() }
    var isLoading by remember { mutableStateOf(false) }

    LaunchedEffect(searchQuery) {
        isLoading = true
        withContext(Dispatchers.IO) {
            try {
                // Tenor API Key
                val apiKey = "LIVDSRZULELA"

                val endpoint = if (searchQuery.isEmpty())
                    "https://g.tenor.com/v1/trending?key=$apiKey&limit=25"
                else
                    "https://g.tenor.com/v1/search?q=${URLEncoder.encode(searchQuery, "UTF-8")}&key=$apiKey&limit=25"

                Log.d("GifKeyboard", "Fetching GIFs from Tenor: $endpoint")
                val response = URL(endpoint).readText()
                val json = JSONObject(response)

                if (json.has("results")) {
                    val results = json.getJSONArray("results")
                    val newGifs = mutableListOf<Pair<String, String>>()
                    for (i in 0 until results.length()) {
                        val obj = results.getJSONObject(i)
                        val media = obj.getJSONArray("media").getJSONObject(0)
                        // tinygif is perfect for keyboard previews
                        val url = media.getJSONObject("tinygif").getString("url")
                        val desc = obj.optString("content_description", "Gif")
                        newGifs.add(url to desc)
                    }
                    withContext(Dispatchers.Main) {
                        gifUrls.clear()
                        gifUrls.addAll(newGifs)
                        isLoading = false
                    }
                } else {
                    withContext(Dispatchers.Main) { isLoading = false }
                }
            } catch (e: Exception) {
                Log.e("GifKeyboard", "Error fetching Tenor GIFs", e)
                withContext(Dispatchers.Main) { isLoading = false }
            }
        }
    }
    
    var isSearching by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth().height(280.dp)) {
        // --- 1. Search Header ---
        Row(
            modifier = Modifier.fillMaxWidth().height(48.dp).padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.AutoMirrored.Filled.ArrowBack,
                null,
                tint = textColor.copy(0.6f),
                modifier = Modifier.size(20.dp).clickable { 
                    if (isSearching) isSearching = false else onBack()
                }
            )
            Spacer(modifier = Modifier.width(12.dp))
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(36.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(textColor.copy(0.05f))
                    .padding(horizontal = 12.dp)
                    .clickable { isSearching = true },
                contentAlignment = Alignment.CenterStart
            ) {
                if (searchQuery.isEmpty()) {
                    Text("Search Tenor GIFs", color = textColor.copy(0.4f), fontSize = 14.sp)
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(searchQuery, color = textColor, fontSize = 14.sp, modifier = Modifier.weight(1f))
                        Icon(Icons.Default.Close, null, tint = textColor.copy(0.5f), modifier = Modifier.size(18.dp).clickable { searchQuery = "" })
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))
            IconButton(onClick = onCreateGif) {
                Icon(Icons.Default.CameraAlt, "Create GIF", tint = GboardTeal, modifier = Modifier.size(22.dp))
            }
            Spacer(modifier = Modifier.width(4.dp))
            Text("Tenor", color = textColor.copy(0.4f), fontSize = 10.sp)
        }

        // --- 2. Results Area ---
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxSize()) {
                if (isLoading && gifUrls.isEmpty()) {
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), color = textColor.copy(0.5f), strokeWidth = 2.dp)
                    }
                } else {
                    // Display GIFs Grid
                    LazyVerticalStaggeredGrid(
                        columns = StaggeredGridCells.Fixed(2),
                        modifier = Modifier.weight(1f).padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalItemSpacing = 6.dp
                    ) {
                        items(gifUrls.size) { index ->
                            val (url, desc) = gifUrls[index]
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(textColor.copy(0.05f))
                                    .clickable { onItemClick(url.toUri(), desc) },
                                contentAlignment = Alignment.Center
                            ) {
                                AsyncImage(
                                    model = ImageRequest.Builder(context)
                                        .data(url)
                                        .crossfade(true)
                                        .build(),
                                    contentDescription = desc,
                                    imageLoader = imageLoader,
                                    contentScale = ContentScale.FillWidth,
                                    modifier = Modifier.fillMaxWidth()
                                )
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

                    // Tag row (only if not searching)
                    if (!isSearching) {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 4.dp, horizontal = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("Love", "Happy", "Sad", "Funny", "Confused", "Wow", "Bye").forEach { tag ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(textColor.copy(0.1f))
                                        .clickable { searchQuery = tag }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(tag, color = textColor, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }

            // --- 3. Typing Overlay ---
            if (isSearching) {
                Box(
                    modifier = Modifier.fillMaxSize().background(Color.Black.copy(0.05f)),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    // Match current theme for search keyboard
                    val isDark = textColor == Color.White
                    Box(modifier = Modifier.fillMaxWidth().background(if(isDark) Color(0xFF303134) else Color(0xFFDADCE0))) {
                        EnglishKeyboard(
                            onKeyPress = { searchQuery += it },
                            isShiftActive = false,
                            onShiftChange = { _, _ -> },
                            onDelete = { if(searchQuery.isNotEmpty()) searchQuery = searchQuery.substring(0, searchQuery.length-1) },
                            onSpace = { searchQuery += " " },
                            onEnter = { isSearching = false },
                            onSymbols = {},
                            onLanguageSwitch = {},
                            keyColor = if(isDark) Color(0xFF3C4043) else Color.White,
                            textColor = textColor,
                            funcKeyColor = if(isDark) Color(0xFF303134) else Color(0xFFDADCE0),
                            onFeedback = {},
                            showBorders = true
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun VoiceRow(
    voiceViewModel: VoiceViewModel,
    textColor: Color,
    onToggle: () -> Unit,
    onDelete: () -> Unit,
    onExit: () -> Unit
) {
    val context = LocalContext.current
    val googleBlue = Color(0xFF1A73E8)
    
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(280.dp)
            .background(if (textColor == Color.White) Color(0xFF1F1F1F) else Color(0xFFF1F3F4)),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onExit) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = textColor.copy(0.7f), modifier = Modifier.size(24.dp))
                }
                
                Text(
                    text = when (voiceViewModel.voiceState) {
                        STTState.LISTENING -> "Tap to pause"
                        STTState.PROCESSING -> "Processing..."
                        STTState.ERROR -> "Try again"
                        else -> "Speak now"
                    },
                    modifier = Modifier.weight(1f),
                    color = textColor.copy(0.8f),
                    fontSize = 20.sp,
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Normal
                )
                
                // Balance for the back arrow
                Spacer(modifier = Modifier.size(48.dp))
            }

            // Main Area with Mic and Side Buttons
            Row(
                modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Settings Icon
                IconButton(
                    onClick = { 
                        context.startActivity(Intent(context, SettingsActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Default.Settings, null, tint = textColor.copy(0.6f), modifier = Modifier.size(28.dp))
                }

                // Central Mic with Pulse
                Box(contentAlignment = Alignment.Center) {
                    if (voiceViewModel.voiceState == STTState.LISTENING) {
                        val infiniteTransition = rememberInfiniteTransition(label = "pulse")
                        repeat(2) { i ->
                            val scale by infiniteTransition.animateFloat(
                                initialValue = 1f,
                                targetValue = 2.0f,
                                animationSpec = infiniteRepeatable(
                                    animation = tween(1200, delayMillis = i * 600, easing = LinearOutSlowInEasing),
                                    repeatMode = RepeatMode.Restart
                                ),
                                label = "pulse_$i"
                            )
                            val alpha by infiniteTransition.animateFloat(
                                initialValue = 0.3f,
                                targetValue = 0f,
                                animationSpec = infiniteRepeatable(
                                    animation = tween(1200, delayMillis = i * 600, easing = LinearOutSlowInEasing),
                                    repeatMode = RepeatMode.Restart
                                ),
                                label = "alpha_$i"
                            )
                            Box(
                                modifier = Modifier
                                    .size(80.dp)
                                    .graphicsLayer {
                                        scaleX = scale
                                        scaleY = scale
                                        this.alpha = alpha
                                    }
                                    .background(googleBlue, CircleShape)
                            )
                        }
                    }

                    // The Blue Mic Button
                    Box(
                        modifier = Modifier
                            .size(80.dp)
                            .clip(CircleShape)
                            .background(if (voiceViewModel.voiceState == STTState.LISTENING) googleBlue else textColor.copy(0.1f))
                            .clickable { onToggle() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Mic,
                            contentDescription = null,
                            tint = if (voiceViewModel.voiceState == STTState.LISTENING) Color.White else textColor.copy(0.5f),
                            modifier = Modifier.size(40.dp)
                        )
                    }
                }

                // Delete/Backspace Icon
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Backspace, null, tint = textColor.copy(0.6f), modifier = Modifier.size(28.dp))
                }
            }
            
            // Bottom Logo/Status
            Column(
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (voiceViewModel.partialText.isNotEmpty()) {
                    Text(
                        text = voiceViewModel.partialText,
                        color = textColor.copy(0.5f),
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 40.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                }
                
                Text(
                    text = "Desh Keyboard",
                    color = textColor.copy(0.4f),
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Medium,
                    fontStyle = androidx.compose.ui.text.font.FontStyle.Normal
                )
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

