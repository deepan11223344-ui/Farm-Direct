package com.agon.app.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.location.LocationManager
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import coil3.compose.AsyncImage
import com.agon.app.R
import com.agon.app.data.models.*
import com.agon.app.viewmodel.AppViewModel

@SuppressLint("MissingPermission")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: AppViewModel,
    onProductClick: (Product) -> Unit,
    onNavigateToMarket: () -> Unit
) {
    val featuredProducts = viewModel.featuredProducts
    val products = viewModel.products
    val marketStats = viewModel.marketStats
    val weather = viewModel.weatherData
    val user = viewModel.currentUser
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current

    // City search state
    var cityInput by remember { mutableStateOf("") }
    var showCityInput by remember { mutableStateOf(false) }

    // GPS location launcher
    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            // Get last known location and fetch weather
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
            val provider = when {
                lm.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
                lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
                else -> null
            }
            val loc = provider?.let { lm.getLastKnownLocation(it) }
            if (loc != null) {
                viewModel.fetchWeatherByCoords(loc.latitude, loc.longitude)
            } else {
                viewModel.fetchWeatherByCity("Mumbai") // fallback
            }
        }
    }

    // Auto-fetch weather on first load using GPS if permission already granted
    LaunchedEffect(Unit) {
        val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (hasFine || hasCoarse) {
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
            val provider = when {
                lm.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
                lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
                else -> null
            }
            val loc = provider?.let { lm.getLastKnownLocation(it) }
            if (loc != null) {
                viewModel.fetchWeatherByCoords(loc.latitude, loc.longitude)
            } else {
                viewModel.fetchWeatherByCity("Mumbai")
            }
        } else {
            // No permission yet — fetch default city
            viewModel.fetchWeatherByCity("Mumbai")
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        // === HERO BANNER ===
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
            ) {
                Image(
                    painter = painterResource(R.drawable.farm_hero),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0x66000000), Color(0xCC0D3D1A))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp)
                ) {
                    Text(
                        text = if (user != null) "Hello, ${user.name.split(" ").first()}! 👋"
                               else "Welcome to FarmDirect! 🌾",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Farm fresh produce, 35% cheaper than markets",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFB8E6B8)
                    )
                }
                // Weather widget — tappable to change city
                Column(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    Card(
                        onClick = { showCityInput = !showCityInput },
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xAA000000))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (viewModel.isWeatherLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(12.dp),
                                    strokeWidth = 1.5.dp,
                                    color = Color.White
                                )
                            } else {
                                Icon(Icons.Default.WbSunny, null,
                                    tint = Color(0xFFFFD54F), modifier = Modifier.size(14.dp))
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            if (weather != null) {
                                Text(
                                    "${weather.temperature.toInt()}°C · ${weather.city}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White
                                )
                            } else {
                                Text("Tap for weather",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White)
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(Icons.Default.Edit, null,
                                tint = Color.White.copy(alpha = 0.7f),
                                modifier = Modifier.size(10.dp))
                        }
                    }
                    // GPS button
                    Spacer(modifier = Modifier.height(4.dp))
                    Card(
                        onClick = {
                            val hasPerm = ContextCompat.checkSelfPermission(
                                context, Manifest.permission.ACCESS_FINE_LOCATION
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasPerm) {
                                val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
                                val provider = when {
                                    lm.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
                                    lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
                                    else -> null
                                }
                                val loc = provider?.let { lm.getLastKnownLocation(it) }
                                if (loc != null) viewModel.fetchWeatherByCoords(loc.latitude, loc.longitude)
                                else viewModel.fetchWeatherByCity("Mumbai")
                            } else {
                                locationLauncher.launch(arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                ))
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xAA000000))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.MyLocation, null,
                                tint = Color(0xFF80DEEA), modifier = Modifier.size(12.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("Use GPS",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White)
                        }
                    }
                    // City input field (shown when tapped)
                    AnimatedVisibility(visible = showCityInput) {
                        Card(
                            shape = RoundedCornerShape(10.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xDD000000)),
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = cityInput,
                                    onValueChange = { cityInput = it },
                                    placeholder = { Text("Enter city",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.6f)) },
                                    singleLine = true,
                                    modifier = Modifier.width(120.dp),
                                    textStyle = MaterialTheme.typography.labelSmall.copy(color = Color.White),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = Color.White.copy(alpha = 0.6f),
                                        unfocusedBorderColor = Color.White.copy(alpha = 0.3f),
                                        cursorColor = Color.White
                                    ),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                    keyboardActions = KeyboardActions(onSearch = {
                                        if (cityInput.isNotBlank()) {
                                            // saveAsPreferred=true so city is persisted across logout/login
                                            viewModel.fetchWeatherByCity(cityInput.trim(), saveAsPreferred = true)
                                            showCityInput = false
                                            cityInput = ""
                                            focusManager.clearFocus()
                                        }
                                    })
                                )
                                IconButton(
                                    onClick = {
                                        if (cityInput.isNotBlank()) {
                                            viewModel.fetchWeatherByCity(cityInput.trim(), saveAsPreferred = true)
                                            showCityInput = false
                                            cityInput = ""
                                            focusManager.clearFocus()
                                        }
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Default.Search, null,
                                        tint = Color.White, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // === IMPACT STATS ===
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    ImpactCard(
                        icon = Icons.Default.Agriculture,
                        value = "${marketStats.totalFarmers.formatNumber()}+",
                        label = "Farmers",
                        color = Color(0xFF2E9E45)
                    )
                }
                item {
                    ImpactCard(
                        icon = Icons.Default.People,
                        value = "${marketStats.totalConsumers.formatNumber()}+",
                        label = "Consumers",
                        color = Color(0xFF1B5CD4)
                    )
                }
                item {
                    ImpactCard(
                        icon = Icons.Default.ShoppingBag,
                        value = "${marketStats.totalOrders.formatNumber()}+",
                        label = "Orders",
                        color = Color(0xFFE67E22)
                    )
                }
                item {
                    ImpactCard(
                        icon = Icons.Default.TrendingDown,
                        value = "${marketStats.avgSavingsPercent}%",
                        label = "Avg Savings",
                        color = Color(0xFFE53935)
                    )
                }
            }
        }

        // === HOW IT WORKS ===
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                SectionHeader(title = "How FarmDirect Works", subtitle = "Simple, transparent, fair")
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    HowItWorksCard(
                        step = "1",
                        icon = Icons.Default.Grass,
                        title = "Farmer Lists",
                        desc = "Farmers list fresh produce directly",
                        color = Color(0xFF2E9E45),
                        modifier = Modifier.weight(1f)
                    )
                    HowItWorksCard(
                        step = "2",
                        icon = Icons.Default.ShoppingCart,
                        title = "You Order",
                        desc = "Browse & order at fair prices",
                        color = Color(0xFF1B5CD4),
                        modifier = Modifier.weight(1f)
                    )
                    HowItWorksCard(
                        step = "3",
                        icon = Icons.Default.DirectionsBike,
                        title = "Volunteer Delivers",
                        desc = "Local volunteers deliver fresh",
                        color = Color(0xFFE67E22),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // === FEATURED PRODUCTS ===
        item {
            Column(modifier = Modifier.padding(top = 16.dp)) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionHeader(title = "Featured Produce", subtitle = "Hand-picked by our team",
                        modifier = Modifier.weight(1f))
                    TextButton(onClick = onNavigateToMarket) {
                        Text("See All")
                        Icon(Icons.Default.ArrowForward, null, modifier = Modifier.size(16.dp))
                    }
                }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(featuredProducts.ifEmpty { products.take(4) }, key = { it.id }) { product ->
                        FeaturedProductCard(product, viewModel, onProductClick)
                    }
                }
            }
        }

        // === SAVINGS BANNER ===
        item {
            Card(
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Save up to 35% on groceries!",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            "No middlemen. Farmers earn more. You pay less.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = onNavigateToMarket,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary
                            ),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Text("Shop Now", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    Icon(
                        Icons.Default.LocalOffer,
                        null,
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                    )
                }
            }
        }

        // === ALL CATEGORIES ===
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                SectionHeader(title = "Browse Categories", subtitle = "Find what you need")
                Spacer(modifier = Modifier.height(12.dp))
                val categories = listOf(
                    Triple(Icons.Default.LocalFlorist, "Vegetables", ProductCategory.VEGETABLES),
                    Triple(Icons.Default.FoodBank, "Fruits", ProductCategory.FRUITS),
                    Triple(Icons.Default.Grass, "Grains", ProductCategory.GRAINS),
                    Triple(Icons.Default.Water, "Dairy", ProductCategory.DAIRY),
                    Triple(Icons.Default.Spa, "Spices", ProductCategory.SPICES),
                    Triple(Icons.Default.EmojiNature, "Herbs", ProductCategory.HERBS)
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(categories) { (icon, label, cat) ->
                        CategoryCard(
                            icon = icon,
                            label = label,
                            onClick = {
                                viewModel.setCategory(cat)
                                onNavigateToMarket()
                            }
                        )
                    }
                }
            }
        }

        // === RECENT PRODUCTS ===
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                SectionHeader(title = "All Fresh Produce", subtitle = "Directly from farms")
                Spacer(modifier = Modifier.height(8.dp))
            }
        }

        items(products.take(4), key = { it.id }) { product ->
            Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                ProductListCard(product, viewModel, onProductClick)
            }
        }

        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                OutlinedButton(onClick = onNavigateToMarket) {
                    Text("View All Products")
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(Icons.Default.ArrowForward, null, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
fun ImpactCard(icon: ImageVector, value: String, label: String, color: Color) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.12f)),
        border = BorderStroke(1.dp, color.copy(alpha = 0.3f))
    ) {
        Column(
            modifier = Modifier.padding(12.dp).width(80.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, null, tint = color, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold, color = color)
            Text(label, style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        }
    }
}

