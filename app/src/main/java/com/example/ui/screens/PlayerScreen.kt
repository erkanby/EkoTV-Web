package com.example.ui.screens

import android.content.Context
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.net.TrafficStats
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.SystemClock
import android.view.KeyEvent
import android.view.ViewGroup
import android.view.WindowManager
import android.view.inputmethod.InputMethodManager
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.TrackSelectionParameters
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import androidx.media3.exoplayer.DefaultLivePlaybackSpeedControl
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.exoplayer.upstream.DefaultBandwidthMeter
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.auth.findActivity
import com.example.data.ActiveCatchUpPlayback
import com.example.data.ChannelItem
import com.example.data.EpgProgram
import com.example.data.StreamContentType
import com.example.data.UiState
import com.example.ui.state.PlayerLiveCategory
import com.example.ui.components.FormatUtils
import com.example.ui.components.rememberIsTelevision
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val LIVE_TIMESHIFT_WINDOW_MS = 2L * 60L * 60L * 1000L

@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(
    channel: ChannelItem,
    autoResume: Boolean,
    seekStepSeconds: Long,
    onSaveProgress: (channel: ChannelItem, positionMs: Long, durationMs: Long, detectedVod: Boolean, onSaved: (Boolean) -> Unit) -> Unit,
    onToggleFavorite: (ChannelItem) -> Unit,
    onPreviousChannel: () -> Unit,
    onNextChannel: () -> Unit,
    onPlaybackEnded: () -> Unit = {},
    onClose: () -> Unit,
    isMinimized: Boolean = false,
    canMinimizeOnBack: Boolean = true,
    onMinimize: () -> Unit = onClose,
    onExpand: () -> Unit = {},
    modifier: Modifier = Modifier,
    epgState: UiState<List<EpgProgram>>? = null,
    activeCatchUp: ActiveCatchUpPlayback? = null,
    onPlayCatchUp: (EpgProgram) -> Unit = {},
    onReturnToLive: () -> Unit = {},
    onRefreshEpg: () -> Unit = {},
    supportsLiveTimeshift: Boolean = false,
    liveArchiveWindowMs: Long = LIVE_TIMESHIFT_WINDOW_MS,
    onSeekLiveTimeshift: (Long) -> Unit = {},
    categoryChannels: List<ChannelItem> = emptyList(),
    liveCategories: List<PlayerLiveCategory> = emptyList(),
    onLoadCategoryChannels: (String) -> List<ChannelItem> = { emptyList() },
    onSelectChannel: (ChannelItem) -> Unit = {},
    onDockedMiniPlayerChanged: ((@Composable (isCompactLandscape: Boolean) -> Unit)?) -> Unit = {},
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val audioManager = remember(context) { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val lifecycleOwner = LocalLifecycleOwner.current
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val isTv = rememberIsTelevision()
    val playerFocusRequester = remember { FocusRequester() }
    val playPauseFocusRequester = remember { FocusRequester() }
    val prevButtonFocusRequester = remember { FocusRequester() }
    val rewindButtonFocusRequester = remember { FocusRequester() }
    val forwardButtonFocusRequester = remember { FocusRequester() }
    val nextButtonFocusRequester = remember { FocusRequester() }
    val seekBarFocusRequester = remember { FocusRequester() }

    val isLiveChannel = channel.parsedType == StreamContentType.LIVE
    val showLiveChannelDrawer = isLiveChannel && (categoryChannels.isNotEmpty() || liveCategories.isNotEmpty())
    var isFullscreenRequested by rememberSaveable { mutableStateOf(false) }
    var showEpgDrawer by remember { mutableStateOf(false) }
    var showChannelDrawer by remember { mutableStateOf(false) }
    var showTimeJumpDialog by remember { mutableStateOf(false) }
    var useCatchUpFallbackUrl by remember(activeCatchUp) { mutableStateOf(false) }
    val keyboardController = LocalSoftwareKeyboardController.current
    val hostView = LocalView.current

    // Never allow a stray soft keyboard from Search/other tabs to appear over the player or its drawers
    LaunchedEffect(isMinimized, showChannelDrawer, showEpgDrawer, showTimeJumpDialog, channel.id) {
        if (!isMinimized) {
            keyboardController?.hide()
            val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            imm?.hideSoftInputFromWindow(hostView.windowToken, 0)
        }
    }

    // Portrait mobile Live TV shows docked 16:9 video on top + unified EPG list underneath
    val showDockedEpgLayout = isLiveChannel && !isTv && !isLandscape && !isFullscreenRequested

    val activePlaybackUrl = activeCatchUp?.let {
        if (useCatchUpFallbackUrl) it.fallbackUrl else it.primaryUrl
    } ?: channel.streamUrl

    var useAlternateLiveUrl by remember(channel.id, activePlaybackUrl) { mutableStateOf(false) }
    var reconnectAttempt by remember(channel.id, activePlaybackUrl) { mutableIntStateOf(0) }
    val reconnectScope = rememberCoroutineScope()
    val reconnectController = remember {
        object {
            var job: Job? = null
            var isWaitingReconnect: Boolean = false
            var pausedByLifecycle: Boolean = false
        }
    }

    val effectivePlaybackUrl = if (isLiveChannel && activeCatchUp == null && useAlternateLiveUrl) {
        alternateLiveStreamUrl(activePlaybackUrl) ?: activePlaybackUrl
    } else {
        activePlaybackUrl
    }

    val currentChannel by rememberUpdatedState(channel)
    val currentEpgState by rememberUpdatedState(epgState)
    val currentActiveCatchUp by rememberUpdatedState(activeCatchUp)
    val currentActivePlaybackUrl by rememberUpdatedState(activePlaybackUrl)
    val currentEffectivePlaybackUrl by rememberUpdatedState(effectivePlaybackUrl)
    val currentUseAlternateLiveUrl by rememberUpdatedState(useAlternateLiveUrl)
    val currentUseCatchUpFallback by rememberUpdatedState(useCatchUpFallbackUrl)
    val currentSaveCallback by rememberUpdatedState(onSaveProgress)
    val currentOnPlaybackEnded by rememberUpdatedState(onPlaybackEnded)

    var showControls by remember { mutableStateOf(false) }
    var interactionTick by remember { mutableIntStateOf(0) }
    var controlsLocked by remember { mutableStateOf(false) }
    var showLockedPill by remember { mutableStateOf(false) }
    var showTrackDialog by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(false) }
    var isBuffering by remember { mutableStateOf(true) }
    var videoAspectRatio by remember { mutableFloatStateOf(16f / 9f) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var bufferedPositionMs by remember(channel.id, activePlaybackUrl) { mutableLongStateOf(0L) }
    var bufferedAheadMs by remember(channel.id, activePlaybackUrl) { mutableLongStateOf(0L) }
    var isSeekableVod by remember { mutableStateOf(channel.parsedType == StreamContentType.VOD || activeCatchUp != null) }
    var errorText by remember { mutableStateOf<String?>(null) }
    var isDraggingSlider by remember { mutableStateOf(false) }
    var sliderPreviewMs by remember { mutableLongStateOf(0L) }
    var liveWindowNowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var isDraggingLiveTimeline by remember { mutableStateOf(false) }
    var liveTimelinePreviewMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var hasNativeLiveDvr by remember { mutableStateOf(false) }
    var nativeLiveDvrDurationMs by remember { mutableLongStateOf(0L) }
    var nativeLiveDvrPositionMs by remember { mutableLongStateOf(0L) }
    var appliedTimeshiftOffsetForUrl by remember { mutableStateOf("") }
    var resizeModeIndex by remember { mutableIntStateOf(0) }
    var speedIndex by remember { mutableIntStateOf(0) }
    var statusBannerText by remember { mutableStateOf<String?>(null) }
    var resumedOnceForId by remember { mutableStateOf("") }
    var endedHandledForUrl by remember { mutableStateOf("") }
    var networkSpeedText by remember { mutableStateOf("0 KB/s") }
    var videoQualityText by remember { mutableStateOf("") }

    val canTimeshiftLive = isLiveChannel && (supportsLiveTimeshift || hasNativeLiveDvr)
    val isLiveTimelineMode = isLiveChannel && (activeCatchUp == null || activeCatchUp.isLiveTimeshift)
    val effectiveLiveWindowMs = when {
        supportsLiveTimeshift -> liveArchiveWindowMs.coerceAtLeast(LIVE_TIMESHIFT_WINDOW_MS)
        hasNativeLiveDvr && nativeLiveDvrDurationMs > 0L -> nativeLiveDvrDurationMs
        else -> LIVE_TIMESHIFT_WINDOW_MS
    }
    val effectiveVodDurationMs = when {
        durationMs > 0L -> durationMs
        activeCatchUp != null && !activeCatchUp.isLiveTimeshift -> {
            (activeCatchUp.program.stopTimestampMs - activeCatchUp.program.startTimestampMs)
                .coerceAtLeast(60_000L)
        }
        else -> 0L
    }
    val canSeekTransport = isSeekableVod || canTimeshiftLive
    val hasFocusableSeekBar = (isLiveTimelineMode && canTimeshiftLive) ||
        (!isLiveTimelineMode && isSeekableVod && effectiveVodDurationMs > 0L)

    val currentLiveWallMs = remember(
        activeCatchUp,
        positionMs,
        liveWindowNowMs,
        effectiveLiveWindowMs,
        hasNativeLiveDvr,
        nativeLiveDvrDurationMs,
        nativeLiveDvrPositionMs,
    ) {
        val windowStart = liveWindowNowMs - effectiveLiveWindowMs
        when {
            activeCatchUp?.isLiveTimeshift == true && activeCatchUp.timeshiftStartEpochMs > 0L -> {
                (activeCatchUp.timeshiftStartEpochMs + positionMs).coerceIn(windowStart, liveWindowNowMs)
            }
            activeCatchUp != null && activeCatchUp.program.startTimestampMs > 0L -> {
                (activeCatchUp.program.startTimestampMs + positionMs).coerceIn(windowStart, liveWindowNowMs)
            }
            activeCatchUp == null && hasNativeLiveDvr && nativeLiveDvrDurationMs > 0L -> {
                val behind = (nativeLiveDvrDurationMs - nativeLiveDvrPositionMs).coerceAtLeast(0L)
                (liveWindowNowMs - behind).coerceIn(windowStart, liveWindowNowMs)
            }
            else -> liveWindowNowMs
        }
    }

    // Brightness & Volume vertical swipe gesture HUD state
    var adjustHudVisible by remember { mutableStateOf(false) }
    var adjustIsBrightness by remember { mutableStateOf(true) }
    var adjustFraction by remember { mutableFloatStateOf(0.5f) }

    // Double-tap seek feedback badge
    var seekFlashForward by remember { mutableStateOf<Boolean?>(null) }

    var audioTracks by remember { mutableStateOf<List<SelectableTrack>>(emptyList()) }
    var subtitleTracks by remember { mutableStateOf<List<SelectableTrack>>(emptyList()) }
    var subtitlesDisabled by remember { mutableStateOf(true) }
    var audioOverrideActive by remember { mutableStateOf(false) }

    val speedOptions = remember { listOf(1f, 1.25f, 1.5f, 2f) }
    val currentSpeed = speedOptions[speedIndex]

    val aspectPresets = remember {
        listOf(
            AspectPreset("Sığdır", AspectRatioFrameLayout.RESIZE_MODE_FIT, null),
            AspectPreset("Doldur", AspectRatioFrameLayout.RESIZE_MODE_ZOOM, null),
            AspectPreset("Uzat", AspectRatioFrameLayout.RESIZE_MODE_FILL, null),
            AspectPreset("16:9", AspectRatioFrameLayout.RESIZE_MODE_FILL, 16f / 9f),
            AspectPreset("4:3", AspectRatioFrameLayout.RESIZE_MODE_FILL, 4f / 3f),
        )
    }
    val currentAspect = aspectPresets[resizeModeIndex]

    LaunchedEffect(channel.id) {
        showControls = false
    }

    LaunchedEffect(isMinimized) {
        showControls = false
        if (isMinimized) {
            showEpgDrawer = false
            showChannelDrawer = false
            showTrackDialog = false
            showTimeJumpDialog = false
            controlsLocked = false
            showLockedPill = false
            adjustHudVisible = false
        }
    }

    LaunchedEffect(showDockedEpgLayout) {
        if (showDockedEpgLayout) {
            showEpgDrawer = false
            controlsLocked = false
            showLockedPill = false
        }
    }

    LaunchedEffect(isMinimized, showDockedEpgLayout, activity) {
        val window = activity?.window ?: return@LaunchedEffect
        val insetsController = WindowCompat.getInsetsController(window, window.decorView)
        insetsController.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (isMinimized) {
            insetsController.show(WindowInsetsCompat.Type.systemBars())
            val attrs = window.attributes
            attrs.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
            window.attributes = attrs
            activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        } else if (showDockedEpgLayout) {
            insetsController.show(WindowInsetsCompat.Type.systemBars())
        } else {
            insetsController.hide(WindowInsetsCompat.Type.systemBars())
        }
    }

    LaunchedEffect(isMinimized, isPlaying, activity) {
        val window = activity?.window ?: return@LaunchedEffect
        if (!isMinimized || isPlaying) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    val trackSelector = remember(context, audioManager) {
        val wirelessAudio = isWirelessAudioOutputActive(audioManager)
        DefaultTrackSelector(context).apply {
            setParameters(
                buildUponParameters()
                    .setTunnelingEnabled(false)
                    .setAudioOffloadPreferences(
                        TrackSelectionParameters.AudioOffloadPreferences.Builder()
                            .setAudioOffloadMode(
                                TrackSelectionParameters.AudioOffloadPreferences.AUDIO_OFFLOAD_MODE_DISABLED
                            )
                            .build()
                    )
                    .apply {
                        if (wirelessAudio) {
                            setMaxAudioChannelCount(2)
                        }
                    }
                    .setPreferredAudioLanguages("tr", "tur")
                    .setPreferredTextLanguages("tr", "tur")
                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
            )
        }
    }

    val bandwidthMeter = remember(context) {
        DefaultBandwidthMeter.Builder(context).build()
    }

    val exoPlayer = remember(context, trackSelector, bandwidthMeter, isTv) {
        // Safe passthrough for 1ch/2ch/non-PCM16, constant-power downmix for 3..8ch (5.1/7.1) -> 2ch stereo PCM.
        val stereoDownmixProcessor = SafeStereoDownmixAudioProcessor()

        val renderersFactory = object : DefaultRenderersFactory(context) {
            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean,
            ): AudioSink {
                return DefaultAudioSink.Builder(context)
                    .setAudioProcessors(arrayOf(stereoDownmixProcessor))
                    .setEnableFloatOutput(false)
                    .setEnableAudioTrackPlaybackParams(false)
                    .build()
            }
        }
            // Prefer Jellyfin FFmpeg software audio decoder so AC3/E-AC3/DTS/AAC/MP2 decode
            // cleanly to 16-bit PCM before AudioSink, bypassing TV vendor codec Bluetooth bugs.
            .setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER)
            .setEnableDecoderFallback(true)

        val loadControl = if (isTv) {
            // TV-only deep pause-buffering: keep downloading ahead while paused (bounded safely in RAM)
            // so the seek bar visibly fills ahead and playback resumes without stalling.
            val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? android.app.ActivityManager
            val memMb = (activityManager?.memoryClass ?: 192).coerceAtLeast(128)
            val targetBufferBytes = when {
                memMb >= 384 -> 96 * 1024 * 1024
                memMb >= 256 -> 72 * 1024 * 1024
                else -> 48 * 1024 * 1024
            }
            DefaultLoadControl.Builder()
                .setBufferDurationsMs(
                    240_000,
                    300_000,
                    2_000,
                    4_000,
                )
                .setTargetBufferBytes(targetBufferBytes)
                .setBackBuffer(30_000, true)
                .setPrioritizeTimeOverSizeThresholds(false)
                .build()
        } else {
            DefaultLoadControl.Builder()
                .setBufferDurationsMs(
                    15_000,
                    60_000,
                    2_000,
                    4_000,
                )
                .setBackBuffer(10_000, true)
                .setPrioritizeTimeOverSizeThresholds(true)
                .build()
        }

        // Lock live playback speed to 1.0x so ExoPlayer does not warp audio speed at t=2-3s
        // against Bluetooth A2DP latency, which frequently stalls TV Bluetooth audio sinks.
        val liveSpeedControl = DefaultLivePlaybackSpeedControl.Builder()
            .setFallbackMinPlaybackSpeed(1f)
            .setFallbackMaxPlaybackSpeed(1f)
            .build()

        val httpFactory = OkHttpStreamDataSourceFactory(
            transferListener = bandwidthMeter,
        )
        val mediaSourceFactory = DefaultMediaSourceFactory(httpFactory)
            .setLoadErrorHandlingPolicy(ResilientIptvLoadErrorHandlingPolicy(maxRetryCount = 12))

        // AUDIO_CONTENT_TYPE_MUSIC + SPATIALIZATION_BEHAVIOR_NEVER bypasses Android TV Dolby MS12
        // cinema post-processing & Spatializer hijacks that mute Bluetooth headphones after 2-3s.
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .setSpatializationBehavior(C.SPATIALIZATION_BEHAVIOR_NEVER)
            .build()

        ExoPlayer.Builder(context, renderersFactory)
            .setTrackSelector(trackSelector)
            .setLoadControl(loadControl)
            .setLivePlaybackSpeedControl(liveSpeedControl)
            .setBandwidthMeter(bandwidthMeter)
            .setMediaSourceFactory(mediaSourceFactory)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(!isTv)
            .build()
            .apply {
                volume = 1f
                playWhenReady = true
            }
    }

    // Dynamically enforce 2-channel stereo preference on Bluetooth/wireless route changes
    DisposableEffect(audioManager, trackSelector) {
        fun syncWirelessAudioState() {
            val wireless = isWirelessAudioOutputActive(audioManager)
            trackSelector.setParameters(
                trackSelector.buildUponParameters()
                    .setMaxAudioChannelCount(if (wireless) 2 else Int.MAX_VALUE)
            )
        }
        syncWirelessAudioState()
        val callback = object : AudioDeviceCallback() {
            override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
                syncWirelessAudioState()
            }
            override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
                syncWirelessAudioState()
            }
        }
        audioManager.registerAudioDeviceCallback(callback, Handler(Looper.getMainLooper()))
        onDispose {
            audioManager.unregisterAudioDeviceCallback(callback)
        }
    }

    fun refreshTracksList(tracks: Tracks) {
        val nextAudio = mutableListOf<SelectableTrack>()
        val nextText = mutableListOf<SelectableTrack>()
        var audioIdx = 1
        var textIdx = 1

        for (group in tracks.groups) {
            when (group.type) {
                C.TRACK_TYPE_AUDIO -> {
                    for (i in 0 until group.length) {
                        val format = group.getTrackFormat(i)
                        val title = formatTrackLabel(format, fallback = "Ses $audioIdx")
                        val meta = formatAudioMeta(format)
                        nextAudio.add(
                            SelectableTrack(
                                group = group.mediaTrackGroup,
                                trackIndex = i,
                                label = title,
                                meta = meta,
                                isSelected = group.isTrackSelected(i),
                            )
                        )
                        audioIdx++
                    }
                }
                C.TRACK_TYPE_TEXT -> {
                    for (i in 0 until group.length) {
                        val format = group.getTrackFormat(i)
                        val title = formatTrackLabel(format, fallback = "Altyazı $textIdx")
                        val meta = format.label.orEmpty().takeIf { it.isNotBlank() && it != title }.orEmpty()
                        nextText.add(
                            SelectableTrack(
                                group = group.mediaTrackGroup,
                                trackIndex = i,
                                label = title,
                                meta = meta,
                                isSelected = group.isTrackSelected(i),
                            )
                        )
                        textIdx++
                    }
                }
                else -> Unit
            }
        }

        audioTracks = nextAudio
        subtitleTracks = nextText
        val params = trackSelector.parameters
        subtitlesDisabled = params.disabledTrackTypes.contains(C.TRACK_TYPE_TEXT)
        audioOverrideActive = params.overrides.values.any { it.type == C.TRACK_TYPE_AUDIO }
    }

    fun refreshVideoQuality(tracks: Tracks? = null) {
        val activeFormat = exoPlayer.videoFormat
        var w = activeFormat?.width ?: 0
        var h = activeFormat?.height ?: 0
        var fps = activeFormat?.frameRate ?: -1f

        val trackGroups = (tracks ?: exoPlayer.currentTracks).groups
        for (group in trackGroups) {
            if (group.type == C.TRACK_TYPE_VIDEO) {
                for (i in 0 until group.length) {
                    if (group.isTrackSelected(i)) {
                        val f = group.getTrackFormat(i)
                        if (w <= 0 && f.width > 0) w = f.width
                        if (h <= 0 && f.height > 0) h = f.height
                        if (fps <= 1f && f.frameRate > 1f) fps = f.frameRate
                    }
                }
            }
        }

        val size = exoPlayer.videoSize
        if (w <= 0 && size.width > 0) w = size.width
        if (h <= 0 && size.height > 0) h = size.height

        val qualityLabel = when {
            h >= 2100 || w >= 3800 -> "4K"
            h >= 1400 || w >= 2500 -> "2K"
            h >= 1000 || w >= 1800 -> "1080p"
            h >= 700 || w >= 1200 -> "720p"
            h >= 520 -> "576p"
            h >= 440 -> "480p"
            h > 0 -> "${h}p"
            else -> ""
        }
        val fpsLabel = if (fps > 1f && fps < 240f) {
            "${kotlin.math.round(fps).toInt()} FPS"
        } else ""

        videoQualityText = when {
            qualityLabel.isNotEmpty() && fpsLabel.isNotEmpty() -> "$qualityLabel • $fpsLabel"
            qualityLabel.isNotEmpty() -> qualityLabel
            fpsLabel.isNotEmpty() -> fpsLabel
            else -> ""
        }
    }

    fun selectAutoAudio() {
        trackSelector.setParameters(
            trackSelector.buildUponParameters()
                .clearOverridesOfType(C.TRACK_TYPE_AUDIO)
                .setPreferredAudioLanguages("tr", "tur")
        )
        audioOverrideActive = false
        statusBannerText = "Ses: Otomatik"
    }

    fun selectAudioTrack(track: SelectableTrack) {
        trackSelector.setParameters(
            trackSelector.buildUponParameters()
                .clearOverridesOfType(C.TRACK_TYPE_AUDIO)
                .setOverrideForType(TrackSelectionOverride(track.group, track.trackIndex))
        )
        audioOverrideActive = true
        statusBannerText = "Ses: ${track.label}"
    }

    fun disableSubtitles() {
        trackSelector.setParameters(
            trackSelector.buildUponParameters()
                .clearOverridesOfType(C.TRACK_TYPE_TEXT)
                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
        )
        subtitlesDisabled = true
        statusBannerText = "Altyazı: Kapalı"
    }

    fun selectSubtitleTrack(track: SelectableTrack) {
        trackSelector.setParameters(
            trackSelector.buildUponParameters()
                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                .clearOverridesOfType(C.TRACK_TYPE_TEXT)
                .setOverrideForType(TrackSelectionOverride(track.group, track.trackIndex))
        )
        subtitlesDisabled = false
        statusBannerText = "Altyazı: ${track.label}"
    }

    fun cycleAspectRatio() {
        resizeModeIndex = (resizeModeIndex + 1) % aspectPresets.size
        statusBannerText = "Ekran: ${aspectPresets[resizeModeIndex].label}"
    }

    fun cyclePlaybackSpeed() {
        speedIndex = (speedIndex + 1) % speedOptions.size
        val nextSpeed = speedOptions[speedIndex]
        exoPlayer.setPlaybackSpeed(nextSpeed)
        statusBannerText = "Oynatma Hızı: ${formatPlaybackSpeed(nextSpeed)}"
    }

    fun triggerSave(onDone: (Boolean) -> Unit = {}) {
        // Live TV channels (including catch-up playback on them) are never saved as VOD movies
        val isVodChannel = currentChannel.parsedType == StreamContentType.VOD
        val dur = if (isVodChannel) {
            exoPlayer.duration.takeIf { it != C.TIME_UNSET && it > 0L } ?: durationMs
        } else 0L
        val pos = if (isVodChannel) exoPlayer.currentPosition.coerceAtLeast(0L) else 0L
        currentSaveCallback(currentChannel, pos, dur, isVodChannel) { ok ->
            onDone(ok)
        }
    }

    fun openFreshStream(targetUrl: String, vodResumeMs: Long = 0L) {
        val isCatchUp = currentActiveCatchUp != null
        val isVod = currentChannel.parsedType == StreamContentType.VOD && !isCatchUp
        exoPlayer.stop()
        exoPlayer.clearMediaItems()
        exoPlayer.setMediaItem(MediaItem.fromUri(targetUrl))
        if (isVod && vodResumeMs > 3_000L) {
            exoPlayer.seekTo(vodResumeMs)
        } else if (isCatchUp) {
            exoPlayer.seekTo(0L)
        }
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true
    }

    fun cancelPendingReconnect() {
        reconnectController.job?.cancel()
        reconnectController.job = null
        reconnectController.isWaitingReconnect = false
    }

    fun scheduleStreamReconnect(immediate: Boolean = false) {
        if (!lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            return
        }
        val expectedChannelId = currentChannel.id
        val expectedBaseUrl = currentActivePlaybackUrl
        val isLivePure = currentChannel.parsedType == StreamContentType.LIVE && currentActiveCatchUp == null

        cancelPendingReconnect()

        if (isLivePure) {
            val nextAttempt = if (immediate) 1 else (reconnectAttempt + 1)
            reconnectAttempt = nextAttempt
            val delayMs = if (immediate) 250L else computeLiveReconnectDelayMs(nextAttempt)

            // Every 3rd consecutive failure, alternate between .ts and .m3u8 when supported
            val altUrl = alternateLiveStreamUrl(expectedBaseUrl)
            val nextUseAlt = if (altUrl != null && nextAttempt >= 3 && nextAttempt % 3 == 0) {
                !currentUseAlternateLiveUrl
            } else {
                currentUseAlternateLiveUrl
            }
            useAlternateLiveUrl = nextUseAlt
            val targetUrl = if (nextUseAlt && altUrl != null) altUrl else expectedBaseUrl

            isBuffering = true
            if (nextAttempt >= 9) {
                errorText = "Yayın sunucusuna şu an ulaşılamıyor. Arka planda yeniden bağlanılıyor…"
            } else {
                errorText = null
            }

            reconnectController.isWaitingReconnect = true
            reconnectController.job = reconnectScope.launch {
                delay(delayMs)
                reconnectController.isWaitingReconnect = false
                if (currentChannel.id == expectedChannelId && currentActivePlaybackUrl == expectedBaseUrl) {
                    openFreshStream(targetUrl)
                }
            }
        } else {
            val nextAttempt = reconnectAttempt + 1
            reconnectAttempt = nextAttempt
            val delayMs = when (nextAttempt) {
                1 -> 600L
                2 -> 1_200L
                3 -> 2_000L
                else -> 3_000L
            }
            val resumePos = exoPlayer.currentPosition.coerceAtLeast(positionMs).coerceAtLeast(0L)
            isBuffering = true
            errorText = null
            reconnectController.isWaitingReconnect = true
            reconnectController.job = reconnectScope.launch {
                delay(delayMs)
                reconnectController.isWaitingReconnect = false
                if (currentChannel.id == expectedChannelId && currentActivePlaybackUrl == expectedBaseUrl) {
                    openFreshStream(expectedBaseUrl, vodResumeMs = resumePos)
                }
            }
        }
    }

    // Prepare media item when channel or active catch-up URL changes
    LaunchedEffect(channel.id, activePlaybackUrl) {
        cancelPendingReconnect()
        useAlternateLiveUrl = false
        reconnectAttempt = 0
        errorText = null
        isBuffering = true
        positionMs = 0L
        durationMs = 0L
        hasNativeLiveDvr = false
        nativeLiveDvrDurationMs = 0L
        nativeLiveDvrPositionMs = 0L
        appliedTimeshiftOffsetForUrl = ""
        endedHandledForUrl = ""
        audioTracks = emptyList()
        subtitleTracks = emptyList()
        audioOverrideActive = false
        subtitlesDisabled = true
        trackSelector.setParameters(
            trackSelector.buildUponParameters()
                .clearOverridesOfType(C.TRACK_TYPE_TEXT)
                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
        )
        videoQualityText = ""
        val isCatchUp = activeCatchUp != null
        val isSeekable = channel.parsedType == StreamContentType.VOD || isCatchUp
        isSeekableVod = isSeekable
        if (!isSeekable) {
            speedIndex = 0
            exoPlayer.setPlaybackSpeed(1f)
        }
        resumedOnceForId = channel.id
        val initialResumeMs = if (channel.parsedType == StreamContentType.VOD && !isCatchUp && autoResume && channel.positionMs > 3_000L) {
            channel.positionMs
        } else {
            0L
        }
        openFreshStream(activePlaybackUrl, vodResumeMs = initialResumeMs)
    }

    LaunchedEffect(statusBannerText) {
        if (statusBannerText != null) {
            delay(2_600L)
            statusBannerText = null
        }
    }

    LaunchedEffect(showLockedPill) {
        if (showLockedPill) {
            delay(3_000L)
            showLockedPill = false
        }
    }

    LaunchedEffect(seekFlashForward) {
        if (seekFlashForward != null) {
            delay(650L)
            seekFlashForward = null
        }
    }

    // Auto-hide controls while playing (resets whenever user taps any control)
    LaunchedEffect(
        showControls,
        interactionTick,
        isPlaying,
        errorText,
        showTrackDialog,
        showTimeJumpDialog,
        showEpgDrawer,
        showChannelDrawer,
        controlsLocked,
        isDraggingSlider,
        isDraggingLiveTimeline,
    ) {
        if (showControls &&
            isPlaying &&
            errorText == null &&
            !isDraggingSlider &&
            !isDraggingLiveTimeline &&
            !showTrackDialog &&
            !showTimeJumpDialog &&
            !showEpgDrawer &&
            !showChannelDrawer &&
            !controlsLocked
        ) {
            delay(4_500L)
            showControls = false
        }
    }

    val latestShowControls by rememberUpdatedState(showControls)
    val latestIsDraggingLiveTimeline by rememberUpdatedState(isDraggingLiveTimeline)
    val latestIsMinimized by rememberUpdatedState(isMinimized)

    // Poll real-time internet download speed every 1s ONLY when fullscreen controls are visible
    LaunchedEffect(bandwidthMeter) {
        val uid = Process.myUid()
        var lastBytes = TrafficStats.getUidRxBytes(uid)
        var lastTimeMs = System.currentTimeMillis()
        while (true) {
            delay(1_000L)
            if (latestIsMinimized || !latestShowControls) {
                lastBytes = TrafficStats.getUidRxBytes(uid)
                lastTimeMs = System.currentTimeMillis()
                continue
            }
            val nowMs = System.currentTimeMillis()
            val currentBytes = TrafficStats.getUidRxBytes(uid)
            val elapsedSec = ((nowMs - lastTimeMs).coerceAtLeast(1L)) / 1000.0
            val bytesPerSec = if (lastBytes != TrafficStats.UNSUPPORTED.toLong() &&
                currentBytes != TrafficStats.UNSUPPORTED.toLong() &&
                currentBytes >= lastBytes
            ) {
                ((currentBytes - lastBytes) / elapsedSec).toLong()
            } else {
                (bandwidthMeter.bitrateEstimate / 8L).coerceAtLeast(0L)
            }
            networkSpeedText = formatDownloadSpeed(bytesPerSec)
            lastBytes = currentBytes
            lastTimeMs = nowMs
        }
    }

    // Poll playback position, live wall clock & run half-open socket stall watchdog for Live TV
    LaunchedEffect(exoPlayer, channel.id, activePlaybackUrl) {
        var tickCount = 0
        var liveBufferingStallTicks = 0
        while (true) {
            val controlsActive = !latestIsMinimized && (latestShowControls || latestIsDraggingLiveTimeline)
            val cu = currentActiveCatchUp
            val isLivePure = currentChannel.parsedType == StreamContentType.LIVE && cu == null
            val isSeekable = currentChannel.parsedType == StreamContentType.VOD || cu != null

            // Dead-socket / silent-buffering watchdog for Live TV (recovers stalled TCP streams after 14s)
            if (isLivePure && exoPlayer.playWhenReady && !reconnectController.isWaitingReconnect) {
                val pbState = exoPlayer.playbackState
                if (pbState == Player.STATE_BUFFERING || (pbState == Player.STATE_IDLE && errorText == null)) {
                    liveBufferingStallTicks++
                    if (liveBufferingStallTicks >= 28) {
                        liveBufferingStallTicks = 0
                        scheduleStreamReconnect(immediate = true)
                    }
                } else if (pbState == Player.STATE_READY && exoPlayer.isPlaying) {
                    liveBufferingStallTicks = 0
                }
            } else {
                liveBufferingStallTicks = 0
            }

            if (controlsActive) {
                if (!latestIsDraggingLiveTimeline) {
                    liveWindowNowMs = System.currentTimeMillis()
                }
                refreshVideoQuality()
                val rawPos = exoPlayer.currentPosition.coerceAtLeast(0L)
                val rawBuf = exoPlayer.bufferedPosition.coerceAtLeast(rawPos)
                bufferedPositionMs = rawBuf
                bufferedAheadMs = (rawBuf - rawPos).coerceAtLeast(0L)
                if (!isDraggingSlider && isSeekable) {
                    positionMs = rawPos
                }
                if (isSeekable) {
                    val dur = exoPlayer.duration
                    if (dur != C.TIME_UNSET && dur > 0L) {
                        durationMs = dur
                    }
                    isSeekableVod = true
                    hasNativeLiveDvr = false
                    nativeLiveDvrDurationMs = 0L
                    nativeLiveDvrPositionMs = 0L
                } else {
                    isSeekableVod = false
                    durationMs = 0L
                    val seekable = exoPlayer.isCurrentMediaItemSeekable
                    val dur = exoPlayer.duration
                    val isXtreamLiveUrl = currentChannel.streamUrl.contains("/live/", ignoreCase = true)
                    // Only treat a live stream as native DVR when it is NOT an Xtream /live/ stream
                    // (whose catch-up support is authoritatively declared by tv_archive) and offers
                    // a real >= 10-minute rolling DVR window rather than a standard 60s HLS buffer.
                    if (currentChannel.parsedType == StreamContentType.LIVE &&
                        !isXtreamLiveUrl &&
                        seekable &&
                        dur != C.TIME_UNSET &&
                        dur >= 10L * 60_000L
                    ) {
                        hasNativeLiveDvr = true
                        nativeLiveDvrDurationMs = dur
                        nativeLiveDvrPositionMs = exoPlayer.currentPosition.coerceIn(0L, dur)
                    } else {
                        hasNativeLiveDvr = false
                        nativeLiveDvrDurationMs = 0L
                        nativeLiveDvrPositionMs = 0L
                    }
                }
            }
            tickCount++
            if (tickCount % 40 == 0 && exoPlayer.isPlaying && currentChannel.parsedType == StreamContentType.VOD) {
                triggerSave()
            }
            delay(500L)
        }
    }

    // ExoPlayer listener + ConnectivityManager auto-recovery + lifecycle & keep-screen-on management
    DisposableEffect(exoPlayer, lifecycleOwner) {
        var lastAudioRecoveryElapsedMs = 0L
        val mainHandler = Handler(Looper.getMainLooper())
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING || reconnectController.isWaitingReconnect
                if (playbackState == Player.STATE_READY) {
                    cancelPendingReconnect()
                    reconnectAttempt = 0
                    errorText = null
                    refreshTracksList(exoPlayer.currentTracks)
                    refreshVideoQuality(exoPlayer.currentTracks)
                    val cu = currentActiveCatchUp
                    val isCatchUp = cu != null
                    val isVodChannel = currentChannel.parsedType == StreamContentType.VOD
                    val isSeekable = isVodChannel || isCatchUp
                    isSeekableVod = isSeekable
                    if (isSeekable) {
                        val dur = exoPlayer.duration
                        if (dur != C.TIME_UNSET && dur > 0L) {
                            durationMs = dur
                            if (!isCatchUp && isVodChannel && autoResume && resumedOnceForId != currentChannel.id && currentChannel.positionMs > 3_000L) {
                                resumedOnceForId = currentChannel.id
                                exoPlayer.seekTo(currentChannel.positionMs.coerceAtMost((dur - 2_000L).coerceAtLeast(0L)))
                            }
                        }
                        if (cu != null &&
                            cu.isLiveTimeshift &&
                            cu.initialSeekOffsetMs > 0L &&
                            exoPlayer.isCurrentMediaItemSeekable &&
                            appliedTimeshiftOffsetForUrl != currentActivePlaybackUrl
                        ) {
                            appliedTimeshiftOffsetForUrl = currentActivePlaybackUrl
                            val safeSeek = if (dur != C.TIME_UNSET && dur > 0L) {
                                cu.initialSeekOffsetMs.coerceAtMost((dur - 1_000L).coerceAtLeast(0L))
                            } else {
                                cu.initialSeekOffsetMs
                            }
                            exoPlayer.seekTo(safeSeek)
                            positionMs = safeSeek
                        }
                    }
                    triggerSave()
                } else if (playbackState == Player.STATE_ENDED) {
                    // Live TV streams never naturally end — EOF means the IPTV server reset the socket.
                    if (currentChannel.parsedType == StreamContentType.LIVE && currentActiveCatchUp == null) {
                        scheduleStreamReconnect(immediate = true)
                    } else if (endedHandledForUrl != currentActivePlaybackUrl) {
                        endedHandledForUrl = currentActivePlaybackUrl
                        triggerSave()
                        currentOnPlaybackEnded()
                    }
                }
            }

            override fun onTracksChanged(tracks: Tracks) {
                refreshTracksList(tracks)
                refreshVideoQuality(tracks)
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) {
                    videoAspectRatio = (videoSize.width.toFloat() * videoSize.pixelWidthHeightRatio) / videoSize.height.toFloat()
                }
                refreshVideoQuality()
            }

            override fun onRenderedFirstFrame() {
                refreshVideoQuality()
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
                if (playing) {
                    reconnectAttempt = 0
                    errorText = null
                } else if (exoPlayer.playbackState == Player.STATE_READY) {
                    triggerSave()
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                val cu = currentActiveCatchUp
                if (cu != null && !currentUseCatchUpFallback && cu.fallbackUrl.isNotBlank() && cu.fallbackUrl != cu.primaryUrl) {
                    // Automatically retry alternate Xtream timeshift extension (.m3u8)
                    useCatchUpFallbackUrl = true
                    return
                }
                if (error.errorCode == PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW) {
                    exoPlayer.seekToDefaultPosition()
                    exoPlayer.prepare()
                    exoPlayer.playWhenReady = true
                    return
                }
                if (error.errorCode == PlaybackException.ERROR_CODE_AUDIO_TRACK_WRITE_FAILED) {
                    val now = SystemClock.elapsedRealtime()
                    if (now - lastAudioRecoveryElapsedMs > 8_000L) {
                        lastAudioRecoveryElapsedMs = now
                        val resumePos = exoPlayer.currentPosition.coerceAtLeast(0L)
                        openFreshStream(currentEffectivePlaybackUrl, vodResumeMs = resumePos)
                        return
                    }
                }

                // Live TV: NEVER permanently give up — seamlessly reconnect until the server recovers
                if (currentChannel.parsedType == StreamContentType.LIVE && cu == null) {
                    scheduleStreamReconnect(immediate = false)
                    return
                }

                // VOD / Catch-up: auto-retry transient network drops up to 4 times while preserving position
                val isTransientVodError = error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED ||
                    error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT ||
                    error.errorCode == PlaybackException.ERROR_CODE_IO_UNSPECIFIED ||
                    error.errorCode == PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS ||
                    error.errorCode == PlaybackException.ERROR_CODE_TIMEOUT
                if (isTransientVodError && reconnectAttempt < 4) {
                    scheduleStreamReconnect(immediate = false)
                    return
                }

                isBuffering = false
                showControls = false
                errorText = if (cu != null) {
                    "Geriye dönük kayıt oynatılamadı. Sağlayıcı bu program için arşiv kaydı sunmuyor olabilir."
                } else {
                    when (error.errorCode) {
                        PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
                        PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT ->
                            "Yayın sunucusuna bağlanılamadı. İnternet bağlantınızı ve yayın adresini kontrol edin."
                        PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS ->
                            "Yayın kaynağı yanıt vermiyor veya erişim kısıtlı."
                        else ->
                            "Bu yayın formatı açılamadı (${error.errorCodeName})."
                    }
                }
            }
        }
        exoPlayer.addListener(listener)

        // Instant auto-recovery when Wi-Fi / Ethernet returns after a momentary drop
        val connectivityManager = runCatching {
            context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        }.getOrNull()
        val networkCallback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                mainHandler.post {
                    val isLivePure = currentChannel.parsedType == StreamContentType.LIVE && currentActiveCatchUp == null
                    if (isLivePure && (reconnectAttempt > 0 || errorText != null || reconnectController.isWaitingReconnect)) {
                        reconnectAttempt = 0
                        errorText = null
                        scheduleStreamReconnect(immediate = true)
                    }
                }
            }
        }
        val networkCallbackRegistered = if (connectivityManager != null) {
            runCatching {
                val request = NetworkRequest.Builder()
                    .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                    .build()
                connectivityManager.registerNetworkCallback(request, networkCallback)
                true
            }.getOrDefault(false)
        } else {
            false
        }

        val lifecycleObserver = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                    cancelPendingReconnect()
                    reconnectController.pausedByLifecycle = true
                    triggerSave()
                    exoPlayer.pause()
                }
                Lifecycle.Event.ON_RESUME -> {
                    if (reconnectController.pausedByLifecycle) {
                        reconnectController.pausedByLifecycle = false
                        if (currentChannel.parsedType == StreamContentType.LIVE && currentActiveCatchUp == null) {
                            openFreshStream(currentEffectivePlaybackUrl)
                        } else if (exoPlayer.playbackState == Player.STATE_READY) {
                            exoPlayer.play()
                        }
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)

        val window = activity?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        onDispose {
            cancelPendingReconnect()
            if (networkCallbackRegistered) {
                runCatching { connectivityManager?.unregisterNetworkCallback(networkCallback) }
            }
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
            exoPlayer.removeListener(listener)
            exoPlayer.release()
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            window?.let {
                val attrs = it.attributes
                attrs.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                it.attributes = attrs
                WindowCompat.getInsetsController(it, it.decorView).show(WindowInsetsCompat.Type.systemBars())
            }
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    val exitPlayer: () -> Unit = {
        cancelPendingReconnect()
        triggerSave()
        onClose()
    }

    val minimizePlayerAction: () -> Unit = {
        triggerSave()
        if (isLiveChannel && canMinimizeOnBack) {
            onMinimize()
        } else {
            onClose()
        }
    }

    BackHandler(enabled = !isMinimized, onBack = {
        when {
            showTimeJumpDialog -> showTimeJumpDialog = false
            showTrackDialog -> showTrackDialog = false
            showChannelDrawer -> showChannelDrawer = false
            showEpgDrawer -> showEpgDrawer = false
            controlsLocked -> showLockedPill = true
            showControls && isTv -> showControls = false
            isFullscreenRequested && isLiveChannel && !isLandscape -> isFullscreenRequested = false
            else -> minimizePlayerAction()
        }
    })

    val stepMs = seekStepSeconds.coerceIn(5L, 30L) * 1000L

    fun seekLiveToWallTime(targetEpochMs: Long, feedbackBanner: String? = null) {
        val nowMs = System.currentTimeMillis()
        liveWindowNowMs = nowMs
        val windowStart = nowMs - effectiveLiveWindowMs
        val clamped = targetEpochMs.coerceIn(windowStart, nowMs)
        if (clamped >= nowMs - 30_000L) {
            if (activeCatchUp != null) {
                onReturnToLive()
                statusBannerText = "Canlı yayına dönüldü"
            } else if (hasNativeLiveDvr && nativeLiveDvrDurationMs > 0L) {
                exoPlayer.seekTo(nativeLiveDvrDurationMs)
                nativeLiveDvrPositionMs = nativeLiveDvrDurationMs
                statusBannerText = "Canlı yayına dönüldü"
            }
            return
        }
        val cu = activeCatchUp
        if (cu != null &&
            cu.isLiveTimeshift &&
            cu.timeshiftStartEpochMs > 0L &&
            durationMs > 0L &&
            exoPlayer.isCurrentMediaItemSeekable
        ) {
            val streamEndWall = cu.timeshiftStartEpochMs + durationMs
            if (clamped in cu.timeshiftStartEpochMs..(streamEndWall - 5_000L)) {
                val localPos = (clamped - cu.timeshiftStartEpochMs).coerceIn(0L, durationMs)
                exoPlayer.seekTo(localPos)
                positionMs = localPos
                if (feedbackBanner != null) statusBannerText = feedbackBanner
                return
            }
        }
        if (!supportsLiveTimeshift && hasNativeLiveDvr && nativeLiveDvrDurationMs > 0L) {
            val behindMs = (nowMs - clamped).coerceIn(0L, nativeLiveDvrDurationMs)
            val localPos = (nativeLiveDvrDurationMs - behindMs).coerceIn(0L, nativeLiveDvrDurationMs)
            exoPlayer.seekTo(localPos)
            nativeLiveDvrPositionMs = localPos
            if (feedbackBanner != null) statusBannerText = feedbackBanner
            return
        }
        if (supportsLiveTimeshift) {
            onSeekLiveTimeshift(clamped)
            statusBannerText = feedbackBanner ?: "Zaman kaydırma: ${formatLiveWallClock(clamped, nowMs)}"
        }
    }

    fun performStepSeek(forward: Boolean, showFlash: Boolean = false) {
        if (isLiveTimelineMode) {
            if (!canTimeshiftLive) return
            if (forward && activeCatchUp == null && !hasNativeLiveDvr) {
                statusBannerText = "Zaten canlı yayındasınız"
                return
            }
            val nowMs = System.currentTimeMillis()
            liveWindowNowMs = nowMs
            val needsMinuteJump = supportsLiveTimeshift &&
                !hasNativeLiveDvr &&
                (activeCatchUp == null || !exoPlayer.isCurrentMediaItemSeekable)
            val stepAmount = if (needsMinuteJump) maxOf(stepMs, 60_000L) else stepMs
            val delta = if (forward) stepAmount else -stepAmount
            val targetWall = (currentLiveWallMs + delta).coerceIn(nowMs - effectiveLiveWindowMs, nowMs)
            val toastText = if (needsMinuteJump) {
                if (forward) "1 dk ileri alındı" else "1 dk geri alındı"
            } else null
            seekLiveToWallTime(targetWall, feedbackBanner = toastText)
            if (showFlash) seekFlashForward = forward
        } else if (isSeekableVod) {
            val maxDur = effectiveVodDurationMs.takeIf { it > 0L } ?: Long.MAX_VALUE
            val cu = activeCatchUp
            val isNonSeekableCatchUp = cu != null &&
                !cu.isLiveTimeshift &&
                supportsLiveTimeshift &&
                (!exoPlayer.isCurrentMediaItemSeekable || durationMs <= 0L)
            val effectiveStep = if (isNonSeekableCatchUp) maxOf(stepMs, 60_000L) else stepMs
            val currentPos = exoPlayer.currentPosition.coerceAtLeast(0L)
            val target = if (forward) {
                (currentPos + effectiveStep).coerceAtMost(maxDur)
            } else {
                (currentPos - effectiveStep).coerceAtLeast(0L)
            }
            if (isNonSeekableCatchUp && cu != null && cu.program.startTimestampMs > 0L) {
                seekLiveToWallTime(cu.program.startTimestampMs + target)
            } else {
                exoPlayer.seekTo(target)
                positionMs = target
            }
            if (showFlash) seekFlashForward = forward
        }
    }

    LaunchedEffect(isMinimized, showControls, showEpgDrawer, showChannelDrawer, showTrackDialog, showTimeJumpDialog) {
        if (isMinimized || showEpgDrawer || showChannelDrawer || showTrackDialog || showTimeJumpDialog) return@LaunchedEffect
        if (showControls) {
            liveWindowNowMs = System.currentTimeMillis()
            delay(60L)
            try {
                playPauseFocusRequester.requestFocus()
            } catch (_: Exception) {
                // Ignore if play/pause button isn't attached yet
            }
        } else {
            try {
                playerFocusRequester.requestFocus()
            } catch (_: Exception) {
                // Ignore if player container isn't attached yet
            }
        }
    }

    val activeAudioLabel = remember(audioTracks) {
        audioTracks.firstOrNull { it.isSelected }?.label
    }
    val activeAudioCodec = remember(audioTracks) {
        audioTracks.firstOrNull { it.isSelected }?.meta.orEmpty()
    }

    val latestOnDockedChanged by rememberUpdatedState(onDockedMiniPlayerChanged)
    val latestOnExpand by rememberUpdatedState(onExpand)

    LaunchedEffect(isMinimized, isLiveChannel, exoPlayer) {
        if (isMinimized && isLiveChannel) {
            latestOnDockedChanged { compactLandscape ->
                DockedInlineMiniPlayer(
                    exoPlayer = exoPlayer,
                    channel = currentChannel,
                    epgState = currentEpgState,
                    activeCatchUp = currentActiveCatchUp,
                    isBuffering = isBuffering && errorText == null,
                    hasError = errorText != null,
                    isCompactLandscape = compactLandscape,
                    onExpand = latestOnExpand,
                )
            }
        } else {
            latestOnDockedChanged(null)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            latestOnDockedChanged(null)
        }
    }

    if (isMinimized && isLiveChannel) {
        return
    }

    Box(modifier = modifier.fillMaxSize()) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(if (showDockedEpgLayout) MaterialTheme.colorScheme.background else Color.Black),
    ) {
        // Single stable outer slot so PlayerView is never destroyed when toggling docked <-> fullscreen
        Box(
            modifier = if (showDockedEpgLayout) {
                Modifier
                    .fillMaxWidth()
                    .background(Color.Black)
                    .windowInsetsPadding(WindowInsets.statusBars)
            } else {
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(Color.Black)
            },
        ) {
            Box(
                modifier = (if (showDockedEpgLayout) {
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                } else {
                    Modifier.fillMaxSize()
                })
                    .background(Color.Black)
                    .focusRequester(playerFocusRequester)
                    .focusable(enabled = !showControls && !showEpgDrawer && !showChannelDrawer && !showTrackDialog && !showTimeJumpDialog)
                    .onPreviewKeyEvent { composeKeyEvent ->
                        // Never steal D-pad/key events when drawers or dialogs are open
                        if (showTrackDialog || showTimeJumpDialog || showEpgDrawer || showChannelDrawer) {
                            return@onPreviewKeyEvent false
                        }
                        if (composeKeyEvent.type != KeyEventType.KeyDown) {
                            return@onPreviewKeyEvent false
                        }
                        val keyCode = composeKeyEvent.nativeKeyEvent.keyCode

                        // Dedicated hardware remote media/channel keys always work
                        when (keyCode) {
                            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> {
                                showControls = true
                                interactionTick++
                                if (exoPlayer.isPlaying) {
                                    exoPlayer.pause()
                                    triggerSave()
                                } else {
                                    exoPlayer.play()
                                }
                                return@onPreviewKeyEvent true
                            }
                            KeyEvent.KEYCODE_MEDIA_PLAY -> {
                                showControls = true
                                interactionTick++
                                exoPlayer.play()
                                return@onPreviewKeyEvent true
                            }
                            KeyEvent.KEYCODE_MEDIA_PAUSE -> {
                                showControls = true
                                interactionTick++
                                exoPlayer.pause()
                                triggerSave()
                                return@onPreviewKeyEvent true
                            }
                            KeyEvent.KEYCODE_CHANNEL_UP,
                            KeyEvent.KEYCODE_MEDIA_PREVIOUS -> {
                                showControls = true
                                interactionTick++
                                triggerSave()
                                onPreviousChannel()
                                return@onPreviewKeyEvent true
                            }
                            KeyEvent.KEYCODE_CHANNEL_DOWN,
                            KeyEvent.KEYCODE_MEDIA_NEXT -> {
                                showControls = true
                                interactionTick++
                                triggerSave()
                                onNextChannel()
                                return@onPreviewKeyEvent true
                            }
                            KeyEvent.KEYCODE_CAPTIONS -> {
                                showControls = true
                                interactionTick++
                                showTrackDialog = true
                                return@onPreviewKeyEvent true
                            }
                            KeyEvent.KEYCODE_MENU,
                            KeyEvent.KEYCODE_INFO -> {
                                showControls = !showControls
                                interactionTick++
                                return@onPreviewKeyEvent true
                            }
                        }

                        // When controls are visible, let Compose handle D-pad navigation & OK selection freely!
                        if (showControls) {
                            if (keyCode == KeyEvent.KEYCODE_DPAD_UP ||
                                keyCode == KeyEvent.KEYCODE_DPAD_DOWN ||
                                keyCode == KeyEvent.KEYCODE_DPAD_LEFT ||
                                keyCode == KeyEvent.KEYCODE_DPAD_RIGHT ||
                                keyCode == KeyEvent.KEYCODE_DPAD_CENTER ||
                                keyCode == KeyEvent.KEYCODE_ENTER
                            ) {
                                interactionTick++
                            }
                            return@onPreviewKeyEvent false
                        }

                        // Controls are hidden: Left on Live TV opens the quick Channel List drawer directly;
                        // other directional/OK keys reveal the broadcast controls overlay cleanly.
                        when (keyCode) {
                            KeyEvent.KEYCODE_DPAD_LEFT -> {
                                if (controlsLocked) {
                                    showLockedPill = true
                                } else if (showLiveChannelDrawer) {
                                    showEpgDrawer = false
                                    showControls = false
                                    showChannelDrawer = true
                                    interactionTick++
                                } else {
                                    showControls = true
                                    interactionTick++
                                }
                                true
                            }
                            KeyEvent.KEYCODE_DPAD_CENTER,
                            KeyEvent.KEYCODE_ENTER,
                            KeyEvent.KEYCODE_SPACE,
                            KeyEvent.KEYCODE_DPAD_RIGHT,
                            KeyEvent.KEYCODE_DPAD_UP,
                            KeyEvent.KEYCODE_DPAD_DOWN -> {
                                if (controlsLocked) {
                                    showLockedPill = true
                                } else {
                                    showControls = true
                                    interactionTick++
                                }
                                true
                            }
                            else -> false
                        }
                    },
            ) {
                // Video Surface with exact 16:9 / 4:3 forced ratio support
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    val forcedRatio = currentAspect.forcedAspectRatio
                    val videoModifier = if (forcedRatio != null) {
                        Modifier
                            .fillMaxWidth()
                            .aspectRatio(forcedRatio)
                    } else {
                        Modifier.fillMaxSize()
                    }
                    AndroidView(
                        factory = { ctx ->
                            PlayerView(ctx).apply {
                                player = exoPlayer
                                useController = false
                                keepScreenOn = true
                                isClickable = false
                                isFocusable = false
                                layoutParams = FrameLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                )
                                resizeMode = currentAspect.resizeMode
                            }
                        },
                        update = { view ->
                            view.player = exoPlayer
                            view.keepScreenOn = true
                            view.isClickable = false
                            view.isFocusable = false
                            view.resizeMode = currentAspect.resizeMode
                        },
                        onRelease = { view ->
                            view.player = null
                        },
                        modifier = videoModifier,
                    )
                }

                // Stable state references so pointerInput(Unit) NEVER restarts on timer ticks
                val latestControlsLocked by rememberUpdatedState(controlsLocked)
                val latestCanSeekTransport by rememberUpdatedState(canSeekTransport)
                val latestIsSeekableVod by rememberUpdatedState(isSeekableVod)
                val latestIsTv by rememberUpdatedState(isTv)
                val latestShowDockedEpgLayout by rememberUpdatedState(showDockedEpgLayout)
                val latestPerformStepSeek by rememberUpdatedState<(Boolean, Boolean) -> Unit> { forward, flash ->
                    performStepSeek(forward = forward, showFlash = flash)
                }

                // Unified zero-latency gesture layer: 0ms instant tap toggle + quick double-tap seek + fullscreen brightness/volume swipe
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            val touchSlop = viewConfiguration.touchSlop
                            var lastTapTimeMs = 0L
                            var lastTapWasRight = false
                            var preFirstTapControlsVisible = false

                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val downPos = down.position
                                var totalDragX = 0f
                                var totalDragY = 0f
                                var isVerticalDragging = false
                                var dragIsLeft = downPos.x < size.width / 2f
                                var currentLevel = 0.5f

                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break

                                    if (!change.pressed) {
                                        if (isVerticalDragging) {
                                            adjustHudVisible = false
                                        } else if (!change.isConsumed &&
                                            kotlin.math.hypot(totalDragX.toDouble(), totalDragY.toDouble()) <= touchSlop
                                        ) {
                                            val now = SystemClock.uptimeMillis()
                                            val isRight = downPos.x > size.width / 2f
                                            val isQuickSecondTap = (now - lastTapTimeMs) <= 260L && isRight == lastTapWasRight

                                            if (latestControlsLocked) {
                                                showLockedPill = !showLockedPill
                                                lastTapTimeMs = 0L
                                            } else if (isQuickSecondTap && latestCanSeekTransport) {
                                                lastTapTimeMs = now
                                                showControls = preFirstTapControlsVisible
                                                latestPerformStepSeek(isRight, true)
                                            } else {
                                                preFirstTapControlsVisible = showControls
                                                lastTapTimeMs = now
                                                lastTapWasRight = isRight
                                                val nextShow = !showControls
                                                if (nextShow) {
                                                    liveWindowNowMs = System.currentTimeMillis()
                                                    if (exoPlayer.playbackState == Player.STATE_READY) {
                                                        val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
                                                        if (latestIsSeekableVod) {
                                                            positionMs = pos
                                                            val dur = exoPlayer.duration
                                                            if (dur != C.TIME_UNSET && dur > 0L) durationMs = dur
                                                        }
                                                    }
                                                }
                                                showControls = nextShow
                                            }
                                        }
                                        break
                                    }

                                    val delta = change.positionChange()
                                    totalDragX += delta.x
                                    totalDragY += delta.y

                                    if (!isVerticalDragging) {
                                        val canVerticalDrag = !latestControlsLocked && !latestIsTv && !latestShowDockedEpgLayout
                                        if (canVerticalDrag &&
                                            kotlin.math.abs(totalDragY) > touchSlop &&
                                            kotlin.math.abs(totalDragY) > kotlin.math.abs(totalDragX) * 1.15f
                                        ) {
                                            isVerticalDragging = true
                                            dragIsLeft = downPos.x < size.width / 2f
                                            adjustIsBrightness = dragIsLeft
                                            currentLevel = if (dragIsLeft) {
                                                val raw = activity?.window?.attributes?.screenBrightness ?: -1f
                                                if (raw < 0f) 0.5f else raw.coerceIn(0.02f, 1f)
                                            } else {
                                                val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                                                audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVol
                                            }
                                            adjustFraction = currentLevel
                                            adjustHudVisible = true
                                            change.consume()
                                        }
                                    } else {
                                        val heightPx = size.height.coerceAtLeast(1).toFloat()
                                        val levelDelta = -delta.y / (heightPx * 0.72f)
                                        currentLevel = (currentLevel + levelDelta).coerceIn(if (dragIsLeft) 0.02f else 0f, 1f)
                                        adjustFraction = currentLevel
                                        if (dragIsLeft) {
                                            activity?.window?.let { win ->
                                                val attrs = win.attributes
                                                attrs.screenBrightness = currentLevel
                                                win.attributes = attrs
                                            }
                                        } else {
                                            val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                                            val targetVol = (currentLevel * maxVol).toInt().coerceIn(0, maxVol)
                                            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, targetVol, 0)
                                        }
                                        change.consume()
                                    }
                                }
                            }
                        },
                )

                // Atmospheric Buffering Overlay
                androidx.compose.animation.AnimatedVisibility(
                    visible = isBuffering && errorText == null && !showControls,
                    enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.92f),
                    exit = fadeOut(tween(160)) + scaleOut(targetScale = 0.92f),
                    modifier = Modifier.align(Alignment.Center),
                ) {
                    PlayerBufferingOverlay()
                }

                // Double-Tap Seek Flash Badge (Left / Right)
                androidx.compose.animation.AnimatedVisibility(
                    visible = seekFlashForward != null,
                    enter = fadeIn(tween(120)) + scaleIn(initialScale = 0.85f),
                    exit = fadeOut(tween(220)),
                    modifier = Modifier
                        .align(if (seekFlashForward == true) Alignment.CenterEnd else Alignment.CenterStart)
                        .padding(horizontal = if (showDockedEpgLayout) 18.dp else 42.dp),
                ) {
                    PlayerSeekFlashBadge(
                        seconds = seekStepSeconds.coerceIn(5L, 30L),
                        forward = seekFlashForward == true,
                    )
                }

                // Vertical Brightness / Volume Adjust HUD (fullscreen only)
                androidx.compose.animation.AnimatedVisibility(
                    visible = adjustHudVisible && !showDockedEpgLayout,
                    enter = fadeIn(tween(120)) + scaleIn(initialScale = 0.9f),
                    exit = fadeOut(tween(180)),
                    modifier = Modifier
                        .align(if (adjustIsBrightness) Alignment.CenterEnd else Alignment.CenterStart)
                        .padding(horizontal = 32.dp),
                ) {
                    PlayerAdjustHud(
                        isBrightness = adjustIsBrightness,
                        fraction = adjustFraction,
                    )
                }

                // Transient Status Pill
                androidx.compose.animation.AnimatedVisibility(
                    visible = statusBannerText != null && errorText == null && !controlsLocked,
                    enter = fadeIn() + slideInVertically { -it / 2 },
                    exit = fadeOut() + slideOutVertically { -it / 2 },
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .then(
                            if (showDockedEpgLayout) Modifier.padding(top = 56.dp)
                            else Modifier
                                .windowInsetsPadding(WindowInsets.safeDrawing)
                                .padding(top = 74.dp)
                        ),
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = GlassSurfaceDock,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = statusBannerText.orEmpty(),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White,
                            )
                        }
                    }
                }

                // Locked Controls Unlock Pill (fullscreen only)
                androidx.compose.animation.AnimatedVisibility(
                    visible = controlsLocked && showLockedPill && !showDockedEpgLayout,
                    enter = fadeIn() + scaleIn(initialScale = 0.92f),
                    exit = fadeOut() + scaleOut(targetScale = 0.92f),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(bottom = 28.dp),
                ) {
                    PlayerLockedPill(
                        onUnlock = {
                            controlsLocked = false
                            showLockedPill = false
                            showControls = true
                            statusBannerText = context.getString(R.string.player_unlocked_toast)
                        },
                    )
                }

                // Error Card
                if (errorText != null) {
                    PlayerErrorCard(
                        message = errorText.orEmpty(),
                        onBack = {
                            if (activeCatchUp != null) {
                                onReturnToLive()
                            } else {
                                exitPlayer()
                            }
                        },
                        onRetry = {
                            cancelPendingReconnect()
                            reconnectAttempt = 0
                            useAlternateLiveUrl = false
                            errorText = null
                            isBuffering = true
                            val resumePos = if (currentChannel.parsedType == StreamContentType.VOD && currentActiveCatchUp == null) {
                                positionMs
                            } else {
                                0L
                            }
                            openFreshStream(currentActivePlaybackUrl, vodResumeMs = resumePos)
                        },
                        modifier = Modifier.align(Alignment.Center),
                    )
                }

                // Main Cinematic Controls Overlay (snappy 80ms fade for instant visual response)
                androidx.compose.animation.AnimatedVisibility(
                    visible = showControls && !controlsLocked && !showEpgDrawer && !showChannelDrawer && errorText == null,
                    enter = fadeIn(tween(80)),
                    exit = fadeOut(tween(110)),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                if (showDockedEpgLayout) {
                                    Brush.verticalGradient(
                                        0f to Color(0xCC060910),
                                        0.26f to Color.Transparent,
                                        0.62f to Color.Transparent,
                                        1f to Color(0xD9060910),
                                    )
                                } else {
                                    Brush.verticalGradient(
                                        0f to Color(0xCC05080F),
                                        0.22f to Color.Transparent,
                                        0.64f to Color.Transparent,
                                        1f to Color(0xDF05080F),
                                    )
                                }
                            )
                            .then(
                                if (showDockedEpgLayout) Modifier
                                else Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
                            ),
                    ) {
                        // Top Glassmorphic Header
                        PlayerTopHeader(
                            channel = channel,
                            isSeekableVod = isSeekableVod,
                            isLandscape = isLandscape,
                            activeAudioCodec = activeAudioCodec,
                            activeCatchUp = activeCatchUp,
                            isDockedSplitMode = showDockedEpgLayout,
                            isTv = isTv,
                            onBack = minimizePlayerAction,
                            onToggleFavorite = {
                                interactionTick++
                                onToggleFavorite(channel)
                            },
                            onLockControls = {
                                controlsLocked = true
                                showControls = false
                                showLockedPill = true
                            },
                            onToggleRotate = {
                                interactionTick++
                                when {
                                    showDockedEpgLayout -> {
                                        isFullscreenRequested = true
                                        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                                    }
                                    isLandscape -> {
                                        isFullscreenRequested = false
                                        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                                    }
                                    else -> {
                                        isFullscreenRequested = false
                                        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                                    }
                                }
                            },
                            modifier = Modifier.align(Alignment.TopCenter),
                        )

                        // Center Transport Controls Cluster (nudged slightly up in portrait 16:9 so bottom bar stays clear)
                        Row(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .then(if (showDockedEpgLayout) Modifier.padding(bottom = 22.dp) else Modifier),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(
                                if (showDockedEpgLayout) 8.dp else if (isLandscape) 22.dp else 14.dp
                            ),
                        ) {
                            PlayerGlassIconButton(
                                icon = Icons.Rounded.SkipPrevious,
                                contentDescription = stringResource(R.string.cd_prev_channel),
                                iconSize = if (showDockedEpgLayout) 20 else 26,
                                onClick = {
                                    interactionTick++
                                    triggerSave()
                                    onPreviousChannel()
                                },
                                buttonFocusRequester = prevButtonFocusRequester,
                                focusModifier = Modifier
                                    .focusProperties {
                                        left = FocusRequester.Cancel
                                        right = if (canSeekTransport) {
                                            rewindButtonFocusRequester
                                        } else {
                                            playPauseFocusRequester
                                        }
                                        if (hasFocusableSeekBar) {
                                            down = seekBarFocusRequester
                                        }
                                    }
                                    .onPreviewKeyEvent { event ->
                                        if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                                        when (event.nativeKeyEvent.keyCode) {
                                            KeyEvent.KEYCODE_DPAD_LEFT -> {
                                                interactionTick++
                                                if (showLiveChannelDrawer) {
                                                    showEpgDrawer = false
                                                    showControls = false
                                                    showChannelDrawer = true
                                                }
                                                true
                                            }
                                            KeyEvent.KEYCODE_DPAD_RIGHT -> {
                                                interactionTick++
                                                val target = if (canSeekTransport) rewindButtonFocusRequester else playPauseFocusRequester
                                                runCatching { target.requestFocus() }
                                                true
                                            }
                                            else -> false
                                        }
                                    },
                                modifier = Modifier.testTag("player_prev_button"),
                            )

                            if (canSeekTransport) {
                                PlayerGlassIconButton(
                                    icon = Icons.Rounded.Replay10,
                                    contentDescription = stringResource(R.string.cd_rewind),
                                    iconSize = if (showDockedEpgLayout) 20 else 26,
                                    onClick = {
                                        interactionTick++
                                        performStepSeek(forward = false)
                                    },
                                    buttonFocusRequester = rewindButtonFocusRequester,
                                    focusModifier = Modifier
                                        .focusProperties {
                                            left = prevButtonFocusRequester
                                            right = playPauseFocusRequester
                                            if (hasFocusableSeekBar) {
                                                down = seekBarFocusRequester
                                            }
                                        }
                                        .onPreviewKeyEvent { event ->
                                            if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                                            when (event.nativeKeyEvent.keyCode) {
                                                KeyEvent.KEYCODE_DPAD_LEFT -> {
                                                    interactionTick++
                                                    runCatching { prevButtonFocusRequester.requestFocus() }
                                                    true
                                                }
                                                KeyEvent.KEYCODE_DPAD_RIGHT -> {
                                                    interactionTick++
                                                    runCatching { playPauseFocusRequester.requestFocus() }
                                                    true
                                                }
                                                else -> false
                                            }
                                        },
                                )
                            }

                            HeroPlayPauseButton(
                                isPlaying = isPlaying,
                                isBuffering = isBuffering && errorText == null,
                                compact = showDockedEpgLayout,
                                buttonFocusRequester = playPauseFocusRequester,
                                focusModifier = Modifier
                                    .focusProperties {
                                        left = if (canSeekTransport) {
                                            rewindButtonFocusRequester
                                        } else {
                                            prevButtonFocusRequester
                                        }
                                        right = if (canSeekTransport) {
                                            forwardButtonFocusRequester
                                        } else {
                                            nextButtonFocusRequester
                                        }
                                        if (hasFocusableSeekBar) {
                                            down = seekBarFocusRequester
                                        }
                                    }
                                    .onPreviewKeyEvent { event ->
                                        if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                                        when (event.nativeKeyEvent.keyCode) {
                                            KeyEvent.KEYCODE_DPAD_LEFT -> {
                                                interactionTick++
                                                val target = if (canSeekTransport) rewindButtonFocusRequester else prevButtonFocusRequester
                                                runCatching { target.requestFocus() }
                                                true
                                            }
                                            KeyEvent.KEYCODE_DPAD_RIGHT -> {
                                                interactionTick++
                                                val target = if (canSeekTransport) forwardButtonFocusRequester else nextButtonFocusRequester
                                                runCatching { target.requestFocus() }
                                                true
                                            }
                                            else -> false
                                        }
                                    },
                                onClick = {
                                    interactionTick++
                                    if (exoPlayer.isPlaying) {
                                        exoPlayer.pause()
                                        triggerSave()
                                    } else {
                                        exoPlayer.play()
                                    }
                                },
                            )

                            if (canSeekTransport) {
                                PlayerGlassIconButton(
                                    icon = Icons.Rounded.Forward10,
                                    contentDescription = stringResource(R.string.cd_forward),
                                    iconSize = if (showDockedEpgLayout) 20 else 26,
                                    onClick = {
                                        interactionTick++
                                        performStepSeek(forward = true)
                                    },
                                    buttonFocusRequester = forwardButtonFocusRequester,
                                    focusModifier = Modifier
                                        .focusProperties {
                                            left = playPauseFocusRequester
                                            right = nextButtonFocusRequester
                                            if (hasFocusableSeekBar) {
                                                down = seekBarFocusRequester
                                            }
                                        }
                                        .onPreviewKeyEvent { event ->
                                            if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                                            when (event.nativeKeyEvent.keyCode) {
                                                KeyEvent.KEYCODE_DPAD_LEFT -> {
                                                    interactionTick++
                                                    runCatching { playPauseFocusRequester.requestFocus() }
                                                    true
                                                }
                                                KeyEvent.KEYCODE_DPAD_RIGHT -> {
                                                    interactionTick++
                                                    runCatching { nextButtonFocusRequester.requestFocus() }
                                                    true
                                                }
                                                else -> false
                                            }
                                        },
                                )
                            }

                            PlayerGlassIconButton(
                                icon = Icons.Rounded.SkipNext,
                                contentDescription = stringResource(R.string.cd_next_channel),
                                iconSize = if (showDockedEpgLayout) 20 else 26,
                                onClick = {
                                    interactionTick++
                                    triggerSave()
                                    onNextChannel()
                                },
                                buttonFocusRequester = nextButtonFocusRequester,
                                focusModifier = Modifier
                                    .focusProperties {
                                        left = if (canSeekTransport) {
                                            forwardButtonFocusRequester
                                        } else {
                                            playPauseFocusRequester
                                        }
                                        right = FocusRequester.Cancel
                                        if (hasFocusableSeekBar) {
                                            down = seekBarFocusRequester
                                        }
                                    }
                                    .onPreviewKeyEvent { event ->
                                        if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                                        when (event.nativeKeyEvent.keyCode) {
                                            KeyEvent.KEYCODE_DPAD_LEFT -> {
                                                interactionTick++
                                                val target = if (canSeekTransport) forwardButtonFocusRequester else playPauseFocusRequester
                                                runCatching { target.requestFocus() }
                                                true
                                            }
                                            KeyEvent.KEYCODE_DPAD_RIGHT -> true
                                            else -> false
                                        }
                                    },
                                modifier = Modifier.testTag("player_next_button"),
                            )
                        }

                        // Transparent Bottom Control Dock (both portrait docked and fullscreen/landscape)
                        val langLabel = activeAudioLabel
                            ?.takeIf { it.isNotBlank() }
                            ?: stringResource(R.string.track_language_button)

                        PlayerBottomDock(
                            isSeekableVod = isSeekableVod,
                            isLandscape = isLandscape,
                            isTv = isTv,
                            isPlaying = isPlaying,
                            seekStepSeconds = seekStepSeconds,
                            positionMs = positionMs,
                            durationMs = effectiveVodDurationMs,
                            bufferedPositionMs = bufferedPositionMs,
                            bufferedAheadMs = bufferedAheadMs,
                            isDraggingSlider = isDraggingSlider,
                            sliderPreviewMs = sliderPreviewMs,
                            onSliderChange = { value ->
                                isDraggingSlider = true
                                sliderPreviewMs = value
                            },
                            onSliderFinish = {
                                isDraggingSlider = false
                                interactionTick++
                                val cu = activeCatchUp
                                val isNonSeekableCatchUp = cu != null &&
                                    !cu.isLiveTimeshift &&
                                    supportsLiveTimeshift &&
                                    (!exoPlayer.isCurrentMediaItemSeekable || durationMs <= 0L)
                                if (isNonSeekableCatchUp && cu != null && cu.program.startTimestampMs > 0L) {
                                    seekLiveToWallTime(cu.program.startTimestampMs + sliderPreviewMs)
                                } else {
                                    exoPlayer.seekTo(sliderPreviewMs)
                                    positionMs = sliderPreviewMs
                                    triggerSave()
                                }
                            },
                            aspectLabel = currentAspect.label,
                            aspectHighlighted = resizeModeIndex != 0,
                            onCycleAspect = {
                                interactionTick++
                                cycleAspectRatio()
                            },
                            langLabel = langLabel,
                            langHighlighted = false,
                            hasSubtitles = subtitleTracks.isNotEmpty() && !subtitlesDisabled,
                            onOpenTracks = {
                                interactionTick++
                                showTrackDialog = true
                            },
                            playbackSpeed = currentSpeed,
                            onCycleSpeed = {
                                interactionTick++
                                cyclePlaybackSpeed()
                            },
                            activeAudioCodec = activeAudioCodec,
                            networkSpeedText = networkSpeedText,
                            videoQualityText = videoQualityText,
                            isDockedSplitMode = showDockedEpgLayout,
                            isCatchUpActive = activeCatchUp != null,
                            onReturnToLive = if (activeCatchUp != null) {
                                {
                                    interactionTick++
                                    onReturnToLive()
                                }
                            } else null,
                            showEpgButton = isLiveChannel && !showDockedEpgLayout,
                            epgDrawerOpen = showEpgDrawer,
                            onToggleEpgDrawer = if (isLiveChannel && !showDockedEpgLayout) {
                                {
                                    interactionTick++
                                    val opening = !showEpgDrawer
                                    showEpgDrawer = opening
                                    if (opening) {
                                        showChannelDrawer = false
                                        showControls = false
                                    }
                                }
                            } else null,
                            showChannelsButton = showLiveChannelDrawer,
                            onOpenChannels = if (showLiveChannelDrawer) {
                                {
                                    interactionTick++
                                    showEpgDrawer = false
                                    showControls = false
                                    showChannelDrawer = true
                                }
                            } else null,
                            isLiveTimelineMode = isLiveTimelineMode,
                            canTimeshiftLive = canTimeshiftLive,
                            liveWindowDurationMs = effectiveLiveWindowMs,
                            liveWindowNowMs = liveWindowNowMs,
                            liveTimelinePositionMs = currentLiveWallMs,
                            isDraggingLiveTimeline = isDraggingLiveTimeline,
                            liveTimelinePreviewMs = liveTimelinePreviewMs,
                            onLiveTimelineChange = { wallMs ->
                                isDraggingLiveTimeline = true
                                liveTimelinePreviewMs = wallMs
                            },
                            onLiveTimelineFinish = {
                                isDraggingLiveTimeline = false
                                interactionTick++
                                seekLiveToWallTime(liveTimelinePreviewMs)
                            },
                            onOpenTimeJump = if (canTimeshiftLive) {
                                {
                                    interactionTick++
                                    liveWindowNowMs = System.currentTimeMillis()
                                    showTimeJumpDialog = true
                                }
                            } else null,
                            onSeekBarInteraction = {
                                interactionTick++
                            },
                            playPauseFocusRequester = playPauseFocusRequester,
                            seekBarFocusRequester = if (hasFocusableSeekBar) seekBarFocusRequester else null,
                            modifier = Modifier.align(Alignment.BottomCenter),
                        )
                    }
                }

                // Fullscreen / Landscape Live TV EPG Right-Hand Glass Side Drawer
                if (!showDockedEpgLayout && isLiveChannel) {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = showEpgDrawer,
                        enter = fadeIn(tween(180)),
                        exit = fadeOut(tween(180)),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.45f))
                                .focusProperties { canFocus = false }
                                .pointerInput(Unit) {
                                    detectTapGestures(onTap = { showEpgDrawer = false })
                                },
                        )
                    }

                    androidx.compose.animation.AnimatedVisibility(
                        visible = showEpgDrawer,
                        enter = slideInHorizontally(tween(220)) { it } + fadeIn(tween(180)),
                        exit = slideOutHorizontally(tween(200)) { it } + fadeOut(tween(150)),
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .fillMaxHeight()
                            .fillMaxWidth(if (isLandscape) 0.45f else 0.86f)
                            .widthIn(min = 280.dp, max = 380.dp),
                    ) {
                        Surface(
                            modifier = Modifier
                                .fillMaxSize()
                                .windowInsetsPadding(WindowInsets.safeDrawing),
                            color = com.example.ui.theme.TiviMatePanelBg.copy(alpha = 0.97f),
                            border = BorderStroke(1.dp, GlassBorderLight),
                        ) {
                            EpgTimelinePanel(
                                channel = channel,
                                epgState = epgState,
                                activeCatchUp = activeCatchUp,
                                onSelectCatchUp = { program ->
                                    onPlayCatchUp(program)
                                    showEpgDrawer = false
                                    statusBannerText = "Geriye dönük: ${program.title}"
                                },
                                onReturnToLive = {
                                    onReturnToLive()
                                    showEpgDrawer = false
                                },
                                onRefreshEpg = onRefreshEpg,
                                onToggleFavorite = { onToggleFavorite(channel) },
                                isSideDrawer = true,
                                onCloseDrawer = { showEpgDrawer = false },
                            )
                        }
                    }
                }
            }
        }

        // Docked Portrait Unified Chronological EPG Timeline directly below the 16:9 video player
        if (showDockedEpgLayout) {
            EpgTimelinePanel(
                channel = channel,
                epgState = epgState,
                activeCatchUp = activeCatchUp,
                onSelectCatchUp = { program ->
                    onPlayCatchUp(program)
                    statusBannerText = "Geriye dönük: ${program.title}"
                },
                onReturnToLive = onReturnToLive,
                onRefreshEpg = onRefreshEpg,
                onToggleFavorite = { onToggleFavorite(channel) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars),
            )
        }
    }

        // Full-height Left 2-Level Channel & Category Switcher Drawer (Live TV only)
        if (showLiveChannelDrawer) {
            PlayerCategoryChannelDrawerOverlay(
                visible = showChannelDrawer,
                currentChannel = channel,
                channels = categoryChannels,
                categories = liveCategories,
                onLoadCategoryChannels = onLoadCategoryChannels,
                isLandscape = isLandscape,
                onSelectChannel = { selected ->
                    showChannelDrawer = false
                    if (selected.streamUrl != channel.streamUrl) {
                        triggerSave()
                        onSelectChannel(selected)
                    }
                },
                onDismiss = { showChannelDrawer = false },
            )
        }
    }

    if (showTrackDialog) {
        TrackSelectionDialog(
            audioTracks = audioTracks,
            subtitleTracks = subtitleTracks,
            audioOverrideActive = audioOverrideActive,
            subtitlesDisabled = subtitlesDisabled,
            onSelectAutoAudio = ::selectAutoAudio,
            onSelectAudio = ::selectAudioTrack,
            onDisableSubtitles = ::disableSubtitles,
            onSelectSubtitle = ::selectSubtitleTrack,
            onDismiss = { showTrackDialog = false },
        )
    }

    if (showTimeJumpDialog && canTimeshiftLive) {
        PlayerTimeJumpDialog(
            currentWallMs = currentLiveWallMs,
            nowMs = System.currentTimeMillis(),
            maxWindowMs = effectiveLiveWindowMs,
            onJumpToEpoch = { epochMs ->
                showTimeJumpDialog = false
                interactionTick++
                seekLiveToWallTime(epochMs)
            },
            onReturnToLive = {
                showTimeJumpDialog = false
                interactionTick++
                onReturnToLive()
                statusBannerText = "Canlı yayına dönüldü"
            },
            onDismiss = { showTimeJumpDialog = false },
        )
    }
}

