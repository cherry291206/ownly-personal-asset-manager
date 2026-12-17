package com.ownly.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.*
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.ownly.app.ui.navigation.OwnlyAppShell
import com.ownly.app.ui.screens.MainViewModel
import com.ownly.app.ui.screens.auth.AuthScreen
import com.ownly.app.ui.screens.auth.AuthViewModel
import com.ownly.app.ui.screens.auth.OnboardingScreen
import com.ownly.app.ui.screens.auth.SplashScreen
import com.ownly.app.ui.theme.OwnlyTheme
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val container = (application as OwnlyApplication).container
        val authViewModel = AuthViewModel(container.repository)
        val mainViewModel = MainViewModel(applicationContext, container.repository)

        setContent {
            val themePref by container.repository.themePreferenceFlow.collectAsState(initial = "SYSTEM")
            val onboardingDone by container.repository.onboardingDoneFlow.collectAsState(initial = null as Boolean?)
            val currentUser by container.repository.currentUserFlow.collectAsState(initial = null)
            val widthSizeClass = calculateWindowSizeClass(this).widthSizeClass

            var splashFinished by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) {
                delay(450)
                splashFinished = true
            }

            OwnlyTheme(themePreference = themePref) {
                when {
                    !splashFinished || onboardingDone == null -> SplashScreen()
                    onboardingDone == false -> OnboardingScreen(onFinish = { authViewModel.completeOnboarding() })
                    currentUser == null -> AuthScreen(viewModel = authViewModel)
                    else -> OwnlyAppShell(viewModel = mainViewModel, widthSizeClass = widthSizeClass)
                }
            }
        }
    }
}
