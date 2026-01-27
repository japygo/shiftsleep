package com.japygo.shiftsleep.data.sensor

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject

class AudioCaptureManager @Inject constructor() {

    private var audioRecord: AudioRecord? = null
    private val isRecording = AtomicBoolean(false)
    private val sampleRate = 16000 // YAMNet expects 16kHz
    private val channelConfig = AudioFormat.CHANNEL_IN_MONO
    private val audioFormat = AudioFormat.ENCODING_PCM_16BIT
    private val bufferSize = AudioRecord.getMinBufferSize(sampleRate, channelConfig, audioFormat)

    // YAMNet expects 0.975s chunks. However, for real-time DB visualization, we need smaller chunks.
    // We'll read in small chunks (e.g., 0.1s = 1600 samples) and let the Service or Classifier accumulator handle buffering for Model.
    private val readSize = 1600 // 0.1s latency 

    @SuppressLint("MissingPermission") // Handled by caller/service
    suspend fun startListening(onAudioChunk: (ShortArray) -> Unit) {
        if (isRecording.get()) return

        try {
            audioRecord = AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                channelConfig,
                audioFormat,
                maxOf(bufferSize, readSize * 2) // Ensure buffer is large enough
            )

            if (audioRecord?.state != AudioRecord.STATE_INITIALIZED) {
                // Log error or throw
                return
            }

            audioRecord?.startRecording()
            isRecording.set(true)

            withContext(Dispatchers.IO) {
                val buffer = ShortArray(readSize)
                while (isRecording.get() && isActive) {
                    val readResult = audioRecord?.read(buffer, 0, readSize) ?: -1
                    if (readResult > 0) {
                        // Copy buffer to avoid race conditions if needed, 
                        // but here we pass reference assuming immediate consumer or copy there.
                        // Ideally pass a copy for thread safety.
                        onAudioChunk(buffer.copyOf())
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            stopListening()
        }
    }

    fun stopListening() {
        isRecording.set(false)
        try {
            audioRecord?.stop()
            audioRecord?.release()
        } catch (e: Exception) {
            e.printStackTrace()
        }
        audioRecord = null
    }
}
