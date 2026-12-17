package com.vutaride.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.audiofx.Virtualizer
import android.media.audiofx.PresetReverb
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.os.Handler
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.media.app.NotificationCompat.MediaStyle
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer

/**
 * Media3 playback service. Audio is independent from Compose screens and supports
 * Android platform codecs; the source file's decoded quality is preserved where supported.
 */
@OptIn(androidx.media3.common.util.UnstableApi::class)
class MusicPlaybackService : Service() {
    companion object {
        const val ACTION_PLAY = "com.vutaride.app.MUSIC_PLAY"
        const val ACTION_PLAYLIST = "com.vutaride.app.MUSIC_PLAYLIST"
        const val ACTION_NEXT = "com.vutaride.app.MUSIC_NEXT"
        const val ACTION_PREVIOUS = "com.vutaride.app.MUSIC_PREVIOUS"
        const val ACTION_TOGGLE = "com.vutaride.app.MUSIC_TOGGLE"
        const val ACTION_STOP = "com.vutaride.app.MUSIC_STOP"
        const val ACTION_STATE = "com.vutaride.app.MUSIC_STATE"
        const val ACTION_QUERY = "com.vutaride.app.MUSIC_QUERY"
        const val ACTION_RESET_AUDIO = "com.vutaride.app.MUSIC_RESET_AUDIO"
        const val ACTION_SET_PRESET = "com.vutaride.app.MUSIC_SET_PRESET"
        const val ACTION_SET_EFFECTS = "com.vutaride.app.MUSIC_SET_EFFECTS"
        const val ACTION_UPDATE_DSP = "com.vutaride.app.MUSIC_UPDATE_DSP"
        const val ACTION_SET_VOLUME = "com.vutaride.app.MUSIC_SET_VOLUME"
        const val ACTION_SET_DJ = "com.vutaride.app.MUSIC_SET_DJ"
        const val EXTRA_APP_VOLUME = "audio_app_volume"
        const val EXTRA_EQ = "dsp_eq"
        const val EXTRA_BANDS = "dsp_bands"
        const val EXTRA_CRYSTAL = "dsp_crystal"
        const val EXTRA_AGC = "dsp_agc"
        const val EXTRA_PREAMP = "dsp_preamp"
        const val EXTRA_XBASS = "dsp_xbass"
        const val EXTRA_XBASS_DB = "dsp_xbass_db"
        const val EXTRA_PARAM_FREQ = "dsp_param_freq"
        const val EXTRA_PARAM_GAIN = "dsp_param_gain"
        const val EXTRA_PARAM_Q = "dsp_param_q"
        const val EXTRA_WIDE = "audio_wide_enabled"
        const val EXTRA_REVERB = "audio_reverb_enabled"
        const val EXTRA_PRESET = "audio_preset"
        const val PRESET_POWER = "Power Bass"
        const val PRESET_BASS = "Bass"
        const val PRESET_TREBLE = "Treble"
        const val PRESET_BRIGHT = "Bass + Treble"
        const val PRESET_BALANCED = "Balanced"
        const val PRESET_ORIGINAL = "Hi-Fi Original"
        const val PRESET_VOCAL = "Vocal Clear"
        const val PRESET_DEEP_BASS = "Deep Bass"
        const val PRESET_CRYSTAL = "Crystal Clear"
        const val PRESET_POWERFUL = "Powerful"
        const val PRESET_LIVE = "Live Concert"
        const val PRESET_HEADPHONE = "Headphone"
        const val PRESET_CAR = "Car Audio"
        const val PRESET_WARM = "Warm"
        const val PRESET_DJ_MAX = "DJ Max"
        private const val CHANNEL = "vutaride_music"
        private const val ID = 4102
    }

