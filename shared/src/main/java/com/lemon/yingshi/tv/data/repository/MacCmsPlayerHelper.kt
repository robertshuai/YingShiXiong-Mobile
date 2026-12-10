package com.lemon.yingshi.tv.data.repository

import com.lemon.yingshi.tv.data.remote.model.MacCmsEpisodeRef
import com.lemon.yingshi.tv.data.remote.model.MacCmsIds
import com.lemon.yingshi.tv.data.remote.model.MacCmsPlaySource
import com.lemon.yingshi.tv.data.remote.parser.MacCmsPlayUrlParser
import com.lemon.yingshi.tv.domain.model.MacCmsPlayLayout
import com.lemon.yingshi.tv.domain.model.mapMacCmsTypeName
import javax.inject.Inject
import javax.inject.Singleton

data class MacCmsPlayerEpisode(
    val id: String,
    val episodeNumber: Int,
    val seasonNumber: Int,
    val title: String,
    val path: String
)

@Singleton
class MacCmsPlayerHelper @Inject constructor(
    private val macCmsRepository: MacCmsRepository
) {
    suspend fun loadOverview(mediaId: String): String? = loadVod(mediaId)?.let { vod ->
        vod.vodContent?.takeIf { it.isNotBlank() } ?: vod.vodBlurb
    }

    suspend fun loadEpisodes(mediaId: String, episodeId: String?): List<MacCmsPlayerEpisode> {
        val vod = loadVod(mediaId) ?: return emptyList()
        val sourceIndex = episodeId?.let { MacCmsEpisodeRef.parse(it)?.sourceIndex } ?: 0
        val sources = parseSources(vod)
        val rawType = mapMacCmsTypeName(vod.typeName)
        if (!MacCmsPlayLayout.shouldShowEpisodePicker(rawType, sources, sourceIndex)) {
            return emptyList()
        }
        val source = sources.getOrNull(sourceIndex) ?: return emptyList()
        return source.episodes.mapIndexed { index, episode ->
            MacCmsPlayerEpisode(
                id = MacCmsEpisodeRef.buildEpisodeId(mediaId, sourceIndex, index),
                episodeNumber = episode.episodeNumber,
                seasonNumber = 1,
                title = episode.title,
                path = episode.url
            )
        }
    }

    data class PlaybackLine(val name: String, val episode: MacCmsPlayerEpisode, val active: Boolean)

    suspend fun loadPlaybackLines(mediaId: String, episodeId: String?): List<PlaybackLine> {
        val vod = loadVod(mediaId) ?: return emptyList()
        val sources = parseSources(vod)
        val ref = episodeId?.let(MacCmsEpisodeRef::parse)
        val sourceIndex = ref?.sourceIndex ?: 0
        val episodeIndex = ref?.episodeIndex ?: 0
        val episode = sources.getOrNull(sourceIndex)?.episodes?.getOrNull(episodeIndex) ?: return emptyList()
        val movie = mapMacCmsTypeName(vod.typeName) == com.lemon.yingshi.tv.domain.model.MediaType.MOVIE
        return sources.mapIndexedNotNull { index, source ->
            val targetIndex = when {
                index == sourceIndex -> episodeIndex
                movie && source.episodes.size == 1 -> 0
                else -> source.episodes.indexOfFirst { it.episodeNumber == episode.episodeNumber }
            }
            val target = source.episodes.getOrNull(targetIndex) ?: return@mapIndexedNotNull null
            PlaybackLine(
                name = source.name,
                episode = MacCmsPlayerEpisode(
                    MacCmsEpisodeRef.buildEpisodeId(mediaId, index, targetIndex),
                    target.episodeNumber, 1, target.title, target.url
                ),
                active = index == sourceIndex
            )
        }
    }

    private suspend fun loadVod(mediaId: String) =
        MacCmsIds.decode(mediaId)?.let { macCmsRepository.fetchVodDetail(it) }

    private suspend fun parseSources(vod: com.lemon.yingshi.tv.data.remote.model.MacCmsVodItem) =
        MacCmsPlayUrlParser.parse(
            vodPlayFrom = vod.vodPlayFrom,
            vodPlayUrl = vod.vodPlayUrl,
            vodPlayNote = vod.vodPlayNote,
            playerShowNames = macCmsRepository.getPlayerShowNames()
        )

    suspend fun resolveSourceIndex(mediaId: String, episodeId: String?): Int {
        return episodeId?.let { MacCmsEpisodeRef.parse(it)?.sourceIndex } ?: 0
    }

    suspend fun getAdjacentEpisode(
        mediaId: String,
        currentEpisodeId: String?,
        direction: Int
    ): MacCmsPlayerEpisode? {
        val episodes = loadEpisodes(mediaId, currentEpisodeId).sortedBy { it.episodeNumber }
        if (episodes.isEmpty()) return null
        val currentIndex = currentEpisodeId?.let { id ->
            episodes.indexOfFirst { it.id == id }
        } ?: -1
        val targetIndex = when {
            currentIndex < 0 -> if (direction > 0) 0 else episodes.lastIndex
            else -> currentIndex + direction
        }
        return episodes.getOrNull(targetIndex)
    }
}
