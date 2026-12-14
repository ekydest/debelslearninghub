package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.Course
import com.example.data.model.CourseModule
import com.example.data.model.CourseSubmodule
import com.example.data.model.ExamAttempt
import com.example.data.model.ExamQuestion
import com.example.data.model.Examination
import com.example.data.seed.DefaultLabCurriculum
import com.example.ui.components.CertificateIssuanceErrorBanner
import com.example.ui.components.StatusBadge
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldVerified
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

    val customLessons = state.customLessonsByCourse[course.id].orEmpty()
    val modules = remember(course, state.modularState, customLessons, lessons) {
        viewModel.modular.resolveModules(course, (lessons + customLessons).distinctBy { it.id })
    }
    val submodules = remember(course, state.modularState, customLessons, lessons) {
        viewModel.modular.resolveSubmodules(course, (lessons + customLessons).distinctBy { it.id })
    }
    val orderedSubmodulePairs = remember(modules, submodules) {
        modules.filter { it.published }.sortedBy { it.sortOrder }.flatMap { mod ->
            submodules.filter { it.moduleId == mod.id && it.published }.sortedBy { it.sortOrder }.map { sub ->
                mod to sub
            }
        }
    }

    var selectedSubmodulePair by remember(course.id) { mutableStateOf<Pair<CourseModule, CourseSubmodule>?>(null) }

    val activeSubPair = selectedSubmodulePair
    if (activeSubPair != null) {
        val refreshedMod = modules.firstOrNull { it.id == activeSubPair.first.id } ?: activeSubPair.first
        val refreshedSub = submodules.firstOrNull { it.id == activeSubPair.second.id } ?: activeSubPair.second
        SubmoduleLearningScreen(
            course = course,
            module = refreshedMod,
            submodule = refreshedSub,
            orderedSubmodules = orderedSubmodulePairs,
            state = state,
            viewModel = viewModel,
            onBack = { selectedSubmodulePair = null },
            onSelectSubmodule = { m, s -> selectedSubmodulePair = m to s }
        )
        return
    }

    val unitActivities = remember(course, lessons, state.unitLabActivities) {
        DefaultLabCurriculum.mergeUnitActivities(course, lessons, state.unitLabActivities)
    }

    var selectedTab by remember(course.id, initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 2)) }
    val publishedModuleCount = modules.count { it.published }
    val tabs = listOf("Modules ($publishedModuleCount)", "Live Labs (${unitActivities.size})", "Final Exam")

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
                val verifiedPayment = state.payments.firstOrNull {
                    it.courseId == course.id && it.status == "VERIFIED" && it.verifiedOnBackend
                }
                val hasCert = state.certificates.any { it.courseId == course.id && it.verifyUrl.isNotBlank() }
                if (enrollment != null && enrollment.certEligible && !hasCert) {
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
                                onClick = {
                                    if (verifiedPayment != null) {
                                        viewModel.issueCertificateFromVerifiedPayment(verifiedPayment)
                                    } else {
                                        viewModel.openCertificationCheckout(course, enrollment)
                                    }
                                },
                                enabled = !state.isIssuingCertificate,
                                modifier = Modifier.testTag("workspace_get_cert_button")
                            ) {
                                Icon(Icons.Default.WorkspacePremium, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (verifiedPayment != null) "Issue Certificate" else "Pay & Claim")
                            }
                        }
                    }
                }

                if (state.isIssuingCertificate || !state.certificateIssuanceError.isNullOrBlank()) {
                    CertificateIssuanceErrorBanner(
                        errorMessage = state.certificateIssuanceError,
                        isIssuing = state.isIssuingCertificate,
                        onRetry = { viewModel.retryCertificateIssuance() },
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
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
                    0 -> ModularCourseOverviewPane(
                        course = course,
                        state = state,
                        modules = modules,
                        submodules = submodules,
                        enrollment = enrollment,
                        onOpenSubmodule = { mod, sub -> selectedSubmodulePair = mod to sub },
                        onGoToLabs = { selectedTab = 1 },
                        onGoToExam = { selectedTab = 2 }
                    )
                    1 -> PracticalLabsPane(
                        lessons = lessons,
                        unitActivities = unitActivities,
                        completedUnitActivityIds = state.completedUnitActivityIds,
                        unitActivityResponses = state.unitActivityResponses,
                        onCompleteUnitActivity = { lesson, act, response ->
                            viewModel.completeUnitLabActivity(course, lesson, act, response, lessons.size)
                        },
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
