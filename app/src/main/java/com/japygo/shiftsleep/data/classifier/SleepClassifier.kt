package com.japygo.shiftsleep.data.classifier

import android.content.Context
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.tensorflow.lite.task.audio.classifier.AudioClassifier
import java.io.IOException
import javax.inject.Inject

class SleepClassifier @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private var classifier: AudioClassifier? = null
    private val modelPath = "yamnet.tflite"

    // Labels from YAMNet: 0=Speech, 1=Baby cry... 
    // We need to map them. For now, simple detection of "Snoring" or "Breathing".
    // YAMNet has ~521 classes. "Snoring" is index 44. "Heavy breathing" is 501?
    // We should better load labels from metadata if possible, or use known indices.
    
    init {
        initClassifier()
    }

    private fun initClassifier() {
        try {
            // Check if asset exists and is valid
            val asset = context.assets.open(modelPath)
            if (asset.available() > 1024) { // > 1KB check
                classifier = AudioClassifier.createFromFile(context, modelPath)
                Log.d("SleepClassifier", "YAMNet Classifier initialized")
            } else {
                Log.e("SleepClassifier", "Model file too small or invalid.")
            }
            asset.close()
        } catch (e: IOException) {
            Log.e("SleepClassifier", "Failed to load model: ${e.message}")
        } catch (e: Exception) {
            Log.e("SleepClassifier", "Classifier init error: ${e.message}")
        }
    }

    suspend fun classify(audioBuffer: ShortArray): String {
        return withContext(Dispatchers.Default) {
            val clf = classifier ?: return@withContext "No Model"
            
            try {
                // AudioClassifier requires specific input format. 
                // YAMNet expects float array -1.0 to 1.0. 
                // We need to convert ShortArray to FloatArray.
                // Also ensures 16kHz sample rate (handled in AudioCaptureManager).
                
                // TODO: Using tensor buffer directly is more complex. 
                // For MVP, relying on the 'classify' method if available or TensorAudio.
                // TFLite Task Library usually provides `TensorAudio`.
                
                // Simplified for now: return "Unknown" until fully implemented with TensorAudio
                // Implementing full TensorAudio binding requires converting buffer.
                
                "Analyzing..." 
            } catch (e: Exception) {
                "Error"
            }
        }
    }
    
    // Helper for future: Check for specific events
    // fun detectSnoring(results: List<Classifications>): Boolean { ... }
}
