package com.lemon.yingshi.tv.ui.screens.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lemon.yingshi.tv.data.preferences.SearchHistoryPreferences
import com.lemon.yingshi.tv.data.remote.model.MacCmsServerEntry
import com.lemon.yingshi.tv.data.remote.model.MacCmsVodItem
import com.lemon.yingshi.tv.data.repository.MacCmsErrorMessages
import com.lemon.yingshi.tv.data.repository.MacCmsRepository
import com.lemon.yingshi.tv.ui.screens.home.HOME_DISCOVER_PAGE_SIZE
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

const val SEARCH_PAGE_SIZE = HOME_DISCOVER_PAGE_SIZE

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val macCmsRepository: MacCmsRepository,
    private val searchHistoryPreferences: SearchHistoryPreferences
) : ViewModel() {

    private val _uiState = MutableStateFlow<SearchUiState>(SearchUiState.Initial)
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchHistory = MutableStateFlow<List<String>>(emptyList())
    val searchHistory: StateFlow<List<String>> = _searchHistory.asStateFlow()

    private var searchJob: Job? = null
    private var debounceJob: Job? = null
    private var loadMoreJob: Job? = null

    init {
        viewModelScope.launch {
            searchHistoryPreferences.history.collect { history ->
                _searchHistory.value = history
            }
        }
    }

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
        debounceJob?.cancel()
        loadMoreJob?.cancel()
        if (query.isBlank()) {
            searchJob?.cancel()
            _uiState.value = SearchUiState.Initial
            return
        }
        debounceJob = viewModelScope.launch {
            delay(450L)
            if (_searchQuery.value.trim() == query.trim() && query.trim().isNotEmpty()) {
                search(page = 1, saveHistory = false)
            }
        }
    }

    fun search(page: Int = 1, saveHistory: Boolean = true) {
        val query = _searchQuery.value.trim()
        if (query.isEmpty()) return

        debounceJob?.cancel()
        loadMoreJob?.cancel()
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            _uiState.value = SearchUiState.Loading
            if (page == 1 && saveHistory) {
                addToHistory(query)
            }

            if (macCmsRepository.getServerUrl().isBlank()) {
                _uiState.value = SearchUiState.Error("请先在设置中配置 MacCMS 服务器")
                return@launch
            }

            try {
                val response = macCmsRepository.searchVod(
                    keyword = query,
                    page = page,
                    pageSize = SEARCH_PAGE_SIZE
                )
                if (response.code != 1) {
                    _uiState.value = SearchUiState.Error(
                        MacCmsErrorMessages.fromMessage(response.msg, "搜索失败")
                    )
                    return@launch
                }

                val results = withTimeoutOrNull(3_000L) {
                    macCmsRepository.enrichVodItemsForDisplay(response.list)
                } ?: response.list
                _uiState.value = if (results.isEmpty()) {
                    SearchUiState.Empty
                } else {
                    SearchUiState.Success(
                        results = results.distinctBy { it.vodId },
                        total = response.total,
                        page = response.page.coerceAtLeast(1),
                        pageCount = response.pagecount.coerceAtLeast(1)
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (e: Exception) {
                _uiState.value = SearchUiState.Error(
                    MacCmsErrorMessages.fromThrowable(e, "搜索失败")
                )
            }
        }
    }

    fun loadMore() {
        val state = _uiState.value as? SearchUiState.Success ?: return
        if (state.isLoadingMore || state.page >= state.pageCount) return
        val query = _searchQuery.value.trim()
        if (query.isEmpty()) return

        val nextPage = state.page + 1
        _uiState.value = state.copy(isLoadingMore = true)
        loadMoreJob = viewModelScope.launch {
            try {
                val response = macCmsRepository.searchVod(
                    keyword = query,
                    page = nextPage,
                    pageSize = SEARCH_PAGE_SIZE
                )
                val current = _uiState.value as? SearchUiState.Success ?: return@launch
                if (response.code != 1) {
                    _uiState.value = current.copy(isLoadingMore = false)
                    return@launch
                }
                val moreItems = withTimeoutOrNull(2_500L) {
                    macCmsRepository.enrichVodItemsForDisplay(response.list)
                } ?: response.list
                val merged = (current.results + moreItems).distinctBy { it.vodId }
                _uiState.value = current.copy(
                    results = merged,
                    page = nextPage.coerceAtMost(current.pageCount),
                    pageCount = response.pagecount.coerceAtLeast(current.pageCount),
                    isLoadingMore = false
                )
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                val current = _uiState.value as? SearchUiState.Success ?: return@launch
                _uiState.value = current.copy(isLoadingMore = false)
            }
        }
    }

    fun switchServerAndSearch(entry: MacCmsServerEntry) {
        viewModelScope.launch {
            macCmsRepository.saveServerUrl(entry.url, entry.name)
            if (_searchQuery.value.isNotBlank()) {
                search(page = 1, saveHistory = false)
            }
        }
    }

    fun goToPage(page: Int) {
        val state = _uiState.value as? SearchUiState.Success ?: return
        if (page < 1 || page > state.pageCount || page == state.page) return
        search(page)
    }

    fun clearSearch() {
        debounceJob?.cancel()
        loadMoreJob?.cancel()
        searchJob?.cancel()
        _searchQuery.value = ""
        _uiState.value = SearchUiState.Initial
    }

    fun clearHistory() {
        viewModelScope.launch {
            searchHistoryPreferences.clear()
        }
    }

    fun cacheVodForDetail(vod: MacCmsVodItem) {
        macCmsRepository.putCachedVodSnapshot(vod)
    }

    fun recordCurrentQueryHistory() {
        val query = _searchQuery.value.trim()
        if (query.isNotEmpty()) {
            addToHistory(query)
        }
    }

    private fun addToHistory(query: String) {
        viewModelScope.launch {
            searchHistoryPreferences.addQuery(query)
        }
    }
}

sealed class SearchUiState {
    data object Initial : SearchUiState()
    data object Loading : SearchUiState()
    data class Success(
        val results: List<MacCmsVodItem>,
        val total: Int = 0,
        val page: Int = 1,
        val pageCount: Int = 1,
        val isLoadingMore: Boolean = false
    ) : SearchUiState()
    data object Empty : SearchUiState()
    data class Error(val message: String) : SearchUiState()
}
