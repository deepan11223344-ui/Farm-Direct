package com.agon.app.data.repository

import com.agon.app.data.models.*
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.abs

/**
 * In-memory user database — persists for app session.
 * In production: replace with MongoDB / Firebase backend calls.
 * All passwords stored as SHA-256 hashes. Never plain text.
 */
object UserDatabase {
    // email → RegisteredUser (one record per email, supports multiple roles)
    private val users = mutableMapOf<String, RegisteredUser>()

    // OTP store: phone → OtpEntry
    private val otpStore = mutableMapOf<String, OtpEntry>()

    data class RegisteredUser(
        val id: String,
        val name: String,
        val email: String,
        val passwordHash: String,
        val phone: String,
        val roles: MutableSet<UserRole> = mutableSetOf(),   // one email, multiple roles
        val roleProfiles: MutableMap<UserRole, User> = mutableMapOf(),
        val isPhoneVerified: Boolean = false,
        val joinedDate: String = ""
    )

    data class OtpEntry(
        val otp: String,
        val expiresAt: Long,     // System.currentTimeMillis() + 30_000
        val phone: String
    ) {
        val isExpired get() = System.currentTimeMillis() > expiresAt
    }

    fun register(
        name: String, email: String, passwordHash: String,
        phone: String, role: UserRole
    ): Result<RegisteredUser> {
        val existing = users[email.lowercase()]
        return if (existing != null) {
            // Email exists — add this new role to the same account
            if (existing.roles.contains(role)) {
                Result.failure(Exception("You are already registered as a ${role.name.lowercase()} with this email."))
            } else {
                existing.roles.add(role)
                val profile = User(
                    id = existing.id,
                    name = name,
                    email = email,
                    phone = phone,
                    role = role,
                    isVerified = false,
                    joinedDate = existing.joinedDate
                )
                existing.roleProfiles[role] = profile
                Result.success(existing)
            }
        } else {
            val id = "u_${System.currentTimeMillis()}"
            val sdf = SimpleDateFormat("MMM yyyy", Locale.getDefault())
            val newUser = RegisteredUser(
                id = id,
                name = name,
                email = email.lowercase(),
                passwordHash = passwordHash,
                phone = phone,
                roles = mutableSetOf(role),
                joinedDate = sdf.format(Date())
            )
            val profile = User(
                id = id, name = name, email = email,
                phone = phone, role = role,
                isVerified = false, joinedDate = newUser.joinedDate
            )
            newUser.roleProfiles[role] = profile
            users[email.lowercase()] = newUser
            Result.success(newUser)
        }
    }

    fun login(email: String, passwordHash: String, role: UserRole? = null): Result<Pair<RegisteredUser, UserRole>> {
        val user = users[email.lowercase()]
            ?: return Result.failure(Exception("No account found with this email. Please register first."))
        if (user.passwordHash != passwordHash)
            return Result.failure(Exception("Incorrect password. Please try again."))

        // If role specified, check user has that role
        val loginRole = if (role != null) {
            if (!user.roles.contains(role))
                return Result.failure(Exception("You are not registered as a ${role.name.lowercase()} with this email."))
            role
        } else {
            user.roles.first() // default to first role
        }
        return Result.success(Pair(user, loginRole))
    }

    fun getUser(email: String) = users[email.lowercase()]

    fun isRegistered(email: String) = users.containsKey(email.lowercase())

    // ===== OTP Management =====
    fun generateOtp(phone: String): String {
        // Random 6-digit OTP, expires in 30 seconds
        val otp = (100000..999999).random().toString()
        otpStore[phone] = OtpEntry(
            otp = otp,
            expiresAt = System.currentTimeMillis() + 30_000L,
            phone = phone
        )
        return otp
    }

    fun verifyOtp(phone: String, enteredOtp: String): OtpVerifyResult {
        val entry = otpStore[phone]
            ?: return OtpVerifyResult.NOT_FOUND
        if (entry.isExpired) {
            otpStore.remove(phone)
            return OtpVerifyResult.EXPIRED
        }
        if (entry.otp != enteredOtp) return OtpVerifyResult.WRONG
        otpStore.remove(phone)
        return OtpVerifyResult.SUCCESS
    }

