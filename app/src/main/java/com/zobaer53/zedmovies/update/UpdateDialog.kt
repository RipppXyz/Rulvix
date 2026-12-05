package com.zobaer53.zedmovies.update

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect

/** Dialog update. Dipasang sekali di activity utama. */
@Composable
fun UpdateDialog(viewModel: UpdateViewModel = hiltViewModel()) {
    LifecycleEventEffect(Lifecycle.Event.ON_START) { viewModel.onForeground() }
    val state by viewModel.state.collectAsState()
    val info = state.info ?: return
    val version = "v${info.versionName}"

    when (state.phase) {
        UpdatePhase.Hidden -> Unit

        UpdatePhase.Offer -> AlertDialog(
            onDismissRequest = viewModel::onLater,
            title = { Text("Ada update baru") },
            text = {
                Column {
                    Text("Rulvix $version sudah tersedia.")
                    if (info.notes.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(info.notes, fontSize = 13.sp)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("Kalo pilih Nanti, diingetin lagi 5 jam lagi.", fontSize = 12.sp)
                }
            },
            confirmButton = { TextButton(onClick = viewModel::onUpdate) { Text("Update") } },
            dismissButton = { TextButton(onClick = viewModel::onLater) { Text("Nanti") } }
        )

        UpdatePhase.Downloading -> AlertDialog(
            onDismissRequest = {},
            title = { Text("Mengunduh $version") },
            text = {
                Column {
                    LinearProgressIndicator(
                        progress = { state.progress },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Text("${(state.progress * 100).toInt()}%", fontSize = 13.sp)
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = viewModel::onCancelDownload) { Text("Batal") } }
        )

        UpdatePhase.NeedPermission -> AlertDialog(
            onDismissRequest = viewModel::onLater,
            title = { Text("Izinkan dulu ya") },
            text = {
                Text(
                    "Di layar pengaturan tadi, nyalain \"Izinkan dari sumber ini\" buat Rulvix. " +
                        "Habis itu balik ke sini dan tekan Update lagi."
                )
            },
            confirmButton = { TextButton(onClick = viewModel::onUpdate) { Text("Update") } },
            dismissButton = { TextButton(onClick = viewModel::onLater) { Text("Nanti") } }
        )

        UpdatePhase.Failed -> AlertDialog(
            onDismissRequest = viewModel::onLater,
            title = { Text("Gagal mengunduh") },
            text = { Text("Cek internet lo terus coba lagi.") },
            confirmButton = { TextButton(onClick = viewModel::onUpdate) { Text("Coba lagi") } },
            dismissButton = { TextButton(onClick = viewModel::onLater) { Text("Nanti") } }
        )

        UpdatePhase.Ready -> AlertDialog(
            onDismissRequest = viewModel::onLater,
            title = { Text("Siap dipasang") },
            text = { Text("Kalo layar install tadi ketutup, tekan Pasang.") },
            confirmButton = { TextButton(onClick = viewModel::onUpdate) { Text("Pasang") } },
            dismissButton = { TextButton(onClick = viewModel::onLater) { Text("Tutup") } }
        )
    }
}
