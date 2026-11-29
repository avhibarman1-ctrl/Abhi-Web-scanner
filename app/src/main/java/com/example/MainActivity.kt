package com.example

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.LaptopMac
import androidx.compose.material.icons.outlined.PermMedia
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.LaptopMac
import androidx.compose.material.icons.rounded.PermMedia
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.ui.navigation.AboutRoute
import com.example.ui.navigation.DashboardRoute
import com.example.ui.navigation.DirectChatRoute
import com.example.ui.navigation.DownloadManagerRoute
import com.example.ui.navigation.MediaViewerRoute
import com.example.ui.navigation.PrivacyPolicyRoute
import com.example.ui.navigation.QrScannerRoute
import com.example.ui.navigation.SecuritySettingsRoute
import com.example.ui.navigation.SettingsRoute
import com.example.ui.navigation.StatusSaverRoute
import com.example.ui.navigation.WebSessionsRoute
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.AppLockScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DirectChatScreen
import com.example.ui.screens.DownloadManagerScreen
import com.example.ui.screens.MediaViewerScreen
import com.example.ui.screens.PrivacyPolicyScreen
import com.example.ui.screens.QrScannerScreen
import com.example.ui.screens.SecuritySettingsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StatusSaverScreen
import com.example.ui.screens.WebSessionsScreen
import com.example.ui.theme.AbhiWebScannerTheme
import com.example.ui.viewmodel.DirectChatViewModel
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.ScannerViewModel
import com.example.ui.viewmodel.StatusSaverViewModel
import com.example.ui.viewmodel.WebSessionsViewModel
import com.example.util.BiometricHelper

private data class TopLevelDestination(
    val route: Any,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
    val matches: (androidx.navigation.NavDestination?) -> Boolean,
)

class MainActivity : AppCompatActivity() {

    private val mainViewModel: MainViewModel by viewModels { MainViewModel.Factory }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)

        splashScreen.setKeepOnScreenCondition {
            !mainViewModel.isInitialized.value
        }

        enableEdgeToEdge()

        setContent {
            val preferences by mainViewModel.preferences.collectAsStateWithLifecycle()
            val networkStatus by mainViewModel.networkStatus.collectAsStateWithLifecycle()
            val isLocked by mainViewModel.isLocked.collectAsStateWithLifecycle()
            val lockError by mainViewModel.lockError.collectAsStateWithLifecycle()

            LaunchedEffect(preferences.isScreenshotBlocked) {
                if (preferences.isScreenshotBlocked) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_STOP) {
                        mainViewModel.onAppBackgrounded()
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            AbhiWebScannerTheme(themePreference = preferences.themePreference) {
                if (isLocked && preferences.isPinEnabled) {
                    AppLockScreen(
                        isBiometricAvailable = preferences.isBiometricEnabled && mainViewModel.isBiometricHardwareReady,
                        errorMessage = lockError,
                        onSubmitPin = mainViewModel::verifyPin,
                        onRequestBiometric = {
                            BiometricHelper.authenticate(
                                activity = this@MainActivity,
                                title = getString(R.string.app_name),
                                subtitle = getString(R.string.lock_use_biometric),
                                negativeText = getString(R.string.lock_enter_pin),
                                onSuccess = { mainViewModel.unlockWithBiometrics() },
                                onError = { /* Error handled cleanly; PIN remains available */ },
                            )
                        },
                        onClearError = mainViewModel::clearLockError,
                    )
                } else {
                    AbhiWebScannerRoot(
                        mainViewModel = mainViewModel,
                        networkStatus = networkStatus,
                    )
                }
            }
        }
    }
}

