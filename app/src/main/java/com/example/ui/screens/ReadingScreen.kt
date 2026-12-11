package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.example.R
import com.example.audio.streamAmbientSound
import com.example.data.local.AmbientMode
import com.example.data.local.IndexedParagraph
import com.example.ui.components.AmbientReaderBackground
import com.example.ui.components.ShimmerBox
import com.example.ui.components.elasticClickable
import com.example.ui.components.elasticScale
import com.example.ui.components.rememberShimmerPhase
import com.example.ui.theme.AstralMist
import com.example.ui.theme.CairoFontFamily
import com.example.ui.theme.DeepMysticalBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.GlassBarFill
import com.example.ui.theme.GlassBarRimTop
import com.example.ui.theme.GlassPopoverFill
import com.example.ui.theme.GlassReaderBorder
import com.example.ui.theme.GlassReaderFill
import com.example.ui.theme.LoraFontFamily
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.TemporalBlue
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TrueBlack
import com.example.ui.viewmodel.ReaderEvent
import com.example.ui.viewmodel.ReaderUiState
import kotlinx.coroutines.flow.Flow
import kotlin.math.roundToInt

private const val WORD_ANNOTATION_TAG = "word"
private val POPOVER_PUNCTUATION = charArrayOf(
    '"', '\'', '“', '”', '‘', '’', '«', '»', '.', ',', '،', '؛', ':', ';', '!', '?', '؟'
)

private data class SelectedWordAnchor(
    val wordIndex: Int,
    val rawText: String,
    val previewText: String,
    val localOffsetPx: IntOffset
)

/**
 * Glassmorphic reading view backed by switchable animated ambient atmospheres (cyclic mystical
 * blue flame, night rainfall with ripples, or OLED stillness) with lifecycle-bound offline ambient
 * sound and word-anchored "Save progress here" popover bookmarking.
 */
@Composable
fun ReadingScreen(
    state: ReaderUiState,
    isTabVisible: Boolean,
    jumpEvents: Flow<ReaderEvent.JumpToParagraph>,
    onSaveWordBookmark: (wordIndex: Int, rawWord: String) -> Unit,
    onResumeAnchor: () -> Unit,
    onSelectChapter: (Int) -> Unit,
    onSetAmbientMode: (AmbientMode) -> Unit,
    onToggleAmbientSound: () -> Unit,
    onOpenToc: () -> Unit,
    onOpenTypography: () -> Unit,
    onOpenAddChapter: () -> Unit,
    onDeleteNovel: () -> Unit,
    modifier: Modifier = Modifier
) {
    when (state) {
        ReaderUiState.Loading -> ReadingLoadingPlaceholder(modifier = modifier)
        is ReaderUiState.Ready -> {
            val lifecycleOwner = LocalLifecycleOwner.current
            LaunchedEffect(
                lifecycleOwner,
                isTabVisible,
                state.preferences.ambientMode,
                state.preferences.ambientSoundEnabled
            ) {
                if (isTabVisible && state.preferences.ambientSoundEnabled && state.preferences.ambientMode != AmbientMode.OFF) {
                    lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                        streamAmbientSound(state.preferences.ambientMode)
                    }
                }
            }

            ReadingScreenContent(
                state = state,
                jumpEvents = jumpEvents,
                onSaveWordBookmark = onSaveWordBookmark,
                onResumeAnchor = onResumeAnchor,
                onSelectChapter = onSelectChapter,
                onSetAmbientMode = onSetAmbientMode,
                onToggleAmbientSound = onToggleAmbientSound,
                onOpenToc = onOpenToc,
                onOpenTypography = onOpenTypography,
                onOpenAddChapter = onOpenAddChapter,
                onDeleteNovel = onDeleteNovel,
                modifier = modifier
            )
        }
    }
}

@Composable
private fun ReadingLoadingPlaceholder(modifier: Modifier = Modifier) {
    val shimmerPhase = rememberShimmerPhase()
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(TrueBlack)
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 24.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ShimmerBox(
            phaseProvider = { shimmerPhase.value },
            modifier = Modifier.fillMaxWidth(0.55f).height(26.dp),
            shape = RoundedCornerShape(10.dp)
        )
        ShimmerBox(
            phaseProvider = { shimmerPhase.value },
            modifier = Modifier.fillMaxWidth(0.8f).height(38.dp),
            shape = RoundedCornerShape(50)
        )
        Spacer(modifier = Modifier.height(8.dp))
        ShimmerBox(
            phaseProvider = { shimmerPhase.value },
            modifier = Modifier.fillMaxWidth().height(340.dp),
            shape = RoundedCornerShape(26.dp)
        )
    }
}

