package com.birthease.app.platform

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView
import com.birthease.app.domain.model.HapticCue
import com.birthease.app.resources.Res
import java.io.File
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.ExperimentalResourceApi

@Composable
actual fun KeepScreenOn() {
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
}

class AndroidHapticEngine(context: Context) : HapticEngine {

    private val vibrator: Vibrator? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }

    override fun play(cue: HapticCue) {
        val v = vibrator?.takeIf { it.hasVibrator() } ?: return
        val effect = when (cue) {
            HapticCue.NONE -> return
            HapticCue.SOFT_TICK -> oneShot(v, 20, 80)
            HapticCue.TRANSITION -> oneShot(v, 45, 140)
            // Rising swell: gentle → stronger, felt with eyes closed as "breathe in".
            HapticCue.INHALE_RISE -> waveform(v, longArrayOf(0, 60, 60, 60, 60, 80), intArrayOf(0, 50, 0, 110, 0, 180))
            // Falling taper: stronger → fading, "breathe out".
            HapticCue.EXHALE_FALL -> waveform(v, longArrayOf(0, 80, 80, 60, 100, 50), intArrayOf(0, 160, 0, 90, 0, 40))
            HapticCue.DOUBLE_PULSE -> waveform(v, longArrayOf(0, 50, 90, 50), intArrayOf(0, 170, 0, 170))
        }
        v.vibrate(effect)
    }

    override fun stop() {
        vibrator?.cancel()
    }

    private fun oneShot(v: Vibrator, millis: Long, amplitude: Int): VibrationEffect =
        VibrationEffect.createOneShot(millis, if (v.hasAmplitudeControl()) amplitude else VibrationEffect.DEFAULT_AMPLITUDE)

    private fun waveform(v: Vibrator, timings: LongArray, amplitudes: IntArray): VibrationEffect =
        if (v.hasAmplitudeControl()) {
            VibrationEffect.createWaveform(timings, amplitudes, -1)
        } else {
            VibrationEffect.createWaveform(timings, -1)
        }
}

class AndroidSoundPlayer(private val context: Context) : SoundPlayer {

    private val soundPool: SoundPool = SoundPool.Builder()
        .setMaxStreams(3)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .build()

    private val soundIds = mutableMapOf<SoundCue, Int>()

    @OptIn(ExperimentalResourceApi::class)
    override suspend fun preload() {
        if (soundIds.size == SoundCue.entries.size) return
        withContext(Dispatchers.IO) {
            SoundCue.entries.forEach { cue ->
                if (cue in soundIds) return@forEach
                // SoundPool needs a file path; copy the bundled resource to the cache once.
                val file = File(context.cacheDir, cue.resourcePath.substringAfterLast('/'))
                if (!file.exists()) file.writeBytes(Res.readBytes(cue.resourcePath))
                soundIds[cue] = soundPool.load(file.absolutePath, 1)
            }
        }
    }

    override fun play(cue: SoundCue, volume: Float) {
        val id = soundIds[cue] ?: return
        val v = volume.coerceIn(0f, 1f)
        soundPool.play(id, v, v, 1, 0, 1f)
    }

    override fun release() {
        soundPool.release()
        soundIds.clear()
    }
}

class AndroidVoiceCoach(context: Context) : VoiceCoach {

    private var ready = false
    private var pending: Pair<String, String>? = null
    private var currentTag: String? = null

    private val tts: TextToSpeech = TextToSpeech(context.applicationContext) { status ->
        ready = status == TextToSpeech.SUCCESS
        if (ready) {
            configure()
            pending?.let { (text, tag) -> speak(text, tag) }
            pending = null
        }
    }

    private fun configure() {
        tts.setSpeechRate(0.85f) // calm, unhurried
        tts.setPitch(0.95f)
        tts.setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_ACCESSIBILITY)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build(),
        )
    }

    override fun speak(text: String, languageTag: String) {
        if (!ready) {
            pending = text to languageTag
            return
        }
        if (languageTag != currentTag) {
            val result = tts.setLanguage(Locale.forLanguageTag(languageTag))
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                // No voice for this language on the device: stay silent rather than mispronounce.
                currentTag = null
                return
            }
            currentTag = languageTag
        }
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, Bundle.EMPTY, "birthease-cue")
    }

    override fun stop() {
        pending = null
        if (ready) tts.stop()
    }

    override fun shutdown() {
        tts.stop()
        tts.shutdown()
    }
}

class AndroidShareService(private val context: Context) : ShareService {
    override fun shareText(subject: String, text: String) {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val chooser = Intent.createChooser(send, subject).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }
}
