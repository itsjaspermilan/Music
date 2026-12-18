package dev.music.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBars
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.music.playback.PlayerState

/** Album or artist page: big cover, title, then the track list (album) or album grid (artist). */
@Composable
fun DetailPage(d: Detail, player: PlayerState, onBack: () -> Unit, onNowPlaying: () -> Unit, open: (Detail) -> Unit) {
    Box(Modifier.fillMaxSize()) {
        val header: @Composable () -> Unit = {
            Column(Modifier.fillMaxWidth().statusBarsPadding().padding(top = 56.dp, bottom = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                val shape = if (d.round) CircleShape else RoundedCornerShape(40.dp)
                Art(
                    d.tracks.first().id,
                    Modifier.fillMaxWidth(if (d.round) 0.55f else 0.82f).aspectRatio(1f).shadow(if (d.round) 0.dp else 12.dp, shape),
                    px = 800, shape = shape, shareKey = "cover-${d.key}",
                )
                Spacer(Modifier.size(20.dp))
                Text(d.title, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                Text(d.subtitle, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            }
        }
        if (d.albums.isEmpty()) {
            TrackColumn(d.tracks, player, showArt = false, bottom = 96.dp, modifier = Modifier.navigationBarsPadding(), header = header)
        } else {
            LazyVerticalGrid(
                GridCells.Adaptive(156.dp), Modifier.fillMaxSize().navigationBarsPadding(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 112.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) { header() }
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button({ player.play(d.tracks, 0) }, Modifier.weight(1f)) {
                            Icon(Icons.Default.PlayArrow, null); Spacer(Modifier.width(8.dp)); Text("Play")
                        }
                        FilledTonalButton({ player.shuffle(d.tracks) }, Modifier.weight(1f)) {
                            Icon(MIcons.Shuffle, null); Spacer(Modifier.width(8.dp)); Text("Shuffle")
                        }
                    }
                }
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Text("Albums", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 4.dp))
                }
                items(d.albums, key = { it.id }) { a ->
                    Column(Modifier.clickable { open(Detail("al${a.id}", a.name, "${a.artist} · ${a.tracks.size} songs", a.tracks, false)) }) {
                        Art(a.tracks.first().id, Modifier.fillMaxWidth().aspectRatio(1f), 500, RoundedCornerShape(28.dp), "cover-al${a.id}")
                        Spacer(Modifier.size(8.dp))
                        Text(a.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${a.tracks.size} songs", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        val bar = with(LocalDensity.current) { WindowInsets.statusBars.getTop(this).toDp() }
        Box(
            Modifier.fillMaxWidth().height(bar + 8.dp)
                .background(Brush.verticalGradient(listOf(MaterialTheme.colorScheme.surface, Color.Transparent))),
        )
        FilledTonalIconButton(onBack, Modifier.statusBarsPadding().padding(8.dp)) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
        Column(Modifier.align(Alignment.BottomCenter).navigationBarsPadding(), verticalArrangement = Arrangement.Bottom) {
            MiniPlayer(player, onNowPlaying)
        }
    }
}
