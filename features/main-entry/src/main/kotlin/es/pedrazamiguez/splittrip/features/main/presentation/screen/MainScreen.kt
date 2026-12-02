package es.pedrazamiguez.splittrip.features.main.presentation.screen

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import es.pedrazamiguez.splittrip.core.designsystem.foundation.LocalHazeState
import es.pedrazamiguez.splittrip.core.designsystem.foundation.LocalStatusBarAppearanceController
import es.pedrazamiguez.splittrip.core.designsystem.navigation.LocalBottomPadding
import es.pedrazamiguez.splittrip.core.designsystem.navigation.LocalTabNavController
import es.pedrazamiguez.splittrip.core.designsystem.navigation.LocalTopPadding
import es.pedrazamiguez.splittrip.core.designsystem.navigation.NavigationProvider
import es.pedrazamiguez.splittrip.core.designsystem.navigation.NavigationUtils
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.ad.AdaptiveBannerAd
import es.pedrazamiguez.splittrip.core.designsystem.presentation.screen.ScreenUiProvider
import es.pedrazamiguez.splittrip.core.designsystem.presentation.topbar.LocalIsProUser
import es.pedrazamiguez.splittrip.core.designsystem.presentation.topbar.LocalProfileAvatarUrl
import es.pedrazamiguez.splittrip.core.designsystem.presentation.viewmodel.SharedViewModel
import es.pedrazamiguez.splittrip.core.designsystem.transition.LocalSharedTransitionScope
import es.pedrazamiguez.splittrip.core.designsystem.transition.NavTransitionDefaults
import es.pedrazamiguez.splittrip.core.logging.MonetizationTelemetry
import es.pedrazamiguez.splittrip.core.logging.TelemetryTracker
import es.pedrazamiguez.splittrip.features.main.presentation.component.BottomNavigationBar
import es.pedrazamiguez.splittrip.features.main.presentation.viewmodel.MainViewModel
import kotlinx.coroutines.flow.first
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.getKoin

