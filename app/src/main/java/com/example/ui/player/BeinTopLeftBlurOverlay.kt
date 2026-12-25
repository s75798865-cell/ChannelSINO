package com.example.ui.player

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Rect
import android.view.TextureView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.ui.viewmodel.AspectRatioMode
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * Real-time frosted blur overlay anchored strictly to the physical top-right corner of the
 * rendered video frame across inline, split-screen, and fullscreen layouts.
 *
 * Uses TextureView downscaled frame sampling + multi-pass separable box blur with feathered
 * left/bottom edges so broadcast logos/score bugs in the top-right corner of beIN Sports
 * channels are smoothly obscured without harsh borders or blocking touch/D-pad events.
 */
@Composable
fun BeinTopLeftBlurOverlay(
    textureViewProvider: () -> TextureView?,
    videoAspectRatio: Float,
    aspectRatioMode: AspectRatioMode,
    isPlaying: Boolean,
    widthFraction: Float = 0.045f,
    heightFraction: Float = 0.055f,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current

    // Sample dimensions kept small for near-zero CPU/GPU overhead
    val sampleFullW = 200
    val sampleFullH = 112
    val blurCropW = 16
    val blurCropH = 10

    var blurredFrame by remember { mutableStateOf<ImageBitmap?>(null) }
    var frameTick by remember { mutableIntStateOf(0) }

    val safeVideoAr = if (videoAspectRatio.isFinite() && videoAspectRatio > 0.2f) {
        videoAspectRatio
    } else {
        16f / 9f
    }

    BoxWithConstraints(
        contentAlignment = AbsoluteAlignment.TopLeft,
        modifier = modifier.fillMaxSize()
    ) {
        val containerW = with(density) { maxWidth.toPx() }
        val containerH = with(density) { maxHeight.toPx() }
        if (containerW <= 1f || containerH <= 1f) return@BoxWithConstraints

        val containerAr = containerW / containerH

        // Compute the visible video rectangle inside the container and the corresponding
        // normalized crop region inside the underlying TextureView.
        val (videoLeft, videoTop, videoW, videoH, srcLeftFrac, srcTopFrac, srcWFrac, srcHFrac) = remember(
            containerW,
            containerH,
            safeVideoAr,
            aspectRatioMode
        ) {
            when (aspectRatioMode) {
                AspectRatioMode.FILL -> {
                    VideoBlurBounds(
                        videoLeft = 0f,
                        videoTop = 0f,
                        videoW = containerW,
                        videoH = containerH,
                        srcLeftFrac = 0f,
                        srcTopFrac = 0f,
                        srcWFrac = widthFraction,
                        srcHFrac = heightFraction
                    )
                }

                AspectRatioMode.FIT -> {
                    val vW: Float
                    val vH: Float
                    if (containerAr > safeVideoAr) {
                        vH = containerH
                        vW = containerH * safeVideoAr
                    } else {
                        vW = containerW
                        vH = containerW / safeVideoAr
                    }
                    VideoBlurBounds(
                        videoLeft = (containerW - vW) / 2f,
                        videoTop = (containerH - vH) / 2f,
                        videoW = vW,
                        videoH = vH,
                        srcLeftFrac = 0f,
                        srcTopFrac = 0f,
                        srcWFrac = widthFraction,
                        srcHFrac = heightFraction
                    )
                }

                AspectRatioMode.ZOOM -> {
                    val visibleLeftFrac: Float
                    val visibleTopFrac: Float
                    val visibleWFrac: Float
                    val visibleHFrac: Float
                    if (containerAr > safeVideoAr) {
                        val texH = containerW / safeVideoAr
                        visibleWFrac = 1f
                        visibleHFrac = (containerH / texH).coerceIn(0.1f, 1f)
                        visibleLeftFrac = 0f
                        visibleTopFrac = ((1f - visibleHFrac) / 2f).coerceIn(0f, 0.45f)
                    } else {
                        val texW = containerH * safeVideoAr
                        visibleWFrac = (containerW / texW).coerceIn(0.1f, 1f)
                        visibleHFrac = 1f
                        visibleLeftFrac = ((1f - visibleWFrac) / 2f).coerceIn(0f, 0.45f)
                        visibleTopFrac = 0f
                    }
                    val cropWFrac = visibleWFrac * widthFraction
                    val cropHFrac = visibleHFrac * heightFraction
                    VideoBlurBounds(
                        videoLeft = 0f,
                        videoTop = 0f,
                        videoW = containerW,
                        videoH = containerH,
                        srcLeftFrac = visibleLeftFrac,
                        srcTopFrac = visibleTopFrac,
                        srcWFrac = cropWFrac,
                        srcHFrac = cropHFrac
                    )
                }
            }
        }

        val blurPxW = (videoW * widthFraction).coerceAtLeast(1f)
        val blurPxH = (videoH * heightFraction).coerceAtLeast(1f)
        val overlayLeftPx = videoLeft

        val blurDpW = with(density) { blurPxW.toDp() }
        val blurDpH = with(density) { blurPxH.toDp() }

        LaunchedEffect(srcLeftFrac, srcTopFrac, srcWFrac, srcHFrac, isPlaying) {
            val fullSample = try {
                Bitmap.createBitmap(sampleFullW, sampleFullH, Bitmap.Config.ARGB_8888)
            } catch (_: Throwable) {
                null
            } ?: return@LaunchedEffect

            val cropBitmap = try {
                Bitmap.createBitmap(blurCropW, blurCropH, Bitmap.Config.ARGB_8888)
            } catch (_: Throwable) {
                fullSample.recycle()
                null
            } ?: return@LaunchedEffect

            val cropCanvas = Canvas(cropBitmap)
            val srcRect = Rect()
            val dstRect = Rect(0, 0, blurCropW, blurCropH)
            val pixels = IntArray(blurCropW * blurCropH)
            val scratch = IntArray(blurCropW * blurCropH)

            try {
                while (true) {
                    val tv = textureViewProvider()
                    if (tv != null && tv.isAvailable && tv.width > 0 && tv.height > 0) {
                        val captured = try {
                            tv.getBitmap(fullSample)
                        } catch (_: Throwable) {
                            null
                        }
                        if (captured != null) {
                            val sx = (srcLeftFrac * sampleFullW).roundToInt().coerceIn(0, sampleFullW - 2)
                            val sy = (srcTopFrac * sampleFullH).roundToInt().coerceIn(0, sampleFullH - 2)
                            val sw = (srcWFrac * sampleFullW).roundToInt().coerceIn(2, sampleFullW - sx)
                            val sh = (srcHFrac * sampleFullH).roundToInt().coerceIn(2, sampleFullH - sy)
                            srcRect.set(sx, sy, sx + sw, sy + sh)

                            cropCanvas.drawBitmap(captured, srcRect, dstRect, null)
                            cropBitmap.getPixels(pixels, 0, blurCropW, 0, 0, blurCropW, blurCropH)
                            applyMultiPassBoxBlur(
                                pixels = pixels,
                                scratch = scratch,
                                width = blurCropW,
                                height = blurCropH,
                                radius = 4,
                                passes = 3
                            )
                            val outBmp = Bitmap.createBitmap(blurCropW, blurCropH, Bitmap.Config.ARGB_8888)
                            outBmp.setPixels(pixels, 0, blurCropW, 0, 0, blurCropW, blurCropH)
                            blurredFrame = outBmp.asImageBitmap()
                            frameTick++
                        }
                    }
                    delay(if (isPlaying) 90L else 350L)
                }
            } finally {
                fullSample.recycle()
                cropBitmap.recycle()
            }
        }

        Box(
            modifier = Modifier
                .absoluteOffset { IntOffset(overlayLeftPx.roundToInt(), videoTop.roundToInt()) }
                .width(blurDpW)
                .height(blurDpH)
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                .drawWithContent {
                    drawContent()
                    // Feather right edge softly so there is no sharp vertical seam
                    drawRect(
                        brush = Brush.horizontalGradient(
                            0.0f to Color.Black,
                            0.82f to Color.Black,
                            1.0f to Color.Transparent
                        ),
                        blendMode = BlendMode.DstIn
                    )
                    // Feather bottom edge softly so there is no sharp horizontal seam
                    drawRect(
                        brush = Brush.verticalGradient(
                            0.0f to Color.Black,
                            0.78f to Color.Black,
                            1.0f to Color.Transparent
                        ),
                        blendMode = BlendMode.DstIn
                    )
                }
                .testTag("bein_top_left_blur_overlay")
        ) {
            // Read frameTick so Canvas updates cleanly with each new blurred frame
            val currentFrame = if (frameTick >= 0) blurredFrame else null
            Canvas(modifier = Modifier.fillMaxSize()) {
                val dstW = size.width.roundToInt().coerceAtLeast(1)
                val dstH = size.height.roundToInt().coerceAtLeast(1)
                if (currentFrame != null) {
                    drawImage(
                        image = currentFrame,
                        dstSize = IntSize(dstW, dstH),
                        filterQuality = FilterQuality.High
                    )
                    // Subtle frosted tint keeps corner smoothly obscured even on bright white flashes
                    drawRect(color = Color.Black.copy(alpha = 0.22f))
                } else {
                    // Opaque frosted privacy veil before the first video frame is available
                    drawRect(color = Color(0xE00D0D14))
                }
            }
        }
    }
}

