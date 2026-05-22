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
import androidx.compose.material.icons.automirrored.filled.CompareArrows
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection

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
import org.json.JSONObject
import java.net.URL
import java.net.URLEncoder
import coil.compose.AsyncImage
import java.io.File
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

class RippleData(val offset: Offset, val color: Color, val isRGB: Boolean) {
    val progress = Animatable(0f)
}

data class GlidePoint(val x: Float, val y: Float, val timestamp: Long)

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun DeshKeyboardUIScreen(
    onKeyPress: (String) -> Unit,
    onDelete: () -> Unit,
    onSpace: () -> Unit,
    onEnter: () -> Unit,
    suggestions: List<String> = emptyList(),
    onSuggestionClick: (String) -> Unit = {},
    onGlide: (String) -> Unit = {},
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
    val isPhoneticMode = currentLayout.contains("abc", true) || (currentLayout.contains("→") && currentLayout.contains("\u0939"))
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
    val glidePath = remember { mutableStateListOf<GlidePoint>() }
    val keyPos = remember { mutableMapOf<String, Rect>() }
    val swipedChars = remember { mutableStateListOf<String>() }
    var glideTotalDist by remember { mutableFloatStateOf(0f) }
    var lastGlideCommitTime by remember { mutableLongStateOf(0L) }
    
    // Periodically prune older points from the active glide path to create a fading trail
    LaunchedEffect(glidePath.isNotEmpty()) {
        if (glidePath.isNotEmpty()) {
            while (true) {
                val now = System.currentTimeMillis()
                glidePath.removeAll { now - it.timestamp > 350 }
                if (glidePath.isEmpty()) break
                delay(16)
            }
        }
    }

    // Performance: Optimize Glide Typing by limiting point frequency
    val glideSensitivity = 10f // px
    fun addGlidePoint(offset: Offset) {
        val now = System.currentTimeMillis()
        if (glidePath.isEmpty()) {
            glidePath.add(GlidePoint(offset.x, offset.y, now))
        } else {
            val last = glidePath.last()
            val dist = (offset.x - last.x) * (offset.x - last.x) + (offset.y - last.y) * (offset.y - last.y)
            if (dist > glideSensitivity * glideSensitivity) {
                glidePath.add(GlidePoint(offset.x, offset.y, now))
            }
        }
    }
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
            currentLayout.contains("abc", true) -> "\u0905\u0915\u094D\u0937\u0930"
            currentLayout.contains("\u0905\u0915\u094D\u0937\u0930", true) -> "English"
            else -> "abc \u2192 \u0939\u093F\u0902\u0926\u0940" 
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
        Column(modifier = columnModifier, verticalArrangement = Arrangement.spacedBy(0.dp)) {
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
                        
                        val lastPos = if (glidePath.isNotEmpty()) {
                            val gp = glidePath.last()
                            Offset(gp.x, gp.y)
                        } else {
                            pos
                        }
                        
                        addGlidePoint(pos)
                        
                        // Track total movement to filter out jitter taps
                        glideTotalDist += dragAmount.getDistance()
                        
                        if (glideTotalDist > 40f) {
                            // Interpolate intermediate coordinates between successive samples to prevent key skipping at high drag speeds
                            val steps = 5
                            for (step in 0..steps) {
                                val t = step.toFloat() / steps.toFloat()
                                val interpX = lastPos.x + (pos.x - lastPos.x) * t
                                val interpY = lastPos.y + (pos.y - lastPos.y) * t
                                val interpPos = Offset(interpX, interpY)
                                
                                keyPos.forEach { (txt, rect) ->
                                    if (rect.contains(interpPos)) {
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
                            onGlide(rawSwipe)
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
                                        funcKeyTextColor = themeFuncKeyTextColor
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
                                heightScale = heightScale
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
                                heightScale = heightScale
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
                                onCreateGif = onCreateGifClick,
                                heightScale = heightScale
                            )
                            "ThemePicker" -> ThemePickerKeyboard(
                                themeManager = themeManager,
                                onBack = { activeFeature = "Main" },
                                onSettings = { context.startActivity(Intent(context, SettingsActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) },
                                textColor = textColor,
                                currentThemeId = currentTheme.id,
                                heightScale = heightScale
                            )
                            "Clipboard" -> ClipboardKeyboard(
                                textColor = textColor,
                                onItemClick = { safeOnKeyPress(it); activeFeature = "Main" },
                                onBack = { activeFeature = "Main" },
                                context = context,
                                funcKeyColor = themeFuncKeyColor,
                                viewModel = clipboardHistoryViewModel,
                                heightScale = heightScale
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
                                heightScale = heightScale
                            )
                            "Shayari" -> ShayariKeyboard(
                                onShayariClick = { safeOnKeyPress(it); activeFeature = "Main" },
                                onBack = { activeFeature = "Main" },
                                textColor = textColor,
                                viewModel = shayariViewModel,
                                heightScale = heightScale
                            )
                            "Jokes" -> JokesKeyboard(
                                onJokeClick = { safeOnKeyPress(it); activeFeature = "Main" },
                                onBack = { activeFeature = "Main" },
                                textColor = textColor,
                                viewModel = jokesViewModel,
                                heightScale = heightScale
                            )
                            "Symbols" -> SymbolsKeyboard(safeOnKeyPress, stickerAwareDelete, stickerAwareSpace, { isSymbols = false }, themeKeyColor, textColor, themeFuncKeyColor, triggerFeedback, showBorders = showKeyBorders)
                            else -> {
                                when {
                                    state.contains("Handwriting", true) -> HandwritingKeyboard(stickerAwareDelete, stickerAwareSpace, stickerAwareEnter, { settings.selectedLayout = "English"; currentLayout = "English" }, handwritingManager, { txt -> safeOnKeyPress(fontViewModel.applyFont(txt)) }, themeKeyColor, textColor, themeFuncKeyColor, { triggerFeedback("") }, fontViewModel = fontViewModel)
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
                                        isGlideActive = glidePath.isNotEmpty(),
                                        onEmoji = { isEmoji = true; isSymbols = false },
                                        showBorders = showKeyBorders,
                                        fontViewModel = fontViewModel,
                                        glowColor = currentTheme.effects?.glowColor?.toComposeColor(),
                                        lottieAsset = currentTheme.effects?.lottieAsset,
                                        funcKeyTextColor = themeFuncKeyTextColor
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
                                        fontViewModel = fontViewModel,
                                        glowColor = currentTheme.effects?.glowColor?.toComposeColor(),
                                        lottieAsset = currentTheme.effects?.lottieAsset,
                                        funcKeyTextColor = themeFuncKeyTextColor
                                    )
                                }
                            }
                        }
                    }
                }
                if (glidePath.size > 1) {
                    val now = remember { mutableLongStateOf(System.currentTimeMillis()) }
                    LaunchedEffect(glidePath.size) {
                        while (glidePath.isNotEmpty()) {
                            now.longValue = System.currentTimeMillis()
                            delay(16)
                        }
                    }
                    Canvas(modifier = Modifier.matchParentSize().drawWithCache {
                        onDrawBehind {
                            if (glidePath.size > 1) {
                                val curTime = now.longValue
                                for (i in 0 until glidePath.size - 1) {
                                    val p1 = glidePath[i]
                                    val p2 = glidePath[i + 1]
                                    val age1 = curTime - p1.timestamp
                                    val age2 = curTime - p2.timestamp
                                    
                                    val ratio1 = (1f - age1.toFloat() / 350f).coerceIn(0f, 1f)
                                    val ratio2 = (1f - age2.toFloat() / 350f).coerceIn(0f, 1f)
                                    val avgRatio = (ratio1 + ratio2) / 2f
                                    
                                    if (avgRatio > 0.05f) {
                                        // Outer glowing trail
                                        drawLine(
                                            color = GboardTeal.copy(alpha = 0.35f * avgRatio),
                                            start = Offset(p1.x, p1.y),
                                            end = Offset(p2.x, p2.y),
                                            strokeWidth = 12.dp.toPx() * avgRatio,
                                            cap = StrokeCap.Round
                                        )
                                        // Inner sharp trail
                                        drawLine(
                                            color = GboardTeal.copy(alpha = 0.9f * avgRatio),
                                            start = Offset(p1.x, p1.y),
                                            end = Offset(p2.x, p2.y),
                                            strokeWidth = 4.dp.toPx() * avgRatio,
                                            cap = StrokeCap.Round
                                        )
                                    }
                                }
                            }
                        }
                    }) {
                        // Logic moved to drawWithCache for better performance
                    }
                }
            }
            if (addBottomSpace) {
                Spacer(modifier = Modifier.height((16 * bottomSpaceScale).dp))
            }
            // This spacer correctly handles the navigation bar gap without double-padding the features
            Spacer(Modifier.navigationBarsPadding())
        }
        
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
    themeBgColor: Color = Color.Transparent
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
fun EnglishKeyboard(onKeyPress: (String) -> Unit, isShiftActive: Boolean, onShiftChange: (Boolean, Boolean) -> Unit, onDelete: () -> Unit, onSpace: () -> Unit, onEnter: () -> Unit, onSymbols: () -> Unit, onLanguageSwitch: () -> Unit, keyColor: Color, textColor: Color, funcKeyColor: Color, onFeedback: (String) -> Unit, onPos: ((String, LayoutCoordinates) -> Unit)? = null, isGlideActive: Boolean = false, onEmoji: () -> Unit = {}, isCapsLock: Boolean = false, showBorders: Boolean = true, fontViewModel: FontViewModel = remember { FontViewModel() }, glowColor: Color? = null, lottieAsset: String? = null, funcKeyTextColor: Color = textColor) {
    val r1 = listOf("q","w","e","r","t","y","u","i","o","p"); val h1 = listOf("1","2","3","4","5","6","7","8","9","0"); val r2 = listOf("a","s","d","f","g","h","j","k","l"); val r3 = listOf("z","x","c","v","b","n","m")
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { r1.forEachIndexed { i, k -> 
            val label = if(isShiftActive) k.uppercase() else k
            GboardKey(
                text = fontViewModel.applyFont(label),
                hint = h1[i],
                modifier = Modifier.weight(1f),
                onClick = { onKeyPress(label); if(isShiftActive && !isCapsLock) onShiftChange(false, false) },
                bgColor = keyColor,
                textColor = textColor,
                onFeedback = { onFeedback(label) },
                onPos = onPos,
                isGlideActive = isGlideActive,
                showBorders = showBorders,
                glowColor = glowColor,
                onLongClick = {
                    onKeyPress(h1[i])
                    onFeedback(h1[i])
                }
            ) 
        } }
        Row(modifier = Modifier.padding(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) { r2.forEach { k -> 
            val label = if(isShiftActive) k.uppercase() else k
            GboardKey(fontViewModel.applyFont(label), "", Modifier.weight(1f), { onKeyPress(label); if(isShiftActive && !isCapsLock) onShiftChange(false, false) }, keyColor, textColor, onFeedback, onPos, isGlideActive, showBorders = showBorders, glowColor = glowColor) 
        } }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            // Updated Shift Key with Triple-State Support (Gboard Style)
            val shiftColor = if (isShiftActive || isCapsLock) GboardTeal else funcKeyColor
            
            GboardFuncKey(
                modifier = Modifier.weight(1.3f), 
                onClick = { onFeedback("SHIFT"); onShiftChange(!isShiftActive, true) }, 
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
                    tint = if (isShiftActive || isCapsLock) Color.White else funcKeyTextColor.copy(alpha = 0.7f), 
                    modifier = Modifier.size(22.dp)
                ) 
            }
            
            r3.forEach { k -> 
                val label = if(isShiftActive) k.uppercase() else k
                GboardKey(fontViewModel.applyFont(label), "", Modifier.weight(1f), { onKeyPress(label); if(isShiftActive && !isCapsLock) onShiftChange(false, false) }, keyColor, textColor, { onFeedback(label) }, onPos, isGlideActive, showBorders = showBorders, glowColor = glowColor) 
            }
            GboardFuncKey(Modifier.weight(1.3f), { onFeedback("DEL"); onDelete() }, funcKeyColor, true, showBorders = showBorders) { Icon(Icons.AutoMirrored.Filled.Backspace, null, tint = funcKeyTextColor, modifier = Modifier.size(20.dp)) }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            GboardFuncKey(Modifier.weight(1.4f), onSymbols, funcKeyColor, showBorders = showBorders) { Text(fontViewModel.applyFont("?123"), fontSize = 14.sp, color = funcKeyTextColor) }
            GboardFuncKey(Modifier.weight(1f), onEmoji, funcKeyColor, showBorders = showBorders) { Icon(Icons.Default.EmojiEmotions, null, tint = funcKeyTextColor.copy(0.7f), modifier = Modifier.size(20.dp)) }
            GboardKey("\u0905", "", Modifier.weight(1.2f), { onFeedback("LANG"); onLanguageSwitch() }, funcKeyColor, funcKeyTextColor, { onFeedback("LANG") }, null, isGlideActive, showBorders = showBorders, glowColor = glowColor, isFuncKey = true)
            GboardKey("", fontViewModel.applyFont("space"), Modifier.weight(4f), { onSpace() }, keyColor, textColor, { onFeedback(" ") }, null, isGlideActive, showBorders = showBorders, glowColor = glowColor)
            GboardKey(fontViewModel.applyFont("."), "", Modifier.weight(1f), { onKeyPress(".") }, funcKeyColor, funcKeyTextColor, { onFeedback(".") }, null, isGlideActive, showBorders = showBorders, glowColor = glowColor, isFuncKey = true)
            GboardFuncKey(Modifier.weight(1.6f), { onFeedback("ENTER"); onEnter() }, GboardTeal, showBorders = showBorders) { Icon(Icons.AutoMirrored.Filled.KeyboardReturn, null, tint = Color.White, modifier = Modifier.size(20.dp)) }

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
    onFeedback: (String) -> Unit,
    onPos: ((String, LayoutCoordinates) -> Unit)? = null,
    isGlideActive: Boolean = false,
    onEmoji: () -> Unit = {},
    isCapsLock: Boolean = false,
    showBorders: Boolean = true,
    fontViewModel: FontViewModel = remember { FontViewModel() },
    glowColor: Color? = null,
    lottieAsset: String? = null,
    funcKeyTextColor: Color = textColor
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
        fontViewModel = fontViewModel,
        glowColor = glowColor,
        lottieAsset = lottieAsset,
        funcKeyTextColor = funcKeyTextColor
    )
}
@Composable
fun AksharKeyboard(onKeyPress: (String) -> Unit, onDelete: () -> Unit, onSpace: () -> Unit, onEnter: () -> Unit, onSymbols: () -> Unit, onLanguageSwitch: () -> Unit, keyColor: Color, textColor: Color, funcKeyColor: Color, onFeedback: (String) -> Unit, onEmoji: () -> Unit, showBorders: Boolean = true, fontViewModel: FontViewModel = remember { FontViewModel() }, funcKeyTextColor: Color = textColor) {
    val rows = listOf(listOf("\u0905","\u0906","\u0907","\u0908","\u0909","\u090A","\u090F","\u0910","\u0913","\u0914"), listOf("\u0915","\u0916","\u0917","\u0918","\u091A","\u091B","\u091C","\u091D","\u091F","\u0920"), listOf("\u0921","\u0922","\u0924","\u0925","\u0926","\u0927","\u0928","\u092A","\u092B","\u092C"), listOf("\u092D","\u092E","\u092F","\u0930","\u0932","\u0935","\u0936","\u0937","\u0938","\u0939"))
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        rows.forEach { row -> Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { row.forEach { k -> GboardKey(fontViewModel.applyFont(k), "", Modifier.weight(1f), { onKeyPress(k) }, keyColor, textColor, { onFeedback(k) }, showBorders = showBorders) } } }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            GboardFuncKey(Modifier.weight(1.1f), onSymbols, funcKeyColor, showBorders = showBorders) { Text(fontViewModel.applyFont("?123"), fontSize = 14.sp, color = funcKeyTextColor) }
            GboardFuncKey(Modifier.weight(0.9f), onEmoji, funcKeyColor, showBorders = showBorders) { Icon(Icons.Default.EmojiEmotions, null, tint = funcKeyTextColor.copy(0.7f), modifier = Modifier.size(18.dp)) }
            GboardKey("\u0905", "", Modifier.weight(1.1f), { onFeedback("LANG"); onLanguageSwitch() }, funcKeyColor, funcKeyTextColor, { onFeedback("LANG") }, null, false, showBorders = showBorders, isFuncKey = true)
            GboardKey("", fontViewModel.applyFont("space"), Modifier.weight(3.5f), { onSpace() }, keyColor, textColor, { onFeedback(" ") }, showBorders = showBorders)
            GboardFuncKey(Modifier.weight(1.2f), { onFeedback("DEL"); onDelete() }, funcKeyColor, true, showBorders = showBorders) { Icon(Icons.AutoMirrored.Filled.Backspace, null, tint = funcKeyTextColor, modifier = Modifier.size(18.dp)) }
            GboardFuncKey(Modifier.weight(1.4f), { onFeedback("ENTER"); onEnter() }, GboardTeal, showBorders = showBorders) { Icon(Icons.AutoMirrored.Filled.KeyboardReturn, null, tint = Color.White, modifier = Modifier.size(20.dp)) }
        }
    }
}

