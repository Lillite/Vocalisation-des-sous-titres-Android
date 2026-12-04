package fr.soustitresvoix.player

import android.os.Handler
import android.view.Surface
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.decoder.CryptoConfig
import androidx.media3.decoder.DecoderException
import androidx.media3.decoder.DecoderInputBuffer
import androidx.media3.decoder.SimpleDecoder
import androidx.media3.decoder.VideoDecoderOutputBuffer
import androidx.media3.decoder.ffmpeg.FfmpegLibrary
import androidx.media3.exoplayer.DecoderReuseEvaluation
import androidx.media3.exoplayer.RendererCapabilities
import androidx.media3.exoplayer.video.DecoderVideoRenderer
import androidx.media3.exoplayer.video.VideoRendererEventListener
import java.util.concurrent.atomic.AtomicLong

/** Video formats the bundled FFmpeg decoders can handle when the phone cannot. */
@UnstableApi
object FfmpegVideoSupport {
    /** Prefix of every decoder name reported to diagnostics and analytics. */
    const val DECODER_NAME_PREFIX = "ffmpeg-video-"

    /** FFmpeg decoder name for a sample MIME type, or null when not bundled. */
    fun codecName(mimeType: String?): String? = when (mimeType) {
        MimeTypes.VIDEO_H264 -> "h264"
        MimeTypes.VIDEO_H265 -> "hevc"
        MimeTypes.VIDEO_MPEG -> "mpeg1video"
        MimeTypes.VIDEO_MPEG2 -> "mpeg2video"
        MimeTypes.VIDEO_MP4V, MimeTypes.VIDEO_DIVX -> "mpeg4"
        MimeTypes.VIDEO_H263 -> "h263"
        MimeTypes.VIDEO_VC1 -> "vc1"
        MimeTypes.VIDEO_VP8 -> "vp8"
        MimeTypes.VIDEO_VP9 -> "vp9"
        MimeTypes.VIDEO_MJPEG -> "mjpeg"
        else -> null
    }

    /** True when the native library is packaged and contains this decoder. */
    fun isAvailable(codecName: String): Boolean =
        FfmpegLibrary.isAvailable() && runCatching { nativeHasDecoder(codecName) }.getOrDefault(false)

    @JvmStatic private external fun nativeHasDecoder(name: String): Boolean
}

@UnstableApi
class FfmpegVideoDecoderException(message: String, cause: Throwable? = null) : DecoderException(message, cause)

/**
 * Software decoder on Media3's decoder thread. FFmpeg may reorder pictures and,
 * with frame threads, return them a few packets later: the output keeps the
 * picture's own timestamp, and a packet without a picture yet is skipped.
 */
