#!/usr/bin/env python3
"""Build the pinned FFmpeg decoders for Android; never download anything on the phone.

FFmpeg is a build-time dependency. Only LGPL decoders are enabled (no --enable-gpl,
no --enable-nonfree), compiled as static PIC archives that the application's
libffmpegJNI.so links. The source of the whole application is public, which keeps
relinking with a modified FFmpeg possible as the LGPL 2.1 requires.

The output is deterministic for a given NDK and work directory, so the pre-merge
validation and the post-merge rebuild produce the same native library.
"""
from __future__ import annotations

import argparse
import hashlib
import json
import os
from pathlib import Path
import shutil
import subprocess
import tarfile
import urllib.request

VERSION = '6.1.2'
SOURCE_URL = f'https://ffmpeg.org/releases/ffmpeg-{VERSION}.tar.xz'
SOURCE_SHA256 = '3b624649725ecdc565c903ca6643d41f33bd49239922e45c9b1442c63dca4e38'
SOURCE_SIZE = 10466152
NDK_VERSION = '27.2.12479018'
API_LEVEL = 26
ABIS = ('arm64-v8a', 'x86_64')
LIBRARIES = ('avcodec', 'avutil', 'swresample', 'swscale')
# Video decoders are the software fallback for streams the phone cannot decode
# (for example H.264 High 10). Audio decoders match Media3's FFmpeg mapping.
VIDEO_DECODERS = ('h264', 'hevc', 'mpeg1video', 'mpeg2video', 'mpeg4', 'h263', 'vc1', 'wmv3',
                  'vp8', 'vp9', 'mjpeg')
AUDIO_DECODERS = ('aac', 'mp3', 'mp1', 'mp2', 'ac3', 'eac3', 'truehd', 'mlp', 'dca', 'vorbis',
                  'opus', 'amrnb', 'amrwb', 'flac', 'alac', 'pcm_mulaw', 'pcm_alaw')
TARGETS = {
    'arm64-v8a': ('aarch64', 'armv8-a', 'aarch64-linux-android'),
    'x86_64': ('x86_64', 'x86-64', 'x86_64-linux-android'),
}
MANIFEST = 'ffmpeg-manifest.json'


def sha256(path: Path) -> str:
    digest = hashlib.sha256()
    with path.open('rb') as stream:
        for block in iter(lambda: stream.read(1 << 20), b''):
            digest.update(block)
    return digest.hexdigest()


def download(archive: Path) -> None:
    if archive.is_file() and archive.stat().st_size == SOURCE_SIZE and sha256(archive) == SOURCE_SHA256:
        return
    partial = archive.with_suffix('.partial')
    partial.unlink(missing_ok=True)
    with urllib.request.urlopen(SOURCE_URL, timeout=120) as response, partial.open('wb') as output:
        shutil.copyfileobj(response, output)
    if partial.stat().st_size != SOURCE_SIZE or sha256(partial) != SOURCE_SHA256:
        partial.unlink()
        raise SystemExit('The FFmpeg source archive does not match its pinned size and SHA-256.')
    partial.replace(archive)


def configure_arguments(abi: str, toolchain: Path, prefix: Path, source: Path) -> list[str]:
    arch, cpu, triple = TARGETS[abi]
    bin_dir = toolchain / 'bin'
    arguments = [
        f'--prefix={prefix}',
        '--target-os=android', f'--arch={arch}', f'--cpu={cpu}', '--enable-cross-compile',
        f'--sysroot={toolchain / "sysroot"}',
        f'--cc={bin_dir / f"{triple}{API_LEVEL}-clang"}',
        f'--cxx={bin_dir / f"{triple}{API_LEVEL}-clang++"}',
        f'--ar={bin_dir / "llvm-ar"}', f'--nm={bin_dir / "llvm-nm"}',
        f'--ranlib={bin_dir / "llvm-ranlib"}', f'--strip={bin_dir / "llvm-strip"}',
        '--enable-static', '--disable-shared', '--enable-pic',
        '--disable-doc', '--disable-programs', '--disable-everything', '--disable-autodetect',
        '--disable-avdevice', '--disable-avformat', '--disable-avfilter', '--disable-postproc',
        '--disable-network', '--disable-symver', '--disable-debug',
        '--disable-mediacodec', '--disable-jni', '--disable-vulkan', '--disable-v4l2-m2m',
        '--enable-avcodec', '--enable-avutil', '--enable-swresample', '--enable-swscale',
        # Keep the build reproducible: no host paths in debug data or __FILE__.
        f'--extra-cflags=-fPIC -ffile-prefix-map={source}=ffmpeg -ffile-prefix-map={prefix}=prefix',
    ]
    if abi == 'x86_64':
        # Only the CI emulator uses x86_64; NASM is not required and no
        # text relocations are produced.
        arguments.append('--disable-x86asm')
    arguments += [f'--enable-decoder={name}' for name in VIDEO_DECODERS + AUDIO_DECODERS]
    return arguments


