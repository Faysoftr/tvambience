package com.faysoft.tvambience.ui.home

import android.view.KeyEvent as AndroidKeyEvent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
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
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.rounded.Brightness7
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.EmojiNature
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FilterHdr
import androidx.compose.material.icons.rounded.Fireplace
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.material.icons.rounded.LocalBar
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Terrain
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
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
import androidx.tv.material3.IconButton
import androidx.tv.material3.IconButtonDefaults
import androidx.tv.material3.Text
import coil.compose.AsyncImage
import com.faysoft.tvambience.R
import com.faysoft.tvambience.billing.DonationTier
import com.faysoft.tvambience.billing.DonationUiState
import com.faysoft.tvambience.data.model.AmbienceCatalog
import com.faysoft.tvambience.data.model.AmbienceCategory
import com.faysoft.tvambience.data.model.AudioMode
import com.faysoft.tvambience.data.model.SceneItem
import com.faysoft.tvambience.data.model.VisualType
import com.faysoft.tvambience.data.preferences.UserPreferencesState
import com.faysoft.tvambience.ui.components.LiveHeaderClock
import com.faysoft.tvambience.ui.components.TvBrandMark
import com.faysoft.tvambience.ui.components.TvPivotBringIntoViewSpec
import com.faysoft.tvambience.ui.components.requestFocusSafely
import com.faysoft.tvambience.ui.components.themeNeonEdgeDrawer
import com.faysoft.tvambience.ui.theme.AmbienceColors
import com.faysoft.tvambience.ui.theme.contrastingOnAccent
import com.faysoft.tvambience.ui.theme.neonSurfaceBase
import com.faysoft.tvambience.ui.theme.parseHexColor