@UnstableApi
class FfmpegVideoDecoder(
    format: Format,
    private val codecName: String,
    numInputBuffers: Int,
    numOutputBuffers: Int,
    initialInputBufferSize: Int,
    threads: Int
) : SimpleDecoder<DecoderInputBuffer, VideoDecoderOutputBuffer, FfmpegVideoDecoderException>(
    // SimpleDecoder fills both arrays with createInputBuffer/createOutputBuffer.
    @Suppress("UNCHECKED_CAST") (arrayOfNulls<DecoderInputBuffer>(numInputBuffers) as Array<DecoderInputBuffer>),
    @Suppress("UNCHECKED_CAST") (arrayOfNulls<VideoDecoderOutputBuffer>(numOutputBuffers) as Array<VideoDecoderOutputBuffer>)
) {
    private val context: Long
    @Volatile var outputMode: Int = C.VIDEO_OUTPUT_MODE_NONE

    init {
        if (!FfmpegLibrary.isAvailable()) throw FfmpegVideoDecoderException("FFmpeg native library unavailable")
        val extraData = format.initializationData.takeIf { it.isNotEmpty() }?.let { parts ->
            ByteArray(parts.sumOf { it.size }).also { joined ->
                var offset = 0
                for (part in parts) { part.copyInto(joined, offset); offset += part.size }
            }
        }
        context = nativeInit(codecName, extraData, format.width, format.height, threads)
        if (context == 0L) throw FfmpegVideoDecoderException("FFmpeg $codecName decoder initialization failed")
        setInitialInputBufferSize(initialInputBufferSize)
    }

    override fun getName(): String = FfmpegVideoSupport.DECODER_NAME_PREFIX + codecName

    override fun createInputBuffer() = DecoderInputBuffer(DecoderInputBuffer.BUFFER_REPLACEMENT_MODE_DIRECT)

    override fun createOutputBuffer() = VideoDecoderOutputBuffer { releaseOutputBuffer(it) }

    override fun createUnexpectedDecodeException(error: Throwable) =
        FfmpegVideoDecoderException("Unexpected FFmpeg video decode error", error)

    override fun decode(
        inputBuffer: DecoderInputBuffer, outputBuffer: VideoDecoderOutputBuffer, reset: Boolean
    ): FfmpegVideoDecoderException? {
        if (reset) nativeFlush(context)
        val data = inputBuffer.data ?: return FfmpegVideoDecoderException("Missing FFmpeg input data")
        when (nativeDecode(context, data, data.limit(), inputBuffer.timeUs)) {
            RESULT_NO_FRAME -> {
                outputBuffer.init(inputBuffer.timeUs, outputMode, null)
                outputBuffer.shouldBeSkipped = true
                return null
            }
            RESULT_FRAME -> Unit
            else -> return FfmpegVideoDecoderException("FFmpeg $codecName decode error")
        }
        val timeUs = nativeFrameTimeUs(context, inputBuffer.timeUs)
        outputBuffer.init(timeUs, outputMode, null)
        if (!isAtLeastOutputStartTimeUs(timeUs)) {
            nativeDropFrame(context)
            outputBuffer.shouldBeSkipped = true
            return null
        }
        if (nativeCopyFrame(context, outputBuffer) != RESULT_FRAME) {
            return FfmpegVideoDecoderException("FFmpeg $codecName picture conversion failed")
        }
        outputBuffer.format = inputBuffer.format
        return null
    }

    /** Returns true when the picture reached the Surface. Called on the playback thread. */
    fun renderToSurface(outputBuffer: VideoDecoderOutputBuffer, surface: Surface): Boolean {
        val data = outputBuffer.data ?: return false
        return nativeRender(context, surface, data, outputBuffer.width, outputBuffer.height,
            outputBuffer.yStride, outputBuffer.uvStride) == RESULT_FRAME
    }

    /** Called on the playback thread when the output Surface changes or is removed. */
    fun releaseSurface() = nativeReleaseSurface(context)

    override fun release() {
        super.release()
        nativeRelease(context)
    }

    private external fun nativeInit(name: String, extraData: ByteArray?, width: Int, height: Int, threads: Int): Long
    private external fun nativeDecode(context: Long, data: java.nio.ByteBuffer, size: Int, timeUs: Long): Int
    private external fun nativeFrameTimeUs(context: Long, fallbackTimeUs: Long): Long
    private external fun nativeDropFrame(context: Long)
    private external fun nativeCopyFrame(context: Long, outputBuffer: VideoDecoderOutputBuffer): Int
    private external fun nativeFlush(context: Long)
    private external fun nativeRender(context: Long, surface: Surface, data: java.nio.ByteBuffer,
        width: Int, height: Int, yStride: Int, uvStride: Int): Int
    private external fun nativeReleaseSurface(context: Long)
    private external fun nativeRelease(context: Long)

    private companion object {
        // Keep in sync with ffmpeg_video_jni.cc.
        const val RESULT_FRAME = 0
        const val RESULT_NO_FRAME = 1
    }
}

/**
 * Software video renderer placed after the platform renderer: Media3 selects it
 * only for a format the phone's decoders do not handle, or when the session
 * asks to avoid them after a platform decoding failure.
 */
