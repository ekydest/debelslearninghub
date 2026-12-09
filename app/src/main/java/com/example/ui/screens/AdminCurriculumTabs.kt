package com.example.ui.screens

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material.icons.filled.VideoLibrary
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.Course
import com.example.data.model.CourseLesson
import com.example.data.model.ExamQuestion
import com.example.data.seed.DefaultCatalog
import com.example.data.seed.DefaultLabCurriculum
import com.example.ui.components.StatusBadge
import com.example.ui.theme.AcademicGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SubtlePurple
import com.example.ui.viewmodel.AcademyDashboardState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

private fun mergedCourseLessonsForAdmin(state: AcademyDashboardState, courseId: String): List<CourseLesson> {
    val defaults = DefaultCatalog.lessonsByCourse[courseId].orEmpty()
    val custom = state.customLessonsByCourse[courseId].orEmpty()
    return (defaults + custom)
        .associateBy { it.id }
        .values
        .sortedBy { it.orderIndex }
}

private suspend fun copyPickedVideoToAppStorage(context: Context, uri: Uri): Pair<String, String>? =
    withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.filesDir, "lesson_videos").apply { mkdirs() }
            val fileName = resolvePickedFileName(context, uri) ?: "lesson_${UUID.randomUUID().toString().take(8)}.mp4"
            val safeName = fileName.replace(Regex("[^A-Za-z0-9._-]"), "_")
            val dest = File(dir, "${System.currentTimeMillis()}_$safeName")
            context.contentResolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: return@runCatching null
            "file://${dest.absolutePath}" to fileName
        }.getOrNull()
    }

