package com.example.itemtrace.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.itemtrace.data.Claim
import com.example.itemtrace.data.CommunityRepository
import com.example.itemtrace.data.Item
import com.example.itemtrace.data.itemCategories

// Community actions displayed on the item details screen
@Composable
fun ItemCommunityActions(

    item: Item,

    userId: String,

    repository: CommunityRepository,

    onFinished: (String) -> Unit

) {

    var showClaim by remember {
        mutableStateOf(false)
    }

    var showEdit by remember {
        mutableStateOf(false)
    }

    val isOwner = item.ownerId == userId

    Column(

        verticalArrangement = Arrangement.spacedBy(10.dp)

    ) {

        if (isOwner && item.status == "ACTIVE") {

            OutlinedButton(

                onClick = {
                    showEdit = true
                },

                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),

                shape = RoundedCornerShape(16.dp)

            ) {

                Text("Edit report")
            }
        }

        if (!isOwner) {

            if (item.status == "ACTIVE") {

                Button(

                    onClick = {
                        showClaim = true
                    },

                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),

                    shape = RoundedCornerShape(16.dp)

                ) {

                    Text(

                        if (item.type == "FOUND") {

                            "Claim this item"

                        } else {

                            "I may have found this item"
                        }
                    )
                }

                Text(

                    text = "Recovery requests are private " +
                            "between you and the item reporter.",

                    style = MaterialTheme.typography.bodySmall,

                    color = MaterialTheme
                        .colorScheme.onSurfaceVariant
                )
            }

            SafetyActions(

                userId = userId,

                targetId = item.ownerId,

                sourceId = item.id,

                sourceType = "ITEM",

                repository = repository,

                onBlocked = {
                    onFinished(it)
                },

                onMessage = {
                    onFinished(it)
                }
            )
        }
    }

    // Send recovery request
    if (showClaim) {

        TextActionDialog(

            title = "Send recovery request",

            description = "Describe identifying details that " +
                    "can help establish ownership. Do not include " +
                    "passwords, financial details or ID numbers.",

            fieldLabel = "Your message",

            buttonLabel = "Send request",

            maxLength = 500,

            onDismiss = {
                showClaim = false
            },

            onSubmit = { message, callback ->

                repository.sendClaim(
                    item,
                    userId,
                    message,
                    callback
                )
            },

            onSuccess = {

                showClaim = false

                onFinished(it)
            }
        )
    }

    // Edit existing item report
    if (showEdit) {

        EditItemDialog(

            item = item,

            repository = repository,

            onDismiss = {
                showEdit = false
            },

            onSuccess = {

                showEdit = false

                onFinished(it)
            }
        )
    }
}

