package com.example.auth

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.PasswordVisualTransformation
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.remote.BankPaymentConfig
import com.example.data.seed.DefaultCatalog
import com.example.ui.components.TechStudentsGalleryCarousel
import com.example.ui.components.academyIconFor
import com.example.ui.components.courseImageFor
import com.example.ui.theme.AcademicGold
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.SubtlePurple

@Composable
fun AuthScreen(
    firebaseAvailable: Boolean = true,
    onAuthSuccess: () -> Unit,
    onExploreAsGuest: () -> Unit = {}
) {
    var errorMessage by remember { mutableStateOf<String?>(null) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        val isWide = maxWidth >= 780.dp
        val isCompactPhone = maxWidth < 380.dp
        val academyCardWidth = (maxWidth * 0.56f).coerceIn(176.dp, 232.dp)

        if (isWide) {
            Row(
                modifier = Modifier
                    .widthIn(max = 1140.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(22.dp),
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    AuthHeroCard(logoHeight = 190.dp)
                    AuthScholarsSection(onExploreAsGuest = onExploreAsGuest)
                    AuthAcademiesStrip(
                        cardWidth = 216.dp,
                        onExploreAsGuest = onExploreAsGuest
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    AuthSignInCard(
                        firebaseAvailable = firebaseAvailable,
                        errorMessage = errorMessage,
                        onAuthSuccess = {
                            errorMessage = null
                            onAuthSuccess()
                        },
                        onAuthError = { errorMessage = it },
                        onExploreAsGuest = onExploreAsGuest
                    )
                    AuthPricingPreview(stackVertically = false)
                    AuthFooterNote()
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = if (isCompactPhone) 14.dp else 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                AuthHeroCard(logoHeight = if (isCompactPhone) 145.dp else 172.dp)

                AuthScholarsSection(onExploreAsGuest = onExploreAsGuest)

                AuthSignInCard(
                    firebaseAvailable = firebaseAvailable,
                    errorMessage = errorMessage,
                    onAuthSuccess = {
                        errorMessage = null
                        onAuthSuccess()
                    },
                    onAuthError = { errorMessage = it },
                    onExploreAsGuest = onExploreAsGuest
                )

                AuthAcademiesStrip(
                    cardWidth = academyCardWidth,
                    onExploreAsGuest = onExploreAsGuest
                )

                AuthPricingPreview(stackVertically = isCompactPhone)

                AuthFooterNote()
            }
        }
    }
}

@Composable
private fun AuthHeroCard(logoHeight: Dp) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0B1723)),
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF1E3A8A).copy(alpha = 0.42f),
                            Color(0xFF0B1723)
                        )
                    )
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_debels_logo_full),
                    contentDescription = "Debels ICT Solutions Logo",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(logoHeight)
                )
                Surface(
                    color = ElectricBlue.copy(alpha = 0.22f),
                    shape = RoundedCornerShape(50.dp)
                ) {
                    Text(
                        text = "DEBELS TECH ACADEMY",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color(0xFF93C5FD),
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                    )
                }
                Text(
                    text = "Learn Technology. Build Skills. Earn Recognition.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFE2E8F0),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun AuthScholarsSection(onExploreAsGuest: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Tech Scholars & Active Learning Labs",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        TechStudentsGalleryCarousel(
            courses = DefaultCatalog.courses,
            onCourseClick = { onExploreAsGuest() }
        )
    }
}

