package com.focusreminders

import android.os.Bundle
import android.view.WindowManager
import android.view.inputmethod.InputMethodManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.focusreminders.ui.HomeScreen
import com.focusreminders.ui.theme.FocusRemindersTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.setSoftInputMode(
            WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN
                or WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE,
        )
        enableEdgeToEdge()
        setContent {
            FocusRemindersTheme {
                ReminderPermissionsGate {
                    Surface(modifier = Modifier.fillMaxSize()) {
                        HomeScreen()
                    }
                }
            }
        }
        window.decorView.post { hideKeyboardAndClearFocus() }
    }

    private fun hideKeyboardAndClearFocus() {
        currentFocus?.clearFocus()
        val imm = getSystemService(InputMethodManager::class.java) ?: return
        imm.hideSoftInputFromWindow(window.decorView.windowToken, 0)
    }
}