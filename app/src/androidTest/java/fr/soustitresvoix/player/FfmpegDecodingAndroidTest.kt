package fr.soustitresvoix.player

import android.content.Context
import android.net.Uri
import android.os.SystemClock
import androidx.media3.common.C
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.decoder.ffmpeg.FfmpegLibrary
import androidx.media3.exoplayer.ExoPlaybackException
import androidx.media3.exoplayer.analytics.AnalyticsListener
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.util.Collections
import java.util.concurrent.atomic.AtomicReference
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Real FFmpeg decoders in the release test APK, on synthetic media only: a
 * H.264 High 10 + AC-3 file that phone decoders reject, and a simulated
 * platform failure that must switch the same session to FFmpeg.
 */
@UnstableApi
@RunWith(AndroidJUnit4::class)
class FfmpegDecodingAndroidTest {
    private val instrument get() = InstrumentationRegistry.getInstrumentation()

    @Before fun resetPreferences() {
        instrument.targetContext.getSharedPreferences("player", Context.MODE_PRIVATE).edit().clear()
            .putBoolean("cache", false).putBoolean("narration", false).putInt("orientation", 0).commit()
        instrument.targetContext.getSharedPreferences("playback-measurements", Context.MODE_PRIVATE).edit().clear().commit()
    }

    private fun waitFor(message: String, timeoutMs: Long = 30_000, condition: () -> Boolean) {
        val deadline = SystemClock.elapsedRealtime() + timeoutMs
        while (SystemClock.elapsedRealtime() < deadline) {
            var ready = false
            instrument.runOnMainSync { ready = condition() }
            if (ready) return
            Thread.sleep(40)
        }
        fail(message)
    }

    private fun fixture(name: String): File = File(instrument.targetContext.cacheDir, "ffmpeg-$name").also { file ->
        instrument.context.assets.open("ffmpeg/$name").use { input ->
            file.outputStream().use { output -> input.copyTo(output) }
        }
    }

    private class Decoders : AnalyticsListener {
        val video: MutableList<String> = Collections.synchronizedList(mutableListOf())
        val audio: MutableList<String> = Collections.synchronizedList(mutableListOf())
        override fun onVideoDecoderInitialized(eventTime: AnalyticsListener.EventTime, decoderName: String,
            initializedTimestampMs: Long, initializationDurationMs: Long) { video += decoderName }
        override fun onAudioDecoderInitialized(eventTime: AnalyticsListener.EventTime, decoderName: String,
            initializedTimestampMs: Long, initializationDurationMs: Long) { audio += decoderName }
    }

    @Test fun nativeLibraryContainsEveryPinnedDecoder() {
        assertTrue("libffmpegJNI.so must load in the application", FfmpegLibrary.isAvailable())
        for (mime in listOf(MimeTypes.VIDEO_H264, MimeTypes.VIDEO_H265, MimeTypes.VIDEO_MPEG, MimeTypes.VIDEO_MPEG2,
            MimeTypes.VIDEO_MP4V, MimeTypes.VIDEO_DIVX, MimeTypes.VIDEO_H263, MimeTypes.VIDEO_VC1,
            MimeTypes.VIDEO_VP8, MimeTypes.VIDEO_VP9, MimeTypes.VIDEO_MJPEG)) {
            val codec = requireNotNull(FfmpegVideoSupport.codecName(mime)) { mime }
            assertTrue("FFmpeg video decoder $codec is missing", FfmpegVideoSupport.isAvailable(codec))
        }
        for (mime in listOf(MimeTypes.AUDIO_AC3, MimeTypes.AUDIO_E_AC3, MimeTypes.AUDIO_DTS, MimeTypes.AUDIO_TRUEHD,
            MimeTypes.AUDIO_MPEG, MimeTypes.AUDIO_AAC, MimeTypes.AUDIO_VORBIS, MimeTypes.AUDIO_OPUS,
            MimeTypes.AUDIO_FLAC, MimeTypes.AUDIO_ALAC)) {
            assertTrue("FFmpeg audio decoder for $mime is missing", FfmpegLibrary.supportsFormat(mime))
        }
    }

