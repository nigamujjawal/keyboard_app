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
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.KeyboardReturn
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Size

import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.layout.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Brush
import com.airbnb.lottie.compose.*
import com.uj.desh.ui.activities.SettingsActivity
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import coil.compose.AsyncImage
import android.os.Build
import android.content.SharedPreferences
import androidx.core.net.toUri
import androidx.compose.ui.draw.scale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material3.IconButton
import coil.ImageLoader
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import coil.request.ImageRequest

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
    onPhoneticModeChange: (Boolean) -> Unit = {},
    previewThemeId: String? = null,
    previewThemeUri: String? = null,
    previewShowBorders: Boolean? = null,
    previewEnableRgbWave: Boolean? = null
) {


    val context = LocalContext.current
    val view = LocalView.current
    val settings = remember { KeyboardSettings(context) }
    val themeManager = remember { ThemeManager(context) }

    val currentTheme = remember(themeManager.currentTheme, previewThemeId, previewThemeUri) {
        if (previewThemeId != null) {
            themeManager.resolveTheme(previewThemeId, previewThemeUri) ?: themeManager.currentTheme
        } else {
            themeManager.currentTheme
        }
    }

    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val handwritingManager = remember { HandwritingManager().apply { initialize() } }

    val translationManager = remember { TranslationManager() }
    val voiceViewModel: VoiceViewModel = remember { VoiceViewModel() }
    val fontViewModel: FontViewModel = remember { FontViewModel() }


    var currentLayout by remember { mutableStateOf(settings.selectedLayout) }
    var selectedTheme by remember { mutableStateOf(settings.selectedTheme) }
    var themeUri by remember(settings.backgroundImageUri, previewThemeId, previewThemeUri) {
        mutableStateOf(if (previewThemeId != null) previewThemeUri else settings.backgroundImageUri)
    }
    var isShiftActive by remember { mutableStateOf(false) }
    var lastTypedKey by remember { mutableStateOf("") }
    var isCapsLock    by remember { mutableStateOf(false) }
    var lastShiftClickTime by remember { mutableLongStateOf(0L) }
    var isSymbols     by remember { mutableStateOf(false) }
    var isEmoji       by remember { mutableStateOf(false) }
    var isGridMenu    by remember { mutableStateOf(false) }
    var isNumberPad   by remember { mutableStateOf(false) }
    var showKeyBorders by remember(settings.showKeyBorders, previewThemeId, previewShowBorders) {
        mutableStateOf(if (previewThemeId != null) (previewShowBorders ?: settings.showKeyBorders) else settings.showKeyBorders)
    }
    var enableRgbWave by remember(settings.enableRgbWave, previewThemeId, previewEnableRgbWave) {
        mutableStateOf(if (previewThemeId != null) (previewEnableRgbWave ?: settings.enableRgbWave) else settings.enableRgbWave)
    }
    var heightScale by remember { mutableStateOf(settings.keyboardHeightScale) }
    var addBottomSpace by remember { mutableStateOf(settings.addBottomSpace) }
    var bottomSpaceScale by remember { mutableStateOf(settings.keyboardBottomSpaceScale) }
    var showEmojiRow by remember { mutableStateOf(settings.showEmojiRow) }
    var showNumberRow by remember { mutableStateOf(settings.showNumberRow) }
    var emojiSuggestionsEnabled by remember { mutableStateOf(settings.emojiSuggestionsEnabled) }
    var isHighContrastEnabled by remember { mutableStateOf(settings.isHighContrastModeEnabled) }
    var highContrastThemeOption by remember { mutableIntStateOf(settings.highContrastThemeOption) }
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
    val isPhoneticMode = currentLayout.contains("abc", true) || (currentLayout.contains("Ã¢â€ â€™") && currentLayout.contains("\u0939"))
    LaunchedEffect(isPhoneticMode) {
        onPhoneticModeChange(isPhoneticMode)
    }

    LaunchedEffect(translationInput, sourceLang, targetLang) {
        if (translationInput.isNotEmpty()) {
            delay(250) // Reduced debounce for real-time responsiveness
            translationResult = translationManager.translateSync(translationInput)
            // Update composing text in the target editor simultaneously
            DeshKeyboardService.instance?.currentInputConnection?.setComposingText(translationResult, 1)
        } else {
            translationResult = ""
            // Clear composing text if translation input is empty
            DeshKeyboardService.instance?.currentInputConnection?.setComposingText("", 1)
        }
    }
    LaunchedEffect(sourceLang, targetLang) {
        translationManager.setLanguages(sourceLang, targetLang) { _ ->
            // Model downloaded callback
        }
    }
    val keyPos = remember { mutableMapOf<String, Rect>() }


    val triggerFeedback = { key: String ->
        if (settings.vibrateOnKey) {
            try {
                val vibrator = context.getSystemService(android.content.Context.VIBRATOR_SERVICE) as? android.os.Vibrator
                if (vibrator != null && vibrator.hasVibrator()) {
                    val duration = settings.keypressVibrationDuration.toLong()
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                        vibrator.vibrate(android.os.VibrationEffect.createOneShot(duration, android.os.VibrationEffect.DEFAULT_AMPLITUDE))
                    } else {
                        @Suppress("DEPRECATION")
                        vibrator.vibrate(duration)
                    }
                } else {
                    view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                }
            } catch (e: Exception) {
                view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            }
        }
        if (settings.soundOnKey) {
            val sound = when(key) {
                " " -> AudioManager.FX_KEYPRESS_SPACEBAR
                "DEL" -> AudioManager.FX_KEYPRESS_DELETE
                "ENTER" -> AudioManager.FX_KEYPRESS_RETURN
                else -> AudioManager.FX_KEYPRESS_STANDARD
            }
            audioManager.playSoundEffect(sound, settings.keypressSoundVolume)
        }
    }
    val cycleLayout = {
        val next = when {
            currentLayout.contains("abc", true) -> "English"
            currentLayout.contains("\u0905\u0915\u094D\u0937\u0930", true) -> "abc \u2192 \u0939\u093F\u0902\u0926\u0940"
            else -> "\u0905\u0915\u094D\u0937\u0930"
        }
        settings.selectedLayout = next; currentLayout = next
    }
    DisposableEffect(Unit) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { p: android.content.SharedPreferences?, key: String? ->
            if (key == "selected_layout") currentLayout = p?.getString(key, "English") ?: "English"
            if (key == "selected_theme") selectedTheme = p?.getString(key, "Light") ?: "Light"
            if (key == "background_image_uri") themeUri = p?.getString(key, null)
            if (key == "show_key_borders") showKeyBorders = p?.getBoolean(key, true) ?: true
            if (key == "enable_rgb_wave") enableRgbWave = p?.getBoolean(key, true) ?: true
            if (key == "keyboard_height_scale") heightScale = p?.getFloat(key, 1.0f) ?: 1.0f
            if (key == "add_bottom_space") addBottomSpace = p?.getBoolean(key, false) ?: false
            if (key == "keyboard_bottom_space_scale") bottomSpaceScale = p?.getFloat(key, 1.0f) ?: 1.0f
            if (key == "show_emoji_row") showEmojiRow = p?.getBoolean(key, true) ?: true
            if (key == "show_number_row") showNumberRow = p?.getBoolean(key, true) ?: true
            if (key == "emoji_suggestions_enabled") emojiSuggestionsEnabled = p?.getBoolean(key, false) ?: false
            if (key == "high_contrast_mode_enabled") isHighContrastEnabled = p?.getBoolean(key, false) ?: false
            if (key == "high_contrast_theme_option") highContrastThemeOption = p?.getInt(key, 1) ?: 1
        }
        val p = context.getSharedPreferences("keyboard_settings", Context.MODE_PRIVATE)
        p.registerOnSharedPreferenceChangeListener(listener)
        onDispose { p.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    val isDark = currentTheme.id.contains("dark", true) || currentTheme.id.contains("neon", true)

    val themeBgColor = if (isHighContrastEnabled) {
        Color(0xFF12131A)
    } else {
        currentTheme.colors.mainBg.toComposeColor()
    }

    val themeKeyColor = if (isHighContrastEnabled) {
        Color(0xFF2D303D)
    } else {
        currentTheme.colors.keyBg.toComposeColor()
    }

    val themeFuncKeyColor = if (isHighContrastEnabled) {
        if (highContrastThemeOption == 0) Color(0xFFFFD54F) else Color(0xFF00E5FF)
    } else {
        currentTheme.colors.funcKeyBg.toComposeColor()
    }

    val textColor = if (isHighContrastEnabled) {
        Color.White
    } else {
        currentTheme.colors.keyText.toComposeColor()
    }

    val themeFuncKeyTextColor = if (isHighContrastEnabled) {
        Color.Black
    } else {
        textColor
    }

    val activeRipples = remember { mutableStateListOf<RippleData>() }
    val coroutineScope = rememberCoroutineScope()

    Box(modifier = Modifier.fillMaxWidth().background(themeBgColor).pointerInput(enableRgbWave) {
        if (!enableRgbWave) return@pointerInput
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val downChanges = event.changes.filter { it.pressed && !it.previousPressed }
                for (change in downChanges) {
                    val offset = change.position
                    val rgbThemes = listOf("rgb_mechanical", "cyberpunk", "aurora", "quantum_flux", "holographic_prism", "synthwave", "electric_storm", "bio_organic", "lava_inferno", "ice_crystal", "black_hole", "neural_network", "liquid_metal", "matrix", "galaxy")
                    val isRGB = currentTheme.id in rgbThemes
                    val rippleColor = if (isRGB) Color.Transparent else (currentTheme.effects?.glowColor?.toComposeColor() ?: currentTheme.colors.accentColor.toComposeColor())

                    val ripple = RippleData(offset, rippleColor, isRGB)
                    activeRipples.add(ripple)
                    coroutineScope.launch {
                        ripple.progress.animateTo(
                            targetValue = 1f,
                            animationSpec = tween(durationMillis = 800, easing = FastOutSlowInEasing)
                        )
                        activeRipples.remove(ripple)
                    }
                }
            }
        }
    }) {
        if (themeUri != null) {
            AsyncImage(
                model = themeUri,
                contentDescription = null,
                modifier = Modifier.matchParentSize(),
                contentScale = ContentScale.Crop,
                alpha = 0.8f
            )
        }
        val columnModifier = Modifier.fillMaxWidth().then(
            if (themeUri != null) Modifier.background(Color.Transparent)
            else if (currentTheme.background?.isGradient == true) {
                val colors = currentTheme.background.gradientColors?.map { it.toComposeColor() } ?: listOf(themeBgColor, themeBgColor)
                val infiniteTransition = rememberInfiniteTransition(label = "bg_gradient")
                val offset by infiniteTransition.animateFloat(
                    initialValue = 0f,
                    targetValue = 1000f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(8000, easing = LinearEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "bg_offset"
                )
                Modifier.background(
                    Brush.linearGradient(
                        colors = colors,
                        start = Offset(0f, offset),
                        end = Offset(1000f, 1000f - offset)
                    )
                )
            }
            else Modifier.background(themeBgColor)
        )
        // ✅ Provide heightScale once here — every GboardKey/GboardFuncKey anywhere in the
        // tree reads LocalKeyHeight.current instead of registering their own SharedPrefs listener.
        // This replaces ~30 individual listeners with a single source of truth.
        CompositionLocalProvider(LocalKeyHeight provides remember(heightScale) { (44 * heightScale).dp }) {
            Column(modifier = columnModifier, verticalArrangement = Arrangement.spacedBy(0.dp)) {
                val safeOnKeyPress = { text: String ->
                    if (isTextStickerActive) {
                        // Route text to sticker preview instead of input field
                        textStickerViewModel.inputText += text
                    } else {
                        onKeyPress(text)
                    }
                    // Track last typed key for auto-capitalize after sentence-ending punctuation
                    lastTypedKey = text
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
                    isVoiceActive = activeFeature == "Voice" && voiceViewModel.voiceState == STTState.LISTENING,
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
                    },
                    themeBgColor = if (themeUri != null || currentTheme.background?.isGradient == true) Color.Transparent else themeBgColor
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
                    if (showEmojiRow) {
                        QuickEmojiRow(textColor, onKeyPress, onMoreEmoji = {
                            isEmoji = true; isSymbols = false; isGridMenu = false; isNumberPad = false; activeFeature = "Main"
                        })
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                    if (showNumberRow) {
                        NumberRow(
                            textColor = textColor,
                            keyColor = themeKeyColor,
                            onKeyPress = onKeyPress,
                            onFeedback = triggerFeedback,
                            showBorders = showKeyBorders,
                            fontViewModel = fontViewModel
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                }

                val currentLayoutHeight = remember(currentLayout, heightScale) {
                    if (currentLayout.contains("\u0905\u0915\u094D\u0937\u0930", true)) {
                        (264 * heightScale + 30).dp
                    } else if (currentLayout.contains("Handwriting", true)) {
                        (280 * heightScale).dp
                    } else {
                        (176 * heightScale + 18).dp
                    }
                }

                val stableKeyboardBodyHeight = remember(currentLayoutHeight, showEmojiRow, showNumberRow, heightScale) {
                    var height = currentLayoutHeight
                    if (showEmojiRow) {
                        height += 50.dp
                    }
                    if (showNumberRow) {
                        height += (44 * heightScale + 4).dp
                    }
                    height
                }

                val isRowsVisible = activeFeature == "Main" && !isGridMenu && !isNumberPad && !isEmoji && !isSymbols
                val isToolActive = (activeFeature != "Main" && activeFeature != "TextStickers") || isGridMenu || isEmoji
                val boxHeight = if (isToolActive) {
                    (280 * heightScale).dp
                } else {
                    if (isRowsVisible) currentLayoutHeight else stableKeyboardBodyHeight
                }
                val pseudoHeightScale = remember(boxHeight) { boxHeight.value / 280f }

                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .height(boxHeight)
                ) {
                    val boxCoords = remember { mutableStateOf<LayoutCoordinates?>(null) }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .onGloballyPositioned { boxCoords.value = it }
                    ) {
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
                                ).using(SizeTransform(clip = true))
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
                                    onClose = {
                                        DeshKeyboardService.instance?.currentInputConnection?.finishComposingText()
                                        activeFeature = "Main"
                                    },
                                    onInsert = {
                                        DeshKeyboardService.instance?.currentInputConnection?.finishComposingText()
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
                                        } else if (k == "CLEAR") {
                                            translationInput = ""
                                        } else {
                                            translationInput += k
                                        }
                                    },
                                    heightScale = heightScale,
                                    keyColor = themeKeyColor,
                                    funcKeyColor = themeFuncKeyColor,
                                    showBorders = showKeyBorders,
                                    onFeedback = triggerFeedback,
                                    onNavigateFeature = { feature ->
                                        isGridMenu = false
                                        isEmoji = false
                                        isSymbols = false
                                        isNumberPad = false
                                        if (feature == "Grid") {
                                            isGridMenu = true
                                            activeFeature = "Main"
                                        } else if (feature == "Emoji") {
                                            isEmoji = true
                                            activeFeature = "Main"
                                        } else if (feature == "Voice") {
                                            activeFeature = "Voice"
                                            voiceViewModel.isVoiceVisible = true
                                            onMicClick()
                                        } else {
                                            activeFeature = feature
                                        }
                                    },
                                    keyboardHeight = boxHeight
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
                                    funcKeyColor = themeFuncKeyColor,
                                    heightScale = pseudoHeightScale
                                )
                                "TextStickers" -> {
                                    when (currentLayout) {
                                        "\u0905\u0915\u094D\u0937\u0930" -> AksharKeyboard({ txt -> safeOnKeyPress(fontViewModel.applyFont(txt)) }, stickerAwareDelete, stickerAwareSpace, stickerAwareEnter, { isSymbols = true; isEmoji = false }, cycleLayout, themeKeyColor, textColor, themeFuncKeyColor, triggerFeedback, { isEmoji = true; isSymbols = false }, showBorders = showKeyBorders, fontViewModel = fontViewModel, funcKeyTextColor = themeFuncKeyTextColor)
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
                                            fontViewModel = fontViewModel,
                                            funcKeyTextColor = themeFuncKeyTextColor,
                                            currentLayout = currentLayout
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
                                    currentLayout = currentLayout,
                                    heightScale = pseudoHeightScale,
                                    themeBgColor = themeBgColor,
                                    themeKeyColor = themeKeyColor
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
                                    },
                                    heightScale = pseudoHeightScale
                                )
                                "NumberPad" -> NumberPadKeyboard(
                                    onKeyPress = onKeyPress,
                                    onDelete = stickerAwareDelete,
                                    onEnter = stickerAwareEnter,
                                    onABC = { isNumberPad = false },
                                    textColor = textColor,
                                    keyColor = themeKeyColor,
                                    funcKeyColor = themeFuncKeyColor,
                                    onFeedback = { triggerFeedback("") },
                                    showBorders = showKeyBorders,
                                    heightScale = pseudoHeightScale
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
                                    onCreateGif = onCreateGifClick,
                                    heightScale = pseudoHeightScale
                                )
                                "ThemePicker" -> ThemePickerKeyboard(
                                    themeManager = themeManager,
                                    onBack = { activeFeature = "Main" },
                                    onSettings = { context.startActivity(Intent(context, SettingsActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) },
                                    textColor = textColor,
                                    currentThemeId = currentTheme.id,
                                    heightScale = pseudoHeightScale
                                )
                                "Clipboard" -> ClipboardKeyboard(
                                    textColor = textColor,
                                    onItemClick = { safeOnKeyPress(it); activeFeature = "Main" },
                                    onBack = { activeFeature = "Main" },
                                    context = context,
                                    funcKeyColor = themeFuncKeyColor,
                                    viewModel = clipboardHistoryViewModel,
                                    heightScale = pseudoHeightScale,
                                    keyboardHeight = boxHeight
                                )
                                "Emoji" -> EmojiKeyboard(
                                    onEmojiPress = safeOnKeyPress,
                                    onDelete = stickerAwareDelete,
                                    onBack = { isEmoji = false },
                                    funcKeyColor = themeFuncKeyColor,
                                    textColor = textColor,
                                    onFeedback = triggerFeedback,
                                    fontViewModel = fontViewModel,
                                    recentViewModel = recentEmojiViewModel,
                                    heightScale = pseudoHeightScale
                                )
                                "Shayari" -> ShayariKeyboard(
                                    onShayariClick = { safeOnKeyPress(it); activeFeature = "Main" },
                                    onBack = { activeFeature = "Main" },
                                    textColor = textColor,
                                    viewModel = shayariViewModel,
                                    heightScale = pseudoHeightScale
                                )
                                "Jokes" -> JokesKeyboard(
                                    onJokeClick = { safeOnKeyPress(it); activeFeature = "Main" },
                                    onBack = { activeFeature = "Main" },
                                    textColor = textColor,
                                    viewModel = jokesViewModel,
                                    heightScale = pseudoHeightScale
                                )
                                "Symbols" -> SymbolsKeyboard(safeOnKeyPress, stickerAwareDelete, stickerAwareSpace, { isSymbols = false }, themeKeyColor, textColor, themeFuncKeyColor, triggerFeedback, showBorders = showKeyBorders)
                                else -> {
                                    when {
                                        state.contains("Handwriting", true) -> HandwritingKeyboard(
                                            onDelete = stickerAwareDelete,
                                            onSpace = stickerAwareSpace,
                                            onEnter = stickerAwareEnter,
                                            onABC = { settings.selectedLayout = "English"; currentLayout = "English" },
                                            manager = handwritingManager,
                                            onResult = { txt -> safeOnKeyPress(fontViewModel.applyFont(txt)) },
                                            themeKeyColor = themeKeyColor,
                                            textColor = textColor,
                                            themeFuncKeyColor = themeFuncKeyColor,
                                            onFeedback = { triggerFeedback("") },
                                            fontViewModel = fontViewModel,
                                            heightScale = pseudoHeightScale
                                        )
                                        state.contains("\u0905\u0915\u094D\u0937\u0930", true) -> AksharKeyboard({ txt -> safeOnKeyPress(fontViewModel.applyFont(txt)) }, stickerAwareDelete, stickerAwareSpace, stickerAwareEnter, { isSymbols = true; isEmoji = false }, cycleLayout, themeKeyColor, textColor, themeFuncKeyColor, { k -> triggerFeedback(k) }, { isEmoji = true; isSymbols = false }, showBorders = showKeyBorders, fontViewModel = fontViewModel, funcKeyTextColor = themeFuncKeyTextColor)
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
                                            onEmoji = { isEmoji = true; isSymbols = false },
                                            showBorders = showKeyBorders,
                                            fontViewModel = fontViewModel,
                                            glowColor = currentTheme.effects?.glowColor?.toComposeColor(),
                                            lottieAsset = currentTheme.effects?.lottieAsset,
                                            funcKeyTextColor = themeFuncKeyTextColor,
                                            currentLayout = currentLayout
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
                                            onEmoji = { isEmoji = true; isSymbols = false },
                                            showBorders = showKeyBorders,
                                            fontViewModel = fontViewModel,
                                            glowColor = currentTheme.effects?.glowColor?.toComposeColor(),
                                            lottieAsset = currentTheme.effects?.lottieAsset,
                                            funcKeyTextColor = themeFuncKeyTextColor,
                                            currentLayout = currentLayout
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                if (addBottomSpace) {
                    Spacer(modifier = Modifier.height((16 * bottomSpaceScale).dp))
                }
                // This spacer correctly handles the navigation bar gap without double-padding the features
                Spacer(Modifier.navigationBarsPadding())
            }
        } // end CompositionLocalProvider

        // Full-keyboard Ripple / RGB Wave Overlay
        if (enableRgbWave && activeRipples.isNotEmpty()) {
            Canvas(modifier = Modifier.matchParentSize()) {
                activeRipples.forEach { ripple ->
                    val maxRadius = size.width * 1.5f // Expand beyond screen
                    val radius = maxRadius * ripple.progress.value
                    val baseAlpha = 1f - ripple.progress.value

                    val brush = if (ripple.isRGB) {
                        val c1 = currentTheme.colors.accentColor.toComposeColor()
                        val c2 = currentTheme.effects?.glowColor?.toComposeColor() ?: c1
                        Brush.radialGradient(
                            colors = listOf(
                                c1.copy(alpha = baseAlpha * 0.4f),
                                c2.copy(alpha = baseAlpha * 0.4f),
                                Color.Transparent
                            ),
                            center = ripple.offset,
                            radius = radius.coerceAtLeast(1f)
                        )
                    } else {
                        Brush.radialGradient(
                            colors = listOf(
                                ripple.color.copy(alpha = baseAlpha * 0.6f),
                                ripple.color.copy(alpha = baseAlpha * 0.3f),
                                Color.Transparent
                            ),
                            center = ripple.offset,
                            radius = radius.coerceAtLeast(1f)
                        )
                    }
                    drawCircle(
                        brush = brush,
                        radius = radius,
                        center = ripple.offset
                    )
                }
            }
        }
    }
}