package com.agon.app.viewmodel

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.agon.app.data.api.WeatherRetrofit
import com.agon.app.data.local.AppDatabase
import com.agon.app.data.local.UserPreferencesRepository
import com.agon.app.data.models.*
import com.agon.app.data.repository.AppRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class AppViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AppRepository()
    private val prefsRepo = UserPreferencesRepository(application)

    // ===== AUTH STATE =====
    var currentUser by mutableStateOf<User?>(null)
        private set
    var isLoggedIn by mutableStateOf(false)
        private set
    var authToken by mutableStateOf("")
        private set
    var isAuthLoading by mutableStateOf(false)
        private set
    var authError by mutableStateOf("")
        private set

    // ===== PRODUCTS — backed by AppDatabase (persistent) =====
    var products by mutableStateOf<List<Product>>(emptyList())
        private set
    var featuredProducts by mutableStateOf<List<Product>>(emptyList())
        private set
    var isProductsLoading by mutableStateOf(false)
        private set
    var selectedProduct by mutableStateOf<Product?>(null)
        private set
    var selectedCategory by mutableStateOf<ProductCategory?>(null)
        private set
    var searchQuery by mutableStateOf("")

    // ===== CART STATE =====
    val cartItems = mutableStateListOf<CartItem>()
    val cartTotal: Double get() = cartItems.sumOf { it.totalPrice }
    val cartCount: Int get() = cartItems.size
    val deliveryFee: Double get() = if (cartTotal > 500) 0.0 else 20.0
    val platformFee: Double get() = (cartTotal * 0.02).coerceAtMost(50.0)
    val grandTotal: Double get() = cartTotal + deliveryFee + platformFee

    // ===== ORDERS — backed by AppDatabase (persistent) =====
    var orders by mutableStateOf<List<Order>>(emptyList())
        private set
    var isOrdersLoading by mutableStateOf(false)
        private set
    var orderPlacedSuccess by mutableStateOf(false)
        private set

    // ===== DELIVERY STATE =====
    var deliveryTasks by mutableStateOf<List<DeliveryTask>>(emptyList())
        private set
    var activeDelivery by mutableStateOf<DeliveryTask?>(null)
        private set
    var volunteerLat by mutableStateOf(0.0)
        private set
    var volunteerLon by mutableStateOf(0.0)
        private set
    var volunteerSimRunning by mutableStateOf(false)
        private set

    // ===== MARKET STATS =====
    var marketStats by mutableStateOf(MarketStats())
        private set

    // ===== WEATHER =====
    var weatherData by mutableStateOf<WeatherData?>(null)
        private set
    var isWeatherLoading by mutableStateOf(false)
        private set
    // Persisted city — survives logout/login
    var weatherCity by mutableStateOf("")
        private set
    var weatherUseGps by mutableStateOf(false)
        private set

    // ===== NOTIFICATIONS =====
    val notifications = mutableStateListOf<AppNotification>()
    var unreadCount by mutableStateOf(0)
        private set

    // ===== UI STATE =====
    var snackbarMessage by mutableStateOf("")
        private set
    var isAddProductDialogOpen by mutableStateOf(false)
        private set

    // ===== DARK MODE =====
    var isDarkMode by mutableStateOf(false)
        private set

    // ===== PERSISTED PROFILE DATA =====
    var savedName by mutableStateOf("")
        private set
    var savedPhone by mutableStateOf("")
        private set
    var savedAddress by mutableStateOf("")
        private set
    var savedUpiId by mutableStateOf("")
        private set
    var savedCardLast4 by mutableStateOf("")
        private set
    var savedCardName by mutableStateOf("")
        private set

    init {
        loadInitialData()
        observePreferences()
    }

    private fun observePreferences() {
        viewModelScope.launch { prefsRepo.darkModeFlow.collectLatest { isDarkMode = it } }
        viewModelScope.launch { prefsRepo.userNameFlow.collectLatest { savedName = it } }
        viewModelScope.launch { prefsRepo.userPhoneFlow.collectLatest { savedPhone = it } }
        viewModelScope.launch { prefsRepo.userAddressFlow.collectLatest { savedAddress = it } }
        viewModelScope.launch { prefsRepo.paymentUpiFlow.collectLatest { savedUpiId = it } }
        viewModelScope.launch { prefsRepo.paymentCardLast4Flow.collectLatest { savedCardLast4 = it } }
        viewModelScope.launch { prefsRepo.paymentCardNameFlow.collectLatest { savedCardName = it } }
        // Weather city — persisted, never reset on logout
        viewModelScope.launch { prefsRepo.weatherCityFlow.collectLatest { weatherCity = it } }
        viewModelScope.launch { prefsRepo.weatherUseGpsFlow.collectLatest { weatherUseGps = it } }
        // Restore last cached weather immediately so screen isn't blank
        viewModelScope.launch {
            prefsRepo.lastWeatherCityFlow.collectLatest { city ->
                if (city.isNotBlank() && weatherData == null) {
                    val temp = prefsRepo.lastWeatherTempFlow.let { flow ->
                        var t = 0f
                        val job = viewModelScope.launch { flow.collectLatest { t = it } }
                        delay(50); job.cancel(); t
                    }
                    val desc = prefsRepo.lastWeatherDescFlow.let { flow ->
                        var d = ""
                        val job = viewModelScope.launch { flow.collectLatest { d = it } }
                        delay(50); job.cancel(); d
                    }
                    if (temp > 0f) {
                        weatherData = WeatherData(temp.toDouble(), desc, 0, 0.0, "", city)
                    }
                }
            }
        }
    }

    private fun loadInitialData() {
        // Init AppDatabase with mock data (only on first run)
        AppDatabase.initProducts(repository.getMockProducts())
        AppDatabase.initOrders(repository.getMockOrders())
        AppDatabase.initDeliveryTasks(repository.getMockDeliveryTasks())
        refreshProducts()
        refreshDeliveryTasks()
        loadMarketStats()
        loadNotifications()
    }

    // Refresh products from AppDatabase (shared across all users)
    private fun refreshProducts() {
        products = AppDatabase.products
        featuredProducts = products.filter { it.isFeatured }
    }

    // ===== AUTH ACTIONS =====
    fun login(email: String, password: String, role: UserRole? = null) {
        viewModelScope.launch {
            isAuthLoading = true
            authError = ""
            repository.login(email.trim(), password, role).fold(
                onSuccess = { response ->
                    authToken = response.token
                    val displayName = savedName.ifBlank { response.user.name }
                    currentUser = response.user.copy(name = displayName)
                    isLoggedIn = true
                    // Load this user's orders from persistent DB
                    loadOrdersForUser(response.user.id)
                    if (response.user.role == UserRole.VOLUNTEER) {
                        refreshDeliveryTasks()
                    }
                    // Re-fetch weather with persisted city (not reset)
                    restoreWeather()
                },
                onFailure = { authError = it.message ?: "Login failed" }
            )
            isAuthLoading = false
        }
    }

    fun register(name: String, email: String, password: String, phone: String, role: UserRole) {
        viewModelScope.launch {
            isAuthLoading = true
            authError = ""
            repository.register(name.trim(), email.trim(), password, phone.trim(), role).fold(
                onSuccess = { response ->
                    authToken = response.token
                    currentUser = response.user
                    isLoggedIn = true
                    prefsRepo.savePersonalInfo(response.user.name, response.user.phone)
                    showSnackbar("Welcome to FarmDirect, ${response.user.name}!")
                    restoreWeather()
                },
                onFailure = { authError = it.message ?: "Registration failed" }
            )
            isAuthLoading = false
        }
    }

    fun logout() {
        currentUser = null
        isLoggedIn = false
        authToken = ""
        cartItems.clear()
        orders = emptyList()
        showSnackbar("Logged out successfully")
        // NOTE: weatherCity, weatherData are NOT cleared — they persist
    }

    fun clearAuthError() { authError = "" }

    // ===== WEATHER — persisted city never resets =====
    private fun restoreWeather() {
        viewModelScope.launch {
            when {
                weatherUseGps -> { /* GPS mode: caller triggers fetchWeatherByCoords */ }
                weatherCity.isNotBlank() -> fetchWeatherByCity(weatherCity)
                else -> fetchWeatherByCity("Mumbai")
            }
        }
    }

    fun fetchWeatherByCity(city: String, saveAsPreferred: Boolean = false) {
        viewModelScope.launch {
            isWeatherLoading = true
            if (saveAsPreferred) {
                prefsRepo.saveWeatherCity(city, useGps = false)
            }
            try {
                val resp = WeatherRetrofit.service.getWeatherByCity(city)
                val desc = resp.weather.firstOrNull()?.description?.replaceFirstChar { it.uppercase() } ?: ""
                weatherData = WeatherData(resp.main.temp, desc, resp.main.humidity, resp.wind.speed,
                    resp.weather.firstOrNull()?.icon ?: "", resp.city)
                prefsRepo.saveWeatherCache(resp.city, resp.main.temp.toFloat(), desc)
            } catch (e: Exception) {
                if (weatherData == null)
                    weatherData = WeatherData(28.5, "Partly Cloudy", 72, 12.5, "02d", city)
            }
            isWeatherLoading = false
        }
    }

    fun fetchWeatherByCoords(lat: Double, lon: Double) {
        viewModelScope.launch {
            isWeatherLoading = true
            prefsRepo.saveWeatherCity("", useGps = true)
            try {
                val resp = WeatherRetrofit.service.getWeatherByCoords(lat, lon)
                val desc = resp.weather.firstOrNull()?.description?.replaceFirstChar { it.uppercase() } ?: ""
                weatherData = WeatherData(resp.main.temp, desc, resp.main.humidity, resp.wind.speed,
                    resp.weather.firstOrNull()?.icon ?: "", resp.city)
                prefsRepo.saveWeatherCache(resp.city, resp.main.temp.toFloat(), desc)
            } catch (e: Exception) {
                if (weatherData == null)
                    weatherData = WeatherData(28.5, "Partly Cloudy", 72, 12.5, "02d", "Your Location")
            }
            isWeatherLoading = false
        }
    }

    // ===== PRODUCT ACTIONS — write to AppDatabase =====
    fun loadProducts() {
        viewModelScope.launch {
            isProductsLoading = true
            refreshProducts()
            isProductsLoading = false
        }
    }

    fun selectProduct(product: Product) { selectedProduct = product }
    fun clearSelectedProduct() { selectedProduct = null }
    fun setCategory(category: ProductCategory?) { selectedCategory = category }
    fun updateSearchQuery(query: String) { searchQuery = query }

    fun getFilteredProducts(): List<Product> {
        var filtered = products
        if (selectedCategory != null) filtered = filtered.filter { it.category == selectedCategory }
        if (searchQuery.isNotBlank()) {
            val q = searchQuery.lowercase().trim()
            filtered = filtered.filter {
                it.name.lowercase().contains(q) || it.farmerName.lowercase().contains(q) ||
                it.description.lowercase().contains(q) || it.tags.any { t -> t.lowercase().contains(q) }
            }
        }
        return filtered
    }

    fun addProduct(product: Product) {
        viewModelScope.launch {
            repository.addProduct(product).fold(
                onSuccess = { saved ->
                    AppDatabase.addProduct(saved)   // persist in shared DB
                    refreshProducts()               // all users now see it
                    showSnackbar("'${saved.name}' listed! Visible to all customers.")
                    isAddProductDialogOpen = false
                },
                onFailure = { showSnackbar("Failed to add product: ${it.message}") }
            )
        }
    }

    // ===== CART ACTIONS =====
    fun addToCart(product: Product, quantity: Double = 1.0) {
        val existing = cartItems.indexOfFirst { it.product.id == product.id }
        if (existing >= 0) {
            val item = cartItems[existing]
            cartItems[existing] = item.copy(quantity = item.quantity + quantity)
        } else {
            cartItems.add(CartItem(product, quantity))
        }
        showSnackbar("${product.name} added to cart")
    }

    fun removeFromCart(productId: String) { cartItems.removeAll { it.product.id == productId } }

    fun updateCartQuantity(productId: String, quantity: Double) {
        val idx = cartItems.indexOfFirst { it.product.id == productId }
        if (idx >= 0) {
            if (quantity <= 0) cartItems.removeAt(idx)
            else cartItems[idx] = cartItems[idx].copy(quantity = quantity)
        }
    }

    fun clearCart() { cartItems.clear() }

    // ===== ORDER ACTIONS — write to AppDatabase =====
    fun loadOrdersForUser(userId: String) {
        viewModelScope.launch {
            isOrdersLoading = true
            // Show all orders from DB for this consumer; farmers see their orders too
            orders = when (currentUser?.role) {
                UserRole.FARMER -> AppDatabase.getOrdersByFarmer(userId)
                    .ifEmpty { AppDatabase.getAllOrders() }
                UserRole.VOLUNTEER -> AppDatabase.getAllOrders()
                else -> AppDatabase.getOrdersByConsumer(userId)
                    .ifEmpty { AppDatabase.getAllOrders().take(3) } // demo seed
            }
            isOrdersLoading = false
        }
    }

    fun placeOrder(address: String, paymentMethod: String,
                   consumerLat: Double = 0.0, consumerLon: Double = 0.0) {
        val user = currentUser ?: return
        viewModelScope.launch {
            isOrdersLoading = true
            val order = Order(
                consumerId = user.id,
                consumerName = user.name,
                farmerId = cartItems.firstOrNull()?.product?.farmerId ?: "",
                farmerName = cartItems.firstOrNull()?.product?.farmerName ?: "",
                items = cartItems.map {
                    OrderItem(it.product.id, it.product.name, it.quantity, it.product.unit,
                        it.product.price, it.totalPrice, it.product.images.firstOrNull() ?: "")
                },
                totalAmount = cartTotal, deliveryFee = deliveryFee, platformFee = platformFee,
                farmerEarnings = cartTotal * 0.85, deliveryAddress = address,
                paymentMethod = paymentMethod,
                orderDate = java.text.SimpleDateFormat("dd MMM yyyy", java.util.Locale.getDefault()).format(java.util.Date())
            )
            repository.placeOrder(order).fold(
                onSuccess = { placed ->
                    AppDatabase.addOrder(placed)         // persist for all users
                    orders = listOf(placed) + orders
                    clearCart()
                    orderPlacedSuccess = true
                    showSnackbar("Order placed! ID: ${placed.id}")
                    addNotification(AppNotification(System.currentTimeMillis().toString(),
                        "Order Confirmed!", "Your order ${placed.id} has been confirmed.",
                        "SUCCESS", "Just now"))
                    createDeliveryTaskForOrder(placed, consumerLat, consumerLon)
                },
                onFailure = { showSnackbar("Order failed: ${it.message}") }
            )
            isOrdersLoading = false
        }
    }

    fun resetOrderSuccess() { orderPlacedSuccess = false }

    // ===== DELIVERY ACTIONS =====
    private fun refreshDeliveryTasks() {
        deliveryTasks = AppDatabase.getAvailableTasks()
    }

    fun acceptDelivery(task: DeliveryTask) {
        val accepted = task.copy(status = DeliveryStatus.ACCEPTED)
        activeDelivery = accepted
        AppDatabase.removeDeliveryTask(task.id)
        refreshDeliveryTasks()
        volunteerLat = task.pickupLatitude
        volunteerLon = task.pickupLongitude
        showSnackbar("Delivery accepted! Earn ₹${task.earnings.toInt()}")
        startVolunteerSimulation(task)
    }

    private fun startVolunteerSimulation(task: DeliveryTask) {
        if (volunteerSimRunning) return
        volunteerSimRunning = true
        viewModelScope.launch {
            val steps = 20
            val dLat = (task.deliveryLatitude - task.pickupLatitude) / steps
            val dLon = (task.deliveryLongitude - task.pickupLongitude) / steps
            repeat(steps) { i ->
                delay(3000L)
                volunteerLat = task.pickupLatitude + dLat * (i + 1)
                volunteerLon = task.pickupLongitude + dLon * (i + 1)
            }
            volunteerSimRunning = false
        }
    }

    fun updateDeliveryStatus(status: DeliveryStatus) {
        activeDelivery = activeDelivery?.copy(status = status)
        if (status == DeliveryStatus.DELIVERED) {
            showSnackbar("Delivery completed! Earnings credited.")
            activeDelivery = null
            volunteerSimRunning = false
        }
    }

    private fun createDeliveryTaskForOrder(order: Order, consumerLat: Double, consumerLon: Double) {
        val task = DeliveryTask(
            id = "dt_${System.currentTimeMillis()}",
            orderId = order.id,
            pickupAddress = "${order.farmerName}'s Farm",
            pickupLatitude = 20.0112, pickupLongitude = 73.7910,
            deliveryAddress = order.deliveryAddress,
            deliveryLatitude = if (consumerLat != 0.0) consumerLat else 20.0050,
            deliveryLongitude = if (consumerLon != 0.0) consumerLon else 73.7850,
            status = DeliveryStatus.AVAILABLE,
            earnings = (order.deliveryFee * 0.8).coerceAtLeast(30.0),
            distance = 3.5, estimatedTime = "25 min",
            consumerName = order.consumerName,
            consumerPhone = currentUser?.phone ?: "",
            farmerName = order.farmerName,
            consumerLatitude = if (consumerLat != 0.0) consumerLat else 20.0050,
            consumerLongitude = if (consumerLon != 0.0) consumerLon else 73.7850,
            items = order.items
        )
        AppDatabase.addDeliveryTask(task)
        refreshDeliveryTasks()
    }

    // ===== MARKET STATS =====
    private fun loadMarketStats() { marketStats = repository.getMarketStats() }

    // ===== OTP ACTIONS =====
    fun sendOtp(phone: String, onResult: (String) -> Unit) {
        viewModelScope.launch {
            repository.sendOtp(phone).fold(
                onSuccess = { otp -> onResult(otp) },
                onFailure = { showSnackbar(it.message ?: "Failed to send OTP") }
            )
        }
    }

    fun verifyOtp(phone: String, otp: String, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            repository.verifyOtp(phone, otp).fold(
                onSuccess = { onResult(true, "") },
                onFailure = { onResult(false, it.message ?: "Verification failed") }
            )
        }
    }

    // ===== DARK MODE =====
    fun toggleDarkMode(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.saveDarkMode(enabled) }
    }

    // ===== SAVE PERSONAL INFO =====
    fun savePersonalInfo(name: String, phone: String) {
        viewModelScope.launch {
            prefsRepo.savePersonalInfo(name, phone)
            currentUser = currentUser?.copy(
                name = name.trim().ifBlank { currentUser?.name ?: "" },
                phone = phone.trim().ifBlank { currentUser?.phone ?: "" }
            )
            showSnackbar("Personal info saved successfully!")
        }
    }

    fun saveAddress(address: String) {
        viewModelScope.launch {
            prefsRepo.saveAddress(address)
            currentUser = currentUser?.copy(address = address.trim())
            showSnackbar("Address saved successfully!")
        }
    }

    fun savePaymentInfo(upiId: String, cardLast4: String, cardName: String) {
        viewModelScope.launch {
            prefsRepo.savePaymentInfo(upiId, cardLast4, cardName)
            showSnackbar("Payment info saved successfully!")
        }
    }

    fun changePassword(currentPassword: String, newPassword: String): Boolean {
        if (newPassword.length < 8) { showSnackbar("New password must be at least 8 characters"); return false }
        viewModelScope.launch { prefsRepo.savePasswordHash(newPassword); showSnackbar("Password changed!") }
        return true
    }

    // ===== NOTIFICATIONS =====
    private fun loadNotifications() {
        if (notifications.isEmpty()) {
            notifications.addAll(listOf(
                AppNotification("n1", "Welcome to FarmDirect!",
                    "Fresh produce directly from farmers at 35% savings.", "INFO", "2 hours ago"),
                AppNotification("n2", "New Seasonal Produce",
                    "Alphonso mangoes are now available from Ratnagiri farms.", "PRODUCT", "5 hours ago"),
                AppNotification("n3", "Order Delivered",
                    "Your order #ord001 has been delivered successfully.", "ORDER", "Yesterday")
            ))
            unreadCount = notifications.count { !it.isRead }
        }
    }

    fun addNotification(notification: AppNotification) {
        notifications.add(0, notification)
        unreadCount = notifications.count { !it.isRead }
    }

    fun markAllRead() {
        val updated = notifications.map { it.copy(isRead = true) }
        notifications.clear(); notifications.addAll(updated); unreadCount = 0
    }

    // ===== UI HELPERS =====
    fun showSnackbar(message: String) { snackbarMessage = message }
    fun clearSnackbar() { snackbarMessage = "" }
    fun openAddProductDialog() { isAddProductDialogOpen = true }
    fun closeAddProductDialog() { isAddProductDialogOpen = false }

    fun getFarmerStats(): Map<String, Any> {
        val uid = currentUser?.id ?: ""
        val myProducts = AppDatabase.getProductsByFarmer(uid)
        val myOrders = AppDatabase.getOrdersByFarmer(uid)
        return mapOf(
            "totalProducts" to myProducts.size,
            "totalOrders" to myOrders.size,
            "totalEarnings" to myOrders.sumOf { it.farmerEarnings },
            "pendingOrders" to myOrders.count {
                it.status == OrderStatus.PENDING || it.status == OrderStatus.CONFIRMED },
            "avgRating" to (myProducts.map { it.rating }.average().takeIf { !it.isNaN() } ?: 0.0)
        )
    }
}
