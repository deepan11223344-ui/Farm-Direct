package com.agon.app.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.LocationManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.agon.app.viewmodel.AppViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.roundToInt

// App UPI ID — all payments go here
private const val APP_UPI_ID = "farmdirect@upi"
private const val APP_NAME = "FarmDirect"

@SuppressLint("MissingPermission")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheckoutScreen(viewModel: AppViewModel, onBack: () -> Unit, onOrderPlaced: () -> Unit) {
    val context = LocalContext.current
    var address by remember { mutableStateOf(viewModel.savedAddress) }
    var selectedPayment by remember { mutableStateOf("UPI") }
    var step by remember { mutableStateOf(1) }
    var consumerLat by remember { mutableStateOf(0.0) }
    var consumerLon by remember { mutableStateOf(0.0) }
    var isGpsLoading by remember { mutableStateOf(false) }
    var paymentDone by remember { mutableStateOf(false) }
    var paymentAckShown by remember { mutableStateOf(false) }

    val isLoading = viewModel.isOrdersLoading
    val orderSuccess = viewModel.orderPlacedSuccess

    LaunchedEffect(orderSuccess) {
        if (orderSuccess) {
            onOrderPlaced()
            viewModel.resetOrderSuccess()
        }
    }

    // GPS permission launcher
    val gpsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            isGpsLoading = true
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
            val provider = when {
                lm.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
                lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
                else -> null
            }
            val loc = provider?.let { lm.getLastKnownLocation(it) }
            if (loc != null) {
                consumerLat = loc.latitude
                consumerLon = loc.longitude
                try {
                    val geocoder = Geocoder(context, Locale.getDefault())
                    @Suppress("DEPRECATION")
                    val results = geocoder.getFromLocation(loc.latitude, loc.longitude, 1)
                    if (!results.isNullOrEmpty()) {
                        val addr = results[0]
                        address = buildString {
                            addr.subThoroughfare?.let { append("$it, ") }
                            addr.thoroughfare?.let { append("$it, ") }
                            addr.subLocality?.let { append("$it, ") }
                            addr.locality?.let { append("$it, ") }
                            addr.adminArea?.let { append("$it ") }
                            addr.postalCode?.let { append(it) }
                        }.trim().trimEnd(',')
                    }
                } catch (e: Exception) {
                    address = "Lat: ${loc.latitude}, Lon: ${loc.longitude}"
                }
            }
            isGpsLoading = false
        } else {
            viewModel.showSnackbar("Location permission needed for GPS auto-fill")
        }
    }

    // UPI payment launcher
    val upiLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        // Any result from UPI app = payment attempted; show acknowledgement
        paymentDone = true
        paymentAckShown = true
    }

    // Payment acknowledgement dialog
    if (paymentAckShown) {
        PaymentAckDialog(
            amount = viewModel.grandTotal,
            onConfirm = {
                paymentAckShown = false
                viewModel.placeOrder(address, selectedPayment, consumerLat, consumerLon)
            },
            onDismiss = {
                paymentAckShown = false
                paymentDone = false
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Checkout", fontWeight = FontWeight.Bold) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, null) } }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            CheckoutStepIndicator(currentStep = step)

            Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp)
            ) {
                AnimatedContent(targetState = step, label = "checkout_step") { currentStep ->
                    when (currentStep) {
                        1 -> DeliveryAddressStep(
                            address = address,
                            onAddressChange = { address = it },
                            isGpsLoading = isGpsLoading,
                            user = viewModel.currentUser,
                            onUseGps = {
                                val hasFine = ContextCompat.checkSelfPermission(
                                    context, Manifest.permission.ACCESS_FINE_LOCATION
                                ) == PackageManager.PERMISSION_GRANTED
                                val hasCoarse = ContextCompat.checkSelfPermission(
                                    context, Manifest.permission.ACCESS_COARSE_LOCATION
                                ) == PackageManager.PERMISSION_GRANTED
                                if (hasFine || hasCoarse) {
                                    isGpsLoading = true
                                    val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
                                    val provider = when {
                                        lm.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
                                        lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
                                        else -> null
                                    }
                                    val loc = provider?.let { lm.getLastKnownLocation(it) }
                                    if (loc != null) {
                                        consumerLat = loc.latitude
                                        consumerLon = loc.longitude
                                        try {
                                            val geocoder = Geocoder(context, Locale.getDefault())
                                            @Suppress("DEPRECATION")
                                            val results = geocoder.getFromLocation(loc.latitude, loc.longitude, 1)
                                            if (!results.isNullOrEmpty()) {
                                                val a = results[0]
                                                address = buildString {
                                                    a.subThoroughfare?.let { append("$it, ") }
                                                    a.thoroughfare?.let { append("$it, ") }
                                                    a.subLocality?.let { append("$it, ") }
                                                    a.locality?.let { append("$it, ") }
                                                    a.adminArea?.let { append("$it ") }
                                                    a.postalCode?.let { append(it) }
                                                }.trim().trimEnd(',')
                                            }
                                        } catch (e: Exception) {
                                            address = "Lat: ${loc.latitude}, Lon: ${loc.longitude}"
                                        }
                                    }
                                    isGpsLoading = false
                                } else {
                                    gpsLauncher.launch(arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    ))
                                }
                            }
                        )
                        2 -> PaymentMethodStep(
                            selectedPayment = selectedPayment,
                            onPaymentSelect = { selectedPayment = it },
                            totalAmount = viewModel.grandTotal,
                            onUpiPay = { app ->
                                val amount = viewModel.grandTotal
                                val amountStr = "%.2f".format(amount)
                                val pnEncoded = Uri.encode(APP_NAME)
                                val tnEncoded = Uri.encode("FarmDirect Order Payment")
                                val upiUri = Uri.parse(
                                    "upi://pay?pa=$APP_UPI_ID&pn=$pnEncoded" +
                                    "&am=$amountStr&cu=INR&tn=$tnEncoded"
                                )
                                fun tryLaunch(pkg: String?) {
                                    val i = Intent(Intent.ACTION_VIEW, upiUri)
                                    if (pkg != null) i.setPackage(pkg)
                                    try { upiLauncher.launch(i) }
                                    catch (e: Exception) {
                                        try { upiLauncher.launch(Intent(Intent.ACTION_VIEW, upiUri)) }
                                        catch (ex: Exception) {
                                            viewModel.showSnackbar("UPI app not found. Install Google Pay, PhonePe or Paytm.")
                                        }
                                    }
                                }
                                when (app) {
                                    "gpay" -> tryLaunch("com.google.android.apps.nbu.paisa.user")
                                    "phonepe" -> {
                                        // PhonePe: try package first, then phonepe:// scheme, then generic
                                        val ppIntent = Intent(Intent.ACTION_VIEW, upiUri)
                                        ppIntent.setPackage("com.phonepe.app")
                                        try { upiLauncher.launch(ppIntent) }
                                        catch (e1: Exception) {
                                            try {
                                                val ppUri = Uri.parse("phonepe://pay?pa=$APP_UPI_ID&pn=$pnEncoded&am=$amountStr&cu=INR&tn=$tnEncoded")
                                                upiLauncher.launch(Intent(Intent.ACTION_VIEW, ppUri))
                                            } catch (e2: Exception) { tryLaunch(null) }
                                        }
                                    }
                                    "paytm" -> tryLaunch("net.one97.paytm")
                                    else -> tryLaunch(null)
                                }
                            }
                        )
                        3 -> OrderReviewStep(viewModel = viewModel, address = address, payment = selectedPayment)
                        else -> {}
                    }
                }
            }

            // Navigation buttons
            Surface(shadowElevation = 8.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (step > 1) {
                        OutlinedButton(
                            onClick = { step-- },
                            modifier = Modifier.weight(1f).height(52.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Default.ArrowBack, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Back")
                        }
                    }
                    Button(
                        onClick = {
                            when (step) {
                                1 -> { if (address.isNotBlank()) step++ else viewModel.showSnackbar("Please enter delivery address") }
                                2 -> step++
                                3 -> {
                                    if (selectedPayment == "COD") {
                                        // COD: place order directly
                                        paymentAckShown = true
                                    } else {
                                        viewModel.showSnackbar("Please complete UPI payment in Step 2 first")
                                    }
                                }
                            }
                        },
                        modifier = Modifier.weight(1f).height(52.dp),
                        shape = RoundedCornerShape(14.dp),
                        enabled = !isLoading
                    ) {
                        if (isLoading && step == 3) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp),
                                color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                        } else {
                            Text(
                                when (step) {
                                    1 -> "Continue to Payment"
                                    2 -> "Review Order"
                                    else -> if (selectedPayment == "COD") "Place Order \u20b9${viewModel.grandTotal.roundToInt()}"
                                            else "Order Confirmed"
                                },
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PaymentAckDialog(amount: Double, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Box(
                modifier = Modifier.size(56.dp).clip(CircleShape)
                    .background(Color(0xFF2E9E45).copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.CheckCircle, null,
                    tint = Color(0xFF2E9E45), modifier = Modifier.size(32.dp))
            }
        },
        title = { Text("Payment Acknowledgement", fontWeight = FontWeight.Bold, textAlign = TextAlign.Center) },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Amount: \u20b9${"%.2f".format(amount)}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary)
                Text("Did you complete the payment?",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center)
                Card(
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f))
                ) {
                    Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Info, null,
                            modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Tap 'Yes, Paid' to confirm order. Your order tracking will begin immediately.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onConfirm, shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E9E45))) {
                Icon(Icons.Default.CheckCircle, null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Yes, Paid!")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss, shape = RoundedCornerShape(10.dp)) {
                Text("Not Yet")
            }
        },
        shape = RoundedCornerShape(20.dp)
    )
}

