package dev.music.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import dev.music.data.albums
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.music.data.Album
import dev.music.data.Artist
import dev.music.data.Track
import dev.music.data.fmtTime
import dev.music.playback.PlayerState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BrowsePage(
    tab: Tab,
    total: Int,
    query: String,
    onQuery: (String) -> Unit,
    albums: List<Album>,
    artists: List<Artist>,
    tracks: List<Track>,
    player: PlayerState,
    padding: PaddingValues,
    open: (Detail) -> Unit,
) {
    Scaffold(
        Modifier,
        topBar = {
            Column {
                Column(Modifier.statusBarsPadding().padding(start = 24.dp, end = 24.dp, top = 20.dp, bottom = 4.dp)) {
                    Text(tab.label, style = MaterialTheme.typography.displaySmall)
                    Text(
                        when (tab) {
                            Tab.Albums -> "${albums.size} albums"
                            Tab.Songs -> "${tracks.size} songs"
                            Tab.Artists -> "${artists.size} artists"
                        },
                        style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                SearchPill(query, onQuery, "Search ${tab.label.lowercase()}")
            }
        },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { inner ->
        val none = tracks.isEmpty()
        when {
            none -> EmptyState("Nothing matches", "Try a different search.")
            tab == Tab.Albums -> LazyVerticalGrid(
                GridCells.Adaptive(156.dp), Modifier.fillMaxSize().padding(inner), topOnChange(albums),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = padding.calculateBottomPadding() + 16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                items(albums, key = { it.id }) { a ->
                    Column(Modifier.clickable { open(Detail("al${a.id}", a.name, "${a.artist} · ${a.tracks.size} songs", a.tracks, false)) }) {
                        Art(a.tracks.first().id, Modifier.fillMaxWidth().aspectRatio(1f), 500, RoundedCornerShape(28.dp), "cover-al${a.id}")
                        Spacer(Modifier.size(8.dp))
                        Text(a.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(a.artist, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            tab == Tab.Artists -> LazyVerticalGrid(
                GridCells.Adaptive(132.dp), Modifier.fillMaxSize().padding(inner), topOnChange(artists),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = padding.calculateBottomPadding() + 16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                items(artists, key = { it.name }) { a ->
                    Column(
                        Modifier.clickable { open(Detail("ar${a.name}", a.name, "${a.albums} albums · ${a.tracks.size} songs", a.tracks, true, a.tracks.albums())) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Art(a.tracks.first().id, Modifier.fillMaxWidth().aspectRatio(1f), 400, CircleShape, "cover-ar${a.name}")
                        Spacer(Modifier.size(8.dp))
                        Text(a.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                        Text("${a.tracks.size} songs", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            else -> TrackColumn(tracks, player, true, Modifier.padding(inner), padding.calculateBottomPadding())
        }
    }
}

/** Grid state that jumps back to the top whenever the shown list changes (e.g. a new search). */
@Composable
private fun topOnChange(key: Any): LazyGridState {
    val state = rememberLazyGridState()
    LaunchedEffect(key) { state.scrollToItem(0) }
    return state
}

/** Always-visible search field; filters the current tab as you type. */
@Composable
fun SearchPill(query: String, onQuery: (String) -> Unit, hint: String, modifier: Modifier = Modifier) {
    val focus = LocalFocusManager.current
    Surface(
        modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Row(Modifier.height(56.dp).padding(start = 18.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Search, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(12.dp))
            Box(Modifier.weight(1f), Alignment.CenterStart) {
                if (query.isEmpty()) Text(hint, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                BasicTextField(
                    query, onQuery, Modifier.fillMaxWidth(), singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
                )
            }
            AnimatedVisibility(query.isNotEmpty(), enter = fadeIn() + scaleIn(), exit = fadeOut() + scaleOut()) {
                IconButton({ onQuery("") }) { Icon(Icons.Default.Close, "Clear search") }
            }
        }
    }
}

/** Segmented list of songs with play / shuffle actions on top. */
@Composable
fun TrackColumn(tracks: List<Track>, player: PlayerState, showArt: Boolean, modifier: Modifier = Modifier, bottom: androidx.compose.ui.unit.Dp = 0.dp, header: (@Composable () -> Unit)? = null) {
    val playingId = player.current?.mediaId
    val state = rememberLazyListState()
    LaunchedEffect(tracks) { state.scrollToItem(0) }
    LazyColumn(
        modifier.fillMaxSize(), state,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottom + 16.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        if (header != null) item { header() }
        item {
            Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button({ player.play(tracks, 0) }, Modifier.weight(1f)) {
                    Icon(Icons.Default.PlayArrow, null); Spacer(Modifier.width(8.dp)); Text("Play")
                }
                FilledTonalButton({ player.shuffle(tracks) }, Modifier.weight(1f)) {
                    Icon(MIcons.Shuffle, null); Spacer(Modifier.width(8.dp)); Text("Shuffle")
                }
            }
        }
        itemsIndexed(tracks, key = { _, t -> t.id }) { i, t ->
            val active = playingId == t.id.toString()
            Surface(
                { player.play(tracks, i) }, Modifier.fillMaxWidth(), shape = segmentShape(i, tracks.size),
                color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
            ) {
                Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (showArt) {
                        Art(t.id, Modifier.size(52.dp), 140, RoundedCornerShape(14.dp))
                    } else {
                        Text(if (t.trackNo > 0) t.trackNo.toString() else "", Modifier.width(36.dp), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(t.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, color = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface)
                        Text(if (showArt) "${t.artist} · ${t.album}" else t.artist, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(fmtTime(t.durationMs), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
fun MiniPlayer(player: PlayerState, open: () -> Unit) {
    val item = player.current ?: return
    val md = item.mediaMetadata
    Surface(
        open, Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
        shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.secondaryContainer, tonalElevation = 2.dp,
    ) {
        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Art(item.mediaId.toLongOrNull(), Modifier.size(48.dp), 140, RoundedCornerShape(20.dp))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(md.title?.toString().orEmpty(), style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(md.artist?.toString().orEmpty(), style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.7f))
            }
            IconButton(player::previous) { Icon(MIcons.SkipPrevious, "Previous") }
            FilledTonalIconButton(player::toggle) {
                Icon(if (player.isPlaying) MIcons.Pause else Icons.Default.PlayArrow, if (player.isPlaying) "Pause" else "Play")
            }
            IconButton(player::next) { Icon(MIcons.SkipNext, "Next") }
        }
    }
}
