package com.agon.app.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.agon.app.data.models.*
import com.agon.app.viewmodel.AppViewModel
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrdersScreen(viewModel: AppViewModel) {
    val orders = viewModel.orders
    var selectedTab by remember { mutableStateOf(0) }
    val tabs = listOf("All", "Active", "Delivered")

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // Header
        Surface(shadowElevation = 2.dp) {
            Column {
                Text(
                    "My Orders",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                )
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    tabs.forEachIndexed { index, tab ->
                        Tab(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            text = { Text(tab) }
                        )
                    }
                }
            }
        }

        val filteredOrders = when (selectedTab) {
            1 -> orders.filter { it.status != OrderStatus.DELIVERED && it.status != OrderStatus.CANCELLED }
            2 -> orders.filter { it.status == OrderStatus.DELIVERED }
            else -> orders
        }

        if (viewModel.isOrdersLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (filteredOrders.isEmpty()) {
            EmptyState(
                icon = Icons.Default.Receipt,
                title = "No orders yet",
                subtitle = "Your orders will appear here"
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filteredOrders, key = { it.id }) { order ->
                    OrderCard(order)
                }
            }
        }
    }
}

@Composable
fun OrderCard(order: Order) {
    var expanded by remember { mutableStateOf(false) }

    Card(
        onClick = { expanded = !expanded },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
            // Order header
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Order #${order.id}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        order.orderDate,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OrderStatusChip(order.status)
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Items preview
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                order.items.take(3).forEach { item ->
                    AsyncImage(
                        model = item.imageUrl,
                        contentDescription = item.productName,
                        modifier = Modifier.size(50.dp).clip(RoundedCornerShape(8.dp)),
                        contentScale = ContentScale.Crop
                    )
                }
                if (order.items.size > 3) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("+${order.items.size - 3}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Price & farmer
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Person, null, modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(" ${order.farmerName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (order.volunteerName.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.DirectionsBike, null, modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.tertiary)
                            Text(" ${order.volunteerName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                Text(
                    "\u20b9${order.totalAmount.roundToInt()}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            // Delivery tracking bar
            if (order.status != OrderStatus.CANCELLED && order.status != OrderStatus.REFUNDED) {
                Spacer(modifier = Modifier.height(10.dp))
                OrderTrackingBar(order.status)
            }

            // Expanded details
            AnimatedVisibility(visible = expanded) {
                Column {
                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(10.dp))

                    // Items list
                    order.items.forEach { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
                        ) {
                            Text(item.productName, modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodySmall)
                            Text("${item.quantity} ${item.unit}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.width(16.dp))
                            Text("\u20b9${item.totalPrice.roundToInt()}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(8.dp))

                    PriceRow("Subtotal", "\u20b9${order.totalAmount.roundToInt()}")
                    PriceRow("Delivery", if (order.deliveryFee == 0.0) "FREE" else "\u20b9${order.deliveryFee.roundToInt()}")
                    PriceRow("Platform Fee", "\u20b9${order.platformFee.roundToInt()}")

                    Spacer(modifier = Modifier.height(4.dp))

                    Row {
                        Text("Delivery Address:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(order.deliveryAddress,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold)
                    }

                    if (order.status == OrderStatus.DELIVERED && order.rating > 0) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            repeat(5) { i ->
                                Icon(
                                    if (i < order.rating) Icons.Default.Star else Icons.Default.StarBorder,
                                    null, modifier = Modifier.size(16.dp),
                                    tint = Color(0xFFFFB300)
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("\"${order.review}\"",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (order.status == OrderStatus.DELIVERED) {
                            OutlinedButton(
                                onClick = {},
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Reorder", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        if (order.status == OrderStatus.PENDING || order.status == OrderStatus.CONFIRMED) {
                            OutlinedButton(
                                onClick = {},
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = MaterialTheme.colorScheme.error
                                ),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error)
                            ) {
                                Text("Cancel", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun OrderStatusChip(status: OrderStatus) {
    val (color, label) = when (status) {
        OrderStatus.PENDING -> Pair(Color(0xFFE67E22), "Pending")
        OrderStatus.CONFIRMED -> Pair(Color(0xFF1B5CD4), "Confirmed")
        OrderStatus.PREPARING -> Pair(Color(0xFF9C27B0), "Preparing")
        OrderStatus.ASSIGNED -> Pair(Color(0xFF00BCD4), "Assigned")
        OrderStatus.PICKED_UP -> Pair(Color(0xFF4CAF50), "Picked Up")
        OrderStatus.IN_TRANSIT -> Pair(Color(0xFF2196F3), "In Transit")
        OrderStatus.DELIVERED -> Pair(Color(0xFF2E9E45), "Delivered")
        OrderStatus.CANCELLED -> Pair(Color(0xFFE53935), "Cancelled")
        OrderStatus.REFUNDED -> Pair(Color(0xFF607D8B), "Refunded")
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(color.copy(alpha = 0.15f))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall,
            color = color, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun OrderTrackingBar(status: OrderStatus) {
    val steps = listOf(
        OrderStatus.CONFIRMED,
        OrderStatus.PREPARING,
        OrderStatus.PICKED_UP,
        OrderStatus.IN_TRANSIT,
        OrderStatus.DELIVERED
    )
    val currentStep = steps.indexOf(status).coerceAtLeast(0)

    Column {
        Text("Order Tracking", style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            steps.forEachIndexed { index, _ ->
                val done = index <= currentStep
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (done) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outline
                        )
                )
                if (index < steps.size - 1) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(3.dp)
                            .background(
                                if (index < currentStep) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outline
                            )
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            Text("Confirmed", style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.weight(1f))
            Text("Ready", style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.weight(1f))
            Text("Picked", style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.weight(1f))
            Text("Transit", style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.weight(1f))
            Text("Done", style = MaterialTheme.typography.labelSmall)
        }
    }
}
