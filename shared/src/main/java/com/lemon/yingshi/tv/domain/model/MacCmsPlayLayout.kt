package com.lemon.yingshi.tv.domain.model

import com.lemon.yingshi.tv.data.remote.model.MacCmsPlaySource

/** MacCMS 详情页 / 播放器共用的「选集 vs 线路」布局判定。 */
fun MediaType.usesMacCmsEpisodeLayout(): Boolean =
    this == MediaType.TV_SHOW ||
        this == MediaType.VARIETY ||
        this == MediaType.ANIME ||
        this == MediaType.DOCUMENTARY

object MacCmsPlayLayout {

    fun resolveDisplayType(rawType: MediaType, episodeCountInSource: Int): MediaType =
        if (episodeCountInSource > 1 && rawType != MediaType.MOVIE) rawType else MediaType.MOVIE

    /** 多个播放组且每组仅 1 条地址，典型电影多线路布局。 */
    fun isMultiLineMovie(sources: List<MacCmsPlaySource>): Boolean {
        if (sources.size <= 1) return false
        return sources.all { it.episodes.size == 1 }
    }

    /**
     * 当前线路下是否需要展示「选集/版本」列表。
     * 有播放项即展示（含电影仅一个版本如 HD国语），方便用户直观看到名称。
     */
    fun shouldShowEpisodePicker(
        @Suppress("UNUSED_PARAMETER") rawType: MediaType,
        sources: List<MacCmsPlaySource>,
        sourceIndex: Int
    ): Boolean {
        if (sources.isEmpty()) return false
        val episodes = sources.getOrNull(sourceIndex)?.episodes.orEmpty()
        if (episodes.isEmpty()) return false
        if (episodes.size > 1) return true
        // 单条：有可读名称才展示（避免空白标题格子）
        return episodes.first().title.isNotBlank()
    }

    /** 播放项标题是否像电影清晰度/语种版本（相对剧集序号）。 */
    fun looksLikeMovieLineTitle(title: String): Boolean {
        val normalized = title.trim()
        if (normalized.isBlank()) return true
        return MOVIE_LINE_KEYWORDS.any { normalized.contains(it, ignoreCase = true) }
    }

    /** 标题是否是「第N集」这样的剧集序号。 */
    private val EPISODE_NUMBER_HINT = Regex("""第\s*\d+\s*集""")

    /** 同一内容的画质/版本变体列表（蓝光/高清/TC/正片等），而非剧集顺序列表。 */
    fun isVersionVariantList(titles: List<String>): Boolean {
        if (titles.isEmpty()) return false
        if (titles.any { EPISODE_NUMBER_HINT.containsMatchIn(it) }) return false
        return titles.all { looksLikeMovieLineTitle(it) }
    }

    /** 画质优先级：数值越大越清晰；无任何画质关键词时为 0，已知低画质为负值。 */
    fun qualityScore(title: String): Int {
        val normalized = title.trim()
        if (normalized.isEmpty()) return 0
        return QUALITY_TIERS
            .filter { (keywords, _) -> keywords.any { normalized.contains(it) } }
            .maxOfOrNull { it.second }
            ?: 0
    }

    /** 版本变体列表里画质最好的下标（并列取靠前者）；剧集列表返回 0。 */
    fun defaultVariantIndex(titles: List<String>): Int {
        if (!isVersionVariantList(titles)) return 0
        return titles.indices.maxByOrNull { qualityScore(titles[it]) } ?: 0
    }

    // 按清晰度降序排列；短 ASCII 关键词区分大小写，避免误命中英文单词
    private val QUALITY_TIERS = listOf(
        listOf("原画", "原盘", "蓝光", "REMUX", "remux", "BluRay", "bluray", "4K", "UHD", "2160") to 100,
        listOf("1080", "超清", "超高清", "FHD") to 80,
        listOf("高清", "HD", "720") to 60,
        listOf("正片") to 20,
        listOf("标清", "流畅", "极速", "快速") to -20,
        listOf("TC", "TS", "枪版", "抢先", "预览", "预告", "片花", "花絮", "样本") to -40
    )

    private val MOVIE_LINE_KEYWORDS = listOf(
        "正片", "预告", "片花", "花絮", "样本", "HD", "TC", "4K", "1080", "720",
        "国语", "粤语", "英语", "中字", "线路", "蓝光", "超清", "高清"
    )
}
