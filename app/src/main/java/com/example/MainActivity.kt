package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.zIndex
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import coil.compose.AsyncImage
import com.example.api.GeminiClient
import com.example.data.CartItem
import com.example.data.Product
import com.example.data.ScreenId
import com.example.data.StoreData
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                MainAppScreen()
            }
        }
    }
}

// --- VIEWMODEL FOR STATE ---
class StoreViewModel : ViewModel() {
    private val _currentScreen = MutableStateFlow(ScreenId.HOME)
    val currentScreen: StateFlow<ScreenId> = _currentScreen.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategories = MutableStateFlow<Set<String>>(emptySet())
    val selectedCategories: StateFlow<Set<String>> = _selectedCategories.asStateFlow()

    private val _selectedBrands = MutableStateFlow<Set<String>>(emptySet())
    val selectedBrands: StateFlow<Set<String>> = _selectedBrands.asStateFlow()

    private val _priceRange = MutableStateFlow(500f..5000f)
    val priceRange: StateFlow<ClosedFloatingPointRange<Float>> = _priceRange.asStateFlow()

    private val _inStockOnly = MutableStateFlow(true)
    val inStockOnly: StateFlow<Boolean> = _inStockOnly.asStateFlow()

    private val _sortBy = MutableStateFlow("Popularity")
    val sortBy: StateFlow<String> = _sortBy.asStateFlow()

    private val _isGridView = MutableStateFlow(true)
    val isGridView: StateFlow<Boolean> = _isGridView.asStateFlow()

    // Key: Product ID, Value: Quantity
    private val _cart = MutableStateFlow<Map<Int, Int>>(emptyMap())
    val cart: StateFlow<Map<Int, Int>> = _cart.asStateFlow()

    private val _favorites = MutableStateFlow<Set<Int>>(emptySet())
    val favorites: StateFlow<Set<Int>> = _favorites.asStateFlow()

    // Chat logic
    private val _chatMessages = MutableStateFlow<List<Pair<String, Boolean>>>(
        listOf("Hello! I'm your Aura Assistant. How can I help you find something premium today?" to false)
    )
    val chatMessages: StateFlow<List<Pair<String, Boolean>>> = _chatMessages.asStateFlow()

    private val _isChatLoading = MutableStateFlow(false)
    val isChatLoading: StateFlow<Boolean> = _isChatLoading.asStateFlow()

    private val _isChatOpen = MutableStateFlow(false)
    val isChatOpen: StateFlow<Boolean> = _isChatOpen.asStateFlow()

    // Success dialog for Checkout
    private val _checkoutSuccessMessage = MutableStateFlow<String?>(null)
    val checkoutSuccessMessage: StateFlow<String?> = _checkoutSuccessMessage.asStateFlow()

    private val _isCartDrawerOpen = MutableStateFlow(false)
    val isCartDrawerOpen: StateFlow<Boolean> = _isCartDrawerOpen.asStateFlow()

    fun toggleCartDrawer() {
        _isCartDrawerOpen.update { !it }
    }

    fun openCartDrawer() {
        _isCartDrawerOpen.value = true
    }

    fun closeCartDrawer() {
        _isCartDrawerOpen.value = false
    }

    fun navigateTo(screenId: ScreenId) {
        _currentScreen.value = screenId
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
        if (query.isNotEmpty()) {
            _currentScreen.value = ScreenId.LAPTOPS
        }
    }

    fun toggleCategory(category: String) {
        _selectedCategories.update { current ->
            if (current.contains(category)) current - category else current + category
        }
    }

    fun toggleBrand(brand: String) {
        _selectedBrands.update { current ->
            if (current.contains(brand)) current - brand else current + brand
        }
    }

    fun updatePriceRange(range: ClosedFloatingPointRange<Float>) {
        _priceRange.value = range
    }

    fun toggleInStock(onlyInStock: Boolean) {
        _inStockOnly.value = onlyInStock
    }

    fun changeSortBy(sort: String) {
        _sortBy.value = sort
    }

    fun toggleViewMode() {
        _isGridView.value = !_isGridView.value
    }

    fun addToCart(productId: Int) {
        _cart.update { current ->
            val count = current[productId] ?: 0
            current + (productId to (count + 1))
        }
        _isCartDrawerOpen.value = true
    }

    fun decreaseCartQuantity(productId: Int) {
        _cart.update { current ->
            val count = current[productId] ?: return@update current
            if (count <= 1) {
                current - productId
            } else {
                current + (productId to (count - 1))
            }
        }
    }

    fun removeFromCart(productId: Int) {
        _cart.update { current ->
            current - productId
        }
    }

    fun checkout() {
        if (_cart.value.isEmpty()) return
        val totalItems = _cart.value.values.sum()
        _cart.value = emptyMap()
        _checkoutSuccessMessage.value = "Thank you for shopping at Aura Mart! Your order of $totalItems premium item(s) has been placed under priority processing and will arrive soon with expedited logistics."
    }

    fun dismissSuccess() {
        _checkoutSuccessMessage.value = null
    }

    fun toggleFavorite(productId: Int) {
        _favorites.update { current ->
            if (current.contains(productId)) current - productId else current + productId
        }
    }

    fun clearAllFilters() {
        _selectedCategories.value = emptySet()
        _selectedBrands.value = emptySet()
        _priceRange.value = 500f..5000f
        _inStockOnly.value = true
        _searchQuery.value = ""
    }

