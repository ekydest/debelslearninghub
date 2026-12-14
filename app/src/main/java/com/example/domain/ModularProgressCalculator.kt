package com.example.domain

import com.example.data.model.AssessmentQuestion
import com.example.data.model.CourseModule
import com.example.data.model.CourseSubmodule
import com.example.data.model.LessonAssessment
import com.example.data.model.ModuleCompletionRecord
import com.example.data.model.QuestionAnswerOutcome
import com.example.data.model.StudentSubmoduleProgress
import com.example.data.model.SubmoduleQuestionType

data class GradedAssessmentResult(
    val scorePercent: Long,
    val passed: Boolean,
    val earnedPoints: Long,
    val totalPoints: Long,
    val outcomes: List<QuestionAnswerOutcome>
)

data class CourseProgressSummary(
    val totalModules: Int,
    val completedModules: Int,
    val totalSubmodules: Int,
    val completedSubmodules: Int,
    val overallPercent: Long
)

object ModularProgressCalculator {

    fun gradeAssessment(
        assessment: LessonAssessment,
        questions: List<AssessmentQuestion>,
        selectedOptions: Map<String, Int>,
        textAnswers: Map<String, String>
    ): GradedAssessmentResult {
        if (questions.isEmpty()) {
            return GradedAssessmentResult(0L, false, 0L, 0L, emptyList())
        }
        var totalPoints = 0L
        var earnedPoints = 0L
        val outcomes = mutableListOf<QuestionAnswerOutcome>()

        questions.sortedBy { it.sortOrder }.forEach { q ->
            val maxPts = q.points.coerceAtLeast(1L)
            totalPoints += maxPts
            val qType = SubmoduleQuestionType.fromRaw(q.questionType)
            val outcome = when (qType) {
                SubmoduleQuestionType.MCQ, SubmoduleQuestionType.TRUE_FALSE -> {
                    val chosenIdx = selectedOptions[q.id]
                    val chosenText = if (chosenIdx != null && chosenIdx in q.options.indices) q.options[chosenIdx] else ""
                    val correctText = q.options.getOrNull(q.correctOptionIndex.toInt()) ?: q.correctAnswerText
                    val isCorrect = chosenIdx != null && chosenIdx.toLong() == q.correctOptionIndex
                    if (isCorrect) earnedPoints += maxPts
                    QuestionAnswerOutcome(
                        questionId = q.id,
                        prompt = q.prompt,
                        questionType = qType.name,
                        userAnswer = chosenText.ifBlank { "No option selected" },
                        correctAnswer = correctText,
                        correct = isCorrect,
                        explanation = q.explanation.ifBlank { "Correct answer: $correctText" },
                        earnedPoints = if (isCorrect) maxPts else 0L,
                        maxPoints = maxPts
                    )
                }
                SubmoduleQuestionType.FILL_IN_BLANK -> {
                    val response = textAnswers[q.id].orEmpty().trim()
                    val acceptedTokens = q.correctAnswerText.split("|", ",")
                        .map { it.trim() }
                        .filter { it.isNotBlank() }
                    val isCorrect = response.isNotBlank() && acceptedTokens.any { token ->
                        response.equals(token, ignoreCase = true) ||
                            response.contains(token, ignoreCase = true)
                    }
                    if (isCorrect) earnedPoints += maxPts
                    QuestionAnswerOutcome(
                        questionId = q.id,
                        prompt = q.prompt,
                        questionType = qType.name,
                        userAnswer = response.ifBlank { "No answer provided" },
                        correctAnswer = q.correctAnswerText,
                        correct = isCorrect,
                        explanation = q.explanation.ifBlank { "Expected term: ${q.correctAnswerText}" },
                        earnedPoints = if (isCorrect) maxPts else 0L,
                        maxPoints = maxPts
                    )
                }
                SubmoduleQuestionType.SHORT_ANSWER, SubmoduleQuestionType.PRACTICAL -> {
                    val response = textAnswers[q.id].orEmpty().trim()
                    val keywords = q.correctAnswerText.split("|", ",", ";")
                        .map { it.trim() }
                        .filter { it.length >= 2 }
                    val matchCount = keywords.count { kw -> response.contains(kw, ignoreCase = true) }
                    val requiredMatches = if (keywords.size <= 1) keywords.size else ((keywords.size + 1) / 2)
                    val isCorrect = response.length >= 8 && (keywords.isEmpty() || matchCount >= requiredMatches)
                    val partialPts = when {
                        isCorrect -> maxPts
                        matchCount > 0 -> (maxPts / 2L).coerceAtLeast(1L)
                        else -> 0L
                    }
                    earnedPoints += partialPts
                    QuestionAnswerOutcome(
                        questionId = q.id,
                        prompt = q.prompt,
                        questionType = qType.name,
                        userAnswer = response.ifBlank { "No answer provided" },
                        correctAnswer = q.correctAnswerText,
                        correct = isCorrect,
                        explanation = q.explanation.ifBlank { "Key concepts expected: ${q.correctAnswerText}" },
                        earnedPoints = partialPts,
                        maxPoints = maxPts
                    )
                }
            }
            outcomes.add(outcome)
        }

        val scorePercent = if (totalPoints > 0L) ((earnedPoints * 100L) / totalPoints).coerceIn(0L, 100L) else 0L
        val passed = scorePercent >= assessment.passMarkPercent.coerceIn(1L, 100L)
        return GradedAssessmentResult(
            scorePercent = scorePercent,
            passed = passed,
            earnedPoints = earnedPoints,
            totalPoints = totalPoints,
            outcomes = outcomes
        )
    }

