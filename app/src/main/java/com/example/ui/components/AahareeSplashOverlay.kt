package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Pure geometry calculator for [AahareeSplashOverlay] so the 9:16 crimson-and-silver splash artwork
 * fits cleanly and unclipped across compact phones, tall 20:9/21:9 phones, foldables, tablets,
 * landscape displays, and split-screen multi-window modes.
 */
data class SplashLayoutMetrics(
    val renderWidthDp: Float,
    val renderHeightDp: Float,
    val wordmarkWidthDp: Float,
    val wordmarkHeightDp: Float,
    val featherHorizontalEdges: Boolean,
    val featherVerticalEdges: Boolean
)

object SplashLayoutCalculator {
    const val ARTWORK_WIDTH_PX = 756f
    const val ARTWORK_HEIGHT_PX = 1344f
    const val ARTWORK_ASPECT = ARTWORK_WIDTH_PX / ARTWORK_HEIGHT_PX // 0.5625 (9:16)

    // Measured pixel bounds of the ornate silver "Aaharee" wordmark inside 756x1344:
    // 573x166 at (+84, +574) -> horizontally 11.1%..86.9%, vertically 42.7%..55.1%.
    const val WORDMARK_WIDTH_FRACTION = 573f / 756f
    const val WORDMARK_HEIGHT_FRACTION = 166f / 1344f

    // Cap artwork render width on giant tablets/ChromeOS so the 756px bitmap stays razor-sharp
    // and well-proportioned without over-stretching.
    private const val MAX_ARTWORK_WIDTH_DP = 720f

    fun compute(
        fullWidthDp: Float,
        fullHeightDp: Float,
        safeWidthDp: Float = fullWidthDp,
        safeHeightDp: Float = fullHeightDp,
        centerOffsetXDp: Float = 0f,
        centerOffsetYDp: Float = 0f
    ): SplashLayoutMetrics {
        val fullW = max(1f, fullWidthDp)
        val fullH = max(1f, fullHeightDp)
        val safeW = max(1f, min(fullW, safeWidthDp))
        val safeH = max(1f, min(fullH, safeHeightDp))
        val safeRatio = safeW / safeH

        val targetWidth = when {
            // Standard & tall portrait phones (16:9, 18:9, 19.5:9, 20:9, 21:9, 22:9)
            safeRatio <= 0.62f -> min(safeW, MAX_ARTWORK_WIDTH_DP)
            // Wide portrait foldables & portrait tablets (e.g., 4:3, 5:4)
            safeRatio <= 1.0f -> min(min(safeW, safeH * 0.78f), MAX_ARTWORK_WIDTH_DP)
            // Landscape phones, tablets, foldables, and compact split-screen windows:
            // size by wordmark readability instead of shrinking the full 9:16 vertical padding.
            else -> min(min(safeW * 0.84f, safeH * 1.30f), MAX_ARTWORK_WIDTH_DP)
        }

        // Guard against extreme ultra-short multi-window strips so wordmark height stays <= 65% of safeH
        val maxWidthForVerticalFit = (safeH * 0.65f) / (WORDMARK_HEIGHT_FRACTION / ARTWORK_ASPECT)
        val renderW = max(1f, min(targetWidth, maxWidthForVerticalFit))
        val renderH = renderW / ARTWORK_ASPECT

        return SplashLayoutMetrics(
            renderWidthDp = renderW,
            renderHeightDp = renderH,
            wordmarkWidthDp = renderW * WORDMARK_WIDTH_FRACTION,
            wordmarkHeightDp = renderH * WORDMARK_HEIGHT_FRACTION,
            // Feather whenever either edge of the shifted artwork falls inside the visible full screen
            featherHorizontalEdges = (renderW / 2f - abs(centerOffsetXDp)) < (fullW / 2f - 1f),
            featherVerticalEdges = (renderH / 2f - abs(centerOffsetYDp)) < (fullH / 2f - 1f)
        )
    }
}

/**
 * Branded cold-launch splash overlay for Aaharee.
 *
 * Adapts seamlessly across all Android form factors (compact phones, 16:9 and tall 20:9/21:9
 * phones, foldables, tablets, split-screen, and landscape displays) with matched radial crimson
 * edge-to-edge background, display-cutout safe wordmark placement, and true alpha-feathered
 * artwork edges so there is never a visible seam, crop, or distortion.
 */
