package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.NovelRepository
import com.example.ui.components.FavoriteHeartButton
import com.example.ui.components.IdleWaveSeekBar
import com.example.ui.components.ShimmerBox
import com.example.ui.components.elasticClickable
import com.example.ui.components.elasticScale
import com.example.ui.components.rememberShimmerPhase
import com.example.ui.theme.AbyssalBlue
import com.example.ui.theme.AstralMist
import com.example.ui.theme.DeepMysticalBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GlassBarFill
import com.example.ui.theme.GlassBarRimTop
import com.example.ui.theme.GlassLensTop
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.PureWhite
import com.example.ui.theme.TemporalBlue
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TrueBlack
import com.example.ui.viewmodel.ReaderUiState
import kotlinx.coroutines.delay
import java.text.DateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private const val SECONDS_PER_SENTENCE = 8.0

/**
 * Full-bleed OLED audiobook listening screen featuring cover-tinted radial light, live finish
 * clock estimation, elastic playback controls, sleep timer, the idle undulating snake seekbar,
 * and the crimson evaporating floating-hearts favorite toggle.
 */
@Composable
fun AudioPlayerScreen(
    state: ReaderUiState,
    onTogglePlayPause: () -> Unit,
    onRewind15: () -> Unit,
    onForward15: () -> Unit,
    onCycleSpeed: () -> Unit,
    onCycleSleepTimer: () -> Unit,
    onSeekFraction: (Float) -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleBookmark: () -> Unit,
    onOpenToc: () -> Unit,
    modifier: Modifier = Modifier
) {
    when (state) {
        ReaderUiState.Loading -> AudioLoadingPlaceholder(modifier = modifier)
        is ReaderUiState.Ready -> AudioPlayerContent(
            state = state,
            onTogglePlayPause = onTogglePlayPause,
            onRewind15 = onRewind15,
            onForward15 = onForward15,
            onCycleSpeed = onCycleSpeed,
            onCycleSleepTimer = onCycleSleepTimer,
            onSeekFraction = onSeekFraction,
            onToggleFavorite = onToggleFavorite,
            onToggleBookmark = onToggleBookmark,
            onOpenToc = onOpenToc,
            modifier = modifier
        )
    }
}

@Composable
private fun AudioLoadingPlaceholder(modifier: Modifier = Modifier) {
    val shimmerPhase = rememberShimmerPhase()
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(TrueBlack)
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 28.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        ShimmerBox(
            phaseProvider = { shimmerPhase.value },
            modifier = Modifier.fillMaxWidth(0.5f).height(24.dp),
            shape = RoundedCornerShape(50)
        )
        ShimmerBox(
            phaseProvider = { shimmerPhase.value },
            modifier = Modifier
                .fillMaxWidth(0.76f)
                .aspectRatio(1f),
            shape = RoundedCornerShape(26.dp)
        )
        ShimmerBox(
            phaseProvider = { shimmerPhase.value },
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(14.dp)
        )
        ShimmerBox(
            phaseProvider = { shimmerPhase.value },
            modifier = Modifier.fillMaxWidth().height(68.dp),
            shape = RoundedCornerShape(34.dp)
        )
    }
}

