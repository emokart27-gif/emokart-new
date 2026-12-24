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
 * Fits cleanly on all Android form factors (compact phones, tall 20:9/21:9 phones,
 * foldables, tablets, and landscape displays) by matching the edge forest-green gradient
 * seamlessly and ensuring the centered ornate gold Aaharee wordmark is never cropped or distorted.
 */
@Composable
fun AahareeSplashOverlay(
    onFinish: () -> Unit,
    durationMillis: Long = 1500L,
    modifier: Modifier = Modifier
) {
    val forestTop = colorResource(id = R.color.splash_emerald_top)
    val forestMid = colorResource(id = R.color.splash_emerald_mid)
    val forestBottom = colorResource(id = R.color.splash_emerald_bottom)
    val splashDescription = stringResource(id = R.string.splash_content_description)
    val skipActionLabel = stringResource(id = R.string.splash_skip_action)

    LaunchedEffect(durationMillis) {
        delay(durationMillis)
        onFinish()
    }

    val backdropBrush = remember(forestTop, forestMid, forestBottom) {
        Brush.verticalGradient(
            0.0f to forestTop,
            0.22f to forestTop,
            0.50f to forestMid,
            0.78f to forestBottom,
            1.0f to forestBottom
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
        // Artwork is 9:16 (0.5625) with centered gold wordmark on deep forest green.
        // - Standard 9:16 portrait phones (0.54..0.59): ContentScale.Crop fills edge-to-edge.
        // - Taller 20:9/21:9 phones, foldables, tablets, and landscape: ContentScale.Fit keeps the
        //   entire ornate wordmark unclipped and crisp while blending seamlessly into the matched backdrop.
        val screenRatio = if (maxHeight.value > 0f) maxWidth.value / maxHeight.value else 0.5625f
        val contentScale = if (screenRatio in 0.54f..0.59f) {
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
