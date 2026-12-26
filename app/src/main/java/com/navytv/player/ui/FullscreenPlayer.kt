package com.navytv.player.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.delay

/** Fullscreen playback. The infobar is laid out from the skin's own InfoBar geometry. */
@Composable
fun FullscreenPlayer(
    ui: MainUi,
    accent: Color,
    player: ExoPlayer?,
    onExit: () -> Unit,
    onStep: (Int) -> Unit = {},
    onPick: (com.navytv.player.data.Channel) -> Unit = {},
    onSection: (String) -> Unit = {}
) {
    var showInfo by remember { mutableStateOf(true) }
    // 0 = nothing, 1 = the channel tree, 2 = the player options, 3 = the section card menu
    var overlay by remember { mutableStateOf(0) }
    var aspect by remember { mutableStateOf(AspectRatioFrameLayout.RESIZE_MODE_FIT) }
    var stamp by remember { mutableLongStateOf(0L) }

    LaunchedEffect(showInfo, stamp) {
        if (showInfo) {
            delay(5000)
            showInfo = false
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (event.key) {
                    Key.Back -> {
                        // back closes the overlay, then the banner, and only then leaves the player
                        when {
                            overlay != 0 -> overlay = 0
                            showInfo -> showInfo = false
                            else -> onExit()
                        }
                        return@onPreviewKeyEvent true
                    }
                    Key.DirectionCenter, Key.Enter -> {
                        // inside the card or the tree, OK belongs to the focused row
                        if (overlay != 0) return@onPreviewKeyEvent false
                        // otherwise OK brings the banner back for its five seconds
                        showInfo = true
                        stamp = System.currentTimeMillis()
                        return@onPreviewKeyEvent true
                    }
                    Key.DirectionUp, Key.DirectionDown -> {
                        // next / previous channel without opening the list; inside an overlay the
                        // keys belong to the overlay's own focus
                        if (overlay != 0) return@onPreviewKeyEvent false
                        onStep(if (event.key == Key.DirectionDown) 1 else -1)
                        return@onPreviewKeyEvent true
                    }
                    Key.DirectionLeft -> {
                        // left opens the section card first; the tree comes from the card's TV row
                        overlay = if (overlay == 3) 0 else 3
                        return@onPreviewKeyEvent true
                    }
                    Key.DirectionRight -> {
                        // right opens the player options, right again closes them
                        overlay = if (overlay == 2) 0 else 2
                        return@onPreviewKeyEvent true
                    }
                    else -> {
                        showInfo = true
                        stamp = System.currentTimeMillis()
                        false
                    }
                }
            }
    ) {
        if (player != null) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        useController = false
                        resizeMode = aspect
                        setShowBuffering(PlayerView.SHOW_BUFFERING_NEVER)
                        this.player = player
                    }
                },
                update = { it.player = player; it.resizeMode = aspect },
                onRelease = { it.player = null },
                modifier = Modifier.fillMaxSize()
            )
        }
        if (showInfo && overlay == 0) {
            TvOsd(ui.toOsd(), Modifier.align(Alignment.BottomCenter), accent)
        }
        if (overlay == 3) {
            CardMenuOverlay(
                accent = accent,
                onTv = { overlay = 1 },
                onMovies = { overlay = 0; onSection("movies") },
                onShows = { overlay = 0; onSection("shows") },
                onSettings = { overlay = 0; onSection("settings") },
                onClose = { overlay = 0 }
            )
        }
        if (overlay == 1) {
            ChannelTreeOverlay(
                ui = ui,
                accent = accent,
                onPick = { channel ->
                    overlay = 0
                    onPick(channel)
                },
                onClose = { overlay = 0 }
            )
        }
        if (overlay == 2) {
            PlayerOptionsOverlay(
                player = player,
                accent = accent,
                onAspect = { mode ->
                    aspect = when (mode) {
                        0 -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                        1 -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                        2 -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                        else -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    }
                },
                onClose = { overlay = 0 }
            )
        }
    }
}


/**
 * The light splash: the name, one accent line and where it is. No spinner, no progress bar that
 * can lie, and it is on screen only while the first init runs - the controller lifts it after
 * three seconds at the latest, whatever happened.
 */
@Composable
fun StartupSplash(accent: Color) {
    Box(Modifier.fillMaxSize().background(Color(0xFF08080A)), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Label("Eco TV", 34.sp, Color.White, androidx.compose.ui.text.font.FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            Box(Modifier.width(64.dp).height(3.dp).background(accent))
            Spacer(Modifier.height(10.dp))
            Label("جاري التشغيل", 12.sp, Color(0xFF9A9A9A))
        }
    }
}
