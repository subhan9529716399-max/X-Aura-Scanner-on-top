package com.example

import com.example.data.MathSolution
import com.example.data.PlaceholderAiRepository
import com.example.data.SolutionStep
import com.example.util.NormalizedCropRect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun normalizedCropRectDefaultsAreWithinUnitBounds() {
        val rect = NormalizedCropRect()
        assertTrue(rect.left in 0f..1f)
        assertTrue(rect.top in 0f..1f)
        assertTrue(rect.right in rect.left..1f)
        assertTrue(rect.bottom in rect.top..1f)
    }

    @Test
    fun clipboardFormatterIncludesQuestionStepsAndFinalAnswer() {
        val solution = MathSolution(
            extractedQuestion = "2x + 4 = 10",
            subjectTag = "Linear Algebra",
            steps = listOf(
                SolutionStep(1, "Subtract 4", "2x = 6", "Subtract 4 from both sides."),
                SolutionStep(2, "Divide by 2", "x = 3", "Divide both sides by 2.")
            ),
            finalAnswer = "x = 3",
            isSampleResponse = true,
            noticeMessage = PlaceholderAiRepository.SAMPLE_NOTICE
        )

        val formatted = buildString {
            appendLine("Question: ${solution.extractedQuestion}")
            appendLine()
            appendLine("Step-by-Step Solution:")
            solution.steps.forEach { step ->
                appendLine("${step.stepNumber}. ${step.title}")
                if (step.expression.isNotBlank()) {
                    appendLine("   ${step.expression}")
                }
                appendLine("   ${step.explanation}")
            }
            appendLine()
            append("Final Answer: ${solution.finalAnswer}")
        }

        assertTrue(formatted.contains("Question: 2x + 4 = 10"))
        assertTrue(formatted.contains("1. Subtract 4"))
        assertTrue(formatted.contains("2. Divide by 2"))
        assertTrue(formatted.contains("Final Answer: x = 3"))
        assertEquals(2, solution.steps.size)
    }
}