@Composable
fun ReadingScreenContent(
    state: ReaderUiState.Ready,
    jumpEvents: Flow<ReaderEvent.JumpToParagraph>,
    onSaveWordBookmark: (wordIndex: Int, rawWord: String) -> Unit,
    onResumeAnchor: () -> Unit,
    onSelectChapter: (Int) -> Unit,
    onSetAmbientMode: (AmbientMode) -> Unit,
    onToggleAmbientSound: () -> Unit,
    onOpenToc: () -> Unit,
    onOpenTypography: () -> Unit,
    onOpenAddChapter: () -> Unit,
    onDeleteNovel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val (glowBg, glowAccent) = highlightColors(state.preferences.highlightTheme)
    val bookmarkedWords = state.chapterBookmarkedWordIndices
    val textFont = if (state.novel.languageCode.startsWith("ar")) CairoFontFamily else LoraFontFamily

    var rootWindowOrigin by remember { mutableStateOf(Offset.Zero) }
    var selectedWord by remember(state.novel.id, state.currentChapterIndex) {
        mutableStateOf<SelectedWordAnchor?>(null)
    }
    var overflowExpanded by remember { mutableStateOf(false) }

    // Dismiss the word toolbar cleanly whenever the reader starts scrolling
    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress && selectedWord != null) {
            selectedWord = null
        }
    }

    // Jump straight to saved word anchor on initial open of a novel/chapter that has one
    LaunchedEffect(state.novel.id, state.currentChapterIndex) {
        if (state.savedAnchorWord.isNotBlank() && state.savedWordIndex > 0) {
            val targetParagraph = state.paragraphIndexForWord(state.savedWordIndex)
            if (targetParagraph > 0) {
                listState.scrollToItem(index = targetParagraph + 1)
            }
        } else {
            listState.scrollToItem(index = 0)
        }
    }

    LaunchedEffect(jumpEvents) {
        jumpEvents.collect { request ->
            selectedWord = null
            // +1 skips the chapter header row
            listState.animateScrollToItem(index = (request.paragraphIndex + 1).coerceAtLeast(0))
        }
    }

    val navBottomPadding = with(density) { WindowInsets.navigationBars.getBottom(this).toDp() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(TrueBlack)
            .onGloballyPositioned { coords -> rootWindowOrigin = coords.positionInWindow() }
            .testTag("reading_screen")
    ) {
        // Parallax ambient atmosphere behind the translucent glass panel
        AmbientReaderBackground(
            mode = state.preferences.ambientMode,
            scrollPixelsProvider = {
                listState.firstVisibleItemIndex * 240f + listState.firstVisibleItemScrollOffset
            },
            modifier = Modifier.fillMaxSize()
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Compact Top Glass Reader Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 700.dp)
                    .padding(start = 18.dp, end = 8.dp, top = 6.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = state.novel.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val pct = (state.wordProgressFraction * 100f).roundToInt()
                    Text(
                        text = "${stringResource(R.string.reader_chapter_label, state.currentChapter.chapterNumber)} · ${stringResource(R.string.library_progress_percent, pct)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = glowAccent,
                        maxLines = 1
                    )
                }

                IconButton(
                    onClick = onOpenToc,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("reader_toc_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.FormatListBulleted,
                        contentDescription = stringResource(R.string.cd_toc),
                        tint = PureWhite.copy(alpha = 0.9f)
                    )
                }

                TextButton(
                    onClick = onOpenTypography,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("reader_font_button")
                ) {
                    Text(
                        text = "A",
                        style = MaterialTheme.typography.titleLarge,
                        color = PureWhite,
                        fontWeight = FontWeight.Bold
                    )
                }

                Box {
                    IconButton(
                        onClick = { overflowExpanded = true },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("reader_more_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = stringResource(R.string.cd_more_options),
                            tint = PureWhite.copy(alpha = 0.9f)
                        )
                    }
                    DropdownMenu(
                        expanded = overflowExpanded,
                        onDismissRequest = { overflowExpanded = false },
                        containerColor = SurfaceDark
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.reader_add_chapter), color = TextPrimary) },
                            onClick = {
                                overflowExpanded = false
                                onOpenAddChapter()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.reader_delete_novel), color = ErrorCrimson) },
                            onClick = {
                                overflowExpanded = false
                                onDeleteNovel()
                            }
                        )
                    }
                }
            }

            // Ambient Mode Selector + Independent Ambient Sound Toggle
            AmbientControlStrip(
                activeMode = state.preferences.ambientMode,
                soundEnabled = state.preferences.ambientSoundEnabled,
                onSelectMode = onSetAmbientMode,
                onToggleSound = onToggleAmbientSound,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 700.dp)
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            )

            // Quick Resume Reading Point chip or subtle word-bookmark hint
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 700.dp)
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (state.savedAnchorWord.isNotBlank()) {
                    Surface(
                        color = DeepMysticalBlue.copy(alpha = 0.62f),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.48f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .elasticClickable(onClick = onResumeAnchor)
                            .testTag("reader_resume_anchor_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MyLocation,
                                contentDescription = null,
                                tint = ElectricCyan,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = stringResource(R.string.reader_resume_anchor, state.savedAnchorWord),
                                style = MaterialTheme.typography.labelMedium,
                                color = PureWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                } else {
                    Text(
                        text = stringResource(R.string.reader_tap_word_tip),
                        style = MaterialTheme.typography.labelSmall,
                        color = AstralMist.copy(alpha = 0.72f),
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                    )
                }
            }

            // Translucent Glassmorphic Reading Overlay Frame
            val glassShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 700.dp)
                    .padding(start = 12.dp, end = 12.dp, top = 6.dp)
                    .clip(glassShape)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                GlassReaderFill.copy(alpha = 0.78f),
                                GlassReaderFill.copy(alpha = 0.62f),
                                GlassReaderFill.copy(alpha = 0.74f)
                            )
                        )
                    )
                    .border(
                        width = 1.dp,
                        brush = Brush.verticalGradient(
                            colors = listOf(GlassReaderBorder, GlassReaderBorder.copy(alpha = 0.08f))
                        ),
                        shape = glassShape
                    )
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 22.dp,
                        end = 22.dp,
                        top = 24.dp,
                        bottom = 124.dp + navBottomPadding
                    ),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    item(key = "chapter_header_${state.currentChapter.id}") {
                        Column(
                            modifier = Modifier.padding(bottom = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.reader_chapter_label,
                                    state.currentChapter.chapterNumber
                                ),
                                style = MaterialTheme.typography.labelLarge,
                                color = glowAccent
                            )
                            Text(
                                text = state.currentChapter.title,
                                style = MaterialTheme.typography.headlineMedium,
                                color = PureWhite,
                                fontWeight = FontWeight.Bold
                            )
                            Box(
                                modifier = Modifier
                                    .padding(top = 6.dp)
                                    .width(48.dp)
                                    .height(2.5.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        Brush.horizontalGradient(listOf(glowAccent, Color.Transparent))
                                    )
                            )
                        }
                    }

                    items(
                        items = state.paragraphs,
                        key = { "${state.currentChapter.id}_p_${it.index}" }
                    ) { paragraph ->
                        SelectableWordParagraph(
                            paragraph = paragraph,
                            fontFamily = textFont,
                            fontSizeSp = state.preferences.fontSizeSp,
                            lineSpacingMultiplier = state.preferences.lineSpacingMultiplier,
                            savedWordIndex = if (state.savedAnchorWord.isNotBlank()) state.savedWordIndex else -1,
                            selectedWordIndex = selectedWord?.wordIndex ?: -1,
                            bookmarkedWords = bookmarkedWords,
                            glowBg = glowBg,
                            glowAccent = glowAccent,
                            rootWindowOrigin = rootWindowOrigin,
                            onWordTapped = { anchor ->
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedWord = anchor
                            }
                        )
                    }

                    item(key = "chapter_footer_${state.currentChapter.id}") {
                        ChapterProgressFooter(
                            chapterNumber = state.currentChapter.chapterNumber,
                            savedWordDisplay = (state.savedWordIndex + 1).coerceAtMost(state.totalWords.coerceAtLeast(1)),
                            totalWords = state.totalWords.coerceAtLeast(1),
                            progressFraction = state.wordProgressFraction,
                            accent = glowAccent,
                            hasPrevious = state.currentChapterIndex > 0,
                            hasNext = state.currentChapterIndex < state.chapters.lastIndex,
                            onPrevious = { onSelectChapter(state.currentChapterIndex - 1) },
                            onNext = { onSelectChapter(state.currentChapterIndex + 1) }
                        )
                    }
                }
            }
        }

        // Ultra-compact Floating Word Selection Popover ("Save progress here")
        val currentSelection = selectedWord
        if (currentSelection != null) {
            val verticalGapPx = with(density) { 10.dp.roundToPx() }
            val edgeMarginPx = with(density) { 16.dp.roundToPx() }
            val positionProvider = remember(currentSelection.localOffsetPx, verticalGapPx, edgeMarginPx) {
                object : PopupPositionProvider {
                    override fun calculatePosition(
                        anchorBounds: IntRect,
                        windowSize: IntSize,
                        layoutDirection: LayoutDirection,
                        popupContentSize: IntSize
                    ): IntOffset {
                        val absX = anchorBounds.left + currentSelection.localOffsetPx.x
                        val absY = anchorBounds.top + currentSelection.localOffsetPx.y
                        val desiredX = (absX - popupContentSize.width / 2)
                            .coerceIn(edgeMarginPx, (windowSize.width - popupContentSize.width - edgeMarginPx).coerceAtLeast(edgeMarginPx))
                        val aboveY = absY - popupContentSize.height - verticalGapPx
                        val desiredY = if (aboveY >= edgeMarginPx * 3) {
                            aboveY
                        } else {
                            (absY + verticalGapPx * 4).coerceAtMost(
                                (windowSize.height - popupContentSize.height - edgeMarginPx).coerceAtLeast(edgeMarginPx)
                            )
                        }
                        return IntOffset(desiredX, desiredY)
                    }
                }
            }

            Popup(
                popupPositionProvider = positionProvider,
                onDismissRequest = { selectedWord = null },
                properties = PopupProperties(focusable = true)
            ) {
                val visibleState = remember(currentSelection.wordIndex) {
                    MutableTransitionState(false).apply { targetState = true }
                }
                AnimatedVisibility(
                    visibleState = visibleState,
                    enter = fadeIn() + scaleIn(initialScale = 0.88f),
                    exit = fadeOut() + scaleOut(targetScale = 0.9f)
                ) {
                    WordBookmarkPopover(
                        wordPreview = currentSelection.previewText,
                        onSave = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onSaveWordBookmark(currentSelection.wordIndex, currentSelection.rawText)
                            selectedWord = null
                        },
                        onDismiss = { selectedWord = null }
                    )
                }
            }
        }
    }
}

