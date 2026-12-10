package com.lemon.yingshi.tv.domain.service

import com.lemon.yingshi.tv.data.local.database.dao.OfflineDownloadDao
import com.lemon.yingshi.tv.data.local.database.entity.OfflineDownloadEntity
import com.lemon.yingshi.tv.data.local.database.entity.OfflineDownloadStatus
import com.lemon.yingshi.tv.data.preferences.MacCmsPreferences
import android.net.Uri
import java.io.File
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

data class OfflineDownloadSummary(
    val downloadingCount: Int,
    val completedCount: Int,
    val totalStorageBytes: Long = 0L
) {
    val totalCount: Int get() = downloadingCount + completedCount
}

data class OfflineDownloadItem(
    val id: String,
    val mediaId: String,
    val episodeId: String?,
    val title: String,
    val episodeTitle: String?,
    val posterUrl: String?,
    val videoUrl: String,
    val status: String,
    val progress: Int,
    val localPlaybackUrl: String?,
    val errorMessage: String?,
    val updatedAt: Long,
    val storageSizeBytes: Long = 0L
) {
    val isCompleted: Boolean get() = status == OfflineDownloadStatus.COMPLETED
    val isPaused: Boolean get() = status == OfflineDownloadStatus.PAUSED
    val isActive: Boolean get() = status == OfflineDownloadStatus.PENDING ||
        status == OfflineDownloadStatus.DOWNLOADING
    val canPause: Boolean get() = isActive
    val canResume: Boolean get() = isPaused || status == OfflineDownloadStatus.FAILED
}

