package com.anilili.ui.harrypotter

import androidx.compose.material3.ExperimentalMaterial3Api
import kotlin.OptIn

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.launch

private val Navy = Color(0xFF0B0C10)
private val Card = Color(0xFF161821)
private val Accent = Color(0xFFFF2E63)
private val Gold = Color(0xFFD4AF37)
private val Mute = Color(0xFF9AA3B5)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HarryPotterScreen(
    onBack: () -> Unit,
    onPlayLocal: (title: String, uri: Uri) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val links by HarryPotterLocalStore.links.collectAsState()
    var detail by remember { mutableStateOf<HarryPotterTitle?>(null) }
    var pendingLinkId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) { HarryPotterLocalStore.load(context) }

    val openDoc = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val filmId = pendingLinkId
        pendingLinkId = null
        if (uri == null || filmId == null) return@rememberLauncherForActivityResult
        scope.launch {
            val linked = HarryPotterLocalStore.link(context, filmId, uri)
            val film = HarryPotterCatalog.byId(filmId)
            onPlayLocal(film?.title ?: linked.displayName, uri)
        }
    }

    fun pickFile(filmId: String) {
        pendingLinkId = filmId
        openDoc.launch(arrayOf("video/*"))
    }

    fun playOrPick(film: HarryPotterTitle) {
        val linked = links[film.id]
        if (linked != null) {
            onPlayLocal(film.title, Uri.parse(linked.uri))
        } else {
            pickFile(film.id)
        }
    }

    fun openTrailer(film: HarryPotterTitle) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(film.trailerUrl))
        runCatching { context.startActivity(intent) }
    }

    Box(modifier.fillMaxSize().background(Navy)) {
        LazyColumn(contentPadding = PaddingValues(bottom = 100.dp)) {
            item {
                Row(
                    Modifier.fillMaxWidth().statusBarsPadding().padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = Color.White)
                    }
                    Text("Wizarding World", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = {
                        pendingLinkId = HarryPotterCatalog.featured.id
                        openDoc.launch(arrayOf("video/*"))
                    }) {
                        Icon(Icons.Default.Folder, "Open file", tint = Color.White)
                    }
                }
            }

            item {
                Text("Watchlist", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
            }
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(HarryPotterCatalog.films, key = { it.id }) { film ->
                        PosterCard(
                            film = film,
                            badge = film.order.toString(),
                            onClick = { detail = film },
                        )
                    }
                }
            }

            item {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 22.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Downloads", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                    Spacer(Modifier.weight(1f))
                    Text("${links.size} linked", color = Mute, fontSize = 13.sp)
                }
            }
            item {
                val downloaded = HarryPotterCatalog.films.filter { links.containsKey(it.id) }
                if (downloaded.isEmpty()) {
                    Text(
                        "Link a video file to any film — poster + size show here like Hotstar downloads.",
                        color = Mute,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    )
                } else {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(downloaded, key = { "dl-${it.id}" }) { film ->
                            val link = links.getValue(film.id)
                            DownloadCard(
                                film = film,
                                link = link,
                                onClick = { onPlayLocal(film.title, Uri.parse(link.uri)) },
                                onDetail = { detail = film },
                            )
                        }
                    }
                }
            }

            item {
                Text("All films", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp,
                    modifier = Modifier.padding(horizontal = 16.dp).padding(top = 22.dp, bottom = 8.dp))
            }
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(HarryPotterCatalog.films, key = { "all-${it.id}" }) { film ->
                        PosterCard(
                            film = film,
                            badge = film.order.toString(),
                            onClick = { detail = film },
                            wide = false,
                        )
                    }
                }
            }

            item {
                Text(
                    "Posters & trailers are public metadata. Playback uses only files you choose on this device.",
                    color = Mute,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(16.dp),
                )
            }
        }
    }

    detail?.let { film ->
        FilmDetailSheet(
            film = film,
            linked = links[film.id],
            onDismiss = { detail = null },
            onWatch = {
                detail = null
                playOrPick(film)
            },
            onTrailer = { openTrailer(film) },
            onRelink = {
                detail = null
                pickFile(film.id)
            },
        )
    }
}

