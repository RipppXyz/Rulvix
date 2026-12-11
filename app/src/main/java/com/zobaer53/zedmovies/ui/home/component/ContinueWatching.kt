package com.zobaer53.zedmovies.ui.home.component

import com.zobaer53.zedmovies.ui.component.liquidGlass
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zobaer53.zedmovies.R
import com.zobaer53.zedmovies.data.recent.RecentEntry
import com.zobaer53.zedmovies.ui.component.pressScale
import com.zobaer53.zedmovies.ui.designsystem.component.ZedMoviesNetworkImage
import com.zobaer53.zedmovies.ui.designsystem.theme.zedMoviesTheme

/**
 * Baris "Lanjut nonton" di home: judul yang terakhir dibuka di pemutar, terbaru di kiri.
 * Ketuk = buka lagi di pemutar (serial: daftar episode di musim terakhir). Tanda silang kecil di
 * pojok kanan atas = hapus dari daftar.
 */
@Composable
internal fun ContinueWatchingRow(
    items: List<RecentEntry>,
    onOpen: (RecentEntry) -> Unit,
    onRemove: (RecentEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(horizontal = 16.dp)
    ) {
        items(items, key = { (if (it.isTv) "t" else "m") + it.id }) { entry ->
            Box(modifier = Modifier.animateItem()) {
                ContinueCard(entry = entry, onOpen = { onOpen(entry) }, onRemove = { onRemove(entry) })
            }
        }
    }
}

@Composable
private fun ContinueCard(entry: RecentEntry, onOpen: () -> Unit, onRemove: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = Modifier
            .width(110.dp)
            .aspectRatio(0.67f)
            .pressScale(onOpen)
            .clip(shape)
            .background(zedMoviesTheme.colors.primaryVariant)
            .liquidGlass(shape)
    ) {
        ZedMoviesNetworkImage(
            modifier = Modifier.fillMaxSize(),
            model = entry.poster,
            contentDescription = entry.title
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.88f))))
                .padding(start = 8.dp, end = 8.dp, top = 26.dp, bottom = 8.dp)
        ) {
            Column {
                Text(
                    text = entry.title,
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (entry.isTv) stringResource(R.string.label_tv) else stringResource(R.string.label_movie),
                    color = zedMoviesTheme.colors.accent,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
        // Tombol hapus: lingkaran kecil dengan tanda silang dari teks (gak butuh ikon baru).
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(6.dp)
                .size(26.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.62f))
                .clickable(onClick = onRemove)
        ) {
            Text(text = "\u2715", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
}