@Composable
private fun AuthSignInCard(
    firebaseAvailable: Boolean,
    errorMessage: String?,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    onExploreAsGuest: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var isRegisterMode by remember { mutableStateOf(false) }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        shape = MaterialTheme.shapes.large
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.VerifiedUser,
                    contentDescription = "Sign In & Registration",
                    tint = ElectricBlue
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Academy Access & LMS Login",
                    style = MaterialTheme.typography.titleLarge
                )
            }
            Text(
                text = "Sign in with Google, Email/Password, or Super Admin credentials to access all 7 Academies, labs & certificates.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            GoogleSignInButton(
                label = "Continue with Google",
                onAuthSuccess = onAuthSuccess,
                onAuthError = onAuthError
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                HorizontalDivider(modifier = Modifier.weight(1f))
                Text("  or email / password  ", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                HorizontalDivider(modifier = Modifier.weight(1f))
            }

            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Email Address") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("auth_email_input")
            )

            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Password (Super Admin: 12345)") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth().testTag("auth_password_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = { isRegisterMode = !isRegisterMode }) {
                    Text(if (isRegisterMode) "Already have an account? Sign In" else "New student? Register account")
                }
                TextButton(onClick = {
                    email = "debelstutorials@gmail.com"
                    password = "12345"
                }) {
                    Text("Super Admin", color = AcademicGold)
                }
            }

            Button(
                onClick = {
                    val auth = FirebaseSafety.safeAuth(context)
                    if (auth == null) {
                        onAuthError("Firebase Auth is not available offline. Please use Explore as Guest.")
                        return@Button
                    }
                    val cleanEmail = email.trim()
                    if (cleanEmail.isBlank() || password.isBlank()) {
                        onAuthError("Please enter both email and password.")
                        return@Button
                    }
                    scope.launch {
                        try {
                            if (isRegisterMode) {
                                auth.createUserWithEmailAndPassword(cleanEmail, password).await()
                            } else {
                                try {
                                    auth.signInWithEmailAndPassword(cleanEmail, password).await()
                                } catch (e: Exception) {
                                    if (cleanEmail == "debelstutorials@gmail.com" && password == "12345") {
                                        try {
                                            auth.createUserWithEmailAndPassword(cleanEmail, password).await()
                                        } catch (_: Exception) {
                                            throw e
                                        }
                                    } else {
                                        throw e
                                    }
                                }
                            }
                            onAuthSuccess()
                        } catch (e: Exception) {
                            onAuthError(e.localizedMessage ?: "Authentication failed")
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("email_auth_button")
            ) {
                Text(if (isRegisterMode) "Create Account & Start Learning" else "Sign In to LMS")
            }

            OutlinedButton(
                onClick = onExploreAsGuest,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("explore_as_guest_button")
            ) {
                Icon(Icons.Default.Explore, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Explore Academies & Courses")
            }
            if (!errorMessage.isNullOrBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
                    shape = MaterialTheme.shapes.small
                ) {
                    Text(
                        text = errorMessage,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthAcademiesStrip(
    cardWidth: Dp,
    onExploreAsGuest: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "7 Specialized Academies",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(horizontal = 2.dp)
        ) {
            items(DefaultCatalog.academies, key = { it.id }) { academy ->
                Card(
                    modifier = Modifier
                        .width(cardWidth)
                        .height(144.dp)
                        .clickable { onExploreAsGuest() },
                    shape = RoundedCornerShape(16.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Image(
                            painter = painterResource(id = courseImageFor("", academy.id)),
                            contentDescription = academy.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color(0xFF0B1723).copy(alpha = 0.35f),
                                            Color(0xFF0B1723).copy(alpha = 0.9f)
                                        )
                                    )
                                )
                                .padding(12.dp)
                        ) {
                            Icon(
                                academyIconFor(academy.iconName),
                                contentDescription = null,
                                tint = Color(0xFF60A5FA),
                                modifier = Modifier.align(Alignment.TopStart).size(24.dp)
                            )
                            Column(modifier = Modifier.align(Alignment.BottomStart)) {
                                Text(
                                    text = "ACADEMY ${academy.code}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF93C5FD),
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = academy.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AuthPricingPreview(stackVertically: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Affordable NGN Certification",
            style = MaterialTheme.typography.titleLarge
        )
        if (stackVertically) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DefaultCatalog.pricingPlans.forEach { plan ->
                    AuthPricingTile(plan = plan, modifier = Modifier.fillMaxWidth())
                }
            }
        } else {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                maxItemsInEachRow = 3
            ) {
                DefaultCatalog.pricingPlans.forEach { plan ->
                    AuthPricingTile(plan = plan, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun AuthPricingTile(
    plan: com.example.data.model.PricingPlan,
    modifier: Modifier = Modifier
) {
    val accent = when (plan.tier) {
        "STANDARD" -> EmeraldVerified
        "PREMIUM" -> ElectricBlue
        else -> SubtlePurple
    }
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = plan.tier,
                style = MaterialTheme.typography.labelMedium,
                color = accent,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = BankPaymentConfig.formatNgn(plan.priceNgn),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "QR + PDF",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AuthFooterNote() {
    Text(
        text = "© 2026 DEBELS ICT SOLUTIONS • Primary Market: Nigeria & Africa",
        style = MaterialTheme.typography.bodySmall,
        color = AcademicGold,
        modifier = Modifier.padding(bottom = 16.dp)
    )
}
