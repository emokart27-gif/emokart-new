package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.example.R
import kotlinx.coroutines.delay

/**
 * Branded cold-launch splash overlay for Aaharee.
 *
 * Renders the full-bleed splash artwork on a seamlessly color-matched emerald gradient backdrop
 * across all Android aspect ratios (tall phones, standard phones, foldables, and tablets),
 * auto-dismisses briefly after launch without blocking the app underneath, and allows instant
 * dismissal on tap for responsive user control.
 */
@Composable
fun AahareeSplashOverlay(
    onFinish: () -> Unit,
    durationMillis: Long = 1500L,
    modifier: Modifier = Modifier
) {
    val emeraldTop = colorResource(id = R.color.splash_emerald_top)
    val emeraldMid = colorResource(id = R.color.splash_emerald_mid)
    val emeraldBottom = colorResource(id = R.color.splash_emerald_bottom)
    val splashDescription = stringResource(id = R.string.splash_content_description)
    val skipActionLabel = stringResource(id = R.string.splash_skip_action)

    LaunchedEffect(durationMillis) {
        delay(durationMillis)
        onFinish()
    }

    val backdropBrush = remember(emeraldTop, emeraldMid, emeraldBottom) {
        Brush.verticalGradient(
            0.0f to emeraldTop,
            0.18f to emeraldTop,
            0.52f to emeraldMid,
            0.84f to emeraldBottom,
            1.0f to emeraldBottom
        )
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(backdropBrush)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClickLabel = skipActionLabel,
                onClick = onFinish
            )
            .testTag("aaharee_splash_screen"),
        contentAlignment = Alignment.Center
    ) {
        // Artwork is 9:16 (0.5625). On standard 9:16 portrait phones ContentScale.Crop fills
        // edge-to-edge; on taller 20:9 phones and wider tablets/landscape ContentScale.Fit preserves
        // the full artwork cleanly while blending seamlessly into the matched emerald backdrop.
        val screenRatio = if (maxHeight.value > 0f) maxWidth.value / maxHeight.value else 0.5625f
        val contentScale = if (screenRatio in 0.53f..0.60f) {
            ContentScale.Crop
        } else {
            ContentScale.Fit
        }

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_aaharee_splash),
                contentDescription = splashDescription,
                contentScale = contentScale,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("aaharee_splash_image")
            )
        }
    }
}