@Composable
fun CheckoutStepIndicator(currentStep: Int) {
    val steps = listOf("Address", "Payment", "Review")
    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically) {
        steps.forEachIndexed { index, label ->
            val stepNum = index + 1
            val isDone = currentStep > stepNum
            val isCurrent = currentStep == stepNum
            Box(
                modifier = Modifier.size(32.dp).clip(CircleShape)
                    .background(when {
                        isDone -> MaterialTheme.colorScheme.primary
                        isCurrent -> MaterialTheme.colorScheme.primaryContainer
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    }),
                contentAlignment = Alignment.Center
            ) {
                if (isDone) Icon(Icons.Default.Check, null,
                    tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(16.dp))
                else Text(stepNum.toString(), style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isCurrent) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(label, style = MaterialTheme.typography.labelSmall,
                color = if (isCurrent) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp))
            if (index < steps.size - 1) {
                HorizontalDivider(modifier = Modifier.weight(1f).padding(horizontal = 6.dp),
                    color = if (isDone) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)
            }
        }
    }
}

@Composable
fun DeliveryAddressStep(
    address: String,
    onAddressChange: (String) -> Unit,
    isGpsLoading: Boolean,
    user: com.agon.app.data.models.User?,
    onUseGps: () -> Unit
) {
    Column {
        Text("Delivery Address", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(4.dp))
        Text("Where should we deliver your fresh produce?",
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.height(16.dp))

        // GPS auto-fill button
        Button(
            onClick = onUseGps,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary),
            enabled = !isGpsLoading
        ) {
            if (isGpsLoading) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp),
                    color = MaterialTheme.colorScheme.onTertiary, strokeWidth = 2.dp)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Getting your location...")
            } else {
                Icon(Icons.Default.MyLocation, null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Use My Current Location (GPS)")
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text("or enter manually:", style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = address, onValueChange = onAddressChange,
            label = { Text("Full Delivery Address") },
            leadingIcon = { Icon(Icons.Default.LocationOn, null) },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            minLines = 3, maxLines = 5,
            placeholder = { Text("House No., Street, Area, City, PIN") }
        )

        // Saved address quick-use
        if (user?.address?.isNotBlank() == true && user.address != address) {
            Spacer(modifier = Modifier.height(10.dp))
            Card(shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
            ) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Home, null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Saved Address", style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        Text(user.address, style = MaterialTheme.typography.bodySmall)
                    }
                    TextButton(onClick = { onAddressChange(user.address) }) { Text("Use") }
                }
            }
        }
    }
}

