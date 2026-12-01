package com.example.itemtrace

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.itemtrace.ui.screens.AccountGate
import com.example.itemtrace.ui.screens.AuthScreen
import com.example.itemtrace.ui.screens.HomeScreen
import com.example.itemtrace.ui.theme.ItemTraceTheme
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.MemoryCacheSettings
import kotlin.math.cos
import kotlin.math.sin

class MainActivity : ComponentActivity() {

    companion object {
        private var firestoreConfigured = false
    }

    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)

        enableEdgeToEdge()

        // Avoid persisting private Firestore data
        // on the device between app sessions.
        if (!firestoreConfigured) {

            FirebaseFirestore.getInstance()
                .firestoreSettings =
                FirebaseFirestoreSettings.Builder()
                    .setLocalCacheSettings(
                        MemoryCacheSettings.newBuilder()
                            .build()
                    )
                    .build()

            firestoreConfigured = true
        }

        val preferences = getSharedPreferences(
            "itemtrace_preferences",
            Context.MODE_PRIVATE
        )

        setContent {

            val systemDarkTheme = isSystemInDarkTheme()

            var darkTheme by remember {

                mutableStateOf(
                    preferences.getBoolean(
                        "dark_theme",
                        systemDarkTheme
                    )
                )
            }

            SideEffect {

                val controller =
                    WindowCompat.getInsetsController(
                        window,
                        window.decorView
                    )

                controller.isAppearanceLightStatusBars =
                    !darkTheme

                controller.isAppearanceLightNavigationBars =
                    !darkTheme
            }

            ItemTraceTheme(
                darkTheme = darkTheme
            ) {

                Surface(
                    modifier = Modifier.fillMaxSize(),

                    color =
                        MaterialTheme.colorScheme.background
                ) {

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .safeDrawingPadding()
                    ) {

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),

                            horizontalArrangement =
                                Arrangement.End,

                            verticalAlignment =
                                Alignment.CenterVertically
                        ) {

                            ThemeToggleButton(

                                darkTheme = darkTheme,

                                onClick = {

                                    darkTheme = !darkTheme

                                    preferences.edit()
                                        .putBoolean(
                                            "dark_theme",
                                            darkTheme
                                        )
                                        .apply()
                                }
                            )
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {

                            ItemTraceApp()
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ThemeToggleButton(
    darkTheme: Boolean,
    onClick: () -> Unit
) {

    val iconColor =
        MaterialTheme.colorScheme.primary

    IconButton(
        onClick = onClick,

        modifier = Modifier.semantics {

            contentDescription = if (darkTheme) {

                "Switch to light mode"

            } else {

                "Switch to dark mode"
            }
        }
    ) {

        Canvas(
            modifier = Modifier.size(24.dp)
        ) {

            val w = size.width
            val h = size.height

            if (darkTheme) {

                // Sun icon
                drawCircle(
                    color = iconColor,
                    radius = w * 0.23f,
                    center = center
                )

                for (i in 0 until 8) {

                    val angle = i * Math.PI / 4

                    val startRadius = w * 0.33f
                    val endRadius = w * 0.46f

                    val start = Offset(
                        x = center.x +
                                cos(angle).toFloat() *
                                startRadius,

                        y = center.y +
                                sin(angle).toFloat() *
                                startRadius
                    )

                    val end = Offset(
                        x = center.x +
                                cos(angle).toFloat() *
                                endRadius,

                        y = center.y +
                                sin(angle).toFloat() *
                                endRadius
                    )

                    drawLine(
                        color = iconColor,
                        start = start,
                        end = end,
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

            } else {

                // Crescent moon icon
                val moonPath = Path().apply {

                    moveTo(
                        w * 0.55f,
                        h * 0.08f
                    )

                    cubicTo(
                        w * 0.05f,
                        h * 0.12f,
                        -w * 0.02f,
                        h * 0.75f,
                        w * 0.43f,
                        h * 0.92f
                    )

                    cubicTo(
                        w * 0.68f,
                        h * 1.02f,
                        w * 0.92f,
                        h * 0.82f,
                        w * 0.95f,
                        h * 0.62f
                    )

                    cubicTo(
                        w * 0.52f,
                        h * 0.79f,
                        w * 0.28f,
                        h * 0.36f,
                        w * 0.55f,
                        h * 0.08f
                    )

                    close()
                }

                drawPath(
                    path = moonPath,
                    color = iconColor
                )
            }
        }
    }
}

@Composable
fun ItemTraceApp() {

    val auth = remember {
        FirebaseAuth.getInstance()
    }

    var currentUser by remember {
        mutableStateOf<FirebaseUser?>(auth.currentUser)
    }

    DisposableEffect(auth) {

        val listener = FirebaseAuth.AuthStateListener {

            currentUser = it.currentUser
        }

        auth.addAuthStateListener(listener)

        onDispose {
            auth.removeAuthStateListener(listener)
        }
    }

    val user = currentUser

    if (user == null) {

        AuthScreen(auth = auth)

    } else {

        key(user.uid) {

            AccountGate(auth = auth) {

                HomeScreen(auth = auth)
            }
        }
    }
}