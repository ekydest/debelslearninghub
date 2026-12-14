package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.ModularJsonCodec
import com.example.data.model.AssessmentQuestion
import com.example.data.model.Course
import com.example.data.model.CourseLevel
import com.example.data.model.CourseModule
import com.example.data.model.CourseStatus
import com.example.data.model.CourseSubmodule
import com.example.data.model.LessonScript
import com.example.data.model.ScriptSlideSegment
import com.example.data.model.SubmoduleQuestionType
import com.example.ui.theme.CrimsonAlert

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditCourseMetadataDialog(
    course: Course,
    onDismiss: () -> Unit,
    onSave: (Course) -> Unit
) {
    var title by remember(course.id) { mutableStateOf(course.title) }
    var courseCode by remember(course.id) { mutableStateOf(course.courseCode) }
    var category by remember(course.id) { mutableStateOf(course.category.ifBlank { course.academyName }) }
    var thumbnailUrl by remember(course.id) { mutableStateOf(course.thumbnailUrl) }
    var summary by remember(course.id) { mutableStateOf(course.summary) }
    var objectivesCsv by remember(course.id) { mutableStateOf(course.learningObjectives.joinToString("\n")) }
    var durationHours by remember(course.id) { mutableStateOf(course.durationHours.toString()) }
    var level by remember(course.id) { mutableStateOf(course.level) }
    var status by remember(course.id) { mutableStateOf(course.status.ifBlank { CourseStatus.PUBLISHED.name }) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Course Details") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Course Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = courseCode, onValueChange = { courseCode = it }, label = { Text("Course Code") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = durationHours, onValueChange = { durationHours = it }, label = { Text("Hours") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = thumbnailUrl, onValueChange = { thumbnailUrl = it }, label = { Text("Thumbnail / Cover URL (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = summary, onValueChange = { summary = it }, label = { Text("Description") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = objectivesCsv, onValueChange = { objectivesCsv = it }, label = { Text("Learning Objectives (1 per line)") }, minLines = 3, modifier = Modifier.fillMaxWidth())

                Text("Level", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    CourseLevel.entries.forEach { lvl ->
                        FilterChip(selected = level == lvl.name, onClick = { level = lvl.name }, label = { Text(lvl.name) })
                    }
                }
                Text("Course Status", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    CourseStatus.entries.forEach { st ->
                        FilterChip(selected = status == st.name, onClick = { status = st.name }, label = { Text(st.name) })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsedHours = durationHours.toLongOrNull()?.coerceIn(1L, 1000L) ?: course.durationHours
                    val objs = objectivesCsv.split("\n", ",").map { it.trim() }.filter { it.isNotBlank() }.take(20)
                    onSave(
                        course.copy(
                            title = title.trim().take(150),
                            courseCode = courseCode.trim().take(40),
                            category = category.trim().take(120),
                            thumbnailUrl = thumbnailUrl.trim().take(500),
                            summary = summary.trim().take(1500),
                            learningObjectives = objs,
                            durationHours = parsedHours,
                            level = level,
                            status = status,
                            published = status == CourseStatus.PUBLISHED.name
                        )
                    )
                },
                modifier = Modifier.testTag("save_course_meta_btn")
            ) {
                Text("Save Course")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun EditModuleDialog(
    existing: CourseModule?,
    moduleSubmodules: List<CourseSubmodule>,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        description: String,
        objectivesCsv: String,
        published: Boolean,
        requireAll: Boolean,
        selectedRequiredIds: List<String>,
        requireAssessmentPass: Boolean,
        minScore: Long
    ) -> Unit
) {
    var title by remember(existing?.id) { mutableStateOf(existing?.title.orEmpty()) }
    var description by remember(existing?.id) { mutableStateOf(existing?.description.orEmpty()) }
    var objectivesCsv by remember(existing?.id) { mutableStateOf(existing?.learningObjectives?.joinToString("\n").orEmpty()) }
    var published by remember(existing?.id) { mutableStateOf(existing?.published ?: true) }
    var requireAll by remember(existing?.id) { mutableStateOf(existing?.requireAllSubmodules ?: true) }
    var requireAssessment by remember(existing?.id) { mutableStateOf(existing?.requireAssessmentPass ?: false) }
    var minScoreText by remember(existing?.id) { mutableStateOf((existing?.minAssessmentScore ?: 70L).toString()) }
    val selectedIds = remember(existing?.id) {
        mutableStateListOf<String>().apply {
            addAll(existing?.requiredSubmoduleIds.orEmpty())
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Create Module" else "Edit Module & Completion Rules") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Module Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = objectivesCsv, onValueChange = { objectivesCsv = it }, label = { Text("Learning Objectives (1 per line)") }, minLines = 2, modifier = Modifier.fillMaxWidth())

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Published to Students", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = published, onCheckedChange = { published = it })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Require All Submodules", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = requireAll, onCheckedChange = { requireAll = it })
                }
                if (!requireAll && moduleSubmodules.isNotEmpty()) {
                    Text("Select Required Submodules:", style = MaterialTheme.typography.labelMedium)
                    moduleSubmodules.forEach { sub ->
                        val checked = sub.id in selectedIds
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { isChecked ->
                                    if (isChecked && sub.id !in selectedIds) selectedIds.add(sub.id)
                                    else if (!isChecked) selectedIds.remove(sub.id)
                                }
                            )
                            Text(sub.title, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Require Passing Assessment", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = requireAssessment, onCheckedChange = { requireAssessment = it })
                }
                if (requireAssessment) {
                    OutlinedTextField(
                        value = minScoreText,
                        onValueChange = { minScoreText = it },
                        label = { Text("Minimum Pass Score %") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        title,
                        description,
                        objectivesCsv,
                        published,
                        requireAll,
                        selectedIds.toList(),
                        requireAssessment,
                        minScoreText.toLongOrNull()?.coerceIn(1L, 100L) ?: 70L
                    )
                },
                modifier = Modifier.testTag("save_module_btn")
            ) {
                Text("Save Module")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun EditSubmoduleDialog(
    existing: CourseSubmodule?,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        description: String,
        objectivesCsv: String,
        estimatedMinutes: Long,
        notesMarkdown: String,
        codeSnippet: String,
        keyPointsCsv: String,
        exercisesCsv: String,
        published: Boolean,
        requiredForModule: Boolean
    ) -> Unit
) {
    var title by remember(existing?.id) { mutableStateOf(existing?.title.orEmpty()) }
    var description by remember(existing?.id) { mutableStateOf(existing?.description.orEmpty()) }
    var objectivesCsv by remember(existing?.id) { mutableStateOf(existing?.learningObjectives?.joinToString("\n").orEmpty()) }
    var minutesText by remember(existing?.id) { mutableStateOf((existing?.estimatedMinutes ?: 20L).toString()) }
    var notesMarkdown by remember(existing?.id) { mutableStateOf(existing?.studyNotesMarkdown.orEmpty()) }
    var codeSnippet by remember(existing?.id) { mutableStateOf(existing?.codeSnippet.orEmpty()) }
    var keyPointsCsv by remember(existing?.id) { mutableStateOf(existing?.keyLearningPoints?.joinToString("\n").orEmpty()) }
    var exercisesCsv by remember(existing?.id) { mutableStateOf(existing?.practiceExercises?.joinToString("\n").orEmpty()) }
    var published by remember(existing?.id) { mutableStateOf(existing?.published ?: true) }
    var requiredForModule by remember(existing?.id) { mutableStateOf(existing?.requiredForModuleCompletion ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Create Submodule" else "Edit Submodule") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Submodule Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = minutesText, onValueChange = { minutesText = it }, label = { Text("Minutes") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = objectivesCsv, onValueChange = { objectivesCsv = it }, label = { Text("Learning Objectives (1 per line)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = notesMarkdown, onValueChange = { notesMarkdown = it }, label = { Text("Lesson Study Notes") }, minLines = 4, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = codeSnippet, onValueChange = { codeSnippet = it }, label = { Text("Code / Formula Snippet (optional)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = keyPointsCsv, onValueChange = { keyPointsCsv = it }, label = { Text("Key Learning Points (1 per line)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = exercisesCsv, onValueChange = { exercisesCsv = it }, label = { Text("Practice Exercises (1 per line)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Published", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = published, onCheckedChange = { published = it })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Required for Module Completion", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = requiredForModule, onCheckedChange = { requiredForModule = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        title,
                        description,
                        objectivesCsv,
                        minutesText.toLongOrNull()?.coerceIn(1L, 600L) ?: 20L,
                        notesMarkdown,
                        codeSnippet,
                        keyPointsCsv,
                        exercisesCsv,
                        published,
                        requiredForModule
                    )
                },
                modifier = Modifier.testTag("save_submodule_btn")
            ) {
                Text("Save Submodule")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun EditAiScriptDialog(
    script: LessonScript,
    onDismiss: () -> Unit,
    onSave: (
        updatedNarration: String,
        updatedRecap: String,
        updatedSlides: List<ScriptSlideSegment>,
        regenerateVideoNow: Boolean
    ) -> Unit
) {
    val parsedSlides = remember(script.id, script.slidesJson) { ModularJsonCodec.decodeSlides(script.slidesJson) }
    var fullScript by remember(script.id) { mutableStateOf(script.fullNarrationScript) }
    var recap by remember(script.id) { mutableStateOf(script.recapSummary) }
    val slideEdits = remember(script.id) {
        mutableStateListOf<ScriptSlideSegment>().apply { addAll(parsedSlides) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit AI Teaching Script & Slides") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = fullScript,
                    onValueChange = { fullScript = it },
                    label = { Text("Full Narration Script") },
                    minLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = recap,
                    onValueChange = { recap = it },
                    label = { Text("Lesson Recap Summary") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                slideEdits.forEachIndexed { idx, slide ->
                    Text("Slide ${slide.slideIndex} (${slide.slideType})", style = MaterialTheme.typography.labelLarge)
                    OutlinedTextField(
                        value = slide.title,
                        onValueChange = { v -> slideEdits[idx] = slide.copy(title = v) },
                        label = { Text("Slide Heading") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = slide.narrationText,
                        onValueChange = { v -> slideEdits[idx] = slide.copy(narrationText = v) },
                        label = { Text("Slide Voice Narration") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { onSave(fullScript, recap, slideEdits.toList(), false) },
                    modifier = Modifier.testTag("save_script_only_btn")
                ) {
                    Text("Save Script")
                }
                Button(
                    onClick = { onSave(fullScript, recap, slideEdits.toList(), true) },
                    modifier = Modifier.testTag("save_and_regen_video_btn")
                ) {
                    Text("Save & Re-Render")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddSubmoduleQuestionDialog(
    existing: AssessmentQuestion?,
    onDismiss: () -> Unit,
    onSave: (
        prompt: String,
        questionType: String,
        options: List<String>,
        correctOptionIndex: Long,
        correctAnswerText: String,
        explanation: String,
        points: Long
    ) -> Unit
) {
    var questionType by remember(existing?.id) { mutableStateOf(existing?.questionType ?: SubmoduleQuestionType.MCQ.name) }
    var prompt by remember(existing?.id) { mutableStateOf(existing?.prompt.orEmpty()) }
    var opt0 by remember(existing?.id) { mutableStateOf(existing?.options?.getOrNull(0).orEmpty()) }
    var opt1 by remember(existing?.id) { mutableStateOf(existing?.options?.getOrNull(1).orEmpty()) }
    var opt2 by remember(existing?.id) { mutableStateOf(existing?.options?.getOrNull(2).orEmpty()) }
    var opt3 by remember(existing?.id) { mutableStateOf(existing?.options?.getOrNull(3).orEmpty()) }
    var correctIdx by remember(existing?.id) { mutableIntStateOf(existing?.correctOptionIndex?.toInt()?.coerceIn(0, 3) ?: 0) }
    var answerText by remember(existing?.id) { mutableStateOf(existing?.correctAnswerText.orEmpty()) }
    var explanation by remember(existing?.id) { mutableStateOf(existing?.explanation.orEmpty()) }
    var pointsText by remember(existing?.id) { mutableStateOf((existing?.points ?: 10L).toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add Submodule Question" else "Edit Question") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Question Type", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SubmoduleQuestionType.entries.forEach { qt ->
                        FilterChip(
                            selected = questionType == qt.name,
                            onClick = { questionType = qt.name },
                            label = { Text(qt.label) }
                        )
                    }
                }
                OutlinedTextField(value = prompt, onValueChange = { prompt = it }, label = { Text("Question Prompt") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                if (questionType == "MCQ") {
                    OutlinedTextField(value = opt0, onValueChange = { opt0 = it }, label = { Text("Option A") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = opt1, onValueChange = { opt1 = it }, label = { Text("Option B") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = opt2, onValueChange = { opt2 = it }, label = { Text("Option C") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = opt3, onValueChange = { opt3 = it }, label = { Text("Option D") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("A" to 0, "B" to 1, "C" to 2, "D" to 3).forEach { (lbl, i) ->
                            FilterChip(selected = correctIdx == i, onClick = { correctIdx = i }, label = { Text("Correct: $lbl") })
                        }
                    }
                } else if (questionType == "TRUE_FALSE") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = correctIdx == 0, onClick = { correctIdx = 0 }, label = { Text("True") })
                        FilterChip(selected = correctIdx == 1, onClick = { correctIdx = 1 }, label = { Text("False") })
                    }
                } else {
                    OutlinedTextField(
                        value = answerText,
                        onValueChange = { answerText = it },
                        label = { Text(if (questionType == "FILL_IN_BLANK") "Exact Missing Term / Gap" else "Grading Keywords (| separated)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(value = explanation, onValueChange = { explanation = it }, label = { Text("Answer Explanation") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = pointsText, onValueChange = { pointsText = it }, label = { Text("Points") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val opts = when (questionType) {
                        "MCQ" -> listOf(opt0, opt1, opt2, opt3).filter { it.isNotBlank() }
                        "TRUE_FALSE" -> listOf("True", "False")
                        else -> emptyList()
                    }
                    onSave(
                        prompt,
                        questionType,
                        opts,
                        correctIdx.toLong(),
                        answerText,
                        explanation,
                        pointsText.toLongOrNull()?.coerceIn(1L, 100L) ?: 10L
                    )
                },
                modifier = Modifier.testTag("save_submodule_question_btn")
            ) {
                Text("Save Question")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun ConfirmDeleteDialog(
    title: String,
    message: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonAlert),
                modifier = Modifier.testTag("confirm_delete_btn")
            ) {
                Text("Delete")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
