package com.zobaer53.zedmovies.ui.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.zobaer53.zedmovies.navigation.TopLevelDestination
import com.zobaer53.zedmovies.ui.designsystem.theme.zedMoviesTheme

/**
 * Floating rounded bar: every tab keeps its label, the selected one turns red and its icon
 * pops up with a spring.
 */
@Composable
fun zedMoviesBottomBar(
    destinations: Array<TopLevelDestination>,
    currentDestination: TopLevelDestination,
    onNavigateToDestination: (TopLevelDestination) -> Unit,
    modifier: Modifier = Modifier,
    color: Color = zedMoviesTheme.colors.primary
) {
    val shape = RoundedCornerShape(34.dp)
    // Surface transparan: yang kelihatan cuma pil yang melayang, bukan bar penuh di bawah.
    Surface(modifier = modifier, color = Color.Transparent) {
        Box(
            modifier = Modifier
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
                )
                .padding(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(elevation = 14.dp, shape = shape, ambientColor = Color.Black, spotColor = Color.Black)
                    .clip(shape)
                    .background(zedMoviesTheme.colors.primaryVariant.copy(alpha = 0.96f))
                    .border(
                        BorderStroke(1.dp, zedMoviesTheme.colors.textSecondary.copy(alpha = 0.14f)),
                        shape
                    )
                    .padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                destinations.forEach { destination ->
                    BottomBarItem(
                        destination = destination,
                        selected = destination == currentDestination,
                        onClick = { onNavigateToDestination(destination) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun BottomBarItem(
    destination: TopLevelDestination,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tint by animateColorAsState(
        targetValue = if (selected) zedMoviesTheme.colors.accent else zedMoviesTheme.colors.textSecondary,
        animationSpec = tween(220),
        label = "tabTint"
    )
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.14f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "tabScale"
    )
    val indicator by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = tween(220),
        label = "tabIndicator"
    )
    val label = stringResource(id = destination.textResourceId)
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Garis merah di atas tab yang aktif.
        Box(
            modifier = Modifier
                .padding(bottom = 6.dp)
                .size(width = 26.dp, height = 3.dp)
                .clip(RoundedCornerShape(50))
                .background(zedMoviesTheme.colors.accent.copy(alpha = indicator))
        )
        Icon(
            painter = painterResource(id = destination.iconResourceId),
            contentDescription = label,
            tint = tint,
            modifier = Modifier
                .size(30.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
        )
        Text(
            text = label,
            color = tint,
            style = zedMoviesTheme.typography.medium.h6,
            maxLines = 1,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}
