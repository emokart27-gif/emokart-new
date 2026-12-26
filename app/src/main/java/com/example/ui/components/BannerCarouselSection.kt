package com.example.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AppBanner
import com.example.model.BannerDisplaySettings
import com.example.model.BannerScrollMode
import com.example.model.CatalogCategory
import com.example.ui.theme.LocalEmoKartExtendedColors
import com.example.util.ImageUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Pure helper utilities for banner auto-run scheduling & speed calculation (unit-testable).
 */
object BannerAutoRunEngine {
    fun nextBannerIndex(currentIndex: Int, totalCount: Int): Int {
        if (totalCount <= 1) return 0
        val normalized = ((currentIndex % totalCount) + totalCount) % totalCount
        return (normalized + 1) % totalCount
    }

    fun previousBannerIndex(currentIndex: Int, totalCount: Int): Int {
        if (totalCount <= 1) return 0
        val normalized = ((currentIndex % totalCount) + totalCount) % totalCount
        return (normalized - 1 + totalCount) % totalCount
    }

    fun marqueeSpeedDpPerSecond(intervalSeconds: Int): Float {
        val clamped = intervalSeconds.coerceIn(2, 15)
        return (320f / clamped).coerceIn(28f, 150f)
    }
}

@Composable
fun CustomerBannerCarousel(
    banners: List<AppBanner>,
    bannerSettings: BannerDisplaySettings,
    categoryDisplayItems: List<CatalogCategory>,
    fallbackHeadline: String,
    fallbackSubtitle: String,
    sanitizeOverlayText: (String?) -> String?,
    onOpenCategoryPage: (String?, String) -> Unit,
    onChangeLocation: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (banners.isEmpty()) {
        DefaultHeroBannerCard(
            headline = fallbackHeadline,
            subtitle = fallbackSubtitle,
            onClick = onChangeLocation,
            modifier = modifier
        )
        return
    }

    if (banners.size == 1) {
        PromoBannerCard(
            banner = banners.first(),
            categoryDisplayItems = categoryDisplayItems,
            sanitizeOverlayText = sanitizeOverlayText,
            onOpenCategoryPage = onOpenCategoryPage,
            onChangeLocation = onChangeLocation,
            modifier = modifier.fillMaxWidth()
        )
        return
    }

    val scrollMode = bannerSettings.resolvedScrollMode()
    val autoPlayActive = bannerSettings.isAutoRunning()
    val intervalSeconds = bannerSettings.effectiveIntervalSeconds()
    val intervalMillis = bannerSettings.effectiveIntervalMillis()

    when (scrollMode) {
        BannerScrollMode.AUTO_SLIDE,
        BannerScrollMode.MANUAL_ONLY -> {
            HorizontalAutoSlideBanner(
                banners = banners,
                autoPlayActive = autoPlayActive && scrollMode == BannerScrollMode.AUTO_SLIDE,
                intervalMillis = intervalMillis,
                categoryDisplayItems = categoryDisplayItems,
                sanitizeOverlayText = sanitizeOverlayText,
                onOpenCategoryPage = onOpenCategoryPage,
                onChangeLocation = onChangeLocation,
                modifier = modifier
            )
        }

        BannerScrollMode.CONTINUOUS_MARQUEE -> {
            ContinuousMarqueeBanner(
                banners = banners,
                autoPlayActive = autoPlayActive,
                intervalSeconds = intervalSeconds,
                categoryDisplayItems = categoryDisplayItems,
                sanitizeOverlayText = sanitizeOverlayText,
                onOpenCategoryPage = onOpenCategoryPage,
                onChangeLocation = onChangeLocation,
                modifier = modifier
            )
        }

        BannerScrollMode.FADE_TRANSITION -> {
            CrossfadeAutoBanner(
                banners = banners,
                autoPlayActive = autoPlayActive,
                intervalMillis = intervalMillis,
                categoryDisplayItems = categoryDisplayItems,
                sanitizeOverlayText = sanitizeOverlayText,
                onOpenCategoryPage = onOpenCategoryPage,
                onChangeLocation = onChangeLocation,
                modifier = modifier
            )
        }

        BannerScrollMode.VERTICAL_SLIDE -> {
            VerticalAutoSlideBanner(
                banners = banners,
                autoPlayActive = autoPlayActive,
                intervalMillis = intervalMillis,
                categoryDisplayItems = categoryDisplayItems,
                sanitizeOverlayText = sanitizeOverlayText,
                onOpenCategoryPage = onOpenCategoryPage,
                onChangeLocation = onChangeLocation,
                modifier = modifier
            )
        }
    }
}

