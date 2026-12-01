package com.zobaer53.zedmovies.ui.notifications

import androidx.lifecycle.ViewModel
import com.zobaer53.zedmovies.notification.ReleaseNotifier
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class NotificationsViewModel @Inject constructor(
    private val notifier: ReleaseNotifier
) : ViewModel() {
    val state = notifier.state

    init {
        notifier.refresh()
    }

    fun markAllSeen() = notifier.markAllSeen()
}
