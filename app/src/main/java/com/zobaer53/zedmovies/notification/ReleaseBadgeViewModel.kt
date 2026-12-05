package com.zobaer53.zedmovies.notification

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** Feeds the bell icon's red dot. */
@HiltViewModel
class ReleaseBadgeViewModel @Inject constructor(
    notifier: ReleaseNotifier
) : ViewModel() {
    val hasUnread: StateFlow<Boolean> = notifier.state
        .map { it.hasUnread }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)
}
