package com.uj.desh.ui.activities

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.uj.desh.ui.screens.OnboardingMainScreen
import com.uj.desh.ui.screens.disposeOnboardingTTS
import com.uj.desh.ui.theme.DeshTheme

data class KeyboardInfoCompose(
    val id: String,
    val label: String,
    val packageName: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            DeshTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color(0xFF4CAF50)
                ) {
                    OnboardingMainScreen(
                        onOnboardingComplete = {
                            startActivity(Intent(this@MainActivity, HomeActivity::class.java))
                            finish()
                        }
                    )
                }
            }
        }
    }

    override fun onDestroy() {
        // dispose onboarding TTS if initialized
        try {
            disposeOnboardingTTS()
        } catch (e: Exception) {
            // ignore
        }
        super.onDestroy()
    }

    fun openKeyboardSettings() {
        startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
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
}
