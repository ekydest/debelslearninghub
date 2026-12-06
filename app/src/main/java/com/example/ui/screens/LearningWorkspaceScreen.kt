package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.Course
import com.example.data.model.CourseLesson
import com.example.data.model.Enrollment
import com.example.data.model.ExamAttempt
import com.example.data.model.ExamQuestion
import com.example.data.model.Examination
import com.example.data.model.LabSubmission
import com.example.data.model.PracticalLab
import com.example.ui.components.StatusBadge
import com.example.ui.theme.AcademicGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SubtlePurple
import com.example.ui.viewmodel.AcademyDashboardState
import com.example.ui.viewmodel.AcademyViewModel
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LearningWorkspaceScreen(
    course: Course,
    state: AcademyDashboardState,
    viewModel: AcademyViewModel,
    initialTab: Int = 0,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val lessons by viewModel.observeLessonsForCourse(course.id)
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val enrollment = state.enrollments.firstOrNull { it.courseId == course.id }
    val courseLabs = state.labs.filter { it.courseId == course.id }
    val courseExam = state.exams.firstOrNull { it.courseId == course.id }
    val questions by remember(courseExam?.id) {
        if (courseExam != null) viewModel.observeQuestionsForExam(courseExam.id)
        else kotlinx.coroutines.flow.flowOf(emptyList())
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    var selectedTab by remember(course.id, initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 2)) }
    val tabs = listOf("Lessons (${lessons.size})", "Practical Labs (${courseLabs.size})", "Final Exam")

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(course.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("workspace_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            val useScrollableTabs = maxWidth < 460.dp
            Column(modifier = Modifier.widthIn(max = 1040.dp).fillMaxSize()) {
                if (enrollment != null && enrollment.certEligible && !enrollment.certPaid) {
                    Surface(
                        color = EmeraldVerified.copy(alpha = 0.14f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "You qualify for Digital Certification!",
                                style = MaterialTheme.typography.titleMedium,
                                color = EmeraldVerified,
                                modifier = Modifier.align(Alignment.CenterVertically)
                            )
                            Button(
                                onClick = { viewModel.openCertificationCheckout(course, enrollment) },
                                modifier = Modifier.testTag("workspace_get_cert_button")
                            ) {
                                Icon(Icons.Default.WorkspacePremium, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Pay & Claim")
                            }
                        }
                    }
                }

                if (useScrollableTabs) {
                    ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 12.dp) {
                        tabs.forEachIndexed { index, title ->
                            Tab(
                                selected = selectedTab == index,
                                onClick = { selectedTab = index },
                                text = { Text(title, maxLines = 1) },
                                modifier = Modifier.testTag("workspace_tab_$index")
                            )
                        }
                    }
                } else {
                    TabRow(selectedTabIndex = selectedTab) {
                        tabs.forEachIndexed { index, title ->
                            Tab(
                                selected = selectedTab == index,
                                onClick = { selectedTab = index },
                                text = { Text(title, maxLines = 1) },
                                modifier = Modifier.testTag("workspace_tab_$index")
                            )
                        }
                    }
                }

                when (selectedTab) {
                    0 -> LessonsPane(
                        course = course,
                        lessons = lessons,
                        completedIds = state.lessonProgress.filter { it.courseId == course.id && it.completed }.map { it.lessonId }.toSet(),
                        onCompleteLesson = { les ->
                            viewModel.completeLesson(course, les.id, lessons.map { it.id }, enrollment)
                        },
                        onGoToLabs = { selectedTab = 1 },
                        onGoToExam = { selectedTab = 2 }
                    )
                    1 -> PracticalLabsPane(
                        labs = courseLabs,
                        enrollment = enrollment,
                        submissions = state.labSubmissions.associateBy { it.labId },
                        onSubmitLab = { lab, text ->
                            viewModel.evaluateAndSubmitLab(lab, text, enrollment)
                        }
                    )
                    2 -> ExaminationPane(
                        course = course,
                        exam = courseExam,
                        questions = questions,
                        attempts = state.examAttempts.filter { it.examId == courseExam?.id },
                        onSubmitExam = { qList, selectedOpts, shortAns ->
                            if (courseExam != null) {
                                viewModel.submitExamAttempt(
                                    exam = courseExam,
                                    questions = qList,
                                    selectedOptions = selectedOpts,
                                    shortAnswers = shortAns,
                                    existingAttempts = state.examAttempts.filter { it.examId == courseExam.id },
                                    enrollment = enrollment
                                )
                            }
                        },
                        onOpenReceiptUpload = {
                            if (enrollment != null && enrollment.certEligible) {
                                viewModel.openCertificationCheckout(course, enrollment)
                            } else {
                                viewModel.openGeneralPaymentModal(course)
                            }
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LessonsPane(
    course: Course,
    lessons: List<CourseLesson>,
    completedIds: Set<String>,
    onCompleteLesson: (CourseLesson) -> Unit,
    onGoToLabs: () -> Unit,
    onGoToExam: () -> Unit
) {
    var selectedLesson by remember { mutableStateOf<CourseLesson?>(null) }
    val doneCount = lessons.count { it.id in completedIds }
    val totalCount = lessons.size.coerceAtLeast(1)
    val progressRatio = (doneCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f)

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Course Curriculum • ${course.academyName}",
                                style = MaterialTheme.typography.titleMedium,
                                color = ElectricBlue
                            )
                            Text(
                                text = "$doneCount of ${lessons.size} lessons completed",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatusBadge(
                            text = "${(progressRatio * 100).toInt()}%",
                            color = if (doneCount >= lessons.size && lessons.isNotEmpty()) EmeraldVerified else ElectricBlue
                        )
                    }
                    LinearProgressIndicator(
                        progress = { progressRatio },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape)
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedButton(onClick = onGoToLabs, modifier = Modifier.testTag("lessons_goto_labs_btn")) {
                            Icon(Icons.Default.Terminal, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Open Practical Labs")
                        }
                        Button(onClick = onGoToExam, modifier = Modifier.testTag("lessons_goto_exam_btn")) {
                            Icon(Icons.Default.Quiz, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Take Final Exam")
                        }
                    }
                }
            }
        }

        items(lessons, key = { it.id }) { lesson ->
            val isDone = lesson.id in completedIds
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { selectedLesson = lesson }
                    .testTag("lesson_card_${lesson.id}")
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusBadge(lesson.sectionTitle, SubtlePurple)
                        StatusBadge(
                            if (isDone) "COMPLETED" else "${lesson.durationMinutes} min",
                            if (isDone) EmeraldVerified else ElectricBlue
                        )
                    }
                    Text(lesson.title, style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = lesson.bodyMarkdown.replace("\n", " "),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.VideoLibrary, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Video + Study Material",
                                style = MaterialTheme.typography.labelMedium,
                                color = ElectricBlue
                            )
                        }
                        OutlinedButton(
                            onClick = { selectedLesson = lesson },
                            modifier = Modifier.testTag("open_lesson_${lesson.id}")
                        ) {
                            Icon(Icons.Default.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isDone) "Review Lesson" else "Open Lesson")
                        }
                    }
                }
            }
        }
    }

    val currentLesson = selectedLesson
    if (currentLesson != null) {
        val currentIdx = lessons.indexOfFirst { it.id == currentLesson.id }
        val nextLesson = if (currentIdx >= 0 && currentIdx + 1 < lessons.size) lessons[currentIdx + 1] else null
        LessonDetailDialog(
            lesson = currentLesson,
            isCompleted = currentLesson.id in completedIds,
            hasNextLesson = nextLesson != null,
            onDismiss = { selectedLesson = null },
            onComplete = {
                onCompleteLesson(currentLesson)
            },
            onNextLesson = {
                if (nextLesson != null) selectedLesson = nextLesson
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LessonDetailDialog(
    lesson: CourseLesson,
    isCompleted: Boolean,
    hasNextLesson: Boolean,
    onDismiss: () -> Unit,
    onComplete: () -> Unit,
    onNextLesson: () -> Unit
) {
    val totalSeconds = (lesson.durationMinutes.coerceAtLeast(1L) * 60).toInt()
    var isPlaying by remember(lesson.id) { mutableStateOf(false) }
    var elapsedSeconds by remember(lesson.id) { mutableIntStateOf(0) }
    var playbackSpeed by remember(lesson.id) { mutableFloatStateOf(1.0f) }

    LaunchedEffect(lesson.id, isPlaying, playbackSpeed) {
        while (isPlaying && elapsedSeconds < totalSeconds) {
            delay((1000L / playbackSpeed).toLong().coerceAtLeast(350L))
            elapsedSeconds = (elapsedSeconds + 1).coerceAtMost(totalSeconds)
            if (elapsedSeconds >= totalSeconds) {
                isPlaying = false
            }
        }
    }

    val progressFraction = (elapsedSeconds.toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f)
    val currentSegmentTitle = when {
        progressFraction < 0.34f -> "Chapter 1 • Core Concept & Architecture Overview"
        progressFraction < 0.68f -> "Chapter 2 • Guided Implementation & Code Walkthrough"
        else -> "Chapter 3 • Industry Best Practices & Exam Review"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                StatusBadge(lesson.sectionTitle, SubtlePurple)
                Text(lesson.title, style = MaterialTheme.typography.titleLarge)
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Interactive Video Lesson Player
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = DeepNavy,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color(0xFF0B1723), Color(0xFF132944))
                                    )
                                )
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StatusBadge("HD VIDEO LESSON", ElectricBlue)
                                TextButton(
                                    onClick = {
                                        playbackSpeed = when (playbackSpeed) {
                                            1.0f -> 1.25f
                                            1.25f -> 1.5f
                                            else -> 1.0f
                                        }
                                    },
                                    modifier = Modifier.testTag("video_speed_button")
                                ) {
                                    Icon(Icons.Default.Speed, contentDescription = "Playback speed", tint = Color(0xFF93C5FD), modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("${playbackSpeed}x", color = Color(0xFF93C5FD))
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    color = if (isPlaying) AcademicGold else ElectricBlue,
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clickable {
                                            if (elapsedSeconds >= totalSeconds) elapsedSeconds = 0
                                            isPlaying = !isPlaying
                                        }
                                        .testTag("video_play_pause_button")
                                ) {
                                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                            contentDescription = if (isPlaying) "Pause video lesson" else "Play video lesson",
                                            tint = Color.White,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = currentSegmentTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = if (isPlaying) "Playing lecture walkthrough • Stream active" else "Tap play to stream interactive video lesson",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFF93C5FD)
                                    )
                                }
                            }

                            Column {
                                Slider(
                                    value = elapsedSeconds.toFloat(),
                                    onValueChange = { elapsedSeconds = it.toInt() },
                                    valueRange = 0f..totalSeconds.toFloat(),
                                    colors = SliderDefaults.colors(
                                        thumbColor = Color(0xFF38BDF8),
                                        activeTrackColor = Color(0xFF38BDF8),
                                        inactiveTrackColor = Color(0xFF1E3A5F)
                                    )
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "%02d:%02d".format(elapsedSeconds / 60, elapsedSeconds % 60),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFFCBD5E1)
                                    )
                                    Text(
                                        text = "%02d:%02d".format(totalSeconds / 60, totalSeconds % 60),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFFCBD5E1)
                                    )
                                }
                            }
                        }
                    }
                }

                // Study Materials Header
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.MenuBook, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Comprehensive Study Material & Lecture Notes", style = MaterialTheme.typography.titleMedium, color = ElectricBlue)
                    }
                }

                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = lesson.bodyMarkdown,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                if (lesson.codeSnippet.isNotBlank()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Practical Code / Reference Example", style = MaterialTheme.typography.labelLarge)
                            Surface(
                                color = DeepNavy,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = lesson.codeSnippet,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    color = Color(0xFF93C5FD),
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                }

                if (lesson.attachmentName.isNotBlank()) {
                    item {
                        Surface(
                            color = AcademicGold.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.AttachFile, contentDescription = null, tint = AcademicGold, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Study Resource Included: ${lesson.attachmentName}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (hasNextLesson) {
                    OutlinedButton(
                        onClick = onNextLesson,
                        modifier = Modifier.testTag("next_lesson_button")
                    ) {
                        Text("Next")
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                }
                Button(
                    onClick = onComplete,
                    enabled = !isCompleted,
                    modifier = Modifier.testTag("complete_lesson_button")
                ) {
                    Icon(if (isCompleted) Icons.Default.CheckCircle else Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isCompleted) "Completed" else "Mark Completed")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PracticalLabsPane(
    labs: List<PracticalLab>,
    enrollment: Enrollment?,
    submissions: Map<String, LabSubmission>,
    onSubmitLab: (PracticalLab, String) -> Unit
) {
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Box(
                modifier = Modifier.fillMaxWidth().height(120.dp).clip(RoundedCornerShape(16.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_lab_banner),
                    contentDescription = "Isolated practical lab sandbox",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier.fillMaxSize().background(DeepNavy.copy(alpha = 0.72f)).padding(14.dp),
                    contentAlignment = Alignment.BottomStart
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Security, contentDescription = null, tint = Color(0xFF60A5FA))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "Isolated Sandbox Practical Environment",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                    }
                }
            }
        }

        if (labs.isEmpty()) {
            item { Text("No practical labs configured for this course yet.") }
        } else {
            items(labs, key = { it.id }) { lab ->
                val existingSub = submissions[lab.id]
                var codeText by remember(lab.id, existingSub?.submissionText) {
                    mutableStateOf(existingSub?.submissionText ?: lab.starterCode)
                }
                val isPassed = enrollment?.completedLabIds?.contains(lab.id) == true
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            StatusBadge(lab.domain, SubtlePurple)
                            if (existingSub != null) {
                                StatusBadge(
                                    "Score: ${existingSub.instructorScore}/100 (${existingSub.status})",
                                    if (isPassed || existingSub.instructorScore >= 60L) EmeraldVerified else AcademicGold
                                )
                            }
                        }
                        Text(lab.title, style = MaterialTheme.typography.titleLarge)
                        Text(lab.prompt, style = MaterialTheme.typography.bodyMedium)
                        Text(lab.isolatedModeNote, style = MaterialTheme.typography.bodySmall, color = ElectricBlue)

                        if (lab.expectedKeywords.isNotEmpty()) {
                            Text("Sandbox Evaluation Checklist:", style = MaterialTheme.typography.labelLarge)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                lab.expectedKeywords.forEach { kw ->
                                    val satisfied = codeText.contains(kw, ignoreCase = true)
                                    FilterChip(
                                        selected = satisfied,
                                        onClick = {},
                                        enabled = false,
                                        label = {
                                            Text(
                                                text = if (satisfied) "✓ $kw" else kw,
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        }
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = codeText,
                            onValueChange = { codeText = it },
                            label = { Text("Sandbox Code / Configuration") },
                            minLines = 5,
                            textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            modifier = Modifier.fillMaxWidth().testTag("lab_editor_${lab.id}")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { codeText = lab.starterCode },
                                modifier = Modifier.testTag("reset_lab_${lab.id}")
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Reset")
                            }
                            Button(
                                onClick = { onSubmitLab(lab, codeText) },
                                modifier = Modifier.weight(1f).testTag("submit_lab_${lab.id}")
                            ) {
                                Icon(Icons.Default.Terminal, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Evaluate & Submit Lab")
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class QuestionReview(
    val question: ExamQuestion,
    val selectedIndex: Int?,
    val shortAnswer: String?,
    val isCorrect: Boolean
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExaminationPane(
    course: Course,
    exam: Examination?,
    questions: List<ExamQuestion>,
    attempts: List<ExamAttempt>,
    onSubmitExam: (List<ExamQuestion>, Map<String, Int>, Map<String, String>) -> Unit,
    onOpenReceiptUpload: () -> Unit
) {
    if (exam == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No examination assigned to this course.")
        }
        return
    }

    var examStarted by remember(exam.id) { mutableStateOf(false) }
    var remainingSeconds by remember(exam.id) { mutableIntStateOf((exam.durationMinutes * 60).toInt()) }
    val selectedOptions = remember(exam.id) { mutableStateMapOf<String, Int>() }
    val shortAnswers = remember(exam.id) { mutableStateMapOf<String, String>() }
    var reviewItems by remember(exam.id) { mutableStateOf<List<QuestionReview>>(emptyList()) }

    val orderedQuestions = remember(questions, exam.randomizeQuestions, examStarted) {
        if (exam.randomizeQuestions && examStarted) questions.shuffled() else questions
    }

    val answeredCount = orderedQuestions.count { q ->
        if (q.questionType == "SHORT_ANSWER" || q.questionType == "PRACTICAL") {
            !shortAnswers[q.id].isNullOrBlank()
        } else {
            selectedOptions.containsKey(q.id)
        }
    }
    val hasPassedAnyAttempt = attempts.any { it.passed }

    fun finalizeSubmission() {
        examStarted = false
        val breakdown = orderedQuestions.map { q ->
            if (q.questionType == "SHORT_ANSWER" || q.questionType == "PRACTICAL") {
                val ans = shortAnswers[q.id].orEmpty().trim()
                val expectedWords = q.correctAnswerText.split(" ").filter { it.length >= 2 }
                val ok = expectedWords.isNotEmpty() && expectedWords.any { ans.contains(it, ignoreCase = true) }
                QuestionReview(q, null, ans, ok)
            } else {
                val chosen = selectedOptions[q.id]
                val ok = chosen != null && chosen.toLong() == q.correctOptionIndex
                QuestionReview(q, chosen, null, ok)
            }
        }
        reviewItems = breakdown
        onSubmitExam(orderedQuestions, selectedOptions.toMap(), shortAnswers.toMap())
    }

    LaunchedEffect(examStarted) {
        if (examStarted) {
            while (remainingSeconds > 0 && examStarted) {
                delay(1000L)
                remainingSeconds -= 1
            }
            if (remainingSeconds == 0 && examStarted) {
                finalizeSubmission()
            }
        }
    }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Quiz, contentDescription = null, tint = ElectricBlue)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(exam.title, style = MaterialTheme.typography.titleLarge)
                        }
                        if (hasPassedAnyAttempt) {
                            StatusBadge("PASSED", EmeraldVerified)
                        }
                    }
                    Text(
                        text = "${questions.size} Questions • Duration: ${exam.durationMinutes} mins • Pass Mark: ${exam.passMarkPercent}% • Attempts: ${attempts.size}/${exam.maxAttempts}",
                        style = MaterialTheme.typography.bodyMedium
                    )

                    if (!examStarted) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(
                                onClick = {
                                    selectedOptions.clear()
                                    shortAnswers.clear()
                                    reviewItems = emptyList()
                                    remainingSeconds = (exam.durationMinutes * 60).toInt()
                                    examStarted = true
                                },
                                enabled = attempts.size < exam.maxAttempts && questions.isNotEmpty(),
                                modifier = Modifier.testTag("start_exam_button")
                            ) {
                                Text(
                                    when {
                                        questions.isEmpty() -> "Exam Questions Loading..."
                                        attempts.size >= exam.maxAttempts -> "Max Attempts Reached"
                                        attempts.isEmpty() -> "Start Timed Examination"
                                        else -> "Retake Examination"
                                    }
                                )
                            }
                            if (hasPassedAnyAttempt) {
                                OutlinedButton(
                                    onClick = onOpenReceiptUpload,
                                    modifier = Modifier.testTag("exam_upload_receipt_button")
                                ) {
                                    Icon(Icons.Default.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Upload Certification Receipt")
                                }
                            }
                        }
                    } else {
                        val mins = remainingSeconds / 60
                        val secs = remainingSeconds % 60
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Timer, contentDescription = "Timer", tint = CrimsonAlert)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Time: %02d:%02d".format(mins, secs),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = CrimsonAlert
                                )
                            }
                            StatusBadge("Answered $answeredCount/${orderedQuestions.size}", ElectricBlue)
                        }
                        LinearProgressIndicator(
                            progress = {
                                if (orderedQuestions.isNotEmpty()) answeredCount.toFloat() / orderedQuestions.size.toFloat()
                                else 0f
                            },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape)
                        )
                    }
                }
            }
        }

        if (examStarted) {
            items(orderedQuestions, key = { it.id }) { q ->
                val qIdx = orderedQuestions.indexOf(q) + 1
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusBadge("Question $qIdx • ${q.questionType} • ${q.points} pts", ElectricBlue)
                        Text(q.prompt, style = MaterialTheme.typography.titleMedium)
                        if (q.questionType == "SHORT_ANSWER" || q.questionType == "PRACTICAL") {
                            OutlinedTextField(
                                value = shortAnswers[q.id] ?: "",
                                onValueChange = { shortAnswers[q.id] = it },
                                label = { Text("Your Answer") },
                                minLines = 3,
                                modifier = Modifier.fillMaxWidth().testTag("exam_short_${q.id}")
                            )
                        } else {
                            q.options.forEachIndexed { idx, opt ->
                                val isSelected = selectedOptions[q.id] == idx
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isSelected) ElectricBlue.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(
                                            width = 1.dp,
                                            color = if (isSelected) ElectricBlue else Color.Transparent,
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .clickable { selectedOptions[q.id] = idx }
                                        .testTag("exam_opt_${q.id}_$idx")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp)
                                    ) {
                                        RadioButton(
                                            selected = isSelected,
                                            onClick = { selectedOptions[q.id] = idx }
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(opt, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
            item {
                Button(
                    onClick = { finalizeSubmission() },
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("submit_exam_button")
                ) {
                    Text("Submit Examination (${answeredCount}/${orderedQuestions.size} Answered)")
                }
            }
        }

        if (reviewItems.isNotEmpty() && !examStarted) {
            item {
                Text("Answer Review Breakdown (${course.title})", style = MaterialTheme.typography.titleMedium, color = ElectricBlue)
            }
            items(reviewItems, key = { it.question.id }) { rev ->
                val q = rev.question
                val correctLabel = if (q.questionType == "SHORT_ANSWER" || q.questionType == "PRACTICAL") {
                    q.correctAnswerText
                } else {
                    q.options.getOrNull(q.correctOptionIndex.toInt()) ?: "Option ${q.correctOptionIndex + 1}"
                }
                val userLabel = if (q.questionType == "SHORT_ANSWER" || q.questionType == "PRACTICAL") {
                    rev.shortAnswer?.ifBlank { "No answer" } ?: "No answer"
                } else {
                    rev.selectedIndex?.let { q.options.getOrNull(it) } ?: "No option selected"
                }
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (rev.isCorrect) Icons.Default.CheckCircle else Icons.Default.Cancel,
                                contentDescription = if (rev.isCorrect) "Correct" else "Incorrect",
                                tint = if (rev.isCorrect) EmeraldVerified else CrimsonAlert,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(q.prompt, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        }
                        Text("Your answer: $userLabel", style = MaterialTheme.typography.bodySmall)
                        if (!rev.isCorrect) {
                            Text("Expected answer: $correctLabel", style = MaterialTheme.typography.bodySmall, color = EmeraldVerified)
                        }
                    }
                }
            }
        }

        if (attempts.isNotEmpty()) {
            item { Text("Previous Attempts (${attempts.size})", style = MaterialTheme.typography.titleMedium) }
            items(attempts, key = { it.id.ifBlank { "${it.attemptNumber}" } }) { att ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Attempt #${att.attemptNumber}", style = MaterialTheme.typography.titleMedium)
                            Text(att.feedback, style = MaterialTheme.typography.bodySmall)
                        }
                        StatusBadge(
                            if (att.passed) "PASS ${att.finalScorePercent}%" else "FAIL ${att.finalScorePercent}%",
                            if (att.passed) EmeraldVerified else CrimsonAlert
                        )
                    }
                }
            }
        }
    }
}