@Composable
fun EmojiKeyboard(
    onEmojiPress: (String) -> Unit,
    onBack: () -> Unit,
    textColor: Color,
    funcKeyColor: Color,
    onFeedback: (String) -> Unit,
    onDelete: () -> Unit = {},
    fontViewModel: FontViewModel = remember { FontViewModel() },
    recentViewModel: RecentEmojiViewModel? = null,
    heightScale: Float = 1.0f
) {
    var selectedCategory by remember { mutableStateOf("Recent") }

    val categories = remember {
        val list = mutableListOf("Recent")
        list.addAll(EmojiData.categories.keys)
        list
    }

    Column(modifier = Modifier.fillMaxWidth().height((280 * heightScale).dp).padding(4.dp)) {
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
                            .clickable { selectedCategory = category; onFeedback("CAT_$category") }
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
                onClick = { onFeedback("CLOSE"); onBack() },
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
                                onFeedback(emoji)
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
            GboardFuncKey(Modifier.weight(1.5f), { onFeedback("ABC"); onBack() }, funcKeyColor) {
                Text(fontViewModel.applyFont("ABC"), fontSize = 14.sp, color = textColor, fontWeight = FontWeight.Bold)
            }
            Box(Modifier.weight(5f)) // Spacer
            GboardFuncKey(Modifier.weight(1.5f), { onFeedback("DEL"); onDelete() }, funcKeyColor, true) {
                Icon(Icons.AutoMirrored.Filled.Backspace, null, tint = textColor, modifier = Modifier.size(20.dp))
            }
        }

    }
}
@Composable
fun SymbolsKeyboard(onKeyPress: (String) -> Unit, onDelete: () -> Unit, onSpace: () -> Unit, onBack: () -> Unit, keyColor: Color, textColor: Color, funcKeyColor: Color, onFeedback: (String) -> Unit, showBorders: Boolean = true, fontViewModel: FontViewModel = remember { FontViewModel() }) {

    val r1 = listOf("1","2","3","4","5","6","7","8","9","0"); val r2 = listOf("-","/",":",";","(",")","\$","&","@","\""); val r3 = listOf(".","?","!",",","'","*","+","=","_","%")
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { r1.forEach { k -> GboardKey(k, "", Modifier.weight(1f), { onKeyPress(k) }, keyColor, textColor, { onFeedback(k) }, showBorders = showBorders) } }
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) { r2.forEach { k -> GboardKey(k, "", Modifier.weight(1f), { onKeyPress(k) }, keyColor, textColor, { onFeedback(k) }, showBorders = showBorders) } }
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) { r3.forEach { k -> GboardKey(k, "", Modifier.weight(1f), { onKeyPress(k) }, keyColor, textColor, { onFeedback(k) }, showBorders = showBorders) } }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            GboardFuncKey(Modifier.weight(1.4f), { onFeedback("ABC"); onBack() }, funcKeyColor, showBorders = showBorders) { Text(fontViewModel.applyFont("ABC"), fontSize = 14.sp, color = textColor) }
            GboardKey("", fontViewModel.applyFont("space"), Modifier.weight(4.2f), { onSpace() }, keyColor, textColor, { onFeedback(" ") }, showBorders = showBorders)
            GboardFuncKey(Modifier.weight(1f), { onFeedback("CLOSE"); onBack() }, funcKeyColor, showBorders = showBorders) { Icon(Icons.Default.Close, null, tint = textColor, modifier = Modifier.size(18.dp)) }
            GboardFuncKey(Modifier.weight(1.4f), { onFeedback("DEL"); onDelete() }, funcKeyColor, true, showBorders = showBorders) { Icon(Icons.AutoMirrored.Filled.Backspace, null, tint = textColor) }
        }

    }
}

