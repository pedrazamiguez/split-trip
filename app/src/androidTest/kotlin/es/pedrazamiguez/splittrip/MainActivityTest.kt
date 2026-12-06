package es.pedrazamiguez.splittrip

import android.content.Intent
import android.net.Uri
import android.view.Window
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import es.pedrazamiguez.splittrip.core.designsystem.navigation.NavigationProvider
import es.pedrazamiguez.splittrip.core.designsystem.navigation.Routes
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.layout.BRANDED_LOADING_SCREEN_TEST_TAG
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.security.APP_LOCK_GATE_TEST_TAG
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.sheet.HorizonModalBottomSheet
import es.pedrazamiguez.splittrip.core.designsystem.presentation.screen.ScreenUiProvider
import es.pedrazamiguez.splittrip.core.designsystem.presentation.topbar.DynamicTopAppBar
import es.pedrazamiguez.splittrip.core.designsystem.presentation.viewmodel.SharedViewModel
import es.pedrazamiguez.splittrip.di.createAppNavHostTestModule
import es.pedrazamiguez.splittrip.domain.enums.AppTheme
import es.pedrazamiguez.splittrip.domain.enums.BiometricCapability
import es.pedrazamiguez.splittrip.domain.usecase.setting.GetAppThemeUseCase
import es.pedrazamiguez.splittrip.features.main.navigation.DeepLinkHolder
import es.pedrazamiguez.splittrip.features.main.presentation.viewmodel.MainViewModel
import es.pedrazamiguez.splittrip.helpers.FakeNavigationProvider
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.core.module.Module
import org.koin.core.qualifier.named
import org.koin.dsl.bind
import org.koin.dsl.module
import org.koin.mp.KoinPlatformTools