@Composable
fun AahareeSplashOverlay(
    onFinish: () -> Unit,
    durationMillis: Long = 1500L,
    modifier: Modifier = Modifier
) {
    val crimsonTop = colorResource(id = R.color.splash_crimson_top)
    val crimsonMid = colorResource(id = R.color.splash_crimson_mid)
    val crimsonGlow = colorResource(id = R.color.splash_crimson_glow)
    val crimsonBottom = colorResource(id = R.color.splash_crimson_bottom)
    val splashDescription = stringResource(id = R.string.splash_content_description)
    val skipActionLabel = stringResource(id = R.string.splash_skip_action)

    LaunchedEffect(durationMillis) {
        delay(durationMillis)
        onFinish()
    }

    val verticalBackdropBrush = remember(crimsonTop, crimsonMid, crimsonBottom) {
        Brush.verticalGradient(
            0.0f to crimsonTop,
            0.22f to crimsonMid.copy(alpha = 0.72f),
            0.50f to crimsonMid,
            0.78f to crimsonMid.copy(alpha = 0.72f),
            1.0f to crimsonBottom
        )
    }

    // Full-screen edge-to-edge crimson backdrop (draws behind status bar, nav bar, and display cutouts)
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(verticalBackdropBrush)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClickLabel = skipActionLabel,
                onClick = onFinish
            )
            .testTag("aaharee_splash_screen"),
        contentAlignment = Alignment.Center
    ) {
        val fullWidthDp = maxWidth.value
        val fullHeightDp = maxHeight.value
        val layoutDirection = LocalLayoutDirection.current
        val safeInsets = WindowInsets.safeDrawing.asPaddingValues()
        val topInset = safeInsets.calculateTopPadding().value
        val bottomInset = safeInsets.calculateBottomPadding().value
        val leftInset = safeInsets.calculateLeftPadding(layoutDirection).value
        val rightInset = safeInsets.calculateRightPadding(layoutDirection).value

        val safeWidthDp = max(1f, fullWidthDp - leftInset - rightInset)
        val safeHeightDp = max(1f, fullHeightDp - topInset - bottomInset)
        val centerOffsetXDp = (leftInset - rightInset) / 2f
        val centerOffsetYDp = (topInset - bottomInset) / 2f

        val metrics = remember(
            fullWidthDp,
            fullHeightDp,
            safeWidthDp,
            safeHeightDp,
            centerOffsetXDp,
            centerOffsetYDp
        ) {
            SplashLayoutCalculator.compute(
                fullWidthDp = fullWidthDp,
                fullHeightDp = fullHeightDp,
                safeWidthDp = safeWidthDp,
                safeHeightDp = safeHeightDp,
                centerOffsetXDp = centerOffsetXDp,
                centerOffsetYDp = centerOffsetYDp
            )
        }

        // Soft centered radial velvet crimson glow matching the artwork's center vignette
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithContent {
                    val radius = max(size.width, size.height) * 0.62f
                    val centerX = size.width / 2f + centerOffsetXDp.dp.toPx()
                    val centerY = size.height / 2f + centerOffsetYDp.dp.toPx()
                    drawRect(
                        brush = Brush.radialGradient(
                            0.0f to crimsonGlow.copy(alpha = 0.85f),
                            0.45f to crimsonMid.copy(alpha = 0.45f),
                            1.0f to Color.Transparent,
                            center = Offset(centerX, centerY),
                            radius = max(1f, radius)
                        )
                    )
                    drawContent()
                },
            contentAlignment = Alignment.Center
        ) {
            // Artwork container renders freely edge-to-edge behind system bars while centering
            // the ornate silver "Aaharee" wordmark strictly inside the unobstructed safe viewport.
            val visibleBoxW = min(metrics.renderWidthDp, fullWidthDp)
            val visibleBoxH = min(metrics.renderHeightDp, fullHeightDp)

            Box(
                modifier = Modifier
                    .offset(x = centerOffsetXDp.dp, y = centerOffsetYDp.dp)
                    .size(width = visibleBoxW.dp, height = visibleBoxH.dp)
                    .clipToBounds()
                    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                    .drawWithContent {
                        drawContent()
                        // Alpha-feather strictly outside the measured wordmark bounds
                        // (wordmark occupies X: 11.1%..86.9%, Y: 42.7%..55.1%)
                        if (metrics.featherHorizontalEdges) {
                            drawRect(
                                brush = Brush.horizontalGradient(
                                    0.0f to Color.Transparent,
                                    0.09f to Color.Black,
                                    0.91f to Color.Black,
                                    1.0f to Color.Transparent
                                ),
                                blendMode = BlendMode.DstIn
                            )
                        }
                        if (metrics.featherVerticalEdges) {
                            drawRect(
                                brush = Brush.verticalGradient(
                                    0.0f to Color.Transparent,
                                    0.16f to Color.Black,
                                    0.84f to Color.Black,
                                    1.0f to Color.Transparent
                                ),
                                blendMode = BlendMode.DstIn
                            )
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_aaharee_splash),
                    contentDescription = splashDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .requiredSize(
                            width = metrics.renderWidthDp.dp,
                            height = metrics.renderHeightDp.dp
                        )
                        .testTag("aaharee_splash_image")
                )
            }
        }
    }
}
