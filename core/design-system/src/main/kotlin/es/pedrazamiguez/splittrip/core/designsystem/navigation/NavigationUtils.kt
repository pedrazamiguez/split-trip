package es.pedrazamiguez.splittrip.core.designsystem.navigation

import es.pedrazamiguez.splittrip.domain.model.Group

/**
 * Pure utility functions for navigation decision-making.
 *
 * Extracted from composables ([AppNavHost], [MainScreen]) so the critical
 * business logic can be unit-tested without Compose or instrumentation.
 */
object NavigationUtils {

    fun resolveStartDestination(
        isUserLoggedIn: Boolean?,
        onboardingCompleted: Boolean?,
        isReconciled: Boolean?,
        isReconciliationChecked: Boolean,
        hasPendingReconciliation: Boolean?
    ): String? = when {
        isUserLoggedIn == null || onboardingCompleted == null || isReconciled == null -> null
        isUserLoggedIn == false -> Routes.LOGIN
        isReconciled == false && !isReconciliationChecked -> null
        isReconciled == false && hasPendingReconciliation == true -> Routes.RECONCILIATION
        onboardingCompleted == false -> Routes.ONBOARDING
        else -> Routes.MAIN
    }

    /**
     * Action to take when [MainActivity.onNewIntent] receives an [Intent].
     */
    enum class DeepLinkDispatchAction {
        IGNORE,
        BUFFER,
        HANDLE_IMMEDIATELY
    }

    /**
     * Classifies how an incoming `onNewIntent` should be handled based on whether it
     * carries a deep-link URI and the current root navigation route.
     */
    fun resolveNewIntentAction(
        hasDeepLinkUri: Boolean,
        currentRoute: String?
    ): DeepLinkDispatchAction = when {
        !hasDeepLinkUri -> DeepLinkDispatchAction.IGNORE
        currentRoute == null || isGateRoute(currentRoute) -> DeepLinkDispatchAction.BUFFER
        else -> DeepLinkDispatchAction.HANDLE_IMMEDIATELY
    }

    private fun isGateRoute(route: String?): Boolean =
        isAuthRoute(route) || route == Routes.ONBOARDING || route == Routes.RECONCILIATION

    /**
     * Resolves the destination to navigate to after a successful login.
     *
     * @param onboardingCompleted Whether the user has completed onboarding.
     * @return [Routes.MAIN] if onboarding is done, [Routes.ONBOARDING] otherwise.
     */
    fun resolvePostLoginDestination(onboardingCompleted: Boolean?): String =
        if (onboardingCompleted == true) Routes.MAIN else Routes.ONBOARDING

    /**
     * Resolves the navigation destination when a user encounters a paywall or initiates an upgrade.
     *
     * Anonymous guest users must first link or register an account before purchasing subscriptions,
     * so they are directed to [Routes.SETTINGS_ACCOUNT_STATUS]. Authenticated users are directed
     * to [Routes.SETTINGS_SUBSCRIPTIONS].
     *
     * @param isAnonymous Whether the acting user has an anonymous (guest) auth session.
     * @param source Optional entry-source attribution for paywall telemetry.
     * @return [Routes.SETTINGS_ACCOUNT_STATUS] if anonymous, [Routes.settingsSubscriptionsRoute] otherwise.
     */
    fun resolveUpgradeDestination(isAnonymous: Boolean, source: String? = null): String =
        if (isAnonymous) Routes.SETTINGS_ACCOUNT_STATUS else Routes.settingsSubscriptionsRoute(source)

    /**
     * Filters and sorts [NavigationProvider]s to only include tabs that should
     * be visible given the current group-selection state.
     *
     * Providers with [NavigationProvider.requiresSelectedGroup] == `true` are
     * hidden when no group is selected (`selectedGroupId == null`).
     *
     * @param providers All registered navigation providers.
     * @param selectedGroup The currently selected group domain object, or `null`.
     * @return Visible providers sorted by [NavigationProvider.order].
     */
    fun filterVisibleProviders(
        providers: List<NavigationProvider>,
        selectedGroup: Group?
    ): List<NavigationProvider> = providers
        .filter { !it.requiresSelectedGroup || selectedGroup != null }
        .sortedBy { it.order }

    /**
     * Returns `true` if [route] belongs to the pre-authentication flow
     * ([Routes.LOGIN], [Routes.REGISTER], or [Routes.FORGOT_PASSWORD]).
     */
    fun isAuthRoute(route: String?): Boolean =
        route == Routes.LOGIN ||
            route == Routes.REGISTER ||
            route == Routes.FORGOT_PASSWORD

    /**
     * Determines whether a session-expiration teardown and feedback pill should run
     * for an auth-state transition.
     *
     * Only triggers on a `true -> false` transition that was NOT initiated by an explicit
     * user sign-out (or internal auth rollback) and when the user is NOT currently on a
     * pre-authentication route.
     */
    fun shouldHandleSessionExpired(
        previousLoggedIn: Boolean?,
        currentLoggedIn: Boolean?,
        isExplicitSignOut: Boolean,
        currentRoute: String? = null
    ): Boolean =
        previousLoggedIn == true &&
            currentLoggedIn == false &&
            !isExplicitSignOut &&
            !isAuthRoute(currentRoute)

    /**
     * Determines whether the root [NavHostController] should redirect to [Routes.LOGIN]
     * following session expiration given the active [currentRoute].
     */
    fun shouldNavigateOnSessionExpired(currentRoute: String?): Boolean =
        currentRoute != null && !isAuthRoute(currentRoute)
}
