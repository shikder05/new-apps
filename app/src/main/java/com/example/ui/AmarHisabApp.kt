package com.example.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.ui.screens.*
import com.example.ui.state.UiFeedback
import com.example.ui.theme.AmarHisabTheme
import com.example.ui.viewmodel.AmarHisabViewModel
import com.example.util.LocaleHelper
import kotlinx.coroutines.launch

object Routes {
    const val DASHBOARD = "dashboard"
    const val PEOPLE = "people"
    const val PERSON_DETAIL = "person/{personId}"
    const val SHOP_BAKI = "shop_baki"
    const val SHOP_DETAIL = "shop/{shopId}"
    const val ACCOUNTS = "accounts"
    const val ACCOUNT_DETAIL = "account/{accountId}"
    const val INCOME_EXPENSE = "income_expense"
    const val REPORTS = "reports"
    const val SETTINGS = "settings"

    fun personDetail(id: Long) = "person/$id"
    fun shopDetail(id: Long) = "shop/$id"
    fun accountDetail(id: Long) = "account/$id"
}

private data class MenuDestination(
    val route: String,
    val labelRes: Int,
    val icon: ImageVector,
    val testTag: String
)

private val MAIN_MENU_ITEMS = listOf(
    MenuDestination(Routes.DASHBOARD, R.string.menu_dashboard, Icons.Outlined.Dashboard, "nav_dashboard"),
    MenuDestination(Routes.PEOPLE, R.string.menu_people, Icons.Outlined.PeopleOutline, "nav_people"),
    MenuDestination(Routes.SHOP_BAKI, R.string.menu_shop_baki, Icons.Outlined.Storefront, "nav_shop_baki"),
    MenuDestination(Routes.ACCOUNTS, R.string.menu_accounts, Icons.Outlined.AccountBalance, "nav_accounts"),
    MenuDestination(Routes.INCOME_EXPENSE, R.string.menu_income_expense, Icons.Outlined.SwapVert, "nav_income_expense"),
    MenuDestination(Routes.REPORTS, R.string.menu_reports, Icons.Outlined.Assessment, "nav_reports"),
    MenuDestination(Routes.SETTINGS, R.string.menu_settings, Icons.Outlined.Settings, "nav_settings")
)

