package com.nutrino.audiocutter.data.RepoImpl

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import androidx.annotation.OptIn
import androidx.annotation.RequiresApi
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import com.nutrino.audiocutter.core.crashanalytics.CrashAnalyticsHelper
import com.nutrino.audiocutter.domain.Repository.AnalyticsRepository
import com.nutrino.audiocutter.domain.Repository.VideoFilterRepository
import com.nutrino.audiocutter.domain.StateHandeling.ResultState
import com.nutrino.audiocutter.presentation.Utils.VideoFilter
import com.nutrino.audiocutter.presentation.Utils.VideoFilterEngine
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.io.File
import javax.inject.Inject

@OptIn(UnstableApi::class)
class VideoFilterRepoImpl @Inject constructor(
    private val context: Context,
    private val analyticsRepository: AnalyticsRepository,
    private val crashAnalyticsHelper: CrashAnalyticsHelper
) : VideoFilterRepository {

    private val TAG = "VideoFilterRepo"

    override suspend fun applyVideoFilter(
        uri: Uri,
        filter: VideoFilter,
        filename: String
    ): Flow<ResultState<String>> = flow {
        emit(ResultState.Loading)

        val resultChannel = Channel<ResultState<String>>()

        try {
            val mediaItem = MediaItem.fromUri(uri)

            val videoEffects: List<Effect> = VideoFilterEngine.getFilterEffects(filter)
            val audioProcessors: List<AudioProcessor> = emptyList()
            val effects = Effects(audioProcessors, videoEffects)

            val editedMediaItem = EditedMediaItem.Builder(mediaItem)
                .setEffects(effects)
                .build()

            val outputFile = File(context.cacheDir, "$filename.mp4")

            val transformer = Transformer.Builder(context)
                .setVideoMimeType(MimeTypes.VIDEO_H264)
                .addListener(object : Transformer.Listener {
                    override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                        try {
                            val savedUri = saveVideoFile(outputFile, "${filename}_${System.currentTimeMillis()}")
                            if (savedUri != null) {
                                analyticsRepository.logEventsNonSuspend("apply_video_filter_success", null)
                                crashAnalyticsHelper.successLog(TAG, "Successfully applied filter $filter to $filename")
                                resultChannel.trySend(ResultState.Success(savedUri.toString()))
                            } else {
                                val errorMsg = "Failed to save filtered video to storage"
                                analyticsRepository.logEventsNonSuspend("apply_video_filter_error", android.os.Bundle().apply {
                                    putString("error", errorMsg)
                                })
                                crashAnalyticsHelper.errorLog(TAG, errorMsg)
                                resultChannel.trySend(ResultState.Error(errorMsg))
                            }
                        } catch (e: Exception) {
                            crashAnalyticsHelper.logNonFatalException(e, "Exception saving filtered video for $filename")
                            resultChannel.trySend(ResultState.Error(e.message ?: "Error saving video"))
                        }
                    }

                    override fun onError(
                        composition: Composition,
                        exportResult: ExportResult,
                        exportException: ExportException
                    ) {
                        analyticsRepository.logEventsNonSuspend("apply_video_filter_error", android.os.Bundle().apply {
                            putString("error", exportException.message)
                        })
                        crashAnalyticsHelper.logNonFatalException(exportException, "Error applying filter to $filename")
                        crashAnalyticsHelper.errorLog(TAG, exportException.message ?: "Video filter export failed")
                        resultChannel.trySend(ResultState.Error(exportException.message ?: "Video filter failed"))
                    }
                })
                .build()

            transformer.start(editedMediaItem, outputFile.absolutePath)

            emit(resultChannel.receive())

        } catch (e: Exception) {
            crashAnalyticsHelper.logNonFatalException(e, "Exception in applyVideoFilter: $filename")
            emit(ResultState.Error(e.message ?: "Something went wrong"))
        }
    }

    private fun saveVideoFile(sourceFile: File, displayName: String): Uri? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                saveToDownloads(sourceFile, displayName)
            } else {
                saveToLegacyDownloads(sourceFile, displayName)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error in saveVideoFile: ${e.message}", e)
            null
        }
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun saveToDownloads(sourceFile: File, displayName: String): Uri? {
        if (!sourceFile.exists()) return null

        val resolver = context.contentResolver
        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, "$displayName.mp4")
            put(MediaStore.MediaColumns.MIME_TYPE, "video/mp4")
            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }

        val collection = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val itemUri = resolver.insert(collection, contentValues) ?: return null

        return try {
            resolver.openOutputStream(itemUri)?.use { outputStream ->
                sourceFile.inputStream().use { inputStream ->
                    inputStream.copyTo(outputStream)
                }
            }

            contentValues.clear()
            contentValues.put(MediaStore.MediaColumns.IS_PENDING, 0)
            resolver.update(itemUri, contentValues, null, null)

            if (sourceFile.exists()) {
                sourceFile.delete()
            }
            itemUri
        } catch (e: Exception) {
            Log.e(TAG, "Error writing to MediaStore", e)
            resolver.delete(itemUri, null, null)
            null
        }
    }

    private fun saveToLegacyDownloads(sourceFile: File, displayName: String): Uri? {
        if (!sourceFile.exists()) return null

        val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        if (!downloadsDir.exists()) {
            downloadsDir.mkdirs()
        }

        val targetFile = File(downloadsDir, "$displayName.mp4")

        return try {
            sourceFile.inputStream().use { input ->
                targetFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            if (sourceFile.exists()) {
                sourceFile.delete()
            }
            Uri.fromFile(targetFile)
        } catch (e: Exception) {
            Log.e(TAG, "Legacy save failed", e)
            null
        }
    }
}
