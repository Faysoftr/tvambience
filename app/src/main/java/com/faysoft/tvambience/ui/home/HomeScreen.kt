package com.faysoft.tvambience.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoAwesomeMotion
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.EmojiNature
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FilterHdr
import androidx.compose.material.icons.rounded.Fireplace
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.material.icons.rounded.LocalBar
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Glow
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import coil.compose.AsyncImage
import com.faysoft.tvambience.R
import com.faysoft.tvambience.data.model.AmbienceCatalog
import com.faysoft.tvambience.data.model.AmbienceCategory
import com.faysoft.tvambience.data.model.SceneItem
import com.faysoft.tvambience.data.model.VisualType
import com.faysoft.tvambience.data.preferences.UserPreferencesState
import com.faysoft.tvambience.ui.components.LiveHeaderClock
import com.faysoft.tvambience.ui.components.TvBrandMark
import com.faysoft.tvambience.ui.components.TvPivotBringIntoViewSpec
import com.faysoft.tvambience.ui.components.requestFocusSafely
import com.faysoft.tvambience.ui.theme.AmbienceColors
import com.faysoft.tvambience.ui.theme.contrastingOnAccent
import com.faysoft.tvambience.ui.theme.parseHexColor

@OptIn(ExperimentalTvMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    catalog: AmbienceCatalog,
    userPrefs: UserPreferencesState,
    selectedMood: HomeMood,
    lastSelection: HomeSelectionState,
    onMoodSelected: (HomeMood) -> Unit,
    onSceneSelected: (SceneItem, String) -> Unit,
    onStartCategorySlideshow: (String) -> Unit,
    onSurpriseMe: () -> Unit
) {
    val favoritesTitle = stringResource(R.string.shelf_favorites)
    val recentsTitle = stringResource(R.string.shelf_recents)

    val displayedCatalog = remember(
        catalog,
        selectedMood,
        userPrefs.favoriteSceneIds,
        userPrefs.recentSceneIds,
        favoritesTitle,
        recentsTitle
    ) {
        HomeCatalogOrganizer.buildDisplayedCatalog(
            catalog = catalog,
            mood = selectedMood,
            favoriteIds = userPrefs.favoriteSceneIds,
            recentIds = userPrefs.recentSceneIds,
            favoritesTitle = favoritesTitle,
            recentsTitle = recentsTitle
        )
    }

    val focusTarget = remember(displayedCatalog, lastSelection) {
        HomeFocusResolver.resolve(displayedCatalog, lastSelection)
    }
    val initialCategory = displayedCatalog.categories.getOrNull(focusTarget.categoryIndex)

    var focusedScene by remember { mutableStateOf(focusTarget.scene) }
    var focusedCategory by remember { mutableStateOf(initialCategory) }
    var focusedIsSlideshowCard by remember { mutableStateOf(focusTarget.isSlideshowCard) }
    var initialFocusApplied by remember { mutableStateOf(false) }

    val columnState = rememberLazyListState(initialFirstVisibleItemIndex = focusTarget.categoryIndex)
    val targetCardFocusRequester = remember { FocusRequester() }

    val favoriteIdsSet = remember(userPrefs.favoriteSceneIds) { userPrefs.favoriteSceneIds.toSet() }

    LaunchedEffect(focusTarget) {
        if (!initialFocusApplied) {
            if (focusTarget.scene != null) {
                columnState.scrollToItem(focusTarget.categoryIndex)
                requestFocusSafely(targetCardFocusRequester)
            }
            initialFocusApplied = true
        }
    }

    LaunchedEffect(selectedMood) {
        if (initialFocusApplied) {
            focusedScene = focusTarget.scene
            focusedCategory = displayedCatalog.categories.getOrNull(focusTarget.categoryIndex)
            focusedIsSlideshowCard = focusTarget.isSlideshowCard
            columnState.scrollToItem(0)
        }
    }

    val rawAccent = focusedScene?.let { parseHexColor(it.accentHex) }
        ?: focusedCategory?.let { parseHexColor(it.accentHex) }
        ?: AmbienceColors.WarmAmber
    val animatedAccent by animateColorAsState(
        targetValue = rawAccent,
        animationSpec = tween(durationMillis = 550),
        label = "home_accent"
    )

    val verticalPivotSpec = remember { TvPivotBringIntoViewSpec(parentFraction = 0.06f) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AmbienceColors.Background)
    ) {
        // 1. Full-Bleed Full HD Atmospheric Backdrop
        FullBleedHeroBackdrop(
            scene = focusedScene,
            accent = animatedAccent
        )

        // 2. Floating Foreground Shell: Top Navigation + Editorial Hero + Shelves
        Column(modifier = Modifier.fillMaxSize()) {
            HomeTopBar(
                accent = animatedAccent,
                selectedMood = selectedMood,
                onMoodSelected = onMoodSelected,
                onSurpriseMe = onSurpriseMe
            )

            HeroEditorialInfo(
                scene = focusedScene,
                category = focusedCategory,
                isSlideshowCard = focusedIsSlideshowCard,
                isFavorite = focusedScene?.id in favoriteIdsSet,
                accent = animatedAccent,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(174.dp)
                    .padding(horizontal = 44.dp)
            )

            CompositionLocalProvider(LocalBringIntoViewSpec provides verticalPivotSpec) {
                LazyColumn(
                    state = columnState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(top = 6.dp, bottom = 44.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    itemsIndexed(
                        items = displayedCatalog.categories,
                        key = { _, cat -> cat.id }
                    ) { catIndex, category ->
                        val isTargetCategory = catIndex == focusTarget.categoryIndex
                        val isRowActive = focusedCategory?.id == category.id
                        CategoryRow(
                            category = category,
                            isRowActive = isRowActive,
                            favoriteIds = favoriteIdsSet,
                            initialRowIndex = if (isTargetCategory) focusTarget.rowItemIndex else 0,
                            targetSceneId = if (isTargetCategory) focusTarget.scene?.id else null,
                            targetSlideshowCard = isTargetCategory && focusTarget.isSlideshowCard,
                            targetItemRequester = if (isTargetCategory) targetCardFocusRequester else null,
                            onSceneFocused = { scene, isSlideshow ->
                                focusedScene = scene
                                focusedCategory = category
                                focusedIsSlideshowCard = isSlideshow
                            },
                            onSceneClick = { scene -> onSceneSelected(scene, category.id) },
                            onSlideshowClick = { onStartCategorySlideshow(category.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FullBleedHeroBackdrop(
    scene: SceneItem?,
    accent: Color
) {
    val heroUri = scene?.let {
        if (it.visualType == VisualType.IMAGE) it.visualUri else it.thumbnailUri
    }

    val breatheTransition = rememberInfiniteTransition(label = "hero_breathe")
    val breatheScale by breatheTransition.animateFloat(
        initialValue = 1.00f,
        targetValue = 1.045f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 24_000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "hero_breathe_scale"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        if (heroUri != null) {
            AnimatedContent(
                targetState = heroUri,
                transitionSpec = {
                    fadeIn(tween(durationMillis = 550)) togetherWith
                        fadeOut(tween(durationMillis = 550))
                },
                label = "hero_backdrop_crossfade"
            ) { targetUri ->
                AsyncImage(
                    model = targetUri,
                    contentDescription = scene?.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = breatheScale
                            scaleY = breatheScale
                        }
                )
            }
        }

        // Dynamic ambient color glow matching focused theme
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        0.0f to accent.copy(alpha = 0.16f),
                        0.65f to Color.Transparent
                    )
                )
        )

        // Left editorial vignette for crisp 10-foot typography
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to Color(0xF207090E),
                        0.38f to Color(0xBA07090E),
                        0.68f to Color(0x3807090E),
                        1.0f to Color(0x1007090E)
                    )
                )
        )

        // Bottom shelf fade dissolving seamlessly into dark obsidian canvas
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color(0x6607090E),
                        0.30f to Color.Transparent,
                        0.55f to Color(0xCE07090E),
                        0.76f to Color(0xF707090E),
                        1.0f to AmbienceColors.Background
                    )
                )
        )
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun HomeTopBar(
    accent: Color,
    selectedMood: HomeMood,
    onMoodSelected: (HomeMood) -> Unit,
    onSurpriseMe: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 44.dp, end = 44.dp, top = 18.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Brand Identity
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TvBrandMark(accent = accent)
            Text(
                text = stringResource(R.string.app_name).uppercase(),
                color = AmbienceColors.OnSurface,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.2.sp,
                maxLines = 1
            )
        }

        // Mood Quick-Filter Pills
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HomeMood.entries.forEach { mood ->
                MoodFilterPill(
                    label = moodLabel(mood),
                    selected = mood == selectedMood,
                    accent = accent,
                    onClick = { onMoodSelected(mood) }
                )
            }
        }

        // Right Utilities: Surprise Ambience + Live Clock
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val focusedInk = contrastingOnAccent(accent)
            Button(
                onClick = onSurpriseMe,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                shape = ButtonDefaults.shape(shape = RoundedCornerShape(50)),
                scale = ButtonDefaults.scale(focusedScale = 1.06f),
                colors = ButtonDefaults.colors(
                    containerColor = accent.copy(alpha = 0.20f),
                    contentColor = AmbienceColors.OnSurface,
                    focusedContainerColor = accent,
                    focusedContentColor = focusedInk
                ),
                border = ButtonDefaults.border(
                    border = Border(
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                        shape = RoundedCornerShape(50)
                    ),
                    focusedBorder = Border(
                        border = BorderStroke(1.5.dp, accent),
                        shape = RoundedCornerShape(50)
                    )
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = stringResource(R.string.home_surprise_action),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }

            LiveHeaderClock()
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun MoodFilterPill(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    val focusedInk = contrastingOnAccent(accent)
    Button(
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 11.dp, vertical = 6.dp),
        shape = ButtonDefaults.shape(shape = RoundedCornerShape(50)),
        scale = ButtonDefaults.scale(focusedScale = 1.06f),
        colors = ButtonDefaults.colors(
            containerColor = if (selected) accent.copy(alpha = 0.24f) else Color(0x88111622),
            contentColor = if (selected) AmbienceColors.OnSurface else AmbienceColors.SecondaryText,
            focusedContainerColor = accent,
            focusedContentColor = focusedInk
        ),
        border = ButtonDefaults.border(
            border = Border(
                border = BorderStroke(
                    width = 1.dp,
                    color = if (selected) accent.copy(alpha = 0.78f) else AmbienceColors.GlassBorderSubtle
                ),
                shape = RoundedCornerShape(50)
            ),
            focusedBorder = Border(
                border = BorderStroke(1.5.dp, accent),
                shape = RoundedCornerShape(50)
            )
        )
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            softWrap = false
        )
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun HeroEditorialInfo(
    scene: SceneItem?,
    category: AmbienceCategory?,
    isSlideshowCard: Boolean,
    isFavorite: Boolean,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.BottomStart
    ) {
        if (scene == null) return

        val imageCount = category?.scenes?.count { it.visualType == VisualType.IMAGE } ?: 0
        val displayKey = "${scene.id}_${category?.id}_$isSlideshowCard"

        AnimatedContent(
            targetState = displayKey,
            transitionSpec = {
                fadeIn(tween(durationMillis = 260)) togetherWith
                    fadeOut(tween(durationMillis = 180))
            },
            label = "hero_text_transition"
        ) { _ ->
            Column(
                modifier = Modifier
                    .fillMaxWidth(0.62f)
                    .padding(bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (category != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(accent.copy(alpha = 0.22f))
                                .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(50))
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = categoryIcon(category.iconKey),
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = category.title,
                                color = AmbienceColors.OnSurface,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    if (isFavorite && !isSlideshowCard) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(accent.copy(alpha = 0.20f))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Favorite,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }

                Text(
                    text = if (isSlideshowCard && category != null) {
                        "${category.title} • ${stringResource(R.string.slideshow_start_card)}"
                    } else {
                        scene.title
                    },
                    color = AmbienceColors.OnSurface,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = if (isSlideshowCard) {
                        stringResource(R.string.home_slideshow_subtitle_fmt, imageCount)
                    } else {
                        scene.subtitle
                    },
                    color = AmbienceColors.OnSurface.copy(alpha = 0.80f),
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 2.dp)
                ) {
                    if (isSlideshowCard) {
                        HeroBadge(
                            icon = Icons.Rounded.AutoAwesomeMotion,
                            text = stringResource(R.string.home_slideshow_badge_fmt, imageCount)
                        )
                    } else if (scene.visualType == VisualType.VIDEO) {
                        HeroBadge(
                            icon = Icons.Rounded.Videocam,
                            text = stringResource(R.string.badge_video)
                        )
                    }

                    if (scene.hasAmbienceAudio) {
                        HeroBadge(
                            icon = Icons.Rounded.GraphicEq,
                            text = scene.ambienceLabel
                        )
                    }

                    if (scene.hasMusic) {
                        HeroBadge(
                            icon = Icons.Rounded.MusicNote,
                            text = stringResource(R.string.home_music_count_fmt, scene.musicTracks.size)
                        )
                    }

                    Spacer(modifier = Modifier.width(4.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (isSlideshowCard) {
                                stringResource(R.string.home_slideshow_play_hint)
                            } else {
                                stringResource(R.string.home_play_hint)
                            },
                            color = accent,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroBadge(icon: ImageVector, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xB8141A26))
            .border(1.dp, AmbienceColors.GlassBorderSubtle, RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = AmbienceColors.OnSurface,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = text,
            color = AmbienceColors.OnSurface,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@OptIn(ExperimentalTvMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun CategoryRow(
    category: AmbienceCategory,
    isRowActive: Boolean,
    favoriteIds: Set<String>,
    initialRowIndex: Int,
    targetSceneId: String?,
    targetSlideshowCard: Boolean,
    targetItemRequester: FocusRequester?,
    onSceneFocused: (SceneItem, Boolean) -> Unit,
    onSceneClick: (SceneItem) -> Unit,
    onSlideshowClick: () -> Unit
) {
    val accent = parseHexColor(category.accentHex)
    val videoScenes = remember(category) { category.scenes.filter { it.visualType == VisualType.VIDEO } }
    val imageScenes = remember(category) { category.scenes.filter { it.visualType == VisualType.IMAGE } }
    val firstImage = imageScenes.firstOrNull()
    val allowSlideshow = !category.id.startsWith("_") && imageScenes.size > 1
    val rowState = rememberLazyListState(initialFirstVisibleItemIndex = initialRowIndex)
    val horizontalPivotSpec = remember { TvPivotBringIntoViewSpec(parentFraction = 0.05f) }

    LaunchedEffect(targetItemRequester, initialRowIndex) {
        if (targetItemRequester != null) {
            rowState.scrollToItem(initialRowIndex)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.padding(horizontal = 44.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (isRowActive) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(accent)
                )
            }
            Icon(
                imageVector = categoryIcon(category.iconKey),
                contentDescription = null,
                tint = if (isRowActive) accent else accent.copy(alpha = 0.80f),
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = category.title,
                color = if (isRowActive) AmbienceColors.OnSurface else AmbienceColors.OnSurface.copy(alpha = 0.84f),
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold
            )
            val countSummary = if (videoScenes.isEmpty()) {
                stringResource(R.string.home_count_scenes_fmt, imageScenes.size)
            } else {
                stringResource(R.string.home_count_video_image_fmt, videoScenes.size, imageScenes.size)
            }
            Text(
                text = countSummary,
                color = AmbienceColors.SecondaryText,
                fontSize = 13.sp
            )
        }

        CompositionLocalProvider(LocalBringIntoViewSpec provides horizontalPivotSpec) {
            LazyRow(
                state = rowState,
                contentPadding = PaddingValues(horizontal = 44.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                itemsIndexed(
                    items = videoScenes,
                    key = { _, scene -> "${category.id}_${scene.id}" }
                ) { _, scene ->
                    val isTarget = targetItemRequester != null && !targetSlideshowCard && scene.id == targetSceneId
                    SceneCard(
                        scene = scene,
                        accent = parseHexColor(scene.accentHex, accent),
                        isFavorite = scene.id in favoriteIds,
                        modifier = if (isTarget) {
                            Modifier.focusRequester(targetItemRequester!!)
                        } else {
                            Modifier
                        },
                        onFocused = { onSceneFocused(scene, false) },
                        onClick = { onSceneClick(scene) }
                    )
                }

                if (allowSlideshow && firstImage != null) {
                    item(key = "${category.id}_slideshow_launch") {
                        val isTarget = targetItemRequester != null && targetSlideshowCard
                        SlideshowLaunchCard(
                            previewScene = firstImage,
                            imageCount = imageScenes.size,
                            accent = accent,
                            modifier = if (isTarget) {
                                Modifier.focusRequester(targetItemRequester!!)
                            } else {
                                Modifier
                            },
                            onFocused = { onSceneFocused(firstImage, true) },
                            onClick = onSlideshowClick
                        )
                    }
                }

                itemsIndexed(
                    items = imageScenes,
                    key = { _, scene -> "${category.id}_${scene.id}" }
                ) { _, scene ->
                    val isTarget = targetItemRequester != null && !targetSlideshowCard && scene.id == targetSceneId
                    SceneCard(
                        scene = scene,
                        accent = parseHexColor(scene.accentHex, accent),
                        isFavorite = scene.id in favoriteIds,
                        modifier = if (isTarget) {
                            Modifier.focusRequester(targetItemRequester!!)
                        } else {
                            Modifier
                        },
                        onFocused = { onSceneFocused(scene, false) },
                        onClick = { onSceneClick(scene) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun SlideshowLaunchCard(
    previewScene: SceneItem,
    imageCount: Int,
    accent: Color,
    modifier: Modifier = Modifier,
    onFocused: () -> Unit,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(14.dp)
    val focusedInk = contrastingOnAccent(accent)

    Box(
        modifier = modifier
            .width(236.dp)
            .height(132.dp)
    ) {
        // Subtle stacked-card deck edge behind the slideshow launcher
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 4.dp, y = (-4).dp)
                .clip(shape)
                .background(accent.copy(alpha = if (isFocused) 0.34f else 0.18f))
                .border(1.dp, accent.copy(alpha = 0.45f), shape)
        )

        Card(
            onClick = onClick,
            modifier = Modifier
                .fillMaxSize()
                .onFocusChanged { focusState ->
                    isFocused = focusState.isFocused
                    if (focusState.isFocused) {
                        onFocused()
                    }
                },
            shape = CardDefaults.shape(shape = shape),
            scale = CardDefaults.scale(focusedScale = 1.075f),
            glow = CardDefaults.glow(
                focusedGlow = Glow(
                    elevationColor = accent.copy(alpha = 0.50f),
                    elevation = 18.dp
                )
            ),
            border = CardDefaults.border(
                border = Border(
                    border = BorderStroke(1.5.dp, accent.copy(alpha = 0.55f)),
                    shape = shape
                ),
                focusedBorder = Border(
                    border = BorderStroke(2.5.dp, accent),
                    shape = shape
                )
            ),
            colors = CardDefaults.colors(
                containerColor = AmbienceColors.Surface,
                focusedContainerColor = AmbienceColors.SurfaceVariant
            )
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                AsyncImage(
                    model = previewScene.thumbnailUri,
                    contentDescription = stringResource(R.string.slideshow_start_card),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to accent.copy(alpha = 0.16f),
                                0.45f to Color(0x9907090E),
                                1.0f to Color(0xEC07090E)
                            )
                        )
                )

                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(bottom = 24.dp)
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(if (isFocused) accent else Color(0xD6111622))
                        .border(1.5.dp, accent.copy(alpha = 0.8f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = if (isFocused) focusedInk else accent,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = stringResource(R.string.slideshow_start_card),
                        color = AmbienceColors.OnSurface,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesomeMotion,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = stringResource(R.string.slideshow_auto_count_fmt, imageCount),
                            color = accent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun SceneCard(
    scene: SceneItem,
    accent: Color,
    isFavorite: Boolean,
    modifier: Modifier = Modifier,
    onFocused: () -> Unit,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(14.dp)

    Card(
        onClick = onClick,
        modifier = modifier
            .width(236.dp)
            .height(132.dp)
            .onFocusChanged { focusState ->
                isFocused = focusState.isFocused
                if (focusState.isFocused) {
                    onFocused()
                }
            },
        shape = CardDefaults.shape(shape = shape),
        scale = CardDefaults.scale(focusedScale = 1.075f),
        glow = CardDefaults.glow(
            focusedGlow = Glow(
                elevationColor = accent.copy(alpha = 0.48f),
                elevation = 18.dp
            )
        ),
        border = CardDefaults.border(
            border = Border(
                border = BorderStroke(1.dp, Color(0x22FFFFFF)),
                shape = shape
            ),
            focusedBorder = Border(
                border = BorderStroke(2.5.dp, accent),
                shape = shape
            )
        ),
        colors = CardDefaults.colors(
            containerColor = AmbienceColors.Surface,
            focusedContainerColor = AmbienceColors.SurfaceVariant
        )
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncImage(
                model = scene.thumbnailUri,
                contentDescription = scene.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            // Gallery-clean scrim: lighter when unfocused so art breathes, crisp on focus
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Transparent,
                            0.48f to Color(if (isFocused) 0x3307090E else 0x1807090E),
                            1.0f to Color(if (isFocused) 0xEC07090E else 0xBE07090E)
                        )
                    )
            )

            if (isFavorite) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .clip(CircleShape)
                        .background(Color(0xAA07090E))
                        .padding(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }

            if (scene.visualType == VisualType.VIDEO) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xB807090E))
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Videocam,
                        contentDescription = null,
                        tint = if (isFocused) accent else AmbienceColors.OnSurface,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = stringResource(R.string.badge_video),
                        color = AmbienceColors.OnSurface,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = scene.title,
                    color = AmbienceColors.OnSurface,
                    fontSize = 14.sp,
                    fontWeight = if (isFocused) FontWeight.Bold else FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (scene.hasAmbienceAudio) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = scene.ambienceLabel,
                            color = if (isFocused) AmbienceColors.OnSurface.copy(alpha = 0.85f) else AmbienceColors.SecondaryText,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else if (scene.hasMusic) {
                        Icon(
                            imageVector = Icons.Rounded.Audiotrack,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = scene.musicTracks.first().title,
                            color = if (isFocused) AmbienceColors.OnSurface.copy(alpha = 0.85f) else AmbienceColors.SecondaryText,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun moodLabel(mood: HomeMood): String = when (mood) {
    HomeMood.ALL -> stringResource(R.string.mood_all)
    HomeMood.COZY_LOUNGE -> stringResource(R.string.mood_cozy_lounge)
    HomeMood.NATURE_SEASONS -> stringResource(R.string.mood_nature_seasons)
    HomeMood.ANIMALS -> stringResource(R.string.mood_animals)
    HomeMood.COSMOS_EPIC -> stringResource(R.string.mood_cosmos_epic)
}

private fun categoryIcon(key: String): ImageVector = when (key.uppercase()) {
    "FIREPLACE" -> Icons.Rounded.Fireplace
    "WINTER" -> Icons.Rounded.AcUnit
    "SEA" -> Icons.Rounded.Waves
    "NATURE" -> Icons.Rounded.Park
    "WINE" -> Icons.Rounded.LocalBar
    "ROMANTIC" -> Icons.Rounded.Favorite
    "DANCE" -> Icons.Rounded.MusicNote
    "FANTASY" -> Icons.Rounded.AutoAwesome
    "LANDSCAPE" -> Icons.Rounded.Landscape
    "SPACE" -> Icons.Rounded.Public
    "VOLCANO" -> Icons.Rounded.Whatshot
    "CHRISTMAS" -> Icons.Rounded.Celebration
    "PETS" -> Icons.Rounded.Pets
    "PREDATOR" -> Icons.Rounded.FilterHdr
    "EAGLE" -> Icons.Rounded.Air
    "SONGBIRD" -> Icons.Rounded.EmojiNature
    "CLOCK" -> Icons.Rounded.History
    else -> Icons.Rounded.Fireplace
}