@Composable
private fun AbhiWebScannerRoot(
    mainViewModel: MainViewModel,
    networkStatus: com.example.util.NetworkStatus,
) {
    val navController = rememberNavController()
    val preferences by mainViewModel.preferences.collectAsStateWithLifecycle()

    val scannerViewModel: ScannerViewModel = viewModel(factory = ScannerViewModel.Factory)
    val webSessionsViewModel: WebSessionsViewModel = viewModel(factory = WebSessionsViewModel.Factory)
    val statusSaverViewModel: StatusSaverViewModel = viewModel(factory = StatusSaverViewModel.Factory)
    val directChatViewModel: DirectChatViewModel = viewModel(factory = DirectChatViewModel.Factory)

    val sessions by webSessionsViewModel.sessions.collectAsStateWithLifecycle()
    val savedMedia by statusSaverViewModel.savedMedia.collectAsStateWithLifecycle()

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val topDestinations = listOf(
        TopLevelDestination(
            route = DashboardRoute,
            labelRes = R.string.nav_dashboard,
            selectedIcon = Icons.Rounded.Dashboard,
            unselectedIcon = Icons.Outlined.Dashboard,
            testTag = "bottom_nav_dashboard",
            matches = { it?.hasRoute<DashboardRoute>() == true },
        ),
        TopLevelDestination(
            route = WebSessionsRoute,
            labelRes = R.string.nav_web_qr,
            selectedIcon = Icons.Rounded.LaptopMac,
            unselectedIcon = Icons.Outlined.LaptopMac,
            testTag = "bottom_nav_web",
            matches = { it?.hasRoute<WebSessionsRoute>() == true },
        ),
        TopLevelDestination(
            route = StatusSaverRoute,
            labelRes = R.string.nav_statuses,
            selectedIcon = Icons.Rounded.PermMedia,
            unselectedIcon = Icons.Outlined.PermMedia,
            testTag = "bottom_nav_statuses",
            matches = { it?.hasRoute<StatusSaverRoute>() == true },
        ),
        TopLevelDestination(
            route = SettingsRoute,
            labelRes = R.string.nav_settings,
            selectedIcon = Icons.Rounded.Settings,
            unselectedIcon = Icons.Outlined.Settings,
            testTag = "bottom_nav_settings",
            matches = { it?.hasRoute<SettingsRoute>() == true },
        ),
    )

    val showChromeNav = topDestinations.any { it.matches(currentDestination) }

    fun navigateTopLevel(route: Any) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (showChromeNav && !useNavRail) {
                    NavigationBar {
                        topDestinations.forEach { dest ->
                            val selected = dest.matches(currentDestination)
                            val label = stringResource(dest.labelRes)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = label,
                                    )
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag(dest.testTag),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (showChromeNav && useNavRail) {
                    NavigationRail {
                        topDestinations.forEach { dest ->
                            val selected = dest.matches(currentDestination)
                            val label = stringResource(dest.labelRes)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = label,
                                    )
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag(dest.testTag),
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    NavHost(
                        navController = navController,
                        startDestination = DashboardRoute,
                    ) {
                        composable<DashboardRoute> {
                            DashboardScreen(
                                preferences = preferences,
                                networkStatus = networkStatus,
                                sessionCount = sessions.size,
                                savedMediaCount = savedMedia.size,
                                onOpenQrScanner = { navController.navigate(QrScannerRoute) },
                                onOpenWebSessions = { navigateTopLevel(WebSessionsRoute) },
                                onOpenStatusSaver = { navigateTopLevel(StatusSaverRoute) },
                                onOpenDirectChat = { navController.navigate(DirectChatRoute) },
                                onOpenDownloadManager = { navController.navigate(DownloadManagerRoute) },
                                onOpenSecuritySettings = { navController.navigate(SecuritySettingsRoute) },
                            )
                        }

                        composable<QrScannerRoute> {
                            QrScannerScreen(
                                viewModel = scannerViewModel,
                                networkStatus = networkStatus,
                                onBackClick = { navController.popBackStack() },
                                onOpenWebSessions = { navController.navigate(WebSessionsRoute) },
                            )
                        }

                        composable<WebSessionsRoute> {
                            WebSessionsScreen(
                                viewModel = webSessionsViewModel,
                                onBackClick = null,
                            )
                        }

                        composable<StatusSaverRoute> {
                            StatusSaverScreen(
                                viewModel = statusSaverViewModel,
                                onBackClick = null,
                                onOpenDownloads = { navController.navigate(DownloadManagerRoute) },
                                onOpenViewer = { uri, name, mime, isVideo ->
                                    navController.navigate(
                                        MediaViewerRoute(
                                            uriString = uri,
                                            displayName = name,
                                            mimeType = mime,
                                            isVideo = isVideo,
                                        )
                                    )
                                },
                            )
                        }

                        composable<DirectChatRoute> {
                            DirectChatScreen(
                                viewModel = directChatViewModel,
                                onBackClick = { navController.popBackStack() },
                            )
                        }

                        composable<DownloadManagerRoute> {
                            DownloadManagerScreen(
                                viewModel = statusSaverViewModel,
                                onBackClick = { navController.popBackStack() },
                                onOpenStatusSaver = { navigateTopLevel(StatusSaverRoute) },
                                onOpenViewer = { entity ->
                                    navController.navigate(
                                        MediaViewerRoute(
                                            uriString = entity.contentUri,
                                            displayName = entity.displayName,
                                            mimeType = entity.mimeType,
                                            isVideo = entity.isVideo,
                                            savedMediaId = entity.id,
                                        )
                                    )
                                },
                            )
                        }

                        composable<MediaViewerRoute> { entry ->
                            val args = entry.toRoute<MediaViewerRoute>()
                            MediaViewerScreen(
                                uriString = args.uriString,
                                displayName = args.displayName,
                                mimeType = args.mimeType,
                                isVideo = args.isVideo,
                                onBackClick = { navController.popBackStack() },
                            )
                        }

                        composable<SecuritySettingsRoute> {
                            SecuritySettingsScreen(
                                preferences = preferences,
                                isBiometricHardwareReady = mainViewModel.isBiometricHardwareReady,
                                onBackClick = { navController.popBackStack() },
                                onEnablePin = mainViewModel::enablePin,
                                onDisablePin = mainViewModel::disablePin,
                                onToggleBiometric = mainViewModel::setBiometricEnabled,
                                onToggleScreenshotBlock = mainViewModel::setScreenshotBlocked,
                                onToggleAutoLock = mainViewModel::setAutoLockEnabled,
                                onToggleSaveHistory = mainViewModel::setSaveHistoryEnabled,
                                onClearSessionsAndLogout = mainViewModel::clearSessionsAndLogout,
                            )
                        }

                        composable<SettingsRoute> {
                            SettingsScreen(
                                preferences = preferences,
                                onSelectTheme = mainViewModel::setThemePreference,
                                onSelectLanguage = mainViewModel::setLanguage,
                                onOpenSecurity = { navController.navigate(SecuritySettingsRoute) },
                                onOpenPrivacyPolicy = { navController.navigate(PrivacyPolicyRoute) },
                                onOpenAbout = { navController.navigate(AboutRoute) },
                            )
                        }

                        composable<PrivacyPolicyRoute> {
                            PrivacyPolicyScreen(
                                onBackClick = { navController.popBackStack() },
                            )
                        }

                        composable<AboutRoute> {
                            AboutScreen(
                                onBackClick = { navController.popBackStack() },
                            )
                        }
                    }
                }
            }
        }
    }
}
