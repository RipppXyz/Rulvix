package com.zobaer53.zedmovies.ui.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.zobaer53.zedmovies.BuildConfig
import com.zobaer53.zedmovies.R
import com.zobaer53.zedmovies.ui.component.redGlow
import com.zobaer53.zedmovies.ui.designsystem.theme.ThemeSettings
import com.zobaer53.zedmovies.ui.designsystem.theme.zedMoviesTheme
import com.zobaer53.zedmovies.update.LocalUpdateViewModel
import com.zobaer53.zedmovies.update.ManualCheck
import com.zobaer53.zedmovies.update.UpdateChecker
import kotlinx.coroutines.flow.MutableStateFlow

private const val DefaultRepo = "RipppXyz/Rulvix"

private data class AppInfo(
    val versionName: String,
    val versionCode: Long,
    val repo: String,
    val device: String,
    val android: String,
    val abi: String
)

private fun readInfo(context: Context): AppInfo {
    val versionName = (
        try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        } catch (e: Exception) {
            null
        }
        ) ?: "-"
    val code = UpdateChecker.installedVersionCode(context).takeIf { it != Long.MAX_VALUE } ?: 0L
    val maker = Build.MANUFACTURER.orEmpty().replaceFirstChar { it.uppercase() }
    return AppInfo(
        versionName = versionName,
        versionCode = code,
        repo = BuildConfig.UPDATE_REPO.ifBlank { DefaultRepo },
        device = "$maker ${Build.MODEL}".trim(),
        android = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
        abi = Build.SUPPORTED_ABIS.firstOrNull() ?: "-"
    )
}

private fun openLink(context: Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (e: Exception) {
        // gak ada browser: diem aja
    }
}

@Composable
internal fun SettingsRoute(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val info = remember { readInfo(context) }
    val updateViewModel = LocalUpdateViewModel.current
    val idle = remember { MutableStateFlow<ManualCheck>(ManualCheck.Idle) }
    val check by (updateViewModel?.manual ?: idle).collectAsState()
    val repoUrl = "https://github.com/${info.repo}"
    val owner = info.repo.substringBefore('/')

    Surface(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .redGlow(zedMoviesTheme.colors.accent)
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)
                )
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            Text(
                text = stringResource(R.string.settings),
                style = zedMoviesTheme.typography.semiBold.h1,
                color = zedMoviesTheme.colors.textPrimary,
                modifier = Modifier.padding(top = 20.dp, bottom = 16.dp)
            )

            UpdateCard(
                info = info,
                check = check,
                onCheck = { updateViewModel?.checkNow() },
                onShowOffer = { available -> updateViewModel?.showOffer(available) },
                enabled = updateViewModel != null
            )

            Section(title = "Tampilan") {
                SwitchRow(
                    label = stringResource(R.string.amoled_title),
                    hint = stringResource(R.string.amoled_desc),
                    checked = ThemeSettings.amoled,
                    onCheckedChange = { ThemeSettings.setAmoled(context, it) }
                )
            }

            Section(title = "Aplikasi") {
                InfoRow("Versi", info.versionName)
                InfoRow("Nomor build", info.versionCode.toString())
                InfoRow("Paket", context.packageName)
            }

            Section(title = "Perangkat") {
                InfoRow("HP", info.device)
                InfoRow("Sistem", info.android)
                InfoRow("Arsitektur", info.abi)
            }

            Section(title = "Developer dan proyek") {
                InfoRow("Developer", owner)
                LinkRow("Repo GitHub", info.repo) { openLink(context, repoUrl) }
                LinkRow("Semua rilis", "Download versi lama atau baru") { openLink(context, "$repoUrl/releases") }
                InfoRow("Lisensi", "Apache 2.0, fork dari NoFlix")
            }

            Section(title = "Catatan") {
                Text(
                    text = "Data judul, poster, dan aktor dari TMDB. Aplikasi ini memakai API TMDB tapi " +
                        "tidak didukung atau disertifikasi oleh TMDB. Video dan channel TV diputar dari " +
                        "sumber pihak ketiga, jadi bisa berubah atau mati sewaktu-waktu.",
                    style = zedMoviesTheme.typography.regular.h5,
                    color = zedMoviesTheme.colors.textSecondary,
                    modifier = Modifier.padding(16.dp)
                )
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun UpdateCard(
    info: AppInfo,
    check: ManualCheck,
    onCheck: () -> Unit,
    onShowOffer: (com.zobaer53.zedmovies.update.UpdateInfo) -> Unit,
    enabled: Boolean
) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(zedMoviesTheme.colors.accentContainer.copy(alpha = 0.45f))
            .padding(16.dp)
    ) {
        Text(
            text = "Cek update",
            style = zedMoviesTheme.typography.semiBold.h3,
            color = zedMoviesTheme.colors.textPrimary
        )
        val status = when (check) {
            ManualCheck.Idle -> "Versi terpasang: ${info.versionName}. Cek apakah ada versi baru di GitHub."
            ManualCheck.Checking -> "Lagi ngecek ke GitHub..."
            ManualCheck.UpToDate -> "Mantap, lo udah pakai versi terbaru (${info.versionName})."
            ManualCheck.Failed -> "Gagal ngecek. Cek internet lo, atau mungkin belum ada rilis."
            is ManualCheck.Available -> "Ada versi baru: v${check.info.versionName}."
        }
        Text(
            text = status,
            style = zedMoviesTheme.typography.regular.h5,
            color = zedMoviesTheme.colors.textSecondary,
            modifier = Modifier.padding(top = 6.dp, bottom = 14.dp)
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (check == ManualCheck.Checking) {
                CircularProgressIndicator(
                    color = zedMoviesTheme.colors.accent,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(24.dp)
                )
            } else {
                PillButton(
                    text = if (check is ManualCheck.Available) "Update sekarang" else "Cek update",
                    onClick = {
                        if (check is ManualCheck.Available) onShowOffer(check.info) else onCheck()
                    },
                    enabled = enabled
                )
            }
        }
    }
}

