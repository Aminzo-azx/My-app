package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.NovelRepository
import com.example.data.local.CoverKeys
import com.example.data.local.NovelWithChapters
import com.example.ui.components.AllNovelsSectionSkeleton
import com.example.ui.components.BookshelfSwimlaneSkeleton
import com.example.ui.components.ContinueReadingSkeleton
import com.example.ui.components.LibraryFilterChipsSkeleton
import com.example.ui.components.LibraryHeaderSkeleton
import com.example.ui.components.LibraryParallaxBackdrop
import com.example.ui.components.LibraryScrollStoryOverlay
import com.example.ui.components.LibrarySearchSkeleton
import com.example.ui.components.ProgressiveSkeletonSlot
import com.example.ui.components.elasticClickable
import com.example.ui.components.elasticScale
import com.example.ui.components.rememberLibraryScrollMotionState
import com.example.ui.components.rememberShimmerPhase
import com.example.ui.theme.AstralMist
import com.example.ui.theme.DeepMysticalBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GlassBarRimTop
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.HeartCrimson
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TemporalBlue
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TrueBlack
import com.example.ui.theme.WarmAmber
import com.example.ui.viewmodel.LibraryUiState
import com.example.ui.viewmodel.LibraryViewModel
import com.example.ui.viewmodel.isProgressiveSlotRevealed
import kotlin.math.roundToInt

/**
 * Wiring composable connecting LibraryViewModel to the stateless discovery feed content.
 */
@Composable
fun LibraryScreen(
    viewModel: LibraryViewModel,
    onOpenForReading: (Long) -> Unit,
    onOpenForListening: (Long) -> Unit,
    modifier: Modifier = Modifier,
    shimmerPhaseProvider: (() -> Float)? = null
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showAddSheet by remember { mutableStateOf(false) }
    val fallbackShimmer = if (shimmerPhaseProvider == null) rememberShimmerPhase() else null
    val resolvedShimmerProvider = shimmerPhaseProvider ?: { fallbackShimmer!!.value }

    LibraryDiscoveryContent(
        uiState = uiState,
        shimmerPhaseProvider = resolvedShimmerProvider,
        onSearchQueryChange = viewModel::onSearchQueryChanged,
        onGenreSelected = viewModel::onGenreSelected,
        onOpenForReading = onOpenForReading,
        onOpenForListening = onOpenForListening,
        onOpenAddNovel = { showAddSheet = true },
        modifier = modifier
    )

    if (showAddSheet) {
        AddNovelBottomSheet(
            onDismiss = { showAddSheet = false },
            onSave = { title, author, genre, synopsis, chapterTitle, content, coverKey, accentHex ->
                viewModel.addOfflineNovel(
                    title = title,
                    author = author,
                    genre = genre,
                    synopsis = synopsis,
                    chapterTitle = chapterTitle,
                    content = content,
                    coverKey = coverKey,
                    accentHex = accentHex
                ) { createdId ->
                    showAddSheet = false
                    onOpenForReading(createdId)
                }
            }
        )
    }
}

