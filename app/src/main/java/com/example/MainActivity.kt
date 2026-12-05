package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Workspaces
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.AuthScreen
import com.example.auth.FirebaseSafety
import com.example.auth.attemptAutoSignIn
import com.example.auth.signOutUser
import com.example.data.local.PreferencesRepository
import com.example.data.model.Course
import com.example.data.model.UserRole
import com.example.data.remote.AcademyRepository
import com.example.data.remote.AdminRepository
import com.example.data.seed.DefaultCatalog
import com.example.ui.components.BankTransferCheckoutDialog
import com.example.ui.components.DebelsLogoBadge
import com.example.ui.screens.InstructorPortalScreen
import com.example.ui.screens.LearningWorkspaceScreen
import com.example.ui.screens.PublicPortalScreen
import com.example.ui.screens.StudentDashboardScreen
import com.example.ui.screens.SuperAdminPortalScreen
import com.example.ui.theme.DebelsAcademyTheme
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.viewmodel.AcademyDashboardState
import com.example.ui.viewmodel.AcademyViewModel
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val prefsRepo = remember { PreferencesRepository(applicationContext) }
            val isDarkMode by prefsRepo.isDarkMode.collectAsStateWithLifecycle(initialValue = false)
            var showSplash by remember { mutableStateOf(true) }

            LaunchedEffect(Unit) {
                delay(1450L)
                showSplash = false
            }

            DebelsAcademyTheme(darkTheme = isDarkMode) {
                Box(modifier = Modifier.fillMaxSize()) {
                    AppContent(prefsRepo = prefsRepo)

                    AnimatedVisibility(
                        visible = showSplash,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        DebelsSplashScreen()
                    }
                }
            }
        }
    }
}

@Composable
private fun DebelsSplashScreen() {
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { started = true }

    val logoScale by animateFloatAsState(
        targetValue = if (started) 1f else 0.84f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "splash_logo_scale"
    )
    val logoAlpha by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        label = "splash_logo_alpha"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0B1723),
                        Color(0xFF0E2034),
                        Color(0xFF0B1723)
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_debels_logo_full),
                contentDescription = "Debels ICT Solutions Logo",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .scale(logoScale)
                    .alpha(logoAlpha)
                    .clip(RoundedCornerShape(22.dp))
            )

            Spacer(modifier = Modifier.height(24.dp))

            Surface(
                color = ElectricBlue.copy(alpha = 0.16f),
                shape = RoundedCornerShape(50.dp)
            ) {
                Text(
                    text = "DEBELS TECH ACADEMY",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color(0xFF60A5FA),
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Learn Technology. Build Skills. Earn Recognition.",
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFCBD5E1),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(28.dp))

            LinearProgressIndicator(
                color = Color(0xFF38BDF8),
                trackColor = Color(0xFF1E3A5F),
                modifier = Modifier
                    .width(180.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(50.dp))
            )
        }
    }
}

private enum class AppDestination(val label: String, val icon: ImageVector) {
    EXPLORE("Explore", Icons.Default.Explore),
    STUDENT("My LMS", Icons.Default.School),
    INSTRUCTOR("Instructor", Icons.Default.Workspaces),
    ADMIN("Admin", Icons.Default.AdminPanelSettings)
}