private fun resolvePickedFileName(context: Context, uri: Uri): String? {
    return runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) cursor.getString(idx) else null
            } else null
        }
    }.getOrNull()
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminCurriculumLessonsTab(
    state: AcademyDashboardState,
    onSaveLesson: (
        courseId: String,
        existingLessonId: String?,
        sectionTitle: String,
        title: String,
        contentType: String,
        bodyMarkdown: String,
        codeSnippet: String,
        videoUrl: String,
        attachmentName: String,
        durationMinutes: Long
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val courses = state.courses
    var selectedCourseId by remember(courses) { mutableStateOf(courses.firstOrNull()?.id.orEmpty()) }
    val selectedCourse = courses.firstOrNull { it.id == selectedCourseId } ?: courses.firstOrNull()
    val lessons = remember(selectedCourse?.id, state.customLessonsByCourse) {
        selectedCourse?.let { mergedCourseLessonsForAdmin(state, it.id) }.orEmpty()
    }

    var editingLessonId by remember(selectedCourseId) { mutableStateOf<String?>(null) }
    var sectionTitle by remember(selectedCourseId) { mutableStateOf("Module ${(lessons.size + 1)}") }
    var lessonTitle by remember(selectedCourseId) { mutableStateOf("") }
    var contentType by remember(selectedCourseId) { mutableStateOf("VIDEO") }
    var bodyMarkdown by remember(selectedCourseId) { mutableStateOf("") }
    var codeSnippet by remember(selectedCourseId) { mutableStateOf("") }
    var videoUrl by remember(selectedCourseId) { mutableStateOf("") }
    var attachmentName by remember(selectedCourseId) { mutableStateOf("") }
    var durationMinutes by remember(selectedCourseId) { mutableStateOf("20") }
    var pickedVideoLabel by remember(selectedCourseId) { mutableStateOf<String?>(null) }
    var isCopyingVideo by remember { mutableStateOf(false) }

    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isCopyingVideo = true
            scope.launch {
                val copied = copyPickedVideoToAppStorage(context, uri)
                isCopyingVideo = false
                if (copied != null) {
                    videoUrl = copied.first
                    pickedVideoLabel = copied.second
                    if (attachmentName.isBlank()) {
                        attachmentName = copied.second
                    }
                    contentType = "VIDEO"
                }
            }
        }
    }

    fun loadLesson(lesson: CourseLesson?) {
        if (lesson == null) {
            editingLessonId = null
            sectionTitle = "Module ${lessons.size + 1}"
            lessonTitle = ""
            contentType = "VIDEO"
            bodyMarkdown = ""
            codeSnippet = ""
            videoUrl = ""
            attachmentName = ""
            durationMinutes = "20"
            pickedVideoLabel = null
        } else {
            editingLessonId = lesson.id
            sectionTitle = lesson.sectionTitle
            lessonTitle = lesson.title
            contentType = lesson.contentType
            bodyMarkdown = lesson.bodyMarkdown
            codeSnippet = lesson.codeSnippet
            videoUrl = lesson.videoUrl
            attachmentName = lesson.attachmentName
            durationMinutes = lesson.durationMinutes.toString()
            pickedVideoLabel = if (lesson.videoUrl.startsWith("file://")) {
                lesson.videoUrl.substringAfterLast("/")
            } else null
        }
    }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Study Notes & Video Lesson Studio", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Create or update study materials and upload lesson videos. Changes sync live to every enrolled student's portal.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(courses, key = { it.id }) { c ->
                    FilterChip(
                        selected = selectedCourse?.id == c.id,
                        onClick = {
                            selectedCourseId = c.id
                            editingLessonId = null
                        },
                        label = { Text(c.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier.testTag("admin_lesson_course_${c.id}")
                    )
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = editingLessonId == null,
                        onClick = { loadLesson(null) },
                        label = { Text("+ New Study Unit") },
                        modifier = Modifier.testTag("admin_new_lesson_chip")
                    )
                }
                items(lessons, key = { it.id }) { l ->
                    FilterChip(
                        selected = editingLessonId == l.id,
                        onClick = { loadLesson(l) },
                        label = { Text("Unit ${l.orderIndex}: ${l.title.take(22)}") }
                    )
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (editingLessonId == null) "Create Study Unit & Video Lesson" else "Edit Unit: $lessonTitle",
                            style = MaterialTheme.typography.titleMedium
                        )
                        StatusBadge("LIVE SYNC", EmeraldVerified)
                    }

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("VIDEO", "TEXT", "CODE", "LAB").forEach { tp ->
                            FilterChip(
                                selected = contentType == tp,
                                onClick = { contentType = tp },
                                label = { Text(tp) }
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = sectionTitle,
                            onValueChange = { sectionTitle = it },
                            label = { Text("Section / Unit Tag") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = durationMinutes,
                            onValueChange = { durationMinutes = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Mins") },
                            singleLine = true,
                            modifier = Modifier.width(92.dp)
                        )
                    }

                    OutlinedTextField(
                        value = lessonTitle,
                        onValueChange = { lessonTitle = it },
                        label = { Text("Lesson / Unit Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_lesson_title_input")
                    )

                    OutlinedTextField(
                        value = bodyMarkdown,
                        onValueChange = { bodyMarkdown = it },
                        label = { Text("Comprehensive Study Notes / Material") },
                        minLines = 5,
                        modifier = Modifier.fillMaxWidth().testTag("admin_lesson_notes_input")
                    )

                    OutlinedTextField(
                        value = codeSnippet,
                        onValueChange = { codeSnippet = it },
                        label = { Text("Code / Command Reference Snippet (Optional)") },
                        minLines = 3,
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Video Lesson Upload & URL Attachment
                    Surface(
                        color = ElectricBlue.copy(alpha = 0.08f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.VideoLibrary, contentDescription = null, tint = ElectricBlue)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Lesson Video Upload / Link", style = MaterialTheme.typography.titleSmall, color = ElectricBlue)
                            }
                            OutlinedTextField(
                                value = videoUrl,
                                onValueChange = { videoUrl = it },
                                label = { Text("Video URL (https://...) or Uploaded Device Video") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("admin_lesson_video_url_input")
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        videoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                        )
                                    },
                                    enabled = !isCopyingVideo,
                                    modifier = Modifier.testTag("admin_pick_video_button")
                                ) {
                                    Icon(Icons.Default.VideoFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (isCopyingVideo) "Importing Video..." else "Upload Video from Device")
                                }
                                if (videoUrl.isNotBlank()) {
                                    TextButton(onClick = {
                                        videoUrl = ""
                                        pickedVideoLabel = null
                                    }) {
                                        Text("Clear Video")
                                    }
                                }
                            }
                            if (!pickedVideoLabel.isNullOrBlank()) {
                                Text(
                                    "Attached local video: $pickedVideoLabel",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldVerified
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = attachmentName,
                        onValueChange = { attachmentName = it },
                        label = { Text("Study Resource / Handout Title (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = {
                            val targetCourse = selectedCourse ?: return@Button
                            onSaveLesson(
                                targetCourse.id,
                                editingLessonId,
                                sectionTitle,
                                lessonTitle,
                                contentType,
                                bodyMarkdown,
                                codeSnippet,
                                videoUrl,
                                attachmentName,
                                durationMinutes.toLongOrNull() ?: 20L
                            )
                            if (editingLessonId == null) {
                                loadLesson(null)
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("admin_publish_lesson_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (editingLessonId == null) "Publish Note & Video Lesson" else "Save Lesson Updates")
                    }
                }
            }
        }

        item {
            Text(
                "Published Units in ${selectedCourse?.title.orEmpty()} (${lessons.size})",
                style = MaterialTheme.typography.titleMedium
            )
        }
        items(lessons, key = { it.id }) { l ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth().clickable { loadLesson(l) }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("${l.sectionTitle} • ${l.title}", style = MaterialTheme.typography.titleSmall)
                        Text(
                            l.bodyMarkdown.replace("\n", " "),
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    StatusBadge(
                        if (l.videoUrl.startsWith("http") || l.videoUrl.startsWith("file://")) "VIDEO READY" else l.contentType,
                        if (l.videoUrl.startsWith("http") || l.videoUrl.startsWith("file://")) EmeraldVerified else ElectricBlue
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminExamBuilderTab(
    state: AcademyDashboardState,
    observeQuestionsForExam: (String) -> Flow<List<ExamQuestion>>,
    onSaveExamSettings: (
        courseId: String,
        examTitle: String,
        durationMinutes: Long,
        passMarkPercent: Long,
        maxAttempts: Long,
        randomizeQuestions: Boolean
    ) -> Unit,
    onSaveExamQuestion: (
        examId: String,
        courseId: String,
        existingQuestionId: String?,
        prompt: String,
        questionType: String,
        options: List<String>,
        correctOptionIndex: Long,
        correctAnswerText: String,
        points: Long
    ) -> Unit,
    onDeleteExamQuestion: (examId: String, questionId: String) -> Unit
) {
    val courses = state.courses
    var selectedCourseId by remember(courses) { mutableStateOf(courses.firstOrNull()?.id.orEmpty()) }
    val selectedCourse = courses.firstOrNull { it.id == selectedCourseId } ?: courses.firstOrNull()
    val courseId = selectedCourse?.id.orEmpty()
    val lessons = remember(courseId, state.customLessonsByCourse) {
        if (courseId.isBlank()) emptyList() else mergedCourseLessonsForAdmin(state, courseId)
    }
    var selectedUnitId by remember(courseId, lessons) { mutableStateOf(lessons.firstOrNull()?.id.orEmpty()) }
    val selectedUnit = lessons.firstOrNull { it.id == selectedUnitId } ?: lessons.firstOrNull()

    val existingExam = state.exams.firstOrNull { it.courseId == courseId }
    val resolvedExamId = existingExam?.id ?: "exam_$courseId"
    val questions by remember(resolvedExamId) {
        observeQuestionsForExam(resolvedExamId)
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    var examTitle by remember(courseId, existingExam?.title) {
        mutableStateOf(existingExam?.title ?: "${selectedCourse?.title.orEmpty()} Final Examination")
    }
    var examDuration by remember(courseId, existingExam?.durationMinutes) {
        mutableStateOf((existingExam?.durationMinutes ?: 30L).toString())
    }
    var passMark by remember(courseId, existingExam?.passMarkPercent) {
        mutableStateOf((existingExam?.passMarkPercent ?: 70L).toString())
    }
    var maxAttempts by remember(courseId, existingExam?.maxAttempts) {
        mutableStateOf((existingExam?.maxAttempts ?: 3L).toString())
    }
    var randomizeQuestions by remember(courseId, existingExam?.randomizeQuestions) {
        mutableStateOf(existingExam?.randomizeQuestions ?: false)
    }

    var questionType by remember(courseId) { mutableStateOf("MCQ") }
    var promptText by remember(courseId) { mutableStateOf("") }
    var optionA by remember(courseId) { mutableStateOf("") }
    var optionB by remember(courseId) { mutableStateOf("") }
    var optionC by remember(courseId) { mutableStateOf("") }
    var optionD by remember(courseId) { mutableStateOf("") }
    var correctIdx by remember(courseId) { mutableIntStateOf(0) }
    var shortAnswerExpected by remember(courseId) { mutableStateOf("") }
    var pointsText by remember(courseId) { mutableStateOf("10") }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Study-Material Exam Builder", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Review your uploaded study material notes per unit and manually author official exam questions directly from them.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(courses, key = { it.id }) { c ->
                    FilterChip(
                        selected = courseId == c.id,
                        onClick = { selectedCourseId = c.id },
                        label = { Text(c.title, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    )
                }
            }
        }

        if (lessons.isNotEmpty()) {
            item {
                Text("Select Reference Study Unit:", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(lessons, key = { it.id }) { u ->
                        FilterChip(
                            selected = selectedUnit?.id == u.id,
                            onClick = { selectedUnitId = u.id },
                            label = { Text("Unit ${u.orderIndex}: ${u.title.take(24)}") }
                        )
                    }
                }
            }
        }

        if (selectedUnit != null) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.MenuBook, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Uploaded Study Material: ${selectedUnit.title}", style = MaterialTheme.typography.titleSmall, color = ElectricBlue)
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 170.dp)
                                .verticalScroll(rememberScrollState())
                        ) {
                            Text(selectedUnit.bodyMarkdown, style = MaterialTheme.typography.bodySmall)
                            if (selectedUnit.codeSnippet.isNotBlank()) {
                                Text(
                                    selectedUnit.codeSnippet,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(top = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Examination Configuration", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = examTitle,
                        onValueChange = { examTitle = it },
                        label = { Text("Examination Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = examDuration,
                            onValueChange = { examDuration = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Mins") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = passMark,
                            onValueChange = { passMark = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Pass %") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = maxAttempts,
                            onValueChange = { maxAttempts = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Attempts") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Shuffle question order", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = randomizeQuestions, onCheckedChange = { randomizeQuestions = it })
                    }
                    OutlinedButton(
                        onClick = {
                            onSaveExamSettings(
                                courseId,
                                examTitle,
                                examDuration.toLongOrNull() ?: 30L,
                                passMark.toLongOrNull() ?: 70L,
                                maxAttempts.toLongOrNull() ?: 3L,
                                randomizeQuestions
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Save Exam Settings")
                    }
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Quiz, contentDescription = null, tint = SubtlePurple)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Exam Question from Study Material", style = MaterialTheme.typography.titleMedium)
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("MCQ" to "Multiple Choice", "TRUE_FALSE" to "True / False", "SHORT_ANSWER" to "Short Answer").forEach { (type, lbl) ->
                            FilterChip(
                                selected = questionType == type,
                                onClick = {
                                    questionType = type
                                    correctIdx = 0
                                },
                                label = { Text(lbl) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = promptText,
                        onValueChange = { promptText = it },
                        label = { Text("Question Prompt (based on study notes)") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth().testTag("admin_exam_question_prompt_input")
                    )

                    if (questionType == "MCQ") {
                        OutlinedTextField(value = optionA, onValueChange = { optionA = it }, label = { Text("Option A") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = optionB, onValueChange = { optionB = it }, label = { Text("Option B") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = optionC, onValueChange = { optionC = it }, label = { Text("Option C (Optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = optionD, onValueChange = { optionD = it }, label = { Text("Option D (Optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                        Text("Correct Answer Option:", style = MaterialTheme.typography.labelLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(0 to "A", 1 to "B", 2 to "C", 3 to "D").forEach { (idx, letter) ->
                                FilterChip(
                                    selected = correctIdx == idx,
                                    onClick = { correctIdx = idx },
                                    label = { Text("Option $letter") }
                                )
                            }
                        }
                    } else if (questionType == "TRUE_FALSE") {
                        Text("Correct Answer:", style = MaterialTheme.typography.labelLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = correctIdx == 0, onClick = { correctIdx = 0 }, label = { Text("True") })
                            FilterChip(selected = correctIdx == 1, onClick = { correctIdx = 1 }, label = { Text("False") })
                        }
                    } else {
                        OutlinedTextField(
                            value = shortAnswerExpected,
                            onValueChange = { shortAnswerExpected = it },
                            label = { Text("Expected Keywords / Model Answer") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    OutlinedTextField(
                        value = pointsText,
                        onValueChange = { pointsText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Points") },
                        singleLine = true,
                        modifier = Modifier.width(120.dp)
                    )

                    Button(
                        onClick = {
                            onSaveExamQuestion(
                                resolvedExamId,
                                courseId,
                                null,
                                promptText,
                                questionType,
                                listOf(optionA, optionB, optionC, optionD),
                                correctIdx.toLong(),
                                shortAnswerExpected,
                                pointsText.toLongOrNull() ?: 10L
                            )
                            promptText = ""
                            optionA = ""
                            optionB = ""
                            optionC = ""
                            optionD = ""
                            shortAnswerExpected = ""
                        },
                        modifier = Modifier.fillMaxWidth().testTag("admin_publish_question_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Publish Exam Question")
                    }
                }
            }
        }

        item {
            Text("Published Exam Questions (${questions.size})", style = MaterialTheme.typography.titleMedium)
        }
        items(questions, key = { it.id }) { q ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StatusBadge(q.questionType, SubtlePurple)
                            StatusBadge("${q.points} pts", ElectricBlue)
                        }
                        Text(q.prompt, style = MaterialTheme.typography.titleSmall)
                        if (q.options.isNotEmpty()) {
                            val ans = q.options.getOrNull(q.correctOptionIndex.toInt()).orEmpty()
                            Text("Answer: $ans", style = MaterialTheme.typography.bodySmall, color = EmeraldVerified)
                        } else if (q.correctAnswerText.isNotBlank()) {
                            Text("Keywords: ${q.correctAnswerText}", style = MaterialTheme.typography.bodySmall, color = EmeraldVerified)
                        }
                    }
                    IconButton(
                        onClick = { onDeleteExamQuestion(resolvedExamId, q.id) },
                        modifier = Modifier.testTag("admin_delete_question_${q.id}")
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete question", tint = CrimsonAlert)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminLabPlannerTab(
    state: AcademyDashboardState,
    onPlanUnitLabActivity: (
        course: Course,
        lesson: CourseLesson,
        activityNumber: Long,
        title: String,
        instruction: String,
        starterPrompt: String,
        expectedKeyword: String
    ) -> Unit
) {
    val courses = state.courses
    var selectedCourseId by remember(courses) { mutableStateOf(courses.firstOrNull()?.id.orEmpty()) }
    val selectedCourse = courses.firstOrNull { it.id == selectedCourseId } ?: courses.firstOrNull()
    val lessons = remember(selectedCourse?.id, state.customLessonsByCourse) {
        selectedCourse?.let { mergedCourseLessonsForAdmin(state, it.id) }.orEmpty()
    }
    var selectedUnitId by remember(selectedCourse?.id, lessons) { mutableStateOf(lessons.firstOrNull()?.id.orEmpty()) }
    val selectedUnit = lessons.firstOrNull { it.id == selectedUnitId } ?: lessons.firstOrNull()

    val unitActivities = remember(selectedCourse, selectedUnit, state.unitLabActivities) {
        if (selectedCourse != null && selectedUnit != null) {
            DefaultLabCurriculum.mergeUnitActivities(selectedCourse, listOf(selectedUnit), state.unitLabActivities)
        } else emptyList()
    }

    var selectedStepNum by remember(selectedUnit?.id) { mutableLongStateOf(1L) }
    val activeStep = unitActivities.firstOrNull { it.activityNumber == selectedStepNum }

    var stepTitle by remember(selectedUnit?.id, selectedStepNum, activeStep?.title) {
        mutableStateOf(activeStep?.title.orEmpty())
    }
    var stepInstruction by remember(selectedUnit?.id, selectedStepNum, activeStep?.instruction) {
        mutableStateOf(activeStep?.instruction.orEmpty())
    }
    var stepStarter by remember(selectedUnit?.id, selectedStepNum, activeStep?.starterPrompt) {
        mutableStateOf(activeStep?.starterPrompt.orEmpty())
    }
    var stepKeyword by remember(selectedUnit?.id, selectedStepNum, activeStep?.expectedKeyword) {
        mutableStateOf(activeStep?.expectedKeyword.orEmpty())
    }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Live Unit Practical Lab Planner", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Each study unit automatically includes 10 live practical activities. Plan, customize, or add extra practical steps pushed straight to the Student Lab workspace.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(courses, key = { it.id }) { c ->
                    FilterChip(
                        selected = selectedCourse?.id == c.id,
                        onClick = { selectedCourseId = c.id },
                        label = { Text(c.title, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    )
                }
            }
        }

        if (lessons.isNotEmpty()) {
            item {
                Text("Select Study Unit:", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(lessons, key = { it.id }) { u ->
                        FilterChip(
                            selected = selectedUnit?.id == u.id,
                            onClick = { selectedUnitId = u.id },
                            label = { Text("Unit ${u.orderIndex}: ${u.title.take(24)}") }
                        )
                    }
                }
            }
        }

        if (selectedCourse != null && selectedUnit != null) {
            item {
                val maxStep = (unitActivities.maxOfOrNull { it.activityNumber } ?: 10L).coerceAtLeast(10L)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items((1L..maxStep).toList()) { num ->
                        val isAdminPlanned = unitActivities.firstOrNull { it.activityNumber == num }?.adminPlanned == true
                        FilterChip(
                            selected = selectedStepNum == num,
                            onClick = { selectedStepNum = num },
                            label = { Text(if (isAdminPlanned) "Step $num ★" else "Step $num") }
                        )
                    }
                    item {
                        FilterChip(
                            selected = selectedStepNum > maxStep,
                            onClick = {
                                selectedStepNum = maxStep + 1L
                                stepTitle = ""
                                stepInstruction = ""
                                stepStarter = ""
                                stepKeyword = ""
                            },
                            label = { Text("+ Step ${maxStep + 1}") }
                        )
                    }
                }
            }

            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Science, contentDescription = null, tint = ElectricBlue)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    "Plan Step #$selectedStepNum • ${selectedUnit.title}",
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                            }
                            StatusBadge(
                                if (activeStep?.adminPlanned == true) "ADMIN PLANNED" else "AUTO UNIT LAB",
                                if (activeStep?.adminPlanned == true) AcademicGold else ElectricBlue
                            )
                        }
                        OutlinedTextField(
                            value = stepTitle,
                            onValueChange = { stepTitle = it },
                            label = { Text("Activity Title") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("admin_lab_title_input")
                        )
                        OutlinedTextField(
                            value = stepInstruction,
                            onValueChange = { stepInstruction = it },
                            label = { Text("Practical Task Instruction") },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth().testTag("admin_lab_instruction_input")
                        )
                        OutlinedTextField(
                            value = stepStarter,
                            onValueChange = { stepStarter = it },
                            label = { Text("Starter Command / Hint") },
                            minLines = 2,
                            textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = stepKeyword,
                            onValueChange = { stepKeyword = it },
                            label = { Text("Verification Keyword (e.g. SELECT, pinMode, vlan)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                onPlanUnitLabActivity(
                                    selectedCourse,
                                    selectedUnit,
                                    selectedStepNum,
                                    stepTitle,
                                    stepInstruction,
                                    stepStarter,
                                    stepKeyword
                                )
                            },
                            modifier = Modifier.fillMaxWidth().testTag("admin_publish_lab_activity_button")
                        ) {
                            Text("Publish Live Lab Step #$selectedStepNum")
                        }
                    }
                }
            }

            item {
                Text(
                    "Live Activities for ${selectedUnit.title} (${unitActivities.size} steps)",
                    style = MaterialTheme.typography.titleMedium
                )
            }
            items(unitActivities, key = { it.id }) { act ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth().clickable { selectedStepNum = act.activityNumber }
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Activity ${act.activityNumber}: ${act.title}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            StatusBadge(
                                if (act.adminPlanned) "ADMIN PLANNED" else "LIVE",
                                if (act.adminPlanned) AcademicGold else EmeraldVerified
                            )
                        }
                        Text(act.instruction, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}
