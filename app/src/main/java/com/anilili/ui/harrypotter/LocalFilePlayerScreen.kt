package com.anilili.ui.harrypotter

import android.app.Activity
import android.content.pm.ActivityInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.C
import androidx.media3.common.TrackGroup
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.delay

private data class TrackChoice(
    val groupIndex: Int,
    val trackIndex: Int,
    val label: String,
    val selected: Boolean,
)

/**
 * Local file player with rotate, audio, subtitles, file info, and change-file.
 */
@Composable
fun LocalFilePlayerScreen(
    title: String,
    uri: Uri,
    onBack: () -> Unit,
    onUriChanged: ((title: String, uri: Uri) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val activity = context as? Activity

    var currentUri by remember(uri) { mutableStateOf(uri) }
    var currentTitle by remember(title) { mutableStateOf(title) }

    val trackSelector = remember {
        DefaultTrackSelector(context).apply {
            parameters = buildUponParameters()
                // Do not hide audio tracks that are slightly above device caps (common on multi-audio MKVs).
                .setExceedRendererCapabilitiesIfNecessary(true)
                .setExceedVideoConstraintsIfNecessary(true)
                                                .setSelectUndeterminedTextLanguage(true)
                .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, false)
                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                .build()
        }
    }

    val player = remember {
        ExoPlayer.Builder(context)
            .setTrackSelector(trackSelector)
            .build()
    }

    LaunchedEffect(currentUri) {
        // Clear prior audio/text overrides so a new file can surface every track.
        trackSelector.parameters = trackSelector.buildUponParameters()
            .clearOverridesOfType(C.TRACK_TYPE_AUDIO)
            .clearOverridesOfType(C.TRACK_TYPE_TEXT)
            .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, false)
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
            .setExceedRendererCapabilitiesIfNecessary(true)
            .build()
        player.setMediaItem(MediaItem.fromUri(currentUri))
        player.prepare()
        player.playWhenReady = true
    }

    var controlsVisible by remember { mutableStateOf(true) }
    var playing by remember { mutableStateOf(true) }
    var position by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    var scrub by remember { mutableFloatStateOf(0f) }
    var scrubbing by remember { mutableStateOf(false) }
    var orientationMode by remember { mutableIntStateOf(0) } // 0 sensor, 1 landscape, 2 portrait
    var resizeMode by remember { mutableIntStateOf(AspectRatioFrameLayout.RESIZE_MODE_FIT) }
    var showAudio by remember { mutableStateOf(false) }
    var showSubs by remember { mutableStateOf(false) }
    var showInfo by remember { mutableStateOf(false) }
    var audioChoices by remember { mutableStateOf<List<TrackChoice>>(emptyList()) }
    var textChoices by remember { mutableStateOf<List<TrackChoice>>(emptyList()) }
    var fileInfo by remember { mutableStateOf("—") }
    var externalSubUri by remember { mutableStateOf<Uri?>(null) }

    fun refreshTracks() {
        val tracks = player.currentTracks
        audioChoices = collectTracks(tracks, C.TRACK_TYPE_AUDIO, preferSupportedOnly = false)
        textChoices = collectTracks(tracks, C.TRACK_TYPE_TEXT, preferSupportedOnly = false)
        // If ExoPlayer still only reports one audio while the container has more, list from MediaExtractor
        // so the viewer can see them; selection still maps to ExoPlayer groups by order.
        val extracted = extractAudioTrackLabels(context, currentUri)
        if (extracted.size > audioChoices.size) {
            audioChoices = mergeExtractorAudioLabels(audioChoices, extracted, tracks)
        }
    }

    fun loadFileInfo(u: Uri) {
        var name = currentTitle
        var size = 0L
        runCatching {
            context.contentResolver.query(u, null, null, null, null)?.use { c ->
                val ni = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val si = c.getColumnIndex(OpenableColumns.SIZE)
                if (c.moveToFirst()) {
                    if (ni >= 0) name = c.getString(ni) ?: name
                    if (si >= 0) size = c.getLong(si)
                }
            }
        }
        var w = 0
        var h = 0
        var dur = 0L
        runCatching {
            val r = MediaMetadataRetriever()
            try {
                r.setDataSource(context, u)
                w = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
                h = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
                dur = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            } finally {
                r.release()
            }
        }
        val sizeLabel = when {
            size >= 1_000_000_000 -> String.format("%.2f GB", size / 1e9)
            size > 0 -> String.format("%.0f MB", size / 1e6)
            else -> "unknown size"
        }
        val res = if (w > 0 && h > 0) "${w}×${h}" else "—"
        val d = if (dur > 0) formatMs(dur) else "—"
        fileInfo = "$name\n$sizeLabel · $res · $d\n$u"
    }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                playing = isPlaying
            }
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    duration = player.duration.coerceAtLeast(0L)
                    refreshTracks()
                    // If we landed ready but not playing after a track switch, kick playback.
                    if (player.playWhenReady && !player.isPlaying) {
                        player.play()
                    }
                }
            }
            override fun onTracksChanged(tracks: Tracks) {
                refreshTracks()
            }
            override fun onPlayerError(error: PlaybackException) {
                // Bad audio override (unsupported codec) — clear it and keep watching.
                val pos = player.currentPosition.coerceAtLeast(0L)
                trackSelector.parameters = trackSelector.buildUponParameters()
                    .clearOverridesOfType(C.TRACK_TYPE_AUDIO)
                    .setExceedRendererCapabilitiesIfNecessary(true)
                    .build()
                player.trackSelectionParameters = trackSelector.parameters
                player.prepare()
                player.seekTo(pos)
                player.playWhenReady = true
                player.play()
            }
        }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            player.release()
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    LaunchedEffect(currentUri) { loadFileInfo(currentUri) }

    LaunchedEffect(player) {
        while (true) {
            if (!scrubbing) {
                position = player.currentPosition.coerceAtLeast(0L)
                duration = player.duration.coerceAtLeast(0L)
                scrub = if (duration > 0) position.toFloat() / duration else 0f
            }
            delay(400)
        }
    }

    LaunchedEffect(controlsVisible, playing) {
        if (controlsVisible && playing) {
            delay(4000)
            if (!showAudio && !showSubs && !showInfo) controlsVisible = false
        }
    }

    val changeFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { picked ->
        if (picked == null) return@rememberLauncherForActivityResult
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                picked,
                android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
        }
        var name = "Video"
        context.contentResolver.query(picked, null, null, null, null)?.use { c ->
            val ni = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (c.moveToFirst() && ni >= 0) name = c.getString(ni) ?: name
        }
        currentUri = picked
        currentTitle = name
        externalSubUri = null
        onUriChanged?.invoke(name, picked)
    }

    val pickSubtitle = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { picked ->
        if (picked == null) return@rememberLauncherForActivityResult
        externalSubUri = picked
        val item = MediaItem.Builder()
            .setUri(currentUri)
            .setSubtitleConfigurations(
                listOf(
                    MediaItem.SubtitleConfiguration.Builder(picked)
                        .setMimeType(guessSubtitleMime(picked))
                        .setLanguage("und")
                        .setLabel("External subtitle")
                        .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
                        .build(),
                ),
            )
            .build()
        val pos = player.currentPosition
        player.setMediaItem(item)
        player.prepare()
        player.seekTo(pos)
        player.playWhenReady = true
    }

    BackHandler(onBack = onBack)

    fun cycleOrientation() {
        val act = activity ?: return
        orientationMode = (orientationMode + 1) % 3
        act.requestedOrientation = when (orientationMode) {
            1 -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            2 -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
            else -> ActivityInfo.SCREEN_ORIENTATION_SENSOR
        }
        // Also cycle fit / zoom / fill for the picture
        resizeMode = when (orientationMode) {
            0 -> AspectRatioFrameLayout.RESIZE_MODE_FIT
            1 -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
            else -> AspectRatioFrameLayout.RESIZE_MODE_FILL
        }
        controlsVisible = true
    }

    fun selectTrack(type: Int, choice: TrackChoice?) {
        val pos = player.currentPosition.coerceAtLeast(0L)
        val shouldPlay = true // Always resume after a track change (matches anime player behavior)

        val typeGroups = player.currentTracks.groups.mapIndexedNotNull { idx, g ->
            if (g.type == type) idx to g else null
        }

        val builder = trackSelector.buildUponParameters()
            .clearOverridesOfType(type)
            .setExceedRendererCapabilitiesIfNecessary(true)
            .setTrackTypeDisabled(type, false)

        when {
            choice == null && type == C.TRACK_TYPE_TEXT -> {
                builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
            }
            choice != null && typeGroups.isNotEmpty() -> {
                // Resolve the Nth audio/text group. MediaExtractor labels are ordered the same way.
                val byGroup = typeGroups.indexOfFirst { it.first == choice.groupIndex }
                val ordered = when {
                    byGroup >= 0 -> byGroup
                    choice.trackIndex in typeGroups.indices -> choice.trackIndex
                    choice.groupIndex in typeGroups.indices -> choice.groupIndex
                    else -> 0
                }.coerceIn(0, typeGroups.lastIndex)

                val (gi, group) = typeGroups[ordered]
                val trackIdx = choice.trackIndex.coerceIn(0, (group.length - 1).coerceAtLeast(0))

                // Prefer a supported track index inside the group; fall back to 0.
                val safeIdx = when {
                    group.isTrackSupported(trackIdx) -> trackIdx
                    group.length > 0 && group.isTrackSupported(0) -> 0
                    else -> trackIdx
                }

                builder.setOverrideForType(
                    TrackSelectionOverride(group.mediaTrackGroup, safeIdx),
                )
            }
        }

        val params = builder.build()
        trackSelector.parameters = params
        player.trackSelectionParameters = params

        // Track switches can briefly stall renderers — re-seek and force play so we don't sit on a black frame.
        player.seekTo(pos)
        player.playWhenReady = shouldPlay
        if (player.playbackState == Player.STATE_IDLE) {
            player.prepare()
        }
        player.play()
        controlsVisible = true
        refreshTracks()
    }

    fun seekBy(deltaMs: Long) {
        val dur = player.duration.takeIf { it > 0 } ?: duration
        val target = (player.currentPosition + deltaMs).coerceIn(0L, if (dur > 0) dur else Long.MAX_VALUE)
        player.seekTo(target)
        position = target
        player.playWhenReady = true
        player.play()
        controlsVisible = true
    }

    Box(
        modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable {
                controlsVisible = !controlsVisible
            },
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = false
                    this.resizeMode = resizeMode
                    layoutParams = FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                    )
                    this.player = player
                }
            },
            update = {
                it.player = player
                it.resizeMode = resizeMode
            },
            modifier = Modifier.fillMaxSize(),
        )

        if (controlsVisible) {
            // Top bar
            Column(
                Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .background(Brush.verticalGradient(listOf(Color.Black.copy(0.8f), Color.Transparent)))
                    .statusBarsPadding()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Color.White)
                    }
                    Column(Modifier.weight(1f)) {
                        Text("Local file", color = Color(0xFFD4AF37), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text(
                            currentTitle,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(onClick = { showInfo = true; controlsVisible = true }) {
                        Icon(Icons.Default.Info, "File info", tint = Color.White)
                    }
                    IconButton(onClick = { changeFile.launch(arrayOf("video/*")) }) {
                        Icon(Icons.Default.Folder, "Change file", tint = Color.White)
                    }
                }
            }

            // Center: -10s / play / +10s (same idea as the anime player)
            Row(
                Modifier.align(Alignment.Center),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(28.dp),
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    IconButton(onClick = { seekBy(-10_000L) }, modifier = Modifier.size(56.dp)) {
                        Icon(Icons.Default.KeyboardArrowLeft, "-10 seconds", tint = Color.White, modifier = Modifier.size(36.dp))
                    }
                    Text("-10s", color = Color.White.copy(0.9f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
                IconButton(
                    onClick = {
                        if (player.isPlaying) player.pause() else {
                            player.playWhenReady = true
                            player.play()
                        }
                    },
                    modifier = Modifier.size(80.dp),
                ) {
                    Icon(
                        if (playing) Icons.Default.Pause else Icons.Default.PlayArrow,
                        if (playing) "Pause" else "Play",
                        tint = Color.White,
                        modifier = Modifier.size(64.dp),
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    IconButton(onClick = { seekBy(10_000L) }, modifier = Modifier.size(56.dp)) {
                        Icon(Icons.Default.KeyboardArrowRight, "+10 seconds", tint = Color.White, modifier = Modifier.size(36.dp))
                    }
                    Text("+10s", color = Color.White.copy(0.9f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            // Bottom controls
            Column(
                Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(0.9f))))
                    .padding(horizontal = 12.dp, vertical = 12.dp),
            ) {
                Slider(
                    value = scrub.coerceIn(0f, 1f),
                    onValueChange = {
                        scrubbing = true
                        scrub = it
                    },
                    onValueChangeFinished = {
                        val target = (scrub * duration).toLong()
                        player.seekTo(target)
                        position = target
                        scrubbing = false
                    },
                    colors = SliderDefaults.colors(
                        thumbColor = Color(0xFFFF2E63),
                        activeTrackColor = Color(0xFFFF2E63),
                        inactiveTrackColor = Color.White.copy(0.25f),
                    ),
                )
                Row(Modifier.fillMaxWidth()) {
                    Text(formatMs(position), color = Color.White, fontSize = 12.sp)
                    Spacer(Modifier.weight(1f))
                    Text(formatMs(duration), color = Color.White, fontSize = 12.sp)
                }
                Row(
                    Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ToolBtn(Icons.Default.Refresh, "Rotate") { cycleOrientation() }
                    ToolBtn(Icons.Default.MusicNote, "Audio") {
                        refreshTracks()
                        showAudio = true
                    }
                    ToolBtn(Icons.Default.ClosedCaption, "Subs") {
                        refreshTracks()
                        showSubs = true
                    }
                    ToolBtn(Icons.Default.ClosedCaption, "Sub file") {
                        pickSubtitle.launch(arrayOf("text/*", "application/x-subrip", "*/*"))
                    }
                    ToolBtn(Icons.Default.Folder, "File") {
                        changeFile.launch(arrayOf("video/*"))
                    }
                }
            }
        }
    }

    if (showAudio) {
        TrackPickerDialog(
            title = "Audio tracks (${audioChoices.size})",
            choices = audioChoices,
            allowOff = false,
            onPick = { choice ->
                selectTrack(C.TRACK_TYPE_AUDIO, choice)
                showAudio = false
            },
            onDismiss = { showAudio = false },
        )
    }
    if (showSubs) {
        TrackPickerDialog(
            title = "Subtitles",
            choices = textChoices,
            allowOff = true,
            onPick = { choice ->
                selectTrack(C.TRACK_TYPE_TEXT, choice)
                showSubs = false
            },
            onDismiss = { showSubs = false },
        )
    }
    if (showInfo) {
        AlertDialog(
            onDismissRequest = { showInfo = false },
            title = { Text("File info") },
            text = {
                Text(fileInfo, fontSize = 13.sp)
            },
            confirmButton = {
                TextButton(onClick = { showInfo = false }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showInfo = false
                    changeFile.launch(arrayOf("video/*"))
                }) { Text("Change file") }
            },
        )
    }
}

@Composable
private fun ToolBtn(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(6.dp),
    ) {
        Icon(icon, label, tint = Color.White, modifier = Modifier.size(22.dp))
        Text(label, color = Color.White.copy(0.85f), fontSize = 10.sp)
    }
}

