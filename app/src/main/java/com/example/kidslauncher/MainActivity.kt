package com.example.kidslauncher

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.kidslauncher.data.AllowedAppRepository
import com.example.kidslauncher.data.InstalledAppRepository
import com.example.kidslauncher.data.PinRepository
import com.example.kidslauncher.launcher.AppLauncher
import com.example.kidslauncher.monitor.LockTaskController
import com.example.kidslauncher.navigation.AppNavGraph
import com.example.kidslauncher.navigation.PinPurpose
import com.example.kidslauncher.navigation.PinRequest
import com.example.kidslauncher.navigation.Routes
import com.example.kidslauncher.ui.theme.KidsLauncherTheme

class MainActivity : ComponentActivity() {
    private lateinit var installedAppRepository: InstalledAppRepository
    private lateinit var allowedAppRepository: AllowedAppRepository
    private lateinit var pinRepository: PinRepository
    private lateinit var appLauncher: AppLauncher
    private lateinit var lockTaskController: LockTaskController
    private var pendingPinRequest by mutableStateOf<PinRequest?>(null)
    private var returnHomeSignal by mutableStateOf(0)
    private var suppressExitGuardUntil = 0L
    private var showExitPinOnResume = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        installedAppRepository = InstalledAppRepository(this)
        allowedAppRepository = AllowedAppRepository(this)
        pinRepository = PinRepository(this)
        appLauncher = AppLauncher(this)
        lockTaskController = LockTaskController(this)
        handleIntent(intent)
        val startRoute = if (pinRepository.isPinSet()) Routes.Home else Routes.Setup

        setContent {
            KidsLauncherTheme {
                AppNavGraph(
                    initialRoute = startRoute,
                    pendingPinRequest = pendingPinRequest,
                    returnHomeSignal = returnHomeSignal,
                    onPendingPinRequestConsumed = { pendingPinRequest = null },
                    installedAppRepository = installedAppRepository,
                    allowedAppRepository = allowedAppRepository,
                    pinRepository = pinRepository,
                    appLauncher = appLauncher,
                    lockTaskController = lockTaskController,
                    onExternalLaunch = ::allowExpectedExternalLaunch,
                    onExitApproved = ::allowExit
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (shouldShowExitPin()) {
            showExitPinOnResume = true
        }
    }

    override fun onResume() {
        super.onResume()
        if (showExitPinOnResume && shouldShowExitPin()) {
            showExitPinOnResume = false
            pendingPinRequest = PinRequest(PinPurpose.Exit)
        }
    }

    private fun handleIntent(intent: Intent?) {
        when (intent?.action) {
            AppLauncher.ACTION_RETURN_HOME -> returnHomeSignal += 1
            AppLauncher.ACTION_EXIT_REQUEST -> pendingPinRequest = PinRequest(PinPurpose.Exit)
            AppLauncher.ACTION_RESTRICTED_PACKAGE -> {
                val packageName = intent.getStringExtra(AppLauncher.EXTRA_RESTRICTED_PACKAGE).orEmpty()
                pendingPinRequest = PinRequest(PinPurpose.Restricted, packageName)
            }
        }
    }

    private fun allowExpectedExternalLaunch() {
        suppressExitGuardUntil = System.currentTimeMillis() + 3_000L
        showExitPinOnResume = false
    }

    private fun allowExit() {
        suppressExitGuardUntil = System.currentTimeMillis() + 5_000L
        showExitPinOnResume = false
        moveTaskToBack(true)
    }

    private fun shouldShowExitPin(): Boolean {
        return pinRepository.isPinSet() &&
            System.currentTimeMillis() >= suppressExitGuardUntil &&
            pendingPinRequest?.purpose != PinPurpose.Exit
    }
}
