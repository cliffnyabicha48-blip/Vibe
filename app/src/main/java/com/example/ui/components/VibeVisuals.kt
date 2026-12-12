package com.example.ui.components

import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.example.R
import com.example.data.MediaEncoder
import com.example.ui.theme.AmberTertiary
import com.example.ui.theme.CoralPrimary
import com.example.ui.theme.CyanSecondary
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SurfaceElevated
import kotlinx.coroutines.delay

@Composable
fun rememberDecodedBase64Bitmap(base64: String?): ImageBitmap? {
    val cached = remember(base64) { MediaEncoder.getCachedBitmap(base64) }
    val state by produceState<ImageBitmap?>(initialValue = cached, key1 = base64) {
        if (value == null && !base64.isNullOrBlank()) {
            value = MediaEncoder.decodeBase64Async(base64)
        }
    }
    return state
}

@Composable
fun BackdropArtwork(
    backdropKey: String,
    mediaBase64: String? = null,
    modifier: Modifier = Modifier
) {
    val decodedBitmap = rememberDecodedBase64Bitmap(mediaBase64)

    Box(modifier = modifier) {
        if (decodedBitmap != null) {
            Image(
                bitmap = decodedBitmap,
                contentDescription = "User media",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            when (backdropKey) {
                "sunset" -> Image(
                    painter = painterResource(id = R.drawable.img_story_sunset),
                    contentDescription = "Twilight rooftop backdrop",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                "synth" -> Image(
                    painter = painterResource(id = R.drawable.img_story_synth),
                    contentDescription = "Prism synthwave backdrop",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                "coastal" -> Image(
                    painter = painterResource(id = R.drawable.img_story_coastal),
                    contentDescription = "Bioluminescent coastal backdrop",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                "electric_cyan" -> Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFF071B2E), Color(0xFF0F3D5E), Color(0xFF1E1B4B)),
                            start = Offset.Zero,
                            end = Offset(size.width, size.height)
                        )
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(CyanSecondary.copy(alpha = 0.45f), Color.Transparent),
                            center = Offset(size.width * 0.78f, size.height * 0.28f),
                            radius = size.minDimension * 0.7f
                        ),
                        center = Offset(size.width * 0.78f, size.height * 0.28f),
                        radius = size.minDimension * 0.7f
                    )
                }
                else -> Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFF1F091A), Color(0xFF3E102F), ObsidianBg),
                            start = Offset.Zero,
                            end = Offset(size.width, size.height)
                        )
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(CoralPrimary.copy(alpha = 0.5f), Color.Transparent),
                            center = Offset(size.width * 0.28f, size.height * 0.3f),
                            radius = size.minDimension * 0.7f
                        ),
                        center = Offset(size.width * 0.28f, size.height * 0.3f),
                        radius = size.minDimension * 0.7f
                    )
                }
            }
        }
    }
}

@Composable
fun AvatarBadge(
    name: String,
    photoUrl: String?,
    size: Dp = 48.dp,
    hasStoryRing: Boolean = false,
    online: Boolean = false,
    modifier: Modifier = Modifier
) {
    val ringBrush = Brush.sweepGradient(
        colors = listOf(CoralPrimary, AmberTertiary, CyanSecondary, CoralPrimary)
    )
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (hasStoryRing) {
                        Modifier
                            .border(2.5.dp, ringBrush, CircleShape)
                            .padding(3.dp)
                    } else {
                        Modifier.border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                    }
                )
                .clip(CircleShape)
                .background(SurfaceElevated),
            contentAlignment = Alignment.Center
        ) {
            if (!photoUrl.isNullOrBlank()) {
                AsyncImage(
                    model = photoUrl,
                    contentDescription = "$name avatar",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                Text(
                    text = name.trim().take(1).uppercase().ifBlank { "V" },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
        if (online) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size((size * 0.26f).coerceIn(10.dp, 16.dp))
                    .clip(CircleShape)
                    .background(ObsidianBg)
                    .padding(2.dp)
                    .clip(CircleShape)
                    .background(EmeraldOnline)
            )
        }
    }
}