@Composable
private fun TrackPickerDialog(
    title: String,
    choices: List<TrackChoice>,
    allowOff: Boolean,
    onPick: (TrackChoice?) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (choices.isEmpty()) {
                    Text("No tracks found in this file.", color = Color.Gray, fontSize = 13.sp)
                }
                if (allowOff) {
                    Text(
                        "Off",
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPick(null) }
                            .padding(vertical = 10.dp),
                        fontWeight = FontWeight.Medium,
                    )
                }
                choices.forEach { choice ->
                    Text(
                        buildString {
                            append(if (choice.selected) "✓ " else "   ")
                            append(choice.label)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPick(choice) }
                            .padding(vertical = 10.dp),
                        fontWeight = if (choice.selected) FontWeight.Bold else FontWeight.Normal,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}

private fun collectTracks(
    tracks: Tracks,
    type: Int,
    preferSupportedOnly: Boolean,
): List<TrackChoice> {
    val out = mutableListOf<TrackChoice>()
    tracks.groups.forEachIndexed { gi, group ->
        if (group.type != type) return@forEachIndexed
        for (ti in 0 until group.length) {
            // Multi-audio MKVs often mark secondary tracks as "unsupported" on some devices;
            // still list them so the viewer can try switching.
            if (preferSupportedOnly && !group.isTrackSupported(ti)) continue
            val format = group.getTrackFormat(ti)
            val lang = format.language?.takeIf { it.isNotBlank() }
            val label = format.label?.takeIf { it.isNotBlank() }
            val codecs = format.sampleMimeType?.substringAfter('/')
            val channels = format.channelCount.takeIf { it > 0 }?.let { "${it}ch" }
            val bitrate = format.bitrate.takeIf { it > 0 }?.let { "${it / 1000}kbps" }
            val name = listOfNotNull(
                label,
                lang,
                channels,
                bitrate,
                codecs,
                "Track ${out.size + 1}",
            ).distinct().joinToString(" · ")
            out += TrackChoice(
                groupIndex = gi,
                trackIndex = ti,
                label = name,
                selected = group.isSelected && group.isTrackSelected(ti),
            )
        }
    }
    return out
}

/**
 * Reads every audio stream from the container via [MediaExtractor], independent of ExoPlayer's
 * renderer capabilities. Used when ExoPlayer under-reports multi-audio files.
 */
private fun extractAudioTrackLabels(context: android.content.Context, uri: Uri): List<String> {
    val out = mutableListOf<String>()
    val extractor = MediaExtractor()
    try {
        extractor.setDataSource(context, uri, null)
        for (i in 0 until extractor.trackCount) {
            val format = extractor.getTrackFormat(i)
            val mime = format.getString(MediaFormat.KEY_MIME) ?: continue
            if (!mime.startsWith("audio/")) continue
            val lang = format.getString(MediaFormat.KEY_LANGUAGE)?.takeIf { it.isNotBlank() }
            val channels = if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                "${format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)}ch"
            } else null
            val sampleRate = if (format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                "${format.getInteger(MediaFormat.KEY_SAMPLE_RATE) / 1000}kHz"
            } else null
            val codec = mime.substringAfter('/')
            out += listOfNotNull(
                lang,
                channels,
                sampleRate,
                codec,
                "Audio ${out.size + 1}",
            ).distinct().joinToString(" · ")
        }
    } catch (_: Exception) {
        // Keep ExoPlayer-only list.
    } finally {
        runCatching { extractor.release() }
    }
    return out
}