@Composable
private fun PillButton(text: String, onClick: () -> Unit, enabled: Boolean = true) {
    Text(
        text = text,
        style = zedMoviesTheme.typography.semiBold.h4,
        color = zedMoviesTheme.colors.textOnMedia,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(zedMoviesTheme.colors.accent.copy(alpha = if (enabled) 1f else 0.4f))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 22.dp, vertical = 10.dp)
    )
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Text(
        text = title,
        style = zedMoviesTheme.typography.semiBold.h3,
        color = zedMoviesTheme.colors.textPrimary,
        modifier = Modifier.padding(top = 22.dp, bottom = 10.dp)
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(zedMoviesTheme.colors.primaryVariant)
    ) { content() }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 13.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = zedMoviesTheme.typography.regular.h4,
            color = zedMoviesTheme.colors.textSecondary
        )
        Text(
            text = value,
            style = zedMoviesTheme.typography.medium.h4,
            color = zedMoviesTheme.colors.textPrimary,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f).padding(start = 16.dp)
        )
    }
}

@Composable
private fun SwitchRow(label: String, hint: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = zedMoviesTheme.typography.medium.h4,
                color = zedMoviesTheme.colors.textPrimary
            )
            Text(
                text = hint,
                style = zedMoviesTheme.typography.regular.h6,
                color = zedMoviesTheme.colors.textSecondary,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
        androidx.compose.material3.Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = androidx.compose.material3.SwitchDefaults.colors(
                checkedThumbColor = zedMoviesTheme.colors.textPrimary,
                checkedTrackColor = zedMoviesTheme.colors.accent
            )
        )
    }
}

@Composable
private fun LinkRow(label: String, value: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = zedMoviesTheme.typography.regular.h4,
            color = zedMoviesTheme.colors.textSecondary
        )
        Text(
            text = value,
            style = zedMoviesTheme.typography.medium.h4,
            color = zedMoviesTheme.colors.accent,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f).padding(horizontal = 10.dp)
        )
        androidx.compose.material3.Icon(
            painter = painterResource(id = R.drawable.ic_chevron_right),
            contentDescription = null,
            tint = zedMoviesTheme.colors.textSecondary,
            modifier = Modifier.size(20.dp)
        )
    }
}
