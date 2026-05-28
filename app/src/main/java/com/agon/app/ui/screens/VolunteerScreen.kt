package com.agon.app.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.agon.app.data.models.*
import com.agon.app.viewmodel.AppViewModel
import kotlin.math.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VolunteerScreen(viewModel: AppViewModel) {
    val tasks = viewModel.deliveryTasks
    val activeDelivery = viewModel.activeDelivery
    var selectedTab by remember { mutableStateOf(0) }

    // Auto-switch to Active tab when delivery is accepted
    LaunchedEffect(activeDelivery) {
        if (activeDelivery != null) selectedTab = 1
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Surface(shadowElevation = 2.dp) {
            Column {
                Row(modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(40.dp).clip(CircleShape)
                        .background(MaterialTheme.colorScheme.tertiaryContainer),
                        contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.DirectionsBike, null,
                            tint = MaterialTheme.colorScheme.tertiary)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text("Volunteer Hub", style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold)
                        Text("Help deliver, earn rewards",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    // Live indicator when active
                    if (activeDelivery != null) {
                        Row(modifier = Modifier.clip(RoundedCornerShape(20.dp))
                            .background(Color(0xFF2E9E45).copy(alpha = 0.15f))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(8.dp).clip(CircleShape)
                                .background(Color(0xFF2E9E45)))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("LIVE", style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold, color = Color(0xFF2E9E45))
                        }
                    }
                }
                TabRow(selectedTabIndex = selectedTab, containerColor = MaterialTheme.colorScheme.surface) {
                    Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 },
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Available")
                                if (tasks.isNotEmpty()) {
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Badge { Text(tasks.size.toString()) }
                                }
                            }
                        })
                    Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 },
                        text = { Text("Active Delivery") })
                    Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 },
                        text = { Text("Earnings") })
                }
            }
        }

        when (selectedTab) {
            0 -> AvailableTasksTab(tasks, viewModel)
            1 -> ActiveDeliveryTab(activeDelivery, viewModel)
            2 -> VolunteerEarningsTab()
        }
    }
}

@Composable
fun AvailableTasksTab(tasks: List<DeliveryTask>, viewModel: AppViewModel) {
    if (tasks.isEmpty()) {
        EmptyState(icon = Icons.Default.CheckCircle,
            title = "No tasks available",
            subtitle = "New orders will appear here automatically")
        return
    }
    LazyColumn(contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Card(modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f))) {
                    Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${tasks.size}", style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.tertiary)
                        Text("Available Tasks", style = MaterialTheme.typography.bodySmall)
                    }
                }
                Card(modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFF2E9E45).copy(alpha = 0.12f))) {
                    Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("\u20b9${tasks.sumOf { it.earnings }.toInt()}",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold, color = Color(0xFF2E9E45))
                        Text("Total Earnings", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        items(tasks, key = { it.id }) { task -> DeliveryTaskCard(task, viewModel) }
    }
}

@Composable
fun DeliveryTaskCard(task: DeliveryTask, viewModel: AppViewModel) {
    Card(shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(3.dp)) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(44.dp).clip(CircleShape)
                    .background(MaterialTheme.colorScheme.tertiaryContainer),
                    contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.LocalShipping, null, tint = MaterialTheme.colorScheme.tertiary)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Order #${task.orderId}", style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold)
                    Text("Consumer: ${task.consumerName}", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Box(modifier = Modifier.clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF2E9E45).copy(alpha = 0.15f))
                    .padding(horizontal = 10.dp, vertical = 6.dp)) {
                    Text("\u20b9${task.earnings.toInt()}", style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold, color = Color(0xFF2E9E45))
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                RouteInfoRow(Icons.Default.Grass, "Pickup", task.pickupAddress, Color(0xFF2E9E45))
                Box(modifier = Modifier.padding(start = 14.dp).width(1.dp).height(16.dp)
                    .background(MaterialTheme.colorScheme.outline))
                RouteInfoRow(Icons.Default.Home, "Deliver to", task.deliveryAddress, MaterialTheme.colorScheme.tertiary)
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                InfoChip(Icons.Default.Route, "${task.distance} km")
                InfoChip(Icons.Default.AccessTime, task.estimatedTime)
                InfoChip(Icons.Default.Inventory, "${task.items.size} item(s)")
            }
            Spacer(modifier = Modifier.height(12.dp))
            Button(onClick = { viewModel.acceptDelivery(task) },
                modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary)) {
                Icon(Icons.Default.DirectionsBike, null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Accept Delivery  \u20b9${task.earnings.toInt()}")
            }
        }
    }
}

