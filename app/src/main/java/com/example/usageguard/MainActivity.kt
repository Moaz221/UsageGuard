package com.example.usageguard

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.example.usageguard.data.PreferenceManager
import com.example.usageguard.ui.screens.Home.HomeScreen
import com.example.usageguard.ui.theme.UsageGuardTheme
import kotlinx.coroutines.launch
import com.example.usageguard.ui.permissions.PermissionScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            UsageGuardTheme {
                val context = LocalContext.current
                val prefManager = remember { PreferenceManager(context) }
                val scope = rememberCoroutineScope()

                // ⭐ نستخدم false كقيمة ابتدائية للـ State لمنع الشاشة البيضاء
                val isOnboardingCompleted by prefManager.isOnboardingCompleted
                    .collectAsState(initial = false)

                val isPermissionCompleted by prefManager.isPermissionCompleted
                    .collectAsState(initial = false)

                when {
                    // 1️⃣ إذا لم يكمل الـ Onboarding
                    !isOnboardingCompleted -> {
                        HomeScreen(
                            showOnboarding = true,
                            onFinished = {
                                scope.launch {
                                    prefManager.saveOnboardingCompleted()
                                }
                            }
                        )
                    }

                    // 2️⃣ إذا لم يكمل الصلاحيات
                    !isPermissionCompleted -> {
                        PermissionScreen(
                            onAllGranted = {
                                scope.launch {
                                    prefManager.savePermissionCompleted()
                                }
                            }
                        )
                    }

                    // 3️⃣ التشغيل الطبيعي
                    else -> {
                        HomeScreen(
                            showOnboarding = false,
                            onFinished = {}
                        )
                    }
                }
            }
        }
    }
}
