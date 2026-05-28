package com.agon.app.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.agon.app.data.models.Product
import com.agon.app.viewmodel.AppViewModel
import kotlinx.coroutines.launch

// ===== SUPPORT CONTACT =====
private const val SUPPORT_EMAIL = "deepan11223344@gmail.com"
private const val SUPPORT_PHONE = "9150450767"

// ===== CHAT MESSAGE MODEL =====
data class ChatMessage(
    val id: String = System.currentTimeMillis().toString(),
    val text: String,
    val isUser: Boolean,
    val isTyping: Boolean = false,
    val quickReplies: List<String> = emptyList(),
    val showComplaintBox: Boolean = false,
    val products: List<Product> = emptyList()
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatBotScreen(viewModel: AppViewModel, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val focusManager = LocalFocusManager.current

    var inputText by remember { mutableStateOf("") }
    var showComplaintBox by remember { mutableStateOf(false) }
    var complaintText by remember { mutableStateOf("") }
    var complaintSent by remember { mutableStateOf(false) }

    val messages = remember {
        mutableStateListOf(
            ChatMessage(
                text = "👋 Hi! I'm FarmBot, your FarmDirect assistant!\n\n" +
                       "I can help you with:\n" +
                       "🥦 Vegetables, 🍎 Fruits, 🌾 Grains, 🥛 Dairy, 🌶️ Spices, 🌿 Herbs\n\n" +
                       "Ask me about product rates, quality, availability or buy directly!",
                isUser = false,
                quickReplies = listOf("Vegetables", "Fruits", "Grains", "Dairy", "Spices", "Raise Complaint")
            )
        )
    }

    // Auto-scroll to bottom
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    fun sendMessage(text: String) {
        if (text.isBlank()) return
        val userMsg = ChatMessage(text = text, isUser = true)
        messages.add(userMsg)
        inputText = ""
        focusManager.clearFocus()

        // Show typing indicator
        val typingId = "typing_${System.currentTimeMillis()}"
        messages.add(ChatMessage(id = typingId, text = "...", isUser = false, isTyping = true))

        scope.launch {
            kotlinx.coroutines.delay(800)
            val idx = messages.indexOfFirst { it.id == typingId }
            if (idx >= 0) messages.removeAt(idx)

            val response = generateBotResponse(text, viewModel.products)
            messages.add(response)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(36.dp).clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.SmartToy, null,
                                tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("FarmBot", style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(Color(0xFF2E9E45)))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Online", style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF2E9E45))
                            }
                        }
                    }
                },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, null) } },
                actions = {
                    IconButton(onClick = {
                        messages.clear()
                        messages.add(ChatMessage(
                            text = "Chat cleared! How can I help you?",
                            isUser = false,
                            quickReplies = listOf("Vegetables", "Fruits", "Grains", "Dairy", "Spices", "Raise Complaint")
                        ))
                    }) { Icon(Icons.Default.Refresh, null) }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            // Messages list
            LazyColumn(
                modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
                state = listState,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                items(messages, key = { it.id }) { msg ->
                    ChatBubble(
                        message = msg,
                        onQuickReply = { sendMessage(it) },
                        onComplaint = { showComplaintBox = true },
                        onAddToCart = { product -> viewModel.addToCart(product) }
                    )
                }
            }

            // Complaint box
            AnimatedVisibility(visible = showComplaintBox && !complaintSent) {
                Card(modifier = Modifier.fillMaxWidth().padding(12.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f))) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.ReportProblem, null,
                                tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Raise a Complaint", style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("📧 $SUPPORT_EMAIL\n📞 $SUPPORT_PHONE",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = complaintText, onValueChange = { complaintText = it },
                            label = { Text("Describe your issue") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            minLines = 3, maxLines = 5
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { showComplaintBox = false },
                                modifier = Modifier.weight(1f), shape = RoundedCornerShape(10.dp)) {
                                Text("Cancel")
                            }
                            Button(
                                onClick = {
                                    if (complaintText.isNotBlank()) {
                                        complaintSent = true
                                        showComplaintBox = false
                                        messages.add(ChatMessage(
                                            text = "✅ Your complaint has been submitted!\n\n" +
                                                   "Our team will contact you at:\n" +
                                                   "📧 $SUPPORT_EMAIL\n📞 $SUPPORT_PHONE\n\n" +
                                                   "Complaint: \"$complaintText\"\n\n" +
                                                   "We'll respond within 24 hours.",
                                            isUser = false,
                                            quickReplies = listOf("Thank you", "Ask something else")
                                        ))
                                        complaintText = ""
                                    }
                                },
                                modifier = Modifier.weight(1f), shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                            ) { Text("Submit") }
                        }
                    }
                }
            }

            // Input bar
            Surface(shadowElevation = 8.dp) {
                Row(modifier = Modifier.fillMaxWidth().padding(8.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = inputText, onValueChange = { inputText = it },
                        placeholder = { Text("Ask about products, prices, quality...") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(24.dp),
                        maxLines = 4,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { sendMessage(inputText) })
                    )
                    FloatingActionButton(
                        onClick = { sendMessage(inputText) },
                        modifier = Modifier.size(48.dp),
                        containerColor = MaterialTheme.colorScheme.primary
                    ) {
                        Icon(Icons.Default.Send, null, tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun ChatBubble(
    message: ChatMessage,
    onQuickReply: (String) -> Unit,
    onComplaint: () -> Unit,
    onAddToCart: (Product) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (message.isUser) Alignment.End else Alignment.Start
    ) {
        if (!message.isUser) {
            Row(verticalAlignment = Alignment.Top) {
                Box(modifier = Modifier.size(28.dp).clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.SmartToy, null,
                        tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                }
                Spacer(modifier = Modifier.width(6.dp))
                Column {
                    Card(shape = RoundedCornerShape(4.dp, 16.dp, 16.dp, 16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                        if (message.isTyping) {
                            Row(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                repeat(3) { i ->
                                    val alpha by animateFloatWithDelay(i * 200)
                                    Box(modifier = Modifier.size(8.dp).clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = alpha)))
                                }
                            }
                        } else {
                            Text(message.text, modifier = Modifier.padding(12.dp),
                                style = MaterialTheme.typography.bodyMedium)
                        }
                    }

                    // Product cards from bot
                    if (message.products.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        message.products.take(3).forEach { product ->
                            ProductChatCard(product = product, onAddToCart = onAddToCart)
                            Spacer(modifier = Modifier.height(4.dp))
                        }
                    }

                    // Quick reply chips
                    if (message.quickReplies.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        androidx.compose.foundation.lazy.LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(message.quickReplies) { reply ->
                                AssistChip(
                                    onClick = {
                                        if (reply == "Raise Complaint") onComplaint()
                                        else onQuickReply(reply)
                                    },
                                    label = { Text(reply, style = MaterialTheme.typography.labelSmall) },
                                    leadingIcon = {
                                        Icon(when (reply) {
                                            "Vegetables" -> Icons.Default.Grass
                                            "Fruits" -> Icons.Default.EmojiNature
                                            "Grains" -> Icons.Default.Grain
                                            "Dairy" -> Icons.Default.LocalDrink
                                            "Spices" -> Icons.Default.LocalFireDepartment
                                            "Raise Complaint" -> Icons.Default.ReportProblem
                                            else -> Icons.Default.Chat
                                        }, null, modifier = Modifier.size(14.dp))
                                    }
                                )
                            }
                        }
                    }
                }
            }
        } else {
            Card(shape = RoundedCornerShape(16.dp, 4.dp, 16.dp, 16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)) {
                Text(message.text, modifier = Modifier.padding(12.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimary)
            }
        }
    }
}

@Composable
fun ProductChatCard(product: Product, onAddToCart: (Product) -> Unit) {
    Card(shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(2.dp)) {
        Row(modifier = Modifier.fillMaxWidth().padding(10.dp),
            verticalAlignment = Alignment.CenterVertically) {
            coil3.compose.AsyncImage(
                model = product.images.firstOrNull(),
                contentDescription = product.name,
                modifier = Modifier.size(48.dp).clip(RoundedCornerShape(8.dp)),
                contentScale = androidx.compose.ui.layout.ContentScale.Crop
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(product.name, style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold)
                Text("₹${product.price.toInt()}/${product.unit} • ${product.farmerName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (product.isOrganic) {
                    Text("🌿 Organic", style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF2E9E45))
                }
            }
            Button(onClick = { onAddToCart(product) },
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier.height(32.dp)) {
                Text("Add", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
fun animateFloatWithDelay(delayMs: Int): State<Float> {
    val infiniteTransition = rememberInfiniteTransition(label = "typing")
    return infiniteTransition.animateFloat(
        initialValue = 0.3f, targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 600, delayMillis = delayMs),
            repeatMode = RepeatMode.Reverse
        ), label = "dot_$delayMs"
    )
}

// ===== BOT RESPONSE ENGINE — fully local, no API needed =====
fun generateBotResponse(input: String, allProducts: List<Product>): ChatMessage {
    val lower = input.lowercase().trim()

    // Complaint keywords
    if (lower.contains("complaint") || lower.contains("complain") || lower.contains("issue") ||
        lower.contains("problem") || lower.contains("report") || lower.contains("contact support")) {
        return ChatMessage(
            text = "I'm sorry to hear you're having an issue! 😔\n\n" +
                   "To raise a complaint, please contact our support team:\n\n" +
                   "📧 Email: $SUPPORT_EMAIL\n" +
                   "📞 Phone: $SUPPORT_PHONE\n\n" +
                   "Or use the complaint box below to describe your issue and we'll get back to you within 24 hours.",
            isUser = false,
            showComplaintBox = true,
            quickReplies = listOf("Raise Complaint", "Go Back")
        )
    }

    // Greeting
    if (lower.matches(Regex("(hi|hello|hey|namaste|hii|helo).*"))) {
        return ChatMessage(
            text = "Hello! 👋 Welcome to FarmDirect!\n\nI can help you find fresh produce, check prices, and place orders. What are you looking for today?",
            isUser = false,
            quickReplies = listOf("Vegetables", "Fruits", "Grains", "Dairy", "Spices", "Herbs")
        )
    }

    // Thank you
    if (lower.contains("thank") || lower.contains("thanks") || lower.contains("ok") || lower.contains("great")) {
        return ChatMessage(
            text = "You're welcome! 😊 Happy to help. Is there anything else you'd like to know?",
            isUser = false,
            quickReplies = listOf("Show more products", "Raise Complaint", "Nothing, thanks")
        )
    }

    // Buy / order keywords
    if (lower.contains("buy") || lower.contains("order") || lower.contains("purchase") || lower.contains("add to cart")) {
        val keyword = extractProductKeyword(lower)
        val matched = if (keyword != null) allProducts.filter {
            it.name.lowercase().contains(keyword) || it.tags.any { t -> t.lowercase().contains(keyword) }
        } else allProducts.take(3)
        return if (matched.isNotEmpty()) {
            ChatMessage(
                text = "Here are the available products for you to buy. Tap 'Add' to add to your cart! 🛒",
                isUser = false,
                products = matched.take(3),
                quickReplies = listOf("View all", "Checkout", "Something else")
            )
        } else {
            ChatMessage(
                text = "I couldn't find that product right now. Try browsing the Marketplace tab for all available products!",
                isUser = false,
                quickReplies = listOf("Show all products", "Raise Complaint")
            )
        }
    }

    // Vegetables
    if (lower.contains("vegetable") || lower.contains("veggie") || lower.contains("veg") ||
        lower.contains("tomato") || lower.contains("spinach") || lower.contains("pepper") ||
        lower.contains("onion") || lower.contains("potato") || lower.contains("carrot")) {
        val vegs = allProducts.filter { it.category.name == "VEGETABLES" }
        return ChatMessage(
            text = "🥦 **Fresh Vegetables** from our farmers:\n\n" +
                   vegs.take(4).joinToString("\n") {
                       "• ${it.name} — ₹${it.price.toInt()}/${it.unit} (${it.farmLocation})" +
                       if (it.isOrganic) " 🌿 Organic" else ""
                   } +
                   "\n\n✅ All harvested fresh, delivered within 24 hours!\n" +
                   "💰 Save up to 38% vs market price!",
            isUser = false,
            products = vegs.take(3),
            quickReplies = listOf("Buy Tomatoes", "Buy Spinach", "More veggies", "Fruits")
        )
    }

    // Fruits
    if (lower.contains("fruit") || lower.contains("mango") || lower.contains("apple") ||
        lower.contains("banana") || lower.contains("orange") || lower.contains("grape")) {
        val fruits = allProducts.filter { it.category.name == "FRUITS" }
        return ChatMessage(
            text = "🍎 **Fresh Fruits** from our farms:\n\n" +
                   fruits.take(4).joinToString("\n") {
                       "• ${it.name} — ₹${it.price.toInt()}/${it.unit} (${it.farmLocation})" +
                       if (it.isOrganic) " 🌿 Organic" else ""
                   } +
                   "\n\n🌟 Premium quality, naturally ripened!\n" +
                   "💰 Save up to 36% vs market price!",
            isUser = false,
            products = fruits.take(3),
            quickReplies = listOf("Buy Mangoes", "More fruits", "Vegetables", "Dairy")
        )
    }

    // Grains
    if (lower.contains("grain") || lower.contains("rice") || lower.contains("wheat") ||
        lower.contains("atta") || lower.contains("flour") || lower.contains("dal") || lower.contains("lentil")) {
        val grains = allProducts.filter { it.category.name == "GRAINS" }
        return ChatMessage(
            text = "🌾 **Grains & Cereals** from our farmers:\n\n" +
                   grains.take(4).joinToString("\n") {
                       "• ${it.name} — ₹${it.price.toInt()}/${it.unit} (${it.farmLocation})"
                   } +
                   "\n\n🏆 Stone-ground, heritage varieties!\n" +
                   "No bleaching, no additives — pure nutrition.",
            isUser = false,
            products = grains.take(3),
            quickReplies = listOf("Buy Rice", "Buy Wheat", "More grains", "Spices")
        )
    }

    // Dairy
    if (lower.contains("dairy") || lower.contains("milk") || lower.contains("curd") ||
        lower.contains("paneer") || lower.contains("ghee") || lower.contains("butter") || lower.contains("cheese")) {
        val dairy = allProducts.filter { it.category.name == "DAIRY" }
        return ChatMessage(
            text = "🥛 **Fresh Dairy Products**:\n\n" +
                   dairy.take(4).joinToString("\n") {
                       "• ${it.name} — ₹${it.price.toInt()}/${it.unit} (${it.farmLocation})" +
                       if (it.isOrganic) " 🌿 A2 Organic" else ""
                   } +
                   "\n\n🐄 From grass-fed cows, no hormones!\n" +
                   "Delivered fresh daily from the farm.",
            isUser = false,
            products = dairy.take(3),
            quickReplies = listOf("Buy Milk", "More dairy", "Vegetables", "Fruits")
        )
    }

    // Spices
    if (lower.contains("spice") || lower.contains("masala") || lower.contains("cardamom") ||
        lower.contains("pepper") || lower.contains("turmeric") || lower.contains("cumin") ||
        lower.contains("coriander") || lower.contains("chilli") || lower.contains("chili")) {
        val spices = allProducts.filter { it.category.name == "SPICES" }
        return ChatMessage(
            text = "🌶️ **Premium Spices** from Kerala & India:\n\n" +
                   spices.take(4).joinToString("\n") {
                       "• ${it.name} — ₹${it.price.toInt()}/${it.unit} (${it.farmLocation})" +
                       if (it.isOrganic) " 🌿 Organic" else ""
                   } +
                   "\n\n✨ Hand-picked at peak ripeness!\n" +
                   "Maximum aroma & flavor guaranteed.",
            isUser = false,
            products = spices.take(3),
            quickReplies = listOf("Buy Cardamom", "More spices", "Herbs", "Grains")
        )
    }

    // Herbs
    if (lower.contains("herb") || lower.contains("mint") || lower.contains("basil") ||
        lower.contains("coriander leaf") || lower.contains("curry leaf") || lower.contains("tulsi")) {
        val herbs = allProducts.filter { it.category.name == "HERBS" }
        val response = if (herbs.isEmpty()) {
            "🌿 **Fresh Herbs** are coming soon to FarmDirect!\n\n" +
            "Currently available: Organic Spinach (great herb substitute!)\n" +
            "Check back soon for mint, basil, curry leaves and more."
        } else {
            "🌿 **Fresh Herbs**:\n\n" + herbs.joinToString("\n") {
                "• ${it.name} — ₹${it.price.toInt()}/${it.unit}"
            }
        }
        return ChatMessage(
            text = response, isUser = false,
            quickReplies = listOf("Spices", "Vegetables", "Something else")
        )
    }

    // Price / rate questions
    if (lower.contains("price") || lower.contains("rate") || lower.contains("cost") ||
        lower.contains("how much") || lower.contains("kitna")) {
        val keyword = extractProductKeyword(lower)
        val matched = if (keyword != null) allProducts.filter {
            it.name.lowercase().contains(keyword)
        } else emptyList()
        return if (matched.isNotEmpty()) {
            val p = matched.first()
            ChatMessage(
                text = "💰 **${p.name}** Price:\n\n" +
                       "• FarmDirect: ₹${p.price.toInt()}/${p.unit}\n" +
                       "• Market Price: ₹${p.originalPrice.toInt()}/${p.unit}\n" +
                       "• You Save: ₹${(p.originalPrice - p.price).toInt()} (${p.savingsPercent}% off!)\n\n" +
                       "📍 From: ${p.farmLocation}\n" +
                       "⭐ Rating: ${p.rating}/5 (${p.reviewCount} reviews)\n" +
                       if (p.isOrganic) "🌿 100% Organic, No pesticides!" else "",
                isUser = false,
                products = listOf(p),
                quickReplies = listOf("Buy ${p.name}", "More products", "Raise Complaint")
            )
        } else {
            ChatMessage(
                text = "Please tell me which product you'd like to know the price of! 😊\n\n" +
                       "Example: 'Price of tomatoes' or 'How much is milk?'",
                isUser = false,
                quickReplies = listOf("Vegetables", "Fruits", "Dairy", "Grains", "Spices")
            )
        }
    }

    // Quality questions
    if (lower.contains("quality") || lower.contains("fresh") || lower.contains("organic") ||
        lower.contains("safe") || lower.contains("pesticide") || lower.contains("chemical")) {
        return ChatMessage(
            text = "🌟 **Our Quality Promise:**\n\n" +
                   "✅ Harvested fresh daily — no cold storage!\n" +
                   "🌿 40% of products are certified organic\n" +
                   "🚫 Zero harmful pesticides on organic items\n" +
                   "👨‍🌾 Directly from verified farmers\n" +
                   "📦 Delivered within 24 hours of harvest\n" +
                   "⭐ Average farmer rating: 4.7/5\n\n" +
                   "💚 85% of your payment goes directly to the farmer!",
            isUser = false,
            quickReplies = listOf("Show organic products", "Vegetables", "Fruits", "Dairy")
        )
    }

    // Delivery / shipping
    if (lower.contains("deliver") || lower.contains("shipping") || lower.contains("when") ||
        lower.contains("how long") || lower.contains("time")) {
        return ChatMessage(
            text = "🚴 **Delivery Information:**\n\n" +
                   "⏰ Delivery within 24 hours of order\n" +
                   "🆓 Free delivery on orders above ₹500\n" +
                   "💰 ₹20 delivery fee for orders below ₹500\n" +
                   "📍 Local volunteers deliver to your doorstep\n" +
                   "📱 Live tracking available after order placement\n\n" +
                   "Our volunteers are community members earning fair wages!",
            isUser = false,
            quickReplies = listOf("Place an order", "Track my order", "Something else")
        )
    }

    // Discount / offer
    if (lower.contains("discount") || lower.contains("offer") || lower.contains("deal") ||
        lower.contains("sale") || lower.contains("cheap") || lower.contains("save")) {
        val bestDeals = allProducts.sortedByDescending { it.savingsPercent }.take(3)
        return ChatMessage(
            text = "🔥 **Best Deals Today:**\n\n" +
                   bestDeals.joinToString("\n") {
                       "• ${it.name}: Save ${it.savingsPercent}% (₹${it.price.toInt()}/${it.unit})"
                   } +
                   "\n\n💡 Tip: Orders above ₹500 get FREE delivery!",
            isUser = false,
            products = bestDeals,
            quickReplies = listOf("Buy now", "More deals", "Something else")
        )
    }

    // Farmer info
    if (lower.contains("farmer") || lower.contains("who") || lower.contains("where from") ||
        lower.contains("farm") || lower.contains("location")) {
        return ChatMessage(
            text = "👨‍🌾 **Our Verified Farmers:**\n\n" +
                   "• Rajan Kumar — Nashik, Maharashtra ⭐4.8\n" +
                   "• Priya Devi — Ratnagiri, Maharashtra ⭐4.9\n" +
                   "• Suresh Patel — Dehradun, Uttarakhand ⭐4.6\n" +
                   "• Anita Sharma — Pune, Maharashtra ⭐4.7\n" +
                   "• Mohan Reddy — Anand, Gujarat ⭐4.8\n\n" +
                   "All farmers are verified and rated by customers!",
            isUser = false,
            quickReplies = listOf("Show products", "Quality info", "Delivery info")
        )
    }

    // Payment
    if (lower.contains("payment") || lower.contains("pay") || lower.contains("upi") ||
        lower.contains("gpay") || lower.contains("phonepe") || lower.contains("paytm") ||
        lower.contains("cash") || lower.contains("cod")) {
        return ChatMessage(
            text = "💳 **Payment Options:**\n\n" +
                   "📱 UPI Apps:\n" +
                   "  • Google Pay ✅\n" +
                   "  • PhonePe ✅\n" +
                   "  • Paytm ✅\n" +
                   "  • Any UPI app ✅\n\n" +
                   "💵 Cash on Delivery (COD) ✅\n\n" +
                   "🔒 All payments secured with 256-bit SSL\n" +
                   "85% goes directly to farmers!",
            isUser = false,
            quickReplies = listOf("Place an order", "Something else")
        )
    }

    // Show all products
    if (lower.contains("all product") || lower.contains("show all") || lower.contains("everything") ||
        lower.contains("list") || lower.contains("available")) {
        return ChatMessage(
            text = "Here are our top products available right now! 🛒",
            isUser = false,
            products = allProducts.take(4),
            quickReplies = listOf("Vegetables", "Fruits", "Grains", "Dairy", "Spices")
        )
    }

    // Default fallback
    return ChatMessage(
        text = "I'm not sure I understood that. 🤔\n\nI can help you with:\n" +
               "🥦 Product info & prices\n" +
               "🛒 Adding items to cart\n" +
               "🚴 Delivery information\n" +
               "💳 Payment options\n" +
               "📝 Raising complaints\n\n" +
               "What would you like to know?",
        isUser = false,
        quickReplies = listOf("Vegetables", "Fruits", "Grains", "Dairy", "Spices", "Raise Complaint")
    )
}

private fun extractProductKeyword(input: String): String? {
    val keywords = listOf(
        "tomato", "spinach", "pepper", "mango", "milk", "rice", "wheat",
        "cardamom", "onion", "potato", "carrot", "banana", "apple", "orange",
        "paneer", "ghee", "curd", "atta", "flour", "dal", "turmeric", "cumin"
    )
    return keywords.firstOrNull { input.contains(it) }
}