@OptIn(UnstableApi::class)
internal class SafeStereoDownmixAudioProcessor : BaseAudioProcessor() {
    private var pendingChannels: Int = 0
    private var activeChannels: Int = 0
    private var leftGains: FloatArray = FloatArray(0)
    private var rightGains: FloatArray = FloatArray(0)

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        // Never reject mono (1ch), stereo (2ch), float, or exotic encodings — pass straight through!
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT || inputAudioFormat.channelCount !in 3..8) {
            pendingChannels = 0
            return AudioProcessor.AudioFormat.NOT_SET
        }
        pendingChannels = inputAudioFormat.channelCount
        return AudioProcessor.AudioFormat(
            inputAudioFormat.sampleRate,
            2,
            C.ENCODING_PCM_16BIT,
        )
    }

    override fun onFlush() {
        activeChannels = pendingChannels
        if (activeChannels in 3..8) {
            val (l, r) = gainsForChannels(activeChannels)
            leftGains = l
            rightGains = r
        } else {
            leftGains = FloatArray(0)
            rightGains = FloatArray(0)
        }
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val chCount = activeChannels
        if (chCount !in 3..8) {
            inputBuffer.position(inputBuffer.limit())
            return
        }
        val remaining = inputBuffer.remaining()
        val frameBytes = chCount * 2
        val frameCount = remaining / frameBytes
        if (frameCount <= 0) return

        val outputBuffer = replaceOutputBuffer(frameCount * 4)
        val lGains = leftGains
        val rGains = rightGains
        var pos = inputBuffer.position()
        for (f in 0 until frameCount) {
            var leftAcc = 0f
            var rightAcc = 0f
            for (c in 0 until chCount) {
                val sample = inputBuffer.getShort(pos + c * 2).toFloat()
                leftAcc += sample * lGains[c]
                rightAcc += sample * rGains[c]
            }
            pos += frameBytes
            val lShort = leftAcc.toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            val rShort = rightAcc.toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            outputBuffer.putShort(lShort)
            outputBuffer.putShort(rShort)
        }
        inputBuffer.position(pos)
        outputBuffer.flip()
    }

    override fun onReset() {
        pendingChannels = 0
        activeChannels = 0
        leftGains = FloatArray(0)
        rightGains = FloatArray(0)
    }

    private fun gainsForChannels(channels: Int): Pair<FloatArray, FloatArray> = when (channels) {
        // 3.0 (L, R, C)
        3 -> floatArrayOf(0.70f, 0.00f, 0.50f) to floatArrayOf(0.00f, 0.70f, 0.50f)
        // 4.0 (FL, FR, BL, BR)
        4 -> floatArrayOf(0.65f, 0.00f, 0.46f, 0.00f) to floatArrayOf(0.00f, 0.65f, 0.00f, 0.46f)
        // 5.0 (FL, FR, C, BL, BR)
        5 -> floatArrayOf(0.60f, 0.00f, 0.42f, 0.42f, 0.00f) to floatArrayOf(0.00f, 0.60f, 0.42f, 0.00f, 0.42f)
        // 5.1 (FL, FR, C, LFE, BL, BR)
        6 -> floatArrayOf(0.55f, 0.00f, 0.39f, 0.22f, 0.39f, 0.00f) to floatArrayOf(0.00f, 0.55f, 0.39f, 0.22f, 0.00f, 0.39f)
        // 6.1 (FL, FR, C, LFE, BC, SL, SR)
        7 -> floatArrayOf(0.50f, 0.00f, 0.35f, 0.20f, 0.25f, 0.35f, 0.00f) to floatArrayOf(0.00f, 0.50f, 0.35f, 0.20f, 0.25f, 0.00f, 0.35f)
        // 7.1 (FL, FR, C, LFE, BL, BR, SL, SR)
        else -> floatArrayOf(0.48f, 0.00f, 0.34f, 0.20f, 0.34f, 0.00f, 0.34f, 0.00f) to floatArrayOf(0.00f, 0.48f, 0.34f, 0.20f, 0.00f, 0.34f, 0.00f, 0.34f)
    }
}

private fun isWirelessAudioOutputActive(audioManager: AudioManager): Boolean {
    val outputs = try {
        audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
    } catch (_: Exception) {
        return false
    }
    return outputs.any { dev ->
        when (dev.type) {
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
            AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> true
            else -> Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                (dev.type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
                    dev.type == AudioDeviceInfo.TYPE_BLE_SPEAKER ||
                    (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        dev.type == AudioDeviceInfo.TYPE_BLE_BROADCAST))
        }
    }
}
