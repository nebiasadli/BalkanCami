package com.balkancami.app.presentation.notifications

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.balkancami.app.domain.model.MosqueNotification
import com.balkancami.app.domain.repository.MosqueNotificationRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MosqueNotificationsUiState(
    val items: List<MosqueNotification> = emptyList(),
    val unreadCount: Int = 0,
    val refreshing: Boolean = false,
    val offlineOrError: Boolean = false,
)

@HiltViewModel
class MosqueNotificationsViewModel @Inject constructor(
    private val repository: MosqueNotificationRepository,
) : ViewModel() {

    private val refreshing = MutableStateFlow(false)
    private val failed = MutableStateFlow(false)

    val state: StateFlow<MosqueNotificationsUiState> = combine(
        repository.observeLatest(MosqueNotificationRepository.DEFAULT_LIMIT),
        repository.observeUnreadCount(),
        refreshing,
        failed,
    ) { items, unread, isRefreshing, error ->
        MosqueNotificationsUiState(
            items = items,
            unreadCount = unread,
            refreshing = isRefreshing,
            offlineOrError = error,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MosqueNotificationsUiState(),
    )

    init {
        refresh()
    }

    fun refresh() {
        if (refreshing.value) return
        viewModelScope.launch {
            refreshing.value = true
            val result = repository.refreshFromServer()
            failed.value = result.isFailure
            refreshing.value = false
        }
    }

    fun markAllRead() {
        viewModelScope.launch { runCatching { repository.markAllRead() } }
    }

    fun markRead(eventId: String) {
        viewModelScope.launch { runCatching { repository.markRead(eventId) } }
    }
}
