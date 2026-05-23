package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.api.NewsNowApi
import com.example.data.db.AppDatabase
import com.example.data.db.BookmarkEntity
import com.example.data.db.HotSearchEntity
import com.example.data.repository.NewsNowRepository
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory

class NewsNowViewModel(
    application: Application,
    private val repository: NewsNowRepository
) : AndroidViewModel(application) {

    // Current category source. Defs to "wbHot" (Weibo)
    private val _currentSource = MutableStateFlow("wbHot")
    val currentSource: StateFlow<String> = _currentSource.asStateFlow()

    // Query text for local listing filter
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    // Loading indicator state
    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    // Error messages
    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    // Active DB flow holder
    private val _rawFeeds = MutableStateFlow<List<HotSearchEntity>>(emptyList())

    // Combined feeds matching current source and user searches
    val feeds: StateFlow<List<HotSearchEntity>> = combine(_rawFeeds, _searchQuery) { list, query ->
        if (query.trim().isBlank()) {
            list
        } else {
            list.filter { it.title.contains(query, ignoreCase = true) }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // All bookmarked hot topics list
    val bookmarks: StateFlow<List<BookmarkEntity>> = repository.bookmarkedFeeds
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private var dbCollectorJob: Job? = null

    init {
        // Collect initial source searches
        selectSource("wbHot")
        // Trigger initial network refreshes for popular topics
        refreshFeed(force = false)
    }

    fun selectSource(source: String) {
        _currentSource.value = source
        dbCollectorJob?.cancel()
        dbCollectorJob = viewModelScope.launch {
            repository.getCachedHotSearches(source).collect { list ->
                _rawFeeds.value = list
                // If local cache is totally empty, trigger refreshing immediately
                if (list.isEmpty()) {
                    refreshFeed(force = true)
                }
            }
        }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun clearErrorMessage() {
        _errorMessage.value = null
    }

    fun refreshFeed(force: Boolean = true) {
        val source = _currentSource.value
        viewModelScope.launch {
            // If already loading or cached non-empty and not forcing, skip
            if (_isRefreshing.value) return@launch
            if (!force && _rawFeeds.value.isNotEmpty()) return@launch

            _isRefreshing.value = true
            _errorMessage.value = null
            try {
                repository.refreshHotSearches(source)
            } catch (e: Exception) {
                _errorMessage.value = "数据加载失败, 正在显示本地缓存数据 (${e.localizedMessage})"
            } finally {
                _isRefreshing.value = false
            }
        }
    }

    fun toggleBookmark(item: HotSearchEntity) {
        viewModelScope.launch {
            repository.toggleBookmark(
                title = item.title,
                url = item.url,
                source = item.source,
                hot = item.hot
            )
        }
    }

    fun isBookmarked(url: String): Flow<Boolean> {
        return repository.isBookmarked(url)
    }

    companion object {
        fun provideFactory(application: Application): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    val db = AppDatabase.getDatabase(application)
                    
                    val moshi = Moshi.Builder()
                        .add(KotlinJsonAdapterFactory())
                        .build()
                        
                    val retrofit = Retrofit.Builder()
                        .baseUrl("https://api.vvhan.com/")
                        .addConverterFactory(MoshiConverterFactory.create(moshi))
                        .build()
                        
                    val api = retrofit.create(NewsNowApi::class.java)
                    val repository = NewsNowRepository(api, db.newsNowDao())
                    
                    return NewsNowViewModel(application, repository) as T
                }
            }
        }
    }
}
