package com.example.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Grade
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.Academy
import com.example.data.model.Course
import com.example.data.model.CourseLevel
import com.example.ui.components.StatusBadge
import com.example.ui.theme.AcademicGold
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.SubtlePurple
import com.example.ui.viewmodel.AcademyDashboardState
import com.example.ui.viewmodel.ModularCourseController

private enum class InstructorTab(val label: String) {
    COURSE_STUDIO("Modular & AI Video"),
    COURSES("My Courses"),
    LAB_GRADING("Grade Labs"),
    EXAM_GRADING("Grade Exams"),
    CREATE("Create Course")
}

@Composable
fun InstructorPortalScreen(
    state: AcademyDashboardState,
    modular: ModularCourseController,
    onCreateCourse: (Academy, String, String, String, Long, Long, String) -> Unit,
    onGradeLab: (String, Long, String) -> Unit,
    onGradeExam: (String, Long, String) -> Unit,
    onOpenCourse: (Course) -> Unit
) {
    var activeTab by remember { mutableStateOf(InstructorTab.COURSE_STUDIO) }
    val assignedCourses = remember(state.courses, state.currentUserCoursesFilter()) {
        state.courses
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val isNarrow = maxWidth < 420.dp
        Column(modifier = Modifier.widthIn(max = 1040.dp).fillMaxSize()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(InstructorTab.entries) { tab ->
                    FilterChip(
                        selected = activeTab == tab,
                        onClick = { activeTab = tab },
                        label = { Text(tab.label) },
                        modifier = Modifier.testTag("instructor_tab_${tab.name.lowercase()}")
                    )
                }
            }

            when (activeTab) {
                InstructorTab.COURSE_STUDIO -> ModularCourseStudioScreen(state = state, modular = modular)
                InstructorTab.COURSES -> LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Text("Instructor Portal • ${state.profile?.fullName ?: "Faculty"}", style = MaterialTheme.typography.headlineMedium)
                    }
                    items(assignedCourses, key = { it.id }) { course ->
                        val customLessons = state.customLessonsByCourse[course.id].orEmpty()
                        val modCount = modular.resolveModules(course, customLessons).size
                        val subCount = modular.resolveSubmodules(course, customLessons).size
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(course.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                    StatusBadge(course.level, ElectricBlue)
                                }
                                Text("${course.academyName} • $modCount modules • $subCount submodules • ${course.durationHours}h", style = MaterialTheme.typography.bodySmall)
                                Button(onClick = { onOpenCourse(course) }) {
                                    Icon(Icons.Default.School, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Preview Modules & Labs")
                                }
                            }
                        }
                    }
                }

                InstructorTab.LAB_GRADING -> LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item { Text("Practical Lab Grading Queue", style = MaterialTheme.typography.headlineMedium) }
                    if (state.adminLabSubmissions.isEmpty()) {
                        item { Text("No student lab submissions awaiting review.") }
                    } else {
                        items(state.adminLabSubmissions, key = { it.id.ifBlank { "${it.userId}_${it.labId}" } }) { sub ->
                            var scoreText by remember(sub.id) { mutableStateOf(sub.instructorScore.toString()) }
                            var feedback by remember(sub.id) { mutableStateOf(sub.feedback) }
                            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("${sub.studentName} • ${sub.labId}", style = MaterialTheme.typography.titleMedium)
                                        StatusBadge(sub.status, if (sub.status == "GRADED") EmeraldVerified else AcademicGold)
                                    }
                                    Text(sub.submissionText, style = MaterialTheme.typography.bodySmall)
                                    if (isNarrow) {
                                        OutlinedTextField(
                                            value = scoreText,
                                            onValueChange = { scoreText = it },
                                            label = { Text("Score /100") },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        OutlinedTextField(
                                            value = feedback,
                                            onValueChange = { feedback = it },
                                            label = { Text("Feedback") },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    } else {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedTextField(
                                                value = scoreText,
                                                onValueChange = { scoreText = it },
                                                label = { Text("Score /100") },
                                                singleLine = true,
                                                modifier = Modifier.width(120.dp)
                                            )
                                            OutlinedTextField(
                                                value = feedback,
                                                onValueChange = { feedback = it },
                                                label = { Text("Feedback") },
                                                singleLine = true,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                    Button(onClick = { onGradeLab(sub.id, scoreText.toLongOrNull() ?: sub.autoScore, feedback) }) {
                                        Icon(Icons.Default.Grade, contentDescription = null)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Save Lab Grade")
                                    }
                                }
                            }
                        }
                    }
                }

                InstructorTab.EXAM_GRADING -> LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item { Text("Exam & Descriptive Review", style = MaterialTheme.typography.headlineMedium) }
                    if (state.adminExamAttempts.isEmpty()) {
                        item { Text("No exam attempts assigned for review.") }
                    } else {
                        items(state.adminExamAttempts, key = { it.id.ifBlank { "${it.userId}_${it.attemptNumber}" } }) { att ->
                            var scoreText by remember(att.id) { mutableStateOf(att.finalScorePercent.toString()) }
                            var feedback by remember(att.id) { mutableStateOf(att.feedback) }
                            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("${att.studentName} • ${att.examId}", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                        StatusBadge(att.status, SubtlePurple)
                                    }
                                    if (att.shortAnswersSummary.isNotBlank()) {
                                        Text(att.shortAnswersSummary, style = MaterialTheme.typography.bodySmall)
                                    }
                                    if (isNarrow) {
                                        OutlinedTextField(
                                            value = scoreText,
                                            onValueChange = { scoreText = it },
                                            label = { Text("Final %") },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        OutlinedTextField(
                                            value = feedback,
                                            onValueChange = { feedback = it },
                                            label = { Text("Examiner Feedback") },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    } else {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedTextField(
                                                value = scoreText,
                                                onValueChange = { scoreText = it },
                                                label = { Text("Final %") },
                                                singleLine = true,
                                                modifier = Modifier.width(110.dp)
                                            )
                                            OutlinedTextField(
                                                value = feedback,
                                                onValueChange = { feedback = it },
                                                label = { Text("Examiner Feedback") },
                                                singleLine = true,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                    Button(onClick = { onGradeExam(att.id, scoreText.toLongOrNull() ?: att.finalScorePercent, feedback) }) {
                                        Text("Publish Final Score")
                                    }
                                }
                            }
                        }
                    }
                }

                InstructorTab.CREATE -> CreateCourseForm(
                    academies = state.academies,
                    onCreateCourse = onCreateCourse
                )
            }
        }
    }
}

