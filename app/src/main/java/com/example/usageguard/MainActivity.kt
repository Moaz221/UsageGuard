package com.example.usageguard

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.example.usageguard.data.PreferenceManager
import com.example.usageguard.data.service.BackgroundMonitorService
import com.example.usageguard.ui.permissions.PermissionScreen
import com.example.usageguard.ui.screens.Home.HomeScreen
import com.example.usageguard.ui.theme.UsageGuardTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* ignore */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // ⭐ طلب صلاحية الإشعارات (Android 13+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        // ⭐⭐⭐ تشغيل خدمة المراقبة في الخلفية
        startBackgroundMonitorService()

        setContent {
            UsageGuardTheme {
                val context = LocalContext.current
                val prefManager = remember { PreferenceManager(context) }
                val scope = rememberCoroutineScope()

                val isOnboardingCompleted by prefManager.isOnboardingCompleted
                    .collectAsState(initial = false)

                val isPermissionCompleted by prefManager.isPermissionCompleted
                    .collectAsState(initial = false)

                when {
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

                    !isPermissionCompleted -> {
                        PermissionScreen(
                            onAllGranted = {
                                scope.launch {
                                    prefManager.savePermissionCompleted()
                                }
                            }
                        )
                    }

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

    // ⭐⭐⭐ تشغيل خدمة المراقبة الدائمة
    private fun startBackgroundMonitorService() {
        val intent = Intent(this, BackgroundMonitorService::class.java).apply {
            action = BackgroundMonitorService.ACTION_START
        }

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(intent)
            } else {
                startService(intent)
            }
        } catch (e: Exception) {
            // ignore
        }
    }
}