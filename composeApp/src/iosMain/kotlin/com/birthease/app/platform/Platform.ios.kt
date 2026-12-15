package com.birthease.app.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import com.birthease.app.domain.model.HapticCue
import com.birthease.app.resources.Res
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.ExperimentalResourceApi
import platform.AVFAudio.AVAudioPlayer
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryOptionDuckOthers
import platform.AVFAudio.AVAudioSessionCategoryPlayback
import platform.AVFAudio.AVSpeechBoundary
import platform.AVFAudio.AVSpeechSynthesisVoice
import platform.AVFAudio.AVSpeechSynthesizer
import platform.AVFAudio.AVSpeechUtterance
import platform.AVFAudio.AVSpeechUtteranceDefaultSpeechRate
import platform.AVFAudio.setActive
import platform.Foundation.NSData
import platform.Foundation.create
import platform.Foundation.setValue
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.UIKit.UIImpactFeedbackGenerator
import platform.UIKit.UIImpactFeedbackStyle
import platform.UIKit.UIViewController

@Composable
actual fun KeepScreenOn() {
    DisposableEffect(Unit) {
        UIApplication.sharedApplication.setIdleTimerDisabled(true)
        onDispose { UIApplication.sharedApplication.setIdleTimerDisabled(false) }
    }
}

/**
 * Lets chimes and the voice coach keep playing in eyes-closed mode and with the screen locked
 * (requires `UIBackgroundModes: audio` in Info.plist). Ducks rather than stops the user's own music.
 */
@OptIn(ExperimentalForeignApi::class)
internal fun activatePlaybackSession() {
    val session = AVAudioSession.sharedInstance()
    session.setCategory(AVAudioSessionCategoryPlayback, withOptions = AVAudioSessionCategoryOptionDuckOthers, error = null)
    session.setActive(true, error = null)
}

class IosHapticEngine : HapticEngine {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var job: Job? = null
    private val light = UIImpactFeedbackGenerator(style = UIImpactFeedbackStyle.UIImpactFeedbackStyleLight)
    private val medium = UIImpactFeedbackGenerator(style = UIImpactFeedbackStyle.UIImpactFeedbackStyleMedium)

    override fun play(cue: HapticCue) {
        job?.cancel()
        job = scope.launch {
            when (cue) {
                HapticCue.NONE -> Unit
                HapticCue.SOFT_TICK -> light.impactOccurredWithIntensity(0.5)
                HapticCue.TRANSITION -> medium.impactOccurredWithIntensity(0.7)
                HapticCue.INHALE_RISE -> sequence(light, listOf(0.3, 0.5, 0.7, 0.9), gapMillis = 120)
                HapticCue.EXHALE_FALL -> sequence(light, listOf(0.9, 0.65, 0.45, 0.25), gapMillis = 160)
                HapticCue.DOUBLE_PULSE -> sequence(medium, listOf(0.8, 0.8), gapMillis = 140)
            }
        }
    }

    private suspend fun sequence(generator: UIImpactFeedbackGenerator, intensities: List<Double>, gapMillis: Long) {
        generator.prepare()
        intensities.forEach {
            generator.impactOccurredWithIntensity(it)
            delay(gapMillis)
        }
    }

    override fun stop() {
        job?.cancel()
    }
}

class IosSoundPlayer : SoundPlayer {

    private val players = mutableMapOf<SoundCue, AVAudioPlayer>()

    @OptIn(ExperimentalResourceApi::class, ExperimentalForeignApi::class)
    override suspend fun preload() {
        activatePlaybackSession()
        SoundCue.entries.forEach { cue ->
            if (cue in players) return@forEach
            val data = Res.readBytes(cue.resourcePath).toNSData()
            AVAudioPlayer(data = data, error = null).also {
                it.prepareToPlay()
                players[cue] = it
            }
        }
    }

    override fun play(cue: SoundCue, volume: Float) {
        val player = players[cue] ?: return
        player.volume = volume.coerceIn(0f, 1f)
        player.currentTime = 0.0
        player.play()
    }

    override fun release() {
        players.values.forEach { it.stop() }
        players.clear()
    }
}

class IosVoiceCoach : VoiceCoach {

    private val synthesizer = AVSpeechSynthesizer()

    override fun speak(text: String, languageTag: String) {
        // No installed voice for this language: skip rather than read Hebrew/Russian with an English voice.
        val voice = AVSpeechSynthesisVoice.voiceWithLanguage(languageTag) ?: return
        activatePlaybackSession()
        synthesizer.stopSpeakingAtBoundary(AVSpeechBoundary.AVSpeechBoundaryImmediate)
        val utterance = AVSpeechUtterance.speechUtteranceWithString(text).apply {
            rate = AVSpeechUtteranceDefaultSpeechRate * 0.85f
            pitchMultiplier = 0.95f
            this.voice = voice
        }
        synthesizer.speakUtterance(utterance)
    }

    override fun stop() {
        synthesizer.stopSpeakingAtBoundary(AVSpeechBoundary.AVSpeechBoundaryImmediate)
    }

    override fun shutdown() = stop()
}

class IosShareService : ShareService {
    override fun shareText(subject: String, text: String) {
        val controller = UIActivityViewController(activityItems = listOf(text), applicationActivities = null)
        controller.setValue(subject, forKey = "subject")
        topViewController()?.presentViewController(controller, animated = true, completion = null)
    }

    private fun topViewController(): UIViewController? {
        var top = UIApplication.sharedApplication.keyWindow?.rootViewController
        while (top?.presentedViewController != null) top = top.presentedViewController
        return top
    }
}

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
private fun ByteArray.toNSData(): NSData = usePinned { pinned ->
    NSData.create(bytes = pinned.addressOf(0), length = size.toULong())
}
