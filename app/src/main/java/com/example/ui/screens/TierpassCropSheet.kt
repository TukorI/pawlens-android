package com.example.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.RotateLeft
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.passport.NormalizedCropRect
import com.example.data.passport.TierpassCropHelper
import com.example.data.privacy.ImageProcessingUtils
import com.example.ui.components.PawEyebrow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Interactive preview sheet shown right after picking a Tierpass photo so users can rotate
 * and crop directly to a vaccination sticker or data block before offline Tesseract OCR runs.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TierpassCropSheet(
    imageUri: Uri,
    onDismiss: () -> Unit,
    onScan: (rotationDegrees: Int, cropRect: NormalizedCropRect) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val defaultLoadError = stringResource(R.string.tierpass_crop_load_error)
    var basePreviewBitmap by remember(imageUri) { mutableStateOf<Bitmap?>(null) }
    var loadError by remember(imageUri) { mutableStateOf<String?>(null) }
    var rotationDegrees by remember(imageUri) { mutableIntStateOf(0) }
    var cropLeft by remember(imageUri) { mutableFloatStateOf(0f) }
    var cropRight by remember(imageUri) { mutableFloatStateOf(1f) }
    var cropTop by remember(imageUri) { mutableFloatStateOf(0f) }
    var cropBottom by remember(imageUri) { mutableFloatStateOf(1f) }

    LaunchedEffect(imageUri) {
        loadError = null
        val loaded = withContext(Dispatchers.IO) {
            runCatching {
                ImageProcessingUtils.decodeSampledOrientedBitmapOrThrow(
                    context = context,
                    uri = imageUri,
                    maxDimensionPx = 1024
                )
            }
        }
        loaded.onSuccess { bmp ->
            basePreviewBitmap = bmp
        }.onFailure { err ->
            loadError = err.message ?: defaultLoadError
        }
    }

    val rotatedPreview = remember(basePreviewBitmap, rotationDegrees) {
        val src = basePreviewBitmap ?: return@remember null
        val deg = TierpassCropHelper.normalizeRotationDegrees(rotationDegrees)
        if (deg == 0) {
            src
        } else {
            runCatching {
                TierpassCropHelper.rotateAndCrop(src, deg, NormalizedCropRect.FULL)
            }.getOrDefault(src)
        }
    }

    DisposableEffect(rotatedPreview, basePreviewBitmap) {
        val currentRotated = rotatedPreview
        val currentBase = basePreviewBitmap
        onDispose {
            if (currentRotated != null && currentRotated !== currentBase && !currentRotated.isRecycled) {
                currentRotated.recycle()
            }
        }
    }

    DisposableEffect(basePreviewBitmap) {
        val currentBase = basePreviewBitmap
        onDispose {
            if (currentBase != null && !currentBase.isRecycled) {
                currentBase.recycle()
            }
        }
    }

    val currentCrop = NormalizedCropRect(
        left = cropLeft,
        top = cropTop,
        right = cropRight,
        bottom = cropBottom
    ).sanitized()

    val frameColor = MaterialTheme.colorScheme.primary
    val scrimColor = MaterialTheme.colorScheme.scrim.copy(alpha = 0.56f)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("tierpass_crop_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PawEyebrow(text = stringResource(R.string.tierpass_crop_eyebrow))
            Text(
                text = stringResource(R.string.tierpass_crop_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = stringResource(R.string.tierpass_crop_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Preview Frame with Crop Overlay
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(250.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                val preview = rotatedPreview
                when {
                    loadError != null -> {
                        Text(
                            text = loadError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                    preview == null || preview.isRecycled -> {
                        CircularProgressIndicator(modifier = Modifier.size(32.dp))
                    }
                    else -> {
                        val imageAspect = (preview.width.toFloat() / preview.height.coerceAtLeast(1).toFloat())
                        BoxWithConstraints(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            val boxW = maxWidth
                            val boxH = maxHeight
                            val boxAspect = if (boxH.value > 0f) boxW.value / boxH.value else 1f
                            val imgModifier = if (imageAspect > boxAspect) {
                                Modifier.fillMaxWidth()
                            } else {
                                Modifier.fillMaxSize()
                            }
                            Box(
                                modifier = imgModifier,
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    bitmap = preview.asImageBitmap(),
                                    contentDescription = stringResource(R.string.tierpass_crop_preview_cd),
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    // Fit rectangle inside Canvas matching ContentScale.Fit
                                    val fitScale = minOf(size.width / preview.width, size.height / preview.height)
                                    val drawW = preview.width * fitScale
                                    val drawH = preview.height * fitScale
                                    val offX = (size.width - drawW) / 2f
                                    val offY = (size.height - drawH) / 2f

                                    val cLeft = offX + currentCrop.left * drawW
                                    val cTop = offY + currentCrop.top * drawH
                                    val cRight = offX + currentCrop.right * drawW
                                    val cBottom = offY + currentCrop.bottom * drawH

                                    // Dim outside selected crop region
                                    drawRect(scrimColor, Offset(offX, offY), Size(drawW, cTop - offY))
                                    drawRect(scrimColor, Offset(offX, cBottom), Size(drawW, offY + drawH - cBottom))
                                    drawRect(scrimColor, Offset(offX, cTop), Size(cLeft - offX, cBottom - cTop))
                                    drawRect(scrimColor, Offset(cRight, cTop), Size(offX + drawW - cRight, cBottom - cTop))

                                    // Crisp selection border & corner ticks
                                    drawRect(
                                        color = frameColor,
                                        topLeft = Offset(cLeft, cTop),
                                        size = Size((cRight - cLeft).coerceAtLeast(1f), (cBottom - cTop).coerceAtLeast(1f)),
                                        style = Stroke(width = 2.5.dp.toPx())
                                    )
                                    drawRect(
                                        color = Color.White.copy(alpha = 0.8f),
                                        topLeft = Offset(cLeft, cTop),
                                        size = Size((cRight - cLeft).coerceAtLeast(1f), (cBottom - cTop).coerceAtLeast(1f)),
                                        style = Stroke(width = 1.dp.toPx())
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Rotation controls
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = { rotationDegrees = TierpassCropHelper.normalizeRotationDegrees(rotationDegrees - 90) },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("tierpass_rotate_left_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.RotateLeft, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.tierpass_rotate_left))
                }
                OutlinedButton(
                    onClick = { rotationDegrees = TierpassCropHelper.normalizeRotationDegrees(rotationDegrees + 90) },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("tierpass_rotate_right_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.RotateRight, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.tierpass_rotate_right))
                }
                TextButton(
                    onClick = {
                        rotationDegrees = 0
                        cropLeft = 0f
                        cropRight = 1f
                        cropTop = 0f
                        cropBottom = 1f
                    },
                    modifier = Modifier.testTag("tierpass_crop_reset_button")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.tierpass_crop_reset))
                }
            }

            // Quick crop presets
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val isFull = currentCrop.isFullImage
                FilterChip(
                    selected = isFull,
                    onClick = {
                        cropLeft = 0f; cropRight = 1f; cropTop = 0f; cropBottom = 1f
                    },
                    label = { Text(stringResource(R.string.tierpass_crop_preset_full)) }
                )
                FilterChip(
                    selected = !isFull && cropTop < 0.05f && cropBottom in 0.48f..0.58f,
                    onClick = {
                        cropLeft = 0.04f; cropRight = 0.96f; cropTop = 0.02f; cropBottom = 0.52f
                    },
                    label = { Text(stringResource(R.string.tierpass_crop_preset_top)) }
                )
                FilterChip(
                    selected = !isFull && cropTop in 0.42f..0.52f && cropBottom > 0.93f,
                    onClick = {
                        cropLeft = 0.04f; cropRight = 0.96f; cropTop = 0.48f; cropBottom = 0.98f
                    },
                    label = { Text(stringResource(R.string.tierpass_crop_preset_bottom)) }
                )
                FilterChip(
                    selected = !isFull && cropTop in 0.2f..0.3f && cropBottom in 0.7f..0.8f,
                    onClick = {
                        cropLeft = 0.08f; cropRight = 0.92f; cropTop = 0.25f; cropBottom = 0.75f
                    },
                    label = { Text(stringResource(R.string.tierpass_crop_preset_center)) }
                )
            }

            // Accessible crop sliders (horizontal + vertical range)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.Crop, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                    Text(
                        text = stringResource(R.string.tierpass_crop_horizontal_label),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                RangeSlider(
                    value = cropLeft..cropRight,
                    onValueChange = { range ->
                        if (range.endInclusive - range.start >= NormalizedCropRect.MIN_SIDE_FRACTION) {
                            cropLeft = range.start
                            cropRight = range.endInclusive
                        }
                    },
                    valueRange = 0f..1f,
                    modifier = Modifier.testTag("tierpass_crop_slider_x")
                )

                Text(
                    text = stringResource(R.string.tierpass_crop_vertical_label),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                RangeSlider(
                    value = cropTop..cropBottom,
                    onValueChange = { range ->
                        if (range.endInclusive - range.start >= NormalizedCropRect.MIN_SIDE_FRACTION) {
                            cropTop = range.start
                            cropBottom = range.endInclusive
                        }
                    },
                    valueRange = 0f..1f,
                    modifier = Modifier.testTag("tierpass_crop_slider_y")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onScan(rotationDegrees, NormalizedCropRect.FULL) },
                    enabled = loadError == null,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tierpass_scan_full_button")
                ) {
                    Text(stringResource(R.string.tierpass_scan_full), maxLines = 1)
                }
                Button(
                    onClick = { onScan(rotationDegrees, currentCrop) },
                    enabled = loadError == null,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tierpass_scan_cropped_button")
                ) {
                    Icon(Icons.Default.DocumentScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        stringResource(
                            if (currentCrop.isFullImage) R.string.tierpass_scan_now else R.string.tierpass_scan_crop_action
                        ),
                        maxLines = 1
                    )
                }
            }
        }
    }
}