@Composable
fun InfoChip(icon: ImageVector, label: String) {
    Row(modifier = Modifier.clip(RoundedCornerShape(20.dp))
        .background(MaterialTheme.colorScheme.surfaceVariant)
        .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, modifier = Modifier.size(12.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

// ===== ACTIVE DELIVERY with live volunteer location =====
@Composable
fun ActiveDeliveryTab(activeDelivery: DeliveryTask?, viewModel: AppViewModel) {
    if (activeDelivery == null) {
        EmptyState(icon = Icons.Default.DirectionsBike,
            title = "No active delivery",
            subtitle = "Accept a task from the Available tab")
        return
    }

    val volunteerLat = viewModel.volunteerLat
    val volunteerLon = viewModel.volunteerLon
    val isSimRunning = viewModel.volunteerSimRunning

    // Calculate distance remaining to consumer
    val distanceToConsumer = remember(volunteerLat, volunteerLon) {
        haversineKm(volunteerLat, volunteerLon,
            activeDelivery.consumerLatitude, activeDelivery.consumerLongitude)
    }
    val progressToDelivery = remember(volunteerLat, volunteerLon) {
        val totalDist = haversineKm(activeDelivery.pickupLatitude, activeDelivery.pickupLongitude,
            activeDelivery.consumerLatitude, activeDelivery.consumerLongitude)
        val coveredDist = haversineKm(activeDelivery.pickupLatitude, activeDelivery.pickupLongitude,
            volunteerLat, volunteerLon)
        if (totalDist > 0) (coveredDist / totalDist).toFloat().coerceIn(0f, 1f) else 0f
    }

    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {

        // Status card
        Card(shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f))) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.DirectionsBike, null,
                        tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(28.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Active Delivery", style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold)
                        Text("Order #${activeDelivery.orderId}", style = MaterialTheme.typography.bodySmall)
                    }
                    Text("\u20b9${activeDelivery.earnings.toInt()}",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold, color = Color(0xFF2E9E45))
                }
                Spacer(modifier = Modifier.height(12.dp))
                // Progress bar
                Text("Delivery Progress", style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { progressToDelivery },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                    color = MaterialTheme.colorScheme.tertiary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row {
                    Text("${(progressToDelivery * 100).toInt()}% completed",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiary, modifier = Modifier.weight(1f))
                    Text("${"%.1f".format(distanceToConsumer)} km remaining",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // === LIVE OSM MAP (OpenStreetMap — free, no API key needed) ===
        Card(shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Map, null, tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Live Delivery Map", style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.weight(1f))
                    if (isSimRunning) {
                        Row(modifier = Modifier.clip(RoundedCornerShape(20.dp))
                            .background(Color(0xFF2E9E45).copy(alpha = 0.15f))
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(Color(0xFF2E9E45)))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("LIVE", style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold, color = Color(0xFF2E9E45))
                        }
                    }
                }
                // Real OpenStreetMap — volunteer marker moves every 3s
                Box(modifier = Modifier.fillMaxWidth().height(260.dp)
                    .padding(horizontal = 12.dp).padding(bottom = 12.dp)
                    .clip(RoundedCornerShape(12.dp))) {
                    LiveDeliveryMap(
                        volunteerLat = volunteerLat,
                        volunteerLon = volunteerLon,
                        consumerLat = activeDelivery.consumerLatitude,
                        consumerLon = activeDelivery.consumerLongitude,
                        pickupLat = activeDelivery.pickupLatitude,
                        pickupLon = activeDelivery.pickupLongitude,
                        showMyLocation = true,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Route info
        Card(shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(2.dp)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                RouteInfoRow(Icons.Default.Grass, "Pickup", activeDelivery.pickupAddress, Color(0xFF2E9E45))
                RouteInfoRow(Icons.Default.Home, "Deliver to", activeDelivery.deliveryAddress, MaterialTheme.colorScheme.tertiary)
                RouteInfoRow(Icons.Default.Person, "Consumer",
                    "${activeDelivery.consumerName} \u2022 ${activeDelivery.consumerPhone}",
                    MaterialTheme.colorScheme.secondary)
                // Consumer live location
                RouteInfoRow(Icons.Default.LocationOn, "Consumer Location",
                    "Lat: ${"%.5f".format(activeDelivery.consumerLatitude)}, Lon: ${"%.5f".format(activeDelivery.consumerLongitude)}",
                    Color(0xFF1B5CD4))
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Status update buttons
        val nextStatus = when (activeDelivery.status) {
            DeliveryStatus.ACCEPTED -> DeliveryStatus.PICKED_UP to "Mark as Picked Up"
            DeliveryStatus.PICKED_UP -> DeliveryStatus.DELIVERED to "Mark as Delivered"
            else -> null
        }
        nextStatus?.let { (status, label) ->
            Button(onClick = { viewModel.updateDeliveryStatus(status) },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (status == DeliveryStatus.DELIVERED) Color(0xFF2E9E45)
                                     else MaterialTheme.colorScheme.tertiary)) {
                Icon(if (status == DeliveryStatus.DELIVERED) Icons.Default.CheckCircle
                     else Icons.Default.LocalShipping, null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(label, style = MaterialTheme.typography.titleSmall)
            }
        }
    }
}

// Haversine formula — distance in km between two lat/lon points
fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val R = 6371.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a = sin(dLat / 2).pow(2) + cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
    return R * 2 * atan2(sqrt(a), sqrt(1 - a))
}

@Composable
fun RouteInfoRow(icon: ImageVector, label: String, value: String, color: Color) {
    Row(verticalAlignment = Alignment.Top) {
        Box(modifier = Modifier.size(32.dp).clip(CircleShape).background(color.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center) {
            Icon(icon, null, modifier = Modifier.size(16.dp), tint = color)
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column {
            Text(label, style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun VolunteerEarningsTab() {
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)) {
            Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Total Earnings", style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onTertiaryContainer)
                Text("\u20b91,240", style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.tertiary)
                Text("This Month", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.7f))
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            EarningStatCard("28", "Deliveries", Icons.Default.DirectionsBike,
                MaterialTheme.colorScheme.tertiary, Modifier.weight(1f))
            EarningStatCard("4.9", "Rating", Icons.Default.Star, Color(0xFFFFB300), Modifier.weight(1f))
            EarningStatCard("142 km", "Distance", Icons.Default.Route,
                MaterialTheme.colorScheme.secondary, Modifier.weight(1f))
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text("Recent Payouts", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))
        listOf(
            Triple("18 Jan 2025", "4 deliveries", 240),
            Triple("17 Jan 2025", "3 deliveries", 180),
            Triple("16 Jan 2025", "5 deliveries", 300),
            Triple("15 Jan 2025", "2 deliveries", 120)
        ).forEach { (date, desc, amount) ->
            Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(36.dp).clip(CircleShape)
                        .background(Color(0xFF2E9E45).copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.CurrencyRupee, null,
                            modifier = Modifier.size(18.dp), tint = Color(0xFF2E9E45))
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(date, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text(desc, style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text("\u20b9$amount", style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold, color = Color(0xFF2E9E45))
                }
            }
        }
    }
}

@Composable
fun EarningStatCard(value: String, label: String, icon: ImageVector, color: Color, modifier: Modifier) {
    Card(modifier = modifier, shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.1f))) {
        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, null, tint = color, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold, color = color)
            Text(label, style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
