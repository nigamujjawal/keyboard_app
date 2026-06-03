package com.uj.desh.keyboard

import android.content.Context
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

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
        val displayLimit = 8
        val displayThemesCount = themeManager.availableThemes.size.coerceAtMost(displayLimit)
        val showMoreNeeded = themeManager.availableThemes.size > displayLimit
        val totalItems = displayThemesCount + (if (showMoreNeeded) 1 else 0)

        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier.weight(1f).padding(8.dp),
            contentPadding = PaddingValues(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(totalItems) { index ->
                if (index == displayThemesCount && showMoreNeeded) {
                    val context = LocalContext.current
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable {
                            val intent = android.content.Intent(context, com.uj.desh.ui.activities.ThemeActivity::class.java).apply {
                                addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            context.startActivity(intent)
                        }
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(55.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(themeManager.currentTheme.colors.funcKeyBg.toComposeColor().copy(alpha = 0.5f))
                                .border(1.dp, textColor.copy(0.15f), RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Palette,
                                contentDescription = "Show More Themes",
                                tint = textColor.copy(0.7f),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Text("Show More", fontSize = 10.sp, color = textColor.copy(0.6f), maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Medium)
                    }
                } else {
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
        }


    }
}