@Composable
private fun LibraryDiscoveryContent(
    uiState: LibraryUiState,
    shimmerPhaseProvider: () -> Float,
    onSearchQueryChange: (String) -> Unit,
    onGenreSelected: (String?) -> Unit,
    onOpenForReading: (Long) -> Unit,
    onOpenForListening: (Long) -> Unit,
    onOpenAddNovel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val scrollMotion = rememberLibraryScrollMotionState(listState)
    val contentPadding = PaddingValues(top = 14.dp, bottom = 132.dp)
    val ready = uiState as? LibraryUiState.Ready
    val revealedCount = uiState.revealedSlotCount
    val isDataReady = ready != null

    val selectToRead: (Long) -> Unit = { id ->
        scrollMotion.resetAfterSelection()
        onOpenForReading(id)
    }
    val selectToListen: (Long) -> Unit = { id ->
        scrollMotion.resetAfterSelection()
        onOpenForListening(id)
    }

    val showContinueShelf = ready == null ||
        (ready.continueReading != null && ready.searchQuery.isBlank() && ready.selectedGenre == null)
    val showFavoritesRow = ready?.favoritesRow?.isNotEmpty() == true
    val isEmptySearch = ready != null && ready.filteredNovels.isEmpty()

    // Contiguous visual slot indices so absent optional rows never consume an idle 3-second beat
    var slotCursor = 0
    val headerSlot = slotCursor++
    val searchSlot = slotCursor++
    val chipsSlot = slotCursor++
    val continueSlot = if (showContinueShelf) slotCursor++ else -1
    val featuredSlot = slotCursor++
    val audioSlot = slotCursor++
    val favoritesSlot = if (showFavoritesRow) slotCursor++ else -1
    val allNovelsSlot = slotCursor

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(TrueBlack)
    ) {
        LibraryParallaxBackdrop(
            scrollPixelsProvider = { scrollMotion.scrollPixels },
            modifier = Modifier.fillMaxSize()
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                state = listState,
                userScrollEnabled = !uiState.isInitialSkeletonHold,
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 860.dp)
                    .testTag(if (uiState.isInitialSkeletonHold) "library_skeleton_hold" else "library_feed_list"),
                contentPadding = contentPadding,
                verticalArrangement = Arrangement.spacedBy(22.dp)
            ) {
                item(key = "header") {
                    ProgressiveSkeletonSlot(
                        isRevealed = isProgressiveSlotRevealed(isDataReady, revealedCount, headerSlot),
                        label = "slot_header",
                        skeleton = {
                            LibraryHeaderSkeleton(
                                phaseProvider = shimmerPhaseProvider,
                                modifier = Modifier.padding(horizontal = 20.dp)
                            )
                        },
                        content = {
                            LibraryHeader(
                                onAddNovel = onOpenAddNovel,
                                modifier = Modifier.padding(horizontal = 20.dp)
                            )
                        }
                    )
                }

                item(key = "search") {
                    ProgressiveSkeletonSlot(
                        isRevealed = isProgressiveSlotRevealed(isDataReady, revealedCount, searchSlot),
                        label = "slot_search",
                        skeleton = {
                            LibrarySearchSkeleton(
                                phaseProvider = shimmerPhaseProvider,
                                modifier = Modifier.padding(horizontal = 20.dp)
                            )
                        },
                        content = {
                            LibrarySearchField(
                                query = ready?.searchQuery.orEmpty(),
                                onQueryChange = onSearchQueryChange,
                                modifier = Modifier.padding(horizontal = 20.dp)
                            )
                        }
                    )
                }

                item(key = "filter_chips") {
                    ProgressiveSkeletonSlot(
                        isRevealed = isProgressiveSlotRevealed(isDataReady, revealedCount, chipsSlot),
                        label = "slot_chips",
                        skeleton = {
                            LibraryFilterChipsSkeleton(phaseProvider = shimmerPhaseProvider)
                        },
                        content = {
                            GenreFilterChipRow(
                                genres = ready?.genres.orEmpty(),
                                selectedGenre = ready?.selectedGenre,
                                onSelectGenre = onGenreSelected
                            )
                        }
                    )
                }

                if (showContinueShelf) {
                    item(key = "continue_reading") {
                        ProgressiveSkeletonSlot(
                            isRevealed = isProgressiveSlotRevealed(isDataReady, revealedCount, continueSlot) &&
                                ready?.continueReading != null,
                            label = "slot_continue",
                            skeleton = {
                                ContinueReadingSkeleton(
                                    phaseProvider = shimmerPhaseProvider,
                                    modifier = Modifier.padding(horizontal = 20.dp)
                                )
                            },
                            content = {
                                val continueItem = ready?.continueReading ?: return@ProgressiveSkeletonSlot
                                ContinueReadingShelf(
                                    item = continueItem,
                                    onRead = { selectToRead(continueItem.novel.id) },
                                    onListen = { selectToListen(continueItem.novel.id) },
                                    modifier = Modifier.padding(horizontal = 20.dp)
                                )
                            }
                        )
                    }
                }

                if (isEmptySearch) {
                    item(key = "empty_search") {
                        Surface(
                            color = GlassSurface,
                            shape = RoundedCornerShape(22.dp),
                            border = BorderStroke(1.dp, GlassBarRimTop),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.library_empty_search),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                modifier = Modifier.padding(24.dp)
                            )
                        }
                    }
                } else {
                    item(key = "swimlane_featured") {
                        ProgressiveSkeletonSlot(
                            isRevealed = isProgressiveSlotRevealed(isDataReady, revealedCount, featuredSlot),
                            label = "slot_featured",
                            skeleton = {
                                BookshelfSwimlaneSkeleton(
                                    phaseProvider = shimmerPhaseProvider,
                                    slotTag = "skeleton_slot_featured"
                                )
                            },
                            content = {
                                BookshelfSwimlane(
                                    title = stringResource(R.string.library_row_featured),
                                    items = ready?.featuredRow.orEmpty(),
                                    onClickNovel = selectToRead
                                )
                            }
                        )
                    }

                    item(key = "swimlane_audio") {
                        ProgressiveSkeletonSlot(
                            isRevealed = isProgressiveSlotRevealed(isDataReady, revealedCount, audioSlot),
                            label = "slot_audio",
                            skeleton = {
                                BookshelfSwimlaneSkeleton(
                                    phaseProvider = shimmerPhaseProvider,
                                    slotTag = "skeleton_slot_audio"
                                )
                            },
                            content = {
                                BookshelfSwimlane(
                                    title = stringResource(R.string.library_row_audio),
                                    items = ready?.lateNightAudioRow.orEmpty(),
                                    showAudioBadge = true,
                                    onClickNovel = selectToListen
                                )
                            }
                        )
                    }

                    if (showFavoritesRow) {
                        item(key = "swimlane_favorites") {
                            ProgressiveSkeletonSlot(
                                isRevealed = isProgressiveSlotRevealed(isDataReady, revealedCount, favoritesSlot),
                                label = "slot_favorites",
                                skeleton = {
                                    BookshelfSwimlaneSkeleton(
                                        phaseProvider = shimmerPhaseProvider,
                                        slotTag = "skeleton_slot_favorites"
                                    )
                                },
                                content = {
                                    BookshelfSwimlane(
                                        title = stringResource(R.string.library_row_favorites),
                                        items = ready?.favoritesRow.orEmpty(),
                                        onClickNovel = selectToRead
                                    )
                                }
                            )
                        }
                    }

                    item(key = "all_novels_section") {
                        ProgressiveSkeletonSlot(
                            isRevealed = isProgressiveSlotRevealed(isDataReady, revealedCount, allNovelsSlot),
                            label = "slot_all_novels",
                            skeleton = {
                                AllNovelsSectionSkeleton(phaseProvider = shimmerPhaseProvider)
                            },
                            content = {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.library_all_novels),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = TextPrimary,
                                        modifier = Modifier.padding(horizontal = 20.dp)
                                    )
                                    ready?.filteredNovels.orEmpty().forEach { item ->
                                        CompactShelfListItem(
                                            item = item,
                                            onRead = { selectToRead(item.novel.id) },
                                            onListen = { selectToListen(item.novel.id) },
                                            modifier = Modifier.padding(horizontal = 20.dp)
                                        )
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }

        // Scroll-driven spider web, anchored pointer spider with '?', and reversible blooming rose branch
        LibraryScrollStoryOverlay(
            motionState = scrollMotion,
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
        )
    }
}

