package dev.music

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import dev.music.data.Library
import dev.music.data.Track
import dev.music.playback.PlayerState
import dev.music.ui.MusicTheme
import dev.music.ui.Root
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private var tracks by mutableStateOf<List<Track>>(emptyList())
    private var loaded by mutableStateOf(false)
    private var granted by mutableStateOf(false)
    private lateinit var player: PlayerState

    private val permissions = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        granted = hasAudioPermission()
        if (granted) reload()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        player = PlayerState(this)
        granted = hasAudioPermission()
        if (granted) {
            tracks = Library.loadCached(this)
            loaded = tracks.isNotEmpty()
        }
        setContent {
            MusicTheme {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
                    Root(tracks, loaded, granted, player) {
                        permissions.launch(arrayOf(Manifest.permission.READ_MEDIA_AUDIO, Manifest.permission.POST_NOTIFICATIONS))
                    }
                }
            }
        }
    }

    // Pick up files copied to the phone while the app was in the background.
    override fun onStart() {
        super.onStart()
        granted = hasAudioPermission()
        if (granted) reload()
    }

    private fun hasAudioPermission() =
        ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_AUDIO) == PackageManager.PERMISSION_GRANTED

    private fun reload() {
        lifecycleScope.launch {
            val fresh = withContext(Dispatchers.IO) { Library.load(contentResolver).also { Library.saveCache(this@MainActivity, it) } }
            if (fresh != tracks) tracks = fresh
            loaded = true
        }
    }
}
