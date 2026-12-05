package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.view.WindowCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.MainViewModel
import com.example.ui.navigation.AppNavigation
import com.example.ui.theme.SahityerIchheghuriTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContent {
            val viewModel: MainViewModel = viewModel()
            val selectedFont by viewModel.selectedBengaliFont.collectAsState()
            SahityerIchheghuriTheme(bengaliFont = selectedFont) {
                com.example.ui.theme.ProvideAdaptiveLayoutSpec {
                    AppNavigation(viewModel = viewModel)
                }
            }
        }
    }
}
