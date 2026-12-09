package com.example.ui.screens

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.util.QrAndPdfGenerator
import com.example.data.model.Academy
import com.example.data.model.CertificateRecord
import com.example.data.model.Course
import com.example.data.remote.BankPaymentConfig
import com.example.ui.components.CourseCard
import com.example.ui.components.DebelsLogoBadge
import com.example.ui.components.MoniepointBankDetailsCard
import com.example.ui.components.QrCodePreview
import com.example.ui.components.StatusBadge
import com.example.ui.components.TechStudentsGalleryCarousel
import com.example.ui.components.VisitWebsiteFooterBanner
import com.example.ui.components.academyIconFor
import com.example.ui.components.courseImageFor
import com.example.ui.theme.AcademicGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.SubtlePurple
import com.example.ui.viewmodel.AcademyDashboardState

private enum class PublicSubPage(val label: String) {
    HOME("Home"),
    ACADEMIES("Academies"),
    PATHS("Learning Paths"),
    VERIFY("Verify Cert"),
    INFO("About, Blog & Contact")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PublicPortalScreen(
    state: AcademyDashboardState,
    verifiedCert: CertificateRecord?,
    verifySearched: Boolean,
    onOpenCourse: (Course) -> Unit,
    onEnrollCourse: (Course) -> Unit,
    onVerifyCertificate: (String) -> Unit,
    onSubmitContact: (String, String) -> Unit
) {
    var activePage by remember { mutableStateOf(PublicSubPage.HOME) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedAcademyId by remember { mutableStateOf<String?>(null) }
    var detailCourse by remember { mutableStateOf<Course?>(null) }

    val filteredCourses = remember(state.courses, searchQuery, selectedAcademyId) {
        state.courses.filter { c ->
            val matchesAcademy = selectedAcademyId == null || c.academyId == selectedAcademyId
            val matchesQuery = searchQuery.isBlank() ||
                c.title.contains(searchQuery, ignoreCase = true) ||
                c.academyName.contains(searchQuery, ignoreCase = true) ||
                c.summary.contains(searchQuery, ignoreCase = true)
            matchesAcademy && matchesQuery
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(modifier = Modifier.widthIn(max = 1140.dp).fillMaxSize()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(PublicSubPage.entries) { page ->
                    FilterChip(
                        selected = activePage == page,
                        onClick = { activePage = page },
                        label = { Text(page.label) },
                        modifier = Modifier.testTag("public_subtab_${page.name.lowercase()}")
                    )
                }
            }

            when (activePage) {
                PublicSubPage.HOME -> PublicHomeContent(
                    state = state,
                    searchQuery = searchQuery,
                    onSearchChange = { searchQuery = it },
                    selectedAcademyId = selectedAcademyId,
                    onSelectAcademy = { selectedAcademyId = if (selectedAcademyId == it) null else it },
                    filteredCourses = filteredCourses,
                    onCourseClick = { detailCourse = it },
                    onNavigateVerify = { activePage = PublicSubPage.VERIFY },
                    onNavigateAcademies = { activePage = PublicSubPage.ACADEMIES }
                )
                PublicSubPage.ACADEMIES -> AcademiesCatalogContent(
                    academies = state.academies,
                    courses = state.courses,
                    selectedAcademyId = selectedAcademyId,
                    onSelectAcademy = { selectedAcademyId = if (selectedAcademyId == it) null else it },
                    onCourseClick = { detailCourse = it },
                    enrollments = state.enrollments
                )
                PublicSubPage.PATHS -> LearningPathsContent(
                    courses = state.courses,
                    onCourseClick = { detailCourse = it }
                )
                PublicSubPage.VERIFY -> CertificateVerificationContent(
                    verifiedCert = verifiedCert,
                    verifySearched = verifySearched,
                    onVerify = onVerifyCertificate
                )
                PublicSubPage.INFO -> PublicInfoCmsContent(
                    state = state,
                    onSubmitContact = onSubmitContact
                )
            }
        }
    }

    detailCourse?.let { course ->
        val enrollment = state.enrollments.firstOrNull { it.courseId == course.id }
        AlertDialog(
            onDismissRequest = { detailCourse = null },
            title = { Text(course.title, style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Image(
                        painter = painterResource(id = courseImageFor(course.id, course.academyId)),
                        contentDescription = course.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(132.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StatusBadge(course.academyName, ElectricBlue)
                        StatusBadge(course.level, SubtlePurple)
                    }
                    Text(course.summary, style = MaterialTheme.typography.bodyMedium)
                    Text("Instructor: ${course.instructorName}", style = MaterialTheme.typography.bodySmall)
                    Text("Duration: ${course.durationHours} hours • Prerequisites: ${course.prerequisites}", style = MaterialTheme.typography.bodySmall)
                    Text("Certification Tier: ${course.certificateTier}", style = MaterialTheme.typography.labelLarge, color = AcademicGold)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        detailCourse = null
                        if (enrollment == null) onEnrollCourse(course)
                        onOpenCourse(course)
                    },
                    modifier = Modifier.testTag("course_detail_action_button")
                ) {
                    Text(if (enrollment != null) "Open Course Workspace" else "Enroll & Start Learning")
                }
            },
            dismissButton = {
                TextButton(onClick = { detailCourse = null }) { Text("Close") }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PublicHomeContent(
    state: AcademyDashboardState,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    selectedAcademyId: String?,
    onSelectAcademy: (String) -> Unit,
    filteredCourses: List<Course>,
    onCourseClick: (Course) -> Unit,
    onNavigateVerify: () -> Unit,
    onNavigateAcademies: () -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isNarrow = maxWidth < 400.dp
        val isTwoCol = maxWidth >= 620.dp
        val academyTileWidth = (maxWidth * 0.52f).coerceIn(176.dp, 232.dp)
        val courseRows = remember(filteredCourses, isTwoCol) {
            if (isTwoCol) filteredCourses.chunked(2) else filteredCourses.map { listOf(it) }
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = if (isNarrow) 12.dp else 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Graphic-First Hero Showcase
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 232.dp)
                        .clip(RoundedCornerShape(24.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_students_campus),
                        contentDescription = "Debels Tech Academy students collaborating",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color(0xFF0B1723).copy(alpha = 0.35f),
                                        Color(0xFF0B1723).copy(alpha = 0.94f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(if (isNarrow) 14.dp else 20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            DebelsLogoBadge(size = 38.dp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Surface(
                                color = Color(0xFF0B1723).copy(alpha = 0.82f),
                                shape = RoundedCornerShape(50.dp)
                            ) {
                                Text(
                                    text = "DEBELS ICT SOLUTIONS",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color(0xFF93C5FD),
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }
                        }

                        Column {
                            Text(
                                text = "Build Real Tech Skills With Africa's Rising Engineers",
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Coding • Cybersecurity • Robotics • Networking • AI & Cloud",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFCBD5E1)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(onClick = onNavigateAcademies, modifier = Modifier.testTag("hero_explore_button")) {
                                    Text("All 7 Academies")
                                }
                                OutlinedButton(onClick = onNavigateVerify, modifier = Modifier.testTag("hero_verify_button")) {
                                    Text("Verify Cert", color = Color.White)
                                }
                            }
                        }
                    }
                }
            }

            // Responsive Metrics Grid (2x2 on narrow phones, 4-across on wider)
            item {
                if (isNarrow) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatTile("7", "Academies", ElectricBlue, Modifier.weight(1f))
                            StatTile("${state.courses.size}+", "Courses", SubtlePurple, Modifier.weight(1f))
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatTile("₦1,500", "Cert From", EmeraldVerified, Modifier.weight(1f))
                            StatTile("QR", "Verified", AcademicGold, Modifier.weight(1f))
                        }
                    }
                } else {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatTile("7", "Academies", ElectricBlue, Modifier.weight(1f))
                        StatTile("${state.courses.size}+", "Courses", SubtlePurple, Modifier.weight(1f))
                        StatTile("₦1,500", "Cert From", EmeraldVerified, Modifier.weight(1f))
                        StatTile("QR", "Verified", AcademicGold, Modifier.weight(1f))
                    }
                }
            }

            // Tech Students & Campus Highlights Gallery
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Tech Students in Action", style = MaterialTheme.typography.titleLarge)
                    TechStudentsGalleryCarousel(
                        courses = state.courses,
                        onCourseClick = onCourseClick
                    )
                }
            }

