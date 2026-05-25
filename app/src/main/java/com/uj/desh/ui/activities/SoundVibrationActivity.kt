package com.uj.desh.ui.activities

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.HelpOutline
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

class SoundVibrationActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            SoundVibrationScreen(
                context = this,
                onBackClick = { finish() }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SoundVibrationScreen(
    context: Context,
    onBackClick: () -> Unit
) {
    val settings = remember { KeyboardSettings(context) }
    val green = Color(0xFF2D7A5E)

    var soundEnabled by remember { mutableStateOf(settings.soundOnKey) }
    var soundVolume by remember { mutableFloatStateOf(settings.keypressSoundVolume) }
    var vibrateEnabled by remember { mutableStateOf(settings.vibrateOnKey) }
    var vibrationDuration by remember { mutableFloatStateOf(settings.keypressVibrationDuration.toFloat()) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Sound & vibration", fontWeight = FontWeight.Bold, fontSize = 18.sp) },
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
        floatingActionButton = {
            FloatingActionButton(
                onClick = {},
                containerColor = green,
                contentColor = Color.White,
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Default.Keyboard, contentDescription = "Keyboard")
            }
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
                    // Sound Toggle Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Sound",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = Color.Black
                            )
                            Text(
                                text = "Sound on key press",
                                fontSize = 12.sp,
                                color = Color.Gray
                            )
                        }
                        Switch(
                            checked = soundEnabled,
                            onCheckedChange = { isChecked ->
                                soundEnabled = isChecked
                                settings.soundOnKey = isChecked
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = green,
                                uncheckedThumbColor = Color.Gray,
                                uncheckedTrackColor = Color(0xFFE0E0E0)
                            )
                        )
                    }

                    // Sound Level Row
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "Sound level",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = if (soundEnabled) Color.Black else Color.Gray
                        )
                        Text(
                            text = "${(soundVolume * 100).toInt()}%",
                            fontSize = 12.sp,
                            color = if (soundEnabled) Color.Gray else Color.LightGray,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                        CustomSoundVibrationSlider(
                            value = soundVolume,
                            onValueChange = { newValue ->
                                soundVolume = newValue
                                settings.keypressSoundVolume = newValue
                            },
                            valueRange = 0f..1f,
                            enabled = soundEnabled,
                            greenColor = green,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                        thickness = 0.5.dp,
                        color = Color(0xFFEEEEEE)
                    )

                    // Vibrate Toggle Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Vibrate",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = Color.Black
                            )
                            Text(
                                text = "Vibrate on key press",
                                fontSize = 12.sp,
                                color = Color.Gray
                            )
                        }
                        Switch(
                            checked = vibrateEnabled,
                            onCheckedChange = { isChecked ->
                                vibrateEnabled = isChecked
                                settings.vibrateOnKey = isChecked
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = green,
                                uncheckedThumbColor = Color.Gray,
                                uncheckedTrackColor = Color(0xFFE0E0E0)
                            )
                        )
                    }

                    // Vibration Level Row
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "Vibration level",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = if (vibrateEnabled) Color.Black else Color.Gray
                        )
                        Text(
                            text = "${vibrationDuration.toInt()} ms",
                            fontSize = 12.sp,
                            color = if (vibrateEnabled) Color.Gray else Color.LightGray,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                        CustomSoundVibrationSlider(
                            value = vibrationDuration,
                            onValueChange = { newValue ->
                                vibrationDuration = newValue
                                settings.keypressVibrationDuration = newValue.toInt()
                            },
                            valueRange = 0f..200f,
                            enabled = vibrateEnabled,
                            greenColor = green,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomSoundVibrationSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    enabled: Boolean,
    greenColor: Color,
    modifier: Modifier = Modifier
) {
    val fraction = (value - valueRange.start) / (valueRange.endInclusive - valueRange.start)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp),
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
        }

        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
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
