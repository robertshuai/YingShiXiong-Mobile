package com.lemon.yingshi.tv.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.lemon.yingshi.tv.data.remote.model.MacCmsServerEntry
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.macCmsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "maccms_preferences"
)

@Singleton
class MacCmsPreferences @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val dataStore = context.macCmsDataStore
    private val gson = Gson()
    private val serverListType = object : TypeToken<List<MacCmsServerEntry>>() {}.type

    companion object {
        private val SERVER_URL_KEY = stringPreferencesKey("server_url")
        private val SERVER_LIST_KEY = stringPreferencesKey("server_list")
        private val LAST_TEST_TIME_KEY = longPreferencesKey("last_test_time")
        private val LAST_TEST_STATUS_KEY = stringPreferencesKey("last_test_status")
        private val SITE_NAME_KEY = stringPreferencesKey("site_name")
        private val MACCMS_VERSION_KEY = stringPreferencesKey("maccms_version")
        private val CATEGORY_COUNT_KEY = stringPreferencesKey("category_count")
        private val API_SOURCE_KEY = stringPreferencesKey("api_source")
        private val INITIALIZED_DEFAULTS_KEY = booleanPreferencesKey("initialized_defaults")
        private val DEFAULT_SERVERS_VERSION_KEY = intPreferencesKey("default_servers_version")
        private const val CURRENT_DEFAULT_SERVERS_VERSION = 7

        private val POLLUTED_DEFAULT_HOSTS = setOf(
            "cj.ffzyapi.com",
            "suoniapi.com",
            "api.ukuapi.com",
            "cj.lziapi.com",
            "bfzyapi.com",
            "api.guangsuapi.com",
            "jszyapi.com"
        )

        private val RETIRED_DEFAULT_URLS = setOf(
            "https://www.hongniuzy2.com/api.php/provide/vod",
            "https://api.wujinapi.me/api.php/provide/vod",
            "https://api.zuidapi.com/api.php/provide/vod",
            "https://tyyszy.com/api.php/provide/vod",
            "https://cj.yayazy.net/api.php/provide/vod"
        )

        private val QUANTUM_URL = "https://lzzyapi.com/api.php/provide/vod"
        private val FEIFAN_URL = "https://ffzy5.tv/api.php/provide/vod"
        private val GOLDEN_EAGLE_URL = "https://jyzyapi.com/provide/vod"

        private const val MAOTAI_URL = "https://caiji.maotaizy.cc/api.php/provide/vod"

        private val MOVIE_PARADISE = MacCmsServerEntry(
            url = "http://caiji.dyttzyapi.com/api.php/provide/vod", name = "★ 熊大"
        )
        private val CATALOG_360 = MacCmsServerEntry(
            url = "https://360zy.com/api.php/provide/vod", name = "★ 吉吉国王"
        )
        private val NEW_CATALOGS = listOf(MOVIE_PARADISE, CATALOG_360)

        val DEFAULT_SERVERS: List<MacCmsServerEntry> = listOf(
            MOVIE_PARADISE,
            MacCmsServerEntry(url = "https://www.mdzyapi.com/api.php/provide/vod", name = "★ 熊二"),
            CATALOG_360,
            MacCmsServerEntry(url = "https://cj.rycjapi.com/api.php/provide/vod", name = "毛毛"),
            MacCmsServerEntry(url = "https://ikunzyapi.com/api.php/provide/vod", name = "光头强"),
            MacCmsServerEntry(url = "https://hhzyapi.com/api.php/provide/vod", name = "蹦蹦"),
            MacCmsServerEntry(url = GOLDEN_EAGLE_URL, name = "萝卜头"),
            MacCmsServerEntry(url = QUANTUM_URL, name = "涂涂"),
            MacCmsServerEntry(url = FEIFAN_URL, name = "翠花")
        )
        private val presetPositions = DEFAULT_SERVERS.mapIndexed { index, entry -> entry.url to index }.toMap()
        private val fallbackUrls = setOf(QUANTUM_URL, FEIFAN_URL)

        private fun orderServers(entries: List<MacCmsServerEntry>): List<MacCmsServerEntry> =
            entries.sortedBy { entry ->
                val position = presetPositions[entry.url]
                when {
                    position == null -> DEFAULT_SERVERS.size
                    entry.url in fallbackUrls -> DEFAULT_SERVERS.size + position
                    else -> position
                }
            }

        private fun isPollutedDefaultUrl(url: String): Boolean =
            POLLUTED_DEFAULT_HOSTS.any { host -> url.contains(host, ignoreCase = true) }
    }

    val serverUrl: Flow<String> = dataStore.data.map { prefs ->
        val stored = prefs[SERVER_URL_KEY].orEmpty()
        if (isRetiringDefault(stored, prefs) || isPollutedDefaultUrl(stored)) DEFAULT_SERVERS.first().url
        else if (stored.isNotBlank()) stored
        else if (prefs[INITIALIZED_DEFAULTS_KEY] != true) DEFAULT_SERVERS.first().url
        else ""
    }

    val serverList: Flow<List<MacCmsServerEntry>> = dataStore.data.map { prefs ->
        val stored = decodeList(prefs[SERVER_LIST_KEY])
            .filterNot { isPollutedDefaultUrl(it.url) || isRetiringDefault(it.url, prefs) }
        val base = if (prefs[INITIALIZED_DEFAULTS_KEY] != true) {
            val existingUrls = stored.mapTo(HashSet()) { it.url }
            stored + DEFAULT_SERVERS.filterNot { it.url in existingUrls }
        } else {
            stored
        }
        val current = prefs[SERVER_URL_KEY].orEmpty()
        orderServers(mergeCurrentIntoList(
            stored = base,
            current = if (isPollutedDefaultUrl(current) || isRetiringDefault(current, prefs)) {
                DEFAULT_SERVERS.first().url
            } else {
                current
            }
        ))
    }

    private fun isRetiringDefault(url: String, prefs: Preferences): Boolean {
        val version = prefs[DEFAULT_SERVERS_VERSION_KEY] ?: 0
        return (version < 4 && url in RETIRED_DEFAULT_URLS) ||
            (version < 6 && url == MAOTAI_URL)
    }

    val lastTestTime: Flow<Long> = dataStore.data.map { prefs ->
        prefs[LAST_TEST_TIME_KEY] ?: 0L
    }

    val lastTestStatus: Flow<String> = dataStore.data.map { prefs ->
        prefs[LAST_TEST_STATUS_KEY] ?: ""
    }

    val siteName: Flow<String> = dataStore.data.map { prefs ->
        val stored = prefs[SITE_NAME_KEY].orEmpty()
        if (stored.isNotBlank()) stored
        else if (prefs[INITIALIZED_DEFAULTS_KEY] != true) DEFAULT_SERVERS.first().name
        else ""
    }

    val maccmsVersion: Flow<String> = dataStore.data.map { prefs ->
        prefs[MACCMS_VERSION_KEY] ?: ""
    }

    val categoryCount: Flow<Int> = dataStore.data.map { prefs ->
        prefs[CATEGORY_COUNT_KEY]?.toIntOrNull() ?: 0
    }

    val apiSourceLabel: Flow<String> = dataStore.data.map { prefs ->
        prefs[API_SOURCE_KEY] ?: ""
    }

    val isConfigured: Flow<Boolean> = dataStore.data.map { prefs ->
        !prefs[SERVER_URL_KEY].isNullOrBlank() || prefs[INITIALIZED_DEFAULTS_KEY] != true
    }

    suspend fun ensureDefaultServers() {
        dataStore.edit { prefs ->
            val version = prefs[DEFAULT_SERVERS_VERSION_KEY] ?: 0
            if (prefs[INITIALIZED_DEFAULTS_KEY] == true && version >= CURRENT_DEFAULT_SERVERS_VERSION) {
                return@edit
            }
            val cleanedExisting = decodeList(prefs[SERVER_LIST_KEY])
                .filterNot { isPollutedDefaultUrl(it.url) || isRetiringDefault(it.url, prefs) }
            val existingUrls = cleanedExisting.mapTo(HashSet()) { it.url }
            val defaultsToAdd = when (version) {
                5, 6 -> emptyList()
                4 -> NEW_CATALOGS
                3 -> NEW_CATALOGS + DEFAULT_SERVERS.filter { it.url in setOf(QUANTUM_URL, GOLDEN_EAGLE_URL) }
                else -> DEFAULT_SERVERS
            }
            val presetNames = DEFAULT_SERVERS.associate { it.url to it.name }
            val renamedExisting = cleanedExisting.map { entry ->
                presetNames[entry.url]?.let { entry.copy(name = it) } ?: entry
            }
            val merged = orderServers(renamedExisting + defaultsToAdd.filterNot { it.url in existingUrls })
            prefs[SERVER_LIST_KEY] = encodeList(merged)

            val currentUrl = prefs[SERVER_URL_KEY].orEmpty()
            if (isRetiringDefault(currentUrl, prefs) || isPollutedDefaultUrl(currentUrl) ||
                (currentUrl.isBlank() && prefs[INITIALIZED_DEFAULTS_KEY] != true)
            ) {
                val replacement = merged.firstOrNull() ?: DEFAULT_SERVERS.first()
                prefs[SERVER_URL_KEY] = replacement.url
                prefs[SITE_NAME_KEY] = replacement.name
                prefs.remove(LAST_TEST_TIME_KEY)
                prefs.remove(LAST_TEST_STATUS_KEY)
                prefs.remove(MACCMS_VERSION_KEY)
                prefs.remove(CATEGORY_COUNT_KEY)
                prefs.remove(API_SOURCE_KEY)
            } else {
                presetNames[currentUrl]?.let { prefs[SITE_NAME_KEY] = it }
            }
            prefs[INITIALIZED_DEFAULTS_KEY] = true
            prefs[DEFAULT_SERVERS_VERSION_KEY] = CURRENT_DEFAULT_SERVERS_VERSION
        }
    }

    suspend fun getServerList(): List<MacCmsServerEntry> = serverList.first()

    suspend fun saveServerUrl(url: String, name: String = "") {
        dataStore.edit { prefs ->
            val normalized = normalizeBaseUrl(url)
            if (normalized.isBlank()) {
                prefs.remove(SERVER_URL_KEY)
                return@edit
            }
            prefs[SERVER_URL_KEY] = normalized
            prefs[SERVER_LIST_KEY] = encodeList(
                upsert(
                    decodeList(prefs[SERVER_LIST_KEY]),
                    MacCmsServerEntry(url = normalized, name = name.trim())
                )
            )
        }
    }

    suspend fun removeServer(url: String) {
        dataStore.edit { prefs ->
            val normalized = normalizeBaseUrl(url)
            val remaining = decodeList(prefs[SERVER_LIST_KEY]).filter { it.url != normalized }
            prefs[SERVER_LIST_KEY] = encodeList(remaining)
            val current = prefs[SERVER_URL_KEY].orEmpty()
            if (current == normalized || current.isBlank()) {
                val next = remaining.firstOrNull()?.url
                if (next.isNullOrBlank()) {
                    prefs.remove(SERVER_URL_KEY)
                } else {
                    prefs[SERVER_URL_KEY] = next
                }
            }
        }
    }

    suspend fun updateServerMeta(
        url: String,
        name: String? = null,
        lastStatus: String? = null,
        version: String? = null,
        categoryCount: Int? = null,
        apiSource: String? = null
    ) {
        val normalized = normalizeBaseUrl(url)
        if (normalized.isBlank()) return
        dataStore.edit { prefs ->
            val current = decodeList(prefs[SERVER_LIST_KEY])
            val existing = current.firstOrNull { it.url == normalized } ?: return@edit
            val updated = existing.copy(
                name = name?.takeIf { it.isNotBlank() } ?: existing.name,
                lastStatus = lastStatus?.takeIf { it.isNotBlank() } ?: existing.lastStatus,
                version = version?.takeIf { it.isNotBlank() } ?: existing.version,
                categoryCount = categoryCount ?: existing.categoryCount,
                apiSource = apiSource?.takeIf { it.isNotBlank() } ?: existing.apiSource
            )
            prefs[SERVER_LIST_KEY] = encodeList(upsert(current, updated))
        }
    }

    suspend fun saveConnectionTestResult(
        status: String,
        siteName: String? = null,
        maccmsVersion: String? = null,
        categoryCount: Int? = null,
        apiSourceLabel: String? = null
    ) {
        dataStore.edit { prefs ->
            prefs[LAST_TEST_TIME_KEY] = System.currentTimeMillis()
            prefs[LAST_TEST_STATUS_KEY] = status
            if (!siteName.isNullOrBlank()) {
                prefs[SITE_NAME_KEY] = siteName
            }
            if (!maccmsVersion.isNullOrBlank()) {
                prefs[MACCMS_VERSION_KEY] = maccmsVersion
            }
            if (categoryCount != null) {
                prefs[CATEGORY_COUNT_KEY] = categoryCount.toString()
            }
            if (!apiSourceLabel.isNullOrBlank()) {
                prefs[API_SOURCE_KEY] = apiSourceLabel
            }
        }
    }

    suspend fun clear() {
        dataStore.edit { prefs ->
            prefs.remove(SERVER_URL_KEY)
            prefs.remove(SERVER_LIST_KEY)
            prefs.remove(LAST_TEST_TIME_KEY)
            prefs.remove(LAST_TEST_STATUS_KEY)
            prefs.remove(SITE_NAME_KEY)
            prefs.remove(MACCMS_VERSION_KEY)
            prefs.remove(CATEGORY_COUNT_KEY)
            prefs.remove(API_SOURCE_KEY)
        }
    }

    fun normalizeBaseUrl(raw: String): String {
        var url = raw.trim()
        if (url.isBlank()) return ""
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            url = "http://$url"
        }
        return url.trimEnd('/')
    }

    private fun mergeCurrentIntoList(
        stored: List<MacCmsServerEntry>,
        current: String
    ): List<MacCmsServerEntry> {
        if (current.isBlank()) return stored
        return if (stored.any { it.url == current }) stored else {
            listOf(MacCmsServerEntry(url = current)) + stored
        }
    }

    private fun upsert(
        list: List<MacCmsServerEntry>,
        entry: MacCmsServerEntry
    ): List<MacCmsServerEntry> {
        val index = list.indexOfFirst { it.url == entry.url }
        if (index < 0) return list + entry
        val merged = list[index].copy(
            name = entry.name.ifBlank { list[index].name },
            lastStatus = entry.lastStatus.ifBlank { list[index].lastStatus },
            version = entry.version.ifBlank { list[index].version },
            categoryCount = if (entry.categoryCount > 0) entry.categoryCount else list[index].categoryCount,
            apiSource = entry.apiSource.ifBlank { list[index].apiSource }
        )
        return list.toMutableList().also { it[index] = merged }
    }

    private fun decodeList(json: String?): List<MacCmsServerEntry> {
        if (json.isNullOrBlank()) return emptyList()
        return runCatching {
            gson.fromJson<List<MacCmsServerEntry>>(json, serverListType).orEmpty()
                .mapNotNull { entry ->
                    val url = normalizeBaseUrl(entry.url)
                    if (url.isBlank()) null else entry.copy(
                        url = url,
                        name = entry.name.replace("\uFFFD", "").trim()
                    )
                }
                .distinctBy { it.url }
        }.getOrDefault(emptyList())
    }

    private fun encodeList(list: List<MacCmsServerEntry>): String = gson.toJson(list)
}