@Composable
private fun HorizontalAutoSlideBanner(
    banners: List<AppBanner>,
    autoPlayActive: Boolean,
    intervalMillis: Long,
    categoryDisplayItems: List<CatalogCategory>,
    sanitizeOverlayText: (String?) -> String?,
    onOpenCategoryPage: (String?, String) -> Unit,
    onChangeLocation: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pagerState = rememberPagerState(pageCount = { banners.size })
    val isDragged by pagerState.interactionSource.collectIsDraggedAsState()
    val scope = rememberCoroutineScope()

    // IMPORTANT: Never key this LaunchedEffect on pagerState.isScrollInProgress, because
    // animateScrollToPage() itself sets isScrollInProgress=true and cancels its own animation!
    LaunchedEffect(banners.size, autoPlayActive, intervalMillis, isDragged) {
        if (!autoPlayActive || banners.size <= 1 || isDragged) return@LaunchedEffect
        while (isActive) {
            delay(intervalMillis)
            val nextPage = BannerAutoRunEngine.nextBannerIndex(pagerState.currentPage, banners.size)
            try {
                pagerState.animateScrollToPage(
                    page = nextPage,
                    animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing)
                )
            } catch (ce: CancellationException) {
                if (!isActive) throw ce
            }
        }
    }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        HorizontalPager(
            state = pagerState,
            pageSpacing = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("app_banner_auto_pager")
        ) { page ->
            val banner = banners.getOrNull(page) ?: return@HorizontalPager
            PromoBannerCard(
                banner = banner,
                categoryDisplayItems = categoryDisplayItems,
                sanitizeOverlayText = sanitizeOverlayText,
                onOpenCategoryPage = onOpenCategoryPage,
                onChangeLocation = onChangeLocation,
                modifier = Modifier.fillMaxWidth()
            )
        }

        BannerIndicatorRow(
            count = banners.size,
            currentIndex = pagerState.currentPage,
            onSelectIndex = { target ->
                scope.launch {
                    pagerState.animateScrollToPage(
                        page = target,
                        animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing)
                    )
                }
            }
        )
    }
}

@Composable
private fun ContinuousMarqueeBanner(
    banners: List<AppBanner>,
    autoPlayActive: Boolean,
    intervalSeconds: Int,
    categoryDisplayItems: List<CatalogCategory>,
    sanitizeOverlayText: (String?) -> String?,
    onOpenCategoryPage: (String?, String) -> Unit,
    onChangeLocation: () -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val isDragged by listState.interactionSource.collectIsDraggedAsState()
    val density = LocalDensity.current

    LaunchedEffect(banners.size, autoPlayActive, intervalSeconds, isDragged) {
        if (!autoPlayActive || banners.size <= 1 || isDragged) return@LaunchedEffect
        val speedPxPerSecond = with(density) {
            BannerAutoRunEngine.marqueeSpeedDpPerSecond(intervalSeconds).dp.toPx()
        }
        var lastFrameNanos = withFrameNanos { it }
        while (isActive) {
            val nowNanos = withFrameNanos { it }
            val deltaSeconds = ((nowNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
            lastFrameNanos = nowNanos
            if (deltaSeconds > 0f) {
                try {
                    listState.scrollBy(speedPxPerSecond * deltaSeconds)
                } catch (ce: CancellationException) {
                    if (!isActive) throw ce
                }
            }
        }
    }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val cardWidth = (maxWidth - 20.dp).coerceAtLeast(220.dp)
            LazyRow(
                state = listState,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("app_banner_auto_pager")
            ) {
                items(count = Int.MAX_VALUE) { virtualIndex ->
                    val banner = banners[virtualIndex % banners.size]
                    PromoBannerCard(
                        banner = banner,
                        categoryDisplayItems = categoryDisplayItems,
                        sanitizeOverlayText = sanitizeOverlayText,
                        onOpenCategoryPage = onOpenCategoryPage,
                        onChangeLocation = onChangeLocation,
                        modifier = Modifier.width(cardWidth)
                    )
                }
            }
        }

        BannerIndicatorRow(
            count = banners.size,
            currentIndex = listState.firstVisibleItemIndex % banners.size,
            onSelectIndex = null
        )
    }
}

