package com.example.data.ai

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.privacy.AppLanguageStore
import kotlinx.coroutines.CancellationException
import org.tensorflow.lite.task.vision.classifier.ImageClassifier
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.channels.FileChannel

enum class LocalModelSource {
    NONE,
    BUNDLED_ASSET,
    USER_IMPORTED
}

data class LocalModelInfo(
    val source: LocalModelSource,
    val displayName: String,
    val modelPathOrAsset: String,
    val hasExternalLabels: Boolean = false
)

class LocalModelManager(context: Context) {
    private val appContext = context.applicationContext
    private val settingsStore = VisionSettingsStore(appContext)
    private val modelDir = File(appContext.filesDir, "models")
    private val importedModelFile = File(modelDir, IMPORTED_MODEL_FILE_NAME)
    private val importedLabelsFile = File(modelDir, IMPORTED_LABELS_FILE_NAME)

    fun getActiveModel(): LocalModelInfo? {
        if (importedModelFile.exists() && importedModelFile.length() > MIN_MODEL_BYTES) {
            return LocalModelInfo(
                source = LocalModelSource.USER_IMPORTED,
                displayName = settingsStore.getImportedModelName() ?: IMPORTED_MODEL_FILE_NAME,
                modelPathOrAsset = importedModelFile.absolutePath,
                hasExternalLabels = importedLabelsFile.exists()
            )
        }

        val assetModels = runCatching {
            appContext.assets.list("models").orEmpty()
                .filter { it.endsWith(".tflite", ignoreCase = true) }
        }.getOrDefault(emptyList())

        val preferred = PREFERRED_BUNDLED_NAMES.firstOrNull { it in assetModels } ?: assetModels.firstOrNull()
        if (preferred != null) {
            return LocalModelInfo(
                source = LocalModelSource.BUNDLED_ASSET,
                displayName = preferred,
                modelPathOrAsset = "models/$preferred"
            )
        }

        return null
    }

    fun isAnyLocalModelAvailable(): Boolean = getActiveModel() != null

    fun createClassifier(maxResults: Int = 3, scoreThreshold: Float = 0.08f): Pair<LocalModelInfo, ImageClassifier>? {
        val info = getActiveModel() ?: return null
        val options = ImageClassifier.ImageClassifierOptions.builder()
            .setMaxResults(maxResults)
            .setScoreThreshold(scoreThreshold)
            .build()
        val classifier = when (info.source) {
            LocalModelSource.USER_IMPORTED -> {
                val targetFile = File(info.modelPathOrAsset)
                if (!isInsideModelDir(targetFile)) return null
                val byteBuffer = mapFileReadOnly(targetFile)
                ImageClassifier.createFromBufferAndOptions(byteBuffer, options)
            }
            LocalModelSource.BUNDLED_ASSET -> {
                ImageClassifier.createFromFileAndOptions(appContext, info.modelPathOrAsset, options)
            }
            LocalModelSource.NONE -> return null
        }
        return info to classifier
    }

    fun readImportedLabels(): List<String> {
        if (!importedLabelsFile.exists()) return emptyList()
        return runCatching {
            importedLabelsFile.readLines(Charsets.UTF_8)
                .map { it.trim() }
                .filter { it.isNotEmpty() }
        }.getOrDefault(emptyList())
    }

    fun importModel(modelUri: Uri, labelsUri: Uri? = null): Result<LocalModelInfo> {
        val isGerman = AppLanguageStore.isGerman(appContext)
        if (!modelDir.exists() && !modelDir.mkdirs()) {
            return Result.failure(
                IOException(if (isGerman) "Modellordner konnte nicht erstellt werden." else "Could not create model directory.")
            )
        }

        val fallbackName = if (isGerman) "Importiertes Modell.tflite" else "Imported Model.tflite"
        val displayName = sanitizeDisplayName(resolveDisplayName(modelUri) ?: fallbackName, isGerman)
        if (!displayName.endsWith(".tflite", ignoreCase = true)) {
            return Result.failure(
                IllegalArgumentException(if (isGerman) "Bitte eine .tflite-Modelldatei auswählen." else "Please select a .tflite model file.")
            )
        }

        val tempModel = File(modelDir, "temp_import.tflite")
        val tempLabels = File(modelDir, "temp_labels.txt")
        return try {
            var totalBytes = 0L
            appContext.contentResolver.openInputStream(modelUri)?.use { input ->
                FileOutputStream(tempModel).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        totalBytes += read
                        if (totalBytes > MAX_MODEL_BYTES) {
                            throw IllegalArgumentException(
                                if (isGerman) "Die Datei ist größer als 100 MB." else "The file exceeds 100 MB."
                            )
                        }
                        output.write(buffer, 0, read)
                    }
                }
            } ?: return Result.failure(
                IOException(if (isGerman) "Die ausgewählte Datei konnte nicht geöffnet werden." else "Could not open the selected file.")
            )

            if (totalBytes < MIN_MODEL_BYTES) {
                return Result.failure(
                    IllegalArgumentException(
                        if (isGerman) "Die Datei ist zu klein für ein gültiges TFLite-Modell." else "The file is too small to be a valid TFLite model."
                    )
                )
            }

            if (!hasTfliteHeader(tempModel)) {
                return Result.failure(
                    IllegalArgumentException(
                        if (isGerman) "Die Datei besitzt keinen gültigen TFLite-Header (TFL3)." else "The file does not have a valid TFLite header (TFL3)."
                    )
                )
            }

