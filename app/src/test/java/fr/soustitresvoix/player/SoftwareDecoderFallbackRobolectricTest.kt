package fr.soustitresvoix.player

import android.content.Context
import android.os.Looper
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlaybackException
import androidx.media3.exoplayer.RendererCapabilities
import androidx.test.core.app.ApplicationProvider
import fr.soustitresvoix.core.CapabilityStatus
import java.io.File
import java.io.IOException
import java.time.Duration
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.LooperMode

/**
 * Real PlaybackSession and Media3 backend. The FFmpeg native library is absent
 * on the JVM, so its availability is declared by the backend wrapper; the
 * instrumented FfmpegDecodingAndroidTest covers the actual native decoders.
 */
@UnstableApi
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@LooperMode(LooperMode.Mode.PAUSED)
class SoftwareDecoderFallbackRobolectricTest {
    private val context get() = ApplicationProvider.getApplicationContext<Context>()

    @Before fun resetOwnedData() {
        context.getSharedPreferences("player", Context.MODE_PRIVATE).edit().clear()
            .putBoolean("cache", false).putBoolean("narration", false).commit()
        File(context.filesDir, "media-sessions-v1").deleteRecursively()
        File(context.filesDir, "narration-journals-v1").deleteRecursively()
    }

    private fun await(message: String, condition: () -> Boolean) {
        val deadline = System.nanoTime() + 20_000_000_000L
        while (System.nanoTime() < deadline) {
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(25))
            if (condition()) return
            Thread.sleep(10)
        }
        fail(message)
    }

    private class Backend(private val delegate: PlaybackBackend) : PlaybackBackend by delegate {
        val avoided = mutableListOf<Pair<Boolean, Boolean>>()
        override fun setPlatformDecodersAvoided(video: Boolean, audio: Boolean) {
            avoided += video to audio
            delegate.setPlatformDecodersAvoided(video, audio)
        }
        override fun softwareFallbackAvailable(format: Format) =
            format.sampleMimeType in setOf(MimeTypes.VIDEO_H264, MimeTypes.AUDIO_AC3)
    }

    private class Components : PlaybackComponents by DefaultPlaybackComponents {
        lateinit var backend: Backend
        override fun createPlayback(context: Context, preferences: PlayerPreferences, movieAudio: MovieAudio,
            videoRenderer: VideoRendererFactory): PlaybackBackend =
            Backend(DefaultPlaybackComponents.createPlayback(context, preferences, movieAudio, videoRenderer))
                .also { backend = it }
    }

    private fun rendererFailure(mime: String, rendererName: String = "MediaCodecVideoRenderer",
        code: Int = PlaybackException.ERROR_CODE_DECODING_FAILED) = ExoPlaybackException.createForRenderer(
        IllegalStateException("Synthetic decoder failure"), rendererName, 0,
        Format.Builder().setSampleMimeType(mime).build(), C.FORMAT_HANDLED, false, code)

    private val demo get() = SavedMedia("android.resource://${context.packageName}/${R.raw.demonstration}", "Synthetic demonstration")

    @Test fun platformFailuresSwitchOnceEachTrackTypeAndOnlyForTheSameMedia() {
        val components = Components()
        val messages = mutableListOf<String>()
        val session = PlaybackSession(context, PlayerPreferences(context), {}, { value, _ -> messages += value }, {}, components)
        try {
            session.open(demo)
            await("Demonstration did not become ready") { session.player.playbackState == Player.STATE_READY }
            assertEquals(listOf(false to false), components.backend.avoided)

            // Errors FFmpeg cannot fix keep the normal failure path.
            assertFalse(session.retryWithSoftwareDecoder(ExoPlaybackException.createForSource(
                IOException("Synthetic read failure"), PlaybackException.ERROR_CODE_IO_UNSPECIFIED)))
            assertFalse(session.retryWithSoftwareDecoder(rendererFailure(MimeTypes.VIDEO_AV1)))
            assertFalse(session.retryWithSoftwareDecoder(rendererFailure(MimeTypes.VIDEO_H264,
                code = PlaybackException.ERROR_CODE_DRM_UNSPECIFIED)))
            // A failure of FFmpeg itself never loops back.
            assertFalse(session.retryWithSoftwareDecoder(rendererFailure(MimeTypes.VIDEO_H264, FfmpegVideoRenderer.NAME)))
            assertEquals(listOf(false to false), components.backend.avoided)

            assertTrue(session.retryWithSoftwareDecoder(rendererFailure(MimeTypes.VIDEO_H264)))
            assertEquals(false to false, components.backend.avoided.first())
            assertEquals(true to false, components.backend.avoided.last())
            assertTrue(messages.last().contains("décodage logiciel FFmpeg"))
            assertEquals(demo.uri, session.media?.uri)
            await("Reopened demonstration did not become ready") { session.player.playbackState == Player.STATE_READY }
            // Same media: the video flag stays, audio may still fall back once.
            assertFalse(session.retryWithSoftwareDecoder(rendererFailure(MimeTypes.VIDEO_H264)))
            assertTrue(session.retryWithSoftwareDecoder(rendererFailure(MimeTypes.AUDIO_AC3, "MediaCodecAudioRenderer",
                PlaybackException.ERROR_CODE_DECODER_INIT_FAILED)))
            assertEquals(true to true, components.backend.avoided.last())
            assertFalse(session.retryWithSoftwareDecoder(rendererFailure(MimeTypes.AUDIO_AC3, "MediaCodecAudioRenderer")))

            // Another media starts again with the phone's decoders.
            session.open(SavedMedia(demo.uri + "?other", "Another synthetic media"))
            assertEquals(false to false, components.backend.avoided.last())
        } finally {
            session.close()
        }
    }

    @Test fun withoutTheNativeLibraryFfmpegNeverClaimsAFormat() {
        assertEquals("h264", FfmpegVideoSupport.codecName(MimeTypes.VIDEO_H264))
        assertEquals("hevc", FfmpegVideoSupport.codecName(MimeTypes.VIDEO_H265))
        assertEquals("mpeg4", FfmpegVideoSupport.codecName(MimeTypes.VIDEO_DIVX))
        assertEquals("vc1", FfmpegVideoSupport.codecName(MimeTypes.VIDEO_VC1))
        assertNull(FfmpegVideoSupport.codecName(MimeTypes.VIDEO_AV1))
        assertNull(FfmpegVideoSupport.codecName(MimeTypes.AUDIO_AC3))
        assertNull(FfmpegVideoSupport.codecName(null))
        val renderer = FfmpegVideoRenderer(0, null, null, 0)
        val h264 = Format.Builder().setSampleMimeType(MimeTypes.VIDEO_H264).build()
        assertEquals(C.FORMAT_UNSUPPORTED_SUBTYPE, RendererCapabilities.getFormatSupport(renderer.supportsFormat(h264)))
        val audio = Format.Builder().setSampleMimeType(MimeTypes.AUDIO_AC3).build()
        assertEquals(C.FORMAT_UNSUPPORTED_TYPE, RendererCapabilities.getFormatSupport(renderer.supportsFormat(audio)))
        val backend = Media3PlaybackBackend(context, PlayerPreferences(context), Media3MovieAudio(), CinemaVideoRendererFactory())
        try {
            assertFalse(backend.softwareFallbackAvailable(h264))
            assertFalse(backend.softwareFallbackAvailable(audio))
            assertEquals(CapabilityStatus.UNAVAILABLE, backend.diagnosticCapabilities().single { it.id == "video.ffmpeg" }.status)
        } finally {
            backend.close()
        }
    }

}