    private var player: ExoPlayer? = null
    private lateinit var mediaSession: MediaSession
    private var title = "Chưa chọn bài hát"
    private var virtualizer: Virtualizer? = null
    private var presetReverb: PresetReverb? = null
    private var wideEnabled = false
    private var reverbEnabled = false
    private var currentPreset = PRESET_BALANCED
    private var appVolume = 0.5f
    private var djWidth = 1f
    private var djDynamicBass = 0f
    private var djFadeMs = 0
    private val djHandler = Handler(Looper.getMainLooper())
    private var fadeRunnable: Runnable? = null

    override fun onCreate() {
        super.onCreate()
        val audioPrefs = getSharedPreferences("music_audio", MODE_PRIVATE)
        currentPreset = audioPrefs.getString("preset", PRESET_BALANCED) ?: PRESET_BALANCED
        wideEnabled = audioPrefs.getBoolean("wide", false)
        reverbEnabled = audioPrefs.getBoolean("reverb", false)
        appVolume = audioPrefs.getFloat("app_volume", 0.5f).coerceIn(0f, 1f)
        djWidth = audioPrefs.getFloat("dj_width", 1f).coerceIn(0f, 1.5f)
        djDynamicBass = audioPrefs.getFloat("dj_dynamic_bass", 0f).coerceIn(0f, 6f)
        djFadeMs = audioPrefs.getInt("dj_fade_ms", 0).coerceIn(0, 8000)
        VutaDspSettings.stereoWidth = djWidth
        VutaDspSettings.dynamicBassDb = djDynamicBass
        val savedEq = audioPrefs.getString("eq", null)?.split(",")?.mapNotNull { it.toFloatOrNull() }?.toFloatArray()
        VutaDspSettings.apply(savedEq ?: presetCurve(currentPreset), audioPrefs.getInt("bands", 10),
            audioPrefs.getBoolean("crystal", false), audioPrefs.getBoolean("agc", false), audioPrefs.getFloat("preamp", 0f),
            audioPrefs.getBoolean("xbass", false), audioPrefs.getFloat("xbass_db", 0f))
        fun savedArray(key: String, fallback: FloatArray): FloatArray = audioPrefs.getString(key, null)
            ?.split(",")?.mapNotNull { it.toFloatOrNull() }?.toFloatArray()?.takeIf { it.size == 5 } ?: fallback
        VutaDspSettings.setParametric(
            savedArray("param_freq", VutaDspSettings.paramFreq),
            savedArray("param_gain", VutaDspSettings.paramGain),
            savedArray("param_q", VutaDspSettings.paramQ))
        if (Build.VERSION.SDK_INT >= 26) {
            (getSystemService(NOTIFICATION_SERVICE) as NotificationManager)
                .createNotificationChannel(NotificationChannel(CHANNEL, "VutaRide Hi-Fi Music", NotificationManager.IMPORTANCE_LOW))
        }
        mediaSession = MediaSession(this, "VutaRideHiFi").apply {
            setCallback(object : MediaSession.Callback() {
                override fun onPlay() { player?.play() }
                override fun onPause() { player?.pause() }
                override fun onStop() { stopPlayback() }
                override fun onSkipToNext() { djNext() }
                override fun onSkipToPrevious() { player?.seekToPreviousMediaItem() }
            })
            isActive = true
        }
        player = ExoPlayer.Builder(this).setRenderersFactory(VutaRenderersFactory(this)).build().apply {
            volume = appVolume
            setAudioAttributes(
                AudioAttributes.Builder().setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(),
                true
            )
            addListener(object : Player.Listener {
                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (playbackState == Player.STATE_READY) attachEffects()
                    publish(isPlaying)
                }
                override fun onIsPlayingChanged(isPlaying: Boolean) = publish(isPlaying)
                override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                    title = mediaItem?.mediaMetadata?.title?.toString() ?: title
                    publish(player?.isPlaying == true)
                }
                override fun onPlayerError(error: PlaybackException) {
                    sendBroadcast(Intent(ACTION_STATE).setPackage(packageName)
                        .putExtra("title", title).putExtra("playing", false)
                        .putExtra("error", error.errorCodeName))
                    publish(false)
                }
            })
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PLAY -> intent.data?.let {
                title = intent.getStringExtra("title") ?: it.lastPathSegment ?: "Nhạc"
                play(it)
            }
            ACTION_PLAYLIST -> {
                val uris = intent.getStringArrayListExtra("uris") ?: arrayListOf()
                val titles = intent.getStringArrayListExtra("titles") ?: arrayListOf()
                val startIndex = intent.getIntExtra("start_index", 0)
                if (uris.isNotEmpty()) playPlaylist(uris, titles, startIndex)
            }
            ACTION_NEXT -> djNext()
            ACTION_PREVIOUS -> player?.let { p ->
                if (p.currentPosition > 3_000L) p.seekTo(0, 0L)
                else if (p.hasPreviousMediaItem()) p.seekToPreviousMediaItem()
                else if (p.mediaItemCount > 0) p.seekTo(0, 0L)
            }
            ACTION_TOGGLE -> {
                val p = player
                if (p?.isPlaying == true) p.pause() else p?.play()
            }
            ACTION_STOP -> stopPlayback()
            ACTION_SET_DJ -> {
                djWidth = intent.getFloatExtra("dj_width", djWidth).coerceIn(0f, 1.5f)
                djDynamicBass = intent.getFloatExtra("dj_dynamic_bass", djDynamicBass).coerceIn(0f, 6f)
                djFadeMs = intent.getIntExtra("dj_fade_ms", djFadeMs).coerceIn(0, 8000)
                VutaDspSettings.stereoWidth = djWidth
                VutaDspSettings.dynamicBassDb = djDynamicBass
                VutaDspSettings.revision++
                getSharedPreferences("music_audio", MODE_PRIVATE).edit()
                    .putFloat("dj_width", djWidth).putFloat("dj_dynamic_bass", djDynamicBass)
                    .putInt("dj_fade_ms", djFadeMs).apply()
                publish(player?.isPlaying == true)
            }
            ACTION_SET_VOLUME -> {
                appVolume = intent.getFloatExtra(EXTRA_APP_VOLUME, appVolume).coerceIn(0f, 1f)
                player?.volume = appVolume
                getSharedPreferences("music_audio", MODE_PRIVATE).edit().putFloat("app_volume", appVolume).apply()
                publish(player?.isPlaying == true)
            }
            ACTION_SET_PRESET -> {
                val requested = intent.getStringExtra(EXTRA_PRESET) ?: PRESET_POWER
                currentPreset = requested.takeIf { it in setOf(PRESET_POWER, PRESET_BASS, PRESET_TREBLE, PRESET_BRIGHT, PRESET_BALANCED, PRESET_ORIGINAL, PRESET_VOCAL, PRESET_DEEP_BASS, PRESET_CRYSTAL, PRESET_POWERFUL, PRESET_LIVE, PRESET_HEADPHONE, PRESET_CAR, PRESET_WARM, PRESET_DJ_MAX) } ?: PRESET_BALANCED
                getSharedPreferences("music_audio", MODE_PRIVATE).edit().putString("preset", currentPreset).apply()
                VutaDspSettings.apply(presetCurve(currentPreset), VutaDspSettings.bandCount,
                    VutaDspSettings.crystalizer, VutaDspSettings.agc, VutaDspSettings.preampDb, VutaDspSettings.xBass, VutaDspSettings.xBassDb)
                getSharedPreferences("music_audio", MODE_PRIVATE).edit()
                    .putString("eq", VutaDspSettings.gainsDb.joinToString(","))
                    .putString("preset", currentPreset).apply()
                if (player?.audioSessionId != null && player?.audioSessionId != C.AUDIO_SESSION_ID_UNSET) attachEffects()
                publish(player?.isPlaying == true)
            }
            ACTION_UPDATE_DSP -> {
                val gains = intent.getFloatArrayExtra(EXTRA_EQ) ?: VutaDspSettings.gainsDb
                val bands = intent.getIntExtra(EXTRA_BANDS, VutaDspSettings.bandCount)
                val crystal = intent.getBooleanExtra(EXTRA_CRYSTAL, VutaDspSettings.crystalizer)
                val agc = intent.getBooleanExtra(EXTRA_AGC, VutaDspSettings.agc)
                val preamp = intent.getFloatExtra(EXTRA_PREAMP, VutaDspSettings.preampDb)
                val xBass = intent.getBooleanExtra(EXTRA_XBASS, VutaDspSettings.xBass)
                val xBassDb = intent.getFloatExtra(EXTRA_XBASS_DB, VutaDspSettings.xBassDb)
                VutaDspSettings.apply(gains, bands, crystal, agc, preamp, xBass, xBassDb)
                VutaDspSettings.setParametric(
                    intent.getFloatArrayExtra(EXTRA_PARAM_FREQ) ?: VutaDspSettings.paramFreq,
                    intent.getFloatArrayExtra(EXTRA_PARAM_GAIN) ?: VutaDspSettings.paramGain,
                    intent.getFloatArrayExtra(EXTRA_PARAM_Q) ?: VutaDspSettings.paramQ)
                getSharedPreferences("music_audio", MODE_PRIVATE).edit()
                    .putString("eq", VutaDspSettings.gainsDb.joinToString(","))
                    .putInt("bands", bands).putBoolean("crystal", crystal)
                    .putBoolean("agc", agc).putFloat("preamp", preamp)
                    .putBoolean("xbass", xBass).putFloat("xbass_db", xBassDb)
                    .putString("param_freq", VutaDspSettings.paramFreq.joinToString(","))
                    .putString("param_gain", VutaDspSettings.paramGain.joinToString(","))
                    .putString("param_q", VutaDspSettings.paramQ.joinToString(",")).apply()
                publish(player?.isPlaying == true)
            }
            ACTION_SET_EFFECTS -> {
                wideEnabled = intent.getBooleanExtra(EXTRA_WIDE, wideEnabled)
                reverbEnabled = intent.getBooleanExtra(EXTRA_REVERB, reverbEnabled)
                getSharedPreferences("music_audio", MODE_PRIVATE).edit()
                    .putBoolean("wide", wideEnabled).putBoolean("reverb", reverbEnabled).apply()
                attachEffects()
                publish(player?.isPlaying == true)
            }
            ACTION_RESET_AUDIO -> {
                currentPreset = PRESET_BALANCED
                appVolume = 0.5f
                djWidth = 1f; djDynamicBass = 0f; djFadeMs = 0
                VutaDspSettings.stereoWidth = 1f; VutaDspSettings.dynamicBassDb = 0f
                player?.volume = appVolume
                wideEnabled = false
                reverbEnabled = false
                getSharedPreferences("music_audio", MODE_PRIVATE).edit().clear()
                    .putString("preset", PRESET_BALANCED)
                    .putString("eq", VutaAudioProfiles.curve(PRESET_BALANCED).joinToString(","))
                    .putInt("bands", 10)
                    .putBoolean("crystal", false)
                    .putBoolean("agc", false)
                    .putFloat("preamp", 0f)
                    .putBoolean("xbass", false)
                    .putFloat("xbass_db", 0f)
                    .putBoolean("wide", false)
                    .putBoolean("reverb", false)
                    .putFloat("app_volume", 0.5f)
                    .putFloat("dj_width", 1f).putFloat("dj_dynamic_bass", 0f).putInt("dj_fade_ms", 0)
                    .apply()
                VutaDspSettings.apply(VutaAudioProfiles.curve(PRESET_BALANCED), 10, false, false, 0f, false, 0f)
                attachEffects()
                publish(player?.isPlaying == true)
                if (player == null) stopSelf()
            }
            ACTION_QUERY -> {
                publish(player?.isPlaying == true)
                if (player == null) stopSelf()
            }
        }
        return START_NOT_STICKY
    }

    /** DJ transition: short fade-out / track switch / fade-in. This is not overlapping dual-deck mixing. */
    private fun djNext() {
        val p = player ?: return
        fadeRunnable?.let { djHandler.removeCallbacks(it) }
        if (djFadeMs <= 0 || !p.isPlaying || p.mediaItemCount <= 1) {
            if (p.hasNextMediaItem()) p.seekToNextMediaItem() else if (p.mediaItemCount > 0) p.seekTo(0, 0L)
            return
        }
        val duration = djFadeMs.coerceIn(400, 8000)
        val steps = (duration / 40).coerceAtLeast(10)
        val stepMs = duration / steps
        val startVolume = appVolume
        var step = 0
        val fadeOut = object : Runnable {
            override fun run() {
                step++
                p.volume = startVolume * (1f - step.toFloat() / steps)
                if (step < steps) djHandler.postDelayed(this, stepMs.toLong()) else {
                    if (p.hasNextMediaItem()) p.seekToNextMediaItem() else if (p.mediaItemCount > 0) p.seekTo(0, 0L)
                    p.volume = 0f
                    var inStep = 0
                    val fadeIn = object : Runnable {
                        override fun run() {
                            inStep++
                            p.volume = startVolume * (inStep.toFloat() / steps)
                            if (inStep < steps) djHandler.postDelayed(this, stepMs.toLong()) else p.volume = startVolume
                        }
                    }
                    fadeRunnable = fadeIn
                    djHandler.postDelayed(fadeIn, stepMs.toLong())
                }
            }
        }
        fadeRunnable = fadeOut
        djHandler.postDelayed(fadeOut, stepMs.toLong())
    }

    private fun playPlaylist(uris: ArrayList<String>, titles: ArrayList<String>, startIndex: Int = 0) {
        try {
            startForeground(ID, notification(false))
            val items = uris.mapIndexed { index, raw ->
                val uri = Uri.parse(raw)
                val name = titles.getOrNull(index) ?: "Bài ${index + 1}"
                MediaItem.Builder().setUri(uri).setMediaId(raw)
                    .setMediaMetadata(androidx.media3.common.MediaMetadata.Builder().setTitle(name).build()).build()
            }
            player?.apply {
                repeatMode = Player.REPEAT_MODE_ALL
                setMediaItems(items, startIndex.coerceIn(0, items.lastIndex), 0L)
                prepare()
                playWhenReady = true
            }
            title = titles.getOrNull(startIndex) ?: "Danh sách phát"
        } catch (e: Exception) {
            sendBroadcast(Intent(ACTION_STATE).setPackage(packageName).putExtra("title", "Lỗi danh sách phát")
                .putExtra("playing", false).putExtra("error", e.message ?: "Không thể phát danh sách"))
            stopPlayback()
        }
    }

    private fun play(uri: Uri) {
        try {
            startForeground(ID, notification(false))
            val item = MediaItem.Builder().setUri(uri).setMediaId(uri.toString())
                .setMediaMetadata(
                    androidx.media3.common.MediaMetadata.Builder().setTitle(title).build()
                ).build()
            player?.apply {
                repeatMode = Player.REPEAT_MODE_OFF
                setMediaItem(item)
                prepare()
                playWhenReady = true
            }
        } catch (e: Exception) {
            sendBroadcast(Intent(ACTION_STATE).setPackage(packageName)
                .putExtra("title", title).putExtra("playing", false)
                .putExtra("error", e.message ?: "Không thể phát tệp âm thanh"))
            stopPlayback()
        }
    }

    private fun presetCurve(preset: String): FloatArray = VutaAudioProfiles.curve(preset)

    /** Apply conservative session-scoped DSP. Final output still depends on the phone/DAC/headphones. */
    private fun attachEffects() {
        val sessionId = player?.audioSessionId ?: return
        if (sessionId == C.AUDIO_SESSION_ID_UNSET) return
        releaseEffects()
        // Equalization, bass shaping, Crystalizer and AGC are handled by the app-owned PCM DSP.
        // Do not stack Android's vendor EQ/BassBoost/Loudness effects on top of the custom chain.
        if (wideEnabled) {
            try {
                virtualizer = Virtualizer(0, sessionId).apply {
                    setStrength(420)
                    enabled = true
                }
            } catch (_: Exception) { try { virtualizer?.release() } catch (_: Exception) {}; virtualizer = null }
        }
        if (reverbEnabled) {
            try {
                presetReverb = PresetReverb(0, sessionId).apply {
                    preset = PresetReverb.PRESET_SMALLROOM
                    enabled = true
                }
            } catch (_: Exception) { try { presetReverb?.release() } catch (_: Exception) {}; presetReverb = null }
        }

    }

    private fun releaseEffects() {
        try { virtualizer?.release() } catch (_: Exception) {}
        try { presetReverb?.release() } catch (_: Exception) {}
        virtualizer = null; presetReverb = null
    }

    private fun stopPlayback() {
        fadeRunnable?.let { djHandler.removeCallbacks(it) }; fadeRunnable = null
        player?.volume = appVolume
        player?.stop()
        player?.clearMediaItems()
        releaseEffects()
        publish(false)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun notification(playing: Boolean): Notification {
        val open = PendingIntent.getActivity(this, 1, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val toggle = PendingIntent.getService(this, 2,
            Intent(this, MusicPlaybackService::class.java).setAction(ACTION_TOGGLE),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val stop = PendingIntent.getService(this, 3,
            Intent(this, MusicPlaybackService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        return NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle("VutaRide Hi-Fi · $title")
            .setContentText(if (playing) "Đang phát nhạc" else "Đã tạm dừng")
            .setContentIntent(open).setOngoing(playing).setOnlyAlertOnce(true)
            .addAction(if (playing) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play,
                if (playing) "Tạm dừng" else "Phát", toggle)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Dừng", stop).build()
    }

    private fun publish(playing: Boolean) {
        val p = player
        val position = p?.currentPosition ?: 0L
        mediaSession.setMetadata(MediaMetadata.Builder()
            .putString(MediaMetadata.METADATA_KEY_TITLE, title)
            .putString(MediaMetadata.METADATA_KEY_ARTIST, "VutaRide Hi-Fi").build())
        mediaSession.setPlaybackState(PlaybackState.Builder()
            .setActions(PlaybackState.ACTION_PLAY or PlaybackState.ACTION_PAUSE or PlaybackState.ACTION_STOP or PlaybackState.ACTION_PLAY_PAUSE or PlaybackState.ACTION_SKIP_TO_NEXT or PlaybackState.ACTION_SKIP_TO_PREVIOUS)
            .setState(if (playing) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED,
                position, if (playing) 1f else 0f).build())
        sendBroadcast(Intent(ACTION_STATE).setPackage(packageName)
            .putExtra("title", title).putExtra("playing", playing)
            .putExtra("preset", currentPreset)
            .putExtra(EXTRA_APP_VOLUME, appVolume)
            .putExtra(EXTRA_WIDE, wideEnabled).putExtra(EXTRA_REVERB, reverbEnabled))
        if (p != null) (getSystemService(NOTIFICATION_SERVICE) as NotificationManager)
            .notify(ID, notification(playing))
    }

    override fun onDestroy() {
        fadeRunnable?.let { djHandler.removeCallbacks(it) }; fadeRunnable = null
        releaseEffects()
        player?.release(); player = null
        if (::mediaSession.isInitialized) { mediaSession.isActive = false; mediaSession.release() }
        super.onDestroy()
    }
    override fun onBind(intent: Intent?): IBinder? = null
}
