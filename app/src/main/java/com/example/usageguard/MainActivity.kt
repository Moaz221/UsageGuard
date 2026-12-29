package com.example.usageguard

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.example.usageguard.data.PreferenceManager
import com.example.usageguard.utils.QuickBlock
import com.example.usageguard.data.service.BackgroundMonitorService
import com.example.usageguard.ui.permissions.PermissionScreen
import com.example.usageguard.ui.screens.Home.HomeScreen
import com.example.usageguard.ui.screens.splash.SplashScreen
import com.example.usageguard.ui.theme.UsageGuardTheme
import com.google.android.gms.ads.MobileAds
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    companion object {
        /** الـwidget بيبعت الـextra ده لما المستخدم يدوس "احجب أعلى تطبيق" */
        const val EXTRA_BLOCK_TOP_APP = "extra_block_top_app"
    }

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* ignore */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // ⭐ AdMob
        try {
            MobileAds.initialize(this) { initStatus ->
                Log.d("AdMob", "✅ AdMob initialized")
            }
        } catch (e: Exception) {
            Log.e("AdMob", "❌ Failed: ${e.message}")
        }

        // ⭐ Notifications permission (Android 13+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        // ⭐ Background service
        startBackgroundMonitorService()

        // ⭐ جاي من زرار الـwidget؟
        handleIntent(intent)

        setContent {
            UsageGuardTheme {
                val context = LocalContext.current
                val prefManager = remember { PreferenceManager(context) }
                val scope = rememberCoroutineScope()

                // ✅ Splash بحد أدنى وحد أقصى
                var splashFinished by remember { mutableStateOf(false) }
                var loadedOnboarding by remember { mutableStateOf<Boolean?>(null) }
                var loadedPermission by remember { mutableStateOf<Boolean?>(null) }

                // ⏱️ Splash timer (1.5 ثانية كحد أقصى)
                LaunchedEffect(Unit) {
                    delay(1500)
                    splashFinished = true
                }

                // 📥 تحميل القيم من الـ DataStore بأمان
                LaunchedEffect(Unit) {
                    try {
                        prefManager.isOnboardingCompleted.collect {
                            loadedOnboarding = it
                            Log.d("MainActivity", "Onboarding loaded: $it")
                        }
                    } catch (e: Exception) {
                        Log.e("MainActivity", "Error loading onboarding: ${e.message}")
                        loadedOnboarding = false
                    }
                }

                LaunchedEffect(Unit) {
                    try {
                        prefManager.isPermissionCompleted.collect {
                            loadedPermission = it
                            Log.d("MainActivity", "Permission loaded: $it")
                        }
                    } catch (e: Exception) {
                        Log.e("MainActivity", "Error loading permission: ${e.message}")
                        loadedPermission = false
                    }
                }

                // 🚨 Safety net: لو DataStore اتعطل لأي سبب، بعد 3 ثواني روح للـ Onboarding
                LaunchedEffect(Unit) {
                    delay(3000)
                    if (loadedOnboarding == null) {
                        Log.w("MainActivity", "⚠️ DataStore timeout - defaulting to false")
                        loadedOnboarding = false
                    }
                    if (loadedPermission == null) {
                        loadedPermission = false
                    }
                }

                val isReady = splashFinished &&
                        loadedOnboarding != null &&
                        loadedPermission != null

                when {
                    !isReady -> {
                        SplashScreen()
                    }
                    loadedOnboarding == false -> {
                        HomeScreen(
                            showOnboarding = true,
                            onFinished = {
                                scope.launch {
                                    prefManager.saveOnboardingCompleted()
                                }
                            }
                        )
                    }
                    loadedPermission == false -> {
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

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(EXTRA_BLOCK_TOP_APP, false) != true) return

        intent.removeExtra(EXTRA_BLOCK_TOP_APP)
        lifecycleScope.launch {
            val blocked = try {
                QuickBlock.blockTopApp(applicationContext)
            } catch (e: Exception) {
                Log.e("MainActivity", "QuickBlock failed: ${e.message}")
                null
            }

            val message = blocked?.let { getString(R.string.blocked_toast, it.name) }
                ?: getString(R.string.blocked_none)
            Toast.makeText(this@MainActivity, message, Toast.LENGTH_SHORT).show()
        }
    }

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
            Log.e("MainActivity", "Service start failed: ${e.message}")
        }
    }
}