@Composable
private fun AmbientControlStrip(
    activeMode: AmbientMode,
    soundEnabled: Boolean,
    onSelectMode: (AmbientMode) -> Unit,
    onToggleSound: () -> Unit,
    modifier: Modifier = Modifier
) {
    val soundInteraction = remember { MutableInteractionSource() }
    val soundActive = soundEnabled && activeMode != AmbientMode.OFF

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AmbientModeChip(
                label = stringResource(R.string.reader_ambient_flame),
                icon = Icons.Rounded.LocalFireDepartment,
                selected = activeMode == AmbientMode.BLUE_FLAME,
                onClick = { onSelectMode(AmbientMode.BLUE_FLAME) },
                modifier = Modifier.testTag("ambient_chip_flame")
            )
            AmbientModeChip(
                label = stringResource(R.string.reader_ambient_rain),
                icon = Icons.Rounded.WaterDrop,
                selected = activeMode == AmbientMode.RAIN,
                onClick = { onSelectMode(AmbientMode.RAIN) },
                modifier = Modifier.testTag("ambient_chip_rain")
            )
            AmbientModeChip(
                label = stringResource(R.string.reader_ambient_off),
                icon = Icons.Rounded.NightsStay,
                selected = activeMode == AmbientMode.OFF,
                onClick = { onSelectMode(AmbientMode.OFF) },
                modifier = Modifier.testTag("ambient_chip_off")
            )
        }

        Surface(
            color = if (soundActive) DeepMysticalBlue.copy(alpha = 0.72f) else GlassBarFill.copy(alpha = 0.76f),
            shape = CircleShape,
            border = BorderStroke(
                1.dp,
                if (soundActive) ElectricCyan.copy(alpha = 0.65f) else GlassBarRimTop.copy(alpha = 0.24f)
            ),
            modifier = Modifier
                .size(48.dp)
                .elasticScale(soundInteraction)
        ) {
            IconButton(
                onClick = onToggleSound,
                enabled = activeMode != AmbientMode.OFF,
                interactionSource = soundInteraction,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("ambient_sound_toggle")
            ) {
                Icon(
                    imageVector = if (soundActive) {
                        Icons.AutoMirrored.Rounded.VolumeUp
                    } else {
                        Icons.AutoMirrored.Rounded.VolumeOff
                    },
                    contentDescription = stringResource(R.string.cd_ambient_sound),
                    tint = when {
                        activeMode == AmbientMode.OFF -> TextMuted.copy(alpha = 0.5f)
                        soundActive -> ElectricCyan
                        else -> PureWhite.copy(alpha = 0.78f)
                    },
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun AmbientModeChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (selected) DeepMysticalBlue.copy(alpha = 0.85f) else GlassBarFill.copy(alpha = 0.7f),
        shape = RoundedCornerShape(50),
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) ElectricCyan.copy(alpha = 0.78f) else GlassBarRimTop.copy(alpha = 0.22f)
        ),
        modifier = modifier
            .height(38.dp)
            .clip(RoundedCornerShape(50))
            .elasticClickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) ElectricCyan else PureWhite.copy(alpha = 0.82f),
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) PureWhite else TextSecondary,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SelectableWordParagraph(
    paragraph: IndexedParagraph,
    fontFamily: FontFamily,
    fontSizeSp: Float,
    lineSpacingMultiplier: Float,
    savedWordIndex: Int,
    selectedWordIndex: Int,
    bookmarkedWords: Set<Int>,
    glowBg: Color,
    glowAccent: Color,
    rootWindowOrigin: Offset,
    onWordTapped: (SelectedWordAnchor) -> Unit
) {
    val annotated = remember(
        paragraph,
        savedWordIndex,
        selectedWordIndex,
        bookmarkedWords,
        glowBg,
        glowAccent
    ) {
        buildAnnotatedString {
            append(paragraph.text)
            paragraph.words.forEach { word ->
                addStringAnnotation(
                    tag = WORD_ANNOTATION_TAG,
                    annotation = word.globalIndex.toString(),
                    start = word.startInParagraph,
                    end = word.endInParagraph
                )
                when {
                    word.globalIndex == selectedWordIndex -> {
                        addStyle(
                            style = SpanStyle(
                                color = PureWhite,
                                background = TemporalBlue.copy(alpha = 0.78f),
                                fontWeight = FontWeight.Bold
                            ),
                            start = word.startInParagraph,
                            end = word.endInParagraph
                        )
                    }
                    word.globalIndex == savedWordIndex -> {
                        addStyle(
                            style = SpanStyle(
                                color = PureWhite,
                                background = glowBg,
                                fontWeight = FontWeight.Bold,
                                textDecoration = TextDecoration.Underline
                            ),
                            start = word.startInParagraph,
                            end = word.endInParagraph
                        )
                    }
                    word.globalIndex in bookmarkedWords -> {
                        addStyle(
                            style = SpanStyle(
                                color = PureWhite,
                                background = glowBg.copy(alpha = 0.52f),
                                textDecoration = TextDecoration.Underline
                            ),
                            start = word.startInParagraph,
                            end = word.endInParagraph
                        )
                    }
                }
            }
        }
    }

    var textLayoutResult by remember(paragraph.index) { mutableStateOf<TextLayoutResult?>(null) }
    var textWindowOrigin by remember { mutableStateOf(Offset.Zero) }

    Text(
        text = annotated,
        fontFamily = fontFamily,
        fontSize = fontSizeSp.sp,
        lineHeight = (fontSizeSp * lineSpacingMultiplier).sp,
        color = TextPrimary.copy(alpha = 0.94f),
        onTextLayout = { textLayoutResult = it },
        modifier = Modifier
            .fillMaxWidth()
            .onGloballyPositioned { coords -> textWindowOrigin = coords.positionInWindow() }
            .pointerInput(annotated, paragraph.words) {
                detectTapGestures { tapOffset ->
                    val layout = textLayoutResult ?: return@detectTapGestures
                    val charOffset = layout.getOffsetForPosition(tapOffset)
                    val annotation = annotated
                        .getStringAnnotations(WORD_ANNOTATION_TAG, charOffset, charOffset)
                        .firstOrNull()
                        ?: if (charOffset > 0) {
                            annotated
                                .getStringAnnotations(WORD_ANNOTATION_TAG, charOffset - 1, charOffset - 1)
                                .firstOrNull()
                        } else {
                            null
                        }
                        ?: return@detectTapGestures

                    val wordIndex = annotation.item.toIntOrNull() ?: return@detectTapGestures
                    val word = paragraph.words.firstOrNull { it.globalIndex == wordIndex }
                        ?: return@detectTapGestures

                    val maxChar = (layout.layoutInput.text.length - 1).coerceAtLeast(0)
                    val startBox = layout.getBoundingBox(word.startInParagraph.coerceIn(0, maxChar))
                    val endBox = layout.getBoundingBox((word.endInParagraph - 1).coerceIn(0, maxChar))
                    val centerX = (startBox.left + endBox.right) * 0.5f
                    val topY = minOf(startBox.top, endBox.top)

                    val localX = (textWindowOrigin.x - rootWindowOrigin.x + centerX).roundToInt()
                    val localY = (textWindowOrigin.y - rootWindowOrigin.y + topY).roundToInt()
                    val preview = word.text.trim().trim(*POPOVER_PUNCTUATION).ifBlank { word.text.trim() }

                    onWordTapped(
                        SelectedWordAnchor(
                            wordIndex = word.globalIndex,
                            rawText = word.text,
                            previewText = preview,
                            localOffsetPx = IntOffset(localX, localY)
                        )
                    )
                }
            }
            .testTag("reader_paragraph_${paragraph.index}")
    )
}