@Singleton
class OfflineDownloadService @Inject constructor(
    private val offlineDownloadDao: OfflineDownloadDao,
    private val macCmsPreferences: MacCmsPreferences,
    private val offlineDownloadManager: OfflineDownloadManager
) {

    private val enqueueMutex = Mutex()

    fun observeLibrary(): Flow<List<OfflineDownloadItem>> =
        offlineDownloadDao.observeAllDownloads()
            .map { items -> items.map { it.toItem() } }
            .flowOn(Dispatchers.IO)

    fun getAllDownloads(): Flow<List<OfflineDownloadItem>> {
        return macCmsPreferences.serverUrl.flatMapLatest { serverUrl ->
            offlineDownloadDao.getDownloadsByServer(serverUrl).map { list ->
                list.map { it.toItem() }
            }
        }.flowOn(Dispatchers.IO)
    }

    fun observeDownloadCount(): Flow<Int> {
        return macCmsPreferences.serverUrl.flatMapLatest { serverUrl ->
            offlineDownloadDao.observeDownloadCount(serverUrl)
        }
    }

    fun observeDownloadSummary(): Flow<OfflineDownloadSummary> {
        return macCmsPreferences.serverUrl.flatMapLatest { serverUrl ->
            offlineDownloadDao.getDownloadsByServer(serverUrl).map { list ->
                OfflineDownloadSummary(
                    downloadingCount = list.count {
                        it.status == OfflineDownloadStatus.PENDING ||
                            it.status == OfflineDownloadStatus.DOWNLOADING
                    },
                    completedCount = list.count { it.status == OfflineDownloadStatus.COMPLETED },
                    totalStorageBytes = offlineDownloadManager.getOfflineStorageSizeBytes()
                )
            }
        }
    }

    suspend fun findDownload(mediaId: String, episodeId: String?): OfflineDownloadItem? {
        return offlineDownloadDao.findDownload(currentServerUrl(), mediaId, episodeId)?.toItem()
    }

    suspend fun findLocalPlaybackUrl(mediaId: String, episodeId: String?, videoUrl: String): String? =
        withContext(Dispatchers.IO) {
            val serverUrl = currentServerUrl()
            val exact = offlineDownloadDao.findDownload(serverUrl, mediaId, episodeId)
            exact?.validLocalPlaybackUrl() ?: offlineDownloadDao
                .findDownloadsByUrl(serverUrl, mediaId, videoUrl.trim())
                .firstNotNullOfOrNull { it.validLocalPlaybackUrl() }
        }

    suspend fun validateLocalPlaybackUrl(url: String?): String? =
        withContext(Dispatchers.IO) { url?.takeIf { it.isPlayableFile() } }

    private fun OfflineDownloadEntity.validLocalPlaybackUrl(): String? =
        localPlaybackUrl?.takeIf { status == OfflineDownloadStatus.COMPLETED && it.isPlayableFile() }

    private fun String.isPlayableFile(): Boolean {
        val uri = Uri.parse(this)
        val path = uri.path ?: return false
        return uri.scheme == "file" && File(path).let { it.isFile && it.length() > 0 }
    }

    suspend fun enqueueDownload(
        mediaId: String,
        episodeId: String?,
        title: String,
        episodeTitle: String?,
        posterUrl: String?,
        videoUrl: String
    ): OfflineDownloadItem = enqueueMutex.withLock {
        val serverUrl = currentServerUrl()
        val id = buildDownloadId(serverUrl, mediaId, episodeId)
        val exact = offlineDownloadDao.findDownload(serverUrl, mediaId, episodeId)
        val candidates = (listOfNotNull(exact) +
            offlineDownloadDao.findDownloadsByUrl(serverUrl, mediaId, videoUrl.trim())).distinctBy { it.id }
        val completed = withContext(Dispatchers.IO) {
            candidates.firstOrNull { it.validLocalPlaybackUrl() != null }
        }
        if (completed != null) return completed.toItem()

        val existing = candidates.firstOrNull { it.status != OfflineDownloadStatus.COMPLETED }
        if (existing != null) {
            if (existing.status == OfflineDownloadStatus.FAILED) {
                offlineDownloadManager.resume(existing.id)
                return existing.copy(status = OfflineDownloadStatus.PENDING).toItem()
            }
            return existing.toItem()
        }
        if (exact != null) offlineDownloadManager.delete(exact.id)

        val entity = OfflineDownloadEntity(
            id = id,
            serverUrl = serverUrl,
            mediaId = mediaId,
            episodeId = episodeId,
            title = title,
            episodeTitle = episodeTitle,
            posterUrl = posterUrl,
            videoUrl = videoUrl.trim(),
            status = OfflineDownloadStatus.PENDING
        )
        offlineDownloadDao.insertDownload(entity)
        offlineDownloadManager.enqueue(entity)
        return entity.toItem()
    }

    suspend fun deleteDownload(id: String) = offlineDownloadManager.delete(id)

    suspend fun pauseDownload(id: String) = offlineDownloadManager.pause(id)

    suspend fun resumeDownload(id: String) {
        val item = offlineDownloadDao.getDownloadById(id) ?: return
        val missingFile = item.status == OfflineDownloadStatus.COMPLETED &&
            validateLocalPlaybackUrl(item.localPlaybackUrl) == null
        offlineDownloadManager.resume(id, repairMissingFile = missingFile)
    }

    suspend fun pauseAllDownloads() {
        offlineDownloadManager.pauseAll(currentServerUrl())
    }

    suspend fun resumeAllDownloads() {
        offlineDownloadManager.resumeAll(currentServerUrl())
    }

    suspend fun clearAllDownloads() = offlineDownloadManager.clear(currentServerUrl())

    private suspend fun currentServerUrl(): String = macCmsPreferences.serverUrl.first()

    companion object {
        fun buildDownloadId(serverUrl: String, mediaId: String, episodeId: String?): String {
            val episodePart = episodeId ?: "movie"
            return "${serverUrl.hashCode()}_${sanitizeIdPart(mediaId)}_${sanitizeIdPart(episodePart)}"
        }

        private fun sanitizeIdPart(value: String): String =
            value.replace(':', '_').replace('/', '_').replace('\\', '_')
    }

    private fun OfflineDownloadEntity.toItem(): OfflineDownloadItem {
        val diskSize = offlineDownloadManager.getDownloadSizeBytes(id)
        return OfflineDownloadItem(
            id = id,
            mediaId = mediaId,
            episodeId = episodeId,
            title = title,
            episodeTitle = episodeTitle,
            posterUrl = posterUrl,
            videoUrl = videoUrl,
            status = if (status == OfflineDownloadStatus.COMPLETED && validLocalPlaybackUrl() == null)
                OfflineDownloadStatus.FAILED else status,
            progress = progress,
            localPlaybackUrl = localPlaybackUrl,
            errorMessage = errorMessage,
            updatedAt = updatedAt,
            storageSizeBytes = maxOf(bytesDownloaded, diskSize)
        )
    }
}