@Composable
private fun PosterCard(
    film: HarryPotterTitle,
    badge: String,
    onClick: () -> Unit,
    wide: Boolean = false,
) {
    Column(
        Modifier
            .width(if (wide) 160.dp else 118.dp)
            .clickable(onClick = onClick),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(10.dp))
                .background(Card),
        ) {
            AsyncImage(
                model = film.posterUrl,
                contentDescription = film.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
                    .background(Color.Black.copy(0.65f), RoundedCornerShape(4.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            ) {
                Text(badge, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
        }
        Text(
            film.shortTitle,
            color = Color(0xFFE8ECF7),
            fontSize = 12.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 6.dp),
        )
        Text("${film.year}", color = Mute, fontSize = 11.sp)
    }
}

@Composable
private fun DownloadCard(
    film: HarryPotterTitle,
    link: LinkedLocalFile,
    onClick: () -> Unit,
    onDetail: () -> Unit,
) {
    Column(Modifier.width(200.dp)) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(10.dp))
                .background(Card)
                .clickable(onClick = onClick),
        ) {
            AsyncImage(
                model = film.backdropUrl,
                contentDescription = film.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(0.8f))))
                    .padding(8.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.PlayArrow, null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(film.order.toString(), color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
        Text(
            film.title,
            color = Color.White,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 6.dp).clickable(onClick = onDetail),
        )
        val meta = listOfNotNull(
            link.durationLabel.takeIf { it.isNotBlank() } ?: film.runtimeLabel,
            link.sizeLabel.takeIf { link.sizeBytes > 0 },
        ).joinToString(" · ")
        Text(meta, color = Mute, fontSize = 11.sp)
    }
}

@Composable
private fun FilmDetailSheet(
    film: HarryPotterTitle,
    linked: LinkedLocalFile?,
    onDismiss: () -> Unit,
    onWatch: () -> Unit,
    onTrailer: () -> Unit,
    onRelink: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Navy,
        scrimColor = Color.Black.copy(0.7f),
    ) {
        Column(Modifier.fillMaxWidth().padding(bottom = 28.dp)) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(220.dp),
            ) {
                AsyncImage(
                    model = film.backdropUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Navy.copy(0.4f), Navy),
                            ),
                        ),
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
                ) {
                    Icon(Icons.Default.Close, null, tint = Color.White)
                }
            }

            Column(Modifier.padding(horizontal = 16.dp)) {
                Text(
                    "Harry Potter",
                    color = Gold,
                    fontWeight = FontWeight.Black,
                    fontSize = 13.sp,
                    letterSpacing = 1.sp,
                )
                Text(
                    film.shortTitle,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 24.sp,
                    modifier = Modifier.padding(top = 2.dp),
                )
                Text(
                    "IMDb ${film.imdbRating}",
                    color = Color(0xFFFFC107),
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(top = 4.dp),
                )
                Text(
                    "${film.year}  ·  ${film.certification}  ·  ${film.runtimeLabel}  ·  Film ${film.order}/8",
                    color = Mute,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(top = 4.dp),
                )

                Button(
                    onClick = onWatch,
                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp).height(50.dp),
                    shape = RoundedCornerShape(28.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFE8EAF0),
                        contentColor = Color.Black,
                    ),
                ) {
                    Icon(Icons.Default.PlayArrow, null)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (linked != null) "Watch Now" else "Watch Now · choose file",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                    )
                }

                Button(
                    onClick = onTrailer,
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp).height(46.dp),
                    shape = RoundedCornerShape(28.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Card,
                        contentColor = Color.White,
                    ),
                ) {
                    Icon(Icons.Outlined.Movie, null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Watch Trailer", fontWeight = FontWeight.SemiBold)
                }

                Text(
                    film.genres.joinToString("  |  "),
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(top = 16.dp),
                )
                Text(
                    film.overview,
                    color = Mute,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(top = 8.dp),
                    lineHeight = 20.sp,
                )

                if (linked != null) {
                    Text(
                        "Linked: ${linked.displayName} · ${linked.sizeLabel}",
                        color = Color(0xFF7DDEA5),
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 12.dp),
                    )
                }

                Row(
                    Modifier.fillMaxWidth().padding(top = 18.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    ActionChip(Icons.Default.Folder, if (linked != null) "Change file" else "Add file", onRelink)
                    ActionChip(Icons.Default.Download, if (linked != null) "Linked" else "Local only", onRelink)
                    ActionChip(Icons.Default.Share, "Trailer", onTrailer)
                    ActionChip(Icons.Outlined.FavoriteBorder, "List", onWatch)
                }
            }
        }
    }
}

@Composable
private fun ActionChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(8.dp),
    ) {
        Box(
            Modifier
                .size(40.dp)
                .border(1.dp, Color.White.copy(0.2f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, tint = Color.White, modifier = Modifier.size(20.dp))
        }
        Text(label, color = Mute, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
    }
}