private val BOTTOM_NAV_ITEMS = MAIN_MENU_ITEMS.take(5)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AmarHisabApp(viewModel: AmarHisabViewModel) {
    val state by viewModel.appState.collectAsStateWithLifecycle()
    val baseContext = LocalContext.current
    val lang = state.settings.language

    val localizedContext = remember(lang, baseContext) {
        LocaleHelper.createLocalizedContext(baseContext, lang)
    }

    CompositionLocalProvider(
        LocalContext provides localizedContext,
        LocalConfiguration provides localizedContext.resources.configuration
    ) {
        AmarHisabTheme(
            language = lang,
            darkModeSetting = state.settings.darkMode
        ) {
            if (!state.isInitialized) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    Box(contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            } else if (!state.settings.hasSelectedLanguage) {
                LanguageSelectionScreen(
                    currentLanguage = lang,
                    onPreviewLanguage = { viewModel.selectLanguage(it, markSelected = false) },
                    onContinue = { viewModel.selectLanguage(it, markSelected = true) }
                )
            } else if (!state.isUnlocked) {
                AppLockScreen(
                    language = lang,
                    pinEnabled = state.settings.pinEnabled,
                    biometricEnabled = state.settings.biometricEnabled,
                    onVerifyPin = { viewModel.unlockWithPin(it) },
                    onBiometricSuccess = { viewModel.unlockWithBiometric() }
                )
            } else {
                MainAuthorizedShell(state = state, viewModel = viewModel)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainAuthorizedShell(
    state: com.example.ui.state.MainAppState,
    viewModel: AmarHisabViewModel
) {
    val navController = rememberNavController()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    var pendingIncomeExpenseType by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(viewModel, context) {
        viewModel.feedback.collect { fb ->
            val msg = when (fb) {
                is UiFeedback.Success -> context.getString(fb.messageResId)
                is UiFeedback.Error -> context.getString(fb.messageResId)
            }
            snackbarHostState.showSnackbar(msg)
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: Routes.DASHBOARD

    val isTopLevelRoute = MAIN_MENU_ITEMS.any { it.route == currentRoute }

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val currentTitleRes = MAIN_MENU_ITEMS.firstOrNull { it.route == currentRoute }?.labelRes ?: R.string.app_name

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = isTopLevelRoute,
        drawerContent = {
            ModalDrawerSheet {
                Spacer(modifier = Modifier.height(16.dp))
                Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = stringResource(R.string.app_tagline),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                MAIN_MENU_ITEMS.forEach { item ->
                    NavigationDrawerItem(
                        icon = { Icon(item.icon, contentDescription = null) },
                        label = { Text(stringResource(item.labelRes)) },
                        selected = currentRoute == item.route,
                        onClick = {
                            scope.launch { drawerState.close() }
                            navigateTopLevel(item.route)
                        },
                        modifier = Modifier
                            .padding(NavigationDrawerItemDefaults.ItemPadding)
                            .testTag("drawer_${item.testTag}")
                    )
                }
            }
        }
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Row(modifier = Modifier.fillMaxSize()) {
                if (useRail && isTopLevelRoute) {
                    NavigationRail {
                        Spacer(modifier = Modifier.height(12.dp))
                        MAIN_MENU_ITEMS.forEach { item ->
                            NavigationRailItem(
                                selected = currentRoute == item.route,
                                onClick = { navigateTopLevel(item.route) },
                                icon = { Icon(item.icon, contentDescription = stringResource(item.labelRes)) },
                                label = {
                                    Text(
                                        text = stringResource(item.labelRes),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            )
                        }
                    }
                }

                Scaffold(
                    modifier = Modifier.weight(1f),
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        if (isTopLevelRoute) {
                            TopAppBar(
                                title = {
                                    Text(
                                        text = stringResource(currentTitleRes),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                navigationIcon = {
                                    IconButton(
                                        onClick = { scope.launch { drawerState.open() } },
                                        modifier = Modifier.testTag("open_drawer_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Menu,
                                            contentDescription = stringResource(R.string.open_drawer)
                                        )
                                    }
                                },
                                actions = {
                                    IconButton(
                                        onClick = { navigateTopLevel(Routes.REPORTS) },
                                        modifier = Modifier.testTag("topbar_reports_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Assessment,
                                            contentDescription = stringResource(R.string.menu_reports)
                                        )
                                    }
                                    IconButton(
                                        onClick = { navigateTopLevel(Routes.SETTINGS) },
                                        modifier = Modifier.testTag("topbar_settings_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Settings,
                                            contentDescription = stringResource(R.string.menu_settings)
                                        )
                                    }
                                }
                            )
                        }
                    },
                    bottomBar = {
                        if (!useRail && isTopLevelRoute) {
                            NavigationBar {
                                BOTTOM_NAV_ITEMS.forEach { item ->
                                    NavigationBarItem(
                                        selected = currentRoute == item.route,
                                        onClick = { navigateTopLevel(item.route) },
                                        icon = {
                                            Icon(
                                                imageVector = item.icon,
                                                contentDescription = stringResource(item.labelRes)
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = stringResource(item.labelRes),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        modifier = Modifier.testTag("bottom_${item.testTag}")
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(if (isTopLevelRoute) innerPadding else PaddingValues(0.dp))
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = Routes.DASHBOARD,
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 900.dp)
                                .align(Alignment.TopCenter)
                        ) {
                            composable(Routes.DASHBOARD) {
                                DashboardScreen(
                                    state = state,
                                    onSelectFilter = { preset, s, e -> viewModel.setDashboardFilter(preset, s, e) },
                                    onQuickAddIncome = {
                                        pendingIncomeExpenseType = "INCOME"
                                        navigateTopLevel(Routes.INCOME_EXPENSE)
                                    },
                                    onQuickAddExpense = {
                                        pendingIncomeExpenseType = "EXPENSE"
                                        navigateTopLevel(Routes.INCOME_EXPENSE)
                                    },
                                    onNavigatePeople = { navigateTopLevel(Routes.PEOPLE) },
                                    onNavigateShopBaki = { navigateTopLevel(Routes.SHOP_BAKI) },
                                    onNavigateAccounts = { navigateTopLevel(Routes.ACCOUNTS) },
                                    onNavigateReports = { navigateTopLevel(Routes.REPORTS) }
                                )
                            }

                            composable(Routes.PEOPLE) {
                                PeopleListScreen(
                                    state = state,
                                    onPersonClick = { id -> navController.navigate(Routes.personDetail(id)) },
                                    onSavePerson = { viewModel.savePerson(it) }
                                )
                            }

                            composable(
                                route = Routes.PERSON_DETAIL,
                                arguments = listOf(navArgument("personId") { type = NavType.LongType })
                            ) { entry ->
                                val id = entry.arguments?.getLong("personId") ?: 0L
                                PersonDetailScreen(
                                    personId = id,
                                    state = state,
                                    viewModel = viewModel,
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(Routes.SHOP_BAKI) {
                                ShopListScreen(
                                    state = state,
                                    onShopClick = { id -> navController.navigate(Routes.shopDetail(id)) },
                                    onSaveShop = { viewModel.saveShop(it) }
                                )
                            }

                            composable(
                                route = Routes.SHOP_DETAIL,
                                arguments = listOf(navArgument("shopId") { type = NavType.LongType })
                            ) { entry ->
                                val id = entry.arguments?.getLong("shopId") ?: 0L
                                ShopDetailScreen(
                                    shopId = id,
                                    state = state,
                                    viewModel = viewModel,
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(Routes.ACCOUNTS) {
                                AccountsListScreen(
                                    state = state,
                                    onAccountClick = { id -> navController.navigate(Routes.accountDetail(id)) },
                                    onSaveAccount = { viewModel.saveAccount(it) },
                                    onSaveAccountTx = { viewModel.saveAccountTransaction(it) }
                                )
                            }

                            composable(
                                route = Routes.ACCOUNT_DETAIL,
                                arguments = listOf(navArgument("accountId") { type = NavType.LongType })
                            ) { entry ->
                                val id = entry.arguments?.getLong("accountId") ?: 0L
                                AccountDetailScreen(
                                    accountId = id,
                                    state = state,
                                    viewModel = viewModel,
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(Routes.INCOME_EXPENSE) {
                                IncomeExpenseScreen(
                                    state = state,
                                    initialDialogType = pendingIncomeExpenseType,
                                    onConsumeInitialDialog = { pendingIncomeExpenseType = null },
                                    onSaveTransaction = { viewModel.saveIncomeExpense(it) },
                                    onDeleteTransaction = { viewModel.deleteIncomeExpense(it) },
                                    onAddCustomCategory = { name, type -> viewModel.addCustomCategory(name, type) }
                                )
                            }

                            composable(Routes.REPORTS) {
                                ReportsScreen(
                                    state = state,
                                    onFeedback = { ok, resId ->
                                        if (ok) viewModel.emitSuccess(resId) else viewModel.emitError(resId)
                                    }
                                )
                            }

                            composable(Routes.SETTINGS) {
                                SettingsScreen(
                                    state = state,
                                    viewModel = viewModel
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
