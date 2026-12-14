package com.example.ui.screens

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.MediaController
import android.widget.Toast
import android.widget.VideoView
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.ModularJsonCodec
import com.example.data.model.Course
import com.example.data.model.CourseModule
import com.example.data.model.CourseStatus
import com.example.data.model.CourseSubmodule
import com.example.data.model.Enrollment
import com.example.data.model.LearningMaterial
import com.example.data.model.SubmoduleQuestionType
import com.example.data.model.VideoReviewStatus
import com.example.data.seed.ModularCurriculumMapper
import com.example.domain.ModularProgressCalculator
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
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ModularCourseOverviewPane(
    course: Course,
    state: AcademyDashboardState,
    modules: List<CourseModule>,
    submodules: List<CourseSubmodule>,
    enrollment: Enrollment?,
    onOpenSubmodule: (CourseModule, CourseSubmodule) -> Unit,
    onGoToLabs: () -> Unit,
    onGoToExam: () -> Unit
) {
    val enrichedCourse = remember(course) { ModularCurriculumMapper.enrichCourse(course) }
    val userId = state.profile?.userId.orEmpty()
    val subProgressMap = remember(state.modularState.submoduleProgressByUser, userId) {
        state.modularState.submoduleProgressByUser[userId].orEmpty()
    }
    val videoProgressMap = remember(state.modularState.videoProgressByUser, userId) {
        state.modularState.videoProgressByUser[userId].orEmpty()
    }

    val publishedModules = remember(modules) {
        modules.filter { it.published }.sortedBy { it.sortOrder }
    }
    val submodulesByModule = remember(publishedModules, submodules) {
        publishedModules.associate { mod ->
            mod.id to submodules.filter { it.moduleId == mod.id && it.published }.sortedBy { it.sortOrder }
        }
    }
    val moduleCompletions = remember(userId, publishedModules, submodulesByModule, subProgressMap) {
        publishedModules.associate { mod ->
            mod.id to ModularProgressCalculator.computeModuleCompletion(
                userId = userId,
                module = mod,
                submodules = submodulesByModule[mod.id].orEmpty(),
                progressBySubmoduleId = subProgressMap
            )
        }
    }
    val summary = remember(publishedModules, submodulesByModule, subProgressMap, moduleCompletions) {
        ModularProgressCalculator.computeCourseProgressSummary(
            modules = publishedModules,
            submodulesByModule = submodulesByModule,
            progressBySubmoduleId = subProgressMap,
            moduleCompletions = moduleCompletions
        )
    }

    val expandedModules = remember(course.id) {
        mutableStateMapOf<String, Boolean>().apply {
            publishedModules.firstOrNull()?.let { put(it.id, true) }
        }
    }

    val continueTarget = remember(publishedModules, submodulesByModule, subProgressMap) {
        publishedModules.firstNotNullOfOrNull { mod ->
            submodulesByModule[mod.id].orEmpty().firstOrNull { subProgressMap[it.id]?.completed != true }
                ?.let { sub -> mod to sub }
        } ?: publishedModules.firstNotNullOfOrNull { mod ->
            submodulesByModule[mod.id].orEmpty().firstOrNull()?.let { sub -> mod to sub }
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize().testTag("modular_course_overview_list")
    ) {
        // Level 1 Course Progress & Metadata Card
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StatusBadge(enrichedCourse.courseCode, ElectricBlue)
                        StatusBadge(enrichedCourse.level, SubtlePurple)
                        StatusBadge(
                            text = "${summary.overallPercent}% COMPLETE",
                            color = if (summary.overallPercent >= 100L) EmeraldVerified else ElectricBlue
                        )
                    }
                    Text(
                        text = "${enrichedCourse.category} • ${enrichedCourse.durationHours}h • Instructor: ${enrichedCourse.instructorName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Modules: ${summary.completedModules}/${summary.totalModules} • Submodules: ${summary.completedSubmodules}/${summary.totalSubmodules}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    LinearProgressIndicator(
                        progress = { (summary.overallPercent / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape)
                    )
                    if (enrichedCourse.learningObjectives.isNotEmpty()) {
                        Text("Learning Objectives", style = MaterialTheme.typography.labelLarge)
                        enrichedCourse.learningObjectives.take(3).forEach { obj ->
                            Text(
                                text = "• $obj",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (continueTarget != null) {
                            Button(
                                onClick = { onOpenSubmodule(continueTarget.first, continueTarget.second) },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("modular_continue_btn")
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (summary.completedSubmodules > 0) "Resume Learning" else "Start First Submodule")
                            }
                        }
                        OutlinedButton(
                            onClick = onGoToLabs,
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("lessons_goto_labs_btn")
                        ) {
                            Icon(Icons.Default.Terminal, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Practical Labs")
                        }
                        OutlinedButton(
                            onClick = onGoToExam,
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("lessons_goto_exam_btn")
                        ) {
                            Icon(Icons.Default.Quiz, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (enrollment?.examPassed == true) "Exam Passed" else "Final Exam")
                        }
                    }
                }
            }
        }

        // Expandable Level 2 Module Accordions -> Level 3 Submodules
        items(publishedModules, key = { it.id }) { module ->
            val modSubs = submodulesByModule[module.id].orEmpty()
            val modComp = moduleCompletions[module.id]
            val isExpanded = expandedModules[module.id] == true
            val isModDone = modComp?.completed == true

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth().testTag("module_accordion_${module.id}")
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expandedModules[module.id] = !isExpanded }
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StatusBadge(
                                    text = if (isModDone) "MODULE DONE" else "${modComp?.completedSubmodulesCount ?: 0}/${modSubs.size}",
                                    color = if (isModDone) EmeraldVerified else SubtlePurple
                                )
                                if (module.requireAssessmentPass) {
                                    StatusBadge("Quiz >= ${module.minAssessmentScore}%", AcademicGold)
                                }
                            }
                            Text(module.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = modComp?.gateNote ?: module.completionRuleSummary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            LinearProgressIndicator(
                                progress = { ((modComp?.progressPercent ?: 0L) / 100f).coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth().padding(top = 4.dp).height(6.dp).clip(CircleShape)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        IconButton(
                            onClick = { expandedModules[module.id] = !isExpanded },
                            modifier = Modifier.testTag("toggle_module_${module.id}")
                        ) {
                            Icon(
                                imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = if (isExpanded) "Collapse module" else "Expand module"
                            )
                        }
                    }

                    AnimatedVisibility(visible = isExpanded) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (module.description.isNotBlank()) {
                                Text(
                                    text = module.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (module.learningObjectives.isNotEmpty()) {
                                module.learningObjectives.forEach { obj ->
                                    Text(
                                        text = "✓ $obj",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EmeraldVerified
                                    )
                                }
                            }

                            HorizontalDivider()

                            if (modSubs.isEmpty()) {
                                Text(
                                    text = "No published submodules inside this module yet.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                modSubs.forEach { sub ->
                                    val subProg = subProgressMap[sub.id]
                                    val vidProg = videoProgressMap[sub.id]
                                    val video = state.modularState.videosBySubmodule[sub.id]
                                    val hasPublishedVideo = video != null && video.published && video.reviewStatus == VideoReviewStatus.PUBLISHED.name
                                    val isDone = subProg?.completed == true

                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                                        border = if (isDone) BorderStroke(1.dp, EmeraldVerified.copy(alpha = 0.6f)) else null,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 56.dp)
                                            .clickable { onOpenSubmodule(module, sub) }
                                            .testTag("open_submodule_${sub.id}")
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (isDone) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                                contentDescription = if (isDone) "Submodule completed" else "Submodule incomplete",
                                                tint = if (isDone) EmeraldVerified else ElectricBlue
                                            )
                                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                Text(sub.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
                                                FlowRow(
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    StatusBadge("${sub.estimatedMinutes}m", ElectricBlue)
                                                    if (hasPublishedVideo) {
                                                        val watchPct = vidProg?.watchPercent ?: 0L
                                                        StatusBadge(
                                                            text = if (watchPct > 0L) "AI Video $watchPct%" else "AI Video Ready",
                                                            color = SubtlePurple
                                                        )
                                                    }
                                                    if ((subProg?.bestAssessmentScore ?: 0L) > 0L) {
                                                        StatusBadge(
                                                            text = "Quiz ${subProg?.bestAssessmentScore}%",
                                                            color = if (subProg?.assessmentPassed == true) EmeraldVerified else AcademicGold
                                                        )
                                                    }
                                                }
                                            }
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                                contentDescription = "Open submodule",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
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
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SubmoduleLearningScreen(
    course: Course,
    module: CourseModule,
    submodule: CourseSubmodule,
    orderedSubmodules: List<Pair<CourseModule, CourseSubmodule>>,
    state: AcademyDashboardState,
    viewModel: AcademyViewModel,
    onBack: () -> Unit,
    onSelectSubmodule: (CourseModule, CourseSubmodule) -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val userId = state.profile?.userId.orEmpty()
    val modState = state.modularState
    val subProgress = modState.submoduleProgressByUser[userId]?.get(submodule.id)
    val videoProgress = modState.videoProgressByUser[userId]?.get(submodule.id)
    val isCompleted = subProgress?.completed == true

    val rawVideo = modState.videosBySubmodule[submodule.id]
    val publishedVideo = remember(rawVideo) {
        rawVideo?.takeIf { it.published && it.reviewStatus == VideoReviewStatus.PUBLISHED.name }
    }
    val script = modState.scriptsBySubmodule[submodule.id]
    val transcript = modState.transcriptsBySubmodule[submodule.id]?.takeIf { tr ->
        publishedVideo != null && tr.videoId == publishedVideo.id
    }
    val transcriptCues = remember(transcript?.id, transcript?.cuesJson) {
        transcript?.let { ModularJsonCodec.decodeCues(it.cuesJson) }.orEmpty()
    }
    val slides = remember(script?.id, script?.slidesJson) {
        script?.let { ModularJsonCodec.decodeSlides(it.slidesJson) }.orEmpty()
    }
    val materials = remember(modState.materialsBySubmodule, submodule.id) {
        modState.materialsBySubmodule[submodule.id].orEmpty().filter { it.downloadableByStudents }
    }

    val assessment = modState.assessmentsBySubmodule[submodule.id]?.takeIf { it.published }
    val questions = remember(assessment?.id, modState.questionsByAssessment) {
        if (assessment == null) emptyList()
        else modState.questionsByAssessment[assessment.id].orEmpty().filter { it.published }.sortedBy { it.sortOrder }
    }
    val attempts = remember(modState.assessmentAttempts, userId, submodule.id) {
        modState.assessmentAttempts.filter { it.userId == userId && it.submoduleId == submodule.id }
            .sortedByDescending { it.attemptNumber }
    }
    val lastResultsMap by viewModel.modular.lastAssessmentResults.collectAsStateWithLifecycle()
    val latestGraded = lastResultsMap[submodule.id]

    // Video Player State (Resume + Speed + Cue Seeking)
    var videoSpeed by remember(submodule.id) { mutableFloatStateOf(1.0f) }
    var videoViewRef by remember(submodule.id) { mutableStateOf<VideoView?>(null) }
    var videoError by remember(submodule.id, publishedVideo?.id) { mutableStateOf<String?>(null) }
    var hasSeekedInitial by remember(submodule.id, publishedVideo?.id) { mutableStateOf(false) }

    val videoSourceUriString = remember(publishedVideo) {
        if (publishedVideo == null) ""
        else {
            val f = publishedVideo.localMp4Path.takeIf { it.isNotBlank() }?.let { File(it) }
            when {
                f != null && f.exists() -> Uri.fromFile(f).toString()
                publishedVideo.remoteVideoUrl.isNotBlank() -> publishedVideo.remoteVideoUrl
                else -> ""
            }
        }
    }

    // Periodically save video resume position & save on dispose
    LaunchedEffect(publishedVideo?.id, videoViewRef) {
        val vid = publishedVideo ?: return@LaunchedEffect
        while (true) {
            delay(3000L)
            val vv = videoViewRef
            if (vv != null && vv.isPlaying) {
                val pos = vv.currentPosition.toLong().coerceAtLeast(0L)
                val dur = vv.duration.toLong().coerceAtLeast(vid.durationSeconds * 1000L)
                viewModel.modular.saveStudentVideoPosition(course.id, module.id, submodule.id, vid.id, pos, dur)
            }
        }
    }

    DisposableEffect(publishedVideo?.id) {
        onDispose {
            val vid = publishedVideo
            val vv = videoViewRef
            if (vid != null && vv != null) {
                runCatching {
                    val pos = vv.currentPosition.toLong().coerceAtLeast(0L)
                    val dur = vv.duration.toLong().coerceAtLeast(vid.durationSeconds * 1000L)
                    if (pos > 0L) {
                        viewModel.modular.saveStudentVideoPosition(course.id, module.id, submodule.id, vid.id, pos, dur)
                    }
                }
            }
        }
    }

    // Interactive state for exercises, transcript filter, and 5-type quiz
    val checkedExercises = remember(submodule.id) { mutableStateMapOf<Int, Boolean>() }
    var transcriptQuery by remember(submodule.id) { mutableStateOf("") }
    val selectedQuizOptions = remember(submodule.id) { mutableStateMapOf<String, Int>() }
    val quizTextAnswers = remember(submodule.id) { mutableStateMapOf<String, String>() }
    var showReviewResults by remember(submodule.id, attempts.size) { mutableStateOf(latestGraded != null) }

    val currentIndex = orderedSubmodules.indexOfFirst { it.second.id == submodule.id }
    val prevPair = if (currentIndex > 0) orderedSubmodules[currentIndex - 1] else null
    val nextPair = if (currentIndex >= 0 && currentIndex + 1 < orderedSubmodules.size) orderedSubmodules[currentIndex + 1] else null

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(submodule.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            text = module.title,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("submodule_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to modules")
                    }
                }
            )
        },
        bottomBar = {
            Surface(tonalElevation = 3.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { prevPair?.let { onSelectSubmodule(it.first, it.second) } },
                        enabled = prevPair != null,
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("prev_submodule_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Previous")
                    }
                    Button(
                        onClick = { viewModel.modular.markSubmoduleCompleted(course, module.id, submodule.id, !isCompleted) },
                        modifier = Modifier.weight(1.3f).defaultMinSize(minHeight = 48.dp).testTag("mark_submodule_complete_btn")
                    ) {
                        Icon(
                            imageVector = if (isCompleted) Icons.Default.CheckCircle else Icons.Default.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (isCompleted) "Completed" else "Mark Complete")
                    }
                    OutlinedButton(
                        onClick = { nextPair?.let { onSelectSubmodule(it.first, it.second) } },
                        enabled = nextPair != null,
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("next_submodule_btn")
                    ) {
                        Text("Next")
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.widthIn(max = 960.dp).fillMaxSize()
            ) {
                // 1. Submodule Introduction & Learning Objectives
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                StatusBadge("${submodule.estimatedMinutes} min", ElectricBlue)
                                StatusBadge(
                                    text = if (isCompleted) "COMPLETED" else "IN PROGRESS",
                                    color = if (isCompleted) EmeraldVerified else AcademicGold
                                )
                            }
                            Text(submodule.title, style = MaterialTheme.typography.headlineSmall)
                            if (submodule.description.isNotBlank()) {
                                Text(
                                    text = submodule.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (submodule.learningObjectives.isNotEmpty()) {
                                Text("Learning Objectives", style = MaterialTheme.typography.titleSmall)
                                submodule.learningObjectives.forEach { obj ->
                                    Text("• $obj", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }

                // 2 & 3. AI-Generated Teaching Video & Playback Controls (Resume + Speed)
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.VideoLibrary, contentDescription = null, tint = ElectricBlue)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("AI Teaching Video Lesson", style = MaterialTheme.typography.titleLarge)
                                }
                                if (publishedVideo != null && (videoProgress?.lastPositionMs ?: 0L) > 2000L) {
                                    val sec = (videoProgress!!.lastPositionMs / 1000L).toInt()
                                    StatusBadge("Resume %02d:%02d".format(sec / 60, sec % 60), SubtlePurple)
                                }
                            }

                            if (publishedVideo != null && videoSourceUriString.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color.Black,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column {
                                        Box(modifier = Modifier.fillMaxWidth().height(230.dp)) {
                                            AndroidView(
                                                factory = { ctx ->
                                                    VideoView(ctx).apply {
                                                        val controller = MediaController(ctx)
                                                        controller.setAnchorView(this)
                                                        setMediaController(controller)
                                                        setOnPreparedListener { mp ->
                                                            mp.isLooping = false
                                                            val resumePos = videoProgress?.lastPositionMs ?: 0L
                                                            if (!hasSeekedInitial && resumePos > 2000L) {
                                                                hasSeekedInitial = true
                                                                seekTo(resumePos.toInt())
                                                            }
                                                            runCatching {
                                                                mp.playbackParams = mp.playbackParams.setSpeed(videoSpeed)
                                                            }
                                                        }
                                                        setOnCompletionListener {
                                                            val totalMs = (publishedVideo.durationSeconds * 1000L).coerceAtLeast(duration.toLong())
                                                            viewModel.modular.saveStudentVideoPosition(
                                                                course.id, module.id, submodule.id, publishedVideo.id, totalMs, totalMs
                                                            )
                                                        }
                                                        setOnErrorListener { _, _, _ ->
                                                            videoError = "Playback paused: use the study notes and transcript below."
                                                            true
                                                        }
                                                        tag = videoSourceUriString
                                                        setVideoURI(Uri.parse(videoSourceUriString))
                                                        videoViewRef = this
                                                    }
                                                },
                                                update = { view ->
                                                    videoViewRef = view
                                                    if (view.tag != videoSourceUriString) {
                                                        view.tag = videoSourceUriString
                                                        view.setVideoURI(Uri.parse(videoSourceUriString))
                                                    }
                                                },
                                                modifier = Modifier.fillMaxSize().testTag("submodule_video_player")
                                            )
                                        }
                                        if (!videoError.isNullOrBlank()) {
                                            Text(
                                                text = videoError!!,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = AcademicGold,
                                                modifier = Modifier.padding(8.dp)
                                            )
                                        }
                                    }
                                }

                                // Speed controls & progress readout
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf(0.75f, 1.0f, 1.25f, 1.5f).forEach { spd ->
                                            FilterChip(
                                                selected = videoSpeed == spd,
                                                onClick = { videoSpeed = spd },
                                                label = { Text("${spd}x") }
                                            )
                                        }
                                    }
                                    Text(
                                        text = "Watched ${videoProgress?.watchPercent ?: 0L}%",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = EmeraldVerified
                                    )
                                }

                                OutlinedButton(
                                    onClick = { openOrShareGeneratedVideo(context, publishedVideo) },
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("share_submodule_video_btn")
                                ) {
                                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Save / Share Lesson Video (.mp4)")
                                }
                            } else {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().testTag("submodule_video_pending_notice")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(Icons.Default.PlayCircleFilled, contentDescription = null, tint = ElectricBlue)
                                        Text(
                                            text = "No instructor-published AI video is live for this submodule yet. Study the comprehensive lesson notes, key learning points, practice exercises, and knowledge check below.",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. Downloadable Lesson Notes & Comprehensive Study Material
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.MenuBook, contentDescription = null, tint = ElectricBlue)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Downloadable Materials & Lesson Notes", style = MaterialTheme.typography.titleLarge)
                            }

                            materials.forEach { mat ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Default.AttachFile, contentDescription = null, tint = AcademicGold)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(mat.fileName, style = MaterialTheme.typography.titleSmall)
                                            Text("${mat.fileFormat} • ${(mat.fileSizeBytes / 1024L).coerceAtLeast(1L)} KB", style = MaterialTheme.typography.labelSmall)
                                        }
                                        IconButton(
                                            onClick = { openOrShareLearningMaterial(context, mat, shareMode = false) },
                                            modifier = Modifier.testTag("download_material_${mat.id}")
                                        ) {
                                            Icon(Icons.Default.Download, contentDescription = "Open or download material", tint = ElectricBlue)
                                        }
                                        IconButton(
                                            onClick = { openOrShareLearningMaterial(context, mat, shareMode = true) },
                                            modifier = Modifier.testTag("share_material_${mat.id}")
                                        ) {
                                            Icon(Icons.Default.Share, contentDescription = "Share study material")
                                        }
                                    }
                                }
                            }

                            if (submodule.studyNotesMarkdown.isNotBlank()) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = submodule.studyNotesMarkdown,
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }

                            if (submodule.codeSnippet.isNotBlank()) {
                                Text("Practical Reference / Code", style = MaterialTheme.typography.titleSmall)
                                Surface(
                                    color = DeepNavy,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = submodule.codeSnippet,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        color = Color(0xFF93C5FD),
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }

                            OutlinedButton(
                                onClick = {
                                    exportStudyNotesTxt(context, submodule)
                                },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("export_submodule_notes_btn")
                            ) {
                                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Export Study Notes (.txt)")
                            }
                        }
                    }
                }

                // 4b. Firebase AI Note Summary & Concept Tutor Card
                item {
                    val aiSummaries by viewModel.modular.aiSummariesBySubmodule.collectAsStateWithLifecycle()
                    val summaryLoading by viewModel.modular.aiSummaryLoading.collectAsStateWithLifecycle()
                    val summaryError by viewModel.modular.aiSummaryError.collectAsStateWithLifecycle()

                    val aiExplanations by viewModel.modular.aiExplanationsBySubmodule.collectAsStateWithLifecycle()
                    val explanationLoading by viewModel.modular.aiExplanationLoading.collectAsStateWithLifecycle()
                    val explanationError by viewModel.modular.aiExplanationError.collectAsStateWithLifecycle()

                    val lessonSummary = aiSummaries[submodule.id]
                    val lessonExplanation = aiExplanations[submodule.id]
                    var tutorTopicQuery by remember(submodule.id) { mutableStateOf("") }

                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = SubtlePurple)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("AI Note Summary & Concept Tutor", style = MaterialTheme.typography.titleLarge)
                            }
                            Text(
                                text = "Use Firebase AI Logic to summarize this submodule's notes or request a step-by-step explanation with a worked example.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            OutlinedButton(
                                onClick = { viewModel.modular.summarizeSubmoduleNotes(course, module, submodule) },
                                enabled = !summaryLoading,
                                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("student_ai_summarize_btn")
                            ) {
                                if (summaryLoading) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Summarizing Lesson Notes...")
                                } else {
                                    Icon(Icons.Default.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (lessonSummary == null) "Summarize Notes with AI" else "Refresh AI Note Summary")
                                }
                            }

                            if (!summaryError.isNullOrBlank()) {
                                Surface(
                                    color = CrimsonAlert.copy(alpha = 0.1f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = summaryError!!,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = CrimsonAlert,
                                            modifier = Modifier.weight(1f)
                                        )
                                        OutlinedButton(
                                            onClick = { viewModel.modular.summarizeSubmoduleNotes(course, module, submodule) }
                                        ) {
                                            Text("Retry")
                                        }
                                    }
                                }
                            }

                            if (lessonSummary != null) {
                                Surface(
                                    color = ElectricBlue.copy(alpha = 0.08f),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().testTag("student_ai_summary_card")
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text("Executive Summary", style = MaterialTheme.typography.titleSmall, color = ElectricBlue)
                                        Text(lessonSummary.summary, style = MaterialTheme.typography.bodyMedium)
                                        if (lessonSummary.keyConcepts.isNotEmpty()) {
                                            Text("Key Concepts", style = MaterialTheme.typography.labelLarge)
                                            lessonSummary.keyConcepts.forEach { concept ->
                                                Text("• $concept", style = MaterialTheme.typography.bodySmall)
                                            }
                                        }
                                        if (lessonSummary.studyOutline.isNotEmpty()) {
                                            Text("Study Outline", style = MaterialTheme.typography.labelLarge)
                                            lessonSummary.studyOutline.forEachIndexed { idx, step ->
                                                Text("${idx + 1}. $step", style = MaterialTheme.typography.bodySmall)
                                            }
                                        }
                                    }
                                }
                            }

                            HorizontalDivider()

                            OutlinedTextField(
                                value = tutorTopicQuery,
                                onValueChange = { tutorTopicQuery = it },
                                label = { Text("Concept or question to explain (optional)") },
                                placeholder = { Text("e.g., How does PWM control LED brightness?") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("student_ai_topic_input")
                            )

                            Button(
                                onClick = {
                                    viewModel.modular.askAiTeachingExplanation(course, module, submodule, tutorTopicQuery)
                                },
                                enabled = !explanationLoading,
                                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("student_ai_explain_btn")
                            ) {
                                if (explanationLoading) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Preparing Explanation & Example...")
                                } else {
                                    Icon(Icons.Default.Psychology, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Explain Concept + Worked Example")
                                }
                            }

                            if (!explanationError.isNullOrBlank()) {
                                Surface(
                                    color = CrimsonAlert.copy(alpha = 0.1f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = explanationError!!,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = CrimsonAlert,
                                            modifier = Modifier.weight(1f)
                                        )
                                        OutlinedButton(
                                            onClick = { viewModel.modular.askAiTeachingExplanation(course, module, submodule, tutorTopicQuery) }
                                        ) {
                                            Text("Retry")
                                        }
                                    }
                                }
                            }

                            if (lessonExplanation != null) {
                                Surface(
                                    color = SubtlePurple.copy(alpha = 0.08f),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().testTag("student_ai_explanation_card")
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(lessonExplanation.conceptTitle, style = MaterialTheme.typography.titleSmall, color = SubtlePurple)
                                        Text(lessonExplanation.explanation, style = MaterialTheme.typography.bodyMedium)
                                        if (lessonExplanation.practicalExample.isNotBlank()) {
                                            Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    Text("Worked Example", style = MaterialTheme.typography.labelLarge, color = EmeraldVerified)
                                                    Text(lessonExplanation.practicalExample, style = MaterialTheme.typography.bodySmall)
                                                }
                                            }
                                        }
                                        if (lessonExplanation.keyRuleOrFormula.isNotBlank()) {
                                            Text("Core Rule: ${lessonExplanation.keyRuleOrFormula}", style = MaterialTheme.typography.labelMedium, color = ElectricBlue)
                                        }
                                        if (lessonExplanation.commonMistake.isNotBlank()) {
                                            Text("Avoid This Mistake: ${lessonExplanation.commonMistake}", style = MaterialTheme.typography.bodySmall, color = AcademicGold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 5. Time-Coded Lesson Transcript (only when published video transcript exists)
                if (transcriptCues.isNotEmpty()) {
                    item {
                        val filteredCues = remember(transcriptCues, transcriptQuery) {
                            if (transcriptQuery.isBlank()) transcriptCues
                            else transcriptCues.filter {
                                it.heading.contains(transcriptQuery, ignoreCase = true) ||
                                    it.text.contains(transcriptQuery, ignoreCase = true)
                            }
                        }
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Subtitles, contentDescription = null, tint = SubtlePurple)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Interactive Lesson Transcript", style = MaterialTheme.typography.titleLarge)
                                }
                                OutlinedTextField(
                                    value = transcriptQuery,
                                    onValueChange = { transcriptQuery = it },
                                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                    label = { Text("Search transcript cues...") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                filteredCues.forEach { cue ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                videoViewRef?.let { vv ->
                                                    vv.seekTo(cue.startSec * 1000)
                                                    if (!vv.isPlaying) vv.start()
                                                }
                                            }
                                            .testTag("transcript_cue_${cue.slideIndex}")
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = "%02d:%02d • %s".format(cue.startSec / 60, cue.startSec % 60, cue.heading),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = ElectricBlue
                                            )
                                            Text(cue.text, style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 6. Key Learning Points
                if (submodule.keyLearningPoints.isNotEmpty()) {
                    item {
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Lightbulb, contentDescription = null, tint = AcademicGold)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Key Learning Points", style = MaterialTheme.typography.titleLarge)
                                }
                                submodule.keyLearningPoints.forEach { pt ->
                                    Surface(
                                        color = AcademicGold.copy(alpha = 0.1f),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "★ $pt",
                                            style = MaterialTheme.typography.bodyMedium,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 7. Practice Exercises
                if (submodule.practiceExercises.isNotEmpty()) {
                    item {
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Terminal, contentDescription = null, tint = EmeraldVerified)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Practice Exercises", style = MaterialTheme.typography.titleLarge)
                                }
                                submodule.practiceExercises.forEachIndexed { idx, ex ->
                                    val done = checkedExercises[idx] == true
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 48.dp)
                                            .clickable { checkedExercises[idx] = !done }
                                            .padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = done,
                                            onCheckedChange = { checkedExercises[idx] = it }
                                        )
                                        Text("${idx + 1}. $ex", style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                            }
                        }
                    }
                }

                // 8. Grounded Knowledge Assessment (5 Question Types)
                if (assessment != null && questions.isNotEmpty()) {
                    item {
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        Icon(Icons.Default.Quiz, contentDescription = null, tint = ElectricBlue)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(assessment.title, style = MaterialTheme.typography.titleLarge)
                                    }
                                    StatusBadge(
                                        text = "Pass: ${assessment.passMarkPercent}%",
                                        color = if (subProgress?.assessmentPassed == true) EmeraldVerified else ElectricBlue
                                    )
                                }
                                Text(
                                    text = "${questions.size} questions • Attempts used: ${attempts.size}/${assessment.maxAttempts}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                questions.forEachIndexed { idx, q ->
                                    val qType = SubmoduleQuestionType.fromRaw(q.questionType)
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            StatusBadge("Q${idx + 1} • ${qType.label} • ${q.points} pts", SubtlePurple)
                                            Text(q.prompt, style = MaterialTheme.typography.titleSmall)
                                            when (qType) {
                                                SubmoduleQuestionType.MCQ, SubmoduleQuestionType.TRUE_FALSE -> {
                                                    val opts = if (q.options.isNotEmpty()) q.options else listOf("True", "False")
                                                    opts.forEachIndexed { oIdx, optText ->
                                                        Row(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .defaultMinSize(minHeight = 48.dp)
                                                                .clickable { selectedQuizOptions[q.id] = oIdx },
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            RadioButton(
                                                                selected = selectedQuizOptions[q.id] == oIdx,
                                                                onClick = { selectedQuizOptions[q.id] = oIdx }
                                                            )
                                                            Text(optText, style = MaterialTheme.typography.bodyMedium)
                                                        }
                                                    }
                                                }
                                                SubmoduleQuestionType.FILL_IN_BLANK,
                                                SubmoduleQuestionType.SHORT_ANSWER,
                                                SubmoduleQuestionType.PRACTICAL -> {
                                                    OutlinedTextField(
                                                        value = quizTextAnswers[q.id].orEmpty(),
                                                        onValueChange = { quizTextAnswers[q.id] = it },
                                                        label = {
                                                            Text(
                                                                when (qType) {
                                                                    SubmoduleQuestionType.FILL_IN_BLANK -> "Fill in the missing term"
                                                                    SubmoduleQuestionType.SHORT_ANSWER -> "Write your short answer"
                                                                    else -> "Describe your practical implementation"
                                                                }
                                                            )
                                                        },
                                                        minLines = if (qType == SubmoduleQuestionType.FILL_IN_BLANK) 1 else 2,
                                                        modifier = Modifier.fillMaxWidth()
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = {
                                            viewModel.modular.submitSubmoduleAssessment(
                                                course = course,
                                                module = module,
                                                submodule = submodule,
                                                assessment = assessment,
                                                questions = questions,
                                                selectedOptions = selectedQuizOptions.toMap(),
                                                textAnswers = quizTextAnswers.toMap()
                                            )
                                            showReviewResults = true
                                        },
                                        enabled = attempts.size < assessment.maxAttempts,
                                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("submit_submodule_quiz_btn")
                                    ) {
                                        Text(
                                            if (attempts.size >= assessment.maxAttempts) "Max Attempts Reached"
                                            else "Submit Knowledge Check"
                                        )
                                    }
                                    if (showReviewResults && attempts.size < assessment.maxAttempts) {
                                        OutlinedButton(
                                            onClick = {
                                                selectedQuizOptions.clear()
                                                quizTextAnswers.clear()
                                                showReviewResults = false
                                            },
                                            modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("retake_submodule_quiz_btn")
                                        ) {
                                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Retake")
                                        }
                                    }
                                }

                                val result = latestGraded
                                if (showReviewResults && result != null) {
                                    Surface(
                                        color = (if (result.passed) EmeraldVerified else AcademicGold).copy(alpha = 0.12f),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth().testTag("submodule_quiz_result_card")
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text(
                                                text = if (result.passed) "PASSED • Score: ${result.scorePercent}%" else "Score: ${result.scorePercent}% (Pass Mark: ${assessment.passMarkPercent}%)",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = if (result.passed) EmeraldVerified else CrimsonAlert
                                            )
                                            result.outcomes.forEach { out ->
                                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    Text(
                                                        text = "${if (out.correct) "✓" else "✕"} ${out.prompt}",
                                                        style = MaterialTheme.typography.labelLarge
                                                    )
                                                    Text(
                                                        text = "Your answer: ${out.userAnswer} • Expected: ${out.correctAnswer}",
                                                        style = MaterialTheme.typography.bodySmall
                                                    )
                                                    Text(
                                                        text = "Explanation: ${out.explanation}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                if (attempts.isNotEmpty()) {
                                    Text("Assessment History (${attempts.size})", style = MaterialTheme.typography.titleSmall)
                                    attempts.take(5).forEach { att ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("Attempt #${att.attemptNumber}", style = MaterialTheme.typography.bodySmall)
                                            Text(
                                                text = "${att.scorePercent}% • ${if (att.passed) "PASSED" else "RETRY"}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (att.passed) EmeraldVerified else AcademicGold
                                            )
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
}

private fun openOrShareLearningMaterial(
    context: Context,
    material: LearningMaterial,
    shareMode: Boolean
) {
    val file = resolveMaterialFileOrExportTxt(context, material) ?: run {
        Toast.makeText(context, "Study material notes are empty.", Toast.LENGTH_SHORT).show()
        return
    }
    val uri = runCatching {
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }.getOrNull() ?: return

    val mime = if (file.extension.equals("txt", ignoreCase = true)) "text/plain" else material.mimeType.ifBlank { "*/*" }
    val intent = if (shareMode) {
        Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, material.fileName)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    } else {
        Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mime)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
    try {
        context.startActivity(Intent.createChooser(intent, if (shareMode) "Share Study Material" else "Open Study Material"))
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, "No installed viewer app found for ${material.fileFormat}. Notes remain readable inline.", Toast.LENGTH_LONG).show()
    }
}

private fun exportStudyNotesTxt(context: Context, submodule: CourseSubmodule) {
    val outDir = File(context.cacheDir, "shared_notes").apply { mkdirs() }
    val safeName = submodule.title.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(40)
    val file = File(outDir, "${safeName}_notes.txt")
    val body = buildString {
        appendLine(submodule.title)
        appendLine("=".repeat(submodule.title.length.coerceAtMost(50)))
        appendLine()
        if (submodule.description.isNotBlank()) {
            appendLine(submodule.description)
            appendLine()
        }
        if (submodule.learningObjectives.isNotEmpty()) {
            appendLine("Learning Objectives:")
            submodule.learningObjectives.forEach { appendLine("- $it") }
            appendLine()
        }
        appendLine(submodule.studyNotesMarkdown)
        if (submodule.keyLearningPoints.isNotEmpty()) {
            appendLine()
            appendLine("Key Learning Points:")
            submodule.keyLearningPoints.forEach { appendLine("* $it") }
        }
    }
    file.writeText(body)
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, "${submodule.title} Notes")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    try {
        context.startActivity(Intent.createChooser(sendIntent, "Save or Share Study Notes"))
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, "Saved notes to cache.", Toast.LENGTH_SHORT).show()
    }
}

private fun resolveMaterialFileOrExportTxt(context: Context, material: LearningMaterial): File? {
    val existing = material.localFilePath.takeIf { it.isNotBlank() }?.let { File(it) }
    if (existing != null && existing.exists()) return existing
    val text = material.extractedText.ifBlank { material.extractedSummary }
    if (text.isBlank()) return null
    val outDir = File(context.cacheDir, "shared_notes").apply { mkdirs() }
    val safe = material.fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "study_notes.txt" }
    val txtFile = File(outDir, "${safe.substringBeforeLast('.')}.txt")
    txtFile.writeText(text)
    return txtFile
}

private fun openOrShareGeneratedVideo(context: Context, video: com.example.data.model.GeneratedVideo) {
    val localFile = video.localMp4Path.takeIf { it.isNotBlank() }?.let { File(it) }
    val intent = if (localFile != null && localFile.exists()) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", localFile)
        Intent(Intent.ACTION_SEND).apply {
            type = "video/mp4"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, video.title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    } else if (video.remoteVideoUrl.startsWith("https://")) {
        Intent(Intent.ACTION_VIEW, Uri.parse(video.remoteVideoUrl))
    } else {
        Toast.makeText(context, "Lesson video file is not available locally yet.", Toast.LENGTH_SHORT).show()
        return
    }
    try {
        context.startActivity(Intent.createChooser(intent, "Save or Share Lesson Video"))
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, "No compatible video/share app installed on device.", Toast.LENGTH_SHORT).show()
    }
}