@UnstableApi
class FfmpegVideoRenderer(
    allowedJoiningTimeMs: Long,
    eventHandler: Handler?,
    eventListener: VideoRendererEventListener?,
    maxDroppedFramesToNotify: Int
) : DecoderVideoRenderer(allowedJoiningTimeMs, eventHandler, eventListener, maxDroppedFramesToNotify) {
    private var decoder: FfmpegVideoDecoder? = null
    private var lastSurface: Surface? = null

    override fun getName(): String = NAME

    override fun supportsFormat(format: Format): Int {
        val mime = format.sampleMimeType
        if (mime == null || !MimeTypes.isVideo(mime)) return RendererCapabilities.create(C.FORMAT_UNSUPPORTED_TYPE)
        val codec = FfmpegVideoSupport.codecName(mime) ?: return RendererCapabilities.create(C.FORMAT_UNSUPPORTED_SUBTYPE)
        if (!FfmpegVideoSupport.isAvailable(codec)) return RendererCapabilities.create(C.FORMAT_UNSUPPORTED_SUBTYPE)
        if (format.cryptoType != C.CRYPTO_TYPE_NONE) return RendererCapabilities.create(C.FORMAT_UNSUPPORTED_DRM)
        return RendererCapabilities.create(C.FORMAT_HANDLED, RendererCapabilities.ADAPTIVE_SEAMLESS,
            RendererCapabilities.TUNNELING_NOT_SUPPORTED)
    }

    override fun createDecoder(format: Format, cryptoConfig: CryptoConfig?): FfmpegVideoDecoder {
        val codec = FfmpegVideoSupport.codecName(format.sampleMimeType)
            ?: throw FfmpegVideoDecoderException("Unsupported video format for FFmpeg")
        val inputSize = if (format.maxInputSize != Format.NO_VALUE) format.maxInputSize else DEFAULT_INPUT_BUFFER_SIZE
        val threads = Runtime.getRuntime().availableProcessors().coerceIn(1, MAX_THREADS)
        // Frame threads keep several pictures in flight: give the pipeline room.
        return FfmpegVideoDecoder(format, codec, BUFFER_COUNT, BUFFER_COUNT, inputSize, threads)
            .also { created -> created.outputMode = currentOutputMode; decoder = created }
    }

    private var currentOutputMode = C.VIDEO_OUTPUT_MODE_NONE

    override fun renderOutputBufferToSurface(outputBuffer: VideoDecoderOutputBuffer, surface: Surface) {
        val active = decoder ?: run {
            outputBuffer.release()
            throw FfmpegVideoDecoderException("FFmpeg video decoder is not initialized")
        }
        try {
            if (lastSurface !== surface) {
                active.releaseSurface()
                lastSurface = surface
            }
            if (active.renderToSurface(outputBuffer, surface)) renderedPictures.incrementAndGet()
        } finally {
            outputBuffer.release()
        }
    }

    override fun setDecoderOutputMode(outputMode: Int) {
        currentOutputMode = outputMode
        decoder?.outputMode = outputMode
        if (outputMode == C.VIDEO_OUTPUT_MODE_NONE) {
            decoder?.releaseSurface()
            lastSurface = null
        }
    }

    override fun canReuseDecoder(decoderName: String, oldFormat: Format, newFormat: Format): DecoderReuseEvaluation {
        val sameMime = oldFormat.sampleMimeType == newFormat.sampleMimeType
        val sameInitialization = oldFormat.initializationDataEquals(newFormat)
        return when {
            !sameMime -> DecoderReuseEvaluation(decoderName, oldFormat, newFormat,
                DecoderReuseEvaluation.REUSE_RESULT_NO, DecoderReuseEvaluation.DISCARD_REASON_MIME_TYPE_CHANGED)
            !sameInitialization -> DecoderReuseEvaluation(decoderName, oldFormat, newFormat,
                DecoderReuseEvaluation.REUSE_RESULT_NO, DecoderReuseEvaluation.DISCARD_REASON_INITIALIZATION_DATA_CHANGED)
            else -> DecoderReuseEvaluation(decoderName, oldFormat, newFormat,
                DecoderReuseEvaluation.REUSE_RESULT_YES_WITHOUT_RECONFIGURATION, 0)
        }
    }

    override fun onDisabled() {
        try {
            super.onDisabled()
        } finally {
            decoder = null
            lastSurface = null
        }
    }

    companion object {
        const val NAME = "FfmpegVideoRenderer"
        private const val DEFAULT_INPUT_BUFFER_SIZE = 2 * 1024 * 1024
        private const val BUFFER_COUNT = 8
        private const val MAX_THREADS = 8
        /** Pictures actually posted to a Surface, for diagnostics and instrumentation. */
        val renderedPictures = AtomicLong()
    }
}
