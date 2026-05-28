package com.agon.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.*
import com.agon.app.data.models.UserRole
import com.agon.app.ui.screens.*
import com.agon.app.ui.theme.AgonAppTheme
import com.agon.app.viewmodel.AppViewModel
import androidx.compose.foundation.isSystemInDarkTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            val viewModel: AppViewModel = viewModel()
            val isDark = viewModel.isDarkMode
            AgonAppTheme(darkTheme = isDark) {
                FarmDirectApp(viewModel = viewModel)
            }
        }
    }
}

sealed class Screen(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector
) {
    object Home : Screen("home", "Home", Icons.Outlined.Home, Icons.Filled.Home)
    object Market : Screen("market", "Market", Icons.Outlined.StoreMallDirectory, Icons.Filled.StoreMallDirectory)
    object Cart : Screen("cart", "Cart", Icons.Outlined.ShoppingCart, Icons.Filled.ShoppingCart)
    object Orders : Screen("orders", "Orders", Icons.Outlined.Receipt, Icons.Filled.Receipt)
    object Profile : Screen("profile", "Profile", Icons.Outlined.Person, Icons.Filled.Person)
    object ProductDetail : Screen("product_detail", "", Icons.Default.Info, Icons.Default.Info)
    object Checkout : Screen("checkout", "", Icons.Default.Payment, Icons.Default.Payment)
    object OrderSuccess : Screen("order_success", "", Icons.Default.CheckCircle, Icons.Default.CheckCircle)
    object FarmerDashboard : Screen("farmer_dashboard", "Farm", Icons.Outlined.Grass, Icons.Filled.Grass)
    object VolunteerHub : Screen("volunteer_hub", "Deliver", Icons.Outlined.DirectionsBike, Icons.Filled.DirectionsBike)
    object Auth : Screen("auth", "", Icons.Default.Login, Icons.Default.Login)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FarmDirectApp(viewModel: AppViewModel = viewModel()) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val currentBackStack by navController.currentBackStackEntryAsState()
    val currentRoute = currentBackStack?.destination?.route

    val snackbarMsg = viewModel.snackbarMessage
    LaunchedEffect(snackbarMsg) {
        if (snackbarMsg.isNotBlank()) {
            snackbarHostState.showSnackbar(snackbarMsg, duration = SnackbarDuration.Short)
            viewModel.clearSnackbar()
        }
    }

    val bottomNavItems = when (viewModel.currentUser?.role) {
        UserRole.FARMER -> listOf(Screen.Home, Screen.FarmerDashboard, Screen.Market, Screen.Orders, Screen.Profile)
        UserRole.VOLUNTEER -> listOf(Screen.Home, Screen.VolunteerHub, Screen.Market, Screen.Orders, Screen.Profile)
        else -> listOf(Screen.Home, Screen.Market, Screen.Cart, Screen.Orders, Screen.Profile)
    }

    val showBottomNav = currentRoute in bottomNavItems.map { it.route }

    Scaffold(
        snackbarHost = {
            SnackbarHost(snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    shape = RoundedCornerShape(12.dp),
                    containerColor = MaterialTheme.colorScheme.inverseSurface,
                    contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                    actionColor = MaterialTheme.colorScheme.inversePrimary
                )
            }
        },
        floatingActionButton = {
            // Chatbot FAB — visible on all screens except auth and chatbot itself
            if (viewModel.isLoggedIn && currentRoute != "chatbot") {
                androidx.compose.animation.AnimatedVisibility(
                    visible = true,
                    enter = androidx.compose.animation.scaleIn(),
                    exit = androidx.compose.animation.scaleOut()
                ) {
                    FloatingActionButton(
                        onClick = { navController.navigate("chatbot") },
                        containerColor = MaterialTheme.colorScheme.tertiary,
                        contentColor = MaterialTheme.colorScheme.onTertiary,
                        shape = CircleShape
                    ) {
                        Icon(Icons.Default.SmartToy, contentDescription = "FarmBot Chat",
                            modifier = Modifier.size(26.dp))
                    }
                }
            }
        },
        bottomBar = {
            AnimatedVisibility(
                visible = showBottomNav && viewModel.isLoggedIn,
                enter = slideInVertically { it },
                exit = slideOutVertically { it }
            ) {
                FarmBottomNav(
                    navController = navController,
                    items = bottomNavItems,
                    currentRoute = currentRoute,
                    cartCount = viewModel.cartCount,
                    notificationCount = viewModel.unreadCount
                )
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = if (viewModel.isLoggedIn) Screen.Home.route else Screen.Auth.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Auth.route) {
                AuthScreen(viewModel = viewModel)
                LaunchedEffect(viewModel.isLoggedIn) {
                    if (viewModel.isLoggedIn) {
                        navController.navigate(Screen.Home.route) {
                            popUpTo(Screen.Auth.route) { inclusive = true }
                        }
                    }
                }
            }

            composable(Screen.Home.route) {
                HomeScreen(
                    viewModel = viewModel,
                    onProductClick = { product ->
                        viewModel.selectProduct(product)
                        navController.navigate(Screen.ProductDetail.route)
                    },
                    onNavigateToMarket = {
                        navController.navigate(Screen.Market.route) {
                            launchSingleTop = true
                        }
                    }
                )
            }

            composable(Screen.Market.route) {
                MarketplaceScreen(
                    viewModel = viewModel,
                    onProductClick = { product ->
                        viewModel.selectProduct(product)
                        navController.navigate(Screen.ProductDetail.route)
                    }
                )
            }

            composable(Screen.ProductDetail.route) {
                val product = viewModel.selectedProduct
                if (product != null) {
                    ProductDetailScreen(
                        product = product,
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }
            }

            composable(Screen.Cart.route) {
                CartScreen(
                    viewModel = viewModel,
                    onCheckout = { navController.navigate(Screen.Checkout.route) }
                )
            }

            composable(Screen.Checkout.route) {
                CheckoutScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onOrderPlaced = {
                        navController.navigate(Screen.OrderSuccess.route) {
                            popUpTo(Screen.Cart.route) { inclusive = true }
                        }
                    }
                )
            }

            composable(Screen.OrderSuccess.route) {
                OrderSuccessScreen(
                    onGoHome = {
                        navController.navigate(Screen.Home.route) {
                            popUpTo(0) { inclusive = true }
                        }
                    },
                    onViewOrders = {
                        navController.navigate(Screen.Orders.route) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                )
            }

            composable(Screen.Orders.route) {
                OrdersScreen(viewModel = viewModel)
            }

            composable(Screen.FarmerDashboard.route) {
                FarmerDashboardScreen(viewModel = viewModel)
            }

            composable(Screen.VolunteerHub.route) {
                VolunteerScreen(viewModel = viewModel)
            }

            composable(Screen.Profile.route) {
                SettingsScreen(viewModel = viewModel)
                LaunchedEffect(viewModel.isLoggedIn) {
                    if (!viewModel.isLoggedIn) {
                        navController.navigate(Screen.Auth.route) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                }
            }

            composable("chatbot") {
                ChatBotScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() }
                )
            }
        }

        LaunchedEffect(viewModel.isLoggedIn) {
            if (!viewModel.isLoggedIn && currentRoute != Screen.Auth.route) {
                navController.navigate(Screen.Auth.route) {
                    popUpTo(0) { inclusive = true }
                }
            }
        }
    }
}

