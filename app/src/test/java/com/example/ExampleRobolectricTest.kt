package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.PlaceholderAiRepository
import com.example.data.SolveOutcome
import com.example.data.local.AppDatabase
import com.example.data.local.MathHistoryRepository
import com.example.util.ImageProcessing
import com.example.util.NormalizedCropRect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    private lateinit var context: Context
    private lateinit var database: AppDatabase
    private lateinit var historyRepository: MathHistoryRepository
    private val aiRepository = PlaceholderAiRepository()

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        historyRepository = MathHistoryRepository(database.mathHistoryDao())
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun appNameMatchesXAuraScanner() {
        assertEquals("X AURA Scanner", context.getString(R.string.app_name))
    }

    @Test
    fun blankImageTriggersNoMathDetectedError() = runTest {
        val blankBitmap = Bitmap.createBitmap(200, 200, Bitmap.Config.ARGB_8888)
        blankBitmap.eraseColor(Color.BLACK)

        val outcome = aiRepository.solveMathImage(blankBitmap)
        assertTrue(outcome is SolveOutcome.NoMathDetected)
    }

    @Test
    fun highContrastEquationImageReturnsSampleSolutionAndPersistsToHistory() = runTest {
        val equationBitmap = Bitmap.createBitmap(400, 240, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(equationBitmap)
        canvas.drawColor(Color.WHITE)
        val paint = Paint().apply {
            color = Color.BLACK
            textSize = 42f
            strokeWidth = 4f
        }
        canvas.drawText("2x^2 - 7x + 3 = 0", 24f, 120f, paint)

        val outcome = aiRepository.solveMathImage(equationBitmap)
        assertTrue(outcome is SolveOutcome.Solved)
        val solved = (outcome as SolveOutcome.Solved).solution
        assertTrue(solved.isSampleResponse)
        assertTrue(solved.steps.isNotEmpty())

        val savedId = historyRepository.saveSolution(solved)
        assertTrue(savedId > 0L)

        val history = historyRepository.recentHistory.first()
        assertEquals(1, history.size)
        assertEquals(solved.extractedQuestion, history.first().extractedQuestion)
        assertEquals(solved.finalAnswer, history.first().finalAnswer)
    }

    @Test
    fun cropAndRotateProducesExpectedDimensions() {
        val source = Bitmap.createBitmap(400, 200, Bitmap.Config.ARGB_8888)
        val transformed = ImageProcessing.cropAndRotate(
            source = source,
            rotationDegrees = 90,
            cropRect = NormalizedCropRect(0f, 0f, 0.5f, 0.5f)
        )
        // After 90 deg rotation, 400x200 becomes 200x400, and half crop is 100x200
        assertEquals(100, transformed.width)
        assertEquals(200, transformed.height)
    }
}
