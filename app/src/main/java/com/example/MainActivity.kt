package com.example

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AppScreen
import com.example.data.ScheduleViewMode
import com.example.data.initialsFromName
import com.example.notifications.NotificationHelper
import com.example.ui.components.AmbientRefractionBackground
import com.example.ui.components.AppLaunchLogoOverlay
import com.example.ui.components.FloatingGlassDock
import com.example.ui.components.LiquidGlassFab
import com.example.ui.screens.AccountDriveScreen
import com.example.ui.screens.AddOptionsScreen
import com.example.ui.screens.AllTasksScreen
import com.example.ui.screens.CoursesScreen
import com.example.ui.screens.DayDetailScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.NewReminderScreen
import com.example.ui.screens.ScheduleScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.NoteCollegeTheme
import com.example.ui.viewmodel.NoteCollegeViewModel
import com.example.widget.TodayDeadlineWidgetProvider

class MainActivity : ComponentActivity() {
    private var widgetDeepLinkState by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        extractWidgetAction(intent)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT,
            ),
            navigationBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT,
            ),
        )
        setContent {
            NoteCollegeTheme(darkTheme = false) {
                NoteCollegeApp(
                    widgetAction = widgetDeepLinkState,
                    onConsumeWidgetAction = { widgetDeepLinkState = null },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractWidgetAction(intent)
    }

    private fun extractWidgetAction(intent: Intent?) {
        if (intent == null) return
        when {
            intent.getBooleanExtra(TodayDeadlineWidgetProvider.EXTRA_OPEN_ADD_REMINDER, false) -> {
                widgetDeepLinkState = TodayDeadlineWidgetProvider.EXTRA_OPEN_ADD_REMINDER
            }
            intent.getBooleanExtra(TodayDeadlineWidgetProvider.EXTRA_OPEN_TODAY_DETAIL, false) -> {
                widgetDeepLinkState = TodayDeadlineWidgetProvider.EXTRA_OPEN_TODAY_DETAIL
            }
        }
    }
}

private sealed interface PageSlot {
    data object RootTabs : PageSlot
    data class Detail(val screen: AppScreen) : PageSlot
}

@Composable
fun NoteCollegeApp(
    widgetAction: String? = null,
    onConsumeWidgetAction: () -> Unit = {},
    viewModel: NoteCollegeViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val scheduleMode by viewModel.scheduleMode.collectAsStateWithLifecycle()
    val selectedYear by viewModel.selectedScheduleYear.collectAsStateWithLifecycle()
    val selectedMonth by viewModel.selectedScheduleMonth.collectAsStateWithLifecycle()
    val selectedDay by viewModel.selectedScheduleDay.collectAsStateWithLifecycle()
    val openFilterFlag by viewModel.openFilterPanelOnAllTasks.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var launchTrigger by remember { mutableIntStateOf(0) }
    var showLaunchLogo by remember { mutableStateOf(true) }
    var askedNotifOnce by remember { mutableStateOf(false) }

    val avatarInitials = initialsFromName(uiState.settings.googleAccountName)

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            NotificationHelper.ensureChannels(context)
        }
    }

    LaunchedEffect(widgetAction) {
        when (widgetAction) {
            TodayDeadlineWidgetProvider.EXTRA_OPEN_ADD_REMINDER -> {
                viewModel.openAddReminderFromWidget()
                onConsumeWidgetAction()
            }
            TodayDeadlineWidgetProvider.EXTRA_OPEN_TODAY_DETAIL -> {
                viewModel.openTodayDetailFromWidget()
                onConsumeWidgetAction()
            }
        }
    }

    val latestWidgetAction by rememberUpdatedState(widgetAction)

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_START) {
                launchTrigger += 1
                showLaunchLogo = true
                if (latestWidgetAction == null) {
                    viewModel.openRealCalendarOnAppLaunch()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(showLaunchLogo, uiState.settings.notificationsEnabled) {
        if (!showLaunchLogo &&
            !askedNotifOnce &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            uiState.settings.notificationsEnabled &&
            !NotificationHelper.hasNotificationPermission(context)
        ) {
            askedNotifOnce = true
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val isRootTab = currentScreen is AppScreen.Home ||
        currentScreen is AppScreen.Courses ||
        currentScreen is AppScreen.Schedule

    val showChrome = when (currentScreen) {
        is AppScreen.Home,
        is AppScreen.Courses,
        is AppScreen.Schedule,
        is AppScreen.AllTasks,
        is AppScreen.DayDetail,
        -> true
        is AppScreen.AddOptions,
        is AppScreen.NewReminder,
        is AppScreen.AccountDrive,
        is AppScreen.Settings,
        -> false
    }

    val activeDockTab = when (currentScreen) {
        is AppScreen.Home -> 0
        is AppScreen.Courses, is AppScreen.AllTasks -> 1
        is AppScreen.Schedule, is AppScreen.DayDetail -> 2
        else -> 0
    }

    val pagerState = rememberPagerState(initialPage = activeDockTab, pageCount = { 3 })

    LaunchedEffect(activeDockTab, isRootTab) {
        if (isRootTab && pagerState.currentPage != activeDockTab) {
            pagerState.animateScrollToPage(
                page = activeDockTab,
                animationSpec = spring(
                    dampingRatio = 0.88f,
                    stiffness = 400f,
                ),
            )
        }
    }

    LaunchedEffect(pagerState, isRootTab) {
        snapshotFlow { pagerState.settledPage }
            .collect { settled ->
                if (isRootTab && settled != activeDockTab) {
                    viewModel.selectDockTab(settled)
                }
            }
    }

    val pageSlot = if (isRootTab) PageSlot.RootTabs else PageSlot.Detail(currentScreen)

    AmbientRefractionBackground {
        Box(modifier = Modifier.fillMaxSize()) {
            AnimatedContent(
                targetState = pageSlot,
                transitionSpec = {
                    val isForward = targetState.motionRank() >= initialState.motionRank()
                    val offsetSpring = spring<IntOffset>(
                        dampingRatio = 0.90f,
                        stiffness = 440f,
                    )
                    val fadeInSpec = tween<Float>(durationMillis = 180)
                    val fadeOutSpec = tween<Float>(durationMillis = 150)

                    if (isForward) {
                        (slideInHorizontally(offsetSpring) { it } + fadeIn(fadeInSpec)) togetherWith
                            (slideOutHorizontally(offsetSpring) { -it / 3 } + fadeOut(fadeOutSpec))
                    } else {
                        (slideInHorizontally(offsetSpring) { -it / 3 } + fadeIn(fadeInSpec)) togetherWith
                            (slideOutHorizontally(offsetSpring) { it } + fadeOut(fadeOutSpec))
                    }
                },
                label = "screen_transition",
                modifier = Modifier.fillMaxSize(),
            ) { slot ->
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    when (slot) {
                        is PageSlot.RootTabs -> {
                            HorizontalPager(
                                state = pagerState,
                                beyondViewportPageCount = 2,
                                modifier = Modifier.fillMaxSize(),
                            ) { page ->
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.TopCenter,
                                ) {
                                    when (page) {
                                        0 -> HomeScreen(
                                            uiState = uiState,
                                            onToggleOffline = viewModel::toggleOfflineMode,
                                            onOpenAccount = { viewModel.navigateTo(AppScreen.AccountDrive) },
                                            onOpenTodaySchedule = {
                                                viewModel.navigateTo(AppScreen.Schedule(ScheduleViewMode.DAY), resetRoot = true)
                                            },
                                            onOpenAllTasks = { expandFilters ->
                                                viewModel.openAllTasksWithFilter(course = null, expandFilters = expandFilters)
                                            },
                                            onOpenDayDetail = { d, m, y ->
                                                viewModel.navigateTo(AppScreen.DayDetail(day = d, month = m, year = y))
                                            },
                                            onOpenAddReminder = {
                                                viewModel.navigateTo(AppScreen.NewReminder())
                                            },
                                            onToggleTaskDone = viewModel::toggleTaskDone,
                                        )

                                        1 -> CoursesScreen(
                                            uiState = uiState,
                                            onOpenCourseTasks = { courseCode ->
                                                viewModel.openAllTasksWithFilter(course = courseCode, expandFilters = true)
                                            },
                                            onOpenAllTasks = {
                                                viewModel.openAllTasksWithFilter(course = null, expandFilters = false)
                                            },
                                            onOpenAccount = { viewModel.navigateTo(AppScreen.AccountDrive) },
                                            onOpenAddReminder = { viewModel.navigateTo(AppScreen.NewReminder()) },
                                        )

                                        else -> ScheduleScreen(
                                            uiState = uiState,
                                            activeMode = scheduleMode,
                                            selectedYear = selectedYear,
                                            selectedMonth = selectedMonth,
                                            selectedDay = selectedDay,
                                            onSelectMode = viewModel::setScheduleMode,
                                            onSelectYear = viewModel::setSelectedScheduleYear,
                                            onSelectMonth = viewModel::setSelectedScheduleMonth,
                                            onSelectDay = viewModel::setSelectedScheduleDay,
                                            onSelectDate = viewModel::setSelectedScheduleDate,
                                            onShiftMonth = viewModel::shiftScheduleMonth,
                                            onShiftWeek = viewModel::shiftScheduleWeek,
                                            onJumpToToday = viewModel::jumpScheduleToToday,
                                            onOpenDayDetail = { day, month, year ->
                                                viewModel.navigateTo(AppScreen.DayDetail(day = day, month = month, year = year))
                                            },
                                            onOpenAccount = { viewModel.navigateTo(AppScreen.AccountDrive) },
                                            onOpenAddReminder = { day, month, year ->
                                                viewModel.navigateTo(
                                                    AppScreen.NewReminder(
                                                        preselectedDay = day,
                                                        preselectedMonth = month,
                                                        preselectedYear = year,
                                                        returnToSchedule = true,
                                                    ),
                                                )
                                            },
                                            onToggleTaskDone = viewModel::toggleTaskDone,
                                        )
                                    }
                                }
                            }
                        }

                        is PageSlot.Detail -> {
                            when (val screen = slot.screen) {
                                is AppScreen.AllTasks -> AllTasksScreen(
                                    uiState = uiState,
                                    initialCourseFilter = screen.initialCourse,
                                    initiallyExpandFilterPanel = openFilterFlag,
                                    onBack = {
                                        viewModel.clearOpenFilterFlag()
                                        viewModel.navigateBack()
                                    },
                                    onOpenAccount = { viewModel.navigateTo(AppScreen.AccountDrive) },
                                    onToggleTaskDone = viewModel::toggleTaskDone,
                                )

                                is AppScreen.DayDetail -> DayDetailScreen(
                                    uiState = uiState,
                                    initialDay = screen.day,
                                    month = screen.month,
                                    year = screen.year,
                                    onBack = { viewModel.navigateBack() },
                                    onOpenAccount = { viewModel.navigateTo(AppScreen.AccountDrive) },
                                    onOpenAllTasks = { viewModel.openAllTasksWithFilter() },
                                    onAddNewReminderForDay = { d, m, y ->
                                        viewModel.navigateTo(
                                            AppScreen.NewReminder(
                                                preselectedDay = d,
                                                preselectedMonth = m,
                                                preselectedYear = y,
                                            ),
                                        )
                                    },
                                    onToggleTaskDone = viewModel::toggleTaskDone,
                                    onToggleTaskAlarm = viewModel::toggleTaskAlarm,
                                )

                                is AppScreen.AddOptions -> AddOptionsScreen(
                                    avatarInitials = avatarInitials,
                                    onBack = { viewModel.navigateBack() },
                                    onOpenAccount = { viewModel.navigateTo(AppScreen.AccountDrive) },
                                    onAddToTasks = {
                                        viewModel.navigateTo(AppScreen.NewReminder(returnToSchedule = false))
                                    },
                                    onAddToSchedule = {
                                        viewModel.navigateTo(AppScreen.Schedule(ScheduleViewMode.DAY), resetRoot = true)
                                    },
                                )

                                is AppScreen.NewReminder -> NewReminderScreen(
                                    preselectedDay = screen.preselectedDay,
                                    preselectedMonth = screen.preselectedMonth,
                                    preselectedYear = screen.preselectedYear,
                                    avatarInitials = avatarInitials,
                                    existingTasks = uiState.tasks,
                                    onBack = { viewModel.navigateBack() },
                                    onOpenAccount = { viewModel.navigateTo(AppScreen.AccountDrive) },
                                    onSave = { title, course, note, y, m, d, h, min, important, colorHex ->
                                        viewModel.addReminder(
                                            title = title,
                                            courseRaw = course,
                                            note = note,
                                            year = y,
                                            month = m,
                                            day = d,
                                            hour = h,
                                            minute = min,
                                            isImportant = important,
                                            markerColorHex = colorHex,
                                            returnToSchedule = screen.returnToSchedule,
                                            navigateAfterSave = true,
                                        )
                                    },
                                )

                                is AppScreen.AccountDrive -> AccountDriveScreen(
                                    uiState = uiState,
                                    viewModel = viewModel,
                                    onBack = { viewModel.navigateBack() },
                                    onOpenSettings = { viewModel.navigateTo(AppScreen.Settings) },
                                )

                                is AppScreen.Settings -> SettingsScreen(
                                    uiState = uiState,
                                    viewModel = viewModel,
                                    onBack = { viewModel.navigateBack() },
                                    onOpenAccount = { viewModel.navigateTo(AppScreen.AccountDrive) },
                                )

                                else -> Unit
                            }
                        }
                    }
                }
            }

            // Floating Glassmorphism Bottom Navigation Dock + Liquid Glass FAB
            AnimatedVisibility(
                visible = showChrome,
                enter = fadeIn(tween(180)) + slideInVertically(
                    animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMedium),
                    initialOffsetY = { it / 2 },
                ),
                exit = fadeOut(tween(140)) + slideOutVertically(
                    animationSpec = tween(140),
                    targetOffsetY = { it / 2 },
                ),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(end = 20.dp, bottom = 92.dp),
            ) {
                LiquidGlassFab(
                    onClick = { viewModel.navigateTo(AppScreen.AddOptions) },
                )
            }

            AnimatedVisibility(
                visible = showChrome,
                enter = fadeIn(tween(180)) + slideInVertically(
                    animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMedium),
                    initialOffsetY = { it / 2 },
                ),
                exit = fadeOut(tween(140)) + slideOutVertically(
                    animationSpec = tween(140),
                    targetOffsetY = { it / 2 },
                ),
                modifier = Modifier.align(Alignment.BottomCenter),
            ) {
                FloatingGlassDock(
                    activeTab = activeDockTab,
                    onSelectTab = viewModel::selectDockTab,
                    pagerPosition = if (isRootTab) {
                        pagerState.currentPage + pagerState.currentPageOffsetFraction
                    } else {
                        null
                    },
                )
            }

            if (showLaunchLogo && launchTrigger > 0) {
                AppLaunchLogoOverlay(
                    launchTrigger = launchTrigger,
                    onFinished = { showLaunchLogo = false },
                )
            }
        }
    }
}

private fun PageSlot.motionRank(): Int = when (this) {
    PageSlot.RootTabs -> 0
    is PageSlot.Detail -> screen.motionRank()
}

private fun AppScreen.motionRank(): Int = when (this) {
    is AppScreen.Home -> 0
    is AppScreen.Courses -> 1
    is AppScreen.Schedule -> 2
    is AppScreen.AllTasks -> 10
    is AppScreen.DayDetail -> 11
    is AppScreen.AddOptions -> 12
    is AppScreen.NewReminder -> 13
    is AppScreen.AccountDrive -> 14
    is AppScreen.Settings -> 15
}
