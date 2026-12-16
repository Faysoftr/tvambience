package com.faysoft.tvambience.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.rounded.Image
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import coil.compose.AsyncImage
import com.faysoft.tvambience.R
import com.faysoft.tvambience.data.model.AmbienceCatalog
import com.faysoft.tvambience.data.model.AmbienceCategory
import com.faysoft.tvambience.data.model.SceneItem
import com.faysoft.tvambience.data.model.VisualType
import com.faysoft.tvambience.ui.theme.AmbienceColors
import com.faysoft.tvambience.ui.theme.parseHexColor

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun HomeScreen(
    catalog: AmbienceCatalog,
    lastSelection: HomeSelectionState,
    onSceneSelected: (SceneItem) -> Unit,
    onStartCategorySlideshow: (String) -> Unit
) {
    val focusTarget = remember(catalog, lastSelection) {
        HomeFocusResolver.resolve(catalog, lastSelection)
    }
    val initialCategory = catalog.categories.getOrNull(focusTarget.categoryIndex)

    var focusedScene by remember(focusTarget) { mutableStateOf(focusTarget.scene) }
    var focusedCategory by remember(focusTarget) { mutableStateOf(initialCategory) }
    var focusedIsSlideshowCard by remember(focusTarget) { mutableStateOf(focusTarget.isSlideshowCard) }

    val columnState = rememberLazyListState(initialFirstVisibleItemIndex = focusTarget.categoryIndex)
    val targetCardFocusRequester = remember { FocusRequester() }

    LaunchedEffect(focusTarget) {
        if (focusTarget.scene != null) {
            columnState.scrollToItem(focusTarget.categoryIndex)
            for (attempt in 0 until 6) {
                withFrameNanos { }
                if (runCatching { targetCardFocusRequester.requestFocus() }.isSuccess) {
                    break
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AmbienceColors.Background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top ~42% Hero Preview
            HeroPreviewSection(
                scene = focusedScene,
                category = focusedCategory,
                isSlideshowCard = focusedIsSlideshowCard,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.42f)
            )

            // Bottom ~58% Category Rows
            LazyColumn(
                state = columnState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.58f),
                contentPadding = PaddingValues(top = 12.dp, bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                itemsIndexed(
                    items = catalog.categories,
                    key = { _, cat -> cat.id }
                ) { catIndex, category ->
                    val isTargetCategory = catIndex == focusTarget.categoryIndex
                    CategoryRow(
                        category = category,
                        initialRowIndex = if (isTargetCategory) focusTarget.rowItemIndex else 0,
                        targetSceneId = if (isTargetCategory) focusTarget.scene?.id else null,
                        targetSlideshowCard = isTargetCategory && focusTarget.isSlideshowCard,
                        targetItemRequester = if (isTargetCategory) targetCardFocusRequester else null,
                        onSceneFocused = { scene, isSlideshow ->
                            focusedScene = scene
                            focusedCategory = category
                            focusedIsSlideshowCard = isSlideshow
                        },
                        onSceneClick = onSceneSelected,
                        onSlideshowClick = { onStartCategorySlideshow(category.id) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun HeroPreviewSection(
    scene: SceneItem?,
    category: AmbienceCategory?,
    isSlideshowCard: Boolean,
    modifier: Modifier = Modifier
) {
    val accent = scene?.let { parseHexColor(it.accentHex) } ?: AmbienceColors.WarmAmber
    val imageCount = category?.scenes?.count { it.visualType == VisualType.IMAGE } ?: 0

    Box(modifier = modifier) {
        if (scene != null) {
            AsyncImage(
                model = scene.thumbnailUri,
                contentDescription = scene.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Left & bottom gradient scrims for crisp TV legibility
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to Color(0xF00B0D12),
                        0.48f to Color(0xB80B0D12),
                        1.0f to Color(0x330B0D12)
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color(0x660B0D12),
                        0.55f to Color.Transparent,
                        1.0f to AmbienceColors.Background
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 48.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Brand header row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(accent)
                )
                Text(
                    text = stringResource(R.string.app_name).uppercase(),
                    color = AmbienceColors.OnSurface,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp
                )
                Text(
                    text = "•  ${stringResource(R.string.brand_tagline)}",
                    color = AmbienceColors.SecondaryText,
                    fontSize = 13.sp
                )
            }

            if (scene != null) {
                Column(
                    modifier = Modifier.fillMaxWidth(0.64f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (category != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(accent.copy(alpha = 0.22f))
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = categoryIcon(category.iconKey),
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = category.title,
                                color = accent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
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
                            "Bu temaya ait $imageCount resim seçtiğin sürede sinematik geçişle döner."
                        } else {
                            scene.subtitle
                        },
                        color = AmbienceColors.SecondaryText,
                        fontSize = 15.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        if (isSlideshowCard) {
                            HeroBadge(
                                icon = Icons.Rounded.AutoAwesomeMotion,
                                text = "$imageCount Resim Slayt"
                            )
                        } else {
                            HeroBadge(
                                icon = if (scene.visualType == VisualType.VIDEO) {
                                    Icons.Rounded.Videocam
                                } else {
                                    Icons.Rounded.Image
                                },
                                text = if (scene.visualType == VisualType.VIDEO) {
                                    stringResource(R.string.badge_video)
                                } else {
                                    stringResource(R.string.badge_image)
                                }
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
                                text = "${scene.musicTracks.size} Müzik"
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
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
                                    "Slaytı başlatmak için OK tuşuna basın"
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
}

@Composable
private fun HeroBadge(icon: ImageVector, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xAA1B2230))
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

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun CategoryRow(
    category: AmbienceCategory,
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
    val rowState = rememberLazyListState(initialFirstVisibleItemIndex = initialRowIndex)

    LaunchedEffect(targetItemRequester, initialRowIndex) {
        if (targetItemRequester != null) {
            rowState.scrollToItem(initialRowIndex)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.padding(horizontal = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = categoryIcon(category.iconKey),
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = category.title,
                color = AmbienceColors.OnSurface,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold
            )
            val countSummary = if (videoScenes.isEmpty()) {
                "•  ${imageScenes.size} Sahne"
            } else {
                "•  ${videoScenes.size} Video • ${imageScenes.size} Resim"
            }
            Text(
                text = countSummary,
                color = AmbienceColors.SecondaryText,
                fontSize = 13.sp
            )
        }

        LazyRow(
            state = rowState,
            contentPadding = PaddingValues(horizontal = 48.dp),
            horizontalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Video scenes first
            itemsIndexed(
                items = videoScenes,
                key = { _, scene -> scene.id }
            ) { _, scene ->
                val isTarget = targetItemRequester != null && !targetSlideshowCard && scene.id == targetSceneId
                SceneCard(
                    scene = scene,
                    accent = parseHexColor(scene.accentHex, accent),
                    modifier = if (isTarget) {
                        Modifier.focusRequester(targetItemRequester!!)
                    } else {
                        Modifier
                    },
                    onFocused = { onSceneFocused(scene, false) },
                    onClick = { onSceneClick(scene) }
                )
            }

            // Dedicated Category Slideshow Play Card
            if (firstImage != null && imageScenes.size > 1) {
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

            // Individual themed image scenes
            itemsIndexed(
                items = imageScenes,
                key = { _, scene -> scene.id }
            ) { _, scene ->
                val isTarget = targetItemRequester != null && !targetSlideshowCard && scene.id == targetSceneId
                SceneCard(
                    scene = scene,
                    accent = parseHexColor(scene.accentHex, accent),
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

    Card(
        onClick = onClick,
        modifier = modifier
            .width(232.dp)
            .height(132.dp)
            .onFocusChanged { focusState ->
                isFocused = focusState.isFocused
                if (focusState.isFocused) {
                    onFocused()
                }
            },
        shape = CardDefaults.shape(shape = RoundedCornerShape(14.dp)),
        scale = CardDefaults.scale(focusedScale = 1.07f),
        border = CardDefaults.border(
            border = Border(
                border = BorderStroke(1.5.dp, accent.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(14.dp)
            ),
            focusedBorder = Border(
                border = BorderStroke(2.5.dp, accent),
                shape = RoundedCornerShape(14.dp)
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
                            0.0f to Color(0x880B0D12),
                            1.0f to Color(0xEE0B0D12)
                        )
                    )
            )

            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(bottom = 22.dp)
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(if (isFocused) accent else Color(0xCC161B26)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = if (isFocused) Color(0xFF140B04) else accent,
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
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = "Otomatik Geçiş • $imageCount Resim",
                        color = accent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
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
    modifier: Modifier = Modifier,
    onFocused: () -> Unit,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }

    Card(
        onClick = onClick,
        modifier = modifier
            .width(232.dp)
            .height(132.dp)
            .onFocusChanged { focusState ->
                isFocused = focusState.isFocused
                if (focusState.isFocused) {
                    onFocused()
                }
            },
        shape = CardDefaults.shape(shape = RoundedCornerShape(14.dp)),
        scale = CardDefaults.scale(focusedScale = 1.07f),
        border = CardDefaults.border(
            focusedBorder = Border(
                border = BorderStroke(2.5.dp, accent),
                shape = RoundedCornerShape(14.dp)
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

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color(0x22000000),
                            0.5f to Color(0x33000000),
                            1.0f to Color(0xDD0B0D12)
                        )
                    )
            )

            // Top-right visual type pill
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xAA0B0D12))
                    .padding(horizontal = 7.dp, vertical = 3.dp)
            ) {
                Icon(
                    imageVector = if (scene.visualType == VisualType.VIDEO) {
                        Icons.Rounded.Videocam
                    } else {
                        Icons.Rounded.Image
                    },
                    contentDescription = null,
                    tint = if (isFocused) accent else AmbienceColors.OnSurface,
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    text = if (scene.visualType == VisualType.VIDEO) "VİDEO" else "GÖRSEL",
                    color = AmbienceColors.OnSurface,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // Bottom title & sound indicator
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = scene.title,
                    color = AmbienceColors.OnSurface,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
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
                            color = AmbienceColors.SecondaryText,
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
                            color = AmbienceColors.SecondaryText,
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
    else -> Icons.Rounded.Fireplace
}
