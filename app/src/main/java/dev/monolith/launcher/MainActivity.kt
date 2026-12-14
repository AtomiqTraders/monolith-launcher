package dev.monolith.launcher

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import dev.monolith.launcher.data.AppEntry
import dev.monolith.launcher.data.AppRepository
import dev.monolith.launcher.ui.LauncherScreen
import dev.monolith.launcher.ui.SystemStatus

class MainActivity : ComponentActivity() {

    private lateinit var repository: AppRepository
    private var appsState by mutableStateOf<List<AppEntry>>(emptyList())
    private var pinnedState by mutableStateOf<List<String>>(emptyList())
    private var statusState by mutableStateOf(SystemStatus())
    private var isDefaultState by mutableStateOf(false)

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            refreshApps()
        }
    }

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent == null) return
            val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
            val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
            val pct = if (level >= 0 && scale > 0) (level * 100) / scale else 100
            val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL
            statusState = statusState.copy(
                batteryPercent = pct,
                isCharging = charging,
                isOnline = checkOnline()
            )
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.BLACK),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.BLACK)
        )

        repository = AppRepository(this)
        refreshApps()

        val pkgFilter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        }
        ContextCompat.registerReceiver(this, packageReceiver, pkgFilter, ContextCompat.RECEIVER_EXPORTED)
        ContextCompat.registerReceiver(this, batteryReceiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED), ContextCompat.RECEIVER_EXPORTED)

        setContent {
            LauncherScreen(
                apps = appsState,
                pinnedPackages = pinnedState,
                systemStatus = statusState,
                isDefaultLauncher = isDefaultState,
                onLaunchApp = { repository.launchApp(it) },
                onTogglePin = { pkg ->
                    pinnedState = repository.togglePin(pkg)
                    refreshApps()
                },
                onAppInfo = { repository.openAppInfo(it) },
                onUninstallApp = { repository.uninstallApp(it) },
                onOpenHomeSettings = { repository.openDefaultLauncherSettings() }
            )
        }
    }

    override fun onResume() {
        super.onResume()
        isDefaultState = repository.isDefaultLauncher()
        statusState = statusState.copy(isOnline = checkOnline())
        refreshApps()
    }

    override fun onDestroy() {
        super.onDestroy()
        unregisterReceiver(packageReceiver)
        unregisterReceiver(batteryReceiver)
    }

    private fun refreshApps() {
        pinnedState = repository.getPinnedPackages()
        appsState = repository.loadApps()
    }

    private fun checkOnline(): Boolean {
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}