def build(work: Path, output: Path, ndk: Path, jobs: int) -> None:
    toolchain = ndk / 'toolchains/llvm/prebuilt/linux-x86_64'
    if not (toolchain / 'bin').is_dir():
        raise SystemExit(f'NDK {NDK_VERSION} toolchain not found under {ndk}.')
    work.mkdir(parents=True, exist_ok=True)
    archive = work / f'ffmpeg-{VERSION}.tar.xz'
    download(archive)
    source = work / f'ffmpeg-{VERSION}'
    shutil.rmtree(source, ignore_errors=True)
    with tarfile.open(archive) as bundle:
        for member in bundle.getmembers():
            target = (work / member.name).resolve()
            if not target.is_relative_to(work.resolve()) or member.issym() or member.islnk():
                raise SystemExit('Unexpected path in the FFmpeg source archive.')
        bundle.extractall(work, filter='data')
    shutil.rmtree(output, ignore_errors=True)
    for abi in ABIS:
        build_dir = work / f'build-{abi}'
        shutil.rmtree(build_dir, ignore_errors=True)
        build_dir.mkdir(parents=True)
        prefix = output / abi
        environment = {**os.environ, 'LC_ALL': 'C', 'SOURCE_DATE_EPOCH': '0'}
        subprocess.run([str(source / 'configure'), *configure_arguments(abi, toolchain, prefix, source)],
                       cwd=build_dir, check=True, env=environment)
        subprocess.run(['make', f'-j{jobs}'], cwd=build_dir, check=True, env=environment)
        subprocess.run(['make', 'install'], cwd=build_dir, check=True, env=environment)
        shutil.rmtree(prefix / 'share', ignore_errors=True)
        shutil.rmtree(prefix / 'lib' / 'pkgconfig', ignore_errors=True)
        # Keep the CI cache small: only the archive and the installed output remain.
        shutil.rmtree(build_dir, ignore_errors=True)
    shutil.rmtree(source, ignore_errors=True)
    write_manifest(output)


def tracked_files(output: Path) -> list[Path]:
    return sorted(path for path in output.rglob('*') if path.is_file() and path.name != MANIFEST)


def write_manifest(output: Path) -> None:
    manifest = {
        'version': VERSION, 'source_sha256': SOURCE_SHA256, 'ndk': NDK_VERSION, 'api': API_LEVEL,
        'abis': list(ABIS), 'video_decoders': list(VIDEO_DECODERS), 'audio_decoders': list(AUDIO_DECODERS),
        'files': {str(path.relative_to(output)): sha256(path) for path in tracked_files(output)},
    }
    (output / MANIFEST).write_text(json.dumps(manifest, indent=2, sort_keys=True) + '\n', encoding='utf-8')


def verify(output: Path) -> None:
    path = output / MANIFEST
    if not path.is_file():
        raise SystemExit(f'FFmpeg libraries are missing: run tools/prepare-ffmpeg.py (expected {path}).')
    manifest = json.loads(path.read_text(encoding='utf-8'))
    expected = {'version': VERSION, 'source_sha256': SOURCE_SHA256, 'ndk': NDK_VERSION, 'api': API_LEVEL,
                'abis': list(ABIS), 'video_decoders': list(VIDEO_DECODERS),
                'audio_decoders': list(AUDIO_DECODERS)}
    for key, value in expected.items():
        if manifest.get(key) != value:
            raise SystemExit(f'FFmpeg build configuration differs from the pinned one: {key}.')
    files = manifest.get('files', {})
    actual = {str(file.relative_to(output)): sha256(file) for file in tracked_files(output)}
    if files != actual:
        raise SystemExit('FFmpeg libraries differ from their manifest; rebuild them.')
    for abi in ABIS:
        for library in LIBRARIES:
            if f'{abi}/lib/lib{library}.a' not in files:
                raise SystemExit(f'Missing FFmpeg library lib{library}.a for {abi}.')
    print(f'PASS FFmpeg {VERSION} static decoders for {", ".join(ABIS)} match their manifest')


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--output', type=Path, required=True, help='Directory receiving <abi>/include and <abi>/lib')
    parser.add_argument('--work', type=Path, help='Download and build directory')
    parser.add_argument('--ndk', type=Path, help=f'Android NDK {NDK_VERSION}')
    parser.add_argument('--jobs', type=int, default=os.cpu_count() or 2)
    parser.add_argument('--github-env', type=Path, help='Append SUBTITLE_FFMPEG_ROOT to this GitHub environment file')
    parser.add_argument('--verify-only', action='store_true')
    args = parser.parse_args()
    output = args.output.resolve()
    if args.verify_only:
        verify(output)
        return
    if args.work is None or args.ndk is None:
        parser.error('--work and --ndk are required to build')
    if (output / MANIFEST).is_file():
        try:
            verify(output)
        except SystemExit:
            build(args.work.resolve(), output, args.ndk.resolve(), args.jobs)
    else:
        build(args.work.resolve(), output, args.ndk.resolve(), args.jobs)
    verify(output)
    if args.github_env:
        with args.github_env.open('a', encoding='utf-8') as stream:
            stream.write(f'SUBTITLE_FFMPEG_ROOT={output}\n')


if __name__ == '__main__':
    main()
