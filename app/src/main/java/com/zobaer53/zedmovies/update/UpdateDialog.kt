package com.zobaer53.zedmovies.update

import com.zobaer53.zedmovies.ui.component.liquidGlass
import com.zobaer53.zedmovies.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.zobaer53.zedmovies.ui.designsystem.theme.zedMoviesTheme

/** Dialog update, gayanya ngikut tema app. Dipasang sekali di activity utama. */
@Composable
fun UpdateDialog(viewModel: UpdateViewModel = hiltViewModel()) {
    LifecycleEventEffect(Lifecycle.Event.ON_START) { viewModel.onForeground() }
    val state by viewModel.state.collectAsState()
    val info = state.info ?: return
    if (state.phase == UpdatePhase.Hidden) return
    val version = "v${info.versionName}"

    // Dialog ini dipasang di luar tema app, jadi bungkus pakai tema sendiri.
    zedMoviesTheme {
        when (state.phase) {
            UpdatePhase.Hidden -> Unit

            UpdatePhase.Offer -> UpdateCard(
                title = stringResource(R.string.upd_dlg_available_title),
                badge = version,
                onDismiss = viewModel::onLater,
                primary = stringResource(R.string.upd_btn_update) to viewModel::onUpdate,
                secondary = stringResource(R.string.upd_btn_later) to viewModel::onLater
            ) {
                NotesList(info.notes)
                Text(
                    text = stringResource(R.string.upd_remind_note),
                    style = zedMoviesTheme.typography.regular.h6,
                    color = zedMoviesTheme.colors.textSecondary,
                    modifier = Modifier.padding(top = 12.dp)
                )
            }

            UpdatePhase.Downloading -> UpdateCard(
                title = stringResource(R.string.upd_downloading_title, version),
                onDismiss = {},
                secondary = stringResource(R.string.upd_btn_cancel) to viewModel::onCancelDownload
            ) {
                LinearProgressIndicator(
                    progress = { state.progress },
                    color = zedMoviesTheme.colors.accent,
                    trackColor = zedMoviesTheme.colors.accentContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(50))
                )
                Text(
                    text = "${(state.progress * 100).toInt()}%",
                    style = zedMoviesTheme.typography.medium.h5,
                    color = zedMoviesTheme.colors.textSecondary,
                    modifier = Modifier.padding(top = 10.dp)
                )
            }

            UpdatePhase.NeedPermission -> UpdateCard(
                title = stringResource(R.string.upd_perm_title),
                onDismiss = viewModel::onLater,
                primary = stringResource(R.string.upd_btn_update) to viewModel::onUpdate,
                secondary = stringResource(R.string.upd_btn_later) to viewModel::onLater
            ) {
                BodyText(stringResource(R.string.upd_perm_body))
            }

            UpdatePhase.Failed -> UpdateCard(
                title = stringResource(R.string.upd_failed_title),
                onDismiss = viewModel::onLater,
                primary = stringResource(R.string.retry) to viewModel::onUpdate,
                secondary = stringResource(R.string.upd_btn_later) to viewModel::onLater
            ) {
                BodyText(stringResource(R.string.upd_failed_body))
            }

            UpdatePhase.Ready -> UpdateCard(
                title = stringResource(R.string.upd_ready_title),
                onDismiss = viewModel::onLater,
                primary = stringResource(R.string.upd_btn_install) to viewModel::onUpdate,
                secondary = stringResource(R.string.upd_btn_close) to viewModel::onLater
            ) {
                BodyText(stringResource(R.string.upd_ready_body))
            }
        }
    }
}

@Composable
private fun UpdateCard(
    title: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    badge: String? = null,
    primary: Pair<String, () -> Unit>? = null,
    secondary: Pair<String, () -> Unit>? = null,
    content: @Composable () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        val shape = RoundedCornerShape(28.dp)
        Column(
            modifier = modifier
                .fillMaxWidth()
                .clip(shape)
                .background(zedMoviesTheme.colors.primaryVariant)
                .liquidGlass(shape)
                .padding(22.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(width = 5.dp, height = 24.dp)
                        .clip(RoundedCornerShape(50))
                        .background(zedMoviesTheme.colors.accent)
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = title,
                    style = zedMoviesTheme.typography.semiBold.h2,
                    color = zedMoviesTheme.colors.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                if (badge != null) {
                    Text(
                        text = badge,
                        style = zedMoviesTheme.typography.semiBold.h5,
                        color = zedMoviesTheme.colors.accent,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(zedMoviesTheme.colors.accentContainer)
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }
            Column(modifier = Modifier.padding(top = 16.dp)) { content() }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 22.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                secondary?.let { (label, action) ->
                    Text(
                        text = label,
                        style = zedMoviesTheme.typography.semiBold.h4,
                        color = zedMoviesTheme.colors.textSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = action)
                            .padding(horizontal = 18.dp, vertical = 10.dp)
                    )
                }
                primary?.let { (label, action) ->
                    Text(
                        text = label,
                        style = zedMoviesTheme.typography.semiBold.h4,
                        color = zedMoviesTheme.colors.textOnMedia,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .padding(start = 6.dp)
                            .clip(RoundedCornerShape(50))
                            .background(zedMoviesTheme.colors.accent)
                            .clickable(onClick = action)
                            .padding(horizontal = 26.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}

/** Isi catatan rilis, satu baris = satu poin. */
@Composable
private fun NotesList(notes: String) {
    val lines = notes.lines().map { it.trim().trimStart('-', '*', ' ') }.filter { it.isNotEmpty() }
    Text(
        text = stringResource(R.string.upd_whats_new),
        style = zedMoviesTheme.typography.semiBold.h4,
        color = zedMoviesTheme.colors.textPrimary
    )
    Column(
        modifier = Modifier
            .padding(top = 10.dp)
            .heightIn(max = 220.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (lines.isEmpty()) {
            BodyText(stringResource(R.string.upd_default_note))
        } else {
            lines.forEach { line ->
                Row {
                    Box(
                        modifier = Modifier
                            .padding(top = 7.dp, end = 10.dp)
                            .size(6.dp)
                            .clip(RoundedCornerShape(50))
                            .background(zedMoviesTheme.colors.accent)
                    )
                    Text(
                        text = line,
                        style = zedMoviesTheme.typography.regular.h5,
                        color = zedMoviesTheme.colors.textSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun BodyText(text: String) {
    Text(
        text = text,
        style = zedMoviesTheme.typography.regular.h4,
        color = zedMoviesTheme.colors.textSecondary
    )
}