@Composable
fun AppContent(prefsRepo: PreferencesRepository) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val firebaseAvailable = remember(context) { FirebaseSafety.isFirebaseAvailable(context) }
    val firebaseAuth = remember(context) { FirebaseSafety.safeAuth(context) }
    var currentUser by remember { mutableStateOf(firebaseAuth?.currentUser) }
    var isGuestExploreMode by remember { mutableStateOf(false) }

    DisposableEffect(firebaseAuth) {
        if (firebaseAuth == null) {
            onDispose { }
        } else {
            val listener = FirebaseAuth.AuthStateListener { auth ->
                currentUser = auth.currentUser
                if (auth.currentUser != null) {
                    isGuestExploreMode = false
                }
            }
            firebaseAuth.addAuthStateListener(listener)
            onDispose { firebaseAuth.removeAuthStateListener(listener) }
        }
    }

    LaunchedEffect(firebaseAuth) {
        if (firebaseAuth != null && currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { currentUser = firebaseAuth.currentUser },
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    val user = currentUser
    val isDarkMode by prefsRepo.isDarkMode.collectAsStateWithLifecycle(initialValue = false)

    if (user == null) {
        if (isGuestExploreMode) {
            BackHandler { isGuestExploreMode = false }
            GuestCatalogShell(
                isDarkMode = isDarkMode,
                firebaseAvailable = firebaseAvailable,
                onToggleDarkMode = { enabled -> scope.launch { prefsRepo.setDarkMode(enabled) } },
                onRequestSignIn = { isGuestExploreMode = false }
            )
        } else {
            AuthScreen(
                firebaseAvailable = firebaseAvailable,
                onAuthSuccess = { currentUser = firebaseAuth?.currentUser },
                onExploreAsGuest = { isGuestExploreMode = true }
            )
        }
    } else {
        val uid = user.uid
        val databaseId = context.getString(R.string.firestore_database_id)
        val db = remember(uid, databaseId) { FirebaseSafety.safeFirestore(context, databaseId) }
        if (db == null || firebaseAuth == null) {
            GuestCatalogShell(
                isDarkMode = isDarkMode,
                firebaseAvailable = false,
                onToggleDarkMode = { enabled -> scope.launch { prefsRepo.setDarkMode(enabled) } },
                onRequestSignIn = { currentUser = null }
            )
        } else {
            key(uid) {
                val viewModel: AcademyViewModel = viewModel(
                    key = uid,
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            val appDbId = app.getString(R.string.firestore_database_id)
                            val firestoreDb = requireNotNull(FirebaseSafety.safeFirestore(app, appDbId))
                            AcademyViewModel(
                                academyRepo = AcademyRepository(firestoreDb, firebaseAuth),
                                adminRepo = AdminRepository(firestoreDb, firebaseAuth),
                                prefsRepo = prefsRepo,
                                currentUserId = uid
                            )
                        }
                    }
                )
                AuthenticatedAcademyShell(
                    viewModel = viewModel,
                    onSignOut = {
                        signOutUser(credentialManager, scope, context) {
                            currentUser = null
                        }
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GuestCatalogShell(
    isDarkMode: Boolean,
    firebaseAvailable: Boolean,
    onToggleDarkMode: (Boolean) -> Unit,
    onRequestSignIn: () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val guestState = remember(isDarkMode) {
        AcademyDashboardState(
            isLoading = false,
            academies = DefaultCatalog.academies,
            courses = DefaultCatalog.courses,
            labs = DefaultCatalog.labs,
            exams = DefaultCatalog.examinations,
            pricingPlans = DefaultCatalog.pricingPlans,
            cmsContent = DefaultCatalog.cmsContent,
            isDarkMode = isDarkMode
        )
    }

    fun promptAuth(actionLabel: String) {
        scope.launch {
            val msg = if (firebaseAvailable) {
                "Sign in with Google to $actionLabel."
            } else {
                "Add google-services.json (GOOGLE_SERVICES_JSON secret) to enable Google Sign-In & cloud sync to $actionLabel."
            }
            snackbarHostState.showSnackbar(msg)
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        DebelsLogoBadge(size = 34.dp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Debels Tech Academy",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = DeepNavy),
                actions = {
                    IconButton(
                        onClick = { onToggleDarkMode(!isDarkMode) },
                        modifier = Modifier.testTag("guest_toggle_theme_button")
                    ) {
                        Icon(
                            if (isDarkMode) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = "Toggle dark or light theme",
                            tint = Color.White
                        )
                    }
                    TextButton(
                        onClick = onRequestSignIn,
                        colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFF93C5FD)),
                        modifier = Modifier.testTag("guest_sign_in_button")
                    ) {
                        Icon(Icons.Default.Login, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Sign In")
                    }
                },
                modifier = Modifier.statusBarsPadding()
            )
        }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            PublicPortalScreen(
                state = guestState,
                verifiedCert = null,
                verifySearched = false,
                onOpenCourse = { promptAuth("open course lessons, labs & exams") },
                onEnrollCourse = { promptAuth("enroll in courses") },
                onVerifyCertificate = { promptAuth("verify certificates online") },
                onSubmitContact = { _, _ -> promptAuth("send an inquiry") }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedAcademyShell(
    viewModel: AcademyViewModel,
    onSignOut: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val verifiedCert by viewModel.verifiedCertResult.collectAsStateWithLifecycle()
    val verifySearched by viewModel.verifySearched.collectAsStateWithLifecycle()
    val bankPaymentModal by viewModel.bankPaymentModal.collectAsStateWithLifecycle()

    var activeDestination by remember { mutableStateOf(AppDestination.EXPLORE) }
    var activeCourseWorkspace by remember { mutableStateOf<Course?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.bannerMessage, state.errorMessage) {
        val msg = state.errorMessage ?: state.bannerMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    val availableDestinations = remember(state.role) {
        when (state.role) {
            UserRole.SUPER_ADMIN, UserRole.ADMIN -> AppDestination.entries
            UserRole.INSTRUCTOR -> listOf(AppDestination.EXPLORE, AppDestination.STUDENT, AppDestination.INSTRUCTOR)
            UserRole.STUDENT -> listOf(AppDestination.EXPLORE, AppDestination.STUDENT)
        }
    }

    if (activeCourseWorkspace != null) {
        LearningWorkspaceScreen(
            course = activeCourseWorkspace!!,
            state = state,
            viewModel = viewModel,
            onBack = { activeCourseWorkspace = null }
        )
    } else {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 680.dp

            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    TopAppBar(
                        title = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                DebelsLogoBadge(size = 34.dp)
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Debels Tech Academy",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = DeepNavy),
                        actions = {
                            IconButton(
                                onClick = { viewModel.toggleDarkMode(!state.isDarkMode) },
                                modifier = Modifier.testTag("toggle_theme_button")
                            ) {
                                Icon(
                                    if (state.isDarkMode) Icons.Default.LightMode else Icons.Default.DarkMode,
                                    contentDescription = "Toggle dark or light theme",
                                    tint = Color.White
                                )
                            }
                            IconButton(
                                onClick = onSignOut,
                                modifier = Modifier.testTag("sign_out_button")
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.ExitToApp,
                                    contentDescription = "Sign out",
                                    tint = Color.White
                                )
                            }
                        },
                        modifier = Modifier.statusBarsPadding()
                    )
                },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar {
                            availableDestinations.forEach { dest ->
                                NavigationBarItem(
                                    selected = activeDestination == dest,
                                    onClick = { activeDestination = dest },
                                    icon = { Icon(dest.icon, contentDescription = dest.label) },
                                    label = { Text(dest.label) },
                                    modifier = Modifier.testTag("nav_${dest.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                    if (useRail) {
                        NavigationRail {
                            availableDestinations.forEach { dest ->
                                NavigationRailItem(
                                    selected = activeDestination == dest,
                                    onClick = { activeDestination = dest },
                                    icon = { Icon(dest.icon, contentDescription = dest.label) },
                                    label = { Text(dest.label) },
                                    modifier = Modifier.testTag("rail_${dest.name.lowercase()}")
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        when (activeDestination) {
                            AppDestination.EXPLORE -> PublicPortalScreen(
                                state = state,
                                verifiedCert = verifiedCert,
                                verifySearched = verifySearched,
                                onOpenCourse = { activeCourseWorkspace = it },
                                onEnrollCourse = { c -> viewModel.enrollInCourse(c, c.lessonCount.toInt()) },
                                onVerifyCertificate = { viewModel.verifyCertificate(it) },
                                onSubmitContact = { s, m -> viewModel.submitContactInquiry(s, m) }
                            )
                            AppDestination.STUDENT -> StudentDashboardScreen(
                                state = state,
                                onOpenCourse = { activeCourseWorkspace = it },
                                onOpenCertificationCheckout = { c, enr -> viewModel.openCertificationCheckout(c, enr) },
                                onResubmitReceipt = { p -> viewModel.openReceiptResubmitModal(p) },
                                onIssueFromVerifiedPayment = { p -> viewModel.issueCertificateFromVerifiedPayment(p) },
                                onUpdateProfile = { n, p, c, b, u, e -> viewModel.updateProfile(n, p, c, b, u, e) },
                                onMarkNotificationRead = { viewModel.markNotificationRead(it) }
                            )
                            AppDestination.INSTRUCTOR -> InstructorPortalScreen(
                                state = state,
                                onCreateCourse = { a, t, s, l, h, p, tier -> viewModel.createCourse(a, t, s, l, h, p, tier) },
                                onGradeLab = { id, sc, fb -> viewModel.gradeLabSubmission(id, sc, fb) },
                                onGradeExam = { id, sc, fb -> viewModel.gradeExamAttempt(id, sc, fb) },
                                onOpenCourse = { activeCourseWorkspace = it }
                            )
                            AppDestination.ADMIN -> SuperAdminPortalScreen(
                                state = state,
                                onSeedCatalog = { viewModel.seedCatalogNow() },
                                onUpdateUserRole = { u, r, st -> viewModel.updateUserRoleAndStatus(u, r, st) },
                                onCreateAcademy = { c, t, d, tp -> viewModel.createAcademy(c, t, d, tp) },
                                onCreateCourse = { a, t, s, l, h, p, tier -> viewModel.createCourse(a, t, s, l, h, p, tier) },
                                onUpdateCertStatus = { id, st, rs -> viewModel.updateCertificateStatus(id, st, rs) },
                                onUpdatePricing = { plan, np -> viewModel.updatePricingPlan(plan, np) },
                                onReviewBankPayment = { p, st, v, note -> viewModel.adminReviewBankPayment(p, st, v, note) },
                                onUpsertCms = { id, tp, sl, ti, sub, bd -> viewModel.upsertCms(id, tp, sl, ti, sub, bd) }
                            )
                        }
                    }
                }
            }
        }
    }

    BankTransferCheckoutDialog(
        state = bankPaymentModal,
        defaultPayerName = state.profile?.fullName.orEmpty(),
        onDismiss = { viewModel.closeBankPaymentModal() },
        onSubmitReceipt = { channel, payerName, payerBank, transferRef, fileName, base64 ->
            viewModel.submitBankPaymentReceipt(
                channel = channel,
                payerName = payerName,
                payerBank = payerBank,
                transferReference = transferRef,
                receiptFileName = fileName,
                receiptImageBase64 = base64
            )
        }
    )
}
