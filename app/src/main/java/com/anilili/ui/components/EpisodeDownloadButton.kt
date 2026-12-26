package com.anilili.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.anilili.playback.EpisodeDownloadStage
import com.anilili.playback.EpisodeDownloadUi
import com.anilili.ui.adaptive.focusFill
import com.anilili.ui.adaptive.rememberFocusFill

/** What a press on an episode's download control should do, given what that episode already has. */
enum class EpisodeDownloadAction {
    WAIT,
    START,
    RETRY,
    CANCEL,
    REMOVE,
}

fun episodeDownloadAction(state: EpisodeDownloadUi?, pending: Boolean): EpisodeDownloadAction = when {
    pending -> EpisodeDownloadAction.WAIT
    state == null -> EpisodeDownloadAction.START
    state.stage == EpisodeDownloadStage.FAILED -> EpisodeDownloadAction.RETRY
    state.stage == EpisodeDownloadStage.SAVED -> EpisodeDownloadAction.REMOVE
    else -> EpisodeDownloadAction.CANCEL
}

/**
 * Download control on an episode row.
 *
 * Default tint is the theme primary so the arrow stays readable on both classic and dark shells.
 * Pass [iconTint] on pure-black screens (Crunchyroll) when primary is too low-contrast.
 */
@Composable
fun EpisodeDownloadButton(
    state: EpisodeDownloadUi?,
    pending: Boolean,
    onAction: (EpisodeDownloadAction) -> Unit,
    modifier: Modifier = Modifier,
    iconSize: Dp = 22.dp,
    iconTint: Color? = null,
) {
    val action = episodeDownloadAction(state, pending)
    val colors = MaterialTheme.colorScheme
    val fill = rememberFocusFill()
    val startTint = iconTint ?: colors.primary
    val mutedTint = iconTint ?: colors.onSurface
    IconButton(
        colors = fill.iconButtonColors(),
        onClick = { if (action != EpisodeDownloadAction.WAIT) onAction(action) },
        modifier = modifier.focusFill(fill, CircleShape),
    ) {
        when (action) {
            EpisodeDownloadAction.WAIT -> CircularProgressIndicator(
                modifier = Modifier.size(iconSize),
                strokeWidth = 2.dp,
                color = fill.content(startTint),
            )

            EpisodeDownloadAction.START -> Icon(
                imageVector = Icons.Default.Download,
                contentDescription = "Download episode",
                tint = fill.content(startTint),
                modifier = Modifier.size(iconSize),
            )

            EpisodeDownloadAction.RETRY -> Icon(
                imageVector = Icons.Default.ErrorOutline,
                contentDescription = "Download failed, try again",
                tint = fill.content(colors.error),
                modifier = Modifier.size(iconSize),
            )

            EpisodeDownloadAction.REMOVE -> Icon(
                imageVector = Icons.Default.DownloadDone,
                contentDescription = "Downloaded — remove from this device",
                tint = fill.content(startTint),
                modifier = Modifier.size(iconSize),
            )

            EpisodeDownloadAction.CANCEL -> Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(iconSize + 6.dp),
            ) {
                val progress = state?.progress
                if (progress != null) {
                    CircularProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.size(iconSize + 6.dp),
                        strokeWidth = 2.dp,
                        color = fill.content(startTint),
                    )
                } else {
                    CircularProgressIndicator(
                        modifier = Modifier.size(iconSize + 6.dp),
                        strokeWidth = 2.dp,
                        color = fill.content(startTint),
                    )
                }
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Cancel download",
                    tint = fill.content(mutedTint),
                    modifier = Modifier.size(iconSize - 6.dp),
                )
            }
        }
    }
}