@Composable
fun AudioPlayerContent(
    state: ReaderUiState.Ready,
    onTogglePlayPause: () -> Unit,
    onRewind15: () -> Unit,
    onForward15: () -> Unit,
    onCycleSpeed: () -> Unit,
    onCycleSleepTimer: () -> Unit,
    onSeekFraction: (Float) -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleBookmark: () -> Unit,
    onOpenToc: () -> Unit,
    modifier: Modifier = Modifier
) {
    val coverAccent = Color(state.novel.accentHex)
    val speed = state.preferences.playbackSpeed.coerceAtLeast(0.5f).toDouble()
    val totalSentences = state.sentences.size.coerceAtLeast(1)
    val remainingSentences = (totalSentences - 1 - state.activeSentenceIndex).coerceAtLeast(0)
    val elapsedSec = ((state.activeSentenceIndex * SECONDS_PER_SENTENCE) / speed).roundToInt()
    val totalSec = ((totalSentences * SECONDS_PER_SENTENCE) / speed).roundToInt().coerceAtLeast(1)
    val remainingSec = ((remainingSentences * SECONDS_PER_SENTENCE) / speed).roundToInt()
    val minutesLeft = (remainingSec / 60f).roundToInt().coerceAtLeast(1)

    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            nowMillis = System.currentTimeMillis()
        }
    }
    val finishTimeText = remember(nowMillis, remainingSec, Locale.getDefault()) {
        val formatter = DateFormat.getTimeInstance(DateFormat.SHORT, Locale.getDefault())
        formatter.format(Date(nowMillis + remainingSec * 1000L))
    }

    val reducedMotion = LocalReducedMotion.current
    val coverBreathState: State<Float> = if (state.narrator.isPlaying && !reducedMotion) {
        val transition = rememberInfiniteTransition(label = "cover_breath")
        transition.animateFloat(
            initialValue = 1f,
            targetValue = 1.028f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2_800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "cover_scale"
        )
    } else {
        remember { mutableFloatStateOf(1f) }
    }

    var idleWaveActive by remember { mutableStateOf(false) }
    val density = LocalDensity.current
    val navBottomPadding = with(density) { WindowInsets.navigationBars.getBottom(this).toDp() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(TrueBlack)
            .testTag("audio_player_screen")
    ) {
        // Layered mystical sapphire + cover-tinted radial aura fading into true OLED black
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        coverAccent.copy(alpha = 0.28f),
                        DeepMysticalBlue.copy(alpha = 0.34f),
                        AbyssalBlue.copy(alpha = 0.22f),
                        TrueBlack
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.34f),
                    radius = size.maxDimension * 0.72f
                )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(bottom = 104.dp + navBottomPadding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 820.dp)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    color = DeepMysticalBlue.copy(alpha = 0.56f),
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.42f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            tint = if (state.narrator.isPlaying) ElectricCyan else AstralMist,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = stringResource(R.string.audio_now_playing),
                            style = MaterialTheme.typography.labelMedium,
                            color = PureWhite,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onOpenToc,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("audio_toc_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.FormatListBulleted,
                            contentDescription = stringResource(R.string.cd_toc),
                            tint = PureWhite.copy(alpha = 0.9f)
                        )
                    }
                    IconButton(
                        onClick = onToggleBookmark,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("audio_bookmark_button")
                    ) {
                        Icon(
                            imageVector = if (state.isCurrentSentenceBookmarked) {
                                Icons.Rounded.Bookmark
                            } else {
                                Icons.Rounded.BookmarkBorder
                            },
                            contentDescription = stringResource(R.string.cd_bookmark),
                            tint = if (state.isCurrentSentenceBookmarked) ElectricCyan else PureWhite.copy(alpha = 0.9f)
                        )
                    }
                }
            }

            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 880.dp)
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                val isWide = maxWidth >= 660.dp && maxWidth > maxHeight
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(32.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(0.95f)
                                .fillMaxHeight(),
                            contentAlignment = Alignment.Center
                        ) {
                            AudioCoverArtwork(
                                coverKey = state.novel.coverKey,
                                accent = coverAccent,
                                breathScale = { coverBreathState.value },
                                onTogglePlayPause = onTogglePlayPause,
                                modifier = Modifier.fillMaxHeight(0.84f)
                            )
                        }
                        AudioControlsColumn(
                            state = state,
                            accent = coverAccent,
                            minutesLeft = minutesLeft,
                            elapsedSec = elapsedSec,
                            totalSec = totalSec,
                            finishTimeText = finishTimeText,
                            idleWaveActive = idleWaveActive,
                            onIdleWaveChanged = { idleWaveActive = it },
                            onSeekFraction = onSeekFraction,
                            onToggleFavorite = onToggleFavorite,
                            onCycleSpeed = onCycleSpeed,
                            onRewind15 = onRewind15,
                            onTogglePlayPause = onTogglePlayPause,
                            onForward15 = onForward15,
                            onCycleSleepTimer = onCycleSleepTimer,
                            modifier = Modifier.weight(1.1f)
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 500.dp)
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Spacer(modifier = Modifier.height(6.dp))
                        AudioCoverArtwork(
                            coverKey = state.novel.coverKey,
                            accent = coverAccent,
                            breathScale = { coverBreathState.value },
                            onTogglePlayPause = onTogglePlayPause,
                            modifier = Modifier.fillMaxWidth(0.76f)
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        AudioControlsColumn(
                            state = state,
                            accent = coverAccent,
                            minutesLeft = minutesLeft,
                            elapsedSec = elapsedSec,
                            totalSec = totalSec,
                            finishTimeText = finishTimeText,
                            idleWaveActive = idleWaveActive,
                            onIdleWaveChanged = { idleWaveActive = it },
                            onSeekFraction = onSeekFraction,
                            onToggleFavorite = onToggleFavorite,
                            onCycleSpeed = onCycleSpeed,
                            onRewind15 = onRewind15,
                            onTogglePlayPause = onTogglePlayPause,
                            onForward15 = onForward15,
                            onCycleSleepTimer = onCycleSleepTimer,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun AudioCoverArtwork(
    coverKey: String,
    accent: Color,
    breathScale: () -> Float,
    onTogglePlayPause: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(26.dp)
    Image(
        painter = painterResource(id = NovelRepository.coverDrawableRes(coverKey)),
        contentDescription = stringResource(R.string.cd_novel_cover),
        contentScale = ContentScale.Crop,
        modifier = modifier
            .aspectRatio(1f)
            .graphicsLayer {
                val s = breathScale()
                scaleX = s
                scaleY = s
            }
            .shadow(
                elevation = 28.dp,
                shape = shape,
                ambientColor = DeepMysticalBlue,
                spotColor = accent
            )
            .clip(shape)
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(GlassBarRimTop, accent.copy(alpha = 0.25f))
                ),
                shape = shape
            )
            .elasticClickable(
                pressScaleX = 0.98f,
                pressScaleY = 0.98f,
                onClick = onTogglePlayPause
            )
            .testTag("audio_cover_artwork")
    )
}

