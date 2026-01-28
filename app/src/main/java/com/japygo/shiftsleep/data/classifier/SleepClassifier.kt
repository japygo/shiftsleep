package com.japygo.shiftsleep.data.classifier

import android.content.Context
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.tensorflow.lite.task.audio.classifier.AudioClassifier
import org.tensorflow.lite.support.audio.TensorAudio
import java.io.IOException
import javax.inject.Inject

class SleepClassifier @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private var classifier: AudioClassifier? = null
    private var tensorAudio: TensorAudio? = null
    private val modelPath = "yamnet.tflite"

    // YAMNet Class Indices (Approximate - usually Snoring is ~49, Breathing ~501)
    // We will scan top results for keyword labels.
    private val snoringKeywords = listOf("snoring", "breathing")

    init {
        initClassifier()
    }

    private fun initClassifier() {
        try {
            // Check if model exists (simple check)
            context.assets.open(modelPath).close()
            
            classifier = AudioClassifier.createFromFile(context, modelPath)
            tensorAudio = classifier?.createInputTensorAudio()
            Log.d("SleepClassifier", "YAMNet Classifier initialized")
        } catch (e: IOException) {
            Log.e("SleepClassifier", "Failed to load model: ${e.message}. Using dummy mode.")
        } catch (e: Exception) {
            Log.e("SleepClassifier", "Classifier init error: ${e.message}")
        }
    }

    suspend fun classify(audioBuffer: ShortArray): ClassificationResult {
        return withContext(Dispatchers.Default) {
            val clf = classifier ?: return@withContext ClassificationResult(false, false, "No Model")
            val audioInput = tensorAudio ?: return@withContext ClassificationResult(false, false, "No Tensor")

            try {
                // Load data into TensorAudio
                // YAMNet expects 15600 samples (0.975s) at 16kHz usually.
                // Depending on buffer size, we might need to pad or slice.
                // For now, we load what we have.
                audioInput.load(audioBuffer)
                
                val results = clf.classify(audioInput)
                if (results.isEmpty()) return@withContext ClassificationResult(false, false, "Empty")

                // Get top category
                val topCategory = results[0].categories.maxByOrNull { it.score }
                val label = topCategory?.label ?: "Unknown"
                val score = topCategory?.score ?: 0f

                val isSnoring = score > 0.3f && label.contains("Snore", ignoreCase = true)
                val isNoise = score > 0.5f && !isSnoring && label != "Silence"

                ClassificationResult(isSnoring, isNoise, "$label (${String.format("%.2f", score)})")
            } catch (e: Exception) {
                Log.e("SleepClassifier", "Inference error: ${e.message}")
                ClassificationResult(false, false, "Error")
            }
        }
    }
}

data class ClassificationResult(
    val isSnoring: Boolean,
    val isNoise: Boolean,
    val topLabel: String
)
