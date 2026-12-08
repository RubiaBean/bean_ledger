package com.fengdoudou.zdm.ui

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.fengdoudou.zdm.ui.bundle.BundleScreen
import com.fengdoudou.zdm.ui.calc.CalcScreen
import com.fengdoudou.zdm.ui.catalog.CatalogScreen
import com.fengdoudou.zdm.ui.coupon.CouponClipScreen
import com.fengdoudou.zdm.ui.home.HomeScreen
import com.fengdoudou.zdm.ui.mine.MineScreen
import com.fengdoudou.zdm.ui.product.EditProductScreen
import com.fengdoudou.zdm.ui.product.ProductScreen
import com.fengdoudou.zdm.ui.quote.QuoteScreen
import com.fengdoudou.zdm.ui.theme.ZdmColors
import com.fengdoudou.zdm.ui.theme.ZdmTheme
import com.fengdoudou.zdm.ui.watch.WatchScreen

private val tabs = setOf("home", "compare", "watch", "mine")

@Composable
fun ZdmApp() {
    val vm: ZdmViewModel = viewModel()
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route.orEmpty().substringBefore("?")
    val showBar = route in tabs
    val hits by vm.hitCount.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val message by vm.message.collectAsStateWithLifecycle()

    LaunchedEffect(message) {
        val text = message ?: return@LaunchedEffect
        snackbar.showSnackbar(text)
        vm.consumeMessage()
    }

    ZdmTheme {
        Scaffold(
            containerColor = ZdmColors.Bg,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(snackbar) },
            bottomBar = {
                if (showBar) {
                    ZdmBar(
                        route = route,
                        hits = hits,
                        onHome = { nav.goTab("home") },
                        onCompare = { nav.goTab("compare") },
                        onWatch = { nav.goTab("watch") },
                        onMine = { nav.goTab("mine") },
                    )
                }
            },
        ) { padding ->
            NavHost(
                navController = nav,
                startDestination = "home",
                modifier = androidx.compose.ui.Modifier.padding(padding),
            ) {
                composable("home") { HomeScreen(vm) { id -> nav.navigate("product/$id") } }
                composable("compare") {
                    CatalogScreen(
                        vm = vm,
                        onOpen = { id -> nav.navigate("product/$id") },
                        onCreate = { nav.navigate("edit") },
                    )
                }
                composable("watch") { WatchScreen(vm) { id -> nav.navigate("product/$id") } }
                composable("mine") {
                    MineScreen(
                        vm = vm,
                        onCalc = { nav.navigate("calc") },
                        onCoupons = { nav.navigate("coupons") },
                        onBundle = { nav.navigate("bundle") },
                    )
                }
                composable(
                    "product/{id}",
                    arguments = listOf(navArgument("id") { type = NavType.LongType }),
                ) { entry ->
                    val id = entry.arguments?.getLong("id") ?: return@composable
                    ProductScreen(
                        id = id,
                        vm = vm,
                        onBack = { nav.popBackStack() },
                        onEdit = { nav.navigate("edit/$id") },
                        onAddQuote = { nav.navigate("quote/$id") },
                        onCoupons = { nav.navigate("coupons/$id") },
                    )
                }
                composable("edit") {
                    EditProductScreen(
                        productId = null,
                        vm = vm,
                        onBack = { nav.popBackStack() },
                        onCreated = { id ->
                            nav.navigate("quote/$id") { popUpTo("edit") { inclusive = true } }
                        },
                    )
                }
                composable(
                    "edit/{id}",
                    arguments = listOf(navArgument("id") { type = NavType.LongType }),
                ) { entry ->
                    val id = entry.arguments?.getLong("id") ?: return@composable
                    EditProductScreen(
                        productId = id,
                        vm = vm,
                        onBack = { nav.popBackStack() },
                        onCreated = {},
                    )
                }
                composable(
                    "quote/{productId}?quoteId={quoteId}",
                    arguments = listOf(
                        navArgument("productId") { type = NavType.LongType },
                        navArgument("quoteId") { type = NavType.LongType; defaultValue = -1L },
                    ),
                ) { entry ->
                    val productId = entry.arguments?.getLong("productId") ?: return@composable
                    val quoteId = entry.arguments?.getLong("quoteId") ?: -1L
                    QuoteScreen(productId, quoteId, vm) { nav.popBackStack() }
                }
                composable("calc") { CalcScreen { nav.popBackStack() } }
                composable("bundle") { BundleScreen(vm) { nav.popBackStack() } }
                composable("coupons") {
                    CouponClipScreen(productId = null, vm = vm, onBack = { nav.popBackStack() })
                }
                composable(
                    "coupons/{id}",
                    arguments = listOf(navArgument("id") { type = NavType.LongType }),
                ) { entry ->
                    val id = entry.arguments?.getLong("id") ?: return@composable
                    CouponClipScreen(productId = id, vm = vm, onBack = { nav.popBackStack() })
                }
            }
        }
    }
}

private fun NavHostController.goTab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
private fun ZdmBar(
    route: String,
    hits: Int,
    onHome: () -> Unit,
    onCompare: () -> Unit,
    onWatch: () -> Unit,
    onMine: () -> Unit,
) {
    NavigationBar(
        containerColor = ZdmColors.Card,
        windowInsets = NavigationBarDefaults.windowInsets,
    ) {
        BarItem("好价", route == "home", Icons.Filled.LocalOffer, Icons.Outlined.LocalOffer, onHome)
        BarItem("比价", route == "compare", Icons.Filled.CompareArrows, Icons.Filled.CompareArrows, onCompare)
        BarItem("关注", route == "watch", Icons.Rounded.Bookmark, Icons.Outlined.BookmarkBorder, onWatch, hits)
        BarItem("我的", route == "mine", Icons.Filled.Person, Icons.Outlined.Person, onMine)
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.BarItem(
    label: String,
    selected: Boolean,
    selectedIcon: ImageVector,
    icon: ImageVector,
    onClick: () -> Unit,
    badge: Int = 0,
) {
    NavigationBarItem(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        icon = {
            BadgedBox(badge = {
                if (badge > 0) Badge { Text(badge.coerceAtMost(99).toString()) }
            }) {
                Icon(if (selected) selectedIcon else icon, contentDescription = label)
            }
        },
        colors = NavigationBarItemDefaults.colors(
            selectedIconColor = ZdmColors.Red,
            selectedTextColor = ZdmColors.Red,
            indicatorColor = ZdmColors.RedSoft,
            unselectedIconColor = ZdmColors.Muted,
            unselectedTextColor = ZdmColors.Muted,
        ),
    )
}