    fun computeModuleCompletion(
        userId: String,
        module: CourseModule,
        submodules: List<CourseSubmodule>,
        progressBySubmoduleId: Map<String, StudentSubmoduleProgress>
    ): ModuleCompletionRecord {
        val activeSubmodules = submodules.filter { it.published }
        val targetSubmodules = when {
            module.requiredSubmoduleIds.isNotEmpty() -> {
                val idSet = module.requiredSubmoduleIds.toSet()
                val matched = activeSubmodules.filter { it.id in idSet }
                matched.ifEmpty { activeSubmodules }
            }
            module.requireAllSubmodules -> activeSubmodules
            else -> activeSubmodules.filter { it.requiredForModuleCompletion }.ifEmpty { activeSubmodules }
        }

        val totalCount = targetSubmodules.size.toLong()
        if (totalCount == 0L) {
            return ModuleCompletionRecord(
                id = "modcomp_${userId}_${module.id}",
                userId = userId,
                courseId = module.courseId,
                moduleId = module.id,
                completedSubmodulesCount = 0L,
                totalSubmodulesCount = 0L,
                progressPercent = 0L,
                completed = false,
                gateNote = "No published submodules yet"
            )
        }

        var satisfiedCount = 0L
        var missingAssessmentCount = 0
        targetSubmodules.forEach { sub ->
            val p = progressBySubmoduleId[sub.id]
            val subCompleted = p?.completed == true
            val scoreOk = !module.requireAssessmentPass ||
                ((p?.bestAssessmentScore ?: 0L) >= module.minAssessmentScore && p?.assessmentPassed == true)
            if (subCompleted && scoreOk) {
                satisfiedCount++
            } else if (subCompleted && !scoreOk) {
                missingAssessmentCount++
            }
        }

        val percent = ((satisfiedCount * 100L) / totalCount).coerceIn(0L, 100L)
        val moduleCompleted = satisfiedCount >= totalCount
        val gateNote = when {
            moduleCompleted -> "Module requirements satisfied ($satisfiedCount/$totalCount)"
            missingAssessmentCount > 0 ->
                "$missingAssessmentCount submodule(s) still require >= ${module.minAssessmentScore}% assessment score"
            else -> "$satisfiedCount/$totalCount required submodules completed"
        }

        return ModuleCompletionRecord(
            id = "modcomp_${userId}_${module.id}",
            userId = userId,
            courseId = module.courseId,
            moduleId = module.id,
            completedSubmodulesCount = satisfiedCount,
            totalSubmodulesCount = totalCount,
            progressPercent = percent,
            completed = moduleCompleted,
            gateNote = gateNote
        )
    }

    fun computeCourseProgressSummary(
        modules: List<CourseModule>,
        submodulesByModule: Map<String, List<CourseSubmodule>>,
        progressBySubmoduleId: Map<String, StudentSubmoduleProgress>,
        moduleCompletions: Map<String, ModuleCompletionRecord>
    ): CourseProgressSummary {
        val activeModules = modules.filter { it.published }
        val allActiveSubmodules = activeModules.flatMap { mod ->
            submodulesByModule[mod.id].orEmpty().filter { it.published }
        }
        val completedSubCount = allActiveSubmodules.count { progressBySubmoduleId[it.id]?.completed == true }
        val completedModCount = activeModules.count { moduleCompletions[it.id]?.completed == true }
        val overallPercent = if (allActiveSubmodules.isNotEmpty()) {
            ((completedSubCount * 100L) / allActiveSubmodules.size).coerceIn(0L, 100L)
        } else 0L

        return CourseProgressSummary(
            totalModules = activeModules.size,
            completedModules = completedModCount,
            totalSubmodules = allActiveSubmodules.size,
            completedSubmodules = completedSubCount,
            overallPercent = overallPercent
        )
    }
}
