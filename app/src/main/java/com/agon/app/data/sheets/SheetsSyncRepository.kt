package com.agon.app.data.sheets

import android.util.Log
import com.agon.app.data.models.*
import com.google.gson.Gson
import java.text.SimpleDateFormat
import java.util.*

/**
 * Syncs all app data to Google Sheets in real-time.
 * Every write (register, list product, place order, etc.) calls the Apps Script Web App.
 * Reads pull live data from the sheet.
 *
 * Sheet structure (6 tabs):
 * Users:         ID | Name | Email | Phone | Role | JoinedDate | Timestamp
 * Products:      ID | FarmerID | FarmerName | Name | Category | Price | OriginalPrice |
 *                Unit | Quantity | IsOrganic | FarmLocation | HarvestDate | Images | Timestamp
 * Orders:        ID | ConsumerID | ConsumerName | FarmerID | FarmerName | VolunteerID |
 *                Status | TotalAmount | DeliveryFee | PlatformFee | FarmerEarnings |
 *                DeliveryAddress | PaymentMethod | PaymentStatus | PaymentID | OrderDate
 * OrderItems:    OrderID | ProductID | ProductName | Quantity | Unit | PricePerUnit | TotalPrice
 * DeliveryTasks: ID | OrderID | VolunteerID | PickupAddress | DeliveryAddress |
 *                Status | Earnings | Distance | ConsumerName | ConsumerPhone | Timestamp
 * ActivityLogs:  Timestamp | UserID | UserName | Action | Details | IP
 */
class SheetsSyncRepository {

    private val gson = Gson()
    private val api = SheetsRetrofit.service
    private val sdf = SimpleDateFormat("dd MMM yyyy HH:mm:ss", Locale.getDefault())
    private val tag = "SheetsSync"

    private fun now() = sdf.format(Date())

    // ===== USERS =====

    suspend fun syncUserRegistration(user: com.agon.app.data.models.User, role: UserRole) {
        safeCall("syncUser") {
            val payload = gson.toJson(mapOf(
                "id"         to user.id,
                "name"       to user.name,
                "email"      to user.email,
                "phone"      to user.phone,
                "role"       to role.name,
                "joinedDate" to user.joinedDate,
                "timestamp"  to now()
            ))
            api.writeRow("upsert", SheetTabs.USERS, payload)
            logActivity(user.id, user.name, "REGISTER", "Registered as ${role.name}")
        }
    }

    suspend fun syncUserLogin(user: com.agon.app.data.models.User) {
        safeCall("syncLogin") {
            logActivity(user.id, user.name, "LOGIN", "Logged in as ${user.role.name}")
        }
    }

    suspend fun syncUserLogout(user: com.agon.app.data.models.User) {
        safeCall("syncLogout") {
            logActivity(user.id, user.name, "LOGOUT", "Logged out")
        }
    }

    // ===== PRODUCTS =====

    suspend fun syncProduct(product: Product) {
        safeCall("syncProduct") {
            val payload = gson.toJson(mapOf(
                "id"            to product.id,
                "farmerId"      to product.farmerId,
                "farmerName"    to product.farmerName,
                "name"          to product.name,
                "description"   to product.description,
                "category"      to product.category.name,
                "price"         to product.price,
                "originalPrice" to product.originalPrice,
                "unit"          to product.unit,
                "quantity"      to product.availableQuantity,
                "isOrganic"     to product.isOrganic,
                "farmLocation"  to product.farmLocation,
                "harvestDate"   to product.harvestDate,
                "images"        to product.images.joinToString("|"),
                "savingsPercent"to product.savingsPercent,
                "isAvailable"   to product.isAvailable,
                "timestamp"     to now()
            ))
            api.writeRow("upsert", SheetTabs.PRODUCTS, payload)
            logActivity(product.farmerId, product.farmerName, "LIST_PRODUCT",
                "Listed: ${product.name} @ ₹${product.price}/${product.unit}")
        }
    }

    // ===== ORDERS =====

