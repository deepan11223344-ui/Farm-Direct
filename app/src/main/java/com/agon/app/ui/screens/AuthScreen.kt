package com.agon.app.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.agon.app.R
import com.agon.app.data.models.UserRole
import com.agon.app.viewmodel.AppViewModel
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthScreen(viewModel: AppViewModel) {
    var isLogin by remember { mutableStateOf(true) }
    val focusManager = LocalFocusManager.current

    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(R.drawable.farmer_bg),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        Box(
            modifier = Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    colors = listOf(Color(0x88000000), Color(0xDD1A2E1A), Color(0xFF0D1F0D))
                )
            )
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(56.dp))
            // Logo
            Box(
                modifier = Modifier.size(80.dp).clip(CircleShape).background(Color(0xFF2E9E45)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Grass, null, tint = Color.White, modifier = Modifier.size(48.dp))
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text("FarmDirect", style = MaterialTheme.typography.headlineLarge,
                color = Color.White, fontWeight = FontWeight.ExtraBold)
            Text("Farm Fresh, Fairly Priced", style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFB8E6B8), textAlign = TextAlign.Center)
            Spacer(modifier = Modifier.height(28.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(8.dp)
            ) {
                Column(modifier = Modifier.padding(24.dp)) {
                    // Tab switcher
                    Row(
                        modifier = Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(4.dp)
                    ) {
                        listOf("Sign In" to true, "Register" to false).forEach { (label, loginTab) ->
                            Box(
                                modifier = Modifier.weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (isLogin == loginTab) MaterialTheme.colorScheme.primary
                                        else Color.Transparent
                                    )
                                    .clickable { isLogin = loginTab; viewModel.clearAuthError() }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(label,
                                    color = if (isLogin == loginTab) MaterialTheme.colorScheme.onPrimary
                                            else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = if (isLogin == loginTab) FontWeight.Bold else FontWeight.Normal,
                                    style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(20.dp))

                    AnimatedContent(targetState = isLogin, label = "auth_form") { login ->
                        if (login) {
                            LoginForm(viewModel = viewModel, focusManager = focusManager)
                        } else {
                            RegisterForm(viewModel = viewModel, focusManager = focusManager)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

// ===== LOGIN FORM — only registered users can sign in =====
@Composable
fun LoginForm(viewModel: AppViewModel, focusManager: androidx.compose.ui.focus.FocusManager) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var selectedRole by remember { mutableStateOf(UserRole.CONSUMER) }

    val authError = viewModel.authError
    val isLoading = viewModel.isAuthLoading

    Column {
        Text("Select your role:", style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface)
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                Triple(UserRole.CONSUMER, "Consumer", Icons.Default.ShoppingCart),
                Triple(UserRole.FARMER, "Farmer", Icons.Default.Grass),
                Triple(UserRole.VOLUNTEER, "Volunteer", Icons.Default.DirectionsBike)
            ).forEach { (role, label, icon) ->
                RoleChip(role = role, label = label, icon = icon,
                    selected = selectedRole == role, onClick = { selectedRole = role })
            }
        }
        Spacer(modifier = Modifier.height(14.dp))

        AuthTextField(
            value = email, onValueChange = { email = it },
            label = "Registered Email", icon = Icons.Default.Email,
            keyboardType = KeyboardType.Email, imeAction = ImeAction.Next,
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })
        )
        Spacer(modifier = Modifier.height(12.dp))
        AuthTextField(
            value = password, onValueChange = { password = it },
            label = "Password", icon = Icons.Default.Lock,
            keyboardType = KeyboardType.Password,
            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            imeAction = ImeAction.Done,
            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
            trailingIcon = {
                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                    Icon(if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility, null)
                }
            }
        )

        AnimatedVisibility(visible = authError.isNotBlank()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.errorContainer)
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Warning, null,
                    tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                Text(authError, color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall)
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
        Button(
            onClick = { viewModel.login(email, password, selectedRole) },
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(14.dp),
            enabled = !isLoading
        ) {
            if (isLoading) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp),
                    color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
            } else {
                Text("Sign In", style = MaterialTheme.typography.titleMedium)
            }
        }
        TextButton(onClick = {}, modifier = Modifier.fillMaxWidth()) {
            Text("Forgot Password?", color = MaterialTheme.colorScheme.primary)
        }
    }
}

