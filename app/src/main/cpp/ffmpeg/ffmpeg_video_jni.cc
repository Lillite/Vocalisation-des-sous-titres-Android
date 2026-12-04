/*
 * Software video decoding with FFmpeg for streams the phone's codecs cannot
 * decode (for example H.264 High 10 "Hi10P"). Frames are converted to 8-bit
 * I420 in the output buffer supplied by Media3, then copied to the Surface as
 * YV12, following the approach of Media3's libvpx extension.
 *
 * Threading contract (enforced by the Kotlin owner):
 *  - decode/copy/drop/flush run on the decoder thread of Media3's SimpleDecoder;
 *  - render runs on the playback thread and touches only the window and the
 *    already converted output buffer;
 *  - release runs after the decoder thread has stopped.
 */
#include <android/log.h>
#include <android/native_window.h>
#include <android/native_window_jni.h>
#include <jni.h>

#include <cstdint>
#include <cstring>

extern "C" {
#include <libavcodec/avcodec.h>
#include <libavutil/error.h>
#include <libavutil/frame.h>
#include <libavutil/pixdesc.h>
#include <libswscale/swscale.h>
}

#define LOG_TAG "ffmpeg_video_jni"
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

namespace {

// Keep in sync with FfmpegVideoDecoder.kt.
constexpr jint kResultFrame = 0;
constexpr jint kResultNoFrame = 1;
constexpr jint kResultError = -1;

// https://developer.android.com/reference/android/graphics/ImageFormat#YV12
constexpr int32_t kImageFormatYV12 = 0x32315659;

// VideoDecoderOutputBuffer colorspace constants.
constexpr jint kColorspaceUnknown = 0;
constexpr jint kColorspaceBt601 = 1;
constexpr jint kColorspaceBt709 = 2;
constexpr jint kColorspaceBt2020 = 3;

struct VideoContext {
  AVCodecContext* codec = nullptr;
  AVPacket* packet = nullptr;
  AVFrame* frame = nullptr;
  bool frameReady = false;
  SwsContext* sws = nullptr;
  ANativeWindow* window = nullptr;
  jobject surface = nullptr;  // Global reference identifying the window's Surface.
  int windowWidth = 0;
  int windowHeight = 0;
};

jmethodID gInitForYuvFrame = nullptr;
jfieldID gDataField = nullptr;

inline int alignTo16(int value) { return (value + 15) & ~15; }

void logError(const char* where, int error) {
  char message[AV_ERROR_MAX_STRING_SIZE] = {0};
  av_strerror(error, message, sizeof(message));
  LOGE("%s: %s (%d)", where, message, error);
}

bool cacheJavaMembers(JNIEnv* env, jobject outputBuffer) {
  if (gInitForYuvFrame != nullptr && gDataField != nullptr) return true;
  jclass bufferClass = env->GetObjectClass(outputBuffer);
  if (bufferClass == nullptr) return false;
  gInitForYuvFrame = env->GetMethodID(bufferClass, "initForYuvFrame", "(IIIII)Z");
  gDataField = env->GetFieldID(bufferClass, "data", "Ljava/nio/ByteBuffer;");
  env->DeleteLocalRef(bufferClass);
  if (env->ExceptionCheck() || gInitForYuvFrame == nullptr || gDataField == nullptr) {
    env->ExceptionClear();
    gInitForYuvFrame = nullptr;
    gDataField = nullptr;
    return false;
  }
  return true;
}

jint colorspaceOf(const AVFrame* frame) {
  switch (frame->colorspace) {
    case AVCOL_SPC_BT709:
      return kColorspaceBt709;
    case AVCOL_SPC_BT2020_NCL:
    case AVCOL_SPC_BT2020_CL:
      return kColorspaceBt2020;
    case AVCOL_SPC_BT470BG:
    case AVCOL_SPC_SMPTE170M:
      return kColorspaceBt601;
    default:
      return frame->height >= 720 ? kColorspaceBt709 : kColorspaceUnknown;
  }
}

// Receives one decoded frame into context->frame if none is pending.
jint receiveFrame(VideoContext* context) {
  if (context->frameReady) return kResultFrame;
  int result = avcodec_receive_frame(context->codec, context->frame);
  if (result == 0) {
    context->frameReady = true;
    return kResultFrame;
  }
  if (result == AVERROR(EAGAIN) || result == AVERROR_EOF || result == AVERROR_INVALIDDATA) {
    // A damaged picture is skipped like other players do; decoding continues.
    return kResultNoFrame;
  }
  logError("avcodec_receive_frame", result);
  return kResultError;
}

void releaseWindow(JNIEnv* env, VideoContext* context) {
  if (context->window != nullptr) {
    ANativeWindow_release(context->window);
    context->window = nullptr;
  }
  if (context->surface != nullptr) {
    env->DeleteGlobalRef(context->surface);
    context->surface = nullptr;
  }
  context->windowWidth = 0;
  context->windowHeight = 0;
}

void copyPlane(uint8_t* destination, int destinationStride, const uint8_t* source, int sourceStride,
               int bytesPerRow, int rows) {
  for (int row = 0; row < rows; row++) {
    memcpy(destination, source, bytesPerRow);
    destination += destinationStride;
    source += sourceStride;
  }
}

}  // namespace

