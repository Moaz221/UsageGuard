package com.example.usageguard

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.example.usageguard.data.PreferenceManager
import com.example.usageguard.ui.screens.HomeScreen.HomeScreen
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val context = LocalContext.current
            val prefManager = remember { PreferenceManager(context) }
            val scope = rememberCoroutineScope()

            // بنقرأ الحالة من الـ DataStore
            val isOnboardingCompleted by prefManager.isOnboardingCompleted.collectAsState(initial = null)
            if (isOnboardingCompleted != null) {
                // بنبعت الحالة الحالية للـ HomeScreen، وبنبعت دالة الحفظ كمان
                HomeScreen(
                    showOnboarding = isOnboardingCompleted == false,
                    onFinished = {
                        scope.launch {
                            prefManager.saveOnboardingCompleted()
                        }
                    }
                )
            }
        }
    }
}