@Composable
private fun LibraryHeader(
    onAddNovel: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.library_title),
                style = MaterialTheme.typography.headlineLarge,
                color = PureWhite
            )
            Text(
                text = stringResource(R.string.library_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = AstralMist.copy(alpha = 0.85f)
            )
        }
        val addInteraction = remember { MutableInteractionSource() }
        IconButton(
            onClick = onAddNovel,
            interactionSource = addInteraction,
            modifier = Modifier
                .size(48.dp)
                .elasticScale(addInteraction)
                .clip(CircleShape)
                .background(DeepMysticalBlue)
                .border(1.dp, ElectricCyan.copy(alpha = 0.55f), CircleShape)
                .testTag("add_novel_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = stringResource(R.string.cd_add_novel),
                tint = PureWhite
            )
        }
    }
}

@Composable
private fun LibrarySearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier
            .fillMaxWidth()
            .testTag("library_search_field"),
        singleLine = true,
        shape = RoundedCornerShape(26.dp),
        placeholder = {
            Text(
                text = stringResource(R.string.library_search_hint),
                color = TextMuted
            )
        },
        leadingIcon = {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = ElectricCyan
            )
        },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_clear_search),
                        tint = TextSecondary
                    )
                }
            }
        },
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = SurfaceElevated.copy(alpha = 0.9f),
            unfocusedContainerColor = GlassSurface,
            focusedBorderColor = ElectricCyan,
            unfocusedBorderColor = ElectricCyan.copy(alpha = 0.20f),
            focusedTextColor = PureWhite,
            unfocusedTextColor = PureWhite,
            cursorColor = ElectricCyan
        )
    )
}

@Composable
private fun GenreFilterChipRow(
    genres: List<String>,
    selectedGenre: String?,
    onSelectGenre: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "chip_all") {
            SpotifyFilterPill(
                label = stringResource(R.string.library_filter_all),
                selected = selectedGenre == null,
                onClick = { onSelectGenre(null) }
            )
        }
        items(genres, key = { "chip_$it" }) { genre ->
            SpotifyFilterPill(
                label = genre,
                selected = selectedGenre == genre,
                onClick = { onSelectGenre(genre) }
            )
        }
    }
}