/**
 * Prefer ExoPlayer groups for selection indices; pad labels from MediaExtractor when it finds more.
 */
private fun mergeExtractorAudioLabels(
    exoChoices: List<TrackChoice>,
    extracted: List<String>,
    tracks: Tracks,
): List<TrackChoice> {
    val audioGroupIndexes = tracks.groups.mapIndexedNotNull { idx, g ->
        if (g.type == C.TRACK_TYPE_AUDIO) idx else null
    }
    if (audioGroupIndexes.isEmpty() && extracted.isEmpty()) return exoChoices
    // One TrackChoice per container audio stream, mapped onto ExoPlayer audio groups in order.
    return extracted.mapIndexed { i, label ->
        val gi = audioGroupIndexes.getOrNull(i) ?: audioGroupIndexes.lastOrNull() ?: 0
        val existing = exoChoices.getOrNull(i)
        TrackChoice(
            groupIndex = existing?.groupIndex ?: gi,
            trackIndex = existing?.trackIndex ?: 0,
            label = if (existing != null && !existing.label.startsWith("Track ")) existing.label else label,
            selected = existing?.selected == true,
        )
    }.ifEmpty { exoChoices }
}

private fun guessSubtitleMime(uri: Uri): String {
    val path = uri.lastPathSegment?.lowercase().orEmpty()
    return when {
        path.endsWith(".srt") -> MimeTypes.APPLICATION_SUBRIP
        path.endsWith(".vtt") -> MimeTypes.TEXT_VTT
        path.endsWith(".ass") || path.endsWith(".ssa") -> MimeTypes.TEXT_SSA
        else -> MimeTypes.APPLICATION_SUBRIP
    }
}

private fun formatMs(ms: Long): String {
    if (ms <= 0L) return "0:00"
    val totalSec = ms / 1000
    val h = totalSec / 3600
    val m = (totalSec % 3600) / 60
    val s = totalSec % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
}
