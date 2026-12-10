package com.zobaer53.zedmovies.ui.component

import com.zobaer53.zedmovies.R
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zobaer53.zedmovies.ui.designsystem.component.ZedMoviesNetworkImage
import com.zobaer53.zedmovies.ui.designsystem.theme.zedMoviesTheme

private val CardShape = RoundedCornerShape(16.dp)

/**
 * Kartu 2 kolom di halaman Movies dan TV Show: poster lebar, judul, titik tiga (menu wishlist),
 * lalu label umur + genre. Label umur dibaca dari data bawaan APK (tanpa internet).
 */
@Composable
fun BrowseGridCard(
    item: PosterItem,
    isTv: Boolean,
    saved: Boolean,
    onClick: () -> Unit,
    onToggleWishlist: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val age = remember(item.id, isTv) { AgeRatings.label(context, isTv, item.id) }
    val genres = item.genres.take(2).map { stringResource(id = it.nameResourceId) }
    var menuOpen by remember { mutableStateOf(false) }

    Column(modifier = modifier.pressScale(onClick)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.2f)
                .clip(CardShape)
                .background(zedMoviesTheme.colors.primaryVariant)
        ) {
            ZedMoviesNetworkImage(
                modifier = Modifier.fillMaxSize(),
                model = item.posterPath,
                contentDescription = item.title
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.Top) {
            Text(
                modifier = Modifier.weight(1f),
                text = item.title,
                style = zedMoviesTheme.typography.semiBold.h5,
                color = zedMoviesTheme.colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Box {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { menuOpen = true },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "⋮",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = zedMoviesTheme.colors.textSecondary
                    )
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text(stringResource(if (saved) R.string.wishlist_item_remove else R.string.wishlist_item_add)) },
                        onClick = {
                            menuOpen = false
                            onToggleWishlist()
                        }
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (age != null) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .border(1.dp, zedMoviesTheme.colors.textSecondary.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = age,
                        style = zedMoviesTheme.typography.medium.h7,
                        color = zedMoviesTheme.colors.textPrimary,
                        maxLines = 1
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = genres.joinToString(" • ") { it.replaceFirstChar { c -> c.uppercase() } },
                style = zedMoviesTheme.typography.medium.h7,
                color = zedMoviesTheme.colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
