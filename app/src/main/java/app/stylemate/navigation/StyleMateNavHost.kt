package app.stylemate.navigation

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import app.stylemate.presentation.auth.AuthViewModel
import app.stylemate.presentation.common.messageBus
import app.stylemate.presentation.clothing.AddItemViewModel
import app.stylemate.presentation.outfits.OutfitViewModel
import app.stylemate.presentation.stylist.StylistViewModel
import app.stylemate.presentation.wardrobe.WardrobeViewModel
import app.stylemate.presentation.screens.AddItemScreen
import app.stylemate.presentation.screens.AuthScreen
import app.stylemate.presentation.screens.CreateOutfitScreen
import app.stylemate.presentation.screens.HomeScreen
import app.stylemate.presentation.screens.ItemDetailScreen
import app.stylemate.presentation.screens.OutfitDetailScreen
import app.stylemate.presentation.screens.OutfitsScreen
import app.stylemate.presentation.screens.ProfileScreen
import app.stylemate.presentation.screens.StylistScreen
import app.stylemate.presentation.screens.WardrobeScreen
import app.stylemate.presentation.theme.Palette

/**
 * Единственная Activity приложения: навигация Compose по маршрутам из [Routes].
 * Нижняя панель показывается только на пяти основных вкладках.
 */
@Composable
fun StyleMateNavHost(
    authVm: AuthViewModel,
    wardrobeVm: WardrobeViewModel,
    outfitVm: OutfitViewModel,
    stylistVm: StylistViewModel,
    addItemVm: AddItemViewModel
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val messageBus = context.messageBus()

    // MessageBus хранит ссылку на строку, а не текст: собираем строку здесь,
    // где доступен Context. Channel доставляет каждое сообщение ровно один раз.
    LaunchedEffect(messageBus) {
        messageBus.messages.collect { msg ->
            snackbarHostState.showSnackbar(
                context.getString(msg.resId, *msg.args.toTypedArray())
            )
        }
    }

    val wardrobeItems by wardrobeVm.items.collectAsStateWithLifecycle()
    val wardrobeCount = wardrobeItems.size

    // Нижняя панель есть только на пяти вкладках и только после входа.
    val showBottomBar = currentRoute in bottomTabs.map { it.route } && currentRoute != Routes.AUTH

    Scaffold(
        containerColor = Palette.Bg,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = Palette.Surface,
                    tonalElevation = 0.dp
                ) {
                    bottomTabs.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                if (!selected) {
                                    navController.navigate(tab.route) {
                                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            },
                            icon = {
                                Box(Modifier.size(24.dp)) {
                                    Icon(
                                        tab.icon,
                                        contentDescription = stringResource(tab.labelRes),
                                        tint = if (selected) Palette.AccentInk else Palette.InkTertiary
                                    )
                                }
                            },
                            label = {
                                Text(
                                    stringResource(tab.labelRes),
                                    fontSize = 10.sp,
                                    color = if (selected) Palette.AccentInk else Palette.InkTertiary
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                indicatorColor = Palette.AccentSoft
                            )
                        )
                    }
                }
            }
        }
    ) { inner ->
        Box(
            Modifier
                .fillMaxSize()
                .background(Palette.Bg)
                .padding(top = inner.calculateTopPadding(), bottom = inner.calculateBottomPadding())
        ) {
            // Вход проверяется до навигации: если аккаунт запомнен, сразу открывается главная.
            val isLoggedIn = authVm.state.collectAsStateWithLifecycle().value.loggedInAs != null
            NavHost(
                navController = navController,
                startDestination = if (isLoggedIn) Routes.HOME else Routes.AUTH
            ) {
                // ---------- вход и регистрация ----------
                composable(Routes.AUTH) {
                    AuthScreen(
                        vm = authVm,
                        onLoggedIn = {
                            // Экран входа убираем из стека: назад к форме возвращаться незачем.
                            navController.navigate(Routes.HOME) {
                                popUpTo(Routes.AUTH) { inclusive = true }
                                launchSingleTop = true
                            }
                        }
                    )
                }
                composable(Routes.HOME) {
                    HomeScreen(
                        wardrobeVm = wardrobeVm,
                        outfitVm = outfitVm,
                        onOpenWardrobe = { navController.navigate(Routes.WARDROBE) },
                        onOpenOutfits = { navController.navigate(Routes.OUTFITS) },
                        onOpenStylist = { navController.navigate(Routes.STYLIST) },
                        onOpenItem = { id -> navController.navigate(Routes.itemDetail(id)) },
                        onOpenOutfit = { id -> navController.navigate("outfit/$id") }
                    )
                }
                composable(Routes.WARDROBE) {
                    WardrobeScreen(
                        vm = wardrobeVm,
                        onAddItem = { navController.navigate(Routes.addItem()) },
                        onOpenItem = { id -> navController.navigate(Routes.itemDetail(id)) }
                    )
                }
                composable(Routes.OUTFITS) {
                    OutfitsScreen(
                        vm = outfitVm,
                        onCreate = { navController.navigate(Routes.createOutfit()) },
                        onOpenOutfit = { id -> navController.navigate("outfit/$id") }
                    )
                }
                composable(Routes.STYLIST) {
                    StylistScreen(
                        vm = stylistVm,
                        itemCount = wardrobeCount,
                        onOpenWardrobe = { navController.navigate(Routes.WARDROBE) }
                    )
                }
                composable(Routes.PROFILE) {
                    ProfileScreen(
                        wardrobeVm = wardrobeVm,
                        outfitVm = outfitVm,
                        accountLogin = authVm.state.collectAsStateWithLifecycle().value.loggedInAs,
                        onLogout = {
                            authVm.onLogout()
                            navController.navigate(Routes.AUTH) {
                                popUpTo(Routes.HOME) { inclusive = true }
                                launchSingleTop = true
                            }
                        }
                    )
                }

                // ---------- вложенные экраны ----------
                composable(
                    route = Routes.ITEM_DETAIL,
                    arguments = listOf(navArgument("itemId") { type = NavType.LongType })
                ) { entry ->
                    val id = entry.arguments?.getLong("itemId") ?: 0L
                    ItemDetailScreen(
                        vm = wardrobeVm,
                        itemId = id,
                        onBack = { navController.popBackStack() },
                        onEdit = { navController.navigate(Routes.addItem(it)) }
                    )
                }
                composable(
                    route = Routes.ADD_ITEM,
                    arguments = listOf(navArgument("itemId") {
                        type = NavType.LongType
                        defaultValue = -1L
                    })
                ) { entry ->
                    val id = entry.arguments?.getLong("itemId")?.takeIf { it > 0 }
                    AddItemScreen(vm = addItemVm, itemId = id, onBack = { navController.popBackStack() })
                }
                composable(
                    route = Routes.CREATE_OUTFIT,
                    arguments = listOf(navArgument("outfitId") {
                        type = NavType.LongType
                        defaultValue = -1L
                    })
                ) { entry ->
                    val id = entry.arguments?.getLong("outfitId")?.takeIf { it > 0 }
                    CreateOutfitScreen(vm = outfitVm, wardrobeVm = wardrobeVm, outfitId = id, onBack = { navController.popBackStack() })
                }
                composable(
                    route = "outfit/{outfitId}",
                    arguments = listOf(navArgument("outfitId") { type = NavType.LongType })
                ) { entry ->
                    val id = entry.arguments?.getLong("outfitId") ?: 0L
                    OutfitDetailScreen(
                        vm = outfitVm,
                        outfitId = id,
                        onBack = { navController.popBackStack() },
                        onEdit = { navController.navigate(Routes.createOutfit(it)) }
                    )
                }
            }
        }
    }
}
