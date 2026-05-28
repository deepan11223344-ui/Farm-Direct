package com.agon.app.data.models

import kotlinx.serialization.Serializable

// ===== USER MODELS =====
@Serializable
data class User(
    val id: String = "",
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val role: UserRole = UserRole.CONSUMER,
    val profileImage: String = "",
    val address: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val rating: Float = 0f,
    val totalTransactions: Int = 0,
    val isVerified: Boolean = false,
    val joinedDate: String = ""
)

@Serializable
enum class UserRole { FARMER, CONSUMER, VOLUNTEER, ADMIN }

// ===== PRODUCT MODELS =====
@Serializable
data class Product(
    val id: String = "",
    val farmerId: String = "",
    val farmerName: String = "",
    val farmerRating: Float = 0f,
    val name: String = "",
    val description: String = "",
    val category: ProductCategory = ProductCategory.VEGETABLES,
    val price: Double = 0.0,
    val originalPrice: Double = 0.0,
    val unit: String = "kg",
    val availableQuantity: Double = 0.0,
    val minimumOrder: Double = 0.5,
    val images: List<String> = emptyList(),
    val isOrganic: Boolean = false,
    val isFeatured: Boolean = false,
    val harvestDate: String = "",
    val expiryDate: String = "",
    val farmLocation: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val tags: List<String> = emptyList(),
    val totalOrders: Int = 0,
    val rating: Float = 0f,
    val reviewCount: Int = 0,
    val isAvailable: Boolean = true,
    val savingsPercent: Int = 0
)

@Serializable
enum class ProductCategory {
    VEGETABLES, FRUITS, GRAINS, DAIRY, HERBS, PULSES, SPICES, FLOWERS, OTHER
}

// ===== ORDER MODELS =====
@Serializable
data class Order(
    val id: String = "",
    val consumerId: String = "",
    val consumerName: String = "",
    val farmerId: String = "",
    val farmerName: String = "",
    val volunteerId: String = "",
    val volunteerName: String = "",
    val items: List<OrderItem> = emptyList(),
    val status: OrderStatus = OrderStatus.PENDING,
    val totalAmount: Double = 0.0,
    val deliveryFee: Double = 0.0,
    val platformFee: Double = 0.0,
    val farmerEarnings: Double = 0.0,
    val deliveryAddress: String = "",
    val deliveryLatitude: Double = 0.0,
    val deliveryLongitude: Double = 0.0,
    val paymentMethod: String = "UPI",
    val paymentStatus: String = "PENDING",
    val paymentId: String = "",
    val orderDate: String = "",
    val estimatedDelivery: String = "",
    val actualDelivery: String = "",
    val notes: String = "",
    val rating: Int = 0,
    val review: String = ""
)

@Serializable
data class OrderItem(
    val productId: String = "",
    val productName: String = "",
    val quantity: Double = 0.0,
    val unit: String = "kg",
    val pricePerUnit: Double = 0.0,
    val totalPrice: Double = 0.0,
    val imageUrl: String = ""
)

@Serializable
enum class OrderStatus {
    PENDING, CONFIRMED, PREPARING, ASSIGNED, PICKED_UP, IN_TRANSIT, DELIVERED, CANCELLED, REFUNDED
}

// ===== CART MODELS =====
@Serializable
data class CartItem(
    val product: Product = Product(),
    val quantity: Double = 1.0
) {
    val totalPrice: Double get() = product.price * quantity
}

// ===== DELIVERY MODELS =====
@Serializable
data class DeliveryTask(
    val id: String = "",
    val orderId: String = "",
    val volunteerId: String = "",
    val pickupAddress: String = "",
    val pickupLatitude: Double = 0.0,
    val pickupLongitude: Double = 0.0,
    val deliveryAddress: String = "",
    val deliveryLatitude: Double = 0.0,
    val deliveryLongitude: Double = 0.0,
    val status: DeliveryStatus = DeliveryStatus.AVAILABLE,
    val earnings: Double = 0.0,
    val distance: Double = 0.0,
    val estimatedTime: String = "",
    val consumerName: String = "",
    val consumerPhone: String = "",
    val farmerName: String = "",
    val consumerLatitude: Double = 0.0,
    val consumerLongitude: Double = 0.0,
    val items: List<OrderItem> = emptyList()
)

@Serializable
enum class DeliveryStatus {
    AVAILABLE, ACCEPTED, PICKED_UP, DELIVERED, CANCELLED
}

// ===== MARKET STATS =====
@Serializable
data class MarketStats(
    val totalFarmers: Int = 0,
    val totalConsumers: Int = 0,
    val totalOrders: Int = 0,
    val avgSavingsPercent: Int = 0,
    val totalVolume: Double = 0.0
)

// ===== WEATHER MODEL =====
@Serializable
data class WeatherData(
    val temperature: Double = 0.0,
    val description: String = "",
    val humidity: Int = 0,
    val windSpeed: Double = 0.0,
    val icon: String = "",
    val city: String = ""
)

// ===== NOTIFICATION =====
@Serializable
data class AppNotification(
    val id: String = "",
    val title: String = "",
    val message: String = "",
    val type: String = "INFO",
    val timestamp: String = "",
    val isRead: Boolean = false
)

// ===== API RESPONSE WRAPPER =====
@Serializable
data class ApiResponse<T>(
    val success: Boolean = false,
    val message: String = "",
    val data: T? = null,
    val error: String = ""
)

// ===== AUTH MODELS =====
@Serializable
data class LoginRequest(
    val email: String,
    val password: String
)

@Serializable
data class RegisterRequest(
    val name: String,
    val email: String,
    val password: String,
    val phone: String,
    val role: String
)

@Serializable
data class AuthResponse(
    val token: String = "",
    val user: User = User()
)