@OptIn(ExperimentalSharedTransitionApi::class)
@Suppress(
    "LongMethod",
    "CognitiveComplexMethod"
)
@Composable
fun MainScreen(
    navigationProviders: List<NavigationProvider>,
    screenUiProviders: List<ScreenUiProvider>,
    deepLinkGroupId: String? = null,
    deepLinkTargetTab: String? = null,
    deepLinkInTabDestination: String? = null,
    mainViewModel: MainViewModel = koinViewModel<MainViewModel>(),
    sharedViewModel: SharedViewModel = koinViewModel(
        viewModelStoreOwner = LocalContext.current as ViewModelStoreOwner
    )
) {
    val koin = getKoin()
    val telemetryTracker = remember(koin) { koin.get<TelemetryTracker>() }
    val hazeState = remember { HazeState() }

    // Compute visibleProviders internally from SharedViewModel's selectedGroup.
    // This keeps the reactive state INSIDE MainScreen (a @Composable context),
    // preventing it from destabilizing the NavHost builder closure in AppNavHost.
    val selectedGroup by sharedViewModel.selectedGroup.collectAsStateWithLifecycle()
    val isInitialLoadComplete by sharedViewModel.isInitialLoadComplete.collectAsStateWithLifecycle()
    val visibleProviders = remember(navigationProviders, selectedGroup) {
        NavigationUtils.filterVisibleProviders(navigationProviders, selectedGroup)
    }

    // Only clear invisible bundles when the visible providers change
    LaunchedEffect(visibleProviders) {
        val visibleRoutes = visibleProviders.map { it.route }.toSet()
        mainViewModel.clearInvisibleBundles(visibleRoutes)
    }

    // Build a stable map of NavHostControllers for ALL providers (maintains navigation stability)
    val navControllers = remember(navigationProviders) {
        mutableMapOf<NavigationProvider, NavHostController>()
    }

    for (provider in navigationProviders) {
        navControllers[provider] = rememberNavController()
    }

    // Observe current user profile at root level to prevent avatar blinking on tab switches
    val profile by mainViewModel.currentUserProfile.collectAsStateWithLifecycle()
    val isProUser by mainViewModel.isProUser.collectAsStateWithLifecycle()

    val shouldShowAds by mainViewModel.shouldShowAds.collectAsStateWithLifecycle()
    val bannerAdUnitId by mainViewModel.bannerAdUnitId.collectAsStateWithLifecycle()

    // Use the properly ordered visible providers directly (preserves tab order)
    // No need to re-filter since visibleProviders is already correctly ordered from AppNavHost

    // Use rememberSaveable to persist across recompositions (e.g., after popping back from settings)
    var selectedRoute by rememberSaveable {
        mutableStateOf(visibleProviders.first().route)
    }

    // ── Deep link handling ─────────────────────────────────────────────
    // When a deep link is received, resolve the group name and currency from Room
    // (offline-first), auto-select the group, and switch to the target tab.
    // Keyed on groupId, targetTab, AND inTabDestination so that a new deep link
    // for the same group but a different tab or sub-destination still triggers the effect.
    LaunchedEffect(deepLinkGroupId, deepLinkTargetTab, deepLinkInTabDestination) {
        handleDeepLink(
            payload = DeepLinkPayload(
                groupId = deepLinkGroupId,
                targetTab = deepLinkTargetTab,
                inTabDestination = deepLinkInTabDestination
            ),
            mainViewModel = mainViewModel,
            sharedViewModel = sharedViewModel,
            navigationProviders = navigationProviders,
            navControllers = navControllers,
            onSelectRoute = { selectedRoute = it },
            currentSelectedRoute = { selectedRoute }
        )
    }

    val selectedProvider = navigationProviders.first { it.route == selectedRoute }
    val selectedNavController = navControllers.getValue(selectedProvider)

    // Extract current route/provider for cleaner topBar/FAB usage
    val currentScreenRoute by selectedNavController.currentBackStackEntryAsState()
    val currentRoute = currentScreenRoute?.destination?.route ?: selectedRoute
    val currentUiProvider = remember(currentRoute) {
        screenUiProviders.firstOrNull { it.route == currentRoute }
    }
    val shouldShowBottomBar = currentUiProvider?.showBottomBar != false

    LaunchedEffect(currentRoute) {
        telemetryTracker.trackScreenView(currentRoute, null)
    }

    BackHandler {
        // Intentionally left blank to disable back navigation on main screen
    }

    // Save bundles on dispose (e.g., when navigating away to settings)
    for (provider in navigationProviders) {
        val navController = navControllers.getValue(provider)
        DisposableEffect(navController) {
            onDispose {
                mainViewModel.setBundle(
                    provider.route,
                    navController.saveState()
                )
            }
        }
    }

    // Wrap Scaffold in CompositionLocalProvider to provide LocalTabNavController for topBar/FAB
    // Provide LocalProfileAvatarUrl to prevent profile avatar blinking
    // Provide LocalHazeState for ambient top bar / bottom bar glassmorphism coordination
    CompositionLocalProvider(
        LocalTabNavController provides selectedNavController,
        LocalProfileAvatarUrl provides profile?.profileImagePath,
        LocalIsProUser provides isProUser,
        LocalHazeState provides hazeState
    ) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                AnimatedTopBar(
                    currentRoute = currentRoute,
                    screenUiProviders = screenUiProviders,
                    hazeState = hazeState
                )
            },
            bottomBar = {
                Column {
                    AdaptiveBannerAd(
                        adUnitId = bannerAdUnitId,
                        isAdEnabled = shouldShowAds && isInitialLoadComplete && shouldShowBottomBar,
                        onAdLoaded = {
                            telemetryTracker.trackEvent(
                                MonetizationTelemetry.Event.AD_LOADED,
                                mapOf(MonetizationTelemetry.Param.AD_TYPE to MonetizationTelemetry.AdType.BANNER)
                            )
                        },
                        onAdImpression = {
                            telemetryTracker.trackEvent(
                                MonetizationTelemetry.Event.AD_IMPRESSION,
                                mapOf(MonetizationTelemetry.Param.AD_TYPE to MonetizationTelemetry.AdType.BANNER)
                            )
                        },
                        onAdFailedToLoad = { errorCode ->
                            telemetryTracker.trackEvent(
                                MonetizationTelemetry.Event.AD_LOAD_FAILED,
                                mapOf(
                                    MonetizationTelemetry.Param.AD_TYPE to MonetizationTelemetry.AdType.BANNER,
                                    MonetizationTelemetry.Param.ERROR_CODE to errorCode
                                )
                            )
                        }
                    )
                    AnimatedVisibility(
                        visible = isInitialLoadComplete && shouldShowBottomBar,
                        enter = slideInVertically(
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium
                            ),
                            initialOffsetY = { it }
                        ) + fadeIn(),
                        exit = slideOutVertically(
                            animationSpec = spring(
                                stiffness = Spring.StiffnessMedium
                            ),
                            targetOffsetY = { it }
                        ) + fadeOut()
                    ) {
                        BottomNavigationBar(
                            selectedRoute = selectedRoute,
                            onTabSelected = { route -> selectedRoute = route },
                            items = visibleProviders,
                            mainAction = currentUiProvider?.mainAction,
                            hazeState = hazeState
                        )
                    }
                }
            },
            contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)
        ) { innerPadding ->
            val layoutDirection = LocalLayoutDirection.current
            val horizontalPadding = PaddingValues(
                start = innerPadding.calculateStartPadding(layoutDirection),
                end = innerPadding.calculateEndPadding(layoutDirection)
            )
            val topPadding = innerPadding.calculateTopPadding()
            val bottomPadding = if (shouldShowBottomBar) {
                innerPadding.calculateBottomPadding()
            } else {
                0.dp
            }

            CompositionLocalProvider(
                LocalTopPadding provides topPadding,
                LocalBottomPadding provides bottomPadding
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .hazeSource(state = hazeState)
                ) {
                    MainTabsContent(
                        navigationProviders = navigationProviders,
                        navControllers = navControllers,
                        mainViewModel = mainViewModel,
                        selectedRoute = selectedRoute,
                        modifier = Modifier
                            .padding(horizontalPadding)
                            .consumeWindowInsets(horizontalPadding)
                    )
                }
            }
        }
    }
}

