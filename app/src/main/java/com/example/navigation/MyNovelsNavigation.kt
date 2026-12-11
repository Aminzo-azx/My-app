package com.example.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.ui.components.GlassmorphicTabBar
import com.example.ui.components.MainTab
import com.example.ui.screens.AddChapterBottomSheet
import com.example.ui.screens.AudioPlayerScreen
import com.example.ui.screens.IntroPortalScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.ReadingScreen
import com.example.ui.screens.ReadyThresholdScreen
import com.example.ui.screens.TocAndBookmarksBottomSheet
import com.example.ui.screens.TypographyBottomSheet
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GlassPopoverFill
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.PureWhite
import com.example.ui.theme.TrueBlack
import com.example.ui.viewmodel.LibraryUiState
import com.example.ui.viewmodel.LibraryViewModel
import com.example.ui.viewmodel.ReaderEvent
import com.example.ui.viewmodel.ReaderUiState
import com.example.ui.viewmodel.ReaderViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.serialization.Serializable

@Serializable
data object IntroPortalRoute

@Serializable
data object ReadyThresholdRoute

@Serializable
data object MainShellRoute

@Composable
fun MyNovelsNavHost() {
    val navController = rememberNavController()
    val libraryViewModel: LibraryViewModel = viewModel()
    val readerViewModel: ReaderViewModel = viewModel()
    val reducedMotion = LocalReducedMotion.current
    val fadeMs = if (reducedMotion) 0 else 420

    NavHost(
        navController = navController,
        startDestination = IntroPortalRoute,
        enterTransition = { fadeIn(tween(fadeMs)) },
        exitTransition = { fadeOut(tween((fadeMs * 0.8f).toInt())) },
        popEnterTransition = { fadeIn(tween((fadeMs * 0.8f).toInt())) },
        popExitTransition = { fadeOut(tween((fadeMs * 0.7f).toInt())) }
    ) {
        composable<IntroPortalRoute> {
            IntroPortalScreen(
                onIntroFinished = {
                    navController.navigate(ReadyThresholdRoute) {
                        popUpTo<IntroPortalRoute> { inclusive = true }
                    }
                }
            )
        }

        composable<ReadyThresholdRoute> {
            ReadyThresholdScreen(
                onEnterLibrary = {
                    navController.navigate(MainShellRoute) {
                        popUpTo<ReadyThresholdRoute> { inclusive = true }
                    }
                },
                onReplayIntro = {
                    navController.navigate(IntroPortalRoute) {
                        popUpTo<ReadyThresholdRoute> { inclusive = true }
                    }
                }
            )
        }

        composable<MainShellRoute> {
            MainShellScreen(
                libraryViewModel = libraryViewModel,
                readerViewModel = readerViewModel,
                onReplayIntro = {
                    navController.navigate(IntroPortalRoute) {
                        popUpTo<MainShellRoute> { inclusive = true }
                    }
                }
            )
        }
    }
}

