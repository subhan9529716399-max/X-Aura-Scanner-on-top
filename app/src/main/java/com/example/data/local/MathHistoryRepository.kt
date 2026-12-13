package com.example.data.local

import com.example.data.MathSolution
import com.example.data.SolutionStep
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

class MathHistoryRepository(
    private val dao: MathHistoryDao
) {
    val recentHistory: Flow<List<MathSolution>> = dao.getRecentHistory().map { entities ->
        entities.map { it.toDomain() }
    }

    suspend fun saveSolution(solution: MathSolution): Long {
        return dao.insert(solution.toEntity())
    }

    suspend fun deleteById(id: Long) {
        dao.deleteById(id)
    }

    suspend fun clearAll() {
        dao.clearAll()
    }

    private fun MathSolution.toEntity(): MathHistoryEntity {
        val jsonArray = JSONArray()
        steps.forEach { step ->
            jsonArray.put(
                JSONObject().apply {
                    put("stepNumber", step.stepNumber)
                    put("title", step.title)
                    put("expression", step.expression)
                    put("explanation", step.explanation)
                }
            )
        }
        return MathHistoryEntity(
            id = id,
            extractedQuestion = extractedQuestion,
            subjectTag = subjectTag,
            stepsJson = jsonArray.toString(),
            finalAnswer = finalAnswer,
            timestampMillis = timestampMillis,
            isSampleResponse = isSampleResponse,
            noticeMessage = noticeMessage
        )
    }

    private fun MathHistoryEntity.toDomain(): MathSolution {
        val array = JSONArray(stepsJson)
        val parsedSteps = buildList {
            for (index in 0 until array.length()) {
                val obj = array.getJSONObject(index)
                add(
                    SolutionStep(
                        stepNumber = obj.optInt("stepNumber", index + 1),
                        title = obj.optString("title"),
                        expression = obj.optString("expression"),
                        explanation = obj.optString("explanation")
                    )
                )
            }
        }
        return MathSolution(
            id = id,
            extractedQuestion = extractedQuestion,
            subjectTag = subjectTag,
            steps = parsedSteps,
            finalAnswer = finalAnswer,
            timestampMillis = timestampMillis,
            isSampleResponse = isSampleResponse,
            noticeMessage = noticeMessage
        )
    }
}