    fun getRemainingOtpSeconds(phone: String): Int {
        val entry = otpStore[phone] ?: return 0
        val remaining = ((entry.expiresAt - System.currentTimeMillis()) / 1000).toInt()
        return remaining.coerceAtLeast(0)
    }

    enum class OtpVerifyResult { SUCCESS, EXPIRED, WRONG, NOT_FOUND }
}

fun hashPassword(password: String): String {
    val digest = java.security.MessageDigest.getInstance("SHA-256")
    val hashBytes = digest.digest(password.toByteArray(Charsets.UTF_8))
    return hashBytes.joinToString("") { "%02x".format(it) }
}

class AppRepository {

    // ===== MOCK PRODUCTS =====
    fun getMockProducts(): List<Product> = listOf(
        Product(
            id = "p1", farmerId = "f1", farmerName = "Rajan Kumar", farmerRating = 4.8f,
            name = "Organic Tomatoes",
            description = "Fresh sun-ripened organic tomatoes from our pesticide-free farm. Rich in lycopene and vitamins. Harvested this morning for maximum freshness.",
            category = ProductCategory.VEGETABLES, price = 28.0, originalPrice = 45.0, unit = "kg",
            availableQuantity = 50.0, minimumOrder = 0.5,
            images = listOf("https://images.unsplash.com/photo-1546094096-0df4bcaaa337?w=400"),
            isOrganic = true, isFeatured = true, harvestDate = "Today",
            farmLocation = "Nashik, Maharashtra", latitude = 20.0112, longitude = 73.7910,
            tags = listOf("organic", "fresh", "no-pesticide"), totalOrders = 234,
            rating = 4.7f, reviewCount = 89, savingsPercent = 38
        ),
        Product(
            id = "p2", farmerId = "f2", farmerName = "Priya Devi", farmerRating = 4.9f,
            name = "Alphonso Mangoes",
            description = "Premium Alphonso mangoes, the king of fruits! Naturally ripened, no artificial ripening agents used. Sweet, aromatic and juicy.",
            category = ProductCategory.FRUITS, price = 180.0, originalPrice = 280.0, unit = "dozen",
            availableQuantity = 30.0, minimumOrder = 1.0,
            images = listOf("https://images.unsplash.com/photo-1601493700631-2b16ec4b4716?w=400"),
            isOrganic = true, isFeatured = true, harvestDate = "Yesterday",
            farmLocation = "Ratnagiri, Maharashtra", latitude = 16.9902, longitude = 73.3120,
            tags = listOf("premium", "alphonso", "seasonal"), totalOrders = 567,
            rating = 4.9f, reviewCount = 234, savingsPercent = 36
        ),
        Product(
            id = "p3", farmerId = "f3", farmerName = "Suresh Patel", farmerRating = 4.6f,
            name = "Basmati Rice",
            description = "Long-grain aromatic basmati rice, aged 2 years for perfect texture. Grown in the foothills of Himalayas with pure glacier water.",
            category = ProductCategory.GRAINS, price = 65.0, originalPrice = 100.0, unit = "kg",
            availableQuantity = 200.0, minimumOrder = 2.0,
            images = listOf("https://images.unsplash.com/photo-1536304993881-ff86e0c9b9b7?w=400"),
            isOrganic = false, isFeatured = false, harvestDate = "Last Week",
            farmLocation = "Dehradun, Uttarakhand", latitude = 30.3165, longitude = 78.0322,
            tags = listOf("basmati", "aromatic", "aged"), totalOrders = 890,
            rating = 4.6f, reviewCount = 312, savingsPercent = 35
        ),
        Product(
            id = "p4", farmerId = "f4", farmerName = "Anita Sharma", farmerRating = 4.7f,
            name = "Fresh Spinach",
            description = "Tender baby spinach leaves, rich in iron and vitamins. Grown hydroponically without soil contamination. Perfect for salads and cooking.",
            category = ProductCategory.VEGETABLES, price = 22.0, originalPrice = 35.0, unit = "bunch",
            availableQuantity = 80.0, minimumOrder = 1.0,
            images = listOf("https://images.unsplash.com/photo-1576045057995-568f588f82fb?w=400"),
            isOrganic = true, isFeatured = false, harvestDate = "Today",
            farmLocation = "Pune, Maharashtra", latitude = 18.5204, longitude = 73.8567,
            tags = listOf("leafy", "iron-rich", "hydroponic"), totalOrders = 156,
            rating = 4.5f, reviewCount = 67, savingsPercent = 37
        ),
        Product(
            id = "p5", farmerId = "f5", farmerName = "Mohan Reddy", farmerRating = 4.8f,
            name = "A2 Cow Milk",
            description = "Pure A2 milk from Gir cows, pasture-raised and grass-fed. No hormones, no antibiotics. Rich in beta-casein protein. Delivered fresh daily.",
            category = ProductCategory.DAIRY, price = 70.0, originalPrice = 110.0, unit = "litre",
            availableQuantity = 100.0, minimumOrder = 1.0,
            images = listOf("https://images.unsplash.com/photo-1550583724-b2692b85b150?w=400"),
            isOrganic = true, isFeatured = true, harvestDate = "Today",
            farmLocation = "Anand, Gujarat", latitude = 22.5645, longitude = 72.9289,
            tags = listOf("A2", "gir-cow", "daily-fresh"), totalOrders = 1234,
            rating = 4.8f, reviewCount = 456, savingsPercent = 36
        ),
        Product(
            id = "p6", farmerId = "f6", farmerName = "Kavitha Nair", farmerRating = 4.5f,
            name = "Green Cardamom",
            description = "Premium green cardamom from the spice gardens of Kerala. Hand-picked at perfect ripeness for maximum aroma. Ideal for chai and biryani.",
            category = ProductCategory.SPICES, price = 450.0, originalPrice = 700.0, unit = "100g",
            availableQuantity = 20.0, minimumOrder = 0.1,
            images = listOf("https://images.unsplash.com/photo-1596040033229-a9821ebd058d?w=400"),
            isOrganic = true, isFeatured = false, harvestDate = "3 Days Ago",
            farmLocation = "Munnar, Kerala", latitude = 10.0889, longitude = 77.0595,
            tags = listOf("spice", "aromatic", "premium"), totalOrders = 345,
            rating = 4.9f, reviewCount = 178, savingsPercent = 36
        ),
        Product(
            id = "p7", farmerId = "f1", farmerName = "Rajan Kumar", farmerRating = 4.8f,
            name = "Bell Peppers Mix",
            description = "Colorful mix of red, yellow and green bell peppers. Rich in Vitamin C. Perfect for stir-fries, salads and stuffed peppers.",
            category = ProductCategory.VEGETABLES, price = 55.0, originalPrice = 85.0, unit = "kg",
            availableQuantity = 40.0, minimumOrder = 0.5,
            images = listOf("https://images.unsplash.com/photo-1563565375-f3fdfdbefa83?w=400"),
            isOrganic = false, isFeatured = false, harvestDate = "Today",
            farmLocation = "Nashik, Maharashtra", latitude = 20.0112, longitude = 73.7910,
            tags = listOf("colorful", "vitamin-c", "fresh"), totalOrders = 123,
            rating = 4.4f, reviewCount = 45, savingsPercent = 35
        ),
        Product(
            id = "p8", farmerId = "f7", farmerName = "Deepak Singh", farmerRating = 4.6f,
            name = "Wheat Flour (Atta)",
            description = "Stone-ground whole wheat flour from heritage wheat varieties. No bleaching, no additives. Makes softer rotis with superior nutrition.",
            category = ProductCategory.GRAINS, price = 38.0, originalPrice = 58.0, unit = "kg",
            availableQuantity = 300.0, minimumOrder = 5.0,
            images = listOf("https://images.unsplash.com/photo-1574323347407-f5e1ad6d020b?w=400"),
            isOrganic = false, isFeatured = false, harvestDate = "Last Month",
            farmLocation = "Ludhiana, Punjab", latitude = 30.9010, longitude = 75.8573,
            tags = listOf("whole-wheat", "stone-ground", "heritage"), totalOrders = 678,
            rating = 4.6f, reviewCount = 234, savingsPercent = 34
        )
    )