// ===== REGISTER FORM — OTP verification for phone =====
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegisterForm(viewModel: AppViewModel, focusManager: androidx.compose.ui.focus.FocusManager) {
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var selectedRole by remember { mutableStateOf(UserRole.CONSUMER) }

    // OTP state
    var otpSent by remember { mutableStateOf(false) }
    var otpVerified by remember { mutableStateOf(false) }
    var enteredOtp by remember { mutableStateOf("") }
    var otpError by remember { mutableStateOf("") }
    var otpCountdown by remember { mutableStateOf(0) }
    var demoOtp by remember { mutableStateOf("") }  // shown on screen for demo

    val authError = viewModel.authError
    val isLoading = viewModel.isAuthLoading

    // Countdown timer for OTP
    LaunchedEffect(otpSent, otpCountdown) {
        if (otpSent && otpCountdown > 0) {
            delay(1000L)
            otpCountdown -= 1
        }
    }

    Column {
        // Name
        AuthTextField(value = name, onValueChange = { name = it },
            label = "Full Name *", icon = Icons.Default.Person,
            imeAction = ImeAction.Next,
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }))
        Spacer(modifier = Modifier.height(10.dp))

        // Email
        AuthTextField(value = email, onValueChange = { email = it },
            label = "Email Address *", icon = Icons.Default.Email,
            keyboardType = KeyboardType.Email, imeAction = ImeAction.Next,
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }))
        Spacer(modifier = Modifier.height(10.dp))

        // Phone + OTP
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = phone,
                onValueChange = {
                    if (it.length <= 10 && it.all { c -> c.isDigit() }) {
                        phone = it
                        otpSent = false
                        otpVerified = false
                        otpError = ""
                        demoOtp = ""
                    }
                },
                label = { Text("Mobile Number *") },
                leadingIcon = {
                    Row(verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(start = 8.dp)) {
                        Text("+91", style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary)
                    }
                },
                trailingIcon = {
                    if (otpVerified) {
                        Icon(Icons.Default.CheckCircle, null,
                            tint = Color(0xFF2E9E45), modifier = Modifier.size(20.dp))
                    }
                },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                isError = otpError.isNotBlank() && !otpVerified
            )
            Button(
                onClick = {
                    if (phone.length == 10 && phone.matches(Regex("[6-9]\\d{9}"))) {
                        viewModel.sendOtp(phone) { otp ->
                            demoOtp = otp
                            otpSent = true
                            otpCountdown = 30
                            otpError = ""
                            enteredOtp = ""
                        }
                    } else {
                        otpError = "Enter valid 10-digit number"
                    }
                },
                enabled = phone.length == 10 && !otpVerified && otpCountdown == 0,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp)
            ) {
                Text(
                    text = when {
                        otpVerified -> "✓ Done"
                        otpCountdown > 0 -> "${otpCountdown}s"
                        else -> "Send OTP"
                    },
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }

        // OTP input section
        AnimatedVisibility(visible = otpSent && !otpVerified) {
            Column(modifier = Modifier.padding(top = 10.dp)) {
                // Demo OTP display (in production this comes via SMS)
                if (demoOtp.isNotBlank()) {
                    Card(
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f))
                    ) {
                        Row(modifier = Modifier.fillMaxWidth().padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Sms, null,
                                tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Demo OTP (SMS in production): ",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(demoOtp, style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.tertiary)
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }

                // Countdown bar
                if (otpCountdown > 0) {
                    LinearProgressIndicator(
                        progress = { otpCountdown / 30f },
                        modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
                        color = if (otpCountdown > 10) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("OTP expires in ${otpCountdown}s",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (otpCountdown > 10) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
                    Spacer(modifier = Modifier.height(8.dp))
                } else {
                    Text("OTP expired. Tap 'Send OTP' to resend.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error)
                    Spacer(modifier = Modifier.height(8.dp))
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = enteredOtp,
                        onValueChange = { if (it.length <= 6 && it.all { c -> c.isDigit() }) enteredOtp = it },
                        label = { Text("Enter 6-digit OTP") },
                        leadingIcon = { Icon(Icons.Default.Pin, null) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        isError = otpError.isNotBlank()
                    )
                    Button(
                        onClick = {
                            viewModel.verifyOtp(phone, enteredOtp) { success, error ->
                                if (success) {
                                    otpVerified = true
                                    otpError = ""
                                } else {
                                    otpError = error
                                }
                            }
                        },
                        enabled = enteredOtp.length == 6 && otpCountdown > 0,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp)
                    ) { Text("Verify", style = MaterialTheme.typography.labelMedium) }
                }
                if (otpError.isNotBlank()) {
                    Text(otpError, color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(top = 4.dp))
                }
            }
        }

        // Verified badge
        AnimatedVisibility(visible = otpVerified) {
            Row(modifier = Modifier.padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.CheckCircle, null,
                    tint = Color(0xFF2E9E45), modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Phone number verified!", color = Color(0xFF2E9E45),
                    style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Role selector
        Text("I am a:", style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface)
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                Triple(UserRole.CONSUMER, "Consumer", Icons.Default.ShoppingCart),
                Triple(UserRole.FARMER, "Farmer", Icons.Default.Grass),
                Triple(UserRole.VOLUNTEER, "Volunteer", Icons.Default.DirectionsBike)
            ).forEach { (role, label, icon) ->
                RoleChip(role = role, label = label, icon = icon,
                    selected = selectedRole == role, onClick = { selectedRole = role })
            }
        }

        // Multi-role info
        Card(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            shape = RoundedCornerShape(10.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f))
        ) {
            Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Info, null,
                    modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Same email can be used to register as multiple roles.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Password
        AuthTextField(
            value = password, onValueChange = { password = it },
            label = "Password (min 8 chars) *", icon = Icons.Default.Lock,
            keyboardType = KeyboardType.Password,
            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            imeAction = ImeAction.Next,
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
            trailingIcon = {
                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                    Icon(if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility, null)
                }
            }
        )
        Spacer(modifier = Modifier.height(10.dp))
        AuthTextField(
            value = confirmPassword, onValueChange = { confirmPassword = it },
            label = "Confirm Password *", icon = Icons.Default.LockReset,
            keyboardType = KeyboardType.Password,
            visualTransformation = PasswordVisualTransformation(),
            imeAction = ImeAction.Done,
            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
        )

        // Auth error
        AnimatedVisibility(visible = authError.isNotBlank()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.errorContainer)
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Warning, null,
                    tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                Text(authError, color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall)
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
        Button(
            onClick = {
                when {
                    !otpVerified -> viewModel.showSnackbar("Please verify your phone number first")
                    password != confirmPassword -> viewModel.showSnackbar("Passwords do not match")
                    else -> viewModel.register(name, email, password, phone, selectedRole)
                }
            },
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(14.dp),
            enabled = !isLoading
        ) {
            if (isLoading) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp),
                    color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
            } else {
                Text("Create Account", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
fun AuthTextField(
    value: String, onValueChange: (String) -> Unit,
    label: String, icon: ImageVector,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailingIcon: @Composable (() -> Unit)? = null
) {
    OutlinedTextField(
        value = value, onValueChange = onValueChange,
        label = { Text(label) },
        leadingIcon = { Icon(icon, null) },
        trailingIcon = trailingIcon,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
        keyboardActions = keyboardActions,
        visualTransformation = visualTransformation,
        singleLine = true
    )
}

@Composable
fun RowScope.RoleChip(
    role: UserRole, label: String, icon: ImageVector,
    selected: Boolean, onClick: () -> Unit
) {
    Surface(
        modifier = Modifier.weight(1f).clickable { onClick() },
        shape = RoundedCornerShape(10.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceVariant,
        border = if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null
    ) {
        Column(modifier = Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, null,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp))
            Text(label, style = MaterialTheme.typography.labelSmall,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center)
        }
    }
}
