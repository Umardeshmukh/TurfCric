package com.scoree.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.scoree.app.domain.ThemePreference
import com.scoree.app.ui.navigation.ScoreeRoot
import com.scoree.app.ui.theme.ScoreeTheme
import com.scoree.app.ui.viewmodel.ScoreeViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as ScoreeApp).container
        setContent {
            val viewModel: ScoreeViewModel = viewModel(
                factory = ScoreeViewModel.Factory(container.repository, container.preferences)
            )
            val themePref by viewModel.themePreference.collectAsStateWithLifecycle()
            val darkTheme = when (themePref) {
                ThemePreference.SYSTEM -> isSystemInDarkTheme()
                ThemePreference.LIGHT -> false
                ThemePreference.DARK -> true
            }
            ScoreeTheme(darkTheme = darkTheme) {
                ScoreeRoot(viewModel = viewModel)
            }
        }
    }
}
