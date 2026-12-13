package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "math_history")
data class MathHistoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val extractedQuestion: String,
    val subjectTag: String,
    val stepsJson: String,
    val finalAnswer: String,
    val timestampMillis: Long,
    val isSampleResponse: Boolean,
    val noticeMessage: String?
)