@OptIn(ExperimentalTvMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    catalog: AmbienceCatalog,
    userPrefs: UserPreferencesState,
    selectedMood: HomeMood,
    lastSelection: HomeSelectionState,
    sleepTimerMinutes: Int?,
    donationUiState: DonationUiState,
    onMoodSelected: (HomeMood) -> Unit,
    onSceneSelected: (SceneItem, String) -> Unit,
    onStartCategorySlideshow: (String) -> Unit,
    onSurpriseMe: () -> Unit,
    onPrepareDonations: () -> Unit,
    onDonateTier: (DonationTier) -> Unit,
    onDismissDonateModal: () -> Unit,
    onSelectDefaultAudioMode: (AudioMode) -> Unit,
    onAdjustDefaultAmbienceVolume: (Float) -> Unit,
    onAdjustDefaultMusicVolume: (Float) -> Unit,
    onCycleSlideshowInterval: () -> Unit,
    onCycleSleepTimer: () -> Unit,
    onCycleClockMode: () -> Unit,
    onCycleDimmerLevel: () -> Unit,
    onCycleAtmosphericEffect: () -> Unit,
    onStepLanguage: (Int) -> Unit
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

    val drawerCatalog = remember(
        catalog,
        userPrefs.favoriteSceneIds,
        userPrefs.recentSceneIds,
        favoritesTitle,
        recentsTitle
    ) {
        HomeCatalogOrganizer.buildDisplayedCatalog(
            catalog = catalog,
            mood = HomeMood.ALL,
            favoriteIds = userPrefs.favoriteSceneIds,
            recentIds = userPrefs.recentSceneIds,
            favoritesTitle = favoritesTitle,
            recentsTitle = recentsTitle
        )
    }

    var isDrawerOpen by remember { mutableStateOf(false) }
    var isSettingsOpen by remember { mutableStateOf(false) }
    var isDonateOpen by remember { mutableStateOf(false) }
    var localSelection by remember(lastSelection) { mutableStateOf(lastSelection) }
    var pendingFocusRequestId by remember { mutableLongStateOf(1L) }
    var handledFocusRequestId by remember { mutableLongStateOf(0L) }

    val focusTarget = remember(displayedCatalog, localSelection) {
        HomeFocusResolver.resolve(displayedCatalog, localSelection)
    }
    val initialCategory = displayedCatalog.categories.getOrNull(focusTarget.categoryIndex)

    var focusedScene by remember { mutableStateOf(focusTarget.scene) }
    var focusedCategory by remember { mutableStateOf(initialCategory) }
    var focusedIsSlideshowCard by remember { mutableStateOf(focusTarget.isSlideshowCard) }

    val columnState = rememberLazyListState(initialFirstVisibleItemIndex = focusTarget.categoryIndex)
    val targetCardFocusRequester = remember { FocusRequester() }

    val favoriteIdsSet = remember(userPrefs.favoriteSceneIds) { userPrefs.favoriteSceneIds.toSet() }

    fun openDrawer() {
        localSelection = HomeSelectionState(
            categoryId = focusedCategory?.id,
            sceneId = focusedScene?.id,
            isSlideshowCard = focusedIsSlideshowCard
        )
        isSettingsOpen = false
        isDonateOpen = false
        isDrawerOpen = true
    }

    fun closeDrawerAndRestoreFocus() {
        isDrawerOpen = false
        pendingFocusRequestId++
    }

    fun openSettingsFromDrawer() {
        isDrawerOpen = false
        isDonateOpen = false
        isSettingsOpen = true
    }

    fun closeSettingsAndRestoreFocus() {
        isSettingsOpen = false
        pendingFocusRequestId++
    }

    fun openDonateFromDrawer() {
        isDrawerOpen = false
        isSettingsOpen = false
        isDonateOpen = true
        onPrepareDonations()
    }

    fun openDonateFromTopBar() {
        localSelection = HomeSelectionState(
            categoryId = focusedCategory?.id,
            sceneId = focusedScene?.id,
            isSlideshowCard = focusedIsSlideshowCard
        )
        isDrawerOpen = false
        isSettingsOpen = false
        isDonateOpen = true
        onPrepareDonations()
    }

    fun closeDonateAndRestoreFocus() {
        isDonateOpen = false
        onDismissDonateModal()
        pendingFocusRequestId++
    }

    fun selectDrawerCategory(categoryId: String) {
        localSelection = HomeSelectionState(
            categoryId = categoryId,
            sceneId = null,
            isSlideshowCard = false
        )
        if (selectedMood != HomeMood.ALL && displayedCatalog.categories.none { it.id == categoryId }) {
            onMoodSelected(HomeMood.ALL)
        }
        isDrawerOpen = false
        pendingFocusRequestId++
    }

    BackHandler(enabled = isDrawerOpen || isSettingsOpen || isDonateOpen) {
        when {
            isDonateOpen -> closeDonateAndRestoreFocus()
            isSettingsOpen -> closeSettingsAndRestoreFocus()
            else -> closeDrawerAndRestoreFocus()
        }
    }

    // Keep Hero editorial data synchronized when remote catalog loads or language changes
    LaunchedEffect(displayedCatalog) {
        val matchedCat = focusedCategory?.id?.let { id ->
            displayedCatalog.categories.firstOrNull { it.id == id }
        }
        val matchedScene = matchedCat?.let { cat ->
            focusedScene?.id?.let { sid -> cat.scenes.firstOrNull { it.id == sid } }
        }
        if (matchedCat != null && matchedScene != null) {
            focusedCategory = matchedCat
            focusedScene = matchedScene
        } else {
            focusedCategory = displayedCatalog.categories.getOrNull(focusTarget.categoryIndex)
            focusedScene = focusTarget.scene
            focusedIsSlideshowCard = focusTarget.isSlideshowCard
        }
    }

    LaunchedEffect(pendingFocusRequestId, displayedCatalog, isDrawerOpen, isSettingsOpen, isDonateOpen) {
        if (!isDrawerOpen && !isSettingsOpen && !isDonateOpen && pendingFocusRequestId != handledFocusRequestId) {
            val targetCategoryId = localSelection.categoryId
            if (targetCategoryId != null &&
                selectedMood != HomeMood.ALL &&
                displayedCatalog.categories.none { it.id == targetCategoryId }
            ) {
                return@LaunchedEffect
            }
            handledFocusRequestId = pendingFocusRequestId
            focusedScene = focusTarget.scene
            focusedCategory = displayedCatalog.categories.getOrNull(focusTarget.categoryIndex)
            focusedIsSlideshowCard = focusTarget.isSlideshowCard
            columnState.scrollToItem(focusTarget.categoryIndex)
            if (focusTarget.scene != null) {
                requestFocusSafely(targetCardFocusRequester)
            }
        }
    }

    LaunchedEffect(selectedMood) {
        if (handledFocusRequestId > 0L && localSelection.categoryId == null) {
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
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl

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
                isSupporter = donationUiState.isSupporter,
                onMoodSelected = { mood ->
                    localSelection = HomeSelectionState()
                    onMoodSelected(mood)
                },
                onOpenCategoryDrawer = ::openDrawer,
                onOpenDonate = ::openDonateFromTopBar,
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
                            onOpenCategoryDrawer = ::openDrawer,
                            onSceneClick = { scene -> onSceneSelected(scene, category.id) },
                            onSlideshowClick = { onStartCategorySlideshow(category.id) }
                        )
                    }
                }
            }
        }

        // 3. Dim Scrim & Overlays: Left Menu Drawer + Centered Settings / Donate Modals
        AnimatedVisibility(
            visible = isDrawerOpen || isSettingsOpen || isDonateOpen,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(180))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xA604060A))
            )
        }

        AnimatedVisibility(
            visible = isDrawerOpen,
            enter = slideInHorizontally(tween(220)) { if (isRtl) it else -it } + fadeIn(tween(180)),
            exit = slideOutHorizontally(tween(180)) { if (isRtl) it else -it } + fadeOut(tween(140)),
            modifier = Modifier.align(Alignment.CenterStart)
        ) {
            HomeCategoryDrawer(
                categories = drawerCatalog.categories,
                activeCategoryId = focusedCategory?.id,
                accent = animatedAccent,
                onOpenSettings = ::openSettingsFromDrawer,
                onOpenDonate = ::openDonateFromDrawer,
                onSelectCategory = ::selectDrawerCategory,
                onDismiss = ::closeDrawerAndRestoreFocus
            )
        }

        AnimatedVisibility(
            visible = isSettingsOpen,
            enter = fadeIn(tween(220)) + scaleIn(tween(240), initialScale = 0.94f),
            exit = fadeOut(tween(180)) + scaleOut(tween(180), targetScale = 0.96f),
            modifier = Modifier.align(Alignment.Center)
        ) {
            HomeSettingsModal(
                userPrefs = userPrefs,
                sleepTimerMinutes = sleepTimerMinutes,
                accent = animatedAccent,
                onSelectAudioMode = onSelectDefaultAudioMode,
                onAdjustAmbienceVolume = onAdjustDefaultAmbienceVolume,
                onAdjustMusicVolume = onAdjustDefaultMusicVolume,
                onCycleSlideshowInterval = onCycleSlideshowInterval,
                onCycleSleepTimer = onCycleSleepTimer,
                onCycleClockMode = onCycleClockMode,
                onCycleDimmerLevel = onCycleDimmerLevel,
                onCycleAtmosphericEffect = onCycleAtmosphericEffect,
                onStepLanguage = onStepLanguage
            )
        }

        AnimatedVisibility(
            visible = isDonateOpen,
            enter = fadeIn(tween(220)) + scaleIn(tween(240), initialScale = 0.94f),
            exit = fadeOut(tween(180)) + scaleOut(tween(180), targetScale = 0.96f),
            modifier = Modifier.align(Alignment.Center)
        ) {
            HomeDonateModal(
                donationUiState = donationUiState,
                accent = animatedAccent,
                onSelectTier = onDonateTier
            )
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

@OptIn(ExperimentalTvMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun HomeTopBar(
    accent: Color,
    selectedMood: HomeMood,
    isSupporter: Boolean,
    onMoodSelected: (HomeMood) -> Unit,
    onOpenCategoryDrawer: () -> Unit,
    onOpenDonate: () -> Unit,
    onSurpriseMe: () -> Unit
) {
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val openDrawerKey = if (isRtl) {
        AndroidKeyEvent.KEYCODE_DPAD_RIGHT
    } else {
        AndroidKeyEvent.KEYCODE_DPAD_LEFT
    }
    val focusedInk = contrastingOnAccent(accent)
    val moodPivotSpec = remember { TvPivotBringIntoViewSpec(parentFraction = 0.08f) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 44.dp, end = 44.dp, top = 18.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Discoverable Menu Button + Brand Identity
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            IconButton(
                onClick = onOpenCategoryDrawer,
                modifier = Modifier
                    .size(34.dp)
                    .onPreviewKeyEvent { event ->
                        if (event.type == KeyEventType.KeyDown &&
                            event.nativeKeyEvent.keyCode == openDrawerKey
                        ) {
                            onOpenCategoryDrawer()
                            true
                        } else {
                            false
                        }
                    },
                shape = IconButtonDefaults.shape(shape = CircleShape),
                scale = IconButtonDefaults.scale(focusedScale = 1.08f),
                colors = IconButtonDefaults.colors(
                    containerColor = neonSurfaceBase(accent, Color(0x99111622), 0.14f),
                    contentColor = AmbienceColors.OnSurface,
                    focusedContainerColor = accent,
                    focusedContentColor = focusedInk
                ),
                border = IconButtonDefaults.border(
                    border = Border(
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
                        shape = CircleShape
                    ),
                    focusedBorder = Border(
                        border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.85f)),
                        shape = CircleShape
                    )
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.Menu,
                    contentDescription = stringResource(R.string.home_open_menu),
                    modifier = Modifier.size(18.dp)
                )
            }

            TvBrandMark(accent = accent)
            Text(
                text = stringResource(R.string.app_name),
                color = AmbienceColors.OnSurface,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
                maxLines = 1
            )
        }

        // Scrollable Mood Quick-Filter Pills (prevents clipping in long translations)
        CompositionLocalProvider(LocalBringIntoViewSpec provides moodPivotSpec) {
            LazyRow(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                itemsIndexed(
                    items = HomeMood.entries,
                    key = { _, mood -> mood.name }
                ) { _, mood ->
                    MoodFilterPill(
                        label = moodLabel(mood),
                        selected = mood == selectedMood,
                        accent = accent,
                        onClick = { onMoodSelected(mood) }
                    )
                }
            }
        }

        // Right Utilities: Donate + Surprise Ambience + Live Clock
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onOpenDonate,
                modifier = Modifier.size(34.dp),
                shape = IconButtonDefaults.shape(shape = CircleShape),
                scale = IconButtonDefaults.scale(focusedScale = 1.08f),
                colors = IconButtonDefaults.colors(
                    containerColor = if (isSupporter) accent.copy(alpha = 0.24f) else Color(0x88111622),
                    contentColor = accent,
                    focusedContainerColor = accent,
                    focusedContentColor = focusedInk
                ),
                border = IconButtonDefaults.border(
                    border = Border(
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isSupporter) accent.copy(alpha = 0.70f) else accent.copy(alpha = 0.45f)
                        ),
                        shape = CircleShape
                    ),
                    focusedBorder = Border(
                        border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.85f)),
                        shape = CircleShape
                    )
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.VolunteerActivism,
                    contentDescription = stringResource(R.string.home_drawer_donate),
                    modifier = Modifier.size(17.dp)
                )
            }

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
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val focusedInk = contrastingOnAccent(accent)
    Button(
        onClick = onClick,
        modifier = modifier,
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

                    Text(
                        text = "•",
                        color = AmbienceColors.MutedText,
                        fontSize = 12.sp
                    )

                    Text(
                        text = stringResource(R.string.home_drawer_edge_hint),
                        color = AmbienceColors.SecondaryText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0x99111622))
                            .border(1.dp, AmbienceColors.GlassBorderSubtle, RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    )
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
    onOpenCategoryDrawer: () -> Unit,
    onSceneClick: (SceneItem) -> Unit,
    onSlideshowClick: () -> Unit
) {
    val accent = parseHexColor(category.accentHex)
    val videoScenes = remember(category) { category.scenes.filter { it.visualType == VisualType.VIDEO } }
    val imageScenes = remember(category) { category.scenes.filter { it.visualType == VisualType.IMAGE } }
    val firstImage = imageScenes.firstOrNull()
    val allowSlideshow = !category.id.startsWith("_") && imageScenes.size > 1
    val firstIsVideo = videoScenes.isNotEmpty()
    val firstIsSlideshow = !firstIsVideo && allowSlideshow && firstImage != null
    val firstIsImage = !firstIsVideo && !firstIsSlideshow && imageScenes.isNotEmpty()
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val openDrawerKey = if (isRtl) {
        AndroidKeyEvent.KEYCODE_DPAD_RIGHT
    } else {
        AndroidKeyEvent.KEYCODE_DPAD_LEFT
    }
    val leftEdgeModifier = remember(onOpenCategoryDrawer, openDrawerKey) {
        Modifier.onPreviewKeyEvent { event ->
            if (event.type == KeyEventType.KeyDown &&
                event.nativeKeyEvent.keyCode == openDrawerKey
            ) {
                onOpenCategoryDrawer()
                true
            } else {
                false
            }
        }
    }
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
                ) { idx, scene ->
                    val isTarget = targetItemRequester != null && !targetSlideshowCard && scene.id == targetSceneId
                    val isLeftmost = firstIsVideo && idx == 0
                    SceneCard(
                        scene = scene,
                        accent = parseHexColor(scene.accentHex, accent),
                        isFavorite = scene.id in favoriteIds,
                        modifier = Modifier
                            .then(if (isLeftmost) leftEdgeModifier else Modifier)
                            .then(if (isTarget) Modifier.focusRequester(targetItemRequester!!) else Modifier),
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
                            modifier = Modifier
                                .then(if (firstIsSlideshow) leftEdgeModifier else Modifier)
                                .then(if (isTarget) Modifier.focusRequester(targetItemRequester!!) else Modifier),
                            onFocused = { onSceneFocused(firstImage, true) },
                            onClick = onSlideshowClick
                        )
                    }
                }

                itemsIndexed(
                    items = imageScenes,
                    key = { _, scene -> "${category.id}_${scene.id}" }
                ) { idx, scene ->
                    val isTarget = targetItemRequester != null && !targetSlideshowCard && scene.id == targetSceneId
                    val isLeftmost = firstIsImage && idx == 0
                    SceneCard(
                        scene = scene,
                        accent = parseHexColor(scene.accentHex, accent),
                        isFavorite = scene.id in favoriteIds,
                        modifier = Modifier
                            .then(if (isLeftmost) leftEdgeModifier else Modifier)
                            .then(if (isTarget) Modifier.focusRequester(targetItemRequester!!) else Modifier),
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
    "SOLAR_SYSTEM" -> Icons.Rounded.Brightness7
    "VOLCANO" -> Icons.Rounded.Whatshot
    "CHRISTMAS" -> Icons.Rounded.Celebration
    "PETS" -> Icons.Rounded.Pets
    "PREDATOR" -> Icons.Rounded.FilterHdr
    "EAGLE" -> Icons.Rounded.Air
    "SONGBIRD" -> Icons.Rounded.EmojiNature
    "SUNSET" -> Icons.Rounded.WbTwilight
    "CLOUDS" -> Icons.Rounded.Cloud
    "MOUNTAINS" -> Icons.Rounded.Terrain
    "RAIN" -> Icons.Rounded.WaterDrop
    "CLOCK" -> Icons.Rounded.History
    else -> Icons.Rounded.Fireplace
}

@OptIn(ExperimentalTvMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun HomeCategoryDrawer(
    categories: List<AmbienceCategory>,
    activeCategoryId: String?,
    accent: Color,
    onOpenSettings: () -> Unit,
    onOpenDonate: () -> Unit,
    onSelectCategory: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val activeIndex = remember(categories, activeCategoryId) {
        categories.indexOfFirst { it.id == activeCategoryId }.coerceAtLeast(0)
    }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = activeIndex)
    val settingsFocusRequester = remember { FocusRequester() }
    val activeItemFocusRequester = remember { FocusRequester() }
    val pivotSpec = remember { TvPivotBringIntoViewSpec(parentFraction = 0.12f) }

    LaunchedEffect(Unit) {
        if (categories.isNotEmpty()) {
            listState.scrollToItem(activeIndex)
            requestFocusSafely(activeItemFocusRequester)
        } else {
            requestFocusSafely(settingsFocusRequester)
        }
    }

    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val closeDrawerKey = if (isRtl) AndroidKeyEvent.KEYCODE_DPAD_LEFT else AndroidKeyEvent.KEYCODE_DPAD_RIGHT
    val stayInDrawerKey = if (isRtl) AndroidKeyEvent.KEYCODE_DPAD_RIGHT else AndroidKeyEvent.KEYCODE_DPAD_LEFT

    Column(
        modifier = Modifier
            .padding(end = 20.dp)
            .width(304.dp)
            .fillMaxHeight()
            .themeNeonEdgeDrawer(
                accent = accent,
                cornerRadius = 24.dp,
                glowSpread = 18.dp,
                glowAlpha = 0.28f
            )
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown) {
                    when (event.nativeKeyEvent.keyCode) {
                        closeDrawerKey -> {
                            onDismiss()
                            true
                        }

                        stayInDrawerKey -> true

                        else -> false
                    }
                } else {
                    false
                }
            }
            .padding(horizontal = 18.dp, vertical = 22.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Drawer Header
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                TvBrandMark(accent = accent)
                Text(
                    text = stringResource(R.string.home_drawer_title),
                    color = AmbienceColors.OnSurface,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(accent.copy(alpha = 0.22f))
                        .padding(horizontal = 9.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "${categories.size}",
                        color = accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Text(
                text = stringResource(R.string.home_drawer_hint),
                color = AmbienceColors.SecondaryText,
                fontSize = 11.sp
            )
        }

        // Top Pinned Settings Action
        val settingsFocusedInk = contrastingOnAccent(accent)
        Button(
            onClick = onOpenSettings,
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(settingsFocusRequester),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            shape = ButtonDefaults.shape(shape = RoundedCornerShape(12.dp)),
            scale = ButtonDefaults.scale(focusedScale = 1.03f),
            colors = ButtonDefaults.colors(
                containerColor = accent.copy(alpha = 0.16f),
                contentColor = AmbienceColors.OnSurface,
                focusedContainerColor = accent,
                focusedContentColor = settingsFocusedInk
            ),
            border = ButtonDefaults.border(
                border = Border(
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                    shape = RoundedCornerShape(12.dp)
                ),
                focusedBorder = Border(
                    border = BorderStroke(2.dp, Color.White.copy(alpha = 0.85f)),
                    shape = RoundedCornerShape(12.dp)
                )
            )
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = null,
                    modifier = Modifier.size(19.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.home_drawer_settings),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.home_drawer_settings_subtitle),
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.graphicsLayer { alpha = 0.78f }
                    )
                }
            }
        }

        // Support / Donate Action
        Button(
            onClick = onOpenDonate,
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            shape = ButtonDefaults.shape(shape = RoundedCornerShape(12.dp)),
            scale = ButtonDefaults.scale(focusedScale = 1.03f),
            colors = ButtonDefaults.colors(
                containerColor = Color(0x881B2334),
                contentColor = AmbienceColors.OnSurface,
                focusedContainerColor = accent,
                focusedContentColor = settingsFocusedInk
            ),
            border = ButtonDefaults.border(
                border = Border(
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.42f)),
                    shape = RoundedCornerShape(12.dp)
                ),
                focusedBorder = Border(
                    border = BorderStroke(2.dp, Color.White.copy(alpha = 0.85f)),
                    shape = RoundedCornerShape(12.dp)
                )
            )
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Rounded.VolunteerActivism,
                    contentDescription = null,
                    modifier = Modifier.size(19.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.home_drawer_donate),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.home_drawer_donate_subtitle),
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.graphicsLayer { alpha = 0.78f }
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(AmbienceColors.GlassBorderSubtle)
        )

        // Category Jump List
        CompositionLocalProvider(LocalBringIntoViewSpec provides pivotSpec) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                itemsIndexed(
                    items = categories,
                    key = { _, cat -> "drawer_${cat.id}" }
                ) { idx, category ->
                    val catAccent = parseHexColor(category.accentHex, accent)
                    val isActive = category.id == activeCategoryId
                    val focusedInk = contrastingOnAccent(catAccent)

                    Button(
                        onClick = { onSelectCategory(category.id) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (idx == activeIndex) {
                                    Modifier.focusRequester(activeItemFocusRequester)
                                } else {
                                    Modifier
                                }
                            ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        shape = ButtonDefaults.shape(shape = RoundedCornerShape(12.dp)),
                        scale = ButtonDefaults.scale(focusedScale = 1.03f),
                        colors = ButtonDefaults.colors(
                            containerColor = if (isActive) catAccent.copy(alpha = 0.20f) else Color(0x66161C2B),
                            contentColor = AmbienceColors.OnSurface,
                            focusedContainerColor = catAccent,
                            focusedContentColor = focusedInk
                        ),
                        border = ButtonDefaults.border(
                            border = Border(
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (isActive) catAccent.copy(alpha = 0.70f) else AmbienceColors.GlassBorderSubtle
                                ),
                                shape = RoundedCornerShape(12.dp)
                            ),
                            focusedBorder = Border(
                                border = BorderStroke(2.dp, Color.White.copy(alpha = 0.85f)),
                                shape = RoundedCornerShape(12.dp)
                            )
                        )
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = categoryIcon(category.iconKey),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = category.title,
                                fontSize = 14.sp,
                                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${category.scenes.size}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.graphicsLayer { alpha = 0.78f }
                            )
                        }
                    }
                }
            }
        }
    }
}