extern "C" {

JNIEXPORT jboolean JNICALL
Java_fr_soustitresvoix_player_FfmpegVideoSupport_nativeHasDecoder(JNIEnv* env, jclass, jstring name) {
  if (name == nullptr) return JNI_FALSE;
  const char* codecName = env->GetStringUTFChars(name, nullptr);
  if (codecName == nullptr) return JNI_FALSE;
  const AVCodec* codec = avcodec_find_decoder_by_name(codecName);
  env->ReleaseStringUTFChars(name, codecName);
  return codec != nullptr && codec->type == AVMEDIA_TYPE_VIDEO ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jlong JNICALL
Java_fr_soustitresvoix_player_FfmpegVideoDecoder_nativeInit(JNIEnv* env, jobject, jstring name,
                                                            jbyteArray extraData, jint width,
                                                            jint height, jint threads) {
  const char* codecName = env->GetStringUTFChars(name, nullptr);
  if (codecName == nullptr) return 0;
  const AVCodec* codec = avcodec_find_decoder_by_name(codecName);
  env->ReleaseStringUTFChars(name, codecName);
  if (codec == nullptr) return 0;

  auto* context = new VideoContext();
  context->codec = avcodec_alloc_context3(codec);
  context->packet = av_packet_alloc();
  context->frame = av_frame_alloc();
  if (context->codec == nullptr || context->packet == nullptr || context->frame == nullptr) {
    av_frame_free(&context->frame);
    av_packet_free(&context->packet);
    avcodec_free_context(&context->codec);
    delete context;
    return 0;
  }
  if (extraData != nullptr) {
    jsize size = env->GetArrayLength(extraData);
    if (size > 0) {
      context->codec->extradata =
          static_cast<uint8_t*>(av_mallocz(size + AV_INPUT_BUFFER_PADDING_SIZE));
      if (context->codec->extradata == nullptr) {
        av_frame_free(&context->frame);
        av_packet_free(&context->packet);
        avcodec_free_context(&context->codec);
        delete context;
        return 0;
      }
      context->codec->extradata_size = size;
      env->GetByteArrayRegion(extraData, 0, size,
                              reinterpret_cast<jbyte*>(context->codec->extradata));
    }
  }
  if (width > 0 && height > 0) {
    context->codec->width = width;
    context->codec->height = height;
  }
  // Microsecond timestamps pass through the decoder unchanged.
  context->codec->pkt_timebase = AVRational{1, 1000000};
  context->codec->thread_count = threads > 0 ? threads : 0;
  context->codec->thread_type = FF_THREAD_FRAME | FF_THREAD_SLICE;
  int result = avcodec_open2(context->codec, codec, nullptr);
  if (result < 0) {
    logError("avcodec_open2", result);
    av_frame_free(&context->frame);
    av_packet_free(&context->packet);
    avcodec_free_context(&context->codec);
    delete context;
    return 0;
  }
  return reinterpret_cast<jlong>(context);
}

JNIEXPORT jint JNICALL
Java_fr_soustitresvoix_player_FfmpegVideoDecoder_nativeDecode(JNIEnv* env, jobject, jlong handle,
                                                              jobject data, jint size, jlong timeUs) {
  auto* context = reinterpret_cast<VideoContext*>(handle);
  if (context == nullptr || data == nullptr || size < 0) return kResultError;
  // An empty sample carries no picture; FFmpeg would read it as an invalid packet.
  if (size == 0) return receiveFrame(context);
  auto* bytes = static_cast<uint8_t*>(env->GetDirectBufferAddress(data));
  if (bytes == nullptr || env->GetDirectBufferCapacity(data) < size) return kResultError;

  av_packet_unref(context->packet);
  if (av_new_packet(context->packet, size) < 0) return kResultError;  // Zero-padded.
  memcpy(context->packet->data, bytes, size);
  context->packet->pts = timeUs;
  context->packet->dts = AV_NOPTS_VALUE;

  int result = avcodec_send_packet(context->codec, context->packet);
  if (result == AVERROR(EAGAIN)) {
    // The decoder holds a finished picture: take it, then the packet is accepted.
    if (receiveFrame(context) == kResultError) return kResultError;
    result = avcodec_send_packet(context->codec, context->packet);
  }
  av_packet_unref(context->packet);
  if (result < 0 && result != AVERROR_INVALIDDATA && result != AVERROR(EAGAIN)) {
    logError("avcodec_send_packet", result);
    return kResultError;
  }
  return receiveFrame(context);
}

JNIEXPORT jlong JNICALL
Java_fr_soustitresvoix_player_FfmpegVideoDecoder_nativeFrameTimeUs(JNIEnv*, jobject, jlong handle,
                                                                   jlong fallbackTimeUs) {
  auto* context = reinterpret_cast<VideoContext*>(handle);
  if (context == nullptr || !context->frameReady) return fallbackTimeUs;
  int64_t time = context->frame->best_effort_timestamp;
  if (time == AV_NOPTS_VALUE) time = context->frame->pts;
  return time == AV_NOPTS_VALUE ? fallbackTimeUs : static_cast<jlong>(time);
}

JNIEXPORT void JNICALL
Java_fr_soustitresvoix_player_FfmpegVideoDecoder_nativeDropFrame(JNIEnv*, jobject, jlong handle) {
  auto* context = reinterpret_cast<VideoContext*>(handle);
  if (context == nullptr) return;
  av_frame_unref(context->frame);
  context->frameReady = false;
}

JNIEXPORT jint JNICALL
Java_fr_soustitresvoix_player_FfmpegVideoDecoder_nativeCopyFrame(JNIEnv* env, jobject, jlong handle,
                                                                 jobject outputBuffer) {
  auto* context = reinterpret_cast<VideoContext*>(handle);
  if (context == nullptr || !context->frameReady || outputBuffer == nullptr) return kResultError;
  AVFrame* frame = context->frame;
  const int width = frame->width;
  const int height = frame->height;
  if (width <= 0 || height <= 0 || !cacheJavaMembers(env, outputBuffer)) {
    av_frame_unref(frame);
    context->frameReady = false;
    return kResultError;
  }
  const int yStride = alignTo16(width);
  const int uvStride = alignTo16((width + 1) / 2);
  const int uvHeight = (height + 1) / 2;
  jboolean initialized = env->CallBooleanMethod(outputBuffer, gInitForYuvFrame, width, height,
                                                yStride, uvStride, colorspaceOf(frame));
  if (env->ExceptionCheck() || !initialized) {
    env->ExceptionClear();
    av_frame_unref(frame);
    context->frameReady = false;
    return kResultError;
  }
  jobject buffer = env->GetObjectField(outputBuffer, gDataField);
  auto* base = buffer == nullptr ? nullptr : static_cast<uint8_t*>(env->GetDirectBufferAddress(buffer));
  const int64_t needed = static_cast<int64_t>(yStride) * height + 2LL * uvStride * uvHeight;
  if (base == nullptr || env->GetDirectBufferCapacity(buffer) < needed) {
    if (buffer != nullptr) env->DeleteLocalRef(buffer);
    av_frame_unref(frame);
    context->frameReady = false;
    return kResultError;
  }
  uint8_t* yPlane = base;
  uint8_t* uPlane = yPlane + static_cast<int64_t>(yStride) * height;
  uint8_t* vPlane = uPlane + static_cast<int64_t>(uvStride) * uvHeight;

  jint status = kResultFrame;
  const auto format = static_cast<AVPixelFormat>(frame->format);
  if (format == AV_PIX_FMT_YUV420P || format == AV_PIX_FMT_YUVJ420P) {
    copyPlane(yPlane, yStride, frame->data[0], frame->linesize[0], width, height);
    copyPlane(uPlane, uvStride, frame->data[1], frame->linesize[1], (width + 1) / 2, uvHeight);
    copyPlane(vPlane, uvStride, frame->data[2], frame->linesize[2], (width + 1) / 2, uvHeight);
  } else {
    // 10-bit and other layouts become 8-bit 4:2:0 for display.
    context->sws = sws_getCachedContext(context->sws, width, height, format, width, height,
                                        AV_PIX_FMT_YUV420P, SWS_BILINEAR, nullptr, nullptr,
                                        nullptr);
    if (context->sws == nullptr) {
      LOGE("No conversion from %s", av_get_pix_fmt_name(format));
      status = kResultError;
    } else {
      uint8_t* planes[4] = {yPlane, uPlane, vPlane, nullptr};
      int strides[4] = {yStride, uvStride, uvStride, 0};
      if (sws_scale(context->sws, frame->data, frame->linesize, 0, height, planes, strides) !=
          height) {
        status = kResultError;
      }
    }
  }
  env->DeleteLocalRef(buffer);
  av_frame_unref(frame);
  context->frameReady = false;
  return status;
}

JNIEXPORT void JNICALL
Java_fr_soustitresvoix_player_FfmpegVideoDecoder_nativeFlush(JNIEnv*, jobject, jlong handle) {
  auto* context = reinterpret_cast<VideoContext*>(handle);
  if (context == nullptr) return;
  avcodec_flush_buffers(context->codec);
  av_frame_unref(context->frame);
  context->frameReady = false;
}

JNIEXPORT jint JNICALL
Java_fr_soustitresvoix_player_FfmpegVideoDecoder_nativeRender(JNIEnv* env, jobject, jlong handle,
                                                              jobject surface, jobject data,
                                                              jint width, jint height, jint yStride,
                                                              jint uvStride) {
  auto* context = reinterpret_cast<VideoContext*>(handle);
  if (context == nullptr || surface == nullptr || data == nullptr || width <= 0 || height <= 0) {
    return kResultError;
  }
  const int uvHeight = (height + 1) / 2;
  auto* base = static_cast<uint8_t*>(env->GetDirectBufferAddress(data));
  const int64_t needed = static_cast<int64_t>(yStride) * height + 2LL * uvStride * uvHeight;
  if (base == nullptr || env->GetDirectBufferCapacity(data) < needed) return kResultError;

  if (context->surface == nullptr || !env->IsSameObject(context->surface, surface)) {
    releaseWindow(env, context);
    context->window = ANativeWindow_fromSurface(env, surface);
    if (context->window == nullptr) return kResultError;
    context->surface = env->NewGlobalRef(surface);
  }
  if (context->windowWidth != width || context->windowHeight != height) {
    if (ANativeWindow_setBuffersGeometry(context->window, width, height, kImageFormatYV12) != 0) {
      return kResultNoFrame;
    }
    context->windowWidth = width;
    context->windowHeight = height;
  }
  ANativeWindow_Buffer buffer;
  if (ANativeWindow_lock(context->window, &buffer, nullptr) != 0 || buffer.bits == nullptr) {
    // Another producer may still hold the Surface for a moment (for example the
    // effects pipeline of the hardware renderer). Skip this frame; do not fail.
    context->windowWidth = 0;
    context->windowHeight = 0;
    return kResultNoFrame;
  }
  const uint8_t* yPlane = base;
  const uint8_t* uPlane = yPlane + static_cast<int64_t>(yStride) * height;
  const uint8_t* vPlane = uPlane + static_cast<int64_t>(uvStride) * uvHeight;
  auto* destination = static_cast<uint8_t*>(buffer.bits);

  const int rows = height < buffer.height ? height : buffer.height;
  const int bytes = width < buffer.stride ? width : buffer.stride;
  copyPlane(destination, buffer.stride, yPlane, yStride, bytes, rows);

  const int destinationUvStride = alignTo16(buffer.stride / 2);
  const int bufferUvHeight = (buffer.height + 1) / 2;
  const int uvRows = uvHeight < bufferUvHeight ? uvHeight : bufferUvHeight;
  const int uvBytes = (width + 1) / 2 < destinationUvStride ? (width + 1) / 2 : destinationUvStride;
  // YV12 stores the V plane before the U plane.
  uint8_t* destinationV = destination + static_cast<int64_t>(buffer.stride) * buffer.height;
  uint8_t* destinationU = destinationV + static_cast<int64_t>(destinationUvStride) * bufferUvHeight;
  copyPlane(destinationV, destinationUvStride, vPlane, uvStride, uvBytes, uvRows);
  copyPlane(destinationU, destinationUvStride, uPlane, uvStride, uvBytes, uvRows);
  return ANativeWindow_unlockAndPost(context->window) == 0 ? kResultFrame : kResultNoFrame;
}

JNIEXPORT void JNICALL
Java_fr_soustitresvoix_player_FfmpegVideoDecoder_nativeReleaseSurface(JNIEnv* env, jobject,
                                                                      jlong handle) {
  auto* context = reinterpret_cast<VideoContext*>(handle);
  if (context != nullptr) releaseWindow(env, context);
}

JNIEXPORT void JNICALL
Java_fr_soustitresvoix_player_FfmpegVideoDecoder_nativeRelease(JNIEnv* env, jobject, jlong handle) {
  auto* context = reinterpret_cast<VideoContext*>(handle);
  if (context == nullptr) return;
  releaseWindow(env, context);
  sws_freeContext(context->sws);
  av_frame_free(&context->frame);
  av_packet_free(&context->packet);
  avcodec_free_context(&context->codec);
  delete context;
}

}  // extern "C"
