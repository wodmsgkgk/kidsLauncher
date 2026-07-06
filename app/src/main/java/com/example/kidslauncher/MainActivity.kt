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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        installedAppRepository = InstalledAppRepository(this)
        allowedAppRepository = AllowedAppRepository(this)
        pinRepository = PinRepository(this)
        appLauncher = AppLauncher(this)
        lockTaskController = LockTaskController(this)
        pendingPinRequest = intent.toPinRequest()
        val startRoute = if (pinRepository.isPinSet()) Routes.Home else Routes.Setup

        setContent {
            KidsLauncherTheme {
                AppNavGraph(
                    initialRoute = startRoute,
                    pendingPinRequest = pendingPinRequest,
                    onPendingPinRequestConsumed = { pendingPinRequest = null },
                    installedAppRepository = installedAppRepository,
                    allowedAppRepository = allowedAppRepository,
                    pinRepository = pinRepository,
                    appLauncher = appLauncher,
                    lockTaskController = lockTaskController
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingPinRequest = intent.toPinRequest()
    }

    private fun Intent?.toPinRequest(): PinRequest? {
        if (this?.action != AppLauncher.ACTION_RESTRICTED_PACKAGE) return null
        val packageName = getStringExtra(AppLauncher.EXTRA_RESTRICTED_PACKAGE).orEmpty()
        return PinRequest(PinPurpose.Restricted, packageName)
    }
}