    fun toggleChat() {
        _isChatOpen.update { !it }
    }

    fun sendChatMessage(message: String) {
        if (message.trim().isEmpty()) return
        
        // Add User Message
        _chatMessages.update { current -> current + (message to true) }
        _isChatLoading.value = true

        viewModelScope.launch {
            val response = GeminiClient.getRecommendation(_chatMessages.value)
            _chatMessages.update { current -> current + (response to false) }
            _isChatLoading.value = false
        }
    }
}

// --- COMPOSE UI ---
@Composable
fun MainAppScreen(viewModel: StoreViewModel = remember { StoreViewModel() }) {
    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val isChatOpen by viewModel.isChatOpen.collectAsStateWithLifecycle()
    val isCartDrawerOpen by viewModel.isCartDrawerOpen.collectAsStateWithLifecycle()
    val cart by viewModel.cart.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val checkoutSuccess by viewModel.checkoutSuccessMessage.collectAsStateWithLifecycle()

    val totalCartCount = cart.values.sum()

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .testTag("main_layout_scaffold"),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBarSection(
                searchQuery = searchQuery,
                onSearchChange = { viewModel.updateSearchQuery(it) },
                cartCount = totalCartCount,
                favoritesCount = favorites.size,
                currentScreen = currentScreen,
                onNavigate = { screen ->
                    if (screen == ScreenId.CART) {
                        viewModel.openCartDrawer()
                    } else {
                        viewModel.navigateTo(screen)
                    }
                }
            )
        },
        floatingActionButton = {
            Box(contentAlignment = Alignment.BottomEnd) {
                // Aura AI floating bubble triggers chat
                FloatingActionButton(
                    onClick = { viewModel.toggleChat() },
                    shape = RoundedCornerShape(24.dp),
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier
                        .padding(bottom = 16.dp, end = 8.dp)
                        .testTag("ai_fab")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = "Aura AI Chat",
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Aura AI Assistant",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Main views switcher
            Crossfade(targetState = currentScreen, label = "ScreenTransition") { screen ->
                when (screen) {
                    ScreenId.HOME -> HomeScreen(viewModel = viewModel)
                    ScreenId.LAPTOPS -> LaptopsCatalogScreen(viewModel = viewModel)
                    ScreenId.CART -> CartScreen(viewModel = viewModel)
                }
            }

            // Chat Overlay Popup bottom sheet drawer mock style
            AnimatedVisibility(
                visible = isChatOpen,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.65f)
                    .align(Alignment.BottomCenter)
                    .background(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
                    )
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant,
                        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
                    )
                    .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            ) {
                AuraAiChatInterface(viewModel = viewModel)
            }

            // Interactive Shopping Cart Drawer Overlay
            ShoppingCartDrawer(
                isOpen = isCartDrawerOpen,
                viewModel = viewModel,
                onClose = { viewModel.closeCartDrawer() }
            )

            // Checkout Success Dialog
            checkoutSuccess?.let { message ->
                AlertDialog(
                    onDismissRequest = { viewModel.dismissSuccess() },
                    confirmButton = {
                        TextButton(onClick = { viewModel.dismissSuccess() }) {
                            Text("Done", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                        }
                    },
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Checked",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Order Placed Successfully", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                        }
                    },
                    text = {
                        Text(
                            text = message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    },
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    shape = RoundedCornerShape(16.dp)
                )
            }
        }
    }
}

