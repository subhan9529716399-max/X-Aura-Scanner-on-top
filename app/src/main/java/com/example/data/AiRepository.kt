package com.example.data

import android.graphics.Bitmap
import kotlin.math.abs
import kotlin.math.sqrt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

sealed interface SolveOutcome {
    data class Solved(val solution: MathSolution) : SolveOutcome
    data class NoMathDetected(val reason: String) : SolveOutcome
}

interface AiRepository {
    suspend fun solveMathImage(bitmap: Bitmap): SolveOutcome
}

class PlaceholderAiRepository : AiRepository {

    override suspend fun solveMathImage(bitmap: Bitmap): SolveOutcome = withContext(Dispatchers.Default) {
        delay(950L)

        if (!hasReadableDetail(bitmap)) {
            return@withContext SolveOutcome.NoMathDetected(
                "The image appears too blurry, blank, or low-contrast to detect a math question. Crop closer to the equation or take a sharper photo."
            )
        }

        val sampleIndex = ((bitmap.width * 31 + bitmap.height * 17) and 0x7FFFFFFF) % SAMPLE_SOLUTIONS.size
        val template = SAMPLE_SOLUTIONS[sampleIndex]
        SolveOutcome.Solved(
            template.copy(
                id = 0L,
                timestampMillis = System.currentTimeMillis(),
                isSampleResponse = true,
                noticeMessage = SAMPLE_NOTICE
            )
        )
    }

    private fun hasReadableDetail(bitmap: Bitmap): Boolean {
        if (bitmap.width < 32 || bitmap.height < 32) return false
        val stepX = (bitmap.width / 24).coerceAtLeast(1)
        val stepY = (bitmap.height / 24).coerceAtLeast(1)
        val samples = ArrayList<Float>(600)
        var edgeSum = 0f
        var edgeCount = 0

        var y = 0
        while (y < bitmap.height) {
            var prevLum = -1f
            var x = 0
            while (x < bitmap.width) {
                val pixel = bitmap.getPixel(x, y)
                val r = (pixel shr 16) and 0xFF
                val g = (pixel shr 8) and 0xFF
                val b = pixel and 0xFF
                val lum = 0.299f * r + 0.587f * g + 0.114f * b
                samples.add(lum)
                if (prevLum >= 0f) {
                    edgeSum += abs(lum - prevLum)
                    edgeCount++
                }
                prevLum = lum
                x += stepX
            }
            y += stepY
        }

        if (samples.isEmpty()) return false
        val mean = samples.average().toFloat()
        var varianceSum = 0f
        for (value in samples) {
            val diff = value - mean
            varianceSum += diff * diff
        }
        val stdDev = sqrt(varianceSum / samples.size)
        val avgEdge = if (edgeCount > 0) edgeSum / edgeCount else 0f
        return stdDev >= 6.5f || avgEdge >= 4.5f
    }

