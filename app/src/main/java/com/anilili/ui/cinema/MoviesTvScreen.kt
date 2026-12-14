package com.anilili.ui.cinema

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.anilili.data.model.Media
import com.anilili.ui.UiState

private val NetRed = Color(0xFFE50914)
private val NetBlack = Color(0xFF141414)
private val NetCard = Color(0xFF1F1F1F)

@Composable
fun MoviesTvScreen(
    onTitleClick: (Int) -> Unit,
    onPlay: (Int) -> Unit,
    onOpenDownloads: () -> Unit = {},
    onHarryPotterClick: () -> Unit = {},
    modifier: Modifier = Modifier,
    vm: MoviesTvViewModel = viewModel(),
) {
    val state by vm.state.collectAsState()
    val refreshing by vm.refreshing.collectAsState()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(NetBlack),
    ) {
        when (val s = state) {
            is UiState.Loading -> {
                CircularProgressIndicator(
                    color = NetRed,
                    modifier = Modifier.align(Alignment.Center),
                )
            }
            is UiState.Error -> {
                Column(
                    Modifier.align(Alignment.Center).padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(s.failure.message, color = Color.White)
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = { vm.load(force = true) },
                        colors = ButtonDefaults.buttonColors(containerColor = NetRed),
                    ) { Text("Retry") }
                }
            }
            is UiState.Success -> {
                val data = s.data
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 96.dp),
                ) {
                    item {
                        CinemaTopBar(
                            onRefresh = { vm.load(force = true) },
                            onOpenDownloads = onOpenDownloads,
                            refreshing = refreshing,
                        )
                    }
                    item {
                        androidx.compose.material3.TextButton(
                            onClick = onHarryPotterClick,
                            modifier = Modifier.padding(horizontal = 12.dp),
                        ) {
                            Text("✦  Wizarding World · Harry Potter collection", color = Color(0xFFD4AF37))
                        }
                    }
                    item {
                        data.featured?.let { featured ->
                            CinemaHero(
                                media = featured,
                                onPlay = { onPlay(featured.id) },
                                onInfo = { onTitleClick(featured.id) },
                            )
                        }
                    }
                    item { CinemaRow("Movies", data.movies, onTitleClick) }
                    item { CinemaRow("TV Series", data.series, onTitleClick) }
                    item { CinemaRow("Web Series (ONA)", data.webSeries, onTitleClick) }
                    item { CinemaRow("Top Rated Movies", data.topMovies, onTitleClick) }
                    item { CinemaRow("Trending Now", data.trending, onTitleClick) }
                    item {
                        Text(
                            "Stream and download from the same providers as the rest of the app. " +
                                "This is not the official Netflix service.",
                            color = Color.Gray,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 20.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CinemaTopBar(
    onRefresh: () -> Unit,
    onOpenDownloads: () -> Unit,
    refreshing: Boolean,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            "ANIME",
            color = NetRed,
            fontWeight = FontWeight.Black,
            fontSize = 22.sp,
            letterSpacing = 1.sp,
        )
        Spacer(Modifier.width(12.dp))
        Text("Movies & TV", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
        Spacer(Modifier.weight(1f))
        IconButton(onClick = onOpenDownloads) {
            Icon(Icons.Default.Download, contentDescription = "Downloads", tint = Color.White)
        }
        IconButton(onClick = onRefresh, enabled = !refreshing) {
            Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = Color.White)
        }
    }
}

@Composable
private fun CinemaHero(
    media: Media,
    onPlay: () -> Unit,
    onInfo: () -> Unit,
) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(420.dp)
            .clickable(onClick = onInfo),
    ) {
        AsyncImage(
            model = media.bannerImage ?: media.coverImage.extraLarge ?: media.coverImage.large,
            contentDescription = media.title.preferred,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Transparent, NetBlack.copy(alpha = 0.85f), NetBlack),
                    ),
                ),
        )
        Column(
            Modifier
                .align(Alignment.BottomStart)
                .padding(16.dp),
        ) {
            Text(
                media.title.preferred,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 26.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            val meta = listOfNotNull(
                media.format,
                media.averageScore?.let { "${it}% match" },
                media.seasonYear?.toString(),
            ).joinToString(" · ")
            if (meta.isNotBlank()) {
                Text(meta, color = Color(0xFFB3B3B3), fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
            }
            media.description?.let { desc ->
                Text(
                    desc.replace(Regex("<[^>]+>"), ""),
                    color = Color(0xFFD2D2D2),
                    fontSize = 13.sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            Row(
                Modifier.padding(top = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onPlay,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Color.Black,
                    ),
                    shape = RoundedCornerShape(4.dp),
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Play", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onInfo,
                    shape = RoundedCornerShape(4.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                ) {
                    Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("More Info")
                }
            }
        }
    }
}

@Composable
private fun CinemaRow(
    title: String,
    items: List<Media>,
    onTitleClick: (Int) -> Unit,
) {
    if (items.isEmpty()) return
    Column(Modifier.padding(top = 18.dp)) {
        Text(
            title,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 17.sp,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(items, key = { it.id }) { media ->
                CinemaPoster(media = media, onClick = { onTitleClick(media.id) })
            }
        }
    }
}

@Composable
private fun CinemaPoster(
    media: Media,
    onClick: () -> Unit,
) {
    Column(
        Modifier
            .width(120.dp)
            .clickable(onClick = onClick),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(6.dp))
                .background(NetCard),
        ) {
            AsyncImage(
                model = media.coverImage.extraLarge ?: media.coverImage.large,
                contentDescription = media.title.preferred,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            media.format?.takeIf { it.isNotBlank() }?.let { fmt ->
                Text(
                    fmt,
                    color = Color.White,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .background(NetRed.copy(alpha = 0.9f), RoundedCornerShape(3.dp))
                        .padding(horizontal = 5.dp, vertical = 2.dp),
                )
            }
        }
        Text(
            media.title.preferred,
            color = Color(0xFFE5E5E5),
            fontSize = 12.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 6.dp, start = 2.dp, end = 2.dp),
        )
    }
}
