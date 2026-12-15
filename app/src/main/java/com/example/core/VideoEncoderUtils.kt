package com.example.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.media.Image
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.floor
import kotlin.math.max

private const val TAG = "VideoEncoderUtils"

object VideoEncoderUtils {

    suspend fun encodeAnimatedVideoMp4(
        cacheDir: File,
        videoId: String,
        frames: List<Bitmap>,
        durationLabel: String,
        aspectRatio: String
    ): File? = withContext(Dispatchers.Default) {
        if (frames.isEmpty()) return@withContext null
        val exportsDir = File(cacheDir, "exports").apply { if (!exists()) mkdirs() }
        val outFile = File(exportsDir, "$videoId.mp4")
        if (outFile.exists()) outFile.delete()

        val (width, height) = when (aspectRatio) {
            "9:16" -> 720 to 1280
            "1:1" -> 720 to 720
            else -> 1280 to 720
        }
        val seconds = durationLabel.removeSuffix("s").toIntOrNull()?.coerceIn(4, 15) ?: 10
        val fps = 15
        val totalFrames = seconds * fps
        val bitRate = 2_400_000

        var codec: MediaCodec? = null
        var muxer: MediaMuxer? = null
        var muxerStarted = false

        try {
            val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible)
                setInteger(MediaFormat.KEY_BIT_RATE, bitRate)
                setInteger(MediaFormat.KEY_FRAME_RATE, fps)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            }

            codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
            codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            codec.start()

            muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            var trackIndex = -1
            val bufferInfo = MediaCodec.BufferInfo()