    companion object {
        const val SAMPLE_NOTICE =
            "Sample response shown — live AI math solving requires Firebase."

        private val SAMPLE_SOLUTIONS = listOf(
            MathSolution(
                extractedQuestion = "2x² − 7x + 3 = 0",
                subjectTag = "Quadratic Algebra",
                steps = listOf(
                    SolutionStep(
                        stepNumber = 1,
                        title = "Identify coefficients",
                        expression = "a = 2,   b = −7,   c = 3",
                        explanation = "Match the equation with standard quadratic form ax² + bx + c = 0."
                    ),
                    SolutionStep(
                        stepNumber = 2,
                        title = "Factor by splitting the middle term",
                        expression = "2x² − 6x − x + 3 = 0",
                        explanation = "Find two numbers whose product is a·c = 6 and whose sum is b = −7 (−6 and −1)."
                    ),
                    SolutionStep(
                        stepNumber = 3,
                        title = "Group and factor out common terms",
                        expression = "2x(x − 3) − 1(x − 3) = 0  ⇒  (2x − 1)(x − 3) = 0",
                        explanation = "Factor out (x − 3) from both groups."
                    ),
                    SolutionStep(
                        stepNumber = 4,
                        title = "Solve each linear factor",
                        expression = "2x − 1 = 0  →  x = ½    |    x − 3 = 0  →  x = 3",
                        explanation = "Set each factor equal to zero to isolate x."
                    )
                ),
                finalAnswer = "x = ½,  x = 3",
                isSampleResponse = true,
                noticeMessage = SAMPLE_NOTICE
            ),
            MathSolution(
                extractedQuestion = "∫₀² (3x² + 2x − 1) dx",
                subjectTag = "Definite Integral",
                steps = listOf(
                    SolutionStep(
                        stepNumber = 1,
                        title = "Find the antiderivative",
                        expression = "F(x) = x³ + x² − x",
                        explanation = "Apply the power rule ∫ xⁿ dx = xⁿ⁺¹ / (n + 1) to each term."
                    ),
                    SolutionStep(
                        stepNumber = 2,
                        title = "Evaluate at upper limit x = 2",
                        expression = "F(2) = 2³ + 2² − 2 = 8 + 4 − 2 = 10",
                        explanation = "Substitute x = 2 into the antiderivative."
                    ),
                    SolutionStep(
                        stepNumber = 3,
                        title = "Evaluate at lower limit and subtract",
                        expression = "F(0) = 0  ⇒  F(2) − F(0) = 10 − 0 = 10",
                        explanation = "Apply the Fundamental Theorem of Calculus."
                    )
                ),
                finalAnswer = "10",
                isSampleResponse = true,
                noticeMessage = SAMPLE_NOTICE
            ),
            MathSolution(
                extractedQuestion = "3x + 2y = 16\nx − y = 2",
                subjectTag = "Linear System",
                steps = listOf(
                    SolutionStep(
                        stepNumber = 1,
                        title = "Express x in terms of y",
                        expression = "x = y + 2",
                        explanation = "Isolate x in the second equation."
                    ),
                    SolutionStep(
                        stepNumber = 2,
                        title = "Substitute into the first equation",
                        expression = "3(y + 2) + 2y = 16  ⇒  5y + 6 = 16",
                        explanation = "Replace x with (y + 2) and combine like terms."
                    ),
                    SolutionStep(
                        stepNumber = 3,
                        title = "Solve for y and back-substitute",
                        expression = "5y = 10  →  y = 2    |    x = 2 + 2 = 4",
                        explanation = "Divide by 5 to find y, then compute x."
                    )
                ),
                finalAnswer = "x = 4,  y = 2",
                isSampleResponse = true,
                noticeMessage = SAMPLE_NOTICE
            ),
            MathSolution(
                extractedQuestion = "d/dx [ (4x² + 1)³ ]",
                subjectTag = "Chain Rule Calculus",
                steps = listOf(
                    SolutionStep(
                        stepNumber = 1,
                        title = "Differentiate the outer power",
                        expression = "3(4x² + 1)² · d/dx(4x² + 1)",
                        explanation = "Apply the chain rule with outer function u³ where u = 4x² + 1."
                    ),
                    SolutionStep(
                        stepNumber = 2,
                        title = "Differentiate the inner expression",
                        expression = "d/dx(4x² + 1) = 8x",
                        explanation = "Use the power rule on 4x²; the derivative of constant 1 is 0."
                    ),
                    SolutionStep(
                        stepNumber = 3,
                        title = "Multiply and simplify",
                        expression = "3(4x² + 1)² · 8x = 24x(4x² + 1)²",
                        explanation = "Combine the scalar factors 3 and 8x."
                    )
                ),
                finalAnswer = "24x(4x² + 1)²",
                isSampleResponse = true,
                noticeMessage = SAMPLE_NOTICE
            )
        )
    }
}
