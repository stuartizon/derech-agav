package com.derechagav

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.derechagav.onboarding.OnboardingScreen
import com.derechagav.ui.theme.DerechAgavTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DerechAgavTheme {
                // "Get started" goes nowhere yet; the map comes next.
                OnboardingScreen(onGetStarted = {})
            }
        }
    }
}
