package com.example.itemtrace.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.itemtrace.data.CommunityRepository
import com.example.itemtrace.data.Item
import com.example.itemtrace.data.ItemRepository
import com.example.itemtrace.data.itemCategories
import com.google.firebase.auth.FirebaseAuth
import java.text.DateFormat
import java.util.Date

@Composable
fun HomeScreen(auth: FirebaseAuth) {

    val user = auth.currentUser ?: return

    val repository = remember(user.uid) {
        ItemRepository()
    }

    val communityRepository = remember(user.uid) {
        CommunityRepository()
    }

    var section by remember {
        mutableStateOf("Home")
    }

    var reports by remember {
        mutableStateOf<List<Item>>(emptyList())
    }

    var blockedUsers by remember {
        mutableStateOf<Set<String>>(emptySet())
    }

    var blocksReady by remember {
        mutableStateOf(false)
    }

    var blockError by remember {
        mutableStateOf("")
    }

    var search by remember {
        mutableStateOf("")
    }

    var selectedType by remember {
        mutableStateOf("ALL")
    }

    var selectedCategory by remember {
        mutableStateOf("All categories")
    }

    var reportType by remember {
        mutableStateOf<String?>(null)
    }

    var selectedItem by remember {
        mutableStateOf<Item?>(null)
    }

    var extraScreen by remember {
        mutableStateOf<String?>(null)
    }

    var loading by remember {
        mutableStateOf(true)
    }

    var error by remember {
        mutableStateOf("")
    }

    var notice by remember {
        mutableStateOf("")
    }

    // Listen for blocked users
    DisposableEffect(user.uid) {

        val listener =
            communityRepository.observeBlockedUsers(

                userId = user.uid,

                onResult = {

                    blockedUsers = it

                    blocksReady = true

                    blockError = ""
                },

                onError = {

                    blocksReady = false

                    blockError = it
                }
            )

        onDispose {
            listener.remove()
        }
    }

    // Load lost and found items
    DisposableEffect(section, user.uid) {

        reports = emptyList()

        loading = true

        error = ""

        val listener = if (section != "Profile") {

            repository.observeItems(

                ownerId = if (section == "My Items") {
                    user.uid
                } else {
                    null
                },

                onResult = {

                    reports = it

                    loading = false

                    error = ""
                },

                onError = {

                    error = it

                    loading = false
                }
            )

        } else {

            loading = false

            null
        }

        onDispose {
            listener?.remove()
        }
    }

    // Change bottom navigation destination
    fun changeSection(destination: String) {

        section = destination

        search = ""

        selectedType = "ALL"

        selectedCategory = "All categories"

        notice = ""
    }

    // Recovery requests and blocked users screens
    val currentExtraScreen = extraScreen

    if (currentExtraScreen != null) {

        if (!blocksReady) {

            Column(

                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),

                verticalArrangement =
                    Arrangement.spacedBy(16.dp)

            ) {

                TextButton(

                    onClick = {
                        extraScreen = null
                    }

                ) {

                    Text("‹ Back")
                }

                if (blockError.isBlank()) {

                    CircularProgressIndicator()

                } else {

                    Text(blockError)
                }
            }

            BackHandler {
                extraScreen = null
            }

            return
        }

        if (currentExtraScreen == "Requests") {

            RequestsScreen(

                userId = user.uid,

                blockedUsers = blockedUsers,

                repository = communityRepository,

                onBack = {
                    extraScreen = null
                }
            )

        } else {

            BlockedUsersScreen(

                userId = user.uid,

                blockedUsers = blockedUsers,

                repository = communityRepository,

                onBack = {
                    extraScreen = null
                }
            )
        }

        return
    }

    // Lost or found item reporting screen
    val currentReportType = reportType

    if (currentReportType != null) {

        ReportItemScreen(

            ownerId = user.uid,

            initialType = currentReportType,

            repository = repository,

            onBack = {
                reportType = null
            },

            onPublished = {

                reportType = null

                changeSection("My Items")

                notice = "Your report has been published."
            }
        )

        return
    }

    // Item details screen
    val currentItem = selectedItem

    if (currentItem != null) {

        val latestItem = reports.firstOrNull {

            it.id == currentItem.id

        } ?: currentItem

        if (latestItem.ownerId in blockedUsers) {

            LaunchedEffect(latestItem.id) {

                selectedItem = null
            }

            return
        }

        ItemDetailsScreen(

            item = latestItem,

            currentUserId = user.uid,

            repository = repository,

            communityRepository = communityRepository,

            onBack = {
                selectedItem = null
            },

            onFinished = {

                selectedItem = null

                notice = it
            }
        )

        return
    }

    BackHandler(enabled = section != "Home") {

        changeSection("Home")
    }

    // Search and filter reports
    val visibleItems = reports.filter { item ->

        val query = search.trim()

        val matchesSearch =

            item.title.contains(query, true) ||

                    item.description.contains(query, true) ||

                    item.location.contains(query, true) ||

                    item.category.contains(query, true)

        val matchesType =

            selectedType == "ALL" ||
                    item.type == selectedType

        val matchesCategory =

            selectedCategory == "All categories" ||
                    item.category == selectedCategory

        val matchesStatus =

            section == "My Items" ||
                    item.status == "ACTIVE"

        val isNotBlocked =
            item.ownerId !in blockedUsers

        matchesSearch &&
                matchesType &&
                matchesCategory &&
                matchesStatus &&
                isNotBlocked
    }

    val navigationItems = listOf(
        "Home",
        "Explore",
        "Report",
        "My Items",
        "Profile"
    )

    Scaffold(

        containerColor =
            MaterialTheme.colorScheme.background,

        contentWindowInsets = WindowInsets(0, 0, 0, 0),

        bottomBar = {

            NavigationBar(

                containerColor =
                    MaterialTheme.colorScheme.surface,

                tonalElevation = 3.dp

            ) {

                navigationItems.forEach { destination ->

                    NavigationBarItem(

                        selected = section == destination,

                        onClick = {

                            if (destination == "Report") {

                                reportType = "LOST"

                            } else {

                                changeSection(destination)
                            }
                        },

                        icon = {

                            Text(

                                text = when (destination) {

                                    "Home" -> "⌂"

                                    "Explore" -> "⌕"

                                    "Report" -> "+"

                                    "My Items" -> "▤"

                                    else -> "◎"
                                },

                                fontSize = 25.sp,

                                fontWeight = FontWeight.Bold
                            )
                        },

                        label = {

                            Text(

                                text = destination,

                                fontSize = 11.sp,

                                maxLines = 1
                            )
                        }
                    )
                }
            }
        }

    ) { padding ->

        if (section == "Profile") {

            ProfileContent(

                email = user.email.orEmpty(),

                blockedCount = blockedUsers.size,

                onRequests = {

                    extraScreen = "Requests"
                },

                onBlockedUsers = {

                    extraScreen = "Blocked"
                },

                onLogout = {

                    auth.signOut()
                },

                modifier = Modifier.padding(padding)
            )

        } else {

            LazyColumn(

                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize(),

                contentPadding = PaddingValues(

                    horizontal = 20.dp,

                    vertical = 12.dp
                ),

                verticalArrangement =
                    Arrangement.spacedBy(16.dp)

            ) {

                // Screen heading
                item {

                    Row(

                        modifier = Modifier.fillMaxWidth(),

                        verticalAlignment =
                            Alignment.CenterVertically

                    ) {

                        Column(

                            modifier = Modifier.weight(1f)

                        ) {

                            Text(

                                text = when (section) {

                                    "Explore" -> "Explore items"

                                    "My Items" -> "My reports"

                                    else -> "ItemTrace"
                                },

                                style = MaterialTheme
                                    .typography.headlineLarge,

                                color = MaterialTheme
                                    .colorScheme.primary
                            )

                            Text(

                                text = when (section) {

                                    "Explore" ->
                                        "Discover belongings."

                                    "My Items" ->
                                        "Manage your reports."

                                    else ->
                                        "Find what matters."
                                },

                                color = MaterialTheme
                                    .colorScheme.onSurfaceVariant
                            )
                        }

                        TextButton(

                            onClick = {

                                extraScreen = "Requests"
                            }

                        ) {

                            Text("Requests")
                        }
                    }
                }

                // Home banner
                if (section == "Home") {

                    item {

                        WelcomeBanner(

                            onLost = {
                                reportType = "LOST"
                            },

                            onFound = {
                                reportType = "FOUND"
                            }
                        )
                    }
                }

                // Operation status
                if (notice.isNotBlank()) {

                    item {

                        Card(

                            colors = CardDefaults.cardColors(

                                containerColor =
                                    MaterialTheme
                                        .colorScheme.primaryContainer
                            )

                        ) {

                            Text(

                                text = notice,

                                modifier = Modifier.padding(16.dp),

                                color = MaterialTheme
                                    .colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }

                // Search field
                item {

                    OutlinedTextField(

                        value = search,

                        onValueChange = {
                            search = it
                        },

                        placeholder = {
                            Text("Search for an item...")
                        },

                        leadingIcon = {

                            Text(

                                text = "⌕",

                                fontSize = 26.sp
                            )
                        },

                        trailingIcon = {

                            if (search.isNotBlank()) {

                                TextButton(

                                    onClick = {
                                        search = ""
                                    }

                                ) {

                                    Text("Clear")
                                }
                            }
                        },

                        singleLine = true,

                        shape = RoundedCornerShape(18.dp),

                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Lost and found filter
                item {

                    Row(

                        horizontalArrangement =
                            Arrangement.spacedBy(8.dp)

                    ) {

                        listOf(
                            "ALL",
                            "LOST",
                            "FOUND"
                        ).forEach { type ->

                            FilterChip(

                                selected = selectedType == type,

                                onClick = {
                                    selectedType = type
                                },

                                label = {

                                    Text(

                                        when (type) {

                                            "ALL" -> "All items"

                                            "LOST" -> "Lost"

                                            else -> "Found"
                                        }
                                    )
                                },

                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Category filter
                item {

                    Row(

                        modifier = Modifier.horizontalScroll(
                            rememberScrollState()
                        ),

                        horizontalArrangement =
                            Arrangement.spacedBy(8.dp)

                    ) {

                        val categories =
                            listOf("All categories") +
                                    itemCategories

                        categories.forEach { category ->

                            FilterChip(

                                selected =
                                    selectedCategory == category,

                                onClick = {

                                    selectedCategory = category
                                },

                                label = {

                                    Text(category)
                                }
                            )
                        }
                    }
                }

                // Items heading
                item {

                    Row(

                        modifier = Modifier.fillMaxWidth(),

                        verticalAlignment =
                            Alignment.CenterVertically

                    ) {

                        Text(

                            text = if (section == "My Items") {
                                "Your items"
                            } else {
                                "Recent items"
                            },

                            style =
                                MaterialTheme.typography.titleLarge
                        )

                        Spacer(modifier = Modifier.weight(1f))

                        if (blocksReady && !loading) {

                            Text(

                                text = "${visibleItems.size} items",

                                fontSize = 12.sp,

                                color = MaterialTheme
                                    .colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Loading, error and empty states
                when {

                    blockError.isNotBlank() -> {

                        item {

                            Text(

                                text = blockError,

                                color =
                                    MaterialTheme.colorScheme.error
                            )
                        }
                    }

                    loading || !blocksReady -> {

                        item {

                            Box(

                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(40.dp),

                                contentAlignment =
                                    Alignment.Center

                            ) {

                                CircularProgressIndicator()
                            }
                        }
                    }

                    error.isNotBlank() -> {

                        item {

                            Text(

                                text = error,

                                color =
                                    MaterialTheme.colorScheme.error
                            )
                        }
                    }

                    visibleItems.isEmpty() -> {

                        item {

                            EmptyItemsCard(

                                message = if (
                                    section == "My Items"
                                ) {

                                    "Your reports will appear here."

                                } else {

                                    "No matching items found."
                                },

                                onReport = {

                                    reportType = "LOST"
                                }
                            )
                        }
                    }

                    else -> {

                        items(

                            items = visibleItems,

                            key = { it.id }

                        ) { item ->

                            ItemCard(

                                item = item,

                                repository = repository,

                                onClick = {

                                    selectedItem = item
                                }
                            )
                        }
                    }
                }

                item {

                    Spacer(
                        modifier = Modifier.height(12.dp)
                    )
                }
            }
        }
    }
}

// Home welcome banner
@Composable
private fun WelcomeBanner(

    onLost: () -> Unit,

    onFound: () -> Unit

) {

    Box(

        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(

                Brush.linearGradient(

                    colors = listOf(

                        Color(0xFF4338CA),

                        Color(0xFF6366F1),

                        Color(0xFF7C3AED)
                    )
                )
            )
            .padding(22.dp)

    ) {

        Column(

            verticalArrangement =
                Arrangement.spacedBy(10.dp)

        ) {

            Text(

                text = "LOST. FOUND. REUNITED.",

                color = Color(0xFFE0E7FF),

                fontSize = 11.sp,

                fontWeight = FontWeight.Bold
            )

            Text(

                text = "Lost something?",

                color = Color.White,

                fontSize = 28.sp,

                fontWeight = FontWeight.Bold
            )

            Text(

                text = "Let's bring it back together.",

                color = Color(0xFFE0E7FF),

                fontSize = 14.sp
            )

            Spacer(modifier = Modifier.height(6.dp))

            Row(

                horizontalArrangement =
                    Arrangement.spacedBy(10.dp)

            ) {

                Button(

                    onClick = onLost,

                    modifier = Modifier.weight(1f),

                    colors = ButtonDefaults.buttonColors(

                        containerColor = Color.White,

                        contentColor = Color(0xFF4338CA)
                    )

                ) {

                    Text("Report lost")
                }

                Button(

                    onClick = onFound,

                    modifier = Modifier.weight(1f),

                    colors = ButtonDefaults.buttonColors(

                        containerColor = Color(0xFF065F46),

                        contentColor = Color.White
                    )

                ) {

                    Text("Report found")
                }
            }
        }
    }
}

// Individual lost or found item card
@Composable
private fun ItemCard(

    item: Item,

    repository: ItemRepository,

    onClick: () -> Unit

) {

    Card(

        onClick = onClick,

        modifier = Modifier.fillMaxWidth(),

        shape = RoundedCornerShape(22.dp),

        colors = CardDefaults.cardColors(

            containerColor =
                MaterialTheme.colorScheme.surface
        ),

        elevation = CardDefaults.cardElevation(
            defaultElevation = 1.dp
        )

    ) {

        Row(

            modifier = Modifier.padding(12.dp),

            horizontalArrangement =
                Arrangement.spacedBy(14.dp),

            verticalAlignment = Alignment.CenterVertically

        ) {

            ItemPhoto(

                item = item,

                repository = repository,

                modifier = Modifier.size(

                    width = 112.dp,

                    height = 120.dp
                ),

                contentScale = ContentScale.Crop
            )

            Column(

                modifier = Modifier.weight(1f),

                verticalArrangement =
                    Arrangement.spacedBy(6.dp)

            ) {

                StatusLabel(item)

                Text(

                    text = item.title,

                    style =
                        MaterialTheme.typography.titleMedium,

                    fontWeight = FontWeight.Bold,

                    maxLines = 2,

                    overflow = TextOverflow.Ellipsis
                )

                Text(

                    text = item.location,

                    color = MaterialTheme
                        .colorScheme.onSurfaceVariant,

                    fontSize = 13.sp,

                    maxLines = 1,

                    overflow = TextOverflow.Ellipsis
                )

                Text(

                    text = item.category,

                    fontSize = 12.sp,

                    color =
                        MaterialTheme.colorScheme.primary
                )

                if (item.createdAt > 0) {

                    Text(

                        text = DateFormat.getDateInstance(

                            DateFormat.MEDIUM

                        ).format(Date(item.createdAt)),

                        fontSize = 11.sp,

                        color = MaterialTheme
                            .colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(

                text = "›",

                fontSize = 26.sp,

                color =
                    MaterialTheme.colorScheme.primary
            )
        }
    }
}

// Item status indicator
@Composable
private fun StatusLabel(item: Item) {

    val recovered =
        item.status == "RECOVERED"

    val background = when {

        recovered -> Color(0xFFE0E7FF)

        item.type == "FOUND" -> Color(0xFFD1FAE5)

        else -> Color(0xFFFEF3C7)
    }

    val foreground = when {

        recovered -> Color(0xFF4338CA)

        item.type == "FOUND" -> Color(0xFF065F46)

        else -> Color(0xFF92400E)
    }

    Surface(

        color = background,

        shape = RoundedCornerShape(20.dp)

    ) {

        Text(

            text = when {

                recovered -> "RECOVERED"

                item.type == "FOUND" -> "FOUND"

                else -> "LOST"
            },

            color = foreground,

            fontSize = 10.sp,

            fontWeight = FontWeight.Bold,

            modifier = Modifier.padding(

                horizontal = 10.dp,

                vertical = 5.dp
            )
        )
    }
}

// Display compressed item photographs
@Composable
private fun ItemPhoto(

    item: Item,

    repository: ItemRepository,

    modifier: Modifier = Modifier,

    contentScale: ContentScale = ContentScale.Crop

) {

    var bitmap by remember(item.id) {
        mutableStateOf<Bitmap?>(null)
    }

    var loading by remember(item.id) {
        mutableStateOf(item.hasPhoto)
    }

    LaunchedEffect(item.id, item.hasPhoto) {

        if (item.hasPhoto) {

            repository.loadPhoto(item.id) {

                bitmap = it

                loading = false
            }

        } else {

            loading = false
        }
    }

    Box(

        modifier = modifier

            .clip(RoundedCornerShape(16.dp))

            .background(
                MaterialTheme.colorScheme.surfaceVariant
            ),

        contentAlignment = Alignment.Center

    ) {

        val currentBitmap = bitmap

        when {

            currentBitmap != null -> {

                Image(

                    bitmap = currentBitmap.asImageBitmap(),

                    contentDescription = item.title,

                    modifier = Modifier.fillMaxSize(),

                    contentScale = contentScale
                )
            }

            loading -> {

                CircularProgressIndicator(

                    modifier = Modifier.size(24.dp),

                    strokeWidth = 2.dp
                )
            }

            else -> {

                Column(

                    horizontalAlignment =
                        Alignment.CenterHorizontally

                ) {

                    Text(

                        text = when (item.category) {

                            "Electronics" -> "📱"

                            "Bags" -> "🎒"

                            "Wallets" -> "👛"

                            "Keys" -> "🔑"

                            "Books" -> "📚"

                            "Clothing" -> "👕"

                            "Accessories" -> "⌚"

                            else -> "📦"
                        },

                        fontSize = 30.sp
                    )

                    Text(

                        text = if (item.hasPhoto) {
                            "Unavailable"
                        } else {
                            "No photo"
                        },

                        fontSize = 10.sp,

                        color = MaterialTheme
                            .colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

// Empty item state
@Composable
private fun EmptyItemsCard(

    message: String,

    onReport: () -> Unit

) {

    Card(

        modifier = Modifier.fillMaxWidth(),

        shape = RoundedCornerShape(24.dp),

        colors = CardDefaults.cardColors(

            containerColor =
                MaterialTheme.colorScheme.surface
        )

    ) {

        Column(

            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),

            horizontalAlignment =
                Alignment.CenterHorizontally,

            verticalArrangement =
                Arrangement.spacedBy(12.dp)

        ) {

            Text(

                text = "📦",

                fontSize = 42.sp
            )

            Text(

                text = "Nothing here yet",

                style =
                    MaterialTheme.typography.titleLarge
            )

            Text(

                text = message,

                textAlign = TextAlign.Center,

                color = MaterialTheme
                    .colorScheme.onSurfaceVariant
            )

            Button(onClick = onReport) {

                Text("Report an item")
            }
        }
    }
}

// Complete item details
@Composable
private fun ItemDetailsScreen(

    item: Item,

    currentUserId: String,

    repository: ItemRepository,

    communityRepository: CommunityRepository,

    onBack: () -> Unit,

    onFinished: (String) -> Unit

) {

    var showDeleteDialog by remember {
        mutableStateOf(false)
    }

    var busy by remember {
        mutableStateOf(false)
    }

    var message by remember {
        mutableStateOf("")
    }

    val isOwner =
        item.ownerId == currentUserId

    BackHandler {

        if (!busy) {

            onBack()
        }
    }

    Column(

        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),

        verticalArrangement =
            Arrangement.spacedBy(16.dp)

    ) {

        TextButton(

            enabled = !busy,

            onClick = onBack

        ) {

            Text("‹ Back")
        }

        ItemPhoto(

            item = item,

            repository = repository,

            modifier = Modifier
                .fillMaxWidth()
                .height(280.dp),

            contentScale = ContentScale.Fit
        )

        StatusLabel(item)

        Text(

            text = item.title,

            style =
                MaterialTheme.typography.headlineLarge
        )

        DetailField(

            heading = "Category",

            value = item.category
        )

        DetailField(

            heading = "Location",

            value = item.location
        )

        DetailField(

            heading = "Description",

            value = item.description.ifBlank {

                "No description provided."
            }
        )

        if (item.createdAt > 0) {

            DetailField(

                heading = "Reported on",

                value = DateFormat.getDateInstance(

                    DateFormat.LONG

                ).format(Date(item.createdAt))
            )
        }

        HorizontalDivider()

        // Claim, edit, report and block functionality
        if (!busy) {

            ItemCommunityActions(

                item = item,

                userId = currentUserId,

                repository = communityRepository,

                onFinished = onFinished
            )
        }

        // Owner-specific item management
        if (isOwner) {

            Text(

                text = "Manage report",

                style =
                    MaterialTheme.typography.titleLarge
            )

            if (item.status == "ACTIVE") {

                Button(

                    enabled = !busy,

                    onClick = {

                        busy = true

                        repository.markRecovered(
                            item.id
                        ) { success, result ->

                            busy = false

                            if (success) {

                                onFinished(result)

                            } else {

                                message = result
                            }
                        }
                    },

                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),

                    shape = RoundedCornerShape(16.dp)

                ) {

                    Text("Mark as recovered")
                }
            }

            OutlinedButton(

                enabled = !busy,

                onClick = {

                    showDeleteDialog = true
                },

                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),

                shape = RoundedCornerShape(16.dp),

                colors = ButtonDefaults.outlinedButtonColors(

                    contentColor =
                        MaterialTheme.colorScheme.error
                )

            ) {

                Text("Delete report")
            }
        }

        if (busy) {

            LinearProgressIndicator(

                modifier = Modifier.fillMaxWidth()
            )
        }

        if (message.isNotBlank()) {

            Text(

                text = message,

                color =
                    MaterialTheme.colorScheme.error
            )
        }

        Spacer(modifier = Modifier.height(20.dp))
    }

    // Delete confirmation
    if (showDeleteDialog) {

        AlertDialog(

            onDismissRequest = {

                showDeleteDialog = false
            },

            title = {

                Text("Delete report?")
            },

            text = {

                Text(

                    "This will permanently delete the " +
                            "item report and its photograph."
                )
            },

            confirmButton = {

                TextButton(

                    onClick = {

                        showDeleteDialog = false

                        busy = true

                        repository.deleteItem(item) {
                                success, result ->

                            busy = false

                            if (success) {

                                onFinished(result)

                            } else {

                                message = result
                            }
                        }
                    }

                ) {

                    Text(

                        text = "Delete",

                        color =
                            MaterialTheme.colorScheme.error
                    )
                }
            },

            dismissButton = {

                TextButton(

                    onClick = {

                        showDeleteDialog = false
                    }

                ) {

                    Text("Cancel")
                }
            }
        )
    }
}

// Reusable information card
@Composable
private fun DetailField(

    heading: String,

    value: String

) {

    Card(

        modifier = Modifier.fillMaxWidth(),

        colors = CardDefaults.cardColors(

            containerColor =
                MaterialTheme.colorScheme.surface
        )

    ) {

        Column(

            modifier = Modifier.padding(16.dp),

            verticalArrangement =
                Arrangement.spacedBy(6.dp)

        ) {

            Text(

                text = heading,

                fontSize = 12.sp,

                color = MaterialTheme
                    .colorScheme.onSurfaceVariant
            )

            Text(

                text = value,

                style =
                    MaterialTheme.typography.bodyLarge
            )
        }
    }
}

// User profile screen
@Composable
private fun ProfileContent(

    email: String,

    blockedCount: Int,

    onRequests: () -> Unit,

    onBlockedUsers: () -> Unit,

    onLogout: () -> Unit,

    modifier: Modifier = Modifier

) {

    Column(

        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),

        horizontalAlignment =
            Alignment.CenterHorizontally,

        verticalArrangement =
            Arrangement.spacedBy(18.dp)

    ) {

        Text(

            text = "My profile",

            style =
                MaterialTheme.typography.headlineLarge
        )

        Box(

            modifier = Modifier
                .size(100.dp)
                .clip(RoundedCornerShape(32.dp))
                .background(

                    Brush.linearGradient(

                        colors = listOf(

                            Color(0xFF4F46E5),

                            Color(0xFF818CF8)
                        )
                    )
                ),

            contentAlignment = Alignment.Center

        ) {

            Text(

                text = email.firstOrNull()
                    ?.uppercase() ?: "U",

                color = Color.White,

                fontSize = 42.sp,

                fontWeight = FontWeight.Bold
            )
        }

        Text(

            text = email.substringBefore("@")
                .ifBlank { "ItemTrace user" },

            style =
                MaterialTheme.typography.titleLarge
        )

        Text(

            text = email,

            color = MaterialTheme
                .colorScheme.onSurfaceVariant,

            textAlign = TextAlign.Center
        )

        DetailField(

            heading = "Account",

            value = "ItemTrace member"
        )

        // Recovery requests
        Card(

            onClick = onRequests,

            modifier = Modifier.fillMaxWidth(),

            shape = RoundedCornerShape(20.dp),

            colors = CardDefaults.cardColors(

                containerColor =
                    MaterialTheme.colorScheme.surface
            )

        ) {

            Row(

                modifier = Modifier.padding(18.dp),

                verticalAlignment =
                    Alignment.CenterVertically

            ) {

                Column(

                    modifier = Modifier.weight(1f)

                ) {

                    Text(

                        text = "Recovery requests",

                        style =
                            MaterialTheme.typography.titleMedium
                    )

                    Text(

                        text = "Incoming and outgoing requests",

                        style =
                            MaterialTheme.typography.bodySmall
                    )
                }

                Text("›", fontSize = 26.sp)
            }
        }

        // Manage blocked users
        Card(

            onClick = onBlockedUsers,

            modifier = Modifier.fillMaxWidth(),

            shape = RoundedCornerShape(20.dp),

            colors = CardDefaults.cardColors(

                containerColor =
                    MaterialTheme.colorScheme.surface
            )

        ) {

            Row(

                modifier = Modifier.padding(18.dp),

                verticalAlignment =
                    Alignment.CenterVertically

            ) {

                Column(

                    modifier = Modifier.weight(1f)

                ) {

                    Text(

                        text = "Blocked users",

                        style =
                            MaterialTheme.typography.titleMedium
                    )

                    Text(

                        text = "$blockedCount blocked members",

                        style =
                            MaterialTheme.typography.bodySmall
                    )
                }

                Text("›", fontSize = 26.sp)
            }
        }

        DetailField(

            heading = "Application version",

            value = "1.0"
        )

        OutlinedButton(

            onClick = onLogout,

            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),

            shape = RoundedCornerShape(16.dp)

        ) {

            Text("Sign out")
        }

        Text(

            text = "Find what matters.",

            color = MaterialTheme
                .colorScheme.onSurfaceVariant
        )
    }
}