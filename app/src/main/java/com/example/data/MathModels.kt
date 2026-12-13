package com.example.data

data class SolutionStep(
    val stepNumber: Int,
    val title: String,
    val expression: String,
    val explanation: String
)

data class MathSolution(
    val id: Long = 0L,
    val extractedQuestion: String,
    val subjectTag: String,
    val steps: List<SolutionStep>,
    val finalAnswer: String,
    val timestampMillis: Long = System.currentTimeMillis(),
    val isSampleResponse: Boolean = false,
    val noticeMessage: String? = null
)