@RunWith(AndroidJUnit4::class)
class MainActivityTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    @Before
    fun setUp() {
        stopKoin()
    }

    @After
    fun tearDown() {
        stopKoin()
    }

    private fun startTestKoin(
        navModule: Module,
        themeFlow: Flow<String> = flowOf(AppTheme.SYSTEM.code),
        extraModules: List<Module> = emptyList()
    ) {
        val themeModule = module {
            factory<GetAppThemeUseCase> {
                mockk<GetAppThemeUseCase>().apply {
                    every { this@apply.invoke() } returns themeFlow
                }
            }
        }
        startKoin {
            modules(listOf(navModule, themeModule) + extraModules)
        }
    }

    private fun createMainScreenTestModule(
        screenUiProviders: List<ScreenUiProvider>,
        navigationProviders: List<NavigationProvider>
    ): Module = module {
        single<MainViewModel> {
            mockk<MainViewModel>(relaxed = true).apply {
                every { currentUserProfile } returns MutableStateFlow(null)
                every { isProUser } returns MutableStateFlow(false)
                every { shouldShowAds } returns MutableStateFlow(false)
                every { bannerAdUnitId } returns MutableStateFlow("")
                every { getBundle(any()) } returns null
            }
        }
        single<SharedViewModel> {
            mockk<SharedViewModel>(relaxed = true).apply {
                every { selectedGroup } returns MutableStateFlow(null)
                every { isInitialLoadComplete } returns MutableStateFlow(true)
            }
        }
        navigationProviders.forEachIndexed { index, provider ->
            factory(qualifier = named("nav_$index")) { provider } bind NavigationProvider::class
        }
        screenUiProviders.forEachIndexed { index, provider ->
            single(qualifier = named("ui_$index")) { provider } bind ScreenUiProvider::class
        }
    }

    @Test
    fun onNewIntent_nonDeepLinkDuringBrandedLoadingScreen_doesNotThrowNpe() {
        startTestKoin(
            createAppNavHostTestModule(
                authStateFlow = MutableSharedFlow()
            )
        )

        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            composeRule.waitUntil(timeoutMillis = 5_000L) {
                runCatching {
                    composeRule.onNode(hasTestTag(BRANDED_LOADING_SCREEN_TEST_TAG)).assertIsDisplayed()
                }.isSuccess
            }

            scenario.onActivity { activity ->
                activity.onNewIntent(Intent(Intent.ACTION_MAIN))
            }

            val deepLinkHolder = KoinPlatformTools.defaultContext().get().get<DeepLinkHolder>()
            assertNull(deepLinkHolder.pendingDeepLink)
        }
    }

    @Test
    fun onNewIntent_deepLinkDuringBrandedLoadingScreen_buffersWithoutThrowingNpe() {
        startTestKoin(
            createAppNavHostTestModule(
                authStateFlow = MutableSharedFlow()
            )
        )
        val deepLinkUri = Uri.parse("splittrip://groups/group-1")

        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            composeRule.waitUntil(timeoutMillis = 5_000L) {
                runCatching {
                    composeRule.onNode(hasTestTag(BRANDED_LOADING_SCREEN_TEST_TAG)).assertIsDisplayed()
                }.isSuccess
            }

            scenario.onActivity { activity ->
                activity.onNewIntent(Intent(Intent.ACTION_VIEW, deepLinkUri))
            }

            val deepLinkHolder = KoinPlatformTools.defaultContext().get().get<DeepLinkHolder>()
            assertEquals(deepLinkUri, deepLinkHolder.pendingDeepLink)
        }
    }

    @Test
    fun onNewIntent_duringAppLockGate_ignoresNonDeepLinkAndBuffersDeepLink() {
        startTestKoin(
            createAppNavHostTestModule(
                authStateFlow = flowOf(true),
                onboardingFlow = flowOf(true),
                biometricLockEnabledFlow = flowOf(true),
                biometricCapability = BiometricCapability.AVAILABLE
            )
        )
        val deepLinkUri = Uri.parse("splittrip://groups/group-2")

        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            composeRule.waitUntil(timeoutMillis = 5_000L) {
                runCatching {
                    composeRule.onNode(hasTestTag(APP_LOCK_GATE_TEST_TAG)).assertIsDisplayed()
                }.isSuccess
            }

            scenario.onActivity { activity ->
                activity.onNewIntent(Intent(Intent.ACTION_MAIN))
                activity.onNewIntent(Intent(Intent.ACTION_VIEW, deepLinkUri))
            }

            composeRule.onNode(hasTestTag(APP_LOCK_GATE_TEST_TAG)).assertIsDisplayed()
            val deepLinkHolder = KoinPlatformTools.defaultContext().get().get<DeepLinkHolder>()
            assertEquals(deepLinkUri, deepLinkHolder.pendingDeepLink)
        }
    }

    @Test
    fun onCreate_withLightThemeOverride_setsLightSystemBarAppearance() {
        startTestKoin(
            navModule = createAppNavHostTestModule(authStateFlow = MutableSharedFlow()),
            themeFlow = flowOf(AppTheme.LIGHT.code)
        )

        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            composeRule.waitForIdle()

            scenario.onActivity { activity ->
                val controller = WindowCompat.getInsetsController(
                    activity.window,
                    activity.window.decorView
                )
                assertTrue(controller.isAppearanceLightStatusBars)
                assertTrue(controller.isAppearanceLightNavigationBars)
            }
        }
    }

    @Test
    fun onCreate_withDarkThemeOverride_setsDarkSystemBarAppearance() {
        startTestKoin(
            navModule = createAppNavHostTestModule(authStateFlow = MutableSharedFlow()),
            themeFlow = flowOf(AppTheme.DARK.code)
        )

        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            composeRule.waitForIdle()

            scenario.onActivity { activity ->
                val controller = WindowCompat.getInsetsController(
                    activity.window,
                    activity.window.decorView
                )
                assertFalse(controller.isAppearanceLightStatusBars)
                assertFalse(controller.isAppearanceLightNavigationBars)
            }
        }
    }

    @Test
    fun themeChange_fromLightToDark_updatesSystemBarAppearanceDynamically() {
        val themeFlow = MutableStateFlow(AppTheme.LIGHT.code)
        startTestKoin(
            navModule = createAppNavHostTestModule(authStateFlow = MutableSharedFlow()),
            themeFlow = themeFlow
        )

        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            composeRule.waitForIdle()

            scenario.onActivity { activity ->
                val controller = WindowCompat.getInsetsController(
                    activity.window,
                    activity.window.decorView
                )
                assertTrue(controller.isAppearanceLightStatusBars)
                assertTrue(controller.isAppearanceLightNavigationBars)
            }

            themeFlow.value = AppTheme.DARK.code
            composeRule.waitForIdle()

            scenario.onActivity { activity ->
                val controller = WindowCompat.getInsetsController(
                    activity.window,
                    activity.window.decorView
                )
                assertFalse(controller.isAppearanceLightStatusBars)
                assertFalse(controller.isAppearanceLightNavigationBars)
            }
        }
    }

    @Test
    fun lightMode_withDynamicTopAppBarScreen_usesWhiteStatusBarIconsAndPreservesLightNavBar() {
        val groupsProvider = FakeNavigationProvider(
            route = Routes.GROUPS,
            order = 10,
            label = "GroupsTab"
        )
        val groupsUiProvider = object : ScreenUiProvider {
            override val route: String = Routes.GROUPS
            override val topBar: (@Composable () -> Unit) = {
                DynamicTopAppBar(title = "Groups")
            }
        }
        startTestKoin(
            navModule = createAppNavHostTestModule(
                authStateFlow = flowOf(true),
                onboardingFlow = flowOf(true)
            ),
            themeFlow = flowOf(AppTheme.LIGHT.code),
            extraModules = listOf(
                createMainScreenTestModule(
                    screenUiProviders = listOf(groupsUiProvider),
                    navigationProviders = listOf(groupsProvider)
                )
            )
        )

        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            composeRule.waitUntil(timeoutMillis = 5_000L) {
                runCatching {
                    composeRule.onNodeWithText("Groups").assertIsDisplayed()
                }.isSuccess
            }
            composeRule.waitForIdle()

            scenario.onActivity { activity ->
                val controller = WindowCompat.getInsetsController(
                    activity.window,
                    activity.window.decorView
                )
                assertFalse(controller.isAppearanceLightStatusBars)
                assertTrue(controller.isAppearanceLightNavigationBars)
            }
        }
    }

    @Test
    fun lightMode_switchingBetweenTwoDynamicTopAppBarTabs_keepsWhiteStatusBarIcons() {
        val groupsProvider = FakeNavigationProvider(
            route = Routes.GROUPS,
            order = 10,
            label = "GroupsTab"
        )
        val profileProvider = FakeNavigationProvider(
            route = Routes.PROFILE,
            order = 20,
            label = "ProfileTab"
        )
        val groupsUiProvider = object : ScreenUiProvider {
            override val route: String = Routes.GROUPS
            override val topBar: (@Composable () -> Unit) = {
                DynamicTopAppBar(title = "Groups")
            }
        }
        val profileUiProvider = object : ScreenUiProvider {
            override val route: String = Routes.PROFILE
            override val topBar: (@Composable () -> Unit) = {
                DynamicTopAppBar(title = "Profile")
            }
        }
        startTestKoin(
            navModule = createAppNavHostTestModule(
                authStateFlow = flowOf(true),
                onboardingFlow = flowOf(true)
            ),
            themeFlow = flowOf(AppTheme.LIGHT.code),
            extraModules = listOf(
                createMainScreenTestModule(
                    screenUiProviders = listOf(groupsUiProvider, profileUiProvider),
                    navigationProviders = listOf(groupsProvider, profileProvider)
                )
            )
        )

        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            composeRule.waitUntil(timeoutMillis = 5_000L) {
                runCatching {
                    composeRule.onNodeWithText("Groups").assertIsDisplayed()
                }.isSuccess
            }
            composeRule.waitForIdle()

            scenario.onActivity { activity ->
                val controller = WindowCompat.getInsetsController(
                    activity.window,
                    activity.window.decorView
                )
                assertFalse(controller.isAppearanceLightStatusBars)
            }

            composeRule.onNodeWithText("ProfileTab").performClick()
            composeRule.waitUntil(timeoutMillis = 5_000L) {
                runCatching {
                    composeRule.onNodeWithText("Profile").assertIsDisplayed()
                }.isSuccess
            }
            composeRule.waitForIdle()

            scenario.onActivity { activity ->
                val controller = WindowCompat.getInsetsController(
                    activity.window,
                    activity.window.decorView
                )
                assertFalse(controller.isAppearanceLightStatusBars)
            }
        }
    }

    @Test
    fun lightMode_switchingFromDynamicTopAppBarToLightCanvasTab_restoresBlackStatusBarIcons() {
        val groupsProvider = FakeNavigationProvider(
            route = Routes.GROUPS,
            order = 10,
            label = "GroupsTab"
        )
        val profileProvider = FakeNavigationProvider(
            route = Routes.PROFILE,
            order = 20,
            label = "ProfileTab"
        )
        val groupsUiProvider = object : ScreenUiProvider {
            override val route: String = Routes.GROUPS
            override val topBar: (@Composable () -> Unit) = {
                DynamicTopAppBar(title = "Groups")
            }
        }
        val profileUiProvider = object : ScreenUiProvider {
            override val route: String = Routes.PROFILE
            override val topBar: (@Composable () -> Unit) = {}
        }
        startTestKoin(
            navModule = createAppNavHostTestModule(
                authStateFlow = flowOf(true),
                onboardingFlow = flowOf(true)
            ),
            themeFlow = flowOf(AppTheme.LIGHT.code),
            extraModules = listOf(
                createMainScreenTestModule(
                    screenUiProviders = listOf(groupsUiProvider, profileUiProvider),
                    navigationProviders = listOf(groupsProvider, profileProvider)
                )
            )
        )

        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            composeRule.waitUntil(timeoutMillis = 5_000L) {
                runCatching {
                    composeRule.onNodeWithText("Groups").assertIsDisplayed()
                }.isSuccess
            }
            composeRule.waitForIdle()

            scenario.onActivity { activity ->
                val controller = WindowCompat.getInsetsController(
                    activity.window,
                    activity.window.decorView
                )
                assertFalse(controller.isAppearanceLightStatusBars)
            }

            composeRule.onNodeWithText("ProfileTab").performClick()
            composeRule.waitUntil(timeoutMillis = 5_000L) {
                runCatching {
                    composeRule.onNodeWithText("Content: ProfileTab").assertIsDisplayed()
                }.isSuccess
            }
            composeRule.waitForIdle()

            scenario.onActivity { activity ->
                val controller = WindowCompat.getInsetsController(
                    activity.window,
                    activity.window.decorView
                )
                assertTrue(controller.isAppearanceLightStatusBars)
            }

            composeRule.onNodeWithText("GroupsTab").performClick()
            composeRule.waitUntil(timeoutMillis = 5_000L) {
                runCatching {
                    composeRule.onNodeWithText("Groups").assertIsDisplayed()
                }.isSuccess
            }
            composeRule.waitForIdle()

            scenario.onActivity { activity ->
                val controller = WindowCompat.getInsetsController(
                    activity.window,
                    activity.window.decorView
                )
                assertFalse(controller.isAppearanceLightStatusBars)
            }
        }
    }

    @Test
    fun lightMode_onAppLockGate_usesBlackStatusBarIcons() {
        startTestKoin(
            navModule = createAppNavHostTestModule(
                authStateFlow = flowOf(true),
                onboardingFlow = flowOf(true),
                biometricLockEnabledFlow = flowOf(true),
                biometricCapability = BiometricCapability.AVAILABLE
            ),
            themeFlow = flowOf(AppTheme.LIGHT.code)
        )

        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            composeRule.waitUntil(timeoutMillis = 5_000L) {
                runCatching {
                    composeRule.onNode(hasTestTag(APP_LOCK_GATE_TEST_TAG)).assertIsDisplayed()
                }.isSuccess
            }
            composeRule.waitForIdle()

            scenario.onActivity { activity ->
                val controller = WindowCompat.getInsetsController(
                    activity.window,
                    activity.window.decorView
                )
                assertTrue(controller.isAppearanceLightStatusBars)
                assertTrue(controller.isAppearanceLightNavigationBars)
            }
        }
    }

    @Test
    fun darkMode_withDynamicTopAppBarScreen_usesWhiteStatusBarIconsAndDarkNavBar() {
        val groupsProvider = FakeNavigationProvider(
            route = Routes.GROUPS,
            order = 10,
            label = "GroupsTab"
        )
        val groupsUiProvider = object : ScreenUiProvider {
            override val route: String = Routes.GROUPS
            override val topBar: (@Composable () -> Unit) = {
                DynamicTopAppBar(title = "Groups")
            }
        }
        startTestKoin(
            navModule = createAppNavHostTestModule(
                authStateFlow = flowOf(true),
                onboardingFlow = flowOf(true)
            ),
            themeFlow = flowOf(AppTheme.DARK.code),
            extraModules = listOf(
                createMainScreenTestModule(
                    screenUiProviders = listOf(groupsUiProvider),
                    navigationProviders = listOf(groupsProvider)
                )
            )
        )

        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            composeRule.waitUntil(timeoutMillis = 5_000L) {
                runCatching {
                    composeRule.onNodeWithText("Groups").assertIsDisplayed()
                }.isSuccess
            }
            composeRule.waitForIdle()

            scenario.onActivity { activity ->
                val controller = WindowCompat.getInsetsController(
                    activity.window,
                    activity.window.decorView
                )
                assertFalse(controller.isAppearanceLightStatusBars)
                assertFalse(controller.isAppearanceLightNavigationBars)
            }
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    private fun verifyBottomSheetSystemBarAppearance(
        themeCode: String,
        topBar: @Composable () -> Unit,
        waitForText: String,
        expectedLightStatusBars: Boolean,
        expectedLightNavBars: Boolean
    ) {
        var dialogWindow: Window? = null
        val groupsProvider = FakeNavigationProvider(
            route = Routes.GROUPS,
            order = 10,
            label = "GroupsTab",
            content = {
                var showSheet by remember { mutableStateOf(false) }
                Button(onClick = { showSheet = true }) {
                    Text("Open Sheet")
                }
                if (showSheet) {
                    HorizonModalBottomSheet(onDismissRequest = { showSheet = false }) {
                        val view = LocalView.current
                        SideEffect {
                            dialogWindow = (view.parent as? DialogWindowProvider)?.window
                        }
                        Text("Sheet Content")
                        Button(onClick = { showSheet = false }) {
                            Text("Close Sheet")
                        }
                    }
                }
            }
        )
        val groupsUiProvider = object : ScreenUiProvider {
            override val route: String = Routes.GROUPS
            override val topBar: (@Composable () -> Unit) = topBar
        }
        startTestKoin(
            navModule = createAppNavHostTestModule(
                authStateFlow = flowOf(true),
                onboardingFlow = flowOf(true)
            ),
            themeFlow = flowOf(themeCode),
            extraModules = listOf(
                createMainScreenTestModule(
                    screenUiProviders = listOf(groupsUiProvider),
                    navigationProviders = listOf(groupsProvider)
                )
            )
        )

        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            composeRule.waitUntil(timeoutMillis = 5_000L) {
                runCatching {
                    composeRule.onNodeWithText(waitForText).assertIsDisplayed()
                }.isSuccess
            }
            composeRule.waitForIdle()

            scenario.onActivity { activity ->
                val activityController = WindowCompat.getInsetsController(
                    activity.window,
                    activity.window.decorView
                )
                assertEquals(expectedLightStatusBars, activityController.isAppearanceLightStatusBars)
                assertEquals(expectedLightNavBars, activityController.isAppearanceLightNavigationBars)
            }

            composeRule.onNodeWithText("Open Sheet").performClick()
            composeRule.waitUntil(timeoutMillis = 5_000L) {
                runCatching {
                    composeRule.onNodeWithText("Sheet Content").assertIsDisplayed()
                }.isSuccess
            }
            composeRule.waitForIdle()

            val window = requireNotNull(dialogWindow) { "Expected DialogWindowProvider window" }
            val dialogController = WindowCompat.getInsetsController(window, window.decorView)
            assertEquals(expectedLightStatusBars, dialogController.isAppearanceLightStatusBars)
            assertEquals(expectedLightNavBars, dialogController.isAppearanceLightNavigationBars)
            scenario.onActivity { activity ->
                val activityController = WindowCompat.getInsetsController(
                    activity.window,
                    activity.window.decorView
                )
                assertEquals(expectedLightStatusBars, activityController.isAppearanceLightStatusBars)
            }

            composeRule.onNodeWithText("Close Sheet").performClick()
            composeRule.waitUntil(timeoutMillis = 5_000L) {
                runCatching {
                    composeRule.onNodeWithText("Sheet Content").assertDoesNotExist()
                }.isSuccess
            }
            composeRule.waitForIdle()

            scenario.onActivity { activity ->
                val activityController = WindowCompat.getInsetsController(
                    activity.window,
                    activity.window.decorView
                )
                assertEquals(expectedLightStatusBars, activityController.isAppearanceLightStatusBars)
                assertEquals(expectedLightNavBars, activityController.isAppearanceLightNavigationBars)
            }
        }
    }

    @Test
    fun lightMode_withDynamicTopAppBar_openingAndDismissingBottomSheet_preservesWhiteStatusBarIcons() {
        verifyBottomSheetSystemBarAppearance(
            themeCode = AppTheme.LIGHT.code,
            topBar = { DynamicTopAppBar(title = "Groups") },
            waitForText = "Groups",
            expectedLightStatusBars = false,
            expectedLightNavBars = true
        )
    }

    @Test
    fun lightMode_withoutDynamicTopAppBar_openingAndDismissingBottomSheet_preservesBlackStatusBarIcons() {
        verifyBottomSheetSystemBarAppearance(
            themeCode = AppTheme.LIGHT.code,
            topBar = {},
            waitForText = "Open Sheet",
            expectedLightStatusBars = true,
            expectedLightNavBars = true
        )
    }

    @Test
    fun darkMode_withDynamicTopAppBar_openingBottomSheet_keepsWhiteStatusBarIcons() {
        verifyBottomSheetSystemBarAppearance(
            themeCode = AppTheme.DARK.code,
            topBar = { DynamicTopAppBar(title = "Groups") },
            waitForText = "Groups",
            expectedLightStatusBars = false,
            expectedLightNavBars = false
        )
    }
}