            // Validate immediately with TFLite Task Vision using a zero-copy mapped buffer.
            val testOptions = ImageClassifier.ImageClassifierOptions.builder()
                .setMaxResults(3)
                .setScoreThreshold(0.05f)
                .build()
            val testClassifier = try {
                ImageClassifier.createFromBufferAndOptions(mapFileReadOnly(tempModel), testOptions)
            } catch (_: Exception) {
                throw IllegalArgumentException(
                    if (isGerman) {
                        "Das Modell konnte nicht geladen werden. Stelle sicher, dass es ein Bildklassifikations-Modell mit eingebetteten TFLite-Metadaten (inkl. Labels) ist."
                    } else {
                        "Could not load the model. Ensure it is an image classification model with embedded TFLite metadata (including labels)."
                    }
                )
            }
            testClassifier.close()

            if (labelsUri != null) {
                copyLabelsFile(labelsUri, tempLabels)
            }

            if (importedModelFile.exists()) importedModelFile.delete()
            if (!tempModel.renameTo(importedModelFile)) {
                tempModel.copyTo(importedModelFile, overwrite = true)
                tempModel.delete()
            }

            if (labelsUri != null && tempLabels.exists()) {
                if (importedLabelsFile.exists()) importedLabelsFile.delete()
                if (!tempLabels.renameTo(importedLabelsFile)) {
                    tempLabels.copyTo(importedLabelsFile, overwrite = true)
                    tempLabels.delete()
                }
            } else if (importedLabelsFile.exists()) {
                importedLabelsFile.delete()
            }

            settingsStore.saveImportedModelMeta(displayName, if (importedLabelsFile.exists()) IMPORTED_LABELS_FILE_NAME else null)
            Result.success(
                LocalModelInfo(
                    source = LocalModelSource.USER_IMPORTED,
                    displayName = displayName,
                    modelPathOrAsset = importedModelFile.absolutePath,
                    hasExternalLabels = importedLabelsFile.exists()
                )
            )
        } catch (ce: CancellationException) {
            tempModel.delete()
            tempLabels.delete()
            throw ce
        } catch (e: Exception) {
            tempModel.delete()
            tempLabels.delete()
            Result.failure(e)
        }
    }

    fun removeImportedModel() {
        if (importedModelFile.exists()) importedModelFile.delete()
        if (importedLabelsFile.exists()) importedLabelsFile.delete()
        settingsStore.clearImportedModelMeta()
    }

    private fun isInsideModelDir(file: File): Boolean {
        return runCatching {
            val basePath = modelDir.canonicalPath + File.separator
            file.canonicalPath.startsWith(basePath)
        }.getOrDefault(false)
    }

    private fun copyLabelsFile(labelsUri: Uri, target: File) {
        appContext.contentResolver.openInputStream(labelsUri)?.use { input ->
            FileOutputStream(target).use { output ->
                val buffer = ByteArray(4096)
                var total = 0L
                while (true) {
                    val read = input.read(buffer)
                    if (read == -1) break
                    total += read
                    if (total > MAX_LABELS_BYTES) {
                        val isGerman = AppLanguageStore.isGerman(appContext)
                        throw IllegalArgumentException(
                            if (isGerman) "Die Label-Datei ist größer als 512 KB." else "The labels file exceeds 512 KB."
                        )
                    }
                    output.write(buffer, 0, read)
                }
            }
        }
    }

    private fun mapFileReadOnly(file: File): ByteBuffer {
        FileInputStream(file).use { inputStream ->
            val channel = inputStream.channel
            return channel.map(FileChannel.MapMode.READ_ONLY, 0L, channel.size())
        }
    }

    private fun hasTfliteHeader(file: File): Boolean {
        return runCatching {
            file.inputStream().use { stream ->
                val header = ByteArray(8)
                val read = stream.read(header)
                read >= 8 &&
                    header[4] == 'T'.code.toByte() &&
                    header[5] == 'F'.code.toByte() &&
                    header[6] == 'L'.code.toByte() &&
                    header[7] == '3'.code.toByte()
            }
        }.getOrDefault(false)
    }

    private fun resolveDisplayName(uri: Uri): String? {
        return runCatching {
            appContext.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        }.getOrNull()
    }

    companion object {
        const val IMPORTED_MODEL_FILE_NAME = "imported_pet_model.tflite"
        const val IMPORTED_LABELS_FILE_NAME = "imported_labels.txt"
        private const val MIN_MODEL_BYTES = 1024L
        private const val MAX_MODEL_BYTES = 100L * 1024L * 1024L
        private const val MAX_LABELS_BYTES = 512L * 1024L
        private val PREFERRED_BUNDLED_NAMES = listOf(
            "pet_breed_model.tflite",
            "stanford_dogs.tflite",
            "oxford_pet.tflite",
            "efficientnet_lite0_fp32.tflite"
        )

        internal fun sanitizeDisplayName(rawName: String, isGerman: Boolean = true): String {
            val cleaned = rawName
                .replace(Regex("[\\u0000-\\u001F\\u007F]"), "")
                .substringAfterLast('/')
                .substringAfterLast('\\')
                .replace("..", "")
                .trim()
                .take(100)
            return cleaned.ifBlank { if (isGerman) "Importiertes Modell.tflite" else "Imported Model.tflite" }
        }
    }
}