@Composable
private fun WordBookmarkPopover(
    wordPreview: String,
    onSave: () -> Unit,
    onDismiss: () -> Unit
) {
    val shape = RoundedCornerShape(50)
    Surface(
        color = GlassPopoverFill,
        shape = shape,
        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.65f)),
        modifier = Modifier
            .shadow(elevation = 18.dp, shape = shape, ambientColor = ElectricCyan, spotColor = TrueBlack)
            .testTag("word_bookmark_popover")
    ) {
        Row(
            modifier = Modifier.padding(start = 10.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "«$wordPreview»",
                style = MaterialTheme.typography.labelSmall,
                color = AstralMist,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 88.dp)
            )

            Surface(
                color = TemporalBlue,
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .elasticClickable(onClick = onSave)
                    .testTag("save_word_progress_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BookmarkAdd,
                        contentDescription = null,
                        tint = PureWhite,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = stringResource(R.string.reader_save_progress_here),
                        style = MaterialTheme.typography.labelMedium,
                        color = PureWhite,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }

            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.cd_dismiss_popover),
                    tint = TextSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun ChapterProgressFooter(
    chapterNumber: Int,
    savedWordDisplay: Int,
    totalWords: Int,
    progressFraction: Float,
    accent: Color,
    hasPrevious: Boolean,
    hasNext: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit
) {
    Surface(
        color = GlassBarFill.copy(alpha = 0.65f),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, GlassBarRimTop.copy(alpha = 0.22f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.reader_words_progress, savedWordDisplay, totalWords),
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
                Text(
                    text = stringResource(R.string.library_progress_percent, (progressFraction * 100f).roundToInt()),
                    style = MaterialTheme.typography.labelMedium,
                    color = accent,
                    fontWeight = FontWeight.Bold
                )
            }
            LinearProgressIndicator(
                progress = { progressFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp)),
                color = accent,
                trackColor = TrueBlack.copy(alpha = 0.55f)
            )
            if (hasPrevious || hasNext) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (hasPrevious) {
                        TextButton(
                            onClick = onPrevious,
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                contentDescription = null,
                                tint = AstralMist
                            )
                            Text(
                                text = stringResource(R.string.reader_chapter_label, chapterNumber - 1),
                                color = AstralMist
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }
                    if (hasNext) {
                        TextButton(
                            onClick = onNext,
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.reader_chapter_label, chapterNumber + 1),
                                color = ElectricCyan,
                                fontWeight = FontWeight.SemiBold
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = ElectricCyan
                            )
                        }
                    }
                }
            }
        }
    }
}
