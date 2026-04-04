package com.uj.desh.ui.activities

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import com.uj.desh.ui.screens.MainActivityScreen
import com.uj.desh.ui.screens.Step2SelectKeyboardScreen
import com.uj.desh.ui.screens.KeyboardInfoCompose
import com.uj.desh.ui.screens.Step3KeyboardReadyScreen

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            MainActivityContent(
                onNavigateToHome = {
                    startActivity(Intent(this@MainActivity, HomeActivity::class.java))
                    finish()
                },
                onOpenKeyboardSettings = {
                    openKeyboardSettings()
                },
                activity = this@MainActivity
            )
        }
    }

    override fun onResume() {
        super.onResume()
    }

    fun openKeyboardSettings() {
        startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
    }

    fun setDefaultKeyboard(keyboardId: String) {
        // Handle setting the default keyboard
        when {
            keyboardId.contains("desh", ignoreCase = true) || keyboardId == packageName -> {
                // Desh keyboard selected - just acknowledge, don't open settings
            }
            keyboardId.contains("bobble", ignoreCase = true) -> {
                // Handle Bobble keyboard
            }
            keyboardId.contains("gboard", ignoreCase = true) -> {
                // Handle Gboard
            }
        }
    }

    fun isKeyboardEnabled(): Boolean {
        val inputMethodManager = this.getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
        val inputMethods = inputMethodManager.enabledInputMethodList
        return inputMethods.any { it.packageName == packageName }
    }

    fun getEnabledKeyboards(): List<KeyboardInfoCompose> {
        val inputMethodManager = this.getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
        val enabledMethods = inputMethodManager.enabledInputMethodList

        val keyboards = mutableListOf<KeyboardInfoCompose>()

        enabledMethods.forEach { inputMethodInfo ->
            val label = inputMethodInfo.loadLabel(packageManager).toString()
            val packageName = inputMethodInfo.packageName

            android.util.Log.d("KeyboardDetection", "Found keyboard: $label ($packageName)")

            keyboards.add(
                KeyboardInfoCompose(
                    id = packageName,
                    label = label,
                    packageName = packageName
                )
            )
        }

        return keyboards
    }

    @Suppress("UNUSED")
    fun checkKeyboardStatus(): Boolean {
        val inputMethodManager = this.getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
        val inputMethods = inputMethodManager.enabledInputMethodList
        return inputMethods.any { it.packageName == packageName }
    }
}

@Composable
private fun MainActivityContent(
    onNavigateToHome: () -> Unit,
    onOpenKeyboardSettings: () -> Unit,
    activity: MainActivity
) {
    val currentStep = remember { mutableIntStateOf(1) }
    val enabledKeyboardsList = remember { mutableStateOf(listOf<KeyboardInfoCompose>()) }

    // Initialize step based on keyboard status
    LaunchedEffect(Unit) {
        if (activity.isKeyboardEnabled()) {
            currentStep.intValue = 2
            enabledKeyboardsList.value = activity.getEnabledKeyboards()
        } else {
            currentStep.intValue = 1
        }
    }

    val step by currentStep
    val keyboards by enabledKeyboardsList

    when (step) {
        1 -> {
            MainActivityScreen(
                onActivateClick = onOpenKeyboardSettings
            )
        }
        2 -> {
            Step2SelectKeyboardScreen(
                onSelectKeyboard = { keyboardId ->
                    activity.setDefaultKeyboard(keyboardId)
                    currentStep.intValue = 3
                },
                onSkip = { currentStep.intValue = 3 },
                enabledKeyboardsInfo = keyboards
            )
        }
        else -> {
            Step3KeyboardReadyScreen(
                onDone = onNavigateToHome
            )
        }
    }
}