/**
 * Real-time circular frosted blur overlay anchored to the "SA" circular watermark
 * visible in the lower-left area of beIN Sports Server 2 (sans7) streams.
 * Coordinates derived from screenshot measurements (center X=7.8%, Y=86.5% of the 16:9 frame).
 */
@Composable
fun BeinSaCircleBlurOverlay(
    textureViewProvider: () -> TextureView?,
    videoAspectRatio: Float,
    aspectRatioMode: AspectRatioMode,
    isPlaying: Boolean,
    centerXFrac: Float = 0.078f,
    centerYFrac: Float = 0.865f,
    diameterHFrac: Float = 0.132f,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current

    val sampleFullW = 200
    val sampleFullH = 112
    val blurCropSize = 18

    var blurredFrame by remember { mutableStateOf<ImageBitmap?>(null) }
    var frameTick by remember { mutableIntStateOf(0) }

    val safeVideoAr = if (videoAspectRatio.isFinite() && videoAspectRatio > 0.2f) {
        videoAspectRatio
    } else {
        16f / 9f
    }

    BoxWithConstraints(
        contentAlignment = AbsoluteAlignment.TopLeft,
        modifier = modifier.fillMaxSize()
    ) {
        val containerW = with(density) { maxWidth.toPx() }
        val containerH = with(density) { maxHeight.toPx() }
        if (containerW <= 1f || containerH <= 1f) return@BoxWithConstraints

        val containerAr = containerW / containerH

        val (overlayLeftPx, overlayTopPx, diameterPx, srcLeftFrac, srcTopFrac, srcWFrac, srcHFrac) = remember(
            containerW,
            containerH,
            safeVideoAr,
            aspectRatioMode,
            centerXFrac,
            centerYFrac,
            diameterHFrac
        ) {
            val vLeft: Float
            val vTop: Float
            val vW: Float
            val vH: Float
            val visLeft: Float
            val visTop: Float
            val visW: Float
            val visH: Float

            when (aspectRatioMode) {
                AspectRatioMode.FILL -> {
                    vLeft = 0f; vTop = 0f; vW = containerW; vH = containerH
                    visLeft = 0f; visTop = 0f; visW = 1f; visH = 1f
                }
                AspectRatioMode.FIT -> {
                    if (containerAr > safeVideoAr) {
                        vH = containerH
                        vW = containerH * safeVideoAr
                    } else {
                        vW = containerW
                        vH = containerW / safeVideoAr
                    }
                    vLeft = (containerW - vW) / 2f
                    vTop = (containerH - vH) / 2f
                    visLeft = 0f; visTop = 0f; visW = 1f; visH = 1f
                }
                AspectRatioMode.ZOOM -> {
                    vLeft = 0f; vTop = 0f; vW = containerW; vH = containerH
                    if (containerAr > safeVideoAr) {
                        val texH = containerW / safeVideoAr
                        visW = 1f
                        visH = (containerH / texH).coerceIn(0.1f, 1f)
                        visLeft = 0f
                        visTop = ((1f - visH) / 2f).coerceIn(0f, 0.45f)
                    } else {
                        val texW = containerH * safeVideoAr
                        visW = (containerW / texW).coerceIn(0.1f, 1f)
                        visH = 1f
                        visLeft = ((1f - visW) / 2f).coerceIn(0f, 0.45f)
                        visTop = 0f
                    }
                }
            }

            val texHOnScreen = vH / visH
            val texWOnScreen = vW / visW
            val dPx = (texHOnScreen * diameterHFrac).coerceAtLeast(12f)
            val cxPx = vLeft + ((centerXFrac - visLeft) / visW) * vW
            val cyPx = vTop + ((centerYFrac - visTop) / visH) * vH

            val sW = (dPx / texWOnScreen).coerceIn(0.02f, 0.25f)
            val sH = (dPx / texHOnScreen).coerceIn(0.02f, 0.30f)
            val sL = (centerXFrac - sW / 2f).coerceIn(0f, 1f - sW)
            val sT = (centerYFrac - sH / 2f).coerceIn(0f, 1f - sH)

            CircleBlurBounds(
                overlayLeftPx = cxPx - dPx / 2f,
                overlayTopPx = cyPx - dPx / 2f,
                diameterPx = dPx,
                srcLeftFrac = sL,
                srcTopFrac = sT,
                srcWFrac = sW,
                srcHFrac = sH
            )
        }

        val diameterDp = with(density) { diameterPx.toDp() }

        LaunchedEffect(srcLeftFrac, srcTopFrac, srcWFrac, srcHFrac, isPlaying) {
            val fullSample = try {
                Bitmap.createBitmap(sampleFullW, sampleFullH, Bitmap.Config.ARGB_8888)
            } catch (_: Throwable) {
                null
            } ?: return@LaunchedEffect

            val cropBitmap = try {
                Bitmap.createBitmap(blurCropSize, blurCropSize, Bitmap.Config.ARGB_8888)
            } catch (_: Throwable) {
                fullSample.recycle()
                null
            } ?: return@LaunchedEffect

            val cropCanvas = Canvas(cropBitmap)
            val srcRect = Rect()
            val dstRect = Rect(0, 0, blurCropSize, blurCropSize)
            val pixels = IntArray(blurCropSize * blurCropSize)
            val scratch = IntArray(blurCropSize * blurCropSize)

            try {
                while (true) {
                    val tv = textureViewProvider()
                    if (tv != null && tv.isAvailable && tv.width > 0 && tv.height > 0) {
                        val captured = try {
                            tv.getBitmap(fullSample)
                        } catch (_: Throwable) {
                            null
                        }
                        if (captured != null) {
                            val sx = (srcLeftFrac * sampleFullW).roundToInt().coerceIn(0, sampleFullW - 2)
                            val sy = (srcTopFrac * sampleFullH).roundToInt().coerceIn(0, sampleFullH - 2)
                            val sw = (srcWFrac * sampleFullW).roundToInt().coerceIn(2, sampleFullW - sx)
                            val sh = (srcHFrac * sampleFullH).roundToInt().coerceIn(2, sampleFullH - sy)
                            srcRect.set(sx, sy, sx + sw, sy + sh)

                            cropCanvas.drawBitmap(captured, srcRect, dstRect, null)
                            cropBitmap.getPixels(pixels, 0, blurCropSize, 0, 0, blurCropSize, blurCropSize)
                            applyMultiPassBoxBlur(
                                pixels = pixels,
                                scratch = scratch,
                                width = blurCropSize,
                                height = blurCropSize,
                                radius = 5,
                                passes = 3
                            )
                            val outBmp = Bitmap.createBitmap(blurCropSize, blurCropSize, Bitmap.Config.ARGB_8888)
                            outBmp.setPixels(pixels, 0, blurCropSize, 0, 0, blurCropSize, blurCropSize)
                            blurredFrame = outBmp.asImageBitmap()
                            frameTick++
                        }
                    }
                    delay(if (isPlaying) 90L else 350L)
                }
            } finally {
                fullSample.recycle()
                cropBitmap.recycle()
            }
        }

        Box(
            modifier = Modifier
                .absoluteOffset { IntOffset(overlayLeftPx.roundToInt(), overlayTopPx.roundToInt()) }
                .width(diameterDp)
                .height(diameterDp)
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                .drawWithContent {
                    drawContent()
                    // Smooth circular radial feather so the blur blends invisibly into the video
                    drawRect(
                        brush = Brush.radialGradient(
                            0.0f to Color.Black,
                            0.72f to Color.Black,
                            1.0f to Color.Transparent
                        ),
                        blendMode = BlendMode.DstIn
                    )
                }
                .testTag("bein_sa_circle_blur_overlay")
        ) {
            val currentFrame = if (frameTick >= 0) blurredFrame else null
            Canvas(modifier = Modifier.fillMaxSize()) {
                val dstW = size.width.roundToInt().coerceAtLeast(1)
                val dstH = size.height.roundToInt().coerceAtLeast(1)
                if (currentFrame != null) {
                    drawImage(
                        image = currentFrame,
                        dstSize = IntSize(dstW, dstH),
                        filterQuality = FilterQuality.High
                    )
                    drawRect(color = Color.Black.copy(alpha = 0.24f))
                } else {
                    drawRect(color = Color(0xCC0D0D14))
                }
            }
        }
    }
}