@Composable
fun PaymentMethodStep(
    selectedPayment: String,
    onPaymentSelect: (String) -> Unit,
    totalAmount: Double,
    onUpiPay: (String) -> Unit
) {
    Column {
        Text("Payment Method", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(4.dp))
        Text("Choose your preferred payment option",
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.height(16.dp))

        // UPI Apps section
        Text("Pay via UPI App", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            UpiAppButton(
                name = "Google Pay", color = Color(0xFF4285F4),
                icon = Icons.Default.AccountBalance,
                amount = totalAmount, onClick = { onPaymentSelect("UPI"); onUpiPay("gpay") }
            )
            UpiAppButton(
                name = "PhonePe", color = Color(0xFF5F259F),
                icon = Icons.Default.PhoneAndroid,
                amount = totalAmount, onClick = { onPaymentSelect("UPI"); onUpiPay("phonepe") }
            )
            UpiAppButton(
                name = "Paytm", color = Color(0xFF00BAF2),
                icon = Icons.Default.Wallet,
                amount = totalAmount, onClick = { onPaymentSelect("UPI"); onUpiPay("paytm") }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
        HorizontalDivider()
        Spacer(modifier = Modifier.height(16.dp))

        // COD option
        PaymentOptionCard(
            method = "COD", icon = Icons.Default.Money,
            description = "Cash on Delivery",
            selected = selectedPayment == "COD",
            onClick = { onPaymentSelect("COD") }
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Security note
        Card(shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Security, null,
                    tint = Color(0xFF2E9E45), modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("All UPI payments go directly to FarmDirect ($APP_UPI_ID). Secured with 256-bit SSL.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun RowScope.UpiAppButton(name: String, color: Color, icon: ImageVector, amount: Double, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.weight(1f),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.1f)),
        border = BorderStroke(1.dp, color.copy(alpha = 0.4f))
    ) {
        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(modifier = Modifier.size(36.dp).clip(CircleShape).background(color),
                contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = Color.White, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(name, style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold, color = color)
            Text("Pay \u20b9${"%.0f".format(amount)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun PaymentOptionCard(
    method: String, icon: ImageVector, description: String,
    selected: Boolean, onClick: () -> Unit
) {
    Card(
        onClick = onClick, shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                             else MaterialTheme.colorScheme.surface),
        border = BorderStroke(if (selected) 2.dp else 1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
        elevation = CardDefaults.cardElevation(if (selected) 4.dp else 1.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(method, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(description, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            RadioButton(selected = selected, onClick = onClick)
        }
    }
}

@Composable
fun OrderReviewStep(viewModel: AppViewModel, address: String, payment: String) {
    Column {
        Text("Review Your Order", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(4.dp))
        Text("Please review before placing the order",
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.height(16.dp))

        Card(shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(2.dp)) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text("Order Items (${viewModel.cartCount})",
                    style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                viewModel.cartItems.forEach { item ->
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        Text(item.product.name, modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyMedium)
                        Text("${item.quantity} ${item.product.unit}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("\u20b9${item.totalPrice.roundToInt()}",
                            style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                Row {
                    Text("Total", style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text("\u20b9${viewModel.grandTotal.roundToInt()}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        ReviewInfoCard(icon = Icons.Default.LocationOn, title = "Delivery Address", value = address)
        Spacer(modifier = Modifier.height(8.dp))
        ReviewInfoCard(icon = Icons.Default.Payment, title = "Payment Method", value = payment)

        Spacer(modifier = Modifier.height(16.dp))
        Card(shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f))) {
            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Grass, null,
                    tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("85% of your payment goes directly to farmers. No middlemen!",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer)
            }
        }
    }
}

@Composable
fun ReviewInfoCard(icon: ImageVector, title: String, value: String) {
    Card(shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        elevation = CardDefaults.cardElevation(0.dp)) {
        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.Top) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(title, style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
