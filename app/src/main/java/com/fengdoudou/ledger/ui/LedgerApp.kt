package com.fengdoudou.ledger.ui

import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.automirrored.outlined.ListAlt
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.navArgument
import com.fengdoudou.ledger.data.LedgerRepository
import com.fengdoudou.ledger.ui.account.AccountScreen
import com.fengdoudou.ledger.ui.calendar.CalendarScreen
import com.fengdoudou.ledger.ui.category.CategoryScreen
import com.fengdoudou.ledger.ui.home.HomeScreen
import com.fengdoudou.ledger.ui.mine.MineScreen
import com.fengdoudou.ledger.ui.record.AddRecordScreen
import com.fengdoudou.ledger.ui.search.SearchScreen
import com.fengdoudou.ledger.ui.stats.StatsScreen
import com.fengdoudou.ledger.ui.timerule.TimeRuleScreen
import com.fengdoudou.ledger.ui.theme.CardWhite
import com.fengdoudou.ledger.ui.theme.LedgerTheme
import com.fengdoudou.ledger.ui.theme.LocalHideAmounts
import com.fengdoudou.ledger.ui.theme.MuteGray
import com.fengdoudou.ledger.ui.theme.OnGreen
import com.fengdoudou.ledger.ui.theme.SharkGreen
import com.fengdoudou.ledger.ui.theme.SharkGreenDark
import com.fengdoudou.ledger.ui.theme.SoftBg

@Composable
fun LedgerApp(
    repository: LedgerRepository,
    openAdd: Boolean = false,
    onAddOpened: () -> Unit = {},
) {
    val navController = rememberNavController()
    val vm: LedgerViewModel = viewModel(factory = LedgerViewModelFactory(repository))
    val theme by vm.themeState.collectAsStateWithLifecycle()
    val hideAmounts by vm.hideAmountsState.collectAsStateWithLifecycle()
    val backStack by navController.currentBackStackEntryAsState()
    val route = backStack?.destination?.route.orEmpty()
    val showBar = route in setOf("home", "calendar", "stats", "mine")

    LaunchedEffect(openAdd) {
        if (openAdd) {
            navController.navigate("add")
            onAddOpened()
        }
    }

    CompositionLocalProvider(LocalHideAmounts provides hideAmounts) {
    LedgerTheme(skin = theme.skin, appearance = theme.appearance) {
        Scaffold(
            containerColor = SoftBg,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
            if (showBar) {
                LedgerBottomBar(
                    route = routeName(route),
                    onHome = { navController.goTab("home") },
                    onCalendar = { navController.goTab("calendar") },
                    onAdd = { navController.navigate("add") },
                    onStats = { navController.goTab("stats") },
                    onMine = { navController.goTab("mine") },
                )
            }
            },
        ) { padding ->
        NavHost(
            navController = navController,
            startDestination = "home",
            modifier = Modifier.padding(padding),
            enterTransition = {
                val to = routeName(targetState.destination.route)
                val from = routeName(initialState.destination.route)
                when {
                    to == "add" -> sheetIn
                    from in TabRoutes && to in TabRoutes -> tabIn
                    else -> pushIn
                }
            },
            exitTransition = {
                val to = routeName(targetState.destination.route)
                val from = routeName(initialState.destination.route)
                when {
                    to == "add" -> fadeOut(tween(220, easing = LinearOutSlowInEasing))
                    from in TabRoutes && to in TabRoutes -> tabOut
                    else -> pushOut
                }
            },
            popEnterTransition = {
                val from = routeName(initialState.destination.route)
                if (from == "add") fadeIn(tween(240, easing = LinearOutSlowInEasing))
                else popIn
            },
            popExitTransition = {
                val from = routeName(initialState.destination.route)
                if (from == "add") sheetOut
                else popOut
            },
        ) {
            composable("home") {
                HomeScreen(
                    state = vm.homeState,
                    onPrevMonth = { vm.shiftMonth(-1) },
                    onNextMonth = { vm.shiftMonth(1) },
                    onOpenRecord = { id -> navController.navigate("add?recordId=$id") },
                    onDelete = vm::deleteRecord,
                    onSearch = { navController.navigate("search") },
                    onSetBudget = vm::setMonthlyBudget,
                    onCategories = { navController.navigate("categories") },
                    onAccounts = { navController.navigate("accounts") },
                    viewModel = vm,
                )
            }
            composable("calendar") {
                CalendarScreen(
                    state = vm.homeState,
                    onPrevMonth = { vm.shiftMonth(-1) },
                    onNextMonth = { vm.shiftMonth(1) },
                    onSelectDay = vm::selectDay,
                    onOpenRecord = { id -> navController.navigate("add?recordId=$id") },
                    onDelete = vm::deleteRecord,
                )
            }
            composable("search") {
                SearchScreen(
                    viewModel = vm,
                    onBack = { navController.popBackStack() },
                    onOpenRecord = { id -> navController.navigate("add?recordId=$id") },
                )
            }
            composable("stats") {
                StatsScreen(
                    state = vm.statsState,
                    onPeriod = vm::setStatsPeriod,
                    onType = vm::setStatsType,
                    onPrev = { vm.shiftStats(-1) },
                    onNext = { vm.shiftStats(1) },
                    onOpenRecord = { id -> navController.navigate("add?recordId=$id") },
                    onSelectCategory = vm::setStatsCategory,
                    onSetCategoryBudget = vm::setCategoryBudget,
                    viewModel = vm,
                )
            }
            composable("mine") {
                MineScreen(
                    onCategories = { navController.navigate("categories") },
                    onTimeRules = { navController.navigate("timeRules") },
                    onAccounts = { navController.navigate("accounts") },
                    viewModel = vm,
                )
            }
            composable("timeRules") {
                TimeRuleScreen(
                    viewModel = vm,
                    onBack = { navController.popBackStack() },
                )
            }
            composable("categories") {
                CategoryScreen(
                    viewModel = vm,
                    onBack = { navController.popBackStack() },
                )
            }
            composable("accounts") {
                AccountScreen(
                    viewModel = vm,
                    onBack = { navController.popBackStack() },
                )
            }
            composable(
                route = "add?recordId={recordId}",
                arguments = listOf(
                    navArgument("recordId") {
                        type = NavType.LongType
                        defaultValue = -1L
                    },
                ),
            ) { entry ->
                val recordId = entry.arguments?.getLong("recordId")?.takeIf { it > 0 }
                AddRecordScreen(
                    viewModel = vm,
                    recordId = recordId,
                    onClose = { navController.popBackStack() },
                    onManageCategories = { navController.navigate("categories") },
                )
            }
        }
    }
    }
    }
}

