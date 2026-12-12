package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.configureAppCheck
import com.example.ui.SvAppShell
import com.example.ui.SvMainViewModel
import com.example.ui.theme.SvAiTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before UI or ViewModel creation.
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        setContent {
            val viewModel: SvMainViewModel = viewModel()
            val prefs by viewModel.preferences.collectAsStateWithLifecycle()

            SvAiTheme(darkTheme = prefs.darkTheme, accentHex = prefs.accentHex) {
                SvAppShell(viewModel = viewModel)
            }
        }
    }
}
