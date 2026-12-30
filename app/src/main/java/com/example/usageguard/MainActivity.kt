package com.example.usageguard

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.VpnService
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.example.usageguard.data.PreferenceManager
import com.example.usageguard.data.service.SmartVpnService
import com.example.usageguard.utils.AppLocale
import com.example.usageguard.utils.QuickBlock
import com.example.usageguard.data.service.BackgroundMonitorService
import com.example.usageguard.ui.permissions.PermissionScreen
import com.example.usageguard.ui.screens.Home.HomeScreen
import com.example.usageguard.ui.screens.splash.SplashScreen
import com.example.usageguard.ui.theme.UsageGuardTheme
import com.google.android.gms.ads.MobileAds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    companion object {
        /** الـwidget والإشعار بيبعتوا الـextra ده لما المستخدم يدوس "احجب أعلى تطبيق" */
        const val EXTRA_BLOCK_TOP_APP = "extra_block_top_app"

        /** إشعار Data Shield بيفتح التطبيق على الإعدادات */
        const val EXTRA_OPEN_SETTINGS = "extra_open_settings"
    }

    private val showVpnRequiredDialog = mutableStateOf(false)
    private val openSettingsRequest = mutableStateOf(false)
    private var pendingBlockAfterConsent = false

    private val vpnConsentLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            startShieldService()
            if (pendingBlockAfterConsent) {
                blockTopAppNow()
            }
        } else {
            Toast.makeText(this, R.string.vpn_needed_declined, Toast.LENGTH_LONG).show()
        }
        pendingBlockAfterConsent = false
    }

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocale.wrap(newBase))
    }

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* ignore */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // ⭐ AdMob — على ثريد منفصل عشان ميعطلش فتح التطبيق
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                MobileAds.initialize(applicationContext) {
                    Log.d("AdMob", "✅ AdMob initialized")
                }
            } catch (e: Exception) {
                Log.e("AdMob", "❌ Failed: ${e.message}")
            }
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

                // ⏱️ Splash قصير — أول ما الإعدادات توصل بنفتح على طول
                LaunchedEffect(Unit) {
                    delay(250)
                    splashFinished = true
                }

                // 📥 قراءة واحدة للإعدادات (first بدل collect) — أسرع بكتير
                LaunchedEffect(Unit) {
                    try {
                        loadedOnboarding = prefManager.isOnboardingCompleted.first()
                        Log.d("MainActivity", "Onboarding loaded: $loadedOnboarding")
                    } catch (e: Exception) {
                        Log.e("MainActivity", "Error loading onboarding: ${e.message}")
                        loadedOnboarding = false
                    }
                    try {
                        loadedPermission = prefManager.isPermissionCompleted.first()
                        Log.d("MainActivity", "Permission loaded: $loadedPermission")
                    } catch (e: Exception) {
                        Log.e("MainActivity", "Error loading permission: ${e.message}")
                        loadedPermission = false
                    }
                }

                // 🚨 Safety net: لو DataStore اتعطل لأي سبب
                LaunchedEffect(Unit) {
                    delay(1500)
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
                                // التقدّم فورًا — الكتابة في الداتا ستور بعدين (لو اتعطلت مش بيمنع الدخول)
                                loadedOnboarding = true
                                scope.launch { prefManager.saveOnboardingCompleted() }
                            }
                        )
                    }
                    loadedPermission == false -> {
                        PermissionScreen(
                            onAllGranted = {
                                loadedPermission = true
                                scope.launch { prefManager.savePermissionCompleted() }
                            }
                        )
                    }
                    else -> {
                        HomeScreen(
                            showOnboarding = false,
                            onFinished = {},
                            openSettings = openSettingsRequest.value
                        )
                    }
                }

                // ⭐ الحجب محتاج الحماية شغالة: نشرح السبب ونطلب موافقة الـVPN
                if (showVpnRequiredDialog.value) {
                    AlertDialog(
                        onDismissRequest = { showVpnRequiredDialog.value = false },
                        title = { Text(stringResource(R.string.vpn_needed_title)) },
                        text = { Text(stringResource(R.string.vpn_needed_message)) },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    showVpnRequiredDialog.value = false
                                    val prepareIntent = VpnService.prepare(this@MainActivity)
                                    if (prepareIntent != null) {
                                        pendingBlockAfterConsent = true
                                        vpnConsentLauncher.launch(prepareIntent)
                                    } else {
                                        blockTopAppNow(startShieldAfter = true)
                                    }
                                }
                            ) {
                                Text(stringResource(R.string.vpn_needed_confirm))
                            }
                        },
                        dismissButton = {
                            TextButton(
                                onClick = {
                                    showVpnRequiredDialog.value = false
                                    Toast.makeText(
                                        this@MainActivity,
                                        R.string.vpn_needed_declined,
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            ) {
                                Text(stringResource(R.string.vpn_needed_cancel))
                            }
                        }
                    )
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
        if (intent == null) return

        if (intent.getBooleanExtra(EXTRA_OPEN_SETTINGS, false)) {
            intent.removeExtra(EXTRA_OPEN_SETTINGS)
            openSettingsRequest.value = true
        }

        if (intent.getBooleanExtra(EXTRA_BLOCK_TOP_APP, false)) {
            intent.removeExtra(EXTRA_BLOCK_TOP_APP)
            requestBlockTopApp()
        }
    }

    /**
     * الحجب الفعلي محتاج الحماية (VPN) شغالة. لو الموافقة متخدة قبل كده بنكمل على طول،
     * ولو لأ بنشرح السبب ونطلب الموافقة الأول.
     */
    private fun requestBlockTopApp() {
        if (VpnService.prepare(this) == null) {
            blockTopAppNow(startShieldAfter = !isShieldRunning())
        } else {
            showVpnRequiredDialog.value = true
        }
    }

    private fun blockTopAppNow(startShieldAfter: Boolean = false) {
        lifecycleScope.launch {
            val blocked = try {
                QuickBlock.blockTopApp(applicationContext)
            } catch (e: Exception) {
                Log.e("MainActivity", "QuickBlock failed: ${e.message}")
                null
            }

            if (startShieldAfter) {
                startShieldService()
            }

            val message = blocked?.let { getString(R.string.blocked_toast, it.name) }
                ?: getString(R.string.blocked_none)
            Toast.makeText(this@MainActivity, message, Toast.LENGTH_SHORT).show()
        }
    }

    private fun isShieldRunning(): Boolean =
        getSharedPreferences("vpn_state", MODE_PRIVATE).getBoolean("is_running", false)

    private fun startShieldService() {
        val intent = Intent(this, SmartVpnService::class.java).apply {
            action = SmartVpnService.ACTION_START
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(intent)
            } else {
                startService(intent)
            }
        } catch (e: Exception) {
            Log.e("MainActivity", "Shield start failed: ${e.message}")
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