@Composable
private fun CrossfadeAutoBanner(
    banners: List<AppBanner>,
    autoPlayActive: Boolean,
    intervalMillis: Long,
    categoryDisplayItems: List<CatalogCategory>,
    sanitizeOverlayText: (String?) -> String?,
    onOpenCategoryPage: (String?, String) -> Unit,
    onChangeLocation: () -> Unit,
    modifier: Modifier = Modifier
) {
    var currentIndex by remember(banners.size) { mutableIntStateOf(0) }
    var dragAccumulated by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(banners.size, autoPlayActive, intervalMillis, currentIndex) {
        if (!autoPlayActive || banners.size <= 1) return@LaunchedEffect
        delay(intervalMillis)
        if (isActive) {
            currentIndex = BannerAutoRunEngine.nextBannerIndex(currentIndex, banners.size)
        }
    }

    val safeIndex = currentIndex.coerceIn(0, banners.lastIndex)

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(banners.size) {
                    detectHorizontalDragGestures(
                        onDragStart = { dragAccumulated = 0f },
                        onHorizontalDrag = { _, dragAmount -> dragAccumulated += dragAmount },
                        onDragEnd = {
                            if (dragAccumulated < -60f) {
                                currentIndex = BannerAutoRunEngine.nextBannerIndex(currentIndex, banners.size)
                            } else if (dragAccumulated > 60f) {
                                currentIndex = BannerAutoRunEngine.previousBannerIndex(currentIndex, banners.size)
                            }
                            dragAccumulated = 0f
                        }
                    )
                }
                .testTag("app_banner_auto_pager")
        ) {
            Crossfade(
                targetState = safeIndex,
                animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
                label = "customer_banner_crossfade"
            ) { idx ->
                val banner = banners.getOrNull(idx) ?: return@Crossfade
                PromoBannerCard(
                    banner = banner,
                    categoryDisplayItems = categoryDisplayItems,
                    sanitizeOverlayText = sanitizeOverlayText,
                    onOpenCategoryPage = onOpenCategoryPage,
                    onChangeLocation = onChangeLocation,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        BannerIndicatorRow(
            count = banners.size,
            currentIndex = safeIndex,
            onSelectIndex = { target -> currentIndex = target }
        )
    }
}

@Composable
private fun VerticalAutoSlideBanner(
    banners: List<AppBanner>,
    autoPlayActive: Boolean,
    intervalMillis: Long,
    categoryDisplayItems: List<CatalogCategory>,
    sanitizeOverlayText: (String?) -> String?,
    onOpenCategoryPage: (String?, String) -> Unit,
    onChangeLocation: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pagerState = rememberPagerState(pageCount = { banners.size })
    val isDragged by pagerState.interactionSource.collectIsDraggedAsState()
    val scope = rememberCoroutineScope()

    LaunchedEffect(banners.size, autoPlayActive, intervalMillis, isDragged) {
        if (!autoPlayActive || banners.size <= 1 || isDragged) return@LaunchedEffect
        while (isActive) {
            delay(intervalMillis)
            val nextPage = BannerAutoRunEngine.nextBannerIndex(pagerState.currentPage, banners.size)
            try {
                pagerState.animateScrollToPage(
                    page = nextPage,
                    animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing)
                )
            } catch (ce: CancellationException) {
                if (!isActive) throw ce
            }
        }
    }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        VerticalPager(
            state = pagerState,
            pageSpacing = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(164.dp)
                .clip(RoundedCornerShape(12.dp))
                .testTag("app_banner_auto_pager")
        ) { page ->
            val banner = banners.getOrNull(page) ?: return@VerticalPager
            PromoBannerCard(
                banner = banner,
                categoryDisplayItems = categoryDisplayItems,
                sanitizeOverlayText = sanitizeOverlayText,
                onOpenCategoryPage = onOpenCategoryPage,
                onChangeLocation = onChangeLocation,
                modifier = Modifier.fillMaxWidth()
            )
        }

        BannerIndicatorRow(
            count = banners.size,
            currentIndex = pagerState.currentPage,
            onSelectIndex = { target ->
                scope.launch {
                    pagerState.animateScrollToPage(
                        page = target,
                        animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing)
                    )
                }
            }
        )
    }
}