// --- TOP APP NAV BAR ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopAppBarSection(
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    cartCount: Int,
    favoritesCount: Int,
    currentScreen: ScreenId,
    onNavigate: (ScreenId) -> Unit
) {
    val keyboardController = LocalSoftwareKeyboardController.current

    Surface(
        color = MaterialTheme.colorScheme.background,
        tonalElevation = 0.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Branding
                Column(
                    modifier = Modifier
                        .clickable { onNavigate(ScreenId.HOME) }
                        .testTag("branding_title")
                ) {
                    Text(
                        text = "Aura Mart",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        letterSpacing = (-0.5).sp,
                        fontFamily = FontFamily.Serif
                    )
                    Text(
                        text = "PREMIUM CURATION",
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.outline,
                        letterSpacing = 2.sp
                    )
                }

                // Header Links / Buttons
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "Home",
                        fontSize = 14.sp,
                        fontWeight = if (currentScreen == ScreenId.HOME) FontWeight.Bold else FontWeight.Medium,
                        color = if (currentScreen == ScreenId.HOME) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .clickable { onNavigate(ScreenId.HOME) }
                            .padding(vertical = 4.dp)
                    )
                    Text(
                        text = "Catalog",
                        fontSize = 14.sp,
                        fontWeight = if (currentScreen == ScreenId.LAPTOPS) FontWeight.Bold else FontWeight.Medium,
                        color = if (currentScreen == ScreenId.LAPTOPS) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .clickable { onNavigate(ScreenId.LAPTOPS) }
                            .padding(vertical = 4.dp)
                    )

                    // Favorites Badge (triggers filter laptops)
                    Box {
                        IconButton(onClick = { onNavigate(ScreenId.LAPTOPS) }) {
                            Icon(
                                imageVector = if (favoritesCount > 0) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = "Favorites",
                                tint = if (favoritesCount > 0) Color.Red else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (favoritesCount > 0) {
                            BadgeIndicator(count = favoritesCount, badgeColor = Color.Red)
                        }
                    }

                    // Cart Icon
                    Box {
                        IconButton(
                            onClick = { onNavigate(ScreenId.CART) },
                            modifier = Modifier.testTag("cart_button_icon")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ShoppingCart,
                                contentDescription = "Active Shopping Cart",
                                tint = if (currentScreen == ScreenId.CART) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (cartCount > 0) {
                            BadgeIndicator(count = cartCount, badgeColor = MaterialTheme.colorScheme.secondary)
                        }
                    }
                }
            }

            // Search input Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
                    .background(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(24.dp)
                    )
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Search icon",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                TextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = {
                        Text(
                            "Search products by name, category, or brand...",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                    },
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        disabledIndicatorColor = Color.Transparent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .testTag("search_input_box"),
                    maxLines = 1,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = {
                        keyboardController?.hide()
                    })
                )
                if (searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { onSearchChange("") },
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Clear,
                            contentDescription = "Clear search",
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BadgeIndicator(count: Int, badgeColor: Color) {
    Box(
        modifier = Modifier
            .offset(x = 18.dp, y = (-2).dp)
            .background(badgeColor, shape = CircleShape)
            .padding(horizontal = 6.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = count.toString(),
            color = Color.White,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

// --- SCREEN 1: HOME PAGE ---
@Composable
fun HomeScreen(viewModel: StoreViewModel) {
    val scrollState = rememberScrollState()

    // Countdown state live ticking
    var secondsRemaining by remember { mutableStateOf(4*3600 + 22*60 + 10) }
    LaunchedEffect(Unit) {
        while (secondsRemaining > 0) {
            delay(1000L)
            secondsRemaining--
        }
    }

    val hours = secondsRemaining / 3600
    val minutes = (secondsRemaining % 3600) / 60
    val seconds = secondsRemaining % 60
    val formattedTime = String.format("%02dh : %02dm : %02ds", hours, minutes, seconds)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .testTag("home_viewport_container")
    ) {
        // Hero Carousel
        HeroSection(onCtaClick = { viewModel.navigateTo(ScreenId.LAPTOPS) })

        Spacer(modifier = Modifier.height(32.dp))

        // Bento collections
        CuratedCollectionsGrid(
            onCollectionTap = { category ->
                viewModel.clearAllFilters()
                if (category == "Electronics") {
                    viewModel.navigateTo(ScreenId.LAPTOPS)
                } else if (category == "Fashion") {
                    viewModel.toggleBrand("Aura Style")
                    viewModel.navigateTo(ScreenId.LAPTOPS)
                } else if (category == "Beauty") {
                    viewModel.toggleBrand("Aura Beauty")
                    viewModel.navigateTo(ScreenId.LAPTOPS)
                }
            }
        )

        Spacer(modifier = Modifier.height(32.dp))

        // Countdown Flash Deals Row
        FlashDealsHeader(countdownText = formattedTime)
        Spacer(modifier = Modifier.height(12.dp))
        FlashDealsCarousel(viewModel = viewModel)

        Spacer(modifier = Modifier.height(32.dp))

        // Trending Row Carousel
        Text(
            text = "Trending Now",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        Text(
            text = "Highest density retail velocity.",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
        )
        TrendingSectionCarousel(viewModel = viewModel)

        Spacer(modifier = Modifier.height(32.dp))

        // Corporate Trust propositions
        TrustPropositions()

        Spacer(modifier = Modifier.height(48.dp))

        StoreFooter()
    }
}

@Composable
fun HeroSection(onCtaClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(280.dp)
            .padding(16.dp),
        shape = RoundedCornerShape(24.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncImage(
                model = "https://lh3.googleusercontent.com/aida-public/AB6AXuCO5Rr4Lh6DqnpFrNQaN0vAwytnroCKDNFe7FDcy3WTY4PN812IMujYIx4e-NW667SqI-LdPXEgf9BdxQteq7fivnGBvn8QSTh8jPGJaQSkfDyE8g3radZRs6W4S8mP_6KUHkx3cb_h9pBL5PUJM7A-pmu2NBEmjTQ5HvWMZ24WWGekgjI_MXtZkmL0rb3Xe6_ZLPBJt8IJj0YPeB1ZM2DB4pW88JXakY8FxiqUSRQQW7__0BOnVAimloKRb4qsXmGCRzinDMvXGR1e",
                contentDescription = "Aura Mart Living",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            // Overlay dim shade
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(Color.Black.copy(alpha = 0.75f), Color.Transparent)
                        )
                    )
            )

            // Copy and Button
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(260.dp)
                    .padding(24.dp)
                    .align(Alignment.CenterStart),
                verticalArrangement = Arrangement.Center
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "SEASONAL EXCLUSIVE",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Elevate Your Lifestyle",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    lineHeight = 26.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "High-performance tech curated for modern elites.",
                    fontSize = 11.sp,
                    color = Color.White.copy(alpha = 0.85f),
                    lineHeight = 15.sp
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onCtaClick,
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("hero_cta_btn")
                ) {
                    Text("Shop Catalog", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun CuratedCollectionsGrid(onCollectionTap: (String) -> Unit) {
    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
        Text(
            text = "Curated Collections",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "Sourced for absolute craftsmanship.",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        // Bento grid system mock
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // High bento row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Large item: Electronics
                BentoGridItem(
                    title = "Electronics",
                    subtitle = "Edge of innovation.",
                    imageUrl = "https://lh3.googleusercontent.com/aida-public/AB6AXuCY1ZbaQT1H-BCurr8ZqbmQodUwTODidMqfvShbo7n2FcuAXTEUMJUbQoAhOUwyHQUEyDSKpwYYwSiRw7vjbQ3ZvtrGDWeF_AVxKQnOVM13RlPEDDgUpJOe5CEJ-FGzhWACz86nfFtn1JYiCVW0rAWgMO2CRitzjMNPsitafZdbUERlamYn0HaiLaDvpo70MR4k473KyLzB24nlgdMRg7K0qB-g6xVupq_5b61siXiS4XL6jrg6zLFqsIJmQMfXWfRT1xqSZyxvEru_",
                    modifier = Modifier
                        .weight(1.5f)
                        .height(180.dp),
                    onTap = { onCollectionTap("Electronics") }
                )

                // High item: Fashion
                BentoGridItem(
                    title = "Fashion",
                    subtitle = "Explore Style.",
                    imageUrl = "https://lh3.googleusercontent.com/aida-public/AB6AXuDxuselHrPrPnAdbeI5ZDwRHmmRGxJgCFn2gpVqHflxTAGM6ftIKAMWJ2JWy4XvIBbZlP-gZinaELfJfgTZ8IiuEYKkgc4uekg3s_FJ3EpO_gaXA5uGc6uzf_Nhjz0RfRe0Nlq5oGdXE_qWt9yPmracqQyYACmv6uw58CG16Z4IdbWlBoXTOf1ZPhR7ZxqoNRys3UpfqMUROkQuSf51QxqLCvisIyxGFRVgO34GW10cHhj6L8QN79yWAMT6zUl51QS27O1tKYOIrC8A",
                    modifier = Modifier
                        .weight(1f)
                        .height(180.dp),
                    onTap = { onCollectionTap("Fashion") }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                BentoGridItem(
                    title = "Home",
                    subtitle = "Minimal Decor.",
                    imageUrl = "https://lh3.googleusercontent.com/aida-public/AB6AXuCKikJEBwUugRWhhQ0zsDPH7uvnley11hN0B_CU1A-64PskwdIl8yk2Ti51zD1QNgaKBW0p4P122pqZAjcToJtOlgUwHbXk0o_UbkKunZ518oRE2xfZwWgtCvaDJLLxmmzzEpeYUPSaDpqMu8X6u85u8JkVKSaRcen0fNMHjCfFncUH4znuDban7-Ojs5VPRG59vYcKUBfCbPRIC9_bA9gwg_d-fYoFoUoGLvAL3PpYucRktulaE_z3pE2dPBdb-0AdtcDxOConiXsu",
                    modifier = Modifier
                        .weight(1f)
                        .height(120.dp),
                    onTap = { onCollectionTap("Home") }
                )

                BentoGridItem(
                    title = "Beauty",
                    subtitle = "Discover purity.",
                    imageUrl = "https://lh3.googleusercontent.com/aida-public/AB6AXuCDn2l2guTrNUJYG5fg2W6qwQ5NSLsWKkKB3c2AqqWOD4TfmrycfxZ5rgNwiGBUhwRfUj9LQB9noA69XEtmKCJlBnBy8WD5tyDP3-Y0Ay3_0g-5Ee2J9WTdT9-dZlhmQu8oM5i7VXei7Lb6NqqyQFYOnn-GVBTkQB9Q2JIc9hoJ8BgChA1Li6L9dlCobZan6caFkKuLrSY4DkRoJWc4lUHAjhEDh7a_ALXKBRjBVtwAHTcQ8uxbxnPFs1Im_lRKXPWlqBud8oNp8_-U",
                    modifier = Modifier
                        .weight(1.2f)
                        .height(120.dp),
                    onTap = { onCollectionTap("Beauty") }
                )
            }
        }
    }
}

@Composable
fun BentoGridItem(
    title: String,
    subtitle: String,
    imageUrl: String,
    modifier: Modifier = Modifier,
    onTap: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        modifier = modifier.clickable { onTap() }
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncImage(
                model = imageUrl,
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            // dark elegant gradient veil
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f))
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(16.dp)
            ) {
                Text(
                    text = title,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
                Text(
                    text = subtitle,
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = 11.sp
                )
            }
        }
    }
}

@Composable
fun FlashDealsHeader(countdownText: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
                color = MaterialTheme.colorScheme.primary,
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = "Flash deals",
                    tint = Color.White,
                    modifier = Modifier
                        .padding(6.dp)
                        .size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = "Flash Deals",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Limited stock. Premium prices.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        // Countdown boxes
        Box(
            modifier = Modifier
                .background(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(8.dp)
                )
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Text(
                text = countdownText,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 13.sp,
                fontFamily = FontFamily.Monospace
            )
        }
    }
}

