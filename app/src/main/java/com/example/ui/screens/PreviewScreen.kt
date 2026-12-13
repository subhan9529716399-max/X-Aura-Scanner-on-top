package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.RotateLeft
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CropFree
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.ScannerScreenState
import com.example.ui.theme.AuraCyan
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.TextSecondary
import com.example.util.ImageProcessing
import com.example.util.NormalizedCropRect
import kotlin.math.hypot

private enum class DragHandle {
    TOP_LEFT,
    TOP_RIGHT,
    BOTTOM_LEFT,
    BOTTOM_RIGHT,
    CENTER
}

@Composable
fun PreviewScreen(
    state: ScannerScreenState.Preview,
    onRotateLeft: () -> Unit,
    onRotateRight: () -> Unit,
    onResetCrop: () -> Unit,
    onCropChange: (NormalizedCropRect) -> Unit,
    onSolveMath: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val displayBitmap = remember(state.sourceBitmap, state.rotationDegrees) {
        if (state.rotationDegrees % 360 == 0) {
            state.sourceBitmap
        } else {
            ImageProcessing.rotateBitmap(state.sourceBitmap, state.rotationDegrees.toFloat())
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Text(
                text = stringResource(R.string.preview_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.preview_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Interactive image + crop frame container
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(ObsidianSurface),
                contentAlignment = Alignment.Center
            ) {
                val aspectRatio = displayBitmap.width.toFloat() / displayBitmap.height.coerceAtLeast(1).toFloat()
                val containerWidth = maxWidth
                val containerHeight = maxHeight
                val boxRatio = containerWidth / containerHeight

                val imageWidthDp = if (aspectRatio > boxRatio) containerWidth else containerHeight * aspectRatio
                val imageHeightDp = if (aspectRatio > boxRatio) containerWidth / aspectRatio else containerHeight

                Box(
                    modifier = Modifier.size(width = imageWidthDp, height = imageHeightDp)
                ) {
                    Image(
                        bitmap = displayBitmap.asImageBitmap(),
                        contentDescription = "Captured math question preview",
                        contentScale = ContentScale.FillBounds,
                        modifier = Modifier.fillMaxSize()
                    )

                    CropOverlay(
                        cropRect = state.cropRect,
                        onCropChange = onCropChange,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Rotate & Crop Reset controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PreviewToolButton(
                    icon = Icons.AutoMirrored.Rounded.RotateLeft,
                    label = stringResource(R.string.action_rotate_left),
                    onClick = onRotateLeft,
                    testTag = "rotate_left_button",
                    modifier = Modifier.weight(1f)
                )
                PreviewToolButton(
                    icon = Icons.AutoMirrored.Rounded.RotateRight,
                    label = stringResource(R.string.action_rotate_right),
                    onClick = onRotateRight,
                    testTag = "rotate_right_button",
                    modifier = Modifier.weight(1f)
                )
                PreviewToolButton(
                    icon = Icons.Rounded.CropFree,
                    label = stringResource(R.string.action_reset_crop),
                    onClick = onResetCrop,
                    testTag = "reset_crop_button",
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Button(
                onClick = onSolveMath,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .padding(bottom = 6.dp)
                    .testTag("solve_math_button"),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AuraCyan,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.action_solve_math),
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }
}

@Composable
private fun PreviewToolButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    FilledTonalButton(
        onClick = onClick,
        modifier = modifier
            .height(50.dp)
            .testTag(testTag),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = ObsidianSurfaceHigh,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        border = BorderStroke(1.dp, BorderSubtle),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = AuraCyan,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1
        )
    }
}

@Composable
private fun CropOverlay(
    cropRect: NormalizedCropRect,
    onCropChange: (NormalizedCropRect) -> Unit,
    modifier: Modifier = Modifier
) {
    var activeHandle by remember { mutableStateOf<DragHandle?>(null) }
    var currentRect by remember(cropRect) { mutableStateOf(cropRect) }

    Canvas(
        modifier = modifier.pointerInput(Unit) {
            detectDragGestures(
                onDragStart = { startOffset ->
                    val w = size.width.toFloat().coerceAtLeast(1f)
                    val h = size.height.toFloat().coerceAtLeast(1f)
                    val tl = Offset(currentRect.left * w, currentRect.top * h)
                    val tr = Offset(currentRect.right * w, currentRect.top * h)
                    val bl = Offset(currentRect.left * w, currentRect.bottom * h)
                    val br = Offset(currentRect.right * w, currentRect.bottom * h)
                    val hitRadius = 64f
                    activeHandle = when {
                        hypot(startOffset.x - tl.x, startOffset.y - tl.y) <= hitRadius -> DragHandle.TOP_LEFT
                        hypot(startOffset.x - tr.x, startOffset.y - tr.y) <= hitRadius -> DragHandle.TOP_RIGHT
                        hypot(startOffset.x - bl.x, startOffset.y - bl.y) <= hitRadius -> DragHandle.BOTTOM_LEFT
                        hypot(startOffset.x - br.x, startOffset.y - br.y) <= hitRadius -> DragHandle.BOTTOM_RIGHT
                        startOffset.x in tl.x..tr.x && startOffset.y in tl.y..bl.y -> DragHandle.CENTER
                        else -> null
                    }
                },
                onDragEnd = { activeHandle = null },
                onDragCancel = { activeHandle = null },
                onDrag = { change, dragAmount ->
                    val handle = activeHandle ?: return@detectDragGestures
                    change.consume()
                    val w = size.width.toFloat().coerceAtLeast(1f)
                    val h = size.height.toFloat().coerceAtLeast(1f)
                    val dx = dragAmount.x / w
                    val dy = dragAmount.y / h
                    val minSize = 0.14f

                    val updated = when (handle) {
                        DragHandle.TOP_LEFT -> currentRect.copy(
                            left = (currentRect.left + dx).coerceIn(0f, currentRect.right - minSize),
                            top = (currentRect.top + dy).coerceIn(0f, currentRect.bottom - minSize)
                        )
                        DragHandle.TOP_RIGHT -> currentRect.copy(
                            right = (currentRect.right + dx).coerceIn(currentRect.left + minSize, 1f),
                            top = (currentRect.top + dy).coerceIn(0f, currentRect.bottom - minSize)
                        )
                        DragHandle.BOTTOM_LEFT -> currentRect.copy(
                            left = (currentRect.left + dx).coerceIn(0f, currentRect.right - minSize),
                            bottom = (currentRect.bottom + dy).coerceIn(currentRect.top + minSize, 1f)
                        )
                        DragHandle.BOTTOM_RIGHT -> currentRect.copy(
                            right = (currentRect.right + dx).coerceIn(currentRect.left + minSize, 1f),
                            bottom = (currentRect.bottom + dy).coerceIn(currentRect.top + minSize, 1f)
                        )
                        DragHandle.CENTER -> {
                            val boxW = currentRect.right - currentRect.left
                            val boxH = currentRect.bottom - currentRect.top
                            val newLeft = (currentRect.left + dx).coerceIn(0f, 1f - boxW)
                            val newTop = (currentRect.top + dy).coerceIn(0f, 1f - boxH)
                            NormalizedCropRect(
                                left = newLeft,
                                top = newTop,
                                right = newLeft + boxW,
                                bottom = newTop + boxH
                            )
                        }
                    }
                    currentRect = updated
                    onCropChange(updated)
                }
            )
        }
    ) {
        val left = currentRect.left * size.width
        val top = currentRect.top * size.height
        val right = currentRect.right * size.width
        val bottom = currentRect.bottom * size.height
        val scrimColor = Color.Black.copy(alpha = 0.56f)

        // Dim outside the crop box
        drawRect(color = scrimColor, topLeft = Offset.Zero, size = Size(size.width, top))
        drawRect(color = scrimColor, topLeft = Offset(0f, bottom), size = Size(size.width, size.height - bottom))
        drawRect(color = scrimColor, topLeft = Offset(0f, top), size = Size(left, bottom - top))
        drawRect(color = scrimColor, topLeft = Offset(right, top), size = Size(size.width - right, bottom - top))

        // Crisp cyan crop border
        drawRect(
            color = AuraCyan,
            topLeft = Offset(left, top),
            size = Size(right - left, bottom - top),
            style = Stroke(width = 2.5.dp.toPx())
        )

        // Subtle rule-of-thirds grid lines
        val thirdW = (right - left) / 3f
        val thirdH = (bottom - top) / 3f
        for (i in 1..2) {
            drawLine(
                color = Color.White.copy(alpha = 0.25f),
                start = Offset(left + thirdW * i, top),
                end = Offset(left + thirdW * i, bottom),
                strokeWidth = 1.dp.toPx()
            )
            drawLine(
                color = Color.White.copy(alpha = 0.25f),
                start = Offset(left, top + thirdH * i),
                end = Offset(right, top + thirdH * i),
                strokeWidth = 1.dp.toPx()
            )
        }

        // Corner grab handles
        val handleRadius = 8.dp.toPx()
        listOf(
            Offset(left, top),
            Offset(right, top),
            Offset(left, bottom),
            Offset(right, bottom)
        ).forEach { corner ->
            drawCircle(color = AuraCyan, radius = handleRadius, center = corner)
            drawCircle(color = Color.White, radius = handleRadius * 0.45f, center = corner)
        }
    }
}
