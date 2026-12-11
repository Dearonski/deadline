package io.github.dearonski.deadline.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navDeepLink
import androidx.navigation.toRoute
import io.github.dearonski.deadline.BuildConfig
import io.github.dearonski.deadline.R
import io.github.dearonski.deadline.share.ImportScreen
import io.github.dearonski.deadline.share.ServerSection
import io.github.dearonski.deadline.ui.edit.TaskEditScreen
import io.github.dearonski.deadline.ui.list.TaskListScreen
import io.github.dearonski.deadline.ui.settings.DemoDataSection
import io.github.dearonski.deadline.ui.settings.RemindersSection
import io.github.dearonski.deadline.ui.settings.SettingsScreen
import io.github.dearonski.deadline.ui.subjects.SubjectsScreen
import io.github.dearonski.deadline.ui.task.TaskDetailScreen
import io.github.dearonski.deadline.ui.theme.Blue
import io.github.dearonski.deadline.ui.theme.InkSecondary
import io.github.dearonski.deadline.ui.theme.Outline
import io.github.dearonski.deadline.ui.theme.Sand
import io.github.dearonski.deadline.ui.theme.White
import io.github.dearonski.deadline.ui.today.TodayScreen
import kotlinx.serialization.Serializable

@Serializable
object TodayRoute

@Serializable
object SubjectsRoute

@Serializable
object SettingsRoute

@Serializable
data class TaskRoute(val taskId: Long)

@Serializable
data class EditTaskRoute(val taskId: Long = 0L, val subjectId: Long = 0L)

@Serializable
data class TaskListRoute(val subjectId: Long = 0L)

@Serializable
object ImportRoute

@Composable
fun DeadlineApp() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val destination = backStackEntry?.destination
    val showBottomBar = destination.isTopLevel(TodayRoute::class) || destination.isTopLevel(SubjectsRoute::class)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = { if (showBottomBar) BottomBar(navController, destination) },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = TodayRoute,
            modifier = Modifier.padding(padding).consumeWindowInsets(padding),
        ) {
            composable<TodayRoute> {
                TodayScreen(
                    onOpenTask = { navController.navigate(TaskRoute(it)) },
                    onAddTask = { navController.navigate(EditTaskRoute()) },
                    onOpenAll = { navController.navigate(TaskListRoute()) },
                    onOpenSettings = { navController.navigate(SettingsRoute) },
                    onImport = { navController.navigate(ImportRoute) },
                )
            }
            composable<SubjectsRoute> {
                SubjectsScreen(onOpenSubject = { navController.navigate(TaskListRoute(it)) })
            }
            composable<TaskRoute>(deepLinks = listOf(navDeepLink<TaskRoute>(basePath = "deadline://task"))) { entry ->
                val route = entry.toRoute<TaskRoute>()
                TaskDetailScreen(
                    taskId = route.taskId,
                    onBack = { navController.popBackStack() },
                    onEdit = { navController.navigate(EditTaskRoute(taskId = route.taskId)) },
                )
            }
            composable<EditTaskRoute> { entry ->
                val route = entry.toRoute<EditTaskRoute>()
                TaskEditScreen(
                    taskId = route.taskId,
                    presetSubjectId = route.subjectId,
                    onDone = { navController.popBackStack() },
                )
            }
            composable<TaskListRoute> { entry ->
                val route = entry.toRoute<TaskListRoute>()
                TaskListScreen(
                    subjectId = route.subjectId,
                    onBack = { navController.popBackStack() },
                    onOpenTask = { navController.navigate(TaskRoute(it)) },
                    onAddTask = { navController.navigate(EditTaskRoute(subjectId = route.subjectId)) },
                )
            }
            composable<ImportRoute> {
                ImportScreen(
                    onBack = { navController.popBackStack() },
                    onOpenTask = { id ->
                        navController.navigate(TaskRoute(id)) { popUpTo<ImportRoute> { inclusive = true } }
                    },
                )
            }
            composable<SettingsRoute> {
                SettingsScreen(onBack = { navController.popBackStack() }) {
                    RemindersSection()
                    ServerSection()
                    if (BuildConfig.DEBUG) DemoDataSection(onDone = { navController.popBackStack() })
                }
            }
        }
    }
}

private fun NavDestination?.isTopLevel(route: kotlin.reflect.KClass<*>): Boolean =
    this?.hasRoute(route) == true

@Composable
private fun BottomBar(navController: NavHostController, destination: NavDestination?) {
    Column {
        HorizontalDivider(color = Outline)
        NavigationBar(containerColor = White, tonalElevation = 0.dp) {
            TabItem(navController, destination, TodayRoute, R.drawable.ic_home, "Сегодня")
            TabItem(navController, destination, SubjectsRoute, R.drawable.ic_subjects, "Предметы")
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.TabItem(
    navController: NavHostController,
    destination: NavDestination?,
    route: Any,
    @DrawableRes icon: Int,
    label: String,
) {
    NavigationBarItem(
        selected = destination.isTopLevel(route::class),
        onClick = {
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        },
        icon = { Icon(painterResource(icon), contentDescription = null) },
        label = { Text(label, style = MaterialTheme.typography.labelMedium) },
        colors = NavigationBarItemDefaults.colors(
            selectedIconColor = Blue,
            selectedTextColor = Blue,
            indicatorColor = Sand,
            unselectedIconColor = InkSecondary,
            unselectedTextColor = InkSecondary,
        ),
    )
}