@Composable
fun FlashDealsCarousel(viewModel: StoreViewModel) {
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val scrollState = rememberScrollState()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(scrollState)
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        StoreData.flashDeals.forEach { p ->
            val isFavorited = favorites.contains(p.id)
            ProductRowCard(
                product = p,
                isFavorited = isFavorited,
                onFavoriteToggle = { viewModel.toggleFavorite(p.id) },
                onAddToCart = { viewModel.addToCart(p.id) }
            )
        }
    }
}

@Composable
fun ProductRowCard(
    product: Product,
    isFavorited: Boolean,
    onFavoriteToggle: () -> Unit,
    onAddToCart: () -> Unit
) {
    Card(
        modifier = Modifier
            .width(170.dp)
            .border(width = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant, shape = RoundedCornerShape(20.dp)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
            ) {
                AsyncImage(
                    model = product.image,
                    contentDescription = product.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )

                // Discount Badge overlay
                product.discount?.let { disc ->
                    Surface(
                        color = MaterialTheme.colorScheme.error,
                        shape = RoundedCornerShape(bottomEnd = 8.dp),
                        modifier = Modifier.align(Alignment.TopStart)
                    ) {
                        Text(
                            text = disc,
                            color = Color.White,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                }

                // Heart Favorite overlay
                IconButton(
                    onClick = onFavoriteToggle,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .background(Color.White.copy(alpha = 0.8f), CircleShape)
                        .size(28.dp)
                ) {
                    Icon(
                        imageVector = if (isFavorited) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = if (isFavorited) Color.Red else Color.DarkGray,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp)
            ) {
                Text(
                    text = product.brand,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.outline
                )
                Text(
                    text = product.name,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    modifier = Modifier.padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = "RatingStar",
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(11.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = product.rating.toString(),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "$${product.price.toInt()}",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        product.originalPrice?.let { orig ->
                            Text(
                                text = "$${orig.toInt()}",
                                fontSize = 11.sp,
                                textDecoration = TextDecoration.LineThrough,
                                color = MaterialTheme.colorScheme.outline
                            )
                        }
                    }

                    IconButton(
                        onClick = onAddToCart,
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier
                            .size(28.dp)
                            .testTag("add_deal_to_cart_btn_${product.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Add Item to Cart",
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TrendingSectionCarousel(viewModel: StoreViewModel) {
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val scrollState = rememberScrollState()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(scrollState)
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        StoreData.trendingNow.forEach { p ->
            val isFavorited = favorites.contains(p.id)
            ProductRowCard(
                product = p,
                isFavorited = isFavorited,
                onFavoriteToggle = { viewModel.toggleFavorite(p.id) },
                onAddToCart = { viewModel.addToCart(p.id) }
            )
        }
    }
}

@Composable
fun TrustPropositions() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
            .background(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                shape = RoundedCornerShape(24.dp)
            )
            .padding(16.dp)
    ) {
        TrustItem(
            icon = Icons.Default.CheckCircle,
            title = "Authenticated Luxury",
            desc = "Every item is verified for quality and authenticity by our expert procurement team."
        )
        Spacer(modifier = Modifier.height(16.dp))
        TrustItem(
            icon = Icons.Default.ShoppingCart,
            title = "Expedited Logistics",
            desc = "Global logistics network ensuring your order arrives with institutional speed and care."
        )
        Spacer(modifier = Modifier.height(16.dp))
        TrustItem(
            icon = Icons.Default.Info,
            title = "Concierge Support",
            desc = "Priority assistance for our members through our high-touch support infrastructure."
        )
    }
}

@Composable
fun TrustItem(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, desc: String) {
    Row(verticalAlignment = Alignment.Top) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface)
            Text(desc, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun StoreFooter() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Aura Mart",
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Setting the gold standard in premium digital commerce. High-performance retail for the modern age.",
            fontSize = 11.sp,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(300.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "© 2026 Aura Mart. All rights reserved.",
            fontSize = 10.sp,
            color = MaterialTheme.colorScheme.outline
        )
    }
}


// --- SCREEN 2: LAPTOPS EXPLORER CATALOG PAGE ---
@OptIn(ExperimentalAnimationApi::class)
@Composable
fun LaptopsCatalogScreen(viewModel: StoreViewModel) {
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedCats by viewModel.selectedCategories.collectAsStateWithLifecycle()
    val selectedBrands by viewModel.selectedBrands.collectAsStateWithLifecycle()
    val priceRange by viewModel.priceRange.collectAsStateWithLifecycle()
    val isGridView by viewModel.isGridView.collectAsStateWithLifecycle()
    val sortBy by viewModel.sortBy.collectAsStateWithLifecycle()
    val inStockOnly by viewModel.inStockOnly.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()

    // Filter computation
    val filteredProducts = remember(searchQuery, selectedCats, selectedBrands, priceRange, inStockOnly, favorites) {
        StoreData.allProducts.filter { p ->
            // Search match
            val searchMatch = searchQuery.isEmpty() ||
                    p.name.contains(searchQuery, ignoreCase = true) ||
                    p.brand.contains(searchQuery, ignoreCase = true) ||
                    p.category.contains(searchQuery, ignoreCase = true) ||
                    p.description.contains(searchQuery, ignoreCase = true)

            // Category match
            val catMatch = selectedCats.isEmpty() || selectedCats.contains(p.category)

            // Brand match
            val brandMatch = selectedBrands.isEmpty() || selectedBrands.contains(p.brand)

            // Price match
            val priceMatch = p.price >= priceRange.start && p.price <= priceRange.endInclusive

            searchMatch && catMatch && brandMatch && priceMatch
        }.sortedWith { a, b ->
            when (sortBy) {
                "Price: Low to High" -> a.price.compareTo(b.price)
                "Price: High to Low" -> b.price.compareTo(a.price)
                else -> b.rating.compareTo(a.rating) // Popularity
            }
        }
    }

    var showFiltersSidebar by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("catalog_laptops_viewport")
    ) {
        // Summary & Layout Controls Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Premium Curation",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Showing ${filteredProducts.size} luxurious item(s)",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // Filter Panel Toggle Button
                Button(
                    onClick = { showFiltersSidebar = !showFiltersSidebar },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (showFiltersSidebar) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = if (showFiltersSidebar) Color.White else MaterialTheme.colorScheme.onSurface
                    ),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Menu,
                        contentDescription = "Filters",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Filters", fontSize = 11.sp)
                }

                // Grid/List toggle Icon
                IconButton(
                    onClick = { viewModel.toggleViewMode() },
                    modifier = Modifier.background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                ) {
                    Icon(
                        imageVector = if (isGridView) Icons.Default.List else Icons.Default.Menu,
                        contentDescription = "Toggle Grid/List list formatting",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // Live Filters panel when toggled
        AnimatedVisibility(
            visible = showFiltersSidebar,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp)),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Filters & Presets", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text(
                            text = "Clear All",
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clickable { viewModel.clearAllFilters() }
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Categories
                    Text("Category", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StoreData.allProducts.map { it.category }.distinct().sorted().forEach { cat ->
                            val isSelected = selectedCats.contains(cat)
                            FilterChip(
                                selected = isSelected,
                                onClick = { viewModel.toggleCategory(cat) },
                                label = { Text(cat, fontSize = 11.sp) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Sorting Modes
                    Text("Sort By", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("Popularity", "Price: Low to High", "Price: High to Low").forEach { sort ->
                            val isSelected = sortBy == sort
                            FilterChip(
                                selected = isSelected,
                                onClick = { viewModel.changeSortBy(sort) },
                                label = { Text(sort, fontSize = 11.sp) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Price Slider Custom Mock
                    Text(
                        text = "Price range ($${priceRange.start.toInt()} - $${priceRange.endInclusive.toInt()})",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Slider(
                        value = priceRange.endInclusive,
                        onValueChange = { viewModel.updatePriceRange(500f..it) },
                        valueRange = 500f..5000f,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Output Products lists
        if (filteredProducts.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = "Empty list pointer",
                        tint = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("No matching elite products found.", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text("Try resetting filters or search query.", fontSize = 11.sp, color = MaterialTheme.colorScheme.outline)
                }
            }
        } else {
            if (isGridView) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f)
                        .padding(horizontal = 8.dp)
                        .testTag("catalog_laptops_grid_items"),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredProducts) { p ->
                        CompactGridCard(
                            product = p,
                            isFavorited = favorites.contains(p.id),
                            onFavoriteToggle = { viewModel.toggleFavorite(p.id) },
                            onAddToCart = { viewModel.addToCart(p.id) }
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f)
                        .padding(horizontal = 16.dp)
                        .testTag("catalog_laptops_list_view"),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filteredProducts) { p ->
                        ExtendedListCard(
                            product = p,
                            isFavorited = favorites.contains(p.id),
                            onFavoriteToggle = { viewModel.toggleFavorite(p.id) },
                            onAddToCart = { viewModel.addToCart(p.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CompactGridCard(
    product: Product,
    isFavorited: Boolean,
    onFavoriteToggle: () -> Unit,
    onAddToCart: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
            ) {
                AsyncImage(
                    model = product.image,
                    contentDescription = product.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )

                // Optional Badges overlay
                product.badge?.let { b ->
                    Surface(
                        color = MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(bottomEnd = 8.dp),
                        modifier = Modifier.align(Alignment.TopStart)
                    ) {
                        Text(
                            text = b,
                            color = Color.White,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                // Heart Favorite
                IconButton(
                    onClick = onFavoriteToggle,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .background(Color.White.copy(alpha = 0.8f), CircleShape)
                        .size(26.dp)
                ) {
                    Icon(
                        imageVector = if (isFavorited) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = if (isFavorited) Color.Red else Color.DarkGray,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            Column(modifier = Modifier.padding(8.dp)) {
                Text(
                    text = product.brand.uppercase(),
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.outline
                )
                Text(
                    text = product.name,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(2.dp))
                // Rating
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = "Star",
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(10.dp)
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(product.rating.toString(), fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface)
                }

                Spacer(modifier = Modifier.height(6.dp))
                // Purchase
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$${product.price.toInt()}",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Button(
                        onClick = onAddToCart,
                        shape = RoundedCornerShape(6.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier
                            .height(26.dp)
                            .testTag("compact_add_btn_${product.id}")
                    ) {
                        Text("Add", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun ExtendedListCard(
    product: Product,
    isFavorited: Boolean,
    onFavoriteToggle: () -> Unit,
    onAddToCart: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(20.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .size(110.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                AsyncImage(
                    model = product.image,
                    contentDescription = product.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )

                IconButton(
                    onClick = onFavoriteToggle,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .background(Color.White.copy(alpha = 0.8f), CircleShape)
                        .size(24.dp)
                ) {
                    Icon(
                        imageVector = if (isFavorited) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = if (isFavorited) Color.Red else Color.DarkGray,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(12.dp)
            ) {
                Text(
                    text = product.brand,
                    fontSize = 9.sp,
                    color = MaterialTheme.colorScheme.outline,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = product.name,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = product.description,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 14.sp
                )

                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "$${product.price.toInt()}",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.Default.Star,
                            tint = MaterialTheme.colorScheme.tertiary,
                            contentDescription = "Star",
                            modifier = Modifier.size(11.dp)
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(product.rating.toString(), fontSize = 11.sp)
                    }

                    Button(
                        onClick = onAddToCart,
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = Color.White
                        ),
                        modifier = Modifier.height(28.dp)
                    ) {
                        Text("Add to Cart", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}


// --- SCREEN 3: ACTIVE CART VIEW ---
@Composable
fun CartScreen(viewModel: StoreViewModel) {
    val cart by viewModel.cart.collectAsStateWithLifecycle()

    val cartItems = remember(cart) {
        cart.mapNotNull { (id, qty) ->
            StoreData.getProductById(id)?.let { CartItem(it, qty) }
        }
    }

    val subtotal = cartItems.sumOf { it.product.price * it.quantity }
    val shipping = if (subtotal > 0.0) 25.0 else 0.0
    val totalEstimated = subtotal + shipping

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("checkout_order_form_viewport")
    ) {
        Text(
            text = "Shopping Bag",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
        )

        if (cartItems.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.ShoppingCart,
                        contentDescription = "No item pointer",
                        tint = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(56.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Your cart is currently empty", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = { viewModel.navigateTo(ScreenId.HOME) },
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Return to Storefront")
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(cartItems) { item ->
                    CartItemRow(
                        cartItem = item,
                        onIncreaseQty = { viewModel.addToCart(item.product.id) },
                        onDecreaseQty = { viewModel.decreaseCartQuantity(item.product.id) },
                        onRemove = { viewModel.removeFromCart(item.product.id) }
                    )
                }
            }

            // Summary invoices pane
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                tonalElevation = 6.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Cart Subtotal:", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                        Text("$${subtotal.toInt()}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Expedited Insured Logistics:", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                        Text("$${shipping.toInt()}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Divider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Total Invoice:", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text(
                            text = "$${totalEstimated.toInt()}",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 18.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = { viewModel.checkout() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("checkout_submission_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.ShoppingCart, contentDescription = "Buy")
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Checkout Custom Order", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CartItemRow(
    cartItem: CartItem,
    onIncreaseQty: () -> Unit,
    onDecreaseQty: () -> Unit,
    onRemove: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(width = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant, shape = RoundedCornerShape(20.dp)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(20.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncImage(
                model = cartItem.product.image,
                contentDescription = cartItem.product.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(60.dp)
                    .clip(RoundedCornerShape(8.dp))
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = cartItem.product.name,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$${cartItem.product.price.toInt()} each",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.outline
                )
                Text(
                    text = "Total: $${(cartItem.product.price * cartItem.quantity).toInt()}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            // Quantity adjusters
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .background(MaterialTheme.colorScheme.surfaceVariant, CircleShape)
                        .clickable { onDecreaseQty() },
                    contentAlignment = Alignment.Center
                ) {
                    Text("-", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                }

                Text(
                    text = cartItem.quantity.toString(),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )

                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .background(MaterialTheme.colorScheme.surfaceVariant, CircleShape)
                        .clickable { onIncreaseQty() },
                    contentAlignment = Alignment.Center
                ) {
                    Text("+", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }

                IconButton(
                    onClick = onRemove,
                    modifier = Modifier.size(26.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "remove product",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}


// --- SCREEN 4: CHAT WITH AURA AI CONCIERGE ---
@Composable
fun AuraAiChatInterface(viewModel: StoreViewModel) {
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val isLoading by viewModel.isChatLoading.collectAsStateWithLifecycle()

    var textInput by remember { mutableStateOf("") }
    val keyboardController = LocalSoftwareKeyboardController.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        // Chat Header
        Surface(
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .background(Color.White.copy(alpha = 0.2f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = "Aura AI assistant face image",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text("Aura AI Assistant", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("Premium concierge service • Live", color = Color.White.copy(alpha = 0.8f), fontSize = 9.sp)
                    }
                }

                IconButton(onClick = { viewModel.toggleChat() }) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close AI chat",
                        tint = Color.White
                    )
                }
            }
        }

        // Chat lists
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(chatMessages) { (text, isUser) ->
                ChatBubbleRow(text = text, isUser = isUser)
            }

            if (isLoading) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Start
                    ) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            shape = RoundedCornerShape(bottomEnd = 12.dp, topStart = 12.dp, topEnd = 12.dp)
                        ) {
                            Text(
                                text = "Analyzing database...",
                                modifier = Modifier.padding(12.dp),
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        // Chat text entry row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextField(
                value = textInput,
                onValueChange = { textInput = it },
                placeholder = { Text("Ask Aura AI brand queries...", fontSize = 12.sp) },
                shape = RoundedCornerShape(24.dp),
                colors = TextFieldDefaults.colors(
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("ai_chat_textbox"),
                maxLines = 2,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = {
                    if (textInput.trim().isNotEmpty()) {
                        viewModel.sendChatMessage(textInput)
                        textInput = ""
                        keyboardController?.hide()
                    }
                })
            )

            Spacer(modifier = Modifier.width(8.dp))

            IconButton(
                onClick = {
                    if (textInput.trim().isNotEmpty()) {
                        viewModel.sendChatMessage(textInput)
                        textInput = ""
                        keyboardController?.hide()
                    }
                },
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White
                ),
                modifier = Modifier.size(38.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Send,
                    contentDescription = "Send text",
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
fun ChatBubbleRow(text: String, isUser: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Card(
            colors = CardDefaults.cardColors(
                containerColor = if (isUser) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f)
            ),
            shape = if (isUser) {
                RoundedCornerShape(bottomStart = 12.dp, topStart = 12.dp, topEnd = 12.dp)
            } else {
                RoundedCornerShape(bottomEnd = 12.dp, topStart = 12.dp, topEnd = 12.dp)
            },
            modifier = Modifier.widthIn(max = 280.dp)
        ) {
            Text(
                text = text,
                modifier = Modifier.padding(12.dp),
                style = MaterialTheme.typography.bodySmall,
                color = if (isUser) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun ShoppingCartDrawer(
    isOpen: Boolean,
    viewModel: StoreViewModel,
    onClose: () -> Unit
) {
    val cart by viewModel.cart.collectAsStateWithLifecycle()
    val cartItems = remember(cart) {
        cart.mapNotNull { (id, qty) ->
            StoreData.getProductById(id)?.let { CartItem(it, qty) }
        }
    }

    val subtotal = cartItems.sumOf { it.product.price * it.quantity }
    val shipping = if (subtotal > 0.0) 25.0 else 0.0
    val totalEstimated = subtotal + shipping

    if (isOpen) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .zIndex(200f)
        ) {
            // Scrim background with smooth fade-in
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .clickable(
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = null,
                        onClick = onClose
                    )
            )

            // Sliding drawer panel from the Right
            AnimatedVisibility(
                visible = isOpen,
                enter = slideInHorizontally(initialOffsetX = { it }) + fadeIn(),
                exit = slideOutHorizontally(targetOffsetX = { it }) + fadeOut(),
                modifier = Modifier
                    .fillMaxHeight()
                    .widthIn(max = 380.dp)
                    .align(Alignment.CenterEnd)
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth()
                        .testTag("shopping_cart_drawer")
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant,
                            shape = RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp)
                        ),
                    color = MaterialTheme.colorScheme.background,
                    shape = RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp),
                    shadowElevation = 16.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                    ) {
                        // Drawer Header Bento panel
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(20.dp))
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.ShoppingCart,
                                    contentDescription = "Active Shopping Cart Drawer Icon",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Your Aura Bag",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 18.sp,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = "${cartItems.sumOf { it.quantity }} items selected",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                                    )
                                }
                            }
                            IconButton(
                                onClick = onClose,
                                modifier = Modifier
                                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.6f), CircleShape)
                                    .size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Close cart drawer button",
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Scrolling items list
                        if (cartItems.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                  Icon(
                                      imageVector = Icons.Default.ShoppingCart,
                                      contentDescription = "Empty Bag",
                                      tint = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                                      modifier = Modifier.size(56.dp)
                                  )
                                  Spacer(modifier = Modifier.height(12.dp))
                                  Text(
                                      text = "Your drawer is empty",
                                      fontWeight = FontWeight.Bold,
                                      fontSize = 15.sp,
                                      color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                                  )
                                  Spacer(modifier = Modifier.height(6.dp))
                                  Text(
                                      text = "Swipe catalog & claim items",
                                      fontSize = 12.sp,
                                      color = MaterialTheme.colorScheme.outline
                                  )
                                }
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(cartItems) { item ->
                                    DrawerCartItemRow(
                                        cartItem = item,
                                        onIncreaseQty = { viewModel.addToCart(item.product.id) },
                                        onDecreaseQty = { viewModel.decreaseCartQuantity(item.product.id) },
                                        onRemove = { viewModel.removeFromCart(item.product.id) }
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Summary bento invoice card
                        if (cartItems.isNotEmpty()) {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(width = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant, shape = RoundedCornerShape(20.dp)),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                                shape = RoundedCornerShape(20.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Subtotal:", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                                        Text("$${subtotal.toInt()}", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Priority Logistics:", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                                        Text("$${shipping.toInt()}", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Divider(color = MaterialTheme.colorScheme.outlineVariant)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Estimated Invoice:", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        Text(
                                            text = "$${totalEstimated.toInt()}",
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 16.sp,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Checkout submission button
                            Button(
                                onClick = { 
                                    viewModel.checkout() 
                                    onClose()
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("drawer_checkout_submission_btn"),
                                shape = RoundedCornerShape(20.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.ShoppingCart, 
                                        contentDescription = "Place order from drawer logo",
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Order Selected Items", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DrawerCartItemRow(
    cartItem: CartItem,
    onIncreaseQty: () -> Unit,
    onDecreaseQty: () -> Unit,
    onRemove: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(width = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant, shape = RoundedCornerShape(16.dp)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncImage(
                model = cartItem.product.image,
                contentDescription = cartItem.product.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(60.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.LightGray)
            )

            Spacer(modifier = Modifier.width(10.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
            ) {
                Text(
                    text = cartItem.product.name,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = cartItem.product.brand,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.outline
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "$${(cartItem.product.price * cartItem.quantity).toInt()}",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Action section counter + remove
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Remove bin icon
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Remove item",
                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f),
                        modifier = Modifier.size(16.dp)
                    )
                }

                // Plus / minus counter
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .background(MaterialTheme.colorScheme.surfaceVariant, CircleShape)
                            .clickable { onDecreaseQty() },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("-", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                    }

                    Text(
                        text = "${cartItem.quantity}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .background(MaterialTheme.colorScheme.surfaceVariant, CircleShape)
                            .clickable { onIncreaseQty() },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("+", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}
