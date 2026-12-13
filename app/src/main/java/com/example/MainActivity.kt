package com.example

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.AppDatabase
import com.example.data.local.MathHistoryRepository
import com.example.ui.ScannerScreenState
import com.example.ui.ScannerViewModel
import com.example.ui.components.AuraTopBar
import com.example.ui.screens.ErrorScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.PreviewScreen
import com.example.ui.screens.ProcessingScreen
import com.example.ui.screens.ResultScreen
import com.example.ui.theme.AuraCyan
import com.example.ui.theme.AuraViolet
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.XAuraScannerTheme
import com.example.util.ImageProcessing
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )

        val database = AppDatabase.getInstance(applicationContext)
        val historyRepository = MathHistoryRepository(database.mathHistoryDao())

        setContent {
            XAuraScannerTheme {
                val viewModel: ScannerViewModel = viewModel(
                    factory = ScannerViewModel.provideFactory(historyRepository)
                )
                XAuraScannerApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun XAuraScannerApp(viewModel: ScannerViewModel) {
    val context = LocalContext.current
    val screenState by viewModel.screenState.collectAsStateWithLifecycle()
    val recentHistory by viewModel.recentHistory.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            viewModel.onImageSelected(context, uri)
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.onImageSelected(context, uri)
        }
    }

    val launchCamera: () -> Unit = {
        try {
            val uri = ImageProcessing.createCameraCaptureUri(context)
            pendingCameraUri = uri
            cameraLauncher.launch(uri)
        } catch (_: ActivityNotFoundException) {
            viewModel.showCameraUnavailableError()
        }
    }

    val launchGallery: () -> Unit = {
        photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .drawBehind {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            AuraCyan.copy(alpha = 0.14f),
                            AuraViolet.copy(alpha = 0.06f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.25f, 0f),
                        radius = size.width * 0.95f
                    )
                )
            }
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                AuraTopBar(
                    onNewScanClick = {
                        if (screenState is ScannerScreenState.Home) {
                            launchCamera()
                        } else {
                            viewModel.startNewScan()
                        }
                    }
                )
            }
        ) { innerPadding ->
            AnimatedContent(
                targetState = screenState,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                label = "scanner_screen_transition"
            ) { state ->
                when (state) {
                    is ScannerScreenState.Home -> {
                        HomeScreen(
                            recentHistory = recentHistory,
                            onScanQuestionClick = launchCamera,
                            onUploadPhotoClick = launchGallery,
                            onOpenHistoryItem = viewModel::openHistoryItem,
                            onDeleteHistoryItem = viewModel::deleteHistoryItem,
                            onClearHistory = viewModel::clearHistory
                        )
                    }

                    is ScannerScreenState.Preview -> {
                        PreviewScreen(
                            state = state,
                            onRotateLeft = viewModel::rotateLeft,
                            onRotateRight = viewModel::rotateRight,
                            onResetCrop = viewModel::resetCrop,
                            onCropChange = viewModel::updateCropRect,
                            onSolveMath = viewModel::solveCurrentImage,
                            onBack = viewModel::startNewScan
                        )
                    }

                    is ScannerScreenState.Processing -> {
                        ProcessingScreen(
                            state = state,
                            onCancel = viewModel::startNewScan
                        )
                    }

                    is ScannerScreenState.Result -> {
                        ResultScreen(
                            solution = state.solution,
                            onCopySolution = { solution ->
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                val formatted = viewModel.formatSolutionForClipboard(solution)
                                clipboard.setPrimaryClip(ClipData.newPlainText("X AURA Solution", formatted))
                                scope.launch {
                                    snackbarHostState.showSnackbar(
                                        context.getString(R.string.copied_feedback)
                                    )
                                }
                            },
                            onScanAnother = viewModel::startNewScan
                        )
                    }

                    is ScannerScreenState.Error -> {
                        ErrorScreen(
                            state = state,
                            onRetry = viewModel::retryFromError,
                            onNewScan = viewModel::startNewScan
                        )
                    }
                }
            }
        }
    }
}
