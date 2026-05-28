package com.agon.app.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.agon.app.data.models.UserRole
import com.agon.app.viewmodel.AppViewModel

// ===== Which dialog to open in Account section =====
private enum class AccountDialog { NONE, PERSONAL_INFO, CHANGE_PASSWORD, PAYMENT, SAVED_ADDRESS }

// ===== Which FAQ item is expanded =====

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(viewModel: AppViewModel) {
    val user = viewModel.currentUser
    val context = LocalContext.current

    // ---- Preferences state (read from ViewModel which reads DataStore) ----
    val darkModeEnabled = viewModel.isDarkMode
    var notificationsEnabled by remember { mutableStateOf(true) }

    // ---- Location permission ----
    var locationGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
                    == PackageManager.PERMISSION_GRANTED
        )
    }
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        locationGranted = granted
        if (granted) {
            viewModel.showSnackbar("Location access granted! Weather will update automatically.")
        } else {
            viewModel.showSnackbar("Location permission denied.")
        }
    }

    // ---- Dialogs ----
    var activeDialog by remember { mutableStateOf(AccountDialog.NONE) }
    var showLogoutDialog by remember { mutableStateOf(false) }

    // ---- FAQ expand state ----
    var expandedFaq by remember { mutableStateOf<Int?>(null) }

    // ===== DIALOGS =====
    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            icon = { Icon(Icons.Default.Logout, null, tint = MaterialTheme.colorScheme.error) },
            title = { Text("Sign Out?") },
            text = { Text("Are you sure you want to sign out of FarmDirect?") },
            confirmButton = {
                Button(
                    onClick = { viewModel.logout(); showLogoutDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Sign Out") }
            },
            dismissButton = { TextButton(onClick = { showLogoutDialog = false }) { Text("Cancel") } }
        )
    }

    when (activeDialog) {
        AccountDialog.PERSONAL_INFO -> PersonalInfoDialog(
            initialName = viewModel.savedName.ifBlank { user?.name ?: "" },
            initialPhone = viewModel.savedPhone.ifBlank { user?.phone ?: "" },
            onDismiss = { activeDialog = AccountDialog.NONE },
            onSave = { name, phone ->
                viewModel.savePersonalInfo(name, phone)
                activeDialog = AccountDialog.NONE
            }
        )
        AccountDialog.CHANGE_PASSWORD -> ChangePasswordDialog(
            onDismiss = { activeDialog = AccountDialog.NONE },
            onSave = { current, newPass ->
                viewModel.changePassword(current, newPass)
                activeDialog = AccountDialog.NONE
            }
        )
        AccountDialog.PAYMENT -> PaymentInfoDialog(
            initialUpi = viewModel.savedUpiId,
            initialCardLast4 = viewModel.savedCardLast4,
            initialCardName = viewModel.savedCardName,
            onDismiss = { activeDialog = AccountDialog.NONE },
            onSave = { upi, last4, name ->
                viewModel.savePaymentInfo(upi, last4, name)
                activeDialog = AccountDialog.NONE
            }
        )
        AccountDialog.SAVED_ADDRESS -> SavedAddressDialog(
            initialAddress = viewModel.savedAddress.ifBlank { user?.address ?: "" },
            onDismiss = { activeDialog = AccountDialog.NONE },
            onSave = { address ->
                viewModel.saveAddress(address)
                activeDialog = AccountDialog.NONE
            }
        )
        AccountDialog.NONE -> {}
    }

    // ===== MAIN CONTENT =====
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
    ) {
        // ---- Profile header ----
        if (user != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primaryContainer,
                                MaterialTheme.colorScheme.background
                            )
                        )
                    )
                    .padding(24.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .size(80.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            user.name.first().toString(),
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            viewModel.savedName.ifBlank { user.name },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        if (user.isVerified) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                Icons.Default.Verified, null,
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Text(
                        user.email,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    RoleBadge(user.role)
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = { activeDialog = AccountDialog.PERSONAL_INFO },
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Icon(Icons.Default.Edit, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Edit Profile")
                    }
                }
            }
        }

        Column(modifier = Modifier.padding(16.dp)) {

            // ===== ACCOUNT SECTION =====
            SettingsSectionHeader("Account")
            SettingsCard {
                SettingsItem(
                    icon = Icons.Default.Person,
                    title = "Personal Information",
                    subtitle = if (viewModel.savedName.isNotBlank()) viewModel.savedName
                               else "Name, phone number",
                    onClick = { activeDialog = AccountDialog.PERSONAL_INFO }
                )
                SettingsDivider()
                SettingsItem(
                    icon = Icons.Default.Lock,
                    title = "Change Password",
                    subtitle = "Update your security credentials",
                    onClick = { activeDialog = AccountDialog.CHANGE_PASSWORD }
                )
                SettingsDivider()
                SettingsItem(
                    icon = Icons.Default.CreditCard,
                    title = "Payment Methods",
                    subtitle = if (viewModel.savedUpiId.isNotBlank()) viewModel.savedUpiId
                               else "Manage UPI, cards, wallets",
                    onClick = { activeDialog = AccountDialog.PAYMENT }
                )
                SettingsDivider()
                SettingsItem(
                    icon = Icons.Default.LocationOn,
                    title = "Saved Addresses",
                    subtitle = if (viewModel.savedAddress.isNotBlank())
                                   viewModel.savedAddress.take(40) + if (viewModel.savedAddress.length > 40) "…" else ""
                               else "Home, work, other locations",
                    onClick = { activeDialog = AccountDialog.SAVED_ADDRESS }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // ===== PREFERENCES =====
            SettingsSectionHeader("Preferences")
            SettingsCard {
                SettingsToggleItem(
                    icon = Icons.Default.Notifications,
                    title = "Push Notifications",
                    subtitle = "Order updates, new products",
                    checked = notificationsEnabled,
                    onToggle = { notificationsEnabled = it }
                )
                SettingsDivider()
                // LOCATION — requests real Android permission
                SettingsToggleItem(
                    icon = Icons.Default.LocationOn,
                    title = "Location Access",
                    subtitle = if (locationGranted) "Granted — weather uses your location"
                               else "Tap to grant for nearby farms & weather",
                    checked = locationGranted,
                    onToggle = { want ->
                        if (want) {
                            // Request both fine + coarse
                            locationPermissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        } else {
                            // Android doesn't allow programmatic revoke — open App Settings directly
                            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                data = Uri.fromParts("package", context.packageName, null)
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            try {
                                context.startActivity(intent)
                                viewModel.showSnackbar("Tap Permissions → Location → Deny to revoke")
                            } catch (e: Exception) {
                                viewModel.showSnackbar("Go to Settings > Apps > FarmDirect > Permissions to revoke")
                            }
                        }
                    }
                )
                SettingsDivider()
                // DARK MODE — persisted via DataStore, re-renders whole theme
                SettingsToggleItem(
                    icon = Icons.Default.DarkMode,
                    title = "Dark Mode",
                    subtitle = if (darkModeEnabled) "Dark theme active" else "Light theme active",
                    checked = darkModeEnabled,
                    onToggle = { viewModel.toggleDarkMode(it) }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // ===== SUPPORT =====
            SettingsSectionHeader("Support")
            SettingsCard {
                // Help & FAQ — expandable inline
                HelpFaqItem(expandedFaq = expandedFaq, onExpand = { expandedFaq = if (expandedFaq == it) null else it })
                SettingsDivider()
                // Contact Support — opens email/phone chooser
                SettingsItem(
                    icon = Icons.Default.ContactSupport,
                    title = "Contact Support",
                    subtitle = "Chat, email or call us",
                    onClick = {
                        val intent = Intent(Intent.ACTION_SENDTO).apply {
                            data = Uri.parse("mailto:support@farmdirect.in")
                            putExtra(Intent.EXTRA_SUBJECT, "FarmDirect Support Request")
                        }
                        try {
                            context.startActivity(Intent.createChooser(intent, "Contact via"))
                        } catch (e: Exception) {
                            viewModel.showSnackbar("No email app found. Email: support@farmdirect.in")
                        }
                    }
                )
                SettingsDivider()
                // Rate App — opens Play Store
                SettingsItem(
                    icon = Icons.Default.RateReview,
                    title = "Rate the App",
                    subtitle = "Share your feedback on Play Store",
                    onClick = {
                        val intent = Intent(Intent.ACTION_VIEW).apply {
                            data = Uri.parse("market://details?id=com.agon.app")
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        try {
                            context.startActivity(intent)
                        } catch (e: Exception) {
                            // Fallback to browser
                            val fallback = Intent(Intent.ACTION_VIEW,
                                Uri.parse("https://play.google.com/store/apps/details?id=com.agon.app"))
                            fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            try { context.startActivity(fallback) } catch (ex: Exception) {
                                viewModel.showSnackbar("Could not open Play Store")
                            }
                        }
                    }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // ===== LEGAL =====
            SettingsSectionHeader("Legal")
            SettingsCard {
                SettingsItem(
                    icon = Icons.Default.PrivacyTip,
                    title = "Privacy Policy",
                    subtitle = "How we handle your data",
                    onClick = {
                        val intent = Intent(Intent.ACTION_VIEW,
                            Uri.parse("https://farmdirect.in/privacy"))
                        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        try { context.startActivity(intent) } catch (e: Exception) {
                            viewModel.showSnackbar("Could not open browser")
                        }
                    }
                )
                SettingsDivider()
                SettingsItem(
                    icon = Icons.Default.Description,
                    title = "Terms of Service",
                    subtitle = "Usage terms and conditions",
                    onClick = {
                        val intent = Intent(Intent.ACTION_VIEW,
                            Uri.parse("https://farmdirect.in/terms"))
                        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        try { context.startActivity(intent) } catch (e: Exception) {
                            viewModel.showSnackbar("Could not open browser")
                        }
                    }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Version card
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Default.Grass, null,
                        tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("FarmDirect v1.0.0",
                        style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Text("Connecting Farmers & Consumers",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = { showLogoutDialog = true },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.error
                )
            ) {
                Icon(Icons.Default.Logout, null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Sign Out", style = MaterialTheme.typography.titleSmall)
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

// ===== HELP & FAQ INLINE EXPANDABLE =====
@Composable
fun HelpFaqItem(expandedFaq: Int?, onExpand: (Int) -> Unit) {
    val faqs = listOf(
        "How do I order?" to "Browse the Marketplace, add items to cart, then tap Checkout. Choose your address and payment method.",
        "When will I get my order?" to "Typical delivery is within 24 hours. A local volunteer picks up from the farm and delivers to you.",
        "How much do farmers earn?" to "Farmers receive 85% of your payment directly. Traditional middlemen only pass on 30%.",
        "Can I cancel an order?" to "Yes, orders in Pending or Confirmed status can be cancelled from the Orders tab.",
        "How do I become a volunteer?" to "Register with the Volunteer role. Accept delivery tasks from the Volunteer Hub tab."
    )

    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onExpand(-1) }  // -1 = toggle the FAQ section header
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Help, null,
                    tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Help & FAQ", style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold)
                Text("Common questions answered",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(
                if (expandedFaq == -1) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                null, tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        AnimatedVisibility(
            visible = expandedFaq == -1,
            enter = expandVertically(),
            exit = shrinkVertically()
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 12.dp)) {
                faqs.forEachIndexed { idx, (q, a) ->
                    FaqItem(
                        question = q,
                        answer = a,
                        isExpanded = expandedFaq == idx,
                        onClick = { onExpand(idx) }
                    )
                    if (idx < faqs.size - 1) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }
    }
}

@Composable
fun FaqItem(question: String, answer: String, isExpanded: Boolean, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                question,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            Icon(
                if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                null,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        AnimatedVisibility(visible = isExpanded, enter = expandVertically(), exit = shrinkVertically()) {
            Text(
                answer,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
    }
}

// ===== ACCOUNT DIALOGS =====

@Composable
fun PersonalInfoDialog(
    initialName: String,
    initialPhone: String,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var phone by remember { mutableStateOf(initialPhone) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(20.dp),
        icon = { Icon(Icons.Default.Person, null, tint = MaterialTheme.colorScheme.primary) },
        title = { Text("Personal Information", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Full Name") },
                    leadingIcon = { Icon(Icons.Default.Person, null) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Phone Number") },
                    leadingIcon = { Icon(Icons.Default.Phone, null) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
                )
                // Info note
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Info, null,
                        modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Saved securely on your device",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { if (name.isNotBlank()) onSave(name, phone) },
                shape = RoundedCornerShape(10.dp)
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun ChangePasswordDialog(
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var currentPass by remember { mutableStateOf("") }
    var newPass by remember { mutableStateOf("") }
    var confirmPass by remember { mutableStateOf("") }
    var currentVisible by remember { mutableStateOf(false) }
    var newVisible by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(20.dp),
        icon = { Icon(Icons.Default.Lock, null, tint = MaterialTheme.colorScheme.primary) },
        title = { Text("Change Password", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = currentPass,
                    onValueChange = { currentPass = it; error = "" },
                    label = { Text("Current Password") },
                    leadingIcon = { Icon(Icons.Default.Lock, null) },
                    trailingIcon = {
                        IconButton(onClick = { currentVisible = !currentVisible }) {
                            Icon(if (currentVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility, null)
                        }
                    },
                    visualTransformation = if (currentVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )
                OutlinedTextField(
                    value = newPass,
                    onValueChange = { newPass = it; error = "" },
                    label = { Text("New Password") },
                    leadingIcon = { Icon(Icons.Default.LockOpen, null) },
                    trailingIcon = {
                        IconButton(onClick = { newVisible = !newVisible }) {
                            Icon(if (newVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility, null)
                        }
                    },
                    visualTransformation = if (newVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )
                OutlinedTextField(
                    value = confirmPass,
                    onValueChange = { confirmPass = it; error = "" },
                    label = { Text("Confirm New Password") },
                    leadingIcon = { Icon(Icons.Default.LockReset, null) },
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )
                if (error.isNotBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.errorContainer)
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Warning, null,
                            modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.error)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(error, style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error)
                    }
                }
                // Password strength hint
                if (newPass.isNotBlank()) {
                    val strength = when {
                        newPass.length >= 12 && newPass.any { it.isDigit() } && newPass.any { !it.isLetterOrDigit() } -> "Strong"
                        newPass.length >= 8 -> "Medium"
                        else -> "Weak"
                    }
                    val (color, icon) = when (strength) {
                        "Strong" -> Pair(Color(0xFF2E9E45), Icons.Default.CheckCircle)
                        "Medium" -> Pair(Color(0xFFE67E22), Icons.Default.Warning)
                        else -> Pair(MaterialTheme.colorScheme.error, Icons.Default.Cancel)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(icon, null, modifier = Modifier.size(14.dp), tint = color)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Password strength: $strength",
                            style = MaterialTheme.typography.labelSmall, color = color)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        currentPass.isBlank() -> error = "Enter your current password"
                        newPass.length < 8 -> error = "New password must be at least 8 characters"
                        newPass != confirmPass -> error = "Passwords do not match"
                        else -> onSave(currentPass, newPass)
                    }
                },
                shape = RoundedCornerShape(10.dp)
            ) { Text("Update Password") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun PaymentInfoDialog(
    initialUpi: String,
    initialCardLast4: String,
    initialCardName: String,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit
) {
    var upiId by remember { mutableStateOf(initialUpi) }
    var cardLast4 by remember { mutableStateOf(initialCardLast4) }
    var cardName by remember { mutableStateOf(initialCardName) }
    var selectedTab by remember { mutableStateOf(0) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(20.dp),
        icon = { Icon(Icons.Default.CreditCard, null, tint = MaterialTheme.colorScheme.primary) },
        title = { Text("Payment Methods", fontWeight = FontWeight.Bold) },
        text = {
            Column {
                TabRow(selectedTabIndex = selectedTab) {
                    Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 },
                        text = { Text("UPI") })
                    Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 },
                        text = { Text("Card") })
                }
                Spacer(modifier = Modifier.height(16.dp))
                when (selectedTab) {
                    0 -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = upiId,
                            onValueChange = { upiId = it },
                            label = { Text("UPI ID") },
                            leadingIcon = { Icon(Icons.Default.AccountBalance, null) },
                            placeholder = { Text("yourname@upi") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            singleLine = true
                        )
                        Text("Supports: Google Pay, PhonePe, Paytm, BHIM",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    1 -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = cardLast4,
                            onValueChange = { if (it.length <= 4) cardLast4 = it },
                            label = { Text("Last 4 digits of card") },
                            leadingIcon = { Icon(Icons.Default.CreditCard, null) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                        )
                        OutlinedTextField(
                            value = cardName,
                            onValueChange = { cardName = it },
                            label = { Text("Name on card") },
                            leadingIcon = { Icon(Icons.Default.Person, null) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            singleLine = true
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Security, null,
                                modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Only last 4 digits stored. Full card details never saved.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(upiId, cardLast4, cardName) },
                shape = RoundedCornerShape(10.dp)
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun SavedAddressDialog(
    initialAddress: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var address by remember { mutableStateOf(initialAddress) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(20.dp),
        icon = { Icon(Icons.Default.Home, null, tint = MaterialTheme.colorScheme.primary) },
        title = { Text("Saved Address", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Full Address") },
                    leadingIcon = { Icon(Icons.Default.LocationOn, null) },
                    placeholder = { Text("House No., Street, Area, City, PIN") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    minLines = 3,
                    maxLines = 5
                )
                // Quick fill buttons
                Text("Quick fill:", style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Home", "Work", "Other").forEach { label ->
                        AssistChip(
                            onClick = { },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                            leadingIcon = {
                                Icon(
                                    when (label) {
                                        "Home" -> Icons.Default.Home
                                        "Work" -> Icons.Default.Work
                                        else -> Icons.Default.Place
                                    },
                                    null, modifier = Modifier.size(14.dp)
                                )
                            }
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Info, null,
                        modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("This address will be auto-filled at checkout",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { if (address.isNotBlank()) onSave(address) },
                shape = RoundedCornerShape(10.dp)
            ) { Text("Save Address") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

// ===== SHARED COMPOSABLES (unchanged) =====

@Composable
fun RoleBadge(role: UserRole) {
    val (color, label, icon) = when (role) {
        UserRole.FARMER -> Triple(Color(0xFF2E9E45), "Farmer", Icons.Default.Grass)
        UserRole.CONSUMER -> Triple(Color(0xFF1B5CD4), "Consumer", Icons.Default.ShoppingCart)
        UserRole.VOLUNTEER -> Triple(Color(0xFFE67E22), "Volunteer", Icons.Default.DirectionsBike)
        UserRole.ADMIN -> Triple(Color(0xFF9C27B0), "Admin", Icons.Default.AdminPanelSettings)
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(color.copy(alpha = 0.15f))
            .padding(horizontal = 12.dp, vertical = 5.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, modifier = Modifier.size(14.dp), tint = color)
            Spacer(modifier = Modifier.width(4.dp))
            Text(label, style = MaterialTheme.typography.labelMedium,
                color = color, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun SettingsSectionHeader(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(bottom = 8.dp, start = 4.dp)
    )
}

@Composable
fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(1.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth(), content = content)
    }
}

@Composable
fun SettingsItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.Default.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun SettingsToggleItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onToggle: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onToggle)
    }
}

@Composable
fun SettingsDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 16.dp),
        color = MaterialTheme.colorScheme.outlineVariant
    )
}