private fun AcademyDashboardState.currentUserCoursesFilter(): String = profile?.userId ?: ""

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CreateCourseForm(
    academies: List<Academy>,
    onCreateCourse: (Academy, String, String, String, Long, Long, String) -> Unit
) {
    var selectedAcademy by remember(academies) { mutableStateOf(academies.firstOrNull()) }
    var academyMenuOpen by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var summary by remember { mutableStateOf("") }
    var level by remember { mutableStateOf(CourseLevel.BEGINNER.name) }
    var hours by remember { mutableStateOf("20") }
    var priceNgn by remember { mutableStateOf("0") }
    var tier by remember { mutableStateOf("STANDARD") }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Text("Publish New Course", style = MaterialTheme.typography.headlineMedium) }
        item {
            ExposedDropdownMenuBox(expanded = academyMenuOpen, onExpandedChange = { academyMenuOpen = it }) {
                OutlinedTextField(
                    value = selectedAcademy?.let { "Academy ${it.code}: ${it.title}" } ?: "",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Target Academy") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = academyMenuOpen) },
                    modifier = Modifier.menuAnchor().fillMaxWidth()
                )
                ExposedDropdownMenu(expanded = academyMenuOpen, onDismissRequest = { academyMenuOpen = false }) {
                    academies.forEach { acad ->
                        DropdownMenuItem(
                            text = { Text("Academy ${acad.code}: ${acad.title}") },
                            onClick = {
                                selectedAcademy = acad
                                academyMenuOpen = false
                            }
                        )
                    }
                }
            }
        }
        item {
            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Course Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        }
        item {
            OutlinedTextField(value = summary, onValueChange = { summary = it }, label = { Text("Course Summary") }, minLines = 3, modifier = Modifier.fillMaxWidth())
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = hours, onValueChange = { hours = it }, label = { Text("Hours") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = priceNgn, onValueChange = { priceNgn = it }, label = { Text("Tuition (₦)") }, singleLine = true, modifier = Modifier.weight(1f))
            }
        }
        item {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CourseLevel.entries.forEach { lvl ->
                    FilterChip(selected = level == lvl.name, onClick = { level = lvl.name }, label = { Text(lvl.name) })
                }
            }
        }
        item {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("STANDARD", "PREMIUM", "PROFESSIONAL").forEach { t ->
                    FilterChip(selected = tier == t, onClick = { tier = t }, label = { Text(t) })
                }
            }
        }
        item {
            Button(
                onClick = {
                    val acad = selectedAcademy ?: return@Button
                    if (title.isNotBlank() && summary.isNotBlank()) {
                        onCreateCourse(
                            acad,
                            title,
                            summary,
                            level,
                            hours.toLongOrNull() ?: 20L,
                            priceNgn.toLongOrNull() ?: 0L,
                            tier
                        )
                        title = ""
                        summary = ""
                    }
                },
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("publish_course_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Publish Course")
            }
        }
    }
}