    fun getMockFarmers(): List<User> = listOf(
        User(id = "f1", name = "Rajan Kumar", email = "rajan@farm.com", phone = "+91-9876543210",
            role = UserRole.FARMER, address = "Nashik, Maharashtra", rating = 4.8f,
            totalTransactions = 234, isVerified = true, joinedDate = "Jan 2023"),
        User(id = "f2", name = "Priya Devi", email = "priya@farm.com", phone = "+91-9876543211",
            role = UserRole.FARMER, address = "Ratnagiri, Maharashtra", rating = 4.9f,
            totalTransactions = 567, isVerified = true, joinedDate = "Mar 2022")
    )

    fun getMockOrders(): List<Order> = listOf(
        Order(
            id = "ord001", consumerId = "c1", consumerName = "Demo User",
            farmerId = "f1", farmerName = "Rajan Kumar",
            volunteerId = "v1", volunteerName = "Rahul Gupta",
            items = listOf(
                OrderItem("p1", "Organic Tomatoes", 2.0, "kg", 28.0, 56.0,
                    "https://images.unsplash.com/photo-1546094096-0df4bcaaa337?w=100"),
                OrderItem("p4", "Fresh Spinach", 2.0, "bunch", 22.0, 44.0,
                    "https://images.unsplash.com/photo-1576045057995-568f588f82fb?w=100")
            ),
            status = OrderStatus.DELIVERED, totalAmount = 100.0, deliveryFee = 15.0,
            platformFee = 5.0, farmerEarnings = 85.0,
            deliveryAddress = "42, Green Park, Mumbai",
            paymentMethod = "UPI", paymentStatus = "PAID", paymentId = "pay_abc123",
            orderDate = "15 Jan 2025", estimatedDelivery = "16 Jan 2025",
            actualDelivery = "16 Jan 2025", rating = 5, review = "Fresh and excellent quality!"
        ),
        Order(
            id = "ord002", consumerId = "c1", consumerName = "Demo User",
            farmerId = "f2", farmerName = "Priya Devi",
            items = listOf(
                OrderItem("p2", "Alphonso Mangoes", 2.0, "dozen", 180.0, 360.0,
                    "https://images.unsplash.com/photo-1601493700631-2b16ec4b4716?w=100")
            ),
            status = OrderStatus.IN_TRANSIT, totalAmount = 360.0, deliveryFee = 20.0,
            platformFee = 10.0, farmerEarnings = 320.0,
            deliveryAddress = "42, Green Park, Mumbai",
            paymentMethod = "Card", paymentStatus = "PAID", paymentId = "pay_def456",
            orderDate = "18 Jan 2025", estimatedDelivery = "19 Jan 2025"
        )
    )