private val TabRoutes = setOf("home", "calendar", "stats", "mine")

private val tabIn = fadeIn(tween(260, easing = FastOutSlowInEasing)) +
    scaleIn(tween(260, easing = FastOutSlowInEasing), initialScale = 0.985f)
private val tabOut = fadeOut(tween(180, easing = LinearOutSlowInEasing)) +
    scaleOut(tween(180, easing = LinearOutSlowInEasing), targetScale = 0.99f)

private val sheetIn = slideInVertically(tween(360, easing = FastOutSlowInEasing)) { it } +
    fadeIn(tween(200, easing = FastOutSlowInEasing))
private val sheetOut = slideOutVertically(tween(280, easing = FastOutLinearInEasing)) { it } +
    fadeOut(tween(180, easing = FastOutLinearInEasing))

private val pushIn = slideInHorizontally(tween(320, easing = FastOutSlowInEasing)) { it } +
    fadeIn(tween(160, easing = FastOutSlowInEasing))
private val pushOut = slideOutHorizontally(tween(320, easing = FastOutSlowInEasing)) { -it / 3 } +
    fadeOut(tween(220, easing = LinearOutSlowInEasing))
private val popIn = slideInHorizontally(tween(320, easing = FastOutSlowInEasing)) { -it / 3 } +
    fadeIn(tween(180, easing = FastOutSlowInEasing))
private val popOut = slideOutHorizontally(tween(300, easing = FastOutLinearInEasing)) { it } +
    fadeOut(tween(180, easing = FastOutLinearInEasing))

private fun routeName(route: String?): String = route?.substringBefore("?") ?: ""

private fun NavHostController.goTab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
private fun LedgerBottomBar(
    route: String,
    onHome: () -> Unit,
    onCalendar: () -> Unit,
    onAdd: () -> Unit,
    onStats: () -> Unit,
    onMine: () -> Unit,
) {
    val barHeight = 56.dp
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer { clip = false },
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .background(CardWhite)
                .navigationBarsPadding(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(barHeight),
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    NavTab(
                        "明细",
                        Icons.AutoMirrored.Outlined.ListAlt,
                        Icons.AutoMirrored.Filled.ListAlt,
                        route == "home",
                        Modifier.weight(1f),
                        onHome,
                    )
                    NavTab(
                        "日历",
                        Icons.Outlined.CalendarMonth,
                        Icons.Filled.CalendarMonth,
                        route == "calendar",
                        Modifier.weight(1f),
                        onCalendar,
                    )
                    Spacer(Modifier.weight(1f))
                    NavTab(
                        "图表",
                        Icons.Outlined.BarChart,
                        Icons.Filled.BarChart,
                        route == "stats",
                        Modifier.weight(1f),
                        onStats,
                    )
                    NavTab(
                        "我的",
                        Icons.Outlined.Person,
                        Icons.Filled.Person,
                        route == "mine",
                        Modifier.weight(1f),
                        onMine,
                    )
                }
            }
        }
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = (-20).dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .shadow(8.dp, CircleShape)
                    .clip(CircleShape)
                    .background(SharkGreen)
                    .clickable(onClick = onAdd),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "记账", tint = OnGreen, modifier = Modifier.size(30.dp))
            }
            Text("记账", fontSize = 10.sp, color = MuteGray)
        }
    }
}

@Composable
private fun NavTab(
    label: String,
    outlined: ImageVector,
    filled: ImageVector,
    selected: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val color = if (selected) SharkGreenDark else MuteGray
    Column(
        modifier = modifier
            .clickable(onClick = onClick)
            .padding(top = 7.dp, bottom = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            if (selected) filled else outlined,
            contentDescription = label,
            tint = color,
            modifier = Modifier.size(24.dp),
        )
        Text(label, fontSize = 10.sp, color = color)
    }
}