@Composable
fun FarmBottomNav(
    navController: NavHostController,
    items: List<Screen>,
    currentRoute: String?,
    cartCount: Int,
    notificationCount: Int
) {
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp
    ) {
        items.forEach { screen ->
            val selected = currentRoute == screen.route
            NavigationBarItem(
                icon = {
                    BadgedBox(
                        badge = {
                            when {
                                screen is Screen.Cart && cartCount > 0 ->
                                    Badge { Text(cartCount.toString()) }
                                screen is Screen.Profile && notificationCount > 0 ->
                                    Badge { Text(notificationCount.toString()) }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = if (selected) screen.selectedIcon else screen.icon,
                            contentDescription = screen.label
                        )
                    }
                },
                label = {
                    Text(
                        screen.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                    )
                },
                selected = selected,
                onClick = {
                    navController.navigate(screen.route) {
                        popUpTo(Screen.Home.route) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            )
        }
    }
}

@Composable
fun OrderSuccessScreen(onGoHome: () -> Unit, onViewOrders: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(32.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(120.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.CheckCircle,
                    contentDescription = null,
                    modifier = Modifier.size(72.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                "Order Placed! \uD83C\uDF89",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                "Your fresh produce is on its way!\nA local volunteer will pick it up from the farm.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(16.dp))

            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                )
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Grass, null,
                        tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        "85% of your payment goes directly to the farmer. Thank you for supporting local agriculture!",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            Button(
                onClick = onViewOrders,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.Receipt, null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Track My Order")
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedButton(
                onClick = onGoHome,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.Home, null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Back to Home")
            }
        }
    }
}