/**
 * Animated top bar wrapper that crossfades between top bar states during
 * navigation, including tab switches.
 *
 * When the target screen has no top bar, renders a transparent [Spacer] with
 * [statusBarsPadding] so the Scaffold always has a measured top bar slot.
 * This eliminates the conditional padding jump in the content area.
 */
@Composable
private fun AnimatedTopBar(
    currentRoute: String,
    screenUiProviders: List<ScreenUiProvider>,
    hazeState: HazeState
) {
    CompositionLocalProvider(LocalHazeState provides hazeState) {
        AnimatedContent(
            targetState = currentRoute,
            transitionSpec = {
                NavTransitionDefaults.topBarEnterTransition togetherWith
                    NavTransitionDefaults.topBarExitTransition using
                    NavTransitionDefaults.topBarSizeTransform
            },
            label = "TopBarTransition"
        ) { route ->
            val provider = screenUiProviders.firstOrNull { it.route == route }
            if (provider?.topBar != null) {
                provider.topBar!!.invoke()
            } else {
                Spacer(
                    modifier = Modifier.windowInsetsPadding(
                        WindowInsets.safeDrawing.only(WindowInsetsSides.Top)
                    )
                )
            }
        }
    }
}

@Composable
private fun MainTabsContent(
    navigationProviders: List<NavigationProvider>,
    navControllers: Map<NavigationProvider, NavHostController>,
    mainViewModel: MainViewModel,
    selectedRoute: String,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize()) {
        for (provider in navigationProviders) {
            val navController = navControllers.getValue(provider)
            val isSelected = selectedRoute == provider.route
            TabContent(
                provider = provider,
                navController = navController,
                mainViewModel = mainViewModel,
                isSelected = isSelected
            )
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun TabContent(
    provider: NavigationProvider,
    navController: NavHostController,
    mainViewModel: MainViewModel,
    isSelected: Boolean
) {
    DisposableEffect(provider.route) {
        val savedBundle = mainViewModel.getBundle(provider.route)
        if (savedBundle != null) {
            navController.restoreState(savedBundle)
        }
        onDispose {}
    }

    val tabModifier = Modifier.tabVisibilityModifier(isSelected)
    val currentStatusBarController = LocalStatusBarAppearanceController.current
    val tabStatusBarController = if (isSelected) currentStatusBarController else null

    Box(modifier = tabModifier) {
        CompositionLocalProvider(
            LocalTabNavController provides navController,
            LocalStatusBarAppearanceController provides tabStatusBarController
        ) {
            SharedTransitionLayout {
                CompositionLocalProvider(LocalSharedTransitionScope provides this) {
                    NavHost(
                        navController = navController,
                        startDestination = provider.route,
                        modifier = Modifier.fillMaxSize(),
                        enterTransition = {
                            NavTransitionDefaults.contentEnterTransition
                        },
                        exitTransition = {
                            NavTransitionDefaults.contentExitTransition
                        },
                        popEnterTransition = {
                            NavTransitionDefaults.contentPopEnterTransition
                        },
                        popExitTransition = {
                            NavTransitionDefaults.contentPopExitTransition
                        },
                        predictivePopEnterTransition = {
                            NavTransitionDefaults.contentPopEnterTransition
                        },
                        predictivePopExitTransition = {
                            NavTransitionDefaults.contentPopExitTransition
                        }
                    ) {
                        provider.buildGraph(this)
                    }
                }
            }
        }
    }
}

private fun Modifier.tabVisibilityModifier(isSelected: Boolean): Modifier = this
    .fillMaxSize()
    .zIndex(if (isSelected) 1f else 0f)
    .graphicsLayer { alpha = if (isSelected) 1f else 0f }
    .then(
        if (!isSelected) {
            Modifier
                .clearAndSetSemantics {}
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            awaitPointerEvent(pass = PointerEventPass.Initial).changes.forEach {
                                it.consume()
                            }
                        }
                    }
                }
        } else {
            Modifier
        }
    )

