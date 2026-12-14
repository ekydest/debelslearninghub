package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.Publish
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.ModularJsonCodec
import com.example.data.model.AssessmentQuestion
import com.example.data.model.Course
import com.example.data.model.CourseModule
import com.example.data.model.CourseStatus
import com.example.data.model.CourseSubmodule
import com.example.data.model.LessonAssessment
import com.example.data.model.LessonScript
import com.example.data.model.VideoJobStatus
import com.example.data.model.VideoReviewStatus
import com.example.data.model.VoicePreferences
import com.example.data.seed.ModularCurriculumMapper
import com.example.media.BackendVideoRelayConfig
import com.example.ui.components.StatusBadge
import com.example.ui.theme.AcademicGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.SubtlePurple
import com.example.ui.viewmodel.AcademyDashboardState
import com.example.ui.viewmodel.ModularCourseController
import java.io.File
import java.util.Locale

private val SUPPORTED_DOCUMENT_MIME_TYPES = arrayOf(
    "application/pdf",
    "application/msword",
    "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
    "application/vnd.ms-powerpoint",
    "application/vnd.openxmlformats-officedocument.presentationml.presentation",
    "text/plain",
    "image/*"
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ModularCourseStudioScreen(
    state: AcademyDashboardState,
    modular: ModularCourseController
) {
    val context = LocalContext.current
    val courses = state.courses
    var selectedCourseId by remember(courses) {
        mutableStateOf(
            courses.firstOrNull { it.id == "course_embedded_arduino" }?.id
                ?: courses.firstOrNull()?.id.orEmpty()
        )
    }
    var courseMenuOpen by remember { mutableStateOf(false) }

    val selectedCourse = remember(courses, selectedCourseId) {
        val raw = courses.firstOrNull { it.id == selectedCourseId } ?: courses.firstOrNull()
        raw?.let { ModularCurriculumMapper.enrichCourse(it) }
    }

    val customLessons = remember(selectedCourse?.id, state.customLessonsByCourse) {
        selectedCourse?.let { state.customLessonsByCourse[it.id].orEmpty() }.orEmpty()
    }

    val modules = remember(selectedCourse, state.modularState, customLessons) {
        if (selectedCourse == null) emptyList()
        else modular.resolveModules(selectedCourse, customLessons)
    }
    val allSubmodules = remember(selectedCourse, state.modularState, customLessons) {
        if (selectedCourse == null) emptyList()
        else modular.resolveSubmodules(selectedCourse, customLessons)
    }

    var selectedModuleId by remember(selectedCourse?.id, modules) {
        mutableStateOf(
            modules.firstOrNull { it.id == "mod_emb_3" }?.id
                ?: modules.firstOrNull()?.id.orEmpty()
        )
    }
    val selectedModule = remember(modules, selectedModuleId) {
        modules.firstOrNull { it.id == selectedModuleId } ?: modules.firstOrNull()
    }

    val moduleSubmodules = remember(allSubmodules, selectedModule?.id) {
        if (selectedModule == null) emptyList()
        else allSubmodules.filter { it.moduleId == selectedModule.id }.sortedBy { it.sortOrder }
    }

    var selectedSubmoduleId by remember(selectedModule?.id, moduleSubmodules) {
        mutableStateOf(moduleSubmodules.firstOrNull()?.id.orEmpty())
    }
    val selectedSubmodule = remember(moduleSubmodules, selectedSubmoduleId) {
        moduleSubmodules.firstOrNull { it.id == selectedSubmoduleId } ?: moduleSubmodules.firstOrNull()
    }

    // Voice & Narration Preferences for AI Video Studio
    var voiceGender by remember { mutableStateOf("FEMALE") }
    var accentCode by remember { mutableStateOf("en-NG") }
    var voiceName by remember { mutableStateOf("Classroom Instructor") }
    var speakingRate by remember { mutableFloatStateOf(1.0f) }
    var pronunciationHints by remember { mutableStateOf("GPIO=G P I O; PWM=P W M; Arduino=Ar-dwee-no") }
    var autoPublishVideo by remember { mutableStateOf(false) }

    val currentVoicePrefs = remember(
        voiceGender,
        accentCode,
        voiceName,
        speakingRate,
        pronunciationHints,
        autoPublishVideo
    ) {
        VoicePreferences(
            voiceGender = voiceGender,
            accentCode = accentCode,
            voiceName = voiceName,
            speakingRate = speakingRate.toDouble(),
            pronunciationHints = pronunciationHints,
            autoPublish = autoPublishVideo
        )
    }

    // Dialog states
    var showEditCourseDialog by remember { mutableStateOf(false) }
    var editingModule by remember { mutableStateOf<Pair<Boolean, CourseModule?>>(false to null) }
    var deletingModule by remember { mutableStateOf<CourseModule?>(null) }
    var editingSubmodule by remember { mutableStateOf<Pair<Boolean, CourseSubmodule?>>(false to null) }
    var deletingSubmodule by remember { mutableStateOf<CourseSubmodule?>(null) }
    var editingScript by remember { mutableStateOf<LessonScript?>(null) }
    var editingQuestion by remember { mutableStateOf<Pair<Boolean, AssessmentQuestion?>>(false to null) }

    // Assessment configuration inputs
    var passMarkText by remember(selectedSubmodule?.id) {
        val current = selectedSubmodule?.let { state.modularState.assessmentsBySubmodule[it.id]?.passMarkPercent } ?: 70L
        mutableStateOf(current.toString())
    }
    var maxAttemptsText by remember(selectedSubmodule?.id) {
        val current = selectedSubmodule?.let { state.modularState.assessmentsBySubmodule[it.id]?.maxAttempts } ?: 5L
        mutableStateOf(current.toString())
    }

    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null && selectedCourse != null && selectedModule != null && selectedSubmodule != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            modular.importMaterialAndAutoGenerateVideo(
                uri = uri,
                course = selectedCourse,
                module = selectedModule,
                submodule = selectedSubmodule,
                voicePrefs = currentVoicePrefs
            )
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize().testTag("modular_course_studio_screen")
    ) {
        // Header + Live Async AI Progress Banner
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Modular Course & AI Video Studio", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Manage Course -> Module -> Submodule hierarchy, upload lesson notes (PDF, DOCX, PPTX, TXT, Images), synthesize narrated educational videos, and build grounded 5-type assessments.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                val statusMsg = state.activeAiGenerationMessage
                if (state.isExtractingDocument || !statusMsg.isNullOrBlank()) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = DeepNavy),
                        modifier = Modifier.fillMaxWidth().testTag("ai_studio_live_progress_card")
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Default.AutoAwesome,
                                    contentDescription = "AI synthesis active",
                                    tint = AcademicGold
                                )
                                Text(
                                    text = statusMsg ?: "Processing uploaded notes...",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White
                                )
                            }
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )
                        }
                    }
                }
            }
        }

        // Level 1: Course Selector & Metadata
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusBadge("LEVEL 1 • COURSE", ElectricBlue)
                        if (selectedCourse != null) {
                            OutlinedButton(
                                onClick = { showEditCourseDialog = true },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("studio_edit_course_btn")
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit course details", modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Edit Course")
                            }
                        }
                    }

                    ExposedDropdownMenuBox(
                        expanded = courseMenuOpen,
                        onExpandedChange = { courseMenuOpen = it }
                    ) {
                        OutlinedTextField(
                            value = selectedCourse?.let { "${it.courseCode}: ${it.title}" } ?: "Select a course",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Active Course") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = courseMenuOpen) },
                            modifier = Modifier
                                .menuAnchor()
                                .fillMaxWidth()
                                .testTag("studio_course_dropdown")
                        )
                        ExposedDropdownMenu(
                            expanded = courseMenuOpen,
                            onDismissRequest = { courseMenuOpen = false }
                        ) {
                            courses.forEach { crs ->
                                val enriched = ModularCurriculumMapper.enrichCourse(crs)
                                DropdownMenuItem(
                                    text = { Text("${enriched.courseCode}: ${enriched.title}") },
                                    onClick = {
                                        selectedCourseId = crs.id
                                        courseMenuOpen = false
                                    }
                                )
                            }
                        }
                    }

                    if (selectedCourse != null) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            StatusBadge(
                                text = selectedCourse.status.ifBlank { CourseStatus.PUBLISHED.name },
                                color = when (selectedCourse.status) {
                                    CourseStatus.PUBLISHED.name -> EmeraldVerified
                                    CourseStatus.ARCHIVED.name -> CrimsonAlert
                                    else -> AcademicGold
                                }
                            )
                            StatusBadge(selectedCourse.level, SubtlePurple)
                            StatusBadge("${selectedCourse.durationHours}h • ${selectedCourse.category}", ElectricBlue)
                        }
                        Text(
                            text = selectedCourse.summary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (selectedCourse.learningObjectives.isNotEmpty()) {
                            Text(
                                text = "Objectives (${selectedCourse.learningObjectives.size}): ${selectedCourse.learningObjectives.take(2).joinToString(" • ")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Level 2: Modules Management
        if (selectedCourse != null) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                StatusBadge("LEVEL 2 • MODULES (${modules.size})", SubtlePurple)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("Tap a module to manage its submodules & rules", style = MaterialTheme.typography.bodySmall)
                            }
                            Button(
                                onClick = { editingModule = true to null },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("studio_add_module_btn")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Add module", modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Add Module")
                            }
                        }

                        if (modules.isEmpty()) {
                            Text("No modules created yet. Tap Add Module to start.", style = MaterialTheme.typography.bodySmall)
                        } else {
                            modules.forEachIndexed { idx, mod ->
                                val isSelected = mod.id == selectedModule?.id
                                val subCount = allSubmodules.count { it.moduleId == mod.id }
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isSelected) ElectricBlue.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                    border = if (isSelected) BorderStroke(1.5.dp, ElectricBlue) else null,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { selectedModuleId = mod.id }
                                        .testTag("studio_module_card_${mod.id}")
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "${idx + 1}. ${mod.title}",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                Text(
                                                    text = "$subCount submodule(s) • ${mod.completionRuleSummary}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Switch(
                                                checked = mod.published,
                                                onCheckedChange = { checked ->
                                                    modular.toggleModulePublished(mod, checked)
                                                },
                                                modifier = Modifier.testTag("toggle_module_pub_${mod.id}")
                                            )
                                        }
                                        if (mod.description.isNotBlank()) {
                                            Text(
                                                text = mod.description,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.End,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            IconButton(
                                                onClick = {
                                                    if (idx > 0) {
                                                        val reordered = modules.map { it.id }.toMutableList()
                                                        val tmp = reordered[idx - 1]
                                                        reordered[idx - 1] = reordered[idx]
                                                        reordered[idx] = tmp
                                                        modular.reorderModules(selectedCourse.id, reordered)
                                                    }
                                                },
                                                enabled = idx > 0,
                                                modifier = Modifier.testTag("move_module_up_${mod.id}")
                                            ) {
                                                Icon(Icons.Default.ArrowUpward, contentDescription = "Move module up")
                                            }
                                            IconButton(
                                                onClick = {
                                                    if (idx + 1 < modules.size) {
                                                        val reordered = modules.map { it.id }.toMutableList()
                                                        val tmp = reordered[idx + 1]
                                                        reordered[idx + 1] = reordered[idx]
                                                        reordered[idx] = tmp
                                                        modular.reorderModules(selectedCourse.id, reordered)
                                                    }
                                                },
                                                enabled = idx + 1 < modules.size,
                                                modifier = Modifier.testTag("move_module_down_${mod.id}")
                                            ) {
                                                Icon(Icons.Default.ArrowDownward, contentDescription = "Move module down")
                                            }
                                            IconButton(
                                                onClick = { editingModule = true to mod },
                                                modifier = Modifier.testTag("edit_module_${mod.id}")
                                            ) {
                                                Icon(Icons.Default.Edit, contentDescription = "Edit module")
                                            }
                                            IconButton(
                                                onClick = { deletingModule = mod },
                                                modifier = Modifier.testTag("delete_module_${mod.id}")
                                            ) {
                                                Icon(Icons.Default.Delete, contentDescription = "Delete module", tint = CrimsonAlert)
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

        // Level 3: Submodules List (for selected module)
        if (selectedCourse != null && selectedModule != null) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                StatusBadge("LEVEL 3 • SUBMODULES (${moduleSubmodules.size})", ElectricBlue)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = selectedModule.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Button(
                                onClick = { editingSubmodule = true to null },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("studio_add_submodule_btn")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Add submodule", modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Add Submodule")
                            }
                        }

                        if (moduleSubmodules.isEmpty()) {
                            Text("No submodules inside this module yet.", style = MaterialTheme.typography.bodySmall)
                        } else {
                            moduleSubmodules.forEach { sub ->
                                val isSelected = sub.id == selectedSubmodule?.id
                                val vidStatus = state.modularState.videosBySubmodule[sub.id]?.reviewStatus
                                    ?: sub.videoReviewStatus
                                val badgeColor = when (vidStatus) {
                                    VideoReviewStatus.PUBLISHED.name -> EmeraldVerified
                                    VideoReviewStatus.APPROVED.name -> ElectricBlue
                                    VideoReviewStatus.DRAFT.name -> AcademicGold
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isSelected) SubtlePurple.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                    border = if (isSelected) BorderStroke(1.5.dp, SubtlePurple) else null,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { selectedSubmoduleId = sub.id }
                                        .testTag("studio_submodule_card_${sub.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(sub.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                StatusBadge("${sub.estimatedMinutes} min", ElectricBlue)
                                                StatusBadge("Video: $vidStatus", badgeColor)
                                            }
                                        }
                                        Switch(
                                            checked = sub.published,
                                            onCheckedChange = { modular.toggleSubmodulePublished(sub, it) },
                                            modifier = Modifier.testTag("toggle_sub_pub_${sub.id}")
                                        )
                                        IconButton(
                                            onClick = { editingSubmodule = true to sub },
                                            modifier = Modifier.testTag("edit_sub_${sub.id}")
                                        ) {
                                            Icon(Icons.Default.Edit, contentDescription = "Edit submodule")
                                        }
                                        IconButton(
                                            onClick = { deletingSubmodule = sub },
                                            modifier = Modifier.testTag("delete_sub_${sub.id}")
                                        ) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete submodule", tint = CrimsonAlert)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // AI Notes Upload + Voice & Video Production Studio Card
        if (selectedCourse != null && selectedModule != null && selectedSubmodule != null) {
            val materials = state.modularState.materialsBySubmodule[selectedSubmodule.id].orEmpty()
            val script = state.modularState.scriptsBySubmodule[selectedSubmodule.id]
            val video = state.modularState.videosBySubmodule[selectedSubmodule.id]
            val job = state.modularState.jobsBySubmodule[selectedSubmodule.id]

            item {
                val slides = remember(script?.id, script?.slidesJson) {
                    script?.let { ModularJsonCodec.decodeSlides(it.slidesJson) }.orEmpty()
                }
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
                                Icon(Icons.Default.MovieCreation, contentDescription = null, tint = ElectricBlue)
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text("AI Video Lesson Studio", style = MaterialTheme.typography.titleLarge)
                                    Text(
                                        text = selectedSubmodule.title,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            StatusBadge(
                                text = video?.reviewStatus ?: VideoReviewStatus.NONE.name,
                                color = when (video?.reviewStatus) {
                                    VideoReviewStatus.PUBLISHED.name -> EmeraldVerified
                                    VideoReviewStatus.APPROVED.name -> ElectricBlue
                                    VideoReviewStatus.DRAFT.name -> AcademicGold
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }

                        // Step 1: Upload Notes (Triggers automatic AI video pipeline)
                        Button(
                            onClick = { documentPickerLauncher.launch(SUPPORTED_DOCUMENT_MIME_TYPES) },
                            enabled = !state.isExtractingDocument,
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 50.dp)
                                .testTag("studio_upload_notes_btn")
                        ) {
                            Icon(Icons.Default.UploadFile, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Upload Notes (PDF, DOC, DOCX, PPTX, TXT, Image) & Auto-Generate AI Video")
                        }

                        // Uploaded Materials list
                        if (materials.isNotEmpty()) {
                            Text("Uploaded Learning Materials (${materials.size})", style = MaterialTheme.typography.titleSmall)
                            materials.forEach { mat ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                                Icon(Icons.Default.Description, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(mat.fileName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                            StatusBadge("${mat.fileFormat} • ${(mat.fileSizeBytes / 1024L).coerceAtLeast(1L)} KB", SubtlePurple)
                                        }
                                        if (mat.extractedSummary.isNotBlank()) {
                                            Text(
                                                text = mat.extractedSummary,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        HorizontalDivider()

                        // Step 2: AI Voice Narration Controls
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.RecordVoiceOver, contentDescription = null, tint = SubtlePurple, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("AI Classroom Voice & Production Settings", style = MaterialTheme.typography.titleSmall)
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("FEMALE" to "Female Instructor", "MALE" to "Male Instructor").forEach { (g, label) ->
                                FilterChip(
                                    selected = voiceGender == g,
                                    onClick = { voiceGender = g },
                                    label = { Text(label) }
                                )
                            }
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                "en-NG" to "Nigerian (en-NG)",
                                "en-US" to "US (en-US)",
                                "en-GB" to "UK (en-GB)"
                            ).forEach { (code, label) ->
                                FilterChip(
                                    selected = accentCode == code,
                                    onClick = { accentCode = code },
                                    label = { Text(label) }
                                )
                            }
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("Classroom Instructor", "Technical Mentor", "Studio Lecturer").forEach { preset ->
                                FilterChip(
                                    selected = voiceName == preset,
                                    onClick = { voiceName = preset },
                                    label = { Text(preset) }
                                )
                            }
                        }
                        Text(
                            text = "Speaking Speed: ${String.format(Locale.US, "%.2fx", speakingRate)}",
                            style = MaterialTheme.typography.labelMedium
                        )
                        Slider(
                            value = speakingRate,
                            onValueChange = { speakingRate = it },
                            valueRange = 0.75f..1.5f
                        )
                        OutlinedTextField(
                            value = pronunciationHints,
                            onValueChange = { pronunciationHints = it },
                            label = { Text("Technical Term Pronunciation Rules (term=spoken; ...)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Auto-publish generated video to students", style = MaterialTheme.typography.bodySmall)
                            Switch(checked = autoPublishVideo, onCheckedChange = { autoPublishVideo = it })
                        }

                        // Optional Backend Relay Status Notice
                        val relayContext = LocalContext.current
                        val relayConfigured = remember(relayContext) {
                            BackendVideoRelayConfig.isRelayConfigured(relayContext)
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.CloudDone, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(18.dp))
                                Text(
                                    text = if (relayConfigured) {
                                        "Authenticated backend video relay configured; external provider & media storage active."
                                    } else {
                                        "Pipeline: Firebase AI Logic (script/summaries/quizzes) + On-Device Voice & H.264 MP4 Renderer fallback active."
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // Instructor AI Note Summarization Quick Card
                        val studioSummaries by modular.aiSummariesBySubmodule.collectAsStateWithLifecycle()
                        val studioSummaryLoading by modular.aiSummaryLoading.collectAsStateWithLifecycle()
                        val studioSummaryError by modular.aiSummaryError.collectAsStateWithLifecycle()
                        val currentSummary = studioSummaries[selectedSubmodule.id]

                        OutlinedButton(
                            onClick = {
                                modular.summarizeSubmoduleNotes(
                                    course = selectedCourse,
                                    module = selectedModule,
                                    submodule = selectedSubmodule
                                )
                            },
                            enabled = !studioSummaryLoading,
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("studio_summarize_notes_btn")
                        ) {
                            Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (studioSummaryLoading) "Summarizing Notes with Firebase AI..." else "AI Summarize Current Submodule Notes")
                        }

                        if (!studioSummaryError.isNullOrBlank()) {
                            Surface(
                                color = CrimsonAlert.copy(alpha = 0.1f),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = studioSummaryError!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CrimsonAlert,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                        if (currentSummary != null) {
                            Surface(
                                color = ElectricBlue.copy(alpha = 0.08f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth().testTag("studio_ai_summary_card")
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("AI Curriculum Summary", style = MaterialTheme.typography.labelLarge, color = ElectricBlue)
                                    Text(currentSummary.summary, style = MaterialTheme.typography.bodySmall)
                                    if (currentSummary.keyConcepts.isNotEmpty()) {
                                        currentSummary.keyConcepts.take(4).forEach { concept ->
                                            Text("• $concept", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }

                        // Trigger / Retry Job Row
                        OutlinedButton(
                            onClick = {
                                val resolvedStatus = job?.let { VideoJobStatus.fromRaw(it.status) }
                                modular.triggerOrRetryVideoGeneration(
                                    course = selectedCourse,
                                    module = selectedModule,
                                    submodule = selectedSubmodule,
                                    voicePrefs = currentVoicePrefs,
                                    previousRetryCount = if (resolvedStatus == VideoJobStatus.FAILED) (job.retryCount + 1L) else 0L
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("studio_generate_video_btn")
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (video == null) "Generate AI Video from Current Notes" else "Regenerate AI Video with Voice Settings")
                        }

                        if (job != null) {
                            val parsedStatus = VideoJobStatus.fromRaw(job.status)
                            val jobFailed = parsedStatus == VideoJobStatus.FAILED
                            val jobCompleted = parsedStatus == VideoJobStatus.COMPLETED
                            val jobColor = when {
                                jobFailed -> CrimsonAlert
                                jobCompleted -> EmeraldVerified
                                else -> ElectricBlue
                            }
                            val hasSavedScriptForResume = script != null &&
                                job.scriptId.isNotBlank() &&
                                job.scriptId == script.id &&
                                job.failedStage in listOf(
                                    VideoJobStatus.GENERATING_NARRATION.name,
                                    VideoJobStatus.RENDERING_VIDEO.name
                                )
                            Surface(
                                color = jobColor.copy(alpha = 0.1f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth().testTag("studio_job_status_card")
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("${parsedStatus.displayLabel} (${job.progressPercent}%)", style = MaterialTheme.typography.titleSmall, color = jobColor)
                                        Text("Retries: ${job.retryCount}", style = MaterialTheme.typography.labelSmall)
                                    }
                                    Text(job.stageLabel, style = MaterialTheme.typography.bodySmall)
                                    if (jobFailed) {
                                        if (job.errorMessage.isNotBlank()) {
                                            Text(job.errorMessage, style = MaterialTheme.typography.bodySmall, color = CrimsonAlert)
                                        }
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            OutlinedButton(
                                                onClick = {
                                                    modular.triggerOrRetryVideoGeneration(
                                                        course = selectedCourse,
                                                        module = selectedModule,
                                                        submodule = selectedSubmodule,
                                                        voicePrefs = currentVoicePrefs,
                                                        previousRetryCount = job.retryCount + 1L,
                                                        forceRegenerateScript = false
                                                    )
                                                },
                                                modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("studio_retry_job_btn")
                                            ) {
                                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(if (hasSavedScriptForResume) "Resume Failed Job (Keep Script)" else "Retry Video Job")
                                            }
                                            if (hasSavedScriptForResume) {
                                                TextButton(
                                                    onClick = {
                                                        modular.triggerOrRetryVideoGeneration(
                                                            course = selectedCourse,
                                                            module = selectedModule,
                                                            submodule = selectedSubmodule,
                                                            voicePrefs = currentVoicePrefs,
                                                            previousRetryCount = job.retryCount + 1L,
                                                            forceRegenerateScript = true
                                                        )
                                                    },
                                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("studio_regenerate_full_btn")
                                                ) {
                                                    Text("Regenerate Full Script")
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Video Preview & Instructor Approval / Publish Workflow
                        if (video != null) {
                            HorizontalDivider()
                            Text("Preview & Publish AI Teaching Video", style = MaterialTheme.typography.titleSmall)
                            val videoUriString = remember(video.localMp4Path, video.remoteVideoUrl) {
                                val localFile = video.localMp4Path.takeIf { it.isNotBlank() }?.let { File(it) }
                                when {
                                    localFile != null && localFile.exists() -> Uri.fromFile(localFile).toString()
                                    video.remoteVideoUrl.isNotBlank() -> video.remoteVideoUrl
                                    else -> ""
                                }
                            }
                            if (videoUriString.isNotBlank()) {
                                var previewError by remember(video.id) { mutableStateOf<String?>(null) }
                                Surface(
                                    color = Color.Black,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column {
                                        Box(modifier = Modifier.fillMaxWidth().height(210.dp)) {
                                            AndroidView(
                                                factory = { ctx ->
                                                    VideoView(ctx).apply {
                                                        val controller = MediaController(ctx)
                                                        controller.setAnchorView(this)
                                                        setMediaController(controller)
                                                        setOnErrorListener { _, _, _ ->
                                                            previewError = "Unable to decode MP4 preview in emulator; slide deck & script remain editable."
                                                            true
                                                        }
                                                        tag = videoUriString
                                                        setVideoURI(Uri.parse(videoUriString))
                                                    }
                                                },
                                                update = { view ->
                                                    if (view.tag != videoUriString) {
                                                        view.tag = videoUriString
                                                        view.setVideoURI(Uri.parse(videoUriString))
                                                    }
                                                },
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                        if (!previewError.isNullOrBlank()) {
                                            Text(
                                                text = previewError!!,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = AcademicGold,
                                                modifier = Modifier.padding(8.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${video.durationSeconds}s • ${video.slideCount} slides • ${video.accentCode} (${video.voiceGender})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (!video.hasAudioTrack && video.audioNotice.isNotBlank()) {
                                    StatusBadge("Visual Track", AcademicGold)
                                }
                            }

                            if (slides.isNotEmpty()) {
                                Text("Generated Educational Slides (${slides.size})", style = MaterialTheme.typography.labelLarge)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(slides, key = { it.slideIndex }) { sl ->
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = DeepNavy,
                                            modifier = Modifier.width(210.dp)
                                        ) {
                                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                StatusBadge("${sl.slideIndex}. ${sl.slideType}", ElectricBlue)
                                                Text(
                                                    text = sl.title,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = Color.White,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = sl.bulletPoints.firstOrNull() ?: sl.captionText,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = Color(0xFFCBD5E1),
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (script != null) {
                                    OutlinedButton(
                                        onClick = { editingScript = script },
                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("studio_edit_script_btn")
                                    ) {
                                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Edit Script & Slides")
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        modular.updateVideoReviewStatus(
                                            courseId = selectedCourse.id,
                                            submoduleId = selectedSubmodule.id,
                                            status = VideoReviewStatus.APPROVED
                                        )
                                    },
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("studio_approve_video_btn")
                                ) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Approve")
                                }
                                Button(
                                    onClick = {
                                        modular.updateVideoReviewStatus(
                                            courseId = selectedCourse.id,
                                            submoduleId = selectedSubmodule.id,
                                            status = VideoReviewStatus.PUBLISHED
                                        )
                                    },
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("studio_publish_video_btn")
                                ) {
                                    Icon(Icons.Default.Publish, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Publish Video")
                                }
                                if (video.published) {
                                    TextButton(
                                        onClick = {
                                            modular.updateVideoReviewStatus(
                                                courseId = selectedCourse.id,
                                                submoduleId = selectedSubmodule.id,
                                                status = VideoReviewStatus.DRAFT
                                            )
                                        }
                                    ) {
                                        Text("Set Draft")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // AI Grounded 5-Type Assessment Builder Card
            item {
                val assessment = state.modularState.assessmentsBySubmodule[selectedSubmodule.id]
                val assessmentQuestions = remember(assessment?.id, state.modularState.questionsByAssessment) {
                    if (assessment == null) emptyList()
                    else state.modularState.questionsByAssessment[assessment.id].orEmpty().sortedBy { it.sortOrder }
                }

                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Quiz, contentDescription = null, tint = EmeraldVerified)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Submodule Knowledge Assessment (${assessmentQuestions.size} Qs)",
                                style = MaterialTheme.typography.titleLarge
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = passMarkText,
                                onValueChange = { passMarkText = it.filter { ch -> ch.isDigit() } },
                                label = { Text("Pass Mark %") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = maxAttemptsText,
                                onValueChange = { maxAttemptsText = it.filter { ch -> ch.isDigit() } },
                                label = { Text("Max Attempts") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    modular.generateAiAssessmentForSubmodule(
                                        course = selectedCourse,
                                        module = selectedModule,
                                        submodule = selectedSubmodule,
                                        passMarkPercent = passMarkText.toLongOrNull()?.coerceIn(1L, 100L) ?: 70L,
                                        maxAttempts = maxAttemptsText.toLongOrNull()?.coerceIn(1L, 50L) ?: 5L
                                    )
                                },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("studio_gen_ai_assessment_btn")
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Generate AI Assessment from Notes")
                            }
                            OutlinedButton(
                                onClick = { editingQuestion = true to null },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("studio_add_question_btn")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Add Question")
                            }
                        }

                        if (assessmentQuestions.isEmpty()) {
                            Text(
                                text = "No assessment questions yet. Generate an AI 5-type quiz from uploaded notes or add questions manually.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            assessmentQuestions.forEachIndexed { qIdx, q ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            StatusBadge("Q${qIdx + 1} • ${q.questionType} • ${q.points} pts", ElectricBlue)
                                            Text(q.prompt, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                            if (q.explanation.isNotBlank()) {
                                                Text(
                                                    text = "Explanation: ${q.explanation}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        IconButton(
                                            onClick = { editingQuestion = true to q },
                                            modifier = Modifier.testTag("edit_sub_q_${q.id}")
                                        ) {
                                            Icon(Icons.Default.Edit, contentDescription = "Edit question")
                                        }
                                        IconButton(
                                            onClick = {
                                                assessment?.let { asmt ->
                                                    modular.deleteSubmoduleQuestion(asmt.id, q.id)
                                                }
                                            },
                                            modifier = Modifier.testTag("delete_sub_q_${q.id}")
                                        ) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete question", tint = CrimsonAlert)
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

    // Dialogs
    if (showEditCourseDialog && selectedCourse != null) {
        EditCourseMetadataDialog(
            course = selectedCourse,
            onDismiss = { showEditCourseDialog = false },
            onSave = { updated ->
                modular.updateCourseMetadata(updated)
                showEditCourseDialog = false
            }
        )
    }

    if (editingModule.first && selectedCourse != null) {
        val target = editingModule.second
        val subsForMod = target?.let { m -> allSubmodules.filter { it.moduleId == m.id } }.orEmpty()
        EditModuleDialog(
            existing = target,
            moduleSubmodules = subsForMod,
            onDismiss = { editingModule = false to null },
            onSave = { title, desc, objCsv, pub, reqAll, reqIds, reqAsmt, minScore ->
                modular.saveCourseModule(
                    courseId = selectedCourse.id,
                    existingModuleId = target?.id,
                    title = title,
                    description = desc,
                    objectivesCsv = objCsv,
                    published = pub,
                    requireAllSubmodules = reqAll,
                    requiredSubmoduleIds = reqIds,
                    requireAssessmentPass = reqAsmt,
                    minAssessmentScore = minScore,
                    customLessons = customLessons,
                    course = selectedCourse
                )
                editingModule = false to null
            }
        )
    }

    deletingModule?.let { mod ->
        ConfirmDeleteDialog(
            title = "Delete Module?",
            message = "Delete '${mod.title}' and its submodules from this course? Students who already completed requirements keep their XP.",
            onConfirm = {
                modular.deleteModule(mod.courseId, mod.id)
                deletingModule = null
            },
            onDismiss = { deletingModule = null }
        )
    }

    if (editingSubmodule.first && selectedCourse != null && selectedModule != null) {
        val targetSub = editingSubmodule.second
        EditSubmoduleDialog(
            existing = targetSub,
            onDismiss = { editingSubmodule = false to null },
            onSave = { title, desc, objCsv, mins, notes, code, keyPts, exCsv, pub, reqForMod ->
                modular.saveCourseSubmodule(
                    course = selectedCourse,
                    moduleId = selectedModule.id,
                    existingSubmoduleId = targetSub?.id,
                    title = title,
                    description = desc,
                    objectivesCsv = objCsv,
                    estimatedMinutes = mins,
                    studyNotesMarkdown = notes,
                    codeSnippet = code,
                    keyPointsCsv = keyPts,
                    exercisesCsv = exCsv,
                    published = pub,
                    requiredForModule = reqForMod,
                    customLessons = customLessons
                )
                editingSubmodule = false to null
            }
        )
    }

    deletingSubmodule?.let { sub ->
        ConfirmDeleteDialog(
            title = "Delete Submodule?",
            message = "Remove '${sub.title}' and its generated materials from '${selectedModule?.title ?: "this module"}'?",
            onConfirm = {
                modular.deleteSubmodule(sub.courseId, sub.id)
                deletingSubmodule = null
            },
            onDismiss = { deletingSubmodule = null }
        )
    }

    editingScript?.let { scr ->
        if (selectedCourse != null && selectedModule != null && selectedSubmodule != null) {
            EditAiScriptDialog(
                script = scr,
                onDismiss = { editingScript = null },
                onSave = { updatedNarration, updatedRecap, updatedSlides, regenNow ->
                    modular.saveScriptAndOptionallyRegenerate(
                        course = selectedCourse,
                        module = selectedModule,
                        submodule = selectedSubmodule,
                        script = scr,
                        updatedNarration = updatedNarration,
                        updatedRecap = updatedRecap,
                        updatedSlides = updatedSlides,
                        voicePrefs = currentVoicePrefs,
                        regenerateVideoNow = regenNow
                    )
                    editingScript = null
                }
            )
        }
    }

    if (editingQuestion.first && selectedCourse != null && selectedModule != null && selectedSubmodule != null) {
        val q = editingQuestion.second
        AddSubmoduleQuestionDialog(
            existing = q,
            onDismiss = { editingQuestion = false to null },
            onSave = { prompt, qType, opts, cIdx, ansText, explanation, pts ->
                modular.saveManualAssessmentQuestion(
                    course = selectedCourse,
                    module = selectedModule,
                    submodule = selectedSubmodule,
                    passMarkPercent = passMarkText.toLongOrNull()?.coerceIn(1L, 100L) ?: 70L,
                    maxAttempts = maxAttemptsText.toLongOrNull()?.coerceIn(1L, 50L) ?: 5L,
                    existingQuestionId = q?.id,
                    prompt = prompt,
                    questionType = qType,
                    options = opts,
                    correctOptionIndex = cIdx,
                    correctAnswerText = ansText,
                    explanation = explanation,
                    points = pts
                )
                editingQuestion = false to null
            }
        )
    }
}
