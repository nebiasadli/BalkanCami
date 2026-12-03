package com.balkancami.app.core.audio

import com.balkancami.app.domain.model.PlaybackState
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Single observable source of the adhan / preview playback state.
 *
 * The playback service is the only writer, so the UI can never show a stale "Ezan okunuyor"
 * after playback actually finished.
 */
@Singleton
class AdhanPlaybackStateHolder @Inject constructor() {

    private val mutableState = MutableStateFlow<PlaybackState>(PlaybackState.Idle)

    val state: StateFlow<PlaybackState> = mutableState.asStateFlow()

    fun update(state: PlaybackState) {
        mutableState.value = state
    }

    fun current(): PlaybackState = mutableState.value
}
