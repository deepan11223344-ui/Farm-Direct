package com.agon.app.data.local

import com.agon.app.data.models.*

/**
 * In-memory persistent store — survives logout/login within the same app session.
 * Products listed by farmers are visible to ALL users (consumer, farmer, volunteer).
 * Orders placed by consumers are stored per-user but all orders are visible to farmers/volunteers.
 *
 * In production: replace with Room DB or MongoDB backend.
 */
object AppDatabase {

    // ===== PRODUCTS — shared across all users =====
    // Starts with mock products; farmer-listed products are appended permanently
    private val _products = mutableListOf<Product>()
    val products: List<Product> get() = _products.toList()

    fun initProducts(mockProducts: List<Product>) {
        if (_products.isEmpty()) {
            _products.addAll(mockProducts)
        }
    }

    fun addProduct(product: Product) {
        // Remove any existing with same id, then add
        _products.removeAll { it.id == product.id }
        _products.add(0, product) // newest first
    }

    fun updateProduct(product: Product) {
        val idx = _products.indexOfFirst { it.id == product.id }
        if (idx >= 0) _products[idx] = product
    }

    fun getProductsByFarmer(farmerId: String): List<Product> =
        _products.filter { it.farmerId == farmerId }

    // ===== ORDERS — all orders, queryable by user =====
    private val _orders = mutableListOf<Order>()
    val orders: List<Order> get() = _orders.toList()

    fun initOrders(mockOrders: List<Order>) {
        if (_orders.isEmpty()) {
            _orders.addAll(mockOrders)
        }
    }

    fun addOrder(order: Order) {
        _orders.removeAll { it.id == order.id }
        _orders.add(0, order)
    }

    fun updateOrderStatus(orderId: String, status: OrderStatus) {
        val idx = _orders.indexOfFirst { it.id == orderId }
        if (idx >= 0) _orders[idx] = _orders[idx].copy(status = status)
    }

    fun getOrdersByConsumer(consumerId: String): List<Order> =
        _orders.filter { it.consumerId == consumerId }

    fun getOrdersByFarmer(farmerId: String): List<Order> =
        _orders.filter { it.farmerId == farmerId }

    fun getAllOrders(): List<Order> = _orders.toList()

    // ===== DELIVERY TASKS =====
    private val _deliveryTasks = mutableListOf<DeliveryTask>()
    val deliveryTasks: List<DeliveryTask> get() = _deliveryTasks.toList()

    fun initDeliveryTasks(mockTasks: List<DeliveryTask>) {
        if (_deliveryTasks.isEmpty()) {
            _deliveryTasks.addAll(mockTasks)
        }
    }

    fun addDeliveryTask(task: DeliveryTask) {
        _deliveryTasks.removeAll { it.id == task.id }
        _deliveryTasks.add(0, task)
    }

    fun removeDeliveryTask(taskId: String) {
        _deliveryTasks.removeAll { it.id == taskId }
    }

    fun getAvailableTasks(): List<DeliveryTask> =
        _deliveryTasks.filter { it.status == DeliveryStatus.AVAILABLE }
}
