package com.example.itemtrace.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.MetadataChanges

private const val POLICY_URL =
    "https://that-kumar-mayank.github.io/ItemTrace/"

private const val TERMS_VERSION = 1L

private val termsText = """
    ItemTrace — Terms of Use

    1. Use ItemTrace only for genuine lost-and-found purposes.

    2. Do not publish false reports, spam, advertisements,
    fraudulent claims or misleading information.

    3. Harassment, threats, hate speech, sexual content,
    exploitation and illegal content are prohibited.

    4. Do not upload identity documents, financial information,
    passwords or another person's private information.

    5. Only upload photographs that you have permission to share.

    6. Verify ownership before returning belongings.
    Arrange collection in a safe public location.

    7. Report inappropriate content and block abusive users.

    8. Administrators may remove content and suspend accounts
    that violate these rules.

    9. ItemTrace does not guarantee item recovery and does
    not independently verify ownership claims.
""".trimIndent()

private val privacyText = """
    ItemTrace — Privacy Policy

    We process your email address, account identifier,
    item reports, photographs, manually entered item
    locations, recovery requests, safety reports and
    blocked-user relationships.

    Firebase Authentication and Cloud Firestore provide
    account management and cloud data storage.

    Google ML Kit processes photographs on your device
    for item recognition. Selected photographs are
    uploaded to Firestore when you publish a report.

    Firebase and ML Kit may process technical information
    needed for service operation and diagnostics.

    Item reports and photographs are visible to signed-in
    members. Recovery requests are restricted to the
    participating accounts and authorized administrators.

    ItemTrace does not use advertising, Google Analytics,
    GPS tracking or background location collection.

    You may delete individual reports or request deletion
    of your account and associated data.

    Account deletion requests are processed manually
    by the administrator, normally within 30 days.

    Limited records may be retained where required by
    law or necessary for legitimate security purposes.

    The public privacy website provides our support
    and external account deletion pathway.
""".trimIndent()

private data class AccountState(
    val accepted: Boolean = false,
    val deletionPending: Boolean = false,
    val exists: Boolean = false
)

