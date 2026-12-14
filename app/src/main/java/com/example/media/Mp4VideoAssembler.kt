package com.example.media

import android.graphics.Bitmap
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaCodecList
import android.media.MediaFormat
import android.media.MediaMuxer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

data class RenderedSlideAsset(
    val slideIndex: Int,
    val bitmap: Bitmap,
    val wavFile: File?,
    val durationMs: Long
)

data class Mp4AssemblyResult(
    val mp4File: File,
    val totalDurationSeconds: Long,
    val hasAudioTrack: Boolean
)

/**
 * Encodes rendered educational slide Bitmaps (H.264/AVC) and synthesized narration WAV audio (AAC-LC)
 * into a standard playable .mp4 file using Android MediaCodec and MediaMuxer.
 */
object Mp4VideoAssembler {

    private const val FPS = 2
    private const val BITRATE_VIDEO = 1_200_000
    private const val BITRATE_AUDIO = 96_000
    private const val TARGET_SAMPLE_RATE = 22050
    private const val CODEC_TIMEOUT_US = 10_000L

    suspend fun assembleSlidesAndAudioToMp4(
        slides: List<RenderedSlideAsset>,
        outMp4File: File
    ): Mp4AssemblyResult = withContext(Dispatchers.Default) {
        require(slides.isNotEmpty()) { "At least one slide is required to assemble video." }
        outMp4File.parentFile?.mkdirs()
        val tempFile = File(outMp4File.parentFile, "${outMp4File.nameWithoutExtension}.tmp.mp4")
        if (tempFile.exists()) tempFile.delete()

        val width = slides.first().bitmap.width
        val height = slides.first().bitmap.height

        // Inspect audio availability across segments
        val wavParts = slides.map { it.wavFile to it.durationMs }
        val anyWavExists = wavParts.any { (f, _) -> f != null && f.exists() && f.length() > 44L }

        val pcmTrack: PcmStreamData? = if (anyWavExists) {
            buildCombinedPcm16Mono(wavParts, TARGET_SAMPLE_RATE)
        } else null

        val encoderInfo = findAvcEncoderAndColorFormat()
            ?: throw IllegalStateException("No H.264/AVC video encoder available on this device.")

        val videoCodec = MediaCodec.createByCodecName(encoderInfo.first)
        var audioCodec: MediaCodec? = null
        var muxer: MediaMuxer? = null

        try {
            val videoFormat = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, encoderInfo.second)
                setInteger(MediaFormat.KEY_BIT_RATE, BITRATE_VIDEO)
                setInteger(MediaFormat.KEY_FRAME_RATE, FPS)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            }
            videoCodec.configure(videoFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            videoCodec.start()

            if (pcmTrack != null) {
                audioCodec = runCatching {
                    val aFormat = MediaFormat.createAudioFormat(
                        MediaFormat.MIMETYPE_AUDIO_AAC,
                        pcmTrack.sampleRate,
                        1
                    ).apply {
                        setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
                        setInteger(MediaFormat.KEY_BIT_RATE, BITRATE_AUDIO)
                        setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16384)
                    }
                    MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC).apply {
                        configure(aFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
                        start()
                    }
                }.getOrNull()
            }