class GboardBalloonShape(
    private val keyHeightPx: Float,
    private val popupWidthPx: Float,
    private val popupHeightPx: Float
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val W = size.width
        val H_key = keyHeightPx
        val H_pop = popupHeightPx
        val W_pop = popupWidthPx
        
        val cornerRadius = with(density) { 8.dp.toPx() }
        val keyCornerRadius = with(density) { 4.dp.toPx() }
        
        val path = Path().apply {
            val xPopLeft = (W - W_pop) / 2
            val xPopRight = (W + W_pop) / 2
            val yPopTop = 0f
            val yPopBottom = H_pop
            
            val xKeyLeft = 0f
            val xKeyRight = W
            val yKeyTop = H_pop
            val yKeyBottom = H_pop + H_key

            // Start at top left corner (inner side of corner)
            moveTo(xPopLeft + cornerRadius, yPopTop)
            
            // Top border to top right
            lineTo(xPopRight - cornerRadius, yPopTop)
            // Top right corner
            quadraticTo(xPopRight, yPopTop, xPopRight, yPopTop + cornerRadius)
            
            // Right border of popup
            lineTo(xPopRight, yPopBottom - cornerRadius)
            
            // Curve into the key neck (S-curve)
            cubicTo(
                xPopRight, yPopBottom,
                xKeyRight, yPopBottom,
                xKeyRight, yPopBottom + keyCornerRadius
            )
            
            // Right border of key
            lineTo(xKeyRight, yKeyBottom - keyCornerRadius)
            // Bottom right corner of key
            quadraticTo(xKeyRight, yKeyBottom, xKeyRight - keyCornerRadius, yKeyBottom)
            
            // Bottom border of key
            lineTo(xKeyLeft + keyCornerRadius, yKeyBottom)
            // Bottom left corner of key
            quadraticTo(xKeyLeft, yKeyBottom, xKeyLeft, yKeyBottom - keyCornerRadius)
            
            // Left border of key
            lineTo(xKeyLeft, yKeyTop + keyCornerRadius)
            
            // Curve out to the popup neck (S-curve)
            cubicTo(
                xKeyLeft, yPopBottom,
                xPopLeft, yPopBottom,
                xPopLeft, yPopBottom - cornerRadius
            )
            
            // Left border of popup
            lineTo(xPopLeft, yPopTop + cornerRadius)
            // Top left corner of popup
            quadraticTo(xPopLeft, yPopTop, xPopLeft + cornerRadius, yPopTop)
            
            close()
        }
        return Outline.Generic(path)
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
    onFeedback: (String) -> Unit = {},
    onPos: ((String, LayoutCoordinates) -> Unit)? = null,
    isGlideActive: Boolean = false,
    showBorders: Boolean = true,
    glowColor: Color? = null,
    lottieAsset: String? = null,
    isFuncKey: Boolean = false,
    onLongClick: (() -> Unit)? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    var isPressed by remember { mutableStateOf(false) }
    var isLongPressed by remember { mutableStateOf(false) }
    
    val labelForFeedback = if (text.isNotEmpty()) text else if (hint.isNotEmpty()) hint else ""

    // ⚡ FIX: Use rememberUpdatedState so that pointerInput always calls the LATEST
    // onClick/onFeedback lambdas.
    val currentOnClick by rememberUpdatedState(onClick)
    val currentOnFeedback by rememberUpdatedState(onFeedback)
    val currentOnLongClick by rememberUpdatedState(onLongClick)

    val context = androidx.compose.ui.platform.LocalContext.current
    val settings = remember(context) { KeyboardSettings(context) }
    var heightScale by remember { mutableStateOf(settings.keyboardHeightScale) }
    
    DisposableEffect(context) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { p, key ->
            if (key == "keyboard_height_scale") {
                heightScale = p?.getFloat(key, 1.0f) ?: 1.0f
            }
        }
        val prefs = context.getSharedPreferences("keyboard_settings", Context.MODE_PRIVATE)
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    val finalKeyHeight = remember(heightScale) { (44 * heightScale).dp }

    Box(
        modifier = modifier
            .height(finalKeyHeight)
            .onGloballyPositioned { coords ->
                if (onPos != null && text.isNotEmpty()) {
                    onPos(if (text.length == 1) text.lowercase() else text, coords)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(4.dp))
                .drawBehind {
                    // Background color with Pressed Highlight
                    val finalBgColor = if (isPressed) {
                        // Make it slightly darker/lighter based on theme
                        if (textColor == Color.White) bgColor.copy(alpha = 0.8f) 
                        else bgColor.copy(alpha = 0.9f)
                    } else {
                        if (!showBorders && text.isNotEmpty() && !isFuncKey) {
                            Color.Transparent
                        } else {
                            bgColor
                        }
                    }
                    
                    drawRect(finalBgColor)
                    
                    // Premium Glow Effect
                    glowColor?.let { color ->
                        drawRoundRect(
                            color = color.copy(alpha = if (isPressed) 0.8f else 0.5f),
                            style = Stroke(width = 1.5.dp.toPx()),
                            cornerRadius = CornerRadius(4.dp.toPx())
                        )
                    }

                    if (showBorders) {
                        drawRect(
                            color = textColor.copy(alpha = 0.15f),
                            style = Stroke(width = 0.5.dp.toPx())
                        )
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures(
                        onPress = {
                            val pressStartTime = System.currentTimeMillis()
                            isPressed = true
                            isLongPressed = false
                            currentOnFeedback(labelForFeedback)
                            
                            try {
                                awaitRelease()
                            } finally {
                                // Guarantee a minimum display duration of 150ms for the key preview pop-up,
                                // exactly mimicking Gboard's fluid, high-speed visual persistence.
                                val pressDuration = System.currentTimeMillis() - pressStartTime
                                if (pressDuration < 150) {
                                    kotlinx.coroutines.delay(150 - pressDuration)
                                }
                                isPressed = false
                                isLongPressed = false
                            }
                        },
                        onTap = { currentOnClick() },
                        onLongPress = {
                            isLongPressed = true
                            currentOnLongClick?.invoke()
                        }
                    )
                },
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

            // Premium Lottie Animation Effect
            if (lottieAsset != null) {
                val composition by rememberLottieComposition(LottieCompositionSpec.Asset(lottieAsset))
                val lottieAnimatable = rememberLottieAnimatable()
                
                // Trigger animation on press
                LaunchedEffect(isPressed) {
                    if (isPressed) {
                        lottieAnimatable.animate(
                            composition = composition,
                            iterations = 1,
                            initialProgress = 0f
                        )
                    }
                }
                
                // Only show while animating
                if (lottieAnimatable.progress > 0f && lottieAnimatable.progress < 1f) {
                    LottieAnimation(
                        composition = composition,
                        progress = { lottieAnimatable.progress },
                        modifier = Modifier.fillMaxSize().scale(2f) // Large enough to see clearly
                    )
                }
            }
        }

        // Pop-up Preview (Visual "Pop") — Optimized for zero layout impact & smooth Gboard aesthetics
        val showPopup = isPressed && !isGlideActive && (if (isLongPressed && hint.isNotEmpty()) hint else text).isNotEmpty()
        
        // Scale the popup size and offset proportionally to the keyboard height scale for perfect aesthetics
        val popupWidth = remember(heightScale) { (48 * heightScale).dp }
        val popupHeight = remember(heightScale) { (58 * heightScale).dp }
        val popupFontSize = remember(heightScale) { (28 * heightScale).sp }

        AnimatedVisibility(
            visible = showPopup,
            enter = fadeIn(animationSpec = androidx.compose.animation.core.tween(durationMillis = 60)) + 
                    scaleIn(initialScale = 0.85f, animationSpec = androidx.compose.animation.core.tween(durationMillis = 60)),
            exit = fadeOut(animationSpec = androidx.compose.animation.core.tween(durationMillis = 85)) + 
                   scaleOut(targetScale = 0.85f, animationSpec = androidx.compose.animation.core.tween(durationMillis = 85))
        ) {
            val previewText = if (isLongPressed && hint.isNotEmpty()) hint else text
            
            val density = androidx.compose.ui.platform.LocalDensity.current
            val keyHeightPx = with(density) { finalKeyHeight.toPx() }
            val popupWidthPx = with(density) { popupWidth.toPx() }
            val popupHeightPx = with(density) { popupHeight.toPx() }
            
            val balloonShape = remember(keyHeightPx, popupWidthPx, popupHeightPx) {
                GboardBalloonShape(keyHeightPx, popupWidthPx, popupHeightPx)
            }

            Box(
                modifier = Modifier
                    .offset(y = -popupHeight) // Shift upward by popup height so the top of the box is at -popupHeight
                    .fillMaxWidth() // Match parent (key) width
                    .height(finalKeyHeight + popupHeight) // Spans from top of popup down to bottom of key
                    .shadow(6.dp, balloonShape)
                    .background(bgColor, balloonShape)
                    .border(0.5.dp, textColor.copy(alpha = 0.12f), balloonShape),
                contentAlignment = Alignment.TopCenter
            ) {
                // Position the preview text in the upper balloon area
                Box(
                    modifier = Modifier
                        .width(popupWidth)
                        .height(popupHeight),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(
                        targetState = previewText,
                        transitionSpec = {
                            (fadeIn(animationSpec = spring(stiffness = Spring.StiffnessHigh)) + 
                             scaleIn(initialScale = 0.8f, animationSpec = spring(stiffness = Spring.StiffnessHigh)))
                                .togetherWith(
                                    fadeOut(animationSpec = spring(stiffness = Spring.StiffnessHigh)) + 
                                    scaleOut(targetScale = 0.8f, animationSpec = spring(stiffness = Spring.StiffnessHigh))
                                )
                        },
                        label = "popup_text"
                    ) { targetText ->
                        Text(
                            text = targetText,
                            fontSize = popupFontSize,
                            fontWeight = FontWeight.Bold,
                            color = textColor
                        )
                    }
                }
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

    val context = androidx.compose.ui.platform.LocalContext.current
    val settings = remember(context) { KeyboardSettings(context) }
    var heightScale by remember { mutableStateOf(settings.keyboardHeightScale) }
    
    DisposableEffect(context) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { p, key ->
            if (key == "keyboard_height_scale") {
                heightScale = p?.getFloat(key, 1.0f) ?: 1.0f
            }
        }
        val prefs = context.getSharedPreferences("keyboard_settings", Context.MODE_PRIVATE)
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    val finalKeyHeight = remember(heightScale) { (44 * heightScale).dp }

    Box(
        modifier = modifier
            .height(finalKeyHeight)
            .shadow(if (showBorders && !isPressed) 0.2.dp else 0.dp, RoundedCornerShape(4.dp))
            .clip(RoundedCornerShape(4.dp))
            .drawBehind {
                drawRect(bgColor)
                if (showBorders) {
                    val isDarkBg = bgColor.luminance() < 0.5f
                    val borderColor = if (isDarkBg) Color.White.copy(alpha = 0.15f) else Color.Black.copy(alpha = 0.15f)
                    drawRect(
                        color = borderColor,
                        style = Stroke(width = 0.5.dp.toPx())
                    )
                }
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
    onKeyPress: (String) -> Unit,
    heightScale: Float = 1.0f,
    keyColor: Color = Color.White,
    funcKeyColor: Color = Color(0xFFDADCE0),
    showBorders: Boolean = true,
    onFeedback: (String) -> Unit = {},
    onNavigateFeature: (String) -> Unit = {}
) {
    val context = LocalContext.current
    var isLocalShiftActive by remember { mutableStateOf(false) }
    var isLocalSymbolsActive by remember { mutableStateOf(false) }

    val sourceLangName = if (sourceLang == TranslateLanguage.ENGLISH) "English" else "Hindi"
    val targetLangName = if (targetLang == TranslateLanguage.ENGLISH) "English" else "Hindi"

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height((280 * heightScale).dp)
            .background(themeBgColor)
    ) {
        // 1. Language selector bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
                .background(textColor.copy(alpha = 0.03f)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clickable { onSwap() },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = sourceLangName,
                    color = textColor,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            
            Icon(
                imageVector = Icons.AutoMirrored.Filled.CompareArrows,
                contentDescription = "Swap Languages",
                tint = textColor.copy(alpha = 0.6f),
                modifier = Modifier
                    .size(20.dp)
                    .clickable { onSwap() }
            )
            
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clickable { onSwap() },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = targetLangName,
                    color = textColor,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        HorizontalDivider(color = textColor.copy(alpha = 0.08f), thickness = 0.5.dp)

        // 2. Translation input row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = textColor.copy(alpha = 0.8f),
                modifier = Modifier
                    .size(22.dp)
                    .clickable { onClose() }
            )
            
            Spacer(modifier = Modifier.width(12.dp))
            
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (inputText.isEmpty()) {
                    Text(
                        text = "Type here to translate...",
                        color = textColor.copy(0.4f),
                        fontSize = 14.sp
                    )
                } else {
                    Text(
                        text = inputText,
                        color = textColor,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            
            if (inputText.isNotEmpty()) {
                Icon(
                    imageVector = Icons.Default.Cancel,
                    contentDescription = "Clear",
                    tint = textColor.copy(0.5f),
                    modifier = Modifier
                        .size(18.dp)
                        .clickable { onKeyPress("CLEAR") }
                )
            }
            
            if (resultText.isNotEmpty()) {
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(GboardTeal)
                        .clickable { onInsert() }
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "Insert", 
                        color = Color.White, 
                        fontSize = 11.sp, 
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        HorizontalDivider(color = textColor.copy(alpha = 0.08f), thickness = 0.5.dp)

        // 4. Standard Keyboard Keys
        Box(modifier = Modifier.weight(1f)) {
            if (isLocalSymbolsActive) {
                SymbolsKeyboard(
                    onKeyPress = onKeyPress,
                    onDelete = { onKeyPress("\b") },
                    onSpace = { onKeyPress(" ") },
                    onBack = { isLocalSymbolsActive = false },
                    keyColor = keyColor,
                    textColor = textColor,
                    funcKeyColor = funcKeyColor,
                    onFeedback = onFeedback,
                    showBorders = showBorders
                )
            } else {
                EnglishKeyboard(
                    onKeyPress = onKeyPress,
                    isShiftActive = isLocalShiftActive,
                    onShiftChange = { active, _ -> isLocalShiftActive = active },
                    onDelete = { onKeyPress("\b") },
                    onSpace = { onKeyPress(" ") },
                    onEnter = onInsert,
                    onSymbols = { isLocalSymbolsActive = true },
                    onLanguageSwitch = {},
                    keyColor = keyColor,
                    textColor = textColor,
                    funcKeyColor = funcKeyColor,
                    onFeedback = onFeedback,
                    onEmoji = { onNavigateFeature("Emoji") },
                    showBorders = showBorders
                )
            }
        }
    }
}
 @Composable
fun GridMenuKeyboard(
    onSectionSelect: (String) -> Unit,
    onLayoutSelect: (String) -> Unit,
    textColor: Color,
    currentLayout: String,
    heightScale: Float = 1.0f
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height((280 * heightScale).dp)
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
fun ShayariKeyboard(
    onShayariClick: (String) -> Unit,
    onBack: () -> Unit,
    textColor: Color,
    viewModel: ShayariViewModel,
    heightScale: Float = 1.0f
) {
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

    Column(modifier = Modifier.fillMaxWidth().height((280 * heightScale).dp).padding(12.dp)) {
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
fun JokesKeyboard(
    onJokeClick: (String) -> Unit,
    onBack: () -> Unit,
    textColor: Color,
    viewModel: JokesViewModel,
    heightScale: Float = 1.0f
) {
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

    Column(modifier = Modifier.fillMaxWidth().height((280 * heightScale).dp).padding(12.dp)) {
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
                            GboardKey(k, "", Modifier.weight(1f), { onKeyPress(k) }, keyColor, textColor, { _ -> onFeedback() }, showBorders = showBorders)
                        }
                    }
                }
            }

            Column(modifier = Modifier.weight(1f).padding(start = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                GboardFuncKey(Modifier.fillMaxWidth().height(44.dp), onABC, funcKeyColor, showBorders = showBorders, onFeedback = onFeedback) {
                    Text("ABC", fontSize = 14.sp, color = textColor, fontWeight = FontWeight.Bold)
                }
                GboardKey(",", "", Modifier.fillMaxWidth().height(44.dp), { onKeyPress(",") }, keyColor, textColor, { _ -> onFeedback() }, showBorders = showBorders, isFuncKey = true)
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
    themeManager: ThemeManager,
    onBack: () -> Unit,
    onSettings: () -> Unit,
    textColor: Color,
    currentThemeId: String,
    heightScale: Float = 1.0f
) {
    val accentColor = themeManager.currentTheme.colors.accentColor.toComposeColor()
    Column(
        modifier = Modifier.fillMaxWidth().height((280 * heightScale).dp)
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
            Text("Latest Themes", color = textColor, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }

        // Theme Grid
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier.weight(1f).padding(8.dp),
            contentPadding = PaddingValues(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(themeManager.availableThemes.size) { index ->
                val theme = themeManager.availableThemes[index]
                val isSelected = theme.id == currentThemeId
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.clickable { themeManager.selectTheme(theme.id) }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(55.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(theme.colors.mainBg.toComposeColor())
                            .border(2.dp, if (isSelected) accentColor else Color.Transparent, RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        // Background preview
                        if (theme.background?.isGradient == true) {
                            val colors = theme.background.gradientColors?.map { it.toComposeColor() } ?: listOf(Color.Gray)
                            val infiniteTransition = rememberInfiniteTransition(label = "preview_bg_gradient")
                            val offset by infiniteTransition.animateFloat(
                                initialValue = 0f,
                                targetValue = 500f,
                                animationSpec = infiniteRepeatable(
                                    animation = tween(4000, easing = LinearEasing),
                                    repeatMode = RepeatMode.Reverse
                                ),
                                label = "preview_bg_offset"
                            )
                            Box(
                                modifier = Modifier.fillMaxSize().background(
                                    Brush.linearGradient(
                                        colors = colors,
                                        start = Offset(0f, offset),
                                        end = Offset(500f, 500f - offset)
                                    )
                                )
                            )
                        }

                        // Key preview
                        Box(
                            modifier = Modifier
                                .size(30.dp, 20.dp)
                                .background(theme.colors.keyBg.toComposeColor(), RoundedCornerShape(2.dp))
                                .border(0.5.dp, textColor.copy(0.1f), RoundedCornerShape(2.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("A", color = theme.colors.keyText.toComposeColor(), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }

                        if (theme.isPremium) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(4.dp)
                                    .background(Color(0xFFFFD700), CircleShape)
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                            ) {
                                Icon(Icons.Default.Star, null, tint = Color.Black, modifier = Modifier.size(8.dp))
                            }
                        }

                        if (isSelected) {
                            Icon(Icons.Default.CheckCircle, null, tint = accentColor, modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(14.dp))
                        }
                    }
                    Text(theme.name, fontSize = 10.sp, color = textColor.copy(0.6f), maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                icon = { Icon(Icons.Default.Palette, null, tint = accentColor) },
                label = { Text("Themes", color = accentColor, fontSize = 10.sp) },
                colors = NavigationBarItemDefaults.colors(selectedIconColor = accentColor, indicatorColor = accentColor.copy(0.15f))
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
    viewModel: ClipboardHistoryViewModel? = null,
    heightScale: Float = 1.0f
) {
    val historyItems = viewModel?.history ?: remember { mutableStateListOf<String>() }
    val pinnedItems = viewModel?.pinned ?: remember { mutableStateListOf<String>() }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height((280 * heightScale).dp)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        // Title Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    null,
                    tint = textColor.copy(0.8f),
                    modifier = Modifier
                        .size(24.dp)
                        .clickable { onBack() }
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = "Clipboard", 
                    color = textColor, 
                    fontWeight = FontWeight.Bold, 
                    fontSize = 20.sp
                )
            }
            
            if (historyItems.isNotEmpty()) {
                Text(
                    text = "Clear All", 
                    color = GboardTeal, 
                    fontSize = 13.sp, 
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { viewModel?.clearHistory() }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (historyItems.isEmpty() && pinnedItems.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.AutoMirrored.Filled.Assignment, 
                        null, 
                        tint = textColor.copy(0.1f), 
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Your clipboard history is empty", 
                        color = textColor.copy(0.4f), 
                        fontSize = 14.sp
                    )
                    Text(
                        "Copied text will appear here", 
                        color = textColor.copy(0.4f), 
                        fontSize = 12.sp
                    )
                }
            }
        } else {
            Column(modifier = Modifier.weight(1f)) {
                // 1. Pinned Text Section (if there are pinned items)
                if (pinnedItems.isNotEmpty()) {
                    Text(
                        text = "Pinned Text",
                        color = textColor.copy(0.6f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                    
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(pinnedItems.size) { index ->
                            val text = pinnedItems[index]
                            Box(
                                modifier = Modifier
                                    .width(150.dp)
                                    .height(72.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(textColor.copy(0.04f))
                                    .border(1.dp, textColor.copy(0.12f), RoundedCornerShape(8.dp))
                                    .clickable { onItemClick(text) }
                                    .padding(8.dp)
                            ) {
                                // Pin icon in top right
                                Icon(
                                    imageVector = Icons.Default.PushPin,
                                    contentDescription = "Unpin",
                                    tint = textColor.copy(0.7f),
                                    modifier = Modifier
                                        .size(16.dp)
                                        .align(Alignment.TopEnd)
                                        .rotate(45f)
                                        .clickable { viewModel?.unpinItem(text) }
                                )
                                
                                // Text at the bottom/start
                                Text(
                                    text = text,
                                    color = textColor,
                                    fontSize = 13.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .fillMaxWidth()
                                        .padding(end = 16.dp) // Leave space for pin icon area
                                )
                            }
                        }
                    }
                }

                // 2. History Section
                if (historyItems.isNotEmpty()) {
                    Text(
                        text = "History",
                        color = textColor.copy(0.6f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                    
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 8.dp)
                    ) {
                        items(historyItems.size) { index ->
                            val text = historyItems[index]
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(textColor.copy(0.04f))
                                    .border(1.dp, textColor.copy(0.12f), RoundedCornerShape(8.dp))
                                    .clickable { onItemClick(text) }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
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
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    IconButton(
                                        onClick = { viewModel?.pinItem(text) },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.PushPin,
                                            contentDescription = "Pin",
                                            tint = textColor.copy(0.4f),
                                            modifier = Modifier.size(16.dp).rotate(45f)
                                        )
                                    }
                                    IconButton(
                                        onClick = { viewModel?.deleteItem(text) },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Delete",
                                            tint = textColor.copy(0.4f),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// Top-level sealed class – Kotlin does not allow sealed classes inside local/composable functions
sealed class CustomGifItem {
    data class FileItem(val file: File) : CustomGifItem()
    object NewItem : CustomGifItem()
}

@Composable
fun DottedDivider(
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val strokeWidth = 1.dp.toPx()
        val pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(
            floatArrayOf(4f, 4f),
            0f
        )
        drawLine(
            color = color,
            start = Offset(0f, 0f),
            end = Offset(0f, size.height),
            strokeWidth = strokeWidth,
            pathEffect = pathEffect
        )
    }
}

@Composable
fun CustomGifPlaceholder(
    textColor: Color,
    onCreateClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF121212))
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Film strip illustration
        Box(
            modifier = Modifier
                .size(140.dp)
                .clickable { onCreateClick() },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(color = Color(0xFFFFD54F), radius = 5f, center = Offset(center.x - 50f, center.y - 40f))
                drawCircle(color = Color(0xFFFFD54F), radius = 4f, center = Offset(center.x + 50f, center.y + 40f))
                drawCircle(color = Color(0xFFBA68C8), radius = 6f, center = Offset(center.x + 40f, center.y - 50f))
                drawCircle(color = Color(0xFFBA68C8), radius = 5f, center = Offset(center.x - 45f, center.y + 50f))
            }

            Box(
                modifier = Modifier
                    .size(100.dp, 80.dp)
                    .graphicsLayer { rotationZ = -8f }
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF673AB7))
                    .border(1.5.dp, Color(0xFF9575CD), RoundedCornerShape(10.dp))
                    .padding(vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        repeat(5) {
                            Box(modifier = Modifier.size(5.dp, 3.dp).background(Color.Black.copy(0.4f), RoundedCornerShape(0.5.dp)))
                        }
                    }

                    Box(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                "GIF",
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(Color.White),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    tint = Color(0xFF673AB7),
                                    modifier = Modifier.size(12.dp).padding(start = 1.dp)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        repeat(5) {
                            Box(modifier = Modifier.size(5.dp, 3.dp).background(Color.Black.copy(0.4f), RoundedCornerShape(0.5.dp)))
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "Make your first custom GIF",
            color = Color.White,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "Use your photos and ideas to create something awesome!",
            color = Color.White.copy(0.6f),
            fontSize = 11.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 24.dp)
        )

        Spacer(modifier = Modifier.height(20.dp))

        Button(
            onClick = onCreateClick,
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4DB6AC)),
            shape = RoundedCornerShape(18.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Text(
                text = "Create Custom GIF",
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun GifKeyboard(
    textColor: Color,
    onItemClick: (Uri, String) -> Unit,
    onBack: () -> Unit,
    imageLoader: ImageLoader,
    onCreateGif: () -> Unit = {},
    heightScale: Float = 1.0f
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    val gifUrls = remember { mutableStateListOf<Pair<String, String>>() }
    var isLoading by remember { mutableStateOf(false) }
    
    // TAB STATE: "TRENDING" or "CAMERA"
    var activeTab by remember { mutableStateOf("TRENDING") }
    
    // Custom GIFs directory & list
    val customGifsDir = remember { File(context.filesDir, "custom_gifs") }
    var customGifsList by remember { mutableStateOf<List<CustomGifItem>>(listOf(CustomGifItem.NewItem)) }
    
    // Load custom gifs from disk – always keeps NewItem at index 0
    fun loadCustomGifs() {
        val fileItems: List<CustomGifItem> = if (customGifsDir.exists()) {
            customGifsDir.listFiles()
                ?.filter { it.extension.lowercase() == "gif" }
                ?.sortedByDescending { it.lastModified() }
                ?.map { CustomGifItem.FileItem(it) }
                ?: emptyList()
        } else emptyList()
        // "+ New" tile is always the first item
        customGifsList = listOf(CustomGifItem.NewItem) + fileItems
    }
    
    // Trigger reloading custom gifs when activeTab changes or new capture is saved
    LaunchedEffect(activeTab, SharedState.isNewGifAvailable) {
        loadCustomGifs()
    }

    LaunchedEffect(searchQuery, activeTab) {
        if (activeTab == "TRENDING") {
            isLoading = true
            withContext(Dispatchers.IO) {
                try {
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
    }
    
    var isSearching by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth().height((280 * heightScale).dp)) {
        // --- 1. Premium Search & Category Header ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left back button
            IconButton(
                onClick = { 
                    if (isSearching) {
                        isSearching = false
                    } else if (activeTab == "CAMERA") {
                        activeTab = "TRENDING"
                    } else {
                        onBack()
                    }
                },
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = textColor.copy(0.6f),
                    modifier = Modifier.size(20.dp)
                )
            }
            
            // Dotted vertical line
            DottedDivider(
                color = textColor.copy(0.15f),
                modifier = Modifier
                    .fillMaxHeight()
                    .width(1.dp)
                    .padding(vertical = 12.dp)
            )
            
            Spacer(modifier = Modifier.width(6.dp))
            
            // Camera tab button with dashed stroke
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clickable { 
                        activeTab = "CAMERA" 
                        isSearching = false
                    }
                    .drawWithContent {
                        drawContent()
                        val strokeWidth = 1.dp.toPx()
                        val dashedEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(
                            floatArrayOf(5f, 5f),
                            0f
                        )
                        drawRoundRect(
                            color = if (activeTab == "CAMERA") Color(0xFF4DB6AC) else textColor.copy(0.3f),
                            cornerRadius = CornerRadius(6.dp.toPx()),
                            style = Stroke(
                                width = strokeWidth,
                                pathEffect = dashedEffect
                            )
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.CameraAlt,
                    contentDescription = "Make Custom GIF",
                    tint = if (activeTab == "CAMERA") Color(0xFF4DB6AC) else textColor.copy(0.6f),
                    modifier = Modifier.size(16.dp)
                )
            }
            
            Spacer(modifier = Modifier.width(6.dp))
            
            // Dotted vertical line
            DottedDivider(
                color = textColor.copy(0.15f),
                modifier = Modifier
                    .fillMaxHeight()
                    .width(1.dp)
                    .padding(vertical = 12.dp)
            )
            
            Spacer(modifier = Modifier.width(6.dp))
            
            if (isSearching) {
                // Expanded search text input
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                        .clip(RoundedCornerShape(17.dp))
                        .background(textColor.copy(0.06f))
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search",
                        tint = textColor.copy(0.4f),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (searchQuery.isEmpty()) {
                            Text("Search Tenor GIFs", color = textColor.copy(0.4f), fontSize = 13.sp)
                        }
                        Text(searchQuery, color = textColor, fontSize = 13.sp)
                    }
                    if (searchQuery.isNotEmpty()) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Clear",
                            tint = textColor.copy(0.5f),
                            modifier = Modifier.size(16.dp).clickable { searchQuery = "" }
                        )
                    }
                }
            } else {
                // Default view showing search icon & horizontal scrollable tags
                IconButton(
                    onClick = { 
                        isSearching = true 
                        activeTab = "TRENDING"
                    },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search",
                        tint = textColor.copy(0.6f),
                        modifier = Modifier.size(18.dp)
                    )
                }
                
                Spacer(modifier = Modifier.width(4.dp))
                
                // Categories Row (Horizontal Scroll)
                val categories = listOf("D", "CONFUSED", "EXCITED", "CONGRATULATIONS", "HAPPY", "SAD", "BYE")
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    categories.forEach { tag ->
                        val isSelected = if (activeTab == "TRENDING") {
                            if (tag == "D") searchQuery.isEmpty() else searchQuery.equals(tag, ignoreCase = true)
                        } else false
                        
                        Text(
                            text = tag,
                            color = if (isSelected) Color(0xFF4DB6AC) else textColor.copy(0.6f),
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier
                                .clickable {
                                    activeTab = "TRENDING"
                                    searchQuery = if (tag == "D") "" else tag
                                }
                                .padding(vertical = 4.dp, horizontal = 2.dp)
                        )
                    }
                }
            }
            
            Spacer(modifier = Modifier.width(4.dp))
            Text("Tenor", color = textColor.copy(0.4f), fontSize = 9.sp)
        }

        // --- 2. Results Area ---
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (activeTab == "CAMERA") {
                // --- CUSTOM GIFS CAMERA TAB VIEW ---
                // Always show the grid (NewItem is always index 0, files follow)
                LazyVerticalStaggeredGrid(
                    columns = StaggeredGridCells.Fixed(2),
                    modifier = Modifier.fillMaxSize().padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalItemSpacing = 6.dp
                ) {
                    items(customGifsList.size) { index ->
                        when (val item = customGifsList[index]) {

                            // ── "+ New GIF" tile ─────────────────────────────
                            CustomGifItem.NewItem -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(90.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFF4DB6AC).copy(0.12f))
                                        .border(1.5.dp, Color(0xFF4DB6AC).copy(0.5f), RoundedCornerShape(10.dp))
                                        .clickable { onCreateGif() },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFF4DB6AC)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Add,
                                                contentDescription = "Create New GIF",
                                                tint = Color.White,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = "New GIF",
                                            color = Color(0xFF4DB6AC),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            // ── Real saved GIF tile ───────────────────────────
                            is CustomGifItem.FileItem -> {
                                val file = item.file
                                val uri = Uri.fromFile(file)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(textColor.copy(0.05f))
                                        .clickable { onItemClick(uri, "Custom GIF") },
                                    contentAlignment = Alignment.Center
                                ) {
                                    AsyncImage(
                                        model = ImageRequest.Builder(context)
                                            .data(file)
                                            .crossfade(true)
                                            .build(),
                                        contentDescription = "Custom GIF",
                                        imageLoader = imageLoader,
                                        contentScale = ContentScale.FillWidth,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    // Trash icon
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(4.dp)
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(0.6f))
                                            .clickable {
                                                file.delete()
                                                loadCustomGifs()
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Delete",
                                            tint = Color.White,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // --- STANDARD TENOR GIFS VIEW ---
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
            }

            // --- 3. Typing Overlay ---
            if (isSearching) {
                Box(
                    modifier = Modifier.fillMaxSize().background(Color.Black.copy(0.05f)),
                    contentAlignment = Alignment.BottomCenter
                ) {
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
    onExit: () -> Unit,
    heightScale: Float = 1.0f
) {
    val context = LocalContext.current
    val googleBlue = Color(0xFF1A73E8)
    
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height((280 * heightScale).dp)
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

