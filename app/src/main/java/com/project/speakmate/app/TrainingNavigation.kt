package com.project.speakmate.app

import androidx.compose.runtime.remember
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.project.speakmate.ui.training.GoalAssessmentCallRoute
import com.project.speakmate.ui.training.GoalAssessmentResultRoute
import com.project.speakmate.ui.training.GoalAssessmentRoute
import com.project.speakmate.ui.training.PathCompletionRoute
import com.project.speakmate.ui.training.TrainingPathRoute
import com.project.speakmate.ui.training.UnitCallRoute
import com.project.speakmate.ui.training.UnitPreparationRoute
import com.project.speakmate.ui.training.UnitResultRoute
import kotlin.reflect.KClass

fun NavGraphBuilder.trainingNavigation(
    actions: AppNavigationActions,
    navController: NavHostController,
    notice: AppNavigationNotice
) {
    composable<AppRoute.TrainingPath> { pathBackStackEntry ->
        TrainingPathRoute(
            goalId = pathBackStackEntry.toRoute<AppRoute.TrainingPath>().goalId,
            onOpenActivity = { activity ->
                navController.ifCurrent(pathBackStackEntry) { actions.openActivity(activity) }
            },
            onStartPlacement = actions::openPlacement,
            onFreePractice = actions::openPractice,
            onViewCompletedPath = {
                navController.navigate(AppRoute.PathCompletion) { launchSingleTop = true }
            },
            onStartPromotion = {
                navController.navigate(AppRoute.Reassessment) { launchSingleTop = true }
            }
        )
    }
    composable<AppRoute.UnitPreparation> { backStackEntry ->
        val route = backStackEntry.toRoute<AppRoute.UnitPreparation>()
        UnitPreparationRoute(
            unitId = route.unitId,
            onBack = navController::popBackStack,
            onStartRoleplay = {
                navController.navigate(AppRoute.UnitCall(route.unitId)) { launchSingleTop = true }
            },
            noticeContent = {
                if (notice.entryId == backStackEntry.id)
                    AppNavigationNoticeContent(hostState = notice.hostState)
            }
        )
    }
    composable<AppRoute.UnitCall> { backStackEntry ->
        val route = backStackEntry.toRoute<AppRoute.UnitCall>()
        val matchesPreparation: (AppRoute.UnitPreparation) -> Boolean = { it.unitId == route.unitId }
        val preparationEntry =
            remember(backStackEntry) {
                navController.findPreparationEntry(!route.isRetry, matchesPreparation)
            }
        UnitCallRoute(
            unitId = route.unitId,
            isRetry = route.isRetry,
            onBack = navController::popBackStack,
            onCompleted = { attemptId, isReplay ->
                navController.ifCurrent(backStackEntry) {
                    navController.navigate(
                        AppRoute.UnitResult(
                            unitId = route.unitId,
                            attemptId = attemptId,
                            isReplay = isReplay
                        )
                    ) {
                        popUpTo<AppRoute.UnitCall> { inclusive = true }
                    }
                }
            },
            viewModel = hiltViewModel(preparationEntry ?: backStackEntry),
            onCallCancelled = {
                navController.cancelCallToPreparation(
                    entry = backStackEntry,
                    actions = actions,
                    destination = AppRoute.UnitPreparation(route.unitId),
                    popUpToRoute = AppRoute.UnitCall::class,
                    matches = matchesPreparation
                )
            }
        )
    }
    composable<AppRoute.UnitResult> { backStackEntry ->
        val route = backStackEntry.toRoute<AppRoute.UnitResult>()
        val retry: () -> Unit = {
            navController.ifCurrent(backStackEntry) {
                navController.navigate(AppRoute.UnitCall(unitId = route.unitId, isRetry = true)) {
                    popUpTo<AppRoute.UnitResult> { inclusive = true }
                }
            }
        }
        UnitResultRoute(
            onBack = navController::popBackStack,
            onContinuePath = actions::returnToPath,
            onReplayUnit = retry,
            onRetryUnit = retry,
            onReviewLesson = {
                navController.ifCurrent(backStackEntry) {
                    if (!navController.popBackStack(AppRoute.UnitPreparation(route.unitId), false)) {
                        navController.navigate(AppRoute.UnitPreparation(route.unitId)) {
                            popUpTo<AppRoute.UnitResult> { inclusive = true }
                        }
                    }
                }
            },
            onOpenHistory = actions::openHistory
        )
    }
    composable<AppRoute.GoalAssessment> { backStackEntry ->
        val route = backStackEntry.toRoute<AppRoute.GoalAssessment>()
        if (route.isCalling) {
            val matchesPreparation: (AppRoute.GoalAssessment) -> Boolean = {
                it.goalId == route.goalId && !it.isCalling
            }
            val preparationEntry =
                remember(backStackEntry) {
                    navController.findPreparationEntry(!route.isRetry, matchesPreparation)
                }
            GoalAssessmentCallRoute(
                isRetry = route.isRetry,
                onBack = navController::popBackStack,
                onReturnToPath = actions::returnToPath,
                onCompleted = { attemptId, isReplay ->
                    navController.ifCurrent(backStackEntry) {
                        navController.navigate(
                            AppRoute.GoalAssessmentResult(
                                goalId = route.goalId,
                                attemptId = attemptId,
                                isReplay = isReplay
                            )
                        ) {
                            popUpTo<AppRoute.GoalAssessment> { inclusive = true }
                        }
                    }
                },
                viewModel = hiltViewModel(preparationEntry ?: backStackEntry),
                onCallCancelled = {
                    navController.cancelCallToPreparation(
                        entry = backStackEntry,
                        actions = actions,
                        destination = AppRoute.GoalAssessment(goalId = route.goalId),
                        popUpToRoute = AppRoute.GoalAssessment::class,
                        matches = matchesPreparation
                    )
                }
            )
        } else {
            GoalAssessmentRoute(
                onBack = navController::popBackStack,
                onReturnToPath = actions::returnToPath,
                onStartAssessment = {
                    navController.ifCurrent(backStackEntry) { navController.navigate(route.copy(isCalling = true)) }
                },
                onReviewLessons = { actions.openGoal(route.goalId) },
                noticeContent = {
                    if (notice.entryId == backStackEntry.id)
                        AppNavigationNoticeContent(hostState = notice.hostState)
                }
            )
        }
    }
    composable<AppRoute.GoalAssessmentResult> { backStackEntry ->
        val route = backStackEntry.toRoute<AppRoute.GoalAssessmentResult>()
        GoalAssessmentResultRoute(
            onBack = navController::popBackStack,
            onRetryAssessment = {
                navController.ifCurrent(backStackEntry) {
                    navController.navigate(
                        AppRoute.GoalAssessment(
                            goalId = route.goalId,
                            isCalling = true,
                            isRetry = true
                        )
                    ) {
                        popUpTo<AppRoute.GoalAssessmentResult> { inclusive = true }
                    }
                }
            },
            onOpenNextGoal = actions::openGoal,
            onViewCompletedPath = {
                navController.navigate(AppRoute.PathCompletion) {
                    popUpTo<AppRoute.TrainingPath> { inclusive = false }
                    launchSingleTop = true
                }
            },
            onReturnToPath = actions::returnToPath,
            onReviewLessons = { actions.openGoal(route.goalId) },
            onViewSession = if (route.attemptId.isBlank()) null else {
                {
                    navController.ifCurrent(backStackEntry) {
                        navController.navigate(AppRoute.SessionDetail(attemptId = route.attemptId)) {
                            launchSingleTop = true
                        }
                    }
                }
            }
        )
    }
    composable<AppRoute.PathCompletion> {
        PathCompletionRoute(
            onBack = navController::popBackStack,
            onReturnToPath = actions::returnToPath,
            onFreePractice = actions::openPractice,
            onStartPromotion = {
                navController.navigate(AppRoute.Reassessment) { launchSingleTop = true }
            }
        )
    }
}

inline fun NavHostController.ifCurrent(entry: NavBackStackEntry, action: () -> Unit) {
    if (currentBackStackEntry == entry) action()
}

inline fun <reified T : AppRoute> NavBackStackEntry?.isPreparationEntry(matches: (T) -> Boolean): Boolean =
    this != null && destination.hasRoute<T>() && matches(toRoute())

inline fun <reified T : AppRoute> NavHostController.findPreparationEntry(
    enabled: Boolean,
    matches: (T) -> Boolean
): NavBackStackEntry? =
    if (!enabled) null else previousBackStackEntry?.takeIf { it.isPreparationEntry(matches) }

inline fun <reified T : AppRoute> NavHostController.cancelCallToPreparation(
    entry: NavBackStackEntry,
    actions: AppNavigationActions,
    destination: T,
    popUpToRoute: KClass<out AppRoute>,
    enabled: Boolean = true,
    matches: (T) -> Boolean
) {
    ifCurrent(entry) {
        if (enabled && actions.isSessionReady) {
            actions.returnToPreparation(
                destination = destination,
                shouldPop = previousBackStackEntry.isPreparationEntry(matches),
                popUpToRoute = popUpToRoute
            )
        }
    }
}