    suspend fun syncOrder(order: Order) {
        safeCall("syncOrder") {
            // Write main order row
            val orderPayload = gson.toJson(mapOf(
                "id"              to order.id,
                "consumerId"      to order.consumerId,
                "consumerName"    to order.consumerName,
                "farmerId"        to order.farmerId,
                "farmerName"      to order.farmerName,
                "volunteerId"     to order.volunteerId,
                "volunteerName"   to order.volunteerName,
                "status"          to order.status.name,
                "totalAmount"     to order.totalAmount,
                "deliveryFee"     to order.deliveryFee,
                "platformFee"     to order.platformFee,
                "farmerEarnings"  to order.farmerEarnings,
                "deliveryAddress" to order.deliveryAddress,
                "paymentMethod"   to order.paymentMethod,
                "paymentStatus"   to order.paymentStatus,
                "paymentId"       to order.paymentId,
                "orderDate"       to order.orderDate,
                "itemCount"       to order.items.size,
                "timestamp"       to now()
            ))
            api.writeRow("upsert", SheetTabs.ORDERS, orderPayload)

            // Write each order item
            order.items.forEach { item ->
                val itemPayload = gson.toJson(mapOf(
                    "id"           to "${order.id}_${item.productId}",
                    "orderId"      to order.id,
                    "productId"    to item.productId,
                    "productName"  to item.productName,
                    "quantity"     to item.quantity,
                    "unit"         to item.unit,
                    "pricePerUnit" to item.pricePerUnit,
                    "totalPrice"   to item.totalPrice,
                    "timestamp"    to now()
                ))
                api.writeRow("upsert", SheetTabs.ORDER_ITEMS, itemPayload)
            }

            logActivity(order.consumerId, order.consumerName, "PLACE_ORDER",
                "Order ${order.id} | ₹${order.totalAmount} | ${order.paymentMethod} | ${order.items.size} items")
        }
    }

    suspend fun syncOrderStatusUpdate(orderId: String, newStatus: String, userId: String, userName: String) {
        safeCall("syncOrderStatus") {
            val payload = gson.toJson(mapOf(
                "id"        to orderId,
                "status"    to newStatus,
                "timestamp" to now()
            ))
            api.writeRow("updateStatus", SheetTabs.ORDERS, payload)
            logActivity(userId, userName, "ORDER_STATUS", "Order $orderId → $newStatus")
        }
    }

    // ===== DELIVERY TASKS =====

    suspend fun syncDeliveryTask(task: DeliveryTask) {
        safeCall("syncDeliveryTask") {
            val payload = gson.toJson(mapOf(
                "id"              to task.id,
                "orderId"         to task.orderId,
                "volunteerId"     to task.volunteerId,
                "pickupAddress"   to task.pickupAddress,
                "deliveryAddress" to task.deliveryAddress,
                "status"          to task.status.name,
                "earnings"        to task.earnings,
                "distance"        to task.distance,
                "consumerName"    to task.consumerName,
                "consumerPhone"   to task.consumerPhone,
                "farmerName"      to task.farmerName,
                "timestamp"       to now()
            ))
            api.writeRow("upsert", SheetTabs.DELIVERY_TASKS, payload)
        }
    }

    // ===== ACTIVITY LOG =====

    suspend fun logActivity(userId: String, userName: String, action: String, details: String) {
        safeCall("logActivity") {
            val payload = gson.toJson(mapOf(
                "id"        to "log_${System.currentTimeMillis()}",
                "timestamp" to now(),
                "userId"    to userId,
                "userName"  to userName,
                "action"    to action,
                "details"   to details
            ))
            api.writeRow("append", SheetTabs.ACTIVITY_LOGS, payload)
        }
    }

    // ===== READ BACK (for restoring data) =====

    suspend fun fetchAllProducts(): List<Map<String, Any?>> {
        return safeRead { api.readSheet(sheet = SheetTabs.PRODUCTS).data }
    }

    suspend fun fetchAllOrders(): List<Map<String, Any?>> {
        return safeRead { api.readSheet(sheet = SheetTabs.ORDERS).data }
    }

    suspend fun fetchAllUsers(): List<Map<String, Any?>> {
        return safeRead { api.readSheet(sheet = SheetTabs.USERS).data }
    }

    suspend fun fetchActivityLogs(): List<Map<String, Any?>> {
        return safeRead { api.readSheet(sheet = SheetTabs.ACTIVITY_LOGS).data }
    }

    // ===== HELPERS =====

    private suspend fun safeCall(tag: String, block: suspend () -> Unit) {
        try {
            block()
        } catch (e: Exception) {
            Log.w(this.tag, "[$tag] Sheet sync failed (non-critical): ${e.message}")
            // Never crash the app — sheet sync is best-effort
        }
    }

    private suspend fun <T> safeRead(block: suspend () -> T): T {
        return try { block() } catch (e: Exception) {
            Log.w(tag, "Sheet read failed: ${e.message}")
            @Suppress("UNCHECKED_CAST")
            emptyList<Map<String, Any?>>() as T
        }
    }
}