    @Test fun h264High10WithAc3PlaysThroughFfmpegAndReachesTheSurface() {
        val video = fixture("h264_high10_ac3.mkv")
        val errors = Collections.synchronizedList(mutableListOf<String>())
        val decoders = Decoders()
        val activity = AtomicReference<MainActivity>()
        try {
            ActivityScenario.launch(MainActivity::class.java).use { scenario ->
                scenario.onActivity { current ->
                    activity.set(current)
                    (current.session.playback as Media3PlaybackBackend).exoPlayer.addAnalyticsListener(decoders)
                    current.session.player.addListener(object : Player.Listener {
                        override fun onPlayerError(error: PlaybackException) { errors += error.errorCodeName }
                    })
                    current.session.open(SavedMedia(Uri.fromFile(video).toString(), "Synthetic H.264 High 10 fixture"))
                }
                waitFor("The High 10 fixture did not become ready: $errors") {
                    activity.get().session.player.playbackState == Player.STATE_READY
                }
                val renderedBefore = FfmpegVideoRenderer.renderedPictures.get()
                scenario.onActivity { current -> current.session.play() }
                waitFor("FFmpeg did not render High 10 pictures: video=${decoders.video} audio=${decoders.audio} errors=$errors") {
                    val player = activity.get().session.player
                    player.currentPosition >= 1_500 && FfmpegVideoRenderer.renderedPictures.get() - renderedBefore >= 12
                }
                scenario.onActivity { current ->
                    current.session.pause()
                    assertTrue("No error expected: $errors", errors.isEmpty())
                    assertNull(current.session.player.playerError)
                    assertEquals(listOf(FfmpegVideoSupport.DECODER_NAME_PREFIX + "h264"), decoders.video.distinct())
                    assertTrue("AC-3 must use the bundled FFmpeg decoder: ${decoders.audio}",
                        decoders.audio.isNotEmpty() && decoders.audio.all { it.startsWith("ffmpeg") })
                    assertTrue(current.session.videoDecoder.startsWith(FfmpegVideoSupport.DECODER_NAME_PREFIX))
                    val format = requireNotNull(current.session.video.format)
                    assertEquals(320, format.width)
                    assertEquals(180, format.height)
                }
            }
        } finally {
            video.delete()
        }
    }

    @Test fun platformDecoderFailureSwitchesTheSameSessionToFfmpeg() {
        val decoders = Decoders()
        val errors = Collections.synchronizedList(mutableListOf<String>())
        val activity = AtomicReference<MainActivity>()
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { current ->
                activity.set(current)
                (current.session.playback as Media3PlaybackBackend).exoPlayer.addAnalyticsListener(decoders)
                current.session.player.addListener(object : Player.Listener {
                    override fun onPlayerError(error: PlaybackException) { errors += error.errorCodeName }
                })
                current.session.open(SavedMedia(
                    "android.resource://${current.packageName}/${R.raw.demonstration}", "Synthetic 8-bit fixture"))
            }
            waitFor("The 8-bit demonstration did not become ready") {
                activity.get().session.player.playbackState == Player.STATE_READY
            }
            scenario.onActivity { current -> current.session.play() }
            // The phone decoder (and its effects pipeline) first owns the Surface.
            waitFor("The platform decoder did not start: ${decoders.video}") {
                val session = activity.get().session
                session.player.currentPosition >= 500 && decoders.video.isNotEmpty() &&
                    decoders.video.none { it.startsWith(FfmpegVideoSupport.DECODER_NAME_PREFIX) }
            }
            val renderedBefore = FfmpegVideoRenderer.renderedPictures.get()
            scenario.onActivity { current ->
                val session = current.session
                val format = requireNotNull(session.video.format)
                val failure = ExoPlaybackException.createForRenderer(
                    IllegalStateException("Simulated platform decoder failure"), "MediaCodecVideoRenderer",
                    0, format, C.FORMAT_HANDLED, false, PlaybackException.ERROR_CODE_DECODING_FAILED)
                assertTrue("A platform failure on H.264 must switch to FFmpeg", session.retryWithSoftwareDecoder(failure))
                assertFalse("The same media must not loop between decoders", session.retryWithSoftwareDecoder(failure))
            }
            waitFor("FFmpeg did not take over and draw on the reattached Surface: video=${decoders.video} errors=$errors") {
                decoders.video.lastOrNull() == FfmpegVideoSupport.DECODER_NAME_PREFIX + "h264" &&
                    FfmpegVideoRenderer.renderedPictures.get() - renderedBefore >= 6 &&
                    activity.get().session.player.isPlaying
            }
            scenario.onActivity { current ->
                current.session.pause()
                assertTrue("No error expected: $errors", errors.isEmpty())
                assertTrue(current.session.videoDecoder.startsWith(FfmpegVideoSupport.DECODER_NAME_PREFIX))
            }
        }
    }
}