            // Featured Academies Visual Strip
            item {
                Text("Explore by Academy", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(state.academies, key = { it.id }) { acad ->
                        val selected = selectedAcademyId == acad.id
                        Card(
                            modifier = Modifier
                                .width(academyTileWidth)
                                .height(136.dp)
                                .clickable { onSelectAcademy(acad.id) }
                                .testTag("featured_academy_${acad.code}"),
                            shape = RoundedCornerShape(18.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = if (selected) 6.dp else 3.dp)
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                Image(
                                    painter = painterResource(id = courseImageFor("", acad.id)),
                                    contentDescription = acad.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(
                                                    if (selected) ElectricBlue.copy(alpha = 0.55f) else Color(0xFF0B1723).copy(alpha = 0.35f),
                                                    if (selected) ElectricBlue.copy(alpha = 0.94f) else Color(0xFF0B1723).copy(alpha = 0.9f)
                                                )
                                            )
                                        )
                                        .padding(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().align(Alignment.TopStart),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            color = Color.White.copy(alpha = 0.16f),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(
                                                text = "ACADEMY ${acad.code}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                        Icon(
                                            academyIconFor(acad.iconName),
                                            contentDescription = acad.title,
                                            tint = Color(0xFF93C5FD),
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Text(
                                        text = acad.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.align(Alignment.BottomStart)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Search Bar
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("Search Python, Cybersecurity, Arduino, SQL, AI...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search courses") },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("course_search_input")
                )
            }

            // Individual Courses Section (Adaptive 1 or 2 columns)
            item {
                Text(
                    text = if (selectedAcademyId == null) "Featured Courses" else "Filtered Academy Courses",
                    style = MaterialTheme.typography.titleLarge
                )
            }

            items(courseRows, key = { row -> row.joinToString("_") { it.id } }) { rowCourses ->
                if (isTwoCol) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        rowCourses.forEach { course ->
                            val enr = state.enrollments.firstOrNull { it.courseId == course.id }
                            CourseCard(
                                course = course,
                                isEnrolled = enr != null,
                                progressPercent = enr?.progressPercent ?: 0L,
                                onClick = { onCourseClick(course) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (rowCourses.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                } else {
                    val course = rowCourses.first()
                    val enr = state.enrollments.firstOrNull { it.courseId == course.id }
                    CourseCard(
                        course = course,
                        isEnrolled = enr != null,
                        progressPercent = enr?.progressPercent ?: 0L,
                        onClick = { onCourseClick(course) }
                    )
                }
            }

            // Responsive 4-Step Certification Strip
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("4 Steps to Your Credential", style = MaterialTheme.typography.titleLarge)
                        if (isNarrow) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    StepTile("1", "Learn", ElectricBlue, Modifier.weight(1f))
                                    StepTile("2", "Labs", SubtlePurple, Modifier.weight(1f))
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    StepTile("3", "Exam", AcademicGold, Modifier.weight(1f))
                                    StepTile("4", "QR PDF", EmeraldVerified, Modifier.weight(1f))
                                }
                            }
                        } else {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                StepTile("1", "Learn", ElectricBlue, Modifier.weight(1f))
                                StepTile("2", "Labs", SubtlePurple, Modifier.weight(1f))
                                StepTile("3", "Exam", AcademicGold, Modifier.weight(1f))
                                StepTile("4", "QR PDF", EmeraldVerified, Modifier.weight(1f))
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = EmeraldVerified, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "Pass labs & exam (>=70%), pay via Moniepoint MFB bank transfer, upload receipt & download QR PDF.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Pricing Section (Adaptive 1 or 3 columns)
            item {
                Text("Certification Tiers (NGN)", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(8.dp))
                MoniepointBankDetailsCard()
                Spacer(modifier = Modifier.height(10.dp))
                if (isTwoCol) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        state.pricingPlans.forEach { plan ->
                            PricingTierCard(plan, Modifier.weight(1f))
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        state.pricingPlans.forEach { plan ->
                            PricingTierCard(plan, Modifier.fillMaxWidth())
                        }
                    }
                }
            }

            // Student Success Stories
            val stories = state.cmsContent.filter { it.contentType == "TESTIMONIAL" }
            if (stories.isNotEmpty()) {
                item {
                    Text("Student Success Stories", style = MaterialTheme.typography.titleLarge)
                }
                items(stories, key = { it.id }) { story ->
                    val avatarImg = if (story.id.contains("1")) R.drawable.img_course_ai else R.drawable.img_course_ict
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                            Image(
                                painter = painterResource(id = avatarImg),
                                contentDescription = story.authorName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(54.dp).clip(CircleShape)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(story.title, style = MaterialTheme.typography.titleMedium)
                                Text(story.subtitle, style = MaterialTheme.typography.labelMedium, color = ElectricBlue)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(story.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            item {
                VisitWebsiteFooterBanner(compact = false)
            }

            // Branded Footer using background-removed transparent Debels ICT Solutions Logo
            item {
                val footer = state.cmsContent.firstOrNull { it.contentType == "FOOTER" }
                Surface(
                    color = Color(0xFF0B1723),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
                ) {
                    if (isNarrow) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_debels_logo_full),
                                contentDescription = "Debels ICT Solutions",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.width(132.dp).height(88.dp)
                            )
                            Text(
                                footer?.title ?: "DEBELS TECH ACADEMY",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                footer?.subtitle ?: "DEBELS ICT SOLUTIONS",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF93C5FD),
                                textAlign = TextAlign.Center
                            )
                            Text(
                                footer?.body ?: "© 2026 DEBELS ICT SOLUTIONS",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFCBD5E1),
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_debels_logo_full),
                                contentDescription = "Debels ICT Solutions",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.width(118.dp).height(78.dp)
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(footer?.title ?: "DEBELS TECH ACADEMY", style = MaterialTheme.typography.titleMedium, color = Color.White)
                                Text(footer?.subtitle ?: "DEBELS ICT SOLUTIONS", style = MaterialTheme.typography.bodySmall, color = Color(0xFF93C5FD))
                                Text(footer?.body ?: "© 2026 DEBELS ICT SOLUTIONS", style = MaterialTheme.typography.bodySmall, color = Color(0xFFCBD5E1))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PricingTierCard(
    plan: com.example.data.model.PricingPlan,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(plan.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Text(
                    BankPaymentConfig.formatNgn(plan.priceNgn),
                    style = MaterialTheme.typography.titleLarge,
                    color = ElectricBlue
                )
            }
            plan.features.forEach { feat ->
                Text("• $feat", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun StepTile(step: String, label: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = color.copy(alpha = 0.12f),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                color = color,
                shape = CircleShape,
                modifier = Modifier.size(24.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(step, color = Color.White, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = color, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun StatTile(value: String, label: String, color: Color, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleLarge, color = color, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun AcademiesCatalogContent(
    academies: List<Academy>,
    courses: List<Course>,
    selectedAcademyId: String?,
    onSelectAcademy: (String) -> Unit,
    onCourseClick: (Course) -> Unit,
    enrollments: List<com.example.data.model.Enrollment>
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Academies A–G & Catalog", style = MaterialTheme.typography.headlineMedium)
        }
        items(academies, key = { it.id }) { academy ->
            val expanded = selectedAcademyId == academy.id
            Card(
                modifier = Modifier.fillMaxWidth().clickable { onSelectAcademy(academy.id) },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(academyIconFor(academy.iconName), contentDescription = academy.title, tint = ElectricBlue)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Academy ${academy.code}: ${academy.title}", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(academy.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Topics: ${academy.topics.joinToString(", ")}", style = MaterialTheme.typography.labelMedium, color = SubtlePurple)
                    if (expanded) {
                        val acadCourses = courses.filter { it.academyId == academy.id }
                        acadCourses.forEach { c ->
                            val enr = enrollments.firstOrNull { it.courseId == c.id }
                            Spacer(modifier = Modifier.height(6.dp))
                            CourseCard(c, enr != null, enr?.progressPercent ?: 0L, onClick = { onCourseClick(c) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LearningPathsContent(
    courses: List<Course>,
    onCourseClick: (Course) -> Unit
) {
    val tracks = listOf(
        "Software & Cloud Engineer Track" to listOf("course_ict_office", "course_python_fullstack", "course_cloud_postgres"),
        "Cybersecurity & Network Defense Track" to listOf("course_net_routing", "course_cyber_soc"),
        "Hardware & Applied AI Innovator Track" to listOf("course_embedded_arduino", "course_ai_applied")
    )
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Structured Career Learning Paths", style = MaterialTheme.typography.headlineMedium)
        }
        items(tracks) { (trackName, ids) ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(trackName, style = MaterialTheme.typography.titleLarge, color = ElectricBlue)
                    ids.forEachIndexed { idx, cid ->
                        val course = courses.firstOrNull { it.id == cid }
                        if (course != null) {
                            Surface(
                                modifier = Modifier.fillMaxWidth().clickable { onCourseClick(course) },
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = MaterialTheme.shapes.small
                            ) {
                                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text("${idx + 1}.", style = MaterialTheme.typography.titleMedium, color = SubtlePurple)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(course.title, style = MaterialTheme.typography.titleMedium)
                                        Text("${course.level} • ${course.durationHours}h", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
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
private fun CertificateVerificationContent(
    verifiedCert: CertificateRecord?,
    verifySearched: Boolean,
    onVerify: (String) -> Unit
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val stackSearch = maxWidth < 460.dp
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text("Public Certificate Verification", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Verify Debels Tech Academy certificates online via debelsictsolutions.com.ng or check your local/cloud registry below.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            item {
                Surface(
                    color = ElectricBlue.copy(alpha = 0.08f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Default.Public, contentDescription = "Official Website Portal", tint = ElectricBlue)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Connected Verification Landing Page",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = QrAndPdfGenerator.OFFICIAL_WEBSITE_URL,
                                style = MaterialTheme.typography.bodySmall,
                                color = ElectricBlue
                            )
                        }
                        OutlinedButton(
                            onClick = { QrAndPdfGenerator.openWebsiteVerification(context, query) },
                            modifier = Modifier.testTag("open_website_landing_top_button")
                        ) {
                            Text("Visit Site")
                        }
                    }
                }
            }
            item {
                if (stackSearch) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            label = { Text("Certificate No. or QR Code") },
                            leadingIcon = { Icon(Icons.Default.QrCodeScanner, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("verify_cert_input")
                        )
                        Button(
                            onClick = {
                                onVerify(query)
                                QrAndPdfGenerator.openWebsiteVerification(context, query)
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("verify_cert_website_button")
                        ) {
                            Icon(Icons.Default.Public, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Verify on debelsictsolutions.com.ng")
                        }
                        OutlinedButton(
                            onClick = { onVerify(query) },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("verify_cert_button")
                        ) {
                            Text("Check In-App Registry Only")
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            label = { Text("Certificate Number (DTA-...) or Verification Code") },
                            leadingIcon = { Icon(Icons.Default.QrCodeScanner, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("verify_cert_input")
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    onVerify(query)
                                    QrAndPdfGenerator.openWebsiteVerification(context, query)
                                },
                                modifier = Modifier.height(48.dp).testTag("verify_cert_website_button")
                            ) {
                                Icon(Icons.Default.Public, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Verify on debelsictsolutions.com.ng")
                            }
                            OutlinedButton(
                                onClick = { onVerify(query) },
                                modifier = Modifier.height(48.dp).testTag("verify_cert_button")
                            ) {
                                Text("Check In-App Registry")
                            }
                        }
                    }
                }
            }
            if (verifySearched) {
                item {
                    if (verifiedCert != null) {
                        val statusColor = if (verifiedCert.status == "VALID") EmeraldVerified else CrimsonAlert
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(Icons.Default.Verified, contentDescription = "Verified", tint = statusColor, modifier = Modifier.size(40.dp))
                                StatusBadge("STATUS: ${verifiedCert.status}", statusColor)
                                Text(verifiedCert.studentName, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                                Text(verifiedCert.courseName, style = MaterialTheme.typography.titleMedium, color = ElectricBlue, textAlign = TextAlign.Center)
                                Text("Academy: ${verifiedCert.academyName}", style = MaterialTheme.typography.bodyMedium)
                                Text("Certificate No: ${verifiedCert.certificateNumber}", style = MaterialTheme.typography.labelSmall)
                                Text("Issued: ${verifiedCert.issuedDateText} • ${verifiedCert.organizationName}", style = MaterialTheme.typography.bodySmall)
                                if (verifiedCert.revocationReason.isNotBlank()) {
                                    Text("Note: ${verifiedCert.revocationReason}", color = CrimsonAlert, style = MaterialTheme.typography.bodySmall)
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                QrCodePreview(verificationCode = verifiedCert.verificationCode)
                                Button(
                                    onClick = { QrAndPdfGenerator.openWebsiteVerification(context, verifiedCert.verificationCode) },
                                    modifier = Modifier.fillMaxWidth().testTag("verified_open_website_button")
                                ) {
                                    Icon(Icons.Default.Public, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Verify on debelsictsolutions.com.ng")
                                }
                            }
                        }
                    } else {
                        Surface(color = CrimsonAlert.copy(alpha = 0.08f), shape = MaterialTheme.shapes.medium) {
                            Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    "No matching certificate found in this device's local cache. Verify directly on the official Debels ICT Solutions website:",
                                    color = CrimsonAlert
                                )
                                Button(
                                    onClick = { QrAndPdfGenerator.openWebsiteVerification(context, query) },
                                    modifier = Modifier.fillMaxWidth().testTag("fallback_open_website_button")
                                ) {
                                    Icon(Icons.Default.Public, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Open debelsictsolutions.com.ng")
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
private fun PublicInfoCmsContent(
    state: AcademyDashboardState,
    onSubmitContact: (String, String) -> Unit
) {
    var subject by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { Text("About, Instructors, Blog, FAQs & Policies", style = MaterialTheme.typography.headlineMedium) }

        items(state.cmsContent.filter { it.contentType != "FOOTER" }, key = { it.id }) { doc ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    StatusBadge(doc.contentType, ElectricBlue)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(doc.title, style = MaterialTheme.typography.titleMedium)
                    if (doc.subtitle.isNotBlank()) {
                        Text(doc.subtitle, style = MaterialTheme.typography.labelMedium, color = SubtlePurple)
                    }
                    Text(doc.body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Contact Debels ICT Solutions", style = MaterialTheme.typography.titleLarge)
                    OutlinedTextField(
                        value = subject,
                        onValueChange = { subject = it },
                        label = { Text("Subject") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("contact_subject_input")
                    )
                    OutlinedTextField(
                        value = message,
                        onValueChange = { message = it },
                        label = { Text("Message / Support Inquiry") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth().testTag("contact_message_input")
                    )
                    Button(
                        onClick = {
                            onSubmitContact(subject, message)
                            subject = ""
                            message = ""
                        },
                        modifier = Modifier.fillMaxWidth().testTag("contact_submit_button")
                    ) {
                        Icon(Icons.Default.Send, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Send Inquiry")
                    }
                }
            }
        }
    }
}