@Composable
fun AccountGate(
    auth: FirebaseAuth,
    content: @Composable () -> Unit
) {

    val user = auth.currentUser ?: return

    val reference = remember(user.uid) {
        FirebaseFirestore.getInstance()
            .collection("accountControls")
            .document(user.uid)
    }

    var state by remember(user.uid) {
        mutableStateOf<AccountState?>(null)
    }

    var showAccount by remember(user.uid) {
        mutableStateOf(false)
    }

    var showDeleteDialog by remember {
        mutableStateOf(false)
    }

    var agreed by remember {
        mutableStateOf(false)
    }

    var busy by remember {
        mutableStateOf(false)
    }

    var error by remember {
        mutableStateOf("")
    }

    // Read account status from Firestore.
    DisposableEffect(reference) {

        val listener = reference.addSnapshotListener(
            MetadataChanges.INCLUDE
        ) { snapshot, exception ->

            if (exception != null) {

                state = null
                error = "Unable to verify account status."

            } else if (
                snapshot != null &&
                !snapshot.metadata.isFromCache &&
                !snapshot.metadata.hasPendingWrites()
            ) {

                state = AccountState(
                    accepted =
                        snapshot.getLong("termsVersion") ==
                                TERMS_VERSION,

                    deletionPending =
                        snapshot.getTimestamp(
                            "deletionRequestedAt"
                        ) != null,

                    exists = snapshot.exists()
                )

                busy = false
                error = ""
            }
        }

        onDispose {
            listener.remove()
        }
    }

    // Store acceptance of the current terms.
    fun acceptTerms() {

        busy = true
        error = ""

        reference.set(
            mapOf(
                "termsVersion" to TERMS_VERSION,
                "acceptedAt" to
                        FieldValue.serverTimestamp(),
                "deletionRequestedAt" to null
            )
        ).addOnFailureListener {

            busy = false
            error = "Unable to save acceptance. Try again."
        }
    }

    // Request deletion without requiring a paid backend.
    fun requestDeletion() {

        val current = state ?: return

        busy = true
        error = ""

        val task = if (current.exists) {

            reference.update(
                "deletionRequestedAt",
                FieldValue.serverTimestamp()
            )

        } else {

            reference.set(
                mapOf(
                    "termsVersion" to 0L,
                    "acceptedAt" to null,
                    "deletionRequestedAt" to
                            FieldValue.serverTimestamp()
                )
            )
        }

        task.addOnSuccessListener {

            showDeleteDialog = false
            showAccount = false
            busy = false

            state = current.copy(
                exists = true,
                deletionPending = true
            )

        }.addOnFailureListener {

            busy = false
            error = "Unable to submit deletion request."
        }
    }

    val current = state

    when {

        current == null -> {

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),

                horizontalAlignment =
                    Alignment.CenterHorizontally,

                verticalArrangement =
                    Arrangement.spacedBy(
                        16.dp,
                        Alignment.CenterVertically
                    )
            ) {

                if (error.isBlank()) {

                    CircularProgressIndicator()

                    Text("Verifying your account...")

                    Text(
                        "An internet connection is required.",
                        style =
                            MaterialTheme.typography.bodySmall
                    )

                } else {

                    Text(error)
                }

                TextButton(
                    onClick = { auth.signOut() }
                ) {
                    Text("Sign out")
                }
            }
        }

        current.deletionPending -> {

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),

                horizontalAlignment =
                    Alignment.CenterHorizontally,

                verticalArrangement =
                    Arrangement.spacedBy(
                        16.dp,
                        Alignment.CenterVertically
                    )
            ) {

                Text(
                    text = "Deletion requested",
                    style =
                        MaterialTheme.typography.headlineMedium
                )

                Text(
                    "Your account deletion request has " +
                            "been submitted. The administrator " +
                            "will process your account and " +
                            "associated data deletion."
                )

                Text(
                    "Your account is unavailable while " +
                            "the request is being processed."
                )

                PolicyLink(
                    "Privacy and deletion information",
                    "delete-account"
                )

                Button(
                    onClick = { auth.signOut() }
                ) {
                    Text("Sign out")
                }
            }
        }

        !current.accepted -> {

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),

                verticalArrangement =
                    Arrangement.spacedBy(16.dp)
            ) {

                Text(
                    text = "Welcome to ItemTrace",
                    style =
                        MaterialTheme.typography.headlineLarge
                )

                Text(
                    "Please review our community rules " +
                            "before using the application."
                )

                PolicyCard(
                    heading = "Terms and Conditions",
                    body = termsText
                )

                PolicyCard(
                    heading = "Privacy Policy",
                    body = privacyText
                )

                Row(
                    verticalAlignment =
                        Alignment.CenterVertically
                ) {

                    Checkbox(
                        checked = agreed,
                        enabled = !busy,
                        onCheckedChange = { agreed = it }
                    )

                    Text(
                        "I accept the Terms of Use and " +
                                "acknowledge the Privacy Policy."
                    )
                }

                if (error.isNotBlank()) {

                    Text(
                        error,
                        color =
                            MaterialTheme.colorScheme.error
                    )
                }

                Button(
                    onClick = { acceptTerms() },

                    enabled = agreed && !busy,

                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),

                    shape = RoundedCornerShape(16.dp)
                ) {

                    Text(
                        if (busy) {
                            "Saving..."
                        } else {
                            "Accept and continue"
                        }
                    )
                }

                TextButton(
                    enabled = !busy,
                    onClick = { showDeleteDialog = true }
                ) {
                    Text("Delete account")
                }

                TextButton(
                    enabled = !busy,
                    onClick = { auth.signOut() }
                ) {
                    Text("Sign out")
                }
            }
        }

        showAccount -> {

            BackHandler(enabled = !busy) {
                showAccount = false
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),

                verticalArrangement =
                    Arrangement.spacedBy(16.dp)
            ) {

                TextButton(
                    enabled = !busy,
                    onClick = { showAccount = false }
                ) {
                    Text("‹ Back")
                }

                Text(
                    text = "Privacy & account",
                    style =
                        MaterialTheme.typography.headlineLarge
                )

                Text(user.email.orEmpty())

                PolicyCard(
                    heading = "Privacy Policy",
                    body = privacyText
                )

                PolicyCard(
                    heading = "Community Guidelines",
                    body = termsText
                )

                PolicyLink(
                    "Open privacy website",
                    "privacy"
                )

                PolicyLink(
                    "Account deletion information",
                    "delete-account"
                )

                HorizontalDivider()

                Text(
                    "Delete your account",
                    style =
                        MaterialTheme.typography.titleLarge
                )

                Text(
                    "Request permanent deletion of your " +
                            "account and associated data."
                )

                OutlinedButton(
                    onClick = { showDeleteDialog = true },

                    enabled = !busy,

                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),

                    colors =
                        ButtonDefaults.outlinedButtonColors(
                            contentColor =
                                MaterialTheme.colorScheme.error
                        )
                ) {
                    Text("Delete account")
                }

                if (error.isNotBlank()) {
                    Text(
                        error,
                        color =
                            MaterialTheme.colorScheme.error
                    )
                }

                TextButton(
                    enabled = !busy,
                    onClick = { auth.signOut() }
                ) {
                    Text("Sign out")
                }
            }
        }

        else -> {

            Column(
                modifier = Modifier.fillMaxSize()
            ) {

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),

                    horizontalArrangement =
                        Arrangement.End
                ) {

                    TextButton(
                        onClick = { showAccount = true }
                    ) {
                        Text("Privacy & account")
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {

                    content()
                }
            }
        }
    }

    if (showDeleteDialog) {

        AlertDialog(

            onDismissRequest = {

                if (!busy) {
                    showDeleteDialog = false
                }
            },

            title = {
                Text("Delete your account?")
            },

            text = {

                Column(
                    verticalArrangement =
                        Arrangement.spacedBy(12.dp)
                ) {

                    Text(
                        "This requests permanent deletion " +
                                "of your account, reports, " +
                                "photographs, recovery requests " +
                                "and associated personal data."
                    )

                    Text(
                        "You will lose access to ItemTrace " +
                                "while the request is processed."
                    )

                    if (error.isNotBlank()) {

                        Text(
                            error,
                            color =
                                MaterialTheme.colorScheme.error
                        )
                    }
                }
            },

            confirmButton = {

                TextButton(
                    enabled = !busy,

                    onClick = { requestDeletion() }
                ) {

                    Text(
                        text = if (busy) {
                            "Submitting..."
                        } else {
                            "Request deletion"
                        },

                        color =
                            MaterialTheme.colorScheme.error
                    )
                }
            },

            dismissButton = {

                TextButton(
                    enabled = !busy,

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

@Composable
private fun PolicyCard(
    heading: String,
    body: String
) {

    Card(
        modifier = Modifier.fillMaxWidth(),

        shape = RoundedCornerShape(20.dp),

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

            Text(
                heading,
                style =
                    MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Text(
                body,
                style =
                    MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
private fun PolicyLink(
    label: String,
    section: String
) {

    val uriHandler = LocalUriHandler.current

    var failed by remember {
        mutableStateOf(false)
    }

    TextButton(
        onClick = {

            try {

                uriHandler.openUri(
                    "$POLICY_URL#$section"
                )

            } catch (_: Exception) {

                failed = true
            }
        }
    ) {
        Text(label)
    }

    if (failed) {
        Text("Unable to open the website.")
    }
}