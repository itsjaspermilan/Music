package dev.music.ui

import android.graphics.Bitmap
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import dev.music.data.fmtTime
import dev.music.playback.PlayerState
import kotlinx.coroutines.delay

private fun Bitmap.averageColor(): Color {
    val px = Bitmap.createScaledBitmap(this, 1, 1, true).getPixel(0, 0)
    return Color(px).copy(alpha = 1f)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NowPlaying(player: PlayerState, close: () -> Unit) {
    val item = player.current ?: return
    val md = item.mediaMetadata
    val id = item.mediaId.toLongOrNull()

    var position by remember { mutableFloatStateOf(0f) }
    var scrubbing by remember { mutableStateOf(false) }
    LaunchedEffect(player.isPlaying, scrubbing, item.mediaId) {
        while (true) {
            if (!scrubbing) position = player.positionMs().toFloat()
            delay(400)
        }
    }
    val duration = player.durationMs.coerceAtLeast(1L).toFloat()

    val bmp by artBitmap(id, 800)
    val surface = MaterialTheme.colorScheme.surface
    val tint by animateColorAsState(bmp?.averageColor() ?: MaterialTheme.colorScheme.primaryContainer, label = "tint")
    val artScale by animateFloatAsState(if (player.isPlaying) 1f else 0.9f, label = "artScale")
    val corner by animateIntAsState(if (player.isPlaying) 30 else 50, label = "playShape")

    Surface(Modifier.fillMaxSize(), color = surface) {
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(tint.copy(alpha = 0.55f), surface, surface))))
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 24.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                FilledTonalIconButton(close) { Icon(MIcons.ExpandMore, "Close") }
                Text("Now playing", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.size(40.dp))
            }
            Spacer(Modifier.weight(1f))
            Art(
                id, Modifier.fillMaxWidth().aspectRatio(1f).scale(artScale).shadow(16.dp, RoundedCornerShape(44.dp)),
                px = 900, shape = RoundedCornerShape(44.dp),
            )
            Spacer(Modifier.weight(1f))
            Text(md.title?.toString().orEmpty(), style = MaterialTheme.typography.headlineMedium, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
            Text(md.artist?.toString().orEmpty(), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.size(16.dp))
            Slider(
                position.coerceIn(0f, duration),
                { position = it; scrubbing = true },
                Modifier.fillMaxWidth(),
                valueRange = 0f..duration,
                onValueChangeFinished = { player.seekTo(position.toLong()); scrubbing = false },
            )
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), Arrangement.SpaceBetween) {
                Text(fmtTime(position.toLong()), style = MaterialTheme.typography.labelMedium)
                Text(fmtTime(player.durationMs), style = MaterialTheme.typography.labelMedium)
            }
            Spacer(Modifier.size(12.dp))
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
                FilledTonalIconButton(player::previous, Modifier.size(width = 72.dp, height = 72.dp)) { Icon(MIcons.SkipPrevious, "Previous", Modifier.size(32.dp)) }
                FilledIconButton(player::toggle, Modifier.size(width = 120.dp, height = 80.dp), shape = RoundedCornerShape(percent = corner)) {
                    Icon(if (player.isPlaying) MIcons.Pause else Icons.Default.PlayArrow, if (player.isPlaying) "Pause" else "Play", Modifier.size(40.dp))
                }
                FilledTonalIconButton(player::next, Modifier.size(width = 72.dp, height = 72.dp)) { Icon(MIcons.SkipNext, "Next", Modifier.size(32.dp)) }
            }
            Spacer(Modifier.size(12.dp))
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
                FilledIconToggleButton(player.shuffle, { player.toggleShuffle() }) { Icon(MIcons.Shuffle, "Shuffle") }
                FilledIconToggleButton(player.repeat != Player.REPEAT_MODE_OFF, { player.cycleRepeat() }) {
                    Icon(if (player.repeat == Player.REPEAT_MODE_ONE) MIcons.RepeatOne else MIcons.Repeat, "Repeat")
                }
            }
            Spacer(Modifier.size(8.dp))
        }
    }
}
