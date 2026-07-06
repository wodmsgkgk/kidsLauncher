package com.example.kidslauncher.monitor

import android.app.Activity
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import com.example.kidslauncher.security.KidsDeviceAdminReceiver

class LockTaskController(context: Context) {
    private val appContext = context.applicationContext
    private val devicePolicyManager = appContext.getSystemService(DevicePolicyManager::class.java)
    private val adminComponent = ComponentName(appContext, KidsDeviceAdminReceiver::class.java)

    fun isDeviceOwner(): Boolean {
        return devicePolicyManager.isDeviceOwnerApp(appContext.packageName)
    }

    fun setLockTaskPackages(allowedPackages: Set<String>) {
        if (!isDeviceOwner()) return
        val packages = (allowedPackages + appContext.packageName).toTypedArray()
        devicePolicyManager.setLockTaskPackages(adminComponent, packages)
    }

    fun startLockTask(activity: Activity) {
        if (isDeviceOwner()) {
            activity.startLockTask()
        }
    }

    fun stopLockTask(activity: Activity) {
        if (isDeviceOwner()) {
            activity.stopLockTask()
        }
    }
}
