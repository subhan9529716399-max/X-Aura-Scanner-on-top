package com.example.ui

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.AiRepository
import com.example.data.MathSolution
import com.example.data.PlaceholderAiRepository
import com.example.data.SolveOutcome
import com.example.data.local.MathHistoryRepository
import com.example.util.ImageProcessing
import com.example.util.NormalizedCropRect
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface ScannerScreenState {
    data object Home : ScannerScreenState

    data class Preview(
        val sourceBitmap: Bitmap,
        val rotationDegrees: Int = 0,
        val cropRect: NormalizedCropRect = NormalizedCropRect()
    ) : ScannerScreenState

    data class Processing(
        val croppedBitmap: Bitmap
    ) : ScannerScreenState

    data class Result(
        val solution: MathSolution,
        val openedFromHistory: Boolean = false
    ) : ScannerScreenState

    data class Error(
        val title: String,
        val message: String,
        val retryPreviewState: Preview? = null
    ) : ScannerScreenState
}

class ScannerViewModel(
    private val aiRepository: AiRepository,
    private val historyRepository: MathHistoryRepository
) : ViewModel() {

    private val _screenState = MutableStateFlow<ScannerScreenState>(ScannerScreenState.Home)
    val screenState: StateFlow<ScannerScreenState> = _screenState.asStateFlow()

    val recentHistory: StateFlow<List<MathSolution>> = historyRepository.recentHistory
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    fun onImageSelected(context: Context, uri: Uri) {
        viewModelScope.launch {
            val bitmap = ImageProcessing.decodeBitmapFromUri(context.applicationContext, uri)
            if (bitmap == null) {
                _screenState.value = ScannerScreenState.Error(
                    title = "Unable to Open Photo",
                    message = "Could not load the selected image. Please pick another photo or try scanning again."
                )
            } else {
                _screenState.value = ScannerScreenState.Preview(
                    sourceBitmap = bitmap,
                    rotationDegrees = 0,
                    cropRect = NormalizedCropRect()
                )
            }
        }
    }

    fun rotateLeft() {
        val current = _screenState.value as? ScannerScreenState.Preview ?: return
        _screenState.value = current.copy(
            rotationDegrees = (current.rotationDegrees + 270) % 360
        )
    }

    fun rotateRight() {
        val current = _screenState.value as? ScannerScreenState.Preview ?: return
        _screenState.value = current.copy(
            rotationDegrees = (current.rotationDegrees + 90) % 360
        )
    }

    fun updateCropRect(newRect: NormalizedCropRect) {
        val current = _screenState.value as? ScannerScreenState.Preview ?: return
        _screenState.value = current.copy(cropRect = newRect)
    }

    fun resetCrop() {
        val current = _screenState.value as? ScannerScreenState.Preview ?: return
        _screenState.value = current.copy(
            rotationDegrees = 0,
            cropRect = NormalizedCropRect(0f, 0f, 1f, 1f)
        )
    }

    fun solveCurrentImage() {
        val currentPreview = _screenState.value as? ScannerScreenState.Preview ?: return
        viewModelScope.launch {
            val cropped = withContext(Dispatchers.Default) {
                ImageProcessing.cropAndRotate(
                    source = currentPreview.sourceBitmap,
                    rotationDegrees = currentPreview.rotationDegrees,
                    cropRect = currentPreview.cropRect
                )
            }
            _screenState.value = ScannerScreenState.Processing(croppedBitmap = cropped)
            try {
                when (val outcome = aiRepository.solveMathImage(cropped)) {
                    is SolveOutcome.Solved -> {
                        val savedId = historyRepository.saveSolution(outcome.solution)
                        val persisted = outcome.solution.copy(id = savedId)
                        _screenState.value = ScannerScreenState.Result(
                            solution = persisted,
                            openedFromHistory = false
                        )
                    }

                    is SolveOutcome.NoMathDetected -> {
                        _screenState.value = ScannerScreenState.Error(
                            title = "No Math Question Detected",
                            message = outcome.reason,
                            retryPreviewState = currentPreview
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _screenState.value = ScannerScreenState.Error(
                    title = "Analysis Failed",
                    message = e.localizedMessage
                        ?: "Something went wrong while solving the image. Please try again.",
                    retryPreviewState = currentPreview
                )
            }
        }
    }

    fun openHistoryItem(solution: MathSolution) {
        _screenState.value = ScannerScreenState.Result(
            solution = solution,
            openedFromHistory = true
        )
    }

    fun deleteHistoryItem(id: Long) {
        viewModelScope.launch {
            historyRepository.deleteById(id)
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            historyRepository.clearAll()
        }
    }

    fun retryFromError() {
        val current = _screenState.value as? ScannerScreenState.Error
        _screenState.value = current?.retryPreviewState ?: ScannerScreenState.Home
    }

    fun startNewScan() {
        _screenState.value = ScannerScreenState.Home
    }

    fun showCameraUnavailableError() {
        _screenState.value = ScannerScreenState.Error(
            title = "Camera Unavailable",
            message = "No camera app was found on this device. Please use Upload Photo to pick an equation from your gallery."
        )
    }

    fun formatSolutionForClipboard(solution: MathSolution): String = buildString {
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

    companion object {
        fun provideFactory(historyRepository: MathHistoryRepository): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return ScannerViewModel(
                        aiRepository = PlaceholderAiRepository(),
                        historyRepository = historyRepository
                    ) as T
                }
            }
        }
    }
}
