package com.example.itemtrace.ui.screens

import android.util.Patterns
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth

@Composable
fun AuthScreen(auth: FirebaseAuth) {

    // Authentication mode
    var mode by rememberSaveable {
        mutableStateOf("LOGIN")
    }

    // User input
    var email by rememberSaveable {
        mutableStateOf("")
    }

    var password by remember {
        mutableStateOf("")
    }

    var confirmPassword by remember {
        mutableStateOf("")
    }

    var passwordVisible by remember {
        mutableStateOf(false)
    }

    // UI state
    var isLoading by remember {
        mutableStateOf(false)
    }

    var errorMessage by remember {
        mutableStateOf("")
    }

    var successMessage by remember {
        mutableStateOf("")
    }

    val isRegister = mode == "REGISTER"
    val isReset = mode == "RESET"

    fun changeMode(newMode: String) {
        mode = newMode
        password = ""
        confirmPassword = ""
        passwordVisible = false
        errorMessage = ""
        successMessage = ""
    }

    BackHandler(
        enabled = mode != "LOGIN" && !isLoading
    ) {
        changeMode("LOGIN")
    }

    fun authenticate() {

        errorMessage = ""
        successMessage = ""

        val cleanEmail = email.trim()

        // Validate email
        if (!Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
            errorMessage = "Please enter a valid email address."
            return
        }

        // Forgot password
        if (isReset) {

            isLoading = true

            auth.sendPasswordResetEmail(cleanEmail)
                .addOnCompleteListener { task ->

                    isLoading = false

                    if (task.isSuccessful) {
                        successMessage =
                            "If an account exists, check your email for a reset link."
                    } else {
                        errorMessage =
                            "Unable to process the request. Please try again."
                    }
                }

            return
        }

        // Validate password
        if (password.isBlank()) {
            errorMessage = "Please enter your password."
            return
        }

        if (isRegister && password.length < 6) {
            errorMessage =
                "Password must contain at least 6 characters."
            return
        }

        if (isRegister && password != confirmPassword) {
            errorMessage = "Passwords do not match."
            return
        }

        isLoading = true

        // Registration or login
        val task = if (isRegister) {

            auth.createUserWithEmailAndPassword(
                cleanEmail,
                password
            )

        } else {

            auth.signInWithEmailAndPassword(
                cleanEmail,
                password
            )
        }

        task.addOnCompleteListener { result ->

            isLoading = false

            if (result.isSuccessful) {
                password = ""
                confirmPassword = ""
            } else {

                errorMessage = if (isRegister) {
                    "Unable to create your account. Check your details or try signing in."
                } else {
                    "Unable to sign in. Check your email, password and connection."
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),

        horizontalAlignment = Alignment.CenterHorizontally,

        verticalArrangement = Arrangement.Center
    ) {

        // App logo
        Box(
            modifier = Modifier
                .size(84.dp)
                .background(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF4F46E5),
                            Color(0xFF818CF8)
                        )
                    ),
                    shape = RoundedCornerShape(26.dp)
                ),

            contentAlignment = Alignment.Center
        ) {

            Text(
                text = "IT",
                color = Color.White,
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = "ItemTrace",
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground
        )

        Text(
            text = "Find what matters.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium
        )

        Spacer(modifier = Modifier.height(32.dp))

        Card(
            modifier = Modifier
                .widthIn(max = 480.dp)
                .fillMaxWidth(),

            shape = RoundedCornerShape(28.dp),

            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),

            elevation = CardDefaults.cardElevation(
                defaultElevation = 2.dp
            )
        ) {

            Column(
                modifier = Modifier.padding(24.dp)
            ) {

                Text(
                    text = when (mode) {
                        "REGISTER" -> "Create account"
                        "RESET" -> "Reset password"
                        else -> "Welcome back"
                    },

                    style = MaterialTheme.typography.headlineMedium
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = when (mode) {
                        "REGISTER" ->
                            "Join the ItemTrace community."

                        "RESET" ->
                            "Enter your registered email address."

                        else ->
                            "Sign in to find your belongings."
                    },

                    style = MaterialTheme.typography.bodyMedium,

                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(24.dp))

                // Email field
                OutlinedTextField(

                    value = email,

                    onValueChange = {
                        email = it
                        errorMessage = ""
                    },

                    label = {
                        Text("Email address")
                    },

                    placeholder = {
                        Text("you@example.com")
                    },

                    singleLine = true,

                    enabled = !isLoading,

                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email
                    ),

                    shape = RoundedCornerShape(16.dp),

                    modifier = Modifier.fillMaxWidth()
                )

                if (!isReset) {

                    Spacer(modifier = Modifier.height(14.dp))

                    // Password field
                    OutlinedTextField(

                        value = password,

                        onValueChange = {
                            password = it
                            errorMessage = ""
                        },

                        label = {
                            Text("Password")
                        },

                        singleLine = true,

                        enabled = !isLoading,

                        visualTransformation =
                            if (passwordVisible) {
                                VisualTransformation.None
                            } else {
                                PasswordVisualTransformation()
                            },

                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password
                        ),

                        trailingIcon = {

                            TextButton(
                                onClick = {
                                    passwordVisible =
                                        !passwordVisible
                                }
                            ) {
                                Text(
                                    if (passwordVisible) {
                                        "Hide"
                                    } else {
                                        "Show"
                                    }
                                )
                            }
                        },

                        shape = RoundedCornerShape(16.dp),

                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (isRegister) {

                    Spacer(modifier = Modifier.height(14.dp))

                    // Confirm password
                    OutlinedTextField(

                        value = confirmPassword,

                        onValueChange = {
                            confirmPassword = it
                            errorMessage = ""
                        },

                        label = {
                            Text("Confirm password")
                        },

                        singleLine = true,

                        enabled = !isLoading,

                        visualTransformation =
                            PasswordVisualTransformation(),

                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password
                        ),

                        shape = RoundedCornerShape(16.dp),

                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (mode == "LOGIN") {

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {

                        TextButton(
                            enabled = !isLoading,
                            onClick = {
                                changeMode("RESET")
                            }
                        ) {
                            Text("Forgot password?")
                        }
                    }
                }

                // Error message
                if (errorMessage.isNotEmpty()) {

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = errorMessage,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                // Success message
                if (successMessage.isNotEmpty()) {

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = successMessage,
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Main authentication button
                Button(

                    onClick = {
                        authenticate()
                    },

                    enabled = !isLoading,

                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),

                    shape = RoundedCornerShape(16.dp)

                ) {

                    if (isLoading) {

                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 2.dp
                        )

                    } else {

                        Text(
                            text = when (mode) {
                                "REGISTER" -> "Create account"
                                "RESET" -> "Send reset link"
                                else -> "Sign in"
                            },

                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                TextButton(

                    enabled = !isLoading,

                    onClick = {

                        if (mode == "LOGIN") {
                            changeMode("REGISTER")
                        } else {
                            changeMode("LOGIN")
                        }
                    },

                    modifier = Modifier.align(
                        Alignment.CenterHorizontally
                    )

                ) {

                    Text(
                        text = when (mode) {
                            "REGISTER" ->
                                "Already have an account? Sign in"

                            "RESET" ->
                                "Back to sign in"

                            else ->
                                "New to ItemTrace? Create account"
                        },

                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "Lost. Found. Reunited.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}