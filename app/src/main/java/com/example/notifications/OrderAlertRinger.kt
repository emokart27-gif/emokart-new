package com.example.notifications

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.Ringtone
import android.media.RingtoneManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.net.toUri
import com.example.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Play-Policy-compliant loud order acceptance ringer for Vendors and Delivery Partners.
 *
 * Plays the bundled high-clarity [R.raw.order_alert_ring] tone in a continuous loop using
 * [AudioAttributes.USAGE_NOTIFICATION_RINGTONE] with synchronized repeating vibration until
 * the order is accepted, declined, timed out, or muted by the user.
 *
 * Respects device Silent/Vibrate ringer modes and never requests restricted audio or
 * full-screen-intent permissions.
 */
object OrderAlertRinger {

    val URGENT_VIBRATION_PATTERN: LongArray = longArrayOf(0L, 500L, 250L, 500L, 250L, 700L, 450L)

    private val lock = Any()
    private var mediaPlayer: MediaPlayer? = null
    private var fallbackRingtone: Ringtone? = null
    private var activeToneGenerator: ToneGenerator? = null
    private var activeVibrator: Vibrator? = null

    private val _ringingAlertKey = MutableStateFlow<String?>(null)
    val ringingAlertKey: StateFlow<String?> = _ringingAlertKey.asStateFlow()

    fun soundUri(context: Context): Uri =
        "android.resource://${context.packageName}/${R.raw.order_alert_ring}".toUri()

    fun startRinging(context: Context, alertKey: String) {
        val normalizedKey = alertKey.trim().ifBlank { "incoming_order" }
        val appContext = context.applicationContext
        synchronized(lock) {
            if (_ringingAlertKey.value == normalizedKey && (mediaPlayer?.isPlaying == true || fallbackRingtone?.isPlaying == true)) {
                return
            }
            stopLocked()

            val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            val ringerMode = audioManager?.ringerMode ?: AudioManager.RINGER_MODE_NORMAL

            if (ringerMode == AudioManager.RINGER_MODE_NORMAL) {
                val startedCustom = startCustomMediaPlayerLocked(appContext)
                if (!startedCustom) {
                    startFallbackRingtoneLocked(appContext)
                }
            }
            if (ringerMode != AudioManager.RINGER_MODE_SILENT) {
                startVibrationLocked(appContext)
            }
            _ringingAlertKey.value = normalizedKey
        }
    }

    fun stopRinging() {
        synchronized(lock) {
            stopLocked()
        }
    }

    fun stopIfKeyMatches(alertKey: String) {
        synchronized(lock) {
            if (_ringingAlertKey.value == alertKey.trim()) {
                stopLocked()
            }
        }
    }

    private fun startCustomMediaPlayerLocked(context: Context): Boolean {
        return runCatching {
            val afd = context.resources.openRawResourceFd(R.raw.order_alert_ring) ?: return false
            val player = try {
                MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                    isLooping = true
                    setVolume(1.0f, 1.0f)
                    prepare()
                    start()
                }
            } finally {
                runCatching { afd.close() }
            }
            mediaPlayer = player
            true
        }.getOrElse {
            false
        }
    }

    private fun startFallbackRingtoneLocked(context: Context) {
        val startedRingtone = runCatching {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                ?: return@runCatching false
            val ringtone = RingtoneManager.getRingtone(context, uri) ?: return@runCatching false
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                ringtone.isLooping = true
                ringtone.volume = 1.0f
            }
            ringtone.audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            ringtone.play()
            fallbackRingtone = ringtone
            true
        }.getOrDefault(false)

        if (!startedRingtone) {
            runCatching {
                activeToneGenerator?.release()
                val tone = ToneGenerator(AudioManager.STREAM_RING, 100)
                activeToneGenerator = tone
                tone.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 800)
            }
        }
    }

    private fun startVibrationLocked(context: Context) {
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                manager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            } ?: return

            if (!vibrator.hasVibrator()) return
            activeVibrator = vibrator
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val amplitudes = intArrayOf(0, 255, 0, 255, 0, 255, 0)
                val effect = if (vibrator.hasAmplitudeControl()) {
                    VibrationEffect.createWaveform(URGENT_VIBRATION_PATTERN, amplitudes, 0)
                } else {
                    VibrationEffect.createWaveform(URGENT_VIBRATION_PATTERN, 0)
                }
                vibrator.vibrate(effect)
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(URGENT_VIBRATION_PATTERN, 0)
            }
        }
    }

    private fun stopLocked() {
        runCatching {
            mediaPlayer?.let { player ->
                if (player.isPlaying) player.stop()
                player.reset()
                player.release()
            }
        }
        mediaPlayer = null

        runCatching {
            fallbackRingtone?.let { ringtone ->
                if (ringtone.isPlaying) ringtone.stop()
            }
        }
        fallbackRingtone = null

        runCatching {
            activeToneGenerator?.stopTone()
            activeToneGenerator?.release()
        }
        activeToneGenerator = null

        runCatching {
            activeVibrator?.cancel()
        }
        activeVibrator = null
        _ringingAlertKey.value = null
    }
}
