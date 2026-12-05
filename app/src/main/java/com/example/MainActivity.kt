package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Workspaces
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.AuthScreen
import com.example.auth.attemptAutoSignIn
import com.example.auth.signOutUser
import com.example.data.local.PreferencesRepository
import com.example.data.model.Course
import com.example.data.model.UserRole
import com.example.data.remote.AcademyRepository
import com.example.data.remote.AdminRepository
import com.example.ui.components.BankTransferCheckoutDialog
import com.example.ui.screens.InstructorPortalScreen
import com.example.ui.screens.LearningWorkspaceScreen
import com.example.ui.screens.PublicPortalScreen
import com.example.ui.screens.StudentDashboardScreen
import com.example.ui.screens.SuperAdminPortalScreen
import com.example.ui.theme.DebelsAcademyTheme
import com.example.ui.theme.DeepNavy
import com.example.ui.viewmodel.AcademyViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val prefsRepo = remember { PreferencesRepository(applicationContext) }
            val isDarkMode by prefsRepo.isDarkMode.collectAsStateWithLifecycle(initialValue = false)

            DebelsAcademyTheme(darkTheme = isDarkMode) {
                AppContent(prefsRepo = prefsRepo)
            }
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

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        if (currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        val uid = user.uid
        key(uid) {
            val viewModel: AcademyViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY])
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        AcademyViewModel(
                            academyRepo = AcademyRepository(db),
                            adminRepo = AdminRepository(db),
                            prefsRepo = prefsRepo,
                            currentUserId = uid
                        )
                    }
                }
            )
            AuthenticatedAcademyShell(
                viewModel = viewModel,
                onSignOut = {
                    signOutUser(credentialManager, scope) {
                        currentUser = null
                    }
                }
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
                            Text(
                                text = "Debels Tech Academy",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White
                            )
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
