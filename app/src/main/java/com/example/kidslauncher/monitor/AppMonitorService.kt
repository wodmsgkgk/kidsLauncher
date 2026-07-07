package com.example.kidslauncher.monitor

import android.accessibilityservice.AccessibilityService
import android.widget.Toast
import android.view.accessibility.AccessibilityEvent
import android.view.inputmethod.InputMethodManager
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
    private lateinit var inputMethodManager: InputMethodManager
    private var lastBlockedPackage: String? = null
    private var lastBlockedAt: Long = 0L

    override fun onServiceConnected() {
        allowedAppRepository = AllowedAppRepository(applicationContext)
        appLauncher = AppLauncher(applicationContext)
        inputMethodManager = getSystemService(InputMethodManager::class.java)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val packageName = event?.packageName?.toString() ?: return
        if (!::allowedAppRepository.isInitialized || isInputMethodPackage(packageName)) return
        if (isRecentAppsEvent(packageName, event)) {
            handleExitAttempt()
            return
        }
        if (shouldIgnore(packageName)) return
        val now = System.currentTimeMillis()
        if (lastBlockedPackage == packageName && now - lastBlockedAt < 2_500L) return
        scope.launch {
            val allowed = allowedAppRepository.isPackageAllowedOrTemporarilyAllowed(packageName)
            if (!allowed) {
                lastBlockedPackage = packageName
                lastBlockedAt = System.currentTimeMillis()
                returnToKidsHome()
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

    private fun isInputMethodPackage(packageName: String): Boolean {
        if (!::inputMethodManager.isInitialized) return false
        return inputMethodManager.enabledInputMethodList.any { inputMethod ->
            inputMethod.packageName == packageName
        } || packageName in knownInputMethodPackages
    }

    private fun isRecentAppsEvent(packageName: String, event: AccessibilityEvent): Boolean {
        if (packageName != "com.android.systemui") return false
        val className = event.className?.toString().orEmpty().lowercase()
        return "recent" in className || "overview" in className
    }

    private fun handleExitAttempt() {
        val now = System.currentTimeMillis()
        if (lastBlockedPackage == "system_exit" && now - lastBlockedAt < 2_500L) return
        lastBlockedPackage = "system_exit"
        lastBlockedAt = now
        performGlobalAction(GLOBAL_ACTION_HOME)
        appLauncher.openPinForExit()
    }

    private fun returnToKidsHome() {
        performGlobalAction(GLOBAL_ACTION_HOME)
        appLauncher.returnToKidsHome()
        Toast.makeText(
            applicationContext,
            "허용되지 않은 앱입니다. 키즈 런처를 종료하려면 보호자 PIN을 입력해 주세요.",
            Toast.LENGTH_LONG
        ).show()
    }

    companion object {
        private val knownInputMethodPackages = setOf(
            "com.google.android.inputmethod.latin",
            "com.samsung.android.honeyboard",
            "com.sec.android.inputmethod",
            "com.touchtype.swiftkey",
            "com.microsoft.swiftkey"
        )
    }
}