    fun getMockDeliveryTasks(): List<DeliveryTask> = listOf(
        DeliveryTask(
            id = "dt1", orderId = "ord004",
            pickupAddress = "Rajan's Farm, Nashik",
            pickupLatitude = 20.0112, pickupLongitude = 73.7910,
            deliveryAddress = "15, Rose Garden, Nashik",
            deliveryLatitude = 20.0050, deliveryLongitude = 73.7850,
            status = DeliveryStatus.AVAILABLE, earnings = 45.0, distance = 3.2,
            estimatedTime = "25 min", consumerName = "Sneha Joshi",
            consumerPhone = "+91-9876543220", farmerName = "Rajan Kumar",
            consumerLatitude = 20.0050, consumerLongitude = 73.7850,
            items = listOf(OrderItem("p1", "Organic Tomatoes", 3.0, "kg", 28.0, 84.0, ""))
        ),
        DeliveryTask(
            id = "dt2", orderId = "ord005",
            pickupAddress = "Priya's Farm, Ratnagiri",
            pickupLatitude = 16.9902, pickupLongitude = 73.3120,
            deliveryAddress = "8, Sea View, Ratnagiri",
            deliveryLatitude = 16.9850, deliveryLongitude = 73.3080,
            status = DeliveryStatus.AVAILABLE, earnings = 60.0, distance = 5.1,
            estimatedTime = "35 min", consumerName = "Vikram Shah",
            consumerPhone = "+91-9876543221", farmerName = "Priya Devi",
            consumerLatitude = 16.9850, consumerLongitude = 73.3080,
            items = listOf(OrderItem("p2", "Alphonso Mangoes", 2.0, "dozen", 180.0, 360.0, ""))
        )
    )

