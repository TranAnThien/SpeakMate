package com.project.speakmate.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.currentStateAsState
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import androidx.navigation.navigation
import androidx.navigation.toRoute
import com.project.speakmate.ui.placement.PlacementRoute
import com.project.speakmate.ui.placement.ReassessmentRoute

fun NavGraphBuilder.placementNavigation(actions: AppNavigationActions, navController: NavHostController) {
    assessmentFlowNavigation<AppRoute.Placement, AppRoute.PlacementStep>(
        navController = navController,
        actions = actions,
        startDestination = AppRoute.PlacementStep(),
        stepForCalling = AppRoute::PlacementStep
    ) { backStackEntry, graphEntry, onChangeCallDestination ->
        PlacementRoute(
            viewModel = hiltViewModel(graphEntry),
            isCallDestination = backStackEntry.toRoute<AppRoute.PlacementStep>().isCalling,
            onChangeCallDestination = onChangeCallDestination,
            onHome = actions::returnToPath
        )
    }
    assessmentFlowNavigation<AppRoute.Reassessment, AppRoute.ReassessmentStep>(
        navController = navController,
        actions = actions,
        startDestination = AppRoute.ReassessmentStep(),
        stepForCalling = AppRoute::ReassessmentStep
    ) { backStackEntry, graphEntry, onChangeCallDestination ->
        ReassessmentRoute(
            viewModel = hiltViewModel(graphEntry),
            isCallDestination = backStackEntry.toRoute<AppRoute.ReassessmentStep>().isCalling,
            onChangeCallDestination = onChangeCallDestination,
            onReturnToPath = actions::returnToPath,
            onOpenPromotedPath = actions::returnToPath,
            onHome = actions::returnToPath,
            onOpenProfile = {
                navController.ifCurrent(backStackEntry) {
                    actions.returnToPath()
                    actions.openProfile()
                }
            }
        )
    }
}

private inline fun <reified Graph : AppRoute, reified Step : AppRoute> NavGraphBuilder.assessmentFlowNavigation(
    navController: NavHostController,
    actions: AppNavigationActions,
    startDestination: Step,
    noinline stepForCalling: (Boolean) -> Step,
    noinline content: @Composable (NavBackStackEntry, NavBackStackEntry, (Boolean) -> Unit) -> Unit
) {
    navigation<Graph>(startDestination = startDestination) {
        composable<Step> { backStackEntry ->
            val graphEntry =
                remember(backStackEntry) {
                    try {
                        navController.getBackStackEntry<Graph>()
                    } catch (_: IllegalArgumentException) {
                        null
                    }
                }
            val graphLifecycleState = graphEntry?.lifecycle?.currentStateAsState()?.value
            if (graphEntry == null || graphLifecycleState == Lifecycle.State.DESTROYED) {
                LaunchedEffect(backStackEntry) { navController.ifCurrent(backStackEntry, actions::returnToPath) }
            } else {
                content(backStackEntry, graphEntry) { isCalling ->
                    navController.ifCurrent(backStackEntry) {
                        navController.navigate(stepForCalling(isCalling)) {
                            popUpTo<Step> { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                }
            }
        }
    }
}
