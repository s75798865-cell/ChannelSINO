package com.example.ui.player

import android.net.Uri
import android.view.LayoutInflater
import android.view.TextureView
import android.view.ViewGroup
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Cached
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.data.model.Channel
import com.example.data.model.NetworkQualityTier
import com.example.data.model.NetworkSpeedInfo
import com.example.data.model.ServerSource
import com.example.data.model.StreamQuality
import com.example.ui.theme.BeinAmberVip
import com.example.ui.theme.BeinBorder
import com.example.ui.theme.BeinCrimson
import com.example.ui.theme.BeinEmeraldLive
import com.example.ui.theme.BeinPurpleDark
import com.example.ui.theme.BeinPurplePrimary
import com.example.ui.theme.BeinSurfaceCard
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.AspectRatioMode
import kotlinx.coroutines.delay

@OptIn(UnstableApi::class)
@Composable
fun BeinVideoPlayer(
    channel: Channel?,
    currentServer: ServerSource?,
    isPlaying: Boolean,
    isFullscreen: Boolean,
    aspectRatioMode: AspectRatioMode,
    audioTrack: String,
    streamQuality: StreamQuality = StreamQuality.AUTO,
    autoAdaptedQuality: StreamQuality = StreamQuality.FHD_1080P,
    onTogglePlay: (Boolean) -> Unit,
    onToggleFullscreen: () -> Unit,
    onSelectServer: (ServerSource) -> Unit,
    onCycleAspectRatio: () -> Unit,
    onFailover: () -> Unit,
    onOpenQualitySelector: () -> Unit = {},
    onToggleMinimize: (() -> Unit)? = null,
    useParentSize: Boolean = false,
    isTvMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var isBuffering by remember { mutableStateOf(false) }
    var playbackError by remember { mutableStateOf<String?>(null) }
    var showControls by remember { mutableStateOf(true) }
    var hasChildFocus by remember { mutableStateOf(false) }
    var isPointerHovered by remember { mutableStateOf(false) }
    var interactionTick by remember { mutableStateOf(0) }
    var pendingFocusOnPlay by remember { mutableStateOf(false) }
    var videoAspectRatio by remember { mutableStateOf(16f / 9f) }
    val textureViewRef = remember { arrayOfNulls<TextureView>(1) }
    val playPauseFocusRequester = remember { FocusRequester() }

    // Automatically hide player HUD buttons after 4.5s of inactivity,
    // staying alive while the user is hovering with a mouse or actively navigating with TV/Gamepad
    LaunchedEffect(showControls, interactionTick, playbackError, isPointerHovered, hasChildFocus) {
        if (showControls && playbackError == null && !isPointerHovered && !hasChildFocus) {
            delay(4500)
            showControls = false
        }
    }

    LaunchedEffect(showControls, pendingFocusOnPlay) {
        if (showControls && pendingFocusOnPlay) {
            pendingFocusOnPlay = false
            runCatching { playPauseFocusRequester.requestFocus() }
        }
    }

    var retryTrigger by remember { mutableStateOf(0) }
    val failedServerIds = remember(channel?.id) { mutableSetOf<String>() }
    val latestChannel by rememberUpdatedState(channel)
    val latestServer by rememberUpdatedState(currentServer)
    val latestFailedIds by rememberUpdatedState(failedServerIds)
    val latestOnFailover by rememberUpdatedState(onFailover)

    val exoPlayer = remember {
        val httpDataSourceFactory = DefaultHttpDataSource.Factory()
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(15000)
            .setReadTimeoutMs(25000)
            .setUserAgent("IPTVSmarters/1.0")
            .setDefaultRequestProperties(
                mapOf(
                    "Accept" to "*/*",
                    "Connection" to "keep-alive"
                )
            )

        val mediaSourceFactory = DefaultMediaSourceFactory(context)
            .setDataSourceFactory(httpDataSourceFactory)

        ExoPlayer.Builder(context)
            .setMediaSourceFactory(mediaSourceFactory)
            .build().apply {
                playWhenReady = true
                repeatMode = Player.REPEAT_MODE_ALL
            }
    }

    // Attach listeners
    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                isBuffering = (state == Player.STATE_BUFFERING)
                if (state == Player.STATE_READY) {
                    playbackError = null
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                isBuffering = false
                val cause = error.cause
                val httpCode = (cause as? androidx.media3.datasource.HttpDataSource.InvalidResponseCodeException)?.responseCode
                val isConnectionOrAuthError = httpCode in listOf(403, 409, 503)

                // Cleanly release connection on server
                exoPlayer.stop()
                exoPlayer.clearMediaItems()

                latestServer?.id?.let { latestFailedIds.add(it) }
                val totalServers = latestChannel?.servers?.size ?: 0
                val hasUntriedBackup = totalServers > 1 && latestFailedIds.size < totalServers

                if (hasUntriedBackup) {
                    playbackError = if (isConnectionOrAuthError) {
                        "السيرفر مشغول حالياً (HTTP $httpCode). جارٍ التحويل للسيرفر الاحتياطي..."
                    } else {
                        "انقطع البث مؤقتاً. جارٍ التحويل للسيرفر الاحتياطي..."
                    }
                    latestOnFailover()
                } else {
                    playbackError = if (httpCode != null) {
                        "تعذّر تشغيل البث (HTTP $httpCode). اضغط إعادة المحاولة."
                    } else {
                        "تعذّر تشغيل البث حالياً. اضغط إعادة المحاولة."
                    }
                }
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                onTogglePlay(playing)
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) {
                    val ratio = (videoSize.width * videoSize.pixelWidthHeightRatio) / videoSize.height.toFloat()
                    if (ratio.isFinite() && ratio > 0.2f) {
                        videoAspectRatio = ratio
                    }
                }
            }
        }
        exoPlayer.addListener(listener)

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> exoPlayer.pause()
                Lifecycle.Event.ON_RESUME -> if (isPlaying) exoPlayer.play()
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            exoPlayer.removeListener(listener)
            exoPlayer.stop()
            exoPlayer.clearMediaItems()
            exoPlayer.release()
        }
    }

    // Update media item when server changes or retry is triggered
    LaunchedEffect(currentServer?.streamUrl, retryTrigger) {
        currentServer?.streamUrl?.let { url ->
            playbackError = null
            isBuffering = true
            try {
                // Ensure previous stream connections are completely stopped and socket closed
                exoPlayer.stop()
                exoPlayer.clearMediaItems()
                delay(250)

                val uri = Uri.parse(url)
                val mediaItem = MediaItem.Builder()
                    .setUri(uri)
                    .apply {
                        when {
                            url.contains(".m3u8", ignoreCase = true) -> setMimeType(MimeTypes.APPLICATION_M3U8)
                            url.contains(".ts", ignoreCase = true) -> setMimeType(MimeTypes.VIDEO_MP2T)
                            url.contains(".mp4", ignoreCase = true) -> setMimeType(MimeTypes.VIDEO_MP4)
                            url.contains(".mkv", ignoreCase = true) -> setMimeType(MimeTypes.VIDEO_MATROSKA)
                            url.contains(".mpd", ignoreCase = true) -> setMimeType(MimeTypes.APPLICATION_MPD)
                            url.contains("/live/", ignoreCase = true) -> setMimeType(MimeTypes.VIDEO_MP2T)
                            url.contains("/series/", ignoreCase = true) -> setMimeType(MimeTypes.VIDEO_MP4)
                            url.contains("/movie/", ignoreCase = true) -> setMimeType(MimeTypes.VIDEO_MP4)
                        }
                    }
                    .build()
                exoPlayer.setMediaItem(mediaItem)
                exoPlayer.prepare()
                exoPlayer.playWhenReady = isPlaying
            } catch (e: Exception) {
                playbackError = "Unable to load stream"
            }
        }
    }

    // Update playWhenReady
    LaunchedEffect(isPlaying) {
        if (exoPlayer.isPlaying != isPlaying) {
            exoPlayer.playWhenReady = isPlaying
        }
    }

    // Apply quality track selection limits to ExoPlayer unconstrained for all DPIs (540, 560+ dpi, mobile, TV)
    LaunchedEffect(streamQuality, autoAdaptedQuality) {
        val effectiveQuality = if (streamQuality == StreamQuality.AUTO) autoAdaptedQuality else streamQuality
        val (maxWidth, maxHeight, maxBitrate) = when (effectiveQuality) {
            StreamQuality.UHD_4K -> Triple(3840, 2160, Int.MAX_VALUE)
            StreamQuality.FHD_1080P -> Triple(1920, 1080, 15000000)
            StreamQuality.HD_720P -> Triple(1280, 720, 6000000)
            StreamQuality.SD_480P -> Triple(1024, 576, 2500000)
            StreamQuality.AUTO -> Triple(Int.MAX_VALUE, Int.MAX_VALUE, Int.MAX_VALUE)
        }
        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
            .buildUpon()
            .setMaxVideoSize(maxWidth, maxHeight)
            .setMaxVideoBitrate(maxBitrate)
            .setViewportSize(Int.MAX_VALUE, Int.MAX_VALUE, true)
            .build()
    }

    val containerModifier = when {
        isFullscreen -> Modifier.fillMaxSize()
        useParentSize -> modifier.fillMaxSize()
        else -> modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
    }

    Box(
        modifier = containerModifier
            .background(Color.Black)
            .then(
                if (hasChildFocus && !isFullscreen) {
                    Modifier.border(2.dp, BeinAmberVip)
                } else {
                    Modifier
                }
            )
            .onFocusChanged { hasChildFocus = it.hasFocus }
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        when (event.type) {
                            PointerEventType.Enter, PointerEventType.Move -> {
                                isPointerHovered = true
                                interactionTick++
                                if (!showControls && playbackError == null) {
                                    showControls = true
                                }
                            }
                            PointerEventType.Exit -> {
                                isPointerHovered = false
                            }
                            else -> {}
                        }
                    }
                }
            }
            .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.type == KeyEventType.KeyDown) {
                    val k = keyEvent.key
                    val isNavKey = k == Key.DirectionUp || k == Key.DirectionDown ||
                            k == Key.DirectionLeft || k == Key.DirectionRight ||
                            k == Key.DirectionCenter || k == Key.Enter ||
                            k == Key.NumPadEnter || k == Key.Spacebar
                    if (isNavKey && playbackError == null) {
                        interactionTick++
                        if (!showControls) {
                            pendingFocusOnPlay = true
                            showControls = true
                            return@onPreviewKeyEvent true
                        }
                    }
                }
                false
            }
            .testTag("bein_video_player_box")
    ) {
        // Player View backed by TextureView (non-focusable & non-clickable so Compose touch & TV D-pad control player buttons cleanly)
        AndroidView(
            factory = { ctx ->
                val inflated = try {
                    LayoutInflater.from(ctx).inflate(R.layout.bein_player_texture_view, null, false) as PlayerView
                } catch (_: Throwable) {
                    PlayerView(ctx)
                }
                inflated.apply {
                    player = exoPlayer
                    useController = false
                    isFocusable = false
                    isFocusableInTouchMode = false
                    isClickable = false
                    isLongClickable = false
                    descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
                    resizeMode = when (aspectRatioMode) {
                        AspectRatioMode.FIT -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                        AspectRatioMode.ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                        AspectRatioMode.FILL -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                    }
                    textureViewRef[0] = videoSurfaceView as? TextureView
                }
            },
            update = { playerView ->
                playerView.player = exoPlayer
                playerView.isFocusable = false
                playerView.isFocusableInTouchMode = false
                playerView.isClickable = false
                playerView.isLongClickable = false
                playerView.descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
                playerView.resizeMode = when (aspectRatioMode) {
                    AspectRatioMode.FIT -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                    AspectRatioMode.ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    AspectRatioMode.FILL -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                }
                textureViewRef[0] = playerView.videoSurfaceView as? TextureView
            },
            modifier = Modifier.fillMaxSize()
        )

        // Real-time top-left blur overlay on all beIN Sports channels (including fullscreen & when HUD auto-hides)
        if (channel?.isBeinSports() == true) {
            BeinTopLeftBlurOverlay(
                textureViewProvider = { textureViewRef[0] },
                videoAspectRatio = videoAspectRatio,
                aspectRatioMode = aspectRatioMode,
                isPlaying = isPlaying
            )

            // Blur circular "SA" watermark on Server 2 (sans7) beIN Sports 1-9 feeds
            val isSecondServer = currentServer?.streamUrl?.contains("sans7", ignoreCase = true) == true ||
                currentServer?.name?.contains("2") == true
            if (isSecondServer) {
                BeinSaCircleBlurOverlay(
                    textureViewProvider = { textureViewRef[0] },
                    videoAspectRatio = videoAspectRatio,
                    aspectRatioMode = aspectRatioMode,
                    isPlaying = isPlaying
                )
            }
        }

        // Buffering indicator (never blocks touches)
        if (isBuffering && playbackError == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.35f)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(
                        color = BeinPurplePrimary,
                        strokeWidth = 3.dp,
                        modifier = Modifier.size(44.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Buffering Stream...",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        // Non-focusable background tap surface when controls are visible so empty video taps toggle HUD without stealing button focus
        if (showControls && playbackError == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onTap = {
                                showControls = false
                            }
                        )
                    }
            )
        }

        // When controls are hidden, allow screen tap or pressing TV OK on focused player to reveal controls
        if (!showControls && playbackError == null) {
            var isRevealFocused by remember { mutableStateOf(false) }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (isRevealFocused && !isFullscreen) {
                            Modifier.border(2.dp, BeinAmberVip)
                        } else {
                            Modifier
                        }
                    )
                    .onFocusChanged { isRevealFocused = it.isFocused }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        pendingFocusOnPlay = isRevealFocused
                        showControls = true
                        interactionTick++
                    }
                    .testTag("player_reveal_controls_surface")
            )
        }

        // Error & Auto-failover prompt
        if (playbackError != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.85f))
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = "Error",
                        tint = BeinCrimson,
                        modifier = Modifier.size(36.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = playbackError ?: "Stream Unavailable",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        var isRetryFocused by remember { mutableStateOf(false) }
                        Button(
                            onClick = {
                                failedServerIds.clear()
                                retryTrigger++
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = BeinPurpleDark),
                            shape = RoundedCornerShape(20.dp),
                            border = androidx.compose.foundation.BorderStroke(
                                if (isRetryFocused) 2.5.dp else 1.dp,
                                if (isRetryFocused) BeinAmberVip else BeinPurplePrimary
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .onFocusChanged { isRetryFocused = it.isFocused }
                                .testTag("retry_stream_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Retry", fontSize = 12.sp)
                        }
                        var isNextServerFocused by remember { mutableStateOf(false) }
                        Button(
                            onClick = onFailover,
                            colors = ButtonDefaults.buttonColors(containerColor = BeinPurplePrimary),
                            shape = RoundedCornerShape(20.dp),
                            border = if (isNextServerFocused) {
                                androidx.compose.foundation.BorderStroke(2.5.dp, BeinAmberVip)
                            } else null,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .onFocusChanged { isNextServerFocused = it.isFocused }
                                .testTag("switch_backup_server_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Cached,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Next Server", fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // Custom HUD Controls Overlay (hidden during playbackError so Retry/Next Server stay fully clickable)
        AnimatedVisibility(
            visible = showControls && playbackError == null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.75f),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.85f)
                            )
                        )
                    )
                    .padding(10.dp)
            ) {
                // Top HUD: Channel Name, Live Badge, Ping & Quality, Fullscreen toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        Surface(
                            color = BeinCrimson,
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier.padding(end = 8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(Color.White)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "LIVE",
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Column {
                            Text(
                                text = channel?.name ?: "beIN SPORTS",
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (currentServer != null) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Sensors,
                                        contentDescription = null,
                                        tint = BeinEmeraldLive,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = "${currentServer.quality} • ${currentServer.latencyMs}ms",
                                        color = BeinEmeraldLive,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // Quality button (mouse hover + controller/remote focus + 48dp target)
                        var isQualityFocused by remember { mutableStateOf(false) }
                        val qualityInteraction = remember { MutableInteractionSource() }
                        val isQualityHovered by qualityInteraction.collectIsHoveredAsState()
                        val qualityActive = isQualityFocused || isQualityHovered
                        Surface(
                            color = if (qualityActive) BeinPurplePrimary else if (streamQuality == StreamQuality.AUTO) BeinEmeraldLive.copy(alpha = 0.25f) else BeinPurplePrimary.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(12.dp),
                            border = androidx.compose.foundation.BorderStroke(
                                if (qualityActive) 2.5.dp else 1.dp,
                                if (qualityActive) BeinAmberVip else if (streamQuality == StreamQuality.AUTO) BeinEmeraldLive else BeinBorder
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(12.dp))
                                .onFocusChanged {
                                    isQualityFocused = it.isFocused
                                    if (it.isFocused) interactionTick++
                                }
                                .hoverable(qualityInteraction)
                                .clickable(interactionSource = qualityInteraction, indication = androidx.compose.foundation.LocalIndication.current) {
                                    interactionTick++
                                    onOpenQualitySelector()
                                }
                                .testTag("quality_selector_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Tune,
                                    contentDescription = "Stream Quality",
                                    tint = if (isQualityFocused) Color.White else if (streamQuality == StreamQuality.AUTO) BeinEmeraldLive else Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (streamQuality == StreamQuality.AUTO) "AUTO (${autoAdaptedQuality.badge})" else streamQuality.badge,
                                    color = if (isQualityFocused) Color.White else if (streamQuality == StreamQuality.AUTO) BeinEmeraldLive else Color.White,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        // Aspect Ratio button (48dp touch target + mouse hover + TV/gamepad focus highlight)
                        var isAspectFocused by remember { mutableStateOf(false) }
                        val aspectInteraction = remember { MutableInteractionSource() }
                        val isAspectHovered by aspectInteraction.collectIsHoveredAsState()
                        val aspectActive = isAspectFocused || isAspectHovered
                        IconButton(
                            onClick = {
                                interactionTick++
                                onCycleAspectRatio()
                            },
                            interactionSource = aspectInteraction,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .onFocusChanged {
                                    isAspectFocused = it.isFocused
                                    if (it.isFocused) interactionTick++
                                }
                                .hoverable(aspectInteraction)
                                .testTag("aspect_ratio_button")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(if (aspectActive) BeinPurplePrimary else Color.Black.copy(alpha = 0.45f))
                                    .border(
                                        width = if (aspectActive) 2.dp else 1.dp,
                                        color = if (aspectActive) BeinAmberVip else Color.White.copy(alpha = 0.25f),
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AspectRatio,
                                    contentDescription = "Aspect Ratio",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        // Fullscreen button (48dp touch target + mouse hover + TV/gamepad focus highlight)
                        var isFullscreenFocused by remember { mutableStateOf(false) }
                        val fullscreenInteraction = remember { MutableInteractionSource() }
                        val isFullscreenHovered by fullscreenInteraction.collectIsHoveredAsState()
                        val fullscreenActive = isFullscreenFocused || isFullscreenHovered
                        IconButton(
                            onClick = {
                                interactionTick++
                                onToggleFullscreen()
                            },
                            interactionSource = fullscreenInteraction,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .onFocusChanged {
                                    isFullscreenFocused = it.isFocused
                                    if (it.isFocused) interactionTick++
                                }
                                .hoverable(fullscreenInteraction)
                                .testTag("fullscreen_toggle_button")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(if (fullscreenActive) BeinPurplePrimary else Color.Black.copy(alpha = 0.45f))
                                    .border(
                                        width = if (fullscreenActive) 2.dp else 1.dp,
                                        color = if (fullscreenActive) BeinAmberVip else Color.White.copy(alpha = 0.25f),
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isFullscreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                                    contentDescription = "Fullscreen",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        // Minimize to floating bar button (48dp touch target + mouse hover + TV/gamepad focus highlight)
                        if (onToggleMinimize != null && !isFullscreen) {
                            var isMinimizeFocused by remember { mutableStateOf(false) }
                            val minimizeInteraction = remember { MutableInteractionSource() }
                            val isMinimizeHovered by minimizeInteraction.collectIsHoveredAsState()
                            val minimizeActive = isMinimizeFocused || isMinimizeHovered
                            IconButton(
                                onClick = {
                                    interactionTick++
                                    onToggleMinimize()
                                },
                                interactionSource = minimizeInteraction,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .onFocusChanged {
                                        isMinimizeFocused = it.isFocused
                                        if (it.isFocused) interactionTick++
                                    }
                                    .hoverable(minimizeInteraction)
                                    .testTag("minimize_player_button")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(if (minimizeActive) BeinPurplePrimary else Color.Black.copy(alpha = 0.45f))
                                        .border(
                                            width = if (minimizeActive) 2.dp else 1.dp,
                                            color = if (minimizeActive) BeinAmberVip else Color.White.copy(alpha = 0.25f),
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowDown,
                                        contentDescription = "Minimize Player",
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Center Play/Pause & Skip
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    var isRewindFocused by remember { mutableStateOf(false) }
                    val rewindInteraction = remember { MutableInteractionSource() }
                    val isRewindHovered by rewindInteraction.collectIsHoveredAsState()
                    val rewindActive = isRewindFocused || isRewindHovered
                    IconButton(
                        onClick = {
                            interactionTick++
                            val currentPos = exoPlayer.currentPosition
                            exoPlayer.seekTo((currentPos - 10000).coerceAtLeast(0))
                        },
                        interactionSource = rewindInteraction,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .onFocusChanged {
                                isRewindFocused = it.isFocused
                                if (it.isFocused) interactionTick++
                            }
                            .hoverable(rewindInteraction)
                            .testTag("rewind_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(if (rewindActive) BeinPurplePrimary else Color.Black.copy(alpha = 0.55f))
                                .border(
                                    width = if (rewindActive) 2.5.dp else 1.dp,
                                    color = if (rewindActive) BeinAmberVip else Color.White.copy(alpha = 0.25f),
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.FastRewind,
                                contentDescription = "Rewind 10s",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    var isPlayFocused by remember { mutableStateOf(false) }
                    val playInteraction = remember { MutableInteractionSource() }
                    val isPlayHovered by playInteraction.collectIsHoveredAsState()
                    val playActive = isPlayFocused || isPlayHovered
                    IconButton(
                        onClick = {
                            interactionTick++
                            val target = !isPlaying
                            exoPlayer.playWhenReady = target
                            onTogglePlay(target)
                        },
                        interactionSource = playInteraction,
                        modifier = Modifier
                            .size(58.dp)
                            .focusRequester(playPauseFocusRequester)
                            .onFocusChanged {
                                isPlayFocused = it.isFocused
                                if (it.isFocused) interactionTick++
                            }
                            .hoverable(playInteraction)
                            .clip(CircleShape)
                            .background(if (playActive) BeinPurplePrimary else BeinPurplePrimary.copy(alpha = 0.9f))
                            .border(
                                width = if (playActive) 3.dp else 1.5.dp,
                                color = if (playActive) BeinAmberVip else Color.White.copy(alpha = 0.45f),
                                shape = CircleShape
                            )
                            .testTag("play_pause_button")
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = Color.White,
                            modifier = Modifier.size(30.dp)
                        )
                    }

                    var isForwardFocused by remember { mutableStateOf(false) }
                    val forwardInteraction = remember { MutableInteractionSource() }
                    val isForwardHovered by forwardInteraction.collectIsHoveredAsState()
                    val forwardActive = isForwardFocused || isForwardHovered
                    IconButton(
                        onClick = {
                            interactionTick++
                            val currentPos = exoPlayer.currentPosition
                            val duration = exoPlayer.duration
                            if (duration > 0) {
                                exoPlayer.seekTo((currentPos + 10000).coerceAtMost(duration))
                            }
                        },
                        interactionSource = forwardInteraction,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .onFocusChanged {
                                isForwardFocused = it.isFocused
                                if (it.isFocused) interactionTick++
                            }
                            .hoverable(forwardInteraction)
                            .testTag("fast_forward_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(if (forwardActive) BeinPurplePrimary else Color.Black.copy(alpha = 0.55f))
                                .border(
                                    width = if (forwardActive) 2.5.dp else 1.dp,
                                    color = if (forwardActive) BeinAmberVip else Color.White.copy(alpha = 0.25f),
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.FastForward,
                                contentDescription = "Forward 10s",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                // Bottom HUD: Server Switcher Strip
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "AVAILABLE SERVERS",
                            color = Color(0xFFCCCCCC),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        )

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Audiotrack,
                                contentDescription = null,
                                tint = Color(0xFFAAAAAA),
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = audioTrack,
                                color = Color(0xFFAAAAAA),
                                fontSize = 10.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Horizontal quick server switcher chips
                    if (channel != null && channel.servers.isNotEmpty()) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(channel.servers, key = { it.id }) { server ->
                                val isSelected = server.id == currentServer?.id
                                var isServerFocused by remember { mutableStateOf(false) }
                                val serverInteraction = remember { MutableInteractionSource() }
                                val isServerHovered by serverInteraction.collectIsHoveredAsState()
                                val serverActive = isServerFocused || isServerHovered
                                Surface(
                                    color = if (isSelected || serverActive) BeinPurplePrimary else BeinPurpleDark.copy(alpha = 0.85f),
                                    shape = RoundedCornerShape(16.dp),
                                    border = androidx.compose.foundation.BorderStroke(
                                        if (serverActive) 2.5.dp else 1.dp,
                                        if (serverActive) BeinAmberVip else if (isSelected) Color.White.copy(alpha = 0.8f) else BeinBorder
                                    ),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(16.dp))
                                        .onFocusChanged {
                                            isServerFocused = it.isFocused
                                            if (it.isFocused) interactionTick++
                                        }
                                        .hoverable(serverInteraction)
                                        .clickable(interactionSource = serverInteraction, indication = androidx.compose.foundation.LocalIndication.current) {
                                            interactionTick++
                                            onSelectServer(server)
                                        }
                                        .testTag("server_chip_${server.id}")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (isSelected) Color.White else Color(server.status.colorHex)
                                                )
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        val displayServerName = server.name.substringBefore("(").trim().replace("Server ", "S")
                                        Text(
                                            text = displayServerName,
                                            color = Color.White,
                                            fontSize = 11.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "${server.latencyMs}ms",
                                            color = if (isSelected) Color.White.copy(alpha = 0.9f) else Color(0xFF94A3B8),
                                            fontSize = 9.sp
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
}

@Composable
fun BeinMiniPlayerBar(
    channel: Channel?,
    currentServer: ServerSource?,
    isPlaying: Boolean,
    streamQuality: StreamQuality = StreamQuality.AUTO,
    autoAdaptedQuality: StreamQuality = StreamQuality.FHD_1080P,
    onTogglePlay: (Boolean) -> Unit,
    onExpand: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = BeinSurfaceCard,
        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, BeinBorder),
        shadowElevation = 8.dp,
        modifier = modifier
            .fillMaxWidth()
            .clickable { onExpand() }
            .testTag("bein_mini_player_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                // Logo
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(BeinPurpleDark),
                    contentAlignment = Alignment.Center
                ) {
                    if (channel?.streamIcon?.isNotBlank() == true) {
                        AsyncImage(
                            model = channel.streamIcon,
                            contentDescription = channel.name,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(32.dp)
                        )
                    } else {
                        Text("📺", fontSize = 18.sp)
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            color = BeinCrimson,
                            shape = RoundedCornerShape(3.dp),
                            modifier = Modifier.padding(end = 5.dp)
                        ) {
                            Text(
                                text = "LIVE",
                                color = Color.White,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                        Text(
                            text = channel?.name ?: "No Channel",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    val qualityText = if (streamQuality == StreamQuality.AUTO) "AUTO (${autoAdaptedQuality.badge})" else streamQuality.badge
                    val displayServer = currentServer?.name?.substringBefore("(")?.trim() ?: "Server"
                    Text(
                        text = "$displayServer • $qualityText • ${currentServer?.latencyMs ?: 32}ms",
                        color = BeinEmeraldLive,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                var isMiniPlayFocused by remember { mutableStateOf(false) }
                IconButton(
                    onClick = { onTogglePlay(!isPlaying) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .onFocusChanged { isMiniPlayFocused = it.isFocused }
                        .testTag("mini_player_play_pause")
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(if (isMiniPlayFocused) BeinPurplePrimary else Color.Transparent)
                            .border(
                                width = if (isMiniPlayFocused) 2.dp else 0.dp,
                                color = if (isMiniPlayFocused) BeinAmberVip else Color.Transparent,
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                var isMiniExpandFocused by remember { mutableStateOf(false) }
                IconButton(
                    onClick = onExpand,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .onFocusChanged { isMiniExpandFocused = it.isFocused }
                        .testTag("mini_player_expand")
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(if (isMiniExpandFocused) BeinPurplePrimary else Color.Transparent)
                            .border(
                                width = if (isMiniExpandFocused) 2.dp else 0.dp,
                                color = if (isMiniExpandFocused) BeinAmberVip else Color.Transparent,
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowUp,
                            contentDescription = "Expand Player",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                var isMiniCloseFocused by remember { mutableStateOf(false) }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .onFocusChanged { isMiniCloseFocused = it.isFocused }
                        .testTag("mini_player_close")
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(if (isMiniCloseFocused) BeinPurplePrimary else Color.Transparent)
                            .border(
                                width = if (isMiniCloseFocused) 2.dp else 0.dp,
                                color = if (isMiniCloseFocused) BeinAmberVip else Color.Transparent,
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = if (isMiniCloseFocused) Color.White else Color(0xFFAAAAAA),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StreamQualityDialog(
    selectedQuality: StreamQuality,
    autoAdaptedQuality: StreamQuality,
    networkSpeedInfo: NetworkSpeedInfo,
    onSelectQuality: (StreamQuality) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = BeinSurfaceCard),
            border = androidx.compose.foundation.BorderStroke(1.dp, BeinBorder),
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
                .testTag("stream_quality_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(BeinPurpleDark),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = null,
                                tint = BeinAmberVip,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Stream Quality",
                                color = TextPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Auto adaptive or internet speed lock",
                                color = TextSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }

                    var isCloseFocused by remember { mutableStateOf(false) }
                    val closeInteraction = remember { MutableInteractionSource() }
                    val isCloseHovered by closeInteraction.collectIsHoveredAsState()
                    val closeActive = isCloseFocused || isCloseHovered
                    IconButton(
                        onClick = onDismiss,
                        interactionSource = closeInteraction,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .onFocusChanged { isCloseFocused = it.isFocused }
                            .hoverable(closeInteraction)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(if (closeActive) BeinPurplePrimary else Color.Transparent)
                                .border(
                                    if (closeActive) 1.5.dp else 0.dp,
                                    if (closeActive) BeinAmberVip else Color.Transparent,
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close",
                                tint = if (closeActive) Color.White else TextMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Real-time Internet Strength Card
                Surface(
                    color = BeinPurpleDark.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(14.dp),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        Color(networkSpeedInfo.tier.colorHex).copy(alpha = 0.6f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(networkSpeedInfo.tier.emoji, fontSize = 16.sp)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Internet Strength",
                                    color = TextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Surface(
                                color = Color(networkSpeedInfo.tier.colorHex).copy(alpha = 0.2f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = networkSpeedInfo.tier.label,
                                    color = Color(networkSpeedInfo.tier.colorHex),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${networkSpeedInfo.connectionType} • ~${String.format(java.util.Locale.US, "%.1f", networkSpeedInfo.estimatedSpeedMbps)} Mbps",
                                color = TextSecondary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Ping: ${networkSpeedInfo.latencyMs}ms",
                                color = BeinEmeraldLive,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = if (selectedQuality == StreamQuality.AUTO) {
                                "⚡ Auto adaptive dynamically tuned stream to ${autoAdaptedQuality.resolutionLabel} based on current internet speed."
                            } else {
                                "Manual quality selected (${selectedQuality.badge})."
                            },
                            color = if (selectedQuality == StreamQuality.AUTO) BeinEmeraldLive else BeinAmberVip,
                            fontSize = 10.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "SELECT QUALITY RESOLUTION",
                    color = TextMuted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )

                Spacer(modifier = Modifier.height(6.dp))

                // Options list
                StreamQuality.values().forEach { quality ->
                    val isSelected = quality == selectedQuality
                    var isOptionFocused by remember { mutableStateOf(false) }
                    val optionInteraction = remember { MutableInteractionSource() }
                    val isOptionHovered by optionInteraction.collectIsHoveredAsState()
                    val optionActive = isOptionFocused || isOptionHovered
                    Surface(
                        color = if (isSelected || optionActive) BeinPurpleDark else Color.Transparent,
                        shape = RoundedCornerShape(12.dp),
                        border = androidx.compose.foundation.BorderStroke(
                            if (optionActive) 2.dp else 1.dp,
                            if (optionActive) BeinAmberVip else if (isSelected) BeinPurplePrimary else Color.Transparent
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .onFocusChanged { isOptionFocused = it.isFocused }
                            .hoverable(optionInteraction)
                            .clickable(interactionSource = optionInteraction, indication = androidx.compose.foundation.LocalIndication.current) {
                                onSelectQuality(quality)
                                onDismiss()
                            }
                            .padding(vertical = 2.dp)
                            .testTag("quality_option_${quality.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                RadioButton(
                                    selected = isSelected,
                                    onClick = {
                                        onSelectQuality(quality)
                                        onDismiss()
                                    },
                                    colors = RadioButtonDefaults.colors(
                                        selectedColor = BeinPurplePrimary,
                                        unselectedColor = TextMuted
                                    ),
                                    modifier = Modifier.size(20.dp)
                                )

                                Spacer(modifier = Modifier.width(10.dp))

                                Column {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = quality.label,
                                            color = TextPrimary,
                                            fontSize = 13.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        )
                                        if (quality == StreamQuality.AUTO) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Surface(
                                                color = BeinEmeraldLive.copy(alpha = 0.2f),
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text(
                                                    text = "RECOMMENDED",
                                                    color = BeinEmeraldLive,
                                                    fontSize = 8.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = quality.description,
                                        color = TextSecondary,
                                        fontSize = 10.5.sp
                                    )
                                }
                            }

                            Surface(
                                color = if (isSelected) BeinPurplePrimary.copy(alpha = 0.3f) else BeinBorder,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = if (quality == StreamQuality.AUTO) "Adaptive" else quality.resolutionLabel.substringBefore(" "),
                                    color = if (isSelected) Color.White else TextSecondary,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
