package dev.music.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.coroutines.cancellation.CancellationException
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.music.data.Album
import dev.music.data.Track
import dev.music.data.albums
import dev.music.data.artists
import dev.music.playback.PlayerState

enum class Tab(val label: String) { Albums("Albums"), Songs("Songs"), Artists("Artists") }

class Detail(val key: String, val title: String, val subtitle: String, val tracks: List<Track>, val round: Boolean, val albums: List<Album> = emptyList())

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun Root(tracks: List<Track>, loaded: Boolean, granted: Boolean, player: PlayerState, onGrant: () -> Unit) {
    if (!granted) {
        Column(Modifier.fillMaxSize().padding(32.dp), Arrangement.Center, Alignment.CenterHorizontally) {
            Icon(MIcons.LibraryMusic, null, Modifier.size(72.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.size(24.dp))
            Text("Your music, on your phone", style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
            Spacer(Modifier.size(8.dp))
            Text(
                "Music needs access to the audio files on this device. Nothing leaves your phone.",
                style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
            )
            Spacer(Modifier.size(32.dp))
            Button(onGrant) { Text("Allow access") }
        }
        return
    }

    var tab by rememberSaveable { mutableStateOf(Tab.Albums) }
    var query by rememberSaveable { mutableStateOf("") }
    var stack by remember { mutableStateOf(listOf<Detail>()) }
    val detail = stack.lastOrNull()
    var nowPlaying by remember { mutableStateOf(false) }

    var lastDetail by remember { mutableStateOf<Detail?>(null) }
    if (detail != null) lastDetail = detail
    fun push(d: Detail) { stack = stack + d }
    var npBack by remember { mutableFloatStateOf(0f) }
    var detailBack by remember { mutableFloatStateOf(0f) }
    PredictiveBack(nowPlaying, { npBack = it }) { nowPlaying = false }
    PredictiveBack(!nowPlaying && detail != null, { detailBack = it }) { stack = stack.dropLast(1) }
    BackHandler(!nowPlaying && detail == null && query.isNotEmpty()) { query = "" }

    val q = query.trim()
    val filtered = remember(tracks, q) {
        if (q.isEmpty()) tracks else tracks.filter { it.title.contains(q, true) || it.artist.contains(q, true) || it.album.contains(q, true) }
    }
    val albums = remember(filtered) { filtered.albums() }
    val artists = remember(filtered) { filtered.artists() }

    SharedTransitionLayout {
    CompositionLocalProvider(LocalSharedScope provides this) {
    Box(Modifier.fillMaxSize()) {
        androidx.compose.material3.Scaffold(
            bottomBar = {
                Column {
                    MiniPlayer(player) { nowPlaying = true }
                    ShortNavigationBar {
                        Tab.entries.forEach { t ->
                            ShortNavigationBarItem(
                                selected = tab == t,
                                onClick = { tab = t; stack = emptyList() },
                                icon = { Icon(when (t) { Tab.Albums -> MIcons.LibraryMusic; Tab.Songs -> MIcons.MusicNote; Tab.Artists -> Icons.Default.Person }, null) },
                                label = { Text(t.label) },
                            )
                        }
                    }
                }
            },
        ) { padding ->
            val content = PaddingValues(bottom = padding.calculateBottomPadding())
            Box(Modifier.fillMaxSize()) {
                when {
                    !loaded -> Box(Modifier.fillMaxSize(), Alignment.Center) { LoadingIndicator() }
                    tracks.isEmpty() -> EmptyState("No music found", "Copy some audio files to your phone's Music folder and reopen the app.")
                    else -> AnimatedVisibility(detail == null, enter = fadeIn(), exit = fadeOut()) {
                        CompositionLocalProvider(LocalVisScope provides this) {
                            AnimatedContent(
                                tab, Modifier.fillMaxSize(),
                                transitionSpec = {
                                    (fadeIn(tween(210, 90)) + scaleIn(tween(210, 90), 0.92f)) togetherWith fadeOut(tween(90))
                                },
                                label = "tab",
                            ) { t ->
                                BrowsePage(
                                    t, tracks.size, query, { query = it },
                                    albums, artists, filtered, player, content,
                                ) { push(it) }
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            detail != null && !nowPlaying,
            enter = fadeIn() + scaleIn(initialScale = 0.94f), exit = fadeOut(),
        ) {
            val d = lastDetail
            if (d != null) Surface(Modifier.fillMaxSize().backLayer(detailBack), color = MaterialTheme.colorScheme.surface) {
                AnimatedContent(
                    d, Modifier.fillMaxSize(),
                    transitionSpec = {
                        val forward = targetState.key != initialState.key && stack.size >= 2 && stack.last() == targetState
                        (fadeIn(tween(220, 60)) + slideInHorizontally(tween(300)) { if (forward) it / 6 else -it / 6 }) togetherWith
                            (fadeOut(tween(120)) + slideOutHorizontally(tween(300)) { if (forward) -it / 6 else it / 6 })
                    },
                    label = "detail",
                ) { page ->
                    CompositionLocalProvider(LocalVisScope provides this) {
                        DetailPage(page, player, onBack = { stack = stack.dropLast(1) }, onNowPlaying = { nowPlaying = true }, open = ::push)
                    }
                }
            }
        }

        AnimatedVisibility(nowPlaying, enter = slideInVertically { it } + fadeIn(), exit = slideOutVertically { it } + fadeOut()) {
            Box(Modifier.backLayer(npBack)) { NowPlaying(player) { nowPlaying = false } }
        }
    }
    }
    }
}

/** Drives [onProgress] (0..1) while the system back gesture is dragged, and commits or cancels it. */
@Composable
private fun PredictiveBack(enabled: Boolean, onProgress: (Float) -> Unit, onBack: () -> Unit) {
    PredictiveBackHandler(enabled) { events ->
        try {
            events.collect { onProgress(it.progress) }
            onBack()
        } catch (e: CancellationException) {
            animate(1f, 0f) { v, _ -> onProgress(v) }
            throw e
        }
    }
    LaunchedEffect(enabled) { if (enabled) onProgress(0f) }
}

/** Shrinks and rounds the layer as the back gesture progresses. */
private fun Modifier.backLayer(progress: Float): Modifier = graphicsLayer {
    val s = 1f - 0.1f * progress
    scaleX = s; scaleY = s
    clip = progress > 0f
    shape = RoundedCornerShape((progress * 36).dp)
}

@Composable
fun EmptyState(title: String, body: String) {
    Column(Modifier.fillMaxSize().padding(32.dp), Arrangement.Center, Alignment.CenterHorizontally) {
        Icon(MIcons.MusicNote, null, Modifier.size(56.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.size(16.dp))
        Text(title, style = MaterialTheme.typography.titleLarge)
        Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
    }
}