@Composable
private fun AudioControlsColumn(
    state: ReaderUiState.Ready,
    accent: Color,
    minutesLeft: Int,
    elapsedSec: Int,
    totalSec: Int,
    finishTimeText: String,
    idleWaveActive: Boolean,
    onIdleWaveChanged: (Boolean) -> Unit,
    onSeekFraction: (Float) -> Unit,
    onToggleFavorite: () -> Unit,
    onCycleSpeed: () -> Unit,
    onRewind15: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onForward15: () -> Unit,
    onCycleSleepTimer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val speedInteraction = remember { MutableInteractionSource() }
    val rewindInteraction = remember { MutableInteractionSource() }
    val forwardInteraction = remember { MutableInteractionSource() }
    val sleepInteraction = remember { MutableInteractionSource() }
    val playAccent = if (accent == TrueBlack) TemporalBlue else accent

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Title, chapter metadata & crimson floating-hearts Favorite toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = state.novel.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = PureWhite,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${state.novel.author} • ${stringResource(R.string.reader_chapter_label, state.currentChapter.chapterNumber)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AstralMist,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${state.currentChapter.title} · ${stringResource(R.string.reader_min_left, minutesLeft)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            FavoriteHeartButton(
                isFavorite = state.novel.isFavorite,
                onToggle = onToggleFavorite
            )
        }

        // Idle Wave / Snake Undulation Progress Scrubber
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(18.dp),
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = idleWaveActive,
                    enter = fadeIn(tween(450)),
                    exit = fadeOut(tween(220))
                ) {
                    Text(
                        text = stringResource(R.string.audio_idle_wave_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan.copy(alpha = 0.78f)
                    )
                }
            }

            IdleWaveSeekBar(
                progress = state.progressFraction,
                onSeek = onSeekFraction,
                accentColor = playAccent,
                onIdleWaveChanged = onIdleWaveChanged
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = formatAudioTime(elapsedSec),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
                Text(
                    text = stringResource(R.string.audio_ends_at, finishTimeText),
                    style = MaterialTheme.typography.labelSmall,
                    color = AstralMist.copy(alpha = 0.85f),
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.testTag("audio_ends_at_label")
                )
                Text(
                    text = formatAudioTime(totalSec),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
        }

        // Elastic Transport Controls: Speed | Rewind | Play/Pause | Forward | Sleep Timer
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(
                onClick = onCycleSpeed,
                interactionSource = speedInteraction,
                modifier = Modifier
                    .size(width = 58.dp, height = 48.dp)
                    .elasticScale(speedInteraction)
                    .testTag("audio_speed_button")
            ) {
                Text(
                    text = stringResource(R.string.reader_speed_format, state.preferences.playbackSpeed),
                    style = MaterialTheme.typography.labelLarge,
                    color = PureWhite,
                    fontWeight = FontWeight.Bold
                )
            }

            IconButton(
                onClick = onRewind15,
                interactionSource = rewindInteraction,
                modifier = Modifier
                    .size(48.dp)
                    .elasticScale(rewindInteraction)
                    .testTag("audio_rewind_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Replay10,
                    contentDescription = stringResource(R.string.cd_rewind_15),
                    tint = PureWhite,
                    modifier = Modifier.size(30.dp)
                )
            }

            Box(
                modifier = Modifier
                    .size(72.dp)
                    .shadow(
                        elevation = 22.dp,
                        shape = CircleShape,
                        ambientColor = ElectricCyan,
                        spotColor = DeepMysticalBlue
                    )
                    .clip(CircleShape)
                    .background(
                        Brush.verticalGradient(listOf(PureWhite, GlassLensTop))
                    )
                    .elasticClickable(
                        pressScaleX = 1.07f,
                        pressScaleY = 0.91f,
                        onClick = onTogglePlayPause
                    )
                    .testTag("audio_play_pause_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (state.narrator.isPlaying) {
                        Icons.Rounded.Pause
                    } else {
                        Icons.Rounded.PlayArrow
                    },
                    contentDescription = stringResource(R.string.cd_play_pause),
                    tint = DeepMysticalBlue,
                    modifier = Modifier.size(38.dp)
                )
            }

            IconButton(
                onClick = onForward15,
                interactionSource = forwardInteraction,
                modifier = Modifier
                    .size(48.dp)
                    .elasticScale(forwardInteraction)
                    .testTag("audio_forward_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Forward10,
                    contentDescription = stringResource(R.string.cd_forward_15),
                    tint = PureWhite,
                    modifier = Modifier.size(30.dp)
                )
            }

            val sleepMinutes = state.narrator.sleepMinutesRemaining
            IconButton(
                onClick = onCycleSleepTimer,
                interactionSource = sleepInteraction,
                modifier = Modifier
                    .size(58.dp)
                    .elasticScale(sleepInteraction)
                    .testTag("audio_sleep_timer_button")
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Rounded.Bedtime,
                        contentDescription = stringResource(R.string.cd_sleep_timer),
                        tint = if (sleepMinutes != null) ElectricCyan else TextSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = if (sleepMinutes != null) {
                            stringResource(R.string.reader_sleep_timer_active, sleepMinutes)
                        } else {
                            stringResource(R.string.reader_sleep_timer_off)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (sleepMinutes != null) ElectricCyan else TextMuted,
                        maxLines = 1
                    )
                }
            }
        }

        // Offline Narrator Pill
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                color = GlassBarFill.copy(alpha = 0.78f),
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, GlassBarRimTop.copy(alpha = 0.32f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = ElectricCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (state.narrator.isUnavailable) {
                            stringResource(R.string.reader_tts_unavailable)
                        } else {
                            stringResource(R.string.reader_narrator_badge)
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

private fun formatAudioTime(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}
