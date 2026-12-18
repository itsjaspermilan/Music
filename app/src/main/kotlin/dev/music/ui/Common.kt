package dev.music.ui

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.Crossfade
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.music.data.Library
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.withContext

// A fling can ask for dozens of covers at once; decoding a few at a time keeps scrolling smooth.
@OptIn(ExperimentalCoroutinesApi::class)
private val artDispatcher = Dispatchers.IO.limitedParallelism(3)

/** Loads a track's artwork off the main thread, showing a cached copy straight away if there is one. */
@Composable
fun artBitmap(trackId: Long?, px: Int): State<Bitmap?> {
    val resolver = LocalContext.current.contentResolver
    return produceState(trackId?.let { Library.cachedArt(it, px) }, trackId, px) {
        value = trackId?.let { Library.cachedArt(it, px) }
        if (trackId != null && value == null) value = withContext(artDispatcher) { Library.art(resolver, trackId, px) }
    }
}

val LocalSharedScope = compositionLocalOf<SharedTransitionScope?> { null }
val LocalVisScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

/** Artwork that fades in once loaded and, with a [shareKey], flies between screens as a shared element. */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Art(trackId: Long?, modifier: Modifier = Modifier, px: Int = 400, shape: Shape = MaterialTheme.shapes.extraLarge, shareKey: String? = null) {
    val bmp by artBitmap(trackId, px)
    val scope = LocalSharedScope.current
    val vis = LocalVisScope.current
    val shared = if (shareKey != null && scope != null && vis != null) {
        with(scope) { Modifier.sharedElement(rememberSharedContentState(shareKey), vis) }
    } else Modifier
    Box(shared.then(modifier).clip(shape).background(MaterialTheme.colorScheme.secondaryContainer), Alignment.Center) {
        Crossfade(bmp, Modifier.fillMaxSize(), label = "art") { b ->
            Box(Modifier.fillMaxSize(), Alignment.Center) {
                if (b != null) Image(remember(b) { b.asImageBitmap() }, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                else Icon(MIcons.MusicNote, null, Modifier.size(40.dp), tint = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.6f))
            }
        }
    }
}

/** Expressive "segmented list" shape: big outer corners, tight inner corners. */
fun segmentShape(index: Int, count: Int, outer: Dp = 24.dp, inner: Dp = 6.dp): Shape {
    val top = if (index == 0) outer else inner
    val bottom = if (index == count - 1) outer else inner
    return RoundedCornerShape(CornerSize(top), CornerSize(top), CornerSize(bottom), CornerSize(bottom))
}
