package com.example.kidslauncher.launcher

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import com.example.kidslauncher.MainActivity

class AppLauncher(context: Context) {
    private val appContext = context.applicationContext

    fun launchPackage(packageName: String): Boolean {
        val intent = appContext.packageManager.getLaunchIntentForPackage(packageName) ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        appContext.startActivity(intent)
        return true
    }

    fun openHomeSettings() {
        startSettingsIntent(Settings.ACTION_HOME_SETTINGS)
    }

    fun openUsageAccessSettings() {
        startSettingsIntent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
    }

    fun openAccessibilitySettings() {
        startSettingsIntent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
    }

    fun openAppNotificationSettings() {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:${appContext.packageName}")
        }
        startIntent(intent)
    }

    fun returnToKidsHome() {
        val intent = Intent(appContext, MainActivity::class.java).apply {
            action = ACTION_RETURN_HOME
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        appContext.startActivity(intent)
    }

    fun openPinForExit() {
        val intent = Intent(appContext, MainActivity::class.java).apply {
            action = ACTION_EXIT_REQUEST
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        appContext.startActivity(intent)
    }

    fun openPinForRestrictedPackage(packageName: String) {
        val intent = Intent(appContext, MainActivity::class.java).apply {
            action = ACTION_RESTRICTED_PACKAGE
            putExtra(EXTRA_RESTRICTED_PACKAGE, packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        appContext.startActivity(intent)
    }

    private fun startSettingsIntent(action: String) {
        val intent = Intent(action)
        if (!startIntent(intent)) {
            startIntent(Intent(Settings.ACTION_SETTINGS))
        }
    }

    private fun startIntent(intent: Intent): Boolean {
        return runCatching {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            appContext.startActivity(intent)
        }.isSuccess
    }

    companion object {
        const val ACTION_RETURN_HOME = "com.example.kidslauncher.action.RETURN_HOME"
        const val ACTION_EXIT_REQUEST = "com.example.kidslauncher.action.EXIT_REQUEST"
        const val ACTION_RESTRICTED_PACKAGE = "com.example.kidslauncher.action.RESTRICTED_PACKAGE"
        const val EXTRA_RESTRICTED_PACKAGE = "restricted_package"
    }
}