// Incoming and outgoing recovery requests
@Composable
fun RequestsScreen(

    userId: String,

    blockedUsers: Set<String>,

    repository: CommunityRepository,

    onBack: () -> Unit

) {

    var incoming by remember {
        mutableStateOf(true)
    }

    var claims by remember {
        mutableStateOf<List<Claim>>(emptyList())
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

    BackHandler {
        onBack()
    }

    // Load the selected type of recovery request
    DisposableEffect(userId, incoming) {

        claims = emptyList()
        loading = true
        error = ""

        val listener = repository.observeClaims(

            userId = userId,

            incoming = incoming,

            onResult = {

                claims = it

                loading = false

                error = ""
            },

            onError = {

                error = it

                loading = false
            }
        )

        onDispose {
            listener.remove()
        }
    }

    val visibleClaims = claims.filter {

        val otherUser = if (incoming) {
            it.claimantId
        } else {
            it.ownerId
        }

        otherUser !in blockedUsers
    }

    LazyColumn(

        modifier = Modifier.fillMaxSize(),

        contentPadding = PaddingValues(20.dp),

        verticalArrangement =
            Arrangement.spacedBy(16.dp)

    ) {

        item {

            TextButton(onClick = onBack) {
                Text("‹ Back")
            }

            Text(

                text = "Recovery requests",

                style =
                    MaterialTheme.typography.headlineLarge
            )

            Text(

                text = "Connect with the right owner.",

                color = MaterialTheme
                    .colorScheme.onSurfaceVariant
            )
        }

        item {

            Row(

                horizontalArrangement =
                    Arrangement.spacedBy(10.dp)

            ) {

                FilterChip(

                    selected = incoming,

                    onClick = {

                        incoming = true

                        notice = ""
                    },

                    label = {
                        Text("Incoming")
                    },

                    modifier = Modifier.weight(1f)
                )

                FilterChip(

                    selected = !incoming,

                    onClick = {

                        incoming = false

                        notice = ""
                    },

                    label = {
                        Text("Outgoing")
                    },

                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (notice.isNotBlank()) {

            item {

                Text(

                    text = notice,

                    color =
                        MaterialTheme.colorScheme.primary
                )
            }
        }

        when {

            loading -> {

                item {

                    Box(

                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),

                        contentAlignment = Alignment.Center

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

            visibleClaims.isEmpty() -> {

                item {

                    Card(

                        modifier = Modifier.fillMaxWidth(),

                        shape = RoundedCornerShape(24.dp)

                    ) {

                        Column(

                            modifier = Modifier.padding(24.dp),

                            verticalArrangement =
                                Arrangement.spacedBy(10.dp)

                        ) {

                            Text(

                                text = "No requests yet",

                                style =
                                    MaterialTheme
                                        .typography.titleLarge
                            )

                            Text(

                                if (incoming) {

                                    "Requests from other students " +
                                            "will appear here."

                                } else {

                                    "Your submitted recovery " +
                                            "requests will appear here."
                                }
                            )
                        }
                    }
                }
            }

            else -> {

                items(

                    items = visibleClaims,

                    key = { it.id }

                ) { claim ->

                    ClaimCard(

                        claim = claim,

                        incoming = incoming,

                        userId = userId,

                        repository = repository,

                        onMessage = {
                            notice = it
                        }
                    )
                }
            }
        }
    }
}

// Individual recovery request card
@Composable
private fun ClaimCard(

    claim: Claim,

    incoming: Boolean,

    userId: String,

    repository: CommunityRepository,

    onMessage: (String) -> Unit

) {

    var responseType by remember {
        mutableStateOf<String?>(null)
    }

    val otherUser = if (incoming) {
        claim.claimantId
    } else {
        claim.ownerId
    }

    val statusColor = when (claim.status) {

        "ACCEPTED" -> Color(0xFF065F46)

        "DECLINED" -> Color(0xFF991B1B)

        else -> Color(0xFF92400E)
    }

    val statusBackground = when (claim.status) {

        "ACCEPTED" -> Color(0xFFD1FAE5)

        "DECLINED" -> Color(0xFFFEE2E2)

        else -> Color(0xFFFEF3C7)
    }

    Card(

        modifier = Modifier.fillMaxWidth(),

        shape = RoundedCornerShape(24.dp),

        colors = CardDefaults.cardColors(

            containerColor =
                MaterialTheme.colorScheme.surface
        )

    ) {

        Column(

            modifier = Modifier.padding(18.dp),

            verticalArrangement =
                Arrangement.spacedBy(12.dp)

        ) {

            Surface(

                color = statusBackground,

                shape = RoundedCornerShape(20.dp)

            ) {

                Text(

                    text = claim.status,

                    color = statusColor,

                    fontWeight = FontWeight.Bold,

                    modifier = Modifier.padding(
                        horizontal = 12.dp,
                        vertical = 6.dp
                    )
                )
            }

            Text(

                text = claim.itemTitle,

                style =
                    MaterialTheme.typography.titleLarge
            )

            Text(

                text = if (incoming) {
                    "Message from requester"
                } else {
                    "Your request"
                },

                style =
                    MaterialTheme.typography.labelLarge,

                color =
                    MaterialTheme.colorScheme.primary
            )

            Text(claim.message)

            if (claim.response.isNotBlank()) {

                HorizontalDivider()

                Text(

                    text = "Private response",

                    style =
                        MaterialTheme.typography.labelLarge,

                    color =
                        MaterialTheme.colorScheme.primary
                )

                Text(claim.response)
            }

            if (incoming && claim.status == "PENDING") {

                Row(

                    horizontalArrangement =
                        Arrangement.spacedBy(10.dp)

                ) {

                    Button(

                        onClick = {
                            responseType = "ACCEPTED"
                        },

                        modifier = Modifier.weight(1f)

                    ) {

                        Text("Accept")
                    }

                    OutlinedButton(

                        onClick = {
                            responseType = "DECLINED"
                        },

                        modifier = Modifier.weight(1f)

                    ) {

                        Text("Decline")
                    }
                }
            }

            SafetyActions(

                userId = userId,

                targetId = otherUser,

                sourceId = claim.id,

                sourceType = "CLAIM",

                repository = repository,

                onBlocked = onMessage,

                onMessage = onMessage
            )
        }
    }

    val currentResponseType = responseType

    if (currentResponseType != null) {

        val accepted =
            currentResponseType == "ACCEPTED"

        TextActionDialog(

            title = if (accepted) {
                "Accept request"
            } else {
                "Decline request"
            },

            description = if (accepted) {

                "Provide safe collection instructions. " +
                        "Prefer a public meeting location."

            } else {

                "Optionally explain why you are declining."
            },

            fieldLabel = if (accepted) {
                "Collection instructions"
            } else {
                "Reason (optional)"
            },

            buttonLabel = if (accepted) {
                "Accept request"
            } else {
                "Decline request"
            },

            maxLength = 500,

            required = accepted,

            onDismiss = {
                responseType = null
            },

            onSubmit = { response, callback ->

                repository.respondToClaim(

                    claim.id,

                    accepted,

                    response,

                    callback
                )
            },

            onSuccess = {

                responseType = null

                onMessage(it)
            }
        )
    }
}

// Report and block functionality
@Composable
private fun SafetyActions(

    userId: String,

    targetId: String,

    sourceId: String,

    sourceType: String,

    repository: CommunityRepository,

    onBlocked: (String) -> Unit,

    onMessage: (String) -> Unit

) {

    var showOptions by remember {
        mutableStateOf(false)
    }

    var reportKind by remember {
        mutableStateOf<String?>(null)
    }

    var showBlock by remember {
        mutableStateOf(false)
    }

    var blocking by remember {
        mutableStateOf(false)
    }

    var blockError by remember {
        mutableStateOf("")
    }

    TextButton(

        onClick = {
            showOptions = true
        }

    ) {

        Text("Safety options · Report or block")
    }

    if (showOptions) {

        AlertDialog(

            onDismissRequest = {
                showOptions = false
            },

            title = {
                Text("Safety options")
            },

            text = {

                Column(

                    verticalArrangement =
                        Arrangement.spacedBy(8.dp)

                ) {

                    OutlinedButton(

                        modifier = Modifier.fillMaxWidth(),

                        onClick = {

                            showOptions = false

                            reportKind = "CONTENT"
                        }

                    ) {

                        Text(

                            if (sourceType == "ITEM") {
                                "Report this item"
                            } else {
                                "Report this message"
                            }
                        )
                    }

                    OutlinedButton(

                        modifier = Modifier.fillMaxWidth(),

                        onClick = {

                            showOptions = false

                            reportKind = "USER"
                        }

                    ) {

                        Text("Report user")
                    }

                    OutlinedButton(

                        modifier = Modifier.fillMaxWidth(),

                        onClick = {

                            showOptions = false

                            blockError = ""

                            showBlock = true
                        }

                    ) {

                        Text(

                            text = "Block user",

                            color =
                                MaterialTheme.colorScheme.error
                        )
                    }
                }
            },

            confirmButton = {

                TextButton(

                    onClick = {
                        showOptions = false
                    }

                ) {

                    Text("Close")
                }
            }
        )
    }

    val currentReportKind = reportKind

    if (currentReportKind != null) {

        TextActionDialog(

            title = if (currentReportKind == "USER") {
                "Report user"
            } else {
                "Report inappropriate content"
            },

            description = "Explain the issue, such as spam, " +
                    "harassment, fraud or inappropriate content.",

            fieldLabel = "Reason for reporting",

            buttonLabel = "Submit report",

            maxLength = 300,

            onDismiss = {
                reportKind = null
            },

            onSubmit = { reason, callback ->

                repository.report(

                    userId = userId,

                    targetId = targetId,

                    sourceId = sourceId,

                    sourceType = sourceType,

                    kind = currentReportKind,

                    reason = reason,

                    onResult = callback
                )
            },

            onSuccess = {

                reportKind = null

                onMessage(it)
            }
        )
    }

    if (showBlock) {

        AlertDialog(

            onDismissRequest = {

                if (!blocking) {
                    showBlock = false
                }
            },

            title = {
                Text("Block this user?")
            },

            text = {

                Column {

                    Text(

                        "Their reports and recovery requests " +
                                "will be hidden from your app. " +
                                "New recovery interactions " +
                                "between your accounts will be restricted."
                    )

                    if (blockError.isNotBlank()) {

                        Text(

                            text = blockError,

                            color =
                                MaterialTheme.colorScheme.error
                        )
                    }
                }
            },

            confirmButton = {

                TextButton(

                    enabled = !blocking,

                    onClick = {

                        blocking = true

                        repository.setBlocked(

                            userId,

                            targetId,

                            true

                        ) { success, message ->

                            blocking = false

                            if (success) {

                                showBlock = false

                                onBlocked(message)

                            } else {

                                blockError = message
                            }
                        }
                    }

                ) {

                    Text(

                        if (blocking) {
                            "Blocking..."
                        } else {
                            "Block"
                        }
                    )
                }
            },

            dismissButton = {

                TextButton(

                    enabled = !blocking,

                    onClick = {
                        showBlock = false
                    }

                ) {

                    Text("Cancel")
                }
            }
        )
    }
}

// Manage blocked members
@Composable
fun BlockedUsersScreen(

    userId: String,

    blockedUsers: Set<String>,

    repository: CommunityRepository,

    onBack: () -> Unit

) {

    var message by remember {
        mutableStateOf("")
    }

    var busyId by remember {
        mutableStateOf<String?>(null)
    }

    BackHandler {
        onBack()
    }

    LazyColumn(

        modifier = Modifier.fillMaxSize(),

        contentPadding = PaddingValues(20.dp),

        verticalArrangement =
            Arrangement.spacedBy(14.dp)

    ) {

        item {

            TextButton(onClick = onBack) {
                Text("‹ Back")
            }

            Text(

                text = "Blocked users",

                style =
                    MaterialTheme.typography.headlineLarge
            )

            Text(

                text = "Manage who you have blocked.",

                color = MaterialTheme
                    .colorScheme.onSurfaceVariant
            )
        }

        if (message.isNotBlank()) {

            item {

                Text(message)
            }
        }

        if (blockedUsers.isEmpty()) {

            item {

                Text("You have not blocked any users.")
            }
        }

        items(

            items = blockedUsers.sorted(),

            key = { it }

        ) { blockedId ->

            Card(

                modifier = Modifier.fillMaxWidth(),

                shape = RoundedCornerShape(18.dp)

            ) {

                Row(

                    modifier = Modifier.padding(16.dp),

                    verticalAlignment =
                        Alignment.CenterVertically

                ) {

                    Column(

                        modifier = Modifier.weight(1f)

                    ) {

                        Text("Blocked member")

                        Text(

                            text = "ID: ${blockedId.take(8)}",

                            style =
                                MaterialTheme.typography.bodySmall
                        )
                    }

                    TextButton(

                        enabled = busyId == null,

                        onClick = {

                            busyId = blockedId

                            repository.setBlocked(

                                userId,

                                blockedId,

                                false

                            ) { _, result ->

                                busyId = null

                                message = result
                            }
                        }

                    ) {

                        Text(

                            if (busyId == blockedId) {
                                "Updating..."
                            } else {
                                "Unblock"
                            }
                        )
                    }
                }
            }
        }
    }
}

// Edit item dialog
@Composable
private fun EditItemDialog(

    item: Item,

    repository: CommunityRepository,

    onDismiss: () -> Unit,

    onSuccess: (String) -> Unit

) {

    var title by remember {
        mutableStateOf(item.title)
    }

    var description by remember {
        mutableStateOf(item.description)
    }

    var location by remember {
        mutableStateOf(item.location)
    }

    var category by remember {
        mutableStateOf(item.category)
    }

    var busy by remember {
        mutableStateOf(false)
    }

    var error by remember {
        mutableStateOf("")
    }

    AlertDialog(

        onDismissRequest = {

            if (!busy) {
                onDismiss()
            }
        },

        title = {
            Text("Edit report")
        },

        text = {

            Column(

                modifier = Modifier
                    .heightIn(max = 450.dp)
                    .verticalScroll(rememberScrollState()),

                verticalArrangement =
                    Arrangement.spacedBy(12.dp)

            ) {

                OutlinedTextField(

                    value = title,

                    onValueChange = {
                        title = it.take(100)
                    },

                    label = {
                        Text("Item name")
                    },

                    enabled = !busy,

                    singleLine = true,

                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(

                    value = location,

                    onValueChange = {
                        location = it.take(150)
                    },

                    label = {
                        Text("Location")
                    },

                    enabled = !busy,

                    singleLine = true,

                    modifier = Modifier.fillMaxWidth()
                )

                Text("Category")

                Row(

                    modifier = Modifier.horizontalScroll(
                        rememberScrollState()
                    ),

                    horizontalArrangement =
                        Arrangement.spacedBy(8.dp)

                ) {

                    itemCategories.forEach { option ->

                        FilterChip(

                            selected = category == option,

                            enabled = !busy,

                            onClick = {
                                category = option
                            },

                            label = {
                                Text(option)
                            }
                        )
                    }
                }

                OutlinedTextField(

                    value = description,

                    onValueChange = {
                        description = it.take(1000)
                    },

                    label = {
                        Text("Description")
                    },

                    enabled = !busy,

                    minLines = 3,

                    modifier = Modifier.fillMaxWidth()
                )

                if (error.isNotBlank()) {

                    Text(

                        text = error,

                        color =
                            MaterialTheme.colorScheme.error
                    )
                }
            }
        },

        confirmButton = {

            TextButton(

                enabled = !busy &&
                        title.isNotBlank() &&
                        location.isNotBlank(),

                onClick = {

                    busy = true

                    repository.editItem(

                        item.id,

                        title,

                        description,

                        category,

                        location

                    ) { success, result ->

                        busy = false

                        if (success) {

                            onSuccess(result)

                        } else {

                            error = result
                        }
                    }
                }

            ) {

                Text(

                    if (busy) {
                        "Saving..."
                    } else {
                        "Save changes"
                    }
                )
            }
        },

        dismissButton = {

            TextButton(

                enabled = !busy,

                onClick = onDismiss

            ) {

                Text("Cancel")
            }
        }
    )
}

// Reusable text input dialog
@Composable
private fun TextActionDialog(

    title: String,

    description: String,

    fieldLabel: String,

    buttonLabel: String,

    maxLength: Int,

    required: Boolean = true,

    onDismiss: () -> Unit,

    onSubmit: (
        String,
        (Boolean, String) -> Unit
    ) -> Unit,

    onSuccess: (String) -> Unit

) {

    var value by remember {
        mutableStateOf("")
    }

    var busy by remember {
        mutableStateOf(false)
    }

    var error by remember {
        mutableStateOf("")
    }

    AlertDialog(

        onDismissRequest = {

            if (!busy) {
                onDismiss()
            }
        },

        title = {
            Text(title)
        },

        text = {

            Column(

                modifier = Modifier
                    .heightIn(max = 400.dp)
                    .verticalScroll(rememberScrollState()),

                verticalArrangement =
                    Arrangement.spacedBy(12.dp)

            ) {

                Text(description)

                OutlinedTextField(

                    value = value,

                    onValueChange = {

                        value = it.take(maxLength)
                    },

                    label = {
                        Text(fieldLabel)
                    },

                    enabled = !busy,

                    minLines = 3,

                    modifier = Modifier.fillMaxWidth()
                )

                Text(

                    text = "${value.length}/$maxLength",

                    style =
                        MaterialTheme.typography.bodySmall
                )

                if (error.isNotBlank()) {

                    Text(

                        text = error,

                        color =
                            MaterialTheme.colorScheme.error
                    )
                }
            }
        },

        confirmButton = {

            TextButton(

                enabled = !busy &&
                        (!required || value.isNotBlank()),

                onClick = {

                    busy = true

                    error = ""

                    onSubmit(value.trim()) {
                            success, message ->

                        busy = false

                        if (success) {

                            onSuccess(message)

                        } else {

                            error = message
                        }
                    }
                }

            ) {

                Text(

                    if (busy) {
                        "Please wait..."
                    } else {
                        buttonLabel
                    }
                )
            }
        },

        dismissButton = {

            TextButton(

                enabled = !busy,

                onClick = onDismiss

            ) {

                Text("Cancel")
            }
        }
    )
}