private data class DeepLinkPayload(
    val groupId: String?,
    val targetTab: String?,
    val inTabDestination: String?
)

private suspend fun handleDeepLink(
    payload: DeepLinkPayload,
    mainViewModel: MainViewModel,
    sharedViewModel: SharedViewModel,
    navigationProviders: List<NavigationProvider>,
    navControllers: Map<NavigationProvider, NavHostController>,
    onSelectRoute: (String) -> Unit,
    currentSelectedRoute: () -> String
) {
    val (groupId, targetTab, inTabDestination) = payload
    if (groupId == null) {
        if (targetTab != null) {
            onSelectRoute(targetTab)
        }
        return
    }

    val groupName = mainViewModel.resolveGroupName(groupId)
    val groupCurrency = mainViewModel.resolveGroupCurrency(groupId)
    sharedViewModel.selectGroup(groupId, groupName, groupCurrency)

    if (targetTab != null) {
        onSelectRoute(targetTab)
    }

    if (inTabDestination != null) {
        val targetRoute = targetTab ?: currentSelectedRoute()
        val targetProvider = navigationProviders.firstOrNull { it.route == targetRoute }
        val targetNavController = targetProvider?.let { navControllers[it] } ?: return
        if (targetNavController.currentDestination == null) {
            targetNavController.currentBackStackEntryFlow.first()
        }
        targetNavController.navigate(inTabDestination) {
            launchSingleTop = true
        }
    }
}
