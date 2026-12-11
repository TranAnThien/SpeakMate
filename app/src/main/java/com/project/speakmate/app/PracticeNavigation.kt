package com.project.speakmate.app

import androidx.compose.runtime.remember
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.project.speakmate.ui.practice.PracticeSummaryRoute
import com.project.speakmate.ui.practice.ScenarioCatalogRoute
import com.project.speakmate.ui.practice.ScenarioPreparationRoute

fun NavGraphBuilder.practiceNavigation(
    actions: AppNavigationActions,
    navController: NavHostController,
    notice: AppNavigationNotice
) {
    composable<AppRoute.ScenarioCatalog> {
        ScenarioCatalogRoute(
            { navController.navigate(AppRoute.ScenarioPreparation(it)) { launchSingleTop = true } },
            actions::openPath
        )
    }
    composable<AppRoute.ScenarioPreparation> { backStackEntry ->
        val route = backStackEntry.toRoute<AppRoute.ScenarioPreparation>()
        val preparationRoute = route.copy(isCalling = false)
        val preparationEntry =
            remember(backStackEntry) {
                if (!route.isCalling) null
                else navController.previousBackStackEntry?.takeIf {
                    it.isPreparationEntry<AppRoute.ScenarioPreparation> { prev -> prev == preparationRoute }
                }
            }
        ScenarioPreparationRoute(
            isCalling = route.isCalling,
            onBack = navController::popBackStack,
            onStartCall = {
                navController.ifCurrent(backStackEntry) { navController.navigate(route.copy(isCalling = true)) }
            },
            onPracticeCompleted = { attemptId, title ->
                navController.ifCurrent(backStackEntry) {
                    navController.navigate(AppRoute.PracticeSummary(attemptId, title)) {
                        popUpTo<AppRoute.ScenarioPreparation> { inclusive = true }
                    }
                }
            },
            viewModel = hiltViewModel(preparationEntry ?: backStackEntry),
            onCallCancelled = {
                navController.ifCurrent(backStackEntry) {
                    if (route.isCalling && actions.isSessionReady) {
                        actions.returnToPreparation(
                            destination = preparationRoute,
                            shouldPop =
                                navController.previousBackStackEntry.isPreparationEntry<AppRoute.ScenarioPreparation> {
                                    it == preparationRoute
                                },
                            popUpToRoute = AppRoute.ScenarioPreparation::class
                        )
                    }
                }
            },
            noticeContent = {
                if (!route.isCalling && notice.entryId == backStackEntry.id)
                    AppNavigationNoticeContent(hostState = notice.hostState)
            }
        )
    }
    composable<AppRoute.PracticeSummary> { backStackEntry ->
        PracticeSummaryRoute(
            onDone = {
                navController.ifCurrent(backStackEntry) {
                    navController.navigate(AppRoute.ScenarioCatalog) {
                        popUpTo<AppRoute.ScenarioCatalog> { inclusive = false }
                        launchSingleTop = true
                    }
                }
            },
            onViewSavedTranscript = { attemptId ->
                navController.ifCurrent(backStackEntry) {
                    navController.navigate(AppRoute.SessionDetail(attemptId)) {
                        launchSingleTop = true
                    }
                }
            },
            onOpenHistory = {
                navController.ifCurrent(backStackEntry) { actions.selectTab(AppDestination.HISTORY) }
            }
        )
    }
}
