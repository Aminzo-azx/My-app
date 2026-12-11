package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.BookmarkEntity
import com.example.data.local.HighlightTheme
import com.example.ui.components.elasticClickable
import com.example.ui.components.elasticScale
import com.example.ui.theme.AuroraEmerald
import com.example.ui.theme.AuroraEmeraldGlow
import com.example.ui.theme.DeepMysticalBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GlassBarRimTop
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TemporalBlue
import com.example.ui.theme.TemporalBlueGlow
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarmAmber
import com.example.ui.theme.WarmAmberGlow
import com.example.ui.viewmodel.ReaderUiState
import java.util.Locale
import kotlin.math.roundToInt

fun highlightColors(theme: HighlightTheme): Pair<Color, Color> = when (theme) {
    HighlightTheme.AMBER -> WarmAmberGlow to WarmAmber
    HighlightTheme.SAPPHIRE -> TemporalBlueGlow to ElectricCyan
    HighlightTheme.EMERALD -> AuroraEmeraldGlow to AuroraEmerald
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TypographyBottomSheet(
    fontSizeSp: Float,
    lineSpacing: Float,
    highlightTheme: HighlightTheme,
    onFontSizeChange: (Float) -> Unit,
    onLineSpacingChange: (Float) -> Unit,
    onThemeChange: (HighlightTheme) -> Unit,
    onDismiss: () -> Unit
) {
    val (_, activeAccent) = highlightColors(highlightTheme)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = SurfaceDark,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 24.dp, vertical = 14.dp)
                .testTag("typography_sheet"),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Text(
                text = stringResource(R.string.reader_font_settings_title),
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )

            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(stringResource(R.string.reader_font_size_label), color = TextSecondary)
                    Text(
                        text = "${fontSizeSp.roundToInt()} sp",
                        color = activeAccent,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Slider(
                    value = fontSizeSp,
                    onValueChange = onFontSizeChange,
                    valueRange = 15f..28f,
                    colors = SliderDefaults.colors(
                        thumbColor = TextPrimary,
                        activeTrackColor = activeAccent,
                        inactiveTrackColor = SurfaceElevated
                    ),
                    modifier = Modifier.testTag("font_size_slider")
                )
            }

            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(stringResource(R.string.reader_line_spacing_label), color = TextSecondary)
                    Text(
                        text = String.format(Locale.getDefault(), "%.1fx", lineSpacing),
                        color = activeAccent,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Slider(
                    value = lineSpacing,
                    onValueChange = onLineSpacingChange,
                    valueRange = 1.3f..2.0f,
                    colors = SliderDefaults.colors(
                        thumbColor = TextPrimary,
                        activeTrackColor = activeAccent,
                        inactiveTrackColor = SurfaceElevated
                    ),
                    modifier = Modifier.testTag("line_spacing_slider")
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.reader_highlight_color_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        HighlightTheme.SAPPHIRE to R.string.reader_highlight_sapphire,
                        HighlightTheme.AMBER to R.string.reader_highlight_amber,
                        HighlightTheme.EMERALD to R.string.reader_highlight_emerald
                    ).forEach { (theme, labelRes) ->
                        val (_, accent) = highlightColors(theme)
                        FilterChip(
                            selected = highlightTheme == theme,
                            onClick = { onThemeChange(theme) },
                            label = {
                                Text(
                                    text = stringResource(labelRes),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = SurfaceElevated.copy(alpha = 0.7f),
                                labelColor = TextSecondary,
                                selectedContainerColor = accent.copy(alpha = 0.24f),
                                selectedLabelColor = accent
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = highlightTheme == theme,
                                borderColor = GlassBarRimTop.copy(alpha = 0.3f),
                                selectedBorderColor = accent.copy(alpha = 0.7f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("highlight_chip_${theme.key}")
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TocAndBookmarksBottomSheet(
    state: ReaderUiState.Ready,
    onSelectChapter: (Int) -> Unit,
    onJumpBookmark: (BookmarkEntity) -> Unit,
    onDeleteBookmark: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val (_, accent) = highlightColors(state.preferences.highlightTheme)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = SurfaceDark,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .testTag("toc_bookmarks_sheet")
        ) {
            Text(
                text = stringResource(R.string.reader_toc_title),
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            PrimaryTabRow(
                selectedTabIndex = selectedTab,
                containerColor = SurfaceDark,
                contentColor = accent
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text(stringResource(R.string.reader_tab_chapters)) },
                    modifier = Modifier.testTag("toc_tab_chapters")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text(stringResource(R.string.reader_tab_bookmarks)) },
                    modifier = Modifier.testTag("toc_tab_bookmarks")
                )
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp),
                contentPadding = PaddingValues(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (selectedTab == 0) {
                    itemsIndexed(
                        items = state.chapters,
                        key = { _, chapter -> chapter.id }
                    ) { index, chapter ->
                        val isCurrent = index == state.currentChapterIndex
                        Surface(
                            color = if (isCurrent) DeepMysticalBlue.copy(alpha = 0.42f) else SurfaceElevated.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (isCurrent) accent.copy(alpha = 0.65f) else GlassBarRimTop.copy(alpha = 0.16f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .elasticClickable {
                                    onSelectChapter(index)
                                    onDismiss()
                                }
                                .testTag("toc_chapter_item_$index")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.reader_chapter_label, chapter.chapterNumber),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isCurrent) accent else TextMuted
                                )
                                Text(
                                    text = chapter.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                } else if (state.bookmarks.isEmpty()) {
                    item(key = "empty_bookmarks") {
                        Text(
                            text = stringResource(R.string.reader_no_bookmarks),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                } else {
                    itemsIndexed(
                        items = state.bookmarks,
                        key = { _, bookmark -> bookmark.id }
                    ) { idx, bookmark ->
                        Surface(
                            color = SurfaceElevated.copy(alpha = 0.72f),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, GlassBarRimTop.copy(alpha = 0.2f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .elasticClickable {
                                    onJumpBookmark(bookmark)
                                    onDismiss()
                                }
                                .testTag("bookmark_item_$idx")
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.reader_chapter_label, bookmark.chapterIndex + 1),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = accent
                                        )
                                        if (bookmark.anchorWord.isNotBlank()) {
                                            Surface(
                                                color = DeepMysticalBlue.copy(alpha = 0.65f),
                                                shape = RoundedCornerShape(50),
                                                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f))
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Bookmark,
                                                        contentDescription = null,
                                                        tint = ElectricCyan,
                                                        modifier = Modifier.size(11.dp)
                                                    )
                                                    Text(
                                                        text = bookmark.anchorWord,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = TextPrimary,
                                                        fontWeight = FontWeight.SemiBold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Text(
                                        text = bookmark.excerpt,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextPrimary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteBookmark(bookmark.id) },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("delete_bookmark_$idx")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = stringResource(R.string.cd_delete_bookmark),
                                        tint = TextMuted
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddChapterBottomSheet(
    nextChapterNumber: Int,
    onDismiss: () -> Unit,
    onSave: (title: String, content: String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    val saveInteraction = remember { MutableInteractionSource() }
    val defaultTitle = stringResource(R.string.reader_chapter_label, nextChapterNumber)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = SurfaceDark,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .testTag("add_chapter_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.reader_add_chapter),
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text(stringResource(R.string.add_novel_chapter_title_label)) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("add_chapter_title_input")
            )
            OutlinedTextField(
                value = content,
                onValueChange = { content = it },
                label = { Text(stringResource(R.string.add_novel_content_label)) },
                minLines = 4,
                maxLines = 8,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("add_chapter_content_input")
            )
            Button(
                onClick = {
                    if (content.isNotBlank()) {
                        onSave(title.trim().ifBlank { defaultTitle }, content.trim())
                        onDismiss()
                    }
                },
                enabled = content.isNotBlank(),
                interactionSource = saveInteraction,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .elasticScale(saveInteraction)
                    .testTag("add_chapter_save_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = TemporalBlue,
                    contentColor = TextPrimary
                )
            ) {
                Text(stringResource(R.string.add_novel_save), fontWeight = FontWeight.SemiBold)
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}
