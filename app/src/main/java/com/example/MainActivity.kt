package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.SystemUpdate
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.AuthScreen
import com.example.auth.FirebaseSafety
import com.example.auth.LocalAuthManager
import com.example.auth.attemptAutoSignIn
import com.example.auth.signOutUser
import com.example.data.local.LocalLmsStore
import com.example.data.local.PreferencesRepository
import com.example.data.model.Course
import com.example.data.model.UserRole
import com.example.data.remote.AcademyRepository
import com.example.data.remote.AdminRepository
import com.example.data.remote.ModularCourseRepository
import com.example.data.seed.DefaultCatalog
import com.example.security.configureAppCheck
import com.example.ui.components.BankTransferCheckoutDialog
import com.example.ui.components.DebelsLogoBadge
import com.example.ui.components.VisitWebsiteFooterBanner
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
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            val prefsRepo = remember { PreferencesRepository(applicationContext) }
            val isDarkMode by prefsRepo.isDarkMode.collectAsStateWithLifecycle(initialValue = false)
            var showSplash by remember { mutableStateOf(true) }

            LaunchedEffect(Unit) {
                delay(1500L)
                showSplash = false
            }

            LaunchedEffect(showSplash, isDarkMode) {
                val darkBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                val lightBarStyle = SystemBarStyle.light(
                    android.graphics.Color.TRANSPARENT,
                    android.graphics.Color.TRANSPARENT
                )
                if (showSplash || isDarkMode) {
                    enableEdgeToEdge(statusBarStyle = darkBarStyle, navigationBarStyle = darkBarStyle)
                } else {
                    enableEdgeToEdge(statusBarStyle = lightBarStyle, navigationBarStyle = lightBarStyle)
                }
            }

            DebelsAcademyTheme(darkTheme = isDarkMode) {
                Box(modifier = Modifier.fillMaxSize()) {
                    AppContent(prefsRepo = prefsRepo)

                    AnimatedVisibility(
                        visible = showSplash,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        DebelsSplashScreen(
                            startupStatus = "Checking startup updates & release notes..."
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DebelsSplashScreen(
    startupStatus: String = "Checking startup updates..."
) {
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

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF071019),
                        Color(0xFF0E2034),
                        Color(0xFF0B1723)
                    )
                )
            )
    ) {
        val isCompactHeight = maxHeight < 540.dp
        val logoWidth = if (isCompactHeight) {
            (maxHeight * 0.46f).coerceIn(170.dp, 310.dp)
        } else {
            (maxWidth * 0.76f).coerceIn(220.dp, 460.dp)
        }

        // Full-bleed edge-to-edge circuit backdrop matching the attached Debels ICT Solutions background
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h * 0.44f

            // Subtle radial spotlight aura behind centered transparent logo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF2563EB).copy(alpha = 0.28f),
                        Color(0xFF0EA5E9).copy(alpha = 0.10f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = minOf(w, h) * 0.62f
                ),
                center = Offset(cx, cy),
                radius = minOf(w, h) * 0.62f
            )

            val traceStroke = Stroke(
                width = (minOf(w, h) * 0.0038f).coerceIn(2f, 5f),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
            val traceColor = Color(0xFF38BDF8).copy(alpha = 0.16f)
            val nodeColor = Color(0xFF60A5FA).copy(alpha = 0.28f)
            val goldNodeColor = Color(0xFFF59E0B).copy(alpha = 0.24f)

            fun drawCircuitArm(points: List<Offset>, goldTip: Boolean = false) {
                val path = Path().apply {
                    moveTo(points.first().x, points.first().y)
                    for (idx in 1 until points.size) {
                        lineTo(points[idx].x, points[idx].y)
                    }
                }
                drawPath(path = path, color = traceColor, style = traceStroke)
                val endPt = points.last()
                drawCircle(
                    color = if (goldTip) goldNodeColor else nodeColor,
                    radius = (minOf(w, h) * 0.008f).coerceIn(4f, 8f),
                    center = endPt
                )
            }

            // Left & right full-screen circuit board traces
            drawCircuitArm(listOf(Offset(0f, h * 0.16f), Offset(w * 0.14f, h * 0.16f), Offset(w * 0.24f, h * 0.24f)))
            drawCircuitArm(listOf(Offset(0f, h * 0.30f), Offset(w * 0.18f, h * 0.30f), Offset(w * 0.26f, h * 0.38f)), goldTip = true)
            drawCircuitArm(listOf(Offset(0f, h * 0.56f), Offset(w * 0.15f, h * 0.56f), Offset(w * 0.24f, h * 0.48f)))
            drawCircuitArm(listOf(Offset(0f, h * 0.74f), Offset(w * 0.19f, h * 0.74f), Offset(w * 0.28f, h * 0.65f)))

            drawCircuitArm(listOf(Offset(w, h * 0.18f), Offset(w * 0.86f, h * 0.18f), Offset(w * 0.76f, h * 0.26f)), goldTip = true)
            drawCircuitArm(listOf(Offset(w, h * 0.34f), Offset(w * 0.82f, h * 0.34f), Offset(w * 0.74f, h * 0.42f)))
            drawCircuitArm(listOf(Offset(w, h * 0.58f), Offset(w * 0.84f, h * 0.58f), Offset(w * 0.75f, h * 0.50f)))
            drawCircuitArm(listOf(Offset(w, h * 0.78f), Offset(w * 0.80f, h * 0.78f), Offset(w * 0.70f, h * 0.68f)), goldTip = true)

            // Top & bottom vertical bus traces
            drawCircuitArm(listOf(Offset(w * 0.34f, 0f), Offset(w * 0.34f, h * 0.12f), Offset(w * 0.40f, h * 0.18f)))
            drawCircuitArm(listOf(Offset(w * 0.66f, 0f), Offset(w * 0.66f, h * 0.11f), Offset(w * 0.60f, h * 0.17f)))
            drawCircuitArm(listOf(Offset(w * 0.28f, h), Offset(w * 0.28f, h * 0.88f), Offset(w * 0.36f, h * 0.82f)))
            drawCircuitArm(listOf(Offset(w * 0.72f, h), Offset(w * 0.72f, h * 0.87f), Offset(w * 0.64f, h * 0.81f)))
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = if (isCompactHeight) 16.dp else 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Spacer(modifier = Modifier.weight(1f))

            Image(
                painter = painterResource(id = R.drawable.img_debels_logo_full),
                contentDescription = "Debels ICT Solutions Transparent Logo",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .width(logoWidth)
                    .scale(logoScale)
                    .alpha(logoAlpha)
            )

            Spacer(modifier = Modifier.height(if (isCompactHeight) 14.dp else 24.dp))

            Surface(
                color = ElectricBlue.copy(alpha = 0.20f),
                shape = RoundedCornerShape(50.dp)
            ) {
                Text(
                    text = "DEBELS TECH ACADEMY",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color(0xFF93C5FD),
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Learn Technology. Build Skills. Earn Recognition.",
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFCBD5E1),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.weight(1f))

            LinearProgressIndicator(
                color = Color(0xFF38BDF8),
                trackColor = Color(0xFF1E3A5F),
                modifier = Modifier
                    .width(180.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(50.dp))
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = startupStatus,
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF93C5FD),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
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
    val localAuth = remember(context) { LocalAuthManager(context) }
    val localStore = remember(context) { LocalLmsStore(context) }

    val lifecycleOwner = LocalLifecycleOwner.current
    var releaseInfo by remember { mutableStateOf<com.example.util.ReleaseInfo?>(null) }
    var releaseIssuesCatalog by remember {
        mutableStateOf(com.example.util.AppUpdateChecker.bundledFallbackCatalog(BuildConfig.VERSION_NAME))
    }
    var isCheckingUpdates by remember { mutableStateOf(false) }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var isDownloadingUpdate by remember { mutableStateOf(false) }
    var downloadProgress by remember { mutableStateOf(0f) }
    var updateStatusMessage by remember { mutableStateOf<String?>(null) }
    var updateStatusError by remember { mutableStateOf(false) }
    var needsInstallPerm by remember { mutableStateOf(false) }
    var downloadedApkFile by remember { mutableStateOf<java.io.File?>(null) }

    var latestCmsContent by remember { mutableStateOf<List<com.example.data.model.CmsContent>>(emptyList()) }
    var lastSyncedCmsKey by remember { mutableStateOf("") }

    suspend fun performStartupAndIssuesCheck(
        force: Boolean,
        isStartup: Boolean,
        cmsSnapshot: List<com.example.data.model.CmsContent> = latestCmsContent
    ) {
        if (!force && !isStartup && !com.example.util.AppUpdateChecker.shouldAutoCheckOnResume(context)) return
        isCheckingUpdates = true
        try {
            if (force) {
                com.example.util.AppUpdateChecker.clearSkippedVersion(context)
            }
            val catalog = com.example.util.AppUpdateChecker.fetchReleaseIssuesAndUpdates(
                currentVersion = BuildConfig.VERSION_NAME,
                context = context,
                cmsEntries = cmsSnapshot
            )
            releaseIssuesCatalog = catalog
            com.example.util.AppUpdateChecker.recordCheckCompleted(context)

            val info = catalog.latestUpdate
            if (info != null) {
                releaseInfo = info
                if (force || isStartup || !com.example.util.AppUpdateChecker.isVersionSkipped(context, info.versionName)) {
                    showUpdateDialog = true
                }
            } else if (force) {
                android.widget.Toast.makeText(
                    context,
                    catalog.statusDetail,
                    android.widget.Toast.LENGTH_SHORT
                ).show()
            }
        } finally {
            isCheckingUpdates = false
        }
    }

    LaunchedEffect(Unit) {
        performStartupAndIssuesCheck(force = false, isStartup = true)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                scope.launch {
                    val readyApk = downloadedApkFile
                    if (needsInstallPerm && readyApk != null && readyApk.exists() &&
                        com.example.util.AppUpdateChecker.canInstallPackages(context)
                    ) {
                        needsInstallPerm = false
                        val res = com.example.util.AppUpdateChecker.installDownloadedApk(context, readyApk)
                        if (res is com.example.util.ApkInstallDispatchResult.LaunchedInstaller) {
                            showUpdateDialog = false
                        }
                    } else {
                        performStartupAndIssuesCheck(force = false, isStartup = false)
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    if (showUpdateDialog && releaseInfo != null) {
        val activeRelease = releaseInfo!!
        com.example.ui.components.UpdateAvailableDialog(
            releaseInfo = activeRelease,
            currentVersionName = BuildConfig.VERSION_NAME,
            isDownloading = isDownloadingUpdate,
            downloadProgress = downloadProgress,
            statusMessage = updateStatusMessage,
            isError = updateStatusError,
            needsInstallPermission = needsInstallPerm,
            onDismiss = { showUpdateDialog = false },
            onSkipVersion = {
                com.example.util.AppUpdateChecker.markVersionSkipped(context, activeRelease.versionName)
                showUpdateDialog = false
            },
            onOpenSettingsForInstall = {
                com.example.util.AppUpdateChecker.openInstallPermissionSettings(context)
            },
            onOpenInBrowser = {
                com.example.util.AppUpdateChecker.openDownloadPage(context, activeRelease.htmlPageUrl)
            },
            onUpdateClick = {
                if (!activeRelease.isDirectApk) {
                    com.example.util.AppUpdateChecker.openDownloadPage(context, activeRelease.downloadUrl)
                    showUpdateDialog = false
                } else if (downloadedApkFile?.exists() == true && !updateStatusError) {
                    when (val res = com.example.util.AppUpdateChecker.installDownloadedApk(context, downloadedApkFile!!)) {
                        is com.example.util.ApkInstallDispatchResult.LaunchedInstaller -> {
                            needsInstallPerm = false
                            showUpdateDialog = false
                        }
                        is com.example.util.ApkInstallDispatchResult.NeedsInstallPermission -> {
                            needsInstallPerm = true
                            updateStatusError = false
                            updateStatusMessage = "Please allow installing apps from Debels Academy in Settings, then return here."
                        }
                        is com.example.util.ApkInstallDispatchResult.Failed -> {
                            updateStatusError = true
                            updateStatusMessage = res.reason
                        }
                    }
                } else {
                    scope.launch {
                        isDownloadingUpdate = true
                        downloadProgress = 0.05f
                        updateStatusMessage = null
                        updateStatusError = false
                        needsInstallPerm = false
                        val result = com.example.util.AppUpdateChecker.downloadVerifiedApk(context, activeRelease) { p ->
                            downloadProgress = p
                        }
                        isDownloadingUpdate = false
                        when (result) {
                            is com.example.util.ApkDownloadResult.Ready -> {
                                downloadedApkFile = result.apkFile
                                when (val inst = com.example.util.AppUpdateChecker.installDownloadedApk(context, result.apkFile)) {
                                    is com.example.util.ApkInstallDispatchResult.LaunchedInstaller -> {
                                        updateStatusError = false
                                        updateStatusMessage = "Installer launched!"
                                        showUpdateDialog = false
                                    }
                                    is com.example.util.ApkInstallDispatchResult.NeedsInstallPermission -> {
                                        needsInstallPerm = true
                                        updateStatusError = false
                                        updateStatusMessage = "APK verified & ready. Tap 'Allow App Installs in Settings' to finish updating."
                                    }
                                    is com.example.util.ApkInstallDispatchResult.Failed -> {
                                        updateStatusError = true
                                        updateStatusMessage = inst.reason
                                    }
                                }
                            }
                            is com.example.util.ApkDownloadResult.InvalidApk -> {
                                updateStatusError = true
                                updateStatusMessage = result.reason
                            }
                            is com.example.util.ApkDownloadResult.NetworkError -> {
                                updateStatusError = true
                                updateStatusMessage = result.reason
                            }
                        }
                    }
                }
            }
        )
    }

    var localAuthEmail by remember { mutableStateOf(localAuth.getActiveSessionEmail()) }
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
                val fbEmail = auth.currentUser?.email?.takeIf { it.isNotBlank() }
                if (auth.currentUser != null && fbEmail != null) {
                    isGuestExploreMode = false
                    localAuth.syncExternalAccount(
                        email = fbEmail,
                        fullName = auth.currentUser?.displayName,
                        passwordIfKnown = null,
                        preferredUid = auth.currentUser?.uid
                    )
                    localAuthEmail = fbEmail
                }
            }
            firebaseAuth.addAuthStateListener(listener)
            onDispose { firebaseAuth.removeAuthStateListener(listener) }
        }
    }

    LaunchedEffect(firebaseAuth) {
        if (firebaseAuth != null && currentUser == null && localAuthEmail == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {
                    currentUser = firebaseAuth.currentUser
                    val fbEmail = firebaseAuth.currentUser?.email?.takeIf { it.isNotBlank() }
                    if (fbEmail != null) {
                        localAuthEmail = fbEmail
                    }
                },
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    val user = currentUser
    val activeEmail = user?.email?.takeIf { it.isNotBlank() } ?: localAuthEmail
    val isLogged = user != null || !activeEmail.isNullOrBlank()
    val isDarkMode by prefsRepo.isDarkMode.collectAsStateWithLifecycle(initialValue = false)

    if (!isLogged) {
        if (isGuestExploreMode) {
            BackHandler { isGuestExploreMode = false }
            GuestCatalogShell(
                isDarkMode = isDarkMode,
                firebaseAvailable = firebaseAvailable,
                hasAvailableUpdate = releaseInfo != null,
                onCheckUpdates = {
                    val info = releaseInfo
                    if (info != null) showUpdateDialog = true
                    else scope.launch { performStartupAndIssuesCheck(force = true, isStartup = false) }
                },
                onToggleDarkMode = { enabled -> scope.launch { prefsRepo.setDarkMode(enabled) } },
                onRequestSignIn = { isGuestExploreMode = false }
            )
        } else {
            AuthScreen(
                firebaseAvailable = firebaseAvailable,
                onAuthSuccess = { email ->
                    val normalized = LocalAuthManager.normalizeEmail(email)
                    if (normalized.isNotBlank()) {
                        localAuth.setActiveSessionEmail(normalized)
                        localAuthEmail = normalized
                        isGuestExploreMode = false
                    }
                },
                onExploreAsGuest = { isGuestExploreMode = true }
            )
        }
    } else {
        val resolvedEmail = LocalAuthManager.normalizeEmail(activeEmail ?: "scholar@debelsacademy.com")
        // Keep primary academy UID strictly immutable (especially Admin ID debelstutorials@gmail.com)
        val uid = if (localAuth.isSuperAdminEmail(resolvedEmail)) {
            LocalAuthManager.CANONICAL_SUPER_ADMIN_ID
        } else {
            localAuth.getAccount(resolvedEmail)?.uid ?: LocalAuthManager.deterministicUid(resolvedEmail)
        }
        val cloudUid = user?.uid
        val displayName = user?.displayName?.takeIf { it.isNotBlank() }
            ?: localAuth.getAccount(resolvedEmail)?.fullName
            ?: LocalAuthManager.defaultDisplayName(resolvedEmail)
        val databaseId = context.getString(R.string.firestore_database_id)
        val db = remember(uid, cloudUid, databaseId) { FirebaseSafety.safeFirestore(context, databaseId) }

        key(uid, cloudUid) {
            val viewModel: AcademyViewModel = viewModel(
                key = "${uid}_${cloudUid ?: "local"}",
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY])
                        val appDbId = app.getString(R.string.firestore_database_id)
                        val firestoreDb = FirebaseSafety.safeFirestore(app, appDbId) ?: db
                        AcademyViewModel(
                            academyRepo = if (firestoreDb != null && firebaseAuth != null) AcademyRepository(firestoreDb, firebaseAuth) else null,
                            adminRepo = if (firestoreDb != null && firebaseAuth != null) AdminRepository(firestoreDb, firebaseAuth) else null,
                            prefsRepo = prefsRepo,
                            localStore = localStore,
                            localAuth = localAuth,
                            currentUserId = uid,
                            currentUserEmail = resolvedEmail,
                            currentUserDisplayName = displayName,
                            firebaseAuth = firebaseAuth,
                            cloudUserId = cloudUid,
                            modularCourseRepo = if (firestoreDb != null && firebaseAuth != null) ModularCourseRepository(firestoreDb, firebaseAuth) else null,
                            appContext = app.applicationContext
                        )
                    }
                }
            )
            AuthenticatedAcademyShell(
                viewModel = viewModel,
                hasAvailableUpdate = releaseInfo != null,
                releaseIssuesCatalog = releaseIssuesCatalog,
                isCheckingUpdates = isCheckingUpdates,
                onCheckUpdates = {
                    val info = releaseInfo
                    if (info != null) showUpdateDialog = true
                    else scope.launch { performStartupAndIssuesCheck(force = true, isStartup = false) }
                },
                onLoadUpdateIssuesAndCheck = {
                    scope.launch { performStartupAndIssuesCheck(force = true, isStartup = false) }
                },
                onInstallAvailableUpdate = { targetRelease ->
                    releaseInfo = targetRelease
                    updateStatusMessage = null
                    updateStatusError = false
                    showUpdateDialog = true
                },
                onCmsReleaseContentChanged = { cms ->
                    latestCmsContent = cms
                    val cmsKey = cms.filter {
                        it.slug.equals(com.example.util.AppUpdateChecker.CMS_SLUG_GITHUB_REPO_CONFIG, ignoreCase = true) ||
                            it.slug.startsWith(com.example.util.AppUpdateChecker.CMS_SLUG_APP_RELEASE_PREFIX, ignoreCase = true)
                    }.joinToString("|") { "${it.slug}:${it.title}:${it.subtitle}" }
                    if (cmsKey.isNotBlank() && cmsKey != lastSyncedCmsKey) {
                        lastSyncedCmsKey = cmsKey
                        scope.launch {
                            performStartupAndIssuesCheck(force = false, isStartup = true, cmsSnapshot = cms)
                        }
                    }
                },
                onSignOut = {
                    signOutUser(credentialManager, scope, context) {
                        currentUser = null
                        localAuthEmail = null
                    }
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GuestCatalogShell(
    isDarkMode: Boolean,
    firebaseAvailable: Boolean,
    hasAvailableUpdate: Boolean = false,
    onCheckUpdates: () -> Unit = {},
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
                "Sign in with Google or Email & Password to $actionLabel."
            } else {
                "Sign in or register an account to $actionLabel."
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
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = DeepNavy),
                actions = {
                    IconButton(
                        onClick = onCheckUpdates,
                        modifier = Modifier.testTag("guest_check_updates_button")
                    ) {
                        Icon(
                            Icons.Default.SystemUpdate,
                            contentDescription = "Check for app updates",
                            tint = if (hasAvailableUpdate) Color(0xFF34D399) else Color.White
                        )
                    }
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
                onVerifyCertificate = { _ ->
                    promptAuth("verify certificate codes against the registry")
                },
                onSubmitContact = { _, _ -> promptAuth("send an inquiry") }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedAcademyShell(
    viewModel: AcademyViewModel,
    hasAvailableUpdate: Boolean = false,
    releaseIssuesCatalog: com.example.util.ReleaseIssuesCatalog = com.example.util.AppUpdateChecker.bundledFallbackCatalog(),
    isCheckingUpdates: Boolean = false,
    onCheckUpdates: () -> Unit = {},
    onLoadUpdateIssuesAndCheck: () -> Unit = {},
    onInstallAvailableUpdate: (com.example.util.ReleaseInfo) -> Unit = {},
    onCmsReleaseContentChanged: (List<com.example.data.model.CmsContent>) -> Unit = {},
    onSignOut: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val verifiedCert by viewModel.verifiedCertResult.collectAsStateWithLifecycle()
    val verifySearched by viewModel.verifySearched.collectAsStateWithLifecycle()
    val bankPaymentModal by viewModel.bankPaymentModal.collectAsStateWithLifecycle()

    LaunchedEffect(state.cmsContent) {
        onCmsReleaseContentChanged(state.cmsContent)
    }

    val isOfficialSuperAdmin = state.role == UserRole.SUPER_ADMIN &&
        state.profile?.email.equals(LocalAuthManager.SUPER_ADMIN_EMAIL, ignoreCase = true)
    val canAccessAdminPortal = isOfficialSuperAdmin || state.role == UserRole.ADMIN
    val canAccessInstructorPortal = isOfficialSuperAdmin || state.role == UserRole.INSTRUCTOR || state.role == UserRole.ADMIN
    val defaultRoleDest = when {
        canAccessAdminPortal -> AppDestination.ADMIN
        canAccessInstructorPortal -> AppDestination.INSTRUCTOR
        else -> AppDestination.STUDENT
    }

    var userNavigatedManually by remember(viewModel.currentUserId) { mutableStateOf(false) }
    var lastAutoRoutedDest by remember(viewModel.currentUserId) { mutableStateOf<AppDestination?>(null) }
    var activeDestination by remember(viewModel.currentUserId) { mutableStateOf(defaultRoleDest) }

    LaunchedEffect(viewModel.currentUserId, defaultRoleDest, canAccessAdminPortal, canAccessInstructorPortal) {
        if (!userNavigatedManually && lastAutoRoutedDest != defaultRoleDest) {
            activeDestination = defaultRoleDest
            lastAutoRoutedDest = defaultRoleDest
        } else if (!canAccessAdminPortal && activeDestination == AppDestination.ADMIN) {
            activeDestination = defaultRoleDest
        } else if (!canAccessInstructorPortal && activeDestination == AppDestination.INSTRUCTOR) {
            activeDestination = defaultRoleDest
        }
    }

    var activeCourseWorkspace by remember { mutableStateOf<Course?>(null) }
    var activeWorkspaceInitialTab by remember { mutableIntStateOf(0) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.bannerMessage, state.errorMessage) {
        val msg = state.errorMessage ?: state.bannerMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    val availableDestinations = remember(canAccessAdminPortal, canAccessInstructorPortal) {
        when {
            canAccessAdminPortal -> listOf(AppDestination.ADMIN, AppDestination.INSTRUCTOR, AppDestination.EXPLORE, AppDestination.STUDENT)
            canAccessInstructorPortal -> listOf(AppDestination.INSTRUCTOR, AppDestination.EXPLORE, AppDestination.STUDENT)
            else -> listOf(AppDestination.EXPLORE, AppDestination.STUDENT)
        }
    }

    if (activeCourseWorkspace != null) {
        LearningWorkspaceScreen(
            course = activeCourseWorkspace!!,
            state = state,
            viewModel = viewModel,
            initialTab = activeWorkspaceInitialTab,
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
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = DeepNavy),
                        actions = {
                            IconButton(
                                onClick = onCheckUpdates,
                                modifier = Modifier.testTag("check_updates_button")
                            ) {
                                Icon(
                                    Icons.Default.SystemUpdate,
                                    contentDescription = "Check for app updates",
                                    tint = if (hasAvailableUpdate) Color(0xFF34D399) else Color.White
                                )
                            }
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
                        Column(modifier = Modifier.fillMaxWidth()) {
                            VisitWebsiteFooterBanner(compact = true)
                            NavigationBar {
                                availableDestinations.forEach { dest ->
                                    NavigationBarItem(
                                        selected = activeDestination == dest,
                                        onClick = {
                                            userNavigatedManually = true
                                            activeDestination = dest
                                        },
                                        icon = { Icon(dest.icon, contentDescription = dest.label) },
                                        label = { Text(dest.label) },
                                        modifier = Modifier.testTag("nav_${dest.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(horizontal = 16.dp, vertical = 4.dp)
                        ) {
                            VisitWebsiteFooterBanner(compact = true)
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
                                    onClick = {
                                        userNavigatedManually = true
                                        activeDestination = dest
                                    },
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
                                onOpenCourse = {
                                    activeWorkspaceInitialTab = 0
                                    activeCourseWorkspace = it
                                },
                                onEnrollCourse = { c -> viewModel.enrollInCourse(c, c.lessonCount.toInt()) },
                                onVerifyCertificate = { viewModel.verifyCertificate(it) },
                                onSubmitContact = { s, m -> viewModel.submitContactInquiry(s, m) }
                            )
                            AppDestination.STUDENT -> StudentDashboardScreen(
                                state = state,
                                onOpenCourseAtTab = { c, tab ->
                                    activeWorkspaceInitialTab = tab
                                    activeCourseWorkspace = c
                                },
                                onEnrollCourse = { c -> viewModel.enrollInCourse(c, c.lessonCount.toInt()) },
                                onOpenCertificationCheckout = { c, enr -> viewModel.openCertificationCheckout(c, enr) },
                                onOpenUploadReceipt = { preselected -> viewModel.openGeneralPaymentModal(preselected) },
                                onResubmitReceipt = { p -> viewModel.openReceiptResubmitModal(p) },
                                onIssueFromVerifiedPayment = { p -> viewModel.issueCertificateFromVerifiedPayment(p) },
                                onRetryIssueCertificate = { viewModel.retryCertificateIssuance() },
                                onUpdateProfile = { n, p, c, b, u, e -> viewModel.updateProfile(n, p, c, b, u, e) },
                                onMarkNotificationRead = { viewModel.markNotificationRead(it) },
                                releaseIssuesCatalog = releaseIssuesCatalog,
                                isCheckingUpdates = isCheckingUpdates,
                                hasAvailableUpdate = hasAvailableUpdate,
                                onLoadUpdateIssuesAndCheck = onLoadUpdateIssuesAndCheck,
                                onInstallAvailableUpdate = onInstallAvailableUpdate
                            )
                            AppDestination.INSTRUCTOR -> if (canAccessInstructorPortal) {
                                InstructorPortalScreen(
                                    state = state,
                                    modular = viewModel.modular,
                                    onCreateCourse = { a, t, s, l, h, p, tier -> viewModel.createCourse(a, t, s, l, h, p, tier) },
                                    onGradeLab = { id, sc, fb -> viewModel.gradeLabSubmission(id, sc, fb) },
                                    onGradeExam = { id, sc, fb -> viewModel.gradeExamAttempt(id, sc, fb) },
                                    onOpenCourse = {
                                        activeWorkspaceInitialTab = 0
                                        activeCourseWorkspace = it
                                    }
                                )
                            } else {
                                StudentDashboardScreen(
                                    state = state,
                                    onOpenCourseAtTab = { c, tab ->
                                        activeWorkspaceInitialTab = tab
                                        activeCourseWorkspace = c
                                    },
                                    onEnrollCourse = { c -> viewModel.enrollInCourse(c, c.lessonCount.toInt()) },
                                    onOpenCertificationCheckout = { c, enr -> viewModel.openCertificationCheckout(c, enr) },
                                    onOpenUploadReceipt = { preselected -> viewModel.openGeneralPaymentModal(preselected) },
                                    onResubmitReceipt = { p -> viewModel.openReceiptResubmitModal(p) },
                                    onIssueFromVerifiedPayment = { p -> viewModel.issueCertificateFromVerifiedPayment(p) },
                                    onRetryIssueCertificate = { viewModel.retryCertificateIssuance() },
                                    onUpdateProfile = { n, p, c, b, u, e -> viewModel.updateProfile(n, p, c, b, u, e) },
                                    onMarkNotificationRead = { viewModel.markNotificationRead(it) },
                                    releaseIssuesCatalog = releaseIssuesCatalog,
                                    isCheckingUpdates = isCheckingUpdates,
                                    hasAvailableUpdate = hasAvailableUpdate,
                                    onLoadUpdateIssuesAndCheck = onLoadUpdateIssuesAndCheck,
                                    onInstallAvailableUpdate = onInstallAvailableUpdate
                                )
                            }
                            AppDestination.ADMIN -> if (canAccessAdminPortal) {
                                SuperAdminPortalScreen(
                                    state = state,
                                    modular = viewModel.modular,
                                    observeQuestionsForExam = { eid -> viewModel.observeQuestionsForExam(eid) },
                                    onSeedCatalog = { viewModel.seedCatalogNow() },
                                    onChangeAdminPassword = { cur, np, cp, cb ->
                                        viewModel.changeSuperAdminPassword(cur, np, cp, cb)
                                    },
                                    onUpdateUserRole = { u, r, st -> viewModel.updateUserRoleAndStatus(u, r, st) },
                                    onCreateAcademy = { c, t, d, tp -> viewModel.createAcademy(c, t, d, tp) },
                                    onCreateCourse = { a, t, s, l, h, p, tier -> viewModel.createCourse(a, t, s, l, h, p, tier) },
                                    onSaveLesson = { cid, eid, sec, ti, tp, body, code, vurl, att, mins ->
                                        viewModel.saveCourseLesson(cid, eid, sec, ti, tp, body, code, vurl, att, mins)
                                    },
                                    onSaveExamSettings = { cid, et, mins, pass, maxAtt, rand ->
                                        viewModel.saveExaminationSettings(cid, et, mins, pass, maxAtt, rand)
                                    },
                                    onSaveExamQuestion = { eid, cid, qid, pr, qt, opts, cidx, cans, pts ->
                                        viewModel.saveExamQuestion(eid, cid, qid, pr, qt, opts, cidx, cans, pts)
                                    },
                                    onDeleteExamQuestion = { eid, qid ->
                                        viewModel.deleteExamQuestion(eid, qid)
                                    },
                                    onPlanUnitLabActivity = { crs, les, num, ti, inst, st, kw ->
                                        viewModel.planUnitLabActivity(crs, les, num, ti, inst, st, kw)
                                    },
                                    onUpdateCertStatus = { id, st, rs -> viewModel.updateCertificateStatus(id, st, rs) },
                                    onUpdatePricing = { plan, np -> viewModel.updatePricingPlan(plan, np) },
                                    onReviewBankPayment = { p, st, v, note -> viewModel.adminReviewBankPayment(p, st, v, note) },
                                    onUpsertCms = { id, tp, sl, ti, sub, bd -> viewModel.upsertCms(id, tp, sl, ti, sub, bd) }
                                )
                            } else {
                                StudentDashboardScreen(
                                    state = state,
                                    onOpenCourseAtTab = { c, tab ->
                                        activeWorkspaceInitialTab = tab
                                        activeCourseWorkspace = c
                                    },
                                    onEnrollCourse = { c -> viewModel.enrollInCourse(c, c.lessonCount.toInt()) },
                                    onOpenCertificationCheckout = { c, enr -> viewModel.openCertificationCheckout(c, enr) },
                                    onOpenUploadReceipt = { preselected -> viewModel.openGeneralPaymentModal(preselected) },
                                    onResubmitReceipt = { p -> viewModel.openReceiptResubmitModal(p) },
                                    onIssueFromVerifiedPayment = { p -> viewModel.issueCertificateFromVerifiedPayment(p) },
                                    onRetryIssueCertificate = { viewModel.retryCertificateIssuance() },
                                    onUpdateProfile = { n, p, c, b, u, e -> viewModel.updateProfile(n, p, c, b, u, e) },
                                    onMarkNotificationRead = { viewModel.markNotificationRead(it) },
                                    releaseIssuesCatalog = releaseIssuesCatalog,
                                    isCheckingUpdates = isCheckingUpdates,
                                    hasAvailableUpdate = hasAvailableUpdate,
                                    onLoadUpdateIssuesAndCheck = onLoadUpdateIssuesAndCheck,
                                    onInstallAvailableUpdate = onInstallAvailableUpdate
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    BankTransferCheckoutDialog(
        state = bankPaymentModal,
        defaultPayerName = state.profile?.fullName.orEmpty(),
        courses = state.courses,
        onSelectCourseAndTier = { course, tier -> viewModel.selectModalCourseAndTier(course, tier) },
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
