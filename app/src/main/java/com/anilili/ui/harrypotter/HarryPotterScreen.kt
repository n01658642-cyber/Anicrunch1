package com.anilili.ui.harrypotter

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val HotstarNavy = Color(0xFF0B0F1A)
private val HotstarCard = Color(0xFF151B2E)
private val HotstarPink = Color(0xFFFF2E63)
private val HotstarCyan = Color(0xFF00D4FF)
private val HotstarGold = Color(0xFFD4AF37)

@Composable
fun HarryPotterScreen(
    onBack: () -> Unit,
    onPlayLocal: (title: String, uri: Uri) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var pendingTitle by remember { mutableStateOf<HarryPotterTitle?>(null) }

    val openDoc = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) {
            pendingTitle = null
            return@rememberLauncherForActivityResult
        }
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                uri,
                android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
        }
        val title = pendingTitle?.title ?: "Local video"
        pendingTitle = null
        onPlayLocal(title, uri)
    }

    fun pickFor(title: HarryPotterTitle?) {
        pendingTitle = title
        openDoc.launch(arrayOf("video/*"))
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(HotstarNavy),
        contentPadding = PaddingValues(bottom = 96.dp),
    ) {
        item {
            Row(
                Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Text(
                    "Wizarding World",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                )
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { pickFor(null) }) {
                    Icon(Icons.Default.Folder, contentDescription = "Open file", tint = Color.White)
                }
            }
        }
        item {
            Hero(
                title = HarryPotterCatalog.featured,
                onPlay = { pickFor(HarryPotterCatalog.featured) },
                onOpenFile = { pickFor(null) },
            )
        }
        item {
            Text(
                "All films",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                modifier = Modifier.padding(start = 16.dp, top = 20.dp, bottom = 10.dp),
            )
        }
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(HarryPotterCatalog.films, key = { it.id }) { film ->
                    FilmCard(film = film, onClick = { pickFor(film) })
                }
            }
        }
        item {
            Text(
                "Collection",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                modifier = Modifier.padding(start = 16.dp, top = 24.dp, bottom = 10.dp),
            )
        }
        items(HarryPotterCatalog.films, key = { "row-${it.id}" }) { film ->
            WideFilmRow(film = film, onClick = { pickFor(film) })
        }
        item {
            Text(
                "Play from your own files only. This hub does not stream or download films from the internet.",
                color = Color(0xFF8A93A8),
                fontSize = 11.sp,
                modifier = Modifier.padding(16.dp),
            )
        }
    }
}

@Composable
private fun Hero(
    title: HarryPotterTitle,
    onPlay: () -> Unit,
    onOpenFile: () -> Unit,
) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(360.dp)
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF1A1040),
                        Color(0xFF0B0F1A),
                        HotstarNavy,
                    ),
                ),
            ),
    ) {
        // Decorative rings / premium feel
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .padding(24.dp)
                .size(120.dp)
                .background(
                    Brush.radialGradient(listOf(HotstarPink.copy(alpha = 0.35f), Color.Transparent)),
                    shape = RoundedCornerShape(60.dp),
                ),
        )
        Column(
            Modifier
                .align(Alignment.BottomStart)
                .padding(16.dp),
        ) {
            Text(
                "HARRY POTTER",
                color = HotstarGold,
                fontWeight = FontWeight.Black,
                fontSize = 12.sp,
                letterSpacing = 2.sp,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                title.title,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                "${title.year} · Film ${title.order} of 8 · ${title.tagline}",
                color = Color(0xFFB8C0D4),
                fontSize = 13.sp,
                modifier = Modifier.padding(top = 4.dp),
            )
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
                    shape = RoundedCornerShape(6.dp),
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Play file", fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = onOpenFile,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = HotstarCard,
                        contentColor = Color.White,
                    ),
                    shape = RoundedCornerShape(6.dp),
                ) {
                    Icon(Icons.Default.Folder, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Choose video")
                }
            }
        }
    }
}

@Composable
private fun FilmCard(
    film: HarryPotterTitle,
    onClick: () -> Unit,
) {
    Column(
        Modifier
            .width(128.dp)
            .clickable(onClick = onClick),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(10.dp))
                .background(posterBrush(film.order))
                .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    film.order.toString().padStart(2, '0'),
                    color = Color.White.copy(alpha = 0.9f),
                    fontWeight = FontWeight.Black,
                    fontSize = 28.sp,
                )
                Text("FILM", color = HotstarGold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(40.dp)
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(0.7f)))),
            )
        }
        Text(
            film.title.removePrefix("Harry Potter and the "),
            color = Color(0xFFE8ECF7),
            fontSize = 12.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 6.dp),
        )
        Text("${film.year}", color = Color(0xFF8A93A8), fontSize = 11.sp)
    }
}

@Composable
private fun WideFilmRow(
    film: HarryPotterTitle,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(HotstarCard)
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .width(56.dp)
                .height(80.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(posterBrush(film.order)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                film.order.toString(),
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(film.title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 2)
            Text("${film.year} · ${film.tagline}", color = Color(0xFF8A93A8), fontSize = 12.sp, maxLines = 1)
        }
        Icon(Icons.Default.PlayArrow, contentDescription = "Play", tint = HotstarCyan)
    }
}

private fun posterBrush(order: Int): Brush {
    val tones = listOf(
        listOf(Color(0xFF3D1A78), Color(0xFF1A1040)),
        listOf(Color(0xFF0D4F6C), Color(0xFF082030)),
        listOf(Color(0xFF5C1A1A), Color(0xFF2A0E0E)),
        listOf(Color(0xFF1A4D3A), Color(0xFF0C241C)),
        listOf(Color(0xFF4A1A5C), Color(0xFF1E0A28)),
        listOf(Color(0xFF3A3A12), Color(0xFF1A1A08)),
        listOf(Color(0xFF1A2A5C), Color(0xFF0A1028)),
        listOf(Color(0xFF5C3A12), Color(0xFF241808)),
    )
    val pair = tones[(order - 1).coerceIn(0, tones.lastIndex)]
    return Brush.verticalGradient(pair)
}
