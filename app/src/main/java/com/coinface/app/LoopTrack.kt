package com.coinface.app

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import java.io.ByteArrayOutputStream

/** Loads a short sound into memory and repeats its first [frames] frames without a gap. */
object LoopTrack {
    private const val TIMEOUT_US = 10_000L

    /** Slow, so call it off the main thread. Throws if the sound can't be decoded. */
    fun load(context: Context, sound: Int, frames: Int): AudioTrack {
        val extractor = MediaExtractor()
        try {
            context.resources.openRawResourceFd(sound).use {
                extractor.setDataSource(it.fileDescriptor, it.startOffset, it.length)
            }
            val format = extractor.getTrackFormat(0)
            extractor.selectTrack(0)
            val rate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            val channels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            val size = frames * channels * 2
            val pcm = decode(extractor, format, size)
            check(pcm.size >= size) { "Sound is too short: ${pcm.size} of $size bytes" }

            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(rate)
                        .setChannelMask(if (channels == 1) AudioFormat.CHANNEL_OUT_MONO else AudioFormat.CHANNEL_OUT_STEREO)
                        .build()
                )
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(size)
                .build()
            check(track.write(pcm, 0, size) == size) { "Could not fill the track" }
            check(track.setLoopPoints(0, frames, -1) == AudioTrack.SUCCESS) { "Could not set the loop" }
            return track
        } finally {
            extractor.release()
        }
    }

    /** Decodes to 16-bit samples, stopping once there are [wanted] bytes. */
    private fun decode(extractor: MediaExtractor, format: MediaFormat, wanted: Int): ByteArray {
        val codec = MediaCodec.createDecoderByType(format.getString(MediaFormat.KEY_MIME)!!)
        try {
            codec.configure(format, null, null, 0)
            codec.start()
            val pcm = ByteArrayOutputStream(wanted)
            val info = MediaCodec.BufferInfo()
            var inputDone = false
            while (pcm.size() < wanted) {
                if (!inputDone) {
                    val index = codec.dequeueInputBuffer(TIMEOUT_US)
                    if (index >= 0) {
                        val read = extractor.readSampleData(codec.getInputBuffer(index)!!, 0)
                        if (read < 0) {
                            codec.queueInputBuffer(index, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            codec.queueInputBuffer(index, 0, read, extractor.sampleTime, 0)
                            extractor.advance()
                        }
                    }
                }
                val index = codec.dequeueOutputBuffer(info, TIMEOUT_US)
                if (index >= 0) {
                    val chunk = ByteArray(info.size)
                    val buffer = codec.getOutputBuffer(index)!!
                    buffer.position(info.offset)
                    buffer.get(chunk)
                    pcm.write(chunk)
                    codec.releaseOutputBuffer(index, false)
                    if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) break
                }
            }
            return pcm.toByteArray()
        } finally {
            codec.release()
        }
    }
}
