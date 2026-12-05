package com.zobaer53.zedmovies.update

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zobaer53.zedmovies.BuildConfig
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class UpdatePhase { Hidden, Offer, Downloading, NeedPermission, Failed, Ready }

data class UpdateUiState(
    val phase: UpdatePhase = UpdatePhase.Hidden,
    val info: UpdateInfo? = null,
    val progress: Float = 0f
)

/** Hasil tombol "Cek update" di Settings. */
sealed interface ManualCheck {
    data object Idle : ManualCheck
    data object Checking : ManualCheck
    data object UpToDate : ManualCheck
    data object Failed : ManualCheck
    data class Available(val info: UpdateInfo) : ManualCheck
}

@HiltViewModel
class UpdateViewModel @Inject constructor(
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _state = MutableStateFlow(UpdateUiState())
    val state: StateFlow<UpdateUiState> = _state.asStateFlow()

    private val _manual = MutableStateFlow<ManualCheck>(ManualCheck.Idle)
    val manual: StateFlow<ManualCheck> = _manual.asStateFlow()

    private var downloadJob: Job? = null
    private var checkJob: Job? = null
    private var apkFile: File? = null

    init {
        checkForUpdate()
    }

    private fun checkForUpdate() {
        val repo = BuildConfig.UPDATE_REPO
        if (repo.isBlank()) return // build lokal tanpa repo rilis: fitur update mati
        if (UpdateChecker.isQuietHour()) return // malam (22.00-03.00): gak ngecek, gak ganggu
        if (checkJob?.isActive == true) return
        checkJob = viewModelScope.launch {
            try {
                UpdateInstaller.cleanup(context)
                val installed = UpdateChecker.installedVersionCode(context)

                // 1. Tawaran dari pengecekan sebelumnya (tetap muncul walau app sempet ketutup).
                UpdateChecker.loadCached(context)?.let { cached ->
                    if (cached.versionCode > installed && !UpdateChecker.isSnoozed(context, cached.versionCode)) {
                        _state.value = UpdateUiState(UpdatePhase.Offer, cached)
                    }
                }

                // 2. Cek ke GitHub (maksimal 1 jam sekali).
                if (!UpdateChecker.isDue(context)) return@launch
                val latest = UpdateChecker.fetchLatest(repo) ?: return@launch
                UpdateChecker.markChecked(context)
                UpdateChecker.saveCached(context, latest)
                if (latest.versionCode <= installed) return@launch
                if (UpdateChecker.isSnoozed(context, latest.versionCode)) return@launch
                if (_state.value.phase == UpdatePhase.Hidden) {
                    _state.value = UpdateUiState(UpdatePhase.Offer, latest)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // gagal ngecek = diem aja, jangan ganggu user
            }
        }
    }

    /**
     * Tombol "Cek update" di Settings: langsung nanya GitHub, gak ikut batas 2 jam, jam diam, atau
     * "Nanti". Kalau ada versi baru, dialog update muncul seperti biasa.
     */
    fun checkNow() {
        if (_manual.value == ManualCheck.Checking) return
        val repo = BuildConfig.UPDATE_REPO
        if (repo.isBlank()) {
            _manual.value = ManualCheck.Failed // build lokal tanpa repo rilis
            return
        }
        _manual.value = ManualCheck.Checking
        viewModelScope.launch {
            try {
                val installed = UpdateChecker.installedVersionCode(context)
                val latest = UpdateChecker.fetchLatest(repo)
                if (latest == null) {
                    _manual.value = ManualCheck.Failed
                    return@launch
                }
                UpdateChecker.markChecked(context)
                UpdateChecker.saveCached(context, latest)
                if (latest.versionCode <= installed) {
                    _manual.value = ManualCheck.UpToDate
                    return@launch
                }
                _manual.value = ManualCheck.Available(latest)
                showOffer(latest)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _manual.value = ManualCheck.Failed
            }
        }
    }

    /** Munculin lagi dialog update (misal habis dipencet "Nanti"). */
    fun showOffer(info: UpdateInfo) {
        if (_state.value.phase == UpdatePhase.Hidden) _state.value = UpdateUiState(UpdatePhase.Offer, info)
    }

    /** Dipanggil tiap app kebuka atau balik ke layar. Cek beneran cuma jalan kalau sudah lewat 2 jam. */
    fun onForeground() {
        if (_state.value.phase == UpdatePhase.Hidden) checkForUpdate()
    }

    fun onUpdate() {
        val info = _state.value.info ?: return
        if (downloadJob?.isActive == true) return
        if (!UpdateInstaller.canInstall(context)) {
            _state.value = UpdateUiState(UpdatePhase.NeedPermission, info)
            try {
                UpdateInstaller.openInstallSettings(context)
            } catch (e: Exception) {
                // layar pengaturan gak kebuka: user bisa izinin manual
            }
            return
        }
        apkFile?.takeIf { it.exists() }?.let {
            install(it)
            return
        }
        downloadJob = viewModelScope.launch {
            _state.value = UpdateUiState(UpdatePhase.Downloading, info, 0f)
            val file = UpdateInstaller.download(context, info) { p ->
                _state.update { if (it.phase == UpdatePhase.Downloading) it.copy(progress = p) else it }
            }
            if (file == null) {
                _state.value = UpdateUiState(UpdatePhase.Failed, info)
                return@launch
            }
            apkFile = file
            install(file)
        }
    }

    private fun install(file: File) {
        val info = _state.value.info
        _state.value = UpdateUiState(UpdatePhase.Ready, info)
        try {
            UpdateInstaller.install(context, file)
        } catch (e: Exception) {
            _state.value = UpdateUiState(UpdatePhase.Failed, info)
        }
    }

    /** Tombol "Nanti": muncul lagi 5 jam kemudian. */
    fun onLater() {
        downloadJob?.cancel()
        _state.value.info?.let { UpdateChecker.snooze(context, it.versionCode) }
        _state.value = UpdateUiState()
    }

    fun onCancelDownload() {
        downloadJob?.cancel()
        _state.value = UpdateUiState(UpdatePhase.Offer, _state.value.info)
    }
}
