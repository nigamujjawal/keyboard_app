package com.uj.desh.ui.activities

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.uj.desh.keyboard.KeyboardSettings

class KeyboardHeightActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            KeyboardHeightScreen(
                context = this,
                onBackClick = { finish() }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KeyboardHeightScreen(
    context: Context,
    onBackClick: () -> Unit
) {
    val settings = remember { KeyboardSettings(context) }
    
    // S (0.85f), M (1.0f), L (1.15f), XL (1.3f)
    val scaleValues = remember { listOf(0.85f, 1.0f, 1.15f, 1.3f) }
    val scaleLabels = remember { listOf("S", "M", "L", "XL") }
    
    val currentScale = settings.keyboardHeightScale
    var sliderValue by remember {
        val index = scaleValues.indexOfFirst { kotlin.math.abs(it - currentScale) < 0.05f }.coerceIn(0, 3)
        mutableFloatStateOf(index.toFloat())
    }
    
    var bottomSpaceEnabled by remember {
        mutableStateOf(settings.addBottomSpace)
    }

    val bottomSpaceScaleValues = remember { listOf(0.5f, 1.0f, 1.5f, 2.0f) }
    val bottomSpaceLabels = remember { listOf("S", "M", "L", "XL") }
    
    val currentBottomSpaceScale = settings.keyboardBottomSpaceScale
    var bottomSpaceSliderValue by remember {
        val index = bottomSpaceScaleValues.indexOfFirst { kotlin.math.abs(it - currentBottomSpaceScale) < 0.05f }.coerceIn(0, 3)
        mutableFloatStateOf(index.toFloat())
    }
    
    var showBordersEnabled by remember {
        mutableStateOf(settings.showKeyBorders)
    }

    val green = Color(0xFF2D7A5E)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Keyboard height", fontWeight = FontWeight.Bold, fontSize = 18.sp) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = {}) { Icon(Icons.Outlined.HelpOutline, null, tint = Color.Black) }
                    IconButton(onClick = {}) { Icon(Icons.Default.MoreVert, null, tint = Color.Black) }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        },
        containerColor = Color(0xFFF5F5F5)
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Slider Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp)),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp)
                ) {
                    Text(
                        text = "Height",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = green
                    )
                    Text(
                        text = "Change overall height of the keyboard",
                        fontSize = 13.sp,
                        color = Color.Gray,
                        modifier = Modifier.padding(top = 4.dp, bottom = 20.dp)
                    )
                    
                    // Slider
                    Slider(
                        value = sliderValue,
                        onValueChange = { newValue ->
                            sliderValue = newValue
                            val index = newValue.toInt().coerceIn(0, 3)
                            settings.keyboardHeightScale = scaleValues[index]
                        },
                        valueRange = 0f..3f,
                        steps = 2,
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = green,
                            inactiveTrackColor = Color(0xFFE0E0E0),
                            activeTickColor = Color.Transparent,
                            inactiveTickColor = Color.Transparent
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    
                    // S, M, L, XL Labels
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        scaleLabels.forEachIndexed { index, label ->
                            val isSelected = sliderValue.toInt() == index
                            Text(
                                text = label,
                                fontSize = 14.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) green else Color.Gray
                            )
                        }
                    }
                }
            }

            // Toggles Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp)),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 8.dp)
                ) {
                    // Bottom space Toggle
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Bottom space",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = Color.Black
                            )
                            Text(
                                text = "Add extra space at the bottom",
                                fontSize = 12.sp,
                                color = Color.Gray
                            )
                        }
                        Switch(
                            checked = bottomSpaceEnabled,
                            onCheckedChange = { isChecked ->
                                bottomSpaceEnabled = isChecked
                                settings.addBottomSpace = isChecked
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = green,
                                uncheckedThumbColor = Color.Gray,
                                uncheckedTrackColor = Color(0xFFE0E0E0)
                            )
                        )
                    }
                    
                    if (bottomSpaceEnabled) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                                .padding(bottom = 20.dp)
                        ) {
                            Slider(
                                value = bottomSpaceSliderValue,
                                onValueChange = { newValue ->
                                    bottomSpaceSliderValue = newValue
                                    val index = newValue.toInt().coerceIn(0, 3)
                                    settings.keyboardBottomSpaceScale = bottomSpaceScaleValues[index]
                                },
                                valueRange = 0f..3f,
                                steps = 2,
                                colors = SliderDefaults.colors(
                                    thumbColor = Color.White,
                                    activeTrackColor = green,
                                    inactiveTrackColor = Color(0xFFE0E0E0),
                                    activeTickColor = Color.Transparent,
                                    inactiveTickColor = Color.Transparent
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                            
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                bottomSpaceLabels.forEachIndexed { index, label ->
                                    val isSelected = bottomSpaceSliderValue.toInt() == index
                                    Text(
                                        text = label,
                                        fontSize = 14.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSelected) green else Color.Gray
                                    )
                                }
                            }
                        }
                    }
                    
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 20.dp),
                        thickness = 0.5.dp,
                        color = Color(0xFFEEEEEE)
                    )
                    
                    // Show key borders Toggle
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Show key borders",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = Color.Black
                            )
                            Text(
                                text = "Show borders for keys",
                                fontSize = 12.sp,
                                color = Color.Gray
                            )
                        }
                        Switch(
                            checked = showBordersEnabled,
                            onCheckedChange = { isChecked ->
                                showBordersEnabled = isChecked
                                settings.showKeyBorders = isChecked
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = green,
                                uncheckedThumbColor = Color.Gray,
                                uncheckedTrackColor = Color(0xFFE0E0E0)
                            )
                        )
                    }
                }
            }
        }
    }
}
