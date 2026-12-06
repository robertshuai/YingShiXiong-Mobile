package com.lemon.yingshi.tv.domain.service

import com.lemon.yingshi.tv.data.local.database.dao.OfflineDownloadDao
import com.lemon.yingshi.tv.data.local.database.entity.OfflineDownloadEntity
import com.lemon.yingshi.tv.data.local.database.entity.OfflineDownloadStatus
import com.lemon.yingshi.tv.data.preferences.MacCmsPreferences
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
        val existing = offlineDownloadDao.findDownload(serverUrl, mediaId, episodeId)
        if (existing != null) {
            if (existing.status == OfflineDownloadStatus.FAILED) offlineDownloadManager.resume(existing.id)
            return existing.toItem()
        }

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

    suspend fun resumeDownload(id: String) = offlineDownloadManager.resume(id)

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
            status = status,
            progress = progress,
            localPlaybackUrl = localPlaybackUrl,
            errorMessage = errorMessage,
            updatedAt = updatedAt,
            storageSizeBytes = maxOf(bytesDownloaded, diskSize)
        )
    }
}