@Composable
private fun BannerIndicatorRow(
    count: Int,
    currentIndex: Int,
    onSelectIndex: ((Int) -> Unit)?
) {
    if (count <= 1) return
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(count) { idx ->
            val isCurrent = currentIndex == idx
            val dotModifier = if (onSelectIndex != null) {
                Modifier
                    .minimumInteractiveComponentSize()
                    .clickable(
                        role = Role.Tab,
                        onClickLabel = "Show banner ${idx + 1}"
                    ) { onSelectIndex(idx) }
                    .semantics { contentDescription = "Banner ${idx + 1} of $count" }
            } else {
                Modifier.padding(horizontal = 3.dp, vertical = 4.dp)
            }
            Box(
                modifier = dotModifier,
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .height(6.dp)
                        .width(if (isCurrent) 20.dp else 6.dp)
                        .clip(CircleShape)
                        .background(
                            if (isCurrent) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
                        )
                )
            }
        }
    }
}

@Composable
private fun PromoBannerCard(
    banner: AppBanner,
    categoryDisplayItems: List<CatalogCategory>,
    sanitizeOverlayText: (String?) -> String?,
    onOpenCategoryPage: (String?, String) -> Unit,
    onChangeLocation: () -> Unit,
    modifier: Modifier = Modifier
) {
    val decodedBanner = remember(banner.imageData) { ImageUtils.decodeBase64ToImageBitmap(banner.imageData) }
    val bannerExt = LocalEmoKartExtendedColors.current
    val bannerContentDesc = banner.title.ifBlank {
        banner.subtitle?.takeIf { it.isNotBlank() }
            ?: banner.badgeText?.takeIf { it.isNotBlank() }
            ?: "Promotional banner"
    }

    Box(
        modifier = modifier
            .height(164.dp)
            .clip(RoundedCornerShape(12.dp))
            .border(1.dp, bannerExt.bannerBorder, RoundedCornerShape(12.dp))
            .clickable {
                if (!banner.targetCategoryCode.isNullOrBlank()) {
                    val matchedCategoryLabel = categoryDisplayItems.firstOrNull {
                        it.code.equals(banner.targetCategoryCode, ignoreCase = true)
                    }?.name
                    onOpenCategoryPage(
                        banner.targetCategoryCode,
                        banner.title.ifBlank { matchedCategoryLabel ?: banner.targetCategoryCode }
                    )
                } else {
                    onChangeLocation()
                }
            }
            .testTag("app_banner_${banner.id}")
    ) {
        if (decodedBanner != null) {
            Image(
                bitmap = decodedBanner,
                contentDescription = bannerContentDesc,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            Image(
                painter = painterResource(R.drawable.img_hero_delivery),
                contentDescription = bannerContentDesc,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        }
        val cleanBadge = sanitizeOverlayText(banner.badgeText)
        val cleanTitle = sanitizeOverlayText(banner.title)
        val cleanSubtitle = sanitizeOverlayText(banner.subtitle)
        val hasOverlayText = cleanBadge != null || cleanTitle != null || cleanSubtitle != null
        if (hasOverlayText) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                bannerExt.bannerScrimStart,
                                bannerExt.bannerScrimEnd
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (cleanBadge != null) {
                    Surface(color = bannerExt.amberAccent, shape = RoundedCornerShape(8.dp)) {
                        Text(
                            cleanBadge,
                            color = bannerExt.onAmberAccent,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                if (cleanTitle != null) {
                    Text(
                        cleanTitle,
                        color = Color.White,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (cleanSubtitle != null) {
                    Text(
                        cleanSubtitle,
                        color = Color.White.copy(alpha = 0.92f),
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun DefaultHeroBannerCard(
    headline: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalEmoKartExtendedColors.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(155.dp)
            .clip(RoundedCornerShape(12.dp))
            .border(1.dp, ext.bannerBorder, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag("default_hero_banner")
    ) {
        Image(
            painter = painterResource(R.drawable.img_hero_delivery),
            contentDescription = "Aaharee Express Delivery",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            ext.bannerScrimStart,
                            ext.bannerScrimEnd
                        )
                    )
                )
        )
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                headline,
                color = Color.White,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                subtitle,
                color = Color.White.copy(alpha = 0.92f),
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
