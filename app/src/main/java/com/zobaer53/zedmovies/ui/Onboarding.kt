package com.zobaer53.zedmovies.ui

import android.content.Context
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.zobaer53.zedmovies.R
import com.zobaer53.zedmovies.ui.component.redGlow
import com.zobaer53.zedmovies.ui.designsystem.theme.zedMoviesTheme
import kotlinx.coroutines.launch

/** Onboarding 3 slide, tampil sekali setelah app pertama kali dibuka. */
object Onboarding {
    private const val File = "rulvix_prefs"
    private const val Key = "onboarded"

    fun isDone(context: Context): Boolean =
        runCatching { context.applicationContext.getSharedPreferences(File, Context.MODE_PRIVATE).getBoolean(Key, false) }
            .getOrDefault(true) // kalau penyimpanan error, jangan paksa user lihat terus

    fun markDone(context: Context) {
        runCatching {
            context.applicationContext.getSharedPreferences(File, Context.MODE_PRIVATE).edit().putBoolean(Key, true).apply()
        }
    }
}

private data class Slide(@DrawableRes val icon: Int, @StringRes val title: Int, @StringRes val body: Int)

private val Slides = listOf(
    Slide(R.drawable.ic_film, R.string.onb1_title, R.string.onb1_body),
    Slide(R.drawable.ic_tv, R.string.onb2_title, R.string.onb2_body),
    Slide(R.drawable.ic_football, R.string.onb3_title, R.string.onb3_body)
)

@Composable
fun OnboardingScreen(onDone: () -> Unit) {
    zedMoviesTheme {
        val pager = rememberPagerState(pageCount = { Slides.size })
        val scope = rememberCoroutineScope()
        val last = pager.currentPage == Slides.lastIndex
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(zedMoviesTheme.colors.primary)
                .redGlow(zedMoviesTheme.colors.accent)
                .safeDrawingPadding()
        ) {
            Text(
                text = stringResource(R.string.onb_skip),
                style = zedMoviesTheme.typography.medium.h4,
                color = zedMoviesTheme.colors.textSecondary,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onDone)
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            )
            HorizontalPager(state = pager, modifier = Modifier.fillMaxSize()) { page ->
                val slide = Slides[page]
                Column(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 36.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(120.dp)
                            .clip(CircleShape)
                            .background(zedMoviesTheme.colors.accentContainer)
                    ) {
                        Icon(
                            painter = painterResource(slide.icon),
                            contentDescription = null,
                            tint = zedMoviesTheme.colors.accent,
                            modifier = Modifier.size(56.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(32.dp))
                    Text(
                        text = stringResource(slide.title),
                        style = zedMoviesTheme.typography.semiBold.h1,
                        color = zedMoviesTheme.colors.textPrimary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = stringResource(slide.body),
                        style = zedMoviesTheme.typography.regular.h4,
                        color = zedMoviesTheme.colors.textSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    repeat(Slides.size) { index ->
                        val selected = pager.currentPage == index
                        val w by animateDpAsState(if (selected) 22.dp else 6.dp, label = "onbDot")
                        val c by animateColorAsState(
                            if (selected) zedMoviesTheme.colors.accent else zedMoviesTheme.colors.textSecondary.copy(alpha = 0.4f),
                            label = "onbDotColor"
                        )
                        Box(modifier = Modifier.height(6.dp).size(width = w, height = 6.dp).clip(CircleShape).background(c))
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
                Text(
                    text = stringResource(if (last) R.string.onb_start else R.string.onb_next),
                    style = zedMoviesTheme.typography.semiBold.h3,
                    color = zedMoviesTheme.colors.primary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(50))
                        .background(zedMoviesTheme.colors.accent)
                        .clickable {
                            if (last) onDone() else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) }
                        }
                        .padding(vertical = 14.dp)
                )
            }
        }
    }
}