            val hasAudioTrack = audioCodec != null && pcmTrack != null
            val createdMuxer = MediaMuxer(tempFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            muxer = createdMuxer
            var videoTrackIdx = -1
            var audioTrackIdx = -1
            var muxerStarted = false

            val vInfo = MediaCodec.BufferInfo()
            val aInfo = MediaCodec.BufferInfo()
            val isSemiPlanar = encoderInfo.second == MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420SemiPlanar

            // Pre-convert unique slide bitmaps to YUV420 byte arrays once to avoid per-frame CPU overhead
            val slideFrames = slides.map { asset ->
                val yuv = bitmapToYuv420(asset.bitmap, semiPlanar = isSemiPlanar)
                val frameCount = ((asset.durationMs.coerceAtLeast(2000L) * FPS) / 1000L).toInt().coerceAtLeast(2)
                yuv to frameCount
            }

            var frameIndex = 0L
            var slideCursor = 0
            var framesLeftInSlide = slideFrames.first().second
            var videoInputDone = false
            var videoOutputDone = false

            var pcmCursor = 0
            var audioPtsUs = 0L
            var audioInputDone = !hasAudioTrack
            var audioOutputDone = !hasAudioTrack

            // Buffered encoded samples waiting if muxer hasn't received both format-change events yet
            val pendingVideoSamples = mutableListOf<Pair<ByteArray, MediaCodec.BufferInfo>>()
            val pendingAudioSamples = mutableListOf<Pair<ByteArray, MediaCodec.BufferInfo>>()

            fun tryStartMuxer() {
                if (muxerStarted) return
                if (videoTrackIdx >= 0 && (!hasAudioTrack || audioTrackIdx >= 0)) {
                    createdMuxer.start()
                    muxerStarted = true
                    pendingVideoSamples.forEach { (data, info) ->
                        createdMuxer.writeSampleData(videoTrackIdx, ByteBuffer.wrap(data), info)
                    }
                    pendingVideoSamples.clear()
                    pendingAudioSamples.forEach { (data, info) ->
                        createdMuxer.writeSampleData(audioTrackIdx, ByteBuffer.wrap(data), info)
                    }
                    pendingAudioSamples.clear()
                }
            }

            val loopStartMs = System.currentTimeMillis()
            while (!videoOutputDone || !audioOutputDone) {
                currentCoroutineContext().ensureActive()
                if (System.currentTimeMillis() - loopStartMs > MUX_TIMEOUT_MS) {
                    throw IllegalStateException("Video encoder timed out after ${MUX_TIMEOUT_MS / 1000}s.")
                }
                if (!videoInputDone) {
                    val inIdx = videoCodec.dequeueInputBuffer(CODEC_TIMEOUT_US)
                    if (inIdx >= 0) {
                        if (slideCursor >= slideFrames.size) {
                            videoCodec.queueInputBuffer(inIdx, 0, 0, frameIndex * (1_000_000L / FPS), MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            videoInputDone = true
                        } else {
                            val frameBytes = slideFrames[slideCursor].first
                            val buf = videoCodec.getInputBuffer(inIdx)
                            buf?.clear()
                            buf?.put(frameBytes, 0, minOf(frameBytes.size, buf.remaining()))
                            val ptsUs = frameIndex * (1_000_000L / FPS)
                            videoCodec.queueInputBuffer(inIdx, 0, frameBytes.size, ptsUs, 0)
                            frameIndex++
                            framesLeftInSlide--
                            if (framesLeftInSlide <= 0) {
                                slideCursor++
                                if (slideCursor < slideFrames.size) {
                                    framesLeftInSlide = slideFrames[slideCursor].second
                                }
                            }
                        }
                    }
                }

                if (!audioInputDone && audioCodec != null && pcmTrack != null) {
                    val inIdx = audioCodec.dequeueInputBuffer(CODEC_TIMEOUT_US)
                    if (inIdx >= 0) {
                        if (pcmCursor >= pcmTrack.pcmBytes.size) {
                            audioCodec.queueInputBuffer(inIdx, 0, 0, audioPtsUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            audioInputDone = true
                        } else {
                            val buf = audioCodec.getInputBuffer(inIdx)
                            buf?.clear()
                            val chunkSize = minOf(4096, pcmTrack.pcmBytes.size - pcmCursor, buf?.remaining() ?: 4096)
                            buf?.put(pcmTrack.pcmBytes, pcmCursor, chunkSize)
                            audioCodec.queueInputBuffer(inIdx, 0, chunkSize, audioPtsUs, 0)
                            val samples = chunkSize / 2
                            audioPtsUs += (samples.toLong() * 1_000_000L) / pcmTrack.sampleRate.toLong()
                            pcmCursor += chunkSize
                        }
                    }
                }

                if (!videoOutputDone) {
                    val outIdx = videoCodec.dequeueOutputBuffer(vInfo, CODEC_TIMEOUT_US)
                    when {
                        outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            videoTrackIdx = muxer.addTrack(videoCodec.outputFormat)
                            tryStartMuxer()
                        }
                        outIdx >= 0 -> {
                            val outBuf = videoCodec.getOutputBuffer(outIdx)
                            if (outBuf != null && vInfo.size > 0 && (vInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0) {
                                outBuf.position(vInfo.offset)
                                outBuf.limit(vInfo.offset + vInfo.size)
                                if (muxerStarted) {
                                    muxer.writeSampleData(videoTrackIdx, outBuf, vInfo)
                                } else {
                                    val copy = ByteArray(vInfo.size)
                                    outBuf.get(copy)
                                    val infoCopy = MediaCodec.BufferInfo().apply {
                                        set(0, copy.size, vInfo.presentationTimeUs, vInfo.flags)
                                    }
                                    pendingVideoSamples.add(copy to infoCopy)
                                }
                            }
                            videoCodec.releaseOutputBuffer(outIdx, false)
                            if ((vInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                                videoOutputDone = true
                            }
                        }
                    }
                }

                if (!audioOutputDone && audioCodec != null) {
                    val outIdx = audioCodec.dequeueOutputBuffer(aInfo, CODEC_TIMEOUT_US)
                    when {
                        outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            audioTrackIdx = muxer.addTrack(audioCodec.outputFormat)
                            tryStartMuxer()
                        }
                        outIdx >= 0 -> {
                            val outBuf = audioCodec.getOutputBuffer(outIdx)
                            if (outBuf != null && aInfo.size > 0 && (aInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0) {
                                outBuf.position(aInfo.offset)
                                outBuf.limit(aInfo.offset + aInfo.size)
                                if (muxerStarted) {
                                    muxer.writeSampleData(audioTrackIdx, outBuf, aInfo)
                                } else {
                                    val copy = ByteArray(aInfo.size)
                                    outBuf.get(copy)
                                    val infoCopy = MediaCodec.BufferInfo().apply {
                                        set(0, copy.size, aInfo.presentationTimeUs, aInfo.flags)
                                    }
                                    pendingAudioSamples.add(copy to infoCopy)
                                }
                            }
                            audioCodec.releaseOutputBuffer(outIdx, false)
                            if ((aInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                                audioOutputDone = true
                            }
                        }
                    }
                }
            }

            tryStartMuxer()
            if (muxerStarted) muxer.stop()
            muxer.release()
            muxer = null

            if (outMp4File.exists()) outMp4File.delete()
            if (!tempFile.renameTo(outMp4File)) {
                tempFile.copyTo(outMp4File, overwrite = true)
                tempFile.delete()
            }

            val totalSecs = (slides.sumOf { it.durationMs } / 1000L).coerceAtLeast(1L)
            Mp4AssemblyResult(
                mp4File = outMp4File,
                totalDurationSeconds = totalSecs,
                hasAudioTrack = hasAudioTrack
            )
        } finally {
            runCatching { videoCodec.stop(); videoCodec.release() }
            runCatching { audioCodec?.stop(); audioCodec?.release() }
            runCatching { muxer?.release() }
            if (tempFile.exists()) tempFile.delete()
        }
    }

    private const val MUX_TIMEOUT_MS = 60_000L

    private fun findAvcEncoderAndColorFormat(): Pair<String, Int>? {
        val list = MediaCodecList(MediaCodecList.REGULAR_CODECS)
        val candidates = list.codecInfos.filter { info ->
            info.isEncoder && info.supportedTypes.any { it.equals(MediaFormat.MIMETYPE_VIDEO_AVC, ignoreCase = true) }
        }
        val preferredOrder = candidates.sortedBy { if (it.name.contains("c2.android", true) || it.name.contains("OMX.google", true)) 0 else 1 }
        for (info in preferredOrder) {
            val caps = runCatching { info.getCapabilitiesForType(MediaFormat.MIMETYPE_VIDEO_AVC) }.getOrNull() ?: continue
            val formats = caps.colorFormats
            if (MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420SemiPlanar in formats) {
                return info.name to MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420SemiPlanar
            }
            if (MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Planar in formats) {
                return info.name to MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Planar
            }
            if (MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible in formats) {
                return info.name to MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible
            }
        }
        return null
    }

    private data class PcmStreamData(val sampleRate: Int, val pcmBytes: ByteArray)

    private fun buildCombinedPcm16Mono(
        segments: List<Pair<File?, Long>>,
        targetSampleRate: Int
    ): PcmStreamData? {
        val out = ByteArrayOutputStream()
        var wroteRealAudio = false

        segments.forEach { (wavFile, targetDurMs) ->
            val targetSampleCount = ((targetDurMs.coerceAtLeast(1000L) * targetSampleRate) / 1000L).toInt()
            val targetByteCount = targetSampleCount * 2
            val extracted = wavFile?.let { readAndResampleWavToMono16(it, targetSampleRate) }
            if (extracted != null && extracted.isNotEmpty()) {
                wroteRealAudio = true
                if (extracted.size >= targetByteCount) {
                    out.write(extracted, 0, targetByteCount)
                } else {
                    out.write(extracted)
                    val pad = ByteArray(targetByteCount - extracted.size)
                    out.write(pad)
                }
            } else {
                out.write(ByteArray(targetByteCount))
            }
        }
        if (!wroteRealAudio) return null
        return PcmStreamData(targetSampleRate, out.toByteArray())
    }

    private fun readAndResampleWavToMono16(wavFile: File, targetRate: Int): ByteArray? {
        if (!wavFile.exists() || wavFile.length() <= 44L) return null
        return runCatching {
            val bytes = wavFile.readBytes()
            if (bytes.size <= 44) return null
            val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
            val channels = bb.getShort(22).toInt().coerceIn(1, 2)
            val srcRate = bb.getInt(24).coerceIn(8000, 48000)
            val bitsPerSample = bb.getShort(34).toInt()
            if (bitsPerSample != 16) return null

            // Locate "data" chunk safely in case extra metadata chunks exist
            var offset = 12
            var dataStart = 44
            var dataLen = bytes.size - 44
            while (offset + 8 <= bytes.size) {
                val id = String(bytes, offset, 4, Charsets.US_ASCII)
                val size = bb.getInt(offset + 4).coerceAtLeast(0)
                if (id == "data") {
                    dataStart = offset + 8
                    dataLen = minOf(size, bytes.size - dataStart)
                    break
                }
                offset += 8 + size + (size % 2)
            }
            if (dataLen <= 0) return null

            val frameCount = dataLen / (2 * channels)
            val monoSrc = ShortArray(frameCount)
            for (i in 0 until frameCount) {
                val sampleIdx = dataStart + i * 2 * channels
                if (sampleIdx + 1 >= bytes.size) break
                val ch0 = ((bytes[sampleIdx].toInt() and 0xFF) or (bytes[sampleIdx + 1].toInt() shl 8)).toShort()
                monoSrc[i] = ch0
            }

            if (srcRate == targetRate) {
                val out = ByteArray(monoSrc.size * 2)
                ByteBuffer.wrap(out).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().put(monoSrc)
                return out
            }

            val outCount = ((monoSrc.size.toLong() * targetRate) / srcRate).toInt().coerceAtLeast(1)
            val resampled = ShortArray(outCount)
            val ratio = srcRate.toDouble() / targetRate.toDouble()
            for (i in 0 until outCount) {
                val srcPos = (i * ratio).toInt().coerceIn(0, monoSrc.size - 1)
                resampled[i] = monoSrc[srcPos]
            }
            val out = ByteArray(resampled.size * 2)
            ByteBuffer.wrap(out).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().put(resampled)
            out
        }.getOrNull()
    }

    private fun bitmapToYuv420(bitmap: Bitmap, semiPlanar: Boolean): ByteArray {
        val w = bitmap.width
        val h = bitmap.height
        val argb = IntArray(w * h)
        bitmap.getPixels(argb, 0, w, 0, 0, w, h)

        val frameSize = w * h
        val yuv = ByteArray(frameSize * 3 / 2)
        var yIndex = 0
        var uvIndex = frameSize
        val vOffset = frameSize + frameSize / 4

        for (j in 0 until h) {
            for (i in 0 until w) {
                val px = argb[j * w + i]
                val r = (px shr 16) and 0xFF
                val g = (px shr 8) and 0xFF
                val b = px and 0xFF

                val y = (((66 * r + 129 * g + 25 * b + 128) shr 8) + 16).coerceIn(0, 255)
                yuv[yIndex++] = y.toByte()

                if ((j and 1) == 0 && (i and 1) == 0) {
                    val u = (((-38 * r - 74 * g + 112 * b + 128) shr 8) + 128).coerceIn(0, 255)
                    val v = (((112 * r - 94 * g - 18 * b + 128) shr 8) + 128).coerceIn(0, 255)
                    if (semiPlanar) {
                        yuv[uvIndex++] = u.toByte()
                        yuv[uvIndex++] = v.toByte()
                    } else {
                        val planeIdx = (j / 2) * (w / 2) + (i / 2)
                        yuv[frameSize + planeIdx] = u.toByte()
                        yuv[vOffset + planeIdx] = v.toByte()
                    }
                }
            }
        }
        return yuv
    }
}
