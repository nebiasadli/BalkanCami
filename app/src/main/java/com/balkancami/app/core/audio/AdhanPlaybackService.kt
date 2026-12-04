package com.balkancami.app.core.audio

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.balkancami.app.MainActivity
import com.balkancami.app.R
import com.balkancami.app.core.common.Localization
import com.balkancami.app.core.diagnostics.DiagnosticsStore
import com.balkancami.app.core.notifications.NotificationChannels
import com.balkancami.app.core.notifications.NotificationIds
import com.balkancami.app.core.notifications.PrayerText
import com.balkancami.app.core.time.BrusselsTimeProvider
import com.balkancami.app.di.ApplicationScope
import com.balkancami.app.domain.model.PlaybackState
import com.balkancami.app.domain.model.PrayerSoundMode
import com.balkancami.app.domain.model.PrayerType
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Foreground media service that owns the only audio player in the app.
 *
 * It exists only while something is playing: it is created for a prayer notification or for a
 * user-initiated preview, and it shuts itself down as soon as the queue finishes or the user taps
 * "Ezanı Durdur". Nothing keeps running in the background afterwards.
 *
 * One exclusive [PrayerSoundMode] is received per request: full adhan plays azan2.ogg, short
 * adhan plays azan1.ogg, and only one queue item ever exists, so two recordings can never be
 * chained or played on top of each other.
 */
@AndroidEntryPoint
class AdhanPlaybackService : Service() {

    @Inject
    lateinit var timeProvider: BrusselsTimeProvider

    @Inject
    lateinit var diagnosticsStore: DiagnosticsStore

    @Inject
    lateinit var stateHolder: AdhanPlaybackStateHolder

    @Inject
    @ApplicationScope
    lateinit var applicationScope: CoroutineScope

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val queue = ArrayDeque<PlaybackItem>()

    private var player: ExoPlayer? = null
    private var audioManager: AudioManager? = null
    private var focusRequest: AudioFocusRequest? = null
    private var hasAudioFocus = false
    private var resumeAfterFocusGain = false
    private var wakeLock: PowerManager.WakeLock? = null
    private var progressJob: Job? = null

    private var currentItem: PlaybackItem? = null
    private var notificationText: String = ""
    private var isPreview = false
    private var prayerKey: String? = null
    private var cleanedUp = false

    override fun onCreate() {
        super.onCreate()
        audioManager = getSystemService(AudioManager::class.java)
        NotificationChannels.ensureCreated(this)
        stateHolder.update(PlaybackState.Idle)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopAndCleanup(completed = false)
            }

