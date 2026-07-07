package com.example.kidslauncher.navigation

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.kidslauncher.data.AllowedAppRepository
import com.example.kidslauncher.data.InstalledAppRepository
import com.example.kidslauncher.data.PinRepository
import com.example.kidslauncher.launcher.AppLauncher
import com.example.kidslauncher.model.AppInfo
import com.example.kidslauncher.monitor.LockTaskController
import com.example.kidslauncher.ui.InitialSetupScreen
import com.example.kidslauncher.ui.KidsHomeScreen
import com.example.kidslauncher.ui.ParentPinScreen
import com.example.kidslauncher.ui.ParentSettingsScreen
import kotlinx.coroutines.launch

data class PinRequest(
    val purpose: String,
    val packageName: String? = null
)

@Composable
fun AppNavGraph(
    initialRoute: String,
    pendingPinRequest: PinRequest?,
    returnHomeSignal: Int,
    onPendingPinRequestConsumed: () -> Unit,
    installedAppRepository: InstalledAppRepository,
    allowedAppRepository: AllowedAppRepository,
    pinRepository: PinRepository,
    appLauncher: AppLauncher,
    lockTaskController: LockTaskController,
    onExternalLaunch: () -> Unit,
    onExitApproved: () -> Unit
) {
    val navController = rememberNavController()
    val scope = rememberCoroutineScope()
    var installedApps by remember { mutableStateOf<List<AppInfo>>(emptyList()) }
    val allowedPackages by allowedAppRepository.allowedPackages.collectAsState(initial = emptySet())
    val temporaryAllowanceMinutes by allowedAppRepository.temporaryAllowanceMinutes.collectAsState(initial = 5)

    LaunchedEffect(Unit) {
        installedApps = installedAppRepository.getLaunchableApps()
    }

    LaunchedEffect(pendingPinRequest) {
        pendingPinRequest?.let { request ->
            navController.navigate(Routes.pin(request.purpose, request.packageName)) {
                popUpTo(Routes.Home)
                launchSingleTop = true
            }
            onPendingPinRequestConsumed()
        }
    }

    LaunchedEffect(returnHomeSignal) {
        if (returnHomeSignal > 0 && pinRepository.isPinSet()) {
            navController.navigate(Routes.Home) {
                popUpTo(Routes.Home) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = initialRoute
    ) {
        composable(Routes.Setup) {
            InitialSetupScreen(
                onCreatePin = { pin ->
                    pinRepository.setPin(pin)
                    navController.navigate(Routes.Home) {
                        popUpTo(Routes.Setup) { inclusive = true }
                    }
                },
                onOpenHomeSettings = {
                    scope.launch {
                        allowedAppRepository.grantTemporaryAccess()
                        onExternalLaunch()
                        appLauncher.openHomeSettings()
                    }
                },
                onOpenUsageAccessSettings = {
                    scope.launch {
                        allowedAppRepository.grantTemporaryAccess()
                        onExternalLaunch()
                        appLauncher.openUsageAccessSettings()
                    }
                },
                onOpenAccessibilitySettings = {
                    scope.launch {
                        allowedAppRepository.grantTemporaryAccess()
                        onExternalLaunch()
                        appLauncher.openAccessibilitySettings()
                    }
                }
            )
        }

        composable(Routes.Home) {
            val homeApps = remember(installedApps, allowedPackages) {
                installedApps.filter { it.packageName in allowedPackages }
            }
            KidsHomeScreen(
                apps = homeApps,
                onAppClick = { app ->
                    onExternalLaunch()
                    appLauncher.launchPackage(app.packageName)
                },
                onSettingsClick = {
                    navController.navigate(Routes.pin(PinPurpose.Settings))
                },
                onExitAttempt = {
                    navController.navigate(Routes.pin(PinPurpose.Exit))
                }
            )
        }

        composable(
            route = Routes.Pin,
            arguments = listOf(
                navArgument("purpose") {
                    type = NavType.StringType
                    defaultValue = PinPurpose.Settings
                },
                navArgument("packageName") {
                    type = NavType.StringType
                    defaultValue = ""
                }
            )
        ) { backStackEntry ->
            val purpose = backStackEntry.arguments?.getString("purpose").orEmpty()
            val packageName = backStackEntry.arguments
                ?.getString("packageName")
                ?.takeIf { it.isNotBlank() }
                ?.let(Uri::decode)

            ParentPinScreen(
                purpose = purpose,
                packageName = packageName,
                onVerifyPin = { pin -> pinRepository.verifyPin(pin) },
                onVerified = {
                    if (purpose == PinPurpose.Settings) {
                        navController.navigate(Routes.Settings) {
                            popUpTo(Routes.Home)
                            launchSingleTop = true
                        }
                    } else if (purpose == PinPurpose.Exit) {
                        allowedAppRepository.grantTemporaryAccess()
                        navController.navigate(Routes.Home) {
                            popUpTo(Routes.Home) { inclusive = true }
                        }
                        onExternalLaunch()
                        onExitApproved()
                    } else {
                        allowedAppRepository.grantTemporaryAccess()
                        navController.navigate(Routes.Home) {
                            popUpTo(Routes.Home) { inclusive = true }
                        }
                        packageName?.let {
                            onExternalLaunch()
                            appLauncher.launchPackage(it)
                        }
                    }
                },
                onFailed = {
                    navController.navigate(Routes.Home) {
                        popUpTo(Routes.Home) { inclusive = true }
                    }
                },
                onBack = {
                    navController.navigate(Routes.Home) {
                        popUpTo(Routes.Home) { inclusive = true }
                    }
                }
            )
        }

        composable(Routes.Settings) {
            ParentSettingsScreen(
                installedApps = installedApps,
                savedAllowedPackages = allowedPackages,
                temporaryAllowanceMinutes = temporaryAllowanceMinutes,
                onSave = { packages, minutes ->
                    allowedAppRepository.setAllowedPackages(packages)
                    allowedAppRepository.setTemporaryAllowanceMinutes(minutes)
                    lockTaskController.setLockTaskPackages(packages)
                },
                onChangePin = { currentPin, newPin ->
                    pinRepository.changePin(currentPin, newPin)
                },
                onOpenHomeSettings = {
                    scope.launch {
                        allowedAppRepository.grantTemporaryAccess()
                        onExternalLaunch()
                        appLauncher.openHomeSettings()
                    }
                },
                onOpenUsageAccessSettings = {
                    scope.launch {
                        allowedAppRepository.grantTemporaryAccess()
                        onExternalLaunch()
                        appLauncher.openUsageAccessSettings()
                    }
                },
                onOpenAccessibilitySettings = {
                    scope.launch {
                        allowedAppRepository.grantTemporaryAccess()
                        onExternalLaunch()
                        appLauncher.openAccessibilitySettings()
                    }
                },
                onBack = {
                    navController.navigate(Routes.Home) {
                        popUpTo(Routes.Home) { inclusive = true }
                    }
                }
            )
        }
    }
}

object Routes {
    const val Setup = "setup"
    const val Home = "home"
    const val Settings = "settings"
    const val Pin = "pin?purpose={purpose}&packageName={packageName}"

    fun pin(purpose: String, packageName: String? = null): String {
        return "pin?purpose=$purpose&packageName=${Uri.encode(packageName.orEmpty())}"
    }
}

object PinPurpose {
    const val Settings = "settings"
    const val Restricted = "restricted"
    const val Exit = "exit"
}
