package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.text.style.TextOverflow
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.Course
import com.example.data.model.CourseLesson
import com.example.data.model.Enrollment
import com.example.data.model.ExamAttempt
import com.example.data.model.ExamQuestion
import com.example.data.model.Examination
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LearningWorkspaceScreen(
    course: Course,
    state: AcademyDashboardState,
    viewModel: AcademyViewModel,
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

    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Lessons (${lessons.size})", "Practical Labs (${courseLabs.size})", "Final Exam")

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(course.title, maxLines = 1) },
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
                        @OptIn(ExperimentalLayoutApi::class)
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
                        }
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
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun LessonsPane(
    course: Course,
    lessons: List<CourseLesson>,
    completedIds: Set<String>,
    onCompleteLesson: (CourseLesson) -> Unit
) {
    var selectedLesson by remember { mutableStateOf<CourseLesson?>(null) }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("Course Curriculum • ${course.academyName}", style = MaterialTheme.typography.titleMedium, color = ElectricBlue)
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
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        StatusBadge(lesson.sectionTitle, SubtlePurple)
                        StatusBadge(if (isDone) "COMPLETED" else "${lesson.durationMinutes} min", if (isDone) EmeraldVerified else ElectricBlue)
                    }
                    Text(lesson.title, style = MaterialTheme.typography.titleLarge)
                    Text(lesson.bodyMarkdown, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Video Lesson Available", style = MaterialTheme.typography.bodySmall, color = ElectricBlue)
                        }
                        Text("Tap to open study material", style = MaterialTheme.typography.bodySmall, color = AcademicGold)
                    }
                }
            }
        }
    }

    if (selectedLesson != null) {
        LessonDetailDialog(
            lesson = selectedLesson!!,
            isCompleted = selectedLesson!!.id in completedIds,
            onDismiss = { selectedLesson = null },
            onComplete = {
                onCompleteLesson(selectedLesson!!)
                selectedLesson = null
            }
        )
    }
}

@Composable
private fun LessonDetailDialog(
    lesson: CourseLesson,
    isCompleted: Boolean,
    onDismiss: () -> Unit,
    onComplete: () -> Unit
) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                StatusBadge(lesson.sectionTitle, SubtlePurple)
                Text(lesson.title, style = MaterialTheme.typography.titleLarge)
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier.height(380.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(DeepNavy),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                color = ElectricBlue,
                                shape = androidx.compose.foundation.shape.CircleShape,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = "Play Video", tint = Color.White)
                                }
                            }
                            Text("Video Lesson (${lesson.durationMinutes} mins)", style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Text("Interactive HD Video & Screencast", style = MaterialTheme.typography.bodySmall, color = Color(0xFF93C5FD))
                        }
                    }
                }
                item {
                    Text("Comprehensive Study Material & Notes", style = MaterialTheme.typography.titleMedium, color = ElectricBlue)
                }
                item {
                    Text(lesson.bodyMarkdown, style = MaterialTheme.typography.bodyMedium)
                }
                if (lesson.codeSnippet.isNotBlank()) {
                    item {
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
                if (lesson.attachmentName.isNotBlank()) {
                    item {
                        Text(
                            text = "Downloadable Resource: ${lesson.attachmentName}",
                            style = MaterialTheme.typography.labelMedium,
                            color = AcademicGold
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onComplete,
                enabled = !isCompleted
            ) {
                Icon(if (isCompleted) Icons.Default.CheckCircle else Icons.Default.PlayArrow, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isCompleted) "Completed" else "Mark Lesson Completed")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

@Composable
private fun PracticalLabsPane(
    labs: List<PracticalLab>,
    enrollment: Enrollment?,
    submissions: Map<String, com.example.data.model.LabSubmission>,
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
                        OutlinedTextField(
                            value = codeText,
                            onValueChange = { codeText = it },
                            label = { Text("Sandbox Code / Configuration") },
                            minLines = 5,
                            textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            modifier = Modifier.fillMaxWidth().testTag("lab_editor_${lab.id}")
                        )
                        Button(
                            onClick = { onSubmitLab(lab, codeText) },
                            modifier = Modifier.fillMaxWidth().testTag("submit_lab_${lab.id}")
                        ) {
                            Icon(Icons.Default.Terminal, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Evaluate & Submit Lab")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExaminationPane(
    exam: Examination?,
    questions: List<ExamQuestion>,
    attempts: List<ExamAttempt>,
    onSubmitExam: (List<ExamQuestion>, Map<String, Int>, Map<String, String>) -> Unit
) {
    if (exam == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No examination assigned to this course.")
        }
        return
    }

    var examStarted by remember { mutableStateOf(false) }
    var remainingSeconds by remember(exam.id) { mutableIntStateOf((exam.durationMinutes * 60).toInt()) }
    val selectedOptions = remember(exam.id) { mutableStateMapOf<String, Int>() }
    val shortAnswers = remember(exam.id) { mutableStateMapOf<String, String>() }

    val orderedQuestions = remember(questions, exam.randomizeQuestions, examStarted) {
        if (exam.randomizeQuestions) questions.shuffled() else questions
    }

    LaunchedEffect(examStarted) {
        if (examStarted) {
            while (remainingSeconds > 0 && examStarted) {
                delay(1000L)
                remainingSeconds -= 1
            }
            if (remainingSeconds == 0 && examStarted) {
                examStarted = false
                onSubmitExam(orderedQuestions, selectedOptions.toMap(), shortAnswers.toMap())
            }
        }
    }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Quiz, contentDescription = null, tint = ElectricBlue)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(exam.title, style = MaterialTheme.typography.titleLarge)
                    }
                    Text(
                        "Duration: ${exam.durationMinutes} mins • Pass Mark: ${exam.passMarkPercent}% • Attempts Used: ${attempts.size}/${exam.maxAttempts}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (!examStarted) {
                        Button(
                            onClick = {
                                remainingSeconds = (exam.durationMinutes * 60).toInt()
                                examStarted = true
                            },
                            enabled = attempts.size < exam.maxAttempts,
                            modifier = Modifier.fillMaxWidth().testTag("start_exam_button")
                        ) {
                            Text(if (attempts.size >= exam.maxAttempts) "Max Attempts Reached" else "Start Timed Examination")
                        }
                    } else {
                        val mins = remainingSeconds / 60
                        val secs = remainingSeconds % 60
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Timer, contentDescription = "Timer", tint = CrimsonAlert)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Time Remaining: %02d:%02d".format(mins, secs),
                                style = MaterialTheme.typography.titleMedium,
                                color = CrimsonAlert
                            )
                        }
                    }
                }
            }
        }

        if (examStarted) {
            items(orderedQuestions, key = { it.id }) { q ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusBadge("${q.questionType} • ${q.points} pts", ElectricBlue)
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
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    RadioButton(
                                        selected = selectedOptions[q.id] == idx,
                                        onClick = { selectedOptions[q.id] = idx },
                                        modifier = Modifier.testTag("exam_opt_${q.id}_$idx")
                                    )
                                    Text(opt, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
            }
            item {
                Button(
                    onClick = {
                        examStarted = false
                        onSubmitExam(orderedQuestions, selectedOptions.toMap(), shortAnswers.toMap())
                    },
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("submit_exam_button")
                ) {
                    Text("Submit Examination for Grading")
                }
            }
        }

        if (attempts.isNotEmpty()) {
            item { Text("Previous Attempts", style = MaterialTheme.typography.titleMedium) }
            items(attempts, key = { it.id.ifBlank { "${it.attemptNumber}" } }) { att ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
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
