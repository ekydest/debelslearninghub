package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CourseLesson
import com.example.data.model.Enrollment
import com.example.data.model.LabSubmission
import com.example.data.model.PracticalLab
import com.example.data.model.UnitLabActivity
import com.example.ui.components.StatusBadge
import com.example.ui.theme.AcademicGold
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SubtlePurple

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PracticalLabsPane(
    lessons: List<CourseLesson>,
    unitActivities: List<UnitLabActivity>,
    completedUnitActivityIds: Set<String>,
    unitActivityResponses: Map<String, String>,
    onCompleteUnitActivity: (CourseLesson, UnitLabActivity, String) -> Unit,
    labs: List<PracticalLab>,
    enrollment: Enrollment?,
    submissions: Map<String, LabSubmission>,
    onSubmitLab: (PracticalLab, String) -> Unit
) {
    val totalActivities = unitActivities.size.coerceAtLeast(1)
    val completedActivitiesCount = unitActivities.count { it.id in completedUnitActivityIds }
    val overallProgress by animateFloatAsState(
        targetValue = (completedActivitiesCount.toFloat() / totalActivities.toFloat()).coerceIn(0f, 1f),
        label = "course_live_lab_progress"
    )
    var expandedUnitId by remember(lessons.firstOrNull()?.id) {
        mutableStateOf(lessons.firstOrNull()?.id.orEmpty())
    }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Box(
                modifier = Modifier.fillMaxWidth().height(120.dp).clip(RoundedCornerShape(16.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_lab_banner),
                    contentDescription = "Live Practical Lab Environment",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier.fillMaxSize().background(DeepNavy.copy(alpha = 0.74f)).padding(14.dp),
                    contentAlignment = Alignment.BottomStart
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Security, contentDescription = null, tint = Color(0xFF60A5FA))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "Live Practical Labs • 10 Activities Per Study Unit",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                        }
                        Text(
                            "Progress updates live as you complete each unit step & admin-planned lab task.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFCBD5E1)
                        )
                    }
                }
            }
        }

        // Overall Live Lab Progress Summary
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Overall Live Lab Progress", style = MaterialTheme.typography.titleMedium, color = ElectricBlue)
                            Text(
                                "$completedActivitiesCount of ${unitActivities.size} unit activities completed",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatusBadge(
                            "LIVE • ${(overallProgress * 100).toInt()}%",
                            if (completedActivitiesCount >= unitActivities.size && unitActivities.isNotEmpty()) EmeraldVerified else ElectricBlue
                        )
                    }
                    LinearProgressIndicator(
                        progress = { overallProgress },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape)
                    )
                }
            }
        }

        // Per-Unit 10 Live Practical Activities Cards
        items(lessons, key = { it.id }) { unit ->
            val acts = unitActivities.filter { it.unitId == unit.id }
            val unitDone = acts.count { it.id in completedUnitActivityIds }
            val unitTotal = acts.size.coerceAtLeast(1)
            val unitFraction by animateFloatAsState(
                targetValue = (unitDone.toFloat() / unitTotal.toFloat()).coerceIn(0f, 1f),
                label = "unit_lab_progress_${unit.id}"
            )
            val isExpanded = expandedUnitId == unit.id

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth().testTag("unit_lab_card_${unit.id}")
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expandedUnitId = if (isExpanded) "" else unit.id },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                StatusBadge(unit.sectionTitle, SubtlePurple)
                                StatusBadge(
                                    "$unitDone/${acts.size} Activities • ${(unitFraction * 100).toInt()}%",
                                    if (unitDone >= acts.size && acts.isNotEmpty()) EmeraldVerified else ElectricBlue
                                )
                            }
                            Text(unit.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        }
                        Icon(
                            imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = if (isExpanded) "Collapse unit activities" else "Expand unit activities"
                        )
                    }

                    LinearProgressIndicator(
                        progress = { unitFraction },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape)
                    )

                    AnimatedVisibility(visible = isExpanded) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            acts.forEach { act ->
                                val isActDone = act.id in completedUnitActivityIds
                                var responseText by remember(act.id, unitActivityResponses[act.id]) {
                                    mutableStateOf(unitActivityResponses[act.id] ?: act.starterPrompt)
                                }
                                val keywordMatched = act.expectedKeyword.isBlank() ||
                                    responseText.contains(act.expectedKeyword, ignoreCase = true)

                                Surface(
                                    color = if (isActDone) {
                                        EmeraldVerified.copy(alpha = 0.08f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                                Icon(
                                                    imageVector = if (isActDone) Icons.Default.CheckCircle else Icons.Default.Science,
                                                    contentDescription = null,
                                                    tint = if (isActDone) EmeraldVerified else ElectricBlue,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    "Activity ${act.activityNumber}: ${act.title}",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                if (act.adminPlanned) {
                                                    StatusBadge("ADMIN PLANNED", AcademicGold)
                                                }
                                                if (isActDone) {
                                                    StatusBadge("DONE", EmeraldVerified)
                                                }
                                            }
                                        }

                                        Text(act.instruction, style = MaterialTheme.typography.bodySmall)

                                        if (act.expectedKeyword.isNotBlank()) {
                                            Text(
                                                text = if (keywordMatched) "✓ Target token detected: ${act.expectedKeyword}" else "Required token: ${act.expectedKeyword}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (keywordMatched) EmeraldVerified else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }

                                        OutlinedTextField(
                                            value = responseText,
                                            onValueChange = { responseText = it },
                                            label = { Text("Practical Solution / Output") },
                                            minLines = 2,
                                            textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                            modifier = Modifier.fillMaxWidth().testTag("unit_act_input_${act.id}")
                                        )

                                        Button(
                                            onClick = { onCompleteUnitActivity(unit, act, responseText) },
                                            modifier = Modifier.fillMaxWidth().testTag("complete_unit_act_${act.id}")
                                        ) {
                                            Icon(
                                                imageVector = if (isActDone) Icons.Default.CheckCircle else Icons.Default.PlayArrow,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(if (isActDone) "Update Completed Step" else "Run & Complete Step ${act.activityNumber}/10")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (labs.isNotEmpty()) {
            item {
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Text("Course Capstone Sandbox Assessment", style = MaterialTheme.typography.titleMedium)
            }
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
