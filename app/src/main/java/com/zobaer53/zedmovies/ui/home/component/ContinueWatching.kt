package com.zobaer53.zedmovies.ui.home.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zobaer53.zedmovies.R
import com.zobaer53.zedmovies.data.recent.RecentEntry
import com.zobaer53.zedmovies.ui.component.pressScale
import com.zobaer53.zedmovies.ui.designsystem.component.ZedMoviesNetworkImage
import com.zobaer53.zedmovies.ui.designsystem.theme.zedMoviesTheme

private val CardWidth = 110.dp

/**
 * Baris "Lanjut nonton" ala Netflix: poster dengan tombol play di tengah, garis progres di bawahnya,
 * lalu tombol info (i) dan titik tiga (hapus dari daftar). Ketuk poster = buka lagi di pemutar,
 * (i) = halaman detail. Garis merah = progres dari data lanjut-nonton situs (kosong kalau belum dilaporkan).
 */
@Composable
internal fun ContinueWatchingRow(
    items: List<RecentEntry>,
    onOpen: (RecentEntry) -> Unit,
    onInfo: (RecentEntry) -> Unit,
    onRemove: (RecentEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = 12.dp)
    ) {
        items(items, key = { (if (it.isTv) "t" else "m") + it.id }) { entry ->
            Box(modifier = Modifier.animateItem()) {
                ContinueCard(
                    entry = entry,
                    onOpen = { onOpen(entry) },
                    onInfo = { onInfo(entry) },
                    onRemove = { onRemove(entry) }
                )
            }
        }
    }
}

@Composable
private fun ContinueCard(entry: RecentEntry, onOpen: () -> Unit, onInfo: () -> Unit, onRemove: () -> Unit) {
    val shape = RoundedCornerShape(8.dp)
    Column(
        modifier = Modifier
            .width(CardWidth)
            .clip(shape)
            .background(zedMoviesTheme.colors.primaryVariant)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.714f)
                .pressScale(onOpen),
            contentAlignment = Alignment.Center
        ) {
            ZedMoviesNetworkImage(
                modifier = Modifier.fillMaxSize(),
                model = entry.poster,
                contentDescription = entry.title
            )
            // Tombol play bulat di tengah poster.
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.4f))
                    .border(2.dp, Color.White, CircleShape)
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_play),
                    contentDescription = entry.title,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        // Jalur progres (abu-abu).
        Box(
            modifier = Modifier
                .padding(start = 6.dp, end = 6.dp, top = 8.dp)
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Color.White.copy(alpha = 0.35f))
        ) {
            if (entry.progress > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(entry.progress.coerceIn(0.03f, 1f))
                        .background(Color(0xFFE50914))
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            // Tombol info: lingkaran putih dengan huruf "i".
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .border(2.dp, Color.White, CircleShape)
                    .clickable(onClick = onInfo)
            ) {
                Text(text = "i", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
            Box(
                modifier = Modifier
                    .padding(horizontal = 10.dp)
                    .width(1.dp)
                    .height(22.dp)
                    .background(Color.White.copy(alpha = 0.3f))
            )
            var menuOpen by remember { mutableStateOf(false) }
            Box {
                Column(
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .clickable { menuOpen = true }
                        .padding(vertical = 5.dp)
                ) {
                    repeat(3) {
                        Box(modifier = Modifier.size(4.dp).clip(CircleShape).background(Color.White))
                    }
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text(text = stringResource(id = R.string.continue_remove)) },
                        onClick = {
                            menuOpen = false
                            onRemove()
                        }
                    )
                }
            }
        }
    }
}