            val renderBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(renderBitmap)
            val argbPixels = IntArray(width * height)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            val vignettePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    width * 0.5f,
                    height * 0.5f,
                    max(width, height) * 0.72f,
                    intArrayOf(0x00000000, 0x55000000),
                    floatArrayOf(0.45f, 1.0f),
                    Shader.TileMode.CLAMP
                )
            }

            var inputDone = false
            var outputDone = false
            var frameIndex = 0
            val timeoutUs = 15_000L

            while (!outputDone) {
                if (!inputDone) {
                    val inIdx = codec.dequeueInputBuffer(timeoutUs)
                    if (inIdx >= 0) {
                        if (frameIndex >= totalFrames) {
                            codec.queueInputBuffer(
                                inIdx,
                                0,
                                0,
                                frameIndex * 1_000_000L / fps,
                                MediaCodec.BUFFER_FLAG_END_OF_STREAM
                            )
                            inputDone = true
                        } else {
                            val progress = frameIndex.toFloat() / totalFrames.toFloat()
                            drawCompositeFrame(
                                canvas = canvas,
                                frames = frames,
                                width = width,
                                height = height,
                                progress = progress,
                                paint = paint,
                                vignettePaint = vignettePaint
                            )
                            renderBitmap.getPixels(argbPixels, 0, width, 0, 0, width, height)

                            val image: Image? = try {
                                codec.getInputImage(inIdx)
                            } catch (_: Exception) {
                                null
                            }

                            val ptsUs = frameIndex * 1_000_000L / fps
                            if (image != null) {
                                fillYuvImageFromArgb(image, argbPixels, width, height)
                                image.close()
                                val buf = codec.getInputBuffer(inIdx)
                                val size = buf?.capacity() ?: (width * height * 3 / 2)
                                codec.queueInputBuffer(inIdx, 0, size, ptsUs, 0)
                            } else {
                                val buf = codec.getInputBuffer(inIdx)
                                if (buf != null) {
                                    buf.clear()
                                    val yuv = argbToNv12(argbPixels, width, height)
                                    val writeLen = minOf(yuv.size, buf.remaining())
                                    buf.put(yuv, 0, writeLen)
                                    codec.queueInputBuffer(inIdx, 0, writeLen, ptsUs, 0)
                                } else {
                                    codec.queueInputBuffer(inIdx, 0, 0, ptsUs, 0)
                                }
                            }
                            frameIndex++
                        }
                    }
                }

                val outIdx = codec.dequeueOutputBuffer(bufferInfo, timeoutUs)
                when {
                    outIdx == MediaCodec.INFO_TRY_AGAIN_LATER -> Unit
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        if (!muxerStarted) {
                            trackIndex = muxer.addTrack(codec.outputFormat)
                            muxer.start()
                            muxerStarted = true
                        }
                    }
                    outIdx >= 0 -> {
                        val encodedData = codec.getOutputBuffer(outIdx)
                        if (encodedData != null && (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 && bufferInfo.size > 0 && muxerStarted) {
                            encodedData.position(bufferInfo.offset)
                            encodedData.limit(bufferInfo.offset + bufferInfo.size)
                            muxer.writeSampleData(trackIndex, encodedData, bufferInfo)
                        }
                        codec.releaseOutputBuffer(outIdx, false)
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            outputDone = true
                        }
                    }
                }
            }

            renderBitmap.recycle()
            if (outFile.exists() && outFile.length() > 1024L) {
                return@withContext outFile
            }
            return@withContext null
        } catch (t: Throwable) {
            Log.w(TAG, "MP4 encode fallback triggered: ${t.message}", t)
            if (outFile.exists()) outFile.delete()
            return@withContext null
        } finally {
            try {
                codec?.stop()
            } catch (_: Exception) {}
            try {
                codec?.release()
            } catch (_: Exception) {}
            try {
                if (muxerStarted) muxer?.stop()
            } catch (_: Exception) {}
            try {
                muxer?.release()
            } catch (_: Exception) {}
        }
    }

    private fun drawCompositeFrame(
        canvas: Canvas,
        frames: List<Bitmap>,
        width: Int,
        height: Int,
        progress: Float,
        paint: Paint,
        vignettePaint: Paint
    ) {
        canvas.drawColor(0xFF05070D.toInt())
        val count = frames.size
        val exact = (progress.coerceIn(0f, 0.9999f)) * count
        val idx = floor(exact).toInt().coerceIn(0, count - 1)
        val local = exact - idx
        val nextIdx = (idx + 1) % count

        val dirX = if (idx % 2 == 0) 1f else -1f
        val zoomA = 1.06f + local * 0.14f
        val panXA = dirX * (local - 0.5f)
        val panYA = (if (idx % 3 == 0) 0.35f else -0.35f) * (local - 0.5f)

        paint.alpha = 255
        drawCoverBitmap(canvas, frames[idx], width, height, zoomA, panXA, panYA, paint)

        if (count > 1 && local > 0.78f) {
            val fade = ((local - 0.78f) / 0.22f).coerceIn(0f, 1f)
            paint.alpha = (fade * 255f).toInt()
            drawCoverBitmap(canvas, frames[nextIdx], width, height, 1.06f, -dirX * 0.5f, 0f, paint)
            paint.alpha = 255
        }

        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), vignettePaint)
    }

    private fun drawCoverBitmap(
        canvas: Canvas,
        bmp: Bitmap,
        w: Int,
        h: Int,
        zoom: Float,
        panX: Float,
        panY: Float,
        paint: Paint
    ) {
        val baseScale = max(w.toFloat() / bmp.width.coerceAtLeast(1), h.toFloat() / bmp.height.coerceAtLeast(1))
        val drawW = bmp.width * baseScale * zoom
        val drawH = bmp.height * baseScale * zoom
        val dx = (w - drawW) * 0.5f + panX * (drawW - w) * 0.4f
        val dy = (h - drawH) * 0.5f + panY * (drawH - h) * 0.4f
        canvas.save()
        canvas.translate(dx, dy)
        canvas.scale(drawW / bmp.width.coerceAtLeast(1), drawH / bmp.height.coerceAtLeast(1))
        canvas.drawBitmap(bmp, 0f, 0f, paint)
        canvas.restore()
    }

    private fun fillYuvImageFromArgb(image: Image, argb: IntArray, width: Int, height: Int) {
        val planes = image.planes
        val yBuf = planes[0].buffer
        val uBuf = planes[1].buffer
        val vBuf = planes[2].buffer

        val yRowStride = planes[0].rowStride
        val yPixStride = planes[0].pixelStride
        val uRowStride = planes[1].rowStride
        val uPixStride = planes[1].pixelStride
        val vRowStride = planes[2].rowStride
        val vPixStride = planes[2].pixelStride

        for (j in 0 until height) {
            val yRowOffset = j * yRowStride
            val cRowOffsetU = (j shr 1) * uRowStride
            val cRowOffsetV = (j shr 1) * vRowStride
            for (i in 0 until width) {
                val px = argb[j * width + i]
                val r = (px ushr 16) and 0xFF
                val g = (px ushr 8) and 0xFF
                val b = px and 0xFF
                val y = (((66 * r + 129 * g + 25 * b + 128) shr 8) + 16).coerceIn(0, 255)
                yBuf.put(yRowOffset + i * yPixStride, y.toByte())

                if ((j and 1) == 0 && (i and 1) == 0) {
                    val u = (((-38 * r - 74 * g + 112 * b + 128) shr 8) + 128).coerceIn(0, 255)
                    val v = (((112 * r - 94 * g - 18 * b + 128) shr 8) + 128).coerceIn(0, 255)
                    val ci = i shr 1
                    uBuf.put(cRowOffsetU + ci * uPixStride, u.toByte())
                    vBuf.put(cRowOffsetV + ci * vPixStride, v.toByte())
                }
            }
        }
    }

    private fun argbToNv12(argb: IntArray, width: Int, height: Int): ByteArray {
        val frameSize = width * height
        val yuv = ByteArray(frameSize * 3 / 2)
        var yIndex = 0
        var uvIndex = frameSize
        for (j in 0 until height) {
            for (i in 0 until width) {
                val px = argb[j * width + i]
                val r = (px ushr 16) and 0xFF
                val g = (px ushr 8) and 0xFF
                val b = px and 0xFF
                val y = (((66 * r + 129 * g + 25 * b + 128) shr 8) + 16).coerceIn(0, 255)
                yuv[yIndex++] = y.toByte()
                if ((j and 1) == 0 && (i and 1) == 0) {
                    val u = (((-38 * r - 74 * g + 112 * b + 128) shr 8) + 128).coerceIn(0, 255)
                    val v = (((112 * r - 94 * g - 18 * b + 128) shr 8) + 128).coerceIn(0, 255)
                    yuv[uvIndex++] = u.toByte()
                    yuv[uvIndex++] = v.toByte()
                }
            }
        }
        return yuv
    }
}