@Composable
private fun SpotifyFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(50)
    Box(
        modifier = modifier
            .height(40.dp)
            .clip(shape)
            .background(if (selected) PureWhite else GlassSurface)
            .border(
                width = 1.dp,
                color = if (selected) ElectricCyan else ElectricCyan.copy(alpha = 0.22f),
                shape = shape
            )
            .elasticClickable(onClick = onClick)
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (selected) DeepMysticalBlue else PureWhite,
            maxLines = 1
        )
    }
}

@Composable
private fun ContinueReadingShelf(
    item: NovelWithChapters,
    onRead: () -> Unit,
    onListen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = Color(item.novel.accentHex)
    val progressPct = (item.progressFraction * 100f).roundToInt()

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = stringResource(R.string.library_continue_reading),
            style = MaterialTheme.typography.titleLarge,
            color = PureWhite
        )

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .elasticClickable(onClick = onRead)
                .testTag("featured_novel_card"),
            color = GlassSurface,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.48f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                DeepMysticalBlue.copy(alpha = 0.62f),
                                SurfaceDark.copy(alpha = 0.90f),
                                TrueBlack.copy(alpha = 0.95f)
                            )
                        )
                    )
                    .padding(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Image(
                        painter = painterResource(id = NovelRepository.coverDrawableRes(item.novel.coverKey)),
                        contentDescription = stringResource(R.string.cd_novel_cover),
                        modifier = Modifier
                            .width(96.dp)
                            .aspectRatio(3f / 4f)
                            .clip(RoundedCornerShape(16.dp))
                            .border(1.dp, GlassBarRimTop, RoundedCornerShape(16.dp)),
                        contentScale = ContentScale.Crop
                    )

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = stringResource(
                                R.string.library_resume_word,
                                item.novel.currentWordIndex + 1,
                                item.novel.currentChapterIndex + 1
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = ElectricCyan
                        )

                        Text(
                            text = item.novel.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = PureWhite,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        Text(
                            text = item.novel.author,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        LinearProgressIndicator(
                            progress = { item.progressFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = ElectricCyan,
                            trackColor = SurfaceElevated
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.library_progress_percent, progressPct),
                                style = MaterialTheme.typography.labelSmall,
                                color = AstralMist
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(SurfaceElevated)
                                        .border(1.dp, ElectricCyan.copy(alpha = 0.4f), CircleShape)
                                        .elasticClickable(onClick = onListen),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Headphones,
                                        contentDescription = stringResource(R.string.tab_listen),
                                        tint = PureWhite,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(PureWhite)
                                        .elasticClickable(onClick = onRead),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                                        contentDescription = stringResource(R.string.tab_read),
                                        tint = DeepMysticalBlue,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BookshelfSwimlane(
    title: String,
    items: List<NovelWithChapters>,
    showAudioBadge: Boolean = false,
    onClickNovel: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = PureWhite,
            modifier = Modifier.padding(horizontal = 20.dp)
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(items, key = { "${title}_${it.novel.id}" }) { item ->
                BookCoverCard(
                    item = item,
                    showAudioBadge = showAudioBadge,
                    onClick = { onClickNovel(item.novel.id) }
                )
            }
        }
    }
}

@Composable
private fun BookCoverCard(
    item: NovelWithChapters,
    showAudioBadge: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = Color(item.novel.accentHex)
    Column(
        modifier = modifier
            .width(138.dp)
            .clip(RoundedCornerShape(18.dp))
            .elasticClickable(onClick = onClick)
            .testTag("novel_card_${item.novel.id}"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(3f / 4f)
                .clip(RoundedCornerShape(18.dp))
                .border(1.dp, accent.copy(alpha = 0.36f), RoundedCornerShape(18.dp))
        ) {
            Image(
                painter = painterResource(id = NovelRepository.coverDrawableRes(item.novel.coverKey)),
                contentDescription = stringResource(R.string.cd_novel_cover),
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Transparent, TrueBlack.copy(alpha = 0.78f))
                        )
                    )
            )
            Surface(
                color = TrueBlack.copy(alpha = 0.72f),
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
            ) {
                Text(
                    text = item.novel.genre,
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
            if (item.novel.isFavorite) {
                Icon(
                    imageVector = Icons.Rounded.Favorite,
                    contentDescription = null,
                    tint = HeartCrimson,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(9.dp)
                        .size(16.dp)
                )
            }
            if (showAudioBadge) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(9.dp)
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(PureWhite.copy(alpha = 0.92f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = DeepMysticalBlue,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Text(
            text = item.novel.title,
            style = MaterialTheme.typography.titleMedium,
            color = PureWhite,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = "${item.novel.author} • ${stringResource(R.string.library_chapters_count, item.chapters.size)}",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CompactShelfListItem(
    item: NovelWithChapters,
    onRead: () -> Unit,
    onListen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = Color(item.novel.accentHex)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .elasticClickable(onClick = onRead),
        color = GlassSurface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.22f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Image(
                painter = painterResource(id = NovelRepository.coverDrawableRes(item.novel.coverKey)),
                contentDescription = stringResource(R.string.cd_novel_cover),
                modifier = Modifier
                    .size(width = 56.dp, height = 74.dp)
                    .clip(RoundedCornerShape(12.dp)),
                contentScale = ContentScale.Crop
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = item.novel.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = PureWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.novel.synopsis,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${item.novel.genre} • ${stringResource(R.string.library_chapters_count, item.chapters.size)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = accent
                )
            }
            val listenInteraction = remember { MutableInteractionSource() }
            IconButton(
                onClick = onListen,
                interactionSource = listenInteraction,
                modifier = Modifier
                    .size(48.dp)
                    .elasticScale(listenInteraction)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Headphones,
                    contentDescription = stringResource(R.string.tab_listen),
                    tint = ElectricCyan
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddNovelBottomSheet(
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        author: String,
        genre: String,
        synopsis: String,
        chapterTitle: String,
        content: String,
        coverKey: String,
        accentHex: Long
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember { mutableStateOf("") }
    var author by remember { mutableStateOf("") }
    var genre by remember { mutableStateOf("") }
    var synopsis by remember { mutableStateOf("") }
    var chapterTitle by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var selectedCover by remember { mutableStateOf(CoverKeys.VOID_CHRONICLE) }
    var showError by remember { mutableStateOf(false) }

    val coverAccents = remember {
        mapOf(
            CoverKeys.VOID_CHRONICLE to 0xFF1E5AE0L,
            CoverKeys.AMBER_OBSERVATORY to 0xFFF59E0BL,
            CoverKeys.EMERALD_OCEAN to 0xFF10B981L,
            CoverKeys.CRIMSON_ECLIPSE to 0xFFF43F5EL
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SurfaceDark,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.add_novel_sheet_title),
                style = MaterialTheme.typography.headlineMedium,
                color = PureWhite
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CoverKeys.all.forEach { key ->
                    val isSelected = selectedCover == key
                    val accent = Color(coverAccents[key] ?: 0xFF1E5AE0L)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(3f / 4f)
                            .clip(RoundedCornerShape(12.dp))
                            .border(
                                width = if (isSelected) 2.5.dp else 1.dp,
                                color = if (isSelected) accent else SurfaceElevated,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .elasticClickable { selectedCover = key }
                    ) {
                        Image(
                            painter = painterResource(id = NovelRepository.coverDrawableRes(key)),
                            contentDescription = stringResource(R.string.cd_novel_cover),
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it; showError = false },
                label = { Text(stringResource(R.string.add_novel_title_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = author,
                onValueChange = { author = it },
                label = { Text(stringResource(R.string.add_novel_author_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = genre,
                onValueChange = { genre = it },
                label = { Text(stringResource(R.string.add_novel_genre_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = synopsis,
                onValueChange = { synopsis = it },
                label = { Text(stringResource(R.string.add_novel_synopsis_label)) },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = chapterTitle,
                onValueChange = { chapterTitle = it },
                label = { Text(stringResource(R.string.add_novel_chapter_title_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = content,
                onValueChange = { content = it; showError = false },
                label = { Text(stringResource(R.string.add_novel_content_label)) },
                minLines = 4,
                maxLines = 8,
                modifier = Modifier.fillMaxWidth()
            )

            if (showError) {
                Text(
                    text = stringResource(R.string.add_novel_validation_error),
                    style = MaterialTheme.typography.bodyMedium,
                    color = WarmAmber
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text(stringResource(R.string.add_novel_cancel), color = TextSecondary)
                }
                Button(
                    onClick = {
                        if (title.isBlank() || content.isBlank()) {
                            showError = true
                        } else {
                            onSave(
                                title,
                                author,
                                genre,
                                synopsis,
                                chapterTitle,
                                content,
                                selectedCover,
                                coverAccents[selectedCover] ?: 0xFF1E5AE0L
                            )
                        }
                    },
                    modifier = Modifier
                        .weight(1.5f)
                        .height(48.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TemporalBlue,
                        contentColor = PureWhite
                    )
                ) {
                    Text(
                        text = stringResource(R.string.add_novel_save),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