    fun getMarketStats() = MarketStats(
        totalFarmers = 2847, totalConsumers = 18934,
        totalOrders = 145623, avgSavingsPercent = 35,
        totalVolume = 28456000.0
    )

    // ===== AUTH — uses UserDatabase =====
    suspend fun login(email: String, password: String, role: UserRole? = null): Result<AuthResponse> {
        delay(800)
        if (email.isBlank() || password.isBlank())
            return Result.failure(Exception("Email and password are required"))
        val hash = hashPassword(password)
        return UserDatabase.login(email, hash, role).map { (dbUser, loginRole) ->
            val profile = dbUser.roleProfiles[loginRole] ?: User(
                id = dbUser.id, name = dbUser.name, email = dbUser.email,
                phone = dbUser.phone, role = loginRole,
                isVerified = dbUser.isPhoneVerified, joinedDate = dbUser.joinedDate
            )
            AuthResponse(
                token = "jwt_${UUID.randomUUID().toString().replace("-", "")}",
                user = profile
            )
        }
    }

    suspend fun register(
        name: String, email: String, password: String,
        phone: String, role: UserRole
    ): Result<AuthResponse> {
        delay(800)
        if (name.isBlank() || email.isBlank() || password.isBlank() || phone.isBlank())
            return Result.failure(Exception("All fields are required"))
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches())
            return Result.failure(Exception("Invalid email format"))
        if (password.length < 8)
            return Result.failure(Exception("Password must be at least 8 characters"))
        if (!phone.matches(Regex("^[6-9]\\d{9}$")))
            return Result.failure(Exception("Enter a valid 10-digit Indian mobile number"))

        val hash = hashPassword(password)
        return UserDatabase.register(name.trim(), email.trim(), hash, phone.trim(), role).map { dbUser ->
            val profile = dbUser.roleProfiles[role]!!
            AuthResponse(
                token = "jwt_${UUID.randomUUID().toString().replace("-", "")}",
                user = profile
            )
        }
    }

    // ===== OTP =====
    suspend fun sendOtp(phone: String): Result<String> {
        delay(500)
        if (!phone.matches(Regex("^[6-9]\\d{9}$")))
            return Result.failure(Exception("Enter a valid 10-digit Indian mobile number"))
        val otp = UserDatabase.generateOtp(phone)
        // In production: call SMS gateway API (Twilio, MSG91, etc.) here
        // For demo: return OTP so UI can simulate
        return Result.success(otp)
    }

    suspend fun verifyOtp(phone: String, otp: String): Result<Boolean> {
        delay(300)
        return when (UserDatabase.verifyOtp(phone, otp)) {
            UserDatabase.OtpVerifyResult.SUCCESS -> Result.success(true)
            UserDatabase.OtpVerifyResult.EXPIRED -> Result.failure(Exception("OTP expired. Please request a new one."))
            UserDatabase.OtpVerifyResult.WRONG -> Result.failure(Exception("Incorrect OTP. Please try again."))
            UserDatabase.OtpVerifyResult.NOT_FOUND -> Result.failure(Exception("No OTP sent to this number. Request a new one."))
        }
    }

    suspend fun placeOrder(order: Order): Result<Order> {
        delay(1000)
        return Result.success(
            order.copy(
                id = "ord_${System.currentTimeMillis()}",
                status = OrderStatus.CONFIRMED,
                paymentStatus = "PAID",
                paymentId = "pay_${UUID.randomUUID().toString().take(8)}"
            )
        )
    }

    suspend fun updateOrderStatus(orderId: String, status: OrderStatus): Result<Boolean> {
        delay(500)
        return Result.success(true)
    }

    suspend fun addProduct(product: Product): Result<Product> {
        delay(800)
        return Result.success(product.copy(id = "p_${System.currentTimeMillis()}"))
    }
}