@Composable
private fun MainShellScreen(
    libraryViewModel: LibraryViewModel,
    readerViewModel: ReaderViewModel,
    onReplayIntro: () -> Unit
) {
    val context = LocalContext.current
    val reducedMotion = LocalReducedMotion.current
    val libraryState by libraryViewModel.uiState.collectAsStateWithLifecycle()
    val readerState by readerViewModel.uiState.collectAsStateWithLifecycle()

    var activeTab by rememberSaveable { mutableStateOf(MainTab.LIBRARY) }
    var showTocSheet by remember { mutableStateOf(false) }
    var showTypographySheet by remember { mutableStateOf(false) }
    var showAddChapterSheet by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    val jumpFlow = remember { MutableSharedFlow<ReaderEvent.JumpToParagraph>(extraBufferCapacity = 4) }

    // Default the Listen & Read tabs to the most recently opened offline novel
    LaunchedEffect(libraryState) {
        val ready = libraryState as? LibraryUiState.Ready ?: return@LaunchedEffect
        val defaultId = ready.continueReading?.novel?.id ?: ready.allNovels.firstOrNull()?.novel?.id
        if (defaultId != null) {
            readerViewModel.ensureDefaultNovel(defaultId)
        }
    }

    // Single collector over the unicast ViewModel event Channel
    LaunchedEffect(readerViewModel, context) {
        readerViewModel.events.collect { event ->
            when (event) {
                is ReaderEvent.WordBookmarkSaved -> {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(
                        message = context.getString(R.string.reader_progress_saved_at, event.word),
                        duration = SnackbarDuration.Short
                    )
                }
                is ReaderEvent.BookmarkToggled -> {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    val msgRes = if (event.added) R.string.reader_bookmark_added else R.string.reader_bookmark_removed
                    snackbarHostState.showSnackbar(
                        message = context.getString(msgRes),
                        duration = SnackbarDuration.Short
                    )
                }
                is ReaderEvent.FavoriteToggled -> {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    val msgRes = if (event.isFavorite) R.string.audio_favorite_added else R.string.audio_favorite_removed
                    snackbarHostState.showSnackbar(
                        message = context.getString(msgRes),
                        duration = SnackbarDuration.Short
                    )
                }
                is ReaderEvent.JumpToParagraph -> {
                    jumpFlow.tryEmit(event)
                }
                ReaderEvent.NovelDeleted -> {
                    activeTab = MainTab.LIBRARY
                }
            }
        }
    }

    // Hardware / predictive back returns gracefully to the Library tab
    BackHandler(enabled = activeTab != MainTab.LIBRARY) {
        activeTab = MainTab.LIBRARY
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TrueBlack)
    ) {
        val transitionMs = if (reducedMotion) 0 else 260
        AnimatedContent(
            targetState = activeTab,
            transitionSpec = {
                fadeIn(tween(transitionMs)) togetherWith fadeOut(tween((transitionMs * 0.75f).toInt()))
            },
            label = "main_tab_content",
            modifier = Modifier.fillMaxSize()
        ) { tab ->
            when (tab) {
                MainTab.LIBRARY -> {
                    LibraryScreen(
                        viewModel = libraryViewModel,
                        onOpenForReading = { novelId ->
                            readerViewModel.setActiveNovel(novelId, markOpened = true, autoPlay = false)
                            activeTab = MainTab.READ
                        },
                        onOpenForListening = { novelId ->
                            readerViewModel.setActiveNovel(novelId, markOpened = true, autoPlay = true)
                            activeTab = MainTab.LISTEN
                        },
                        onReplayIntro = onReplayIntro
                    )
                }

                MainTab.LISTEN -> {
                    AudioPlayerScreen(
                        state = readerState,
                        onTogglePlayPause = readerViewModel::togglePlayPause,
                        onRewind15 = readerViewModel::skipBackward15,
                        onForward15 = readerViewModel::skipForward15,
                        onCycleSpeed = readerViewModel::cycleSpeed,
                        onCycleSleepTimer = readerViewModel::cycleSleepTimer,
                        onSeekFraction = readerViewModel::seekToFraction,
                        onToggleFavorite = readerViewModel::toggleFavorite,
                        onToggleBookmark = readerViewModel::toggleCurrentBookmark,
                        onOpenToc = { showTocSheet = true }
                    )
                }

                MainTab.READ -> {
                    ReadingScreen(
                        state = readerState,
                        isTabVisible = activeTab == MainTab.READ,
                        jumpEvents = jumpFlow,
                        onSaveWordBookmark = readerViewModel::saveWordBookmark,
                        onResumeAnchor = readerViewModel::requestResumeAnchor,
                        onSelectChapter = { idx -> readerViewModel.selectChapter(idx) },
                        onSetAmbientMode = readerViewModel::setAmbientMode,
                        onToggleAmbientSound = readerViewModel::toggleAmbientSound,
                        onOpenToc = { showTocSheet = true },
                        onOpenTypography = { showTypographySheet = true },
                        onOpenAddChapter = { showAddChapterSheet = true },
                        onDeleteNovel = readerViewModel::deleteCurrentNovel
                    )
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(bottom = 92.dp, start = 20.dp, end = 20.dp)
        ) { data ->
            Surface(
                color = GlassPopoverFill,
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.48f))
            ) {
                Snackbar(
                    containerColor = GlassPopoverFill,
                    contentColor = PureWhite,
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = data.visuals.message,
                        style = MaterialTheme.typography.labelLarge,
                        color = PureWhite
                    )
                }
            }
        }

        GlassmorphicTabBar(
            selectedTab = activeTab,
            onSelectTab = { nextTab -> activeTab = nextTab },
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }

    val readyState = readerState as? ReaderUiState.Ready
    if (readyState != null) {
        if (showTocSheet) {
            TocAndBookmarksBottomSheet(
                state = readyState,
                onSelectChapter = { idx -> readerViewModel.selectChapter(idx) },
                onJumpBookmark = { bookmark -> readerViewModel.jumpToBookmark(bookmark) },
                onDeleteBookmark = { id -> readerViewModel.removeBookmark(id) },
                onDismiss = { showTocSheet = false }
            )
        }
        if (showTypographySheet) {
            TypographyBottomSheet(
                fontSizeSp = readyState.preferences.fontSizeSp,
                lineSpacing = readyState.preferences.lineSpacingMultiplier,
                highlightTheme = readyState.preferences.highlightTheme,
                onFontSizeChange = readerViewModel::setFontSize,
                onLineSpacingChange = readerViewModel::setLineSpacing,
                onThemeChange = readerViewModel::setHighlightTheme,
                onDismiss = { showTypographySheet = false }
            )
        }
        if (showAddChapterSheet) {
            AddChapterBottomSheet(
                nextChapterNumber = readyState.chapters.size + 1,
                onDismiss = { showAddChapterSheet = false },
                onSave = readerViewModel::addChapter
            )
        }
    }
}
