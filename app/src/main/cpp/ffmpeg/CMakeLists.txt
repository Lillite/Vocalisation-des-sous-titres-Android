# libffmpegJNI.so: Media3's FFmpeg audio JNI and this project's video JNI, linked
# with FFmpeg's LGPL decoders built by tools/prepare-ffmpeg.py. The archives are
# static and position independent; the application's public source keeps
# relinking with a modified FFmpeg possible.
if(NOT SUBTITLE_FFMPEG_ROOT)
    message(FATAL_ERROR "SUBTITLE_FFMPEG_ROOT is not set: run tools/prepare-ffmpeg.py")
endif()
set(subtitle_ffmpeg_prefix "${SUBTITLE_FFMPEG_ROOT}/${ANDROID_ABI}")
if(NOT EXISTS "${subtitle_ffmpeg_prefix}/include/libavcodec/avcodec.h")
    message(FATAL_ERROR "FFmpeg for ${ANDROID_ABI} is missing under ${SUBTITLE_FFMPEG_ROOT}: run tools/prepare-ffmpeg.py")
endif()
foreach(subtitle_ffmpeg_lib avcodec swscale swresample avutil)
    add_library(subtitle_ffmpeg_${subtitle_ffmpeg_lib} STATIC IMPORTED)
    set_target_properties(subtitle_ffmpeg_${subtitle_ffmpeg_lib} PROPERTIES
        IMPORTED_LOCATION "${subtitle_ffmpeg_prefix}/lib/lib${subtitle_ffmpeg_lib}.a")
endforeach()

add_library(ffmpegJNI SHARED ffmpeg_jni.cc ffmpeg_video_jni.cc)
target_include_directories(ffmpegJNI PRIVATE "${subtitle_ffmpeg_prefix}/include")
set_target_properties(ffmpegJNI PROPERTIES
    CXX_STANDARD 17
    CXX_VISIBILITY_PRESET hidden
    VISIBILITY_INLINES_HIDDEN ON)
target_link_libraries(ffmpegJNI PRIVATE
    subtitle_ffmpeg_avcodec subtitle_ffmpeg_swscale subtitle_ffmpeg_swresample subtitle_ffmpeg_avutil
    android log m)
# Android 15+ devices may use 16-KiB memory pages; FFmpeg symbols stay private.
target_link_options(ffmpegJNI PRIVATE
    "-Wl,-z,max-page-size=16384" "-Wl,--exclude-libs,ALL" "-Wl,-Bsymbolic" "-Wl,--no-undefined")
