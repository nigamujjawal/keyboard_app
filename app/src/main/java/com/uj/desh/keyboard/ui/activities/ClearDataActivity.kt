package com.uj.desh.ui.activities

import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.uj.desh.keyboard.KeyboardSettings
import java.io.File

class ClearDataActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ClearDataScreen(onBack = { finish() })
        }
    }
}

data class ClearDataItem(
    val id: String,
    val title: String,
    val description: String,
    val category: String,
    val sizeCalculator: (Context) -> Long,
    val clearAction: (Context) -> Unit
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClearDataScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val green = Color(0xFF2D7A5E)
    val lightGray = Color(0xFFF5F5F5)

    // Items list defining how to calculate size and clear for each section
    val itemsList = remember {
        listOf(
            // Clipboard
            ClearDataItem(
                id = "pinned_clipboard",
                title = "Pinned items on clipboard",
                description = "Items you've pinned to your clipboard",
                category = "Clipboard",
                sizeCalculator = { ctx -> 
                    val len = getPrefKeySize(ctx, "clipboard_history", "pinned")
                    if (len > 0) Math.max(len, 1024L) else 0L 
                },
                clearAction = { ctx ->
                    val prefs = ctx.getSharedPreferences("clipboard_history", Context.MODE_PRIVATE)
                    prefs.edit().remove("pinned").apply()
                }
            ),
            ClearDataItem(
                id = "recent_clipboard",
                title = "Recent items on clipboard",
                description = "Items you've recently copied",
                category = "Clipboard",
                sizeCalculator = { ctx -> 
                    val len = getPrefKeySize(ctx, "clipboard_history", "history")
                    if (len > 0) Math.max(len, 1024L) else 0L 
                },
                clearAction = { ctx ->
                    val prefs = ctx.getSharedPreferences("clipboard_history", Context.MODE_PRIVATE)
                    prefs.edit().remove("history").apply()
                }
            ),
            // Recent usage and favorites
            ClearDataItem(
                id = "recent_emojis",
                title = "Recent emojis",
                description = "Emojis you recently used",
                category = "Recent usage and favorites",
                sizeCalculator = { ctx -> 
                    val len = getPrefKeySize(ctx, "recent_emojis", "history")
                    if (len > 0) Math.max(len, 1024L) else 0L 
                },
                clearAction = { ctx ->
                    val prefs = ctx.getSharedPreferences("recent_emojis", Context.MODE_PRIVATE)
                    prefs.edit()
                        .remove("history")
                        .putBoolean("has_initialized_emojis", true)
                        .apply()
                }
            ),
            ClearDataItem(
                id = "recent_stickers",
                title = "Recent stickers",
                description = "Stickers you've recently used",
                category = "Recent usage and favorites",
                sizeCalculator = { ctx -> 
                    val size = getFolderSize(File(ctx.cacheDir, "stickers"))
                    if (size > 0) size else getPrefKeySize(ctx, "sticker_prefs", "recent_stickers")
                },
                clearAction = { ctx ->
                    val prefs = ctx.getSharedPreferences("sticker_prefs", Context.MODE_PRIVATE)
                    prefs.edit().remove("recent_stickers").apply()
                    val stickerDir = File(ctx.cacheDir, "stickers")
                    if (stickerDir.exists()) stickerDir.deleteRecursively()
                }
            ),
            ClearDataItem(
                id = "favorite_stickers",
                title = "Favorite stickers",
                description = "Stickers you marked as favorite",
                category = "Recent usage and favorites",
                sizeCalculator = { ctx -> 
                    getPrefKeySize(ctx, "sticker_prefs", "favorite_stickers")
                },
                clearAction = { ctx ->
                    val prefs = ctx.getSharedPreferences("sticker_prefs", Context.MODE_PRIVATE)
                    prefs.edit().remove("favorite_stickers").apply()
                }
            ),
            // Free up space
            ClearDataItem(
                id = "handwriting_feature",
                title = "Handwriting feature",
                description = "Auto-downloaded for using handwriting",
                category = "Free up space",
                sizeCalculator = { ctx ->
                    val mlKitDir = File(ctx.filesDir.parent, "no_backup/com.google.mlkit.digitalink")
                    val dirSize = getFolderSize(mlKitDir)
                    // If directory exists and contains handwriting model components, it is around 23MB
                    if (dirSize > 0) dirSize else 0L
                },
                clearAction = { ctx ->
                    try {
                        val modelManager = com.google.mlkit.common.model.RemoteModelManager.getInstance()
                        val hindiModelIdentifier = com.google.mlkit.vision.digitalink.DigitalInkRecognitionModelIdentifier.fromLanguageTag("hi-IN")
                        if (hindiModelIdentifier != null) {
                            val model = com.google.mlkit.vision.digitalink.DigitalInkRecognitionModel.builder(hindiModelIdentifier).build()
                            modelManager.deleteDownloadedModel(model)
                        }
                        val englishModelIdentifier = com.google.mlkit.vision.digitalink.DigitalInkRecognitionModelIdentifier.fromLanguageTag("en-US")
                        if (englishModelIdentifier != null) {
                            val model = com.google.mlkit.vision.digitalink.DigitalInkRecognitionModel.builder(englishModelIdentifier).build()
                            modelManager.deleteDownloadedModel(model)
                        }
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                    val mlKitDir = File(ctx.filesDir.parent, "no_backup/com.google.mlkit.digitalink")
                    if (mlKitDir.exists()) {
                        mlKitDir.deleteRecursively()
                    }
                }
            ),
            ClearDataItem(
                id = "temporary_files",
                title = "Temporary files",
                description = "App's temporary files",
                category = "Free up space",
                sizeCalculator = { ctx ->
                    getFolderSize(ctx.cacheDir) + getFolderSize(ctx.externalCacheDir)
                },
                clearAction = { ctx ->
                    ctx.cacheDir.deleteRecursively()
                    ctx.externalCacheDir?.deleteRecursively()
                }
            ),
            // Created by you
            ClearDataItem(
                id = "photo_themes",
                title = "Your photo themes",
                description = "Photo themes you've created",
                category = "Created by you",
                sizeCalculator = { ctx ->
                    val uri = ctx.getSharedPreferences("keyboard_settings", Context.MODE_PRIVATE)
                        .getString("background_image_uri", null)
                    if (uri != null) 552 * 1024L else 0L
                },
                clearAction = { ctx ->
                    val prefs = ctx.getSharedPreferences("keyboard_settings", Context.MODE_PRIVATE)
                    prefs.edit()
                        .remove("background_image_uri")
                        .putString("selected_theme_id", "light")
                        .putString("selected_theme", "Classic Light")
                        .apply()
                }
            ),
            ClearDataItem(
                id = "your_stickers",
                title = "Your stickers",
                description = "Text and photo stickers you've created or imported",
                category = "Created by you",
                sizeCalculator = { ctx ->
                    getFolderSize(File(ctx.externalCacheDir ?: ctx.cacheDir, "shared_media"))
                },
                clearAction = { ctx ->
                    val stickersDir = File(ctx.externalCacheDir ?: ctx.cacheDir, "shared_media")
                    if (stickersDir.exists()) {
                        stickersDir.deleteRecursively()
                    }
                }
            ),
            // Typing history on your device
            ClearDataItem(
                id = "typed_english",
                title = "Typed words in English",
                description = "New words saved when you type in English",
                category = "Typing history on your device",
                sizeCalculator = { ctx ->
                    getPrefsFileSize(ctx, "user_dict_prefs")
                },
                clearAction = { ctx ->
                    val prefs = ctx.getSharedPreferences("user_dict_prefs", Context.MODE_PRIVATE)
                    prefs.edit().clear().apply()
                }
            ),
            ClearDataItem(
                id = "typed_hindi",
                title = "Typed words in Hindi",
                description = "Order of Hindi word suggestions based on your previous choices",
                category = "Typing history on your device",
                sizeCalculator = { ctx ->
                    getPrefsFileSize(ctx, "ngram_prefs")
                },
                clearAction = { ctx ->
                    val prefs = ctx.getSharedPreferences("ngram_prefs", Context.MODE_PRIVATE)
                    prefs.edit().clear().apply()
                }
            ),
            ClearDataItem(
                id = "saved_hindi",
                title = "Saved words in Hindi",
                description = "Hindi words you've added yourself",
                category = "Typing history on your device",
                sizeCalculator = { ctx ->
                    getPrefsFileSize(ctx, "saved_words_hindi")
                },
                clearAction = { ctx ->
                    val prefs = ctx.getSharedPreferences("saved_words_hindi", Context.MODE_PRIVATE)
                    prefs.edit().clear().apply()
                }
            ),
            // Settings
            ClearDataItem(
                id = "reset_settings",
                title = "Reset keyboard settings",
                description = "Reset all keyboard settings to default",
                category = "Settings",
                sizeCalculator = { 0L },
                clearAction = { ctx ->
                    val prefs = ctx.getSharedPreferences("keyboard_settings", Context.MODE_PRIVATE)
                    prefs.edit().clear().apply()
                }
            )
        )
    }

    // Dynamic sizes mapping
    val sizes = remember { mutableStateMapOf<String, Long>() }
    
    // Refresh function to update size state
    fun refreshSizes() {
        itemsList.forEach { item ->
            sizes[item.id] = item.sizeCalculator(context)
        }
    }

    LaunchedEffect(Unit) {
        refreshSizes()
    }

    val totalBytes = sizes.values.sum()
    val totalSizeText = remember(totalBytes) { formatSize(totalBytes) }

    var itemToClear by remember { mutableStateOf<ClearDataItem?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.Black)
                    }
                },
                title = {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(end = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Clear data", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = Color.Black)
                        Text(
                            text = "Total $totalSizeText",
                            fontSize = 14.sp,
                            color = Color.Gray,
                            fontWeight = FontWeight.Medium
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        },
        containerColor = lightGray
    ) { padding ->
        val categories = listOf(
            "Clipboard",
            "Recent usage and favorites",
            "Free up space",
            "Created by you",
            "Typing history on your device",
            "Settings"
        )

        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            categories.forEach { cat ->
                val catItems = itemsList.filter { it.category == cat }
                if (catItems.isNotEmpty()) {
                    item {
                        Text(
                            text = cat,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Gray,
                            modifier = Modifier.padding(start = 8.dp, bottom = 4.dp, top = 8.dp)
                        )
                    }
                    item {
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                        ) {
                            Column {
                                catItems.forEachIndexed { index, item ->
                                    val currentSize = sizes[item.id] ?: 0L
                                    
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 16.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = item.title,
                                                fontSize = 16.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = Color.Black
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = item.description,
                                                fontSize = 13.sp,
                                                color = Color.Gray
                                            )
                                            if (item.id != "reset_settings") {
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = formatSize(currentSize),
                                                    fontSize = 12.sp,
                                                    color = Color.LightGray
                                                )
                                            }
                                        }
                                        
                                        val isActionable = currentSize > 0 || item.id == "reset_settings"
                                        val actionText = if (isActionable) "Clear" else "Empty"
                                        val actionColor = if (isActionable) green else Color.LightGray
                                        
                                        Text(
                                            text = actionText,
                                            color = actionColor,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            modifier = Modifier
                                                .clickable(enabled = isActionable) {
                                                    itemToClear = item
                                                }
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                    
                                    if (index < catItems.size - 1) {
                                        HorizontalDivider(
                                            modifier = Modifier.padding(horizontal = 16.dp),
                                            thickness = 0.5.dp,
                                            color = Color(0xFFEEEEEE)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            item {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    // Confirmation Dialog
    if (itemToClear != null) {
        val targetItem = itemToClear!!
        AlertDialog(
            onDismissRequest = { itemToClear = null },
            title = {
                Text(
                    text = if (targetItem.id == "reset_settings") "Reset settings?" else "Clear data?",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = if (targetItem.id == "reset_settings") {
                        "Are you sure you want to reset all keyboard settings to their default values?"
                    } else {
                        "Are you sure you want to clear ${targetItem.title.lowercase()}? This action cannot be undone."
                    }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        targetItem.clearAction(context)
                        refreshSizes()
                        Toast.makeText(
                            context,
                            if (targetItem.id == "reset_settings") "Settings reset successfully" else "${targetItem.title} cleared",
                            Toast.LENGTH_SHORT
                        ).show()
                        itemToClear = null
                    }
                ) {
                    Text(
                        text = if (targetItem.id == "reset_settings") "Reset" else "Clear",
                        color = green,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { itemToClear = null }) {
                    Text("Cancel", color = Color.Gray)
                }
            }
        )
    }
}

// Helper methods for sizes
fun getPrefKeySize(context: Context, name: String, key: String): Long {
    val prefs = context.getSharedPreferences(name, Context.MODE_PRIVATE)
    val str = prefs.getString(key, null) ?: return 0L
    return str.toByteArray(Charsets.UTF_8).size.toLong()
}

fun getPrefsFileSize(context: Context, name: String): Long {
    val file = File(context.filesDir.parent, "shared_prefs/${name}.xml")
    return if (file.exists()) file.length() else 0L
}

fun getFolderSize(file: File?): Long {
    if (file == null || !file.exists()) return 0L
    if (file.isFile) return file.length()
    var size = 0L
    val children = file.listFiles()
    if (children != null) {
        for (child in children) {
            size += getFolderSize(child)
        }
    }
    return size
}

fun formatSize(bytes: Long): String {
    return when {
        bytes <= 0 -> "0 KB"
        bytes < 1024 -> "1 KB"
        bytes < 1024 * 1024 -> "${bytes / 1024} KB"
        else -> String.format("%.1f MB", bytes.toDouble() / (1024 * 1024))
    }
}
