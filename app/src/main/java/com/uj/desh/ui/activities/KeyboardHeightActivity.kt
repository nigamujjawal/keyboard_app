package com.uj.desh.ui.activities

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.uj.desh.keyboard.KeyboardSettings
import com.uj.desh.keyboard.DeshKeyboardUIScreen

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
                    IconButton(onClick = {}) { Icon(Icons.AutoMirrored.Outlined.HelpOutline, null, tint = Color.Black) }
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Intro Description Text
            Text(
                text = "Adjust the size and spacing of your keyboard.",
                fontSize = 14.sp,
                color = Color.Gray,
                modifier = Modifier.padding(start = 4.dp, top = 8.dp)
            )

            // Height Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp)),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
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
                        modifier = Modifier.padding(top = 4.dp, bottom = 4.dp)
                    )
                    
                    // Custom Slider (Thick active track, thin inactive track, ticks on inactive part)
                    CustomTickSlider(
                        value = sliderValue,
                        onValueChange = { newValue ->
                            sliderValue = newValue
                            val index = newValue.toInt().coerceIn(0, 3)
                            settings.keyboardHeightScale = scaleValues[index]
                        },
                        valueRange = 0f..3f,
                        steps = 2,
                        enabled = true,
                        greenColor = green
                    )
                    
                    Spacer(modifier = Modifier.height(4.dp))
                    
                    // Labels (S, M, L, XL)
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

            // Bottom Space Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp)),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column {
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
                                uncheckedThumbColor = Color.White,
                                uncheckedTrackColor = Color(0xFFE0E0E0)
                            )
                        )
                    }
                    
                    // Always show the slider, but gray it out if disabled
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .padding(bottom = 12.dp)
                    ) {
                        CustomTickSlider(
                            value = bottomSpaceSliderValue,
                            onValueChange = { newValue ->
                                bottomSpaceSliderValue = newValue
                                val index = newValue.toInt().coerceIn(0, 3)
                                settings.keyboardBottomSpaceScale = bottomSpaceScaleValues[index]
                            },
                            valueRange = 0f..3f,
                            steps = 2,
                            enabled = bottomSpaceEnabled,
                            greenColor = green
                        )
                        
                        Spacer(modifier = Modifier.height(4.dp))
                        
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
                                    fontWeight = if (isSelected && bottomSpaceEnabled) FontWeight.Bold else FontWeight.Normal,
                                    color = if (!bottomSpaceEnabled) {
                                        Color.LightGray
                                    } else if (isSelected) {
                                        green
                                    } else {
                                        Color.Gray
                                    }
                                )
                            }
                        }
                    }
                    
                    // Enable to adjust bottom space banner (if bottom space is disabled)
                    if (!bottomSpaceEnabled) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 20.dp),
                            thickness = 0.5.dp,
                            color = Color(0xFFEEEEEE)
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = null,
                                tint = Color.Gray,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Enable to adjust the bottom space",
                                fontSize = 12.sp,
                                color = Color.Gray
                            )
                        }
                    }
                }
            }
            
            // Show Key Borders Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp)),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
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
                            text = "Show borders around keys",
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
                            uncheckedThumbColor = Color.White,
                            uncheckedTrackColor = Color(0xFFE0E0E0)
                        )
                    )
                }
            }

            // Keyboard Preview Label
            Text(
                text = "Keyboard preview",
                fontSize = 13.sp,
                color = Color.Gray,
                modifier = Modifier.padding(start = 4.dp, top = 8.dp)
            )

            // Keyboard Preview
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White)
                    .border(1.dp, Color.LightGray.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
            ) {
                DeshKeyboardUIScreen(
                    onKeyPress = {},
                    onDelete = {},
                    onSpace = {},
                    onEnter = {}
                )
            }
            
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomTickSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    enabled: Boolean,
    greenColor: Color
) {
    val fraction = (value - valueRange.start) / (valueRange.endInclusive - valueRange.start)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp), // Standard slider height
        contentAlignment = Alignment.CenterStart
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
        ) {
            val width = size.width
            val y = size.height / 2
            val thumbRadiusPx = 10.dp.toPx()
            val trackWidth = width - 2 * thumbRadiusPx
            val activeTrackEnd = thumbRadiusPx + trackWidth * fraction
            
            val activeTrackColor = if (enabled) greenColor else Color.LightGray
            val inactiveTrackColor = Color(0xFFE5E5E5)
            
            // Draw inactive track (thin line: stroke width 3.dp)
            drawLine(
                color = inactiveTrackColor,
                start = Offset(thumbRadiusPx, y),
                end = Offset(width - thumbRadiusPx, y),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round
            )
            
            // Draw active track (thick line: stroke width 6.dp)
            if (fraction > 0f) {
                drawLine(
                    color = activeTrackColor,
                    start = Offset(thumbRadiusPx, y),
                    end = Offset(activeTrackEnd, y),
                    strokeWidth = 6.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
            
            // Draw ticks (dots at fraction positions: S, M, L, XL)
            val totalTicks = steps + 2
            for (i in 0 until totalTicks) {
                val tickFraction = i.toFloat() / (totalTicks - 1)
                val tickX = thumbRadiusPx + trackWidth * tickFraction
                
                // Draw tick dots on the inactive portion of the track
                if (tickFraction > fraction) {
                    drawCircle(
                        color = Color(0xFFB5B5B5),
                        radius = 2.5f.dp.toPx(),
                        center = Offset(tickX, y)
                    )
                }
            }
        }
        
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps,
            enabled = enabled,
            colors = SliderDefaults.colors(
                thumbColor = greenColor,
                activeTrackColor = Color.Transparent,
                inactiveTrackColor = Color.Transparent,
                activeTickColor = Color.Transparent,
                inactiveTickColor = Color.Transparent,
                disabledThumbColor = Color.LightGray,
                disabledActiveTrackColor = Color.Transparent,
                disabledInactiveTrackColor = Color.Transparent
            ),
            thumb = {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .shadow(1.dp, CircleShape)
                        .border(2.dp, Color.White, CircleShape)
                        .background(if (enabled) greenColor else Color.LightGray, CircleShape)
                )
            },
            modifier = Modifier.fillMaxWidth()
        )
    }
}