private data class CircleBlurBounds(
    val overlayLeftPx: Float,
    val overlayTopPx: Float,
    val diameterPx: Float,
    val srcLeftFrac: Float,
    val srcTopFrac: Float,
    val srcWFrac: Float,
    val srcHFrac: Float
)

private data class VideoBlurBounds(
    val videoLeft: Float,
    val videoTop: Float,
    val videoW: Float,
    val videoH: Float,
    val srcLeftFrac: Float,
    val srcTopFrac: Float,
    val srcWFrac: Float,
    val srcHFrac: Float
)

/**
 * Fast separable multi-pass box blur with edge clamping.
 * 3 passes approximate a smooth Gaussian blur while keeping logos and text completely unreadable.
 */
private fun applyMultiPassBoxBlur(
    pixels: IntArray,
    scratch: IntArray,
    width: Int,
    height: Int,
    radius: Int,
    passes: Int
) {
    val window = radius * 2 + 1
    repeat(passes) {
        // Horizontal pass -> scratch
        for (y in 0 until height) {
            val rowOffset = y * width
            var rSum = 0
            var gSum = 0
            var bSum = 0

            for (dx in -radius..radius) {
                val c = pixels[rowOffset + dx.coerceIn(0, width - 1)]
                rSum += (c shr 16) and 0xFF
                gSum += (c shr 8) and 0xFF
                bSum += c and 0xFF
            }

            for (x in 0 until width) {
                val r = rSum / window
                val g = gSum / window
                val b = bSum / window
                scratch[rowOffset + x] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b

                val outC = pixels[rowOffset + (x - radius).coerceIn(0, width - 1)]
                val inC = pixels[rowOffset + (x + radius + 1).coerceIn(0, width - 1)]
                rSum += ((inC shr 16) and 0xFF) - ((outC shr 16) and 0xFF)
                gSum += ((inC shr 8) and 0xFF) - ((outC shr 8) and 0xFF)
                bSum += (inC and 0xFF) - (outC and 0xFF)
            }
        }

        // Vertical pass -> pixels
        for (x in 0 until width) {
            var rSum = 0
            var gSum = 0
            var bSum = 0

            for (dy in -radius..radius) {
                val c = scratch[dy.coerceIn(0, height - 1) * width + x]
                rSum += (c shr 16) and 0xFF
                gSum += (c shr 8) and 0xFF
                bSum += c and 0xFF
            }

            for (y in 0 until height) {
                val r = rSum / window
                val g = gSum / window
                val b = bSum / window
                pixels[y * width + x] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b

                val outC = scratch[(y - radius).coerceIn(0, height - 1) * width + x]
                val inC = scratch[(y + radius + 1).coerceIn(0, height - 1) * width + x]
                rSum += ((inC shr 16) and 0xFF) - ((outC shr 16) and 0xFF)
                gSum += ((inC shr 8) and 0xFF) - ((outC shr 8) and 0xFF)
                bSum += (inC and 0xFF) - (outC and 0xFF)
            }
        }
    }
}
