package com.parlee.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.parlee.app.ui.ParleeRoot
import com.parlee.app.ui.ParleeViewModel
import com.parlee.app.ui.theme.ParleeTheme

class MainActivity : ComponentActivity() {

    private val viewModel: ParleeViewModel by viewModels { ParleeViewModel.Factory }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val dark = state.isDarkTheme
            // Ícones da status/navigation bar seguem o tema do app, não o do sistema.
            DisposableEffect(dark) {
                val style = if (dark) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                onDispose {}
            }
            ParleeTheme(darkTheme = dark) {
                ParleeRoot(viewModel)
            }
        }
    }
}
