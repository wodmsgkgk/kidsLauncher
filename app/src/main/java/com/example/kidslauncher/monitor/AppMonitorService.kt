package com.example.kidslauncher.monitor

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import com.example.kidslauncher.data.AllowedAppRepository
import com.example.kidslauncher.launcher.AppLauncher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class AppMonitorService : AccessibilityService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var allowedAppRepository: AllowedAppRepository
    private lateinit var appLauncher: AppLauncher
    private var lastBlockedPackage: String? = null
    private var lastBlockedAt: Long = 0L

    override fun onServiceConnected() {
        allowedAppRepository = AllowedAppRepository(applicationContext)
        appLauncher = AppLauncher(applicationContext)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val packageName = event?.packageName?.toString() ?: return
        if (!::allowedAppRepository.isInitialized || shouldIgnore(packageName)) return
        val now = System.currentTimeMillis()
        if (lastBlockedPackage == packageName && now - lastBlockedAt < 2_500L) return
        scope.launch {
            val allowed = allowedAppRepository.isPackageAllowedOrTemporarilyAllowed(packageName)
            if (!allowed) {
                lastBlockedPackage = packageName
                lastBlockedAt = System.currentTimeMillis()
                performGlobalAction(GLOBAL_ACTION_HOME)
                appLauncher.openPinForRestrictedPackage(packageName)
            }
        }
    }

    override fun onInterrupt() {
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun shouldIgnore(packageName: String): Boolean {
        return packageName == applicationContext.packageName ||
            packageName == "android" ||
            packageName == "com.android.systemui" ||
            packageName == "com.android.permissioncontroller" ||
            packageName == "com.google.android.permissioncontroller" ||
            packageName == "com.android.packageinstaller" ||
            packageName == "com.google.android.packageinstaller"
    }
}
