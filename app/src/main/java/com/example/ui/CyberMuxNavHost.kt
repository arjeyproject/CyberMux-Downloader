package com.example.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.repository.DownloadRepository
import com.example.domain.model.AppLanguage
import com.example.domain.model.UserPreferences
import com.example.ui.components.CyberMuxMotion
import com.example.ui.downloads.DownloadsScreen
import com.example.ui.home.HomeScreen
import com.example.ui.settings.SettingsScreen
import com.example.ui.theme.CyberMuxThemeTokens
import com.example.ui.theme.CyberOrange
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

@Serializable
data object HomeRoute

@Serializable
data object DownloadsRoute

@Serializable
data object SettingsRoute

private data class NavTabItem(
    val route: Any,
    val labelEn: String,
    val labelFa: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val navItems = listOf(
    NavTabItem(
        route = HomeRoute,
        labelEn = "Home",
        labelFa = "خانه",
        selectedIcon = Icons.Filled.Bolt,
        unselectedIcon = Icons.Outlined.Bolt,
        testTag = "nav_tab_home"
    ),
    NavTabItem(
        route = DownloadsRoute,
        labelEn = "Downloads",
        labelFa = "دانلودها",
        selectedIcon = Icons.Filled.Download,
        unselectedIcon = Icons.Outlined.Download,
        testTag = "nav_tab_downloads"
    ),
    NavTabItem(
        route = SettingsRoute,
        labelEn = "Settings",
        labelFa = "تنظیمات",
        selectedIcon = Icons.Filled.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        testTag = "nav_tab_settings"
    )
)

@Composable
fun CyberMuxMainShell(
    preferences: UserPreferences,
    downloadRepository: DownloadRepository
) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val isPersian = preferences.language == AppLanguage.PERSIAN

    val activeQueue by downloadRepository.activeQueue.collectAsStateWithLifecycle(initialValue = emptyList())
    val activeBadgeCount = remember(activeQueue) { activeQueue.count { it.status.isActive } }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    fun showMessage(message: String) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

    fun navigateToTab(route: Any) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val useNavigationRail = maxWidth >= 720.dp

        if (useNavigationRail) {
            Row(modifier = Modifier.fillMaxSize()) {
                NavigationRail(
                    containerColor = CyberMuxThemeTokens.colors.cardSurface,
                    modifier = Modifier
                        .fillMaxHeight()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                ) {
                    Spacer(modifier = Modifier.weight(1f))
                    navItems.forEach { item ->
                        val selected = currentDestination?.hasRoute(item.route::class) == true
                        val label = if (isPersian) item.labelFa else item.labelEn
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateToTab(item.route) },
                            icon = {
                                BadgedNavIcon(
                                    icon = if (selected) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = label,
                                    badgeCount = if (item.route == DownloadsRoute) activeBadgeCount else 0
                                )
                            },
                            label = { Text(label) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = Color.Black,
                                indicatorColor = CyberOrange
                            ),
                            modifier = Modifier.testTag(item.testTag)
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                }

                Scaffold(
                    modifier = Modifier.weight(1f),
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(snackbarHostState) }
                ) { innerPadding ->
                    Box(modifier = Modifier.padding(innerPadding)) {
                        CyberMuxNavGraph(
                            navController = navController,
                            onOpenDownloadsTab = { navigateToTab(DownloadsRoute) },
                            onShowSnackbar = ::showMessage
                        )
                    }
                }
            }
        } else {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = {
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier.padding(bottom = 84.dp)
                    )
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = innerPadding.calculateTopPadding())
                ) {
                    CyberMuxNavGraph(
                        navController = navController,
                        onOpenDownloadsTab = { navigateToTab(DownloadsRoute) },
                        onShowSnackbar = ::showMessage
                    )

                    // Floating Pill Bottom Navigation Bar respecting system navigation insets
                    FloatingPillNavBar(
                        currentDestination = currentDestination,
                        activeBadgeCount = activeBadgeCount,
                        isPersian = isPersian,
                        onSelectTab = ::navigateToTab,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 14.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CyberMuxNavGraph(
    navController: NavHostController,
    onOpenDownloadsTab: () -> Unit,
    onShowSnackbar: (String) -> Unit
) {
    NavHost(
        navController = navController,
        startDestination = HomeRoute
    ) {
        composable<HomeRoute> {
            HomeScreen(
                onOpenDownloadsTab = onOpenDownloadsTab,
                onShowSnackbar = onShowSnackbar
            )
        }
        composable<DownloadsRoute> {
            DownloadsScreen(
                onShowSnackbar = onShowSnackbar
            )
        }
        composable<SettingsRoute> {
            SettingsScreen(
                onShowSnackbar = onShowSnackbar
            )
        }
    }
}

@Composable
private fun FloatingPillNavBar(
    currentDestination: androidx.navigation.NavDestination?,
    activeBadgeCount: Int,
    isPersian: Boolean,
    onSelectTab: (Any) -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = CyberMuxThemeTokens.colors
    val haptic = LocalHapticFeedback.current

    Surface(
        modifier = modifier.testTag("floating_pill_nav_bar"),
        shape = CircleShape,
        color = extended.cardSurface.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, CyberOrange.copy(alpha = 0.32f)),
        shadowElevation = 12.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            navItems.forEach { item ->
                val selected = currentDestination?.hasRoute(item.route::class) == true
                val label = if (isPersian) item.labelFa else item.labelEn
                val pillColor by animateColorAsState(
                    targetValue = if (selected) CyberOrange else Color.Transparent,
                    label = "pill_bg"
                )
                val horizontalPad by animateDpAsState(
                    targetValue = if (selected) 18.dp else 14.dp,
                    animationSpec = CyberMuxMotion.bouncySpring(),
                    label = "pill_pad"
                )

                Row(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .clip(RoundedCornerShape(50))
                        .background(pillColor)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectTab(item.route)
                            }
                        )
                        .padding(horizontal = horizontalPad, vertical = 10.dp)
                        .testTag(item.testTag),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    BadgedNavIcon(
                        icon = if (selected) item.selectedIcon else item.unselectedIcon,
                        contentDescription = label,
                        tint = if (selected) Color.Black else MaterialTheme.colorScheme.onSurfaceVariant,
                        badgeCount = if (item.route == DownloadsRoute && !selected) activeBadgeCount else 0
                    )
                    if (selected) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BadgedNavIcon(
    icon: ImageVector,
    contentDescription: String,
    badgeCount: Int,
    tint: Color = MaterialTheme.colorScheme.onSurface
) {
    if (badgeCount > 0) {
        BadgedBox(
            badge = {
                Badge(containerColor = CyberOrange, contentColor = Color.Black) {
                    Text(badgeCount.toString(), fontWeight = FontWeight.Bold)
                }
            }
        ) {
            Icon(imageVector = icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(22.dp))
        }
    } else {
        Icon(imageVector = icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(22.dp))
    }
}