            ACTION_PLAY_ADHAN -> handlePrayerPlayback(intent)
            ACTION_PLAY_PREVIEW -> handlePreview(intent)
            else -> stopAndCleanup(completed = false)
        }
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): android.os.IBinder? = null

    // region prayer playback

    private fun handlePrayerPlayback(intent: Intent) {
        val type = PrayerType.fromNameOrNull(intent.getStringExtra(EXTRA_PRAYER_TYPE))
            ?: return stopAndCleanup(completed = false)
        val mode = PrayerSoundMode.fromNameOrDefault(intent.getStringExtra(EXTRA_SOUND))
        val dateIso = intent.getStringExtra(EXTRA_PRAYER_DATE).orEmpty()
        val key = "$dateIso:${type.name}"

        // A second start for the same prayer must never queue a second adhan.
        if (!isPreview && prayerKey == key && (player?.isPlaying == true || queue.isNotEmpty())) {
            Log.i(TAG, "Ignoring duplicate adhan request for $key")
            return
        }

        if (isPreview) {
            stopPlaybackInternal()
        }

        queue.clear()
        isPreview = false
        prayerKey = key
        notificationText = localized().getString(R.string.notification_adhan_playing)

        // Exactly one mode, therefore at most one recording in the queue.
        when (mode) {
            PrayerSoundMode.FULL_ADHAN -> queue.add(fullAdhanItem(type))
            PrayerSoundMode.SHORT_ADHAN -> queue.add(shortAdhanItem())
            PrayerSoundMode.SYSTEM_NOTIFICATION -> queue.add(systemSoundItem())
            PrayerSoundMode.SILENT -> Unit
        }

        if (queue.isEmpty()) {
            Log.w(TAG, "No playable audio for $key")
            stopAndCleanup(completed = false)
            return
        }

        startForegroundWithNotification(notificationForCurrentItem())
        stateHolder.update(PlaybackState.Preparing(label = null))
        acquireWakeLock()
        requestFocusAndStart()
    }

    private fun handlePreview(intent: Intent) {
        val preview = intent.getStringExtra(EXTRA_PREVIEW) ?: return stopAndCleanup(completed = false)
        if (player?.isPlaying == true) stopPlaybackInternal()
        queue.clear()
        isPreview = true
        prayerKey = null
        notificationText = localized().getString(R.string.notification_preview_title)
        when (preview) {
            PREVIEW_SYSTEM -> queue.add(systemSoundItem())
            PREVIEW_SHORT -> queue.add(shortAdhanItem())
            PREVIEW_FULL -> queue.add(fullAdhanItem(null))
            else -> return stopAndCleanup(completed = false)
        }
        startForegroundWithNotification(notificationForCurrentItem())
        stateHolder.update(PlaybackState.Preparing(label = null))
        acquireWakeLock()
        requestFocusAndStart()
    }

    // endregion

    // region player

    private fun requestFocusAndStart() {
        val manager = audioManager ?: run {
            playNext()
            return
        }
        val attributes = mediaAttributes()
        val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
            .setAudioAttributes(attributes)
            .setAcceptsDelayedFocusGain(false)
            .setOnAudioFocusChangeListener { change -> onFocusChanged(change) }
            .build()
        focusRequest = request
        hasAudioFocus = manager.requestAudioFocus(request) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        if (!hasAudioFocus) {
            // Respect the audio focus decision: attempt playback anyway would be hostile, so the
            // caller receives a safe visual-only result.
            Log.w(TAG, "Audio focus denied, playback cancelled")
            stateHolder.update(PlaybackState.Error(localized().getString(R.string.error_audio_focus)))
            stopAndCleanup(completed = false)
            return
        }
        playNext()
    }

    private fun onFocusChanged(change: Int) {
        when (change) {
            AudioManager.AUDIOFOCUS_GAIN -> {
                if (resumeAfterFocusGain) {
                    resumeAfterFocusGain = false
                    player?.play()
                }
            }

            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK,
            -> {
                if (player?.isPlaying == true) {
                    resumeAfterFocusGain = true
                    player?.pause()
                    stateHolder.update(
                        PlaybackState.Paused(label = null, positionMs = player?.currentPosition ?: 0L)
                    )
                }
            }

            AudioManager.AUDIOFOCUS_LOSS -> {
                Log.i(TAG, "Permanent audio focus loss, stopping adhan")
                resumeAfterFocusGain = false
                stopAndCleanup(completed = false)
            }
        }
    }

    private fun playNext() {
        val next = queue.removeFirstOrNull()
        if (next == null) {
            finishQueue()
            return
        }
        currentItem = next
        notificationText = if (next.isFullAdhan) {
            localized().getString(R.string.notification_adhan_playing)
        } else {
            localized().getString(R.string.notification_preview_title)
        }
        updateForegroundNotification(text = notificationText, subText = next.subtitle)
        stateHolder.update(PlaybackState.Preparing(label = next.subtitle))

        val exo = ensurePlayer()
        try {
            exo.setMediaItem(MediaItem.fromUri(next.uri))
            exo.prepare()
            exo.play()
            startProgressUpdates()
        } catch (t: Throwable) {
            Log.e(TAG, "Unable to start item ${next.uri}", t)
            stateHolder.update(PlaybackState.Error(localized().getString(R.string.error_audio_playback)))
            advanceAfterFailure()
        }
    }

    private fun ensurePlayer(): ExoPlayer {
        player?.let { return it }
        val media3Attributes = androidx.media3.common.AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
            .build()
        val exo = ExoPlayer.Builder(this)
            .setAudioAttributes(media3Attributes, /* handleAudioFocus = */ false)
            .setHandleAudioBecomingNoisy(true)
            .build()
        exo.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                when (playbackState) {
                    Player.STATE_ENDED -> {
                        val finished = currentItem
                        currentItem = null
                        if (finished != null && queue.isNotEmpty()) {
                            playNext()
                        } else {
                            finishQueue()
                        }
                    }

                    Player.STATE_READY -> updateProgressState()
                }
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (!isPlaying) return
                updateProgressState()
            }

            override fun onPlayerError(error: PlaybackException) {
                Log.e(TAG, "Playback error", error)
                stateHolder.update(PlaybackState.Error(localized().getString(R.string.error_audio_playback)))
                advanceAfterFailure()
            }
        })
        player = exo
        return exo
    }

    /** A failing item (for example an unreadable system sound) must not block the adhan. */
    private fun advanceAfterFailure() {
        if (queue.isNotEmpty()) {
            playNext()
        } else {
            finishQueue()
        }
    }

    private fun startProgressUpdates() {
        progressJob?.cancel()
        progressJob = serviceScope.launch {
            while (isActive) {
                updateProgressState()
                delay(500)
            }
        }
    }

    private fun updateProgressState() {
        val exo = player ?: return
        if (!exo.isPlaying) return
        val item = currentItem ?: return
        stateHolder.update(
            PlaybackState.Playing(
                label = item.subtitle,
                positionMs = exo.currentPosition.coerceAtLeast(0L),
                durationMs = exo.duration.takeIf { it > 0 } ?: item.expectedDurationMs,
                isFullAdhan = item.isFullAdhan,
            )
        )
    }

    private fun finishQueue() {
        if (cleanedUp) return
        val label = currentItem?.subtitle
        stateHolder.update(PlaybackState.Completed(label))
        recordOutcome("COMPLETED")
        stopAndCleanup(completed = true, alreadyRecorded = true)
    }

    // endregion

    // region lifecycle and cleanup

    private fun stopPlaybackInternal() {
        progressJob?.cancel()
        progressJob = null
        queue.clear()
        currentItem = null
        runCatching {
            player?.stop()
            player?.release()
        }
        player = null
        abandonFocus()
        releaseWakeLock()
    }

    private fun stopAndCleanup(completed: Boolean, alreadyRecorded: Boolean = false) {
        if (cleanedUp) return
        cleanedUp = true
        stopPlaybackInternal()
        if (!alreadyRecorded) {
            stateHolder.update(if (completed) PlaybackState.Completed(null) else PlaybackState.Idle)
            recordOutcome(if (completed) "COMPLETED" else "STOPPED")
        }
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun recordOutcome(outcome: String) {
        val state = stateHolder.current()
        applicationScope.launch {
            runCatching {
                diagnosticsStore.recordPlayback(
                    state = "$outcome: ${state::class.simpleName}",
                    atMillis = timeProvider.instant().toEpochMilli(),
                )
            }
        }
    }

    override fun onDestroy() {
        val wasActive = player != null || queue.isNotEmpty()
        stopPlaybackInternal()
        if (wasActive && !cleanedUp) {
            stateHolder.update(PlaybackState.Idle)
        }
        cleanedUp = true
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun abandonFocus() {
        val manager = audioManager ?: return
        val request = focusRequest
        if (request != null && hasAudioFocus) {
            manager.abandonAudioFocusRequest(request)
        }
        focusRequest = null
        hasAudioFocus = false
        resumeAfterFocusGain = false
    }

    private fun acquireWakeLock() {
        if (wakeLock?.isHeld == true) return
        val power = getSystemService(PowerManager::class.java) ?: return
        wakeLock = power.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, WAKE_LOCK_TAG).apply {
            setReferenceCounted(false)
            runCatching { acquire(MAX_PLAYBACK_MILLIS + 60_000L) }
        }
    }

    private fun releaseWakeLock() {
        wakeLock?.let { lock -> if (lock.isHeld) runCatching { lock.release() } }
        wakeLock = null
    }

    // endregion

    // region notifications

    private fun startForegroundWithNotification(notification: Notification) {
        try {
            ServiceCompat.startForeground(
                this,
                NotificationIds.ADHAN_PLAYBACK,
                notification,
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                } else {
                    0
                },
            )
        } catch (t: Throwable) {
            Log.e(TAG, "startForeground failed", t)
        }
    }

    private fun notificationForCurrentItem(): Notification {
        val item = currentItem
        return buildPlaybackNotification(
            text = if (item?.isFullAdhan == true) {
                localized().getString(R.string.notification_adhan_playing)
            } else {
                localized().getString(R.string.notification_preview_title)
            },
            subText = item?.subtitle,
        )
    }

    private fun updateForegroundNotification(text: String, subText: String?) {
        val manager = getSystemService(android.app.NotificationManager::class.java) ?: return
        runCatching {
            manager.notify(NotificationIds.ADHAN_PLAYBACK, buildPlaybackNotification(text, subText))
        }
    }

    private fun buildPlaybackNotification(text: String, subText: String?): Notification {
        val context = localized()
        val contentIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, AdhanPlaybackService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, NotificationChannels.ADHAN_PLAYBACK)
            .setSmallIcon(R.drawable.ic_stat_adhan)
            .setContentTitle(context.getString(R.string.app_name))
            .setContentText(text)
            .setSubText(subText)
            .setContentIntent(contentIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .addAction(
                R.drawable.ic_stop,
                context.getString(R.string.notification_stop_adhan),
                stopIntent,
            )
            .build()
    }

    // endregion

    // region items

    private fun mediaAttributes(): AudioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()

    private fun shortAdhanItem(): PlaybackItem = PlaybackItem(
        uri = AdhanResources.shortAdhanUri(this),
        subtitle = localized().getString(R.string.preview_short_adhan_title),
        isFullAdhan = false,
        expectedDurationMs = 20_200L,
    )

    private fun fullAdhanItem(type: PrayerType?): PlaybackItem = PlaybackItem(
        uri = AdhanResources.fullAdhanUri(this),
        subtitle = type?.let { PrayerText.name(localized(), it) }
            ?: localized().getString(R.string.preview_full_adhan_title),
        isFullAdhan = true,
        expectedDurationMs = 179_360L,
    )

    private fun systemSoundItem(): PlaybackItem = PlaybackItem(
        uri = AdhanResources.systemNotificationUri(this),
        subtitle = localized().getString(R.string.preview_system_sound_title),
        isFullAdhan = false,
        expectedDurationMs = 4_000L,
    )

    private fun localized(): Context = Localization.localizedContext(this)

    // endregion

    private data class PlaybackItem(
        val uri: Uri,
        val subtitle: String?,
        val isFullAdhan: Boolean,
        val expectedDurationMs: Long,
    )

    companion object {
        private const val TAG = "AdhanPlayback"
        private const val WAKE_LOCK_TAG = "BalkanCami:adhan"
        private const val MAX_PLAYBACK_MILLIS = 5 * 60 * 1000L

        const val ACTION_PLAY_ADHAN = "com.balkancami.app.action.PLAY_ADHAN"
        const val ACTION_PLAY_PREVIEW = "com.balkancami.app.action.PLAY_PREVIEW"
        const val ACTION_STOP = "com.balkancami.app.action.STOP_ADHAN"

        const val EXTRA_PRAYER_TYPE = "extra_prayer_type"
        const val EXTRA_PRAYER_DATE = "extra_prayer_date"
        const val EXTRA_SOUND = "extra_sound"
        const val EXTRA_PREVIEW = "extra_preview"

        const val PREVIEW_SYSTEM = "preview_system"
        const val PREVIEW_SHORT = "preview_short"
        const val PREVIEW_FULL = "preview_full"

        /** Starts prayer audio; returns false when the OS blocks the foreground service start. */
        fun startPrayerAudio(
            context: Context,
            type: PrayerType,
            dateIso: String,
            mode: PrayerSoundMode,
        ): Boolean {
            val intent = Intent(context, AdhanPlaybackService::class.java).apply {
                action = ACTION_PLAY_ADHAN
                putExtra(EXTRA_PRAYER_TYPE, type.name)
                putExtra(EXTRA_PRAYER_DATE, dateIso)
                putExtra(EXTRA_SOUND, mode.name)
            }
            return startSafely(context, intent)
        }

        fun startPreview(context: Context, preview: String): Boolean {
            val intent = Intent(context, AdhanPlaybackService::class.java).apply {
                action = ACTION_PLAY_PREVIEW
                putExtra(EXTRA_PREVIEW, preview)
            }
            return startSafely(context, intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, AdhanPlaybackService::class.java).apply {
                action = ACTION_STOP
            }
            runCatching { context.startService(intent) }
        }

        private fun startSafely(context: Context, intent: Intent): Boolean = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
            true
        } catch (t: Throwable) {
            // ForegroundServiceStartNotAllowedException and friends: the caller falls back to a
            // normal notification instead of crashing.
            Log.e("AdhanPlayback", "Cannot start playback service", t)
            false
        }
    }
}