@Composable
fun AnimatedSpectrumBars(
    active: Boolean = true,
    barColor: Color = CyanSecondary,
    modifier: Modifier = Modifier
) {
    if (!active) {
        Row(
            modifier = modifier,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            repeat(4) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(barColor.copy(alpha = 0.6f))
                )
            }
        }
        return
    }
    val transition = rememberInfiniteTransition(label = "spectrum")
    val bars = listOf(0, 120, 240, 360)
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        bars.forEachIndexed { index, delayMs ->
            val ratio by transition.animateFloat(
                initialValue = 0.3f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(
                        durationMillis = 480 + index * 90,
                        delayMillis = delayMs,
                        easing = FastOutSlowInEasing
                    ),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "bar_$index"
            )
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height((16.dp * ratio).coerceAtLeast(4.dp))
                    .clip(RoundedCornerShape(50))
                    .background(barColor)
            )
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
fun ExoVideoPlayerBox(
    videoUrl: String,
    isPlaying: Boolean,
    isMuted: Boolean,
    modifier: Modifier = Modifier,
    fallbackBackdropKey: String = "sunset",
    fallbackMediaBase64: String? = null,
    onProgressChanged: ((Float) -> Unit)? = null
) {
    val context = LocalContext.current
    var isBuffering by remember(videoUrl) { mutableStateOf(true) }
    var hasFailed by remember(videoUrl) { mutableStateOf(false) }

    val player = remember(videoUrl) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(videoUrl))
            repeatMode = Player.REPEAT_MODE_ONE
            prepare()
        }
    }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING || playbackState == Player.STATE_IDLE
            }

            override fun onPlayerError(error: PlaybackException) {
                hasFailed = true
                isBuffering = false
            }
        }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            player.release()
        }
    }

    LaunchedEffect(player, isPlaying, isMuted) {
        player.volume = if (isMuted) 0f else 1f
        player.playWhenReady = isPlaying
    }

    LaunchedEffect(player, isPlaying, onProgressChanged) {
        if (onProgressChanged != null && isPlaying) {
            while (true) {
                val dur = player.duration.coerceAtLeast(1L)
                val pos = player.currentPosition.coerceAtLeast(0L)
                if (player.duration > 0L) {
                    onProgressChanged((pos.toFloat() / dur.toFloat()).coerceIn(0f, 1f))
                }
                delay(200L)
            }
        }
    }

    Box(modifier = modifier.background(Color.Black)) {
        if (hasFailed) {
            BackdropArtwork(
                backdropKey = fallbackBackdropKey,
                mediaBase64 = fallbackMediaBase64,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        this.player = player
                        useController = false
                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                        setShutterBackgroundColor(android.graphics.Color.BLACK)
                        layoutParams = FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
            if (isBuffering && isPlaying) {
                CircularProgressIndicator(
                    color = CoralPrimary,
                    strokeWidth = 2.5.dp,
                    modifier = Modifier
                        .size(34.dp)
                        .align(Alignment.Center)
                )
            }
        }
    }
}

@Composable
fun PulseAuraRing(
    active: Boolean,
    color: Color = CoralPrimary,
    modifier: Modifier = Modifier
) {
    if (!active) return
    val transition = rememberInfiniteTransition(label = "pulse_aura")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "aura_phase"
    )
    Canvas(modifier = modifier) {
        val r1 = (size.minDimension / 2f) * (0.55f + 0.45f * phase)
        val a1 = (1f - phase) * 0.45f
        drawCircle(
            color = color.copy(alpha = a1),
            radius = r1
        )
        val phase2 = (phase + 0.5f) % 1f
        val r2 = (size.minDimension / 2f) * (0.55f + 0.45f * phase2)
        val a2 = (1f - phase2) * 0.35f
        drawCircle(
            color = CyanSecondary.copy(alpha = a2),
            radius = r2
        )
    }
}