@Composable
fun HowItWorksCard(
    step: String, icon: ImageVector, title: String, desc: String, color: Color, modifier: Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(color),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = Color.White, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(title, style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Text(desc, style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center, maxLines = 2)
        }
    }
}

@Composable
fun FeaturedProductCard(product: Product, viewModel: AppViewModel, onClick: (Product) -> Unit) {
    Card(
        onClick = { onClick(product) },
        modifier = Modifier.width(160.dp),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(3.dp)
    ) {
        Box {
            AsyncImage(
                model = product.images.firstOrNull(),
                contentDescription = product.name,
                modifier = Modifier.fillMaxWidth().height(120.dp),
                contentScale = ContentScale.Crop
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .background(Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color(0xCC000000)),
                        startY = 60f
                    ))
            )
            if (product.savingsPercent > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFFE53935))
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                ) {
                    Text("-${product.savingsPercent}%", style = MaterialTheme.typography.labelSmall,
                        color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
        Column(modifier = Modifier.padding(10.dp)) {
            Text(product.name, style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(product.farmerName, style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            Spacer(modifier = Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("\u20b9${product.price.toInt()}/${product.unit}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.weight(1f))
                FilledTonalIconButton(
                    onClick = { viewModel.addToCart(product) },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(Icons.Default.Add, null, modifier = Modifier.size(14.dp))
                }
            }
        }
    }
}

@Composable
fun CategoryCard(icon: ImageVector, label: String, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp).width(70.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp))
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(label, style = MaterialTheme.typography.labelSmall,
                textAlign = TextAlign.Center, maxLines = 1)
        }
    }
}

@Composable
fun SectionHeader(title: String, subtitle: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(subtitle, style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

fun Int.formatNumber(): String = when {
    this >= 1_000_000 -> "${this / 1_000_000}M"
    this >= 1_000 -> "${this / 1_000}K"
    else -> this.toString()
}
